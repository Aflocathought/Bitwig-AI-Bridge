package dev.codex.bitwig.mcp

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.DataInputStream
import java.io.OutputStreamWriter
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BitwigBridgeClientTest {
    @Test
    fun `uses framing forwards params and reuses one connection`() {
        val requests = ConcurrentLinkedQueue<JsonObject>()
        val failure = AtomicReference<Throwable?>()
        val finished = CountDownLatch(1)
        val server = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))

        thread(name = "fake-bitwig", isDaemon = true) {
            try {
                server.accept().use { connection ->
                    val input = DataInputStream(connection.getInputStream())
                    val writer = OutputStreamWriter(connection.getOutputStream(), StandardCharsets.UTF_8)
                    writer.write("""{"event":"ready","version":"test","port":${server.localPort}}""" + "\n")
                    writer.flush()
                    repeat(2) { index ->
                        val length = input.readInt()
                        val payload = input.readNBytes(length)
                        assertEquals(length, payload.size)
                        assertTrue(payload.none { it == '\n'.code.toByte() })
                        val request = JsonParser.parseString(payload.toString(StandardCharsets.UTF_8)).asJsonObject
                        requests += request.deepCopy()
                        val id = request.get("id").asString
                        val result = if (index == 0) """{"service":"bitwig-ai-bridge"}""" else """{"accepted":true,"bpm":128.5}"""
                        writer.write("""{"id":"$id","ok":true,"result":$result}""" + "\n")
                        writer.flush()
                    }
                }
            } catch (error: Throwable) {
                failure.set(error)
            } finally {
                server.close()
                finished.countDown()
            }
        }

        BitwigBridgeClient("127.0.0.1", server.localPort, 1_000, 1_000).use { client ->
            assertEquals("bitwig-ai-bridge", client.call("ping").get("service").asString)
            val params = JsonObject().apply { addProperty("bpm", 128.5) }
            assertTrue(client.call("transport_set_tempo", params).get("accepted").asBoolean)
        }

        assertTrue(finished.await(2, TimeUnit.SECONDS))
        assertNull(failure.get())
        val captured = requests.toList()
        assertEquals(listOf("ping", "transport_set_tempo"), captured.map { it.get("method").asString })
        assertEquals(128.5, captured[1].getAsJsonObject("params").get("bpm").asDouble)
    }
}
