package com.jarvis.adapters.android

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.jarvis.core.error.JarvisError
import com.jarvis.core.model.Outcome
import com.jarvis.core.ports.AudioOutputPort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

/**
 * Android framework TextToSpeech implementation of AudioOutputPort.
 */
class AndroidTtsAdapter(
    private val context: Context
) : AudioOutputPort {

    private var tts: TextToSpeech? = null
    private var isInitialized = false

    override suspend fun speak(text: String): Outcome<Unit, JarvisError.Speech> =
        withContext(Dispatchers.Main) {
            ensureInitialized()

            suspendCancellableCoroutine { continuation ->
                val currentTts = tts ?: run {
                    if (continuation.isActive) continuation.resume(Outcome.Failure(JarvisError.Speech.SpeechUnavailable))
                    return@suspendCancellableCoroutine
                }

                val utteranceId = UUID.randomUUID().toString()

                currentTts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(uttId: String?) {}

                    override fun onDone(uttId: String?) {
                        if (uttId == utteranceId && continuation.isActive) {
                            continuation.resume(Outcome.Success(Unit))
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(uttId: String?) {
                        if (uttId == utteranceId && continuation.isActive) {
                            continuation.resume(Outcome.Failure(JarvisError.Speech.EngineError(-1, "TTS utterance failed")))
                        }
                    }

                    override fun onError(uttId: String?, errorCode: Int) {
                        if (uttId == utteranceId && continuation.isActive) {
                            continuation.resume(Outcome.Failure(JarvisError.Speech.EngineError(errorCode, "TTS error code $errorCode")))
                        }
                    }
                })

                continuation.invokeOnCancellation {
                    currentTts.stop()
                }

                val result = currentTts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                if (result == TextToSpeech.ERROR) {
                    if (continuation.isActive) {
                        continuation.resume(Outcome.Failure(JarvisError.Speech.EngineError(-1, "TTS speak returned ERROR")))
                    }
                }
            }
        }

    private suspend fun ensureInitialized() = suspendCancellableCoroutine<Unit> { continuation ->
        if (isInitialized && tts != null) {
            continuation.resume(Unit)
            return@suspendCancellableCoroutine
        }

        var ttsInstance: TextToSpeech? = null
        ttsInstance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsInstance?.language = Locale.US
                tts = ttsInstance
                isInitialized = true
                if (continuation.isActive) continuation.resume(Unit)
            } else {
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }

    override fun stop() {
        tts?.stop()
    }

    override fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }
}
