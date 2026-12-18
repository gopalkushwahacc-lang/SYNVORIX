package com.aistudio.synvorix.kxmpzq.ui.voice

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.aistudio.synvorix.kxmpzq.media.MediaVisionExtractor
import com.aistudio.synvorix.kxmpzq.model.AppLanguage
import com.aistudio.synvorix.kxmpzq.model.CompanionMode
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume

class VoiceController(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeak: Triple<String, AppLanguage, CompanionMode>? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var mediaPlayer: MediaPlayer? = null
    private var pitchOverride: Float? = 1.2f
    private var rateOverride: Float? = 1.0f

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeakingFlow: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private fun attachDefaultSpeakingListener(engine: TextToSpeech?) {
        engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }
            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
            }
            override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
            }
        })
    }

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                ttsReady = (status == TextToSpeech.SUCCESS)
                if (ttsReady) {
                    attachDefaultSpeakingListener(tts)
                    val pending = pendingSpeak
                    pendingSpeak = null
                    if (pending != null) {
                        speak(pending.first, pending.second, pending.third)
                    }
                } else {
                    Log.w("VoiceController", "TextToSpeech initialization status=$status")
                }
            }
        } catch (t: Throwable) {
            Log.w("VoiceController", "TextToSpeech unavailable: ${t.message}")
        }
    }

    fun setVoiceOverrides(pitch: Float?, rate: Float?) {
        pitchOverride = pitch?.coerceIn(0.6f, 1.6f)
        rateOverride = rate?.coerceIn(0.6f, 1.8f)
    }

    private fun applyVoiceSettings(language: AppLanguage, mode: CompanionMode) {
        val locale = when (language) {
            AppLanguage.HI -> Locale.forLanguageTag("hi-IN")
            AppLanguage.HINGLISH -> Locale.forLanguageTag("en-IN")
            AppLanguage.EN -> Locale.US
        }
        val langResult = tts?.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.US)
        }
        tts?.setPitch((pitchOverride ?: mode.ttsPitch).coerceIn(0.6f, 1.6f))
        tts?.setSpeechRate((rateOverride ?: mode.ttsRate).coerceIn(0.6f, 1.8f))
    }

    fun speak(text: String, language: AppLanguage, mode: CompanionMode) {
        val cleanText = text
            .replace(Regex("[*_`#>]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanText.isBlank()) return

        if (!ttsReady) {
            pendingSpeak = Triple(cleanText, language, mode)
            return
        }

        applyVoiceSettings(language, mode)
        attachDefaultSpeakingListener(tts)
        _isSpeaking.value = true
        val res = tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "synvorix_tts_${System.currentTimeMillis()}")
        if (res != TextToSpeech.SUCCESS) {
            _isSpeaking.value = false
        }
    }

    suspend fun synthesizeToWavFile(
        text: String,
        language: AppLanguage,
        mode: CompanionMode
    ): Result<File> {
        val engine = tts
        var waited = 0
        while (!ttsReady && engine != null && waited < 15) {
            delay(100L)
            waited++
        }
        if (!ttsReady || engine == null) {
            return Result.failure(IllegalStateException("Text-to-Speech engine is warming up or unavailable on this device."))
        }
        val cleanText = text
            .replace(Regex("[*_`#>]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3500)
        if (cleanText.isBlank()) {
            return Result.failure(IllegalArgumentException("Voiceover script is empty."))
        }

        val outFile = File(
            MediaVisionExtractor.exportDirectory(appContext),
            "synvorix_voice_${System.currentTimeMillis()}.wav"
        )
        val utteranceId = "synvorix_file_${System.currentTimeMillis()}"
        applyVoiceSettings(language, mode)

        return try {
            withTimeout(25_000L) {
                suspendCancellableCoroutine { cont ->
                    cont.invokeOnCancellation {
                        runCatching {
                            engine.stop()
                            if (outFile.exists()) outFile.delete()
                        }
                    }

                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) {}
                        override fun onDone(id: String?) {
                            if (id == utteranceId && cont.isActive) {
                                if (outFile.exists() && outFile.length() > 0L) {
                                    cont.resume(Result.success(outFile))
                                } else {
                                    runCatching { outFile.delete() }
                                    cont.resume(Result.failure(IllegalStateException("Audio file was empty.")))
                                }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(id: String?) {
                            if (id == utteranceId && cont.isActive) {
                                runCatching { outFile.delete() }
                                cont.resume(Result.failure(IllegalStateException("TTS synthesis failed.")))
                            }
                        }

                        override fun onError(id: String?, errorCode: Int) {
                            if (id == utteranceId && cont.isActive) {
                                runCatching { outFile.delete() }
                                cont.resume(Result.failure(IllegalStateException("TTS synthesis failed (code $errorCode).")))
                            }
                        }
                    })

                    val params = Bundle()
                    val res = engine.synthesizeToFile(cleanText, params, outFile, utteranceId)
                    if (res != TextToSpeech.SUCCESS && cont.isActive) {
                        runCatching { outFile.delete() }
                        cont.resume(Result.failure(IllegalStateException("Could not queue TTS file synthesis.")))
                    }
                }
            }
        } catch (_: TimeoutCancellationException) {
            runCatching {
                engine.stop()
                if (outFile.exists()) outFile.delete()
            }
            Result.failure(IllegalStateException("Offline TTS synthesis timed out."))
        } finally {
            attachDefaultSpeakingListener(engine)
        }
    }

    fun playAudioFile(file: File, onComplete: () -> Unit = {}) {
        stopAudioPlayback()
        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnPreparedListener { mp ->
                    runCatching {
                        mp.start()
                        _isSpeaking.value = true
                    }.onFailure {
                        stopAudioPlayback()
                        onComplete()
                    }
                }
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) mediaPlayer = null
                    _isSpeaking.value = false
                    onComplete()
                }
                setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    if (mediaPlayer === mp) mediaPlayer = null
                    _isSpeaking.value = false
                    onComplete()
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.w("VoiceController", "Playback failed: ${e.message}")
            stopAudioPlayback()
            onComplete()
        }
    }

    fun stopAudioPlayback() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
            _isSpeaking.value = false
        }
    }

    fun stopSpeaking() {
        pendingSpeak = null
        _isSpeaking.value = false
        tts?.stop()
        stopAudioPlayback()
    }

    fun startListening(
        language: AppLanguage,
        onPartialOrFinal: (String) -> Unit,
        onError: (String) -> Unit,
        onListeningChanged: (Boolean) -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError("Speech recognition service unavailable on this device.")
            return
        }
        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        onListeningChanged(true)
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        onListeningChanged(false)
                    }
                    override fun onError(error: Int) {
                        onListeningChanged(false)
                        onError("Voice capture ended (code $error). Try speaking again.")
                    }
                    override fun onResults(results: Bundle?) {
                        onListeningChanged(false)
                        val text = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                        if (!text.isNullOrBlank()) {
                            onPartialOrFinal(text)
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                        if (!partial.isNullOrBlank()) {
                            onPartialOrFinal(partial)
                        }
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE,
                    when (language) {
                        AppLanguage.HI -> "hi-IN"
                        AppLanguage.HINGLISH -> "en-IN"
                        AppLanguage.EN -> "en-US"
                    }
                )
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            onListeningChanged(false)
            onError(e.localizedMessage ?: "Failed to start voice listener.")
        }
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
    }

    fun release() {
        pendingSpeak = null
        stopAudioPlayback()
        tts?.stop()
        tts?.shutdown()
        speechRecognizer?.destroy()
    }
}
