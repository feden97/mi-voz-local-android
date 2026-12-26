package com.qwen.tts.android.data

import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.CancellationException

internal enum class ReviewMode(val label: String) {
    OFF("Sin revisión"), FLAG("Señalar diferencias"), RETRY("Corregir omisiones y repeticiones")
}

internal object SpeechReview {
    data class Score(val edits: Int, val missing: Int, val extra: Int, val repeated: Boolean) {
        val retry get() = missing >= 2 || extra >= 2 || repeated
        val message get() = when {
            edits == 0 -> ""
            repeated -> "posible repetición"
            missing > 0 -> "posible omisión ($missing)"
            extra > 0 -> "posibles palabras extra ($extra)"
            else -> "palabras distintas ($edits)"
        }
    }

    private val small = ("cero uno dos tres cuatro cinco seis siete ocho nueve diez once doce trece catorce " +
        "quince dieciseis diecisiete dieciocho diecinueve veinte veintiuno veintidos veintitres veinticuatro " +
        "veinticinco veintiseis veintisiete veintiocho veintinueve").split(' ')
    private val tens = "cero diez veinte treinta cuarenta cincuenta sesenta setenta ochenta noventa".split(' ')
    private val hundreds = "cero ciento doscientos trescientos cuatrocientos quinientos seiscientos setecientos ochocientos novecientos".split(' ')
    private fun number(n: Int): String = when {
        n < 30 -> small[n]
        n < 100 -> tens[n / 10] + if (n % 10 == 0) "" else " y " + small[n % 10]
        n == 100 -> "cien"
        n < 1000 -> hundreds[n / 100] + if (n % 100 == 0) "" else " " + number(n % 100)
        n < 1_000_000 -> (if (n < 2000) "mil" else number(n / 1000) + " mil") +
            if (n % 1000 == 0) "" else " " + number(n % 1000)
        else -> n.toString()
    }

    private val marks = Regex("\\p{M}+")
    private val words = Regex("[\\p{L}]+|[0-9]+")
    fun tokens(text: String): List<String> {
        val plain = Normalizer.normalize(text.lowercase(Locale.ROOT).replace("ñ", "¤"), Normalizer.Form.NFD)
            .replace(marks, "").replace("¤", "ñ").replace("%", " por ciento ")
        return words.findAll(plain).flatMap {
            val n = it.value.toIntOrNull()
            if (n != null && it.value.length <= 6) number(n).split(' ') else listOf(it.value)
        }.take(800).toList()
    }

    fun compare(expected: String, heard: String): Score {
        val a = tokens(expected)
        val b = tokens(heard)
        val d = Array(a.size + 1) { IntArray(b.size + 1) }
        for (i in a.indices) d[i + 1][0] = i + 1
        for (j in b.indices) d[0][j + 1] = j + 1
        for (i in a.indices) for (j in b.indices) {
            d[i + 1][j + 1] = if (a[i] == b[j]) d[i][j]
                else 1 + minOf(d[i][j], d[i + 1][j], d[i][j + 1])
        }
        var i = a.size
        var j = b.size
        var missing = 0
        var extra = 0
        var repeated = false
        while (i > 0 || j > 0) {
            when {
                i > 0 && j > 0 && (a[i-1] == b[j-1] || d[i][j] == d[i-1][j-1] + 1) -> { i--; j-- }
                i > 0 && d[i][j] == d[i-1][j] + 1 -> { missing++; i-- }
                else -> {
                    extra++
                    if (b.getOrNull(j) == b[j-1] || b.getOrNull(j-2) == b[j-1]) repeated = true
                    j--
                }
            }
        }
        return Score(d[a.size][b.size], missing, extra, repeated)
    }

    data class Take<T>(val value: T, val score: Score?, val reason: String = "") {
        val message get() = score?.message ?: reason
    }

    // Finish the current receipt before propagating a stop during optional work.
    class PendingStop {
        private var cause: IllegalStateException? = null
        fun rethrow() { cause?.let { throw it } }

        fun <T> optional(block: () -> T): T? = try {
            block()
        } catch (error: IllegalStateException) {
            if (error !is NarrationCooling.Timeout && error !is CancellationException) throw error
            cause = error
            null
        }
    }

    fun <T> best(mode: ReviewMode, stop: PendingStop? = null, generate: (Int) -> Take<T>): Take<T> {
        var best = generate(0)
        if (mode == ReviewMode.RETRY) for (attempt in 1..2) {
            val previous = best.score ?: break
            if (!previous.retry) break
            val next = if (stop == null) generate(attempt) else stop.optional { generate(attempt) } ?: break
            val score = next.score ?: break
            if (score.edits < previous.edits ||
                (score.edits == previous.edits && !score.retry && previous.retry)) best = next
        }
        return best
    }
}
