package dev.codex.bitwig.mcp

import com.google.gson.Gson
import com.google.gson.JsonElement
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
private const val SERVER_VERSION = "0.67.0"

fun main() {
    val bridge = BitwigBridgeClient.fromEnvironment()
    val pluginCatalog = PluginCatalog.fromEnvironment()
    val parameterSemanticCatalog = ParameterSemanticCatalog.fromEnvironment()
    val songWorkflowRunLedger = SongWorkflowRunLedger.fromEnvironment()
    val launcherPerformanceRunLedger = SongWorkflowRunLedger.launcherPerformanceFromEnvironment()
    val transport = StdioServerTransportProvider(McpJsonDefaults.getMapper())
    val server = McpServer.sync(transport)
        .serverInfo(SERVER_NAME, SERVER_VERSION)
        .instructions("Inspect Bitwig project, current root/shown Group hierarchy, Master bus and full track/Master device chains, official Master Recording, global Groove, Cue bus, global track states, transport, actions, track recording/input state, scene, Cue Marker, bounded VU history, Send target changes, mixer, device UI, nested layer/drum-pad chains and parameters, PopupBrowser, Launcher, selected Arranger Clip owner/properties/bounded notes, automation-write state, user-confirmed plugin IDs, and user-confirmed parameter semantics; safely edit song structure, preflight guarded multi-track copy/move, navigate exact Group UI hierarchy, converge Blueprint tracks into existing non-empty groups or back to project top level, and edit track/Master devices; plan and crash-safely execute guarded ordered Launcher performance and Arranger-capture cues with explicit non-atomic timing limits; control playback, guarded Arranger/Launcher recording, guarded Master output recording, one-shot and alternate Launcher press/release/stop lifecycles, guarded selected Arranger Clip properties/notes/content, guarded restart of a track's last Launcher clip, Clip transpose/quantize/Legato, Groove, recording quantization, audio engine, automation write, top-level and nested device parameters, presets, preflighted mixer batches, performance routing, and guarded track/Master browser sessions; and batch-write expressive MIDI notes.")
        .capabilities(ServerCapabilities.builder().tools(false).build())
        .tools(
            bitwigTools(
                bridge,
                pluginCatalog,
                parameterSemanticCatalog,
                songWorkflowRunLedger,
                launcherPerformanceRunLedger,
            ),
        )
        .build()

    Runtime.getRuntime().addShutdownHook(Thread({
        bridge.close()
        server.closeGracefully()
    }, "bitwig-mcp-shutdown"))
}

