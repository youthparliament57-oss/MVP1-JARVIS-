package com.jarvis.tools

import com.jarvis.core.capability.Capability
import com.jarvis.core.capability.CapabilityProperty
import com.jarvis.core.capability.CapabilityResult
import com.jarvis.core.capability.CapabilitySchema
import com.jarvis.core.error.JarvisError
import com.jarvis.core.model.Outcome
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.pow

@Serializable
data class CalculatorInput(
    val operation: String, // "add", "subtract", "multiply", "divide", "power", "modulus"
    val a: Double,
    val b: Double
)

/**
 * Concrete capability performing local arithmetic calculations with parameter validation.
 */
class CalculatorCapability : Capability<CalculatorInput> {

    override val name: String = "calculator"
    override val description: String = "Performs mathematical arithmetic calculations locally (addition, subtraction, multiplication, division, power, modulus)."
    override val requiresConfirmation: Boolean = false

    override val inputSchema: CapabilitySchema = CapabilitySchema(
        type = "OBJECT",
        properties = mapOf(
            "operation" to CapabilityProperty(
                type = "STRING",
                description = "The arithmetic operation: 'add', 'subtract', 'multiply', 'divide', 'power', or 'modulus'",
                enumValues = listOf("add", "subtract", "multiply", "divide", "power", "modulus")
            ),
            "a" to CapabilityProperty(
                type = "NUMBER",
                description = "The first operand"
            ),
            "b" to CapabilityProperty(
                type = "NUMBER",
                description = "The second operand"
            )
        ),
        required = listOf("operation", "a", "b")
    )

    private val json = Json { ignoreUnknownKeys = true }

    override fun parseInput(rawJson: String): Outcome<CalculatorInput, JarvisError.Capability.InvalidArguments> {
        return try {
            val input = json.decodeFromString<CalculatorInput>(rawJson)
            val validOps = setOf("add", "subtract", "multiply", "divide", "power", "modulus")
            if (input.operation.lowercase() !in validOps) {
                Outcome.Failure(JarvisError.Capability.InvalidArguments("Unsupported operation '${input.operation}'. Supported: $validOps"))
            } else {
                Outcome.Success(input)
            }
        } catch (e: Exception) {
            Outcome.Failure(JarvisError.Capability.InvalidArguments("Failed to parse calculation arguments: ${e.message}"))
        }
    }

    override suspend fun execute(input: CalculatorInput): Outcome<CapabilityResult, JarvisError.Capability> {
        val op = input.operation.lowercase()
        return when (op) {
            "add" -> Outcome.Success(CapabilityResult(formatResult(input.a + input.b)))
            "subtract" -> Outcome.Success(CapabilityResult(formatResult(input.a - input.b)))
            "multiply" -> Outcome.Success(CapabilityResult(formatResult(input.a * input.b)))
            "divide" -> {
                if (input.b == 0.0) {
                    Outcome.Failure(JarvisError.Capability.ExecutionFailed("Division by zero is undefined."))
                } else {
                    Outcome.Success(CapabilityResult(formatResult(input.a / input.b)))
                }
            }
            "power" -> Outcome.Success(CapabilityResult(formatResult(input.a.pow(input.b))))
            "modulus" -> {
                if (input.b == 0.0) {
                    Outcome.Failure(JarvisError.Capability.ExecutionFailed("Modulus by zero is undefined."))
                } else {
                    Outcome.Success(CapabilityResult(formatResult(input.a % input.b)))
                }
            }
            else -> Outcome.Failure(JarvisError.Capability.InvalidArguments("Unknown operation: $op"))
        }
    }

    private fun formatResult(value: Double): String {
        return if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            value.toString()
        }
    }
}
