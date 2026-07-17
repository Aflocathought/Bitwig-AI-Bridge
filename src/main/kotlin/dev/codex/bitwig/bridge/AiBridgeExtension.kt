package dev.codex.bitwig.bridge

import com.bitwig.extension.controller.ControllerExtension
import com.bitwig.extension.controller.ControllerExtensionDefinition
import com.bitwig.extension.controller.api.Clip
import com.bitwig.extension.controller.api.ControllerHost
import com.bitwig.extension.controller.api.RemoteConnection
import com.bitwig.extension.controller.api.RemoteSocket
import com.bitwig.extension.controller.api.SceneBank
import com.bitwig.extension.controller.api.TrackBank
import com.bitwig.extension.controller.api.Transport
import dev.codex.bitwig.bridge.protocol.ClipCommands
import dev.codex.bitwig.bridge.protocol.ClipSelectionSnapshot
import dev.codex.bitwig.bridge.protocol.ClipTarget
import dev.codex.bitwig.bridge.protocol.ClipWriteRequest
import dev.codex.bitwig.bridge.protocol.CommandRouter
import dev.codex.bitwig.bridge.protocol.JsonLineSession
import dev.codex.bitwig.bridge.protocol.LauncherClipTargetRequest
import dev.codex.bitwig.bridge.protocol.LauncherPatternSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectCommands
import dev.codex.bitwig.bridge.protocol.ProjectDeviceSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectSnapshot
import dev.codex.bitwig.bridge.protocol.ProjectTrackSnapshot
import dev.codex.bitwig.bridge.protocol.TransportCommands
import dev.codex.bitwig.bridge.protocol.TransportSnapshot
import java.nio.charset.StandardCharsets
import java.util.ArrayDeque
import java.util.IdentityHashMap