internal fun bitwigTools(
    bridge: BitwigBridgeClient,
    pluginCatalog: PluginCatalog = PluginCatalog.inMemory(),
    parameterSemanticCatalog: ParameterSemanticCatalog = ParameterSemanticCatalog.inMemory(),
    songWorkflowRunLedger: SongWorkflowRunLedger = SongWorkflowRunLedger.inMemory(),
    launcherPerformanceRunLedger: SongWorkflowRunLedger = SongWorkflowRunLedger.inMemory(),
): List<SyncToolSpecification> = listOf(
    bridgeTool(
        name = "bitwig_ping",
        description = "Check whether Bitwig Studio and the AI Bridge extension are reachable.",
        method = "ping",
        bridge = bridge,
    ),
    enrichedReadBridgeTool(
        name = "bitwig_capabilities",
        description = "List the methods and safety limits exposed by the Bitwig AI Bridge extension.",
        method = "capabilities",
        bridge = bridge,
    ) { result -> enrichMcpCatalogCapabilities(result, pluginCatalog, parameterSemanticCatalog) },
    bridgeTool(
        name = "bitwig_get_transport",
        description = "Read Bitwig song transport and application state: playback/recording, audio engine, tempo, beat/second position and play-start, overdub, recording quantization, automation write, arranger loop, Punch enable plus exact In/Out beat positions, metronome/pre-roll, crossfader, time signature, fill mode, default Launcher quantization, and Launcher post-recording action.",
        method = "get_transport",
        bridge = bridge,
    ),
    pluginCatalogListTool(pluginCatalog),
    pluginCatalogUpsertTool(pluginCatalog),
    pluginCatalogRemoveTool(pluginCatalog, parameterSemanticCatalog),
    parameterSemanticCatalogListTool(parameterSemanticCatalog, pluginCatalog),
    parameterSemanticCatalogUpsertTool(parameterSemanticCatalog, pluginCatalog),
    parameterSemanticCatalogRemoveTool(parameterSemanticCatalog),
    bridgeTool(
        name = "bitwig_get_groove",
        description = "Read the official project-global Groove state and normalized/raw/display values for enable, shuffle amount/rate, and accent amount/rate/phase.",
        method = "get_groove",
        bridge = bridge,
    ),
    bridgeTool(
        name = "bitwig_get_master_recording",
        description = "Read the official project Master Recording state: observer readiness, whether Master output capture is active, and current duration in milliseconds. Bitwig does not expose its output path or format through Controller API 25.",
        method = "get_master_recording",
        bridge = bridge,
    ),
    enrichedReadBridgeTool(
        name = "bitwig_get_project",
        description = "Read Bitwig project metadata, undo/redo availability, bounded all-channel track hierarchy, mixer snapshot, devices, Launcher patterns, Cue Markers, and PopupBrowser state. Every bank reports its fixed capacity and truncation state.",
        method = "get_project",
        bridge = bridge,
    ) { result -> enrichParameterSemanticSnapshots(result, parameterSemanticCatalog, pluginCatalog) },
    enrichedReadBridgeTool(
        name = "bitwig_get_project_tracks",
        description = "Backward-compatible alias for bitwig_get_project. Lists the bounded all-channel track hierarchy, mixer snapshot, devices, and content-bearing Clip Launcher patterns.",
        method = "get_project_tracks",
        bridge = bridge,
    ) { result -> enrichParameterSemanticSnapshots(result, parameterSemanticCatalog, pluginCatalog) },
    songWorkflowTool(
        name = "bitwig_plan_song_workflow",
        description = "Dry-run a declarative Launcher-based song blueprint against fresh official project, transport, Groove, and selected-Clip snapshots. Returns guarded MCP actions, including one-step convergence into existing non-empty groups, and stops nextActions at asynchronous refresh barriers; it never executes or deletes anything.",
        includeActions = true,
        bridge = bridge,
        pluginCatalog = pluginCatalog,
        parameterSemanticCatalog = parameterSemanticCatalog,
    ),
    songWorkflowTool(
        name = "bitwig_verify_song_workflow",
        description = "Verify a declarative Launcher-based song blueprint against fresh official snapshots, including existing-group hierarchy. Returns structured differences and API limitations without suggesting executable nextActions or changing Bitwig.",
        includeActions = false,
        bridge = bridge,
        pluginCatalog = pluginCatalog,
        parameterSemanticCatalog = parameterSemanticCatalog,
    ),
    songWorkflowRunsTool(songWorkflowRunLedger),
    songWorkflowExecuteTool(
        bridge,
        pluginCatalog,
        parameterSemanticCatalog,
        songWorkflowRunLedger,
    ),
    launcherPerformancePlanTool(bridge),
    launcherPerformanceRunsTool(launcherPerformanceRunLedger),
    launcherPerformanceExecuteTool(bridge, launcherPerformanceRunLedger),
    bridgeTool(
        name = "bitwig_get_selected_clips",
        description = "Check whether a launcher clip or arranger clip is writable and report the selected Launcher track/scene coordinates when observed.",
        method = "get_selected_clips",
        bridge = bridge,
    ),
    enrichedReadBridgeTool(
        name = "bitwig_get_master",
        description = "Read the official document Master track separately from the bounded all-channel TrackBank, including stable channelId, mixer values, color, and stereo peak/RMS meters.",
        method = "get_master",
        bridge = bridge,
    ) { result -> enrichParameterSemanticSnapshots(result, parameterSemanticCatalog, pluginCatalog) },
    bridgeTool(
        name = "bitwig_get_vu_history",
        description = "Read a bounded 100 ms time series of official stereo peak/RMS VU observations for Master and observed tracks. Supports sequence polling and channelId filtering, reports observer readiness, buffer/request truncation and freshness. Values are API-scaled 0..127, not dB or audio samples.",
        method = "get_vu_history",
        bridge = bridge,
        inputSchema = vuMeterHistoryInputSchema(),
        readOnly = true,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_get_send_target_changes",
        description = "Poll the bounded observer-driven change feed for Send destination names and official destination-channel colors. Supports revision polling and channelId filtering. API 25 exposes no Send destination channelId, so name+color is explicitly a non-stable identity fingerprint.",
        method = "get_send_target_changes",
        bridge = bridge,
        inputSchema = sendTargetChangesInputSchema(),
        readOnly = true,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_get_project_changes",
        description = "Poll a bounded bridge-generated change feed coalesced from official API 25 observers. Events identify changed domains across project metadata, banks, track structure, mixer/routing, devices/parameters, Launcher, Cue Markers, PopupBrowser, Transport, Groove, Master Recording, and selected clips, then recommend the exact refresh tools. This is not a native Bitwig Project revision and does not contain object patches.",
        method = "get_project_changes",
        bridge = bridge,
        inputSchema = projectChangesInputSchema(),
        readOnly = true,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_get_actions",
        description = "Page through Bitwig's complete official Application Action catalog, including exact ID, name, category identity, and current menu item text. Actions are UI-context-dependent.",
        method = "get_actions",
        bridge = bridge,
        inputSchema = applicationActionsPageInputSchema(),
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_project_undo",
        description = "Undo the latest Bitwig project action when canUndo is true. This can remove or revert project content and is intentionally non-idempotent.",
        method = "project_undo",
        bridge = bridge,
        readOnly = false,
        destructive = true,
        idempotent = false,
    ),
    bridgeTool(
        name = "bitwig_set_track_page",
        description = "Move the bounded all-channel TrackBank observation window to an absolute start index. This changes only bridge observation state; poll bitwig_get_project until trackScrollPosition matches before using observedBankIndex addresses.",
        method = "track_set_page",
        bridge = bridge,
        inputSchema = projectBankPageInputSchema("TrackBank"),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_scene_page",
        description = "Move the bounded Scene/Launcher-slot observation window to an absolute start index. This changes only bridge observation state; poll bitwig_get_project until sceneScrollPosition matches before using sceneIndex addresses.",
        method = "scene_set_page",
        bridge = bridge,
        inputSchema = projectBankPageInputSchema("SceneBank"),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_project_cue",
        description = "Idempotently set the official project Cue output volume or Cue/Master studio mix. Both values are normalized 0..1 and at least one is required.",
        method = "project_set_cue",
        bridge = bridge,
        inputSchema = projectCueInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_clear_project_track_states",
        description = "Idempotently clear Solo, Mute, or Arm across every project track, including tracks outside the current observation window. At least one clear flag must be true.",
        method = "project_clear_track_states",
        bridge = bridge,
        inputSchema = clearProjectTrackStatesInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_groove",
        description = "Idempotently set one or more official project-global Groove fields. Shuffle and accent fields use normalized 0..1 values.",
        method = "groove_set",
        bridge = bridge,
        inputSchema = grooveSettingsInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_invoke_action",
        description = "Invoke one official Bitwig Application Action only when its ID, name, category ID/name, and menu text exactly match a fresh catalog page. Requires confirmInvoke=true and confirmUiContextDependent=true. Marked destructive because generic actions can edit or remove content depending on current UI focus.",
        method = "action_invoke",
        bridge = bridge,
        inputSchema = applicationActionInvokeInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_project_redo",
        description = "Redo the next Bitwig project action when canRedo is true. This changes project content and is intentionally non-idempotent.",
        method = "project_redo",
        bridge = bridge,
        readOnly = false,
        destructive = true,
        idempotent = false,
    ),
    bridgeTool(
        name = "bitwig_create_track",
        description = "Create an audio, instrument, or effect track at a requested list position, or append with position=-1. Creation is asynchronous; refresh bitwig_get_project before addressing the new track.",
        method = "track_create",
        bridge = bridge,
        inputSchema = createTrackInputSchema(),
        readOnly = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_rename_track",
        description = "Rename one observed track. expectedChannelId is required so a moved track cannot be renamed through a stale bank index.",
        method = "track_rename",
        bridge = bridge,
        inputSchema = renameTrackInputSchema(),
        readOnly = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_duplicate_track",
        description = "Duplicate a guarded track. Creation is asynchronous; refresh bitwig_get_project to discover the duplicate's new channelId.",
        method = "track_duplicate",
        bridge = bridge,
        inputSchema = trackAddressInputSchema(),
        readOnly = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_track",
        description = "Move one guarded source track immediately before or after a separately guarded destination track. Refresh the project snapshot after moving.",
        method = "track_move",
        bridge = bridge,
        inputSchema = moveTrackInputSchema(),
        readOnly = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_plan_track_batch_move",
        description = "Read-only preflight for moving one or more guarded tracks together before or after a guarded destination. Requires a complete <=64-track snapshot, exact project/order/name/parent guards, and reports group-membership changes plus official API limitations.",
        method = "track_move_batch_plan",
        bridge = bridge,
        inputSchema = trackBatchMoveInputSchema(confirmRequired = false),
        readOnly = true,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_tracks_batch",
        description = "Idempotently submit one official InsertionPoint.moveTracks call for a preflighted ordered track batch. Requires a complete <=64-track snapshot, exact project/order/name/parent guards, and confirmMove=true. Bitwig API 25 does not guarantee transactional rollback; refresh the project afterward.",
        method = "track_move_batch",
        bridge = bridge,
        inputSchema = trackBatchMoveInputSchema(confirmRequired = true),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_plan_track_batch_copy",
        description = "Read-only preflight for copying one or more exact observed tracks before or after a distinct guarded destination through official InsertionPoint.copyTracks(Track...). Requires a complete <=64-track inventory and exact project/order/name/parent guards; reports that new IDs, success, Group-descendant semantics, and vararg order guarantees are not returned by API 25.",
        method = "track_copy_batch_plan",
        bridge = bridge,
        inputSchema = trackBatchCopyInputSchema(confirmRequired = false),
        readOnly = true,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_copy_tracks_batch",
        description = "Submit one guarded official InsertionPoint.copyTracks call for 1-63 ordered source tracks before or after a distinct destination. Requires the same complete inventory preflight plus confirmCopy=true. Copies accumulate, the void API may no-op, and new channelIds are only observable after refreshing the project.",
        method = "track_copy_batch",
        bridge = bridge,
        inputSchema = trackBatchCopyInputSchema(confirmRequired = true),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_plan_track_grouping",
        description = "Read-only preflight for moving ordered guarded tracks to the start/end of an existing non-empty group or before/after one exact direct child. Requires a complete <=64-track snapshot and a safe direct-child insertion anchor; reports an already-satisfied no-op without issuing a move.",
        method = "track_group_plan",
        bridge = bridge,
        inputSchema = trackGroupingInputSchema(confirmRequired = false),
        readOnly = true,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_tracks_into_group",
        description = "Idempotently move ordered guarded tracks to the start/end of an existing group or before/after one exact direct child through one official InsertionPoint.moveTracks call. Requires complete project/order/parent guards and confirmMove=true. Empty-group first-child insertion remains unsupported by API 25.",
        method = "track_group",
        bridge = bridge,
        inputSchema = trackGroupingInputSchema(confirmRequired = true),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_plan_track_top_level_move",
        description = "Read-only preflight for moving ordered guarded tracks out to top level at start/end or before/after one exact top-level track. Requires a complete <=64-track snapshot and reports already-satisfied no-ops without issuing a move.",
        method = "track_move_top_level_plan",
        bridge = bridge,
        inputSchema = trackTopLevelMoveInputSchema(confirmRequired = false),
        readOnly = true,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_tracks_to_top_level",
        description = "Idempotently move ordered guarded tracks to project top level at start/end or before/after one exact top-level track through one official InsertionPoint.moveTracks call. Requires complete project/order/name/parent guards and confirmMove=true.",
        method = "track_move_top_level",
        bridge = bridge,
        inputSchema = trackTopLevelMoveInputSchema(confirmRequired = true),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_delete_track",
        description = "Permanently delete one guarded track. Requires expectedChannelId, exact expectedTrackName, and confirmDelete=true. This tool is destructive and non-idempotent.",
        method = "track_delete",
        bridge = bridge,
        inputSchema = deleteTrackInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_create_scenes",
        description = "Append 1 to 64 empty Launcher scenes. Scene creation is asynchronous and scenes have no stable API ID, so refresh bitwig_get_project afterward.",
        method = "scene_create",
        bridge = bridge,
        inputSchema = createScenesInputSchema(),
        readOnly = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_create_scene_from_playing_clips",
        description = "Create one new Scene from every currently playing Launcher clip through the official Project API. Requires an exact total Scene count guard and confirmCreate=true; refresh the project afterward.",
        method = "scene_create_from_playing_clips",
        bridge = bridge,
        inputSchema = createSceneFromPlayingClipsInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_select_scene_in_editor",
        description = "Select one exactly name-guarded observed Scene in Bitwig's editor. This changes only UI selection; selectedInEditor is observable in the next project snapshot.",
        method = "scene_select_in_editor",
        bridge = bridge,
        inputSchema = sceneTargetInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_show_scene_in_editor",
        description = "Make one exactly name-guarded observed Scene visible in Bitwig's UI. Visibility itself is not observable through API 25 and no project content is changed.",
        method = "scene_show_in_editor",
        bridge = bridge,
        inputSchema = sceneTargetInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_rename_scene",
        description = "Rename an observed Launcher scene. expectedName guards the sceneIndex because API 25 exposes no stable Scene ID.",
        method = "scene_rename",
        bridge = bridge,
        inputSchema = renameSceneInputSchema(),
        readOnly = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_scene_color",
        description = "Idempotently set an observed Scene's official RGB color. expectedName guards the bounded sceneIndex; all three normalized RGB components are required.",
        method = "scene_set_color",
        bridge = bridge,
        inputSchema = sceneColorInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_duplicate_scene",
        description = "Duplicate a Launcher scene guarded by its exact expectedName. Refresh bitwig_get_project to discover the duplicate.",
        method = "scene_duplicate",
        bridge = bridge,
        inputSchema = sceneTargetInputSchema(),
        readOnly = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_scene",
        description = "Move one guarded Launcher scene before or after a separately name-guarded destination scene.",
        method = "scene_move",
        bridge = bridge,
        inputSchema = moveSceneInputSchema(),
        readOnly = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_plan_scene_batch_copy",
        description = "Read-only preflight for copying 1-127 ordered complete Launcher Scenes before or after a distinct destination through one official InsertionPoint.copySlotsOrScenes call. Requires a complete <=128-Scene inventory guarded by project name, count, and every Scene's index/name/clipCount/RGB fingerprint.",
        method = "scene_copy_batch_plan",
        bridge = bridge,
        inputSchema = sceneBatchTransferInputSchema(),
        readOnly = true,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_copy_scenes_batch",
        description = "Copy a preflighted ordered Scene batch before or after a distinct Scene with confirmCopy=true. Copies accumulate; API 25 returns no new Scene IDs/addresses or success status and may no-op, so refresh bitwig_get_project afterward.",
        method = "scene_copy_batch",
        bridge = bridge,
        inputSchema = sceneBatchTransferInputSchema("confirmCopy"),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_plan_scene_batch_move",
        description = "Read-only preflight for moving 1-127 ordered complete Launcher Scenes before or after a distinct destination through one official InsertionPoint.moveSlotsOrScenes call. Uses full Scene inventory fingerprints and detects an already-satisfied no-op.",
        method = "scene_move_batch_plan",
        bridge = bridge,
        inputSchema = sceneBatchTransferInputSchema(),
        readOnly = true,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_scenes_batch",
        description = "Move a preflighted ordered Scene batch with confirmMove=true. Exact full-inventory guards prevent stale-index writes and repeated calls become no-op/rejection; API 25 still provides no transaction rollback or vararg order guarantee.",
        method = "scene_move_batch",
        bridge = bridge,
        inputSchema = sceneBatchTransferInputSchema("confirmMove"),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_delete_scene",
        description = "Delete a Launcher scene and all clips it contains. Requires its exact expectedName and confirmDelete=true; destructive and non-idempotent.",
        method = "scene_delete",
        bridge = bridge,
        inputSchema = deleteSceneInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_create_cue_marker",
        description = "Create a Cue Marker at the current stopped transport position. expectedPositionBeats must match the latest transport snapshot; refresh bitwig_get_project afterward because creation is asynchronous.",
        method = "cue_marker_create",
        bridge = bridge,
        inputSchema = createCueMarkerInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_rename_cue_marker",
        description = "Rename one bounded Cue Marker guarded by observed bank index, exact expected name, and expected beat position because API 25 exposes no stable marker ID.",
        method = "cue_marker_rename",
        bridge = bridge,
        inputSchema = renameCueMarkerInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_cue_marker",
        description = "Move one guarded Cue Marker to an absolute non-negative beat position.",
        method = "cue_marker_move",
        bridge = bridge,
        inputSchema = moveCueMarkerInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_launch_cue_marker",
        description = "Launch transport playback at one guarded Cue Marker, either immediately or using Bitwig quantization.",
        method = "cue_marker_launch",
        bridge = bridge,
        inputSchema = launchCueMarkerInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_delete_cue_marker",
        description = "Delete one Cue Marker only when its bounded index, exact name, beat position, and confirmDelete=true all match the latest snapshot.",
        method = "cue_marker_delete",
        bridge = bridge,
        inputSchema = deleteCueMarkerInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_launch_scene",
        description = "Launch an observed Launcher scene after checking its latest expectedName snapshot guard. Optional official quantization/launchMode override project defaults; alternativeSettings=true instead uses Bitwig's documented alternate launch behavior.",
        method = "launcher_launch_scene",
        bridge = bridge,
        inputSchema = launcherSceneLaunchInputSchema(),
        readOnly = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_launch_clip",
        description = "Launch a content-bearing Launcher clip by trackIndex and sceneIndex. expectedChannelId prevents stale-track targeting; use explicit quantization/launchMode or the mutually exclusive documented alternativeSettings behavior.",
        method = "launcher_launch_clip",
        bridge = bridge,
        inputSchema = launcherClipAddressInputSchema(),
        readOnly = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_launch_last_track_clip",
        description = "Restart the last Launcher clip associated with one exactly guarded track using official quantization and launchMode options. API 25 exposes neither the last clip's identity nor whether one exists, so refresh playback feedback after calling.",
        method = "launcher_launch_last_track_clip",
        bridge = bridge,
        inputSchema = trackLastLauncherClipInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_release_scene_launch",
        description = "Send the normal or documented alternate Launcher pad-release event to an exactly guarded scene. This completes a matching press/release lifecycle; it is not a force-stop command.",
        method = "launcher_release_scene",
        bridge = bridge,
        inputSchema = launcherSceneReleaseInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_release_clip_launch",
        description = "Send the normal or documented alternate Launcher pad-release event to one exact content-bearing clip. Requires track channelId, scene index, and current clip name; this is not a force-stop command.",
        method = "launcher_release_clip",
        bridge = bridge,
        inputSchema = launcherClipReleaseInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_stop_track_launcher",
        description = "Idempotently request normal or documented alternate Launcher stop for one exactly guarded track without stopping the arranger transport or other tracks.",
        method = "launcher_stop_track",
        bridge = bridge,
        inputSchema = trackLauncherStopInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_record_launcher_clip",
        description = "Start recording into one provably empty Launcher slot on an already armed track. Requires exact channelId and scene-name guards plus confirmRecord=true; never replaces an existing clip.",
        method = "launcher_record_clip",
        bridge = bridge,
        inputSchema = recordLauncherClipInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_select_launcher_slot",
        description = "Select one exact observed Launcher slot after checking track channelId, Scene name, current content state, and Clip name when occupied. Empty-slot selection is not observable in API 25; this changes only Bitwig UI.",
        method = "launcher_select_slot",
        bridge = bridge,
        inputSchema = launcherSlotTargetInputSchema(requireContent = false),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_show_launcher_slot_in_editor",
        description = "Show one exact occupied Launcher slot's Clip in Bitwig's note or audio editor after full Track/Scene/Clip identity guards. Editor visibility is not observable through API 25.",
        method = "launcher_show_slot_in_editor",
        bridge = bridge,
        inputSchema = launcherSlotTargetInputSchema(requireContent = true),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_select_absolute_launcher_slot",
        description = "Select a Launcher slot by absolute Track slot index, independent of the current SceneBank window. Requires channelId and total Scene-count guards; observed Scenes require their exact name, while unobserved Scenes require confirmUnobservedScene=true. This changes only Bitwig UI and never creates a Scene.",
        method = "launcher_select_absolute_slot",
        bridge = bridge,
        inputSchema = launcherAbsoluteSlotSelectInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_create_launcher_clip_at_or_after",
        description = "Create and select a new empty Launcher Clip at or after an absolute Track slot index, optionally with an exact beat length. The official API may skip occupied slots and create a Scene; the void call does not reveal the actual target, so explicit semantic confirmations and a Scene-count guard are required before refreshing selected clips and project inventory.",
        method = "launcher_create_clip_at_or_after",
        bridge = bridge,
        inputSchema = launcherClipAtOrAfterInputSchema(record = false),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_record_launcher_clip_at_or_after",
        description = "Start recording a new Launcher Clip at or after an absolute slot index on an exactly guarded armed Track. The official API may skip occupied slots and create a Scene; the actual slot is not returned, so explicit semantic confirmations and a Scene-count guard are required.",
        method = "launcher_record_clip_at_or_after",
        bridge = bridge,
        inputSchema = launcherClipAtOrAfterInputSchema(record = true),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_duplicate_launcher_clip_unspecified",
        description = "Invoke official ClipLauncherSlot.duplicateClip() on one exactly guarded source Clip. Bitwig API 25 does not document or return the duplicate destination, so confirmDuplicate=true and confirmUnspecifiedDestination=true are mandatory; use bitwig_copy_launcher_clip when an exact target matters.",
        method = "launcher_duplicate_clip_unspecified",
        bridge = bridge,
        inputSchema = launcherClipDuplicateUnspecifiedInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_copy_launcher_clip",
        description = "Copy one guarded Launcher clip into an explicitly empty destination slot. Source and destination tracks are guarded by channelId; both scenes and the source clip are guarded by exact names.",
        method = "launcher_copy_clip",
        bridge = bridge,
        inputSchema = launcherClipTransferInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_launcher_clip",
        description = "Move one guarded Launcher clip into an explicitly empty destination slot. This removes the source clip, so it is destructive and non-idempotent.",
        method = "launcher_move_clip",
        bridge = bridge,
        inputSchema = launcherClipTransferInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_delete_launcher_clip",
        description = "Delete one Launcher clip only when channelId, scene name, clip name, coordinates, and confirmDelete=true all match the latest snapshot.",
        method = "launcher_delete_clip",
        bridge = bridge,
        inputSchema = deleteLauncherClipInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_launcher_clip_color",
        description = "Idempotently set one exact Launcher Slot/Clip RGB color without selecting it. Requires track channelId plus exact scene and clip name guards and all three normalized components.",
        method = "launcher_set_clip_color",
        bridge = bridge,
        inputSchema = launcherClipColorInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_stop_launcher",
        description = "Idempotently request normal or documented alternate Launcher stop for the observed project without stopping the arranger transport.",
        method = "launcher_stop",
        bridge = bridge,
        inputSchema = launcherStopInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_return_all_to_arrangement",
        description = "Idempotently return every project track from Launcher playback to its Arranger timeline through the official Transport API.",
        method = "launcher_return_all_to_arrangement",
        bridge = bridge,
        readOnly = false,
        destructive = false,
        idempotent = true,
    ),
    bridgeTool(
        name = "bitwig_return_track_to_arrangement",
        description = "Return one track from Launcher playback to its Arranger content, guarded by expectedChannelId.",
        method = "track_return_to_arrangement",
        bridge = bridge,
        inputSchema = trackAddressInputSchema(),
        readOnly = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_prepare_launcher_clip",
        description = "Programmatically select a Launcher clip by zero-based trackIndex and sceneIndex so later note writes need no manual selection. Optionally guard the track with expectedChannelId and create an empty clip in that exact slot. After calling, poll bitwig_get_selected_clips until launcherExists is true and coordinates match.",
        method = "launcher_prepare_clip",
        bridge = bridge,
        inputSchema = prepareLauncherClipInputSchema(),
        readOnly = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_track_mixer",
        description = "Safely update one observed track's mixer values by zero-based trackIndex. Pass expectedChannelId from bitwig_get_project whenever possible to reject stale indices after track movement. At least one mixer field is required.",
        method = "track_set_mixer",
        bridge = bridge,
        inputSchema = trackMixerInputSchema(),
        readOnly = false,
        destructive = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_audition_track_notes",
        description = "Audition one note or a chord on an exactly guarded note-capable track. Omit durationMilliseconds to use official Track.playNote() and Bitwig's default duration. Provide 250..30000 ms for a single timed session: a dedicated CursorTrack is pinned to the exact channelId, observer identity and pinned state are confirmed before Track.startNote(), preparation fails safely after 3000 ms, and Track.stopNote() is scheduled automatically. No project content is created or modified.",
        method = "track_audition_notes",
        bridge = bridge,
        inputSchema = trackNoteAuditionInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_stop_track_note_audition",
        description = "Stop or cancel the exact timed track-note audition session from bitwig_get_project.trackNoteAuditionSession. Requires sessionId, channelId, and current preparing/active/release_pending status. Active notes use official Track.stopNote() with release velocity 0; a preparing session is cancelled before any Note On.",
        method = "track_stop_note_audition",
        bridge = bridge,
        inputSchema = trackNoteAuditionStopInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_track_color",
        description = "Idempotently set one observed track's RGB color through the official Channel color value. Requires the exact expectedChannelId and all three normalized RGB components.",
        method = "track_set_color",
        bridge = bridge,
        inputSchema = trackColorInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_track_group_expanded",
        description = "Idempotently expand or collapse one exact observed Group track through official Track.isGroupExpanded(). Requires expectedChannelId, rejects non-Group tracks, changes only Bitwig's group UI state, and does not affect all-channel enumeration.",
        method = "track_set_group_expanded",
        bridge = bridge,
        inputSchema = trackGroupExpandedInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_navigate_track_ui",
        description = "Select one exact observed track in Bitwig's editor or mixer, or request that Arranger/mixer panels scroll it into view. Editor/mixer selection is observable in the next project snapshot; visibility scrolling has no official state observer and is never reported as verified.",
        method = "track_navigate_ui",
        bridge = bridge,
        inputSchema = trackUiNavigationInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_enter_track_group",
        description = "Navigate Bitwig's Arranger/mixer hierarchy into one exact observed Group track through official Application.navigateIntoTrackGroup(). Requires trackIndex + expectedChannelId, rejects non-Group tracks, is an observable UI-only operation, and becomes a no-op when that Group is already the shown top level.",
        method = "track_group_enter",
        bridge = bridge,
        inputSchema = trackGroupEnterInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_navigate_to_parent_track_group",
        description = "Navigate Bitwig's Arranger/mixer hierarchy from the exact currently shown Group to its parent through official Application.navigateToParentTrackGroup(). Requires the fresh shownTopLevelTrackGroup.channelId, rejects stale identity and root state, and changes only observable UI hierarchy state.",
        method = "track_group_navigate_parent",
        bridge = bridge,
        inputSchema = trackGroupParentNavigationInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_master_mixer",
        description = "Idempotently update the official document Master track volume, pan, mute, solo, or activation state. Requires the exact Master channelId from bitwig_get_master.",
        method = "master_set_mixer",
        bridge = bridge,
        inputSchema = masterMixerInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_master_color",
        description = "Idempotently set the official Master track RGB color. Requires the exact Master channelId and all three normalized RGB components.",
        method = "master_set_color",
        bridge = bridge,
        inputSchema = masterColorInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    catalogAwareBridgeTool(
        name = "bitwig_insert_master_device",
        description = "Insert a known Bitwig, VST2, VST3, or CLAP device at the start or end of the official Master chain, using either provider+deviceId or a user-confirmed plugin catalogAlias and the exact Master channelId.",
        method = "master_device_insert",
        bridge = bridge,
        pluginCatalog = pluginCatalog,
        inputSchema = masterDeviceInsertInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
    ),
    catalogAwareBridgeTool(
        name = "bitwig_replace_master_device",
        description = "Replace one exact Master-chain device using channelId, index, name, preset, either provider+deviceId or catalogAlias, and confirmReplace=true.",
        method = "master_device_replace",
        bridge = bridge,
        pluginCatalog = pluginCatalog,
        inputSchema = masterDeviceReplaceInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
    ),
    bridgeTool(
        name = "bitwig_focus_master_device_parameters",
        description = "Focus a named cursor on one exact Master-chain device and Remote Controls page without depending on Bitwig UI selection; refresh bitwig_get_master before parameter writes.",
        method = "master_device_focus_parameters",
        bridge = bridge,
        inputSchema = masterDeviceFocusInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_master_device_remote_control",
        description = "Set one guarded Master-device Remote Control by exact device, page, parameter identity, and normalized value.",
        method = "master_device_set_remote_control",
        bridge = bridge,
        inputSchema = masterDeviceRemoteControlInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_manage_master_device_remote_control_automation",
        description = "Use one exactly guarded Master-device Remote Control for an official automation touch gesture, reset-to-default, restore-to-automation, or confirmed deletion of all automation for that parameter. Gestures use Bitwig's current transport position and automation-write state; API 25 does not expose structured automation points.",
        method = "master_device_manage_remote_control_automation",
        bridge = bridge,
        inputSchema = masterDeviceRemoteControlAutomationInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    parameterSemanticBridgeTool(
        name = "bitwig_set_master_device_direct_parameter",
        description = "Set one official Master-device direct parameter by either exact global index+ID+name guards or a user-confirmed parameterSemanticAlias. Semantic writes enforce the catalog's normalized range.",
        method = "master_device_set_direct_parameter",
        bridge = bridge,
        pluginCatalog = pluginCatalog,
        parameterSemanticCatalog = parameterSemanticCatalog,
        expectedDeviceNameField = "expectedDeviceName",
        inputSchema = masterDeviceDirectParameterInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
    ),
    bridgeTool(
        name = "bitwig_set_master_device_direct_parameter_page",
        description = "Move the bounded Master direct-parameter snapshot/display window while retaining global parameter indices.",
        method = "master_device_set_direct_parameter_page",
        bridge = bridge,
        inputSchema = masterDeviceDirectParameterPageInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_master_device_enabled",
        description = "Idempotently enable or bypass one exact Master-chain device.",
        method = "master_device_set_enabled",
        bridge = bridge,
        inputSchema = masterDeviceEnabledInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_master_device_ui",
        description = "Idempotently set window and section visibility for one exact Master-chain device; this changes Bitwig UI.",
        method = "master_device_set_ui",
        bridge = bridge,
        inputSchema = masterDeviceUiInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_duplicate_master_device",
        description = "Duplicate one exact Master-chain device; refresh the Master snapshot before addressing the copy.",
        method = "master_device_duplicate",
        bridge = bridge,
        inputSchema = masterDeviceAddressInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_master_device",
        description = "Move one guarded Master-chain device before or after another guarded Master device.",
        method = "master_device_move",
        bridge = bridge,
        inputSchema = masterDeviceMoveInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_delete_master_device",
        description = "Delete one exact Master-chain device only with channelId, index, name, preset, and confirmDelete=true.",
        method = "master_device_delete",
        bridge = bridge,
        inputSchema = masterDeviceDeleteInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_tracks_mixer",
        description = "Preflight and update mixer values for 1..64 distinct tracks. Every item requires expectedChannelId; no writes start unless all identities and values pass validation. The sequential Bitwig writes are not an atomic transaction.",
        method = "tracks_set_mixer",
        bridge = bridge,
        inputSchema = tracksMixerInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_track_performance_routing",
        description = "Idempotently assign a guarded track to crossfader A, B, or AB and/or set Effect-track pre-fader routing. expectedChannelId prevents stale TrackBank writes.",
        method = "track_set_performance_routing",
        bridge = bridge,
        inputSchema = trackPerformanceRoutingInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_launcher_clip_properties",
        description = "Idempotently set name, shuffle/accent, play and loop ranges, launch quantization/mode, Legato, or RGB color on the exact guarded Launcher clip currently selected by bitwig_prepare_launcher_clip.",
        method = "clip_set_launcher_properties",
        bridge = bridge,
        inputSchema = launcherClipPropertiesInputSchema(),
        readOnly = false,
        destructive = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_write_selected_launcher_clip_notes",
        description = "Batch-write expressive MIDI notes to one exact selected Launcher Clip with project, Track, Scene, Clip-name, full observable property, and note-window guards. append proves each target empty and cannot change the note grid; replace_all may change the grid but calls official Clip.clearSteps() only with confirmClearAllNotes=true.",
        method = "launcher_clip_write_notes",
        bridge = bridge,
        inputSchema = selectedLauncherClipNoteWriteInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_edit_launcher_notes",
        description = "Clear, move, or update duration, velocity, and expression fields on observed notes in the exact guarded and selected Launcher clip. Sources must exist in the current note snapshot; move destinations must be provably empty. This is destructive and non-idempotent because clear/move operations are supported.",
        method = "clip_edit_launcher_notes",
        bridge = bridge,
        inputSchema = editLauncherNotesInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_transform_launcher_clip",
        description = "Transpose every note in the exact guarded selected Launcher clip and/or quantize all note starts to its observed grid. Requires current note-grid/count/truncation guards and confirmTransform=true. This affects the entire clip and is non-idempotent when transposing.",
        method = "clip_transform_launcher",
        bridge = bridge,
        inputSchema = transformLauncherClipInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_duplicate_launcher_clip_content",
        description = "Duplicate the entire content of one exact selected Launcher Clip through official Clip.duplicateContent(), including MIDI or audio content. Requires current play/loop/note snapshot guards and confirmDuplicateContent=true; refresh afterward because the void API does not describe the resulting range.",
        method = "clip_duplicate_launcher_content",
        bridge = bridge,
        inputSchema = duplicateLauncherContentInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_show_selected_arranger_clip_in_editor",
        description = "Open Bitwig's detail editor for the currently selected Arranger Clip after guarding project name, official Clip.getTrack() owner identity, play/loop range, and RGB fingerprint. API 25 exposes no Arranger Clip ID, name, or timeline position, so confirmSelectionIdentityLimited=true is mandatory.",
        method = "arranger_clip_show_in_editor",
        bridge = bridge,
        inputSchema = selectedArrangerClipInputSchema(duplicate = false),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_duplicate_selected_arranger_clip_unspecified",
        description = "Invoke official Clip.duplicate() on the currently selected Arranger Clip after project, owner Track, play/loop, and RGB guards. API 25 exposes neither source Clip identity/timeline position nor duplicate destination, so all three explicit confirmations are required and the result must be refreshed.",
        method = "arranger_clip_duplicate_unspecified",
        bridge = bridge,
        inputSchema = selectedArrangerClipInputSchema(duplicate = true),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_selected_arranger_clip_properties",
        description = "Set the official name, shuffle/accent, play/loop range, or RGB properties of the currently selected Arranger Clip. The project, owner Track and every observable Clip fingerprint field are rechecked; API 25 cannot read the Arranger Clip name, so naming requires confirmNameUnobservable=true.",
        method = "arranger_clip_set_properties",
        bridge = bridge,
        inputSchema = selectedArrangerClipPropertiesInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_edit_selected_arranger_clip_notes",
        description = "Clear, move, or update duration, velocity and expressive fields on observed notes in the currently selected Arranger Clip. Requires exact limited-identity, content and note-window guards; sources must be observed and move destinations provably empty.",
        method = "arranger_clip_edit_notes",
        bridge = bridge,
        inputSchema = selectedArrangerClipNoteEditInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_transform_selected_arranger_clip",
        description = "Transpose every note and/or quantize every note start in the currently selected Arranger Clip through official Clip.transpose()/quantize(). Requires exact owner/property/note-window guards and confirmTransform=true; quantize preserves note lengths.",
        method = "arranger_clip_transform",
        bridge = bridge,
        inputSchema = selectedArrangerClipTransformInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_duplicate_selected_arranger_clip_content",
        description = "Duplicate the entire MIDI or audio content of the currently selected Arranger Clip through official Clip.duplicateContent(). Exact limited-identity and content guards plus confirmDuplicateContent=true are mandatory; the resulting content range is not returned by API 25.",
        method = "arranger_clip_duplicate_content",
        bridge = bridge,
        inputSchema = selectedArrangerClipDuplicateContentInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_write_selected_arranger_clip_notes",
        description = "Batch-write expressive MIDI notes to the currently selected Arranger Clip with exact project, owner, Clip-property and note-window guards. append proves every destination empty and rejects truncated snapshots; replace_all calls official Clip.clearSteps() only with confirmClearAllNotes=true. Official Clip.setStep() overwrites occupied cells, so duplicate request targets are rejected.",
        method = "arranger_clip_write_notes",
        bridge = bridge,
        inputSchema = selectedArrangerClipNoteWriteInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_track_send",
        description = "Safely update one observed track send's normalized amount, enabled state, or AUTO/PRE/POST mode. Both expectedChannelId and expectedSendName are required because Send has no stable API ID.",
        method = "track_set_send",
        bridge = bridge,
        inputSchema = trackSendInputSchema(),
        readOnly = false,
        destructive = false,
        forwardArguments = true,
    ),
    catalogAwareBridgeTool(
        name = "bitwig_insert_device",
        description = "Insert a Bitwig, VST2, VST3, or CLAP device at the start or end of a guarded track chain using either provider+deviceId or a user-confirmed catalogAlias. Bitwig may ignore unknown/incompatible IDs, so refresh and verify afterward.",
        method = "device_insert",
        bridge = bridge,
        pluginCatalog = pluginCatalog,
        inputSchema = insertDeviceInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
    ),
    catalogAwareBridgeTool(
        name = "bitwig_replace_device",
        description = "Replace one exactly guarded device through the official replacement insertion point using provider+deviceId or catalogAlias. Requires confirmReplace=true because the old device state is removed; refresh and verify afterward.",
        method = "device_replace",
        bridge = bridge,
        pluginCatalog = pluginCatalog,
        inputSchema = replaceDeviceInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
    ),
    bridgeTool(
        name = "bitwig_set_device_enabled",
        description = "Idempotently enable or bypass one device guarded by channelId, device index, exact device name, and exact preset name.",
        method = "device_set_enabled",
        bridge = bridge,
        inputSchema = setDeviceEnabledInputSchema(),
        readOnly = false,
        destructive = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_device_ui",
        description = "Idempotently open or close a plugin window and control official Bitwig device-section visibility. Requires exact track/device/preset guards and changes Bitwig UI, not plugin-internal controls.",
        method = "device_set_ui",
        bridge = bridge,
        inputSchema = setDeviceUiInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_duplicate_device",
        description = "Duplicate one guarded device. Refresh bitwig_get_project afterward because the new device is created asynchronously and has no stable API ID.",
        method = "device_duplicate",
        bridge = bridge,
        inputSchema = guardedDeviceInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_device",
        description = "Move one guarded device before or after another guarded device, including across observed tracks. Both device names and presets are checked because Device has no stable API ID.",
        method = "device_move",
        bridge = bridge,
        inputSchema = moveDeviceInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_copy_device_to_chain",
        description = "Copy one exactly guarded top-level device from a track or Master chain to the start or end of another track or Master chain. Both channel IDs plus source device name/preset are checked; refresh both chains afterward.",
        method = "device_copy_to_chain",
        bridge = bridge,
        inputSchema = copyTopLevelDeviceToChainInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_device_to_chain",
        description = "Move one exactly guarded top-level device from a track or Master chain to the start or end of another track or Master chain. Requires confirmMove=true because the source is removed; refresh both chains afterward.",
        method = "device_move_to_chain",
        bridge = bridge,
        inputSchema = moveTopLevelDeviceToChainInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_plan_device_batch_move",
        description = "Read-only preflight for moving an ordered batch of top-level devices from one fully observed track or Master chain to a guarded chain start/end or before/after a guarded device. Requires exact project, channel, device-count, full-order, name, preset, and type guards. Uses only the official API 25 device bank and reports the lack of stable device IDs and transactional rollback.",
        method = "device_move_batch_plan",
        bridge = bridge,
        inputSchema = topLevelDeviceBatchMoveInputSchema(confirmRequired = false),
        readOnly = true,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_devices_batch",
        description = "Submit one official InsertionPoint.moveDevices(Device...) call for a preflighted ordered top-level device batch. Requires complete <=16-device source/destination inventories and confirmMove=true. Bitwig API 25 does not document stable device IDs, vararg order guarantees, atomic transactions, or rollback, so refresh both chains afterward.",
        method = "device_move_batch",
        bridge = bridge,
        inputSchema = topLevelDeviceBatchMoveInputSchema(confirmRequired = true),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_delete_device",
        description = "Delete one device only when channelId, device index, exact device and preset names, and confirmDelete=true all match the latest snapshot.",
        method = "device_delete",
        bridge = bridge,
        inputSchema = deleteDeviceInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_focus_device_parameters",
        description = "Focus a named device cursor that is independent of Bitwig's UI selection onto one guarded device and Remote Controls page. Refresh bitwig_get_project until deviceParameterFocus.ready is true before writing parameters.",
        method = "device_focus_parameters",
        bridge = bridge,
        inputSchema = focusDeviceParametersInputSchema(),
        readOnly = false,
        destructive = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_focus_nested_device_parameters",
        description = "Focus an independent named cursor on one exactly guarded device inside a track or Master layer/drum-pad chain. Refresh until nestedDeviceParameterFocus.ready=true before writing parameters.",
        method = "device_nested_focus_parameters",
        bridge = bridge,
        inputSchema = focusNestedDeviceParametersInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_device_active_chain",
        description = "Idempotently select the active chain of one exactly guarded, independently focused track or Master container device. Requires exact chain count and current active index from the latest focus snapshot.",
        method = "device_set_active_chain",
        bridge = bridge,
        inputSchema = setDeviceActiveChainInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_nested_device_active_chain",
        description = "Idempotently select the active chain of one exactly guarded, independently focused nested track or Master container device. Requires exact parent, nested channel/device, chain count, and current active index guards.",
        method = "device_nested_set_active_chain",
        bridge = bridge,
        inputSchema = setNestedDeviceActiveChainInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_nested_device_ui",
        description = "Idempotently open or close a guarded nested plugin window and control official Bitwig device-section visibility. Supports track and Master layer/drum-pad devices; changes Bitwig UI, not plugin-internal controls.",
        method = "device_nested_set_ui",
        bridge = bridge,
        inputSchema = setNestedDeviceUiInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_nested_device_remote_control",
        description = "Idempotently set one Remote Control on an exactly guarded nested track/Master device using its ready independent nested parameter focus.",
        method = "device_nested_set_remote_control",
        bridge = bridge,
        inputSchema = setNestedDeviceRemoteControlInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_manage_nested_device_remote_control_automation",
        description = "Use one exactly guarded nested track/Master Remote Control for an official automation touch gesture, reset-to-default, restore-to-automation, or confirmed deletion of all automation. Gestures depend on current transport/write state and are not structured automation-point editing.",
        method = "device_nested_manage_remote_control_automation",
        bridge = bridge,
        inputSchema = nestedDeviceRemoteControlAutomationInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    parameterSemanticBridgeTool(
        name = "bitwig_set_nested_device_direct_parameter",
        description = "Idempotently set one official direct parameter on an exactly guarded nested track/Master device by exact index+ID+name or a user-confirmed parameterSemanticAlias. Semantic writes enforce its normalized range.",
        method = "device_nested_set_direct_parameter",
        bridge = bridge,
        pluginCatalog = pluginCatalog,
        parameterSemanticCatalog = parameterSemanticCatalog,
        expectedDeviceNameField = "expectedNestedDeviceName",
        inputSchema = setNestedDeviceDirectParameterInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
    ),
    bridgeTool(
        name = "bitwig_set_nested_device_direct_parameter_page",
        description = "Move the ready nested device's direct-parameter snapshot window to an absolute catalog index without changing project content.",
        method = "device_nested_set_direct_parameter_page",
        bridge = bridge,
        inputSchema = setNestedDeviceDirectParameterPageInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_nested_device_preset_filter",
        description = "Set the legacy official preset category and/or creator on an exactly guarded focused nested track/Master device. Refresh until its presetNames catalog is ready again.",
        method = "device_nested_set_preset_filter",
        bridge = bridge,
        inputSchema = setNestedDevicePresetFilterInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_load_nested_device_preset",
        description = "Load an exact preset from a focused nested track/Master device's guarded legacy catalog. Requires the current nested preset and target catalog index/name.",
        method = "device_nested_load_preset",
        bridge = bridge,
        inputSchema = loadNestedDevicePresetInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_device_nested_bank_page",
        description = "Page a guarded track or Master focused device's official layer/drum-pad bank. Use target=master with expectedMasterChannelId; otherwise the legacy track address remains the default.",
        method = "device_set_nested_bank_page",
        bridge = bridge,
        inputSchema = setDeviceNestedBankPageInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_device_nested_device_page",
        description = "Page one exact layer/drum-pad channel's nested DeviceBank on a track or Master device, guarded by parent device plus nested channel ID/name.",
        method = "device_set_nested_device_page",
        bridge = bridge,
        inputSchema = setDeviceNestedDevicePageInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_device_nested_channel_mixer",
        description = "Idempotently update volume, pan, mute, solo, or activation for one exact track/Master layer or drum-pad channel; at least one mixer field is required.",
        method = "device_set_nested_channel_mixer",
        bridge = bridge,
        inputSchema = setDeviceNestedChannelMixerInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    catalogAwareBridgeTool(
        name = "bitwig_insert_nested_device",
        description = "Insert a Bitwig, VST2, VST3, or CLAP device into one exact focused track/Master layer or drum-pad chain using provider+deviceId or catalogAlias; refresh and verify afterward.",
        method = "device_nested_insert",
        bridge = bridge,
        pluginCatalog = pluginCatalog,
        inputSchema = insertNestedDeviceInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
    ),
    catalogAwareBridgeTool(
        name = "bitwig_replace_nested_device",
        description = "Replace one exactly guarded nested device through its official replacement insertion point using provider+deviceId or catalogAlias. Requires confirmReplace=true and a fresh nested device name/preset guard.",
        method = "device_nested_replace",
        bridge = bridge,
        pluginCatalog = pluginCatalog,
        inputSchema = replaceNestedDeviceInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
    ),
    bridgeTool(
        name = "bitwig_set_nested_device_enabled",
        description = "Idempotently enable or bypass one exactly guarded device inside a focused layer or drum-pad chain.",
        method = "device_nested_set_enabled",
        bridge = bridge,
        inputSchema = setNestedDeviceEnabledInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_duplicate_nested_device",
        description = "Duplicate one guarded nested device in its current layer or drum-pad chain; refresh the bounded nested device page afterward.",
        method = "device_nested_duplicate",
        bridge = bridge,
        inputSchema = nestedDeviceAddressInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_nested_device",
        description = "Move one guarded nested device before or after another guarded device within the same focused layer or drum-pad chain.",
        method = "device_nested_move",
        bridge = bridge,
        inputSchema = moveNestedDeviceInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_copy_nested_device_to_chain",
        description = "Copy one exactly guarded nested device to the start or end of another observed layer/drum-pad chain under the same focused track/Master parent device. Refresh both chains afterward.",
        method = "device_nested_copy_to_chain",
        bridge = bridge,
        inputSchema = copyNestedDeviceToChainInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_move_nested_device_to_chain",
        description = "Move one exactly guarded nested device to the start or end of another observed layer/drum-pad chain under the same focused track/Master parent device. Requires confirmMove=true because the source is removed.",
        method = "device_nested_move_to_chain",
        bridge = bridge,
        inputSchema = moveNestedDeviceToChainInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_delete_nested_device",
        description = "Delete one nested device only when its parent track/device, nested channel, nested device index/name/preset, and confirmDelete=true all match the latest snapshot.",
        method = "device_nested_delete",
        bridge = bridge,
        inputSchema = deleteNestedDeviceInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_open_popup_browser",
        description = "Open Bitwig's modern global PopupBrowser for guarded track/Master device insertion or replacement, or for inserting MIDI/Audio content into an exactly guarded empty Launcher slot with operation=insert_clip. This changes Bitwig UI and never exposes arbitrary file paths.",
        method = "popup_browser_open",
        bridge = bridge,
        inputSchema = popupBrowserContextInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_popup_browser_content_type",
        description = "Select an exact content type by index and name in the active guarded PopupBrowser session. Changes Bitwig UI and invalidates filter/result snapshots until refreshed.",
        method = "popup_browser_set_content_type",
        bridge = bridge,
        inputSchema = popupBrowserContentTypeInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_popup_browser_filter",
        description = "Select an exact PopupBrowser filter item. itemBankIndex=-1 selects the column wildcard. Requires the guarded browser context and a fresh exact item name.",
        method = "popup_browser_set_filter",
        bridge = bridge,
        inputSchema = popupBrowserFilterInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_popup_browser_page",
        description = "Move a PopupBrowser filter or results bank to an absolute start index. Refresh the project snapshot afterward; this changes Bitwig UI but not project content.",
        method = "popup_browser_set_page",
        bridge = bridge,
        inputSchema = popupBrowserPageInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_popup_browser_result",
        description = "Select an exact visible PopupBrowser result by bank index and name without committing it. Refresh until the result reports selected=true before commit.",
        method = "popup_browser_set_result",
        bridge = bridge,
        inputSchema = popupBrowserResultInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_popup_browser_audition",
        description = "Enable or disable PopupBrowser audition when the current content supports it. This may produce audio preview and changes Bitwig UI state.",
        method = "popup_browser_set_audition",
        bridge = bridge,
        inputSchema = popupBrowserAuditionInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_commit_popup_browser",
        description = "Commit the exact selected PopupBrowser result into the guarded device or empty Launcher-slot context. Requires confirmCommit=true. Marked destructive because replace removes old device state; always refresh and verify the resulting device or Clip afterward.",
        method = "popup_browser_commit",
        bridge = bridge,
        inputSchema = popupBrowserCommitInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_cancel_popup_browser",
        description = "Cancel the exact PopupBrowser session opened by AI Bridge without committing project content. This closes and changes Bitwig UI.",
        method = "popup_browser_cancel",
        bridge = bridge,
        inputSchema = popupBrowserContextInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_device_remote_control",
        description = "Idempotently set one focused Remote Control by normalized value. Requires exact channel, device, page, and parameter guards from a ready bitwig_get_project snapshot.",
        method = "device_set_remote_control",
        bridge = bridge,
        inputSchema = setDeviceRemoteControlInputSchema(),
        readOnly = false,
        destructive = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_manage_device_remote_control_automation",
        description = "Use one exactly guarded track-device Remote Control for an official automation touch gesture, reset-to-default, restore-to-automation, or confirmed deletion of all automation for that parameter. Gestures use current transport/write state; API 25 does not expose structured automation points.",
        method = "device_manage_remote_control_automation",
        bridge = bridge,
        inputSchema = deviceRemoteControlAutomationInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    parameterSemanticBridgeTool(
        name = "bitwig_set_device_direct_parameter",
        description = "Idempotently set one official direct device parameter by normalized 0..1 value using exact index+ID+name guards or a user-confirmed parameterSemanticAlias. Semantic writes enforce its configured normalized range.",
        method = "device_set_direct_parameter",
        bridge = bridge,
        pluginCatalog = pluginCatalog,
        parameterSemanticCatalog = parameterSemanticCatalog,
        expectedDeviceNameField = "expectedDeviceName",
        inputSchema = setDeviceDirectParameterInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
    ),
    bridgeTool(
        name = "bitwig_set_device_direct_parameter_page",
        description = "Move the focused device's direct-parameter snapshot window to an absolute catalog index. The bridge stores every official parameter ID; each project snapshot returns 512 parameters and up to 64 current display strings.",
        method = "device_set_direct_parameter_page",
        bridge = bridge,
        inputSchema = setDeviceDirectParameterPageInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_device_preset_filter",
        description = "Set a guarded focused track/Master device's legacy official preset category and/or creator by exact catalog index/name. target defaults to track; Bitwig deprecates this API in favor of Browser sessions.",
        method = "device_set_preset_filter",
        bridge = bridge,
        inputSchema = setDevicePresetFilterInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_load_device_preset",
        description = "Load an exact preset from a focused track/Master device's guarded legacy official catalog. Requires current and target preset name guards; target defaults to track.",
        method = "device_load_preset",
        bridge = bridge,
        inputSchema = loadDevicePresetInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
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
        name = "bitwig_transport_continue",
        description = "Continue official Transport playback from the guarded current position. Requires exact playing/recording/current/play-start snapshot fields and confirmNavigation=true; blocked while recording.",
        method = "transport_continue",
        bridge = bridge,
        inputSchema = transportNavigationInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_transport_restart",
        description = "Call official Transport.restart() after exact state and position guards. When already playing Bitwig stops then restarts from the play-start position; when stopped it starts playback. Blocked while recording and non-idempotent because repeated calls retrigger playback.",
        method = "transport_restart",
        bridge = bridge,
        inputSchema = transportNavigationInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_transport_jump_to_play_start",
        description = "Idempotently jump the official Transport to the exact guarded play-start beat without requesting a playback-state change. Requires confirmNavigation=true and is blocked while recording.",
        method = "transport_jump_to_play_start",
        bridge = bridge,
        inputSchema = transportNavigationInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_transport_stop",
        description = "Stop Bitwig transport playback without changing project content.",
        method = "transport_stop",
        bridge = bridge,
        readOnly = false,
    ),
    bridgeTool(
        name = "bitwig_transport_record",
        description = "Start Arranger recording through the official Transport API. Requires confirmRecord=true because recording can create or overwrite project content; stop with bitwig_transport_stop.",
        method = "transport_record",
        bridge = bridge,
        inputSchema = recordInputSchema(),
        readOnly = false,
        destructive = true,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_start_master_recording",
        description = "Start official project Master Recording after exact project-name and inactive-state guards. Requires confirmStart=true. Captures the project Master output but does not start transport or expose the output file path/format.",
        method = "master_recording_start",
        bridge = bridge,
        inputSchema = startMasterRecordingInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_stop_master_recording",
        description = "Stop and finalize the exact active official project Master Recording after project-name, active-state, and minimum-duration guards. Requires confirmStop=true and does not stop transport.",
        method = "master_recording_stop",
        bridge = bridge,
        inputSchema = stopMasterRecordingInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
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
        name = "bitwig_set_transport",
        description = "Idempotently update one or more song-level transport settings: overdub, Arranger loop, Punch enable and paired In/Out beat positions, metronome, pre-roll, time signature, fill mode, and default Launcher quantization. Punch positions must be supplied together with Out greater than In.",
        method = "transport_set",
        bridge = bridge,
        inputSchema = transportSettingsInputSchema(),
        readOnly = false,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_automation_write",
        description = "Idempotently set latch/touch/write mode, enable or disable Arranger and Launcher automation write, and optionally reset automation overrides. Enabling either write target requires confirmAutomationWrite=true.",
        method = "transport_set_automation_write",
        bridge = bridge,
        inputSchema = automationWriteInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_recording_quantization",
        description = "Idempotently set the official Bitwig recording quantization grid and/or whether recorded note lengths are quantized.",
        method = "transport_set_recording_quantization",
        bridge = bridge,
        inputSchema = recordingQuantizationInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_set_audio_engine",
        description = "Activate or deactivate Bitwig's audio engine through the official Application API. Deactivation requires confirmDeactivate=true because it interrupts audio processing.",
        method = "application_set_audio_engine",
        bridge = bridge,
        inputSchema = audioEngineInputSchema(),
        readOnly = false,
        destructive = false,
        idempotent = true,
        forwardArguments = true,
    ),
    bridgeTool(
        name = "bitwig_write_note_clip",
        description = "Batch-write MIDI notes and optional per-note expressions to the selected launcher or arranger clip. Each compact note tuple is [startBeat, pitch, durationBeats, velocity?, channel?]; noteExpressions address tuples by noteIndex. Omitted velocity and channel use request defaults. startBeat must align to stepSizeBeats.",
        method = "clip_write_notes",
        bridge = bridge,
        inputSchema = noteClipInputSchema(),
        readOnly = false,
        destructive = true,
        forwardArguments = true,
    ),
)

private fun enrichedReadBridgeTool(
    name: String,
    description: String,
    method: String,
    bridge: BitwigBridgeClient,
    enrich: (JsonObject) -> Unit,
): SyncToolSpecification {
    val tool = Tool.builder(name, emptyObjectSchema())
        .description(description)
        .annotations(ToolAnnotations.builder()
            .readOnlyHint(true)
            .destructiveHint(false)
            .idempotentHint(true)
            .openWorldHint(false)
            .build())
        .build()
    return SyncToolSpecification.builder()
        .tool(tool)
        .callHandler { _, _ ->
            try {
                val result = bridge.call(method)
                enrich(result)
                CallToolResult.builder()
                    .addTextContent(Gson().toJson(result))
                    .structuredContent(result.toStructuredMap())
                    .build()
            } catch (error: Exception) {
                toolErrorResult("Bitwig AI Bridge error", error)
            }
        }
        .build()
}

private fun bridgeTool(
    name: String,
    description: String,
    method: String,
    bridge: BitwigBridgeClient,
    inputSchema: Map<String, Any> = emptyObjectSchema(),
    readOnly: Boolean = true,
    destructive: Boolean = false,
    idempotent: Boolean = true,
    forwardArguments: Boolean = false,
): SyncToolSpecification {
    val tool = Tool.builder(name, inputSchema)
        .description(description)
        .annotations(ToolAnnotations.builder()
            .readOnlyHint(readOnly)
            .destructiveHint(destructive)
            .idempotentHint(idempotent)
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

private fun catalogAwareBridgeTool(
    name: String,
    description: String,
    method: String,
    bridge: BitwigBridgeClient,
    pluginCatalog: PluginCatalog,
    inputSchema: Map<String, Any>,
    readOnly: Boolean,
    destructive: Boolean,
    idempotent: Boolean,
): SyncToolSpecification {
    val tool = Tool.builder(name, inputSchema)
        .description(description)
        .annotations(ToolAnnotations.builder()
            .readOnlyHint(readOnly)
            .destructiveHint(destructive)
            .idempotentHint(idempotent)
            .openWorldHint(false)
            .build())
        .build()
    return SyncToolSpecification.builder()
        .tool(tool)
        .callHandler { _, request ->
            val params = Gson().toJsonTree(request.arguments()).asJsonObject
            callCatalogAwareBridgeTool(bridge, method, params, pluginCatalog)
        }
        .build()
}

private fun parameterSemanticBridgeTool(
    name: String,
    description: String,
    method: String,
    bridge: BitwigBridgeClient,
    pluginCatalog: PluginCatalog,
    parameterSemanticCatalog: ParameterSemanticCatalog,
    expectedDeviceNameField: String,
    inputSchema: Map<String, Any>,
    readOnly: Boolean,
    destructive: Boolean,
    idempotent: Boolean,
): SyncToolSpecification {
    val tool = Tool.builder(name, inputSchema)
        .description(description)
        .annotations(ToolAnnotations.builder()
            .readOnlyHint(readOnly)
            .destructiveHint(destructive)
            .idempotentHint(idempotent)
            .openWorldHint(false)
            .build())
        .build()
    return SyncToolSpecification.builder()
        .tool(tool)
        .callHandler { _, request ->
            val params = Gson().toJsonTree(request.arguments()).asJsonObject
            callParameterSemanticBridgeTool(
                bridge,
                method,
                params,
                pluginCatalog,
                parameterSemanticCatalog,
                expectedDeviceNameField,
            )
        }
        .build()
}

private fun pluginCatalogListTool(pluginCatalog: PluginCatalog): SyncToolSpecification = localTool(
    name = "bitwig_get_plugin_catalog",
    description = "List the user-confirmed persistent Bitwig/VST2/VST3/CLAP ID catalog. This is not automatic installed-plugin enumeration; entries exist only after explicit upsert confirmation.",
    inputSchema = pluginCatalogListInputSchema(),
    readOnly = true,
    destructive = false,
    idempotent = true,
) { params ->
    val query = params.optionalCatalogString("query")
    val provider = params.optionalCatalogString("provider")
    val entries = pluginCatalog.list(query, provider)
    JsonObject().apply {
        addProperty("storagePath", pluginCatalog.storageDescription())
        addProperty("automaticInstalledPluginEnumerationSupported", false)
        addProperty("entryCount", entries.size)
        add("entries", Gson().toJsonTree(entries))
    }
}

private fun pluginCatalogUpsertTool(pluginCatalog: PluginCatalog): SyncToolSpecification = localTool(
    name = "bitwig_upsert_plugin_catalog_entry",
    description = "Create or idempotently replace one persistent plugin ID alias after the user confirms that exact provider/deviceId is installed. The storage path is fixed by server configuration, never supplied by the tool call.",
    inputSchema = pluginCatalogUpsertInputSchema(),
    readOnly = false,
    destructive = false,
    idempotent = true,
) { params ->
    val result = pluginCatalog.upsert(
        alias = params.requiredCatalogString("alias"),
        provider = params.requiredCatalogString("provider"),
        deviceId = params.requiredCatalogString("deviceId"),
        displayName = params.requiredCatalogString("displayName"),
        vendor = params.optionalCatalogString("vendor") ?: "",
        category = params.optionalCatalogString("category") ?: "",
        notes = params.optionalCatalogString("notes") ?: "",
        confirmInstalled = params.requiredCatalogBoolean("confirmInstalled"),
    )
    JsonObject().apply {
        addProperty("storagePath", pluginCatalog.storageDescription())
        addProperty("created", result.created)
        add("entry", Gson().toJsonTree(result.entry))
    }
}

private fun pluginCatalogRemoveTool(
    pluginCatalog: PluginCatalog,
    parameterSemanticCatalog: ParameterSemanticCatalog,
): SyncToolSpecification = localTool(
    name = "bitwig_remove_plugin_catalog_entry",
    description = "Remove one exact persistent catalog entry using alias plus expected provider/deviceId guards and confirmRemove=true. This does not remove or modify any Bitwig device.",
    inputSchema = pluginCatalogRemoveInputSchema(),
    readOnly = false,
    destructive = true,
    idempotent = true,
) { params ->
    val alias = params.requiredCatalogString("alias")
    val semanticReferences = parameterSemanticCatalog.referencesPlugin(alias)
    if (semanticReferences.isNotEmpty()) {
        throw IllegalStateException(
            "Plugin catalog alias '${alias.trim()}' is still referenced by parameter semantics: " +
                semanticReferences.joinToString { it.alias },
        )
    }
    val removed = pluginCatalog.remove(
        alias = alias,
        expectedProvider = params.requiredCatalogString("expectedProvider"),
        expectedDeviceId = params.requiredCatalogString("expectedDeviceId"),
        confirmRemove = params.requiredCatalogBoolean("confirmRemove"),
    )
    JsonObject().apply {
        addProperty("storagePath", pluginCatalog.storageDescription())
        addProperty("removed", true)
        add("entry", Gson().toJsonTree(removed))
    }
}

private fun parameterSemanticCatalogListTool(
    parameterSemanticCatalog: ParameterSemanticCatalog,
    pluginCatalog: PluginCatalog,
): SyncToolSpecification = localTool(
    name = "bitwig_get_parameter_semantics",
    description = "List the persistent, user-confirmed semantic labels for official direct parameters. Bitwig API 25 does not provide parameter purpose/category/unit metadata, so no entries are inferred automatically.",
    inputSchema = parameterSemanticCatalogListInputSchema(),
    readOnly = true,
    destructive = false,
    idempotent = true,
) { params ->
    val entries = parameterSemanticCatalog.list(
        query = params.optionalCatalogString("query"),
        pluginCatalogAlias = params.optionalCatalogString("pluginCatalogAlias"),
        valueKind = params.optionalCatalogString("valueKind"),
    )
    JsonObject().apply {
        addProperty("storagePath", parameterSemanticCatalog.storageDescription())
        addProperty("automaticSemanticInferenceSupported", false)
        addProperty("entryCount", entries.size)
        add("entries", Gson().toJsonTree(entries.map { entry ->
            parameterSemanticEntryJson(entry, pluginCatalog)
        }))
    }
}

private fun parameterSemanticCatalogUpsertTool(
    parameterSemanticCatalog: ParameterSemanticCatalog,
    pluginCatalog: PluginCatalog,
): SyncToolSpecification = localTool(
    name = "bitwig_upsert_parameter_semantic",
    description = "Create or idempotently replace one semantic alias after confirming an exact direct-parameter index, official ID, official name, and device name from a fresh focused snapshot. Optional normalized bounds are enforced on semantic writes.",
    inputSchema = parameterSemanticCatalogUpsertInputSchema(),
    readOnly = false,
    destructive = false,
    idempotent = true,
) { params ->
    val result = parameterSemanticCatalog.upsert(
        alias = params.requiredCatalogString("alias"),
        pluginCatalogAlias = params.requiredCatalogString("pluginCatalogAlias"),
        expectedDeviceName = params.requiredCatalogString("expectedDeviceName"),
        parameterIndex = params.requiredCatalogInteger("parameterIndex"),
        parameterId = params.requiredCatalogString("parameterId"),
        parameterName = params.requiredCatalogString("parameterName"),
        semanticRole = params.requiredCatalogString("semanticRole"),
        valueKind = params.requiredCatalogString("valueKind"),
        unit = params.optionalCatalogString("unit") ?: "",
        minimumNormalized = params.optionalCatalogDouble("minimumNormalized") ?: 0.0,
        maximumNormalized = params.optionalCatalogDouble("maximumNormalized") ?: 1.0,
        defaultNormalized = params.optionalCatalogDouble("defaultNormalized"),
        description = params.optionalCatalogString("description") ?: "",
        notes = params.optionalCatalogString("notes") ?: "",
        confirmObserved = params.requiredCatalogBoolean("confirmObserved"),
        pluginCatalog = pluginCatalog,
    )
    JsonObject().apply {
        addProperty("storagePath", parameterSemanticCatalog.storageDescription())
        addProperty("created", result.created)
        add("entry", parameterSemanticEntryJson(result.entry, pluginCatalog))
    }
}

private fun parameterSemanticCatalogRemoveTool(
    parameterSemanticCatalog: ParameterSemanticCatalog,
): SyncToolSpecification = localTool(
    name = "bitwig_remove_parameter_semantic",
    description = "Remove one exact semantic alias using plugin-catalog alias and official parameter ID guards plus confirmRemove=true. This changes only MCP metadata, never the Bitwig project or device.",
    inputSchema = parameterSemanticCatalogRemoveInputSchema(),
    readOnly = false,
    destructive = true,
    idempotent = true,
) { params ->
    val removed = parameterSemanticCatalog.remove(
        alias = params.requiredCatalogString("alias"),
        expectedPluginCatalogAlias = params.requiredCatalogString("expectedPluginCatalogAlias"),
        expectedParameterId = params.requiredCatalogString("expectedParameterId"),
        confirmRemove = params.requiredCatalogBoolean("confirmRemove"),
    )
    JsonObject().apply {
        addProperty("storagePath", parameterSemanticCatalog.storageDescription())
        addProperty("removed", true)
        add("entry", Gson().toJsonTree(removed))
    }
}

private fun songWorkflowTool(
    name: String,
    description: String,
    includeActions: Boolean,
    bridge: BitwigBridgeClient,
    pluginCatalog: PluginCatalog,
    parameterSemanticCatalog: ParameterSemanticCatalog,
): SyncToolSpecification = localTool(
    name = name,
    description = description,
    inputSchema = songWorkflowInputSchema(),
    readOnly = true,
    destructive = false,
    idempotent = true,
    errorPrefix = "Bitwig song workflow error",
) { params ->
    val captured = captureSongWorkflowSnapshots(bridge::call)
    SongWorkflowPlanner(pluginCatalog, parameterSemanticCatalog).evaluate(
        input = params,
        snapshots = captured.snapshots,
        includeActions = includeActions,
    ).apply {
        addProperty("snapshotCoherent", true)
        addProperty("snapshotCaptureAttempts", captured.captureAttempts)
    }
}

private fun songWorkflowRunsTool(ledger: SongWorkflowRunLedger): SyncToolSpecification = localTool(
    name = "bitwig_get_song_workflow_runs",
    description = "Read the bounded persistent ledger for declarative Song Workflow execution steps. An action left in started state has an uncertain outcome and must be verified before a new executionKey is used.",
    inputSchema = songWorkflowRunsInputSchema(),
    readOnly = true,
    destructive = false,
    idempotent = true,
    errorPrefix = "Bitwig song workflow ledger error",
) { params ->
    val runId = params.optionalCatalogString("runId")
    val executionKey = params.optionalCatalogString("executionKey")
    if (runId != null && executionKey != null) {
        throw IllegalArgumentException("runId and executionKey are mutually exclusive")
    }
    val maximumRuns = params.get("maximumRuns")?.let {
        if (!it.isJsonPrimitive || !it.asJsonPrimitive.isNumber || it.asDouble % 1.0 != 0.0) {
            throw IllegalArgumentException("maximumRuns must be an integer")
        }
        it.asInt.also { value ->
            if (value !in 1..SongWorkflowRunLedger.MAX_RETURNED_RUNS) {
                throw IllegalArgumentException("maximumRuns must be 1..${SongWorkflowRunLedger.MAX_RETURNED_RUNS}")
            }
        }
    } ?: 20
    val runs = when {
        runId != null -> listOfNotNull(ledger.get(runId))
        executionKey != null -> listOfNotNull(ledger.findByExecutionKey(executionKey))
        else -> ledger.list(maximumRuns)
    }
    JsonObject().apply {
        addProperty("storagePath", ledger.storageDescription())
        addProperty("maximumStoredRuns", 256)
        addProperty("returnedRunCount", runs.size)
        add("runs", Gson().toJsonTree(runs))
    }
}

private fun songWorkflowExecuteTool(
    bridge: BitwigBridgeClient,
    pluginCatalog: PluginCatalog,
    parameterSemanticCatalog: ParameterSemanticCatalog,
    ledger: SongWorkflowRunLedger,
): SyncToolSpecification = localTool(
    name = "bitwig_execute_song_workflow_step",
    description = "Execute only the current guarded nextActions prefix from an exact fresh Song Workflow plan. Requires a unique executionKey, exact SHA-256 planDigest and confirmExecute=true; destructive prefixes also require confirmDestructiveActions=true. Results are persisted before and after every action for crash-safe recovery.",
    inputSchema = songWorkflowExecutionInputSchema(),
    readOnly = false,
    destructive = true,
    idempotent = false,
    errorPrefix = "Bitwig song workflow execution error",
) { params ->
    SongWorkflowStepExecutor(
        bridge::call,
        pluginCatalog,
        ledger,
        parameterSemanticCatalog,
    ).execute(params)
}

private fun launcherPerformancePlanTool(
    bridge: BitwigBridgeClient,
): SyncToolSpecification = localTool(
    name = "bitwig_plan_launcher_performance_cue",
    description = "Preflight one ordered Launcher performance, Arranger-capture, or real-time Project Master Recording cue against coherent track/Scene/Clip identities and exact requested Transport/MasterRecorder state. Returns an exact SHA-256 plan without executing; calls remain sequential with no beat scheduler or atomic timing guarantee, and API 25 exposes no recording output path or format.",
    inputSchema = launcherPerformanceCueInputSchema(),
    readOnly = true,
    destructive = false,
    idempotent = true,
    errorPrefix = "Bitwig Launcher performance planning error",
) { cue ->
    val captured = captureLauncherPerformanceSnapshot(bridge::call)
    LauncherPerformancePlanner().evaluate(
        cue,
        captured.project,
        captured.transport,
        captured.captureAttempts,
    ).apply {
        addProperty("snapshotCoherent", true)
        addProperty("projectIdentityDigest", captured.projectIdentityDigest)
    }
}

private fun launcherPerformanceRunsTool(
    ledger: SongWorkflowRunLedger,
): SyncToolSpecification = localTool(
    name = "bitwig_get_launcher_performance_runs",
    description = "Read the separate bounded persistent ledger for Launcher performance cues. Replayed execution keys never trigger actions again; started or failed_or_uncertain actions require feedback verification.",
    inputSchema = songWorkflowRunsInputSchema(),
    readOnly = true,
    destructive = false,
    idempotent = true,
    errorPrefix = "Bitwig Launcher performance ledger error",
) { params ->
    val runId = params.optionalCatalogString("runId")
    val executionKey = params.optionalCatalogString("executionKey")
    if (runId != null && executionKey != null) {
        throw IllegalArgumentException("runId and executionKey are mutually exclusive")
    }
    val maximumRuns = params.get("maximumRuns")?.let {
        if (!it.isJsonPrimitive || !it.asJsonPrimitive.isNumber || it.asDouble % 1.0 != 0.0) {
            throw IllegalArgumentException("maximumRuns must be an integer")
        }
        it.asInt.also { value ->
            if (value !in 1..SongWorkflowRunLedger.MAX_RETURNED_RUNS) {
                throw IllegalArgumentException("maximumRuns must be 1..${SongWorkflowRunLedger.MAX_RETURNED_RUNS}")
            }
        }
    } ?: 20
    val runs = when {
        runId != null -> listOfNotNull(ledger.get(runId))
        executionKey != null -> listOfNotNull(ledger.findByExecutionKey(executionKey))
        else -> ledger.list(maximumRuns)
    }
    JsonObject().apply {
        addProperty("storagePath", ledger.storageDescription())
        addProperty("maximumStoredRuns", 256)
        addProperty("returnedRunCount", runs.size)
        add("runs", Gson().toJsonTree(runs))
    }
}

private fun launcherPerformanceExecuteTool(
    bridge: BitwigBridgeClient,
    ledger: SongWorkflowRunLedger,
): SyncToolSpecification = localTool(
    name = "bitwig_execute_launcher_performance_cue",
    description = "Execute every guarded action from one exact fresh Launcher performance/capture plan. Requires a unique executionKey, exact planDigest and confirmExecute=true; Transport recording also requires confirmDestructiveActions=true, while MasterRecorder start/stop retain their explicit confirmStart/confirmStop fields. Each sequential bridge call is persisted before and after for crash-safe no-replay recovery.",
    inputSchema = launcherPerformanceExecutionInputSchema(),
    readOnly = false,
    destructive = true,
    idempotent = false,
    errorPrefix = "Bitwig Launcher performance execution error",
) { params ->
    LauncherPerformanceCueExecutor(bridge::call, ledger).execute(params)
}

private fun localTool(
    name: String,
    description: String,
    inputSchema: Map<String, Any>,
    readOnly: Boolean,
    destructive: Boolean,
    idempotent: Boolean,
    errorPrefix: String = "MCP metadata catalog error",
    handler: (JsonObject) -> JsonObject,
): SyncToolSpecification {
    val tool = Tool.builder(name, inputSchema)
        .description(description)
        .annotations(ToolAnnotations.builder()
            .readOnlyHint(readOnly)
            .destructiveHint(destructive)
            .idempotentHint(idempotent)
            .openWorldHint(false)
            .build())
        .build()
    return SyncToolSpecification.builder()
        .tool(tool)
        .callHandler { _, request ->
            try {
                val params = Gson().toJsonTree(request.arguments()).asJsonObject
                val result = handler(params)
                CallToolResult.builder()
                    .addTextContent(Gson().toJson(result))
                    .structuredContent(result.toStructuredMap())
                    .build()
            } catch (error: Exception) {
                toolErrorResult(errorPrefix, error)
            }
        }
        .build()
}

internal data class CatalogResolvedArguments(
    val params: JsonObject,
    val entry: PluginCatalogEntry?,
)

internal fun resolveCatalogDeviceIdentity(
    original: JsonObject,
    pluginCatalog: PluginCatalog,
): CatalogResolvedArguments {
    val params = original.deepCopy()
    val aliasElement = params.get("catalogAlias")
    if (aliasElement != null) {
        if (!aliasElement.isJsonPrimitive || !aliasElement.asJsonPrimitive.isString) {
            throw IllegalArgumentException("catalogAlias must be a string")
        }
        if (params.has("provider") || params.has("deviceId")) {
            throw IllegalArgumentException("catalogAlias cannot be combined with provider or deviceId")
        }
        val entry = pluginCatalog.resolve(aliasElement.asString)
        params.remove("catalogAlias")
        params.addProperty("provider", entry.provider)
        params.addProperty("deviceId", entry.deviceId)
        return CatalogResolvedArguments(params, entry)
    }
    if (!params.has("provider") || !params.has("deviceId")) {
        throw IllegalArgumentException("Provide either catalogAlias or both provider and deviceId")
    }
    return CatalogResolvedArguments(params, null)
}

private fun callCatalogAwareBridgeTool(
    bridge: BitwigBridgeClient,
    method: String,
    params: JsonObject,
    pluginCatalog: PluginCatalog,
): CallToolResult = try {
    val resolved = resolveCatalogDeviceIdentity(params, pluginCatalog)
    val result = bridge.call(method, resolved.params)
    resolved.entry?.let { entry ->
        result.addProperty("catalogAlias", entry.alias)
        result.addProperty("catalogDisplayName", entry.displayName)
        result.addProperty("catalogProvider", entry.provider)
        result.addProperty("catalogDeviceId", entry.deviceId)
    }
    CallToolResult.builder()
        .addTextContent(Gson().toJson(result))
        .structuredContent(result.toStructuredMap())
        .build()
} catch (error: Exception) {
    toolErrorResult("Bitwig AI Bridge error", error)
}

internal data class ParameterSemanticResolvedArguments(
    val params: JsonObject,
    val entry: ParameterSemanticEntry?,
)

internal fun resolveParameterSemanticIdentity(
    original: JsonObject,
    pluginCatalog: PluginCatalog,
    parameterSemanticCatalog: ParameterSemanticCatalog,
    expectedDeviceNameField: String,
): ParameterSemanticResolvedArguments {
    val params = original.deepCopy()
    val aliasElement = params.get("parameterSemanticAlias")
    val directFields = listOf("parameterIndex", "expectedParameterId", "expectedParameterName")
    if (aliasElement != null) {
        if (!aliasElement.isJsonPrimitive || !aliasElement.asJsonPrimitive.isString) {
            throw IllegalArgumentException("parameterSemanticAlias must be a string")
        }
        if (directFields.any(params::has)) {
            throw IllegalArgumentException(
                "parameterSemanticAlias cannot be combined with parameterIndex, expectedParameterId, or " +
                    "expectedParameterName",
            )
        }
        val entry = parameterSemanticCatalog.resolve(aliasElement.asString)
        pluginCatalog.resolve(entry.pluginCatalogAlias)
        val expectedDeviceName = params.get(expectedDeviceNameField)
        if (expectedDeviceName == null || !expectedDeviceName.isJsonPrimitive ||
            !expectedDeviceName.asJsonPrimitive.isString
        ) {
            throw IllegalArgumentException("$expectedDeviceNameField must be a string")
        }
        if (expectedDeviceName.asString != entry.expectedDeviceName) {
            throw IllegalStateException(
                "$expectedDeviceNameField does not match parameter semantic alias '${entry.alias}'",
            )
        }
        val valueElement = params.get("valueNormalized")
        if (valueElement == null || !valueElement.isJsonPrimitive || !valueElement.asJsonPrimitive.isNumber) {
            throw IllegalArgumentException("valueNormalized must be a number")
        }
        val value = valueElement.asDouble
        if (!value.isFinite() || value !in 0.0..1.0) {
            throw IllegalArgumentException("valueNormalized must be a finite number between 0 and 1")
        }
        if (value !in entry.minimumNormalized..entry.maximumNormalized) {
            throw IllegalArgumentException(
                "valueNormalized must be within semantic alias '${entry.alias}' range " +
                    "${entry.minimumNormalized}..${entry.maximumNormalized}",
            )
        }
        params.remove("parameterSemanticAlias")
        params.addProperty("parameterIndex", entry.parameterIndex)
        params.addProperty("expectedParameterId", entry.parameterId)
        params.addProperty("expectedParameterName", entry.parameterName)
        return ParameterSemanticResolvedArguments(params, entry)
    }
    if (directFields.any { !params.has(it) }) {
        throw IllegalArgumentException(
            "Provide either parameterSemanticAlias or parameterIndex + expectedParameterId + expectedParameterName",
        )
    }
    return ParameterSemanticResolvedArguments(params, null)
}

private fun callParameterSemanticBridgeTool(
    bridge: BitwigBridgeClient,
    method: String,
    params: JsonObject,
    pluginCatalog: PluginCatalog,
    parameterSemanticCatalog: ParameterSemanticCatalog,
    expectedDeviceNameField: String,
): CallToolResult = try {
    val resolved = resolveParameterSemanticIdentity(
        params,
        pluginCatalog,
        parameterSemanticCatalog,
        expectedDeviceNameField,
    )
    val result = bridge.call(method, resolved.params)
    resolved.entry?.let { entry ->
        result.addProperty("parameterSemanticAlias", entry.alias)
        result.addProperty("parameterSemanticRole", entry.semanticRole)
        result.addProperty("parameterSemanticValueKind", entry.valueKind)
        result.addProperty("parameterSemanticUnit", entry.unit)
        result.addProperty("parameterSemanticPluginCatalogAlias", entry.pluginCatalogAlias)
        result.addProperty("parameterSemanticMinimumNormalized", entry.minimumNormalized)
        result.addProperty("parameterSemanticMaximumNormalized", entry.maximumNormalized)
    }
    CallToolResult.builder()
        .addTextContent(Gson().toJson(result))
        .structuredContent(result.toStructuredMap())
        .build()
} catch (error: Exception) {
    toolErrorResult("Bitwig AI Bridge error", error)
}

private fun parameterSemanticEntryJson(
    entry: ParameterSemanticEntry,
    pluginCatalog: PluginCatalog,
): JsonObject = Gson().toJsonTree(entry).asJsonObject.apply {
    val pluginEntry = runCatching { pluginCatalog.resolve(entry.pluginCatalogAlias) }.getOrNull()
    addProperty("pluginCatalogEntryPresent", pluginEntry != null)
    pluginEntry?.let {
        addProperty("pluginProvider", it.provider)
        addProperty("pluginDeviceId", it.deviceId)
        addProperty("pluginDisplayName", it.displayName)
    }
}

internal fun enrichParameterSemanticSnapshots(
    result: JsonObject,
    parameterSemanticCatalog: ParameterSemanticCatalog,
    pluginCatalog: PluginCatalog,
) {
    val entries = parameterSemanticCatalog.list()
    result.addProperty("mcpParameterSemanticCatalogSupported", true)
    result.addProperty("mcpParameterSemanticCatalogEntryCount", entries.size)
    result.addProperty("automaticParameterSemanticInferenceSupported", false)

    fun visit(element: JsonElement) {
        when {
            element.isJsonArray -> element.asJsonArray.forEach(::visit)
            element.isJsonObject -> {
                val objectValue = element.asJsonObject
                val deviceNameElement = objectValue.get("cursorDeviceName")
                val directParametersElement = objectValue.get("directParameters")
                if (deviceNameElement?.isJsonPrimitive == true &&
                    deviceNameElement.asJsonPrimitive.isString &&
                    directParametersElement?.isJsonArray == true
                ) {
                    val deviceName = deviceNameElement.asString
                    var matchedCount = 0
                    directParametersElement.asJsonArray.forEach { parameterElement ->
                        if (!parameterElement.isJsonObject) return@forEach
                        val parameter = parameterElement.asJsonObject
                        val index = parameter.get("index")?.takeIf { it.isJsonPrimitive }?.asInt ?: return@forEach
                        val id = parameter.get("id")?.takeIf { it.isJsonPrimitive }?.asString ?: return@forEach
                        val name = parameter.get("name")?.takeIf { it.isJsonPrimitive }?.asString ?: return@forEach
                        val matches = entries.filter {
                            it.expectedDeviceName == deviceName &&
                                it.parameterIndex == index &&
                                it.parameterId == id &&
                                it.parameterName == name
                        }
                        if (matches.isNotEmpty()) {
                            matchedCount += matches.size
                            parameter.add(
                                "semanticCatalogEntries",
                                Gson().toJsonTree(matches.map { parameterSemanticEntryJson(it, pluginCatalog) }),
                            )
                        }
                    }
                    objectValue.addProperty("parameterSemanticMatchCount", matchedCount)
                }
                objectValue.entrySet().map { it.value }.forEach(::visit)
            }
        }
    }
    visit(result)
}

private fun enrichMcpCatalogCapabilities(
    result: JsonObject,
    pluginCatalog: PluginCatalog,
    parameterSemanticCatalog: ParameterSemanticCatalog,
) {
    result.addProperty("mcpPluginCatalogSupported", true)
    result.addProperty("mcpPluginCatalogEntryCount", pluginCatalog.list().size)
    result.addProperty("automaticInstalledPluginEnumerationSupported", false)
    result.addProperty("mcpParameterSemanticCatalogSupported", true)
    result.addProperty("mcpParameterSemanticCatalogEntryCount", parameterSemanticCatalog.list().size)
    result.addProperty("automaticParameterSemanticInferenceSupported", false)
    result.addProperty("parameterSemanticAliasWriteSupported", true)
    result.addProperty("mcpSongWorkflowPlannerSupported", true)
    result.addProperty("mcpSongWorkflowVerificationSupported", true)
    result.addProperty("mcpSongWorkflowStepExecutionSupported", true)
    result.addProperty("mcpSongWorkflowPersistentRunLedgerSupported", true)
    result.addProperty("mcpSongWorkflowExecutionRequiresPlanDigest", true)
    result.addProperty("mcpSongWorkflowExecutionRequiresUniqueKey", true)
    result.addProperty("mcpSongWorkflowDeviceSoundConfigurationSupported", true)
    result.addProperty("mcpSongWorkflowSparseNoteExpressionsSupported", true)
    result.addProperty("mcpSongWorkflowTrackSceneMasterColorSupported", true)
    result.addProperty("mcpSongWorkflowAutomationWritePreparationSupported", true)
    result.addProperty("mcpSongWorkflowRecordingQuantizationSupported", true)
    result.addProperty("mcpSongWorkflowAutomationWriteEnableRequiresConfirmation", true)
    result.addProperty("mcpSongWorkflowTrackPerformanceRoutingSupported", true)
    result.addProperty("mcpSongWorkflowTrackGroupExpandedSupported", true)
    result.addProperty("mcpTrackUiNavigationSupported", true)
    result.addProperty("mcpSongWorkflowProjectCueSupported", true)
    result.addProperty("mcpSongWorkflowGlobalTrackStateClearSupported", true)
    result.addProperty("mcpSongWorkflowGlobalTrackStateEnableSupported", false)
    result.addProperty("mcpSongWorkflowUnspecifiedNoteExpressionsManaged", false)
    result.addProperty("mcpSongWorkflowExpressionValuesImplyEnabled", true)
    result.add(
        "mcpSongWorkflowNoteExpressionFields",
        Gson().toJsonTree(listOf(
            "releaseVelocityNormalized", "velocitySpread", "pan", "timbre", "pressure", "gain",
            "transpose", "chance", "occurrence", "recurrenceLength", "recurrenceMask", "repeatCount",
            "repeatCurve", "repeatVelocityEnd", "repeatVelocityCurve", "muted",
        )),
    )
    result.addProperty("mcpLauncherPerformanceCuePlannerSupported", true)
    result.addProperty("mcpLauncherPerformanceCueExecutionSupported", true)
    result.addProperty("mcpLauncherPerformancePersistentRunLedgerSupported", true)
    result.addProperty("mcpLauncherPerformanceExecutionRequiresPlanDigest", true)
    result.addProperty("mcpLauncherPerformanceExecutionRequiresUniqueKey", true)
    result.addProperty("mcpLauncherPerformanceTransportStateGuardsSupported", true)
    result.addProperty("mcpLauncherPerformanceTransportPositionGuardSupported", true)
    result.addProperty("mcpLauncherPerformanceArrangerCaptureCuesSupported", true)
    result.addProperty("mcpLauncherPerformanceMasterRecordingCuesSupported", true)
    result.addProperty("mcpLauncherPerformanceMasterRecordingOutputPathAvailable", false)
    result.addProperty("mcpLauncherPerformanceRecordingRequiresDestructiveConfirmation", true)
    result.addProperty("mcpLauncherPerformanceBeatScheduledExecutionSupported", false)
    result.addProperty("mcpLauncherPerformanceAtomicTimingGuaranteed", false)
    result.addProperty("mcpLauncherPerformanceTransactionalRollbackSupported", false)
    result.addProperty("mcpLauncherPerformanceMaximumActions", LauncherPerformancePlanner.MAX_ACTIONS)
    result.add(
        "mcpLauncherPerformanceActionTypes",
        Gson().toJsonTree(LauncherPerformancePlanner.SUPPORTED_TYPES),
    )
    result.add(
        "mcpSongWorkflowDeviceSoundFields",
        Gson().toJsonTree(listOf("enabled", "presetName", "remoteControls", "semanticDirectParameters")),
    )
    result.add(
        "mcpSongWorkflowDeviceSoundRefreshBarriers",
        Gson().toJsonTree(listOf("deviceFocus", "presetLoad", "directParameterPage")),
    )
    result.add(
        "mcpSongWorkflowBlueprintDomains",
        Gson().toJsonTree(listOf(
            "transport", "automation_write", "recording_quantization", "project_cue",
            "global_track_states", "groove", "scenes",
            "track_structure", "track_group_ui_state", "mixer_routing", "track_performance_routing",
            "track_scene_master_colors", "top_level_device_chains", "device_sound_configuration", "launcher_clips",
            "selected_launcher_clip_notes", "selected_launcher_clip_note_expressions", "master",
        )),
    )
    result.add("parameterSemanticValueKinds", Gson().toJsonTree(ParameterSemanticCatalog.VALUE_KINDS))
    result.add(
        "parameterSemanticAliasWritableTools",
        Gson().toJsonTree(listOf(
            "bitwig_set_device_direct_parameter",
            "bitwig_set_master_device_direct_parameter",
            "bitwig_set_nested_device_direct_parameter",
        )),
    )
}

private fun toolErrorResult(prefix: String, error: Exception): CallToolResult = CallToolResult.builder()
    .addTextContent("$prefix: ${error.message ?: error.javaClass.simpleName}")
    .isError(true)
    .build()

private fun JsonObject.requiredCatalogString(name: String): String {
    val element = get(name)
    if (element == null || !element.isJsonPrimitive || !element.asJsonPrimitive.isString) {
        throw IllegalArgumentException("$name must be a string")
    }
    return element.asString
}

private fun JsonObject.optionalCatalogString(name: String): String? {
    val element = get(name) ?: return null
    if (!element.isJsonPrimitive || !element.asJsonPrimitive.isString) {
        throw IllegalArgumentException("$name must be a string")
    }
    return element.asString
}

private fun JsonObject.requiredCatalogBoolean(name: String): Boolean {
    val element = get(name)
    if (element == null || !element.isJsonPrimitive || !element.asJsonPrimitive.isBoolean) {
        throw IllegalArgumentException("$name must be a boolean")
    }
    return element.asBoolean
}

private fun JsonObject.requiredCatalogInteger(name: String): Int {
    val element = get(name)
    if (element == null || !element.isJsonPrimitive || !element.asJsonPrimitive.isNumber) {
        throw IllegalArgumentException("$name must be an integer")
    }
    val value = element.asDouble
    if (!value.isFinite() || value % 1.0 != 0.0 || value !in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()) {
        throw IllegalArgumentException("$name must be an integer")
    }
    return value.toInt()
}

private fun JsonObject.optionalCatalogDouble(name: String): Double? {
    val element = get(name) ?: return null
    if (!element.isJsonPrimitive || !element.asJsonPrimitive.isNumber) {
        throw IllegalArgumentException("$name must be a number")
    }
    val value = element.asDouble
    if (!value.isFinite()) throw IllegalArgumentException("$name must be a finite number")
    return value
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
    toolErrorResult("Bitwig AI Bridge error", error)
}

private fun emptyObjectSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to emptyMap<String, Any>(),
    "additionalProperties" to false,
)

@Suppress("UNCHECKED_CAST")
private fun songWorkflowInputSchema(): Map<String, Any> {
    val nonBlankName = mapOf("type" to "string", "minLength" to 1, "maxLength" to 256)
    val key = mapOf(
        "type" to "string",
        "minLength" to 1,
        "maxLength" to 64,
        "description" to "Blueprint-local stable key used only to express relationships within this request.",
    )
    val normalized = mapOf("type" to "number", "minimum" to 0.0, "maximum" to 1.0)
    val colorProperties = mapOf(
        "colorRed" to normalized,
        "colorGreen" to normalized,
        "colorBlue" to normalized,
    )
    val colorDependencies = mapOf(
        "colorRed" to listOf("colorGreen", "colorBlue"),
        "colorGreen" to listOf("colorRed", "colorBlue"),
        "colorBlue" to listOf("colorRed", "colorGreen"),
    )
    val remoteControl = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "pageIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 255),
            "expectedPageName" to nonBlankName,
            "parameterIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 7),
            "expectedParameterName" to nonBlankName,
            "valueNormalized" to normalized,
        ),
        "required" to listOf(
            "pageIndex",
            "expectedPageName",
            "parameterIndex",
            "expectedParameterName",
            "valueNormalized",
        ),
        "additionalProperties" to false,
    )
    val semanticParameter = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "parameterSemanticAlias" to parameterSemanticAliasSchema(),
            "valueNormalized" to normalized,
        ),
        "required" to listOf("parameterSemanticAlias", "valueNormalized"),
        "additionalProperties" to false,
    )
    val device = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "expectedDeviceName" to nonBlankName,
            "presetName" to mapOf(
                "type" to "string",
                "minLength" to 1,
                "maxLength" to 256,
                "description" to "Desired exact preset name from the bounded focused preset catalog.",
            ),
            "expectedPresetName" to mapOf(
                "type" to "string",
                "maxLength" to 256,
                "description" to "Backward-compatible preset target; blank means leave the current preset unmanaged.",
            ),
            "expectedDeviceType" to nonBlankName,
            "catalogAlias" to catalogAliasSchema(),
            "enabled" to mapOf("type" to "boolean"),
            "remoteControls" to mapOf(
                "type" to "array",
                "maxItems" to 64,
                "description" to "Guarded normalized Remote Controls; all entries for a device must use one page.",
                "items" to remoteControl,
            ),
            "parameters" to mapOf(
                "type" to "array",
                "maxItems" to 512,
                "description" to "Direct parameters addressed only through user-confirmed semantic aliases.",
                "items" to semanticParameter,
            ),
        ),
        "required" to listOf("expectedDeviceName", "expectedDeviceType"),
        "additionalProperties" to false,
    )
    val trackMixer = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "volumeNormalized" to normalized,
            "panNormalized" to normalized,
            "muted" to mapOf("type" to "boolean"),
            "soloed" to mapOf("type" to "boolean"),
            "activated" to mapOf("type" to "boolean"),
            "armed" to mapOf("type" to "boolean"),
        ),
        "minProperties" to 1,
        "additionalProperties" to false,
    )
    val masterMixer = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "volumeNormalized" to normalized,
            "panNormalized" to normalized,
            "muted" to mapOf("type" to "boolean"),
            "soloed" to mapOf("type" to "boolean"),
            "activated" to mapOf("type" to "boolean"),
        ),
        "minProperties" to 1,
        "additionalProperties" to false,
    )
    val performanceRouting = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "crossFadeMode" to mapOf(
                "type" to "string",
                "enum" to listOf("A", "B", "AB"),
                "description" to "Assign the track to crossfader deck A, deck B, or both/unassigned.",
            ),
            "effectTrackPreFader" to mapOf(
                "type" to "boolean",
                "description" to "Effect tracks only: route the effect return pre-fader.",
            ),
        ),
        "minProperties" to 1,
        "additionalProperties" to false,
    )
    val clipProperties = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "shuffleEnabled" to mapOf("type" to "boolean"),
            "accentNormalized" to normalized,
            "playStartBeats" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 10_000_000.0),
            "playStopBeats" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 10_000_000.0),
            "loopEnabled" to mapOf("type" to "boolean"),
            "loopStartBeats" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 10_000_000.0),
            "loopLengthBeats" to mapOf("type" to "number", "exclusiveMinimum" to 0.0, "maximum" to 10_000_000.0),
            "launchQuantization" to mapOf(
                "type" to "string",
                "enum" to listOf("default", "none", "8", "4", "2", "1", "1/2", "1/4", "1/8", "1/16"),
            ),
            "useLoopStartAsQuantizationReference" to mapOf("type" to "boolean"),
            "launchLegato" to mapOf("type" to "boolean"),
            "launchMode" to mapOf(
                "type" to "string",
                "enum" to listOf("default", "from_start", "continue_or_from_start", "continue_or_synced", "synced"),
            ),
            "colorRed" to normalized,
            "colorGreen" to normalized,
            "colorBlue" to normalized,
        ),
        "additionalProperties" to false,
    )
    val noteExpressionSchema =
        ((noteClipInputSchema()["properties"] as Map<String, Any>)["noteExpressions"] as Map<String, Any>) +
            mapOf(
                "description" to
                    "Optional sparse desired per-note expressions addressed by noteIndex. Song Workflow " +
                    "verifies supplied fields and the implied Chance/Occurrence/Recurrence/Repeat enable state.",
            )
    val clip = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "sceneKey" to key,
            "name" to nonBlankName,
            "lengthBeats" to mapOf("type" to "integer", "minimum" to 1, "maximum" to 1_024),
            "stepSizeBeats" to mapOf(
                "type" to "number",
                "minimum" to 1.0 / 960.0,
                "maximum" to 16.0,
                "default" to 0.25,
            ),
            "replaceExisting" to mapOf(
                "type" to "boolean",
                "default" to true,
                "description" to "When notes differ, the suggested note write clears accessible existing notes first.",
            ),
            "notes" to mapOf(
                "type" to "array",
                "maxItems" to 2_048,
                "description" to "Compact MIDI tuples [startBeat, pitch, durationBeats, velocity?, channel?].",
                "items" to mapOf(
                    "type" to "array",
                    "minItems" to 3,
                    "maxItems" to 5,
                    "items" to mapOf("type" to "number"),
                ),
            ),
            "noteExpressions" to noteExpressionSchema,
            "properties" to clipProperties,
        ),
        "required" to listOf("sceneKey", "name", "lengthBeats"),
        "additionalProperties" to false,
    )
    val send = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "sendIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 7),
            "expectedTargetName" to nonBlankName,
            "volumeNormalized" to normalized,
            "enabled" to mapOf("type" to "boolean"),
            "mode" to mapOf("type" to "string", "enum" to listOf("auto", "pre", "post")),
        ),
        "required" to listOf("sendIndex", "expectedTargetName"),
        "anyOf" to listOf("volumeNormalized", "enabled", "mode").map { mapOf("required" to listOf(it)) },
        "additionalProperties" to false,
    )
    val track = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "key" to key,
            "name" to nonBlankName,
            "type" to mapOf("type" to "string", "enum" to listOf("audio", "instrument", "effect", "group")),
            "expectedChannelId" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 1_024),
            "parentKey" to key + mapOf(
                "description" to "Blueprint key of an existing observed group track; omit for project top level. Automatic hierarchy writes require a stable child expectedChannelId, plus the target group ID when grouping.",
            ),
            "groupExpanded" to mapOf(
                "type" to "boolean",
                "description" to "Group tracks only: desired official expanded state in Bitwig's UI.",
            ),
            "mixer" to trackMixer,
            "performanceRouting" to performanceRouting,
            "devices" to mapOf("type" to "array", "maxItems" to 16, "items" to device),
            "sends" to mapOf("type" to "array", "maxItems" to 8, "items" to send),
            "clips" to mapOf("type" to "array", "maxItems" to 128, "items" to clip),
        ) + colorProperties,
        "required" to listOf("key", "name", "type"),
        "dependentRequired" to colorDependencies + mapOf(
            "groupExpanded" to listOf("expectedChannelId"),
            "performanceRouting" to listOf("expectedChannelId"),
        ),
        "additionalProperties" to false,
    )
    val transport = transportSettingsInputSchema().toMutableMap()
    val transportProperties = (transport["properties"] as Map<String, Any>).toMutableMap()
    transportProperties["tempoBpm"] = mapOf("type" to "number", "minimum" to 20.0, "maximum" to 666.0)
    transport["properties"] = transportProperties
    transport["anyOf"] = (transportProperties.keys).map { mapOf("required" to listOf(it)) }
    val automationWrite = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "mode" to mapOf("type" to "string", "enum" to listOf("latch", "touch", "write")),
            "arrangerEnabled" to mapOf("type" to "boolean"),
            "launcherEnabled" to mapOf("type" to "boolean"),
        ),
        "minProperties" to 1,
        "additionalProperties" to false,
        "description" to "Desired official automation-write preparation. The planner adds the required explicit confirmation when enabling either write target and marks that action destructive.",
    )
    val recordingQuantization = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "grid" to mapOf("type" to "string", "enum" to listOf("OFF", "1/32", "1/16", "1/8", "1/4")),
            "quantizeNoteLength" to mapOf("type" to "boolean"),
        ),
        "minProperties" to 1,
        "additionalProperties" to false,
    )
    val cue = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "volumeNormalized" to normalized,
            "mixNormalized" to normalized,
        ),
        "minProperties" to 1,
        "additionalProperties" to false,
        "description" to "Desired official Project Cue output volume and Cue/Master studio mix.",
    )
    val globalTrackStates = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "hasSoloedTracks" to mapOf(
                "type" to "boolean", "const" to false,
                "description" to "When declared, require no soloed tracks anywhere in the project.",
            ),
            "hasMutedTracks" to mapOf(
                "type" to "boolean", "const" to false,
                "description" to "When declared, require no muted tracks anywhere in the project.",
            ),
            "hasArmedTracks" to mapOf(
                "type" to "boolean", "const" to false,
                "description" to "When declared, require no armed tracks anywhere in the project.",
            ),
        ),
        "minProperties" to 1,
        "additionalProperties" to false,
        "description" to "Optional whole-project clear-only Solo/Mute/Arm invariants. Extra tracks are affected explicitly.",
    )
    val groove = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "enabled" to mapOf("type" to "boolean"),
            "shuffleAmountNormalized" to normalized,
            "shuffleRateNormalized" to normalized,
            "accentAmountNormalized" to normalized,
            "accentRateNormalized" to normalized,
            "accentPhaseNormalized" to normalized,
        ),
        "minProperties" to 1,
        "additionalProperties" to false,
    )
    return mapOf(
        "type" to "object",
        "properties" to mapOf(
            "projectName" to nonBlankName,
            "strictTrackOrder" to mapOf(
                "type" to "boolean",
                "default" to true,
                "description" to "Match tracks by complete observed bank order unless expectedChannelId is supplied.",
            ),
            "requireCompleteTrackInventory" to mapOf(
                "type" to "boolean",
                "default" to true,
                "description" to "Block write suggestions unless the bounded TrackBank proves the full project inventory.",
            ),
            "transport" to transport,
            "automationWrite" to automationWrite,
            "recordingQuantization" to recordingQuantization,
            "cue" to cue,
            "globalTrackStates" to globalTrackStates,
            "groove" to groove,
            "scenes" to mapOf(
                "type" to "array",
                "maxItems" to 128,
                "items" to mapOf(
                    "type" to "object",
                    "properties" to mapOf("key" to key, "name" to nonBlankName) + colorProperties,
                    "required" to listOf("key", "name"),
                    "dependentRequired" to colorDependencies,
                    "additionalProperties" to false,
                ),
            ),
            "tracks" to mapOf("type" to "array", "maxItems" to 64, "items" to track),
            "master" to mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "expectedChannelId" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 1_024),
                    "mixer" to masterMixer,
                    "devices" to mapOf("type" to "array", "maxItems" to 16, "items" to device),
                ) + colorProperties,
                "dependentRequired" to colorDependencies,
                "additionalProperties" to false,
            ),
        ),
        "required" to listOf("projectName"),
        "additionalProperties" to false,
    )
}

