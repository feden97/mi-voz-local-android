package com.qwen.tts.android

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.qwen.tts.android.data.VoiceRecorder
import com.qwen.tts.android.data.AudioImporter
import com.qwen.tts.android.data.RecordingResult
import com.qwen.tts.android.data.ModelFile
import com.qwen.tts.android.data.ModelVariant
import com.qwen.tts.android.data.QwenModel
import com.qwen.tts.android.data.VoicePromptFiles
import com.qwen.tts.android.data.ReferenceWave
import com.qwen.tts.android.data.CosySettings
import com.qwen.tts.android.data.EditableWave
import com.qwen.tts.android.data.ExpressionAudio
import com.qwen.tts.android.data.VoiceExpression
import com.qwen.tts.android.data.WaveEdit
import com.qwen.tts.android.data.WaveRange
import com.qwen.tts.android.data.GenerationEstimate
import com.qwen.tts.android.data.TextChunks
import com.qwen.tts.android.data.StreamingWavWriter
import com.qwen.tts.android.data.GenerationDiagnostics
import com.qwen.tts.android.data.GenerationSampling
import com.qwen.tts.android.data.ResolvedGenerationSampling
import com.qwen.tts.android.data.ModelFileVerifier
import com.qwen.tts.android.data.ModelStorage
import com.qwen.tts.android.data.PrivateFiles
import com.qwen.tts.android.data.ReadingText
import com.qwen.tts.android.data.ReferenceTranscriber
import com.qwen.tts.android.data.NarrationJob
import com.qwen.tts.android.data.ReviewMode
import com.qwen.tts.android.data.SpeechReview
import java.util.Properties
import com.qwen.tts.android.data.db.GenerationEntity
import com.qwen.tts.android.data.db.QwenDatabase
import com.qwen.tts.android.data.db.VoiceProfileEntity
import com.qwen.tts.android.ui.theme.QwenTtsTheme
import com.qwen.tts.studio.engine.QwenEngine
import java.io.File
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private data class LanguageOption(val label: String, val id: Int)
private data class BackendOption(val id: String, val label: String, val preference: Int)
private data class GenerationTimeEstimate(val totalMillis: Long, val sampleSize: Int)
private data class SynthesisVoice(val prompt: File?, val embedding: String?) {
    fun speak(native: QwenEngine, text: String, params: QwenEngine.NativeParams) =
        if (prompt != null) native.synthesizeWithIclPrompt(text, prompt.absolutePath, params)
        else native.synthesize(text, speakerEmbeddingPath = embedding, params = params)
}

private const val SPANISH_LANGUAGE_ID = 2054

private fun supportedCpuThreadCounts(): List<Int> {
    val available = Runtime.getRuntime().availableProcessors()
    return (listOf(2, 4, 5, 6, 8).filter { it <= available } + available.coerceIn(1, 5)).distinct().sorted()
}

private val languageOptions = listOf(
    LanguageOption("Inglés", 2050),
    LanguageOption("Alemán", 2053),
    LanguageOption("Español", SPANISH_LANGUAGE_ID),
    LanguageOption("Francés", 2061),
    LanguageOption("Chino", 2055),
    LanguageOption("Japonés", 2058),
    LanguageOption("Coreano", 2064),
    LanguageOption("Ruso", 2069),
)

private val backendOptions = listOf(
    BackendOption("cpu", "CPU", QwenEngine.BACKEND_CPU),
)

private val defaultBackendOption = backendOptions.first { it.id == "cpu" }

sealed interface PendingDeletion {
    data class Voice(val voice: VoiceProfileEntity) : PendingDeletion
    data class Generation(val generation: GenerationEntity) : PendingDeletion
    data class Model(val modelId: String) : PendingDeletion
}

