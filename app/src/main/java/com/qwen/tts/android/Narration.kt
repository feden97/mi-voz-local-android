package com.qwen.tts.android

import com.qwen.tts.android.data.ModelFile

internal object Narration {
    val decoder = ModelFile("qwen-code2wav-v1.onnx", "", 456660007L,
        "5d43e730ce1dba36175b55fb4cc739d1ab76c952098b9a3decbaa6699cdb0989")

    external fun configure(cache: Boolean, path: String?)
    external fun reusedRows(): Int
    external fun usedOnnx(): Boolean
}
