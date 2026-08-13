package com.jarvis.core.capability

import com.jarvis.core.error.JarvisError
import com.jarvis.core.model.Outcome

/**
 * Structured capability result.
 */
data class CapabilityResult(
    val output: String,
    val metadata: Map<String, String> = emptyMap()
)

/**
 * Core contract for a JARVIS capability/tool.
 */
interface Capability<T : Any> {
    val name: String
    val description: String
    val inputSchema: CapabilitySchema
    val requiresConfirmation: Boolean

    /**
     * Parses and validates raw JSON arguments into a strongly typed parameter object [T].
     */
    fun parseInput(rawJson: String): Outcome<T, JarvisError.Capability.InvalidArguments>

    /**
     * Executes the capability with validated arguments.
     */
    suspend fun execute(input: T): Outcome<CapabilityResult, JarvisError.Capability>
}