private fun songWorkflowExecutionInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "blueprint" to songWorkflowInputSchema(),
        "executionKey" to mapOf(
            "type" to "string",
            "pattern" to "^[A-Za-z0-9][A-Za-z0-9._-]{0,95}$",
            "maxLength" to 96,
            "description" to "Caller-generated idempotency/recovery key. Reusing it never re-executes actions.",
        ),
        "expectedPlanDigest" to mapOf(
            "type" to "string",
            "pattern" to "^[0-9a-fA-F]{64}$",
            "description" to "Exact planDigest from bitwig_plan_song_workflow for this unchanged Blueprint.",
        ),
        "maximumActions" to mapOf(
            "type" to "integer",
            "minimum" to 1,
            "maximum" to 32,
            "default" to 16,
            "description" to "Maximum prefix length. The planner already stops nextActions at the first refresh barrier.",
        ),
        "confirmExecute" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Explicitly confirms execution of the exact planDigest action prefix.",
        ),
        "confirmDestructiveActions" to mapOf(
            "type" to "boolean",
            "description" to "Must be true when the selected prefix contains a destructive action such as replacing Clip notes.",
        ),
    ),
    "required" to listOf("blueprint", "executionKey", "expectedPlanDigest", "confirmExecute"),
    "additionalProperties" to false,
)

