package dev.codex.bitwig.bridge.protocol

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import kotlin.math.abs
import kotlin.math.round

class CommandRouter(
    private val transportSnapshot: () -> TransportSnapshot,
    private val boundPort: () -> Int = { 0 },
    private val transportCommands: TransportCommands = UnavailableTransportCommands,
    private val clipSelectionSnapshot: () -> ClipSelectionSnapshot = { ClipSelectionSnapshot() },
    private val clipCommands: ClipCommands = UnavailableClipCommands,
    private val projectSnapshot: () -> ProjectSnapshot = { ProjectSnapshot() },
    private val projectCommands: ProjectCommands = UnavailableProjectCommands,
) {
    private val gson = Gson()

    fun handle(line: String): String {
        var id: JsonElement? = null
        return try {
            val parsed = JsonParser.parseString(line)
            if (!parsed.isJsonObject) return failure(null, "invalid_request", "Request must be a JSON object")

            val request = parsed.asJsonObject
            id = request.get("id")
            val methodElement = request.get("method")
            if (methodElement == null || !methodElement.isJsonPrimitive || !methodElement.asJsonPrimitive.isString) {
                return failure(id, "invalid_request", "method must be a string")
            }

            when (methodElement.asString) {
                "ping" -> success(id, pingResult())
                "get_transport" -> success(id, transportResult())
                "get_selected_clips" -> success(id, selectedClipsResult())
                "get_project_tracks" -> success(id, projectTracksResult())
                "capabilities" -> success(id, capabilitiesResult())
                "transport_play" -> success(id, runAction("transport_play") { transportCommands.play() })
                "transport_stop" -> success(id, runAction("transport_stop") { transportCommands.stop() })
                "transport_set_tempo" -> success(id, setTempo(request.params()))
                "transport_set_position" -> success(id, setPosition(request.params()))
                "launcher_prepare_clip" -> success(id, prepareLauncherClip(request.params()))
                "clip_write_notes" -> success(id, writeNotes(request.params()))
                else -> failure(id, "method_not_found", "Unknown method: ${methodElement.asString}")
            }
        } catch (error: InvalidParamsException) {
            failure(id, "invalid_params", error.message ?: "Invalid parameters")
        } catch (error: InvalidStateException) {
            failure(id, "invalid_state", error.message ?: "Invalid Bitwig state")
        } catch (error: JsonParseException) {
            failure(id, "invalid_request", error.message ?: "Invalid JSON")
        } catch (error: Exception) {
            failure(id, "bridge_error", error.message ?: error.javaClass.simpleName)
        }
    }

    private fun pingResult() = JsonObject().apply {
        addProperty("service", "bitwig-ai-bridge")
        addProperty("version", "0.5.0")
        addProperty("apiVersion", 25)
    }

    private fun transportResult(): JsonObject {
        val snapshot = transportSnapshot()
        return JsonObject().apply {
            addProperty("playing", snapshot.playing)
            addProperty("recording", snapshot.recording)
            addProperty("tempo", snapshot.tempo)
            addProperty("positionBeats", snapshot.positionBeats)
        }
    }

    private fun selectedClipsResult(): JsonObject {
        val snapshot = clipSelectionSnapshot()
        return JsonObject().apply {
            addProperty("launcherExists", snapshot.launcherExists)
            addProperty("arrangerExists", snapshot.arrangerExists)
            addNullableInt("launcherTrackIndex", snapshot.launcherTrackIndex)
            addNullableInt("launcherSceneIndex", snapshot.launcherSceneIndex)
        }
    }

    private fun projectTracksResult(): JsonObject = gson.toJsonTree(projectSnapshot()).asJsonObject

    private fun setTempo(params: JsonObject): JsonObject {
        val bpm = params.requiredFiniteNumber("bpm")
        if (bpm !in MIN_TEMPO_BPM..MAX_TEMPO_BPM) {
            throw InvalidParamsException("bpm must be between $MIN_TEMPO_BPM and $MAX_TEMPO_BPM")
        }
        transportCommands.setTempo(bpm)
        return actionResult("transport_set_tempo").apply { addProperty("bpm", bpm) }
    }

    private fun setPosition(params: JsonObject): JsonObject {
        val positionBeats = params.requiredFiniteNumber("positionBeats")
        if (positionBeats < 0.0) throw InvalidParamsException("positionBeats must be non-negative")
        transportCommands.setPosition(positionBeats)
        return actionResult("transport_set_position").apply { addProperty("positionBeats", positionBeats) }
    }

    private fun prepareLauncherClip(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val sceneIndex = params.requiredInteger("sceneIndex")
        val createIfMissing = params.optionalBoolean("createIfMissing", false)
        val clipLengthBeats = params.optionalInteger("clipLengthBeats", DEFAULT_CLIP_LENGTH_BEATS)
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        requireInRange(clipLengthBeats, 1, MAX_CLIP_LENGTH_BEATS, "clipLengthBeats")

        val snapshot = projectSnapshot()
        if (!snapshot.ready) throw InvalidStateException("Project track inventory is not ready yet")
        val track = snapshot.tracks.firstOrNull { it.index == trackIndex }
            ?: throw InvalidStateException("Track $trackIndex is not available in the observed track window")
        if (!track.canHoldNoteData) {
            throw InvalidStateException("Track $trackIndex (${track.name}) cannot hold note data")
        }
        val hasContent = track.launcherPatterns.any { it.sceneIndex == sceneIndex }
        if (!hasContent && !createIfMissing) {
            throw InvalidStateException("Launcher slot $trackIndex:$sceneIndex is empty; set createIfMissing=true")
        }

        projectCommands.prepareLauncherClip(
            LauncherClipTargetRequest(trackIndex, sceneIndex, createIfMissing, clipLengthBeats),
        )
        return actionResult("launcher_prepare_clip").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("sceneIndex", sceneIndex)
            addProperty("created", !hasContent && createIfMissing)
            addProperty("selectionPending", true)
        }
    }

    private fun writeNotes(params: JsonObject): JsonObject {
        val target = when (params.requiredString("target").lowercase()) {
            "launcher" -> ClipTarget.LAUNCHER
            "arranger" -> ClipTarget.ARRANGER
            else -> throw InvalidParamsException("target must be launcher or arranger")
        }
        val stepSizeBeats = params.requiredFiniteNumber("stepSizeBeats")
        if (stepSizeBeats !in MIN_CLIP_STEP_SIZE_BEATS..MAX_CLIP_STEP_SIZE_BEATS) {
            throw InvalidParamsException(
                "stepSizeBeats must be between $MIN_CLIP_STEP_SIZE_BEATS and $MAX_CLIP_STEP_SIZE_BEATS",
            )
        }
        val replaceExisting = params.optionalBoolean("replaceExisting", false)
        val defaultVelocity = params.optionalInteger("defaultVelocity", DEFAULT_NOTE_VELOCITY)
        val defaultChannel = params.optionalInteger("defaultChannel", DEFAULT_MIDI_CHANNEL)
        requireInRange(defaultVelocity, 1, 127, "defaultVelocity")
        requireInRange(defaultChannel, 0, 15, "defaultChannel")

        val notesElement = params.get("notes") ?: throw InvalidParamsException("notes must be an array")
        if (!notesElement.isJsonArray) throw InvalidParamsException("notes must be an array")
        val notesArray = notesElement.asJsonArray
        if (notesArray.size() !in 1..MAX_NOTES_PER_WRITE) {
            throw InvalidParamsException("notes must contain between 1 and $MAX_NOTES_PER_WRITE entries")
        }
        val notes = notesArray.mapIndexed { index, element ->
            parseNoteTuple(index, element, stepSizeBeats, defaultVelocity, defaultChannel)
        }

        val selection = clipSelectionSnapshot()
        if (!selection.exists(target)) {
            throw InvalidStateException("No selected ${target.name.lowercase()} clip")
        }
        val writeRequest = ClipWriteRequest(target, stepSizeBeats, replaceExisting, notes)
        clipCommands.writeNotes(writeRequest)
        return actionResult("clip_write_notes").apply {
            addProperty("target", target.name.lowercase())
            addProperty("noteCount", notes.size)
            addProperty("stepSizeBeats", stepSizeBeats)
            addProperty("replaceExisting", replaceExisting)
        }
    }

    private fun parseNoteTuple(
        index: Int,
        element: JsonElement,
        stepSizeBeats: Double,
        defaultVelocity: Int,
        defaultChannel: Int,
    ): MidiNoteEvent {
        if (!element.isJsonArray) throw InvalidParamsException("notes[$index] must be an array")
        val tuple = element.asJsonArray
        if (tuple.size() !in 3..5) {
            throw InvalidParamsException("notes[$index] must be [startBeat, pitch, durationBeats, velocity?, channel?]")
        }
        val startBeat = tuple[0].finiteNumber("notes[$index][0]")
        val pitch = tuple[1].integer("notes[$index][1]")
        val durationBeats = tuple[2].finiteNumber("notes[$index][2]")
        val velocity = if (tuple.size() >= 4) tuple[3].integer("notes[$index][3]") else defaultVelocity
        val channel = if (tuple.size() >= 5) tuple[4].integer("notes[$index][4]") else defaultChannel

        if (startBeat < 0.0) throw InvalidParamsException("notes[$index] startBeat must be non-negative")
        if (durationBeats <= 0.0 || durationBeats > MAX_NOTE_DURATION_BEATS) {
            throw InvalidParamsException("notes[$index] durationBeats must be greater than 0 and at most $MAX_NOTE_DURATION_BEATS")
        }
        requireInRange(pitch, 0, 127, "notes[$index] pitch")
        requireInRange(velocity, 1, 127, "notes[$index] velocity")
        requireInRange(channel, 0, 15, "notes[$index] channel")

        val exactStep = startBeat / stepSizeBeats
        val roundedStep = round(exactStep)
        if (abs(exactStep - roundedStep) > STEP_ALIGNMENT_TOLERANCE) {
            throw InvalidParamsException("notes[$index] startBeat must align to stepSizeBeats")
        }
        if (roundedStep < 0.0 || roundedStep >= CLIP_GRID_STEPS.toDouble()) {
            throw InvalidParamsException("notes[$index] startBeat exceeds the $CLIP_GRID_STEPS-step clip grid")
        }
        return MidiNoteEvent(roundedStep.toInt(), pitch, velocity, durationBeats, channel)
    }

    private fun runAction(action: String, command: () -> Unit): JsonObject {
        command()
        return actionResult(action)
    }

    private fun actionResult(action: String) = JsonObject().apply {
        addProperty("accepted", true)
        addProperty("action", action)
    }

    private fun capabilitiesResult() = JsonObject().apply {
        add("methods", gson.toJsonTree(METHODS))
        addProperty("protocol", "json")
        addProperty("network", "bitwig-remote-socket")
        addProperty("requestFraming", "uint32-be-length-prefixed")
        addProperty("responseFraming", "newline-delimited")
        addProperty("port", boundPort())
        addProperty("arrangerClipEnumerationSupported", false)
        add("limits", JsonObject().apply {
            addProperty("tempoBpmMin", MIN_TEMPO_BPM)
            addProperty("tempoBpmMax", MAX_TEMPO_BPM)
            addProperty("positionBeatsMin", 0.0)
            addProperty("clipGridSteps", CLIP_GRID_STEPS)
            addProperty("clipMaxNotesPerWrite", MAX_NOTES_PER_WRITE)
            addProperty("clipStepSizeBeatsMin", MIN_CLIP_STEP_SIZE_BEATS)
            addProperty("clipStepSizeBeatsMax", MAX_CLIP_STEP_SIZE_BEATS)
            addProperty("projectTrackCapacity", PROJECT_TRACK_CAPACITY)
            addProperty("launcherSceneCapacity", PROJECT_SCENE_CAPACITY)
            addProperty("deviceChainCapacityPerTrack", PROJECT_DEVICE_CAPACITY)
        })
    }

    private fun JsonObject.params(): JsonObject {
        val params = get("params") ?: throw InvalidParamsException("params must be an object")
        if (!params.isJsonObject) throw InvalidParamsException("params must be an object")
        return params.asJsonObject
    }

    private fun JsonObject.requiredString(name: String): String {
        val element = get(name)
        if (element == null || !element.isJsonPrimitive || !element.asJsonPrimitive.isString) {
            throw InvalidParamsException("$name must be a string")
        }
        return element.asString
    }

    private fun JsonObject.requiredFiniteNumber(name: String): Double {
        val element = get(name) ?: throw InvalidParamsException("$name must be a number")
        return element.finiteNumber(name)
    }

    private fun JsonObject.requiredInteger(name: String): Int {
        val element = get(name) ?: throw InvalidParamsException("$name must be an integer")
        return element.integer(name)
    }

    private fun JsonObject.optionalBoolean(name: String, default: Boolean): Boolean {
        val element = get(name) ?: return default
        if (!element.isJsonPrimitive || !element.asJsonPrimitive.isBoolean) {
            throw InvalidParamsException("$name must be a boolean")
        }
        return element.asBoolean
    }

    private fun JsonObject.optionalInteger(name: String, default: Int): Int {
        val element = get(name) ?: return default
        return element.integer(name)
    }

    private fun JsonElement.finiteNumber(label: String): Double {
        if (!isJsonPrimitive || !asJsonPrimitive.isNumber) {
            throw InvalidParamsException("$label must be a number")
        }
        val value = asDouble
        if (!value.isFinite()) throw InvalidParamsException("$label must be finite")
        return value
    }

    private fun JsonElement.integer(label: String): Int {
        val value = finiteNumber(label)
        if (value % 1.0 != 0.0 || value !in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()) {
            throw InvalidParamsException("$label must be an integer")
        }
        return value.toInt()
    }

    private fun requireInRange(value: Int, minimum: Int, maximum: Int, label: String) {
        if (value !in minimum..maximum) {
            throw InvalidParamsException("$label must be between $minimum and $maximum")
        }
    }

    private fun JsonObject.addNullableInt(name: String, value: Int?) {
        if (value == null) add(name, JsonNull.INSTANCE) else addProperty(name, value)
    }

    private fun success(id: JsonElement?, result: JsonObject): String = gson.toJson(JsonObject().apply {
        add("id", id ?: JsonNull.INSTANCE)
        addProperty("ok", true)
        add("result", result)
    })

    private fun failure(id: JsonElement?, code: String, message: String): String = gson.toJson(JsonObject().apply {
        add("id", id ?: JsonNull.INSTANCE)
        addProperty("ok", false)
        add("error", JsonObject().apply {
            addProperty("code", code)
            addProperty("message", message)
        })
    })

    private class InvalidParamsException(message: String) : IllegalArgumentException(message)
    private class InvalidStateException(message: String) : IllegalStateException(message)

    companion object {
        const val MIN_TEMPO_BPM = 20.0
        const val MAX_TEMPO_BPM = 666.0
        const val CLIP_GRID_STEPS = 512
        const val MAX_NOTES_PER_WRITE = 2_048
        const val MIN_CLIP_STEP_SIZE_BEATS = 1.0 / 960.0
        const val MAX_CLIP_STEP_SIZE_BEATS = 16.0
        const val MAX_NOTE_DURATION_BEATS = 4_096.0
        const val DEFAULT_NOTE_VELOCITY = 100
        const val DEFAULT_MIDI_CHANNEL = 0
        const val DEFAULT_CLIP_LENGTH_BEATS = 4
        const val MAX_CLIP_LENGTH_BEATS = 1_024
        const val PROJECT_TRACK_CAPACITY = 64
        const val PROJECT_SCENE_CAPACITY = 128
        const val PROJECT_DEVICE_CAPACITY = 16
        const val STEP_ALIGNMENT_TOLERANCE = 1e-7
        val METHODS = listOf(
            "ping", "get_transport", "get_selected_clips", "get_project_tracks", "capabilities",
            "transport_play", "transport_stop", "transport_set_tempo", "transport_set_position",
            "launcher_prepare_clip", "clip_write_notes",
        )
    }
}

