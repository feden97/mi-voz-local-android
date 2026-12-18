package com.qwen.tts.android

import com.qwen.tts.android.data.ModelVariant
import com.qwen.tts.android.data.ReferenceWave
import com.qwen.tts.android.data.ResolvedGenerationSampling
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

internal object VoicesCpu {
    private val native by lazy {
        System.loadLibrary("onnxruntime")
        System.loadLibrary("voices_cpu")
    }

    private external fun render(
        directory: String, samples: FloatArray, transcript: String,
        line: String, threads: Int, seed: Int, cancelled: AtomicBoolean,
    ): FloatArray

    fun synthesize(
        variant: ModelVariant, directory: File, reference: File, transcript: String,
        line: String, threads: Int, sampling: ResolvedGenerationSampling, index: Int, cancelled: AtomicBoolean,
    ): FloatArray {
        check(variant.alternative)
        require(transcript.isNotBlank()) { "Agregá la transcripción de la voz en Opciones de generación." }
        val samples = ReferenceWave.read16k(reference)
        try {
            native
            return render(directory.absolutePath, samples, transcript.trim(), line.trim(),
                threads, sampling.seedForChunk(index), cancelled)
        } catch (e: UnsatisfiedLinkError) {
            throw IllegalStateException("El motor de CPU no se pudo iniciar.", e)
        }
    }
}
