package com.jarvis.core.ports

import com.jarvis.core.error.JarvisError
import com.jarvis.core.model.Outcome

/**
 * Port interface for Text-to-Speech audio output.
 */
interface AudioOutputPort {
    suspend fun speak(text: String): Outcome<Unit, JarvisError.Speech>
    fun stop()
    fun shutdown()
}
