package dev.codex.bitwig.mcp

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import java.util.UUID
import kotlin.math.abs

internal data class CapturedLauncherPerformanceSnapshot(
    val project: JsonObject,
    val transport: JsonObject,
    val projectIdentityDigest: String,
    val captureAttempts: Int,
)

internal fun captureLauncherPerformanceSnapshot(
    callBridge: (String, JsonObject?) -> JsonObject,
    maximumAttempts: Int = 3,
): CapturedLauncherPerformanceSnapshot {
    require(maximumAttempts in 1..10) { "maximumAttempts must be 1..10" }
    repeat(maximumAttempts) { attempt ->
        val before = callBridge("get_project", null)
        val transport = callBridge("get_transport", null)
        val after = callBridge("get_project", null)
        val beforeDigest = launcherPerformanceProjectIdentityDigest(before)
        val afterDigest = launcherPerformanceProjectIdentityDigest(after)
        if (beforeDigest == afterDigest) {
            return CapturedLauncherPerformanceSnapshot(after, transport, afterDigest, attempt + 1)
        }
    }
    throw IllegalStateException(
        "Launcher target identities changed during $maximumAttempts consecutive snapshot captures; retry when stable",
    )
}

private fun launcherPerformanceProjectIdentityDigest(project: JsonObject): String =
    songWorkflowDigest(JsonObject().apply {
        listOf(
            "projectName", "trackScrollPosition", "sceneScrollPosition", "totalTrackCount", "totalSceneCount",
            "tracksReady", "scenesReady", "tracksBeforeWindow", "tracksAfterWindow", "scenesBeforeWindow",
            "scenesAfterWindow",
        ).forEach { field -> project.get(field)?.let { add(field, it.deepCopy()) } }
        add("tracks", JsonArray().apply {
            project.getAsJsonArray("tracks")?.forEach { element ->
                if (element.isJsonObject) add(JsonObject().apply {
                    val track = element.asJsonObject
                    listOf("observedBankIndex", "index", "channelId", "name", "parentChannelId").forEach { field ->
                        track.get(field)?.let { add(field, it.deepCopy()) }
                    }
                    add("launcherPatterns", JsonArray().apply {
                        track.getAsJsonArray("launcherPatterns")?.forEach { patternElement ->
                            if (patternElement.isJsonObject) add(JsonObject().apply {
                                val pattern = patternElement.asJsonObject
                                listOf("sceneIndex", "name").forEach { field ->
                                    pattern.get(field)?.let { add(field, it.deepCopy()) }
                                }
                            })
                        }
                    })
                })
            }
        })
        add("scenes", JsonArray().apply {
            project.getAsJsonArray("scenes")?.forEach { element ->
                if (element.isJsonObject) add(JsonObject().apply {
                    val scene = element.asJsonObject
                    listOf("observedBankIndex", "index", "position", "name").forEach { field ->
                        scene.get(field)?.let { add(field, it.deepCopy()) }
                    }
                })
            }
        })
        project.getAsJsonObject("masterRecording")?.let { recording ->
            add("masterRecording", JsonObject().apply {
                listOf("ready", "active").forEach { field ->
                    recording.get(field)?.let { add(field, it.deepCopy()) }
                }
            })
        }
    })

