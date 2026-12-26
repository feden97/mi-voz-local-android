package com.qwen.tts.android

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import android.os.SystemClock
import com.qwen.tts.android.data.GenerationDiagnostics
import com.qwen.tts.android.data.NarrationCooling
import java.util.concurrent.CancellationException

internal class NarrationMonitor(
    private val app: Context,
    private val diagnostics: GenerationDiagnostics,
    private val maximumThreads: Int,
    private val cancelled: () -> Boolean,
    private val display: (pause: String?, threads: Int) -> Unit,
) {
    private val policy = NarrationCooling(maximumThreads)
    private var currentThreads = maximumThreads

    private fun read(): NarrationCooling.Reading {
        val status = runCatching { app.getSystemService(PowerManager::class.java)?.currentThermalStatus }.getOrNull()
        val load = when {
            status == null || status < 0 -> null
            status >= PowerManager.THERMAL_STATUS_MODERATE -> NarrationCooling.Load.MODERATE_OR_HIGHER
            status == PowerManager.THERMAL_STATUS_LIGHT -> NarrationCooling.Load.LIGHT
            else -> NarrationCooling.Load.NORMAL
        }
        val temperature = runCatching {
            app.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                ?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
                ?.takeIf { it in -500..1500 }
        }.getOrNull()
        return NarrationCooling.Reading(load, temperature)
    }

    fun await(): Int {
        val start = SystemClock.elapsedRealtime()
        var paused = false
        try {
            val threads = policy.await(::read, SystemClock::elapsedRealtime, Thread::sleep, cancelled) { pause ->
                if (!paused) {
                    diagnostics.setPhase("cooling")
                    diagnostics.event("thermal_pause")
                    diagnostics.capture("thermal_pause", true)
                    paused = true
                }
                val battery = pause.reading.batteryTenths?.let { " · batería %.1f °C".format(it / 10.0) }.orEmpty()
                display("Pausa por temperatura · ${pause.elapsedMillis / 1000} s$battery", currentThreads)
            }
            if (paused) diagnostics.event("thermal_resume")
            if (threads != currentThreads) diagnostics.event("thermal_threads_$threads")
            currentThreads = threads
            return threads
        } catch (cancel: CancellationException) {
            if (paused) diagnostics.event("thermal_pause_cancelled")
            throw cancel
        } catch (error: NarrationCooling.Timeout) {
            if (paused) diagnostics.event("thermal_timeout")
            throw error
        } finally {
            if (paused) diagnostics.stage("thermal_pause", SystemClock.elapsedRealtime() - start)
            display(null, currentThreads)
        }
    }
}
