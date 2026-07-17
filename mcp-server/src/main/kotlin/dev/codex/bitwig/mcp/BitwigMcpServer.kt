package dev.codex.bitwig.mcp

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import io.modelcontextprotocol.json.McpJsonDefaults
import io.modelcontextprotocol.server.McpServer
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider
import io.modelcontextprotocol.spec.McpSchema.CallToolResult
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities
import io.modelcontextprotocol.spec.McpSchema.Tool
import io.modelcontextprotocol.spec.McpSchema.ToolAnnotations

private const val SERVER_NAME = "bitwig-ai-bridge"
private const val SERVER_VERSION = "0.4.0"

fun main() {
    val bridge = BitwigBridgeClient.fromEnvironment()
    val transport = StdioServerTransportProvider(McpJsonDefaults.getMapper())
    val server = McpServer.sync(transport)
        .serverInfo(SERVER_NAME, SERVER_VERSION)
        .instructions("Inspect Bitwig tracks, instruments, presets, and Launcher patterns; target Launcher clips; control transport; and batch-write MIDI notes.")
        .capabilities(ServerCapabilities.builder().tools(false).build())
        .tools(bitwigTools(bridge))
        .build()

    Runtime.getRuntime().addShutdownHook(Thread({
        bridge.close()
        server.closeGracefully()
    }, "bitwig-mcp-shutdown"))
}

internal fun bitwigTools(bridge: BitwigBridgeClient): List<SyncToolSpecification> = listOf(
    bridgeTool(
        name = "bitwig_ping",
        description = "Check whether Bitwig Studio and the AI Bridge extension are reachable.",
        method = "ping",
        bridge = bridge,
    ),
    bridgeTool(
        name = "bitwig_capabilities",
        description = "List the methods and safety limits exposed by the Bitwig AI Bridge extension.",
        method = "capabilities",
        bridge = bridge,
    ),
    bridgeTool(
        name = "bitwig_get_transport",
        description = "Read Bitwig transport state: playing, recording, tempo in BPM, and play position in beats.",
        method = "get_transport",
        bridge = bridge,
    ),
    bridgeTool(
        name = "bitwig_get_project_tracks",
        description = "List observed Bitwig tracks with track type, MIDI-note capability, primary device and preset, and content-bearing Clip Launcher patterns. Arranger clips cannot be enumerated by the Bitwig API.",
        method = "get_project_tracks",
        bridge = bridge,
    ),
    bridgeTool(
        name = "bitwig_get_selected_clips",
        description = "Check whether a launcher clip or arranger clip is writable and report the selected Launcher track/scene coordinates when observed.",
        method = "get_selected_clips",
        bridge = bridge,
    ),
    bridgeTool(
        name = "bitwig_prepare_launcher_clip",
        description = "Programmatically select a Launcher clip by zero-based trackIndex and sceneIndex so later note writes need no manual selection. Optionally create an empty clip in that exact slot. After calling, poll bitwig_get_selected_clips until launcherExists is true and coordinates match.",
        method = "launcher_prepare_clip",
        bridge = bridge,
        inputSchema = prepareLauncherClipInputSchema(),
        readOnly = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_transport_play",
        description = "Start Bitwig transport playback from the current play position.",
        method = "transport_play",
        bridge = bridge,
        readOnly = false,
    ),
    bridgeTool(
        name = "bitwig_transport_stop",
        description = "Stop Bitwig transport playback without changing project content.",
        method = "transport_stop",
        bridge = bridge,
        readOnly = false,
    ),
    bridgeTool(
        name = "bitwig_transport_set_tempo",
        description = "Set the Bitwig project tempo in BPM. Accepted range: 20 to 666 BPM.",
        method = "transport_set_tempo",
        bridge = bridge,
        inputSchema = numberInputSchema("bpm", "Target tempo in beats per minute.", 20.0, 666.0),
        readOnly = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_transport_set_position",
        description = "Move the Bitwig transport play position to a non-negative beat position.",
        method = "transport_set_position",
        bridge = bridge,
        inputSchema = numberInputSchema(
            "positionBeats",
            "Absolute play position measured in beats from project start.",
            0.0,
        ),
        readOnly = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_write_note_clip",
        description = "Batch-write MIDI notes to the selected launcher or arranger clip. Each compact note tuple is [startBeat, pitch, durationBeats, velocity?, channel?]; omitted velocity and channel use request defaults. startBeat must align to stepSizeBeats.",
        method = "clip_write_notes",
        bridge = bridge,
        inputSchema = noteClipInputSchema(),
        readOnly = false,
        destructive = true,
        forwardArguments = true,
    ),
)