internal class LauncherPerformancePlanner {
    fun evaluate(
        cue: JsonObject,
        project: JsonObject,
        transport: JsonObject,
        captureAttempts: Int = 1,
    ): JsonObject {
        cue.requireOnlyPerformanceFields(CUE_FIELDS, "cue")
        val projectName = cue.requiredPerformanceString("projectName", 256)
        val cueName = cue.requiredPerformanceString("cueName", 256)
        val observedProjectName = project.requiredSnapshotString("projectName")
        if (projectName != observedProjectName) {
            throw IllegalStateException(
                "Launcher performance projectName mismatch: expected '$projectName' but found '$observedProjectName'",
            )
        }
        if (project.get("tracksReady")?.asBoolean == false) {
            throw IllegalStateException("Launcher performance requires a ready TrackBank snapshot")
        }
        if (project.get("scenesReady")?.asBoolean == false) {
            throw IllegalStateException("Launcher performance requires a ready SceneBank snapshot")
        }
        val hasExpectedPlaying = cue.has("expectedTransportPlaying")
        val hasExpectedRecording = cue.has("expectedTransportRecording")
        val hasExpectedPosition = cue.has("expectedTransportPositionBeats")
        if (hasExpectedPlaying != hasExpectedRecording) {
            throw IllegalArgumentException(
                "expectedTransportPlaying and expectedTransportRecording must be provided together",
            )
        }
        if (hasExpectedPosition && !hasExpectedPlaying) {
            throw IllegalArgumentException(
                "expectedTransportPositionBeats requires expectedTransportPlaying and expectedTransportRecording",
            )
        }
        val transportGuard = if (hasExpectedPlaying) {
            val expectedPlaying = cue.requiredPerformanceBoolean("expectedTransportPlaying")
            val expectedRecording = cue.requiredPerformanceBoolean("expectedTransportRecording")
            val observedPlaying = transport.get("playing")?.asBoolean == true
            val observedRecording = transport.get("recording")?.asBoolean == true
            if (expectedPlaying != observedPlaying || expectedRecording != observedRecording) {
                throw IllegalStateException(
                    "Launcher performance Transport mismatch: expected playing=$expectedPlaying, " +
                        "recording=$expectedRecording but found playing=$observedPlaying, recording=$observedRecording",
                    )
            }
            val expectedPosition = if (hasExpectedPosition) {
                cue.requiredPerformanceDouble("expectedTransportPositionBeats", 0.0, MAX_TRANSPORT_BEATS)
            } else {
                null
            }
            if (expectedPosition != null) {
                val observedPosition = transport.snapshotPerformanceDouble("positionBeats")
                if (abs(expectedPosition - observedPosition) > TRANSPORT_POSITION_TOLERANCE) {
                    throw IllegalStateException(
                        "Launcher performance Transport position mismatch: expected $expectedPosition beats " +
                            "but found $observedPosition beats",
                    )
                }
            }
            TransportGuard(expectedPlaying, expectedRecording, expectedPosition)
        } else {
            null
        }
        val masterRecordingGuard = if (cue.has("expectedMasterRecordingActive")) {
            val expectedActive = cue.requiredPerformanceBoolean("expectedMasterRecordingActive")
            val recording = project.getAsJsonObject("masterRecording")
                ?: throw IllegalStateException("Master Recording snapshot is unavailable")
            if (recording.get("ready")?.asBoolean != true) {
                throw IllegalStateException("Master Recording observer is not ready")
            }
            val observedActive = recording.get("active")?.asBoolean == true
            if (expectedActive != observedActive) {
                throw IllegalStateException(
                    "Master Recording state mismatch: expected active=$expectedActive but found active=$observedActive",
                )
            }
            MasterRecordingGuard(expectedActive, recording.get("durationMilliseconds")?.asInt ?: 0)
        } else {
            null
        }
        val cueActions = cue.getAsJsonArray("actions")
            ?: throw IllegalArgumentException("actions must be an array")
        if (cueActions.size() !in 1..MAX_ACTIONS) {
            throw IllegalArgumentException("actions must contain 1..$MAX_ACTIONS items")
        }
        val requestedTypes = cueActions.mapIndexed { index, element ->
            if (!element.isJsonObject) throw IllegalArgumentException("actions[$index] must be an object")
            element.asJsonObject.requiredPerformanceString("type", 64).lowercase()
        }
        val recordIndices = requestedTypes.indices.filter { requestedTypes[it] == "transport_record" }
        val stopIndices = requestedTypes.indices.filter { requestedTypes[it] == "transport_stop" }
        val positionIndices = requestedTypes.indices.filter { requestedTypes[it] == "transport_set_position" }
        val masterStartIndices = requestedTypes.indices.filter { requestedTypes[it] == "master_recording_start" }
        val masterStopIndices = requestedTypes.indices.filter { requestedTypes[it] == "master_recording_stop" }
        if (recordIndices.size > 1) throw IllegalArgumentException("A cue may contain at most one transport_record action")
        if (masterStartIndices.size > 1) {
            throw IllegalArgumentException("A cue may contain at most one master_recording_start action")
        }
        if (masterStopIndices.size > 1) {
            throw IllegalArgumentException("A cue may contain at most one master_recording_stop action")
        }
        if (masterStartIndices.isNotEmpty() && masterStopIndices.isNotEmpty()) {
            throw IllegalArgumentException("Master Recording start and stop must use separate cues")
        }
        if (positionIndices.size > 1) {
            throw IllegalArgumentException("A cue may contain at most one transport_set_position action")
        }
        if (positionIndices.singleOrNull() != null && positionIndices.single() != 0) {
            throw IllegalArgumentException("transport_set_position must be the first cue action")
        }
        val allowedMasterStartIndex = if (positionIndices.singleOrNull() == 0) 1 else 0
        if (masterStartIndices.singleOrNull() != null && masterStartIndices.single() != allowedMasterStartIndex) {
            throw IllegalArgumentException(
                "master_recording_start must be first, except for one leading transport_set_position action",
            )
        }
        val allowedRecordIndex = (if (positionIndices.singleOrNull() == 0) 1 else 0) +
            (if (masterStartIndices.isNotEmpty()) 1 else 0)
        if (recordIndices.singleOrNull() != null && recordIndices.single() != allowedRecordIndex) {
            throw IllegalArgumentException(
                "transport_record must follow only optional transport_set_position and master_recording_start actions",
            )
        }
        if (recordIndices.isNotEmpty() && stopIndices.isNotEmpty()) {
            throw IllegalArgumentException("transport_record and transport_stop must use separate cues")
        }
        if (masterStartIndices.isNotEmpty() && stopIndices.isNotEmpty()) {
            throw IllegalArgumentException("master_recording_start and transport_stop must use separate cues")
        }
        if (masterStopIndices.singleOrNull() != null && masterStopIndices.single() != requestedTypes.lastIndex) {
            throw IllegalArgumentException("master_recording_stop must be the last cue action")
        }
        if (masterStopIndices.isNotEmpty() && requestedTypes.any {
                it in setOf("transport_set_position", "transport_play", "transport_record")
            }
        ) {
            throw IllegalArgumentException(
                "master_recording_stop cannot share a cue with Transport position, play, or record start",
            )
        }

        val actions = JsonArray()
        val targets = JsonArray()
        val warnings = linkedSetOf<String>()
        cueActions.forEachIndexed { index, element ->
            if (!element.isJsonObject) throw IllegalArgumentException("actions[$index] must be an object")
            val planned = planAction(index, element.asJsonObject, project, transportGuard, masterRecordingGuard)
            actions.add(planned.action)
            targets.add(planned.target)
            warnings.addAll(planned.warnings)
        }
        val launchCount = actions.count { it.asJsonObject.stringValue("timingClass") == "quantized_launch" }
        if (launchCount > 1) {
            warnings += "Multiple launch actions are submitted as sequential bridge calls; API 25 provides no atomic cross-track timing transaction."
            warnings += "Matching quantization can align calls only if Bitwig receives them before the same launch boundary."
        }
        val firstLaunchIndex = actions.indexOfFirst {
            it.asJsonObject.stringValue("timingClass") == "quantized_launch"
        }
        val startsTransportBeforeFirstLaunch = firstLaunchIndex > 0 && (0 until firstLaunchIndex).any { index ->
            actions[index].asJsonObject.stringValue("type") in setOf("transport_play", "transport_record")
        }
        if (transport.get("playing")?.asBoolean != true && launchCount > 0 && !startsTransportBeforeFirstLaunch) {
            warnings += "Transport is not currently playing; exact launch behavior still follows Bitwig's Launcher state and options."
        }
        if (startsTransportBeforeFirstLaunch) {
            warnings += "Transport start/record and the first Launcher action are sequential calls, not one atomic musical event."
        }
        val destructiveActionCount = actions.count { it.asJsonObject.get("destructive")?.asBoolean == true }

        val targetSnapshotDigest = songWorkflowDigest(targets)
        val cueDigest = songWorkflowDigest(cue)
        val planMaterial = JsonObject().apply {
            addProperty("cueDigest", cueDigest)
            addProperty("targetSnapshotDigest", targetSnapshotDigest)
            add("actions", actions.deepCopy())
            transportGuard?.let { add("transportGuard", it.asJson()) }
            masterRecordingGuard?.let { add("masterRecordingGuard", it.asJson()) }
        }
        val planDigest = songWorkflowDigest(planMaterial)
        return JsonObject().apply {
            addProperty("cueName", cueName)
            addProperty("observedProjectName", observedProjectName)
            addProperty("cueDigest", cueDigest)
            addProperty("targetSnapshotDigest", targetSnapshotDigest)
            addProperty("planDigest", planDigest)
            addProperty("projectObservationRevision", project.longValue("projectObservationRevision"))
            addProperty("projectChangeRevision", project.longValue("projectChangeRevision"))
            addProperty("projectRevisionsInformationalOnly", true)
            addProperty("snapshotCaptureAttempts", captureAttempts)
            addProperty("actionCount", actions.size())
            addProperty("launchActionCount", launchCount)
            addProperty("destructiveActionCount", destructiveActionCount)
            addProperty("requiresDestructiveConfirmation", destructiveActionCount > 0)
            addProperty("sequentialBridgeCalls", true)
            addProperty("atomicTimingGuaranteed", false)
            addProperty("transactionalRollbackSupported", false)
            addProperty("executionKeyRequired", true)
            addProperty("feedbackRefreshRequired", true)
            add("actions", actions)
            add("targetSnapshot", targets)
            add("transportGuard", transportGuard?.asJson() ?: com.google.gson.JsonNull.INSTANCE)
            add("masterRecordingGuard", masterRecordingGuard?.asJson() ?: com.google.gson.JsonNull.INSTANCE)
            add("warnings", Gson().toJsonTree(warnings.toList()))
            add(
                "recommendedFeedbackTools",
                Gson().toJsonTree(listOf("bitwig_get_project", "bitwig_get_transport", "bitwig_get_master_recording")),
            )
        }
    }

