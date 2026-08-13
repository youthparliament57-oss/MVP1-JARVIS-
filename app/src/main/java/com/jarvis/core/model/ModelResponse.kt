package com.jarvis.core.model

/**
 * Domain representation of a response returned by the ModelProvider.
 */
sealed class ModelResponse {

    data class FinalText(
        val text: String,
        val interactionId: String? = null,
        val groundingMetadata: String? = null
    ) : ModelResponse()

    data class ToolCallRequest(
        val callId: String,
        val toolName: String,
        val rawArguments: String,
        val interactionId: String? = null
    ) : ModelResponse()
}
