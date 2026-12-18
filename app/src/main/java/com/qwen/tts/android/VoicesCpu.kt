package com.qwen.tts.android

import com.qwen.tts.android.data.ModelVariant
import com.qwen.tts.android.data.ReferenceWave
import com.qwen.tts.android.data.ResolvedGenerationSampling
import com.qwen.tts.android.data.SpanishPhones
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

internal object VoicesCpu {
    private val native by lazy {
        System.loadLibrary("onnxruntime")
        System.loadLibrary("voices_cpu")
    }

    private external fun render(
        spanish: Boolean, directory: String, samples: FloatArray, transcript: String,
        line: String, threads: Int, seed: Int, temperature: Float, cancelled: AtomicBoolean,
    ): FloatArray

    fun synthesize(
        variant: ModelVariant, directory: File, reference: File, transcript: String,
        line: String, threads: Int, sampling: ResolvedGenerationSampling, index: Int, cancelled: AtomicBoolean,
    ): FloatArray {
        check(variant.alternative)
        require(transcript.isNotBlank()) { "Agregá la transcripción de la voz en Opciones de generación." }
        val samples = ReferenceWave.read16k(reference)
        val neu = variant.id == "neu_es"
        require(!neu || samples.size <= 16_000 * 16) { "NeuTTS necesita una referencia de hasta 16 segundos. Probá con 6 a 10 segundos." }
        fun prepare(value: String) = if (neu) SpanishPhones.convert(value) else value.trim()
        try {
            native
            return render(neu, directory.absolutePath, samples, prepare(transcript), prepare(line),
                threads, sampling.seedForChunk(index), sampling.temperature, cancelled)
        } catch (e: UnsatisfiedLinkError) {
            throw IllegalStateException("El motor de CPU no se pudo iniciar.", e)
        }
    }
}