    private fun planAction(
        index: Int,
        input: JsonObject,
        project: JsonObject,
        transportGuard: TransportGuard?,
        masterRecordingGuard: MasterRecordingGuard?,
    ): PlannedPerformanceAction {
        val type = input.requiredPerformanceString("type", 64).lowercase()
        return when (type) {
            "launch_scene" -> {
                input.requireOnlyPerformanceFields(SCENE_LAUNCH_FIELDS, "actions[$index]")
                val scene = resolveScene(input, project, index)
                val options = input.performanceLaunchOptions(index, alternativeSupported = true)
                performanceAction(
                    index,
                    type,
                    "bitwig_launch_scene",
                    JsonObject().apply {
                        addProperty("sceneIndex", scene.index)
                        addProperty("expectedName", scene.name)
                        addLaunchOptions(options)
                    },
                    idempotent = false,
                    timingClass = "quantized_launch",
                    target = scene.targetJson(),
                    warnings = options.warnings,
                )
            }
            "launch_clip" -> {
                input.requireOnlyPerformanceFields(CLIP_LAUNCH_FIELDS, "actions[$index]")
                val track = resolveTrack(input, project, index)
                val sceneIndex = input.requiredPerformanceInteger("sceneIndex", 0, 127)
                val expectedClipName = input.requiredPerformanceString("expectedClipName", 256, allowEmpty = true)
                val clip = resolveClip(track.json, sceneIndex, expectedClipName, index)
                val options = input.performanceLaunchOptions(index, alternativeSupported = true)
                performanceAction(
                    index,
                    type,
                    "bitwig_launch_clip",
                    JsonObject().apply {
                        addTrackAddress(track)
                        addProperty("sceneIndex", sceneIndex)
                        addProperty("expectedClipName", clip.name)
                        addLaunchOptions(options)
                    },
                    idempotent = false,
                    timingClass = "quantized_launch",
                    target = clip.targetJson(track),
                    warnings = options.warnings,
                )
            }
            "launch_last_track_clip" -> {
                input.requireOnlyPerformanceFields(TRACK_LAST_LAUNCH_FIELDS, "actions[$index]")
                val track = resolveTrack(input, project, index)
                val options = input.performanceLaunchOptions(index, alternativeSupported = false)
                performanceAction(
                    index,
                    type,
                    "bitwig_launch_last_track_clip",
                    JsonObject().apply {
                        addTrackAddress(track)
                        addLaunchOptions(options)
                    },
                    idempotent = false,
                    timingClass = "quantized_launch",
                    target = track.targetJson(),
                    warnings = options.warnings +
                        "API 25 does not expose the identity or existence of the track's last Launcher clip.",
                )
            }
            "release_scene_launch" -> {
                input.requireOnlyPerformanceFields(SCENE_RELEASE_FIELDS, "actions[$index]")
                val scene = resolveScene(input, project, index)
                val alternative = input.optionalPerformanceBoolean("alternativeSettings", false)
                performanceAction(
                    index,
                    type,
                    "bitwig_release_scene_launch",
                    JsonObject().apply {
                        addProperty("sceneIndex", scene.index)
                        addProperty("expectedName", scene.name)
                        if (input.has("alternativeSettings")) addProperty("alternativeSettings", alternative)
                    },
                    idempotent = false,
                    timingClass = "pad_release",
                    target = scene.targetJson(),
                    warnings = alternateWarning(alternative),
                )
            }
            "release_clip_launch" -> {
                input.requireOnlyPerformanceFields(CLIP_RELEASE_FIELDS, "actions[$index]")
                val track = resolveTrack(input, project, index)
                val sceneIndex = input.requiredPerformanceInteger("sceneIndex", 0, 127)
                val expectedClipName = input.requiredPerformanceString("expectedClipName", 256, allowEmpty = true)
                val clip = resolveClip(track.json, sceneIndex, expectedClipName, index)
                val alternative = input.optionalPerformanceBoolean("alternativeSettings", false)
                performanceAction(
                    index,
                    type,
                    "bitwig_release_clip_launch",
                    JsonObject().apply {
                        addTrackAddress(track)
                        addProperty("sceneIndex", sceneIndex)
                        addProperty("expectedClipName", clip.name)
                        if (input.has("alternativeSettings")) addProperty("alternativeSettings", alternative)
                    },
                    idempotent = false,
                    timingClass = "pad_release",
                    target = clip.targetJson(track),
                    warnings = alternateWarning(alternative),
                )
            }
            "stop_track_launcher" -> {
                input.requireOnlyPerformanceFields(TRACK_CONTROL_FIELDS, "actions[$index]")
                val track = resolveTrack(input, project, index)
                val alternative = input.optionalPerformanceBoolean("alternativeSettings", false)
                performanceAction(
                    index,
                    type,
                    "bitwig_stop_track_launcher",
                    JsonObject().apply {
                        addTrackAddress(track)
                        if (input.has("alternativeSettings")) addProperty("alternativeSettings", alternative)
                    },
                    idempotent = true,
                    timingClass = "track_control",
                    target = track.targetJson(),
                    warnings = alternateWarning(alternative),
                )
            }
            "stop_launcher" -> {
                input.requireOnlyPerformanceFields(GLOBAL_CONTROL_FIELDS, "actions[$index]")
                val alternative = input.optionalPerformanceBoolean("alternativeSettings", false)
                performanceAction(
                    index,
                    type,
                    "bitwig_stop_launcher",
                    JsonObject().apply {
                        if (input.has("alternativeSettings")) addProperty("alternativeSettings", alternative)
                    },
                    idempotent = true,
                    timingClass = "global_control",
                    target = projectTarget(project),
                    warnings = alternateWarning(alternative),
                )
            }
            "return_track_to_arrangement" -> {
                input.requireOnlyPerformanceFields(TRACK_ADDRESS_FIELDS, "actions[$index]")
                val track = resolveTrack(input, project, index)
                performanceAction(
                    index,
                    type,
                    "bitwig_return_track_to_arrangement",
                    JsonObject().apply { addTrackAddress(track) },
                    idempotent = true,
                    timingClass = "track_control",
                    target = track.targetJson(),
                )
            }
            "return_all_to_arrangement" -> {
                input.requireOnlyPerformanceFields(TYPE_ONLY_FIELDS, "actions[$index]")
                performanceAction(
                    index,
                    type,
                    "bitwig_return_all_to_arrangement",
                    JsonObject(),
                    idempotent = true,
                    timingClass = "global_control",
                    target = projectTarget(project),
                )
            }
            "transport_play" -> {
                input.requireOnlyPerformanceFields(TYPE_ONLY_FIELDS, "actions[$index]")
                val guard = transportGuard
                    ?: throw IllegalArgumentException("transport_play requires exact cue Transport guards")
                if (guard.playing || guard.recording) {
                    throw IllegalStateException(
                        "transport_play requires expectedTransportPlaying=false and expectedTransportRecording=false",
                    )
                }
                performanceAction(
                    index,
                    type,
                    "bitwig_transport_play",
                    JsonObject(),
                    idempotent = true,
                    timingClass = "transport_control",
                    target = guard.asTargetJson(),
                )
            }
            "transport_set_position" -> {
                input.requireOnlyPerformanceFields(TRANSPORT_POSITION_FIELDS, "actions[$index]")
                val guard = transportGuard
                    ?: throw IllegalArgumentException("transport_set_position requires exact cue Transport guards")
                if (guard.playing || guard.recording) {
                    throw IllegalStateException(
                        "transport_set_position requires expectedTransportPlaying=false and " +
                            "expectedTransportRecording=false",
                    )
                }
                if (guard.positionBeats == null) {
                    throw IllegalArgumentException(
                        "transport_set_position requires expectedTransportPositionBeats",
                    )
                }
                val positionBeats = input.requiredPerformanceDouble(
                    "positionBeats",
                    0.0,
                    MAX_TRANSPORT_BEATS,
                )
                performanceAction(
                    index,
                    type,
                    "bitwig_transport_set_position",
                    JsonObject().apply { addProperty("positionBeats", positionBeats) },
                    idempotent = true,
                    timingClass = "transport_control",
                    target = guard.asTargetJson().apply { addProperty("targetPositionBeats", positionBeats) },
                )
            }
            "transport_record" -> {
                input.requireOnlyPerformanceFields(TRANSPORT_RECORD_FIELDS, "actions[$index]")
                val guard = transportGuard
                    ?: throw IllegalArgumentException("transport_record requires exact cue Transport guards")
                if (guard.recording) {
                    throw IllegalStateException("transport_record requires expectedTransportRecording=false")
                }
                if (!input.requiredPerformanceBoolean("confirmRecord")) {
                    throw IllegalArgumentException("actions[$index].confirmRecord must be true")
                }
                performanceAction(
                    index,
                    type,
                    "bitwig_transport_record",
                    JsonObject().apply { addProperty("confirmRecord", true) },
                    idempotent = false,
                    timingClass = "transport_control",
                    target = guard.asTargetJson(),
                    destructive = true,
                    warnings = listOf(
                        "Transport.record() starts recording and may create or overwrite Arranger content; " +
                            "API 25 provides no transaction or rollback boundary.",
                    ),
                )
            }
            "transport_stop" -> {
                input.requireOnlyPerformanceFields(TYPE_ONLY_FIELDS, "actions[$index]")
                val guard = transportGuard
                    ?: throw IllegalArgumentException("transport_stop requires exact cue Transport guards")
                if (!guard.playing && !guard.recording) {
                    throw IllegalStateException(
                        "transport_stop requires an observed playing or recording Transport",
                    )
                }
                performanceAction(
                    index,
                    type,
                    "bitwig_transport_stop",
                    JsonObject(),
                    idempotent = true,
                    timingClass = "transport_control",
                    target = guard.asTargetJson(),
                )
            }
            "master_recording_start" -> {
                input.requireOnlyPerformanceFields(MASTER_RECORDING_START_FIELDS, "actions[$index]")
                val guard = masterRecordingGuard
                    ?: throw IllegalArgumentException(
                        "master_recording_start requires expectedMasterRecordingActive=false",
                    )
                if (guard.active) {
                    throw IllegalStateException("master_recording_start requires expectedMasterRecordingActive=false")
                }
                if (!input.requiredPerformanceBoolean("confirmStart")) {
                    throw IllegalArgumentException("actions[$index].confirmStart must be true")
                }
                performanceAction(
                    index,
                    type,
                    "bitwig_start_master_recording",
                    JsonObject().apply {
                        addProperty("expectedProjectName", project.requiredSnapshotString("projectName"))
                        addProperty("expectedActive", false)
                        addProperty("confirmStart", true)
                    },
                    idempotent = false,
                    timingClass = "master_recording_control",
                    target = guard.asTargetJson(project.requiredSnapshotString("projectName")),
                    warnings = listOf(
                        "MasterRecorder captures the Project Master in real time but API 25 exposes no output path or format.",
                    ),
                )
            }
            "master_recording_stop" -> {
                input.requireOnlyPerformanceFields(MASTER_RECORDING_STOP_FIELDS, "actions[$index]")
                val guard = masterRecordingGuard
                    ?: throw IllegalArgumentException(
                        "master_recording_stop requires expectedMasterRecordingActive=true",
                    )
                if (!guard.active) {
                    throw IllegalStateException("master_recording_stop requires expectedMasterRecordingActive=true")
                }
                val minimumDuration = input.requiredPerformanceInteger(
                    "expectedMinimumDurationMilliseconds",
                    0,
                    Int.MAX_VALUE,
                )
                if (guard.durationMilliseconds < minimumDuration) {
                    throw IllegalStateException(
                        "Master Recording duration ${guard.durationMilliseconds} ms is below " +
                            "expectedMinimumDurationMilliseconds $minimumDuration",
                    )
                }
                if (!input.requiredPerformanceBoolean("confirmStop")) {
                    throw IllegalArgumentException("actions[$index].confirmStop must be true")
                }
                performanceAction(
                    index,
                    type,
                    "bitwig_stop_master_recording",
                    JsonObject().apply {
                        addProperty("expectedProjectName", project.requiredSnapshotString("projectName"))
                        addProperty("expectedActive", true)
                        addProperty("expectedMinimumDurationMilliseconds", minimumDuration)
                        addProperty("confirmStop", true)
                    },
                    idempotent = true,
                    timingClass = "master_recording_control",
                    target = guard.asTargetJson(project.requiredSnapshotString("projectName")).apply {
                        addProperty("expectedMinimumDurationMilliseconds", minimumDuration)
                    },
                    warnings = listOf(
                        "Stopping MasterRecorder finalizes the current real-time Master capture but does not stop Transport.",
                    ),
                )
            }
            else -> throw IllegalArgumentException(
                "actions[$index].type must be one of ${SUPPORTED_TYPES.joinToString()}",
            )
        }
    }