internal data class QwenTtsUiState(
    val editor: TextFieldValue = TextFieldValue("Hola, esta es una prueba de mi voz generada de forma local en el teléfono."),
    val originalText: String? = null,
    val selectedModelId: String = QwenModel.defaultVariant.id,
    val selectedBackendId: String = defaultBackendOption.id,
    val selectedVoiceId: String? = null,
    val activeBackendName: String? = null,
    val modelReady: Boolean = false,
    val loaded: Boolean = false,
    val busy: Boolean = false,
    val downloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadBytes: Long = 0L,
    val downloadTotalBytes: Long = QwenModel.defaultVariant.totalBytes,
    val status: String = "Modelo sin descargar",
    val error: String? = null,
    val sampleRate: Int = 0,
    val sampleCount: Int = 0,
    val synthesisMillis: Long = 0,
    val playing: Boolean = false,
    val operationElapsedMillis: Long = 0,
    val synthesisFrames: Int = 0,
    val maxAudioTokens: Int = 512,
    val cpuThreads: Int = 0,
    val selectedCpuThreads: Int = 0,
    val selectedLanguageId: Int = SPANISH_LANGUAGE_ID,
    val tokenizeMillis: Long = 0,
    val encodeMillis: Long = 0,
    val generateMillis: Long = 0,
    val decodeMillis: Long = 0,
    val decodeFrames: Int = 0,
    val decodeSamples: Long = 0,
    val decodeGraphComputeMillis: Long = 0,
    val savedFileName: String? = null,
    val snackbarMessage: String? = null,
    val estimatedSynthesisMillis: Long? = null,
    val estimateSampleCount: Int = 0,
    val canCancel: Boolean = false,
    val cancelling: Boolean = false,
    val etaLowMillis: Long? = null,
    val etaHighMillis: Long? = null,
    val etaIncludesDecode: Boolean = false,
    val etaObservedAtMillis: Long = 0,
    val generationPhase: String = "",
    val coolingMessage: String? = null,
    val reducedThreads: Int? = null,
    val resultModelName: String? = null,
    val resultGenerationId: Long? = null,
    val resultText: String = "",
    val resultReadingText: String? = null,
    val previewInProgress: Boolean = false,
    val preview: AudioPreview? = null,
    val previewCanSave: Boolean = false,
    val previewPlaying: Boolean = false,
    val previewMessage: String? = null,
    val resultBackend: String? = null,
    val resultThreads: Int? = null,
    val resultMode: String? = null,
    val resultStatus: String? = null,
    val resultReportPath: String? = null,
    val resultTotalMillis: Long = 0,
    val resultChunks: Int = 0,
    val plannedChunks: Int = 0,
    val currentChunk: Int = 0,
    val pendingJobs: List<NarrationJob> = emptyList(),
    val reviewMode: ReviewMode = ReviewMode.OFF,
    val reviewTurbo: Boolean = false,
    val reviewSummary: String = "",
    val narration: Boolean = false,
    val onnxAvailable: Boolean = false,
    val backgroundGenerationEnabled: Boolean = true,
    val supportsCloning: Boolean? = null,
    val speakerEmbeddingDim: Int = 0,
    val temperature: Float = GenerationSampling.DEFAULT_TEMPERATURE,
    val fixedSeedText: String = "",
    val lastResolvedSeed: Int? = null,
    val cosy: CosySettings = CosySettings(),
    val useIcl: Boolean = true,
    val transcriptVoiceId: String? = null,
    val transcriptDraft: String = "",
    val transcriptionBusy: Boolean = false,
    val transcriptionCancelling: Boolean = false,
    val transcriptionStatus: String = "",
    val transcriptionError: String? = null,
    val asrModelReady: Boolean = false,
    val downloadedModelIds: Set<String> = emptySet(),
    val favoriteModelIds: Set<String> = emptySet(),
    val reclaimableModelBytes: Map<String, Long> = emptyMap(),
    val pendingDeletion: PendingDeletion? = null,
) {
    val text: String get() = editor.text
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val modelDir = File(application.filesDir, "qwen3-tts-models")
    private val onnxFile = File(application.filesDir, Narration.decoder.name)
    private val voiceDir = File(application.filesDir, "voices")
    private val generationDir = File(application.filesDir, "generations")
    private val previewFile = File(application.cacheDir, "studio-preview.wav")
    private val dao = QwenDatabase.getDatabase(application).qwenDao()
    private val recorder = VoiceRecorder()
    private val preferences = application.getSharedPreferences("studio-settings", Application.MODE_PRIVATE)
    private val modelVerifier = ModelFileVerifier(File(application.filesDir, "model-integrity"))
    private val modelStorage = ModelStorage(modelDir, QwenModel.variants)
    private val transcriber = ReferenceTranscriber(application)
    private val turboReviewer = ReferenceTranscriber(application, true)
    private val jobRoot = File(application.noBackupFilesDir, "narration-jobs")
    private val savedVariant = QwenModel.variantById(preferences.getString("model-id", null).orEmpty())

    val voices = dao.observeVoices().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val generations = dao.observeGenerations().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recorderState = recorder.state
    private val _voiceTranscripts = MutableStateFlow<Map<String, String>>(emptyMap())
    val voiceTranscripts = _voiceTranscripts.asStateFlow()
    private val _audioEditSave = MutableStateFlow<AudioEditSave?>(null)
    internal val audioEditSave = _audioEditSave.asStateFlow()

    private val _uiState = MutableStateFlow(
        QwenTtsUiState(
            selectedModelId = savedVariant.id,
            selectedBackendId = backendOptionById(preferences.getString("backend-id", null).orEmpty()).id,
            reviewMode = ReviewMode.entries.firstOrNull { it.name == preferences.getString("review-mode", "") } ?: ReviewMode.OFF,
            reviewTurbo = preferences.getBoolean("review-turbo", false),
            narration = preferences.getBoolean("narration", false),
            onnxAvailable = onnxFile.length() == Narration.decoder.sizeBytes,
            backgroundGenerationEnabled = preferences.getBoolean("background-generation", true),
            modelReady = isModelReady(savedVariant),
            downloadTotalBytes = savedVariant.totalBytes,
            temperature = preferences.getFloat("temperature", GenerationSampling.DEFAULT_TEMPERATURE)
                .takeIf { it in 0.1f..1.5f } ?: GenerationSampling.DEFAULT_TEMPERATURE,
            cosy = CosySettings.restore(
                preferences.getInt("cosy-steps", 3), preferences.getInt("cosy-speed", 100),
                preferences.getString("cosy-style", null), preferences.getString("cosy-custom", null)),
            useIcl = preferences.getBoolean("use-icl", true),
            asrModelReady = transcriber.modelAvailable,
            selectedVoiceId = preferences.getString("voice-id", null),
            favoriteModelIds = preferences.getStringSet("favorite-model-ids", emptySet()).orEmpty().toSet(),
        ),
    )
    internal val uiState = _uiState.asStateFlow()

    @Volatile private var engine: QwenEngine? = null
    private val cancelRequested = AtomicBoolean(false)
    @Volatile private var backgroundFailure: String? = null
    private val nativeLock = Any()
    private val cleared = AtomicBoolean(false)
    private var unsavedGeneration: GenerationEntity? = null
    private var transcriptionJob: Job? = null
    private var operationTickerJob: Job? = null
    private var activePlayer: MediaPlayer? = null
    private var activePlayerIsPreview = false

    init {
        refreshJobs()
        previewFile.delete()
        // Discard the experimental GPU selection saved by 0.3.2 on upgrade.
        preferences.edit().putString("backend-id", "cpu").apply()
        val threads = preferences.getInt("cpu-threads", 0)
            .takeIf { it in supportedCpuThreadCounts() }
            ?: preferredCpuThreadCount()
        _uiState.update { it.copy(selectedCpuThreads = threads, cpuThreads = threads) }
        refreshModelState()
        viewModelScope.launch {
            dao.observeVoices().collect { profiles ->
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        profiles.associate { it.voiceId to VoicePromptFiles.readTranscript(File(it.referenceWavPath)) }
                    }
                }
                result.onSuccess { _voiceTranscripts.value = it }.onFailure { error ->
                    if (error is CancellationException) throw error
                    _uiState.update { it.copy(error = "No se pudieron leer las transcripciones: ${error.message}") }
                }
            }
        }
    }

    fun updateText(value: TextFieldValue) {
        _uiState.update { current ->
            val original = current.originalText?.takeIf { value.text.isNotEmpty() && value.text != it }
            current.copy(editor = value, originalText = original)
        }
    }

    fun useReadingText(value: String) {
        val current = _uiState.value
        if (current.busy || value.isBlank() || value == current.text || TextChunks.count(value) > TextChunks.MAX_CHARACTERS) return
        val original = current.originalText ?: current.text
        _uiState.update {
            it.copy(editor = TextFieldValue(value, TextRange(value.length)), originalText = original.takeUnless { it == value })
        }
    }

    fun restoreOriginalText() {
        val current = _uiState.value
        if (current.busy) return
        val original = current.originalText ?: return
        _uiState.update { it.copy(editor = TextFieldValue(original), originalText = null) }
    }

    internal fun updateCosy(value: CosySettings) {
        if (_uiState.value.busy) return
        preferences.edit().putInt("cosy-steps", value.steps).putInt("cosy-speed", value.speedPercent)
            .putString("cosy-style", value.style.name).putString("cosy-custom", value.custom).apply()
        _uiState.update { it.copy(cosy = value) }
    }

    fun updateTemperature(value: Float) {
        if (_uiState.value.busy) return
        val bounded = value.coerceIn(0.1f, 1.5f)
        preferences.edit().putFloat("temperature", bounded).apply()
        _uiState.update { it.copy(temperature = bounded) }
    }

    fun updateFixedSeed(value: String) {
        if (!_uiState.value.busy) _uiState.update { it.copy(fixedSeedText = value.filter(Char::isDigit).take(10)) }
    }

    fun reuseLastSeed() {
        _uiState.value.lastResolvedSeed?.let { updateFixedSeed(it.toString()) }
    }

    fun updateUseIcl(enabled: Boolean) {
        if (_uiState.value.busy) return
        preferences.edit().putBoolean("use-icl", enabled).apply()
        _uiState.update { it.copy(useIcl = enabled) }
    }

    fun editTranscript(voice: VoiceProfileEntity) {
        if (_uiState.value.busy || recorderState.value.isRecording) return
        _uiState.update { it.copy(transcriptVoiceId = voice.voiceId,
            transcriptDraft = _voiceTranscripts.value[voice.voiceId].orEmpty(),
            transcriptionStatus = "", transcriptionError = null, asrModelReady = transcriber.modelAvailable) }
    }

    fun updateTranscriptDraft(text: String) {
        if (!_uiState.value.transcriptionBusy) _uiState.update { it.copy(transcriptDraft = text) }
    }

    fun dismissTranscript() {
        if (!_uiState.value.busy) {
            stopAudio()
            _uiState.update { it.copy(transcriptVoiceId = null, transcriptionError = null) }
        }
    }

    fun saveTranscriptDraft() {
        val voice = voices.value.firstOrNull { it.voiceId == _uiState.value.transcriptVoiceId } ?: return
        if (_uiState.value.busy) return
        stopAudio()
        if (_uiState.value.transcriptDraft.isNotBlank()) updateUseIcl(true)
        saveVoiceTranscript(voice, _uiState.value.transcriptDraft)
    }

    fun transcribeReference() {
        if (_uiState.value.busy || recorderState.value.isRecording) return
        val voice = voices.value.firstOrNull { it.voiceId == _uiState.value.transcriptVoiceId } ?: return
        stopAudio()
        transcriber.resetCancellation()
        startBusy("Preparando transcripción local")
        _uiState.update { it.copy(transcriptionBusy = true, transcriptionCancelling = false, transcriptionStatus = "Preparando…", transcriptionError = null) }
        transcriptionJob = viewModelScope.launch {
            try {
                // ASR and TTS never compete for several GiB of resident weights.
                withContext(Dispatchers.IO) {
                    synchronized(nativeLock) { engine?.close(); engine = null }
                }
                _uiState.update { it.copy(loaded = false, activeBackendName = null) }
                val draft = transcriber.transcribe(File(voice.referenceWavPath), language = "es") { progress ->
                    _uiState.update { it.copy(transcriptionStatus = progress, status = progress) }
                }
                _uiState.update { it.copy(transcriptDraft = draft,
                    transcriptionStatus = "Lista. Podés escuchar la referencia y corregir si hace falta.", status = "Transcripción lista") }
            } catch (error: Throwable) {
                if (error is CancellationException) {
                    _uiState.update { it.copy(transcriptionStatus = "Transcripción cancelada", status = "Transcripción cancelada") }
                } else {
                    _uiState.update { it.copy(transcriptionError = error.message ?: "No se pudo transcribir la referencia.", status = "No se pudo transcribir") }
                }
            } finally {
                stopBusyTicker()
                transcriptionJob = null
                _uiState.update { it.copy(busy = false, transcriptionBusy = false, transcriptionCancelling = false, asrModelReady = transcriber.modelAvailable) }
            }
        }
    }

    fun cancelTranscription() {
        _uiState.update { it.copy(transcriptionCancelling = true, transcriptionStatus = "Cancelando transcripción…") }
        transcriber.cancel()
        transcriptionJob?.cancel()
    }

    fun playTranscriptReference() {
        val voice = voices.value.firstOrNull { it.voiceId == _uiState.value.transcriptVoiceId } ?: return
        if (_uiState.value.busy) return
        stopAudio()
        runCatching {
            MediaPlayer().apply {
                activePlayer = this
                setDataSource(voice.referenceWavPath)
                setOnCompletionListener { stopAudio() }
                prepare()
                start()
            }
            _uiState.update { it.copy(playing = true) }
        }.onFailure { stopAudio(); _uiState.update { it.copy(transcriptionError = "No se pudo escuchar la referencia.") } }
    }

    fun updateNarration(enabled: Boolean) {
        if (_uiState.value.busy) return
        preferences.edit().putBoolean("narration", enabled).apply()
        _uiState.update { it.copy(narration = enabled) }
    }

    fun importDecoder(uri: Uri) {
        if (_uiState.value.busy) return
        startBusy("Verificando decodificador ONNX")
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val temp = File.createTempFile("decoder-", ".tmp", onnxFile.parentFile)
                    try {
                        getApplication<Application>().contentResolver.openInputStream(uri)!!.use { input ->
                            temp.outputStream().buffered().use { output ->
                                val buffer = ByteArray(256 * 1024)
                                var size = 0L
                                while (true) {
                                    val n = input.read(buffer)
                                    if (n < 0) break
                                    size += n
                                    require(size <= Narration.decoder.sizeBytes && !cancelRequested.get())
                                    output.write(buffer, 0, n)
                                }
                            }
                        }
                        check(modelVerifier.verifyFresh(temp, Narration.decoder))
                        check(temp.renameTo(onnxFile))
                    } finally { temp.delete() }
                }
            }
            stopBusyTicker()
            _uiState.update { it.copy(busy = false, canCancel = false, cancelling = false,
                onnxAvailable = onnxFile.length() == Narration.decoder.sizeBytes,
                status = if (result.isSuccess) "ONNX verificado" else "Importación interrumpida",
                snackbarMessage = if (result.isSuccess) "Decodificador listo" else "No se pudo importar el archivo ONNX v1. Revisá el archivo y el espacio libre.") }
        }
    }

    fun updateBackgroundGeneration(enabled: Boolean) {
        if (_uiState.value.busy) return
        preferences.edit().putBoolean("background-generation", enabled).apply()
        _uiState.update { it.copy(backgroundGenerationEnabled = enabled) }
    }

    fun backgroundServiceFailed(message: String) {
        backgroundFailure = message
        cancelSynthesis()
        _uiState.update { it.copy(error = message, snackbarMessage = message) }
    }

    fun onAppBackgrounded() {
        stopAudio()
        recorder.cancel()
        if (_uiState.value.previewInProgress || !_uiState.value.backgroundGenerationEnabled) cancelSynthesis()
        viewModelScope.launch {
            uiState.first { !it.busy }
            if (!GenerationRuntime.isUiVisible) releaseMemory()
        }
    }

    fun copyText(text: String) {
        val clipboard = getApplication<Application>().getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Texto de Mi Voz Local", text))
        _uiState.update { it.copy(snackbarMessage = "Texto copiado") }
    }

    fun reuseText(text: String, readingText: String? = null): Boolean {
        if (_uiState.value.busy) return false
        _uiState.update { it.copy(editor = TextFieldValue(readingText ?: text), originalText = text.takeIf { readingText != null }) }
        return true
    }

    fun updateCpuThreads(value: Int) {
        if (_uiState.value.busy || recorderState.value.isRecording || _uiState.value.selectedCpuThreads == value) return
        synchronized(nativeLock) {
            engine?.close()
            engine = null
        }
        preferences.edit().putInt("cpu-threads", value).apply()
        _uiState.update { it.copy(selectedCpuThreads = value, cpuThreads = value, loaded = false,
            activeBackendName = null, supportsCloning = null, speakerEmbeddingDim = 0,
            status = "$value hilos seleccionados") }
    }

    fun selectBackend(backendId: String) {
        if (_uiState.value.busy || recorderState.value.isRecording) return
        val option = backendOptionById(backendId)
        if (_uiState.value.selectedBackendId == option.id) return
        stopAudio()
        synchronized(nativeLock) {
            engine?.close()
            engine = null
        }
        preferences.edit().putString("backend-id", option.id).apply()
        _uiState.update { it.copy(selectedBackendId = option.id, loaded = false, activeBackendName = null,
            supportsCloning = null, speakerEmbeddingDim = 0, error = null,
            estimatedSynthesisMillis = null, estimateSampleCount = 0,
            status = "${option.label} seleccionado; cargá el modelo para comprobarlo") }
    }

    fun updateLanguage(languageId: Int) {
        if (_uiState.value.busy) return
        _uiState.update { it.copy(selectedLanguageId = languageId) }
    }

    fun selectVoice(voiceId: String?) {
        if (_uiState.value.busy) return
        preferences.edit().putString("voice-id", voiceId).apply()
        _uiState.update { it.copy(selectedVoiceId = voiceId) }
    }

    fun clearSnackbarMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun toggleFavoriteModel(modelId: String) {
        val current = _uiState.value.favoriteModelIds
        val updated = if (modelId in current) current - modelId else current + modelId
        preferences.edit().putStringSet("favorite-model-ids", updated).apply()
        _uiState.update { it.copy(favoriteModelIds = updated) }
    }

    fun selectModel(modelId: String) {
        if (_uiState.value.busy || recorderState.value.isRecording || _uiState.value.selectedModelId == modelId) return
        val variant = QwenModel.variantById(modelId)
        stopAudio()
        synchronized(nativeLock) {
            engine?.close()
            engine = null
        }
        preferences.edit().putString("model-id", variant.id).apply()
        val ready = isModelReady(variant)
        _uiState.update {
            it.copy(
                selectedModelId = variant.id,
                activeBackendName = null,
                modelReady = ready,
                loaded = false,
                status = if (ready) "Modelo listo" else "Modelo sin descargar",
                error = null,
                downloadProgress = 0f,
                downloadBytes = 0L,
                downloadTotalBytes = variant.totalBytes,
                synthesisFrames = 0,
                tokenizeMillis = 0,
                encodeMillis = 0,
                generateMillis = 0,
                decodeMillis = 0,
                decodeFrames = 0,
                decodeSamples = 0,
                decodeGraphComputeMillis = 0,
                savedFileName = null,
                estimatedSynthesisMillis = null,
                estimateSampleCount = 0,
                supportsCloning = null,
                speakerEmbeddingDim = 0,
            )
        }
    }

    fun downloadModel() {
        if (_uiState.value.busy || recorderState.value.isRecording) return
        synchronized(nativeLock) {
            engine?.close()
            engine = null
        }
        _uiState.update { it.copy(loaded = false) }
        viewModelScope.launch {
            val variant = selectedVariant()
            startBusy(status = "Preparando descarga del modelo", downloading = true)
            _uiState.update {
                it.copy(downloadProgress = 0f, downloadBytes = 0L, downloadTotalBytes = variant.totalBytes)
            }

            val result = runCatching {
                withContext(Dispatchers.IO) {
                    modelDir.mkdirs()
                    downloadFiles(variant)
                }
            }

            result.fold(
                onSuccess = {
                    stopBusyTicker()
                    refreshModelState("Modelo listo")
                },
                onFailure = { throwable ->
                    refreshModelState("Falló la descarga")
                    _uiState.update {
                        it.copy(error = throwable.message ?: "Falló la descarga")
                    }
                },
            )
        }
    }

    fun loadModel() {
        if (selectedVariant().alternative) return
        if (!_uiState.value.modelReady || _uiState.value.loaded || _uiState.value.busy || recorderState.value.isRecording) return
        viewModelScope.launch {
            startBusy(status = "Cargando modelo local")
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    withEngine(selectedVariant()) { native ->
                        Triple(native.getActiveBackendName().orEmpty(), native.getCpuThreads(), native.getModelCapabilities())
                    }
                }
            }

            result.fold(
                onSuccess = { (backend, threads, caps) ->
                    stopBusyTicker()
                    _uiState.update {
                        it.copy(
                            busy = false,
                            loaded = true,
                            status = if (backend.isBlank()) "Modelo cargado" else "Modelo cargado en $backend",
                            activeBackendName = backend.ifBlank { null },
                            cpuThreads = threads,
                            supportsCloning = caps?.supportsCloning,
                            speakerEmbeddingDim = caps?.speakerEmbeddingDim ?: 0,
                        )
                    }
                },
                onFailure = { throwable ->
                    stopBusyTicker()
                    _uiState.update {
                        it.copy(
                            busy = false,
                            loaded = false,
                            status = "Falló la carga",
                            error = throwable.message ?: "Falló la carga",
                        )
                    }
                },
            )
        }
    }

    private fun refreshJobs() {
        viewModelScope.launch(Dispatchers.IO) {
            val pending = NarrationJob.pending(jobRoot)
            _uiState.update { it.copy(pendingJobs = pending) }
        }
    }

    internal fun updateReview(mode: ReviewMode, turbo: Boolean) {
        if (_uiState.value.busy) return
        preferences.edit().putString("review-mode", mode.name).putBoolean("review-turbo", turbo).apply()
        _uiState.update { it.copy(reviewMode = mode, reviewTurbo = turbo) }
    }

    internal fun discardJob(job: NarrationJob) {
        if (_uiState.value.busy) return
        _uiState.update { it.copy(pendingJobs = it.pendingJobs - job) }
        viewModelScope.launch(Dispatchers.IO) { job.discard() }
    }

    fun reviewNote(id: Long) = preferences.getString("review-$id", "").orEmpty()

    internal fun resumeJob(job: NarrationJob) {
        if (_uiState.value.busy || recorderState.value.isRecording) return
        val props = job.settings
        val model = props.getProperty("model")
        val variant = QwenModel.variantById(model)
        if (variant.id != model || !isModelReady(variant)) {
            _uiState.update { it.copy(error = "Descargá el modelo de esta narración antes de continuar.") }
            return
        }
        selectModel(model)
        updateCpuThreads(props.getProperty("threads").toInt())
        synthesize(job)
    }

    internal fun synthesize(resume: NarrationJob? = null) {
        val props = resume?.settings
        val text = props?.getProperty("text") ?: _uiState.value.text.trim()
        if (text.isEmpty() || _uiState.value.busy || recorderState.value.isRecording) return
        val originalText = props?.getProperty("original") ?: _uiState.value.originalText ?: text
        val readingText = text.takeIf { it != originalText }
        val variant = selectedVariant()
        val chunks = runCatching {
            if (resume != null) List(resume.count) { resume.chunk(it) }
            else TextChunks.split(text, variant.chunkLimit).filter { it.isNotBlank() }
        }.getOrElse { error ->
            _uiState.update { it.copy(error = error.message) }; return
        }
        val voiceId = if (props != null) props.getProperty("voice").ifEmpty { null } else _uiState.value.selectedVoiceId
        val selectedVoice = voiceId?.let { id -> voices.value.firstOrNull { it.voiceId == id } }
        if (voiceId != null && selectedVoice == null) {
            _uiState.update { it.copy(error = "Seleccioná una voz disponible antes de generar.") }; return
        }
        val language = props?.getProperty("language")?.toInt() ?: _uiState.value.selectedLanguageId
        val threads = selectedCpuThreadCount()
        val requestedBackend = selectedBackendOption()
        val cosy = if (props == null) _uiState.value.cosy else CosySettings.restore(
            props.getProperty("steps").toInt(), props.getProperty("speed").toInt(), props.getProperty("style"), props.getProperty("custom"))
        val sampling = runCatching {
            if (variant.cosy) cosy.instruction()
            if (props == null) resolveSampling() else ResolvedGenerationSampling(
                props.getProperty("temperature").toFloat(), props.getProperty("seed").toInt(), "resumed")
        }
            .getOrElse { error -> _uiState.update { it.copy(error = error.message) }; return }
        val useIcl = props?.getProperty("icl")?.toBoolean() ?: (variant.alternative || _uiState.value.useIcl)
        _uiState.update { it.copy(lastResolvedSeed = sampling.seed) }
        stopAudio()
        backgroundFailure = null
        startBusy(status = "Preparando generación por fragmentos", resetSynthesis = true)
        val narration = resume != null || (_uiState.value.narration && chunks.size > 1)
        val reviewMode = if (language == SPANISH_LANGUAGE_ID && narration)
            props?.getProperty("review")?.let { ReviewMode.valueOf(it) } ?: _uiState.value.reviewMode else ReviewMode.OFF
        val turbo = props?.getProperty("turbo")?.toBoolean() ?: _uiState.value.reviewTurbo
        val reviewer = if (turbo) turboReviewer else transcriber
        reviewer.resetCancellation()
        val background = _uiState.value.backgroundGenerationEnabled
        unsavedGeneration = null
        _uiState.update { it.copy(plannedChunks = chunks.size, currentChunk = 0, resultModelName = variant.displayName,
            resultBackend = null, resultThreads = threads, resultMode = null, resultReportPath = null, resultStatus = null,
            reviewSummary = "", resultText = originalText, resultReadingText = readingText, resultGenerationId = null) }
        if (background && !GenerationForegroundService.begin(getApplication())) {
            stopBusyTicker()
            _uiState.update { it.copy(busy = false, canCancel = false, status = "No se pudo iniciar el servicio; desactivá segundo plano para generar en pantalla.") }
            return
        }
        viewModelScope.launch {
            val started = SystemClock.elapsedRealtime()
            var job = resume
            val issues = mutableListOf<String>()
            var completed = 0
            var nativeMillis = 0L
            var sampleCount = 0L
            var problem: Throwable? = null
            var truncated = false
            var backend = "Sin confirmar"
            var mode = "default"
            var reportFile: File? = null
            var saved: GenerationEntity? = null
            var unsaved: GenerationEntity? = null
            var status = "failed"
            var diagnostics: GenerationDiagnostics? = null
            generationDir.mkdirs()
            val outputFile = File(generationDir, "generation-${UUID.randomUUID()}.wav")
            withContext(Dispatchers.IO) {
                var writer: StreamingWavWriter? = null
                try {
                    val transcript = synthesisTranscript(selectedVoice, useIcl)
                    mode = if (transcript.isNotBlank()) "icl" else if (selectedVoice != null) "timbre" else "default"
                    diagnostics = GenerationDiagnostics(getApplication(), variant.id, variant.displayName, backend, threads,
                        mode, language, TextChunks.count(text), chunks.size,
                        visibilityProvider = { GenerationRuntime.isUiVisible },
                        foregroundServiceProvider = { GenerationRuntime.foregroundServiceActive },
                        requestedBackend = requestedBackend.id, temperature = sampling.temperature,
                        resolvedSeed = sampling.seed, seedMode = sampling.seedMode, cosy = cosy)
                    val diagnostic = requireNotNull(diagnostics)
                    diagnostic.noteExecution(background)
                    diagnostic.capture("before_preparation", true)
                    runCatching { diagnostic.checkpoint() }.onFailure {
                        diagnostic.warning("No se pudo guardar el registro inicial en disco.")
                    }
                    diagnostic.startSampling()
                    val sink = StreamingWavWriter(outputFile)
                    writer = sink
                    if (narration) {
                        val identity = selectedVoice?.let { NarrationJob.digest(File(it.referenceWavPath)) }.orEmpty() +
                            NarrationJob.hash(transcript.toByteArray())
                        if (resume != null) {
                            check(resume.settings.getProperty("identity") == identity) {
                                "Cambió la voz o su transcripción. Restaurala para reanudar esta narración."
                            }
                            val ready = resume.completed
                            repeat(ready) { index ->
                                if (cancelRequested.get()) throw CancellationException()
                                val part = resume.restore(index, sink)
                                nativeMillis += part.millis
                                if (part.review.isNotBlank()) issues.add(part.review)
                                diagnostic.restored(sink.sampleCount, nativeMillis)
                                completed++
                            }
                        } else {
                            job = NarrationJob.create(jobRoot, chunks, Properties().apply {
                                setProperty("original", originalText)
                                setProperty("text", text)
                                setProperty("voice", voiceId.orEmpty())
                                setProperty("identity", identity)
                                setProperty("model", variant.id)
                                setProperty("threads", threads.toString())
                                setProperty("language", language.toString())
                                setProperty("seed", sampling.seed.toString())
                                setProperty("temperature", sampling.temperature.toString())
                                setProperty("icl", useIcl.toString())
                                setProperty("steps", cosy.steps.toString())
                                setProperty("speed", cosy.speedPercent.toString())
                                setProperty("style", cosy.style.name)
                                setProperty("custom", cosy.custom)
                                setProperty("review", reviewMode.name)
                                setProperty("turbo", turbo.toString())
                            })
                        }
                    }
                    val monitor = if (narration) NarrationMonitor(getApplication<Application>(), diagnostic,
                        threads, cancelRequested::get) { message, limit ->
                        _uiState.update { it.copy(coolingMessage = message, reducedThreads = limit.takeIf { n -> n < threads },
                            etaLowMillis = null, etaHighMillis = null) }
                    } else null
                    if (reviewMode != ReviewMode.OFF && completed < chunks.size) {
                        if (cancelRequested.get()) throw CancellationException()
                        monitor?.await()
                        diagnostic.setPhase("preparation")
                        reviewer.prepareReview { phase -> _uiState.update { it.copy(generationPhase = phase) } }
                    }
                    val pendingStop = SpeechReview.PendingStop()
                    fun <T> assess(index: Int, value: T, audio: FloatArray): SpeechReview.Take<T> {
                        if (reviewMode == ReviewMode.OFF) return SpeechReview.Take(value, null)
                        if (audio.size > 720_000) return SpeechReview.Take(value, null, "supera 30 s, revisar a mano")
                        return pendingStop.optional {
                            val limit = monitor?.await() ?: threads
                            diagnostic.setPhase("review")
                            _uiState.update { it.copy(generationPhase = "Revisando fragmento ${index + 1} con Whisper",
                                etaLowMillis = null, etaHighMillis = null) }
                            try {
                                val heard = reviewer.review(audio, cancelRequested, limit)
                                SpeechReview.Take(value, SpeechReview.compare(chunks[index], heard))
                            } catch (e: Exception) {
                                if (cancelRequested.get() || e is CancellationException) throw CancellationException()
                                SpeechReview.Take(value, null, "no se pudo verificar")
                            }
                        } ?: SpeechReview.Take(value, null, "revisión interrumpida, revisar a mano")
                    }
                    fun savePart(index: Int, audio: FloatArray, millis: Long, seed: Long, note: String) {
                        val at = sink.sampleCount / 24_000
                        val mark = if (note.isBlank()) "" else "Fragmento ${index + 1} · %d:%02d · %s".format(at / 60, at % 60, note)
                        if (mark.isNotBlank()) {
                            issues.add(mark)
                            diagnostic.warning(mark)
                        }
                        if (!truncated) job?.commit(index, audio, millis, seed, mark)
                        sink.append(audio, 24_000)
                        completed++
                        nativeMillis += millis
                    }
                    if (completed == chunks.size) {
                        backend = "CPU"
                        diagnostic.setBackend(backend)
                    } else if (variant.alternative) {
                        backend = "CPU"
                        diagnostic.setBackend(backend)
                        _uiState.update { it.copy(resultBackend = backend, resultMode = mode) }
                        VoicesCpu.withResidentModel(narration && variant.cosy) {
                            for ((index, chunk) in chunks.withIndex()) {
                                if (index < completed) continue
                                if (cancelRequested.get()) throw CancellationException("Generación cancelada")
                                _uiState.update { it.copy(currentChunk = index + 1) }
                                var elapsed = 0L
                                val attemptThreads = mutableListOf<Int>()
                                val selected = SpeechReview.best(reviewMode, pendingStop) { attempt ->
                                    val limit = monitor?.await() ?: threads
                                    attemptThreads.add(limit)
                                    diagnostic.setPhase("generate")
                                    _uiState.update { it.copy(generationPhase = "Generando fragmento ${index + 1}/${chunks.size}") }
                                    val params = sampling.forAttempt(index, attempt)
                                    val start = SystemClock.elapsedRealtime()
                                    val audio = alternativeAudio(variant, selectedVoice, transcript, chunk, limit, params, index, cosy, language)
                                    elapsed += SystemClock.elapsedRealtime() - start
                                    assess(index, audio to params.seedForChunk(index).toLong(), audio)
                                }
                                val (audio, seed) = selected.value
                                savePart(index, audio, elapsed, seed, selected.message)
                                diagnostic.chunk(index + 1, TextChunks.count(chunk), elapsed, audio.size, 24_000,
                                    attemptThreads = attemptThreads)
                                diagnostic.nativeDetails(index + 1, seed, null)
                                diagnostic.checkpoint()
                                if (completed < chunks.size) pendingStop.rethrow()
                            }
                        }
                    } else withSynthesisEngine { native ->
                        val preparationThreads = monitor?.await() ?: threads
                        diagnostic.setPhase("preparation")
                        val speechVoice = prepareSynthesisVoice(native, variant, selectedVoice, transcript, diagnostic, preparationThreads) {
                            backend = native.getActiveBackendName().orEmpty().ifBlank { "Sin confirmar" }
                            diagnostic.setBackend(backend)
                            if (requestedBackend.id == "gpu" && backend.startsWith("CPU", ignoreCase = true)) {
                                diagnostic.warning("Se solicitó GPU, pero el motor informó CPU como backend efectivo.")
                            }
                            diagnostic.capture("model_ready", true)
                            _uiState.update { it.copy(resultBackend = backend, resultMode = mode) }
                        }
                        val ort = if (narration && variant.id == "1_7b_q4_bf16_codec" &&
                            modelVerifier.isVerified(onnxFile, Narration.decoder)) onnxFile.absolutePath else null
                        val key = "eta-v3-segmented-${ort != null}-$narration-${variant.id}-$backend-$threads-$mode-$language"
                        var rates = preferences.getString("$key-rates", "").orEmpty().split(',').mapNotNull { it.toDoubleOrNull() }
                        var tails = preferences.getString("$key-tails", "").orEmpty().split(',').mapNotNull { it.toLongOrNull() }
                        for ((index, chunk) in chunks.withIndex()) {
                            if (index < completed) continue
                            throwIfCancelRequested(native)
                            Narration.configure(narration && mode == "icl", ort)
                            val chunkStart = SystemClock.elapsedRealtime()
                            var firstAt = 0L
                            var firstFrame = 0
                            var lastAt = 0L
                            var framesSeen = 0
                            var decodeStartedAt: Long? = null
                            val attemptThreads = mutableListOf<Int>()
                            _uiState.update { it.copy(currentChunk = index + 1, synthesisFrames = 0,
                                generationPhase = "Generando fragmento ${index + 1}/${chunks.size}", etaLowMillis = null, etaHighMillis = null) }
                            native.setProgressCallback { frames, maxTokens ->
                                val now = SystemClock.elapsedRealtime()
                                if (firstAt == 0L && frames > 0) { firstAt = now; firstFrame = frames }
                                if (frames > 0) { framesSeen = frames; lastAt = now }
                                val decoding = maxTokens == -1
                                if (decoding && decodeStartedAt == null) decodeStartedAt = now
                                val matchingTails = if (attemptThreads.lastOrNull() == threads) tails else emptyList()
                                val estimate = if (!decoding) GenerationEstimate.remaining(TextChunks.count(chunk), frames,
                                    now - firstAt, frames - firstFrame, rates, matchingTails) else null
                                diagnostic.setPhase(if (decoding) "decode" else "generate")
                                _uiState.update { current -> current.copy(
                                    status = if (cancelRequested.get()) "Cancelación solicitada; esperando al motor" else "Generando audio",
                                    generationPhase = if (decoding) "Decodificando fragmento ${index + 1}/${chunks.size}" else "Generando fragmento ${index + 1}/${chunks.size}",
                                    etaLowMillis = if (decoding) matchingTails.minOrNull()?.times(0.75)?.toLong() else estimate?.lowMillis,
                                    etaHighMillis = if (decoding) matchingTails.maxOrNull()?.times(1.5)?.toLong() else estimate?.highMillis,
                                    etaIncludesDecode = matchingTails.isNotEmpty(), etaObservedAtMillis = current.operationElapsedMillis,
                                    synthesisFrames = frames, maxAudioTokens = if (maxTokens >= 0) maxTokens else current.maxAudioTokens) }
                            }
                            var callMillis = 0L
                            var spent = 0L
                            var nativeCallStartedAt = 0L
                            var nativeCallReturnedAt = 0L
                            val selected = SpeechReview.best(reviewMode, pendingStop) { attempt ->
                                val limit = monitor?.await() ?: threads
                                if (monitor != null) check(native.setCpuThreads(limit)) { "No se pudo ajustar la carga de CPU." }
                                attemptThreads.add(limit)
                                diagnostic.setPhase("generate")
                                if (attempt > 0) {
                                    diagnostic.event("review_retry_${index + 1}_$attempt")
                                    framesSeen = 0
                                    firstAt = 0L
                                    decodeStartedAt = null
                                    Narration.configure(narration && mode == "icl", ort)
                                    _uiState.update { it.copy(generationPhase = "Reintentando fragmento ${index + 1}/${chunks.size}") }
                                }
                                throwIfCancelRequested(native)
                                val params = QwenEngine.NativeParams(languageId = language, temperature = sampling.temperature,
                                    seed = sampling.forAttempt(index, attempt).seedForChunk(index).toLong())
                                nativeCallStartedAt = SystemClock.elapsedRealtime()
                                val take = speechVoice.speak(native, chunk.trim(), params)
                                nativeCallReturnedAt = SystemClock.elapsedRealtime()
                                callMillis += nativeCallReturnedAt - nativeCallStartedAt
                                spent += take.timeMs
                                if (narration && mode == "icl") diagnostic.event("prefill_reused_rows_${Narration.reusedRows()}")
                                if (ort != null) diagnostic.event(if (Narration.usedOnnx()) "decode_onnx_cpu" else "decode_bf16_fallback")
                                throwIfCancelRequested(native)
                                val pcm = take.audio
                                check(take.success && pcm != null && pcm.isNotEmpty()) { take.errorMsg ?: "El motor no produjo audio." }
                                check(take.sampleRate == 24_000) { "Frecuencia de audio inesperada." }
                                val cut = framesSeen >= params.maxAudioTokens || pcm.size >= params.maxAudioTokens * 1920
                                val candidate = Triple(take, framesSeen, cut)
                                if (cut) SpeechReview.Take(candidate, null, "límite acústico")
                                else assess(index, candidate, pcm)
                            }
                            val (result, chosenFrames, cut) = selected.value
                            truncated = cut
                            framesSeen = chosenFrames
                            val audio = requireNotNull(result.audio)
                            savePart(index, audio, spent, result.resolvedSeed, selected.message)
                            diagnostic.chunk(index + 1, TextChunks.count(chunk), spent, audio.size, result.sampleRate,
                                framesSeen, if (truncated) "acoustic_token_limit_reached" else null,
                                attemptThreads = attemptThreads,
                                timings = mapOf("tokenize" to result.tokenizeMs, "encode" to result.encodeMs,
                                    "generate" to result.generateMs, "decode" to result.decodeMs,
                                    "decodeGraphCompute" to result.decodeGraphComputeMs),
                                observedTimings = mapOf("nativeCall" to callMillis,
                                    "beforeDecodeEvent" to decodeStartedAt?.let { it - nativeCallStartedAt },
                                    "afterDecodeEvent" to decodeStartedAt?.let { nativeCallReturnedAt - it }))
                            diagnostic.nativeDetails(index + 1, result.resolvedSeed, result.nativeTimingsJson)
                            diagnostic.checkpoint()
                            if (completed < chunks.size) pendingStop.rethrow()
                            if (truncated) { diagnostic.warning("Se alcanzó el límite acústico; se detuvo el trabajo para evitar omisiones silenciosas."); break }
                            val duration = audio.size.toDouble() / result.sampleRate
                            rates = (rates + TextChunks.count(chunk) / duration).takeLast(5)
                            if (attemptThreads.last() == threads && lastAt > chunkStart)
                                tails = (tails + (nativeCallReturnedAt - lastAt).coerceAtLeast(0)).takeLast(5)
                            preferences.edit().putString("$key-rates", rates.joinToString(",")).putString("$key-tails", tails.joinToString(",")).apply()
                            diagnostic.capture("chunk_saved", true)
                        }
                    }
                } catch (error: Throwable) {
                    problem = error
                } finally {
                    sampleCount = writer?.sampleCount ?: 0L
                    runCatching { writer?.close() }.onFailure { if (problem == null) problem = it }
                    _uiState.update { it.copy(canCancel = false, cancelling = false, coolingMessage = null, reducedThreads = null,
                        generationPhase = "Guardando resultado y registro") }
                    status = when {
                        truncated -> "truncated"
                        completed == chunks.size -> "completed"
                        completed > 0 -> "partial"
                        cancelRequested.get() || problem is CancellationException -> "cancelled"
                        else -> "failed"
                    }
                    diagnostics?.let { diagnostic ->
                        diagnostic.stopSampling()
                        diagnostic.capture("after_native_release", true)
                        backgroundFailure?.let { diagnostic.warning(it); diagnostic.event("background_service_interrupted") }
                        diagnostic.finish(status, SystemClock.elapsedRealtime() - started, sampleCount, 24_000, problem?.javaClass?.simpleName)
                        runCatching { diagnostic.writeTo(generationDir) }.onSuccess { reportFile = it }
                    }
                    if (completed > 0 && sampleCount > 0) {
                        val entity = GenerationEntity(text = originalText, readingText = readingText, voiceId = selectedVoice?.voiceId,
                            voiceName = selectedVoice?.name ?: "Voz predeterminada", wavPath = outputFile.absolutePath,
                            sampleRate = 24_000, sampleCount = Math.toIntExact(sampleCount), synthesisMillis = nativeMillis,
                            modelId = variant.id, modelName = variant.displayName, backend = backend, cpuThreads = threads,
                            cloningMode = mode, reportPath = reportFile?.absolutePath, totalMillis = SystemClock.elapsedRealtime() - started,
                            chunkCount = chunks.size, completedChunks = completed, status = status, languageId = language)
                        runCatching { dao.insertGeneration(entity) }.onSuccess { id ->
                            saved = entity.copy(generationId = id)
                            if (issues.isNotEmpty()) preferences.edit().putString("review-$id", issues.joinToString("\n")).apply()
                            if (status == "completed") job?.discard()
                        }
                            .onFailure { problem = it; unsaved = entity }
                    } else outputFile.delete()
                }
            }
            stopBusyTicker()
            reportFile?.let { preferences.edit().putString("last-report", it.absolutePath).apply() }
            unsavedGeneration = unsaved
            refreshJobs()
            val audio = (saved ?: unsaved)?.takeIf { outputFile.isFile }
            val complete = status == "completed"
            _uiState.update { it.copy(busy = false, loaded = false, canCancel = false, cancelling = false,
                status = when { complete && saved != null -> "Audio completo y guardado; memoria del modelo liberada"
                    complete && audio != null -> "Audio listo; no se pudo agregar al historial"
                    completed > 0 -> "Audio parcial conservado ($completed/${chunks.size} fragmentos); memoria liberada"
                    status == "cancelled" -> "Generación cancelada; registro disponible"
                    else -> "Falló la generación; registro disponible si pudo guardarse" },
                error = backgroundFailure ?: if (problem != null && problem !is CancellationException && !cancelRequested.get()) problem?.message else null,
                sampleCount = audio?.sampleCount ?: 0, sampleRate = 24_000,
                reviewSummary = issues.joinToString("\n"),
                synthesisMillis = nativeMillis, generationPhase = "", etaLowMillis = null, etaHighMillis = null,
                resultModelName = variant.displayName, resultBackend = backend, resultThreads = threads, resultMode = mode,
                resultStatus = status, resultReportPath = reportFile?.absolutePath, resultTotalMillis = SystemClock.elapsedRealtime() - started,
                resultChunks = completed, plannedChunks = chunks.size, currentChunk = completed, resultText = originalText,
                resultReadingText = readingText, resultGenerationId = audio?.generationId) }
            GenerationForegroundService.stop(getApplication())
        }
    }

    private fun alternativeAudio(
        variant: ModelVariant, voice: VoiceProfileEntity?, transcript: String, text: String,
        threads: Int, sampling: ResolvedGenerationSampling, index: Int, cosy: CosySettings, language: Int,
    ): FloatArray = synchronized(nativeLock) {
        if (cancelRequested.get()) throw CancellationException("Generación cancelada")
        require(voice != null) { "Elegí una voz con audio y transcripción." }
        engine?.close()
        engine = null
        val directory = modelDirectory(variant)
        if (index == 0) check(variant.files.all { isVerifiedModelFile(File(directory, it.name), it) }) {
            "Verificá y repará el modelo en Ajustes."
        }
        val result = if (variant.llama) {
            LlamaTts.synthesize(variant, directory, File(voice.referenceWavPath), transcript, text,
                language, threads, sampling, index, cancelRequested)
        } else VoicesCpu.synthesize(variant, directory, File(voice.referenceWavPath), transcript,
            text.trim(), threads, sampling, index, cancelRequested, cosy)
        if (cancelRequested.get()) throw CancellationException("Generación cancelada")
        result
    }

    internal fun synthesizePreview(request: AudioPreview.Phrase, source: AudioEditorDocument? = null) {
        require(request.sourceId == source?.generation?.generationId)
        val text = request.text
        val current = _uiState.value
        if (current.busy || recorderState.value.isRecording || text.isEmpty() ||
            TextChunks.count(text) > ReadingText.PREVIEW_CHARACTERS) return
        clearPreview()
        val recordedModelId = source?.generation?.modelId
        val variant = if (recordedModelId == null) selectedVariant() else QwenModel.variants.firstOrNull { it.id == recordedModelId }
        if (variant == null) {
            _uiState.update { it.copy(previewMessage = "El modelo original ya no está disponible. Reutilizá el texto en Estudio con otro modelo.") }
            return
        }
        if (!isModelReady(variant)) {
            val model = variant.displayName
            _uiState.update { it.copy(previewMessage = "Elegí y descargá $model en Estudio antes de generar.") }
            return
        }
        val sampling = runCatching {
            if (variant.cosy) current.cosy.instruction()
            resolveSampling()
        }.getOrElse { error ->
            _uiState.update { it.copy(previewMessage = error.message) }
            return
        }
        stopAudio()
        startBusy("Preparando la prueba", preview = true)
        viewModelScope.launch {
            var resultAvailable = false
            var takeComplete = true
            var message: String? = null
            try {
                withContext(Dispatchers.IO) {
                    val defaultVoiceId = if (source == null) current.selectedVoiceId else source.generation.voiceId
                    val voiceId = request.referenceVoiceId ?: defaultVoiceId
                    val selectedVoice = voiceId?.let { dao.getVoice(it) ?: error("La voz de este audio no está disponible.") }
                    val originalMode = source?.generation?.cloningMode
                    val useIcl = variant.alternative || request.referenceVoiceId != null || (originalMode?.let { it == "icl" } ?: current.useIcl)
                    val transcript = synthesisTranscript(selectedVoice, useIcl)
                    check(request.referenceVoiceId == null || transcript.isNotBlank()) { "La referencia expresiva necesita su transcripción." }
                    check(originalMode != "icl" || transcript.isNotBlank()) { "La voz necesita su transcripción para generar otra toma." }
                    if (variant.id != current.selectedModelId) synchronized(nativeLock) {
                        engine?.close()
                        engine = null
                        _uiState.update { it.copy(loaded = false, activeBackendName = null) }
                    }
                    val samples = if (variant.alternative) {
                        _uiState.update { it.copy(generationPhase = "Generando la prueba") }
                        alternativeAudio(variant, selectedVoice, transcript, text,
                            selectedCpuThreadCount(), sampling, 0, current.cosy, source?.languageId ?: current.selectedLanguageId)
                    } else withSynthesisEngine { native ->
                        val voice = prepareSynthesisVoice(native, variant, selectedVoice, transcript)
                        val params = QwenEngine.NativeParams(languageId = source?.languageId ?: current.selectedLanguageId,
                            temperature = sampling.temperature, seed = sampling.seed.toLong())
                        _uiState.update { it.copy(generationPhase = "Generando la prueba") }
                        var framesSeen = 0
                        native.setProgressCallback { frames, maxTokens ->
                            framesSeen = maxOf(frames, framesSeen)
                            if (maxTokens == -1) _uiState.update { it.copy(generationPhase = "Decodificando la prueba") }
                        }
                        throwIfCancelRequested(native)
                        val result = voice.speak(native, text, params)
                        throwIfCancelRequested(native)
                        val audio = result.audio
                        check(result.success && audio != null && audio.isNotEmpty()) { result.errorMsg ?: "El motor no produjo audio." }
                        takeComplete = framesSeen < params.maxAudioTokens && audio.size < params.maxAudioTokens * 1920
                        if (!takeComplete) message = "La prueba llegó al límite de audio. Probá con un tramo más corto."
                        audio
                    }
                    if (request.expression == VoiceExpression.NATURAL) {
                        StreamingWavWriter(previewFile, 24_000).use { it.append(samples, 24_000) }
                    } else {
                        val raw = File.createTempFile("phrase-", ".wav", previewFile.parentFile)
                        try {
                            StreamingWavWriter(raw, 24_000).use { it.append(samples, 24_000) }
                            _uiState.update { it.copy(generationPhase = "Ajustando la expresión") }
                            ExpressionAudio.render(raw, previewFile, WaveRange(0, samples.size.toLong()), request.expression)
                        } finally {
                            raw.delete()
                        }
                    }
                }
                resultAvailable = !cancelRequested.get()
            } catch (error: CancellationException) {
                if (!cancelRequested.get() || cleared.get()) throw error
            } catch (error: Exception) {
                message = error.message ?: "No se pudo generar la prueba."
            } finally {
                if (!resultAvailable) previewFile.delete()
                stopBusyTicker()
                val cancelled = cancelRequested.get()
                _uiState.update { it.copy(busy = false, canCancel = false, cancelling = false,
                    generationPhase = "", previewInProgress = false, preview = request.takeIf { resultAvailable },
                    previewCanSave = resultAvailable && takeComplete && source != null,
                    status = if (it.modelReady) "Modelo listo" else "Modelo sin descargar",
                    previewMessage = if (cancelled) "Prueba cancelada." else message) }
            }
            if (source == null && resultAvailable && GenerationRuntime.isUiVisible) playPreview()
        }
    }

    internal fun previewExpression(source: AudioEditorDocument, request: AudioPreview.Selection) {
        require(request.sourceId == source.generation.generationId)
        if (_uiState.value.busy || request.expression == VoiceExpression.NATURAL) return
        clearPreview()
        stopAudio()
        startBusy("Ajustando la expresión")
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    ExpressionAudio.render(source.file, previewFile, request.range, request.expression)
                }
            }
            stopBusyTicker()
            _uiState.update { it.copy(busy = false, status = if (it.modelReady) "Modelo listo" else "Modelo sin descargar",
                preview = request.takeIf { result.isSuccess }, previewCanSave = result.isSuccess,
                previewMessage = result.exceptionOrNull()?.let { error -> error.message ?: "No se pudo ajustar la expresión." }) }
            result.exceptionOrNull()?.let { if (it is CancellationException) throw it }
            if (result.isSuccess && GenerationRuntime.isUiVisible) playPreview()
        }
    }

    fun playPreview() {
        if (!_uiState.value.busy && _uiState.value.preview != null) playPreviewFile()
    }

    fun clearPreview() {
        if (_uiState.value.previewInProgress) return
        if (activePlayerIsPreview) stopAudio()
        if (_uiState.value.preview != null) previewFile.delete()
        _uiState.update { it.copy(preview = null, previewCanSave = false, previewMessage = null) }
    }

    private fun resolveSampling(): ResolvedGenerationSampling {
        val seedText = _uiState.value.fixedSeedText
        val seed = if (seedText.isBlank()) null else seedText.toIntOrNull()
            ?: error("La semilla debe estar entre 1 y 2147483647.")
        return GenerationSampling(_uiState.value.temperature, seed).resolve()
    }

    fun cancelSynthesis() {
        if (!_uiState.value.canCancel || !_uiState.value.busy || !cancelRequested.compareAndSet(false, true)) return
        _uiState.update { it.copy(cancelling = true, status = "Cancelación solicitada; esperando al motor") }
        transcriber.cancel()
        turboReviewer.cancel()
        // Global atomic signal: never wait for the monitor held by synchronous inference.
        engine?.requestCancel()
    }

    private fun throwIfCancelRequested(native: QwenEngine) {
        if (cancelRequested.get()) {
            native.requestCancel()
            throw CancellationException("Generación cancelada")
        }
    }

    fun startVoiceRecording() {
        if (_uiState.value.busy || !_uiState.value.modelReady || recorderState.value.isRecording) return
        val file = File(voiceDir, "pending-${System.currentTimeMillis()}.wav")
        if (!recorder.start(file)) {
            _uiState.update { it.copy(error = "No se pudo iniciar el micrófono") }
        }
    }

    fun stopVoiceRecordingAndCreate(name: String, referenceText: String = "") {
        if (_uiState.value.busy) return
        val result = recorder.stop() ?: return
        createVoice(name, referenceText, "Creando perfil de voz") { result }
    }

    fun importVoice(uri: Uri, name: String, referenceText: String = "") {
        if (_uiState.value.busy || !_uiState.value.modelReady || recorderState.value.isRecording) return
        createVoice(name, referenceText, "Importando audio y creando perfil") {
            val pending = File(voiceDir, "import-${UUID.randomUUID()}.wav")
            AudioImporter.importAudio(getApplication(), uri, pending)
        }
    }

    private fun createVoice(name: String, referenceText: String, status: String, source: suspend () -> RecordingResult) {
        val trimmedName = name.trim().ifBlank { "Voz ${voices.value.size + 1}" }
        startBusy(status = status)
        viewModelScope.launch {
            val created = runCatching {
                withContext(Dispatchers.IO) {
                    val voiceId = "voice-${UUID.randomUUID()}"
                    val targetDir = File(voiceDir, voiceId).apply { mkdirs() }
                    var input: RecordingResult? = null
                    try {
                        input = source()
                        require(input.durationMillis in 3_000L..30_100L) {
                            "La referencia debe durar entre 3 y 30 segundos; se recomiendan 10 a 15 segundos de voz limpia."
                        }
                        val reference = File(targetDir, "reference.wav")
                        input.file.copyTo(reference, overwrite = true)
                        val transcript = VoicePromptFiles.saveTranscript(reference, referenceText)
                        val variant = selectedVariant()
                        val embedding = File(targetDir, "speaker-${variant.id}.json")
                        if (!variant.alternative) withEngineContext { native ->
                          try {
                            loadReferenceEncoder(native, variant)
                            check(native.extractSpeakerEmbedding(reference.absolutePath, embedding.absolutePath)) {
                                native.getLastError() ?: "No se pudo extraer el perfil de voz."
                            }
                            if (transcript.isNotBlank()) {
                                prepareIclPrompt(native, variant, reference, transcript, encoderReady = true)
                            }
                          } finally {
                            native.close()
                            engine = null
                            _uiState.update { it.copy(loaded = false, activeBackendName = null) }
                          }
                        }
                        val voice = VoiceProfileEntity(
                            voiceId = voiceId,
                            name = makeUniqueVoiceName(trimmedName),
                            referenceWavPath = reference.absolutePath,
                            speakerEmbeddingPath = embedding.absolutePath,
                            durationMillis = input.durationMillis,
                        )
                        dao.insertVoice(voice)
                        voice
                    } catch (error: Throwable) {
                        targetDir.deleteRecursively()
                        throw error
                    } finally {
                        input?.file?.delete()
                    }
                }
            }

            created.fold(
                onSuccess = { voice ->
                    stopBusyTicker()
                    preferences.edit().putString("voice-id", voice.voiceId).apply()
                    _uiState.update {
                        it.copy(
                            busy = false,
                            selectedVoiceId = voice.voiceId,
                            status = "Voz creada",
                            snackbarMessage = "Perfil guardado y seleccionado",
                            error = null,
                        )
                    }
                },
                onFailure = { throwable ->
                    if (throwable is CancellationException) throw throwable
                    stopBusyTicker()
                    _uiState.update {
                        it.copy(
                            busy = false,
                            status = "No se pudo crear la voz",
                            error = throwable.message ?: "No se pudo crear la voz",
                        )
                    }
                },
            )
        }
    }

    fun cancelVoiceRecording() {
        recorder.cancel()
    }

    fun saveVoiceTranscript(voice: VoiceProfileEntity, text: String) {
        if (_uiState.value.busy || recorderState.value.isRecording) return
        startBusy("Guardando transcripción")
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) { VoicePromptFiles.saveTranscript(File(voice.referenceWavPath), text) }
            }
            stopBusyTicker()
            result.onSuccess { saved ->
                _voiceTranscripts.update { it + (voice.voiceId to saved) }
                _uiState.update { it.copy(busy = false, status = "Transcripción guardada", error = null, transcriptVoiceId = null,
                    snackbarMessage = if (saved.isBlank()) "Modo solo timbre: sin transcripción" else "ICL activado; se preparará al generar") }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                _uiState.update { it.copy(busy = false, status = "No se pudo guardar la transcripción", error = error.message, transcriptionError = error.message) }
            }
        }
    }

    fun deleteVoice(voice: VoiceProfileEntity) {
        if (!_uiState.value.busy && !recorderState.value.isRecording)
            _uiState.update { it.copy(pendingDeletion = PendingDeletion.Voice(voice)) }
    }

    fun uninstallModel(modelId: String) {
        if (!_uiState.value.busy && !recorderState.value.isRecording && modelId in _uiState.value.reclaimableModelBytes)
            _uiState.update { it.copy(pendingDeletion = PendingDeletion.Model(modelId)) }
    }

    fun dismissDeletion() {
        if (!_uiState.value.busy) _uiState.update { it.copy(pendingDeletion = null) }
    }

    fun confirmDeletion() {
        if (_uiState.value.busy || recorderState.value.isRecording) return
        val pending = _uiState.value.pendingDeletion ?: return
        _uiState.update { it.copy(pendingDeletion = null) }
        stopAudio()
        startBusy("Eliminando archivos")
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    when (pending) {
                        is PendingDeletion.Model -> {
                            val variant = QwenModel.variants.first { it.id == pending.modelId }
                            synchronized(nativeLock) { engine?.close(); engine = null }
                            _uiState.update { it.copy(loaded = false, activeBackendName = null, supportsCloning = null, speakerEmbeddingDim = 0) }
                            modelStorage.remove(variant, modelVerifier::invalidate)
                        }
                        is PendingDeletion.Voice -> {
                            val voice = pending.voice
                            val reference = PrivateFiles.child(voiceDir, File(voice.referenceWavPath))
                            val folder = requireNotNull(reference.parentFile)
                            PrivateFiles.deleteTree(voiceDir, folder)
                            dao.deleteVoice(voice)
                            _voiceTranscripts.update { it - voice.voiceId }
                            if (_uiState.value.selectedVoiceId == voice.voiceId) {
                                preferences.edit().remove("voice-id").apply()
                                _uiState.update { it.copy(selectedVoiceId = null) }
                            }
                        }
                        is PendingDeletion.Generation -> {
                            val generation = pending.generation
                            val files = mutableListOf(File(generation.wavPath))
                            generation.reportPath?.let { path ->
                                files += File(path)
                                files += File(path).resolveSibling(File(path).nameWithoutExtension + ".txt")
                            }
                            files.forEach { PrivateFiles.child(generationDir, it) }
                            files.forEach { PrivateFiles.deleteFile(generationDir, it) }
                            dao.deleteGeneration(generation)
                            preferences.edit().remove("review-${generation.generationId}").apply()
                            if (_uiState.value.resultGenerationId == generation.generationId) {
                                _uiState.update { it.copy(sampleCount = 0, sampleRate = 0, resultReportPath = null,
                                    savedFileName = null, resultStatus = null, resultText = "", resultReadingText = null,
                                    resultGenerationId = null) }
                            }
                        }
                    }
                }
            }
            result.exceptionOrNull()?.let { if (it is CancellationException) throw it }
            val status = if (result.isSuccess) when (pending) {
                is PendingDeletion.Model -> "Modelo desinstalado; voces e historial conservados"
                is PendingDeletion.Voice -> "Voz eliminada; audios del historial conservados"
                is PendingDeletion.Generation -> "Audio y registro eliminados"
            } else "No se pudo completar la eliminación"
            refreshModelState(status)
            _uiState.update { it.copy(error = result.exceptionOrNull()?.message, snackbarMessage = status) }
        }
    }

    internal suspend fun loadAudioEditor(id: Long): AudioEditorDocument {
        val liveResult = unsavedGeneration.takeIf { id == 0L }
        return withContext(Dispatchers.IO) {
            val generation = liveResult ?: dao.getGeneration(id) ?: error("No se encontró el audio.")
            val file = PrivateFiles.child(generationDir, File(generation.wavPath))
            check(file.isFile) { "El archivo de audio ya no está disponible." }
            val layout = EditableWave.inspect(file)
            val languageId = generation.languageId ?: generation.reportPath?.let { path ->
                runCatching {
                    val report = PrivateFiles.child(generationDir, File(path))
                    JSONObject(report.readText()).optJSONObject("parameters")?.optInt("languageId")
                        ?.takeIf { id -> languageOptions.any { it.id == id } }
                }.getOrNull()
            }
            AudioEditorDocument(generation, file, layout, EditableWave.peaks(file, layout), languageId)
        }
    }

    internal fun saveAudioEdit(source: AudioEditorDocument, range: WaveRange, edit: WaveEdit, preview: AudioPreview? = null) {
        val current = _uiState.value
        if (current.busy) return
        val sourceId = source.generation.generationId
        val takesAudio = edit == WaveEdit.REPLACE || edit == WaveEdit.INSERT
        val matchingSelection = preview !is AudioPreview.Selection || (edit == WaveEdit.REPLACE && preview.range == range)
        if (takesAudio && (!current.previewCanSave || preview?.sourceId != sourceId || current.preview != preview || !matchingSelection)) {
            _audioEditSave.value = AudioEditSave(sourceId, error = "Prepará de nuevo esta edición antes de guardar.")
            return
        }
        val action = when (edit) {
            WaveEdit.KEEP -> "Recorte"
            WaveEdit.REMOVE -> "Tramo eliminado"
            WaveEdit.REPLACE -> "Tramo reemplazado"
            WaveEdit.INSERT -> "Toma insertada"
        }
        val label = when {
            preview is AudioPreview.Selection -> "Expresión: ${preview.expression.label}"
            preview != null && preview.expression != VoiceExpression.NATURAL -> "$action · ${preview.expression.label}"
            else -> action
        }
        stopAudio()
        _audioEditSave.value = AudioEditSave(sourceId, saving = true)
        startBusy("Guardando copia editada")
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val output = File(generationDir, "edit-${UUID.randomUUID()}.wav")
                    val layout = EditableWave.saveCopy(source.file, output, range, edit, previewFile.takeIf { takesAudio })
                    try {
                        dao.insertGeneration(source.generation.copy(
                            generationId = 0, wavPath = output.absolutePath, sampleRate = layout.sampleRate,
                            sampleCount = Math.toIntExact(layout.frames), synthesisMillis = 0L,
                            createdAt = System.currentTimeMillis(), reportPath = null, totalMillis = null,
                            chunkCount = null, completedChunks = null, status = "edited",
                            languageId = source.languageId, editLabel = label,
                        ))
                    } catch (error: Throwable) {
                        output.delete()
                        throw error
                    }
                }
            }
            stopBusyTicker()
            _uiState.update { it.copy(busy = false, status = if (result.isSuccess) "Copia guardada" else "Falló el guardado") }
            _audioEditSave.value = AudioEditSave(sourceId, savedId = result.getOrNull(),
                error = result.exceptionOrNull()?.let { it.message ?: "No se pudo guardar la copia." })
            if (result.isSuccess) clearPreview()
        }
    }

    internal fun clearAudioEditSave() {
        if (_audioEditSave.value?.saving != true) _audioEditSave.value = null
    }

    fun deleteGeneration(generation: GenerationEntity) {
        if (!_uiState.value.busy && !recorderState.value.isRecording)
            _uiState.update { it.copy(pendingDeletion = PendingDeletion.Generation(generation)) }
    }

    private fun playPreviewFile() {
        stopAudio()
        val player = MediaPlayer()
        activePlayer = player
        activePlayerIsPreview = true
        try {
            player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            player.setDataSource(previewFile.absolutePath)
            player.setOnPreparedListener { current ->
                if (activePlayer === current) {
                    current.start()
                    _uiState.update { it.copy(previewPlaying = true) }
                }
            }
            player.setOnCompletionListener { current -> if (activePlayer === current) stopAudio() }
            player.setOnErrorListener { current, _, _ ->
                if (activePlayer === current) reportPreviewError("No se pudo reproducir la prueba.")
                true
            }
            player.prepareAsync()
        } catch (error: Exception) {
            reportPreviewError(error.message ?: "No se pudo abrir el audio.")
        }
    }

    private fun reportPreviewError(message: String) {
        stopAudio()
        _uiState.update { it.copy(previewMessage = message) }
    }

    fun stopAudio() {
        activePlayer?.let { player -> runCatching { player.setOnPreparedListener(null); player.setOnCompletionListener(null); player.setOnErrorListener(null); player.release() } }
        activePlayer = null
        activePlayerIsPreview = false
        _uiState.update { it.copy(playing = false, previewPlaying = false) }
    }

    fun releaseMemory() {
        if (_uiState.value.busy) return
        if (engine == null) return
        startBusy("Liberando memoria del modelo")
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                synchronized(nativeLock) {
                    engine?.close(); engine = null
                    _uiState.update { it.copy(loaded = false, activeBackendName = null) }
                }
            }
            stopBusyTicker()
            _uiState.update { it.copy(busy = false, loaded = false, activeBackendName = null, status = "Memoria del modelo liberada") }
        }
    }

    fun exportReportToUri(path: String?, uri: Uri, asText: Boolean) {
        if (path == null) return
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val report = File(path)
                    val text = if (asText) GenerationDiagnostics.renderText(report) else GenerationDiagnostics.exportableJson(report)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                        ?: error("No se pudo abrir el destino")
                }
            }.onSuccess { _uiState.update { it.copy(snackbarMessage = "Registro exportado. No incluye el guion, la referencia ni el audio.") } }
                .onFailure { error -> _uiState.update { it.copy(error = error.message ?: "No se pudo exportar el registro") } }
        }
    }

    fun latestReportPath(): String? = File(getApplication<Application>().filesDir, "diagnostics/latest.json")
        .takeIf { it.isFile }?.absolutePath

    fun suggestedExportFileName(generation: GenerationEntity): String {
        val formatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.US)
        return "qwen3-tts-export-${LocalDateTime.now().format(formatter)}-${generation.generationId}.wav"
    }

    fun exportGenerationToUri(generation: GenerationEntity, uri: Uri) {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri)?.use { output ->
                        File(generation.wavPath).inputStream().use { input ->
                            input.copyTo(output)
                        }
                    } ?: error("No se pudo abrir el destino")
                }
            }
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            savedFileName = null,
                            snackbarMessage = "Exportación completa",
                            status = "WAV exportado",
                            error = null,
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            snackbarMessage = throwable.message ?: "No se pudo exportar WAV",
                            error = null,
                        )
                    }
                },
            )
        }
    }

    private inline fun <T> withEngineContext(block: (QwenEngine) -> T): T =
        synchronized(nativeLock) {
            check(!cleared.get()) { "La sesión del motor terminó." }
            val native = engine ?: QwenEngine().also { engine = it }
            try {
                native.resetCancellation()
                throwIfCancelRequested(native)
                block(native)
            } finally {
                if (cancelRequested.get() && engine === native) {
                    // A cancelled GGML graph can leave KV/scheduler state incomplete.
                    // Free only after native execution has returned and while holding the monitor.
                    native.close()
                    engine = null
                    _uiState.update { it.copy(loaded = false, activeBackendName = null) }
                }
            }
        }

    private inline fun <T> withEngine(variant: ModelVariant, block: (QwenEngine) -> T): T =
        withEngineContext { block(ensureEngineLoaded(variant)) }

    private inline fun <T> withSynthesisEngine(block: (QwenEngine) -> T): T = withEngineContext { native ->
        try {
            block(native)
        } finally {
            Narration.configure(false, null)
            native.setProgressCallback(null)
            _uiState.update { it.copy(generationPhase = "Liberando memoria del modelo") }
            native.close()
            engine = null
            _uiState.update { it.copy(loaded = false, activeBackendName = null) }
        }
    }

    private fun synthesisTranscript(voice: VoiceProfileEntity?, useIcl: Boolean): String =
        if (useIcl && voice != null) VoicePromptFiles.readTranscript(File(voice.referenceWavPath)) else ""

    private fun prepareSynthesisVoice(
        native: QwenEngine,
        variant: ModelVariant,
        voice: VoiceProfileEntity?,
        transcript: String,
        diagnostic: GenerationDiagnostics? = null,
        threads: Int = selectedCpuThreadCount(),
        onModelReady: () -> Unit = {},
    ): SynthesisVoice {
        val preparation = SystemClock.elapsedRealtime()
        val prompt = voice?.takeIf { transcript.isNotBlank() }?.let {
            prepareIclPrompt(native, variant, File(it.referenceWavPath), transcript, threads = threads)
        }
        diagnostic?.stage("voice_prompt_preparation", SystemClock.elapsedRealtime() - preparation)
        throwIfCancelRequested(native)
        ensureEngineLoaded(variant, diagnostic, threads)
        throwIfCancelRequested(native)
        diagnostic?.stage("preparation_and_load", SystemClock.elapsedRealtime() - preparation)
        onModelReady()
        val embedding = if (prompt == null && voice != null) speakerEmbeddingFor(native, voice, variant) else null
        return SynthesisVoice(prompt, embedding)
    }

    private fun loadReferenceEncoder(native: QwenEngine, variant: ModelVariant, threads: Int = selectedCpuThreadCount()) {
        variant.files.forEach { file ->
            check(isVerifiedModelFile(File(modelDirectory(variant), file.name), file)) {
                "El modelo no está verificado. Descargalo en Estudio o reparalo en Ajustes → Almacenamiento de modelos."
            }
        }
        configureBackend(native)
        native.setCpuThreads(threads)
        // This call unloads the transformer/decoder; ensureEngineLoaded must run before synthesis.
        _uiState.update { it.copy(loaded = false, supportsCloning = null, status = "Cargando encoder de referencia") }
        check(native.loadIclPromptEncoder(modelDirectory(variant).absolutePath, variant.talkerName)) {
            native.getLastError() ?: "No se pudo cargar el encoder de referencia."
        }
    }

    private fun prepareIclPrompt(
        native: QwenEngine,
        variant: ModelVariant,
        reference: File,
        transcript: String,
        encoderReady: Boolean = false,
        threads: Int = selectedCpuThreadCount(),
    ): File {
        throwIfCancelRequested(native)
        _uiState.update { it.copy(generationPhase = "Preparando la voz de referencia") }
        val prompt = VoicePromptFiles.promptFile(reference, variant.id, transcript)
        if (prompt.isFile && prompt.length() > 0L) return prompt
        if (!encoderReady) loadReferenceEncoder(native, variant, threads)
        _uiState.update { it.copy(status = "Preparando ICL: audio y transcripción") }
        val pending = File(prompt.parentFile, ".${prompt.name}.${UUID.randomUUID()}.tmp")
        try {
            ReferenceWave.withIclReference(reference) { prepared ->
                check(native.extractIclPrompt(prepared.absolutePath, transcript, pending.absolutePath)) {
                    native.getLastError() ?: "No se pudo crear el prompt ICL. Revisá la transcripción y el audio."
                }
            }
            check(pending.isFile && pending.length() > 0L) { "El prompt ICL quedó vacío." }
            check(pending.renameTo(prompt)) { "No se pudo guardar el prompt ICL." }
        } finally {
            pending.delete()
        }
        return prompt
    }

    private fun ensureEngineLoaded(variant: ModelVariant, diagnostics: GenerationDiagnostics? = null,
                                   threads: Int = selectedCpuThreadCount()): QwenEngine {
        if (!_uiState.value.loaded) {
            val checkStarted = SystemClock.elapsedRealtime()
            _uiState.update { it.copy(generationPhase = "Verificando modelo") }
            variant.files.forEach { file ->
                check(isVerifiedModelFile(File(modelDirectory(variant), file.name), file)) {
                    "El archivo ${file.name} no coincide con el modelo esperado. Reparalo en Ajustes → Almacenamiento de modelos."
                }
            }
            diagnostics?.stage("model_integrity_check", SystemClock.elapsedRealtime() - checkStarted)
        }
        val native = engine ?: QwenEngine().also { engine = it }
        configureBackend(native)
        native.setCpuThreads(threads)
        if (!_uiState.value.loaded) {
            val loadStarted = SystemClock.elapsedRealtime()
            _uiState.update { it.copy(generationPhase = "Cargando modelo") }
            if (!native.loadModels(modelDirectory(variant).absolutePath, variant.talkerName)) {
                val reason = native.getLastError() ?: "No se pudo cargar el modelo local"
                error(if (selectedBackendOption().id == "gpu") "$reason. Podés volver a CPU en Ajustes → Rendimiento." else reason)
            }
            diagnostics?.stage("native_model_load", SystemClock.elapsedRealtime() - loadStarted)
            val caps = native.getModelCapabilities()
            _uiState.update {
                it.copy(
                    loaded = true,
                    cpuThreads = native.getCpuThreads(),
                    activeBackendName = native.getActiveBackendName()?.takeIf { name -> name.isNotBlank() },
                    supportsCloning = caps?.supportsCloning,
                    speakerEmbeddingDim = caps?.speakerEmbeddingDim ?: 0,
                )
            }
        }
        return native
    }

    /** Embeddings can have different dimensions across 0.6B and 1.7B; reuse the WAV, not another model's embedding. */
    private fun speakerEmbeddingFor(native: QwenEngine, voice: VoiceProfileEntity, variant: ModelVariant): String {
        val reference = File(voice.referenceWavPath)
        check(reference.isFile) { "No se encuentra la referencia de ${voice.name}. Volvé a importar esa voz." }
        val embeddingVariantId = if (variant.talker == QwenModel.variantById("1_7b_q4_k_m").talker) "1_7b_q4_k_m" else variant.id
        val embedding = File(reference.parentFile, "speaker-$embeddingVariantId.json")
        if (!embedding.isFile || embedding.length() == 0L) {
            val success = native.extractSpeakerEmbedding(reference.absolutePath, embedding.absolutePath)
            if (!success) {
                embedding.delete()
                error(native.getLastError() ?: "No se pudo preparar ${voice.name} para ${variant.displayName}")
            }
        }
        return embedding.absolutePath
    }

    private fun preferredCpuThreadCount(): Int {
        return Runtime.getRuntime().availableProcessors().coerceIn(1, 5)
    }

    private fun selectedCpuThreadCount(): Int =
        _uiState.value.selectedCpuThreads.takeIf { it > 0 } ?: preferredCpuThreadCount()

    private fun selectedBackendOption(): BackendOption =
        backendOptionById(_uiState.value.selectedBackendId)

    private fun configureBackend(native: QwenEngine) {
        val backend = selectedBackendOption()
        check(backend.id != "gpu" || (native.getCompiledBackendMask() and 2) != 0) {
            "Esta APK no incluye el motor GPU. Elegí CPU en Ajustes."
        }
        check(native.setBackendPreference(backend.preference)) {
            "No se pudo seleccionar ${backend.label}. Liberá el modelo y volvé a cargarlo; también podés elegir CPU en Ajustes."
        }
    }

    private fun startBusy(
        status: String,
        downloading: Boolean = false,
        resetSynthesis: Boolean = false,
        synthesisEstimate: GenerationTimeEstimate? = null,
        preview: Boolean = false,
    ) {
        operationTickerJob?.cancel()
        cancelRequested.set(false)
        val start = SystemClock.elapsedRealtime()
        _uiState.update {
            it.copy(
                busy = true,
                canCancel = resetSynthesis || preview,
                previewInProgress = preview,
                cancelling = false,
                etaLowMillis = null,
                etaHighMillis = null,
                generationPhase = when {
                    resetSynthesis -> "Preparando generación"
                    preview -> status
                    else -> ""
                },
                downloading = downloading,
                error = null,
                status = status,
                operationElapsedMillis = 0L,
                synthesisFrames = if (resetSynthesis) 0 else it.synthesisFrames,
                sampleCount = if (resetSynthesis) 0 else it.sampleCount,
                synthesisMillis = if (resetSynthesis) 0 else it.synthesisMillis,
                tokenizeMillis = if (resetSynthesis) 0 else it.tokenizeMillis,
                encodeMillis = if (resetSynthesis) 0 else it.encodeMillis,
                generateMillis = if (resetSynthesis) 0 else it.generateMillis,
                decodeMillis = if (resetSynthesis) 0 else it.decodeMillis,
                decodeFrames = if (resetSynthesis) 0 else it.decodeFrames,
                decodeSamples = if (resetSynthesis) 0 else it.decodeSamples,
                decodeGraphComputeMillis = if (resetSynthesis) 0 else it.decodeGraphComputeMillis,
                savedFileName = if (resetSynthesis) null else it.savedFileName,
                estimatedSynthesisMillis = synthesisEstimate?.totalMillis ?: if (resetSynthesis) null else it.estimatedSynthesisMillis,
                estimateSampleCount = synthesisEstimate?.sampleSize ?: if (resetSynthesis) 0 else it.estimateSampleCount,
            )
        }
        operationTickerJob = viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(250L)
                val elapsed = SystemClock.elapsedRealtime() - start
                _uiState.update { current ->
                    if (current.busy) current.copy(operationElapsedMillis = elapsed) else current
                }
            }
        }
    }

    private fun stopBusyTicker() {
        operationTickerJob?.cancel()
        operationTickerJob = null
    }

    private fun refreshModelState(status: String? = null) {
        val variant = selectedVariant()
        val ready = isModelReady(variant)
        val reclaimable = modelStorage.reclaimableBytesByVariant()
        stopBusyTicker()
        _uiState.update {
            it.copy(
                modelReady = ready,
                downloadedModelIds = QwenModel.variants.filter { isModelReady(it) }.map { it.id }.toSet(),
                reclaimableModelBytes = reclaimable,
                busy = false,
                downloading = false,
                downloadTotalBytes = variant.totalBytes,
                status = status ?: if (ready) "Modelo listo" else "Modelo sin descargar",
            )
        }
    }

    private fun selectedVariant(): ModelVariant =
        QwenModel.variantById(_uiState.value.selectedModelId)

    // The native runtime picks the highest-precision tokenizer present in its directory.
    // Keep precision groups separate, sharing each group's tokenizer across the two talkers.
    private fun modelDirectory(variant: ModelVariant): File = File(modelDir, variant.storageGroup)

    private fun isModelReady(variant: ModelVariant): Boolean =
        variant.files.all { file ->
            val local = File(modelDirectory(variant), file.name)
            local.isFile && local.length() == file.sizeBytes
        }

    private fun isVerifiedModelFile(local: File, expected: ModelFile): Boolean {
        return modelVerifier.isVerified(local, expected)
    }

    private fun downloadFiles(variant: ModelVariant) {
        val directory = modelDirectory(variant).apply { mkdirs() }
        var completedBytes = 0L
        variant.files.forEachIndexed { index, file ->
            val target = File(directory, file.name)
            // Explicit repair always hashes again, even when a previous receipt exists.
            if (modelVerifier.verifyFresh(target, file)) {
                completedBytes += file.sizeBytes
                return@forEachIndexed
            }
            val reusable = QwenModel.variants.asSequence().map { File(modelDirectory(it), file.name) }
                .distinctBy { it.absolutePath }.firstOrNull {
                    it.absolutePath != target.absolutePath && isVerifiedModelFile(it, file)
                }
            if (reusable != null) {
                _uiState.update { it.copy(status = "Reutilizando ${file.name}") }
                val pending = File(directory, ".${file.name}.${UUID.randomUUID()}.reuse")
                try {
                    val linked = runCatching { java.nio.file.Files.createLink(pending.toPath(), reusable.toPath()) }.isSuccess
                    if (!linked) {
                        check(directory.usableSpace >= file.sizeBytes + 64L * 1024 * 1024) { "Falta espacio para preparar esta variante." }
                        reusable.copyTo(pending, overwrite = true)
                    }
                    check(modelVerifier.verifyFresh(pending, file)) { "No se pudo verificar el archivo reutilizado." }
                    try {
                        java.nio.file.Files.move(pending.toPath(), target.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                            java.nio.file.StandardCopyOption.ATOMIC_MOVE)
                    } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                        java.nio.file.Files.move(pending.toPath(), target.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
                    }
                } finally { pending.delete() }
                check(modelVerifier.verifyFresh(target, file)) { "No se pudo verificar el modelo reutilizado." }
                completedBytes += file.sizeBytes
                return@forEachIndexed
            }
            check(directory.usableSpace >= file.sizeBytes + 64L * 1024 * 1024) {
                "Falta espacio para ${file.name}. Liberá al menos ${formatBytes(file.sizeBytes)} y volvé a intentar."
            }
            val url = file.url
            val temp = File(directory, "${file.name}.download")
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 30_000
                readTimeout = 30_000
            }

            try {
              check(connection.responseCode == HttpURLConnection.HTTP_OK) {
                  "Error HTTP ${connection.responseCode} al descargar ${file.name}"
              }
              connection.inputStream.use { input ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var fileBytes = 0L
                    var lastUpdate = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        fileBytes += read
                        check(fileBytes <= file.sizeBytes) { "La descarga supera el tamaño esperado" }
                        val now = System.currentTimeMillis()
                        if (now - lastUpdate > 250L) {
                            lastUpdate = now
                            val total = completedBytes + fileBytes
                            _uiState.update {
                                it.copy(
                                    downloadBytes = total,
                                    downloadProgress = total.toFloat() / variant.totalBytes.toFloat(),
                                    status = "Descargando ${index + 1}/${variant.files.size}: ${file.name}",
                                )
                            }
                        }
                    }
                }
              }
              check(modelVerifier.verifyFresh(temp, file)) { "Descarga incompleta o SHA-256 incorrecto: ${file.name}" }
              check(!target.exists() || target.delete()) { "No se pudo reemplazar ${file.name}" }
              check(temp.renameTo(target)) { "No se pudo guardar ${file.name}" }
            } finally {
                connection.disconnect()
                temp.delete()
            }
            completedBytes += file.sizeBytes
        }
    }

    private fun makeUniqueVoiceName(name: String): String {
        val existing = voices.value.map { it.name }.toSet()
        if (name !in existing) return name
        var index = 2
        while ("$name $index" in existing) index += 1
        return "$name $index"
    }

    override fun onCleared() {
        cleared.set(true)
        cancelRequested.set(true)
        engine?.requestCancel()
        transcriber.cancel()
        turboReviewer.cancel()
        recorder.cancel()
        stopAudio()
        stopBusyTicker()
        // JNI synthesis is synchronous. Wait off the UI thread before freeing its context.
        CoroutineScope(Dispatchers.IO).launch {
            synchronized(nativeLock) {
                engine?.close()
                engine = null
                previewFile.delete()
            }
        }
        super.onCleared()
    }
}

