package com.jarvis.core.error

/**
 * Domain error hierarchy representing explicit operational failures.
 * No raw exceptions are used as control flow.
 */
sealed class JarvisError {

    sealed class Capability : JarvisError() {
        data class InvalidArguments(val details: String) : Capability()
        data class ExecutionFailed(val reason: String) : Capability()
        data class Timeout(val durationMs: Long) : Capability()
        object PermissionDenied : Capability()
        data class UnknownCapability(val name: String) : Capability()
    }

    sealed class Provider : JarvisError() {
        object NetworkFailure : Provider()
        object Unauthorized : Provider()
        data class RateLimited(val retryAfterMs: Long) : Provider()
        data class ApiError(val code: Int, val message: String) : Provider()
        data class MalformedResponse(val details: String) : Provider()
        data class Timeout(val durationMs: Long) : Provider()
    }

    sealed class Speech : JarvisError() {
        object PermissionMissing : Speech()
        object NoSpeechDetected : Speech()
        data class EngineError(val code: Int, val message: String) : Speech()
        object SpeechUnavailable : Speech()
    }

    sealed class Engine : JarvisError() {
        data class IterationLimitExceeded(val maxIterations: Int) : Engine()
        data class SystemError(val message: String) : Engine()
    }
}
