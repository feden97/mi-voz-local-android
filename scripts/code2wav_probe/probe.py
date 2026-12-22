"""Export the official Qwen Code2Wav decoder and verify CPU runtimes."""
from __future__ import annotations

import argparse
from collections import Counter
import hashlib
from importlib import import_module, metadata
import json
from pathlib import Path
import sys
from types import ModuleType

import numpy as np


MAX_ABS_ERROR = 1e-3
MAX_RMS_ERROR = 1e-4


def digest(path: Path) -> str:
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def write_json(path: Path, data: dict) -> None:
    path.write_text(json.dumps(data, indent=2, allow_nan=False) + "\n", encoding="utf-8")


def compare(reference: np.ndarray, result: np.ndarray) -> dict:
    if reference.shape != result.shape or not np.isfinite(result).all():
        raise ValueError(f"Invalid output shape or data: {result.shape}, expected {reference.shape}")
    if not np.isfinite(reference).all() or np.max(np.abs(reference)) <= 1e-6:
        raise ValueError("The reference must be finite and non-silent")
    error = result.astype(np.float64) - reference
    peak_error = float(np.max(np.abs(error)))
    rms_error = float(np.sqrt(np.mean(error**2)))
    signal_rms = float(np.sqrt(np.mean(reference.astype(np.float64)**2)))
    return {
        "maxAbsError": peak_error,
        "rmsError": rms_error,
        "snrDb": 20 * float(np.log10(signal_rms / rms_error)) if rms_error else None,
        "pass": peak_error <= MAX_ABS_ERROR and rms_error <= MAX_RMS_ERROR,
    }


def load_decoder(tokenizer_dir: Path):
    import torch
    from safetensors import safe_open

    # Import the official tokenizer modules without the package's full TTS API,
    # which brings in audio I/O, the Talker and its optional dependencies.
    package = ModuleType("_code2wav_tokenizer")
    source = metadata.distribution("qwen-tts").locate_file("qwen_tts/core/tokenizer_12hz")
    package.__path__ = [str(source)]
    sys.modules[package.__name__] = package
    config_module = import_module(f"{package.__name__}.configuration_qwen3_tts_tokenizer_v2")
    model_module = import_module(f"{package.__name__}.modeling_qwen3_tts_tokenizer_v2")

    config_json = json.loads((tokenizer_dir / "config.json").read_text(encoding="utf-8"))
    config = config_module.Qwen3TTSTokenizerV2DecoderConfig(**config_json["decoder_config"])
    if config_json["model_type"] != "qwen3_tts_tokenizer_12hz":
        raise ValueError("Expected a Qwen3-TTS 12 Hz tokenizer checkpoint")
    config.use_cache = False
    decoder = model_module.Qwen3TTSTokenizerV2Decoder._from_config(config, attn_implementation="eager")
    weights = tokenizer_dir / "model.safetensors"
    with safe_open(weights, framework="pt", device="cpu") as checkpoint:
        tensors = {
            key.removeprefix("decoder."): checkpoint.get_tensor(key)
            for key in checkpoint.keys() if key.startswith("decoder.")
        }
        decoder.load_state_dict(tensors, strict=True)
    return decoder.to(dtype=torch.float32, device="cpu").eval(), config_json["output_sample_rate"]


def read_code_window(path: Path, start: int, frames: int, books: int, codebook_size: int) -> np.ndarray:
    dump = json.loads(path.read_text(encoding="utf-8"))
    count = dump["frames"]
    cells = np.asarray(dump["codes"])
    if (
        dump["codebooks"] != books or type(count) is not int or
        start < 0 or count < start + frames or cells.shape != (count * books,) or
        cells.dtype.kind not in "iu" or cells.min() < 0 or cells.max() >= codebook_size
    ):
        raise ValueError("Invalid RVQ shape, code range, or window in the requested dump")
    window = cells.reshape(count, books)[start:start + frames].T
    return np.ascontiguousarray(window[None], dtype=np.int32)


