"""Build the narration sources separately from the checksum-verified native tree."""
from pathlib import Path

def prepare(root: Path):
    source = root / "external/qwen3-tts.cpp/src"
    target = root / "build/narration/src"
    def replace(text, before, after):
        if text.count(before) != 1:
            raise RuntimeError(f"Unexpected narration patch context: {before}")
        return text.replace(before, after)

    for path in source.rglob("*"):
        if not path.is_file() or path.suffix not in (".cpp", ".h", ".hpp", ".inc", ".c"):
            continue
        rel = path.relative_to(source)
        out = target / rel
        data = path.read_bytes()
        if path.name == "decoder_state_internal.h":
            s = replace(data.decode(), "#pragma once", "#pragma once\n#include <memory>")
            data = replace(s, "    audio_decoder_timing last_timing;", """    audio_decoder_timing last_timing;
    std::shared_ptr<class NarrationDecoder> narration;
    bool ort_failed = false;""").encode()
        elif path.name == "decoder_loader.cpp":
            key = "void AudioTokenizerDecoder::unload_model() {"
            data = replace(data.decode(), key, key + "\n    impl_->narration.reset();\n    impl_->ort_failed = false;").encode()
        elif path.name == "decoder_runtime.cpp":
            key = "    if (!decoder_internal::ops::ensure_cached_decode_graph(*this, n_frames)) {"
            data = ('#include "mivoz_narration.h"\n#include "narration_config.h"\n' +
                    replace(data.decode(), key, """    if (!narration_path.empty() && !impl_->ort_failed && cfg.n_codebooks == 16 &&
        n_frames > 0 && n_frames <= 280) {
        try {
            if (!impl_->narration)
                impl_->narration = std::make_shared<NarrationDecoder>(narration_path.c_str());
            impl_->narration->decode(codes, n_frames, samples);
            timing.n_samples = samples.size();
            timing.total_ms = timing.graph_compute_ms = now_ms() - t_total_start;
            narration_used = true;
            return true;
        } catch (const std::exception &) {
            impl_->narration.reset();
            impl_->ort_failed = true;
        }
    }
""" + key)).encode()
        elif path.name == "pipeline_synthesize.cpp":
            # generate() rechecks the exact prefix and clears the rest of the cache.
            data = ('#include "narration_config.h"\n' + replace(data.decode(),
                "    self.transformer_.clear_kv_cache();",
                "    if (!narration_cache) self.transformer_.clear_kv_cache();")).encode()
        elif path.name == "transformer_state_internal.h":
            key = "    tts_kv_cache cache;"
            data = replace(data.decode(), key, "    std::vector<float> reusable_prompt;\n" + key).encode()
        elif path.name == "transformer_cache.cpp":
            data = data.decode().replace("    impl_->state.cache.n_used = 0;",
                "    impl_->state.reusable_prompt.clear();\n    impl_->state.cache.n_used = 0;").encode()
        elif path.name == "transformer_generate.cpp":
            s = replace(data.decode(), "    clear_kv_cache();", """    auto &previous = impl_->state.reusable_prompt;
    const size_t width = cfg.hidden_size;
    int32_t reuse = 0;
    if (narration_cache && n_reference_frames && impl_->state.cache.n_used > 0) {
        // Keep the final input row so the logits are always recomputed.
        // A longer identical sentence may change floating-point results on replay.
        constexpr int32_t validated_prefix = 75;
        const int32_t limit = std::min<int32_t>({validated_prefix, prefill_len - 1,
            impl_->state.cache.n_used, int32_t(previous.size() / width)});
        while (reuse < limit && std::memcmp(previous.data() + width * reuse,
                prefill_embd.data() + width * reuse, width * sizeof(float)) == 0) ++reuse;
    }
    clear_kv_cache();
    impl_->state.cache.n_used = reuse;
    narration_rows = reuse;""")
            s = replace(s, "forward_prefill(prefill_embd.data(), prefill_len, 0, hidden_out, &logits)",
                "forward_prefill(prefill_embd.data() + width * reuse, prefill_len - reuse, reuse, hidden_out, &logits)")
            key = "    output.reserve(max_len * cfg.n_codebooks);"
            data = ('#include "narration_config.h"\n#include <cstring>\n' + replace(s, key,
                "    if (narration_cache && n_reference_frames) previous = prefill_embd;\n" + key)).encode()
        out.parent.mkdir(parents=True, exist_ok=True)
        if not out.exists() or out.read_bytes() != data:
            out.write_bytes(data)

if __name__ == "__main__":
    prepare(Path(__file__).resolve().parents[1])
