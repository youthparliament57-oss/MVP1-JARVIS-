package com.jarvis.core.capability

import com.jarvis.core.error.JarvisError
import com.jarvis.core.model.Outcome

/**
 * Registry managing discovery, resolution, and safe execution of JARVIS capabilities.
 */
class CapabilityRegistry {

    private val capabilities = mutableMapOf<String, Capability<*>>()

    fun register(capability: Capability<*>) {
        require(!capabilities.containsKey(capability.name)) {
            "Capability with name '${capability.name}' is already registered."
        }
        capabilities[capability.name] = capability
    }

    fun getCapability(name: String): Capability<*>? {
        return capabilities[name]
    }

    fun getAllCapabilities(): List<Capability<*>> {
        return capabilities.values.toList()
    }

    /**
     * Executes a capability safely by name with raw JSON arguments.
     */
    suspend fun executeCapability(
        name: String,
        rawJsonArgs: String
    ): Outcome<CapabilityResult, JarvisError.Capability> {
        val capability = capabilities[name]
            ?: return Outcome.Failure(JarvisError.Capability.UnknownCapability(name))

        return executeTyped(capability, rawJsonArgs)
    }

    private suspend fun <T : Any> executeTyped(
        capability: Capability<T>,
        rawJsonArgs: String
    ): Outcome<CapabilityResult, JarvisError.Capability> {
        val parsedInput = capability.parseInput(rawJsonArgs)
        return when (parsedInput) {
            is Outcome.Failure -> Outcome.Failure(parsedInput.error)
            is Outcome.Success -> capability.execute(parsedInput.data)
        }
    }
}
