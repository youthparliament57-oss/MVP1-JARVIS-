package com.jarvis.core.engine

import com.jarvis.core.capability.CapabilityRegistry
import com.jarvis.core.capability.CapabilityResult
import com.jarvis.core.error.JarvisError
import com.jarvis.core.memory.SessionContext
import com.jarvis.core.model.ModelRequest
import com.jarvis.core.model.ModelResponse
import com.jarvis.core.model.Outcome
import com.jarvis.core.model.SessionMessage
import com.jarvis.core.ports.AudioInputPort
import com.jarvis.core.ports.AudioOutputPort
import com.jarvis.core.ports.ModelProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Core Orchestrator for J.A.R.V.I.S.
 * Manages the multi-turn agentic tool execution loop and state machine.
 */
class JarvisEngine(
    private val modelProvider: ModelProvider,
    private val capabilityRegistry: CapabilityRegistry,
    val sessionContext: SessionContext,
    private val audioInputPort: AudioInputPort? = null,
    private val audioOutputPort: AudioOutputPort? = null,
    private val maxToolIterations: Int = 5
) {

    private val _engineState = MutableStateFlow<EngineState>(EngineState.Idle)
    val engineState: StateFlow<EngineState> = _engineState.asStateFlow()

    private val _history = MutableStateFlow<List<SessionMessage>>(emptyList())
    val history: StateFlow<List<SessionMessage>> = _history.asStateFlow()

    init {
        updateHistory()
    }

    private fun updateHistory() {
        _history.value = sessionContext.getHistory()
    }

    /**
     * Executes the main execution loop for text input.
     */
    suspend fun processTextInput(
        input: String,
        speakOutput: Boolean = true
    ): Outcome<String, JarvisError> {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return Outcome.Failure(JarvisError.Capability.InvalidArguments("Input cannot be empty"))
        }

        sessionContext.appendUserMessage(trimmed)
        updateHistory()

        _engineState.value = EngineState.Thinking

        var iterations = 0

        while (iterations < maxToolIterations) {
            val request = ModelRequest(
                messages = sessionContext.getHistory(),
                availableCapabilities = capabilityRegistry.getAllCapabilities(),
                previousInteractionId = sessionContext.getLastInteractionId()
            )

            when (val modelOutcome = modelProvider.generateResponse(request)) {
                is Outcome.Failure -> {
                    val errorMessage = formatProviderError(modelOutcome.error)
                    _engineState.value = EngineState.Error(errorMessage)
                    return Outcome.Failure(modelOutcome.error)
                }

                is Outcome.Success -> {
                    when (val response = modelOutcome.data) {
                        is ModelResponse.FinalText -> {
                            sessionContext.appendModelResponse(response.text, response.interactionId)
                            updateHistory()

                            if (speakOutput && audioOutputPort != null) {
                                _engineState.value = EngineState.Speaking
                                audioOutputPort.speak(response.text)
                            }

                            _engineState.value = EngineState.Idle
                            return Outcome.Success(response.text)
                        }

                        is ModelResponse.ToolCallRequest -> {
                            if (response.interactionId != null) {
                                sessionContext.setLastInteractionId(response.interactionId)
                            }
                            iterations++
                            if (iterations > maxToolIterations) {
                                val limitError = JarvisError.Engine.IterationLimitExceeded(maxToolIterations)
                                val msg = "Execution halted: Tool iteration limit ($maxToolIterations) exceeded."
                                sessionContext.appendModelResponse(msg)
                                updateHistory()
                                _engineState.value = EngineState.Error(msg)
                                return Outcome.Failure(limitError)
                            }

                            sessionContext.appendToolCall(
                                callId = response.callId,
                                toolName = response.toolName,
                                rawArguments = response.rawArguments
                            )
                            updateHistory()

                            _engineState.value = EngineState.ExecutingTool(response.toolName)

                            val capabilityOutcome = capabilityRegistry.executeCapability(
                                name = response.toolName,
                                rawJsonArgs = response.rawArguments
                            )

                            val (toolOutput, isError) = when (capabilityOutcome) {
                                is Outcome.Success -> Pair(capabilityOutcome.data.output, false)
                                is Outcome.Failure -> Pair(formatCapabilityError(capabilityOutcome.error), true)
                            }

                            sessionContext.appendToolResult(
                                callId = response.callId,
                                toolName = response.toolName,
                                output = toolOutput,
                                isError = isError
                            )
                            updateHistory()

                            _engineState.value = EngineState.ProcessingToolResult(response.toolName)
                        }
                    }
                }
            }
        }

        val limitError = JarvisError.Engine.IterationLimitExceeded(maxToolIterations)
        _engineState.value = EngineState.Error("Tool execution loop exceeded maximum allowed steps.")
        return Outcome.Failure(limitError)
    }

    /**
     * Executes push-to-talk voice input via STT and feeds it into the execution loop.
     */
    suspend fun processVoiceInput(speakOutput: Boolean = true): Outcome<String, JarvisError> {
        val sttPort = audioInputPort ?: return Outcome.Failure(JarvisError.Speech.SpeechUnavailable)

        _engineState.value = EngineState.Listening
        when (val speechOutcome = sttPort.listenOnce()) {
            is Outcome.Failure -> {
                val msg = formatSpeechError(speechOutcome.error)
                _engineState.value = EngineState.Error(msg)
                return Outcome.Failure(speechOutcome.error)
            }
            is Outcome.Success -> {
                _engineState.value = EngineState.Transcribing
                return processTextInput(speechOutcome.data, speakOutput = speakOutput)
            }
        }
    }

    fun clearSession() {
        sessionContext.clear()
        _engineState.value = EngineState.Idle
        updateHistory()
    }

    private fun formatProviderError(error: JarvisError.Provider): String = when (error) {
        is JarvisError.Provider.NetworkFailure -> "Network failure. Please check connection."
        is JarvisError.Provider.Unauthorized -> "Authentication failed. Invalid API credentials."
        is JarvisError.Provider.RateLimited -> "Rate limit exceeded. Try again shortly."
        is JarvisError.Provider.ApiError -> "API Error (${error.code}): ${error.message}"
        is JarvisError.Provider.MalformedResponse -> "Malformed response from model: ${error.details}"
        is JarvisError.Provider.Timeout -> "Request timed out after ${error.durationMs}ms."
    }

    private fun formatCapabilityError(error: JarvisError.Capability): String = when (error) {
        is JarvisError.Capability.InvalidArguments -> "Error: Invalid arguments provided. ${error.details}"
        is JarvisError.Capability.ExecutionFailed -> "Error: Execution failed. ${error.reason}"
        is JarvisError.Capability.Timeout -> "Error: Tool execution timed out after ${error.durationMs}ms."
        is JarvisError.Capability.PermissionDenied -> "Error: Permission denied for tool execution."
        is JarvisError.Capability.UnknownCapability -> "Error: Capability '${error.name}' is not registered."
    }

    private fun formatSpeechError(error: JarvisError.Speech): String = when (error) {
        is JarvisError.Speech.PermissionMissing -> "Microphone permission required."
        is JarvisError.Speech.NoSpeechDetected -> "No speech detected. Please try again."
        is JarvisError.Speech.EngineError -> "Speech error (${error.code}): ${error.message}"
        is JarvisError.Speech.SpeechUnavailable -> "Speech recognition is unavailable on this device."
    }
}
