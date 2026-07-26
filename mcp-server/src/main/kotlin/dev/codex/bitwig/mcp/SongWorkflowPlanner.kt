package dev.codex.bitwig.mcp

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import kotlin.math.abs

internal data class SongWorkflowSnapshots(
    val project: JsonObject,
    val transport: JsonObject,
    val groove: JsonObject,
    val selectedClips: JsonObject,
)

internal class SongWorkflowPlanner(
    private val pluginCatalog: PluginCatalog,
    private val parameterSemanticCatalog: ParameterSemanticCatalog = ParameterSemanticCatalog.inMemory(),
) {
    private val gson: Gson = GsonBuilder().serializeNulls().create()

    fun evaluate(
        input: JsonObject,
        snapshots: SongWorkflowSnapshots,
        includeActions: Boolean,
    ): JsonObject {
        val blueprint = parseBlueprint(input)
        val issues = mutableListOf<WorkflowIssue>()
        val actions = mutableListOf<WorkflowAction>()
        val project = snapshots.project
        val observedProjectName = project.string("projectName")
        val projectReady = project.boolean("ready")
        val scenesReady = project.boolean("scenesReady")
        val projectMatches = observedProjectName == blueprint.projectName

        if (!projectReady) {
            issues += WorkflowIssue("error", "project_not_ready", "projectName", "Bitwig project observers are not ready")
        }
        if (!projectMatches) {
            issues += WorkflowIssue(
                "error",
                "project_name_mismatch",
                "projectName",
                "Blueprint targets '${blueprint.projectName}' but Bitwig reports '$observedProjectName'",
            )
        }
        if (!scenesReady && blueprint.scenes.isNotEmpty()) {
            issues += WorkflowIssue("error", "scene_bank_not_ready", "scenes", "Scene observers are not ready")
        }
        val grooveReady = blueprint.groove == null || snapshots.groove.boolean("ready")
        if (!grooveReady) {
            issues += WorkflowIssue("error", "groove_not_ready", "groove", "Groove observers are not ready")
        }

        val tracks = project.objectArray("tracks")
        val scenes = project.objectArray("scenes")
        val completeTracks = completeTrackInventory(project, tracks)
        val sceneInventoryRequired = blueprint.scenes.isNotEmpty() || blueprint.tracks.any { it.clips.isNotEmpty() }
        val completeScenes = completeSceneInventory(project, scenes)
        if (blueprint.requireCompleteTrackInventory && !completeTracks) {
            issues += WorkflowIssue(
                "error",
                "track_inventory_incomplete",
                "tracks",
                "A complete untruncated TrackBank window at position 0 is required for deterministic planning",
            )
            if (project.int("trackScrollPosition") != 0) {
                actions += action(
                    phase = "observation",
                    tool = "bitwig_set_track_page",
                    reason = "Return the all-channel TrackBank to position 0 before replanning",
                    arguments = jsonObject("startIndex" to 0),
                    barrier = true,
                )
            }
        }
        if (sceneInventoryRequired && !completeScenes) {
            issues += WorkflowIssue(
                "error",
                "scene_inventory_incomplete",
                "scenes",
                "A complete untruncated SceneBank window at position 0 is required for deterministic planning",
            )
            if (project.int("sceneScrollPosition") != 0) {
                actions += action(
                    phase = "observation",
                    tool = "bitwig_set_scene_page",
                    reason = "Return the SceneBank to position 0 before replanning",
                    arguments = jsonObject("startIndex" to 0),
                    barrier = true,
                )
            }
        }

        val writesAllowed = projectReady && projectMatches &&
            (!blueprint.requireCompleteTrackInventory || completeTracks) &&
            (!sceneInventoryRequired || completeScenes)
        if (writesAllowed) {
            planTransport(blueprint, snapshots.transport, actions)
            planAutomationWrite(blueprint, snapshots.transport, actions)
            planRecordingQuantization(blueprint, snapshots.transport, actions)
            planProjectCue(blueprint, project, actions)
            planGlobalTrackStates(blueprint, project, actions)
            if (grooveReady) planGroove(blueprint, snapshots.groove, actions)
        }

        val sceneMatches = planScenes(blueprint, scenes, writesAllowed, issues, actions)
        val trackMatches = planTracks(blueprint, tracks, writesAllowed, issues, actions)
        if (writesAllowed) {
            planParents(
                blueprint,
                trackMatches,
                project,
                tracks,
                completeTracks,
                issues,
                actions,
            )
            planMaster(blueprint.master, project.objectOrNull("master"), issues, actions)
            blueprint.tracks.forEach { desired ->
                val observed = trackMatches[desired.key] ?: return@forEach
                planTrackGroupExpanded(desired, observed, actions)
                planTrackMixer(desired, observed, actions)
                planTrackPerformanceRouting(desired, observed, actions)
                planTrackSends(desired, observed, issues, actions)
                planDeviceChain(
                    path = "tracks.${desired.key}.devices",
                    desired = desired.devices,
                    observed = observed.objectArray("devices"),
                    focus = observed.objectOrNull("deviceParameterFocus"),
                    target = DeviceTarget.Track(observed.int("observedBankIndex"), observed.string("channelId")),
                    issues = issues,
                    actions = actions,
                )
                planClips(
                    desired,
                    observed,
                    sceneMatches,
                    snapshots.selectedClips,
                    project.string("projectName"),
                    issues,
                    actions,
                )
            }
        }

        val phaseOrder = listOf(
            "observation",
            "configuration",
            "structure",
            "devices",
            "sound_design",
            "clips",
            "mixer",
        )
        val phases = phaseOrder.map { phase ->
            val phaseActions = actions.filter { it.phase == phase }
            mapOf(
                "phase" to phase,
                "status" to when {
                    phaseActions.isNotEmpty() -> "pending"
                    issues.any { it.severity == "error" && issuePhase(it.code) == phase } -> "blocked"
                    else -> "satisfied"
                },
                "actionCount" to phaseActions.size,
                "requiresRefreshBarrier" to phaseActions.any { it.barrier },
                "actions" to phaseActions.map(WorkflowAction::asMap),
            )
        }
        val nextActions = if (includeActions && writesAllowed) {
            nextExecutableActions(phaseOrder, actions).map(WorkflowAction::asMap)
        } else if (includeActions) {
            nextExecutableActions(listOf("observation"), actions).map(WorkflowAction::asMap)
        } else {
            emptyList()
        }
        val verificationIncomplete = issues.any { it.severity == "error" } || actions.isNotEmpty()
        val result = JsonObject().apply {
            addProperty("mode", if (includeActions) "dry_run" else "verify")
            addProperty("blueprintProjectName", blueprint.projectName)
            addProperty("observedProjectName", observedProjectName)
            addProperty("projectMatched", projectMatches)
            addProperty("projectReady", projectReady)
            addProperty("completeTrackInventory", completeTracks)
            addProperty("completeSceneInventory", completeScenes)
            addProperty("projectObservationRevision", project.long("projectObservationRevision"))
            addProperty("projectChangeRevision", project.long("projectChangeRevision"))
            addProperty("writesBlocked", !writesAllowed)
            addProperty("complete", !verificationIncomplete)
            add("summary", gson.toJsonTree(mapOf(
                "desiredTrackCount" to blueprint.tracks.size,
                "matchedTrackCount" to trackMatches.size,
                "desiredSceneCount" to blueprint.scenes.size,
                "matchedSceneCount" to sceneMatches.size,
                "plannedActionCount" to actions.size,
                "plannedGroupMoveCount" to actions.count { it.tool == "bitwig_move_tracks_into_group" },
                "plannedTopLevelMoveCount" to actions.count { it.tool == "bitwig_move_tracks_to_top_level" },
                "errorCount" to issues.count { it.severity == "error" },
                "warningCount" to issues.count { it.severity == "warning" },
            )))
            add("issues", gson.toJsonTree(issues.map(WorkflowIssue::asMap)))
            add("phases", gson.toJsonTree(phases))
            add("nextActions", gson.toJsonTree(nextActions))
            add("verifiedDomains", gson.toJsonTree(listOf(
                "transport",
                "automation_write",
                "recording_quantization",
                "project_cue",
                "global_track_states",
                "groove",
                "scenes",
                "track_structure",
                "existing_group_hierarchy",
                "top_level_track_hierarchy",
                "mixer_routing",
                "track_performance_routing",
                "track_scene_master_colors",
                "top_level_device_chains",
                "device_sound_configuration",
                "launcher_clip_presence",
                "selected_launcher_clip_notes",
                "selected_launcher_clip_note_expressions",
                "master_mixer_and_devices",
            )))
            add("officialApiLimitations", gson.toJsonTree(listOf(
                "Arranger clips cannot be enumerated, so the workflow covers Launcher clips only.",
                "Notes can be verified only for the currently selected Launcher clip and only when its note window is complete.",
                "Track, Scene, and device creation is asynchronous; barrier actions require a fresh plan call.",
                "Group tracks cannot be created through a dedicated official API 25 method.",
                "Existing non-empty groups and moves back to top level can be converged one guarded track move " +
                    "per target context and refresh cycle; empty-group first-child insertion remains unsupported.",
                "Device and Clip identities are composite snapshot guards, not stable IDs.",
                "Preset loading uses Bitwig's deprecated bounded preset catalog because API 25 exposes no modern " +
                    "non-UI preset-loading replacement.",
                "Workflow Remote Controls must target one exact page per device, and direct-parameter writes require " +
                    "user-confirmed semantic aliases whose requested indices fit one bounded snapshot window.",
                "The planner never deletes extra project content automatically.",
            )))
        }
        val blueprintDigest = songWorkflowDigest(input)
        val planDigest = songWorkflowDigest(JsonObject().apply {
            addProperty("blueprintDigest", blueprintDigest)
            addProperty("projectObservationRevision", project.long("projectObservationRevision"))
            addProperty("projectChangeRevision", project.long("projectChangeRevision"))
            addProperty("writesBlocked", !writesAllowed)
            add("nextActions", result.getAsJsonArray("nextActions").deepCopy())
        })
        result.addProperty("digestAlgorithm", "SHA-256")
        result.addProperty("blueprintDigest", blueprintDigest)
        result.addProperty("planDigest", planDigest)
        return result
    }

    private fun planTransport(
        blueprint: SongBlueprint,
        observed: JsonObject,
        actions: MutableList<WorkflowAction>,
    ) {
        val desired = blueprint.transport ?: return
        desired.doubleOrNull("tempoBpm")?.let { bpm ->
            if (!sameNumber(bpm, observed.double("tempo"))) {
                actions += action(
                    "configuration",
                    "bitwig_transport_set_tempo",
                    "Set the blueprint tempo",
                    jsonObject("bpm" to bpm),
                )
            }
        }
        val settings = JsonObject()
        TRANSPORT_SETTING_FIELDS.forEach { field ->
            val desiredValue = desired.get(field) ?: return@forEach
            val observedValue = observed.get(field)
            if (!jsonEquivalent(desiredValue, observedValue)) settings.add(field, desiredValue.deepCopy())
        }
        if (settings.size() > 0) {
            actions += action(
                "configuration",
                "bitwig_set_transport",
                "Apply blueprint transport and timeline settings",
                settings,
            )
        }
    }

    private fun planAutomationWrite(
        blueprint: SongBlueprint,
        observed: JsonObject,
        actions: MutableList<WorkflowAction>,
    ) {
        val desired = blueprint.automationWrite ?: return
        val changed = JsonObject()
        AUTOMATION_WRITE_FIELDS.forEach { (field, observedField) ->
            val desiredValue = desired.get(field) ?: return@forEach
            if (!jsonEquivalent(desiredValue, observed.get(observedField))) {
                changed.add(field, desiredValue.deepCopy())
            }
        }
        if (changed.size() == 0) return
        val enablesWriting = changed.get("arrangerEnabled")?.asBoolean == true ||
            changed.get("launcherEnabled")?.asBoolean == true
        if (enablesWriting) changed.addProperty("confirmAutomationWrite", true)
        actions += action(
            "configuration",
            "bitwig_set_automation_write",
            "Apply blueprint automation-write preparation",
            changed,
            destructive = enablesWriting,
        )
    }

    private fun planRecordingQuantization(
        blueprint: SongBlueprint,
        observed: JsonObject,
        actions: MutableList<WorkflowAction>,
    ) {
        val desired = blueprint.recordingQuantization ?: return
        val changed = JsonObject()
        RECORDING_QUANTIZATION_FIELDS.forEach { (field, observedField) ->
            val desiredValue = desired.get(field) ?: return@forEach
            if (!jsonEquivalent(desiredValue, observed.get(observedField))) {
                changed.add(field, desiredValue.deepCopy())
            }
        }
        if (changed.size() > 0) {
            actions += action(
                "configuration",
                "bitwig_set_recording_quantization",
                "Apply blueprint recording quantization",
                changed,
            )
        }
    }

    private fun planProjectCue(
        blueprint: SongBlueprint,
        observed: JsonObject,
        actions: MutableList<WorkflowAction>,
    ) {
        val desired = blueprint.cue ?: return
        val changed = JsonObject()
        PROJECT_CUE_FIELDS.forEach { (field, observedField) ->
            val desiredValue = desired.get(field) ?: return@forEach
            if (!jsonEquivalent(desiredValue, observed.get(observedField))) {
                changed.add(field, desiredValue.deepCopy())
            }
        }
        if (changed.size() > 0) {
            actions += action(
                "configuration",
                "bitwig_set_project_cue",
                "Apply blueprint project Cue output settings",
                changed,
            )
        }
    }

    private fun planGlobalTrackStates(
        blueprint: SongBlueprint,
        observed: JsonObject,
        actions: MutableList<WorkflowAction>,
    ) {
        val desired = blueprint.globalTrackStates ?: return
        val clear = JsonObject()
        GLOBAL_TRACK_STATE_FIELDS.forEach { (field, clearFlag) ->
            if (desired.has(field) && observed.boolean(field)) clear.addProperty(clearFlag, true)
        }
        if (clear.size() > 0) {
            actions += action(
                "configuration",
                "bitwig_clear_project_track_states",
                "Clear blueprint-disallowed global Solo, Mute, or Arm states",
                clear,
            )
        }
    }

    private fun planGroove(
        blueprint: SongBlueprint,
        observed: JsonObject,
        actions: MutableList<WorkflowAction>,
    ) {
        val desired = blueprint.groove ?: return
        val changed = JsonObject()
        GROOVE_FIELDS.forEach { (field, observedPath) ->
            val desiredValue = desired.get(field) ?: return@forEach
            val observedValue = observed.path(observedPath)
            if (!jsonEquivalent(desiredValue, observedValue)) changed.add(field, desiredValue.deepCopy())
        }
        if (changed.size() > 0) {
            actions += action("configuration", "bitwig_set_groove", "Apply blueprint Groove", changed)
        }
    }

    private fun planScenes(
        blueprint: SongBlueprint,
        observed: List<JsonObject>,
        writesAllowed: Boolean,
        issues: MutableList<WorkflowIssue>,
        actions: MutableList<WorkflowAction>,
    ): Map<String, SceneMatch> {
        val matches = linkedMapOf<String, SceneMatch>()
        blueprint.scenes.forEachIndexed { index, desired ->
            val current = observed.getOrNull(index)
            if (current == null) return@forEachIndexed
            matches[desired.key] = SceneMatch(index, desired.name, current.string("name"))
            if (current.string("name") != desired.name && writesAllowed) {
                actions += action(
                    "structure",
                    "bitwig_rename_scene",
                    "Rename Scene ${index + 1} to blueprint key '${desired.key}'",
                    jsonObject(
                        "sceneIndex" to index,
                        "expectedName" to current.string("name"),
                        "name" to desired.name,
                    ),
                    barrier = true,
                )
                return@forEachIndexed
            }
            if (writesAllowed && desired.color != null && !colorMatches(desired.color, current)) {
                actions += action(
                    "structure",
                    "bitwig_set_scene_color",
                    "Apply Scene color for blueprint key '${desired.key}'",
                    colorArguments(desired.color).apply {
                        addProperty("sceneIndex", index)
                        addProperty("expectedName", current.string("name"))
                    },
                )
            }
        }
        if (observed.size < blueprint.scenes.size) {
            val missing = blueprint.scenes.size - observed.size
            issues += WorkflowIssue("warning", "scenes_missing", "scenes", "$missing blueprint Scenes do not exist yet")
            if (writesAllowed) {
                actions += action(
                    "structure",
                    "bitwig_create_scenes",
                    "Append the missing blueprint Scenes; replan before renaming them",
                    jsonObject("count" to minOf(missing, 64)),
                    barrier = true,
                )
            }
        } else if (observed.size > blueprint.scenes.size) {
            issues += WorkflowIssue(
                "warning",
                "extra_scenes_preserved",
                "scenes",
                "${observed.size - blueprint.scenes.size} extra Scenes are preserved",
            )
        }
        return matches
    }

    private fun planTracks(
        blueprint: SongBlueprint,
        observed: List<JsonObject>,
        writesAllowed: Boolean,
        issues: MutableList<WorkflowIssue>,
        actions: MutableList<WorkflowAction>,
    ): Map<String, JsonObject> {
        val matches = linkedMapOf<String, JsonObject>()
        val claimedChannelIds = mutableSetOf<String>()
        blueprint.tracks.forEachIndexed { index, desired ->
            val nameMatches = if (!blueprint.strictTrackOrder && desired.expectedChannelId == null) {
                observed.filter { it.string("name") == desired.name }
            } else {
                emptyList()
            }
            if (nameMatches.size > 1) {
                issues += WorkflowIssue(
                    "error",
                    "track_match_ambiguous",
                    "tracks.${desired.key}",
                    "${nameMatches.size} observed tracks are named '${desired.name}'; supply expectedChannelId",
                )
                return@forEachIndexed
            }
            val match = when {
                desired.expectedChannelId != null -> observed.singleOrNull {
                    it.string("channelId") == desired.expectedChannelId
                }
                blueprint.strictTrackOrder -> observed.getOrNull(index)
                else -> nameMatches.singleOrNull()
            }
            if (match == null) {
                if (desired.expectedChannelId != null) {
                    issues += WorkflowIssue(
                        "error",
                        "expected_track_missing",
                        "tracks.${desired.key}.expectedChannelId",
                        "No observed track has guarded channelId '${desired.expectedChannelId}'",
                    )
                    return@forEachIndexed
                }
                if (desired.type == "group") {
                    issues += WorkflowIssue(
                        "error",
                        "group_creation_unsupported",
                        "tracks.${desired.key}",
                        "Missing group '${desired.name}' cannot be created through a dedicated API 25 method",
                    )
                } else {
                    issues += WorkflowIssue(
                        "warning",
                        "track_missing",
                        "tracks.${desired.key}",
                        "Blueprint track '${desired.name}' is missing",
                    )
                    if (writesAllowed) {
                        actions += action(
                            "structure",
                            "bitwig_create_track",
                            "Append missing ${desired.type} track '${desired.name}'; replan before renaming",
                            jsonObject("type" to desired.type, "position" to -1),
                            barrier = true,
                        )
                    }
                }
                return@forEachIndexed
            }
            val channelId = match.string("channelId")
            if (!claimedChannelIds.add(channelId)) {
                issues += WorkflowIssue(
                    "error",
                    "track_match_ambiguous",
                    "tracks.${desired.key}",
                    "Multiple blueprint tracks resolved to channelId '$channelId'",
                )
                return@forEachIndexed
            }
            if (!trackTypeMatches(desired.type, match)) {
                issues += WorkflowIssue(
                    "error",
                    "track_type_mismatch",
                    "tracks.${desired.key}.type",
                    "Expected ${desired.type} but observed '${match.string("trackType")}'",
                )
                return@forEachIndexed
            }
            matches[desired.key] = match
            if (match.string("name") != desired.name && writesAllowed) {
                actions += action(
                    "structure",
                    "bitwig_rename_track",
                    "Rename the guarded track for blueprint key '${desired.key}'",
                    jsonObject(
                        "trackIndex" to match.int("observedBankIndex"),
                        "expectedChannelId" to channelId,
                        "name" to desired.name,
                    ),
                )
            }
            if (writesAllowed && desired.color != null && !colorMatches(desired.color, match)) {
                actions += action(
                    "structure",
                    "bitwig_set_track_color",
                    "Apply track color for blueprint key '${desired.key}'",
                    colorArguments(desired.color).apply {
                        addProperty("trackIndex", match.int("observedBankIndex"))
                        addProperty("expectedChannelId", channelId)
                    },
                )
            }
        }
        if (observed.size > blueprint.tracks.size) {
            issues += WorkflowIssue(
                "warning",
                "extra_tracks_preserved",
                "tracks",
                "${observed.size - blueprint.tracks.size} extra observed tracks are preserved",
            )
        }
        return matches
    }

    private fun planParents(
        blueprint: SongBlueprint,
        matches: Map<String, JsonObject>,
        project: JsonObject,
        observedTracks: List<JsonObject>,
        completeTrackInventory: Boolean,
        issues: MutableList<WorkflowIssue>,
        actions: MutableList<WorkflowAction>,
    ) {
        val parentActions = mutableListOf<WorkflowAction>()
        val desiredTopLevelTracks = blueprint.tracks.filter { it.parentKey == null }
        desiredTopLevelTracks.forEachIndexed { sourcePosition, desired ->
            val observed = matches[desired.key] ?: return@forEachIndexed
            if (observed.nullableString("parentChannelId") != null) {
                val path = "tracks.${desired.key}.parentKey"
                val blocker = when {
                    !completeTrackInventory -> WorkflowIssue(
                        "error",
                        "parent_top_level_requires_complete_inventory",
                        path,
                        "Moving a track to top level requires a complete untruncated TrackBank at position 0",
                    )
                    desired.expectedChannelId == null -> WorkflowIssue(
                        "error",
                        "parent_top_level_requires_channel_id",
                        path,
                        "Supply expectedChannelId for '${desired.key}' before planning a top-level hierarchy write",
                    )
                    else -> null
                }
                if (blocker != null) {
                    issues += blocker
                    return@forEachIndexed
                }
                val nextSibling = desiredTopLevelTracks.drop(sourcePosition + 1)
                    .mapNotNull { matches[it.key] }
                    .firstOrNull { it.nullableString("parentChannelId") == null }
                val previousSibling = desiredTopLevelTracks.take(sourcePosition).asReversed()
                    .mapNotNull { matches[it.key] }
                    .firstOrNull { it.nullableString("parentChannelId") == null }
                val topLevelPlacement = when {
                    nextSibling != null -> "before"
                    previousSibling != null -> "after"
                    else -> "end"
                }
                val targetTrack = nextSibling ?: previousSibling
                val arguments = jsonObject(
                    "expectedProjectName" to project.string("projectName"),
                    "expectedTotalTrackCount" to project.int("totalTrackCount"),
                    "expectedTrackOrder" to observedTracks.map { it.string("channelId") },
                    "sources" to listOf(groupingTrackGuard(observed)),
                    "topLevelPlacement" to topLevelPlacement,
                    "confirmMove" to true,
                ).apply {
                    targetTrack?.let { add("targetTrack", groupingTrackGuard(it)) }
                }
                parentActions += action(
                    phase = "structure",
                    tool = "bitwig_move_tracks_to_top_level",
                    reason = "Move '${desired.name}' to project top level with exact project, track, parent, and " +
                        "top-level sibling guards",
                    arguments = arguments,
                    barrier = true,
                )
                issues += WorkflowIssue(
                    "warning",
                    "parent_membership_mismatch",
                    path,
                    "Observed track is grouped but the blueprint requests top level; one guarded move is planned " +
                        "before other structure writes",
                )
            }
        }

        val tracksByChannelId = observedTracks.associateBy { it.string("channelId") }
        blueprint.tracks.filter { it.parentKey != null }.groupBy { checkNotNull(it.parentKey) }
            .forEach { (parentKey, desiredChildren) ->
                val targetDesired = blueprint.tracks.single { it.key == parentKey }
                val targetGroup = matches[parentKey]
                if (targetGroup == null) {
                    desiredChildren.forEach { desired ->
                        if (matches[desired.key] != null) {
                            issues += WorkflowIssue(
                                "error",
                                "parent_track_unresolved",
                                "tracks.${desired.key}.parentKey",
                                "Parent blueprint key '$parentKey' is not resolved",
                            )
                        }
                    }
                    return@forEach
                }
                val targetChannelId = targetGroup.string("channelId")
                val mismatched = desiredChildren.filter { desired ->
                    matches[desired.key]?.nullableString("parentChannelId") != targetChannelId
                }.filter { matches[it.key] != null }
                if (mismatched.isEmpty()) return@forEach

                val sourceDesired = mismatched.first()
                val source = checkNotNull(matches[sourceDesired.key])
                val path = "tracks.${sourceDesired.key}.parentKey"
                val blocker = when {
                    !completeTrackInventory -> WorkflowIssue(
                        "error",
                        "parent_grouping_requires_complete_inventory",
                        path,
                        "Existing-group convergence requires a complete untruncated TrackBank at position 0",
                    )
                    sourceDesired.expectedChannelId == null || targetDesired.expectedChannelId == null -> WorkflowIssue(
                        "error",
                        "parent_grouping_requires_channel_ids",
                        path,
                        "Supply expectedChannelId for both '${sourceDesired.key}' and group '$parentKey' before " +
                            "planning a hierarchy write",
                    )
                    observedTrackIsAncestor(
                        source.string("channelId"),
                        targetChannelId,
                        tracksByChannelId,
                    ) -> WorkflowIssue(
                        "error",
                        "parent_grouping_current_ancestry_unsafe",
                        path,
                        "Source '${sourceDesired.key}' currently contains target group '$parentKey'",
                    )
                    observedTracks.none { it.nullableString("parentChannelId") == targetChannelId } -> WorkflowIssue(
                        "error",
                        "parent_grouping_empty_group_unsupported",
                        path,
                        "Target group '$parentKey' is empty and API 25 exposes no first-child insertion point",
                    )
                    else -> null
                }
                if (blocker != null) {
                    issues += blocker
                    return@forEach
                }

                val sourcePosition = desiredChildren.indexOf(sourceDesired)
                val nextSibling = desiredChildren.drop(sourcePosition + 1)
                    .mapNotNull { matches[it.key] }
                    .firstOrNull { it.nullableString("parentChannelId") == targetChannelId }
                val previousSibling = desiredChildren.take(sourcePosition).asReversed()
                    .mapNotNull { matches[it.key] }
                    .firstOrNull { it.nullableString("parentChannelId") == targetChannelId }
                val groupPlacement = when {
                    nextSibling != null -> "before"
                    previousSibling != null -> "after"
                    else -> "end"
                }
                val targetChild = nextSibling ?: previousSibling
                val arguments = jsonObject(
                    "expectedProjectName" to project.string("projectName"),
                    "expectedTotalTrackCount" to project.int("totalTrackCount"),
                    "expectedTrackOrder" to observedTracks.map { it.string("channelId") },
                    "sources" to listOf(groupingTrackGuard(source)),
                    "targetGroup" to groupingTrackGuard(targetGroup),
                    "groupPlacement" to groupPlacement,
                    "confirmMove" to true,
                ).apply {
                    targetChild?.let { add("targetChild", groupingTrackGuard(it)) }
                }
                parentActions += action(
                    phase = "structure",
                    tool = "bitwig_move_tracks_into_group",
                    reason = "Move '${sourceDesired.name}' into existing group '${targetDesired.name}' with exact " +
                        "project, track, parent, and sibling guards",
                    arguments = arguments,
                    barrier = true,
                )
                issues += WorkflowIssue(
                    "warning",
                    "parent_membership_mismatch",
                    path,
                    "Observed parent does not match group '$parentKey'; one guarded move is planned before other " +
                        "structure writes",
                )
            }

        if (parentActions.isNotEmpty()) {
            val firstStructureAction = actions.indexOfFirst { it.phase == "structure" }
            actions.addAll(if (firstStructureAction < 0) actions.size else firstStructureAction, parentActions)
        }
    }

    private fun groupingTrackGuard(track: JsonObject): JsonObject = JsonObject().apply {
        addProperty("trackIndex", track.int("observedBankIndex"))
        addProperty("expectedChannelId", track.string("channelId"))
        addProperty("expectedTrackName", track.string("name"))
        val parentChannelId = track.nullableString("parentChannelId")
        if (parentChannelId == null) {
            add("expectedParentChannelId", JsonNull.INSTANCE)
        } else {
            addProperty("expectedParentChannelId", parentChannelId)
        }
    }

    private fun observedTrackIsAncestor(
        possibleAncestorChannelId: String,
        channelId: String,
        tracksByChannelId: Map<String, JsonObject>,
    ): Boolean {
        val visited = mutableSetOf<String>()
        var current = tracksByChannelId[channelId]?.nullableString("parentChannelId")
        while (current != null && visited.add(current)) {
            if (current == possibleAncestorChannelId) return true
            current = tracksByChannelId[current]?.nullableString("parentChannelId")
        }
        return false
    }

    private fun planTrackMixer(
        desired: TrackBlueprint,
        observed: JsonObject,
        actions: MutableList<WorkflowAction>,
    ) {
        val mixer = desired.mixer ?: return
        val changed = changedFields(mixer, observed, TRACK_MIXER_FIELDS)
        if (changed.size() == 0) return
        changed.addProperty("trackIndex", observed.int("observedBankIndex"))
        changed.addProperty("expectedChannelId", observed.string("channelId"))
        actions += action("mixer", "bitwig_set_track_mixer", "Apply mixer for '${desired.name}'", changed)
    }

    private fun planTrackGroupExpanded(
        desired: TrackBlueprint,
        observed: JsonObject,
        actions: MutableList<WorkflowAction>,
    ) {
        val expanded = desired.groupExpanded ?: return
        if (observed.boolean("isGroupExpanded") == expanded) return
        actions += action(
            "structure",
            "bitwig_set_track_group_expanded",
            "Set Group expansion for '${desired.name}'",
            jsonObject(
                "trackIndex" to observed.int("observedBankIndex"),
                "expectedChannelId" to desired.expectedChannelId!!,
                "expanded" to expanded,
            ),
        )
    }

    private fun planTrackPerformanceRouting(
        desired: TrackBlueprint,
        observed: JsonObject,
        actions: MutableList<WorkflowAction>,
    ) {
        val routing = desired.performanceRouting ?: return
        val changed = changedFields(routing, observed, TRACK_PERFORMANCE_ROUTING_FIELDS)
        if (changed.size() == 0) return
        changed.addProperty("trackIndex", observed.int("observedBankIndex"))
        changed.addProperty("expectedChannelId", desired.expectedChannelId!!)
        actions += action(
            "mixer",
            "bitwig_set_track_performance_routing",
            "Apply performance routing for '${desired.name}'",
            changed,
        )
    }

    private fun planTrackSends(
        desired: TrackBlueprint,
        observed: JsonObject,
        issues: MutableList<WorkflowIssue>,
        actions: MutableList<WorkflowAction>,
    ) {
        val sends = observed.objectArray("sends")
        desired.sends.forEach { send ->
            val current = sends.getOrNull(send.sendIndex)
            if (current == null) {
                issues += WorkflowIssue(
                    "error",
                    "send_unavailable",
                    "tracks.${desired.key}.sends[${send.sendIndex}]",
                    "Send ${send.sendIndex} is outside the observed Send bank",
                )
                return@forEach
            }
            val targetName = current.string("name")
            if (targetName != send.expectedTargetName) {
                issues += WorkflowIssue(
                    "error",
                    "send_target_mismatch",
                    "tracks.${desired.key}.sends[${send.sendIndex}]",
                    "Expected Send target '${send.expectedTargetName}' but observed '$targetName'",
                )
                return@forEach
            }
            val changed = JsonObject().apply {
                send.settings.get("volumeNormalized")?.let { desiredValue ->
                    if (!jsonEquivalent(desiredValue, current.get("valueNormalized"))) {
                        add("volumeNormalized", desiredValue.deepCopy())
                    }
                }
                send.settings.get("enabled")?.let { desiredValue ->
                    if (!jsonEquivalent(desiredValue, current.get("enabled"))) add("enabled", desiredValue.deepCopy())
                }
                send.settings.get("mode")?.let { desiredValue ->
                    if (desiredValue.asString.uppercase() != current.string("mode").uppercase()) {
                        addProperty("mode", desiredValue.asString.lowercase())
                    }
                }
            }
            if (changed.size() == 0) return@forEach
            changed.addProperty("trackIndex", observed.int("observedBankIndex"))
            changed.addProperty("expectedChannelId", observed.string("channelId"))
            changed.addProperty("sendIndex", send.sendIndex)
            changed.addProperty("expectedSendName", targetName)
            actions += action("mixer", "bitwig_set_track_send", "Apply Send ${send.sendIndex} for '${desired.name}'", changed)
        }
    }

    private fun planMaster(
        desired: MasterBlueprint?,
        observed: JsonObject?,
        issues: MutableList<WorkflowIssue>,
        actions: MutableList<WorkflowAction>,
    ) {
        if (desired == null) return
        if (observed == null || !observed.boolean("ready")) {
            issues += WorkflowIssue("error", "master_not_ready", "master", "Master observers are not ready")
            return
        }
        desired.expectedChannelId?.let { expected ->
            if (observed.string("channelId") != expected) {
                issues += WorkflowIssue("error", "master_id_mismatch", "master.expectedChannelId", "Master channelId changed")
                return
            }
        }
        desired.mixer?.let { mixer ->
            val changed = changedFields(mixer, observed, MASTER_MIXER_FIELDS)
            if (changed.size() > 0) {
                changed.addProperty("expectedMasterChannelId", observed.string("channelId"))
                actions += action("mixer", "bitwig_set_master_mixer", "Apply blueprint Master mixer", changed)
            }
        }
        desired.color?.let { color ->
            if (!colorMatches(color, observed)) {
                actions += action(
                    "mixer",
                    "bitwig_set_master_color",
                    "Apply blueprint Master color",
                    colorArguments(color).apply {
                        addProperty("expectedChannelId", observed.string("channelId"))
                    },
                )
            }
        }
        planDeviceChain(
            path = "master.devices",
            desired = desired.devices,
            observed = observed.objectArray("devices"),
            focus = observed.objectOrNull("deviceParameterFocus"),
            target = DeviceTarget.Master(observed.string("channelId")),
            issues = issues,
            actions = actions,
        )
    }

    private fun planDeviceChain(
        path: String,
        desired: List<DeviceBlueprint>,
        observed: List<JsonObject>,
        focus: JsonObject?,
        target: DeviceTarget,
        issues: MutableList<WorkflowIssue>,
        actions: MutableList<WorkflowAction>,
    ) {
        desired.forEachIndexed { index, device ->
            val current = observed.getOrNull(index)
            if (current != null) {
                if (
                    current.string("name") != device.expectedDeviceName ||
                    current.string("deviceType") != device.expectedDeviceType
                ) {
                    issues += WorkflowIssue(
                        "error",
                        "device_order_or_identity_mismatch",
                        "$path[$index]",
                        "Observed '${current.string("name")}'/${current.string("presetName")} " +
                            "(${current.string("deviceType")}) does not match the blueprint device",
                    )
                } else {
                    planDeviceSoundConfiguration(
                        path = "$path[$index]",
                        desired = device,
                        observed = current,
                        deviceIndex = index,
                        focus = focus,
                        target = target,
                        issues = issues,
                        actions = actions,
                    )
                }
                return@forEachIndexed
            }
            val alias = device.catalogAlias
            if (alias == null) {
                issues += WorkflowIssue(
                    "error",
                    "missing_device_without_catalog_alias",
                    "$path[$index]",
                    "Missing device '${device.expectedDeviceName}' needs catalogAlias for insertion",
                )
                return@forEachIndexed
            }
            try {
                pluginCatalog.resolve(alias)
            } catch (error: Exception) {
                issues += WorkflowIssue("error", "catalog_alias_unresolved", "$path[$index].catalogAlias", error.message ?: alias)
                return@forEachIndexed
            }
            val arguments = when (target) {
                is DeviceTarget.Track -> jsonObject(
                    "trackIndex" to target.trackIndex,
                    "expectedChannelId" to target.channelId,
                    "location" to "end",
                    "catalogAlias" to alias,
                )
                is DeviceTarget.Master -> jsonObject(
                    "expectedMasterChannelId" to target.channelId,
                    "location" to "end",
                    "catalogAlias" to alias,
                )
            }
            actions += action(
                "devices",
                if (target is DeviceTarget.Track) "bitwig_insert_device" else "bitwig_insert_master_device",
                "Append missing device '${device.expectedDeviceName}'; replan after observer refresh",
                arguments,
                barrier = true,
            )
        }
        if (observed.size > desired.size) {
            issues += WorkflowIssue(
                "warning",
                "extra_devices_preserved",
                path,
                "${observed.size - desired.size} extra devices are preserved",
            )
        }
    }

    @Suppress("LongMethod", "LongParameterList")
    private fun planDeviceSoundConfiguration(
        path: String,
        desired: DeviceBlueprint,
        observed: JsonObject,
        deviceIndex: Int,
        focus: JsonObject?,
        target: DeviceTarget,
        issues: MutableList<WorkflowIssue>,
        actions: MutableList<WorkflowAction>,
    ) {
        val currentName = observed.string("name")
        val currentPresetName = observed.string("presetName")
        val currentType = observed.string("deviceType")
        val address = deviceAddressArguments(target, deviceIndex, currentName, currentPresetName)

        desired.enabled?.let { enabled ->
            if (observed.boolean("enabled") != enabled) {
                actions += action(
                    "sound_design",
                    if (target is DeviceTarget.Track) {
                        "bitwig_set_device_enabled"
                    } else {
                        "bitwig_set_master_device_enabled"
                    },
                    "Set '${desired.expectedDeviceName}' enabled state to $enabled",
                    address.deepCopy().apply { addProperty("enabled", enabled) },
                )
            }
        }

        val needsFocus = desired.desiredPresetName?.let { it != currentPresetName } == true ||
            desired.remoteControls.isNotEmpty() || desired.semanticParameters.isNotEmpty()
        if (!needsFocus) return

        val requestedPageIndex = desired.remoteControls.firstOrNull()?.pageIndex ?: 0
        val focusMatchesDevice = focus != null &&
            focus.boolean("ready") &&
            focus.boolean("cursorDeviceExists") &&
            focus.intOrNull("requestedDeviceIndex") == deviceIndex &&
            focus.int("cursorDevicePosition") == deviceIndex &&
            focus.string("cursorDeviceName") == currentName &&
            focus.string("cursorDevicePresetName") == currentPresetName &&
            focus.string("cursorDeviceType") == currentType
        if (!focusMatchesDevice) {
            actions += deviceFocusAction(
                target,
                address,
                requestedPageIndex,
                "Focus '${desired.expectedDeviceName}' independently and refresh its guarded parameter catalogs",
            )
            return
        }
        requireNotNull(focus)

        desired.desiredPresetName?.let { targetPresetName ->
            if (targetPresetName != currentPresetName) {
                if (!focus.boolean("presetNamesReady")) {
                    actions += deviceFocusAction(
                        target,
                        address,
                        requestedPageIndex,
                        "Refresh the preset catalog for '${desired.expectedDeviceName}'",
                    )
                    return
                }
                val matches = focus.stringArray("presetNames").mapIndexedNotNull { index, name ->
                    index.takeIf { name == targetPresetName }
                }
                when {
                    matches.size > 1 -> issues += WorkflowIssue(
                        "error",
                        "preset_target_ambiguous",
                        "$path.presetName",
                        "Preset '$targetPresetName' appears more than once in the observed bounded preset catalog",
                    )
                    matches.isEmpty() -> issues += WorkflowIssue(
                        "error",
                        "preset_target_unavailable",
                        "$path.presetName",
                        if (focus.boolean("presetNamesTruncated")) {
                            "Preset '$targetPresetName' is not in the bounded, truncated official preset catalog"
                        } else {
                            "Preset '$targetPresetName' is not in the observed official preset catalog"
                        },
                    )
                    else -> {
                        val arguments = address.deepCopy().apply {
                            remove("expectedPresetName")
                            addProperty("expectedCurrentPresetName", currentPresetName)
                            addProperty("presetIndex", matches.single())
                            addProperty("expectedTargetPresetName", targetPresetName)
                            if (target is DeviceTarget.Master) addProperty("target", "master")
                        }
                        actions += action(
                            "sound_design",
                            "bitwig_load_device_preset",
                            "Load exact preset '$targetPresetName' and refresh before applying parameters",
                            arguments,
                            barrier = true,
                        )
                    }
                }
                return
            }
        }

        val semanticEntries = desired.semanticParameters.mapNotNull { parameter ->
            val entry = try {
                parameterSemanticCatalog.resolve(parameter.alias).also {
                    pluginCatalog.resolve(it.pluginCatalogAlias)
                }
            } catch (error: Exception) {
                issues += WorkflowIssue(
                    "error",
                    "parameter_semantic_alias_unresolved",
                    "$path.parameters.${parameter.alias}",
                    error.message ?: parameter.alias,
                )
                return@mapNotNull null
            }
            when {
                entry.expectedDeviceName != currentName -> {
                    issues += WorkflowIssue(
                        "error",
                        "parameter_semantic_device_mismatch",
                        "$path.parameters.${parameter.alias}",
                        "Semantic alias '${entry.alias}' targets '${entry.expectedDeviceName}', not '$currentName'",
                    )
                    null
                }
                desired.catalogAlias != null && entry.pluginCatalogAlias != desired.catalogAlias.trim().lowercase() -> {
                    issues += WorkflowIssue(
                        "error",
                        "parameter_semantic_plugin_mismatch",
                        "$path.parameters.${parameter.alias}",
                        "Semantic alias '${entry.alias}' references plugin alias '${entry.pluginCatalogAlias}'",
                    )
                    null
                }
                parameter.valueNormalized !in entry.minimumNormalized..entry.maximumNormalized -> {
                    issues += WorkflowIssue(
                        "error",
                        "parameter_semantic_value_out_of_range",
                        "$path.parameters.${parameter.alias}.valueNormalized",
                        "Value ${parameter.valueNormalized} is outside semantic range " +
                            "${entry.minimumNormalized}..${entry.maximumNormalized}",
                    )
                    null
                }
                else -> parameter to entry
            }
        }
        if (semanticEntries.size == desired.semanticParameters.size && semanticEntries.isNotEmpty()) {
            if (!focus.boolean("directParametersReady")) {
                actions += deviceFocusAction(
                    target,
                    address,
                    requestedPageIndex,
                    "Refresh direct parameters for '${desired.expectedDeviceName}'",
                )
                return
            }
            val directParameterCount = focus.int("directParameterCount")
            val unavailable = semanticEntries.filter { (_, entry) -> entry.parameterIndex >= directParameterCount }
            if (unavailable.isNotEmpty()) {
                unavailable.forEach { (parameter, entry) ->
                    issues += WorkflowIssue(
                        "error",
                        "parameter_semantic_index_unavailable",
                        "$path.parameters.${parameter.alias}",
                        "Semantic parameter index ${entry.parameterIndex} is outside observed count $directParameterCount",
                    )
                }
            } else {
                val capacity = focus.int("directParameterCapacity")
                val minimumIndex = semanticEntries.minOf { it.second.parameterIndex }
                val maximumIndex = semanticEntries.maxOf { it.second.parameterIndex }
                if (capacity <= 0 || maximumIndex - minimumIndex >= capacity) {
                    issues += WorkflowIssue(
                        "error",
                        "parameter_semantic_window_unsupported",
                        "$path.parameters",
                        "All requested semantic parameters must fit one bounded direct-parameter window",
                    )
                } else {
                    val observedParameters = focus.objectArray("directParameters").associateBy { it.int("index") }
                    val missingFromWindow = semanticEntries.filter { (_, entry) ->
                        observedParameters[entry.parameterIndex] == null
                    }
                    if (missingFromWindow.isNotEmpty()) {
                        if (focus.int("directParameterStartIndex") == minimumIndex) {
                            missingFromWindow.forEach { (parameter, entry) ->
                                issues += WorkflowIssue(
                                    "error",
                                    "parameter_semantic_identity_unavailable",
                                    "$path.parameters.${parameter.alias}",
                                    "Direct parameter ${entry.parameterIndex} is missing from the requested window",
                                )
                            }
                        } else {
                            actions += action(
                                "sound_design",
                                if (target is DeviceTarget.Track) {
                                    "bitwig_set_device_direct_parameter_page"
                                } else {
                                    "bitwig_set_master_device_direct_parameter_page"
                                },
                                "Page the bounded direct-parameter window for semantic writes",
                                address.deepCopy().apply { addProperty("startIndex", minimumIndex) },
                                barrier = true,
                            )
                            return
                        }
                    } else {
                        semanticEntries.forEach { (parameter, entry) ->
                            val current = requireNotNull(observedParameters[entry.parameterIndex])
                            if (current.string("id") != entry.parameterId || current.string("name") != entry.parameterName) {
                                issues += WorkflowIssue(
                                    "error",
                                    "parameter_semantic_identity_mismatch",
                                    "$path.parameters.${parameter.alias}",
                                    "Observed parameter ${entry.parameterIndex} no longer matches semantic alias '${entry.alias}'",
                                )
                            } else if (
                                current.doubleOrNull("valueNormalized")?.let {
                                    sameNumber(it, parameter.valueNormalized)
                                } != true
                            ) {
                                actions += action(
                                    "sound_design",
                                    if (target is DeviceTarget.Track) {
                                        "bitwig_set_device_direct_parameter"
                                    } else {
                                        "bitwig_set_master_device_direct_parameter"
                                    },
                                    "Set semantic parameter '${entry.alias}' on '${desired.expectedDeviceName}'",
                                    address.deepCopy().apply {
                                        addProperty("parameterSemanticAlias", entry.alias)
                                        addProperty("valueNormalized", parameter.valueNormalized)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        val remotePage = desired.remoteControls.firstOrNull()
        if (remotePage != null) {
            val focusMatchesPageIndex = focus.int("requestedPageIndex") == remotePage.pageIndex &&
                focus.int("selectedPageIndex") == remotePage.pageIndex
            if (!focusMatchesPageIndex) {
                actions += deviceFocusAction(
                    target,
                    address,
                    remotePage.pageIndex,
                    "Focus exact Remote Controls page '${remotePage.expectedPageName}'",
                )
                return
            }
            if (focus.string("selectedPageName") != remotePage.expectedPageName) {
                issues += WorkflowIssue(
                    "error",
                    "remote_control_page_mismatch",
                    "$path.remoteControls",
                    "Remote Controls page ${remotePage.pageIndex} is named '${focus.string("selectedPageName")}', " +
                        "not '${remotePage.expectedPageName}'",
                )
                return
            }
            val remoteParameters = focus.objectArray("parameters").associateBy { it.int("index") }
            desired.remoteControls.forEach { control ->
                val current = remoteParameters[control.parameterIndex]
                if (current == null || current.string("name") != control.expectedParameterName) {
                    issues += WorkflowIssue(
                        "error",
                        "remote_control_identity_mismatch",
                        "$path.remoteControls[${control.parameterIndex}]",
                        "Remote Control ${control.parameterIndex} is missing or no longer named " +
                            "'${control.expectedParameterName}'",
                    )
                } else if (!sameNumber(current.double("valueNormalized"), control.valueNormalized)) {
                    actions += action(
                        "sound_design",
                        if (target is DeviceTarget.Track) {
                            "bitwig_set_device_remote_control"
                        } else {
                            "bitwig_set_master_device_remote_control"
                        },
                        "Set Remote Control '${control.expectedParameterName}' on '${desired.expectedDeviceName}'",
                        address.deepCopy().apply {
                            addProperty("pageIndex", control.pageIndex)
                            addProperty("expectedPageName", control.expectedPageName)
                            addProperty("parameterIndex", control.parameterIndex)
                            addProperty("expectedParameterName", control.expectedParameterName)
                            addProperty("valueNormalized", control.valueNormalized)
                        },
                    )
                }
            }
        }
    }

    private fun deviceAddressArguments(
        target: DeviceTarget,
        deviceIndex: Int,
        deviceName: String,
        presetName: String,
    ): JsonObject = when (target) {
        is DeviceTarget.Track -> jsonObject(
            "trackIndex" to target.trackIndex,
            "expectedChannelId" to target.channelId,
            "deviceIndex" to deviceIndex,
            "expectedDeviceName" to deviceName,
            "expectedPresetName" to presetName,
        )
        is DeviceTarget.Master -> jsonObject(
            "expectedMasterChannelId" to target.channelId,
            "deviceIndex" to deviceIndex,
            "expectedDeviceName" to deviceName,
            "expectedPresetName" to presetName,
        )
    }

    private fun deviceFocusAction(
        target: DeviceTarget,
        address: JsonObject,
        pageIndex: Int,
        reason: String,
    ): WorkflowAction = action(
        "sound_design",
        if (target is DeviceTarget.Track) {
            "bitwig_focus_device_parameters"
        } else {
            "bitwig_focus_master_device_parameters"
        },
        reason,
        address.deepCopy().apply { addProperty("pageIndex", pageIndex) },
        barrier = true,
    )

    private fun planClips(
        desiredTrack: TrackBlueprint,
        observedTrack: JsonObject,
        sceneMatches: Map<String, SceneMatch>,
        selectedClips: JsonObject,
        observedProjectName: String,
        issues: MutableList<WorkflowIssue>,
        actions: MutableList<WorkflowAction>,
    ) {
        val patterns = observedTrack.objectArray("launcherPatterns").associateBy { it.int("sceneIndex") }
        desiredTrack.clips.forEach { desired ->
            val scene = sceneMatches[desired.sceneKey]
            if (scene == null || scene.observedName != scene.desiredName) {
                issues += WorkflowIssue(
                    "error",
                    "clip_scene_unresolved",
                    "tracks.${desiredTrack.key}.clips.${desired.sceneKey}",
                    "Scene '${desired.sceneKey}' must exist with its blueprint name before Clip planning",
                )
                return@forEach
            }
            val pattern = patterns[scene.index]
            val selected = selectedClips.boolean("launcherExists") &&
                selectedClips.intOrNull("launcherTrackIndex") == observedTrack.int("observedBankIndex") &&
                selectedClips.intOrNull("launcherSceneIndex") == scene.index
            if (!selected) {
                actions += action(
                    "clips",
                    "bitwig_prepare_launcher_clip",
                    "Select ${desiredTrack.name}/${scene.desiredName} and create it if missing",
                    jsonObject(
                        "trackIndex" to observedTrack.int("observedBankIndex"),
                        "sceneIndex" to scene.index,
                        "expectedChannelId" to observedTrack.string("channelId"),
                        "createIfMissing" to (pattern == null),
                        "clipLengthBeats" to desired.lengthBeats,
                    ),
                    barrier = true,
                )
                return@forEach
            }
            val properties = selectedClips.objectValue("launcherProperties")
            val propertyChanges = changedFields(desired.properties, properties, CLIP_PROPERTY_FIELDS)
            if (properties.string("name") != desired.name) propertyChanges.addProperty("name", desired.name)
            if (propertyChanges.size() > 0) {
                propertyChanges.addProperty("trackIndex", observedTrack.int("observedBankIndex"))
                propertyChanges.addProperty("expectedChannelId", observedTrack.string("channelId"))
                propertyChanges.addProperty("sceneIndex", scene.index)
                propertyChanges.addProperty("expectedSceneName", scene.observedName)
                propertyChanges.addProperty("expectedClipName", properties.string("name"))
                actions += action(
                    "clips",
                    "bitwig_set_launcher_clip_properties",
                    "Apply Launcher Clip properties for ${desiredTrack.name}/${scene.desiredName}",
                    propertyChanges,
                    barrier = true,
                )
                return@forEach
            }
            if (desired.notes.isEmpty()) return@forEach
            if (properties.boolean("noteGridWindowMayExcludeNotes")) {
                issues += WorkflowIssue(
                    "error",
                    "clip_note_window_incomplete",
                    "tracks.${desiredTrack.key}.clips.${desired.sceneKey}.notes",
                    "Selected Launcher note grid may exclude part of the Clip; full blueprint convergence is unsafe",
                )
                return@forEach
            }
            if (properties.boolean("notesTruncated") && !desired.replaceExisting) {
                issues += WorkflowIssue(
                    "error",
                    "clip_note_snapshot_truncated",
                    "tracks.${desiredTrack.key}.clips.${desired.sceneKey}.notes",
                    "append mode requires a complete selected Launcher note snapshot",
                )
                return@forEach
            }
            if (
                !desired.replaceExisting &&
                !sameNumber(desired.stepSizeBeats, properties.double("noteGridStepSizeBeats"))
            ) {
                issues += WorkflowIssue(
                    "error",
                    "clip_append_grid_mismatch",
                    "tracks.${desiredTrack.key}.clips.${desired.sceneKey}.stepSizeBeats",
                    "append mode cannot change the selected Launcher note grid",
                )
                return@forEach
            }
            val observedNotes = properties.objectArray("notes")
            if (!notesMatch(desired, observedNotes)) {
                val noteIndicesToWrite = if (desired.replaceExisting) {
                    desired.notes.indices.toList()
                } else {
                    val conflicts = desired.notes.indices.filter { noteIndex ->
                        val desiredNote = desired.notes[noteIndex]
                        observedNotes.any { current ->
                            sameNoteAddress(desiredNote, current) && !noteMatches(desired, noteIndex, current)
                        }
                    }
                    if (conflicts.isNotEmpty()) {
                        issues += WorkflowIssue(
                            "error",
                            "clip_append_target_occupied",
                            "tracks.${desiredTrack.key}.clips.${desired.sceneKey}.notes",
                            "append mode cannot overwrite ${conflicts.size} occupied Launcher note target(s)",
                        )
                        return@forEach
                    }
                    desired.notes.indices.filterNot { noteIndex ->
                        observedNotes.any { current -> noteMatches(desired, noteIndex, current) }
                    }
                }
                if (noteIndicesToWrite.isEmpty()) return@forEach
                val notesToWrite = noteIndicesToWrite.map(desired.notes::get)
                val expressionsToWrite = JsonArray().apply {
                    noteIndicesToWrite.forEachIndexed { outputIndex, blueprintIndex ->
                        desired.noteExpressions[blueprintIndex]?.let { expression ->
                            add(expression.deepCopy().apply { addProperty("noteIndex", outputIndex) })
                        }
                    }
                }
                actions += action(
                    "clips",
                    "bitwig_write_selected_launcher_clip_notes",
                    "Safely write blueprint MIDI notes for ${desiredTrack.name}/${scene.desiredName}",
                    JsonObject().apply {
                        addProperty("expectedProjectName", observedProjectName)
                        addProperty("trackIndex", observedTrack.int("observedBankIndex"))
                        addProperty("expectedChannelId", observedTrack.string("channelId"))
                        addProperty("expectedTrackName", observedTrack.string("name"))
                        addProperty("expectedTrackPosition", observedTrack.int("position"))
                        addProperty("sceneIndex", scene.index)
                        addProperty("expectedSceneName", scene.observedName)
                        addProperty("expectedClipName", properties.string("name"))
                        addProperty("expectedPlayStartBeats", properties.double("playStartBeats"))
                        addProperty("expectedPlayStopBeats", properties.double("playStopBeats"))
                        addProperty("expectedLoopEnabled", properties.boolean("loopEnabled"))
                        addProperty("expectedLoopStartBeats", properties.double("loopStartBeats"))
                        addProperty("expectedLoopLengthBeats", properties.double("loopLengthBeats"))
                        addProperty("expectedColorRed", properties.double("colorRed"))
                        addProperty("expectedColorGreen", properties.double("colorGreen"))
                        addProperty("expectedColorBlue", properties.double("colorBlue"))
                        addProperty("expectedShuffleEnabled", properties.boolean("shuffleEnabled"))
                        addProperty("expectedAccentNormalized", properties.double("accentNormalized"))
                        addProperty("expectedLaunchQuantization", properties.string("launchQuantization"))
                        addProperty(
                            "expectedUseLoopStartAsQuantizationReference",
                            properties.boolean("useLoopStartAsQuantizationReference"),
                        )
                        addProperty("expectedLaunchLegato", properties.boolean("launchLegato"))
                        addProperty("expectedLaunchMode", properties.string("launchMode"))
                        addProperty(
                            "expectedNoteGridStepSizeBeats",
                            properties.double("noteGridStepSizeBeats"),
                        )
                        addProperty("expectedObservedNoteCount", properties.int("observedNoteCount"))
                        addProperty("expectedNotesTruncated", properties.boolean("notesTruncated"))
                        addProperty("stepSizeBeats", desired.stepSizeBeats)
                        addProperty("writeMode", if (desired.replaceExisting) "replace_all" else "append")
                        if (desired.replaceExisting) addProperty("confirmClearAllNotes", true)
                        add("notes", gson.toJsonTree(notesToWrite))
                        if (expressionsToWrite.size() > 0) add("noteExpressions", expressionsToWrite)
                    },
                    destructive = desired.replaceExisting,
                )
            }
        }
    }

    private fun notesMatch(desired: ClipBlueprint, observed: List<JsonObject>): Boolean {
        if (desired.replaceExisting && desired.notes.size != observed.size) return false
        return desired.notes.indices.all { noteIndex ->
            observed.any { current -> noteMatches(desired, noteIndex, current) }
        }
    }

    private fun colorMatches(desired: ColorBlueprint, observed: JsonObject): Boolean =
        sameNumber(desired.red, observed.double("colorRed")) &&
            sameNumber(desired.green, observed.double("colorGreen")) &&
            sameNumber(desired.blue, observed.double("colorBlue"))

    private fun colorArguments(color: ColorBlueprint): JsonObject = JsonObject().apply {
        addProperty("red", color.red)
        addProperty("green", color.green)
        addProperty("blue", color.blue)
    }

    private fun JsonObject.optionalColor(path: String): ColorBlueprint? {
        val fields = listOf("colorRed", "colorGreen", "colorBlue")
        val present = fields.count(::has)
        if (present == 0) return null
        if (present != fields.size) {
            throw IllegalArgumentException("$path must provide colorRed, colorGreen, and colorBlue together")
        }
        return ColorBlueprint(
            requiredFiniteDouble("colorRed").also { it.requireRange(0.0, 1.0, "$path.colorRed") },
            requiredFiniteDouble("colorGreen").also { it.requireRange(0.0, 1.0, "$path.colorGreen") },
            requiredFiniteDouble("colorBlue").also { it.requireRange(0.0, 1.0, "$path.colorBlue") },
        )
    }

    private fun sameNoteAddress(note: List<Double>, current: JsonObject): Boolean =
        sameNumber(note[0], current.double("startBeat")) &&
            note[1].toInt() == current.int("pitch") &&
            note.getOrElse(4) { 0.0 }.toInt() == current.int("channel")

    private fun noteMatches(desired: ClipBlueprint, noteIndex: Int, current: JsonObject): Boolean {
        val note = desired.notes[noteIndex]
        if (
            !sameNoteAddress(note, current) ||
            !sameNumber(note[2], current.double("durationBeats")) ||
            note.getOrElse(3) { 100.0 }.toInt() != current.int("velocityMidi")
        ) return false
        val expression = desired.noteExpressions[noteIndex] ?: return true
        return expression.entrySet().all { (field, expected) ->
            when (field) {
                "occurrence" -> current.boolean("occurrenceEnabled") && current.string(field) == expected.asString
                "recurrenceLength", "recurrenceMask" ->
                    current.boolean("recurrenceEnabled") && current.int(field) == expected.asInt
                "repeatCount" -> current.boolean("repeatEnabled") && current.int(field) == expected.asInt
                "muted" -> current.boolean(field) == expected.asBoolean
                "chance" -> current.boolean("chanceEnabled") && sameNumber(expected.asDouble, current.double(field))
                "repeatCurve", "repeatVelocityEnd", "repeatVelocityCurve" ->
                    current.boolean("repeatEnabled") && sameNumber(expected.asDouble, current.double(field))
                else -> sameNumber(expected.asDouble, current.double(field))
            }
        }
    }

    private fun parseBlueprint(input: JsonObject): SongBlueprint {
        val projectName = input.requiredNonBlankString("projectName")
        val strictTrackOrder = input.optionalBoolean("strictTrackOrder", true)
        val requireComplete = input.optionalBoolean("requireCompleteTrackInventory", true)
        val scenes = input.optionalObjectArray("scenes", 128).mapIndexed { index, scene ->
            SceneBlueprint(
                key = scene.requiredNonBlankString("key"),
                name = scene.requiredNonBlankString("name"),
                color = scene.optionalColor("scenes[$index]"),
            ).also {
                requireLength(it.key, 64, "scenes[$index].key")
                requireLength(it.name, 256, "scenes[$index].name")
            }
        }
        requireUnique(scenes.map { it.key }, "scene keys")
        val sceneKeys = scenes.map { it.key }.toSet()
        val tracks = input.optionalObjectArray("tracks", 64).mapIndexed { index, track ->
            val key = track.requiredNonBlankString("key")
            val name = track.requiredNonBlankString("name")
            val type = track.requiredNonBlankString("type").lowercase()
            if (type !in TRACK_TYPES) throw IllegalArgumentException("tracks[$index].type is unsupported")
            val devices = track.optionalObjectArray("devices", 16).mapIndexed { deviceIndex, device ->
                parseDevice(device, "tracks[$index].devices[$deviceIndex]")
            }
            val sends = track.optionalObjectArray("sends", 8).mapIndexed { sendIndex, send ->
                val indexValue = send.requiredInteger("sendIndex", 0, 7)
                val target = send.requiredNonBlankString("expectedTargetName")
                val settings = send.copySelected(SEND_FIELDS)
                if (settings.size() == 0) throw IllegalArgumentException("tracks[$index].sends[$sendIndex] has no writable field")
                validateNormalizedFields(settings, listOf("volumeNormalized"), "tracks[$index].sends[$sendIndex]")
                SendBlueprint(indexValue, target, settings)
            }
            requireUnique(sends.map { it.sendIndex.toString() }, "tracks[$index] send indices")
            val clips = track.optionalObjectArray("clips", 128).mapIndexed { clipIndex, clip ->
                val sceneKey = clip.requiredNonBlankString("sceneKey")
                if (sceneKey !in sceneKeys) {
                    throw IllegalArgumentException("tracks[$index].clips[$clipIndex].sceneKey is unknown")
                }
                val length = clip.requiredInteger("lengthBeats", 1, 1_024)
                val step = clip.optionalDouble("stepSizeBeats", 0.25, 1.0 / 960.0, 16.0)
                val notes = clip.optionalNoteTuples("notes", step)
                val noteExpressions = clip.optionalNoteExpressions("noteExpressions", notes.size)
                notes.forEachIndexed { noteIndex, note ->
                    if (note[0] + note[2] > length + 1e-7) {
                        throw IllegalArgumentException(
                            "tracks[$index].clips[$clipIndex].notes[$noteIndex] extends beyond lengthBeats",
                        )
                    }
                }
                val properties = clip.optionalObject("properties") ?: JsonObject()
                validateClipProperties(properties, "tracks[$index].clips[$clipIndex].properties")
                ClipBlueprint(
                    sceneKey,
                    clip.requiredNonBlankString("name"),
                    length,
                    step,
                    clip.optionalBoolean("replaceExisting", true),
                    notes,
                    noteExpressions,
                    properties,
                )
            }
            requireUnique(clips.map { it.sceneKey }, "tracks[$index] clip scene keys")
            val expectedChannelId = track.optionalNonBlankString("expectedChannelId")
            val groupExpanded = track.optionalBooleanOrNull("groupExpanded")
            if (groupExpanded != null) {
                if (type != "group") {
                    throw IllegalArgumentException("tracks[$index].groupExpanded is supported only for Group tracks")
                }
                if (expectedChannelId == null) {
                    throw IllegalArgumentException(
                        "tracks[$index].expectedChannelId is required with groupExpanded",
                    )
                }
            }
            val performanceRouting = track.optionalObject("performanceRouting")?.also {
                validatePerformanceRouting(it, type, "tracks[$index].performanceRouting")
                if (expectedChannelId == null) {
                    throw IllegalArgumentException(
                        "tracks[$index].expectedChannelId is required with performanceRouting",
                    )
                }
            }
            TrackBlueprint(
                key,
                name,
                type,
                expectedChannelId,
                track.optionalNonBlankString("parentKey"),
                track.optionalColor("tracks[$index]"),
                groupExpanded,
                track.optionalObject("mixer")?.also {
                    validateMixer(it, TRACK_MIXER_FIELDS, "tracks[$index].mixer")
                },
                performanceRouting,
                devices,
                sends,
                clips,
            )
        }
        requireUnique(tracks.map { it.key }, "track keys")
        val tracksByKey = tracks.associateBy { it.key }
        val trackKeys = tracksByKey.keys
        tracks.forEachIndexed { index, track ->
            track.parentKey?.let { parent ->
                if (parent !in trackKeys || parent == track.key) {
                    throw IllegalArgumentException("tracks[$index].parentKey must reference another track key")
                }
                if (tracksByKey.getValue(parent).type != "group") {
                    throw IllegalArgumentException("tracks[$index].parentKey must reference a group track key")
                }
            }
        }
        tracks.forEachIndexed { index, track ->
            val visited = mutableSetOf(track.key)
            var parentKey = track.parentKey
            while (parentKey != null) {
                if (!visited.add(parentKey)) {
                    throw IllegalArgumentException("tracks[$index].parentKey hierarchy must be acyclic")
                }
                parentKey = tracksByKey.getValue(parentKey).parentKey
            }
        }
        val transport = input.optionalObject("transport")?.also(::validateTransport)
        val automationWrite = input.optionalObject("automationWrite")?.also(::validateAutomationWrite)
        val recordingQuantization = input.optionalObject("recordingQuantization")
            ?.also(::validateRecordingQuantization)
        val cue = input.optionalObject("cue")?.also(::validateProjectCue)
        val globalTrackStates = input.optionalObject("globalTrackStates")?.also(::validateGlobalTrackStates)
        val groove = input.optionalObject("groove")?.also(::validateGroove)
        val master = input.optionalObject("master")?.let { master ->
            MasterBlueprint(
                master.optionalNonBlankString("expectedChannelId"),
                master.optionalColor("master"),
                master.optionalObject("mixer")?.also {
                    validateMixer(it, MASTER_MIXER_FIELDS, "master.mixer")
                },
                master.optionalObjectArray("devices", 16).mapIndexed { index, device ->
                    parseDevice(device, "master.devices[$index]")
                },
            )
        }
        return SongBlueprint(
            projectName,
            strictTrackOrder,
            requireComplete,
            transport,
            automationWrite,
            recordingQuantization,
            cue,
            globalTrackStates,
            groove,
            scenes,
            tracks,
            master,
        )
    }

    private fun parseDevice(device: JsonObject, path: String): DeviceBlueprint {
        val preferredPreset = device.optionalNonBlankString("presetName")?.also {
            requireLength(it, 256, "$path.presetName")
        }
        val compatibilityPreset = device.get("expectedPresetName")?.let {
            val value = device.requiredString("expectedPresetName")
            requireLength(value, 256, "$path.expectedPresetName")
            value.takeIf(String::isNotBlank)
        }
        if (preferredPreset != null && compatibilityPreset != null && preferredPreset != compatibilityPreset) {
            throw IllegalArgumentException("$path.presetName and expectedPresetName must match when both are supplied")
        }
        val remoteControls = device.optionalObjectArray("remoteControls", 64).mapIndexed { index, control ->
            RemoteControlBlueprint(
                pageIndex = control.requiredInteger("pageIndex", 0, 255),
                expectedPageName = control.requiredNonBlankString("expectedPageName").also {
                    requireLength(it, 256, "$path.remoteControls[$index].expectedPageName")
                },
                parameterIndex = control.requiredInteger("parameterIndex", 0, 7),
                expectedParameterName = control.requiredNonBlankString("expectedParameterName").also {
                    requireLength(it, 256, "$path.remoteControls[$index].expectedParameterName")
                },
                valueNormalized = control.requiredFiniteDouble("valueNormalized").also {
                    it.requireRange(0.0, 1.0, "$path.remoteControls[$index].valueNormalized")
                },
            )
        }
        requireUnique(
            remoteControls.map { "${it.pageIndex}:${it.parameterIndex}" },
            "$path Remote Control page/index addresses",
        )
        if (remoteControls.map { it.pageIndex to it.expectedPageName }.toSet().size > 1) {
            throw IllegalArgumentException("$path.remoteControls must target one exact Remote Controls page")
        }
        val semanticParameters = device.optionalObjectArray("parameters", 512).mapIndexed { index, parameter ->
            SemanticParameterBlueprint(
                alias = parameter.requiredNonBlankString("parameterSemanticAlias").also {
                    requireLength(it, 96, "$path.parameters[$index].parameterSemanticAlias")
                },
                valueNormalized = parameter.requiredFiniteDouble("valueNormalized").also {
                    it.requireRange(0.0, 1.0, "$path.parameters[$index].valueNormalized")
                },
            )
        }
        requireUnique(semanticParameters.map { it.alias.lowercase() }, "$path parameter semantic aliases")
        return DeviceBlueprint(
            expectedDeviceName = device.requiredNonBlankString("expectedDeviceName").also {
                requireLength(it, 256, "$path.expectedDeviceName")
            },
            desiredPresetName = preferredPreset ?: compatibilityPreset,
            expectedDeviceType = device.requiredNonBlankString("expectedDeviceType").also {
                requireLength(it, 256, "$path.expectedDeviceType")
            },
            catalogAlias = device.optionalNonBlankString("catalogAlias"),
            enabled = device.optionalBooleanOrNull("enabled"),
            remoteControls = remoteControls,
            semanticParameters = semanticParameters,
        )
    }

    private fun validateTransport(transport: JsonObject) {
        transport.keys().forEach { field ->
            if (field != "tempoBpm" && field !in TRANSPORT_SETTING_FIELDS) {
                throw IllegalArgumentException("transport.$field is unsupported")
            }
        }
        transport.doubleOrNull("tempoBpm")?.let {
            if (it !in 20.0..666.0) throw IllegalArgumentException("transport.tempoBpm must be 20..666")
        }
        transport.doubleOrNull("loopStartBeats")?.requireRange(0.0, 10_000_000.0, "transport.loopStartBeats")
        transport.doubleOrNull("loopDurationBeats")?.requireRange(1.0 / 960.0, 10_000_000.0, "transport.loopDurationBeats")
        transport.intOrNull("timeSignatureNumerator")?.let {
            if (it !in 1..64) throw IllegalArgumentException("transport.timeSignatureNumerator must be 1..64")
        }
        transport.intOrNull("timeSignatureDenominator")?.let {
            if (it !in TIME_SIGNATURE_DENOMINATORS) {
                throw IllegalArgumentException("transport.timeSignatureDenominator is unsupported")
            }
        }
    }

    private fun validateAutomationWrite(settings: JsonObject) {
        if (settings.size() == 0) throw IllegalArgumentException("automationWrite must not be empty")
        settings.keySet().forEach { field ->
            if (field !in AUTOMATION_WRITE_FIELDS) {
                throw IllegalArgumentException("automationWrite.$field is unsupported")
            }
        }
        settings.get("mode")?.let {
            if (!it.isJsonPrimitive || !it.asJsonPrimitive.isString || it.asString !in AUTOMATION_WRITE_MODES) {
                throw IllegalArgumentException("automationWrite.mode is unsupported")
            }
        }
        listOf("arrangerEnabled", "launcherEnabled").forEach { field ->
            settings.get(field)?.let {
                if (!it.isJsonPrimitive || !it.asJsonPrimitive.isBoolean) {
                    throw IllegalArgumentException("automationWrite.$field must be a boolean")
                }
            }
        }
    }

    private fun validateRecordingQuantization(settings: JsonObject) {
        if (settings.size() == 0) throw IllegalArgumentException("recordingQuantization must not be empty")
        settings.keySet().forEach { field ->
            if (field !in RECORDING_QUANTIZATION_FIELDS) {
                throw IllegalArgumentException("recordingQuantization.$field is unsupported")
            }
        }
        settings.get("grid")?.let {
            if (!it.isJsonPrimitive || !it.asJsonPrimitive.isString || it.asString !in RECORD_QUANTIZATION_GRIDS) {
                throw IllegalArgumentException("recordingQuantization.grid is unsupported")
            }
        }
        settings.get("quantizeNoteLength")?.let {
            if (!it.isJsonPrimitive || !it.asJsonPrimitive.isBoolean) {
                throw IllegalArgumentException("recordingQuantization.quantizeNoteLength must be a boolean")
            }
        }
    }

    private fun validateProjectCue(cue: JsonObject) {
        if (cue.size() == 0) throw IllegalArgumentException("cue must not be empty")
        cue.keys().forEach { if (it !in PROJECT_CUE_FIELDS) throw IllegalArgumentException("cue.$it is unsupported") }
        validateNormalizedFields(cue, PROJECT_CUE_FIELDS.keys, "cue")
    }

    private fun validateGlobalTrackStates(states: JsonObject) {
        if (states.size() == 0) throw IllegalArgumentException("globalTrackStates must not be empty")
        states.keys().forEach { field ->
            if (field !in GLOBAL_TRACK_STATE_FIELDS) {
                throw IllegalArgumentException("globalTrackStates.$field is unsupported")
            }
            val value = states.get(field)
            if (!value.isJsonPrimitive || !value.asJsonPrimitive.isBoolean || value.asBoolean) {
                throw IllegalArgumentException("globalTrackStates.$field can only target false")
            }
        }
    }

    private fun validateGroove(groove: JsonObject) {
        groove.keys().forEach { if (it !in GROOVE_FIELDS.keys) throw IllegalArgumentException("groove.$it is unsupported") }
        validateNormalizedFields(groove, GROOVE_FIELDS.keys.filter { it != "enabled" }, "groove")
    }

    private fun validateMixer(mixer: JsonObject, fields: Set<String>, path: String) {
        if (mixer.size() == 0) throw IllegalArgumentException("$path must contain at least one field")
        mixer.keys().forEach { if (it !in fields) throw IllegalArgumentException("$path.$it is unsupported") }
        validateNormalizedFields(mixer, fields.filter { it.endsWith("Normalized") }, path)
    }

    private fun validatePerformanceRouting(routing: JsonObject, trackType: String, path: String) {
        if (routing.size() == 0) throw IllegalArgumentException("$path must contain at least one field")
        routing.keys().forEach {
            if (it !in TRACK_PERFORMANCE_ROUTING_FIELDS) throw IllegalArgumentException("$path.$it is unsupported")
        }
        routing.get("crossFadeMode")?.let {
            if (!it.isJsonPrimitive || !it.asJsonPrimitive.isString || it.asString !in TRACK_CROSSFADE_MODES) {
                throw IllegalArgumentException("$path.crossFadeMode must be A, B, or AB")
            }
        }
        routing.get("effectTrackPreFader")?.let {
            if (trackType != "effect") throw IllegalArgumentException("$path.effectTrackPreFader requires an effect track")
            if (!it.isJsonPrimitive || !it.asJsonPrimitive.isBoolean) {
                throw IllegalArgumentException("$path.effectTrackPreFader must be a boolean")
            }
        }
    }

    private fun validateClipProperties(properties: JsonObject, path: String) {
        properties.keys().forEach { if (it !in CLIP_PROPERTY_FIELDS) throw IllegalArgumentException("$path.$it is unsupported") }
        validateNormalizedFields(properties, listOf("accentNormalized", "colorRed", "colorGreen", "colorBlue"), path)
    }

    private fun validateNormalizedFields(values: JsonObject, fields: Collection<String>, path: String) {
        fields.forEach { field -> values.doubleOrNull(field)?.requireRange(0.0, 1.0, "$path.$field") }
    }

    private fun completeTrackInventory(project: JsonObject, tracks: List<JsonObject>): Boolean =
        project.int("trackScrollPosition") == 0 &&
            !project.boolean("tracksBeforeWindow") &&
            !project.boolean("tracksAfterWindow") &&
            !project.boolean("tracksTruncated") &&
            project.int("totalTrackCount") <= project.int("trackCapacity") &&
            tracks.size == project.int("totalTrackCount") &&
            tracks.map { it.int("observedBankIndex") } == tracks.indices.toList() &&
            tracks.all { it.string("channelId").isNotBlank() } &&
            tracks.map { it.string("channelId") }.toSet().size == tracks.size

    private fun completeSceneInventory(project: JsonObject, scenes: List<JsonObject>): Boolean =
        project.boolean("scenesReady") &&
            project.int("sceneScrollPosition") == 0 &&
            !project.boolean("scenesBeforeWindow") &&
            !project.boolean("scenesAfterWindow") &&
            !project.boolean("scenesTruncated") &&
            project.int("totalSceneCount") <= project.int("sceneCapacity") &&
            scenes.size == project.int("totalSceneCount") &&
            scenes.map { it.int("observedBankIndex") } == scenes.indices.toList()

    private fun changedFields(desired: JsonObject, observed: JsonObject, fields: Set<String>): JsonObject =
        JsonObject().apply {
            fields.forEach { field ->
                val desiredValue = desired.get(field) ?: return@forEach
                if (!jsonEquivalent(desiredValue, observed.get(field))) add(field, desiredValue.deepCopy())
            }
        }

    private fun nextExecutableActions(
        phaseOrder: List<String>,
        actions: List<WorkflowAction>,
    ): List<WorkflowAction> {
        val phaseActions = phaseOrder.firstNotNullOfOrNull { phase ->
            actions.filter { it.phase == phase }.takeIf { it.isNotEmpty() }
        } ?: return emptyList()
        val result = mutableListOf<WorkflowAction>()
        phaseActions.forEach { action ->
            result += action
            if (action.barrier) return result
        }
        return result
    }

    private fun action(
        phase: String,
        tool: String,
        reason: String,
        arguments: JsonObject,
        barrier: Boolean = false,
        destructive: Boolean = false,
    ): WorkflowAction {
        require(tool in SongWorkflowActionDispatcher.BRIDGE_METHODS) {
            "Song Workflow action '$tool' has no execution dispatcher mapping"
        }
        return WorkflowAction(
            phase = phase,
            tool = tool,
            reason = reason,
            arguments = arguments,
            barrier = barrier,
            destructive = destructive,
            idempotent = tool !in NON_IDEMPOTENT_ACTION_TOOLS,
        )
    }

    private fun trackTypeMatches(expected: String, observed: JsonObject): Boolean = when (expected) {
        "group" -> observed.boolean("isGroup")
        else -> observed.string("trackType").lowercase().contains(expected)
    }

    private fun issuePhase(code: String): String = when {
        code.contains("inventory") -> "observation"
        code.contains("scene") || code.contains("track") || code.contains("parent") -> "structure"
        code.contains("preset") || code.contains("parameter") || code.contains("remote_control") ||
            code.contains("focus") -> "sound_design"
        code.contains("device") || code.contains("catalog") -> "devices"
        code.contains("clip") -> "clips"
        code.contains("send") || code.contains("mixer") || code.contains("master") -> "mixer"
        else -> "configuration"
    }

    private fun jsonEquivalent(left: JsonElement?, right: JsonElement?): Boolean {
        if (left == null || right == null || left is JsonNull || right is JsonNull) return left == right
        if (left.isJsonPrimitive && right.isJsonPrimitive && left.asJsonPrimitive.isNumber && right.asJsonPrimitive.isNumber) {
            return sameNumber(left.asDouble, right.asDouble)
        }
        return left == right
    }

    private fun sameNumber(left: Double, right: Double): Boolean = abs(left - right) <= 1e-7

    private fun jsonObject(vararg fields: Pair<String, Any?>): JsonObject = JsonObject().apply {
        fields.forEach { (name, value) -> add(name, gson.toJsonTree(value)) }
    }

    private data class SongBlueprint(
        val projectName: String,
        val strictTrackOrder: Boolean,
        val requireCompleteTrackInventory: Boolean,
        val transport: JsonObject?,
        val automationWrite: JsonObject?,
        val recordingQuantization: JsonObject?,
        val cue: JsonObject?,
        val globalTrackStates: JsonObject?,
        val groove: JsonObject?,
        val scenes: List<SceneBlueprint>,
        val tracks: List<TrackBlueprint>,
        val master: MasterBlueprint?,
    )

    private data class SceneBlueprint(val key: String, val name: String, val color: ColorBlueprint?)

    private data class TrackBlueprint(
        val key: String,
        val name: String,
        val type: String,
        val expectedChannelId: String?,
        val parentKey: String?,
        val color: ColorBlueprint?,
        val groupExpanded: Boolean?,
        val mixer: JsonObject?,
        val performanceRouting: JsonObject?,
        val devices: List<DeviceBlueprint>,
        val sends: List<SendBlueprint>,
        val clips: List<ClipBlueprint>,
    )

    private data class DeviceBlueprint(
        val expectedDeviceName: String,
        val desiredPresetName: String?,
        val expectedDeviceType: String,
        val catalogAlias: String?,
        val enabled: Boolean?,
        val remoteControls: List<RemoteControlBlueprint>,
        val semanticParameters: List<SemanticParameterBlueprint>,
    )

    private data class RemoteControlBlueprint(
        val pageIndex: Int,
        val expectedPageName: String,
        val parameterIndex: Int,
        val expectedParameterName: String,
        val valueNormalized: Double,
    )

    private data class SemanticParameterBlueprint(
        val alias: String,
        val valueNormalized: Double,
    )

    private data class SendBlueprint(
        val sendIndex: Int,
        val expectedTargetName: String,
        val settings: JsonObject,
    )

    private data class ClipBlueprint(
        val sceneKey: String,
        val name: String,
        val lengthBeats: Int,
        val stepSizeBeats: Double,
        val replaceExisting: Boolean,
        val notes: List<List<Double>>,
        val noteExpressions: Map<Int, JsonObject>,
        val properties: JsonObject,
    )

    private data class MasterBlueprint(
        val expectedChannelId: String?,
        val color: ColorBlueprint?,
        val mixer: JsonObject?,
        val devices: List<DeviceBlueprint>,
    )

    private data class SceneMatch(val index: Int, val desiredName: String, val observedName: String)

    private data class ColorBlueprint(val red: Double, val green: Double, val blue: Double)

    private sealed interface DeviceTarget {
        data class Track(val trackIndex: Int, val channelId: String) : DeviceTarget
        data class Master(val channelId: String) : DeviceTarget
    }

    private data class WorkflowIssue(
        val severity: String,
        val code: String,
        val path: String,
        val message: String,
    ) {
        fun asMap() = mapOf("severity" to severity, "code" to code, "path" to path, "message" to message)
    }

    private data class WorkflowAction(
        val phase: String,
        val tool: String,
        val reason: String,
        val arguments: JsonObject,
        val barrier: Boolean,
        val destructive: Boolean,
        val idempotent: Boolean,
    ) {
        fun asMap() = mapOf(
            "phase" to phase,
            "tool" to tool,
            "reason" to reason,
            "arguments" to arguments,
            "requiresRefreshBarrier" to barrier,
            "readOnly" to false,
            "destructive" to destructive,
            "idempotent" to idempotent,
        )
    }

    private companion object {
        val TRACK_TYPES = setOf("audio", "instrument", "effect", "group")
        val TRACK_MIXER_FIELDS = setOf(
            "volumeNormalized", "panNormalized", "muted", "soloed", "activated", "armed",
        )
        val TRACK_PERFORMANCE_ROUTING_FIELDS = setOf("crossFadeMode", "effectTrackPreFader")
        val TRACK_CROSSFADE_MODES = setOf("A", "B", "AB")
        val MASTER_MIXER_FIELDS = setOf(
            "volumeNormalized", "panNormalized", "muted", "soloed", "activated",
        )
        val SEND_FIELDS = setOf("volumeNormalized", "enabled", "mode")
        val TRANSPORT_SETTING_FIELDS = setOf(
            "arrangerOverdubEnabled", "launcherOverdubEnabled", "loopEnabled", "loopStartBeats",
            "loopDurationBeats", "punchInEnabled", "punchOutEnabled", "punchInPositionBeats",
            "punchOutPositionBeats", "metronomeEnabled", "metronomeTicksEnabled",
            "metronomeVolumeNormalized", "preRoll", "timeSignatureNumerator",
            "timeSignatureDenominator", "fillModeActive", "defaultLaunchQuantization",
            "metronomeAudibleDuringPreRoll", "playStartPositionBeats", "crossfadeNormalized",
            "clipLauncherPostRecordingAction", "clipLauncherPostRecordingTimeOffsetBeats",
        )
        val AUTOMATION_WRITE_FIELDS = linkedMapOf(
            "mode" to "automationWriteMode",
            "arrangerEnabled" to "arrangerAutomationWriteEnabled",
            "launcherEnabled" to "launcherAutomationWriteEnabled",
        )
        val AUTOMATION_WRITE_MODES = setOf("latch", "touch", "write")
        val RECORDING_QUANTIZATION_FIELDS = linkedMapOf(
            "grid" to "recordQuantizationGrid",
            "quantizeNoteLength" to "recordQuantizeNoteLength",
        )
        val RECORD_QUANTIZATION_GRIDS = setOf("OFF", "1/32", "1/16", "1/8", "1/4")
        val PROJECT_CUE_FIELDS = linkedMapOf(
            "volumeNormalized" to "cueVolumeNormalized",
            "mixNormalized" to "cueMixNormalized",
        )
        val GLOBAL_TRACK_STATE_FIELDS = linkedMapOf(
            "hasSoloedTracks" to "clearSolo",
            "hasMutedTracks" to "clearMute",
            "hasArmedTracks" to "clearArm",
        )
        val GROOVE_FIELDS = linkedMapOf(
            "enabled" to listOf("enabled"),
            "shuffleAmountNormalized" to listOf("shuffleAmount", "normalized"),
            "shuffleRateNormalized" to listOf("shuffleRate", "normalized"),
            "accentAmountNormalized" to listOf("accentAmount", "normalized"),
            "accentRateNormalized" to listOf("accentRate", "normalized"),
            "accentPhaseNormalized" to listOf("accentPhase", "normalized"),
        )
        val CLIP_PROPERTY_FIELDS = setOf(
            "shuffleEnabled", "accentNormalized", "playStartBeats", "playStopBeats", "loopEnabled",
            "loopStartBeats", "loopLengthBeats", "launchQuantization",
            "useLoopStartAsQuantizationReference", "launchLegato", "launchMode",
            "colorRed", "colorGreen", "colorBlue",
        )
        val TIME_SIGNATURE_DENOMINATORS = setOf(1, 2, 4, 8, 16, 32, 64)
        val NON_IDEMPOTENT_ACTION_TOOLS = setOf(
            "bitwig_create_track",
            "bitwig_create_scenes",
            "bitwig_insert_device",
            "bitwig_insert_master_device",
            "bitwig_write_selected_launcher_clip_notes",
        )
    }
}

private fun JsonObject.requiredString(name: String): String {
    val value = get(name)
    if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isString) {
        throw IllegalArgumentException("$name must be a string")
    }
    return value.asString
}

private fun JsonObject.requiredNonBlankString(name: String): String = requiredString(name).also {
    if (it.isBlank()) throw IllegalArgumentException("$name must not be blank")
}

private fun JsonObject.requiredInteger(name: String, minimum: Int, maximum: Int): Int =
    intOrNull(name)?.also {
        if (it !in minimum..maximum) throw IllegalArgumentException("$name must be $minimum..$maximum")
    } ?: throw IllegalArgumentException("$name must be an integer")

private fun JsonObject.requiredFiniteDouble(name: String): Double {
    val value = get(name)
    if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) {
        throw IllegalArgumentException("$name must be a finite number")
    }
    return value.asDouble.also {
        if (!it.isFinite()) throw IllegalArgumentException("$name must be a finite number")
    }
}

private fun JsonObject.optionalNonBlankString(name: String): String? {
    val value = get(name) ?: return null
    if (!value.isJsonPrimitive || !value.asJsonPrimitive.isString || value.asString.isBlank()) {
        throw IllegalArgumentException("$name must be a non-blank string")
    }
    return value.asString
}

private fun JsonObject.optionalBoolean(name: String, default: Boolean): Boolean {
    val value = get(name) ?: return default
    if (!value.isJsonPrimitive || !value.asJsonPrimitive.isBoolean) {
        throw IllegalArgumentException("$name must be a boolean")
    }
    return value.asBoolean
}

private fun JsonObject.optionalBooleanOrNull(name: String): Boolean? {
    val value = get(name) ?: return null
    if (!value.isJsonPrimitive || !value.asJsonPrimitive.isBoolean) {
        throw IllegalArgumentException("$name must be a boolean")
    }
    return value.asBoolean
}

private fun JsonObject.optionalDouble(name: String, default: Double, minimum: Double, maximum: Double): Double {
    val value = doubleOrNull(name) ?: return default
    value.requireRange(minimum, maximum, name)
    return value
}

private fun JsonObject.optionalObject(name: String): JsonObject? {
    val value = get(name) ?: return null
    if (!value.isJsonObject) throw IllegalArgumentException("$name must be an object")
    return value.asJsonObject
}

private fun JsonObject.optionalObjectArray(name: String, maximum: Int): List<JsonObject> {
    val value = get(name) ?: return emptyList()
    if (!value.isJsonArray || value.asJsonArray.size() > maximum) {
        throw IllegalArgumentException("$name must be an array with at most $maximum items")
    }
    return value.asJsonArray.mapIndexed { index, item ->
        if (!item.isJsonObject) throw IllegalArgumentException("$name[$index] must be an object")
        item.asJsonObject
    }
}

private fun JsonObject.optionalNoteTuples(name: String, stepSizeBeats: Double): List<List<Double>> {
    val value = get(name) ?: return emptyList()
    if (!value.isJsonArray || value.asJsonArray.size() > 2_048) {
        throw IllegalArgumentException("$name must contain at most 2048 note tuples")
    }
    return value.asJsonArray.mapIndexed { index, element ->
        if (!element.isJsonArray || element.asJsonArray.size() !in 3..5) {
            throw IllegalArgumentException("$name[$index] must be a 3..5 item tuple")
        }
        val tuple = element.asJsonArray.mapIndexed { field, item ->
            if (!item.isJsonPrimitive || !item.asJsonPrimitive.isNumber || !item.asDouble.isFinite()) {
                throw IllegalArgumentException("$name[$index][$field] must be a finite number")
            }
            item.asDouble
        }
        if (tuple[0] < 0 || abs(tuple[0] / stepSizeBeats - (tuple[0] / stepSizeBeats).toInt()) > 1e-7) {
            throw IllegalArgumentException("$name[$index] startBeat must align to stepSizeBeats")
        }
        if (tuple[1] % 1.0 != 0.0 || tuple[1].toInt() !in 0..127) {
            throw IllegalArgumentException("$name[$index] pitch must be an integer 0..127")
        }
        if (tuple[2] <= 0 || tuple[2] > 4_096) throw IllegalArgumentException("$name[$index] duration is invalid")
        if (tuple.size >= 4 && (tuple[3] % 1.0 != 0.0 || tuple[3].toInt() !in 1..127)) {
            throw IllegalArgumentException("$name[$index] velocity must be an integer 1..127")
        }
        if (tuple.size >= 5 && (tuple[4] % 1.0 != 0.0 || tuple[4].toInt() !in 0..15)) {
            throw IllegalArgumentException("$name[$index] channel must be an integer 0..15")
        }
        tuple
    }.also { notes ->
        val keys = notes.map { listOf(it[0], it[1], it.getOrElse(4) { 0.0 }) }
        if (keys.toSet().size != keys.size) throw IllegalArgumentException("$name contains duplicate note addresses")
    }
}

private fun JsonObject.optionalNoteExpressions(name: String, noteCount: Int): Map<Int, JsonObject> {
    val value = get(name) ?: return emptyMap()
    if (!value.isJsonArray || value.asJsonArray.size() > 2_048) {
        throw IllegalArgumentException("$name must contain at most 2048 expression objects")
    }
    val result = linkedMapOf<Int, JsonObject>()
    value.asJsonArray.forEachIndexed { expressionIndex, element ->
        if (!element.isJsonObject) throw IllegalArgumentException("$name[$expressionIndex] must be an object")
        val expression = element.asJsonObject
        val unknown = expression.keys() - SONG_NOTE_EXPRESSION_FIELDS - "noteIndex"
        if (unknown.isNotEmpty()) {
            throw IllegalArgumentException("$name[$expressionIndex] contains unsupported fields: ${unknown.sorted()}")
        }
        if (noteCount == 0) throw IllegalArgumentException("$name cannot target an empty notes array")
        val noteIndex = expression.requiredInteger("noteIndex", 0, noteCount - 1)
        if (result.containsKey(noteIndex)) throw IllegalArgumentException("$name contains duplicate noteIndex $noteIndex")
        val fields = expression.copySelected(SONG_NOTE_EXPRESSION_FIELDS)
        if (fields.size() == 0) throw IllegalArgumentException("$name[$expressionIndex] has no expression field")
        SONG_NORMALIZED_NOTE_EXPRESSION_FIELDS.forEach { field ->
            fields.get(field)?.let { requireFiniteNumber(it, 0.0, 1.0, "$name[$expressionIndex].$field") }
        }
        SONG_BIPOLAR_NOTE_EXPRESSION_FIELDS.forEach { field ->
            fields.get(field)?.let { requireFiniteNumber(it, -1.0, 1.0, "$name[$expressionIndex].$field") }
        }
        fields.get("transpose")?.let { requireFiniteNumber(it, -96.0, 96.0, "$name[$expressionIndex].transpose") }
        fields.get("occurrence")?.let {
            if (!it.isJsonPrimitive || !it.asJsonPrimitive.isString || it.asString !in SONG_NOTE_OCCURRENCES) {
                throw IllegalArgumentException("$name[$expressionIndex].occurrence is unsupported")
            }
        }
        fields.get("recurrenceLength")?.let {
            requireInteger(it, 1, 8, "$name[$expressionIndex].recurrenceLength")
        }
        fields.get("recurrenceMask")?.let {
            requireInteger(it, 0, 255, "$name[$expressionIndex].recurrenceMask")
        }
        if (fields.has("recurrenceLength") != fields.has("recurrenceMask")) {
            throw IllegalArgumentException(
                "$name[$expressionIndex] recurrenceLength and recurrenceMask must be provided together",
            )
        }
        fields.get("repeatCount")?.let { requireInteger(it, -127, 127, "$name[$expressionIndex].repeatCount") }
        fields.get("muted")?.let {
            if (!it.isJsonPrimitive || !it.asJsonPrimitive.isBoolean) {
                throw IllegalArgumentException("$name[$expressionIndex].muted must be a boolean")
            }
        }
        result[noteIndex] = fields
    }
    return result
}

private fun requireFiniteNumber(value: JsonElement, minimum: Double, maximum: Double, path: String) {
    if (!value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) {
        throw IllegalArgumentException("$path must be a finite number")
    }
    val number = value.asDouble
    if (!number.isFinite() || number !in minimum..maximum) {
        throw IllegalArgumentException("$path must be $minimum..$maximum")
    }
}

private fun requireInteger(value: JsonElement, minimum: Int, maximum: Int, path: String) {
    if (!value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) {
        throw IllegalArgumentException("$path must be an integer $minimum..$maximum")
    }
    val number = value.asDouble
    if (!number.isFinite() || number % 1.0 != 0.0 || number.toInt() !in minimum..maximum) {
        throw IllegalArgumentException("$path must be an integer $minimum..$maximum")
    }
}

private val SONG_NORMALIZED_NOTE_EXPRESSION_FIELDS = setOf(
    "releaseVelocityNormalized", "velocitySpread", "pressure", "gain", "chance",
)
private val SONG_BIPOLAR_NOTE_EXPRESSION_FIELDS = setOf(
    "pan", "timbre", "repeatCurve", "repeatVelocityEnd", "repeatVelocityCurve",
)
private val SONG_NOTE_EXPRESSION_FIELDS = SONG_NORMALIZED_NOTE_EXPRESSION_FIELDS +
    SONG_BIPOLAR_NOTE_EXPRESSION_FIELDS + setOf(
        "transpose", "occurrence", "recurrenceLength", "recurrenceMask", "repeatCount", "muted",
    )
private val SONG_NOTE_OCCURRENCES = setOf(
    "always", "first", "not_first", "prev", "not_prev", "prev_channel", "not_prev_channel",
    "prev_key", "not_prev_key", "fill", "not_fill",
)

private fun JsonObject.copySelected(fields: Collection<String>): JsonObject = JsonObject().apply {
    fields.forEach { field -> this@copySelected.get(field)?.let { add(field, it.deepCopy()) } }
}

private fun JsonObject.keys(): Set<String> = entrySet().mapTo(linkedSetOf()) { it.key }

private fun JsonObject.string(name: String): String = get(name)?.takeIf {
    it.isJsonPrimitive && it.asJsonPrimitive.isString
}?.asString ?: ""

private fun JsonObject.nullableString(name: String): String? = get(name)?.takeUnless(JsonElement::isJsonNull)?.let {
    if (it.isJsonPrimitive && it.asJsonPrimitive.isString) it.asString else null
}

private fun JsonObject.boolean(name: String): Boolean = get(name)?.takeIf {
    it.isJsonPrimitive && it.asJsonPrimitive.isBoolean
}?.asBoolean ?: false

private fun JsonObject.int(name: String): Int = intOrNull(name) ?: 0

private fun JsonObject.intOrNull(name: String): Int? {
    val value = get(name) ?: return null
    if (!value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) return null
    val number = value.asDouble
    return number.toInt().takeIf { number.isFinite() && number % 1.0 == 0.0 }
}

private fun JsonObject.long(name: String): Long = get(name)?.takeIf {
    it.isJsonPrimitive && it.asJsonPrimitive.isNumber
}?.asLong ?: 0L

private fun JsonObject.double(name: String): Double = doubleOrNull(name) ?: 0.0

private fun JsonObject.doubleOrNull(name: String): Double? = get(name)?.takeIf {
    it.isJsonPrimitive && it.asJsonPrimitive.isNumber && it.asDouble.isFinite()
}?.asDouble

private fun JsonObject.objectValue(name: String): JsonObject = objectOrNull(name) ?: JsonObject()

private fun JsonObject.objectOrNull(name: String): JsonObject? = get(name)?.takeIf(JsonElement::isJsonObject)?.asJsonObject

private fun JsonObject.objectArray(name: String): List<JsonObject> = get(name)?.takeIf(JsonElement::isJsonArray)
    ?.asJsonArray?.mapNotNull { it.takeIf(JsonElement::isJsonObject)?.asJsonObject } ?: emptyList()

private fun JsonObject.stringArray(name: String): List<String> = get(name)?.takeIf(JsonElement::isJsonArray)
    ?.asJsonArray?.mapNotNull { element ->
        element.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
    } ?: emptyList()

private fun JsonObject.path(path: List<String>): JsonElement? {
    var current: JsonElement = this
    path.forEach { segment ->
        if (!current.isJsonObject) return null
        current = current.asJsonObject.get(segment) ?: return null
    }
    return current
}

private fun Double.requireRange(minimum: Double, maximum: Double, path: String) {
    if (!isFinite() || this !in minimum..maximum) {
        throw IllegalArgumentException("$path must be $minimum..$maximum")
    }
}

private fun requireLength(value: String, maximum: Int, path: String) {
    if (value.length > maximum) throw IllegalArgumentException("$path must be at most $maximum characters")
}

private fun requireUnique(values: List<String>, label: String) {
    if (values.toSet().size != values.size) throw IllegalArgumentException("$label must be unique")
}