    private fun resolveTrack(input: JsonObject, project: JsonObject, actionIndex: Int): ResolvedTrack {
        val index = input.requiredPerformanceInteger("trackIndex", 0, 63)
        val channelId = input.requiredPerformanceString("expectedChannelId", 1_024)
        val track = project.getAsJsonArray("tracks")?.mapNotNull { it.takeIf { value -> value.isJsonObject }?.asJsonObject }
            ?.firstOrNull { it.performanceIndex() == index }
            ?: throw IllegalStateException("actions[$actionIndex] trackIndex $index is not in the current TrackBank window")
        val observedChannelId = track.requiredSnapshotString("channelId")
        if (observedChannelId != channelId) {
            throw IllegalStateException(
                "actions[$actionIndex] track $index channelId mismatch: expected '$channelId' but found '$observedChannelId'",
            )
        }
        return ResolvedTrack(index, observedChannelId, track.stringValue("name"), track)
    }

    private fun resolveScene(input: JsonObject, project: JsonObject, actionIndex: Int): ResolvedScene {
        val index = input.requiredPerformanceInteger("sceneIndex", 0, 127)
        val expectedName = input.requiredPerformanceString("expectedSceneName", 256, allowEmpty = true)
        val scene = project.getAsJsonArray("scenes")?.mapNotNull { it.takeIf { value -> value.isJsonObject }?.asJsonObject }
            ?.firstOrNull { it.performanceIndex() == index }
            ?: throw IllegalStateException("actions[$actionIndex] sceneIndex $index is not in the current SceneBank window")
        val observedName = scene.stringValue("name")
        if (observedName != expectedName) {
            throw IllegalStateException(
                "actions[$actionIndex] scene $index name mismatch: expected '$expectedName' but found '$observedName'",
            )
        }
        return ResolvedScene(index, observedName)
    }

