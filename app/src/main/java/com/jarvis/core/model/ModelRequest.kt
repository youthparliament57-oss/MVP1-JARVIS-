package com.jarvis.core.model

import com.jarvis.core.capability.Capability

/**
 * Domain representation of a request sent to the ModelProvider.
 */
data class ModelRequest(
    val messages: List<SessionMessage>,
    val availableCapabilities: List<Capability<*>>,
    val systemInstruction: String = "You are J.A.R.V.I.S., an advanced agentic assistant. Execute available capabilities when appropriate to answer accurately.",
    val previousInteractionId: String? = null,
    val enableGoogleSearch: Boolean = true
)
