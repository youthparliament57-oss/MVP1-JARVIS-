package com.jarvis.tools

import com.jarvis.core.model.Outcome
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemTimeCapabilityTest {

    private val systemTime = SystemTimeCapability()

    @Test
    fun `test execute returns system time string`() = runBlocking {
        val parseResult = systemTime.parseInput("{}")
        assertTrue(parseResult is Outcome.Success)

        val result = systemTime.execute((parseResult as Outcome.Success).data)
        assertTrue(result is Outcome.Success)

        val output = (result as Outcome.Success).data.output
        assertTrue(output.contains("Current System Time:"))
        assertTrue(output.contains("TimeZone:"))
    }
}
