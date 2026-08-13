package com.jarvis.adapters.gemini

import com.jarvis.core.capability.Capability
import com.jarvis.core.capability.CapabilitySchema
import com.jarvis.core.error.JarvisError
import com.jarvis.core.model.ModelRequest
import com.jarvis.core.model.ModelResponse
import com.jarvis.core.model.Outcome
import com.jarvis.core.model.SessionMessage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object GeminiJsonMapper {

    private val json = Json { ignoreUnknownKeys = true }

    fun mapRequest(request: ModelRequest, modelName: String = "gemini-3.6-flash"): InteractionRequest {
        val tools = mutableListOf<InteractionTool>()

        request.availableCapabilities.forEach { capability ->
            tools.add(
                InteractionTool(
                    type = "function",
                    name = capability.name,
                    description = capability.description,
                    parameters = mapSchemaToJsonObject(capability.inputSchema)
                )
            )
        }

        if (request.enableGoogleSearch) {
            tools.add(InteractionTool(type = "google_search"))
        }

        val lastMessage = request.messages.lastOrNull()
        val inputElement: JsonElement? = when (lastMessage) {
            is SessionMessage.ToolResult -> {
                buildJsonArray {
                    add(buildJsonObject {
                        put("type", "function_result")
                        put("call_id", lastMessage.callId)
                        put("name", lastMessage.toolName)
                        put("result", buildJsonObject {
                            if (lastMessage.isError) {
                                put("error", lastMessage.output)
                            } else {
                                put("result", lastMessage.output)
                            }
                        })
                    })
                }
            }
            is SessionMessage.User -> JsonPrimitive(lastMessage.text)
            is SessionMessage.Model -> JsonPrimitive(lastMessage.text)
            is SessionMessage.ToolCall -> null
            null -> null
        }

        return InteractionRequest(
            model = modelName,
            previousInteractionId = request.previousInteractionId,
            systemInstruction = if (request.systemInstruction.isNotBlank()) request.systemInstruction else null,
            input = inputElement,
            tools = if (tools.isNotEmpty()) tools else null
        )
    }

    fun mapSchemaToJsonObject(schema: CapabilitySchema): JsonObject {
        return buildJsonObject {
            put("type", schema.type)
            putJsonObject("properties") {
                schema.properties.forEach { (propName, prop) ->
                    putJsonObject(propName) {
                        put("type", prop.type)
                        put("description", prop.description)
                        if (!prop.enumValues.isNullOrEmpty()) {
                            putJsonArray("enum") {
                                prop.enumValues.forEach { add(JsonPrimitive(it)) }
                            }
                        }
                    }
                }
            }
            if (schema.required.isNotEmpty()) {
                putJsonArray("required") {
                    schema.required.forEach { add(JsonPrimitive(it)) }
                }
            }
        }
    }

    fun mapResponse(interactionResponse: InteractionResponse): Outcome<ModelResponse, JarvisError.Provider> {
        if (interactionResponse.error != null) {
            val code = interactionResponse.error.code ?: 500
            val msg = interactionResponse.error.message ?: "Unknown API Error"
            return if (code == 401 || code == 403) {
                Outcome.Failure(JarvisError.Provider.Unauthorized)
            } else if (code == 429) {
                Outcome.Failure(JarvisError.Provider.RateLimited(2000L))
            } else {
                Outcome.Failure(JarvisError.Provider.ApiError(code, msg))
            }
        }

        val interactionId = interactionResponse.id
            ?: return Outcome.Failure(JarvisError.Provider.MalformedResponse("Missing interaction ID in response"))

        val steps = interactionResponse.steps
            ?: return Outcome.Failure(JarvisError.Provider.MalformedResponse("No steps found in interaction response"))

        // Search for tool calls
        val functionCallStep = steps.firstOrNull { it.type == "function_call" }
        if (functionCallStep != null) {
            val toolName = functionCallStep.name
                ?: return Outcome.Failure(JarvisError.Provider.MalformedResponse("Missing tool name in function_call step"))
            val callId = functionCallStep.id ?: "call_${System.currentTimeMillis()}"
            val rawArgs = functionCallStep.arguments?.toString() ?: "{}"

            return Outcome.Success(
                ModelResponse.ToolCallRequest(
                    callId = callId,
                    toolName = toolName,
                    rawArguments = rawArgs,
                    interactionId = interactionId
                )
            )
        }

        // Search for model output text
        val modelOutputStep = steps.firstOrNull { it.type == "model_output" }
        if (modelOutputStep != null) {
            val textParts = modelOutputStep.content?.mapNotNull { it.text } ?: emptyList()
            val combinedText = textParts.joinToString("\n").trim()
            if (combinedText.isNotEmpty()) {
                return Outcome.Success(
                    ModelResponse.FinalText(
                        text = combinedText,
                        interactionId = interactionId,
                        groundingMetadata = interactionResponse.groundingMetadata?.toString()
                    )
                )
            }
        }

        return Outcome.Failure(JarvisError.Provider.MalformedResponse("Steps contained neither function_call nor text model_output"))
    }
}

