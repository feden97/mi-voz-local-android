package com.qwen.tts.android.data

import java.io.File
import java.util.Properties
import java.util.concurrent.CancellationException
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class NarrationRecoveryTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun recoveryRebuildsExactlyAndSkipsUncommittedData() {
        val root = temp.newFolder("narration-jobs")
        val parts = listOf("Primera línea.", "Última línea.")
        val job = NarrationJob.create(root, parts, Properties().apply { setProperty("seed", "47") })
        val one = floatArrayOf(-1f, 0f, 0.25f)
        val two = floatArrayOf(0.99f, -0.25f)
        job.commit(0, one, 900L, 47L, "revisar")
        File(job.folder, "1.wav").writeBytes(byteArrayOf(1,2))
        File(job.folder, "meta.tmp").writeText("broken")
        val restored = NarrationJob.pending(root).single()
        assertEquals(1, restored.completed)
        assertEquals(parts[1], restored.chunk(1))
        assertEquals("47", restored.settings.getProperty("seed"))
        restored.commit(1, two, 80L, 99L, "")
        val expected = temp.newFile()
        val actual = temp.newFile()
        StreamingWavWriter(expected).use { it.append(one, 24000); it.append(two, 24000) }
        StreamingWavWriter(actual).use {
            assertEquals(NarrationJob.Part(900, 47, "revisar"), restored.restore(0, it))
            assertEquals(NarrationJob.Part(80, 99, ""), restored.restore(1, it))
        }
        assertArrayEquals(expected.readBytes(), actual.readBytes())
        restored.discard()
        assertTrue(NarrationJob.pending(root).isEmpty())
        assertTrue(actual.exists())
    }

    @Test fun corruptedAudioIsNotSilentlyAppended() {
        val root = temp.newFolder("narration-jobs")
        val job = NarrationJob.create(root, listOf("a","b"), Properties())
        job.commit(0, floatArrayOf(0.4f), 3, 4, "")
        File(job.folder,"0.wav").writeBytes(ByteArray(46))
        StreamingWavWriter(temp.newFile()).use {
            assertThrows(IllegalStateException::class.java) { job.restore(0, it) }
            assertEquals(0L, it.sampleCount)
        }
    }

    @Test fun coolingTimeoutBeforeReviewKeepsGeneratedAudioAndReceipt() {
        val root = temp.newFolder("narration-jobs")
        val job = NarrationJob.create(root, listOf("a", "b"), Properties())
        val stop = SpeechReview.PendingStop()
        val audio = floatArrayOf(0.5f)
        val take = SpeechReview.best(ReviewMode.RETRY, stop) { attempt ->
            assertEquals(0, attempt)
            stop.optional<SpeechReview.Take<FloatArray>> { throw NarrationCooling.Timeout() }
                ?: SpeechReview.Take(audio, null, "revisar a mano")
        }
        job.commit(0, take.value, 50, 10, take.message)
        assertThrows(NarrationCooling.Timeout::class.java) { stop.rethrow() }
        val restored = NarrationJob.pending(root).single()
        assertEquals(1, restored.completed)
        StreamingWavWriter(temp.newFile()).use {
            assertEquals("revisar a mano", restored.restore(0, it).review)
            assertEquals(1L, it.sampleCount)
        }
    }

    @Test fun optionalRetryPreservesBestTakeButInitialStopAndUnrelatedErrorsPropagate() {
        val stop = SpeechReview.PendingStop()
        val best = SpeechReview.best(ReviewMode.RETRY, stop) { attempt ->
            if (attempt == 2) throw CancellationException()
            SpeechReview.Take(attempt, SpeechReview.Score(3 - attempt, 2, 0, false))
        }
        assertEquals(1, best.value)
        assertThrows(CancellationException::class.java) { stop.rethrow() }
        assertThrows(CancellationException::class.java) {
            SpeechReview.best<Int>(ReviewMode.RETRY, SpeechReview.PendingStop()) { throw CancellationException() }
        }
        assertThrows(IllegalStateException::class.java) {
            SpeechReview.PendingStop().optional<Unit> { error("unrelated failure") }
        }
    }

    @Test fun normalizedComparisonAndUncertainty() {
        assertEquals(0, SpeechReview.compare("¡Son 32 años, María!", "Son treinta y dos años maria").edits)
        assertFalse(SpeechReview.compare("mi casa", "mi taza").retry)
        assertTrue(SpeechReview.compare("mi casa es azul", "mi azul").retry)
        assertTrue(SpeechReview.compare("mi casa", "mi mi casa").retry)
        assertTrue(SpeechReview.compare("camino despacio", "").retry)
        assertEquals(1, SpeechReview.compare("año", "ano").edits)
    }

    @Test fun retriesStopAtTwoKeepBestAndChangeSeed() {
        val sampling = ResolvedGenerationSampling(.9f, 42, "fixed")
        val seeds = mutableSetOf<Int>()
        val take = SpeechReview.best(ReviewMode.RETRY) { attempt ->
            seeds += sampling.forAttempt(1, attempt).seedForChunk(1)
            val edits = listOf(4, 2, 3)[attempt]
            SpeechReview.Take(attempt, SpeechReview.Score(edits, edits, 0, false))
        }
        assertEquals(1, take.value)
        assertEquals(3, seeds.size)
        assertTrue(sampling.seedForChunk(1) in seeds)
        for (mode in ReviewMode.entries) {
            var calls = 0
            SpeechReview.best(mode) { SpeechReview.Take(calls++, SpeechReview.Score(0,0,0,false)) }
            assertEquals(1, calls)
        }
    }
}
