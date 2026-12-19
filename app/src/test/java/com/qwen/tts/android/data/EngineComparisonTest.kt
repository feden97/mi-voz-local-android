package com.qwen.tts.android.data

import com.qwen.tts.android.LlamaTts
import com.qwen.tts.android.comparisonCandidates
import com.qwen.tts.android.data.db.GenerationEntity
import org.junit.Assert.*
import org.junit.Test

class EngineComparisonTest {
    @Test fun fullReferenceEncoderIsPinnedAndIsolated() {
        val llama = QwenModel.variantById("llama17q4")
        assertTrue(llama.llama && llama.alternative && !llama.cosy)
        assertEquals(840288032L, llama.tokenizer.sizeBytes)
        assertEquals(1876259424L, llama.totalBytes)
        assertEquals("es", LlamaTts.language(2054))
        assertEquals("en", LlamaTts.language(2050))
        assertThrows(IllegalStateException::class.java) { LlamaTts.language(-1) }
        assertTrue(QwenModel.variants.none { it.id != llama.id && it.storageGroup == llama.storageGroup })
    }

    @Test fun rankingUsesSpokenTextThenVoiceAndExcludesSelf() {
        val source = GenerationEntity(1, "1", "voice", "test", "a", 24000, 24000, 500, readingText = "uno")
        val unrelated = source.copy(generationId = 2, readingText = "otro", voiceId = "different")
        val sameVoice = unrelated.copy(generationId = 3, voiceId = source.voiceId)
        val sameText = source.copy(generationId = 4, voiceId = "different")
        val both = source.copy(generationId = 5, text = "uno", readingText = null)
        val result = comparisonCandidates(source, listOf(source, unrelated, sameVoice, sameText, both))
        assertEquals(listOf(5L,4L,3L,2L), result.map { it.generationId })
    }
}