    private fun resolveClip(
        track: JsonObject,
        sceneIndex: Int,
        expectedName: String,
        actionIndex: Int,
    ): ResolvedClip {
        val pattern = track.getAsJsonArray("launcherPatterns")
            ?.mapNotNull { it.takeIf { value -> value.isJsonObject }?.asJsonObject }
            ?.firstOrNull { it.get("sceneIndex")?.asInt == sceneIndex }
            ?: throw IllegalStateException("actions[$actionIndex] Launcher slot has no observed Clip")
        val observedName = pattern.stringValue("name")
        if (observedName != expectedName) {
            throw IllegalStateException(
                "actions[$actionIndex] Clip name mismatch: expected '$expectedName' but found '$observedName'",
            )
        }
        return ResolvedClip(sceneIndex, observedName)
    }

    private fun performanceAction(
        index: Int,
        type: String,
        tool: String,
        arguments: JsonObject,
        idempotent: Boolean,
        timingClass: String,
        target: JsonObject,
        destructive: Boolean = false,
        warnings: List<String> = emptyList(),
    ): PlannedPerformanceAction = PlannedPerformanceAction(
        action = JsonObject().apply {
            addProperty("actionIndex", index)
            addProperty("type", type)
            addProperty("tool", tool)
            addProperty("destructive", destructive)
            addProperty("idempotent", idempotent)
            addProperty("timingClass", timingClass)
            add("arguments", arguments)
        },
        target = target,
        warnings = warnings,
    )

    private fun projectTarget(project: JsonObject): JsonObject = JsonObject().apply {
        addProperty("targetType", "project")
        addProperty("projectName", project.requiredSnapshotString("projectName"))
    }

    private fun JsonObject.addTrackAddress(track: ResolvedTrack) {
        addProperty("trackIndex", track.index)
        addProperty("expectedChannelId", track.channelId)
    }

    private fun JsonObject.addLaunchOptions(options: PerformanceLaunchOptions) {
        options.quantization?.let { addProperty("quantization", it) }
        options.launchMode?.let { addProperty("launchMode", it) }
        if (options.alternativePresent) addProperty("alternativeSettings", options.alternativeSettings)
    }

