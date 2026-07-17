package dev.codex.bitwig.bridge.protocol

import java.nio.charset.StandardCharsets
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class JsonLineSessionTest {
    @Test
    fun `handles a complete Bitwig message without a trailing newline`() {
        val responses = mutableListOf<String>()
        val session = JsonLineSession(
            handler = { "reply:$it" },
            sender = { responses += it.toString(StandardCharsets.UTF_8) },
        )

        session.receiveMessage("{\"id\":1}".toByteArray())

        assertEquals(listOf("reply:{\"id\":1}\n"), responses)
    }

    @Test
    fun `handles split and coalesced json lines`() {
        val responses = mutableListOf<String>()
        val session = JsonLineSession(
            handler = { "reply:$it" },
            sender = { responses += it.toString(StandardCharsets.UTF_8) },
        )

        session.receive("{\"id\":".toByteArray())
        session.receive("1}\n{\"id\":2}\n".toByteArray())

        assertEquals(listOf("reply:{\"id\":1}\n", "reply:{\"id\":2}\n"), responses)
    }

    @Test
    fun `rejects oversized requests`() {
        val responses = mutableListOf<String>()
        val session = JsonLineSession(
            handler = { "unexpected" },
            sender = { responses += it.toString(StandardCharsets.UTF_8) },
            maxRequestBytes = 4,
        )

        session.receive("12345\n".toByteArray())

        assertEquals(1, responses.size)
        assertContains(responses.single(), "request_too_large")
    }
}
