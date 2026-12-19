package com.qwen.tts.android

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qwen.tts.android.data.db.GenerationEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.random.Random

private fun GenerationEntity.script() = (readingText ?: text).trim()

internal fun comparisonCandidates(first: GenerationEntity, history: List<GenerationEntity>) =
    history.filter { it.generationId != first.generationId }.sortedByDescending {
        (if (it.script() == first.script()) 2 else 0) + (if (it.voiceId == first.voiceId) 1 else 0)
    }

@Composable
internal fun CompareTakes(
    first: GenerationEntity,
    history: List<GenerationEntity>,
    viewModel: MainViewModel,
    onClose: () -> Unit,
) {
    val candidates = remember(first, history) { comparisonCandidates(first, history) }
    var pair by remember(first) { mutableStateOf<List<GenerationEntity>>(emptyList()) }
    var revealed by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf<MediaPlayer?>(null) }
    var loadId by remember { mutableLongStateOf(0L) }
    var current by remember { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun stop() {
        loadId++
        current = null
        val old = playing
        playing = null
        old?.release()
    }
    DisposableEffect(Unit) { onDispose { stop() } }
    fun play(take: GenerationEntity) {
        val wasPlaying = current == take.generationId
        stop()
        error = false
        if (wasPlaying) return
        val request = loadId
        current = take.generationId
        scope.launch {
            try {
                val file = viewModel.loadAudioEditor(take.generationId).file
                if (request != loadId) return@launch
                val player = MediaPlayer()
                playing = player
                player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                player.setDataSource(file.absolutePath)
                player.setOnPreparedListener { if (playing === it) it.start() }
                player.setOnCompletionListener { if (playing === it) stop() }
                player.setOnErrorListener { failed, _, _ ->
                    if (playing === failed) { stop(); error = true }
                    true
                }
                player.prepareAsync()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                if (request == loadId) { stop(); error = true }
            }
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (pair.isEmpty()) "Elegí la segunda toma" else "Comparación a ciegas") },
        text = {
            if (pair.isEmpty()) {
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    item { Text("Primero aparecen las tomas con el mismo texto de lectura.", style = MaterialTheme.typography.bodySmall) }
                    items(candidates, key = { it.generationId }) { take ->
                        ListItem(
                            headlineContent = { Text(take.modelName ?: "Modelo anterior") },
                            supportingContent = {
                                Text("${take.voiceName} · ${formatDate(take.createdAt)}\n${take.script()}",
                                    maxLines = 3, overflow = TextOverflow.Ellipsis)
                            },
                            modifier = Modifier.clickable {
                                pair = listOf(first, take).shuffled(Random.Default)
                            },
                        )
                        HorizontalDivider()
                    }
                }
            } else {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (pair[0].script() == pair[1].script()) first.script() else "Las tomas tienen textos distintos.",
                        maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Text("Orden aleatorio · Volumen original", style = MaterialTheme.typography.bodySmall)
                    pair.forEachIndexed { index, take ->
                        val name = if (index == 0) "A" else "B"
                        Button(onClick = { play(take) }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (current == take.generationId) "Detener $name" else "Escuchar $name")
                        }
                        if (revealed) {
                            Text(take.modelName ?: "Modelo anterior", style = MaterialTheme.typography.titleSmall)
                            val elapsed = formatSeconds((take.totalMillis ?: take.synthesisMillis) / 1000.0)
                            Text("${take.voiceName} · ${formatDate(take.createdAt)} · $elapsed de proceso",
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (error) Text("No se pudo abrir la toma.", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (pair.isNotEmpty()) TextButton(onClick = {
                if (revealed) { stop(); pair = emptyList(); error = false }
                revealed = !revealed
            }) { Text(if (revealed) "Comparar otra" else "Revelar modelos") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cerrar") } },
    )
}
