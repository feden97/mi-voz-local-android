package com.qwen.tts.android.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QwenModelCatalogTest {
    @Test
    fun eachNativeSearchDirectoryContainsExactlyOneTokenizerPrecision() {
        // The C++ runtime prefers BF16 over Q4 regardless of the selected talker.
        // Mixing both codecs into one folder would silently change the Q4 workload.
        QwenModel.variants.groupBy { it.storageGroup }.values.forEach { group ->
            assertEquals(1, group.map { it.tokenizer }.distinct().size)
            assertEquals(1, group.map { it.quantized }.distinct().size)
        }
        assertEquals(8, QwenModel.variants.map { it.storageGroup }.distinct().size)
        val hybrid = QwenModel.variantById("1_7b_q4_bf16_codec")
        assertEquals(QwenModel.variantById("1_7b_q4_k_m").talker, hybrid.talker)
        assertEquals(QwenModel.variantById("1_7b_bf16").tokenizer, hybrid.tokenizer)
        assertTrue(hybrid.storageGroup != QwenModel.variantById("1_7b_q4_k_m").storageGroup)
        assertTrue(hybrid.storageGroup != QwenModel.variantById("1_7b_bf16").storageGroup)
    }

    @Test
    fun downloadsStayOnThePinnedRuntimeFormatAndHaveIndependentHashes() {
        val files = QwenModel.variants.filterNot { it.alternative }.flatMap { it.files }.distinct()
        assertEquals(9, files.size) // Five talkers, four shared codecs.
        assertEquals(files.size, files.map { it.sha256 }.distinct().size)
        files.forEach { file ->
            assertTrue(file.sha256.matches(Regex("[0-9a-f]{64}")))
            assertTrue(file.url.contains("/resolve/${QwenModel.REVISION}/${file.name}"))
            assertTrue(file.sizeBytes > 0)
        }
    }

    @Test
    fun alternativeModelsIncludeTheirEncodersAndPinnedDownloads() {
        val models = QwenModel.variants.filter { it.alternative }
        assertEquals(mapOf("neu_es" to 4, "cosy3" to 3), models.associate { it.id to it.files.size })
        assertEquals(7, models.flatMap { it.files }.map { it.sha256 }.distinct().size)
        models.forEach { model ->
            assertEquals(model.id, model.storageGroup)
            model.files.forEach {
                assertTrue(it.sha256.matches(Regex("[0-9a-f]{64}")))
                assertTrue(it.url.contains(Regex("/resolve/[0-9a-f]{40}/")))
                assertTrue(it.url.endsWith("/" + it.name))
                assertTrue(it.sizeBytes > 0)
            }
            val original = "Hola, ¿cómo estás? ".repeat(40)
            val pieces = TextChunks.split(original, model.chunkLimit)
            assertEquals(original, pieces.joinToString(""))
            assertTrue(pieces.all { it.length <= 160 })
        }
    }

    @Test
    fun spanishPhonesUseWrittenAccentsAndDigraphs() {
        assertEquals("ˈola, mˈundo.", SpanishPhones.convert("Hola, mundo."))
        assertEquals("kˈeso", SpanishPhones.convert("queso"))
        assertEquals("kafˈe", SpanishPhones.convert("café"))
        assertEquals("nˈotʃe", SpanishPhones.convert("noche"))
    }

    @Test
    fun downloadSizesUseLongsAndIncludeTheCodec() {
        assertEquals(1_276_168_160L, QwenModel.defaultVariant.totalBytes)
        assertEquals(883_879_808L, QwenModel.variantById("q4_k_m").totalBytes)
        assertEquals(1_474_220_000L, QwenModel.variantById("1_7b_q4_k_m").totalBytes)
        assertEquals(2_200_696_672L, QwenModel.variantById("0_6b_bf16").totalBytes)
        assertEquals(4_235_180_000L, QwenModel.variantById("1_7b_bf16").totalBytes)
        assertEquals(1_578_225_632L, QwenModel.variantById("1_7b_q4_bf16_codec").totalBytes)
        assertEquals(2_438_428_640L, QwenModel.variantById("1_7b_q8_bf16_codec").totalBytes)
        assertEquals(1_510_395_872L, QwenModel.variantById("1_7b_q4_q8_codec").totalBytes)
    }

    @Test
    fun comparisonVariantsChangeOneComponentAtATime() {
        val hybrid = QwenModel.variantById("1_7b_q4_bf16_codec")
        val q8Talker = QwenModel.variantById("1_7b_q8_bf16_codec")
        val q8Codec = QwenModel.variantById("1_7b_q4_q8_codec")
        assertEquals(hybrid.tokenizer, q8Talker.tokenizer)
        assertEquals(hybrid.talker, q8Codec.talker)
        assertTrue(hybrid.talker != q8Talker.talker)
        assertTrue(hybrid.tokenizer != q8Codec.tokenizer)
        assertEquals(QwenModel.defaultVariant.id, QwenModel.variantById("unknown").id)
    }

    @Test
    fun f32DefaultKeepsLegacyVariantsAndTheQ8OptionKeepsItsTalker() {
        val compact = QwenModel.variantById("q4_k_m")
        val f32 = QwenModel.defaultVariant
        val q8F32 = QwenModel.variantById("1_7b_q8_f32_codec")
        assertEquals(compact.talker, f32.talker)
        assertTrue(compact.storageGroup != f32.storageGroup)
        assertEquals(QwenModel.variantById("1_7b_q8_bf16_codec").talker, q8F32.talker)
        assertEquals(f32.tokenizer, q8F32.tokenizer)
    }
}