    private fun JsonObject.performanceLaunchOptions(
        actionIndex: Int,
        alternativeSupported: Boolean,
    ): PerformanceLaunchOptions {
        val quantization = optionalPerformanceString("quantization")?.lowercase()
        if (quantization != null && quantization !in QUANTIZATION_VALUES) {
            throw IllegalArgumentException(
                "actions[$actionIndex].quantization must be one of ${QUANTIZATION_VALUES.joinToString()}",
            )
        }
        val launchMode = optionalPerformanceString("launchMode")?.lowercase()
        if (launchMode != null && launchMode !in LAUNCH_MODE_VALUES) {
            throw IllegalArgumentException(
                "actions[$actionIndex].launchMode must be one of ${LAUNCH_MODE_VALUES.joinToString()}",
            )
        }
        val alternativePresent = has("alternativeSettings")
        if (alternativePresent && !alternativeSupported) {
            throw IllegalArgumentException("actions[$actionIndex].alternativeSettings is not supported for $this")
        }
        val alternative = optionalPerformanceBoolean("alternativeSettings", false)
        if (alternative && (quantization != null || launchMode != null)) {
            throw IllegalArgumentException(
                "actions[$actionIndex] alternativeSettings=true cannot be combined with quantization or launchMode",
            )
        }
        return PerformanceLaunchOptions(
            quantization,
            launchMode,
            alternative,
            alternativePresent,
            alternateWarning(alternative),
        )
    }

    private fun alternateWarning(alternative: Boolean): List<String> = if (alternative) {
        listOf("API 25 documents alternate Launcher settings but does not define their detailed behavior.")
    } else {
        emptyList()
    }

    private data class PlannedPerformanceAction(
        val action: JsonObject,
        val target: JsonObject,
        val warnings: List<String>,
    )

    private data class PerformanceLaunchOptions(
        val quantization: String?,
        val launchMode: String?,
        val alternativeSettings: Boolean,
        val alternativePresent: Boolean,
        val warnings: List<String>,
    )

    private data class TransportGuard(
        val playing: Boolean,
        val recording: Boolean,
        val positionBeats: Double?,
    ) {
        fun asJson(): JsonObject = JsonObject().apply {
            addProperty("expectedPlaying", playing)
            addProperty("expectedRecording", recording)
            positionBeats?.let { addProperty("expectedPositionBeats", it) }
        }

        fun asTargetJson(): JsonObject = asJson().apply { addProperty("targetType", "transport") }
    }

    private data class MasterRecordingGuard(
        val active: Boolean,
        val durationMilliseconds: Int,
    ) {
        fun asJson(): JsonObject = JsonObject().apply { addProperty("expectedActive", active) }

        fun asTargetJson(projectName: String): JsonObject = asJson().apply {
            addProperty("targetType", "master_recording")
            addProperty("projectName", projectName)
        }
    }

    private data class ResolvedTrack(
        val index: Int,
        val channelId: String,
        val name: String,
        val json: JsonObject,
    ) {
        fun targetJson(): JsonObject = JsonObject().apply {
            addProperty("targetType", "track")
            addProperty("trackIndex", index)
            addProperty("channelId", channelId)
            addProperty("trackName", name)
        }
    }

    private data class ResolvedScene(val index: Int, val name: String) {
        fun targetJson(): JsonObject = JsonObject().apply {
            addProperty("targetType", "scene")
            addProperty("sceneIndex", index)
            addProperty("sceneName", name)
        }
    }

    private data class ResolvedClip(val sceneIndex: Int, val name: String) {
        fun targetJson(track: ResolvedTrack): JsonObject = track.targetJson().apply {
            addProperty("targetType", "clip")
            addProperty("sceneIndex", sceneIndex)
            addProperty("clipName", name)
        }
    }

    companion object {
        const val MAX_ACTIONS = 64
        val SUPPORTED_TYPES = listOf(
            "launch_scene", "launch_clip", "launch_last_track_clip",
            "release_scene_launch", "release_clip_launch",
            "stop_track_launcher", "stop_launcher",
            "return_track_to_arrangement", "return_all_to_arrangement",
            "transport_set_position", "transport_play", "transport_record", "transport_stop",
            "master_recording_start", "master_recording_stop",
        )
        private const val MAX_TRANSPORT_BEATS = 10_000_000.0
        private const val TRANSPORT_POSITION_TOLERANCE = 1e-7
        private val QUANTIZATION_VALUES =
            setOf("default", "none", "8", "4", "2", "1", "1/2", "1/4", "1/8", "1/16")
        private val LAUNCH_MODE_VALUES =
            setOf("default", "from_start", "continue_or_from_start", "continue_or_synced", "synced")
        private val CUE_FIELDS = setOf(
            "projectName", "cueName", "expectedTransportPlaying", "expectedTransportRecording",
            "expectedTransportPositionBeats", "actions",
            "expectedMasterRecordingActive",
        )
        private val TYPE_ONLY_FIELDS = setOf("type")
        private val TRACK_ADDRESS_FIELDS = setOf("type", "trackIndex", "expectedChannelId")
        private val TRACK_CONTROL_FIELDS = TRACK_ADDRESS_FIELDS + "alternativeSettings"
        private val GLOBAL_CONTROL_FIELDS = setOf("type", "alternativeSettings")
        private val TRANSPORT_RECORD_FIELDS = setOf("type", "confirmRecord")
        private val TRANSPORT_POSITION_FIELDS = setOf("type", "positionBeats")
        private val MASTER_RECORDING_START_FIELDS = setOf("type", "confirmStart")
        private val MASTER_RECORDING_STOP_FIELDS =
            setOf("type", "expectedMinimumDurationMilliseconds", "confirmStop")
        private val SCENE_RELEASE_FIELDS =
            setOf("type", "sceneIndex", "expectedSceneName", "alternativeSettings")
        private val CLIP_RELEASE_FIELDS =
            setOf("type", "trackIndex", "expectedChannelId", "sceneIndex", "expectedClipName", "alternativeSettings")
        private val SCENE_LAUNCH_FIELDS =
            setOf("type", "sceneIndex", "expectedSceneName", "quantization", "launchMode", "alternativeSettings")
        private val CLIP_LAUNCH_FIELDS = setOf(
            "type", "trackIndex", "expectedChannelId", "sceneIndex", "expectedClipName",
            "quantization", "launchMode", "alternativeSettings",
        )
        private val TRACK_LAST_LAUNCH_FIELDS =
            setOf("type", "trackIndex", "expectedChannelId", "quantization", "launchMode")
    }
}

