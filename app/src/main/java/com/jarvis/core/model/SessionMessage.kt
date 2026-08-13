package com.jarvis.core.model

import kotlinx.serialization.Serializable

/**
 * Domain representation of conversation history entries.
 */
sealed class SessionMessage {

    abstract val timestampMs: Long

    data class User(
        val text: String,
        override val timestampMs: Long = System.currentTimeMillis()
    ) : SessionMessage()

    data class Model(
        val text: String,
        val interactionId: String? = null,
        override val timestampMs: Long = System.currentTimeMillis()
    ) : SessionMessage()

    data class ToolCall(
        val callId: String,
        val toolName: String,
        val rawArguments: String,
        override val timestampMs: Long = System.currentTimeMillis()
    ) : SessionMessage()

    data class ToolResult(
        val callId: String,
        val toolName: String,
        val output: String,
        val isError: Boolean = false,
        override val timestampMs: Long = System.currentTimeMillis()
    ) : SessionMessage()
}