class MainActivity : ComponentActivity() {
    override fun onStart() {
        super.onStart()
        GenerationRuntime.isUiVisible = true
    }

    override fun onStop() {
        GenerationRuntime.isUiVisible = false
        if (!isChangingConfigurations) GenerationRuntime.existing()?.onAppBackgrounded()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QwenTtsTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    QwenTtsApp()
                }
            }
        }
    }
}

private sealed class AppDestination(
    val route: String,
    val label: String,
    val icon: @Composable () -> Unit,
) {
    object Studio : AppDestination("studio", "Estudio", { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null) })
    object Voices : AppDestination("voices", "Voces", { Icon(Icons.Default.RecordVoiceOver, contentDescription = null) })
    object History : AppDestination("history", "Historial", { Icon(Icons.Default.History, contentDescription = null) })
    object Settings : AppDestination("settings", "Ajustes", { Icon(Icons.Default.Settings, contentDescription = null) })
}

private val appDestinations = listOf(
    AppDestination.Studio,
    AppDestination.Voices,
    AppDestination.History,
    AppDestination.Settings,
)

private const val AUDIO_EDITOR_ROUTE = "audio/{generationId}"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QwenTtsApp(viewModel: MainViewModel = GenerationRuntime.get(LocalContext.current)) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.Studio.route
    val editingAudio = currentRoute == AUDIO_EDITOR_ROUTE
    val openEditor: (Long) -> Unit = { id -> navController.navigate("audio/$id") { launchSingleTop = true } }
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val keyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    VoiceTranscriptEditor(viewModel)
    DeletionConfirmation(viewModel)
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) viewModel.stopAudio() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); viewModel.stopAudio() }
    }
    DisposableEffect(state.busy, state.backgroundGenerationEnabled, state.previewInProgress, context) {
        val activity = context as? ComponentActivity
        if (state.busy && (!state.backgroundGenerationEnabled || state.previewInProgress)) activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }


    LaunchedEffect(state.snackbarMessage) {
        val message = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearSnackbarMessage()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (!keyboardOpen && !editingAudio) {
                TopAppBar(
                    title = {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (currentRoute == AppDestination.Studio.route) {
                                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Text(if (currentRoute == AppDestination.Studio.route) "Mi Voz Local" else appDestinations[destinationIndex(currentRoute)].label,
                                modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
            }
        },
        bottomBar = {
            if (!keyboardOpen && !editingAudio) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                appDestinations.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                launchSingleTop = true
                                restoreState = true
                                popUpTo(AppDestination.Studio.route) { saveState = true }
                            }
                        },
                        icon = destination.icon,
                        label = { Text(destination.label) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.Studio.route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding).imePadding(),
            enterTransition = {
                val direction = if (destinationIndex(targetState.destination.route) >= destinationIndex(initialState.destination.route)) {
                    AnimatedContentTransitionScope.SlideDirection.Start
                } else {
                    AnimatedContentTransitionScope.SlideDirection.End
                }
                slideIntoContainer(direction, animationSpec = tween(260))
            },
            exitTransition = {
                val direction = if (destinationIndex(targetState.destination.route) >= destinationIndex(initialState.destination.route)) {
                    AnimatedContentTransitionScope.SlideDirection.Start
                } else {
                    AnimatedContentTransitionScope.SlideDirection.End
                }
                slideOutOfContainer(direction, animationSpec = tween(260))
            },
            popEnterTransition = {
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, animationSpec = tween(260))
            },
            popExitTransition = {
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, animationSpec = tween(260))
            },
        ) {
            composable(AppDestination.Studio.route) {
                StudioScreen(viewModel, openEditor)
            }
            composable(AppDestination.Voices.route) {
                VoicesScreen(viewModel)
            }
            composable(AppDestination.History.route) {
                HistoryScreen(viewModel, openEditor, onReuse = { navController.navigate(AppDestination.Studio.route) { launchSingleTop = true } })
            }
            composable(AppDestination.Settings.route) {
                SettingsScreen(viewModel)
            }
            composable(AUDIO_EDITOR_ROUTE, arguments = listOf(navArgument("generationId") { type = NavType.LongType })) { entry ->
                val id = requireNotNull(entry.arguments).getLong("generationId")
                AudioEditorScreen(viewModel, id, onClose = { navController.popBackStack() }, onOpenCopy = { copyId ->
                    navController.navigate("audio/$copyId") { popUpTo(AUDIO_EDITOR_ROUTE) { inclusive = true } }
                })
            }
        }
    }
}

