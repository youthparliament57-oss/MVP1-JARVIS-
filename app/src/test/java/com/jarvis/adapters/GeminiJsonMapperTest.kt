package com.jarvis.adapters

import com.jarvis.adapters.gemini.GeminiJsonMapper
import com.jarvis.adapters.gemini.InteractionContentPart
import com.jarvis.adapters.gemini.InteractionResponse
import com.jarvis.adapters.gemini.InteractionStep
import com.jarvis.core.model.ModelRequest
import com.jarvis.core.model.ModelResponse
import com.jarvis.core.model.Outcome
import com.jarvis.core.model.SessionMessage
import com.jarvis.tools.CalculatorCapability
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiJsonMapperTest {

    @Test
    fun `mapRequest maps user message, tools, and gemini-3-6-flash model accurately`() {
        val request = ModelRequest(
            messages = listOf(SessionMessage.User("Calculate 5 + 5")),
            availableCapabilities = listOf(CalculatorCapability()),
            systemInstruction = "You are JARVIS",
            previousInteractionId = "prev_inter_123",
            enableGoogleSearch = true
        )

        val interactionReq = GeminiJsonMapper.mapRequest(request, "gemini-3.6-flash")

        assertEquals("gemini-3.6-flash", interactionReq.model)
        assertEquals("prev_inter_123", interactionReq.previousInteractionId)
        assertEquals("You are JARVIS", interactionReq.systemInstruction)
        assertEquals(JsonPrimitive("Calculate 5 + 5"), interactionReq.input)
        assertNotNull(interactionReq.tools)
        assertEquals(2, interactionReq.tools?.size) // Calculator capability + Google search tool
    }

    @Test
    fun `mapResponse maps text model_output step response correctly`() {
        val interactionResponse = InteractionResponse(
            id = "interaction_99",
            status = "completed",
            model = "gemini-3.6-flash",
            steps = listOf(
                InteractionStep(
                    type = "model_output",
                    content = listOf(InteractionContentPart(type = "text", text = "Response from model"))
                )
            )
        )

        val outcome = GeminiJsonMapper.mapResponse(interactionResponse)

        assertTrue(outcome is Outcome.Success)
        val modelResp = (outcome as Outcome.Success).data
        assertTrue(modelResp is ModelResponse.FinalText)
        assertEquals("Response from model", (modelResp as ModelResponse.FinalText).text)
        assertEquals("interaction_99", modelResp.interactionId)
    }

    @Test
    fun `mapResponse maps functionCall step response correctly`() {
        val interactionResponse = InteractionResponse(
            id = "interaction_100",
            status = "requires_action",
            model = "gemini-3.6-flash",
            steps = listOf(
                InteractionStep(
                    id = "call_4567",
                    type = "function_call",
                    name = "calculator",
                    arguments = buildJsonObject {
                        put("operation", "add")
                        put("a", 10)
                        put("b", 20)
                    }
                )
            )
        )

        val outcome = GeminiJsonMapper.mapResponse(interactionResponse)

        assertTrue(outcome is Outcome.Success)
        val modelResp = (outcome as Outcome.Success).data
        assertTrue(modelResp is ModelResponse.ToolCallRequest)
        val toolReq = modelResp as ModelResponse.ToolCallRequest
        assertEquals("calculator", toolReq.toolName)
        assertEquals("call_4567", toolReq.callId)
        assertEquals("interaction_100", toolReq.interactionId)
        assertTrue(toolReq.rawArguments.contains("add"))
    }
}

