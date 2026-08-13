package com.jarvis.tools

import com.jarvis.core.capability.Capability
import com.jarvis.core.capability.CapabilityProperty
import com.jarvis.core.capability.CapabilityResult
import com.jarvis.core.capability.CapabilitySchema
import com.jarvis.core.error.JarvisError
import com.jarvis.core.model.Outcome
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Serializable
class SystemTimeInput

/**
 * Concrete capability acquiring real device system time, date, and timezone.
 */
class SystemTimeCapability : Capability<SystemTimeInput> {

    override val name: String = "get_system_time"
    override val description: String = "Acquires the current device local time, date, day of week, and timezone."
    override val requiresConfirmation: Boolean = false

    override val inputSchema: CapabilitySchema = CapabilitySchema(
        type = "OBJECT",
        properties = emptyMap(),
        required = emptyList()
    )

    private val json = Json { ignoreUnknownKeys = true }

    override fun parseInput(rawJson: String): Outcome<SystemTimeInput, JarvisError.Capability.InvalidArguments> {
        return try {
            Outcome.Success(SystemTimeInput())
        } catch (e: Exception) {
            Outcome.Failure(JarvisError.Capability.InvalidArguments("Invalid system time arguments"))
        }
    }

    override suspend fun execute(input: SystemTimeInput): Outcome<CapabilityResult, JarvisError.Capability> {
        return try {
            val now = Date()
            val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss (EEEE)", Locale.US)
            val tzFormat = SimpleDateFormat("z (Z)", Locale.US)
            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US)

            val formattedTime = timeFormat.format(now)
            val formattedTz = tzFormat.format(now)
            val formattedIso = isoFormat.format(now)

            val output = "Current System Time: $formattedTime | TimeZone: $formattedTz | ISO: $formattedIso"
            Outcome.Success(CapabilityResult(output))
        } catch (e: Exception) {
            Outcome.Failure(JarvisError.Capability.ExecutionFailed("Failed to retrieve system time: ${e.message}"))
        }
    }
}
