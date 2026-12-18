package com.qwen.tts.android

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.qwen.tts.android.data.CosySettings
import com.qwen.tts.android.data.CosyStyle
import kotlin.math.roundToInt

@Composable
internal fun CosyControls(value: CosySettings, enabled: Boolean, update: (CosySettings) -> Unit) {
    Text("Calidad de generación", style = MaterialTheme.typography.titleSmall)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((steps, name) in listOf(3 to "Rápida", 5 to "Calidad")) {
            FilterChip(selected = value.steps == steps, enabled = enabled,
                onClick = { update(value.copy(steps = steps)) },
                label = { Text("$name · $steps pasos") })
        }
    }
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
            Text("Interpretación · ${value.style.label}")
        }
        DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
            CosyStyle.entries.forEach { style ->
                DropdownMenuItem(text = { Text(style.label) }, onClick = {
                    expanded = false
                    update(value.copy(style = style))
                })
            }
        }
    }
    if (value.style == CosyStyle.CUSTOM) {
        OutlinedTextField(value = value.custom, enabled = enabled, modifier = Modifier.fillMaxWidth(),
            onValueChange = { if (it.length <= CosySettings.LIMIT) update(value.copy(custom = it)) },
            label = { Text("Cómo querés que hable") }, maxLines = 4,
            placeholder = { Text("Speak softly, with a warm tone.") },
            supportingText = { Text("Probá en inglés. ${value.custom.length}/${CosySettings.LIMIT}") })
    }
    if (value.style != CosyStyle.NATURAL) {
        Text("La interpretación puede cambiar el parecido con la voz original.",
            style = MaterialTheme.typography.bodySmall)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Velocidad · ${value.speedLabel}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        TextButton(enabled = enabled && value.speedPercent != 100,
            onClick = { update(value.copy(speedPercent = 100)) }) { Text("Normal") }
    }
    Slider(value = value.speedPercent.toFloat(), valueRange = 75f..125f, steps = 49,
        onValueChange = { update(value.copy(speedPercent = it.roundToInt())) }, enabled = enabled,
        modifier = Modifier.semantics { contentDescription = "Velocidad de la voz en porcentaje" })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("0,75×", style = MaterialTheme.typography.labelMedium)
        Text("1,25×", style = MaterialTheme.typography.labelMedium)
    }
}
