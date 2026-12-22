#pragma once
#include "gguf_loader.h"
#include <onnxruntime_cxx_api.h>
#include <algorithm>
#include <cmath>
#include <memory>
#include <vector>

namespace qwen3_tts {
class NarrationDecoder {
    Ort::Env env{ORT_LOGGING_LEVEL_ERROR, "QwenCPU"};
    Ort::Session session{nullptr};
public:
    explicit NarrationDecoder(const char *path) {
        Ort::SessionOptions options;
        options.SetIntraOpNumThreads(std::clamp(get_cpu_thread_count(), 1, 8));
        options.SetInterOpNumThreads(1);
        options.AddConfigEntry("session.intra_op.allow_spinning", "0");
        // Variable lengths must not retain an arena sized for the longest paragraph.
        options.DisableCpuMemArena();
        options.DisableMemPattern();
        session = Ort::Session(env, path, options);
    }

    void decode(const int32_t *codes, int frames, std::vector<float> &samples) {
        std::vector<int32_t> input(16 * frames);
        for (int book = 0; book < 16; ++book)
            for (int frame = 0; frame < frames; ++frame)
                input[book * frames + frame] = codes[frame * 16 + book];
        const int64_t shape[] = {1, 16, frames};
        auto mem = Ort::MemoryInfo::CreateCpu(OrtDeviceAllocator, OrtMemTypeDefault);
        auto x = Ort::Value::CreateTensor<int32_t>(mem, input.data(), input.size(), shape, 3);
        const char *in[] = {"codes"}, *out[] = {"waveform"};
        auto y = session.Run(Ort::RunOptions{nullptr}, in, &x, 1, out, 1);
        auto info = y[0].GetTensorTypeAndShapeInfo();
        const size_t count = frames * 1920;
        if (info.GetElementType() != ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT ||
            info.GetElementCount() != count) throw std::runtime_error("Invalid waveform dimensions");
        const float *pcm = y[0].GetTensorData<float>();
        if (!std::all_of(pcm, pcm + count, [](float v){ return std::isfinite(v); }))
            throw std::runtime_error("Nonfinite waveform");
        samples.assign(pcm, pcm + count);
    }
};
}