private fun songWorkflowRunsInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "runId" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 64),
        "executionKey" to mapOf(
            "type" to "string",
            "pattern" to "^[A-Za-z0-9][A-Za-z0-9._-]{0,95}$",
            "maxLength" to 96,
        ),
        "maximumRuns" to mapOf(
            "type" to "integer",
            "minimum" to 1,
            "maximum" to SongWorkflowRunLedger.MAX_RETURNED_RUNS,
            "default" to 20,
        ),
    ),
    "not" to mapOf("required" to listOf("runId", "executionKey")),
    "additionalProperties" to false,
)

private fun launcherPerformanceCueInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "projectName" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "maxLength" to 256,
            "description" to "Exact projectName from a fresh bitwig_get_project snapshot.",
        ),
        "cueName" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "maxLength" to 256,
            "description" to "Caller-defined descriptive name persisted in the execution ledger.",
        ),
        "expectedTransportPlaying" to mapOf(
            "type" to "boolean",
            "description" to "Optional exact playing-state guard. Must be paired with expectedTransportRecording.",
        ),
        "expectedTransportRecording" to mapOf(
            "type" to "boolean",
            "description" to "Optional exact recording-state guard. Required for Transport actions and must be paired with expectedTransportPlaying.",
        ),
        "expectedTransportPositionBeats" to mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 10_000_000.0,
            "description" to "Optional exact stopped-playhead guard required by transport_set_position.",
        ),
        "expectedMasterRecordingActive" to mapOf(
            "type" to "boolean",
            "description" to "Exact official MasterRecorder active-state guard required by master_recording_start/stop.",
        ),
        "actions" to mapOf(
            "type" to "array",
            "minItems" to 1,
            "maxItems" to LauncherPerformancePlanner.MAX_ACTIONS,
            "items" to launcherPerformanceActionSchema(),
            "description" to "Ordered performance calls. They are preflighted together but executed sequentially.",
        ),
    ),
    "required" to listOf("projectName", "cueName", "actions"),
    "dependentRequired" to mapOf(
        "expectedTransportPlaying" to listOf("expectedTransportRecording"),
        "expectedTransportRecording" to listOf("expectedTransportPlaying"),
        "expectedTransportPositionBeats" to
            listOf("expectedTransportPlaying", "expectedTransportRecording"),
    ),
    "additionalProperties" to false,
)

private fun launcherPerformanceExecutionInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "cue" to launcherPerformanceCueInputSchema(),
        "executionKey" to mapOf(
            "type" to "string",
            "pattern" to "^[A-Za-z0-9][A-Za-z0-9._-]{0,95}$",
            "maxLength" to 96,
            "description" to "Caller-generated recovery key. Reuse returns the ledger record without replaying calls.",
        ),
        "expectedPlanDigest" to mapOf(
            "type" to "string",
            "pattern" to "^[0-9a-fA-F]{64}$",
            "description" to "Exact planDigest from bitwig_plan_launcher_performance_cue.",
        ),
        "confirmExecute" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Explicitly confirms every ordered action in the exact performance cue plan.",
        ),
        "confirmDestructiveActions" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Required when the cue contains transport_record because Arranger content may be created or overwritten.",
        ),
    ),
    "required" to listOf("cue", "executionKey", "expectedPlanDigest", "confirmExecute"),
    "additionalProperties" to false,
)

private fun launcherPerformanceActionSchema(): Map<String, Any> = mapOf(
    "oneOf" to listOf(
        launcherPerformanceSceneLaunchActionSchema(),
        launcherPerformanceClipLaunchActionSchema(),
        launcherPerformanceTrackLastClipActionSchema(),
        launcherPerformanceSceneReleaseActionSchema(),
        launcherPerformanceClipReleaseActionSchema(),
        launcherPerformanceTrackStopActionSchema(),
        launcherPerformanceGlobalStopActionSchema(),
        launcherPerformanceTrackReturnActionSchema(),
        launcherPerformanceGlobalReturnActionSchema(),
        launcherPerformanceTransportPositionActionSchema(),
        launcherPerformanceTransportPlayActionSchema(),
        launcherPerformanceTransportRecordActionSchema(),
        launcherPerformanceTransportStopActionSchema(),
        launcherPerformanceMasterRecordingStartActionSchema(),
        launcherPerformanceMasterRecordingStopActionSchema(),
    ),
)

private fun launcherPerformanceSceneLaunchActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "type" to mapOf("const" to "launch_scene"),
        "sceneIndex" to sceneIndexSchema("Observed SceneBank index."),
        "expectedSceneName" to sceneNameGuardSchema("Exact current Scene name guard; may be empty."),
    ) + launcherLaunchOptionProperties(),
    "required" to listOf("type", "sceneIndex", "expectedSceneName"),
    "allOf" to launcherAlternativeLaunchConstraints(),
    "additionalProperties" to false,
)

private fun launcherPerformanceClipLaunchActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "type" to mapOf("const" to "launch_clip"),
        "trackIndex" to trackIndexSchema("Observed TrackBank index."),
        "expectedChannelId" to channelIdSchema("Exact current Track channelId guard."),
        "sceneIndex" to sceneIndexSchema("Observed Launcher Scene index."),
        "expectedClipName" to sceneNameGuardSchema("Exact current Clip name guard; may be empty."),
    ) + launcherLaunchOptionProperties(),
    "required" to listOf("type", "trackIndex", "expectedChannelId", "sceneIndex", "expectedClipName"),
    "allOf" to launcherAlternativeLaunchConstraints(),
    "additionalProperties" to false,
)

private fun launcherPerformanceTrackLastClipActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "type" to mapOf("const" to "launch_last_track_clip"),
        "trackIndex" to trackIndexSchema("Observed TrackBank index."),
        "expectedChannelId" to channelIdSchema("Exact current Track channelId guard."),
    ) + launcherLaunchOptionProperties(includeAlternative = false),
    "required" to listOf("type", "trackIndex", "expectedChannelId"),
    "additionalProperties" to false,
)

private fun launcherPerformanceSceneReleaseActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "type" to mapOf("const" to "release_scene_launch"),
        "sceneIndex" to sceneIndexSchema("Observed SceneBank index."),
        "expectedSceneName" to sceneNameGuardSchema("Exact current Scene name guard; may be empty."),
        "alternativeSettings" to launcherAlternativeSettingsSchema(
            "Send the documented alternate release event; match the preceding launch mode.",
        ),
    ),
    "required" to listOf("type", "sceneIndex", "expectedSceneName"),
    "additionalProperties" to false,
)

private fun launcherPerformanceClipReleaseActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "type" to mapOf("const" to "release_clip_launch"),
        "trackIndex" to trackIndexSchema("Observed TrackBank index."),
        "expectedChannelId" to channelIdSchema("Exact current Track channelId guard."),
        "sceneIndex" to sceneIndexSchema("Observed Launcher Scene index."),
        "expectedClipName" to sceneNameGuardSchema("Exact current Clip name guard; may be empty."),
        "alternativeSettings" to launcherAlternativeSettingsSchema(
            "Send the documented alternate release event; match the preceding launch mode.",
        ),
    ),
    "required" to listOf("type", "trackIndex", "expectedChannelId", "sceneIndex", "expectedClipName"),
    "additionalProperties" to false,
)

private fun launcherPerformanceTrackStopActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "type" to mapOf("const" to "stop_track_launcher"),
        "trackIndex" to trackIndexSchema("Observed TrackBank index."),
        "expectedChannelId" to channelIdSchema("Exact current Track channelId guard."),
        "alternativeSettings" to launcherAlternativeSettingsSchema(
            "Use Bitwig's documented alternate stop behavior for this track.",
        ),
    ),
    "required" to listOf("type", "trackIndex", "expectedChannelId"),
    "additionalProperties" to false,
)

private fun launcherPerformanceGlobalStopActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "type" to mapOf("const" to "stop_launcher"),
        "alternativeSettings" to launcherAlternativeSettingsSchema(
            "Use Bitwig's documented alternate global Launcher stop behavior.",
        ),
    ),
    "required" to listOf("type"),
    "additionalProperties" to false,
)

private fun launcherPerformanceTrackReturnActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "type" to mapOf("const" to "return_track_to_arrangement"),
        "trackIndex" to trackIndexSchema("Observed TrackBank index."),
        "expectedChannelId" to channelIdSchema("Exact current Track channelId guard."),
    ),
    "required" to listOf("type", "trackIndex", "expectedChannelId"),
    "additionalProperties" to false,
)

private fun launcherPerformanceGlobalReturnActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf("type" to mapOf("const" to "return_all_to_arrangement")),
    "required" to listOf("type"),
    "additionalProperties" to false,
)

private fun launcherPerformanceTransportPlayActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf("type" to mapOf("const" to "transport_play")),
    "required" to listOf("type"),
    "additionalProperties" to false,
)

private fun launcherPerformanceTransportPositionActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "type" to mapOf("const" to "transport_set_position"),
        "positionBeats" to mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 10_000_000.0,
            "description" to "Desired absolute Arranger playhead position in beats before playback or recording starts.",
        ),
    ),
    "required" to listOf("type", "positionBeats"),
    "additionalProperties" to false,
)

private fun launcherPerformanceTransportRecordActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "type" to mapOf("const" to "transport_record"),
        "confirmRecord" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Confirms that official Transport.record() may create or overwrite Arranger content.",
        ),
    ),
    "required" to listOf("type", "confirmRecord"),
    "additionalProperties" to false,
)

private fun launcherPerformanceTransportStopActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf("type" to mapOf("const" to "transport_stop")),
    "required" to listOf("type"),
    "additionalProperties" to false,
)

private fun launcherPerformanceMasterRecordingStartActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "type" to mapOf("const" to "master_recording_start"),
        "confirmStart" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Confirms starting a new real-time Project Master capture.",
        ),
    ),
    "required" to listOf("type", "confirmStart"),
    "additionalProperties" to false,
)

private fun launcherPerformanceMasterRecordingStopActionSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "type" to mapOf("const" to "master_recording_stop"),
        "expectedMinimumDurationMilliseconds" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to Int.MAX_VALUE,
            "description" to "Reject finalization until the official Master Recording duration reaches this minimum.",
        ),
        "confirmStop" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Confirms stopping and finalizing the current Project Master capture.",
        ),
    ),
    "required" to listOf("type", "expectedMinimumDurationMilliseconds", "confirmStop"),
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

private fun createTrackInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "type" to mapOf(
            "type" to "string",
            "enum" to listOf("audio", "instrument", "effect"),
            "description" to "Track kind to create.",
        ),
        "position" to mapOf(
            "type" to "integer",
            "minimum" to -1,
            "maximum" to 10_000,
            "default" to -1,
            "description" to "Main/effect track-list insertion position; -1 appends. Bitwig may pin the final position.",
        ),
    ),
    "required" to listOf("type"),
    "additionalProperties" to false,
)

private fun pluginCatalogListInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "query" to mapOf(
            "type" to "string",
            "maxLength" to 256,
            "description" to "Optional case-insensitive search over alias, name, vendor, category, notes, and ID.",
        ),
        "provider" to mapOf(
            "type" to "string",
            "enum" to listOf("bitwig", "vst2", "vst3", "clap"),
        ),
    ),
    "additionalProperties" to false,
)

private fun pluginCatalogUpsertInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "alias" to catalogAliasSchema(),
        "provider" to mapOf("type" to "string", "enum" to listOf("bitwig", "vst2", "vst3", "clap")),
        "deviceId" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "maxLength" to 512,
            "description" to "Official insertion ID: Bitwig UUID, VST2 decimal/0x ID, VST3 class ID, or CLAP ID.",
        ),
        "displayName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
        "vendor" to mapOf("type" to "string", "maxLength" to 256),
        "category" to mapOf("type" to "string", "maxLength" to 256),
        "notes" to mapOf("type" to "string", "maxLength" to 2_048),
        "confirmInstalled" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true: the caller confirms this exact provider/deviceId is installed.",
        ),
    ),
    "required" to listOf("alias", "provider", "deviceId", "displayName", "confirmInstalled"),
    "additionalProperties" to false,
)

private fun pluginCatalogRemoveInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "alias" to catalogAliasSchema(),
        "expectedProvider" to mapOf(
            "type" to "string",
            "enum" to listOf("bitwig", "vst2", "vst3", "clap"),
        ),
        "expectedDeviceId" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 512),
        "confirmRemove" to mapOf("type" to "boolean", "const" to true),
    ),
    "required" to listOf("alias", "expectedProvider", "expectedDeviceId", "confirmRemove"),
    "additionalProperties" to false,
)

private fun parameterSemanticCatalogListInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "query" to mapOf(
            "type" to "string",
            "maxLength" to 256,
            "description" to "Optional case-insensitive search over aliases, device/parameter identity, role, unit, and notes.",
        ),
        "pluginCatalogAlias" to catalogAliasSchema(),
        "valueKind" to mapOf("type" to "string", "enum" to ParameterSemanticCatalog.VALUE_KINDS),
    ),
    "additionalProperties" to false,
)

private fun parameterSemanticCatalogUpsertInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "alias" to parameterSemanticAliasSchema(),
        "pluginCatalogAlias" to catalogAliasSchema(),
        "expectedDeviceName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
        "parameterIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 1_000_000),
        "parameterId" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 1_024),
        "parameterName" to mapOf(
            "type" to "string",
            "maxLength" to 256,
            "description" to "Exact official name; may be empty if the direct-parameter callback reports no name.",
        ),
        "semanticRole" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "maxLength" to 128,
            "description" to "User-confirmed purpose such as filter.cutoff or oscillator.detune.",
        ),
        "valueKind" to mapOf("type" to "string", "enum" to ParameterSemanticCatalog.VALUE_KINDS),
        "unit" to mapOf("type" to "string", "maxLength" to 64),
        "minimumNormalized" to mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 1.0,
            "default" to 0.0,
            "description" to "User-confirmed lower bound enforced when writing through this semantic alias.",
        ),
        "maximumNormalized" to mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 1.0,
            "default" to 1.0,
            "description" to "User-confirmed upper bound enforced when writing through this semantic alias.",
        ),
        "defaultNormalized" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 1.0),
        "description" to mapOf("type" to "string", "maxLength" to 2_048),
        "notes" to mapOf("type" to "string", "maxLength" to 2_048),
        "confirmObserved" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true: the exact device/index/ID/name came from a fresh focused snapshot.",
        ),
    ),
    "required" to listOf(
        "alias", "pluginCatalogAlias", "expectedDeviceName", "parameterIndex", "parameterId",
        "parameterName", "semanticRole", "valueKind", "confirmObserved",
    ),
    "additionalProperties" to false,
)

private fun parameterSemanticCatalogRemoveInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "alias" to parameterSemanticAliasSchema(),
        "expectedPluginCatalogAlias" to catalogAliasSchema(),
        "expectedParameterId" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 1_024),
        "confirmRemove" to mapOf("type" to "boolean", "const" to true),
    ),
    "required" to listOf("alias", "expectedPluginCatalogAlias", "expectedParameterId", "confirmRemove"),
    "additionalProperties" to false,
)

private fun parameterSemanticAliasSchema(): Map<String, Any> = mapOf(
    "type" to "string",
    "pattern" to "^[A-Za-z0-9][A-Za-z0-9._-]{0,95}$",
    "maxLength" to 96,
    "description" to "Case-insensitive persistent parameter semantic alias.",
)

private fun directParameterIdentityProperties(): Map<String, Any> = mapOf(
    "parameterIndex" to mapOf(
        "type" to "integer",
        "minimum" to 0,
        "maximum" to 1_000_000,
        "description" to "Exact global direct-parameter index from the focused snapshot.",
    ),
    "expectedParameterId" to mapOf(
        "type" to "string",
        "minLength" to 1,
        "maxLength" to 1_024,
        "description" to "Exact official direct-parameter ID from the focused snapshot.",
    ),
    "expectedParameterName" to mapOf(
        "type" to "string",
        "maxLength" to 256,
        "description" to "Exact direct-parameter name; may be empty.",
    ),
    "parameterSemanticAlias" to parameterSemanticAliasSchema(),
)

private fun directParameterIdentityConstraint(): List<Map<String, Any>> = listOf(
    mapOf(
        "required" to listOf("parameterIndex", "expectedParameterId", "expectedParameterName"),
        "not" to mapOf("required" to listOf("parameterSemanticAlias")),
    ),
    mapOf(
        "required" to listOf("parameterSemanticAlias"),
        "not" to mapOf(
            "anyOf" to listOf(
                mapOf("required" to listOf("parameterIndex")),
                mapOf("required" to listOf("expectedParameterId")),
                mapOf("required" to listOf("expectedParameterName")),
            ),
        ),
    ),
)

private fun catalogAliasSchema(): Map<String, Any> = mapOf(
    "type" to "string",
    "pattern" to "^[A-Za-z0-9][A-Za-z0-9._-]{0,63}$",
    "maxLength" to 64,
    "description" to "Case-insensitive persistent plugin catalog alias.",
)

private fun catalogDeviceIdentityProperties(): Map<String, Any> = mapOf(
    "provider" to mapOf("type" to "string", "enum" to listOf("bitwig", "vst2", "vst3", "clap")),
    "deviceId" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 512),
    "catalogAlias" to catalogAliasSchema(),
)

private fun catalogDeviceIdentityConstraint(): List<Map<String, Any>> = listOf(
    mapOf(
        "required" to listOf("provider", "deviceId"),
        "not" to mapOf("required" to listOf("catalogAlias")),
    ),
    mapOf(
        "required" to listOf("catalogAlias"),
        "not" to mapOf(
            "anyOf" to listOf(
                mapOf("required" to listOf("provider")),
                mapOf("required" to listOf("deviceId")),
            ),
        ),
    ),
)

private fun renameTrackInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "name" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "maxLength" to 256,
            "description" to "New non-blank track name.",
        ),
    ),
    "required" to listOf("trackIndex", "expectedChannelId", "name"),
    "additionalProperties" to false,
)

private fun moveTrackInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "sourceTrackIndex" to trackIndexSchema("Observed source track bank index."),
        "expectedSourceChannelId" to channelIdSchema("Stable source channelId guard."),
        "destinationTrackIndex" to trackIndexSchema("Observed destination track bank index."),
        "expectedDestinationChannelId" to channelIdSchema("Stable destination channelId guard."),
        "placement" to mapOf(
            "type" to "string",
            "enum" to listOf("before", "after"),
        ),
    ),
    "required" to listOf(
        "sourceTrackIndex", "expectedSourceChannelId", "destinationTrackIndex",
        "expectedDestinationChannelId", "placement",
    ),
    "additionalProperties" to false,
)

private fun trackBatchMoveInputSchema(confirmRequired: Boolean): Map<String, Any> {
    val guardedTrackSchema = guardedTrackMoveItemSchema()
    val properties = mutableMapOf<String, Any>()
    properties.putAll(completeTrackInventoryGuardSchemaProperties())
    properties.putAll(mapOf(
        "sources" to mapOf(
            "type" to "array",
            "items" to guardedTrackSchema,
            "minItems" to 1,
            "maxItems" to 63,
            "description" to "Tracks to move, listed once each in strictly ascending observed bank order.",
        ),
        "destination" to guardedTrackSchema,
        "placement" to mapOf(
            "type" to "string",
            "enum" to listOf("before", "after"),
        ),
    ))
    val required = mutableListOf(
        "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
        "sources", "destination", "placement",
    )
    if (confirmRequired) {
        properties["confirmMove"] = mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must explicitly be true for the write tool.",
        )
        required += "confirmMove"
    }
    return mapOf(
        "type" to "object",
        "properties" to properties,
        "required" to required,
        "additionalProperties" to false,
    )
}

private fun trackBatchCopyInputSchema(confirmRequired: Boolean): Map<String, Any> {
    val guardedTrackSchema = guardedTrackMoveItemSchema()
    val properties = mutableMapOf<String, Any>()
    properties.putAll(completeTrackInventoryGuardSchemaProperties())
    properties.putAll(mapOf(
        "sources" to mapOf(
            "type" to "array",
            "items" to guardedTrackSchema,
            "minItems" to 1,
            "maxItems" to 63,
            "description" to "Distinct source roots in strictly ascending observed bank order; do not include both a Group and its descendant.",
        ),
        "destination" to guardedTrackSchema + mapOf(
            "description" to "Distinct exact insertion anchor; it must not be a source or a descendant of a source Group.",
        ),
        "placement" to mapOf(
            "type" to "string",
            "enum" to listOf("before", "after"),
        ),
    ))
    val required = mutableListOf(
        "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
        "sources", "destination", "placement",
    )
    if (confirmRequired) {
        properties["confirmCopy"] = mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must explicitly be true because repeated calls create additional copies.",
        )
        required += "confirmCopy"
    }
    return mapOf(
        "type" to "object",
        "properties" to properties,
        "required" to required,
        "additionalProperties" to false,
    )
}

private fun trackGroupingInputSchema(confirmRequired: Boolean): Map<String, Any> {
    val guardedTrackSchema = guardedTrackMoveItemSchema()
    val properties = mutableMapOf<String, Any>()
    properties.putAll(completeTrackInventoryGuardSchemaProperties())
    properties.putAll(mapOf(
        "sources" to mapOf(
            "type" to "array",
            "items" to guardedTrackSchema,
            "minItems" to 1,
            "maxItems" to 63,
            "description" to "Tracks to place at the requested group location in ascending observed order.",
        ),
        "targetGroup" to guardedTrackSchema,
        "targetChild" to guardedTrackSchema + mapOf(
            "description" to "Exact non-source direct child anchor, required for before/after and forbidden for start/end.",
        ),
        "groupPlacement" to mapOf(
            "type" to "string",
            "enum" to listOf("start", "end", "before", "after"),
            "description" to "Requested location among the target group's direct children.",
        ),
    ))
    val required = mutableListOf(
        "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
        "sources", "targetGroup", "groupPlacement",
    )
    if (confirmRequired) {
        properties["confirmMove"] = mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true before submitting the derived official batch move.",
        )
        required += "confirmMove"
    }
    return mapOf(
        "type" to "object",
        "properties" to properties,
        "required" to required,
        "allOf" to listOf(
            mapOf(
                "if" to mapOf(
                    "properties" to mapOf(
                        "groupPlacement" to mapOf("enum" to listOf("before", "after")),
                    ),
                    "required" to listOf("groupPlacement"),
                ),
                "then" to mapOf("required" to listOf("targetChild")),
            ),
            mapOf(
                "if" to mapOf(
                    "properties" to mapOf(
                        "groupPlacement" to mapOf("enum" to listOf("start", "end")),
                    ),
                    "required" to listOf("groupPlacement"),
                ),
                "then" to mapOf("not" to mapOf("required" to listOf("targetChild"))),
            ),
        ),
        "additionalProperties" to false,
    )
}

private fun trackTopLevelMoveInputSchema(confirmRequired: Boolean): Map<String, Any> {
    val guardedTrackSchema = guardedTrackMoveItemSchema()
    val properties = mutableMapOf<String, Any>()
    properties.putAll(completeTrackInventoryGuardSchemaProperties())
    properties.putAll(mapOf(
        "sources" to mapOf(
            "type" to "array",
            "items" to guardedTrackSchema,
            "minItems" to 1,
            "maxItems" to 63,
            "description" to "Tracks to move or position at project top level in ascending observed order.",
        ),
        "targetTrack" to guardedTrackSchema + mapOf(
            "description" to "Exact non-source top-level anchor, required for before/after and forbidden for start/end.",
        ),
        "topLevelPlacement" to mapOf(
            "type" to "string",
            "enum" to listOf("start", "end", "before", "after"),
            "description" to "Requested location among top-level project tracks.",
        ),
    ))
    val required = mutableListOf(
        "expectedProjectName", "expectedTotalTrackCount", "expectedTrackOrder",
        "sources", "topLevelPlacement",
    )
    if (confirmRequired) {
        properties["confirmMove"] = mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true before submitting the derived official top-level move.",
        )
        required += "confirmMove"
    }
    return mapOf(
        "type" to "object",
        "properties" to properties,
        "required" to required,
        "allOf" to listOf(
            mapOf(
                "if" to mapOf(
                    "properties" to mapOf(
                        "topLevelPlacement" to mapOf("enum" to listOf("before", "after")),
                    ),
                    "required" to listOf("topLevelPlacement"),
                ),
                "then" to mapOf("required" to listOf("targetTrack")),
            ),
            mapOf(
                "if" to mapOf(
                    "properties" to mapOf(
                        "topLevelPlacement" to mapOf("enum" to listOf("start", "end")),
                    ),
                    "required" to listOf("topLevelPlacement"),
                ),
                "then" to mapOf("not" to mapOf("required" to listOf("targetTrack"))),
            ),
        ),
        "additionalProperties" to false,
    )
}

private fun guardedTrackMoveItemSchema(): Map<String, Any> = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "trackIndex" to trackIndexSchema("Observed bank index from a fresh complete project snapshot."),
            "expectedChannelId" to channelIdSchema("Exact stable channelId guard."),
            "expectedTrackName" to mapOf(
                "type" to "string",
                "maxLength" to 256,
                "description" to "Exact track name guard from the same project snapshot.",
            ),
            "expectedParentChannelId" to mapOf(
                "anyOf" to listOf(
                    channelIdSchema("Exact direct parent group channelId."),
                    mapOf("type" to "null"),
                ),
                "description" to "Exact direct parent group channelId, or null for a top-level track.",
            ),
        ),
        "required" to listOf(
            "trackIndex", "expectedChannelId", "expectedTrackName", "expectedParentChannelId",
        ),
        "additionalProperties" to false,
    )

private fun completeTrackInventoryGuardSchemaProperties(): Map<String, Any> = mapOf(
        "expectedProjectName" to mapOf(
            "type" to "string",
            "maxLength" to 256,
            "description" to "Exact projectName from the same complete bitwig_get_project snapshot.",
        ),
        "expectedTotalTrackCount" to mapOf(
            "type" to "integer",
            "minimum" to 2,
            "maximum" to 64,
            "description" to "Exact totalTrackCount; batch moves are refused above the fixed 64-track bank capacity.",
        ),
        "expectedTrackOrder" to mapOf(
            "type" to "array",
            "items" to channelIdSchema("channelId in exact observed bank order."),
            "minItems" to 2,
            "maxItems" to 64,
            "uniqueItems" to true,
            "description" to "Complete ordered channelId list from the same project snapshot.",
        ),
    )

private fun deleteTrackInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "expectedTrackName" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "maxLength" to 256,
            "description" to "Exact track name guard from the latest snapshot.",
        ),
        "confirmDelete" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must explicitly be true.",
        ),
    ),
    "required" to listOf("trackIndex", "expectedChannelId", "expectedTrackName", "confirmDelete"),
    "additionalProperties" to false,
)

private fun createScenesInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "count" to mapOf(
            "type" to "integer",
            "minimum" to 1,
            "maximum" to 64,
            "default" to 1,
            "description" to "Number of empty scenes to append.",
        ),
    ),
    "additionalProperties" to false,
)

private fun createSceneFromPlayingClipsInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "expectedTotalSceneCount" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "description" to "Exact totalSceneCount from a fresh bitwig_get_project snapshot.",
        ),
        "confirmCreate" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Explicit confirmation that one new Scene will be created.",
        ),
    ),
    "required" to listOf("expectedTotalSceneCount", "confirmCreate"),
    "additionalProperties" to false,
)

private fun sceneTargetInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to sceneTargetProperties(),
    "required" to listOf("sceneIndex", "expectedName"),
    "additionalProperties" to false,
)

private fun launcherSceneLaunchInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to sceneTargetProperties() + launcherLaunchOptionProperties(),
    "required" to listOf("sceneIndex", "expectedName"),
    "allOf" to launcherAlternativeLaunchConstraints(),
    "additionalProperties" to false,
)

private fun launcherSceneReleaseInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to sceneTargetProperties() + mapOf(
        "alternativeSettings" to launcherAlternativeSettingsSchema(
            "Use Bitwig's documented alternate pad-release behavior. Match this to the preceding launch.",
        ),
    ),
    "required" to listOf("sceneIndex", "expectedName"),
    "additionalProperties" to false,
)

private fun renameSceneInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to sceneTargetProperties() + mapOf(
        "name" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "maxLength" to 256,
            "description" to "New non-blank scene name.",
        ),
    ),
    "required" to listOf("sceneIndex", "expectedName", "name"),
    "additionalProperties" to false,
)

private fun sceneColorInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to sceneTargetProperties() + rgbColorProperties(),
    "required" to listOf("sceneIndex", "expectedName", "red", "green", "blue"),
    "additionalProperties" to false,
)

private fun sceneBatchTransferInputSchema(confirmField: String? = null): Map<String, Any> {
    val sceneFingerprintSchema = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "sceneIndex" to sceneIndexSchema("Zero-based Scene position in the complete bank."),
            "name" to sceneNameGuardSchema("Exact current Scene name; may be empty or duplicated."),
            "clipCount" to mapOf("type" to "integer", "minimum" to 0),
            "colorRed" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 1.0),
            "colorGreen" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 1.0),
            "colorBlue" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 1.0),
        ),
        "required" to listOf("sceneIndex", "name", "clipCount", "colorRed", "colorGreen", "colorBlue"),
        "additionalProperties" to false,
    )
    val properties = mutableMapOf<String, Any>(
        "expectedProjectName" to mapOf("type" to "string", "maxLength" to 256),
        "expectedTotalSceneCount" to mapOf(
            "type" to "integer",
            "minimum" to 2,
            "maximum" to 128,
        ),
        "expectedSceneOrder" to mapOf(
            "type" to "array",
            "items" to sceneFingerprintSchema,
            "minItems" to 2,
            "maxItems" to 128,
            "description" to "Complete ordered fingerprints copied from fresh bitwig_get_project.scenes.",
        ),
        "sourceSceneIndices" to mapOf(
            "type" to "array",
            "items" to sceneIndexSchema("Source Scene index."),
            "minItems" to 1,
            "maxItems" to 127,
            "uniqueItems" to true,
            "description" to "Strictly ascending Scene indices to transfer.",
        ),
        "destinationSceneIndex" to sceneIndexSchema("Distinct exact insertion anchor index."),
        "placement" to mapOf("type" to "string", "enum" to listOf("before", "after")),
    )
    val required = mutableListOf(
        "expectedProjectName", "expectedTotalSceneCount", "expectedSceneOrder",
        "sourceSceneIndices", "destinationSceneIndex", "placement",
    )
    if (confirmField != null) {
        properties[confirmField] = mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must explicitly be true for the write tool.",
        )
        required += confirmField
    }
    return mapOf(
        "type" to "object",
        "properties" to properties,
        "required" to required,
        "additionalProperties" to false,
    )
}

private fun moveSceneInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "sourceSceneIndex" to sceneIndexSchema("Observed source scene bank index."),
        "expectedSourceName" to sceneNameGuardSchema("Exact source scene name guard."),
        "destinationSceneIndex" to sceneIndexSchema("Observed destination scene bank index."),
        "expectedDestinationName" to sceneNameGuardSchema("Exact destination scene name guard."),
        "placement" to mapOf(
            "type" to "string",
            "enum" to listOf("before", "after"),
        ),
    ),
    "required" to listOf(
        "sourceSceneIndex", "expectedSourceName", "destinationSceneIndex",
        "expectedDestinationName", "placement",
    ),
    "additionalProperties" to false,
)

private fun deleteSceneInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to sceneTargetProperties() + mapOf(
        "confirmDelete" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must explicitly be true because every clip in the scene will be deleted.",
        ),
    ),
    "required" to listOf("sceneIndex", "expectedName", "confirmDelete"),
    "additionalProperties" to false,
)

private fun createCueMarkerInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "expectedPositionBeats" to cueMarkerPositionSchema(
            "Exact stopped transport position from bitwig_get_transport.",
        ),
    ),
    "required" to listOf("expectedPositionBeats"),
    "additionalProperties" to false,
)

private fun renameCueMarkerInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to cueMarkerAddressProperties() + mapOf(
        "name" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
    ),
    "required" to listOf("markerIndex", "expectedName", "expectedPositionBeats", "name"),
    "additionalProperties" to false,
)

private fun moveCueMarkerInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to cueMarkerAddressProperties() + mapOf(
        "positionBeats" to cueMarkerPositionSchema("New absolute Cue Marker position in beats."),
    ),
    "required" to listOf("markerIndex", "expectedName", "expectedPositionBeats", "positionBeats"),
    "additionalProperties" to false,
)

private fun launchCueMarkerInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to cueMarkerAddressProperties() + mapOf(
        "quantized" to mapOf("type" to "boolean", "default" to false),
    ),
    "required" to listOf("markerIndex", "expectedName", "expectedPositionBeats"),
    "additionalProperties" to false,
)

private fun deleteCueMarkerInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to cueMarkerAddressProperties() + mapOf(
        "confirmDelete" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must explicitly be true.",
        ),
    ),
    "required" to listOf("markerIndex", "expectedName", "expectedPositionBeats", "confirmDelete"),
    "additionalProperties" to false,
)

private fun cueMarkerAddressProperties(): Map<String, Any> = mapOf(
    "markerIndex" to mapOf(
        "type" to "integer",
        "minimum" to 0,
        "maximum" to 255,
        "description" to "observedBankIndex from bitwig_get_project.cueMarkers.",
    ),
    "expectedName" to mapOf(
        "type" to "string",
        "maxLength" to 256,
        "description" to "Exact current Cue Marker name guard; may be empty.",
    ),
    "expectedPositionBeats" to cueMarkerPositionSchema(
        "Exact current Cue Marker position guard from bitwig_get_project.",
    ),
)

private fun cueMarkerPositionSchema(description: String): Map<String, Any> = mapOf(
    "type" to "number",
    "minimum" to 0.0,
    "maximum" to 10_000_000.0,
    "description" to description,
)

private fun launcherClipAddressInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "sceneIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 127,
            "description" to "Observed Launcher scene index containing the clip.",
        ),
        "expectedClipName" to sceneNameGuardSchema(
            "Optional exact current Clip name guard. High-level performance cues always provide it.",
        ),
    ) + launcherLaunchOptionProperties(),
    "required" to listOf("trackIndex", "expectedChannelId", "sceneIndex"),
    "allOf" to launcherAlternativeLaunchConstraints(),
    "additionalProperties" to false,
)

private fun trackLastLauncherClipInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + launcherLaunchOptionProperties(includeAlternative = false),
    "required" to listOf("trackIndex", "expectedChannelId"),
    "additionalProperties" to false,
)

private fun launcherLaunchOptionProperties(includeAlternative: Boolean = true): Map<String, Any> = mapOf(
    "quantization" to mapOf(
        "type" to "string",
        "enum" to listOf("default", "none", "8", "4", "2", "1", "1/2", "1/4", "1/8", "1/16"),
        "description" to "Optional one-shot launch quantization; omit both options to use the legacy plain launch call.",
    ),
    "launchMode" to mapOf(
        "type" to "string",
        "enum" to listOf(
            "default", "from_start", "continue_or_from_start", "continue_or_synced", "synced",
        ),
        "description" to "Optional one-shot official Launcher mode.",
    ),
) + if (includeAlternative) {
    mapOf(
        "alternativeSettings" to launcherAlternativeSettingsSchema(
            "Use Bitwig's documented alternate launch behavior. Mutually exclusive with quantization/launchMode.",
        ),
    )
} else {
    emptyMap()
}

private fun launcherAlternativeSettingsSchema(description: String): Map<String, Any> = mapOf(
    "type" to "boolean",
    "default" to false,
    "description" to description,
)

private fun launcherAlternativeLaunchConstraints(): List<Map<String, Any>> = listOf(
    mapOf(
        "if" to mapOf(
            "properties" to mapOf("alternativeSettings" to mapOf("const" to true)),
            "required" to listOf("alternativeSettings"),
        ),
        "then" to mapOf(
            "not" to mapOf(
                "anyOf" to listOf(
                    mapOf("required" to listOf("quantization")),
                    mapOf("required" to listOf("launchMode")),
                ),
            ),
        ),
    ),
)

private fun launcherClipReleaseInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "sceneIndex" to sceneIndexSchema("Exact Launcher scene index containing the clip."),
        "expectedClipName" to sceneNameGuardSchema(
            "Exact current clip name guard from bitwig_get_project; may be empty.",
        ),
        "alternativeSettings" to launcherAlternativeSettingsSchema(
            "Use Bitwig's documented alternate pad-release behavior. Match this to the preceding launch.",
        ),
    ),
    "required" to listOf("trackIndex", "expectedChannelId", "sceneIndex", "expectedClipName"),
    "additionalProperties" to false,
)

private fun trackLauncherStopInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "alternativeSettings" to launcherAlternativeSettingsSchema(
            "Use Bitwig's documented alternate stop behavior for this track.",
        ),
    ),
    "required" to listOf("trackIndex", "expectedChannelId"),
    "additionalProperties" to false,
)

private fun launcherStopInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "alternativeSettings" to launcherAlternativeSettingsSchema(
            "Use Bitwig's documented alternate stop behavior for all Launcher tracks.",
        ),
    ),
    "additionalProperties" to false,
)

private fun recordLauncherClipInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "sceneIndex" to sceneIndexSchema("Exact empty Launcher scene slot to record into."),
        "expectedSceneName" to sceneNameGuardSchema("Exact scene name guard; may be empty."),
        "confirmRecord" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true because recording creates project content.",
        ),
    ),
    "required" to listOf(
        "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "confirmRecord",
    ),
    "additionalProperties" to false,
)

private fun launcherSlotTargetInputSchema(requireContent: Boolean): Map<String, Any> {
    val properties = trackAddressProperties() + mapOf(
        "sceneIndex" to sceneIndexSchema("Exact observed Launcher Scene bank index."),
        "expectedSceneName" to sceneNameGuardSchema("Exact current Scene name guard; may be empty."),
        "expectedHasContent" to if (requireContent) {
            mapOf(
                "type" to "boolean",
                "const" to true,
                "description" to "Must be true because only occupied slots have editor content.",
            )
        } else {
            mapOf(
                "type" to "boolean",
                "description" to "Exact current slot content state from the latest project snapshot.",
            )
        },
        "expectedClipName" to sceneNameGuardSchema(
            "Exact current Clip name; required only when expectedHasContent is true.",
        ),
    )
    val required = mutableListOf(
        "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedHasContent",
    )
    if (requireContent) required += "expectedClipName"
    return mapOf(
        "type" to "object",
        "properties" to properties,
        "required" to required,
        "additionalProperties" to false,
    ) + if (requireContent) {
        emptyMap()
    } else {
        mapOf(
            "allOf" to listOf(
                mapOf(
                    "if" to mapOf(
                        "properties" to mapOf("expectedHasContent" to mapOf("const" to true)),
                        "required" to listOf("expectedHasContent"),
                    ),
                    "then" to mapOf("required" to listOf("expectedClipName")),
                    "else" to mapOf("not" to mapOf("required" to listOf("expectedClipName"))),
                ),
            ),
        )
    }
}

private fun launcherClipAtOrAfterInputSchema(record: Boolean): Map<String, Any> {
    val actionConfirmation = if (record) "confirmRecord" else "confirmCreate"
    val properties = trackAddressProperties() + mapOf(
        "absoluteSlotIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 4_095,
            "description" to "Absolute Track slot index, unrelated to the current SceneBank window.",
        ),
        "expectedTotalSceneCount" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "description" to "Exact totalSceneCount guard from the latest project snapshot.",
        ),
        actionConfirmation to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to if (record) {
                "Must explicitly confirm recording and project-content creation."
            } else {
                "Must explicitly confirm Clip creation."
            },
        ),
        "confirmAtOrAfter" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Confirms that Bitwig may choose any free slot at or after the requested index.",
        ),
        "confirmMayCreateScene" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Confirms that Bitwig may append a Scene when necessary.",
        ),
    ) + if (record) {
        emptyMap()
    } else {
        mapOf(
            "lengthInBeats" to mapOf(
                "type" to "integer",
                "minimum" to 1,
                "maximum" to 1_024,
                "description" to "Optional exact Clip length; omit to use Bitwig's default Clip length.",
            ),
        )
    }
    return mapOf(
        "type" to "object",
        "properties" to properties,
        "required" to listOf(
            "trackIndex", "expectedChannelId", "absoluteSlotIndex", "expectedTotalSceneCount",
            actionConfirmation, "confirmAtOrAfter", "confirmMayCreateScene",
        ),
        "additionalProperties" to false,
    )
}

private fun launcherAbsoluteSlotSelectInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "absoluteSlotIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 4_095,
            "description" to "Absolute Track slot index, unrelated to the current SceneBank window; must address an existing Scene.",
        ),
        "expectedTotalSceneCount" to mapOf(
            "type" to "integer",
            "minimum" to 1,
            "description" to "Exact totalSceneCount guard from the latest project snapshot.",
        ),
        "expectedSceneName" to sceneNameGuardSchema(
            "Required exact Scene name when the requested absolute position is in the observed Scene window; omit when unobserved.",
        ),
        "confirmUnobservedScene" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Required only when the existing Scene is outside the observed Scene window.",
        ),
    ),
    "required" to listOf(
        "trackIndex", "expectedChannelId", "absoluteSlotIndex", "expectedTotalSceneCount",
    ),
    "additionalProperties" to false,
)

private fun launcherClipDuplicateUnspecifiedInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "sceneIndex" to sceneIndexSchema("Exact observed source Launcher Scene bank index."),
        "expectedSceneName" to sceneNameGuardSchema("Exact current source Scene name; may be empty."),
        "expectedClipName" to sceneNameGuardSchema("Exact current source Clip name; may be empty."),
        "expectedTotalSceneCount" to mapOf(
            "type" to "integer",
            "minimum" to 1,
            "description" to "Exact totalSceneCount guard from the latest project snapshot.",
        ),
        "confirmDuplicate" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Explicitly confirms project-content duplication.",
        ),
        "confirmUnspecifiedDestination" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Confirms that official API 25 neither documents nor returns the duplicate destination.",
        ),
    ),
    "required" to listOf(
        "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
        "expectedTotalSceneCount", "confirmDuplicate", "confirmUnspecifiedDestination",
    ),
    "additionalProperties" to false,
)

private fun trackAddressInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties(),
    "required" to listOf("trackIndex", "expectedChannelId"),
    "additionalProperties" to false,
)

private fun trackAddressProperties(): Map<String, Any> = mapOf(
    "trackIndex" to trackIndexSchema("Observed bank index returned by bitwig_get_project."),
    "expectedChannelId" to channelIdSchema(
        "Required stable channelId guard from the latest project snapshot.",
    ),
)

private fun launcherClipTransferInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "sourceTrackIndex" to trackIndexSchema("Source observed track bank index."),
        "expectedSourceChannelId" to channelIdSchema("Exact source channelId guard."),
        "sourceSceneIndex" to sceneIndexSchema("Source Launcher scene index."),
        "expectedSourceSceneName" to sceneNameGuardSchema("Exact source scene name; may be empty."),
        "expectedSourceClipName" to sceneNameGuardSchema("Exact source clip name; may be empty."),
        "destinationTrackIndex" to trackIndexSchema("Destination observed track bank index."),
        "expectedDestinationChannelId" to channelIdSchema("Exact destination channelId guard."),
        "destinationSceneIndex" to sceneIndexSchema("Destination Launcher scene index."),
        "expectedDestinationSceneName" to sceneNameGuardSchema("Exact destination scene name; may be empty."),
    ),
    "required" to listOf(
        "sourceTrackIndex", "expectedSourceChannelId", "sourceSceneIndex", "expectedSourceSceneName",
        "expectedSourceClipName", "destinationTrackIndex", "expectedDestinationChannelId",
        "destinationSceneIndex", "expectedDestinationSceneName",
    ),
    "additionalProperties" to false,
)

private fun deleteLauncherClipInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "sceneIndex" to sceneIndexSchema("Launcher scene index."),
        "expectedSceneName" to sceneNameGuardSchema("Exact scene name guard; may be empty."),
        "expectedClipName" to sceneNameGuardSchema("Exact clip name guard; may be empty."),
        "confirmDelete" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true because the clip content will be deleted.",
        ),
    ),
    "required" to listOf(
        "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
        "confirmDelete",
    ),
    "additionalProperties" to false,
)

private fun launcherClipColorInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "sceneIndex" to sceneIndexSchema("Exact Launcher scene index containing the clip."),
        "expectedSceneName" to sceneNameGuardSchema("Exact scene name guard; may be empty."),
        "expectedClipName" to sceneNameGuardSchema("Exact clip name guard; may be empty."),
    ) + rgbColorProperties(),
    "required" to listOf(
        "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
        "red", "green", "blue",
    ),
    "additionalProperties" to false,
)

private fun trackIndexSchema(description: String): Map<String, Any> = mapOf(
    "type" to "integer",
    "minimum" to 0,
    "maximum" to 63,
    "description" to description,
)

private fun channelIdSchema(description: String): Map<String, Any> = mapOf(
    "type" to "string",
    "minLength" to 1,
    "description" to description,
)

