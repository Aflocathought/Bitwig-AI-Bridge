package dev.codex.bitwig.bridge

import com.bitwig.extension.controller.ControllerExtension
import com.bitwig.extension.controller.ControllerExtensionDefinition
import com.bitwig.extension.controller.api.Application
import com.bitwig.extension.controller.api.Clip
import com.bitwig.extension.controller.api.Channel
import com.bitwig.extension.controller.api.ChannelBank
import com.bitwig.extension.controller.api.ChainSelector
import com.bitwig.extension.controller.api.ControllerHost
import com.bitwig.extension.controller.api.CueMarkerBank
import com.bitwig.extension.controller.api.CursorDevice
import com.bitwig.extension.controller.api.CursorRemoteControlsPage
import com.bitwig.extension.controller.api.CursorTrack
import com.bitwig.extension.controller.api.DeviceBank
import com.bitwig.extension.controller.api.DeviceLayerBank
import com.bitwig.extension.controller.api.DirectParameterValueDisplayObserver
import com.bitwig.extension.controller.api.DrumPadBank
import com.bitwig.extension.controller.api.Groove
import com.bitwig.extension.controller.api.MasterRecorder
import com.bitwig.extension.controller.api.MasterTrack
import com.bitwig.extension.controller.api.BrowserFilterColumn
import com.bitwig.extension.controller.api.BrowserFilterItem
import com.bitwig.extension.controller.api.BrowserFilterItemBank
import com.bitwig.extension.controller.api.BrowserResultsItemBank
import com.bitwig.extension.controller.api.NoteOccurrence
import com.bitwig.extension.controller.api.NoteStep
import com.bitwig.extension.controller.api.Parameter
import com.bitwig.extension.controller.api.Project
import com.bitwig.extension.controller.api.PopupBrowser
import com.bitwig.extension.controller.api.RemoteConnection
import com.bitwig.extension.controller.api.RemoteSocket
import com.bitwig.extension.controller.api.SceneBank
import com.bitwig.extension.controller.api.Track
import com.bitwig.extension.controller.api.TrackBank
import com.bitwig.extension.controller.api.TrackBankContentFilter
import com.bitwig.extension.controller.api.Transport
import dev.codex.bitwig.bridge.protocol.ClipCommands
import dev.codex.bitwig.bridge.protocol.ClipNoteSnapshot
import dev.codex.bitwig.bridge.protocol.ClipNoteEditRequest
import dev.codex.bitwig.bridge.protocol.ClipNoteUpdate
import dev.codex.bitwig.bridge.protocol.ClipPropertiesSnapshot
import dev.codex.bitwig.bridge.protocol.ClipPropertiesUpdateRequest
import dev.codex.bitwig.bridge.protocol.ClipSelectionSnapshot
import dev.codex.bitwig.bridge.protocol.ClipTarget
import dev.codex.bitwig.bridge.protocol.ClipTrackSnapshot
import dev.codex.bitwig.bridge.protocol.ClipWriteRequest
import dev.codex.bitwig.bridge.protocol.CommandRouter
import dev.codex.bitwig.bridge.protocol.AutomationWriteSettingsRequest
import dev.codex.bitwig.bridge.protocol.ApplicationActionInvokeRequest
import dev.codex.bitwig.bridge.protocol.ApplicationActionSnapshot
import dev.codex.bitwig.bridge.protocol.ApplicationActionsSnapshot
import dev.codex.bitwig.bridge.protocol.BoundedProjectChangeFeed
import dev.codex.bitwig.bridge.protocol.BoundedSendTargetChangeFeed
import dev.codex.bitwig.bridge.protocol.BoundedVuMeterHistory
import dev.codex.bitwig.bridge.protocol.CueMarkerAddressRequest
import dev.codex.bitwig.bridge.protocol.CueMarkerLaunchRequest
import dev.codex.bitwig.bridge.protocol.CueMarkerMoveRequest
import dev.codex.bitwig.bridge.protocol.CueMarkerRenameRequest
import dev.codex.bitwig.bridge.protocol.DeviceInsertRequest
import dev.codex.bitwig.bridge.protocol.DeviceInsertionLocation
import dev.codex.bitwig.bridge.protocol.DeviceAddressRequest
import dev.codex.bitwig.bridge.protocol.DeviceActiveChainUpdateRequest
import dev.codex.bitwig.bridge.protocol.DeviceEnabledUpdateRequest
import dev.codex.bitwig.bridge.protocol.DeviceUiUpdateRequest
import dev.codex.bitwig.bridge.protocol.DeviceDirectParameterUpdateRequest
import dev.codex.bitwig.bridge.protocol.DeviceDirectParameterUpdateResult
import dev.codex.bitwig.bridge.protocol.DeviceDirectParameterPageRequest
import dev.codex.bitwig.bridge.protocol.DeviceMovePlacement
import dev.codex.bitwig.bridge.protocol.DeviceMoveRequest
import dev.codex.bitwig.bridge.protocol.DeviceNestedBankKind
import dev.codex.bitwig.bridge.protocol.DeviceNestedBankPageRequest
import dev.codex.bitwig.bridge.protocol.DeviceNestedChannelAddressRequest
import dev.codex.bitwig.bridge.protocol.DeviceNestedDeviceAddressRequest
import dev.codex.bitwig.bridge.protocol.DeviceNestedDeviceEnabledUpdateRequest
import dev.codex.bitwig.bridge.protocol.DeviceNestedDeviceInsertRequest
import dev.codex.bitwig.bridge.protocol.DeviceNestedDeviceMoveRequest
import dev.codex.bitwig.bridge.protocol.DeviceNestedDevicePageRequest
import dev.codex.bitwig.bridge.protocol.DeviceNestedDeviceReplaceRequest
import dev.codex.bitwig.bridge.protocol.DeviceNestedChannelMixerUpdateRequest
import dev.codex.bitwig.bridge.protocol.DeviceNestedChannelMixerUpdateResult
import dev.codex.bitwig.bridge.protocol.DeviceParameterFocusRequest
import dev.codex.bitwig.bridge.protocol.DevicePresetFilterRequest
import dev.codex.bitwig.bridge.protocol.DevicePresetLoadRequest
import dev.codex.bitwig.bridge.protocol.DeviceProvider
import dev.codex.bitwig.bridge.protocol.DeviceReplaceRequest
import dev.codex.bitwig.bridge.protocol.DeviceRemoteControlUpdateRequest
import dev.codex.bitwig.bridge.protocol.DeviceRemoteControlUpdateResult
import dev.codex.bitwig.bridge.protocol.DeviceRemoteControlAutomationRequest
import dev.codex.bitwig.bridge.protocol.JsonLineSession
import dev.codex.bitwig.bridge.protocol.GrooveCommands
import dev.codex.bitwig.bridge.protocol.GrooveParameterSnapshot
import dev.codex.bitwig.bridge.protocol.GrooveSettingsRequest
import dev.codex.bitwig.bridge.protocol.GrooveSnapshot
import dev.codex.bitwig.bridge.protocol.LauncherAbsoluteSlotSelectRequest
import dev.codex.bitwig.bridge.protocol.LauncherClipAddressRequest
import dev.codex.bitwig.bridge.protocol.LauncherClipCreateAtOrAfterRequest
import dev.codex.bitwig.bridge.protocol.LauncherClipDeleteRequest
import dev.codex.bitwig.bridge.protocol.LauncherClipColorUpdateRequest
import dev.codex.bitwig.bridge.protocol.LauncherClipDuplicateUnspecifiedRequest
import dev.codex.bitwig.bridge.protocol.LauncherClipLaunchRequest
import dev.codex.bitwig.bridge.protocol.LauncherClipRecordRequest
import dev.codex.bitwig.bridge.protocol.LauncherClipRecordAtOrAfterRequest
import dev.codex.bitwig.bridge.protocol.LauncherSlotTargetRequest
import dev.codex.bitwig.bridge.protocol.LauncherClipTargetRequest
import dev.codex.bitwig.bridge.protocol.LauncherClipTransferRequest
import dev.codex.bitwig.bridge.protocol.LauncherClipTransformRequest
import dev.codex.bitwig.bridge.protocol.LauncherPatternSnapshot
import dev.codex.bitwig.bridge.protocol.LauncherStopRequest
import dev.codex.bitwig.bridge.protocol.MasterMixerUpdateRequest
import dev.codex.bitwig.bridge.protocol.MasterColorUpdateRequest
import dev.codex.bitwig.bridge.protocol.MasterRecordingCommands
import dev.codex.bitwig.bridge.protocol.MasterRecordingSnapshot
import dev.codex.bitwig.bridge.protocol.MasterDeviceAddressRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceCommands
import dev.codex.bitwig.bridge.protocol.MasterDeviceDirectParameterPageRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceDirectParameterUpdateRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceEnabledUpdateRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceInsertRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceMoveRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceNestedBankPageRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceNestedChannelAddressRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceNestedChannelMixerUpdateRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceNestedDeviceAddressRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceNestedDeviceEnabledUpdateRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceNestedDeviceInsertRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceNestedDeviceMoveRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceNestedDevicePageRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceNestedDeviceReplaceRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceParameterFocusRequest
import dev.codex.bitwig.bridge.protocol.MasterDevicePresetFilterRequest
import dev.codex.bitwig.bridge.protocol.MasterDevicePresetLoadRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceRemoteControlUpdateRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceRemoteControlAutomationRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceReplaceRequest
import dev.codex.bitwig.bridge.protocol.MasterDeviceUiUpdateRequest
import dev.codex.bitwig.bridge.protocol.MasterTrackSnapshot
import dev.codex.bitwig.bridge.protocol.NestedDeviceDirectParameterPageRequest
import dev.codex.bitwig.bridge.protocol.NestedDeviceDirectParameterUpdateRequest
import dev.codex.bitwig.bridge.protocol.NestedDeviceCrossChainTransferRequest
import dev.codex.bitwig.bridge.protocol.NestedDeviceActiveChainUpdateRequest
import dev.codex.bitwig.bridge.protocol.NestedDeviceParameterAddressRequest
import dev.codex.bitwig.bridge.protocol.NestedDeviceParameterFocusRequest
import dev.codex.bitwig.bridge.protocol.NestedDevicePresetFilterRequest
import dev.codex.bitwig.bridge.protocol.NestedDevicePresetLoadRequest
import dev.codex.bitwig.bridge.protocol.NestedDeviceRemoteControlUpdateRequest
import dev.codex.bitwig.bridge.protocol.NestedDeviceRemoteControlAutomationRequest
import dev.codex.bitwig.bridge.protocol.NestedDeviceUiUpdateRequest
import dev.codex.bitwig.bridge.protocol.ProjectCommands
import dev.codex.bitwig.bridge.protocol.ProjectDeviceSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectDeviceParameterFocusSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectDeviceChainSelectorSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectNestedDeviceParameterFocusSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectDirectParameterSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectCueMarkerSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectCueUpdateRequest
import dev.codex.bitwig.bridge.protocol.ProjectChangeFeedSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectNestedChannelBankSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectNestedChannelSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectRemoteControlSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectSceneSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectSendSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectTrackSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectTrackStateClearRequest
import dev.codex.bitwig.bridge.protocol.RemoteControlAutomationOperation
import dev.codex.bitwig.bridge.protocol.RemoteControlAutomationResult
import dev.codex.bitwig.bridge.protocol.RecordingQuantizationSettingsRequest
import dev.codex.bitwig.bridge.protocol.PopupBrowserAuditionRequest
import dev.codex.bitwig.bridge.protocol.PopupBrowserColumn
import dev.codex.bitwig.bridge.protocol.PopupBrowserColumnSnapshot
import dev.codex.bitwig.bridge.protocol.PopupBrowserCommitRequest
import dev.codex.bitwig.bridge.protocol.PopupBrowserContentTypeRequest
import dev.codex.bitwig.bridge.protocol.PopupBrowserContextGuard
import dev.codex.bitwig.bridge.protocol.PopupBrowserContextSnapshot
import dev.codex.bitwig.bridge.protocol.PopupBrowserFilterRequest
import dev.codex.bitwig.bridge.protocol.PopupBrowserItemSnapshot
import dev.codex.bitwig.bridge.protocol.PopupBrowserOperation
import dev.codex.bitwig.bridge.protocol.PopupBrowserPageRequest
import dev.codex.bitwig.bridge.protocol.PopupBrowserResultRequest
import dev.codex.bitwig.bridge.protocol.PopupBrowserSnapshot
import dev.codex.bitwig.bridge.protocol.PopupBrowserTarget
import dev.codex.bitwig.bridge.protocol.SceneBatchCreateRequest
import dev.codex.bitwig.bridge.protocol.SceneBatchItemRequest
import dev.codex.bitwig.bridge.protocol.SceneBatchTransferRequest
import dev.codex.bitwig.bridge.protocol.SceneColorUpdateRequest
import dev.codex.bitwig.bridge.protocol.SceneLaunchRequest
import dev.codex.bitwig.bridge.protocol.SceneLaunchReleaseRequest
import dev.codex.bitwig.bridge.protocol.SceneMovePlacement
import dev.codex.bitwig.bridge.protocol.SceneMoveRequest
import dev.codex.bitwig.bridge.protocol.SceneRenameRequest
import dev.codex.bitwig.bridge.protocol.SceneTargetRequest
import dev.codex.bitwig.bridge.protocol.SelectedArrangerClipGuardRequest
import dev.codex.bitwig.bridge.protocol.SelectedLauncherClipGuardRequest
import dev.codex.bitwig.bridge.protocol.SendTargetChangeFeedSnapshot
import dev.codex.bitwig.bridge.protocol.SendTargetIdentitySnapshot
import dev.codex.bitwig.bridge.protocol.TrackAddressRequest
import dev.codex.bitwig.bridge.protocol.TrackLastLauncherClipLaunchRequest
import dev.codex.bitwig.bridge.protocol.TrackLauncherStopRequest
import dev.codex.bitwig.bridge.protocol.TrackBatchMoveRequest
import dev.codex.bitwig.bridge.protocol.TrackBatchCopyRequest
import dev.codex.bitwig.bridge.protocol.TrackCreateRequest
import dev.codex.bitwig.bridge.protocol.TrackColorUpdateRequest
import dev.codex.bitwig.bridge.protocol.TrackGroupExpandedUpdateRequest
import dev.codex.bitwig.bridge.protocol.TrackGroupEnterRequest
import dev.codex.bitwig.bridge.protocol.TrackGroupNavigationResult
import dev.codex.bitwig.bridge.protocol.TrackGroupParentNavigationRequest
import dev.codex.bitwig.bridge.protocol.TrackGroupViewSnapshot
import dev.codex.bitwig.bridge.protocol.TrackUiNavigationOperation
import dev.codex.bitwig.bridge.protocol.TrackUiNavigationRequest
import dev.codex.bitwig.bridge.protocol.TrackCreationType
import dev.codex.bitwig.bridge.protocol.TrackMixerUpdateRequest
import dev.codex.bitwig.bridge.protocol.TrackNoteAuditionSessionSnapshot
import dev.codex.bitwig.bridge.protocol.TrackNotesAuditionRequest
import dev.codex.bitwig.bridge.protocol.TrackNotesAuditionResult
import dev.codex.bitwig.bridge.protocol.TrackNotesAuditionStopRequest
import dev.codex.bitwig.bridge.protocol.TrackNotesAuditionStopResult
import dev.codex.bitwig.bridge.protocol.TrackMovePlacement
import dev.codex.bitwig.bridge.protocol.TrackMoveRequest
import dev.codex.bitwig.bridge.protocol.TrackRenameRequest
import dev.codex.bitwig.bridge.protocol.TrackPerformanceRoutingUpdateRequest
import dev.codex.bitwig.bridge.protocol.TrackSendUpdateRequest
import dev.codex.bitwig.bridge.protocol.TrackSendUpdateResult
import dev.codex.bitwig.bridge.protocol.TrackPitchNameSnapshot
import dev.codex.bitwig.bridge.protocol.TrackPlayingNoteSnapshot
import dev.codex.bitwig.bridge.protocol.TopLevelDeviceAddressRequest
import dev.codex.bitwig.bridge.protocol.TopLevelDeviceBatchMovePlacement
import dev.codex.bitwig.bridge.protocol.TopLevelDeviceBatchMoveRequest
import dev.codex.bitwig.bridge.protocol.TopLevelDeviceChainAddressRequest
import dev.codex.bitwig.bridge.protocol.TopLevelDeviceCrossChainTransferRequest
import dev.codex.bitwig.bridge.protocol.TopLevelDeviceCrossChainTransferResult
import dev.codex.bitwig.bridge.protocol.TopLevelDeviceIdentityRequest
import dev.codex.bitwig.bridge.protocol.TransportCommands
import dev.codex.bitwig.bridge.protocol.TransportNavigationRequest
import dev.codex.bitwig.bridge.protocol.TransportSettingsRequest
import dev.codex.bitwig.bridge.protocol.TransportSnapshot
import dev.codex.bitwig.bridge.protocol.VuMeterChannelSnapshot
import dev.codex.bitwig.bridge.protocol.VuMeterHistorySnapshot
import dev.codex.bitwig.bridge.protocol.VuMeterLevelSnapshot
import java.nio.charset.StandardCharsets
import java.util.ArrayDeque
import java.util.IdentityHashMap
import java.util.UUID
import kotlin.math.roundToInt

class AiBridgeExtension(
    definition: ControllerExtensionDefinition,
    host: ControllerHost,
) : ControllerExtension(definition, host) {
    private val controllerHost = host
    private val connections = IdentityHashMap<RemoteConnection, JsonLineSession>()
    private val pendingResponses = ArrayDeque<PendingResponse>()
    private val projectStateLock = Any()
    private val clipNoteStateLock = Any()
    private val grooveStateLock = Any()
    private val masterRecordingStateLock = Any()
    private val trackNoteAuditionStateLock = Any()
    private val grooveObservationMasks = IntArray(GrooveParameterKind.entries.size)
    private val observedProjectTracks = Array(PROJECT_TRACK_CAPACITY) { MutableProjectTrack(it) }
    private val observedMasterTrack = MutableMasterTrack()
    private val observedRootTrackGroup = MutableTrackGroupView()
    private val observedShownTopLevelTrackGroup = MutableTrackGroupView()
    private val extensionStartNanos = System.nanoTime()
    private val vuMeterHistory = BoundedVuMeterHistory(
        VU_HISTORY_CAPACITY,
        VU_RANGE,
        VU_HISTORY_SAMPLE_INTERVAL_MS,
    )
    private val sendTargetChangeFeed = BoundedSendTargetChangeFeed(SEND_TARGET_CHANGE_CAPACITY)
    private val projectChangeFeed = BoundedProjectChangeFeed(
        PROJECT_CHANGE_CAPACITY,
        PROJECT_CHANGE_COALESCING_INTERVAL_MS,
    )
    private val observedProjectScenes = Array(PROJECT_SCENE_CAPACITY) { MutableProjectScene(it) }
    private val observedCueMarkers = Array(CUE_MARKER_CAPACITY) { MutableCueMarker(it) }
    private val projectDeviceControls = arrayOfNulls<ProjectDeviceControls>(PROJECT_TRACK_CAPACITY)
    private var masterDeviceControls: ProjectDeviceControls? = null
    private val observedLauncherNotes = MutableObservedClipNotes()
    private val observedArrangerNotes = MutableObservedClipNotes()
    private val popupBrowserState = MutablePopupBrowser()
    private var popupBrowserControls: PopupBrowserControls? = null
    private var projectReady = false
    private var projectScenesReady = false
    private var projectName = ""
    private var projectModified = false
    private var projectCanUndo = false
    private var projectCanRedo = false
    private var projectCueVolumeNormalized = 0.0
    private var projectCueVolumeRaw = 0.0
    private var projectCueVolumeDisplay = ""
    private var projectCueMixNormalized = 0.0
    private var projectCueMixRaw = 0.0
    private var projectCueMixDisplay = ""
    private var projectHasSoloedTracks = false
    private var projectHasMutedTracks = false
    private var projectHasArmedTracks = false
    private var totalProjectTrackCount = 0
    private var totalProjectSceneCount = 0
    private var projectTrackScrollPosition = 0
    private var projectSceneScrollPosition = 0
    private var cueMarkersReady = false
    private var totalCueMarkerCount = 0
    private var cueMarkerScrollPosition = 0
    private var remoteSocket: RemoteSocket? = null
    private var masterRecordingObservationMask = 0
    private var vuSamplingActive = false
    private var projectChangeSamplingActive = false
    private var projectObservationRevision = 0L
    private var lastProjectChangeSampledObservationRevision = -1L
    private var lastProjectChangeFingerprints: Map<String, String>? = null
    private var trackNoteAuditionCursor: CursorTrack? = null
    private var trackNoteAuditionCursorExists = false
    private var trackNoteAuditionCursorChannelId = ""
    private var trackNoteAuditionCursorName = ""
    private var trackNoteAuditionCursorPinned = false
    private var nextTrackNoteAuditionSessionId = 0L

    @Volatile
    private var trackNoteAuditionSession = TrackNoteAuditionSessionSnapshot()

    @Volatile
    private var transportSnapshot = TransportSnapshot()

    @Volatile
    private var grooveSnapshot = GrooveSnapshot()

    @Volatile
    private var masterRecordingSnapshot = MasterRecordingSnapshot()

    @Volatile
    private var clipSelectionSnapshot = ClipSelectionSnapshot()

    @Volatile
    private var boundPort = DEFAULT_PORT

    @Volatile
    private var suppressStoppedPositionObserverUntilNanos = 0L

    override fun init() {
        try {
            val transport = controllerHost.createTransport()
            val groove = controllerHost.createGroove()
            val application = controllerHost.createApplication()
            val project = controllerHost.project
            val masterRecorder = controllerHost.createMasterRecorder()
            val launcherClip = controllerHost.createLauncherCursorClip(CLIP_GRID_STEPS, MIDI_NOTE_COUNT)
            val arrangerClip = controllerHost.createArrangerCursorClip(CLIP_GRID_STEPS, MIDI_NOTE_COUNT)
            val noteAuditionCursor = controllerHost.createCursorTrack(
                "AI_BRIDGE_TRACK_NOTE_AUDITION",
                "AI Bridge Track Note Audition",
                0,
                0,
                false,
            )
            trackNoteAuditionCursor = noteAuditionCursor
            val projectTrackBank = controllerHost.createTrackBank(
                PROJECT_TRACK_CAPACITY,
                PROJECT_SEND_CAPACITY,
                PROJECT_SCENE_CAPACITY,
            )
            val masterTrack = controllerHost.createMasterTrack(0)
            val projectSceneBank = projectTrackBank.sceneBank()
            val cueMarkerBank = controllerHost.createArranger().createCueMarkerBank(CUE_MARKER_CAPACITY)
            val popupBrowser = controllerHost.createPopupBrowser()
            projectTrackBank.setContentFilter(TrackBankContentFilter.ALL_CHANNELS)
            projectTrackBank.scrollPosition().set(0)
            projectSceneBank.scrollPosition().set(0)
            observeTransport(transport, application)
            observeGroove(groove)
            observeMasterRecording(masterRecorder)
            observeClipSelection(launcherClip, arrangerClip)
            observeTrackNoteAuditionCursor(noteAuditionCursor)
            observeProject(application, project, masterTrack, projectTrackBank, projectSceneBank)
            masterDeviceControls = observeMasterDeviceChain(masterTrack)
            observeCueMarkers(cueMarkerBank)
            popupBrowserControls = observePopupBrowser(popupBrowser)
            startProjectChangeSampling()
            startVuMeterSampling()

            val router = CommandRouter(
                transportSnapshot = { transportSnapshot },
                boundPort = { boundPort },
                transportCommands = createTransportCommands(transport, application),
                grooveSnapshot = { grooveSnapshot },
                grooveCommands = createGrooveCommands(groove),
                masterRecordingCommands = createMasterRecordingCommands(masterRecorder),
                clipSelectionSnapshot = ::currentClipSelectionSnapshot,
                clipCommands = createClipCommands(launcherClip, arrangerClip),
                projectSnapshot = ::currentProjectSnapshot,
                vuMeterHistorySnapshot = ::currentVuMeterHistorySnapshot,
                sendTargetChangeFeedSnapshot = ::currentSendTargetChangeFeedSnapshot,
                projectChangeFeedSnapshot = ::currentProjectChangeFeedSnapshot,
                applicationActionsSnapshot = { currentApplicationActionsSnapshot(application) },
                projectCommands = createProjectCommands(
                    application,
                    project,
                    transport,
                    masterTrack,
                    projectTrackBank,
                    projectSceneBank,
                    cueMarkerBank,
                ),
                masterDeviceCommands = createMasterDeviceCommands(masterTrack),
            )
            val socket = controllerHost.createRemoteConnection("AI Bridge", DEFAULT_PORT)
            remoteSocket = socket
            socket.setClientConnectCallback { connection -> registerConnection(connection, router) }
            reportBoundPortWhenReady(socket, PORT_POLL_ATTEMPTS)
        } catch (error: Throwable) {
            reportError("startup", error)
        }
    }

    override fun flush() {
        while (pendingResponses.isNotEmpty()) {
            val response = pendingResponses.removeFirst()
            if (!connections.containsKey(response.connection)) continue
            try {
                response.connection.send(response.payload)
            } catch (error: Throwable) {
                reportError("send", error)
            }
        }
    }

    override fun exit() {
        vuSamplingActive = false
        projectChangeSamplingActive = false
        releaseTrackNoteAuditionOnExit()
        pendingResponses.clear()
        connections.keys.toList().forEach { it.disconnect() }
        connections.clear()
        remoteSocket = null
        controllerHost.println("AI Bridge stopped")
    }

    private fun registerConnection(connection: RemoteConnection, router: CommandRouter) {
        try {
            val session = JsonLineSession(
                handler = router::handle,
                sender = { payload -> enqueueResponse(connection, payload) },
            )
            connections[connection] = session
            connection.setReceiveCallback { data ->
                try {
                    session.receiveMessage(data)
                } catch (error: Throwable) {
                    reportError("receive", error)
                    sendProtocolError(connection, error)
                }
            }
            connection.setDisconnectCallback {
                connections.remove(connection)
                controllerHost.println("AI Bridge client disconnected")
            }

            controllerHost.println("AI Bridge client connected")
            controllerHost.showPopupNotification("AI Bridge client connected")
            connection.send(
                ("""{"event":"ready","version":"0.54.0","port":$boundPort}""" + "\n")
                    .toByteArray(StandardCharsets.UTF_8),
            )
        } catch (error: Throwable) {
            reportError("connection", error)
        }
    }

    @Suppress("DEPRECATION")
    private fun createTransportCommands(transport: Transport, application: Application) = object : TransportCommands {
        override fun play() {
            suppressStoppedPositionObserverUntilNanos = 0L
            transport.play()
            updateTransport { copy(playing = true) }
        }

        override fun continuePlayback(request: TransportNavigationRequest) {
            requireTransportNavigation(request)
            suppressStoppedPositionObserverUntilNanos = 0L
            transport.continuePlayback()
            updateTransport { copy(playing = true) }
        }

        override fun restartPlayback(request: TransportNavigationRequest) {
            requireTransportNavigation(request)
            suppressStoppedPositionObserverUntilNanos = 0L
            transport.restart()
            updateTransport { copy(playing = true) }
        }

        override fun jumpToPlayStartPosition(request: TransportNavigationRequest) {
            requireTransportNavigation(request)
            transport.jumpToPlayStartPosition()
            suppressStoppedPositionObserverUntilNanos =
                System.nanoTime() + STOPPED_POSITION_OBSERVER_SUPPRESSION_NANOS
            updateTransport { copy(positionBeats = request.expectedPlayStartPositionBeats) }
        }

        override fun stop() {
            transport.stop()
            updateTransport { copy(playing = false) }
        }

        override fun startRecording() {
            suppressStoppedPositionObserverUntilNanos = 0L
            transport.record()
            updateTransport { copy(playing = true, recording = true) }
        }

        override fun setTempo(bpm: Double) {
            transport.tempo().value().setRaw(bpm)
        }

        override fun setPosition(positionBeats: Double) {
            transport.setPosition(positionBeats)
            suppressStoppedPositionObserverUntilNanos =
                System.nanoTime() + STOPPED_POSITION_OBSERVER_SUPPRESSION_NANOS
            updateTransport { copy(positionBeats = positionBeats) }
        }

        override fun setSettings(request: TransportSettingsRequest) {
            request.arrangerOverdubEnabled?.let { transport.isArrangerOverdubEnabled().set(it) }
            request.launcherOverdubEnabled?.let { transport.isClipLauncherOverdubEnabled().set(it) }
            request.loopEnabled?.let { transport.isArrangerLoopEnabled().set(it) }
            request.loopStartBeats?.let { transport.arrangerLoopStart().set(it) }
            request.loopDurationBeats?.let { transport.arrangerLoopDuration().set(it) }
            request.punchInEnabled?.let { transport.isPunchInEnabled().set(it) }
            request.punchOutEnabled?.let { transport.isPunchOutEnabled().set(it) }
            if (request.punchInPositionBeats != null && request.punchOutPositionBeats != null) {
                val punchInPosition = transport.getInPosition()
                val punchOutPosition = transport.getOutPosition()
                if (request.punchInPositionBeats >= punchOutPosition.get()) {
                    punchOutPosition.set(request.punchOutPositionBeats)
                    punchInPosition.set(request.punchInPositionBeats)
                } else {
                    punchInPosition.set(request.punchInPositionBeats)
                    punchOutPosition.set(request.punchOutPositionBeats)
                }
            }
            request.metronomeEnabled?.let { transport.isMetronomeEnabled().set(it) }
            request.metronomeTicksEnabled?.let { transport.isMetronomeTickPlaybackEnabled().set(it) }
            request.metronomeVolumeNormalized?.let { transport.metronomeVolume().set(it) }
            request.preRoll?.let { transport.preRoll().set(it) }
            request.metronomeAudibleDuringPreRoll?.let {
                transport.isMetronomeAudibleDuringPreRoll().set(it)
            }
            request.playStartPositionBeats?.let { transport.playStartPosition().set(it) }
            request.crossfadeNormalized?.let { transport.crossfade().set(it) }
            request.clipLauncherPostRecordingAction?.let {
                transport.clipLauncherPostRecordingAction().set(it)
            }
            request.clipLauncherPostRecordingTimeOffsetBeats?.let {
                transport.getClipLauncherPostRecordingTimeOffset().set(it)
            }
            if (request.timeSignatureNumerator != null && request.timeSignatureDenominator != null) {
                transport.timeSignature().set(
                    "${request.timeSignatureNumerator}/${request.timeSignatureDenominator}",
                )
            }
            request.fillModeActive?.let { transport.isFillModeActive().set(it) }
            request.defaultLaunchQuantization?.let { transport.defaultLaunchQuantization().set(it) }
            updateTransport {
                copy(
                    arrangerOverdubEnabled = request.arrangerOverdubEnabled ?: arrangerOverdubEnabled,
                    launcherOverdubEnabled = request.launcherOverdubEnabled ?: launcherOverdubEnabled,
                    loopEnabled = request.loopEnabled ?: loopEnabled,
                    loopStartBeats = request.loopStartBeats ?: loopStartBeats,
                    loopDurationBeats = request.loopDurationBeats ?: loopDurationBeats,
                    punchInEnabled = request.punchInEnabled ?: punchInEnabled,
                    punchOutEnabled = request.punchOutEnabled ?: punchOutEnabled,
                    punchInPositionBeats = request.punchInPositionBeats ?: punchInPositionBeats,
                    punchOutPositionBeats = request.punchOutPositionBeats ?: punchOutPositionBeats,
                    metronomeEnabled = request.metronomeEnabled ?: metronomeEnabled,
                    metronomeTicksEnabled = request.metronomeTicksEnabled ?: metronomeTicksEnabled,
                    metronomeVolumeNormalized =
                        request.metronomeVolumeNormalized ?: metronomeVolumeNormalized,
                    preRoll = request.preRoll ?: preRoll,
                    timeSignatureNumerator = request.timeSignatureNumerator ?: timeSignatureNumerator,
                    timeSignatureDenominator = request.timeSignatureDenominator ?: timeSignatureDenominator,
                    fillModeActive = request.fillModeActive ?: fillModeActive,
                    defaultLaunchQuantization =
                        request.defaultLaunchQuantization ?: defaultLaunchQuantization,
                    metronomeAudibleDuringPreRoll =
                        request.metronomeAudibleDuringPreRoll ?: metronomeAudibleDuringPreRoll,
                    playStartPositionBeats = request.playStartPositionBeats ?: playStartPositionBeats,
                    crossfadeNormalized = request.crossfadeNormalized ?: crossfadeNormalized,
                    clipLauncherPostRecordingAction =
                        request.clipLauncherPostRecordingAction ?: clipLauncherPostRecordingAction,
                    clipLauncherPostRecordingTimeOffsetBeats =
                        request.clipLauncherPostRecordingTimeOffsetBeats ?:
                        clipLauncherPostRecordingTimeOffsetBeats,
                )
            }
        }

        override fun setAutomationWrite(request: AutomationWriteSettingsRequest) {
            request.mode?.let { transport.automationWriteMode().set(it) }
            request.arrangerEnabled?.let { transport.isArrangerAutomationWriteEnabled().set(it) }
            request.launcherEnabled?.let { transport.isClipLauncherAutomationWriteEnabled().set(it) }
            if (request.resetOverrides) transport.resetAutomationOverrides()
            updateTransport {
                copy(
                    automationWriteMode = request.mode ?: automationWriteMode,
                    arrangerAutomationWriteEnabled =
                        request.arrangerEnabled ?: arrangerAutomationWriteEnabled,
                    launcherAutomationWriteEnabled =
                        request.launcherEnabled ?: launcherAutomationWriteEnabled,
                    automationOverrideActive = if (request.resetOverrides) false else automationOverrideActive,
                )
            }
        }

        override fun setRecordingQuantization(request: RecordingQuantizationSettingsRequest) {
            request.grid?.let { application.recordQuantizationGrid().set(it) }
            request.quantizeNoteLength?.let { application.recordQuantizeNoteLength().set(it) }
            updateTransport {
                copy(
                    recordQuantizationGrid = request.grid ?: recordQuantizationGrid,
                    recordQuantizeNoteLength = request.quantizeNoteLength ?: recordQuantizeNoteLength,
                )
            }
        }

        override fun setAudioEngineActive(active: Boolean) {
            if (active) application.activateEngine() else application.deactivateEngine()
            updateTransport { copy(audioEngineActive = active) }
        }
    }

    private fun createMasterRecordingCommands(masterRecorder: MasterRecorder) = object : MasterRecordingCommands {
        override fun start() {
            masterRecorder.start()
            updateMasterRecording { copy(active = true, durationMilliseconds = 0) }
        }

        override fun stop() {
            masterRecorder.stop()
            updateMasterRecording { copy(active = false) }
        }
    }

    private fun createGrooveCommands(groove: Groove) = object : GrooveCommands {
        override fun setSettings(request: GrooveSettingsRequest) {
            request.enabled?.let {
                val normalized = if (it) 1.0 else 0.0
                groove.getEnabled().value().set(normalized)
                updateGrooveParameter(GrooveParameterKind.ENABLED, 0) { current ->
                    current.copy(normalized = normalized)
                }
            }
            setGrooveParameter(
                groove.getShuffleAmount(),
                GrooveParameterKind.SHUFFLE_AMOUNT,
                request.shuffleAmountNormalized,
            )
            setGrooveParameter(
                groove.getShuffleRate(),
                GrooveParameterKind.SHUFFLE_RATE,
                request.shuffleRateNormalized,
            )
            setGrooveParameter(
                groove.getAccentAmount(),
                GrooveParameterKind.ACCENT_AMOUNT,
                request.accentAmountNormalized,
            )
            setGrooveParameter(
                groove.getAccentRate(),
                GrooveParameterKind.ACCENT_RATE,
                request.accentRateNormalized,
            )
            setGrooveParameter(
                groove.getAccentPhase(),
                GrooveParameterKind.ACCENT_PHASE,
                request.accentPhaseNormalized,
            )
        }
    }

    private fun setGrooveParameter(parameter: Parameter, kind: GrooveParameterKind, normalized: Double?) {
        normalized ?: return
        parameter.value().set(normalized)
        updateGrooveParameter(kind, 0) { current -> current.copy(normalized = normalized) }
    }

    private fun applyRemoteControlAutomationOperation(
        parameter: Parameter,
        operation: RemoteControlAutomationOperation,
        valueNormalized: Double?,
        confirmAutomationWrite: Boolean,
        confirmDeleteAutomation: Boolean,
    ) {
        when (operation) {
            RemoteControlAutomationOperation.WRITE_GESTURE -> {
                check(confirmAutomationWrite) { "Automation write gesture is not confirmed" }
                val value = checkNotNull(valueNormalized) { "Automation write gesture needs valueNormalized" }
                check(value.isFinite() && value in 0.0..1.0) { "valueNormalized must be 0..1" }
                parameter.touch(true)
                try {
                    parameter.value().set(value)
                } finally {
                    parameter.touch(false)
                }
            }
            RemoteControlAutomationOperation.RESET_VALUE -> {
                check(valueNormalized == null) { "reset_value does not accept valueNormalized" }
                parameter.reset()
            }
            RemoteControlAutomationOperation.RESTORE_AUTOMATION_CONTROL -> {
                check(valueNormalized == null) { "restore_automation_control does not accept valueNormalized" }
                parameter.restoreAutomationControl()
            }
            RemoteControlAutomationOperation.DELETE_ALL_AUTOMATION -> {
                check(confirmDeleteAutomation) { "Automation deletion is not confirmed" }
                check(valueNormalized == null) { "delete_all_automation does not accept valueNormalized" }
                parameter.deleteAllAutomation()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun createClipCommands(launcherClip: Clip, arrangerClip: Clip) = object : ClipCommands {
        override fun writeNotes(request: ClipWriteRequest) {
            val clip = when (request.target) {
                ClipTarget.LAUNCHER -> launcherClip
                ClipTarget.ARRANGER -> arrangerClip
            }
            writeClipNotes(request.target, clip, request)
        }

        override fun setLauncherProperties(request: ClipPropertiesUpdateRequest) {
            applyClipProperties(launcherClip, request, includeLauncherProperties = true)
        }

        override fun editLauncherNotes(request: ClipNoteEditRequest) {
            editClipNotes(ClipTarget.LAUNCHER, launcherClip, request)
        }

        override fun transformLauncherClip(request: LauncherClipTransformRequest) {
            launcherClip.setStepSize(request.stepSizeBeats)
            request.transposeSemitones?.let { launcherClip.transpose(it) }
            request.quantizeAmount?.let { launcherClip.quantize(it) }
        }

        override fun duplicateLauncherContent() {
            launcherClip.duplicateContent()
        }

        override fun writeSelectedLauncherNotes(
            guard: SelectedLauncherClipGuardRequest,
            request: ClipWriteRequest,
            confirmClearAllNotes: Boolean,
        ): String {
            val acceptedChannelId = requireSelectedLauncherClipGuard(guard)
            check(request.target == ClipTarget.LAUNCHER) { "Guarded Launcher note write target must be launcher" }
            check(request.replaceExisting == confirmClearAllNotes) {
                if (request.replaceExisting) {
                    "Replacing selected Launcher notes requires clear-all confirmation"
                } else {
                    "Clear-all confirmation is only valid for replace_all mode"
                }
            }
            val selection = currentClipSelectionSnapshot()
            check(selection.launcherTrack.canHoldNoteData) {
                "Selected Launcher clip owner Track cannot hold note data"
            }
            if (!request.replaceExisting) {
                check(!selection.launcherProperties.notesTruncated) {
                    "Cannot prove selected Launcher note targets are empty because the note snapshot is truncated"
                }
                check(
                    kotlin.math.abs(
                        selection.launcherProperties.noteGridStepSizeBeats - request.stepSizeBeats,
                    ) <= SELECTED_CLIP_PROPERTY_TOLERANCE,
                ) {
                    "append cannot change the selected Launcher note grid"
                }
                val targets = request.notes.map { ObservedNoteKey(it.channel, it.step, it.pitch) }
                check(targets.distinct().size == targets.size) {
                    "Selected Launcher note write contains duplicate target cells"
                }
                val occupied = selection.launcherProperties.notes
                    .mapTo(mutableSetOf()) { ObservedNoteKey(it.channel, it.step, it.pitch) }
                targets.firstOrNull { it in occupied }?.let { target ->
                    error(
                        "Selected Launcher note target channel=${target.channel}, step=${target.step}, " +
                            "pitch=${target.pitch} is no longer empty",
                    )
                }
            }
            writeClipNotes(ClipTarget.LAUNCHER, launcherClip, request)
            return acceptedChannelId
        }

        override fun showSelectedArrangerClipInEditor(request: SelectedArrangerClipGuardRequest): String {
            val acceptedChannelId = requireSelectedArrangerClipGuard(request)
            arrangerClip.showInEditor()
            return acceptedChannelId
        }

        override fun duplicateSelectedArrangerClipUnspecified(
            request: SelectedArrangerClipGuardRequest,
        ): String {
            val acceptedChannelId = requireSelectedArrangerClipGuard(request)
            arrangerClip.duplicate()
            return acceptedChannelId
        }

        override fun setSelectedArrangerProperties(
            guard: SelectedArrangerClipGuardRequest,
            request: ClipPropertiesUpdateRequest,
        ): String {
            val acceptedChannelId = requireSelectedArrangerClipGuard(guard)
            applyClipProperties(arrangerClip, request, includeLauncherProperties = false)
            return acceptedChannelId
        }

        override fun editSelectedArrangerNotes(
            guard: SelectedArrangerClipGuardRequest,
            request: ClipNoteEditRequest,
        ): String {
            val acceptedChannelId = requireSelectedArrangerClipGuard(guard)
            editClipNotes(ClipTarget.ARRANGER, arrangerClip, request)
            return acceptedChannelId
        }

        override fun transformSelectedArrangerClip(
            guard: SelectedArrangerClipGuardRequest,
            request: LauncherClipTransformRequest,
        ): String {
            val acceptedChannelId = requireSelectedArrangerClipGuard(guard)
            arrangerClip.setStepSize(request.stepSizeBeats)
            updateObservedClipNoteGrid(ClipTarget.ARRANGER, request.stepSizeBeats, clear = false)
            request.transposeSemitones?.let { arrangerClip.transpose(it) }
            request.quantizeAmount?.let { arrangerClip.quantize(it) }
            return acceptedChannelId
        }

        override fun duplicateSelectedArrangerContent(request: SelectedArrangerClipGuardRequest): String {
            val acceptedChannelId = requireSelectedArrangerClipGuard(request)
            arrangerClip.duplicateContent()
            return acceptedChannelId
        }

        override fun writeSelectedArrangerNotes(
            guard: SelectedArrangerClipGuardRequest,
            request: ClipWriteRequest,
            confirmClearAllNotes: Boolean,
        ): String {
            val acceptedChannelId = requireSelectedArrangerClipGuard(guard)
            check(request.target == ClipTarget.ARRANGER) { "Guarded Arranger note write target must be arranger" }
            check(request.replaceExisting == confirmClearAllNotes) {
                if (request.replaceExisting) {
                    "Replacing selected Arranger notes requires clear-all confirmation"
                } else {
                    "Clear-all confirmation is only valid for replace_all mode"
                }
            }
            val selection = currentClipSelectionSnapshot()
            check(selection.arrangerTrack.canHoldNoteData) {
                "Selected arranger clip owner Track cannot hold note data"
            }
            if (!request.replaceExisting) {
                check(!selection.arrangerProperties.notesTruncated) {
                    "Cannot prove selected Arranger note targets are empty because the note snapshot is truncated"
                }
                val targets = request.notes.map { ObservedNoteKey(it.channel, it.step, it.pitch) }
                check(targets.distinct().size == targets.size) {
                    "Selected Arranger note write contains duplicate target cells"
                }
                val occupied = selection.arrangerProperties.notes
                    .mapTo(mutableSetOf()) { ObservedNoteKey(it.channel, it.step, it.pitch) }
                targets.firstOrNull { it in occupied }?.let { target ->
                    error(
                        "Selected Arranger note target channel=${target.channel}, step=${target.step}, " +
                            "pitch=${target.pitch} is no longer empty",
                    )
                }
            }
            writeClipNotes(ClipTarget.ARRANGER, arrangerClip, request)
            return acceptedChannelId
        }

    }

    private fun writeClipNotes(target: ClipTarget, clip: Clip, request: ClipWriteRequest) {
        clip.setStepSize(request.stepSizeBeats)
        clip.scrollToStep(0)
        clip.scrollToKey(0)
        updateObservedClipNoteGrid(target, request.stepSizeBeats, request.replaceExisting)
        if (request.replaceExisting) clip.clearSteps()
        request.notes.forEach { note ->
            clip.setStep(note.channel, note.step, note.pitch, note.velocity, note.durationBeats)
            note.expression?.let { expression ->
                val step = clip.getStep(note.channel, note.step, note.pitch)
                expression.releaseVelocityNormalized?.let { step.setReleaseVelocity(it) }
                expression.velocitySpread?.let { step.setVelocitySpread(it) }
                expression.pan?.let { step.setPan(it) }
                expression.timbre?.let { step.setTimbre(it) }
                expression.pressure?.let { step.setPressure(it) }
                expression.gain?.let { step.setGain(it) }
                expression.transpose?.let { step.setTranspose(it) }
                expression.chance?.let {
                    step.setChance(it)
                    step.setIsChanceEnabled(true)
                }
                expression.occurrence?.let {
                    step.setOccurrence(NoteOccurrence.valueOf(it))
                    step.setIsOccurrenceEnabled(true)
                }
                if (expression.recurrenceLength != null && expression.recurrenceMask != null) {
                    step.setRecurrence(expression.recurrenceLength, expression.recurrenceMask)
                    step.setIsRecurrenceEnabled(true)
                }
                if (
                    expression.repeatCount != null || expression.repeatCurve != null ||
                    expression.repeatVelocityEnd != null || expression.repeatVelocityCurve != null
                ) {
                    expression.repeatCount?.let { step.setRepeatCount(it) }
                    expression.repeatCurve?.let { step.setRepeatCurve(it) }
                    expression.repeatVelocityEnd?.let { step.setRepeatVelocityEnd(it) }
                    expression.repeatVelocityCurve?.let { step.setRepeatVelocityCurve(it) }
                    step.setIsRepeatEnabled(true)
                }
                expression.muted?.let { step.setIsMuted(it) }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun applyClipProperties(
        clip: Clip,
        request: ClipPropertiesUpdateRequest,
        includeLauncherProperties: Boolean,
    ) {
        request.name?.let { clip.setName(it) }
        request.shuffleEnabled?.let { clip.getShuffle().set(it) }
        request.accentNormalized?.let { clip.getAccent().set(it) }
        request.playStartBeats?.let { clip.getPlayStart().set(it) }
        request.playStopBeats?.let { clip.getPlayStop().set(it) }
        request.loopEnabled?.let { clip.isLoopEnabled().set(it) }
        request.loopStartBeats?.let { clip.getLoopStart().set(it) }
        request.loopLengthBeats?.let { clip.getLoopLength().set(it) }
        if (includeLauncherProperties) {
            request.launchQuantization?.let { clip.launchQuantization().set(it) }
            request.useLoopStartAsQuantizationReference?.let {
                clip.useLoopStartAsQuantizationReference().set(it)
            }
            request.launchLegato?.let { clip.launchLegato().set(it) }
            request.launchMode?.let { clip.launchMode().set(it) }
        }
        if (request.colorRed != null && request.colorGreen != null && request.colorBlue != null) {
            clip.color().set(request.colorRed, request.colorGreen, request.colorBlue)
        }
    }

    private fun editClipNotes(target: ClipTarget, clip: Clip, request: ClipNoteEditRequest) {
        clip.setStepSize(request.stepSizeBeats)
        clip.scrollToStep(0)
        clip.scrollToKey(0)
        updateObservedClipNoteGrid(target, request.stepSizeBeats, clear = false)
        val observed = observedClipNotes(target)
        synchronized(clipNoteStateLock) {
            val sourceKeys = buildList {
                request.clearNotes.forEach { add(ObservedNoteKey(it.channel, it.step, it.pitch)) }
                request.moveNotes.forEach {
                    add(ObservedNoteKey(it.channel, it.sourceStep, it.sourcePitch))
                }
                request.updateNotes.forEach {
                    add(ObservedNoteKey(it.address.channel, it.address.step, it.address.pitch))
                }
            }
            sourceKeys.forEach { key ->
                check(key in observed.notes) {
                    "${target.name.lowercase()} note channel=${key.channel}, step=${key.step}, " +
                        "pitch=${key.pitch} is no longer observed"
                }
            }
            request.moveNotes.forEach { move ->
                val destination = ObservedNoteKey(move.channel, move.destinationStep, move.destinationPitch)
                check(destination !in observed.notes) {
                    "${target.name.lowercase()} note move destination channel=${move.channel}, " +
                        "step=${move.destinationStep}, pitch=${move.destinationPitch} is no longer empty"
                }
            }
        }
        request.clearNotes.forEach { note -> clip.clearStep(note.channel, note.step, note.pitch) }
        request.moveNotes.forEach { move ->
            clip.moveStep(
                move.channel,
                move.sourceStep,
                move.sourcePitch,
                move.destinationStep,
                move.destinationPitch,
            )
        }
        request.updateNotes.forEach { update ->
            val address = update.address
            applyClipNoteUpdate(clip.getStep(address.channel, address.step, address.pitch), update)
        }
        synchronized(clipNoteStateLock) {
            request.clearNotes.forEach { note ->
                observed.notes.remove(ObservedNoteKey(note.channel, note.step, note.pitch))
            }
            request.moveNotes.forEach { move ->
                val sourceKey = ObservedNoteKey(move.channel, move.sourceStep, move.sourcePitch)
                val note = observed.notes.remove(sourceKey)
                if (note != null) {
                    observed.notes[
                        ObservedNoteKey(move.channel, move.destinationStep, move.destinationPitch)
                    ] = note.copy(
                        step = move.destinationStep,
                        startBeat = move.destinationStep * request.stepSizeBeats,
                        pitch = move.destinationPitch,
                    )
                }
            }
            request.updateNotes.forEach { update ->
                val address = update.address
                val key = ObservedNoteKey(address.channel, address.step, address.pitch)
                observed.notes[key]?.let { current ->
                    observed.notes[key] = updatedClipNoteSnapshot(current, update)
                }
            }
        }
    }

    private fun requireSelectedArrangerClipGuard(request: SelectedArrangerClipGuardRequest): String {
        check(projectName == request.expectedProjectName) {
            "Project name mismatch: expected '${request.expectedProjectName}' but found '$projectName'"
        }
        val selection = currentClipSelectionSnapshot()
        check(selection.arrangerExists) { "No selected arranger clip" }
        val track = selection.arrangerTrack
        check(track.exists) { "Selected arranger clip owner track is no longer available" }
        check(track.channelId.isNotBlank()) { "Selected arranger clip owner channel identity is not ready yet" }
        check(track.channelId == request.expectedTrackChannelId) {
            "Selected arranger clip owner channelId mismatch: expected '${request.expectedTrackChannelId}' " +
                "but found '${track.channelId}'"
        }
        check(track.name == request.expectedTrackName) {
            "Selected arranger clip owner name mismatch: expected '${request.expectedTrackName}' but found " +
                "'${track.name}'"
        }
        check(track.position == request.expectedTrackPosition) {
            "Selected arranger clip owner position mismatch: expected ${request.expectedTrackPosition} but found " +
                track.position
        }
        val properties = selection.arrangerProperties
        requireSelectedArrangerClipProperty(
            "playStartBeats",
            properties.playStartBeats,
            request.expectedPlayStartBeats,
        )
        requireSelectedArrangerClipProperty(
            "playStopBeats",
            properties.playStopBeats,
            request.expectedPlayStopBeats,
        )
        check(properties.loopEnabled == request.expectedLoopEnabled) {
            "Selected arranger clip loopEnabled mismatch: expected ${request.expectedLoopEnabled} but found " +
                properties.loopEnabled
        }
        requireSelectedArrangerClipProperty(
            "loopStartBeats",
            properties.loopStartBeats,
            request.expectedLoopStartBeats,
        )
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
            check(properties.shuffleEnabled == expected) {
                "Selected arranger clip shuffleEnabled mismatch: expected $expected but found " +
                    properties.shuffleEnabled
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
            check(properties.observedNoteCount == expected) {
                "Selected arranger clip observedNoteCount mismatch: expected $expected but found " +
                    properties.observedNoteCount
            }
        }
        request.expectedNotesTruncated?.let { expected ->
            check(properties.notesTruncated == expected) {
                "Selected arranger clip notesTruncated mismatch: expected $expected but found " +
                    properties.notesTruncated
            }
        }
        return track.channelId
    }

    private fun requireSelectedLauncherClipGuard(request: SelectedLauncherClipGuardRequest): String {
        synchronized(projectStateLock) {
            check(projectName == request.expectedProjectName) {
                "Project name mismatch: expected '${request.expectedProjectName}' but found '$projectName'"
            }
            val track = observedProjectTracks[request.trackIndex]
            check(track.exists) { "Track ${request.trackIndex} is no longer available" }
            check(track.channelId.isNotBlank()) {
                "Track ${request.trackIndex} channel identity is not ready yet"
            }
            check(track.channelId == request.expectedTrackChannelId) {
                "Track ${request.trackIndex} channelId mismatch: expected ${request.expectedTrackChannelId} but " +
                    "found ${track.channelId}"
            }
            check(track.name == request.expectedTrackName) {
                "Track ${request.trackIndex} name mismatch: expected '${request.expectedTrackName}' but found " +
                    "'${track.name}'"
            }
            check(track.position == request.expectedTrackPosition) {
                "Track ${request.trackIndex} position mismatch: expected ${request.expectedTrackPosition} but found " +
                    track.position
            }
            val scene = observedProjectScenes[request.sceneIndex]
            check(scene.exists) { "Scene ${request.sceneIndex} is no longer available" }
            check(scene.name == request.expectedSceneName) {
                "Scene ${request.sceneIndex} name mismatch: expected '${request.expectedSceneName}' but found " +
                    "'${scene.name}'"
            }
            val pattern = track.patterns[request.sceneIndex]
            check(pattern.hasContent) {
                "Launcher slot ${request.trackIndex}:${request.sceneIndex} no longer has a clip"
            }
            check(pattern.name == request.expectedClipName) {
                "Launcher clip ${request.trackIndex}:${request.sceneIndex} name mismatch: expected " +
                    "'${request.expectedClipName}' but found '${pattern.name}'"
            }
        }
        val selection = currentClipSelectionSnapshot()
        check(selection.launcherExists) { "No selected Launcher clip" }
        check(selection.launcherTrackIndex == request.trackIndex) {
            "Selected Launcher track mismatch: expected ${request.trackIndex} but found " +
                selection.launcherTrackIndex
        }
        check(selection.launcherSceneIndex == request.sceneIndex) {
            "Selected Launcher scene mismatch: expected ${request.sceneIndex} but found " +
                selection.launcherSceneIndex
        }
        val track = selection.launcherTrack
        check(track.exists) { "Selected Launcher clip owner Track is no longer available" }
        check(track.channelId == request.expectedTrackChannelId) {
            "Selected Launcher clip owner channelId mismatch: expected '${request.expectedTrackChannelId}' but " +
                "found '${track.channelId}'"
        }
        check(track.name == request.expectedTrackName) {
            "Selected Launcher clip owner name mismatch: expected '${request.expectedTrackName}' but found " +
                "'${track.name}'"
        }
        check(track.position == request.expectedTrackPosition) {
            "Selected Launcher clip owner position mismatch: expected ${request.expectedTrackPosition} but found " +
                track.position
        }
        val properties = selection.launcherProperties
        check(properties.name == request.expectedClipName) {
            "Selected Launcher clip name mismatch: expected '${request.expectedClipName}' but found " +
                "'${properties.name}'"
        }
        requireSelectedLauncherClipProperty("playStartBeats", properties.playStartBeats, request.expectedPlayStartBeats)
        requireSelectedLauncherClipProperty("playStopBeats", properties.playStopBeats, request.expectedPlayStopBeats)
        check(properties.loopEnabled == request.expectedLoopEnabled) {
            "Selected Launcher clip loopEnabled mismatch: expected ${request.expectedLoopEnabled} but found " +
                properties.loopEnabled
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
        check(properties.shuffleEnabled == request.expectedShuffleEnabled) {
            "Selected Launcher clip shuffleEnabled mismatch: expected ${request.expectedShuffleEnabled} but found " +
                properties.shuffleEnabled
        }
        requireSelectedLauncherClipProperty(
            "accentNormalized",
            properties.accentNormalized,
            request.expectedAccentNormalized,
        )
        check(properties.launchQuantization.lowercase() == request.expectedLaunchQuantization) {
            "Selected Launcher clip launchQuantization mismatch: expected '${request.expectedLaunchQuantization}' " +
                "but found '${properties.launchQuantization}'"
        }
        check(
            properties.useLoopStartAsQuantizationReference ==
                request.expectedUseLoopStartAsQuantizationReference,
        ) {
            "Selected Launcher clip useLoopStartAsQuantizationReference mismatch"
        }
        check(properties.launchLegato == request.expectedLaunchLegato) {
            "Selected Launcher clip launchLegato mismatch: expected ${request.expectedLaunchLegato} but found " +
                properties.launchLegato
        }
        check(properties.launchMode.lowercase() == request.expectedLaunchMode) {
            "Selected Launcher clip launchMode mismatch: expected '${request.expectedLaunchMode}' but found " +
                "'${properties.launchMode}'"
        }
        requireSelectedLauncherClipProperty(
            "noteGridStepSizeBeats",
            properties.noteGridStepSizeBeats,
            request.expectedNoteGridStepSizeBeats,
        )
        check(properties.observedNoteCount == request.expectedObservedNoteCount) {
            "Selected Launcher clip observedNoteCount mismatch: expected ${request.expectedObservedNoteCount} but " +
                "found ${properties.observedNoteCount}"
        }
        check(properties.notesTruncated == request.expectedNotesTruncated) {
            "Selected Launcher clip notesTruncated mismatch: expected ${request.expectedNotesTruncated} but found " +
                properties.notesTruncated
        }
        return track.channelId
    }

    private fun requireSelectedLauncherClipProperty(name: String, actual: Double, expected: Double) {
        check(kotlin.math.abs(actual - expected) <= SELECTED_CLIP_PROPERTY_TOLERANCE) {
            "Selected Launcher clip $name mismatch: expected $expected but found $actual"
        }
    }

    private fun requireSelectedArrangerClipProperty(name: String, actual: Double, expected: Double) {
        check(kotlin.math.abs(actual - expected) <= SELECTED_CLIP_PROPERTY_TOLERANCE) {
            "Selected arranger clip $name mismatch: expected $expected but found $actual"
        }
    }

    private fun applyClipNoteUpdate(step: NoteStep, update: ClipNoteUpdate) {
        update.durationBeats?.let { step.setDuration(it) }
        update.velocityNormalized?.let { step.setVelocity(it) }
        val expression = update.expression
        expression.releaseVelocityNormalized?.let { step.setReleaseVelocity(it) }
        expression.velocitySpread?.let { step.setVelocitySpread(it) }
        expression.pan?.let { step.setPan(it) }
        expression.timbre?.let { step.setTimbre(it) }
        expression.pressure?.let { step.setPressure(it) }
        expression.gain?.let { step.setGain(it) }
        expression.transpose?.let { step.setTranspose(it) }
        expression.chance?.let {
            step.setChance(it)
            if (update.chanceEnabled == null) step.setIsChanceEnabled(true)
        }
        update.chanceEnabled?.let { step.setIsChanceEnabled(it) }
        expression.occurrence?.let {
            step.setOccurrence(NoteOccurrence.valueOf(it))
            if (update.occurrenceEnabled == null) step.setIsOccurrenceEnabled(true)
        }
        update.occurrenceEnabled?.let { step.setIsOccurrenceEnabled(it) }
        if (expression.recurrenceLength != null && expression.recurrenceMask != null) {
            step.setRecurrence(expression.recurrenceLength, expression.recurrenceMask)
            if (update.recurrenceEnabled == null) step.setIsRecurrenceEnabled(true)
        }
        update.recurrenceEnabled?.let { step.setIsRecurrenceEnabled(it) }
        val repeatValueProvided = expression.repeatCount != null || expression.repeatCurve != null ||
            expression.repeatVelocityEnd != null || expression.repeatVelocityCurve != null
        expression.repeatCount?.let { step.setRepeatCount(it) }
        expression.repeatCurve?.let { step.setRepeatCurve(it) }
        expression.repeatVelocityEnd?.let { step.setRepeatVelocityEnd(it) }
        expression.repeatVelocityCurve?.let { step.setRepeatVelocityCurve(it) }
        if (repeatValueProvided && update.repeatEnabled == null) step.setIsRepeatEnabled(true)
        update.repeatEnabled?.let { step.setIsRepeatEnabled(it) }
        expression.muted?.let { step.setIsMuted(it) }
    }

    private fun updatedClipNoteSnapshot(note: ClipNoteSnapshot, update: ClipNoteUpdate): ClipNoteSnapshot {
        val expression = update.expression
        val repeatValueProvided = expression.repeatCount != null || expression.repeatCurve != null ||
            expression.repeatVelocityEnd != null || expression.repeatVelocityCurve != null
        val velocity = update.velocityNormalized ?: note.velocityNormalized
        return note.copy(
            durationBeats = update.durationBeats ?: note.durationBeats,
            velocityNormalized = velocity,
            velocityMidi = (velocity * 127.0).roundToInt().coerceIn(0, 127),
            releaseVelocityNormalized = expression.releaseVelocityNormalized ?: note.releaseVelocityNormalized,
            velocitySpread = expression.velocitySpread ?: note.velocitySpread,
            pan = expression.pan ?: note.pan,
            timbre = expression.timbre ?: note.timbre,
            pressure = expression.pressure ?: note.pressure,
            gain = expression.gain ?: note.gain,
            transpose = expression.transpose ?: note.transpose,
            chanceEnabled = update.chanceEnabled ?: if (expression.chance != null) true else note.chanceEnabled,
            chance = expression.chance ?: note.chance,
            occurrenceEnabled = update.occurrenceEnabled
                ?: if (expression.occurrence != null) true else note.occurrenceEnabled,
            occurrence = expression.occurrence ?: note.occurrence,
            recurrenceEnabled = update.recurrenceEnabled
                ?: if (expression.recurrenceLength != null) true else note.recurrenceEnabled,
            recurrenceLength = expression.recurrenceLength ?: note.recurrenceLength,
            recurrenceMask = expression.recurrenceMask ?: note.recurrenceMask,
            repeatEnabled = update.repeatEnabled ?: if (repeatValueProvided) true else note.repeatEnabled,
            repeatCount = expression.repeatCount ?: note.repeatCount,
            repeatCurve = expression.repeatCurve ?: note.repeatCurve,
            repeatVelocityEnd = expression.repeatVelocityEnd ?: note.repeatVelocityEnd,
            repeatVelocityCurve = expression.repeatVelocityCurve ?: note.repeatVelocityCurve,
            muted = expression.muted ?: note.muted,
        )
    }

    private fun createMasterDeviceCommands(masterTrack: MasterTrack) = object : MasterDeviceCommands {
        override fun insertDevice(request: MasterDeviceInsertRequest): String {
            val channelId = requireMasterChannel(request.expectedMasterChannelId)
            val insertionPoint = when (request.location) {
                DeviceInsertionLocation.START -> masterTrack.startOfDeviceChainInsertionPoint()
                DeviceInsertionLocation.END -> masterTrack.endOfDeviceChainInsertionPoint()
            }
            when (request.provider) {
                DeviceProvider.BITWIG -> insertionPoint.insertBitwigDevice(UUID.fromString(request.deviceId))
                DeviceProvider.VST2 -> insertionPoint.insertVST2Device(request.deviceId.toInt())
                DeviceProvider.VST3 -> insertionPoint.insertVST3Device(request.deviceId)
                DeviceProvider.CLAP -> insertionPoint.insertCLAPDevice(request.deviceId)
            }
            return channelId
        }

        override fun replaceDevice(request: MasterDeviceReplaceRequest): String {
            val channelId = requireMasterDeviceAddress(request.target)
            val controls = checkNotNull(masterDeviceControls) { "Master device controls are unavailable" }
            val insertionPoint = controls.deviceBank.getItemAt(request.target.deviceIndex)
                .replaceDeviceInsertionPoint()
            when (request.provider) {
                DeviceProvider.BITWIG -> insertionPoint.insertBitwigDevice(UUID.fromString(request.deviceId))
                DeviceProvider.VST2 -> insertionPoint.insertVST2Device(request.deviceId.toInt())
                DeviceProvider.VST3 -> insertionPoint.insertVST3Device(request.deviceId)
                DeviceProvider.CLAP -> insertionPoint.insertCLAPDevice(request.deviceId)
            }
            return channelId
        }

        override fun focusParameters(request: MasterDeviceParameterFocusRequest): String {
            val channelId = synchronized(projectStateLock) {
                val accepted = requireMasterDeviceAddress(request.target)
                val device = observedMasterTrack.devices[request.target.deviceIndex]
                observedMasterTrack.parameterFocus.apply {
                    if (
                        requestedDeviceIndex != request.target.deviceIndex ||
                        cursorDevicePosition != device.position ||
                        cursorDeviceName != device.name ||
                        cursorDevicePresetName != device.presetName
                    ) {
                        resetDeviceObservations()
                    }
                    requestedDeviceIndex = request.target.deviceIndex
                    requestedPageIndex = request.pageIndex
                }
                accepted
            }
            val controls = ensureMasterNestedDeviceObservers()
            controls.cursorDevice.selectDevice(controls.deviceBank.getItemAt(request.target.deviceIndex))
            controllerHost.scheduleTask(
                { controls.remoteControls.selectedPageIndex().set(request.pageIndex) },
                DEVICE_PARAMETER_FOCUS_DELAY_MS,
            )
            return channelId
        }

        override fun setRemoteControl(
            request: MasterDeviceRemoteControlUpdateRequest,
        ): DeviceRemoteControlUpdateResult {
            val result = synchronized(projectStateLock) {
                val channelId = requireMasterDeviceAddress(request.target)
                val device = observedMasterTrack.devices[request.target.deviceIndex]
                requireFocusedMasterDevice(request.target)
                val focus = observedMasterTrack.parameterFocus
                check(focus.requestedPageIndex == request.pageIndex && focus.selectedPageIndex == request.pageIndex) {
                    "Master Remote Controls page ${request.pageIndex} is not ready"
                }
                check(focus.selectedPageName == request.expectedPageName) {
                    "Master Remote Controls page name mismatch: expected '${request.expectedPageName}' but found " +
                        "'${focus.selectedPageName}'"
                }
                val parameter = focus.parameters[request.parameterIndex]
                check(parameter.exists) { "Master remote control ${request.parameterIndex} is not available" }
                check(parameter.name == request.expectedParameterName) {
                    "Master remote control ${request.parameterIndex} name mismatch: expected " +
                        "'${request.expectedParameterName}' but found '${parameter.name}'"
                }
                DeviceRemoteControlUpdateResult(
                    channelId,
                    device.name,
                    focus.selectedPageName,
                    parameter.name,
                )
            }
            val controls = checkNotNull(masterDeviceControls) { "Master device controls are unavailable" }
            controls.remoteControls.getParameter(request.parameterIndex).set(request.valueNormalized)
            updateProjectState {
                observedMasterTrack.parameterFocus.parameters[request.parameterIndex].valueNormalized =
                    request.valueNormalized
            }
            return result
        }

        override fun manageRemoteControlAutomation(
            request: MasterDeviceRemoteControlAutomationRequest,
        ): RemoteControlAutomationResult {
            val result = synchronized(projectStateLock) {
                val channelId = requireMasterDeviceAddress(request.target)
                val device = observedMasterTrack.devices[request.target.deviceIndex]
                requireFocusedMasterDevice(request.target)
                val focus = observedMasterTrack.parameterFocus
                check(
                    focus.requestedPageIndex == request.pageIndex &&
                        focus.selectedPageIndex == request.pageIndex,
                ) { "Master Remote Controls page ${request.pageIndex} is not ready" }
                check(focus.selectedPageName == request.expectedPageName) {
                    "Master Remote Controls page name mismatch: expected '${request.expectedPageName}' but found " +
                        "'${focus.selectedPageName}'"
                }
                val parameter = focus.parameters[request.parameterIndex]
                check(parameter.exists) { "Master remote control ${request.parameterIndex} is not available" }
                check(parameter.name == request.expectedParameterName) {
                    "Master remote control ${request.parameterIndex} name mismatch: expected " +
                        "'${request.expectedParameterName}' but found '${parameter.name}'"
                }
                check(parameter.hasAutomation == request.expectedHasAutomation) {
                    "Master remote control ${request.parameterIndex} automation state changed"
                }
                RemoteControlAutomationResult(
                    channelId,
                    device.name,
                    focus.selectedPageName,
                    parameter.name,
                    parameter.hasAutomation,
                )
            }
            val parameter = checkNotNull(masterDeviceControls) { "Master device controls are unavailable" }
                .remoteControls.getParameter(request.parameterIndex)
            applyRemoteControlAutomationOperation(
                parameter,
                request.operation,
                request.valueNormalized,
                request.confirmAutomationWrite,
                request.confirmDeleteAutomation,
            )
            updateProjectState {
                val state = observedMasterTrack.parameterFocus.parameters[request.parameterIndex]
                request.valueNormalized?.let { state.valueNormalized = it }
                if (request.operation == RemoteControlAutomationOperation.DELETE_ALL_AUTOMATION) {
                    state.hasAutomation = false
                }
            }
            return result
        }

        override fun setDirectParameter(
            request: MasterDeviceDirectParameterUpdateRequest,
        ): DeviceDirectParameterUpdateResult {
            val result = synchronized(projectStateLock) {
                val channelId = requireMasterDeviceAddress(request.target)
                val device = observedMasterTrack.devices[request.target.deviceIndex]
                requireFocusedMasterDevice(request.target)
                val focus = observedMasterTrack.parameterFocus
                check(focus.directParametersReady) { "Master direct parameters are not ready" }
                val parameter = focus.directParameters.getOrNull(request.parameterIndex)
                check(parameter != null && parameter.id.isNotEmpty()) {
                    "Master direct parameter ${request.parameterIndex} is not available"
                }
                check(parameter.id == request.expectedParameterId) {
                    "Master direct parameter ${request.parameterIndex} ID mismatch: expected " +
                        "'${request.expectedParameterId}' but found '${parameter.id}'"
                }
                check(parameter.name == request.expectedParameterName) {
                    "Master direct parameter ${request.parameterIndex} name mismatch: expected " +
                        "'${request.expectedParameterName}' but found '${parameter.name}'"
                }
                DeviceDirectParameterUpdateResult(channelId, device.name, parameter.id, parameter.name)
            }
            val controls = checkNotNull(masterDeviceControls) { "Master device controls are unavailable" }
            val quantizedValue = (request.valueNormalized * (DIRECT_PARAMETER_WRITE_RESOLUTION - 1)).roundToInt()
            controls.cursorDevice.setDirectParameterValueNormalized(
                request.expectedParameterId,
                quantizedValue,
                DIRECT_PARAMETER_WRITE_RESOLUTION,
            )
            updateProjectState {
                observedMasterTrack.parameterFocus.directParameters[request.parameterIndex].valueNormalized =
                    request.valueNormalized
            }
            return result
        }

        override fun setDirectParameterPage(request: MasterDeviceDirectParameterPageRequest): String {
            val visibleIds: List<String>
            val channelId = synchronized(projectStateLock) {
                val accepted = requireMasterDeviceAddress(request.target)
                requireFocusedMasterDevice(request.target)
                val focus = observedMasterTrack.parameterFocus
                check(focus.directParametersReady) { "Master direct parameters are not ready" }
                check(request.startIndex == 0 || request.startIndex < focus.directParameterCount) {
                    "Master direct parameter startIndex ${request.startIndex} is outside the current catalog of " +
                        "${focus.directParameterCount} parameters"
                }
                focus.directParameterStartIndex = request.startIndex
                focus.directParameters.forEach { it.valueDisplay = null }
                visibleIds = focus.visibleDirectParameterIds(DIRECT_PARAMETER_DISPLAY_CAPACITY)
                accepted
            }
            val controls = checkNotNull(masterDeviceControls) { "Master device controls are unavailable" }
            controls.directParameterDisplayObserver.setObservedParameterIds(visibleIds.toTypedArray())
            return channelId
        }

        @Suppress("DEPRECATION")
        override fun setPresetFilter(request: MasterDevicePresetFilterRequest): String {
            val channelId = synchronized(projectStateLock) {
                val accepted = requireMasterDeviceAddress(request.target)
                requireFocusedMasterDevice(request.target)
                val focus = observedMasterTrack.parameterFocus
                request.categoryIndex?.let { index ->
                    check(focus.presetCategoriesReady) { "Master preset categories are not ready" }
                    check(focus.presetCategories.getOrNull(index) == request.expectedCategoryName) {
                        "Master preset category $index mismatch: expected '${request.expectedCategoryName}' but found " +
                            "'${focus.presetCategories.getOrNull(index)}'"
                    }
                }
                request.creatorIndex?.let { index ->
                    check(focus.presetCreatorsReady) { "Master preset creators are not ready" }
                    check(focus.presetCreators.getOrNull(index) == request.expectedCreatorName) {
                        "Master preset creator $index mismatch: expected '${request.expectedCreatorName}' but found " +
                            "'${focus.presetCreators.getOrNull(index)}'"
                    }
                }
                accepted
            }
            val controls = checkNotNull(masterDeviceControls) { "Master device controls are unavailable" }
            request.categoryIndex?.let(controls.cursorDevice::setPresetCategory)
            request.creatorIndex?.let(controls.cursorDevice::setPresetCreator)
            updateProjectState {
                observedMasterTrack.parameterFocus.apply {
                    presetNamesReady = false
                    presetNameCount = 0
                    presetNames = emptyList()
                }
            }
            return channelId
        }

        @Suppress("DEPRECATION")
        override fun loadPreset(request: MasterDevicePresetLoadRequest): String {
            val channelId = synchronized(projectStateLock) {
                val accepted = requireMasterDeviceAddress(request.target)
                requireFocusedMasterDevice(request.target)
                val focus = observedMasterTrack.parameterFocus
                check(focus.presetNamesReady) { "Master preset names are not ready" }
                check(focus.presetNames.getOrNull(request.presetIndex) == request.expectedTargetPresetName) {
                    "Master preset ${request.presetIndex} mismatch: expected '${request.expectedTargetPresetName}' but found " +
                        "'${focus.presetNames.getOrNull(request.presetIndex)}'"
                }
                accepted
            }
            checkNotNull(masterDeviceControls) { "Master device controls are unavailable" }
                .cursorDevice
                .loadPreset(request.presetIndex)
            return channelId
        }

        override fun setNestedBankPage(request: MasterDeviceNestedBankPageRequest): String {
            val channelId = synchronized(projectStateLock) {
                val accepted = requireMasterDeviceAddress(request.target)
                requireFocusedMasterDevice(request.target)
                val device = observedMasterTrack.devices[request.target.deviceIndex]
                when (request.kind) {
                    DeviceNestedBankKind.LAYERS -> check(device.hasLayers) {
                        "Master device ${request.target.deviceIndex} does not expose layers"
                    }
                    DeviceNestedBankKind.DRUM_PADS -> check(device.hasDrumPads) {
                        "Master device ${request.target.deviceIndex} does not expose drum pads"
                    }
                }
                accepted
            }
            val controls = ensureMasterNestedDeviceObservers()
            when (request.kind) {
                DeviceNestedBankKind.LAYERS -> checkNotNull(controls.layerBank).scrollPosition().set(request.startIndex)
                DeviceNestedBankKind.DRUM_PADS ->
                    checkNotNull(controls.drumPadBank).scrollPosition().set(request.startIndex)
            }
            return channelId
        }

        override fun setNestedDevicePage(request: MasterDeviceNestedDevicePageRequest): String {
            val channelId = requireMasterNestedChannelAddress(request.channel)
            val channel = masterNestedChannelState(request.channel)
            check(request.startIndex == 0 || request.startIndex < channel.deviceCount) {
                "Master nested device startIndex ${request.startIndex} is outside current deviceCount " +
                    "${channel.deviceCount}"
            }
            val deviceBank = masterNestedChannelControls(request.channel).second
            deviceBank.scrollPosition().set(request.startIndex)
            return channelId
        }

        override fun setNestedChannelMixer(
            request: MasterDeviceNestedChannelMixerUpdateRequest,
        ): DeviceNestedChannelMixerUpdateResult {
            val channelId = requireMasterNestedChannelAddress(request.channel)
            val state = masterNestedChannelState(request.channel)
            val channel = masterNestedChannelControls(request.channel).first
            request.volumeNormalized?.let { channel.volume().set(it) }
            request.panNormalized?.let { channel.pan().set(it) }
            request.muted?.let { channel.mute().set(it) }
            request.soloed?.let { channel.solo().set(it) }
            request.activated?.let { channel.isActivated().set(it) }
            updateProjectState {
                request.volumeNormalized?.let { state.volumeNormalized = it }
                request.panNormalized?.let { state.panNormalized = it }
                request.muted?.let { state.muted = it }
                request.soloed?.let { state.soloed = it }
                request.activated?.let { state.activated = it }
            }
            return DeviceNestedChannelMixerUpdateResult(channelId, state.channelId, state.name)
        }

        override fun insertNestedDevice(request: MasterDeviceNestedDeviceInsertRequest): String {
            val channelId = requireMasterNestedChannelAddress(request.channel)
            val channel = masterNestedChannelControls(request.channel).first
            val insertionPoint = when (request.location) {
                DeviceInsertionLocation.START -> channel.startOfDeviceChainInsertionPoint()
                DeviceInsertionLocation.END -> channel.endOfDeviceChainInsertionPoint()
            }
            when (request.provider) {
                DeviceProvider.BITWIG -> insertionPoint.insertBitwigDevice(UUID.fromString(request.deviceId))
                DeviceProvider.VST2 -> insertionPoint.insertVST2Device(request.deviceId.toInt())
                DeviceProvider.VST3 -> insertionPoint.insertVST3Device(request.deviceId)
                DeviceProvider.CLAP -> insertionPoint.insertCLAPDevice(request.deviceId)
            }
            return channelId
        }

        override fun replaceNestedDevice(request: MasterDeviceNestedDeviceReplaceRequest): String {
            val channelId = requireMasterNestedDeviceAddress(request.target)
            val device = masterNestedChannelControls(request.target.channel).second
                .getItemAt(request.target.nestedDeviceBankIndex)
            val insertionPoint = device.replaceDeviceInsertionPoint()
            when (request.provider) {
                DeviceProvider.BITWIG -> insertionPoint.insertBitwigDevice(UUID.fromString(request.deviceId))
                DeviceProvider.VST2 -> insertionPoint.insertVST2Device(request.deviceId.toInt())
                DeviceProvider.VST3 -> insertionPoint.insertVST3Device(request.deviceId)
                DeviceProvider.CLAP -> insertionPoint.insertCLAPDevice(request.deviceId)
            }
            return channelId
        }

        override fun setNestedDeviceEnabled(request: MasterDeviceNestedDeviceEnabledUpdateRequest): String {
            val channelId = requireMasterNestedDeviceAddress(request.target)
            masterNestedChannelControls(request.target.channel).second
                .getItemAt(request.target.nestedDeviceBankIndex)
                .isEnabled()
                .set(request.enabled)
            updateProjectState {
                masterNestedChannelState(request.target.channel)
                    .devices[request.target.nestedDeviceBankIndex]
                    .enabled = request.enabled
            }
            return channelId
        }

        override fun duplicateNestedDevice(request: MasterDeviceNestedDeviceAddressRequest): String {
            val channelId = requireMasterNestedDeviceAddress(request)
            masterNestedChannelControls(request.channel).second
                .getItemAt(request.nestedDeviceBankIndex)
                .duplicateObject()
            return channelId
        }

        override fun moveNestedDevice(request: MasterDeviceNestedDeviceMoveRequest): String {
            val source = MasterDeviceNestedDeviceAddressRequest(
                request.channel,
                request.sourceNestedDeviceBankIndex,
                request.expectedSourceNestedDeviceName,
                request.expectedSourceNestedPresetName,
            )
            val destination = MasterDeviceNestedDeviceAddressRequest(
                request.channel,
                request.destinationNestedDeviceBankIndex,
                request.expectedDestinationNestedDeviceName,
                request.expectedDestinationNestedPresetName,
            )
            val channelId = requireMasterNestedDeviceAddress(source)
            requireMasterNestedDeviceAddress(destination)
            val bank = masterNestedChannelControls(request.channel).second
            val sourceDevice = bank.getItemAt(request.sourceNestedDeviceBankIndex)
            val destinationDevice = bank.getItemAt(request.destinationNestedDeviceBankIndex)
            when (request.placement) {
                DeviceMovePlacement.BEFORE -> destinationDevice.beforeDeviceInsertionPoint().moveDevices(sourceDevice)
                DeviceMovePlacement.AFTER -> destinationDevice.afterDeviceInsertionPoint().moveDevices(sourceDevice)
            }
            return channelId
        }

        override fun deleteNestedDevice(request: MasterDeviceNestedDeviceAddressRequest) {
            requireMasterNestedDeviceAddress(request)
            masterNestedChannelControls(request.channel).second
                .getItemAt(request.nestedDeviceBankIndex)
                .deleteObject()
        }

        override fun setEnabled(request: MasterDeviceEnabledUpdateRequest): String {
            val channelId = requireMasterDeviceAddress(request.target)
            val controls = checkNotNull(masterDeviceControls) { "Master device controls are unavailable" }
            controls.deviceBank.getItemAt(request.target.deviceIndex).isEnabled().set(request.enabled)
            updateProjectState {
                observedMasterTrack.devices[request.target.deviceIndex].enabled = request.enabled
            }
            return channelId
        }

        @Suppress("DEPRECATION")
        override fun setUi(request: MasterDeviceUiUpdateRequest): String {
            val channelId = requireMasterDeviceAddress(request.target)
            val controls = checkNotNull(masterDeviceControls) { "Master device controls are unavailable" }
            val device = controls.deviceBank.getItemAt(request.target.deviceIndex)
            request.windowOpen?.let { device.isWindowOpen().set(it) }
            request.expanded?.let { device.isExpanded().set(it) }
            request.macroSectionVisible?.let { device.isMacroSectionVisible().set(it) }
            request.remoteControlsSectionVisible?.let { device.isRemoteControlsSectionVisible().set(it) }
            request.parameterPageSectionVisible?.let { device.isParameterPageSectionVisible().set(it) }
            updateProjectState {
                val state = observedMasterTrack.devices[request.target.deviceIndex]
                request.windowOpen?.let { state.windowOpen = it }
                request.expanded?.let { state.expanded = it }
                request.macroSectionVisible?.let { state.macroSectionVisible = it }
                request.remoteControlsSectionVisible?.let { state.remoteControlsSectionVisible = it }
                request.parameterPageSectionVisible?.let { state.parameterPageSectionVisible = it }
            }
            return channelId
        }

        override fun duplicateDevice(request: MasterDeviceAddressRequest): String {
            val channelId = requireMasterDeviceAddress(request)
            val controls = checkNotNull(masterDeviceControls) { "Master device controls are unavailable" }
            controls.deviceBank.getItemAt(request.deviceIndex).duplicateObject()
            return channelId
        }

        override fun moveDevice(request: MasterDeviceMoveRequest) {
            requireMasterDeviceAddress(request.source)
            requireMasterDeviceAddress(request.destination)
            val controls = checkNotNull(masterDeviceControls) { "Master device controls are unavailable" }
            val source = controls.deviceBank.getItemAt(request.source.deviceIndex)
            val destination = controls.deviceBank.getItemAt(request.destination.deviceIndex)
            when (request.placement) {
                DeviceMovePlacement.BEFORE -> destination.beforeDeviceInsertionPoint().moveDevices(source)
                DeviceMovePlacement.AFTER -> destination.afterDeviceInsertionPoint().moveDevices(source)
            }
        }

        override fun deleteDevice(request: MasterDeviceAddressRequest) {
            requireMasterDeviceAddress(request)
            val controls = checkNotNull(masterDeviceControls) { "Master device controls are unavailable" }
            controls.deviceBank.getItemAt(request.deviceIndex).deleteObject()
        }
    }

    private fun createProjectCommands(
        application: Application,
        project: Project,
        transport: Transport,
        masterTrack: MasterTrack,
        trackBank: TrackBank,
        sceneBank: SceneBank,
        cueMarkerBank: CueMarkerBank,
    ) = object : ProjectCommands {
        override fun invokeApplicationAction(request: ApplicationActionInvokeRequest): ApplicationActionSnapshot {
            val action = application.getAction(request.actionId)
                ?: error("Application action '${request.actionId}' is no longer available")
            val snapshot = applicationActionSnapshot(action)
            check(snapshot.name == request.expectedName) {
                "Action name mismatch: expected '${request.expectedName}' but found '${snapshot.name}'"
            }
            check(snapshot.categoryId == request.expectedCategoryId) {
                "Action categoryId mismatch: expected '${request.expectedCategoryId}' but found " +
                    "'${snapshot.categoryId}'"
            }
            check(snapshot.categoryName == request.expectedCategoryName) {
                "Action category name mismatch: expected '${request.expectedCategoryName}' but found " +
                    "'${snapshot.categoryName}'"
            }
            check(snapshot.menuItemText == request.expectedMenuItemText) {
                "Action menu text mismatch: expected '${request.expectedMenuItemText}' but found " +
                    "'${snapshot.menuItemText}'"
            }
            action.invoke()
            return snapshot
        }

        override fun undo() {
            application.undo()
        }

        override fun redo() {
            application.redo()
        }

        override fun setTrackBankPage(startIndex: Int) {
            trackBank.scrollPosition().set(startIndex)
        }

        override fun setMasterMixer(request: MasterMixerUpdateRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                check(observedMasterTrack.exists && observedMasterTrack.channelId.isNotBlank()) {
                    "Master track is not ready"
                }
                check(observedMasterTrack.channelId == request.expectedChannelId) {
                    "Master channelId mismatch: expected ${request.expectedChannelId} but found " +
                        observedMasterTrack.channelId
                }
                observedMasterTrack.channelId
            }
            request.volumeNormalized?.let { masterTrack.volume().set(it) }
            request.panNormalized?.let { masterTrack.pan().set(it) }
            request.muted?.let { masterTrack.mute().set(it) }
            request.soloed?.let { masterTrack.solo().set(it) }
            request.activated?.let { masterTrack.isActivated().set(it) }
            updateProjectState {
                request.volumeNormalized?.let { observedMasterTrack.volumeNormalized = it }
                request.panNormalized?.let { observedMasterTrack.panNormalized = it }
                request.muted?.let { observedMasterTrack.muted = it }
                request.soloed?.let { observedMasterTrack.soloed = it }
                request.activated?.let { observedMasterTrack.activated = it }
            }
            return acceptedChannelId
        }

        override fun setSceneBankPage(startIndex: Int) {
            sceneBank.scrollPosition().set(startIndex)
        }

        override fun setProjectCue(request: ProjectCueUpdateRequest) {
            request.volumeNormalized?.let { project.cueVolume().set(it) }
            request.mixNormalized?.let { project.cueMix().set(it) }
            updateProjectState {
                request.volumeNormalized?.let { projectCueVolumeNormalized = it }
                request.mixNormalized?.let { projectCueMixNormalized = it }
            }
        }

        override fun clearProjectTrackStates(request: ProjectTrackStateClearRequest) {
            if (request.clearSolo) project.unsoloAll()
            if (request.clearMute) project.unmuteAll()
            if (request.clearArm) project.unarmAll()
            updateProjectState {
                if (request.clearSolo) {
                    projectHasSoloedTracks = false
                    observedProjectTracks.forEach { it.soloed = false }
                }
                if (request.clearMute) {
                    projectHasMutedTracks = false
                    observedProjectTracks.forEach { it.muted = false }
                }
                if (request.clearArm) {
                    projectHasArmedTracks = false
                    observedProjectTracks.forEach { it.armed = false }
                }
            }
        }

        override fun createCueMarker() {
            transport.addCueMarkerAtPlaybackPosition()
        }

        override fun renameCueMarker(request: CueMarkerRenameRequest) {
            requireCueMarkerAddress(request.target)
            cueMarkerBank.getItemAt(request.target.markerIndex).name().set(request.name)
            updateProjectState { observedCueMarkers[request.target.markerIndex].name = request.name }
        }

        override fun moveCueMarker(request: CueMarkerMoveRequest) {
            requireCueMarkerAddress(request.target)
            cueMarkerBank.getItemAt(request.target.markerIndex).position().set(request.positionBeats)
            updateProjectState {
                observedCueMarkers[request.target.markerIndex].positionBeats = request.positionBeats
            }
        }

        override fun launchCueMarker(request: CueMarkerLaunchRequest) {
            requireCueMarkerAddress(request.target)
            cueMarkerBank.getItemAt(request.target.markerIndex).launch(request.quantized)
        }

        override fun deleteCueMarker(request: CueMarkerAddressRequest) {
            requireCueMarkerAddress(request)
            cueMarkerBank.getItemAt(request.markerIndex).deleteObject()
        }

        override fun prepareLauncherClip(request: LauncherClipTargetRequest) {
            request.expectedChannelId?.let { requireTrackAddress(request.trackIndex, it) }
            val slot = trackBank.getItemAt(request.trackIndex)
                .clipLauncherSlotBank()
                .getItemAt(request.sceneIndex)
            val hasContent = synchronized(projectStateLock) {
                observedProjectTracks[request.trackIndex].patterns[request.sceneIndex].hasContent
            }
            if (!hasContent && request.createIfMissing) {
                slot.createEmptyClip(request.clipLengthBeats)
                controllerHost.scheduleTask({ slot.select() }, LAUNCHER_SELECTION_DELAY_MS)
            } else {
                slot.select()
            }
        }

        override fun setTrackMixer(request: TrackMixerUpdateRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val state = observedProjectTracks[request.trackIndex]
                check(state.exists) { "Track ${request.trackIndex} is no longer available" }
                check(state.channelId.isNotBlank()) {
                    "Track ${request.trackIndex} channel identity is not ready yet"
                }
                if (request.expectedChannelId != null) {
                    check(request.expectedChannelId == state.channelId) {
                        "Track ${request.trackIndex} channelId mismatch: expected " +
                            "${request.expectedChannelId} but found ${state.channelId}"
                    }
                }
                state.channelId
            }
            val track = trackBank.getItemAt(request.trackIndex)
            request.volumeNormalized?.let { track.volume().set(it) }
            request.panNormalized?.let { track.pan().set(it) }
            request.muted?.let { track.mute().set(it) }
            request.soloed?.let { track.solo().set(it) }
            request.activated?.let { track.isActivated().set(it) }
            request.armed?.let { track.arm().set(it) }
            updateProjectState {
                val state = observedProjectTracks[request.trackIndex]
                request.volumeNormalized?.let { state.volumeNormalized = it }
                request.panNormalized?.let { state.panNormalized = it }
                request.muted?.let { state.muted = it }
                request.soloed?.let { state.soloed = it }
                request.activated?.let { state.activated = it }
                request.armed?.let { state.armed = it }
            }
            return acceptedChannelId
        }

        override fun auditionTrackNotes(request: TrackNotesAuditionRequest): TrackNotesAuditionResult {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                check(observedProjectTracks[request.trackIndex].canHoldNoteData) {
                    "Track ${request.trackIndex} cannot receive note data"
                }
                channelId
            }
            val track = trackBank.getItemAt(request.trackIndex)
            val durationMilliseconds = request.durationMilliseconds
            if (durationMilliseconds == null) {
                request.notes.forEach { note -> track.playNote(note.pitch, note.velocity) }
                return TrackNotesAuditionResult(
                    acceptedChannelId = acceptedChannelId,
                    mode = "bitwig_default_duration",
                )
            }
            return beginTimedTrackNoteAudition(
                track = track,
                request = request,
                acceptedChannelId = acceptedChannelId,
                trackName = synchronized(projectStateLock) {
                    observedProjectTracks[request.trackIndex].name
                },
            )
        }

        override fun stopTrackNotesAudition(
            request: TrackNotesAuditionStopRequest,
        ): TrackNotesAuditionStopResult = requestTrackNoteAuditionRelease(
            request = request,
            reason = "manual",
        )

        override fun setTracksMixer(requests: List<TrackMixerUpdateRequest>): List<String> {
            val acceptedChannelIds = synchronized(projectStateLock) {
                requests.map { request ->
                    val state = observedProjectTracks[request.trackIndex]
                    check(state.exists) { "Track ${request.trackIndex} is no longer available" }
                    check(state.channelId.isNotBlank()) {
                        "Track ${request.trackIndex} channel identity is not ready yet"
                    }
                    check(request.expectedChannelId == state.channelId) {
                        "Track ${request.trackIndex} channelId mismatch: expected " +
                            "${request.expectedChannelId} but found ${state.channelId}"
                    }
                    state.channelId
                }
            }
            requests.forEach { request ->
                val track = trackBank.getItemAt(request.trackIndex)
                request.volumeNormalized?.let { track.volume().set(it) }
                request.panNormalized?.let { track.pan().set(it) }
                request.muted?.let { track.mute().set(it) }
                request.soloed?.let { track.solo().set(it) }
                request.activated?.let { track.isActivated().set(it) }
                request.armed?.let { track.arm().set(it) }
            }
            updateProjectState {
                requests.forEach { request ->
                    val state = observedProjectTracks[request.trackIndex]
                    request.volumeNormalized?.let { state.volumeNormalized = it }
                    request.panNormalized?.let { state.panNormalized = it }
                    request.muted?.let { state.muted = it }
                    request.soloed?.let { state.soloed = it }
                    request.activated?.let { state.activated = it }
                    request.armed?.let { state.armed = it }
                }
            }
            return acceptedChannelIds
        }

        override fun setTrackPerformanceRouting(request: TrackPerformanceRoutingUpdateRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                if (request.effectTrackPreFader != null) {
                    check(observedProjectTracks[request.trackIndex].trackType == "Effect") {
                        "Track ${request.trackIndex} is not an Effect track"
                    }
                }
                channelId
            }
            val track = trackBank.getItemAt(request.trackIndex)
            request.crossFadeMode?.let { track.crossFadeMode().set(it) }
            request.effectTrackPreFader?.let { track.getIsPreFader().set(it) }
            updateProjectState {
                val state = observedProjectTracks[request.trackIndex]
                request.crossFadeMode?.let { state.crossFadeMode = it }
                request.effectTrackPreFader?.let { state.effectTrackPreFader = it }
            }
            return acceptedChannelId
        }

        override fun setTrackSend(request: TrackSendUpdateRequest): TrackSendUpdateResult {
            val target = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val sendState = observedProjectTracks[request.trackIndex].sends[request.sendIndex]
                check(sendState.exists) {
                    "Send ${request.trackIndex}:${request.sendIndex} is no longer available"
                }
                check(sendState.name == request.expectedSendName) {
                    "Send ${request.trackIndex}:${request.sendIndex} name mismatch: expected " +
                        "'${request.expectedSendName}' but found '${sendState.name}'"
                }
                TrackSendUpdateResult(channelId, sendState.name)
            }
            val send = trackBank.getItemAt(request.trackIndex).sendBank().getItemAt(request.sendIndex)
            request.volumeNormalized?.let { send.set(it) }
            request.enabled?.let { send.isEnabled().set(it) }
            request.mode?.let { send.sendMode().set(it) }
            updateProjectState {
                val state = observedProjectTracks[request.trackIndex].sends[request.sendIndex]
                request.volumeNormalized?.let { state.valueNormalized = it }
                request.enabled?.let { state.enabled = it }
                request.mode?.let { state.mode = it }
            }
            return target
        }

        override fun insertDevice(request: DeviceInsertRequest): String {
            val acceptedChannelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
            val track = trackBank.getItemAt(request.trackIndex)
            val insertionPoint = when (request.location) {
                DeviceInsertionLocation.START -> track.startOfDeviceChainInsertionPoint()
                DeviceInsertionLocation.END -> track.endOfDeviceChainInsertionPoint()
            }
            when (request.provider) {
                DeviceProvider.BITWIG -> insertionPoint.insertBitwigDevice(UUID.fromString(request.deviceId))
                DeviceProvider.VST2 -> insertionPoint.insertVST2Device(request.deviceId.toInt())
                DeviceProvider.VST3 -> insertionPoint.insertVST3Device(request.deviceId)
                DeviceProvider.CLAP -> insertionPoint.insertCLAPDevice(request.deviceId)
            }
            return acceptedChannelId
        }

        override fun replaceDevice(request: DeviceReplaceRequest): String {
            val acceptedChannelId = requireDeviceAddress(request.target)
            val controls = checkNotNull(projectDeviceControls[request.target.trackIndex]) {
                "Device controls for track ${request.target.trackIndex} are unavailable"
            }
            val insertionPoint = controls.deviceBank
                .getItemAt(request.target.deviceIndex)
                .replaceDeviceInsertionPoint()
            when (request.provider) {
                DeviceProvider.BITWIG -> insertionPoint.insertBitwigDevice(UUID.fromString(request.deviceId))
                DeviceProvider.VST2 -> insertionPoint.insertVST2Device(request.deviceId.toInt())
                DeviceProvider.VST3 -> insertionPoint.insertVST3Device(request.deviceId)
                DeviceProvider.CLAP -> insertionPoint.insertCLAPDevice(request.deviceId)
            }
            return acceptedChannelId
        }

        override fun focusDeviceParameters(request: DeviceParameterFocusRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val device = observedProjectTracks[request.trackIndex].devices[request.deviceIndex]
                check(device.exists) {
                    "Device ${request.trackIndex}:${request.deviceIndex} is no longer available"
                }
                check(device.name == request.expectedDeviceName) {
                    "Device ${request.trackIndex}:${request.deviceIndex} name mismatch: expected " +
                        "'${request.expectedDeviceName}' but found '${device.name}'"
                }
                check(device.presetName == request.expectedPresetName) {
                    "Device ${request.trackIndex}:${request.deviceIndex} preset mismatch: expected " +
                        "'${request.expectedPresetName}' but found '${device.presetName}'"
                }
                observedProjectTracks[request.trackIndex].parameterFocus.apply {
                    if (
                        requestedDeviceIndex != request.deviceIndex ||
                        cursorDevicePosition != device.position ||
                        cursorDeviceName != device.name ||
                        cursorDevicePresetName != device.presetName
                    ) {
                        resetDeviceObservations()
                    }
                    requestedDeviceIndex = request.deviceIndex
                    requestedPageIndex = request.pageIndex
                }
                channelId
            }
            val controls = ensureNestedDeviceObservers(request.trackIndex)
            controls.cursorDevice.selectDevice(controls.deviceBank.getItemAt(request.deviceIndex))
            controllerHost.scheduleTask(
                { controls.remoteControls.selectedPageIndex().set(request.pageIndex) },
                DEVICE_PARAMETER_FOCUS_DELAY_MS,
            )
            return acceptedChannelId
        }

        override fun setDeviceRemoteControl(
            request: DeviceRemoteControlUpdateRequest,
        ): DeviceRemoteControlUpdateResult {
            val result = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val track = observedProjectTracks[request.trackIndex]
                val device = track.devices[request.deviceIndex]
                check(device.exists) {
                    "Device ${request.trackIndex}:${request.deviceIndex} is no longer available"
                }
                check(device.name == request.expectedDeviceName) {
                    "Device ${request.trackIndex}:${request.deviceIndex} name mismatch: expected " +
                        "'${request.expectedDeviceName}' but found '${device.name}'"
                }
                check(device.presetName == request.expectedPresetName) {
                    "Device ${request.trackIndex}:${request.deviceIndex} preset mismatch: expected " +
                        "'${request.expectedPresetName}' but found '${device.presetName}'"
                }
                val focus = track.parameterFocus
                check(focus.requestedDeviceIndex == request.deviceIndex) {
                    "Device parameter cursor is not focused on device ${request.deviceIndex}"
                }
                check(focus.cursorDeviceExists && focus.cursorDevicePosition == device.position) {
                    "Device parameter cursor has not finished focusing device ${request.deviceIndex}"
                }
                check(focus.cursorDeviceName == device.name) {
                    "Device parameter cursor name mismatch: expected '${device.name}' but found " +
                        "'${focus.cursorDeviceName}'"
                }
                check(focus.cursorDevicePresetName == request.expectedPresetName) {
                    "Device parameter cursor preset mismatch: expected '${request.expectedPresetName}' but found " +
                        "'${focus.cursorDevicePresetName}'"
                }
                check(
                    focus.requestedPageIndex == request.pageIndex &&
                        focus.selectedPageIndex == request.pageIndex,
                ) {
                    "Remote Controls page ${request.pageIndex} is not ready"
                }
                check(focus.selectedPageName == request.expectedPageName) {
                    "Remote Controls page name mismatch: expected '${request.expectedPageName}' but found " +
                        "'${focus.selectedPageName}'"
                }
                val parameter = focus.parameters[request.parameterIndex]
                check(parameter.exists) {
                    "Remote control ${request.parameterIndex} is not available"
                }
                check(parameter.name == request.expectedParameterName) {
                    "Remote control ${request.parameterIndex} name mismatch: expected " +
                        "'${request.expectedParameterName}' but found '${parameter.name}'"
                }
                DeviceRemoteControlUpdateResult(
                    channelId = channelId,
                    deviceName = device.name,
                    pageName = focus.selectedPageName,
                    parameterName = parameter.name,
                )
            }
            val controls = checkNotNull(projectDeviceControls[request.trackIndex]) {
                "Device parameter controls for track ${request.trackIndex} are unavailable"
            }
            controls.remoteControls.getParameter(request.parameterIndex).set(request.valueNormalized)
            updateProjectState {
                observedProjectTracks[request.trackIndex]
                    .parameterFocus.parameters[request.parameterIndex]
                    .valueNormalized = request.valueNormalized
            }
            return result
        }

        override fun manageDeviceRemoteControlAutomation(
            request: DeviceRemoteControlAutomationRequest,
        ): RemoteControlAutomationResult {
            val result = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val track = observedProjectTracks[request.trackIndex]
                val device = track.devices[request.deviceIndex]
                requireFocusedDevice(
                    track,
                    device,
                    request.deviceIndex,
                    request.expectedDeviceName,
                    request.expectedPresetName,
                )
                val focus = track.parameterFocus
                check(
                    focus.requestedPageIndex == request.pageIndex &&
                        focus.selectedPageIndex == request.pageIndex,
                ) { "Remote Controls page ${request.pageIndex} is not ready" }
                check(focus.selectedPageName == request.expectedPageName) {
                    "Remote Controls page name mismatch: expected '${request.expectedPageName}' but found " +
                        "'${focus.selectedPageName}'"
                }
                val parameter = focus.parameters[request.parameterIndex]
                check(parameter.exists) { "Remote control ${request.parameterIndex} is not available" }
                check(parameter.name == request.expectedParameterName) {
                    "Remote control ${request.parameterIndex} name mismatch: expected " +
                        "'${request.expectedParameterName}' but found '${parameter.name}'"
                }
                check(parameter.hasAutomation == request.expectedHasAutomation) {
                    "Remote control ${request.parameterIndex} automation state changed"
                }
                RemoteControlAutomationResult(
                    channelId,
                    device.name,
                    focus.selectedPageName,
                    parameter.name,
                    parameter.hasAutomation,
                )
            }
            val parameter = checkNotNull(projectDeviceControls[request.trackIndex]) {
                "Device parameter controls for track ${request.trackIndex} are unavailable"
            }.remoteControls.getParameter(request.parameterIndex)
            applyRemoteControlAutomationOperation(
                parameter,
                request.operation,
                request.valueNormalized,
                request.confirmAutomationWrite,
                request.confirmDeleteAutomation,
            )
            updateProjectState {
                val state = observedProjectTracks[request.trackIndex]
                    .parameterFocus.parameters[request.parameterIndex]
                request.valueNormalized?.let { state.valueNormalized = it }
                if (request.operation == RemoteControlAutomationOperation.DELETE_ALL_AUTOMATION) {
                    state.hasAutomation = false
                }
            }
            return result
        }

        override fun setDeviceDirectParameter(
            request: DeviceDirectParameterUpdateRequest,
        ): DeviceDirectParameterUpdateResult {
            val result = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val track = observedProjectTracks[request.trackIndex]
                val device = track.devices[request.deviceIndex]
                requireFocusedDevice(track, device, request.deviceIndex, request.expectedDeviceName, request.expectedPresetName)
                val focus = track.parameterFocus
                check(focus.directParametersReady) {
                    "Direct parameters for device ${request.deviceIndex} are not ready"
                }
                val parameter = focus.directParameters.getOrNull(request.parameterIndex)
                check(parameter != null && parameter.id.isNotEmpty()) {
                    "Direct parameter ${request.parameterIndex} is not available"
                }
                check(parameter.id == request.expectedParameterId) {
                    "Direct parameter ${request.parameterIndex} ID mismatch: expected " +
                        "'${request.expectedParameterId}' but found '${parameter.id}'"
                }
                check(parameter.name == request.expectedParameterName) {
                    "Direct parameter ${request.parameterIndex} name mismatch: expected " +
                        "'${request.expectedParameterName}' but found '${parameter.name}'"
                }
                DeviceDirectParameterUpdateResult(
                    channelId = channelId,
                    deviceName = device.name,
                    parameterId = parameter.id,
                    parameterName = parameter.name,
                )
            }
            val controls = checkNotNull(projectDeviceControls[request.trackIndex]) {
                "Device parameter controls for track ${request.trackIndex} are unavailable"
            }
            val quantizedValue = (request.valueNormalized * (DIRECT_PARAMETER_WRITE_RESOLUTION - 1)).roundToInt()
            controls.cursorDevice.setDirectParameterValueNormalized(
                request.expectedParameterId,
                quantizedValue,
                DIRECT_PARAMETER_WRITE_RESOLUTION,
            )
            updateProjectState {
                observedProjectTracks[request.trackIndex]
                    .parameterFocus.directParameters[request.parameterIndex]
                    .valueNormalized = request.valueNormalized
            }
            return result
        }

        override fun setDeviceDirectParameterPage(request: DeviceDirectParameterPageRequest): String {
            val visibleIds: List<String>
            val channelId = synchronized(projectStateLock) {
                val acceptedChannelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val track = observedProjectTracks[request.trackIndex]
                val device = track.devices[request.deviceIndex]
                requireFocusedDevice(
                    track,
                    device,
                    request.deviceIndex,
                    request.expectedDeviceName,
                    request.expectedPresetName,
                )
                val focus = track.parameterFocus
                check(focus.directParametersReady) { "Direct parameters are not ready" }
                check(
                    request.startIndex == 0 || request.startIndex < focus.directParameterCount,
                ) {
                    "Direct parameter startIndex ${request.startIndex} is outside the current catalog of " +
                        "${focus.directParameterCount} parameters"
                }
                focus.directParameterStartIndex = request.startIndex
                focus.directParameters.forEach { it.valueDisplay = null }
                visibleIds = focus.visibleDirectParameterIds(DIRECT_PARAMETER_DISPLAY_CAPACITY)
                acceptedChannelId
            }
            val controls = checkNotNull(projectDeviceControls[request.trackIndex]) {
                "Device parameter controls for track ${request.trackIndex} are unavailable"
            }
            controls.directParameterDisplayObserver.setObservedParameterIds(visibleIds.toTypedArray())
            return channelId
        }

        override fun setTrackColor(request: TrackColorUpdateRequest): String {
            val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
            trackBank.getItemAt(request.trackIndex).color().set(request.red, request.green, request.blue)
            updateProjectState {
                observedProjectTracks[request.trackIndex].apply {
                    colorRed = request.red
                    colorGreen = request.green
                    colorBlue = request.blue
                }
            }
            return channelId
        }

        override fun setTrackGroupExpanded(request: TrackGroupExpandedUpdateRequest): String {
            val channelId = synchronized(projectStateLock) {
                val acceptedChannelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                check(observedProjectTracks[request.trackIndex].isGroup) {
                    "Track ${request.trackIndex} is not a Group track"
                }
                acceptedChannelId
            }
            trackBank.getItemAt(request.trackIndex).isGroupExpanded().set(request.expanded)
            updateProjectState {
                observedProjectTracks[request.trackIndex].isGroupExpanded = request.expanded
            }
            return channelId
        }

        override fun navigateTrackUi(request: TrackUiNavigationRequest): String {
            val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
            val track = trackBank.getItemAt(request.trackIndex)
            when (request.operation) {
                TrackUiNavigationOperation.SELECT_EDITOR -> track.selectInEditor()
                TrackUiNavigationOperation.SELECT_MIXER -> track.selectInMixer()
                TrackUiNavigationOperation.SHOW_ARRANGER -> track.makeVisibleInArranger()
                TrackUiNavigationOperation.SHOW_MIXER -> track.makeVisibleInMixer()
            }
            return channelId
        }

        override fun enterTrackGroup(request: TrackGroupEnterRequest): TrackGroupNavigationResult {
            val result = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                check(observedProjectTracks[request.trackIndex].isGroup) {
                    "Track ${request.trackIndex} is not a Group track"
                }
                val alreadyShown =
                    observedShownTopLevelTrackGroup.ready &&
                        observedShownTopLevelTrackGroup.exists &&
                        observedShownTopLevelTrackGroup.channelId == channelId
                TrackGroupNavigationResult(channelId, navigationRequested = !alreadyShown)
            }
            if (result.navigationRequested) {
                application.navigateIntoTrackGroup(trackBank.getItemAt(request.trackIndex))
            }
            return result
        }

        override fun navigateToParentTrackGroup(
            request: TrackGroupParentNavigationRequest,
        ): TrackGroupNavigationResult {
            val result = synchronized(projectStateLock) {
                val shown = observedShownTopLevelTrackGroup
                check(shown.ready && shown.exists && shown.channelId.isNotBlank()) {
                    "Shown top-level track Group identity is not ready"
                }
                check(shown.isGroup) { "Shown top-level track is not a Group track" }
                check(shown.channelId == request.expectedShownTopLevelChannelId) {
                    "Shown top-level Group channelId mismatch: expected " +
                        "${request.expectedShownTopLevelChannelId} but found ${shown.channelId}"
                }
                val root = observedRootTrackGroup
                check(!root.ready || !root.exists || root.channelId != shown.channelId) {
                    "Bitwig is already showing the root track Group"
                }
                TrackGroupNavigationResult(shown.channelId, navigationRequested = true)
            }
            application.navigateToParentTrackGroup()
            return result
        }

        override fun setMasterColor(request: MasterColorUpdateRequest): String {
            val channelId = requireMasterChannel(request.expectedChannelId)
            masterTrack.color().set(request.red, request.green, request.blue)
            updateProjectState {
                observedMasterTrack.apply {
                    colorRed = request.red
                    colorGreen = request.green
                    colorBlue = request.blue
                }
            }
            return channelId
        }

        @Suppress("DEPRECATION")
        override fun setDevicePresetFilter(request: DevicePresetFilterRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val track = observedProjectTracks[request.trackIndex]
                val device = track.devices[request.deviceIndex]
                requireFocusedDevice(track, device, request.deviceIndex, request.expectedDeviceName, request.expectedPresetName)
                val focus = track.parameterFocus
                request.categoryIndex?.let { index ->
                    check(focus.presetCategoriesReady) { "Preset categories are not ready" }
                    check(focus.presetCategories.getOrNull(index) == request.expectedCategoryName) {
                        "Preset category $index mismatch: expected '${request.expectedCategoryName}' but found " +
                            "'${focus.presetCategories.getOrNull(index)}'"
                    }
                }
                request.creatorIndex?.let { index ->
                    check(focus.presetCreatorsReady) { "Preset creators are not ready" }
                    check(focus.presetCreators.getOrNull(index) == request.expectedCreatorName) {
                        "Preset creator $index mismatch: expected '${request.expectedCreatorName}' but found " +
                            "'${focus.presetCreators.getOrNull(index)}'"
                    }
                }
                channelId
            }
            val controls = checkNotNull(projectDeviceControls[request.trackIndex]) {
                "Device parameter controls for track ${request.trackIndex} are unavailable"
            }
            request.categoryIndex?.let(controls.cursorDevice::setPresetCategory)
            request.creatorIndex?.let(controls.cursorDevice::setPresetCreator)
            updateProjectState {
                observedProjectTracks[request.trackIndex].parameterFocus.apply {
                    presetNamesReady = false
                    presetNameCount = 0
                    presetNames = emptyList()
                }
            }
            return acceptedChannelId
        }

        @Suppress("DEPRECATION")
        override fun loadDevicePreset(request: DevicePresetLoadRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val track = observedProjectTracks[request.trackIndex]
                val device = track.devices[request.deviceIndex]
                requireFocusedDevice(
                    track,
                    device,
                    request.deviceIndex,
                    request.expectedDeviceName,
                    request.expectedCurrentPresetName,
                )
                val focus = track.parameterFocus
                check(focus.presetNamesReady) { "Preset names are not ready" }
                check(focus.presetNames.getOrNull(request.presetIndex) == request.expectedTargetPresetName) {
                    "Preset ${request.presetIndex} mismatch: expected '${request.expectedTargetPresetName}' but found " +
                        "'${focus.presetNames.getOrNull(request.presetIndex)}'"
                }
                channelId
            }
            val controls = checkNotNull(projectDeviceControls[request.trackIndex]) {
                "Device parameter controls for track ${request.trackIndex} are unavailable"
            }
            controls.cursorDevice.loadPreset(request.presetIndex)
            return acceptedChannelId
        }

        override fun setDeviceNestedBankPage(request: DeviceNestedBankPageRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val track = observedProjectTracks[request.trackIndex]
                val device = track.devices[request.deviceIndex]
                requireFocusedDevice(track, device, request.deviceIndex, request.expectedDeviceName, request.expectedPresetName)
                when (request.kind) {
                    DeviceNestedBankKind.LAYERS -> check(device.hasLayers) {
                        "Device ${request.deviceIndex} does not expose layers"
                    }
                    DeviceNestedBankKind.DRUM_PADS -> check(device.hasDrumPads) {
                        "Device ${request.deviceIndex} does not expose drum pads"
                    }
                }
                channelId
            }
            val controls = ensureNestedDeviceObservers(request.trackIndex)
            when (request.kind) {
                DeviceNestedBankKind.LAYERS -> checkNotNull(controls.layerBank).scrollPosition().set(request.startIndex)
                DeviceNestedBankKind.DRUM_PADS ->
                    checkNotNull(controls.drumPadBank).scrollPosition().set(request.startIndex)
            }
            return acceptedChannelId
        }

        override fun setDeviceNestedDevicePage(request: DeviceNestedDevicePageRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val track = observedProjectTracks[request.trackIndex]
                val device = track.devices[request.deviceIndex]
                requireFocusedDevice(track, device, request.deviceIndex, request.expectedDeviceName, request.expectedPresetName)
                val bank = when (request.kind) {
                    DeviceNestedBankKind.LAYERS -> track.parameterFocus.layers
                    DeviceNestedBankKind.DRUM_PADS -> track.parameterFocus.drumPads
                }
                val nestedChannel = bank.channels[request.nestedChannelBankIndex]
                check(nestedChannel.exists) {
                    "Nested channel ${request.nestedChannelBankIndex} is not available in the current bank page"
                }
                check(nestedChannel.channelId == request.expectedNestedChannelId) {
                    "Nested channel ${request.nestedChannelBankIndex} ID mismatch: expected " +
                        "'${request.expectedNestedChannelId}' but found '${nestedChannel.channelId}'"
                }
                check(nestedChannel.name == request.expectedNestedChannelName) {
                    "Nested channel ${request.nestedChannelBankIndex} name mismatch: expected " +
                        "'${request.expectedNestedChannelName}' but found '${nestedChannel.name}'"
                }
                check(request.startIndex < nestedChannel.deviceCount) {
                    "Nested device startIndex ${request.startIndex} is outside current deviceCount " +
                        "${nestedChannel.deviceCount}"
                }
                channelId
            }
            val controls = ensureNestedDeviceObservers(request.trackIndex)
            val deviceBank = when (request.kind) {
                DeviceNestedBankKind.LAYERS -> controls.layerDeviceBanks[request.nestedChannelBankIndex]
                DeviceNestedBankKind.DRUM_PADS -> controls.drumPadDeviceBanks[request.nestedChannelBankIndex]
            }
            deviceBank.scrollPosition().set(request.startIndex)
            return acceptedChannelId
        }

        override fun setDeviceNestedChannelMixer(
            request: DeviceNestedChannelMixerUpdateRequest,
        ): DeviceNestedChannelMixerUpdateResult {
            val result = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val track = observedProjectTracks[request.trackIndex]
                val device = track.devices[request.deviceIndex]
                requireFocusedDevice(track, device, request.deviceIndex, request.expectedDeviceName, request.expectedPresetName)
                val bank = when (request.kind) {
                    DeviceNestedBankKind.LAYERS -> track.parameterFocus.layers
                    DeviceNestedBankKind.DRUM_PADS -> track.parameterFocus.drumPads
                }
                val nestedChannel = bank.channels[request.nestedChannelBankIndex]
                check(nestedChannel.exists) {
                    "Nested channel ${request.nestedChannelBankIndex} is not available in the current bank page"
                }
                check(nestedChannel.channelId == request.expectedNestedChannelId) {
                    "Nested channel ${request.nestedChannelBankIndex} ID mismatch: expected " +
                        "'${request.expectedNestedChannelId}' but found '${nestedChannel.channelId}'"
                }
                check(nestedChannel.name == request.expectedNestedChannelName) {
                    "Nested channel ${request.nestedChannelBankIndex} name mismatch: expected " +
                        "'${request.expectedNestedChannelName}' but found '${nestedChannel.name}'"
                }
                DeviceNestedChannelMixerUpdateResult(channelId, nestedChannel.channelId, nestedChannel.name)
            }
            val controls = ensureNestedDeviceObservers(request.trackIndex)
            val channel: Channel = when (request.kind) {
                DeviceNestedBankKind.LAYERS -> checkNotNull(controls.layerBank)
                    .getItemAt(request.nestedChannelBankIndex)
                DeviceNestedBankKind.DRUM_PADS -> checkNotNull(controls.drumPadBank)
                    .getItemAt(request.nestedChannelBankIndex)
            }
            request.volumeNormalized?.let { channel.volume().set(it) }
            request.panNormalized?.let { channel.pan().set(it) }
            request.muted?.let { channel.mute().set(it) }
            request.soloed?.let { channel.solo().set(it) }
            request.activated?.let { channel.isActivated().set(it) }
            updateProjectState {
                val bank = when (request.kind) {
                    DeviceNestedBankKind.LAYERS -> observedProjectTracks[request.trackIndex].parameterFocus.layers
                    DeviceNestedBankKind.DRUM_PADS -> observedProjectTracks[request.trackIndex].parameterFocus.drumPads
                }
                bank.channels[request.nestedChannelBankIndex].apply {
                    request.volumeNormalized?.let { volumeNormalized = it }
                    request.panNormalized?.let { panNormalized = it }
                    request.muted?.let { muted = it }
                    request.soloed?.let { soloed = it }
                    request.activated?.let { activated = it }
                }
            }
            return result
        }

        override fun focusNestedDeviceParameters(request: NestedDeviceParameterFocusRequest): String {
            val channelId = synchronized(projectStateLock) {
                val accepted = requireNestedParameterAddress(request.address)
                nestedParameterFocusState(request.address).setAddress(request.address, request.pageIndex)
                accepted
            }
            val controls = nestedParameterControls(request.address)
            controls.nestedParameterCursor.selectDevice(
                nestedParameterDeviceBank(request.address).getItemAt(request.address.nestedDeviceBankIndex),
            )
            controllerHost.scheduleTask(
                {
                    controls.nestedRemoteControls.selectedPageIndex().set(request.pageIndex)
                    controllerHost.scheduleTask(
                        {
                            updateProjectState {
                                val focus = nestedParameterFocusState(request.address)
                                if (
                                    focus.addressMatches(request.address) &&
                                    focus.requestedPageIndex == request.pageIndex
                                ) {
                                    focus.focusRequestPending = false
                                }
                            }
                        },
                        DEVICE_PARAMETER_FOCUS_DELAY_MS,
                    )
                },
                DEVICE_PARAMETER_FOCUS_DELAY_MS,
            )
            return channelId
        }

        override fun setNestedDeviceRemoteControl(
            request: NestedDeviceRemoteControlUpdateRequest,
        ): DeviceRemoteControlUpdateResult {
            val result = synchronized(projectStateLock) {
                val channelId = requireNestedParameterAddress(request.address)
                val device = requireFocusedNestedParameterDevice(request.address)
                val focus = nestedParameterFocusState(request.address)
                check(
                    focus.requestedPageIndex == request.pageIndex &&
                        focus.selectedPageIndex == request.pageIndex,
                ) { "Nested Remote Controls page ${request.pageIndex} is not ready" }
                check(focus.selectedPageName == request.expectedPageName) {
                    "Nested Remote Controls page name mismatch: expected '${request.expectedPageName}' but found " +
                        "'${focus.selectedPageName}'"
                }
                val parameter = focus.parameters[request.parameterIndex]
                check(parameter.exists) { "Nested remote control ${request.parameterIndex} is not available" }
                check(parameter.name == request.expectedParameterName) {
                    "Nested remote control ${request.parameterIndex} name mismatch: expected " +
                        "'${request.expectedParameterName}' but found '${parameter.name}'"
                }
                DeviceRemoteControlUpdateResult(
                    channelId,
                    device.name,
                    focus.selectedPageName,
                    parameter.name,
                )
            }
            nestedParameterControls(request.address)
                .nestedRemoteControls
                .getParameter(request.parameterIndex)
                .set(request.valueNormalized)
            updateProjectState {
                nestedParameterFocusState(request.address)
                    .parameters[request.parameterIndex]
                    .valueNormalized = request.valueNormalized
            }
            return result
        }

        override fun manageNestedDeviceRemoteControlAutomation(
            request: NestedDeviceRemoteControlAutomationRequest,
        ): RemoteControlAutomationResult {
            val result = synchronized(projectStateLock) {
                val channelId = requireNestedParameterAddress(request.address)
                val device = requireFocusedNestedParameterDevice(request.address)
                val focus = nestedParameterFocusState(request.address)
                check(
                    focus.requestedPageIndex == request.pageIndex &&
                        focus.selectedPageIndex == request.pageIndex,
                ) { "Nested Remote Controls page ${request.pageIndex} is not ready" }
                check(focus.selectedPageName == request.expectedPageName) {
                    "Nested Remote Controls page name mismatch: expected '${request.expectedPageName}' but found " +
                        "'${focus.selectedPageName}'"
                }
                val parameter = focus.parameters[request.parameterIndex]
                check(parameter.exists) { "Nested remote control ${request.parameterIndex} is not available" }
                check(parameter.name == request.expectedParameterName) {
                    "Nested remote control ${request.parameterIndex} name mismatch: expected " +
                        "'${request.expectedParameterName}' but found '${parameter.name}'"
                }
                check(parameter.hasAutomation == request.expectedHasAutomation) {
                    "Nested remote control ${request.parameterIndex} automation state changed"
                }
                RemoteControlAutomationResult(
                    channelId,
                    device.name,
                    focus.selectedPageName,
                    parameter.name,
                    parameter.hasAutomation,
                )
            }
            val parameter = nestedParameterControls(request.address)
                .nestedRemoteControls.getParameter(request.parameterIndex)
            applyRemoteControlAutomationOperation(
                parameter,
                request.operation,
                request.valueNormalized,
                request.confirmAutomationWrite,
                request.confirmDeleteAutomation,
            )
            updateProjectState {
                val state = nestedParameterFocusState(request.address).parameters[request.parameterIndex]
                request.valueNormalized?.let { state.valueNormalized = it }
                if (request.operation == RemoteControlAutomationOperation.DELETE_ALL_AUTOMATION) {
                    state.hasAutomation = false
                }
            }
            return result
        }

        override fun setNestedDeviceDirectParameter(
            request: NestedDeviceDirectParameterUpdateRequest,
        ): DeviceDirectParameterUpdateResult {
            val result = synchronized(projectStateLock) {
                val channelId = requireNestedParameterAddress(request.address)
                val device = requireFocusedNestedParameterDevice(request.address)
                val focus = nestedParameterFocusState(request.address)
                check(focus.directParametersReady) { "Nested direct parameters are not ready" }
                val parameter = focus.directParameters.getOrNull(request.parameterIndex)
                check(parameter != null && parameter.id.isNotEmpty()) {
                    "Nested direct parameter ${request.parameterIndex} is not available"
                }
                check(parameter.id == request.expectedParameterId) {
                    "Nested direct parameter ${request.parameterIndex} ID mismatch: expected " +
                        "'${request.expectedParameterId}' but found '${parameter.id}'"
                }
                check(parameter.name == request.expectedParameterName) {
                    "Nested direct parameter ${request.parameterIndex} name mismatch: expected " +
                        "'${request.expectedParameterName}' but found '${parameter.name}'"
                }
                DeviceDirectParameterUpdateResult(channelId, device.name, parameter.id, parameter.name)
            }
            val quantizedValue =
                (request.valueNormalized * (DIRECT_PARAMETER_WRITE_RESOLUTION - 1)).roundToInt()
            nestedParameterControls(request.address).nestedParameterCursor.setDirectParameterValueNormalized(
                request.expectedParameterId,
                quantizedValue,
                DIRECT_PARAMETER_WRITE_RESOLUTION,
            )
            updateProjectState {
                nestedParameterFocusState(request.address)
                    .directParameters[request.parameterIndex]
                    .valueNormalized = request.valueNormalized
            }
            return result
        }

        override fun setNestedDeviceDirectParameterPage(
            request: NestedDeviceDirectParameterPageRequest,
        ): String {
            val visibleIds: List<String>
            val channelId = synchronized(projectStateLock) {
                val accepted = requireNestedParameterAddress(request.address)
                requireFocusedNestedParameterDevice(request.address)
                val focus = nestedParameterFocusState(request.address)
                check(focus.directParametersReady) { "Nested direct parameters are not ready" }
                check(request.startIndex == 0 || request.startIndex < focus.directParameterCount) {
                    "Nested direct parameter startIndex ${request.startIndex} is outside the current catalog of " +
                        "${focus.directParameterCount} parameters"
                }
                focus.directParameterStartIndex = request.startIndex
                focus.directParameters.forEach { it.valueDisplay = null }
                visibleIds = focus.visibleDirectParameterIds(DIRECT_PARAMETER_DISPLAY_CAPACITY)
                accepted
            }
            nestedParameterControls(request.address)
                .nestedDirectParameterDisplayObserver
                .setObservedParameterIds(visibleIds.toTypedArray())
            return channelId
        }

        @Suppress("DEPRECATION")
        override fun setNestedDevicePresetFilter(request: NestedDevicePresetFilterRequest): String {
            val channelId = synchronized(projectStateLock) {
                val accepted = requireNestedParameterAddress(request.address)
                requireFocusedNestedParameterDevice(request.address)
                val focus = nestedParameterFocusState(request.address)
                request.categoryIndex?.let { index ->
                    check(focus.presetCategoriesReady) { "Nested preset categories are not ready" }
                    check(focus.presetCategories.getOrNull(index) == request.expectedCategoryName) {
                        "Nested preset category $index mismatch: expected '${request.expectedCategoryName}' " +
                            "but found '${focus.presetCategories.getOrNull(index)}'"
                    }
                }
                request.creatorIndex?.let { index ->
                    check(focus.presetCreatorsReady) { "Nested preset creators are not ready" }
                    check(focus.presetCreators.getOrNull(index) == request.expectedCreatorName) {
                        "Nested preset creator $index mismatch: expected '${request.expectedCreatorName}' " +
                            "but found '${focus.presetCreators.getOrNull(index)}'"
                    }
                }
                accepted
            }
            val cursor = nestedParameterControls(request.address).nestedParameterCursor
            request.categoryIndex?.let(cursor::setPresetCategory)
            request.creatorIndex?.let(cursor::setPresetCreator)
            updateProjectState {
                nestedParameterFocusState(request.address).apply {
                    presetNamesReady = false
                    presetNameCount = 0
                    presetNames = emptyList()
                }
            }
            return channelId
        }

        @Suppress("DEPRECATION")
        override fun loadNestedDevicePreset(request: NestedDevicePresetLoadRequest): String {
            val channelId = synchronized(projectStateLock) {
                val accepted = requireNestedParameterAddress(request.address)
                requireFocusedNestedParameterDevice(request.address)
                val focus = nestedParameterFocusState(request.address)
                check(focus.presetNamesReady) { "Nested preset names are not ready" }
                check(focus.presetNames.getOrNull(request.presetIndex) == request.expectedTargetPresetName) {
                    "Nested preset ${request.presetIndex} mismatch: expected " +
                        "'${request.expectedTargetPresetName}' but found " +
                        "'${focus.presetNames.getOrNull(request.presetIndex)}'"
                }
                accepted
            }
            nestedParameterControls(request.address).nestedParameterCursor.loadPreset(request.presetIndex)
            return channelId
        }

        override fun copyNestedDeviceToChain(request: NestedDeviceCrossChainTransferRequest): String {
            val channelId = requireNestedParameterAddress(request.source)
            requireNestedTransferDestination(request)
            val sourceDevice = nestedParameterDeviceBank(request.source)
                .getItemAt(request.source.nestedDeviceBankIndex)
            val insertionPoint = nestedTransferDestinationInsertionPoint(request)
            insertionPoint.copyDevices(sourceDevice)
            return channelId
        }

        override fun moveNestedDeviceToChain(request: NestedDeviceCrossChainTransferRequest): String {
            val channelId = requireNestedParameterAddress(request.source)
            requireNestedTransferDestination(request)
            val sourceDevice = nestedParameterDeviceBank(request.source)
                .getItemAt(request.source.nestedDeviceBankIndex)
            val insertionPoint = nestedTransferDestinationInsertionPoint(request)
            insertionPoint.moveDevices(sourceDevice)
            return channelId
        }

        override fun copyTopLevelDeviceToChain(
            request: TopLevelDeviceCrossChainTransferRequest,
        ): TopLevelDeviceCrossChainTransferResult {
            val sourceChannelId = requireTopLevelDeviceAddress(request.source)
            val destinationChannelId = requireTopLevelDeviceChain(request.destination)
            topLevelDeviceChainInsertionPoint(request.destination, request.location, trackBank, masterTrack)
                .copyDevices(topLevelDevice(request.source))
            return TopLevelDeviceCrossChainTransferResult(sourceChannelId, destinationChannelId)
        }

        override fun moveTopLevelDeviceToChain(
            request: TopLevelDeviceCrossChainTransferRequest,
        ): TopLevelDeviceCrossChainTransferResult {
            val sourceChannelId = requireTopLevelDeviceAddress(request.source)
            val destinationChannelId = requireTopLevelDeviceChain(request.destination)
            topLevelDeviceChainInsertionPoint(request.destination, request.location, trackBank, masterTrack)
                .moveDevices(topLevelDevice(request.source))
            return TopLevelDeviceCrossChainTransferResult(sourceChannelId, destinationChannelId)
        }

        override fun moveTopLevelDevicesBatch(
            request: TopLevelDeviceBatchMoveRequest,
        ): TopLevelDeviceCrossChainTransferResult {
            val sourceChannelId = requireTopLevelDeviceChain(request.sourceChain)
            request.sources.forEach { source ->
                requireTopLevelDeviceIdentity(request.sourceChain, source)
            }
            val destinationChannelId = requireTopLevelDeviceChain(request.destination)
            request.destinationDevice?.let { destination ->
                requireTopLevelDeviceIdentity(request.destination, destination)
            }
            val sources = request.sources
                .map { source -> topLevelDevice(request.sourceChain, source.deviceIndex) }
                .toTypedArray()
            val insertionPoint = when (request.placement) {
                TopLevelDeviceBatchMovePlacement.START -> topLevelDeviceChainInsertionPoint(
                    request.destination,
                    DeviceInsertionLocation.START,
                    trackBank,
                    masterTrack,
                )
                TopLevelDeviceBatchMovePlacement.END -> topLevelDeviceChainInsertionPoint(
                    request.destination,
                    DeviceInsertionLocation.END,
                    trackBank,
                    masterTrack,
                )
                TopLevelDeviceBatchMovePlacement.BEFORE -> {
                    val destination = checkNotNull(request.destinationDevice)
                    topLevelDevice(request.destination, destination.deviceIndex).beforeDeviceInsertionPoint()
                }
                TopLevelDeviceBatchMovePlacement.AFTER -> {
                    val destination = checkNotNull(request.destinationDevice)
                    topLevelDevice(request.destination, destination.deviceIndex).afterDeviceInsertionPoint()
                }
            }
            insertionPoint.moveDevices(*sources)
            return TopLevelDeviceCrossChainTransferResult(sourceChannelId, destinationChannelId)
        }

        override fun setDeviceActiveChain(request: DeviceActiveChainUpdateRequest): String {
            val channelId = synchronized(projectStateLock) {
                val accepted = requireTopLevelDeviceAddress(request.target)
                val selectorState = requireFocusedTopLevelDeviceChainSelector(request.target)
                requireActiveChainUpdate(
                    selectorState,
                    request.expectedChainCount,
                    request.expectedActiveChainIndex,
                    request.activeChainIndex,
                )
                accepted
            }
            topLevelDeviceControls(request.target).chainSelector.activeChainIndex().set(request.activeChainIndex)
            updateProjectState {
                topLevelDeviceParameterFocusState(request.target).chainSelector.activeChainIndex =
                    request.activeChainIndex
            }
            return channelId
        }

        override fun setNestedDeviceActiveChain(request: NestedDeviceActiveChainUpdateRequest): String {
            val channelId = synchronized(projectStateLock) {
                val accepted = requireNestedParameterAddress(request.address)
                requireFocusedNestedParameterDevice(request.address)
                requireActiveChainUpdate(
                    nestedParameterFocusState(request.address).chainSelector,
                    request.expectedChainCount,
                    request.expectedActiveChainIndex,
                    request.activeChainIndex,
                )
                accepted
            }
            nestedParameterControls(request.address)
                .nestedChainSelector
                .activeChainIndex()
                .set(request.activeChainIndex)
            updateProjectState {
                nestedParameterFocusState(request.address).chainSelector.activeChainIndex =
                    request.activeChainIndex
            }
            return channelId
        }

        override fun setNestedDeviceUi(request: NestedDeviceUiUpdateRequest): String {
            val channelId = requireNestedParameterAddress(request.target)
            val device = nestedParameterDeviceBank(request.target).getItemAt(request.target.nestedDeviceBankIndex)
            request.windowOpen?.let { device.isWindowOpen().set(it) }
            request.expanded?.let { device.isExpanded().set(it) }
            request.macroSectionVisible?.let { device.isMacroSectionVisible().set(it) }
            request.remoteControlsSectionVisible?.let { device.isRemoteControlsSectionVisible().set(it) }
            request.parameterPageSectionVisible?.let { device.isParameterPageSectionVisible().set(it) }
            updateProjectState {
                val state = nestedParameterDeviceState(request.target)
                request.windowOpen?.let { state.windowOpen = it }
                request.expanded?.let { state.expanded = it }
                request.macroSectionVisible?.let { state.macroSectionVisible = it }
                request.remoteControlsSectionVisible?.let { state.remoteControlsSectionVisible = it }
                request.parameterPageSectionVisible?.let { state.parameterPageSectionVisible = it }
            }
            return channelId
        }

        override fun insertDeviceNestedDevice(request: DeviceNestedDeviceInsertRequest): String {
            val acceptedChannelId = requireNestedChannelAddress(request.channel)
            val channel = nestedChannelControls(request.channel).first
            val insertionPoint = when (request.location) {
                DeviceInsertionLocation.START -> channel.startOfDeviceChainInsertionPoint()
                DeviceInsertionLocation.END -> channel.endOfDeviceChainInsertionPoint()
            }
            when (request.provider) {
                DeviceProvider.BITWIG -> insertionPoint.insertBitwigDevice(UUID.fromString(request.deviceId))
                DeviceProvider.VST2 -> insertionPoint.insertVST2Device(request.deviceId.toInt())
                DeviceProvider.VST3 -> insertionPoint.insertVST3Device(request.deviceId)
                DeviceProvider.CLAP -> insertionPoint.insertCLAPDevice(request.deviceId)
            }
            return acceptedChannelId
        }

        override fun replaceDeviceNestedDevice(request: DeviceNestedDeviceReplaceRequest): String {
            val acceptedChannelId = requireNestedDeviceAddress(request.target)
            val device = nestedChannelControls(request.target.channel).second
                .getItemAt(request.target.nestedDeviceBankIndex)
            val insertionPoint = device.replaceDeviceInsertionPoint()
            when (request.provider) {
                DeviceProvider.BITWIG -> insertionPoint.insertBitwigDevice(UUID.fromString(request.deviceId))
                DeviceProvider.VST2 -> insertionPoint.insertVST2Device(request.deviceId.toInt())
                DeviceProvider.VST3 -> insertionPoint.insertVST3Device(request.deviceId)
                DeviceProvider.CLAP -> insertionPoint.insertCLAPDevice(request.deviceId)
            }
            return acceptedChannelId
        }

        override fun setDeviceNestedDeviceEnabled(
            request: DeviceNestedDeviceEnabledUpdateRequest,
        ): String {
            val acceptedChannelId = requireNestedDeviceAddress(request.target)
            nestedChannelControls(request.target.channel).second
                .getItemAt(request.target.nestedDeviceBankIndex)
                .isEnabled()
                .set(request.enabled)
            updateProjectState {
                nestedChannelState(request.target.channel)
                    .devices[request.target.nestedDeviceBankIndex]
                    .enabled = request.enabled
            }
            return acceptedChannelId
        }

        override fun duplicateDeviceNestedDevice(request: DeviceNestedDeviceAddressRequest): String {
            val acceptedChannelId = requireNestedDeviceAddress(request)
            nestedChannelControls(request.channel).second
                .getItemAt(request.nestedDeviceBankIndex)
                .duplicateObject()
            return acceptedChannelId
        }

        override fun moveDeviceNestedDevice(request: DeviceNestedDeviceMoveRequest): String {
            val source = DeviceNestedDeviceAddressRequest(
                request.channel,
                request.sourceNestedDeviceBankIndex,
                request.expectedSourceNestedDeviceName,
                request.expectedSourceNestedPresetName,
            )
            val destination = DeviceNestedDeviceAddressRequest(
                request.channel,
                request.destinationNestedDeviceBankIndex,
                request.expectedDestinationNestedDeviceName,
                request.expectedDestinationNestedPresetName,
            )
            val acceptedChannelId = requireNestedDeviceAddress(source)
            requireNestedDeviceAddress(destination)
            val bank = nestedChannelControls(request.channel).second
            val sourceDevice = bank.getItemAt(request.sourceNestedDeviceBankIndex)
            val destinationDevice = bank.getItemAt(request.destinationNestedDeviceBankIndex)
            when (request.placement) {
                DeviceMovePlacement.BEFORE -> destinationDevice.beforeDeviceInsertionPoint().moveDevices(sourceDevice)
                DeviceMovePlacement.AFTER -> destinationDevice.afterDeviceInsertionPoint().moveDevices(sourceDevice)
            }
            return acceptedChannelId
        }

        override fun deleteDeviceNestedDevice(request: DeviceNestedDeviceAddressRequest) {
            requireNestedDeviceAddress(request)
            nestedChannelControls(request.channel).second
                .getItemAt(request.nestedDeviceBankIndex)
                .deleteObject()
        }

        override fun openPopupBrowser(context: PopupBrowserContextGuard): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = when (context.target) {
                    PopupBrowserTarget.TRACK ->
                        requireTrackAddress(checkNotNull(context.trackIndex), context.expectedChannelId)
                    PopupBrowserTarget.MASTER -> requireMasterChannel(context.expectedChannelId)
                }
                check(!popupBrowserState.exists && !popupBrowserState.openRequestPending) {
                    "A popup browser session is already open or pending"
                }
                if (context.operation == PopupBrowserOperation.REPLACE) {
                    when (context.target) {
                        PopupBrowserTarget.TRACK -> requireDeviceAddress(
                            DeviceAddressRequest(
                                checkNotNull(context.trackIndex),
                                context.expectedChannelId,
                                checkNotNull(context.deviceIndex),
                                checkNotNull(context.expectedDeviceName),
                                checkNotNull(context.expectedPresetName),
                            ),
                        )
                        PopupBrowserTarget.MASTER -> requireMasterDeviceAddress(
                            MasterDeviceAddressRequest(
                                context.expectedChannelId,
                                checkNotNull(context.deviceIndex),
                                checkNotNull(context.expectedDeviceName),
                                checkNotNull(context.expectedPresetName),
                            ),
                        )
                    }
                }
                if (context.operation == PopupBrowserOperation.INSERT_CLIP) {
                    check(context.target == PopupBrowserTarget.TRACK) {
                        "insert_clip is only valid for a normal track"
                    }
                    val trackIndex = checkNotNull(context.trackIndex)
                    val sceneIndex = checkNotNull(context.sceneIndex)
                    requireSceneAddress(sceneIndex, checkNotNull(context.expectedSceneName))
                    val hasContent = observedProjectTracks[trackIndex].patterns[sceneIndex].hasContent
                    check(hasContent == context.expectedHasContent) {
                        "Launcher slot $trackIndex:$sceneIndex content state changed"
                    }
                    check(!hasContent) { "Launcher slot $trackIndex:$sceneIndex must be empty for insert_clip" }
                }
                popupBrowserState.beginOpen(
                    PopupBrowserContextSnapshot(
                        operation = context.operation.name.lowercase(),
                        trackIndex = context.trackIndex,
                        channelId = channelId,
                        deviceIndex = context.deviceIndex,
                        deviceName = context.expectedDeviceName,
                        presetName = context.expectedPresetName,
                        target = context.target.name.lowercase(),
                        sceneIndex = context.sceneIndex,
                        sceneName = context.expectedSceneName,
                        expectedHasContent = context.expectedHasContent,
                    ),
                )
                channelId
            }
            try {
                when (context.target) {
                    PopupBrowserTarget.TRACK -> {
                        val trackIndex = checkNotNull(context.trackIndex)
                        val track = trackBank.getItemAt(trackIndex)
                        when (context.operation) {
                            PopupBrowserOperation.INSERT_START -> track.startOfDeviceChainInsertionPoint().browse()
                            PopupBrowserOperation.INSERT_END -> track.endOfDeviceChainInsertionPoint().browse()
                            PopupBrowserOperation.REPLACE -> checkNotNull(projectDeviceControls[trackIndex])
                                .deviceBank
                                .getItemAt(checkNotNull(context.deviceIndex))
                                .replaceDeviceInsertionPoint()
                                .browse()
                            PopupBrowserOperation.INSERT_CLIP -> track.clipLauncherSlotBank()
                                .getItemAt(checkNotNull(context.sceneIndex))
                                .browseToInsertClip()
                        }
                    }
                    PopupBrowserTarget.MASTER -> when (context.operation) {
                        PopupBrowserOperation.INSERT_START -> masterTrack.startOfDeviceChainInsertionPoint().browse()
                        PopupBrowserOperation.INSERT_END -> masterTrack.endOfDeviceChainInsertionPoint().browse()
                        PopupBrowserOperation.REPLACE -> checkNotNull(masterDeviceControls)
                            .deviceBank
                            .getItemAt(checkNotNull(context.deviceIndex))
                            .replaceDeviceInsertionPoint()
                            .browse()
                        PopupBrowserOperation.INSERT_CLIP -> error(
                            "insert_clip is not available on the Master track",
                        )
                    }
                }
            } catch (error: Throwable) {
                updateProjectState {
                    popupBrowserState.openRequestPending = false
                    popupBrowserState.context = null
                }
                throw error
            }
            return acceptedChannelId
        }

        override fun setPopupBrowserContentType(request: PopupBrowserContentTypeRequest): String {
            val channelId = requirePopupBrowserContext(request.context)
            synchronized(projectStateLock) {
                check(popupBrowserState.contentTypeNames.getOrNull(request.contentTypeIndex) == request.expectedContentTypeName) {
                    "Popup browser content type ${request.contentTypeIndex} mismatch"
                }
                popupBrowserState.invalidateCatalog()
            }
            checkNotNull(popupBrowserControls).browser.selectedContentTypeIndex().set(request.contentTypeIndex)
            return channelId
        }

        override fun setPopupBrowserFilter(request: PopupBrowserFilterRequest): String {
            val channelId = requirePopupBrowserContext(request.context)
            val controls = checkNotNull(popupBrowserControls).filterColumns.getValue(request.column)
            synchronized(projectStateLock) {
                val columnState = popupBrowserState.columns.getValue(request.column)
                val item = if (request.itemBankIndex == -1) {
                    columnState.wildcard
                } else {
                    columnState.items[request.itemBankIndex]
                }
                check(item.exists && item.name == request.expectedItemName) {
                    "Popup browser ${request.column.name.lowercase()} item ${request.itemBankIndex} mismatch"
                }
                popupBrowserState.invalidateCatalog()
            }
            if (request.itemBankIndex == -1) {
                controls.wildcard.isSelected().set(true)
            } else {
                controls.itemBank.getItemAt(request.itemBankIndex).isSelected().set(true)
            }
            return channelId
        }

        override fun setPopupBrowserPage(request: PopupBrowserPageRequest): String {
            val channelId = requirePopupBrowserContext(request.context)
            synchronized(projectStateLock) {
                val state = if (request.column == PopupBrowserColumn.RESULTS) {
                    popupBrowserState.results
                } else {
                    popupBrowserState.columns.getValue(request.column)
                }
                check(state.ready && request.startIndex < state.itemCount) {
                    "Popup browser ${request.column.name.lowercase()} startIndex ${request.startIndex} is unavailable"
                }
                state.ready = false
            }
            val controls = checkNotNull(popupBrowserControls)
            if (request.column == PopupBrowserColumn.RESULTS) {
                controls.resultsBank.scrollPosition().set(request.startIndex)
            } else {
                controls.filterColumns.getValue(request.column).itemBank.scrollPosition().set(request.startIndex)
            }
            return channelId
        }

        override fun setPopupBrowserResult(request: PopupBrowserResultRequest): String {
            val channelId = requirePopupBrowserContext(request.context)
            synchronized(projectStateLock) {
                val item = popupBrowserState.results.items[request.resultBankIndex]
                check(item.exists && item.name == request.expectedResultName) {
                    "Popup browser result ${request.resultBankIndex} mismatch"
                }
            }
            checkNotNull(popupBrowserControls).resultsBank
                .getItemAt(request.resultBankIndex)
                .isSelected()
                .set(true)
            return channelId
        }

        override fun setPopupBrowserAudition(request: PopupBrowserAuditionRequest): String {
            val channelId = requirePopupBrowserContext(request.context)
            synchronized(projectStateLock) {
                if (request.shouldAudition) check(popupBrowserState.canAudition) {
                    "Popup browser cannot audition the current content"
                }
            }
            checkNotNull(popupBrowserControls).browser.shouldAudition().set(request.shouldAudition)
            return channelId
        }

        override fun commitPopupBrowser(request: PopupBrowserCommitRequest): String {
            val channelId = requirePopupBrowserContext(request.context)
            synchronized(projectStateLock) {
                val item = popupBrowserState.results.items[request.resultBankIndex]
                check(item.exists && item.selected && item.name == request.expectedResultName) {
                    "Popup browser selected result ${request.resultBankIndex} mismatch"
                }
            }
            checkNotNull(popupBrowserControls).browser.commit()
            return channelId
        }

        override fun cancelPopupBrowser(context: PopupBrowserContextGuard): String {
            val channelId = requirePopupBrowserContext(context)
            checkNotNull(popupBrowserControls).browser.cancel()
            return channelId
        }

        override fun setDeviceEnabled(request: DeviceEnabledUpdateRequest): String {
            val acceptedChannelId = requireDeviceAddress(request.target)
            val controls = checkNotNull(projectDeviceControls[request.target.trackIndex]) {
                "Device controls for track ${request.target.trackIndex} are unavailable"
            }
            controls.deviceBank.getItemAt(request.target.deviceIndex).isEnabled().set(request.enabled)
            updateProjectState {
                observedProjectTracks[request.target.trackIndex]
                    .devices[request.target.deviceIndex]
                    .enabled = request.enabled
            }
            return acceptedChannelId
        }

        override fun setDeviceUi(request: DeviceUiUpdateRequest): String {
            val acceptedChannelId = requireDeviceAddress(request.target)
            val controls = checkNotNull(projectDeviceControls[request.target.trackIndex]) {
                "Device controls for track ${request.target.trackIndex} are unavailable"
            }
            val device = controls.deviceBank.getItemAt(request.target.deviceIndex)
            request.windowOpen?.let { device.isWindowOpen().set(it) }
            request.expanded?.let { device.isExpanded().set(it) }
            request.macroSectionVisible?.let { device.isMacroSectionVisible().set(it) }
            request.remoteControlsSectionVisible?.let { device.isRemoteControlsSectionVisible().set(it) }
            request.parameterPageSectionVisible?.let { device.isParameterPageSectionVisible().set(it) }
            updateProjectState {
                val state = observedProjectTracks[request.target.trackIndex].devices[request.target.deviceIndex]
                request.windowOpen?.let { state.windowOpen = it }
                request.expanded?.let { state.expanded = it }
                request.macroSectionVisible?.let { state.macroSectionVisible = it }
                request.remoteControlsSectionVisible?.let { state.remoteControlsSectionVisible = it }
                request.parameterPageSectionVisible?.let { state.parameterPageSectionVisible = it }
            }
            return acceptedChannelId
        }

        override fun duplicateDevice(request: DeviceAddressRequest): String {
            val acceptedChannelId = requireDeviceAddress(request)
            val controls = checkNotNull(projectDeviceControls[request.trackIndex]) {
                "Device controls for track ${request.trackIndex} are unavailable"
            }
            controls.deviceBank.getItemAt(request.deviceIndex).duplicateObject()
            return acceptedChannelId
        }

        override fun moveDevice(request: DeviceMoveRequest) {
            requireDeviceAddress(request.source)
            requireDeviceAddress(request.destination)
            val sourceControls = checkNotNull(projectDeviceControls[request.source.trackIndex]) {
                "Device controls for source track ${request.source.trackIndex} are unavailable"
            }
            val destinationControls = checkNotNull(projectDeviceControls[request.destination.trackIndex]) {
                "Device controls for destination track ${request.destination.trackIndex} are unavailable"
            }
            val source = sourceControls.deviceBank.getItemAt(request.source.deviceIndex)
            val destination = destinationControls.deviceBank.getItemAt(request.destination.deviceIndex)
            when (request.placement) {
                DeviceMovePlacement.BEFORE -> destination.beforeDeviceInsertionPoint().moveDevices(source)
                DeviceMovePlacement.AFTER -> destination.afterDeviceInsertionPoint().moveDevices(source)
            }
        }

        override fun deleteDevice(request: DeviceAddressRequest) {
            requireDeviceAddress(request)
            val controls = checkNotNull(projectDeviceControls[request.trackIndex]) {
                "Device controls for track ${request.trackIndex} are unavailable"
            }
            controls.deviceBank.getItemAt(request.deviceIndex).deleteObject()
        }

        override fun duplicateTrack(request: TrackAddressRequest): String {
            val acceptedChannelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
            trackBank.getItemAt(request.trackIndex).duplicateObject()
            return acceptedChannelId
        }

        override fun moveTrack(request: TrackMoveRequest) {
            requireTrackAddress(request.sourceTrackIndex, request.expectedSourceChannelId)
            requireTrackAddress(request.destinationTrackIndex, request.expectedDestinationChannelId)
            val source = trackBank.getItemAt(request.sourceTrackIndex)
            val destination = trackBank.getItemAt(request.destinationTrackIndex)
            when (request.placement) {
                TrackMovePlacement.BEFORE -> destination.beforeTrackInsertionPoint().moveTracks(source)
                TrackMovePlacement.AFTER -> destination.afterTrackInsertionPoint().moveTracks(source)
            }
        }

        override fun moveTracks(request: TrackBatchMoveRequest) {
            request.sources.forEach { source ->
                requireTrackAddress(source.trackIndex, source.expectedChannelId)
            }
            requireTrackAddress(request.destination.trackIndex, request.destination.expectedChannelId)
            val sources = request.sources
                .map { source -> trackBank.getItemAt(source.trackIndex) }
                .toTypedArray()
            val destination = trackBank.getItemAt(request.destination.trackIndex)
            when (request.placement) {
                TrackMovePlacement.BEFORE -> destination.beforeTrackInsertionPoint().moveTracks(*sources)
                TrackMovePlacement.AFTER -> destination.afterTrackInsertionPoint().moveTracks(*sources)
            }
        }

        override fun copyTracks(request: TrackBatchCopyRequest) {
            request.sources.forEach { source ->
                requireTrackAddress(source.trackIndex, source.expectedChannelId)
            }
            requireTrackAddress(request.destination.trackIndex, request.destination.expectedChannelId)
            val sources = request.sources
                .map { source -> trackBank.getItemAt(source.trackIndex) }
                .toTypedArray()
            val destination = trackBank.getItemAt(request.destination.trackIndex)
            when (request.placement) {
                TrackMovePlacement.BEFORE -> destination.beforeTrackInsertionPoint().copyTracks(*sources)
                TrackMovePlacement.AFTER -> destination.afterTrackInsertionPoint().copyTracks(*sources)
            }
        }

        override fun deleteTrack(request: TrackAddressRequest) {
            requireTrackAddress(request.trackIndex, request.expectedChannelId)
            trackBank.getItemAt(request.trackIndex).deleteObject()
        }

        override fun createTrack(request: TrackCreateRequest) {
            when (request.type) {
                TrackCreationType.AUDIO -> application.createAudioTrack(request.position)
                TrackCreationType.INSTRUMENT -> application.createInstrumentTrack(request.position)
                TrackCreationType.EFFECT -> application.createEffectTrack(request.position)
            }
        }

        override fun renameTrack(request: TrackRenameRequest): String {
            val acceptedChannelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
            trackBank.getItemAt(request.trackIndex).setName(request.name)
            updateProjectState { observedProjectTracks[request.trackIndex].name = request.name }
            return acceptedChannelId
        }

        override fun createScenes(request: SceneBatchCreateRequest) {
            repeat(request.count) { project.createScene() }
        }

        override fun createSceneFromPlayingLauncherClips() {
            project.createSceneFromPlayingLauncherClips()
        }

        override fun selectSceneInEditor(request: SceneTargetRequest) {
            requireSceneAddress(request.sceneIndex, request.expectedName)
            sceneBank.getItemAt(request.sceneIndex).selectInEditor()
        }

        override fun showSceneInEditor(request: SceneTargetRequest) {
            requireSceneAddress(request.sceneIndex, request.expectedName)
            sceneBank.getItemAt(request.sceneIndex).showInEditor()
        }

        override fun renameScene(request: SceneRenameRequest) {
            requireSceneAddress(request.sceneIndex, request.expectedName)
            sceneBank.getItemAt(request.sceneIndex).name().set(request.name)
            updateProjectState { observedProjectScenes[request.sceneIndex].name = request.name }
        }

        override fun setSceneColor(request: SceneColorUpdateRequest) {
            requireSceneAddress(request.sceneIndex, request.expectedName)
            sceneBank.getItemAt(request.sceneIndex).color().set(request.red, request.green, request.blue)
            updateProjectState {
                observedProjectScenes[request.sceneIndex].apply {
                    colorRed = request.red
                    colorGreen = request.green
                    colorBlue = request.blue
                }
            }
        }

        override fun duplicateScene(request: SceneTargetRequest) {
            requireSceneAddress(request.sceneIndex, request.expectedName)
            sceneBank.getItemAt(request.sceneIndex).duplicateObject()
        }

        override fun moveScene(request: SceneMoveRequest) {
            requireSceneAddress(request.sourceSceneIndex, request.expectedSourceName)
            requireSceneAddress(request.destinationSceneIndex, request.expectedDestinationName)
            val source = sceneBank.getItemAt(request.sourceSceneIndex)
            val destination = sceneBank.getItemAt(request.destinationSceneIndex)
            when (request.placement) {
                SceneMovePlacement.BEFORE -> destination.previousSceneInsertionPoint().moveSlotsOrScenes(source)
                SceneMovePlacement.AFTER -> destination.nextSceneInsertionPoint().moveSlotsOrScenes(source)
            }
        }

        override fun copyScenes(request: SceneBatchTransferRequest) {
            requireSceneBatchTransfer(request)
            val sources = request.sources.map { sceneBank.getItemAt(it.sceneIndex) }.toTypedArray()
            val destination = sceneBank.getItemAt(request.destination.sceneIndex)
            when (request.placement) {
                SceneMovePlacement.BEFORE ->
                    destination.previousSceneInsertionPoint().copySlotsOrScenes(*sources)
                SceneMovePlacement.AFTER ->
                    destination.nextSceneInsertionPoint().copySlotsOrScenes(*sources)
            }
        }

        override fun moveScenes(request: SceneBatchTransferRequest) {
            requireSceneBatchTransfer(request)
            val sources = request.sources.map { sceneBank.getItemAt(it.sceneIndex) }.toTypedArray()
            val destination = sceneBank.getItemAt(request.destination.sceneIndex)
            when (request.placement) {
                SceneMovePlacement.BEFORE ->
                    destination.previousSceneInsertionPoint().moveSlotsOrScenes(*sources)
                SceneMovePlacement.AFTER ->
                    destination.nextSceneInsertionPoint().moveSlotsOrScenes(*sources)
            }
        }

        override fun deleteScene(request: SceneTargetRequest) {
            requireSceneAddress(request.sceneIndex, request.expectedName)
            sceneBank.getItemAt(request.sceneIndex).deleteObject()
        }

        override fun launchScene(request: SceneLaunchRequest) {
            requireSceneAddress(request.sceneIndex, request.expectedName)
            val scene = sceneBank.getItemAt(request.sceneIndex)
            if (request.alternativeSettings) {
                scene.launchAlt()
            } else if (request.quantization == null && request.launchMode == null) {
                scene.launch()
            } else {
                scene.launchWithOptions(request.quantization ?: "default", request.launchMode ?: "default")
            }
        }

        override fun launchLauncherClip(request: LauncherClipLaunchRequest): String {
            val acceptedChannelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
            val (hasContent, clipName) = synchronized(projectStateLock) {
                observedProjectTracks[request.trackIndex].patterns[request.sceneIndex].let {
                    it.hasContent to it.name
                }
            }
            check(hasContent) { "Launcher slot ${request.trackIndex}:${request.sceneIndex} no longer has a clip" }
            request.expectedClipName?.let { expectedName ->
                check(clipName == expectedName) {
                    "Launcher clip ${request.trackIndex}:${request.sceneIndex} name mismatch: expected " +
                        "'$expectedName' but found '$clipName'"
                }
            }
            val slot = trackBank.getItemAt(request.trackIndex)
                .clipLauncherSlotBank()
                .getItemAt(request.sceneIndex)
            if (request.alternativeSettings) {
                slot.launchAlt()
            } else if (request.quantization == null && request.launchMode == null) {
                slot.launch()
            } else {
                slot.launchWithOptions(request.quantization ?: "default", request.launchMode ?: "default")
            }
            return acceptedChannelId
        }

        override fun launchLastTrackLauncherClip(request: TrackLastLauncherClipLaunchRequest): String {
            val acceptedChannelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
            trackBank.getItemAt(request.trackIndex).launchLastClipWithOptions(
                request.quantization ?: "default",
                request.launchMode ?: "default",
            )
            return acceptedChannelId
        }

        override fun releaseSceneLaunch(request: SceneLaunchReleaseRequest) {
            requireSceneAddress(request.sceneIndex, request.expectedName)
            val scene = sceneBank.getItemAt(request.sceneIndex)
            if (request.alternativeSettings) scene.launchReleaseAlt() else scene.launchRelease()
        }

        override fun releaseLauncherClipLaunch(request: LauncherClipAddressRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val pattern = observedProjectTracks[request.trackIndex].patterns[request.sceneIndex]
                check(pattern.hasContent) {
                    "Launcher slot ${request.trackIndex}:${request.sceneIndex} no longer has a clip"
                }
                check(pattern.name == request.expectedClipName) {
                    "Launcher clip ${request.trackIndex}:${request.sceneIndex} name mismatch: expected " +
                        "'${request.expectedClipName}' but found '${pattern.name}'"
                }
                channelId
            }
            val slot = trackBank.getItemAt(request.trackIndex)
                .clipLauncherSlotBank()
                .getItemAt(request.sceneIndex)
            if (request.alternativeSettings) slot.launchReleaseAlt() else slot.launchRelease()
            return acceptedChannelId
        }

        override fun stopTrackLauncher(request: TrackLauncherStopRequest): String {
            val acceptedChannelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
            val track = trackBank.getItemAt(request.trackIndex)
            if (request.alternativeSettings) track.stopAlt() else track.stop()
            return acceptedChannelId
        }

        override fun recordLauncherClip(request: LauncherClipRecordRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                requireSceneAddress(request.sceneIndex, request.expectedSceneName)
                val track = observedProjectTracks[request.trackIndex]
                check(track.armed) { "Track ${request.trackIndex} is no longer armed" }
                check(!track.patterns[request.sceneIndex].hasContent) {
                    "Launcher slot ${request.trackIndex}:${request.sceneIndex} is no longer empty"
                }
                channelId
            }
            trackBank.getItemAt(request.trackIndex)
                .clipLauncherSlotBank()
                .getItemAt(request.sceneIndex)
                .record()
            return acceptedChannelId
        }

        override fun selectLauncherSlot(request: LauncherSlotTargetRequest): String {
            val acceptedChannelId = requireLauncherSlotTarget(request)
            trackBank.getItemAt(request.trackIndex)
                .clipLauncherSlotBank()
                .getItemAt(request.sceneIndex)
                .select()
            return acceptedChannelId
        }

        override fun showLauncherSlotInEditor(request: LauncherSlotTargetRequest): String {
            val acceptedChannelId = requireLauncherSlotTarget(request)
            trackBank.getItemAt(request.trackIndex)
                .clipLauncherSlotBank()
                .getItemAt(request.sceneIndex)
                .showInEditor()
            return acceptedChannelId
        }

        override fun createLauncherClipAtOrAfter(request: LauncherClipCreateAtOrAfterRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val trackState = observedProjectTracks[request.trackIndex]
                check(trackState.canHoldNoteData || trackState.canHoldAudioData) {
                    "Track ${request.trackIndex} cannot hold Launcher Clip content"
                }
                check(totalProjectSceneCount == request.expectedTotalSceneCount) {
                    "Scene count mismatch: expected ${request.expectedTotalSceneCount} but found " +
                        totalProjectSceneCount
                }
                channelId
            }
            val track = trackBank.getItemAt(request.trackIndex)
            request.lengthInBeats?.let { length ->
                track.createNewLauncherClip(request.absoluteSlotIndex, length)
            } ?: track.createNewLauncherClip(request.absoluteSlotIndex)
            return acceptedChannelId
        }

        override fun recordLauncherClipAtOrAfter(request: LauncherClipRecordAtOrAfterRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                val trackState = observedProjectTracks[request.trackIndex]
                check(trackState.canHoldNoteData || trackState.canHoldAudioData) {
                    "Track ${request.trackIndex} cannot hold Launcher Clip content"
                }
                check(totalProjectSceneCount == request.expectedTotalSceneCount) {
                    "Scene count mismatch: expected ${request.expectedTotalSceneCount} but found " +
                        totalProjectSceneCount
                }
                check(trackState.armed) {
                    "Track ${request.trackIndex} is no longer armed"
                }
                channelId
            }
            trackBank.getItemAt(request.trackIndex).recordNewLauncherClip(request.absoluteSlotIndex)
            return acceptedChannelId
        }

        override fun selectAbsoluteLauncherSlot(request: LauncherAbsoluteSlotSelectRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                check(totalProjectSceneCount == request.expectedTotalSceneCount) {
                    "Scene count mismatch: expected ${request.expectedTotalSceneCount} but found " +
                        totalProjectSceneCount
                }
                check(request.absoluteSlotIndex < totalProjectSceneCount) {
                    "Absolute Launcher slot ${request.absoluteSlotIndex} is outside the current " +
                        "$totalProjectSceneCount Scenes"
                }
                val observedScene = observedProjectScenes.firstOrNull {
                    it.exists && it.position == request.absoluteSlotIndex
                }
                request.expectedSceneName?.let { expectedName ->
                    check(observedScene != null) {
                        "Scene at absolute position ${request.absoluteSlotIndex} is no longer observed"
                    }
                    check(observedScene.name == expectedName) {
                        "Scene at absolute position ${request.absoluteSlotIndex} name mismatch: expected " +
                            "'$expectedName' but found '${observedScene.name}'"
                    }
                } ?: check(observedScene == null) {
                    "Scene at absolute position ${request.absoluteSlotIndex} became observed; refresh before selecting"
                }
                channelId
            }
            trackBank.getItemAt(request.trackIndex).selectSlot(request.absoluteSlotIndex)
            return acceptedChannelId
        }

        override fun duplicateLauncherClipUnspecified(
            request: LauncherClipDuplicateUnspecifiedRequest,
        ): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                check(totalProjectSceneCount == request.expectedTotalSceneCount) {
                    "Scene count mismatch: expected ${request.expectedTotalSceneCount} but found " +
                        totalProjectSceneCount
                }
                requireSceneAddress(request.sceneIndex, request.expectedSceneName)
                val source = observedProjectTracks[request.trackIndex].patterns[request.sceneIndex]
                check(source.hasContent) {
                    "Source Launcher slot ${request.trackIndex}:${request.sceneIndex} has no clip"
                }
                check(source.name == request.expectedClipName) {
                    "Source Launcher clip name mismatch: expected '${request.expectedClipName}' but found " +
                        "'${source.name}'"
                }
                channelId
            }
            trackBank.getItemAt(request.trackIndex)
                .clipLauncherSlotBank()
                .getItemAt(request.sceneIndex)
                .duplicateClip()
            return acceptedChannelId
        }

        override fun copyLauncherClip(request: LauncherClipTransferRequest) {
            requireLauncherClipTransfer(request)
            val source = trackBank.getItemAt(request.sourceTrackIndex)
                .clipLauncherSlotBank()
                .getItemAt(request.sourceSceneIndex)
            val destination = trackBank.getItemAt(request.destinationTrackIndex)
                .clipLauncherSlotBank()
                .getItemAt(request.destinationSceneIndex)
            destination.replaceInsertionPoint().copySlotsOrScenes(source)
        }

        override fun moveLauncherClip(request: LauncherClipTransferRequest) {
            requireLauncherClipTransfer(request)
            val source = trackBank.getItemAt(request.sourceTrackIndex)
                .clipLauncherSlotBank()
                .getItemAt(request.sourceSceneIndex)
            val destination = trackBank.getItemAt(request.destinationTrackIndex)
                .clipLauncherSlotBank()
                .getItemAt(request.destinationSceneIndex)
            destination.replaceInsertionPoint().moveSlotsOrScenes(source)
        }

        override fun deleteLauncherClip(request: LauncherClipDeleteRequest) {
            synchronized(projectStateLock) {
                requireTrackAddress(request.trackIndex, request.expectedChannelId)
                requireSceneAddress(request.sceneIndex, request.expectedSceneName)
                val pattern = observedProjectTracks[request.trackIndex].patterns[request.sceneIndex]
                check(pattern.hasContent) {
                    "Launcher slot ${request.trackIndex}:${request.sceneIndex} no longer has a clip"
                }
                check(pattern.name == request.expectedClipName) {
                    "Launcher clip ${request.trackIndex}:${request.sceneIndex} name mismatch: expected " +
                        "'${request.expectedClipName}' but found '${pattern.name}'"
                }
            }
            trackBank.getItemAt(request.trackIndex)
                .clipLauncherSlotBank()
                .getItemAt(request.sceneIndex)
                .deleteObject()
        }

        override fun setLauncherClipColor(request: LauncherClipColorUpdateRequest): String {
            val acceptedChannelId = synchronized(projectStateLock) {
                val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
                requireSceneAddress(request.sceneIndex, request.expectedSceneName)
                val pattern = observedProjectTracks[request.trackIndex].patterns[request.sceneIndex]
                check(pattern.hasContent) {
                    "Launcher slot ${request.trackIndex}:${request.sceneIndex} no longer has a clip"
                }
                check(pattern.name == request.expectedClipName) {
                    "Launcher clip ${request.trackIndex}:${request.sceneIndex} name mismatch: expected " +
                        "'${request.expectedClipName}' but found '${pattern.name}'"
                }
                channelId
            }
            trackBank.getItemAt(request.trackIndex)
                .clipLauncherSlotBank()
                .getItemAt(request.sceneIndex)
                .color()
                .set(request.red, request.green, request.blue)
            updateProjectState {
                observedProjectTracks[request.trackIndex].patterns[request.sceneIndex].apply {
                    colorRed = request.red
                    colorGreen = request.green
                    colorBlue = request.blue
                }
            }
            return acceptedChannelId
        }

        override fun stopLauncher(request: LauncherStopRequest) {
            if (request.alternativeSettings) sceneBank.stopAlt() else sceneBank.stop()
        }

        override fun returnAllToArrangement() {
            transport.returnToArrangement()
        }

        override fun returnTrackToArrangement(request: TrackAddressRequest): String {
            val acceptedChannelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
            trackBank.getItemAt(request.trackIndex).returnToArrangement()
            return acceptedChannelId
        }
    }

    private fun currentApplicationActionsSnapshot(application: Application): ApplicationActionsSnapshot {
        val actions = application.actions.map(::applicationActionSnapshot)
        return ApplicationActionsSnapshot(
            ready = true,
            totalActionCount = actions.size,
            actions = actions,
        )
    }

    private fun applicationActionSnapshot(action: com.bitwig.extension.controller.api.Action): ApplicationActionSnapshot {
        val category = action.category
        return ApplicationActionSnapshot(
            id = action.id,
            name = action.name,
            categoryId = category.id,
            categoryName = category.name,
            menuItemText = action.menuItemText,
        )
    }

    private fun requireTrackAddress(trackIndex: Int, expectedChannelId: String): String =
        synchronized(projectStateLock) {
            val state = observedProjectTracks[trackIndex]
            check(state.exists) { "Track $trackIndex is no longer available" }
            check(state.channelId.isNotBlank()) { "Track $trackIndex channel identity is not ready yet" }
            check(state.channelId == expectedChannelId) {
                "Track $trackIndex channelId mismatch: expected $expectedChannelId but found ${state.channelId}"
            }
            state.channelId
        }

    private fun requireSceneAddress(sceneIndex: Int, expectedName: String) {
        synchronized(projectStateLock) {
            val state = observedProjectScenes[sceneIndex]
            check(state.exists) { "Scene $sceneIndex is no longer available" }
            check(state.name == expectedName) {
                "Scene $sceneIndex name mismatch: expected '$expectedName' but found '${state.name}'"
            }
        }
    }

    private fun requireSceneBatchTransfer(request: SceneBatchTransferRequest) {
        synchronized(projectStateLock) {
            check(projectName == request.expectedProjectName) {
                "Project name mismatch: expected '${request.expectedProjectName}' but found '$projectName'"
            }
            check(totalProjectSceneCount == request.expectedTotalSceneCount) {
                "Scene count mismatch: expected ${request.expectedTotalSceneCount} but found " +
                    totalProjectSceneCount
            }
            check(projectSceneScrollPosition == 0) { "Scene bank must remain at position 0" }
            check(request.expectedSceneOrder.size == totalProjectSceneCount) {
                "Expected Scene order no longer covers the complete project"
            }
            request.expectedSceneOrder.forEachIndexed { index, item ->
                check(item.sceneIndex == index) { "Expected Scene order index $index changed" }
                requireSceneBatchItem(item)
            }
            request.sources.forEach(::requireSceneBatchItem)
            requireSceneBatchItem(request.destination)
        }
    }

    private fun requireSceneBatchItem(request: SceneBatchItemRequest) {
        val state = observedProjectScenes[request.sceneIndex]
        check(state.exists) { "Scene ${request.sceneIndex} is no longer available" }
        check(state.position == request.sceneIndex) {
            "Scene ${request.sceneIndex} position changed to ${state.position}"
        }
        check(state.name == request.expectedName) {
            "Scene ${request.sceneIndex} name mismatch: expected '${request.expectedName}' but found " +
                "'${state.name}'"
        }
        check(state.clipCount == request.expectedClipCount) {
            "Scene ${request.sceneIndex} clipCount mismatch: expected ${request.expectedClipCount} but found " +
                state.clipCount
        }
        check(
            state.colorRed == request.expectedColorRed &&
                state.colorGreen == request.expectedColorGreen &&
                state.colorBlue == request.expectedColorBlue,
        ) { "Scene ${request.sceneIndex} color changed" }
    }

    private fun requireLauncherSlotTarget(request: LauncherSlotTargetRequest): String =
        synchronized(projectStateLock) {
            val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
            requireSceneAddress(request.sceneIndex, request.expectedSceneName)
            val pattern = observedProjectTracks[request.trackIndex].patterns[request.sceneIndex]
            check(pattern.hasContent == request.expectedHasContent) {
                "Launcher slot ${request.trackIndex}:${request.sceneIndex} content state mismatch: expected " +
                    "${request.expectedHasContent} but found ${pattern.hasContent}"
            }
            request.expectedClipName?.let { expectedName ->
                check(pattern.name == expectedName) {
                    "Launcher clip ${request.trackIndex}:${request.sceneIndex} name mismatch: expected " +
                        "'$expectedName' but found '${pattern.name}'"
                }
            }
            channelId
        }

    private fun requireCueMarkerAddress(request: CueMarkerAddressRequest) {
        synchronized(projectStateLock) {
            val state = observedCueMarkers[request.markerIndex]
            check(state.exists) { "Cue marker ${request.markerIndex} is no longer available" }
            check(state.name == request.expectedName) {
                "Cue marker ${request.markerIndex} name mismatch: expected '${request.expectedName}' " +
                    "but found '${state.name}'"
            }
            check(kotlin.math.abs(state.positionBeats - request.expectedPositionBeats) <= CUE_MARKER_POSITION_TOLERANCE) {
                "Cue marker ${request.markerIndex} position mismatch: expected " +
                    "${request.expectedPositionBeats} but found ${state.positionBeats}"
            }
        }
    }

    private fun requireNestedChannelAddress(request: DeviceNestedChannelAddressRequest): String =
        synchronized(projectStateLock) {
            val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
            val track = observedProjectTracks[request.trackIndex]
            val device = track.devices[request.deviceIndex]
            requireFocusedDevice(
                track,
                device,
                request.deviceIndex,
                request.expectedDeviceName,
                request.expectedPresetName,
            )
            val channel = nestedChannelState(request)
            check(channel.exists) {
                "Nested channel ${request.nestedChannelBankIndex} is no longer available"
            }
            check(channel.channelId == request.expectedNestedChannelId) {
                "Nested channel ${request.nestedChannelBankIndex} ID mismatch: expected " +
                    "'${request.expectedNestedChannelId}' but found '${channel.channelId}'"
            }
            check(channel.name == request.expectedNestedChannelName) {
                "Nested channel ${request.nestedChannelBankIndex} name mismatch: expected " +
                    "'${request.expectedNestedChannelName}' but found '${channel.name}'"
            }
            channelId
        }

    private fun requireNestedDeviceAddress(request: DeviceNestedDeviceAddressRequest): String =
        synchronized(projectStateLock) {
            val channelId = requireNestedChannelAddress(request.channel)
            val device = nestedChannelState(request.channel).devices[request.nestedDeviceBankIndex]
            check(device.exists) {
                "Nested device ${request.nestedDeviceBankIndex} is no longer available"
            }
            check(device.name == request.expectedNestedDeviceName) {
                "Nested device ${request.nestedDeviceBankIndex} name mismatch: expected " +
                    "'${request.expectedNestedDeviceName}' but found '${device.name}'"
            }
            check(device.presetName == request.expectedNestedPresetName) {
                "Nested device ${request.nestedDeviceBankIndex} preset mismatch: expected " +
                    "'${request.expectedNestedPresetName}' but found '${device.presetName}'"
            }
            channelId
        }

    private fun requireNestedParameterAddress(request: NestedDeviceParameterAddressRequest): String =
        when (request.target) {
            PopupBrowserTarget.TRACK -> requireNestedDeviceAddress(request.asTrackNestedDeviceAddress())
            PopupBrowserTarget.MASTER -> requireMasterNestedDeviceAddress(request.asMasterNestedDeviceAddress())
        }

    private fun requireFocusedNestedParameterDevice(
        request: NestedDeviceParameterAddressRequest,
    ): MutableProjectDevice {
        val focus = nestedParameterFocusState(request)
        check(focus.addressMatches(request)) {
            "Nested device parameter cursor is not focused on the guarded nested device"
        }
        check(!focus.focusRequestPending) {
            "Nested device parameter cursor focus request is still pending"
        }
        val device = when (request.target) {
            PopupBrowserTarget.TRACK ->
                nestedChannelState(request.asTrackNestedDeviceAddress().channel)
                    .devices[request.nestedDeviceBankIndex]
            PopupBrowserTarget.MASTER ->
                masterNestedChannelState(request.asMasterNestedDeviceAddress().channel)
                    .devices[request.nestedDeviceBankIndex]
        }
        check(focus.cursorDeviceExists && focus.cursorDevicePosition == device.position) {
            "Nested device parameter cursor has not finished focusing device ${request.nestedDeviceBankIndex}"
        }
        check(focus.cursorDeviceName == device.name) {
            "Nested device parameter cursor name mismatch: expected '${device.name}' but found " +
                "'${focus.cursorDeviceName}'"
        }
        check(focus.cursorDevicePresetName == device.presetName) {
            "Nested device parameter cursor preset mismatch: expected '${device.presetName}' but found " +
                "'${focus.cursorDevicePresetName}'"
        }
        return device
    }

    private fun nestedParameterFocusState(
        request: NestedDeviceParameterAddressRequest,
    ): MutableNestedDeviceParameterFocus = when (request.target) {
        PopupBrowserTarget.TRACK -> observedProjectTracks[checkNotNull(request.trackIndex)]
            .parameterFocus
            .nestedDeviceParameterFocus
        PopupBrowserTarget.MASTER -> observedMasterTrack.parameterFocus.nestedDeviceParameterFocus
    }

    private fun nestedParameterControls(request: NestedDeviceParameterAddressRequest): ProjectDeviceControls =
        when (request.target) {
            PopupBrowserTarget.TRACK -> ensureNestedDeviceObservers(checkNotNull(request.trackIndex))
            PopupBrowserTarget.MASTER -> ensureMasterNestedDeviceObservers()
        }

    private fun nestedParameterDeviceBank(request: NestedDeviceParameterAddressRequest): DeviceBank =
        when (request.target) {
            PopupBrowserTarget.TRACK -> nestedChannelControls(request.asTrackNestedDeviceAddress().channel).second
            PopupBrowserTarget.MASTER ->
                masterNestedChannelControls(request.asMasterNestedDeviceAddress().channel).second
        }

    private fun nestedParameterDeviceState(
        request: NestedDeviceParameterAddressRequest,
    ): MutableProjectDevice = when (request.target) {
        PopupBrowserTarget.TRACK ->
            nestedChannelState(request.asTrackNestedDeviceAddress().channel)
                .devices[request.nestedDeviceBankIndex]
        PopupBrowserTarget.MASTER ->
            masterNestedChannelState(request.asMasterNestedDeviceAddress().channel)
                .devices[request.nestedDeviceBankIndex]
    }

    private fun requireNestedTransferDestination(request: NestedDeviceCrossChainTransferRequest): String =
        when (request.source.target) {
            PopupBrowserTarget.TRACK -> requireNestedChannelAddress(request.asTrackDestinationAddress())
            PopupBrowserTarget.MASTER -> requireMasterNestedChannelAddress(request.asMasterDestinationAddress())
        }

    private fun nestedTransferDestinationInsertionPoint(request: NestedDeviceCrossChainTransferRequest) =
        nestedTransferDestinationChannel(request).let { channel ->
            when (request.location) {
                DeviceInsertionLocation.START -> channel.startOfDeviceChainInsertionPoint()
                DeviceInsertionLocation.END -> channel.endOfDeviceChainInsertionPoint()
            }
        }

    private fun nestedTransferDestinationChannel(request: NestedDeviceCrossChainTransferRequest): Channel =
        when (request.source.target) {
            PopupBrowserTarget.TRACK -> nestedChannelControls(request.asTrackDestinationAddress()).first
            PopupBrowserTarget.MASTER -> masterNestedChannelControls(request.asMasterDestinationAddress()).first
        }

    private fun requireTopLevelDeviceChain(request: TopLevelDeviceChainAddressRequest): String =
        when (request.target) {
            PopupBrowserTarget.TRACK -> requireTrackAddress(
                checkNotNull(request.trackIndex) { "trackIndex is required for a track device chain" },
                request.expectedChannelId,
            )
            PopupBrowserTarget.MASTER -> requireMasterChannel(request.expectedChannelId)
        }

    private fun requireTopLevelDeviceAddress(request: TopLevelDeviceAddressRequest): String =
        when (request.chain.target) {
            PopupBrowserTarget.TRACK -> requireDeviceAddress(
                DeviceAddressRequest(
                    checkNotNull(request.chain.trackIndex) {
                        "trackIndex is required for a track device address"
                    },
                    request.chain.expectedChannelId,
                    request.deviceIndex,
                    request.expectedDeviceName,
                    request.expectedPresetName,
                ),
            )
            PopupBrowserTarget.MASTER -> requireMasterDeviceAddress(
                MasterDeviceAddressRequest(
                    request.chain.expectedChannelId,
                    request.deviceIndex,
                    request.expectedDeviceName,
                    request.expectedPresetName,
                ),
            )
        }

    private fun requireTopLevelDeviceIdentity(
        chain: TopLevelDeviceChainAddressRequest,
        request: TopLevelDeviceIdentityRequest,
    ): String = synchronized(projectStateLock) {
        val channelId = requireTopLevelDeviceChain(chain)
        val device = when (chain.target) {
            PopupBrowserTarget.TRACK -> observedProjectTracks[checkNotNull(chain.trackIndex)]
                .devices[request.deviceIndex]
            PopupBrowserTarget.MASTER -> observedMasterTrack.devices[request.deviceIndex]
        }
        check(device.exists) { "Device ${request.deviceIndex} is no longer available" }
        check(device.name == request.expectedDeviceName) {
            "Device ${request.deviceIndex} name mismatch: expected '${request.expectedDeviceName}' " +
                "but found '${device.name}'"
        }
        check(device.presetName == request.expectedPresetName) {
            "Device ${request.deviceIndex} preset mismatch: expected '${request.expectedPresetName}' " +
                "but found '${device.presetName}'"
        }
        check(device.deviceType == request.expectedDeviceType) {
            "Device ${request.deviceIndex} type mismatch: expected '${request.expectedDeviceType}' " +
                "but found '${device.deviceType}'"
        }
        channelId
    }

    private fun topLevelDevice(request: TopLevelDeviceAddressRequest) =
        when (request.chain.target) {
            PopupBrowserTarget.TRACK -> {
                val trackIndex = checkNotNull(request.chain.trackIndex)
                checkNotNull(projectDeviceControls[trackIndex]) {
                    "Device controls for track $trackIndex are unavailable"
                }.deviceBank.getItemAt(request.deviceIndex)
            }
            PopupBrowserTarget.MASTER -> checkNotNull(masterDeviceControls) {
                "Master device controls are unavailable"
            }.deviceBank.getItemAt(request.deviceIndex)
        }

    private fun topLevelDevice(chain: TopLevelDeviceChainAddressRequest, deviceIndex: Int) =
        when (chain.target) {
            PopupBrowserTarget.TRACK -> {
                val trackIndex = checkNotNull(chain.trackIndex)
                checkNotNull(projectDeviceControls[trackIndex]) {
                    "Device controls for track $trackIndex are unavailable"
                }.deviceBank.getItemAt(deviceIndex)
            }
            PopupBrowserTarget.MASTER -> checkNotNull(masterDeviceControls) {
                "Master device controls are unavailable"
            }.deviceBank.getItemAt(deviceIndex)
        }

    private fun topLevelDeviceControls(request: TopLevelDeviceAddressRequest): ProjectDeviceControls =
        when (request.chain.target) {
            PopupBrowserTarget.TRACK -> checkNotNull(
                projectDeviceControls[checkNotNull(request.chain.trackIndex)],
            ) { "Track device controls are unavailable" }
            PopupBrowserTarget.MASTER -> checkNotNull(masterDeviceControls) {
                "Master device controls are unavailable"
            }
        }

    private fun topLevelDeviceParameterFocusState(
        request: TopLevelDeviceAddressRequest,
    ): MutableDeviceParameterFocus = when (request.chain.target) {
        PopupBrowserTarget.TRACK ->
            observedProjectTracks[checkNotNull(request.chain.trackIndex)].parameterFocus
        PopupBrowserTarget.MASTER -> observedMasterTrack.parameterFocus
    }

    private fun requireFocusedTopLevelDeviceChainSelector(
        request: TopLevelDeviceAddressRequest,
    ): MutableDeviceChainSelector {
        when (request.chain.target) {
            PopupBrowserTarget.TRACK -> {
                val trackIndex = checkNotNull(request.chain.trackIndex)
                val track = observedProjectTracks[trackIndex]
                requireFocusedDevice(
                    track,
                    track.devices[request.deviceIndex],
                    request.deviceIndex,
                    request.expectedDeviceName,
                    request.expectedPresetName,
                )
            }
            PopupBrowserTarget.MASTER -> requireFocusedMasterDevice(
                MasterDeviceAddressRequest(
                    request.chain.expectedChannelId,
                    request.deviceIndex,
                    request.expectedDeviceName,
                    request.expectedPresetName,
                ),
            )
        }
        return topLevelDeviceParameterFocusState(request).chainSelector
    }

    private fun requireActiveChainUpdate(
        state: MutableDeviceChainSelector,
        expectedChainCount: Int,
        expectedActiveChainIndex: Int,
        activeChainIndex: Int,
    ) {
        check(state.exists) { "Focused device does not expose a chain selector" }
        check(state.chainCount == expectedChainCount) {
            "Chain count mismatch: expected $expectedChainCount but found ${state.chainCount}"
        }
        check(state.activeChainIndex == expectedActiveChainIndex) {
            "Active chain index mismatch: expected $expectedActiveChainIndex but found " +
                state.activeChainIndex
        }
        check(activeChainIndex in 0 until state.chainCount) {
            "activeChainIndex $activeChainIndex is outside current chain count ${state.chainCount}"
        }
    }

    private fun topLevelDeviceChainInsertionPoint(
        request: TopLevelDeviceChainAddressRequest,
        location: DeviceInsertionLocation,
        trackBank: TrackBank,
        masterTrack: MasterTrack,
    ) = when (request.target) {
        PopupBrowserTarget.TRACK -> trackBank.getItemAt(checkNotNull(request.trackIndex)).let { track ->
            when (location) {
                DeviceInsertionLocation.START -> track.startOfDeviceChainInsertionPoint()
                DeviceInsertionLocation.END -> track.endOfDeviceChainInsertionPoint()
            }
        }
        PopupBrowserTarget.MASTER -> when (location) {
            DeviceInsertionLocation.START -> masterTrack.startOfDeviceChainInsertionPoint()
            DeviceInsertionLocation.END -> masterTrack.endOfDeviceChainInsertionPoint()
        }
    }

    private fun NestedDeviceCrossChainTransferRequest.asTrackDestinationAddress():
        DeviceNestedChannelAddressRequest {
        val sourceTrackIndex = checkNotNull(source.trackIndex) {
            "trackIndex is required for track nested device transfer"
        }
        return DeviceNestedChannelAddressRequest(
            sourceTrackIndex,
            source.expectedChannelId,
            source.parentDeviceIndex,
            source.expectedParentDeviceName,
            source.expectedParentPresetName,
            destinationKind,
            destinationNestedChannelBankIndex,
            expectedDestinationNestedChannelId,
            expectedDestinationNestedChannelName,
        )
    }

    private fun NestedDeviceCrossChainTransferRequest.asMasterDestinationAddress():
        MasterDeviceNestedChannelAddressRequest = MasterDeviceNestedChannelAddressRequest(
        MasterDeviceAddressRequest(
            source.expectedChannelId,
            source.parentDeviceIndex,
            source.expectedParentDeviceName,
            source.expectedParentPresetName,
        ),
        destinationKind,
        destinationNestedChannelBankIndex,
        expectedDestinationNestedChannelId,
        expectedDestinationNestedChannelName,
    )

    private fun NestedDeviceParameterAddressRequest.asTrackNestedDeviceAddress(): DeviceNestedDeviceAddressRequest {
        val track = checkNotNull(trackIndex) { "trackIndex is required for track nested device parameters" }
        return DeviceNestedDeviceAddressRequest(
            DeviceNestedChannelAddressRequest(
                track,
                expectedChannelId,
                parentDeviceIndex,
                expectedParentDeviceName,
                expectedParentPresetName,
                kind,
                nestedChannelBankIndex,
                expectedNestedChannelId,
                expectedNestedChannelName,
            ),
            nestedDeviceBankIndex,
            expectedNestedDeviceName,
            expectedNestedPresetName,
        )
    }

    private fun NestedDeviceParameterAddressRequest.asMasterNestedDeviceAddress():
        MasterDeviceNestedDeviceAddressRequest = MasterDeviceNestedDeviceAddressRequest(
        MasterDeviceNestedChannelAddressRequest(
            MasterDeviceAddressRequest(
                expectedChannelId,
                parentDeviceIndex,
                expectedParentDeviceName,
                expectedParentPresetName,
            ),
            kind,
            nestedChannelBankIndex,
            expectedNestedChannelId,
            expectedNestedChannelName,
        ),
        nestedDeviceBankIndex,
        expectedNestedDeviceName,
        expectedNestedPresetName,
    )

    private fun nestedChannelState(request: DeviceNestedChannelAddressRequest): MutableNestedChannel {
        val focus = observedProjectTracks[request.trackIndex].parameterFocus
        return when (request.kind) {
            DeviceNestedBankKind.LAYERS -> focus.layers
            DeviceNestedBankKind.DRUM_PADS -> focus.drumPads
        }.channels[request.nestedChannelBankIndex]
    }

    private fun nestedChannelControls(request: DeviceNestedChannelAddressRequest): Pair<Channel, DeviceBank> {
        val controls = ensureNestedDeviceObservers(request.trackIndex)
        return when (request.kind) {
            DeviceNestedBankKind.LAYERS -> checkNotNull(controls.layerBank)
                .getItemAt(request.nestedChannelBankIndex) to
                controls.layerDeviceBanks[request.nestedChannelBankIndex]
            DeviceNestedBankKind.DRUM_PADS -> checkNotNull(controls.drumPadBank)
                .getItemAt(request.nestedChannelBankIndex) to
                controls.drumPadDeviceBanks[request.nestedChannelBankIndex]
        }
    }

    private fun requireDeviceAddress(request: DeviceAddressRequest): String =
        synchronized(projectStateLock) {
            val channelId = requireTrackAddress(request.trackIndex, request.expectedChannelId)
            val device = observedProjectTracks[request.trackIndex].devices[request.deviceIndex]
            check(device.exists) {
                "Device ${request.trackIndex}:${request.deviceIndex} is no longer available"
            }
            check(device.name == request.expectedDeviceName) {
                "Device ${request.trackIndex}:${request.deviceIndex} name mismatch: expected " +
                    "'${request.expectedDeviceName}' but found '${device.name}'"
            }
            check(device.presetName == request.expectedPresetName) {
                "Device ${request.trackIndex}:${request.deviceIndex} preset mismatch: expected " +
                    "'${request.expectedPresetName}' but found '${device.presetName}'"
            }
            channelId
        }

    private fun requireMasterChannel(expectedChannelId: String): String = synchronized(projectStateLock) {
        check(observedMasterTrack.exists && observedMasterTrack.channelId.isNotBlank()) {
            "Master track is not ready"
        }
        check(observedMasterTrack.channelId == expectedChannelId) {
            "Master channelId mismatch: expected $expectedChannelId but found ${observedMasterTrack.channelId}"
        }
        observedMasterTrack.channelId
    }

    private fun requireMasterDeviceAddress(request: MasterDeviceAddressRequest): String =
        synchronized(projectStateLock) {
            val channelId = requireMasterChannel(request.expectedMasterChannelId)
            val device = observedMasterTrack.devices[request.deviceIndex]
            check(device.exists) { "Master device ${request.deviceIndex} is no longer available" }
            check(device.name == request.expectedDeviceName) {
                "Master device ${request.deviceIndex} name mismatch: expected '${request.expectedDeviceName}' " +
                    "but found '${device.name}'"
            }
            check(device.presetName == request.expectedPresetName) {
                "Master device ${request.deviceIndex} preset mismatch: expected '${request.expectedPresetName}' " +
                    "but found '${device.presetName}'"
            }
            channelId
        }

    private fun requireFocusedMasterDevice(request: MasterDeviceAddressRequest) {
        val device = observedMasterTrack.devices[request.deviceIndex]
        val focus = observedMasterTrack.parameterFocus
        check(focus.requestedDeviceIndex == request.deviceIndex) {
            "Master device parameter cursor is not focused on device ${request.deviceIndex}"
        }
        check(focus.cursorDeviceExists && focus.cursorDevicePosition == device.position) {
            "Master device parameter cursor has not finished focusing device ${request.deviceIndex}"
        }
        check(focus.cursorDeviceName == device.name) {
            "Master device parameter cursor name mismatch: expected '${device.name}' but found " +
                "'${focus.cursorDeviceName}'"
        }
        check(focus.cursorDevicePresetName == request.expectedPresetName) {
            "Master device parameter cursor preset mismatch: expected '${request.expectedPresetName}' but found " +
                "'${focus.cursorDevicePresetName}'"
        }
    }

    private fun requireMasterNestedChannelAddress(request: MasterDeviceNestedChannelAddressRequest): String =
        synchronized(projectStateLock) {
            val channelId = requireMasterDeviceAddress(request.target)
            requireFocusedMasterDevice(request.target)
            val channel = masterNestedChannelState(request)
            check(channel.exists) {
                "Master nested channel ${request.nestedChannelBankIndex} is no longer available"
            }
            check(channel.channelId == request.expectedNestedChannelId) {
                "Master nested channel ${request.nestedChannelBankIndex} ID mismatch: expected " +
                    "'${request.expectedNestedChannelId}' but found '${channel.channelId}'"
            }
            check(channel.name == request.expectedNestedChannelName) {
                "Master nested channel ${request.nestedChannelBankIndex} name mismatch: expected " +
                    "'${request.expectedNestedChannelName}' but found '${channel.name}'"
            }
            channelId
        }

    private fun requireMasterNestedDeviceAddress(request: MasterDeviceNestedDeviceAddressRequest): String =
        synchronized(projectStateLock) {
            val channelId = requireMasterNestedChannelAddress(request.channel)
            val device = masterNestedChannelState(request.channel).devices[request.nestedDeviceBankIndex]
            check(device.exists) {
                "Master nested device ${request.nestedDeviceBankIndex} is no longer available"
            }
            check(device.name == request.expectedNestedDeviceName) {
                "Master nested device ${request.nestedDeviceBankIndex} name mismatch: expected " +
                    "'${request.expectedNestedDeviceName}' but found '${device.name}'"
            }
            check(device.presetName == request.expectedNestedPresetName) {
                "Master nested device ${request.nestedDeviceBankIndex} preset mismatch: expected " +
                    "'${request.expectedNestedPresetName}' but found '${device.presetName}'"
            }
            channelId
        }

    private fun masterNestedChannelState(request: MasterDeviceNestedChannelAddressRequest): MutableNestedChannel =
        when (request.kind) {
            DeviceNestedBankKind.LAYERS -> observedMasterTrack.parameterFocus.layers
            DeviceNestedBankKind.DRUM_PADS -> observedMasterTrack.parameterFocus.drumPads
        }.channels[request.nestedChannelBankIndex]

    private fun masterNestedChannelControls(
        request: MasterDeviceNestedChannelAddressRequest,
    ): Pair<Channel, DeviceBank> {
        val controls = ensureMasterNestedDeviceObservers()
        return when (request.kind) {
            DeviceNestedBankKind.LAYERS -> checkNotNull(controls.layerBank)
                .getItemAt(request.nestedChannelBankIndex) to
                controls.layerDeviceBanks[request.nestedChannelBankIndex]
            DeviceNestedBankKind.DRUM_PADS -> checkNotNull(controls.drumPadBank)
                .getItemAt(request.nestedChannelBankIndex) to
                controls.drumPadDeviceBanks[request.nestedChannelBankIndex]
        }
    }

    private fun requireFocusedDevice(
        track: MutableProjectTrack,
        device: MutableProjectDevice,
        deviceIndex: Int,
        expectedDeviceName: String,
        expectedPresetName: String,
    ) {
        check(device.exists) { "Device ${track.index}:$deviceIndex is no longer available" }
        check(device.name == expectedDeviceName) {
            "Device ${track.index}:$deviceIndex name mismatch: expected '$expectedDeviceName' but found " +
                "'${device.name}'"
        }
        check(device.presetName == expectedPresetName) {
            "Device ${track.index}:$deviceIndex preset mismatch: expected '$expectedPresetName' but found " +
                "'${device.presetName}'"
        }
        val focus = track.parameterFocus
        check(focus.requestedDeviceIndex == deviceIndex) {
            "Device parameter cursor is not focused on device $deviceIndex"
        }
        check(focus.cursorDeviceExists && focus.cursorDevicePosition == device.position) {
            "Device parameter cursor has not finished focusing device $deviceIndex"
        }
        check(focus.cursorDeviceName == device.name) {
            "Device parameter cursor name mismatch: expected '${device.name}' but found '${focus.cursorDeviceName}'"
        }
        check(focus.cursorDevicePresetName == expectedPresetName) {
            "Device parameter cursor preset mismatch: expected '$expectedPresetName' but found " +
                "'${focus.cursorDevicePresetName}'"
        }
    }

    private fun requirePopupBrowserContext(context: PopupBrowserContextGuard): String =
        synchronized(projectStateLock) {
            val channelId = when (context.target) {
                PopupBrowserTarget.TRACK ->
                    requireTrackAddress(checkNotNull(context.trackIndex), context.expectedChannelId)
                PopupBrowserTarget.MASTER -> requireMasterChannel(context.expectedChannelId)
            }
            check(popupBrowserState.exists && !popupBrowserState.openRequestPending) {
                "Popup browser is not ready"
            }
            val actual = checkNotNull(popupBrowserState.context) {
                "Popup browser was not opened by AI Bridge"
            }
            check(
                actual.operation == context.operation.name.lowercase() &&
                    actual.target == context.target.name.lowercase() &&
                    actual.trackIndex == context.trackIndex &&
                    actual.channelId == channelId &&
                    actual.deviceIndex == context.deviceIndex &&
                    actual.deviceName == context.expectedDeviceName &&
                    actual.presetName == context.expectedPresetName &&
                    actual.sceneIndex == context.sceneIndex &&
                    actual.sceneName == context.expectedSceneName &&
                    actual.expectedHasContent == context.expectedHasContent
            ) {
                "Popup browser context no longer matches the guarded request"
            }
            if (context.operation == PopupBrowserOperation.REPLACE) {
                when (context.target) {
                    PopupBrowserTarget.TRACK -> requireDeviceAddress(
                        DeviceAddressRequest(
                            checkNotNull(context.trackIndex),
                            context.expectedChannelId,
                            checkNotNull(context.deviceIndex),
                            checkNotNull(context.expectedDeviceName),
                            checkNotNull(context.expectedPresetName),
                        ),
                    )
                    PopupBrowserTarget.MASTER -> requireMasterDeviceAddress(
                        MasterDeviceAddressRequest(
                            context.expectedChannelId,
                            checkNotNull(context.deviceIndex),
                            checkNotNull(context.expectedDeviceName),
                            checkNotNull(context.expectedPresetName),
                        ),
                    )
                }
            }
            if (context.operation == PopupBrowserOperation.INSERT_CLIP) {
                check(context.target == PopupBrowserTarget.TRACK) {
                    "insert_clip is only valid for a normal track"
                }
                val trackIndex = checkNotNull(context.trackIndex)
                val sceneIndex = checkNotNull(context.sceneIndex)
                requireSceneAddress(sceneIndex, checkNotNull(context.expectedSceneName))
                val hasContent = observedProjectTracks[trackIndex].patterns[sceneIndex].hasContent
                check(hasContent == context.expectedHasContent) {
                    "Launcher slot $trackIndex:$sceneIndex content state changed"
                }
                check(!hasContent) { "Launcher slot $trackIndex:$sceneIndex must remain empty before commit" }
            }
            channelId
        }

    private fun requireLauncherClipTransfer(request: LauncherClipTransferRequest) {
        synchronized(projectStateLock) {
            requireTrackAddress(request.sourceTrackIndex, request.expectedSourceChannelId)
            requireTrackAddress(request.destinationTrackIndex, request.expectedDestinationChannelId)
            requireSceneAddress(request.sourceSceneIndex, request.expectedSourceSceneName)
            requireSceneAddress(request.destinationSceneIndex, request.expectedDestinationSceneName)
            val source = observedProjectTracks[request.sourceTrackIndex].patterns[request.sourceSceneIndex]
            check(source.hasContent) {
                "Source Launcher slot ${request.sourceTrackIndex}:${request.sourceSceneIndex} has no clip"
            }
            check(source.name == request.expectedSourceClipName) {
                "Source Launcher clip name mismatch: expected '${request.expectedSourceClipName}' but found " +
                    "'${source.name}'"
            }
            val destination = observedProjectTracks[request.destinationTrackIndex]
                .patterns[request.destinationSceneIndex]
            check(!destination.hasContent) {
                "Destination Launcher slot ${request.destinationTrackIndex}:${request.destinationSceneIndex} " +
                    "is not empty"
            }
        }
    }

    private fun enqueueResponse(connection: RemoteConnection, payload: ByteArray) {
        pendingResponses.addLast(PendingResponse(connection, payload))
        controllerHost.requestFlush()
    }

    private fun reportBoundPortWhenReady(socket: RemoteSocket, attemptsRemaining: Int) {
        val port = socket.port
        if (port > 0) {
            boundPort = port
            reportListeningPort(port)
        } else if (attemptsRemaining > 0) {
            controllerHost.scheduleTask(
                { reportBoundPortWhenReady(socket, attemptsRemaining - 1) },
                PORT_POLL_DELAY_MS,
            )
        } else {
            boundPort = DEFAULT_PORT
            controllerHost.println("AI Bridge getPort() unavailable; using requested TCP port $DEFAULT_PORT")
            reportListeningPort(DEFAULT_PORT)
        }
    }

    private fun reportListeningPort(port: Int) {
        controllerHost.println("AI Bridge listening on TCP port $port")
        controllerHost.showPopupNotification("AI Bridge TCP: $port")
    }

    private fun sendProtocolError(connection: RemoteConnection, error: Throwable) {
        val errorType = error.javaClass.simpleName
        val response = """{"id":null,"ok":false,"error":{"code":"bridge_error","message":"$errorType"}}""" + "\n"
        enqueueResponse(connection, response.toByteArray(StandardCharsets.UTF_8))
    }

    private fun reportError(context: String, error: Throwable) {
        val detail = "$context ${error.javaClass.simpleName}: ${error.message ?: "unknown error"}"
        controllerHost.errorln("AI Bridge $detail")
        controllerHost.showPopupNotification("AI Bridge $detail")
    }

    @Suppress("DEPRECATION")
    private fun observeTransport(transport: Transport, application: Application) {
        transport.isPlaying().addValueObserver { playing ->
            if (playing) suppressStoppedPositionObserverUntilNanos = 0L
            updateTransport { copy(playing = playing) }
        }
        transport.isArrangerRecordEnabled().addValueObserver { recording ->
            updateTransport { copy(recording = recording) }
        }
        val tempoValue = transport.tempo().value()
        tempoValue.addValueObserver {
            updateTransport { copy(tempo = tempoValue.getRaw()) }
        }
        transport.getPosition().addValueObserver { position ->
            val shouldAcceptPosition =
                transportSnapshot.playing || System.nanoTime() >= suppressStoppedPositionObserverUntilNanos
            if (shouldAcceptPosition) updateTransport { copy(positionBeats = position) }
        }
        transport.playPositionInSeconds().addValueObserver { positionSeconds ->
            updateTransport { copy(positionSeconds = positionSeconds) }
        }
        transport.isArrangerOverdubEnabled().addValueObserver { value ->
            updateTransport { copy(arrangerOverdubEnabled = value) }
        }
        transport.isClipLauncherOverdubEnabled().addValueObserver { value ->
            updateTransport { copy(launcherOverdubEnabled = value) }
        }
        transport.automationWriteMode().addValueObserver { value ->
            updateTransport { copy(automationWriteMode = value) }
        }
        transport.isArrangerAutomationWriteEnabled().addValueObserver { value ->
            updateTransport { copy(arrangerAutomationWriteEnabled = value) }
        }
        transport.isClipLauncherAutomationWriteEnabled().addValueObserver { value ->
            updateTransport { copy(launcherAutomationWriteEnabled = value) }
        }
        transport.isAutomationOverrideActive().addValueObserver { value ->
            updateTransport { copy(automationOverrideActive = value) }
        }
        application.hasActiveEngine().addValueObserver { value ->
            updateTransport { copy(audioEngineActive = value) }
        }
        application.recordQuantizationGrid().addValueObserver { value ->
            updateTransport { copy(recordQuantizationGrid = value) }
        }
        application.recordQuantizeNoteLength().addValueObserver { value ->
            updateTransport { copy(recordQuantizeNoteLength = value) }
        }
        transport.isArrangerLoopEnabled().addValueObserver { value ->
            updateTransport { copy(loopEnabled = value) }
        }
        transport.arrangerLoopStart().addValueObserver { value ->
            updateTransport { copy(loopStartBeats = value) }
        }
        transport.arrangerLoopDuration().addValueObserver { value ->
            updateTransport { copy(loopDurationBeats = value) }
        }
        transport.isPunchInEnabled().addValueObserver { value ->
            updateTransport { copy(punchInEnabled = value) }
        }
        transport.isPunchOutEnabled().addValueObserver { value ->
            updateTransport { copy(punchOutEnabled = value) }
        }
        transport.getInPosition().addValueObserver { value ->
            updateTransport { copy(punchInPositionBeats = value) }
        }
        transport.getOutPosition().addValueObserver { value ->
            updateTransport { copy(punchOutPositionBeats = value) }
        }
        transport.isMetronomeEnabled().addValueObserver { value ->
            updateTransport { copy(metronomeEnabled = value) }
        }
        transport.isMetronomeTickPlaybackEnabled().addValueObserver { value ->
            updateTransport { copy(metronomeTicksEnabled = value) }
        }
        transport.metronomeVolume().addValueObserver { value ->
            updateTransport { copy(metronomeVolumeNormalized = value) }
        }
        transport.preRoll().addValueObserver { value -> updateTransport { copy(preRoll = value) } }
        transport.isMetronomeAudibleDuringPreRoll().addValueObserver { value ->
            updateTransport { copy(metronomeAudibleDuringPreRoll = value) }
        }
        transport.playStartPosition().addValueObserver { value ->
            updateTransport { copy(playStartPositionBeats = value) }
        }
        transport.playStartPositionInSeconds().addValueObserver { value ->
            updateTransport { copy(playStartPositionSeconds = value) }
        }
        val crossfade = transport.crossfade()
        crossfade.addValueObserver { value -> updateTransport { copy(crossfadeNormalized = value) } }
        crossfade.addRawValueObserver { value -> updateTransport { copy(crossfadeRaw = value) } }
        crossfade.displayedValue().addValueObserver { value ->
            updateTransport { copy(crossfadeDisplay = value) }
        }
        transport.clipLauncherPostRecordingAction().addValueObserver { value ->
            updateTransport { copy(clipLauncherPostRecordingAction = value) }
        }
        transport.getClipLauncherPostRecordingTimeOffset().addValueObserver { value ->
            updateTransport { copy(clipLauncherPostRecordingTimeOffsetBeats = value) }
        }
        transport.timeSignature().numerator().addValueObserver { value ->
            updateTransport { copy(timeSignatureNumerator = value) }
        }
        transport.timeSignature().denominator().addValueObserver { value ->
            updateTransport { copy(timeSignatureDenominator = value) }
        }
        transport.isFillModeActive().addValueObserver { value ->
            updateTransport { copy(fillModeActive = value) }
        }
        transport.defaultLaunchQuantization().addValueObserver { value ->
            updateTransport { copy(defaultLaunchQuantization = value) }
        }
    }

    private fun observeMasterRecording(masterRecorder: MasterRecorder) {
        masterRecorder.isActive().addValueObserver { active ->
            synchronized(masterRecordingStateLock) {
                masterRecordingObservationMask =
                    masterRecordingObservationMask or MASTER_RECORDING_ACTIVE_OBSERVED
                masterRecordingSnapshot = masterRecordingSnapshot.copy(
                    ready = masterRecordingObservationMask == MASTER_RECORDING_FULLY_OBSERVED,
                    active = active,
                )
            }
        }
        masterRecorder.duration().addValueObserver { durationMilliseconds ->
            synchronized(masterRecordingStateLock) {
                masterRecordingObservationMask =
                    masterRecordingObservationMask or MASTER_RECORDING_DURATION_OBSERVED
                masterRecordingSnapshot = masterRecordingSnapshot.copy(
                    ready = masterRecordingObservationMask == MASTER_RECORDING_FULLY_OBSERVED,
                    durationMilliseconds = durationMilliseconds.coerceAtLeast(0),
                )
            }
        }
    }

    private fun observeGroove(groove: Groove) {
        observeGrooveParameter(groove.getEnabled(), GrooveParameterKind.ENABLED)
        observeGrooveParameter(groove.getShuffleAmount(), GrooveParameterKind.SHUFFLE_AMOUNT)
        observeGrooveParameter(groove.getShuffleRate(), GrooveParameterKind.SHUFFLE_RATE)
        observeGrooveParameter(groove.getAccentAmount(), GrooveParameterKind.ACCENT_AMOUNT)
        observeGrooveParameter(groove.getAccentRate(), GrooveParameterKind.ACCENT_RATE)
        observeGrooveParameter(groove.getAccentPhase(), GrooveParameterKind.ACCENT_PHASE)
    }

    private fun observeGrooveParameter(parameter: Parameter, kind: GrooveParameterKind) {
        parameter.addValueObserver { value ->
            updateGrooveParameter(kind, GROOVE_NORMALIZED_OBSERVED) { current ->
                current.copy(normalized = value)
            }
        }
        parameter.addRawValueObserver { value ->
            updateGrooveParameter(kind, GROOVE_RAW_OBSERVED) { current -> current.copy(raw = value) }
        }
        parameter.displayedValue().addValueObserver { value ->
            updateGrooveParameter(kind, GROOVE_DISPLAY_OBSERVED) { current -> current.copy(display = value) }
        }
    }

    private fun updateGrooveParameter(
        kind: GrooveParameterKind,
        observationMask: Int,
        update: (GrooveParameterSnapshot) -> GrooveParameterSnapshot,
    ) {
        synchronized(grooveStateLock) {
            val current = grooveSnapshot.parameter(kind)
            var next = grooveSnapshot.withParameter(kind, update(current))
            grooveObservationMasks[kind.ordinal] = grooveObservationMasks[kind.ordinal] or observationMask
            next = next.copy(
                ready = grooveObservationMasks.all { it == GROOVE_PARAMETER_FULLY_OBSERVED },
                enabled = next.enabledParameter.normalized >= 0.5,
            )
            grooveSnapshot = next
        }
        markProjectObservation()
    }

    private fun GrooveSnapshot.parameter(kind: GrooveParameterKind): GrooveParameterSnapshot = when (kind) {
        GrooveParameterKind.ENABLED -> enabledParameter
        GrooveParameterKind.SHUFFLE_AMOUNT -> shuffleAmount
        GrooveParameterKind.SHUFFLE_RATE -> shuffleRate
        GrooveParameterKind.ACCENT_AMOUNT -> accentAmount
        GrooveParameterKind.ACCENT_RATE -> accentRate
        GrooveParameterKind.ACCENT_PHASE -> accentPhase
    }

    private fun GrooveSnapshot.withParameter(
        kind: GrooveParameterKind,
        value: GrooveParameterSnapshot,
    ): GrooveSnapshot = when (kind) {
        GrooveParameterKind.ENABLED -> copy(enabledParameter = value)
        GrooveParameterKind.SHUFFLE_AMOUNT -> copy(shuffleAmount = value)
        GrooveParameterKind.SHUFFLE_RATE -> copy(shuffleRate = value)
        GrooveParameterKind.ACCENT_AMOUNT -> copy(accentAmount = value)
        GrooveParameterKind.ACCENT_RATE -> copy(accentRate = value)
        GrooveParameterKind.ACCENT_PHASE -> copy(accentPhase = value)
    }

    private fun observeTrackNoteAuditionCursor(cursor: CursorTrack) {
        cursor.exists().addValueObserver { value ->
            synchronized(trackNoteAuditionStateLock) {
                trackNoteAuditionCursorExists = value
                refreshTrackNoteAuditionCursorSnapshotLocked()
            }
            markProjectObservation()
            advanceTrackNoteAudition(cursor)
        }
        cursor.channelId().addValueObserver { value ->
            synchronized(trackNoteAuditionStateLock) {
                trackNoteAuditionCursorChannelId = value
                refreshTrackNoteAuditionCursorSnapshotLocked()
            }
            markProjectObservation()
            advanceTrackNoteAudition(cursor)
        }
        cursor.name().addValueObserver { value ->
            synchronized(trackNoteAuditionStateLock) {
                trackNoteAuditionCursorName = value
                refreshTrackNoteAuditionCursorSnapshotLocked()
            }
            markProjectObservation()
        }
        cursor.isPinned().addValueObserver { value ->
            synchronized(trackNoteAuditionStateLock) {
                trackNoteAuditionCursorPinned = value
                refreshTrackNoteAuditionCursorSnapshotLocked()
            }
            markProjectObservation()
        }
    }

    private fun beginTimedTrackNoteAudition(
        track: Track,
        request: TrackNotesAuditionRequest,
        acceptedChannelId: String,
        trackName: String,
    ): TrackNotesAuditionResult {
        val durationMilliseconds = checkNotNull(request.durationMilliseconds)
        check(durationMilliseconds in TRACK_NOTE_AUDITION_DURATION_MIN_MS..TRACK_NOTE_AUDITION_DURATION_MAX_MS) {
            "Timed track note audition duration is out of range"
        }
        check(request.notes.isNotEmpty() && request.notes.size <= TRACK_NOTE_AUDITION_NOTE_COUNT_MAX) {
            "Timed track note audition needs 1..$TRACK_NOTE_AUDITION_NOTE_COUNT_MAX notes"
        }
        val cursor = checkNotNull(trackNoteAuditionCursor) { "Track note audition cursor is unavailable" }
        val session = synchronized(trackNoteAuditionStateLock) {
            check(trackNoteAuditionSession.status !in TRACK_NOTE_AUDITION_BUSY_STATUSES) {
                "Track note audition session ${trackNoteAuditionSession.sessionId} is still " +
                    trackNoteAuditionSession.status
            }
            nextTrackNoteAuditionSessionId++
            TrackNoteAuditionSessionSnapshot(
                status = "preparing",
                sessionId = "track-note-audition-$nextTrackNoteAuditionSessionId",
                trackIndexAtStart = request.trackIndex,
                channelId = acceptedChannelId,
                trackName = trackName,
                notes = request.notes,
                durationMilliseconds = durationMilliseconds,
                cursorPinned = trackNoteAuditionCursorPinned,
                cursorExists = trackNoteAuditionCursorExists,
                cursorChannelId = trackNoteAuditionCursorChannelId,
                cursorReady = trackNoteAuditionCursorPinned && trackNoteAuditionCursorExists &&
                    trackNoteAuditionCursorChannelId == acceptedChannelId,
            ).also { trackNoteAuditionSession = it }
        }
        markProjectObservation()
        try {
            cursor.isPinned().set(false)
            cursor.selectChannel(track)
            cursor.isPinned().set(true)
            controllerHost.scheduleTask(
                { failTrackNoteAuditionPreparationIfPending(session.sessionId) },
                TRACK_NOTE_AUDITION_CURSOR_PREPARATION_TIMEOUT_MS.toLong(),
            )
            advanceTrackNoteAudition(cursor)
        } catch (error: Throwable) {
            synchronized(trackNoteAuditionStateLock) {
                if (trackNoteAuditionSession.sessionId == session.sessionId) {
                    trackNoteAuditionSession = trackNoteAuditionSession.copy(
                        status = "failed",
                        releaseRequested = true,
                        releasedAtMilliseconds = monotonicMilliseconds(),
                        releaseReason = "cursor_prepare_failed",
                    )
                }
            }
            try {
                cursor.isPinned().set(false)
            } catch (_: Throwable) {
                // Preserve the original cursor preparation failure.
            }
            markProjectObservation()
            throw error
        }
        val accepted = trackNoteAuditionSession.takeIf { it.sessionId == session.sessionId } ?: session
        return TrackNotesAuditionResult(
            acceptedChannelId = acceptedChannelId,
            mode = "timed",
            sessionId = session.sessionId,
            sessionStatus = accepted.status,
        )
    }

    private fun refreshTrackNoteAuditionCursorSnapshotLocked() {
        val session = trackNoteAuditionSession
        trackNoteAuditionSession = session.copy(
            cursorPinned = trackNoteAuditionCursorPinned,
            cursorExists = trackNoteAuditionCursorExists,
            cursorChannelId = trackNoteAuditionCursorChannelId,
            cursorReady = session.channelId.isNotBlank() && trackNoteAuditionCursorPinned &&
                trackNoteAuditionCursorExists &&
                trackNoteAuditionCursorChannelId == session.channelId,
        )
    }

    private fun advanceTrackNoteAudition(cursor: CursorTrack) {
        var startSession: TrackNoteAuditionSessionSnapshot? = null
        var releaseSession: TrackNoteAuditionSessionSnapshot? = null
        synchronized(trackNoteAuditionStateLock) {
            val session = trackNoteAuditionSession
            val cursorReady = session.channelId.isNotBlank() && trackNoteAuditionCursorPinned &&
                trackNoteAuditionCursorExists &&
                trackNoteAuditionCursorChannelId == session.channelId
            when {
                session.status == "preparing" && cursorReady -> {
                    val startedAt = monotonicMilliseconds()
                    trackNoteAuditionSession = session.copy(
                        status = "active",
                        cursorPinned = trackNoteAuditionCursorPinned,
                        cursorExists = trackNoteAuditionCursorExists,
                        cursorChannelId = trackNoteAuditionCursorChannelId,
                        cursorReady = true,
                        startedAtMilliseconds = startedAt,
                        releaseDueAtMilliseconds = startedAt + session.durationMilliseconds,
                    ).also { startSession = it }
                }
                session.status == "release_pending" && cursorReady -> releaseSession = session
            }
        }
        startSession?.let { startTrackNoteAudition(cursor, it) }
        releaseSession?.let { releaseTrackNoteAudition(cursor, it) }
    }

    private fun failTrackNoteAuditionPreparationIfPending(sessionId: String) {
        val cursor = trackNoteAuditionCursor ?: return
        val failed = synchronized(trackNoteAuditionStateLock) {
            val session = trackNoteAuditionSession
            if (session.sessionId != sessionId || session.status != "preparing") {
                false
            } else {
                trackNoteAuditionSession = session.copy(
                    status = "failed",
                    releaseRequested = true,
                    releasedAtMilliseconds = monotonicMilliseconds(),
                    releaseReason = "cursor_prepare_timeout",
                )
                true
            }
        }
        if (!failed) return
        try {
            cursor.isPinned().set(false)
        } catch (error: Throwable) {
            reportError("track note audition cursor preparation timeout cleanup", error)
        }
        markProjectObservation()
    }

    private fun startTrackNoteAudition(cursor: CursorTrack, session: TrackNoteAuditionSessionSnapshot) {
        try {
            session.notes.forEach { note -> cursor.startNote(note.pitch, note.velocity) }
            controllerHost.scheduleTask(
                { requestAutomaticTrackNoteAuditionRelease(session.sessionId) },
                session.durationMilliseconds.toLong(),
            )
            markProjectObservation()
        } catch (error: Throwable) {
            session.notes.forEach { note ->
                try {
                    cursor.stopNote(note.pitch, TRACK_NOTE_AUDITION_RELEASE_VELOCITY)
                } catch (_: Throwable) {
                    // Preserve the original start failure while making a best-effort note release.
                }
            }
            synchronized(trackNoteAuditionStateLock) {
                if (trackNoteAuditionSession.sessionId == session.sessionId) {
                    trackNoteAuditionSession = trackNoteAuditionSession.copy(
                        status = "failed",
                        releaseRequested = true,
                        releasedAtMilliseconds = monotonicMilliseconds(),
                        releaseReason = "start_failed",
                    )
                }
            }
            cursor.isPinned().set(false)
            markProjectObservation()
            reportError("track note audition start", error)
        }
    }

    private fun requestAutomaticTrackNoteAuditionRelease(sessionId: String) {
        val cursor = trackNoteAuditionCursor ?: return
        synchronized(trackNoteAuditionStateLock) {
            val session = trackNoteAuditionSession
            if (session.sessionId != sessionId || session.status != "active") return
            trackNoteAuditionSession = session.copy(
                status = "release_pending",
                releaseRequested = true,
                releaseReason = "automatic",
            )
        }
        markProjectObservation()
        advanceTrackNoteAudition(cursor)
    }

    private fun requestTrackNoteAuditionRelease(
        request: TrackNotesAuditionStopRequest,
        reason: String,
    ): TrackNotesAuditionStopResult {
        val cursor = checkNotNull(trackNoteAuditionCursor) { "Track note audition cursor is unavailable" }
        val previousStatus: String
        var cancelledWhilePreparing = false
        synchronized(trackNoteAuditionStateLock) {
            val session = trackNoteAuditionSession
            check(session.sessionId == request.sessionId) {
                "Track note audition session mismatch: expected ${request.sessionId} but found ${session.sessionId}"
            }
            check(session.channelId == request.expectedChannelId) {
                "Track note audition channelId mismatch: expected ${request.expectedChannelId} but found " +
                    session.channelId
            }
            check(session.status == request.expectedStatus) {
                "Track note audition status mismatch: expected ${request.expectedStatus} but found ${session.status}"
            }
            check(session.status in TRACK_NOTE_AUDITION_STOPPABLE_STATUSES) {
                "Track note audition session ${session.sessionId} cannot be stopped from ${session.status}"
            }
            previousStatus = session.status
            if (session.status == "preparing") {
                trackNoteAuditionSession = session.copy(
                    status = "cancelled",
                    releaseRequested = true,
                    releasedAtMilliseconds = monotonicMilliseconds(),
                    releaseReason = reason,
                )
                cancelledWhilePreparing = true
            } else {
                trackNoteAuditionSession = session.copy(
                    status = "release_pending",
                    releaseRequested = true,
                    releaseReason = reason,
                )
            }
        }
        markProjectObservation()
        if (cancelledWhilePreparing) {
            cursor.isPinned().set(false)
        } else {
            advanceTrackNoteAudition(cursor)
        }
        val accepted = trackNoteAuditionSession
        return TrackNotesAuditionStopResult(
            sessionId = request.sessionId,
            acceptedChannelId = request.expectedChannelId,
            previousStatus = previousStatus,
            status = accepted.status,
        )
    }

    private fun releaseTrackNoteAudition(cursor: CursorTrack, session: TrackNoteAuditionSessionSnapshot) {
        var firstReleaseError: Throwable? = null
        session.notes.forEach { note ->
            try {
                cursor.stopNote(note.pitch, TRACK_NOTE_AUDITION_RELEASE_VELOCITY)
            } catch (error: Throwable) {
                if (firstReleaseError == null) firstReleaseError = error
            }
        }
        synchronized(trackNoteAuditionStateLock) {
            if (
                trackNoteAuditionSession.sessionId == session.sessionId &&
                trackNoteAuditionSession.status == "release_pending"
            ) {
                trackNoteAuditionSession = trackNoteAuditionSession.copy(
                    status = if (firstReleaseError == null) "released" else "failed",
                    cursorReady = true,
                    releasedAtMilliseconds = monotonicMilliseconds(),
                    releaseReason = if (firstReleaseError == null) {
                        trackNoteAuditionSession.releaseReason
                    } else {
                        "release_failed"
                    },
                )
            }
        }
        try {
            cursor.isPinned().set(false)
        } catch (error: Throwable) {
            if (firstReleaseError == null) firstReleaseError = error
        }
        markProjectObservation()
        firstReleaseError?.let { reportError("track note audition release", it) }
    }

    private fun releaseTrackNoteAuditionOnExit() {
        val cursor = trackNoteAuditionCursor ?: return
        val session = trackNoteAuditionSession
        if (session.status == "preparing") {
            cursor.isPinned().set(false)
            return
        }
        if (
            session.status in setOf("active", "release_pending") &&
            trackNoteAuditionCursorExists && trackNoteAuditionCursorChannelId == session.channelId
        ) {
            session.notes.forEach { note ->
                try {
                    cursor.stopNote(note.pitch, TRACK_NOTE_AUDITION_RELEASE_VELOCITY)
                } catch (_: Throwable) {
                    // Extension shutdown must continue even if Bitwig has already invalidated the cursor target.
                }
            }
            cursor.isPinned().set(false)
        }
    }

    private fun observeClipSelection(launcherClip: Clip, arrangerClip: Clip) {
        launcherClip.setStepSize(DEFAULT_CLIP_STEP_SIZE_BEATS)
        launcherClip.scrollToStep(0)
        launcherClip.scrollToKey(0)
        arrangerClip.setStepSize(DEFAULT_CLIP_STEP_SIZE_BEATS)
        arrangerClip.scrollToStep(0)
        arrangerClip.scrollToKey(0)
        launcherClip.exists().addValueObserver { exists ->
            if (!exists) resetObservedClipNotes(ClipTarget.LAUNCHER)
            updateClipSelection { copy(launcherExists = exists) }
        }
        arrangerClip.exists().addValueObserver { exists ->
            if (!exists) resetObservedClipNotes(ClipTarget.ARRANGER)
            updateClipSelection { copy(arrangerExists = exists) }
        }
        observeClipTrack(launcherClip, ClipTarget.LAUNCHER)
        observeClipTrack(arrangerClip, ClipTarget.ARRANGER)
        launcherClip.clipLauncherSlot().name().addValueObserver { value ->
            updateClipProperties(ClipTarget.LAUNCHER) { copy(name = value) }
        }
        launcherClip.canScrollStepsBackwards().addValueObserver { value ->
            updateClipProperties(ClipTarget.LAUNCHER) { copy(canScrollStepsBackwards = value) }
        }
        launcherClip.canScrollStepsForwards().addValueObserver { value ->
            updateClipProperties(ClipTarget.LAUNCHER) { copy(canScrollStepsForwards = value) }
        }
        launcherClip.playingStep().addValueObserver { value ->
            updateClipProperties(ClipTarget.LAUNCHER) { copy(playingStep = value) }
        }
        launcherClip.addNoteStepObserver { step -> observeLauncherNoteStep(step) }
        arrangerClip.canScrollStepsBackwards().addValueObserver { value ->
            updateClipProperties(ClipTarget.ARRANGER) { copy(canScrollStepsBackwards = value) }
        }
        arrangerClip.canScrollStepsForwards().addValueObserver { value ->
            updateClipProperties(ClipTarget.ARRANGER) { copy(canScrollStepsForwards = value) }
        }
        arrangerClip.playingStep().addValueObserver { value ->
            updateClipProperties(ClipTarget.ARRANGER) { copy(playingStep = value) }
        }
        arrangerClip.addNoteStepObserver { step -> observeClipNoteStep(ClipTarget.ARRANGER, step) }
        observeClipProperties(launcherClip, ClipTarget.LAUNCHER)
        observeClipProperties(arrangerClip, ClipTarget.ARRANGER)
    }

    private fun observeClipTrack(clip: Clip, target: ClipTarget) {
        val track = clip.getTrack()
        track.exists().addValueObserver { value ->
            updateClipTrack(target) { copy(exists = value) }
        }
        track.channelId().addValueObserver { value ->
            updateClipTrack(target) { copy(channelId = value) }
        }
        track.name().addValueObserver { value ->
            updateClipTrack(target) { copy(name = value) }
        }
        track.position().addValueObserver { value ->
            updateClipTrack(target) { copy(position = value) }
        }
        track.trackType().addValueObserver { value ->
            updateClipTrack(target) { copy(trackType = value) }
        }
        track.canHoldNoteData().addValueObserver { value ->
            updateClipTrack(target) { copy(canHoldNoteData = value) }
        }
    }

    private fun updateClipTrack(target: ClipTarget, update: ClipTrackSnapshot.() -> ClipTrackSnapshot) {
        updateClipSelection {
            when (target) {
                ClipTarget.LAUNCHER -> copy(launcherTrack = launcherTrack.update())
                ClipTarget.ARRANGER -> copy(arrangerTrack = arrangerTrack.update())
            }
        }
    }

    private fun observeLauncherNoteStep(step: NoteStep) {
        observeClipNoteStep(ClipTarget.LAUNCHER, step)
    }

    private fun observeClipNoteStep(target: ClipTarget, step: NoteStep) {
        val key = ObservedNoteKey(step.channel(), step.x(), step.y())
        synchronized(clipNoteStateLock) {
            val observed = observedClipNotes(target)
            when (step.state()) {
                NoteStep.State.Empty -> observed.notes.remove(key)
                NoteStep.State.NoteSustain -> Unit
                NoteStep.State.NoteOn -> {
                    if (
                        observed.notes.containsKey(key) ||
                        observed.notes.size < OBSERVED_NOTE_CAPACITY
                    ) {
                        observed.notes[key] = ClipNoteSnapshot(
                            step = step.x(),
                            startBeat = step.x() * observed.stepSizeBeats,
                            pitch = step.y(),
                            channel = step.channel(),
                            durationBeats = step.duration(),
                            velocityNormalized = step.velocity(),
                            velocityMidi = (step.velocity() * 127.0).roundToInt().coerceIn(0, 127),
                            selected = step.isIsSelected(),
                            releaseVelocityNormalized = step.releaseVelocity(),
                            velocitySpread = step.velocitySpread(),
                            pan = step.pan(),
                            timbre = step.timbre(),
                            pressure = step.pressure(),
                            gain = step.gain(),
                            transpose = step.transpose(),
                            chanceEnabled = step.isChanceEnabled(),
                            chance = step.chance(),
                            occurrenceEnabled = step.isOccurrenceEnabled(),
                            occurrence = step.occurrence().name,
                            recurrenceEnabled = step.isRecurrenceEnabled(),
                            recurrenceLength = step.recurrenceLength(),
                            recurrenceMask = step.recurrenceMask(),
                            repeatEnabled = step.isRepeatEnabled(),
                            repeatCount = step.repeatCount(),
                            repeatCurve = step.repeatCurve(),
                            repeatVelocityEnd = step.repeatVelocityEnd(),
                            repeatVelocityCurve = step.repeatVelocityCurve(),
                            muted = step.isMuted(),
                        )
                    } else {
                        observed.truncated = true
                    }
                }
            }
        }
        markProjectObservation()
    }

    private fun updateObservedClipNoteGrid(target: ClipTarget, stepSizeBeats: Double, clear: Boolean) {
        synchronized(clipNoteStateLock) {
            val observed = observedClipNotes(target)
            observed.stepSizeBeats = stepSizeBeats
            if (clear) {
                observed.notes.clear()
                observed.truncated = false
            } else {
                observed.notes.replaceAll { _, note ->
                    note.copy(startBeat = note.step * stepSizeBeats)
                }
            }
        }
        markProjectObservation()
    }

    private fun resetObservedClipNotes(target: ClipTarget) {
        synchronized(clipNoteStateLock) {
            val observed = observedClipNotes(target)
            observed.notes.clear()
            observed.truncated = false
        }
        markProjectObservation()
    }

    private fun observedClipNotes(target: ClipTarget): MutableObservedClipNotes = when (target) {
        ClipTarget.LAUNCHER -> observedLauncherNotes
        ClipTarget.ARRANGER -> observedArrangerNotes
    }

    @Suppress("DEPRECATION")
    private fun observeClipProperties(clip: Clip, target: ClipTarget) {
        clip.getShuffle().addValueObserver { value ->
            updateClipProperties(target) { copy(shuffleEnabled = value) }
        }
        val accent = clip.getAccent()
        accent.addValueObserver { value ->
            updateClipProperties(target) { copy(accentNormalized = value) }
        }
        accent.addRawValueObserver { value ->
            updateClipProperties(target) { copy(accentRaw = value) }
        }
        accent.displayedValue().addValueObserver { value ->
            updateClipProperties(target) { copy(accentDisplay = value) }
        }
        clip.getPlayStart().addValueObserver { value ->
            updateClipProperties(target) { copy(playStartBeats = value) }
        }
        clip.getPlayStop().addValueObserver { value ->
            updateClipProperties(target) { copy(playStopBeats = value) }
        }
        clip.isLoopEnabled().addValueObserver { value ->
            updateClipProperties(target) { copy(loopEnabled = value) }
        }
        clip.getLoopStart().addValueObserver { value ->
            updateClipProperties(target) { copy(loopStartBeats = value) }
        }
        clip.getLoopLength().addValueObserver { value ->
            updateClipProperties(target) { copy(loopLengthBeats = value) }
        }
        clip.launchQuantization().addValueObserver { value ->
            updateClipProperties(target) { copy(launchQuantization = value) }
        }
        clip.useLoopStartAsQuantizationReference().addValueObserver { value ->
            updateClipProperties(target) { copy(useLoopStartAsQuantizationReference = value) }
        }
        clip.launchLegato().addValueObserver { value ->
            updateClipProperties(target) { copy(launchLegato = value) }
        }
        clip.launchMode().addValueObserver { value ->
            updateClipProperties(target) { copy(launchMode = value) }
        }
        clip.color().addValueObserver { red, green, blue ->
            updateClipProperties(target) {
                copy(colorRed = red, colorGreen = green, colorBlue = blue)
            }
        }
    }

    private fun ensureNestedDeviceObservers(trackIndex: Int): ProjectDeviceControls {
        val controls = checkNotNull(projectDeviceControls[trackIndex]) {
            "Device parameter controls for track $trackIndex are unavailable"
        }
        if (controls.nestedObserversInitialized) return controls

        val state = observedProjectTracks[trackIndex]
        val layerBank = controls.cursorDevice.createLayerBank(NESTED_CHANNEL_CAPACITY)
        val drumPadBank = controls.cursorDevice.createDrumPadBank(NESTED_CHANNEL_CAPACITY)
        controls.layerBank = layerBank
        controls.drumPadBank = drumPadBank
        controls.nestedObserversInitialized = true
        updateProjectState {
            state.parameterFocus.layers.initialized = true
            state.parameterFocus.drumPads.initialized = true
        }
        controls.layerDeviceBanks = observeNestedChannelBank(layerBank, state.parameterFocus.layers)
        controls.drumPadDeviceBanks = observeNestedChannelBank(drumPadBank, state.parameterFocus.drumPads)
        return controls
    }

    private fun ensureMasterNestedDeviceObservers(): ProjectDeviceControls {
        val controls = checkNotNull(masterDeviceControls) {
            "Master device parameter controls are unavailable"
        }
        if (controls.nestedObserversInitialized) return controls

        val focus = observedMasterTrack.parameterFocus
        val layerBank = controls.cursorDevice.createLayerBank(NESTED_CHANNEL_CAPACITY)
        val drumPadBank = controls.cursorDevice.createDrumPadBank(NESTED_CHANNEL_CAPACITY)
        controls.layerBank = layerBank
        controls.drumPadBank = drumPadBank
        controls.nestedObserversInitialized = true
        updateProjectState {
            focus.layers.initialized = true
            focus.drumPads.initialized = true
        }
        controls.layerDeviceBanks = observeNestedChannelBank(layerBank, focus.layers)
        controls.drumPadDeviceBanks = observeNestedChannelBank(drumPadBank, focus.drumPads)
        return controls
    }

    private fun <T : Channel> observeNestedChannelBank(
        bank: ChannelBank<T>,
        state: MutableNestedChannelBank,
    ): List<DeviceBank> {
        bank.scrollPosition().addValueObserver { value ->
            updateProjectState { state.scrollPosition = value }
        }
        bank.channelCount().addValueObserver { value ->
            updateProjectState {
                state.channelCount = value
                state.ready = true
            }
        }
        return state.channels.indices.map { channelBankIndex ->
            val channel = bank.getItemAt(channelBankIndex)
            val channelState = state.channels[channelBankIndex]
            channel.exists().addValueObserver { value -> updateProjectState { channelState.exists = value } }
            channel.channelIndex().addValueObserver { value -> updateProjectState { channelState.channelIndex = value } }
            channel.channelId().addValueObserver { value -> updateProjectState { channelState.channelId = value } }
            channel.name().addValueObserver { value -> updateProjectState { channelState.name = value } }
            channel.isActivated().addValueObserver { value -> updateProjectState { channelState.activated = value } }
            channel.volume().addValueObserver { value ->
                updateProjectState { channelState.volumeNormalized = value }
            }
            channel.volume().addRawValueObserver { value -> updateProjectState { channelState.volumeRaw = value } }
            channel.volume().displayedValue().addValueObserver { value ->
                updateProjectState { channelState.volumeDisplay = value }
            }
            channel.pan().addValueObserver { value -> updateProjectState { channelState.panNormalized = value } }
            channel.pan().addRawValueObserver { value -> updateProjectState { channelState.panRaw = value } }
            channel.pan().displayedValue().addValueObserver { value ->
                updateProjectState { channelState.panDisplay = value }
            }
            channel.mute().addValueObserver { value -> updateProjectState { channelState.muted = value } }
            channel.solo().addValueObserver { value -> updateProjectState { channelState.soloed = value } }

            val deviceBank = channel.createDeviceBank(NESTED_DEVICE_CAPACITY)
            deviceBank.scrollPosition().set(0)
            deviceBank.scrollPosition().addValueObserver { value ->
                updateProjectState { channelState.deviceScrollPosition = value }
            }
            deviceBank.itemCount().addValueObserver { value ->
                updateProjectState { channelState.deviceCount = value }
            }
            channelState.devices.indices.forEach { deviceIndex ->
                val device = deviceBank.getItemAt(deviceIndex)
                val deviceState = channelState.devices[deviceIndex]
                device.exists().addValueObserver { value -> updateProjectState { deviceState.exists = value } }
                device.position().addValueObserver { value -> updateProjectState { deviceState.position = value } }
                device.name().addValueObserver { value -> updateProjectState { deviceState.name = value } }
                device.presetName().addValueObserver { value -> updateProjectState { deviceState.presetName = value } }
                device.deviceType().addValueObserver { value -> updateProjectState { deviceState.deviceType = value } }
                device.isEnabled().addValueObserver { value -> updateProjectState { deviceState.enabled = value } }
                device.isPlugin().addValueObserver { value -> updateProjectState { deviceState.plugin = value } }
                device.isNested().addValueObserver { value -> updateProjectState { deviceState.nested = value } }
                device.hasLayers().addValueObserver { value -> updateProjectState { deviceState.hasLayers = value } }
                device.hasDrumPads().addValueObserver { value ->
                    updateProjectState { deviceState.hasDrumPads = value }
                }
                device.isWindowOpen().addValueObserver { value -> updateProjectState { deviceState.windowOpen = value } }
                device.isExpanded().addValueObserver { value -> updateProjectState { deviceState.expanded = value } }
                device.isMacroSectionVisible().addValueObserver { value ->
                    updateProjectState { deviceState.macroSectionVisible = value }
                }
                device.isRemoteControlsSectionVisible().addValueObserver { value ->
                    updateProjectState { deviceState.remoteControlsSectionVisible = value }
                }
                device.isParameterPageSectionVisible().addValueObserver { value ->
                    updateProjectState { deviceState.parameterPageSectionVisible = value }
                }
            }
            deviceBank
        }
    }

    private fun observePopupBrowser(browser: PopupBrowser): PopupBrowserControls {
        browser.exists().addValueObserver { value ->
            updateProjectState {
                popupBrowserState.exists = value
                if (value) {
                    popupBrowserState.openRequestPending = false
                } else if (!popupBrowserState.openRequestPending) {
                    popupBrowserState.context = null
                }
            }
        }
        browser.title().addValueObserver { value -> updateProjectState { popupBrowserState.title = value } }
        browser.contentTypeNames().addValueObserver { value ->
            updateProjectState { popupBrowserState.contentTypeNames = value.toList() }
        }
        browser.selectedContentTypeIndex().addValueObserver { value ->
            updateProjectState { popupBrowserState.selectedContentTypeIndex = value }
        }
        browser.selectedContentTypeName().addValueObserver { value ->
            updateProjectState { popupBrowserState.selectedContentTypeName = value }
        }
        browser.canAudition().addValueObserver { value ->
            updateProjectState { popupBrowserState.canAudition = value }
        }
        browser.shouldAudition().addValueObserver { value ->
            updateProjectState { popupBrowserState.shouldAudition = value }
        }

        val filterColumns = linkedMapOf(
            PopupBrowserColumn.SMART_COLLECTION to browser.smartCollectionColumn(),
            PopupBrowserColumn.LOCATION to browser.locationColumn(),
            PopupBrowserColumn.DEVICE to browser.deviceColumn(),
            PopupBrowserColumn.CATEGORY to browser.categoryColumn(),
            PopupBrowserColumn.TAG to browser.tagColumn(),
            PopupBrowserColumn.DEVICE_TYPE to browser.deviceTypeColumn(),
            PopupBrowserColumn.FILE_TYPE to browser.fileTypeColumn(),
            PopupBrowserColumn.CREATOR to browser.creatorColumn(),
        ).mapValues { (key, column) -> observePopupBrowserFilterColumn(key, column) }

        val resultsBank = browser.resultsColumn().createItemBank(POPUP_BROWSER_RESULT_CAPACITY)
        val resultsState = popupBrowserState.results
        resultsState.name = "Results"
        resultsBank.scrollPosition().addValueObserver { value ->
            updateProjectState { resultsState.scrollPosition = value }
        }
        resultsBank.itemCount().addValueObserver { value ->
            updateProjectState {
                resultsState.itemCount = value
                resultsState.ready = true
            }
        }
        resultsState.items.indices.forEach { itemIndex ->
            val item = resultsBank.getItemAt(itemIndex)
            val itemState = resultsState.items[itemIndex]
            item.exists().addValueObserver { value -> updateProjectState { itemState.exists = value } }
            item.name().addValueObserver { value -> updateProjectState { itemState.name = value } }
            item.isSelected().addValueObserver { value -> updateProjectState { itemState.selected = value } }
        }
        return PopupBrowserControls(browser, filterColumns, resultsBank)
    }

    private fun observePopupBrowserFilterColumn(
        key: PopupBrowserColumn,
        column: BrowserFilterColumn,
    ): PopupBrowserFilterControls {
        val state = popupBrowserState.columns.getValue(key)
        column.name().addValueObserver { value -> updateProjectState { state.name = value } }
        val wildcard = column.getWildcardItem()
        wildcard.exists().addValueObserver { value -> updateProjectState { state.wildcard.exists = value } }
        wildcard.name().addValueObserver { value -> updateProjectState { state.wildcard.name = value } }
        wildcard.isSelected().addValueObserver { value ->
            updateProjectState { state.wildcard.selected = value }
        }
        val itemBank = column.createItemBank(POPUP_BROWSER_FILTER_CAPACITY)
        itemBank.scrollPosition().addValueObserver { value ->
            updateProjectState { state.scrollPosition = value }
        }
        itemBank.itemCount().addValueObserver { value ->
            updateProjectState {
                state.itemCount = value
                state.ready = true
            }
        }
        state.items.indices.forEach { itemIndex ->
            val item = itemBank.getItemAt(itemIndex)
            val itemState = state.items[itemIndex]
            item.exists().addValueObserver { value -> updateProjectState { itemState.exists = value } }
            item.name().addValueObserver { value -> updateProjectState { itemState.name = value } }
            item.isSelected().addValueObserver { value -> updateProjectState { itemState.selected = value } }
        }
        return PopupBrowserFilterControls(column, wildcard, itemBank)
    }

    private fun observeCueMarkers(cueMarkerBank: CueMarkerBank) {
        cueMarkerBank.scrollPosition().set(0)
        cueMarkerBank.scrollPosition().addValueObserver { value ->
            updateProjectState { cueMarkerScrollPosition = value }
        }
        cueMarkerBank.itemCount().addValueObserver { value ->
            updateProjectState {
                totalCueMarkerCount = value
                cueMarkersReady = true
            }
        }
        observedCueMarkers.indices.forEach { markerIndex ->
            val marker = cueMarkerBank.getItemAt(markerIndex)
            val state = observedCueMarkers[markerIndex]
            marker.exists().addValueObserver { value ->
                updateProjectState {
                    state.exists = value
                    if (!value) state.resetObservations()
                }
            }
            marker.name().addValueObserver { value -> updateProjectState { state.name = value } }
            marker.position().addValueObserver { value ->
                updateProjectState { state.positionBeats = value }
            }
            marker.getColor().addValueObserver { red, green, blue ->
                updateProjectState {
                    state.colorRed = red
                    state.colorGreen = green
                    state.colorBlue = blue
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun observeMasterDeviceChain(masterTrack: MasterTrack): ProjectDeviceControls {
        val state = observedMasterTrack
        val deviceBank = masterTrack.createDeviceBank(PROJECT_DEVICE_CAPACITY)
        deviceBank.scrollPosition().set(0)
        deviceBank.itemCount().addValueObserver { value ->
            updateProjectState { state.totalDeviceCount = value }
        }
        state.devices.indices.forEach { deviceIndex ->
            val device = deviceBank.getItemAt(deviceIndex)
            val deviceState = state.devices[deviceIndex]
            device.exists().addValueObserver { value -> updateProjectState { deviceState.exists = value } }
            device.position().addValueObserver { value -> updateProjectState { deviceState.position = value } }
            device.name().addValueObserver { value -> updateProjectState { deviceState.name = value } }
            device.presetName().addValueObserver { value -> updateProjectState { deviceState.presetName = value } }
            device.deviceType().addValueObserver { value -> updateProjectState { deviceState.deviceType = value } }
            device.isEnabled().addValueObserver { value -> updateProjectState { deviceState.enabled = value } }
            device.isPlugin().addValueObserver { value -> updateProjectState { deviceState.plugin = value } }
            device.isNested().addValueObserver { value -> updateProjectState { deviceState.nested = value } }
            device.hasLayers().addValueObserver { value -> updateProjectState { deviceState.hasLayers = value } }
            device.hasDrumPads().addValueObserver { value -> updateProjectState { deviceState.hasDrumPads = value } }
            device.isWindowOpen().addValueObserver { value -> updateProjectState { deviceState.windowOpen = value } }
            device.isExpanded().addValueObserver { value -> updateProjectState { deviceState.expanded = value } }
            device.isMacroSectionVisible().addValueObserver { value ->
                updateProjectState { deviceState.macroSectionVisible = value }
            }
            device.isRemoteControlsSectionVisible().addValueObserver { value ->
                updateProjectState { deviceState.remoteControlsSectionVisible = value }
            }
            device.isParameterPageSectionVisible().addValueObserver { value ->
                updateProjectState { deviceState.parameterPageSectionVisible = value }
            }
        }

        val cursor = masterTrack.createCursorDevice("AI Bridge Master Parameters", 0)
        val chainSelector = cursor.createChainSelector()
        val remoteControls = cursor.createCursorRemoteControlsPage(
            "AI Bridge Master Parameters",
            DEVICE_REMOTE_CONTROL_CAPACITY,
            "",
        )
        val focus = state.parameterFocus
        observeDeviceChainSelector(chainSelector, focus.chainSelector)
        val directParameterDisplayObserver = cursor.addDirectParameterValueDisplayObserver(
            DIRECT_PARAMETER_DISPLAY_MAX_CHARS,
        ) { id, value ->
            updateProjectState {
                focus.directParameters.firstOrNull { it.id == id }?.valueDisplay = value
            }
        }
        cursor.exists().addValueObserver { value -> updateProjectState { focus.cursorDeviceExists = value } }
        cursor.position().addValueObserver { value -> updateProjectState { focus.cursorDevicePosition = value } }
        cursor.name().addValueObserver { value -> updateProjectState { focus.cursorDeviceName = value } }
        cursor.presetName().addValueObserver { value -> updateProjectState { focus.cursorDevicePresetName = value } }
        cursor.presetCategory().addValueObserver { value -> updateProjectState { focus.presetCategory = value } }
        cursor.presetCreator().addValueObserver { value -> updateProjectState { focus.presetCreator = value } }
        cursor.deviceType().addValueObserver { value -> updateProjectState { focus.cursorDeviceType = value } }
        cursor.sampleName().addValueObserver { value -> updateProjectState { focus.sampleName = value } }
        cursor.hasSlots().addValueObserver { value -> updateProjectState { focus.hasSlots = value } }
        cursor.slotNames().addValueObserver { value -> updateProjectState { focus.slotNames = value.toList() } }
        cursor.addDirectParameterIdObserver { ids ->
            val displayIds = synchronized(projectStateLock) {
                focus.replaceDirectParameterIds(ids.toList())
                focus.visibleDirectParameterIds(DIRECT_PARAMETER_DISPLAY_CAPACITY)
            }
            directParameterDisplayObserver.setObservedParameterIds(displayIds.toTypedArray())
        }
        cursor.addDirectParameterNameObserver(DIRECT_PARAMETER_NAME_MAX_CHARS) { id, name ->
            updateProjectState { focus.directParameters.firstOrNull { it.id == id }?.name = name }
        }
        cursor.addDirectParameterNormalizedValueObserver { id, value ->
            updateProjectState {
                focus.directParameters.firstOrNull { it.id == id }?.valueNormalized =
                    value.takeUnless(Double::isNaN)
            }
        }
        cursor.addPresetNamesObserver { values ->
            updateProjectState {
                focus.presetNamesReady = true
                focus.presetNameCount = values.size
                focus.presetNames = values.take(PRESET_CATALOG_CAPACITY)
            }
        }
        cursor.addPresetCategoriesObserver { values ->
            updateProjectState {
                focus.presetCategoriesReady = true
                focus.presetCategoryCount = values.size
                focus.presetCategories = values.take(PRESET_CATALOG_CAPACITY)
            }
        }
        cursor.addPresetCreatorsObserver { values ->
            updateProjectState {
                focus.presetCreatorsReady = true
                focus.presetCreatorCount = values.size
                focus.presetCreators = values.take(PRESET_CATALOG_CAPACITY)
            }
        }
        remoteControls.selectedPageIndex().addValueObserver { value ->
            updateProjectState { focus.selectedPageIndex = value }
        }
        remoteControls.pageCount().addValueObserver { value -> updateProjectState { focus.pageCount = value } }
        remoteControls.pageNames().addValueObserver { value ->
            updateProjectState { focus.pageNames = value.toList() }
        }
        remoteControls.getName().addValueObserver { value ->
            updateProjectState { focus.selectedPageName = value }
        }
        focus.parameters.indices.forEach { parameterIndex ->
            val parameter = remoteControls.getParameter(parameterIndex)
            val parameterState = focus.parameters[parameterIndex]
            parameter.exists().addValueObserver { value ->
                updateProjectState { parameterState.exists = value }
            }
            parameter.name().addValueObserver { value -> updateProjectState { parameterState.name = value } }
            parameter.addValueObserver { value ->
                updateProjectState { parameterState.valueNormalized = value }
            }
            parameter.addRawValueObserver { value -> updateProjectState { parameterState.valueRaw = value } }
            parameter.displayedValue().addValueObserver { value ->
                updateProjectState { parameterState.valueDisplay = value }
            }
            parameter.discreteValueCount().addValueObserver { value ->
                updateProjectState { parameterState.discreteValueCount = value }
            }
            parameter.discreteValueNames().addValueObserver { value ->
                updateProjectState { parameterState.discreteValueNames = value.toList() }
            }
            parameter.hasAutomation().addValueObserver { value ->
                updateProjectState { parameterState.hasAutomation = value }
            }
            parameter.modulatedValue().addValueObserver { value ->
                updateProjectState { parameterState.modulatedValueNormalized = value }
            }
            parameter.modulatedValue().addRawValueObserver { value ->
                updateProjectState { parameterState.modulatedValueRaw = value }
            }
            parameter.modulatedValue().displayedValue().addValueObserver { value ->
                updateProjectState { parameterState.modulatedValueDisplay = value }
            }
        }
        val nestedParameterCursor = masterTrack.createCursorDevice("AI Bridge Master Nested Parameters", 0)
        val nestedChainSelector = nestedParameterCursor.createChainSelector()
        val nestedRemoteControls = nestedParameterCursor.createCursorRemoteControlsPage(
            "AI Bridge Master Nested Parameters",
            DEVICE_REMOTE_CONTROL_CAPACITY,
            "",
        )
        val nestedFocus = focus.nestedDeviceParameterFocus
        observeDeviceChainSelector(nestedChainSelector, nestedFocus.chainSelector)
        val nestedDirectParameterDisplayObserver =
            nestedParameterCursor.addDirectParameterValueDisplayObserver(
                DIRECT_PARAMETER_DISPLAY_MAX_CHARS,
            ) { id, value ->
                updateProjectState {
                    nestedFocus.directParameters.firstOrNull { it.id == id }?.valueDisplay = value
                }
            }
        observeNestedDeviceParameterCursor(
            nestedParameterCursor,
            nestedRemoteControls,
            nestedDirectParameterDisplayObserver,
            nestedFocus,
        )
        return ProjectDeviceControls(
            deviceBank,
            cursor,
            remoteControls,
            directParameterDisplayObserver,
            nestedParameterCursor,
            nestedRemoteControls,
            nestedDirectParameterDisplayObserver,
            chainSelector,
            nestedChainSelector,
        )
    }

    @Suppress("DEPRECATION")
    private fun observeNestedDeviceParameterCursor(
        cursor: CursorDevice,
        remoteControls: CursorRemoteControlsPage,
        displayObserver: DirectParameterValueDisplayObserver,
        focus: MutableNestedDeviceParameterFocus,
    ) {
        cursor.exists().addValueObserver { value -> updateProjectState { focus.cursorDeviceExists = value } }
        cursor.position().addValueObserver { value -> updateProjectState { focus.cursorDevicePosition = value } }
        cursor.name().addValueObserver { value -> updateProjectState { focus.cursorDeviceName = value } }
        cursor.presetName().addValueObserver { value -> updateProjectState { focus.cursorDevicePresetName = value } }
        cursor.presetCategory().addValueObserver { value -> updateProjectState { focus.presetCategory = value } }
        cursor.presetCreator().addValueObserver { value -> updateProjectState { focus.presetCreator = value } }
        cursor.deviceType().addValueObserver { value -> updateProjectState { focus.cursorDeviceType = value } }
        cursor.sampleName().addValueObserver { value -> updateProjectState { focus.sampleName = value } }
        cursor.hasSlots().addValueObserver { value -> updateProjectState { focus.hasSlots = value } }
        cursor.slotNames().addValueObserver { value -> updateProjectState { focus.slotNames = value.toList() } }
        cursor.addDirectParameterIdObserver { ids ->
            val displayIds = synchronized(projectStateLock) {
                focus.replaceDirectParameterIds(ids.toList())
                focus.visibleDirectParameterIds(DIRECT_PARAMETER_DISPLAY_CAPACITY)
            }
            displayObserver.setObservedParameterIds(displayIds.toTypedArray())
        }
        cursor.addDirectParameterNameObserver(DIRECT_PARAMETER_NAME_MAX_CHARS) { id, name ->
            updateProjectState { focus.directParameters.firstOrNull { it.id == id }?.name = name }
        }
        cursor.addDirectParameterNormalizedValueObserver { id, value ->
            updateProjectState {
                focus.directParameters.firstOrNull { it.id == id }?.valueNormalized =
                    value.takeUnless(Double::isNaN)
            }
        }
        cursor.addPresetNamesObserver { values ->
            updateProjectState {
                focus.presetNamesReady = true
                focus.presetNameCount = values.size
                focus.presetNames = values.take(PRESET_CATALOG_CAPACITY)
            }
        }
        cursor.addPresetCategoriesObserver { values ->
            updateProjectState {
                focus.presetCategoriesReady = true
                focus.presetCategoryCount = values.size
                focus.presetCategories = values.take(PRESET_CATALOG_CAPACITY)
            }
        }
        cursor.addPresetCreatorsObserver { values ->
            updateProjectState {
                focus.presetCreatorsReady = true
                focus.presetCreatorCount = values.size
                focus.presetCreators = values.take(PRESET_CATALOG_CAPACITY)
            }
        }
        remoteControls.selectedPageIndex().addValueObserver { value ->
            updateProjectState { focus.selectedPageIndex = value }
        }
        remoteControls.pageCount().addValueObserver { value -> updateProjectState { focus.pageCount = value } }
        remoteControls.pageNames().addValueObserver { value ->
            updateProjectState { focus.pageNames = value.toList() }
        }
        remoteControls.getName().addValueObserver { value ->
            updateProjectState { focus.selectedPageName = value }
        }
        focus.parameters.indices.forEach { parameterIndex ->
            val parameter = remoteControls.getParameter(parameterIndex)
            val parameterState = focus.parameters[parameterIndex]
            parameter.exists().addValueObserver { value ->
                updateProjectState { parameterState.exists = value }
            }
            parameter.name().addValueObserver { value -> updateProjectState { parameterState.name = value } }
            parameter.addValueObserver { value ->
                updateProjectState { parameterState.valueNormalized = value }
            }
            parameter.addRawValueObserver { value -> updateProjectState { parameterState.valueRaw = value } }
            parameter.displayedValue().addValueObserver { value ->
                updateProjectState { parameterState.valueDisplay = value }
            }
            parameter.discreteValueCount().addValueObserver { value ->
                updateProjectState { parameterState.discreteValueCount = value }
            }
            parameter.discreteValueNames().addValueObserver { value ->
                updateProjectState { parameterState.discreteValueNames = value.toList() }
            }
            parameter.hasAutomation().addValueObserver { value ->
                updateProjectState { parameterState.hasAutomation = value }
            }
            parameter.modulatedValue().addValueObserver { value ->
                updateProjectState { parameterState.modulatedValueNormalized = value }
            }
            parameter.modulatedValue().addRawValueObserver { value ->
                updateProjectState { parameterState.modulatedValueRaw = value }
            }
            parameter.modulatedValue().displayedValue().addValueObserver { value ->
                updateProjectState { parameterState.modulatedValueDisplay = value }
            }
        }
    }

    private fun observeDeviceChainSelector(
        selector: ChainSelector,
        state: MutableDeviceChainSelector,
    ) {
        selector.exists().addValueObserver { value -> updateProjectState { state.exists = value } }
        selector.chainCount().addValueObserver { value -> updateProjectState { state.chainCount = value } }
        selector.activeChainIndex().addValueObserver { value ->
            updateProjectState { state.activeChainIndex = value }
        }
        val activeChain = selector.activeChain()
        activeChain.exists().addValueObserver { value ->
            updateProjectState { state.activeChainExists = value }
        }
        activeChain.channelId().addValueObserver { value ->
            updateProjectState { state.activeChainChannelId = value }
        }
        activeChain.name().addValueObserver { value ->
            updateProjectState { state.activeChainName = value }
        }
    }

    private fun observeTrackGroupView(track: Track, state: MutableTrackGroupView) {
        track.exists().addValueObserver { value ->
            updateProjectState {
                state.exists = value
                state.observationMask = state.observationMask or TRACK_GROUP_EXISTS_OBSERVED
            }
        }
        track.channelId().addValueObserver { value ->
            updateProjectState {
                state.channelId = value
                state.observationMask = state.observationMask or TRACK_GROUP_CHANNEL_ID_OBSERVED
            }
        }
        track.name().addValueObserver { value ->
            updateProjectState {
                state.name = value
                state.observationMask = state.observationMask or TRACK_GROUP_NAME_OBSERVED
            }
        }
        track.isGroup().addValueObserver { value ->
            updateProjectState {
                state.isGroup = value
                state.observationMask = state.observationMask or TRACK_GROUP_IS_GROUP_OBSERVED
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun observeProject(
        application: Application,
        project: Project,
        masterTrack: MasterTrack,
        trackBank: TrackBank,
        sceneBank: SceneBank,
    ) {
        observeTrackGroupView(project.getRootTrackGroup(), observedRootTrackGroup)
        observeTrackGroupView(project.getShownTopLevelTrackGroup(), observedShownTopLevelTrackGroup)
        application.projectName().addValueObserver { value ->
            updateProjectState { projectName = value }
        }
        project.isModified().addValueObserver { value ->
            updateProjectState { projectModified = value }
        }
        application.canUndo().addValueObserver { value ->
            updateProjectState { projectCanUndo = value }
        }
        application.canRedo().addValueObserver { value ->
            updateProjectState { projectCanRedo = value }
        }
        val cueVolume = project.cueVolume()
        cueVolume.addValueObserver { value -> updateProjectState { projectCueVolumeNormalized = value } }
        cueVolume.addRawValueObserver { value -> updateProjectState { projectCueVolumeRaw = value } }
        cueVolume.displayedValue().addValueObserver { value ->
            updateProjectState { projectCueVolumeDisplay = value }
        }
        val cueMix = project.cueMix()
        cueMix.addValueObserver { value -> updateProjectState { projectCueMixNormalized = value } }
        cueMix.addRawValueObserver { value -> updateProjectState { projectCueMixRaw = value } }
        cueMix.displayedValue().addValueObserver { value ->
            updateProjectState { projectCueMixDisplay = value }
        }
        project.hasSoloedTracks().addValueObserver { value ->
            updateProjectState { projectHasSoloedTracks = value }
        }
        project.hasMutedTracks().addValueObserver { value ->
            updateProjectState { projectHasMutedTracks = value }
        }
        project.hasArmedTracks().addValueObserver { value ->
            updateProjectState { projectHasArmedTracks = value }
        }
        trackBank.itemCount().addValueObserver { count ->
            synchronized(projectStateLock) {
                totalProjectTrackCount = count
                projectReady = true
            }
        }
        trackBank.scrollPosition().addValueObserver { value ->
            updateProjectState { projectTrackScrollPosition = value }
        }
        sceneBank.itemCount().addValueObserver { count ->
            synchronized(projectStateLock) {
                totalProjectSceneCount = count
                projectScenesReady = true
            }
        }
        sceneBank.scrollPosition().addValueObserver { value ->
            updateProjectState { projectSceneScrollPosition = value }
        }

        masterTrack.exists().addValueObserver { value ->
            updateProjectState {
                observedMasterTrack.exists = value
                if (!value) observedMasterTrack.resetVuObservation()
            }
        }
        masterTrack.channelId().addValueObserver { value ->
            updateProjectState {
                if (observedMasterTrack.channelId.isNotBlank() && observedMasterTrack.channelId != value) {
                    observedMasterTrack.resetVuObservation()
                }
                observedMasterTrack.channelId = value
            }
        }
        masterTrack.channelIndex().addValueObserver { value ->
            updateProjectState { observedMasterTrack.channelIndex = value }
        }
        masterTrack.name().addValueObserver { value ->
            updateProjectState { observedMasterTrack.name = value }
        }
        masterTrack.isActivated().addValueObserver { value ->
            updateProjectState { observedMasterTrack.activated = value }
        }
        val masterVolume = masterTrack.volume()
        masterVolume.addValueObserver { value ->
            updateProjectState { observedMasterTrack.volumeNormalized = value }
        }
        masterVolume.addRawValueObserver { value ->
            updateProjectState { observedMasterTrack.volumeRaw = value }
        }
        masterVolume.displayedValue().addValueObserver { value ->
            updateProjectState { observedMasterTrack.volumeDisplay = value }
        }
        val masterPan = masterTrack.pan()
        masterPan.addValueObserver { value ->
            updateProjectState { observedMasterTrack.panNormalized = value }
        }
        masterPan.addRawValueObserver { value ->
            updateProjectState { observedMasterTrack.panRaw = value }
        }
        masterPan.displayedValue().addValueObserver { value ->
            updateProjectState { observedMasterTrack.panDisplay = value }
        }
        masterTrack.mute().addValueObserver { value ->
            updateProjectState { observedMasterTrack.muted = value }
        }
        masterTrack.solo().addValueObserver { value ->
            updateProjectState { observedMasterTrack.soloed = value }
        }
        masterTrack.isMutedBySolo().addValueObserver { value ->
            updateProjectState { observedMasterTrack.mutedBySolo = value }
        }
        masterTrack.addColorObserver { red, green, blue ->
            updateProjectState {
                observedMasterTrack.colorRed = red
                observedMasterTrack.colorGreen = green
                observedMasterTrack.colorBlue = blue
            }
        }
        masterTrack.addVuMeterObserver(VU_RANGE, 0, true) { value ->
            updateVuState {
                observedMasterTrack.vuPeakLeft = value
                observedMasterTrack.vuObservationMask =
                    observedMasterTrack.vuObservationMask or VU_PEAK_LEFT_OBSERVED
            }
        }
        masterTrack.addVuMeterObserver(VU_RANGE, 1, true) { value ->
            updateVuState {
                observedMasterTrack.vuPeakRight = value
                observedMasterTrack.vuObservationMask =
                    observedMasterTrack.vuObservationMask or VU_PEAK_RIGHT_OBSERVED
            }
        }
        masterTrack.addVuMeterObserver(VU_RANGE, 0, false) { value ->
            updateVuState {
                observedMasterTrack.vuRmsLeft = value
                observedMasterTrack.vuObservationMask =
                    observedMasterTrack.vuObservationMask or VU_RMS_LEFT_OBSERVED
            }
        }
        masterTrack.addVuMeterObserver(VU_RANGE, 1, false) { value ->
            updateVuState {
                observedMasterTrack.vuRmsRight = value
                observedMasterTrack.vuObservationMask =
                    observedMasterTrack.vuObservationMask or VU_RMS_RIGHT_OBSERVED
            }
        }

        observedProjectScenes.indices.forEach { sceneIndex ->
            val scene = sceneBank.getItemAt(sceneIndex)
            val state = observedProjectScenes[sceneIndex]
            scene.exists().addValueObserver { value -> updateProjectState { state.exists = value } }
            scene.sceneIndex().addValueObserver { value -> updateProjectState { state.position = value } }
            scene.name().addValueObserver { value -> updateProjectState { state.name = value } }
            scene.clipCount().addValueObserver { value -> updateProjectState { state.clipCount = value } }
            scene.addIsSelectedInEditorObserver { value ->
                updateProjectState { state.selectedInEditor = value }
            }
            scene.color().addValueObserver { red, green, blue ->
                updateProjectState {
                    state.colorRed = red
                    state.colorGreen = green
                    state.colorBlue = blue
                }
            }
        }

        observedProjectTracks.indices.forEach { trackIndex ->
            val track = trackBank.getItemAt(trackIndex)
            val state = observedProjectTracks[trackIndex]
            track.exists().addValueObserver { value ->
                updateProjectState {
                    if (state.exists && !value) retirePublishedSendTargets(state, "track_unavailable")
                    state.exists = value
                    if (!value) {
                        state.resetVuObservation()
                        state.playingNotesReady = false
                        state.playingNotes = emptyList()
                        state.selectedInEditor = false
                        state.selectedInMixer = false
                        state.sends.forEach(MutableProjectSend::resetTargetObservation)
                    } else {
                        state.sends.indices.forEach { sendIndex ->
                            publishSendTargetIfChanged(state, sendIndex)
                        }
                    }
                }
            }
            track.position().addValueObserver { value -> updateProjectState { state.position = value } }
            track.channelId().addValueObserver { value ->
                updateProjectState {
                    if (state.channelId.isNotBlank() && state.channelId != value) {
                        retirePublishedSendTargets(state, "track_window_reassigned")
                        state.resetVuObservation()
                        state.playingNotesReady = false
                        state.playingNotes = emptyList()
                        state.selectedInEditor = false
                        state.selectedInMixer = false
                        state.sends.forEach(MutableProjectSend::resetTargetObservation)
                    }
                    state.channelId = value
                    state.sends.indices.forEach { sendIndex -> publishSendTargetIfChanged(state, sendIndex) }
                }
            }
            track.channelIndex().addValueObserver { value -> updateProjectState { state.channelIndex = value } }
            track.name().addValueObserver { value -> updateProjectState { state.name = value } }
            track.trackType().addValueObserver { value -> updateProjectState { state.trackType = value } }
            track.canHoldNoteData().addValueObserver { value -> updateProjectState { state.canHoldNoteData = value } }
            track.addPitchNamesObserver { pitch, name ->
                if (pitch in state.pitchNames.indices) {
                    updateProjectState { state.pitchNames[pitch] = name }
                }
            }
            track.playingNotes().addValueObserver { notes ->
                updateProjectState {
                    state.playingNotesReady = true
                    state.playingNotes = notes.map { note ->
                        TrackPlayingNoteSnapshot(note.pitch(), note.velocity())
                    }
                }
            }
            track.canHoldAudioData().addValueObserver { value ->
                updateProjectState { state.canHoldAudioData = value }
            }
            track.isGroup().addValueObserver { value -> updateProjectState { state.isGroup = value } }
            track.isGroupExpanded().addValueObserver { value ->
                updateProjectState { state.isGroupExpanded = value }
            }
            track.addIsSelectedInEditorObserver { value ->
                updateProjectState { state.selectedInEditor = value }
            }
            track.addIsSelectedInMixerObserver { value ->
                updateProjectState { state.selectedInMixer = value }
            }
            track.color().addValueObserver { red, green, blue ->
                updateProjectState {
                    state.colorRed = red
                    state.colorGreen = green
                    state.colorBlue = blue
                }
            }

            val parentTrack = track.createParentTrack(0, 0)
            parentTrack.exists().addValueObserver { value -> updateProjectState { state.parentExists = value } }
            parentTrack.channelId().addValueObserver { value ->
                updateProjectState { state.parentChannelId = value }
            }
            parentTrack.name().addValueObserver { value -> updateProjectState { state.parentName = value } }

            track.isActivated().addValueObserver { value -> updateProjectState { state.activated = value } }
            val volume = track.volume()
            volume.addValueObserver { value -> updateProjectState { state.volumeNormalized = value } }
            volume.addRawValueObserver { value -> updateProjectState { state.volumeRaw = value } }
            volume.displayedValue().addValueObserver { value ->
                updateProjectState { state.volumeDisplay = value }
            }
            val pan = track.pan()
            pan.addValueObserver { value -> updateProjectState { state.panNormalized = value } }
            pan.addRawValueObserver { value -> updateProjectState { state.panRaw = value } }
            pan.displayedValue().addValueObserver { value -> updateProjectState { state.panDisplay = value } }
            track.mute().addValueObserver { value -> updateProjectState { state.muted = value } }
            track.solo().addValueObserver { value -> updateProjectState { state.soloed = value } }
            track.arm().addValueObserver { value -> updateProjectState { state.armed = value } }
            track.isMonitoring().addValueObserver { value -> updateProjectState { state.monitoring = value } }
            track.monitorMode().addValueObserver { value -> updateProjectState { state.monitorMode = value } }
            track.crossFadeMode().addValueObserver { value -> updateProjectState { state.crossFadeMode = value } }
            track.getIsPreFader().addValueObserver { value ->
                updateProjectState { state.effectTrackPreFader = value }
            }
            val sourceSelector = track.sourceSelector()
            sourceSelector.hasNoteInputSelected().addValueObserver { value ->
                updateProjectState { state.hasNoteInputSelected = value }
            }
            sourceSelector.hasAudioInputSelected().addValueObserver { value ->
                updateProjectState { state.hasAudioInputSelected = value }
            }
            track.isMutedBySolo().addValueObserver { value -> updateProjectState { state.mutedBySolo = value } }
            track.isStopped().addValueObserver { value -> updateProjectState { state.launcherStopped = value } }
            track.isQueuedForStop().addValueObserver { value ->
                updateProjectState { state.launcherQueuedForStop = value }
            }
            track.addVuMeterObserver(VU_RANGE, 0, true) { value ->
                updateVuState {
                    state.vuPeakLeft = value
                    state.vuObservationMask = state.vuObservationMask or VU_PEAK_LEFT_OBSERVED
                }
            }
            track.addVuMeterObserver(VU_RANGE, 1, true) { value ->
                updateVuState {
                    state.vuPeakRight = value
                    state.vuObservationMask = state.vuObservationMask or VU_PEAK_RIGHT_OBSERVED
                }
            }
            track.addVuMeterObserver(VU_RANGE, 0, false) { value ->
                updateVuState {
                    state.vuRmsLeft = value
                    state.vuObservationMask = state.vuObservationMask or VU_RMS_LEFT_OBSERVED
                }
            }
            track.addVuMeterObserver(VU_RANGE, 1, false) { value ->
                updateVuState {
                    state.vuRmsRight = value
                    state.vuObservationMask = state.vuObservationMask or VU_RMS_RIGHT_OBSERVED
                }
            }

            val sendBank = track.sendBank()
            sendBank.scrollPosition().set(0)
            sendBank.itemCount().addValueObserver { value -> updateProjectState { state.totalSendCount = value } }
            state.sends.indices.forEach { sendIndex ->
                val send = sendBank.getItemAt(sendIndex)
                val sendState = state.sends[sendIndex]
                send.exists().addValueObserver { value ->
                    updateProjectState {
                        if (sendState.exists && !value) retirePublishedSendTarget(state, sendIndex, "removed")
                        sendState.exists = value
                        if (!value) sendState.resetTargetObservation()
                        publishSendTargetIfChanged(state, sendIndex)
                    }
                }
                send.name().addValueObserver { value ->
                    updateProjectState {
                        sendState.name = value
                        sendState.targetObservationMask =
                            sendState.targetObservationMask or SEND_TARGET_NAME_OBSERVED
                        publishSendTargetIfChanged(state, sendIndex)
                    }
                }
                send.sendChannelColor().addValueObserver { red, green, blue ->
                    updateProjectState {
                        sendState.targetColorRed = red
                        sendState.targetColorGreen = green
                        sendState.targetColorBlue = blue
                        sendState.targetObservationMask =
                            sendState.targetObservationMask or SEND_TARGET_COLOR_OBSERVED
                        publishSendTargetIfChanged(state, sendIndex)
                    }
                }
                send.addValueObserver { value ->
                    updateProjectState { sendState.valueNormalized = value }
                }
                send.addRawValueObserver { value -> updateProjectState { sendState.valueRaw = value } }
                send.displayedValue().addValueObserver { value ->
                    updateProjectState { sendState.valueDisplay = value }
                }
                send.isPreFader().addValueObserver { value ->
                    updateProjectState { sendState.preFader = value }
                }
                send.sendMode().addValueObserver { value -> updateProjectState { sendState.mode = value } }
                send.isEnabled().addValueObserver { value -> updateProjectState { sendState.enabled = value } }
            }

            val primaryDevice = track.createCursorDevice("Primary")
            primaryDevice.exists().addValueObserver { value -> updateProjectState { state.primaryDeviceExists = value } }
            primaryDevice.name().addValueObserver { value -> updateProjectState { state.primaryDeviceName = value } }
            primaryDevice.presetName().addValueObserver { value -> updateProjectState { state.primaryDevicePresetName = value } }
            primaryDevice.deviceType().addValueObserver { value -> updateProjectState { state.primaryDeviceType = value } }

            val deviceBank = track.createDeviceBank(PROJECT_DEVICE_CAPACITY)
            deviceBank.scrollPosition().set(0)
            deviceBank.itemCount().addValueObserver { value -> updateProjectState { state.totalDeviceCount = value } }
            state.devices.indices.forEach { deviceIndex ->
                val device = deviceBank.getItemAt(deviceIndex)
                val deviceState = state.devices[deviceIndex]
                device.exists().addValueObserver { value -> updateProjectState { deviceState.exists = value } }
                device.position().addValueObserver { value -> updateProjectState { deviceState.position = value } }
                device.name().addValueObserver { value -> updateProjectState { deviceState.name = value } }
                device.presetName().addValueObserver { value -> updateProjectState { deviceState.presetName = value } }
                device.deviceType().addValueObserver { value -> updateProjectState { deviceState.deviceType = value } }
                device.isEnabled().addValueObserver { value -> updateProjectState { deviceState.enabled = value } }
                device.isPlugin().addValueObserver { value -> updateProjectState { deviceState.plugin = value } }
                device.isNested().addValueObserver { value -> updateProjectState { deviceState.nested = value } }
                device.hasLayers().addValueObserver { value -> updateProjectState { deviceState.hasLayers = value } }
                device.hasDrumPads().addValueObserver { value ->
                    updateProjectState { deviceState.hasDrumPads = value }
                }
                device.isWindowOpen().addValueObserver { value -> updateProjectState { deviceState.windowOpen = value } }
                device.isExpanded().addValueObserver { value -> updateProjectState { deviceState.expanded = value } }
                device.isMacroSectionVisible().addValueObserver { value ->
                    updateProjectState { deviceState.macroSectionVisible = value }
                }
                device.isRemoteControlsSectionVisible().addValueObserver { value ->
                    updateProjectState { deviceState.remoteControlsSectionVisible = value }
                }
                device.isParameterPageSectionVisible().addValueObserver { value ->
                    updateProjectState { deviceState.parameterPageSectionVisible = value }
                }
            }

            val parameterCursor = track.createCursorDevice("AI Bridge Parameters $trackIndex", 0)
            val chainSelector = parameterCursor.createChainSelector()
            val remoteControls = parameterCursor.createCursorRemoteControlsPage(
                "AI Bridge Parameters $trackIndex",
                DEVICE_REMOTE_CONTROL_CAPACITY,
                "",
            )
            val directParameterDisplayObserver = parameterCursor.addDirectParameterValueDisplayObserver(
                DIRECT_PARAMETER_DISPLAY_MAX_CHARS,
            ) { id, value ->
                updateProjectState {
                    state.parameterFocus.directParameters.firstOrNull { it.id == id }?.valueDisplay = value
                }
            }
            val nestedParameterCursor = track.createCursorDevice("AI Bridge Nested Parameters $trackIndex", 0)
            val nestedChainSelector = nestedParameterCursor.createChainSelector()
            val nestedRemoteControls = nestedParameterCursor.createCursorRemoteControlsPage(
                "AI Bridge Nested Parameters $trackIndex",
                DEVICE_REMOTE_CONTROL_CAPACITY,
                "",
            )
            val nestedDirectParameterDisplayObserver =
                nestedParameterCursor.addDirectParameterValueDisplayObserver(
                    DIRECT_PARAMETER_DISPLAY_MAX_CHARS,
                ) { id, value ->
                    updateProjectState {
                        state.parameterFocus.nestedDeviceParameterFocus.directParameters
                            .firstOrNull { it.id == id }
                            ?.valueDisplay = value
                    }
                }
            projectDeviceControls[trackIndex] = ProjectDeviceControls(
                deviceBank,
                parameterCursor,
                remoteControls,
                directParameterDisplayObserver,
                nestedParameterCursor,
                nestedRemoteControls,
                nestedDirectParameterDisplayObserver,
                chainSelector,
                nestedChainSelector,
            )
            observeDeviceChainSelector(chainSelector, state.parameterFocus.chainSelector)
            observeDeviceChainSelector(
                nestedChainSelector,
                state.parameterFocus.nestedDeviceParameterFocus.chainSelector,
            )
            observeNestedDeviceParameterCursor(
                nestedParameterCursor,
                nestedRemoteControls,
                nestedDirectParameterDisplayObserver,
                state.parameterFocus.nestedDeviceParameterFocus,
            )
            parameterCursor.exists().addValueObserver { value ->
                updateProjectState { state.parameterFocus.cursorDeviceExists = value }
            }
            parameterCursor.position().addValueObserver { value ->
                updateProjectState { state.parameterFocus.cursorDevicePosition = value }
            }
            parameterCursor.name().addValueObserver { value ->
                updateProjectState { state.parameterFocus.cursorDeviceName = value }
            }
            parameterCursor.presetName().addValueObserver { value ->
                updateProjectState { state.parameterFocus.cursorDevicePresetName = value }
            }
            parameterCursor.presetCategory().addValueObserver { value ->
                updateProjectState { state.parameterFocus.presetCategory = value }
            }
            parameterCursor.presetCreator().addValueObserver { value ->
                updateProjectState { state.parameterFocus.presetCreator = value }
            }
            parameterCursor.deviceType().addValueObserver { value ->
                updateProjectState { state.parameterFocus.cursorDeviceType = value }
            }
            parameterCursor.sampleName().addValueObserver { value ->
                updateProjectState { state.parameterFocus.sampleName = value }
            }
            parameterCursor.hasSlots().addValueObserver { value ->
                updateProjectState { state.parameterFocus.hasSlots = value }
            }
            parameterCursor.slotNames().addValueObserver { value ->
                updateProjectState { state.parameterFocus.slotNames = value.toList() }
            }
            parameterCursor.addDirectParameterIdObserver { ids ->
                val displayIds = synchronized(projectStateLock) {
                    state.parameterFocus.replaceDirectParameterIds(ids.toList())
                    state.parameterFocus.visibleDirectParameterIds(DIRECT_PARAMETER_DISPLAY_CAPACITY)
                }
                directParameterDisplayObserver.setObservedParameterIds(
                    displayIds.toTypedArray(),
                )
            }
            parameterCursor.addDirectParameterNameObserver(DIRECT_PARAMETER_NAME_MAX_CHARS) { id, name ->
                updateProjectState {
                    state.parameterFocus.directParameters.firstOrNull { it.id == id }?.name = name
                }
            }
            parameterCursor.addDirectParameterNormalizedValueObserver { id, value ->
                updateProjectState {
                    state.parameterFocus.directParameters.firstOrNull { it.id == id }?.valueNormalized =
                        value.takeUnless(Double::isNaN)
                }
            }
            parameterCursor.addPresetNamesObserver { values ->
                updateProjectState {
                    state.parameterFocus.apply {
                        presetNamesReady = true
                        presetNameCount = values.size
                        presetNames = values.take(PRESET_CATALOG_CAPACITY)
                    }
                }
            }
            parameterCursor.addPresetCategoriesObserver { values ->
                updateProjectState {
                    state.parameterFocus.apply {
                        presetCategoriesReady = true
                        presetCategoryCount = values.size
                        presetCategories = values.take(PRESET_CATALOG_CAPACITY)
                    }
                }
            }
            parameterCursor.addPresetCreatorsObserver { values ->
                updateProjectState {
                    state.parameterFocus.apply {
                        presetCreatorsReady = true
                        presetCreatorCount = values.size
                        presetCreators = values.take(PRESET_CATALOG_CAPACITY)
                    }
                }
            }
            remoteControls.selectedPageIndex().addValueObserver { value ->
                updateProjectState { state.parameterFocus.selectedPageIndex = value }
            }
            remoteControls.pageCount().addValueObserver { value ->
                updateProjectState { state.parameterFocus.pageCount = value }
            }
            remoteControls.pageNames().addValueObserver { value ->
                updateProjectState { state.parameterFocus.pageNames = value.toList() }
            }
            remoteControls.getName().addValueObserver { value ->
                updateProjectState { state.parameterFocus.selectedPageName = value }
            }
            state.parameterFocus.parameters.indices.forEach { parameterIndex ->
                val parameter = remoteControls.getParameter(parameterIndex)
                val parameterState = state.parameterFocus.parameters[parameterIndex]
                parameter.exists().addValueObserver { value ->
                    updateProjectState { parameterState.exists = value }
                }
                parameter.name().addValueObserver { value ->
                    updateProjectState { parameterState.name = value }
                }
                parameter.addValueObserver { value ->
                    updateProjectState { parameterState.valueNormalized = value }
                }
                parameter.addRawValueObserver { value ->
                    updateProjectState { parameterState.valueRaw = value }
                }
                parameter.displayedValue().addValueObserver { value ->
                    updateProjectState { parameterState.valueDisplay = value }
                }
                parameter.discreteValueCount().addValueObserver { value ->
                    updateProjectState { parameterState.discreteValueCount = value }
                }
                parameter.discreteValueNames().addValueObserver { value ->
                    updateProjectState { parameterState.discreteValueNames = value.toList() }
                }
                parameter.hasAutomation().addValueObserver { value ->
                    updateProjectState { parameterState.hasAutomation = value }
                }
                parameter.modulatedValue().addValueObserver { value ->
                    updateProjectState { parameterState.modulatedValueNormalized = value }
                }
                parameter.modulatedValue().addRawValueObserver { value ->
                    updateProjectState { parameterState.modulatedValueRaw = value }
                }
                parameter.modulatedValue().displayedValue().addValueObserver { value ->
                    updateProjectState { parameterState.modulatedValueDisplay = value }
                }
            }

            val slotBank = track.clipLauncherSlotBank()
            slotBank.addHasContentObserver { sceneIndex, hasContent ->
                if (sceneIndex in 0 until PROJECT_SCENE_CAPACITY) {
                    updateProjectState { state.patterns[sceneIndex].hasContent = hasContent }
                }
            }
            slotBank.addNameObserver { sceneIndex, name ->
                if (sceneIndex in 0 until PROJECT_SCENE_CAPACITY) {
                    updateProjectState { state.patterns[sceneIndex].name = name }
                }
            }
            slotBank.addIsSelectedObserver { sceneIndex, selected ->
                if (sceneIndex !in 0 until PROJECT_SCENE_CAPACITY) return@addIsSelectedObserver
                updateProjectState { state.patterns[sceneIndex].selected = selected }
                if (
                    selected && (
                        clipSelectionSnapshot.launcherTrackIndex != trackIndex ||
                            clipSelectionSnapshot.launcherSceneIndex != sceneIndex
                    )
                ) {
                    resetObservedClipNotes(ClipTarget.LAUNCHER)
                }
                updateClipSelection {
                    when {
                        selected -> copy(launcherTrackIndex = trackIndex, launcherSceneIndex = sceneIndex)
                        launcherTrackIndex == trackIndex && launcherSceneIndex == sceneIndex ->
                            copy(launcherTrackIndex = null, launcherSceneIndex = null)
                        else -> this
                    }
                }
            }
            slotBank.addColorObserver { sceneIndex, red, green, blue ->
                if (sceneIndex in 0 until PROJECT_SCENE_CAPACITY) {
                    updateProjectState {
                        state.patterns[sceneIndex].apply {
                            colorRed = red
                            colorGreen = green
                            colorBlue = blue
                        }
                    }
                }
            }
            slotBank.addIsPlayingObserver { sceneIndex, value ->
                if (sceneIndex in 0 until PROJECT_SCENE_CAPACITY) {
                    updateProjectState { state.patterns[sceneIndex].playing = value }
                }
            }
            slotBank.addIsRecordingObserver { sceneIndex, value ->
                if (sceneIndex in 0 until PROJECT_SCENE_CAPACITY) {
                    updateProjectState { state.patterns[sceneIndex].recording = value }
                }
            }
            slotBank.addIsPlaybackQueuedObserver { sceneIndex, value ->
                if (sceneIndex in 0 until PROJECT_SCENE_CAPACITY) {
                    updateProjectState { state.patterns[sceneIndex].playbackQueued = value }
                }
            }
            slotBank.addIsRecordingQueuedObserver { sceneIndex, value ->
                if (sceneIndex in 0 until PROJECT_SCENE_CAPACITY) {
                    updateProjectState { state.patterns[sceneIndex].recordingQueued = value }
                }
            }
            slotBank.addIsStopQueuedObserver { sceneIndex, value ->
                if (sceneIndex in 0 until PROJECT_SCENE_CAPACITY) {
                    updateProjectState { state.patterns[sceneIndex].stopQueued = value }
                }
            }
        }
    }

    private fun startProjectChangeSampling() {
        projectChangeSamplingActive = true
        scheduleNextProjectChangeSample()
    }

    private fun scheduleNextProjectChangeSample() {
        if (!projectChangeSamplingActive) return
        controllerHost.scheduleTask(
            {
                if (projectChangeSamplingActive) {
                    try {
                        captureProjectChangeBatch()
                    } catch (error: Throwable) {
                        reportError("project-change-feed", error)
                    } finally {
                        scheduleNextProjectChangeSample()
                    }
                }
            },
            PROJECT_CHANGE_COALESCING_INTERVAL_MS,
        )
    }

    private fun captureProjectChangeBatch() {
        val observationRevision = synchronized(projectStateLock) { projectObservationRevision }
        if (observationRevision == lastProjectChangeSampledObservationRevision) return
        val project = currentProjectSnapshot()
        val fingerprints = projectChangeFingerprints(
            project,
            transportSnapshot,
            grooveSnapshot,
            masterRecordingSnapshot,
            currentClipSelectionSnapshot(),
        )
        val previous = lastProjectChangeFingerprints
        val changedDomains = if (previous == null) {
            fingerprints.keys.toList()
        } else {
            fingerprints.keys.filter { domain -> fingerprints[domain] != previous[domain] }
        }
        lastProjectChangeFingerprints = fingerprints
        lastProjectChangeSampledObservationRevision = project.projectObservationRevision
        if (changedDomains.isEmpty()) return
        projectChangeFeed.record(
            observedAtMilliseconds = monotonicMilliseconds(),
            sourceObservationRevision = project.projectObservationRevision,
            kind = if (previous == null) "baseline_observed" else "snapshot_changed",
            domains = changedDomains,
            projectName = project.projectName,
            totalTrackCount = project.totalTrackCount,
            totalSceneCount = project.totalSceneCount,
            trackScrollPosition = project.trackScrollPosition,
            sceneScrollPosition = project.sceneScrollPosition,
            recommendedRefreshTools = projectChangeRefreshTools(changedDomains),
        )
    }

    private fun projectChangeFingerprints(
        project: ProjectSnapshot,
        transport: TransportSnapshot,
        groove: GrooveSnapshot,
        masterRecording: MasterRecordingSnapshot,
        selectedClips: ClipSelectionSnapshot,
    ): Map<String, String> = linkedMapOf(
        "project" to listOf(
            project.ready,
            project.scenesReady,
            project.projectName,
            project.modified,
            project.canUndo,
            project.canRedo,
            project.cueVolumeNormalized,
            project.cueVolumeRaw,
            project.cueVolumeDisplay,
            project.cueMixNormalized,
            project.cueMixRaw,
            project.cueMixDisplay,
            project.hasSoloedTracks,
            project.hasMutedTracks,
            project.hasArmedTracks,
        ).toString(),
        "windows" to listOf(
            project.totalTrackCount,
            project.totalSceneCount,
            project.trackScrollPosition,
            project.sceneScrollPosition,
            project.tracksBeforeWindow,
            project.tracksAfterWindow,
            project.scenesBeforeWindow,
            project.scenesAfterWindow,
            project.tracksTruncated,
            project.scenesTruncated,
            project.cueMarkerScrollPosition,
            project.cueMarkersTruncated,
        ).toString(),
        "track_structure" to listOf(
            project.rootTrackGroup,
            project.shownTopLevelTrackGroup,
            listOf(
                project.master.ready,
                project.master.exists,
                project.master.channelId,
                project.master.channelIndex,
                project.master.name,
                project.master.colorRed,
                project.master.colorGreen,
                project.master.colorBlue,
            ),
            project.tracks.map { track ->
                listOf(
                    track.observedBankIndex,
                    track.position,
                    track.channelId,
                    track.channelIndex,
                    track.name,
                    track.trackType,
                    track.canHoldNoteData,
                    track.canHoldAudioData,
                    track.isGroup,
                    track.isGroupExpanded,
                    track.selectedInEditor,
                    track.selectedInMixer,
                    track.parentChannelId,
                    track.parentName,
                    track.colorRed,
                    track.colorGreen,
                    track.colorBlue,
                    track.pitchNames,
                )
            },
        ).toString(),
        "playing_notes" to listOf(
            project.tracks.map { track ->
                listOf(track.channelId, track.playingNotesReady, track.playingNotes)
            },
            project.trackNoteAuditionSession,
        ).toString(),
        "mixer_routing" to listOf(
            listOf(
                project.master.activated,
                project.master.volumeNormalized,
                project.master.volumeRaw,
                project.master.volumeDisplay,
                project.master.panNormalized,
                project.master.panRaw,
                project.master.panDisplay,
                project.master.muted,
                project.master.soloed,
                project.master.mutedBySolo,
            ),
            project.tracks.map { track ->
                listOf(
                    track.channelId,
                    track.activated,
                    track.volumeNormalized,
                    track.volumeRaw,
                    track.volumeDisplay,
                    track.panNormalized,
                    track.panRaw,
                    track.panDisplay,
                    track.muted,
                    track.soloed,
                    track.armed,
                    track.monitoring,
                    track.monitorMode,
                    track.crossFadeMode,
                    track.effectTrackPreFader,
                    track.hasNoteInputSelected,
                    track.hasAudioInputSelected,
                    track.mutedBySolo,
                    track.sends,
                )
            },
        ).toString(),
        "device_chains" to listOf(
            listOf(
                project.master.deviceCount,
                project.master.deviceCapacity,
                project.master.devicesTruncated,
                project.master.devices,
            ),
            project.tracks.map { track ->
                listOf(
                    track.channelId,
                    track.primaryDeviceExists,
                    track.primaryDeviceName,
                    track.primaryDevicePresetName,
                    track.primaryDeviceType,
                    track.deviceCount,
                    track.deviceCapacity,
                    track.devicesTruncated,
                    track.devices,
                    track.instrumentDevices,
                )
            },
        ).toString(),
        "device_parameters" to listOf(
            project.master.deviceParameterFocus,
            project.tracks.map { track -> track.channelId to track.deviceParameterFocus },
        ).toString(),
        "launcher" to listOf(
            project.scenes,
            project.tracks.map { track ->
                listOf(
                    track.channelId,
                    track.launcherPatternCount,
                    track.launcherPatternsTruncated,
                    track.launcherPatterns,
                    track.launcherStopped,
                    track.launcherQueuedForStop,
                )
            },
        ).toString(),
        "cue_markers" to listOf(
            project.cueMarkersReady,
            project.totalCueMarkerCount,
            project.cueMarkerScrollPosition,
            project.cueMarkersTruncated,
            project.cueMarkers,
        ).toString(),
        "popup_browser" to listOf(project.popupBrowser, project.master.popupBrowser).toString(),
        "transport" to transport.toString(),
        "groove" to groove.toString(),
        "master_recording" to masterRecording.toString(),
        "selected_clips" to selectedClips.toString(),
    )

    private fun projectChangeRefreshTools(domains: Collection<String>): List<String> = buildList {
        if (domains.any { it in PROJECT_REFRESH_CHANGE_DOMAINS }) add("bitwig_get_project")
        if ("transport" in domains) add("bitwig_get_transport")
        if ("groove" in domains) add("bitwig_get_groove")
        if ("master_recording" in domains) add("bitwig_get_master_recording")
        if ("selected_clips" in domains) add("bitwig_get_selected_clips")
    }

    private fun startVuMeterSampling() {
        vuSamplingActive = true
        scheduleNextVuMeterSample()
    }

    private fun scheduleNextVuMeterSample() {
        if (!vuSamplingActive) return
        controllerHost.scheduleTask(
            {
                if (vuSamplingActive) {
                    try {
                        captureVuMeterFrame()
                    } catch (error: Throwable) {
                        reportError("vu-history", error)
                    } finally {
                        scheduleNextVuMeterSample()
                    }
                }
            },
            VU_HISTORY_SAMPLE_INTERVAL_MS,
        )
    }

    private fun captureVuMeterFrame() {
        val capturedAtMilliseconds = monotonicMilliseconds()
        val (master, tracks) = synchronized(projectStateLock) {
            val masterSnapshot = observedMasterTrack.takeIf {
                it.exists && it.channelId.isNotBlank()
            }?.let { state ->
                VuMeterChannelSnapshot(
                    channelId = state.channelId,
                    name = state.name,
                    level = vuMeterLevelSnapshot(
                        state.vuObservationMask,
                        state.vuPeakLeft,
                        state.vuPeakRight,
                        state.vuRmsLeft,
                        state.vuRmsRight,
                    ),
                )
            }
            val trackSnapshots = observedProjectTracks.mapNotNull { state ->
                state.takeIf { it.exists && it.channelId.isNotBlank() }?.let {
                    VuMeterChannelSnapshot(
                        observedBankIndex = state.index,
                        channelId = state.channelId,
                        name = state.name,
                        level = vuMeterLevelSnapshot(
                            state.vuObservationMask,
                            state.vuPeakLeft,
                            state.vuPeakRight,
                            state.vuRmsLeft,
                            state.vuRmsRight,
                        ),
                    )
                }
            }
            masterSnapshot to trackSnapshots
        }
        vuMeterHistory.append(capturedAtMilliseconds, master, tracks)
    }

    private fun vuMeterLevelSnapshot(
        observationMask: Int,
        peakLeft: Int,
        peakRight: Int,
        rmsLeft: Int,
        rmsRight: Int,
    ): VuMeterLevelSnapshot {
        val maximum = VU_RANGE - 1
        fun normalized(value: Int): Double = value.coerceIn(0, maximum).toDouble() / maximum
        return VuMeterLevelSnapshot(
            ready = observationMask == VU_FULLY_OBSERVED,
            peakLeft = peakLeft,
            peakRight = peakRight,
            rmsLeft = rmsLeft,
            rmsRight = rmsRight,
            peakLeftNormalized = normalized(peakLeft),
            peakRightNormalized = normalized(peakRight),
            rmsLeftNormalized = normalized(rmsLeft),
            rmsRightNormalized = normalized(rmsRight),
        )
    }

    private fun currentVuMeterHistorySnapshot(): VuMeterHistorySnapshot =
        vuMeterHistory.snapshot(monotonicMilliseconds())

    private fun currentSendTargetChangeFeedSnapshot(): SendTargetChangeFeedSnapshot =
        sendTargetChangeFeed.snapshot(monotonicMilliseconds())

    private fun currentProjectChangeFeedSnapshot(): ProjectChangeFeedSnapshot {
        val observationRevision = synchronized(projectStateLock) { projectObservationRevision }
        return projectChangeFeed.snapshot(monotonicMilliseconds(), observationRevision)
    }

    private fun monotonicMilliseconds(): Long =
        ((System.nanoTime() - extensionStartNanos) / 1_000_000L).coerceAtLeast(0)

    private fun publishSendTargetIfChanged(track: MutableProjectTrack, sendIndex: Int) {
        val send = track.sends[sendIndex]
        if (
            !track.exists || track.channelId.isBlank() || !send.exists ||
            send.targetObservationMask != SEND_TARGET_FULLY_OBSERVED
        ) {
            return
        }
        val current = SendTargetIdentitySnapshot(
            name = send.name,
            colorRed = send.targetColorRed,
            colorGreen = send.targetColorGreen,
            colorBlue = send.targetColorBlue,
        )
        if (
            send.targetPublished && send.publishedTrackChannelId == track.channelId &&
            send.lastPublishedIdentity == current
        ) {
            return
        }
        val revision = sendTargetChangeFeed.record(
            observedAtMilliseconds = monotonicMilliseconds(),
            kind = if (send.targetPublished) "target_changed" else "target_observed",
            trackIndex = track.index,
            trackChannelId = track.channelId,
            trackName = track.name,
            sendIndex = sendIndex,
            previous = send.lastPublishedIdentity.takeIf { send.targetPublished },
            current = current,
        )
        send.targetRevision = revision
        send.targetPublished = true
        send.publishedTrackChannelId = track.channelId
        send.lastPublishedIdentity = current
    }

    private fun retirePublishedSendTargets(track: MutableProjectTrack, kind: String) {
        track.sends.indices.forEach { sendIndex -> retirePublishedSendTarget(track, sendIndex, kind) }
    }

    private fun retirePublishedSendTarget(track: MutableProjectTrack, sendIndex: Int, kind: String) {
        val send = track.sends[sendIndex]
        if (!send.targetPublished) return
        sendTargetChangeFeed.record(
            observedAtMilliseconds = monotonicMilliseconds(),
            kind = kind,
            trackIndex = track.index,
            trackChannelId = send.publishedTrackChannelId.ifBlank { track.channelId },
            trackName = track.name,
            sendIndex = sendIndex,
            previous = send.lastPublishedIdentity,
            current = null,
        )
        send.resetTargetObservation()
    }

    private fun currentProjectSnapshot(): ProjectSnapshot = synchronized(projectStateLock) {
        val patternsTruncated = totalProjectSceneCount > PROJECT_SCENE_CAPACITY
        val tracks = observedProjectTracks.asSequence()
            .filter { it.exists }
            .map { state ->
                val patterns = state.patterns.mapIndexedNotNull { sceneIndex, pattern ->
                    if (pattern.hasContent) {
                        LauncherPatternSnapshot(
                            sceneIndex = sceneIndex,
                            name = pattern.name,
                            selected = pattern.selected,
                            playing = pattern.playing,
                            recording = pattern.recording,
                            playbackQueued = pattern.playbackQueued,
                            recordingQueued = pattern.recordingQueued,
                            stopQueued = pattern.stopQueued,
                            colorRed = pattern.colorRed,
                            colorGreen = pattern.colorGreen,
                            colorBlue = pattern.colorBlue,
                        )
                    } else {
                        null
                    }
                }
                val devices = state.devices.mapIndexedNotNull { deviceIndex, device ->
                    if (device.exists) {
                        ProjectDeviceSnapshot(
                            index = deviceIndex,
                            name = device.name,
                            presetName = device.presetName,
                            deviceType = device.deviceType,
                            position = device.position,
                            enabled = device.enabled,
                            plugin = device.plugin,
                            nested = device.nested,
                            hasLayers = device.hasLayers,
                            hasDrumPads = device.hasDrumPads,
                            windowOpen = device.windowOpen,
                            expanded = device.expanded,
                            macroSectionVisible = device.macroSectionVisible,
                            remoteControlsSectionVisible = device.remoteControlsSectionVisible,
                            parameterPageSectionVisible = device.parameterPageSectionVisible,
                        )
                    } else {
                        null
                    }
                }
                val instrumentDevices = devices.filter { it.deviceType.equals("instrument", ignoreCase = true) }
                val sends = state.sends.mapIndexedNotNull { sendIndex, send ->
                    if (send.exists) {
                        ProjectSendSnapshot(
                            index = sendIndex,
                            name = send.name,
                            valueNormalized = send.valueNormalized,
                            valueRaw = send.valueRaw,
                            valueDisplay = send.valueDisplay,
                            preFader = send.preFader,
                            mode = send.mode,
                            enabled = send.enabled,
                            targetIdentityReady =
                                send.targetObservationMask == SEND_TARGET_FULLY_OBSERVED,
                            targetColorRed = send.targetColorRed,
                            targetColorGreen = send.targetColorGreen,
                            targetColorBlue = send.targetColorBlue,
                            targetRevision = send.targetRevision,
                        )
                    } else {
                        null
                    }
                }
                val focus = state.parameterFocus
                val requestedDevice = focus.requestedDeviceIndex?.let { state.devices.getOrNull(it) }
                val focusReady = requestedDevice != null && requestedDevice.exists &&
                    focus.cursorDeviceExists && focus.cursorDevicePosition == requestedDevice.position &&
                    focus.cursorDeviceName == requestedDevice.name &&
                    focus.cursorDevicePresetName == requestedDevice.presetName &&
                    focus.selectedPageIndex == focus.requestedPageIndex
                val remoteParameters = focus.parameters.mapIndexedNotNull { parameterIndex, parameter ->
                    if (parameter.exists) {
                        ProjectRemoteControlSnapshot(
                            index = parameterIndex,
                            name = parameter.name,
                            valueNormalized = parameter.valueNormalized,
                            valueRaw = parameter.valueRaw,
                            valueDisplay = parameter.valueDisplay,
                            discreteValueCount = parameter.discreteValueCount,
                            discreteValueNames = parameter.discreteValueNames,
                            hasAutomation = parameter.hasAutomation,
                            modulatedValueNormalized = parameter.modulatedValueNormalized,
                            modulatedValueRaw = parameter.modulatedValueRaw,
                            modulatedValueDisplay = parameter.modulatedValueDisplay,
                        )
                    } else {
                        null
                    }
                }
                val directParameters = focus.directParameters
                    .drop(focus.directParameterStartIndex)
                    .take(DIRECT_PARAMETER_CAPACITY)
                    .mapIndexedNotNull { windowIndex, parameter ->
                    parameter.id.takeIf(String::isNotEmpty)?.let { id ->
                        ProjectDirectParameterSnapshot(
                            index = focus.directParameterStartIndex + windowIndex,
                            id = id,
                            name = parameter.name,
                            valueNormalized = parameter.valueNormalized,
                            valueDisplay = parameter.valueDisplay,
                        )
                    }
                }
                ProjectTrackSnapshot(
                    index = state.index,
                    position = state.position,
                    name = state.name,
                    trackType = state.trackType,
                    canHoldNoteData = state.canHoldNoteData,
                    canHoldAudioData = state.canHoldAudioData,
                    primaryDeviceExists = state.primaryDeviceExists,
                    primaryDeviceName = state.primaryDeviceName,
                    primaryDevicePresetName = state.primaryDevicePresetName,
                    primaryDeviceType = state.primaryDeviceType,
                    launcherPatternCount = patterns.size,
                    launcherPatterns = patterns,
                    launcherPatternsTruncated = patternsTruncated,
                    pitchNames = state.pitchNames.mapIndexedNotNull { pitch, name ->
                        name.takeIf(String::isNotBlank)?.let { TrackPitchNameSnapshot(pitch, it) }
                    },
                    playingNotesReady = state.playingNotesReady,
                    playingNotes = state.playingNotes,
                    deviceCount = state.totalDeviceCount,
                    deviceCapacity = PROJECT_DEVICE_CAPACITY,
                    devicesTruncated = state.totalDeviceCount > PROJECT_DEVICE_CAPACITY,
                    devices = devices,
                    instrumentDevices = instrumentDevices,
                    deviceParameterFocus = ProjectDeviceParameterFocusSnapshot(
                        requestedDeviceIndex = focus.requestedDeviceIndex,
                        requestedPageIndex = focus.requestedPageIndex,
                        ready = focusReady,
                        cursorDeviceExists = focus.cursorDeviceExists,
                        cursorDevicePosition = focus.cursorDevicePosition,
                        cursorDeviceName = focus.cursorDeviceName,
                        cursorDevicePresetName = focus.cursorDevicePresetName,
                        cursorDeviceType = focus.cursorDeviceType,
                        sampleName = focus.sampleName,
                        hasSlots = focus.hasSlots,
                        slotNames = focus.slotNames,
                        chainSelector = deviceChainSelectorSnapshot(focus.chainSelector),
                        selectedPageIndex = focus.selectedPageIndex,
                        selectedPageName = focus.selectedPageName,
                        pageCount = focus.pageCount,
                        pageNames = focus.pageNames,
                        parameterCapacity = DEVICE_REMOTE_CONTROL_CAPACITY,
                        parameters = remoteParameters,
                        directParametersReady = focus.directParametersReady,
                        directParameterCount = focus.directParameterCount,
                        directParameterStartIndex = focus.directParameterStartIndex,
                        directParameterCapacity = DIRECT_PARAMETER_CAPACITY,
                        directParametersTruncated = focus.directParameterCount > directParameters.size,
                        directParameterDisplayCapacity = DIRECT_PARAMETER_DISPLAY_CAPACITY,
                        directParameters = directParameters,
                        presetCategory = focus.presetCategory,
                        presetCreator = focus.presetCreator,
                        presetNamesReady = focus.presetNamesReady,
                        presetNameCount = focus.presetNameCount,
                        presetNamesTruncated = focus.presetNameCount > PRESET_CATALOG_CAPACITY,
                        presetNames = focus.presetNames,
                        presetCategoriesReady = focus.presetCategoriesReady,
                        presetCategoryCount = focus.presetCategoryCount,
                        presetCategoriesTruncated = focus.presetCategoryCount > PRESET_CATALOG_CAPACITY,
                        presetCategories = focus.presetCategories,
                        presetCreatorsReady = focus.presetCreatorsReady,
                        presetCreatorCount = focus.presetCreatorCount,
                        presetCreatorsTruncated = focus.presetCreatorCount > PRESET_CATALOG_CAPACITY,
                        presetCreators = focus.presetCreators,
                        layers = nestedChannelBankSnapshot(focus.layers),
                        drumPads = nestedChannelBankSnapshot(focus.drumPads),
                        nestedDeviceParameterFocus = nestedDeviceParameterFocusSnapshot(focus, focusReady),
                    ),
                    sendCount = state.totalSendCount,
                    sendCapacity = PROJECT_SEND_CAPACITY,
                    sendsTruncated = state.totalSendCount > PROJECT_SEND_CAPACITY,
                    sends = sends,
                    observedBankIndex = state.index,
                    channelId = state.channelId,
                    channelIndex = state.channelIndex,
                    isGroup = state.isGroup,
                    isGroupExpanded = state.isGroupExpanded,
                    selectedInEditor = state.selectedInEditor,
                    selectedInMixer = state.selectedInMixer,
                    parentChannelId = state.parentChannelId.takeIf { state.parentExists && it.isNotBlank() },
                    parentName = state.parentName.takeIf { state.parentExists && it.isNotBlank() },
                    activated = state.activated,
                    volumeNormalized = state.volumeNormalized,
                    volumeRaw = state.volumeRaw,
                    volumeDisplay = state.volumeDisplay,
                    panNormalized = state.panNormalized,
                    panRaw = state.panRaw,
                    panDisplay = state.panDisplay,
                    muted = state.muted,
                    soloed = state.soloed,
                    armed = state.armed,
                    colorRed = state.colorRed,
                    colorGreen = state.colorGreen,
                    colorBlue = state.colorBlue,
                    monitoring = state.monitoring,
                    monitorMode = state.monitorMode,
                    crossFadeMode = state.crossFadeMode,
                    effectTrackPreFader = state.effectTrackPreFader,
                    hasNoteInputSelected = state.hasNoteInputSelected,
                    hasAudioInputSelected = state.hasAudioInputSelected,
                    mutedBySolo = state.mutedBySolo,
                    launcherStopped = state.launcherStopped,
                    launcherQueuedForStop = state.launcherQueuedForStop,
                    vuRange = VU_RANGE,
                    vuPeakLeft = state.vuPeakLeft,
                    vuPeakRight = state.vuPeakRight,
                    vuRmsLeft = state.vuRmsLeft,
                    vuRmsRight = state.vuRmsRight,
                    vuObservationReady = state.vuObservationMask == VU_FULLY_OBSERVED,
                )
            }
            .toList()
        val scenes = observedProjectScenes.asSequence()
            .filter { it.exists }
            .map { state ->
                ProjectSceneSnapshot(
                    observedBankIndex = state.index,
                    position = state.position,
                    name = state.name,
                    clipCount = state.clipCount,
                    colorRed = state.colorRed,
                    colorGreen = state.colorGreen,
                    colorBlue = state.colorBlue,
                    selectedInEditor = state.selectedInEditor,
                )
            }
            .toList()
        val cueMarkers = observedCueMarkers.asSequence()
            .filter { it.exists }
            .map { state ->
                ProjectCueMarkerSnapshot(
                    observedBankIndex = state.index,
                    name = state.name,
                    positionBeats = state.positionBeats,
                    colorRed = state.colorRed,
                    colorGreen = state.colorGreen,
                    colorBlue = state.colorBlue,
                )
            }
            .toList()
        val masterDevices = observedMasterTrack.devices.mapIndexedNotNull { deviceIndex, device ->
            if (!device.exists) return@mapIndexedNotNull null
            ProjectDeviceSnapshot(
                index = deviceIndex,
                name = device.name,
                presetName = device.presetName,
                deviceType = device.deviceType,
                position = device.position,
                enabled = device.enabled,
                plugin = device.plugin,
                nested = device.nested,
                hasLayers = device.hasLayers,
                hasDrumPads = device.hasDrumPads,
                windowOpen = device.windowOpen,
                expanded = device.expanded,
                macroSectionVisible = device.macroSectionVisible,
                remoteControlsSectionVisible = device.remoteControlsSectionVisible,
                parameterPageSectionVisible = device.parameterPageSectionVisible,
            )
        }
        val masterFocus = observedMasterTrack.parameterFocus
        val requestedMasterDevice = masterFocus.requestedDeviceIndex?.let {
            observedMasterTrack.devices.getOrNull(it)
        }
        val masterFocusReady = requestedMasterDevice != null && requestedMasterDevice.exists &&
            masterFocus.cursorDeviceExists && masterFocus.cursorDevicePosition == requestedMasterDevice.position &&
            masterFocus.cursorDeviceName == requestedMasterDevice.name &&
            masterFocus.cursorDevicePresetName == requestedMasterDevice.presetName &&
            masterFocus.selectedPageIndex == masterFocus.requestedPageIndex
        val masterRemoteParameters = masterFocus.parameters.mapIndexedNotNull { parameterIndex, parameter ->
            if (!parameter.exists) return@mapIndexedNotNull null
            ProjectRemoteControlSnapshot(
                index = parameterIndex,
                name = parameter.name,
                valueNormalized = parameter.valueNormalized,
                valueRaw = parameter.valueRaw,
                valueDisplay = parameter.valueDisplay,
                discreteValueCount = parameter.discreteValueCount,
                discreteValueNames = parameter.discreteValueNames,
                hasAutomation = parameter.hasAutomation,
                modulatedValueNormalized = parameter.modulatedValueNormalized,
                modulatedValueRaw = parameter.modulatedValueRaw,
                modulatedValueDisplay = parameter.modulatedValueDisplay,
            )
        }
        val masterDirectParameters = masterFocus.directParameters
            .drop(masterFocus.directParameterStartIndex)
            .take(DIRECT_PARAMETER_CAPACITY)
            .mapIndexedNotNull { windowIndex, parameter ->
                parameter.id.takeIf(String::isNotEmpty)?.let { id ->
                    ProjectDirectParameterSnapshot(
                        index = masterFocus.directParameterStartIndex + windowIndex,
                        id = id,
                        name = parameter.name,
                        valueNormalized = parameter.valueNormalized,
                        valueDisplay = parameter.valueDisplay,
                    )
                }
            }
        ProjectSnapshot(
            ready = projectReady,
            scenesReady = projectScenesReady,
            projectName = projectName,
            modified = projectModified,
            canUndo = projectCanUndo,
            canRedo = projectCanRedo,
            cueVolumeNormalized = projectCueVolumeNormalized,
            cueVolumeRaw = projectCueVolumeRaw,
            cueVolumeDisplay = projectCueVolumeDisplay,
            cueMixNormalized = projectCueMixNormalized,
            cueMixRaw = projectCueMixRaw,
            cueMixDisplay = projectCueMixDisplay,
            hasSoloedTracks = projectHasSoloedTracks,
            hasMutedTracks = projectHasMutedTracks,
            hasArmedTracks = projectHasArmedTracks,
            totalTrackCount = totalProjectTrackCount,
            totalSceneCount = totalProjectSceneCount,
            trackScrollPosition = projectTrackScrollPosition,
            sceneScrollPosition = projectSceneScrollPosition,
            trackCapacity = PROJECT_TRACK_CAPACITY,
            sceneCapacity = PROJECT_SCENE_CAPACITY,
            tracksBeforeWindow = projectTrackScrollPosition > 0,
            tracksAfterWindow = projectTrackScrollPosition + PROJECT_TRACK_CAPACITY < totalProjectTrackCount,
            scenesBeforeWindow = projectSceneScrollPosition > 0,
            scenesAfterWindow = projectSceneScrollPosition + PROJECT_SCENE_CAPACITY < totalProjectSceneCount,
            tracksTruncated = totalProjectTrackCount > PROJECT_TRACK_CAPACITY,
            scenesTruncated = totalProjectSceneCount > PROJECT_SCENE_CAPACITY,
            cueMarkersReady = cueMarkersReady,
            totalCueMarkerCount = totalCueMarkerCount,
            cueMarkerScrollPosition = cueMarkerScrollPosition,
            cueMarkerCapacity = CUE_MARKER_CAPACITY,
            cueMarkersTruncated = totalCueMarkerCount > CUE_MARKER_CAPACITY,
            projectObservationRevision = projectObservationRevision,
            projectChangeRevision = projectChangeFeed.latestRevision(),
            sendTargetRevision = sendTargetChangeFeed.latestRevision(),
            arrangerClipEnumerationSupported = false,
            rootTrackGroup = trackGroupViewSnapshot(observedRootTrackGroup),
            shownTopLevelTrackGroup = trackGroupViewSnapshot(observedShownTopLevelTrackGroup),
            masterRecording = masterRecordingSnapshot,
            trackNoteAuditionSession = trackNoteAuditionSession,
            master = MasterTrackSnapshot(
                ready = observedMasterTrack.exists && observedMasterTrack.channelId.isNotBlank(),
                exists = observedMasterTrack.exists,
                channelId = observedMasterTrack.channelId,
                channelIndex = observedMasterTrack.channelIndex,
                name = observedMasterTrack.name,
                activated = observedMasterTrack.activated,
                volumeNormalized = observedMasterTrack.volumeNormalized,
                volumeRaw = observedMasterTrack.volumeRaw,
                volumeDisplay = observedMasterTrack.volumeDisplay,
                panNormalized = observedMasterTrack.panNormalized,
                panRaw = observedMasterTrack.panRaw,
                panDisplay = observedMasterTrack.panDisplay,
                muted = observedMasterTrack.muted,
                soloed = observedMasterTrack.soloed,
                mutedBySolo = observedMasterTrack.mutedBySolo,
                colorRed = observedMasterTrack.colorRed,
                colorGreen = observedMasterTrack.colorGreen,
                colorBlue = observedMasterTrack.colorBlue,
                vuRange = VU_RANGE,
                vuPeakLeft = observedMasterTrack.vuPeakLeft,
                vuPeakRight = observedMasterTrack.vuPeakRight,
                vuRmsLeft = observedMasterTrack.vuRmsLeft,
                vuRmsRight = observedMasterTrack.vuRmsRight,
                vuObservationReady = observedMasterTrack.vuObservationMask == VU_FULLY_OBSERVED,
                deviceCount = observedMasterTrack.totalDeviceCount,
                deviceCapacity = PROJECT_DEVICE_CAPACITY,
                devicesTruncated = observedMasterTrack.totalDeviceCount > PROJECT_DEVICE_CAPACITY,
                devices = masterDevices,
                deviceParameterFocus = ProjectDeviceParameterFocusSnapshot(
                    requestedDeviceIndex = masterFocus.requestedDeviceIndex,
                    requestedPageIndex = masterFocus.requestedPageIndex,
                    ready = masterFocusReady,
                    cursorDeviceExists = masterFocus.cursorDeviceExists,
                    cursorDevicePosition = masterFocus.cursorDevicePosition,
                    cursorDeviceName = masterFocus.cursorDeviceName,
                    cursorDevicePresetName = masterFocus.cursorDevicePresetName,
                    cursorDeviceType = masterFocus.cursorDeviceType,
                    sampleName = masterFocus.sampleName,
                    hasSlots = masterFocus.hasSlots,
                    slotNames = masterFocus.slotNames,
                    chainSelector = deviceChainSelectorSnapshot(masterFocus.chainSelector),
                    selectedPageIndex = masterFocus.selectedPageIndex,
                    selectedPageName = masterFocus.selectedPageName,
                    pageCount = masterFocus.pageCount,
                    pageNames = masterFocus.pageNames,
                    parameterCapacity = DEVICE_REMOTE_CONTROL_CAPACITY,
                    parameters = masterRemoteParameters,
                    directParametersReady = masterFocus.directParametersReady,
                    directParameterCount = masterFocus.directParameterCount,
                    directParameterStartIndex = masterFocus.directParameterStartIndex,
                    directParameterCapacity = DIRECT_PARAMETER_CAPACITY,
                    directParametersTruncated = masterFocus.directParameterCount > masterDirectParameters.size,
                    directParameterDisplayCapacity = DIRECT_PARAMETER_DISPLAY_CAPACITY,
                    directParameters = masterDirectParameters,
                    presetCategory = masterFocus.presetCategory,
                    presetCreator = masterFocus.presetCreator,
                    presetNamesReady = masterFocus.presetNamesReady,
                    presetNameCount = masterFocus.presetNameCount,
                    presetNamesTruncated = masterFocus.presetNameCount > PRESET_CATALOG_CAPACITY,
                    presetNames = masterFocus.presetNames,
                    presetCategoriesReady = masterFocus.presetCategoriesReady,
                    presetCategoryCount = masterFocus.presetCategoryCount,
                    presetCategoriesTruncated = masterFocus.presetCategoryCount > PRESET_CATALOG_CAPACITY,
                    presetCategories = masterFocus.presetCategories,
                    presetCreatorsReady = masterFocus.presetCreatorsReady,
                    presetCreatorCount = masterFocus.presetCreatorCount,
                    presetCreatorsTruncated = masterFocus.presetCreatorCount > PRESET_CATALOG_CAPACITY,
                    presetCreators = masterFocus.presetCreators,
                    layers = nestedChannelBankSnapshot(masterFocus.layers),
                    drumPads = nestedChannelBankSnapshot(masterFocus.drumPads),
                    nestedDeviceParameterFocus =
                        nestedDeviceParameterFocusSnapshot(masterFocus, masterFocusReady),
                ),
                popupBrowser = popupBrowserSnapshot(),
            ),
            tracks = tracks,
            scenes = scenes,
            cueMarkers = cueMarkers,
            popupBrowser = popupBrowserSnapshot(),
        )
    }

    private fun popupBrowserSnapshot(): PopupBrowserSnapshot = PopupBrowserSnapshot(
        exists = popupBrowserState.exists,
        openRequestPending = popupBrowserState.openRequestPending,
        title = popupBrowserState.title,
        contentTypeNames = popupBrowserState.contentTypeNames,
        selectedContentTypeIndex = popupBrowserState.selectedContentTypeIndex,
        selectedContentTypeName = popupBrowserState.selectedContentTypeName,
        canAudition = popupBrowserState.canAudition,
        shouldAudition = popupBrowserState.shouldAudition,
        context = popupBrowserState.context,
        columns = popupBrowserState.columns.values.map(::popupBrowserColumnSnapshot),
        results = popupBrowserColumnSnapshot(popupBrowserState.results),
    )

    private fun popupBrowserColumnSnapshot(state: MutablePopupBrowserColumn): PopupBrowserColumnSnapshot {
        val items = state.items.mapIndexedNotNull { itemIndex, item ->
            if (!item.exists) return@mapIndexedNotNull null
            PopupBrowserItemSnapshot(itemIndex, item.name, item.selected)
        }
        val wildcard = state.wildcard.takeIf { state.hasWildcard && it.exists }?.let {
            PopupBrowserItemSnapshot(-1, it.name, it.selected)
        }
        return PopupBrowserColumnSnapshot(
            key = state.key.name.lowercase(),
            name = state.name,
            ready = state.ready,
            scrollPosition = state.scrollPosition,
            itemCount = state.itemCount,
            itemCapacity = state.items.size,
            itemsTruncated = state.itemCount > state.items.size,
            wildcard = wildcard,
            items = items,
        )
    }

    private fun nestedChannelBankSnapshot(state: MutableNestedChannelBank): ProjectNestedChannelBankSnapshot {
        val channels = state.channels.mapIndexedNotNull { channelBankIndex, channel ->
            if (!channel.exists) return@mapIndexedNotNull null
            val devices = channel.devices.mapIndexedNotNull { deviceIndex, device ->
                if (!device.exists) return@mapIndexedNotNull null
                ProjectDeviceSnapshot(
                    index = deviceIndex,
                    name = device.name,
                    presetName = device.presetName,
                    deviceType = device.deviceType,
                    position = device.position,
                    enabled = device.enabled,
                    plugin = device.plugin,
                    nested = device.nested,
                    hasLayers = device.hasLayers,
                    hasDrumPads = device.hasDrumPads,
                    windowOpen = device.windowOpen,
                    expanded = device.expanded,
                    macroSectionVisible = device.macroSectionVisible,
                    remoteControlsSectionVisible = device.remoteControlsSectionVisible,
                    parameterPageSectionVisible = device.parameterPageSectionVisible,
                )
            }
            ProjectNestedChannelSnapshot(
                observedBankIndex = channelBankIndex,
                channelIndex = channel.channelIndex,
                channelId = channel.channelId,
                name = channel.name,
                activated = channel.activated,
                volumeNormalized = channel.volumeNormalized,
                volumeRaw = channel.volumeRaw,
                volumeDisplay = channel.volumeDisplay,
                panNormalized = channel.panNormalized,
                panRaw = channel.panRaw,
                panDisplay = channel.panDisplay,
                muted = channel.muted,
                soloed = channel.soloed,
                deviceCount = channel.deviceCount,
                deviceScrollPosition = channel.deviceScrollPosition,
                deviceCapacity = NESTED_DEVICE_CAPACITY,
                devicesTruncated = channel.deviceCount > NESTED_DEVICE_CAPACITY,
                devices = devices,
            )
        }
        return ProjectNestedChannelBankSnapshot(
            initialized = state.initialized,
            ready = state.ready,
            scrollPosition = state.scrollPosition,
            channelCount = state.channelCount,
            channelCapacity = NESTED_CHANNEL_CAPACITY,
            channelsTruncated = state.channelCount > NESTED_CHANNEL_CAPACITY,
            nestedDeviceCapacity = NESTED_DEVICE_CAPACITY,
            channels = channels,
        )
    }

    private fun nestedDeviceParameterFocusSnapshot(
        parentFocus: MutableDeviceParameterFocus,
        parentFocusReady: Boolean,
    ): ProjectNestedDeviceParameterFocusSnapshot {
        val focus = parentFocus.nestedDeviceParameterFocus
        val bank = when (focus.requestedKind) {
            DeviceNestedBankKind.LAYERS -> parentFocus.layers
            DeviceNestedBankKind.DRUM_PADS -> parentFocus.drumPads
            null -> null
        }
        val channel = focus.requestedNestedChannelBankIndex?.let { bank?.channels?.getOrNull(it) }
        val device = focus.requestedNestedDeviceBankIndex?.let { channel?.devices?.getOrNull(it) }
        val ready = parentFocusReady && !focus.focusRequestPending &&
            focus.requestedParentDeviceIndex == parentFocus.requestedDeviceIndex &&
            channel != null && channel.exists &&
            channel.channelId == focus.requestedNestedChannelId &&
            channel.name == focus.requestedNestedChannelName &&
            device != null && device.exists &&
            focus.cursorDeviceExists &&
            focus.cursorDevicePosition == device.position &&
            focus.cursorDeviceName == device.name &&
            focus.cursorDevicePresetName == device.presetName &&
            focus.selectedPageIndex == focus.requestedPageIndex
        val remoteParameters = focus.parameters.mapIndexedNotNull { parameterIndex, parameter ->
            if (!parameter.exists) return@mapIndexedNotNull null
            ProjectRemoteControlSnapshot(
                index = parameterIndex,
                name = parameter.name,
                valueNormalized = parameter.valueNormalized,
                valueRaw = parameter.valueRaw,
                valueDisplay = parameter.valueDisplay,
                discreteValueCount = parameter.discreteValueCount,
                discreteValueNames = parameter.discreteValueNames,
                hasAutomation = parameter.hasAutomation,
                modulatedValueNormalized = parameter.modulatedValueNormalized,
                modulatedValueRaw = parameter.modulatedValueRaw,
                modulatedValueDisplay = parameter.modulatedValueDisplay,
            )
        }
        val directParameters = focus.directParameters
            .drop(focus.directParameterStartIndex)
            .take(DIRECT_PARAMETER_CAPACITY)
            .mapIndexedNotNull { windowIndex, parameter ->
                parameter.id.takeIf(String::isNotEmpty)?.let { id ->
                    ProjectDirectParameterSnapshot(
                        index = focus.directParameterStartIndex + windowIndex,
                        id = id,
                        name = parameter.name,
                        valueNormalized = parameter.valueNormalized,
                        valueDisplay = parameter.valueDisplay,
                    )
                }
            }
        return ProjectNestedDeviceParameterFocusSnapshot(
            requestedParentDeviceIndex = focus.requestedParentDeviceIndex,
            requestedKind = focus.requestedKind?.name?.lowercase(),
            requestedNestedChannelBankIndex = focus.requestedNestedChannelBankIndex,
            requestedNestedChannelId = focus.requestedNestedChannelId,
            requestedNestedChannelName = focus.requestedNestedChannelName,
            requestedNestedDeviceBankIndex = focus.requestedNestedDeviceBankIndex,
            focusRequestPending = focus.focusRequestPending,
            ready = ready,
            cursorDeviceExists = focus.cursorDeviceExists,
            cursorDevicePosition = focus.cursorDevicePosition,
            cursorDeviceName = focus.cursorDeviceName,
            cursorDevicePresetName = focus.cursorDevicePresetName,
            cursorDeviceType = focus.cursorDeviceType,
            sampleName = focus.sampleName,
            hasSlots = focus.hasSlots,
            slotNames = focus.slotNames,
            chainSelector = deviceChainSelectorSnapshot(focus.chainSelector),
            requestedPageIndex = focus.requestedPageIndex,
            selectedPageIndex = focus.selectedPageIndex,
            selectedPageName = focus.selectedPageName,
            pageCount = focus.pageCount,
            pageNames = focus.pageNames,
            parameterCapacity = DEVICE_REMOTE_CONTROL_CAPACITY,
            parameters = remoteParameters,
            directParametersReady = focus.directParametersReady,
            directParameterCount = focus.directParameterCount,
            directParameterStartIndex = focus.directParameterStartIndex,
            directParameterCapacity = DIRECT_PARAMETER_CAPACITY,
            directParametersTruncated = focus.directParameterCount > directParameters.size,
            directParameterDisplayCapacity = DIRECT_PARAMETER_DISPLAY_CAPACITY,
            directParameters = directParameters,
            presetCategory = focus.presetCategory,
            presetCreator = focus.presetCreator,
            presetNamesReady = focus.presetNamesReady,
            presetNameCount = focus.presetNameCount,
            presetNamesTruncated = focus.presetNameCount > PRESET_CATALOG_CAPACITY,
            presetNames = focus.presetNames,
            presetCategoriesReady = focus.presetCategoriesReady,
            presetCategoryCount = focus.presetCategoryCount,
            presetCategoriesTruncated = focus.presetCategoryCount > PRESET_CATALOG_CAPACITY,
            presetCategories = focus.presetCategories,
            presetCreatorsReady = focus.presetCreatorsReady,
            presetCreatorCount = focus.presetCreatorCount,
            presetCreatorsTruncated = focus.presetCreatorCount > PRESET_CATALOG_CAPACITY,
            presetCreators = focus.presetCreators,
        )
    }

    private fun deviceChainSelectorSnapshot(
        state: MutableDeviceChainSelector,
    ): ProjectDeviceChainSelectorSnapshot = ProjectDeviceChainSelectorSnapshot(
        exists = state.exists,
        chainCount = state.chainCount,
        activeChainIndex = state.activeChainIndex,
        activeChainExists = state.activeChainExists,
        activeChainChannelId = state.activeChainChannelId,
        activeChainName = state.activeChainName,
    )

    private fun updateProjectState(update: () -> Unit) {
        synchronized(projectStateLock) {
            update()
            projectObservationRevision++
        }
    }

    private fun updateVuState(update: () -> Unit) {
        synchronized(projectStateLock) { update() }
    }

    private fun markProjectObservation() {
        synchronized(projectStateLock) { projectObservationRevision++ }
    }

    private fun updateTransport(update: TransportSnapshot.() -> TransportSnapshot) {
        transportSnapshot = transportSnapshot.update()
        markProjectObservation()
    }

    private fun requireTransportNavigation(request: TransportNavigationRequest): TransportSnapshot {
        val state = transportSnapshot
        check(state.playing == request.expectedPlaying) {
            "Transport playing state mismatch: expected ${request.expectedPlaying} but found ${state.playing}"
        }
        check(state.recording == request.expectedRecording) {
            "Transport recording state mismatch: expected ${request.expectedRecording} but found ${state.recording}"
        }
        check(!state.recording) { "Transport navigation is not allowed while recording" }
        check(
            kotlin.math.abs(state.positionBeats - request.expectedPositionBeats) <=
                TRANSPORT_POSITION_TOLERANCE,
        ) {
            "Transport position mismatch: expected ${request.expectedPositionBeats} but found ${state.positionBeats}"
        }
        check(
            kotlin.math.abs(state.playStartPositionBeats - request.expectedPlayStartPositionBeats) <=
                TRANSPORT_POSITION_TOLERANCE,
        ) {
            "Transport play-start position mismatch: expected ${request.expectedPlayStartPositionBeats} but found " +
                state.playStartPositionBeats
        }
        return state
    }

    private fun updateMasterRecording(update: MasterRecordingSnapshot.() -> MasterRecordingSnapshot) {
        synchronized(masterRecordingStateLock) {
            masterRecordingSnapshot = masterRecordingSnapshot.update()
        }
        markProjectObservation()
    }

    private fun updateClipSelection(update: ClipSelectionSnapshot.() -> ClipSelectionSnapshot) {
        clipSelectionSnapshot = clipSelectionSnapshot.update()
        markProjectObservation()
    }

    private fun currentClipSelectionSnapshot(): ClipSelectionSnapshot {
        val base = clipSelectionSnapshot
        return synchronized(clipNoteStateLock) {
            base.copy(
                launcherProperties = clipPropertiesWithObservedNotes(
                    base.launcherProperties,
                    observedLauncherNotes,
                ),
                arrangerProperties = clipPropertiesWithObservedNotes(
                    base.arrangerProperties,
                    observedArrangerNotes,
                ),
            )
        }
    }

    private fun clipPropertiesWithObservedNotes(
        properties: ClipPropertiesSnapshot,
        observed: MutableObservedClipNotes,
    ): ClipPropertiesSnapshot {
        val noteGridWindowMayExcludeNotes =
            properties.canScrollStepsBackwards || properties.canScrollStepsForwards
        return properties.copy(
            noteGridStepSizeBeats = observed.stepSizeBeats,
            noteGridStepCapacity = CLIP_GRID_STEPS,
            noteGridStartStep = 0,
            noteGridEndStepExclusive = CLIP_GRID_STEPS,
            noteGridWindowMayExcludeNotes = noteGridWindowMayExcludeNotes,
            observedNoteCount = observed.notes.size,
            notesTruncated = observed.truncated || noteGridWindowMayExcludeNotes,
            notes = observed.notes.values.sortedWith(
                compareBy<ClipNoteSnapshot> { it.step }.thenBy { it.pitch }.thenBy { it.channel },
            ),
        )
    }

    private fun updateClipProperties(
        target: ClipTarget,
        update: ClipPropertiesSnapshot.() -> ClipPropertiesSnapshot,
    ) {
        updateClipSelection {
            when (target) {
                ClipTarget.LAUNCHER -> copy(launcherProperties = launcherProperties.update())
                ClipTarget.ARRANGER -> copy(arrangerProperties = arrangerProperties.update())
            }
        }
    }

    private data class PendingResponse(
        val connection: RemoteConnection,
        val payload: ByteArray,
    )

    private class MutableLauncherPattern(
        var hasContent: Boolean = false,
        var name: String = "",
        var selected: Boolean = false,
        var playing: Boolean = false,
        var recording: Boolean = false,
        var playbackQueued: Boolean = false,
        var recordingQueued: Boolean = false,
        var stopQueued: Boolean = false,
        var colorRed: Float = 0f,
        var colorGreen: Float = 0f,
        var colorBlue: Float = 0f,
    )

    private data class ObservedNoteKey(
        val channel: Int,
        val step: Int,
        val pitch: Int,
    )

    private class MutableObservedClipNotes(
        var stepSizeBeats: Double = DEFAULT_CLIP_STEP_SIZE_BEATS,
        var truncated: Boolean = false,
        val notes: LinkedHashMap<ObservedNoteKey, ClipNoteSnapshot> = linkedMapOf(),
    )

    private class MutableProjectScene(
        val index: Int,
        var exists: Boolean = false,
        var position: Int = -1,
        var name: String = "",
        var clipCount: Int = 0,
        var colorRed: Float = 0f,
        var colorGreen: Float = 0f,
        var colorBlue: Float = 0f,
        var selectedInEditor: Boolean = false,
    )

    private class MutableCueMarker(
        val index: Int,
        var exists: Boolean = false,
        var name: String = "",
        var positionBeats: Double = 0.0,
        var colorRed: Float = 0.0f,
        var colorGreen: Float = 0.0f,
        var colorBlue: Float = 0.0f,
    ) {
        fun resetObservations() {
            name = ""
            positionBeats = 0.0
            colorRed = 0.0f
            colorGreen = 0.0f
            colorBlue = 0.0f
        }
    }

    private class MutableProjectDevice(
        var exists: Boolean = false,
        var position: Int = -1,
        var name: String = "",
        var presetName: String = "",
        var deviceType: String = "",
        var enabled: Boolean = true,
        var plugin: Boolean = false,
        var nested: Boolean = false,
        var hasLayers: Boolean = false,
        var hasDrumPads: Boolean = false,
        var windowOpen: Boolean = false,
        var expanded: Boolean = false,
        var macroSectionVisible: Boolean = false,
        var remoteControlsSectionVisible: Boolean = false,
        var parameterPageSectionVisible: Boolean = false,
    ) {
        fun resetObservations() {
            exists = false
            position = -1
            name = ""
            presetName = ""
            deviceType = ""
            enabled = true
            plugin = false
            nested = false
            hasLayers = false
            hasDrumPads = false
            windowOpen = false
            expanded = false
            macroSectionVisible = false
            remoteControlsSectionVisible = false
            parameterPageSectionVisible = false
        }
    }

    private class MutableRemoteControl(
        var exists: Boolean = false,
        var name: String = "",
        var valueNormalized: Double = 0.0,
        var valueRaw: Double = 0.0,
        var valueDisplay: String = "",
        var discreteValueCount: Int = 0,
        var discreteValueNames: List<String> = emptyList(),
        var hasAutomation: Boolean = false,
        var modulatedValueNormalized: Double = 0.0,
        var modulatedValueRaw: Double = 0.0,
        var modulatedValueDisplay: String = "",
    )

    private class MutableDirectParameter(
        var id: String = "",
        var name: String = "",
        var valueNormalized: Double? = null,
        var valueDisplay: String? = null,
    )

    private class MutableNestedChannel(
        var exists: Boolean = false,
        var channelIndex: Int = -1,
        var channelId: String = "",
        var name: String = "",
        var activated: Boolean = false,
        var volumeNormalized: Double = 0.0,
        var volumeRaw: Double = 0.0,
        var volumeDisplay: String = "",
        var panNormalized: Double = 0.0,
        var panRaw: Double = 0.0,
        var panDisplay: String = "",
        var muted: Boolean = false,
        var soloed: Boolean = false,
        var deviceCount: Int = 0,
        var deviceScrollPosition: Int = 0,
        val devices: Array<MutableProjectDevice> =
            Array(NESTED_DEVICE_CAPACITY) { MutableProjectDevice() },
    ) {
        fun resetObservations() {
            exists = false
            channelIndex = -1
            channelId = ""
            name = ""
            activated = false
            volumeNormalized = 0.0
            volumeRaw = 0.0
            volumeDisplay = ""
            panNormalized = 0.0
            panRaw = 0.0
            panDisplay = ""
            muted = false
            soloed = false
            deviceCount = 0
            deviceScrollPosition = 0
            devices.forEach { it.resetObservations() }
        }
    }

    private class MutableNestedChannelBank(
        var initialized: Boolean = false,
        var ready: Boolean = false,
        var scrollPosition: Int = 0,
        var channelCount: Int = 0,
        val channels: Array<MutableNestedChannel> =
            Array(NESTED_CHANNEL_CAPACITY) { MutableNestedChannel() },
    ) {
        fun resetObservations() {
            ready = false
            scrollPosition = 0
            channelCount = 0
            channels.forEach { it.resetObservations() }
        }
    }

    private class MutablePopupBrowserItem(
        var exists: Boolean = false,
        var name: String = "",
        var selected: Boolean = false,
    ) {
        fun resetObservations() {
            exists = false
            name = ""
            selected = false
        }
    }

    private class MutablePopupBrowserColumn(
        val key: PopupBrowserColumn,
        capacity: Int,
        val hasWildcard: Boolean,
        var name: String = "",
        var ready: Boolean = false,
        var scrollPosition: Int = 0,
        var itemCount: Int = 0,
        val wildcard: MutablePopupBrowserItem = MutablePopupBrowserItem(),
        val items: Array<MutablePopupBrowserItem> = Array(capacity) { MutablePopupBrowserItem() },
    ) {
        fun resetObservations() {
            ready = false
            scrollPosition = 0
            itemCount = 0
            wildcard.resetObservations()
            items.forEach { it.resetObservations() }
        }
    }

    private class MutablePopupBrowser(
        var exists: Boolean = false,
        var openRequestPending: Boolean = false,
        var title: String = "",
        var contentTypeNames: List<String> = emptyList(),
        var selectedContentTypeIndex: Int = -1,
        var selectedContentTypeName: String = "",
        var canAudition: Boolean = false,
        var shouldAudition: Boolean = false,
        var context: PopupBrowserContextSnapshot? = null,
        val columns: LinkedHashMap<PopupBrowserColumn, MutablePopupBrowserColumn> = linkedMapOf(
            PopupBrowserColumn.SMART_COLLECTION to filterColumn(PopupBrowserColumn.SMART_COLLECTION),
            PopupBrowserColumn.LOCATION to filterColumn(PopupBrowserColumn.LOCATION),
            PopupBrowserColumn.DEVICE to filterColumn(PopupBrowserColumn.DEVICE),
            PopupBrowserColumn.CATEGORY to filterColumn(PopupBrowserColumn.CATEGORY),
            PopupBrowserColumn.TAG to filterColumn(PopupBrowserColumn.TAG),
            PopupBrowserColumn.DEVICE_TYPE to filterColumn(PopupBrowserColumn.DEVICE_TYPE),
            PopupBrowserColumn.FILE_TYPE to filterColumn(PopupBrowserColumn.FILE_TYPE),
            PopupBrowserColumn.CREATOR to filterColumn(PopupBrowserColumn.CREATOR),
        ),
        val results: MutablePopupBrowserColumn = MutablePopupBrowserColumn(
            PopupBrowserColumn.RESULTS,
            POPUP_BROWSER_RESULT_CAPACITY,
            false,
        ),
    ) {
        fun beginOpen(context: PopupBrowserContextSnapshot) {
            openRequestPending = true
            this.context = context
            title = ""
            contentTypeNames = emptyList()
            selectedContentTypeIndex = -1
            selectedContentTypeName = ""
            canAudition = false
            shouldAudition = false
            columns.values.forEach { it.resetObservations() }
            results.resetObservations()
        }

        fun invalidateCatalog() {
            columns.values.forEach { it.ready = false }
            results.ready = false
        }

        companion object {
            private fun filterColumn(key: PopupBrowserColumn) = MutablePopupBrowserColumn(
                key,
                POPUP_BROWSER_FILTER_CAPACITY,
                true,
            )
        }
    }

    private class MutableDeviceParameterFocus(
        var requestedDeviceIndex: Int? = null,
        var requestedPageIndex: Int = 0,
        var cursorDeviceExists: Boolean = false,
        var cursorDevicePosition: Int = -1,
        var cursorDeviceName: String = "",
        var cursorDevicePresetName: String = "",
        var cursorDeviceType: String = "",
        var sampleName: String = "",
        var hasSlots: Boolean = false,
        var slotNames: List<String> = emptyList(),
        var selectedPageIndex: Int = -1,
        var selectedPageName: String = "",
        var pageCount: Int = 0,
        var pageNames: List<String> = emptyList(),
        var directParametersReady: Boolean = false,
        var directParameterCount: Int = 0,
        var directParameterStartIndex: Int = 0,
        var directParameters: MutableList<MutableDirectParameter> = mutableListOf(),
        var presetCategory: String = "",
        var presetCreator: String = "",
        var presetNamesReady: Boolean = false,
        var presetNameCount: Int = 0,
        var presetNames: List<String> = emptyList(),
        var presetCategoriesReady: Boolean = false,
        var presetCategoryCount: Int = 0,
        var presetCategories: List<String> = emptyList(),
        var presetCreatorsReady: Boolean = false,
        var presetCreatorCount: Int = 0,
        var presetCreators: List<String> = emptyList(),
        val chainSelector: MutableDeviceChainSelector = MutableDeviceChainSelector(),
        val layers: MutableNestedChannelBank = MutableNestedChannelBank(),
        val drumPads: MutableNestedChannelBank = MutableNestedChannelBank(),
        val nestedDeviceParameterFocus: MutableNestedDeviceParameterFocus =
            MutableNestedDeviceParameterFocus(),
        val parameters: Array<MutableRemoteControl> =
            Array(DEVICE_REMOTE_CONTROL_CAPACITY) { MutableRemoteControl() },
    ) {
        fun resetDeviceObservations() {
            directParametersReady = false
            directParameterCount = 0
            directParameterStartIndex = 0
            directParameters.clear()
            presetCategory = ""
            presetCreator = ""
            presetNamesReady = false
            presetNameCount = 0
            presetNames = emptyList()
            presetCategoriesReady = false
            presetCategoryCount = 0
            presetCategories = emptyList()
            presetCreatorsReady = false
            presetCreatorCount = 0
            presetCreators = emptyList()
            sampleName = ""
            hasSlots = false
            slotNames = emptyList()
            chainSelector.reset()
            layers.resetObservations()
            drumPads.resetObservations()
            nestedDeviceParameterFocus.clearTarget()
        }

        fun replaceDirectParameterIds(ids: List<String>) {
            val oldValues = directParameters
                .filter { it.id.isNotEmpty() }
                .associateBy { it.id }
            directParameters = ids.map { id ->
                val previous = oldValues[id]
                MutableDirectParameter().apply {
                    this.id = id
                    name = previous?.name.orEmpty()
                    valueNormalized = previous?.valueNormalized
                    valueDisplay = null
                }
            }.toMutableList()
            directParameterCount = ids.size
            directParameterStartIndex = directParameterStartIndex.coerceAtMost((ids.size - 1).coerceAtLeast(0))
            directParametersReady = true
        }

        fun visibleDirectParameterIds(capacity: Int): List<String> = directParameters
            .drop(directParameterStartIndex)
            .take(capacity)
            .map { it.id }
    }

    private class MutableNestedDeviceParameterFocus(
        var requestedParentDeviceIndex: Int? = null,
        var requestedKind: DeviceNestedBankKind? = null,
        var requestedNestedChannelBankIndex: Int? = null,
        var requestedNestedChannelId: String = "",
        var requestedNestedChannelName: String = "",
        var requestedNestedDeviceBankIndex: Int? = null,
        var focusRequestPending: Boolean = false,
        var requestedPageIndex: Int = 0,
        var cursorDeviceExists: Boolean = false,
        var cursorDevicePosition: Int = -1,
        var cursorDeviceName: String = "",
        var cursorDevicePresetName: String = "",
        var cursorDeviceType: String = "",
        var sampleName: String = "",
        var hasSlots: Boolean = false,
        var slotNames: List<String> = emptyList(),
        var selectedPageIndex: Int = -1,
        var selectedPageName: String = "",
        var pageCount: Int = 0,
        var pageNames: List<String> = emptyList(),
        var directParametersReady: Boolean = false,
        var directParameterCount: Int = 0,
        var directParameterStartIndex: Int = 0,
        var directParameters: MutableList<MutableDirectParameter> = mutableListOf(),
        var presetCategory: String = "",
        var presetCreator: String = "",
        var presetNamesReady: Boolean = false,
        var presetNameCount: Int = 0,
        var presetNames: List<String> = emptyList(),
        var presetCategoriesReady: Boolean = false,
        var presetCategoryCount: Int = 0,
        var presetCategories: List<String> = emptyList(),
        var presetCreatorsReady: Boolean = false,
        var presetCreatorCount: Int = 0,
        var presetCreators: List<String> = emptyList(),
        val chainSelector: MutableDeviceChainSelector = MutableDeviceChainSelector(),
        val parameters: Array<MutableRemoteControl> =
            Array(DEVICE_REMOTE_CONTROL_CAPACITY) { MutableRemoteControl() },
    ) {
        fun addressMatches(request: NestedDeviceParameterAddressRequest): Boolean =
            requestedParentDeviceIndex == request.parentDeviceIndex &&
                requestedKind == request.kind &&
                requestedNestedChannelBankIndex == request.nestedChannelBankIndex &&
                requestedNestedChannelId == request.expectedNestedChannelId &&
                requestedNestedChannelName == request.expectedNestedChannelName &&
                requestedNestedDeviceBankIndex == request.nestedDeviceBankIndex

        fun setAddress(request: NestedDeviceParameterAddressRequest, pageIndex: Int) {
            if (!addressMatches(request)) resetDeviceObservations()
            requestedParentDeviceIndex = request.parentDeviceIndex
            requestedKind = request.kind
            requestedNestedChannelBankIndex = request.nestedChannelBankIndex
            requestedNestedChannelId = request.expectedNestedChannelId
            requestedNestedChannelName = request.expectedNestedChannelName
            requestedNestedDeviceBankIndex = request.nestedDeviceBankIndex
            requestedPageIndex = pageIndex
            focusRequestPending = true
        }

        fun clearTarget() {
            requestedParentDeviceIndex = null
            requestedKind = null
            requestedNestedChannelBankIndex = null
            requestedNestedChannelId = ""
            requestedNestedChannelName = ""
            requestedNestedDeviceBankIndex = null
            focusRequestPending = false
            requestedPageIndex = 0
            resetDeviceObservations()
        }

        fun resetDeviceObservations() {
            directParametersReady = false
            directParameterCount = 0
            directParameterStartIndex = 0
            directParameters.clear()
            presetCategory = ""
            presetCreator = ""
            presetNamesReady = false
            presetNameCount = 0
            presetNames = emptyList()
            presetCategoriesReady = false
            presetCategoryCount = 0
            presetCategories = emptyList()
            presetCreatorsReady = false
            presetCreatorCount = 0
            presetCreators = emptyList()
            sampleName = ""
            hasSlots = false
            slotNames = emptyList()
            chainSelector.reset()
        }

        fun replaceDirectParameterIds(ids: List<String>) {
            val oldValues = directParameters
                .filter { it.id.isNotEmpty() }
                .associateBy { it.id }
            directParameters = ids.map { id ->
                val previous = oldValues[id]
                MutableDirectParameter().apply {
                    this.id = id
                    name = previous?.name.orEmpty()
                    valueNormalized = previous?.valueNormalized
                    valueDisplay = null
                }
            }.toMutableList()
            directParameterCount = ids.size
            directParameterStartIndex = directParameterStartIndex.coerceAtMost((ids.size - 1).coerceAtLeast(0))
            directParametersReady = true
        }

        fun visibleDirectParameterIds(capacity: Int): List<String> = directParameters
            .drop(directParameterStartIndex)
            .take(capacity)
            .map { it.id }
    }

    private class MutableProjectSend(
        var exists: Boolean = false,
        var name: String = "",
        var valueNormalized: Double = 0.0,
        var valueRaw: Double = 0.0,
        var valueDisplay: String = "",
        var preFader: Boolean = false,
        var mode: String = "AUTO",
        var enabled: Boolean = true,
        var targetColorRed: Float = 0f,
        var targetColorGreen: Float = 0f,
        var targetColorBlue: Float = 0f,
        var targetObservationMask: Int = 0,
        var targetRevision: Long = 0,
        var targetPublished: Boolean = false,
        var publishedTrackChannelId: String = "",
        var lastPublishedIdentity: SendTargetIdentitySnapshot? = null,
    ) {
        fun resetTargetObservation() {
            targetObservationMask = 0
            targetRevision = 0
            targetPublished = false
            publishedTrackChannelId = ""
            lastPublishedIdentity = null
        }
    }

    private class MutableDeviceChainSelector(
        var exists: Boolean = false,
        var chainCount: Int = 0,
        var activeChainIndex: Int = -1,
        var activeChainExists: Boolean = false,
        var activeChainChannelId: String = "",
        var activeChainName: String = "",
    ) {
        fun reset() {
            exists = false
            chainCount = 0
            activeChainIndex = -1
            activeChainExists = false
            activeChainChannelId = ""
            activeChainName = ""
        }
    }

    private class MutableMasterTrack(
        var exists: Boolean = false,
        var channelId: String = "",
        var channelIndex: Int = -1,
        var name: String = "",
        var activated: Boolean = false,
        var volumeNormalized: Double = 0.0,
        var volumeRaw: Double = 0.0,
        var volumeDisplay: String = "",
        var panNormalized: Double = 0.0,
        var panRaw: Double = 0.0,
        var panDisplay: String = "",
        var muted: Boolean = false,
        var soloed: Boolean = false,
        var mutedBySolo: Boolean = false,
        var colorRed: Float = 0f,
        var colorGreen: Float = 0f,
        var colorBlue: Float = 0f,
        var vuPeakLeft: Int = 0,
        var vuPeakRight: Int = 0,
        var vuRmsLeft: Int = 0,
        var vuRmsRight: Int = 0,
        var vuObservationMask: Int = 0,
        var totalDeviceCount: Int = 0,
        val parameterFocus: MutableDeviceParameterFocus = MutableDeviceParameterFocus(),
        val devices: Array<MutableProjectDevice> =
            Array(PROJECT_DEVICE_CAPACITY) { MutableProjectDevice() },
    ) {
        fun resetVuObservation() {
            vuPeakLeft = 0
            vuPeakRight = 0
            vuRmsLeft = 0
            vuRmsRight = 0
            vuObservationMask = 0
        }
    }

    private fun trackGroupViewSnapshot(state: MutableTrackGroupView) = TrackGroupViewSnapshot(
        ready = state.ready,
        exists = state.exists,
        channelId = state.channelId,
        name = state.name,
        isGroup = state.isGroup,
    )

    private class MutableProjectTrack(
        val index: Int,
        var exists: Boolean = false,
        var position: Int = -1,
        var channelId: String = "",
        var channelIndex: Int = -1,
        var name: String = "",
        var trackType: String = "",
        var canHoldNoteData: Boolean = false,
        var canHoldAudioData: Boolean = false,
        var isGroup: Boolean = false,
        var isGroupExpanded: Boolean = false,
        var selectedInEditor: Boolean = false,
        var selectedInMixer: Boolean = false,
        var parentExists: Boolean = false,
        var parentChannelId: String = "",
        var parentName: String = "",
        var activated: Boolean = false,
        var volumeNormalized: Double = 0.0,
        var volumeRaw: Double = 0.0,
        var volumeDisplay: String = "",
        var panNormalized: Double = 0.0,
        var panRaw: Double = 0.0,
        var panDisplay: String = "",
        var muted: Boolean = false,
        var soloed: Boolean = false,
        var armed: Boolean = false,
        var colorRed: Float = 0f,
        var colorGreen: Float = 0f,
        var colorBlue: Float = 0f,
        var monitoring: Boolean = false,
        var monitorMode: String = "",
        var crossFadeMode: String = "AB",
        var effectTrackPreFader: Boolean = false,
        var hasNoteInputSelected: Boolean = false,
        var hasAudioInputSelected: Boolean = false,
        var mutedBySolo: Boolean = false,
        var launcherStopped: Boolean = true,
        var launcherQueuedForStop: Boolean = false,
        var vuPeakLeft: Int = 0,
        var vuPeakRight: Int = 0,
        var vuRmsLeft: Int = 0,
        var vuRmsRight: Int = 0,
        var vuObservationMask: Int = 0,
        var primaryDeviceExists: Boolean = false,
        var primaryDeviceName: String = "",
        var primaryDevicePresetName: String = "",
        var primaryDeviceType: String = "",
        var totalDeviceCount: Int = 0,
        var totalSendCount: Int = 0,
        val parameterFocus: MutableDeviceParameterFocus = MutableDeviceParameterFocus(),
        val sends: Array<MutableProjectSend> =
            Array(PROJECT_SEND_CAPACITY) { MutableProjectSend() },
        val devices: Array<MutableProjectDevice> =
            Array(PROJECT_DEVICE_CAPACITY) { MutableProjectDevice() },
        val patterns: Array<MutableLauncherPattern> =
            Array(PROJECT_SCENE_CAPACITY) { MutableLauncherPattern() },
        val pitchNames: Array<String> = Array(MIDI_NOTE_COUNT) { "" },
        var playingNotesReady: Boolean = false,
        var playingNotes: List<TrackPlayingNoteSnapshot> = emptyList(),
    ) {
        fun resetVuObservation() {
            vuPeakLeft = 0
            vuPeakRight = 0
            vuRmsLeft = 0
            vuRmsRight = 0
            vuObservationMask = 0
        }
    }

    private class MutableTrackGroupView(
        var exists: Boolean = false,
        var channelId: String = "",
        var name: String = "",
        var isGroup: Boolean = false,
        var observationMask: Int = 0,
    ) {
        val ready: Boolean
            get() = observationMask == TRACK_GROUP_FULLY_OBSERVED
    }

    private data class ProjectDeviceControls(
        val deviceBank: DeviceBank,
        val cursorDevice: CursorDevice,
        val remoteControls: CursorRemoteControlsPage,
        val directParameterDisplayObserver: DirectParameterValueDisplayObserver,
        val nestedParameterCursor: CursorDevice,
        val nestedRemoteControls: CursorRemoteControlsPage,
        val nestedDirectParameterDisplayObserver: DirectParameterValueDisplayObserver,
        val chainSelector: ChainSelector,
        val nestedChainSelector: ChainSelector,
        var nestedObserversInitialized: Boolean = false,
        var layerBank: DeviceLayerBank? = null,
        var drumPadBank: DrumPadBank? = null,
        var layerDeviceBanks: List<DeviceBank> = emptyList(),
        var drumPadDeviceBanks: List<DeviceBank> = emptyList(),
    )

    private data class PopupBrowserFilterControls(
        val column: BrowserFilterColumn,
        val wildcard: BrowserFilterItem,
        val itemBank: BrowserFilterItemBank,
    )

    private data class PopupBrowserControls(
        val browser: PopupBrowser,
        val filterColumns: Map<PopupBrowserColumn, PopupBrowserFilterControls>,
        val resultsBank: BrowserResultsItemBank,
    )

    private enum class GrooveParameterKind {
        ENABLED,
        SHUFFLE_AMOUNT,
        SHUFFLE_RATE,
        ACCENT_AMOUNT,
        ACCENT_RATE,
        ACCENT_PHASE,
    }

    private companion object {
        const val DEFAULT_PORT = 32_123
        const val TRACK_GROUP_EXISTS_OBSERVED = 1
        const val TRACK_GROUP_CHANNEL_ID_OBSERVED = 1 shl 1
        const val TRACK_GROUP_NAME_OBSERVED = 1 shl 2
        const val TRACK_GROUP_IS_GROUP_OBSERVED = 1 shl 3
        const val TRACK_GROUP_FULLY_OBSERVED =
            TRACK_GROUP_EXISTS_OBSERVED or TRACK_GROUP_CHANNEL_ID_OBSERVED or
                TRACK_GROUP_NAME_OBSERVED or TRACK_GROUP_IS_GROUP_OBSERVED
        const val PORT_POLL_ATTEMPTS = 50
        const val PORT_POLL_DELAY_MS = 100L
        const val LAUNCHER_SELECTION_DELAY_MS = 100L
        const val DEVICE_PARAMETER_FOCUS_DELAY_MS = 100L
        const val STOPPED_POSITION_OBSERVER_SUPPRESSION_NANOS = 1_500_000_000L
        const val CLIP_GRID_STEPS = CommandRouter.CLIP_GRID_STEPS
        const val PROJECT_TRACK_CAPACITY = CommandRouter.PROJECT_TRACK_CAPACITY
        const val PROJECT_SCENE_CAPACITY = CommandRouter.PROJECT_SCENE_CAPACITY
        const val CUE_MARKER_CAPACITY = CommandRouter.CUE_MARKER_CAPACITY
        const val PROJECT_DEVICE_CAPACITY = CommandRouter.PROJECT_DEVICE_CAPACITY
        const val PROJECT_SEND_CAPACITY = CommandRouter.PROJECT_SEND_CAPACITY
        const val DEVICE_REMOTE_CONTROL_CAPACITY = CommandRouter.DEVICE_REMOTE_CONTROL_CAPACITY
        const val DIRECT_PARAMETER_CAPACITY = CommandRouter.DIRECT_PARAMETER_CAPACITY
        const val DIRECT_PARAMETER_DISPLAY_CAPACITY = 64
        const val DIRECT_PARAMETER_NAME_MAX_CHARS = 256
        const val DIRECT_PARAMETER_DISPLAY_MAX_CHARS = 128
        const val DIRECT_PARAMETER_WRITE_RESOLUTION = 16_384
        const val GROOVE_NORMALIZED_OBSERVED = 1
        const val GROOVE_RAW_OBSERVED = 2
        const val GROOVE_DISPLAY_OBSERVED = 4
        const val GROOVE_PARAMETER_FULLY_OBSERVED =
            GROOVE_NORMALIZED_OBSERVED or GROOVE_RAW_OBSERVED or GROOVE_DISPLAY_OBSERVED
        const val MASTER_RECORDING_ACTIVE_OBSERVED = 1
        const val MASTER_RECORDING_DURATION_OBSERVED = 2
        const val MASTER_RECORDING_FULLY_OBSERVED =
            MASTER_RECORDING_ACTIVE_OBSERVED or MASTER_RECORDING_DURATION_OBSERVED
        const val PRESET_CATALOG_CAPACITY = CommandRouter.PRESET_CATALOG_CAPACITY
        const val NESTED_CHANNEL_CAPACITY = CommandRouter.NESTED_CHANNEL_CAPACITY
        const val NESTED_DEVICE_CAPACITY = CommandRouter.NESTED_DEVICE_CAPACITY
        const val POPUP_BROWSER_FILTER_CAPACITY = CommandRouter.POPUP_BROWSER_FILTER_CAPACITY
        const val POPUP_BROWSER_RESULT_CAPACITY = CommandRouter.POPUP_BROWSER_RESULT_CAPACITY
        const val VU_RANGE = CommandRouter.VU_RANGE
        const val VU_HISTORY_SAMPLE_INTERVAL_MS = CommandRouter.VU_HISTORY_SAMPLE_INTERVAL_MS
        const val VU_HISTORY_CAPACITY = CommandRouter.VU_HISTORY_CAPACITY
        const val SEND_TARGET_CHANGE_CAPACITY = CommandRouter.SEND_TARGET_CHANGE_CAPACITY
        const val PROJECT_CHANGE_CAPACITY = CommandRouter.PROJECT_CHANGE_CAPACITY
        const val PROJECT_CHANGE_COALESCING_INTERVAL_MS =
            CommandRouter.PROJECT_CHANGE_COALESCING_INTERVAL_MS
        const val VU_PEAK_LEFT_OBSERVED = 1
        const val VU_PEAK_RIGHT_OBSERVED = 2
        const val VU_RMS_LEFT_OBSERVED = 4
        const val VU_RMS_RIGHT_OBSERVED = 8
        const val VU_FULLY_OBSERVED =
            VU_PEAK_LEFT_OBSERVED or VU_PEAK_RIGHT_OBSERVED or
                VU_RMS_LEFT_OBSERVED or VU_RMS_RIGHT_OBSERVED
        const val SEND_TARGET_NAME_OBSERVED = 1
        const val SEND_TARGET_COLOR_OBSERVED = 2
        const val SEND_TARGET_FULLY_OBSERVED = SEND_TARGET_NAME_OBSERVED or SEND_TARGET_COLOR_OBSERVED
        const val MIDI_NOTE_COUNT = 128
        const val TRACK_NOTE_AUDITION_NOTE_COUNT_MAX = CommandRouter.MAX_TRACK_AUDITION_NOTES
        const val TRACK_NOTE_AUDITION_DURATION_MIN_MS = CommandRouter.MIN_TRACK_AUDITION_DURATION_MS
        const val TRACK_NOTE_AUDITION_DURATION_MAX_MS = CommandRouter.MAX_TRACK_AUDITION_DURATION_MS
        const val TRACK_NOTE_AUDITION_CURSOR_PREPARATION_TIMEOUT_MS =
            CommandRouter.TRACK_NOTE_AUDITION_CURSOR_PREPARATION_TIMEOUT_MS
        const val TRACK_NOTE_AUDITION_RELEASE_VELOCITY = 0
        const val DEFAULT_CLIP_STEP_SIZE_BEATS = 0.25
        const val OBSERVED_NOTE_CAPACITY = 4_096
        const val CUE_MARKER_POSITION_TOLERANCE = CommandRouter.CUE_MARKER_POSITION_TOLERANCE
        const val TRANSPORT_POSITION_TOLERANCE = CommandRouter.TRANSPORT_POSITION_TOLERANCE
        const val SELECTED_CLIP_PROPERTY_TOLERANCE = CommandRouter.SELECTED_CLIP_PROPERTY_TOLERANCE
        val TRACK_NOTE_AUDITION_BUSY_STATUSES = setOf("preparing", "active", "release_pending")
        val TRACK_NOTE_AUDITION_STOPPABLE_STATUSES = TRACK_NOTE_AUDITION_BUSY_STATUSES
        val PROJECT_REFRESH_CHANGE_DOMAINS = setOf(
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
        )
    }
}

