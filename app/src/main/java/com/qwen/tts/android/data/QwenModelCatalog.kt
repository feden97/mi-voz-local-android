package com.qwen.tts.android.data

internal data class ModelFile(
    val name: String,
    val url: String,
    val sizeBytes: Long,
    val sha256: String,
)

internal data class ModelVariant(
    val id: String,
    val displayName: String,
    val storageGroup: String,
    val quantized: Boolean,
    val talker: ModelFile,
    val tokenizer: ModelFile,
    val auxiliary: List<ModelFile> = emptyList(),
) {
    val files: List<ModelFile> = listOf(tokenizer, talker) + auxiliary
    val cosy get() = id == "cosy3"
    val llama get() = id == "llama17q4"
    val alternative get() = cosy || llama
    val chunkLimit get() = if (alternative) 160 else TextChunks.CHUNK_CHARACTERS
    val talkerName: String = talker.name
    val totalBytes: Long = files.sumOf { it.sizeBytes }
}

/** GGUF files for the pinned qwen3-tts.cpp runtime, not the incompatible llama.cpp GGUF format. */
internal object QwenModel {
    const val REVISION = "968442208ea86f312b6b67ac8ef0c1b551967e35"
    private const val BASE_URL = "https://huggingface.co/Serveurperso/Qwen3-TTS-GGUF/resolve/$REVISION"

    private fun file(name: String, size: Long, hash: String) =
        ModelFile(name, "$BASE_URL/$name?download=true", size, hash)

    private val tokenizerQ4 = file(
        "qwen-tokenizer-12hz-Q4_K_M.gguf", 254_974_752L,
        "cf3788b4d50aaa665fb6e57c170396aae03a3555fea52d2b5d0cda902d658039",
    )
    private val tokenizerBf16 = file(
        "qwen-tokenizer-12hz-BF16.gguf", 358_980_384L,
        "cc04d7352ff4cb339435cdccf59cf38e6e92f3cf789bc94a6a1b467093bafa18",
    )
    private val talker17Q4 = file(
        "qwen-talker-1.7b-base-Q4_K_M.gguf", 1_219_245_248L,
        "ea393ebaf2167ea23ce9fc18b093822851358a950d7075cd47ab4f6ce23e887d",
    )

    private val talker17Q8 = file(
        "qwen-talker-1.7b-base-Q8_0.gguf", 2_079_448_256L,
        "4b9a33a236908dd9435a42f7a396e38038329d053b704342a6413c08544c4fda",
    )
    private val tokenizerQ8 = file(
        "qwen-tokenizer-12hz-Q8_0.gguf", 291_150_624L,
        "1883beeed99348fc35e23dd225e9082f93f6f8c109330a33d935baa8acdbfd94",
    )

    private val tokenizerF32 = file(
        "qwen-tokenizer-12hz-F32.gguf", 647_263_104L,
        "b16b95557c7c7340a121757bd6855b9609e1cf4ad3fad0778b89393293ae5f3d",
    )
    private val compactQ4 = ModelVariant(
        id = "q4_k_m", displayName = "0.6B Base · Q4_K_M", storageGroup = "q4_k_m", quantized = true,
        talker = file("qwen-talker-0.6b-base-Q4_K_M.gguf", 628_905_056L,
            "4b468ec7b1f62b90ef4ca316c0aa57deadfd54b2cf9651703ea753cedaf04226"),
        tokenizer = tokenizerQ4,
    )

    val defaultVariant = compactQ4.copy(
        id = "0_6b_q4_f32_codec", displayName = "0.6B Base · Q4_K_M + códec F32",
        storageGroup = "f32_codec", tokenizer = tokenizerF32,
    )