private fun bridgeTool(
    name: String,
    description: String,
    method: String,
    bridge: BitwigBridgeClient,
    inputSchema: Map<String, Any> = emptyObjectSchema(),
    readOnly: Boolean = true,
    destructive: Boolean = false,
    forwardArguments: Boolean = false,
): SyncToolSpecification {
    val tool = Tool.builder(name, inputSchema)
        .description(description)
        .annotations(ToolAnnotations.builder()
            .readOnlyHint(readOnly)
            .destructiveHint(destructive)
            .idempotentHint(true)
            .openWorldHint(false)
            .build())
        .build()

    return SyncToolSpecification.builder()
        .tool(tool)
        .callHandler { _, request ->
            val params = if (forwardArguments) Gson().toJsonTree(request.arguments()).asJsonObject else null
            callBridgeTool(bridge, method, params)
        }
        .build()
}

private fun callBridgeTool(
    bridge: BitwigBridgeClient,
    method: String,
    params: JsonObject? = null,
): CallToolResult = try {
    val result = bridge.call(method, params)
    CallToolResult.builder()
        .addTextContent(Gson().toJson(result))
        .structuredContent(result.toStructuredMap())
        .build()
} catch (error: Exception) {
    CallToolResult.builder()
        .addTextContent("Bitwig AI Bridge error: ${error.message ?: error.javaClass.simpleName}")
        .isError(true)
        .build()
}

private fun emptyObjectSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to emptyMap<String, Any>(),
    "additionalProperties" to false,
)

private fun numberInputSchema(
    name: String,
    description: String,
    minimum: Double,
    maximum: Double? = null,
): Map<String, Any> {
    val numberSchema = linkedMapOf<String, Any>(
        "type" to "number",
        "description" to description,
        "minimum" to minimum,
    )
    if (maximum != null) numberSchema["maximum"] = maximum
    return mapOf(
        "type" to "object",
        "properties" to mapOf(name to numberSchema),
        "required" to listOf(name),
        "additionalProperties" to false,
    )
}

private fun prepareLauncherClipInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "trackIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 63,
            "description" to "Zero-based index returned by bitwig_get_project_tracks.",
        ),
        "sceneIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 127,
            "description" to "Zero-based Clip Launcher scene index.",
        ),
        "createIfMissing" to mapOf(
            "type" to "boolean",
            "default" to false,
            "description" to "Create an empty clip when the exact slot has no content.",
        ),
        "clipLengthBeats" to mapOf(
            "type" to "integer",
            "minimum" to 1,
            "maximum" to 1_024,
            "default" to 4,
            "description" to "Length of a newly created clip in beats; ignored for an existing clip.",
        ),
    ),
    "required" to listOf("trackIndex", "sceneIndex"),
    "additionalProperties" to false,
)

private fun noteClipInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "target" to mapOf(
            "type" to "string",
            "enum" to listOf("launcher", "arranger"),
            "description" to "Which currently selected clip cursor to write.",
        ),
        "stepSizeBeats" to mapOf(
            "type" to "number",
            "minimum" to 1.0 / 960.0,
            "maximum" to 16.0,
            "description" to "Beat duration represented by one note-grid step; 0.25 means sixteenth notes.",
        ),
        "replaceExisting" to mapOf(
            "type" to "boolean",
            "default" to false,
            "description" to "Clear all notes in the accessible clip grid before writing.",
        ),
        "defaultVelocity" to mapOf(
            "type" to "integer",
            "minimum" to 1,
            "maximum" to 127,
            "default" to 100,
        ),
        "defaultChannel" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 15,
            "default" to 0,
        ),
        "notes" to mapOf(
            "type" to "array",
            "minItems" to 1,
            "maxItems" to 2_048,
            "description" to "Compact tuples: [startBeat, MIDI pitch 0-127, durationBeats, optional velocity 1-127, optional channel 0-15].",
            "items" to mapOf(
                "type" to "array",
                "minItems" to 3,
                "maxItems" to 5,
                "items" to mapOf("type" to "number"),
            ),
        ),
    ),
    "required" to listOf("target", "stepSizeBeats", "notes"),
    "additionalProperties" to false,
)

private fun JsonObject.toStructuredMap(): Map<String, Any?> {
    val type = object : TypeToken<Map<String, Any?>>() {}.type
    return Gson().fromJson(this, type)
}