def export_decoder(args: argparse.Namespace) -> None:
    import onnx
    import onnxruntime as ort
    import torch
    from transformers.masking_utils import create_sliding_window_causal_mask

    torch.set_num_threads(args.threads)
    torch.set_num_interop_threads(1)
    output = args.out
    output.mkdir(parents=True)
    decoder, sample_rate = load_decoder(args.tokenizer)
    codes = [
        np.random.default_rng(seed).integers(
            0, decoder.config.codebook_size,
            (1, decoder.config.num_quantizers, args.frames), dtype=np.int32,
        )
        for seed in args.seeds
    ]
    cases = [{"seed": seed} for seed in args.seeds]
    if args.decoder_codes is not None:
        codes.append(read_code_window(
            args.decoder_codes, args.start_frame, args.frames,
            decoder.config.num_quantizers, decoder.config.codebook_size,
        ))
        cases.append({"source": "rvqDump", "startFrame": args.start_frame, "dumpSha256": digest(args.decoder_codes)})

    with torch.no_grad():
        reference = [decoder(torch.from_numpy(sample)).numpy() for sample in codes]
        positions = torch.arange(args.frames)
        mask = create_sliding_window_causal_mask(
            config=decoder.config,
            input_embeds=torch.zeros(1, args.frames, decoder.config.hidden_size),
            attention_mask=None, cache_position=positions, past_key_values=None,
            position_ids=positions.unsqueeze(0),
        )

    def static_attention_mask(_module, positional, keywords):
        # Sliding attention must follow the actual sequence, including short final chunks.
        if args.dynamic:
            x = positional[0] if positional else keywords["inputs_embeds"]
            t = torch.arange(x.shape[1], device=x.device)
            delta = t[:, None] - t[None, :]
            active = (delta >= 0) & (delta < decoder.config.sliding_window)
            current = torch.where(active, 0., torch.finfo(torch.float32).min)[None, None, :, :]
        else:
            current = mask
        updated = {**keywords, "attention_mask": {"sliding_attention": current}}
        return positional, updated

    if args.dynamic:
        # math.ceil in the official padding helper freezes the example length.
        # For stride one, the extra padding is exactly zero at every length.
        for module in decoder.modules():
            if hasattr(module, "_get_extra_padding_for_conv1d"):
                if module.stride != 1:
                    raise ValueError("Unexpected downsampling in the decoder")
                module._get_extra_padding_for_conv1d = lambda hidden: 0
    onnx_path = output / "code2wav.onnx"
    hook = decoder.pre_transformer.register_forward_pre_hook(static_attention_mask, with_kwargs=True)
    try:
        with torch.no_grad():
            torch.onnx.export(
                decoder, (torch.from_numpy(codes[0]),), str(onnx_path),
                input_names=["codes"], output_names=["waveform"], opset_version=18,
                dynamic_axes={"codes": {2: "frames"}, "waveform": {2: "samples"}} if args.dynamic else None,
                dynamo=False,
            )
    finally:
        hook.remove()
    onnx.checker.check_model(str(onnx_path))
    graph = onnx.load(onnx_path).graph
    operators = Counter(
        f"{node.domain}::{node.op_type}" if node.domain else node.op_type for node in graph.node
    )
    examples = {
        operator: [node.name for node in graph.node if node.op_type == operator][:4]
        for operator in ("Sin", "Softmax", "MatMul", "ConvTranspose")
    }
    del graph

    options = ort.SessionOptions()
    options.intra_op_num_threads = args.threads
    options.inter_op_num_threads = 1
    session = ort.InferenceSession(str(onnx_path), sess_options=options, providers=["CPUExecutionProvider"])
    measured = []
    np.savez(output / "fixtures.npz", codes=np.stack(codes), reference=np.stack(reference))
    for case, sample, expected in zip(cases, codes, reference, strict=True):
        waveform = session.run(["waveform"], {"codes": sample})[0]
        measured.append({**case, **compare(expected, waveform)})
    if args.dynamic:
        # Check variable lengths against eager inference, not just the traced example.
        for frames in (35, 72, 208, 280):
            sample = np.resize(codes[0], (1, decoder.config.num_quantizers, frames))
            with torch.no_grad():
                expected = decoder(torch.from_numpy(sample)).numpy()
            waveform = session.run(["waveform"], {"codes": sample})[0]
            measured.append({"frames": frames, **compare(expected, waveform)})
    report = {
        "versions": {name: metadata.version(name) for name in ("qwen-tts", "torch", "transformers", "onnx", "onnxruntime")},
        "weightsSha256": digest(args.tokenizer / "model.safetensors"),
        "onnxSha256": digest(onnx_path),
        "inputShape": list(codes[0].shape),
        "outputShape": list(reference[0].shape),
        "sampleRateHz": sample_rate,
        "opset": 18,
        "operatorCounts": dict(sorted(operators.items())),
        "operatorNodeExamples": examples,
        "cases": measured,
    }
    write_json(output / "onnx-report.json", report)
    print(json.dumps(report, indent=2, allow_nan=False))
    if not all(result["pass"] for result in measured):
        raise SystemExit("ONNX waveform equivalence failed")


