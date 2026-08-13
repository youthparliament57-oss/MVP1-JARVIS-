package com.jarvis.memory

import com.jarvis.core.memory.InMemorySessionContext
import com.jarvis.core.model.SessionMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SessionContextTest {

    private lateinit var sessionContext: InMemorySessionContext

    @Before
    fun setUp() {
        sessionContext = InMemorySessionContext()
    }

    @Test
    fun `test message appending order`() {
        sessionContext.appendUserMessage("User query")
        sessionContext.appendToolCall("c1", "calc", "{}")
        sessionContext.appendToolResult("c1", "calc", "10", false)
        sessionContext.appendModelResponse("Final answer", "int_123")

        val history = sessionContext.getHistory()
        assertEquals(4, history.size)
        assertTrue(history[0] is SessionMessage.User)
        assertTrue(history[1] is SessionMessage.ToolCall)
        assertTrue(history[2] is SessionMessage.ToolResult)
        assertTrue(history[3] is SessionMessage.Model)
        assertEquals("int_123", sessionContext.getLastInteractionId())
    }

    @Test
    fun `test clear history`() {
        sessionContext.appendUserMessage("Hello")
        sessionContext.appendModelResponse("Hi")
        assertEquals(2, sessionContext.getHistory().size)

        sessionContext.clear()
        assertEquals(0, sessionContext.getHistory().size)
        assertEquals(null, sessionContext.getLastInteractionId())
    }
}
