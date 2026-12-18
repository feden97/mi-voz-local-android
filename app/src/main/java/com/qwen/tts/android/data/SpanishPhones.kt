package com.qwen.tts.android.data

/** Lightweight Spanish spelling-to-IPA rules for the phoneme-based NeuTTS Nano checkpoint. */
internal object SpanishPhones {
    private const val vowels = "aeiouáéíóúü"
    private const val accents = "áéíóú"
    private val words = Regex("[a-záéíóúüñ]+")
    private val digits = "cero uno dos tres cuatro cinco seis siete ocho nueve".split(" ")
    private val weak = setOf("la", "el", "los", "las", "de", "del", "en", "por", "un", "a", "al", "su", "y", "que", "con", "se", "me", "te")

    fun convert(text: String): String {
        val plain = Regex("[0-9]").replace(text.lowercase()) { " " + digits[it.value.toInt()] + " " }
            .replace(Regex("[^a-záéíóúüñ.,!?;:…-]"), " ").replace(Regex("\\s+"), " ").trim()
        require(words.containsMatchIn(plain)) { "Escribí una frase en español." }
        return words.replace(plain) { word(it.value) }
    }

    private fun word(raw: String): String {
        if (raw == "y") return "i"
        val w = raw.replace("ch", "č").replace("ll", "ʝ").replace("rr", "R")
            .replace(Regex("qu(?=[eéií])"), "k").replace(Regex("gu(?=[eéií])"), "G")
            .replace("h", "").replace(Regex("y$"), "i")
        val nuclei = mutableListOf<Int>()
        val glides = mutableSetOf<Int>()
        for (i in w.indices) {
            if (w[i] !in vowels) continue
            val prior = nuclei.lastOrNull()
            if (prior != null && prior == i - 1 && w[i] !in "íú" && w[prior] !in "íú") {
                if (w[prior] in "iuü") {
                    glides += prior
                    nuclei[nuclei.lastIndex] = i
                    continue
                }
                if (w[i] in "iuü") {
                    glides += i
                    continue
                }
            }
            nuclei += i
        }
        val stress = when {
            nuclei.isEmpty() || raw in weak -> -1
            w.any { it in accents } -> w.indexOfFirst { it in accents }
            nuclei.size > 1 && raw.last() in vowels + "ns" -> nuclei[nuclei.lastIndex - 1]
            else -> nuclei.last()
        }
        return buildString {
            w.forEachIndexed { i, c ->
                if (i == stress) append('ˈ')
                val previous = w.getOrNull(i - 1) ?: ' '
                val front = (w.getOrNull(i + 1) ?: ' ') in "eiéí"
                append(when {
                    i in glides -> if (c == 'i') "j" else "w"
                    c in accents -> "aeiou"[accents.indexOf(c)].toString()
                    c in "bv" -> if (previous in " mn") "b" else "β"
                    c == 'd' -> if (previous in " nl") "d" else "ð"
                    c == 'c' -> if (front) "θ" else "k"
                    c == 'z' -> "θ"
                    c == 'j' || (c == 'g' && front) -> "x"
                    c in "gG" -> if (previous in " n") "ɡ" else "ɣ"
                    c == 'r' -> if (previous in " nls") "r" else "ɾ"
                    c == 'R' -> "r"
                    c == 'y' -> "ʝ"
                    c == 'ñ' -> "ɲ"
                    c == 'č' -> "tʃ"
                    c == 'x' -> "ks"
                    c == 'ü' -> "u"
                    c == 'q' -> "k"
                    else -> c.toString()
                })
            }
        }
    }
}
