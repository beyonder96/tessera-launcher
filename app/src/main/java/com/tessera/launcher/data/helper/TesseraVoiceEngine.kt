package com.tessera.launcher.data.helper

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.ContextCompat
import java.util.Locale

/**
 * Motor de voz nativo para a Assistente Tessera (Exclusivo Master):
 * - Reconhecimento de fala PT-BR em tempo real (partialResults + rmsDb)
 * - Escuta passiva de wake-word ("Tessera") apenas enquanto a Home estiver visível
 * - Síntese de voz PT-BR (TextToSpeech) respeitando o modo silencioso/chamadas
 */
class TesseraVoiceEngine(context: Context) {

    companion object {
        private const val TAG = "TesseraVoiceEngine"
        private const val UTTERANCE_ID = "tessera_voice_reply"
    }

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListeningActiveCommand = false
    private var isWakeWordLoopEnabled = false
    private var wakeWordRestartRunnable: Runnable? = null
    private var consecutiveWakeFailures = 0

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var pendingTtsText: String? = null
    private var onSpeakingStateChanged: ((Boolean) -> Unit)? = null

    fun hasRecordAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(appContext) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext))
    }

    fun isPhoneCallActive(): Boolean {
        val mode = runCatching { audioManager?.mode }.getOrNull() ?: return false
        return mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION ||
            mode == AudioManager.MODE_RINGTONE
    }

    fun isDeviceMutedOrVibrate(): Boolean {
        val ringer = runCatching { audioManager?.ringerMode }.getOrNull()
        return ringer == AudioManager.RINGER_MODE_SILENT || ringer == AudioManager.RINGER_MODE_VIBRATE
    }

    fun startCommandListening(
        onReady: () -> Unit,
        onRmsChanged: (Float) -> Unit,
        onPartialTranscript: (String) -> Unit,
        onFinalTranscript: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        mainHandler.post {
            stopWakeWordLoopInternal()
            destroyRecognizerInternal()

            if (!hasRecordAudioPermission()) {
                onError("Permissão de microfone necessária.")
                return@post
            }
            if (isPhoneCallActive()) {
                onError("Microfone em uso durante ligação ativa.")
                return@post
            }
            if (!isSpeechRecognitionAvailable()) {
                onError("Reconhecimento de voz indisponível neste aparelho. Use o teclado abaixo.")
                return@post
            }

            stopSpeakingInternal()
            isListeningActiveCommand = true

            val recognizer = createRecognizer(preferOffline = false)
            if (recognizer == null) {
                isListeningActiveCommand = false
                onError("Não foi possível iniciar o reconhecimento de voz.")
                return@post
            }
            speechRecognizer = recognizer

            var lastPartial = ""
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (isListeningActiveCommand) onReady()
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    if (!isListeningActiveCommand) return
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    onRmsChanged(normalized)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    if (isListeningActiveCommand) onRmsChanged(0f)
                }

                override fun onError(error: Int) {
                    if (!isListeningActiveCommand) return
                    isListeningActiveCommand = false
                    destroyRecognizerInternal()
                    if ((error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) &&
                        lastPartial.isNotBlank()
                    ) {
                        onFinalTranscript(lastPartial)
                        return
                    }
                    val message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Não ouvi nenhum comando. Toque no microfone para tentar de novo."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Permissão de microfone recusada."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Sem conexão para reconhecimento de voz. Você pode digitar o comando."
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                        SpeechRecognizer.ERROR_AUDIO -> "Microfone ocupado no momento. Tente novamente em um segundo."
                        else -> "Falha ao ouvir comando (código $error)."
                    }
                    onError(message)
                }

                override fun onResults(results: Bundle?) {
                    if (!isListeningActiveCommand) return
                    isListeningActiveCommand = false
                    destroyRecognizerInternal()
                    val best = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                        .ifBlank { lastPartial }
                    if (best.isBlank()) {
                        onError("Não entendi o comando. Tente falar mais perto do microfone.")
                    } else {
                        onFinalTranscript(best)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (!isListeningActiveCommand) return
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        lastPartial = partial
                        onPartialTranscript(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = buildRecognizerIntent(preferOffline = false, partialResults = true)
            runCatching {
                recognizer.startListening(intent)
            }.onFailure { err ->
                isListeningActiveCommand = false
                destroyRecognizerInternal()
                onError(err.localizedMessage ?: "Falha ao iniciar o microfone.")
            }
        }
    }

    /**
     * Inicia a escuta passiva do comando "Tessera" apenas enquanto a Home estiver visível.
     * Sempre prefere reconhecimento offline no dispositivo (API 33+) para preservar bateria e privacidade.
     */
    fun startWakeWordLoop(
        onWakeDetected: (WakeWordMatch) -> Unit,
        onLoopStopped: (String?) -> Unit
    ) {
        mainHandler.post {
            if (isListeningActiveCommand) return@post
            if (!hasRecordAudioPermission() || isPhoneCallActive() || !isSpeechRecognitionAvailable()) {
                isWakeWordLoopEnabled = false
                onLoopStopped(null)
                return@post
            }
            if (isWakeWordLoopEnabled && speechRecognizer != null) return@post

            isWakeWordLoopEnabled = true
            consecutiveWakeFailures = 0
            scheduleNextWakeCycle(delayMs = 250L, onWakeDetected = onWakeDetected, onLoopStopped = onLoopStopped)
        }
    }

    fun stopWakeWordLoop() {
        mainHandler.post {
            stopWakeWordLoopInternal()
            if (!isListeningActiveCommand) {
                destroyRecognizerInternal()
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            isListeningActiveCommand = false
            stopWakeWordLoopInternal()
            destroyRecognizerInternal()
        }
    }

    private fun stopWakeWordLoopInternal() {
        isWakeWordLoopEnabled = false
        wakeWordRestartRunnable?.let { mainHandler.removeCallbacks(it) }
        wakeWordRestartRunnable = null
    }

    private fun scheduleNextWakeCycle(
        delayMs: Long,
        onWakeDetected: (WakeWordMatch) -> Unit,
        onLoopStopped: (String?) -> Unit
    ) {
        wakeWordRestartRunnable?.let { mainHandler.removeCallbacks(it) }
        val runnable = Runnable {
            if (!isWakeWordLoopEnabled || isListeningActiveCommand) return@Runnable
            if (!hasRecordAudioPermission() || isPhoneCallActive()) {
                stopWakeWordLoopInternal()
                destroyRecognizerInternal()
                onLoopStopped(null)
                return@Runnable
            }
            launchSingleWakeCycle(onWakeDetected, onLoopStopped)
        }
        wakeWordRestartRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun launchSingleWakeCycle(
        onWakeDetected: (WakeWordMatch) -> Unit,
        onLoopStopped: (String?) -> Unit
    ) {
        destroyRecognizerInternal()
        val preferOffline = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        val recognizer = createRecognizer(preferOffline = preferOffline)
        if (recognizer == null) {
            stopWakeWordLoopInternal()
            onLoopStopped("Serviço de reconhecimento indisponível.")
            return
        }
        speechRecognizer = recognizer
        var triggeredInCycle = false

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                if (!isWakeWordLoopEnabled || triggeredInCycle || isListeningActiveCommand) return
                destroyRecognizerInternal()
                if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                    stopWakeWordLoopInternal()
                    onLoopStopped("Permissão de microfone necessária.")
                    return
                }
                val isHardError = error == SpeechRecognizer.ERROR_CLIENT ||
                    error == SpeechRecognizer.ERROR_AUDIO ||
                    error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                consecutiveWakeFailures = if (isHardError) consecutiveWakeFailures + 1 else 0
                if (consecutiveWakeFailures >= 4) {
                    stopWakeWordLoopInternal()
                    onLoopStopped("Escuta contínua pausada por conflito de áudio.")
                    return
                }
                val delay = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 450L
                    else -> (1200L * (consecutiveWakeFailures.coerceAtLeast(1))).coerceAtMost(4_000L)
                }
                scheduleNextWakeCycle(delay, onWakeDetected, onLoopStopped)
            }

            override fun onResults(results: Bundle?) {
                if (!isWakeWordLoopEnabled || triggeredInCycle || isListeningActiveCommand) return
                destroyRecognizerInternal()
                val candidates = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val wake = candidates.firstNotNullOfOrNull { VoiceIntentRouter.detectWakeWord(it) }
                if (wake != null) {
                    triggeredInCycle = true
                    stopWakeWordLoopInternal()
                    onWakeDetected(wake)
                } else {
                    consecutiveWakeFailures = 0
                    scheduleNextWakeCycle(450L, onWakeDetected, onLoopStopped)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (!isWakeWordLoopEnabled || triggeredInCycle || isListeningActiveCommand) return
                val candidates = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val wake = candidates.firstNotNullOfOrNull { VoiceIntentRouter.detectWakeWord(it) }
                // Só dispara no parcial se usuário já completou após a wake-word ou falou exatamente a wake-word
                if (wake != null && wake.trailingCommand.isBlank()) {
                    triggeredInCycle = true
                    stopWakeWordLoopInternal()
                    destroyRecognizerInternal()
                    onWakeDetected(wake)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = buildRecognizerIntent(preferOffline = preferOffline, partialResults = true)
        runCatching {
            recognizer.startListening(intent)
        }.onFailure {
            destroyRecognizerInternal()
            stopWakeWordLoopInternal()
            onLoopStopped(null)
        }
    }

    private fun createRecognizer(preferOffline: Boolean): SpeechRecognizer? {
        return try {
            if (preferOffline &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
            ) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
            } else {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Falha ao criar SpeechRecognizer: ${t.message}")
            null
        }
    }

    private fun buildRecognizerIntent(preferOffline: Boolean, partialResults: Boolean): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, partialResults)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            if (preferOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
    }

    private fun destroyRecognizerInternal() {
        runCatching { speechRecognizer?.cancel() }
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }

    fun speak(
        text: String,
        forceEvenIfSilent: Boolean = false,
        onSpeakingChanged: (Boolean) -> Unit
    ) {
        val clean = text.trim()
        if (clean.isBlank() || isPhoneCallActive()) return
        if (!forceEvenIfSilent && isDeviceMutedOrVibrate()) return

        mainHandler.post {
            onSpeakingStateChanged = onSpeakingChanged
            if (tts == null) {
                pendingTtsText = clean
                tts = TextToSpeech(appContext) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        mainHandler.post {
                            val engine = tts ?: return@post
                            val ptBr = Locale("pt", "BR")
                            val langRes = engine.setLanguage(ptBr)
                            if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                                engine.setLanguage(Locale.getDefault())
                            }
                            engine.setSpeechRate(1.06f)
                            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                override fun onStart(utteranceId: String?) {
                                    mainHandler.post { onSpeakingStateChanged?.invoke(true) }
                                }

                                override fun onDone(utteranceId: String?) {
                                    mainHandler.post { onSpeakingStateChanged?.invoke(false) }
                                }

                                @Deprecated("Deprecated in Java")
                                override fun onError(utteranceId: String?) {
                                    mainHandler.post { onSpeakingStateChanged?.invoke(false) }
                                }

                                override fun onError(utteranceId: String?, errorCode: Int) {
                                    mainHandler.post { onSpeakingStateChanged?.invoke(false) }
                                }
                            })
                            isTtsReady = true
                            pendingTtsText?.let { queued ->
                                pendingTtsText = null
                                engine.speak(queued, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
                            }
                        }
                    } else {
                        isTtsReady = false
                        pendingTtsText = null
                        onSpeakingStateChanged?.invoke(false)
                    }
                }
            } else if (isTtsReady) {
                tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
            } else {
                pendingTtsText = clean
            }
        }
    }

    fun stopSpeaking() {
        mainHandler.post { stopSpeakingInternal() }
    }

    private fun stopSpeakingInternal() {
        pendingTtsText = null
        runCatching { tts?.stop() }
        onSpeakingStateChanged?.invoke(false)
    }

    fun shutdown() {
        mainHandler.post {
            isListeningActiveCommand = false
            stopWakeWordLoopInternal()
            destroyRecognizerInternal()
            stopSpeakingInternal()
            runCatching { tts?.shutdown() }
            tts = null
            isTtsReady = false
        }
    }
}