internal class LauncherPerformanceActionDispatcher(
    private val callBridge: (String, JsonObject?) -> JsonObject,
) {
    fun dispatch(action: JsonObject): JsonObject {
        val tool = action.requiredPerformanceRuntimeString("tool")
        val bridgeMethod = BRIDGE_METHODS[tool]
            ?: throw IllegalArgumentException("Launcher performance tool '$tool' is not executable")
        val arguments = action.getAsJsonObject("arguments")?.deepCopy()
            ?: throw IllegalArgumentException("Launcher performance action '$tool' has no arguments object")
        return JsonObject().apply {
            addProperty("tool", tool)
            addProperty("bridgeMethod", bridgeMethod)
            add("acceptedArguments", arguments.deepCopy())
            add("bridgeResult", callBridge(bridgeMethod, arguments))
        }
    }

    companion object {
        val BRIDGE_METHODS = linkedMapOf(
            "bitwig_launch_scene" to "launcher_launch_scene",
            "bitwig_launch_clip" to "launcher_launch_clip",
            "bitwig_launch_last_track_clip" to "launcher_launch_last_track_clip",
            "bitwig_release_scene_launch" to "launcher_release_scene",
            "bitwig_release_clip_launch" to "launcher_release_clip",
            "bitwig_stop_track_launcher" to "launcher_stop_track",
            "bitwig_stop_launcher" to "launcher_stop",
            "bitwig_return_track_to_arrangement" to "track_return_to_arrangement",
            "bitwig_return_all_to_arrangement" to "launcher_return_all_to_arrangement",
            "bitwig_transport_set_position" to "transport_set_position",
            "bitwig_transport_play" to "transport_play",
            "bitwig_transport_record" to "transport_record",
            "bitwig_transport_stop" to "transport_stop",
            "bitwig_start_master_recording" to "master_recording_start",
            "bitwig_stop_master_recording" to "master_recording_stop",
        )
    }
}

internal class LauncherPerformanceCueExecutor(
    private val callBridge: (String, JsonObject?) -> JsonObject,
    private val ledger: SongWorkflowRunLedger,
) {
    fun execute(input: JsonObject): JsonObject {
        input.requireOnlyPerformanceFields(EXECUTION_FIELDS, "execution")
        val executionKey = input.requiredPerformanceExecutionKey()
        val expectedPlanDigest = input.requiredPerformanceString("expectedPlanDigest", 64).lowercase()
        if (!PLAN_DIGEST_PATTERN.matches(expectedPlanDigest)) {
            throw IllegalArgumentException("expectedPlanDigest must be a 64-character SHA-256 hex digest")
        }
        if (!input.requiredPerformanceBoolean("confirmExecute")) {
            throw IllegalArgumentException("confirmExecute must be true")
        }
        val cue = input.getAsJsonObject("cue")
            ?: throw IllegalArgumentException("cue must be an object")

        ledger.findByExecutionKey(executionKey)?.let { existing ->
            if (existing.stringValue("planDigest") != expectedPlanDigest) {
                throw IllegalStateException("executionKey '$executionKey' is already bound to a different planDigest")
            }
            return existing.apply {
                addProperty("replayed", true)
                addProperty("noActionsReexecuted", true)
                addProperty("recoveryRequired", stringValue("status") in setOf("running", "failed_or_uncertain"))
            }
        }

        val captured = captureLauncherPerformanceSnapshot(callBridge)
        val plan = LauncherPerformancePlanner().evaluate(
            cue,
            captured.project,
            captured.transport,
            captured.captureAttempts,
        )
        val actualPlanDigest = plan.stringValue("planDigest")
        if (actualPlanDigest != expectedPlanDigest) {
            throw IllegalStateException(
                "Launcher performance plan changed: expected $expectedPlanDigest but fresh plan is $actualPlanDigest",
            )
        }

        val finalProject = callBridge("get_project", null)
        val finalTransport = callBridge("get_transport", null)
        val finalPlan = LauncherPerformancePlanner().evaluate(cue, finalProject, finalTransport)
        if (finalPlan.stringValue("planDigest") != actualPlanDigest) {
            throw IllegalStateException(
                "Launcher target identities or guarded Transport state changed after planning and before execution",
            )
        }
        val actions = plan.getAsJsonArray("actions")?.deepCopyObjects()
            ?: throw IllegalStateException("Launcher performance plan has no actions")
        val destructiveActionCount = actions.count { it.get("destructive")?.asBoolean == true }
        if (destructiveActionCount > 0 && !input.optionalPerformanceBoolean("confirmDestructiveActions", false)) {
            throw IllegalArgumentException(
                "confirmDestructiveActions must be true because this cue contains $destructiveActionCount " +
                    "destructive action(s)",
            )
        }

        val now = System.currentTimeMillis()
        val runId = UUID.randomUUID().toString()
        ledger.create(JsonObject().apply {
            addProperty("runType", "launcher_performance_cue")
            addProperty("runId", runId)
            addProperty("executionKey", executionKey)
            addProperty("status", "running")
            addProperty("projectName", plan.stringValue("observedProjectName"))
            addProperty("cueName", plan.stringValue("cueName"))
            addProperty("cueDigest", plan.stringValue("cueDigest"))
            addProperty("targetSnapshotDigest", plan.stringValue("targetSnapshotDigest"))
            addProperty("planDigest", actualPlanDigest)
            addProperty("projectObservationRevisionBefore", plan.longValue("projectObservationRevision"))
            addProperty("projectChangeRevisionBefore", plan.longValue("projectChangeRevision"))
            addProperty("snapshotCaptureAttempts", captured.captureAttempts)
            addProperty("selectedActionCount", actions.size)
            addProperty("destructiveActionCount", destructiveActionCount)
            addProperty("sequentialBridgeCalls", true)
            addProperty("atomicTimingGuaranteed", false)
            addProperty("transactionalRollbackSupported", false)
            addProperty("startedAtEpochMillis", now)
            addProperty("updatedAtEpochMillis", now)
            add("actions", JsonArray())
        })

        val dispatcher = LauncherPerformanceActionDispatcher(callBridge)
        var failure: Exception? = null
        actions.forEachIndexed { index, action ->
            if (failure != null) return@forEachIndexed
            ledger.update(runId) { run ->
                run.getAsJsonArray("actions").add(JsonObject().apply {
                    addProperty("actionIndex", index)
                    addProperty("type", action.stringValue("type"))
                    addProperty("tool", action.stringValue("tool"))
                    addProperty("status", "started")
                    addProperty("startedAtEpochMillis", System.currentTimeMillis())
                    addProperty("destructive", action.get("destructive")?.asBoolean ?: false)
                    addProperty("idempotent", action.get("idempotent")?.asBoolean ?: false)
                    addProperty("timingClass", action.stringValue("timingClass"))
                    add("arguments", action.getAsJsonObject("arguments")?.deepCopy() ?: JsonObject())
                })
            }
            try {
                val result = dispatcher.dispatch(action)
                ledger.update(runId) { run ->
                    run.getAsJsonArray("actions").last().asJsonObject.apply {
                        addProperty("status", "completed")
                        addProperty("completedAtEpochMillis", System.currentTimeMillis())
                        add("result", result)
                    }
                }
            } catch (error: Exception) {
                failure = error
                ledger.update(runId) { run ->
                    run.getAsJsonArray("actions").last().asJsonObject.apply {
                        addProperty("status", "failed_or_uncertain")
                        addProperty("completedAtEpochMillis", System.currentTimeMillis())
                        addProperty("error", error.message ?: error.javaClass.simpleName)
                        addProperty("outcomeKnown", false)
                    }
                    run.addProperty("status", "failed_or_uncertain")
                    run.addProperty("lastError", error.message ?: error.javaClass.simpleName)
                    run.addProperty("recoveryRequired", true)
                    run.addProperty("feedbackRefreshRequired", true)
                }
            }
        }

        val postProject = runCatching { callBridge("get_project", null) }
        val completed = ledger.update(runId) { run ->
            if (failure == null) run.addProperty("status", "completed_awaiting_feedback")
            run.addProperty("completedActionCount", run.getAsJsonArray("actions").count {
                it.asJsonObject.stringValue("status") == "completed"
            })
            run.addProperty("feedbackRefreshRequired", true)
            run.addProperty("nextInstruction", "Refresh bitwig_get_project and bitwig_get_transport before the next cue")
            postProject.getOrNull()?.let { project ->
                run.addProperty("projectObservationRevisionImmediatelyAfter", project.longValue("projectObservationRevision"))
                run.addProperty("projectChangeRevisionImmediatelyAfter", project.longValue("projectChangeRevision"))
            }
            postProject.exceptionOrNull()?.let { error ->
                run.addProperty("postExecutionSnapshotError", error.message ?: error.javaClass.simpleName)
            }
        }
        return completed.apply {
            addProperty("replayed", false)
            addProperty("noActionsReexecuted", false)
            addProperty("ledgerStoragePath", ledger.storageDescription())
        }
    }

    companion object {
        private val PLAN_DIGEST_PATTERN = Regex("^[0-9a-fA-F]{64}$")
        private val EXECUTION_FIELDS = setOf(
            "cue", "executionKey", "expectedPlanDigest", "confirmExecute", "confirmDestructiveActions",
        )
    }
}

