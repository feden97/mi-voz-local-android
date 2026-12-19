package com.qwen.tts.android

import com.qwen.tts.android.data.ModelVariant
import com.qwen.tts.android.data.ReferenceWave
import com.qwen.tts.android.data.ResolvedGenerationSampling
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

internal object LlamaTts {
    private val library by lazy { System.loadLibrary("llama_tts_cpu") }

    // Use standard UTF-8, not JNI modified UTF-8, including supplementary characters.
    private external fun render(
        model: ByteArray, projector: ByteArray, reference: ByteArray, transcript: ByteArray,
        text: ByteArray, language: ByteArray, threads: Int, seed: Int, temperature: Float,
        cancelled: AtomicBoolean,
    ): FloatArray

    fun language(id: Int) = when (id) {
        2050 -> "en"
        2053 -> "de"
        2054 -> "es"
        2061 -> "fr"
        2055 -> "zh"
        2058 -> "ja"
        2064 -> "ko"
        2069 -> "ru"
        else -> error("Elegí un idioma compatible con llama.cpp.")
    }

    fun synthesize(
        variant: ModelVariant, directory: File, reference: File, transcript: String, text: String,
        languageId: Int, threads: Int, sampling: ResolvedGenerationSampling, index: Int,
        cancelled: AtomicBoolean,
    ): FloatArray {
        check(variant.llama)
        require(transcript.isNotBlank()) { "Agregá la transcripción de la voz en Opciones de generación." }
        require('\u0000' !in text) { "El texto contiene caracteres no válidos." }
        try {
            library
            return ReferenceWave.withIclReference(reference, maxSeconds = 30) { prepared ->
                render(File(directory, variant.talker.name).absolutePath.encodeToByteArray(),
                    File(directory, variant.tokenizer.name).absolutePath.encodeToByteArray(),
                    prepared.absolutePath.encodeToByteArray(), transcript.trim().encodeToByteArray(),
                    text.trim().encodeToByteArray(), language(languageId).encodeToByteArray(),
                    threads, sampling.seedForChunk(index), sampling.temperature, cancelled)
            }
        } catch (e: UnsatisfiedLinkError) {
            throw IllegalStateException("No se pudo iniciar llama.cpp en esta CPU.", e)
        }
    }
}
