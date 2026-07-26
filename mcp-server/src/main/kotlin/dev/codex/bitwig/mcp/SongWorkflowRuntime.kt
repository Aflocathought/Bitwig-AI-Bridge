package dev.codex.bitwig.mcp

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

internal data class CapturedSongWorkflowSnapshots(
    val snapshots: SongWorkflowSnapshots,
    val captureAttempts: Int,
)

internal fun captureSongWorkflowSnapshots(
    callBridge: (String, JsonObject?) -> JsonObject,
    maximumAttempts: Int = 3,
): CapturedSongWorkflowSnapshots {
    require(maximumAttempts in 1..10) { "maximumAttempts must be 1..10" }
    repeat(maximumAttempts) { attempt ->
        val before = callBridge("get_project", null)
        val transport = callBridge("get_transport", null)
        val groove = callBridge("get_groove", null)
        val selectedClips = callBridge("get_selected_clips", null)
        val after = callBridge("get_project", null)
        if (sameSongWorkflowFence(before, after)) {
            return CapturedSongWorkflowSnapshots(
                snapshots = SongWorkflowSnapshots(after, transport, groove, selectedClips),
                captureAttempts = attempt + 1,
            )
        }
    }
    throw IllegalStateException(
        "Project observers changed during $maximumAttempts consecutive Song Workflow snapshot captures; retry when stable",
    )
}

private fun sameSongWorkflowFence(before: JsonObject, after: JsonObject): Boolean =
    listOf(
        "projectObservationRevision",
        "projectChangeRevision",
        "projectName",
        "trackScrollPosition",
        "sceneScrollPosition",
        "totalTrackCount",
        "totalSceneCount",
    ).all { field -> before.get(field) == after.get(field) }

internal fun songWorkflowDigest(element: JsonElement): String {
    val canonical = buildString { appendCanonicalJson(element) }
    return MessageDigest.getInstance("SHA-256")
        .digest(canonical.toByteArray(StandardCharsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
}

private fun StringBuilder.appendCanonicalJson(element: JsonElement?) {
    when {
        element == null || element is JsonNull -> append("null")
        element.isJsonObject -> {
            append('{')
            element.asJsonObject.entrySet().sortedBy { it.key }.forEachIndexed { index, entry ->
                if (index > 0) append(',')
                append(Gson().toJson(entry.key))
                append(':')
                appendCanonicalJson(entry.value)
            }
            append('}')
        }
        element.isJsonArray -> {
            append('[')
            element.asJsonArray.forEachIndexed { index, child ->
                if (index > 0) append(',')
                appendCanonicalJson(child)
            }
            append(']')
        }
        else -> append(element.toString())
    }
}

internal class SongWorkflowActionDispatcher(
    private val callBridge: (String, JsonObject?) -> JsonObject,
    private val pluginCatalog: PluginCatalog,
    private val parameterSemanticCatalog: ParameterSemanticCatalog = ParameterSemanticCatalog.inMemory(),
) {
    fun dispatch(action: JsonObject): JsonObject {
        val tool = action.requiredRuntimeString("tool")
        val bridgeMethod = BRIDGE_METHODS[tool]
            ?: throw IllegalArgumentException("Song Workflow action tool '$tool' is not executable")
        val originalArguments = action.getAsJsonObject("arguments")
            ?: throw IllegalArgumentException("Song Workflow action '$tool' has no arguments object")
        val arguments = when (tool) {
            "bitwig_insert_device", "bitwig_insert_master_device" ->
                resolveCatalogDeviceIdentity(originalArguments, pluginCatalog).params
            "bitwig_set_device_direct_parameter", "bitwig_set_master_device_direct_parameter" ->
                resolveParameterSemanticIdentity(
                    originalArguments,
                    pluginCatalog,
                    parameterSemanticCatalog,
                    expectedDeviceNameField = "expectedDeviceName",
                ).params
            else -> originalArguments.deepCopy()
        }
        return JsonObject().apply {
            addProperty("tool", tool)
            addProperty("bridgeMethod", bridgeMethod)
            add("acceptedArguments", arguments.deepCopy())
            add("bridgeResult", callBridge(bridgeMethod, arguments))
        }
    }

    companion object {
        val BRIDGE_METHODS = linkedMapOf(
            "bitwig_set_track_page" to "track_set_page",
            "bitwig_set_scene_page" to "scene_set_page",
            "bitwig_transport_set_tempo" to "transport_set_tempo",
            "bitwig_set_transport" to "transport_set",
            "bitwig_set_automation_write" to "transport_set_automation_write",
            "bitwig_set_recording_quantization" to "transport_set_recording_quantization",
            "bitwig_set_project_cue" to "project_set_cue",
            "bitwig_clear_project_track_states" to "project_clear_track_states",
            "bitwig_set_groove" to "groove_set",
            "bitwig_rename_scene" to "scene_rename",
            "bitwig_set_scene_color" to "scene_set_color",
            "bitwig_create_scenes" to "scene_create",
            "bitwig_create_track" to "track_create",
            "bitwig_rename_track" to "track_rename",
            "bitwig_set_track_color" to "track_set_color",
            "bitwig_set_track_group_expanded" to "track_set_group_expanded",
            "bitwig_move_tracks_into_group" to "track_group",
            "bitwig_move_tracks_to_top_level" to "track_move_top_level",
            "bitwig_set_track_mixer" to "track_set_mixer",
            "bitwig_set_track_performance_routing" to "track_set_performance_routing",
            "bitwig_set_track_send" to "track_set_send",
            "bitwig_set_master_mixer" to "master_set_mixer",
            "bitwig_set_master_color" to "master_set_color",
            "bitwig_insert_device" to "device_insert",
            "bitwig_insert_master_device" to "master_device_insert",
            "bitwig_set_device_enabled" to "device_set_enabled",
            "bitwig_set_master_device_enabled" to "master_device_set_enabled",
            "bitwig_focus_device_parameters" to "device_focus_parameters",
            "bitwig_focus_master_device_parameters" to "master_device_focus_parameters",
            "bitwig_load_device_preset" to "device_load_preset",
            "bitwig_set_device_remote_control" to "device_set_remote_control",
            "bitwig_set_master_device_remote_control" to "master_device_set_remote_control",
            "bitwig_set_device_direct_parameter" to "device_set_direct_parameter",
            "bitwig_set_master_device_direct_parameter" to "master_device_set_direct_parameter",
            "bitwig_set_device_direct_parameter_page" to "device_set_direct_parameter_page",
            "bitwig_set_master_device_direct_parameter_page" to "master_device_set_direct_parameter_page",
            "bitwig_prepare_launcher_clip" to "launcher_prepare_clip",
            "bitwig_set_launcher_clip_properties" to "clip_set_launcher_properties",
            "bitwig_write_selected_launcher_clip_notes" to "launcher_clip_write_notes",
            "bitwig_write_note_clip" to "clip_write_notes",
        )
    }
}

private fun JsonObject.requiredRuntimeString(name: String): String {
    val value = get(name)
    if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isString || value.asString.isBlank()) {
        throw IllegalArgumentException("$name must be a non-blank string")
    }
    return value.asString
}

internal fun JsonArray.deepCopyObjects(): List<JsonObject> = mapIndexed { index, element ->
    if (!element.isJsonObject) throw IllegalArgumentException("actions[$index] must be an object")
    element.asJsonObject.deepCopy()
}
