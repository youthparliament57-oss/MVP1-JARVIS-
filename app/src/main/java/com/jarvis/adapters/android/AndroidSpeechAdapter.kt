package com.jarvis.adapters.android

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.jarvis.core.error.JarvisError
import com.jarvis.core.model.Outcome
import com.jarvis.core.ports.AudioInputPort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Android framework SpeechRecognizer implementation of AudioInputPort.
 */
class AndroidSpeechAdapter(
    private val context: Context
) : AudioInputPort {

    private var speechRecognizer: SpeechRecognizer? = null

    override suspend fun listenOnce(): Outcome<String, JarvisError.Speech> =
        withContext(Dispatchers.Main) {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                return@withContext Outcome.Failure(JarvisError.Speech.SpeechUnavailable)
            }

            suspendCancellableCoroutine<Outcome<String, JarvisError.Speech>> { continuation ->
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                speechRecognizer = recognizer

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}

                    override fun onError(error: Int) {
                        recognizer.destroy()
                        speechRecognizer = null
                        if (continuation.isActive) {
                            val err = when (error) {
                                SpeechRecognizer.ERROR_NO_MATCH,
                                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> JarvisError.Speech.NoSpeechDetected
                                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> JarvisError.Speech.PermissionMissing
                                else -> JarvisError.Speech.EngineError(error, "Speech recognition error code: $error")
                            }
                            continuation.resume(Outcome.Failure(err))
                        }
                    }

                    override fun onResults(results: Bundle?) {
                        recognizer.destroy()
                        speechRecognizer = null
                        if (continuation.isActive) {
                            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            val text = matches?.firstOrNull()
                            if (!text.isNullOrBlank()) {
                                continuation.resume(Outcome.Success(text))
                            } else {
                                continuation.resume(Outcome.Failure(JarvisError.Speech.NoSpeechDetected))
                            }
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                continuation.invokeOnCancellation {
                    recognizer.cancel()
                    recognizer.destroy()
                    speechRecognizer = null
                }

                recognizer.startListening(intent)
            }
        }

    override fun cancel() {
        speechRecognizer?.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
    }
}
