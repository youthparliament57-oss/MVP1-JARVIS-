package com.jarvis.adapters.gemini

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class InteractionRequest(
    val model: String = "gemini-3.6-flash",
    @SerialName("previous_interaction_id")
    val previousInteractionId: String? = null,
    @SerialName("system_instruction")
    val systemInstruction: String? = null,
    val input: JsonElement? = null,
    val tools: List<InteractionTool>? = null
)

@Serializable
data class InteractionTool(
    val type: String, // "function" or "google_search"
    val name: String? = null,
    val description: String? = null,
    val parameters: JsonObject? = null
)

@Serializable
data class InteractionResponse(
    val id: String? = null,
    val status: String? = null,
    val model: String? = null,
    val steps: List<InteractionStep>? = null,
    @SerialName("grounding_metadata")
    val groundingMetadata: JsonObject? = null,
    val error: InteractionApiErrorDetails? = null
)

@Serializable
data class InteractionStep(
    val id: String? = null,
    val type: String, // "thought", "function_call", "model_output"
    val name: String? = null,
    val arguments: JsonObject? = null,
    val content: List<InteractionContentPart>? = null
)

@Serializable
data class InteractionContentPart(
    val type: String? = null, // "text"
    val text: String? = null
)

@Serializable
data class InteractionApiErrorDetails(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null
)

