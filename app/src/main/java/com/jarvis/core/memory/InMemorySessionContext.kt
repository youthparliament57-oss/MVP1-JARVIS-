package com.jarvis.core.memory

import com.jarvis.core.model.SessionMessage

/**
 * Pure Kotlin in-memory implementation of SessionContext.
 * Thread-safe using a lock.
 */
class InMemorySessionContext : SessionContext {

    private val messages = mutableListOf<SessionMessage>()
    private var lastInteractionId: String? = null
    private val lock = Any()

    override fun appendUserMessage(text: String): SessionMessage.User {
        val message = SessionMessage.User(text)
        synchronized(lock) {
            messages.add(message)
        }
        return message
    }

    override fun appendModelResponse(text: String, interactionId: String?): SessionMessage.Model {
        val message = SessionMessage.Model(text, interactionId)
        synchronized(lock) {
            messages.add(message)
            if (interactionId != null) {
                lastInteractionId = interactionId
            }
        }
        return message
    }

    override fun appendToolCall(callId: String, toolName: String, rawArguments: String): SessionMessage.ToolCall {
        val message = SessionMessage.ToolCall(callId, toolName, rawArguments)
        synchronized(lock) {
            messages.add(message)
        }
        return message
    }

    override fun appendToolResult(callId: String, toolName: String, output: String, isError: Boolean): SessionMessage.ToolResult {
        val message = SessionMessage.ToolResult(callId, toolName, output, isError)
        synchronized(lock) {
            messages.add(message)
        }
        return message
    }

    override fun getHistory(): List<SessionMessage> {
        synchronized(lock) {
            return messages.toList()
        }
    }

    override fun getLastInteractionId(): String? {
        synchronized(lock) {
            return lastInteractionId
        }
    }

    override fun setLastInteractionId(interactionId: String?) {
        synchronized(lock) {
            lastInteractionId = interactionId
        }
    }

    override fun clear() {
        synchronized(lock) {
            messages.clear()
            lastInteractionId = null
        }
    }
}
