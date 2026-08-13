package com.jarvis.core.ports

import com.jarvis.core.error.JarvisError
import com.jarvis.core.model.ModelRequest
import com.jarvis.core.model.ModelResponse
import com.jarvis.core.model.Outcome

/**
 * Port interface for the LLM Provider.
 */
interface ModelProvider {
    suspend fun generateResponse(request: ModelRequest): Outcome<ModelResponse, JarvisError.Provider>
}
