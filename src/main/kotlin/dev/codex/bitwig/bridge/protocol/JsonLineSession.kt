package dev.codex.bitwig.bridge.protocol

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

class JsonLineSession(
    private val handler: (String) -> String,
    private val sender: (ByteArray) -> Unit,
    private val maxRequestBytes: Int = 1_048_576,
) {
    private val buffer = ByteArrayOutputStream()
    private var discardingOversizedRequest = false

    /**
     * Handles one complete payload supplied by Bitwig's RemoteConnection.
     * Bitwig removes the four-byte length header before invoking the callback.
     */
    fun receiveMessage(data: ByteArray) {
        if (data.size > maxRequestBytes) {
            send(
                """{"id":null,"ok":false,"error":{"code":"request_too_large","message":"Request exceeds $maxRequestBytes bytes"}}""",
            )
            return
        }

        val message = data.toString(StandardCharsets.UTF_8).trimEnd('\r', '\n')
        if (message.isBlank()) return

        send(handler(message))
    }

    fun receive(data: ByteArray) {
        data.forEach { value ->
            when {
                value == NEWLINE -> finishLine()
                discardingOversizedRequest -> Unit
                buffer.size() >= maxRequestBytes -> rejectOversizedRequest()
                else -> buffer.write(value.toInt())
            }
        }
    }

    private fun finishLine() {
        if (discardingOversizedRequest) {
            discardingOversizedRequest = false
            buffer.reset()
            return
        }

        val line = buffer.toByteArray().toString(StandardCharsets.UTF_8).trimEnd('\r')
        buffer.reset()
        if (line.isBlank()) return

        send(handler(line))
    }

    private fun rejectOversizedRequest() {
        buffer.reset()
        discardingOversizedRequest = true
        send(
            """{"id":null,"ok":false,"error":{"code":"request_too_large","message":"Request exceeds $maxRequestBytes bytes"}}""",
        )
    }

    private fun send(response: String) {
        sender((response + "\n").toByteArray(StandardCharsets.UTF_8))
    }

    private companion object {
        const val NEWLINE: Byte = 0x0A
    }
}
