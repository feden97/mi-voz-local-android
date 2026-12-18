package com.qwen.tts.android.data

internal enum class CosyStyle(val label: String, val direction: String) {
    NATURAL("Natural", ""),
    HAPPY("Alegría", "Speak with joy and excitement."),
    SAD("Tristeza", "Speak slowly and sadly."),
    CALM("Calma", "Speak calmly and gently."),
    CLEAR("Lectura clara", "Read the text clearly, without hesitation or filler words."),
    CUSTOM("Personalizada", ""),
}

internal data class CosySettings(
    val steps: Int = 3,
    val speedPercent: Int = 100,
    val style: CosyStyle = CosyStyle.NATURAL,
    val custom: String = "",
) {
    val speed get() = speedPercent / 100f
    val speedLabel get() = "%.2f×".format(java.util.Locale.forLanguageTag("es-AR"), speed)
    val summary get() = "$steps pasos · ${style.label} · $speedLabel"

    fun instruction(): String {
        if (style != CosyStyle.CUSTOM) return style.direction
        val text = custom.trim()
        require(text.isNotEmpty()) { "Escribí una instrucción para CosyVoice o elegí Natural." }
        require(text.length <= LIMIT && '\u0000' !in text && "<|" !in text) {
            "Usá una instrucción breve sin etiquetas especiales."
        }
        return text
    }

    companion object {
        const val LIMIT = 200
        fun restore(steps: Int, speed: Int, style: String?, custom: String?) = CosySettings(
            if (steps == 5) 5 else 3, speed.takeIf { it in 75..125 } ?: 100,
            CosyStyle.entries.firstOrNull { it.name == style } ?: CosyStyle.NATURAL,
            custom.orEmpty().take(LIMIT),
        )
    }
}
