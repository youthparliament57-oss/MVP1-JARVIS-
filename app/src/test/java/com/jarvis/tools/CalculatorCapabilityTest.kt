package com.jarvis.tools

import com.jarvis.core.error.JarvisError
import com.jarvis.core.model.Outcome
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorCapabilityTest {

    private val calculator = CalculatorCapability()

    @Test
    fun `test valid addition`() = runBlocking {
        val input = calculator.parseInput("""{"operation":"add","a":12.5,"b":7.5}""")
        assertTrue(input is Outcome.Success)

        val result = calculator.execute((input as Outcome.Success).data)
        assertTrue(result is Outcome.Success)
        assertEquals("20", (result as Outcome.Success).data.output)
    }

    @Test
    fun `test valid subtraction`() = runBlocking {
        val input = calculator.parseInput("""{"operation":"subtract","a":50.0,"b":20.0}""")
        val result = calculator.execute((input as Outcome.Success).data)
        assertEquals("30", (result as Outcome.Success).data.output)
    }

    @Test
    fun `test valid multiplication`() = runBlocking {
        val input = calculator.parseInput("""{"operation":"multiply","a":6.0,"b":7.0}""")
        val result = calculator.execute((input as Outcome.Success).data)
        assertEquals("42", (result as Outcome.Success).data.output)
    }

    @Test
    fun `test valid division`() = runBlocking {
        val input = calculator.parseInput("""{"operation":"divide","a":15.0,"b":3.0}""")
        val result = calculator.execute((input as Outcome.Success).data)
        assertEquals("5", (result as Outcome.Success).data.output)
    }

    @Test
    fun `test division by zero fails gracefully`() = runBlocking {
        val input = calculator.parseInput("""{"operation":"divide","a":10.0,"b":0.0}""")
        val result = calculator.execute((input as Outcome.Success).data)
        if (result is Outcome.Failure) {
            assertTrue(result.error is JarvisError.Capability.ExecutionFailed)
        } else {
            org.junit.Assert.fail("Expected Failure outcome")
        }
    }

    @Test
    fun `test invalid operation fails in parseInput`() {
        val input = calculator.parseInput("""{"operation":"invalid_op","a":1.0,"b":2.0}""")
        if (input is Outcome.Failure) {
            assertTrue(input.error is JarvisError.Capability.InvalidArguments)
        } else {
            org.junit.Assert.fail("Expected Failure outcome")
        }
    }
}
