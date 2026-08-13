package com.jarvis.core.capability

import kotlinx.serialization.Serializable

/**
 * Domain representation of JSON schema for capability parameters.
 * Independent of any provider (Gemini, OpenAI, etc.).
 */
@Serializable
data class CapabilityProperty(
    val type: String, // e.g. "STRING", "NUMBER", "INTEGER", "BOOLEAN"
    val description: String,
    val enumValues: List<String>? = null
)

@Serializable
data class CapabilitySchema(
    val type: String = "OBJECT",
    val properties: Map<String, CapabilityProperty>,
    val required: List<String> = emptyList()
)
