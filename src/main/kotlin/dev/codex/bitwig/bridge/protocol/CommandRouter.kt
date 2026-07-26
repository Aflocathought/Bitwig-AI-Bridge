package dev.codex.bitwig.bridge.protocol

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import java.util.UUID
import kotlin.math.abs
import kotlin.math.round

class CommandRouter(
    private val transportSnapshot: () -> TransportSnapshot,
    private val boundPort: () -> Int = { 0 },
    private val transportCommands: TransportCommands = UnavailableTransportCommands,
    private val grooveSnapshot: () -> GrooveSnapshot = { GrooveSnapshot() },
    private val grooveCommands: GrooveCommands = UnavailableGrooveCommands,
    private val masterRecordingCommands: MasterRecordingCommands = UnavailableMasterRecordingCommands,
    private val clipSelectionSnapshot: () -> ClipSelectionSnapshot = { ClipSelectionSnapshot() },
    private val clipCommands: ClipCommands = UnavailableClipCommands,
    private val projectSnapshot: () -> ProjectSnapshot = { ProjectSnapshot() },
    private val vuMeterHistorySnapshot: () -> VuMeterHistorySnapshot = { VuMeterHistorySnapshot() },
    private val sendTargetChangeFeedSnapshot: () -> SendTargetChangeFeedSnapshot = {
        SendTargetChangeFeedSnapshot()
    },
    private val projectChangeFeedSnapshot: () -> ProjectChangeFeedSnapshot = {
        ProjectChangeFeedSnapshot()
    },
    private val applicationActionsSnapshot: () -> ApplicationActionsSnapshot = { ApplicationActionsSnapshot() },
    private val projectCommands: ProjectCommands = UnavailableProjectCommands,
    private val masterDeviceCommands: MasterDeviceCommands = UnavailableMasterDeviceCommands,
) {
    private val gson = GsonBuilder().serializeNulls().create()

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
                "get_groove" -> success(id, grooveResult())
                "get_master_recording" -> success(id, masterRecordingResult())
                "get_selected_clips" -> success(id, selectedClipsResult())
                "get_project" -> success(id, projectResult())
                "get_project_tracks" -> success(id, projectTracksResult())
                "get_master" -> success(id, masterResult())
                "get_vu_history" -> success(id, vuMeterHistoryResult(request.paramsOrEmpty()))
                "get_send_target_changes" -> success(id, sendTargetChangesResult(request.paramsOrEmpty()))
                "get_project_changes" -> success(id, projectChangesResult(request.paramsOrEmpty()))
                "get_actions" -> success(id, applicationActionsResult(request.params()))
                "capabilities" -> success(id, capabilitiesResult())
                "project_undo" -> success(id, undoProject())
                "project_redo" -> success(id, redoProject())
                "track_set_page" -> success(id, setTrackPage(request.params()))
                "master_set_mixer" -> success(id, setMasterMixer(request.params()))
                "master_set_color" -> success(id, setMasterColor(request.params()))
                "master_device_insert" -> success(id, insertMasterDevice(request.params()))
                "master_device_replace" -> success(id, replaceMasterDevice(request.params()))
                "master_device_focus_parameters" -> success(id, focusMasterDeviceParameters(request.params()))
                "master_device_set_remote_control" -> success(id, setMasterDeviceRemoteControl(request.params()))
                "master_device_manage_remote_control_automation" ->
                    success(id, manageMasterDeviceRemoteControlAutomation(request.params()))
                "master_device_set_direct_parameter" -> success(id, setMasterDeviceDirectParameter(request.params()))
                "master_device_set_direct_parameter_page" ->
                    success(id, setMasterDeviceDirectParameterPage(request.params()))
                "master_device_set_enabled" -> success(id, setMasterDeviceEnabled(request.params()))
                "master_device_set_ui" -> success(id, setMasterDeviceUi(request.params()))
                "master_device_duplicate" -> success(id, duplicateMasterDevice(request.params()))
                "master_device_move" -> success(id, moveMasterDevice(request.params()))
                "master_device_delete" -> success(id, deleteMasterDevice(request.params()))
                "scene_set_page" -> success(id, setScenePage(request.params()))
                "project_set_cue" -> success(id, setProjectCue(request.params()))
                "project_clear_track_states" -> success(id, clearProjectTrackStates(request.params()))
                "groove_set" -> success(id, setGroove(request.params()))
                "action_invoke" -> success(id, invokeApplicationAction(request.params()))
                "track_create" -> success(id, createTrack(request.params()))
                "track_rename" -> success(id, renameTrack(request.params()))
                "track_duplicate" -> success(id, duplicateTrack(request.params()))
                "track_move" -> success(id, moveTrack(request.params()))
                "track_move_batch_plan" -> success(id, planTrackBatchMove(request.params()))
                "track_move_batch" -> success(id, moveTracksBatch(request.params()))
                "track_copy_batch_plan" -> success(id, planTrackBatchCopy(request.params()))
                "track_copy_batch" -> success(id, copyTracksBatch(request.params()))
                "track_group_plan" -> success(id, planTrackGrouping(request.params()))
                "track_group" -> success(id, moveTracksIntoGroup(request.params()))
                "track_move_top_level_plan" -> success(id, planTrackTopLevelMove(request.params()))
                "track_move_top_level" -> success(id, moveTracksToTopLevel(request.params()))
                "track_delete" -> success(id, deleteTrack(request.params()))
                "scene_create" -> success(id, createScenes(request.params()))
                "scene_create_from_playing_clips" -> success(id, createSceneFromPlayingClips(request.params()))
                "scene_select_in_editor" -> success(id, selectSceneInEditor(request.params()))
                "scene_show_in_editor" -> success(id, showSceneInEditor(request.params()))
                "scene_rename" -> success(id, renameScene(request.params()))
                "scene_set_color" -> success(id, setSceneColor(request.params()))
                "scene_duplicate" -> success(id, duplicateScene(request.params()))
                "scene_move" -> success(id, moveScene(request.params()))
                "scene_copy_batch_plan" -> success(id, planSceneBatchCopy(request.params()))
                "scene_copy_batch" -> success(id, copyScenesBatch(request.params()))
                "scene_move_batch_plan" -> success(id, planSceneBatchMove(request.params()))
                "scene_move_batch" -> success(id, moveScenesBatch(request.params()))
                "scene_delete" -> success(id, deleteScene(request.params()))
                "cue_marker_create" -> success(id, createCueMarker(request.params()))
                "cue_marker_rename" -> success(id, renameCueMarker(request.params()))
                "cue_marker_move" -> success(id, moveCueMarker(request.params()))
                "cue_marker_launch" -> success(id, launchCueMarker(request.params()))
                "cue_marker_delete" -> success(id, deleteCueMarker(request.params()))
                "launcher_launch_scene" -> success(id, launchScene(request.params()))
                "launcher_launch_clip" -> success(id, launchLauncherClip(request.params()))
                "launcher_launch_last_track_clip" -> success(id, launchLastTrackLauncherClip(request.params()))
                "launcher_release_scene" -> success(id, releaseSceneLaunch(request.params()))
                "launcher_release_clip" -> success(id, releaseLauncherClipLaunch(request.params()))
                "launcher_stop_track" -> success(id, stopTrackLauncher(request.params()))
                "launcher_record_clip" -> success(id, recordLauncherClip(request.params()))
                "launcher_select_slot" -> success(id, selectLauncherSlot(request.params()))
                "launcher_show_slot_in_editor" -> success(id, showLauncherSlotInEditor(request.params()))
                "launcher_create_clip_at_or_after" ->
                    success(id, createLauncherClipAtOrAfter(request.params()))
                "launcher_record_clip_at_or_after" ->
                    success(id, recordLauncherClipAtOrAfter(request.params()))
                "launcher_select_absolute_slot" -> success(id, selectAbsoluteLauncherSlot(request.params()))
                "launcher_duplicate_clip_unspecified" ->
                    success(id, duplicateLauncherClipUnspecified(request.params()))
                "launcher_copy_clip" -> success(id, copyLauncherClip(request.params()))
                "launcher_move_clip" -> success(id, moveLauncherClip(request.params()))
                "launcher_delete_clip" -> success(id, deleteLauncherClip(request.params()))
                "launcher_set_clip_color" -> success(id, setLauncherClipColor(request.params()))
                "launcher_stop" -> success(id, stopLauncher(request.paramsOrEmpty()))
                "launcher_return_all_to_arrangement" -> success(id, returnAllToArrangement())
                "track_return_to_arrangement" -> success(id, returnTrackToArrangement(request.params()))
                "transport_play" -> success(id, runAction("transport_play") { transportCommands.play() })
                "transport_continue" -> success(id, continueTransport(request.params()))
                "transport_restart" -> success(id, restartTransport(request.params()))
                "transport_jump_to_play_start" -> success(id, jumpTransportToPlayStart(request.params()))
                "transport_stop" -> success(id, runAction("transport_stop") { transportCommands.stop() })
                "transport_record" -> success(id, startRecording(request.params()))
                "master_recording_start" -> success(id, startMasterRecording(request.params()))
                "master_recording_stop" -> success(id, stopMasterRecording(request.params()))
                "transport_set_tempo" -> success(id, setTempo(request.params()))
                "transport_set_position" -> success(id, setPosition(request.params()))
                "transport_set" -> success(id, setTransport(request.params()))
                "transport_set_automation_write" -> success(id, setAutomationWrite(request.params()))
                "transport_set_recording_quantization" -> success(id, setRecordingQuantization(request.params()))
                "application_set_audio_engine" -> success(id, setAudioEngine(request.params()))
                "launcher_prepare_clip" -> success(id, prepareLauncherClip(request.params()))
                "track_set_mixer" -> success(id, setTrackMixer(request.params()))
                "track_audition_notes" -> success(id, auditionTrackNotes(request.params()))
                "track_stop_note_audition" -> success(id, stopTrackNoteAudition(request.params()))
                "track_set_color" -> success(id, setTrackColor(request.params()))
                "track_set_group_expanded" -> success(id, setTrackGroupExpanded(request.params()))
                "track_navigate_ui" -> success(id, navigateTrackUi(request.params()))
                "track_group_enter" -> success(id, enterTrackGroup(request.params()))
                "track_group_navigate_parent" -> success(id, navigateToParentTrackGroup(request.params()))
                "tracks_set_mixer" -> success(id, setTracksMixer(request.params()))
                "track_set_performance_routing" -> success(id, setTrackPerformanceRouting(request.params()))
                "track_set_send" -> success(id, setTrackSend(request.params()))
                "device_insert" -> success(id, insertDevice(request.params()))
                "device_replace" -> success(id, replaceDevice(request.params()))
                "device_focus_parameters" -> success(id, focusDeviceParameters(request.params()))
                "device_set_remote_control" -> success(id, setDeviceRemoteControl(request.params()))
                "device_manage_remote_control_automation" ->
                    success(id, manageDeviceRemoteControlAutomation(request.params()))
                "device_set_direct_parameter" -> success(id, setDeviceDirectParameter(request.params()))
                "device_set_direct_parameter_page" -> success(id, setDeviceDirectParameterPage(request.params()))
                "device_set_preset_filter" -> success(id, setDevicePresetFilter(request.params()))
                "device_load_preset" -> success(id, loadDevicePreset(request.params()))
                "device_set_nested_bank_page" -> success(id, setDeviceNestedBankPage(request.params()))
                "device_set_nested_device_page" -> success(id, setDeviceNestedDevicePage(request.params()))
                "device_set_nested_channel_mixer" -> success(id, setDeviceNestedChannelMixer(request.params()))
                "device_nested_focus_parameters" -> success(id, focusNestedDeviceParameters(request.params()))
                "device_nested_set_remote_control" -> success(id, setNestedDeviceRemoteControl(request.params()))
                "device_nested_manage_remote_control_automation" ->
                    success(id, manageNestedDeviceRemoteControlAutomation(request.params()))
                "device_nested_set_direct_parameter" ->
                    success(id, setNestedDeviceDirectParameter(request.params()))
                "device_nested_set_direct_parameter_page" ->
                    success(id, setNestedDeviceDirectParameterPage(request.params()))
                "device_nested_set_preset_filter" -> success(id, setNestedDevicePresetFilter(request.params()))
                "device_nested_load_preset" -> success(id, loadNestedDevicePreset(request.params()))
                "device_set_active_chain" -> success(id, setDeviceActiveChain(request.params()))
                "device_nested_set_active_chain" -> success(id, setNestedDeviceActiveChain(request.params()))
                "device_nested_set_ui" -> success(id, setNestedDeviceUi(request.params()))
                "device_nested_copy_to_chain" -> success(id, copyNestedDeviceToChain(request.params()))
                "device_nested_move_to_chain" -> success(id, moveNestedDeviceToChain(request.params()))
                "device_copy_to_chain" -> success(id, copyTopLevelDeviceToChain(request.params()))
                "device_move_to_chain" -> success(id, moveTopLevelDeviceToChain(request.params()))
                "device_move_batch_plan" -> success(id, planTopLevelDeviceBatchMove(request.params()))
                "device_move_batch" -> success(id, moveTopLevelDevicesBatch(request.params()))
                "device_nested_insert" -> success(id, insertNestedDevice(request.params()))
                "device_nested_replace" -> success(id, replaceNestedDevice(request.params()))
                "device_nested_set_enabled" -> success(id, setNestedDeviceEnabled(request.params()))
                "device_nested_duplicate" -> success(id, duplicateNestedDevice(request.params()))
                "device_nested_move" -> success(id, moveNestedDevice(request.params()))
                "device_nested_delete" -> success(id, deleteNestedDevice(request.params()))
                "popup_browser_open" -> success(id, openPopupBrowser(request.params()))
                "popup_browser_set_content_type" -> success(id, setPopupBrowserContentType(request.params()))
                "popup_browser_set_filter" -> success(id, setPopupBrowserFilter(request.params()))
                "popup_browser_set_page" -> success(id, setPopupBrowserPage(request.params()))
                "popup_browser_set_result" -> success(id, setPopupBrowserResult(request.params()))
                "popup_browser_set_audition" -> success(id, setPopupBrowserAudition(request.params()))
                "popup_browser_commit" -> success(id, commitPopupBrowser(request.params()))
                "popup_browser_cancel" -> success(id, cancelPopupBrowser(request.params()))
                "device_set_enabled" -> success(id, setDeviceEnabled(request.params()))
                "device_set_ui" -> success(id, setDeviceUi(request.params()))
                "device_duplicate" -> success(id, duplicateDevice(request.params()))
                "device_move" -> success(id, moveDevice(request.params()))
                "device_delete" -> success(id, deleteDevice(request.params()))
                "clip_set_launcher_properties" -> success(id, setLauncherClipProperties(request.params()))
                "launcher_clip_write_notes" -> success(id, writeSelectedLauncherClipNotes(request.params()))
                "clip_edit_launcher_notes" -> success(id, editLauncherNotes(request.params()))
                "clip_transform_launcher" -> success(id, transformLauncherClip(request.params()))
                "clip_duplicate_launcher_content" -> success(id, duplicateLauncherClipContent(request.params()))
                "arranger_clip_show_in_editor" -> success(id, showSelectedArrangerClipInEditor(request.params()))
                "arranger_clip_duplicate_unspecified" ->
                    success(id, duplicateSelectedArrangerClipUnspecified(request.params()))
                "arranger_clip_set_properties" ->
                    success(id, setSelectedArrangerClipProperties(request.params()))
                "arranger_clip_edit_notes" -> success(id, editSelectedArrangerClipNotes(request.params()))
                "arranger_clip_transform" -> success(id, transformSelectedArrangerClip(request.params()))
                "arranger_clip_duplicate_content" ->
                    success(id, duplicateSelectedArrangerClipContent(request.params()))
                "arranger_clip_write_notes" -> success(id, writeSelectedArrangerClipNotes(request.params()))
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
        addProperty("version", "0.54.0")
        addProperty("apiVersion", 25)
    }

    private fun transportResult(): JsonObject {
        val snapshot = transportSnapshot()
        return JsonObject().apply {
            addProperty("playing", snapshot.playing)
            addProperty("recording", snapshot.recording)
            addProperty("tempo", snapshot.tempo)
            addProperty("positionBeats", snapshot.positionBeats)
            addProperty("positionSeconds", snapshot.positionSeconds)
            addProperty("arrangerOverdubEnabled", snapshot.arrangerOverdubEnabled)
            addProperty("launcherOverdubEnabled", snapshot.launcherOverdubEnabled)
            addProperty("automationWriteMode", snapshot.automationWriteMode)
            addProperty("arrangerAutomationWriteEnabled", snapshot.arrangerAutomationWriteEnabled)
            addProperty("launcherAutomationWriteEnabled", snapshot.launcherAutomationWriteEnabled)
            addProperty("automationOverrideActive", snapshot.automationOverrideActive)
            addProperty("audioEngineActive", snapshot.audioEngineActive)
            addProperty("recordQuantizationGrid", snapshot.recordQuantizationGrid)
            addProperty("recordQuantizeNoteLength", snapshot.recordQuantizeNoteLength)
            addProperty("loopEnabled", snapshot.loopEnabled)
            addProperty("loopStartBeats", snapshot.loopStartBeats)
            addProperty("loopDurationBeats", snapshot.loopDurationBeats)
            addProperty("punchInEnabled", snapshot.punchInEnabled)
            addProperty("punchOutEnabled", snapshot.punchOutEnabled)
            addProperty("punchInPositionBeats", snapshot.punchInPositionBeats)
            addProperty("punchOutPositionBeats", snapshot.punchOutPositionBeats)
            addProperty("metronomeEnabled", snapshot.metronomeEnabled)
            addProperty("metronomeTicksEnabled", snapshot.metronomeTicksEnabled)
            addProperty("metronomeVolumeNormalized", snapshot.metronomeVolumeNormalized)
            addProperty("preRoll", snapshot.preRoll)
            addProperty("timeSignatureNumerator", snapshot.timeSignatureNumerator)
            addProperty("timeSignatureDenominator", snapshot.timeSignatureDenominator)
            addProperty("fillModeActive", snapshot.fillModeActive)
            addProperty("defaultLaunchQuantization", snapshot.defaultLaunchQuantization)
            addProperty("metronomeAudibleDuringPreRoll", snapshot.metronomeAudibleDuringPreRoll)
            addProperty("playStartPositionBeats", snapshot.playStartPositionBeats)
            addProperty("playStartPositionSeconds", snapshot.playStartPositionSeconds)
            addProperty("crossfadeNormalized", snapshot.crossfadeNormalized)
            addProperty("crossfadeRaw", snapshot.crossfadeRaw)
            addProperty("crossfadeDisplay", snapshot.crossfadeDisplay)
            addProperty("clipLauncherPostRecordingAction", snapshot.clipLauncherPostRecordingAction)
            addProperty(
                "clipLauncherPostRecordingTimeOffsetBeats",
                snapshot.clipLauncherPostRecordingTimeOffsetBeats,
            )
        }
    }

    private fun grooveResult(): JsonObject = gson.toJsonTree(grooveSnapshot()).asJsonObject

    private fun selectedClipsResult(): JsonObject {
        val snapshot = clipSelectionSnapshot()
        return JsonObject().apply {
            addProperty("launcherExists", snapshot.launcherExists)
            addProperty("arrangerExists", snapshot.arrangerExists)
            addNullableInt("launcherTrackIndex", snapshot.launcherTrackIndex)
            addNullableInt("launcherSceneIndex", snapshot.launcherSceneIndex)
            add("launcherTrack", gson.toJsonTree(snapshot.launcherTrack))
            add("arrangerTrack", gson.toJsonTree(snapshot.arrangerTrack))
            add("launcherProperties", gson.toJsonTree(snapshot.launcherProperties))
            add("arrangerProperties", gson.toJsonTree(snapshot.arrangerProperties))
        }
    }

    private fun applicationActionsResult(params: JsonObject): JsonObject {
        val startIndex = params.optionalInteger("startIndex", 0)
        requireInRange(startIndex, 0, MAX_APPLICATION_ACTION_INDEX, "startIndex")
        val snapshot = applicationActionsSnapshot()
        if (!snapshot.ready) throw InvalidStateException("Application action catalog is not ready yet")
        if (startIndex > snapshot.totalActionCount) {
            throw InvalidParamsException(
                "startIndex must not exceed totalActionCount ${snapshot.totalActionCount}",
            )
        }
        val actions = snapshot.actions.drop(startIndex).take(APPLICATION_ACTION_PAGE_CAPACITY)
        return JsonObject().apply {
            addProperty("ready", true)
            addProperty("totalActionCount", snapshot.totalActionCount)
            addProperty("pageStartIndex", startIndex)
            addProperty("pageCapacity", APPLICATION_ACTION_PAGE_CAPACITY)
            addProperty("pageTruncated", startIndex + actions.size < snapshot.totalActionCount)
            add("actions", gson.toJsonTree(actions))
        }
    }

    private fun invokeApplicationAction(params: JsonObject): JsonObject {
        val request = ApplicationActionInvokeRequest(
            actionId = params.requiredNonBlankString("actionId"),
            expectedName = params.requiredNonBlankString("expectedName"),
            expectedCategoryId = params.requiredNonBlankString("expectedCategoryId"),
            expectedCategoryName = params.requiredNonBlankString("expectedCategoryName"),
            expectedMenuItemText = params.requiredString("expectedMenuItemText"),
        )
        requireMaxLength(request.actionId, MAX_APPLICATION_ACTION_TEXT_LENGTH, "actionId")
        requireMaxLength(request.expectedName, MAX_APPLICATION_ACTION_TEXT_LENGTH, "expectedName")
        requireMaxLength(request.expectedCategoryId, MAX_APPLICATION_ACTION_TEXT_LENGTH, "expectedCategoryId")
        requireMaxLength(request.expectedCategoryName, MAX_APPLICATION_ACTION_TEXT_LENGTH, "expectedCategoryName")
        requireMaxLength(request.expectedMenuItemText, MAX_APPLICATION_ACTION_TEXT_LENGTH, "expectedMenuItemText")
        if (!params.requiredBoolean("confirmInvoke")) {
            throw InvalidParamsException("confirmInvoke must be true")
        }
        if (!params.requiredBoolean("confirmUiContextDependent")) {
            throw InvalidParamsException("confirmUiContextDependent must be true")
        }
        val catalog = applicationActionsSnapshot()
        if (!catalog.ready) throw InvalidStateException("Application action catalog is not ready yet")
        val action = catalog.actions.firstOrNull { it.id == request.actionId }
            ?: throw InvalidStateException("Application action '${request.actionId}' is not available")
        if (
            action.name != request.expectedName ||
            action.categoryId != request.expectedCategoryId ||
            action.categoryName != request.expectedCategoryName ||
            action.menuItemText != request.expectedMenuItemText
        ) {
            throw InvalidStateException("Application action identity no longer matches the catalog snapshot")
        }
        val accepted = runProjectValue { projectCommands.invokeApplicationAction(request) }
        return actionResult("action_invoke").apply {
            addProperty("actionId", accepted.id)
            addProperty("name", accepted.name)
            addProperty("categoryId", accepted.categoryId)
            addProperty("categoryName", accepted.categoryName)
            addProperty("menuItemText", accepted.menuItemText)
            addProperty("uiContextDependent", true)
        }
    }

    private fun projectResult(): JsonObject = gson.toJsonTree(projectSnapshot()).asJsonObject

    private fun projectTracksResult(): JsonObject = projectResult()

    private fun masterResult(): JsonObject = gson.toJsonTree(projectSnapshot().master).asJsonObject

    private fun vuMeterHistoryResult(params: JsonObject): JsonObject {
        val maximumFrames = params.optionalInteger("maximumFrames", DEFAULT_VU_HISTORY_RETURN_FRAMES)
        requireInRange(maximumFrames, 1, MAX_VU_HISTORY_RETURN_FRAMES, "maximumFrames")
        val afterSequence = params.optionalNonNegativeLong("afterSequence")
        val requestedChannelIds = params.optionalUniqueNonBlankStringArray(
            "trackChannelIds",
            PROJECT_TRACK_CAPACITY,
        )
        val includeMaster = params.optionalBoolean("includeMaster", true)
        val history = vuMeterHistorySnapshot()
        val eligible = afterSequence?.let { sequence ->
            history.frames.filter { it.sequence > sequence }
        } ?: history.frames
        val selectedFrames = if (afterSequence == null) {
            eligible.takeLast(maximumFrames)
        } else {
            eligible.take(maximumFrames)
        }.map { frame ->
            frame.copy(
                master = frame.master.takeIf { includeMaster },
                tracks = requestedChannelIds?.let { channelIds ->
                    frame.tracks.filter { it.channelId in channelIds }
                } ?: frame.tracks,
            )
        }
        val oldestSequence = history.oldestAvailableSequence
        val latestFrame = history.frames.lastOrNull()
        return JsonObject().apply {
            addProperty("ready", history.ready)
            addProperty("range", history.range)
            addProperty("rangeMaximumValue", history.range - 1)
            addProperty("sampleIntervalMilliseconds", history.sampleIntervalMilliseconds)
            addProperty("historyCapacity", history.capacity)
            addProperty("extensionUptimeMilliseconds", history.extensionUptimeMilliseconds)
            addNullableLong("oldestAvailableSequence", oldestSequence)
            addProperty("latestSequence", history.latestSequence)
            addProperty("framesDroppedByBuffer", history.framesDropped)
            addNullableLong("requestedAfterSequence", afterSequence)
            addProperty(
                "historyGap",
                afterSequence != null && oldestSequence != null && afterSequence < oldestSequence - 1,
            )
            addProperty("framesTruncatedByRequest", eligible.size > selectedFrames.size)
            addProperty("returnedFrameCount", selectedFrames.size)
            addNullableLong("firstReturnedSequence", selectedFrames.firstOrNull()?.sequence)
            addNullableLong("lastReturnedSequence", selectedFrames.lastOrNull()?.sequence)
            addNullableLong(
                "latestCaptureAgeMilliseconds",
                latestFrame?.let {
                    (history.extensionUptimeMilliseconds - it.capturedAtMilliseconds).coerceAtLeast(0)
                },
            )
            addProperty("timestampsMonotonicSinceExtensionStart", true)
            addProperty("rangeValuesAreScaledNotDecibels", true)
            addProperty("decibelConversionSupported", false)
            addProperty("includeMaster", includeMaster)
            add("requestedTrackChannelIds", gson.toJsonTree(requestedChannelIds ?: emptyList<String>()))
            add("frames", gson.toJsonTree(selectedFrames))
            add("summary", vuMeterSummary(selectedFrames, history.range))
        }
    }

    private class VuMeterSummaryAccumulator(
        var channel: VuMeterChannelSnapshot,
    ) {
        var observedFrameCount = 0
        var readyFrameCount = 0
        var activeFrameCount = 0
        var rangeCeilingHitFrameCount = 0
        var maximumPeakLeft = 0
        var maximumPeakRight = 0
        var maximumPeakLeftNormalized = 0.0
        var maximumPeakRightNormalized = 0.0
        var rmsLeftNormalizedTotal = 0.0
        var rmsRightNormalizedTotal = 0.0

        fun observe(snapshot: VuMeterChannelSnapshot, rangeMaximumValue: Int) {
            channel = snapshot
            observedFrameCount++
            val level = snapshot.level
            if (!level.ready) return
            readyFrameCount++
            maximumPeakLeft = maxOf(maximumPeakLeft, level.peakLeft)
            maximumPeakRight = maxOf(maximumPeakRight, level.peakRight)
            maximumPeakLeftNormalized = maxOf(maximumPeakLeftNormalized, level.peakLeftNormalized)
            maximumPeakRightNormalized = maxOf(maximumPeakRightNormalized, level.peakRightNormalized)
            rmsLeftNormalizedTotal += level.rmsLeftNormalized
            rmsRightNormalizedTotal += level.rmsRightNormalized
            if (level.peakLeft > 0 || level.peakRight > 0 || level.rmsLeft > 0 || level.rmsRight > 0) {
                activeFrameCount++
            }
            if (level.peakLeft >= rangeMaximumValue || level.peakRight >= rangeMaximumValue) {
                rangeCeilingHitFrameCount++
            }
        }

        fun result(): JsonObject = JsonObject().apply {
            channel.observedBankIndex?.let { addProperty("observedBankIndex", it) }
            addProperty("channelId", channel.channelId)
            addProperty("name", channel.name)
            addProperty("observedFrameCount", observedFrameCount)
            addProperty("readyFrameCount", readyFrameCount)
            addProperty("activeFrameCount", activeFrameCount)
            addProperty("rangeCeilingHitFrameCount", rangeCeilingHitFrameCount)
            addProperty("maximumPeakLeft", maximumPeakLeft)
            addProperty("maximumPeakRight", maximumPeakRight)
            addProperty("maximumPeakLeftNormalized", maximumPeakLeftNormalized)
            addProperty("maximumPeakRightNormalized", maximumPeakRightNormalized)
            addProperty(
                "averageRmsLeftNormalized",
                if (readyFrameCount == 0) 0.0 else rmsLeftNormalizedTotal / readyFrameCount,
            )
            addProperty(
                "averageRmsRightNormalized",
                if (readyFrameCount == 0) 0.0 else rmsRightNormalizedTotal / readyFrameCount,
            )
        }
    }

    private fun vuMeterSummary(frames: List<VuMeterFrameSnapshot>, range: Int): JsonObject {
        var master: VuMeterSummaryAccumulator? = null
        val tracks = linkedMapOf<String, VuMeterSummaryAccumulator>()
        frames.forEach { frame ->
            frame.master?.let { channel ->
                val accumulator = master ?: VuMeterSummaryAccumulator(channel).also { master = it }
                accumulator.observe(channel, range - 1)
            }
            frame.tracks.forEach { channel ->
                tracks.getOrPut(channel.channelId) { VuMeterSummaryAccumulator(channel) }
                    .observe(channel, range - 1)
            }
        }
        return JsonObject().apply {
            add("master", master?.result() ?: JsonNull.INSTANCE)
            add("tracks", JsonArray().apply { tracks.values.forEach { add(it.result()) } })
            addProperty("rangeCeilingMeansObservedScaleMaximumNotProvenAudioClipping", true)
        }
    }

    private fun sendTargetChangesResult(params: JsonObject): JsonObject {
        val maximumChanges = params.optionalInteger(
            "maximumChanges",
            DEFAULT_SEND_TARGET_CHANGE_RETURN_COUNT,
        )
        requireInRange(maximumChanges, 1, MAX_SEND_TARGET_CHANGE_RETURN_COUNT, "maximumChanges")
        val afterRevision = params.optionalNonNegativeLong("afterRevision")
        val requestedChannelIds = params.optionalUniqueNonBlankStringArray(
            "trackChannelIds",
            PROJECT_TRACK_CAPACITY,
        )
        val includeInitialObservations = params.optionalBoolean("includeInitialObservations", true)
        val feed = sendTargetChangeFeedSnapshot()
        val afterFiltered = afterRevision?.let { revision ->
            feed.changes.filter { it.revision > revision }
        } ?: feed.changes
        val eligible = afterFiltered.filter { change ->
            (includeInitialObservations || change.kind != "target_observed") &&
                (requestedChannelIds == null || change.trackChannelId in requestedChannelIds)
        }
        val selectedChanges = if (afterRevision == null) {
            eligible.takeLast(maximumChanges)
        } else {
            eligible.take(maximumChanges)
        }
        val oldestRevision = feed.oldestAvailableRevision
        val latestChange = feed.changes.lastOrNull()
        return JsonObject().apply {
            addProperty("capacity", feed.capacity)
            addProperty("extensionUptimeMilliseconds", feed.extensionUptimeMilliseconds)
            addNullableLong("oldestAvailableRevision", oldestRevision)
            addProperty("latestRevision", feed.latestRevision)
            addProperty("changesDroppedByBuffer", feed.changesDropped)
            addNullableLong("requestedAfterRevision", afterRevision)
            addProperty(
                "historyGap",
                afterRevision != null && oldestRevision != null && afterRevision < oldestRevision - 1,
            )
            addProperty("changesTruncatedByRequest", eligible.size > selectedChanges.size)
            addProperty("returnedChangeCount", selectedChanges.size)
            addNullableLong("firstReturnedRevision", selectedChanges.firstOrNull()?.revision)
            addNullableLong("lastReturnedRevision", selectedChanges.lastOrNull()?.revision)
            addNullableLong(
                "latestChangeAgeMilliseconds",
                latestChange?.let {
                    (feed.extensionUptimeMilliseconds - it.observedAtMilliseconds).coerceAtLeast(0)
                },
            )
            addProperty("timestampsMonotonicSinceExtensionStart", true)
            addProperty("targetStableIdSupported", false)
            add(
                "targetIdentityFields",
                gson.toJsonTree(listOf("name", "colorRed", "colorGreen", "colorBlue")),
            )
            addProperty("includeInitialObservations", includeInitialObservations)
            add("requestedTrackChannelIds", gson.toJsonTree(requestedChannelIds ?: emptyList<String>()))
            add("changes", gson.toJsonTree(selectedChanges))
        }
    }

    private fun projectChangesResult(params: JsonObject): JsonObject {
        val maximumChanges = params.optionalInteger(
            "maximumChanges",
            DEFAULT_PROJECT_CHANGE_RETURN_COUNT,
        )
        requireInRange(maximumChanges, 1, MAX_PROJECT_CHANGE_RETURN_COUNT, "maximumChanges")
        val afterRevision = params.optionalNonNegativeLong("afterRevision")
        val requestedDomains = params.optionalUniqueNonBlankStringArray(
            "domains",
            PROJECT_CHANGE_DOMAINS.size,
        )
        requestedDomains?.forEach { domain ->
            if (domain !in PROJECT_CHANGE_DOMAINS) {
                throw InvalidParamsException(
                    "domains contains unsupported value '$domain'; supported domains are " +
                        PROJECT_CHANGE_DOMAINS.joinToString(", "),
                )
            }
        }
        val includeBaseline = params.optionalBoolean("includeBaseline", true)
        val feed = projectChangeFeedSnapshot()
        val afterFiltered = afterRevision?.let { revision ->
            feed.changes.filter { it.revision > revision }
        } ?: feed.changes
        val eligible = afterFiltered.filter { change ->
            (includeBaseline || change.kind != "baseline_observed") &&
                (requestedDomains == null || change.domains.any { it in requestedDomains })
        }
        val selectedChanges = if (afterRevision == null) {
            eligible.takeLast(maximumChanges)
        } else {
            eligible.take(maximumChanges)
        }
        val oldestRevision = feed.oldestAvailableRevision
        val latestChange = feed.changes.lastOrNull()
        val changesTruncated = eligible.size > selectedChanges.size
        val nextAfterRevision = if (changesTruncated && selectedChanges.isNotEmpty()) {
            selectedChanges.last().revision
        } else {
            feed.latestRevision
        }
        val latestPublishedObservationRevision = latestChange?.sourceObservationRevision ?: 0L
        return JsonObject().apply {
            addProperty("capacity", feed.capacity)
            addProperty("coalescingIntervalMilliseconds", feed.coalescingIntervalMilliseconds)
            addProperty("extensionUptimeMilliseconds", feed.extensionUptimeMilliseconds)
            addProperty("currentObservationRevision", feed.currentObservationRevision)
            addProperty("latestPublishedObservationRevision", latestPublishedObservationRevision)
            addProperty(
                "pendingObservationChanges",
                feed.currentObservationRevision > latestPublishedObservationRevision,
            )
            addNullableLong("oldestAvailableRevision", oldestRevision)
            addProperty("latestRevision", feed.latestRevision)
            addProperty("changesDroppedByBuffer", feed.changesDropped)
            addNullableLong("requestedAfterRevision", afterRevision)
            addProperty(
                "historyGap",
                afterRevision != null && oldestRevision != null && afterRevision < oldestRevision - 1,
            )
            addProperty("changesTruncatedByRequest", changesTruncated)
            addProperty("returnedChangeCount", selectedChanges.size)
            addNullableLong("firstReturnedRevision", selectedChanges.firstOrNull()?.revision)
            addNullableLong("lastReturnedRevision", selectedChanges.lastOrNull()?.revision)
            addProperty("nextAfterRevision", nextAfterRevision)
            addProperty("caughtUp", nextAfterRevision >= feed.latestRevision)
            addNullableLong(
                "latestChangeAgeMilliseconds",
                latestChange?.let {
                    (feed.extensionUptimeMilliseconds - it.observedAtMilliseconds).coerceAtLeast(0)
                },
            )
            addProperty("timestampsMonotonicSinceExtensionStart", true)
            addProperty("bridgeGenerated", true)
            addProperty("nativeBitwigProjectRevision", false)
            addProperty("coalesced", true)
            addProperty("includeBaseline", includeBaseline)
            add("supportedDomains", gson.toJsonTree(PROJECT_CHANGE_DOMAINS))
            add("requestedDomains", gson.toJsonTree(requestedDomains ?: emptySet<String>()))
            add("changes", gson.toJsonTree(selectedChanges))
        }
    }

    private fun masterRecordingResult(): JsonObject =
        gson.toJsonTree(projectSnapshot().masterRecording).asJsonObject

    private fun startMasterRecording(params: JsonObject): JsonObject {
        val expectedProjectName = params.requiredString("expectedProjectName")
        requireMaxLength(expectedProjectName, MAX_OBJECT_NAME_LENGTH, "expectedProjectName")
        if (params.requiredBoolean("expectedActive")) {
            throw InvalidParamsException("expectedActive must be false when starting Master Recording")
        }
        if (!params.requiredBoolean("confirmStart")) {
            throw InvalidParamsException("confirmStart must be true")
        }
        val project = readyProjectSnapshot()
        if (project.projectName != expectedProjectName) {
            throw InvalidStateException("Project name no longer matches expectedProjectName")
        }
        val recording = project.masterRecording
        if (!recording.ready) throw InvalidStateException("Master Recording state is not ready yet")
        if (recording.active) throw InvalidStateException("Master Recording is already active")
        runProjectValue { masterRecordingCommands.start() }
        return actionResult("master_recording_start").apply {
            addProperty("projectName", project.projectName)
            addProperty("previousActive", recording.active)
            addProperty("requestedActive", true)
            addProperty("previousDurationMilliseconds", recording.durationMilliseconds)
            addProperty("recordsProjectMasterOutput", true)
            addProperty("transportControlled", false)
            addProperty("outputPathAvailable", false)
            addProperty("verificationRequired", true)
        }
    }

    private fun stopMasterRecording(params: JsonObject): JsonObject {
        val expectedProjectName = params.requiredString("expectedProjectName")
        requireMaxLength(expectedProjectName, MAX_OBJECT_NAME_LENGTH, "expectedProjectName")
        if (!params.requiredBoolean("expectedActive")) {
            throw InvalidParamsException("expectedActive must be true when stopping Master Recording")
        }
        val expectedMinimumDurationMilliseconds = params.requiredInteger("expectedMinimumDurationMilliseconds")
        requireInRange(
            expectedMinimumDurationMilliseconds,
            0,
            MAX_MASTER_RECORDING_DURATION_MILLISECONDS,
            "expectedMinimumDurationMilliseconds",
        )
        if (!params.requiredBoolean("confirmStop")) {
            throw InvalidParamsException("confirmStop must be true")
        }
        val project = readyProjectSnapshot()
        if (project.projectName != expectedProjectName) {
            throw InvalidStateException("Project name no longer matches expectedProjectName")
        }
        val recording = project.masterRecording
        if (!recording.ready) throw InvalidStateException("Master Recording state is not ready yet")
        if (!recording.active) throw InvalidStateException("Master Recording is not active")
        if (recording.durationMilliseconds < expectedMinimumDurationMilliseconds) {
            throw InvalidStateException(
                "Master Recording duration ${recording.durationMilliseconds} ms is below " +
                    "expectedMinimumDurationMilliseconds $expectedMinimumDurationMilliseconds",
            )
        }
        runProjectValue { masterRecordingCommands.stop() }
        return actionResult("master_recording_stop").apply {
            addProperty("projectName", project.projectName)
            addProperty("previousActive", recording.active)
            addProperty("requestedActive", false)
            addProperty("acceptedDurationMilliseconds", recording.durationMilliseconds)
            addProperty("expectedMinimumDurationMilliseconds", expectedMinimumDurationMilliseconds)
            addProperty("recordsProjectMasterOutput", true)
            addProperty("transportControlled", false)
            addProperty("outputPathAvailable", false)
            addProperty("verificationRequired", true)
        }
    }

    private fun undoProject(): JsonObject {
        val snapshot = readyProjectSnapshot()
        if (!snapshot.canUndo) throw InvalidStateException("Bitwig has no project action to undo")
        return runProjectAction("project_undo") { projectCommands.undo() }
    }

    private fun redoProject(): JsonObject {
        val snapshot = readyProjectSnapshot()
        if (!snapshot.canRedo) throw InvalidStateException("Bitwig has no project action to redo")
        return runProjectAction("project_redo") { projectCommands.redo() }
    }

    private fun setTrackPage(params: JsonObject): JsonObject {
        val startIndex = params.requiredInteger("startIndex")
        val snapshot = readyProjectSnapshot()
        val maxStartIndex = (snapshot.totalTrackCount - snapshot.trackCapacity).coerceAtLeast(0)
        requireInRange(startIndex, 0, maxStartIndex, "startIndex")
        val changed = startIndex != snapshot.trackScrollPosition
        runProjectValue { projectCommands.setTrackBankPage(startIndex) }
        return actionResult("track_set_page").apply {
            addProperty("requestedStartIndex", startIndex)
            addProperty("previousStartIndex", snapshot.trackScrollPosition)
            addProperty("maxStartIndex", maxStartIndex)
            addProperty("windowCapacity", snapshot.trackCapacity)
            addProperty("windowRefreshPending", changed)
            addProperty("observationOnly", true)
        }
    }

    private fun setMasterMixer(params: JsonObject): JsonObject {
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val volumeNormalized = params.optionalFiniteNumber("volumeNormalized")
        val panNormalized = params.optionalFiniteNumber("panNormalized")
        val muted = params.optionalBoolean("muted")
        val soloed = params.optionalBoolean("soloed")
        val activated = params.optionalBoolean("activated")
        volumeNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "volumeNormalized") }
        panNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "panNormalized") }
        val modifiedFields = buildList {
            if (volumeNormalized != null) add("volumeNormalized")
            if (panNormalized != null) add("panNormalized")
            if (muted != null) add("muted")
            if (soloed != null) add("soloed")
            if (activated != null) add("activated")
        }
        if (modifiedFields.isEmpty()) {
            throw InvalidParamsException("At least one Master mixer field must be provided")
        }
        val master = readyProjectSnapshot().master
        if (!master.ready || !master.exists || master.channelId.isBlank()) {
            throw InvalidStateException("Master track is not ready yet")
        }
        if (master.channelId != expectedChannelId) {
            throw InvalidStateException(
                "Master channelId mismatch: expected $expectedChannelId but found ${master.channelId}",
            )
        }
        val acceptedChannelId = runProjectValue {
            projectCommands.setMasterMixer(
                MasterMixerUpdateRequest(
                    expectedChannelId,
                    volumeNormalized,
                    panNormalized,
                    muted,
                    soloed,
                    activated,
                ),
            )
        }
        return actionResult("master_set_mixer").apply {
            addProperty("channelId", acceptedChannelId)
            add("modifiedFields", gson.toJsonTree(modifiedFields))
            add("changes", JsonObject().apply {
                volumeNormalized?.let { addProperty("volumeNormalized", it) }
                panNormalized?.let { addProperty("panNormalized", it) }
                muted?.let { addProperty("muted", it) }
                soloed?.let { addProperty("soloed", it) }
                activated?.let { addProperty("activated", it) }
            })
        }
    }

    private fun setMasterColor(params: JsonObject): JsonObject {
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val (red, green, blue) = requiredRgbColor(params)
        val master = readyProjectSnapshot().master
        if (!master.ready || !master.exists || master.channelId.isBlank()) {
            throw InvalidStateException("Master track is not ready yet")
        }
        if (master.channelId != expectedChannelId) {
            throw InvalidStateException(
                "Master channelId mismatch: expected $expectedChannelId but found ${master.channelId}",
            )
        }
        val channelId = runProjectValue {
            projectCommands.setMasterColor(MasterColorUpdateRequest(expectedChannelId, red, green, blue))
        }
        return colorActionResult("master_set_color", channelId, red, green, blue)
    }

    private fun insertMasterDevice(params: JsonObject): JsonObject {
        val expectedMasterChannelId = params.requiredNonBlankString("expectedMasterChannelId")
        val provider = parseDeviceProvider(params.requiredString("provider"))
        val location = parseDeviceInsertionLocation(params.requiredString("location"))
        val suppliedId = params.requiredNonBlankString("deviceId")
        requireMaxLength(suppliedId, MAX_DEVICE_ID_LENGTH, "deviceId")
        val deviceId = normalizeDeviceId(provider, suppliedId)
        val master = readyMasterSnapshot(expectedMasterChannelId)
        val channelId = runProjectValue {
            masterDeviceCommands.insertDevice(
                MasterDeviceInsertRequest(expectedMasterChannelId, provider, deviceId, location),
            )
        }
        return actionResult("master_device_insert").apply {
            addProperty("channelId", channelId)
            addProperty("provider", provider.name.lowercase())
            addProperty("deviceId", deviceId)
            addProperty("location", location.name.lowercase())
            addProperty("observedDeviceCountBefore", master.deviceCount)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
            addProperty("unknownOrIncompatibleDeviceMayBeIgnored", true)
        }
    }

    private fun replaceMasterDevice(params: JsonObject): JsonObject {
        val target = masterDeviceAddressRequest(params)
        if (!params.requiredBoolean("confirmReplace")) {
            throw InvalidParamsException("confirmReplace must be true")
        }
        val provider = parseDeviceProvider(params.requiredString("provider"))
        val suppliedId = params.requiredNonBlankString("deviceId")
        requireMaxLength(suppliedId, MAX_DEVICE_ID_LENGTH, "deviceId")
        val deviceId = normalizeDeviceId(provider, suppliedId)
        validateMasterDeviceAddress(readyMasterSnapshot(target.expectedMasterChannelId), target)
        val channelId = runProjectValue {
            masterDeviceCommands.replaceDevice(MasterDeviceReplaceRequest(target, provider, deviceId))
        }
        return actionResult("master_device_replace").apply {
            addProperty("channelId", channelId)
            addProperty("replacedDeviceIndex", target.deviceIndex)
            addProperty("replacedDeviceName", target.expectedDeviceName)
            addProperty("provider", provider.name.lowercase())
            addProperty("deviceId", deviceId)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
            addProperty("unknownOrIncompatibleDeviceMayBeIgnored", true)
        }
    }

    private fun focusMasterDeviceParameters(params: JsonObject): JsonObject {
        val target = masterDeviceAddressRequest(params)
        val pageIndex = params.optionalInteger("pageIndex", 0)
        requireInRange(pageIndex, 0, MAX_DEVICE_REMOTE_CONTROL_PAGE_INDEX, "pageIndex")
        validateMasterDeviceAddress(readyMasterSnapshot(target.expectedMasterChannelId), target)
        val channelId = runProjectValue {
            masterDeviceCommands.focusParameters(MasterDeviceParameterFocusRequest(target, pageIndex))
        }
        return actionResult("master_device_focus_parameters").apply {
            addProperty("channelId", channelId)
            addProperty("deviceIndex", target.deviceIndex)
            addProperty("deviceName", target.expectedDeviceName)
            addProperty("requestedPageIndex", pageIndex)
            addProperty("parameterRefreshPending", true)
            addProperty("uiSelectionIndependent", true)
        }
    }

    private fun setMasterDeviceRemoteControl(params: JsonObject): JsonObject {
        val target = masterDeviceAddressRequest(params)
        val pageIndex = params.requiredInteger("pageIndex")
        val parameterIndex = params.requiredInteger("parameterIndex")
        requireInRange(pageIndex, 0, MAX_DEVICE_REMOTE_CONTROL_PAGE_INDEX, "pageIndex")
        requireInRange(parameterIndex, 0, DEVICE_REMOTE_CONTROL_CAPACITY - 1, "parameterIndex")
        val expectedPageName = params.requiredNonBlankString("expectedPageName")
        val expectedParameterName = params.requiredNonBlankString("expectedParameterName")
        val valueNormalized = params.requiredFiniteNumber("valueNormalized")
        requireDoubleRange(valueNormalized, 0.0, 1.0, "valueNormalized")
        val master = readyMasterSnapshot(target.expectedMasterChannelId)
        validateMasterDeviceAddress(master, target)
        val focus = readyMasterDeviceFocus(master, target)
        if (focus.requestedDeviceIndex != target.deviceIndex || focus.selectedPageIndex != pageIndex) {
            throw InvalidStateException("Master device parameter focus no longer matches the requested device and page")
        }
        if (focus.selectedPageName != expectedPageName) {
            throw InvalidStateException(
                "Master Remote Controls page name mismatch: expected '$expectedPageName' but found " +
                    "'${focus.selectedPageName}'",
            )
        }
        val parameter = focus.parameters.firstOrNull { it.index == parameterIndex }
            ?: throw InvalidStateException("Master remote control $parameterIndex is not available")
        if (parameter.name != expectedParameterName) {
            throw InvalidStateException(
                "Master remote control $parameterIndex name mismatch: expected '$expectedParameterName' but found " +
                    "'${parameter.name}'",
            )
        }
        val result = runProjectValue {
            masterDeviceCommands.setRemoteControl(
                MasterDeviceRemoteControlUpdateRequest(
                    target,
                    pageIndex,
                    expectedPageName,
                    parameterIndex,
                    expectedParameterName,
                    valueNormalized,
                ),
            )
        }
        return actionResult("master_device_set_remote_control").apply {
            addProperty("channelId", result.channelId)
            addProperty("deviceIndex", target.deviceIndex)
            addProperty("deviceName", result.deviceName)
            addProperty("pageIndex", pageIndex)
            addProperty("pageName", result.pageName)
            addProperty("parameterIndex", parameterIndex)
            addProperty("parameterName", result.parameterName)
            addProperty("valueNormalized", valueNormalized)
        }
    }

    private fun manageMasterDeviceRemoteControlAutomation(params: JsonObject): JsonObject {
        val target = masterDeviceAddressRequest(params)
        val pageIndex = params.requiredInteger("pageIndex")
        val parameterIndex = params.requiredInteger("parameterIndex")
        requireInRange(pageIndex, 0, MAX_DEVICE_REMOTE_CONTROL_PAGE_INDEX, "pageIndex")
        requireInRange(parameterIndex, 0, DEVICE_REMOTE_CONTROL_CAPACITY - 1, "parameterIndex")
        val expectedPageName = params.requiredNonBlankString("expectedPageName")
        val expectedParameterName = params.requiredNonBlankString("expectedParameterName")
        val options = parseRemoteControlAutomationOptions(params)
        val master = readyMasterSnapshot(target.expectedMasterChannelId)
        validateMasterDeviceAddress(master, target)
        val focus = readyMasterDeviceFocus(master, target)
        if (
            focus.requestedDeviceIndex != target.deviceIndex ||
            focus.requestedPageIndex != pageIndex ||
            focus.selectedPageIndex != pageIndex
        ) {
            throw InvalidStateException("Master device parameter focus no longer matches the requested device and page")
        }
        if (focus.selectedPageName != expectedPageName) {
            throw InvalidStateException(
                "Master Remote Controls page name mismatch: expected '$expectedPageName' but found " +
                    "'${focus.selectedPageName}'",
            )
        }
        val parameter = focus.parameters.firstOrNull { it.index == parameterIndex }
            ?: throw InvalidStateException("Master remote control $parameterIndex is not available")
        validateRemoteControlAutomationIdentity(parameter, expectedParameterName, options.expectedHasAutomation)
        val result = runProjectValue {
            masterDeviceCommands.manageRemoteControlAutomation(
                MasterDeviceRemoteControlAutomationRequest(
                    target,
                    pageIndex,
                    expectedPageName,
                    parameterIndex,
                    expectedParameterName,
                    options.expectedHasAutomation,
                    options.operation,
                    options.valueNormalized,
                    options.confirmAutomationWrite,
                    options.confirmDeleteAutomation,
                ),
            )
        }
        return remoteControlAutomationResult(
            action = "master_device_manage_remote_control_automation",
            result = result,
            pageIndex = pageIndex,
            parameterIndex = parameterIndex,
            options = options,
        ).apply {
            addProperty("deviceIndex", target.deviceIndex)
        }
    }

    private fun setMasterDeviceDirectParameter(params: JsonObject): JsonObject {
        val target = masterDeviceAddressRequest(params)
        val parameterIndex = params.requiredInteger("parameterIndex")
        requireInRange(parameterIndex, 0, MAX_DIRECT_PARAMETER_INDEX, "parameterIndex")
        val expectedParameterId = params.requiredNonBlankString("expectedParameterId")
        val expectedParameterName = params.requiredString("expectedParameterName")
        val valueNormalized = params.requiredFiniteNumber("valueNormalized")
        requireMaxLength(expectedParameterId, MAX_DIRECT_PARAMETER_ID_LENGTH, "expectedParameterId")
        requireMaxLength(expectedParameterName, MAX_OBJECT_NAME_LENGTH, "expectedParameterName")
        requireDoubleRange(valueNormalized, 0.0, 1.0, "valueNormalized")
        val master = readyMasterSnapshot(target.expectedMasterChannelId)
        validateMasterDeviceAddress(master, target)
        val focus = readyMasterDeviceFocus(master, target)
        if (!focus.directParametersReady) throw InvalidStateException("Master direct parameters are not ready")
        val parameter = focus.directParameters.firstOrNull { it.index == parameterIndex }
            ?: throw InvalidStateException("Master direct parameter $parameterIndex is not available")
        if (parameter.id != expectedParameterId || parameter.name != expectedParameterName) {
            throw InvalidStateException("Master direct parameter $parameterIndex identity no longer matches")
        }
        val result = runProjectValue {
            masterDeviceCommands.setDirectParameter(
                MasterDeviceDirectParameterUpdateRequest(
                    target,
                    parameterIndex,
                    expectedParameterId,
                    expectedParameterName,
                    valueNormalized,
                ),
            )
        }
        return actionResult("master_device_set_direct_parameter").apply {
            addProperty("channelId", result.channelId)
            addProperty("deviceIndex", target.deviceIndex)
            addProperty("deviceName", result.deviceName)
            addProperty("parameterIndex", parameterIndex)
            addProperty("parameterId", result.parameterId)
            addProperty("parameterName", result.parameterName)
            addProperty("valueNormalized", valueNormalized)
            addProperty("writeResolution", DIRECT_PARAMETER_WRITE_RESOLUTION)
        }
    }

    private fun setMasterDeviceDirectParameterPage(params: JsonObject): JsonObject {
        val target = masterDeviceAddressRequest(params)
        val startIndex = params.requiredInteger("startIndex")
        requireInRange(startIndex, 0, MAX_DIRECT_PARAMETER_INDEX, "startIndex")
        val master = readyMasterSnapshot(target.expectedMasterChannelId)
        validateMasterDeviceAddress(master, target)
        val focus = readyMasterDeviceFocus(master, target)
        if (!focus.directParametersReady) throw InvalidStateException("Master direct parameters are not ready")
        if (startIndex != 0 && startIndex >= focus.directParameterCount) {
            throw InvalidParamsException(
                "startIndex must be 0 for an empty catalog or less than directParameterCount " +
                    focus.directParameterCount,
            )
        }
        val channelId = runProjectValue {
            masterDeviceCommands.setDirectParameterPage(MasterDeviceDirectParameterPageRequest(target, startIndex))
        }
        return actionResult("master_device_set_direct_parameter_page").apply {
            addProperty("channelId", channelId)
            addProperty("deviceIndex", target.deviceIndex)
            addProperty("deviceName", target.expectedDeviceName)
            addProperty("startIndex", startIndex)
            addProperty("pageCapacity", DIRECT_PARAMETER_CAPACITY)
            addProperty("displayCapacity", DIRECT_PARAMETER_DISPLAY_CAPACITY)
            addProperty("parameterRefreshPending", true)
        }
    }

    private fun setMasterDeviceEnabled(params: JsonObject): JsonObject {
        val target = masterDeviceAddressRequest(params)
        val enabled = params.requiredBoolean("enabled")
        validateMasterDeviceAddress(readyMasterSnapshot(target.expectedMasterChannelId), target)
        val channelId = runProjectValue {
            masterDeviceCommands.setEnabled(MasterDeviceEnabledUpdateRequest(target, enabled))
        }
        return actionResult("master_device_set_enabled").apply {
            addProperty("channelId", channelId)
            addProperty("deviceIndex", target.deviceIndex)
            addProperty("deviceName", target.expectedDeviceName)
            addProperty("enabled", enabled)
        }
    }

    private fun setMasterDeviceUi(params: JsonObject): JsonObject {
        val target = masterDeviceAddressRequest(params)
        val windowOpen = params.optionalBoolean("windowOpen")
        val expanded = params.optionalBoolean("expanded")
        val macroSectionVisible = params.optionalBoolean("macroSectionVisible")
        val remoteControlsSectionVisible = params.optionalBoolean("remoteControlsSectionVisible")
        val parameterPageSectionVisible = params.optionalBoolean("parameterPageSectionVisible")
        if (
            windowOpen == null && expanded == null && macroSectionVisible == null &&
            remoteControlsSectionVisible == null && parameterPageSectionVisible == null
        ) {
            throw InvalidParamsException("At least one Master device UI field must be provided")
        }
        validateMasterDeviceAddress(readyMasterSnapshot(target.expectedMasterChannelId), target)
        val request = MasterDeviceUiUpdateRequest(
            target,
            windowOpen,
            expanded,
            macroSectionVisible,
            remoteControlsSectionVisible,
            parameterPageSectionVisible,
        )
        val channelId = runProjectValue { masterDeviceCommands.setUi(request) }
        val changes = JsonObject().apply {
            windowOpen?.let { addProperty("windowOpen", it) }
            expanded?.let { addProperty("expanded", it) }
            macroSectionVisible?.let { addProperty("macroSectionVisible", it) }
            remoteControlsSectionVisible?.let { addProperty("remoteControlsSectionVisible", it) }
            parameterPageSectionVisible?.let { addProperty("parameterPageSectionVisible", it) }
        }
        return actionResult("master_device_set_ui").apply {
            addProperty("channelId", channelId)
            addProperty("deviceIndex", target.deviceIndex)
            addProperty("deviceName", target.expectedDeviceName)
            add("modifiedFields", gson.toJsonTree(changes.keySet().toList()))
            add("changes", changes)
            addProperty("changesBitwigUi", true)
        }
    }

    private fun duplicateMasterDevice(params: JsonObject): JsonObject {
        val target = masterDeviceAddressRequest(params)
        validateMasterDeviceAddress(readyMasterSnapshot(target.expectedMasterChannelId), target)
        val channelId = runProjectValue { masterDeviceCommands.duplicateDevice(target) }
        return actionResult("master_device_duplicate").apply {
            addProperty("channelId", channelId)
            addProperty("sourceDeviceIndex", target.deviceIndex)
            addProperty("sourceDeviceName", target.expectedDeviceName)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun moveMasterDevice(params: JsonObject): JsonObject {
        val source = masterDeviceAddressRequest(params, "source")
        val destination = masterDeviceAddressRequest(params, "destination")
        if (source.deviceIndex == destination.deviceIndex) {
            throw InvalidParamsException("Source and destination Master devices must be different")
        }
        if (source.expectedMasterChannelId != destination.expectedMasterChannelId) {
            throw InvalidParamsException("Source and destination Master channelId guards must match")
        }
        val placement = parseDeviceMovePlacement(params.requiredString("placement"))
        val master = readyMasterSnapshot(source.expectedMasterChannelId)
        validateMasterDeviceAddress(master, source)
        validateMasterDeviceAddress(master, destination)
        runProjectAction("master_device_move") {
            masterDeviceCommands.moveDevice(MasterDeviceMoveRequest(source, destination, placement))
        }
        return actionResult("master_device_move").apply {
            addProperty("channelId", source.expectedMasterChannelId)
            addProperty("sourceDeviceIndex", source.deviceIndex)
            addProperty("destinationDeviceIndex", destination.deviceIndex)
            addProperty("placement", placement.name.lowercase())
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun deleteMasterDevice(params: JsonObject): JsonObject {
        val target = masterDeviceAddressRequest(params)
        if (!params.requiredBoolean("confirmDelete")) {
            throw InvalidParamsException("confirmDelete must be true")
        }
        validateMasterDeviceAddress(readyMasterSnapshot(target.expectedMasterChannelId), target)
        runProjectAction("master_device_delete") { masterDeviceCommands.deleteDevice(target) }
        return actionResult("master_device_delete").apply {
            addProperty("channelId", target.expectedMasterChannelId)
            addProperty("deletedDeviceIndex", target.deviceIndex)
            addProperty("deletedDeviceName", target.expectedDeviceName)
            addProperty("deletedPresetName", target.expectedPresetName)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun setScenePage(params: JsonObject): JsonObject {
        val startIndex = params.requiredInteger("startIndex")
        val snapshot = readySceneSnapshot()
        val maxStartIndex = (snapshot.totalSceneCount - snapshot.sceneCapacity).coerceAtLeast(0)
        requireInRange(startIndex, 0, maxStartIndex, "startIndex")
        val changed = startIndex != snapshot.sceneScrollPosition
        runProjectValue { projectCommands.setSceneBankPage(startIndex) }
        return actionResult("scene_set_page").apply {
            addProperty("requestedStartIndex", startIndex)
            addProperty("previousStartIndex", snapshot.sceneScrollPosition)
            addProperty("maxStartIndex", maxStartIndex)
            addProperty("windowCapacity", snapshot.sceneCapacity)
            addProperty("windowRefreshPending", changed)
            addProperty("observationOnly", true)
        }
    }

    private fun setProjectCue(params: JsonObject): JsonObject {
        val volumeNormalized = params.optionalFiniteNumber("volumeNormalized")
        val mixNormalized = params.optionalFiniteNumber("mixNormalized")
        volumeNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "volumeNormalized") }
        mixNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "mixNormalized") }
        val modifiedFields = buildList {
            if (volumeNormalized != null) add("volumeNormalized")
            if (mixNormalized != null) add("mixNormalized")
        }
        if (modifiedFields.isEmpty()) {
            throw InvalidParamsException("At least one project cue field must be provided")
        }
        readyProjectSnapshot()
        runProjectValue {
            projectCommands.setProjectCue(ProjectCueUpdateRequest(volumeNormalized, mixNormalized))
        }
        return actionResult("project_set_cue").apply {
            add("modifiedFields", gson.toJsonTree(modifiedFields))
            add("changes", JsonObject().apply {
                volumeNormalized?.let { addProperty("volumeNormalized", it) }
                mixNormalized?.let { addProperty("mixNormalized", it) }
            })
        }
    }

    private fun clearProjectTrackStates(params: JsonObject): JsonObject {
        val clearSolo = params.optionalBoolean("clearSolo", false)
        val clearMute = params.optionalBoolean("clearMute", false)
        val clearArm = params.optionalBoolean("clearArm", false)
        if (!clearSolo && !clearMute && !clearArm) {
            throw InvalidParamsException("At least one of clearSolo, clearMute, or clearArm must be true")
        }
        val before = readyProjectSnapshot()
        runProjectValue {
            projectCommands.clearProjectTrackStates(
                ProjectTrackStateClearRequest(clearSolo, clearMute, clearArm),
            )
        }
        return actionResult("project_clear_track_states").apply {
            add("clearedStates", gson.toJsonTree(buildList {
                if (clearSolo) add("solo")
                if (clearMute) add("mute")
                if (clearArm) add("arm")
            }))
            add("activeBefore", JsonObject().apply {
                if (clearSolo) addProperty("solo", before.hasSoloedTracks)
                if (clearMute) addProperty("mute", before.hasMutedTracks)
                if (clearArm) addProperty("arm", before.hasArmedTracks)
            })
        }
    }

    private fun setGroove(params: JsonObject): JsonObject {
        val request = GrooveSettingsRequest(
            enabled = params.optionalBoolean("enabled"),
            shuffleAmountNormalized = params.optionalFiniteNumber("shuffleAmountNormalized"),
            shuffleRateNormalized = params.optionalFiniteNumber("shuffleRateNormalized"),
            accentAmountNormalized = params.optionalFiniteNumber("accentAmountNormalized"),
            accentRateNormalized = params.optionalFiniteNumber("accentRateNormalized"),
            accentPhaseNormalized = params.optionalFiniteNumber("accentPhaseNormalized"),
        )
        val changes = grooveSettingsChanges(request)
        if (changes.size() == 0) throw InvalidParamsException("At least one groove field must be provided")
        GROOVE_NORMALIZED_FIELDS.forEach { field ->
            changes.get(field)?.asDouble?.let { requireDoubleRange(it, 0.0, 1.0, field) }
        }
        if (!grooveSnapshot().ready) throw InvalidStateException("Project groove values are not ready yet")
        runProjectValue { grooveCommands.setSettings(request) }
        return actionResult("groove_set").apply {
            add("modifiedFields", gson.toJsonTree(changes.keySet().toList()))
            add("changes", changes)
        }
    }

    private fun grooveSettingsChanges(request: GrooveSettingsRequest) = JsonObject().apply {
        request.enabled?.let { addProperty("enabled", it) }
        request.shuffleAmountNormalized?.let { addProperty("shuffleAmountNormalized", it) }
        request.shuffleRateNormalized?.let { addProperty("shuffleRateNormalized", it) }
        request.accentAmountNormalized?.let { addProperty("accentAmountNormalized", it) }
        request.accentRateNormalized?.let { addProperty("accentRateNormalized", it) }
        request.accentPhaseNormalized?.let { addProperty("accentPhaseNormalized", it) }
    }

    private fun createCueMarker(params: JsonObject): JsonObject {
        val expectedPositionBeats = params.requiredFiniteNumber("expectedPositionBeats")
        requireDoubleRange(expectedPositionBeats, 0.0, MAX_TIMELINE_BEATS, "expectedPositionBeats")
        val transport = transportSnapshot()
        if (transport.playing || transport.recording) {
            throw InvalidStateException("Stop Bitwig transport before creating a cue marker")
        }
        if (abs(transport.positionBeats - expectedPositionBeats) > CUE_MARKER_POSITION_TOLERANCE) {
            throw InvalidStateException(
                "Transport position mismatch: expected $expectedPositionBeats but found ${transport.positionBeats}",
            )
        }
        readyCueMarkerSnapshot()
        projectCommands.createCueMarker()
        return actionResult("cue_marker_create").apply {
            addProperty("acceptedPositionBeats", transport.positionBeats)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun renameCueMarker(params: JsonObject): JsonObject {
        val target = cueMarkerAddressRequest(params)
        val name = params.requiredNonBlankString("name")
        requireMaxLength(name, MAX_OBJECT_NAME_LENGTH, "name")
        val marker = requireCueMarkerIdentity(readyCueMarkerSnapshot(), target)
        projectCommands.renameCueMarker(CueMarkerRenameRequest(target, name))
        return cueMarkerActionResult("cue_marker_rename", marker).apply {
            addProperty("name", name)
        }
    }

    private fun moveCueMarker(params: JsonObject): JsonObject {
        val target = cueMarkerAddressRequest(params)
        val positionBeats = params.requiredFiniteNumber("positionBeats")
        requireDoubleRange(positionBeats, 0.0, MAX_TIMELINE_BEATS, "positionBeats")
        val marker = requireCueMarkerIdentity(readyCueMarkerSnapshot(), target)
        projectCommands.moveCueMarker(CueMarkerMoveRequest(target, positionBeats))
        return cueMarkerActionResult("cue_marker_move", marker).apply {
            addProperty("positionBeats", positionBeats)
        }
    }

    private fun launchCueMarker(params: JsonObject): JsonObject {
        val target = cueMarkerAddressRequest(params)
        val quantized = params.optionalBoolean("quantized", false)
        val marker = requireCueMarkerIdentity(readyCueMarkerSnapshot(), target)
        projectCommands.launchCueMarker(CueMarkerLaunchRequest(target, quantized))
        return cueMarkerActionResult("cue_marker_launch", marker).apply {
            addProperty("quantized", quantized)
        }
    }

    private fun deleteCueMarker(params: JsonObject): JsonObject {
        val target = cueMarkerAddressRequest(params)
        if (!params.requiredBoolean("confirmDelete")) {
            throw InvalidParamsException("confirmDelete must be true to delete a cue marker")
        }
        val marker = requireCueMarkerIdentity(readyCueMarkerSnapshot(), target)
        projectCommands.deleteCueMarker(target)
        return cueMarkerActionResult("cue_marker_delete", marker).apply {
            addProperty("deleted", true)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun cueMarkerAddressRequest(params: JsonObject): CueMarkerAddressRequest {
        val markerIndex = params.requiredInteger("markerIndex")
        requireInRange(markerIndex, 0, CUE_MARKER_CAPACITY - 1, "markerIndex")
        val expectedName = params.requiredString("expectedName")
        val expectedPositionBeats = params.requiredFiniteNumber("expectedPositionBeats")
        requireDoubleRange(expectedPositionBeats, 0.0, MAX_TIMELINE_BEATS, "expectedPositionBeats")
        return CueMarkerAddressRequest(markerIndex, expectedName, expectedPositionBeats)
    }

    private fun cueMarkerActionResult(
        action: String,
        marker: ProjectCueMarkerSnapshot,
    ) = actionResult(action).apply {
        addProperty("acceptedMarkerIndex", marker.observedBankIndex)
        addProperty("acceptedName", marker.name)
        addProperty("acceptedPositionBeats", marker.positionBeats)
    }

    private fun createTrack(params: JsonObject): JsonObject {
        val type = when (params.requiredString("type").lowercase()) {
            "audio" -> TrackCreationType.AUDIO
            "instrument" -> TrackCreationType.INSTRUMENT
            "effect" -> TrackCreationType.EFFECT
            else -> throw InvalidParamsException("type must be audio, instrument, or effect")
        }
        val position = params.optionalInteger("position", -1)
        requireInRange(position, -1, MAX_TRACK_INSERT_POSITION, "position")
        val snapshot = readyProjectSnapshot()
        runProjectAction("track_create") { projectCommands.createTrack(TrackCreateRequest(type, position)) }
        return actionResult("track_create").apply {
            addProperty("type", type.name.lowercase())
            addProperty("requestedPosition", position)
            addProperty("observedTrackCountBefore", snapshot.totalTrackCount)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun renameTrack(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val name = params.requiredNonBlankString("name")
        requireMaxLength(name, MAX_OBJECT_NAME_LENGTH, "name")
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val acceptedChannelId = runProjectValue {
            projectCommands.renameTrack(TrackRenameRequest(trackIndex, expectedChannelId, name))
        }
        return actionResult("track_rename").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", acceptedChannelId)
            addProperty("name", name)
        }
    }

    private fun duplicateTrack(params: JsonObject): JsonObject {
        val request = trackAddressRequest(params)
        val track = observedTrack(readyProjectSnapshot(), request.trackIndex)
        requireTrackIdentity(track, request.trackIndex, request.expectedChannelId)
        val acceptedChannelId = runProjectValue { projectCommands.duplicateTrack(request) }
        return actionResult("track_duplicate").apply {
            addProperty("sourceTrackIndex", request.trackIndex)
            addProperty("sourceChannelId", acceptedChannelId)
            addProperty("sourceTrackName", track.name)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun moveTrack(params: JsonObject): JsonObject {
        val sourceTrackIndex = params.requiredInteger("sourceTrackIndex")
        val destinationTrackIndex = params.requiredInteger("destinationTrackIndex")
        requireInRange(sourceTrackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "sourceTrackIndex")
        requireInRange(destinationTrackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "destinationTrackIndex")
        if (sourceTrackIndex == destinationTrackIndex) {
            throw InvalidParamsException("sourceTrackIndex and destinationTrackIndex must be different")
        }
        val expectedSourceChannelId = params.requiredNonBlankString("expectedSourceChannelId")
        val expectedDestinationChannelId = params.requiredNonBlankString("expectedDestinationChannelId")
        val placement = when (params.requiredString("placement").lowercase()) {
            "before" -> TrackMovePlacement.BEFORE
            "after" -> TrackMovePlacement.AFTER
            else -> throw InvalidParamsException("placement must be before or after")
        }
        val snapshot = readyProjectSnapshot()
        val source = observedTrack(snapshot, sourceTrackIndex)
        val destination = observedTrack(snapshot, destinationTrackIndex)
        requireTrackIdentity(source, sourceTrackIndex, expectedSourceChannelId)
        requireTrackIdentity(destination, destinationTrackIndex, expectedDestinationChannelId)
        val request = TrackMoveRequest(
            sourceTrackIndex,
            expectedSourceChannelId,
            destinationTrackIndex,
            expectedDestinationChannelId,
            placement,
        )
        runProjectAction("track_move") { projectCommands.moveTrack(request) }
        return actionResult("track_move").apply {
            addProperty("sourceChannelId", source.channelId)
            addProperty("destinationChannelId", destination.channelId)
            addProperty("placement", placement.name.lowercase())
            addProperty("inventoryRefreshPending", true)
        }
    }

    private data class GuardedTrackBatchItem(
        val address: TrackAddressRequest,
        val track: ProjectTrackSnapshot,
    )

    private data class PreparedTrackBatchMove(
        val snapshot: ProjectSnapshot,
        val sources: List<GuardedTrackBatchItem>,
        val destination: GuardedTrackBatchItem,
        val placement: TrackMovePlacement,
    ) {
        val request = TrackBatchMoveRequest(
            sources = sources.map { it.address },
            destination = destination.address,
            placement = placement,
        )
    }

    private data class GuardedCompleteTrackInventory(
        val snapshot: ProjectSnapshot,
        val orderedTracks: List<ProjectTrackSnapshot>,
        val tracksByChannelId: Map<String, ProjectTrackSnapshot>,
    )

    private data class PreparedTrackGrouping(
        val inventory: GuardedCompleteTrackInventory,
        val sources: List<GuardedTrackBatchItem>,
        val targetGroup: GuardedTrackBatchItem,
        val groupPlacement: String,
        val anchor: GuardedTrackBatchItem?,
        val batchMove: PreparedTrackBatchMove?,
        val alreadySatisfied: Boolean,
    )

    private data class PreparedTrackTopLevelMove(
        val inventory: GuardedCompleteTrackInventory,
        val sources: List<GuardedTrackBatchItem>,
        val topLevelPlacement: String,
        val anchor: GuardedTrackBatchItem?,
        val batchMove: PreparedTrackBatchMove?,
        val alreadySatisfied: Boolean,
    )

    private fun planTrackBatchMove(params: JsonObject): JsonObject =
        trackBatchMoveResult("track_move_batch_plan", prepareTrackBatchMove(params))

    private fun moveTracksBatch(params: JsonObject): JsonObject {
        if (!params.requiredBoolean("confirmMove")) {
            throw InvalidParamsException("confirmMove must be true")
        }
        val prepared = prepareTrackBatchMove(params)
        runProjectAction("track_move_batch") { projectCommands.moveTracks(prepared.request) }
        return trackBatchMoveResult("track_move_batch", prepared).apply {
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
        }
    }

    private fun planTrackBatchCopy(params: JsonObject): JsonObject =
        trackBatchCopyResult("track_copy_batch_plan", prepareTrackBatchMove(params)).apply {
            addProperty("copySubmitted", false)
        }

    private fun copyTracksBatch(params: JsonObject): JsonObject {
        if (!params.requiredBoolean("confirmCopy")) {
            throw InvalidParamsException("confirmCopy must be true")
        }
        val prepared = prepareTrackBatchMove(params)
        val request = TrackBatchCopyRequest(
            sources = prepared.sources.map { it.address },
            destination = prepared.destination.address,
            placement = prepared.placement,
        )
        runProjectAction("track_copy_batch") { projectCommands.copyTracks(request) }
        return trackBatchCopyResult("track_copy_batch", prepared).apply {
            addProperty("copySubmitted", true)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
        }
    }

    private fun planTrackGrouping(params: JsonObject): JsonObject {
        requireOnlyFields(params, TRACK_GROUP_PLAN_FIELDS, "track_group_plan")
        return trackGroupingResult("track_group_plan", prepareTrackGrouping(params))
    }

    private fun requireOnlyFields(params: JsonObject, allowedFields: Set<String>, method: String) {
        val unexpectedParameters = params.keySet() - allowedFields
        if (unexpectedParameters.isNotEmpty()) {
            throw InvalidParamsException(
                "$method contains unsupported fields: ${unexpectedParameters.sorted().joinToString(", ")}",
            )
        }
    }

    private fun moveTracksIntoGroup(params: JsonObject): JsonObject {
        requireOnlyFields(params, TRACK_GROUP_EXECUTE_FIELDS, "track_group")
        if (!params.requiredBoolean("confirmMove")) {
            throw InvalidParamsException("confirmMove must be true")
        }
        val prepared = prepareTrackGrouping(params)
        prepared.batchMove?.let { batch ->
            runProjectAction("track_group") { projectCommands.moveTracks(batch.request) }
        }
        return trackGroupingResult("track_group", prepared).apply {
            addProperty("movementSubmitted", prepared.batchMove != null)
            addProperty("inventoryRefreshPending", prepared.batchMove != null)
            addProperty("verificationRequired", prepared.batchMove != null)
        }
    }

    private fun prepareTrackGrouping(params: JsonObject): PreparedTrackGrouping {
        val inventory = guardedCompleteTrackInventory(params)
        val snapshot = inventory.snapshot
        val sourceElements = params.requiredObjectArray(
            "sources",
            minimumSize = 1,
            maximumSize = PROJECT_TRACK_CAPACITY - 1,
        )
        val sources = sourceElements.mapIndexed { index, source ->
            guardedTrackBatchItem(snapshot, source, "sources[$index]")
        }
        val sourceIndices = sources.map { it.address.trackIndex }
        if (sourceIndices.zipWithNext().any { (left, right) -> left >= right }) {
            throw InvalidParamsException(
                "sources must use unique trackIndex values in strictly ascending observed bank order",
            )
        }

        val targetGroupElement = params.get("targetGroup")
            ?: throw InvalidParamsException("targetGroup must be an object")
        if (!targetGroupElement.isJsonObject) {
            throw InvalidParamsException("targetGroup must be an object")
        }
        val targetGroup = guardedTrackBatchItem(
            snapshot,
            targetGroupElement.asJsonObject,
            "targetGroup",
        )
        if (!targetGroup.track.isGroup) {
            throw InvalidStateException(
                "Target track ${targetGroup.track.channelId} is not observed as a group track",
            )
        }

        val groupPlacement = params.requiredString("groupPlacement").lowercase()
        if (groupPlacement !in TRACK_GROUP_PLACEMENTS) {
            throw InvalidParamsException("groupPlacement must be start, end, before, or after")
        }

        val sourceChannelIds = sources.map { it.track.channelId }
        val sourceChannelIdSet = sourceChannelIds.toSet()
        if (targetGroup.track.channelId in sourceChannelIdSet) {
            throw InvalidParamsException("targetGroup must not also be a source track")
        }
        val targetChildElement = params.get("targetChild")
        val targetChild = if (groupPlacement in TRACK_GROUP_RELATIVE_PLACEMENTS) {
            if (targetChildElement == null || !targetChildElement.isJsonObject) {
                throw InvalidParamsException("targetChild must be an object for before or after placement")
            }
            guardedTrackBatchItem(snapshot, targetChildElement.asJsonObject, "targetChild")
        } else {
            if (targetChildElement != null) {
                throw InvalidParamsException("targetChild is only allowed for before or after placement")
            }
            null
        }
        if (targetChild != null && targetChild.track.channelId in sourceChannelIdSet) {
            throw InvalidParamsException("targetChild must not also be a source track")
        }
        (sources.map { it.track } + targetGroup.track + listOfNotNull(targetChild?.track)).forEach { track ->
            requireObservedParentGroup(track, inventory.tracksByChannelId)
        }
        if (targetChild != null && targetChild.track.parentChannelId != targetGroup.track.channelId) {
            throw InvalidStateException(
                "targetChild ${targetChild.track.channelId} is not a direct child of target group " +
                    targetGroup.track.channelId,
            )
        }
        sources.forEachIndexed { sourceIndex, source ->
            sources.drop(sourceIndex + 1).forEach { other ->
                if (
                    isTrackAncestor(
                        source.track.channelId,
                        other.track.channelId,
                        inventory.tracksByChannelId,
                    ) ||
                    isTrackAncestor(
                        other.track.channelId,
                        source.track.channelId,
                        inventory.tracksByChannelId,
                    )
                ) {
                    throw InvalidParamsException("sources must not contain both a group track and its descendant")
                }
            }
            if (
                isTrackAncestor(
                    source.track.channelId,
                    targetGroup.track.channelId,
                    inventory.tracksByChannelId,
                )
            ) {
                throw InvalidParamsException("A source group track must not contain the target group")
            }
        }

        val directChildren = inventory.orderedTracks.filter {
            it.parentChannelId == targetGroup.track.channelId
        }
        val alreadySatisfied = sources.all {
            it.track.parentChannelId == targetGroup.track.channelId
        } && when (groupPlacement) {
            "start" -> directChildren.take(sourceChannelIds.size).map { it.channelId } == sourceChannelIds
            "end" -> directChildren.takeLast(sourceChannelIds.size).map { it.channelId } == sourceChannelIds
            "before" -> {
                val anchorIndex = directChildren.indexOfFirst { it.channelId == targetChild!!.track.channelId }
                anchorIndex >= sourceChannelIds.size &&
                    directChildren.subList(anchorIndex - sourceChannelIds.size, anchorIndex)
                        .map { it.channelId } == sourceChannelIds
            }
            else -> {
                val anchorIndex = directChildren.indexOfFirst { it.channelId == targetChild!!.track.channelId }
                anchorIndex >= 0 && anchorIndex + sourceChannelIds.size < directChildren.size &&
                    directChildren.subList(anchorIndex + 1, anchorIndex + 1 + sourceChannelIds.size)
                        .map { it.channelId } == sourceChannelIds
            }
        }
        if (alreadySatisfied) {
            return PreparedTrackGrouping(
                inventory,
                sources,
                targetGroup,
                groupPlacement,
                anchor = targetChild,
                batchMove = null,
                alreadySatisfied = true,
            )
        }

        val anchor = if (targetChild != null) {
            targetChild
        } else {
            val anchorCandidates = directChildren.filter { it.channelId !in sourceChannelIdSet }
            if (anchorCandidates.isEmpty()) {
                val reason = if (directChildren.isEmpty()) {
                    "Target group ${targetGroup.track.channelId} is empty; API 25 exposes no insertion point for " +
                        "its first child"
                } else {
                    "Target group ${targetGroup.track.channelId} has no direct child outside the source set to use " +
                        "as a safe insertion anchor"
                }
                throw InvalidStateException(reason)
            }
            val anchorTrack = if (groupPlacement == "start") {
                anchorCandidates.first()
            } else {
                anchorCandidates.last()
            }
            GuardedTrackBatchItem(
                TrackAddressRequest(anchorTrack.observedBankIndex, anchorTrack.channelId),
                anchorTrack,
            )
        }
        val derivedBatchParams = params.deepCopy().apply {
            remove("targetGroup")
            remove("targetChild")
            remove("groupPlacement")
            remove("confirmMove")
            add("destination", JsonObject().apply {
                addProperty("trackIndex", anchor.track.observedBankIndex)
                addProperty("expectedChannelId", anchor.track.channelId)
                addProperty("expectedTrackName", anchor.track.name)
                if (anchor.track.parentChannelId == null) {
                    add("expectedParentChannelId", JsonNull.INSTANCE)
                } else {
                    addProperty("expectedParentChannelId", anchor.track.parentChannelId)
                }
            })
            addProperty("placement", if (groupPlacement in TRACK_GROUP_BEFORE_PLACEMENTS) "before" else "after")
        }
        val batchMove = prepareTrackBatchMove(derivedBatchParams)
        val currentTargetGroup = guardedTrackBatchItem(
            batchMove.snapshot,
            targetGroupElement.asJsonObject,
            "targetGroup",
        )
        if (!currentTargetGroup.track.isGroup) {
            throw InvalidStateException(
                "Target track ${currentTargetGroup.track.channelId} is no longer observed as a group track",
            )
        }
        if (batchMove.destination.track.parentChannelId != currentTargetGroup.track.channelId) {
            throw InvalidStateException(
                "Derived group insertion anchor is no longer a direct child of the target group",
            )
        }
        return PreparedTrackGrouping(
            inventory,
            sources,
            currentTargetGroup,
            groupPlacement,
            anchor,
            batchMove,
            alreadySatisfied = false,
        )
    }

    private fun planTrackTopLevelMove(params: JsonObject): JsonObject {
        requireOnlyFields(params, TRACK_TOP_LEVEL_PLAN_FIELDS, "track_move_top_level_plan")
        return trackTopLevelMoveResult(
            "track_move_top_level_plan",
            prepareTrackTopLevelMove(params),
        )
    }

    private fun moveTracksToTopLevel(params: JsonObject): JsonObject {
        requireOnlyFields(params, TRACK_TOP_LEVEL_EXECUTE_FIELDS, "track_move_top_level")
        if (!params.requiredBoolean("confirmMove")) {
            throw InvalidParamsException("confirmMove must be true")
        }
        val prepared = prepareTrackTopLevelMove(params)
        prepared.batchMove?.let { batch ->
            runProjectAction("track_move_top_level") { projectCommands.moveTracks(batch.request) }
        }
        return trackTopLevelMoveResult("track_move_top_level", prepared).apply {
            addProperty("movementSubmitted", prepared.batchMove != null)
            addProperty("inventoryRefreshPending", prepared.batchMove != null)
            addProperty("verificationRequired", prepared.batchMove != null)
        }
    }

    private fun prepareTrackTopLevelMove(params: JsonObject): PreparedTrackTopLevelMove {
        val inventory = guardedCompleteTrackInventory(params)
        val snapshot = inventory.snapshot
        val sourceElements = params.requiredObjectArray(
            "sources",
            minimumSize = 1,
            maximumSize = PROJECT_TRACK_CAPACITY - 1,
        )
        val sources = sourceElements.mapIndexed { index, source ->
            guardedTrackBatchItem(snapshot, source, "sources[$index]")
        }
        val sourceIndices = sources.map { it.address.trackIndex }
        if (sourceIndices.zipWithNext().any { (left, right) -> left >= right }) {
            throw InvalidParamsException(
                "sources must use unique trackIndex values in strictly ascending observed bank order",
            )
        }
        val sourceChannelIds = sources.map { it.track.channelId }
        val sourceChannelIdSet = sourceChannelIds.toSet()

        val topLevelPlacement = params.requiredString("topLevelPlacement").lowercase()
        if (topLevelPlacement !in TRACK_TOP_LEVEL_PLACEMENTS) {
            throw InvalidParamsException("topLevelPlacement must be start, end, before, or after")
        }
        val targetTrackElement = params.get("targetTrack")
        val targetTrack = if (topLevelPlacement in TRACK_TOP_LEVEL_RELATIVE_PLACEMENTS) {
            if (targetTrackElement == null || !targetTrackElement.isJsonObject) {
                throw InvalidParamsException("targetTrack must be an object for before or after placement")
            }
            guardedTrackBatchItem(snapshot, targetTrackElement.asJsonObject, "targetTrack")
        } else {
            if (targetTrackElement != null) {
                throw InvalidParamsException("targetTrack is only allowed for before or after placement")
            }
            null
        }
        if (targetTrack != null && targetTrack.track.channelId in sourceChannelIdSet) {
            throw InvalidParamsException("targetTrack must not also be a source track")
        }
        (sources.map { it.track } + listOfNotNull(targetTrack?.track)).forEach { track ->
            requireObservedParentGroup(track, inventory.tracksByChannelId)
        }
        if (targetTrack != null && targetTrack.track.parentChannelId != null) {
            throw InvalidStateException(
                "targetTrack ${targetTrack.track.channelId} is not observed as a top-level track",
            )
        }
        sources.forEachIndexed { sourceIndex, source ->
            sources.drop(sourceIndex + 1).forEach { other ->
                if (
                    isTrackAncestor(
                        source.track.channelId,
                        other.track.channelId,
                        inventory.tracksByChannelId,
                    ) ||
                    isTrackAncestor(
                        other.track.channelId,
                        source.track.channelId,
                        inventory.tracksByChannelId,
                    )
                ) {
                    throw InvalidParamsException("sources must not contain both a group track and its descendant")
                }
            }
        }

        val topLevelTracks = inventory.orderedTracks.filter { it.parentChannelId == null }
        val alreadySatisfied = sources.all { it.track.parentChannelId == null } && when (topLevelPlacement) {
            "start" -> topLevelTracks.take(sourceChannelIds.size).map { it.channelId } == sourceChannelIds
            "end" -> topLevelTracks.takeLast(sourceChannelIds.size).map { it.channelId } == sourceChannelIds
            "before" -> {
                val anchorIndex = topLevelTracks.indexOfFirst { it.channelId == targetTrack!!.track.channelId }
                anchorIndex >= sourceChannelIds.size &&
                    topLevelTracks.subList(anchorIndex - sourceChannelIds.size, anchorIndex)
                        .map { it.channelId } == sourceChannelIds
            }
            else -> {
                val anchorIndex = topLevelTracks.indexOfFirst { it.channelId == targetTrack!!.track.channelId }
                anchorIndex >= 0 && anchorIndex + sourceChannelIds.size < topLevelTracks.size &&
                    topLevelTracks.subList(anchorIndex + 1, anchorIndex + 1 + sourceChannelIds.size)
                        .map { it.channelId } == sourceChannelIds
            }
        }
        if (alreadySatisfied) {
            return PreparedTrackTopLevelMove(
                inventory,
                sources,
                topLevelPlacement,
                anchor = targetTrack,
                batchMove = null,
                alreadySatisfied = true,
            )
        }

        val anchor = if (targetTrack != null) {
            targetTrack
        } else {
            val anchorCandidates = topLevelTracks.filter { it.channelId !in sourceChannelIdSet }
            if (anchorCandidates.isEmpty()) {
                throw InvalidStateException(
                    "No non-source top-level track is available as a safe insertion anchor",
                )
            }
            val anchorTrack = if (topLevelPlacement == "start") {
                anchorCandidates.first()
            } else {
                anchorCandidates.last()
            }
            GuardedTrackBatchItem(
                TrackAddressRequest(anchorTrack.observedBankIndex, anchorTrack.channelId),
                anchorTrack,
            )
        }
        val derivedBatchParams = params.deepCopy().apply {
            remove("targetTrack")
            remove("topLevelPlacement")
            remove("confirmMove")
            add("destination", JsonObject().apply {
                addProperty("trackIndex", anchor.track.observedBankIndex)
                addProperty("expectedChannelId", anchor.track.channelId)
                addProperty("expectedTrackName", anchor.track.name)
                add("expectedParentChannelId", JsonNull.INSTANCE)
            })
            addProperty(
                "placement",
                if (topLevelPlacement in TRACK_TOP_LEVEL_BEFORE_PLACEMENTS) "before" else "after",
            )
        }
        val batchMove = prepareTrackBatchMove(derivedBatchParams)
        if (batchMove.destination.track.parentChannelId != null) {
            throw InvalidStateException("Derived insertion anchor is no longer a top-level track")
        }
        return PreparedTrackTopLevelMove(
            inventory,
            sources,
            topLevelPlacement,
            anchor,
            batchMove,
            alreadySatisfied = false,
        )
    }

    private fun prepareTrackBatchMove(params: JsonObject): PreparedTrackBatchMove {
        val inventory = guardedCompleteTrackInventory(params)
        val snapshot = inventory.snapshot
        val orderedTracks = inventory.orderedTracks

        val sourceElements = params.requiredObjectArray(
            "sources",
            minimumSize = 1,
            maximumSize = PROJECT_TRACK_CAPACITY - 1,
        )
        val sourceGuards = sourceElements.mapIndexed { index, source ->
            guardedTrackBatchItem(snapshot, source, "sources[$index]")
        }
        val sourceIndices = sourceGuards.map { it.address.trackIndex }
        if (sourceIndices.zipWithNext().any { (left, right) -> left >= right }) {
            throw InvalidParamsException(
                "sources must use unique trackIndex values in strictly ascending observed bank order",
            )
        }

        val destinationElement = params.get("destination")
            ?: throw InvalidParamsException("destination must be an object")
        if (!destinationElement.isJsonObject) {
            throw InvalidParamsException("destination must be an object")
        }
        val destination = guardedTrackBatchItem(snapshot, destinationElement.asJsonObject, "destination")
        if (sourceIndices.contains(destination.address.trackIndex)) {
            throw InvalidParamsException("destination track must not also be a source track")
        }

        val placement = when (params.requiredString("placement").lowercase()) {
            "before" -> TrackMovePlacement.BEFORE
            "after" -> TrackMovePlacement.AFTER
            else -> throw InvalidParamsException("placement must be before or after")
        }

        val tracksByChannelId = inventory.tracksByChannelId
        (sourceGuards.map { it.track } + destination.track).forEach { track ->
            requireObservedParentGroup(track, tracksByChannelId)
        }
        sourceGuards.forEachIndexed { sourceIndex, source ->
            sourceGuards.drop(sourceIndex + 1).forEach { other ->
                if (
                    isTrackAncestor(source.track.channelId, other.track.channelId, tracksByChannelId) ||
                    isTrackAncestor(other.track.channelId, source.track.channelId, tracksByChannelId)
                ) {
                    throw InvalidParamsException("sources must not contain both a group track and its descendant")
                }
            }
            if (isTrackAncestor(source.track.channelId, destination.track.channelId, tracksByChannelId)) {
                throw InvalidParamsException("destination must not be a descendant of a source group track")
            }
        }

        return PreparedTrackBatchMove(snapshot, sourceGuards, destination, placement)
    }

    private fun guardedCompleteTrackInventory(params: JsonObject): GuardedCompleteTrackInventory {
        val snapshot = readyProjectSnapshot()
        requireCompleteTrackInventory(snapshot)

        val expectedProjectName = params.requiredString("expectedProjectName")
        requireMaxLength(expectedProjectName, MAX_OBJECT_NAME_LENGTH, "expectedProjectName")
        if (snapshot.projectName != expectedProjectName) {
            throw InvalidStateException(
                "Project name mismatch: expected '$expectedProjectName' but found '${snapshot.projectName}'",
            )
        }

        val expectedTotalTrackCount = params.requiredInteger("expectedTotalTrackCount")
        requireInRange(expectedTotalTrackCount, 2, PROJECT_TRACK_CAPACITY, "expectedTotalTrackCount")
        if (snapshot.totalTrackCount != expectedTotalTrackCount) {
            throw InvalidStateException(
                "Track count mismatch: expected $expectedTotalTrackCount but found ${snapshot.totalTrackCount}",
            )
        }

        val orderedTracks = snapshot.tracks.sortedBy { it.observedBankIndex }
        val expectedTrackOrder = params.requiredStringArray(
            "expectedTrackOrder",
            minimumSize = expectedTotalTrackCount,
            maximumSize = expectedTotalTrackCount,
        )
        if (expectedTrackOrder.toSet().size != expectedTrackOrder.size) {
            throw InvalidParamsException("expectedTrackOrder must contain unique channelIds")
        }
        val observedTrackOrder = orderedTracks.map { it.channelId }
        if (expectedTrackOrder != observedTrackOrder) {
            throw InvalidStateException("Track order changed; refresh bitwig_get_project before moving tracks")
        }
        return GuardedCompleteTrackInventory(
            snapshot,
            orderedTracks,
            orderedTracks.associateBy { it.channelId },
        )
    }

    private fun guardedTrackBatchItem(
        snapshot: ProjectSnapshot,
        params: JsonObject,
        label: String,
    ): GuardedTrackBatchItem {
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "$label.trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedTrackName = params.requiredString("expectedTrackName")
        requireMaxLength(expectedTrackName, MAX_OBJECT_NAME_LENGTH, "$label.expectedTrackName")
        val expectedParentChannelId = params.requiredNullableNonBlankString("expectedParentChannelId")
        val track = observedTrack(snapshot, trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        if (track.name != expectedTrackName) {
            throw InvalidStateException(
                "$label track name mismatch: expected '$expectedTrackName' but found '${track.name}'",
            )
        }
        if (track.parentChannelId != expectedParentChannelId) {
            throw InvalidStateException(
                "$label parent channelId mismatch: expected ${expectedParentChannelId ?: "null"} " +
                    "but found ${track.parentChannelId ?: "null"}",
            )
        }
        return GuardedTrackBatchItem(TrackAddressRequest(trackIndex, expectedChannelId), track)
    }

    private fun requireCompleteTrackInventory(snapshot: ProjectSnapshot) {
        if (
            snapshot.trackScrollPosition != 0 || snapshot.tracksBeforeWindow || snapshot.tracksAfterWindow ||
            snapshot.tracksTruncated || snapshot.totalTrackCount > PROJECT_TRACK_CAPACITY ||
            snapshot.tracks.size != snapshot.totalTrackCount
        ) {
            throw InvalidStateException(
                "A complete untruncated track inventory from bank position 0 is required; " +
                    "refresh bitwig_get_project and keep the project at ${PROJECT_TRACK_CAPACITY} tracks or fewer",
            )
        }
        val orderedTracks = snapshot.tracks.sortedBy { it.observedBankIndex }
        if (orderedTracks.map { it.observedBankIndex } != orderedTracks.indices.toList()) {
            throw InvalidStateException("Complete contiguous observed track bank indices are required")
        }
        if (
            orderedTracks.any { it.channelId.isBlank() } ||
            orderedTracks.map { it.channelId }.toSet().size != orderedTracks.size
        ) {
            throw InvalidStateException("Complete unique track channel identities are required")
        }
    }

    private fun requireObservedParentGroup(
        track: ProjectTrackSnapshot,
        tracksByChannelId: Map<String, ProjectTrackSnapshot>,
    ) {
        val parentChannelId = track.parentChannelId ?: return
        val parent = tracksByChannelId[parentChannelId]
            ?: throw InvalidStateException(
                "Parent track $parentChannelId for ${track.channelId} is missing from the complete inventory",
            )
        if (!parent.isGroup) {
            throw InvalidStateException("Parent track $parentChannelId is not observed as a group track")
        }
    }

    private fun isTrackAncestor(
        ancestorChannelId: String,
        childChannelId: String,
        tracksByChannelId: Map<String, ProjectTrackSnapshot>,
    ): Boolean {
        var parentChannelId = tracksByChannelId[childChannelId]?.parentChannelId
        val visited = mutableSetOf<String>()
        while (parentChannelId != null && visited.add(parentChannelId)) {
            if (parentChannelId == ancestorChannelId) return true
            parentChannelId = tracksByChannelId[parentChannelId]?.parentChannelId
        }
        return false
    }

    private fun trackBatchMoveResult(action: String, prepared: PreparedTrackBatchMove) =
        actionResult(action).apply {
            addProperty("projectName", prepared.snapshot.projectName)
            addProperty("totalTrackCount", prepared.snapshot.totalTrackCount)
            add("sourceChannelIds", gson.toJsonTree(prepared.sources.map { it.track.channelId }))
            add("sources", gson.toJsonTree(prepared.sources.map { item ->
                mapOf(
                    "trackIndex" to item.track.observedBankIndex,
                    "channelId" to item.track.channelId,
                    "trackName" to item.track.name,
                    "parentChannelId" to item.track.parentChannelId,
                )
            }))
            add("destination", gson.toJsonTree(mapOf(
                "trackIndex" to prepared.destination.track.observedBankIndex,
                "channelId" to prepared.destination.track.channelId,
                "trackName" to prepared.destination.track.name,
                "parentChannelId" to prepared.destination.track.parentChannelId,
            )))
            addProperty("placement", prepared.placement.name.lowercase())
            add("membershipChanges", gson.toJsonTree(prepared.sources.map { item ->
                mapOf(
                    "channelId" to item.track.channelId,
                    "fromParentChannelId" to item.track.parentChannelId,
                    "toParentChannelId" to prepared.destination.track.parentChannelId,
                    "changesGroupMembership" to
                        (item.track.parentChannelId != prepared.destination.track.parentChannelId),
                )
            }))
            addProperty(
                "wouldChangeGroupMembership",
                prepared.sources.any {
                    it.track.parentChannelId != prepared.destination.track.parentChannelId
                },
            )
            addProperty("sourceOrderPreserved", true)
            addProperty("officialSingleInsertionPointCall", true)
            addProperty("transactionalRollbackSupported", false)
            addProperty("emptyGroupInsertionSupported", false)
        }

    private fun trackBatchCopyResult(action: String, prepared: PreparedTrackBatchMove): JsonObject =
        trackBatchMoveResult(action, prepared).apply {
            remove("membershipChanges")
            remove("wouldChangeGroupMembership")
            remove("sourceOrderPreserved")
            addProperty("sourceOrderSubmitted", true)
            addProperty("officialVarargOrderGuaranteeDocumented", false)
            addProperty("officialCallReportsSuccess", false)
            addProperty("officialCallMayNoOp", true)
            addProperty("newTrackAddressesReturned", false)
            addProperty("newChannelIdsReturned", false)
            addProperty("groupCopyDescendantSemanticsDocumented", false)
            add("sourceGroupChannelIds", gson.toJsonTree(
                prepared.sources.filter { it.track.isGroup }.map { it.track.channelId },
            ))
            addProperty("copyIsCumulative", true)
            addProperty("confirmationRequired", true)
        }

    private fun trackGroupingResult(action: String, prepared: PreparedTrackGrouping): JsonObject {
        val result = prepared.batchMove?.let { trackBatchMoveResult(action, it) }
            ?: actionResult(action).apply {
                addProperty("projectName", prepared.inventory.snapshot.projectName)
                addProperty("totalTrackCount", prepared.inventory.snapshot.totalTrackCount)
                add("sourceChannelIds", gson.toJsonTree(prepared.sources.map { it.track.channelId }))
                add("sources", gson.toJsonTree(prepared.sources.map { item ->
                    mapOf(
                        "trackIndex" to item.track.observedBankIndex,
                        "channelId" to item.track.channelId,
                        "trackName" to item.track.name,
                        "parentChannelId" to item.track.parentChannelId,
                    )
                }))
                addProperty("wouldChangeGroupMembership", false)
                addProperty("sourceOrderPreserved", true)
                addProperty("officialSingleInsertionPointCall", false)
                addProperty("transactionalRollbackSupported", false)
                addProperty("emptyGroupInsertionSupported", false)
            }
        return result.apply {
            add("targetGroup", gson.toJsonTree(mapOf(
                "trackIndex" to prepared.targetGroup.track.observedBankIndex,
                "channelId" to prepared.targetGroup.track.channelId,
                "trackName" to prepared.targetGroup.track.name,
                "parentChannelId" to prepared.targetGroup.track.parentChannelId,
            )))
            addProperty("groupPlacement", prepared.groupPlacement)
            addProperty("alreadySatisfied", prepared.alreadySatisfied)
            addProperty("wouldMove", prepared.batchMove != null)
            if (prepared.anchor == null) {
                add("derivedAnchor", JsonNull.INSTANCE)
            } else {
                add("derivedAnchor", gson.toJsonTree(mapOf(
                    "trackIndex" to prepared.anchor.track.observedBankIndex,
                    "channelId" to prepared.anchor.track.channelId,
                    "trackName" to prepared.anchor.track.name,
                    "placement" to if (prepared.groupPlacement in TRACK_GROUP_BEFORE_PLACEMENTS) {
                        "before"
                    } else {
                        "after"
                    },
                )))
            }
            addProperty("targetGroupMustAlreadyExist", true)
            addProperty("targetGroupMustHaveSafeAnchorUnlessAlreadySatisfied", true)
        }
    }

    private fun trackTopLevelMoveResult(
        action: String,
        prepared: PreparedTrackTopLevelMove,
    ): JsonObject {
        val result = prepared.batchMove?.let { trackBatchMoveResult(action, it) }
            ?: actionResult(action).apply {
                addProperty("projectName", prepared.inventory.snapshot.projectName)
                addProperty("totalTrackCount", prepared.inventory.snapshot.totalTrackCount)
                add("sourceChannelIds", gson.toJsonTree(prepared.sources.map { it.track.channelId }))
                add("sources", gson.toJsonTree(prepared.sources.map { item ->
                    mapOf(
                        "trackIndex" to item.track.observedBankIndex,
                        "channelId" to item.track.channelId,
                        "trackName" to item.track.name,
                        "parentChannelId" to item.track.parentChannelId,
                    )
                }))
                addProperty("wouldChangeGroupMembership", false)
                addProperty("sourceOrderPreserved", true)
                addProperty("officialSingleInsertionPointCall", false)
                addProperty("transactionalRollbackSupported", false)
            }
        return result.apply {
            add("targetParentChannelId", JsonNull.INSTANCE)
            addProperty("topLevelPlacement", prepared.topLevelPlacement)
            addProperty("alreadySatisfied", prepared.alreadySatisfied)
            addProperty("wouldMove", prepared.batchMove != null)
            if (prepared.anchor == null) {
                add("derivedAnchor", JsonNull.INSTANCE)
            } else {
                add("derivedAnchor", gson.toJsonTree(mapOf(
                    "trackIndex" to prepared.anchor.track.observedBankIndex,
                    "channelId" to prepared.anchor.track.channelId,
                    "trackName" to prepared.anchor.track.name,
                    "placement" to if (
                        prepared.topLevelPlacement in TRACK_TOP_LEVEL_BEFORE_PLACEMENTS
                    ) {
                        "before"
                    } else {
                        "after"
                    },
                )))
            }
            addProperty("targetAnchorMustRemainTopLevel", true)
        }
    }

    private fun deleteTrack(params: JsonObject): JsonObject {
        val request = trackAddressRequest(params)
        val expectedTrackName = params.requiredNonBlankString("expectedTrackName")
        requireMaxLength(expectedTrackName, MAX_OBJECT_NAME_LENGTH, "expectedTrackName")
        if (!params.requiredBoolean("confirmDelete")) {
            throw InvalidParamsException("confirmDelete must be true")
        }
        val track = observedTrack(readyProjectSnapshot(), request.trackIndex)
        requireTrackIdentity(track, request.trackIndex, request.expectedChannelId)
        if (track.name != expectedTrackName) {
            throw InvalidStateException(
                "Track ${request.trackIndex} name mismatch: expected '$expectedTrackName' but found '${track.name}'",
            )
        }
        runProjectAction("track_delete") { projectCommands.deleteTrack(request) }
        return actionResult("track_delete").apply {
            addProperty("deletedTrackIndex", request.trackIndex)
            addProperty("deletedChannelId", track.channelId)
            addProperty("deletedTrackName", track.name)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun createScenes(params: JsonObject): JsonObject {
        val count = params.optionalInteger("count", 1)
        requireInRange(count, 1, MAX_SCENES_PER_CREATE, "count")
        val snapshot = readySceneSnapshot()
        runProjectAction("scene_create") { projectCommands.createScenes(SceneBatchCreateRequest(count)) }
        return actionResult("scene_create").apply {
            addProperty("count", count)
            addProperty("observedSceneCountBefore", snapshot.totalSceneCount)
            addProperty("expectedFirstScenePosition", snapshot.totalSceneCount)
            addProperty("expectedSceneCountAfter", snapshot.totalSceneCount + count)
            addProperty("inventoryRefreshPending", true)
            addProperty("mayTruncateObservedSceneBank", snapshot.totalSceneCount + count > PROJECT_SCENE_CAPACITY)
        }
    }

    private fun createSceneFromPlayingClips(params: JsonObject): JsonObject {
        val expectedTotalSceneCount = params.requiredInteger("expectedTotalSceneCount")
        if (expectedTotalSceneCount < 0) {
            throw InvalidParamsException("expectedTotalSceneCount must be non-negative")
        }
        if (!params.requiredBoolean("confirmCreate")) {
            throw InvalidParamsException("confirmCreate must be true")
        }
        val snapshot = readySceneSnapshot()
        if (snapshot.totalSceneCount != expectedTotalSceneCount) {
            throw InvalidStateException(
                "Scene count mismatch: expected $expectedTotalSceneCount but found ${snapshot.totalSceneCount}",
            )
        }
        val observedPlayingClipCount = snapshot.tracks.sumOf { track ->
            track.launcherPatterns.count { it.playing }
        }
        runProjectAction("scene_create_from_playing_clips") {
            projectCommands.createSceneFromPlayingLauncherClips()
        }
        return actionResult("scene_create_from_playing_clips").apply {
            addProperty("observedSceneCountBefore", snapshot.totalSceneCount)
            addProperty("expectedSceneCountAfter", snapshot.totalSceneCount + 1)
            addProperty("observedPlayingClipCount", observedPlayingClipCount)
            addProperty(
                "playingClipObservationBounded",
                snapshot.tracksTruncated || snapshot.scenesTruncated || snapshot.tracksBeforeWindow ||
                    snapshot.tracksAfterWindow || snapshot.scenesBeforeWindow || snapshot.scenesAfterWindow,
            )
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun selectSceneInEditor(params: JsonObject): JsonObject {
        requireOnlyFields(params, SCENE_EDITOR_TARGET_FIELDS, "scene_select_in_editor")
        val request = sceneTargetRequest(params)
        val scene = observedScene(readySceneSnapshot(), request.sceneIndex)
        requireSceneIdentity(scene, request.expectedName)
        runProjectAction("scene_select_in_editor") { projectCommands.selectSceneInEditor(request) }
        return actionResult("scene_select_in_editor").apply {
            addProperty("sceneIndex", request.sceneIndex)
            addProperty("sceneName", scene.name)
            addProperty("selectedInEditorBefore", scene.selectedInEditor)
            addProperty("selectionRefreshPending", true)
            addProperty("changesBitwigUi", true)
            addProperty("projectContentModified", false)
        }
    }

    private fun showSceneInEditor(params: JsonObject): JsonObject {
        requireOnlyFields(params, SCENE_EDITOR_TARGET_FIELDS, "scene_show_in_editor")
        val request = sceneTargetRequest(params)
        val scene = observedScene(readySceneSnapshot(), request.sceneIndex)
        requireSceneIdentity(scene, request.expectedName)
        runProjectAction("scene_show_in_editor") { projectCommands.showSceneInEditor(request) }
        return actionResult("scene_show_in_editor").apply {
            addProperty("sceneIndex", request.sceneIndex)
            addProperty("sceneName", scene.name)
            addProperty("visibilityChangeObservable", false)
            addProperty("changesBitwigUi", true)
            addProperty("projectContentModified", false)
        }
    }

    private fun renameScene(params: JsonObject): JsonObject {
        val request = sceneRenameRequest(params)
        val scene = observedScene(readySceneSnapshot(), request.sceneIndex)
        requireSceneIdentity(scene, request.expectedName)
        runProjectAction("scene_rename") { projectCommands.renameScene(request) }
        return actionResult("scene_rename").apply {
            addProperty("sceneIndex", request.sceneIndex)
            addProperty("previousName", request.expectedName)
            addProperty("name", request.name)
        }
    }

    private fun setSceneColor(params: JsonObject): JsonObject {
        val target = sceneTargetRequest(params)
        val (red, green, blue) = requiredRgbColor(params)
        val scene = observedScene(readySceneSnapshot(), target.sceneIndex)
        requireSceneIdentity(scene, target.expectedName)
        runProjectAction("scene_set_color") {
            projectCommands.setSceneColor(
                SceneColorUpdateRequest(target.sceneIndex, target.expectedName, red, green, blue),
            )
        }
        return actionResult("scene_set_color").apply {
            addProperty("sceneIndex", target.sceneIndex)
            addProperty("sceneName", scene.name)
            add("modifiedFields", gson.toJsonTree(listOf("red", "green", "blue")))
            add("color", rgbColorObject(red, green, blue))
        }
    }

    private fun duplicateScene(params: JsonObject): JsonObject {
        val request = sceneTargetRequest(params)
        val scene = observedScene(readySceneSnapshot(), request.sceneIndex)
        requireSceneIdentity(scene, request.expectedName)
        runProjectAction("scene_duplicate") { projectCommands.duplicateScene(request) }
        return actionResult("scene_duplicate").apply {
            addProperty("sourceSceneIndex", request.sceneIndex)
            addProperty("sourceSceneName", scene.name)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun moveScene(params: JsonObject): JsonObject {
        val sourceSceneIndex = params.requiredInteger("sourceSceneIndex")
        val destinationSceneIndex = params.requiredInteger("destinationSceneIndex")
        requireInRange(sourceSceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sourceSceneIndex")
        requireInRange(destinationSceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "destinationSceneIndex")
        if (sourceSceneIndex == destinationSceneIndex) {
            throw InvalidParamsException("sourceSceneIndex and destinationSceneIndex must be different")
        }
        val expectedSourceName = params.requiredString("expectedSourceName")
        val expectedDestinationName = params.requiredString("expectedDestinationName")
        requireMaxLength(expectedSourceName, MAX_OBJECT_NAME_LENGTH, "expectedSourceName")
        requireMaxLength(expectedDestinationName, MAX_OBJECT_NAME_LENGTH, "expectedDestinationName")
        val placement = when (params.requiredString("placement").lowercase()) {
            "before" -> SceneMovePlacement.BEFORE
            "after" -> SceneMovePlacement.AFTER
            else -> throw InvalidParamsException("placement must be before or after")
        }
        val snapshot = readySceneSnapshot()
        val source = observedScene(snapshot, sourceSceneIndex)
        val destination = observedScene(snapshot, destinationSceneIndex)
        requireSceneIdentity(source, expectedSourceName)
        requireSceneIdentity(destination, expectedDestinationName)
        val request = SceneMoveRequest(
            sourceSceneIndex,
            expectedSourceName,
            destinationSceneIndex,
            expectedDestinationName,
            placement,
        )
        runProjectAction("scene_move") { projectCommands.moveScene(request) }
        return actionResult("scene_move").apply {
            addProperty("sourceSceneName", source.name)
            addProperty("destinationSceneName", destination.name)
            addProperty("placement", placement.name.lowercase())
            addProperty("inventoryRefreshPending", true)
        }
    }

    private data class PreparedSceneBatchTransfer(
        val snapshot: ProjectSnapshot,
        val expectedSceneOrder: List<SceneBatchItemRequest>,
        val sources: List<SceneBatchItemRequest>,
        val destination: SceneBatchItemRequest,
        val placement: SceneMovePlacement,
        val alreadySatisfied: Boolean,
    ) {
        val request = SceneBatchTransferRequest(
            expectedProjectName = snapshot.projectName,
            expectedTotalSceneCount = snapshot.totalSceneCount,
            expectedSceneOrder = expectedSceneOrder,
            sources = sources,
            destination = destination,
            placement = placement,
        )
    }

    private fun planSceneBatchCopy(params: JsonObject): JsonObject =
        sceneBatchTransferResult(
            "scene_copy_batch_plan",
            "copy",
            prepareSceneBatchTransfer(params, calculateAlreadySatisfied = false),
        ).apply {
            addProperty("copySubmitted", false)
            addProperty("wouldSubmitCopy", true)
        }

    private fun copyScenesBatch(params: JsonObject): JsonObject {
        if (!params.requiredBoolean("confirmCopy")) {
            throw InvalidParamsException("confirmCopy must be true")
        }
        val prepared = prepareSceneBatchTransfer(params, calculateAlreadySatisfied = false)
        runProjectAction("scene_copy_batch") { projectCommands.copyScenes(prepared.request) }
        return sceneBatchTransferResult("scene_copy_batch", "copy", prepared).apply {
            addProperty("copySubmitted", true)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
        }
    }

    private fun planSceneBatchMove(params: JsonObject): JsonObject {
        val prepared = prepareSceneBatchTransfer(params, calculateAlreadySatisfied = true)
        return sceneBatchTransferResult("scene_move_batch_plan", "move", prepared).apply {
            addProperty("movementSubmitted", false)
            addProperty("wouldMove", !prepared.alreadySatisfied)
        }
    }

    private fun moveScenesBatch(params: JsonObject): JsonObject {
        if (!params.requiredBoolean("confirmMove")) {
            throw InvalidParamsException("confirmMove must be true")
        }
        val prepared = prepareSceneBatchTransfer(params, calculateAlreadySatisfied = true)
        if (!prepared.alreadySatisfied) {
            runProjectAction("scene_move_batch") { projectCommands.moveScenes(prepared.request) }
        }
        return sceneBatchTransferResult("scene_move_batch", "move", prepared).apply {
            addProperty("movementSubmitted", !prepared.alreadySatisfied)
            addProperty("inventoryRefreshPending", !prepared.alreadySatisfied)
            addProperty("verificationRequired", !prepared.alreadySatisfied)
        }
    }

    private fun prepareSceneBatchTransfer(
        params: JsonObject,
        calculateAlreadySatisfied: Boolean,
    ): PreparedSceneBatchTransfer {
        val snapshot = readySceneSnapshot()
        requireCompleteSceneInventory(snapshot)
        val expectedProjectName = params.requiredString("expectedProjectName")
        requireMaxLength(expectedProjectName, MAX_OBJECT_NAME_LENGTH, "expectedProjectName")
        if (snapshot.projectName != expectedProjectName) {
            throw InvalidStateException(
                "Project name mismatch: expected '$expectedProjectName' but found '${snapshot.projectName}'",
            )
        }
        val expectedTotalSceneCount = params.requiredInteger("expectedTotalSceneCount")
        requireInRange(expectedTotalSceneCount, 2, PROJECT_SCENE_CAPACITY, "expectedTotalSceneCount")
        if (snapshot.totalSceneCount != expectedTotalSceneCount) {
            throw InvalidStateException(
                "Scene count mismatch: expected $expectedTotalSceneCount but found ${snapshot.totalSceneCount}",
            )
        }
        val orderElements = params.requiredObjectArray(
            "expectedSceneOrder",
            expectedTotalSceneCount,
            expectedTotalSceneCount,
        )
        val expectedSceneOrder = orderElements.mapIndexed { index, value ->
            requireOnlyFields(value, SCENE_BATCH_ITEM_FIELDS, "expectedSceneOrder[$index]")
            val sceneIndex = value.requiredInteger("sceneIndex")
            if (sceneIndex != index) {
                throw InvalidParamsException("expectedSceneOrder[$index].sceneIndex must equal $index")
            }
            val name = value.requiredString("name")
            requireMaxLength(name, MAX_OBJECT_NAME_LENGTH, "expectedSceneOrder[$index].name")
            val clipCount = value.requiredInteger("clipCount")
            if (clipCount < 0) {
                throw InvalidParamsException("expectedSceneOrder[$index].clipCount must be non-negative")
            }
            val red = value.requiredFiniteNumber("colorRed")
            val green = value.requiredFiniteNumber("colorGreen")
            val blue = value.requiredFiniteNumber("colorBlue")
            requireDoubleRange(red, 0.0, 1.0, "expectedSceneOrder[$index].colorRed")
            requireDoubleRange(green, 0.0, 1.0, "expectedSceneOrder[$index].colorGreen")
            requireDoubleRange(blue, 0.0, 1.0, "expectedSceneOrder[$index].colorBlue")
            val request = SceneBatchItemRequest(
                sceneIndex,
                name,
                clipCount,
                red.toFloat(),
                green.toFloat(),
                blue.toFloat(),
            )
            requireSceneBatchItemIdentity(snapshot.scenes[index], request, "expectedSceneOrder[$index]")
            request
        }

        val sourceElement = params.get("sourceSceneIndices")
            ?: throw InvalidParamsException("sourceSceneIndices must be an array")
        if (!sourceElement.isJsonArray) {
            throw InvalidParamsException("sourceSceneIndices must be an array")
        }
        val sourceArray = sourceElement.asJsonArray
        if (sourceArray.size() !in 1 until expectedTotalSceneCount) {
            throw InvalidParamsException(
                "sourceSceneIndices must contain between 1 and ${expectedTotalSceneCount - 1} items",
            )
        }
        val sourceIndices = sourceArray.mapIndexed { index, element ->
            element.integer("sourceSceneIndices[$index]").also {
                requireInRange(it, 0, expectedTotalSceneCount - 1, "sourceSceneIndices[$index]")
            }
        }
        if (sourceIndices.zipWithNext().any { (left, right) -> left >= right }) {
            throw InvalidParamsException(
                "sourceSceneIndices must be unique and strictly ascending in current Scene order",
            )
        }
        val destinationSceneIndex = params.requiredInteger("destinationSceneIndex")
        requireInRange(destinationSceneIndex, 0, expectedTotalSceneCount - 1, "destinationSceneIndex")
        if (destinationSceneIndex in sourceIndices) {
            throw InvalidParamsException("destinationSceneIndex must not also be a source Scene")
        }
        val placement = when (params.requiredString("placement").lowercase()) {
            "before" -> SceneMovePlacement.BEFORE
            "after" -> SceneMovePlacement.AFTER
            else -> throw InvalidParamsException("placement must be before or after")
        }
        val alreadySatisfied = calculateAlreadySatisfied && sceneBatchMoveAlreadySatisfied(
            expectedTotalSceneCount,
            sourceIndices,
            destinationSceneIndex,
            placement,
        )
        return PreparedSceneBatchTransfer(
            snapshot,
            expectedSceneOrder,
            sourceIndices.map(expectedSceneOrder::get),
            expectedSceneOrder[destinationSceneIndex],
            placement,
            alreadySatisfied,
        )
    }

    private fun requireCompleteSceneInventory(snapshot: ProjectSnapshot) {
        if (
            snapshot.sceneScrollPosition != 0 || snapshot.scenesBeforeWindow || snapshot.scenesAfterWindow ||
            snapshot.scenesTruncated || snapshot.totalSceneCount > PROJECT_SCENE_CAPACITY ||
            snapshot.scenes.size != snapshot.totalSceneCount
        ) {
            throw InvalidStateException(
                "A complete untruncated Scene inventory from bank position 0 is required; " +
                    "refresh bitwig_get_project and keep the project at $PROJECT_SCENE_CAPACITY Scenes or fewer",
            )
        }
        val ordered = snapshot.scenes.sortedBy { it.observedBankIndex }
        if (ordered.map { it.observedBankIndex } != ordered.indices.toList()) {
            throw InvalidStateException("Complete contiguous observed Scene bank indices are required")
        }
        if (ordered.map { it.position } != ordered.indices.toList()) {
            throw InvalidStateException("Complete contiguous project Scene positions are required")
        }
    }

    private fun requireSceneBatchItemIdentity(
        scene: ProjectSceneSnapshot,
        request: SceneBatchItemRequest,
        label: String,
    ) {
        if (scene.observedBankIndex != request.sceneIndex || scene.position != request.sceneIndex) {
            throw InvalidStateException("$label Scene position changed")
        }
        if (scene.name != request.expectedName) {
            throw InvalidStateException(
                "$label name mismatch: expected '${request.expectedName}' but found '${scene.name}'",
            )
        }
        if (scene.clipCount != request.expectedClipCount) {
            throw InvalidStateException(
                "$label clipCount mismatch: expected ${request.expectedClipCount} but found ${scene.clipCount}",
            )
        }
        if (
            abs(scene.colorRed - request.expectedColorRed) > SCENE_COLOR_TOLERANCE ||
            abs(scene.colorGreen - request.expectedColorGreen) > SCENE_COLOR_TOLERANCE ||
            abs(scene.colorBlue - request.expectedColorBlue) > SCENE_COLOR_TOLERANCE
        ) {
            throw InvalidStateException("$label color changed")
        }
    }

    private fun sceneBatchMoveAlreadySatisfied(
        totalSceneCount: Int,
        sourceIndices: List<Int>,
        destinationSceneIndex: Int,
        placement: SceneMovePlacement,
    ): Boolean {
        val currentOrder = (0 until totalSceneCount).toList()
        val sourceSet = sourceIndices.toSet()
        val proposedOrder = currentOrder.filterNot(sourceSet::contains).toMutableList()
        val destinationIndex = proposedOrder.indexOf(destinationSceneIndex)
        val insertionIndex = destinationIndex + if (placement == SceneMovePlacement.AFTER) 1 else 0
        proposedOrder.addAll(insertionIndex, sourceIndices)
        return proposedOrder == currentOrder
    }

    private fun sceneBatchTransferResult(
        action: String,
        operation: String,
        prepared: PreparedSceneBatchTransfer,
    ): JsonObject = actionResult(action).apply {
        addProperty("operation", operation)
        addProperty("projectName", prepared.snapshot.projectName)
        addProperty("totalSceneCount", prepared.snapshot.totalSceneCount)
        add("sourceSceneIndices", gson.toJsonTree(prepared.sources.map { it.sceneIndex }))
        add("sources", gson.toJsonTree(prepared.sources.map(::sceneBatchItemResult)))
        add("destination", gson.toJsonTree(sceneBatchItemResult(prepared.destination)))
        addProperty("placement", prepared.placement.name.lowercase())
        addProperty("alreadySatisfied", prepared.alreadySatisfied)
        addProperty("sourceOrderSubmitted", true)
        addProperty("officialSingleInsertionPointCall", true)
        addProperty("officialVarargOrderGuaranteeDocumented", false)
        addProperty("officialCallReportsSuccess", false)
        addProperty("officialCallMayNoOp", true)
        addProperty("sceneStableIdsSupported", false)
        addProperty("resultSceneAddressesReturned", false)
        addProperty("transactionalRollbackSupported", false)
    }

    private fun sceneBatchItemResult(item: SceneBatchItemRequest): Map<String, Any> = mapOf(
        "sceneIndex" to item.sceneIndex,
        "name" to item.expectedName,
        "clipCount" to item.expectedClipCount,
        "colorRed" to item.expectedColorRed,
        "colorGreen" to item.expectedColorGreen,
        "colorBlue" to item.expectedColorBlue,
    )

    private fun deleteScene(params: JsonObject): JsonObject {
        val request = sceneTargetRequest(params)
        if (!params.requiredBoolean("confirmDelete")) {
            throw InvalidParamsException("confirmDelete must be true")
        }
        val scene = observedScene(readySceneSnapshot(), request.sceneIndex)
        requireSceneIdentity(scene, request.expectedName)
        runProjectAction("scene_delete") { projectCommands.deleteScene(request) }
        return actionResult("scene_delete").apply {
            addProperty("deletedSceneIndex", request.sceneIndex)
            addProperty("deletedSceneName", scene.name)
            addProperty("deletedClipCount", scene.clipCount)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun launchScene(params: JsonObject): JsonObject {
        requireOnlyFields(params, SCENE_LAUNCH_FIELDS, "launcher_launch_scene")
        val target = sceneTargetRequest(params)
        val options = launcherLaunchOptions(params)
        val scene = observedScene(readySceneSnapshot(), target.sceneIndex)
        requireSceneIdentity(scene, target.expectedName)
        val request = SceneLaunchRequest(
            target.sceneIndex,
            target.expectedName,
            options.quantization,
            options.launchMode,
            options.alternativeSettings,
        )
        runProjectAction("launcher_launch_scene") { projectCommands.launchScene(request) }
        return actionResult("launcher_launch_scene").apply {
            addProperty("sceneIndex", request.sceneIndex)
            addProperty("sceneName", scene.name)
            addLauncherLaunchOptions(options)
        }
    }

    private fun launchLauncherClip(params: JsonObject): JsonObject {
        requireOnlyFields(params, CLIP_LAUNCH_FIELDS, "launcher_launch_clip")
        val trackIndex = params.requiredInteger("trackIndex")
        val sceneIndex = params.requiredInteger("sceneIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedClipName = params.optionalString("expectedClipName")
        expectedClipName?.let { requireMaxLength(it, MAX_OBJECT_NAME_LENGTH, "expectedClipName") }
        val options = launcherLaunchOptions(params)
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val pattern = track.launcherPatterns.firstOrNull { it.sceneIndex == sceneIndex }
            ?: throw InvalidStateException("Launcher slot $trackIndex:$sceneIndex has no clip to launch")
        if (expectedClipName != null && pattern.name != expectedClipName) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex name mismatch: expected '$expectedClipName' but found " +
                    "'${pattern.name}'",
            )
        }
        val acceptedChannelId = runProjectValue {
            projectCommands.launchLauncherClip(
                LauncherClipLaunchRequest(
                    trackIndex,
                    expectedChannelId,
                    sceneIndex,
                    options.quantization,
                    options.launchMode,
                    options.alternativeSettings,
                    expectedClipName,
                ),
            )
        }
        return actionResult("launcher_launch_clip").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", acceptedChannelId)
            addProperty("sceneIndex", sceneIndex)
            addProperty("clipName", pattern.name)
            addLauncherLaunchOptions(options)
        }
    }

    private fun launchLastTrackLauncherClip(params: JsonObject): JsonObject {
        requireOnlyFields(params, TRACK_LAST_CLIP_LAUNCH_FIELDS, "launcher_launch_last_track_clip")
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        requireMaxLength(expectedChannelId, MAX_DEVICE_ID_LENGTH, "expectedChannelId")
        val options = launcherLaunchOptions(params, alternativeSupported = false)
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val acceptedChannelId = runProjectValue {
            projectCommands.launchLastTrackLauncherClip(
                TrackLastLauncherClipLaunchRequest(
                    trackIndex,
                    expectedChannelId,
                    options.quantization,
                    options.launchMode,
                ),
            )
        }
        return actionResult("launcher_launch_last_track_clip").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", acceptedChannelId)
            addProperty("trackName", track.name)
            addLauncherLaunchOptions(options)
            addProperty("lastClipIdentityObservable", false)
            addProperty("lastClipExistsObservable", false)
            addProperty("projectContentModified", false)
        }
    }

    private fun releaseSceneLaunch(params: JsonObject): JsonObject {
        val unexpectedParameters = params.keySet() - SCENE_LAUNCH_RELEASE_FIELDS
        if (unexpectedParameters.isNotEmpty()) {
            throw InvalidParamsException(
                "launcher_release_scene contains unsupported fields: " +
                    unexpectedParameters.sorted().joinToString(", "),
            )
        }
        val target = sceneTargetRequest(params)
        val alternativeSettings = params.optionalBoolean("alternativeSettings") ?: false
        val scene = observedScene(readySceneSnapshot(), target.sceneIndex)
        requireSceneIdentity(scene, target.expectedName)
        val request = SceneLaunchReleaseRequest(target.sceneIndex, target.expectedName, alternativeSettings)
        runProjectAction("launcher_release_scene") { projectCommands.releaseSceneLaunch(request) }
        return actionResult("launcher_release_scene").apply {
            addProperty("sceneIndex", request.sceneIndex)
            addProperty("sceneName", scene.name)
            addProperty("alternativeSettings", alternativeSettings)
            addProperty("launchReleaseRequested", true)
            addProperty("forceStop", false)
            addProperty("projectContentModified", false)
        }
    }

    private fun releaseLauncherClipLaunch(params: JsonObject): JsonObject {
        val unexpectedParameters = params.keySet() - CLIP_LAUNCH_RELEASE_FIELDS
        if (unexpectedParameters.isNotEmpty()) {
            throw InvalidParamsException(
                "launcher_release_clip contains unsupported fields: " +
                    unexpectedParameters.sorted().joinToString(", "),
            )
        }
        val trackIndex = params.requiredInteger("trackIndex")
        val sceneIndex = params.requiredInteger("sceneIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        requireMaxLength(expectedChannelId, MAX_DEVICE_ID_LENGTH, "expectedChannelId")
        val expectedClipName = params.requiredString("expectedClipName")
        val alternativeSettings = params.optionalBoolean("alternativeSettings") ?: false
        requireMaxLength(expectedClipName, MAX_OBJECT_NAME_LENGTH, "expectedClipName")
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val pattern = track.launcherPatterns.firstOrNull { it.sceneIndex == sceneIndex }
            ?: throw InvalidStateException("Launcher slot $trackIndex:$sceneIndex has no clip to release")
        if (pattern.name != expectedClipName) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex name mismatch: expected '$expectedClipName' but found " +
                    "'${pattern.name}'",
            )
        }
        val acceptedChannelId = runProjectValue {
            projectCommands.releaseLauncherClipLaunch(
                LauncherClipAddressRequest(
                    trackIndex,
                    expectedChannelId,
                    sceneIndex,
                    expectedClipName,
                    alternativeSettings,
                ),
            )
        }
        return actionResult("launcher_release_clip").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", acceptedChannelId)
            addProperty("sceneIndex", sceneIndex)
            addProperty("clipName", pattern.name)
            addProperty("alternativeSettings", alternativeSettings)
            addProperty("launchReleaseRequested", true)
            addProperty("forceStop", false)
            addProperty("projectContentModified", false)
        }
    }

    private fun recordLauncherClip(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val sceneIndex = params.requiredInteger("sceneIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedSceneName = params.requiredString("expectedSceneName")
        requireMaxLength(expectedSceneName, MAX_OBJECT_NAME_LENGTH, "expectedSceneName")
        if (!params.requiredBoolean("confirmRecord")) {
            throw InvalidParamsException("confirmRecord must be true because Launcher recording creates project content")
        }
        val snapshot = readySceneSnapshot()
        val track = observedTrack(snapshot, trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val scene = observedScene(snapshot, sceneIndex)
        requireSceneIdentity(scene, expectedSceneName)
        if (!track.armed) {
            throw InvalidStateException("Track $trackIndex must be armed before Launcher recording")
        }
        if (track.launcherPatterns.any { it.sceneIndex == sceneIndex }) {
            throw InvalidStateException("Launcher slot $trackIndex:$sceneIndex must be empty before recording")
        }
        val acceptedChannelId = runProjectValue {
            projectCommands.recordLauncherClip(
                LauncherClipRecordRequest(trackIndex, expectedChannelId, sceneIndex, expectedSceneName),
            )
        }
        return actionResult("launcher_record_clip").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", acceptedChannelId)
            addProperty("sceneIndex", sceneIndex)
            addProperty("sceneName", scene.name)
            addProperty("recordingRequested", true)
            addProperty("createsProjectContent", true)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun selectLauncherSlot(params: JsonObject): JsonObject {
        val (request, track, scene, clipName) = launcherSlotTarget(params, requireContent = null)
        val acceptedChannelId = runProjectValue { projectCommands.selectLauncherSlot(request) }
        return actionResult("launcher_select_slot").apply {
            addProperty("trackIndex", request.trackIndex)
            addProperty("channelId", acceptedChannelId)
            addProperty("trackName", track.name)
            addProperty("sceneIndex", request.sceneIndex)
            addProperty("sceneName", scene.name)
            addProperty("hasContent", request.expectedHasContent)
            if (clipName == null) add("clipName", JsonNull.INSTANCE) else addProperty("clipName", clipName)
            addProperty("selectionRefreshPending", true)
            addProperty("selectionObservableForEmptySlot", false)
            addProperty("changesBitwigUi", true)
            addProperty("projectContentModified", false)
        }
    }

    private fun showLauncherSlotInEditor(params: JsonObject): JsonObject {
        val (request, track, scene, clipName) = launcherSlotTarget(params, requireContent = true)
        val acceptedChannelId = runProjectValue { projectCommands.showLauncherSlotInEditor(request) }
        return actionResult("launcher_show_slot_in_editor").apply {
            addProperty("trackIndex", request.trackIndex)
            addProperty("channelId", acceptedChannelId)
            addProperty("trackName", track.name)
            addProperty("sceneIndex", request.sceneIndex)
            addProperty("sceneName", scene.name)
            addProperty("clipName", checkNotNull(clipName))
            addProperty("contentEditorVisibilityObservable", false)
            addProperty("changesBitwigUi", true)
            addProperty("projectContentModified", false)
        }
    }

    private fun launcherSlotTarget(
        params: JsonObject,
        requireContent: Boolean?,
    ): LauncherSlotTargetValidation {
        requireOnlyFields(params, LAUNCHER_SLOT_TARGET_FIELDS, "launcher_slot_target")
        val trackIndex = params.requiredInteger("trackIndex")
        val sceneIndex = params.requiredInteger("sceneIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        requireMaxLength(expectedChannelId, MAX_DEVICE_ID_LENGTH, "expectedChannelId")
        val expectedSceneName = params.requiredString("expectedSceneName")
        requireMaxLength(expectedSceneName, MAX_OBJECT_NAME_LENGTH, "expectedSceneName")
        val expectedHasContent = params.requiredBoolean("expectedHasContent")
        if (requireContent != null && expectedHasContent != requireContent) {
            throw InvalidParamsException("expectedHasContent must be $requireContent for this operation")
        }
        val expectedClipName = params.optionalString("expectedClipName")
        if (expectedHasContent && expectedClipName == null) {
            throw InvalidParamsException("expectedClipName is required when expectedHasContent is true")
        }
        if (!expectedHasContent && expectedClipName != null) {
            throw InvalidParamsException("expectedClipName is only valid when expectedHasContent is true")
        }
        expectedClipName?.let { requireMaxLength(it, MAX_OBJECT_NAME_LENGTH, "expectedClipName") }
        val snapshot = readySceneSnapshot()
        val track = observedTrack(snapshot, trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val scene = observedScene(snapshot, sceneIndex)
        requireSceneIdentity(scene, expectedSceneName)
        val observedPattern = track.launcherPatterns.firstOrNull { it.sceneIndex == sceneIndex }
        if ((observedPattern != null) != expectedHasContent) {
            throw InvalidStateException(
                "Launcher slot $trackIndex:$sceneIndex content state mismatch: expected " +
                    "$expectedHasContent but found ${observedPattern != null}",
            )
        }
        if (expectedClipName != null && observedPattern?.name != expectedClipName) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex name mismatch: expected '$expectedClipName' but found " +
                    "'${observedPattern?.name.orEmpty()}'",
            )
        }
        return LauncherSlotTargetValidation(
            LauncherSlotTargetRequest(
                trackIndex,
                expectedChannelId,
                sceneIndex,
                expectedSceneName,
                expectedHasContent,
                expectedClipName,
            ),
            track,
            scene,
            observedPattern?.name,
        )
    }

    private fun createLauncherClipAtOrAfter(params: JsonObject): JsonObject {
        requireOnlyFields(
            params,
            LAUNCHER_CLIP_CREATE_AT_OR_AFTER_FIELDS,
            "launcher_create_clip_at_or_after",
        )
        val trackIndex = params.requiredInteger("trackIndex")
        val absoluteSlotIndex = params.requiredInteger("absoluteSlotIndex")
        val expectedTotalSceneCount = params.requiredInteger("expectedTotalSceneCount")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val lengthInBeats = params.optionalInteger("lengthInBeats")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(
            absoluteSlotIndex,
            0,
            MAX_ABSOLUTE_LAUNCHER_SLOT_INDEX,
            "absoluteSlotIndex",
        )
        if (expectedTotalSceneCount < 0) {
            throw InvalidParamsException("expectedTotalSceneCount must be non-negative")
        }
        requireMaxLength(expectedChannelId, MAX_DEVICE_ID_LENGTH, "expectedChannelId")
        lengthInBeats?.let { requireInRange(it, 1, MAX_CLIP_LENGTH_BEATS, "lengthInBeats") }
        requireAtOrAfterConfirmations(params, "confirmCreate")
        val snapshot = readySceneSnapshot()
        if (snapshot.totalSceneCount != expectedTotalSceneCount) {
            throw InvalidStateException(
                "Scene count mismatch: expected $expectedTotalSceneCount but found ${snapshot.totalSceneCount}",
            )
        }
        val track = observedTrack(snapshot, trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        if (!track.canHoldNoteData && !track.canHoldAudioData) {
            throw InvalidStateException("Track $trackIndex cannot hold Launcher Clip content")
        }
        val acceptedChannelId = runProjectValue {
            projectCommands.createLauncherClipAtOrAfter(
                LauncherClipCreateAtOrAfterRequest(
                    trackIndex,
                    expectedChannelId,
                    absoluteSlotIndex,
                    expectedTotalSceneCount,
                    lengthInBeats,
                ),
            )
        }
        return launcherAtOrAfterResult(
            action = "launcher_create_clip_at_or_after",
            track = track,
            channelId = acceptedChannelId,
            absoluteSlotIndex = absoluteSlotIndex,
            expectedTotalSceneCount = expectedTotalSceneCount,
        ).apply {
            addNullableInt("requestedLengthInBeats", lengthInBeats)
            addProperty("usesDefaultClipLength", lengthInBeats == null)
            addProperty("recordingRequested", false)
            addProperty("createsProjectContent", true)
        }
    }

    private fun recordLauncherClipAtOrAfter(params: JsonObject): JsonObject {
        requireOnlyFields(
            params,
            LAUNCHER_CLIP_RECORD_AT_OR_AFTER_FIELDS,
            "launcher_record_clip_at_or_after",
        )
        val trackIndex = params.requiredInteger("trackIndex")
        val absoluteSlotIndex = params.requiredInteger("absoluteSlotIndex")
        val expectedTotalSceneCount = params.requiredInteger("expectedTotalSceneCount")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(
            absoluteSlotIndex,
            0,
            MAX_ABSOLUTE_LAUNCHER_SLOT_INDEX,
            "absoluteSlotIndex",
        )
        if (expectedTotalSceneCount < 0) {
            throw InvalidParamsException("expectedTotalSceneCount must be non-negative")
        }
        requireMaxLength(expectedChannelId, MAX_DEVICE_ID_LENGTH, "expectedChannelId")
        requireAtOrAfterConfirmations(params, "confirmRecord")
        val snapshot = readySceneSnapshot()
        if (snapshot.totalSceneCount != expectedTotalSceneCount) {
            throw InvalidStateException(
                "Scene count mismatch: expected $expectedTotalSceneCount but found ${snapshot.totalSceneCount}",
            )
        }
        val track = observedTrack(snapshot, trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        if (!track.canHoldNoteData && !track.canHoldAudioData) {
            throw InvalidStateException("Track $trackIndex cannot hold Launcher Clip content")
        }
        if (!track.armed) {
            throw InvalidStateException("Track $trackIndex must be armed before Launcher recording")
        }
        val acceptedChannelId = runProjectValue {
            projectCommands.recordLauncherClipAtOrAfter(
                LauncherClipRecordAtOrAfterRequest(
                    trackIndex,
                    expectedChannelId,
                    absoluteSlotIndex,
                    expectedTotalSceneCount,
                ),
            )
        }
        return launcherAtOrAfterResult(
            action = "launcher_record_clip_at_or_after",
            track = track,
            channelId = acceptedChannelId,
            absoluteSlotIndex = absoluteSlotIndex,
            expectedTotalSceneCount = expectedTotalSceneCount,
        ).apply {
            addProperty("recordingRequested", true)
            addProperty("createsProjectContent", true)
        }
    }

    private fun requireAtOrAfterConfirmations(params: JsonObject, actionConfirmation: String) {
        if (!params.requiredBoolean(actionConfirmation)) {
            throw InvalidParamsException("$actionConfirmation must be true")
        }
        if (!params.requiredBoolean("confirmAtOrAfter")) {
            throw InvalidParamsException("confirmAtOrAfter must be true because the exact target slot is not fixed")
        }
        if (!params.requiredBoolean("confirmMayCreateScene")) {
            throw InvalidParamsException("confirmMayCreateScene must be true")
        }
    }

    private fun launcherAtOrAfterResult(
        action: String,
        track: ProjectTrackSnapshot,
        channelId: String,
        absoluteSlotIndex: Int,
        expectedTotalSceneCount: Int,
    ): JsonObject = actionResult(action).apply {
        addProperty("trackIndex", track.observedBankIndex)
        addProperty("channelId", channelId)
        addProperty("trackName", track.name)
        addProperty("requestedAbsoluteSlotIndex", absoluteSlotIndex)
        addProperty("observedSceneCountBefore", expectedTotalSceneCount)
        addProperty("atOrAfter", true)
        addProperty("mayCreateScene", true)
        addProperty("actualSlotIndexObservableFromCommand", false)
        addProperty("newClipSelectedByBitwig", true)
        addProperty("resolveActualTargetWithSelectedClipRefresh", true)
        addProperty("inventoryRefreshPending", true)
    }

    private fun selectAbsoluteLauncherSlot(params: JsonObject): JsonObject {
        requireOnlyFields(
            params,
            LAUNCHER_ABSOLUTE_SLOT_SELECT_FIELDS,
            "launcher_select_absolute_slot",
        )
        val trackIndex = params.requiredInteger("trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val absoluteSlotIndex = params.requiredInteger("absoluteSlotIndex")
        val expectedTotalSceneCount = params.requiredInteger("expectedTotalSceneCount")
        val expectedSceneName = params.optionalString("expectedSceneName")
        val confirmUnobservedScene = params.optionalBoolean("confirmUnobservedScene") ?: false
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(
            absoluteSlotIndex,
            0,
            MAX_ABSOLUTE_LAUNCHER_SLOT_INDEX,
            "absoluteSlotIndex",
        )
        if (expectedTotalSceneCount <= 0) {
            throw InvalidParamsException("expectedTotalSceneCount must be positive")
        }
        if (absoluteSlotIndex >= expectedTotalSceneCount) {
            throw InvalidParamsException("absoluteSlotIndex must be less than expectedTotalSceneCount")
        }
        requireMaxLength(expectedChannelId, MAX_DEVICE_ID_LENGTH, "expectedChannelId")
        expectedSceneName?.let { requireMaxLength(it, MAX_OBJECT_NAME_LENGTH, "expectedSceneName") }

        val snapshot = readySceneSnapshot()
        if (snapshot.totalSceneCount != expectedTotalSceneCount) {
            throw InvalidStateException(
                "Scene count mismatch: expected $expectedTotalSceneCount but found ${snapshot.totalSceneCount}",
            )
        }
        val track = observedTrack(snapshot, trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val scene = snapshot.scenes.firstOrNull { it.position == absoluteSlotIndex }
        if (scene != null) {
            if (expectedSceneName == null) {
                throw InvalidParamsException("expectedSceneName is required when the absolute Scene is observed")
            }
            if (confirmUnobservedScene) {
                throw InvalidParamsException("confirmUnobservedScene must not be true for an observed Scene")
            }
            requireSceneIdentity(scene, expectedSceneName)
        } else {
            if (expectedSceneName != null) {
                throw InvalidParamsException("expectedSceneName is only valid when the absolute Scene is observed")
            }
            if (!confirmUnobservedScene) {
                throw InvalidParamsException(
                    "confirmUnobservedScene must be true when the absolute Scene is outside the observed window",
                )
            }
        }

        val acceptedChannelId = runProjectValue {
            projectCommands.selectAbsoluteLauncherSlot(
                LauncherAbsoluteSlotSelectRequest(
                    trackIndex,
                    expectedChannelId,
                    absoluteSlotIndex,
                    expectedTotalSceneCount,
                    expectedSceneName,
                ),
            )
        }
        val observedPattern = scene?.let { observedScene ->
            track.launcherPatterns.firstOrNull { it.sceneIndex == observedScene.observedBankIndex }
        }
        return actionResult("launcher_select_absolute_slot").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", acceptedChannelId)
            addProperty("trackName", track.name)
            addProperty("absoluteSlotIndex", absoluteSlotIndex)
            addProperty("totalSceneCount", expectedTotalSceneCount)
            addProperty("sceneObserved", scene != null)
            addNullableInt("observedSceneBankIndex", scene?.observedBankIndex)
            if (scene == null) add("sceneName", JsonNull.INSTANCE) else addProperty("sceneName", scene.name)
            if (scene == null) {
                add("hasContent", JsonNull.INSTANCE)
                add("clipName", JsonNull.INSTANCE)
            } else {
                addProperty("hasContent", observedPattern != null)
                if (observedPattern == null) add("clipName", JsonNull.INSTANCE)
                else addProperty("clipName", observedPattern.name)
            }
            addProperty("selectionRefreshPending", true)
            addProperty("selectionObservableForEmptyOrUnobservedSlot", false)
            addProperty("changesBitwigUi", true)
            addProperty("projectContentModified", false)
        }
    }

    private fun duplicateLauncherClipUnspecified(params: JsonObject): JsonObject {
        requireOnlyFields(
            params,
            LAUNCHER_CLIP_DUPLICATE_UNSPECIFIED_FIELDS,
            "launcher_duplicate_clip_unspecified",
        )
        val trackIndex = params.requiredInteger("trackIndex")
        val sceneIndex = params.requiredInteger("sceneIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedSceneName = params.requiredString("expectedSceneName")
        val expectedClipName = params.requiredString("expectedClipName")
        val expectedTotalSceneCount = params.requiredInteger("expectedTotalSceneCount")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        if (expectedTotalSceneCount <= 0) {
            throw InvalidParamsException("expectedTotalSceneCount must be positive")
        }
        requireMaxLength(expectedChannelId, MAX_DEVICE_ID_LENGTH, "expectedChannelId")
        requireMaxLength(expectedSceneName, MAX_OBJECT_NAME_LENGTH, "expectedSceneName")
        requireMaxLength(expectedClipName, MAX_OBJECT_NAME_LENGTH, "expectedClipName")
        if (!params.requiredBoolean("confirmDuplicate")) {
            throw InvalidParamsException("confirmDuplicate must be true")
        }
        if (!params.requiredBoolean("confirmUnspecifiedDestination")) {
            throw InvalidParamsException(
                "confirmUnspecifiedDestination must be true because the official call does not document its target",
            )
        }

        val snapshot = readySceneSnapshot()
        if (snapshot.totalSceneCount != expectedTotalSceneCount) {
            throw InvalidStateException(
                "Scene count mismatch: expected $expectedTotalSceneCount but found ${snapshot.totalSceneCount}",
            )
        }
        val track = observedTrack(snapshot, trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val scene = observedScene(snapshot, sceneIndex)
        requireSceneIdentity(scene, expectedSceneName)
        val pattern = observedLauncherPattern(track, sceneIndex)
        if (pattern.name != expectedClipName) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex name mismatch: expected '$expectedClipName' but found " +
                    "'${pattern.name}'",
            )
        }
        val acceptedChannelId = runProjectValue {
            projectCommands.duplicateLauncherClipUnspecified(
                LauncherClipDuplicateUnspecifiedRequest(
                    trackIndex,
                    expectedChannelId,
                    sceneIndex,
                    expectedSceneName,
                    expectedClipName,
                    expectedTotalSceneCount,
                ),
            )
        }
        return actionResult("launcher_duplicate_clip_unspecified").apply {
            addProperty("sourceTrackIndex", trackIndex)
            addProperty("sourceChannelId", acceptedChannelId)
            addProperty("sourceTrackName", track.name)
            addProperty("sourceSceneIndex", sceneIndex)
            addProperty("sourceSceneName", scene.name)
            addProperty("sourceClipName", pattern.name)
            addProperty("duplicateRequested", true)
            addProperty("projectContentCreated", true)
            addProperty("destinationSemanticsDocumented", false)
            addProperty("destinationAddressObservableFromCommand", false)
            addProperty("sceneCreationBehaviorDocumented", false)
            addProperty("preferExactDestinationCopyWhenTargetMatters", true)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun launcherLaunchOptions(
        params: JsonObject,
        alternativeSupported: Boolean = true,
    ): LauncherLaunchOptions {
        val quantization = params.optionalString("quantization")?.lowercase()
        val launchMode = params.optionalString("launchMode")?.lowercase()
        val alternativeSettings = params.optionalBoolean("alternativeSettings") ?: false
        if (!alternativeSupported && params.has("alternativeSettings")) {
            throw InvalidParamsException("alternativeSettings is not supported by this launcher operation")
        }
        if (alternativeSettings && (quantization != null || launchMode != null)) {
            throw InvalidParamsException(
                "alternativeSettings=true cannot be combined with quantization or launchMode",
            )
        }
        quantization?.let {
            if (it !in CLIP_LAUNCH_QUANTIZATION_VALUES) {
                throw InvalidParamsException(
                    "quantization must be one of ${CLIP_LAUNCH_QUANTIZATION_VALUES.joinToString()}",
                )
            }
        }
        launchMode?.let {
            if (it !in CLIP_LAUNCH_MODE_VALUES) {
                throw InvalidParamsException("launchMode must be one of ${CLIP_LAUNCH_MODE_VALUES.joinToString()}")
            }
        }
        return LauncherLaunchOptions(quantization, launchMode, alternativeSettings)
    }

    private fun JsonObject.addLauncherLaunchOptions(options: LauncherLaunchOptions) {
        addProperty("quantization", options.quantization ?: "default")
        addProperty("launchMode", options.launchMode ?: "default")
        addProperty("alternativeSettings", options.alternativeSettings)
        addProperty(
            "explicitLaunchOptions",
            options.alternativeSettings || options.quantization != null || options.launchMode != null,
        )
    }

    private fun copyLauncherClip(params: JsonObject): JsonObject {
        val request = launcherClipTransferRequest(params)
        validateLauncherClipTransfer(readySceneSnapshot(), request)
        runProjectAction("launcher_copy_clip") { projectCommands.copyLauncherClip(request) }
        return actionResult("launcher_copy_clip").apply {
            addLauncherClipTransferResult(request)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun moveLauncherClip(params: JsonObject): JsonObject {
        val request = launcherClipTransferRequest(params)
        validateLauncherClipTransfer(readySceneSnapshot(), request)
        runProjectAction("launcher_move_clip") { projectCommands.moveLauncherClip(request) }
        return actionResult("launcher_move_clip").apply {
            addLauncherClipTransferResult(request)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun deleteLauncherClip(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val sceneIndex = params.requiredInteger("sceneIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedSceneName = params.requiredString("expectedSceneName")
        val expectedClipName = params.requiredString("expectedClipName")
        requireMaxLength(expectedSceneName, MAX_OBJECT_NAME_LENGTH, "expectedSceneName")
        requireMaxLength(expectedClipName, MAX_OBJECT_NAME_LENGTH, "expectedClipName")
        if (!params.requiredBoolean("confirmDelete")) {
            throw InvalidParamsException("confirmDelete must be true")
        }
        val snapshot = readySceneSnapshot()
        val track = observedTrack(snapshot, trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        requireSceneIdentity(observedScene(snapshot, sceneIndex), expectedSceneName)
        val pattern = observedLauncherPattern(track, sceneIndex)
        if (pattern.name != expectedClipName) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex name mismatch: expected '$expectedClipName' but found " +
                    "'${pattern.name}'",
            )
        }
        val request = LauncherClipDeleteRequest(
            trackIndex,
            expectedChannelId,
            sceneIndex,
            expectedSceneName,
            expectedClipName,
        )
        runProjectAction("launcher_delete_clip") { projectCommands.deleteLauncherClip(request) }
        return actionResult("launcher_delete_clip").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", expectedChannelId)
            addProperty("sceneIndex", sceneIndex)
            addProperty("sceneName", expectedSceneName)
            addProperty("deletedClipName", expectedClipName)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun setLauncherClipColor(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val sceneIndex = params.requiredInteger("sceneIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedSceneName = params.requiredString("expectedSceneName")
        val expectedClipName = params.requiredString("expectedClipName")
        requireMaxLength(expectedSceneName, MAX_OBJECT_NAME_LENGTH, "expectedSceneName")
        requireMaxLength(expectedClipName, MAX_OBJECT_NAME_LENGTH, "expectedClipName")
        val (red, green, blue) = requiredRgbColor(params)
        val snapshot = readySceneSnapshot()
        val track = observedTrack(snapshot, trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        requireSceneIdentity(observedScene(snapshot, sceneIndex), expectedSceneName)
        val pattern = observedLauncherPattern(track, sceneIndex)
        if (pattern.name != expectedClipName) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex name mismatch: expected '$expectedClipName' but found " +
                    "'${pattern.name}'",
            )
        }
        val channelId = runProjectValue {
            projectCommands.setLauncherClipColor(
                LauncherClipColorUpdateRequest(
                    trackIndex,
                    expectedChannelId,
                    sceneIndex,
                    expectedSceneName,
                    expectedClipName,
                    red,
                    green,
                    blue,
                ),
            )
        }
        return colorActionResult("launcher_set_clip_color", channelId, red, green, blue).apply {
            addProperty("trackIndex", trackIndex)
            addProperty("sceneIndex", sceneIndex)
            addProperty("sceneName", expectedSceneName)
            addProperty("clipName", pattern.name)
            addProperty("selectionRequired", false)
        }
    }

    private fun launcherClipTransferRequest(params: JsonObject): LauncherClipTransferRequest {
        val sourceTrackIndex = params.requiredInteger("sourceTrackIndex")
        val sourceSceneIndex = params.requiredInteger("sourceSceneIndex")
        val destinationTrackIndex = params.requiredInteger("destinationTrackIndex")
        val destinationSceneIndex = params.requiredInteger("destinationSceneIndex")
        requireInRange(sourceTrackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "sourceTrackIndex")
        requireInRange(sourceSceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sourceSceneIndex")
        requireInRange(destinationTrackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "destinationTrackIndex")
        requireInRange(destinationSceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "destinationSceneIndex")
        if (sourceTrackIndex == destinationTrackIndex && sourceSceneIndex == destinationSceneIndex) {
            throw InvalidParamsException("Source and destination Launcher slots must be different")
        }
        val request = LauncherClipTransferRequest(
            sourceTrackIndex = sourceTrackIndex,
            expectedSourceChannelId = params.requiredNonBlankString("expectedSourceChannelId"),
            sourceSceneIndex = sourceSceneIndex,
            expectedSourceSceneName = params.requiredString("expectedSourceSceneName"),
            expectedSourceClipName = params.requiredString("expectedSourceClipName"),
            destinationTrackIndex = destinationTrackIndex,
            expectedDestinationChannelId = params.requiredNonBlankString("expectedDestinationChannelId"),
            destinationSceneIndex = destinationSceneIndex,
            expectedDestinationSceneName = params.requiredString("expectedDestinationSceneName"),
        )
        listOf(
            "expectedSourceSceneName" to request.expectedSourceSceneName,
            "expectedSourceClipName" to request.expectedSourceClipName,
            "expectedDestinationSceneName" to request.expectedDestinationSceneName,
        ).forEach { (name, value) -> requireMaxLength(value, MAX_OBJECT_NAME_LENGTH, name) }
        return request
    }

    private fun validateLauncherClipTransfer(
        snapshot: ProjectSnapshot,
        request: LauncherClipTransferRequest,
    ) {
        val sourceTrack = observedTrack(snapshot, request.sourceTrackIndex)
        val destinationTrack = observedTrack(snapshot, request.destinationTrackIndex)
        requireTrackIdentity(sourceTrack, request.sourceTrackIndex, request.expectedSourceChannelId)
        requireTrackIdentity(
            destinationTrack,
            request.destinationTrackIndex,
            request.expectedDestinationChannelId,
        )
        requireSceneIdentity(
            observedScene(snapshot, request.sourceSceneIndex),
            request.expectedSourceSceneName,
        )
        requireSceneIdentity(
            observedScene(snapshot, request.destinationSceneIndex),
            request.expectedDestinationSceneName,
        )
        val sourcePattern = observedLauncherPattern(sourceTrack, request.sourceSceneIndex)
        if (sourcePattern.name != request.expectedSourceClipName) {
            throw InvalidStateException(
                "Source Launcher clip name mismatch: expected '${request.expectedSourceClipName}' but found " +
                    "'${sourcePattern.name}'",
            )
        }
        if (destinationTrack.launcherPatterns.any { it.sceneIndex == request.destinationSceneIndex }) {
            throw InvalidStateException(
                "Destination Launcher slot ${request.destinationTrackIndex}:${request.destinationSceneIndex} " +
                    "is not empty",
            )
        }
    }

    private fun observedLauncherPattern(
        track: ProjectTrackSnapshot,
        sceneIndex: Int,
    ): LauncherPatternSnapshot = track.launcherPatterns.firstOrNull { it.sceneIndex == sceneIndex }
        ?: throw InvalidStateException("Launcher slot ${track.index}:$sceneIndex has no clip")

    private fun JsonObject.addLauncherClipTransferResult(request: LauncherClipTransferRequest) {
        addProperty("sourceTrackIndex", request.sourceTrackIndex)
        addProperty("sourceChannelId", request.expectedSourceChannelId)
        addProperty("sourceSceneIndex", request.sourceSceneIndex)
        addProperty("sourceClipName", request.expectedSourceClipName)
        addProperty("destinationTrackIndex", request.destinationTrackIndex)
        addProperty("destinationChannelId", request.expectedDestinationChannelId)
        addProperty("destinationSceneIndex", request.destinationSceneIndex)
    }

    private fun stopTrackLauncher(params: JsonObject): JsonObject {
        requireOnlyFields(params, TRACK_LAUNCHER_STOP_FIELDS, "launcher_stop_track")
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        requireMaxLength(expectedChannelId, MAX_DEVICE_ID_LENGTH, "expectedChannelId")
        val alternativeSettings = params.optionalBoolean("alternativeSettings") ?: false
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val acceptedChannelId = runProjectValue {
            projectCommands.stopTrackLauncher(
                TrackLauncherStopRequest(trackIndex, expectedChannelId, alternativeSettings),
            )
        }
        return actionResult("launcher_stop_track").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", acceptedChannelId)
            addProperty("trackName", track.name)
            addProperty("alternativeSettings", alternativeSettings)
            addProperty("projectContentModified", false)
        }
    }

    private fun stopLauncher(params: JsonObject): JsonObject {
        requireOnlyFields(params, LAUNCHER_STOP_FIELDS, "launcher_stop")
        val alternativeSettings = params.optionalBoolean("alternativeSettings") ?: false
        readyProjectSnapshot()
        runProjectAction("launcher_stop") {
            projectCommands.stopLauncher(LauncherStopRequest(alternativeSettings))
        }
        return actionResult("launcher_stop").apply {
            addProperty("allProjectTracks", true)
            addProperty("alternativeSettings", alternativeSettings)
            addProperty("projectContentModified", false)
        }
    }

    private fun returnAllToArrangement(): JsonObject {
        readyProjectSnapshot()
        runProjectAction("launcher_return_all_to_arrangement") {
            projectCommands.returnAllToArrangement()
        }
        return actionResult("launcher_return_all_to_arrangement").apply {
            addProperty("allProjectTracks", true)
        }
    }

    private fun returnTrackToArrangement(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val acceptedChannelId = runProjectValue {
            projectCommands.returnTrackToArrangement(TrackAddressRequest(trackIndex, expectedChannelId))
        }
        return actionResult("track_return_to_arrangement").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", acceptedChannelId)
        }
    }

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

    private fun continueTransport(params: JsonObject): JsonObject {
        val request = transportNavigationRequest(params, "transport_continue")
        transportCommands.continuePlayback(request)
        return transportNavigationResult("transport_continue", "continuePlayback", request).apply {
            addProperty("playbackRequested", true)
            addProperty("restartsFromPlayStartWhenAlreadyPlaying", false)
        }
    }

    private fun restartTransport(params: JsonObject): JsonObject {
        val request = transportNavigationRequest(params, "transport_restart")
        transportCommands.restartPlayback(request)
        return transportNavigationResult("transport_restart", "restart", request).apply {
            addProperty("playbackRequested", true)
            addProperty("restartsFromPlayStartWhenAlreadyPlaying", true)
            addProperty("stoppedBehaviorStartsPlayback", true)
        }
    }

    private fun jumpTransportToPlayStart(params: JsonObject): JsonObject {
        val request = transportNavigationRequest(params, "transport_jump_to_play_start")
        transportCommands.jumpToPlayStartPosition(request)
        return transportNavigationResult(
            "transport_jump_to_play_start",
            "jumpToPlayStartPosition",
            request,
        ).apply {
            addProperty("targetPositionBeats", request.expectedPlayStartPositionBeats)
            addProperty("playbackStateChangeRequested", false)
        }
    }

    private fun transportNavigationRequest(
        params: JsonObject,
        action: String,
    ): TransportNavigationRequest {
        requireOnlyFields(params, TRANSPORT_NAVIGATION_FIELDS, action)
        val expectedPlaying = params.requiredBoolean("expectedPlaying")
        val expectedRecording = params.requiredBoolean("expectedRecording")
        if (expectedRecording) {
            throw InvalidParamsException("expectedRecording must be false; transport navigation is blocked while recording")
        }
        val expectedPositionBeats = params.requiredFiniteNumber("expectedPositionBeats")
        val expectedPlayStartPositionBeats = params.requiredFiniteNumber("expectedPlayStartPositionBeats")
        requireDoubleRange(expectedPositionBeats, 0.0, MAX_TIMELINE_BEATS, "expectedPositionBeats")
        requireDoubleRange(
            expectedPlayStartPositionBeats,
            0.0,
            MAX_TIMELINE_BEATS,
            "expectedPlayStartPositionBeats",
        )
        if (!params.requiredBoolean("confirmNavigation")) {
            throw InvalidParamsException("confirmNavigation must be true")
        }
        val snapshot = transportSnapshot()
        if (snapshot.playing != expectedPlaying) {
            throw InvalidStateException(
                "Transport playing state mismatch: expected $expectedPlaying but found ${snapshot.playing}",
            )
        }
        if (snapshot.recording != expectedRecording) {
            throw InvalidStateException(
                "Transport recording state mismatch: expected $expectedRecording but found ${snapshot.recording}",
            )
        }
        if (abs(snapshot.positionBeats - expectedPositionBeats) > TRANSPORT_POSITION_TOLERANCE) {
            throw InvalidStateException(
                "Transport position mismatch: expected $expectedPositionBeats but found ${snapshot.positionBeats}",
            )
        }
        if (
            abs(snapshot.playStartPositionBeats - expectedPlayStartPositionBeats) >
            TRANSPORT_POSITION_TOLERANCE
        ) {
            throw InvalidStateException(
                "Transport play-start position mismatch: expected $expectedPlayStartPositionBeats but found " +
                    snapshot.playStartPositionBeats,
            )
        }
        return TransportNavigationRequest(
            expectedPlaying,
            expectedRecording,
            expectedPositionBeats,
            expectedPlayStartPositionBeats,
        )
    }

    private fun transportNavigationResult(
        action: String,
        officialMethod: String,
        request: TransportNavigationRequest,
    ): JsonObject = actionResult(action).apply {
        addProperty("officialMethod", officialMethod)
        addProperty("expectedPlaying", request.expectedPlaying)
        addProperty("expectedRecording", request.expectedRecording)
        addProperty("expectedPositionBeats", request.expectedPositionBeats)
        addProperty("expectedPlayStartPositionBeats", request.expectedPlayStartPositionBeats)
        addProperty("recordingProtected", true)
        addProperty("projectContentModified", false)
        addProperty("observerRefreshPending", true)
    }

    private fun startRecording(params: JsonObject): JsonObject {
        if (!params.requiredBoolean("confirmRecord")) {
            throw InvalidParamsException("confirmRecord must be true because recording can create project content")
        }
        if (transportSnapshot().recording) {
            throw InvalidStateException("Bitwig transport is already recording")
        }
        transportCommands.startRecording()
        return actionResult("transport_record").apply {
            addProperty("recordingRequested", true)
            addProperty("createsProjectContent", true)
        }
    }

    private fun setAutomationWrite(params: JsonObject): JsonObject {
        val mode = params.optionalString("mode")
        mode?.let {
            if (it !in AUTOMATION_WRITE_MODES) {
                throw InvalidParamsException(
                    "mode must be one of ${AUTOMATION_WRITE_MODES.joinToString()}",
                )
            }
        }
        val arrangerEnabled = params.optionalBoolean("arrangerEnabled")
        val launcherEnabled = params.optionalBoolean("launcherEnabled")
        val resetOverrides = params.optionalBoolean("resetOverrides") ?: false
        if (params.has("resetOverrides") && !resetOverrides) {
            throw InvalidParamsException("resetOverrides must be true when provided")
        }
        if (mode == null && arrangerEnabled == null && launcherEnabled == null && !resetOverrides) {
            throw InvalidParamsException("At least one automation write field must be provided")
        }
        if ((arrangerEnabled == true || launcherEnabled == true) &&
            params.optionalBoolean("confirmAutomationWrite") != true
        ) {
            throw InvalidParamsException(
                "confirmAutomationWrite must be true when enabling automation write",
            )
        }
        val request = AutomationWriteSettingsRequest(
            mode = mode,
            arrangerEnabled = arrangerEnabled,
            launcherEnabled = launcherEnabled,
            resetOverrides = resetOverrides,
        )
        transportCommands.setAutomationWrite(request)
        val changes = JsonObject().apply {
            mode?.let { addProperty("mode", it) }
            arrangerEnabled?.let { addProperty("arrangerEnabled", it) }
            launcherEnabled?.let { addProperty("launcherEnabled", it) }
            if (resetOverrides) addProperty("resetOverrides", true)
        }
        return actionResult("transport_set_automation_write").apply {
            add("modifiedFields", gson.toJsonTree(changes.keySet().toList()))
            add("changes", changes)
            addProperty("automationMayWriteProjectContent", arrangerEnabled == true || launcherEnabled == true)
        }
    }

    private fun setRecordingQuantization(params: JsonObject): JsonObject {
        val requestedGrid = params.optionalString("grid")
        val grid = requestedGrid?.let { value ->
            RECORD_QUANTIZATION_GRIDS.firstOrNull { it.equals(value, ignoreCase = true) }
                ?: throw InvalidParamsException(
                    "grid must be one of ${RECORD_QUANTIZATION_GRIDS.joinToString()}",
                )
        }
        val quantizeNoteLength = params.optionalBoolean("quantizeNoteLength")
        if (grid == null && quantizeNoteLength == null) {
            throw InvalidParamsException("At least one recording quantization field must be provided")
        }
        transportCommands.setRecordingQuantization(
            RecordingQuantizationSettingsRequest(grid, quantizeNoteLength),
        )
        val changes = JsonObject().apply {
            grid?.let { addProperty("grid", it) }
            quantizeNoteLength?.let { addProperty("quantizeNoteLength", it) }
        }
        return actionResult("transport_set_recording_quantization").apply {
            add("modifiedFields", gson.toJsonTree(changes.keySet().toList()))
            add("changes", changes)
        }
    }

    private fun setAudioEngine(params: JsonObject): JsonObject {
        val active = params.requiredBoolean("active")
        if (!active && params.optionalBoolean("confirmDeactivate") != true) {
            throw InvalidParamsException("confirmDeactivate must be true when deactivating the audio engine")
        }
        transportCommands.setAudioEngineActive(active)
        return actionResult("application_set_audio_engine").apply {
            addProperty("active", active)
        }
    }

    private fun setTransport(params: JsonObject): JsonObject {
        val request = TransportSettingsRequest(
            arrangerOverdubEnabled = params.optionalBoolean("arrangerOverdubEnabled"),
            launcherOverdubEnabled = params.optionalBoolean("launcherOverdubEnabled"),
            loopEnabled = params.optionalBoolean("loopEnabled"),
            loopStartBeats = params.optionalFiniteNumber("loopStartBeats"),
            loopDurationBeats = params.optionalFiniteNumber("loopDurationBeats"),
            punchInEnabled = params.optionalBoolean("punchInEnabled"),
            punchOutEnabled = params.optionalBoolean("punchOutEnabled"),
            punchInPositionBeats = params.optionalFiniteNumber("punchInPositionBeats"),
            punchOutPositionBeats = params.optionalFiniteNumber("punchOutPositionBeats"),
            metronomeEnabled = params.optionalBoolean("metronomeEnabled"),
            metronomeTicksEnabled = params.optionalBoolean("metronomeTicksEnabled"),
            metronomeVolumeNormalized = params.optionalFiniteNumber("metronomeVolumeNormalized"),
            preRoll = params.optionalString("preRoll"),
            timeSignatureNumerator = params.optionalInteger("timeSignatureNumerator"),
            timeSignatureDenominator = params.optionalInteger("timeSignatureDenominator"),
            fillModeActive = params.optionalBoolean("fillModeActive"),
            defaultLaunchQuantization = params.optionalString("defaultLaunchQuantization"),
            metronomeAudibleDuringPreRoll = params.optionalBoolean("metronomeAudibleDuringPreRoll"),
            playStartPositionBeats = params.optionalFiniteNumber("playStartPositionBeats"),
            crossfadeNormalized = params.optionalFiniteNumber("crossfadeNormalized"),
            clipLauncherPostRecordingAction =
                params.optionalString("clipLauncherPostRecordingAction")?.lowercase(),
            clipLauncherPostRecordingTimeOffsetBeats =
                params.optionalFiniteNumber("clipLauncherPostRecordingTimeOffsetBeats"),
        )
        request.loopStartBeats?.let {
            if (it !in 0.0..MAX_TIMELINE_BEATS) {
                throw InvalidParamsException("loopStartBeats must be between 0.0 and $MAX_TIMELINE_BEATS")
            }
        }
        request.loopDurationBeats?.let {
            if (it <= 0.0 || it > MAX_TIMELINE_BEATS) {
                throw InvalidParamsException("loopDurationBeats must be greater than 0.0 and at most $MAX_TIMELINE_BEATS")
            }
        }
        if ((request.punchInPositionBeats == null) != (request.punchOutPositionBeats == null)) {
            throw InvalidParamsException(
                "punchInPositionBeats and punchOutPositionBeats must be provided together",
            )
        }
        request.punchInPositionBeats?.let {
            requireDoubleRange(it, 0.0, MAX_TIMELINE_BEATS, "punchInPositionBeats")
        }
        request.punchOutPositionBeats?.let {
            requireDoubleRange(it, 0.0, MAX_TIMELINE_BEATS, "punchOutPositionBeats")
        }
        if (
            request.punchInPositionBeats != null && request.punchOutPositionBeats != null &&
            request.punchOutPositionBeats <= request.punchInPositionBeats
        ) {
            throw InvalidParamsException("punchOutPositionBeats must be greater than punchInPositionBeats")
        }
        if (
            (request.punchInEnabled == true || request.punchOutEnabled == true) &&
            request.punchInPositionBeats == null
        ) {
            val snapshot = transportSnapshot()
            if (snapshot.punchOutPositionBeats <= snapshot.punchInPositionBeats) {
                throw InvalidStateException(
                    "Current Punch Out position must be greater than Punch In position before enabling Punch",
                )
            }
        }
        request.metronomeVolumeNormalized?.let {
            if (it !in 0.0..1.0) {
                throw InvalidParamsException("metronomeVolumeNormalized must be between 0.0 and 1.0")
            }
        }
        request.playStartPositionBeats?.let {
            requireDoubleRange(it, 0.0, MAX_TIMELINE_BEATS, "playStartPositionBeats")
        }
        request.crossfadeNormalized?.let {
            requireDoubleRange(it, 0.0, 1.0, "crossfadeNormalized")
        }
        request.clipLauncherPostRecordingTimeOffsetBeats?.let {
            requireDoubleRange(it, 0.0, MAX_TIMELINE_BEATS, "clipLauncherPostRecordingTimeOffsetBeats")
        }
        if ((request.timeSignatureNumerator == null) != (request.timeSignatureDenominator == null)) {
            throw InvalidParamsException(
                "timeSignatureNumerator and timeSignatureDenominator must be provided together",
            )
        }
        request.timeSignatureNumerator?.let {
            requireInRange(it, 1, MAX_TIME_SIGNATURE_NUMERATOR, "timeSignatureNumerator")
        }
        request.timeSignatureDenominator?.let {
            if (it !in TIME_SIGNATURE_DENOMINATORS) {
                throw InvalidParamsException(
                    "timeSignatureDenominator must be one of ${TIME_SIGNATURE_DENOMINATORS.joinToString()}",
                )
            }
        }
        request.preRoll?.let {
            if (it !in PRE_ROLL_VALUES) {
                throw InvalidParamsException("preRoll must be one of ${PRE_ROLL_VALUES.joinToString()}")
            }
        }
        request.defaultLaunchQuantization?.let {
            if (it !in LAUNCH_QUANTIZATION_VALUES) {
                throw InvalidParamsException(
                    "defaultLaunchQuantization must be one of ${LAUNCH_QUANTIZATION_VALUES.joinToString()}",
                )
            }
        }
        request.clipLauncherPostRecordingAction?.let {
            if (it !in CLIP_LAUNCHER_POST_RECORDING_ACTIONS) {
                throw InvalidParamsException(
                    "clipLauncherPostRecordingAction must be one of " +
                        CLIP_LAUNCHER_POST_RECORDING_ACTIONS.joinToString(),
                )
            }
        }
        val changes = transportSettingsChanges(request)
        if (changes.size() == 0) throw InvalidParamsException("At least one transport field must be provided")
        transportCommands.setSettings(request)
        return actionResult("transport_set").apply {
            add("modifiedFields", gson.toJsonTree(changes.keySet().toList()))
            add("changes", changes)
        }
    }

    private fun transportSettingsChanges(request: TransportSettingsRequest) = JsonObject().apply {
        request.arrangerOverdubEnabled?.let { addProperty("arrangerOverdubEnabled", it) }
        request.launcherOverdubEnabled?.let { addProperty("launcherOverdubEnabled", it) }
        request.loopEnabled?.let { addProperty("loopEnabled", it) }
        request.loopStartBeats?.let { addProperty("loopStartBeats", it) }
        request.loopDurationBeats?.let { addProperty("loopDurationBeats", it) }
        request.punchInEnabled?.let { addProperty("punchInEnabled", it) }
        request.punchOutEnabled?.let { addProperty("punchOutEnabled", it) }
        request.punchInPositionBeats?.let { addProperty("punchInPositionBeats", it) }
        request.punchOutPositionBeats?.let { addProperty("punchOutPositionBeats", it) }
        request.metronomeEnabled?.let { addProperty("metronomeEnabled", it) }
        request.metronomeTicksEnabled?.let { addProperty("metronomeTicksEnabled", it) }
        request.metronomeVolumeNormalized?.let { addProperty("metronomeVolumeNormalized", it) }
        request.preRoll?.let { addProperty("preRoll", it) }
        request.timeSignatureNumerator?.let { addProperty("timeSignatureNumerator", it) }
        request.timeSignatureDenominator?.let { addProperty("timeSignatureDenominator", it) }
        request.fillModeActive?.let { addProperty("fillModeActive", it) }
        request.defaultLaunchQuantization?.let { addProperty("defaultLaunchQuantization", it) }
        request.metronomeAudibleDuringPreRoll?.let { addProperty("metronomeAudibleDuringPreRoll", it) }
        request.playStartPositionBeats?.let { addProperty("playStartPositionBeats", it) }
        request.crossfadeNormalized?.let { addProperty("crossfadeNormalized", it) }
        request.clipLauncherPostRecordingAction?.let {
            addProperty("clipLauncherPostRecordingAction", it)
        }
        request.clipLauncherPostRecordingTimeOffsetBeats?.let {
            addProperty("clipLauncherPostRecordingTimeOffsetBeats", it)
        }
    }

    private fun prepareLauncherClip(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val sceneIndex = params.requiredInteger("sceneIndex")
        val createIfMissing = params.optionalBoolean("createIfMissing", false)
        val clipLengthBeats = params.optionalInteger("clipLengthBeats", DEFAULT_CLIP_LENGTH_BEATS)
        val expectedChannelId = params.optionalNonBlankString("expectedChannelId")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        requireInRange(clipLengthBeats, 1, MAX_CLIP_LENGTH_BEATS, "clipLengthBeats")

        val snapshot = projectSnapshot()
        if (!snapshot.ready) throw InvalidStateException("Project track inventory is not ready yet")
        val track = snapshot.tracks.firstOrNull { it.index == trackIndex }
            ?: throw InvalidStateException("Track $trackIndex is not available in the observed track window")
        if (expectedChannelId != null) requireTrackIdentity(track, trackIndex, expectedChannelId)
        if (!track.canHoldNoteData) {
            throw InvalidStateException("Track $trackIndex (${track.name}) cannot hold note data")
        }
        val hasContent = track.launcherPatterns.any { it.sceneIndex == sceneIndex }
        if (!hasContent && !createIfMissing) {
            throw InvalidStateException("Launcher slot $trackIndex:$sceneIndex is empty; set createIfMissing=true")
        }

        projectCommands.prepareLauncherClip(
            LauncherClipTargetRequest(trackIndex, sceneIndex, createIfMissing, clipLengthBeats, expectedChannelId),
        )
        return actionResult("launcher_prepare_clip").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("sceneIndex", sceneIndex)
            addProperty("created", !hasContent && createIfMissing)
            addProperty("selectionPending", true)
        }
    }

    private fun setTrackMixer(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        val expectedChannelId = params.optionalNonBlankString("expectedChannelId")
        val volumeNormalized = params.optionalFiniteNumber("volumeNormalized")
        val panNormalized = params.optionalFiniteNumber("panNormalized")
        val muted = params.optionalBoolean("muted")
        val soloed = params.optionalBoolean("soloed")
        val activated = params.optionalBoolean("activated")
        val armed = params.optionalBoolean("armed")
        if (volumeNormalized != null && volumeNormalized !in 0.0..1.0) {
            throw InvalidParamsException("volumeNormalized must be between 0.0 and 1.0")
        }
        if (panNormalized != null && panNormalized !in 0.0..1.0) {
            throw InvalidParamsException("panNormalized must be between 0.0 and 1.0")
        }

        val modifiedFields = buildList {
            if (volumeNormalized != null) add("volumeNormalized")
            if (panNormalized != null) add("panNormalized")
            if (muted != null) add("muted")
            if (soloed != null) add("soloed")
            if (activated != null) add("activated")
            if (armed != null) add("armed")
        }
        if (modifiedFields.isEmpty()) {
            throw InvalidParamsException("At least one mixer field must be provided")
        }

        val snapshot = projectSnapshot()
        if (!snapshot.ready) throw InvalidStateException("Project track inventory is not ready yet")
        val track = snapshot.tracks.firstOrNull { it.observedBankIndex == trackIndex }
            ?: throw InvalidStateException("Track $trackIndex is not available in the observed track window")
        if (track.channelId.isBlank()) {
            throw InvalidStateException("Track $trackIndex channel identity is not ready yet")
        }
        if (expectedChannelId != null && expectedChannelId != track.channelId) {
            throw InvalidStateException(
                "Track $trackIndex channelId mismatch: expected $expectedChannelId but found ${track.channelId}",
            )
        }

        val request = TrackMixerUpdateRequest(
            trackIndex = trackIndex,
            expectedChannelId = expectedChannelId,
            volumeNormalized = volumeNormalized,
            panNormalized = panNormalized,
            muted = muted,
            soloed = soloed,
            activated = activated,
            armed = armed,
        )
        val acceptedChannelId = try {
            projectCommands.setTrackMixer(request)
        } catch (error: IllegalStateException) {
            throw InvalidStateException(error.message ?: "Track mixer target is no longer available")
        }
        if (acceptedChannelId.isBlank()) {
            throw InvalidStateException("Track $trackIndex channel identity is not ready yet")
        }

        return actionResult("track_set_mixer").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", acceptedChannelId)
            add("modifiedFields", gson.toJsonTree(modifiedFields))
            add("changes", JsonObject().apply {
                volumeNormalized?.let { addProperty("volumeNormalized", it) }
                panNormalized?.let { addProperty("panNormalized", it) }
                muted?.let { addProperty("muted", it) }
                soloed?.let { addProperty("soloed", it) }
                activated?.let { addProperty("activated", it) }
                armed?.let { addProperty("armed", it) }
            })
        }
    }

    private fun auditionTrackNotes(params: JsonObject): JsonObject {
        val unexpectedParameters = params.keySet() - TRACK_AUDITION_FIELDS
        if (unexpectedParameters.isNotEmpty()) {
            throw InvalidParamsException(
                "track_audition_notes contains unsupported fields: " +
                    unexpectedParameters.sorted().joinToString(", "),
            )
        }
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        requireMaxLength(expectedChannelId, MAX_DEVICE_ID_LENGTH, "expectedChannelId")
        val durationMilliseconds = params.optionalInteger("durationMilliseconds")
        durationMilliseconds?.let {
            requireInRange(
                it,
                MIN_TRACK_AUDITION_DURATION_MS,
                MAX_TRACK_AUDITION_DURATION_MS,
                "durationMilliseconds",
            )
        }
        val noteObjects = params.requiredObjectArray("notes", 1, MAX_TRACK_AUDITION_NOTES)
        val notes = noteObjects.mapIndexed { index, note ->
            val unexpected = note.keySet() - TRACK_AUDITION_NOTE_FIELDS
            if (unexpected.isNotEmpty()) {
                throw InvalidParamsException(
                    "notes[$index] contains unsupported fields: ${unexpected.sorted().joinToString(", ")}",
                )
            }
            val pitch = note.requiredInteger("pitch")
            val velocity = note.requiredInteger("velocity")
            requireInRange(pitch, 0, MIDI_NOTE_COUNT - 1, "notes[$index].pitch")
            requireInRange(velocity, 1, 127, "notes[$index].velocity")
            TrackAuditionNote(pitch, velocity)
        }
        val duplicatePitches = notes.groupingBy { it.pitch }.eachCount().filterValues { it > 1 }.keys
        if (duplicatePitches.isNotEmpty()) {
            throw InvalidParamsException(
                "notes must use unique pitches; duplicates: ${duplicatePitches.sorted().joinToString(", ")}",
            )
        }
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        if (!track.canHoldNoteData) {
            throw InvalidStateException("Track $trackIndex cannot receive note data")
        }
        val accepted = runProjectValue {
            projectCommands.auditionTrackNotes(
                TrackNotesAuditionRequest(trackIndex, expectedChannelId, notes, durationMilliseconds),
            )
        }
        return actionResult("track_audition_notes").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", accepted.acceptedChannelId)
            addProperty("trackName", track.name)
            addProperty("noteCount", notes.size)
            add("notes", gson.toJsonTree(notes))
            addProperty("mode", accepted.mode)
            addProperty("usesBitwigDefaultNoteDuration", accepted.mode == "bitwig_default_duration")
            if (durationMilliseconds != null) {
                addProperty("durationMilliseconds", durationMilliseconds)
                addProperty("sessionId", accepted.sessionId)
                addProperty("sessionStatus", accepted.sessionStatus)
                addProperty("automaticRelease", true)
                addProperty("releaseVelocity", TRACK_NOTE_AUDITION_RELEASE_VELOCITY)
            }
            addProperty("projectContentModified", false)
            addProperty("playingNotesRefreshPending", true)
        }
    }

    private fun stopTrackNoteAudition(params: JsonObject): JsonObject {
        val unexpectedParameters = params.keySet() - TRACK_AUDITION_STOP_FIELDS
        if (unexpectedParameters.isNotEmpty()) {
            throw InvalidParamsException(
                "track_stop_note_audition contains unsupported fields: " +
                    unexpectedParameters.sorted().joinToString(", "),
            )
        }
        val sessionId = params.requiredNonBlankString("sessionId")
        requireMaxLength(sessionId, MAX_DEVICE_ID_LENGTH, "sessionId")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        requireMaxLength(expectedChannelId, MAX_DEVICE_ID_LENGTH, "expectedChannelId")
        val expectedStatus = params.requiredString("expectedStatus")
        if (expectedStatus !in TRACK_NOTE_AUDITION_STOPPABLE_STATUSES) {
            throw InvalidParamsException(
                "expectedStatus must be one of ${TRACK_NOTE_AUDITION_STOPPABLE_STATUSES.joinToString(", ")}",
            )
        }
        val session = readyProjectSnapshot().trackNoteAuditionSession
        if (session.sessionId != sessionId) {
            throw InvalidStateException(
                "Track note audition session mismatch: expected $sessionId but found ${session.sessionId}",
            )
        }
        if (session.channelId != expectedChannelId) {
            throw InvalidStateException(
                "Track note audition channelId mismatch: expected $expectedChannelId but found ${session.channelId}",
            )
        }
        if (session.status != expectedStatus) {
            throw InvalidStateException(
                "Track note audition status mismatch: expected $expectedStatus but found ${session.status}",
            )
        }
        val accepted = runProjectValue {
            projectCommands.stopTrackNotesAudition(
                TrackNotesAuditionStopRequest(sessionId, expectedChannelId, expectedStatus),
            )
        }
        return actionResult("track_stop_note_audition").apply {
            addProperty("sessionId", accepted.sessionId)
            addProperty("channelId", accepted.acceptedChannelId)
            addProperty("previousStatus", accepted.previousStatus)
            addProperty("status", accepted.status)
            addProperty("projectContentModified", false)
            addProperty("releaseVelocity", TRACK_NOTE_AUDITION_RELEASE_VELOCITY)
        }
    }

    private fun setTrackColor(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val (red, green, blue) = requiredRgbColor(params)
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val channelId = runProjectValue {
            projectCommands.setTrackColor(
                TrackColorUpdateRequest(trackIndex, expectedChannelId, red, green, blue),
            )
        }
        return colorActionResult("track_set_color", channelId, red, green, blue).apply {
            addProperty("trackIndex", trackIndex)
        }
    }

    private fun setTrackGroupExpanded(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expanded = params.requiredBoolean("expanded")
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        if (!track.isGroup) {
            throw InvalidStateException("Track $trackIndex is not a Group track")
        }
        val channelId = runProjectValue {
            projectCommands.setTrackGroupExpanded(
                TrackGroupExpandedUpdateRequest(trackIndex, expectedChannelId, expanded),
            )
        }
        if (channelId.isBlank()) {
            throw InvalidStateException("Track $trackIndex channel identity is not ready yet")
        }
        return actionResult("track_set_group_expanded").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", channelId)
            addProperty("expanded", expanded)
            addProperty("projectContentModified", false)
        }
    }

    private fun navigateTrackUi(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val operationName = params.requiredNonBlankString("operation").uppercase()
        val operation = try {
            TrackUiNavigationOperation.valueOf(operationName)
        } catch (_: IllegalArgumentException) {
            throw InvalidParamsException(
                "operation must be one of ${TrackUiNavigationOperation.entries.joinToString { it.name.lowercase() }}",
            )
        }
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val selectionObservable = operation == TrackUiNavigationOperation.SELECT_EDITOR ||
            operation == TrackUiNavigationOperation.SELECT_MIXER
        val selectedBefore = when (operation) {
            TrackUiNavigationOperation.SELECT_EDITOR -> track.selectedInEditor
            TrackUiNavigationOperation.SELECT_MIXER -> track.selectedInMixer
            else -> null
        }
        val channelId = runProjectValue {
            projectCommands.navigateTrackUi(TrackUiNavigationRequest(trackIndex, expectedChannelId, operation))
        }
        if (channelId.isBlank()) {
            throw InvalidStateException("Track $trackIndex channel identity is not ready yet")
        }
        return actionResult("track_navigate_ui").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", channelId)
            addProperty("operation", operation.name.lowercase())
            addProperty("selectionObservable", selectionObservable)
            selectedBefore?.let { addProperty("selectedBefore", it) }
            addProperty("visibilityObservable", false)
            addProperty("refreshRequired", true)
            addProperty("projectContentModified", false)
        }
    }

    private fun enterTrackGroup(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        if (!track.isGroup) throw InvalidStateException("Track $trackIndex is not a Group track")
        val result = runProjectValue {
            projectCommands.enterTrackGroup(TrackGroupEnterRequest(trackIndex, expectedChannelId))
        }
        if (result.acceptedChannelId.isBlank()) {
            throw InvalidStateException("Track $trackIndex channel identity is not ready yet")
        }
        return actionResult("track_group_enter").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", result.acceptedChannelId)
            addProperty("navigationRequested", result.navigationRequested)
            addProperty("alreadyShown", !result.navigationRequested)
            addProperty("shownTopLevelTrackGroupObservable", true)
            addProperty("refreshRequired", result.navigationRequested)
            addProperty("projectContentModified", false)
        }
    }

    private fun navigateToParentTrackGroup(params: JsonObject): JsonObject {
        val expectedChannelId = params.requiredNonBlankString("expectedShownTopLevelChannelId")
        val project = readyProjectSnapshot()
        val shown = project.shownTopLevelTrackGroup
        if (!shown.ready || !shown.exists || shown.channelId.isBlank()) {
            throw InvalidStateException("Shown top-level track Group identity is not ready")
        }
        if (!shown.isGroup) throw InvalidStateException("Shown top-level track is not a Group track")
        if (shown.channelId != expectedChannelId) {
            throw InvalidStateException(
                "Shown top-level Group channelId mismatch: expected $expectedChannelId but found ${shown.channelId}",
            )
        }
        val root = project.rootTrackGroup
        if (root.ready && root.exists && root.channelId == shown.channelId) {
            throw InvalidStateException("Bitwig is already showing the root track Group")
        }
        val result = runProjectValue {
            projectCommands.navigateToParentTrackGroup(TrackGroupParentNavigationRequest(expectedChannelId))
        }
        if (result.acceptedChannelId.isBlank()) {
            throw InvalidStateException("Shown top-level track Group identity is not ready")
        }
        return actionResult("track_group_navigate_parent").apply {
            addProperty("fromChannelId", result.acceptedChannelId)
            addProperty("navigationRequested", result.navigationRequested)
            addProperty("shownTopLevelTrackGroupObservable", true)
            addProperty("refreshRequired", true)
            addProperty("projectContentModified", false)
        }
    }

    private fun setTracksMixer(params: JsonObject): JsonObject {
        val updatesElement = params.get("updates")
            ?: throw InvalidParamsException("updates must be an array")
        if (!updatesElement.isJsonArray) throw InvalidParamsException("updates must be an array")
        val updatesArray = updatesElement.asJsonArray
        if (updatesArray.size() !in 1..MAX_TRACK_MIXER_BATCH_SIZE) {
            throw InvalidParamsException("updates must contain between 1 and $MAX_TRACK_MIXER_BATCH_SIZE items")
        }
        val requests = updatesArray.mapIndexed { index, element ->
            if (!element.isJsonObject) throw InvalidParamsException("updates[$index] must be an object")
            trackMixerUpdateRequest(element.asJsonObject, "updates[$index]")
        }
        val duplicateIndex = requests.groupingBy { it.trackIndex }.eachCount().entries
            .firstOrNull { it.value > 1 }?.key
        if (duplicateIndex != null) {
            throw InvalidParamsException("updates must not contain duplicate trackIndex $duplicateIndex")
        }

        val snapshot = readyProjectSnapshot()
        requests.forEach { request ->
            val track = observedTrack(snapshot, request.trackIndex)
            requireTrackIdentity(track, request.trackIndex, checkNotNull(request.expectedChannelId))
        }
        val acceptedChannelIds = runProjectValue { projectCommands.setTracksMixer(requests) }
        if (acceptedChannelIds.size != requests.size || acceptedChannelIds.any { it.isBlank() }) {
            throw InvalidStateException("Batch mixer result did not contain one channelId per update")
        }
        val results = JsonArray()
        requests.forEachIndexed { index, request ->
            val changes = trackMixerChanges(request)
            results.add(JsonObject().apply {
                addProperty("trackIndex", request.trackIndex)
                addProperty("channelId", acceptedChannelIds[index])
                add("modifiedFields", gson.toJsonTree(changes.keySet().toList()))
                add("changes", changes)
            })
        }
        return actionResult("tracks_set_mixer").apply {
            addProperty("updateCount", requests.size)
            addProperty("batchPreflighted", true)
            addProperty("atomic", false)
            add("updates", results)
        }
    }

    private fun setTrackPerformanceRouting(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val crossFadeMode = params.optionalString("crossFadeMode")?.uppercase()
        val effectTrackPreFader = params.optionalBoolean("effectTrackPreFader")
        crossFadeMode?.let {
            if (it !in TRACK_CROSSFADE_MODES) {
                throw InvalidParamsException("crossFadeMode must be one of ${TRACK_CROSSFADE_MODES.joinToString()}")
            }
        }
        val changes = JsonObject().apply {
            crossFadeMode?.let { addProperty("crossFadeMode", it) }
            effectTrackPreFader?.let { addProperty("effectTrackPreFader", it) }
        }
        if (changes.size() == 0) {
            throw InvalidParamsException("At least one track performance routing field must be provided")
        }
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        if (effectTrackPreFader != null && track.trackType != "Effect") {
            throw InvalidStateException(
                "effectTrackPreFader is available only for Effect tracks; track $trackIndex is ${track.trackType}",
            )
        }
        val acceptedChannelId = runProjectValue {
            projectCommands.setTrackPerformanceRouting(
                TrackPerformanceRoutingUpdateRequest(
                    trackIndex,
                    expectedChannelId,
                    crossFadeMode,
                    effectTrackPreFader,
                ),
            )
        }
        if (acceptedChannelId.isBlank()) {
            throw InvalidStateException("Track $trackIndex channel identity is not ready yet")
        }
        return actionResult("track_set_performance_routing").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", acceptedChannelId)
            add("modifiedFields", gson.toJsonTree(changes.keySet().toList()))
            add("changes", changes)
        }
    }

    private fun trackMixerUpdateRequest(params: JsonObject, label: String): TrackMixerUpdateRequest {
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "$label.trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val request = TrackMixerUpdateRequest(
            trackIndex,
            expectedChannelId,
            params.optionalFiniteNumber("volumeNormalized"),
            params.optionalFiniteNumber("panNormalized"),
            params.optionalBoolean("muted"),
            params.optionalBoolean("soloed"),
            params.optionalBoolean("activated"),
            params.optionalBoolean("armed"),
        )
        request.volumeNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "$label.volumeNormalized") }
        request.panNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "$label.panNormalized") }
        if (trackMixerChanges(request).size() == 0) {
            throw InvalidParamsException("$label must provide at least one mixer field")
        }
        return request
    }

    private fun trackMixerChanges(request: TrackMixerUpdateRequest) = JsonObject().apply {
        request.volumeNormalized?.let { addProperty("volumeNormalized", it) }
        request.panNormalized?.let { addProperty("panNormalized", it) }
        request.muted?.let { addProperty("muted", it) }
        request.soloed?.let { addProperty("soloed", it) }
        request.activated?.let { addProperty("activated", it) }
        request.armed?.let { addProperty("armed", it) }
    }

    private fun setTrackSend(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val sendIndex = params.requiredInteger("sendIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sendIndex, 0, PROJECT_SEND_CAPACITY - 1, "sendIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedSendName = params.requiredNonBlankString("expectedSendName")
        val volumeNormalized = params.optionalFiniteNumber("volumeNormalized")
        val enabled = params.optionalBoolean("enabled")
        val mode = params.optionalString("mode")?.uppercase()
        if (volumeNormalized != null && volumeNormalized !in 0.0..1.0) {
            throw InvalidParamsException("volumeNormalized must be between 0.0 and 1.0")
        }
        if (mode != null && mode !in SEND_MODES) {
            throw InvalidParamsException("mode must be auto, pre, or post")
        }
        val modifiedFields = buildList {
            if (volumeNormalized != null) add("volumeNormalized")
            if (enabled != null) add("enabled")
            if (mode != null) add("mode")
        }
        if (modifiedFields.isEmpty()) {
            throw InvalidParamsException("At least one send field must be provided")
        }
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val send = track.sends.firstOrNull { it.index == sendIndex }
            ?: throw InvalidStateException("Send $trackIndex:$sendIndex is not available in the observed send window")
        if (send.name != expectedSendName) {
            throw InvalidStateException(
                "Send $trackIndex:$sendIndex name mismatch: expected '$expectedSendName' but found '${send.name}'",
            )
        }
        val result = runProjectValue {
            projectCommands.setTrackSend(
                TrackSendUpdateRequest(
                    trackIndex = trackIndex,
                    expectedChannelId = expectedChannelId,
                    sendIndex = sendIndex,
                    expectedSendName = expectedSendName,
                    volumeNormalized = volumeNormalized,
                    enabled = enabled,
                    mode = mode,
                ),
            )
        }
        return actionResult("track_set_send").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", result.channelId)
            addProperty("sendIndex", sendIndex)
            addProperty("sendName", result.sendName)
            add("modifiedFields", gson.toJsonTree(modifiedFields))
            add("changes", JsonObject().apply {
                volumeNormalized?.let { addProperty("volumeNormalized", it) }
                enabled?.let { addProperty("enabled", it) }
                mode?.let { addProperty("mode", it) }
            })
        }
    }

    private fun insertDevice(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val provider = when (params.requiredString("provider").lowercase()) {
            "bitwig" -> DeviceProvider.BITWIG
            "vst2" -> DeviceProvider.VST2
            "vst3" -> DeviceProvider.VST3
            "clap" -> DeviceProvider.CLAP
            else -> throw InvalidParamsException("provider must be bitwig, vst2, vst3, or clap")
        }
        val location = when (params.requiredString("location").lowercase()) {
            "start" -> DeviceInsertionLocation.START
            "end" -> DeviceInsertionLocation.END
            else -> throw InvalidParamsException("location must be start or end")
        }
        val suppliedId = params.requiredNonBlankString("deviceId")
        requireMaxLength(suppliedId, MAX_DEVICE_ID_LENGTH, "deviceId")
        val deviceId = normalizeDeviceId(provider, suppliedId)
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val acceptedChannelId = runProjectValue {
            projectCommands.insertDevice(
                DeviceInsertRequest(trackIndex, expectedChannelId, provider, deviceId, location),
            )
        }
        return actionResult("device_insert").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", acceptedChannelId)
            addProperty("provider", provider.name.lowercase())
            addProperty("deviceId", deviceId)
            addProperty("location", location.name.lowercase())
            addProperty("observedDeviceCountBefore", track.deviceCount)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
            addProperty("unknownOrIncompatibleDeviceMayBeIgnored", true)
        }
    }

    private fun replaceDevice(params: JsonObject): JsonObject {
        val request = deviceAddressRequest(params)
        if (!params.requiredBoolean("confirmReplace")) {
            throw InvalidParamsException("confirmReplace must be true")
        }
        val provider = when (params.requiredString("provider").lowercase()) {
            "bitwig" -> DeviceProvider.BITWIG
            "vst2" -> DeviceProvider.VST2
            "vst3" -> DeviceProvider.VST3
            "clap" -> DeviceProvider.CLAP
            else -> throw InvalidParamsException("provider must be bitwig, vst2, vst3, or clap")
        }
        val suppliedId = params.requiredNonBlankString("deviceId")
        requireMaxLength(suppliedId, MAX_DEVICE_ID_LENGTH, "deviceId")
        val deviceId = normalizeDeviceId(provider, suppliedId)
        validateDeviceAddress(readyProjectSnapshot(), request)
        val acceptedChannelId = runProjectValue {
            projectCommands.replaceDevice(DeviceReplaceRequest(request, provider, deviceId))
        }
        return actionResult("device_replace").apply {
            addProperty("trackIndex", request.trackIndex)
            addProperty("channelId", acceptedChannelId)
            addProperty("replacedDeviceIndex", request.deviceIndex)
            addProperty("replacedDeviceName", request.expectedDeviceName)
            addProperty("provider", provider.name.lowercase())
            addProperty("deviceId", deviceId)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
            addProperty("unknownOrIncompatibleDeviceMayBeIgnored", true)
        }
    }

    private fun focusDeviceParameters(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val deviceIndex = params.requiredInteger("deviceIndex")
        val pageIndex = params.optionalInteger("pageIndex", 0)
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "deviceIndex")
        requireInRange(pageIndex, 0, MAX_DEVICE_REMOTE_CONTROL_PAGE_INDEX, "pageIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedDeviceName = params.requiredNonBlankString("expectedDeviceName")
        val expectedPresetName = params.requiredString("expectedPresetName")
        requireMaxLength(expectedPresetName, MAX_OBJECT_NAME_LENGTH, "expectedPresetName")
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        requireDeviceIdentity(track, deviceIndex, expectedDeviceName, expectedPresetName)
        val acceptedChannelId = runProjectValue {
            projectCommands.focusDeviceParameters(
                DeviceParameterFocusRequest(
                    trackIndex = trackIndex,
                    expectedChannelId = expectedChannelId,
                    deviceIndex = deviceIndex,
                    expectedDeviceName = expectedDeviceName,
                    expectedPresetName = expectedPresetName,
                    pageIndex = pageIndex,
                ),
            )
        }
        return actionResult("device_focus_parameters").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", acceptedChannelId)
            addProperty("deviceIndex", deviceIndex)
            addProperty("deviceName", expectedDeviceName)
            addProperty("requestedPageIndex", pageIndex)
            addProperty("parameterRefreshPending", true)
            addProperty("uiSelectionIndependent", true)
        }
    }

    private fun setDeviceRemoteControl(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val deviceIndex = params.requiredInteger("deviceIndex")
        val pageIndex = params.requiredInteger("pageIndex")
        val parameterIndex = params.requiredInteger("parameterIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "deviceIndex")
        requireInRange(pageIndex, 0, MAX_DEVICE_REMOTE_CONTROL_PAGE_INDEX, "pageIndex")
        requireInRange(
            parameterIndex,
            0,
            DEVICE_REMOTE_CONTROL_CAPACITY - 1,
            "parameterIndex",
        )
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedDeviceName = params.requiredNonBlankString("expectedDeviceName")
        val expectedPresetName = params.requiredString("expectedPresetName")
        val expectedPageName = params.requiredNonBlankString("expectedPageName")
        val expectedParameterName = params.requiredNonBlankString("expectedParameterName")
        val valueNormalized = params.requiredFiniteNumber("valueNormalized")
        requireDoubleRange(valueNormalized, 0.0, 1.0, "valueNormalized")

        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        requireMaxLength(expectedPresetName, MAX_OBJECT_NAME_LENGTH, "expectedPresetName")
        requireDeviceIdentity(track, deviceIndex, expectedDeviceName, expectedPresetName)
        val focus = track.deviceParameterFocus
        if (!focus.ready) {
            throw InvalidStateException(
                "Device parameters are not ready; call device_focus_parameters and refresh get_project",
            )
        }
        if (focus.requestedDeviceIndex != deviceIndex || focus.selectedPageIndex != pageIndex) {
            throw InvalidStateException("Device parameter focus no longer matches the requested device and page")
        }
        if (focus.cursorDevicePresetName != expectedPresetName) {
            throw InvalidStateException(
                "Device parameter cursor preset mismatch: expected '$expectedPresetName' but found " +
                    "'${focus.cursorDevicePresetName}'",
            )
        }
        if (focus.selectedPageName != expectedPageName) {
            throw InvalidStateException(
                "Remote Controls page name mismatch: expected '$expectedPageName' but found " +
                    "'${focus.selectedPageName}'",
            )
        }
        val parameter = focus.parameters.firstOrNull { it.index == parameterIndex }
            ?: throw InvalidStateException("Remote control $parameterIndex is not available")
        if (parameter.name != expectedParameterName) {
            throw InvalidStateException(
                "Remote control $parameterIndex name mismatch: expected '$expectedParameterName' but found " +
                    "'${parameter.name}'",
            )
        }
        val result = runProjectValue {
            projectCommands.setDeviceRemoteControl(
                DeviceRemoteControlUpdateRequest(
                    trackIndex = trackIndex,
                    expectedChannelId = expectedChannelId,
                    deviceIndex = deviceIndex,
                    expectedDeviceName = expectedDeviceName,
                    expectedPresetName = expectedPresetName,
                    pageIndex = pageIndex,
                    expectedPageName = expectedPageName,
                    parameterIndex = parameterIndex,
                    expectedParameterName = expectedParameterName,
                    valueNormalized = valueNormalized,
                ),
            )
        }
        return actionResult("device_set_remote_control").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", result.channelId)
            addProperty("deviceIndex", deviceIndex)
            addProperty("deviceName", result.deviceName)
            addProperty("pageIndex", pageIndex)
            addProperty("pageName", result.pageName)
            addProperty("parameterIndex", parameterIndex)
            addProperty("parameterName", result.parameterName)
            addProperty("valueNormalized", valueNormalized)
        }
    }

    private fun manageDeviceRemoteControlAutomation(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val deviceIndex = params.requiredInteger("deviceIndex")
        val pageIndex = params.requiredInteger("pageIndex")
        val parameterIndex = params.requiredInteger("parameterIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "deviceIndex")
        requireInRange(pageIndex, 0, MAX_DEVICE_REMOTE_CONTROL_PAGE_INDEX, "pageIndex")
        requireInRange(parameterIndex, 0, DEVICE_REMOTE_CONTROL_CAPACITY - 1, "parameterIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedDeviceName = params.requiredNonBlankString("expectedDeviceName")
        val expectedPresetName = params.requiredString("expectedPresetName")
        val expectedPageName = params.requiredNonBlankString("expectedPageName")
        val expectedParameterName = params.requiredNonBlankString("expectedParameterName")
        requireMaxLength(expectedPresetName, MAX_OBJECT_NAME_LENGTH, "expectedPresetName")
        val options = parseRemoteControlAutomationOptions(params)
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        requireDeviceIdentity(track, deviceIndex, expectedDeviceName, expectedPresetName)
        val focus = track.deviceParameterFocus
        if (!focus.ready) {
            throw InvalidStateException(
                "Device parameters are not ready; call device_focus_parameters and refresh get_project",
            )
        }
        if (
            focus.requestedDeviceIndex != deviceIndex ||
            focus.requestedPageIndex != pageIndex ||
            focus.selectedPageIndex != pageIndex ||
            focus.cursorDevicePresetName != expectedPresetName
        ) {
            throw InvalidStateException("Device parameter focus no longer matches the requested device and page")
        }
        if (focus.selectedPageName != expectedPageName) {
            throw InvalidStateException(
                "Remote Controls page name mismatch: expected '$expectedPageName' but found " +
                    "'${focus.selectedPageName}'",
            )
        }
        val parameter = focus.parameters.firstOrNull { it.index == parameterIndex }
            ?: throw InvalidStateException("Remote control $parameterIndex is not available")
        validateRemoteControlAutomationIdentity(parameter, expectedParameterName, options.expectedHasAutomation)
        val result = runProjectValue {
            projectCommands.manageDeviceRemoteControlAutomation(
                DeviceRemoteControlAutomationRequest(
                    trackIndex,
                    expectedChannelId,
                    deviceIndex,
                    expectedDeviceName,
                    expectedPresetName,
                    pageIndex,
                    expectedPageName,
                    parameterIndex,
                    expectedParameterName,
                    options.expectedHasAutomation,
                    options.operation,
                    options.valueNormalized,
                    options.confirmAutomationWrite,
                    options.confirmDeleteAutomation,
                ),
            )
        }
        return remoteControlAutomationResult(
            action = "device_manage_remote_control_automation",
            result = result,
            pageIndex = pageIndex,
            parameterIndex = parameterIndex,
            options = options,
        ).apply {
            addProperty("trackIndex", trackIndex)
            addProperty("deviceIndex", deviceIndex)
        }
    }

    private fun setDeviceDirectParameter(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val deviceIndex = params.requiredInteger("deviceIndex")
        val parameterIndex = params.requiredInteger("parameterIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "deviceIndex")
        requireInRange(parameterIndex, 0, MAX_DIRECT_PARAMETER_INDEX, "parameterIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedDeviceName = params.requiredNonBlankString("expectedDeviceName")
        val expectedPresetName = params.requiredString("expectedPresetName")
        val expectedParameterId = params.requiredNonBlankString("expectedParameterId")
        val expectedParameterName = params.requiredString("expectedParameterName")
        val valueNormalized = params.requiredFiniteNumber("valueNormalized")
        requireMaxLength(expectedPresetName, MAX_OBJECT_NAME_LENGTH, "expectedPresetName")
        requireMaxLength(expectedParameterId, MAX_DIRECT_PARAMETER_ID_LENGTH, "expectedParameterId")
        requireMaxLength(expectedParameterName, MAX_OBJECT_NAME_LENGTH, "expectedParameterName")
        requireDoubleRange(valueNormalized, 0.0, 1.0, "valueNormalized")

        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        requireDeviceIdentity(track, deviceIndex, expectedDeviceName, expectedPresetName)
        val focus = readyDirectParameterFocus(track, deviceIndex, expectedDeviceName, expectedPresetName)
        val parameter = focus.directParameters.firstOrNull { it.index == parameterIndex }
            ?: throw InvalidStateException("Direct parameter $parameterIndex is not available")
        if (parameter.id != expectedParameterId) {
            throw InvalidStateException(
                "Direct parameter $parameterIndex ID mismatch: expected '$expectedParameterId' but found " +
                    "'${parameter.id}'",
            )
        }
        if (parameter.name != expectedParameterName) {
            throw InvalidStateException(
                "Direct parameter $parameterIndex name mismatch: expected '$expectedParameterName' but found " +
                    "'${parameter.name}'",
            )
        }
        val result = runProjectValue {
            projectCommands.setDeviceDirectParameter(
                DeviceDirectParameterUpdateRequest(
                    trackIndex,
                    expectedChannelId,
                    deviceIndex,
                    expectedDeviceName,
                    expectedPresetName,
                    parameterIndex,
                    expectedParameterId,
                    expectedParameterName,
                    valueNormalized,
                ),
            )
        }
        return actionResult("device_set_direct_parameter").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", result.channelId)
            addProperty("deviceIndex", deviceIndex)
            addProperty("deviceName", result.deviceName)
            addProperty("parameterIndex", parameterIndex)
            addProperty("parameterId", result.parameterId)
            addProperty("parameterName", result.parameterName)
            addProperty("valueNormalized", valueNormalized)
            addProperty("writeResolution", DIRECT_PARAMETER_WRITE_RESOLUTION)
        }
    }

    private fun setDeviceDirectParameterPage(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val deviceIndex = params.requiredInteger("deviceIndex")
        val startIndex = params.requiredInteger("startIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "deviceIndex")
        requireInRange(startIndex, 0, MAX_DIRECT_PARAMETER_INDEX, "startIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedDeviceName = params.requiredNonBlankString("expectedDeviceName")
        val expectedPresetName = params.requiredString("expectedPresetName")
        requireMaxLength(expectedPresetName, MAX_OBJECT_NAME_LENGTH, "expectedPresetName")
        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        requireDeviceIdentity(track, deviceIndex, expectedDeviceName, expectedPresetName)
        val focus = readyDirectParameterFocus(track, deviceIndex, expectedDeviceName, expectedPresetName)
        if (!focus.directParametersReady) throw InvalidStateException("Direct parameters are not ready")
        if (startIndex != 0 && startIndex >= focus.directParameterCount) {
            throw InvalidParamsException(
                "startIndex must be 0 for an empty catalog or less than directParameterCount " +
                    focus.directParameterCount,
            )
        }
        val channelId = runProjectValue {
            projectCommands.setDeviceDirectParameterPage(
                DeviceDirectParameterPageRequest(
                    trackIndex,
                    expectedChannelId,
                    deviceIndex,
                    expectedDeviceName,
                    expectedPresetName,
                    startIndex,
                ),
            )
        }
        return actionResult("device_set_direct_parameter_page").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", channelId)
            addProperty("deviceIndex", deviceIndex)
            addProperty("deviceName", expectedDeviceName)
            addProperty("startIndex", startIndex)
            addProperty("pageCapacity", DIRECT_PARAMETER_CAPACITY)
            addProperty("displayCapacity", DIRECT_PARAMETER_DISPLAY_CAPACITY)
            addProperty("parameterRefreshPending", true)
        }
    }

    private fun setDevicePresetFilter(params: JsonObject): JsonObject {
        if (deviceCommandTarget(params) == PopupBrowserTarget.MASTER) {
            return setMasterDevicePresetFilter(params)
        }
        val trackIndex = params.requiredInteger("trackIndex")
        val deviceIndex = params.requiredInteger("deviceIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "deviceIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedDeviceName = params.requiredNonBlankString("expectedDeviceName")
        val expectedPresetName = params.requiredString("expectedPresetName")
        val categoryIndex = params.optionalInteger("categoryIndex")
        val expectedCategoryName = params.optionalString("expectedCategoryName")
        val creatorIndex = params.optionalInteger("creatorIndex")
        val expectedCreatorName = params.optionalString("expectedCreatorName")
        requirePaired(categoryIndex, expectedCategoryName, "categoryIndex", "expectedCategoryName")
        requirePaired(creatorIndex, expectedCreatorName, "creatorIndex", "expectedCreatorName")
        if (categoryIndex == null && creatorIndex == null) {
            throw InvalidParamsException("At least one preset category or creator filter must be provided")
        }
        categoryIndex?.let { requireInRange(it, 0, PRESET_CATALOG_CAPACITY - 1, "categoryIndex") }
        creatorIndex?.let { requireInRange(it, 0, PRESET_CATALOG_CAPACITY - 1, "creatorIndex") }
        requireMaxLength(expectedPresetName, MAX_OBJECT_NAME_LENGTH, "expectedPresetName")
        expectedCategoryName?.let { requireMaxLength(it, MAX_OBJECT_NAME_LENGTH, "expectedCategoryName") }
        expectedCreatorName?.let { requireMaxLength(it, MAX_OBJECT_NAME_LENGTH, "expectedCreatorName") }

        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        requireDeviceIdentity(track, deviceIndex, expectedDeviceName, expectedPresetName)
        val focus = readyDirectParameterFocus(track, deviceIndex, expectedDeviceName, expectedPresetName)
        categoryIndex?.let { index ->
            if (!focus.presetCategoriesReady) throw InvalidStateException("Preset categories are not ready")
            val actual = focus.presetCategories.getOrNull(index)
            if (actual != expectedCategoryName) {
                throw InvalidStateException(
                    "Preset category $index mismatch: expected '$expectedCategoryName' but found '$actual'",
                )
            }
        }
        creatorIndex?.let { index ->
            if (!focus.presetCreatorsReady) throw InvalidStateException("Preset creators are not ready")
            val actual = focus.presetCreators.getOrNull(index)
            if (actual != expectedCreatorName) {
                throw InvalidStateException(
                    "Preset creator $index mismatch: expected '$expectedCreatorName' but found '$actual'",
                )
            }
        }
        val channelId = runProjectValue {
            projectCommands.setDevicePresetFilter(
                DevicePresetFilterRequest(
                    trackIndex,
                    expectedChannelId,
                    deviceIndex,
                    expectedDeviceName,
                    expectedPresetName,
                    categoryIndex,
                    expectedCategoryName,
                    creatorIndex,
                    expectedCreatorName,
                ),
            )
        }
        return actionResult("device_set_preset_filter").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", channelId)
            addProperty("deviceIndex", deviceIndex)
            categoryIndex?.let { addProperty("categoryIndex", it) }
            expectedCategoryName?.let { addProperty("categoryName", it) }
            creatorIndex?.let { addProperty("creatorIndex", it) }
            expectedCreatorName?.let { addProperty("creatorName", it) }
            addProperty("presetCatalogRefreshPending", true)
        }
    }

    private fun loadDevicePreset(params: JsonObject): JsonObject {
        if (deviceCommandTarget(params) == PopupBrowserTarget.MASTER) {
            return loadMasterDevicePreset(params)
        }
        val trackIndex = params.requiredInteger("trackIndex")
        val deviceIndex = params.requiredInteger("deviceIndex")
        val presetIndex = params.requiredInteger("presetIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "deviceIndex")
        requireInRange(presetIndex, 0, PRESET_CATALOG_CAPACITY - 1, "presetIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedDeviceName = params.requiredNonBlankString("expectedDeviceName")
        val expectedCurrentPresetName = params.requiredString("expectedCurrentPresetName")
        val expectedTargetPresetName = params.requiredNonBlankString("expectedTargetPresetName")
        requireMaxLength(expectedCurrentPresetName, MAX_OBJECT_NAME_LENGTH, "expectedCurrentPresetName")
        requireMaxLength(expectedTargetPresetName, MAX_OBJECT_NAME_LENGTH, "expectedTargetPresetName")

        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        requireDeviceIdentity(track, deviceIndex, expectedDeviceName, expectedCurrentPresetName)
        val focus = readyDirectParameterFocus(track, deviceIndex, expectedDeviceName, expectedCurrentPresetName)
        if (!focus.presetNamesReady) throw InvalidStateException("Preset names are not ready")
        val actualPresetName = focus.presetNames.getOrNull(presetIndex)
        if (actualPresetName != expectedTargetPresetName) {
            throw InvalidStateException(
                "Preset $presetIndex mismatch: expected '$expectedTargetPresetName' but found '$actualPresetName'",
            )
        }
        val channelId = runProjectValue {
            projectCommands.loadDevicePreset(
                DevicePresetLoadRequest(
                    trackIndex,
                    expectedChannelId,
                    deviceIndex,
                    expectedDeviceName,
                    expectedCurrentPresetName,
                    presetIndex,
                    expectedTargetPresetName,
                ),
            )
        }
        return actionResult("device_load_preset").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", channelId)
            addProperty("deviceIndex", deviceIndex)
            addProperty("presetIndex", presetIndex)
            addProperty("targetPresetName", expectedTargetPresetName)
            addProperty("parameterRefreshPending", true)
        }
    }

    private fun setMasterDevicePresetFilter(params: JsonObject): JsonObject {
        val target = masterDeviceAddressRequest(params)
        val categoryIndex = params.optionalInteger("categoryIndex")
        val expectedCategoryName = params.optionalString("expectedCategoryName")
        val creatorIndex = params.optionalInteger("creatorIndex")
        val expectedCreatorName = params.optionalString("expectedCreatorName")
        requirePaired(categoryIndex, expectedCategoryName, "categoryIndex", "expectedCategoryName")
        requirePaired(creatorIndex, expectedCreatorName, "creatorIndex", "expectedCreatorName")
        if (categoryIndex == null && creatorIndex == null) {
            throw InvalidParamsException("At least one preset category or creator filter must be provided")
        }
        categoryIndex?.let { requireInRange(it, 0, PRESET_CATALOG_CAPACITY - 1, "categoryIndex") }
        creatorIndex?.let { requireInRange(it, 0, PRESET_CATALOG_CAPACITY - 1, "creatorIndex") }
        expectedCategoryName?.let { requireMaxLength(it, MAX_OBJECT_NAME_LENGTH, "expectedCategoryName") }
        expectedCreatorName?.let { requireMaxLength(it, MAX_OBJECT_NAME_LENGTH, "expectedCreatorName") }

        val master = readyMasterSnapshot(readyProjectSnapshot())
        validateMasterDeviceAddress(master, target)
        val focus = readyMasterDeviceFocus(master, target)
        categoryIndex?.let { index ->
            if (!focus.presetCategoriesReady) throw InvalidStateException("Master preset categories are not ready")
            val actual = focus.presetCategories.getOrNull(index)
            if (actual != expectedCategoryName) {
                throw InvalidStateException(
                    "Master preset category $index mismatch: expected '$expectedCategoryName' but found '$actual'",
                )
            }
        }
        creatorIndex?.let { index ->
            if (!focus.presetCreatorsReady) throw InvalidStateException("Master preset creators are not ready")
            val actual = focus.presetCreators.getOrNull(index)
            if (actual != expectedCreatorName) {
                throw InvalidStateException(
                    "Master preset creator $index mismatch: expected '$expectedCreatorName' but found '$actual'",
                )
            }
        }
        val channelId = runProjectValue {
            masterDeviceCommands.setPresetFilter(
                MasterDevicePresetFilterRequest(
                    target,
                    categoryIndex,
                    expectedCategoryName,
                    creatorIndex,
                    expectedCreatorName,
                ),
            )
        }
        return actionResult("device_set_preset_filter").apply {
            addProperty("target", "master")
            addProperty("channelId", channelId)
            addProperty("deviceIndex", target.deviceIndex)
            categoryIndex?.let { addProperty("categoryIndex", it) }
            expectedCategoryName?.let { addProperty("categoryName", it) }
            creatorIndex?.let { addProperty("creatorIndex", it) }
            expectedCreatorName?.let { addProperty("creatorName", it) }
            addProperty("presetCatalogRefreshPending", true)
        }
    }

    private fun loadMasterDevicePreset(params: JsonObject): JsonObject {
        val deviceIndex = params.requiredInteger("deviceIndex")
        val presetIndex = params.requiredInteger("presetIndex")
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "deviceIndex")
        requireInRange(presetIndex, 0, PRESET_CATALOG_CAPACITY - 1, "presetIndex")
        val expectedMasterChannelId = params.requiredNonBlankString("expectedMasterChannelId")
        val expectedDeviceName = params.requiredNonBlankString("expectedDeviceName")
        val expectedCurrentPresetName = params.requiredString("expectedCurrentPresetName")
        val expectedTargetPresetName = params.requiredNonBlankString("expectedTargetPresetName")
        requireMaxLength(expectedDeviceName, MAX_OBJECT_NAME_LENGTH, "expectedDeviceName")
        requireMaxLength(expectedCurrentPresetName, MAX_OBJECT_NAME_LENGTH, "expectedCurrentPresetName")
        requireMaxLength(expectedTargetPresetName, MAX_OBJECT_NAME_LENGTH, "expectedTargetPresetName")
        val target = MasterDeviceAddressRequest(
            expectedMasterChannelId,
            deviceIndex,
            expectedDeviceName,
            expectedCurrentPresetName,
        )

        val master = readyMasterSnapshot(readyProjectSnapshot())
        validateMasterDeviceAddress(master, target)
        val focus = readyMasterDeviceFocus(master, target)
        if (!focus.presetNamesReady) throw InvalidStateException("Master preset names are not ready")
        val actual = focus.presetNames.getOrNull(presetIndex)
        if (actual != expectedTargetPresetName) {
            throw InvalidStateException(
                "Master preset $presetIndex mismatch: expected '$expectedTargetPresetName' but found '$actual'",
            )
        }
        val channelId = runProjectValue {
            masterDeviceCommands.loadPreset(
                MasterDevicePresetLoadRequest(target, presetIndex, expectedTargetPresetName),
            )
        }
        return actionResult("device_load_preset").apply {
            addProperty("target", "master")
            addProperty("channelId", channelId)
            addProperty("deviceIndex", deviceIndex)
            addProperty("presetIndex", presetIndex)
            addProperty("targetPresetName", expectedTargetPresetName)
            addProperty("parameterRefreshPending", true)
        }
    }

    private fun setDeviceNestedBankPage(params: JsonObject): JsonObject {
        if (deviceCommandTarget(params) == PopupBrowserTarget.MASTER) {
            return setMasterDeviceNestedBankPage(params)
        }
        val trackIndex = params.requiredInteger("trackIndex")
        val deviceIndex = params.requiredInteger("deviceIndex")
        val startIndex = params.requiredInteger("startIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "deviceIndex")
        requireInRange(startIndex, 0, MAX_NESTED_CHANNEL_INDEX, "startIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedDeviceName = params.requiredNonBlankString("expectedDeviceName")
        val expectedPresetName = params.requiredString("expectedPresetName")
        requireMaxLength(expectedPresetName, MAX_OBJECT_NAME_LENGTH, "expectedPresetName")
        val kind = when (params.requiredString("kind").lowercase()) {
            "layers" -> DeviceNestedBankKind.LAYERS
            "drum_pads" -> DeviceNestedBankKind.DRUM_PADS
            else -> throw InvalidParamsException("kind must be layers or drum_pads")
        }

        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val device = requireDeviceIdentity(track, deviceIndex, expectedDeviceName, expectedPresetName)
        readyDirectParameterFocus(track, deviceIndex, expectedDeviceName, expectedPresetName)
        val bank = when (kind) {
            DeviceNestedBankKind.LAYERS -> {
                if (!device.hasLayers) throw InvalidStateException("Device $deviceIndex does not expose layers")
                track.deviceParameterFocus.layers
            }
            DeviceNestedBankKind.DRUM_PADS -> {
                if (!device.hasDrumPads) throw InvalidStateException("Device $deviceIndex does not expose drum pads")
                track.deviceParameterFocus.drumPads
            }
        }
        if (!bank.initialized || !bank.ready) {
            throw InvalidStateException(
                "Nested device bank is not ready; focus the device and refresh get_project first",
            )
        }
        if (startIndex >= bank.channelCount) {
            throw InvalidStateException(
                "Nested bank startIndex $startIndex is outside current channelCount ${bank.channelCount}",
            )
        }
        val channelId = runProjectValue {
            projectCommands.setDeviceNestedBankPage(
                DeviceNestedBankPageRequest(
                    trackIndex,
                    expectedChannelId,
                    deviceIndex,
                    expectedDeviceName,
                    expectedPresetName,
                    kind,
                    startIndex,
                ),
            )
        }
        return actionResult("device_set_nested_bank_page").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", channelId)
            addProperty("deviceIndex", deviceIndex)
            addProperty("kind", kind.name.lowercase())
            addProperty("requestedStartIndex", startIndex)
            addProperty("nestedBankRefreshPending", true)
        }
    }

    private fun setDeviceNestedDevicePage(params: JsonObject): JsonObject {
        if (deviceCommandTarget(params) == PopupBrowserTarget.MASTER) {
            return setMasterDeviceNestedDevicePage(params)
        }
        val trackIndex = params.requiredInteger("trackIndex")
        val deviceIndex = params.requiredInteger("deviceIndex")
        val nestedChannelBankIndex = params.requiredInteger("nestedChannelBankIndex")
        val startIndex = params.requiredInteger("startIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "deviceIndex")
        requireInRange(nestedChannelBankIndex, 0, NESTED_CHANNEL_CAPACITY - 1, "nestedChannelBankIndex")
        requireInRange(startIndex, 0, MAX_NESTED_DEVICE_INDEX, "startIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedDeviceName = params.requiredNonBlankString("expectedDeviceName")
        val expectedPresetName = params.requiredString("expectedPresetName")
        val expectedNestedChannelId = params.requiredNonBlankString("expectedNestedChannelId")
        val expectedNestedChannelName = params.requiredString("expectedNestedChannelName")
        requireMaxLength(expectedPresetName, MAX_OBJECT_NAME_LENGTH, "expectedPresetName")
        requireMaxLength(expectedNestedChannelId, MAX_DEVICE_ID_LENGTH, "expectedNestedChannelId")
        requireMaxLength(expectedNestedChannelName, MAX_OBJECT_NAME_LENGTH, "expectedNestedChannelName")
        val kind = when (params.requiredString("kind").lowercase()) {
            "layers" -> DeviceNestedBankKind.LAYERS
            "drum_pads" -> DeviceNestedBankKind.DRUM_PADS
            else -> throw InvalidParamsException("kind must be layers or drum_pads")
        }

        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val device = requireDeviceIdentity(track, deviceIndex, expectedDeviceName, expectedPresetName)
        readyDirectParameterFocus(track, deviceIndex, expectedDeviceName, expectedPresetName)
        val bank = when (kind) {
            DeviceNestedBankKind.LAYERS -> {
                if (!device.hasLayers) throw InvalidStateException("Device $deviceIndex does not expose layers")
                track.deviceParameterFocus.layers
            }
            DeviceNestedBankKind.DRUM_PADS -> {
                if (!device.hasDrumPads) throw InvalidStateException("Device $deviceIndex does not expose drum pads")
                track.deviceParameterFocus.drumPads
            }
        }
        if (!bank.initialized || !bank.ready) throw InvalidStateException("Nested device bank is not ready")
        val nestedChannel = bank.channels.firstOrNull { it.observedBankIndex == nestedChannelBankIndex }
            ?: throw InvalidStateException(
                "Nested channel $nestedChannelBankIndex is not available in the current bank page",
            )
        if (nestedChannel.channelId != expectedNestedChannelId) {
            throw InvalidStateException(
                "Nested channel $nestedChannelBankIndex ID mismatch: expected '$expectedNestedChannelId' but found " +
                    "'${nestedChannel.channelId}'",
            )
        }
        if (nestedChannel.name != expectedNestedChannelName) {
            throw InvalidStateException(
                "Nested channel $nestedChannelBankIndex name mismatch: expected '$expectedNestedChannelName' but found " +
                    "'${nestedChannel.name}'",
            )
        }
        if (startIndex >= nestedChannel.deviceCount) {
            throw InvalidStateException(
                "Nested device startIndex $startIndex is outside current deviceCount ${nestedChannel.deviceCount}",
            )
        }
        val channelId = runProjectValue {
            projectCommands.setDeviceNestedDevicePage(
                DeviceNestedDevicePageRequest(
                    trackIndex,
                    expectedChannelId,
                    deviceIndex,
                    expectedDeviceName,
                    expectedPresetName,
                    kind,
                    nestedChannelBankIndex,
                    expectedNestedChannelId,
                    expectedNestedChannelName,
                    startIndex,
                ),
            )
        }
        return actionResult("device_set_nested_device_page").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", channelId)
            addProperty("deviceIndex", deviceIndex)
            addProperty("kind", kind.name.lowercase())
            addProperty("nestedChannelBankIndex", nestedChannelBankIndex)
            addProperty("nestedChannelId", nestedChannel.channelId)
            addProperty("requestedStartIndex", startIndex)
            addProperty("nestedDeviceRefreshPending", true)
        }
    }

    private fun setDeviceNestedChannelMixer(params: JsonObject): JsonObject {
        if (deviceCommandTarget(params) == PopupBrowserTarget.MASTER) {
            return setMasterDeviceNestedChannelMixer(params)
        }
        val trackIndex = params.requiredInteger("trackIndex")
        val deviceIndex = params.requiredInteger("deviceIndex")
        val nestedChannelBankIndex = params.requiredInteger("nestedChannelBankIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "deviceIndex")
        requireInRange(nestedChannelBankIndex, 0, NESTED_CHANNEL_CAPACITY - 1, "nestedChannelBankIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedDeviceName = params.requiredNonBlankString("expectedDeviceName")
        val expectedPresetName = params.requiredString("expectedPresetName")
        val expectedNestedChannelId = params.requiredNonBlankString("expectedNestedChannelId")
        val expectedNestedChannelName = params.requiredString("expectedNestedChannelName")
        val kind = when (params.requiredString("kind").lowercase()) {
            "layers" -> DeviceNestedBankKind.LAYERS
            "drum_pads" -> DeviceNestedBankKind.DRUM_PADS
            else -> throw InvalidParamsException("kind must be layers or drum_pads")
        }
        val volumeNormalized = params.optionalFiniteNumber("volumeNormalized")
        val panNormalized = params.optionalFiniteNumber("panNormalized")
        val muted = params.optionalBoolean("muted")
        val soloed = params.optionalBoolean("soloed")
        val activated = params.optionalBoolean("activated")
        volumeNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "volumeNormalized") }
        panNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "panNormalized") }
        requireMaxLength(expectedPresetName, MAX_OBJECT_NAME_LENGTH, "expectedPresetName")
        requireMaxLength(expectedNestedChannelId, MAX_DEVICE_ID_LENGTH, "expectedNestedChannelId")
        requireMaxLength(expectedNestedChannelName, MAX_OBJECT_NAME_LENGTH, "expectedNestedChannelName")
        val modifiedFields = buildList {
            if (volumeNormalized != null) add("volumeNormalized")
            if (panNormalized != null) add("panNormalized")
            if (muted != null) add("muted")
            if (soloed != null) add("soloed")
            if (activated != null) add("activated")
        }
        if (modifiedFields.isEmpty()) {
            throw InvalidParamsException("At least one nested channel mixer field must be provided")
        }

        val track = observedTrack(readyProjectSnapshot(), trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        val device = requireDeviceIdentity(track, deviceIndex, expectedDeviceName, expectedPresetName)
        readyDirectParameterFocus(track, deviceIndex, expectedDeviceName, expectedPresetName)
        val bank = when (kind) {
            DeviceNestedBankKind.LAYERS -> {
                if (!device.hasLayers) throw InvalidStateException("Device $deviceIndex does not expose layers")
                track.deviceParameterFocus.layers
            }
            DeviceNestedBankKind.DRUM_PADS -> {
                if (!device.hasDrumPads) throw InvalidStateException("Device $deviceIndex does not expose drum pads")
                track.deviceParameterFocus.drumPads
            }
        }
        if (!bank.initialized || !bank.ready) throw InvalidStateException("Nested device bank is not ready")
        val nestedChannel = bank.channels.firstOrNull { it.observedBankIndex == nestedChannelBankIndex }
            ?: throw InvalidStateException(
                "Nested channel $nestedChannelBankIndex is not available in the current bank page",
            )
        if (nestedChannel.channelId != expectedNestedChannelId) {
            throw InvalidStateException(
                "Nested channel $nestedChannelBankIndex ID mismatch: expected '$expectedNestedChannelId' but found " +
                    "'${nestedChannel.channelId}'",
            )
        }
        if (nestedChannel.name != expectedNestedChannelName) {
            throw InvalidStateException(
                "Nested channel $nestedChannelBankIndex name mismatch: expected '$expectedNestedChannelName' but found " +
                    "'${nestedChannel.name}'",
            )
        }
        val result = runProjectValue {
            projectCommands.setDeviceNestedChannelMixer(
                DeviceNestedChannelMixerUpdateRequest(
                    trackIndex,
                    expectedChannelId,
                    deviceIndex,
                    expectedDeviceName,
                    expectedPresetName,
                    kind,
                    nestedChannelBankIndex,
                    expectedNestedChannelId,
                    expectedNestedChannelName,
                    volumeNormalized,
                    panNormalized,
                    muted,
                    soloed,
                    activated,
                ),
            )
        }
        return actionResult("device_set_nested_channel_mixer").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", result.channelId)
            addProperty("deviceIndex", deviceIndex)
            addProperty("kind", kind.name.lowercase())
            addProperty("nestedChannelBankIndex", nestedChannelBankIndex)
            addProperty("nestedChannelId", result.nestedChannelId)
            addProperty("nestedChannelName", result.nestedChannelName)
            add("modifiedFields", gson.toJsonTree(modifiedFields))
            add("changes", JsonObject().apply {
                volumeNormalized?.let { addProperty("volumeNormalized", it) }
                panNormalized?.let { addProperty("panNormalized", it) }
                muted?.let { addProperty("muted", it) }
                soloed?.let { addProperty("soloed", it) }
                activated?.let { addProperty("activated", it) }
            })
        }
    }

    private fun focusNestedDeviceParameters(params: JsonObject): JsonObject {
        val address = nestedDeviceParameterAddressRequest(params)
        val pageIndex = params.optionalInteger("pageIndex", 0)
        requireInRange(pageIndex, 0, MAX_DEVICE_REMOTE_CONTROL_PAGE_INDEX, "pageIndex")
        val snapshot = readyProjectSnapshot()
        val nestedChannel = validateNestedParameterAddress(snapshot, address)
        val channelId = runProjectValue {
            projectCommands.focusNestedDeviceParameters(
                NestedDeviceParameterFocusRequest(address, pageIndex),
            )
        }
        return nestedParameterActionResult(
            "device_nested_focus_parameters",
            channelId,
            address,
            nestedChannel,
        ).apply {
            addProperty("nestedDeviceBankIndex", address.nestedDeviceBankIndex)
            addProperty("nestedDeviceName", address.expectedNestedDeviceName)
            addProperty("requestedPageIndex", pageIndex)
            addProperty("parameterRefreshPending", true)
            addProperty("uiSelectionIndependent", true)
        }
    }

    private fun setNestedDeviceRemoteControl(params: JsonObject): JsonObject {
        val address = nestedDeviceParameterAddressRequest(params)
        val pageIndex = params.requiredInteger("pageIndex")
        val parameterIndex = params.requiredInteger("parameterIndex")
        requireInRange(pageIndex, 0, MAX_DEVICE_REMOTE_CONTROL_PAGE_INDEX, "pageIndex")
        requireInRange(parameterIndex, 0, DEVICE_REMOTE_CONTROL_CAPACITY - 1, "parameterIndex")
        val expectedPageName = params.requiredNonBlankString("expectedPageName")
        val expectedParameterName = params.requiredNonBlankString("expectedParameterName")
        val valueNormalized = params.requiredFiniteNumber("valueNormalized")
        requireMaxLength(expectedPageName, MAX_OBJECT_NAME_LENGTH, "expectedPageName")
        requireMaxLength(expectedParameterName, MAX_OBJECT_NAME_LENGTH, "expectedParameterName")
        requireDoubleRange(valueNormalized, 0.0, 1.0, "valueNormalized")
        val snapshot = readyProjectSnapshot()
        val nestedChannel = validateNestedParameterAddress(snapshot, address)
        val focus = readyNestedParameterFocus(snapshot, address)
        if (focus.selectedPageIndex != pageIndex || focus.requestedPageIndex != pageIndex) {
            throw InvalidStateException("Nested device parameter focus no longer matches the requested page")
        }
        if (focus.selectedPageName != expectedPageName) {
            throw InvalidStateException(
                "Nested Remote Controls page name mismatch: expected '$expectedPageName' but found " +
                    "'${focus.selectedPageName}'",
            )
        }
        val parameter = focus.parameters.firstOrNull { it.index == parameterIndex }
            ?: throw InvalidStateException("Nested remote control $parameterIndex is not available")
        if (parameter.name != expectedParameterName) {
            throw InvalidStateException(
                "Nested remote control $parameterIndex name mismatch: expected '$expectedParameterName' but found " +
                    "'${parameter.name}'",
            )
        }
        val result = runProjectValue {
            projectCommands.setNestedDeviceRemoteControl(
                NestedDeviceRemoteControlUpdateRequest(
                    address,
                    pageIndex,
                    expectedPageName,
                    parameterIndex,
                    expectedParameterName,
                    valueNormalized,
                ),
            )
        }
        return nestedParameterActionResult(
            "device_nested_set_remote_control",
            result.channelId,
            address,
            nestedChannel,
        ).apply {
            addProperty("nestedDeviceBankIndex", address.nestedDeviceBankIndex)
            addProperty("nestedDeviceName", result.deviceName)
            addProperty("pageIndex", pageIndex)
            addProperty("pageName", result.pageName)
            addProperty("parameterIndex", parameterIndex)
            addProperty("parameterName", result.parameterName)
            addProperty("valueNormalized", valueNormalized)
        }
    }

    private fun manageNestedDeviceRemoteControlAutomation(params: JsonObject): JsonObject {
        val address = nestedDeviceParameterAddressRequest(params)
        val pageIndex = params.requiredInteger("pageIndex")
        val parameterIndex = params.requiredInteger("parameterIndex")
        requireInRange(pageIndex, 0, MAX_DEVICE_REMOTE_CONTROL_PAGE_INDEX, "pageIndex")
        requireInRange(parameterIndex, 0, DEVICE_REMOTE_CONTROL_CAPACITY - 1, "parameterIndex")
        val expectedPageName = params.requiredNonBlankString("expectedPageName")
        val expectedParameterName = params.requiredNonBlankString("expectedParameterName")
        requireMaxLength(expectedPageName, MAX_OBJECT_NAME_LENGTH, "expectedPageName")
        requireMaxLength(expectedParameterName, MAX_OBJECT_NAME_LENGTH, "expectedParameterName")
        val options = parseRemoteControlAutomationOptions(params)
        val snapshot = readyProjectSnapshot()
        val nestedChannel = validateNestedParameterAddress(snapshot, address)
        val focus = readyNestedParameterFocus(snapshot, address)
        if (focus.selectedPageIndex != pageIndex || focus.requestedPageIndex != pageIndex) {
            throw InvalidStateException("Nested device parameter focus no longer matches the requested page")
        }
        if (focus.selectedPageName != expectedPageName) {
            throw InvalidStateException(
                "Nested Remote Controls page name mismatch: expected '$expectedPageName' but found " +
                    "'${focus.selectedPageName}'",
            )
        }
        val parameter = focus.parameters.firstOrNull { it.index == parameterIndex }
            ?: throw InvalidStateException("Nested remote control $parameterIndex is not available")
        validateRemoteControlAutomationIdentity(parameter, expectedParameterName, options.expectedHasAutomation)
        val result = runProjectValue {
            projectCommands.manageNestedDeviceRemoteControlAutomation(
                NestedDeviceRemoteControlAutomationRequest(
                    address,
                    pageIndex,
                    expectedPageName,
                    parameterIndex,
                    expectedParameterName,
                    options.expectedHasAutomation,
                    options.operation,
                    options.valueNormalized,
                    options.confirmAutomationWrite,
                    options.confirmDeleteAutomation,
                ),
            )
        }
        return nestedParameterActionResult(
            "device_nested_manage_remote_control_automation",
            result.channelId,
            address,
            nestedChannel,
        ).apply {
            addProperty("nestedDeviceBankIndex", address.nestedDeviceBankIndex)
            addProperty("nestedDeviceName", result.deviceName)
            addProperty("pageIndex", pageIndex)
            addProperty("pageName", result.pageName)
            addProperty("parameterIndex", parameterIndex)
            addProperty("parameterName", result.parameterName)
            addProperty("previousHasAutomation", result.previousHasAutomation)
            addRemoteControlAutomationMetadata(options)
        }
    }

    private fun parseRemoteControlAutomationOptions(params: JsonObject): RemoteControlAutomationOptions {
        val expectedHasAutomation = params.requiredBoolean("expectedHasAutomation")
        val operation = when (params.requiredString("operation").lowercase()) {
            "write_gesture" -> RemoteControlAutomationOperation.WRITE_GESTURE
            "reset_value" -> RemoteControlAutomationOperation.RESET_VALUE
            "restore_automation_control" -> RemoteControlAutomationOperation.RESTORE_AUTOMATION_CONTROL
            "delete_all_automation" -> RemoteControlAutomationOperation.DELETE_ALL_AUTOMATION
            else -> throw InvalidParamsException(
                "operation must be write_gesture, reset_value, restore_automation_control, or " +
                    "delete_all_automation",
            )
        }
        val valueNormalized = params.optionalFiniteNumber("valueNormalized")
        valueNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "valueNormalized") }
        val confirmAutomationWrite = params.optionalBoolean("confirmAutomationWrite", false)
        val confirmDeleteAutomation = params.optionalBoolean("confirmDeleteAutomation", false)
        when (operation) {
            RemoteControlAutomationOperation.WRITE_GESTURE -> {
                if (valueNormalized == null) {
                    throw InvalidParamsException("valueNormalized is required for write_gesture")
                }
                if (!confirmAutomationWrite) {
                    throw InvalidParamsException("confirmAutomationWrite must be true for write_gesture")
                }
                if (params.has("confirmDeleteAutomation")) {
                    throw InvalidParamsException("confirmDeleteAutomation is only valid for delete_all_automation")
                }
            }
            RemoteControlAutomationOperation.RESET_VALUE,
            RemoteControlAutomationOperation.RESTORE_AUTOMATION_CONTROL,
            -> {
                if (params.has("valueNormalized")) {
                    throw InvalidParamsException("valueNormalized is only valid for write_gesture")
                }
                if (params.has("confirmAutomationWrite") || params.has("confirmDeleteAutomation")) {
                    throw InvalidParamsException("Confirmation fields are not valid for ${operation.name.lowercase()}")
                }
            }
            RemoteControlAutomationOperation.DELETE_ALL_AUTOMATION -> {
                if (!expectedHasAutomation) {
                    throw InvalidParamsException("expectedHasAutomation must be true for delete_all_automation")
                }
                if (!confirmDeleteAutomation) {
                    throw InvalidParamsException("confirmDeleteAutomation must be true for delete_all_automation")
                }
                if (params.has("valueNormalized") || params.has("confirmAutomationWrite")) {
                    throw InvalidParamsException(
                        "valueNormalized and confirmAutomationWrite are not valid for delete_all_automation",
                    )
                }
            }
        }
        return RemoteControlAutomationOptions(
            expectedHasAutomation,
            operation,
            valueNormalized,
            confirmAutomationWrite,
            confirmDeleteAutomation,
        )
    }

    private fun validateRemoteControlAutomationIdentity(
        parameter: ProjectRemoteControlSnapshot,
        expectedParameterName: String,
        expectedHasAutomation: Boolean,
    ) {
        if (parameter.name != expectedParameterName) {
            throw InvalidStateException(
                "Remote control ${parameter.index} name mismatch: expected '$expectedParameterName' but found " +
                    "'${parameter.name}'",
            )
        }
        if (parameter.hasAutomation != expectedHasAutomation) {
            throw InvalidStateException(
                "Remote control ${parameter.index} automation state mismatch: expected $expectedHasAutomation " +
                    "but found ${parameter.hasAutomation}",
            )
        }
    }

    private fun remoteControlAutomationResult(
        action: String,
        result: RemoteControlAutomationResult,
        pageIndex: Int,
        parameterIndex: Int,
        options: RemoteControlAutomationOptions,
    ): JsonObject = actionResult(action).apply {
        addProperty("channelId", result.channelId)
        addProperty("deviceName", result.deviceName)
        addProperty("pageIndex", pageIndex)
        addProperty("pageName", result.pageName)
        addProperty("parameterIndex", parameterIndex)
        addProperty("parameterName", result.parameterName)
        addProperty("previousHasAutomation", result.previousHasAutomation)
        addRemoteControlAutomationMetadata(options)
    }

    private fun JsonObject.addRemoteControlAutomationMetadata(options: RemoteControlAutomationOptions) {
        addProperty("operation", options.operation.name.lowercase())
        options.valueNormalized?.let { addProperty("valueNormalized", it) }
        addProperty("automationRefreshPending", true)
        addProperty("structuredAutomationPointEditingSupported", false)
        if (options.operation == RemoteControlAutomationOperation.WRITE_GESTURE) {
            addProperty("automationWriteGestureSubmitted", true)
            addProperty("usesCurrentTransportPositionAndAutomationWriteState", true)
        }
        if (options.operation == RemoteControlAutomationOperation.RESET_VALUE) {
            addProperty("valueRefreshPending", true)
        }
        if (options.operation == RemoteControlAutomationOperation.RESTORE_AUTOMATION_CONTROL) {
            addProperty("automationControlRestoreSubmitted", true)
        }
        if (options.operation == RemoteControlAutomationOperation.DELETE_ALL_AUTOMATION) {
            addProperty("deleteAllAutomationSubmitted", true)
        }
    }

    private data class RemoteControlAutomationOptions(
        val expectedHasAutomation: Boolean,
        val operation: RemoteControlAutomationOperation,
        val valueNormalized: Double?,
        val confirmAutomationWrite: Boolean,
        val confirmDeleteAutomation: Boolean,
    )

    private fun setNestedDeviceDirectParameter(params: JsonObject): JsonObject {
        val address = nestedDeviceParameterAddressRequest(params)
        val parameterIndex = params.requiredInteger("parameterIndex")
        requireInRange(parameterIndex, 0, MAX_DIRECT_PARAMETER_INDEX, "parameterIndex")
        val expectedParameterId = params.requiredNonBlankString("expectedParameterId")
        val expectedParameterName = params.requiredNonBlankString("expectedParameterName")
        val valueNormalized = params.requiredFiniteNumber("valueNormalized")
        requireMaxLength(expectedParameterId, MAX_DIRECT_PARAMETER_ID_LENGTH, "expectedParameterId")
        requireMaxLength(expectedParameterName, MAX_OBJECT_NAME_LENGTH, "expectedParameterName")
        requireDoubleRange(valueNormalized, 0.0, 1.0, "valueNormalized")
        val snapshot = readyProjectSnapshot()
        val nestedChannel = validateNestedParameterAddress(snapshot, address)
        val focus = readyNestedParameterFocus(snapshot, address)
        if (!focus.directParametersReady) {
            throw InvalidStateException("Nested direct parameters are not ready")
        }
        val parameter = focus.directParameters.firstOrNull { it.index == parameterIndex }
            ?: throw InvalidStateException(
                "Nested direct parameter $parameterIndex is outside the current snapshot window",
            )
        if (parameter.id != expectedParameterId || parameter.name != expectedParameterName) {
            throw InvalidStateException("Nested direct parameter $parameterIndex identity no longer matches")
        }
        val result = runProjectValue {
            projectCommands.setNestedDeviceDirectParameter(
                NestedDeviceDirectParameterUpdateRequest(
                    address,
                    parameterIndex,
                    expectedParameterId,
                    expectedParameterName,
                    valueNormalized,
                ),
            )
        }
        return nestedParameterActionResult(
            "device_nested_set_direct_parameter",
            result.channelId,
            address,
            nestedChannel,
        ).apply {
            addProperty("nestedDeviceBankIndex", address.nestedDeviceBankIndex)
            addProperty("nestedDeviceName", result.deviceName)
            addProperty("parameterIndex", parameterIndex)
            addProperty("parameterId", result.parameterId)
            addProperty("parameterName", result.parameterName)
            addProperty("valueNormalized", valueNormalized)
            addProperty("writeResolution", DIRECT_PARAMETER_WRITE_RESOLUTION)
        }
    }

    private fun setNestedDeviceDirectParameterPage(params: JsonObject): JsonObject {
        val address = nestedDeviceParameterAddressRequest(params)
        val startIndex = params.requiredInteger("startIndex")
        requireInRange(startIndex, 0, MAX_DIRECT_PARAMETER_INDEX, "startIndex")
        val snapshot = readyProjectSnapshot()
        val nestedChannel = validateNestedParameterAddress(snapshot, address)
        val focus = readyNestedParameterFocus(snapshot, address)
        if (!focus.directParametersReady) {
            throw InvalidStateException("Nested direct parameters are not ready")
        }
        if (startIndex != 0 && startIndex >= focus.directParameterCount) {
            throw InvalidStateException(
                "Nested direct parameter startIndex $startIndex is outside the current catalog of " +
                    "${focus.directParameterCount} parameters",
            )
        }
        val channelId = runProjectValue {
            projectCommands.setNestedDeviceDirectParameterPage(
                NestedDeviceDirectParameterPageRequest(address, startIndex),
            )
        }
        return nestedParameterActionResult(
            "device_nested_set_direct_parameter_page",
            channelId,
            address,
            nestedChannel,
        ).apply {
            addProperty("nestedDeviceBankIndex", address.nestedDeviceBankIndex)
            addProperty("nestedDeviceName", address.expectedNestedDeviceName)
            addProperty("requestedStartIndex", startIndex)
            addProperty("parameterRefreshPending", true)
        }
    }

    private fun setNestedDevicePresetFilter(params: JsonObject): JsonObject {
        val address = nestedDeviceParameterAddressRequest(params)
        val categoryIndex = params.optionalInteger("categoryIndex")
        val categoryName = params.optionalString("expectedCategoryName")
        val creatorIndex = params.optionalInteger("creatorIndex")
        val creatorName = params.optionalString("expectedCreatorName")
        requirePaired(categoryIndex, categoryName, "categoryIndex", "expectedCategoryName")
        requirePaired(creatorIndex, creatorName, "creatorIndex", "expectedCreatorName")
        if (categoryIndex == null && creatorIndex == null) {
            throw InvalidParamsException("At least one nested preset filter must be provided")
        }
        categoryIndex?.let { requireInRange(it, 0, PRESET_CATALOG_CAPACITY - 1, "categoryIndex") }
        creatorIndex?.let { requireInRange(it, 0, PRESET_CATALOG_CAPACITY - 1, "creatorIndex") }
        categoryName?.let { requireMaxLength(it, MAX_OBJECT_NAME_LENGTH, "expectedCategoryName") }
        creatorName?.let { requireMaxLength(it, MAX_OBJECT_NAME_LENGTH, "expectedCreatorName") }
        val snapshot = readyProjectSnapshot()
        val nestedChannel = validateNestedParameterAddress(snapshot, address)
        val focus = readyNestedParameterFocus(snapshot, address)
        categoryIndex?.let { index ->
            if (!focus.presetCategoriesReady) throw InvalidStateException("Nested preset categories are not ready")
            if (focus.presetCategories.getOrNull(index) != categoryName) {
                throw InvalidStateException("Nested preset category $index identity no longer matches")
            }
        }
        creatorIndex?.let { index ->
            if (!focus.presetCreatorsReady) throw InvalidStateException("Nested preset creators are not ready")
            if (focus.presetCreators.getOrNull(index) != creatorName) {
                throw InvalidStateException("Nested preset creator $index identity no longer matches")
            }
        }
        val channelId = runProjectValue {
            projectCommands.setNestedDevicePresetFilter(
                NestedDevicePresetFilterRequest(
                    address,
                    categoryIndex,
                    categoryName,
                    creatorIndex,
                    creatorName,
                ),
            )
        }
        return nestedParameterActionResult(
            "device_nested_set_preset_filter",
            channelId,
            address,
            nestedChannel,
        ).apply {
            addProperty("nestedDeviceBankIndex", address.nestedDeviceBankIndex)
            addProperty("nestedDeviceName", address.expectedNestedDeviceName)
            categoryIndex?.let { addProperty("categoryIndex", it) }
            categoryName?.let { addProperty("categoryName", it) }
            creatorIndex?.let { addProperty("creatorIndex", it) }
            creatorName?.let { addProperty("creatorName", it) }
            addProperty("presetCatalogRefreshPending", true)
            addProperty("legacyApiDeprecatedByBitwig", true)
        }
    }

    private fun loadNestedDevicePreset(params: JsonObject): JsonObject {
        val address = nestedDeviceParameterAddressRequest(params)
        val presetIndex = params.requiredInteger("presetIndex")
        requireInRange(presetIndex, 0, PRESET_CATALOG_CAPACITY - 1, "presetIndex")
        val targetPresetName = params.requiredNonBlankString("expectedTargetPresetName")
        requireMaxLength(targetPresetName, MAX_OBJECT_NAME_LENGTH, "expectedTargetPresetName")
        val snapshot = readyProjectSnapshot()
        val nestedChannel = validateNestedParameterAddress(snapshot, address)
        val focus = readyNestedParameterFocus(snapshot, address)
        if (!focus.presetNamesReady) throw InvalidStateException("Nested preset names are not ready")
        if (focus.presetNames.getOrNull(presetIndex) != targetPresetName) {
            throw InvalidStateException("Nested preset $presetIndex identity no longer matches")
        }
        val channelId = runProjectValue {
            projectCommands.loadNestedDevicePreset(
                NestedDevicePresetLoadRequest(address, presetIndex, targetPresetName),
            )
        }
        return nestedParameterActionResult(
            "device_nested_load_preset",
            channelId,
            address,
            nestedChannel,
        ).apply {
            addProperty("nestedDeviceBankIndex", address.nestedDeviceBankIndex)
            addProperty("nestedDeviceName", address.expectedNestedDeviceName)
            addProperty("currentPresetName", address.expectedNestedPresetName)
            addProperty("presetIndex", presetIndex)
            addProperty("targetPresetName", targetPresetName)
            addProperty("presetRefreshPending", true)
            addProperty("verificationRequired", true)
            addProperty("legacyApiDeprecatedByBitwig", true)
        }
    }

    private fun copyNestedDeviceToChain(params: JsonObject): JsonObject {
        val request = nestedDeviceCrossChainTransferRequest(params)
        val snapshot = readyProjectSnapshot()
        val sourceChannel = validateNestedParameterAddress(snapshot, request.source)
        val destinationChannel = validateNestedTransferDestination(snapshot, request)
        val channelId = runProjectValue { projectCommands.copyNestedDeviceToChain(request) }
        return nestedCrossChainTransferResult(
            "device_nested_copy_to_chain",
            channelId,
            request,
            sourceChannel,
            destinationChannel,
        ).apply {
            addProperty("copied", true)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
        }
    }

    private fun moveNestedDeviceToChain(params: JsonObject): JsonObject {
        if (!params.requiredBoolean("confirmMove")) {
            throw InvalidParamsException("confirmMove must be true")
        }
        val request = nestedDeviceCrossChainTransferRequest(params)
        val snapshot = readyProjectSnapshot()
        val sourceChannel = validateNestedParameterAddress(snapshot, request.source)
        val destinationChannel = validateNestedTransferDestination(snapshot, request)
        val channelId = runProjectValue { projectCommands.moveNestedDeviceToChain(request) }
        return nestedCrossChainTransferResult(
            "device_nested_move_to_chain",
            channelId,
            request,
            sourceChannel,
            destinationChannel,
        ).apply {
            addProperty("moved", true)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
        }
    }

    private fun copyTopLevelDeviceToChain(params: JsonObject): JsonObject {
        val request = topLevelDeviceCrossChainTransferRequest(params)
        val snapshot = readyProjectSnapshot()
        validateTopLevelDeviceAddress(snapshot, request.source)
        validateTopLevelDeviceChain(snapshot, request.destination)
        val accepted = runProjectValue { projectCommands.copyTopLevelDeviceToChain(request) }
        return topLevelDeviceCrossChainTransferResult("device_copy_to_chain", request, accepted).apply {
            addProperty("copied", true)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
        }
    }

    private fun moveTopLevelDeviceToChain(params: JsonObject): JsonObject {
        if (!params.requiredBoolean("confirmMove")) {
            throw InvalidParamsException("confirmMove must be true")
        }
        val request = topLevelDeviceCrossChainTransferRequest(params)
        val snapshot = readyProjectSnapshot()
        validateTopLevelDeviceAddress(snapshot, request.source)
        validateTopLevelDeviceChain(snapshot, request.destination)
        val accepted = runProjectValue { projectCommands.moveTopLevelDeviceToChain(request) }
        return topLevelDeviceCrossChainTransferResult("device_move_to_chain", request, accepted).apply {
            addProperty("moved", true)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
        }
    }

    private data class GuardedTopLevelDeviceChain(
        val address: TopLevelDeviceChainAddressRequest,
        val devices: List<ProjectDeviceSnapshot>,
    )

    private data class PreparedTopLevelDeviceBatchMove(
        val snapshot: ProjectSnapshot,
        val sourceChain: GuardedTopLevelDeviceChain,
        val sources: List<ProjectDeviceSnapshot>,
        val destinationChain: GuardedTopLevelDeviceChain,
        val placement: TopLevelDeviceBatchMovePlacement,
        val destinationDevice: ProjectDeviceSnapshot?,
        val expectedSourceOrderAfter: List<ProjectDeviceSnapshot>,
        val expectedDestinationOrderAfter: List<ProjectDeviceSnapshot>,
    ) {
        val request = TopLevelDeviceBatchMoveRequest(
            sourceChain = sourceChain.address,
            sources = sources.map { device ->
                TopLevelDeviceIdentityRequest(
                    device.index,
                    device.name,
                    device.presetName,
                    device.deviceType,
                )
            },
            destination = destinationChain.address,
            placement = placement,
            destinationDevice = destinationDevice?.let { device ->
                TopLevelDeviceIdentityRequest(
                    device.index,
                    device.name,
                    device.presetName,
                    device.deviceType,
                )
            },
        )
    }

    private fun planTopLevelDeviceBatchMove(params: JsonObject): JsonObject =
        topLevelDeviceBatchMoveResult(
            "device_move_batch_plan",
            prepareTopLevelDeviceBatchMove(params),
        )

    private fun moveTopLevelDevicesBatch(params: JsonObject): JsonObject {
        if (!params.requiredBoolean("confirmMove")) {
            throw InvalidParamsException("confirmMove must be true")
        }
        val prepared = prepareTopLevelDeviceBatchMove(params)
        val accepted = runProjectValue { projectCommands.moveTopLevelDevicesBatch(prepared.request) }
        return topLevelDeviceBatchMoveResult("device_move_batch", prepared).apply {
            addProperty("sourceChannelId", accepted.sourceChannelId)
            addProperty("destinationChannelId", accepted.destinationChannelId)
            addProperty("moved", true)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
        }
    }

    private fun prepareTopLevelDeviceBatchMove(params: JsonObject): PreparedTopLevelDeviceBatchMove {
        val snapshot = readyProjectSnapshot()
        val expectedProjectName = params.requiredString("expectedProjectName")
        requireMaxLength(expectedProjectName, MAX_OBJECT_NAME_LENGTH, "expectedProjectName")
        if (snapshot.projectName != expectedProjectName) {
            throw InvalidStateException(
                "Project name mismatch: expected '$expectedProjectName' but found '${snapshot.projectName}'",
            )
        }

        val sourceChain = guardedTopLevelDeviceChain(snapshot, params, "source")
        val destinationChain = guardedTopLevelDeviceChain(snapshot, params, "destination")
        val sourceElements = params.requiredObjectArray(
            "sources",
            minimumSize = 1,
            maximumSize = PROJECT_DEVICE_CAPACITY,
        )
        val sources = sourceElements.mapIndexed { sourceIndex, element ->
            val request = topLevelDeviceIdentityRequest(element, "sources[$sourceIndex]")
            val device = sourceChain.devices.getOrNull(request.deviceIndex)
                ?: throw InvalidStateException(
                    "sources[$sourceIndex] device ${request.deviceIndex} is not in the complete source inventory",
                )
            requireTopLevelDeviceIdentity(device, request, "sources[$sourceIndex]")
            device
        }
        val sourceIndices = sources.map { it.index }
        if (sourceIndices.zipWithNext().any { (left, right) -> left >= right }) {
            throw InvalidParamsException(
                "sources must use unique deviceIndex values in strictly ascending source-chain order",
            )
        }

        val placement = when (params.requiredString("placement").lowercase()) {
            "start" -> TopLevelDeviceBatchMovePlacement.START
            "end" -> TopLevelDeviceBatchMovePlacement.END
            "before" -> TopLevelDeviceBatchMovePlacement.BEFORE
            "after" -> TopLevelDeviceBatchMovePlacement.AFTER
            else -> throw InvalidParamsException("placement must be start, end, before, or after")
        }
        val destinationDeviceElement = params.get("destinationDevice")
        val destinationDevice = when (placement) {
            TopLevelDeviceBatchMovePlacement.START,
            TopLevelDeviceBatchMovePlacement.END,
            -> {
                if (destinationDeviceElement != null) {
                    throw InvalidParamsException("destinationDevice is not allowed for placement=start or end")
                }
                null
            }
            TopLevelDeviceBatchMovePlacement.BEFORE,
            TopLevelDeviceBatchMovePlacement.AFTER,
            -> {
                if (destinationDeviceElement == null || !destinationDeviceElement.isJsonObject) {
                    throw InvalidParamsException(
                        "destinationDevice must be an object for placement=before or after",
                    )
                }
                val request = topLevelDeviceIdentityRequest(
                    destinationDeviceElement.asJsonObject,
                    "destinationDevice",
                )
                val device = destinationChain.devices.getOrNull(request.deviceIndex)
                    ?: throw InvalidStateException(
                        "destinationDevice ${request.deviceIndex} is not in the complete destination inventory",
                    )
                requireTopLevelDeviceIdentity(device, request, "destinationDevice")
                device
            }
        }

        val sameChain = sourceChain.address == destinationChain.address
        if (sameChain && destinationDevice != null && sourceIndices.contains(destinationDevice.index)) {
            throw InvalidParamsException("destinationDevice must not also be a source device")
        }
        if (!sameChain && destinationChain.devices.size + sources.size > PROJECT_DEVICE_CAPACITY) {
            throw InvalidStateException(
                "The destination would exceed the fixed $PROJECT_DEVICE_CAPACITY-device observable capacity",
            )
        }

        val sourceOrderAfter: List<ProjectDeviceSnapshot>
        val destinationOrderAfter: List<ProjectDeviceSnapshot>
        if (sameChain) {
            val reordered = insertTopLevelDeviceBatch(
                sourceChain.devices.filterNot { sourceIndices.contains(it.index) },
                sources,
                placement,
                destinationDevice,
            )
            sourceOrderAfter = reordered
            destinationOrderAfter = reordered
        } else {
            sourceOrderAfter = sourceChain.devices.filterNot { sourceIndices.contains(it.index) }
            destinationOrderAfter = insertTopLevelDeviceBatch(
                destinationChain.devices,
                sources,
                placement,
                destinationDevice,
            )
        }
        return PreparedTopLevelDeviceBatchMove(
            snapshot,
            sourceChain,
            sources,
            destinationChain,
            placement,
            destinationDevice,
            sourceOrderAfter,
            destinationOrderAfter,
        )
    }

    private fun guardedTopLevelDeviceChain(
        snapshot: ProjectSnapshot,
        params: JsonObject,
        prefix: String,
    ): GuardedTopLevelDeviceChain {
        val address = topLevelDeviceChainAddressRequest(params, prefix)
        validateTopLevelDeviceChain(snapshot, address)
        val expectedCountField = "expected${prefix.replaceFirstChar { it.uppercase() }}DeviceCount"
        val expectedOrderField = "expected${prefix.replaceFirstChar { it.uppercase() }}DeviceOrder"
        val expectedCount = params.requiredInteger(expectedCountField)
        requireInRange(expectedCount, 0, PROJECT_DEVICE_CAPACITY, expectedCountField)
        val (deviceCount, deviceCapacity, devicesTruncated, devices) = when (address.target) {
            PopupBrowserTarget.TRACK -> {
                val track = observedTrack(snapshot, checkNotNull(address.trackIndex))
                TopLevelDeviceInventoryValues(
                    track.deviceCount,
                    track.deviceCapacity,
                    track.devicesTruncated,
                    track.devices,
                )
            }
            PopupBrowserTarget.MASTER -> {
                val master = snapshot.master
                TopLevelDeviceInventoryValues(
                    master.deviceCount,
                    master.deviceCapacity,
                    master.devicesTruncated,
                    master.devices,
                )
            }
        }
        val orderedDevices = devices.sortedBy { it.index }
        if (
            deviceCapacity != PROJECT_DEVICE_CAPACITY || devicesTruncated ||
            deviceCount > PROJECT_DEVICE_CAPACITY || orderedDevices.size != deviceCount ||
            orderedDevices.map { it.index } != orderedDevices.indices.toList() ||
            orderedDevices.any { it.name.isBlank() || it.deviceType.isBlank() }
        ) {
            throw InvalidStateException(
                "A complete untruncated $prefix device inventory within the fixed " +
                    "$PROJECT_DEVICE_CAPACITY-device capacity is required; refresh bitwig_get_project",
            )
        }
        if (deviceCount != expectedCount) {
            throw InvalidStateException(
                "$prefix device count mismatch: expected $expectedCount but found $deviceCount",
            )
        }
        val orderElements = params.requiredObjectArray(
            expectedOrderField,
            minimumSize = expectedCount,
            maximumSize = expectedCount,
        )
        orderElements.forEachIndexed { index, element ->
            val expected = topLevelDeviceIdentityRequest(element, "$expectedOrderField[$index]")
            if (expected.deviceIndex != index) {
                throw InvalidParamsException(
                    "$expectedOrderField must use contiguous deviceIndex values in exact chain order",
                )
            }
            requireTopLevelDeviceIdentity(orderedDevices[index], expected, "$expectedOrderField[$index]")
        }
        return GuardedTopLevelDeviceChain(address, orderedDevices)
    }

    private data class TopLevelDeviceInventoryValues(
        val deviceCount: Int,
        val deviceCapacity: Int,
        val devicesTruncated: Boolean,
        val devices: List<ProjectDeviceSnapshot>,
    )

    private fun topLevelDeviceIdentityRequest(
        params: JsonObject,
        label: String,
    ): TopLevelDeviceIdentityRequest {
        val deviceIndex = params.requiredInteger("deviceIndex")
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "$label.deviceIndex")
        val deviceName = params.requiredNonBlankString("expectedDeviceName")
        val presetName = params.requiredString("expectedPresetName")
        val deviceType = params.requiredNonBlankString("expectedDeviceType")
        requireMaxLength(deviceName, MAX_OBJECT_NAME_LENGTH, "$label.expectedDeviceName")
        requireMaxLength(presetName, MAX_OBJECT_NAME_LENGTH, "$label.expectedPresetName")
        requireMaxLength(deviceType, MAX_OBJECT_NAME_LENGTH, "$label.expectedDeviceType")
        return TopLevelDeviceIdentityRequest(deviceIndex, deviceName, presetName, deviceType)
    }

    private fun requireTopLevelDeviceIdentity(
        observed: ProjectDeviceSnapshot,
        expected: TopLevelDeviceIdentityRequest,
        label: String,
    ) {
        if (
            observed.index != expected.deviceIndex || observed.name != expected.expectedDeviceName ||
            observed.presetName != expected.expectedPresetName ||
            observed.deviceType != expected.expectedDeviceType
        ) {
            throw InvalidStateException("$label device identity changed; refresh bitwig_get_project")
        }
    }

    private fun insertTopLevelDeviceBatch(
        destinationDevices: List<ProjectDeviceSnapshot>,
        sources: List<ProjectDeviceSnapshot>,
        placement: TopLevelDeviceBatchMovePlacement,
        destinationDevice: ProjectDeviceSnapshot?,
    ): List<ProjectDeviceSnapshot> {
        val insertionIndex = when (placement) {
            TopLevelDeviceBatchMovePlacement.START -> 0
            TopLevelDeviceBatchMovePlacement.END -> destinationDevices.size
            TopLevelDeviceBatchMovePlacement.BEFORE,
            TopLevelDeviceBatchMovePlacement.AFTER,
            -> {
                val anchor = checkNotNull(destinationDevice)
                val anchorIndex = destinationDevices.indexOfFirst { device ->
                    device.index == anchor.index && device.name == anchor.name &&
                        device.presetName == anchor.presetName && device.deviceType == anchor.deviceType
                }
                if (anchorIndex < 0) {
                    throw InvalidStateException("destinationDevice is not available after removing sources")
                }
                anchorIndex + if (placement == TopLevelDeviceBatchMovePlacement.AFTER) 1 else 0
            }
        }
        return destinationDevices.toMutableList().apply { addAll(insertionIndex, sources) }
    }

    private fun topLevelDeviceBatchMoveResult(
        action: String,
        prepared: PreparedTopLevelDeviceBatchMove,
    ) = actionResult(action).apply {
        addProperty("projectName", prepared.snapshot.projectName)
        addProperty("sourceTarget", prepared.sourceChain.address.target.name.lowercase())
        prepared.sourceChain.address.trackIndex?.let { addProperty("sourceTrackIndex", it) }
        addProperty("sourceChannelId", prepared.sourceChain.address.expectedChannelId)
        addProperty("destinationTarget", prepared.destinationChain.address.target.name.lowercase())
        prepared.destinationChain.address.trackIndex?.let { addProperty("destinationTrackIndex", it) }
        addProperty("destinationChannelId", prepared.destinationChain.address.expectedChannelId)
        addProperty("placement", prepared.placement.name.lowercase())
        add("sources", gson.toJsonTree(prepared.sources.map { it.deviceIdentityResult() }))
        prepared.destinationDevice?.let { device ->
            add("destinationDevice", gson.toJsonTree(device.deviceIdentityResult()))
        }
        add(
            "expectedSourceDeviceOrderAfter",
            gson.toJsonTree(prepared.expectedSourceOrderAfter.mapIndexed { index, device ->
                device.deviceIdentityResult(index)
            }),
        )
        add(
            "expectedDestinationDeviceOrderAfter",
            gson.toJsonTree(prepared.expectedDestinationOrderAfter.mapIndexed { index, device ->
                device.deviceIdentityResult(index)
            }),
        )
        addProperty("sameChain", prepared.sourceChain.address == prepared.destinationChain.address)
        addProperty("sourceOrderSubmittedAsObserved", true)
        addProperty("officialVarargOrderGuaranteeDocumented", false)
        addProperty("officialSingleInsertionPointCall", true)
        addProperty("transactionalRollbackSupported", false)
        addProperty("stableDeviceIdSupported", false)
        addProperty("completeInventoryRequired", true)
        addProperty("deviceCapacity", PROJECT_DEVICE_CAPACITY)
    }

    private fun ProjectDeviceSnapshot.deviceIdentityResult(resultIndex: Int = index) = mapOf(
        "deviceIndex" to resultIndex,
        "deviceName" to name,
        "presetName" to presetName,
        "deviceType" to deviceType,
    )

    private fun setDeviceActiveChain(params: JsonObject): JsonObject {
        val target = focusedTopLevelDeviceAddressRequest(params)
        val expectedChainCount = params.requiredInteger("expectedChainCount")
        val expectedActiveChainIndex = params.requiredInteger("expectedActiveChainIndex")
        val activeChainIndex = params.requiredInteger("activeChainIndex")
        validateChainSelectorIndices(expectedChainCount, expectedActiveChainIndex, activeChainIndex)
        val snapshot = readyProjectSnapshot()
        val focus = when (target.chain.target) {
            PopupBrowserTarget.TRACK -> {
                val trackIndex = checkNotNull(target.chain.trackIndex)
                val track = observedTrack(snapshot, trackIndex)
                requireTrackIdentity(track, trackIndex, target.chain.expectedChannelId)
                requireDeviceIdentity(
                    track,
                    target.deviceIndex,
                    target.expectedDeviceName,
                    target.expectedPresetName,
                )
                readyDirectParameterFocus(
                    track,
                    target.deviceIndex,
                    target.expectedDeviceName,
                    target.expectedPresetName,
                )
            }
            PopupBrowserTarget.MASTER -> {
                val masterTarget = MasterDeviceAddressRequest(
                    target.chain.expectedChannelId,
                    target.deviceIndex,
                    target.expectedDeviceName,
                    target.expectedPresetName,
                )
                validateMasterDeviceAddress(snapshot.master, masterTarget)
                readyMasterDeviceFocus(snapshot.master, masterTarget)
            }
        }
        validateChainSelectorState(
            focus.chainSelector,
            expectedChainCount,
            expectedActiveChainIndex,
            activeChainIndex,
        )
        val channelId = runProjectValue {
            projectCommands.setDeviceActiveChain(
                DeviceActiveChainUpdateRequest(
                    target,
                    expectedChainCount,
                    expectedActiveChainIndex,
                    activeChainIndex,
                ),
            )
        }
        return actionResult("device_set_active_chain").apply {
            addProperty("target", target.chain.target.name.lowercase())
            target.chain.trackIndex?.let { addProperty("trackIndex", it) }
            addProperty("channelId", channelId)
            addProperty("deviceIndex", target.deviceIndex)
            addProperty("deviceName", target.expectedDeviceName)
            addProperty("previousActiveChainIndex", expectedActiveChainIndex)
            addProperty("activeChainIndex", activeChainIndex)
            addProperty("chainCount", expectedChainCount)
            addProperty("chainRefreshPending", true)
        }
    }

    private fun setNestedDeviceActiveChain(params: JsonObject): JsonObject {
        val address = nestedDeviceParameterAddressRequest(params)
        val expectedChainCount = params.requiredInteger("expectedChainCount")
        val expectedActiveChainIndex = params.requiredInteger("expectedActiveChainIndex")
        val activeChainIndex = params.requiredInteger("activeChainIndex")
        validateChainSelectorIndices(expectedChainCount, expectedActiveChainIndex, activeChainIndex)
        val snapshot = readyProjectSnapshot()
        val nestedChannel = validateNestedParameterAddress(snapshot, address)
        val focus = readyNestedParameterFocus(snapshot, address)
        validateChainSelectorState(
            focus.chainSelector,
            expectedChainCount,
            expectedActiveChainIndex,
            activeChainIndex,
        )
        val channelId = runProjectValue {
            projectCommands.setNestedDeviceActiveChain(
                NestedDeviceActiveChainUpdateRequest(
                    address,
                    expectedChainCount,
                    expectedActiveChainIndex,
                    activeChainIndex,
                ),
            )
        }
        return nestedParameterActionResult(
            "device_nested_set_active_chain",
            channelId,
            address,
            nestedChannel,
        ).apply {
            addProperty("previousActiveChainIndex", expectedActiveChainIndex)
            addProperty("activeChainIndex", activeChainIndex)
            addProperty("chainCount", expectedChainCount)
            addProperty("chainRefreshPending", true)
        }
    }

    private fun setNestedDeviceUi(params: JsonObject): JsonObject {
        val target = nestedDeviceParameterAddressRequest(params)
        val windowOpen = params.optionalBoolean("windowOpen")
        val expanded = params.optionalBoolean("expanded")
        val macroSectionVisible = params.optionalBoolean("macroSectionVisible")
        val remoteControlsSectionVisible = params.optionalBoolean("remoteControlsSectionVisible")
        val parameterPageSectionVisible = params.optionalBoolean("parameterPageSectionVisible")
        if (
            windowOpen == null && expanded == null && macroSectionVisible == null &&
            remoteControlsSectionVisible == null && parameterPageSectionVisible == null
        ) {
            throw InvalidParamsException("At least one nested device UI field must be provided")
        }
        val nestedChannel = validateNestedParameterAddress(readyProjectSnapshot(), target)
        val request = NestedDeviceUiUpdateRequest(
            target,
            windowOpen,
            expanded,
            macroSectionVisible,
            remoteControlsSectionVisible,
            parameterPageSectionVisible,
        )
        val channelId = runProjectValue { projectCommands.setNestedDeviceUi(request) }
        val changes = JsonObject().apply {
            windowOpen?.let { addProperty("windowOpen", it) }
            expanded?.let { addProperty("expanded", it) }
            macroSectionVisible?.let { addProperty("macroSectionVisible", it) }
            remoteControlsSectionVisible?.let { addProperty("remoteControlsSectionVisible", it) }
            parameterPageSectionVisible?.let { addProperty("parameterPageSectionVisible", it) }
        }
        return nestedParameterActionResult(
            "device_nested_set_ui",
            channelId,
            target,
            nestedChannel,
        ).apply {
            add("modifiedFields", gson.toJsonTree(changes.keySet().toList()))
            add("changes", changes)
            addProperty("changesBitwigUi", true)
        }
    }

    private fun insertNestedDevice(params: JsonObject): JsonObject {
        if (deviceCommandTarget(params) == PopupBrowserTarget.MASTER) {
            return insertMasterNestedDevice(params)
        }
        val channel = nestedChannelAddressRequest(params)
        val provider = requiredDeviceProvider(params)
        val suppliedId = params.requiredNonBlankString("deviceId")
        requireMaxLength(suppliedId, MAX_DEVICE_ID_LENGTH, "deviceId")
        val deviceId = normalizeDeviceId(provider, suppliedId)
        val location = when (params.requiredString("location").lowercase()) {
            "start" -> DeviceInsertionLocation.START
            "end" -> DeviceInsertionLocation.END
            else -> throw InvalidParamsException("location must be start or end")
        }
        val nestedChannel = validateNestedChannelAddress(readyProjectSnapshot(), channel)
        val channelId = runProjectValue {
            projectCommands.insertDeviceNestedDevice(
                DeviceNestedDeviceInsertRequest(channel, provider, deviceId, location),
            )
        }
        return nestedDeviceActionResult("device_nested_insert", channelId, channel, nestedChannel).apply {
            addProperty("provider", provider.name.lowercase())
            addProperty("deviceId", deviceId)
            addProperty("location", location.name.lowercase())
            addProperty("observedNestedDeviceCountBefore", nestedChannel.deviceCount)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
        }
    }

    private fun replaceNestedDevice(params: JsonObject): JsonObject {
        if (deviceCommandTarget(params) == PopupBrowserTarget.MASTER) {
            return replaceMasterNestedDevice(params)
        }
        val target = nestedDeviceAddressRequest(params)
        if (!params.requiredBoolean("confirmReplace")) {
            throw InvalidParamsException("confirmReplace must be true")
        }
        val provider = requiredDeviceProvider(params)
        val suppliedId = params.requiredNonBlankString("deviceId")
        requireMaxLength(suppliedId, MAX_DEVICE_ID_LENGTH, "deviceId")
        val deviceId = normalizeDeviceId(provider, suppliedId)
        val nestedChannel = validateNestedDeviceAddress(readyProjectSnapshot(), target)
        val channelId = runProjectValue {
            projectCommands.replaceDeviceNestedDevice(
                DeviceNestedDeviceReplaceRequest(target, provider, deviceId),
            )
        }
        return nestedDeviceActionResult(
            "device_nested_replace",
            channelId,
            target.channel,
            nestedChannel,
        ).apply {
            addProperty("nestedDeviceBankIndex", target.nestedDeviceBankIndex)
            addProperty("replacedNestedDeviceName", target.expectedNestedDeviceName)
            addProperty("provider", provider.name.lowercase())
            addProperty("deviceId", deviceId)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
        }
    }

    private fun setNestedDeviceEnabled(params: JsonObject): JsonObject {
        if (deviceCommandTarget(params) == PopupBrowserTarget.MASTER) {
            return setMasterNestedDeviceEnabled(params)
        }
        val target = nestedDeviceAddressRequest(params)
        val enabled = params.requiredBoolean("enabled")
        val nestedChannel = validateNestedDeviceAddress(readyProjectSnapshot(), target)
        val channelId = runProjectValue {
            projectCommands.setDeviceNestedDeviceEnabled(
                DeviceNestedDeviceEnabledUpdateRequest(target, enabled),
            )
        }
        return nestedDeviceActionResult(
            "device_nested_set_enabled",
            channelId,
            target.channel,
            nestedChannel,
        ).apply {
            addProperty("nestedDeviceBankIndex", target.nestedDeviceBankIndex)
            addProperty("nestedDeviceName", target.expectedNestedDeviceName)
            addProperty("enabled", enabled)
        }
    }

    private fun duplicateNestedDevice(params: JsonObject): JsonObject {
        if (deviceCommandTarget(params) == PopupBrowserTarget.MASTER) {
            return duplicateMasterNestedDevice(params)
        }
        val target = nestedDeviceAddressRequest(params)
        val nestedChannel = validateNestedDeviceAddress(readyProjectSnapshot(), target)
        val channelId = runProjectValue { projectCommands.duplicateDeviceNestedDevice(target) }
        return nestedDeviceActionResult(
            "device_nested_duplicate",
            channelId,
            target.channel,
            nestedChannel,
        ).apply {
            addProperty("sourceNestedDeviceBankIndex", target.nestedDeviceBankIndex)
            addProperty("sourceNestedDeviceName", target.expectedNestedDeviceName)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun moveNestedDevice(params: JsonObject): JsonObject {
        if (deviceCommandTarget(params) == PopupBrowserTarget.MASTER) {
            return moveMasterNestedDevice(params)
        }
        val channel = nestedChannelAddressRequest(params)
        val sourceIndex = params.requiredInteger("sourceNestedDeviceBankIndex")
        val destinationIndex = params.requiredInteger("destinationNestedDeviceBankIndex")
        requireInRange(sourceIndex, 0, NESTED_DEVICE_CAPACITY - 1, "sourceNestedDeviceBankIndex")
        requireInRange(destinationIndex, 0, NESTED_DEVICE_CAPACITY - 1, "destinationNestedDeviceBankIndex")
        if (sourceIndex == destinationIndex) {
            throw InvalidParamsException("Source and destination nested device indices must differ")
        }
        val sourceName = params.requiredNonBlankString("expectedSourceNestedDeviceName")
        val sourcePreset = params.requiredString("expectedSourceNestedPresetName")
        val destinationName = params.requiredNonBlankString("expectedDestinationNestedDeviceName")
        val destinationPreset = params.requiredString("expectedDestinationNestedPresetName")
        listOf(sourceName, sourcePreset, destinationName, destinationPreset).forEach {
            requireMaxLength(it, MAX_OBJECT_NAME_LENGTH, "nested device name or preset")
        }
        val placement = when (params.requiredString("placement").lowercase()) {
            "before" -> DeviceMovePlacement.BEFORE
            "after" -> DeviceMovePlacement.AFTER
            else -> throw InvalidParamsException("placement must be before or after")
        }
        val source = DeviceNestedDeviceAddressRequest(channel, sourceIndex, sourceName, sourcePreset)
        val destination = DeviceNestedDeviceAddressRequest(
            channel,
            destinationIndex,
            destinationName,
            destinationPreset,
        )
        val snapshot = readyProjectSnapshot()
        val nestedChannel = validateNestedDeviceAddress(snapshot, source)
        validateNestedDeviceAddress(snapshot, destination)
        val request = DeviceNestedDeviceMoveRequest(
            channel,
            sourceIndex,
            sourceName,
            sourcePreset,
            destinationIndex,
            destinationName,
            destinationPreset,
            placement,
        )
        val channelId = runProjectValue { projectCommands.moveDeviceNestedDevice(request) }
        return nestedDeviceActionResult("device_nested_move", channelId, channel, nestedChannel).apply {
            addProperty("sourceNestedDeviceBankIndex", sourceIndex)
            addProperty("destinationNestedDeviceBankIndex", destinationIndex)
            addProperty("placement", placement.name.lowercase())
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun deleteNestedDevice(params: JsonObject): JsonObject {
        if (deviceCommandTarget(params) == PopupBrowserTarget.MASTER) {
            return deleteMasterNestedDevice(params)
        }
        val target = nestedDeviceAddressRequest(params)
        if (!params.requiredBoolean("confirmDelete")) {
            throw InvalidParamsException("confirmDelete must be true to delete a nested device")
        }
        val nestedChannel = validateNestedDeviceAddress(readyProjectSnapshot(), target)
        runProjectAction("device_nested_delete") { projectCommands.deleteDeviceNestedDevice(target) }
        return nestedDeviceActionResult(
            "device_nested_delete",
            target.channel.expectedChannelId,
            target.channel,
            nestedChannel,
        ).apply {
            addProperty("nestedDeviceBankIndex", target.nestedDeviceBankIndex)
            addProperty("nestedDeviceName", target.expectedNestedDeviceName)
            addProperty("deleted", true)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun setMasterDeviceNestedBankPage(params: JsonObject): JsonObject {
        val target = masterDeviceAddressRequest(params)
        val startIndex = params.requiredInteger("startIndex")
        requireInRange(startIndex, 0, MAX_NESTED_CHANNEL_INDEX, "startIndex")
        val kind = requiredNestedBankKind(params)
        val master = readyMasterSnapshot(target.expectedMasterChannelId)
        val device = validateMasterDeviceAddress(master, target)
        readyMasterDeviceFocus(master, target)
        val bank = when (kind) {
            DeviceNestedBankKind.LAYERS -> {
                if (!device.hasLayers) {
                    throw InvalidStateException("Master device ${target.deviceIndex} does not expose layers")
                }
                master.deviceParameterFocus.layers
            }
            DeviceNestedBankKind.DRUM_PADS -> {
                if (!device.hasDrumPads) {
                    throw InvalidStateException("Master device ${target.deviceIndex} does not expose drum pads")
                }
                master.deviceParameterFocus.drumPads
            }
        }
        if (!bank.initialized || !bank.ready) {
            throw InvalidStateException(
                "Master nested device bank is not ready; focus the device and refresh get_master first",
            )
        }
        if (startIndex >= bank.channelCount) {
            throw InvalidStateException(
                "Master nested bank startIndex $startIndex is outside current channelCount ${bank.channelCount}",
            )
        }
        val channelId = runProjectValue {
            masterDeviceCommands.setNestedBankPage(MasterDeviceNestedBankPageRequest(target, kind, startIndex))
        }
        return actionResult("device_set_nested_bank_page").apply {
            addProperty("target", "master")
            addProperty("channelId", channelId)
            addProperty("deviceIndex", target.deviceIndex)
            addProperty("kind", kind.name.lowercase())
            addProperty("requestedStartIndex", startIndex)
            addProperty("nestedBankRefreshPending", true)
        }
    }

    private fun setMasterDeviceNestedDevicePage(params: JsonObject): JsonObject {
        val channel = masterNestedChannelAddressRequest(params)
        val startIndex = params.requiredInteger("startIndex")
        requireInRange(startIndex, 0, MAX_NESTED_DEVICE_INDEX, "startIndex")
        val nestedChannel = validateMasterNestedChannelAddress(
            readyMasterSnapshot(channel.target.expectedMasterChannelId),
            channel,
        )
        if (startIndex >= nestedChannel.deviceCount) {
            throw InvalidStateException(
                "Master nested device startIndex $startIndex is outside current deviceCount " +
                    nestedChannel.deviceCount,
            )
        }
        val channelId = runProjectValue {
            masterDeviceCommands.setNestedDevicePage(MasterDeviceNestedDevicePageRequest(channel, startIndex))
        }
        return masterNestedDeviceActionResult(
            "device_set_nested_device_page",
            channelId,
            channel,
            nestedChannel,
        ).apply {
            addProperty("requestedStartIndex", startIndex)
            addProperty("nestedDeviceRefreshPending", true)
        }
    }

    private fun setMasterDeviceNestedChannelMixer(params: JsonObject): JsonObject {
        val channel = masterNestedChannelAddressRequest(params)
        val volumeNormalized = params.optionalFiniteNumber("volumeNormalized")
        val panNormalized = params.optionalFiniteNumber("panNormalized")
        val muted = params.optionalBoolean("muted")
        val soloed = params.optionalBoolean("soloed")
        val activated = params.optionalBoolean("activated")
        volumeNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "volumeNormalized") }
        panNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "panNormalized") }
        val modifiedFields = buildList {
            if (volumeNormalized != null) add("volumeNormalized")
            if (panNormalized != null) add("panNormalized")
            if (muted != null) add("muted")
            if (soloed != null) add("soloed")
            if (activated != null) add("activated")
        }
        if (modifiedFields.isEmpty()) {
            throw InvalidParamsException("At least one nested channel mixer field must be provided")
        }
        validateMasterNestedChannelAddress(
            readyMasterSnapshot(channel.target.expectedMasterChannelId),
            channel,
        )
        val result = runProjectValue {
            masterDeviceCommands.setNestedChannelMixer(
                MasterDeviceNestedChannelMixerUpdateRequest(
                    channel,
                    volumeNormalized,
                    panNormalized,
                    muted,
                    soloed,
                    activated,
                ),
            )
        }
        return actionResult("device_set_nested_channel_mixer").apply {
            addProperty("target", "master")
            addProperty("channelId", result.channelId)
            addProperty("deviceIndex", channel.target.deviceIndex)
            addProperty("kind", channel.kind.name.lowercase())
            addProperty("nestedChannelBankIndex", channel.nestedChannelBankIndex)
            addProperty("nestedChannelId", result.nestedChannelId)
            addProperty("nestedChannelName", result.nestedChannelName)
            add("modifiedFields", gson.toJsonTree(modifiedFields))
            add("changes", JsonObject().apply {
                volumeNormalized?.let { addProperty("volumeNormalized", it) }
                panNormalized?.let { addProperty("panNormalized", it) }
                muted?.let { addProperty("muted", it) }
                soloed?.let { addProperty("soloed", it) }
                activated?.let { addProperty("activated", it) }
            })
        }
    }

    private fun insertMasterNestedDevice(params: JsonObject): JsonObject {
        val channel = masterNestedChannelAddressRequest(params)
        val provider = requiredDeviceProvider(params)
        val suppliedId = params.requiredNonBlankString("deviceId")
        requireMaxLength(suppliedId, MAX_DEVICE_ID_LENGTH, "deviceId")
        val deviceId = normalizeDeviceId(provider, suppliedId)
        val location = parseDeviceInsertionLocation(params.requiredString("location"))
        val nestedChannel = validateMasterNestedChannelAddress(
            readyMasterSnapshot(channel.target.expectedMasterChannelId),
            channel,
        )
        val channelId = runProjectValue {
            masterDeviceCommands.insertNestedDevice(
                MasterDeviceNestedDeviceInsertRequest(channel, provider, deviceId, location),
            )
        }
        return masterNestedDeviceActionResult("device_nested_insert", channelId, channel, nestedChannel).apply {
            addProperty("provider", provider.name.lowercase())
            addProperty("deviceId", deviceId)
            addProperty("location", location.name.lowercase())
            addProperty("observedNestedDeviceCountBefore", nestedChannel.deviceCount)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
        }
    }

    private fun replaceMasterNestedDevice(params: JsonObject): JsonObject {
        val target = masterNestedDeviceAddressRequest(params)
        if (!params.requiredBoolean("confirmReplace")) {
            throw InvalidParamsException("confirmReplace must be true")
        }
        val provider = requiredDeviceProvider(params)
        val suppliedId = params.requiredNonBlankString("deviceId")
        requireMaxLength(suppliedId, MAX_DEVICE_ID_LENGTH, "deviceId")
        val deviceId = normalizeDeviceId(provider, suppliedId)
        val nestedChannel = validateMasterNestedDeviceAddress(
            readyMasterSnapshot(target.channel.target.expectedMasterChannelId),
            target,
        )
        val channelId = runProjectValue {
            masterDeviceCommands.replaceNestedDevice(
                MasterDeviceNestedDeviceReplaceRequest(target, provider, deviceId),
            )
        }
        return masterNestedDeviceActionResult(
            "device_nested_replace",
            channelId,
            target.channel,
            nestedChannel,
        ).apply {
            addProperty("nestedDeviceBankIndex", target.nestedDeviceBankIndex)
            addProperty("replacedNestedDeviceName", target.expectedNestedDeviceName)
            addProperty("provider", provider.name.lowercase())
            addProperty("deviceId", deviceId)
            addProperty("inventoryRefreshPending", true)
            addProperty("verificationRequired", true)
        }
    }

    private fun setMasterNestedDeviceEnabled(params: JsonObject): JsonObject {
        val target = masterNestedDeviceAddressRequest(params)
        val enabled = params.requiredBoolean("enabled")
        val nestedChannel = validateMasterNestedDeviceAddress(
            readyMasterSnapshot(target.channel.target.expectedMasterChannelId),
            target,
        )
        val channelId = runProjectValue {
            masterDeviceCommands.setNestedDeviceEnabled(
                MasterDeviceNestedDeviceEnabledUpdateRequest(target, enabled),
            )
        }
        return masterNestedDeviceActionResult(
            "device_nested_set_enabled",
            channelId,
            target.channel,
            nestedChannel,
        ).apply {
            addProperty("nestedDeviceBankIndex", target.nestedDeviceBankIndex)
            addProperty("nestedDeviceName", target.expectedNestedDeviceName)
            addProperty("enabled", enabled)
        }
    }

    private fun duplicateMasterNestedDevice(params: JsonObject): JsonObject {
        val target = masterNestedDeviceAddressRequest(params)
        val nestedChannel = validateMasterNestedDeviceAddress(
            readyMasterSnapshot(target.channel.target.expectedMasterChannelId),
            target,
        )
        val channelId = runProjectValue { masterDeviceCommands.duplicateNestedDevice(target) }
        return masterNestedDeviceActionResult(
            "device_nested_duplicate",
            channelId,
            target.channel,
            nestedChannel,
        ).apply {
            addProperty("sourceNestedDeviceBankIndex", target.nestedDeviceBankIndex)
            addProperty("sourceNestedDeviceName", target.expectedNestedDeviceName)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun moveMasterNestedDevice(params: JsonObject): JsonObject {
        val channel = masterNestedChannelAddressRequest(params)
        val sourceIndex = params.requiredInteger("sourceNestedDeviceBankIndex")
        val destinationIndex = params.requiredInteger("destinationNestedDeviceBankIndex")
        requireInRange(sourceIndex, 0, NESTED_DEVICE_CAPACITY - 1, "sourceNestedDeviceBankIndex")
        requireInRange(destinationIndex, 0, NESTED_DEVICE_CAPACITY - 1, "destinationNestedDeviceBankIndex")
        if (sourceIndex == destinationIndex) {
            throw InvalidParamsException("Source and destination nested device indices must differ")
        }
        val sourceName = params.requiredNonBlankString("expectedSourceNestedDeviceName")
        val sourcePreset = params.requiredString("expectedSourceNestedPresetName")
        val destinationName = params.requiredNonBlankString("expectedDestinationNestedDeviceName")
        val destinationPreset = params.requiredString("expectedDestinationNestedPresetName")
        listOf(sourceName, sourcePreset, destinationName, destinationPreset).forEach {
            requireMaxLength(it, MAX_OBJECT_NAME_LENGTH, "nested device name or preset")
        }
        val placement = parseDeviceMovePlacement(params.requiredString("placement"))
        val source = MasterDeviceNestedDeviceAddressRequest(channel, sourceIndex, sourceName, sourcePreset)
        val destination = MasterDeviceNestedDeviceAddressRequest(
            channel,
            destinationIndex,
            destinationName,
            destinationPreset,
        )
        val master = readyMasterSnapshot(channel.target.expectedMasterChannelId)
        val nestedChannel = validateMasterNestedDeviceAddress(master, source)
        validateMasterNestedDeviceAddress(master, destination)
        val request = MasterDeviceNestedDeviceMoveRequest(
            channel,
            sourceIndex,
            sourceName,
            sourcePreset,
            destinationIndex,
            destinationName,
            destinationPreset,
            placement,
        )
        val channelId = runProjectValue { masterDeviceCommands.moveNestedDevice(request) }
        return masterNestedDeviceActionResult("device_nested_move", channelId, channel, nestedChannel).apply {
            addProperty("sourceNestedDeviceBankIndex", sourceIndex)
            addProperty("destinationNestedDeviceBankIndex", destinationIndex)
            addProperty("placement", placement.name.lowercase())
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun deleteMasterNestedDevice(params: JsonObject): JsonObject {
        val target = masterNestedDeviceAddressRequest(params)
        if (!params.requiredBoolean("confirmDelete")) {
            throw InvalidParamsException("confirmDelete must be true to delete a nested device")
        }
        val nestedChannel = validateMasterNestedDeviceAddress(
            readyMasterSnapshot(target.channel.target.expectedMasterChannelId),
            target,
        )
        runProjectAction("device_nested_delete") { masterDeviceCommands.deleteNestedDevice(target) }
        return masterNestedDeviceActionResult(
            "device_nested_delete",
            target.channel.target.expectedMasterChannelId,
            target.channel,
            nestedChannel,
        ).apply {
            addProperty("nestedDeviceBankIndex", target.nestedDeviceBankIndex)
            addProperty("nestedDeviceName", target.expectedNestedDeviceName)
            addProperty("deleted", true)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun masterNestedChannelAddressRequest(params: JsonObject): MasterDeviceNestedChannelAddressRequest {
        val target = masterDeviceAddressRequest(params)
        val nestedChannelBankIndex = params.requiredInteger("nestedChannelBankIndex")
        requireInRange(nestedChannelBankIndex, 0, NESTED_CHANNEL_CAPACITY - 1, "nestedChannelBankIndex")
        val expectedNestedChannelId = params.requiredNonBlankString("expectedNestedChannelId")
        val expectedNestedChannelName = params.requiredString("expectedNestedChannelName")
        requireMaxLength(expectedNestedChannelId, MAX_DEVICE_ID_LENGTH, "expectedNestedChannelId")
        requireMaxLength(expectedNestedChannelName, MAX_OBJECT_NAME_LENGTH, "expectedNestedChannelName")
        return MasterDeviceNestedChannelAddressRequest(
            target,
            requiredNestedBankKind(params),
            nestedChannelBankIndex,
            expectedNestedChannelId,
            expectedNestedChannelName,
        )
    }

    private fun masterNestedDeviceAddressRequest(params: JsonObject): MasterDeviceNestedDeviceAddressRequest {
        val channel = masterNestedChannelAddressRequest(params)
        val nestedDeviceBankIndex = params.requiredInteger("nestedDeviceBankIndex")
        requireInRange(nestedDeviceBankIndex, 0, NESTED_DEVICE_CAPACITY - 1, "nestedDeviceBankIndex")
        val expectedNestedDeviceName = params.requiredNonBlankString("expectedNestedDeviceName")
        val expectedNestedPresetName = params.requiredString("expectedNestedPresetName")
        requireMaxLength(expectedNestedDeviceName, MAX_OBJECT_NAME_LENGTH, "expectedNestedDeviceName")
        requireMaxLength(expectedNestedPresetName, MAX_OBJECT_NAME_LENGTH, "expectedNestedPresetName")
        return MasterDeviceNestedDeviceAddressRequest(
            channel,
            nestedDeviceBankIndex,
            expectedNestedDeviceName,
            expectedNestedPresetName,
        )
    }

    private fun requiredNestedBankKind(params: JsonObject): DeviceNestedBankKind =
        when (params.requiredString("kind").lowercase()) {
            "layers" -> DeviceNestedBankKind.LAYERS
            "drum_pads" -> DeviceNestedBankKind.DRUM_PADS
            else -> throw InvalidParamsException("kind must be layers or drum_pads")
        }

    private fun validateMasterNestedChannelAddress(
        master: MasterTrackSnapshot,
        request: MasterDeviceNestedChannelAddressRequest,
    ): ProjectNestedChannelSnapshot {
        val device = validateMasterDeviceAddress(master, request.target)
        readyMasterDeviceFocus(master, request.target)
        val bank = when (request.kind) {
            DeviceNestedBankKind.LAYERS -> {
                if (!device.hasLayers) {
                    throw InvalidStateException("Master device ${request.target.deviceIndex} does not expose layers")
                }
                master.deviceParameterFocus.layers
            }
            DeviceNestedBankKind.DRUM_PADS -> {
                if (!device.hasDrumPads) {
                    throw InvalidStateException("Master device ${request.target.deviceIndex} does not expose drum pads")
                }
                master.deviceParameterFocus.drumPads
            }
        }
        if (!bank.initialized || !bank.ready) throw InvalidStateException("Master nested device bank is not ready")
        val channel = bank.channels.firstOrNull {
            it.observedBankIndex == request.nestedChannelBankIndex
        } ?: throw InvalidStateException(
            "Master nested channel ${request.nestedChannelBankIndex} is not available in the current bank page",
        )
        if (channel.channelId != request.expectedNestedChannelId) {
            throw InvalidStateException(
                "Master nested channel ${request.nestedChannelBankIndex} ID mismatch: expected " +
                    "'${request.expectedNestedChannelId}' but found '${channel.channelId}'",
            )
        }
        if (channel.name != request.expectedNestedChannelName) {
            throw InvalidStateException(
                "Master nested channel ${request.nestedChannelBankIndex} name mismatch: expected " +
                    "'${request.expectedNestedChannelName}' but found '${channel.name}'",
            )
        }
        return channel
    }

    private fun validateMasterNestedDeviceAddress(
        master: MasterTrackSnapshot,
        request: MasterDeviceNestedDeviceAddressRequest,
    ): ProjectNestedChannelSnapshot {
        val channel = validateMasterNestedChannelAddress(master, request.channel)
        val device = channel.devices.firstOrNull { it.index == request.nestedDeviceBankIndex }
            ?: throw InvalidStateException(
                "Master nested device ${request.nestedDeviceBankIndex} is not available in the current device page",
            )
        if (device.name != request.expectedNestedDeviceName) {
            throw InvalidStateException(
                "Master nested device ${request.nestedDeviceBankIndex} name mismatch: expected " +
                    "'${request.expectedNestedDeviceName}' but found '${device.name}'",
            )
        }
        if (device.presetName != request.expectedNestedPresetName) {
            throw InvalidStateException(
                "Master nested device ${request.nestedDeviceBankIndex} preset mismatch: expected " +
                    "'${request.expectedNestedPresetName}' but found '${device.presetName}'",
            )
        }
        return channel
    }

    private fun masterNestedDeviceActionResult(
        action: String,
        channelId: String,
        address: MasterDeviceNestedChannelAddressRequest,
        nestedChannel: ProjectNestedChannelSnapshot,
    ) = actionResult(action).apply {
        addProperty("target", "master")
        addProperty("channelId", channelId)
        addProperty("deviceIndex", address.target.deviceIndex)
        addProperty("kind", address.kind.name.lowercase())
        addProperty("nestedChannelBankIndex", address.nestedChannelBankIndex)
        addProperty("nestedChannelId", nestedChannel.channelId)
        addProperty("nestedChannelName", nestedChannel.name)
    }

    private fun nestedChannelAddressRequest(params: JsonObject): DeviceNestedChannelAddressRequest {
        val trackIndex = params.requiredInteger("trackIndex")
        val deviceIndex = params.requiredInteger("deviceIndex")
        val nestedChannelBankIndex = params.requiredInteger("nestedChannelBankIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "deviceIndex")
        requireInRange(nestedChannelBankIndex, 0, NESTED_CHANNEL_CAPACITY - 1, "nestedChannelBankIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedDeviceName = params.requiredNonBlankString("expectedDeviceName")
        val expectedPresetName = params.requiredString("expectedPresetName")
        val expectedNestedChannelId = params.requiredNonBlankString("expectedNestedChannelId")
        val expectedNestedChannelName = params.requiredString("expectedNestedChannelName")
        requireMaxLength(expectedPresetName, MAX_OBJECT_NAME_LENGTH, "expectedPresetName")
        requireMaxLength(expectedNestedChannelId, MAX_DEVICE_ID_LENGTH, "expectedNestedChannelId")
        requireMaxLength(expectedNestedChannelName, MAX_OBJECT_NAME_LENGTH, "expectedNestedChannelName")
        val kind = when (params.requiredString("kind").lowercase()) {
            "layers" -> DeviceNestedBankKind.LAYERS
            "drum_pads" -> DeviceNestedBankKind.DRUM_PADS
            else -> throw InvalidParamsException("kind must be layers or drum_pads")
        }
        return DeviceNestedChannelAddressRequest(
            trackIndex,
            expectedChannelId,
            deviceIndex,
            expectedDeviceName,
            expectedPresetName,
            kind,
            nestedChannelBankIndex,
            expectedNestedChannelId,
            expectedNestedChannelName,
        )
    }

    private fun nestedDeviceAddressRequest(params: JsonObject): DeviceNestedDeviceAddressRequest {
        val channel = nestedChannelAddressRequest(params)
        val nestedDeviceBankIndex = params.requiredInteger("nestedDeviceBankIndex")
        requireInRange(nestedDeviceBankIndex, 0, NESTED_DEVICE_CAPACITY - 1, "nestedDeviceBankIndex")
        val expectedNestedDeviceName = params.requiredNonBlankString("expectedNestedDeviceName")
        val expectedNestedPresetName = params.requiredString("expectedNestedPresetName")
        requireMaxLength(expectedNestedDeviceName, MAX_OBJECT_NAME_LENGTH, "expectedNestedDeviceName")
        requireMaxLength(expectedNestedPresetName, MAX_OBJECT_NAME_LENGTH, "expectedNestedPresetName")
        return DeviceNestedDeviceAddressRequest(
            channel,
            nestedDeviceBankIndex,
            expectedNestedDeviceName,
            expectedNestedPresetName,
        )
    }

    private fun nestedDeviceParameterAddressRequest(params: JsonObject): NestedDeviceParameterAddressRequest =
        when (val target = deviceCommandTarget(params)) {
            PopupBrowserTarget.TRACK -> {
                val request = nestedDeviceAddressRequest(params)
                NestedDeviceParameterAddressRequest(
                    target = target,
                    trackIndex = request.channel.trackIndex,
                    expectedChannelId = request.channel.expectedChannelId,
                    parentDeviceIndex = request.channel.deviceIndex,
                    expectedParentDeviceName = request.channel.expectedDeviceName,
                    expectedParentPresetName = request.channel.expectedPresetName,
                    kind = request.channel.kind,
                    nestedChannelBankIndex = request.channel.nestedChannelBankIndex,
                    expectedNestedChannelId = request.channel.expectedNestedChannelId,
                    expectedNestedChannelName = request.channel.expectedNestedChannelName,
                    nestedDeviceBankIndex = request.nestedDeviceBankIndex,
                    expectedNestedDeviceName = request.expectedNestedDeviceName,
                    expectedNestedPresetName = request.expectedNestedPresetName,
                )
            }
            PopupBrowserTarget.MASTER -> {
                val request = masterNestedDeviceAddressRequest(params)
                NestedDeviceParameterAddressRequest(
                    target = target,
                    trackIndex = null,
                    expectedChannelId = request.channel.target.expectedMasterChannelId,
                    parentDeviceIndex = request.channel.target.deviceIndex,
                    expectedParentDeviceName = request.channel.target.expectedDeviceName,
                    expectedParentPresetName = request.channel.target.expectedPresetName,
                    kind = request.channel.kind,
                    nestedChannelBankIndex = request.channel.nestedChannelBankIndex,
                    expectedNestedChannelId = request.channel.expectedNestedChannelId,
                    expectedNestedChannelName = request.channel.expectedNestedChannelName,
                    nestedDeviceBankIndex = request.nestedDeviceBankIndex,
                    expectedNestedDeviceName = request.expectedNestedDeviceName,
                    expectedNestedPresetName = request.expectedNestedPresetName,
                )
            }
        }

    private fun nestedDeviceCrossChainTransferRequest(params: JsonObject):
        NestedDeviceCrossChainTransferRequest {
        val source = nestedDeviceParameterAddressRequest(params)
        val destinationKind = when (params.requiredString("destinationKind").lowercase()) {
            "layers" -> DeviceNestedBankKind.LAYERS
            "drum_pads" -> DeviceNestedBankKind.DRUM_PADS
            else -> throw InvalidParamsException("destinationKind must be layers or drum_pads")
        }
        val destinationIndex = params.requiredInteger("destinationNestedChannelBankIndex")
        requireInRange(
            destinationIndex,
            0,
            NESTED_CHANNEL_CAPACITY - 1,
            "destinationNestedChannelBankIndex",
        )
        val destinationChannelId = params.requiredNonBlankString("expectedDestinationNestedChannelId")
        val destinationChannelName = params.requiredString("expectedDestinationNestedChannelName")
        requireMaxLength(
            destinationChannelId,
            MAX_DEVICE_ID_LENGTH,
            "expectedDestinationNestedChannelId",
        )
        requireMaxLength(
            destinationChannelName,
            MAX_OBJECT_NAME_LENGTH,
            "expectedDestinationNestedChannelName",
        )
        val location = when (params.requiredString("location").lowercase()) {
            "start" -> DeviceInsertionLocation.START
            "end" -> DeviceInsertionLocation.END
            else -> throw InvalidParamsException("location must be start or end")
        }
        return NestedDeviceCrossChainTransferRequest(
            source,
            destinationKind,
            destinationIndex,
            destinationChannelId,
            destinationChannelName,
            location,
        )
    }

    private fun validateNestedParameterAddress(
        snapshot: ProjectSnapshot,
        address: NestedDeviceParameterAddressRequest,
    ): ProjectNestedChannelSnapshot = when (address.target) {
        PopupBrowserTarget.TRACK -> validateNestedDeviceAddress(
            snapshot,
            DeviceNestedDeviceAddressRequest(
                DeviceNestedChannelAddressRequest(
                    checkNotNull(address.trackIndex),
                    address.expectedChannelId,
                    address.parentDeviceIndex,
                    address.expectedParentDeviceName,
                    address.expectedParentPresetName,
                    address.kind,
                    address.nestedChannelBankIndex,
                    address.expectedNestedChannelId,
                    address.expectedNestedChannelName,
                ),
                address.nestedDeviceBankIndex,
                address.expectedNestedDeviceName,
                address.expectedNestedPresetName,
            ),
        )
        PopupBrowserTarget.MASTER -> validateMasterNestedDeviceAddress(
            snapshot.master,
            MasterDeviceNestedDeviceAddressRequest(
                MasterDeviceNestedChannelAddressRequest(
                    MasterDeviceAddressRequest(
                        address.expectedChannelId,
                        address.parentDeviceIndex,
                        address.expectedParentDeviceName,
                        address.expectedParentPresetName,
                    ),
                    address.kind,
                    address.nestedChannelBankIndex,
                    address.expectedNestedChannelId,
                    address.expectedNestedChannelName,
                ),
                address.nestedDeviceBankIndex,
                address.expectedNestedDeviceName,
                address.expectedNestedPresetName,
            ),
        )
    }

    private fun validateNestedTransferDestination(
        snapshot: ProjectSnapshot,
        request: NestedDeviceCrossChainTransferRequest,
    ): ProjectNestedChannelSnapshot = when (request.source.target) {
        PopupBrowserTarget.TRACK -> validateNestedChannelAddress(
            snapshot,
            DeviceNestedChannelAddressRequest(
                checkNotNull(request.source.trackIndex),
                request.source.expectedChannelId,
                request.source.parentDeviceIndex,
                request.source.expectedParentDeviceName,
                request.source.expectedParentPresetName,
                request.destinationKind,
                request.destinationNestedChannelBankIndex,
                request.expectedDestinationNestedChannelId,
                request.expectedDestinationNestedChannelName,
            ),
        )
        PopupBrowserTarget.MASTER -> validateMasterNestedChannelAddress(
            snapshot.master,
            MasterDeviceNestedChannelAddressRequest(
                MasterDeviceAddressRequest(
                    request.source.expectedChannelId,
                    request.source.parentDeviceIndex,
                    request.source.expectedParentDeviceName,
                    request.source.expectedParentPresetName,
                ),
                request.destinationKind,
                request.destinationNestedChannelBankIndex,
                request.expectedDestinationNestedChannelId,
                request.expectedDestinationNestedChannelName,
            ),
        )
    }

    private fun readyNestedParameterFocus(
        snapshot: ProjectSnapshot,
        address: NestedDeviceParameterAddressRequest,
    ): ProjectNestedDeviceParameterFocusSnapshot {
        val focus = when (address.target) {
            PopupBrowserTarget.TRACK -> observedTrack(snapshot, checkNotNull(address.trackIndex))
                .deviceParameterFocus
                .nestedDeviceParameterFocus
            PopupBrowserTarget.MASTER -> snapshot.master.deviceParameterFocus.nestedDeviceParameterFocus
        }
        if (!focus.ready) {
            throw InvalidStateException(
                "Nested device parameters are not ready; call device_nested_focus_parameters and refresh " +
                    "get_project",
            )
        }
        if (
            focus.requestedParentDeviceIndex != address.parentDeviceIndex ||
            focus.requestedKind != address.kind.name.lowercase() ||
            focus.requestedNestedChannelBankIndex != address.nestedChannelBankIndex ||
            focus.requestedNestedChannelId != address.expectedNestedChannelId ||
            focus.requestedNestedChannelName != address.expectedNestedChannelName ||
            focus.requestedNestedDeviceBankIndex != address.nestedDeviceBankIndex ||
            focus.cursorDeviceName != address.expectedNestedDeviceName ||
            focus.cursorDevicePresetName != address.expectedNestedPresetName
        ) {
            throw InvalidStateException("Nested device parameter focus no longer matches the guarded address")
        }
        return focus
    }

    private fun nestedParameterActionResult(
        action: String,
        channelId: String,
        address: NestedDeviceParameterAddressRequest,
        nestedChannel: ProjectNestedChannelSnapshot,
    ) = actionResult(action).apply {
        addProperty("target", address.target.name.lowercase())
        address.trackIndex?.let { addProperty("trackIndex", it) }
        addProperty("channelId", channelId)
        addProperty("deviceIndex", address.parentDeviceIndex)
        addProperty("kind", address.kind.name.lowercase())
        addProperty("nestedChannelBankIndex", address.nestedChannelBankIndex)
        addProperty("nestedChannelId", nestedChannel.channelId)
        addProperty("nestedChannelName", nestedChannel.name)
    }

    private fun nestedCrossChainTransferResult(
        action: String,
        channelId: String,
        request: NestedDeviceCrossChainTransferRequest,
        sourceChannel: ProjectNestedChannelSnapshot,
        destinationChannel: ProjectNestedChannelSnapshot,
    ) = actionResult(action).apply {
        addProperty("target", request.source.target.name.lowercase())
        request.source.trackIndex?.let { addProperty("trackIndex", it) }
        addProperty("channelId", channelId)
        addProperty("deviceIndex", request.source.parentDeviceIndex)
        addProperty("sourceKind", request.source.kind.name.lowercase())
        addProperty("sourceNestedChannelBankIndex", request.source.nestedChannelBankIndex)
        addProperty("sourceNestedChannelId", sourceChannel.channelId)
        addProperty("sourceNestedChannelName", sourceChannel.name)
        addProperty("sourceNestedDeviceBankIndex", request.source.nestedDeviceBankIndex)
        addProperty("sourceNestedDeviceName", request.source.expectedNestedDeviceName)
        addProperty("destinationKind", request.destinationKind.name.lowercase())
        addProperty("destinationNestedChannelBankIndex", request.destinationNestedChannelBankIndex)
        addProperty("destinationNestedChannelId", destinationChannel.channelId)
        addProperty("destinationNestedChannelName", destinationChannel.name)
        addProperty("location", request.location.name.lowercase())
    }

    private fun validateNestedChannelAddress(
        snapshot: ProjectSnapshot,
        request: DeviceNestedChannelAddressRequest,
    ): ProjectNestedChannelSnapshot {
        val track = observedTrack(snapshot, request.trackIndex)
        requireTrackIdentity(track, request.trackIndex, request.expectedChannelId)
        val device = requireDeviceIdentity(
            track,
            request.deviceIndex,
            request.expectedDeviceName,
            request.expectedPresetName,
        )
        readyDirectParameterFocus(
            track,
            request.deviceIndex,
            request.expectedDeviceName,
            request.expectedPresetName,
        )
        val bank = when (request.kind) {
            DeviceNestedBankKind.LAYERS -> {
                if (!device.hasLayers) throw InvalidStateException("Device ${request.deviceIndex} does not expose layers")
                track.deviceParameterFocus.layers
            }
            DeviceNestedBankKind.DRUM_PADS -> {
                if (!device.hasDrumPads) {
                    throw InvalidStateException("Device ${request.deviceIndex} does not expose drum pads")
                }
                track.deviceParameterFocus.drumPads
            }
        }
        if (!bank.initialized || !bank.ready) throw InvalidStateException("Nested device bank is not ready")
        val channel = bank.channels.firstOrNull {
            it.observedBankIndex == request.nestedChannelBankIndex
        } ?: throw InvalidStateException(
            "Nested channel ${request.nestedChannelBankIndex} is not available in the current bank page",
        )
        if (channel.channelId != request.expectedNestedChannelId) {
            throw InvalidStateException(
                "Nested channel ${request.nestedChannelBankIndex} ID mismatch: expected " +
                    "'${request.expectedNestedChannelId}' but found '${channel.channelId}'",
            )
        }
        if (channel.name != request.expectedNestedChannelName) {
            throw InvalidStateException(
                "Nested channel ${request.nestedChannelBankIndex} name mismatch: expected " +
                    "'${request.expectedNestedChannelName}' but found '${channel.name}'",
            )
        }
        return channel
    }

    private fun validateNestedDeviceAddress(
        snapshot: ProjectSnapshot,
        request: DeviceNestedDeviceAddressRequest,
    ): ProjectNestedChannelSnapshot {
        val channel = validateNestedChannelAddress(snapshot, request.channel)
        val device = channel.devices.firstOrNull { it.index == request.nestedDeviceBankIndex }
            ?: throw InvalidStateException(
                "Nested device ${request.nestedDeviceBankIndex} is not available in the current device page",
            )
        if (device.name != request.expectedNestedDeviceName) {
            throw InvalidStateException(
                "Nested device ${request.nestedDeviceBankIndex} name mismatch: expected " +
                    "'${request.expectedNestedDeviceName}' but found '${device.name}'",
            )
        }
        if (device.presetName != request.expectedNestedPresetName) {
            throw InvalidStateException(
                "Nested device ${request.nestedDeviceBankIndex} preset mismatch: expected " +
                    "'${request.expectedNestedPresetName}' but found '${device.presetName}'",
            )
        }
        return channel
    }

    private fun requiredDeviceProvider(params: JsonObject): DeviceProvider =
        when (params.requiredString("provider").lowercase()) {
            "bitwig" -> DeviceProvider.BITWIG
            "vst2" -> DeviceProvider.VST2
            "vst3" -> DeviceProvider.VST3
            "clap" -> DeviceProvider.CLAP
            else -> throw InvalidParamsException("provider must be bitwig, vst2, vst3, or clap")
        }

    private fun deviceCommandTarget(params: JsonObject): PopupBrowserTarget {
        val target = when (params.optionalString("target")?.lowercase() ?: "track") {
            "track" -> PopupBrowserTarget.TRACK
            "master" -> PopupBrowserTarget.MASTER
            else -> throw InvalidParamsException("target must be track or master")
        }
        when (target) {
            PopupBrowserTarget.TRACK -> if (params.has("expectedMasterChannelId")) {
                throw InvalidParamsException("expectedMasterChannelId is only valid when target=master")
            }
            PopupBrowserTarget.MASTER -> if (params.has("trackIndex") || params.has("expectedChannelId")) {
                throw InvalidParamsException("trackIndex and expectedChannelId are only valid when target=track")
            }
        }
        return target
    }

    private fun nestedDeviceActionResult(
        action: String,
        channelId: String,
        address: DeviceNestedChannelAddressRequest,
        nestedChannel: ProjectNestedChannelSnapshot,
    ) = actionResult(action).apply {
        addProperty("trackIndex", address.trackIndex)
        addProperty("channelId", channelId)
        addProperty("deviceIndex", address.deviceIndex)
        addProperty("kind", address.kind.name.lowercase())
        addProperty("nestedChannelBankIndex", address.nestedChannelBankIndex)
        addProperty("nestedChannelId", nestedChannel.channelId)
        addProperty("nestedChannelName", nestedChannel.name)
    }

    private fun openPopupBrowser(params: JsonObject): JsonObject {
        val context = popupBrowserContext(params)
        val snapshot = readyProjectSnapshot()
        validatePopupBrowserContextAddress(snapshot, context)
        if (snapshot.popupBrowser.exists || snapshot.popupBrowser.openRequestPending) {
            throw InvalidStateException("A popup browser session is already open or pending")
        }
        val channelId = runProjectValue { projectCommands.openPopupBrowser(context) }
        return actionResult("popup_browser_open").apply {
            addProperty("target", context.target.name.lowercase())
            context.trackIndex?.let { addProperty("trackIndex", it) }
            addProperty("channelId", channelId)
            addProperty("operation", context.operation.name.lowercase())
            context.deviceIndex?.let { addProperty("deviceIndex", it) }
            context.sceneIndex?.let { addProperty("sceneIndex", it) }
            context.expectedSceneName?.let { addProperty("sceneName", it) }
            addProperty("browserRefreshPending", true)
            addProperty("changesBitwigUi", true)
        }
    }

    private fun setPopupBrowserContentType(params: JsonObject): JsonObject {
        val context = popupBrowserContext(params)
        val contentTypeIndex = params.requiredInteger("contentTypeIndex")
        requireInRange(contentTypeIndex, 0, MAX_POPUP_BROWSER_CONTENT_TYPE_INDEX, "contentTypeIndex")
        val expectedContentTypeName = params.requiredNonBlankString("expectedContentTypeName")
        requireMaxLength(expectedContentTypeName, MAX_OBJECT_NAME_LENGTH, "expectedContentTypeName")
        val browser = requirePopupBrowserContext(readyProjectSnapshot(), context)
        val actual = browser.contentTypeNames.getOrNull(contentTypeIndex)
        if (actual != expectedContentTypeName) {
            throw InvalidStateException(
                "Popup browser content type $contentTypeIndex mismatch: expected '$expectedContentTypeName' but found " +
                    "'$actual'",
            )
        }
        val channelId = runProjectValue {
            projectCommands.setPopupBrowserContentType(
                PopupBrowserContentTypeRequest(context, contentTypeIndex, expectedContentTypeName),
            )
        }
        return actionResult("popup_browser_set_content_type").apply {
            addProperty("channelId", channelId)
            addProperty("contentTypeIndex", contentTypeIndex)
            addProperty("contentTypeName", expectedContentTypeName)
            addProperty("browserRefreshPending", true)
            addProperty("changesBitwigUi", true)
        }
    }

    private fun setPopupBrowserFilter(params: JsonObject): JsonObject {
        val context = popupBrowserContext(params)
        val column = popupBrowserColumn(params.requiredString("column"), allowResults = false)
        val itemBankIndex = params.requiredInteger("itemBankIndex")
        requireInRange(itemBankIndex, -1, POPUP_BROWSER_FILTER_CAPACITY - 1, "itemBankIndex")
        val expectedItemName = params.requiredString("expectedItemName")
        requireMaxLength(expectedItemName, MAX_OBJECT_NAME_LENGTH, "expectedItemName")
        val browser = requirePopupBrowserContext(readyProjectSnapshot(), context)
        val columnSnapshot = browser.columns.firstOrNull { it.key == column.name.lowercase() }
            ?: throw InvalidStateException("Popup browser column ${column.name.lowercase()} is unavailable")
        if (!columnSnapshot.ready) throw InvalidStateException("Popup browser filter column is not ready")
        val item = if (itemBankIndex == -1) {
            columnSnapshot.wildcard
        } else {
            columnSnapshot.items.firstOrNull { it.observedBankIndex == itemBankIndex }
        } ?: throw InvalidStateException(
            "Popup browser ${column.name.lowercase()} item $itemBankIndex is unavailable",
        )
        if (item.name != expectedItemName) {
            throw InvalidStateException(
                "Popup browser ${column.name.lowercase()} item $itemBankIndex mismatch: expected " +
                    "'$expectedItemName' but found '${item.name}'",
            )
        }
        val channelId = runProjectValue {
            projectCommands.setPopupBrowserFilter(
                PopupBrowserFilterRequest(context, column, itemBankIndex, expectedItemName),
            )
        }
        return actionResult("popup_browser_set_filter").apply {
            addProperty("channelId", channelId)
            addProperty("column", column.name.lowercase())
            addProperty("itemBankIndex", itemBankIndex)
            addProperty("itemName", expectedItemName)
            addProperty("browserRefreshPending", true)
            addProperty("changesBitwigUi", true)
        }
    }

    private fun setPopupBrowserPage(params: JsonObject): JsonObject {
        val context = popupBrowserContext(params)
        val column = popupBrowserColumn(params.requiredString("column"), allowResults = true)
        val startIndex = params.requiredInteger("startIndex")
        requireInRange(startIndex, 0, MAX_POPUP_BROWSER_ITEM_INDEX, "startIndex")
        val browser = requirePopupBrowserContext(readyProjectSnapshot(), context)
        val columnSnapshot = if (column == PopupBrowserColumn.RESULTS) {
            browser.results
        } else {
            browser.columns.firstOrNull { it.key == column.name.lowercase() }
                ?: throw InvalidStateException("Popup browser column ${column.name.lowercase()} is unavailable")
        }
        if (!columnSnapshot.ready) throw InvalidStateException("Popup browser column is not ready")
        if (startIndex >= columnSnapshot.itemCount) {
            throw InvalidStateException(
                "Popup browser startIndex $startIndex is outside current itemCount ${columnSnapshot.itemCount}",
            )
        }
        val channelId = runProjectValue {
            projectCommands.setPopupBrowserPage(PopupBrowserPageRequest(context, column, startIndex))
        }
        return actionResult("popup_browser_set_page").apply {
            addProperty("channelId", channelId)
            addProperty("column", column.name.lowercase())
            addProperty("requestedStartIndex", startIndex)
            addProperty("browserRefreshPending", true)
            addProperty("changesBitwigUi", true)
        }
    }

    private fun setPopupBrowserResult(params: JsonObject): JsonObject {
        val context = popupBrowserContext(params)
        val resultBankIndex = params.requiredInteger("resultBankIndex")
        requireInRange(resultBankIndex, 0, POPUP_BROWSER_RESULT_CAPACITY - 1, "resultBankIndex")
        val expectedResultName = params.requiredNonBlankString("expectedResultName")
        requireMaxLength(expectedResultName, MAX_OBJECT_NAME_LENGTH, "expectedResultName")
        val browser = requirePopupBrowserContext(readyProjectSnapshot(), context)
        if (!browser.results.ready) throw InvalidStateException("Popup browser results are not ready")
        val result = browser.results.items.firstOrNull { it.observedBankIndex == resultBankIndex }
            ?: throw InvalidStateException("Popup browser result $resultBankIndex is unavailable")
        if (result.name != expectedResultName) {
            throw InvalidStateException(
                "Popup browser result $resultBankIndex mismatch: expected '$expectedResultName' but found " +
                    "'${result.name}'",
            )
        }
        val channelId = runProjectValue {
            projectCommands.setPopupBrowserResult(
                PopupBrowserResultRequest(context, resultBankIndex, expectedResultName),
            )
        }
        return actionResult("popup_browser_set_result").apply {
            addProperty("channelId", channelId)
            addProperty("resultBankIndex", resultBankIndex)
            addProperty("resultName", expectedResultName)
            addProperty("selectionRefreshPending", true)
            addProperty("changesBitwigUi", true)
        }
    }

    private fun setPopupBrowserAudition(params: JsonObject): JsonObject {
        val context = popupBrowserContext(params)
        val shouldAudition = params.requiredBoolean("shouldAudition")
        val browser = requirePopupBrowserContext(readyProjectSnapshot(), context)
        if (shouldAudition && !browser.canAudition) {
            throw InvalidStateException("Popup browser cannot audition the current content")
        }
        val channelId = runProjectValue {
            projectCommands.setPopupBrowserAudition(PopupBrowserAuditionRequest(context, shouldAudition))
        }
        return actionResult("popup_browser_set_audition").apply {
            addProperty("channelId", channelId)
            addProperty("shouldAudition", shouldAudition)
            addProperty("changesBitwigUi", true)
        }
    }

    private fun commitPopupBrowser(params: JsonObject): JsonObject {
        val context = popupBrowserContext(params)
        if (!params.requiredBoolean("confirmCommit")) {
            throw InvalidParamsException("confirmCommit must be true")
        }
        val resultBankIndex = params.requiredInteger("resultBankIndex")
        requireInRange(resultBankIndex, 0, POPUP_BROWSER_RESULT_CAPACITY - 1, "resultBankIndex")
        val expectedResultName = params.requiredNonBlankString("expectedResultName")
        requireMaxLength(expectedResultName, MAX_OBJECT_NAME_LENGTH, "expectedResultName")
        val browser = requirePopupBrowserContext(readyProjectSnapshot(), context)
        val result = browser.results.items.firstOrNull { it.observedBankIndex == resultBankIndex }
            ?: throw InvalidStateException("Popup browser result $resultBankIndex is unavailable")
        if (!result.selected || result.name != expectedResultName) {
            throw InvalidStateException(
                "Popup browser selected result $resultBankIndex no longer matches '$expectedResultName'",
            )
        }
        val channelId = runProjectValue {
            projectCommands.commitPopupBrowser(
                PopupBrowserCommitRequest(context, resultBankIndex, expectedResultName),
            )
        }
        return actionResult("popup_browser_commit").apply {
            addProperty("target", context.target.name.lowercase())
            context.trackIndex?.let { addProperty("trackIndex", it) }
            addProperty("channelId", channelId)
            addProperty("operation", context.operation.name.lowercase())
            addProperty("resultBankIndex", resultBankIndex)
            addProperty("resultName", expectedResultName)
            addProperty("inventoryRefreshPending", true)
            if (context.operation == PopupBrowserOperation.INSERT_CLIP) {
                addProperty("launcherClipRefreshPending", true)
            }
            addProperty("verificationRequired", true)
            addProperty("changesBitwigUi", true)
        }
    }

    private fun cancelPopupBrowser(params: JsonObject): JsonObject {
        val context = popupBrowserContext(params)
        requirePopupBrowserContext(readyProjectSnapshot(), context)
        val channelId = runProjectValue { projectCommands.cancelPopupBrowser(context) }
        return actionResult("popup_browser_cancel").apply {
            addProperty("target", context.target.name.lowercase())
            context.trackIndex?.let { addProperty("trackIndex", it) }
            addProperty("channelId", channelId)
            addProperty("operation", context.operation.name.lowercase())
            context.sceneIndex?.let { addProperty("sceneIndex", it) }
            addProperty("changesBitwigUi", true)
        }
    }

    private fun popupBrowserContext(params: JsonObject): PopupBrowserContextGuard {
        val target = when (params.optionalString("target")?.lowercase() ?: "track") {
            "track" -> PopupBrowserTarget.TRACK
            "master" -> PopupBrowserTarget.MASTER
            else -> throw InvalidParamsException("target must be track or master")
        }
        val operation = when (params.requiredString("operation").lowercase()) {
            "insert_start" -> PopupBrowserOperation.INSERT_START
            "insert_end" -> PopupBrowserOperation.INSERT_END
            "replace" -> PopupBrowserOperation.REPLACE
            "insert_clip" -> PopupBrowserOperation.INSERT_CLIP
            else -> throw InvalidParamsException(
                "operation must be insert_start, insert_end, replace, or insert_clip",
            )
        }
        if (operation == PopupBrowserOperation.INSERT_CLIP && target != PopupBrowserTarget.TRACK) {
            throw InvalidParamsException("insert_clip is only valid for target=track")
        }
        val trackIndex: Int?
        val expectedChannelId: String
        when (target) {
            PopupBrowserTarget.TRACK -> {
                trackIndex = params.requiredInteger("trackIndex")
                requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
                expectedChannelId = params.requiredNonBlankString("expectedChannelId")
                if (params.has("expectedMasterChannelId")) {
                    throw InvalidParamsException("expectedMasterChannelId is only valid when target=master")
                }
            }
            PopupBrowserTarget.MASTER -> {
                if (params.has("trackIndex") || params.has("expectedChannelId")) {
                    throw InvalidParamsException("trackIndex and expectedChannelId are only valid when target=track")
                }
                trackIndex = null
                expectedChannelId = params.requiredNonBlankString("expectedMasterChannelId")
            }
        }
        val deviceIndex = params.optionalInteger("deviceIndex")
        val expectedDeviceName = params.optionalNonBlankString("expectedDeviceName")
        val expectedPresetName = params.optionalString("expectedPresetName")
        val sceneIndex = params.optionalInteger("sceneIndex")
        val expectedSceneName = params.optionalNonBlankString("expectedSceneName")
        val expectedHasContent = params.optionalBoolean("expectedHasContent")
        if (operation == PopupBrowserOperation.REPLACE) {
            if (deviceIndex == null || expectedDeviceName == null || expectedPresetName == null) {
                throw InvalidParamsException(
                    "deviceIndex, expectedDeviceName, and expectedPresetName are required for replace",
                )
            }
            requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "deviceIndex")
            requireMaxLength(expectedPresetName, MAX_OBJECT_NAME_LENGTH, "expectedPresetName")
        } else if (deviceIndex != null || expectedDeviceName != null || expectedPresetName != null) {
            throw InvalidParamsException("Device guard fields are only valid for replace")
        }
        if (operation == PopupBrowserOperation.INSERT_CLIP) {
            if (sceneIndex == null || expectedSceneName == null || expectedHasContent == null) {
                throw InvalidParamsException(
                    "sceneIndex, expectedSceneName, and expectedHasContent are required for insert_clip",
                )
            }
            requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
            requireMaxLength(expectedSceneName, MAX_OBJECT_NAME_LENGTH, "expectedSceneName")
            if (expectedHasContent) {
                throw InvalidParamsException("expectedHasContent must be false for insert_clip")
            }
        } else if (sceneIndex != null || expectedSceneName != null || expectedHasContent != null) {
            throw InvalidParamsException("Launcher slot guard fields are only valid for insert_clip")
        }
        return PopupBrowserContextGuard(
            operation,
            trackIndex,
            expectedChannelId,
            deviceIndex,
            expectedDeviceName,
            expectedPresetName,
            target,
            sceneIndex,
            expectedSceneName,
            expectedHasContent,
        )
    }

    private fun popupBrowserColumn(value: String, allowResults: Boolean): PopupBrowserColumn {
        val column = when (value.lowercase()) {
            "smart_collection" -> PopupBrowserColumn.SMART_COLLECTION
            "location" -> PopupBrowserColumn.LOCATION
            "device" -> PopupBrowserColumn.DEVICE
            "category" -> PopupBrowserColumn.CATEGORY
            "tag" -> PopupBrowserColumn.TAG
            "device_type" -> PopupBrowserColumn.DEVICE_TYPE
            "file_type" -> PopupBrowserColumn.FILE_TYPE
            "creator" -> PopupBrowserColumn.CREATOR
            "results" -> PopupBrowserColumn.RESULTS
            else -> throw InvalidParamsException("Unknown popup browser column: $value")
        }
        if (!allowResults && column == PopupBrowserColumn.RESULTS) {
            throw InvalidParamsException("results is not a filter column")
        }
        return column
    }

    private fun validatePopupBrowserContextAddress(
        snapshot: ProjectSnapshot,
        context: PopupBrowserContextGuard,
    ) {
        when (context.target) {
            PopupBrowserTarget.TRACK -> {
                val trackIndex = checkNotNull(context.trackIndex)
                val track = observedTrack(snapshot, trackIndex)
                requireTrackIdentity(track, trackIndex, context.expectedChannelId)
                if (context.operation == PopupBrowserOperation.REPLACE) {
                    requireDeviceIdentity(
                        track,
                        checkNotNull(context.deviceIndex),
                        checkNotNull(context.expectedDeviceName),
                        checkNotNull(context.expectedPresetName),
                    )
                }
                if (context.operation == PopupBrowserOperation.INSERT_CLIP) {
                    val sceneIndex = checkNotNull(context.sceneIndex)
                    requireSceneIdentity(
                        observedScene(snapshot, sceneIndex),
                        checkNotNull(context.expectedSceneName),
                    )
                    val hasContent = track.launcherPatterns.any { it.sceneIndex == sceneIndex }
                    if (hasContent != context.expectedHasContent) {
                        throw InvalidStateException(
                            "Launcher slot $trackIndex:$sceneIndex content state mismatch: expected " +
                                "${context.expectedHasContent} but found $hasContent",
                        )
                    }
                }
            }
            PopupBrowserTarget.MASTER -> {
                if (context.operation == PopupBrowserOperation.INSERT_CLIP) {
                    throw InvalidStateException("insert_clip is not available on the Master track")
                }
                val master = readyMasterSnapshot(snapshot)
                if (master.channelId != context.expectedChannelId) {
                    throw InvalidStateException(
                        "Master channelId mismatch: expected ${context.expectedChannelId} but found ${master.channelId}",
                    )
                }
                if (context.operation == PopupBrowserOperation.REPLACE) {
                    validateMasterDeviceAddress(
                        master,
                        MasterDeviceAddressRequest(
                            context.expectedChannelId,
                            checkNotNull(context.deviceIndex),
                            checkNotNull(context.expectedDeviceName),
                            checkNotNull(context.expectedPresetName),
                        ),
                    )
                }
            }
        }
    }

    private fun requirePopupBrowserContext(
        snapshot: ProjectSnapshot,
        context: PopupBrowserContextGuard,
    ): PopupBrowserSnapshot {
        validatePopupBrowserContextAddress(snapshot, context)
        val browser = snapshot.popupBrowser
        if (!browser.exists || browser.openRequestPending) {
            throw InvalidStateException("Popup browser is not ready")
        }
        val actual = browser.context
            ?: throw InvalidStateException("Popup browser was not opened by AI Bridge")
        if (
            actual.operation != context.operation.name.lowercase() ||
            actual.target != context.target.name.lowercase() ||
            actual.trackIndex != context.trackIndex ||
            actual.channelId != context.expectedChannelId ||
            actual.deviceIndex != context.deviceIndex ||
            actual.deviceName != context.expectedDeviceName ||
            actual.presetName != context.expectedPresetName ||
            actual.sceneIndex != context.sceneIndex ||
            actual.sceneName != context.expectedSceneName ||
            actual.expectedHasContent != context.expectedHasContent
        ) {
            throw InvalidStateException("Popup browser context no longer matches the guarded request")
        }
        return browser
    }

    private fun readyDirectParameterFocus(
        track: ProjectTrackSnapshot,
        deviceIndex: Int,
        expectedDeviceName: String,
        expectedPresetName: String,
    ): ProjectDeviceParameterFocusSnapshot {
        val focus = track.deviceParameterFocus
        if (focus.requestedDeviceIndex != deviceIndex || !focus.cursorDeviceExists) {
            throw InvalidStateException(
                "Device cursor is not ready; call device_focus_parameters and refresh get_project",
            )
        }
        if (focus.cursorDeviceName != expectedDeviceName || focus.cursorDevicePresetName != expectedPresetName) {
            throw InvalidStateException("Device parameter cursor no longer matches the guarded device")
        }
        return focus
    }

    private fun requirePaired(first: Any?, second: Any?, firstName: String, secondName: String) {
        if ((first == null) != (second == null)) {
            throw InvalidParamsException("$firstName and $secondName must be provided together")
        }
    }

    private fun requireDeviceIdentity(
        track: ProjectTrackSnapshot,
        deviceIndex: Int,
        expectedDeviceName: String,
        expectedPresetName: String? = null,
    ): ProjectDeviceSnapshot {
        val device = track.devices.firstOrNull { it.index == deviceIndex }
            ?: throw InvalidStateException("Device $deviceIndex is not available on track ${track.index}")
        if (device.name != expectedDeviceName) {
            throw InvalidStateException(
                "Device $deviceIndex name mismatch: expected '$expectedDeviceName' but found '${device.name}'",
            )
        }
        if (expectedPresetName != null && device.presetName != expectedPresetName) {
            throw InvalidStateException(
                "Device $deviceIndex preset mismatch: expected '$expectedPresetName' but found " +
                    "'${device.presetName}'",
            )
        }
        return device
    }

    private fun setDeviceEnabled(params: JsonObject): JsonObject {
        val request = deviceAddressRequest(params)
        val enabled = params.requiredBoolean("enabled")
        validateDeviceAddress(readyProjectSnapshot(), request)
        val channelId = runProjectValue {
            projectCommands.setDeviceEnabled(DeviceEnabledUpdateRequest(request, enabled))
        }
        return actionResult("device_set_enabled").apply {
            addProperty("trackIndex", request.trackIndex)
            addProperty("channelId", channelId)
            addProperty("deviceIndex", request.deviceIndex)
            addProperty("deviceName", request.expectedDeviceName)
            addProperty("enabled", enabled)
        }
    }

    private fun setDeviceUi(params: JsonObject): JsonObject {
        val target = deviceAddressRequest(params)
        val windowOpen = params.optionalBoolean("windowOpen")
        val expanded = params.optionalBoolean("expanded")
        val macroSectionVisible = params.optionalBoolean("macroSectionVisible")
        val remoteControlsSectionVisible = params.optionalBoolean("remoteControlsSectionVisible")
        val parameterPageSectionVisible = params.optionalBoolean("parameterPageSectionVisible")
        if (
            windowOpen == null && expanded == null && macroSectionVisible == null &&
            remoteControlsSectionVisible == null && parameterPageSectionVisible == null
        ) {
            throw InvalidParamsException("At least one device UI field must be provided")
        }
        validateDeviceAddress(readyProjectSnapshot(), target)
        val request = DeviceUiUpdateRequest(
            target,
            windowOpen,
            expanded,
            macroSectionVisible,
            remoteControlsSectionVisible,
            parameterPageSectionVisible,
        )
        val channelId = runProjectValue { projectCommands.setDeviceUi(request) }
        val changes = JsonObject().apply {
            windowOpen?.let { addProperty("windowOpen", it) }
            expanded?.let { addProperty("expanded", it) }
            macroSectionVisible?.let { addProperty("macroSectionVisible", it) }
            remoteControlsSectionVisible?.let { addProperty("remoteControlsSectionVisible", it) }
            parameterPageSectionVisible?.let { addProperty("parameterPageSectionVisible", it) }
        }
        return actionResult("device_set_ui").apply {
            addProperty("trackIndex", target.trackIndex)
            addProperty("channelId", channelId)
            addProperty("deviceIndex", target.deviceIndex)
            addProperty("deviceName", target.expectedDeviceName)
            add("modifiedFields", gson.toJsonTree(changes.keySet().toList()))
            add("changes", changes)
            addProperty("changesBitwigUi", true)
        }
    }

    private fun duplicateDevice(params: JsonObject): JsonObject {
        val request = deviceAddressRequest(params)
        validateDeviceAddress(readyProjectSnapshot(), request)
        val channelId = runProjectValue { projectCommands.duplicateDevice(request) }
        return actionResult("device_duplicate").apply {
            addProperty("sourceTrackIndex", request.trackIndex)
            addProperty("sourceChannelId", channelId)
            addProperty("sourceDeviceIndex", request.deviceIndex)
            addProperty("sourceDeviceName", request.expectedDeviceName)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun moveDevice(params: JsonObject): JsonObject {
        val source = deviceAddressRequest(params, "source")
        val destination = deviceAddressRequest(params, "destination")
        if (source.trackIndex == destination.trackIndex && source.deviceIndex == destination.deviceIndex) {
            throw InvalidParamsException("Source and destination devices must be different")
        }
        val placement = when (params.requiredString("placement").lowercase()) {
            "before" -> DeviceMovePlacement.BEFORE
            "after" -> DeviceMovePlacement.AFTER
            else -> throw InvalidParamsException("placement must be before or after")
        }
        val snapshot = readyProjectSnapshot()
        validateDeviceAddress(snapshot, source)
        validateDeviceAddress(snapshot, destination)
        runProjectAction("device_move") {
            projectCommands.moveDevice(DeviceMoveRequest(source, destination, placement))
        }
        return actionResult("device_move").apply {
            addProperty("sourceTrackIndex", source.trackIndex)
            addProperty("sourceDeviceIndex", source.deviceIndex)
            addProperty("destinationTrackIndex", destination.trackIndex)
            addProperty("destinationDeviceIndex", destination.deviceIndex)
            addProperty("placement", placement.name.lowercase())
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun deleteDevice(params: JsonObject): JsonObject {
        val request = deviceAddressRequest(params)
        if (!params.requiredBoolean("confirmDelete")) {
            throw InvalidParamsException("confirmDelete must be true")
        }
        validateDeviceAddress(readyProjectSnapshot(), request)
        runProjectAction("device_delete") { projectCommands.deleteDevice(request) }
        return actionResult("device_delete").apply {
            addProperty("trackIndex", request.trackIndex)
            addProperty("channelId", request.expectedChannelId)
            addProperty("deletedDeviceIndex", request.deviceIndex)
            addProperty("deletedDeviceName", request.expectedDeviceName)
            addProperty("deletedPresetName", request.expectedPresetName)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun deviceAddressRequest(params: JsonObject, prefix: String = ""): DeviceAddressRequest {
        val title = prefix.replaceFirstChar { it.uppercase() }
        val trackField = if (prefix.isEmpty()) "trackIndex" else "${prefix}TrackIndex"
        val channelField = if (prefix.isEmpty()) "expectedChannelId" else "expected${title}ChannelId"
        val deviceField = if (prefix.isEmpty()) "deviceIndex" else "${prefix}DeviceIndex"
        val nameField = if (prefix.isEmpty()) "expectedDeviceName" else "expected${title}DeviceName"
        val presetField = if (prefix.isEmpty()) "expectedPresetName" else "expected${title}PresetName"
        val trackIndex = params.requiredInteger(trackField)
        val deviceIndex = params.requiredInteger(deviceField)
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, trackField)
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, deviceField)
        val deviceName = params.requiredNonBlankString(nameField)
        val presetName = params.requiredString(presetField)
        requireMaxLength(deviceName, MAX_OBJECT_NAME_LENGTH, nameField)
        requireMaxLength(presetName, MAX_OBJECT_NAME_LENGTH, presetField)
        return DeviceAddressRequest(
            trackIndex,
            params.requiredNonBlankString(channelField),
            deviceIndex,
            deviceName,
            presetName,
        )
    }

    private fun topLevelDeviceCrossChainTransferRequest(
        params: JsonObject,
    ): TopLevelDeviceCrossChainTransferRequest {
        val sourceChain = topLevelDeviceChainAddressRequest(params, "source")
        val sourceDeviceIndex = params.requiredInteger("sourceDeviceIndex")
        requireInRange(sourceDeviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, "sourceDeviceIndex")
        val sourceDeviceName = params.requiredNonBlankString("expectedSourceDeviceName")
        val sourcePresetName = params.requiredString("expectedSourcePresetName")
        requireMaxLength(sourceDeviceName, MAX_OBJECT_NAME_LENGTH, "expectedSourceDeviceName")
        requireMaxLength(sourcePresetName, MAX_OBJECT_NAME_LENGTH, "expectedSourcePresetName")
        return TopLevelDeviceCrossChainTransferRequest(
            TopLevelDeviceAddressRequest(
                sourceChain,
                sourceDeviceIndex,
                sourceDeviceName,
                sourcePresetName,
            ),
            topLevelDeviceChainAddressRequest(params, "destination"),
            parseDeviceInsertionLocation(params.requiredString("location")),
        )
    }

    private fun focusedTopLevelDeviceAddressRequest(params: JsonObject): TopLevelDeviceAddressRequest =
        when (deviceCommandTarget(params)) {
            PopupBrowserTarget.TRACK -> deviceAddressRequest(params).let { request ->
                TopLevelDeviceAddressRequest(
                    TopLevelDeviceChainAddressRequest(
                        PopupBrowserTarget.TRACK,
                        request.trackIndex,
                        request.expectedChannelId,
                    ),
                    request.deviceIndex,
                    request.expectedDeviceName,
                    request.expectedPresetName,
                )
            }
            PopupBrowserTarget.MASTER -> masterDeviceAddressRequest(params).let { request ->
                TopLevelDeviceAddressRequest(
                    TopLevelDeviceChainAddressRequest(
                        PopupBrowserTarget.MASTER,
                        null,
                        request.expectedMasterChannelId,
                    ),
                    request.deviceIndex,
                    request.expectedDeviceName,
                    request.expectedPresetName,
                )
            }
        }

    private fun validateChainSelectorIndices(
        expectedChainCount: Int,
        expectedActiveChainIndex: Int,
        activeChainIndex: Int,
    ) {
        requireInRange(expectedChainCount, 1, MAX_DEVICE_CHAIN_COUNT, "expectedChainCount")
        requireInRange(
            expectedActiveChainIndex,
            0,
            MAX_DEVICE_CHAIN_COUNT - 1,
            "expectedActiveChainIndex",
        )
        requireInRange(activeChainIndex, 0, MAX_DEVICE_CHAIN_COUNT - 1, "activeChainIndex")
    }

    private fun validateChainSelectorState(
        selector: ProjectDeviceChainSelectorSnapshot,
        expectedChainCount: Int,
        expectedActiveChainIndex: Int,
        activeChainIndex: Int,
    ) {
        if (!selector.exists) throw InvalidStateException("Focused device does not expose a chain selector")
        if (selector.chainCount != expectedChainCount) {
            throw InvalidStateException(
                "Chain count mismatch: expected $expectedChainCount but found ${selector.chainCount}",
            )
        }
        if (selector.activeChainIndex != expectedActiveChainIndex) {
            throw InvalidStateException(
                "Active chain index mismatch: expected $expectedActiveChainIndex but found " +
                    selector.activeChainIndex,
            )
        }
        if (activeChainIndex >= selector.chainCount) {
            throw InvalidParamsException(
                "activeChainIndex $activeChainIndex is outside current chain count ${selector.chainCount}",
            )
        }
    }

    private fun topLevelDeviceChainAddressRequest(
        params: JsonObject,
        prefix: String,
    ): TopLevelDeviceChainAddressRequest {
        val targetField = "${prefix}Target"
        val trackField = "${prefix}TrackIndex"
        val channelField = "expected${prefix.replaceFirstChar { it.uppercase() }}ChannelId"
        val target = when (params.requiredString(targetField).lowercase()) {
            "track" -> PopupBrowserTarget.TRACK
            "master" -> PopupBrowserTarget.MASTER
            else -> throw InvalidParamsException("$targetField must be track or master")
        }
        val trackIndex = params.optionalInteger(trackField)
        when (target) {
            PopupBrowserTarget.TRACK -> {
                if (trackIndex == null) throw InvalidParamsException("$trackField is required for target=track")
                requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, trackField)
            }
            PopupBrowserTarget.MASTER -> if (trackIndex != null) {
                throw InvalidParamsException("$trackField is not allowed for target=master")
            }
        }
        return TopLevelDeviceChainAddressRequest(
            target,
            trackIndex,
            params.requiredNonBlankString(channelField),
        )
    }

    private fun validateTopLevelDeviceAddress(
        snapshot: ProjectSnapshot,
        request: TopLevelDeviceAddressRequest,
    ): ProjectDeviceSnapshot = when (request.chain.target) {
        PopupBrowserTarget.TRACK -> {
            val trackIndex = checkNotNull(request.chain.trackIndex)
            val track = observedTrack(snapshot, trackIndex)
            requireTrackIdentity(track, trackIndex, request.chain.expectedChannelId)
            requireDeviceIdentity(
                track,
                request.deviceIndex,
                request.expectedDeviceName,
                request.expectedPresetName,
            )
        }
        PopupBrowserTarget.MASTER -> validateMasterDeviceAddress(
            snapshot.master,
            MasterDeviceAddressRequest(
                request.chain.expectedChannelId,
                request.deviceIndex,
                request.expectedDeviceName,
                request.expectedPresetName,
            ),
        )
    }

    private fun validateTopLevelDeviceChain(
        snapshot: ProjectSnapshot,
        request: TopLevelDeviceChainAddressRequest,
    ) {
        when (request.target) {
            PopupBrowserTarget.TRACK -> {
                val trackIndex = checkNotNull(request.trackIndex)
                requireTrackIdentity(observedTrack(snapshot, trackIndex), trackIndex, request.expectedChannelId)
            }
            PopupBrowserTarget.MASTER -> {
                val master = snapshot.master
                if (!master.ready || !master.exists || master.channelId.isBlank()) {
                    throw InvalidStateException("Master track is not ready")
                }
                if (master.channelId != request.expectedChannelId) {
                    throw InvalidStateException(
                        "Master channelId mismatch: expected ${request.expectedChannelId} but found " +
                            master.channelId,
                    )
                }
            }
        }
    }

    private fun topLevelDeviceCrossChainTransferResult(
        action: String,
        request: TopLevelDeviceCrossChainTransferRequest,
        accepted: TopLevelDeviceCrossChainTransferResult,
    ) = actionResult(action).apply {
        addProperty("sourceTarget", request.source.chain.target.name.lowercase())
        request.source.chain.trackIndex?.let { addProperty("sourceTrackIndex", it) }
        addProperty("sourceChannelId", accepted.sourceChannelId)
        addProperty("sourceDeviceIndex", request.source.deviceIndex)
        addProperty("sourceDeviceName", request.source.expectedDeviceName)
        addProperty("sourcePresetName", request.source.expectedPresetName)
        addProperty("destinationTarget", request.destination.target.name.lowercase())
        request.destination.trackIndex?.let { addProperty("destinationTrackIndex", it) }
        addProperty("destinationChannelId", accepted.destinationChannelId)
        addProperty("location", request.location.name.lowercase())
    }

    private fun validateDeviceAddress(snapshot: ProjectSnapshot, request: DeviceAddressRequest) {
        val track = observedTrack(snapshot, request.trackIndex)
        requireTrackIdentity(track, request.trackIndex, request.expectedChannelId)
        requireDeviceIdentity(
            track,
            request.deviceIndex,
            request.expectedDeviceName,
            request.expectedPresetName,
        )
    }

    private fun masterDeviceAddressRequest(params: JsonObject, prefix: String = ""): MasterDeviceAddressRequest {
        val title = prefix.replaceFirstChar { it.uppercase() }
        val channelField = if (prefix.isEmpty()) {
            "expectedMasterChannelId"
        } else {
            "expected${title}MasterChannelId"
        }
        val deviceField = if (prefix.isEmpty()) "deviceIndex" else "${prefix}DeviceIndex"
        val nameField = if (prefix.isEmpty()) "expectedDeviceName" else "expected${title}DeviceName"
        val presetField = if (prefix.isEmpty()) "expectedPresetName" else "expected${title}PresetName"
        val deviceIndex = params.requiredInteger(deviceField)
        requireInRange(deviceIndex, 0, PROJECT_DEVICE_CAPACITY - 1, deviceField)
        val deviceName = params.requiredNonBlankString(nameField)
        val presetName = params.requiredString(presetField)
        requireMaxLength(deviceName, MAX_OBJECT_NAME_LENGTH, nameField)
        requireMaxLength(presetName, MAX_OBJECT_NAME_LENGTH, presetField)
        return MasterDeviceAddressRequest(
            params.requiredNonBlankString(channelField),
            deviceIndex,
            deviceName,
            presetName,
        )
    }

    private fun validateMasterDeviceAddress(
        master: MasterTrackSnapshot,
        request: MasterDeviceAddressRequest,
    ): ProjectDeviceSnapshot {
        if (master.channelId != request.expectedMasterChannelId) {
            throw InvalidStateException(
                "Master channelId mismatch: expected ${request.expectedMasterChannelId} but found " +
                    master.channelId,
            )
        }
        val device = master.devices.firstOrNull { it.index == request.deviceIndex }
            ?: throw InvalidStateException("Master device ${request.deviceIndex} is not available")
        if (device.name != request.expectedDeviceName || device.presetName != request.expectedPresetName) {
            throw InvalidStateException("Master device ${request.deviceIndex} identity no longer matches")
        }
        return device
    }

    private fun readyMasterDeviceFocus(
        master: MasterTrackSnapshot,
        target: MasterDeviceAddressRequest,
    ): ProjectDeviceParameterFocusSnapshot {
        val focus = master.deviceParameterFocus
        if (
            !focus.ready || focus.requestedDeviceIndex != target.deviceIndex ||
            focus.cursorDeviceName != target.expectedDeviceName ||
            focus.cursorDevicePresetName != target.expectedPresetName
        ) {
            throw InvalidStateException(
                "Master device parameters are not ready; call master_device_focus_parameters and refresh get_master",
            )
        }
        return focus
    }

    private fun parseDeviceProvider(value: String): DeviceProvider = when (value.lowercase()) {
        "bitwig" -> DeviceProvider.BITWIG
        "vst2" -> DeviceProvider.VST2
        "vst3" -> DeviceProvider.VST3
        "clap" -> DeviceProvider.CLAP
        else -> throw InvalidParamsException("provider must be bitwig, vst2, vst3, or clap")
    }

    private fun parseDeviceInsertionLocation(value: String): DeviceInsertionLocation = when (value.lowercase()) {
        "start" -> DeviceInsertionLocation.START
        "end" -> DeviceInsertionLocation.END
        else -> throw InvalidParamsException("location must be start or end")
    }

    private fun parseDeviceMovePlacement(value: String): DeviceMovePlacement = when (value.lowercase()) {
        "before" -> DeviceMovePlacement.BEFORE
        "after" -> DeviceMovePlacement.AFTER
        else -> throw InvalidParamsException("placement must be before or after")
    }

    private fun setLauncherClipProperties(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val sceneIndex = params.requiredInteger("sceneIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedSceneName = params.requiredString("expectedSceneName")
        val expectedClipName = params.requiredString("expectedClipName")
        requireMaxLength(expectedSceneName, MAX_OBJECT_NAME_LENGTH, "expectedSceneName")
        requireMaxLength(expectedClipName, MAX_OBJECT_NAME_LENGTH, "expectedClipName")

        val name = params.optionalString("name")
        if (name != null) {
            if (name.isBlank()) throw InvalidParamsException("name must not be blank")
            requireMaxLength(name, MAX_OBJECT_NAME_LENGTH, "name")
        }
        val shuffleEnabled = params.optionalBoolean("shuffleEnabled")
        val accentNormalized = params.optionalFiniteNumber("accentNormalized")
        val playStartBeats = params.optionalFiniteNumber("playStartBeats")
        val playStopBeats = params.optionalFiniteNumber("playStopBeats")
        val loopEnabled = params.optionalBoolean("loopEnabled")
        val loopStartBeats = params.optionalFiniteNumber("loopStartBeats")
        val loopLengthBeats = params.optionalFiniteNumber("loopLengthBeats")
        val launchQuantization = params.optionalString("launchQuantization")?.lowercase()
        val useLoopStart = params.optionalBoolean("useLoopStartAsQuantizationReference")
        val launchLegato = params.optionalBoolean("launchLegato")
        val launchMode = params.optionalString("launchMode")?.lowercase()
        val colorRed = params.optionalFiniteNumber("colorRed")
        val colorGreen = params.optionalFiniteNumber("colorGreen")
        val colorBlue = params.optionalFiniteNumber("colorBlue")
        val colorComponentCount = listOf(colorRed, colorGreen, colorBlue).count { it != null }
        if (colorComponentCount != 0 && colorComponentCount != 3) {
            throw InvalidParamsException("colorRed, colorGreen, and colorBlue must be provided together")
        }
        accentNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "accentNormalized") }
        colorRed?.let { requireDoubleRange(it, 0.0, 1.0, "colorRed") }
        colorGreen?.let { requireDoubleRange(it, 0.0, 1.0, "colorGreen") }
        colorBlue?.let { requireDoubleRange(it, 0.0, 1.0, "colorBlue") }
        listOf(
            "playStartBeats" to playStartBeats,
            "playStopBeats" to playStopBeats,
            "loopStartBeats" to loopStartBeats,
        ).forEach { (field, value) ->
            value?.let { requireDoubleRange(it, 0.0, MAX_TIMELINE_BEATS, field) }
        }
        loopLengthBeats?.let {
            if (it <= 0.0 || it > MAX_TIMELINE_BEATS) {
                throw InvalidParamsException("loopLengthBeats must be greater than 0 and at most $MAX_TIMELINE_BEATS")
            }
        }
        launchQuantization?.let {
            if (it !in CLIP_LAUNCH_QUANTIZATION_VALUES) {
                throw InvalidParamsException(
                    "launchQuantization must be one of ${CLIP_LAUNCH_QUANTIZATION_VALUES.joinToString()}",
                )
            }
        }
        launchMode?.let {
            if (it !in CLIP_LAUNCH_MODE_VALUES) {
                throw InvalidParamsException("launchMode must be one of ${CLIP_LAUNCH_MODE_VALUES.joinToString()}")
            }
        }
        val modifiedFields = buildList {
            if (name != null) add("name")
            if (shuffleEnabled != null) add("shuffleEnabled")
            if (accentNormalized != null) add("accentNormalized")
            if (playStartBeats != null) add("playStartBeats")
            if (playStopBeats != null) add("playStopBeats")
            if (loopEnabled != null) add("loopEnabled")
            if (loopStartBeats != null) add("loopStartBeats")
            if (loopLengthBeats != null) add("loopLengthBeats")
            if (launchQuantization != null) add("launchQuantization")
            if (useLoopStart != null) add("useLoopStartAsQuantizationReference")
            if (launchLegato != null) add("launchLegato")
            if (launchMode != null) add("launchMode")
            if (colorRed != null) add("colorRed")
            if (colorGreen != null) add("colorGreen")
            if (colorBlue != null) add("colorBlue")
        }
        if (modifiedFields.isEmpty()) {
            throw InvalidParamsException("At least one Launcher clip property must be provided")
        }

        val snapshot = readySceneSnapshot()
        val track = observedTrack(snapshot, trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        requireSceneIdentity(observedScene(snapshot, sceneIndex), expectedSceneName)
        val pattern = observedLauncherPattern(track, sceneIndex)
        if (pattern.name != expectedClipName) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex name mismatch: expected '$expectedClipName' but found " +
                    "'${pattern.name}'",
            )
        }
        val selection = clipSelectionSnapshot()
        if (
            !selection.launcherExists || selection.launcherTrackIndex != trackIndex ||
            selection.launcherSceneIndex != sceneIndex
        ) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex is not selected; call launcher_prepare_clip first",
            )
        }
        val resultingPlayStart = playStartBeats ?: selection.launcherProperties.playStartBeats
        val resultingPlayStop = playStopBeats ?: selection.launcherProperties.playStopBeats
        if ((playStartBeats != null || playStopBeats != null) && resultingPlayStop <= resultingPlayStart) {
            throw InvalidParamsException("Resulting playStopBeats must be greater than playStartBeats")
        }
        val request = ClipPropertiesUpdateRequest(
            name = name,
            shuffleEnabled = shuffleEnabled,
            accentNormalized = accentNormalized,
            playStartBeats = playStartBeats,
            playStopBeats = playStopBeats,
            loopEnabled = loopEnabled,
            loopStartBeats = loopStartBeats,
            loopLengthBeats = loopLengthBeats,
            launchQuantization = launchQuantization,
            useLoopStartAsQuantizationReference = useLoopStart,
            launchLegato = launchLegato,
            launchMode = launchMode,
            colorRed = colorRed?.toFloat(),
            colorGreen = colorGreen?.toFloat(),
            colorBlue = colorBlue?.toFloat(),
        )
        clipCommands.setLauncherProperties(request)
        return actionResult("clip_set_launcher_properties").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", expectedChannelId)
            addProperty("sceneIndex", sceneIndex)
            addProperty("previousClipName", expectedClipName)
            add("modifiedFields", gson.toJsonTree(modifiedFields))
            add("changes", JsonObject().apply {
                name?.let { addProperty("name", it) }
                shuffleEnabled?.let { addProperty("shuffleEnabled", it) }
                accentNormalized?.let { addProperty("accentNormalized", it) }
                playStartBeats?.let { addProperty("playStartBeats", it) }
                playStopBeats?.let { addProperty("playStopBeats", it) }
                loopEnabled?.let { addProperty("loopEnabled", it) }
                loopStartBeats?.let { addProperty("loopStartBeats", it) }
                loopLengthBeats?.let { addProperty("loopLengthBeats", it) }
                launchQuantization?.let { addProperty("launchQuantization", it) }
                useLoopStart?.let { addProperty("useLoopStartAsQuantizationReference", it) }
                launchLegato?.let { addProperty("launchLegato", it) }
                launchMode?.let { addProperty("launchMode", it) }
                colorRed?.let { addProperty("colorRed", it) }
                colorGreen?.let { addProperty("colorGreen", it) }
                colorBlue?.let { addProperty("colorBlue", it) }
            })
        }
    }

    private fun selectedLauncherClipGuard(params: JsonObject): SelectedLauncherClipValidation {
        requireOnlyFields(params, SELECTED_LAUNCHER_CLIP_NOTE_WRITE_FIELDS, "launcher_clip_write_notes")
        val request = SelectedLauncherClipGuardRequest(
            expectedProjectName = params.requiredString("expectedProjectName"),
            trackIndex = params.requiredInteger("trackIndex"),
            expectedTrackChannelId = params.requiredNonBlankString("expectedChannelId"),
            expectedTrackName = params.requiredString("expectedTrackName"),
            expectedTrackPosition = params.requiredInteger("expectedTrackPosition"),
            sceneIndex = params.requiredInteger("sceneIndex"),
            expectedSceneName = params.requiredString("expectedSceneName"),
            expectedClipName = params.requiredString("expectedClipName"),
            expectedPlayStartBeats = params.requiredFiniteNumber("expectedPlayStartBeats"),
            expectedPlayStopBeats = params.requiredFiniteNumber("expectedPlayStopBeats"),
            expectedLoopEnabled = params.requiredBoolean("expectedLoopEnabled"),
            expectedLoopStartBeats = params.requiredFiniteNumber("expectedLoopStartBeats"),
            expectedLoopLengthBeats = params.requiredFiniteNumber("expectedLoopLengthBeats"),
            expectedColorRed = params.requiredFiniteNumber("expectedColorRed").toFloat(),
            expectedColorGreen = params.requiredFiniteNumber("expectedColorGreen").toFloat(),
            expectedColorBlue = params.requiredFiniteNumber("expectedColorBlue").toFloat(),
            expectedShuffleEnabled = params.requiredBoolean("expectedShuffleEnabled"),
            expectedAccentNormalized = params.requiredFiniteNumber("expectedAccentNormalized"),
            expectedLaunchQuantization = params.requiredString("expectedLaunchQuantization").lowercase(),
            expectedUseLoopStartAsQuantizationReference =
                params.requiredBoolean("expectedUseLoopStartAsQuantizationReference"),
            expectedLaunchLegato = params.requiredBoolean("expectedLaunchLegato"),
            expectedLaunchMode = params.requiredString("expectedLaunchMode").lowercase(),
            expectedNoteGridStepSizeBeats = params.requiredFiniteNumber("expectedNoteGridStepSizeBeats"),
            expectedObservedNoteCount = params.requiredInteger("expectedObservedNoteCount"),
            expectedNotesTruncated = params.requiredBoolean("expectedNotesTruncated"),
        )
        requireMaxLength(request.expectedProjectName, MAX_OBJECT_NAME_LENGTH, "expectedProjectName")
        requireInRange(request.trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireMaxLength(request.expectedTrackChannelId, MAX_DEVICE_ID_LENGTH, "expectedChannelId")
        requireMaxLength(request.expectedTrackName, MAX_OBJECT_NAME_LENGTH, "expectedTrackName")
        requireInRange(request.expectedTrackPosition, -1, MAX_TRACK_INSERT_POSITION, "expectedTrackPosition")
        requireInRange(request.sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        requireMaxLength(request.expectedSceneName, MAX_OBJECT_NAME_LENGTH, "expectedSceneName")
        requireMaxLength(request.expectedClipName, MAX_OBJECT_NAME_LENGTH, "expectedClipName")
        listOf(
            "expectedPlayStartBeats" to request.expectedPlayStartBeats,
            "expectedPlayStopBeats" to request.expectedPlayStopBeats,
            "expectedLoopStartBeats" to request.expectedLoopStartBeats,
            "expectedLoopLengthBeats" to request.expectedLoopLengthBeats,
        ).forEach { (name, value) -> requireDoubleRange(value, 0.0, MAX_TIMELINE_BEATS, name) }
        listOf(
            "expectedColorRed" to request.expectedColorRed.toDouble(),
            "expectedColorGreen" to request.expectedColorGreen.toDouble(),
            "expectedColorBlue" to request.expectedColorBlue.toDouble(),
            "expectedAccentNormalized" to request.expectedAccentNormalized,
        ).forEach { (name, value) -> requireDoubleRange(value, 0.0, 1.0, name) }
        if (request.expectedLaunchQuantization !in CLIP_LAUNCH_QUANTIZATION_VALUES) {
            throw InvalidParamsException(
                "expectedLaunchQuantization must be one of ${CLIP_LAUNCH_QUANTIZATION_VALUES.joinToString()}",
            )
        }
        if (request.expectedLaunchMode !in CLIP_LAUNCH_MODE_VALUES) {
            throw InvalidParamsException("expectedLaunchMode must be one of ${CLIP_LAUNCH_MODE_VALUES.joinToString()}")
        }
        requireDoubleRange(
            request.expectedNoteGridStepSizeBeats,
            MIN_CLIP_STEP_SIZE_BEATS,
            MAX_CLIP_STEP_SIZE_BEATS,
            "expectedNoteGridStepSizeBeats",
        )
        requireInRange(
            request.expectedObservedNoteCount,
            0,
            SELECTED_LAUNCHER_NOTE_CAPACITY,
            "expectedObservedNoteCount",
        )

        val project = readySceneSnapshot()
        if (project.projectName != request.expectedProjectName) {
            throw InvalidStateException(
                "Project name mismatch: expected '${request.expectedProjectName}' but found '${project.projectName}'",
            )
        }
        val observedTrack = observedTrack(project, request.trackIndex)
        requireTrackIdentity(observedTrack, request.trackIndex, request.expectedTrackChannelId)
        if (observedTrack.name != request.expectedTrackName) {
            throw InvalidStateException(
                "Track ${request.trackIndex} name mismatch: expected '${request.expectedTrackName}' but found " +
                    "'${observedTrack.name}'",
            )
        }
        if (observedTrack.position != request.expectedTrackPosition) {
            throw InvalidStateException(
                "Track ${request.trackIndex} position mismatch: expected ${request.expectedTrackPosition} but found " +
                    observedTrack.position,
            )
        }
        requireSceneIdentity(observedScene(project, request.sceneIndex), request.expectedSceneName)
        val pattern = observedLauncherPattern(observedTrack, request.sceneIndex)
        if (pattern.name != request.expectedClipName) {
            throw InvalidStateException(
                "Launcher clip ${request.trackIndex}:${request.sceneIndex} name mismatch: expected " +
                    "'${request.expectedClipName}' but found '${pattern.name}'",
            )
        }
        val selection = clipSelectionSnapshot()
        if (
            !selection.launcherExists || selection.launcherTrackIndex != request.trackIndex ||
            selection.launcherSceneIndex != request.sceneIndex
        ) {
            throw InvalidStateException(
                "Launcher clip ${request.trackIndex}:${request.sceneIndex} is not selected; " +
                    "call launcher_prepare_clip first",
            )
        }
        val selectedTrack = selection.launcherTrack
        if (!selectedTrack.exists || selectedTrack.channelId.isBlank()) {
            throw InvalidStateException("Selected Launcher clip owner Track identity is not ready yet")
        }
        if (
            selectedTrack.channelId != request.expectedTrackChannelId ||
            selectedTrack.name != request.expectedTrackName ||
            selectedTrack.position != request.expectedTrackPosition
        ) {
            throw InvalidStateException("Selected Launcher clip owner Track identity changed; refresh selected clips")
        }
        if (!selectedTrack.canHoldNoteData) {
            throw InvalidStateException("Selected Launcher clip owner Track cannot hold note data")
        }
        val properties = selection.launcherProperties
        if (properties.name != request.expectedClipName) {
            throw InvalidStateException(
                "Selected Launcher clip name mismatch: expected '${request.expectedClipName}' but found " +
                    "'${properties.name}'",
            )
        }
        requireSelectedLauncherClipProperty("playStartBeats", properties.playStartBeats, request.expectedPlayStartBeats)
        requireSelectedLauncherClipProperty("playStopBeats", properties.playStopBeats, request.expectedPlayStopBeats)
        if (properties.loopEnabled != request.expectedLoopEnabled) {
            throw InvalidStateException(
                "Selected Launcher clip loopEnabled mismatch: expected ${request.expectedLoopEnabled} but found " +
                    properties.loopEnabled,
            )
        }
        requireSelectedLauncherClipProperty("loopStartBeats", properties.loopStartBeats, request.expectedLoopStartBeats)
        requireSelectedLauncherClipProperty("loopLengthBeats", properties.loopLengthBeats, request.expectedLoopLengthBeats)
        requireSelectedLauncherClipProperty(
            "colorRed",
            properties.colorRed.toDouble(),
            request.expectedColorRed.toDouble(),
        )
        requireSelectedLauncherClipProperty(
            "colorGreen",
            properties.colorGreen.toDouble(),
            request.expectedColorGreen.toDouble(),
        )
        requireSelectedLauncherClipProperty(
            "colorBlue",
            properties.colorBlue.toDouble(),
            request.expectedColorBlue.toDouble(),
        )
        if (properties.shuffleEnabled != request.expectedShuffleEnabled) {
            throw InvalidStateException("Selected Launcher clip shuffleEnabled mismatch")
        }
        requireSelectedLauncherClipProperty(
            "accentNormalized",
            properties.accentNormalized,
            request.expectedAccentNormalized,
        )
        if (properties.launchQuantization.lowercase() != request.expectedLaunchQuantization) {
            throw InvalidStateException("Selected Launcher clip launchQuantization mismatch")
        }
        if (
            properties.useLoopStartAsQuantizationReference !=
                request.expectedUseLoopStartAsQuantizationReference
        ) {
            throw InvalidStateException("Selected Launcher clip quantization-reference mode mismatch")
        }
        if (properties.launchLegato != request.expectedLaunchLegato) {
            throw InvalidStateException("Selected Launcher clip launchLegato mismatch")
        }
        if (properties.launchMode.lowercase() != request.expectedLaunchMode) {
            throw InvalidStateException("Selected Launcher clip launchMode mismatch")
        }
        requireSelectedLauncherClipProperty(
            "noteGridStepSizeBeats",
            properties.noteGridStepSizeBeats,
            request.expectedNoteGridStepSizeBeats,
        )
        if (properties.observedNoteCount != request.expectedObservedNoteCount) {
            throw InvalidStateException(
                "Selected Launcher clip observedNoteCount mismatch: expected ${request.expectedObservedNoteCount} " +
                    "but found ${properties.observedNoteCount}",
            )
        }
        if (properties.notesTruncated != request.expectedNotesTruncated) {
            throw InvalidStateException(
                "Selected Launcher clip notesTruncated mismatch: expected ${request.expectedNotesTruncated} but " +
                    "found ${properties.notesTruncated}",
            )
        }
        return SelectedLauncherClipValidation(request, selectedTrack, properties)
    }

    private fun requireSelectedLauncherClipProperty(name: String, actual: Double, expected: Double) {
        if (abs(actual - expected) > SELECTED_CLIP_PROPERTY_TOLERANCE) {
            throw InvalidStateException(
                "Selected Launcher clip $name mismatch: expected $expected but found $actual",
            )
        }
    }

    private fun writeSelectedLauncherClipNotes(params: JsonObject): JsonObject {
        val writeMode = params.requiredString("writeMode").lowercase()
        val replaceExisting = when (writeMode) {
            "append" -> false
            "replace_all" -> true
            else -> throw InvalidParamsException("writeMode must be append or replace_all")
        }
        val confirmClearAllNotes = params.optionalBoolean("confirmClearAllNotes")
        if (replaceExisting && confirmClearAllNotes != true) {
            throw InvalidParamsException(
                "confirmClearAllNotes must be true for replace_all because official Clip.clearSteps() removes all " +
                    "notes in the grid",
            )
        }
        if (!replaceExisting && confirmClearAllNotes != null) {
            throw InvalidParamsException("confirmClearAllNotes is only valid for writeMode=replace_all")
        }
        val validation = selectedLauncherClipGuard(params)
        val stepSizeBeats = params.requiredFiniteNumber("stepSizeBeats")
        requireDoubleRange(
            stepSizeBeats,
            MIN_CLIP_STEP_SIZE_BEATS,
            MAX_CLIP_STEP_SIZE_BEATS,
            "stepSizeBeats",
        )
        if (
            !replaceExisting &&
            abs(stepSizeBeats - validation.request.expectedNoteGridStepSizeBeats) > STEP_ALIGNMENT_TOLERANCE
        ) {
            throw InvalidParamsException(
                "append cannot change stepSizeBeats; use the observed note grid or confirmed replace_all",
            )
        }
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
        val baseNotes = notesArray.mapIndexed { index, element ->
            parseNoteTuple(index, element, stepSizeBeats, defaultVelocity, defaultChannel)
        }
        val targetKeys = mutableSetOf<Triple<Int, Int, Int>>()
        baseNotes.forEachIndexed { index, note ->
            if (!targetKeys.add(Triple(note.channel, note.step, note.pitch))) {
                throw InvalidParamsException(
                    "notes[$index] duplicates another target channel=${note.channel}, step=${note.step}, " +
                        "pitch=${note.pitch}; official Clip.setStep() would overwrite it",
                )
            }
        }
        val expressions = parseNoteExpressions(params, baseNotes.size)
        val notes = baseNotes.mapIndexed { index, note -> note.copy(expression = expressions[index]) }
        if (!replaceExisting) {
            if (validation.properties.notesTruncated) {
                throw InvalidStateException(
                    "append requires notesTruncated=false so every target cell can be proven empty",
                )
            }
            val occupied = validation.properties.notes.associateBy { Triple(it.channel, it.step, it.pitch) }
            targetKeys.firstOrNull { it in occupied }?.let { key ->
                throw InvalidStateException(
                    "Selected Launcher note target channel=${key.first}, step=${key.second}, pitch=${key.third} " +
                        "is occupied; use local edit or explicitly confirmed replace_all",
                )
            }
        }
        val request = ClipWriteRequest(ClipTarget.LAUNCHER, stepSizeBeats, replaceExisting, notes)
        val acceptedChannelId = runProjectValue {
            clipCommands.writeSelectedLauncherNotes(
                validation.request,
                request,
                confirmClearAllNotes == true,
            )
        }
        return actionResult("launcher_clip_write_notes").apply {
            addProperty("projectName", validation.request.expectedProjectName)
            addProperty("trackIndex", validation.request.trackIndex)
            addProperty("channelId", acceptedChannelId)
            addProperty("trackName", validation.track.name)
            addProperty("trackPosition", validation.track.position)
            addProperty("sceneIndex", validation.request.sceneIndex)
            addProperty("sceneName", validation.request.expectedSceneName)
            addProperty("clipName", validation.request.expectedClipName)
            addProperty("writeMode", writeMode)
            addProperty("noteCount", notes.size)
            addProperty("expressionCount", expressions.size)
            addProperty("previousStepSizeBeats", validation.request.expectedNoteGridStepSizeBeats)
            addProperty("stepSizeBeats", stepSizeBeats)
            addProperty(
                "noteGridChanged",
                abs(stepSizeBeats - validation.request.expectedNoteGridStepSizeBeats) > STEP_ALIGNMENT_TOLERANCE,
            )
            addProperty("destinationCellsVerifiedEmpty", !replaceExisting)
            addProperty("clearAllNotesRequested", replaceExisting)
            addProperty("clearAllNotesConfirmed", confirmClearAllNotes == true)
            addProperty("officialSetStepOverwritesExisting", true)
            addProperty("officialClearStepsScope", "all_notes_in_grid")
            addProperty("unobservedNotesMayBeCleared", replaceExisting && validation.properties.notesTruncated)
            addProperty("refreshRequired", true)
        }
    }

    private fun editLauncherNotes(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val sceneIndex = params.requiredInteger("sceneIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedSceneName = params.requiredString("expectedSceneName")
        val expectedClipName = params.requiredString("expectedClipName")
        val stepSizeBeats = params.requiredFiniteNumber("stepSizeBeats")
        requireDoubleRange(
            stepSizeBeats,
            MIN_CLIP_STEP_SIZE_BEATS,
            MAX_CLIP_STEP_SIZE_BEATS,
            "stepSizeBeats",
        )
        requireMaxLength(expectedSceneName, MAX_OBJECT_NAME_LENGTH, "expectedSceneName")
        requireMaxLength(expectedClipName, MAX_OBJECT_NAME_LENGTH, "expectedClipName")
        val clearNotes = parseClipNoteAddresses(params.get("clearNotes"), stepSizeBeats)
        val moveNotes = parseClipNoteMoves(params.get("moveNotes"), stepSizeBeats)
        val updateNotes = parseClipNoteUpdates(params.get("updateNotes"), stepSizeBeats)
        if (clearNotes.isEmpty() && moveNotes.isEmpty() && updateNotes.isEmpty()) {
            throw InvalidParamsException("At least one clearNotes, moveNotes, or updateNotes entry is required")
        }
        if (clearNotes.size + moveNotes.size + updateNotes.size > MAX_NOTES_PER_WRITE) {
            throw InvalidParamsException("A note edit may contain at most $MAX_NOTES_PER_WRITE operations")
        }
        val sourceKeys = mutableSetOf<Triple<Int, Int, Int>>()
        clearNotes.forEach { note ->
            if (!sourceKeys.add(Triple(note.channel, note.step, note.pitch))) {
                throw InvalidParamsException("Duplicate source note in clearNotes/moveNotes/updateNotes")
            }
        }
        moveNotes.forEach { move ->
            val source = Triple(move.channel, move.sourceStep, move.sourcePitch)
            val destination = Triple(move.channel, move.destinationStep, move.destinationPitch)
            if (source == destination) throw InvalidParamsException("A moved note must change step or pitch")
            if (!sourceKeys.add(source)) {
                throw InvalidParamsException("Duplicate source note in clearNotes/moveNotes/updateNotes")
            }
        }
        updateNotes.forEach { update ->
            val address = update.address
            if (!sourceKeys.add(Triple(address.channel, address.step, address.pitch))) {
                throw InvalidParamsException("Duplicate source note in clearNotes/moveNotes/updateNotes")
            }
        }
        val destinationKeys = mutableSetOf<Triple<Int, Int, Int>>()
        moveNotes.forEach { move ->
            val destination = Triple(move.channel, move.destinationStep, move.destinationPitch)
            if (!destinationKeys.add(destination)) {
                throw InvalidParamsException("moveNotes contains duplicate destinations")
            }
        }

        val snapshot = readySceneSnapshot()
        val track = observedTrack(snapshot, trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        requireSceneIdentity(observedScene(snapshot, sceneIndex), expectedSceneName)
        val pattern = observedLauncherPattern(track, sceneIndex)
        if (pattern.name != expectedClipName) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex name mismatch: expected '$expectedClipName' but found " +
                    "'${pattern.name}'",
            )
        }
        val selection = clipSelectionSnapshot()
        if (
            !selection.launcherExists || selection.launcherTrackIndex != trackIndex ||
            selection.launcherSceneIndex != sceneIndex
        ) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex is not selected; call launcher_prepare_clip first",
            )
        }
        val properties = selection.launcherProperties
        if (abs(properties.noteGridStepSizeBeats - stepSizeBeats) > STEP_ALIGNMENT_TOLERANCE) {
            throw InvalidStateException(
                "stepSizeBeats does not match the observed note grid ${properties.noteGridStepSizeBeats}",
            )
        }
        val observedKeys = properties.notes.associateBy { Triple(it.channel, it.step, it.pitch) }
        sourceKeys.forEach { key ->
            if (key !in observedKeys) {
                throw InvalidStateException(
                    "Source note channel=${key.first}, step=${key.second}, pitch=${key.third} is not observed",
                )
            }
        }
        if (moveNotes.isNotEmpty() && properties.notesTruncated) {
            throw InvalidStateException("Cannot prove move destinations are empty because the note snapshot is truncated")
        }
        destinationKeys.forEach { key ->
            if (key in observedKeys) {
                throw InvalidStateException(
                    "Move destination channel=${key.first}, step=${key.second}, pitch=${key.third} is occupied",
                )
            }
        }
        val request = ClipNoteEditRequest(stepSizeBeats, clearNotes, moveNotes, updateNotes)
        runProjectValue { clipCommands.editLauncherNotes(request) }
        return actionResult("clip_edit_launcher_notes").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", expectedChannelId)
            addProperty("sceneIndex", sceneIndex)
            addProperty("clipName", expectedClipName)
            addProperty("stepSizeBeats", stepSizeBeats)
            addProperty("clearedNoteCount", clearNotes.size)
            addProperty("movedNoteCount", moveNotes.size)
            addProperty("updatedNoteCount", updateNotes.size)
        }
    }

    private fun transformLauncherClip(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val sceneIndex = params.requiredInteger("sceneIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedSceneName = params.requiredString("expectedSceneName")
        val expectedClipName = params.requiredString("expectedClipName")
        val expectedStepSizeBeats = params.requiredFiniteNumber("expectedStepSizeBeats")
        val expectedObservedNoteCount = params.requiredInteger("expectedObservedNoteCount")
        val expectedNotesTruncated = params.requiredBoolean("expectedNotesTruncated")
        val transposeSemitones = params.optionalInteger("transposeSemitones")
        val quantizeAmount = params.optionalFiniteNumber("quantizeAmount")
        requireDoubleRange(
            expectedStepSizeBeats,
            MIN_CLIP_STEP_SIZE_BEATS,
            MAX_CLIP_STEP_SIZE_BEATS,
            "expectedStepSizeBeats",
        )
        requireInRange(expectedObservedNoteCount, 0, SELECTED_LAUNCHER_NOTE_CAPACITY, "expectedObservedNoteCount")
        transposeSemitones?.let {
            requireInRange(it, -127, 127, "transposeSemitones")
            if (it == 0) throw InvalidParamsException("transposeSemitones must not be zero")
        }
        quantizeAmount?.let {
            if (it <= 0.0 || it > 1.0) {
                throw InvalidParamsException("quantizeAmount must be greater than 0 and at most 1")
            }
        }
        if (transposeSemitones == null && quantizeAmount == null) {
            throw InvalidParamsException("At least one of transposeSemitones or quantizeAmount must be provided")
        }
        if (!params.requiredBoolean("confirmTransform")) {
            throw InvalidParamsException("confirmTransform must be true")
        }
        requireMaxLength(expectedSceneName, MAX_OBJECT_NAME_LENGTH, "expectedSceneName")
        requireMaxLength(expectedClipName, MAX_OBJECT_NAME_LENGTH, "expectedClipName")

        val snapshot = readySceneSnapshot()
        val track = observedTrack(snapshot, trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        if (!track.canHoldNoteData) {
            throw InvalidStateException("Track $trackIndex cannot hold note data")
        }
        requireSceneIdentity(observedScene(snapshot, sceneIndex), expectedSceneName)
        val pattern = observedLauncherPattern(track, sceneIndex)
        if (pattern.name != expectedClipName) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex name mismatch: expected '$expectedClipName' but found " +
                    "'${pattern.name}'",
            )
        }
        val selection = clipSelectionSnapshot()
        if (
            !selection.launcherExists || selection.launcherTrackIndex != trackIndex ||
            selection.launcherSceneIndex != sceneIndex
        ) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex is not selected; call launcher_prepare_clip first",
            )
        }
        val properties = selection.launcherProperties
        if (abs(properties.noteGridStepSizeBeats - expectedStepSizeBeats) > STEP_ALIGNMENT_TOLERANCE) {
            throw InvalidStateException(
                "Note grid mismatch: expected $expectedStepSizeBeats but found ${properties.noteGridStepSizeBeats}",
            )
        }
        if (properties.observedNoteCount != expectedObservedNoteCount) {
            throw InvalidStateException(
                "Observed note count mismatch: expected $expectedObservedNoteCount but found " +
                    "${properties.observedNoteCount}",
            )
        }
        if (properties.notesTruncated != expectedNotesTruncated) {
            throw InvalidStateException(
                "Note truncation state mismatch: expected $expectedNotesTruncated but found " +
                    "${properties.notesTruncated}",
            )
        }
        runProjectValue {
            clipCommands.transformLauncherClip(
                LauncherClipTransformRequest(expectedStepSizeBeats, transposeSemitones, quantizeAmount),
            )
        }
        return actionResult("clip_transform_launcher").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", expectedChannelId)
            addProperty("sceneIndex", sceneIndex)
            addProperty("clipName", expectedClipName)
            transposeSemitones?.let { addProperty("transposeSemitones", it) }
            quantizeAmount?.let { addProperty("quantizeAmount", it) }
            addProperty("entireClip", true)
            addProperty("noteLengthsPreservedByQuantize", quantizeAmount != null)
            addProperty("noteSnapshotMayBeWindowed", true)
            addProperty("refreshRequired", true)
        }
    }

    private fun duplicateLauncherClipContent(params: JsonObject): JsonObject {
        val trackIndex = params.requiredInteger("trackIndex")
        val sceneIndex = params.requiredInteger("sceneIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        val expectedChannelId = params.requiredNonBlankString("expectedChannelId")
        val expectedSceneName = params.requiredString("expectedSceneName")
        val expectedClipName = params.requiredString("expectedClipName")
        requireMaxLength(expectedSceneName, MAX_OBJECT_NAME_LENGTH, "expectedSceneName")
        requireMaxLength(expectedClipName, MAX_OBJECT_NAME_LENGTH, "expectedClipName")
        val expectedPlayStartBeats = params.requiredFiniteNumber("expectedPlayStartBeats")
        val expectedPlayStopBeats = params.requiredFiniteNumber("expectedPlayStopBeats")
        val expectedLoopStartBeats = params.requiredFiniteNumber("expectedLoopStartBeats")
        val expectedLoopLengthBeats = params.requiredFiniteNumber("expectedLoopLengthBeats")
        val expectedObservedNoteCount = params.requiredInteger("expectedObservedNoteCount")
        val expectedNotesTruncated = params.requiredBoolean("expectedNotesTruncated")
        listOf(
            "expectedPlayStartBeats" to expectedPlayStartBeats,
            "expectedPlayStopBeats" to expectedPlayStopBeats,
            "expectedLoopStartBeats" to expectedLoopStartBeats,
        ).forEach { (field, value) -> requireDoubleRange(value, 0.0, MAX_TIMELINE_BEATS, field) }
        if (expectedPlayStopBeats <= expectedPlayStartBeats) {
            throw InvalidParamsException("expectedPlayStopBeats must be greater than expectedPlayStartBeats")
        }
        if (expectedLoopLengthBeats <= 0.0 || expectedLoopLengthBeats > MAX_TIMELINE_BEATS) {
            throw InvalidParamsException(
                "expectedLoopLengthBeats must be greater than 0 and at most $MAX_TIMELINE_BEATS",
            )
        }
        requireInRange(
            expectedObservedNoteCount,
            0,
            SELECTED_LAUNCHER_NOTE_CAPACITY,
            "expectedObservedNoteCount",
        )
        if (!params.requiredBoolean("confirmDuplicateContent")) {
            throw InvalidParamsException("confirmDuplicateContent must be true")
        }

        val snapshot = readySceneSnapshot()
        val track = observedTrack(snapshot, trackIndex)
        requireTrackIdentity(track, trackIndex, expectedChannelId)
        requireSceneIdentity(observedScene(snapshot, sceneIndex), expectedSceneName)
        val pattern = observedLauncherPattern(track, sceneIndex)
        if (pattern.name != expectedClipName) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex name mismatch: expected '$expectedClipName' but found " +
                    "'${pattern.name}'",
            )
        }
        val selection = clipSelectionSnapshot()
        if (
            !selection.launcherExists || selection.launcherTrackIndex != trackIndex ||
            selection.launcherSceneIndex != sceneIndex
        ) {
            throw InvalidStateException(
                "Launcher clip $trackIndex:$sceneIndex is not selected; call launcher_prepare_clip first",
            )
        }
        val properties = selection.launcherProperties
        listOf(
            "playStartBeats" to (expectedPlayStartBeats to properties.playStartBeats),
            "playStopBeats" to (expectedPlayStopBeats to properties.playStopBeats),
            "loopStartBeats" to (expectedLoopStartBeats to properties.loopStartBeats),
            "loopLengthBeats" to (expectedLoopLengthBeats to properties.loopLengthBeats),
        ).forEach { (field, values) ->
            if (abs(values.first - values.second) > STEP_ALIGNMENT_TOLERANCE) {
                throw InvalidStateException(
                    "$field mismatch: expected ${values.first} but found ${values.second}",
                )
            }
        }
        if (properties.observedNoteCount != expectedObservedNoteCount) {
            throw InvalidStateException(
                "Observed note count mismatch: expected $expectedObservedNoteCount but found " +
                    "${properties.observedNoteCount}",
            )
        }
        if (properties.notesTruncated != expectedNotesTruncated) {
            throw InvalidStateException(
                "Note truncation state mismatch: expected $expectedNotesTruncated but found " +
                    "${properties.notesTruncated}",
            )
        }
        runProjectValue { clipCommands.duplicateLauncherContent() }
        return actionResult("clip_duplicate_launcher_content").apply {
            addProperty("trackIndex", trackIndex)
            addProperty("channelId", expectedChannelId)
            addProperty("sceneIndex", sceneIndex)
            addProperty("sceneName", expectedSceneName)
            addProperty("clipName", expectedClipName)
            addProperty("contentScope", "whole_clip")
            addProperty("previousPlayStartBeats", properties.playStartBeats)
            addProperty("previousPlayStopBeats", properties.playStopBeats)
            addProperty("previousLoopStartBeats", properties.loopStartBeats)
            addProperty("previousLoopLengthBeats", properties.loopLengthBeats)
            addProperty("observedNoteCountBefore", properties.observedNoteCount)
            addProperty("notesTruncatedBefore", properties.notesTruncated)
            addProperty("verificationRequired", true)
            addProperty("refreshRequired", true)
        }
    }

    private fun parseClipNoteAddresses(element: JsonElement?, stepSizeBeats: Double): List<ClipNoteAddress> {
        if (element == null) return emptyList()
        if (!element.isJsonArray) throw InvalidParamsException("clearNotes must be an array")
        return element.asJsonArray.mapIndexed { index, entry ->
            if (!entry.isJsonObject) throw InvalidParamsException("clearNotes[$index] must be an object")
            val value = entry.asJsonObject
            val unknown = value.keySet() - setOf("startBeat", "pitch", "channel")
            if (unknown.isNotEmpty()) {
                throw InvalidParamsException("clearNotes[$index] contains unknown fields: ${unknown.joinToString()}")
            }
            val step = beatToGridStep(
                value.requiredFiniteNumber("startBeat"),
                stepSizeBeats,
                "clearNotes[$index].startBeat",
            )
            val pitch = value.requiredInteger("pitch")
            val channel = value.optionalInteger("channel", 0)
            requireInRange(pitch, 0, 127, "clearNotes[$index].pitch")
            requireInRange(channel, 0, 15, "clearNotes[$index].channel")
            ClipNoteAddress(step, pitch, channel)
        }
    }

    private fun parseClipNoteMoves(element: JsonElement?, stepSizeBeats: Double): List<ClipNoteMove> {
        if (element == null) return emptyList()
        if (!element.isJsonArray) throw InvalidParamsException("moveNotes must be an array")
        return element.asJsonArray.mapIndexed { index, entry ->
            if (!entry.isJsonObject) throw InvalidParamsException("moveNotes[$index] must be an object")
            val value = entry.asJsonObject
            val allowed = setOf(
                "sourceStartBeat", "sourcePitch", "destinationStartBeat", "destinationPitch", "channel",
            )
            val unknown = value.keySet() - allowed
            if (unknown.isNotEmpty()) {
                throw InvalidParamsException("moveNotes[$index] contains unknown fields: ${unknown.joinToString()}")
            }
            val sourceStep = beatToGridStep(
                value.requiredFiniteNumber("sourceStartBeat"),
                stepSizeBeats,
                "moveNotes[$index].sourceStartBeat",
            )
            val destinationStep = beatToGridStep(
                value.requiredFiniteNumber("destinationStartBeat"),
                stepSizeBeats,
                "moveNotes[$index].destinationStartBeat",
            )
            val sourcePitch = value.requiredInteger("sourcePitch")
            val destinationPitch = value.requiredInteger("destinationPitch")
            val channel = value.optionalInteger("channel", 0)
            requireInRange(sourcePitch, 0, 127, "moveNotes[$index].sourcePitch")
            requireInRange(destinationPitch, 0, 127, "moveNotes[$index].destinationPitch")
            requireInRange(channel, 0, 15, "moveNotes[$index].channel")
            ClipNoteMove(sourceStep, sourcePitch, destinationStep, destinationPitch, channel)
        }
    }

    private fun parseClipNoteUpdates(element: JsonElement?, stepSizeBeats: Double): List<ClipNoteUpdate> {
        if (element == null) return emptyList()
        if (!element.isJsonArray) throw InvalidParamsException("updateNotes must be an array")
        return element.asJsonArray.mapIndexed { index, entry ->
            val label = "updateNotes[$index]"
            if (!entry.isJsonObject) throw InvalidParamsException("$label must be an object")
            val value = entry.asJsonObject
            val unknown = value.keySet() - CLIP_NOTE_UPDATE_FIELDS
            if (unknown.isNotEmpty()) {
                throw InvalidParamsException("$label contains unknown fields: ${unknown.joinToString()}")
            }
            if (value.keySet().none { it in CLIP_NOTE_UPDATE_WRITABLE_FIELDS }) {
                throw InvalidParamsException("$label must provide at least one writable note field")
            }
            val step = beatToGridStep(
                value.requiredFiniteNumber("startBeat"),
                stepSizeBeats,
                "$label.startBeat",
            )
            val pitch = value.requiredInteger("pitch")
            val channel = value.optionalInteger("channel", 0)
            requireInRange(pitch, 0, 127, "$label.pitch")
            requireInRange(channel, 0, 15, "$label.channel")
            val durationBeats = value.optionalFiniteNumber("durationBeats")
            if (durationBeats != null && (durationBeats <= 0.0 || durationBeats > MAX_NOTE_DURATION_BEATS)) {
                throw InvalidParamsException(
                    "$label.durationBeats must be greater than 0 and at most $MAX_NOTE_DURATION_BEATS",
                )
            }
            val velocityNormalized = value.optionalFiniteNumber("velocityNormalized")
            velocityNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "$label.velocityNormalized") }
            ClipNoteUpdate(
                address = ClipNoteAddress(step, pitch, channel),
                durationBeats = durationBeats,
                velocityNormalized = velocityNormalized,
                expression = parseNoteExpressionFields(label, value),
                chanceEnabled = value.optionalBoolean("chanceEnabled"),
                occurrenceEnabled = value.optionalBoolean("occurrenceEnabled"),
                recurrenceEnabled = value.optionalBoolean("recurrenceEnabled"),
                repeatEnabled = value.optionalBoolean("repeatEnabled"),
            )
        }
    }

    private fun normalizeDeviceId(provider: DeviceProvider, suppliedId: String): String = when (provider) {
        DeviceProvider.BITWIG -> try {
            UUID.fromString(suppliedId).toString()
        } catch (_: IllegalArgumentException) {
            throw InvalidParamsException("deviceId must be a UUID for provider bitwig")
        }
        DeviceProvider.VST2 -> {
            val value = try {
                if (suppliedId.startsWith("0x", ignoreCase = true)) {
                    suppliedId.substring(2).toLong(16)
                } else {
                    suppliedId.toLong()
                }
            } catch (_: NumberFormatException) {
                throw InvalidParamsException("deviceId must be a signed decimal or 0x hexadecimal VST2 ID")
            }
            if (value !in Int.MIN_VALUE.toLong()..UINT32_MAX) {
                throw InvalidParamsException("VST2 deviceId must fit in 32 bits")
            }
            value.toInt().toString()
        }
        DeviceProvider.VST3, DeviceProvider.CLAP -> suppliedId
    }

    private fun showSelectedArrangerClipInEditor(params: JsonObject): JsonObject {
        val validation = selectedArrangerClipGuard(
            params,
            SELECTED_ARRANGER_CLIP_GUARD_FIELDS,
            "arranger_clip_show_in_editor",
        )
        val acceptedChannelId = runProjectValue {
            clipCommands.showSelectedArrangerClipInEditor(validation.request)
        }
        return actionResult("arranger_clip_show_in_editor").apply {
            addSelectedArrangerClipTarget(validation, acceptedChannelId)
            addProperty("changesBitwigUi", true)
            addProperty("projectContentModified", false)
            addProperty("editorVisibilityObservable", false)
        }
    }

    private fun duplicateSelectedArrangerClipUnspecified(params: JsonObject): JsonObject {
        requireOnlyFields(
            params,
            SELECTED_ARRANGER_CLIP_DUPLICATE_FIELDS,
            "arranger_clip_duplicate_unspecified",
        )
        if (!params.requiredBoolean("confirmDuplicate")) {
            throw InvalidParamsException("confirmDuplicate must be true")
        }
        if (!params.requiredBoolean("confirmUnspecifiedDestination")) {
            throw InvalidParamsException(
                "confirmUnspecifiedDestination must be true because Clip.duplicate() does not document its target",
            )
        }
        val validation = selectedArrangerClipGuard(
            params,
            SELECTED_ARRANGER_CLIP_DUPLICATE_FIELDS,
            "arranger_clip_duplicate_unspecified",
        )
        val acceptedChannelId = runProjectValue {
            clipCommands.duplicateSelectedArrangerClipUnspecified(validation.request)
        }
        return actionResult("arranger_clip_duplicate_unspecified").apply {
            addSelectedArrangerClipTarget(validation, acceptedChannelId)
            addProperty("duplicateRequested", true)
            addProperty("projectContentCreated", true)
            addProperty("sourceClipStableIdSupported", false)
            addProperty("sourceClipNameObservable", false)
            addProperty("sourceTimelinePositionObservable", false)
            addProperty("destinationSemanticsDocumented", false)
            addProperty("destinationAddressObservableFromCommand", false)
            addProperty("inventoryRefreshPending", true)
        }
    }

    private fun setSelectedArrangerClipProperties(params: JsonObject): JsonObject {
        val name = params.optionalString("name")
        if (name != null) {
            if (name.isBlank()) throw InvalidParamsException("name must not be blank")
            requireMaxLength(name, MAX_OBJECT_NAME_LENGTH, "name")
            if (!params.optionalBoolean("confirmNameUnobservable", false)) {
                throw InvalidParamsException(
                    "confirmNameUnobservable must be true because API 25 cannot observe the selected Arranger " +
                        "Clip name",
                )
            }
        } else if (params.has("confirmNameUnobservable")) {
            throw InvalidParamsException("confirmNameUnobservable is only valid when name is provided")
        }
        val shuffleEnabled = params.optionalBoolean("shuffleEnabled")
        val accentNormalized = params.optionalFiniteNumber("accentNormalized")
        val playStartBeats = params.optionalFiniteNumber("playStartBeats")
        val playStopBeats = params.optionalFiniteNumber("playStopBeats")
        val loopEnabled = params.optionalBoolean("loopEnabled")
        val loopStartBeats = params.optionalFiniteNumber("loopStartBeats")
        val loopLengthBeats = params.optionalFiniteNumber("loopLengthBeats")
        val colorRed = params.optionalFiniteNumber("colorRed")
        val colorGreen = params.optionalFiniteNumber("colorGreen")
        val colorBlue = params.optionalFiniteNumber("colorBlue")
        val colorComponentCount = listOf(colorRed, colorGreen, colorBlue).count { it != null }
        if (colorComponentCount != 0 && colorComponentCount != 3) {
            throw InvalidParamsException("colorRed, colorGreen, and colorBlue must be provided together")
        }
        accentNormalized?.let { requireDoubleRange(it, 0.0, 1.0, "accentNormalized") }
        listOf(
            "colorRed" to colorRed,
            "colorGreen" to colorGreen,
            "colorBlue" to colorBlue,
        ).forEach { (field, value) -> value?.let { requireDoubleRange(it, 0.0, 1.0, field) } }
        listOf(
            "playStartBeats" to playStartBeats,
            "playStopBeats" to playStopBeats,
            "loopStartBeats" to loopStartBeats,
        ).forEach { (field, value) ->
            value?.let { requireDoubleRange(it, 0.0, MAX_TIMELINE_BEATS, field) }
        }
        loopLengthBeats?.let {
            if (it <= 0.0 || it > MAX_TIMELINE_BEATS) {
                throw InvalidParamsException("loopLengthBeats must be greater than 0 and at most $MAX_TIMELINE_BEATS")
            }
        }
        val modifiedFields = buildList {
            if (name != null) add("name")
            if (shuffleEnabled != null) add("shuffleEnabled")
            if (accentNormalized != null) add("accentNormalized")
            if (playStartBeats != null) add("playStartBeats")
            if (playStopBeats != null) add("playStopBeats")
            if (loopEnabled != null) add("loopEnabled")
            if (loopStartBeats != null) add("loopStartBeats")
            if (loopLengthBeats != null) add("loopLengthBeats")
            if (colorRed != null) add("colorRed")
            if (colorGreen != null) add("colorGreen")
            if (colorBlue != null) add("colorBlue")
        }
        if (modifiedFields.isEmpty()) {
            throw InvalidParamsException("At least one selected Arranger Clip property must be provided")
        }
        val validation = selectedArrangerClipGuard(
            params,
            SELECTED_ARRANGER_CLIP_PROPERTY_FIELDS,
            "arranger_clip_set_properties",
            requireContentGuard = true,
        )
        val resultingPlayStart = playStartBeats ?: validation.properties.playStartBeats
        val resultingPlayStop = playStopBeats ?: validation.properties.playStopBeats
        if ((playStartBeats != null || playStopBeats != null) && resultingPlayStop <= resultingPlayStart) {
            throw InvalidParamsException("Resulting playStopBeats must be greater than playStartBeats")
        }
        val update = ClipPropertiesUpdateRequest(
            name = name,
            shuffleEnabled = shuffleEnabled,
            accentNormalized = accentNormalized,
            playStartBeats = playStartBeats,
            playStopBeats = playStopBeats,
            loopEnabled = loopEnabled,
            loopStartBeats = loopStartBeats,
            loopLengthBeats = loopLengthBeats,
            colorRed = colorRed?.toFloat(),
            colorGreen = colorGreen?.toFloat(),
            colorBlue = colorBlue?.toFloat(),
        )
        val acceptedChannelId = runProjectValue {
            clipCommands.setSelectedArrangerProperties(validation.request, update)
        }
        return actionResult("arranger_clip_set_properties").apply {
            addSelectedArrangerClipTarget(validation, acceptedChannelId)
            add("modifiedFields", gson.toJsonTree(modifiedFields))
            add("changes", gson.toJsonTree(update))
            addProperty("nameObservableAfterWrite", false)
            addProperty("refreshRequired", true)
        }
    }

    private fun editSelectedArrangerClipNotes(params: JsonObject): JsonObject {
        val validation = selectedArrangerClipGuard(
            params,
            SELECTED_ARRANGER_CLIP_NOTE_EDIT_FIELDS,
            "arranger_clip_edit_notes",
            requireContentGuard = true,
            requireNoteGuard = true,
        )
        if (!validation.track.canHoldNoteData) {
            throw InvalidStateException("Selected arranger clip owner Track cannot hold note data")
        }
        val stepSizeBeats = checkNotNull(validation.request.expectedNoteGridStepSizeBeats)
        val clearNotes = parseClipNoteAddresses(params.get("clearNotes"), stepSizeBeats)
        val moveNotes = parseClipNoteMoves(params.get("moveNotes"), stepSizeBeats)
        val updateNotes = parseClipNoteUpdates(params.get("updateNotes"), stepSizeBeats)
        if (clearNotes.isEmpty() && moveNotes.isEmpty() && updateNotes.isEmpty()) {
            throw InvalidParamsException("At least one clearNotes, moveNotes, or updateNotes entry is required")
        }
        if (clearNotes.size + moveNotes.size + updateNotes.size > MAX_NOTES_PER_WRITE) {
            throw InvalidParamsException("A note edit may contain at most $MAX_NOTES_PER_WRITE operations")
        }
        val sourceKeys = mutableSetOf<Triple<Int, Int, Int>>()
        clearNotes.forEach { note ->
            if (!sourceKeys.add(Triple(note.channel, note.step, note.pitch))) {
                throw InvalidParamsException("Duplicate source note in clearNotes/moveNotes/updateNotes")
            }
        }
        moveNotes.forEach { move ->
            val source = Triple(move.channel, move.sourceStep, move.sourcePitch)
            val destination = Triple(move.channel, move.destinationStep, move.destinationPitch)
            if (source == destination) throw InvalidParamsException("A moved note must change step or pitch")
            if (!sourceKeys.add(source)) {
                throw InvalidParamsException("Duplicate source note in clearNotes/moveNotes/updateNotes")
            }
        }
        updateNotes.forEach { update ->
            val address = update.address
            if (!sourceKeys.add(Triple(address.channel, address.step, address.pitch))) {
                throw InvalidParamsException("Duplicate source note in clearNotes/moveNotes/updateNotes")
            }
        }
        val destinationKeys = mutableSetOf<Triple<Int, Int, Int>>()
        moveNotes.forEach { move ->
            val destination = Triple(move.channel, move.destinationStep, move.destinationPitch)
            if (!destinationKeys.add(destination)) {
                throw InvalidParamsException("moveNotes contains duplicate destinations")
            }
        }
        val observedKeys = validation.properties.notes.associateBy { Triple(it.channel, it.step, it.pitch) }
        sourceKeys.forEach { key ->
            if (key !in observedKeys) {
                throw InvalidStateException(
                    "Selected arranger source note channel=${key.first}, step=${key.second}, " +
                        "pitch=${key.third} is not observed",
                )
            }
        }
        if (moveNotes.isNotEmpty() && validation.properties.notesTruncated) {
            throw InvalidStateException(
                "Cannot prove selected arranger note move destinations are empty because the note snapshot is truncated",
            )
        }
        destinationKeys.forEach { key ->
            if (key in observedKeys) {
                throw InvalidStateException(
                    "Selected arranger note move destination channel=${key.first}, step=${key.second}, " +
                        "pitch=${key.third} is occupied",
                )
            }
        }
        val request = ClipNoteEditRequest(stepSizeBeats, clearNotes, moveNotes, updateNotes)
        val acceptedChannelId = runProjectValue {
            clipCommands.editSelectedArrangerNotes(validation.request, request)
        }
        return actionResult("arranger_clip_edit_notes").apply {
            addSelectedArrangerClipTarget(validation, acceptedChannelId)
            addProperty("stepSizeBeats", stepSizeBeats)
            addProperty("clearedNoteCount", clearNotes.size)
            addProperty("movedNoteCount", moveNotes.size)
            addProperty("updatedNoteCount", updateNotes.size)
            addProperty("noteSnapshotWindowLimited", true)
            addProperty("refreshRequired", true)
        }
    }

    private fun transformSelectedArrangerClip(params: JsonObject): JsonObject {
        val transposeSemitones = params.optionalInteger("transposeSemitones")
        val quantizeAmount = params.optionalFiniteNumber("quantizeAmount")
        transposeSemitones?.let {
            requireInRange(it, -127, 127, "transposeSemitones")
            if (it == 0) throw InvalidParamsException("transposeSemitones must not be zero")
        }
        quantizeAmount?.let {
            if (it <= 0.0 || it > 1.0) {
                throw InvalidParamsException("quantizeAmount must be greater than 0 and at most 1")
            }
        }
        if (transposeSemitones == null && quantizeAmount == null) {
            throw InvalidParamsException("At least one of transposeSemitones or quantizeAmount must be provided")
        }
        if (!params.requiredBoolean("confirmTransform")) {
            throw InvalidParamsException("confirmTransform must be true")
        }
        val validation = selectedArrangerClipGuard(
            params,
            SELECTED_ARRANGER_CLIP_TRANSFORM_FIELDS,
            "arranger_clip_transform",
            requireContentGuard = true,
            requireNoteGuard = true,
        )
        if (!validation.track.canHoldNoteData) {
            throw InvalidStateException("Selected arranger clip owner Track cannot hold note data")
        }
        val stepSizeBeats = checkNotNull(validation.request.expectedNoteGridStepSizeBeats)
        val acceptedChannelId = runProjectValue {
            clipCommands.transformSelectedArrangerClip(
                validation.request,
                LauncherClipTransformRequest(stepSizeBeats, transposeSemitones, quantizeAmount),
            )
        }
        return actionResult("arranger_clip_transform").apply {
            addSelectedArrangerClipTarget(validation, acceptedChannelId)
            transposeSemitones?.let { addProperty("transposeSemitones", it) }
            quantizeAmount?.let { addProperty("quantizeAmount", it) }
            addProperty("quantizeStepSizeBeats", stepSizeBeats)
            addProperty("entireClip", true)
            addProperty("noteLengthsPreservedByQuantize", quantizeAmount != null)
            addProperty("noteSnapshotMayBeWindowed", true)
            addProperty("refreshRequired", true)
        }
    }

    private fun duplicateSelectedArrangerClipContent(params: JsonObject): JsonObject {
        if (!params.requiredBoolean("confirmDuplicateContent")) {
            throw InvalidParamsException("confirmDuplicateContent must be true")
        }
        val validation = selectedArrangerClipGuard(
            params,
            SELECTED_ARRANGER_CLIP_DUPLICATE_CONTENT_FIELDS,
            "arranger_clip_duplicate_content",
            requireContentGuard = true,
        )
        val acceptedChannelId = runProjectValue {
            clipCommands.duplicateSelectedArrangerContent(validation.request)
        }
        return actionResult("arranger_clip_duplicate_content").apply {
            addSelectedArrangerClipTarget(validation, acceptedChannelId)
            addProperty("contentScope", "whole_clip")
            addProperty("supportsMidiOrAudioContent", true)
            addProperty("resultingContentRangeDocumented", false)
            addProperty("verificationRequired", true)
            addProperty("refreshRequired", true)
        }
    }

    private fun selectedArrangerClipGuard(
        params: JsonObject,
        allowedFields: Set<String>,
        operation: String,
        requireContentGuard: Boolean = false,
        requireNoteGuard: Boolean = false,
    ): SelectedArrangerClipValidation {
        requireOnlyFields(params, allowedFields, operation)
        if (!params.requiredBoolean("confirmSelectionIdentityLimited")) {
            throw InvalidParamsException(
                "confirmSelectionIdentityLimited must be true because API 25 exposes no Arranger Clip ID, name, " +
                    "or timeline position",
            )
        }
        val request = SelectedArrangerClipGuardRequest(
            expectedProjectName = params.requiredString("expectedProjectName"),
            expectedTrackChannelId = params.requiredNonBlankString("expectedTrackChannelId"),
            expectedTrackName = params.requiredString("expectedTrackName"),
            expectedTrackPosition = params.requiredInteger("expectedTrackPosition"),
            expectedPlayStartBeats = params.requiredFiniteNumber("expectedPlayStartBeats"),
            expectedPlayStopBeats = params.requiredFiniteNumber("expectedPlayStopBeats"),
            expectedLoopEnabled = params.requiredBoolean("expectedLoopEnabled"),
            expectedLoopStartBeats = params.requiredFiniteNumber("expectedLoopStartBeats"),
            expectedLoopLengthBeats = params.requiredFiniteNumber("expectedLoopLengthBeats"),
            expectedColorRed = params.requiredFiniteNumber("expectedColorRed").toFloat(),
            expectedColorGreen = params.requiredFiniteNumber("expectedColorGreen").toFloat(),
            expectedColorBlue = params.requiredFiniteNumber("expectedColorBlue").toFloat(),
            expectedShuffleEnabled = if (requireContentGuard) {
                params.requiredBoolean("expectedShuffleEnabled")
            } else {
                null
            },
            expectedAccentNormalized = if (requireContentGuard) {
                params.requiredFiniteNumber("expectedAccentNormalized")
            } else {
                null
            },
            expectedNoteGridStepSizeBeats = if (requireNoteGuard) {
                params.requiredFiniteNumber("expectedNoteGridStepSizeBeats")
            } else {
                null
            },
            expectedObservedNoteCount = if (requireNoteGuard) {
                params.requiredInteger("expectedObservedNoteCount")
            } else {
                null
            },
            expectedNotesTruncated = if (requireNoteGuard) {
                params.requiredBoolean("expectedNotesTruncated")
            } else {
                null
            },
        )
        requireMaxLength(request.expectedProjectName, MAX_OBJECT_NAME_LENGTH, "expectedProjectName")
        requireMaxLength(request.expectedTrackChannelId, MAX_DEVICE_ID_LENGTH, "expectedTrackChannelId")
        requireMaxLength(request.expectedTrackName, MAX_OBJECT_NAME_LENGTH, "expectedTrackName")
        requireInRange(request.expectedTrackPosition, -1, MAX_TRACK_INSERT_POSITION, "expectedTrackPosition")
        listOf(
            "expectedColorRed" to request.expectedColorRed.toDouble(),
            "expectedColorGreen" to request.expectedColorGreen.toDouble(),
            "expectedColorBlue" to request.expectedColorBlue.toDouble(),
        ).forEach { (name, value) -> requireDoubleRange(value, 0.0, 1.0, name) }
        request.expectedAccentNormalized?.let {
            requireDoubleRange(it, 0.0, 1.0, "expectedAccentNormalized")
        }
        request.expectedNoteGridStepSizeBeats?.let {
            requireDoubleRange(
                it,
                MIN_CLIP_STEP_SIZE_BEATS,
                MAX_CLIP_STEP_SIZE_BEATS,
                "expectedNoteGridStepSizeBeats",
            )
        }
        request.expectedObservedNoteCount?.let {
            requireInRange(it, 0, SELECTED_LAUNCHER_NOTE_CAPACITY, "expectedObservedNoteCount")
        }

        val project = readyProjectSnapshot()
        if (project.projectName != request.expectedProjectName) {
            throw InvalidStateException(
                "Project name mismatch: expected '${request.expectedProjectName}' but found '${project.projectName}'",
            )
        }
        val selection = clipSelectionSnapshot()
        if (!selection.arrangerExists) throw InvalidStateException("No selected arranger clip")
        val track = selection.arrangerTrack
        if (!track.exists || track.channelId.isBlank()) {
            throw InvalidStateException("Selected arranger clip owner track identity is not ready yet")
        }
        if (track.channelId != request.expectedTrackChannelId) {
            throw InvalidStateException(
                "Selected arranger clip owner channelId mismatch: expected '${request.expectedTrackChannelId}' " +
                    "but found '${track.channelId}'",
            )
        }
        if (track.name != request.expectedTrackName) {
            throw InvalidStateException(
                "Selected arranger clip owner name mismatch: expected '${request.expectedTrackName}' but found " +
                    "'${track.name}'",
            )
        }
        if (track.position != request.expectedTrackPosition) {
            throw InvalidStateException(
                "Selected arranger clip owner position mismatch: expected ${request.expectedTrackPosition} but found " +
                    track.position,
            )
        }
        val properties = selection.arrangerProperties
        requireSelectedArrangerClipProperty("playStartBeats", properties.playStartBeats, request.expectedPlayStartBeats)
        requireSelectedArrangerClipProperty("playStopBeats", properties.playStopBeats, request.expectedPlayStopBeats)
        if (properties.loopEnabled != request.expectedLoopEnabled) {
            throw InvalidStateException(
                "Selected arranger clip loopEnabled mismatch: expected ${request.expectedLoopEnabled} but found " +
                    properties.loopEnabled,
            )
        }
        requireSelectedArrangerClipProperty("loopStartBeats", properties.loopStartBeats, request.expectedLoopStartBeats)
        requireSelectedArrangerClipProperty(
            "loopLengthBeats",
            properties.loopLengthBeats,
            request.expectedLoopLengthBeats,
        )
        requireSelectedArrangerClipProperty(
            "colorRed",
            properties.colorRed.toDouble(),
            request.expectedColorRed.toDouble(),
        )
        requireSelectedArrangerClipProperty(
            "colorGreen",
            properties.colorGreen.toDouble(),
            request.expectedColorGreen.toDouble(),
        )
        requireSelectedArrangerClipProperty(
            "colorBlue",
            properties.colorBlue.toDouble(),
            request.expectedColorBlue.toDouble(),
        )
        request.expectedShuffleEnabled?.let { expected ->
            if (properties.shuffleEnabled != expected) {
                throw InvalidStateException(
                    "Selected arranger clip shuffleEnabled mismatch: expected $expected but found " +
                        properties.shuffleEnabled,
                )
            }
        }
        request.expectedAccentNormalized?.let { expected ->
            requireSelectedArrangerClipProperty("accentNormalized", properties.accentNormalized, expected)
        }
        request.expectedNoteGridStepSizeBeats?.let { expected ->
            requireSelectedArrangerClipProperty(
                "noteGridStepSizeBeats",
                properties.noteGridStepSizeBeats,
                expected,
            )
        }
        request.expectedObservedNoteCount?.let { expected ->
            if (properties.observedNoteCount != expected) {
                throw InvalidStateException(
                    "Selected arranger clip observedNoteCount mismatch: expected $expected but found " +
                        properties.observedNoteCount,
                )
            }
        }
        request.expectedNotesTruncated?.let { expected ->
            if (properties.notesTruncated != expected) {
                throw InvalidStateException(
                    "Selected arranger clip notesTruncated mismatch: expected $expected but found " +
                        properties.notesTruncated,
                )
            }
        }
        return SelectedArrangerClipValidation(request, track, properties)
    }

    private fun requireSelectedArrangerClipProperty(name: String, actual: Double, expected: Double) {
        if (abs(actual - expected) > SELECTED_CLIP_PROPERTY_TOLERANCE) {
            throw InvalidStateException(
                "Selected arranger clip $name mismatch: expected $expected but found $actual",
            )
        }
    }

    private fun JsonObject.addSelectedArrangerClipTarget(
        validation: SelectedArrangerClipValidation,
        acceptedChannelId: String,
    ) {
        addProperty("projectName", validation.request.expectedProjectName)
        addProperty("trackChannelId", acceptedChannelId)
        addProperty("trackName", validation.track.name)
        addProperty("trackPosition", validation.track.position)
        addProperty("trackType", validation.track.trackType)
        add("guardedProperties", gson.toJsonTree(validation.properties))
        addProperty("selectionIdentityLimited", true)
        addProperty("clipStableIdSupported", false)
        addProperty("clipNameObservable", false)
        addProperty("timelinePositionObservable", false)
    }

    private fun writeSelectedArrangerClipNotes(params: JsonObject): JsonObject {
        val writeMode = params.requiredString("writeMode").lowercase()
        val replaceExisting = when (writeMode) {
            "append" -> false
            "replace_all" -> true
            else -> throw InvalidParamsException("writeMode must be append or replace_all")
        }
        val confirmClearAllNotes = params.optionalBoolean("confirmClearAllNotes")
        if (replaceExisting && confirmClearAllNotes != true) {
            throw InvalidParamsException(
                "confirmClearAllNotes must be true for replace_all because official Clip.clearSteps() removes all " +
                    "notes in the grid",
            )
        }
        if (!replaceExisting && confirmClearAllNotes != null) {
            throw InvalidParamsException("confirmClearAllNotes is only valid for writeMode=replace_all")
        }
        val validation = selectedArrangerClipGuard(
            params,
            SELECTED_ARRANGER_CLIP_NOTE_WRITE_FIELDS,
            "arranger_clip_write_notes",
            requireContentGuard = true,
            requireNoteGuard = true,
        )
        if (!validation.track.canHoldNoteData) {
            throw InvalidStateException("Selected arranger clip owner Track cannot hold note data")
        }
        val stepSizeBeats = checkNotNull(validation.request.expectedNoteGridStepSizeBeats)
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
        val baseNotes = notesArray.mapIndexed { index, element ->
            parseNoteTuple(index, element, stepSizeBeats, defaultVelocity, defaultChannel)
        }
        val targetKeys = mutableSetOf<Triple<Int, Int, Int>>()
        baseNotes.forEachIndexed { index, note ->
            if (!targetKeys.add(Triple(note.channel, note.step, note.pitch))) {
                throw InvalidParamsException(
                    "notes[$index] duplicates another target channel=${note.channel}, step=${note.step}, " +
                        "pitch=${note.pitch}; official Clip.setStep() would overwrite it",
                )
            }
        }
        val expressions = parseNoteExpressions(params, baseNotes.size)
        val notes = baseNotes.mapIndexed { index, note -> note.copy(expression = expressions[index]) }
        if (!replaceExisting) {
            if (validation.properties.notesTruncated) {
                throw InvalidStateException(
                    "append requires notesTruncated=false so every target cell can be proven empty",
                )
            }
            val occupied = validation.properties.notes.associateBy { Triple(it.channel, it.step, it.pitch) }
            targetKeys.firstOrNull { it in occupied }?.let { key ->
                throw InvalidStateException(
                    "Selected arranger note target channel=${key.first}, step=${key.second}, pitch=${key.third} " +
                        "is occupied; use local edit or explicitly confirmed replace_all",
                )
            }
        }
        val request = ClipWriteRequest(ClipTarget.ARRANGER, stepSizeBeats, replaceExisting, notes)
        val acceptedChannelId = runProjectValue {
            clipCommands.writeSelectedArrangerNotes(
                validation.request,
                request,
                confirmClearAllNotes == true,
            )
        }
        return actionResult("arranger_clip_write_notes").apply {
            addSelectedArrangerClipTarget(validation, acceptedChannelId)
            addProperty("writeMode", writeMode)
            addProperty("noteCount", notes.size)
            addProperty("expressionCount", expressions.size)
            addProperty("stepSizeBeats", stepSizeBeats)
            addProperty("destinationCellsVerifiedEmpty", !replaceExisting)
            addProperty("clearAllNotesRequested", replaceExisting)
            addProperty("clearAllNotesConfirmed", confirmClearAllNotes == true)
            addProperty("officialSetStepOverwritesExisting", true)
            addProperty("officialClearStepsScope", "all_notes_in_grid")
            addProperty("unobservedNotesMayBeCleared", replaceExisting && validation.properties.notesTruncated)
            addProperty("refreshRequired", true)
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
        val baseNotes = notesArray.mapIndexed { index, element ->
            parseNoteTuple(index, element, stepSizeBeats, defaultVelocity, defaultChannel)
        }
        val expressions = parseNoteExpressions(params, baseNotes.size)
        val notes = baseNotes.mapIndexed { index, note -> note.copy(expression = expressions[index]) }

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
            addProperty("expressionCount", expressions.size)
        }
    }

    private fun parseNoteExpressions(params: JsonObject, noteCount: Int): Map<Int, NoteExpression> {
        val element = params.get("noteExpressions") ?: return emptyMap()
        if (!element.isJsonArray) throw InvalidParamsException("noteExpressions must be an array")
        val array = element.asJsonArray
        if (array.size() > noteCount) {
            throw InvalidParamsException("noteExpressions cannot contain more entries than notes")
        }
        val result = linkedMapOf<Int, NoteExpression>()
        array.forEachIndexed { expressionIndex, entry ->
            if (!entry.isJsonObject) {
                throw InvalidParamsException("noteExpressions[$expressionIndex] must be an object")
            }
            val objectValue = entry.asJsonObject
            val unknownFields = objectValue.keySet() - NOTE_EXPRESSION_FIELDS
            if (unknownFields.isNotEmpty()) {
                throw InvalidParamsException(
                    "noteExpressions[$expressionIndex] contains unknown fields: ${unknownFields.joinToString()}",
                )
            }
            val noteIndex = objectValue.requiredInteger("noteIndex")
            requireInRange(noteIndex, 0, noteCount - 1, "noteExpressions[$expressionIndex].noteIndex")
            if (result.containsKey(noteIndex)) {
                throw InvalidParamsException("noteExpressions contains duplicate noteIndex $noteIndex")
            }
            result[noteIndex] = parseNoteExpression(expressionIndex, objectValue)
        }
        return result
    }

    private fun parseNoteExpression(index: Int, value: JsonObject): NoteExpression {
        val label = "noteExpressions[$index]"
        if (value.keySet().none { it != "noteIndex" }) {
            throw InvalidParamsException("$label must provide at least one expression field")
        }
        return parseNoteExpressionFields(label, value)
    }

    private fun parseNoteExpressionFields(label: String, value: JsonObject): NoteExpression {
        val releaseVelocity = value.optionalFiniteNumber("releaseVelocityNormalized")
        val velocitySpread = value.optionalFiniteNumber("velocitySpread")
        val pan = value.optionalFiniteNumber("pan")
        val timbre = value.optionalFiniteNumber("timbre")
        val pressure = value.optionalFiniteNumber("pressure")
        val gain = value.optionalFiniteNumber("gain")
        val transpose = value.optionalFiniteNumber("transpose")
        val chance = value.optionalFiniteNumber("chance")
        val occurrence = value.optionalString("occurrence")?.uppercase()
        val recurrenceLength = value.optionalInteger("recurrenceLength")
        val recurrenceMask = value.optionalInteger("recurrenceMask")
        val repeatCount = value.optionalInteger("repeatCount")
        val repeatCurve = value.optionalFiniteNumber("repeatCurve")
        val repeatVelocityEnd = value.optionalFiniteNumber("repeatVelocityEnd")
        val repeatVelocityCurve = value.optionalFiniteNumber("repeatVelocityCurve")
        val muted = value.optionalBoolean("muted")
        listOf(
            "releaseVelocityNormalized" to releaseVelocity,
            "velocitySpread" to velocitySpread,
            "pressure" to pressure,
            "gain" to gain,
            "chance" to chance,
        ).forEach { (name, fieldValue) ->
            fieldValue?.let { requireDoubleRange(it, 0.0, 1.0, "$label.$name") }
        }
        pan?.let { requireDoubleRange(it, -1.0, 1.0, "$label.pan") }
        timbre?.let { requireDoubleRange(it, -1.0, 1.0, "$label.timbre") }
        transpose?.let { requireDoubleRange(it, -96.0, 96.0, "$label.transpose") }
        repeatCurve?.let { requireDoubleRange(it, -1.0, 1.0, "$label.repeatCurve") }
        repeatVelocityEnd?.let {
            requireDoubleRange(it, -1.0, 1.0, "$label.repeatVelocityEnd")
        }
        repeatVelocityCurve?.let {
            requireDoubleRange(it, -1.0, 1.0, "$label.repeatVelocityCurve")
        }
        occurrence?.let {
            if (it !in NOTE_OCCURRENCES) {
                throw InvalidParamsException("$label.occurrence must be one of ${NOTE_OCCURRENCES.joinToString()}")
            }
        }
        if ((recurrenceLength == null) != (recurrenceMask == null)) {
            throw InvalidParamsException("$label.recurrenceLength and recurrenceMask must be provided together")
        }
        recurrenceLength?.let { requireInRange(it, 1, 8, "$label.recurrenceLength") }
        if (recurrenceLength != null && recurrenceMask != null) {
            val maximumMask = (1 shl recurrenceLength) - 1
            requireInRange(recurrenceMask, 0, maximumMask, "$label.recurrenceMask")
        }
        repeatCount?.let { requireInRange(it, -127, 127, "$label.repeatCount") }
        return NoteExpression(
            releaseVelocityNormalized = releaseVelocity,
            velocitySpread = velocitySpread,
            pan = pan,
            timbre = timbre,
            pressure = pressure,
            gain = gain,
            transpose = transpose,
            chance = chance,
            occurrence = occurrence,
            recurrenceLength = recurrenceLength,
            recurrenceMask = recurrenceMask,
            repeatCount = repeatCount,
            repeatCurve = repeatCurve,
            repeatVelocityEnd = repeatVelocityEnd,
            repeatVelocityCurve = repeatVelocityCurve,
            muted = muted,
        )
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

        val step = beatToGridStep(startBeat, stepSizeBeats, "notes[$index] startBeat")
        return MidiNoteEvent(step, pitch, velocity, durationBeats, channel)
    }

    private fun beatToGridStep(startBeat: Double, stepSizeBeats: Double, label: String): Int {
        if (startBeat < 0.0) throw InvalidParamsException("$label must be non-negative")
        val exactStep = startBeat / stepSizeBeats
        val roundedStep = round(exactStep)
        if (abs(exactStep - roundedStep) > STEP_ALIGNMENT_TOLERANCE) {
            throw InvalidParamsException("$label must align to stepSizeBeats")
        }
        if (roundedStep < 0.0 || roundedStep >= CLIP_GRID_STEPS.toDouble()) {
            throw InvalidParamsException("$label exceeds the $CLIP_GRID_STEPS-step clip grid")
        }
        return roundedStep.toInt()
    }

    private fun runAction(action: String, command: () -> Unit): JsonObject {
        command()
        return actionResult(action)
    }

    private fun runProjectAction(action: String, command: () -> Unit): JsonObject {
        runProjectValue {
            command()
            Unit
        }
        return actionResult(action)
    }

    private fun <T> runProjectValue(command: () -> T): T = try {
        command()
    } catch (error: IllegalStateException) {
        throw InvalidStateException(error.message ?: "Project target is no longer available")
    }

    private fun readyProjectSnapshot(): ProjectSnapshot = projectSnapshot().also {
        if (!it.ready) throw InvalidStateException("Project inventory is not ready yet")
    }

    private fun readySceneSnapshot(): ProjectSnapshot = readyProjectSnapshot().also {
        if (!it.scenesReady) throw InvalidStateException("Project scene inventory is not ready yet")
    }

    private fun readyCueMarkerSnapshot(): ProjectSnapshot = projectSnapshot().also {
        if (!it.cueMarkersReady) throw InvalidStateException("Cue marker inventory is not ready yet")
    }

    private fun readyMasterSnapshot(expectedChannelId: String): MasterTrackSnapshot {
        val master = readyMasterSnapshot(readyProjectSnapshot())
        if (master.channelId != expectedChannelId) {
            throw InvalidStateException(
                "Master channelId mismatch: expected $expectedChannelId but found ${master.channelId}",
            )
        }
        return master
    }

    private fun readyMasterSnapshot(snapshot: ProjectSnapshot): MasterTrackSnapshot {
        val master = snapshot.master
        if (!master.ready || !master.exists || master.channelId.isBlank()) {
            throw InvalidStateException("Master track is not ready yet")
        }
        return master
    }

    private fun observedTrack(snapshot: ProjectSnapshot, trackIndex: Int): ProjectTrackSnapshot =
        snapshot.tracks.firstOrNull { it.observedBankIndex == trackIndex }
            ?: throw InvalidStateException("Track $trackIndex is not available in the observed track window")

    private fun requireTrackIdentity(track: ProjectTrackSnapshot, trackIndex: Int, expectedChannelId: String) {
        if (track.channelId.isBlank()) {
            throw InvalidStateException("Track $trackIndex channel identity is not ready yet")
        }
        if (track.channelId != expectedChannelId) {
            throw InvalidStateException(
                "Track $trackIndex channelId mismatch: expected $expectedChannelId but found ${track.channelId}",
            )
        }
    }

    private fun observedScene(snapshot: ProjectSnapshot, sceneIndex: Int): ProjectSceneSnapshot =
        snapshot.scenes.firstOrNull { it.observedBankIndex == sceneIndex }
            ?: throw InvalidStateException("Scene $sceneIndex is not available in the observed scene window")

    private fun requireCueMarkerIdentity(
        snapshot: ProjectSnapshot,
        request: CueMarkerAddressRequest,
    ): ProjectCueMarkerSnapshot {
        val marker = snapshot.cueMarkers.firstOrNull { it.observedBankIndex == request.markerIndex }
            ?: throw InvalidStateException(
                "Cue marker ${request.markerIndex} is not available in the observed cue marker window",
            )
        if (marker.name != request.expectedName) {
            throw InvalidStateException(
                "Cue marker ${request.markerIndex} name mismatch: expected '${request.expectedName}' " +
                    "but found '${marker.name}'",
            )
        }
        if (abs(marker.positionBeats - request.expectedPositionBeats) > CUE_MARKER_POSITION_TOLERANCE) {
            throw InvalidStateException(
                "Cue marker ${request.markerIndex} position mismatch: expected " +
                    "${request.expectedPositionBeats} but found ${marker.positionBeats}",
            )
        }
        return marker
    }

    private fun requireSceneIdentity(scene: ProjectSceneSnapshot, expectedName: String) {
        if (scene.name != expectedName) {
            throw InvalidStateException(
                "Scene ${scene.observedBankIndex} name mismatch: expected '$expectedName' but found '${scene.name}'",
            )
        }
    }

    private fun sceneTargetRequest(params: JsonObject): SceneTargetRequest {
        val sceneIndex = params.requiredInteger("sceneIndex")
        requireInRange(sceneIndex, 0, PROJECT_SCENE_CAPACITY - 1, "sceneIndex")
        val expectedName = params.requiredString("expectedName")
        requireMaxLength(expectedName, MAX_OBJECT_NAME_LENGTH, "expectedName")
        return SceneTargetRequest(sceneIndex, expectedName)
    }

    private fun trackAddressRequest(params: JsonObject): TrackAddressRequest {
        val trackIndex = params.requiredInteger("trackIndex")
        requireInRange(trackIndex, 0, PROJECT_TRACK_CAPACITY - 1, "trackIndex")
        return TrackAddressRequest(trackIndex, params.requiredNonBlankString("expectedChannelId"))
    }

    private fun sceneRenameRequest(params: JsonObject): SceneRenameRequest {
        val target = sceneTargetRequest(params)
        val name = params.requiredNonBlankString("name")
        requireMaxLength(name, MAX_OBJECT_NAME_LENGTH, "name")
        return SceneRenameRequest(target.sceneIndex, target.expectedName, name)
    }

    private fun actionResult(action: String) = JsonObject().apply {
        addProperty("accepted", true)
        addProperty("action", action)
    }

    private fun requiredRgbColor(params: JsonObject): Triple<Float, Float, Float> {
        val red = params.requiredFiniteNumber("red")
        val green = params.requiredFiniteNumber("green")
        val blue = params.requiredFiniteNumber("blue")
        requireDoubleRange(red, 0.0, 1.0, "red")
        requireDoubleRange(green, 0.0, 1.0, "green")
        requireDoubleRange(blue, 0.0, 1.0, "blue")
        return Triple(red.toFloat(), green.toFloat(), blue.toFloat())
    }

    private fun colorActionResult(
        action: String,
        channelId: String,
        red: Float,
        green: Float,
        blue: Float,
    ) = actionResult(action).apply {
        addProperty("channelId", channelId)
        add("modifiedFields", gson.toJsonTree(listOf("red", "green", "blue")))
        add("color", rgbColorObject(red, green, blue))
    }

    private fun rgbColorObject(red: Float, green: Float, blue: Float) = JsonObject().apply {
        addProperty("red", red)
        addProperty("green", green)
        addProperty("blue", blue)
    }

    private fun capabilitiesResult() = JsonObject().apply {
        add("methods", gson.toJsonTree(METHODS))
        addProperty("protocol", "json")
        addProperty("network", "bitwig-remote-socket")
        addProperty("requestFraming", "uint32-be-length-prefixed")
        addProperty("responseFraming", "newline-delimited")
        addProperty("port", boundPort())
        addProperty("trackContentFilter", "all_channels")
        addProperty("masterTrackObservedSeparately", true)
        addProperty("trackBankPagingSupported", true)
        addProperty("sceneBankPagingSupported", true)
        addProperty("bankPagingChangesProjectContent", false)
        add("projectCueSnapshotFields", gson.toJsonTree(PROJECT_CUE_SNAPSHOT_FIELDS))
        add("projectCueWritableFields", gson.toJsonTree(PROJECT_CUE_WRITABLE_FIELDS))
        add("projectGlobalTrackStateFields", gson.toJsonTree(PROJECT_GLOBAL_TRACK_STATE_FIELDS))
        addProperty("projectGlobalTrackStateClearSupported", true)
        add("grooveSnapshotFields", gson.toJsonTree(GROOVE_SNAPSHOT_FIELDS))
        add("grooveWritableFields", gson.toJsonTree(GROOVE_WRITABLE_FIELDS))
        addProperty("createSceneFromPlayingLauncherClipsSupported", true)
        addProperty("returnAllToArrangementSupported", true)
        addProperty("arrangerClipEnumerationSupported", false)
        addProperty("selectedClipOwnerTrackSnapshotSupported", true)
        add("selectedClipOwnerTrackSnapshotFields", gson.toJsonTree(SELECTED_CLIP_TRACK_SNAPSHOT_FIELDS))
        addProperty("selectedArrangerClipShowInEditorSupported", true)
        addProperty("selectedArrangerClipDuplicateSupported", true)
        addProperty("selectedArrangerClipPropertyWriteSupported", true)
        add("selectedArrangerClipWritableProperties", gson.toJsonTree(ARRANGER_CLIP_PROPERTY_WRITABLE_FIELDS))
        addProperty("selectedArrangerClipNoteObservationSupported", true)
        addProperty("selectedArrangerClipNoteObservationStepCapacity", CLIP_GRID_STEPS)
        addProperty("selectedArrangerClipNoteObservationNoteCapacity", SELECTED_LAUNCHER_NOTE_CAPACITY)
        addProperty("selectedArrangerClipNoteLocalEditSupported", true)
        addProperty("selectedArrangerClipTransposeSupported", true)
        addProperty("selectedArrangerClipQuantizeSupported", true)
        addProperty("selectedArrangerClipDuplicateContentSupported", true)
        addProperty("selectedArrangerClipDuplicateContentSupportsAudio", true)
        addProperty("selectedArrangerClipDuplicateContentResultRangeDocumented", false)
        addProperty("selectedArrangerClipGuardedBatchNoteWriteSupported", true)
        add("selectedArrangerClipBatchNoteWriteModes", gson.toJsonTree(GUARDED_CLIP_NOTE_WRITE_MODES))
        addProperty("selectedArrangerClipAppendRequiresCompleteNoteSnapshot", true)
        addProperty("selectedArrangerClipReplaceAllRequiresClearConfirmation", true)
        addProperty("officialClipSetStepOverwritesExistingNotes", true)
        addProperty("legacySelectedClipNoteWriteSupported", true)
        addProperty("selectedArrangerClipStableIdSupported", false)
        addProperty("selectedArrangerClipNameSnapshotSupported", false)
        addProperty("selectedArrangerClipTimelinePositionSnapshotSupported", false)
        addProperty("selectedArrangerClipDuplicateDestinationDocumented", false)
        addProperty("selectedArrangerClipOperationsRequireLimitedIdentityConfirmation", true)
        addProperty("projectUndoRedoSupported", true)
        addProperty("applicationActionCatalogSupported", true)
        addProperty("applicationActionCatalogComplete", true)
        addProperty("applicationActionInvokeSupported", true)
        addProperty("applicationActionInvokeUiContextDependent", true)
        addProperty("applicationActionInvokeRequiresExactIdentity", true)
        addProperty("sceneStableIdSupported", false)
        addProperty("sceneColorSnapshotSupported", true)
        addProperty("sceneColorWriteSupported", true)
        addProperty("sceneSelectedInEditorSnapshotSupported", true)
        addProperty("sceneSelectInEditorSupported", true)
        addProperty("sceneShowInEditorSupported", true)
        addProperty("sceneBatchCopySupported", true)
        addProperty("sceneBatchMoveSupported", true)
        addProperty("sceneBatchTransferRequiresCompleteInventory", true)
        addProperty("sceneBatchTransferUsesSingleOfficialInsertionPointCall", true)
        addProperty("sceneBatchTransferOfficialCallReportsSuccess", false)
        addProperty("sceneBatchTransferReturnsResultAddresses", false)
        addProperty("sceneBatchTransferVarargOrderGuaranteeDocumented", false)
        addProperty("sceneBatchTransferTransactionalRollbackSupported", false)
        addProperty("sceneEditorOperationsChangeBitwigUi", true)
        addProperty("cueMarkerStableIdSupported", false)
        addProperty("trackRoutingEndpointEnumerationSupported", false)
        addProperty("trackRoutingEndpointWriteSupported", false)
        addProperty("trackRoutingWriteSupported", false)
        addProperty("trackPerformanceRoutingWriteSupported", true)
        addProperty("trackGroupExpandedSnapshotSupported", true)
        addProperty("trackGroupExpandedWriteSupported", true)
        addProperty("trackGroupExpandedWriteRequiresGroupTrack", true)
        addProperty("trackEditorSelectionSnapshotSupported", true)
        addProperty("trackMixerSelectionSnapshotSupported", true)
        addProperty("trackUiNavigationSupported", true)
        addProperty("trackVisibilityStateObservable", false)
        add("trackUiNavigationOperations", gson.toJsonTree(TRACK_UI_NAVIGATION_OPERATIONS))
        addProperty("trackPitchNamesSupported", true)
        addProperty("trackPlayingNotesSnapshotSupported", true)
        addProperty("trackNoteAuditionSupported", true)
        addProperty("trackNoteAuditionUsesBitwigDefaultDuration", true)
        addProperty("trackTimedNoteAuditionSupported", true)
        addProperty("trackTimedNoteAuditionUsesPinnedCursor", true)
        addProperty("trackTimedNoteAuditionStartsAfterCursorIdentityReady", true)
        addProperty("trackTimedNoteAuditionStartsAfterCursorPinnedReady", true)
        addProperty("trackTimedNoteAuditionAutomaticRelease", true)
        addProperty("trackTimedNoteAuditionConcurrentSessionMax", 1)
        addProperty("trackTimedNoteAuditionReleaseVelocity", TRACK_NOTE_AUDITION_RELEASE_VELOCITY)
        addProperty("trackNoteAuditionModifiesProjectContent", false)
        add("trackPlayingNoteSnapshotFields", gson.toJsonTree(TRACK_PLAYING_NOTE_SNAPSHOT_FIELDS))
        add("trackNoteAuditionSessionSnapshotFields", gson.toJsonTree(TRACK_NOTE_AUDITION_SESSION_FIELDS))
        addProperty("trackColorSnapshotSupported", true)
        addProperty("trackColorWriteSupported", true)
        addProperty("masterColorWriteSupported", true)
        addProperty("launcherClipColorSnapshotSupported", true)
        addProperty("launcherClipColorWriteSupported", true)
        addProperty("launcherSlotColorSnapshotSupported", true)
        addProperty("launcherSlotColorWriteSupported", true)
        addProperty("launcherSlotColorWriteSelectionRequired", false)
        add("channelColorSnapshotFields", gson.toJsonTree(CHANNEL_COLOR_SNAPSHOT_FIELDS))
        add("channelColorWritableFields", gson.toJsonTree(CHANNEL_COLOR_WRITABLE_FIELDS))
        addProperty("launcherClipStableIdSupported", false)
        addProperty("launcherLaunchOptionsSupported", true)
        addProperty("launcherLaunchReleaseSupported", true)
        addProperty("launcherLaunchReleaseIsForceStop", false)
        addProperty("launcherLaunchReleaseRequiresExactSnapshotIdentity", true)
        addProperty("launcherClipRecordingSupported", true)
        addProperty("launcherClipRecordingRequiresArmedTrack", true)
        addProperty("launcherClipRecordingRequiresEmptySlot", true)
        addProperty("launcherClipRecordingRequiresConfirmation", true)
        addProperty("launcherSlotSelectSupported", true)
        addProperty("launcherSlotShowInEditorSupported", true)
        addProperty("launcherSlotEditorOperationsChangeBitwigUi", true)
        addProperty("launcherEmptySlotSelectionObservable", false)
        addProperty("launcherAbsoluteSlotCreateSupported", true)
        addProperty("launcherAbsoluteSlotRecordSupported", true)
        addProperty("launcherAbsoluteSlotSelectSupported", true)
        addProperty("launcherAbsoluteSlotSelectUsesTrackSelectSlot", true)
        addProperty("launcherAbsoluteSlotSelectRequiresExistingScene", true)
        addProperty("launcherAbsoluteSlotHelpersUseAtOrAfterSemantics", true)
        addProperty("launcherAbsoluteSlotHelpersMayCreateScene", true)
        addProperty("launcherAbsoluteSlotHelperActualTargetObservableFromCommand", false)
        addProperty("launcherAbsoluteSlotHelperSelectsNewClip", true)
        addProperty("launcherClipDuplicateContentSupported", true)
        addProperty("launcherClipDuplicateContentSupportsAudio", true)
        addProperty("launcherClipDuplicateContentAffectsWholeClip", true)
        addProperty("launcherClipDuplicateContentResultRequiresRefresh", true)
        addProperty("launcherClipGuardedBatchNoteWriteSupported", true)
        add("launcherClipBatchNoteWriteModes", gson.toJsonTree(GUARDED_CLIP_NOTE_WRITE_MODES))
        addProperty("launcherClipBatchNoteWriteUsesExactProjectTrackSceneClipGuards", true)
        addProperty("launcherClipBatchNoteWriteUsesFullObservablePropertyFingerprint", true)
        addProperty("launcherClipAppendRequiresCompleteNoteSnapshot", true)
        addProperty("launcherClipAppendCanChangeNoteGrid", false)
        addProperty("launcherClipReplaceAllCanChangeNoteGrid", true)
        addProperty("launcherClipReplaceAllRequiresClearConfirmation", true)
        addProperty("launcherClipDuplicateUnspecifiedSupported", true)
        addProperty("launcherClipDuplicateUnspecifiedDestinationDocumented", false)
        addProperty("launcherClipDuplicateUnspecifiedDestinationObservableFromCommand", false)
        addProperty("launcherHardwareActionBindablesExposed", false)
        addProperty("clipLaunchLegatoDeprecatedByBitwig", true)
        add("trackCreateTypes", gson.toJsonTree(TRACK_CREATE_TYPES))
        add("trackStructureOperations", gson.toJsonTree(TRACK_STRUCTURE_OPERATIONS))
        add("launcherOperations", gson.toJsonTree(LAUNCHER_OPERATIONS))
        add("cueMarkerOperations", gson.toJsonTree(CUE_MARKER_OPERATIONS))
        add("transportSnapshotFields", gson.toJsonTree(TRANSPORT_SNAPSHOT_FIELDS))
        add("transportWritableFields", gson.toJsonTree(TRANSPORT_WRITABLE_FIELDS))
        add("transportBatchWritableFields", gson.toJsonTree(TRANSPORT_BATCH_WRITABLE_FIELDS))
        add("automationWriteModes", gson.toJsonTree(AUTOMATION_WRITE_MODES))
        add("automationWriteWritableFields", gson.toJsonTree(AUTOMATION_WRITE_WRITABLE_FIELDS))
        add("recordQuantizationGrids", gson.toJsonTree(RECORD_QUANTIZATION_GRIDS))
        add("recordQuantizationWritableFields", gson.toJsonTree(RECORD_QUANTIZATION_WRITABLE_FIELDS))
        addProperty("audioEngineControlSupported", true)
        addProperty("transportRecordRequiresConfirmation", true)
        addProperty("transportPositionSecondsSnapshotSupported", true)
        addProperty("transportPunchRangeWriteSupported", true)
        addProperty("transportPunchRangeWriteRequiresBothPositions", true)
        addProperty("transportContinuePlaybackSupported", true)
        addProperty("transportRestartSupported", true)
        addProperty("transportJumpToPlayStartPositionSupported", true)
        addProperty("transportNavigationRecordingProtected", true)
        add("transportNavigationGuardFields", gson.toJsonTree(TRANSPORT_NAVIGATION_GUARD_FIELDS))
        addProperty("masterRecordingSupported", true)
        addProperty("masterRecordingRecordsProjectMasterOutput", true)
        addProperty("masterRecordingTransportCoupled", false)
        addProperty("masterRecordingSessionIdSupported", false)
        addProperty("masterRecordingOutputPathAvailable", false)
        addProperty("masterRecordingFormatControlSupported", false)
        addProperty("offlineBounceSupported", false)
        addProperty("stemRecordingSupported", false)
        add("masterRecordingSnapshotFields", gson.toJsonTree(MASTER_RECORDING_SNAPSHOT_FIELDS))
        add("deviceInsertProviders", gson.toJsonTree(DEVICE_INSERT_PROVIDERS))
        add("deviceStructureOperations", gson.toJsonTree(DEVICE_STRUCTURE_OPERATIONS))
        addProperty("masterDeviceChainSupported", true)
        addProperty("masterDeviceParameterFocusSupported", true)
        addProperty("masterDeviceDirectParameterPagingSupported", true)
        addProperty("masterDeviceNestedBankSupported", true)
        addProperty("masterDeviceNestedChannelMixerSupported", true)
        addProperty("masterDeviceNestedStructureSupported", true)
        addProperty("masterLegacyDevicePresetCatalogSupported", true)
        addProperty("masterPopupBrowserSupported", true)
        add("masterDeviceStructureOperations", gson.toJsonTree(MASTER_DEVICE_STRUCTURE_OPERATIONS))
        add("deviceUiSnapshotFields", gson.toJsonTree(DEVICE_UI_FIELDS))
        add("deviceUiWritableFields", gson.toJsonTree(DEVICE_UI_FIELDS))
        addProperty("deviceUiChangesBitwigUi", true)
        addProperty("installedPluginCatalogSupported", false)
        addProperty("deviceParameterFocusIndependentFromUi", true)
        add("deviceRemoteControlSnapshotFields", gson.toJsonTree(DEVICE_REMOTE_CONTROL_SNAPSHOT_FIELDS))
        add("deviceRemoteControlWritableFields", gson.toJsonTree(DEVICE_REMOTE_CONTROL_WRITABLE_FIELDS))
        add("remoteControlAutomationOperations", gson.toJsonTree(REMOTE_CONTROL_AUTOMATION_OPERATIONS))
        add("remoteControlAutomationTargets", gson.toJsonTree(listOf("track", "master", "nested")))
        addProperty("remoteControlModulatedValueSnapshotSupported", true)
        addProperty("remoteControlAutomationTouchGestureSupported", true)
        addProperty("remoteControlAutomationResetSupported", true)
        addProperty("remoteControlAutomationRestoreControlSupported", true)
        addProperty("remoteControlDeleteAllAutomationSupported", true)
        addProperty("remoteControlAutomationWriteUsesCurrentTransportAndWriteState", true)
        addProperty("structuredAutomationPointEditingSupported", false)
        add("deviceDirectParameterSnapshotFields", gson.toJsonTree(DEVICE_DIRECT_PARAMETER_SNAPSHOT_FIELDS))
        add("deviceDirectParameterWritableFields", gson.toJsonTree(DEVICE_DIRECT_PARAMETER_WRITABLE_FIELDS))
        addProperty("deviceDirectParameterPagingSupported", true)
        addProperty("deviceDirectParameterCatalogStoredWithoutBridgeTruncation", true)
        add("deviceNestedBankKinds", gson.toJsonTree(DEVICE_NESTED_BANK_KINDS))
        add("deviceNestedChannelSnapshotFields", gson.toJsonTree(DEVICE_NESTED_CHANNEL_SNAPSHOT_FIELDS))
        add("deviceNestedChannelWritableFields", gson.toJsonTree(DEVICE_NESTED_CHANNEL_WRITABLE_FIELDS))
        add("deviceNestedStructureOperations", gson.toJsonTree(DEVICE_NESTED_STRUCTURE_OPERATIONS))
        addProperty("nestedDeviceParameterFocusSupported", true)
        addProperty("nestedDeviceParameterFocusIndependentFromUi", true)
        add("nestedDeviceParameterTargets", gson.toJsonTree(listOf("track", "master")))
        add("nestedDeviceRemoteControlWritableFields", gson.toJsonTree(DEVICE_REMOTE_CONTROL_WRITABLE_FIELDS))
        add(
            "nestedDeviceDirectParameterSnapshotFields",
            gson.toJsonTree(DEVICE_DIRECT_PARAMETER_SNAPSHOT_FIELDS),
        )
        add(
            "nestedDeviceDirectParameterWritableFields",
            gson.toJsonTree(DEVICE_DIRECT_PARAMETER_WRITABLE_FIELDS),
        )
        addProperty("nestedDeviceDirectParameterPagingSupported", true)
        addProperty("nestedDeviceLegacyPresetCatalogSupported", true)
        addProperty("nestedDeviceLegacyPresetCatalogDeprecatedByBitwig", true)
        addProperty("deviceChainSelectorSupported", true)
        addProperty("nestedDeviceChainSelectorSupported", true)
        addProperty("focusedDeviceSampleAndSlotMetadataSupported", true)
        addProperty("nestedDeviceUiWriteSupported", true)
        add(
            "deviceChainSelectorSnapshotFields",
            gson.toJsonTree(DEVICE_CHAIN_SELECTOR_SNAPSHOT_FIELDS),
        )
        addProperty("nestedDeviceCrossChainTransferSupported", true)
        addProperty("nestedDeviceCrossChainTransferSameParentOnly", true)
        addProperty("topLevelDeviceCrossChainCopySupported", true)
        addProperty("topLevelDeviceCrossChainMoveSupported", true)
        add("topLevelDeviceCrossChainTargets", gson.toJsonTree(listOf("track", "master")))
        addProperty("topLevelDeviceStableIdSupported", false)
        addProperty("topLevelDeviceBatchMoveSupported", true)
        addProperty("topLevelDeviceBatchMoveCompleteInventoryRequired", true)
        addProperty("topLevelDeviceBatchMoveUsesSingleOfficialInsertionPointCall", true)
        addProperty("topLevelDeviceBatchMoveAtomicTransactionGuaranteed", false)
        addProperty("topLevelDeviceBatchMoveVarargOrderGuaranteedByDocumentation", false)
        add(
            "topLevelDeviceBatchMovePlacements",
            gson.toJsonTree(listOf("start", "end", "before", "after")),
        )
        addProperty("legacyDevicePresetCatalogSupported", true)
        addProperty("legacyDevicePresetCatalogDeprecatedByBitwig", true)
        addProperty("popupBrowserSupported", true)
        addProperty("popupBrowserChangesBitwigUi", true)
        addProperty("launcherClipPopupBrowserInsertSupported", true)
        addProperty("launcherClipPopupBrowserInsertRequiresEmptySlot", true)
        add("popupBrowserTargets", gson.toJsonTree(listOf("track", "master")))
        add("popupBrowserOperations", gson.toJsonTree(POPUP_BROWSER_OPERATIONS))
        add("popupBrowserColumns", gson.toJsonTree(POPUP_BROWSER_COLUMNS))
        add("trackMixerFields", gson.toJsonTree(TRACK_MIXER_SNAPSHOT_FIELDS))
        add("trackMixerSnapshotFields", gson.toJsonTree(TRACK_MIXER_SNAPSHOT_FIELDS))
        add("trackRecordingRoutingSnapshotFields", gson.toJsonTree(TRACK_RECORDING_ROUTING_SNAPSHOT_FIELDS))
        add(
            "trackPerformanceRoutingWritableFields",
            gson.toJsonTree(TRACK_PERFORMANCE_ROUTING_WRITABLE_FIELDS),
        )
        add("trackCrossFadeModeValues", gson.toJsonTree(TRACK_CROSSFADE_MODES))
        add("trackMixerWritableFields", gson.toJsonTree(TRACK_MIXER_WRITABLE_FIELDS))
        add("masterMixerSnapshotFields", gson.toJsonTree(MASTER_MIXER_SNAPSHOT_FIELDS))
        add("masterMixerWritableFields", gson.toJsonTree(MASTER_MIXER_WRITABLE_FIELDS))
        add("masterDeviceSnapshotFields", gson.toJsonTree(MASTER_DEVICE_SNAPSHOT_FIELDS))
        addProperty("trackMixerBatchPreflightSupported", true)
        addProperty("trackMixerBatchAtomic", false)
        addProperty("vuMeterHistorySupported", true)
        addProperty("vuMeterHistoryTimestampsMonotonic", true)
        addProperty("vuMeterValuesAreScaledNotDecibels", true)
        addProperty("vuMeterDecibelConversionSupported", false)
        add("vuMeterSnapshotFields", gson.toJsonTree(VU_METER_SNAPSHOT_FIELDS))
        addProperty("sendTargetChangeFeedSupported", true)
        addProperty("sendTargetIdentityStableIdSupported", false)
        add("sendTargetIdentityFields", gson.toJsonTree(SEND_TARGET_IDENTITY_FIELDS))
        addProperty("projectChangeFeedSupported", true)
        addProperty("projectChangeFeedBridgeGenerated", true)
        addProperty("nativeBitwigProjectRevisionSupported", false)
        addProperty("projectChangeFeedCoalesced", true)
        add("projectChangeDomains", gson.toJsonTree(PROJECT_CHANGE_DOMAINS))
        addProperty("trackBatchMoveSupported", true)
        addProperty("trackBatchMoveUsesSingleOfficialInsertionPointCall", true)
        addProperty("trackBatchMoveAtomicTransactionGuaranteed", false)
        addProperty("trackBatchCopySupported", true)
        addProperty("trackBatchCopyRequiresCompleteInventory", true)
        addProperty("trackBatchCopyUsesSingleOfficialInsertionPointCall", true)
        addProperty("trackBatchCopyOfficialCallReportsSuccess", false)
        addProperty("trackBatchCopyReturnsNewChannelIds", false)
        addProperty("trackBatchCopyGroupDescendantSemanticsDocumented", false)
        addProperty("trackBatchCopyIdempotent", false)
        addProperty("trackEmptyGroupInsertionSupported", false)
        addProperty("trackGroupingIntoExistingGroupSupported", true)
        addProperty("trackGroupingPlanSupported", true)
        addProperty("trackGroupingUsesDerivedDirectChildAnchor", true)
        addProperty("trackGroupingRelativeDirectChildPlacementSupported", true)
        addProperty("trackGroupingAlreadySatisfiedNoOpSupported", true)
        addProperty("trackGroupingEmptyGroupSupported", false)
        add("trackGroupingPlacements", gson.toJsonTree(TRACK_GROUP_PLACEMENTS))
        addProperty("trackGroupHierarchyNavigationSupported", true)
        addProperty("trackGroupHierarchyNavigationObservable", true)
        addProperty("trackGroupHierarchyNavigationModifiesProjectContent", false)
        addProperty("trackGroupHierarchyNavigationRequiresExactChannelIdentity", true)
        add("trackGroupViewSnapshotFields", gson.toJsonTree(TRACK_GROUP_VIEW_SNAPSHOT_FIELDS))
        addProperty("trackTopLevelMoveSupported", true)
        addProperty("trackTopLevelMovePlanSupported", true)
        addProperty("trackTopLevelMoveRelativeAnchorSupported", true)
        addProperty("trackTopLevelMoveAlreadySatisfiedNoOpSupported", true)
        add("trackTopLevelMovePlacements", gson.toJsonTree(TRACK_TOP_LEVEL_PLACEMENTS))
        add("trackSendSnapshotFields", gson.toJsonTree(TRACK_SEND_SNAPSHOT_FIELDS))
        add("trackSendWritableFields", gson.toJsonTree(TRACK_SEND_WRITABLE_FIELDS))
        add("noteExpressionFields", gson.toJsonTree(NOTE_EXPRESSION_FIELDS.filterNot { it == "noteIndex" }))
        add("launcherNoteUpdateFields", gson.toJsonTree(CLIP_NOTE_UPDATE_WRITABLE_FIELDS.sorted()))
        add("launcherNoteFeatureEnableFields", gson.toJsonTree(CLIP_NOTE_FEATURE_ENABLE_FIELDS))
        add("noteOccurrenceValues", gson.toJsonTree(NOTE_OCCURRENCES))
        add("launcherClipPropertyFields", gson.toJsonTree(CLIP_PROPERTY_FIELDS))
        add("clipLaunchQuantizationValues", gson.toJsonTree(CLIP_LAUNCH_QUANTIZATION_VALUES))
        add("clipLaunchModeValues", gson.toJsonTree(CLIP_LAUNCH_MODE_VALUES))
        addProperty("launcherAlternativeLaunchSupported", true)
        addProperty("launcherAlternativeReleaseSupported", true)
        addProperty("launcherAlternativeStopSupported", true)
        addProperty("trackLauncherStopSupported", true)
        addProperty("trackLaunchLastClipWithOptionsSupported", true)
        addProperty("launcherClipLaunchExpectedNameGuardSupported", true)
        addProperty("lastLaunchedClipIdentityObservable", false)
        addProperty("lastLaunchedClipExistenceObservable", false)
        addProperty("launcherAlternativeSettingsSemanticsDetailedByApi", false)
        addProperty("selectedLauncherNoteEnumerationSupported", true)
        addProperty("selectedLauncherNoteWindowCompletenessReported", true)
        add("selectedLauncherNoteWindowFields", gson.toJsonTree(LAUNCHER_NOTE_WINDOW_FIELDS))
        addProperty("selectedLauncherNoteIncrementalUpdateSupported", true)
        add("launcherClipTransformOperations", gson.toJsonTree(LAUNCHER_CLIP_TRANSFORM_OPERATIONS))
        addProperty("launcherClipTransformAffectsEntireClip", true)
        add("limits", JsonObject().apply {
            addProperty("tempoBpmMin", MIN_TEMPO_BPM)
            addProperty("tempoBpmMax", MAX_TEMPO_BPM)
            addProperty("positionBeatsMin", 0.0)
            addProperty("clipGridSteps", CLIP_GRID_STEPS)
            addProperty("clipMaxNotesPerWrite", MAX_NOTES_PER_WRITE)
            addProperty("selectedLauncherNoteCapacity", SELECTED_LAUNCHER_NOTE_CAPACITY)
            addProperty("clipStepSizeBeatsMin", MIN_CLIP_STEP_SIZE_BEATS)
            addProperty("clipStepSizeBeatsMax", MAX_CLIP_STEP_SIZE_BEATS)
            addProperty("projectTrackCapacity", PROJECT_TRACK_CAPACITY)
            addProperty("trackPitchNameCapacity", MIDI_NOTE_COUNT)
            addProperty("trackMixerBatchSizeMax", MAX_TRACK_MIXER_BATCH_SIZE)
            addProperty("trackAuditionNoteCountMax", MAX_TRACK_AUDITION_NOTES)
            addProperty("trackAuditionDurationMillisecondsMin", MIN_TRACK_AUDITION_DURATION_MS)
            addProperty("trackAuditionDurationMillisecondsMax", MAX_TRACK_AUDITION_DURATION_MS)
            addProperty(
                "trackAuditionCursorPreparationTimeoutMilliseconds",
                TRACK_NOTE_AUDITION_CURSOR_PREPARATION_TIMEOUT_MS,
            )
            addProperty("trackBatchMoveMaxSources", PROJECT_TRACK_CAPACITY - 1)
            addProperty("vuMeterHistorySampleIntervalMilliseconds", VU_HISTORY_SAMPLE_INTERVAL_MS)
            addProperty("vuMeterHistoryCapacity", VU_HISTORY_CAPACITY)
            addProperty("vuMeterHistoryReturnMax", MAX_VU_HISTORY_RETURN_FRAMES)
            addProperty("sendTargetChangeCapacity", SEND_TARGET_CHANGE_CAPACITY)
            addProperty("sendTargetChangeReturnMax", MAX_SEND_TARGET_CHANGE_RETURN_COUNT)
            addProperty("projectChangeCapacity", PROJECT_CHANGE_CAPACITY)
            addProperty("projectChangeReturnMax", MAX_PROJECT_CHANGE_RETURN_COUNT)
            addProperty(
                "projectChangeCoalescingIntervalMilliseconds",
                PROJECT_CHANGE_COALESCING_INTERVAL_MS,
            )
            addProperty("applicationActionPageCapacity", APPLICATION_ACTION_PAGE_CAPACITY)
            addProperty("launcherSceneCapacity", PROJECT_SCENE_CAPACITY)
            addProperty("launcherAbsoluteSlotIndexMax", MAX_ABSOLUTE_LAUNCHER_SLOT_INDEX)
            addProperty("cueMarkerCapacity", CUE_MARKER_CAPACITY)
            addProperty("deviceChainCapacityPerTrack", PROJECT_DEVICE_CAPACITY)
            addProperty("masterDeviceChainCapacity", PROJECT_DEVICE_CAPACITY)
            addProperty("topLevelDeviceBatchMoveMaxSources", PROJECT_DEVICE_CAPACITY)
            addProperty("sendCapacityPerTrack", PROJECT_SEND_CAPACITY)
            addProperty("vuRange", VU_RANGE)
            addProperty("trackInsertPositionMax", MAX_TRACK_INSERT_POSITION)
            addProperty("scenesPerCreateMax", MAX_SCENES_PER_CREATE)
            addProperty("objectNameMaxLength", MAX_OBJECT_NAME_LENGTH)
            addProperty("timelineBeatsMax", MAX_TIMELINE_BEATS)
            addProperty("timeSignatureNumeratorMax", MAX_TIME_SIGNATURE_NUMERATOR)
            addProperty("deviceIdMaxLength", MAX_DEVICE_ID_LENGTH)
            addProperty("deviceRemoteControlCapacity", DEVICE_REMOTE_CONTROL_CAPACITY)
            addProperty("deviceRemoteControlPageIndexMax", MAX_DEVICE_REMOTE_CONTROL_PAGE_INDEX)
            addProperty("deviceDirectParameterCapacity", DIRECT_PARAMETER_CAPACITY)
            addProperty("deviceDirectParameterDisplayCapacity", DIRECT_PARAMETER_DISPLAY_CAPACITY)
            addProperty("deviceDirectParameterWriteResolution", DIRECT_PARAMETER_WRITE_RESOLUTION)
            addProperty("devicePresetCatalogCapacity", PRESET_CATALOG_CAPACITY)
            addProperty("deviceNestedChannelCapacity", NESTED_CHANNEL_CAPACITY)
            addProperty("deviceNestedDeviceCapacity", NESTED_DEVICE_CAPACITY)
            addProperty("popupBrowserFilterCapacity", POPUP_BROWSER_FILTER_CAPACITY)
            addProperty("popupBrowserResultCapacity", POPUP_BROWSER_RESULT_CAPACITY)
        })
    }

    private fun JsonObject.params(): JsonObject {
        val params = get("params") ?: throw InvalidParamsException("params must be an object")
        if (!params.isJsonObject) throw InvalidParamsException("params must be an object")
        return params.asJsonObject
    }

    private fun JsonObject.paramsOrEmpty(): JsonObject {
        val params = get("params") ?: return JsonObject()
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

    private fun JsonObject.requiredNonBlankString(name: String): String {
        val value = requiredString(name)
        if (value.isBlank()) throw InvalidParamsException("$name must not be blank")
        return value
    }

    private fun JsonObject.requiredNullableNonBlankString(name: String): String? {
        val element = get(name) ?: throw InvalidParamsException("$name must be a string or null")
        if (element.isJsonNull) return null
        if (!element.isJsonPrimitive || !element.asJsonPrimitive.isString) {
            throw InvalidParamsException("$name must be a string or null")
        }
        return element.asString.takeIf { it.isNotBlank() }
            ?: throw InvalidParamsException("$name must not be blank")
    }

    private fun JsonObject.requiredStringArray(
        name: String,
        minimumSize: Int,
        maximumSize: Int,
    ): List<String> {
        val element = get(name) ?: throw InvalidParamsException("$name must be an array")
        if (!element.isJsonArray) throw InvalidParamsException("$name must be an array")
        val array = element.asJsonArray
        if (array.size() !in minimumSize..maximumSize) {
            throw InvalidParamsException("$name must contain between $minimumSize and $maximumSize items")
        }
        return array.mapIndexed { index, item ->
            if (!item.isJsonPrimitive || !item.asJsonPrimitive.isString || item.asString.isBlank()) {
                throw InvalidParamsException("$name[$index] must be a non-blank string")
            }
            item.asString
        }
    }

    private fun JsonObject.requiredObjectArray(
        name: String,
        minimumSize: Int,
        maximumSize: Int,
    ): List<JsonObject> {
        val element = get(name) ?: throw InvalidParamsException("$name must be an array")
        if (!element.isJsonArray) throw InvalidParamsException("$name must be an array")
        val array = element.asJsonArray
        if (array.size() !in minimumSize..maximumSize) {
            throw InvalidParamsException("$name must contain between $minimumSize and $maximumSize items")
        }
        return array.mapIndexed { index, item ->
            if (!item.isJsonObject) throw InvalidParamsException("$name[$index] must be an object")
            item.asJsonObject
        }
    }

    private fun JsonObject.optionalUniqueNonBlankStringArray(name: String, maximumSize: Int): Set<String>? {
        val element = get(name) ?: return null
        if (!element.isJsonArray) throw InvalidParamsException("$name must be an array")
        val array = element.asJsonArray
        if (array.size() !in 1..maximumSize) {
            throw InvalidParamsException("$name must contain between 1 and $maximumSize items")
        }
        val values = array.mapIndexed { index, item ->
            if (!item.isJsonPrimitive || !item.asJsonPrimitive.isString || item.asString.isBlank()) {
                throw InvalidParamsException("$name[$index] must be a non-blank string")
            }
            item.asString
        }
        if (values.toSet().size != values.size) {
            throw InvalidParamsException("$name must contain unique strings")
        }
        return values.toSet()
    }

    private fun JsonObject.optionalNonNegativeLong(name: String): Long? {
        val element = get(name) ?: return null
        if (!element.isJsonPrimitive || !element.asJsonPrimitive.isNumber) {
            throw InvalidParamsException("$name must be a non-negative integer")
        }
        val decimal = element.asString.toBigDecimalOrNull()
            ?: throw InvalidParamsException("$name must be a non-negative integer")
        val normalized = decimal.stripTrailingZeros()
        if (normalized.scale() > 0 || decimal.signum() < 0 || decimal > Long.MAX_VALUE.toBigDecimal()) {
            throw InvalidParamsException("$name must be a non-negative integer")
        }
        return try {
            decimal.longValueExact()
        } catch (_: ArithmeticException) {
            throw InvalidParamsException("$name must be a non-negative integer")
        }
    }

    private fun JsonObject.optionalString(name: String): String? {
        val element = get(name) ?: return null
        if (!element.isJsonPrimitive || !element.asJsonPrimitive.isString) {
            throw InvalidParamsException("$name must be a string")
        }
        return element.asString
    }

    private fun JsonObject.requiredFiniteNumber(name: String): Double {
        val element = get(name) ?: throw InvalidParamsException("$name must be a number")
        return element.finiteNumber(name)
    }

    private fun JsonObject.optionalFiniteNumber(name: String): Double? {
        val element = get(name) ?: return null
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

    private fun JsonObject.optionalBoolean(name: String): Boolean? {
        val element = get(name) ?: return null
        if (!element.isJsonPrimitive || !element.asJsonPrimitive.isBoolean) {
            throw InvalidParamsException("$name must be a boolean")
        }
        return element.asBoolean
    }

    private fun JsonObject.requiredBoolean(name: String): Boolean {
        val element = get(name)
        if (element == null || !element.isJsonPrimitive || !element.asJsonPrimitive.isBoolean) {
            throw InvalidParamsException("$name must be a boolean")
        }
        return element.asBoolean
    }

    private fun JsonObject.optionalNonBlankString(name: String): String? {
        val element = get(name) ?: return null
        if (!element.isJsonPrimitive || !element.asJsonPrimitive.isString) {
            throw InvalidParamsException("$name must be a string")
        }
        return element.asString.takeIf { it.isNotBlank() }
            ?: throw InvalidParamsException("$name must not be blank")
    }

    private fun JsonObject.optionalInteger(name: String, default: Int): Int {
        val element = get(name) ?: return default
        return element.integer(name)
    }

    private fun JsonObject.optionalInteger(name: String): Int? {
        val element = get(name) ?: return null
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

    private fun requireMaxLength(value: String, maximum: Int, label: String) {
        if (value.length > maximum) throw InvalidParamsException("$label must be at most $maximum characters")
    }

    private fun requireDoubleRange(value: Double, minimum: Double, maximum: Double, label: String) {
        if (value !in minimum..maximum) {
            throw InvalidParamsException("$label must be between $minimum and $maximum")
        }
    }

    private fun JsonObject.addNullableInt(name: String, value: Int?) {
        if (value == null) add(name, JsonNull.INSTANCE) else addProperty(name, value)
    }

    private fun JsonObject.addNullableLong(name: String, value: Long?) {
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

    private data class LauncherLaunchOptions(
        val quantization: String?,
        val launchMode: String?,
        val alternativeSettings: Boolean,
    )

    private data class LauncherSlotTargetValidation(
        val request: LauncherSlotTargetRequest,
        val track: ProjectTrackSnapshot,
        val scene: ProjectSceneSnapshot,
        val clipName: String?,
    )

    private data class SelectedArrangerClipValidation(
        val request: SelectedArrangerClipGuardRequest,
        val track: ClipTrackSnapshot,
        val properties: ClipPropertiesSnapshot,
    )

    private data class SelectedLauncherClipValidation(
        val request: SelectedLauncherClipGuardRequest,
        val track: ClipTrackSnapshot,
        val properties: ClipPropertiesSnapshot,
    )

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
        const val SELECTED_CLIP_PROPERTY_TOLERANCE = 1e-6
        const val DEFAULT_NOTE_VELOCITY = 100
        const val DEFAULT_MIDI_CHANNEL = 0
        const val MIDI_NOTE_COUNT = 128
        const val MAX_TRACK_AUDITION_NOTES = 16
        const val MIN_TRACK_AUDITION_DURATION_MS = 250
        const val MAX_TRACK_AUDITION_DURATION_MS = 30_000
        const val TRACK_NOTE_AUDITION_CURSOR_PREPARATION_TIMEOUT_MS = 3_000
        const val TRACK_NOTE_AUDITION_RELEASE_VELOCITY = 0
        const val DEFAULT_CLIP_LENGTH_BEATS = 4
        const val MAX_CLIP_LENGTH_BEATS = 1_024
        const val PROJECT_TRACK_CAPACITY = 64
        const val MAX_TRACK_MIXER_BATCH_SIZE = 64
        const val APPLICATION_ACTION_PAGE_CAPACITY = 128
        const val MAX_APPLICATION_ACTION_INDEX = 1_000_000
        const val MAX_APPLICATION_ACTION_TEXT_LENGTH = 1_024
        const val PROJECT_SCENE_CAPACITY = 128
        const val MAX_ABSOLUTE_LAUNCHER_SLOT_INDEX = 4_095
        const val CUE_MARKER_CAPACITY = 256
        const val PROJECT_DEVICE_CAPACITY = 16
        const val PROJECT_SEND_CAPACITY = 8
        const val VU_RANGE = 128
        const val MAX_TRACK_INSERT_POSITION = 10_000
        const val MAX_SCENES_PER_CREATE = 64
        const val MAX_OBJECT_NAME_LENGTH = 256
        const val MAX_MASTER_RECORDING_DURATION_MILLISECONDS = Int.MAX_VALUE
        const val MAX_TIMELINE_BEATS = 10_000_000.0
        const val MAX_TIME_SIGNATURE_NUMERATOR = 64
        const val MAX_DEVICE_ID_LENGTH = 512
        const val DEVICE_REMOTE_CONTROL_CAPACITY = 8
        const val MAX_DEVICE_REMOTE_CONTROL_PAGE_INDEX = 255
        const val DIRECT_PARAMETER_CAPACITY = 512
        const val DIRECT_PARAMETER_DISPLAY_CAPACITY = 64
        const val MAX_DIRECT_PARAMETER_INDEX = 1_000_000
        const val PRESET_CATALOG_CAPACITY = 512
        const val MAX_DIRECT_PARAMETER_ID_LENGTH = 1_024
        const val DIRECT_PARAMETER_WRITE_RESOLUTION = 16_384
        const val NESTED_CHANNEL_CAPACITY = 16
        const val NESTED_DEVICE_CAPACITY = 8
        const val MAX_NESTED_CHANNEL_INDEX = 16_383
        const val MAX_NESTED_DEVICE_INDEX = 16_383
        const val MAX_DEVICE_CHAIN_COUNT = 16_384
        const val POPUP_BROWSER_FILTER_CAPACITY = 32
        const val POPUP_BROWSER_RESULT_CAPACITY = 64
        const val MAX_POPUP_BROWSER_CONTENT_TYPE_INDEX = 255
        const val MAX_POPUP_BROWSER_ITEM_INDEX = 1_000_000
        const val SELECTED_LAUNCHER_NOTE_CAPACITY = 4_096
        const val UINT32_MAX = 4_294_967_295L
        const val STEP_ALIGNMENT_TOLERANCE = 1e-7
        const val CUE_MARKER_POSITION_TOLERANCE = 1e-7
        const val TRANSPORT_POSITION_TOLERANCE = 1e-7
        const val SCENE_COLOR_TOLERANCE = 1e-6f
        const val DEFAULT_VU_HISTORY_RETURN_FRAMES = 20
        const val MAX_VU_HISTORY_RETURN_FRAMES = 120
        const val DEFAULT_SEND_TARGET_CHANGE_RETURN_COUNT = 100
        const val MAX_SEND_TARGET_CHANGE_RETURN_COUNT = 256
        const val DEFAULT_PROJECT_CHANGE_RETURN_COUNT = 100
        const val MAX_PROJECT_CHANGE_RETURN_COUNT = 256
        const val VU_HISTORY_SAMPLE_INTERVAL_MS = 100L
        const val VU_HISTORY_CAPACITY = 120
        const val SEND_TARGET_CHANGE_CAPACITY = 1_024
        const val PROJECT_CHANGE_CAPACITY = 1_024
        const val PROJECT_CHANGE_COALESCING_INTERVAL_MS = 500L
        val METHODS = listOf(
            "ping", "get_transport", "get_groove", "get_master_recording", "get_selected_clips", "get_project",
            "get_project_tracks", "get_master", "get_vu_history", "get_send_target_changes",
            "get_project_changes", "get_actions",
            "capabilities", "project_undo", "project_redo", "track_set_page", "master_set_mixer",
            "master_set_color",
            "master_device_insert", "master_device_replace", "master_device_focus_parameters",
            "master_device_set_remote_control", "master_device_manage_remote_control_automation",
            "master_device_set_direct_parameter",
            "master_device_set_direct_parameter_page", "master_device_set_enabled", "master_device_set_ui",
            "master_device_duplicate", "master_device_move", "master_device_delete",
            "scene_set_page",
            "project_set_cue", "project_clear_track_states", "groove_set",
            "action_invoke", "track_create", "track_rename",
            "track_duplicate", "track_move", "track_move_batch_plan", "track_move_batch",
            "track_copy_batch_plan", "track_copy_batch",
            "track_group_plan", "track_group", "track_move_top_level_plan", "track_move_top_level",
            "track_delete", "scene_create", "scene_create_from_playing_clips",
            "scene_select_in_editor", "scene_show_in_editor", "scene_rename",
            "scene_set_color",
            "scene_duplicate", "scene_move", "scene_delete",
            "scene_copy_batch_plan", "scene_copy_batch", "scene_move_batch_plan", "scene_move_batch",
            "cue_marker_create", "cue_marker_rename", "cue_marker_move", "cue_marker_launch",
            "cue_marker_delete",
            "launcher_launch_scene", "launcher_launch_clip", "launcher_launch_last_track_clip",
            "launcher_release_scene", "launcher_release_clip", "launcher_stop_track",
            "launcher_select_slot", "launcher_show_slot_in_editor",
            "launcher_create_clip_at_or_after", "launcher_record_clip_at_or_after",
            "launcher_select_absolute_slot", "launcher_duplicate_clip_unspecified",
            "launcher_copy_clip", "launcher_move_clip", "launcher_record_clip",
            "launcher_delete_clip", "launcher_set_clip_color",
            "launcher_stop", "launcher_return_all_to_arrangement",
            "track_return_to_arrangement",
            "transport_play", "transport_continue", "transport_restart",
            "transport_jump_to_play_start", "transport_stop", "transport_record",
            "master_recording_start", "master_recording_stop", "transport_set_tempo",
            "transport_set_position", "transport_set", "transport_set_automation_write",
            "transport_set_recording_quantization", "application_set_audio_engine",
            "launcher_prepare_clip", "track_set_mixer", "track_audition_notes",
            "track_stop_note_audition", "track_set_color", "track_set_group_expanded", "track_navigate_ui",
            "track_group_enter", "track_group_navigate_parent",
            "tracks_set_mixer",
            "track_set_performance_routing", "track_set_send",
            "device_insert", "device_replace",
            "device_focus_parameters", "device_set_remote_control", "device_manage_remote_control_automation",
            "device_set_direct_parameter",
            "device_set_direct_parameter_page",
            "device_set_preset_filter", "device_load_preset", "device_set_nested_bank_page",
            "device_set_nested_device_page",
            "device_set_nested_channel_mixer",
            "device_nested_focus_parameters", "device_nested_set_remote_control",
            "device_nested_manage_remote_control_automation",
            "device_nested_set_direct_parameter", "device_nested_set_direct_parameter_page",
            "device_nested_set_preset_filter", "device_nested_load_preset",
            "device_set_active_chain", "device_nested_set_active_chain",
            "device_nested_set_ui",
            "device_nested_copy_to_chain", "device_nested_move_to_chain",
            "device_copy_to_chain", "device_move_to_chain", "device_move_batch_plan", "device_move_batch",
            "device_nested_insert", "device_nested_replace", "device_nested_set_enabled",
            "device_nested_duplicate", "device_nested_move", "device_nested_delete",
            "popup_browser_open", "popup_browser_set_content_type", "popup_browser_set_filter",
            "popup_browser_set_page", "popup_browser_set_result", "popup_browser_set_audition",
            "popup_browser_commit", "popup_browser_cancel",
            "clip_set_launcher_properties",
            "device_set_enabled", "device_set_ui", "device_duplicate", "device_move", "device_delete",
            "launcher_clip_write_notes", "clip_edit_launcher_notes", "clip_transform_launcher",
            "clip_duplicate_launcher_content",
            "arranger_clip_show_in_editor", "arranger_clip_duplicate_unspecified",
            "arranger_clip_set_properties", "arranger_clip_edit_notes",
            "arranger_clip_transform", "arranger_clip_duplicate_content", "arranger_clip_write_notes",
            "clip_write_notes",
        )
        val TRACK_MIXER_SNAPSHOT_FIELDS = listOf(
            "activated", "volumeNormalized", "volumeRaw", "volumeDisplay",
            "panNormalized", "panRaw", "panDisplay", "muted", "soloed", "armed",
        )
        val TRACK_PLAYING_NOTE_SNAPSHOT_FIELDS = listOf("pitch", "velocity")
        val TRACK_GROUP_VIEW_SNAPSHOT_FIELDS = listOf("ready", "exists", "channelId", "name", "isGroup")
        val TRACK_NOTE_AUDITION_SESSION_FIELDS = listOf(
            "status", "sessionId", "trackIndexAtStart", "channelId", "trackName", "notes",
            "durationMilliseconds", "cursorPinned", "cursorExists", "cursorChannelId", "cursorReady",
            "startedAtMilliseconds", "releaseDueAtMilliseconds", "releaseRequested",
            "releasedAtMilliseconds", "releaseReason",
        )
        val TRACK_AUDITION_FIELDS = setOf("trackIndex", "expectedChannelId", "notes", "durationMilliseconds")
        val TRACK_AUDITION_NOTE_FIELDS = setOf("pitch", "velocity")
        val TRACK_AUDITION_STOP_FIELDS = setOf("sessionId", "expectedChannelId", "expectedStatus")
        val TRACK_NOTE_AUDITION_STOPPABLE_STATUSES = listOf("preparing", "active", "release_pending")
        val TRACK_GROUP_PLACEMENTS = listOf("start", "end", "before", "after")
        val TRACK_GROUP_RELATIVE_PLACEMENTS = setOf("before", "after")
        val TRACK_GROUP_BEFORE_PLACEMENTS = setOf("start", "before")
        val TRACK_GROUP_PLAN_FIELDS = setOf(
            "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
            "sources", "targetGroup", "groupPlacement", "targetChild",
        )
        val TRACK_GROUP_EXECUTE_FIELDS = TRACK_GROUP_PLAN_FIELDS + "confirmMove"
        val TRACK_TOP_LEVEL_PLACEMENTS = listOf("start", "end", "before", "after")
        val TRACK_TOP_LEVEL_RELATIVE_PLACEMENTS = setOf("before", "after")
        val TRACK_TOP_LEVEL_BEFORE_PLACEMENTS = setOf("start", "before")
        val TRACK_TOP_LEVEL_PLAN_FIELDS = setOf(
            "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
            "sources", "topLevelPlacement", "targetTrack",
        )
        val TRACK_TOP_LEVEL_EXECUTE_FIELDS = TRACK_TOP_LEVEL_PLAN_FIELDS + "confirmMove"
        val SCENE_EDITOR_TARGET_FIELDS = setOf("sceneIndex", "expectedName")
        val SCENE_BATCH_ITEM_FIELDS = setOf(
            "sceneIndex", "name", "clipCount", "colorRed", "colorGreen", "colorBlue",
        )
        val LAUNCHER_SLOT_TARGET_FIELDS = setOf(
            "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName",
            "expectedHasContent", "expectedClipName",
        )
        val LAUNCHER_CLIP_CREATE_AT_OR_AFTER_FIELDS = setOf(
            "trackIndex", "expectedChannelId", "absoluteSlotIndex", "expectedTotalSceneCount",
            "lengthInBeats", "confirmCreate", "confirmAtOrAfter", "confirmMayCreateScene",
        )
        val LAUNCHER_CLIP_RECORD_AT_OR_AFTER_FIELDS = setOf(
            "trackIndex", "expectedChannelId", "absoluteSlotIndex", "expectedTotalSceneCount",
            "confirmRecord", "confirmAtOrAfter", "confirmMayCreateScene",
        )
        val LAUNCHER_ABSOLUTE_SLOT_SELECT_FIELDS = setOf(
            "trackIndex", "expectedChannelId", "absoluteSlotIndex", "expectedTotalSceneCount",
            "expectedSceneName", "confirmUnobservedScene",
        )
        val LAUNCHER_CLIP_DUPLICATE_UNSPECIFIED_FIELDS = setOf(
            "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
            "expectedTotalSceneCount", "confirmDuplicate", "confirmUnspecifiedDestination",
        )
        val SELECTED_ARRANGER_CLIP_GUARD_FIELDS = setOf(
            "expectedProjectName", "expectedTrackChannelId", "expectedTrackName", "expectedTrackPosition",
            "expectedPlayStartBeats", "expectedPlayStopBeats", "expectedLoopEnabled",
            "expectedLoopStartBeats", "expectedLoopLengthBeats", "expectedColorRed", "expectedColorGreen",
            "expectedColorBlue", "confirmSelectionIdentityLimited",
        )
        val SELECTED_ARRANGER_CLIP_DUPLICATE_FIELDS = SELECTED_ARRANGER_CLIP_GUARD_FIELDS +
            setOf("confirmDuplicate", "confirmUnspecifiedDestination")
        val SELECTED_ARRANGER_CLIP_CONTENT_GUARD_FIELDS = SELECTED_ARRANGER_CLIP_GUARD_FIELDS + setOf(
            "expectedShuffleEnabled", "expectedAccentNormalized",
        )
        val SELECTED_ARRANGER_CLIP_NOTE_GUARD_FIELDS = SELECTED_ARRANGER_CLIP_CONTENT_GUARD_FIELDS + setOf(
            "expectedNoteGridStepSizeBeats", "expectedObservedNoteCount", "expectedNotesTruncated",
        )
        val ARRANGER_CLIP_PROPERTY_WRITABLE_FIELDS = listOf(
            "name", "shuffleEnabled", "accentNormalized", "playStartBeats", "playStopBeats",
            "loopEnabled", "loopStartBeats", "loopLengthBeats", "colorRed", "colorGreen", "colorBlue",
        )
        val SELECTED_ARRANGER_CLIP_PROPERTY_FIELDS = SELECTED_ARRANGER_CLIP_CONTENT_GUARD_FIELDS +
            ARRANGER_CLIP_PROPERTY_WRITABLE_FIELDS + "confirmNameUnobservable"
        val SELECTED_ARRANGER_CLIP_NOTE_EDIT_FIELDS = SELECTED_ARRANGER_CLIP_NOTE_GUARD_FIELDS +
            setOf("clearNotes", "moveNotes", "updateNotes")
        val SELECTED_ARRANGER_CLIP_TRANSFORM_FIELDS = SELECTED_ARRANGER_CLIP_NOTE_GUARD_FIELDS +
            setOf("transposeSemitones", "quantizeAmount", "confirmTransform")
        val SELECTED_ARRANGER_CLIP_DUPLICATE_CONTENT_FIELDS = SELECTED_ARRANGER_CLIP_CONTENT_GUARD_FIELDS +
            "confirmDuplicateContent"
        val GUARDED_CLIP_NOTE_WRITE_MODES = listOf("append", "replace_all")
        val SELECTED_ARRANGER_CLIP_NOTE_WRITE_FIELDS = SELECTED_ARRANGER_CLIP_NOTE_GUARD_FIELDS + setOf(
            "writeMode", "confirmClearAllNotes", "defaultVelocity", "defaultChannel", "notes",
            "noteExpressions",
        )
        val SELECTED_LAUNCHER_CLIP_NOTE_WRITE_FIELDS = setOf(
            "expectedProjectName", "trackIndex", "expectedChannelId", "expectedTrackName",
            "expectedTrackPosition", "sceneIndex", "expectedSceneName", "expectedClipName",
            "expectedPlayStartBeats", "expectedPlayStopBeats", "expectedLoopEnabled",
            "expectedLoopStartBeats", "expectedLoopLengthBeats", "expectedColorRed",
            "expectedColorGreen", "expectedColorBlue", "expectedShuffleEnabled",
            "expectedAccentNormalized", "expectedLaunchQuantization",
            "expectedUseLoopStartAsQuantizationReference", "expectedLaunchLegato", "expectedLaunchMode",
            "expectedNoteGridStepSizeBeats", "expectedObservedNoteCount", "expectedNotesTruncated",
            "stepSizeBeats", "writeMode", "confirmClearAllNotes", "defaultVelocity", "defaultChannel",
            "notes", "noteExpressions",
        )
        val SCENE_LAUNCH_FIELDS =
            setOf("sceneIndex", "expectedName", "quantization", "launchMode", "alternativeSettings")
        val CLIP_LAUNCH_FIELDS =
            setOf(
                "trackIndex", "expectedChannelId", "sceneIndex", "expectedClipName",
                "quantization", "launchMode", "alternativeSettings",
            )
        val TRACK_LAST_CLIP_LAUNCH_FIELDS =
            setOf("trackIndex", "expectedChannelId", "quantization", "launchMode")
        val SCENE_LAUNCH_RELEASE_FIELDS = setOf("sceneIndex", "expectedName", "alternativeSettings")
        val CLIP_LAUNCH_RELEASE_FIELDS =
            setOf("trackIndex", "expectedChannelId", "sceneIndex", "expectedClipName", "alternativeSettings")
        val TRACK_LAUNCHER_STOP_FIELDS = setOf("trackIndex", "expectedChannelId", "alternativeSettings")
        val LAUNCHER_STOP_FIELDS = setOf("alternativeSettings")
        val CHANNEL_COLOR_SNAPSHOT_FIELDS = listOf("colorRed", "colorGreen", "colorBlue")
        val CHANNEL_COLOR_WRITABLE_FIELDS = listOf("red", "green", "blue")
        val DEVICE_CHAIN_SELECTOR_SNAPSHOT_FIELDS = listOf(
            "exists", "chainCount", "activeChainIndex", "activeChainExists",
            "activeChainChannelId", "activeChainName",
        )
        val TRACK_RECORDING_ROUTING_SNAPSHOT_FIELDS = listOf(
            "canHoldNoteData", "canHoldAudioData", "monitoring", "monitorMode", "hasNoteInputSelected",
            "hasAudioInputSelected", "crossFadeMode", "effectTrackPreFader", "mutedBySolo",
            "launcherStopped", "launcherQueuedForStop",
        )
        val TRACK_UI_NAVIGATION_OPERATIONS = TrackUiNavigationOperation.entries.map { it.name.lowercase() }
        val PROJECT_CUE_SNAPSHOT_FIELDS = listOf(
            "cueVolumeNormalized", "cueVolumeRaw", "cueVolumeDisplay",
            "cueMixNormalized", "cueMixRaw", "cueMixDisplay",
        )
        val PROJECT_CUE_WRITABLE_FIELDS = listOf("volumeNormalized", "mixNormalized")
        val PROJECT_GLOBAL_TRACK_STATE_FIELDS = listOf(
            "hasSoloedTracks", "hasMutedTracks", "hasArmedTracks",
        )
        val GROOVE_SNAPSHOT_FIELDS = listOf(
            "ready", "enabled", "enabledParameter", "shuffleAmount", "shuffleRate",
            "accentAmount", "accentRate", "accentPhase",
        )
        val GROOVE_WRITABLE_FIELDS = listOf(
            "enabled", "shuffleAmountNormalized", "shuffleRateNormalized",
            "accentAmountNormalized", "accentRateNormalized", "accentPhaseNormalized",
        )
        val GROOVE_NORMALIZED_FIELDS = GROOVE_WRITABLE_FIELDS.filterNot { it == "enabled" }
        val MASTER_RECORDING_SNAPSHOT_FIELDS = listOf("ready", "active", "durationMilliseconds")
        val AUTOMATION_WRITE_MODES = listOf("latch", "touch", "write")
        val RECORD_QUANTIZATION_GRIDS = listOf("OFF", "1/32", "1/16", "1/8", "1/4")
        val CUE_MARKER_OPERATIONS = listOf("create", "rename", "move", "launch", "delete")
        val TRACK_MIXER_WRITABLE_FIELDS = listOf(
            "volumeNormalized", "panNormalized", "muted", "soloed", "activated", "armed",
        )
        val MASTER_MIXER_SNAPSHOT_FIELDS = listOf(
            "ready", "exists", "channelId", "channelIndex", "name", "activated",
            "volumeNormalized", "volumeRaw", "volumeDisplay", "panNormalized", "panRaw",
            "panDisplay", "muted", "soloed", "mutedBySolo", "colorRed", "colorGreen",
            "colorBlue", "vuRange", "vuPeakLeft", "vuPeakRight", "vuRmsLeft", "vuRmsRight",
            "vuObservationReady",
        )
        val MASTER_MIXER_WRITABLE_FIELDS = listOf(
            "volumeNormalized", "panNormalized", "muted", "soloed", "activated",
        )
        val MASTER_DEVICE_SNAPSHOT_FIELDS = listOf(
            "deviceCount", "deviceCapacity", "devicesTruncated", "devices", "deviceParameterFocus",
            "popupBrowser",
        )
        val SELECTED_CLIP_TRACK_SNAPSHOT_FIELDS = listOf(
            "exists", "channelId", "name", "position", "trackType", "canHoldNoteData",
        )
        val TRACK_PERFORMANCE_ROUTING_WRITABLE_FIELDS = listOf("crossFadeMode", "effectTrackPreFader")
        val TRACK_CROSSFADE_MODES = listOf("A", "B", "AB")
        val TRACK_SEND_SNAPSHOT_FIELDS = listOf(
            "name", "valueNormalized", "valueRaw", "valueDisplay", "preFader", "mode", "enabled",
            "targetIdentityReady", "targetColorRed", "targetColorGreen", "targetColorBlue", "targetRevision",
        )
        val VU_METER_SNAPSHOT_FIELDS = listOf(
            "ready", "peakLeft", "peakRight", "rmsLeft", "rmsRight",
            "peakLeftNormalized", "peakRightNormalized", "rmsLeftNormalized", "rmsRightNormalized",
        )
        val SEND_TARGET_IDENTITY_FIELDS = listOf("name", "colorRed", "colorGreen", "colorBlue")
        val PROJECT_CHANGE_DOMAINS = listOf(
            "project",
            "windows",
            "track_structure",
            "playing_notes",
            "mixer_routing",
            "device_chains",
            "device_parameters",
            "launcher",
            "cue_markers",
            "popup_browser",
            "transport",
            "groove",
            "master_recording",
            "selected_clips",
        )
        val TRACK_SEND_WRITABLE_FIELDS = listOf("volumeNormalized", "enabled", "mode")
        val SEND_MODES = listOf("AUTO", "PRE", "POST")
        val NOTE_EXPRESSION_FIELDS = setOf(
            "noteIndex", "releaseVelocityNormalized", "velocitySpread", "pan", "timbre", "pressure",
            "gain", "transpose", "chance", "occurrence", "recurrenceLength", "recurrenceMask",
            "repeatCount", "repeatCurve", "repeatVelocityEnd", "repeatVelocityCurve", "muted",
        )
        val CLIP_NOTE_UPDATE_WRITABLE_FIELDS = setOf(
            "durationBeats", "velocityNormalized", "releaseVelocityNormalized", "velocitySpread", "pan",
            "timbre", "pressure", "gain", "transpose", "chance", "chanceEnabled", "occurrence",
            "occurrenceEnabled", "recurrenceLength", "recurrenceMask", "recurrenceEnabled", "repeatCount",
            "repeatCurve", "repeatVelocityEnd", "repeatVelocityCurve", "repeatEnabled", "muted",
        )
        val CLIP_NOTE_FEATURE_ENABLE_FIELDS = listOf(
            "chanceEnabled", "occurrenceEnabled", "recurrenceEnabled", "repeatEnabled",
        )
        val CLIP_NOTE_UPDATE_FIELDS = CLIP_NOTE_UPDATE_WRITABLE_FIELDS + setOf("startBeat", "pitch", "channel")
        val NOTE_OCCURRENCES = listOf(
            "ALWAYS", "FIRST", "NOT_FIRST", "PREV", "NOT_PREV", "PREV_CHANNEL", "NOT_PREV_CHANNEL",
            "PREV_KEY", "NOT_PREV_KEY", "FILL", "NOT_FILL",
        )
        val CLIP_PROPERTY_FIELDS = listOf(
            "name", "shuffleEnabled", "accentNormalized", "playStartBeats", "playStopBeats",
            "loopEnabled", "loopStartBeats", "loopLengthBeats", "launchQuantization",
            "useLoopStartAsQuantizationReference", "launchLegato", "launchMode",
            "colorRed", "colorGreen", "colorBlue",
        )
        val LAUNCHER_NOTE_WINDOW_FIELDS = listOf(
            "noteGridStepSizeBeats", "noteGridStepCapacity", "noteGridStartStep",
            "noteGridEndStepExclusive", "canScrollStepsBackwards", "canScrollStepsForwards",
            "noteGridWindowMayExcludeNotes", "playingStep", "observedNoteCount", "notesTruncated",
        )
        val CLIP_LAUNCH_QUANTIZATION_VALUES =
            listOf("default", "none", "8", "4", "2", "1", "1/2", "1/4", "1/8", "1/16")
        val CLIP_LAUNCH_MODE_VALUES =
            listOf("default", "from_start", "continue_or_from_start", "continue_or_synced", "synced")
        val DEVICE_INSERT_PROVIDERS = listOf("bitwig", "vst2", "vst3", "clap")
        val DEVICE_REMOTE_CONTROL_SNAPSHOT_FIELDS = listOf(
            "parameterIndex", "name", "valueNormalized", "valueRaw", "valueDisplay", "hasAutomation",
            "modulatedValueNormalized", "modulatedValueRaw", "modulatedValueDisplay",
        )
        val DEVICE_REMOTE_CONTROL_WRITABLE_FIELDS = listOf("valueNormalized")
        val REMOTE_CONTROL_AUTOMATION_OPERATIONS = listOf(
            "write_gesture", "reset_value", "restore_automation_control", "delete_all_automation",
        )
        val DEVICE_DIRECT_PARAMETER_SNAPSHOT_FIELDS = listOf(
            "id", "name", "valueNormalized", "valueDisplay",
        )
        val DEVICE_DIRECT_PARAMETER_WRITABLE_FIELDS = listOf("valueNormalized")
        val DEVICE_NESTED_BANK_KINDS = listOf("layers", "drum_pads")
        val DEVICE_NESTED_CHANNEL_SNAPSHOT_FIELDS = listOf(
            "channelIndex", "channelId", "name", "activated", "volumeNormalized", "volumeRaw",
            "volumeDisplay", "panNormalized", "panRaw", "panDisplay", "muted", "soloed", "devices",
        )
        val DEVICE_NESTED_CHANNEL_WRITABLE_FIELDS = listOf(
            "volumeNormalized", "panNormalized", "muted", "soloed", "activated",
        )
        val DEVICE_NESTED_STRUCTURE_OPERATIONS = listOf(
            "insert", "replace", "set_enabled", "duplicate", "move", "copy_to_chain",
            "move_to_chain", "delete",
        )
        val POPUP_BROWSER_OPERATIONS = listOf("insert_start", "insert_end", "replace", "insert_clip")
        val POPUP_BROWSER_COLUMNS = listOf(
            "smart_collection", "location", "device", "category", "tag", "device_type", "file_type",
            "creator", "results",
        )
        val DEVICE_STRUCTURE_OPERATIONS = listOf(
            "set_enabled", "duplicate", "move", "replace", "copy_to_chain", "move_to_chain",
            "plan_batch_move", "batch_move", "delete",
        )
        val MASTER_DEVICE_STRUCTURE_OPERATIONS = listOf(
            "insert", "replace", "set_enabled", "set_ui", "duplicate", "move", "delete",
            "focus_parameters", "set_remote_control", "set_direct_parameter", "page_direct_parameters",
            "copy_to_chain", "move_to_chain", "plan_batch_move", "batch_move",
        )
        val DEVICE_UI_FIELDS = listOf(
            "windowOpen", "expanded", "macroSectionVisible", "remoteControlsSectionVisible",
            "parameterPageSectionVisible",
        )
        val TRACK_CREATE_TYPES = listOf("audio", "instrument", "effect")
        val TRACK_STRUCTURE_OPERATIONS = listOf(
            "create", "rename", "duplicate", "move", "plan_batch_move", "batch_move", "delete",
        )
        val LAUNCHER_OPERATIONS = listOf(
            "create_scenes", "rename_scene", "set_scene_color", "duplicate_scene", "move_scene", "delete_scene",
            "select_scene_in_editor", "show_scene_in_editor", "select_slot", "show_slot_in_editor",
            "select_absolute_slot", "prepare_clip", "create_clip_at_or_after", "record_clip_at_or_after",
            "launch_scene", "launch_clip", "duplicate_clip_unspecified", "copy_clip", "move_clip",
            "delete_clip", "stop",
            "record_clip", "set_clip_color",
            "return_track_to_arrangement", "clear_notes", "move_notes", "update_notes",
            "transpose_clip", "quantize_clip", "duplicate_clip_content",
        )
        val LAUNCHER_CLIP_TRANSFORM_OPERATIONS = listOf("transpose", "quantize")
        val TIME_SIGNATURE_DENOMINATORS = listOf(1, 2, 4, 8, 16, 32, 64)
        val PRE_ROLL_VALUES = listOf("none", "one_bar", "two_bars", "four_bars")
        val CLIP_LAUNCHER_POST_RECORDING_ACTIONS = listOf(
            "off", "play_recorded", "record_next_free_slot", "stop", "return_to_arrangement",
            "return_to_previous_clip", "play_random",
        )
        val LAUNCH_QUANTIZATION_VALUES = listOf("none", "8", "4", "2", "1", "1/2", "1/4", "1/8", "1/16")
        val TRANSPORT_SNAPSHOT_FIELDS = listOf(
            "playing", "recording", "tempo", "positionBeats", "positionSeconds", "arrangerOverdubEnabled",
            "launcherOverdubEnabled", "automationWriteMode", "arrangerAutomationWriteEnabled",
            "launcherAutomationWriteEnabled", "automationOverrideActive", "audioEngineActive",
            "recordQuantizationGrid", "recordQuantizeNoteLength", "loopEnabled",
            "loopStartBeats", "loopDurationBeats",
            "punchInEnabled", "punchOutEnabled", "punchInPositionBeats", "punchOutPositionBeats",
            "metronomeEnabled", "metronomeTicksEnabled",
            "metronomeVolumeNormalized", "preRoll", "timeSignatureNumerator",
            "timeSignatureDenominator", "fillModeActive", "defaultLaunchQuantization",
            "metronomeAudibleDuringPreRoll", "playStartPositionBeats", "playStartPositionSeconds",
            "crossfadeNormalized",
            "crossfadeRaw", "crossfadeDisplay", "clipLauncherPostRecordingAction",
            "clipLauncherPostRecordingTimeOffsetBeats",
        )
        val TRANSPORT_NAVIGATION_GUARD_FIELDS = listOf(
            "expectedPlaying", "expectedRecording", "expectedPositionBeats",
            "expectedPlayStartPositionBeats",
        )
        val TRANSPORT_NAVIGATION_FIELDS =
            (TRANSPORT_NAVIGATION_GUARD_FIELDS + "confirmNavigation").toSet()
        val TRANSPORT_BATCH_WRITABLE_FIELDS = listOf(
            "arrangerOverdubEnabled", "launcherOverdubEnabled", "loopEnabled", "loopStartBeats",
            "loopDurationBeats", "punchInEnabled", "punchOutEnabled",
            "punchInPositionBeats", "punchOutPositionBeats", "metronomeEnabled",
            "metronomeTicksEnabled", "metronomeVolumeNormalized", "preRoll",
            "timeSignatureNumerator", "timeSignatureDenominator", "fillModeActive",
            "defaultLaunchQuantization",
            "metronomeAudibleDuringPreRoll", "playStartPositionBeats", "crossfadeNormalized",
            "clipLauncherPostRecordingAction", "clipLauncherPostRecordingTimeOffsetBeats",
        )
        val AUTOMATION_WRITE_WRITABLE_FIELDS = listOf(
            "mode", "arrangerEnabled", "launcherEnabled", "resetOverrides",
        )
        val RECORD_QUANTIZATION_WRITABLE_FIELDS = listOf("grid", "quantizeNoteLength")
        val TRANSPORT_WRITABLE_FIELDS = listOf("playing", "recording", "tempo", "positionBeats") +
            TRANSPORT_BATCH_WRITABLE_FIELDS + AUTOMATION_WRITE_WRITABLE_FIELDS +
            RECORD_QUANTIZATION_WRITABLE_FIELDS
    }
}