def verify_litert(args: argparse.Namespace) -> None:
    from ai_edge_litert.interpreter import Interpreter, OpResolverType

    model = Interpreter(
        model_path=str(args.tflite), num_threads=args.threads,
        experimental_op_resolver_type=OpResolverType.BUILTIN_WITHOUT_DEFAULT_DELEGATES,
    )
    model.allocate_tensors()
    inputs, outputs = model.get_input_details(), model.get_output_details()
    if len(inputs) != 1 or len(outputs) != 1:
        raise ValueError("Expected exactly one input and output")
    input_detail, output_detail = inputs[0], outputs[0]
    with np.load(args.fixtures, allow_pickle=False) as fixtures:
        measured = []
        for number, (sample, expected) in enumerate(zip(fixtures["codes"], fixtures["reference"], strict=True), 1):
            if tuple(input_detail["shape"]) != sample.shape or input_detail["dtype"] not in (np.int32, np.int64):
                raise ValueError(f"Unexpected LiteRT input: {input_detail}")
            model.set_tensor(input_detail["index"], sample.astype(input_detail["dtype"], copy=False))
            model.invoke()
            waveform = model.get_tensor(output_detail["index"])
            measured.append({"case": number, **compare(expected, waveform)})
    report = {
        "litertVersion": metadata.version("ai-edge-litert"),
        "policy": "builtin CPU kernels without default delegates",
        "tfliteSha256": digest(args.tflite),
        "tfliteBytes": args.tflite.stat().st_size,
        "cases": measured,
    }
    write_json(args.out, report)
    print(json.dumps(report, indent=2, allow_nan=False))
    if not all(result["pass"] for result in measured):
        raise SystemExit("LiteRT waveform equivalence failed")


def positive_int(value: str) -> int:
    result = int(value)
    if result < 1:
        raise argparse.ArgumentTypeError("expected a positive integer")
    return result


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    exporter = commands.add_parser("export")
    exporter.add_argument("--tokenizer", required=True, type=Path)
    exporter.add_argument("--out", required=True, type=Path)
    exporter.add_argument("--dynamic", action="store_true")
    exporter.add_argument("--frames", default=24, type=positive_int)
    exporter.add_argument("--seeds", type=positive_int, nargs="+", default=[42, 101, 2026])
    exporter.add_argument("--threads", default=4, type=positive_int)
    exporter.add_argument("--decoder-codes", type=Path, help="optional decoder-codes.json dump for one fixed window")
    exporter.add_argument("--start-frame", default=0, type=int, help="zero-based frame offset in the dump")
    verifier = commands.add_parser("verify-litert")
    verifier.add_argument("--tflite", required=True, type=Path)
    verifier.add_argument("--fixtures", required=True, type=Path)
    verifier.add_argument("--out", required=True, type=Path)
    verifier.add_argument("--threads", default=4, type=positive_int)
    args = parser.parse_args()
    if args.command == "export":
        if args.start_frame < 0 or (args.start_frame and args.decoder_codes is None):
            parser.error("--start-frame requires a decoder dump and a nonnegative offset")
        export_decoder(args)
    else:
        verify_litert(args)


if __name__ == "__main__":
    main()