private fun destinationIndex(route: String?): Int =
    appDestinations.indexOfFirst { it.route == route }.takeIf { it >= 0 } ?: 0

@Composable
private fun StudioChoice(label: String, value: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyLarge)
            }
            Icon(Icons.Default.ExpandMore, contentDescription = null)
        }
    }
}

@Composable
private fun SamplingPanel(
    state: QwenTtsUiState,
    onTemperature: (Float) -> Unit,
    onSeed: (String) -> Unit,
    onReuseSeed: () -> Unit,
) {
    if (state.selectedModelId != "cosy3") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Temperatura ${formatTemperature(state.temperature)}", modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall)
            if (state.temperature != GenerationSampling.DEFAULT_TEMPERATURE) {
                TextButton(onClick = { onTemperature(GenerationSampling.DEFAULT_TEMPERATURE) }, enabled = !state.busy) {
                    Text("Volver a ${formatTemperature(GenerationSampling.DEFAULT_TEMPERATURE)}")
                }
            }
        }
        Slider(value = state.temperature, onValueChange = onTemperature, valueRange = 0.1f..1.5f,
            enabled = !state.busy, modifier = Modifier.semantics { stateDescription = "Temperatura ${formatTemperature(state.temperature)}" })
        Text("A mayor temperatura, más variación entre tomas.", style = MaterialTheme.typography.bodySmall)
    }
    val invalidSeed = state.fixedSeedText.isNotEmpty() && state.fixedSeedText.toIntOrNull()?.let { it > 0 } != true
    OutlinedTextField(value = state.fixedSeedText, onValueChange = onSeed,
        label = { Text("Semilla fija") }, singleLine = true, enabled = !state.busy, isError = invalidSeed,
        supportingText = { Text(if (invalidSeed) "Ingresá un número entre 1 y 2147483647." else "Dejala vacía para variar la toma.") },
        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
        modifier = Modifier.fillMaxWidth())
    state.lastResolvedSeed?.let { seed ->
        TextButton(onClick = onReuseSeed, enabled = !state.busy) { Text("Usar la última semilla ($seed)") }
    }
}