private fun JsonObject.performanceIndex(): Int = when {
    get("observedBankIndex")?.isJsonPrimitive == true -> get("observedBankIndex").asInt
    get("index")?.isJsonPrimitive == true -> get("index").asInt
    else -> -1
}

private fun JsonObject.requiredSnapshotString(name: String): String {
    val value = get(name)
    if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isString) {
        throw IllegalStateException("Snapshot $name must be a string")
    }
    return value.asString
}

private fun JsonObject.requireOnlyPerformanceFields(allowed: Set<String>, path: String) {
    val unexpected = keySet() - allowed
    if (unexpected.isNotEmpty()) {
        throw IllegalArgumentException("$path contains unsupported fields: ${unexpected.sorted().joinToString()}")
    }
}

private fun JsonObject.requiredPerformanceString(
    name: String,
    maximumLength: Int,
    allowEmpty: Boolean = false,
): String {
    val value = get(name)
    if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isString) {
        throw IllegalArgumentException("$name must be a string")
    }
    val result = value.asString
    if (!allowEmpty && result.isBlank()) throw IllegalArgumentException("$name must be non-blank")
    if (result.length > maximumLength) throw IllegalArgumentException("$name must be at most $maximumLength characters")
    return result
}

private fun JsonObject.optionalPerformanceString(name: String): String? {
    val value = get(name) ?: return null
    if (!value.isJsonPrimitive || !value.asJsonPrimitive.isString) {
        throw IllegalArgumentException("$name must be a string")
    }
    return value.asString
}

private fun JsonObject.requiredPerformanceInteger(name: String, minimum: Int, maximum: Int): Int {
    val value = get(name)
    if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) {
        throw IllegalArgumentException("$name must be an integer")
    }
    val number = value.asDouble
    if (!number.isFinite() || number % 1.0 != 0.0 || number !in minimum.toDouble()..maximum.toDouble()) {
        throw IllegalArgumentException("$name must be an integer in $minimum..$maximum")
    }
    return number.toInt()
}

private fun JsonObject.requiredPerformanceDouble(name: String, minimum: Double, maximum: Double): Double {
    val value = get(name)
    if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) {
        throw IllegalArgumentException("$name must be a finite number")
    }
    val number = value.asDouble
    if (!number.isFinite() || number !in minimum..maximum) {
        throw IllegalArgumentException("$name must be between $minimum and $maximum")
    }
    return number
}

private fun JsonObject.snapshotPerformanceDouble(name: String): Double {
    val value = get(name)
    if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) {
        throw IllegalStateException("Transport snapshot $name must be a finite number")
    }
    val number = value.asDouble
    if (!number.isFinite()) throw IllegalStateException("Transport snapshot $name must be a finite number")
    return number
}

private fun JsonObject.optionalPerformanceBoolean(name: String, default: Boolean): Boolean {
    val value = get(name) ?: return default
    if (!value.isJsonPrimitive || !value.asJsonPrimitive.isBoolean) {
        throw IllegalArgumentException("$name must be a boolean")
    }
    return value.asBoolean
}

private fun JsonObject.requiredPerformanceBoolean(name: String): Boolean {
    if (!has(name)) throw IllegalArgumentException("$name must be a boolean")
    return optionalPerformanceBoolean(name, false)
}

private fun JsonObject.requiredPerformanceExecutionKey(): String =
    requiredPerformanceString("executionKey", 96).also {
        if (!Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,95}$").matches(it)) {
            throw IllegalArgumentException("executionKey must match ^[A-Za-z0-9][A-Za-z0-9._-]{0,95}$")
        }
    }

private fun JsonObject.requiredPerformanceRuntimeString(name: String): String {
    val value = get(name)
    if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isString || value.asString.isBlank()) {
        throw IllegalArgumentException("$name must be a non-blank string")
    }
    return value.asString
}
