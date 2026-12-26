package com.qwen.tts.android.data

import java.util.concurrent.CancellationException

/** One controller per narration. All checks run between synchronous native calls. */
internal class NarrationCooling(private val requestedThreads: Int) {
    enum class Load { NORMAL, LIGHT, MODERATE_OR_HIGHER }
    data class Reading(val load: Load?, val batteryTenths: Int?)
    data class Pause(val reading: Reading, val elapsedMillis: Long)

    class Timeout : IllegalStateException(
        "No se pudo confirmar que el teléfono se enfrió. Podés reanudar la narración en Estudio."
    )
    private var batteryWarm = false
    private var androidWarm = false

    /** Keep the native session on its IO worker, including while paused. */
    fun await(
        read: () -> Reading,
        now: () -> Long,
        sleep: (Long) -> Unit,
        cancelled: () -> Boolean,
        onPause: (Pause) -> Unit,
    ): Int {
        val start = now()
        var waitingForBattery = false
        var waitingForAndroid = false
        var coolSince: Long? = null
        while (true) {
            if (cancelled()) throw CancellationException("Generación cancelada")
            val reading = read()
            val time = now()
            val temp = reading.batteryTenths
            val load = reading.load
            // Each sensor clears only its own restriction. Hysteresis avoids
            // repeatedly rebuilding CosyVoice when the battery is near 37 °C.
            if (temp != null) {
                if (temp >= 380) waitingForBattery = true
                if (temp >= 370) batteryWarm = true
                if (temp <= 360) batteryWarm = false
            }
            if (load != null) {
                if (load == Load.MODERATE_OR_HIGHER) waitingForAndroid = true
                androidWarm = load != Load.NORMAL
            }
            if (!waitingForBattery && !waitingForAndroid) break
            // A missing reading from the sensor that triggered a pause is not a cooldown.
            val cool = (temp?.let { it <= 370 } ?: !waitingForBattery) &&
                (load?.let { it != Load.MODERATE_OR_HIGHER } ?: !waitingForAndroid)
            coolSince = if (cool) coolSince ?: time else null
            if (coolSince != null && time - coolSince >= STABLE_MILLIS) break
            val elapsed = time - start
            if (elapsed >= LIMIT_MILLIS) throw Timeout()
            onPause(Pause(reading, elapsed))
            sleep(1_000L)
        }
        return if (batteryWarm || androidWarm || waitingForBattery || waitingForAndroid)
            minOf(3, requestedThreads) else requestedThreads
    }

    companion object {
        const val STABLE_MILLIS = 15_000L
        const val LIMIT_MILLIS = 300_000L
    }
}
