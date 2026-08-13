package com.jarvis.core.ports

import com.jarvis.core.error.JarvisError
import com.jarvis.core.model.Outcome

/**
 * Port interface for Speech-to-Text audio input.
 */
interface AudioInputPort {
    suspend fun listenOnce(): Outcome<String, JarvisError.Speech>
    fun cancel()
}