private fun sceneTargetProperties(): Map<String, Any> = mapOf(
    "sceneIndex" to sceneIndexSchema("Observed scene bank index returned by bitwig_get_project."),
    "expectedName" to sceneNameGuardSchema("Exact scene name from the latest snapshot; may be empty."),
)

private fun sceneIndexSchema(description: String): Map<String, Any> = mapOf(
    "type" to "integer",
    "minimum" to 0,
    "maximum" to 127,
    "description" to description,
)

private fun sceneNameGuardSchema(description: String): Map<String, Any> = mapOf(
    "type" to "string",
    "maxLength" to 256,
    "description" to description,
)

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
        "expectedChannelId" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "description" to "Recommended stable channelId guard from the latest project snapshot.",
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

private fun trackMixerInputSchema(): Map<String, Any> {
    val normalizedValueSchema = { description: String ->
        mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 1.0,
            "description" to description,
        )
    }
    val mixerFields = listOf(
        "volumeNormalized", "panNormalized", "muted", "soloed", "activated", "armed",
    )
    return mapOf(
        "type" to "object",
        "properties" to mapOf(
            "trackIndex" to mapOf(
                "type" to "integer",
                "minimum" to 0,
                "maximum" to 63,
                "description" to "Observed bank index returned by bitwig_get_project.",
            ),
            "expectedChannelId" to mapOf(
                "type" to "string",
                "minLength" to 1,
                "description" to "Recommended stable channelId guard from the latest project snapshot.",
            ),
            "volumeNormalized" to normalizedValueSchema("Normalized track volume from 0.0 to 1.0."),
            "panNormalized" to normalizedValueSchema("Normalized track pan from 0.0 to 1.0; 0.5 is center."),
            "muted" to mapOf("type" to "boolean"),
            "soloed" to mapOf("type" to "boolean"),
            "activated" to mapOf("type" to "boolean"),
            "armed" to mapOf("type" to "boolean"),
        ),
        "required" to listOf("trackIndex"),
        "anyOf" to mixerFields.map { mapOf("required" to listOf(it)) },
        "additionalProperties" to false,
    )
}

private fun trackNoteAuditionInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "durationMilliseconds" to mapOf(
            "type" to "integer",
            "minimum" to 250,
            "maximum" to 30_000,
            "description" to "Optional timed hold. Omit to use Bitwig's default Track.playNote() duration.",
        ),
        "notes" to mapOf(
            "type" to "array",
            "minItems" to 1,
            "maxItems" to 16,
            "uniqueItems" to true,
            "description" to "One note or chord. Pitches must be unique within the call.",
            "items" to mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "pitch" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 127),
                    "velocity" to mapOf("type" to "integer", "minimum" to 1, "maximum" to 127),
                ),
                "required" to listOf("pitch", "velocity"),
                "additionalProperties" to false,
            ),
        ),
    ),
    "required" to listOf("trackIndex", "expectedChannelId", "notes"),
    "additionalProperties" to false,
)

private fun trackNoteAuditionStopInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "sessionId" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "description" to "Exact sessionId from bitwig_get_project.trackNoteAuditionSession.",
        ),
        "expectedChannelId" to channelIdSchema(
            "Exact channelId from the current trackNoteAuditionSession snapshot.",
        ),
        "expectedStatus" to mapOf(
            "type" to "string",
            "enum" to listOf("preparing", "active", "release_pending"),
        ),
    ),
    "required" to listOf("sessionId", "expectedChannelId", "expectedStatus"),
    "additionalProperties" to false,
)

private fun masterMixerInputSchema(): Map<String, Any> {
    val normalizedValueSchema = { description: String ->
        mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 1.0,
            "description" to description,
        )
    }
    val mixerFields = listOf("volumeNormalized", "panNormalized", "muted", "soloed", "activated")
    return mapOf(
        "type" to "object",
        "properties" to mapOf(
            "expectedChannelId" to channelIdSchema(
                "Required exact Master channelId from bitwig_get_master or bitwig_get_project.master.",
            ),
            "volumeNormalized" to normalizedValueSchema("Normalized Master volume from 0.0 to 1.0."),
            "panNormalized" to normalizedValueSchema("Normalized Master pan; 0.5 is center."),
            "muted" to mapOf("type" to "boolean"),
            "soloed" to mapOf("type" to "boolean"),
            "activated" to mapOf("type" to "boolean"),
        ),
        "required" to listOf("expectedChannelId"),
        "anyOf" to mixerFields.map { mapOf("required" to listOf(it)) },
        "additionalProperties" to false,
    )
}

private fun trackColorInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + rgbColorProperties(),
    "required" to listOf("trackIndex", "expectedChannelId", "red", "green", "blue"),
    "additionalProperties" to false,
)

private fun trackGroupExpandedInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "expanded" to mapOf(
            "type" to "boolean",
            "description" to "Desired official Group-track expanded state in Bitwig's UI.",
        ),
    ),
    "required" to listOf("trackIndex", "expectedChannelId", "expanded"),
    "additionalProperties" to false,
)

private fun trackUiNavigationInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "operation" to mapOf(
            "type" to "string",
            "enum" to listOf("select_editor", "select_mixer", "show_arranger", "show_mixer"),
            "description" to "Selection is observable; show operations are best-effort UI scrolling only.",
        ),
    ),
    "required" to listOf("trackIndex", "expectedChannelId", "operation"),
    "additionalProperties" to false,
)

private fun trackGroupEnterInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties(),
    "required" to listOf("trackIndex", "expectedChannelId"),
    "additionalProperties" to false,
)

private fun trackGroupParentNavigationInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "expectedShownTopLevelChannelId" to channelIdSchema(
            "Required exact channelId from fresh bitwig_get_project.shownTopLevelTrackGroup.",
        ),
    ),
    "required" to listOf("expectedShownTopLevelChannelId"),
    "additionalProperties" to false,
)

private fun masterColorInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "expectedChannelId" to channelIdSchema(
            "Required exact Master channelId from bitwig_get_master or bitwig_get_project.master.",
        ),
    ) + rgbColorProperties(),
    "required" to listOf("expectedChannelId", "red", "green", "blue"),
    "additionalProperties" to false,
)

private fun rgbColorProperties(): Map<String, Any> = mapOf(
    "red" to normalizedExpressionSchema() + mapOf("description" to "Normalized red component."),
    "green" to normalizedExpressionSchema() + mapOf("description" to "Normalized green component."),
    "blue" to normalizedExpressionSchema() + mapOf("description" to "Normalized blue component."),
)

private fun trackPerformanceRoutingInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "trackIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 63),
        "expectedChannelId" to mapOf("type" to "string", "minLength" to 1),
        "crossFadeMode" to mapOf(
            "type" to "string",
            "enum" to listOf("A", "B", "AB"),
            "description" to "Assign the track to crossfader deck A, deck B, or both/unassigned.",
        ),
        "effectTrackPreFader" to mapOf(
            "type" to "boolean",
            "description" to "Effect tracks only: route the effect return pre-fader.",
        ),
    ),
    "required" to listOf("trackIndex", "expectedChannelId"),
    "anyOf" to listOf(
        mapOf("required" to listOf("crossFadeMode")),
        mapOf("required" to listOf("effectTrackPreFader")),
    ),
    "additionalProperties" to false,
)

private fun tracksMixerInputSchema(): Map<String, Any> {
    val itemSchema = trackMixerInputSchema().toMutableMap()
    itemSchema["required"] = listOf("trackIndex", "expectedChannelId")
    return mapOf(
        "type" to "object",
        "properties" to mapOf(
            "updates" to mapOf(
                "type" to "array",
                "minItems" to 1,
                "maxItems" to 64,
                "items" to itemSchema,
            ),
        ),
        "required" to listOf("updates"),
        "additionalProperties" to false,
    )
}

private fun trackSendInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "sendIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 7,
            "description" to "Observed send bank index from the track snapshot.",
        ),
        "expectedSendName" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "description" to "Required exact send destination name guard from the latest snapshot.",
        ),
        "volumeNormalized" to mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 1.0,
            "description" to "Normalized send amount.",
        ),
        "enabled" to mapOf("type" to "boolean"),
        "mode" to mapOf(
            "type" to "string",
            "enum" to listOf("auto", "pre", "post"),
        ),
    ),
    "required" to listOf("trackIndex", "expectedChannelId", "sendIndex", "expectedSendName"),
    "anyOf" to listOf("volumeNormalized", "enabled", "mode").map { mapOf("required" to listOf(it)) },
    "additionalProperties" to false,
)

private fun launcherClipPropertiesInputSchema(): Map<String, Any> {
    val propertyFields = listOf(
        "name", "shuffleEnabled", "accentNormalized", "playStartBeats", "playStopBeats",
        "loopEnabled", "loopStartBeats", "loopLengthBeats", "launchQuantization",
        "useLoopStartAsQuantizationReference", "launchLegato", "launchMode",
        "colorRed", "colorGreen", "colorBlue",
    )
    return mapOf(
        "type" to "object",
        "properties" to trackAddressProperties() + mapOf(
            "sceneIndex" to sceneIndexSchema("Selected Launcher scene index."),
            "expectedSceneName" to sceneNameGuardSchema("Exact scene name guard; may be empty."),
            "expectedClipName" to sceneNameGuardSchema("Exact current clip name guard; may be empty."),
            "name" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
            "shuffleEnabled" to mapOf("type" to "boolean"),
            "accentNormalized" to normalizedExpressionSchema(),
            "playStartBeats" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 10_000_000.0),
            "playStopBeats" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 10_000_000.0),
            "loopEnabled" to mapOf("type" to "boolean"),
            "loopStartBeats" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 10_000_000.0),
            "loopLengthBeats" to mapOf(
                "type" to "number",
                "exclusiveMinimum" to 0.0,
                "maximum" to 10_000_000.0,
            ),
            "launchQuantization" to mapOf(
                "type" to "string",
                "enum" to listOf("default", "none", "8", "4", "2", "1", "1/2", "1/4", "1/8", "1/16"),
            ),
            "useLoopStartAsQuantizationReference" to mapOf("type" to "boolean"),
            "launchLegato" to mapOf(
                "type" to "boolean",
                "description" to "Continue clip playback phase when launched from another clip.",
            ),
            "launchMode" to mapOf(
                "type" to "string",
                "enum" to listOf(
                    "default", "from_start", "continue_or_from_start", "continue_or_synced", "synced",
                ),
            ),
            "colorRed" to normalizedExpressionSchema(),
            "colorGreen" to normalizedExpressionSchema(),
            "colorBlue" to normalizedExpressionSchema(),
        ),
        "required" to listOf(
            "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
        ),
        "anyOf" to propertyFields.map { mapOf("required" to listOf(it)) },
        "dependentRequired" to mapOf(
            "colorRed" to listOf("colorGreen", "colorBlue"),
            "colorGreen" to listOf("colorRed", "colorBlue"),
            "colorBlue" to listOf("colorRed", "colorGreen"),
        ),
        "additionalProperties" to false,
    )
}

@Suppress("UNCHECKED_CAST")
private fun selectedLauncherClipNoteWriteInputSchema(): Map<String, Any> {
    val legacyProperties = noteClipInputSchema()["properties"] as Map<String, Any>
    val noteProperties = legacyProperties.filterKeys {
        it in setOf("stepSizeBeats", "defaultVelocity", "defaultChannel", "notes", "noteExpressions")
    }
    val guardProperties = trackAddressProperties() + mapOf(
        "expectedProjectName" to sceneNameGuardSchema("Exact current project-name guard; may be empty."),
        "expectedTrackName" to sceneNameGuardSchema("Exact selected owner Track name guard; may be empty."),
        "expectedTrackPosition" to mapOf(
            "type" to "integer",
            "minimum" to -1,
            "maximum" to 10_000,
            "description" to "Exact selected owner Track position guard.",
        ),
        "sceneIndex" to sceneIndexSchema("Exact selected Launcher Scene index."),
        "expectedSceneName" to sceneNameGuardSchema("Exact Scene name guard; may be empty."),
        "expectedClipName" to sceneNameGuardSchema("Exact current Launcher Clip name guard; may be empty."),
        "expectedPlayStartBeats" to clipTimelinePositionSchema("Exact current play-start guard."),
        "expectedPlayStopBeats" to clipTimelinePositionSchema("Exact current play-stop guard."),
        "expectedLoopEnabled" to mapOf("type" to "boolean"),
        "expectedLoopStartBeats" to clipTimelinePositionSchema("Exact current loop-start guard."),
        "expectedLoopLengthBeats" to mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 10_000_000.0,
            "description" to "Exact current loop-length guard.",
        ),
        "expectedColorRed" to normalizedExpressionSchema(),
        "expectedColorGreen" to normalizedExpressionSchema(),
        "expectedColorBlue" to normalizedExpressionSchema(),
        "expectedShuffleEnabled" to mapOf("type" to "boolean"),
        "expectedAccentNormalized" to normalizedExpressionSchema(),
        "expectedLaunchQuantization" to mapOf(
            "type" to "string",
            "enum" to listOf("default", "none", "8", "4", "2", "1", "1/2", "1/4", "1/8", "1/16"),
        ),
        "expectedUseLoopStartAsQuantizationReference" to mapOf("type" to "boolean"),
        "expectedLaunchLegato" to mapOf("type" to "boolean"),
        "expectedLaunchMode" to mapOf(
            "type" to "string",
            "enum" to listOf(
                "default", "from_start", "continue_or_from_start", "continue_or_synced", "synced",
            ),
        ),
        "expectedNoteGridStepSizeBeats" to mapOf(
            "type" to "number",
            "minimum" to 1.0 / 960.0,
            "maximum" to 16.0,
            "description" to "Exact current launcherProperties.noteGridStepSizeBeats guard.",
        ),
        "expectedObservedNoteCount" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 4_096,
        ),
        "expectedNotesTruncated" to mapOf("type" to "boolean"),
    )
    val requiredGuards = listOf(
        "expectedProjectName", "trackIndex", "expectedChannelId", "expectedTrackName",
        "expectedTrackPosition", "sceneIndex", "expectedSceneName", "expectedClipName",
        "expectedPlayStartBeats", "expectedPlayStopBeats", "expectedLoopEnabled",
        "expectedLoopStartBeats", "expectedLoopLengthBeats", "expectedColorRed", "expectedColorGreen",
        "expectedColorBlue", "expectedShuffleEnabled", "expectedAccentNormalized",
        "expectedLaunchQuantization", "expectedUseLoopStartAsQuantizationReference", "expectedLaunchLegato",
        "expectedLaunchMode", "expectedNoteGridStepSizeBeats", "expectedObservedNoteCount",
        "expectedNotesTruncated",
    )
    return mapOf(
        "type" to "object",
        "properties" to guardProperties + noteProperties + mapOf(
            "writeMode" to mapOf(
                "type" to "string",
                "enum" to listOf("append", "replace_all"),
                "description" to "append requires empty targets and the current grid; replace_all clears first and may set a new grid.",
            ),
            "confirmClearAllNotes" to mapOf(
                "type" to "boolean",
                "const" to true,
                "description" to "Required only for replace_all because Clip.clearSteps() removes all grid notes.",
            ),
        ),
        "required" to requiredGuards + listOf("stepSizeBeats", "writeMode", "notes"),
        "oneOf" to listOf(
            mapOf(
                "properties" to mapOf("writeMode" to mapOf("const" to "append")),
                "not" to mapOf("required" to listOf("confirmClearAllNotes")),
            ),
            mapOf(
                "properties" to mapOf("writeMode" to mapOf("const" to "replace_all")),
                "required" to listOf("confirmClearAllNotes"),
            ),
        ),
        "additionalProperties" to false,
    )
}

private fun editLauncherNotesInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "sceneIndex" to sceneIndexSchema("Selected Launcher scene index."),
        "expectedSceneName" to sceneNameGuardSchema("Exact scene name guard; may be empty."),
        "expectedClipName" to sceneNameGuardSchema("Exact clip name guard; may be empty."),
        "stepSizeBeats" to mapOf(
            "type" to "number",
            "minimum" to 1.0 / 960.0,
            "maximum" to 16.0,
            "description" to "Must match launcherProperties.noteGridStepSizeBeats.",
        ),
        "clearNotes" to mapOf(
            "type" to "array",
            "minItems" to 1,
            "maxItems" to 2_048,
            "items" to mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "startBeat" to mapOf("type" to "number", "minimum" to 0.0),
                    "pitch" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 127),
                    "channel" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 15, "default" to 0),
                ),
                "required" to listOf("startBeat", "pitch"),
                "additionalProperties" to false,
            ),
        ),
        "moveNotes" to mapOf(
            "type" to "array",
            "minItems" to 1,
            "maxItems" to 2_048,
            "items" to mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "sourceStartBeat" to mapOf("type" to "number", "minimum" to 0.0),
                    "sourcePitch" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 127),
                    "destinationStartBeat" to mapOf("type" to "number", "minimum" to 0.0),
                    "destinationPitch" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 127),
                    "channel" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 15, "default" to 0),
                ),
                "required" to listOf(
                    "sourceStartBeat", "sourcePitch", "destinationStartBeat", "destinationPitch",
                ),
                "additionalProperties" to false,
            ),
        ),
        "updateNotes" to mapOf(
            "type" to "array",
            "minItems" to 1,
            "maxItems" to 2_048,
            "description" to "Idempotent field updates for currently observed notes. Expression values auto-enable their chance/occurrence/recurrence/repeat feature unless the matching enabled flag is supplied.",
            "items" to mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "startBeat" to mapOf("type" to "number", "minimum" to 0.0),
                    "pitch" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 127),
                    "channel" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 15, "default" to 0),
                    "durationBeats" to mapOf(
                        "type" to "number",
                        "exclusiveMinimum" to 0.0,
                        "maximum" to 4_096.0,
                    ),
                    "velocityNormalized" to normalizedExpressionSchema(),
                    "releaseVelocityNormalized" to normalizedExpressionSchema(),
                    "velocitySpread" to normalizedExpressionSchema(),
                    "pan" to bipolarExpressionSchema(),
                    "timbre" to bipolarExpressionSchema(),
                    "pressure" to normalizedExpressionSchema(),
                    "gain" to normalizedExpressionSchema(),
                    "transpose" to mapOf("type" to "number", "minimum" to -96.0, "maximum" to 96.0),
                    "chance" to normalizedExpressionSchema(),
                    "chanceEnabled" to mapOf("type" to "boolean"),
                    "occurrence" to mapOf(
                        "type" to "string",
                        "enum" to listOf(
                            "always", "first", "not_first", "prev", "not_prev", "prev_channel",
                            "not_prev_channel", "prev_key", "not_prev_key", "fill", "not_fill",
                        ),
                    ),
                    "occurrenceEnabled" to mapOf("type" to "boolean"),
                    "recurrenceLength" to mapOf("type" to "integer", "minimum" to 1, "maximum" to 8),
                    "recurrenceMask" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 255),
                    "recurrenceEnabled" to mapOf("type" to "boolean"),
                    "repeatCount" to mapOf("type" to "integer", "minimum" to -127, "maximum" to 127),
                    "repeatCurve" to bipolarExpressionSchema(),
                    "repeatVelocityEnd" to bipolarExpressionSchema(),
                    "repeatVelocityCurve" to bipolarExpressionSchema(),
                    "repeatEnabled" to mapOf("type" to "boolean"),
                    "muted" to mapOf("type" to "boolean"),
                ),
                "required" to listOf("startBeat", "pitch"),
                "anyOf" to listOf(
                    "durationBeats", "velocityNormalized", "releaseVelocityNormalized", "velocitySpread", "pan",
                    "timbre", "pressure", "gain", "transpose", "chance", "chanceEnabled", "occurrence",
                    "occurrenceEnabled", "recurrenceLength", "recurrenceMask", "recurrenceEnabled", "repeatCount",
                    "repeatCurve", "repeatVelocityEnd", "repeatVelocityCurve", "repeatEnabled", "muted",
                ).map { mapOf("required" to listOf(it)) },
                "dependentRequired" to mapOf(
                    "recurrenceLength" to listOf("recurrenceMask"),
                    "recurrenceMask" to listOf("recurrenceLength"),
                ),
                "additionalProperties" to false,
            ),
        ),
    ),
    "required" to listOf(
        "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
        "stepSizeBeats",
    ),
    "anyOf" to listOf(
        mapOf("required" to listOf("clearNotes")),
        mapOf("required" to listOf("moveNotes")),
        mapOf("required" to listOf("updateNotes")),
    ),
    "additionalProperties" to false,
)

private fun transformLauncherClipInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "sceneIndex" to sceneIndexSchema("Selected Launcher scene index."),
        "expectedSceneName" to sceneNameGuardSchema("Exact scene name guard; may be empty."),
        "expectedClipName" to sceneNameGuardSchema("Exact clip name guard; may be empty."),
        "expectedStepSizeBeats" to mapOf(
            "type" to "number",
            "minimum" to 1.0 / 960.0,
            "maximum" to 16.0,
            "description" to "Exact launcherProperties.noteGridStepSizeBeats guard and quantize grid.",
        ),
        "expectedObservedNoteCount" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 4_096,
        ),
        "expectedNotesTruncated" to mapOf("type" to "boolean"),
        "transposeSemitones" to mapOf(
            "type" to "integer",
            "minimum" to -127,
            "maximum" to 127,
            "not" to mapOf("const" to 0),
            "description" to "Relative semitone shift applied to every note in the clip.",
        ),
        "quantizeAmount" to mapOf(
            "type" to "number",
            "exclusiveMinimum" to 0.0,
            "maximum" to 1.0,
            "description" to "Morph amount from original starts to the observed note grid; note lengths remain unchanged.",
        ),
        "confirmTransform" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true because the operation modifies all matching notes in the clip.",
        ),
    ),
    "required" to listOf(
        "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
        "expectedStepSizeBeats", "expectedObservedNoteCount", "expectedNotesTruncated", "confirmTransform",
    ),
    "anyOf" to listOf(
        mapOf("required" to listOf("transposeSemitones")),
        mapOf("required" to listOf("quantizeAmount")),
    ),
    "additionalProperties" to false,
)

private fun duplicateLauncherContentInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + mapOf(
        "sceneIndex" to sceneIndexSchema("Selected Launcher scene index."),
        "expectedSceneName" to sceneNameGuardSchema("Exact scene name guard; may be empty."),
        "expectedClipName" to sceneNameGuardSchema("Exact clip name guard; may be empty."),
        "expectedPlayStartBeats" to clipTimelinePositionSchema("Exact current play start guard."),
        "expectedPlayStopBeats" to clipTimelinePositionSchema("Exact current play stop guard."),
        "expectedLoopStartBeats" to clipTimelinePositionSchema("Exact current loop start guard."),
        "expectedLoopLengthBeats" to mapOf(
            "type" to "number",
            "exclusiveMinimum" to 0.0,
            "maximum" to 10_000_000.0,
            "description" to "Exact positive current loop length guard.",
        ),
        "expectedObservedNoteCount" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 4_096,
        ),
        "expectedNotesTruncated" to mapOf("type" to "boolean"),
        "confirmDuplicateContent" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true because the operation modifies the whole Clip content/range.",
        ),
    ),
    "required" to listOf(
        "trackIndex", "expectedChannelId", "sceneIndex", "expectedSceneName", "expectedClipName",
        "expectedPlayStartBeats", "expectedPlayStopBeats", "expectedLoopStartBeats",
        "expectedLoopLengthBeats", "expectedObservedNoteCount", "expectedNotesTruncated",
        "confirmDuplicateContent",
    ),
    "additionalProperties" to false,
)

private fun selectedArrangerClipInputSchema(duplicate: Boolean): Map<String, Any> {
    val properties = selectedArrangerClipGuardProperties() + if (duplicate) {
        mapOf(
            "confirmDuplicate" to mapOf(
                "type" to "boolean",
                "const" to true,
                "description" to "Explicitly confirms project-content duplication.",
            ),
            "confirmUnspecifiedDestination" to mapOf(
                "type" to "boolean",
                "const" to true,
                "description" to "Confirms that Clip.duplicate() does not document or return its destination.",
            ),
        )
    } else {
        emptyMap()
    }
    val required = selectedArrangerClipGuardRequired().toMutableList()
    if (duplicate) required += listOf("confirmDuplicate", "confirmUnspecifiedDestination")
    return mapOf(
        "type" to "object",
        "properties" to properties,
        "required" to required,
        "additionalProperties" to false,
    )
}

private fun selectedArrangerClipGuardProperties(
    includeContent: Boolean = false,
    includeNotes: Boolean = false,
): Map<String, Any> = mapOf(
        "expectedProjectName" to sceneNameGuardSchema("Exact current project-name guard; may be empty."),
        "expectedTrackChannelId" to channelIdSchema("Exact owner Track channelId from arrangerTrack."),
        "expectedTrackName" to sceneNameGuardSchema("Exact owner Track name from arrangerTrack."),
        "expectedTrackPosition" to mapOf(
            "type" to "integer",
            "minimum" to -1,
            "maximum" to 10_000,
            "description" to "Exact owner Track position returned by arrangerTrack.",
        ),
        "expectedPlayStartBeats" to clipTimelinePositionSchema("Exact selected Clip play-start guard."),
        "expectedPlayStopBeats" to clipTimelinePositionSchema("Exact selected Clip play-stop guard."),
        "expectedLoopEnabled" to mapOf(
            "type" to "boolean",
            "description" to "Exact selected Clip loop-enabled guard.",
        ),
        "expectedLoopStartBeats" to clipTimelinePositionSchema("Exact selected Clip loop-start guard."),
        "expectedLoopLengthBeats" to mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 10_000_000.0,
            "description" to "Exact selected Clip loop-length guard.",
        ),
        "expectedColorRed" to normalizedExpressionSchema() +
            mapOf("description" to "Exact selected Clip red-component guard."),
        "expectedColorGreen" to normalizedExpressionSchema() +
            mapOf("description" to "Exact selected Clip green-component guard."),
        "expectedColorBlue" to normalizedExpressionSchema() +
            mapOf("description" to "Exact selected Clip blue-component guard."),
        "confirmSelectionIdentityLimited" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Confirms that API 25 has no selected Arranger Clip ID, name, or timeline-position observer.",
        ),
    ) + if (includeContent) {
        mapOf(
            "expectedShuffleEnabled" to mapOf(
                "type" to "boolean",
                "description" to "Exact selected Clip shuffle guard.",
            ),
            "expectedAccentNormalized" to normalizedExpressionSchema() +
                mapOf("description" to "Exact selected Clip accent guard."),
        )
    } else {
        emptyMap()
    } + if (includeNotes) {
        mapOf(
            "expectedNoteGridStepSizeBeats" to mapOf(
                "type" to "number",
                "minimum" to 1.0 / 960.0,
                "maximum" to 16.0,
                "description" to "Exact arrangerProperties.noteGridStepSizeBeats guard and quantize grid.",
            ),
            "expectedObservedNoteCount" to mapOf(
                "type" to "integer",
                "minimum" to 0,
                "maximum" to 4_096,
            ),
            "expectedNotesTruncated" to mapOf("type" to "boolean"),
        )
    } else {
        emptyMap()
    }

private fun selectedArrangerClipGuardRequired(
    includeContent: Boolean = false,
    includeNotes: Boolean = false,
): List<String> = buildList {
    addAll(listOf(
        "expectedProjectName", "expectedTrackChannelId", "expectedTrackName", "expectedTrackPosition",
        "expectedPlayStartBeats", "expectedPlayStopBeats", "expectedLoopEnabled",
        "expectedLoopStartBeats", "expectedLoopLengthBeats", "expectedColorRed", "expectedColorGreen",
        "expectedColorBlue", "confirmSelectionIdentityLimited",
    ))
    if (includeContent) addAll(listOf("expectedShuffleEnabled", "expectedAccentNormalized"))
    if (includeNotes) {
        addAll(listOf(
            "expectedNoteGridStepSizeBeats", "expectedObservedNoteCount", "expectedNotesTruncated",
        ))
    }
}

private fun selectedArrangerClipPropertiesInputSchema(): Map<String, Any> {
    val writable = mapOf(
        "name" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
        "confirmNameUnobservable" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Required with name because API 25 has no selected Arranger Clip name observer.",
        ),
        "shuffleEnabled" to mapOf("type" to "boolean"),
        "accentNormalized" to normalizedExpressionSchema(),
        "playStartBeats" to clipTimelinePositionSchema("New Clip play start."),
        "playStopBeats" to clipTimelinePositionSchema("New Clip play stop."),
        "loopEnabled" to mapOf("type" to "boolean"),
        "loopStartBeats" to clipTimelinePositionSchema("New Clip loop start."),
        "loopLengthBeats" to mapOf(
            "type" to "number",
            "exclusiveMinimum" to 0.0,
            "maximum" to 10_000_000.0,
        ),
        "colorRed" to normalizedExpressionSchema(),
        "colorGreen" to normalizedExpressionSchema(),
        "colorBlue" to normalizedExpressionSchema(),
    )
    val writableFields = listOf(
        "name", "shuffleEnabled", "accentNormalized", "playStartBeats", "playStopBeats",
        "loopEnabled", "loopStartBeats", "loopLengthBeats", "colorRed", "colorGreen", "colorBlue",
    )
    return mapOf(
        "type" to "object",
        "properties" to selectedArrangerClipGuardProperties(includeContent = true) + writable,
        "required" to selectedArrangerClipGuardRequired(includeContent = true),
        "anyOf" to writableFields.map { mapOf("required" to listOf(it)) },
        "dependentRequired" to mapOf(
            "name" to listOf("confirmNameUnobservable"),
            "colorRed" to listOf("colorGreen", "colorBlue"),
            "colorGreen" to listOf("colorRed", "colorBlue"),
            "colorBlue" to listOf("colorRed", "colorGreen"),
        ),
        "additionalProperties" to false,
    )
}

@Suppress("UNCHECKED_CAST")
private fun selectedArrangerClipNoteEditInputSchema(): Map<String, Any> {
    val launcherProperties = editLauncherNotesInputSchema()["properties"] as Map<String, Any>
    val editProperties = launcherProperties.filterKeys { it in setOf("clearNotes", "moveNotes", "updateNotes") }
    return mapOf(
        "type" to "object",
        "properties" to selectedArrangerClipGuardProperties(includeContent = true, includeNotes = true) +
            editProperties,
        "required" to selectedArrangerClipGuardRequired(includeContent = true, includeNotes = true),
        "anyOf" to listOf(
            mapOf("required" to listOf("clearNotes")),
            mapOf("required" to listOf("moveNotes")),
            mapOf("required" to listOf("updateNotes")),
        ),
        "additionalProperties" to false,
    )
}

private fun selectedArrangerClipTransformInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to selectedArrangerClipGuardProperties(includeContent = true, includeNotes = true) + mapOf(
        "transposeSemitones" to mapOf(
            "type" to "integer",
            "minimum" to -127,
            "maximum" to 127,
            "not" to mapOf("const" to 0),
        ),
        "quantizeAmount" to mapOf(
            "type" to "number",
            "exclusiveMinimum" to 0.0,
            "maximum" to 1.0,
            "description" to "Morph amount to the guarded note grid; note lengths are preserved.",
        ),
        "confirmTransform" to mapOf("type" to "boolean", "const" to true),
    ),
    "required" to selectedArrangerClipGuardRequired(includeContent = true, includeNotes = true) +
        "confirmTransform",
    "anyOf" to listOf(
        mapOf("required" to listOf("transposeSemitones")),
        mapOf("required" to listOf("quantizeAmount")),
    ),
    "additionalProperties" to false,
)

private fun selectedArrangerClipDuplicateContentInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to selectedArrangerClipGuardProperties(includeContent = true) + mapOf(
        "confirmDuplicateContent" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Confirms whole-Clip MIDI or audio content duplication.",
        ),
    ),
    "required" to selectedArrangerClipGuardRequired(includeContent = true) + "confirmDuplicateContent",
    "additionalProperties" to false,
)

@Suppress("UNCHECKED_CAST")
private fun selectedArrangerClipNoteWriteInputSchema(): Map<String, Any> {
    val legacyProperties = noteClipInputSchema()["properties"] as Map<String, Any>
    val noteProperties = legacyProperties.filterKeys {
        it in setOf("defaultVelocity", "defaultChannel", "notes", "noteExpressions")
    }
    return mapOf(
        "type" to "object",
        "properties" to selectedArrangerClipGuardProperties(includeContent = true, includeNotes = true) +
            noteProperties + mapOf(
                "writeMode" to mapOf(
                    "type" to "string",
                    "enum" to listOf("append", "replace_all"),
                    "description" to "append requires every target cell empty; replace_all clears the official Clip grid first.",
                ),
                "confirmClearAllNotes" to mapOf(
                    "type" to "boolean",
                    "const" to true,
                    "description" to "Required only for replace_all because Clip.clearSteps() removes all grid notes.",
                ),
            ),
        "required" to selectedArrangerClipGuardRequired(includeContent = true, includeNotes = true) +
            listOf("writeMode", "notes"),
        "oneOf" to listOf(
            mapOf(
                "properties" to mapOf("writeMode" to mapOf("const" to "append")),
                "not" to mapOf("required" to listOf("confirmClearAllNotes")),
            ),
            mapOf(
                "properties" to mapOf("writeMode" to mapOf("const" to "replace_all")),
                "required" to listOf("confirmClearAllNotes"),
            ),
        ),
        "additionalProperties" to false,
    )
}

private fun clipTimelinePositionSchema(description: String): Map<String, Any> = mapOf(
    "type" to "number",
    "minimum" to 0.0,
    "maximum" to 10_000_000.0,
    "description" to description,
)

private fun masterDeviceAddressProperties(prefix: String = ""): Map<String, Any> {
    val title = prefix.replaceFirstChar { it.uppercase() }
    val channelField = if (prefix.isEmpty()) "expectedMasterChannelId" else "expected${title}MasterChannelId"
    val deviceField = if (prefix.isEmpty()) "deviceIndex" else "${prefix}DeviceIndex"
    val nameField = if (prefix.isEmpty()) "expectedDeviceName" else "expected${title}DeviceName"
    val presetField = if (prefix.isEmpty()) "expectedPresetName" else "expected${title}PresetName"
    return mapOf(
        channelField to mapOf(
            "type" to "string",
            "minLength" to 1,
            "description" to "Exact official Master channelId from bitwig_get_master.",
        ),
        deviceField to mapOf("type" to "integer", "minimum" to 0, "maximum" to 15),
        nameField to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
        presetField to mapOf("type" to "string", "maxLength" to 256),
    )
}

private fun masterDeviceAddressRequired(prefix: String = ""): List<String> {
    val title = prefix.replaceFirstChar { it.uppercase() }
    return if (prefix.isEmpty()) {
        listOf("expectedMasterChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName")
    } else {
        listOf(
            "expected${title}MasterChannelId", "${prefix}DeviceIndex", "expected${title}DeviceName",
            "expected${title}PresetName",
        )
    }
}

private fun masterDeviceProviderProperties(): Map<String, Any> = catalogDeviceIdentityProperties()

private fun masterDeviceAddressInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to masterDeviceAddressProperties(),
    "required" to masterDeviceAddressRequired(),
    "additionalProperties" to false,
)

private fun masterDeviceInsertInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to catalogDeviceIdentityProperties() + mapOf(
        "expectedMasterChannelId" to mapOf("type" to "string", "minLength" to 1),
        "location" to mapOf("type" to "string", "enum" to listOf("start", "end")),
    ),
    "required" to listOf("expectedMasterChannelId", "location"),
    "oneOf" to catalogDeviceIdentityConstraint(),
    "additionalProperties" to false,
)

private fun masterDeviceReplaceInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to masterDeviceAddressProperties() + masterDeviceProviderProperties() + mapOf(
        "confirmReplace" to mapOf("type" to "boolean", "const" to true),
    ),
    "required" to masterDeviceAddressRequired() + listOf("confirmReplace"),
    "oneOf" to catalogDeviceIdentityConstraint(),
    "additionalProperties" to false,
)

private fun masterDeviceFocusInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to masterDeviceAddressProperties() + mapOf(
        "pageIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 255, "default" to 0),
    ),
    "required" to masterDeviceAddressRequired(),
    "additionalProperties" to false,
)

private fun masterDeviceRemoteControlInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to masterDeviceAddressProperties() + mapOf(
        "pageIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 255),
        "expectedPageName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
        "parameterIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 7),
        "expectedParameterName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
        "valueNormalized" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 1.0),
    ),
    "required" to masterDeviceAddressRequired() + listOf(
        "pageIndex", "expectedPageName", "parameterIndex", "expectedParameterName", "valueNormalized",
    ),
    "additionalProperties" to false,
)

private fun masterDeviceRemoteControlAutomationInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to masterDeviceAddressProperties() + remoteControlAutomationProperties(),
    "required" to masterDeviceAddressRequired() + remoteControlAutomationRequired(),
    "oneOf" to remoteControlAutomationOperationConstraints(),
    "additionalProperties" to false,
)

private fun masterDeviceDirectParameterInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to masterDeviceAddressProperties() + directParameterIdentityProperties() + mapOf(
        "valueNormalized" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 1.0),
    ),
    "required" to masterDeviceAddressRequired() + listOf("valueNormalized"),
    "oneOf" to directParameterIdentityConstraint(),
    "additionalProperties" to false,
)

private fun masterDeviceDirectParameterPageInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to masterDeviceAddressProperties() + mapOf(
        "startIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 1_000_000),
    ),
    "required" to masterDeviceAddressRequired() + "startIndex",
    "additionalProperties" to false,
)

private fun masterDeviceEnabledInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to masterDeviceAddressProperties() + mapOf("enabled" to mapOf("type" to "boolean")),
    "required" to masterDeviceAddressRequired() + "enabled",
    "additionalProperties" to false,
)

private fun masterDeviceUiInputSchema(): Map<String, Any> {
    val fields = listOf(
        "windowOpen", "expanded", "macroSectionVisible", "remoteControlsSectionVisible",
        "parameterPageSectionVisible",
    )
    return mapOf(
        "type" to "object",
        "properties" to masterDeviceAddressProperties() + fields.associateWith { mapOf("type" to "boolean") },
        "required" to masterDeviceAddressRequired(),
        "anyOf" to fields.map { mapOf("required" to listOf(it)) },
        "additionalProperties" to false,
    )
}

private fun masterDeviceMoveInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to masterDeviceAddressProperties("source") + masterDeviceAddressProperties("destination") +
        mapOf("placement" to mapOf("type" to "string", "enum" to listOf("before", "after"))),
    "required" to masterDeviceAddressRequired("source") + masterDeviceAddressRequired("destination") +
        "placement",
    "additionalProperties" to false,
)

private fun masterDeviceDeleteInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to masterDeviceAddressProperties() + mapOf(
        "confirmDelete" to mapOf("type" to "boolean", "const" to true),
    ),
    "required" to masterDeviceAddressRequired() + "confirmDelete",
    "additionalProperties" to false,
)

private fun insertDeviceInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + catalogDeviceIdentityProperties() + mapOf(
        "location" to mapOf(
            "type" to "string",
            "enum" to listOf("start", "end"),
        ),
    ),
    "required" to listOf("trackIndex", "expectedChannelId", "location"),
    "oneOf" to catalogDeviceIdentityConstraint(),
    "additionalProperties" to false,
)

private fun replaceDeviceInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to guardedDeviceProperties() + catalogDeviceIdentityProperties() + mapOf(
        "confirmReplace" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true because replacement removes the current device and its state.",
        ),
    ),
    "required" to guardedDeviceRequiredFields() + listOf("confirmReplace"),
    "oneOf" to catalogDeviceIdentityConstraint(),
    "additionalProperties" to false,
)

private fun guardedDeviceInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to guardedDeviceProperties(),
    "required" to guardedDeviceRequiredFields(),
    "additionalProperties" to false,
)

private fun setDeviceEnabledInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to guardedDeviceProperties() + mapOf("enabled" to mapOf("type" to "boolean")),
    "required" to guardedDeviceRequiredFields() + "enabled",
    "additionalProperties" to false,
)

private fun setDeviceUiInputSchema(): Map<String, Any> {
    val fields = listOf(
        "windowOpen", "expanded", "macroSectionVisible", "remoteControlsSectionVisible",
        "parameterPageSectionVisible",
    )
    return mapOf(
        "type" to "object",
        "properties" to guardedDeviceProperties() + fields.associateWith { mapOf("type" to "boolean") },
        "required" to guardedDeviceRequiredFields(),
        "anyOf" to fields.map { mapOf("required" to listOf(it)) },
        "additionalProperties" to false,
    )
}

private fun deleteDeviceInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to guardedDeviceProperties() + mapOf(
        "confirmDelete" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true because the device and its state will be deleted.",
        ),
    ),
    "required" to guardedDeviceRequiredFields() + "confirmDelete",
    "additionalProperties" to false,
)

private fun moveDeviceInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to guardedDeviceProperties("source") + guardedDeviceProperties("destination") + mapOf(
        "placement" to mapOf("type" to "string", "enum" to listOf("before", "after")),
    ),
    "required" to guardedDeviceRequiredFields("source") + guardedDeviceRequiredFields("destination") + "placement",
    "additionalProperties" to false,
)

private fun topLevelDeviceCrossChainTransferProperties(): Map<String, Any> = mapOf(
    "sourceTarget" to mapOf("type" to "string", "enum" to listOf("track", "master")),
    "sourceTrackIndex" to trackIndexSchema("Observed source track bank index; track sources only."),
    "expectedSourceChannelId" to channelIdSchema("Exact source track or Master channelId guard."),
    "sourceDeviceIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 15),
    "expectedSourceDeviceName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
    "expectedSourcePresetName" to mapOf(
        "type" to "string",
        "maxLength" to 256,
        "description" to "Exact source preset name guard; may be empty.",
    ),
    "destinationTarget" to mapOf("type" to "string", "enum" to listOf("track", "master")),
    "destinationTrackIndex" to trackIndexSchema(
        "Observed destination track bank index; track destinations only.",
    ),
    "expectedDestinationChannelId" to channelIdSchema(
        "Exact destination track or Master channelId guard.",
    ),
    "location" to mapOf("type" to "string", "enum" to listOf("start", "end")),
)

private fun topLevelDeviceCrossChainTransferRequired(): List<String> = listOf(
    "sourceTarget", "expectedSourceChannelId", "sourceDeviceIndex",
    "expectedSourceDeviceName", "expectedSourcePresetName",
    "destinationTarget", "expectedDestinationChannelId", "location",
)

private fun topLevelChainTargetCondition(prefix: String): Map<String, Any> = mapOf(
    "if" to mapOf(
        "properties" to mapOf("${prefix}Target" to mapOf("const" to "track")),
        "required" to listOf("${prefix}Target"),
    ),
    "then" to mapOf("required" to listOf("${prefix}TrackIndex")),
    "else" to mapOf("not" to mapOf("required" to listOf("${prefix}TrackIndex"))),
)

private fun copyTopLevelDeviceToChainInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to topLevelDeviceCrossChainTransferProperties(),
    "required" to topLevelDeviceCrossChainTransferRequired(),
    "allOf" to listOf(topLevelChainTargetCondition("source"), topLevelChainTargetCondition("destination")),
    "additionalProperties" to false,
)

private fun moveTopLevelDeviceToChainInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to topLevelDeviceCrossChainTransferProperties() + mapOf(
        "confirmMove" to mapOf("type" to "boolean", "const" to true),
    ),
    "required" to topLevelDeviceCrossChainTransferRequired() + "confirmMove",
    "allOf" to listOf(topLevelChainTargetCondition("source"), topLevelChainTargetCondition("destination")),
    "additionalProperties" to false,
)

private fun topLevelDeviceBatchMoveInputSchema(confirmRequired: Boolean): Map<String, Any> {
    val deviceIdentity = mapOf(
        "type" to "object",
        "properties" to mapOf(
            "deviceIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 15),
            "expectedDeviceName" to mapOf(
                "type" to "string",
                "minLength" to 1,
                "maxLength" to 256,
                "description" to "Exact non-empty device name from the guarded full-chain snapshot.",
            ),
            "expectedPresetName" to mapOf(
                "type" to "string",
                "maxLength" to 256,
                "description" to "Exact preset name from the guarded full-chain snapshot; may be empty.",
            ),
            "expectedDeviceType" to mapOf(
                "type" to "string",
                "minLength" to 1,
                "maxLength" to 256,
                "description" to "Exact deviceType from the guarded full-chain snapshot.",
            ),
        ),
        "required" to listOf(
            "deviceIndex", "expectedDeviceName", "expectedPresetName", "expectedDeviceType",
        ),
        "additionalProperties" to false,
    )
    val properties = mutableMapOf<String, Any>(
        "expectedProjectName" to mapOf(
            "type" to "string",
            "maxLength" to 256,
            "description" to "Exact projectName from the same fresh bitwig_get_project snapshot.",
        ),
        "sourceTarget" to mapOf("type" to "string", "enum" to listOf("track", "master")),
        "sourceTrackIndex" to trackIndexSchema("Observed source track bank index; track sources only."),
        "expectedSourceChannelId" to channelIdSchema("Exact source track or Master channelId guard."),
        "expectedSourceDeviceCount" to mapOf(
            "type" to "integer",
            "minimum" to 1,
            "maximum" to 16,
            "description" to "Exact complete source-chain deviceCount; truncated chains are refused.",
        ),
        "expectedSourceDeviceOrder" to mapOf(
            "type" to "array",
            "items" to deviceIdentity,
            "minItems" to 1,
            "maxItems" to 16,
            "description" to "Every source-chain device in exact contiguous deviceIndex order.",
        ),
        "sources" to mapOf(
            "type" to "array",
            "items" to deviceIdentity,
            "minItems" to 1,
            "maxItems" to 16,
            "description" to "Devices to move, listed once each in strictly ascending source-chain order.",
        ),
        "destinationTarget" to mapOf("type" to "string", "enum" to listOf("track", "master")),
        "destinationTrackIndex" to trackIndexSchema(
            "Observed destination track bank index; track destinations only.",
        ),
        "expectedDestinationChannelId" to channelIdSchema(
            "Exact destination track or Master channelId guard.",
        ),
        "expectedDestinationDeviceCount" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 16,
            "description" to "Exact complete destination-chain deviceCount; truncated chains are refused.",
        ),
        "expectedDestinationDeviceOrder" to mapOf(
            "type" to "array",
            "items" to deviceIdentity,
            "minItems" to 0,
            "maxItems" to 16,
            "description" to "Every destination-chain device in exact contiguous deviceIndex order.",
        ),
        "placement" to mapOf(
            "type" to "string",
            "enum" to listOf("start", "end", "before", "after"),
        ),
        "destinationDevice" to deviceIdentity + mapOf(
            "description" to "Required exact anchor for before/after; forbidden for start/end.",
        ),
    )
    val required = mutableListOf(
        "expectedProjectName", "sourceTarget", "expectedSourceChannelId",
        "expectedSourceDeviceCount", "expectedSourceDeviceOrder", "sources",
        "destinationTarget", "expectedDestinationChannelId", "expectedDestinationDeviceCount",
        "expectedDestinationDeviceOrder", "placement",
    )
    if (confirmRequired) {
        properties["confirmMove"] = mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must explicitly be true for the write tool.",
        )
        required += "confirmMove"
    }
    val placementCondition = mapOf(
        "if" to mapOf(
            "properties" to mapOf(
                "placement" to mapOf("enum" to listOf("before", "after")),
            ),
            "required" to listOf("placement"),
        ),
        "then" to mapOf("required" to listOf("destinationDevice")),
        "else" to mapOf("not" to mapOf("required" to listOf("destinationDevice"))),
    )
    return mapOf(
        "type" to "object",
        "properties" to properties,
        "required" to required,
        "allOf" to listOf(
            topLevelChainTargetCondition("source"),
            topLevelChainTargetCondition("destination"),
            placementCondition,
        ),
        "additionalProperties" to false,
    )
}

private fun guardedDeviceProperties(prefix: String = ""): Map<String, Any> {
    val title = prefix.replaceFirstChar { it.uppercase() }
    fun field(base: String): String = if (prefix.isEmpty()) base else when (base) {
        "trackIndex" -> "${prefix}TrackIndex"
        "expectedChannelId" -> "expected${title}ChannelId"
        "deviceIndex" -> "${prefix}DeviceIndex"
        "expectedDeviceName" -> "expected${title}DeviceName"
        "expectedPresetName" -> "expected${title}PresetName"
        else -> error("Unsupported device address field")
    }
    return mapOf(
        field("trackIndex") to trackIndexSchema("Observed track bank index."),
        field("expectedChannelId") to channelIdSchema("Exact channelId guard."),
        field("deviceIndex") to mapOf("type" to "integer", "minimum" to 0, "maximum" to 15),
        field("expectedDeviceName") to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
        field("expectedPresetName") to mapOf(
            "type" to "string",
            "maxLength" to 256,
            "description" to "Exact preset name guard; may be empty.",
        ),
    )
}

private fun guardedDeviceRequiredFields(prefix: String = ""): List<String> {
    val title = prefix.replaceFirstChar { it.uppercase() }
    return if (prefix.isEmpty()) {
        listOf("trackIndex", "expectedChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName")
    } else {
        listOf(
            "${prefix}TrackIndex", "expected${title}ChannelId", "${prefix}DeviceIndex",
            "expected${title}DeviceName", "expected${title}PresetName",
        )
    }
}

private fun focusDeviceParametersInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + deviceAddressProperties() + mapOf(
        "pageIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 255,
            "default" to 0,
            "description" to "Remote Controls page index. Focus page 0 first to discover pageNames/pageCount.",
        ),
    ),
    "required" to listOf(
        "trackIndex", "expectedChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName",
    ),
    "additionalProperties" to false,
)

private fun deviceTargetAddressProperties(): Map<String, Any> = mapOf(
    "target" to mapOf(
        "type" to "string",
        "enum" to listOf("track", "master"),
        "default" to "track",
        "description" to "Address a normal track device, or the independent Master device chain.",
    ),
) + trackAddressProperties() + mapOf(
    "expectedMasterChannelId" to mapOf(
        "type" to "string",
        "minLength" to 1,
        "description" to "Required when target=master; exact channelId from bitwig_get_master.",
    ),
) + deviceAddressProperties()

private fun deviceTargetAddressRequired(): List<String> = listOf(
    "deviceIndex", "expectedDeviceName", "expectedPresetName",
)

private fun deviceTargetCondition(): Map<String, Any> = mapOf(
    "if" to mapOf(
        "properties" to mapOf("target" to mapOf("const" to "master")),
        "required" to listOf("target"),
    ),
    "then" to mapOf(
        "required" to listOf("expectedMasterChannelId"),
        "not" to mapOf(
            "anyOf" to listOf(
                mapOf("required" to listOf("trackIndex")),
                mapOf("required" to listOf("expectedChannelId")),
            ),
        ),
    ),
    "else" to mapOf(
        "required" to listOf("trackIndex", "expectedChannelId"),
        "not" to mapOf("required" to listOf("expectedMasterChannelId")),
    ),
)

private fun setDeviceNestedBankPageInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to deviceTargetAddressProperties() + mapOf(
        "kind" to mapOf(
            "type" to "string",
            "enum" to listOf("layers", "drum_pads"),
        ),
        "startIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 16383,
            "description" to "Absolute nested channel index to place at the start of the 16-channel bank window.",
        ),
    ),
    "required" to deviceTargetAddressRequired() + listOf("kind", "startIndex"),
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun setDeviceNestedDevicePageInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to deviceTargetAddressProperties() + mapOf(
        "kind" to mapOf("type" to "string", "enum" to listOf("layers", "drum_pads")),
        "nestedChannelBankIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 15,
            "description" to "observedBankIndex in the current layers or drumPads window.",
        ),
        "expectedNestedChannelId" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "maxLength" to 512,
        ),
        "expectedNestedChannelName" to mapOf(
            "type" to "string",
            "maxLength" to 256,
        ),
        "startIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 16383,
            "description" to "Absolute nested device index to place at the start of the 8-device window.",
        ),
    ),
    "required" to deviceTargetAddressRequired() + listOf(
        "kind",
        "nestedChannelBankIndex", "expectedNestedChannelId", "expectedNestedChannelName", "startIndex",
    ),
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun setDeviceNestedChannelMixerInputSchema(): Map<String, Any> {
    val writableFields = listOf("volumeNormalized", "panNormalized", "muted", "soloed", "activated")
    return mapOf(
        "type" to "object",
        "properties" to deviceTargetAddressProperties() + mapOf(
            "kind" to mapOf("type" to "string", "enum" to listOf("layers", "drum_pads")),
            "nestedChannelBankIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 15),
            "expectedNestedChannelId" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 512),
            "expectedNestedChannelName" to mapOf("type" to "string", "maxLength" to 256),
            "volumeNormalized" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 1.0),
            "panNormalized" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 1.0),
            "muted" to mapOf("type" to "boolean"),
            "soloed" to mapOf("type" to "boolean"),
            "activated" to mapOf("type" to "boolean"),
        ),
        "required" to deviceTargetAddressRequired() + listOf(
            "kind",
            "nestedChannelBankIndex", "expectedNestedChannelId", "expectedNestedChannelName",
        ),
        "allOf" to listOf(deviceTargetCondition()),
        "anyOf" to writableFields.map { mapOf("required" to listOf(it)) },
        "additionalProperties" to false,
    )
}

private fun nestedChannelAddressProperties(): Map<String, Any> =
    deviceTargetAddressProperties() + mapOf(
        "kind" to mapOf("type" to "string", "enum" to listOf("layers", "drum_pads")),
        "nestedChannelBankIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 15),
        "expectedNestedChannelId" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 512),
        "expectedNestedChannelName" to mapOf("type" to "string", "maxLength" to 256),
    )

private fun nestedChannelAddressRequired(): List<String> = listOf(
    "deviceIndex", "expectedDeviceName", "expectedPresetName", "kind",
    "nestedChannelBankIndex", "expectedNestedChannelId", "expectedNestedChannelName",
)

private fun nestedDeviceAddressProperties(): Map<String, Any> = nestedChannelAddressProperties() + mapOf(
    "nestedDeviceBankIndex" to mapOf(
        "type" to "integer",
        "minimum" to 0,
        "maximum" to 7,
        "description" to "Nested device index in the current 8-device page.",
    ),
    "expectedNestedDeviceName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
    "expectedNestedPresetName" to mapOf(
        "type" to "string",
        "maxLength" to 256,
        "description" to "Exact nested device preset guard; may be empty.",
    ),
)

private fun nestedDeviceAddressRequired(): List<String> = nestedChannelAddressRequired() + listOf(
    "nestedDeviceBankIndex", "expectedNestedDeviceName", "expectedNestedPresetName",
)

private fun nestedDeviceAddressInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceAddressProperties(),
    "required" to nestedDeviceAddressRequired(),
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun focusNestedDeviceParametersInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceAddressProperties() + mapOf(
        "pageIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 255,
            "default" to 0,
        ),
    ),
    "required" to nestedDeviceAddressRequired(),
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun setNestedDeviceRemoteControlInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceAddressProperties() + mapOf(
        "pageIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 255),
        "expectedPageName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
        "parameterIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 7),
        "expectedParameterName" to
            mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
        "valueNormalized" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 1.0),
    ),
    "required" to nestedDeviceAddressRequired() + listOf(
        "pageIndex", "expectedPageName", "parameterIndex", "expectedParameterName", "valueNormalized",
    ),
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun nestedDeviceRemoteControlAutomationInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceAddressProperties() + remoteControlAutomationProperties(),
    "required" to nestedDeviceAddressRequired() + remoteControlAutomationRequired(),
    "allOf" to listOf(deviceTargetCondition()),
    "oneOf" to remoteControlAutomationOperationConstraints(),
    "additionalProperties" to false,
)

private fun setNestedDeviceDirectParameterInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceAddressProperties() + directParameterIdentityProperties() + mapOf(
        "valueNormalized" to mapOf("type" to "number", "minimum" to 0.0, "maximum" to 1.0),
    ),
    "required" to nestedDeviceAddressRequired() + listOf("valueNormalized"),
    "allOf" to listOf(deviceTargetCondition()),
    "oneOf" to directParameterIdentityConstraint(),
    "additionalProperties" to false,
)

private fun setNestedDeviceDirectParameterPageInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceAddressProperties() + mapOf(
        "startIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 1_000_000,
            "description" to "Absolute nested direct-parameter catalog index for the 512-item snapshot window.",
        ),
    ),
    "required" to nestedDeviceAddressRequired() + "startIndex",
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun setNestedDevicePresetFilterInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceAddressProperties() + mapOf(
        "categoryIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 511),
        "expectedCategoryName" to mapOf("type" to "string", "maxLength" to 256),
        "creatorIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 511),
        "expectedCreatorName" to mapOf("type" to "string", "maxLength" to 256),
    ),
    "required" to nestedDeviceAddressRequired(),
    "allOf" to listOf(deviceTargetCondition()),
    "anyOf" to listOf(
        mapOf("required" to listOf("categoryIndex", "expectedCategoryName")),
        mapOf("required" to listOf("creatorIndex", "expectedCreatorName")),
    ),
    "additionalProperties" to false,
)

private fun loadNestedDevicePresetInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceAddressProperties() + mapOf(
        "presetIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 511),
        "expectedTargetPresetName" to
            mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
    ),
    "required" to nestedDeviceAddressRequired() + listOf("presetIndex", "expectedTargetPresetName"),
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun insertNestedDeviceInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedChannelAddressProperties() + catalogDeviceIdentityProperties() + mapOf(
        "location" to mapOf("type" to "string", "enum" to listOf("start", "end")),
    ),
    "required" to nestedChannelAddressRequired() + listOf("location"),
    "allOf" to listOf(deviceTargetCondition()),
    "oneOf" to catalogDeviceIdentityConstraint(),
    "additionalProperties" to false,
)

private fun replaceNestedDeviceInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceAddressProperties() + catalogDeviceIdentityProperties() + mapOf(
        "confirmReplace" to mapOf("type" to "boolean", "const" to true),
    ),
    "required" to nestedDeviceAddressRequired() + listOf("confirmReplace"),
    "allOf" to listOf(deviceTargetCondition()),
    "oneOf" to catalogDeviceIdentityConstraint(),
    "additionalProperties" to false,
)

private fun setNestedDeviceEnabledInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceAddressProperties() + mapOf("enabled" to mapOf("type" to "boolean")),
    "required" to nestedDeviceAddressRequired() + "enabled",
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun chainSelectorUpdateProperties(): Map<String, Any> = mapOf(
    "expectedChainCount" to mapOf("type" to "integer", "minimum" to 1, "maximum" to 16_384),
    "expectedActiveChainIndex" to mapOf(
        "type" to "integer",
        "minimum" to 0,
        "maximum" to 16_383,
    ),
    "activeChainIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 16_383),
)

private val chainSelectorUpdateRequired = listOf(
    "expectedChainCount",
    "expectedActiveChainIndex",
    "activeChainIndex",
)

private fun setDeviceActiveChainInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to deviceTargetAddressProperties() + chainSelectorUpdateProperties(),
    "required" to deviceTargetAddressRequired() + chainSelectorUpdateRequired,
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun setNestedDeviceActiveChainInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceAddressProperties() + chainSelectorUpdateProperties(),
    "required" to nestedDeviceAddressRequired() + chainSelectorUpdateRequired,
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun setNestedDeviceUiInputSchema(): Map<String, Any> {
    val fields = listOf(
        "windowOpen", "expanded", "macroSectionVisible", "remoteControlsSectionVisible",
        "parameterPageSectionVisible",
    )
    return mapOf(
        "type" to "object",
        "properties" to nestedDeviceAddressProperties() + fields.associateWith {
            mapOf("type" to "boolean")
        },
        "required" to nestedDeviceAddressRequired(),
        "allOf" to listOf(deviceTargetCondition()),
        "anyOf" to fields.map { mapOf("required" to listOf(it)) },
        "additionalProperties" to false,
    )
}

private fun moveNestedDeviceInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedChannelAddressProperties() + mapOf(
        "sourceNestedDeviceBankIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 7),
        "expectedSourceNestedDeviceName" to
            mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
        "expectedSourceNestedPresetName" to mapOf("type" to "string", "maxLength" to 256),
        "destinationNestedDeviceBankIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 7),
        "expectedDestinationNestedDeviceName" to
            mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
        "expectedDestinationNestedPresetName" to mapOf("type" to "string", "maxLength" to 256),
        "placement" to mapOf("type" to "string", "enum" to listOf("before", "after")),
    ),
    "required" to nestedChannelAddressRequired() + listOf(
        "sourceNestedDeviceBankIndex", "expectedSourceNestedDeviceName", "expectedSourceNestedPresetName",
        "destinationNestedDeviceBankIndex", "expectedDestinationNestedDeviceName",
        "expectedDestinationNestedPresetName", "placement",
    ),
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun nestedDeviceCrossChainTransferProperties(): Map<String, Any> =
    nestedDeviceAddressProperties() + mapOf(
        "destinationKind" to mapOf(
            "type" to "string",
            "enum" to listOf("layers", "drum_pads"),
        ),
        "destinationNestedChannelBankIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 15,
            "description" to "observedBankIndex in the current destination nested-channel window.",
        ),
        "expectedDestinationNestedChannelId" to
            mapOf("type" to "string", "minLength" to 1, "maxLength" to 512),
        "expectedDestinationNestedChannelName" to
            mapOf("type" to "string", "maxLength" to 256),
        "location" to mapOf("type" to "string", "enum" to listOf("start", "end")),
    )

private fun nestedDeviceCrossChainTransferRequired(): List<String> =
    nestedDeviceAddressRequired() + listOf(
        "destinationKind", "destinationNestedChannelBankIndex",
        "expectedDestinationNestedChannelId", "expectedDestinationNestedChannelName", "location",
    )

private fun copyNestedDeviceToChainInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceCrossChainTransferProperties(),
    "required" to nestedDeviceCrossChainTransferRequired(),
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun moveNestedDeviceToChainInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceCrossChainTransferProperties() + mapOf(
        "confirmMove" to mapOf("type" to "boolean", "const" to true),
    ),
    "required" to nestedDeviceCrossChainTransferRequired() + "confirmMove",
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun deleteNestedDeviceInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to nestedDeviceAddressProperties() + mapOf(
        "confirmDelete" to mapOf("type" to "boolean", "const" to true),
    ),
    "required" to nestedDeviceAddressRequired() + "confirmDelete",
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun popupBrowserContextProperties(): Map<String, Any> = deviceTargetAddressProperties() + mapOf(
    "operation" to mapOf(
        "type" to "string",
        "enum" to listOf("insert_start", "insert_end", "replace", "insert_clip"),
    ),
    "deviceIndex" to mapOf(
        "type" to "integer",
        "minimum" to 0,
        "maximum" to 15,
        "description" to "Required only for replace.",
    ),
    "expectedDeviceName" to mapOf(
        "type" to "string",
        "minLength" to 1,
        "maxLength" to 256,
        "description" to "Required only for replace.",
    ),
    "expectedPresetName" to mapOf(
        "type" to "string",
        "maxLength" to 256,
        "description" to "Required only for replace; may be empty.",
    ),
    "sceneIndex" to mapOf(
        "type" to "integer",
        "minimum" to 0,
        "maximum" to 127,
        "description" to "Observed Scene bank index; required only for insert_clip.",
    ),
    "expectedSceneName" to mapOf(
        "type" to "string",
        "minLength" to 1,
        "maxLength" to 256,
        "description" to "Exact Scene name from the latest snapshot; required only for insert_clip.",
    ),
    "expectedHasContent" to mapOf(
        "type" to "boolean",
        "const" to false,
        "description" to "Must be false for insert_clip; the bridge will not replace an existing Launcher Clip.",
    ),
)

private fun popupBrowserContextRequired(): List<String> = listOf(
    "operation",
)

private fun popupBrowserContextCondition(): Map<String, Any> = mapOf(
    "oneOf" to listOf(
        mapOf(
            "properties" to mapOf(
                "operation" to mapOf("enum" to listOf("insert_start", "insert_end")),
            ),
            "not" to mapOf(
                "anyOf" to listOf(
                    "deviceIndex", "expectedDeviceName", "expectedPresetName",
                    "sceneIndex", "expectedSceneName", "expectedHasContent",
                ).map { mapOf("required" to listOf(it)) },
            ),
        ),
        mapOf(
            "properties" to mapOf("operation" to mapOf("const" to "replace")),
            "required" to listOf("deviceIndex", "expectedDeviceName", "expectedPresetName"),
            "not" to mapOf(
                "anyOf" to listOf("sceneIndex", "expectedSceneName", "expectedHasContent").map {
                    mapOf("required" to listOf(it))
                },
            ),
        ),
        mapOf(
            "properties" to mapOf(
                "operation" to mapOf("const" to "insert_clip"),
                "target" to mapOf("const" to "track"),
                "expectedHasContent" to mapOf("const" to false),
            ),
            "required" to listOf("sceneIndex", "expectedSceneName", "expectedHasContent"),
            "not" to mapOf(
                "anyOf" to listOf("deviceIndex", "expectedDeviceName", "expectedPresetName").map {
                    mapOf("required" to listOf(it))
                },
            ),
        ),
    ),
)

private fun popupBrowserContextInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to popupBrowserContextProperties(),
    "required" to popupBrowserContextRequired(),
    "allOf" to listOf(deviceTargetCondition(), popupBrowserContextCondition()),
    "additionalProperties" to false,
)

private fun popupBrowserContentTypeInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to popupBrowserContextProperties() + mapOf(
        "contentTypeIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 255),
        "expectedContentTypeName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
    ),
    "required" to popupBrowserContextRequired() + listOf("contentTypeIndex", "expectedContentTypeName"),
    "allOf" to listOf(deviceTargetCondition(), popupBrowserContextCondition()),
    "additionalProperties" to false,
)

private fun popupBrowserFilterInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to popupBrowserContextProperties() + mapOf(
        "column" to mapOf(
            "type" to "string",
            "enum" to listOf(
                "smart_collection", "location", "device", "category", "tag", "device_type", "file_type",
                "creator",
            ),
        ),
        "itemBankIndex" to mapOf(
            "type" to "integer",
            "minimum" to -1,
            "maximum" to 31,
            "description" to "Observed bank index, or -1 for the wildcard item.",
        ),
        "expectedItemName" to mapOf("type" to "string", "maxLength" to 256),
    ),
    "required" to popupBrowserContextRequired() + listOf("column", "itemBankIndex", "expectedItemName"),
    "allOf" to listOf(deviceTargetCondition(), popupBrowserContextCondition()),
    "additionalProperties" to false,
)

private fun popupBrowserPageInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to popupBrowserContextProperties() + mapOf(
        "column" to mapOf(
            "type" to "string",
            "enum" to listOf(
                "smart_collection", "location", "device", "category", "tag", "device_type", "file_type",
                "creator", "results",
            ),
        ),
        "startIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 1_000_000),
    ),
    "required" to popupBrowserContextRequired() + listOf("column", "startIndex"),
    "allOf" to listOf(deviceTargetCondition(), popupBrowserContextCondition()),
    "additionalProperties" to false,
)

private fun popupBrowserResultInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to popupBrowserContextProperties() + mapOf(
        "resultBankIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 63),
        "expectedResultName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
    ),
    "required" to popupBrowserContextRequired() + listOf("resultBankIndex", "expectedResultName"),
    "allOf" to listOf(deviceTargetCondition(), popupBrowserContextCondition()),
    "additionalProperties" to false,
)

private fun popupBrowserAuditionInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to popupBrowserContextProperties() + mapOf(
        "shouldAudition" to mapOf("type" to "boolean"),
    ),
    "required" to popupBrowserContextRequired() + "shouldAudition",
    "allOf" to listOf(deviceTargetCondition(), popupBrowserContextCondition()),
    "additionalProperties" to false,
)

private fun popupBrowserCommitInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to popupBrowserContextProperties() + mapOf(
        "resultBankIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 63),
        "expectedResultName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
        "confirmCommit" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true because commit can insert or destructively replace a device.",
        ),
    ),
    "required" to popupBrowserContextRequired() + listOf(
        "resultBankIndex", "expectedResultName", "confirmCommit",
    ),
    "allOf" to listOf(deviceTargetCondition(), popupBrowserContextCondition()),
    "additionalProperties" to false,
)

private fun setDeviceRemoteControlInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + deviceAddressProperties() + mapOf(
        "pageIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 255),
        "expectedPageName" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "description" to "Exact selectedPageName from a ready deviceParameterFocus snapshot.",
        ),
        "parameterIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 7,
            "description" to "Remote Control index in the focused page.",
        ),
        "expectedParameterName" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "description" to "Exact parameter name from the ready focus snapshot.",
        ),
        "valueNormalized" to mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 1.0,
        ),
    ),
    "required" to listOf(
        "trackIndex", "expectedChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName", "pageIndex",
        "expectedPageName", "parameterIndex", "expectedParameterName", "valueNormalized",
    ),
    "additionalProperties" to false,
)

private fun deviceRemoteControlAutomationInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + deviceAddressProperties() + remoteControlAutomationProperties(),
    "required" to listOf(
        "trackIndex",
        "expectedChannelId",
        "deviceIndex",
        "expectedDeviceName",
        "expectedPresetName",
    ) + remoteControlAutomationRequired(),
    "oneOf" to remoteControlAutomationOperationConstraints(),
    "additionalProperties" to false,
)

private fun remoteControlAutomationProperties(): Map<String, Any> = mapOf(
    "pageIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 255),
    "expectedPageName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
    "parameterIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 7),
    "expectedParameterName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
    "expectedHasAutomation" to mapOf(
        "type" to "boolean",
        "description" to "Exact hasAutomation guard from the latest ready Remote Control snapshot.",
    ),
    "operation" to mapOf(
        "type" to "string",
        "enum" to listOf(
            "write_gesture",
            "reset_value",
            "restore_automation_control",
            "delete_all_automation",
        ),
    ),
    "valueNormalized" to mapOf(
        "type" to "number",
        "minimum" to 0.0,
        "maximum" to 1.0,
        "description" to "Required only for write_gesture.",
    ),
    "confirmAutomationWrite" to mapOf(
        "type" to "boolean",
        "const" to true,
        "description" to "Required for write_gesture because Bitwig may record automation at current transport state.",
    ),
    "confirmDeleteAutomation" to mapOf(
        "type" to "boolean",
        "const" to true,
        "description" to "Required only for delete_all_automation.",
    ),
)

private fun remoteControlAutomationRequired(): List<String> = listOf(
    "pageIndex",
    "expectedPageName",
    "parameterIndex",
    "expectedParameterName",
    "expectedHasAutomation",
    "operation",
)

private fun remoteControlAutomationOperationConstraints(): List<Map<String, Any>> = listOf(
    mapOf(
        "properties" to mapOf("operation" to mapOf("const" to "write_gesture")),
        "required" to listOf("valueNormalized", "confirmAutomationWrite"),
        "not" to mapOf("required" to listOf("confirmDeleteAutomation")),
    ),
    mapOf(
        "properties" to mapOf("operation" to mapOf("const" to "reset_value")),
        "not" to mapOf(
            "anyOf" to listOf("valueNormalized", "confirmAutomationWrite", "confirmDeleteAutomation").map {
                mapOf("required" to listOf(it))
            },
        ),
    ),
    mapOf(
        "properties" to mapOf("operation" to mapOf("const" to "restore_automation_control")),
        "not" to mapOf(
            "anyOf" to listOf("valueNormalized", "confirmAutomationWrite", "confirmDeleteAutomation").map {
                mapOf("required" to listOf(it))
            },
        ),
    ),
    mapOf(
        "properties" to mapOf(
            "operation" to mapOf("const" to "delete_all_automation"),
            "expectedHasAutomation" to mapOf("const" to true),
        ),
        "required" to listOf("confirmDeleteAutomation"),
        "not" to mapOf(
            "anyOf" to listOf("valueNormalized", "confirmAutomationWrite").map {
                mapOf("required" to listOf(it))
            },
        ),
    ),
)

private fun setDeviceDirectParameterInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + deviceAddressProperties() + directParameterIdentityProperties() + mapOf(
        "valueNormalized" to mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 1.0,
            "description" to "Target normalized value; the bridge quantizes it at resolution 16384.",
        ),
    ),
    "required" to listOf(
        "trackIndex", "expectedChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName",
        "valueNormalized",
    ),
    "oneOf" to directParameterIdentityConstraint(),
    "additionalProperties" to false,
)

private fun setDeviceDirectParameterPageInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to trackAddressProperties() + deviceAddressProperties() + mapOf(
        "startIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 1_000_000,
            "description" to "Absolute direct-parameter index to place at the start of the 512-item window.",
        ),
    ),
    "required" to listOf(
        "trackIndex", "expectedChannelId", "deviceIndex", "expectedDeviceName", "expectedPresetName",
        "startIndex",
    ),
    "additionalProperties" to false,
)

private fun setDevicePresetFilterInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to deviceTargetAddressProperties() + mapOf(
        "categoryIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 511),
        "expectedCategoryName" to mapOf(
            "type" to "string",
            "maxLength" to 256,
            "description" to "Exact category name at categoryIndex from the focused snapshot.",
        ),
        "creatorIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 511),
        "expectedCreatorName" to mapOf(
            "type" to "string",
            "maxLength" to 256,
            "description" to "Exact creator name at creatorIndex from the focused snapshot.",
        ),
    ),
    "required" to deviceTargetAddressRequired(),
    "allOf" to listOf(deviceTargetCondition()),
    "anyOf" to listOf(
        mapOf("required" to listOf("categoryIndex", "expectedCategoryName")),
        mapOf("required" to listOf("creatorIndex", "expectedCreatorName")),
    ),
    "additionalProperties" to false,
)

private fun loadDevicePresetInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to (deviceTargetAddressProperties() - "expectedPresetName") + mapOf(
        "deviceIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 15,
            "description" to "Observed device bank index from bitwig_get_project.",
        ),
        "expectedDeviceName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 256),
        "expectedCurrentPresetName" to mapOf(
            "type" to "string",
            "maxLength" to 256,
            "description" to "Exact current preset guard from the latest project snapshot; may be empty.",
        ),
        "presetIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 511,
            "description" to "Target index in deviceParameterFocus.presetNames.",
        ),
        "expectedTargetPresetName" to mapOf(
            "type" to "string",
            "minLength" to 1,
            "maxLength" to 256,
            "description" to "Exact target preset name at presetIndex.",
        ),
    ),
    "required" to listOf(
        "deviceIndex", "expectedDeviceName", "expectedCurrentPresetName",
        "presetIndex", "expectedTargetPresetName",
    ),
    "allOf" to listOf(deviceTargetCondition()),
    "additionalProperties" to false,
)

private fun deviceAddressProperties(): Map<String, Any> = mapOf(
    "deviceIndex" to mapOf(
        "type" to "integer",
        "minimum" to 0,
        "maximum" to 15,
        "description" to "Observed device bank index from bitwig_get_project.",
    ),
    "expectedDeviceName" to mapOf(
        "type" to "string",
        "minLength" to 1,
        "description" to "Exact device name guard from the latest project snapshot.",
    ),
    "expectedPresetName" to mapOf(
        "type" to "string",
        "maxLength" to 256,
        "description" to "Exact preset name guard from the latest project snapshot; may be empty.",
    ),
)

private fun recordInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "confirmRecord" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true because recording can create or overwrite project content.",
        ),
    ),
    "required" to listOf("confirmRecord"),
    "additionalProperties" to false,
)

private fun transportNavigationInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "expectedPlaying" to mapOf(
            "type" to "boolean",
            "description" to "Exact playing state from a fresh bitwig_get_transport snapshot.",
        ),
        "expectedRecording" to mapOf(
            "type" to "boolean",
            "const" to false,
            "description" to "Must be false; navigation is blocked during recording.",
        ),
        "expectedPositionBeats" to mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 10_000_000.0,
            "description" to "Exact current Transport beat position.",
        ),
        "expectedPlayStartPositionBeats" to mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 10_000_000.0,
            "description" to "Exact current official play-start beat position.",
        ),
        "confirmNavigation" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Explicitly confirms the audible Transport navigation/retrigger.",
        ),
    ),
    "required" to listOf(
        "expectedPlaying", "expectedRecording", "expectedPositionBeats",
        "expectedPlayStartPositionBeats", "confirmNavigation",
    ),
    "additionalProperties" to false,
)

private fun startMasterRecordingInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "expectedProjectName" to mapOf(
            "type" to "string",
            "maxLength" to 256,
            "description" to "Exact project name guard from bitwig_get_project; may be empty for an unsaved project.",
        ),
        "expectedActive" to mapOf(
            "type" to "boolean",
            "const" to false,
            "description" to "Must match an inactive Master Recording snapshot.",
        ),
        "confirmStart" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true because this starts a new Master output recording.",
        ),
    ),
    "required" to listOf("expectedProjectName", "expectedActive", "confirmStart"),
    "additionalProperties" to false,
)

private fun stopMasterRecordingInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "expectedProjectName" to mapOf(
            "type" to "string",
            "maxLength" to 256,
            "description" to "Exact project name guard from bitwig_get_project; may be empty for an unsaved project.",
        ),
        "expectedActive" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must match an active Master Recording snapshot.",
        ),
        "expectedMinimumDurationMilliseconds" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to Int.MAX_VALUE,
            "description" to "Reject stopping if the current official duration is lower than this fresh snapshot guard.",
        ),
        "confirmStop" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Must be true because stopping finalizes the current Master Recording.",
        ),
    ),
    "required" to listOf(
        "expectedProjectName", "expectedActive", "expectedMinimumDurationMilliseconds", "confirmStop",
    ),
    "additionalProperties" to false,
)

private fun projectBankPageInputSchema(bankName: String): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "startIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 1_000_000,
            "description" to "Absolute zero-based $bankName window start index.",
        ),
    ),
    "required" to listOf("startIndex"),
    "additionalProperties" to false,
)

private fun projectCueInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "volumeNormalized" to mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 1.0,
            "description" to "Official project Cue output volume.",
        ),
        "mixNormalized" to mapOf(
            "type" to "number",
            "minimum" to 0.0,
            "maximum" to 1.0,
            "description" to "Official mix between Cue bus and studio/master bus.",
        ),
    ),
    "anyOf" to listOf(
        mapOf("required" to listOf("volumeNormalized")),
        mapOf("required" to listOf("mixNormalized")),
    ),
    "additionalProperties" to false,
)

private fun grooveSettingsInputSchema(): Map<String, Any> {
    val normalized = { description: String ->
        mapOf("type" to "number", "minimum" to 0.0, "maximum" to 1.0, "description" to description)
    }
    val fields = listOf(
        "enabled",
        "shuffleAmountNormalized",
        "shuffleRateNormalized",
        "accentAmountNormalized",
        "accentRateNormalized",
        "accentPhaseNormalized",
    )
    return mapOf(
        "type" to "object",
        "properties" to mapOf(
            "enabled" to mapOf("type" to "boolean"),
            "shuffleAmountNormalized" to normalized("Global shuffle amount, normalized 0..1."),
            "shuffleRateNormalized" to normalized("Global shuffle-rate selector, normalized 0..1."),
            "accentAmountNormalized" to normalized("Global accent amount, normalized 0..1."),
            "accentRateNormalized" to normalized("Global accent-rate selector, normalized 0..1."),
            "accentPhaseNormalized" to normalized("Global accent phase, normalized 0..1."),
        ),
        "anyOf" to fields.map { mapOf("required" to listOf(it)) },
        "additionalProperties" to false,
    )
}

private fun clearProjectTrackStatesInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "clearSolo" to mapOf("type" to "boolean", "const" to true),
        "clearMute" to mapOf("type" to "boolean", "const" to true),
        "clearArm" to mapOf("type" to "boolean", "const" to true),
    ),
    "anyOf" to listOf("clearSolo", "clearMute", "clearArm").map {
        mapOf("required" to listOf(it))
    },
    "additionalProperties" to false,
)

private fun vuMeterHistoryInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "maximumFrames" to mapOf(
            "type" to "integer",
            "minimum" to 1,
            "maximum" to 120,
            "default" to 20,
            "description" to "Maximum returned 100 ms frames. Without afterSequence, returns the newest frames.",
        ),
        "afterSequence" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "description" to "Return frames newer than this sequence for incremental polling.",
        ),
        "trackChannelIds" to mapOf(
            "type" to "array",
            "items" to mapOf("type" to "string", "minLength" to 1),
            "minItems" to 1,
            "maxItems" to 64,
            "uniqueItems" to true,
            "description" to "Optional stable channelId filter. Omit to include every track in each observed frame.",
        ),
        "includeMaster" to mapOf(
            "type" to "boolean",
            "default" to true,
        ),
    ),
    "additionalProperties" to false,
)

private fun sendTargetChangesInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "maximumChanges" to mapOf(
            "type" to "integer",
            "minimum" to 1,
            "maximum" to 256,
            "default" to 100,
        ),
        "afterRevision" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "description" to "Return changes newer than this revision for incremental polling.",
        ),
        "trackChannelIds" to mapOf(
            "type" to "array",
            "items" to mapOf("type" to "string", "minLength" to 1),
            "minItems" to 1,
            "maxItems" to 64,
            "uniqueItems" to true,
        ),
        "includeInitialObservations" to mapOf(
            "type" to "boolean",
            "default" to true,
            "description" to "Include target_observed entries created when a Send destination first becomes ready.",
        ),
    ),
    "additionalProperties" to false,
)

private fun projectChangesInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "maximumChanges" to mapOf(
            "type" to "integer",
            "minimum" to 1,
            "maximum" to 256,
            "default" to 100,
        ),
        "afterRevision" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "description" to "Return coalesced changes newer than this bridge revision.",
        ),
        "domains" to mapOf(
            "type" to "array",
            "items" to mapOf(
                "type" to "string",
                "enum" to listOf(
                    "project", "windows", "track_structure", "playing_notes", "mixer_routing", "device_chains",
                    "device_parameters", "launcher", "cue_markers", "popup_browser", "transport",
                    "groove", "master_recording", "selected_clips",
                ),
            ),
            "minItems" to 1,
            "maxItems" to 14,
            "uniqueItems" to true,
            "description" to "Optional changed-domain filter. Revisions remain global across all domains.",
        ),
        "includeBaseline" to mapOf(
            "type" to "boolean",
            "default" to true,
            "description" to "Include the initial baseline_observed event.",
        ),
    ),
    "additionalProperties" to false,
)

private fun applicationActionsPageInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "startIndex" to mapOf(
            "type" to "integer",
            "minimum" to 0,
            "maximum" to 1_000_000,
            "default" to 0,
            "description" to "Absolute catalog index; each page contains at most 128 actions.",
        ),
    ),
    "additionalProperties" to false,
)

private fun applicationActionInvokeInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "actionId" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 1_024),
        "expectedName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 1_024),
        "expectedCategoryId" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 1_024),
        "expectedCategoryName" to mapOf("type" to "string", "minLength" to 1, "maxLength" to 1_024),
        "expectedMenuItemText" to mapOf(
            "type" to "string",
            "maxLength" to 1_024,
            "description" to "Exact current menu item text; may be empty.",
        ),
        "confirmInvoke" to mapOf("type" to "boolean", "const" to true),
        "confirmUiContextDependent" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Acknowledges that the action target/effect depends on current Bitwig UI focus.",
        ),
    ),
    "required" to listOf(
        "actionId", "expectedName", "expectedCategoryId", "expectedCategoryName", "expectedMenuItemText",
        "confirmInvoke", "confirmUiContextDependent",
    ),
    "additionalProperties" to false,
)

private fun automationWriteInputSchema(): Map<String, Any> {
    val writableFields = listOf("mode", "arrangerEnabled", "launcherEnabled", "resetOverrides")
    val enableConfirmationRule = { field: String ->
        mapOf(
            "if" to mapOf(
                "properties" to mapOf(field to mapOf("const" to true)),
                "required" to listOf(field),
            ),
            "then" to mapOf("required" to listOf("confirmAutomationWrite")),
        )
    }
    return mapOf(
        "type" to "object",
        "properties" to mapOf(
            "mode" to mapOf("type" to "string", "enum" to listOf("latch", "touch", "write")),
            "arrangerEnabled" to mapOf("type" to "boolean"),
            "launcherEnabled" to mapOf("type" to "boolean"),
            "resetOverrides" to mapOf(
                "type" to "boolean",
                "const" to true,
                "description" to "When provided, must be true and clears current automation overrides.",
            ),
            "confirmAutomationWrite" to mapOf(
                "type" to "boolean",
                "const" to true,
                "description" to "Required when enabling Arranger or Launcher automation write.",
            ),
        ),
        "anyOf" to writableFields.map { mapOf("required" to listOf(it)) },
        "allOf" to listOf(enableConfirmationRule("arrangerEnabled"), enableConfirmationRule("launcherEnabled")),
        "additionalProperties" to false,
    )
}

private fun recordingQuantizationInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "grid" to mapOf("type" to "string", "enum" to listOf("OFF", "1/32", "1/16", "1/8", "1/4")),
        "quantizeNoteLength" to mapOf("type" to "boolean"),
    ),
    "anyOf" to listOf("grid", "quantizeNoteLength").map { mapOf("required" to listOf(it)) },
    "additionalProperties" to false,
)

private fun audioEngineInputSchema(): Map<String, Any> = mapOf(
    "type" to "object",
    "properties" to mapOf(
        "active" to mapOf("type" to "boolean"),
        "confirmDeactivate" to mapOf(
            "type" to "boolean",
            "const" to true,
            "description" to "Required when active=false because deactivation interrupts audio processing.",
        ),
    ),
    "required" to listOf("active"),
    "allOf" to listOf(
        mapOf(
            "if" to mapOf("properties" to mapOf("active" to mapOf("const" to false))),
            "then" to mapOf("required" to listOf("confirmDeactivate")),
        ),
    ),
    "additionalProperties" to false,
)

private fun transportSettingsInputSchema(): Map<String, Any> {
    val booleanFields = listOf(
        "arrangerOverdubEnabled", "launcherOverdubEnabled", "loopEnabled", "punchInEnabled",
        "punchOutEnabled", "metronomeEnabled", "metronomeTicksEnabled", "fillModeActive",
        "metronomeAudibleDuringPreRoll",
    )
    val writableFields = booleanFields + listOf(
        "loopStartBeats", "loopDurationBeats", "punchInPositionBeats", "punchOutPositionBeats",
        "metronomeVolumeNormalized", "preRoll",
        "timeSignatureNumerator", "timeSignatureDenominator", "defaultLaunchQuantization",
        "playStartPositionBeats", "crossfadeNormalized", "clipLauncherPostRecordingAction",
        "clipLauncherPostRecordingTimeOffsetBeats",
    )
    val properties = linkedMapOf<String, Any>()
    booleanFields.forEach { properties[it] = mapOf("type" to "boolean") }
    properties["loopStartBeats"] = mapOf(
        "type" to "number",
        "minimum" to 0.0,
        "maximum" to 10_000_000.0,
    )
    properties["loopDurationBeats"] = mapOf(
        "type" to "number",
        "exclusiveMinimum" to 0.0,
        "maximum" to 10_000_000.0,
    )
    properties["punchInPositionBeats"] = mapOf(
        "type" to "number",
        "minimum" to 0.0,
        "maximum" to 10_000_000.0,
        "description" to "Absolute Punch In position in beats; must be provided with punchOutPositionBeats.",
    )
    properties["punchOutPositionBeats"] = mapOf(
        "type" to "number",
        "minimum" to 0.0,
        "maximum" to 10_000_000.0,
        "description" to "Absolute Punch Out position in beats; must be greater than Punch In.",
    )
    properties["metronomeVolumeNormalized"] = mapOf(
        "type" to "number",
        "minimum" to 0.0,
        "maximum" to 1.0,
    )
    properties["preRoll"] = mapOf(
        "type" to "string",
        "enum" to listOf("none", "one_bar", "two_bars", "four_bars"),
    )
    properties["timeSignatureNumerator"] = mapOf(
        "type" to "integer",
        "minimum" to 1,
        "maximum" to 64,
    )
    properties["timeSignatureDenominator"] = mapOf(
        "type" to "integer",
        "enum" to listOf(1, 2, 4, 8, 16, 32, 64),
    )
    properties["defaultLaunchQuantization"] = mapOf(
        "type" to "string",
        "enum" to listOf("none", "8", "4", "2", "1", "1/2", "1/4", "1/8", "1/16"),
    )
    properties["playStartPositionBeats"] = mapOf(
        "type" to "number",
        "minimum" to 0.0,
        "maximum" to 10_000_000.0,
    )
    properties["crossfadeNormalized"] = mapOf(
        "type" to "number",
        "minimum" to 0.0,
        "maximum" to 1.0,
    )
    properties["clipLauncherPostRecordingAction"] = mapOf(
        "type" to "string",
        "enum" to listOf(
            "off", "play_recorded", "record_next_free_slot", "stop", "return_to_arrangement",
            "return_to_previous_clip", "play_random",
        ),
    )
    properties["clipLauncherPostRecordingTimeOffsetBeats"] = mapOf(
        "type" to "number",
        "minimum" to 0.0,
        "maximum" to 10_000_000.0,
    )
    return mapOf(
        "type" to "object",
        "properties" to properties,
        "anyOf" to writableFields.map { mapOf("required" to listOf(it)) },
        "dependentRequired" to mapOf(
            "timeSignatureNumerator" to listOf("timeSignatureDenominator"),
            "timeSignatureDenominator" to listOf("timeSignatureNumerator"),
            "punchInPositionBeats" to listOf("punchOutPositionBeats"),
            "punchOutPositionBeats" to listOf("punchInPositionBeats"),
        ),
        "additionalProperties" to false,
    )
}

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
        "noteExpressions" to mapOf(
            "type" to "array",
            "maxItems" to 2_048,
            "description" to "Optional sparse per-note expression updates addressed by zero-based noteIndex into notes. Each noteIndex may occur once.",
            "items" to mapOf(
                "type" to "object",
                "properties" to mapOf(
                    "noteIndex" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 2_047),
                    "releaseVelocityNormalized" to normalizedExpressionSchema(),
                    "velocitySpread" to normalizedExpressionSchema(),
                    "pan" to bipolarExpressionSchema(),
                    "timbre" to bipolarExpressionSchema(),
                    "pressure" to normalizedExpressionSchema(),
                    "gain" to normalizedExpressionSchema(),
                    "transpose" to mapOf("type" to "number", "minimum" to -96.0, "maximum" to 96.0),
                    "chance" to normalizedExpressionSchema(),
                    "occurrence" to mapOf(
                        "type" to "string",
                        "enum" to listOf(
                            "always", "first", "not_first", "prev", "not_prev", "prev_channel",
                            "not_prev_channel", "prev_key", "not_prev_key", "fill", "not_fill",
                        ),
                    ),
                    "recurrenceLength" to mapOf("type" to "integer", "minimum" to 1, "maximum" to 8),
                    "recurrenceMask" to mapOf("type" to "integer", "minimum" to 0, "maximum" to 255),
                    "repeatCount" to mapOf("type" to "integer", "minimum" to -127, "maximum" to 127),
                    "repeatCurve" to bipolarExpressionSchema(),
                    "repeatVelocityEnd" to bipolarExpressionSchema(),
                    "repeatVelocityCurve" to bipolarExpressionSchema(),
                    "muted" to mapOf("type" to "boolean"),
                ),
                "required" to listOf("noteIndex"),
                "anyOf" to listOf(
                    "releaseVelocityNormalized", "velocitySpread", "pan", "timbre", "pressure", "gain",
                    "transpose", "chance", "occurrence", "recurrenceLength", "recurrenceMask", "repeatCount",
                    "repeatCurve", "repeatVelocityEnd", "repeatVelocityCurve", "muted",
                ).map { mapOf("required" to listOf(it)) },
                "dependentRequired" to mapOf(
                    "recurrenceLength" to listOf("recurrenceMask"),
                    "recurrenceMask" to listOf("recurrenceLength"),
                ),
                "additionalProperties" to false,
            ),
        ),
    ),
    "required" to listOf("target", "stepSizeBeats", "notes"),
    "additionalProperties" to false,
)

private fun normalizedExpressionSchema(): Map<String, Any> =
    mapOf("type" to "number", "minimum" to 0.0, "maximum" to 1.0)

private fun bipolarExpressionSchema(): Map<String, Any> =
    mapOf("type" to "number", "minimum" to -1.0, "maximum" to 1.0)

private fun JsonObject.toStructuredMap(): Map<String, Any?> {
    val type = object : TypeToken<Map<String, Any?>>() {}.type
    return Gson().fromJson(this, type)
}