    private val baseVariants = listOf(
        defaultVariant,
        ModelVariant(
            id = "1_7b_q8_f32_codec", displayName = "1.7B Base · Q8_0 + códec F32",
            storageGroup = "f32_codec", quantized = true, talker = talker17Q8, tokenizer = tokenizerF32,
        ),
        compactQ4,
        ModelVariant(
            id = "0_6b_bf16", displayName = "0.6B Base · BF16 sin cuantizar", storageGroup = "bf16", quantized = false,
            talker = file("qwen-talker-0.6b-base-BF16.gguf", 1_841_716_288L,
                "f0070d96aa4e1a437e2963cc2925b0c9b1e307e334faa36c2120f39fc0b729eb"),
            tokenizer = tokenizerBf16,
        ),
        ModelVariant(
            id = "1_7b_q4_k_m", displayName = "1.7B Base · Q4_K_M", storageGroup = "q4_k_m", quantized = true,
            talker = talker17Q4,
            tokenizer = tokenizerQ4,
        ),
        ModelVariant(
            id = "1_7b_q4_bf16_codec", displayName = "1.7B Base · Q4_K_M + códec BF16",
            storageGroup = "q4_bf16_codec", quantized = true,
            talker = talker17Q4,
            tokenizer = tokenizerBf16,
        ),
        ModelVariant(
            id = "1_7b_bf16", displayName = "1.7B Base · BF16 sin cuantizar", storageGroup = "bf16", quantized = false,
            talker = file("qwen-talker-1.7b-base-BF16.gguf", 3_876_199_616L,
                "7f4567113f3aa07e842fac6d17a10a98cf3d0068c0871ac245ac9befc63affa5"),
            tokenizer = tokenizerBf16,
        ),
    )

    private val comparisonVariants = listOf(
        ModelVariant(
            id = "1_7b_q8_bf16_codec", displayName = "1.7B Base · Q8_0 + códec BF16 · experimental",
            storageGroup = "q8_bf16_codec", quantized = true, talker = talker17Q8, tokenizer = tokenizerBf16,
        ),
        ModelVariant(
            id = "1_7b_q4_q8_codec", displayName = "1.7B Base · Q4_K_M + códec Q8_0 · experimental",
            storageGroup = "q4_q8_codec", quantized = true, talker = talker17Q4, tokenizer = tokenizerQ8,
        ),
    )

    private const val LLAMA_BASE = "https://huggingface.co/super-libre/Qwen3-TTS-12Hz-1.7B-Base-GGUF/resolve/5d51923072c335defc0c3ba0139d5f84d575bc9b"
    private const val LLAMA_MODEL = "Qwen3-TTS-12Hz-1.7B-Base-Q4_K_M.gguf"
    private const val LLAMA_AUDIO = "mmproj-Qwen3-TTS-12Hz-1.7B-Base-bf16.gguf"

    val variants = baseVariants + comparisonVariants + listOf(
        ModelVariant(
            id = "llama17q4", displayName = "Qwen 1.7B Q4 · llama.cpp · experimental",
            storageGroup = "llama17q4", quantized = true,
            talker = ModelFile(LLAMA_MODEL, "$LLAMA_BASE/$LLAMA_MODEL",
                1035971392L, "313d29d9a219529acdb7a656745311f0ea532a3b5504f413ae2150ec23a8a691"),
            tokenizer = ModelFile(LLAMA_AUDIO, "$LLAMA_BASE/$LLAMA_AUDIO",
                840288032L, "7b546af3ea07ee0a0db4233164a34e709a779e3940479217f25533c6ce89f8f2"),
        ),
        ModelVariant(
            id = "cosy3", displayName = "CosyVoice 3 · 0.5B Q4 · experimental", storageGroup = "cosy3", quantized = true,
            talker = ModelFile("CosyVoice3-2512_Q4_K_M.gguf",
                "https://huggingface.co/Lourdle/Fun-CosyVoice3-0.5B-2512-GGUF/resolve/ab01740bbbfcc059fd748163787554f7c8977e64/CosyVoice3-2512_Q4_K_M.gguf",
                629141792L, "eb40867e270abdcde4ea958e634d5932702e16545d46336659fed9f8f462bc02"),
            tokenizer = ModelFile("campplus.int8.onnx",
                "https://huggingface.co/Lourdle/Fun-CosyVoice3-0.5B-2512-GGUF/resolve/ab01740bbbfcc059fd748163787554f7c8977e64/frontend-onnx/campplus.int8.onnx",
                8654637L, "96b05369863f6cad4a3905206bb376915c2d61af0db16508eeaf2910a0c8a80a"),
            auxiliary = listOf(
                ModelFile("speech_tokenizer_v3.int8.onnx",
                "https://huggingface.co/Lourdle/Fun-CosyVoice3-0.5B-2512-GGUF/resolve/ab01740bbbfcc059fd748163787554f7c8977e64/frontend-onnx/speech_tokenizer_v3.int8.onnx",
                244237335L, "d7caa04fbc2f54af196906469471b607ce2594b7e92ac07dddfb315103a74c72"),
            ),
        ),
    )

    fun variantById(id: String): ModelVariant =
        variants.firstOrNull { it.id == id } ?: defaultVariant
}
