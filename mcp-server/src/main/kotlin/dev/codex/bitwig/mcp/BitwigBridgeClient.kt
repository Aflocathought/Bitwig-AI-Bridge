package dev.codex.bitwig.mcp

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.Closeable
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicLong

class BitwigBridgeClient(
    private val host: String = DEFAULT_HOST,
    private val port: Int = DEFAULT_PORT,
    private val connectTimeoutMs: Int = DEFAULT_CONNECT_TIMEOUT_MS,
    private val readTimeoutMs: Int = DEFAULT_READ_TIMEOUT_MS,
) : Closeable {
    private val gson = Gson()
    private val requestIds = AtomicLong()

    private var socket: Socket? = null
    private var input: BufferedReader? = null
    private var output: DataOutputStream? = null

    @Synchronized
    fun call(method: String, params: JsonObject? = null): JsonObject {
        var lastFailure: IOException? = null

        repeat(MAX_ATTEMPTS) {
            try {
                return callOnce(method, params)
            } catch (error: IOException) {
                lastFailure = error
                closeConnection()
            }
        }

        throw BitwigBridgeException(
            "Unable to call Bitwig AI Bridge at $host:$port",
            lastFailure,
        )
    }

    private fun callOnce(method: String, params: JsonObject?): JsonObject {
        ensureConnected()

        val id = "mcp-${requestIds.incrementAndGet()}"
        val request = JsonObject().apply {
            addProperty("id", id)
            addProperty("method", method)
            if (params != null) add("params", params)
        }
        val payload = gson.toJson(request).toByteArray(StandardCharsets.UTF_8)

        output!!.apply {
            writeInt(payload.size)
            write(payload)
            flush()
        }

        val response = readObject("response")
        val responseId = response.get("id")
        if (responseId == null || responseId.asString != id) {
            throw IOException("Bitwig returned a response with an unexpected id")
        }

        if (response.get("ok")?.asBoolean != true) {
            val message = response.getAsJsonObject("error")?.get("message")?.asString
                ?: "Bitwig bridge returned an error"
            throw BitwigBridgeException(message)
        }

        return response.getAsJsonObject("result")
            ?: throw IOException("Bitwig response did not contain a result object")
    }

    private fun ensureConnected() {
        if (socket?.isConnected == true && socket?.isClosed == false) return

        val newSocket = Socket()
        try {
            newSocket.connect(InetSocketAddress(host, port), connectTimeoutMs)
            newSocket.soTimeout = readTimeoutMs

            socket = newSocket
            input = BufferedReader(
                InputStreamReader(BufferedInputStream(newSocket.getInputStream()), StandardCharsets.UTF_8),
            )
            output = DataOutputStream(BufferedOutputStream(newSocket.getOutputStream()))

            val ready = readObject("ready event")
            if (ready.get("event")?.asString != "ready") {
                throw IOException("Bitwig did not send the expected ready event")
            }
        } catch (error: Throwable) {
            closeConnection()
            if (error is IOException) throw error
            throw IOException("Could not initialize the Bitwig bridge connection", error)
        }
    }

    private fun readObject(description: String): JsonObject {
        val line = input?.readLine() ?: throw IOException("Bitwig closed the connection")
        return try {
            val element = JsonParser.parseString(line)
            if (!element.isJsonObject) throw IOException("Bitwig $description was not a JSON object")
            element.asJsonObject
        } catch (error: IOException) {
            throw error
        } catch (error: Exception) {
            throw IOException("Could not parse Bitwig $description", error)
        }
    }

    @Synchronized
    override fun close() {
        closeConnection()
    }

    private fun closeConnection() {
        try {
            socket?.close()
        } catch (_: IOException) {
            // The connection is already unusable; there is nothing else to recover here.
        } finally {
            socket = null
            input = null
            output = null
        }
    }

    companion object {
        const val DEFAULT_HOST = "::1"
        const val DEFAULT_PORT = 32_123
        const val DEFAULT_CONNECT_TIMEOUT_MS = 2_000
        const val DEFAULT_READ_TIMEOUT_MS = 5_000
        private const val MAX_ATTEMPTS = 2

        fun fromEnvironment(environment: Map<String, String> = System.getenv()): BitwigBridgeClient {
            val host = environment["BITWIG_AI_BRIDGE_HOST"] ?: DEFAULT_HOST
            val port = environment["BITWIG_AI_BRIDGE_PORT"]?.toIntOrNull() ?: DEFAULT_PORT
            return BitwigBridgeClient(host = host, port = port)
        }
    }
}

class BitwigBridgeException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)