private fun formatTemperature(value: Float) = String.format(Locale.getDefault(), "%.2f", value)

@Composable
private fun VoiceTranscriptEditor(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    val voices by viewModel.voices.collectAsState()
    val voice = voices.firstOrNull { it.voiceId == state.transcriptVoiceId } ?: return
    AlertDialog(
        onDismissRequest = viewModel::dismissTranscript,
        title = { Text("Transcripción de ${voice.name}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Usá las palabras de la grabación original. La transcripción automática es local y podés corregirla antes de activar ICL.")
                OutlinedButton(onClick = viewModel::transcribeReference, enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.asrModelReady) "Transcribir automáticamente (español)" else "Descargar transcriptor y transcribir (60 MB)")
                }
                if (!state.asrModelReady) Text("La descarga inicial necesita Internet. El audio permanece en el teléfono; después funciona sin conexión.", style = MaterialTheme.typography.bodySmall)
                if (state.transcriptionBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = viewModel::cancelTranscription, enabled = !state.transcriptionCancelling) {
                        Text(if (state.transcriptionCancelling) "Cancelando…" else "Cancelar transcripción")
                    }
                }
                if (state.transcriptionStatus.isNotBlank()) Text(state.transcriptionStatus, style = MaterialTheme.typography.bodySmall)
                state.transcriptionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                OutlinedTextField(value = state.transcriptDraft, onValueChange = viewModel::updateTranscriptDraft,
                    modifier = Modifier.fillMaxWidth(), minLines = 3, maxLines = 7, enabled = !state.busy,
                    label = { Text("Texto exacto de la referencia") },
                    isError = state.transcriptDraft.length > VoicePromptFiles.MAX_TRANSCRIPT_CHARS,
                    supportingText = { Text("${state.transcriptDraft.length}/${VoicePromptFiles.MAX_TRANSCRIPT_CHARS}. Vacío: solo timbre.") })
                TextButton(onClick = { if (state.playing) viewModel.stopAudio() else viewModel.playTranscriptReference() }, enabled = !state.busy) {
                    Text(if (state.playing) "Detener referencia" else "Escuchar referencia original")
                }
                Text("Si coincide con lo que escuchás, podés usarla directamente. Un resultado convincente del transcriptor no garantiza que cada palabra sea correcta.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = viewModel::saveTranscriptDraft,
            enabled = !state.busy && state.transcriptDraft.length <= VoicePromptFiles.MAX_TRANSCRIPT_CHARS) {
            Text(if (state.transcriptDraft.isBlank()) "Usar solo timbre" else "Usar transcripción")
        } },
        dismissButton = { TextButton(onClick = viewModel::dismissTranscript, enabled = !state.busy) { Text("Cerrar") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PendingNarration(job: NarrationJob, voices: List<VoiceProfileEntity>, viewModel: MainViewModel) {
    var confirm by remember(job.id) { mutableStateOf(false) }
    val done = remember(job) { job.completed }
    val name = voices.firstOrNull { it.voiceId == job.settings.getProperty("voice") }?.name
        ?: if (job.settings.getProperty("voice").isEmpty()) "Voz del modelo" else "Voz no disponible"
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Narración pendiente · $done/${job.count}", style = MaterialTheme.typography.titleMedium)
            Text(job.settings.getProperty("original"), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("$name · ${QwenModel.variantById(job.settings.getProperty("model")).displayName}",
                style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { viewModel.resumeJob(job) }) { Text(if (done == job.count) "Finalizar" else "Reanudar") }
                TextButton(onClick = { confirm = true }) { Text("Descartar") }
            }
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("¿Descartar el progreso?") },
        text = { Text("Se borrarán los fragmentos temporales de esta narración. Los audios del historial se conservarán.") },
        confirmButton = { TextButton(onClick = { confirm = false; viewModel.discardJob(job) }) { Text("Descartar") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancelar") } })
}

@Composable
private fun StudioScreen(viewModel: MainViewModel, onEditAudio: (Long) -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val studioContext = LocalContext.current
    val focusManager = LocalFocusManager.current
    var notificationPrompted by rememberSaveable { mutableStateOf(false) }
    val generationNotificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (GenerationRuntime.isUiVisible) viewModel.synthesize()
    }
    val voices by viewModel.voices.collectAsState()
    val transcripts by viewModel.voiceTranscripts.collectAsState()
    var showVoicePicker by rememberSaveable { mutableStateOf(false) }
    var showModelPicker by rememberSaveable { mutableStateOf(false) }
    var showReadingEditor by rememberSaveable { mutableStateOf(false) }
    var previewDraft by rememberSaveable { mutableStateOf<String?>(null) }
    var reportToExport by remember { mutableStateOf<String?>(null) }
    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportReportToUri(reportToExport, uri, false)
        reportToExport = null
    }
    val textLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) viewModel.exportReportToUri(reportToExport, uri, true)
        reportToExport = null
    }

    val selectedVoice = voices.firstOrNull { it.voiceId == state.selectedVoiceId }
    val selectedVoiceName = selectedVoice?.name ?: "Voz predeterminada"

    if (showVoicePicker) {
        VoicePickerSheet(
            voices = voices,
            selectedVoiceId = state.selectedVoiceId,
            onDismiss = { showVoicePicker = false },
            onVoiceSelected = { voiceId ->
                viewModel.selectVoice(voiceId)
                showVoicePicker = false
            },
        )
    }
    if (showModelPicker) {
        ModelPicker(
            state = state,
            onDismiss = { showModelPicker = false },
            onSelect = {
                viewModel.selectModel(it)
                showModelPicker = false
            },
            onToggleFavorite = viewModel::toggleFavoriteModel,
        )
    }

    val characters = remember(state.text) { TextChunks.count(state.text) }
    val validScript = state.text.isNotBlank() && characters <= TextChunks.MAX_CHARACTERS
    val spanishScript = state.selectedLanguageId == SPANISH_LANGUAGE_ID
    val selectedModel = QwenModel.variantById(state.selectedModelId)
    val hasTranscript = selectedVoice?.let { !transcripts[it.voiceId].isNullOrBlank() } == true
    val voiceMode = when {
        selectedModel.alternative && !hasTranscript -> "Requiere audio y transcripción"
        selectedVoice == null -> "Voz del modelo"
        (state.useIcl || selectedModel.alternative) && hasTranscript -> "Audio y transcripción"
        else -> "Solo timbre"
    }
    if (showReadingEditor) {
        ReadingTextDialog(
            original = state.text,
            spanishScript = spanishScript,
            onDismiss = { showReadingEditor = false },
            onApply = { draft -> viewModel.useReadingText(draft); showReadingEditor = false },
        )
    }
    previewDraft?.let { draft ->
        PhrasePreviewDialog(
            state = state,
            draft = draft,
            voiceName = selectedVoiceName,
            references = voices.filter { !transcripts[it.voiceId].isNullOrBlank() },
            onChange = { previewDraft = it },
            onDismiss = { viewModel.clearPreview(); previewDraft = null },
            onGenerate = { viewModel.synthesizePreview(it) },
            onCancel = viewModel::cancelSynthesis,
            onPlay = viewModel::playPreview,
            onStop = viewModel::stopAudio,
        )
    }
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            state.error?.let { error ->
                Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            if (!state.busy) state.pendingJobs.forEach { job ->
                PendingNarration(job, voices, viewModel)
            }
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
                Column {
                    StudioChoice(if (selectedVoice == null) "Voz" else "Voz · $voiceMode", selectedVoiceName, !state.busy) {
                        focusManager.clearFocus()
                        showVoicePicker = true
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    StudioChoice(if (state.modelReady) "Modelo" else "Modelo · pendiente de descarga",
                        selectedModel.displayName, !state.busy) {
                        focusManager.clearFocus()
                        showModelPicker = true
                    }
                }
            }
            ComposerPanel(
                state = state,
                characters = characters,
                onTextChange = viewModel::updateText,
                onPrepareText = {
                    focusManager.clearFocus()
                    showReadingEditor = true
                },
                onPreview = {
                    val selection = state.editor.selection
                    val selected = if (selection.collapsed) "" else state.text.substring(selection.min, selection.max)
                    focusManager.clearFocus()
                    viewModel.clearPreview()
                    previewDraft = selected.trim().ifBlank { ReadingText.firstPhrase(state.text, spanishScript) }
                },
                onRestoreOriginal = viewModel::restoreOriginalText,
                validScript = validScript,
            )
            if (!state.busy && (state.sampleCount > 0 || state.resultReportPath != null)) {
                ResultPanel(
                    state = state,
                    onEditAudio = { state.resultGenerationId?.let(onEditAudio) },
                    onJson = { reportToExport = state.resultReportPath; jsonLauncher.launch("mi-voz-registro.json") },
                    onText = { reportToExport = state.resultReportPath; textLauncher.launch("mi-voz-registro.txt") },
                    onCopy = { viewModel.copyText(state.resultText) },
                    onCopyReadingText = { state.resultReadingText?.let(viewModel::copyText) },
                )
            }
            if (selectedModel.llama) {
                Text("llama.cpp usa audio y transcripción. Elegí el idioma del texto y probá una frase corta.",
                    style = MaterialTheme.typography.bodySmall)
            }
            if (selectedModel.cosy) {
                StudioDisclosure("Voz y velocidad", state.cosy.summary) {
                    CosyControls(state.cosy, !state.busy, viewModel::updateCosy)
                }
                Text("CosyVoice detecta el idioma. Usá una voz con transcripción.",
                    style = MaterialTheme.typography.bodySmall)
            }
            StudioDisclosure("Opciones de generación", if (selectedModel.id == "cosy3") "Idioma automático" else languageOptions.firstOrNull { it.id == state.selectedLanguageId }?.label) {
                if (selectedModel.id != "cosy3") LanguageDropdown(state.selectedLanguageId, !state.busy, viewModel::updateLanguage)
                if (hasTranscript && !selectedModel.alternative) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Clonar con audio y transcripción", modifier = Modifier.weight(1f))
                        Switch(checked = state.useIcl, onCheckedChange = viewModel::updateUseIcl, enabled = !state.busy,
                            modifier = Modifier.semantics { contentDescription = "Clonar con audio y transcripción" })
                    }
                }
                selectedVoice?.let { voice ->
                    TextButton(onClick = { viewModel.editTranscript(voice) }, enabled = !state.busy) {
                        Text(if (hasTranscript) "Editar transcripción" else "Agregar transcripción")
                    }
                }
                HorizontalDivider()
                SamplingPanel(state, viewModel::updateTemperature, viewModel::updateFixedSeed, viewModel::reuseLastSeed)
            }
        }

        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                state.downloading -> {
                    Text("Descargando modelo", style = MaterialTheme.typography.labelLarge)
                    LinearProgressIndicator(progress = { state.downloadProgress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                }
                state.canCancel && !state.previewInProgress -> GenerationStats(state)
            }
            Button(
                onClick = {
                    focusManager.clearFocus()
                    if (state.canCancel) viewModel.cancelSynthesis()
                    else if (!state.modelReady) viewModel.downloadModel()
                    else if (state.backgroundGenerationEnabled && Build.VERSION.SDK_INT >= 33 && !notificationPrompted &&
                        ContextCompat.checkSelfPermission(studioContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        notificationPrompted = true
                        generationNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else viewModel.synthesize()
                },
                enabled = if (state.canCancel) !state.cancelling else !state.busy &&
                    (!state.modelReady || validScript),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) {
                val icon = when {
                    state.canCancel -> Icons.Default.Stop
                    !state.modelReady -> Icons.Default.Download
                    else -> Icons.Default.GraphicEq
                }
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(when {
                    state.cancelling -> "Cancelando…"
                    state.canCancel -> "Cancelar generación"
                    state.downloading -> "Descargando…"
                    state.busy -> "Trabajando…"
                    !state.modelReady -> "Descargar modelo"
                    else -> "Generar audio"
                })
            }
            }
        }
    }
}

