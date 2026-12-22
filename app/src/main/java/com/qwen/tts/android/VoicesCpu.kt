package com.qwen.tts.android

import com.qwen.tts.android.data.CosySettings
import com.qwen.tts.android.data.VoicePromptFiles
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

    private external fun setResident(enabled: Boolean)

    fun <T> withResidentModel(enabled: Boolean, block: () -> T): T {
        if (!enabled) return block()
        native
        setResident(true)
        return try { block() } finally { setResident(false) }
    }

    private external fun render(
        directory: String, samples: FloatArray?, transcript: String,
        line: String, threads: Int, seed: Int, cancelled: AtomicBoolean,
        cache: String, steps: Int, speed: Float, instruction: String,
    ): FloatArray?

    fun synthesize(
        variant: ModelVariant, directory: File, reference: File, transcript: String,
        line: String, threads: Int, sampling: ResolvedGenerationSampling, index: Int, cancelled: AtomicBoolean, settings: CosySettings,
    ): FloatArray {
        check(variant.cosy)
        require(transcript.isNotBlank()) { "Agregá la transcripción de la voz en Opciones de generación." }
        val instruction = settings.instruction()
        val cache = VoicePromptFiles.cosyFile(reference, variant, transcript)
        fun generate(samples: FloatArray?) = render(directory.absolutePath, samples, transcript.trim(),
            line.trim(), threads, sampling.seedForChunk(index), cancelled, cache.absolutePath,
            settings.steps, settings.speed, instruction)
        try {
            native
            if (cache.isFile && cache.length() in 1L..4_194_304L) {
                generate(null)?.let { return it }
            }
            return checkNotNull(generate(ReferenceWave.read16k(reference))) { "No se pudo generar la voz." }
        } catch (e: UnsatisfiedLinkError) {
            throw IllegalStateException("El motor de CPU no se pudo iniciar.", e)
        }
    }
}
