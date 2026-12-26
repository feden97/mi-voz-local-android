package com.qwen.tts.android.data

import com.qwen.tts.android.data.NarrationCooling.Load
import com.qwen.tts.android.data.NarrationCooling.Reading
import java.util.concurrent.CancellationException
import org.junit.Assert.*
import org.junit.Test

class NarrationCoolingTest {
    private class Phone(threads: Int = 5) {
        val policy = NarrationCooling(threads)
        var millis = 0L
        var cancelAt = Long.MAX_VALUE
        val pauses = mutableListOf<Long>()

        fun run(read: (seconds: Long) -> Reading) = policy.await(
            { read(millis / 1000L) }, { millis }, { millis += it }, { millis >= cancelAt },
        ) { pauses.add(it.elapsedMillis) }
    }

    @Test fun hysteresisRespectsSelectedMaximumAndRecovers() {
        val phone = Phone()
        assertEquals(5, phone.run { Reading(null, null) })
        assertEquals(5, phone.run { Reading(Load.NORMAL, 369) })
        assertEquals(3, phone.run { Reading(Load.NORMAL, 370) })
        assertEquals(3, phone.run { Reading(Load.NORMAL, null) })
        assertEquals(3, phone.run { Reading(Load.NORMAL, 365) })
        assertEquals(5, phone.run { Reading(Load.NORMAL, 360) })
        assertEquals(3, phone.run { Reading(Load.LIGHT, 320) })
        assertEquals(3, phone.run { Reading(null, 355) })
        assertEquals(2, Phone(2).run { Reading(Load.LIGHT, 379) })
        assertTrue(phone.pauses.isEmpty())
    }

    @Test fun batteryPauseRequiresFifteenStableSecondsAndRestartsAfterRebound() {
        val phone = Phone()
        assertEquals(3, phone.run { t ->
            Reading(Load.NORMAL, when (t) {
                0L -> 380
                1L -> 379
                7L -> 371
                else -> 370
            })
        })
        assertEquals(23_000L, phone.millis)
        assertEquals(0L, phone.pauses.first())
        assertEquals(22_000L, phone.pauses.last())
    }

    @Test fun androidAloneCanPauseEvenWithoutBatterySensor() {
        val phone = Phone()
        assertEquals(3, phone.run { Reading(if (it < 2L) Load.MODERATE_OR_HIGHER else Load.LIGHT, null) })
        assertEquals(17_000L, phone.millis)
    }

    @Test fun bothTriggersMustRecoverAndAStaleSensorCannotResume() {
        val phone = Phone()
        val limit = assertThrows(IllegalStateException::class.java) {
            phone.run { t ->
                when (t) {
                    0L -> Reading(Load.MODERATE_OR_HIGHER, 350)
                    1L -> Reading(Load.NORMAL, 381)
                    else -> Reading(Load.NORMAL, null)
                }
            }
        }
        assertTrue(limit.message.orEmpty().contains("reanudar"))
        assertEquals(300_000L, phone.millis)
        val lost = Phone()
        assertThrows(IllegalStateException::class.java) {
            lost.run { Reading(if (it == 0L) Load.MODERATE_OR_HIGHER else null, 340) }
        }
    }

    @Test fun cancellationWorksBeforeAndDuringCooling() {
        val phone = Phone()
        phone.cancelAt = 0L
        assertThrows(CancellationException::class.java) { phone.run { error("unexpected read") } }
        phone.cancelAt = 4_000L
        assertThrows(CancellationException::class.java) { phone.run { Reading(null, 380) } }
        assertEquals(4_000L, phone.millis)
        assertEquals(4, phone.pauses.size)
    }
}