@Composable
private fun ReadingTextDialog(
    original: String,
    spanishScript: Boolean,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit,
) {
    val suggested = remember(original, spanishScript) {
        if (spanishScript) ReadingText.prepareSpanish(original) else original
    }
    var draft by rememberSaveable(original, spanishScript) { mutableStateOf(suggested) }
    val hasSuggestion = suggested != original
    val tooLong = remember(draft) { TextChunks.count(draft) > TextChunks.MAX_CHARACTERS }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Preparar para leer") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    when {
                        !spanishScript -> "Las sugerencias automáticas están disponibles para guiones en español."
                        hasSuggestion -> "Hay ajustes sugeridos para este texto. Revisalos antes de aplicar."
                        else -> "Sin sugerencias automáticas para este texto."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = draft, onValueChange = { draft = it }, modifier = Modifier.fillMaxWidth(), minLines = 4, maxLines = 8,
                    label = { Text("Texto de lectura") }, isError = tooLong,
                    supportingText = if (tooLong) ({ Text("Máximo de 20.000 caracteres") }) else null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                if (!hasSuggestion) {
                    Text("Si la voz se apura, probá separar las ideas con un punto y escuchá el tramo con «Probar una frase».",
                        style = MaterialTheme.typography.bodySmall)
                }
                if (draft != original) {
                    StudioDisclosure("Ver texto anterior") {
                        Text(original, style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.heightIn(max = 120.dp).verticalScroll(rememberScrollState()))
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
        confirmButton = {
            TextButton(onClick = { onApply(draft) }, enabled = draft.isNotBlank() && draft != original && !tooLong) {
                Text("Usar este texto")
            }
        },
    )
}

@Composable
private fun PhrasePreviewDialog(
    state: QwenTtsUiState,
    draft: String,
    voiceName: String,
    references: List<VoiceProfileEntity>,
    onChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onGenerate: (AudioPreview.Phrase) -> Unit,
    onCancel: () -> Unit,
    onPlay: () -> Unit,
    onStop: () -> Unit,
) {
    val count = remember(draft) { TextChunks.count(draft.trim()) }
    val tooLong = count > ReadingText.PREVIEW_CHARACTERS
    var expression by rememberSaveable { mutableStateOf(VoiceExpression.NATURAL) }
    var referenceId by rememberSaveable { mutableStateOf<String?>(null) }
    val request = AudioPreview.Phrase(draft.trim(), expression, referenceId)
    val previewAvailable = state.preview == request
    val referenceAvailable = referenceId == null || references.any { it.voiceId == referenceId }
    AlertDialog(
        onDismissRequest = { if (!state.previewInProgress) onDismiss() },
        title = { Text("Probar una frase") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(voiceName, style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = draft, onValueChange = onChange, enabled = !state.busy, modifier = Modifier.fillMaxWidth(),
                    minLines = 2, maxLines = 5, isError = tooLong, label = { Text("Frase de prueba") },
                    supportingText = { Text(if (tooLong) "Elegí un tramo de hasta ${ReadingText.PREVIEW_CHARACTERS} caracteres"
                        else "$count / ${ReadingText.PREVIEW_CHARACTERS} caracteres") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                ExpressionPicker(expression, !state.busy) { onStop(); expression = it }
                ExpressiveReferencePicker(references, referenceId, !state.busy) { onStop(); referenceId = it }
                if (state.previewInProgress) GenerationStats(state)
                state.previewMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                if (!state.previewInProgress && (previewAvailable || state.previewPlaying)) {
                    OutlinedButton(onClick = if (state.previewPlaying) onStop else onPlay, modifier = Modifier.fillMaxWidth()) {
                        Text(if (state.previewPlaying) "Detener prueba" else "Escuchar prueba")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.previewInProgress) { Text("Cerrar") }
        },
        confirmButton = {
            if (state.previewInProgress) {
                TextButton(onClick = onCancel, enabled = !state.cancelling) { Text("Cancelar prueba") }
            } else {
                val focusManager = LocalFocusManager.current
                TextButton(onClick = { focusManager.clearFocus(); onGenerate(request) },
                    enabled = !state.busy && state.modelReady && count > 0 && !tooLong && referenceAvailable) { Text("Generar prueba") }
            }
        },
    )
}

@Composable
private fun StudioDisclosure(title: String, summary: String? = null, content: @Composable () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth()) {
            Surface(
                onClick = { expanded = !expanded },
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().semantics { stateDescription = if (expanded) "Expandido" else "Plegado" },
            ) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        summary?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                }
            }
            if (expanded) {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun VoicesScreen(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    val voices by viewModel.voices.collectAsState()
    val recorderState by viewModel.recorderState.collectAsState()
    val transcripts by viewModel.voiceTranscripts.collectAsState()
    val context = LocalContext.current
    var voiceName by rememberSaveable { mutableStateOf("") }
    var referenceText by rememberSaveable { mutableStateOf("") }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        if (granted) viewModel.startVoiceRecording()
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importVoice(uri, voiceName, referenceText)
    }

    LaunchedEffect(recorderState.elapsedMillis) {
        if (recorderState.isRecording && recorderState.elapsedMillis >= 30_000L) {
            viewModel.stopVoiceRecordingAndCreate(voiceName, referenceText)
        }
    }

    LaunchedEffect(state.selectedVoiceId, state.status) {
        if (state.status == "Voz creada") {
            voiceName = ""
            referenceText = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Mic, contentDescription = null)
                    Text("Nueva voz", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                OutlinedTextField(
                    value = voiceName,
                    onValueChange = { voiceName = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Nombre") },
                )
                OutlinedTextField(
                    value = referenceText,
                    onValueChange = { referenceText = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.busy,
                    minLines = 3,
                    maxLines = 6,
                    label = { Text("Lo que dice el audio de referencia (opcional)") },
                    isError = referenceText.length > VoicePromptFiles.MAX_TRANSCRIPT_CHARS,
                    supportingText = { Text("Ejemplo: si el audio dice «Hola, soy Ana», escribí esas palabras, no el texto nuevo. Con esto se usa audio + texto para clonar. ${referenceText.length}/${VoicePromptFiles.MAX_TRANSCRIPT_CHARS}") },
                )
                Text("Elegí una muestra de 3 a 30 segundos (ideal: 10 a 15), con una sola voz, sin música ni eco. WAV, MP3 o M4A según los códecs del teléfono.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("audio/*", "application/octet-stream")) },
                    enabled = state.modelReady && !state.busy && !recorderState.isRecording && referenceText.length <= VoicePromptFiles.MAX_TRANSCRIPT_CHARS,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Importar archivo de audio")
                }
                if (!state.modelReady) {
                    Text("Descargá el modelo en Estudio para clonar y generar sin conexión.", style = MaterialTheme.typography.bodySmall)
                }
                if (state.busy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text("${state.status} · ${formatDuration(state.operationElapsedMillis)}", style = MaterialTheme.typography.bodySmall)
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (recorderState.isRecording) {
                    LinearProgressIndicator(
                        progress = { recorderState.level.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Grabando ${formatDuration(recorderState.elapsedMillis)}", style = MaterialTheme.typography.bodySmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (recorderState.isRecording) {
                                viewModel.stopVoiceRecordingAndCreate(voiceName, referenceText)
                                voiceName = ""
                            } else if (hasPermission) {
                                viewModel.startVoiceRecording()
                            } else {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        enabled = state.modelReady && (!state.busy || recorderState.isRecording) && (recorderState.isRecording || referenceText.length <= VoicePromptFiles.MAX_TRANSCRIPT_CHARS),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(if (recorderState.isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (recorderState.isRecording) "Detener y crear" else "Grabar")
                    }
                    OutlinedButton(
                        onClick = viewModel::cancelVoiceRecording,
                        enabled = recorderState.isRecording,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Cancelar")
                    }
                }
                if (state.supportsCloning == false) {
                    Text(
                        "El modelo actual no permite clonar voces.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Voces guardadas", style = MaterialTheme.typography.titleMedium)
                if (voices.isEmpty()) {
                    Text("Todavía no hay voces guardadas.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    voices.forEach { voice ->
                        VoiceRow(
                            voice = voice,
                            selected = state.selectedVoiceId == voice.voiceId,
                            onSelect = { viewModel.selectVoice(voice.voiceId) },
                            conditioningLabel = if (transcripts[voice.voiceId].isNullOrBlank()) "Solo timbre: sin transcripción" else "ICL: audio y texto",
                            enabled = !state.busy && !recorderState.isRecording,
                            onEditTranscript = { viewModel.editTranscript(voice) },
                            onDelete = { viewModel.deleteVoice(voice) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(viewModel: MainViewModel, onEditAudio: (Long) -> Unit, onReuse: () -> Unit) {
    val state by viewModel.uiState.collectAsState()
    val generations by viewModel.generations.collectAsState()
    var comparison by remember { mutableStateOf<GenerationEntity?>(null) }
    comparison?.let { first ->
        CompareTakes(first, generations, viewModel, onClose = { comparison = null })
    }
    var pendingExport by remember { mutableStateOf<GenerationEntity?>(null) }
    var pendingReport by remember { mutableStateOf<String?>(null) }
    val reportJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportReportToUri(pendingReport, uri, false)
        pendingReport = null
    }
    val reportTextLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) viewModel.exportReportToUri(pendingReport, uri, true)
        pendingReport = null
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/wav"),
    ) { uri ->
        val generation = pendingExport
        pendingExport = null
        if (uri != null && generation != null) {
            viewModel.exportGenerationToUri(generation, uri)
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (generations.isEmpty()) {
            item {
                Text("Todavía no hay audios generados.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(generations, key = { it.generationId }) { generation ->
            var menuExpanded by remember(generation.generationId) { mutableStateOf(false) }
            ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(generation.editLabel ?: generation.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(generation.modelName ?: "Modelo no registrado (audio anterior)", style = MaterialTheme.typography.labelMedium)
                        Text("${generation.backend ?: "Motor no registrado"} · ${generation.cpuThreads?.let { "$it hilos" } ?: "Hilos no registrados"} · ${modeLabel(generation.cloningMode)}", style = MaterialTheme.typography.bodySmall)
                        val note = viewModel.reviewNote(generation.generationId)
                        if (note.isNotBlank()) Text("Revisar · $note", style = MaterialTheme.typography.bodySmall)
                        if (generation.status in listOf("partial", "truncated")) Text("Audio parcial · ${generation.completedChunks}/${generation.chunkCount} fragmentos", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)

                        Text(
                            "${generation.voiceName} · ${formatSeconds(generation.sampleCount.toDouble() / generation.sampleRate.coerceAtLeast(1))} · ${formatDate(generation.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = { onEditAudio(generation.generationId) },
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Abrir")
                    }
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más")
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(text = { Text("Comparar a ciegas") },
                                enabled = !state.busy && generations.size >= 2,
                                onClick = {
                                    menuExpanded = false
                                    viewModel.stopAudio()
                                    comparison = generation
                                })
                            DropdownMenuItem(text = { Text(if (generation.editLabel == null) "Copiar texto original" else "Copiar texto de origen") },
                                onClick = { menuExpanded = false; viewModel.copyText(generation.text) })
                            generation.readingText?.let { readingText ->
                                DropdownMenuItem(text = { Text("Copiar texto de lectura") },
                                    onClick = { menuExpanded = false; viewModel.copyText(readingText) })
                            }
                            DropdownMenuItem(text = { Text("Usar texto en Estudio") }, enabled = !state.busy,
                                onClick = { menuExpanded = false; if (viewModel.reuseText(generation.text, generation.readingText)) onReuse() })
                            DropdownMenuItem(text = { Text("Guardar registro JSON") }, enabled = generation.reportPath != null,
                                onClick = { menuExpanded = false; pendingReport = generation.reportPath; reportJsonLauncher.launch("mi-voz-${generation.generationId}-registro.json") })
                            DropdownMenuItem(text = { Text("Guardar registro TXT") }, enabled = generation.reportPath != null,
                                onClick = { menuExpanded = false; pendingReport = generation.reportPath; reportTextLauncher.launch("mi-voz-${generation.generationId}-registro.txt") })

                            DropdownMenuItem(
                                text = { Text("Exportar") },
                                leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    pendingExport = generation
                                    exportLauncher.launch(viewModel.suggestedExportFileName(generation))
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Eliminar") },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.deleteGeneration(generation)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeletionConfirmation(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    val pending = state.pendingDeletion ?: return
    val title: String
    val message: String
    val action: String
    when (pending) {
        is PendingDeletion.Model -> {
            val variant = QwenModel.variantById(pending.modelId)
            val bytes = state.reclaimableModelBytes[pending.modelId] ?: 0L
            title = "¿Desinstalar modelo?"
            message = "${variant.displayName}\nEspacio a liberar: ${formatBytes(bytes)} aprox.\n\nSe conservan tus voces, tu historial y los archivos que usan otros modelos."
            action = "Desinstalar"
        }
        is PendingDeletion.Voice -> {
            title = "¿Eliminar voz?"
            message = "Se eliminarán la voz «${pending.voice.name}», su grabación de referencia y sus datos de clonación. Los audios del historial se conservan. Esta acción no se puede deshacer."
            action = "Eliminar"
        }
        is PendingDeletion.Generation -> {
            title = "¿Eliminar audio del historial?"
            message = "Se eliminarán el audio #${pending.generation.generationId} y sus registros guardados en la app. Las copias que hayas exportado se conservan. Esta acción no se puede deshacer."
            action = "Eliminar"
        }
    }
    AlertDialog(
        onDismissRequest = viewModel::dismissDeletion,
        title = { Text(title) },
        text = { Text(message, modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            TextButton(onClick = viewModel::confirmDeletion, enabled = !state.busy) {
                Text(action, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = viewModel::dismissDeletion, enabled = !state.busy) { Text("Cancelar") }
        },
    )
}

@Composable
private fun InstalledModelsPanel(state: QwenTtsUiState, onUninstall: (String) -> Unit) {
    if (state.reclaimableModelBytes.isEmpty()) {
        Text("Podés elegir y descargar un modelo desde Estudio.", style = MaterialTheme.typography.bodyMedium)
    }
    QwenModel.variants.forEach { model ->
        val bytes = state.reclaimableModelBytes[model.id] ?: return@forEach
        val status = when {
            model.id !in state.downloadedModelIds -> "Descarga incompleta · "
            model.id == state.selectedModelId -> "En uso · "
            else -> ""
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(model.displayName, style = MaterialTheme.typography.bodyMedium)
                Text("${status}Libera ${formatBytes(bytes)} aprox.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { onUninstall(model.id) }, enabled = !state.busy) {
                Icon(Icons.Default.Delete, contentDescription = "Desinstalar ${model.displayName}")
            }
        }
    }
}

@Composable
private fun SettingsScreen(viewModel: MainViewModel) {
    val decoderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let(viewModel::importDecoder)
    }
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var notificationsAllowed by remember { mutableStateOf(Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notificationsAllowed = it }
    val latestJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) viewModel.exportReportToUri(viewModel.latestReportPath(), uri, false)
    }
    val latestText = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) viewModel.exportReportToUri(viewModel.latestReportPath(), uri, true)
    }
    val hasReport = remember(state.busy, state.resultReportPath) { viewModel.latestReportPath() != null }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Narración larga", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Switch(checked = state.narration, onCheckedChange = viewModel::updateNarration, enabled = !state.busy)
                }
                Text("En textos de varios fragmentos, Qwen reutiliza la parte común de la voz con transcripción. CosyVoice reutiliza el modelo mientras se mantenga la misma cantidad de hilos.",
                    style = MaterialTheme.typography.bodySmall)
                if (state.narration) {
                    Text("Cada fragmento terminado se guarda en el teléfono. Si se interrumpe el trabajo, podés reanudarlo en Estudio.", style = MaterialTheme.typography.bodySmall)
                    Text("Entre fragmentos, la app reduce la carga si el teléfono se calienta. Si la batería llega a 38 °C o Android indica calor moderado, espera hasta cinco minutos para continuar.", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    Text("Revisión de lectura · Español", style = MaterialTheme.typography.titleMedium)
                    Text("Solo en narraciones de varios fragmentos con español seleccionado. La revisión puede confundir pronunciaciones y nombres.", style = MaterialTheme.typography.bodySmall)
                    ReviewMode.entries.forEach { mode ->
                        FilterChip(selected = state.reviewMode == mode, enabled = !state.busy,
                            onClick = { viewModel.updateReview(mode, state.reviewTurbo) }, label = { Text(mode.label) })
                    }
                    if (state.reviewMode != ReviewMode.OFF) {
                        if (state.reviewMode == ReviewMode.RETRY) Text("Ante dos o más omisiones, palabras extra o repeticiones, realiza hasta dos reintentos con semillas distintas. Conserva la toma más cercana al texto. Las dudas quedan marcadas.", style = MaterialTheme.typography.bodySmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Usar Whisper Large v3 Turbo", Modifier.weight(1f))
                            Switch(checked = state.reviewTurbo, enabled = !state.busy,
                                onCheckedChange = { viewModel.updateReview(state.reviewMode, it) })
                        }
                        Text(if (state.reviewTurbo) "Turbo · 574 MB. Revisión más lenta. Se descarga una vez."
                            else "Base · 60 MB. Revisión rápida. Se descarga una vez.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider()
                    Text(if (state.onnxAvailable) "ONNX local disponible para Qwen 1.7B Q4 + BF16. Se verifica antes de usarlo."
                        else "Sin ONNX local. Se usará el decodificador habitual.", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { decoderPicker.launch(arrayOf("*/*")) }, enabled = !state.busy) {
                        Text("Importar ONNX v1 · 457 MB")
                    }
                }
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Generar en segundo plano", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Switch(checked = state.backgroundGenerationEnabled, onCheckedChange = viewModel::updateBackgroundGeneration,
                        enabled = !state.busy, modifier = Modifier.semantics { contentDescription = "Generar en segundo plano" })
                }
                Text(
                    if (state.backgroundGenerationEnabled) "Permite continuar con la pantalla apagada. En el S23 el bloqueo puede ralentizar la generación."
                    else "Al salir se cancela la generación y se conservan los fragmentos completos.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.backgroundGenerationEnabled && Build.VERSION.SDK_INT >= 33 && !notificationsAllowed) {
                    TextButton(onClick = { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Permitir notificación de progreso") }
                }
            }
        }
        val downloaded = state.downloadedModelIds.size
        val partial = (state.reclaimableModelBytes.size - downloaded).coerceAtLeast(0)
        val modelSummary = when {
            downloaded == 0 && partial == 0 -> "Sin descargas"
            partial == 0 -> if (downloaded == 1) "1 modelo descargado" else "$downloaded modelos descargados"
            else -> "$downloaded listos · $partial incompletos"
        }
        StudioDisclosure("Almacenamiento de modelos", modelSummary) {
            InstalledModelsPanel(state, viewModel::uninstallModel)
            if (state.downloading) {
                LinearProgressIndicator(progress = { state.downloadProgress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                Text("${formatBytes(state.downloadBytes)} / ${formatBytes(state.downloadTotalBytes)}", style = MaterialTheme.typography.bodySmall)
            } else if (state.modelReady) {
                TextButton(onClick = viewModel::downloadModel, enabled = !state.busy) {
                    Text("Verificar y reparar el modelo en uso")
                }
            }
        }
        StudioDisclosure("Rendimiento", "CPU · ${state.selectedCpuThreads} hilos") {
            CpuThreadOptions(state, viewModel::updateCpuThreads)
            if (state.modelReady && !QwenModel.variantById(state.selectedModelId).alternative) {
                TextButton(
                    onClick = { if (state.loaded) viewModel.releaseMemory() else viewModel.loadModel() },
                    enabled = !state.busy,
                ) {
                    Text(if (state.loaded) "Liberar RAM del modelo" else "Preparar modelo en memoria")
                }
            }
            if (state.busy && !state.downloading) Text(state.status, style = MaterialTheme.typography.bodySmall)
        }
        StudioDisclosure("Diagnóstico", if (hasReport) "Último registro disponible" else "Todavía no hay un registro") {
            TextButton(onClick = { latestJson.launch("mi-voz-ultimo-registro.json") }, enabled = !state.busy && hasReport) { Text("Exportar último JSON") }
            TextButton(onClick = { latestText.launch("mi-voz-ultimo-registro.txt") }, enabled = !state.busy && hasReport) { Text("Exportar último TXT") }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun ComposerPanel(
    state: QwenTtsUiState,
    characters: Int,
    onTextChange: (TextFieldValue) -> Unit,
    onPrepareText: () -> Unit,
    onPreview: () -> Unit,
    onRestoreOriginal: () -> Unit,
    validScript: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large) {
            TextField(
                value = state.editor,
                onValueChange = onTextChange,
                modifier = Modifier.fillMaxWidth(),
                minLines = 4,
                maxLines = 8,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                label = { Text("Texto") },
                placeholder = { Text("Escribí o pegá lo que querés escuchar") },
                enabled = !state.busy,
                isError = characters > TextChunks.MAX_CHARACTERS,
                supportingText = {
                    Text(
                        if (characters > TextChunks.MAX_CHARACTERS) "Máximo de 20.000 caracteres" else "$characters / 20.000 caracteres",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent, errorContainerColor = Color.Transparent,
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    unfocusedIndicatorColor = Color.Transparent, disabledIndicatorColor = Color.Transparent,
                ),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPrepareText, enabled = validScript && !state.busy, modifier = Modifier.weight(1f)) {
                Text("Preparar para leer", textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
            OutlinedButton(onClick = onPreview, enabled = validScript && state.modelReady && !state.busy, modifier = Modifier.weight(1f)) {
                Text("Probar una frase", textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        if (state.originalText != null) {
            TextButton(onClick = onRestoreOriginal, enabled = !state.busy) { Text("Volver al texto original") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VoicePickerSheet(
    voices: List<VoiceProfileEntity>,
    selectedVoiceId: String?,
    onDismiss: () -> Unit,
    onVoiceSelected: (String?) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Elegir voz", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            VoicePickerItem(
                title = "Voz predeterminada",
                subtitle = "Usar la voz del modelo",
                selected = selectedVoiceId == null,
                onClick = { onVoiceSelected(null) },
            )
            voices.forEach { voice ->
                VoicePickerItem(
                    title = voice.name,
                    subtitle = "Referencia de ${formatDuration(voice.durationMillis)}",
                    selected = selectedVoiceId == voice.voiceId,
                    onClick = { onVoiceSelected(voice.voiceId) },
                )
            }
        }
    }
}

@Composable
private fun VoicePickerItem(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (selected) {
            Icon(Icons.Default.RecordVoiceOver, contentDescription = "Seleccionada", modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun VoiceRow(
    voice: VoiceProfileEntity,
    selected: Boolean,
    onSelect: () -> Unit,
    conditioningLabel: String,
    enabled: Boolean,
    onEditTranscript: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FilterChip(selected = selected, onClick = onSelect, enabled = enabled, label = { Text(if (selected) "Activa" else "Usar") })
        Column(Modifier.weight(1f)) {
            Text(voice.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "$conditioningLabel · ${formatDuration(voice.durationMillis)} · ${formatDate(voice.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onEditTranscript, enabled = enabled) {
            Icon(Icons.Default.Edit, contentDescription = "Editar transcripción de ${voice.name}")
        }
        IconButton(onClick = onDelete, enabled = enabled) {
            Icon(Icons.Default.Delete, contentDescription = "Eliminar")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageDropdown(
    selectedLanguageId: Int,
    enabled: Boolean,
    onLanguageChange: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = languageOptions.firstOrNull { it.id == selectedLanguageId } ?: languageOptions.first()

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { if (enabled) expanded = it }) {
        OutlinedTextField(
            value = selected.label,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            label = { Text("Idioma") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            languageOptions.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        expanded = false
                        onLanguageChange(option.id)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CpuThreadOptions(state: QwenTtsUiState, onSelect: (Int) -> Unit) {
    Text("Hilos de CPU", style = MaterialTheme.typography.bodyMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        supportedCpuThreadCounts().forEach { threads ->
            FilterChip(
                selected = state.selectedCpuThreads == threads,
                onClick = { onSelect(threads) },
                enabled = !state.busy,
                label = { Text(threads.toString()) },
                modifier = Modifier.semantics { contentDescription = "$threads hilos de CPU" },
            )
        }
    }
}

@Composable
private fun ResultPanel(state: QwenTtsUiState, onEditAudio: () -> Unit, onJson: () -> Unit,
    onText: () -> Unit, onCopy: () -> Unit, onCopyReadingText: () -> Unit) {
    val partial = state.resultStatus in listOf("partial", "truncated")
    val hasAudio = state.sampleCount > 0 && state.sampleRate > 0
    val duration = if (hasAudio) state.sampleCount.toDouble() / state.sampleRate else null
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (partial) "Audio parcial" else if (hasAudio) "Audio listo" else "Registro de generación",
                style = MaterialTheme.typography.titleLarge,
                color = if (partial) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            if (state.reviewSummary.isNotBlank()) {
                Text("Para revisar de oído", style = MaterialTheme.typography.titleMedium)
                Text(state.reviewSummary, style = MaterialTheme.typography.bodySmall)
            }
            if (partial) Text("${state.resultChunks} de ${state.plannedChunks} fragmentos completos", style = MaterialTheme.typography.bodySmall)
            duration?.let { seconds ->
                Text("${formatSeconds(seconds)} de audio · ${formatDuration(state.resultTotalMillis)} de generación",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = onEditAudio, enabled = state.resultGenerationId != null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Reproducir y editar")
                }
            }
            StudioDisclosure("Detalles y registros") {
                state.resultModelName?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Text(listOfNotNull(state.resultBackend, state.resultThreads?.let { "$it hilos" }, modeLabel(state.resultMode)).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall)
                duration?.let { Text("RTF nativo %.1f".format(Locale.US, state.synthesisMillis / 1000.0 / it), style = MaterialTheme.typography.bodySmall) }
                TextButton(onClick = onCopy, enabled = state.resultText.isNotEmpty()) { Text("Copiar texto original") }
                if (state.resultReadingText != null) {
                    TextButton(onClick = onCopyReadingText) { Text("Copiar texto de lectura") }
                }
                if (state.resultReportPath != null) {
                    TextButton(onClick = onJson) { Text("Exportar registro JSON") }
                    TextButton(onClick = onText) { Text("Exportar registro TXT") }
                }
            }
        }
    }
}

@Composable
internal fun GenerationStats(state: QwenTtsUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        Text(if (state.cancelling) "Esperando que se detenga el motor…" else state.coolingMessage ?: state.generationPhase.ifBlank { state.status },
            style = MaterialTheme.typography.labelLarge)
        if (!state.cancelling) {
            if (state.coolingMessage != null) {
                Text("Se reanuda al enfriarse. Si pasan cinco minutos, podés retomarla en Estudio.",
                    style = MaterialTheme.typography.bodySmall)
            } else state.reducedThreads?.let {
                Text("Carga reducida por temperatura · $it hilos de síntesis", style = MaterialTheme.typography.bodySmall)
            }
        }
        val elapsed = "Transcurrido ${formatDuration(state.operationElapsedMillis)}"
        var estimate: String? = null
        if (!state.cancelling) {
            val age = (state.operationElapsedMillis - state.etaObservedAtMillis).coerceAtLeast(0)
            val low = state.etaLowMillis?.minus(age)?.coerceAtLeast(0)
            val high = state.etaHighMillis?.minus(age)?.coerceAtLeast(0)
            if (low != null && high != null && high > 0L) {
                val label = if (state.etaIncludesDecode) "restan en el fragmento" else "para terminar de generar"
                estimate = "~${formatDuration(low)}–${formatDuration(high)} $label"
            }
        }
        Text(listOfNotNull(elapsed, estimate).joinToString(" · "), style = MaterialTheme.typography.bodySmall)
    }
}

internal fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble() / 1024.0
    var unitIndex = 0
    while (value >= 1024.0 && unitIndex < units.lastIndex) {
        value /= 1024.0
        unitIndex += 1
    }
    return "%.1f %s".format(value, units[unitIndex])
}

private fun formatDuration(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (minutes > 0L) "%d:%02d".format(Locale.US, minutes, seconds) else "%ds".format(Locale.US, seconds)
}

internal fun formatSeconds(seconds: Double): String =
    "%.1fs".format(Locale.US, seconds.coerceAtLeast(0.0))

internal fun formatDate(epochMillis: Long): String {
    val date = java.text.SimpleDateFormat("dd.MM. HH:mm", Locale.getDefault())
    return date.format(java.util.Date(epochMillis))
}

private fun backendOptionById(id: String): BackendOption =
    backendOptions.firstOrNull { it.id == id } ?: defaultBackendOption

private fun OutputStream.writeAscii(value: String) {
    write(value.toByteArray(Charsets.US_ASCII))
}

private fun OutputStream.writeIntLe(value: Int) {
    write(value and 0xff)
    write((value shr 8) and 0xff)
    write((value shr 16) and 0xff)
    write((value shr 24) and 0xff)
}

private fun OutputStream.writeShortLe(value: Int) {
    write(value and 0xff)
    write((value shr 8) and 0xff)
}

private fun modeLabel(mode: String?): String = when (mode) {
    "icl" -> "Audio + texto de referencia (ICL)"
    "timbre" -> "Solo timbre"
    "default" -> "Voz del modelo"
    else -> "Modo no registrado"
}