class AiBridgeExtension(
    definition: ControllerExtensionDefinition,
    host: ControllerHost,
) : ControllerExtension(definition, host) {
    private val controllerHost = host
    private val connections = IdentityHashMap<RemoteConnection, JsonLineSession>()
    private val pendingResponses = ArrayDeque<PendingResponse>()
    private val projectStateLock = Any()
    private val observedProjectTracks = Array(PROJECT_TRACK_CAPACITY) { MutableProjectTrack(it) }
    private var projectReady = false
    private var totalProjectTrackCount = 0
    private var totalProjectSceneCount = 0
    private var remoteSocket: RemoteSocket? = null

    @Volatile
    private var transportSnapshot = TransportSnapshot()

    @Volatile
    private var clipSelectionSnapshot = ClipSelectionSnapshot()

    @Volatile
    private var boundPort = DEFAULT_PORT

    @Volatile
    private var suppressStoppedPositionObserverUntilNanos = 0L

    override fun init() {
        try {
            val transport = controllerHost.createTransport()
            val launcherClip = controllerHost.createLauncherCursorClip(CLIP_GRID_STEPS, MIDI_NOTE_COUNT)
            val arrangerClip = controllerHost.createArrangerCursorClip(CLIP_GRID_STEPS, MIDI_NOTE_COUNT)
            val projectTrackBank = controllerHost.createTrackBank(PROJECT_TRACK_CAPACITY, 0, PROJECT_SCENE_CAPACITY)
            val projectSceneBank = controllerHost.createSceneBank(PROJECT_SCENE_CAPACITY)
            projectTrackBank.scrollPosition().set(0)
            projectSceneBank.scrollPosition().set(0)
            observeTransport(transport)
            observeClipSelection(launcherClip, arrangerClip)
            observeProject(projectTrackBank, projectSceneBank)

            val router = CommandRouter(
                transportSnapshot = { transportSnapshot },
                boundPort = { boundPort },
                transportCommands = createTransportCommands(transport),
                clipSelectionSnapshot = { clipSelectionSnapshot },
                clipCommands = createClipCommands(launcherClip, arrangerClip),
                projectSnapshot = ::currentProjectSnapshot,
                projectCommands = createProjectCommands(projectTrackBank),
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
                ("""{"event":"ready","version":"0.5.0","port":$boundPort}""" + "\n")
                    .toByteArray(StandardCharsets.UTF_8),
            )
        } catch (error: Throwable) {
            reportError("connection", error)
        }
    }

    private fun createTransportCommands(transport: Transport) = object : TransportCommands {
        override fun play() {
            suppressStoppedPositionObserverUntilNanos = 0L
            transport.play()
            updateTransport { copy(playing = true) }
        }

        override fun stop() {
            transport.stop()
            updateTransport { copy(playing = false) }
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
    }

    private fun createClipCommands(launcherClip: Clip, arrangerClip: Clip) = object : ClipCommands {
        override fun writeNotes(request: ClipWriteRequest) {
            val clip = when (request.target) {
                ClipTarget.LAUNCHER -> launcherClip
                ClipTarget.ARRANGER -> arrangerClip
            }
            clip.setStepSize(request.stepSizeBeats)
            clip.scrollToStep(0)
            clip.scrollToKey(0)
            if (request.replaceExisting) clip.clearSteps()
            request.notes.forEach { note ->
                clip.setStep(note.channel, note.step, note.pitch, note.velocity, note.durationBeats)
            }
        }
    }

    private fun createProjectCommands(trackBank: TrackBank) = object : ProjectCommands {
        override fun prepareLauncherClip(request: LauncherClipTargetRequest) {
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

    private fun observeTransport(transport: Transport) {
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
    }

    private fun observeClipSelection(launcherClip: Clip, arrangerClip: Clip) {
        launcherClip.exists().addValueObserver { exists ->
            updateClipSelection { copy(launcherExists = exists) }
        }
        arrangerClip.exists().addValueObserver { exists ->
            updateClipSelection { copy(arrangerExists = exists) }
        }
    }

    private fun observeProject(trackBank: TrackBank, sceneBank: SceneBank) {
        trackBank.itemCount().addValueObserver { count ->
            synchronized(projectStateLock) {
                totalProjectTrackCount = count
                projectReady = true
            }
        }
        sceneBank.itemCount().addValueObserver { count ->
            synchronized(projectStateLock) { totalProjectSceneCount = count }
        }

        observedProjectTracks.indices.forEach { trackIndex ->
            val track = trackBank.getItemAt(trackIndex)
            val state = observedProjectTracks[trackIndex]
            track.exists().addValueObserver { value -> updateProjectState { state.exists = value } }
            track.position().addValueObserver { value -> updateProjectState { state.position = value } }
            track.name().addValueObserver { value -> updateProjectState { state.name = value } }
            track.trackType().addValueObserver { value -> updateProjectState { state.trackType = value } }
            track.canHoldNoteData().addValueObserver { value -> updateProjectState { state.canHoldNoteData = value } }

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
                device.name().addValueObserver { value -> updateProjectState { deviceState.name = value } }
                device.presetName().addValueObserver { value -> updateProjectState { deviceState.presetName = value } }
                device.deviceType().addValueObserver { value -> updateProjectState { deviceState.deviceType = value } }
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
                updateClipSelection {
                    when {
                        selected -> copy(launcherTrackIndex = trackIndex, launcherSceneIndex = sceneIndex)
                        launcherTrackIndex == trackIndex && launcherSceneIndex == sceneIndex ->
                            copy(launcherTrackIndex = null, launcherSceneIndex = null)
                        else -> this
                    }
                }
            }
        }
    }

    private fun currentProjectSnapshot(): ProjectSnapshot = synchronized(projectStateLock) {
        val patternsTruncated = totalProjectSceneCount > PROJECT_SCENE_CAPACITY
        val tracks = observedProjectTracks.asSequence()
            .filter { it.exists }
            .map { state ->
                val patterns = state.patterns.mapIndexedNotNull { sceneIndex, pattern ->
                    if (pattern.hasContent) LauncherPatternSnapshot(sceneIndex, pattern.name) else null
                }
                val devices = state.devices.mapIndexedNotNull { deviceIndex, device ->
                    if (device.exists) {
                        ProjectDeviceSnapshot(deviceIndex, device.name, device.presetName, device.deviceType)
                    } else {
                        null
                    }
                }
                val instrumentDevices = devices.filter { it.deviceType.equals("instrument", ignoreCase = true) }
                ProjectTrackSnapshot(
                    index = state.index,
                    position = state.position,
                    name = state.name,
                    trackType = state.trackType,
                    canHoldNoteData = state.canHoldNoteData,
                    primaryDeviceExists = state.primaryDeviceExists,
                    primaryDeviceName = state.primaryDeviceName,
                    primaryDevicePresetName = state.primaryDevicePresetName,
                    primaryDeviceType = state.primaryDeviceType,
                    launcherPatternCount = patterns.size,
                    launcherPatterns = patterns,
                    launcherPatternsTruncated = patternsTruncated,
                    deviceCount = state.totalDeviceCount,
                    deviceCapacity = PROJECT_DEVICE_CAPACITY,
                    devicesTruncated = state.totalDeviceCount > PROJECT_DEVICE_CAPACITY,
                    devices = devices,
                    instrumentDevices = instrumentDevices,
                )
            }
            .toList()
        ProjectSnapshot(
            ready = projectReady,
            totalTrackCount = totalProjectTrackCount,
            totalSceneCount = totalProjectSceneCount,
            trackCapacity = PROJECT_TRACK_CAPACITY,
            sceneCapacity = PROJECT_SCENE_CAPACITY,
            tracksTruncated = totalProjectTrackCount > PROJECT_TRACK_CAPACITY,
            arrangerClipEnumerationSupported = false,
            tracks = tracks,
        )
    }

    private fun updateProjectState(update: () -> Unit) {
        synchronized(projectStateLock) { update() }
    }

    private fun updateTransport(update: TransportSnapshot.() -> TransportSnapshot) {
        transportSnapshot = transportSnapshot.update()
    }

    private fun updateClipSelection(update: ClipSelectionSnapshot.() -> ClipSelectionSnapshot) {
        clipSelectionSnapshot = clipSelectionSnapshot.update()
    }

    private data class PendingResponse(
        val connection: RemoteConnection,
        val payload: ByteArray,
    )

    private class MutableLauncherPattern(
        var hasContent: Boolean = false,
        var name: String = "",
    )

    private class MutableProjectDevice(
        var exists: Boolean = false,
        var name: String = "",
        var presetName: String = "",
        var deviceType: String = "",
    )

    private class MutableProjectTrack(
        val index: Int,
        var exists: Boolean = false,
        var position: Int = -1,
        var name: String = "",
        var trackType: String = "",
        var canHoldNoteData: Boolean = false,
        var primaryDeviceExists: Boolean = false,
        var primaryDeviceName: String = "",
        var primaryDevicePresetName: String = "",
        var primaryDeviceType: String = "",
        var totalDeviceCount: Int = 0,
        val devices: Array<MutableProjectDevice> =
            Array(PROJECT_DEVICE_CAPACITY) { MutableProjectDevice() },
        val patterns: Array<MutableLauncherPattern> =
            Array(PROJECT_SCENE_CAPACITY) { MutableLauncherPattern() },
    )

    private companion object {
        const val DEFAULT_PORT = 32_123
        const val PORT_POLL_ATTEMPTS = 50
        const val PORT_POLL_DELAY_MS = 100L
        const val LAUNCHER_SELECTION_DELAY_MS = 100L
        const val STOPPED_POSITION_OBSERVER_SUPPRESSION_NANOS = 1_500_000_000L
        const val CLIP_GRID_STEPS = CommandRouter.CLIP_GRID_STEPS
        const val PROJECT_TRACK_CAPACITY = CommandRouter.PROJECT_TRACK_CAPACITY
        const val PROJECT_SCENE_CAPACITY = CommandRouter.PROJECT_SCENE_CAPACITY
        const val PROJECT_DEVICE_CAPACITY = CommandRouter.PROJECT_DEVICE_CAPACITY
        const val MIDI_NOTE_COUNT = 128
    }
}

