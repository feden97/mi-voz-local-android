package com.qwen.tts.android.data

import org.junit.Assert.*
import org.junit.Test

class CosySettingsTest {
    @Test fun defaultsAndRestoredSettings() {
        val settings = CosySettings.restore(4, 999, "INVALID", null)
        assertEquals(CosySettings(), settings)
        assertEquals(3, settings.steps)
        assertEquals(1f, settings.speed, 0f)
        assertEquals("", settings.instruction())
        val restored = CosySettings.restore(5, 112, "CUSTOM", "  Speak softly.  ")
        assertEquals(5, restored.steps)
        assertEquals(1.12f, restored.speed, 0f)
        assertEquals("Speak softly.", restored.instruction())
        assertEquals("", restored.copy(style = CosyStyle.NATURAL).instruction())
        assertNotEquals("", restored.copy(style = CosyStyle.HAPPY).instruction())
    }

    @Test fun invalidInstructions() {
        for (bad in listOf("", " ", "<|endofprompt|>", "x".repeat(201), "a\u0000b")) {
            assertThrows(IllegalArgumentException::class.java) {
                CosySettings(style = CosyStyle.CUSTOM, custom = bad).instruction()
            }
        }
    }
}
