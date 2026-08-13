package com.jarvis.core.memory

import com.jarvis.core.model.SessionMessage

/**
 * Interface managing conversation and tool context history.
 */
interface SessionContext {
    fun appendUserMessage(text: String): SessionMessage.User
    fun appendModelResponse(text: String, interactionId: String? = null): SessionMessage.Model
    fun appendToolCall(callId: String, toolName: String, rawArguments: String): SessionMessage.ToolCall
    fun appendToolResult(callId: String, toolName: String, output: String, isError: Boolean = false): SessionMessage.ToolResult
    fun getHistory(): List<SessionMessage>
    fun getLastInteractionId(): String?
    fun setLastInteractionId(interactionId: String?)
    fun clear()
}
