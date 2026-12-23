"""Local CPU reference for fixed-window decoder experiments. No audio or weights are bundled."""
import argparse
from pathlib import Path
import numpy as np
import onnxruntime as ort

HOP = 1920

def replay(model, codes, prefix, chunk, contexts):
    opt = ort.SessionOptions()
    opt.intra_op_num_threads = 2
    opt.enable_cpu_mem_arena = False
    session = ort.InferenceSession(str(model), opt, providers=["CPUExecutionProvider"])
    def decode(x):
        y = session.run(["waveform"], {"codes": np.ascontiguousarray(x)})[0].reshape(-1)
        assert len(y) == HOP * x.shape[-1] and np.isfinite(y).all()
        return y
    ref = decode(codes)[prefix*HOP:]
    for context in contexts:
        windows = []
        frames = 0
        for first in range(prefix, codes.shape[-1], chunk):
            start = max(0, first - context)
            end = min(codes.shape[-1], first + chunk)
            # No invented history for the first window. Pad only future frames.
            x = codes[:, :, start:end]
            x = np.pad(x, ((0,0),(0,0),(0,context+chunk-x.shape[-1])))
            y = decode(x)
            frames += x.shape[-1]
            windows.append(y[(first-start)*HOP:(end-start)*HOP])
        joined = np.concatenate(windows)
        err = joined.astype(np.float64) - ref
        snr = 20 * np.log10(np.linalg.norm(ref) / max(np.linalg.norm(err), 1e-15))
        print(f"context={context} evaluated={frames} input={codes.shape[-1]} snr={snr:.2f} peak={np.max(np.abs(err)):.6f}", flush=True)

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("model", type=Path)
    parser.add_argument("codes", type=Path, help="little-endian int32 codes in 16 book-major rows")
    parser.add_argument("--prefix", type=int, default=25)
    parser.add_argument("--chunk", type=int, default=50)
    parser.add_argument("--contexts", type=int, nargs="+", default=[25, 72])
    args = parser.parse_args()
    codes = np.fromfile(args.codes, dtype="<i4").reshape(1, 16, -1)
    if not 0 <= args.prefix < codes.shape[-1] or args.chunk <= 0 or min(args.contexts) < 0:
        parser.error("Invalid window sizes")
    replay(args.model, codes, args.prefix, args.chunk, args.contexts)
