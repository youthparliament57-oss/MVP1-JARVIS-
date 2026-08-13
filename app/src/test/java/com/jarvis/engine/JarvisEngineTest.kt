package com.jarvis.engine

import com.jarvis.core.capability.CapabilityRegistry
import com.jarvis.core.error.JarvisError
import com.jarvis.core.memory.InMemorySessionContext
import com.jarvis.core.model.ModelRequest
import com.jarvis.core.model.ModelResponse
import com.jarvis.core.model.Outcome
import com.jarvis.core.ports.ModelProvider
import com.jarvis.core.engine.JarvisEngine
import com.jarvis.tools.CalculatorCapability
import com.jarvis.tools.SystemTimeCapability
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class JarvisEngineTest {

    private lateinit var registry: CapabilityRegistry
    private lateinit var context: InMemorySessionContext

    @Before
    fun setUp() {
        registry = CapabilityRegistry().apply {
            register(CalculatorCapability())
            register(SystemTimeCapability())
        }
        context = InMemorySessionContext()
    }

    @Test
    fun `processTextInput completes successfully for direct text response`() = runBlocking {
        val fakeProvider = object : ModelProvider {
            override suspend fun generateResponse(request: ModelRequest): Outcome<ModelResponse, JarvisError.Provider> {
                return Outcome.Success(ModelResponse.FinalText("Hello! I am J.A.R.V.I.S."))
            }
        }

        val engine = JarvisEngine(
            modelProvider = fakeProvider,
            capabilityRegistry = registry,
            sessionContext = context
        )

        val result = engine.processTextInput("Hello", speakOutput = false)

        assertTrue(result is Outcome.Success)
        assertEquals("Hello! I am J.A.R.V.I.S.", (result as Outcome.Success).data)
        assertEquals(2, context.getHistory().size)
    }

    @Test
    fun `processTextInput executes tool call and returns final response`() = runBlocking {
        var callCount = 0
        val fakeProvider = object : ModelProvider {
            override suspend fun generateResponse(request: ModelRequest): Outcome<ModelResponse, JarvisError.Provider> {
                callCount++
                return if (callCount == 1) {
                    Outcome.Success(
                        ModelResponse.ToolCallRequest(
                            callId = "call_1",
                            toolName = "calculator",
                            rawArguments = """{"operation":"add","a":10.0,"b":5.0}"""
                        )
                    )
                } else {
                    val lastMessage = request.messages.last()
                    assertEquals("15", (lastMessage as com.jarvis.core.model.SessionMessage.ToolResult).output)
                    Outcome.Success(ModelResponse.FinalText("The result is 15."))
                }
            }
        }

        val engine = JarvisEngine(
            modelProvider = fakeProvider,
            capabilityRegistry = registry,
            sessionContext = context
        )

        val result = engine.processTextInput("What is 10 plus 5?", speakOutput = false)

        assertTrue(result is Outcome.Success)
        assertEquals("The result is 15.", (result as Outcome.Success).data)
        assertEquals(4, context.getHistory().size) // User, ToolCall, ToolResult, Model
    }

    @Test
    fun `processTextInput handles multi-turn sequential tool execution`() = runBlocking {
        var callCount = 0
        val fakeProvider = object : ModelProvider {
            override suspend fun generateResponse(request: ModelRequest): Outcome<ModelResponse, JarvisError.Provider> {
                callCount++
                return when (callCount) {
                    1 -> Outcome.Success(
                        ModelResponse.ToolCallRequest(
                            callId = "call_1",
                            toolName = "get_system_time",
                            rawArguments = "{}"
                        )
                    )
                    2 -> Outcome.Success(
                        ModelResponse.ToolCallRequest(
                            callId = "call_2",
                            toolName = "calculator",
                            rawArguments = """{"operation":"multiply","a":4.0,"b":5.0}"""
                        )
                    )
                    else -> Outcome.Success(ModelResponse.FinalText("Calculated 20 with current time context."))
                }
            }
        }

        val engine = JarvisEngine(
            modelProvider = fakeProvider,
            capabilityRegistry = registry,
            sessionContext = context
        )

        val result = engine.processTextInput("Check time then multiply 4 and 5", speakOutput = false)

        assertTrue(result is Outcome.Success)
        assertEquals("Calculated 20 with current time context.", (result as Outcome.Success).data)
        assertEquals(6, context.getHistory().size) // User, ToolCall1, ToolResult1, ToolCall2, ToolResult2, Model
    }

    @Test
    fun `processTextInput halts when maxToolIterations is exceeded`() = runBlocking {
        val fakeProvider = object : ModelProvider {
            override suspend fun generateResponse(request: ModelRequest): Outcome<ModelResponse, JarvisError.Provider> {
                return Outcome.Success(
                    ModelResponse.ToolCallRequest(
                        callId = "call_loop",
                        toolName = "get_system_time",
                        rawArguments = "{}"
                    )
                )
            }
        }

        val engine = JarvisEngine(
            modelProvider = fakeProvider,
            capabilityRegistry = registry,
            sessionContext = context,
            maxToolIterations = 3
        )

        val result = engine.processTextInput("Infinite loop trigger", speakOutput = false)

        assertTrue(result is Outcome.Failure)
        assertTrue((result as Outcome.Failure).error is JarvisError.Engine.IterationLimitExceeded)
    }

    @Test
    fun `processTextInput gracefully handles capability execution failure`() = runBlocking {
        var callCount = 0
        val fakeProvider = object : ModelProvider {
            override suspend fun generateResponse(request: ModelRequest): Outcome<ModelResponse, JarvisError.Provider> {
                callCount++
                return if (callCount == 1) {
                    Outcome.Success(
                        ModelResponse.ToolCallRequest(
                            callId = "call_div_zero",
                            toolName = "calculator",
                            rawArguments = """{"operation":"divide","a":10.0,"b":0.0}"""
                        )
                    )
                } else {
                    val lastMsg = request.messages.last() as com.jarvis.core.model.SessionMessage.ToolResult
                    assertTrue(lastMsg.isError)
                    Outcome.Success(ModelResponse.FinalText("I cannot divide by zero."))
                }
            }
        }

        val engine = JarvisEngine(
            modelProvider = fakeProvider,
            capabilityRegistry = registry,
            sessionContext = context
        )

        val result = engine.processTextInput("Divide 10 by 0", speakOutput = false)

        assertTrue(result is Outcome.Success)
        assertEquals("I cannot divide by zero.", (result as Outcome.Success).data)
    }

    @Test
    fun `processTextInput handles unknown capability name`() = runBlocking {
        var callCount = 0
        val fakeProvider = object : ModelProvider {
            override suspend fun generateResponse(request: ModelRequest): Outcome<ModelResponse, JarvisError.Provider> {
                callCount++
                return if (callCount == 1) {
                    Outcome.Success(
                        ModelResponse.ToolCallRequest(
                            callId = "call_unknown",
                            toolName = "non_existent_tool",
                            rawArguments = "{}"
                        )
                    )
                } else {
                    val lastMsg = request.messages.last() as com.jarvis.core.model.SessionMessage.ToolResult
                    assertTrue(lastMsg.isError)
                    assertTrue(lastMsg.output.contains("is not registered"))
                    Outcome.Success(ModelResponse.FinalText("Tool is unavailable."))
                }
            }
        }

        val engine = JarvisEngine(
            modelProvider = fakeProvider,
            capabilityRegistry = registry,
            sessionContext = context
        )

        val result = engine.processTextInput("Run unknown tool", speakOutput = false)

        assertTrue(result is Outcome.Success)
        assertEquals("Tool is unavailable.", (result as Outcome.Success).data)
    }
}
