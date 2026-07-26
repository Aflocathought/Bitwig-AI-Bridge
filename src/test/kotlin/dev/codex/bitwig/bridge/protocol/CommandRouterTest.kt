package dev.codex.bitwig.bridge.protocol

import com.google.gson.JsonParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommandRouterTest {
    private val transportCommands = RecordingTransportCommands()
    private val masterRecordingCommands = RecordingMasterRecordingCommands()
    private val grooveCommands = RecordingGrooveCommands()
    private val clipCommands = RecordingClipCommands()
    private val projectCommands = RecordingProjectCommands()
    private val masterDeviceCommands = RecordingMasterDeviceCommands()
    private val projectSnapshot = ProjectSnapshot(
        ready = true,
        scenesReady = true,
        projectName = "Writing Session",
        modified = true,
        canUndo = true,
        canRedo = false,
        masterRecording = MasterRecordingSnapshot(ready = true, active = false, durationMilliseconds = 0),
        trackNoteAuditionSession = TrackNoteAuditionSessionSnapshot(
            status = "released",
            sessionId = "track-note-audition-6",
            trackIndexAtStart = 1,
            channelId = "track-drums",
            trackName = "Drums",
            notes = listOf(TrackAuditionNote(36, 110)),
            durationMilliseconds = 1_000,
            cursorPinned = false,
            cursorExists = true,
            cursorChannelId = "track-drums",
            cursorReady = true,
            startedAtMilliseconds = 100,
            releaseDueAtMilliseconds = 1_100,
            releaseRequested = true,
            releasedAtMilliseconds = 1_100,
            releaseReason = "automatic",
        ),
        cueVolumeNormalized = 0.65,
        cueVolumeRaw = -4.2,
        cueVolumeDisplay = "-4.20 dB",
        cueMixNormalized = 0.25,
        cueMixRaw = 0.25,
        cueMixDisplay = "25%",
        hasSoloedTracks = true,
        hasMutedTracks = true,
        hasArmedTracks = true,
        totalTrackCount = 2,
        totalSceneCount = 8,
        trackScrollPosition = 0,
        sceneScrollPosition = 0,
        tracksBeforeWindow = false,
        tracksAfterWindow = false,
        scenesBeforeWindow = false,
        scenesAfterWindow = false,
        trackCapacity = 64,
        sceneCapacity = 128,
        cueMarkersReady = true,
        totalCueMarkerCount = 2,
        cueMarkerScrollPosition = 0,
        cueMarkerCapacity = 256,
        projectObservationRevision = 42,
        projectChangeRevision = 7,
        sendTargetRevision = 7,
        rootTrackGroup = TrackGroupViewSnapshot(
            ready = true,
            exists = true,
            channelId = "project-root",
            name = "Project",
            isGroup = true,
        ),
        shownTopLevelTrackGroup = TrackGroupViewSnapshot(
            ready = true,
            exists = true,
            channelId = "track-band",
            name = "Band",
            isGroup = true,
        ),
        master = MasterTrackSnapshot(
            ready = true,
            exists = true,
            channelId = "master-main",
            channelIndex = 0,
            name = "Master",
            activated = true,
            volumeNormalized = 0.8,
            volumeRaw = -3.0,
            volumeDisplay = "-3.00 dB",
            panNormalized = 0.5,
            panRaw = 0.0,
            panDisplay = "center",
            muted = false,
            soloed = false,
            mutedBySolo = false,
            colorRed = 0.8f,
            colorGreen = 0.8f,
            colorBlue = 0.8f,
            vuPeakLeft = 110,
            vuPeakRight = 108,
            vuRmsLeft = 82,
            vuRmsRight = 80,
            vuObservationReady = true,
            deviceCount = 2,
            deviceCapacity = 16,
            devicesTruncated = false,
            devices = listOf(
                ProjectDeviceSnapshot(0, "EQ+", "Clean", "audio-effect", position = 0),
                ProjectDeviceSnapshot(
                    1,
                    "Peak Limiter",
                    "Master",
                    "audio-effect",
                    position = 1,
                    enabled = true,
                    hasLayers = true,
                    hasDrumPads = true,
                    windowOpen = true,
                ),
            ),
            deviceParameterFocus = ProjectDeviceParameterFocusSnapshot(
                requestedDeviceIndex = 1,
                requestedPageIndex = 0,
                ready = true,
                cursorDeviceExists = true,
                cursorDevicePosition = 1,
                cursorDeviceName = "Peak Limiter",
                cursorDevicePresetName = "Master",
                cursorDeviceType = "audio-effect",
                sampleName = "Master Reference.wav",
                hasSlots = true,
                slotNames = listOf("Sidechain"),
                chainSelector = ProjectDeviceChainSelectorSnapshot(
                    exists = true,
                    chainCount = 2,
                    activeChainIndex = 0,
                    activeChainExists = true,
                    activeChainChannelId = "master-chain-clean",
                    activeChainName = "Clean",
                ),
                selectedPageIndex = 0,
                selectedPageName = "Mastering",
                pageCount = 2,
                pageNames = listOf("Mastering", "Advanced"),
                parameters = listOf(
                    ProjectRemoteControlSnapshot(0, "Gain", 0.6, 6.0, "6.0 dB", 0, emptyList(), true),
                    ProjectRemoteControlSnapshot(1, "Release", 0.4, 250.0, "250 ms", 0, emptyList(), false),
                ),
                directParametersReady = true,
                directParameterCount = 2,
                directParameterCapacity = 512,
                directParameterDisplayCapacity = 64,
                directParameters = listOf(
                    ProjectDirectParameterSnapshot(0, "limiter-gain", "Gain", 0.6, "6.0 dB"),
                    ProjectDirectParameterSnapshot(1, "limiter-release", "Release", 0.4, "250 ms"),
                ),
                presetCategory = "Dynamics",
                presetCreator = "Bitwig",
                presetNamesReady = true,
                presetNameCount = 2,
                presetNames = listOf("Master", "Transparent"),
                presetCategoriesReady = true,
                presetCategoryCount = 2,
                presetCategories = listOf("Any Category", "Dynamics"),
                presetCreatorsReady = true,
                presetCreatorCount = 2,
                presetCreators = listOf("Any Creator", "Bitwig"),
                layers = ProjectNestedChannelBankSnapshot(
                    initialized = true,
                    ready = true,
                    channelCount = 2,
                    channelCapacity = 16,
                    nestedDeviceCapacity = 8,
                    channels = listOf(
                        ProjectNestedChannelSnapshot(
                            observedBankIndex = 0,
                            channelIndex = 0,
                            channelId = "master-layer-1",
                            name = "Master Layer",
                            activated = true,
                            volumeNormalized = 0.75,
                            volumeRaw = -4.0,
                            volumeDisplay = "-4.00 dB",
                            panNormalized = 0.5,
                            panRaw = 0.0,
                            panDisplay = "center",
                            muted = false,
                            soloed = false,
                            deviceCount = 2,
                            deviceScrollPosition = 0,
                            deviceCapacity = 8,
                            devicesTruncated = false,
                            devices = listOf(
                                ProjectDeviceSnapshot(0, "Master Saturator", "Warm", "audio-effect"),
                                ProjectDeviceSnapshot(1, "Master EQ", "Clean", "audio-effect"),
                            ),
                        ),
                    ),
                ),
                drumPads = ProjectNestedChannelBankSnapshot(
                    initialized = true,
                    ready = true,
                    channelCount = 1,
                    channelCapacity = 16,
                    nestedDeviceCapacity = 8,
                    channels = listOf(
                        ProjectNestedChannelSnapshot(
                            observedBankIndex = 0,
                            channelIndex = 36,
                            channelId = "master-pad-kick",
                            name = "Master Kick",
                            activated = true,
                            volumeNormalized = 0.8,
                            volumeRaw = -3.0,
                            volumeDisplay = "-3.00 dB",
                            panNormalized = 0.5,
                            panRaw = 0.0,
                            panDisplay = "center",
                            muted = false,
                            soloed = false,
                            deviceCount = 1,
                            deviceScrollPosition = 0,
                            deviceCapacity = 8,
                            devicesTruncated = false,
                            devices = listOf(ProjectDeviceSnapshot(0, "Master Kick FX", "Punch", "audio-effect")),
                        ),
                    ),
                ),
                nestedDeviceParameterFocus = ProjectNestedDeviceParameterFocusSnapshot(
                    requestedParentDeviceIndex = 1,
                    requestedKind = "layers",
                    requestedNestedChannelBankIndex = 0,
                    requestedNestedChannelId = "master-layer-1",
                    requestedNestedChannelName = "Master Layer",
                    requestedNestedDeviceBankIndex = 0,
                    ready = true,
                    cursorDeviceExists = true,
                    cursorDevicePosition = 0,
                    cursorDeviceName = "Master Saturator",
                    cursorDevicePresetName = "Warm",
                    cursorDeviceType = "audio-effect",
                    sampleName = "Tape IR.wav",
                    hasSlots = true,
                    slotNames = listOf("Feedback FX"),
                    chainSelector = ProjectDeviceChainSelectorSnapshot(
                        exists = true,
                        chainCount = 2,
                        activeChainIndex = 1,
                        activeChainExists = true,
                        activeChainChannelId = "master-sat-chain-tape",
                        activeChainName = "Tape",
                    ),
                    requestedPageIndex = 0,
                    selectedPageIndex = 0,
                    selectedPageName = "Saturation",
                    pageCount = 1,
                    pageNames = listOf("Saturation"),
                    parameters = listOf(
                        ProjectRemoteControlSnapshot(0, "Drive", 0.55, 5.5, "5.5 dB", 0, emptyList(), false),
                    ),
                    directParametersReady = true,
                    directParameterCount = 1,
                    directParameterCapacity = 512,
                    directParameterDisplayCapacity = 64,
                    directParameters = listOf(
                        ProjectDirectParameterSnapshot(0, "master-sat-drive", "Drive", 0.55, "5.5 dB"),
                    ),
                    presetCategory = "Saturation",
                    presetCreator = "Bitwig",
                    presetNamesReady = true,
                    presetNameCount = 2,
                    presetNames = listOf("Warm", "Tape"),
                    presetCategoriesReady = true,
                    presetCategoryCount = 2,
                    presetCategories = listOf("Any Category", "Saturation"),
                    presetCreatorsReady = true,
                    presetCreatorCount = 2,
                    presetCreators = listOf("Any Creator", "Bitwig"),
                ),
            ),
        ),
        tracks = listOf(
            ProjectTrackSnapshot(
                index = 0,
                position = 0,
                name = "Piano",
                trackType = "Instrument",
                canHoldNoteData = true,
                primaryDeviceExists = true,
                primaryDeviceName = "Polymer",
                primaryDevicePresetName = "Soft Piano",
                primaryDeviceType = "INSTRUMENT",
                launcherPatternCount = 1,
                launcherPatterns = listOf(
                    LauncherPatternSnapshot(
                        sceneIndex = 2,
                        name = "Verse",
                        selected = true,
                        playing = true,
                        playbackQueued = false,
                        colorRed = 0.2f,
                        colorGreen = 0.4f,
                        colorBlue = 0.8f,
                    ),
                ),
                launcherPatternsTruncated = false,
                deviceCount = 2,
                deviceCapacity = 16,
                devices = listOf(
                    ProjectDeviceSnapshot(0, "Humanize", "init", "note-effect"),
                    ProjectDeviceSnapshot(
                        index = 1,
                        name = "Kontakt 8",
                        presetName = "Grand Piano",
                        deviceType = "instrument",
                        enabled = false,
                        plugin = true,
                        hasLayers = true,
                        hasDrumPads = true,
                        windowOpen = true,
                        expanded = true,
                        macroSectionVisible = true,
                        remoteControlsSectionVisible = true,
                        parameterPageSectionVisible = false,
                    ),
                ),
                instrumentDevices = listOf(
                    ProjectDeviceSnapshot(1, "Kontakt 8", "Grand Piano", "instrument"),
                ),
                deviceParameterFocus = ProjectDeviceParameterFocusSnapshot(
                    requestedDeviceIndex = 1,
                    requestedPageIndex = 0,
                    ready = true,
                    cursorDeviceExists = true,
                    cursorDevicePosition = 1,
                    cursorDeviceName = "Kontakt 8",
                    cursorDevicePresetName = "Grand Piano",
                    cursorDeviceType = "instrument",
                    sampleName = "Concert Grand.wav",
                    hasSlots = true,
                    slotNames = listOf("Note FX", "Audio FX"),
                    chainSelector = ProjectDeviceChainSelectorSnapshot(
                        exists = true,
                        chainCount = 3,
                        activeChainIndex = 1,
                        activeChainExists = true,
                        activeChainChannelId = "piano-chain-felt",
                        activeChainName = "Felt",
                    ),
                    selectedPageIndex = 0,
                    selectedPageName = "Performance",
                    pageCount = 3,
                    pageNames = listOf("Performance", "Sound", "Effects"),
                    parameters = listOf(
                        ProjectRemoteControlSnapshot(
                            index = 0,
                            name = "Dynamics",
                            valueNormalized = 0.7,
                            valueRaw = 0.7,
                            valueDisplay = "70%",
                            discreteValueCount = 0,
                            discreteValueNames = emptyList(),
                            hasAutomation = false,
                        ),
                        ProjectRemoteControlSnapshot(
                            index = 1,
                            name = "Articulation",
                            valueNormalized = 0.25,
                            valueRaw = 1.0,
                            valueDisplay = "Legato",
                            discreteValueCount = 4,
                            discreteValueNames = listOf("Sustain", "Legato", "Staccato", "Pizzicato"),
                            hasAutomation = true,
                            modulatedValueNormalized = 0.35,
                            modulatedValueRaw = 1.4,
                            modulatedValueDisplay = "Staccato blend",
                        ),
                    ),
                    directParametersReady = true,
                    directParameterCount = 2,
                    directParameterCapacity = 512,
                    directParameterDisplayCapacity = 64,
                    directParameters = listOf(
                        ProjectDirectParameterSnapshot(0, "kt8-dynamics", "Dynamics", 0.7, "70%"),
                        ProjectDirectParameterSnapshot(1, "kt8-tone", "Tone", 0.4, "Warm"),
                    ),
                    presetCategory = "Piano",
                    presetCreator = "Native Instruments",
                    presetNamesReady = true,
                    presetNameCount = 2,
                    presetNames = listOf("Grand Piano", "Felt Piano"),
                    presetCategoriesReady = true,
                    presetCategoryCount = 2,
                    presetCategories = listOf("Any Category", "Piano"),
                    presetCreatorsReady = true,
                    presetCreatorCount = 2,
                    presetCreators = listOf("Any Creator", "Native Instruments"),
                    layers = ProjectNestedChannelBankSnapshot(
                        initialized = true,
                        ready = true,
                        scrollPosition = 0,
                        channelCount = 20,
                        channelCapacity = 16,
                        channelsTruncated = true,
                        nestedDeviceCapacity = 8,
                        channels = listOf(
                            ProjectNestedChannelSnapshot(
                                observedBankIndex = 0,
                                channelIndex = 0,
                                channelId = "layer-main",
                                name = "Main Layer",
                                activated = true,
                                volumeNormalized = 0.8,
                                volumeRaw = -3.0,
                                volumeDisplay = "-3.00 dB",
                                panNormalized = 0.5,
                                panRaw = 0.0,
                                panDisplay = "center",
                                muted = false,
                                soloed = false,
                                deviceCount = 12,
                                deviceScrollPosition = 0,
                                deviceCapacity = 8,
                                devicesTruncated = true,
                                devices = listOf(
                                    ProjectDeviceSnapshot(0, "Layer FX", "Wide", "audio-effect"),
                                    ProjectDeviceSnapshot(1, "Layer EQ", "Clean", "audio-effect"),
                                ),
                            ),
                        ),
                    ),
                    drumPads = ProjectNestedChannelBankSnapshot(
                        initialized = true,
                        ready = true,
                        scrollPosition = 0,
                        channelCount = 128,
                        channelCapacity = 16,
                        channelsTruncated = true,
                        nestedDeviceCapacity = 8,
                        channels = listOf(
                            ProjectNestedChannelSnapshot(
                                observedBankIndex = 0,
                                channelIndex = 36,
                                channelId = "pad-kick",
                                name = "Kick",
                                activated = true,
                                volumeNormalized = 0.9,
                                volumeRaw = -1.0,
                                volumeDisplay = "-1.00 dB",
                                panNormalized = 0.5,
                                panRaw = 0.0,
                                panDisplay = "center",
                                muted = false,
                                soloed = false,
                                deviceCount = 1,
                                deviceScrollPosition = 0,
                                deviceCapacity = 8,
                                devicesTruncated = false,
                                devices = listOf(ProjectDeviceSnapshot(0, "E-Kick", "Deep", "instrument")),
                            ),
                        ),
                    ),
                    nestedDeviceParameterFocus = ProjectNestedDeviceParameterFocusSnapshot(
                        requestedParentDeviceIndex = 1,
                        requestedKind = "layers",
                        requestedNestedChannelBankIndex = 0,
                        requestedNestedChannelId = "layer-main",
                        requestedNestedChannelName = "Main Layer",
                        requestedNestedDeviceBankIndex = 0,
                        ready = true,
                        cursorDeviceExists = true,
                        cursorDevicePosition = 0,
                        cursorDeviceName = "Layer FX",
                        cursorDevicePresetName = "Wide",
                        cursorDeviceType = "audio-effect",
                        sampleName = "Delay Texture.wav",
                        hasSlots = true,
                        slotNames = listOf("Feedback FX"),
                        chainSelector = ProjectDeviceChainSelectorSnapshot(
                            exists = true,
                            chainCount = 2,
                            activeChainIndex = 0,
                            activeChainExists = true,
                            activeChainChannelId = "layer-fx-chain-wide",
                            activeChainName = "Wide Chain",
                        ),
                        requestedPageIndex = 0,
                        selectedPageIndex = 0,
                        selectedPageName = "Layer Controls",
                        pageCount = 2,
                        pageNames = listOf("Layer Controls", "Advanced"),
                        parameters = listOf(
                            ProjectRemoteControlSnapshot(0, "Mix", 0.4, 40.0, "40%", 0, emptyList(), true),
                        ),
                        directParametersReady = true,
                        directParameterCount = 2,
                        directParameterCapacity = 512,
                        directParameterDisplayCapacity = 64,
                        directParameters = listOf(
                            ProjectDirectParameterSnapshot(0, "layer-fx-mix", "Mix", 0.4, "40%"),
                            ProjectDirectParameterSnapshot(1, "layer-fx-width", "Width", 0.7, "140%"),
                        ),
                        presetCategory = "Delay",
                        presetCreator = "Bitwig",
                        presetNamesReady = true,
                        presetNameCount = 2,
                        presetNames = listOf("Wide", "Ping Pong"),
                        presetCategoriesReady = true,
                        presetCategoryCount = 2,
                        presetCategories = listOf("Any Category", "Delay"),
                        presetCreatorsReady = true,
                        presetCreatorCount = 2,
                        presetCreators = listOf("Any Creator", "Bitwig"),
                    ),
                ),
                sendCount = 1,
                sendCapacity = 8,
                sends = listOf(
                    ProjectSendSnapshot(
                        index = 0,
                        name = "Reverb",
                        valueNormalized = 0.35,
                        valueRaw = -9.0,
                        valueDisplay = "-9.00 dB",
                        preFader = false,
                        mode = "POST",
                        enabled = true,
                        targetIdentityReady = true,
                        targetColorRed = 0.4f,
                        targetColorGreen = 0.2f,
                        targetColorBlue = 0.8f,
                        targetRevision = 7,
                    ),
                ),
                observedBankIndex = 0,
                channelId = "track-piano",
                channelIndex = 1,
                isGroup = true,
                isGroupExpanded = true,
                selectedInEditor = true,
                selectedInMixer = false,
                parentChannelId = "track-band",
                parentName = "Band",
                activated = true,
                volumeNormalized = 0.72,
                volumeRaw = 0.341,
                volumeDisplay = "-6.02 dB",
                panNormalized = 0.5,
                panRaw = 0.0,
                panDisplay = "0.00",
                muted = false,
                soloed = true,
                armed = false,
                colorRed = 0.15f,
                colorGreen = 0.35f,
                colorBlue = 0.75f,
                monitoring = true,
                monitorMode = "Auto",
                crossFadeMode = "A",
                effectTrackPreFader = false,
                hasNoteInputSelected = true,
                hasAudioInputSelected = false,
                mutedBySolo = false,
                launcherStopped = false,
                launcherQueuedForStop = true,
                vuPeakLeft = 96,
                vuPeakRight = 92,
                vuRmsLeft = 72,
                vuRmsRight = 70,
                vuObservationReady = true,
            ),
            ProjectTrackSnapshot(
                index = 1,
                position = 1,
                name = "Drums",
                trackType = "Instrument",
                canHoldNoteData = true,
                canHoldAudioData = false,
                primaryDeviceExists = true,
                primaryDeviceName = "Drum Machine",
                primaryDevicePresetName = "",
                primaryDeviceType = "INSTRUMENT",
                launcherPatternCount = 0,
                launcherPatterns = emptyList(),
                launcherPatternsTruncated = false,
                pitchNames = listOf(
                    TrackPitchNameSnapshot(36, "Kick"),
                    TrackPitchNameSnapshot(38, "Snare"),
                    TrackPitchNameSnapshot(42, "Closed Hat"),
                ),
                playingNotesReady = true,
                playingNotes = listOf(
                    TrackPlayingNoteSnapshot(36, 110),
                    TrackPlayingNoteSnapshot(42, 84),
                ),
                observedBankIndex = 1,
                channelId = "track-drums",
                channelIndex = 2,
                activated = true,
            ),
        ),
        scenes = listOf(
            ProjectSceneSnapshot(0, 0, "Intro", 1, 0.9f, 0.2f, 0.1f, selectedInEditor = true),
            ProjectSceneSnapshot(1, 1, "Verse", 1),
            ProjectSceneSnapshot(2, 2, "Chorus", 1, 0.1f, 0.5f, 0.9f),
        ),
        cueMarkers = listOf(
            ProjectCueMarkerSnapshot(0, "Intro", 0.0, 0.9f, 0.2f, 0.1f),
            ProjectCueMarkerSnapshot(1, "Verse", 16.0, 0.1f, 0.6f, 0.9f),
        ),
        popupBrowser = PopupBrowserSnapshot(
            exists = true,
            title = "Insert Device",
            contentTypeNames = listOf("Devices", "Presets", "Samples"),
            selectedContentTypeIndex = 0,
            selectedContentTypeName = "Devices",
            canAudition = true,
            shouldAudition = false,
            context = PopupBrowserContextSnapshot("insert_start", 0, "track-piano"),
            columns = listOf(
                PopupBrowserColumnSnapshot(
                    key = "category",
                    name = "Category",
                    ready = true,
                    scrollPosition = 0,
                    itemCount = 40,
                    itemCapacity = 32,
                    itemsTruncated = true,
                    wildcard = PopupBrowserItemSnapshot(-1, "Any Category", false),
                    items = listOf(
                        PopupBrowserItemSnapshot(0, "Instrument", true),
                        PopupBrowserItemSnapshot(1, "Audio FX", false),
                    ),
                ),
            ),
            results = PopupBrowserColumnSnapshot(
                key = "results",
                name = "Results",
                ready = true,
                scrollPosition = 0,
                itemCount = 80,
                itemCapacity = 64,
                itemsTruncated = true,
                items = listOf(
                    PopupBrowserItemSnapshot(0, "Polymer", true),
                    PopupBrowserItemSnapshot(1, "Phase-4", false),
                ),
            ),
        ),
    )
    private val grooveSnapshot = GrooveSnapshot(
        ready = true,
        enabled = true,
        enabledParameter = GrooveParameterSnapshot(1.0, 1.0, "On"),
        shuffleAmount = GrooveParameterSnapshot(0.42, 42.0, "42%"),
        shuffleRate = GrooveParameterSnapshot(0.25, 0.125, "1/8"),
        accentAmount = GrooveParameterSnapshot(0.3, 30.0, "30%"),
        accentRate = GrooveParameterSnapshot(0.5, 0.25, "1/4"),
        accentPhase = GrooveParameterSnapshot(0.75, 0.75, "75%"),
    )
    private val applicationActionsSnapshot = ApplicationActionsSnapshot(
        ready = true,
        totalActionCount = 130,
        actions = (0 until 130).map { index ->
            ApplicationActionSnapshot(
                id = "action-$index",
                name = "Action $index",
                categoryId = "category-${index / 10}",
                categoryName = "Category ${index / 10}",
                menuItemText = "Run Action $index",
            )
        },
    )
    private val router = CommandRouter(
        transportSnapshot = { TransportSnapshot(true, false, 128.0, 16.5) },
        transportCommands = transportCommands,
        masterRecordingCommands = masterRecordingCommands,
        grooveSnapshot = { grooveSnapshot },
        grooveCommands = grooveCommands,
        clipSelectionSnapshot = {
            ClipSelectionSnapshot(
                launcherExists = true,
                arrangerExists = false,
                launcherTrackIndex = 0,
                launcherSceneIndex = 2,
                launcherTrack = ClipTrackSnapshot(
                    exists = true,
                    channelId = "track-piano",
                    name = "Piano",
                    position = 0,
                    trackType = "Instrument",
                    canHoldNoteData = true,
                ),
                launcherProperties = ClipPropertiesSnapshot(
                    name = "Verse",
                    shuffleEnabled = false,
                    accentNormalized = 0.5,
                    accentRaw = 0.0,
                    accentDisplay = "0%",
                    playStartBeats = 0.0,
                    playStopBeats = 4.0,
                    loopEnabled = true,
                    loopStartBeats = 0.0,
                    loopLengthBeats = 4.0,
                    launchQuantization = "default",
                    useLoopStartAsQuantizationReference = false,
                    launchLegato = true,
                    launchMode = "default",
                    colorRed = 0.25f,
                    colorGreen = 0.5f,
                    colorBlue = 0.75f,
                    playingStep = 4,
                    observedNoteCount = 2,
                    notes = listOf(
                        clipNoteSnapshot(step = 0, pitch = 60),
                        clipNoteSnapshot(step = 1, pitch = 64, chanceEnabled = true, chance = 0.75),
                    ),
                ),
            )
        },
        clipCommands = clipCommands,
        projectSnapshot = { projectSnapshot },
        applicationActionsSnapshot = { applicationActionsSnapshot },
        projectCommands = projectCommands,
        masterDeviceCommands = masterDeviceCommands,
    )

    @Test
    fun `ping returns service information`() {
        val response = parse(router.handle("""{"id":"one","method":"ping"}"""))
        assertTrue(response.get("ok").asBoolean)
        assertEquals("one", response.get("id").asString)
        assertEquals("0.54.0", response.getAsJsonObject("result").get("version").asString)
    }

    @Test
    fun `transport returns latest snapshot`() {
        val result = parse(router.handle("""{"id":2,"method":"get_transport"}""")).getAsJsonObject("result")
        assertTrue(result.get("playing").asBoolean)
        assertFalse(result.get("recording").asBoolean)
        assertEquals(128.0, result.get("tempo").asDouble)
        assertEquals(16.5, result.get("positionBeats").asDouble)
    }

    @Test
    fun `serializes official Master Recording state in dedicated and project snapshots`() {
        val activeSnapshot = projectSnapshot.copy(
            masterRecording = MasterRecordingSnapshot(
                ready = true,
                active = true,
                durationMilliseconds = 12_345,
            ),
        )
        val recordingRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { activeSnapshot },
        )
        val dedicated = parse(recordingRouter.handle("""{"id":201,"method":"get_master_recording"}"""))
            .getAsJsonObject("result")
        assertTrue(dedicated.get("ready").asBoolean)
        assertTrue(dedicated.get("active").asBoolean)
        assertEquals(12_345, dedicated.get("durationMilliseconds").asInt)
        val project = parse(recordingRouter.handle("""{"id":202,"method":"get_project"}"""))
            .getAsJsonObject("result")
            .getAsJsonObject("masterRecording")
        assertEquals(dedicated, project)
    }

    @Test
    fun `starts exact guarded Master Recording without controlling transport`() {
        val response = parse(router.handle(
            """{"id":203,"method":"master_recording_start","params":{"expectedProjectName":"Writing Session","expectedActive":false,"confirmStart":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        val result = response.getAsJsonObject("result")
        assertEquals(1, masterRecordingCommands.startCount)
        assertFalse(result.get("previousActive").asBoolean)
        assertTrue(result.get("requestedActive").asBoolean)
        assertFalse(result.get("transportControlled").asBoolean)
        assertFalse(result.get("outputPathAvailable").asBoolean)
        assertTrue(result.get("verificationRequired").asBoolean)
    }

    @Test
    fun `rejects stale active or unconfirmed Master Recording start`() {
        listOf(
            """{"id":204,"method":"master_recording_start","params":{"expectedProjectName":"Wrong Project","expectedActive":false,"confirmStart":true}}""" to "invalid_state",
            """{"id":205,"method":"master_recording_start","params":{"expectedProjectName":"Writing Session","expectedActive":true,"confirmStart":true}}""" to "invalid_params",
            """{"id":206,"method":"master_recording_start","params":{"expectedProjectName":"Writing Session","expectedActive":false,"confirmStart":false}}""" to "invalid_params",
        ).forEach { (request, expectedCode) ->
            val response = parse(router.handle(request))
            assertFalse(response.get("ok").asBoolean)
            assertEquals(expectedCode, response.getAsJsonObject("error").get("code").asString)
        }
        listOf(
            MasterRecordingSnapshot(ready = true, active = true, durationMilliseconds = 500),
            MasterRecordingSnapshot(ready = false, active = false, durationMilliseconds = 0),
        ).forEachIndexed { index, recordingSnapshot ->
            val stateRouter = CommandRouter(
                transportSnapshot = { TransportSnapshot() },
                projectSnapshot = { projectSnapshot.copy(masterRecording = recordingSnapshot) },
                masterRecordingCommands = masterRecordingCommands,
            )
            val response = parse(stateRouter.handle(
                """{"id":${210 + index},"method":"master_recording_start","params":{"expectedProjectName":"Writing Session","expectedActive":false,"confirmStart":true}}""",
            ))
            assertFalse(response.get("ok").asBoolean)
            assertEquals("invalid_state", response.getAsJsonObject("error").get("code").asString)
        }
        assertEquals(0, masterRecordingCommands.startCount)
    }

    @Test
    fun `stops exact active Master Recording with duration guard`() {
        val commands = RecordingMasterRecordingCommands()
        val recordingRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = {
                projectSnapshot.copy(
                    masterRecording = MasterRecordingSnapshot(true, true, 12_345),
                )
            },
            masterRecordingCommands = commands,
        )
        val response = parse(recordingRouter.handle(
            """{"id":207,"method":"master_recording_stop","params":{"expectedProjectName":"Writing Session","expectedActive":true,"expectedMinimumDurationMilliseconds":12000,"confirmStop":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        val result = response.getAsJsonObject("result")
        assertEquals(1, commands.stopCount)
        assertEquals(12_345, result.get("acceptedDurationMilliseconds").asInt)
        assertFalse(result.get("requestedActive").asBoolean)
        assertFalse(result.get("transportControlled").asBoolean)
    }

    @Test
    fun `rejects premature or inactive Master Recording stop`() {
        val commands = RecordingMasterRecordingCommands()
        val activeRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = {
                projectSnapshot.copy(masterRecording = MasterRecordingSnapshot(true, true, 1_000))
            },
            masterRecordingCommands = commands,
        )
        val premature = parse(activeRouter.handle(
            """{"id":208,"method":"master_recording_stop","params":{"expectedProjectName":"Writing Session","expectedActive":true,"expectedMinimumDurationMilliseconds":1001,"confirmStop":true}}""",
        ))
        assertFalse(premature.get("ok").asBoolean)
        assertEquals("invalid_state", premature.getAsJsonObject("error").get("code").asString)

        val inactiveRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot },
            masterRecordingCommands = commands,
        )
        val inactive = parse(inactiveRouter.handle(
            """{"id":209,"method":"master_recording_stop","params":{"expectedProjectName":"Writing Session","expectedActive":true,"expectedMinimumDurationMilliseconds":0,"confirmStop":true}}""",
        ))
        assertFalse(inactive.get("ok").asBoolean)
        assertEquals("invalid_state", inactive.getAsJsonObject("error").get("code").asString)

        listOf(
            """{"id":212,"method":"master_recording_stop","params":{"expectedProjectName":"Writing Session","expectedActive":false,"expectedMinimumDurationMilliseconds":0,"confirmStop":true}}""",
            """{"id":213,"method":"master_recording_stop","params":{"expectedProjectName":"Writing Session","expectedActive":true,"expectedMinimumDurationMilliseconds":-1,"confirmStop":true}}""",
            """{"id":214,"method":"master_recording_stop","params":{"expectedProjectName":"Writing Session","expectedActive":true,"expectedMinimumDurationMilliseconds":0,"confirmStop":false}}""",
        ).forEach { request ->
            val response = parse(activeRouter.handle(request))
            assertFalse(response.get("ok").asBoolean)
            assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        }
        assertEquals(0, commands.stopCount)
    }

    @Test
    fun `transport serializes loop meter metronome and launcher settings`() {
        val transportRouter = CommandRouter(
            transportSnapshot = {
                TransportSnapshot(
                    playing = true,
                    recording = false,
                    tempo = 120.0,
                    positionBeats = 8.0,
                    positionSeconds = 4.0,
                    arrangerOverdubEnabled = true,
                    launcherOverdubEnabled = true,
                    automationWriteMode = "touch",
                    arrangerAutomationWriteEnabled = true,
                    launcherAutomationWriteEnabled = false,
                    automationOverrideActive = true,
                    audioEngineActive = true,
                    recordQuantizationGrid = "1/16",
                    recordQuantizeNoteLength = true,
                    loopEnabled = true,
                    loopStartBeats = 16.0,
                    loopDurationBeats = 32.0,
                    punchInEnabled = true,
                    punchOutEnabled = true,
                    punchInPositionBeats = 8.0,
                    punchOutPositionBeats = 40.0,
                    metronomeEnabled = true,
                    metronomeTicksEnabled = true,
                    metronomeVolumeNormalized = 0.6,
                    preRoll = "two_bars",
                    timeSignatureNumerator = 7,
                    timeSignatureDenominator = 8,
                    fillModeActive = true,
                    defaultLaunchQuantization = "1/4",
                    metronomeAudibleDuringPreRoll = true,
                    playStartPositionBeats = 4.0,
                    playStartPositionSeconds = 2.0,
                    crossfadeNormalized = 0.25,
                    crossfadeRaw = -0.5,
                    crossfadeDisplay = "25% A",
                    clipLauncherPostRecordingAction = "record_next_free_slot",
                    clipLauncherPostRecordingTimeOffsetBeats = 8.0,
                )
            },
        )
        val result = parse(transportRouter.handle("""{"id":47,"method":"get_transport"}"""))
            .getAsJsonObject("result")
        assertTrue(result.get("loopEnabled").asBoolean)
        assertEquals(16.0, result.get("loopStartBeats").asDouble)
        assertEquals(32.0, result.get("loopDurationBeats").asDouble)
        assertEquals(4.0, result.get("positionSeconds").asDouble)
        assertEquals(8.0, result.get("punchInPositionBeats").asDouble)
        assertEquals(40.0, result.get("punchOutPositionBeats").asDouble)
        assertTrue(result.get("metronomeEnabled").asBoolean)
        assertEquals("two_bars", result.get("preRoll").asString)
        assertEquals(7, result.get("timeSignatureNumerator").asInt)
        assertEquals(8, result.get("timeSignatureDenominator").asInt)
        assertEquals("1/4", result.get("defaultLaunchQuantization").asString)
        assertEquals("touch", result.get("automationWriteMode").asString)
        assertTrue(result.get("arrangerAutomationWriteEnabled").asBoolean)
        assertFalse(result.get("launcherAutomationWriteEnabled").asBoolean)
        assertTrue(result.get("automationOverrideActive").asBoolean)
        assertTrue(result.get("audioEngineActive").asBoolean)
        assertEquals("1/16", result.get("recordQuantizationGrid").asString)
        assertTrue(result.get("recordQuantizeNoteLength").asBoolean)
        assertTrue(result.get("metronomeAudibleDuringPreRoll").asBoolean)
        assertEquals(4.0, result.get("playStartPositionBeats").asDouble)
        assertEquals(2.0, result.get("playStartPositionSeconds").asDouble)
        assertEquals(0.25, result.get("crossfadeNormalized").asDouble)
        assertEquals(-0.5, result.get("crossfadeRaw").asDouble)
        assertEquals("25% A", result.get("crossfadeDisplay").asString)
        assertEquals("record_next_free_slot", result.get("clipLauncherPostRecordingAction").asString)
        assertEquals(8.0, result.get("clipLauncherPostRecordingTimeOffsetBeats").asDouble)
    }

    @Test
    fun `reads and writes validated project groove`() {
        val read = parse(router.handle("""{"id":801,"method":"get_groove"}"""))
            .getAsJsonObject("result")
        assertTrue(read.get("ready").asBoolean)
        assertTrue(read.get("enabled").asBoolean)
        assertEquals(0.42, read.getAsJsonObject("shuffleAmount").get("normalized").asDouble)
        assertEquals("1/8", read.getAsJsonObject("shuffleRate").get("display").asString)

        val write = parse(router.handle(
            """{"id":802,"method":"groove_set","params":{"enabled":false,"shuffleAmountNormalized":0.6,"accentPhaseNormalized":0.25}}""",
        ))
        assertTrue(write.get("ok").asBoolean)
        assertEquals(
            GrooveSettingsRequest(enabled = false, shuffleAmountNormalized = 0.6, accentPhaseNormalized = 0.25),
            grooveCommands.lastSettings,
        )
        val fields = write.getAsJsonObject("result").getAsJsonArray("modifiedFields").map { it.asString }
        assertEquals(listOf("enabled", "shuffleAmountNormalized", "accentPhaseNormalized"), fields)
    }

    @Test
    fun `rejects empty out of range or unready groove updates`() {
        val empty = parse(router.handle("""{"id":803,"method":"groove_set","params":{}}"""))
        val range = parse(router.handle(
            """{"id":804,"method":"groove_set","params":{"shuffleRateNormalized":1.01}}""",
        ))
        val unready = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            grooveSnapshot = { GrooveSnapshot(ready = false) },
            grooveCommands = grooveCommands,
        )
        val state = parse(unready.handle(
            """{"id":805,"method":"groove_set","params":{"enabled":true}}""",
        ))
        assertEquals("invalid_params", empty.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", range.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", state.getAsJsonObject("error").get("code").asString)
    }

    @Test
    fun `sets validated song-level transport settings`() {
        val response = parse(router.handle(
            """{"id":48,"method":"transport_set","params":{"loopEnabled":true,"loopStartBeats":16,"loopDurationBeats":32,"punchInEnabled":true,"punchOutEnabled":true,"punchInPositionBeats":8,"punchOutPositionBeats":40,"metronomeEnabled":true,"metronomeVolumeNormalized":0.5,"preRoll":"one_bar","metronomeAudibleDuringPreRoll":true,"playStartPositionBeats":4,"crossfadeNormalized":0.25,"clipLauncherPostRecordingAction":"record_next_free_slot","clipLauncherPostRecordingTimeOffsetBeats":8,"timeSignatureNumerator":7,"timeSignatureDenominator":8,"defaultLaunchQuantization":"1/4"}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        val request = transportCommands.lastSettings!!
        assertTrue(request.loopEnabled!!)
        assertEquals(16.0, request.loopStartBeats)
        assertEquals(32.0, request.loopDurationBeats)
        assertEquals(true, request.punchInEnabled)
        assertEquals(true, request.punchOutEnabled)
        assertEquals(8.0, request.punchInPositionBeats)
        assertEquals(40.0, request.punchOutPositionBeats)
        assertEquals(0.5, request.metronomeVolumeNormalized)
        assertEquals("one_bar", request.preRoll)
        assertEquals(7, request.timeSignatureNumerator)
        assertEquals(8, request.timeSignatureDenominator)
        assertEquals("1/4", request.defaultLaunchQuantization)
        assertEquals(true, request.metronomeAudibleDuringPreRoll)
        assertEquals(4.0, request.playStartPositionBeats)
        assertEquals(0.25, request.crossfadeNormalized)
        assertEquals("record_next_free_slot", request.clipLauncherPostRecordingAction)
        assertEquals(8.0, request.clipLauncherPostRecordingTimeOffsetBeats)
        val fields = response.getAsJsonObject("result").getAsJsonArray("modifiedFields").map { it.asString }
        assertTrue("loopEnabled" in fields)
        assertTrue("timeSignatureDenominator" in fields)
        assertTrue("punchInPositionBeats" in fields)
        assertTrue("punchOutPositionBeats" in fields)
    }

    @Test
    fun `rejects empty invalid or incomplete transport settings`() {
        val empty = parse(router.handle("""{"id":49,"method":"transport_set","params":{}}"""))
        val duration = parse(router.handle(
            """{"id":50,"method":"transport_set","params":{"loopDurationBeats":0}}""",
        ))
        val volume = parse(router.handle(
            """{"id":51,"method":"transport_set","params":{"metronomeVolumeNormalized":1.1}}""",
        ))
        val meter = parse(router.handle(
            """{"id":52,"method":"transport_set","params":{"timeSignatureNumerator":3}}""",
        ))
        val preRoll = parse(router.handle(
            """{"id":53,"method":"transport_set","params":{"preRoll":"three_bars"}}""",
        ))
        val crossfade = parse(router.handle(
            """{"id":530,"method":"transport_set","params":{"crossfadeNormalized":-0.1}}""",
        ))
        val postAction = parse(router.handle(
            """{"id":531,"method":"transport_set","params":{"clipLauncherPostRecordingAction":"duplicate"}}""",
        ))
        val unpairedPunch = parse(router.handle(
            """{"id":532,"method":"transport_set","params":{"punchInPositionBeats":8}}""",
        ))
        val reversedPunch = parse(router.handle(
            """{"id":533,"method":"transport_set","params":{"punchInPositionBeats":16,"punchOutPositionBeats":16}}""",
        ))
        val negativePunch = parse(router.handle(
            """{"id":534,"method":"transport_set","params":{"punchInPositionBeats":-1,"punchOutPositionBeats":16}}""",
        ))
        listOf(
            empty, duration, volume, meter, preRoll, crossfade, postAction,
            unpairedPunch, reversedPunch, negativePunch,
        ).forEach {
            assertFalse(it.get("ok").asBoolean)
            assertEquals("invalid_params", it.getAsJsonObject("error").get("code").asString)
        }
        assertNull(transportCommands.lastSettings)
    }

    @Test
    fun `rejects enabling Punch against an invalid observed range`() {
        val commands = RecordingTransportCommands()
        val invalidRangeRouter = CommandRouter(
            transportSnapshot = {
                TransportSnapshot(
                    punchInPositionBeats = 16.0,
                    punchOutPositionBeats = 8.0,
                )
            },
            transportCommands = commands,
        )
        val response = parse(invalidRangeRouter.handle(
            """{"id":535,"method":"transport_set","params":{"punchInEnabled":true}}""",
        ))
        assertFalse(response.get("ok").asBoolean)
        assertEquals("invalid_state", response.getAsJsonObject("error").get("code").asString)
        assertNull(commands.lastSettings)
    }

    @Test
    fun `starts recording only with explicit confirmation`() {
        val accepted = parse(router.handle(
            """{"id":54,"method":"transport_record","params":{"confirmRecord":true}}""",
        ))
        assertTrue(accepted.get("ok").asBoolean)
        assertEquals(1, transportCommands.recordCount)
        assertTrue(accepted.getAsJsonObject("result").get("createsProjectContent").asBoolean)

        val rejected = parse(router.handle(
            """{"id":55,"method":"transport_record","params":{"confirmRecord":false}}""",
        ))
        assertFalse(rejected.get("ok").asBoolean)
        assertEquals("invalid_params", rejected.getAsJsonObject("error").get("code").asString)
    }

    @Test
    fun `sets guarded automation write state`() {
        val response = parse(router.handle(
            """{"id":56,"method":"transport_set_automation_write","params":{"mode":"touch","arrangerEnabled":true,"launcherEnabled":false,"resetOverrides":true,"confirmAutomationWrite":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        val request = transportCommands.lastAutomationWrite!!
        assertEquals("touch", request.mode)
        assertEquals(true, request.arrangerEnabled)
        assertEquals(false, request.launcherEnabled)
        assertTrue(request.resetOverrides)
    }

    @Test
    fun `rejects unsafe or empty automation write requests`() {
        listOf(
            """{"id":57,"method":"transport_set_automation_write","params":{}}""",
            """{"id":58,"method":"transport_set_automation_write","params":{"mode":"trim"}}""",
            """{"id":59,"method":"transport_set_automation_write","params":{"arrangerEnabled":true}}""",
            """{"id":60,"method":"transport_set_automation_write","params":{"resetOverrides":false}}""",
        ).forEach { json ->
            val response = parse(router.handle(json))
            assertFalse(response.get("ok").asBoolean)
            assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        }
        assertNull(transportCommands.lastAutomationWrite)
    }

    @Test
    fun `sets recording quantization and guarded audio engine state`() {
        val quantization = parse(router.handle(
            """{"id":601,"method":"transport_set_recording_quantization","params":{"grid":"off","quantizeNoteLength":true}}""",
        ))
        assertTrue(quantization.get("ok").asBoolean)
        assertEquals("OFF", transportCommands.lastRecordingQuantization?.grid)
        assertEquals(true, transportCommands.lastRecordingQuantization?.quantizeNoteLength)

        val activate = parse(router.handle(
            """{"id":602,"method":"application_set_audio_engine","params":{"active":true}}""",
        ))
        assertTrue(activate.get("ok").asBoolean)
        assertEquals(true, transportCommands.audioEngineActive)

        val deactivate = parse(router.handle(
            """{"id":603,"method":"application_set_audio_engine","params":{"active":false,"confirmDeactivate":true}}""",
        ))
        assertTrue(deactivate.get("ok").asBoolean)
        assertEquals(false, transportCommands.audioEngineActive)
    }

    @Test
    fun `rejects empty invalid quantization and unconfirmed engine deactivation`() {
        listOf(
            """{"id":604,"method":"transport_set_recording_quantization","params":{}}""",
            """{"id":605,"method":"transport_set_recording_quantization","params":{"grid":"1/64"}}""",
            """{"id":606,"method":"application_set_audio_engine","params":{"active":false}}""",
        ).forEach { json ->
            val response = parse(router.handle(json))
            assertFalse(response.get("ok").asBoolean)
            assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        }
    }

    @Test
    fun `selected clips reports cursor target coordinates`() {
        val result = parse(router.handle("""{"id":3,"method":"get_selected_clips"}""")).getAsJsonObject("result")
        assertTrue(result.get("launcherExists").asBoolean)
        assertFalse(result.get("arrangerExists").asBoolean)
        assertEquals(0, result.get("launcherTrackIndex").asInt)
        assertEquals(2, result.get("launcherSceneIndex").asInt)
        val launcherTrack = result.getAsJsonObject("launcherTrack")
        assertTrue(launcherTrack.get("exists").asBoolean)
        assertEquals("track-piano", launcherTrack.get("channelId").asString)
        assertEquals("Piano", launcherTrack.get("name").asString)
        assertEquals(0, launcherTrack.get("position").asInt)
        assertEquals("Instrument", launcherTrack.get("trackType").asString)
        assertTrue(launcherTrack.get("canHoldNoteData").asBoolean)
        assertFalse(result.getAsJsonObject("arrangerTrack").get("exists").asBoolean)
        val properties = result.getAsJsonObject("launcherProperties")
        assertEquals("Verse", properties.get("name").asString)
        assertEquals(4.0, properties.get("loopLengthBeats").asDouble)
        assertEquals("default", properties.get("launchMode").asString)
        assertTrue(properties.get("launchLegato").asBoolean)
        assertEquals(0.25, properties.get("colorRed").asDouble)
        assertEquals(0.5, properties.get("colorGreen").asDouble)
        assertEquals(0.75, properties.get("colorBlue").asDouble)
        assertEquals(512, properties.get("noteGridStepCapacity").asInt)
        assertEquals(0, properties.get("noteGridStartStep").asInt)
        assertEquals(512, properties.get("noteGridEndStepExclusive").asInt)
        assertFalse(properties.get("canScrollStepsBackwards").asBoolean)
        assertFalse(properties.get("canScrollStepsForwards").asBoolean)
        assertFalse(properties.get("noteGridWindowMayExcludeNotes").asBoolean)
        assertEquals(4, properties.get("playingStep").asInt)
        assertEquals(2, properties.get("observedNoteCount").asInt)
        val observedNote = properties.getAsJsonArray("notes")[1].asJsonObject
        assertEquals(0.25, observedNote.get("startBeat").asDouble)
        assertEquals(64, observedNote.get("pitch").asInt)
        assertTrue(observedNote.get("chanceEnabled").asBoolean)
        assertEquals(0.75, observedNote.get("chance").asDouble)
    }

    @Test
    fun `shows and duplicates the selected Arranger Clip with owner and property guards`() {
        val arrangerSelection = ClipSelectionSnapshot(
            arrangerExists = true,
            arrangerTrack = ClipTrackSnapshot(true, "track-piano", "Piano", 0, "Instrument", true),
            arrangerProperties = ClipPropertiesSnapshot(
                playStartBeats = 1.0,
                playStopBeats = 9.0,
                loopEnabled = true,
                loopStartBeats = 1.0,
                loopLengthBeats = 8.0,
                colorRed = 0.1f,
                colorGreen = 0.2f,
                colorBlue = 0.3f,
            ),
        )
        val arrangerRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot },
            clipSelectionSnapshot = { arrangerSelection },
            clipCommands = clipCommands,
        )
        val guard =
            """"expectedProjectName":"Writing Session","expectedTrackChannelId":"track-piano","expectedTrackName":"Piano","expectedTrackPosition":0,"expectedPlayStartBeats":1.0,"expectedPlayStopBeats":9.0,"expectedLoopEnabled":true,"expectedLoopStartBeats":1.0,"expectedLoopLengthBeats":8.0,"expectedColorRed":0.1,"expectedColorGreen":0.2,"expectedColorBlue":0.3,"confirmSelectionIdentityLimited":true"""
        val shown = parse(arrangerRouter.handle(
            """{"id":31,"method":"arranger_clip_show_in_editor","params":{$guard}}""",
        ))
        val duplicated = parse(arrangerRouter.handle(
            """{"id":32,"method":"arranger_clip_duplicate_unspecified","params":{$guard,"confirmDuplicate":true,"confirmUnspecifiedDestination":true}}""",
        ))

        listOf(shown, duplicated).forEach { assertTrue(it.get("ok").asBoolean, it.toString()) }
        val expectedRequest = SelectedArrangerClipGuardRequest(
            "Writing Session", "track-piano", "Piano", 0,
            1.0, 9.0, true, 1.0, 8.0, 0.1f, 0.2f, 0.3f,
        )
        assertEquals(expectedRequest, clipCommands.lastArrangerShowRequest)
        assertEquals(expectedRequest, clipCommands.lastArrangerDuplicateRequest)
        val shownResult = shown.getAsJsonObject("result")
        assertEquals("track-piano", shownResult.get("trackChannelId").asString)
        assertEquals("Instrument", shownResult.get("trackType").asString)
        assertTrue(shownResult.get("selectionIdentityLimited").asBoolean)
        assertFalse(shownResult.get("clipStableIdSupported").asBoolean)
        assertFalse(shownResult.get("timelinePositionObservable").asBoolean)
        assertTrue(shownResult.get("changesBitwigUi").asBoolean)
        assertFalse(shownResult.get("projectContentModified").asBoolean)
        val duplicateResult = duplicated.getAsJsonObject("result")
        assertTrue(duplicateResult.get("projectContentCreated").asBoolean)
        assertFalse(duplicateResult.get("sourceTimelinePositionObservable").asBoolean)
        assertFalse(duplicateResult.get("destinationSemanticsDocumented").asBoolean)
        assertFalse(duplicateResult.get("destinationAddressObservableFromCommand").asBoolean)
        assertTrue(duplicateResult.get("inventoryRefreshPending").asBoolean)
    }

    @Test
    fun `rejects stale unsafe or under confirmed selected Arranger Clip operations`() {
        val arrangerSelection = ClipSelectionSnapshot(
            arrangerExists = true,
            arrangerTrack = ClipTrackSnapshot(true, "track-piano", "Piano", 0, "Instrument", true),
            arrangerProperties = ClipPropertiesSnapshot(
                playStartBeats = 1.0,
                playStopBeats = 9.0,
                loopEnabled = true,
                loopStartBeats = 1.0,
                loopLengthBeats = 8.0,
                colorRed = 0.1f,
                colorGreen = 0.2f,
                colorBlue = 0.3f,
            ),
        )
        val arrangerRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot },
            clipSelectionSnapshot = { arrangerSelection },
            clipCommands = clipCommands,
        )
        val base =
            """"expectedProjectName":"Writing Session","expectedTrackChannelId":"track-piano","expectedTrackName":"Piano","expectedTrackPosition":0,"expectedPlayStartBeats":1.0,"expectedPlayStopBeats":9.0,"expectedLoopEnabled":true,"expectedLoopStartBeats":1.0,"expectedLoopLengthBeats":8.0,"expectedColorRed":0.1,"expectedColorGreen":0.2,"expectedColorBlue":0.3"""
        listOf(
            """{"id":33,"method":"arranger_clip_show_in_editor","params":{$base,"confirmSelectionIdentityLimited":false}}""" to "invalid_params",
            """{"id":34,"method":"arranger_clip_show_in_editor","params":{${base.replace("Writing Session", "Old Project")},"confirmSelectionIdentityLimited":true}}""" to "invalid_state",
            """{"id":35,"method":"arranger_clip_show_in_editor","params":{${base.replace("track-piano", "old-track")},"confirmSelectionIdentityLimited":true}}""" to "invalid_state",
            """{"id":36,"method":"arranger_clip_show_in_editor","params":{${base.replace("\"expectedPlayStopBeats\":9.0", "\"expectedPlayStopBeats\":8.0")},"confirmSelectionIdentityLimited":true}}""" to "invalid_state",
            """{"id":37,"method":"arranger_clip_show_in_editor","params":{${base.replace("\"expectedColorBlue\":0.3", "\"expectedColorBlue\":1.1")},"confirmSelectionIdentityLimited":true}}""" to "invalid_params",
            """{"id":38,"method":"arranger_clip_duplicate_unspecified","params":{$base,"confirmSelectionIdentityLimited":true,"confirmDuplicate":false,"confirmUnspecifiedDestination":true}}""" to "invalid_params",
            """{"id":39,"method":"arranger_clip_duplicate_unspecified","params":{$base,"confirmSelectionIdentityLimited":true,"confirmDuplicate":true,"confirmUnspecifiedDestination":false}}""" to "invalid_params",
        ).forEach { (request, expectedCode) ->
            val response = parse(arrangerRouter.handle(request))
            assertEquals(expectedCode, response.getAsJsonObject("error").get("code").asString, response.toString())
        }
        assertNull(clipCommands.lastArrangerShowRequest)
        assertNull(clipCommands.lastArrangerDuplicateRequest)
    }

    @Test
    fun `edits selected Arranger Clip properties notes transforms and content with full guards`() {
        val arrangerSelection = ClipSelectionSnapshot(
            arrangerExists = true,
            arrangerTrack = ClipTrackSnapshot(true, "track-piano", "Piano", 0, "Instrument", true),
            arrangerProperties = ClipPropertiesSnapshot(
                shuffleEnabled = true,
                accentNormalized = 0.4,
                playStartBeats = 1.0,
                playStopBeats = 9.0,
                loopEnabled = true,
                loopStartBeats = 1.0,
                loopLengthBeats = 8.0,
                colorRed = 0.1f,
                colorGreen = 0.2f,
                colorBlue = 0.3f,
                noteGridStepSizeBeats = 0.25,
                observedNoteCount = 2,
                notesTruncated = false,
                notes = listOf(
                    clipNoteSnapshot(0, 60),
                    clipNoteSnapshot(1, 64),
                ),
            ),
        )
        val arrangerRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot },
            clipSelectionSnapshot = { arrangerSelection },
            clipCommands = clipCommands,
        )
        val identityGuard =
            """"expectedProjectName":"Writing Session","expectedTrackChannelId":"track-piano","expectedTrackName":"Piano","expectedTrackPosition":0,"expectedPlayStartBeats":1.0,"expectedPlayStopBeats":9.0,"expectedLoopEnabled":true,"expectedLoopStartBeats":1.0,"expectedLoopLengthBeats":8.0,"expectedColorRed":0.1,"expectedColorGreen":0.2,"expectedColorBlue":0.3,"confirmSelectionIdentityLimited":true"""
        val contentGuard = "$identityGuard,\"expectedShuffleEnabled\":true,\"expectedAccentNormalized\":0.4"
        val noteGuard =
            "$contentGuard,\"expectedNoteGridStepSizeBeats\":0.25,\"expectedObservedNoteCount\":2,\"expectedNotesTruncated\":false"

        val properties = parse(arrangerRouter.handle(
            """{"id":40,"method":"arranger_clip_set_properties","params":{$contentGuard,"name":"Verse A","confirmNameUnobservable":true,"accentNormalized":0.6,"loopLengthBeats":4.0}}""",
        ))
        val edit = parse(arrangerRouter.handle(
            """{"id":41,"method":"arranger_clip_edit_notes","params":{$noteGuard,"updateNotes":[{"startBeat":0.0,"pitch":60,"velocityNormalized":0.75}],"moveNotes":[{"sourceStartBeat":0.25,"sourcePitch":64,"destinationStartBeat":0.5,"destinationPitch":67}]}}""",
        ))
        val transform = parse(arrangerRouter.handle(
            """{"id":42,"method":"arranger_clip_transform","params":{$noteGuard,"transposeSemitones":12,"quantizeAmount":0.5,"confirmTransform":true}}""",
        ))
        val duplicateContent = parse(arrangerRouter.handle(
            """{"id":43,"method":"arranger_clip_duplicate_content","params":{$contentGuard,"confirmDuplicateContent":true}}""",
        ))

        listOf(properties, edit, transform, duplicateContent).forEach {
            assertTrue(it.get("ok").asBoolean, it.toString())
        }
        assertEquals("Verse A", clipCommands.lastArrangerPropertiesRequest?.name)
        assertEquals(0.6, clipCommands.lastArrangerPropertiesRequest?.accentNormalized)
        assertEquals(true, clipCommands.lastArrangerPropertiesGuard?.expectedShuffleEnabled)
        assertEquals(0.4, clipCommands.lastArrangerPropertiesGuard?.expectedAccentNormalized)
        assertEquals(1, clipCommands.lastArrangerNoteEditRequest?.moveNotes?.size)
        assertEquals(1, clipCommands.lastArrangerNoteEditRequest?.updateNotes?.size)
        assertEquals(2, clipCommands.lastArrangerNoteEditGuard?.expectedObservedNoteCount)
        assertEquals(12, clipCommands.lastArrangerTransformRequest?.transposeSemitones)
        assertEquals(0.5, clipCommands.lastArrangerTransformRequest?.quantizeAmount)
        assertEquals(0.25, clipCommands.lastArrangerTransformGuard?.expectedNoteGridStepSizeBeats)
        assertEquals("track-piano", clipCommands.lastArrangerDuplicateContentRequest?.expectedTrackChannelId)
        val propertyResult = properties.getAsJsonObject("result")
        assertFalse(propertyResult.get("nameObservableAfterWrite").asBoolean)
        assertTrue(propertyResult.get("selectionIdentityLimited").asBoolean)
        val editResult = edit.getAsJsonObject("result")
        assertEquals(1, editResult.get("movedNoteCount").asInt)
        assertEquals(1, editResult.get("updatedNoteCount").asInt)
        assertTrue(editResult.get("noteSnapshotWindowLimited").asBoolean)
        val transformResult = transform.getAsJsonObject("result")
        assertTrue(transformResult.get("entireClip").asBoolean)
        assertTrue(transformResult.get("noteLengthsPreservedByQuantize").asBoolean)
        val duplicateResult = duplicateContent.getAsJsonObject("result")
        assertTrue(duplicateResult.get("supportsMidiOrAudioContent").asBoolean)
        assertFalse(duplicateResult.get("resultingContentRangeDocumented").asBoolean)
    }

    @Test
    fun `rejects invalid stale or under confirmed selected Arranger Clip edits`() {
        val arrangerSelection = ClipSelectionSnapshot(
            arrangerExists = true,
            arrangerTrack = ClipTrackSnapshot(true, "track-piano", "Piano", 0, "Instrument", true),
            arrangerProperties = ClipPropertiesSnapshot(
                shuffleEnabled = true,
                accentNormalized = 0.4,
                playStartBeats = 1.0,
                playStopBeats = 9.0,
                loopEnabled = true,
                loopStartBeats = 1.0,
                loopLengthBeats = 8.0,
                colorRed = 0.1f,
                colorGreen = 0.2f,
                colorBlue = 0.3f,
                noteGridStepSizeBeats = 0.25,
                observedNoteCount = 1,
                notes = listOf(clipNoteSnapshot(0, 60)),
            ),
        )
        val arrangerRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot },
            clipSelectionSnapshot = { arrangerSelection },
            clipCommands = clipCommands,
        )
        val identityGuard =
            """"expectedProjectName":"Writing Session","expectedTrackChannelId":"track-piano","expectedTrackName":"Piano","expectedTrackPosition":0,"expectedPlayStartBeats":1.0,"expectedPlayStopBeats":9.0,"expectedLoopEnabled":true,"expectedLoopStartBeats":1.0,"expectedLoopLengthBeats":8.0,"expectedColorRed":0.1,"expectedColorGreen":0.2,"expectedColorBlue":0.3,"confirmSelectionIdentityLimited":true"""
        val contentGuard = "$identityGuard,\"expectedShuffleEnabled\":true,\"expectedAccentNormalized\":0.4"
        val noteGuard =
            "$contentGuard,\"expectedNoteGridStepSizeBeats\":0.25,\"expectedObservedNoteCount\":1,\"expectedNotesTruncated\":false"
        listOf(
            """{"id":44,"method":"arranger_clip_set_properties","params":{$contentGuard}}""" to "invalid_params",
            """{"id":45,"method":"arranger_clip_set_properties","params":{$contentGuard,"name":"Unobservable"}}""" to "invalid_params",
            """{"id":46,"method":"arranger_clip_set_properties","params":{$contentGuard,"colorRed":0.1}}""" to "invalid_params",
            """{"id":47,"method":"arranger_clip_set_properties","params":{${contentGuard.replace("0.4", "0.5")},"loopEnabled":false}}""" to "invalid_state",
            """{"id":48,"method":"arranger_clip_edit_notes","params":{$noteGuard,"clearNotes":[{"startBeat":0.25,"pitch":64}]}}""" to "invalid_state",
            """{"id":49,"method":"arranger_clip_transform","params":{$noteGuard,"transposeSemitones":0,"confirmTransform":true}}""" to "invalid_params",
            """{"id":50,"method":"arranger_clip_transform","params":{$noteGuard,"transposeSemitones":1,"confirmTransform":false}}""" to "invalid_params",
            """{"id":51,"method":"arranger_clip_duplicate_content","params":{$contentGuard,"confirmDuplicateContent":false}}""" to "invalid_params",
            """{"id":52,"method":"arranger_clip_transform","params":{${noteGuard.replace("\"expectedObservedNoteCount\":1", "\"expectedObservedNoteCount\":2")},"transposeSemitones":1,"confirmTransform":true}}""" to "invalid_state",
        ).forEach { (request, code) ->
            val response = parse(arrangerRouter.handle(request))
            assertEquals(code, response.getAsJsonObject("error").get("code").asString, response.toString())
        }
        assertNull(clipCommands.lastArrangerPropertiesRequest)
        assertNull(clipCommands.lastArrangerNoteEditRequest)
        assertNull(clipCommands.lastArrangerTransformRequest)
        assertNull(clipCommands.lastArrangerDuplicateContentRequest)
    }

    @Test
    fun `guardedly appends or replaces expressive selected Arranger notes`() {
        val notes = listOf(clipNoteSnapshot(0, 60), clipNoteSnapshot(1, 64))
        fun selection(truncated: Boolean) = ClipSelectionSnapshot(
            arrangerExists = true,
            arrangerTrack = ClipTrackSnapshot(true, "track-piano", "Piano", 0, "Instrument", true),
            arrangerProperties = ClipPropertiesSnapshot(
                shuffleEnabled = true,
                accentNormalized = 0.4,
                playStartBeats = 1.0,
                playStopBeats = 9.0,
                loopEnabled = true,
                loopStartBeats = 1.0,
                loopLengthBeats = 8.0,
                colorRed = 0.1f,
                colorGreen = 0.2f,
                colorBlue = 0.3f,
                noteGridStepSizeBeats = 0.25,
                observedNoteCount = 2,
                notesTruncated = truncated,
                notes = notes,
            ),
        )
        val identityGuard =
            """"expectedProjectName":"Writing Session","expectedTrackChannelId":"track-piano","expectedTrackName":"Piano","expectedTrackPosition":0,"expectedPlayStartBeats":1.0,"expectedPlayStopBeats":9.0,"expectedLoopEnabled":true,"expectedLoopStartBeats":1.0,"expectedLoopLengthBeats":8.0,"expectedColorRed":0.1,"expectedColorGreen":0.2,"expectedColorBlue":0.3,"confirmSelectionIdentityLimited":true,"expectedShuffleEnabled":true,"expectedAccentNormalized":0.4,"expectedNoteGridStepSizeBeats":0.25,"expectedObservedNoteCount":2"""
        val appendRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot },
            clipSelectionSnapshot = { selection(false) },
            clipCommands = clipCommands,
        )
        val appended = parse(appendRouter.handle(
            """{"id":53,"method":"arranger_clip_write_notes","params":{$identityGuard,"expectedNotesTruncated":false,"writeMode":"append","defaultVelocity":96,"defaultChannel":2,"notes":[[0.5,67,0.5]],"noteExpressions":[{"noteIndex":0,"chance":0.75,"pressure":0.6}]}}""",
        ))
        assertTrue(appended.get("ok").asBoolean, appended.toString())
        assertEquals(ClipTarget.ARRANGER, clipCommands.lastArrangerWriteRequest?.target)
        assertFalse(checkNotNull(clipCommands.lastArrangerWriteRequest).replaceExisting)
        assertEquals(2, clipCommands.lastArrangerWriteRequest?.notes?.single()?.step)
        assertEquals(96, clipCommands.lastArrangerWriteRequest?.notes?.single()?.velocity)
        assertEquals(2, clipCommands.lastArrangerWriteRequest?.notes?.single()?.channel)
        assertEquals(
            NoteExpression(chance = 0.75, pressure = 0.6),
            clipCommands.lastArrangerWriteRequest?.notes?.single()?.expression,
        )
        assertEquals(false, clipCommands.lastArrangerWriteConfirmClearAllNotes)
        val appendResult = appended.getAsJsonObject("result")
        assertEquals("append", appendResult.get("writeMode").asString)
        assertTrue(appendResult.get("destinationCellsVerifiedEmpty").asBoolean)
        assertFalse(appendResult.get("clearAllNotesRequested").asBoolean)
        assertFalse(appendResult.get("unobservedNotesMayBeCleared").asBoolean)

        val replaceRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot },
            clipSelectionSnapshot = { selection(true) },
            clipCommands = clipCommands,
        )
        val replaced = parse(replaceRouter.handle(
            """{"id":54,"method":"arranger_clip_write_notes","params":{$identityGuard,"expectedNotesTruncated":true,"writeMode":"replace_all","confirmClearAllNotes":true,"notes":[[0,72,1,110,0]]}}""",
        ))
        assertTrue(replaced.get("ok").asBoolean, replaced.toString())
        assertTrue(checkNotNull(clipCommands.lastArrangerWriteRequest).replaceExisting)
        assertEquals(true, clipCommands.lastArrangerWriteConfirmClearAllNotes)
        val replaceResult = replaced.getAsJsonObject("result")
        assertEquals("replace_all", replaceResult.get("writeMode").asString)
        assertTrue(replaceResult.get("clearAllNotesRequested").asBoolean)
        assertTrue(replaceResult.get("clearAllNotesConfirmed").asBoolean)
        assertTrue(replaceResult.get("unobservedNotesMayBeCleared").asBoolean)
        assertEquals("all_notes_in_grid", replaceResult.get("officialClearStepsScope").asString)
    }

    @Test
    fun `rejects unsafe selected Arranger batch note writes`() {
        fun selection(truncated: Boolean, canHoldNoteData: Boolean = true) = ClipSelectionSnapshot(
            arrangerExists = true,
            arrangerTrack = ClipTrackSnapshot(
                true, "track-piano", "Piano", 0, "Instrument", canHoldNoteData,
            ),
            arrangerProperties = ClipPropertiesSnapshot(
                shuffleEnabled = true,
                accentNormalized = 0.4,
                playStartBeats = 1.0,
                playStopBeats = 9.0,
                loopEnabled = true,
                loopStartBeats = 1.0,
                loopLengthBeats = 8.0,
                colorRed = 0.1f,
                colorGreen = 0.2f,
                colorBlue = 0.3f,
                noteGridStepSizeBeats = 0.25,
                observedNoteCount = 1,
                notesTruncated = truncated,
                notes = listOf(clipNoteSnapshot(0, 60)),
            ),
        )
        val current = arrayOf(selection(false))
        val arrangerRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot },
            clipSelectionSnapshot = { current[0] },
            clipCommands = clipCommands,
        )
        val guard =
            """"expectedProjectName":"Writing Session","expectedTrackChannelId":"track-piano","expectedTrackName":"Piano","expectedTrackPosition":0,"expectedPlayStartBeats":1.0,"expectedPlayStopBeats":9.0,"expectedLoopEnabled":true,"expectedLoopStartBeats":1.0,"expectedLoopLengthBeats":8.0,"expectedColorRed":0.1,"expectedColorGreen":0.2,"expectedColorBlue":0.3,"confirmSelectionIdentityLimited":true,"expectedShuffleEnabled":true,"expectedAccentNormalized":0.4,"expectedNoteGridStepSizeBeats":0.25,"expectedObservedNoteCount":1"""
        val cases = mutableListOf(
            """{"id":55,"method":"arranger_clip_write_notes","params":{$guard,"expectedNotesTruncated":false,"writeMode":"append","notes":[[0,60,1]]}}""" to "invalid_state",
            """{"id":56,"method":"arranger_clip_write_notes","params":{$guard,"expectedNotesTruncated":false,"writeMode":"append","notes":[[0.25,64,1],[0.25,64,0.5]]}}""" to "invalid_params",
            """{"id":57,"method":"arranger_clip_write_notes","params":{$guard,"expectedNotesTruncated":false,"writeMode":"replace_all","notes":[[0,72,1]]}}""" to "invalid_params",
            """{"id":58,"method":"arranger_clip_write_notes","params":{$guard,"expectedNotesTruncated":false,"writeMode":"replace_all","confirmClearAllNotes":false,"notes":[[0,72,1]]}}""" to "invalid_params",
            """{"id":59,"method":"arranger_clip_write_notes","params":{$guard,"expectedNotesTruncated":false,"writeMode":"append","confirmClearAllNotes":true,"notes":[[0.25,64,1]]}}""" to "invalid_params",
            """{"id":60,"method":"arranger_clip_write_notes","params":{${guard.replace("\"expectedObservedNoteCount\":1", "\"expectedObservedNoteCount\":2")},"expectedNotesTruncated":false,"writeMode":"append","notes":[[0.25,64,1]]}}""" to "invalid_state",
        )
        cases.forEach { (request, expectedCode) ->
            val response = parse(arrangerRouter.handle(request))
            assertEquals(expectedCode, response.getAsJsonObject("error").get("code").asString, response.toString())
        }
        current[0] = selection(true)
        val truncated = parse(arrangerRouter.handle(
            """{"id":61,"method":"arranger_clip_write_notes","params":{$guard,"expectedNotesTruncated":true,"writeMode":"append","notes":[[0.25,64,1]]}}""",
        ))
        assertEquals("invalid_state", truncated.getAsJsonObject("error").get("code").asString)
        current[0] = selection(false, canHoldNoteData = false)
        val audioTrack = parse(arrangerRouter.handle(
            """{"id":62,"method":"arranger_clip_write_notes","params":{$guard,"expectedNotesTruncated":false,"writeMode":"append","notes":[[0.25,64,1]]}}""",
        ))
        assertEquals("invalid_state", audioTrack.getAsJsonObject("error").get("code").asString)
        assertNull(clipCommands.lastArrangerWriteRequest)
    }

    @Test
    fun `project tracks include instruments presets and launcher patterns`() {
        val result = parse(router.handle("""{"id":4,"method":"get_project_tracks"}""")).getAsJsonObject("result")
        assertTrue(result.get("ready").asBoolean)
        assertEquals(2, result.get("totalTrackCount").asInt)
        assertFalse(result.get("arrangerClipEnumerationSupported").asBoolean)
        val auditionSession = result.getAsJsonObject("trackNoteAuditionSession")
        assertEquals("released", auditionSession.get("status").asString)
        assertEquals("track-note-audition-6", auditionSession.get("sessionId").asString)
        assertEquals("track-drums", auditionSession.get("channelId").asString)
        assertEquals(36, auditionSession.getAsJsonArray("notes")[0].asJsonObject.get("pitch").asInt)
        assertEquals("automatic", auditionSession.get("releaseReason").asString)
        val piano = result.getAsJsonArray("tracks")[0].asJsonObject
        assertEquals("Piano", piano.get("name").asString)
        assertEquals("Instrument", piano.get("trackType").asString)
        assertEquals("Soft Piano", piano.get("primaryDevicePresetName").asString)
        assertEquals("Kontakt 8", piano.getAsJsonArray("instrumentDevices")[0].asJsonObject.get("name").asString)
        assertEquals("Grand Piano", piano.getAsJsonArray("instrumentDevices")[0].asJsonObject.get("presetName").asString)
        assertEquals(1, piano.get("launcherPatternCount").asInt)
        assertEquals(2, piano.getAsJsonArray("launcherPatterns")[0].asJsonObject.get("sceneIndex").asInt)
        val drums = result.getAsJsonArray("tracks")[1].asJsonObject
        assertEquals(3, drums.getAsJsonArray("pitchNames").size())
        assertEquals(36, drums.getAsJsonArray("pitchNames")[0].asJsonObject.get("pitch").asInt)
        assertEquals("Snare", drums.getAsJsonArray("pitchNames")[1].asJsonObject.get("name").asString)
        assertTrue(drums.get("playingNotesReady").asBoolean)
        assertEquals(2, drums.getAsJsonArray("playingNotes").size())
        assertEquals(36, drums.getAsJsonArray("playingNotes")[0].asJsonObject.get("pitch").asInt)
        assertEquals(110, drums.getAsJsonArray("playingNotes")[0].asJsonObject.get("velocity").asInt)
    }

    @Test
    fun `project serializes metadata hierarchy and mixer snapshot`() {
        val result = parse(router.handle("""{"id":18,"method":"get_project"}""")).getAsJsonObject("result")
        assertEquals("Writing Session", result.get("projectName").asString)
        assertTrue(result.get("modified").asBoolean)
        assertTrue(result.get("canUndo").asBoolean)
        assertFalse(result.get("canRedo").asBoolean)
        assertEquals(0.65, result.get("cueVolumeNormalized").asDouble)
        assertEquals(-4.2, result.get("cueVolumeRaw").asDouble)
        assertEquals("-4.20 dB", result.get("cueVolumeDisplay").asString)
        assertEquals(0.25, result.get("cueMixNormalized").asDouble)
        assertEquals("25%", result.get("cueMixDisplay").asString)
        assertTrue(result.get("hasSoloedTracks").asBoolean)
        assertTrue(result.get("hasMutedTracks").asBoolean)
        assertTrue(result.get("hasArmedTracks").asBoolean)
        assertEquals(64, result.get("trackCapacity").asInt)
        assertEquals(0, result.get("trackScrollPosition").asInt)
        assertEquals(0, result.get("sceneScrollPosition").asInt)
        assertFalse(result.get("tracksBeforeWindow").asBoolean)
        assertFalse(result.get("tracksAfterWindow").asBoolean)
        assertFalse(result.get("scenesBeforeWindow").asBoolean)
        assertFalse(result.get("scenesAfterWindow").asBoolean)
        assertFalse(result.get("tracksTruncated").asBoolean)
        assertEquals(7, result.get("sendTargetRevision").asLong)
        assertEquals(42, result.get("projectObservationRevision").asLong)
        assertEquals(7, result.get("projectChangeRevision").asLong)
        val rootGroup = result.getAsJsonObject("rootTrackGroup")
        assertTrue(rootGroup.get("ready").asBoolean)
        assertEquals("project-root", rootGroup.get("channelId").asString)
        val shownGroup = result.getAsJsonObject("shownTopLevelTrackGroup")
        assertTrue(shownGroup.get("ready").asBoolean)
        assertEquals("track-band", shownGroup.get("channelId").asString)
        assertEquals("Band", shownGroup.get("name").asString)

        val master = result.getAsJsonObject("master")
        assertTrue(master.get("ready").asBoolean)
        assertEquals("master-main", master.get("channelId").asString)
        assertEquals("Master", master.get("name").asString)
        assertEquals(0.8, master.get("volumeNormalized").asDouble)
        assertEquals("-3.00 dB", master.get("volumeDisplay").asString)
        assertEquals(110, master.get("vuPeakLeft").asInt)
        assertEquals(80, master.get("vuRmsRight").asInt)
        assertTrue(master.get("vuObservationReady").asBoolean)
        assertEquals(2, master.get("deviceCount").asInt)
        assertEquals(16, master.get("deviceCapacity").asInt)
        assertFalse(master.get("devicesTruncated").asBoolean)
        assertEquals("Peak Limiter", master.getAsJsonArray("devices")[1].asJsonObject.get("name").asString)
        val masterFocus = master.getAsJsonObject("deviceParameterFocus")
        assertTrue(masterFocus.get("ready").asBoolean)
        assertEquals("Mastering", masterFocus.get("selectedPageName").asString)
        assertEquals("limiter-gain", masterFocus.getAsJsonArray("directParameters")[0]
            .asJsonObject.get("id").asString)

        val track = result.getAsJsonArray("tracks")[0].asJsonObject
        assertEquals(0, track.get("observedBankIndex").asInt)
        assertEquals(0, track.get("position").asInt)
        assertEquals("track-piano", track.get("channelId").asString)
        assertEquals(1, track.get("channelIndex").asInt)
        assertTrue(track.get("isGroup").asBoolean)
        assertTrue(track.get("isGroupExpanded").asBoolean)
        assertTrue(track.get("selectedInEditor").asBoolean)
        assertFalse(track.get("selectedInMixer").asBoolean)
        assertEquals("track-band", track.get("parentChannelId").asString)
        assertEquals("Band", track.get("parentName").asString)
        assertTrue(track.get("activated").asBoolean)
        assertEquals(0.72, track.get("volumeNormalized").asDouble)
        assertEquals(0.341, track.get("volumeRaw").asDouble)
        assertEquals("-6.02 dB", track.get("volumeDisplay").asString)
        assertEquals(0.5, track.get("panNormalized").asDouble)
        assertEquals(0.0, track.get("panRaw").asDouble)
        assertEquals("0.00", track.get("panDisplay").asString)
        assertFalse(track.get("muted").asBoolean)
        assertTrue(track.get("soloed").asBoolean)
        assertFalse(track.get("armed").asBoolean)
        assertEquals(0.15, track.get("colorRed").asDouble, 0.000001)
        assertEquals(0.35, track.get("colorGreen").asDouble, 0.000001)
        assertEquals(0.75, track.get("colorBlue").asDouble, 0.000001)
        assertFalse(track.get("canHoldAudioData").asBoolean)
        assertTrue(track.get("monitoring").asBoolean)
        assertEquals("Auto", track.get("monitorMode").asString)
        assertEquals("A", track.get("crossFadeMode").asString)
        assertFalse(track.get("effectTrackPreFader").asBoolean)
        assertTrue(track.get("hasNoteInputSelected").asBoolean)
        assertFalse(track.get("hasAudioInputSelected").asBoolean)
        assertFalse(track.get("mutedBySolo").asBoolean)
        assertFalse(track.get("launcherStopped").asBoolean)
        assertTrue(track.get("launcherQueuedForStop").asBoolean)
        assertEquals(96, track.get("vuPeakLeft").asInt)
        assertEquals(70, track.get("vuRmsRight").asInt)
        assertTrue(track.get("vuObservationReady").asBoolean)
        val deviceUi = track.getAsJsonArray("devices")[1].asJsonObject
        assertTrue(deviceUi.get("windowOpen").asBoolean)
        assertTrue(deviceUi.get("expanded").asBoolean)
        assertTrue(deviceUi.get("remoteControlsSectionVisible").asBoolean)
        assertFalse(deviceUi.get("parameterPageSectionVisible").asBoolean)
        val send = track.getAsJsonArray("sends")[0].asJsonObject
        assertEquals("Reverb", send.get("name").asString)
        assertEquals(0.35, send.get("valueNormalized").asDouble)
        assertEquals("-9.00 dB", send.get("valueDisplay").asString)
        assertEquals("POST", send.get("mode").asString)
        assertTrue(send.get("enabled").asBoolean)
        assertTrue(send.get("targetIdentityReady").asBoolean)
        assertEquals(0.4, send.get("targetColorRed").asDouble, 0.000001)
        assertEquals(7, send.get("targetRevision").asLong)
        val pattern = track.getAsJsonArray("launcherPatterns")[0].asJsonObject
        assertTrue(pattern.get("selected").asBoolean)
        assertTrue(pattern.get("playing").asBoolean)
        assertFalse(pattern.get("recording").asBoolean)
        assertEquals(0.2, pattern.get("colorRed").asDouble, 0.000001)
        assertEquals(0.4, pattern.get("colorGreen").asDouble, 0.000001)
        assertEquals(0.8, pattern.get("colorBlue").asDouble, 0.000001)

        val intro = result.getAsJsonArray("scenes")[0].asJsonObject
        assertEquals(0, intro.get("observedBankIndex").asInt)
        assertEquals(0, intro.get("position").asInt)
        assertEquals("Intro", intro.get("name").asString)
        assertEquals(1, intro.get("clipCount").asInt)
        assertEquals(0.9, intro.get("colorRed").asDouble, 0.000001)
        assertEquals(0.2, intro.get("colorGreen").asDouble, 0.000001)
        assertEquals(0.1, intro.get("colorBlue").asDouble, 0.000001)
        assertTrue(intro.get("selectedInEditor").asBoolean)
        assertFalse(result.get("scenesTruncated").asBoolean)

        assertTrue(result.get("cueMarkersReady").asBoolean)
        assertEquals(2, result.get("totalCueMarkerCount").asInt)
        assertEquals(256, result.get("cueMarkerCapacity").asInt)
        assertFalse(result.get("cueMarkersTruncated").asBoolean)
        val cueMarker = result.getAsJsonArray("cueMarkers")[1].asJsonObject
        assertEquals(1, cueMarker.get("observedBankIndex").asInt)
        assertEquals("Verse", cueMarker.get("name").asString)
        assertEquals(16.0, cueMarker.get("positionBeats").asDouble)
        assertEquals(0.9f, cueMarker.get("colorBlue").asFloat)
    }

    @Test
    fun `pages and filters bounded VU history with freshness and gap reporting`() {
        fun level(value: Int) = VuMeterLevelSnapshot(
            ready = true,
            peakLeft = value,
            peakRight = value - 1,
            rmsLeft = value - 10,
            rmsRight = value - 11,
            peakLeftNormalized = value / 127.0,
            peakRightNormalized = (value - 1) / 127.0,
            rmsLeftNormalized = (value - 10) / 127.0,
            rmsRightNormalized = (value - 11) / 127.0,
        )
        fun frame(sequence: Long, value: Int) = VuMeterFrameSnapshot(
            sequence = sequence,
            capturedAtMilliseconds = sequence * 100,
            master = VuMeterChannelSnapshot(channelId = "master-main", name = "Master", level = level(value)),
            tracks = listOf(
                VuMeterChannelSnapshot(0, "track-piano", "Piano", level(value - 5)),
                VuMeterChannelSnapshot(1, "track-drums", "Drums", level(value - 8)),
            ),
        )
        val meterRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            vuMeterHistorySnapshot = {
                VuMeterHistorySnapshot(
                    ready = true,
                    range = 128,
                    sampleIntervalMilliseconds = 100,
                    capacity = 3,
                    extensionUptimeMilliseconds = 550,
                    oldestAvailableSequence = 3,
                    latestSequence = 5,
                    framesDropped = 2,
                    frames = listOf(frame(3, 100), frame(4, 105), frame(5, 110)),
                )
            },
        )
        val response = parse(meterRouter.handle(
            """{"id":310,"method":"get_vu_history","params":{"afterSequence":3,"maximumFrames":1,"trackChannelIds":["track-piano"],"includeMaster":false}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        val result = response.getAsJsonObject("result")
        assertEquals(4, result.get("firstReturnedSequence").asLong)
        assertTrue(result.get("framesTruncatedByRequest").asBoolean)
        assertFalse(result.get("historyGap").asBoolean)
        assertEquals(50, result.get("latestCaptureAgeMilliseconds").asLong)
        assertTrue(result.get("rangeValuesAreScaledNotDecibels").asBoolean)
        assertFalse(result.get("decibelConversionSupported").asBoolean)
        val frame = result.getAsJsonArray("frames")[0].asJsonObject
        assertTrue(frame.get("master").isJsonNull)
        assertEquals(1, frame.getAsJsonArray("tracks").size())
        assertEquals("track-piano", frame.getAsJsonArray("tracks")[0].asJsonObject.get("channelId").asString)
        val summary = result.getAsJsonObject("summary")
        assertTrue(summary.get("master").isJsonNull)
        val pianoSummary = summary.getAsJsonArray("tracks")[0].asJsonObject
        assertEquals(1, pianoSummary.get("readyFrameCount").asInt)
        assertEquals(100, pianoSummary.get("maximumPeakLeft").asInt)
        assertTrue(summary.get("rangeCeilingMeansObservedScaleMaximumNotProvenAudioClipping").asBoolean)

        val gap = parse(meterRouter.handle(
            """{"id":311,"method":"get_vu_history","params":{"afterSequence":0,"maximumFrames":1}}""",
        )).getAsJsonObject("result")
        assertTrue(gap.get("historyGap").asBoolean)
        assertEquals(2, gap.get("framesDroppedByBuffer").asLong)
    }

    @Test
    fun `polls Send target name and color changes without claiming stable target IDs`() {
        fun identity(name: String, red: Float) = SendTargetIdentitySnapshot(name, red, 0.2f, 0.8f)
        val feed = SendTargetChangeFeedSnapshot(
            capacity = 3,
            extensionUptimeMilliseconds = 900,
            oldestAvailableRevision = 4,
            latestRevision = 6,
            changesDropped = 3,
            changes = listOf(
                SendTargetChangeSnapshot(4, 400, "target_observed", 0, "track-piano", "Piano", 0, null, identity("Reverb", 0.4f)),
                SendTargetChangeSnapshot(5, 600, "target_changed", 0, "track-piano", "Piano", 0, identity("Reverb", 0.4f), identity("Long Verb", 0.5f)),
                SendTargetChangeSnapshot(6, 800, "removed", 0, "track-piano", "Piano", 0, identity("Long Verb", 0.5f), null),
            ),
        )
        val feedRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            sendTargetChangeFeedSnapshot = { feed },
        )
        val response = parse(feedRouter.handle(
            """{"id":312,"method":"get_send_target_changes","params":{"afterRevision":4,"maximumChanges":1,"trackChannelIds":["track-piano"],"includeInitialObservations":false}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        val result = response.getAsJsonObject("result")
        assertFalse(result.get("targetStableIdSupported").asBoolean)
        assertEquals(5, result.get("firstReturnedRevision").asLong)
        assertTrue(result.get("changesTruncatedByRequest").asBoolean)
        assertEquals(100, result.get("latestChangeAgeMilliseconds").asLong)
        val change = result.getAsJsonArray("changes")[0].asJsonObject
        assertEquals("target_changed", change.get("kind").asString)
        assertEquals("Long Verb", change.getAsJsonObject("current").get("name").asString)
    }

    @Test
    fun `polls filtered coalesced project changes with global revision progress`() {
        fun change(
            revision: Long,
            observationRevision: Long,
            kind: String,
            domains: List<String>,
        ) = ProjectChangeSnapshot(
            revision = revision,
            observedAtMilliseconds = revision * 100,
            sourceObservationRevision = observationRevision,
            kind = kind,
            domains = domains,
            projectName = "Writing Session",
            totalTrackCount = 2,
            totalSceneCount = 8,
            trackScrollPosition = 0,
            sceneScrollPosition = 0,
            recommendedRefreshTools = listOf("bitwig_get_project"),
        )
        val feed = ProjectChangeFeedSnapshot(
            capacity = 3,
            coalescingIntervalMilliseconds = 500,
            extensionUptimeMilliseconds = 750,
            currentObservationRevision = 50,
            oldestAvailableRevision = 4,
            latestRevision = 6,
            changesDropped = 3,
            changes = listOf(
                change(4, 40, "baseline_observed", listOf("project", "transport")),
                change(5, 45, "snapshot_changed", listOf("mixer_routing")),
                change(6, 48, "snapshot_changed", listOf("mixer_routing", "transport")),
            ),
        )
        val feedRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectChangeFeedSnapshot = { feed },
        )
        val response = parse(feedRouter.handle(
            """{"id":318,"method":"get_project_changes","params":{"afterRevision":4,"maximumChanges":1,"domains":["mixer_routing"],"includeBaseline":false}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        val result = response.getAsJsonObject("result")
        assertTrue(result.get("bridgeGenerated").asBoolean)
        assertFalse(result.get("nativeBitwigProjectRevision").asBoolean)
        assertTrue(result.get("coalesced").asBoolean)
        assertTrue(result.get("pendingObservationChanges").asBoolean)
        assertTrue(result.get("changesTruncatedByRequest").asBoolean)
        assertEquals(5, result.get("nextAfterRevision").asLong)
        assertFalse(result.get("caughtUp").asBoolean)
        assertEquals(150, result.get("latestChangeAgeMilliseconds").asLong)
        val returned = result.getAsJsonArray("changes")[0].asJsonObject
        assertEquals(45, returned.get("sourceObservationRevision").asLong)
        assertEquals("mixer_routing", returned.getAsJsonArray("domains")[0].asString)

        val gap = parse(feedRouter.handle(
            """{"id":319,"method":"get_project_changes","params":{"afterRevision":0}}""",
        )).getAsJsonObject("result")
        assertTrue(gap.get("historyGap").asBoolean)
        assertEquals(3, gap.get("changesDroppedByBuffer").asLong)
    }

    @Test
    fun `rejects invalid VU Send and Project change feed queries`() {
        val queryRouter = CommandRouter(transportSnapshot = { TransportSnapshot() })
        listOf(
            """{"id":313,"method":"get_vu_history","params":{"maximumFrames":121}}""",
            """{"id":314,"method":"get_vu_history","params":{"afterSequence":-1}}""",
            """{"id":315,"method":"get_vu_history","params":{"trackChannelIds":["track-piano","track-piano"]}}""",
            """{"id":316,"method":"get_send_target_changes","params":{"maximumChanges":257}}""",
            """{"id":317,"method":"get_send_target_changes","params":{"afterRevision":1.5}}""",
            """{"id":320,"method":"get_project_changes","params":{"maximumChanges":257}}""",
            """{"id":321,"method":"get_project_changes","params":{"domains":["arranger"]}}""",
        ).forEach { request ->
            val response = parse(queryRouter.handle(request))
            assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        }
    }

    @Test
    fun `sets project cue mixer and clears global track states`() {
        val cue = parse(router.handle(
            """{"id":184,"method":"project_set_cue","params":{"volumeNormalized":0.8,"mixNormalized":0.4}}""",
        ))
        assertTrue(cue.get("ok").asBoolean)
        assertEquals(ProjectCueUpdateRequest(0.8, 0.4), projectCommands.lastProjectCue)
        assertEquals(
            listOf("volumeNormalized", "mixNormalized"),
            cue.getAsJsonObject("result").getAsJsonArray("modifiedFields").map { it.asString },
        )

        val cleared = parse(router.handle(
            """{"id":185,"method":"project_clear_track_states","params":{"clearSolo":true,"clearArm":true}}""",
        ))
        assertTrue(cleared.get("ok").asBoolean)
        assertEquals(ProjectTrackStateClearRequest(true, false, true), projectCommands.lastProjectTrackStateClear)
        assertTrue(cleared.getAsJsonObject("result").getAsJsonObject("activeBefore").get("solo").asBoolean)
        assertTrue(cleared.getAsJsonObject("result").getAsJsonObject("activeBefore").get("arm").asBoolean)
    }

    @Test
    fun `rejects empty out of range cue and no-op project state clears`() {
        listOf(
            """{"id":186,"method":"project_set_cue","params":{}}""",
            """{"id":187,"method":"project_set_cue","params":{"mixNormalized":1.01}}""",
            """{"id":188,"method":"project_clear_track_states","params":{}}""",
            """{"id":189,"method":"project_clear_track_states","params":{"clearMute":false}}""",
        ).forEach { request ->
            val response = parse(router.handle(request))
            assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        }
        assertNull(projectCommands.lastProjectCue)
        assertNull(projectCommands.lastProjectTrackStateClear)
    }

    @Test
    fun `pages bounded track and scene observation windows by absolute start index`() {
        val pagedCommands = RecordingProjectCommands()
        val pagedProject = projectSnapshot.copy(
            totalTrackCount = 100,
            totalSceneCount = 200,
            trackScrollPosition = 10,
            sceneScrollPosition = 20,
            tracksBeforeWindow = true,
            tracksAfterWindow = true,
            scenesBeforeWindow = true,
            scenesAfterWindow = true,
            tracksTruncated = true,
            scenesTruncated = true,
        )
        val pagedRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { pagedProject },
            projectCommands = pagedCommands,
        )

        val trackPage = parse(pagedRouter.handle(
            """{"id":180,"method":"track_set_page","params":{"startIndex":36}}""",
        ))
        assertTrue(trackPage.get("ok").asBoolean)
        assertEquals(36, pagedCommands.trackPageStartIndex)
        assertEquals(36, trackPage.getAsJsonObject("result").get("maxStartIndex").asInt)
        assertTrue(trackPage.getAsJsonObject("result").get("observationOnly").asBoolean)

        val scenePage = parse(pagedRouter.handle(
            """{"id":181,"method":"scene_set_page","params":{"startIndex":72}}""",
        ))
        assertTrue(scenePage.get("ok").asBoolean)
        assertEquals(72, pagedCommands.scenePageStartIndex)
        assertEquals(72, scenePage.getAsJsonObject("result").get("maxStartIndex").asInt)

        listOf(
            """{"id":182,"method":"track_set_page","params":{"startIndex":37}}""",
            """{"id":183,"method":"scene_set_page","params":{"startIndex":73}}""",
        ).forEach { request ->
            val response = parse(pagedRouter.handle(request))
            assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        }
    }

    @Test
    fun `creates cue marker only at matching stopped transport position`() {
        val stoppedRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot(positionBeats = 16.0) },
            projectSnapshot = { projectSnapshot },
            projectCommands = projectCommands,
        )
        val accepted = parse(stoppedRouter.handle(
            """{"id":61,"method":"cue_marker_create","params":{"expectedPositionBeats":16}}""",
        ))
        assertTrue(accepted.get("ok").asBoolean)
        assertEquals(1, projectCommands.createCueMarkerCount)

        val moving = parse(router.handle(
            """{"id":62,"method":"cue_marker_create","params":{"expectedPositionBeats":16.5}}""",
        ))
        assertFalse(moving.get("ok").asBoolean)
        assertEquals("invalid_state", moving.getAsJsonObject("error").get("code").asString)
    }

    @Test
    fun `renames moves launches and deletes guarded cue markers`() {
        val rename = parse(router.handle(
            """{"id":63,"method":"cue_marker_rename","params":{"markerIndex":1,"expectedName":"Verse","expectedPositionBeats":16,"name":"Verse A"}}""",
        ))
        assertTrue(rename.get("ok").asBoolean)
        assertEquals("Verse A", projectCommands.lastCueMarkerRename?.name)

        val move = parse(router.handle(
            """{"id":64,"method":"cue_marker_move","params":{"markerIndex":1,"expectedName":"Verse","expectedPositionBeats":16,"positionBeats":24}}""",
        ))
        assertTrue(move.get("ok").asBoolean)
        assertEquals(24.0, projectCommands.lastCueMarkerMove?.positionBeats)

        val launch = parse(router.handle(
            """{"id":65,"method":"cue_marker_launch","params":{"markerIndex":1,"expectedName":"Verse","expectedPositionBeats":16,"quantized":true}}""",
        ))
        assertTrue(launch.get("ok").asBoolean)
        assertTrue(projectCommands.lastCueMarkerLaunch!!.quantized)

        val delete = parse(router.handle(
            """{"id":66,"method":"cue_marker_delete","params":{"markerIndex":1,"expectedName":"Verse","expectedPositionBeats":16,"confirmDelete":true}}""",
        ))
        assertTrue(delete.get("ok").asBoolean)
        assertEquals(1, projectCommands.lastCueMarkerDelete?.markerIndex)
    }

    @Test
    fun `rejects stale or unconfirmed cue marker edits`() {
        val staleName = parse(router.handle(
            """{"id":67,"method":"cue_marker_move","params":{"markerIndex":1,"expectedName":"Old Verse","expectedPositionBeats":16,"positionBeats":24}}""",
        ))
        val stalePosition = parse(router.handle(
            """{"id":68,"method":"cue_marker_launch","params":{"markerIndex":1,"expectedName":"Verse","expectedPositionBeats":15}}""",
        ))
        val unconfirmed = parse(router.handle(
            """{"id":69,"method":"cue_marker_delete","params":{"markerIndex":1,"expectedName":"Verse","expectedPositionBeats":16,"confirmDelete":false}}""",
        ))
        assertEquals("invalid_state", staleName.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stalePosition.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastCueMarkerMove)
        assertNull(projectCommands.lastCueMarkerLaunch)
        assertNull(projectCommands.lastCueMarkerDelete)
    }

    @Test
    fun `sets validated mixer fields and returns accepted channel identity`() {
        val response = parse(router.handle(
            """{"id":19,"method":"track_set_mixer","params":{"trackIndex":0,"expectedChannelId":"track-piano","volumeNormalized":0.8,"panNormalized":0.25,"muted":true,"armed":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            TrackMixerUpdateRequest(0, "track-piano", 0.8, 0.25, true, null, null, true),
            projectCommands.lastMixerRequest,
        )
        val result = response.getAsJsonObject("result")
        assertEquals("track-piano", result.get("channelId").asString)
        assertEquals(
            listOf("volumeNormalized", "panNormalized", "muted", "armed"),
            result.getAsJsonArray("modifiedFields").map { it.asString },
        )
        assertEquals(0.8, result.getAsJsonObject("changes").get("volumeNormalized").asDouble)
        assertTrue(result.getAsJsonObject("changes").get("muted").asBoolean)
    }

    @Test
    fun `auditions a guarded note chord without modifying project content`() {
        val response = parse(router.handle(
            """{"id":1901,"method":"track_audition_notes","params":{"trackIndex":1,"expectedChannelId":"track-drums","notes":[{"pitch":36,"velocity":110},{"pitch":42,"velocity":84}]}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            TrackNotesAuditionRequest(
                1,
                "track-drums",
                listOf(TrackAuditionNote(36, 110), TrackAuditionNote(42, 84)),
            ),
            projectCommands.lastTrackNotesAudition,
        )
        val result = response.getAsJsonObject("result")
        assertEquals("track-drums", result.get("channelId").asString)
        assertEquals("Drums", result.get("trackName").asString)
        assertEquals(2, result.get("noteCount").asInt)
        assertEquals("bitwig_default_duration", result.get("mode").asString)
        assertTrue(result.get("usesBitwigDefaultNoteDuration").asBoolean)
        assertFalse(result.get("projectContentModified").asBoolean)
        assertTrue(result.get("playingNotesRefreshPending").asBoolean)
    }

    @Test
    fun `starts and stops a guarded timed note audition session`() {
        val start = parse(router.handle(
            """{"id":1909,"method":"track_audition_notes","params":{"trackIndex":1,"expectedChannelId":"track-drums","durationMilliseconds":1500,"notes":[{"pitch":36,"velocity":110},{"pitch":42,"velocity":84}]}}""",
        ))
        assertTrue(start.get("ok").asBoolean)
        assertEquals(
            TrackNotesAuditionRequest(
                1,
                "track-drums",
                listOf(TrackAuditionNote(36, 110), TrackAuditionNote(42, 84)),
                1500,
            ),
            projectCommands.lastTrackNotesAudition,
        )
        val startResult = start.getAsJsonObject("result")
        assertEquals("timed", startResult.get("mode").asString)
        assertFalse(startResult.get("usesBitwigDefaultNoteDuration").asBoolean)
        assertEquals(1500, startResult.get("durationMilliseconds").asInt)
        assertEquals("track-note-audition-7", startResult.get("sessionId").asString)
        assertEquals("preparing", startResult.get("sessionStatus").asString)
        assertTrue(startResult.get("automaticRelease").asBoolean)
        assertEquals(0, startResult.get("releaseVelocity").asInt)

        val activeSession = TrackNoteAuditionSessionSnapshot(
            status = "active",
            sessionId = "track-note-audition-7",
            trackIndexAtStart = 1,
            channelId = "track-drums",
            trackName = "Drums",
            notes = listOf(TrackAuditionNote(36, 110), TrackAuditionNote(42, 84)),
            durationMilliseconds = 1500,
            cursorPinned = true,
            cursorExists = true,
            cursorChannelId = "track-drums",
            cursorReady = true,
            startedAtMilliseconds = 250,
            releaseDueAtMilliseconds = 1750,
        )
        val stopRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot.copy(trackNoteAuditionSession = activeSession) },
            projectCommands = projectCommands,
        )
        val stop = parse(stopRouter.handle(
            """{"id":1910,"method":"track_stop_note_audition","params":{"sessionId":"track-note-audition-7","expectedChannelId":"track-drums","expectedStatus":"active"}}""",
        ))
        assertTrue(stop.get("ok").asBoolean)
        assertEquals(
            TrackNotesAuditionStopRequest("track-note-audition-7", "track-drums", "active"),
            projectCommands.lastTrackNotesAuditionStop,
        )
        val stopResult = stop.getAsJsonObject("result")
        assertEquals("active", stopResult.get("previousStatus").asString)
        assertEquals("released", stopResult.get("status").asString)
        assertFalse(stopResult.get("projectContentModified").asBoolean)
        assertEquals(0, stopResult.get("releaseVelocity").asInt)
    }

    @Test
    fun `rejects timed audition duration and stale stop guards`() {
        listOf(249, 30_001).forEachIndexed { index, duration ->
            val response = parse(router.handle(
                """{"id":${1911 + index},"method":"track_audition_notes","params":{"trackIndex":1,"expectedChannelId":"track-drums","durationMilliseconds":$duration,"notes":[{"pitch":36,"velocity":100}]}}""",
            ))
            assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        }
        val activeSession = TrackNoteAuditionSessionSnapshot(
            status = "active",
            sessionId = "track-note-audition-8",
            channelId = "track-drums",
        )
        val stopRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot.copy(trackNoteAuditionSession = activeSession) },
            projectCommands = projectCommands,
        )
        listOf(
            """{"id":1913,"method":"track_stop_note_audition","params":{"sessionId":"stale","expectedChannelId":"track-drums","expectedStatus":"active"}}""",
            """{"id":1914,"method":"track_stop_note_audition","params":{"sessionId":"track-note-audition-8","expectedChannelId":"stale-track","expectedStatus":"active"}}""",
            """{"id":1915,"method":"track_stop_note_audition","params":{"sessionId":"track-note-audition-8","expectedChannelId":"track-drums","expectedStatus":"preparing"}}""",
        ).forEach { request ->
            val response = parse(stopRouter.handle(request))
            assertEquals("invalid_state", response.getAsJsonObject("error").get("code").asString)
        }
        val invalidStatus = parse(stopRouter.handle(
            """{"id":1916,"method":"track_stop_note_audition","params":{"sessionId":"track-note-audition-8","expectedChannelId":"track-drums","expectedStatus":"released"}}""",
        ))
        assertEquals("invalid_params", invalidStatus.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastTrackNotesAuditionStop)
    }

    @Test
    fun `rejects malformed duplicate stale and non note track auditions`() {
        val requests = listOf(
            """{"id":1902,"method":"track_audition_notes","params":{"trackIndex":1,"expectedChannelId":"track-drums","notes":[]}}""",
            """{"id":1903,"method":"track_audition_notes","params":{"trackIndex":1,"expectedChannelId":"track-drums","notes":[{"pitch":128,"velocity":100}]}}""",
            """{"id":1904,"method":"track_audition_notes","params":{"trackIndex":1,"expectedChannelId":"track-drums","notes":[{"pitch":36,"velocity":0}]}}""",
            """{"id":1905,"method":"track_audition_notes","params":{"trackIndex":1,"expectedChannelId":"track-drums","notes":[{"pitch":36,"velocity":100},{"pitch":36,"velocity":80}]}}""",
            """{"id":1906,"method":"track_audition_notes","params":{"trackIndex":1,"expectedChannelId":"track-drums","notes":[{"pitch":36,"velocity":100,"duration":1}]}}""",
            """{"id":19061,"method":"track_audition_notes","params":{"trackIndex":1,"expectedChannelId":"track-drums","notes":[{"pitch":36,"velocity":100}],"unexpected":true}}""",
        )
        requests.forEach { request ->
            val response = parse(router.handle(request))
            assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        }
        val stale = parse(router.handle(
            """{"id":1907,"method":"track_audition_notes","params":{"trackIndex":1,"expectedChannelId":"old-drums","notes":[{"pitch":36,"velocity":100}]}}""",
        ))
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        val audioOnlyRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = {
                projectSnapshot.copy(
                    tracks = projectSnapshot.tracks.map {
                        if (it.observedBankIndex == 1) it.copy(canHoldNoteData = false) else it
                    },
                )
            },
            projectCommands = projectCommands,
        )
        val audioOnly = parse(audioOnlyRouter.handle(
            """{"id":1908,"method":"track_audition_notes","params":{"trackIndex":1,"expectedChannelId":"track-drums","notes":[{"pitch":36,"velocity":100}]}}""",
        ))
        assertEquals("invalid_state", audioOnly.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastTrackNotesAudition)
    }

    @Test
    fun `reads and updates guarded master mixer`() {
        val master = parse(router.handle("""{"id":821,"method":"get_master"}"""))
            .getAsJsonObject("result")
        assertTrue(master.get("ready").asBoolean)
        assertEquals("master-main", master.get("channelId").asString)
        assertEquals(0.5, master.get("panNormalized").asDouble)

        val response = parse(router.handle(
            """{"id":822,"method":"master_set_mixer","params":{"expectedChannelId":"master-main","volumeNormalized":0.9,"panNormalized":0.4,"muted":true,"activated":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            MasterMixerUpdateRequest("master-main", 0.9, 0.4, true, null, true),
            projectCommands.lastMasterMixer,
        )
        val result = response.getAsJsonObject("result")
        assertEquals("master-main", result.get("channelId").asString)
        assertEquals(
            listOf("volumeNormalized", "panNormalized", "muted", "activated"),
            result.getAsJsonArray("modifiedFields").map { it.asString },
        )
    }

    @Test
    fun `writes guarded track and master colors`() {
        val track = parse(router.handle(
            """{"id":827,"method":"track_set_color","params":{"trackIndex":0,"expectedChannelId":"track-piano","red":0.1,"green":0.3,"blue":0.9}}""",
        ))
        assertTrue(track.get("ok").asBoolean)
        assertEquals(
            TrackColorUpdateRequest(0, "track-piano", 0.1f, 0.3f, 0.9f),
            projectCommands.lastTrackColor,
        )
        val trackResult = track.getAsJsonObject("result")
        assertEquals("track-piano", trackResult.get("channelId").asString)
        assertEquals(listOf("red", "green", "blue"), trackResult.getAsJsonArray("modifiedFields").map { it.asString })
        assertEquals(0.9, trackResult.getAsJsonObject("color").get("blue").asDouble, 0.000001)

        val master = parse(router.handle(
            """{"id":828,"method":"master_set_color","params":{"expectedChannelId":"master-main","red":0.8,"green":0.7,"blue":0.6}}""",
        ))
        assertTrue(master.get("ok").asBoolean)
        assertEquals(
            MasterColorUpdateRequest("master-main", 0.8f, 0.7f, 0.6f),
            projectCommands.lastMasterColor,
        )
        assertEquals("master-main", master.getAsJsonObject("result").get("channelId").asString)
    }

    @Test
    fun `sets guarded Group expansion without modifying project content`() {
        val response = parse(router.handle(
            """{"id":8281,"method":"track_set_group_expanded","params":{"trackIndex":0,"expectedChannelId":"track-piano","expanded":false}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            TrackGroupExpandedUpdateRequest(0, "track-piano", false),
            projectCommands.lastTrackGroupExpanded,
        )
        val result = response.getAsJsonObject("result")
        assertEquals("track-piano", result.get("channelId").asString)
        assertFalse(result.get("expanded").asBoolean)
        assertFalse(result.get("projectContentModified").asBoolean)
    }

    @Test
    fun `rejects stale or non Group expansion targets`() {
        val stale = parse(router.handle(
            """{"id":8282,"method":"track_set_group_expanded","params":{"trackIndex":0,"expectedChannelId":"stale","expanded":false}}""",
        ))
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)

        val nonGroup = parse(router.handle(
            """{"id":8283,"method":"track_set_group_expanded","params":{"trackIndex":1,"expectedChannelId":"track-drums","expanded":true}}""",
        ))
        assertEquals("invalid_state", nonGroup.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastTrackGroupExpanded)
    }

    @Test
    fun `navigates exact track in editor mixer and visibility panels`() {
        val operations = listOf("select_editor", "select_mixer", "show_arranger", "show_mixer")
        val responses = operations.mapIndexed { index, operation ->
            parse(router.handle(
                """{"id":${8284 + index},"method":"track_navigate_ui","params":{"trackIndex":0,"expectedChannelId":"track-piano","operation":"$operation"}}""",
            )).getAsJsonObject("result")
        }
        assertEquals(TrackUiNavigationOperation.entries, projectCommands.trackUiRequests.map { it.operation })
        assertTrue(responses[0].get("selectionObservable").asBoolean)
        assertTrue(responses[0].get("selectedBefore").asBoolean)
        assertFalse(responses[1].get("selectedBefore").asBoolean)
        assertFalse(responses[2].get("selectionObservable").asBoolean)
        assertFalse(responses[2].has("selectedBefore"))
        responses.forEach {
            assertFalse(it.get("visibilityObservable").asBoolean)
            assertTrue(it.get("refreshRequired").asBoolean)
            assertFalse(it.get("projectContentModified").asBoolean)
        }
    }

    @Test
    fun `rejects invalid or stale track UI navigation`() {
        val invalid = parse(router.handle(
            """{"id":8288,"method":"track_navigate_ui","params":{"trackIndex":0,"expectedChannelId":"track-piano","operation":"focus"}}""",
        ))
        assertEquals("invalid_params", invalid.getAsJsonObject("error").get("code").asString)
        val stale = parse(router.handle(
            """{"id":8289,"method":"track_navigate_ui","params":{"trackIndex":0,"expectedChannelId":"stale","operation":"select_editor"}}""",
        ))
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertTrue(projectCommands.trackUiRequests.isEmpty())
    }

    @Test
    fun `enters an exact observed Group and navigates from an exact shown Group to its parent`() {
        val enter = parse(router.handle(
            """{"id":8290,"method":"track_group_enter","params":{"trackIndex":0,"expectedChannelId":"track-piano"}}""",
        ))
        assertTrue(enter.get("ok").asBoolean)
        assertEquals(TrackGroupEnterRequest(0, "track-piano"), projectCommands.lastTrackGroupEnter)
        val enterResult = enter.getAsJsonObject("result")
        assertEquals("track-piano", enterResult.get("channelId").asString)
        assertTrue(enterResult.get("navigationRequested").asBoolean)
        assertTrue(enterResult.get("shownTopLevelTrackGroupObservable").asBoolean)
        assertFalse(enterResult.get("projectContentModified").asBoolean)

        val parent = parse(router.handle(
            """{"id":8291,"method":"track_group_navigate_parent","params":{"expectedShownTopLevelChannelId":"track-band"}}""",
        ))
        assertTrue(parent.get("ok").asBoolean)
        assertEquals(
            TrackGroupParentNavigationRequest("track-band"),
            projectCommands.lastTrackGroupParentNavigation,
        )
        val parentResult = parent.getAsJsonObject("result")
        assertEquals("track-band", parentResult.get("fromChannelId").asString)
        assertTrue(parentResult.get("refreshRequired").asBoolean)
        assertFalse(parentResult.get("projectContentModified").asBoolean)
    }

    @Test
    fun `rejects stale non Group and root hierarchy navigation`() {
        val staleEnter = parse(router.handle(
            """{"id":8292,"method":"track_group_enter","params":{"trackIndex":0,"expectedChannelId":"stale"}}""",
        ))
        assertEquals("invalid_state", staleEnter.getAsJsonObject("error").get("code").asString)
        val nonGroup = parse(router.handle(
            """{"id":8293,"method":"track_group_enter","params":{"trackIndex":1,"expectedChannelId":"track-drums"}}""",
        ))
        assertEquals("invalid_state", nonGroup.getAsJsonObject("error").get("code").asString)
        val staleParent = parse(router.handle(
            """{"id":8294,"method":"track_group_navigate_parent","params":{"expectedShownTopLevelChannelId":"stale"}}""",
        ))
        assertEquals("invalid_state", staleParent.getAsJsonObject("error").get("code").asString)

        val rootSnapshot = projectSnapshot.copy(shownTopLevelTrackGroup = projectSnapshot.rootTrackGroup)
        val rootRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { rootSnapshot },
            projectCommands = projectCommands,
        )
        val atRoot = parse(rootRouter.handle(
            """{"id":8295,"method":"track_group_navigate_parent","params":{"expectedShownTopLevelChannelId":"project-root"}}""",
        ))
        assertEquals("invalid_state", atRoot.getAsJsonObject("error").get("code").asString)
    }

    @Test
    fun `rejects invalid incomplete or stale color writes`() {
        val requests = listOf(
            """{"id":829,"method":"track_set_color","params":{"trackIndex":0,"expectedChannelId":"track-piano","red":-0.1,"green":0.2,"blue":0.3}}""",
            """{"id":830,"method":"track_set_color","params":{"trackIndex":0,"expectedChannelId":"track-piano","red":0.1,"green":0.2}}""",
            """{"id":831,"method":"master_set_color","params":{"expectedChannelId":"master-main","red":"0.1","green":0.2,"blue":0.3}}""",
        )
        requests.forEach { request ->
            val response = parse(router.handle(request))
            assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        }
        val stale = parse(router.handle(
            """{"id":832,"method":"track_set_color","params":{"trackIndex":0,"expectedChannelId":"old-track","red":0.1,"green":0.2,"blue":0.3}}""",
        ))
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastTrackColor)
        assertNull(projectCommands.lastMasterColor)
    }

    @Test
    fun `rejects empty out of range stale or unavailable master mixer writes`() {
        val empty = parse(router.handle(
            """{"id":823,"method":"master_set_mixer","params":{"expectedChannelId":"master-main"}}""",
        ))
        val outOfRange = parse(router.handle(
            """{"id":824,"method":"master_set_mixer","params":{"expectedChannelId":"master-main","volumeNormalized":1.01}}""",
        ))
        val stale = parse(router.handle(
            """{"id":825,"method":"master_set_mixer","params":{"expectedChannelId":"old-master","muted":true}}""",
        ))
        val unavailableRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot.copy(master = MasterTrackSnapshot()) },
            projectCommands = projectCommands,
        )
        val unavailable = parse(unavailableRouter.handle(
            """{"id":826,"method":"master_set_mixer","params":{"expectedChannelId":"master-main","muted":true}}""",
        ))
        assertEquals("invalid_params", empty.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", outOfRange.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", unavailable.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastMasterMixer)
    }

    @Test
    fun `inserts replaces and focuses guarded master devices`() {
        val insert = parse(router.handle(
            """{"id":829,"method":"master_device_insert","params":{"expectedMasterChannelId":"master-main","provider":"bitwig","deviceId":"01234567-89ab-cdef-0123-456789abcdef","location":"end"}}""",
        ))
        assertTrue(insert.get("ok").asBoolean)
        assertEquals(
            MasterDeviceInsertRequest(
                "master-main",
                DeviceProvider.BITWIG,
                "01234567-89ab-cdef-0123-456789abcdef",
                DeviceInsertionLocation.END,
            ),
            masterDeviceCommands.lastInsert,
        )

        val replace = parse(router.handle(
            """{"id":830,"method":"master_device_replace","params":{"expectedMasterChannelId":"master-main","deviceIndex":0,"expectedDeviceName":"EQ+","expectedPresetName":"Clean","provider":"clap","deviceId":"org.example.mastereq","confirmReplace":true}}""",
        ))
        assertTrue(replace.get("ok").asBoolean)
        assertEquals(DeviceProvider.CLAP, masterDeviceCommands.lastReplace?.provider)
        assertEquals(0, masterDeviceCommands.lastReplace?.target?.deviceIndex)

        val focus = parse(router.handle(
            """{"id":831,"method":"master_device_focus_parameters","params":{"expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","pageIndex":0}}""",
        ))
        assertTrue(focus.get("ok").asBoolean)
        assertEquals(
            MasterDeviceParameterFocusRequest(
                MasterDeviceAddressRequest("master-main", 1, "Peak Limiter", "Master"),
                0,
            ),
            masterDeviceCommands.lastFocus,
        )
    }

    @Test
    fun `writes guarded master remote and direct parameters`() {
        val remote = parse(router.handle(
            """{"id":832,"method":"master_device_set_remote_control","params":{"expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","pageIndex":0,"expectedPageName":"Mastering","parameterIndex":0,"expectedParameterName":"Gain","valueNormalized":0.7}}""",
        ))
        assertTrue(remote.get("ok").asBoolean)
        assertEquals(0.7, masterDeviceCommands.lastRemoteControl?.valueNormalized)
        assertEquals("Gain", remote.getAsJsonObject("result").get("parameterName").asString)

        val direct = parse(router.handle(
            """{"id":833,"method":"master_device_set_direct_parameter","params":{"expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","parameterIndex":0,"expectedParameterId":"limiter-gain","expectedParameterName":"Gain","valueNormalized":0.75}}""",
        ))
        assertTrue(direct.get("ok").asBoolean)
        assertEquals(0.75, masterDeviceCommands.lastDirectParameter?.valueNormalized)
        assertEquals(16_384, direct.getAsJsonObject("result").get("writeResolution").asInt)

        val page = parse(router.handle(
            """{"id":834,"method":"master_device_set_direct_parameter_page","params":{"expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","startIndex":1}}""",
        ))
        assertTrue(page.get("ok").asBoolean)
        assertEquals(1, masterDeviceCommands.lastDirectParameterPage?.startIndex)
    }

    @Test
    fun `serializes Master preset catalogs and nested device banks`() {
        val master = parse(router.handle("""{"id":8341,"method":"get_master"}"""))
            .getAsJsonObject("result")
        val focus = master.getAsJsonObject("deviceParameterFocus")
        assertEquals("Transparent", focus.getAsJsonArray("presetNames")[1].asString)
        assertEquals("Dynamics", focus.getAsJsonArray("presetCategories")[1].asString)
        assertEquals("master-layer-1", focus.getAsJsonObject("layers")
            .getAsJsonArray("channels")[0].asJsonObject.get("channelId").asString)
        assertEquals("Master Saturator", focus.getAsJsonObject("layers")
            .getAsJsonArray("channels")[0].asJsonObject
            .getAsJsonArray("devices")[0].asJsonObject.get("name").asString)
    }

    @Test
    fun `filters and loads exact Master device presets through generic tools`() {
        val filter = parse(router.handle(
            """{"id":8342,"method":"device_set_preset_filter","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","categoryIndex":1,"expectedCategoryName":"Dynamics","creatorIndex":1,"expectedCreatorName":"Bitwig"}}""",
        ))
        assertTrue(filter.get("ok").asBoolean)
        assertEquals("master", filter.getAsJsonObject("result").get("target").asString)
        assertEquals(1, masterDeviceCommands.lastPresetFilter?.categoryIndex)
        assertEquals("Bitwig", masterDeviceCommands.lastPresetFilter?.expectedCreatorName)

        val load = parse(router.handle(
            """{"id":8343,"method":"device_load_preset","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedCurrentPresetName":"Master","presetIndex":1,"expectedTargetPresetName":"Transparent"}}""",
        ))
        assertTrue(load.get("ok").asBoolean)
        assertEquals("Transparent", masterDeviceCommands.lastPresetLoad?.expectedTargetPresetName)
    }

    @Test
    fun `pages and writes exact Master nested device channels through generic tools`() {
        val bankPage = parse(router.handle(
            """{"id":8344,"method":"device_set_nested_bank_page","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","kind":"layers","startIndex":1}}""",
        ))
        assertTrue(bankPage.get("ok").asBoolean)
        assertEquals(1, masterDeviceCommands.lastNestedBankPage?.startIndex)

        val devicePage = parse(router.handle(
            """{"id":8345,"method":"device_set_nested_device_page","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"master-layer-1","expectedNestedChannelName":"Master Layer","startIndex":1}}""",
        ))
        assertTrue(devicePage.get("ok").asBoolean)
        assertEquals(1, masterDeviceCommands.lastNestedDevicePage?.startIndex)

        val mixer = parse(router.handle(
            """{"id":8346,"method":"device_set_nested_channel_mixer","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"master-layer-1","expectedNestedChannelName":"Master Layer","volumeNormalized":0.7,"muted":true}}""",
        ))
        assertTrue(mixer.get("ok").asBoolean)
        assertEquals(0.7, masterDeviceCommands.lastNestedChannelMixer?.volumeNormalized)
        assertEquals(true, masterDeviceCommands.lastNestedChannelMixer?.muted)
    }

    @Test
    fun `edits exact Master nested device structure through generic tools`() {
        val address = """"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"master-layer-1","expectedNestedChannelName":"Master Layer""""
        val insert = parse(router.handle(
            """{"id":8347,"method":"device_nested_insert","params":{$address,"provider":"clap","deviceId":"org.example.masterfx","location":"end"}}""",
        ))
        assertTrue(insert.get("ok").asBoolean)
        assertEquals(DeviceProvider.CLAP, masterDeviceCommands.lastNestedDeviceInsert?.provider)

        val device = "$address,\"nestedDeviceBankIndex\":0,\"expectedNestedDeviceName\":\"Master Saturator\",\"expectedNestedPresetName\":\"Warm\""
        assertTrue(parse(router.handle(
            """{"id":8348,"method":"device_nested_replace","params":{$device,"provider":"vst3","deviceId":"com.example.masterfx","confirmReplace":true}}""",
        )).get("ok").asBoolean)
        assertTrue(parse(router.handle(
            """{"id":8349,"method":"device_nested_set_enabled","params":{$device,"enabled":false}}""",
        )).get("ok").asBoolean)
        assertTrue(parse(router.handle(
            """{"id":8350,"method":"device_nested_duplicate","params":{$device}}""",
        )).get("ok").asBoolean)
        assertTrue(parse(router.handle(
            """{"id":8351,"method":"device_nested_move","params":{$address,"sourceNestedDeviceBankIndex":0,"expectedSourceNestedDeviceName":"Master Saturator","expectedSourceNestedPresetName":"Warm","destinationNestedDeviceBankIndex":1,"expectedDestinationNestedDeviceName":"Master EQ","expectedDestinationNestedPresetName":"Clean","placement":"after"}}""",
        )).get("ok").asBoolean)
        assertTrue(parse(router.handle(
            """{"id":8352,"method":"device_nested_delete","params":{$device,"confirmDelete":true}}""",
        )).get("ok").asBoolean)
        assertEquals(0, masterDeviceCommands.lastNestedDeviceDelete?.nestedDeviceBankIndex)
    }

    @Test
    fun `rejects stale and unsafe Master preset or nested requests`() {
        val stalePreset = parse(router.handle(
            """{"id":8353,"method":"device_load_preset","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedCurrentPresetName":"Master","presetIndex":1,"expectedTargetPresetName":"Old"}}""",
        ))
        val emptyMixer = parse(router.handle(
            """{"id":8354,"method":"device_set_nested_channel_mixer","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"master-layer-1","expectedNestedChannelName":"Master Layer"}}""",
        ))
        val staleChannel = parse(router.handle(
            """{"id":8355,"method":"device_nested_duplicate","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"old-layer","expectedNestedChannelName":"Master Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Master Saturator","expectedNestedPresetName":"Warm"}}""",
        ))
        val deniedDelete = parse(router.handle(
            """{"id":8356,"method":"device_nested_delete","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"master-layer-1","expectedNestedChannelName":"Master Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Master Saturator","expectedNestedPresetName":"Warm","confirmDelete":false}}""",
        ))
        assertEquals("invalid_state", stalePreset.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", emptyMixer.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleChannel.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", deniedDelete.getAsJsonObject("error").get("code").asString)
    }

    @Test
    fun `updates duplicates moves and deletes guarded master devices`() {
        val enabled = parse(router.handle(
            """{"id":835,"method":"master_device_set_enabled","params":{"expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","enabled":false}}""",
        ))
        assertTrue(enabled.get("ok").asBoolean)
        assertFalse(masterDeviceCommands.lastEnabled!!.enabled)

        val ui = parse(router.handle(
            """{"id":836,"method":"master_device_set_ui","params":{"expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","windowOpen":false,"expanded":true}}""",
        ))
        assertTrue(ui.get("ok").asBoolean)
        assertEquals(false, masterDeviceCommands.lastUi?.windowOpen)
        assertEquals(true, masterDeviceCommands.lastUi?.expanded)

        val duplicate = parse(router.handle(
            """{"id":837,"method":"master_device_duplicate","params":{"expectedMasterChannelId":"master-main","deviceIndex":0,"expectedDeviceName":"EQ+","expectedPresetName":"Clean"}}""",
        ))
        assertTrue(duplicate.get("ok").asBoolean)
        assertEquals(0, masterDeviceCommands.lastDuplicate?.deviceIndex)

        val move = parse(router.handle(
            """{"id":838,"method":"master_device_move","params":{"expectedSourceMasterChannelId":"master-main","sourceDeviceIndex":0,"expectedSourceDeviceName":"EQ+","expectedSourcePresetName":"Clean","expectedDestinationMasterChannelId":"master-main","destinationDeviceIndex":1,"expectedDestinationDeviceName":"Peak Limiter","expectedDestinationPresetName":"Master","placement":"after"}}""",
        ))
        assertTrue(move.get("ok").asBoolean)
        assertEquals(DeviceMovePlacement.AFTER, masterDeviceCommands.lastMove?.placement)

        val delete = parse(router.handle(
            """{"id":839,"method":"master_device_delete","params":{"expectedMasterChannelId":"master-main","deviceIndex":0,"expectedDeviceName":"EQ+","expectedPresetName":"Clean","confirmDelete":true}}""",
        ))
        assertTrue(delete.get("ok").asBoolean)
        assertEquals(0, masterDeviceCommands.lastDelete?.deviceIndex)
    }

    @Test
    fun `rejects stale unsafe or invalid master device operations`() {
        val staleMaster = parse(router.handle(
            """{"id":840,"method":"master_device_set_enabled","params":{"expectedMasterChannelId":"old-master","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","enabled":false}}""",
        ))
        val staleDevice = parse(router.handle(
            """{"id":841,"method":"master_device_duplicate","params":{"expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Old Limiter","expectedPresetName":"Master"}}""",
        ))
        val replaceDenied = parse(router.handle(
            """{"id":842,"method":"master_device_replace","params":{"expectedMasterChannelId":"master-main","deviceIndex":0,"expectedDeviceName":"EQ+","expectedPresetName":"Clean","provider":"clap","deviceId":"org.example.eq","confirmReplace":false}}""",
        ))
        val deleteDenied = parse(router.handle(
            """{"id":843,"method":"master_device_delete","params":{"expectedMasterChannelId":"master-main","deviceIndex":0,"expectedDeviceName":"EQ+","expectedPresetName":"Clean","confirmDelete":false}}""",
        ))
        val emptyUi = parse(router.handle(
            """{"id":844,"method":"master_device_set_ui","params":{"expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master"}}""",
        ))
        val badParameter = parse(router.handle(
            """{"id":845,"method":"master_device_set_direct_parameter","params":{"expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","parameterIndex":0,"expectedParameterId":"old-id","expectedParameterName":"Gain","valueNormalized":0.5}}""",
        ))
        assertEquals("invalid_state", staleMaster.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleDevice.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", replaceDenied.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", deleteDenied.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", emptyUi.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", badParameter.getAsJsonObject("error").get("code").asString)
    }

    @Test
    fun `rejects mixer values outside normalized range or with wrong types`() {
        val volume = parse(router.handle(
            """{"id":20,"method":"track_set_mixer","params":{"trackIndex":0,"volumeNormalized":1.01}}""",
        ))
        val pan = parse(router.handle(
            """{"id":21,"method":"track_set_mixer","params":{"trackIndex":0,"panNormalized":-0.01}}""",
        ))
        val type = parse(router.handle(
            """{"id":22,"method":"track_set_mixer","params":{"trackIndex":0,"muted":"true"}}""",
        ))
        listOf(volume, pan, type).forEach {
            assertFalse(it.get("ok").asBoolean)
            assertEquals("invalid_params", it.getAsJsonObject("error").get("code").asString)
        }
        assertNull(projectCommands.lastMixerRequest)
    }

    @Test
    fun `rejects mixer request without a modification field`() {
        val response = parse(router.handle(
            """{"id":23,"method":"track_set_mixer","params":{"trackIndex":0,"expectedChannelId":"track-piano"}}""",
        ))
        assertFalse(response.get("ok").asBoolean)
        assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastMixerRequest)
    }

    @Test
    fun `rejects stale mixer track identity`() {
        val response = parse(router.handle(
            """{"id":24,"method":"track_set_mixer","params":{"trackIndex":0,"expectedChannelId":"old-track","soloed":true}}""",
        ))
        assertFalse(response.get("ok").asBoolean)
        assertEquals("invalid_state", response.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastMixerRequest)
    }

    @Test
    fun `preflights and applies a guarded mixer batch`() {
        val response = parse(router.handle(
            """{"id":607,"method":"tracks_set_mixer","params":{"updates":[{"trackIndex":0,"expectedChannelId":"track-piano","volumeNormalized":0.75,"muted":false},{"trackIndex":1,"expectedChannelId":"track-drums","panNormalized":0.4,"armed":true}]}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(2, projectCommands.lastMixerBatch?.size)
        val result = response.getAsJsonObject("result")
        assertTrue(result.get("batchPreflighted").asBoolean)
        assertFalse(result.get("atomic").asBoolean)
        assertEquals("track-drums", result.getAsJsonArray("updates")[1].asJsonObject.get("channelId").asString)
    }

    @Test
    fun `rejects unsafe mixer batches before dispatch`() {
        val batchCommands = RecordingProjectCommands()
        val batchRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot },
            projectCommands = batchCommands,
        )
        listOf(
            """{"id":608,"method":"tracks_set_mixer","params":{"updates":[{"trackIndex":0,"expectedChannelId":"track-piano"}]}}""",
            """{"id":609,"method":"tracks_set_mixer","params":{"updates":[{"trackIndex":0,"expectedChannelId":"track-piano","muted":true},{"trackIndex":0,"expectedChannelId":"track-piano","soloed":true}]}}""",
            """{"id":610,"method":"tracks_set_mixer","params":{"updates":[{"trackIndex":0,"expectedChannelId":"stale","volumeNormalized":0.5}]}}""",
            """{"id":611,"method":"tracks_set_mixer","params":{"updates":[{"trackIndex":0,"expectedChannelId":"track-piano","panNormalized":1.1}]}}""",
        ).forEach { json -> assertFalse(parse(batchRouter.handle(json)).get("ok").asBoolean) }
        assertNull(batchCommands.lastMixerBatch)
    }

    @Test
    fun `sets guarded track crossfader routing`() {
        val response = parse(router.handle(
            """{"id":806,"method":"track_set_performance_routing","params":{"trackIndex":0,"expectedChannelId":"track-piano","crossFadeMode":"b"}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            TrackPerformanceRoutingUpdateRequest(0, "track-piano", "B", null),
            projectCommands.lastPerformanceRouting,
        )
        assertEquals("B", response.getAsJsonObject("result").getAsJsonObject("changes").get("crossFadeMode").asString)
    }

    @Test
    fun `sets pre fader routing only on exact effect track`() {
        val effectTrack = projectSnapshot.tracks[1].copy(
            name = "FX Return",
            trackType = "Effect",
            channelId = "track-fx",
        )
        val commands = RecordingProjectCommands()
        val effectRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot.copy(tracks = listOf(projectSnapshot.tracks[0], effectTrack)) },
            projectCommands = commands,
        )
        val response = parse(effectRouter.handle(
            """{"id":807,"method":"track_set_performance_routing","params":{"trackIndex":1,"expectedChannelId":"track-fx","effectTrackPreFader":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            TrackPerformanceRoutingUpdateRequest(1, "track-fx", null, true),
            commands.lastPerformanceRouting,
        )
    }

    @Test
    fun `rejects empty stale invalid or non effect performance routing`() {
        val requests = listOf(
            """{"id":808,"method":"track_set_performance_routing","params":{"trackIndex":0,"expectedChannelId":"track-piano"}}""",
            """{"id":809,"method":"track_set_performance_routing","params":{"trackIndex":0,"expectedChannelId":"stale","crossFadeMode":"A"}}""",
            """{"id":810,"method":"track_set_performance_routing","params":{"trackIndex":0,"expectedChannelId":"track-piano","crossFadeMode":"C"}}""",
            """{"id":811,"method":"track_set_performance_routing","params":{"trackIndex":0,"expectedChannelId":"track-piano","effectTrackPreFader":true}}""",
        ).map { parse(router.handle(it)) }
        assertEquals("invalid_params", requests[0].getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", requests[1].getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", requests[2].getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", requests[3].getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastPerformanceRouting)
    }

    @Test
    fun `sets guarded send amount enabled state and mode`() {
        val response = parse(router.handle(
            """{"id":54,"method":"track_set_send","params":{"trackIndex":0,"expectedChannelId":"track-piano","sendIndex":0,"expectedSendName":"Reverb","volumeNormalized":0.5,"enabled":true,"mode":"pre"}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            TrackSendUpdateRequest(0, "track-piano", 0, "Reverb", 0.5, true, "PRE"),
            projectCommands.lastSendRequest,
        )
        val result = response.getAsJsonObject("result")
        assertEquals("track-piano", result.get("channelId").asString)
        assertEquals("Reverb", result.get("sendName").asString)
        assertEquals("PRE", result.getAsJsonObject("changes").get("mode").asString)
    }

    @Test
    fun `rejects unsafe or empty send updates and stale send identity`() {
        val range = parse(router.handle(
            """{"id":55,"method":"track_set_send","params":{"trackIndex":0,"expectedChannelId":"track-piano","sendIndex":0,"expectedSendName":"Reverb","volumeNormalized":1.1}}""",
        ))
        val empty = parse(router.handle(
            """{"id":56,"method":"track_set_send","params":{"trackIndex":0,"expectedChannelId":"track-piano","sendIndex":0,"expectedSendName":"Reverb"}}""",
        ))
        val stale = parse(router.handle(
            """{"id":57,"method":"track_set_send","params":{"trackIndex":0,"expectedChannelId":"track-piano","sendIndex":0,"expectedSendName":"Old Reverb","enabled":false}}""",
        ))
        assertEquals("invalid_params", range.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", empty.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastSendRequest)
    }

    @Test
    fun `inserts official devices with guarded track identity`() {
        val response = parse(router.handle(
            """{"id":58,"method":"device_insert","params":{"trackIndex":0,"expectedChannelId":"track-piano","provider":"bitwig","deviceId":"01234567-89ab-cdef-0123-456789abcdef","location":"end"}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            DeviceInsertRequest(
                0,
                "track-piano",
                DeviceProvider.BITWIG,
                "01234567-89ab-cdef-0123-456789abcdef",
                DeviceInsertionLocation.END,
            ),
            projectCommands.lastDeviceInsert,
        )
        assertTrue(response.getAsJsonObject("result").get("verificationRequired").asBoolean)
    }

    @Test
    fun `normalizes unsigned hexadecimal VST2 ids`() {
        val response = parse(router.handle(
            """{"id":59,"method":"device_insert","params":{"trackIndex":0,"expectedChannelId":"track-piano","provider":"vst2","deviceId":"0xFFFFFFFF","location":"start"}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals("-1", projectCommands.lastDeviceInsert?.deviceId)
        assertEquals(DeviceInsertionLocation.START, projectCommands.lastDeviceInsert?.location)
    }

    @Test
    fun `rejects malformed device ids and stale device insertion targets`() {
        val uuid = parse(router.handle(
            """{"id":60,"method":"device_insert","params":{"trackIndex":0,"expectedChannelId":"track-piano","provider":"bitwig","deviceId":"not-a-uuid","location":"end"}}""",
        ))
        val vst2 = parse(router.handle(
            """{"id":61,"method":"device_insert","params":{"trackIndex":0,"expectedChannelId":"track-piano","provider":"vst2","deviceId":"0x100000000","location":"end"}}""",
        ))
        val stale = parse(router.handle(
            """{"id":62,"method":"device_insert","params":{"trackIndex":0,"expectedChannelId":"old-track","provider":"clap","deviceId":"org.example.synth","location":"end"}}""",
        ))
        assertEquals("invalid_params", uuid.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", vst2.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastDeviceInsert)
    }

    @Test
    fun `replaces an exactly guarded device through its replacement insertion point`() {
        val response = parse(router.handle(
            """{"id":621,"method":"device_replace","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","provider":"clap","deviceId":"com.example.synth","confirmReplace":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            DeviceReplaceRequest(
                DeviceAddressRequest(0, "track-piano", 1, "Kontakt 8", "Grand Piano"),
                DeviceProvider.CLAP,
                "com.example.synth",
            ),
            projectCommands.lastDeviceReplace,
        )
        val result = response.getAsJsonObject("result")
        assertEquals("Kontakt 8", result.get("replacedDeviceName").asString)
        assertTrue(result.get("verificationRequired").asBoolean)
    }

    @Test
    fun `rejects unconfirmed and stale device replacement`() {
        val unconfirmed = parse(router.handle(
            """{"id":622,"method":"device_replace","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","provider":"vst3","deviceId":"class-id","confirmReplace":false}}""",
        ))
        val stale = parse(router.handle(
            """{"id":623,"method":"device_replace","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Old Piano","provider":"vst3","deviceId":"class-id","confirmReplace":true}}""",
        ))
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastDeviceReplace)
    }

    @Test
    fun `serializes independent device parameter focus and remote controls`() {
        val result = parse(router.handle("""{"id":63,"method":"get_project"}"""))
            .getAsJsonObject("result")
        val focus = result.getAsJsonArray("tracks")[0].asJsonObject
            .getAsJsonObject("deviceParameterFocus")
        assertTrue(focus.get("ready").asBoolean)
        assertEquals(1, focus.get("requestedDeviceIndex").asInt)
        assertEquals("Performance", focus.get("selectedPageName").asString)
        assertEquals(3, focus.getAsJsonArray("pageNames").size())
        val parameter = focus.getAsJsonArray("parameters")[1].asJsonObject
        assertEquals("Articulation", parameter.get("name").asString)
        assertEquals(4, parameter.get("discreteValueCount").asInt)
        assertTrue(parameter.get("hasAutomation").asBoolean)
        assertEquals(0.35, parameter.get("modulatedValueNormalized").asDouble)
        assertEquals(1.4, parameter.get("modulatedValueRaw").asDouble)
        assertEquals("Staccato blend", parameter.get("modulatedValueDisplay").asString)
        assertTrue(focus.get("directParametersReady").asBoolean)
        assertEquals(2, focus.get("directParameterCount").asInt)
        assertEquals(512, focus.get("directParameterCapacity").asInt)
        assertEquals("kt8-tone", focus.getAsJsonArray("directParameters")[1].asJsonObject.get("id").asString)
        assertEquals("Warm", focus.getAsJsonArray("directParameters")[1].asJsonObject.get("valueDisplay").asString)
        assertEquals("Piano", focus.get("presetCategory").asString)
        assertEquals("Native Instruments", focus.get("presetCreator").asString)
        assertEquals("Felt Piano", focus.getAsJsonArray("presetNames")[1].asString)
        val layers = focus.getAsJsonObject("layers")
        assertTrue(layers.get("initialized").asBoolean)
        assertEquals(20, layers.get("channelCount").asInt)
        assertTrue(layers.get("channelsTruncated").asBoolean)
        val layer = layers.getAsJsonArray("channels")[0].asJsonObject
        assertEquals("layer-main", layer.get("channelId").asString)
        assertEquals("Layer FX", layer.getAsJsonArray("devices")[0].asJsonObject.get("name").asString)
        val drumPads = focus.getAsJsonObject("drumPads")
        assertEquals(128, drumPads.get("channelCount").asInt)
        assertEquals("Kick", drumPads.getAsJsonArray("channels")[0].asJsonObject.get("name").asString)
    }

    @Test
    fun `serializes and focuses independent nested device parameters for track and master`() {
        val result = parse(router.handle("""{"id":631,"method":"get_project"}"""))
            .getAsJsonObject("result")
        val trackFocus = result.getAsJsonArray("tracks")[0].asJsonObject
            .getAsJsonObject("deviceParameterFocus")
            .getAsJsonObject("nestedDeviceParameterFocus")
        assertTrue(trackFocus.get("ready").asBoolean)
        assertEquals("layers", trackFocus.get("requestedKind").asString)
        assertEquals("Layer FX", trackFocus.get("cursorDeviceName").asString)
        assertEquals("Layer Controls", trackFocus.get("selectedPageName").asString)
        assertEquals("layer-fx-width", trackFocus.getAsJsonArray("directParameters")[1].asJsonObject.get("id").asString)
        assertEquals("Delay", trackFocus.get("presetCategory").asString)
        assertEquals("Ping Pong", trackFocus.getAsJsonArray("presetNames")[1].asString)

        val track = parse(router.handle(
            """{"id":632,"method":"device_nested_focus_parameters","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","pageIndex":1}}""",
        ))
        assertTrue(track.get("ok").asBoolean)
        assertEquals(PopupBrowserTarget.TRACK, projectCommands.lastNestedDeviceParameterFocus?.address?.target)
        assertEquals(1, projectCommands.lastNestedDeviceParameterFocus?.pageIndex)
        assertTrue(track.getAsJsonObject("result").get("uiSelectionIndependent").asBoolean)

        val master = parse(router.handle(
            """{"id":633,"method":"device_nested_focus_parameters","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"master-layer-1","expectedNestedChannelName":"Master Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Master Saturator","expectedNestedPresetName":"Warm"}}""",
        ))
        assertTrue(master.get("ok").asBoolean)
        assertEquals(PopupBrowserTarget.MASTER, projectCommands.lastNestedDeviceParameterFocus?.address?.target)
        assertNull(projectCommands.lastNestedDeviceParameterFocus?.address?.trackIndex)
        assertEquals("master", master.getAsJsonObject("result").get("target").asString)
    }

    @Test
    fun `writes guarded nested remote and direct parameters and pages the direct catalog`() {
        val remote = parse(router.handle(
            """{"id":634,"method":"device_nested_set_remote_control","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","pageIndex":0,"expectedPageName":"Layer Controls","parameterIndex":0,"expectedParameterName":"Mix","valueNormalized":0.625}}""",
        ))
        assertTrue(remote.get("ok").asBoolean)
        assertEquals(0.625, projectCommands.lastNestedDeviceRemoteControl?.valueNormalized)
        assertEquals("Mix", remote.getAsJsonObject("result").get("parameterName").asString)

        val direct = parse(router.handle(
            """{"id":635,"method":"device_nested_set_direct_parameter","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"master-layer-1","expectedNestedChannelName":"Master Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Master Saturator","expectedNestedPresetName":"Warm","parameterIndex":0,"expectedParameterId":"master-sat-drive","expectedParameterName":"Drive","valueNormalized":0.7}}""",
        ))
        assertTrue(direct.get("ok").asBoolean)
        assertEquals(PopupBrowserTarget.MASTER, projectCommands.lastNestedDeviceDirectParameter?.address?.target)
        assertEquals(16_384, direct.getAsJsonObject("result").get("writeResolution").asInt)

        val page = parse(router.handle(
            """{"id":636,"method":"device_nested_set_direct_parameter_page","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","startIndex":1}}""",
        ))
        assertTrue(page.get("ok").asBoolean)
        assertEquals(1, projectCommands.lastNestedDeviceDirectParameterPage?.startIndex)
        assertTrue(page.getAsJsonObject("result").get("parameterRefreshPending").asBoolean)
    }

    @Test
    fun `filters and loads guarded nested device presets for track and master`() {
        val filter = parse(router.handle(
            """{"id":6361,"method":"device_nested_set_preset_filter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","categoryIndex":1,"expectedCategoryName":"Delay","creatorIndex":1,"expectedCreatorName":"Bitwig"}}""",
        ))
        assertTrue(filter.get("ok").asBoolean)
        assertEquals(1, projectCommands.lastNestedDevicePresetFilter?.categoryIndex)
        assertEquals("Bitwig", projectCommands.lastNestedDevicePresetFilter?.expectedCreatorName)
        assertTrue(filter.getAsJsonObject("result").get("presetCatalogRefreshPending").asBoolean)

        val load = parse(router.handle(
            """{"id":6362,"method":"device_nested_load_preset","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"master-layer-1","expectedNestedChannelName":"Master Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Master Saturator","expectedNestedPresetName":"Warm","presetIndex":1,"expectedTargetPresetName":"Tape"}}""",
        ))
        assertTrue(load.get("ok").asBoolean)
        assertEquals(PopupBrowserTarget.MASTER, projectCommands.lastNestedDevicePresetLoad?.address?.target)
        assertEquals("Tape", projectCommands.lastNestedDevicePresetLoad?.expectedTargetPresetName)
        assertTrue(load.getAsJsonObject("result").get("verificationRequired").asBoolean)
    }

    @Test
    fun `rejects empty or stale nested preset operations`() {
        val empty = parse(router.handle(
            """{"id":6363,"method":"device_nested_set_preset_filter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide"}}""",
        ))
        val staleFilter = parse(router.handle(
            """{"id":6364,"method":"device_nested_set_preset_filter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","categoryIndex":1,"expectedCategoryName":"Reverb"}}""",
        ))
        val stalePreset = parse(router.handle(
            """{"id":6365,"method":"device_nested_load_preset","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","presetIndex":1,"expectedTargetPresetName":"Old Delay"}}""",
        ))
        assertEquals("invalid_params", empty.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleFilter.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stalePreset.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastNestedDevicePresetFilter)
        assertNull(projectCommands.lastNestedDevicePresetLoad)
    }

    @Test
    fun `serializes and switches guarded top level and nested active chains`() {
        val project = parse(router.handle("""{"id":6366,"method":"get_project"}"""))
        val trackFocus = project.getAsJsonObject("result")
            .getAsJsonArray("tracks")[0].asJsonObject
            .getAsJsonObject("deviceParameterFocus")
        val topSelector = trackFocus.getAsJsonObject("chainSelector")
        assertEquals("Concert Grand.wav", trackFocus.get("sampleName").asString)
        assertTrue(trackFocus.get("hasSlots").asBoolean)
        assertEquals("Audio FX", trackFocus.getAsJsonArray("slotNames")[1].asString)
        assertEquals(3, topSelector.get("chainCount").asInt)
        assertEquals(1, topSelector.get("activeChainIndex").asInt)
        assertEquals("piano-chain-felt", topSelector.get("activeChainChannelId").asString)
        val nestedSelector = trackFocus.getAsJsonObject("nestedDeviceParameterFocus")
            .getAsJsonObject("chainSelector")
        assertEquals(
            "Delay Texture.wav",
            trackFocus.getAsJsonObject("nestedDeviceParameterFocus").get("sampleName").asString,
        )
        assertEquals("Wide Chain", nestedSelector.get("activeChainName").asString)

        val track = parse(router.handle(
            """{"id":6367,"method":"device_set_active_chain","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","expectedChainCount":3,"expectedActiveChainIndex":1,"activeChainIndex":2}}""",
        ))
        assertTrue(track.get("ok").asBoolean)
        assertEquals(2, projectCommands.lastDeviceActiveChain?.activeChainIndex)
        assertEquals(PopupBrowserTarget.TRACK, projectCommands.lastDeviceActiveChain?.target?.chain?.target)

        val master = parse(router.handle(
            """{"id":6368,"method":"device_set_active_chain","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","expectedChainCount":2,"expectedActiveChainIndex":0,"activeChainIndex":1}}""",
        ))
        assertTrue(master.get("ok").asBoolean)
        assertEquals(PopupBrowserTarget.MASTER, projectCommands.lastDeviceActiveChain?.target?.chain?.target)

        val nestedTrack = parse(router.handle(
            """{"id":6369,"method":"device_nested_set_active_chain","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","expectedChainCount":2,"expectedActiveChainIndex":0,"activeChainIndex":1}}""",
        ))
        assertTrue(nestedTrack.get("ok").asBoolean)
        assertEquals(1, projectCommands.lastNestedDeviceActiveChain?.activeChainIndex)

        val nestedMaster = parse(router.handle(
            """{"id":6370,"method":"device_nested_set_active_chain","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"master-layer-1","expectedNestedChannelName":"Master Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Master Saturator","expectedNestedPresetName":"Warm","expectedChainCount":2,"expectedActiveChainIndex":1,"activeChainIndex":0}}""",
        ))
        assertTrue(nestedMaster.get("ok").asBoolean)
        assertEquals(PopupBrowserTarget.MASTER, projectCommands.lastNestedDeviceActiveChain?.address?.target)
    }

    @Test
    fun `rejects stale or out of range active chain writes`() {
        val staleCount = parse(router.handle(
            """{"id":6371,"method":"device_set_active_chain","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","expectedChainCount":4,"expectedActiveChainIndex":1,"activeChainIndex":2}}""",
        ))
        val staleCurrent = parse(router.handle(
            """{"id":6372,"method":"device_set_active_chain","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","expectedChainCount":3,"expectedActiveChainIndex":0,"activeChainIndex":2}}""",
        ))
        val outsideCurrentCount = parse(router.handle(
            """{"id":6373,"method":"device_nested_set_active_chain","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","expectedChainCount":2,"expectedActiveChainIndex":0,"activeChainIndex":2}}""",
        ))
        val invalidCount = parse(router.handle(
            """{"id":6374,"method":"device_set_active_chain","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","expectedChainCount":0,"expectedActiveChainIndex":0,"activeChainIndex":0}}""",
        ))
        assertEquals("invalid_state", staleCount.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleCurrent.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", outsideCurrentCount.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", invalidCount.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastDeviceActiveChain)
        assertNull(projectCommands.lastNestedDeviceActiveChain)
    }

    @Test
    fun `writes guarded nested device ui for track and master`() {
        val track = parse(router.handle(
            """{"id":6375,"method":"device_nested_set_ui","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","windowOpen":true,"expanded":false}}""",
        ))
        assertTrue(track.get("ok").asBoolean)
        assertEquals(true, projectCommands.lastNestedDeviceUi?.windowOpen)
        assertEquals(false, projectCommands.lastNestedDeviceUi?.expanded)
        val trackResult = track.getAsJsonObject("result")
        assertTrue(trackResult.get("changesBitwigUi").asBoolean)
        assertEquals(2, trackResult.getAsJsonArray("modifiedFields").size())

        val master = parse(router.handle(
            """{"id":6376,"method":"device_nested_set_ui","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"master-layer-1","expectedNestedChannelName":"Master Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Master Saturator","expectedNestedPresetName":"Warm","remoteControlsSectionVisible":true}}""",
        ))
        assertTrue(master.get("ok").asBoolean)
        assertEquals(PopupBrowserTarget.MASTER, projectCommands.lastNestedDeviceUi?.target?.target)
        assertEquals(true, projectCommands.lastNestedDeviceUi?.remoteControlsSectionVisible)
    }

    @Test
    fun `rejects empty or stale nested device ui writes`() {
        val empty = parse(router.handle(
            """{"id":6377,"method":"device_nested_set_ui","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide"}}""",
        ))
        val stale = parse(router.handle(
            """{"id":6378,"method":"device_nested_set_ui","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Old Layer FX","expectedNestedPresetName":"Wide","windowOpen":true}}""",
        ))
        assertEquals("invalid_params", empty.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastNestedDeviceUi)
    }

    @Test
    fun `rejects unsafe or stale nested parameter writes`() {
        val range = parse(router.handle(
            """{"id":637,"method":"device_nested_set_remote_control","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","pageIndex":0,"expectedPageName":"Layer Controls","parameterIndex":0,"expectedParameterName":"Mix","valueNormalized":1.01}}""",
        ))
        val stale = parse(router.handle(
            """{"id":638,"method":"device_nested_set_direct_parameter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Old Layer FX","expectedNestedPresetName":"Wide","parameterIndex":0,"expectedParameterId":"layer-fx-mix","expectedParameterName":"Mix","valueNormalized":0.5}}""",
        ))
        val staleId = parse(router.handle(
            """{"id":639,"method":"device_nested_set_direct_parameter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","parameterIndex":0,"expectedParameterId":"old-id","expectedParameterName":"Mix","valueNormalized":0.5}}""",
        ))
        assertEquals("invalid_params", range.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleId.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastNestedDeviceRemoteControl)
        assertNull(projectCommands.lastNestedDeviceDirectParameter)
    }

    @Test
    fun `focuses a guarded device parameter page without ui selection`() {
        val response = parse(router.handle(
            """{"id":64,"method":"device_focus_parameters","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","pageIndex":2}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            DeviceParameterFocusRequest(0, "track-piano", 1, "Kontakt 8", "Grand Piano", 2),
            projectCommands.lastDeviceParameterFocus,
        )
        val result = response.getAsJsonObject("result")
        assertTrue(result.get("parameterRefreshPending").asBoolean)
        assertTrue(result.get("uiSelectionIndependent").asBoolean)
    }

    @Test
    fun `pages guarded focused device layers and drum pads`() {
        val layers = parse(router.handle(
            """{"id":641,"method":"device_set_nested_bank_page","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","startIndex":16}}""",
        ))
        assertTrue(layers.get("ok").asBoolean)
        assertEquals(
            DeviceNestedBankPageRequest(
                0, "track-piano", 1, "Kontakt 8", "Grand Piano", DeviceNestedBankKind.LAYERS, 16,
            ),
            projectCommands.lastDeviceNestedBankPage,
        )
        assertTrue(layers.getAsJsonObject("result").get("nestedBankRefreshPending").asBoolean)

        val pads = parse(router.handle(
            """{"id":642,"method":"device_set_nested_bank_page","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"drum_pads","startIndex":32}}""",
        ))
        assertTrue(pads.get("ok").asBoolean)
        assertEquals(DeviceNestedBankKind.DRUM_PADS, projectCommands.lastDeviceNestedBankPage?.kind)
        assertEquals(32, projectCommands.lastDeviceNestedBankPage?.startIndex)
    }

    @Test
    fun `pages an exact nested layer device chain`() {
        val response = parse(router.handle(
            """{"id":6421,"method":"device_set_nested_device_page","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","startIndex":8}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            DeviceNestedDevicePageRequest(
                0,
                "track-piano",
                1,
                "Kontakt 8",
                "Grand Piano",
                DeviceNestedBankKind.LAYERS,
                0,
                "layer-main",
                "Main Layer",
                8,
            ),
            projectCommands.lastDeviceNestedDevicePage,
        )
        assertTrue(response.getAsJsonObject("result").get("nestedDeviceRefreshPending").asBoolean)
    }

    @Test
    fun `rejects stale nested channel identity and unavailable nested device page`() {
        val stale = parse(router.handle(
            """{"id":6422,"method":"device_set_nested_device_page","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"old-layer","expectedNestedChannelName":"Main Layer","startIndex":0}}""",
        ))
        val outside = parse(router.handle(
            """{"id":6423,"method":"device_set_nested_device_page","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","startIndex":12}}""",
        ))
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", outside.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastDeviceNestedDevicePage)
    }

    @Test
    fun `sets exact nested layer mixer fields`() {
        val response = parse(router.handle(
            """{"id":6424,"method":"device_set_nested_channel_mixer","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","volumeNormalized":0.65,"panNormalized":0.4,"muted":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            DeviceNestedChannelMixerUpdateRequest(
                0,
                "track-piano",
                1,
                "Kontakt 8",
                "Grand Piano",
                DeviceNestedBankKind.LAYERS,
                0,
                "layer-main",
                "Main Layer",
                0.65,
                0.4,
                true,
                null,
                null,
            ),
            projectCommands.lastDeviceNestedChannelMixer,
        )
        assertEquals(
            listOf("volumeNormalized", "panNormalized", "muted"),
            response.getAsJsonObject("result").getAsJsonArray("modifiedFields").map { it.asString },
        )
    }

    @Test
    fun `rejects empty out of range and stale nested channel mixer writes`() {
        val empty = parse(router.handle(
            """{"id":6425,"method":"device_set_nested_channel_mixer","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer"}}""",
        ))
        val range = parse(router.handle(
            """{"id":6426,"method":"device_set_nested_channel_mixer","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","panNormalized":1.1}}""",
        ))
        val stale = parse(router.handle(
            """{"id":6427,"method":"device_set_nested_channel_mixer","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Old Layer","soloed":true}}""",
        ))
        assertEquals("invalid_params", empty.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", range.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastDeviceNestedChannelMixer)
    }

    @Test
    fun `edits guarded nested device chain structure`() {
        val insert = parse(router.handle(
            """{"id":646,"method":"device_nested_insert","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","provider":"bitwig","deviceId":"01234567-89ab-cdef-0123-456789abcdef","location":"end"}}""",
        ))
        assertTrue(insert.get("ok").asBoolean)
        assertEquals(DeviceInsertionLocation.END, projectCommands.lastNestedDeviceInsert?.location)

        val replace = parse(router.handle(
            """{"id":647,"method":"device_nested_replace","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","provider":"vst3","deviceId":"com.example.effect","confirmReplace":true}}""",
        ))
        assertTrue(replace.get("ok").asBoolean)
        assertEquals(DeviceProvider.VST3, projectCommands.lastNestedDeviceReplace?.provider)

        val enabled = parse(router.handle(
            """{"id":648,"method":"device_nested_set_enabled","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","enabled":false}}""",
        ))
        assertTrue(enabled.get("ok").asBoolean)
        assertEquals(false, projectCommands.lastNestedDeviceEnabled?.enabled)

        val duplicate = parse(router.handle(
            """{"id":649,"method":"device_nested_duplicate","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide"}}""",
        ))
        assertTrue(duplicate.get("ok").asBoolean)
        assertEquals(0, projectCommands.lastNestedDeviceDuplicate?.nestedDeviceBankIndex)

        val move = parse(router.handle(
            """{"id":650,"method":"device_nested_move","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","sourceNestedDeviceBankIndex":0,"expectedSourceNestedDeviceName":"Layer FX","expectedSourceNestedPresetName":"Wide","destinationNestedDeviceBankIndex":1,"expectedDestinationNestedDeviceName":"Layer EQ","expectedDestinationNestedPresetName":"Clean","placement":"after"}}""",
        ))
        assertTrue(move.get("ok").asBoolean)
        assertEquals(DeviceMovePlacement.AFTER, projectCommands.lastNestedDeviceMove?.placement)

        val delete = parse(router.handle(
            """{"id":651,"method":"device_nested_delete","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","confirmDelete":true}}""",
        ))
        assertTrue(delete.get("ok").asBoolean)
        assertEquals("Layer FX", projectCommands.lastNestedDeviceDelete?.expectedNestedDeviceName)
    }

    @Test
    fun `copies and moves guarded devices across nested chains for track and master`() {
        val copy = parse(router.handle(
            """{"id":6511,"method":"device_nested_copy_to_chain","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","destinationKind":"drum_pads","destinationNestedChannelBankIndex":0,"expectedDestinationNestedChannelId":"pad-kick","expectedDestinationNestedChannelName":"Kick","location":"end"}}""",
        ))
        assertTrue(copy.get("ok").asBoolean)
        assertEquals(DeviceNestedBankKind.DRUM_PADS, projectCommands.lastNestedDeviceCopyToChain?.destinationKind)
        assertEquals(DeviceInsertionLocation.END, projectCommands.lastNestedDeviceCopyToChain?.location)
        val copyResult = copy.getAsJsonObject("result")
        assertEquals("layer-main", copyResult.get("sourceNestedChannelId").asString)
        assertEquals("pad-kick", copyResult.get("destinationNestedChannelId").asString)
        assertTrue(copyResult.get("verificationRequired").asBoolean)

        val move = parse(router.handle(
            """{"id":6512,"method":"device_nested_move_to_chain","params":{"target":"master","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"master-layer-1","expectedNestedChannelName":"Master Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Master Saturator","expectedNestedPresetName":"Warm","destinationKind":"drum_pads","destinationNestedChannelBankIndex":0,"expectedDestinationNestedChannelId":"master-pad-kick","expectedDestinationNestedChannelName":"Master Kick","location":"start","confirmMove":true}}""",
        ))
        assertTrue(move.get("ok").asBoolean)
        assertEquals(PopupBrowserTarget.MASTER, projectCommands.lastNestedDeviceMoveToChain?.source?.target)
        assertEquals(DeviceInsertionLocation.START, projectCommands.lastNestedDeviceMoveToChain?.location)
        assertEquals("master", move.getAsJsonObject("result").get("target").asString)
    }

    @Test
    fun `rejects unconfirmed or stale cross nested chain moves`() {
        val unconfirmed = parse(router.handle(
            """{"id":6513,"method":"device_nested_move_to_chain","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","destinationKind":"drum_pads","destinationNestedChannelBankIndex":0,"expectedDestinationNestedChannelId":"pad-kick","expectedDestinationNestedChannelName":"Kick","location":"end","confirmMove":false}}""",
        ))
        val staleDestination = parse(router.handle(
            """{"id":6514,"method":"device_nested_copy_to_chain","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","destinationKind":"drum_pads","destinationNestedChannelBankIndex":0,"expectedDestinationNestedChannelId":"old-pad","expectedDestinationNestedChannelName":"Kick","location":"end"}}""",
        ))
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleDestination.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastNestedDeviceMoveToChain)
        assertNull(projectCommands.lastNestedDeviceCopyToChain)
    }

    @Test
    fun `copies and moves guarded top level devices across track and master chains`() {
        val copy = parse(router.handle(
            """{"id":6515,"method":"device_copy_to_chain","params":{"sourceTarget":"track","sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","sourceDeviceIndex":1,"expectedSourceDeviceName":"Kontakt 8","expectedSourcePresetName":"Grand Piano","destinationTarget":"master","expectedDestinationChannelId":"master-main","location":"end"}}""",
        ))
        assertTrue(copy.get("ok").asBoolean)
        val copyRequest = projectCommands.lastTopLevelDeviceCopyToChain
        assertEquals(PopupBrowserTarget.TRACK, copyRequest?.source?.chain?.target)
        assertEquals(PopupBrowserTarget.MASTER, copyRequest?.destination?.target)
        assertEquals(DeviceInsertionLocation.END, copyRequest?.location)
        val copyResult = copy.getAsJsonObject("result")
        assertEquals("track-piano", copyResult.get("sourceChannelId").asString)
        assertEquals("master-main", copyResult.get("destinationChannelId").asString)
        assertTrue(copyResult.get("verificationRequired").asBoolean)

        val move = parse(router.handle(
            """{"id":6516,"method":"device_move_to_chain","params":{"sourceTarget":"master","expectedSourceChannelId":"master-main","sourceDeviceIndex":1,"expectedSourceDeviceName":"Peak Limiter","expectedSourcePresetName":"Master","destinationTarget":"track","destinationTrackIndex":1,"expectedDestinationChannelId":"track-drums","location":"start","confirmMove":true}}""",
        ))
        assertTrue(move.get("ok").asBoolean)
        val moveRequest = projectCommands.lastTopLevelDeviceMoveToChain
        assertEquals(PopupBrowserTarget.MASTER, moveRequest?.source?.chain?.target)
        assertEquals(PopupBrowserTarget.TRACK, moveRequest?.destination?.target)
        assertEquals(1, moveRequest?.destination?.trackIndex)
        assertEquals(DeviceInsertionLocation.START, moveRequest?.location)
    }

    @Test
    fun `rejects unsafe or stale top level cross chain transfers`() {
        val unconfirmed = parse(router.handle(
            """{"id":6517,"method":"device_move_to_chain","params":{"sourceTarget":"master","expectedSourceChannelId":"master-main","sourceDeviceIndex":1,"expectedSourceDeviceName":"Peak Limiter","expectedSourcePresetName":"Master","destinationTarget":"track","destinationTrackIndex":1,"expectedDestinationChannelId":"track-drums","location":"start","confirmMove":false}}""",
        ))
        val staleSource = parse(router.handle(
            """{"id":6518,"method":"device_copy_to_chain","params":{"sourceTarget":"track","sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","sourceDeviceIndex":1,"expectedSourceDeviceName":"Kontakt 8","expectedSourcePresetName":"Old Piano","destinationTarget":"master","expectedDestinationChannelId":"master-main","location":"end"}}""",
        ))
        val staleDestination = parse(router.handle(
            """{"id":6519,"method":"device_copy_to_chain","params":{"sourceTarget":"track","sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","sourceDeviceIndex":1,"expectedSourceDeviceName":"Kontakt 8","expectedSourcePresetName":"Grand Piano","destinationTarget":"master","expectedDestinationChannelId":"old-master","location":"end"}}""",
        ))
        val masterWithTrackIndex = parse(router.handle(
            """{"id":6520,"method":"device_copy_to_chain","params":{"sourceTarget":"master","sourceTrackIndex":0,"expectedSourceChannelId":"master-main","sourceDeviceIndex":1,"expectedSourceDeviceName":"Peak Limiter","expectedSourcePresetName":"Master","destinationTarget":"track","destinationTrackIndex":1,"expectedDestinationChannelId":"track-drums","location":"start"}}""",
        ))
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleSource.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleDestination.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", masterWithTrackIndex.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastTopLevelDeviceCopyToChain)
        assertNull(projectCommands.lastTopLevelDeviceMoveToChain)
    }

    @Test
    fun `plans and submits one guarded official top level device batch move`() {
        val guardedMove =
            """"expectedProjectName":"Writing Session","sourceTarget":"track","sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","expectedSourceDeviceCount":2,"expectedSourceDeviceOrder":[{"deviceIndex":0,"expectedDeviceName":"Humanize","expectedPresetName":"init","expectedDeviceType":"note-effect"},{"deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","expectedDeviceType":"instrument"}],"sources":[{"deviceIndex":0,"expectedDeviceName":"Humanize","expectedPresetName":"init","expectedDeviceType":"note-effect"},{"deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","expectedDeviceType":"instrument"}],"destinationTarget":"master","expectedDestinationChannelId":"master-main","expectedDestinationDeviceCount":2,"expectedDestinationDeviceOrder":[{"deviceIndex":0,"expectedDeviceName":"EQ+","expectedPresetName":"Clean","expectedDeviceType":"audio-effect"},{"deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","expectedDeviceType":"audio-effect"}],"placement":"before","destinationDevice":{"deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","expectedDeviceType":"audio-effect"}"""

        val plan = parse(router.handle(
            """{"id":6521,"method":"device_move_batch_plan","params":{$guardedMove}}""",
        ))
        assertTrue(plan.get("ok").asBoolean, plan.toString())
        val planResult = plan.getAsJsonObject("result")
        assertEquals("track-piano", planResult.get("sourceChannelId").asString)
        assertEquals("master-main", planResult.get("destinationChannelId").asString)
        assertFalse(planResult.get("sameChain").asBoolean)
        assertTrue(planResult.get("officialSingleInsertionPointCall").asBoolean)
        assertFalse(planResult.get("transactionalRollbackSupported").asBoolean)
        assertFalse(planResult.get("stableDeviceIdSupported").asBoolean)
        assertFalse(planResult.get("officialVarargOrderGuaranteeDocumented").asBoolean)
        assertEquals(
            listOf("EQ+", "Humanize", "Kontakt 8", "Peak Limiter"),
            planResult.getAsJsonArray("expectedDestinationDeviceOrderAfter")
                .map { it.asJsonObject.get("deviceName").asString },
        )
        assertNull(projectCommands.lastTopLevelDeviceBatchMove)

        val moved = parse(router.handle(
            """{"id":6522,"method":"device_move_batch","params":{$guardedMove,"confirmMove":true}}""",
        ))
        assertTrue(moved.get("ok").asBoolean)
        assertEquals(
            TopLevelDeviceBatchMoveRequest(
                sourceChain = TopLevelDeviceChainAddressRequest(
                    PopupBrowserTarget.TRACK,
                    0,
                    "track-piano",
                ),
                sources = listOf(
                    TopLevelDeviceIdentityRequest(0, "Humanize", "init", "note-effect"),
                    TopLevelDeviceIdentityRequest(1, "Kontakt 8", "Grand Piano", "instrument"),
                ),
                destination = TopLevelDeviceChainAddressRequest(
                    PopupBrowserTarget.MASTER,
                    null,
                    "master-main",
                ),
                placement = TopLevelDeviceBatchMovePlacement.BEFORE,
                destinationDevice = TopLevelDeviceIdentityRequest(
                    1,
                    "Peak Limiter",
                    "Master",
                    "audio-effect",
                ),
            ),
            projectCommands.lastTopLevelDeviceBatchMove,
        )
        val movedResult = moved.getAsJsonObject("result")
        assertTrue(movedResult.get("inventoryRefreshPending").asBoolean)
        assertTrue(movedResult.get("verificationRequired").asBoolean)
    }

    @Test
    fun `plans same chain device batch order without writing`() {
        val plan = parse(router.handle(
            """{"id":6523,"method":"device_move_batch_plan","params":{"expectedProjectName":"Writing Session","sourceTarget":"track","sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","expectedSourceDeviceCount":2,"expectedSourceDeviceOrder":[{"deviceIndex":0,"expectedDeviceName":"Humanize","expectedPresetName":"init","expectedDeviceType":"note-effect"},{"deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","expectedDeviceType":"instrument"}],"sources":[{"deviceIndex":0,"expectedDeviceName":"Humanize","expectedPresetName":"init","expectedDeviceType":"note-effect"}],"destinationTarget":"track","destinationTrackIndex":0,"expectedDestinationChannelId":"track-piano","expectedDestinationDeviceCount":2,"expectedDestinationDeviceOrder":[{"deviceIndex":0,"expectedDeviceName":"Humanize","expectedPresetName":"init","expectedDeviceType":"note-effect"},{"deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","expectedDeviceType":"instrument"}],"placement":"after","destinationDevice":{"deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","expectedDeviceType":"instrument"}}}""",
        ))
        assertTrue(plan.get("ok").asBoolean)
        val result = plan.getAsJsonObject("result")
        assertTrue(result.get("sameChain").asBoolean)
        assertEquals(
            listOf("Kontakt 8", "Humanize"),
            result.getAsJsonArray("expectedSourceDeviceOrderAfter")
                .map { it.asJsonObject.get("deviceName").asString },
        )
        assertNull(projectCommands.lastTopLevelDeviceBatchMove)
    }

    @Test
    fun `rejects stale incomplete unsorted and unconfirmed device batch moves`() {
        val common =
            """"expectedProjectName":"Writing Session","sourceTarget":"track","sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","expectedSourceDeviceCount":2,"expectedSourceDeviceOrder":[{"deviceIndex":0,"expectedDeviceName":"Humanize","expectedPresetName":"init","expectedDeviceType":"note-effect"},{"deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","expectedDeviceType":"instrument"}],"destinationTarget":"master","expectedDestinationChannelId":"master-main","expectedDestinationDeviceCount":2,"expectedDestinationDeviceOrder":[{"deviceIndex":0,"expectedDeviceName":"EQ+","expectedPresetName":"Clean","expectedDeviceType":"audio-effect"},{"deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","expectedDeviceType":"audio-effect"}],"placement":"end""""
        val staleOrder = parse(router.handle(
            """{"id":6524,"method":"device_move_batch_plan","params":{$common,"sources":[{"deviceIndex":0,"expectedDeviceName":"Old Humanize","expectedPresetName":"init","expectedDeviceType":"note-effect"}]}}""",
        ))
        val unsorted = parse(router.handle(
            """{"id":6525,"method":"device_move_batch_plan","params":{$common,"sources":[{"deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","expectedDeviceType":"instrument"},{"deviceIndex":0,"expectedDeviceName":"Humanize","expectedPresetName":"init","expectedDeviceType":"note-effect"}]}}""",
        ))
        val unconfirmed = parse(router.handle(
            """{"id":6526,"method":"device_move_batch","params":{$common,"sources":[{"deviceIndex":0,"expectedDeviceName":"Humanize","expectedPresetName":"init","expectedDeviceType":"note-effect"}],"confirmMove":false}}""",
        ))
        val truncatedSnapshot = projectSnapshot.copy(
            tracks = projectSnapshot.tracks.map { track ->
                if (track.observedBankIndex == 0) track.copy(devicesTruncated = true) else track
            },
        )
        val truncatedRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { truncatedSnapshot },
            projectCommands = projectCommands,
        )
        val incomplete = parse(truncatedRouter.handle(
            """{"id":6527,"method":"device_move_batch_plan","params":{$common,"sources":[{"deviceIndex":0,"expectedDeviceName":"Humanize","expectedPresetName":"init","expectedDeviceType":"note-effect"}]}}""",
        ))
        assertEquals("invalid_state", staleOrder.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unsorted.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", incomplete.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastTopLevelDeviceBatchMove)
    }

    @Test
    fun `rejects stale or unsafe nested device structure edits`() {
        val stale = parse(router.handle(
            """{"id":652,"method":"device_nested_set_enabled","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Old FX","expectedNestedPresetName":"Wide","enabled":false}}""",
        ))
        val unconfirmed = parse(router.handle(
            """{"id":653,"method":"device_nested_delete","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","confirmDelete":false}}""",
        ))
        val sameMoveTarget = parse(router.handle(
            """{"id":654,"method":"device_nested_move","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","sourceNestedDeviceBankIndex":0,"expectedSourceNestedDeviceName":"Layer FX","expectedSourceNestedPresetName":"Wide","destinationNestedDeviceBankIndex":0,"expectedDestinationNestedDeviceName":"Layer FX","expectedDestinationNestedPresetName":"Wide","placement":"after"}}""",
        ))
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", sameMoveTarget.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastNestedDeviceEnabled)
        assertNull(projectCommands.lastNestedDeviceDelete)
        assertNull(projectCommands.lastNestedDeviceMove)
    }

    @Test
    fun `rejects invalid or unavailable nested device pages`() {
        val kind = parse(router.handle(
            """{"id":643,"method":"device_set_nested_bank_page","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"slots","startIndex":0}}""",
        ))
        val outside = parse(router.handle(
            """{"id":644,"method":"device_set_nested_bank_page","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","startIndex":20}}""",
        ))
        val unavailable = parse(router.handle(
            """{"id":645,"method":"device_set_nested_bank_page","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":0,"expectedDeviceName":"Humanize","expectedPresetName":"init","kind":"layers","startIndex":0}}""",
        ))
        assertEquals("invalid_params", kind.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", outside.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", unavailable.getAsJsonObject("error").get("code").asString)
    }

    @Test
    fun `sets a guarded device remote control`() {
        val response = parse(router.handle(
            """{"id":65,"method":"device_set_remote_control","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","pageIndex":0,"expectedPageName":"Performance","parameterIndex":0,"expectedParameterName":"Dynamics","valueNormalized":0.82}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            DeviceRemoteControlUpdateRequest(
                0,
                "track-piano",
                1,
                "Kontakt 8",
                "Grand Piano",
                0,
                "Performance",
                0,
                "Dynamics",
                0.82,
            ),
            projectCommands.lastDeviceRemoteControl,
        )
        val result = response.getAsJsonObject("result")
        assertEquals("Kontakt 8", result.get("deviceName").asString)
        assertEquals("Dynamics", result.get("parameterName").asString)
        assertEquals(0.82, result.get("valueNormalized").asDouble)
    }

    @Test
    fun `manages guarded remote control automation for track master and nested devices`() {
        val track = parse(router.handle(
            """{"id":651,"method":"device_manage_remote_control_automation","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","pageIndex":0,"expectedPageName":"Performance","parameterIndex":0,"expectedParameterName":"Dynamics","expectedHasAutomation":false,"operation":"write_gesture","valueNormalized":0.8,"confirmAutomationWrite":true}}""",
        ))
        assertTrue(track.get("ok").asBoolean)
        assertEquals(
            RemoteControlAutomationOperation.WRITE_GESTURE,
            projectCommands.lastDeviceRemoteControlAutomation?.operation,
        )
        assertEquals(0.8, projectCommands.lastDeviceRemoteControlAutomation?.valueNormalized)
        assertTrue(track.getAsJsonObject("result").get("automationWriteGestureSubmitted").asBoolean)
        assertFalse(track.getAsJsonObject("result").get("structuredAutomationPointEditingSupported").asBoolean)

        val master = parse(router.handle(
            """{"id":652,"method":"master_device_manage_remote_control_automation","params":{"expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master","pageIndex":0,"expectedPageName":"Mastering","parameterIndex":0,"expectedParameterName":"Gain","expectedHasAutomation":true,"operation":"delete_all_automation","confirmDeleteAutomation":true}}""",
        ))
        assertTrue(master.get("ok").asBoolean)
        assertEquals(
            RemoteControlAutomationOperation.DELETE_ALL_AUTOMATION,
            masterDeviceCommands.lastRemoteControlAutomation?.operation,
        )
        assertTrue(master.getAsJsonObject("result").get("deleteAllAutomationSubmitted").asBoolean)

        val nested = parse(router.handle(
            """{"id":653,"method":"device_nested_manage_remote_control_automation","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","kind":"layers","nestedChannelBankIndex":0,"expectedNestedChannelId":"layer-main","expectedNestedChannelName":"Main Layer","nestedDeviceBankIndex":0,"expectedNestedDeviceName":"Layer FX","expectedNestedPresetName":"Wide","pageIndex":0,"expectedPageName":"Layer Controls","parameterIndex":0,"expectedParameterName":"Mix","expectedHasAutomation":true,"operation":"restore_automation_control"}}""",
        ))
        assertTrue(nested.get("ok").asBoolean)
        assertEquals(
            RemoteControlAutomationOperation.RESTORE_AUTOMATION_CONTROL,
            projectCommands.lastNestedDeviceRemoteControlAutomation?.operation,
        )
        assertTrue(nested.getAsJsonObject("result").get("automationControlRestoreSubmitted").asBoolean)
    }

    @Test
    fun `rejects unconfirmed contradictory and stale remote control automation operations`() {
        val unconfirmedGesture = parse(router.handle(
            """{"id":654,"method":"device_manage_remote_control_automation","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","pageIndex":0,"expectedPageName":"Performance","parameterIndex":0,"expectedParameterName":"Dynamics","expectedHasAutomation":false,"operation":"write_gesture","valueNormalized":0.8}}""",
        ))
        val contradictoryDelete = parse(router.handle(
            """{"id":655,"method":"device_manage_remote_control_automation","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","pageIndex":0,"expectedPageName":"Performance","parameterIndex":0,"expectedParameterName":"Dynamics","expectedHasAutomation":false,"operation":"delete_all_automation","confirmDeleteAutomation":true}}""",
        ))
        val staleAutomationState = parse(router.handle(
            """{"id":656,"method":"device_manage_remote_control_automation","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","pageIndex":0,"expectedPageName":"Performance","parameterIndex":1,"expectedParameterName":"Articulation","expectedHasAutomation":false,"operation":"restore_automation_control"}}""",
        ))

        assertEquals("invalid_params", unconfirmedGesture.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", contradictoryDelete.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleAutomationState.getAsJsonObject("error").get("code").asString)
    }

    @Test
    fun `rejects unsafe or stale device parameter writes`() {
        val outOfRange = parse(router.handle(
            """{"id":66,"method":"device_set_remote_control","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","pageIndex":0,"expectedPageName":"Performance","parameterIndex":0,"expectedParameterName":"Dynamics","valueNormalized":1.01}}""",
        ))
        val staleParameter = parse(router.handle(
            """{"id":67,"method":"device_set_remote_control","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","pageIndex":0,"expectedPageName":"Performance","parameterIndex":0,"expectedParameterName":"Brightness","valueNormalized":0.5}}""",
        ))
        val staleDevice = parse(router.handle(
            """{"id":68,"method":"device_focus_parameters","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 7","expectedPresetName":"Grand Piano"}}""",
        ))
        assertEquals("invalid_params", outOfRange.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleParameter.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleDevice.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastDeviceRemoteControl)
        assertNull(projectCommands.lastDeviceParameterFocus)
    }

    @Test
    fun `sets guarded direct parameter and reports fixed write resolution`() {
        val response = parse(router.handle(
            """{"id":69,"method":"device_set_direct_parameter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","parameterIndex":1,"expectedParameterId":"kt8-tone","expectedParameterName":"Tone","valueNormalized":0.625}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            DeviceDirectParameterUpdateRequest(
                0, "track-piano", 1, "Kontakt 8", "Grand Piano", 1, "kt8-tone", "Tone", 0.625,
            ),
            projectCommands.lastDeviceDirectParameter,
        )
        val result = response.getAsJsonObject("result")
        assertEquals("kt8-tone", result.get("parameterId").asString)
        assertEquals(16_384, result.get("writeResolution").asInt)
    }

    @Test
    fun `rejects out of range and stale direct parameter writes`() {
        val outOfRange = parse(router.handle(
            """{"id":70,"method":"device_set_direct_parameter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","parameterIndex":1,"expectedParameterId":"kt8-tone","expectedParameterName":"Tone","valueNormalized":-0.01}}""",
        ))
        val staleId = parse(router.handle(
            """{"id":71,"method":"device_set_direct_parameter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","parameterIndex":1,"expectedParameterId":"old-tone","expectedParameterName":"Tone","valueNormalized":0.5}}""",
        ))
        val staleName = parse(router.handle(
            """{"id":72,"method":"device_set_direct_parameter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","parameterIndex":1,"expectedParameterId":"kt8-tone","expectedParameterName":"Brightness","valueNormalized":0.5}}""",
        ))
        assertEquals("invalid_params", outOfRange.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleId.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleName.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastDeviceDirectParameter)
    }

    @Test
    fun `pages and writes direct parameters beyond the old fixed window`() {
        val pagedFocus = projectSnapshot.tracks[0].deviceParameterFocus.copy(
            directParameterCount = 700,
            directParameterStartIndex = 512,
            directParametersTruncated = true,
            directParameters = listOf(
                ProjectDirectParameterSnapshot(512, "kt8-global-512", "Global 512", 0.3, "30%"),
            ),
        )
        val pagedProject = projectSnapshot.copy(
            tracks = listOf(
                projectSnapshot.tracks[0].copy(deviceParameterFocus = pagedFocus),
                projectSnapshot.tracks[1],
            ),
        )
        val pagedCommands = RecordingProjectCommands()
        val pagedRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { pagedProject },
            projectCommands = pagedCommands,
        )
        val snapshot = parse(pagedRouter.handle("""{"id":615,"method":"get_project"}"""))
            .getAsJsonObject("result")
            .getAsJsonArray("tracks")[0].asJsonObject
            .getAsJsonObject("deviceParameterFocus")
        assertEquals(512, snapshot.get("directParameterStartIndex").asInt)
        assertEquals(512, snapshot.getAsJsonArray("directParameters")[0].asJsonObject.get("index").asInt)

        val page = parse(pagedRouter.handle(
            """{"id":616,"method":"device_set_direct_parameter_page","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","startIndex":600}}""",
        ))
        assertTrue(page.get("ok").asBoolean)
        assertEquals(600, pagedCommands.lastDeviceDirectParameterPage?.startIndex)

        val write = parse(pagedRouter.handle(
            """{"id":617,"method":"device_set_direct_parameter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","parameterIndex":512,"expectedParameterId":"kt8-global-512","expectedParameterName":"Global 512","valueNormalized":0.5}}""",
        ))
        assertTrue(write.get("ok").asBoolean)
        assertEquals(512, pagedCommands.lastDeviceDirectParameter?.parameterIndex)

        val invalid = parse(pagedRouter.handle(
            """{"id":618,"method":"device_set_direct_parameter_page","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","startIndex":700}}""",
        ))
        assertEquals("invalid_params", invalid.getAsJsonObject("error").get("code").asString)
    }

    @Test
    fun `filters and loads exact guarded device presets`() {
        val filter = parse(router.handle(
            """{"id":73,"method":"device_set_preset_filter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","categoryIndex":1,"expectedCategoryName":"Piano","creatorIndex":1,"expectedCreatorName":"Native Instruments"}}""",
        ))
        assertTrue(filter.get("ok").asBoolean)
        assertEquals(
            DevicePresetFilterRequest(
                0, "track-piano", 1, "Kontakt 8", "Grand Piano",
                1, "Piano", 1, "Native Instruments",
            ),
            projectCommands.lastDevicePresetFilter,
        )
        assertTrue(filter.getAsJsonObject("result").get("presetCatalogRefreshPending").asBoolean)

        val load = parse(router.handle(
            """{"id":74,"method":"device_load_preset","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedCurrentPresetName":"Grand Piano","presetIndex":1,"expectedTargetPresetName":"Felt Piano"}}""",
        ))
        assertTrue(load.get("ok").asBoolean)
        assertEquals(
            DevicePresetLoadRequest(0, "track-piano", 1, "Kontakt 8", "Grand Piano", 1, "Felt Piano"),
            projectCommands.lastDevicePresetLoad,
        )
    }

    @Test
    fun `rejects incomplete filters and stale preset catalog entries`() {
        val incomplete = parse(router.handle(
            """{"id":75,"method":"device_set_preset_filter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","categoryIndex":1}}""",
        ))
        val empty = parse(router.handle(
            """{"id":76,"method":"device_set_preset_filter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano"}}""",
        ))
        val staleFilter = parse(router.handle(
            """{"id":77,"method":"device_set_preset_filter","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","categoryIndex":1,"expectedCategoryName":"Bass"}}""",
        ))
        val staleLoad = parse(router.handle(
            """{"id":78,"method":"device_load_preset","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedCurrentPresetName":"Grand Piano","presetIndex":1,"expectedTargetPresetName":"Bright Piano"}}""",
        ))
        assertEquals("invalid_params", incomplete.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", empty.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleFilter.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleLoad.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastDevicePresetFilter)
        assertNull(projectCommands.lastDevicePresetLoad)
    }

    @Test
    fun `sets duplicates moves and deletes guarded devices`() {
        val enabled = parse(router.handle(
            """{"id":80,"method":"device_set_enabled","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","enabled":true}}""",
        ))
        assertTrue(enabled.get("ok").asBoolean)
        assertEquals(
            DeviceEnabledUpdateRequest(
                DeviceAddressRequest(0, "track-piano", 1, "Kontakt 8", "Grand Piano"),
                true,
            ),
            projectCommands.lastDeviceEnabled,
        )

        val duplicate = parse(router.handle(
            """{"id":81,"method":"device_duplicate","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":0,"expectedDeviceName":"Humanize","expectedPresetName":"init"}}""",
        ))
        assertTrue(duplicate.get("ok").asBoolean)
        assertEquals(
            DeviceAddressRequest(0, "track-piano", 0, "Humanize", "init"),
            projectCommands.lastDeviceDuplicate,
        )

        val move = parse(router.handle(
            """{"id":82,"method":"device_move","params":{"sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","sourceDeviceIndex":0,"expectedSourceDeviceName":"Humanize","expectedSourcePresetName":"init","destinationTrackIndex":0,"expectedDestinationChannelId":"track-piano","destinationDeviceIndex":1,"expectedDestinationDeviceName":"Kontakt 8","expectedDestinationPresetName":"Grand Piano","placement":"after"}}""",
        ))
        assertTrue(move.get("ok").asBoolean)
        assertEquals(
            DeviceMoveRequest(
                DeviceAddressRequest(0, "track-piano", 0, "Humanize", "init"),
                DeviceAddressRequest(0, "track-piano", 1, "Kontakt 8", "Grand Piano"),
                DeviceMovePlacement.AFTER,
            ),
            projectCommands.lastDeviceMove,
        )

        val delete = parse(router.handle(
            """{"id":83,"method":"device_delete","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":0,"expectedDeviceName":"Humanize","expectedPresetName":"init","confirmDelete":true}}""",
        ))
        assertTrue(delete.get("ok").asBoolean)
        assertEquals(
            DeviceAddressRequest(0, "track-piano", 0, "Humanize", "init"),
            projectCommands.lastDeviceDelete,
        )
    }

    @Test
    fun `sets exact guarded device ui fields`() {
        val response = parse(router.handle(
            """{"id":612,"method":"device_set_ui","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano","windowOpen":false,"expanded":true,"remoteControlsSectionVisible":false}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        val request = projectCommands.lastDeviceUi!!
        assertEquals(false, request.windowOpen)
        assertEquals(true, request.expanded)
        assertEquals(false, request.remoteControlsSectionVisible)
        assertTrue(response.getAsJsonObject("result").get("changesBitwigUi").asBoolean)
    }

    @Test
    fun `rejects empty or stale device ui updates`() {
        val uiCommands = RecordingProjectCommands()
        val uiRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot },
            projectCommands = uiCommands,
        )
        val empty = parse(uiRouter.handle(
            """{"id":613,"method":"device_set_ui","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano"}}""",
        ))
        val stale = parse(uiRouter.handle(
            """{"id":614,"method":"device_set_ui","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Old Piano","windowOpen":true}}""",
        ))
        assertEquals("invalid_params", empty.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertNull(uiCommands.lastDeviceUi)
    }

    @Test
    fun `rejects stale preset same-device moves and unconfirmed device deletes`() {
        val stalePreset = parse(router.handle(
            """{"id":84,"method":"device_set_enabled","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Old Piano","enabled":true}}""",
        ))
        val sameDevice = parse(router.handle(
            """{"id":85,"method":"device_move","params":{"sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","sourceDeviceIndex":1,"expectedSourceDeviceName":"Kontakt 8","expectedSourcePresetName":"Grand Piano","destinationTrackIndex":0,"expectedDestinationChannelId":"track-piano","destinationDeviceIndex":1,"expectedDestinationDeviceName":"Kontakt 8","expectedDestinationPresetName":"Grand Piano","placement":"before"}}""",
        ))
        val unconfirmed = parse(router.handle(
            """{"id":86,"method":"device_delete","params":{"trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":0,"expectedDeviceName":"Humanize","expectedPresetName":"init","confirmDelete":false}}""",
        ))
        assertEquals("invalid_state", stalePreset.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", sameDevice.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastDeviceEnabled)
        assertNull(projectCommands.lastDeviceMove)
        assertNull(projectCommands.lastDeviceDelete)
    }

    @Test
    fun `legacy project tracks command remains compatible`() {
        val legacy = parse(router.handle("""{"id":25,"method":"get_project_tracks"}"""))
            .getAsJsonObject("result")
        val current = parse(router.handle("""{"id":26,"method":"get_project"}"""))
            .getAsJsonObject("result")
        assertEquals(current, legacy)
        assertEquals("Piano", legacy.getAsJsonArray("tracks")[0].asJsonObject.get("name").asString)
    }

    @Test
    fun `pages complete action catalog and invokes exact confirmed identity`() {
        val page = parse(router.handle(
            """{"id":619,"method":"get_actions","params":{"startIndex":128}}""",
        )).getAsJsonObject("result")
        assertEquals(130, page.get("totalActionCount").asInt)
        assertEquals(128, page.get("pageStartIndex").asInt)
        assertEquals(2, page.getAsJsonArray("actions").size())
        assertFalse(page.get("pageTruncated").asBoolean)

        val invoke = parse(router.handle(
            """{"id":620,"method":"action_invoke","params":{"actionId":"action-0","expectedName":"Action 0","expectedCategoryId":"category-0","expectedCategoryName":"Category 0","expectedMenuItemText":"Run Action 0","confirmInvoke":true,"confirmUiContextDependent":true}}""",
        ))
        assertTrue(invoke.get("ok").asBoolean)
        assertEquals("action-0", projectCommands.lastApplicationAction?.actionId)
        assertTrue(invoke.getAsJsonObject("result").get("uiContextDependent").asBoolean)
    }

    @Test
    fun `rejects unconfirmed or stale application actions`() {
        val actionCommands = RecordingProjectCommands()
        val actionRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            applicationActionsSnapshot = { applicationActionsSnapshot },
            projectCommands = actionCommands,
        )
        val unconfirmed = parse(actionRouter.handle(
            """{"id":621,"method":"action_invoke","params":{"actionId":"action-0","expectedName":"Action 0","expectedCategoryId":"category-0","expectedCategoryName":"Category 0","expectedMenuItemText":"Run Action 0","confirmInvoke":false,"confirmUiContextDependent":true}}""",
        ))
        val stale = parse(actionRouter.handle(
            """{"id":622,"method":"action_invoke","params":{"actionId":"action-0","expectedName":"Action 0","expectedCategoryId":"category-0","expectedCategoryName":"Category 0","expectedMenuItemText":"Old menu text","confirmInvoke":true,"confirmUiContextDependent":true}}""",
        ))
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertNull(actionCommands.lastApplicationAction)
    }

    @Test
    fun `capabilities report all-channel inventory and writable mixer fields`() {
        val result = parse(router.handle("""{"id":27,"method":"capabilities"}"""))
            .getAsJsonObject("result")
        assertEquals("all_channels", result.get("trackContentFilter").asString)
        assertTrue(result.get("masterTrackObservedSeparately").asBoolean)
        assertTrue(result.get("trackBankPagingSupported").asBoolean)
        assertTrue(result.get("sceneBankPagingSupported").asBoolean)
        assertFalse(result.get("bankPagingChangesProjectContent").asBoolean)
        assertEquals(
            listOf("volumeNormalized", "mixNormalized"),
            result.getAsJsonArray("projectCueWritableFields").map { it.asString },
        )
        assertTrue(result.get("projectGlobalTrackStateClearSupported").asBoolean)
        assertFalse(result.get("arrangerClipEnumerationSupported").asBoolean)
        assertEquals(
            listOf(
                "activated", "volumeNormalized", "volumeRaw", "volumeDisplay",
                "panNormalized", "panRaw", "panDisplay", "muted", "soloed", "armed",
            ),
            result.getAsJsonArray("trackMixerFields").map { it.asString },
        )
        assertEquals(
            listOf("volumeNormalized", "panNormalized", "muted", "soloed", "activated", "armed"),
            result.getAsJsonArray("trackMixerWritableFields").map { it.asString },
        )
        assertEquals(
            listOf("volumeNormalized", "panNormalized", "muted", "soloed", "activated"),
            result.getAsJsonArray("masterMixerWritableFields").map { it.asString },
        )
        assertTrue(result.get("trackColorSnapshotSupported").asBoolean)
        assertTrue(result.get("trackColorWriteSupported").asBoolean)
        assertTrue(result.get("masterColorWriteSupported").asBoolean)
        assertTrue(result.get("launcherClipColorSnapshotSupported").asBoolean)
        assertTrue(result.get("launcherClipColorWriteSupported").asBoolean)
        assertTrue(result.get("sceneColorSnapshotSupported").asBoolean)
        assertTrue(result.get("sceneColorWriteSupported").asBoolean)
        assertTrue(result.get("launcherSlotColorSnapshotSupported").asBoolean)
        assertTrue(result.get("launcherSlotColorWriteSupported").asBoolean)
        assertFalse(result.get("launcherSlotColorWriteSelectionRequired").asBoolean)
        assertEquals(
            listOf("colorRed", "colorGreen", "colorBlue"),
            result.getAsJsonArray("channelColorSnapshotFields").map { it.asString },
        )
        assertEquals(
            listOf("red", "green", "blue"),
            result.getAsJsonArray("channelColorWritableFields").map { it.asString },
        )
        assertTrue(
            result.getAsJsonArray("trackRecordingRoutingSnapshotFields")
                .any { it.asString == "hasAudioInputSelected" },
        )
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "get_project_tracks" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_set_page" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "scene_set_page" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "scene_set_color" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "project_set_cue" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "project_clear_track_states" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "get_groove" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "groove_set" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "scene_create_from_playing_clips" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "launcher_return_all_to_arrangement" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_set_performance_routing" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_set_mixer" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_audition_notes" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_stop_note_audition" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "launcher_release_scene" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "launcher_release_clip" })
        assertTrue(result.get("launcherLaunchReleaseSupported").asBoolean)
        assertFalse(result.get("launcherLaunchReleaseIsForceStop").asBoolean)
        assertTrue(result.get("launcherLaunchReleaseRequiresExactSnapshotIdentity").asBoolean)
        assertTrue(result.get("trackPlayingNotesSnapshotSupported").asBoolean)
        assertTrue(result.get("trackNoteAuditionSupported").asBoolean)
        assertTrue(result.get("trackNoteAuditionUsesBitwigDefaultDuration").asBoolean)
        assertTrue(result.get("trackTimedNoteAuditionSupported").asBoolean)
        assertTrue(result.get("trackTimedNoteAuditionUsesPinnedCursor").asBoolean)
        assertTrue(result.get("trackTimedNoteAuditionStartsAfterCursorIdentityReady").asBoolean)
        assertTrue(result.get("trackTimedNoteAuditionStartsAfterCursorPinnedReady").asBoolean)
        assertTrue(result.get("trackTimedNoteAuditionAutomaticRelease").asBoolean)
        assertEquals(1, result.get("trackTimedNoteAuditionConcurrentSessionMax").asInt)
        assertEquals(0, result.get("trackTimedNoteAuditionReleaseVelocity").asInt)
        assertFalse(result.get("trackNoteAuditionModifiesProjectContent").asBoolean)
        assertEquals(
            listOf("pitch", "velocity"),
            result.getAsJsonArray("trackPlayingNoteSnapshotFields").map { it.asString },
        )
        assertEquals(16, result.getAsJsonObject("limits").get("trackAuditionNoteCountMax").asInt)
        assertEquals(250, result.getAsJsonObject("limits").get("trackAuditionDurationMillisecondsMin").asInt)
        assertEquals(30_000, result.getAsJsonObject("limits")
            .get("trackAuditionDurationMillisecondsMax").asInt)
        assertEquals(3_000, result.getAsJsonObject("limits")
            .get("trackAuditionCursorPreparationTimeoutMilliseconds").asInt)
        assertTrue(result.getAsJsonArray("trackNoteAuditionSessionSnapshotFields")
            .any { it.asString == "releaseDueAtMilliseconds" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_set_color" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_set_group_expanded" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_navigate_ui" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_group_enter" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_group_navigate_parent" })
        assertTrue(result.get("trackGroupHierarchyNavigationSupported").asBoolean)
        assertTrue(result.get("trackGroupHierarchyNavigationObservable").asBoolean)
        assertFalse(result.get("trackGroupHierarchyNavigationModifiesProjectContent").asBoolean)
        assertTrue(result.get("trackGroupHierarchyNavigationRequiresExactChannelIdentity").asBoolean)
        assertEquals(
            listOf("ready", "exists", "channelId", "name", "isGroup"),
            result.getAsJsonArray("trackGroupViewSnapshotFields").map { it.asString },
        )
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "get_master" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "master_set_mixer" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "master_set_color" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "master_device_insert" })
        assertTrue(result.getAsJsonArray("methods").any {
            it.asString == "master_device_manage_remote_control_automation"
        })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "master_device_set_direct_parameter" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "master_device_delete" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "launcher_record_clip" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "launcher_set_clip_color" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "clip_duplicate_launcher_content" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "get_master_recording" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "master_recording_start" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "master_recording_stop" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "tracks_set_mixer" })
        assertTrue(result.get("trackMixerBatchPreflightSupported").asBoolean)
        assertFalse(result.get("trackMixerBatchAtomic").asBoolean)
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_move_batch_plan" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_move_batch" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_copy_batch_plan" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_copy_batch" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_group_plan" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "track_group" })
        assertTrue(result.get("trackBatchMoveSupported").asBoolean)
        assertTrue(result.get("trackBatchMoveUsesSingleOfficialInsertionPointCall").asBoolean)
        assertFalse(result.get("trackBatchMoveAtomicTransactionGuaranteed").asBoolean)
        assertTrue(result.get("trackBatchCopySupported").asBoolean)
        assertTrue(result.get("trackBatchCopyRequiresCompleteInventory").asBoolean)
        assertTrue(result.get("trackBatchCopyUsesSingleOfficialInsertionPointCall").asBoolean)
        assertFalse(result.get("trackBatchCopyOfficialCallReportsSuccess").asBoolean)
        assertFalse(result.get("trackBatchCopyReturnsNewChannelIds").asBoolean)
        assertFalse(result.get("trackBatchCopyGroupDescendantSemanticsDocumented").asBoolean)
        assertFalse(result.get("trackBatchCopyIdempotent").asBoolean)
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "scene_copy_batch_plan" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "scene_copy_batch" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "scene_move_batch_plan" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "scene_move_batch" })
        assertTrue(result.get("sceneBatchCopySupported").asBoolean)
        assertTrue(result.get("sceneBatchMoveSupported").asBoolean)
        assertTrue(result.get("sceneBatchTransferRequiresCompleteInventory").asBoolean)
        assertTrue(result.get("sceneBatchTransferUsesSingleOfficialInsertionPointCall").asBoolean)
        assertFalse(result.get("sceneBatchTransferOfficialCallReportsSuccess").asBoolean)
        assertFalse(result.get("sceneBatchTransferReturnsResultAddresses").asBoolean)
        assertFalse(result.get("sceneBatchTransferVarargOrderGuaranteeDocumented").asBoolean)
        assertFalse(result.get("sceneBatchTransferTransactionalRollbackSupported").asBoolean)
        assertFalse(result.get("trackEmptyGroupInsertionSupported").asBoolean)
        assertTrue(result.get("trackGroupingIntoExistingGroupSupported").asBoolean)
        assertTrue(result.get("trackGroupingPlanSupported").asBoolean)
        assertTrue(result.get("trackGroupingUsesDerivedDirectChildAnchor").asBoolean)
        assertTrue(result.get("trackGroupingRelativeDirectChildPlacementSupported").asBoolean)
        assertTrue(result.get("trackGroupingAlreadySatisfiedNoOpSupported").asBoolean)
        assertFalse(result.get("trackGroupingEmptyGroupSupported").asBoolean)
        assertEquals(
            listOf("start", "end", "before", "after"),
            result.getAsJsonArray("trackGroupingPlacements").map { it.asString },
        )
        assertTrue(result.get("trackTopLevelMoveSupported").asBoolean)
        assertTrue(result.get("trackTopLevelMovePlanSupported").asBoolean)
        assertTrue(result.get("trackTopLevelMoveRelativeAnchorSupported").asBoolean)
        assertTrue(result.get("trackTopLevelMoveAlreadySatisfiedNoOpSupported").asBoolean)
        assertEquals(
            listOf("start", "end", "before", "after"),
            result.getAsJsonArray("trackTopLevelMovePlacements").map { it.asString },
        )
        assertTrue(result.get("launcherAlternativeLaunchSupported").asBoolean)
        assertTrue(result.get("launcherAlternativeReleaseSupported").asBoolean)
        assertTrue(result.get("launcherAlternativeStopSupported").asBoolean)
        assertTrue(result.get("trackLauncherStopSupported").asBoolean)
        assertTrue(result.get("trackLaunchLastClipWithOptionsSupported").asBoolean)
        assertTrue(result.get("launcherClipLaunchExpectedNameGuardSupported").asBoolean)
        assertFalse(result.get("lastLaunchedClipIdentityObservable").asBoolean)
        assertFalse(result.get("lastLaunchedClipExistenceObservable").asBoolean)
        assertFalse(result.get("launcherAlternativeSettingsSemanticsDetailedByApi").asBoolean)
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "launcher_launch_last_track_clip" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "launcher_stop_track" })
        assertEquals(63, result.getAsJsonObject("limits").get("trackBatchMoveMaxSources").asInt)
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "device_move_batch_plan" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "device_move_batch" })
        assertTrue(result.get("topLevelDeviceBatchMoveSupported").asBoolean)
        assertTrue(result.get("topLevelDeviceBatchMoveCompleteInventoryRequired").asBoolean)
        assertTrue(result.get("topLevelDeviceBatchMoveUsesSingleOfficialInsertionPointCall").asBoolean)
        assertFalse(result.get("topLevelDeviceBatchMoveAtomicTransactionGuaranteed").asBoolean)
        assertFalse(result.get("topLevelDeviceBatchMoveVarargOrderGuaranteedByDocumentation").asBoolean)
        assertEquals(
            listOf("start", "end", "before", "after"),
            result.getAsJsonArray("topLevelDeviceBatchMovePlacements").map { it.asString },
        )
        assertEquals(16, result.getAsJsonObject("limits").get("topLevelDeviceBatchMoveMaxSources").asInt)
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "get_vu_history" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "get_send_target_changes" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "get_project_changes" })
        assertTrue(result.get("vuMeterHistorySupported").asBoolean)
        assertTrue(result.get("vuMeterValuesAreScaledNotDecibels").asBoolean)
        assertFalse(result.get("vuMeterDecibelConversionSupported").asBoolean)
        assertTrue(result.get("sendTargetChangeFeedSupported").asBoolean)
        assertFalse(result.get("sendTargetIdentityStableIdSupported").asBoolean)
        assertTrue(result.get("projectChangeFeedSupported").asBoolean)
        assertTrue(result.get("projectChangeFeedBridgeGenerated").asBoolean)
        assertTrue(result.get("projectChangeFeedCoalesced").asBoolean)
        assertFalse(result.get("nativeBitwigProjectRevisionSupported").asBoolean)
        assertTrue(result.getAsJsonArray("projectChangeDomains").any { it.asString == "selected_clips" })
        assertTrue(result.getAsJsonArray("projectChangeDomains").any { it.asString == "playing_notes" })
        assertEquals(120, result.getAsJsonObject("limits").get("vuMeterHistoryCapacity").asInt)
        assertEquals(1_024, result.getAsJsonObject("limits").get("sendTargetChangeCapacity").asInt)
        assertEquals(1_024, result.getAsJsonObject("limits").get("projectChangeCapacity").asInt)
        assertEquals(500, result.getAsJsonObject("limits")
            .get("projectChangeCoalescingIntervalMilliseconds").asLong)
        assertEquals(
            listOf("crossFadeMode", "effectTrackPreFader"),
            result.getAsJsonArray("trackPerformanceRoutingWritableFields").map { it.asString },
        )
        assertEquals(listOf("A", "B", "AB"), result.getAsJsonArray("trackCrossFadeModeValues").map { it.asString })
        assertTrue(result.get("createSceneFromPlayingLauncherClipsSupported").asBoolean)
        assertTrue(result.get("returnAllToArrangementSupported").asBoolean)
        assertTrue(result.get("selectedClipOwnerTrackSnapshotSupported").asBoolean)
        assertEquals(
            listOf("exists", "channelId", "name", "position", "trackType", "canHoldNoteData"),
            result.getAsJsonArray("selectedClipOwnerTrackSnapshotFields").map { it.asString },
        )
        assertTrue(result.get("selectedArrangerClipShowInEditorSupported").asBoolean)
        assertTrue(result.get("selectedArrangerClipDuplicateSupported").asBoolean)
        assertTrue(result.get("selectedArrangerClipPropertyWriteSupported").asBoolean)
        assertEquals(
            listOf(
                "name", "shuffleEnabled", "accentNormalized", "playStartBeats", "playStopBeats",
                "loopEnabled", "loopStartBeats", "loopLengthBeats", "colorRed", "colorGreen", "colorBlue",
            ),
            result.getAsJsonArray("selectedArrangerClipWritableProperties").map { it.asString },
        )
        assertTrue(result.get("selectedArrangerClipNoteObservationSupported").asBoolean)
        assertEquals(512, result.get("selectedArrangerClipNoteObservationStepCapacity").asInt)
        assertEquals(4_096, result.get("selectedArrangerClipNoteObservationNoteCapacity").asInt)
        assertTrue(result.get("selectedArrangerClipNoteLocalEditSupported").asBoolean)
        assertTrue(result.get("selectedArrangerClipTransposeSupported").asBoolean)
        assertTrue(result.get("selectedArrangerClipQuantizeSupported").asBoolean)
        assertTrue(result.get("selectedArrangerClipDuplicateContentSupported").asBoolean)
        assertTrue(result.get("selectedArrangerClipDuplicateContentSupportsAudio").asBoolean)
        assertFalse(result.get("selectedArrangerClipDuplicateContentResultRangeDocumented").asBoolean)
        assertTrue(result.get("selectedArrangerClipGuardedBatchNoteWriteSupported").asBoolean)
        assertEquals(
            listOf("append", "replace_all"),
            result.getAsJsonArray("selectedArrangerClipBatchNoteWriteModes").map { it.asString },
        )
        assertTrue(result.get("selectedArrangerClipAppendRequiresCompleteNoteSnapshot").asBoolean)
        assertTrue(result.get("selectedArrangerClipReplaceAllRequiresClearConfirmation").asBoolean)
        assertTrue(result.get("officialClipSetStepOverwritesExistingNotes").asBoolean)
        assertTrue(result.get("legacySelectedClipNoteWriteSupported").asBoolean)
        assertFalse(result.get("selectedArrangerClipStableIdSupported").asBoolean)
        assertFalse(result.get("selectedArrangerClipNameSnapshotSupported").asBoolean)
        assertFalse(result.get("selectedArrangerClipTimelinePositionSnapshotSupported").asBoolean)
        assertFalse(result.get("selectedArrangerClipDuplicateDestinationDocumented").asBoolean)
        assertTrue(result.get("selectedArrangerClipOperationsRequireLimitedIdentityConfirmation").asBoolean)
        assertTrue(result.get("launcherLaunchOptionsSupported").asBoolean)
        assertTrue(result.get("launcherClipRecordingSupported").asBoolean)
        assertTrue(result.get("launcherClipRecordingRequiresArmedTrack").asBoolean)
        assertTrue(result.get("launcherClipRecordingRequiresEmptySlot").asBoolean)
        assertTrue(result.get("launcherClipRecordingRequiresConfirmation").asBoolean)
        assertTrue(result.get("sceneSelectedInEditorSnapshotSupported").asBoolean)
        assertTrue(result.get("sceneSelectInEditorSupported").asBoolean)
        assertTrue(result.get("sceneShowInEditorSupported").asBoolean)
        assertTrue(result.get("sceneEditorOperationsChangeBitwigUi").asBoolean)
        assertTrue(result.get("launcherSlotSelectSupported").asBoolean)
        assertTrue(result.get("launcherSlotShowInEditorSupported").asBoolean)
        assertTrue(result.get("launcherSlotEditorOperationsChangeBitwigUi").asBoolean)
        assertFalse(result.get("launcherEmptySlotSelectionObservable").asBoolean)
        assertTrue(result.get("launcherAbsoluteSlotCreateSupported").asBoolean)
        assertTrue(result.get("launcherAbsoluteSlotRecordSupported").asBoolean)
        assertTrue(result.get("launcherAbsoluteSlotSelectSupported").asBoolean)
        assertTrue(result.get("launcherAbsoluteSlotSelectUsesTrackSelectSlot").asBoolean)
        assertTrue(result.get("launcherAbsoluteSlotSelectRequiresExistingScene").asBoolean)
        assertTrue(result.get("launcherAbsoluteSlotHelpersUseAtOrAfterSemantics").asBoolean)
        assertTrue(result.get("launcherAbsoluteSlotHelpersMayCreateScene").asBoolean)
        assertFalse(result.get("launcherAbsoluteSlotHelperActualTargetObservableFromCommand").asBoolean)
        assertTrue(result.get("launcherAbsoluteSlotHelperSelectsNewClip").asBoolean)
        assertEquals(4_095, result.getAsJsonObject("limits").get("launcherAbsoluteSlotIndexMax").asInt)
        listOf(
            "scene_select_in_editor", "scene_show_in_editor", "launcher_select_slot",
            "launcher_show_slot_in_editor", "launcher_create_clip_at_or_after",
            "launcher_record_clip_at_or_after", "launcher_select_absolute_slot",
            "launcher_duplicate_clip_unspecified",
            "arranger_clip_show_in_editor", "arranger_clip_duplicate_unspecified",
            "arranger_clip_set_properties", "arranger_clip_edit_notes",
            "arranger_clip_transform", "arranger_clip_duplicate_content", "arranger_clip_write_notes",
            "launcher_clip_write_notes",
        ).forEach { method ->
            assertTrue(result.getAsJsonArray("methods").any { it.asString == method })
        }
        assertTrue(result.get("launcherClipDuplicateContentSupported").asBoolean)
        assertTrue(result.get("launcherClipDuplicateContentSupportsAudio").asBoolean)
        assertTrue(result.get("launcherClipDuplicateContentAffectsWholeClip").asBoolean)
        assertTrue(result.get("launcherClipDuplicateContentResultRequiresRefresh").asBoolean)
        assertTrue(result.get("launcherClipGuardedBatchNoteWriteSupported").asBoolean)
        assertEquals(
            listOf("append", "replace_all"),
            result.getAsJsonArray("launcherClipBatchNoteWriteModes").map { it.asString },
        )
        assertTrue(result.get("launcherClipBatchNoteWriteUsesExactProjectTrackSceneClipGuards").asBoolean)
        assertTrue(result.get("launcherClipBatchNoteWriteUsesFullObservablePropertyFingerprint").asBoolean)
        assertTrue(result.get("launcherClipAppendRequiresCompleteNoteSnapshot").asBoolean)
        assertFalse(result.get("launcherClipAppendCanChangeNoteGrid").asBoolean)
        assertTrue(result.get("launcherClipReplaceAllCanChangeNoteGrid").asBoolean)
        assertTrue(result.get("launcherClipReplaceAllRequiresClearConfirmation").asBoolean)
        assertTrue(result.get("launcherClipDuplicateUnspecifiedSupported").asBoolean)
        assertFalse(result.get("launcherClipDuplicateUnspecifiedDestinationDocumented").asBoolean)
        assertFalse(result.get("launcherClipDuplicateUnspecifiedDestinationObservableFromCommand").asBoolean)
        assertFalse(result.get("launcherHardwareActionBindablesExposed").asBoolean)
        assertTrue(result.get("masterRecordingSupported").asBoolean)
        assertTrue(result.get("masterRecordingRecordsProjectMasterOutput").asBoolean)
        assertFalse(result.get("masterRecordingTransportCoupled").asBoolean)
        assertFalse(result.get("masterRecordingSessionIdSupported").asBoolean)
        assertFalse(result.get("masterRecordingOutputPathAvailable").asBoolean)
        assertFalse(result.get("masterRecordingFormatControlSupported").asBoolean)
        assertFalse(result.get("offlineBounceSupported").asBoolean)
        assertFalse(result.get("stemRecordingSupported").asBoolean)
        assertEquals(
            listOf("ready", "active", "durationMilliseconds"),
            result.getAsJsonArray("masterRecordingSnapshotFields").map { it.asString },
        )
        assertTrue(result.get("clipLaunchLegatoDeprecatedByBitwig").asBoolean)
        assertTrue(result.getAsJsonArray("grooveWritableFields").any { it.asString == "shuffleAmountNormalized" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "transport_record" })
        assertTrue(result.get("transportPositionSecondsSnapshotSupported").asBoolean)
        assertTrue(result.get("transportPunchRangeWriteSupported").asBoolean)
        assertTrue(result.get("transportPunchRangeWriteRequiresBothPositions").asBoolean)
        assertTrue(result.get("transportContinuePlaybackSupported").asBoolean)
        assertTrue(result.get("transportRestartSupported").asBoolean)
        assertTrue(result.get("transportJumpToPlayStartPositionSupported").asBoolean)
        assertTrue(result.get("transportNavigationRecordingProtected").asBoolean)
        assertEquals(
            listOf(
                "expectedPlaying", "expectedRecording", "expectedPositionBeats",
                "expectedPlayStartPositionBeats",
            ),
            result.getAsJsonArray("transportNavigationGuardFields").map { it.asString },
        )
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "transport_continue" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "transport_restart" })
        assertTrue(result.getAsJsonArray("methods").any {
            it.asString == "transport_jump_to_play_start"
        })
        assertTrue(result.getAsJsonArray("transportSnapshotFields").any { it.asString == "positionSeconds" })
        assertTrue(result.getAsJsonArray("transportSnapshotFields").any { it.asString == "playStartPositionSeconds" })
        assertTrue(result.getAsJsonArray("transportBatchWritableFields").any {
            it.asString == "punchInPositionBeats"
        })
        assertTrue(result.getAsJsonArray("transportBatchWritableFields").any {
            it.asString == "punchOutPositionBeats"
        })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "cue_marker_create" })
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "device_set_direct_parameter" })
        assertTrue(result.getAsJsonArray("methods").any {
            it.asString == "device_manage_remote_control_automation"
        })
        assertEquals(
            listOf(
                "parameterIndex", "name", "valueNormalized", "valueRaw", "valueDisplay", "hasAutomation",
                "modulatedValueNormalized", "modulatedValueRaw", "modulatedValueDisplay",
            ),
            result.getAsJsonArray("deviceRemoteControlSnapshotFields").map { it.asString },
        )
        assertEquals(
            listOf("write_gesture", "reset_value", "restore_automation_control", "delete_all_automation"),
            result.getAsJsonArray("remoteControlAutomationOperations").map { it.asString },
        )
        assertEquals(
            listOf("track", "master", "nested"),
            result.getAsJsonArray("remoteControlAutomationTargets").map { it.asString },
        )
        assertTrue(result.get("remoteControlModulatedValueSnapshotSupported").asBoolean)
        assertTrue(result.get("remoteControlAutomationTouchGestureSupported").asBoolean)
        assertTrue(result.get("remoteControlAutomationResetSupported").asBoolean)
        assertTrue(result.get("remoteControlAutomationRestoreControlSupported").asBoolean)
        assertTrue(result.get("remoteControlDeleteAllAutomationSupported").asBoolean)
        assertTrue(result.get("remoteControlAutomationWriteUsesCurrentTransportAndWriteState").asBoolean)
        assertFalse(result.get("structuredAutomationPointEditingSupported").asBoolean)
        assertTrue(result.get("deviceDirectParameterPagingSupported").asBoolean)
        assertTrue(result.get("deviceDirectParameterCatalogStoredWithoutBridgeTruncation").asBoolean)
        assertTrue(result.get("applicationActionCatalogComplete").asBoolean)
        assertTrue(result.get("applicationActionInvokeUiContextDependent").asBoolean)
        assertTrue(result.get("selectedLauncherNoteIncrementalUpdateSupported").asBoolean)
        assertTrue(result.get("selectedLauncherNoteWindowCompletenessReported").asBoolean)
        assertEquals(
            listOf(
                "noteGridStepSizeBeats", "noteGridStepCapacity", "noteGridStartStep",
                "noteGridEndStepExclusive", "canScrollStepsBackwards", "canScrollStepsForwards",
                "noteGridWindowMayExcludeNotes", "playingStep", "observedNoteCount", "notesTruncated",
            ),
            result.getAsJsonArray("selectedLauncherNoteWindowFields").map { it.asString },
        )
        assertTrue(result.get("launcherClipTransformAffectsEntireClip").asBoolean)
        assertEquals(
            listOf("transpose", "quantize"),
            result.getAsJsonArray("launcherClipTransformOperations").map { it.asString },
        )
        assertTrue(result.getAsJsonArray("launcherNoteUpdateFields").any { it.asString == "durationBeats" })
        assertTrue(result.getAsJsonArray("launcherNoteUpdateFields").any { it.asString == "velocityNormalized" })
        assertEquals(
            listOf("chanceEnabled", "occurrenceEnabled", "recurrenceEnabled", "repeatEnabled"),
            result.getAsJsonArray("launcherNoteFeatureEnableFields").map { it.asString },
        )
        assertEquals(
            listOf("id", "name", "valueNormalized", "valueDisplay"),
            result.getAsJsonArray("deviceDirectParameterSnapshotFields").map { it.asString },
        )
        assertTrue(result.get("legacyDevicePresetCatalogSupported").asBoolean)
        assertTrue(result.get("legacyDevicePresetCatalogDeprecatedByBitwig").asBoolean)
        val limits = result.getAsJsonObject("limits")
        assertEquals(512, limits.get("deviceDirectParameterCapacity").asInt)
        assertEquals(64, limits.get("deviceDirectParameterDisplayCapacity").asInt)
        assertEquals(16_384, limits.get("deviceDirectParameterWriteResolution").asInt)
        assertEquals(listOf("layers", "drum_pads"), result.getAsJsonArray("deviceNestedBankKinds").map { it.asString })
        assertEquals(16, limits.get("deviceNestedChannelCapacity").asInt)
        assertEquals(8, limits.get("deviceNestedDeviceCapacity").asInt)
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "device_replace" })
        assertEquals(
            listOf("volumeNormalized", "panNormalized", "muted", "soloed", "activated"),
            result.getAsJsonArray("deviceNestedChannelWritableFields").map { it.asString },
        )
        assertEquals(
            listOf(
                "insert", "replace", "set_enabled", "duplicate", "move", "copy_to_chain",
                "move_to_chain", "delete",
            ),
            result.getAsJsonArray("deviceNestedStructureOperations").map { it.asString },
        )
        assertTrue(result.get("nestedDeviceParameterFocusSupported").asBoolean)
        assertTrue(result.get("nestedDeviceParameterFocusIndependentFromUi").asBoolean)
        assertEquals(
            listOf("track", "master"),
            result.getAsJsonArray("nestedDeviceParameterTargets").map { it.asString },
        )
        assertTrue(result.get("nestedDeviceDirectParameterPagingSupported").asBoolean)
        assertTrue(result.get("nestedDeviceLegacyPresetCatalogSupported").asBoolean)
        assertTrue(result.get("nestedDeviceLegacyPresetCatalogDeprecatedByBitwig").asBoolean)
        assertTrue(result.get("nestedDeviceCrossChainTransferSupported").asBoolean)
        assertTrue(result.get("nestedDeviceCrossChainTransferSameParentOnly").asBoolean)
        assertTrue(result.get("topLevelDeviceCrossChainCopySupported").asBoolean)
        assertTrue(result.get("topLevelDeviceCrossChainMoveSupported").asBoolean)
        assertFalse(result.get("topLevelDeviceStableIdSupported").asBoolean)
        assertTrue(result.get("deviceChainSelectorSupported").asBoolean)
        assertTrue(result.get("nestedDeviceChainSelectorSupported").asBoolean)
        assertTrue(result.get("focusedDeviceSampleAndSlotMetadataSupported").asBoolean)
        assertTrue(result.get("nestedDeviceUiWriteSupported").asBoolean)
        assertTrue(result.get("trackPitchNamesSupported").asBoolean)
        assertTrue(result.getAsJsonArray("methods").any { it.asString == "device_nested_focus_parameters" })
        assertTrue(result.getAsJsonArray("methods").any {
            it.asString == "device_nested_manage_remote_control_automation"
        })
        assertEquals(
            listOf("latch", "touch", "write"),
            result.getAsJsonArray("automationWriteModes").map { it.asString },
        )
        assertTrue(result.get("transportRecordRequiresConfirmation").asBoolean)
        assertTrue(result.get("projectUndoRedoSupported").asBoolean)
        assertFalse(result.get("sceneStableIdSupported").asBoolean)
        assertFalse(result.get("cueMarkerStableIdSupported").asBoolean)
        assertFalse(result.get("trackRoutingEndpointEnumerationSupported").asBoolean)
        assertFalse(result.get("trackRoutingEndpointWriteSupported").asBoolean)
        assertFalse(result.get("trackRoutingWriteSupported").asBoolean)
        assertTrue(result.get("trackPerformanceRoutingWriteSupported").asBoolean)
        assertTrue(result.get("trackGroupExpandedSnapshotSupported").asBoolean)
        assertTrue(result.get("trackGroupExpandedWriteSupported").asBoolean)
        assertTrue(result.get("trackGroupExpandedWriteRequiresGroupTrack").asBoolean)
        assertTrue(result.get("trackEditorSelectionSnapshotSupported").asBoolean)
        assertTrue(result.get("trackMixerSelectionSnapshotSupported").asBoolean)
        assertTrue(result.get("trackUiNavigationSupported").asBoolean)
        assertFalse(result.get("trackVisibilityStateObservable").asBoolean)
        assertEquals(
            listOf("select_editor", "select_mixer", "show_arranger", "show_mixer"),
            result.getAsJsonArray("trackUiNavigationOperations").map { it.asString },
        )
        assertTrue(result.get("masterDeviceChainSupported").asBoolean)
        assertTrue(result.get("masterDeviceParameterFocusSupported").asBoolean)
        assertTrue(result.get("masterDeviceDirectParameterPagingSupported").asBoolean)
        assertTrue(result.get("masterDeviceNestedBankSupported").asBoolean)
        assertTrue(result.get("masterDeviceNestedChannelMixerSupported").asBoolean)
        assertTrue(result.get("masterDeviceNestedStructureSupported").asBoolean)
        assertTrue(result.get("masterLegacyDevicePresetCatalogSupported").asBoolean)
        assertTrue(result.get("masterPopupBrowserSupported").asBoolean)
        assertTrue(result.getAsJsonArray("masterDeviceStructureOperations").any { it.asString == "insert" })
        assertEquals(
            listOf(
                "deviceCount", "deviceCapacity", "devicesTruncated", "devices", "deviceParameterFocus",
                "popupBrowser",
            ),
            result.getAsJsonArray("masterDeviceSnapshotFields").map { it.asString },
        )
        assertEquals(
            listOf("create", "rename", "move", "launch", "delete"),
            result.getAsJsonArray("cueMarkerOperations").map { it.asString },
        )
        assertEquals(256, result.getAsJsonObject("limits").get("cueMarkerCapacity").asInt)
        assertEquals(
            listOf("audio", "instrument", "effect"),
            result.getAsJsonArray("trackCreateTypes").map { it.asString },
        )
        assertTrue(result.get("popupBrowserSupported").asBoolean)
        assertTrue(result.get("popupBrowserChangesBitwigUi").asBoolean)
        assertTrue(result.get("launcherClipPopupBrowserInsertSupported").asBoolean)
        assertTrue(result.get("launcherClipPopupBrowserInsertRequiresEmptySlot").asBoolean)
        assertEquals(listOf("track", "master"), result.getAsJsonArray("popupBrowserTargets").map { it.asString })
        assertEquals(
            listOf("insert_start", "insert_end", "replace", "insert_clip"),
            result.getAsJsonArray("popupBrowserOperations").map { it.asString },
        )
        assertEquals(32, result.getAsJsonObject("limits").get("popupBrowserFilterCapacity").asInt)
        assertEquals(64, result.getAsJsonObject("limits").get("popupBrowserResultCapacity").asInt)
        assertEquals(16, result.getAsJsonObject("limits").get("masterDeviceChainCapacity").asInt)
    }

    @Test
    fun `serializes modern popup browser session and bounded columns`() {
        val browser = parse(router.handle("""{"id":900,"method":"get_project"}"""))
            .getAsJsonObject("result")
            .getAsJsonObject("popupBrowser")
        assertTrue(browser.get("exists").asBoolean)
        assertEquals("Insert Device", browser.get("title").asString)
        assertEquals("insert_start", browser.getAsJsonObject("context").get("operation").asString)
        assertEquals(3, browser.getAsJsonArray("contentTypeNames").size())
        val category = browser.getAsJsonArray("columns")[0].asJsonObject
        assertTrue(category.get("itemsTruncated").asBoolean)
        assertEquals("Any Category", category.getAsJsonObject("wildcard").get("name").asString)
        assertEquals(80, browser.getAsJsonObject("results").get("itemCount").asInt)
    }

    @Test
    fun `opens insert and replacement popup browser contexts`() {
        val closedRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot.copy(popupBrowser = PopupBrowserSnapshot()) },
            projectCommands = projectCommands,
        )
        val insert = parse(closedRouter.handle(
            """{"id":901,"method":"popup_browser_open","params":{"operation":"insert_end","trackIndex":0,"expectedChannelId":"track-piano"}}""",
        ))
        assertTrue(insert.get("ok").asBoolean)
        assertEquals(
            PopupBrowserContextGuard(PopupBrowserOperation.INSERT_END, 0, "track-piano"),
            projectCommands.lastPopupBrowserOpen,
        )
        assertTrue(insert.getAsJsonObject("result").get("changesBitwigUi").asBoolean)

        val replace = parse(closedRouter.handle(
            """{"id":902,"method":"popup_browser_open","params":{"operation":"replace","trackIndex":0,"expectedChannelId":"track-piano","deviceIndex":1,"expectedDeviceName":"Kontakt 8","expectedPresetName":"Grand Piano"}}""",
        ))
        assertTrue(replace.get("ok").asBoolean)
        assertEquals(PopupBrowserOperation.REPLACE, projectCommands.lastPopupBrowserOpen?.operation)
        assertEquals(1, projectCommands.lastPopupBrowserOpen?.deviceIndex)
    }

    @Test
    fun `opens and commits PopupBrowser content into an exactly guarded empty Launcher slot`() {
        val closedRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot.copy(popupBrowser = PopupBrowserSnapshot()) },
            projectCommands = projectCommands,
        )
        val open = parse(closedRouter.handle(
            """{"id":90201,"method":"popup_browser_open","params":{"operation":"insert_clip","trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":0,"expectedSceneName":"Intro","expectedHasContent":false}}""",
        ))
        assertTrue(open.get("ok").asBoolean)
        assertEquals(PopupBrowserOperation.INSERT_CLIP, projectCommands.lastPopupBrowserOpen?.operation)
        assertEquals(0, projectCommands.lastPopupBrowserOpen?.sceneIndex)
        assertEquals("Intro", projectCommands.lastPopupBrowserOpen?.expectedSceneName)
        assertEquals(false, projectCommands.lastPopupBrowserOpen?.expectedHasContent)
        assertEquals(0, open.getAsJsonObject("result").get("sceneIndex").asInt)

        val clipBrowser = projectSnapshot.popupBrowser.copy(
            title = "Insert Clip",
            context = PopupBrowserContextSnapshot(
                operation = "insert_clip",
                trackIndex = 0,
                channelId = "track-piano",
                sceneIndex = 0,
                sceneName = "Intro",
                expectedHasContent = false,
            ),
        )
        val activeRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot.copy(popupBrowser = clipBrowser) },
            projectCommands = projectCommands,
        )
        val serializedContext = parse(activeRouter.handle("""{"id":90202,"method":"get_project"}"""))
            .getAsJsonObject("result")
            .getAsJsonObject("popupBrowser")
            .getAsJsonObject("context")
        assertEquals(0, serializedContext.get("sceneIndex").asInt)
        assertEquals("Intro", serializedContext.get("sceneName").asString)
        assertFalse(serializedContext.get("expectedHasContent").asBoolean)

        val commit = parse(activeRouter.handle(
            """{"id":90203,"method":"popup_browser_commit","params":{"operation":"insert_clip","trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":0,"expectedSceneName":"Intro","expectedHasContent":false,"resultBankIndex":0,"expectedResultName":"Polymer","confirmCommit":true}}""",
        ))
        assertTrue(commit.get("ok").asBoolean)
        assertTrue(commit.getAsJsonObject("result").get("launcherClipRefreshPending").asBoolean)
        assertTrue(commit.getAsJsonObject("result").get("verificationRequired").asBoolean)
    }

    @Test
    fun `rejects unsafe or contradictory Launcher Clip PopupBrowser contexts`() {
        val occupied = parse(router.handle(
            """{"id":90204,"method":"popup_browser_open","params":{"operation":"insert_clip","trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedHasContent":false}}""",
        ))
        val allowsReplacement = parse(router.handle(
            """{"id":90205,"method":"popup_browser_open","params":{"operation":"insert_clip","trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":0,"expectedSceneName":"Intro","expectedHasContent":true}}""",
        ))
        val master = parse(router.handle(
            """{"id":90206,"method":"popup_browser_open","params":{"target":"master","operation":"insert_clip","expectedMasterChannelId":"master-main","sceneIndex":0,"expectedSceneName":"Intro","expectedHasContent":false}}""",
        ))
        val irrelevantSlotGuard = parse(router.handle(
            """{"id":90207,"method":"popup_browser_open","params":{"operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":0,"expectedSceneName":"Intro","expectedHasContent":false}}""",
        ))
        assertEquals("invalid_state", occupied.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", allowsReplacement.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", master.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", irrelevantSlotGuard.getAsJsonObject("error").get("code").asString)
    }

    @Test
    fun `opens and controls PopupBrowser for the independent Master chain`() {
        val closedRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot.copy(popupBrowser = PopupBrowserSnapshot()) },
            projectCommands = projectCommands,
        )
        val open = parse(closedRouter.handle(
            """{"id":9021,"method":"popup_browser_open","params":{"target":"master","operation":"replace","expectedMasterChannelId":"master-main","deviceIndex":1,"expectedDeviceName":"Peak Limiter","expectedPresetName":"Master"}}""",
        ))
        assertTrue(open.get("ok").asBoolean)
        assertEquals(PopupBrowserTarget.MASTER, projectCommands.lastPopupBrowserOpen?.target)
        assertNull(projectCommands.lastPopupBrowserOpen?.trackIndex)
        assertEquals("master", open.getAsJsonObject("result").get("target").asString)

        val masterBrowser = projectSnapshot.popupBrowser.copy(
            context = PopupBrowserContextSnapshot(
                operation = "insert_start",
                trackIndex = null,
                channelId = "master-main",
                target = "master",
            ),
        )
        val activeRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = {
                projectSnapshot.copy(
                    popupBrowser = masterBrowser,
                    master = projectSnapshot.master.copy(popupBrowser = masterBrowser),
                )
            },
            projectCommands = projectCommands,
        )
        val select = parse(activeRouter.handle(
            """{"id":9022,"method":"popup_browser_set_result","params":{"target":"master","operation":"insert_start","expectedMasterChannelId":"master-main","resultBankIndex":1,"expectedResultName":"Phase-4"}}""",
        ))
        val commit = parse(activeRouter.handle(
            """{"id":9023,"method":"popup_browser_commit","params":{"target":"master","operation":"insert_start","expectedMasterChannelId":"master-main","resultBankIndex":0,"expectedResultName":"Polymer","confirmCommit":true}}""",
        ))
        val cancel = parse(activeRouter.handle(
            """{"id":9024,"method":"popup_browser_cancel","params":{"target":"master","operation":"insert_start","expectedMasterChannelId":"master-main"}}""",
        ))
        assertTrue(select.get("ok").asBoolean)
        assertTrue(commit.get("ok").asBoolean)
        assertTrue(cancel.get("ok").asBoolean)
        assertEquals(PopupBrowserTarget.MASTER, projectCommands.lastPopupBrowserCancel?.target)
    }

    @Test
    fun `rejects mixed track and Master PopupBrowser addresses`() {
        val response = parse(router.handle(
            """{"id":9025,"method":"popup_browser_set_result","params":{"target":"master","operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano","expectedMasterChannelId":"master-main","resultBankIndex":0,"expectedResultName":"Polymer"}}""",
        ))
        assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
    }

    @Test
    fun `controls popup browser content filters pages results and audition`() {
        val content = parse(router.handle(
            """{"id":903,"method":"popup_browser_set_content_type","params":{"operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano","contentTypeIndex":1,"expectedContentTypeName":"Presets"}}""",
        ))
        assertTrue(content.get("ok").asBoolean)
        assertEquals(1, projectCommands.lastPopupBrowserContentType?.contentTypeIndex)

        val filter = parse(router.handle(
            """{"id":904,"method":"popup_browser_set_filter","params":{"operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano","column":"category","itemBankIndex":1,"expectedItemName":"Audio FX"}}""",
        ))
        assertTrue(filter.get("ok").asBoolean)
        assertEquals(PopupBrowserColumn.CATEGORY, projectCommands.lastPopupBrowserFilter?.column)

        val wildcard = parse(router.handle(
            """{"id":905,"method":"popup_browser_set_filter","params":{"operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano","column":"category","itemBankIndex":-1,"expectedItemName":"Any Category"}}""",
        ))
        assertTrue(wildcard.get("ok").asBoolean)

        val page = parse(router.handle(
            """{"id":906,"method":"popup_browser_set_page","params":{"operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano","column":"results","startIndex":64}}""",
        ))
        assertTrue(page.get("ok").asBoolean)
        assertEquals(64, projectCommands.lastPopupBrowserPage?.startIndex)

        val result = parse(router.handle(
            """{"id":907,"method":"popup_browser_set_result","params":{"operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano","resultBankIndex":1,"expectedResultName":"Phase-4"}}""",
        ))
        assertTrue(result.get("ok").asBoolean)
        assertEquals("Phase-4", projectCommands.lastPopupBrowserResult?.expectedResultName)

        val audition = parse(router.handle(
            """{"id":908,"method":"popup_browser_set_audition","params":{"operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano","shouldAudition":true}}""",
        ))
        assertTrue(audition.get("ok").asBoolean)
        assertTrue(projectCommands.lastPopupBrowserAudition?.shouldAudition == true)
    }

    @Test
    fun `commits selected result or cancels exact popup browser context`() {
        val commit = parse(router.handle(
            """{"id":909,"method":"popup_browser_commit","params":{"operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano","resultBankIndex":0,"expectedResultName":"Polymer","confirmCommit":true}}""",
        ))
        assertTrue(commit.get("ok").asBoolean)
        assertEquals("Polymer", projectCommands.lastPopupBrowserCommit?.expectedResultName)
        assertTrue(commit.getAsJsonObject("result").get("verificationRequired").asBoolean)

        val cancel = parse(router.handle(
            """{"id":910,"method":"popup_browser_cancel","params":{"operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano"}}""",
        ))
        assertTrue(cancel.get("ok").asBoolean)
        assertEquals(PopupBrowserOperation.INSERT_START, projectCommands.lastPopupBrowserCancel?.operation)
    }

    @Test
    fun `rejects stale malformed and unsafe popup browser actions`() {
        val alreadyOpen = parse(router.handle(
            """{"id":911,"method":"popup_browser_open","params":{"operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano"}}""",
        ))
        val missingReplaceGuard = parse(router.handle(
            """{"id":912,"method":"popup_browser_cancel","params":{"operation":"replace","trackIndex":0,"expectedChannelId":"track-piano"}}""",
        ))
        val staleContext = parse(router.handle(
            """{"id":913,"method":"popup_browser_set_result","params":{"operation":"insert_end","trackIndex":0,"expectedChannelId":"track-piano","resultBankIndex":0,"expectedResultName":"Polymer"}}""",
        ))
        val staleItem = parse(router.handle(
            """{"id":914,"method":"popup_browser_set_filter","params":{"operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano","column":"category","itemBankIndex":1,"expectedItemName":"Instrument"}}""",
        ))
        val unselected = parse(router.handle(
            """{"id":915,"method":"popup_browser_commit","params":{"operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano","resultBankIndex":1,"expectedResultName":"Phase-4","confirmCommit":true}}""",
        ))
        val unconfirmed = parse(router.handle(
            """{"id":916,"method":"popup_browser_commit","params":{"operation":"insert_start","trackIndex":0,"expectedChannelId":"track-piano","resultBankIndex":0,"expectedResultName":"Polymer","confirmCommit":false}}""",
        ))
        assertEquals("invalid_state", alreadyOpen.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", missingReplaceGuard.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleContext.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleItem.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", unselected.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
    }

    @Test
    fun `executes available undo and rejects unavailable redo`() {
        val undo = parse(router.handle("""{"id":28,"method":"project_undo"}"""))
        val redo = parse(router.handle("""{"id":29,"method":"project_redo"}"""))
        assertTrue(undo.get("ok").asBoolean)
        assertEquals(1, projectCommands.undoCount)
        assertFalse(redo.get("ok").asBoolean)
        assertEquals("invalid_state", redo.getAsJsonObject("error").get("code").asString)
        assertEquals(0, projectCommands.redoCount)
    }

    @Test
    fun `executes redo when project snapshot allows it`() {
        val redoRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { projectSnapshot.copy(canRedo = true) },
            projectCommands = projectCommands,
        )
        val response = parse(redoRouter.handle("""{"id":30,"method":"project_redo"}"""))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(1, projectCommands.redoCount)
    }

    @Test
    fun `creates and safely renames tracks`() {
        val create = parse(router.handle(
            """{"id":31,"method":"track_create","params":{"type":"instrument","position":-1}}""",
        ))
        assertTrue(create.get("ok").asBoolean)
        assertEquals(TrackCreateRequest(TrackCreationType.INSTRUMENT, -1), projectCommands.lastTrackCreate)
        assertTrue(create.getAsJsonObject("result").get("inventoryRefreshPending").asBoolean)

        val rename = parse(router.handle(
            """{"id":32,"method":"track_rename","params":{"trackIndex":0,"expectedChannelId":"track-piano","name":"Grand Piano"}}""",
        ))
        assertTrue(rename.get("ok").asBoolean)
        assertEquals(TrackRenameRequest(0, "track-piano", "Grand Piano"), projectCommands.lastTrackRename)
        assertEquals("track-piano", rename.getAsJsonObject("result").get("channelId").asString)
    }

    @Test
    fun `rejects invalid track creation and stale rename identity`() {
        val type = parse(router.handle(
            """{"id":33,"method":"track_create","params":{"type":"group"}}""",
        ))
        val position = parse(router.handle(
            """{"id":34,"method":"track_create","params":{"type":"audio","position":-2}}""",
        ))
        val stale = parse(router.handle(
            """{"id":35,"method":"track_rename","params":{"trackIndex":0,"expectedChannelId":"old","name":"Wrong"}}""",
        ))
        assertEquals("invalid_params", type.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", position.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastTrackCreate)
        assertNull(projectCommands.lastTrackRename)
    }

    @Test
    fun `duplicates and moves tracks with stable source and destination guards`() {
        val duplicate = parse(router.handle(
            """{"id":63,"method":"track_duplicate","params":{"trackIndex":0,"expectedChannelId":"track-piano"}}""",
        ))
        val move = parse(router.handle(
            """{"id":64,"method":"track_move","params":{"sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","destinationTrackIndex":1,"expectedDestinationChannelId":"track-drums","placement":"after"}}""",
        ))
        assertTrue(duplicate.get("ok").asBoolean)
        assertTrue(move.get("ok").asBoolean)
        assertEquals(TrackAddressRequest(0, "track-piano"), projectCommands.lastTrackDuplicate)
        assertEquals(
            TrackMoveRequest(0, "track-piano", 1, "track-drums", TrackMovePlacement.AFTER),
            projectCommands.lastTrackMove,
        )
        assertTrue(move.getAsJsonObject("result").get("inventoryRefreshPending").asBoolean)
    }

    @Test
    fun `plans and submits one guarded official batch track move`() {
        val snapshot = completeTrackHierarchySnapshot()
        val commands = RecordingProjectCommands()
        val batchRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { snapshot },
            projectCommands = commands,
        )
        val guardedMove =
            """"expectedProjectName":"Writing Session","expectedTotalTrackCount":4,"expectedTrackOrder":["group-band","track-bass","track-drums","track-piano"],"sources":[{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null}],"destination":{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"},"placement":"before""""

        val plan = parse(batchRouter.handle(
            """{"id":301,"method":"track_move_batch_plan","params":{$guardedMove}}""",
        ))
        assertTrue(plan.get("ok").asBoolean)
        val planResult = plan.getAsJsonObject("result")
        assertTrue(planResult.get("wouldChangeGroupMembership").asBoolean)
        assertTrue(planResult.get("sourceOrderPreserved").asBoolean)
        assertTrue(planResult.get("officialSingleInsertionPointCall").asBoolean)
        assertFalse(planResult.get("transactionalRollbackSupported").asBoolean)
        assertFalse(planResult.get("emptyGroupInsertionSupported").asBoolean)
        assertNull(commands.lastTrackBatchMove)

        val moved = parse(batchRouter.handle(
            """{"id":302,"method":"track_move_batch","params":{$guardedMove,"confirmMove":true}}""",
        ))
        assertTrue(moved.get("ok").asBoolean)
        assertEquals(
            TrackBatchMoveRequest(
                sources = listOf(TrackAddressRequest(3, "track-piano")),
                destination = TrackAddressRequest(1, "track-bass"),
                placement = TrackMovePlacement.BEFORE,
            ),
            commands.lastTrackBatchMove,
        )
        val result = moved.getAsJsonObject("result")
        assertTrue(result.get("inventoryRefreshPending").asBoolean)
        assertTrue(result.get("verificationRequired").asBoolean)
        assertEquals("group-band", result.getAsJsonArray("membershipChanges")[0]
            .asJsonObject.get("toParentChannelId").asString)
    }

    @Test
    fun `rejects stale or incomplete track batch move preflight`() {
        val snapshot = completeTrackHierarchySnapshot()
        val commands = RecordingProjectCommands()
        fun batchRouter(project: ProjectSnapshot) = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { project },
            projectCommands = commands,
        )
        val staleOrder = parse(batchRouter(snapshot).handle(
            """{"id":303,"method":"track_move_batch","params":{"expectedProjectName":"Writing Session","expectedTotalTrackCount":4,"expectedTrackOrder":["group-band","track-drums","track-bass","track-piano"],"sources":[{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null}],"destination":{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"},"placement":"before","confirmMove":true}}""",
        ))
        val staleParent = parse(batchRouter(snapshot).handle(
            """{"id":304,"method":"track_move_batch_plan","params":{"expectedProjectName":"Writing Session","expectedTotalTrackCount":4,"expectedTrackOrder":["group-band","track-bass","track-drums","track-piano"],"sources":[{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":"group-band"}],"destination":{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"},"placement":"before"}}""",
        ))
        val truncated = parse(batchRouter(snapshot.copy(tracksTruncated = true)).handle(
            """{"id":305,"method":"track_move_batch_plan","params":{"expectedProjectName":"Writing Session","expectedTotalTrackCount":4,"expectedTrackOrder":["group-band","track-bass","track-drums","track-piano"],"sources":[{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null}],"destination":{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"},"placement":"before"}}""",
        ))
        assertEquals("invalid_state", staleOrder.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleParent.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", truncated.getAsJsonObject("error").get("code").asString)
        assertNull(commands.lastTrackBatchMove)
    }

    @Test
    fun `rejects unsafe track batch source relationships and missing confirmation`() {
        val snapshot = completeTrackHierarchySnapshot()
        val commands = RecordingProjectCommands()
        val batchRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { snapshot },
            projectCommands = commands,
        )
        val common =
            """"expectedProjectName":"Writing Session","expectedTotalTrackCount":4,"expectedTrackOrder":["group-band","track-bass","track-drums","track-piano"]"""
        val unsorted = parse(batchRouter.handle(
            """{"id":306,"method":"track_move_batch_plan","params":{$common,"sources":[{"trackIndex":2,"expectedChannelId":"track-drums","expectedTrackName":"Drums","expectedParentChannelId":"group-band"},{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"}],"destination":{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null},"placement":"before"}}""",
        ))
        val ancestorSource = parse(batchRouter.handle(
            """{"id":307,"method":"track_move_batch_plan","params":{$common,"sources":[{"trackIndex":0,"expectedChannelId":"group-band","expectedTrackName":"Band","expectedParentChannelId":null},{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"}],"destination":{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null},"placement":"before"}}""",
        ))
        val descendantDestination = parse(batchRouter.handle(
            """{"id":308,"method":"track_move_batch_plan","params":{$common,"sources":[{"trackIndex":0,"expectedChannelId":"group-band","expectedTrackName":"Band","expectedParentChannelId":null}],"destination":{"trackIndex":2,"expectedChannelId":"track-drums","expectedTrackName":"Drums","expectedParentChannelId":"group-band"},"placement":"after"}}""",
        ))
        val unconfirmed = parse(batchRouter.handle(
            """{"id":309,"method":"track_move_batch","params":{$common,"sources":[{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null}],"destination":{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"},"placement":"before","confirmMove":false}}""",
        ))
        listOf(unsorted, ancestorSource, descendantDestination, unconfirmed).forEach { response ->
            assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        }
        assertNull(commands.lastTrackBatchMove)
    }

    @Test
    fun `plans and submits one guarded official batch track copy`() {
        val snapshot = completeTrackHierarchySnapshot()
        val commands = RecordingProjectCommands()
        val batchRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { snapshot },
            projectCommands = commands,
        )
        val guardedCopy =
            """"expectedProjectName":"Writing Session","expectedTotalTrackCount":4,"expectedTrackOrder":["group-band","track-bass","track-drums","track-piano"],"sources":[{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"},{"trackIndex":2,"expectedChannelId":"track-drums","expectedTrackName":"Drums","expectedParentChannelId":"group-band"}],"destination":{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null},"placement":"before""""

        val plan = parse(batchRouter.handle(
            """{"id":3091,"method":"track_copy_batch_plan","params":{$guardedCopy}}""",
        ))
        assertTrue(plan.get("ok").asBoolean)
        val planResult = plan.getAsJsonObject("result")
        assertFalse(planResult.get("copySubmitted").asBoolean)
        assertTrue(planResult.get("officialSingleInsertionPointCall").asBoolean)
        assertFalse(planResult.get("officialCallReportsSuccess").asBoolean)
        assertTrue(planResult.get("officialCallMayNoOp").asBoolean)
        assertFalse(planResult.get("newChannelIdsReturned").asBoolean)
        assertTrue(planResult.get("copyIsCumulative").asBoolean)
        assertEquals(0, planResult.getAsJsonArray("sourceGroupChannelIds").size())
        assertFalse(planResult.has("membershipChanges"))
        assertNull(commands.lastTrackBatchCopy)

        val copied = parse(batchRouter.handle(
            """{"id":3092,"method":"track_copy_batch","params":{$guardedCopy,"confirmCopy":true}}""",
        ))
        assertTrue(copied.get("ok").asBoolean)
        assertEquals(
            TrackBatchCopyRequest(
                sources = listOf(
                    TrackAddressRequest(1, "track-bass"),
                    TrackAddressRequest(2, "track-drums"),
                ),
                destination = TrackAddressRequest(3, "track-piano"),
                placement = TrackMovePlacement.BEFORE,
            ),
            commands.lastTrackBatchCopy,
        )
        val result = copied.getAsJsonObject("result")
        assertTrue(result.get("copySubmitted").asBoolean)
        assertTrue(result.get("inventoryRefreshPending").asBoolean)
        assertTrue(result.get("verificationRequired").asBoolean)
    }

    @Test
    fun `rejects unconfirmed stale and unsafe track batch copy`() {
        val snapshot = completeTrackHierarchySnapshot()
        val commands = RecordingProjectCommands()
        val batchRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { snapshot },
            projectCommands = commands,
        )
        val common =
            """"expectedProjectName":"Writing Session","expectedTotalTrackCount":4,"expectedTrackOrder":["group-band","track-bass","track-drums","track-piano"]"""
        val unconfirmed = parse(batchRouter.handle(
            """{"id":3093,"method":"track_copy_batch","params":{$common,"sources":[{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"}],"destination":{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null},"placement":"before","confirmCopy":false}}""",
        ))
        val sourceDestination = parse(batchRouter.handle(
            """{"id":3094,"method":"track_copy_batch_plan","params":{$common,"sources":[{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"}],"destination":{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"},"placement":"after"}}""",
        ))
        val staleOrder = parse(batchRouter.handle(
            """{"id":3095,"method":"track_copy_batch_plan","params":{"expectedProjectName":"Writing Session","expectedTotalTrackCount":4,"expectedTrackOrder":["group-band","track-drums","track-bass","track-piano"],"sources":[{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"}],"destination":{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null},"placement":"before"}}""",
        ))
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", sourceDestination.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleOrder.getAsJsonObject("error").get("code").asString)
        assertNull(commands.lastTrackBatchCopy)
    }

    @Test
    fun `plans executes and no-ops guarded grouping into an existing group`() {
        val snapshot = completeTrackHierarchySnapshot()
        val commands = RecordingProjectCommands()
        val groupingRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { snapshot },
            projectCommands = commands,
        )
        val common =
            """"expectedProjectName":"Writing Session","expectedTotalTrackCount":4,"expectedTrackOrder":["group-band","track-bass","track-drums","track-piano"],"targetGroup":{"trackIndex":0,"expectedChannelId":"group-band","expectedTrackName":"Band","expectedParentChannelId":null},"groupPlacement":"end""""
        val movePiano =
            """$common,"sources":[{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"},{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null}]"""

        val plan = parse(groupingRouter.handle(
            """{"id":310,"method":"track_group_plan","params":{$movePiano}}""",
        ))
        assertTrue(plan.get("ok").asBoolean)
        val planResult = plan.getAsJsonObject("result")
        assertEquals("group-band", planResult.getAsJsonObject("targetGroup").get("channelId").asString)
        assertEquals("track-drums", planResult.getAsJsonObject("derivedAnchor").get("channelId").asString)
        assertEquals("after", planResult.getAsJsonObject("derivedAnchor").get("placement").asString)
        assertEquals("end", planResult.get("groupPlacement").asString)
        assertTrue(planResult.get("wouldMove").asBoolean)
        assertFalse(planResult.get("alreadySatisfied").asBoolean)
        assertNull(commands.lastTrackBatchMove)

        val startPlan = parse(groupingRouter.handle(
            """{"id":3101,"method":"track_group_plan","params":{${common.replace(
                "\"groupPlacement\":\"end\"",
                "\"groupPlacement\":\"start\"",
            )},"sources":[{"trackIndex":2,"expectedChannelId":"track-drums","expectedTrackName":"Drums","expectedParentChannelId":"group-band"}]}}""",
        ))
        assertTrue(startPlan.get("ok").asBoolean)
        assertEquals(
            "track-bass",
            startPlan.getAsJsonObject("result").getAsJsonObject("derivedAnchor").get("channelId").asString,
        )
        assertEquals(
            "before",
            startPlan.getAsJsonObject("result").getAsJsonObject("derivedAnchor").get("placement").asString,
        )

        val relativePlan = parse(groupingRouter.handle(
            """{"id":3102,"method":"track_group_plan","params":{${common.replace(
                "\"groupPlacement\":\"end\"",
                "\"groupPlacement\":\"before\"",
            )},"sources":[{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null}],"targetChild":{"trackIndex":2,"expectedChannelId":"track-drums","expectedTrackName":"Drums","expectedParentChannelId":"group-band"}}}""",
        ))
        assertTrue(relativePlan.get("ok").asBoolean)
        assertEquals(
            "track-drums",
            relativePlan.getAsJsonObject("result").getAsJsonObject("derivedAnchor").get("channelId").asString,
        )
        assertEquals(
            "before",
            relativePlan.getAsJsonObject("result").getAsJsonObject("derivedAnchor").get("placement").asString,
        )

        val relativeMoved = parse(groupingRouter.handle(
            """{"id":3103,"method":"track_group","params":{${common.replace(
                "\"groupPlacement\":\"end\"",
                "\"groupPlacement\":\"before\"",
            )},"sources":[{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null}],"targetChild":{"trackIndex":2,"expectedChannelId":"track-drums","expectedTrackName":"Drums","expectedParentChannelId":"group-band"},"confirmMove":true}}""",
        ))
        assertTrue(relativeMoved.get("ok").asBoolean)
        assertEquals(
            TrackBatchMoveRequest(
                listOf(TrackAddressRequest(3, "track-piano")),
                TrackAddressRequest(2, "track-drums"),
                TrackMovePlacement.BEFORE,
            ),
            commands.lastTrackBatchMove,
        )
        commands.lastTrackBatchMove = null

        val moved = parse(groupingRouter.handle(
            """{"id":311,"method":"track_group","params":{$movePiano,"confirmMove":true}}""",
        ))
        assertTrue(moved.get("ok").asBoolean)
        assertEquals(
            TrackBatchMoveRequest(
                listOf(
                    TrackAddressRequest(1, "track-bass"),
                    TrackAddressRequest(3, "track-piano"),
                ),
                TrackAddressRequest(2, "track-drums"),
                TrackMovePlacement.AFTER,
            ),
            commands.lastTrackBatchMove,
        )
        assertTrue(moved.getAsJsonObject("result").get("movementSubmitted").asBoolean)

        commands.lastTrackBatchMove = null
        val alreadyAtEnd = parse(groupingRouter.handle(
            """{"id":312,"method":"track_group","params":{$common,"sources":[{"trackIndex":2,"expectedChannelId":"track-drums","expectedTrackName":"Drums","expectedParentChannelId":"group-band"}],"confirmMove":true}}""",
        ))
        assertTrue(alreadyAtEnd.get("ok").asBoolean)
        val noOpResult = alreadyAtEnd.getAsJsonObject("result")
        assertTrue(noOpResult.get("alreadySatisfied").asBoolean)
        assertFalse(noOpResult.get("wouldMove").asBoolean)
        assertFalse(noOpResult.get("movementSubmitted").asBoolean)
        assertFalse(noOpResult.get("inventoryRefreshPending").asBoolean)
        assertTrue(noOpResult.get("derivedAnchor").isJsonNull)
        assertNull(commands.lastTrackBatchMove)

        val guardsForRelativeNoOp =
            """${common.replace("\"groupPlacement\":\"end\"", "\"groupPlacement\":\"before\"")},"sources":[{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"}],"targetChild":{"trackIndex":2,"expectedChannelId":"track-drums","expectedTrackName":"Drums","expectedParentChannelId":"group-band"}"""
        val alreadyBefore = parse(groupingRouter.handle(
            """{"id":3121,"method":"track_group","params":{$guardsForRelativeNoOp,"confirmMove":true}}""",
        ))
        assertTrue(alreadyBefore.get("ok").asBoolean)
        val relativeNoOpResult = alreadyBefore.getAsJsonObject("result")
        assertTrue(relativeNoOpResult.get("alreadySatisfied").asBoolean)
        assertFalse(relativeNoOpResult.get("movementSubmitted").asBoolean)
        assertEquals(
            "track-drums",
            relativeNoOpResult.getAsJsonObject("derivedAnchor").get("channelId").asString,
        )
        assertNull(commands.lastTrackBatchMove)
    }

    @Test
    fun `rejects unsafe stale empty and unconfirmed track grouping`() {
        val snapshot = completeTrackHierarchySnapshot()
        val commands = RecordingProjectCommands()
        fun groupingRouter(project: ProjectSnapshot) = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { project },
            projectCommands = commands,
        )
        val guards =
            """"expectedProjectName":"Writing Session","expectedTotalTrackCount":4,"expectedTrackOrder":["group-band","track-bass","track-drums","track-piano"]"""
        val piano =
            """{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null}"""
        val group =
            """{"trackIndex":0,"expectedChannelId":"group-band","expectedTrackName":"Band","expectedParentChannelId":null}"""
        val staleGroup = parse(groupingRouter(snapshot).handle(
            """{"id":313,"method":"track_group_plan","params":{$guards,"sources":[$piano],"targetGroup":{"trackIndex":0,"expectedChannelId":"group-band","expectedTrackName":"Old Band","expectedParentChannelId":null},"groupPlacement":"start"}}""",
        ))
        val nonGroup = parse(groupingRouter(snapshot).handle(
            """{"id":314,"method":"track_group_plan","params":{$guards,"sources":[$piano],"targetGroup":{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"},"groupPlacement":"start"}}""",
        ))
        val selfTarget = parse(groupingRouter(snapshot).handle(
            """{"id":315,"method":"track_group_plan","params":{$guards,"sources":[$group],"targetGroup":$group,"groupPlacement":"start"}}""",
        ))
        val unconfirmed = parse(groupingRouter(snapshot).handle(
            """{"id":316,"method":"track_group","params":{$guards,"sources":[$piano],"targetGroup":$group,"groupPlacement":"end","confirmMove":false}}""",
        ))
        val unexpected = parse(groupingRouter(snapshot).handle(
            """{"id":317,"method":"track_group_plan","params":{$guards,"sources":[$piano],"targetGroup":$group,"groupPlacement":"end","force":true}}""",
        ))
        val emptyGroupSnapshot = snapshot.copy(
            tracks = snapshot.tracks.map { track ->
                if (track.parentChannelId == "group-band") track.copy(parentChannelId = null, parentName = null)
                else track
            },
        )
        val emptyGroup = parse(groupingRouter(emptyGroupSnapshot).handle(
            """{"id":318,"method":"track_group_plan","params":{$guards,"sources":[$piano],"targetGroup":$group,"groupPlacement":"end"}}""",
        ))
        val nestedGroupSnapshot = snapshot.copy(
            tracks = snapshot.tracks.map { track ->
                if (track.channelId == "track-drums") {
                    track.copy(name = "Drums Group", isGroup = true, isGroupExpanded = true)
                } else {
                    track
                }
            },
        )
        val ancestorSource = parse(groupingRouter(nestedGroupSnapshot).handle(
            """{"id":319,"method":"track_group_plan","params":{$guards,"sources":[$group],"targetGroup":{"trackIndex":2,"expectedChannelId":"track-drums","expectedTrackName":"Drums Group","expectedParentChannelId":"group-band"},"groupPlacement":"end"}}""",
        ))
        val noSafeAnchor = parse(groupingRouter(snapshot).handle(
            """{"id":320,"method":"track_group_plan","params":{$guards,"sources":[{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"},{"trackIndex":2,"expectedChannelId":"track-drums","expectedTrackName":"Drums","expectedParentChannelId":"group-band"},$piano],"targetGroup":$group,"groupPlacement":"end"}}""",
        ))
        val missingTargetChild = parse(groupingRouter(snapshot).handle(
            """{"id":321,"method":"track_group_plan","params":{$guards,"sources":[$piano],"targetGroup":$group,"groupPlacement":"before"}}""",
        ))
        val unexpectedTargetChild = parse(groupingRouter(snapshot).handle(
            """{"id":322,"method":"track_group_plan","params":{$guards,"sources":[$piano],"targetGroup":$group,"targetChild":{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"},"groupPlacement":"start"}}""",
        ))
        val nonDirectTargetChild = parse(groupingRouter(snapshot).handle(
            """{"id":323,"method":"track_group_plan","params":{$guards,"sources":[{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"}],"targetGroup":$group,"targetChild":$piano,"groupPlacement":"before"}}""",
        ))
        val sourceTargetChild = parse(groupingRouter(snapshot).handle(
            """{"id":324,"method":"track_group_plan","params":{$guards,"sources":[{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"}],"targetGroup":$group,"targetChild":{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"},"groupPlacement":"after"}}""",
        ))
        assertEquals("invalid_state", staleGroup.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", nonGroup.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", selfTarget.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unexpected.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", emptyGroup.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", ancestorSource.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", noSafeAnchor.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", missingTargetChild.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unexpectedTargetChild.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", nonDirectTargetChild.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", sourceTargetChild.getAsJsonObject("error").get("code").asString)
        assertNull(commands.lastTrackBatchMove)
    }

    @Test
    fun `plans executes and no-ops guarded moves from groups to top level`() {
        val snapshot = completeTrackHierarchySnapshot()
        val commands = RecordingProjectCommands()
        val topLevelRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { snapshot },
            projectCommands = commands,
        )
        val inventory =
            """"expectedProjectName":"Writing Session","expectedTotalTrackCount":4,"expectedTrackOrder":["group-band","track-bass","track-drums","track-piano"]"""
        val bass =
            """{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"}"""
        val piano =
            """{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null}"""

        val plan = parse(topLevelRouter.handle(
            """{"id":325,"method":"track_move_top_level_plan","params":{$inventory,"sources":[$bass],"topLevelPlacement":"end"}}""",
        ))
        assertTrue(plan.get("ok").asBoolean)
        val planResult = plan.getAsJsonObject("result")
        assertEquals("end", planResult.get("topLevelPlacement").asString)
        assertTrue(planResult.get("wouldMove").asBoolean)
        assertEquals(
            "track-piano",
            planResult.getAsJsonObject("derivedAnchor").get("channelId").asString,
        )
        assertEquals("after", planResult.getAsJsonObject("derivedAnchor").get("placement").asString)
        assertTrue(planResult.get("targetParentChannelId").isJsonNull)
        assertNull(commands.lastTrackBatchMove)

        val relative = parse(topLevelRouter.handle(
            """{"id":326,"method":"track_move_top_level","params":{$inventory,"sources":[$bass],"topLevelPlacement":"before","targetTrack":$piano,"confirmMove":true}}""",
        ))
        assertTrue(relative.get("ok").asBoolean)
        assertEquals(
            TrackBatchMoveRequest(
                listOf(TrackAddressRequest(1, "track-bass")),
                TrackAddressRequest(3, "track-piano"),
                TrackMovePlacement.BEFORE,
            ),
            commands.lastTrackBatchMove,
        )
        assertTrue(relative.getAsJsonObject("result").get("movementSubmitted").asBoolean)

        commands.lastTrackBatchMove = null
        val noOp = parse(topLevelRouter.handle(
            """{"id":327,"method":"track_move_top_level","params":{$inventory,"sources":[$piano],"topLevelPlacement":"end","confirmMove":true}}""",
        ))
        assertTrue(noOp.get("ok").asBoolean)
        val noOpResult = noOp.getAsJsonObject("result")
        assertTrue(noOpResult.get("alreadySatisfied").asBoolean)
        assertFalse(noOpResult.get("movementSubmitted").asBoolean)
        assertFalse(noOpResult.get("inventoryRefreshPending").asBoolean)
        assertTrue(noOpResult.get("derivedAnchor").isJsonNull)
        assertNull(commands.lastTrackBatchMove)
    }

    @Test
    fun `rejects unsafe stale and unconfirmed top-level track moves`() {
        val snapshot = completeTrackHierarchySnapshot()
        val commands = RecordingProjectCommands()
        val topLevelRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { snapshot },
            projectCommands = commands,
        )
        val inventory =
            """"expectedProjectName":"Writing Session","expectedTotalTrackCount":4,"expectedTrackOrder":["group-band","track-bass","track-drums","track-piano"]"""
        val bass =
            """{"trackIndex":1,"expectedChannelId":"track-bass","expectedTrackName":"Bass","expectedParentChannelId":"group-band"}"""
        val drums =
            """{"trackIndex":2,"expectedChannelId":"track-drums","expectedTrackName":"Drums","expectedParentChannelId":"group-band"}"""
        val piano =
            """{"trackIndex":3,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedParentChannelId":null}"""
        val group =
            """{"trackIndex":0,"expectedChannelId":"group-band","expectedTrackName":"Band","expectedParentChannelId":null}"""

        val missingTarget = parse(topLevelRouter.handle(
            """{"id":328,"method":"track_move_top_level_plan","params":{$inventory,"sources":[$bass],"topLevelPlacement":"before"}}""",
        ))
        val nestedTarget = parse(topLevelRouter.handle(
            """{"id":329,"method":"track_move_top_level_plan","params":{$inventory,"sources":[$bass],"topLevelPlacement":"before","targetTrack":$drums}}""",
        ))
        val sourceTarget = parse(topLevelRouter.handle(
            """{"id":330,"method":"track_move_top_level_plan","params":{$inventory,"sources":[$piano],"topLevelPlacement":"after","targetTrack":$piano}}""",
        ))
        val unexpectedTarget = parse(topLevelRouter.handle(
            """{"id":331,"method":"track_move_top_level_plan","params":{$inventory,"sources":[$bass],"topLevelPlacement":"start","targetTrack":$piano}}""",
        ))
        val ancestorPair = parse(topLevelRouter.handle(
            """{"id":332,"method":"track_move_top_level_plan","params":{$inventory,"sources":[$group,$bass],"topLevelPlacement":"end"}}""",
        ))
        val unconfirmed = parse(topLevelRouter.handle(
            """{"id":333,"method":"track_move_top_level","params":{$inventory,"sources":[$bass],"topLevelPlacement":"end","confirmMove":false}}""",
        ))
        val unexpected = parse(topLevelRouter.handle(
            """{"id":334,"method":"track_move_top_level_plan","params":{$inventory,"sources":[$bass],"topLevelPlacement":"end","force":true}}""",
        ))

        assertEquals("invalid_params", missingTarget.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", nestedTarget.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", sourceTarget.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unexpectedTarget.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", ancestorPair.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unexpected.getAsJsonObject("error").get("code").asString)
        assertNull(commands.lastTrackBatchMove)
    }

    @Test
    fun `deletes track only with channel name and explicit confirmation guards`() {
        val denied = parse(router.handle(
            """{"id":65,"method":"track_delete","params":{"trackIndex":0,"expectedChannelId":"track-piano","expectedTrackName":"Piano","confirmDelete":false}}""",
        ))
        val staleName = parse(router.handle(
            """{"id":66,"method":"track_delete","params":{"trackIndex":0,"expectedChannelId":"track-piano","expectedTrackName":"Old Piano","confirmDelete":true}}""",
        ))
        assertEquals("invalid_params", denied.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleName.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastTrackDelete)

        val accepted = parse(router.handle(
            """{"id":67,"method":"track_delete","params":{"trackIndex":0,"expectedChannelId":"track-piano","expectedTrackName":"Piano","confirmDelete":true}}""",
        ))
        assertTrue(accepted.get("ok").asBoolean)
        assertEquals(TrackAddressRequest(0, "track-piano"), projectCommands.lastTrackDelete)
        assertEquals("track-piano", accepted.getAsJsonObject("result").get("deletedChannelId").asString)
    }

    @Test
    fun `rejects same-track moves and stale destination identity`() {
        val same = parse(router.handle(
            """{"id":68,"method":"track_move","params":{"sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","destinationTrackIndex":0,"expectedDestinationChannelId":"track-piano","placement":"before"}}""",
        ))
        val stale = parse(router.handle(
            """{"id":69,"method":"track_move","params":{"sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","destinationTrackIndex":1,"expectedDestinationChannelId":"old-drums","placement":"before"}}""",
        ))
        assertEquals("invalid_params", same.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastTrackMove)
    }

    @Test
    fun `selects and shows exactly guarded Scenes and Launcher slots in editors`() {
        val selectScene = parse(router.handle(
            """{"id":8071,"method":"scene_select_in_editor","params":{"sceneIndex":0,"expectedName":"Intro"}}""",
        ))
        val showScene = parse(router.handle(
            """{"id":8072,"method":"scene_show_in_editor","params":{"sceneIndex":2,"expectedName":"Chorus"}}""",
        ))
        val selectEmptySlot = parse(router.handle(
            """{"id":8073,"method":"launcher_select_slot","params":{"trackIndex":1,"expectedChannelId":"track-drums","sceneIndex":0,"expectedSceneName":"Intro","expectedHasContent":false}}""",
        ))
        val showClip = parse(router.handle(
            """{"id":8074,"method":"launcher_show_slot_in_editor","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedHasContent":true,"expectedClipName":"Verse"}}""",
        ))

        listOf(selectScene, showScene, selectEmptySlot, showClip).forEach {
            assertTrue(it.get("ok").asBoolean)
            assertTrue(it.getAsJsonObject("result").get("changesBitwigUi").asBoolean)
            assertFalse(it.getAsJsonObject("result").get("projectContentModified").asBoolean)
        }
        assertTrue(selectScene.getAsJsonObject("result").get("selectedInEditorBefore").asBoolean)
        assertFalse(selectEmptySlot.getAsJsonObject("result").get("selectionObservableForEmptySlot").asBoolean)
        assertFalse(showClip.getAsJsonObject("result").get("contentEditorVisibilityObservable").asBoolean)
        assertEquals(SceneTargetRequest(0, "Intro"), projectCommands.lastSceneSelectInEditor)
        assertEquals(SceneTargetRequest(2, "Chorus"), projectCommands.lastSceneShowInEditor)
        assertEquals(
            LauncherSlotTargetRequest(1, "track-drums", 0, "Intro", false),
            projectCommands.lastSlotSelect,
        )
        assertEquals(
            LauncherSlotTargetRequest(0, "track-piano", 2, "Chorus", true, "Verse"),
            projectCommands.lastSlotShowInEditor,
        )
    }

    @Test
    fun `rejects stale contradictory or under-guarded editor targets`() {
        listOf(
            """{"id":8075,"method":"scene_select_in_editor","params":{"sceneIndex":0,"expectedName":"Old Intro"}}""" to "invalid_state",
            """{"id":8076,"method":"launcher_select_slot","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedHasContent":true}}""" to "invalid_params",
            """{"id":8077,"method":"launcher_select_slot","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedHasContent":true,"expectedClipName":"Old Verse"}}""" to "invalid_state",
            """{"id":8078,"method":"launcher_select_slot","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedHasContent":false}}""" to "invalid_state",
            """{"id":8079,"method":"launcher_show_slot_in_editor","params":{"trackIndex":1,"expectedChannelId":"track-drums","sceneIndex":0,"expectedSceneName":"Intro","expectedHasContent":false}}""" to "invalid_params",
            """{"id":8080,"method":"launcher_select_slot","params":{"trackIndex":1,"expectedChannelId":"track-drums","sceneIndex":0,"expectedSceneName":"Intro","expectedHasContent":false,"expectedClipName":""}}""" to "invalid_params",
        ).forEach { (request, expectedCode) ->
            val response = parse(router.handle(request))
            assertEquals(expectedCode, response.getAsJsonObject("error").get("code").asString)
        }
        assertNull(projectCommands.lastSceneSelectInEditor)
        assertNull(projectCommands.lastSlotSelect)
        assertNull(projectCommands.lastSlotShowInEditor)
    }

    @Test
    fun `creates and records Launcher Clips with explicit official at-or-after semantics`() {
        val created = parse(router.handle(
            """{"id":8081,"method":"launcher_create_clip_at_or_after","params":{"trackIndex":0,"expectedChannelId":"track-piano","absoluteSlotIndex":130,"expectedTotalSceneCount":8,"lengthInBeats":16,"confirmCreate":true,"confirmAtOrAfter":true,"confirmMayCreateScene":true}}""",
        ))
        val armedSnapshot = projectSnapshot.copy(
            tracks = projectSnapshot.tracks.map { track ->
                if (track.channelId == "track-drums") track.copy(armed = true) else track
            },
        )
        val armedRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot(true, false, 128.0, 16.5) },
            projectSnapshot = { armedSnapshot },
            projectCommands = projectCommands,
        )
        val recorded = parse(armedRouter.handle(
            """{"id":8082,"method":"launcher_record_clip_at_or_after","params":{"trackIndex":1,"expectedChannelId":"track-drums","absoluteSlotIndex":7,"expectedTotalSceneCount":8,"confirmRecord":true,"confirmAtOrAfter":true,"confirmMayCreateScene":true}}""",
        ))

        assertTrue(created.get("ok").asBoolean)
        assertTrue(recorded.get("ok").asBoolean)
        assertEquals(
            LauncherClipCreateAtOrAfterRequest(0, "track-piano", 130, 8, 16),
            projectCommands.lastClipCreateAtOrAfter,
        )
        assertEquals(
            LauncherClipRecordAtOrAfterRequest(1, "track-drums", 7, 8),
            projectCommands.lastClipRecordAtOrAfter,
        )
        listOf(created, recorded).forEach { response ->
            val result = response.getAsJsonObject("result")
            assertTrue(result.get("atOrAfter").asBoolean)
            assertTrue(result.get("mayCreateScene").asBoolean)
            assertFalse(result.get("actualSlotIndexObservableFromCommand").asBoolean)
            assertTrue(result.get("newClipSelectedByBitwig").asBoolean)
            assertTrue(result.get("resolveActualTargetWithSelectedClipRefresh").asBoolean)
            assertTrue(result.get("inventoryRefreshPending").asBoolean)
        }
        assertEquals(16, created.getAsJsonObject("result").get("requestedLengthInBeats").asInt)
        assertTrue(recorded.getAsJsonObject("result").get("recordingRequested").asBoolean)
    }

    @Test
    fun `rejects unsafe absolute Launcher Clip helper requests`() {
        listOf(
            """{"id":8083,"method":"launcher_create_clip_at_or_after","params":{"trackIndex":0,"expectedChannelId":"track-piano","absoluteSlotIndex":4096,"expectedTotalSceneCount":8,"confirmCreate":true,"confirmAtOrAfter":true,"confirmMayCreateScene":true}}""" to "invalid_params",
            """{"id":8084,"method":"launcher_create_clip_at_or_after","params":{"trackIndex":0,"expectedChannelId":"track-piano","absoluteSlotIndex":3,"expectedTotalSceneCount":8,"confirmCreate":true,"confirmAtOrAfter":false,"confirmMayCreateScene":true}}""" to "invalid_params",
            """{"id":8085,"method":"launcher_create_clip_at_or_after","params":{"trackIndex":0,"expectedChannelId":"track-piano","absoluteSlotIndex":3,"expectedTotalSceneCount":7,"confirmCreate":true,"confirmAtOrAfter":true,"confirmMayCreateScene":true}}""" to "invalid_state",
            """{"id":8086,"method":"launcher_record_clip_at_or_after","params":{"trackIndex":0,"expectedChannelId":"track-piano","absoluteSlotIndex":3,"expectedTotalSceneCount":8,"confirmRecord":true,"confirmAtOrAfter":true,"confirmMayCreateScene":true}}""" to "invalid_state",
            """{"id":8087,"method":"launcher_record_clip_at_or_after","params":{"trackIndex":1,"expectedChannelId":"track-drums","absoluteSlotIndex":3,"expectedTotalSceneCount":8,"confirmRecord":true,"confirmAtOrAfter":true,"confirmMayCreateScene":true,"lengthInBeats":8}}""" to "invalid_params",
        ).forEach { (request, expectedCode) ->
            val response = parse(router.handle(request))
            assertEquals(expectedCode, response.getAsJsonObject("error").get("code").asString)
        }
        assertNull(projectCommands.lastClipCreateAtOrAfter)
        assertNull(projectCommands.lastClipRecordAtOrAfter)
    }

    @Test
    fun `selects observed and unobserved existing Launcher slots by absolute position`() {
        val observed = parse(router.handle(
            """{"id":8088,"method":"launcher_select_absolute_slot","params":{"trackIndex":0,"expectedChannelId":"track-piano","absoluteSlotIndex":2,"expectedTotalSceneCount":8,"expectedSceneName":"Chorus"}}""",
        ))
        assertTrue(observed.get("ok").asBoolean)
        assertEquals(
            LauncherAbsoluteSlotSelectRequest(0, "track-piano", 2, 8, "Chorus"),
            projectCommands.lastAbsoluteSlotSelect,
        )
        val observedResult = observed.getAsJsonObject("result")
        assertTrue(observedResult.get("sceneObserved").asBoolean)
        assertEquals(2, observedResult.get("observedSceneBankIndex").asInt)
        assertTrue(observedResult.get("hasContent").asBoolean)
        assertEquals("Verse", observedResult.get("clipName").asString)
        assertTrue(observedResult.get("changesBitwigUi").asBoolean)
        assertFalse(observedResult.get("projectContentModified").asBoolean)

        val unobserved = parse(router.handle(
            """{"id":8089,"method":"launcher_select_absolute_slot","params":{"trackIndex":1,"expectedChannelId":"track-drums","absoluteSlotIndex":7,"expectedTotalSceneCount":8,"confirmUnobservedScene":true}}""",
        ))
        assertTrue(unobserved.get("ok").asBoolean)
        assertEquals(
            LauncherAbsoluteSlotSelectRequest(1, "track-drums", 7, 8),
            projectCommands.lastAbsoluteSlotSelect,
        )
        val unobservedResult = unobserved.getAsJsonObject("result")
        assertFalse(unobservedResult.get("sceneObserved").asBoolean)
        assertTrue(unobservedResult.get("sceneName").isJsonNull)
        assertTrue(unobservedResult.get("hasContent").isJsonNull)
        assertFalse(unobservedResult.get("selectionObservableForEmptyOrUnobservedSlot").asBoolean)
    }

    @Test
    fun `rejects stale contradictory or nonexistent absolute Launcher slot selections`() {
        listOf(
            """{"id":8090,"method":"launcher_select_absolute_slot","params":{"trackIndex":0,"expectedChannelId":"track-piano","absoluteSlotIndex":8,"expectedTotalSceneCount":8,"confirmUnobservedScene":true}}""" to "invalid_params",
            """{"id":8091,"method":"launcher_select_absolute_slot","params":{"trackIndex":0,"expectedChannelId":"track-piano","absoluteSlotIndex":2,"expectedTotalSceneCount":8}}""" to "invalid_params",
            """{"id":8092,"method":"launcher_select_absolute_slot","params":{"trackIndex":0,"expectedChannelId":"track-piano","absoluteSlotIndex":2,"expectedTotalSceneCount":8,"expectedSceneName":"Chorus","confirmUnobservedScene":true}}""" to "invalid_params",
            """{"id":8093,"method":"launcher_select_absolute_slot","params":{"trackIndex":0,"expectedChannelId":"track-piano","absoluteSlotIndex":7,"expectedTotalSceneCount":8,"expectedSceneName":"Later","confirmUnobservedScene":true}}""" to "invalid_params",
            """{"id":8094,"method":"launcher_select_absolute_slot","params":{"trackIndex":0,"expectedChannelId":"track-piano","absoluteSlotIndex":7,"expectedTotalSceneCount":8}}""" to "invalid_params",
            """{"id":8095,"method":"launcher_select_absolute_slot","params":{"trackIndex":0,"expectedChannelId":"track-piano","absoluteSlotIndex":7,"expectedTotalSceneCount":7,"confirmUnobservedScene":true}}""" to "invalid_params",
            """{"id":8096,"method":"launcher_select_absolute_slot","params":{"trackIndex":0,"expectedChannelId":"old-piano","absoluteSlotIndex":7,"expectedTotalSceneCount":8,"confirmUnobservedScene":true}}""" to "invalid_state",
        ).forEach { (request, expectedCode) ->
            val response = parse(router.handle(request))
            assertEquals(expectedCode, response.getAsJsonObject("error").get("code").asString)
        }
        assertNull(projectCommands.lastAbsoluteSlotSelect)
    }

    @Test
    fun `duplicates an exactly guarded Launcher Clip with explicitly unspecified destination`() {
        val response = parse(router.handle(
            """{"id":8097,"method":"launcher_duplicate_clip_unspecified","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedTotalSceneCount":8,"confirmDuplicate":true,"confirmUnspecifiedDestination":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            LauncherClipDuplicateUnspecifiedRequest(0, "track-piano", 2, "Chorus", "Verse", 8),
            projectCommands.lastClipDuplicateUnspecified,
        )
        val result = response.getAsJsonObject("result")
        assertTrue(result.get("duplicateRequested").asBoolean)
        assertTrue(result.get("projectContentCreated").asBoolean)
        assertFalse(result.get("destinationSemanticsDocumented").asBoolean)
        assertFalse(result.get("destinationAddressObservableFromCommand").asBoolean)
        assertFalse(result.get("sceneCreationBehaviorDocumented").asBoolean)
        assertTrue(result.get("preferExactDestinationCopyWhenTargetMatters").asBoolean)
        assertTrue(result.get("inventoryRefreshPending").asBoolean)
    }

    @Test
    fun `rejects unconfirmed or stale unspecified Launcher Clip duplicates`() {
        listOf(
            """{"id":8098,"method":"launcher_duplicate_clip_unspecified","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedTotalSceneCount":8,"confirmDuplicate":false,"confirmUnspecifiedDestination":true}}""" to "invalid_params",
            """{"id":8099,"method":"launcher_duplicate_clip_unspecified","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedTotalSceneCount":8,"confirmDuplicate":true,"confirmUnspecifiedDestination":false}}""" to "invalid_params",
            """{"id":8100,"method":"launcher_duplicate_clip_unspecified","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedTotalSceneCount":7,"confirmDuplicate":true,"confirmUnspecifiedDestination":true}}""" to "invalid_state",
            """{"id":8101,"method":"launcher_duplicate_clip_unspecified","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Old Chorus","expectedClipName":"Verse","expectedTotalSceneCount":8,"confirmDuplicate":true,"confirmUnspecifiedDestination":true}}""" to "invalid_state",
            """{"id":8102,"method":"launcher_duplicate_clip_unspecified","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Old Verse","expectedTotalSceneCount":8,"confirmDuplicate":true,"confirmUnspecifiedDestination":true}}""" to "invalid_state",
        ).forEach { (request, expectedCode) ->
            val response = parse(router.handle(request))
            assertEquals(expectedCode, response.getAsJsonObject("error").get("code").asString)
        }
        assertNull(projectCommands.lastClipDuplicateUnspecified)
    }

    @Test
    fun `creates and safely renames scenes`() {
        val create = parse(router.handle(
            """{"id":36,"method":"scene_create","params":{"count":2}}""",
        ))
        assertTrue(create.get("ok").asBoolean)
        assertEquals(SceneBatchCreateRequest(2), projectCommands.lastSceneCreate)
        assertEquals(8, create.getAsJsonObject("result").get("expectedFirstScenePosition").asInt)
        assertEquals(10, create.getAsJsonObject("result").get("expectedSceneCountAfter").asInt)

        val rename = parse(router.handle(
            """{"id":37,"method":"scene_rename","params":{"sceneIndex":0,"expectedName":"Intro","name":"Intro A"}}""",
        ))
        assertTrue(rename.get("ok").asBoolean)
        assertEquals(SceneRenameRequest(0, "Intro", "Intro A"), projectCommands.lastSceneRename)
    }

    @Test
    fun `creates scene from playing clips with exact count guard`() {
        val response = parse(router.handle(
            """{"id":812,"method":"scene_create_from_playing_clips","params":{"expectedTotalSceneCount":8,"confirmCreate":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(1, projectCommands.sceneFromPlayingClipsCount)
        val result = response.getAsJsonObject("result")
        assertEquals(1, result.get("observedPlayingClipCount").asInt)
        assertEquals(9, result.get("expectedSceneCountAfter").asInt)
        assertFalse(result.get("playingClipObservationBounded").asBoolean)
    }

    @Test
    fun `sets guarded Scene and Launcher Slot colors without clip selection`() {
        val scene = parse(router.handle(
            """{"id":815,"method":"scene_set_color","params":{"sceneIndex":2,"expectedName":"Chorus","red":0.1,"green":0.6,"blue":0.9}}""",
        ))
        assertTrue(scene.get("ok").asBoolean)
        assertEquals(
            SceneColorUpdateRequest(2, "Chorus", 0.1f, 0.6f, 0.9f),
            projectCommands.lastSceneColor,
        )
        assertEquals(0.6, scene.getAsJsonObject("result").getAsJsonObject("color").get("green").asDouble, 0.000001)

        val clip = parse(router.handle(
            """{"id":816,"method":"launcher_set_clip_color","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","red":0.2,"green":0.4,"blue":0.8}}""",
        ))
        assertTrue(clip.get("ok").asBoolean)
        assertEquals(
            LauncherClipColorUpdateRequest(0, "track-piano", 2, "Chorus", "Verse", 0.2f, 0.4f, 0.8f),
            projectCommands.lastClipColor,
        )
        val result = clip.getAsJsonObject("result")
        assertEquals("track-piano", result.get("channelId").asString)
        assertFalse(result.get("selectionRequired").asBoolean)
    }

    @Test
    fun `rejects invalid partial or stale Scene and Launcher Slot colors`() {
        val invalidScene = parse(router.handle(
            """{"id":817,"method":"scene_set_color","params":{"sceneIndex":2,"expectedName":"Chorus","red":0.1,"green":1.1,"blue":0.9}}""",
        ))
        val staleScene = parse(router.handle(
            """{"id":818,"method":"scene_set_color","params":{"sceneIndex":2,"expectedName":"Old Chorus","red":0.1,"green":0.2,"blue":0.3}}""",
        ))
        val partialClip = parse(router.handle(
            """{"id":819,"method":"launcher_set_clip_color","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","red":0.1,"green":0.2}}""",
        ))
        val staleClip = parse(router.handle(
            """{"id":820,"method":"launcher_set_clip_color","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Old Verse","red":0.1,"green":0.2,"blue":0.3}}""",
        ))
        assertEquals("invalid_params", invalidScene.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleScene.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", partialClip.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleClip.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastSceneColor)
        assertNull(projectCommands.lastClipColor)
    }

    @Test
    fun `rejects stale or unconfirmed scene capture`() {
        val stale = parse(router.handle(
            """{"id":813,"method":"scene_create_from_playing_clips","params":{"expectedTotalSceneCount":7,"confirmCreate":true}}""",
        ))
        val denied = parse(router.handle(
            """{"id":814,"method":"scene_create_from_playing_clips","params":{"expectedTotalSceneCount":8,"confirmCreate":false}}""",
        ))
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", denied.getAsJsonObject("error").get("code").asString)
        assertEquals(0, projectCommands.sceneFromPlayingClipsCount)
    }

    @Test
    fun `rejects oversized scene batches and stale scene names`() {
        val count = parse(router.handle(
            """{"id":38,"method":"scene_create","params":{"count":65}}""",
        ))
        val stale = parse(router.handle(
            """{"id":39,"method":"scene_rename","params":{"sceneIndex":0,"expectedName":"Old Intro","name":"Intro B"}}""",
        ))
        assertEquals("invalid_params", count.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastSceneCreate)
        assertNull(projectCommands.lastSceneRename)
    }

    @Test
    fun `duplicates and moves guarded launcher scenes`() {
        val duplicate = parse(router.handle(
            """{"id":70,"method":"scene_duplicate","params":{"sceneIndex":0,"expectedName":"Intro"}}""",
        ))
        val move = parse(router.handle(
            """{"id":71,"method":"scene_move","params":{"sourceSceneIndex":0,"expectedSourceName":"Intro","destinationSceneIndex":2,"expectedDestinationName":"Chorus","placement":"after"}}""",
        ))
        assertTrue(duplicate.get("ok").asBoolean)
        assertTrue(move.get("ok").asBoolean)
        assertEquals(SceneTargetRequest(0, "Intro"), projectCommands.lastSceneDuplicate)
        assertEquals(
            SceneMoveRequest(0, "Intro", 2, "Chorus", SceneMovePlacement.AFTER),
            projectCommands.lastSceneMove,
        )
    }

    @Test
    fun `plans and submits one guarded official batch Scene copy`() {
        val snapshot = completeSceneInventorySnapshot()
        val commands = RecordingProjectCommands()
        val batchRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { snapshot },
            projectCommands = commands,
        )
        val guardedCopy = sceneBatchGuard("[1,2]", 3, "before")

        val plan = parse(batchRouter.handle(
            """{"id":711,"method":"scene_copy_batch_plan","params":{$guardedCopy}}""",
        ))
        assertTrue(plan.get("ok").asBoolean)
        val planResult = plan.getAsJsonObject("result")
        assertFalse(planResult.get("copySubmitted").asBoolean)
        assertTrue(planResult.get("wouldSubmitCopy").asBoolean)
        assertTrue(planResult.get("officialSingleInsertionPointCall").asBoolean)
        assertFalse(planResult.get("officialVarargOrderGuaranteeDocumented").asBoolean)
        assertFalse(planResult.get("officialCallReportsSuccess").asBoolean)
        assertTrue(planResult.get("officialCallMayNoOp").asBoolean)
        assertFalse(planResult.get("resultSceneAddressesReturned").asBoolean)
        assertFalse(planResult.get("transactionalRollbackSupported").asBoolean)
        assertNull(commands.lastSceneBatchCopy)

        val copied = parse(batchRouter.handle(
            """{"id":712,"method":"scene_copy_batch","params":{$guardedCopy,"confirmCopy":true}}""",
        ))
        assertTrue(copied.get("ok").asBoolean)
        val order = completeSceneBatchOrder()
        assertEquals(
            SceneBatchTransferRequest(
                expectedProjectName = "Writing Session",
                expectedTotalSceneCount = 4,
                expectedSceneOrder = order,
                sources = order.slice(1..2),
                destination = order[3],
                placement = SceneMovePlacement.BEFORE,
            ),
            commands.lastSceneBatchCopy,
        )
        val result = copied.getAsJsonObject("result")
        assertTrue(result.get("copySubmitted").asBoolean)
        assertTrue(result.get("inventoryRefreshPending").asBoolean)
        assertTrue(result.get("verificationRequired").asBoolean)
    }

    @Test
    fun `plans no-ops and submits guarded official batch Scene moves`() {
        val snapshot = completeSceneInventorySnapshot()
        val commands = RecordingProjectCommands()
        val batchRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { snapshot },
            projectCommands = commands,
        )
        val alreadyOrdered = sceneBatchGuard("[1,2]", 3, "before")
        val plan = parse(batchRouter.handle(
            """{"id":713,"method":"scene_move_batch_plan","params":{$alreadyOrdered}}""",
        ))
        assertTrue(plan.get("ok").asBoolean)
        assertTrue(plan.getAsJsonObject("result").get("alreadySatisfied").asBoolean)
        assertFalse(plan.getAsJsonObject("result").get("wouldMove").asBoolean)

        val noOp = parse(batchRouter.handle(
            """{"id":714,"method":"scene_move_batch","params":{$alreadyOrdered,"confirmMove":true}}""",
        ))
        assertTrue(noOp.get("ok").asBoolean)
        assertFalse(noOp.getAsJsonObject("result").get("movementSubmitted").asBoolean)
        assertFalse(noOp.getAsJsonObject("result").get("inventoryRefreshPending").asBoolean)
        assertNull(commands.lastSceneBatchMove)

        val guardedMove = sceneBatchGuard("[3]", 1, "before")
        val moved = parse(batchRouter.handle(
            """{"id":715,"method":"scene_move_batch","params":{$guardedMove,"confirmMove":true}}""",
        ))
        assertTrue(moved.get("ok").asBoolean)
        assertTrue(moved.getAsJsonObject("result").get("movementSubmitted").asBoolean)
        assertEquals(
            listOf(3),
            moved.getAsJsonObject("result").getAsJsonArray("sourceSceneIndices").map { it.asInt },
        )
        val order = completeSceneBatchOrder()
        assertEquals(
            SceneBatchTransferRequest(
                expectedProjectName = "Writing Session",
                expectedTotalSceneCount = 4,
                expectedSceneOrder = order,
                sources = listOf(order[3]),
                destination = order[1],
                placement = SceneMovePlacement.BEFORE,
            ),
            commands.lastSceneBatchMove,
        )
    }

    @Test
    fun `rejects unsafe stale incomplete or unconfirmed Scene batch transfers`() {
        val snapshot = completeSceneInventorySnapshot()
        val commands = RecordingProjectCommands()
        fun batchRouter(project: ProjectSnapshot) = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { project },
            projectCommands = commands,
        )
        val valid = sceneBatchGuard("[1]", 3, "before")
        val unconfirmed = parse(batchRouter(snapshot).handle(
            """{"id":716,"method":"scene_copy_batch","params":{$valid,"confirmCopy":false}}""",
        ))
        val sameDestination = parse(batchRouter(snapshot).handle(
            """{"id":717,"method":"scene_move_batch_plan","params":{${sceneBatchGuard("[1]", 1, "after")}}}""",
        ))
        val staleFingerprint = parse(batchRouter(snapshot).handle(
            """{"id":718,"method":"scene_copy_batch_plan","params":{${valid.replace("\"clipCount\":2", "\"clipCount\":99")}}}""",
        ))
        val truncated = parse(batchRouter(snapshot.copy(scenesTruncated = true)).handle(
            """{"id":719,"method":"scene_move_batch_plan","params":{$valid}}""",
        ))
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", sameDestination.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleFingerprint.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", truncated.getAsJsonObject("error").get("code").asString)
        assertNull(commands.lastSceneBatchCopy)
        assertNull(commands.lastSceneBatchMove)
    }

    @Test
    fun `deletes scene only with exact name and explicit confirmation`() {
        val denied = parse(router.handle(
            """{"id":72,"method":"scene_delete","params":{"sceneIndex":0,"expectedName":"Intro","confirmDelete":false}}""",
        ))
        val stale = parse(router.handle(
            """{"id":73,"method":"scene_delete","params":{"sceneIndex":0,"expectedName":"Old Intro","confirmDelete":true}}""",
        ))
        assertEquals("invalid_params", denied.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastSceneDelete)

        val accepted = parse(router.handle(
            """{"id":74,"method":"scene_delete","params":{"sceneIndex":0,"expectedName":"Intro","confirmDelete":true}}""",
        ))
        assertTrue(accepted.get("ok").asBoolean)
        assertEquals(SceneTargetRequest(0, "Intro"), projectCommands.lastSceneDelete)
        assertEquals(1, accepted.getAsJsonObject("result").get("deletedClipCount").asInt)
    }

    @Test
    fun `controls launcher scenes clips and arranger return with snapshot guards`() {
        val scene = parse(router.handle(
            """{"id":40,"method":"launcher_launch_scene","params":{"sceneIndex":0,"expectedName":"Intro","quantization":"1/8","launchMode":"synced"}}""",
        ))
        val clip = parse(router.handle(
            """{"id":41,"method":"launcher_launch_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2}}""",
        ))
        val sceneRelease = parse(router.handle(
            """{"id":411,"method":"launcher_release_scene","params":{"sceneIndex":0,"expectedName":"Intro"}}""",
        ))
        val clipRelease = parse(router.handle(
            """{"id":412,"method":"launcher_release_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedClipName":"Verse"}}""",
        ))
        val stop = parse(router.handle("""{"id":42,"method":"launcher_stop"}"""))
        val returnAll = parse(router.handle(
            """{"id":815,"method":"launcher_return_all_to_arrangement"}""",
        ))
        val arranger = parse(router.handle(
            """{"id":43,"method":"track_return_to_arrangement","params":{"trackIndex":0,"expectedChannelId":"track-piano"}}""",
        ))
        assertTrue(scene.get("ok").asBoolean)
        assertTrue(clip.get("ok").asBoolean)
        assertTrue(sceneRelease.get("ok").asBoolean)
        assertTrue(clipRelease.get("ok").asBoolean)
        assertTrue(stop.get("ok").asBoolean)
        assertTrue(returnAll.get("ok").asBoolean)
        assertTrue(arranger.get("ok").asBoolean)
        assertEquals(SceneLaunchRequest(0, "Intro", "1/8", "synced"), projectCommands.lastSceneLaunch)
        assertEquals(LauncherClipLaunchRequest(0, "track-piano", 2), projectCommands.lastClipLaunch)
        assertEquals(SceneLaunchReleaseRequest(0, "Intro"), projectCommands.lastSceneLaunchRelease)
        assertEquals(
            LauncherClipAddressRequest(0, "track-piano", 2, "Verse"),
            projectCommands.lastClipLaunchRelease,
        )
        assertEquals("1/8", scene.getAsJsonObject("result").get("quantization").asString)
        assertFalse(clip.getAsJsonObject("result").get("explicitLaunchOptions").asBoolean)
        assertFalse(sceneRelease.getAsJsonObject("result").get("forceStop").asBoolean)
        assertFalse(clipRelease.getAsJsonObject("result").get("projectContentModified").asBoolean)
        assertEquals(1, projectCommands.stopLauncherCount)
        assertEquals(LauncherStopRequest(), projectCommands.lastLauncherStop)
        assertEquals(1, projectCommands.returnAllToArrangementCount)
        assertEquals(TrackAddressRequest(0, "track-piano"), projectCommands.lastArrangementReturn)
    }

    @Test
    fun `uses documented alternate launcher lifecycle and guarded track performance controls`() {
        val scene = parse(router.handle(
            """{"id":421,"method":"launcher_launch_scene","params":{"sceneIndex":0,"expectedName":"Intro","alternativeSettings":true}}""",
        ))
        val clip = parse(router.handle(
            """{"id":422,"method":"launcher_launch_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedClipName":"Verse","alternativeSettings":true}}""",
        ))
        val sceneRelease = parse(router.handle(
            """{"id":423,"method":"launcher_release_scene","params":{"sceneIndex":0,"expectedName":"Intro","alternativeSettings":true}}""",
        ))
        val clipRelease = parse(router.handle(
            """{"id":424,"method":"launcher_release_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedClipName":"Verse","alternativeSettings":true}}""",
        ))
        val lastClip = parse(router.handle(
            """{"id":425,"method":"launcher_launch_last_track_clip","params":{"trackIndex":1,"expectedChannelId":"track-drums","quantization":"1/4","launchMode":"continue_or_synced"}}""",
        ))
        val stopTrack = parse(router.handle(
            """{"id":426,"method":"launcher_stop_track","params":{"trackIndex":0,"expectedChannelId":"track-piano","alternativeSettings":true}}""",
        ))
        val stopAll = parse(router.handle(
            """{"id":427,"method":"launcher_stop","params":{"alternativeSettings":true}}""",
        ))

        listOf(scene, clip, sceneRelease, clipRelease, lastClip, stopTrack, stopAll).forEach {
            assertTrue(it.get("ok").asBoolean, it.toString())
        }
        assertEquals(SceneLaunchRequest(0, "Intro", alternativeSettings = true), projectCommands.lastSceneLaunch)
        assertEquals(
            LauncherClipLaunchRequest(
                0,
                "track-piano",
                2,
                alternativeSettings = true,
                expectedClipName = "Verse",
            ),
            projectCommands.lastClipLaunch,
        )
        assertEquals(
            SceneLaunchReleaseRequest(0, "Intro", alternativeSettings = true),
            projectCommands.lastSceneLaunchRelease,
        )
        assertEquals(
            LauncherClipAddressRequest(0, "track-piano", 2, "Verse", alternativeSettings = true),
            projectCommands.lastClipLaunchRelease,
        )
        assertEquals(
            TrackLastLauncherClipLaunchRequest(1, "track-drums", "1/4", "continue_or_synced"),
            projectCommands.lastTrackLastClipLaunch,
        )
        assertEquals(
            TrackLauncherStopRequest(0, "track-piano", alternativeSettings = true),
            projectCommands.lastTrackLauncherStop,
        )
        assertEquals(LauncherStopRequest(alternativeSettings = true), projectCommands.lastLauncherStop)
        assertTrue(scene.getAsJsonObject("result").get("alternativeSettings").asBoolean)
        assertTrue(clipRelease.getAsJsonObject("result").get("alternativeSettings").asBoolean)
        assertFalse(lastClip.getAsJsonObject("result").get("lastClipIdentityObservable").asBoolean)
        assertFalse(lastClip.getAsJsonObject("result").get("lastClipExistsObservable").asBoolean)
        assertEquals("track-drums", lastClip.getAsJsonObject("result").get("channelId").asString)
        assertEquals("track-piano", stopTrack.getAsJsonObject("result").get("channelId").asString)
        assertTrue(stopAll.getAsJsonObject("result").get("allProjectTracks").asBoolean)
    }

    @Test
    fun `rejects ambiguous alternate launcher options stale tracks and unknown fields`() {
        val ambiguousScene = parse(router.handle(
            """{"id":428,"method":"launcher_launch_scene","params":{"sceneIndex":0,"expectedName":"Intro","alternativeSettings":true,"quantization":"1/4"}}""",
        ))
        val ambiguousClip = parse(router.handle(
            """{"id":429,"method":"launcher_launch_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"alternativeSettings":true,"launchMode":"synced"}}""",
        ))
        val unsupportedLastAlt = parse(router.handle(
            """{"id":430,"method":"launcher_launch_last_track_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","alternativeSettings":true}}""",
        ))
        val staleLast = parse(router.handle(
            """{"id":431,"method":"launcher_launch_last_track_clip","params":{"trackIndex":0,"expectedChannelId":"old-piano"}}""",
        ))
        val staleStop = parse(router.handle(
            """{"id":432,"method":"launcher_stop_track","params":{"trackIndex":0,"expectedChannelId":"old-piano"}}""",
        ))
        val staleClipName = parse(router.handle(
            """{"id":4321,"method":"launcher_launch_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedClipName":"Old Verse"}}""",
        ))
        val unknownRelease = parse(router.handle(
            """{"id":433,"method":"launcher_release_scene","params":{"sceneIndex":0,"expectedName":"Intro","force":true}}""",
        ))
        val unknownStop = parse(router.handle(
            """{"id":434,"method":"launcher_stop","params":{"force":true}}""",
        ))

        listOf(ambiguousScene, ambiguousClip, unsupportedLastAlt, unknownRelease, unknownStop).forEach {
            assertEquals("invalid_params", it.getAsJsonObject("error").get("code").asString, it.toString())
        }
        listOf(staleLast, staleStop, staleClipName).forEach {
            assertEquals("invalid_state", it.getAsJsonObject("error").get("code").asString, it.toString())
        }
        assertNull(projectCommands.lastSceneLaunch)
        assertNull(projectCommands.lastClipLaunch)
        assertNull(projectCommands.lastTrackLastClipLaunch)
        assertNull(projectCommands.lastTrackLauncherStop)
        assertNull(projectCommands.lastLauncherStop)
    }

    @Test
    fun `records only into guarded empty launcher slot on armed track`() {
        val armedSnapshot = projectSnapshot.copy(
            tracks = projectSnapshot.tracks.map { track ->
                if (track.observedBankIndex == 1) track.copy(armed = true) else track
            },
        )
        val recordRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = { armedSnapshot },
            projectCommands = projectCommands,
        )
        val response = parse(recordRouter.handle(
            """{"id":816,"method":"launcher_record_clip","params":{"trackIndex":1,"expectedChannelId":"track-drums","sceneIndex":0,"expectedSceneName":"Intro","confirmRecord":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            LauncherClipRecordRequest(1, "track-drums", 0, "Intro"),
            projectCommands.lastClipRecord,
        )
        val result = response.getAsJsonObject("result")
        assertTrue(result.get("recordingRequested").asBoolean)
        assertTrue(result.get("createsProjectContent").asBoolean)
    }

    @Test
    fun `rejects unsafe launcher recording and invalid launch options`() {
        val unconfirmed = parse(router.handle(
            """{"id":817,"method":"launcher_record_clip","params":{"trackIndex":1,"expectedChannelId":"track-drums","sceneIndex":0,"expectedSceneName":"Intro","confirmRecord":false}}""",
        ))
        val unarmed = parse(router.handle(
            """{"id":818,"method":"launcher_record_clip","params":{"trackIndex":1,"expectedChannelId":"track-drums","sceneIndex":0,"expectedSceneName":"Intro","confirmRecord":true}}""",
        ))
        val occupiedRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            projectSnapshot = {
                projectSnapshot.copy(
                    tracks = projectSnapshot.tracks.map { track ->
                        if (track.observedBankIndex == 0) track.copy(armed = true) else track
                    },
                )
            },
            projectCommands = projectCommands,
        )
        val occupied = parse(occupiedRouter.handle(
            """{"id":819,"method":"launcher_record_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","confirmRecord":true}}""",
        ))
        val staleTrack = parse(router.handle(
            """{"id":827,"method":"launcher_record_clip","params":{"trackIndex":1,"expectedChannelId":"old-drums","sceneIndex":0,"expectedSceneName":"Intro","confirmRecord":true}}""",
        ))
        val staleScene = parse(router.handle(
            """{"id":828,"method":"launcher_record_clip","params":{"trackIndex":1,"expectedChannelId":"track-drums","sceneIndex":0,"expectedSceneName":"Old Intro","confirmRecord":true}}""",
        ))
        val invalidLaunch = parse(router.handle(
            """{"id":820,"method":"launcher_launch_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"quantization":"1/3"}}""",
        ))
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", unarmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", occupied.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleTrack.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleScene.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", invalidLaunch.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastClipRecord)
    }

    @Test
    fun `copies and moves launcher clips only into guarded empty slots`() {
        val payload =
            """{"sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","sourceSceneIndex":2,"expectedSourceSceneName":"Chorus","expectedSourceClipName":"Verse","destinationTrackIndex":1,"expectedDestinationChannelId":"track-drums","destinationSceneIndex":0,"expectedDestinationSceneName":"Intro"}"""
        val copy = parse(router.handle(
            """{"id":101,"method":"launcher_copy_clip","params":$payload}""",
        ))
        assertTrue(copy.get("ok").asBoolean)
        val expected = LauncherClipTransferRequest(
            0,
            "track-piano",
            2,
            "Chorus",
            "Verse",
            1,
            "track-drums",
            0,
            "Intro",
        )
        assertEquals(expected, projectCommands.lastClipCopy)

        val move = parse(router.handle(
            """{"id":102,"method":"launcher_move_clip","params":$payload}""",
        ))
        assertTrue(move.get("ok").asBoolean)
        assertEquals(expected, projectCommands.lastClipMove)
    }

    @Test
    fun `deletes launcher clip only with exact guards and confirmation`() {
        val response = parse(router.handle(
            """{"id":103,"method":"launcher_delete_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","confirmDelete":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            LauncherClipDeleteRequest(0, "track-piano", 2, "Chorus", "Verse"),
            projectCommands.lastClipDelete,
        )
        assertEquals("Verse", response.getAsJsonObject("result").get("deletedClipName").asString)
    }

    @Test
    fun `rejects stale launcher transfer and unconfirmed clip deletion`() {
        val stale = parse(router.handle(
            """{"id":104,"method":"launcher_copy_clip","params":{"sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","sourceSceneIndex":2,"expectedSourceSceneName":"Chorus","expectedSourceClipName":"Old Verse","destinationTrackIndex":1,"expectedDestinationChannelId":"track-drums","destinationSceneIndex":0,"expectedDestinationSceneName":"Intro"}}""",
        ))
        val unconfirmed = parse(router.handle(
            """{"id":105,"method":"launcher_delete_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","confirmDelete":false}}""",
        ))
        val sameSlot = parse(router.handle(
            """{"id":106,"method":"launcher_move_clip","params":{"sourceTrackIndex":0,"expectedSourceChannelId":"track-piano","sourceSceneIndex":2,"expectedSourceSceneName":"Chorus","expectedSourceClipName":"Verse","destinationTrackIndex":0,"expectedDestinationChannelId":"track-piano","destinationSceneIndex":2,"expectedDestinationSceneName":"Chorus"}}""",
        ))
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", sameSlot.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastClipCopy)
        assertNull(projectCommands.lastClipMove)
        assertNull(projectCommands.lastClipDelete)
    }

    @Test
    fun `rejects empty launcher slots and stale scene launch names`() {
        val empty = parse(router.handle(
            """{"id":44,"method":"launcher_launch_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":3}}""",
        ))
        val staleScene = parse(router.handle(
            """{"id":45,"method":"launcher_launch_scene","params":{"sceneIndex":0,"expectedName":"Old Intro"}}""",
        ))
        assertEquals("invalid_state", empty.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleScene.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastClipLaunch)
        assertNull(projectCommands.lastSceneLaunch)
    }

    @Test
    fun `rejects stale or malformed launcher release targets`() {
        val emptyClip = parse(router.handle(
            """{"id":451,"method":"launcher_release_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":3,"expectedClipName":""}}""",
        ))
        val staleClip = parse(router.handle(
            """{"id":452,"method":"launcher_release_clip","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedClipName":"Old Verse"}}""",
        ))
        val staleScene = parse(router.handle(
            """{"id":453,"method":"launcher_release_scene","params":{"sceneIndex":0,"expectedName":"Old Intro"}}""",
        ))
        val unexpected = parse(router.handle(
            """{"id":454,"method":"launcher_release_scene","params":{"sceneIndex":0,"expectedName":"Intro","force":true}}""",
        ))
        assertEquals("invalid_state", emptyClip.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleClip.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleScene.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unexpected.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastClipLaunchRelease)
        assertNull(projectCommands.lastSceneLaunchRelease)
    }

    @Test
    fun `prepares existing or newly created launcher clips by coordinates`() {
        val existing = parse(router.handle(
            """{"id":5,"method":"launcher_prepare_clip","params":{"trackIndex":0,"sceneIndex":2}}""",
        ))
        assertTrue(existing.get("ok").asBoolean)
        assertFalse(existing.getAsJsonObject("result").get("created").asBoolean)
        assertEquals(LauncherClipTargetRequest(0, 2, false, 4), projectCommands.lastRequest)

        val empty = parse(router.handle(
            """{"id":6,"method":"launcher_prepare_clip","params":{"trackIndex":0,"sceneIndex":3}}""",
        ))
        assertFalse(empty.get("ok").asBoolean)
        assertEquals("invalid_state", empty.getAsJsonObject("error").get("code").asString)

        val create = parse(router.handle(
            """{"id":7,"method":"launcher_prepare_clip","params":{"trackIndex":0,"sceneIndex":3,"createIfMissing":true,"clipLengthBeats":8}}""",
        ))
        assertTrue(create.get("ok").asBoolean)
        assertTrue(create.getAsJsonObject("result").get("created").asBoolean)
        assertEquals(LauncherClipTargetRequest(0, 3, true, 8), projectCommands.lastRequest)
    }

    @Test
    fun `prepare launcher clip optionally rejects stale track identity`() {
        val response = parse(router.handle(
            """{"id":46,"method":"launcher_prepare_clip","params":{"trackIndex":0,"sceneIndex":2,"expectedChannelId":"old-track"}}""",
        ))
        assertFalse(response.get("ok").asBoolean)
        assertEquals("invalid_state", response.getAsJsonObject("error").get("code").asString)
        assertNull(projectCommands.lastRequest)
    }

    @Test
    fun `sets guarded selected launcher clip properties`() {
        val response = parse(router.handle(
            """{"id":107,"method":"clip_set_launcher_properties","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","name":"Verse A","shuffleEnabled":true,"accentNormalized":0.65,"playStopBeats":8,"loopEnabled":true,"loopLengthBeats":8,"launchQuantization":"1/4","useLoopStartAsQuantizationReference":true,"launchLegato":true,"launchMode":"continue_or_synced","colorRed":0.2,"colorGreen":0.4,"colorBlue":0.8}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            ClipPropertiesUpdateRequest(
                name = "Verse A",
                shuffleEnabled = true,
                accentNormalized = 0.65,
                playStopBeats = 8.0,
                loopEnabled = true,
                loopLengthBeats = 8.0,
                launchQuantization = "1/4",
                useLoopStartAsQuantizationReference = true,
                launchLegato = true,
                launchMode = "continue_or_synced",
                colorRed = 0.2f,
                colorGreen = 0.4f,
                colorBlue = 0.8f,
            ),
            clipCommands.lastPropertiesRequest,
        )
        val result = response.getAsJsonObject("result")
        assertEquals("track-piano", result.get("channelId").asString)
        assertEquals(13, result.getAsJsonArray("modifiedFields").size())
        assertEquals(0.8, result.getAsJsonObject("changes").get("colorBlue").asDouble)
    }

    @Test
    fun `guardedly appends and replaces expressive selected Launcher notes`() {
        val guard =
            """"expectedProjectName":"Writing Session","trackIndex":0,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedTrackPosition":0,"sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedPlayStartBeats":0,"expectedPlayStopBeats":4,"expectedLoopEnabled":true,"expectedLoopStartBeats":0,"expectedLoopLengthBeats":4,"expectedColorRed":0.25,"expectedColorGreen":0.5,"expectedColorBlue":0.75,"expectedShuffleEnabled":false,"expectedAccentNormalized":0.5,"expectedLaunchQuantization":"default","expectedUseLoopStartAsQuantizationReference":false,"expectedLaunchLegato":true,"expectedLaunchMode":"default","expectedNoteGridStepSizeBeats":0.25,"expectedObservedNoteCount":2,"expectedNotesTruncated":false"""
        val appended = parse(router.handle(
            """{"id":1071,"method":"launcher_clip_write_notes","params":{$guard,"stepSizeBeats":0.25,"writeMode":"append","defaultVelocity":96,"defaultChannel":2,"notes":[[0.5,67,0.5]],"noteExpressions":[{"noteIndex":0,"chance":0.75,"pressure":0.6}]}}""",
        ))
        assertTrue(appended.get("ok").asBoolean, appended.toString())
        assertEquals(ClipTarget.LAUNCHER, clipCommands.lastLauncherWriteRequest?.target)
        assertFalse(checkNotNull(clipCommands.lastLauncherWriteRequest).replaceExisting)
        assertEquals(2, clipCommands.lastLauncherWriteRequest?.notes?.single()?.step)
        assertEquals(96, clipCommands.lastLauncherWriteRequest?.notes?.single()?.velocity)
        assertEquals(2, clipCommands.lastLauncherWriteRequest?.notes?.single()?.channel)
        assertEquals(
            NoteExpression(chance = 0.75, pressure = 0.6),
            clipCommands.lastLauncherWriteRequest?.notes?.single()?.expression,
        )
        assertEquals(false, clipCommands.lastLauncherWriteConfirmClearAllNotes)
        val appendResult = appended.getAsJsonObject("result")
        assertEquals("track-piano", appendResult.get("channelId").asString)
        assertEquals("append", appendResult.get("writeMode").asString)
        assertTrue(appendResult.get("destinationCellsVerifiedEmpty").asBoolean)
        assertFalse(appendResult.get("noteGridChanged").asBoolean)

        val replaced = parse(router.handle(
            """{"id":1072,"method":"launcher_clip_write_notes","params":{$guard,"stepSizeBeats":0.5,"writeMode":"replace_all","confirmClearAllNotes":true,"notes":[[0,72,1,110,0]]}}""",
        ))
        assertTrue(replaced.get("ok").asBoolean, replaced.toString())
        assertTrue(checkNotNull(clipCommands.lastLauncherWriteRequest).replaceExisting)
        assertEquals(0.5, clipCommands.lastLauncherWriteRequest?.stepSizeBeats)
        assertEquals(true, clipCommands.lastLauncherWriteConfirmClearAllNotes)
        val replaceResult = replaced.getAsJsonObject("result")
        assertEquals("replace_all", replaceResult.get("writeMode").asString)
        assertTrue(replaceResult.get("noteGridChanged").asBoolean)
        assertTrue(replaceResult.get("clearAllNotesConfirmed").asBoolean)
        assertEquals("all_notes_in_grid", replaceResult.get("officialClearStepsScope").asString)
    }

    @Test
    fun `rejects unsafe selected Launcher batch note writes`() {
        val guard =
            """"expectedProjectName":"Writing Session","trackIndex":0,"expectedChannelId":"track-piano","expectedTrackName":"Piano","expectedTrackPosition":0,"sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedPlayStartBeats":0,"expectedPlayStopBeats":4,"expectedLoopEnabled":true,"expectedLoopStartBeats":0,"expectedLoopLengthBeats":4,"expectedColorRed":0.25,"expectedColorGreen":0.5,"expectedColorBlue":0.75,"expectedShuffleEnabled":false,"expectedAccentNormalized":0.5,"expectedLaunchQuantization":"default","expectedUseLoopStartAsQuantizationReference":false,"expectedLaunchLegato":true,"expectedLaunchMode":"default","expectedNoteGridStepSizeBeats":0.25,"expectedObservedNoteCount":2,"expectedNotesTruncated":false"""
        listOf(
            """{"id":1073,"method":"launcher_clip_write_notes","params":{$guard,"stepSizeBeats":0.25,"writeMode":"append","notes":[[0,60,1]]}}""" to "invalid_state",
            """{"id":1074,"method":"launcher_clip_write_notes","params":{$guard,"stepSizeBeats":0.25,"writeMode":"append","notes":[[0.5,67,1],[0.5,67,0.5]]}}""" to "invalid_params",
            """{"id":1075,"method":"launcher_clip_write_notes","params":{$guard,"stepSizeBeats":0.5,"writeMode":"append","notes":[[0.5,67,1]]}}""" to "invalid_params",
            """{"id":1076,"method":"launcher_clip_write_notes","params":{$guard,"stepSizeBeats":0.25,"writeMode":"replace_all","notes":[[0,72,1]]}}""" to "invalid_params",
            """{"id":1077,"method":"launcher_clip_write_notes","params":{$guard,"stepSizeBeats":0.25,"writeMode":"replace_all","confirmClearAllNotes":false,"notes":[[0,72,1]]}}""" to "invalid_params",
            """{"id":1078,"method":"launcher_clip_write_notes","params":{$guard,"stepSizeBeats":0.25,"writeMode":"append","confirmClearAllNotes":true,"notes":[[0.5,67,1]]}}""" to "invalid_params",
            """{"id":1079,"method":"launcher_clip_write_notes","params":{${guard.replace("\"expectedObservedNoteCount\":2", "\"expectedObservedNoteCount\":3")},"stepSizeBeats":0.25,"writeMode":"append","notes":[[0.5,67,1]]}}""" to "invalid_state",
            """{"id":1080,"method":"launcher_clip_write_notes","params":{${guard.replace("track-piano", "old-track")},"stepSizeBeats":0.25,"writeMode":"append","notes":[[0.5,67,1]]}}""" to "invalid_state",
        ).forEach { (request, expectedCode) ->
            val response = parse(router.handle(request))
            assertEquals(expectedCode, response.getAsJsonObject("error").get("code").asString, response.toString())
        }
    }

    @Test
    fun `duplicates whole guarded Launcher Clip content`() {
        val response = parse(router.handle(
            """{"id":1121,"method":"clip_duplicate_launcher_content","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedPlayStartBeats":0,"expectedPlayStopBeats":4,"expectedLoopStartBeats":0,"expectedLoopLengthBeats":4,"expectedObservedNoteCount":2,"expectedNotesTruncated":false,"confirmDuplicateContent":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(1, clipCommands.duplicateContentCount)
        val result = response.getAsJsonObject("result")
        assertEquals("whole_clip", result.get("contentScope").asString)
        assertEquals(4.0, result.get("previousLoopLengthBeats").asDouble)
        assertTrue(result.get("verificationRequired").asBoolean)
        assertTrue(result.get("refreshRequired").asBoolean)
    }

    @Test
    fun `rejects stale or unconfirmed Launcher Clip content duplication`() {
        val staleRange = parse(router.handle(
            """{"id":1122,"method":"clip_duplicate_launcher_content","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedPlayStartBeats":0,"expectedPlayStopBeats":4,"expectedLoopStartBeats":0,"expectedLoopLengthBeats":8,"expectedObservedNoteCount":2,"expectedNotesTruncated":false,"confirmDuplicateContent":true}}""",
        ))
        val staleNotes = parse(router.handle(
            """{"id":1123,"method":"clip_duplicate_launcher_content","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedPlayStartBeats":0,"expectedPlayStopBeats":4,"expectedLoopStartBeats":0,"expectedLoopLengthBeats":4,"expectedObservedNoteCount":3,"expectedNotesTruncated":false,"confirmDuplicateContent":true}}""",
        ))
        val denied = parse(router.handle(
            """{"id":1124,"method":"clip_duplicate_launcher_content","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedPlayStartBeats":0,"expectedPlayStopBeats":4,"expectedLoopStartBeats":0,"expectedLoopLengthBeats":4,"expectedObservedNoteCount":2,"expectedNotesTruncated":false,"confirmDuplicateContent":false}}""",
        ))
        assertEquals("invalid_state", staleRange.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", staleNotes.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", denied.getAsJsonObject("error").get("code").asString)
        assertEquals(0, clipCommands.duplicateContentCount)
    }

    @Test
    fun `rejects empty unsafe or stale launcher clip property updates`() {
        val empty = parse(router.handle(
            """{"id":108,"method":"clip_set_launcher_properties","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse"}}""",
        ))
        val invalidRange = parse(router.handle(
            """{"id":109,"method":"clip_set_launcher_properties","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","accentNormalized":1.1}}""",
        ))
        val invalidPlayRange = parse(router.handle(
            """{"id":110,"method":"clip_set_launcher_properties","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","playStartBeats":4,"playStopBeats":4}}""",
        ))
        val stale = parse(router.handle(
            """{"id":111,"method":"clip_set_launcher_properties","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Old Verse","loopEnabled":false}}""",
        ))
        val partialColor = parse(router.handle(
            """{"id":1111,"method":"clip_set_launcher_properties","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","colorRed":0.5}}""",
        ))
        assertEquals("invalid_params", empty.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", invalidRange.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", invalidPlayRange.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", partialColor.getAsJsonObject("error").get("code").asString)
        assertNull(clipCommands.lastPropertiesRequest)
    }

    @Test
    fun `clears and moves observed launcher notes with exact guards`() {
        val response = parse(router.handle(
            """{"id":112,"method":"clip_edit_launcher_notes","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","stepSizeBeats":0.25,"clearNotes":[{"startBeat":0,"pitch":60}],"moveNotes":[{"sourceStartBeat":0.25,"sourcePitch":64,"destinationStartBeat":1,"destinationPitch":65}]}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            ClipNoteEditRequest(
                stepSizeBeats = 0.25,
                clearNotes = listOf(ClipNoteAddress(0, 60, 0)),
                moveNotes = listOf(ClipNoteMove(1, 64, 4, 65, 0)),
            ),
            clipCommands.lastNoteEditRequest,
        )
        val result = response.getAsJsonObject("result")
        assertEquals(1, result.get("clearedNoteCount").asInt)
        assertEquals(1, result.get("movedNoteCount").asInt)
        assertEquals(0, result.get("updatedNoteCount").asInt)
    }

    @Test
    fun `updates observed launcher note duration velocity and expressions`() {
        val response = parse(router.handle(
            """{"id":117,"method":"clip_edit_launcher_notes","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","stepSizeBeats":0.25,"updateNotes":[{"startBeat":0.25,"pitch":64,"durationBeats":0.5,"velocityNormalized":0.5,"releaseVelocityNormalized":0.4,"velocitySpread":0.2,"pan":-0.25,"timbre":0.3,"pressure":0.6,"gain":0.7,"transpose":12,"chance":0.4,"chanceEnabled":false,"occurrence":"fill","occurrenceEnabled":true,"recurrenceLength":4,"recurrenceMask":5,"recurrenceEnabled":false,"repeatCount":2,"repeatCurve":-0.1,"repeatVelocityEnd":0.2,"repeatVelocityCurve":0.3,"repeatEnabled":true,"muted":true}]}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            ClipNoteEditRequest(
                stepSizeBeats = 0.25,
                clearNotes = emptyList(),
                moveNotes = emptyList(),
                updateNotes = listOf(
                    ClipNoteUpdate(
                        address = ClipNoteAddress(1, 64, 0),
                        durationBeats = 0.5,
                        velocityNormalized = 0.5,
                        expression = NoteExpression(
                            releaseVelocityNormalized = 0.4,
                            velocitySpread = 0.2,
                            pan = -0.25,
                            timbre = 0.3,
                            pressure = 0.6,
                            gain = 0.7,
                            transpose = 12.0,
                            chance = 0.4,
                            occurrence = "FILL",
                            recurrenceLength = 4,
                            recurrenceMask = 5,
                            repeatCount = 2,
                            repeatCurve = -0.1,
                            repeatVelocityEnd = 0.2,
                            repeatVelocityCurve = 0.3,
                            muted = true,
                        ),
                        chanceEnabled = false,
                        occurrenceEnabled = true,
                        recurrenceEnabled = false,
                        repeatEnabled = true,
                    ),
                ),
            ),
            clipCommands.lastNoteEditRequest,
        )
        assertEquals(1, response.getAsJsonObject("result").get("updatedNoteCount").asInt)
    }

    @Test
    fun `transposes and quantizes entire guarded launcher clip`() {
        val response = parse(router.handle(
            """{"id":123,"method":"clip_transform_launcher","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedStepSizeBeats":0.25,"expectedObservedNoteCount":2,"expectedNotesTruncated":false,"transposeSemitones":12,"quantizeAmount":0.75,"confirmTransform":true}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        assertEquals(
            LauncherClipTransformRequest(0.25, 12, 0.75),
            clipCommands.lastTransformRequest,
        )
        val result = response.getAsJsonObject("result")
        assertTrue(result.get("entireClip").asBoolean)
        assertTrue(result.get("noteLengthsPreservedByQuantize").asBoolean)
        assertTrue(result.get("noteSnapshotMayBeWindowed").asBoolean)
        assertTrue(result.get("refreshRequired").asBoolean)
    }

    @Test
    fun `rejects unconfirmed no-op invalid and stale launcher clip transforms`() {
        listOf(
            """{"id":124,"method":"clip_transform_launcher","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedStepSizeBeats":0.25,"expectedObservedNoteCount":2,"expectedNotesTruncated":false,"transposeSemitones":12,"confirmTransform":false}}""",
            """{"id":125,"method":"clip_transform_launcher","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedStepSizeBeats":0.25,"expectedObservedNoteCount":2,"expectedNotesTruncated":false,"transposeSemitones":0,"confirmTransform":true}}""",
            """{"id":126,"method":"clip_transform_launcher","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedStepSizeBeats":0.25,"expectedObservedNoteCount":2,"expectedNotesTruncated":false,"quantizeAmount":0,"confirmTransform":true}}""",
            """{"id":127,"method":"clip_transform_launcher","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedStepSizeBeats":0.25,"expectedObservedNoteCount":2,"expectedNotesTruncated":false,"confirmTransform":true}}""",
        ).forEach { request ->
            val response = parse(router.handle(request))
            assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        }
        listOf(
            """{"id":128,"method":"clip_transform_launcher","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedStepSizeBeats":0.5,"expectedObservedNoteCount":2,"expectedNotesTruncated":false,"transposeSemitones":1,"confirmTransform":true}}""",
            """{"id":129,"method":"clip_transform_launcher","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","expectedStepSizeBeats":0.25,"expectedObservedNoteCount":3,"expectedNotesTruncated":false,"transposeSemitones":1,"confirmTransform":true}}""",
        ).forEach { request ->
            val response = parse(router.handle(request))
            assertEquals("invalid_state", response.getAsJsonObject("error").get("code").asString)
        }
        assertNull(clipCommands.lastTransformRequest)
    }

    @Test
    fun `rejects unsafe invalid stale and duplicate launcher note updates`() {
        listOf(
            """{"id":118,"method":"clip_edit_launcher_notes","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","stepSizeBeats":0.25,"updateNotes":[{"startBeat":0.25,"pitch":64}]}}""",
            """{"id":119,"method":"clip_edit_launcher_notes","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","stepSizeBeats":0.25,"updateNotes":[{"startBeat":0.25,"pitch":64,"velocityNormalized":1.01}]}}""",
            """{"id":120,"method":"clip_edit_launcher_notes","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","stepSizeBeats":0.25,"updateNotes":[{"startBeat":0.25,"pitch":64,"recurrenceLength":4}]}}""",
            """{"id":121,"method":"clip_edit_launcher_notes","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","stepSizeBeats":0.25,"clearNotes":[{"startBeat":0.25,"pitch":64}],"updateNotes":[{"startBeat":0.25,"pitch":64,"muted":true}]}}""",
        ).forEach { request ->
            val response = parse(router.handle(request))
            assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        }
        val stale = parse(router.handle(
            """{"id":122,"method":"clip_edit_launcher_notes","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","stepSizeBeats":0.25,"updateNotes":[{"startBeat":0.25,"pitch":61,"muted":true}]}}""",
        ))
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertNull(clipCommands.lastNoteEditRequest)
    }

    @Test
    fun `rejects missing occupied and grid-mismatched launcher note edits`() {
        val missing = parse(router.handle(
            """{"id":113,"method":"clip_edit_launcher_notes","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","stepSizeBeats":0.25,"clearNotes":[{"startBeat":0,"pitch":61}]}}""",
        ))
        val occupied = parse(router.handle(
            """{"id":114,"method":"clip_edit_launcher_notes","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","stepSizeBeats":0.25,"moveNotes":[{"sourceStartBeat":0.25,"sourcePitch":64,"destinationStartBeat":0,"destinationPitch":60}]}}""",
        ))
        val mismatchedGrid = parse(router.handle(
            """{"id":115,"method":"clip_edit_launcher_notes","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","stepSizeBeats":0.5,"clearNotes":[{"startBeat":0,"pitch":60}]}}""",
        ))
        val empty = parse(router.handle(
            """{"id":116,"method":"clip_edit_launcher_notes","params":{"trackIndex":0,"expectedChannelId":"track-piano","sceneIndex":2,"expectedSceneName":"Chorus","expectedClipName":"Verse","stepSizeBeats":0.25}}""",
        ))
        assertEquals("invalid_state", missing.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", occupied.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", mismatchedGrid.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", empty.getAsJsonObject("error").get("code").asString)
        assertNull(clipCommands.lastNoteEditRequest)
    }

    @Test
    fun `executes validated transport commands`() {
        assertTrue(parse(router.handle("""{"id":8,"method":"transport_play"}""")).get("ok").asBoolean)
        assertTrue(parse(router.handle("""{"id":9,"method":"transport_stop"}""")).get("ok").asBoolean)
        assertTrue(parse(router.handle("""{"id":10,"method":"transport_set_tempo","params":{"bpm":129.5}}""")).get("ok").asBoolean)
        assertTrue(parse(router.handle("""{"id":11,"method":"transport_set_position","params":{"positionBeats":32.0}}""")).get("ok").asBoolean)
        assertEquals(1, transportCommands.playCount)
        assertEquals(1, transportCommands.stopCount)
        assertEquals(129.5, transportCommands.tempo)
        assertEquals(32.0, transportCommands.positionBeats)
    }

    @Test
    fun `continues restarts and jumps guarded official Transport playback`() {
        val guard =
            """"expectedPlaying":true,"expectedRecording":false,"expectedPositionBeats":16.5,"expectedPlayStartPositionBeats":0.0,"confirmNavigation":true"""
        val continued = parse(router.handle(
            """{"id":8111,"method":"transport_continue","params":{$guard}}""",
        ))
        val restarted = parse(router.handle(
            """{"id":8112,"method":"transport_restart","params":{$guard}}""",
        ))
        val jumped = parse(router.handle(
            """{"id":8113,"method":"transport_jump_to_play_start","params":{$guard}}""",
        ))
        listOf(continued, restarted, jumped).forEach { response ->
            assertTrue(response.get("ok").asBoolean)
            assertTrue(response.getAsJsonObject("result").get("recordingProtected").asBoolean)
            assertFalse(response.getAsJsonObject("result").get("projectContentModified").asBoolean)
            assertTrue(response.getAsJsonObject("result").get("observerRefreshPending").asBoolean)
        }
        assertEquals(1, transportCommands.continueCount)
        assertEquals(1, transportCommands.restartCount)
        assertEquals(1, transportCommands.jumpToPlayStartCount)
        assertEquals(
            TransportNavigationRequest(true, false, 16.5, 0.0),
            transportCommands.lastNavigationRequest,
        )
        assertTrue(restarted.getAsJsonObject("result").get("restartsFromPlayStartWhenAlreadyPlaying").asBoolean)
        assertEquals(0.0, jumped.getAsJsonObject("result").get("targetPositionBeats").asDouble)
    }

    @Test
    fun `rejects stale unconfirmed or recording Transport navigation`() {
        val commands = RecordingTransportCommands()
        fun navigationRouter(snapshot: TransportSnapshot) = CommandRouter(
            transportSnapshot = { snapshot },
            transportCommands = commands,
        )
        val stale = parse(navigationRouter(TransportSnapshot(
            playing = false,
            recording = false,
            positionBeats = 12.0,
            playStartPositionBeats = 4.0,
        )).handle(
            """{"id":8114,"method":"transport_continue","params":{"expectedPlaying":false,"expectedRecording":false,"expectedPositionBeats":11.0,"expectedPlayStartPositionBeats":4.0,"confirmNavigation":true}}""",
        ))
        val unconfirmed = parse(navigationRouter(TransportSnapshot()).handle(
            """{"id":8115,"method":"transport_restart","params":{"expectedPlaying":false,"expectedRecording":false,"expectedPositionBeats":0.0,"expectedPlayStartPositionBeats":0.0,"confirmNavigation":false}}""",
        ))
        val recording = parse(navigationRouter(TransportSnapshot(recording = true)).handle(
            """{"id":8116,"method":"transport_jump_to_play_start","params":{"expectedPlaying":false,"expectedRecording":false,"expectedPositionBeats":0.0,"expectedPlayStartPositionBeats":0.0,"confirmNavigation":true}}""",
        ))
        assertEquals("invalid_state", stale.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_params", unconfirmed.getAsJsonObject("error").get("code").asString)
        assertEquals("invalid_state", recording.getAsJsonObject("error").get("code").asString)
        assertEquals(0, commands.continueCount)
        assertEquals(0, commands.restartCount)
        assertEquals(0, commands.jumpToPlayStartCount)
    }

    @Test
    fun `parses compact note tuples and defaults`() {
        val response = parse(router.handle(
            """{"id":12,"method":"clip_write_notes","params":{"target":"launcher","stepSizeBeats":0.25,"replaceExisting":true,"defaultVelocity":96,"defaultChannel":2,"notes":[[0,60,0.5],[0.25,64,0.25,110,3]]}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        val request = clipCommands.lastRequest!!
        assertEquals(ClipTarget.LAUNCHER, request.target)
        assertEquals(0.25, request.stepSizeBeats)
        assertTrue(request.replaceExisting)
        assertEquals(
            listOf(
                MidiNoteEvent(step = 0, pitch = 60, velocity = 96, durationBeats = 0.5, channel = 2),
                MidiNoteEvent(step = 1, pitch = 64, velocity = 110, durationBeats = 0.25, channel = 3),
            ),
            request.notes,
        )
        assertEquals(2, response.getAsJsonObject("result").get("noteCount").asInt)
        assertEquals(0, response.getAsJsonObject("result").get("expressionCount").asInt)
    }

    @Test
    fun `parses sparse per-note expressions`() {
        val response = parse(router.handle(
            """{"id":121,"method":"clip_write_notes","params":{"target":"launcher","stepSizeBeats":0.25,"notes":[[0,60,0.5],[0.25,64,0.25]],"noteExpressions":[{"noteIndex":0,"chance":0.75,"occurrence":"fill","pressure":0.6,"timbre":-0.2},{"noteIndex":1,"recurrenceLength":4,"recurrenceMask":5,"repeatCount":3,"repeatCurve":-0.5,"muted":false}]}}""",
        ))

        assertTrue(response.get("ok").asBoolean)
        assertEquals(2, response.getAsJsonObject("result").get("expressionCount").asInt)
        assertEquals(
            NoteExpression(chance = 0.75, occurrence = "FILL", pressure = 0.6, timbre = -0.2),
            clipCommands.lastRequest!!.notes[0].expression,
        )
        assertEquals(
            NoteExpression(
                recurrenceLength = 4,
                recurrenceMask = 5,
                repeatCount = 3,
                repeatCurve = -0.5,
                muted = false,
            ),
            clipCommands.lastRequest!!.notes[1].expression,
        )
    }

    @Test
    fun `rejects malformed per-note expressions before writing`() {
        val requests = listOf(
            """{"id":122,"method":"clip_write_notes","params":{"target":"launcher","stepSizeBeats":0.25,"notes":[[0,60,0.5]],"noteExpressions":[{"noteIndex":0,"chance":1.1}]}}""",
            """{"id":123,"method":"clip_write_notes","params":{"target":"launcher","stepSizeBeats":0.25,"notes":[[0,60,0.5]],"noteExpressions":[{"noteIndex":0,"pressure":0.2},{"noteIndex":0,"gain":0.4}]}}""",
            """{"id":124,"method":"clip_write_notes","params":{"target":"launcher","stepSizeBeats":0.25,"notes":[[0,60,0.5]],"noteExpressions":[{"noteIndex":0,"recurrenceLength":4}]}}""",
            """{"id":125,"method":"clip_write_notes","params":{"target":"launcher","stepSizeBeats":0.25,"notes":[[0,60,0.5]],"noteExpressions":[{"noteIndex":0,"unknown":true}]}}""",
            """{"id":126,"method":"clip_write_notes","params":{"target":"launcher","stepSizeBeats":0.25,"notes":[[0,60,0.5]],"noteExpressions":[{"noteIndex":1,"muted":true}]}}""",
            """{"id":127,"method":"clip_write_notes","params":{"target":"launcher","stepSizeBeats":0.25,"notes":[[0,60,0.5]],"noteExpressions":[{"noteIndex":0}]}}""",
        )

        requests.forEach { request ->
            val response = parse(router.handle(request))
            assertFalse(response.get("ok").asBoolean)
            assertEquals("invalid_params", response.getAsJsonObject("error").get("code").asString)
        }
        assertNull(clipCommands.lastRequest)
    }

    @Test
    fun `rejects unsafe transport and note values`() {
        val tempo = parse(router.handle("""{"id":13,"method":"transport_set_tempo","params":{"bpm":10}}"""))
        val position = parse(router.handle("""{"id":14,"method":"transport_set_position","params":{"positionBeats":-1}}"""))
        val note = parse(router.handle(
            """{"id":15,"method":"clip_write_notes","params":{"target":"launcher","stepSizeBeats":0.25,"notes":[[0.1,60,0.5]]}}""",
        ))
        assertFalse(tempo.get("ok").asBoolean)
        assertEquals("invalid_params", tempo.getAsJsonObject("error").get("code").asString)
        assertFalse(position.get("ok").asBoolean)
        assertEquals("invalid_params", position.getAsJsonObject("error").get("code").asString)
        assertFalse(note.get("ok").asBoolean)
        assertEquals("invalid_params", note.getAsJsonObject("error").get("code").asString)
        assertNull(transportCommands.tempo)
        assertNull(transportCommands.positionBeats)
        assertNull(clipCommands.lastRequest)
    }

    @Test
    fun `rejects note writes when target clip is not selected`() {
        val noSelectionRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            clipSelectionSnapshot = { ClipSelectionSnapshot() },
            clipCommands = clipCommands,
        )
        val response = parse(noSelectionRouter.handle(
            """{"id":16,"method":"clip_write_notes","params":{"target":"arranger","stepSizeBeats":0.25,"notes":[[0,60,1]]}}""",
        ))
        assertFalse(response.get("ok").asBoolean)
        assertEquals("invalid_state", response.getAsJsonObject("error").get("code").asString)
        assertNull(clipCommands.lastRequest)
    }

    @Test
    fun `unknown methods return structured errors`() {
        val response = parse(router.handle("""{"id":17,"method":"missing"}"""))
        assertFalse(response.get("ok").asBoolean)
        assertEquals("method_not_found", response.getAsJsonObject("error").get("code").asString)
    }

    private fun completeTrackHierarchySnapshot(): ProjectSnapshot {
        val template = projectSnapshot.tracks[1]
        fun track(
            index: Int,
            channelId: String,
            name: String,
            parentChannelId: String?,
            isGroup: Boolean = false,
        ) = template.copy(
            index = index,
            position = index,
            observedBankIndex = index,
            channelIndex = index + 1,
            channelId = channelId,
            name = name,
            isGroup = isGroup,
            isGroupExpanded = isGroup,
            parentChannelId = parentChannelId,
            parentName = if (parentChannelId == null) null else "Band",
        )
        return projectSnapshot.copy(
            totalTrackCount = 4,
            trackScrollPosition = 0,
            tracksBeforeWindow = false,
            tracksAfterWindow = false,
            tracksTruncated = false,
            tracks = listOf(
                track(0, "group-band", "Band", null, isGroup = true),
                track(1, "track-bass", "Bass", "group-band"),
                track(2, "track-drums", "Drums", "group-band"),
                track(3, "track-piano", "Piano", null),
            ),
        )
    }

    private fun completeSceneBatchOrder(): List<SceneBatchItemRequest> = listOf(
        SceneBatchItemRequest(0, "Intro", 1, 0.9f, 0.2f, 0.1f),
        SceneBatchItemRequest(1, "Verse", 2, 0.2f, 0.7f, 0.3f),
        SceneBatchItemRequest(2, "Chorus", 3, 0.1f, 0.5f, 0.9f),
        SceneBatchItemRequest(3, "Outro", 0, 0.6f, 0.4f, 0.2f),
    )

    private fun completeSceneInventorySnapshot(): ProjectSnapshot = projectSnapshot.copy(
        totalSceneCount = 4,
        sceneScrollPosition = 0,
        scenesBeforeWindow = false,
        scenesAfterWindow = false,
        scenesTruncated = false,
        scenes = completeSceneBatchOrder().map { item ->
            ProjectSceneSnapshot(
                observedBankIndex = item.sceneIndex,
                position = item.sceneIndex,
                name = item.expectedName,
                clipCount = item.expectedClipCount,
                colorRed = item.expectedColorRed,
                colorGreen = item.expectedColorGreen,
                colorBlue = item.expectedColorBlue,
            )
        },
    )

    private fun sceneBatchGuard(
        sourceSceneIndices: String,
        destinationSceneIndex: Int,
        placement: String,
    ): String =
        """"expectedProjectName":"Writing Session","expectedTotalSceneCount":4,"expectedSceneOrder":[{"sceneIndex":0,"name":"Intro","clipCount":1,"colorRed":0.9,"colorGreen":0.2,"colorBlue":0.1},{"sceneIndex":1,"name":"Verse","clipCount":2,"colorRed":0.2,"colorGreen":0.7,"colorBlue":0.3},{"sceneIndex":2,"name":"Chorus","clipCount":3,"colorRed":0.1,"colorGreen":0.5,"colorBlue":0.9},{"sceneIndex":3,"name":"Outro","clipCount":0,"colorRed":0.6,"colorGreen":0.4,"colorBlue":0.2}],"sourceSceneIndices":$sourceSceneIndices,"destinationSceneIndex":$destinationSceneIndex,"placement":"$placement""""

    private fun parse(json: String) = JsonParser.parseString(json).asJsonObject

    private class RecordingTransportCommands : TransportCommands {
        var playCount = 0
        var continueCount = 0
        var restartCount = 0
        var jumpToPlayStartCount = 0
        var stopCount = 0
        var recordCount = 0
        var tempo: Double? = null
        var positionBeats: Double? = null
        var lastSettings: TransportSettingsRequest? = null
        var lastAutomationWrite: AutomationWriteSettingsRequest? = null
        var lastRecordingQuantization: RecordingQuantizationSettingsRequest? = null
        var audioEngineActive: Boolean? = null
        var lastNavigationRequest: TransportNavigationRequest? = null
        override fun play() { playCount++ }
        override fun continuePlayback(request: TransportNavigationRequest) {
            continueCount++
            lastNavigationRequest = request
        }
        override fun restartPlayback(request: TransportNavigationRequest) {
            restartCount++
            lastNavigationRequest = request
        }
        override fun jumpToPlayStartPosition(request: TransportNavigationRequest) {
            jumpToPlayStartCount++
            lastNavigationRequest = request
        }
        override fun stop() { stopCount++ }
        override fun startRecording() { recordCount++ }
        override fun setTempo(bpm: Double) { tempo = bpm }
        override fun setPosition(positionBeats: Double) { this.positionBeats = positionBeats }
        override fun setSettings(request: TransportSettingsRequest) { lastSettings = request }
        override fun setAutomationWrite(request: AutomationWriteSettingsRequest) {
            lastAutomationWrite = request
        }
        override fun setRecordingQuantization(request: RecordingQuantizationSettingsRequest) {
            lastRecordingQuantization = request
        }
        override fun setAudioEngineActive(active: Boolean) { audioEngineActive = active }
    }

    private class RecordingClipCommands : ClipCommands {
        var lastRequest: ClipWriteRequest? = null
        var lastPropertiesRequest: ClipPropertiesUpdateRequest? = null
        var lastNoteEditRequest: ClipNoteEditRequest? = null
        var lastTransformRequest: LauncherClipTransformRequest? = null
        var duplicateContentCount = 0
        var lastLauncherWriteGuard: SelectedLauncherClipGuardRequest? = null
        var lastLauncherWriteRequest: ClipWriteRequest? = null
        var lastLauncherWriteConfirmClearAllNotes: Boolean? = null
        var lastArrangerShowRequest: SelectedArrangerClipGuardRequest? = null
        var lastArrangerDuplicateRequest: SelectedArrangerClipGuardRequest? = null
        var lastArrangerPropertiesGuard: SelectedArrangerClipGuardRequest? = null
        var lastArrangerPropertiesRequest: ClipPropertiesUpdateRequest? = null
        var lastArrangerNoteEditGuard: SelectedArrangerClipGuardRequest? = null
        var lastArrangerNoteEditRequest: ClipNoteEditRequest? = null
        var lastArrangerTransformGuard: SelectedArrangerClipGuardRequest? = null
        var lastArrangerTransformRequest: LauncherClipTransformRequest? = null
        var lastArrangerDuplicateContentRequest: SelectedArrangerClipGuardRequest? = null
        var lastArrangerWriteGuard: SelectedArrangerClipGuardRequest? = null
        var lastArrangerWriteRequest: ClipWriteRequest? = null
        var lastArrangerWriteConfirmClearAllNotes: Boolean? = null
        override fun writeNotes(request: ClipWriteRequest) {
            lastRequest = request
        }

        override fun setLauncherProperties(request: ClipPropertiesUpdateRequest) {
            lastPropertiesRequest = request
        }

        override fun editLauncherNotes(request: ClipNoteEditRequest) {
            lastNoteEditRequest = request
        }

        override fun transformLauncherClip(request: LauncherClipTransformRequest) {
            lastTransformRequest = request
        }

        override fun duplicateLauncherContent() {
            duplicateContentCount++
        }

        override fun writeSelectedLauncherNotes(
            guard: SelectedLauncherClipGuardRequest,
            request: ClipWriteRequest,
            confirmClearAllNotes: Boolean,
        ): String {
            lastLauncherWriteGuard = guard
            lastLauncherWriteRequest = request
            lastLauncherWriteConfirmClearAllNotes = confirmClearAllNotes
            return guard.expectedTrackChannelId
        }

        override fun showSelectedArrangerClipInEditor(request: SelectedArrangerClipGuardRequest): String {
            lastArrangerShowRequest = request
            return request.expectedTrackChannelId
        }

        override fun duplicateSelectedArrangerClipUnspecified(request: SelectedArrangerClipGuardRequest): String {
            lastArrangerDuplicateRequest = request
            return request.expectedTrackChannelId
        }

        override fun setSelectedArrangerProperties(
            guard: SelectedArrangerClipGuardRequest,
            request: ClipPropertiesUpdateRequest,
        ): String {
            lastArrangerPropertiesGuard = guard
            lastArrangerPropertiesRequest = request
            return guard.expectedTrackChannelId
        }

        override fun editSelectedArrangerNotes(
            guard: SelectedArrangerClipGuardRequest,
            request: ClipNoteEditRequest,
        ): String {
            lastArrangerNoteEditGuard = guard
            lastArrangerNoteEditRequest = request
            return guard.expectedTrackChannelId
        }

        override fun transformSelectedArrangerClip(
            guard: SelectedArrangerClipGuardRequest,
            request: LauncherClipTransformRequest,
        ): String {
            lastArrangerTransformGuard = guard
            lastArrangerTransformRequest = request
            return guard.expectedTrackChannelId
        }

        override fun duplicateSelectedArrangerContent(request: SelectedArrangerClipGuardRequest): String {
            lastArrangerDuplicateContentRequest = request
            return request.expectedTrackChannelId
        }

        override fun writeSelectedArrangerNotes(
            guard: SelectedArrangerClipGuardRequest,
            request: ClipWriteRequest,
            confirmClearAllNotes: Boolean,
        ): String {
            lastArrangerWriteGuard = guard
            lastArrangerWriteRequest = request
            lastArrangerWriteConfirmClearAllNotes = confirmClearAllNotes
            return guard.expectedTrackChannelId
        }
    }

    private class RecordingMasterRecordingCommands : MasterRecordingCommands {
        var startCount = 0
        var stopCount = 0

        override fun start() {
            startCount++
        }

        override fun stop() {
            stopCount++
        }
    }

    private class RecordingGrooveCommands : GrooveCommands {
        var lastSettings: GrooveSettingsRequest? = null

        override fun setSettings(request: GrooveSettingsRequest) {
            lastSettings = request
        }
    }

    private fun clipNoteSnapshot(
        step: Int,
        pitch: Int,
        chanceEnabled: Boolean = false,
        chance: Double = 1.0,
    ) = ClipNoteSnapshot(
        step = step,
        startBeat = step * 0.25,
        pitch = pitch,
        channel = 0,
        durationBeats = 0.25,
        velocityNormalized = 100.0 / 127.0,
        velocityMidi = 100,
        selected = false,
        releaseVelocityNormalized = 0.0,
        velocitySpread = 0.0,
        pan = 0.0,
        timbre = 0.0,
        pressure = 0.0,
        gain = 0.0,
        transpose = 0.0,
        chanceEnabled = chanceEnabled,
        chance = chance,
        occurrenceEnabled = false,
        occurrence = "ALWAYS",
        recurrenceEnabled = false,
        recurrenceLength = 1,
        recurrenceMask = 1,
        repeatEnabled = false,
        repeatCount = 0,
        repeatCurve = 0.0,
        repeatVelocityEnd = 0.0,
        repeatVelocityCurve = 0.0,
        muted = false,
    )

    private class RecordingMasterDeviceCommands : MasterDeviceCommands {
        var lastInsert: MasterDeviceInsertRequest? = null
        var lastReplace: MasterDeviceReplaceRequest? = null
        var lastFocus: MasterDeviceParameterFocusRequest? = null
        var lastRemoteControl: MasterDeviceRemoteControlUpdateRequest? = null
        var lastRemoteControlAutomation: MasterDeviceRemoteControlAutomationRequest? = null
        var lastDirectParameter: MasterDeviceDirectParameterUpdateRequest? = null
        var lastDirectParameterPage: MasterDeviceDirectParameterPageRequest? = null
        var lastPresetFilter: MasterDevicePresetFilterRequest? = null
        var lastPresetLoad: MasterDevicePresetLoadRequest? = null
        var lastNestedBankPage: MasterDeviceNestedBankPageRequest? = null
        var lastNestedDevicePage: MasterDeviceNestedDevicePageRequest? = null
        var lastNestedChannelMixer: MasterDeviceNestedChannelMixerUpdateRequest? = null
        var lastNestedDeviceInsert: MasterDeviceNestedDeviceInsertRequest? = null
        var lastNestedDeviceReplace: MasterDeviceNestedDeviceReplaceRequest? = null
        var lastNestedDeviceEnabled: MasterDeviceNestedDeviceEnabledUpdateRequest? = null
        var lastNestedDeviceDuplicate: MasterDeviceNestedDeviceAddressRequest? = null
        var lastNestedDeviceMove: MasterDeviceNestedDeviceMoveRequest? = null
        var lastNestedDeviceDelete: MasterDeviceNestedDeviceAddressRequest? = null
        var lastEnabled: MasterDeviceEnabledUpdateRequest? = null
        var lastUi: MasterDeviceUiUpdateRequest? = null
        var lastDuplicate: MasterDeviceAddressRequest? = null
        var lastMove: MasterDeviceMoveRequest? = null
        var lastDelete: MasterDeviceAddressRequest? = null

        override fun insertDevice(request: MasterDeviceInsertRequest): String {
            lastInsert = request
            return "master-main"
        }

        override fun replaceDevice(request: MasterDeviceReplaceRequest): String {
            lastReplace = request
            return "master-main"
        }

        override fun focusParameters(request: MasterDeviceParameterFocusRequest): String {
            lastFocus = request
            return "master-main"
        }

        override fun setRemoteControl(
            request: MasterDeviceRemoteControlUpdateRequest,
        ): DeviceRemoteControlUpdateResult {
            lastRemoteControl = request
            return DeviceRemoteControlUpdateResult("master-main", "Peak Limiter", "Mastering", "Gain")
        }

        override fun manageRemoteControlAutomation(
            request: MasterDeviceRemoteControlAutomationRequest,
        ): RemoteControlAutomationResult {
            lastRemoteControlAutomation = request
            return RemoteControlAutomationResult(
                "master-main",
                "Peak Limiter",
                "Mastering",
                request.expectedParameterName,
                request.expectedHasAutomation,
            )
        }

        override fun setDirectParameter(
            request: MasterDeviceDirectParameterUpdateRequest,
        ): DeviceDirectParameterUpdateResult {
            lastDirectParameter = request
            return DeviceDirectParameterUpdateResult("master-main", "Peak Limiter", "limiter-gain", "Gain")
        }

        override fun setDirectParameterPage(request: MasterDeviceDirectParameterPageRequest): String {
            lastDirectParameterPage = request
            return "master-main"
        }

        override fun setPresetFilter(request: MasterDevicePresetFilterRequest): String {
            lastPresetFilter = request
            return "master-main"
        }

        override fun loadPreset(request: MasterDevicePresetLoadRequest): String {
            lastPresetLoad = request
            return "master-main"
        }

        override fun setNestedBankPage(request: MasterDeviceNestedBankPageRequest): String {
            lastNestedBankPage = request
            return "master-main"
        }

        override fun setNestedDevicePage(request: MasterDeviceNestedDevicePageRequest): String {
            lastNestedDevicePage = request
            return "master-main"
        }

        override fun setNestedChannelMixer(
            request: MasterDeviceNestedChannelMixerUpdateRequest,
        ): DeviceNestedChannelMixerUpdateResult {
            lastNestedChannelMixer = request
            return DeviceNestedChannelMixerUpdateResult("master-main", "master-layer-1", "Master Layer")
        }

        override fun insertNestedDevice(request: MasterDeviceNestedDeviceInsertRequest): String {
            lastNestedDeviceInsert = request
            return "master-main"
        }

        override fun replaceNestedDevice(request: MasterDeviceNestedDeviceReplaceRequest): String {
            lastNestedDeviceReplace = request
            return "master-main"
        }

        override fun setNestedDeviceEnabled(request: MasterDeviceNestedDeviceEnabledUpdateRequest): String {
            lastNestedDeviceEnabled = request
            return "master-main"
        }

        override fun duplicateNestedDevice(request: MasterDeviceNestedDeviceAddressRequest): String {
            lastNestedDeviceDuplicate = request
            return "master-main"
        }

        override fun moveNestedDevice(request: MasterDeviceNestedDeviceMoveRequest): String {
            lastNestedDeviceMove = request
            return "master-main"
        }

        override fun deleteNestedDevice(request: MasterDeviceNestedDeviceAddressRequest) {
            lastNestedDeviceDelete = request
        }

        override fun setEnabled(request: MasterDeviceEnabledUpdateRequest): String {
            lastEnabled = request
            return "master-main"
        }

        override fun setUi(request: MasterDeviceUiUpdateRequest): String {
            lastUi = request
            return "master-main"
        }

        override fun duplicateDevice(request: MasterDeviceAddressRequest): String {
            lastDuplicate = request
            return "master-main"
        }

        override fun moveDevice(request: MasterDeviceMoveRequest) {
            lastMove = request
        }

        override fun deleteDevice(request: MasterDeviceAddressRequest) {
            lastDelete = request
        }
    }

    private class RecordingProjectCommands : ProjectCommands {
        var lastRequest: LauncherClipTargetRequest? = null
        var lastMixerRequest: TrackMixerUpdateRequest? = null
        var lastTrackNotesAudition: TrackNotesAuditionRequest? = null
        var lastTrackNotesAuditionStop: TrackNotesAuditionStopRequest? = null
        var lastTrackColor: TrackColorUpdateRequest? = null
        var lastTrackGroupExpanded: TrackGroupExpandedUpdateRequest? = null
        val trackUiRequests = mutableListOf<TrackUiNavigationRequest>()
        var lastTrackGroupEnter: TrackGroupEnterRequest? = null
        var lastTrackGroupParentNavigation: TrackGroupParentNavigationRequest? = null
        var lastMixerBatch: List<TrackMixerUpdateRequest>? = null
        var lastPerformanceRouting: TrackPerformanceRoutingUpdateRequest? = null
        var lastSendRequest: TrackSendUpdateRequest? = null
        var lastDeviceInsert: DeviceInsertRequest? = null
        var lastDeviceReplace: DeviceReplaceRequest? = null
        var lastDeviceParameterFocus: DeviceParameterFocusRequest? = null
        var lastDeviceRemoteControl: DeviceRemoteControlUpdateRequest? = null
        var lastDeviceRemoteControlAutomation: DeviceRemoteControlAutomationRequest? = null
        var lastDeviceDirectParameter: DeviceDirectParameterUpdateRequest? = null
        var lastDeviceDirectParameterPage: DeviceDirectParameterPageRequest? = null
        var lastDevicePresetFilter: DevicePresetFilterRequest? = null
        var lastDevicePresetLoad: DevicePresetLoadRequest? = null
        var lastDeviceNestedBankPage: DeviceNestedBankPageRequest? = null
        var lastDeviceNestedDevicePage: DeviceNestedDevicePageRequest? = null
        var lastDeviceNestedChannelMixer: DeviceNestedChannelMixerUpdateRequest? = null
        var lastNestedDeviceParameterFocus: NestedDeviceParameterFocusRequest? = null
        var lastNestedDeviceRemoteControl: NestedDeviceRemoteControlUpdateRequest? = null
        var lastNestedDeviceRemoteControlAutomation: NestedDeviceRemoteControlAutomationRequest? = null
        var lastNestedDeviceDirectParameter: NestedDeviceDirectParameterUpdateRequest? = null
        var lastNestedDeviceDirectParameterPage: NestedDeviceDirectParameterPageRequest? = null
        var lastNestedDevicePresetFilter: NestedDevicePresetFilterRequest? = null
        var lastNestedDevicePresetLoad: NestedDevicePresetLoadRequest? = null
        var lastNestedDeviceCopyToChain: NestedDeviceCrossChainTransferRequest? = null
        var lastNestedDeviceMoveToChain: NestedDeviceCrossChainTransferRequest? = null
        var lastTopLevelDeviceCopyToChain: TopLevelDeviceCrossChainTransferRequest? = null
        var lastTopLevelDeviceMoveToChain: TopLevelDeviceCrossChainTransferRequest? = null
        var lastTopLevelDeviceBatchMove: TopLevelDeviceBatchMoveRequest? = null
        var lastDeviceActiveChain: DeviceActiveChainUpdateRequest? = null
        var lastNestedDeviceActiveChain: NestedDeviceActiveChainUpdateRequest? = null
        var lastNestedDeviceUi: NestedDeviceUiUpdateRequest? = null
        var lastNestedDeviceInsert: DeviceNestedDeviceInsertRequest? = null
        var lastNestedDeviceReplace: DeviceNestedDeviceReplaceRequest? = null
        var lastNestedDeviceEnabled: DeviceNestedDeviceEnabledUpdateRequest? = null
        var lastNestedDeviceDuplicate: DeviceNestedDeviceAddressRequest? = null
        var lastNestedDeviceMove: DeviceNestedDeviceMoveRequest? = null
        var lastNestedDeviceDelete: DeviceNestedDeviceAddressRequest? = null
        var lastPopupBrowserOpen: PopupBrowserContextGuard? = null
        var lastPopupBrowserContentType: PopupBrowserContentTypeRequest? = null
        var lastPopupBrowserFilter: PopupBrowserFilterRequest? = null
        var lastPopupBrowserPage: PopupBrowserPageRequest? = null
        var lastPopupBrowserResult: PopupBrowserResultRequest? = null
        var lastPopupBrowserAudition: PopupBrowserAuditionRequest? = null
        var lastPopupBrowserCommit: PopupBrowserCommitRequest? = null
        var lastPopupBrowserCancel: PopupBrowserContextGuard? = null
        var lastDeviceEnabled: DeviceEnabledUpdateRequest? = null
        var lastDeviceUi: DeviceUiUpdateRequest? = null
        var lastApplicationAction: ApplicationActionInvokeRequest? = null
        var lastDeviceDuplicate: DeviceAddressRequest? = null
        var lastDeviceMove: DeviceMoveRequest? = null
        var lastDeviceDelete: DeviceAddressRequest? = null
        var undoCount = 0
        var redoCount = 0
        var trackPageStartIndex: Int? = null
        var lastMasterMixer: MasterMixerUpdateRequest? = null
        var lastMasterColor: MasterColorUpdateRequest? = null
        var scenePageStartIndex: Int? = null
        var lastProjectCue: ProjectCueUpdateRequest? = null
        var lastProjectTrackStateClear: ProjectTrackStateClearRequest? = null
        var createCueMarkerCount = 0
        var lastCueMarkerRename: CueMarkerRenameRequest? = null
        var lastCueMarkerMove: CueMarkerMoveRequest? = null
        var lastCueMarkerLaunch: CueMarkerLaunchRequest? = null
        var lastCueMarkerDelete: CueMarkerAddressRequest? = null
        var lastTrackCreate: TrackCreateRequest? = null
        var lastTrackRename: TrackRenameRequest? = null
        var lastTrackDuplicate: TrackAddressRequest? = null
        var lastTrackMove: TrackMoveRequest? = null
        var lastTrackBatchMove: TrackBatchMoveRequest? = null
        var lastTrackBatchCopy: TrackBatchCopyRequest? = null
        var lastTrackDelete: TrackAddressRequest? = null
        var lastSceneCreate: SceneBatchCreateRequest? = null
        var sceneFromPlayingClipsCount = 0
        var lastSceneSelectInEditor: SceneTargetRequest? = null
        var lastSceneShowInEditor: SceneTargetRequest? = null
        var lastSceneRename: SceneRenameRequest? = null
        var lastSceneColor: SceneColorUpdateRequest? = null
        var lastSceneDuplicate: SceneTargetRequest? = null
        var lastSceneMove: SceneMoveRequest? = null
        var lastSceneBatchCopy: SceneBatchTransferRequest? = null
        var lastSceneBatchMove: SceneBatchTransferRequest? = null
        var lastSceneDelete: SceneTargetRequest? = null
        var lastSceneLaunch: SceneLaunchRequest? = null
        var lastClipLaunch: LauncherClipLaunchRequest? = null
        var lastSceneLaunchRelease: SceneLaunchReleaseRequest? = null
        var lastClipLaunchRelease: LauncherClipAddressRequest? = null
        var lastTrackLastClipLaunch: TrackLastLauncherClipLaunchRequest? = null
        var lastTrackLauncherStop: TrackLauncherStopRequest? = null
        var lastClipRecord: LauncherClipRecordRequest? = null
        var lastSlotSelect: LauncherSlotTargetRequest? = null
        var lastSlotShowInEditor: LauncherSlotTargetRequest? = null
        var lastClipCreateAtOrAfter: LauncherClipCreateAtOrAfterRequest? = null
        var lastClipRecordAtOrAfter: LauncherClipRecordAtOrAfterRequest? = null
        var lastAbsoluteSlotSelect: LauncherAbsoluteSlotSelectRequest? = null
        var lastClipDuplicateUnspecified: LauncherClipDuplicateUnspecifiedRequest? = null
        var lastClipCopy: LauncherClipTransferRequest? = null
        var lastClipMove: LauncherClipTransferRequest? = null
        var lastClipDelete: LauncherClipDeleteRequest? = null
        var lastClipColor: LauncherClipColorUpdateRequest? = null
        var stopLauncherCount = 0
        var lastLauncherStop: LauncherStopRequest? = null
        var returnAllToArrangementCount = 0
        var lastArrangementReturn: TrackAddressRequest? = null

        override fun invokeApplicationAction(request: ApplicationActionInvokeRequest): ApplicationActionSnapshot {
            lastApplicationAction = request
            return ApplicationActionSnapshot(
                request.actionId,
                request.expectedName,
                request.expectedCategoryId,
                request.expectedCategoryName,
                request.expectedMenuItemText,
            )
        }

        override fun undo() {
            undoCount++
        }

        override fun redo() {
            redoCount++
        }

        override fun setTrackBankPage(startIndex: Int) {
            trackPageStartIndex = startIndex
        }

        override fun setMasterMixer(request: MasterMixerUpdateRequest): String {
            lastMasterMixer = request
            return "master-main"
        }

        override fun setMasterColor(request: MasterColorUpdateRequest): String {
            lastMasterColor = request
            return "master-main"
        }

        override fun setSceneBankPage(startIndex: Int) {
            scenePageStartIndex = startIndex
        }

        override fun setProjectCue(request: ProjectCueUpdateRequest) {
            lastProjectCue = request
        }

        override fun clearProjectTrackStates(request: ProjectTrackStateClearRequest) {
            lastProjectTrackStateClear = request
        }

        override fun createCueMarker() {
            createCueMarkerCount++
        }

        override fun renameCueMarker(request: CueMarkerRenameRequest) {
            lastCueMarkerRename = request
        }

        override fun moveCueMarker(request: CueMarkerMoveRequest) {
            lastCueMarkerMove = request
        }

        override fun launchCueMarker(request: CueMarkerLaunchRequest) {
            lastCueMarkerLaunch = request
        }

        override fun deleteCueMarker(request: CueMarkerAddressRequest) {
            lastCueMarkerDelete = request
        }

        override fun prepareLauncherClip(request: LauncherClipTargetRequest) {
            lastRequest = request
        }

        override fun setTrackMixer(request: TrackMixerUpdateRequest): String {
            lastMixerRequest = request
            return "track-piano"
        }

        override fun auditionTrackNotes(request: TrackNotesAuditionRequest): TrackNotesAuditionResult {
            lastTrackNotesAudition = request
            return if (request.durationMilliseconds == null) {
                TrackNotesAuditionResult(request.expectedChannelId, "bitwig_default_duration")
            } else {
                TrackNotesAuditionResult(
                    request.expectedChannelId,
                    "timed",
                    "track-note-audition-7",
                    "preparing",
                )
            }
        }

        override fun stopTrackNotesAudition(
            request: TrackNotesAuditionStopRequest,
        ): TrackNotesAuditionStopResult {
            lastTrackNotesAuditionStop = request
            return TrackNotesAuditionStopResult(
                request.sessionId,
                request.expectedChannelId,
                request.expectedStatus,
                if (request.expectedStatus == "preparing") "cancelled" else "released",
            )
        }

        override fun setTrackColor(request: TrackColorUpdateRequest): String {
            lastTrackColor = request
            return request.expectedChannelId
        }

        override fun setTrackGroupExpanded(request: TrackGroupExpandedUpdateRequest): String {
            lastTrackGroupExpanded = request
            return request.expectedChannelId
        }

        override fun navigateTrackUi(request: TrackUiNavigationRequest): String {
            trackUiRequests += request
            return request.expectedChannelId
        }

        override fun enterTrackGroup(request: TrackGroupEnterRequest): TrackGroupNavigationResult {
            lastTrackGroupEnter = request
            return TrackGroupNavigationResult(request.expectedChannelId, navigationRequested = true)
        }

        override fun navigateToParentTrackGroup(
            request: TrackGroupParentNavigationRequest,
        ): TrackGroupNavigationResult {
            lastTrackGroupParentNavigation = request
            return TrackGroupNavigationResult(
                request.expectedShownTopLevelChannelId,
                navigationRequested = true,
            )
        }

        override fun setTracksMixer(requests: List<TrackMixerUpdateRequest>): List<String> {
            lastMixerBatch = requests
            return requests.map { it.expectedChannelId.orEmpty() }
        }

        override fun setTrackPerformanceRouting(request: TrackPerformanceRoutingUpdateRequest): String {
            lastPerformanceRouting = request
            return request.expectedChannelId
        }

        override fun setTrackSend(request: TrackSendUpdateRequest): TrackSendUpdateResult {
            lastSendRequest = request
            return TrackSendUpdateResult("track-piano", "Reverb")
        }

        override fun insertDevice(request: DeviceInsertRequest): String {
            lastDeviceInsert = request
            return "track-piano"
        }

        override fun replaceDevice(request: DeviceReplaceRequest): String {
            lastDeviceReplace = request
            return request.target.expectedChannelId
        }

        override fun focusDeviceParameters(request: DeviceParameterFocusRequest): String {
            lastDeviceParameterFocus = request
            return "track-piano"
        }

        override fun setDeviceRemoteControl(
            request: DeviceRemoteControlUpdateRequest,
        ): DeviceRemoteControlUpdateResult {
            lastDeviceRemoteControl = request
            return DeviceRemoteControlUpdateResult(
                channelId = "track-piano",
                deviceName = "Kontakt 8",
                pageName = "Performance",
                parameterName = "Dynamics",
            )
        }

        override fun manageDeviceRemoteControlAutomation(
            request: DeviceRemoteControlAutomationRequest,
        ): RemoteControlAutomationResult {
            lastDeviceRemoteControlAutomation = request
            return RemoteControlAutomationResult(
                request.expectedChannelId,
                request.expectedDeviceName,
                request.expectedPageName,
                request.expectedParameterName,
                request.expectedHasAutomation,
            )
        }

        override fun setDeviceDirectParameter(
            request: DeviceDirectParameterUpdateRequest,
        ): DeviceDirectParameterUpdateResult {
            lastDeviceDirectParameter = request
            return DeviceDirectParameterUpdateResult(
                channelId = "track-piano",
                deviceName = "Kontakt 8",
                parameterId = request.expectedParameterId,
                parameterName = request.expectedParameterName,
            )
        }

        override fun setDeviceDirectParameterPage(request: DeviceDirectParameterPageRequest): String {
            lastDeviceDirectParameterPage = request
            return request.expectedChannelId
        }

        override fun setDevicePresetFilter(request: DevicePresetFilterRequest): String {
            lastDevicePresetFilter = request
            return "track-piano"
        }

        override fun loadDevicePreset(request: DevicePresetLoadRequest): String {
            lastDevicePresetLoad = request
            return "track-piano"
        }

        override fun setDeviceNestedBankPage(request: DeviceNestedBankPageRequest): String {
            lastDeviceNestedBankPage = request
            return request.expectedChannelId
        }

        override fun setDeviceNestedDevicePage(request: DeviceNestedDevicePageRequest): String {
            lastDeviceNestedDevicePage = request
            return request.expectedChannelId
        }

        override fun setDeviceNestedChannelMixer(
            request: DeviceNestedChannelMixerUpdateRequest,
        ): DeviceNestedChannelMixerUpdateResult {
            lastDeviceNestedChannelMixer = request
            return DeviceNestedChannelMixerUpdateResult(
                request.expectedChannelId,
                request.expectedNestedChannelId,
                request.expectedNestedChannelName,
            )
        }

        override fun focusNestedDeviceParameters(request: NestedDeviceParameterFocusRequest): String {
            lastNestedDeviceParameterFocus = request
            return request.address.expectedChannelId
        }

        override fun setNestedDeviceRemoteControl(
            request: NestedDeviceRemoteControlUpdateRequest,
        ): DeviceRemoteControlUpdateResult {
            lastNestedDeviceRemoteControl = request
            return DeviceRemoteControlUpdateResult(
                request.address.expectedChannelId,
                request.address.expectedNestedDeviceName,
                request.expectedPageName,
                request.expectedParameterName,
            )
        }

        override fun manageNestedDeviceRemoteControlAutomation(
            request: NestedDeviceRemoteControlAutomationRequest,
        ): RemoteControlAutomationResult {
            lastNestedDeviceRemoteControlAutomation = request
            return RemoteControlAutomationResult(
                request.address.expectedChannelId,
                request.address.expectedNestedDeviceName,
                request.expectedPageName,
                request.expectedParameterName,
                request.expectedHasAutomation,
            )
        }

        override fun setNestedDeviceDirectParameter(
            request: NestedDeviceDirectParameterUpdateRequest,
        ): DeviceDirectParameterUpdateResult {
            lastNestedDeviceDirectParameter = request
            return DeviceDirectParameterUpdateResult(
                request.address.expectedChannelId,
                request.address.expectedNestedDeviceName,
                request.expectedParameterId,
                request.expectedParameterName,
            )
        }

        override fun setNestedDeviceDirectParameterPage(
            request: NestedDeviceDirectParameterPageRequest,
        ): String {
            lastNestedDeviceDirectParameterPage = request
            return request.address.expectedChannelId
        }

        override fun setNestedDevicePresetFilter(request: NestedDevicePresetFilterRequest): String {
            lastNestedDevicePresetFilter = request
            return request.address.expectedChannelId
        }

        override fun loadNestedDevicePreset(request: NestedDevicePresetLoadRequest): String {
            lastNestedDevicePresetLoad = request
            return request.address.expectedChannelId
        }

        override fun copyNestedDeviceToChain(request: NestedDeviceCrossChainTransferRequest): String {
            lastNestedDeviceCopyToChain = request
            return request.source.expectedChannelId
        }

        override fun moveNestedDeviceToChain(request: NestedDeviceCrossChainTransferRequest): String {
            lastNestedDeviceMoveToChain = request
            return request.source.expectedChannelId
        }

        override fun copyTopLevelDeviceToChain(
            request: TopLevelDeviceCrossChainTransferRequest,
        ): TopLevelDeviceCrossChainTransferResult {
            lastTopLevelDeviceCopyToChain = request
            return TopLevelDeviceCrossChainTransferResult(
                request.source.chain.expectedChannelId,
                request.destination.expectedChannelId,
            )
        }

        override fun moveTopLevelDeviceToChain(
            request: TopLevelDeviceCrossChainTransferRequest,
        ): TopLevelDeviceCrossChainTransferResult {
            lastTopLevelDeviceMoveToChain = request
            return TopLevelDeviceCrossChainTransferResult(
                request.source.chain.expectedChannelId,
                request.destination.expectedChannelId,
            )
        }

        override fun moveTopLevelDevicesBatch(
            request: TopLevelDeviceBatchMoveRequest,
        ): TopLevelDeviceCrossChainTransferResult {
            lastTopLevelDeviceBatchMove = request
            return TopLevelDeviceCrossChainTransferResult(
                request.sourceChain.expectedChannelId,
                request.destination.expectedChannelId,
            )
        }

        override fun setDeviceActiveChain(request: DeviceActiveChainUpdateRequest): String {
            lastDeviceActiveChain = request
            return request.target.chain.expectedChannelId
        }

        override fun setNestedDeviceActiveChain(request: NestedDeviceActiveChainUpdateRequest): String {
            lastNestedDeviceActiveChain = request
            return request.address.expectedChannelId
        }

        override fun setNestedDeviceUi(request: NestedDeviceUiUpdateRequest): String {
            lastNestedDeviceUi = request
            return request.target.expectedChannelId
        }

        override fun insertDeviceNestedDevice(request: DeviceNestedDeviceInsertRequest): String {
            lastNestedDeviceInsert = request
            return request.channel.expectedChannelId
        }

        override fun replaceDeviceNestedDevice(request: DeviceNestedDeviceReplaceRequest): String {
            lastNestedDeviceReplace = request
            return request.target.channel.expectedChannelId
        }

        override fun setDeviceNestedDeviceEnabled(
            request: DeviceNestedDeviceEnabledUpdateRequest,
        ): String {
            lastNestedDeviceEnabled = request
            return request.target.channel.expectedChannelId
        }

        override fun duplicateDeviceNestedDevice(request: DeviceNestedDeviceAddressRequest): String {
            lastNestedDeviceDuplicate = request
            return request.channel.expectedChannelId
        }

        override fun moveDeviceNestedDevice(request: DeviceNestedDeviceMoveRequest): String {
            lastNestedDeviceMove = request
            return request.channel.expectedChannelId
        }

        override fun deleteDeviceNestedDevice(request: DeviceNestedDeviceAddressRequest) {
            lastNestedDeviceDelete = request
        }

        override fun openPopupBrowser(context: PopupBrowserContextGuard): String {
            lastPopupBrowserOpen = context
            return context.expectedChannelId
        }

        override fun setPopupBrowserContentType(request: PopupBrowserContentTypeRequest): String {
            lastPopupBrowserContentType = request
            return request.context.expectedChannelId
        }

        override fun setPopupBrowserFilter(request: PopupBrowserFilterRequest): String {
            lastPopupBrowserFilter = request
            return request.context.expectedChannelId
        }

        override fun setPopupBrowserPage(request: PopupBrowserPageRequest): String {
            lastPopupBrowserPage = request
            return request.context.expectedChannelId
        }

        override fun setPopupBrowserResult(request: PopupBrowserResultRequest): String {
            lastPopupBrowserResult = request
            return request.context.expectedChannelId
        }

        override fun setPopupBrowserAudition(request: PopupBrowserAuditionRequest): String {
            lastPopupBrowserAudition = request
            return request.context.expectedChannelId
        }

        override fun commitPopupBrowser(request: PopupBrowserCommitRequest): String {
            lastPopupBrowserCommit = request
            return request.context.expectedChannelId
        }

        override fun cancelPopupBrowser(context: PopupBrowserContextGuard): String {
            lastPopupBrowserCancel = context
            return context.expectedChannelId
        }

        override fun setDeviceEnabled(request: DeviceEnabledUpdateRequest): String {
            lastDeviceEnabled = request
            return request.target.expectedChannelId
        }

        override fun setDeviceUi(request: DeviceUiUpdateRequest): String {
            lastDeviceUi = request
            return request.target.expectedChannelId
        }

        override fun duplicateDevice(request: DeviceAddressRequest): String {
            lastDeviceDuplicate = request
            return request.expectedChannelId
        }

        override fun moveDevice(request: DeviceMoveRequest) {
            lastDeviceMove = request
        }

        override fun deleteDevice(request: DeviceAddressRequest) {
            lastDeviceDelete = request
        }

        override fun createTrack(request: TrackCreateRequest) {
            lastTrackCreate = request
        }

        override fun renameTrack(request: TrackRenameRequest): String {
            lastTrackRename = request
            return "track-piano"
        }

        override fun duplicateTrack(request: TrackAddressRequest): String {
            lastTrackDuplicate = request
            return request.expectedChannelId
        }

        override fun moveTrack(request: TrackMoveRequest) {
            lastTrackMove = request
        }

        override fun moveTracks(request: TrackBatchMoveRequest) {
            lastTrackBatchMove = request
        }

        override fun copyTracks(request: TrackBatchCopyRequest) {
            lastTrackBatchCopy = request
        }

        override fun deleteTrack(request: TrackAddressRequest) {
            lastTrackDelete = request
        }

        override fun createScenes(request: SceneBatchCreateRequest) {
            lastSceneCreate = request
        }

        override fun createSceneFromPlayingLauncherClips() {
            sceneFromPlayingClipsCount++
        }

        override fun selectSceneInEditor(request: SceneTargetRequest) {
            lastSceneSelectInEditor = request
        }

        override fun showSceneInEditor(request: SceneTargetRequest) {
            lastSceneShowInEditor = request
        }

        override fun renameScene(request: SceneRenameRequest) {
            lastSceneRename = request
        }

        override fun setSceneColor(request: SceneColorUpdateRequest) {
            lastSceneColor = request
        }

        override fun duplicateScene(request: SceneTargetRequest) {
            lastSceneDuplicate = request
        }

        override fun moveScene(request: SceneMoveRequest) {
            lastSceneMove = request
        }

        override fun copyScenes(request: SceneBatchTransferRequest) {
            lastSceneBatchCopy = request
        }

        override fun moveScenes(request: SceneBatchTransferRequest) {
            lastSceneBatchMove = request
        }

        override fun deleteScene(request: SceneTargetRequest) {
            lastSceneDelete = request
        }

        override fun launchScene(request: SceneLaunchRequest) {
            lastSceneLaunch = request
        }

        override fun launchLauncherClip(request: LauncherClipLaunchRequest): String {
            lastClipLaunch = request
            return "track-piano"
        }

        override fun launchLastTrackLauncherClip(request: TrackLastLauncherClipLaunchRequest): String {
            lastTrackLastClipLaunch = request
            return request.expectedChannelId
        }

        override fun releaseSceneLaunch(request: SceneLaunchReleaseRequest) {
            lastSceneLaunchRelease = request
        }

        override fun releaseLauncherClipLaunch(request: LauncherClipAddressRequest): String {
            lastClipLaunchRelease = request
            return "track-piano"
        }

        override fun stopTrackLauncher(request: TrackLauncherStopRequest): String {
            lastTrackLauncherStop = request
            return request.expectedChannelId
        }

        override fun recordLauncherClip(request: LauncherClipRecordRequest): String {
            lastClipRecord = request
            return "track-piano"
        }

        override fun selectLauncherSlot(request: LauncherSlotTargetRequest): String {
            lastSlotSelect = request
            return request.expectedChannelId
        }

        override fun showLauncherSlotInEditor(request: LauncherSlotTargetRequest): String {
            lastSlotShowInEditor = request
            return request.expectedChannelId
        }

        override fun createLauncherClipAtOrAfter(request: LauncherClipCreateAtOrAfterRequest): String {
            lastClipCreateAtOrAfter = request
            return request.expectedChannelId
        }

        override fun recordLauncherClipAtOrAfter(request: LauncherClipRecordAtOrAfterRequest): String {
            lastClipRecordAtOrAfter = request
            return request.expectedChannelId
        }

        override fun selectAbsoluteLauncherSlot(request: LauncherAbsoluteSlotSelectRequest): String {
            lastAbsoluteSlotSelect = request
            return request.expectedChannelId
        }

        override fun duplicateLauncherClipUnspecified(
            request: LauncherClipDuplicateUnspecifiedRequest,
        ): String {
            lastClipDuplicateUnspecified = request
            return request.expectedChannelId
        }

        override fun copyLauncherClip(request: LauncherClipTransferRequest) {
            lastClipCopy = request
        }

        override fun moveLauncherClip(request: LauncherClipTransferRequest) {
            lastClipMove = request
        }

        override fun deleteLauncherClip(request: LauncherClipDeleteRequest) {
            lastClipDelete = request
        }

        override fun setLauncherClipColor(request: LauncherClipColorUpdateRequest): String {
            lastClipColor = request
            return request.expectedChannelId
        }

        override fun stopLauncher(request: LauncherStopRequest) {
            stopLauncherCount++
            lastLauncherStop = request
        }

        override fun returnAllToArrangement() {
            returnAllToArrangementCount++
        }

        override fun returnTrackToArrangement(request: TrackAddressRequest): String {
            lastArrangementReturn = request
            return "track-piano"
        }
    }
}

