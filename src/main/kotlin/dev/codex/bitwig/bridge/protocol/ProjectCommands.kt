package dev.codex.bitwig.bridge.protocol

data class LauncherPatternSnapshot(
    val sceneIndex: Int,
    val name: String,
    val selected: Boolean = false,
    val playing: Boolean = false,
    val recording: Boolean = false,
    val playbackQueued: Boolean = false,
    val recordingQueued: Boolean = false,
    val stopQueued: Boolean = false,
    val colorRed: Float = 0f,
    val colorGreen: Float = 0f,
    val colorBlue: Float = 0f,
)

data class ProjectSceneSnapshot(
    val observedBankIndex: Int,
    val position: Int,
    val name: String,
    val clipCount: Int,
    val colorRed: Float = 0f,
    val colorGreen: Float = 0f,
    val colorBlue: Float = 0f,
    val selectedInEditor: Boolean = false,
)

data class ProjectCueMarkerSnapshot(
    val observedBankIndex: Int,
    val name: String,
    val positionBeats: Double,
    val colorRed: Float,
    val colorGreen: Float,
    val colorBlue: Float,
)

data class ApplicationActionSnapshot(
    val id: String,
    val name: String,
    val categoryId: String,
    val categoryName: String,
    val menuItemText: String,
)

data class ApplicationActionsSnapshot(
    val ready: Boolean = false,
    val totalActionCount: Int = 0,
    val actions: List<ApplicationActionSnapshot> = emptyList(),
)

data class ApplicationActionInvokeRequest(
    val actionId: String,
    val expectedName: String,
    val expectedCategoryId: String,
    val expectedCategoryName: String,
    val expectedMenuItemText: String,
)

data class ProjectDeviceSnapshot(
    val index: Int,
    val name: String,
    val presetName: String,
    val deviceType: String,
    val position: Int = index,
    val enabled: Boolean = true,
    val plugin: Boolean = false,
    val nested: Boolean = false,
    val hasLayers: Boolean = false,
    val hasDrumPads: Boolean = false,
    val windowOpen: Boolean = false,
    val expanded: Boolean = false,
    val macroSectionVisible: Boolean = false,
    val remoteControlsSectionVisible: Boolean = false,
    val parameterPageSectionVisible: Boolean = false,
)

data class ProjectRemoteControlSnapshot(
    val index: Int,
    val name: String,
    val valueNormalized: Double,
    val valueRaw: Double,
    val valueDisplay: String,
    val discreteValueCount: Int,
    val discreteValueNames: List<String>,
    val hasAutomation: Boolean,
    val modulatedValueNormalized: Double = valueNormalized,
    val modulatedValueRaw: Double = valueRaw,
    val modulatedValueDisplay: String = valueDisplay,
)

data class ProjectDirectParameterSnapshot(
    val index: Int,
    val id: String,
    val name: String,
    val valueNormalized: Double?,
    val valueDisplay: String?,
)

data class ProjectNestedChannelSnapshot(
    val observedBankIndex: Int,
    val channelIndex: Int,
    val channelId: String,
    val name: String,
    val activated: Boolean,
    val volumeNormalized: Double,
    val volumeRaw: Double,
    val volumeDisplay: String,
    val panNormalized: Double,
    val panRaw: Double,
    val panDisplay: String,
    val muted: Boolean,
    val soloed: Boolean,
    val deviceCount: Int,
    val deviceScrollPosition: Int,
    val deviceCapacity: Int,
    val devicesTruncated: Boolean,
    val devices: List<ProjectDeviceSnapshot>,
)

data class ProjectNestedChannelBankSnapshot(
    val initialized: Boolean = false,
    val ready: Boolean = false,
    val scrollPosition: Int = 0,
    val channelCount: Int = 0,
    val channelCapacity: Int = 0,
    val channelsTruncated: Boolean = false,
    val nestedDeviceCapacity: Int = 0,
    val channels: List<ProjectNestedChannelSnapshot> = emptyList(),
)

data class PopupBrowserItemSnapshot(
    val observedBankIndex: Int,
    val name: String,
    val selected: Boolean,
)

data class PopupBrowserColumnSnapshot(
    val key: String,
    val name: String = "",
    val ready: Boolean = false,
    val scrollPosition: Int = 0,
    val itemCount: Int = 0,
    val itemCapacity: Int = 0,
    val itemsTruncated: Boolean = false,
    val wildcard: PopupBrowserItemSnapshot? = null,
    val items: List<PopupBrowserItemSnapshot> = emptyList(),
)

data class PopupBrowserContextSnapshot(
    val operation: String,
    val trackIndex: Int?,
    val channelId: String,
    val deviceIndex: Int? = null,
    val deviceName: String? = null,
    val presetName: String? = null,
    val target: String = "track",
    val sceneIndex: Int? = null,
    val sceneName: String? = null,
    val expectedHasContent: Boolean? = null,
)

data class PopupBrowserSnapshot(
    val exists: Boolean = false,
    val openRequestPending: Boolean = false,
    val title: String = "",
    val contentTypeNames: List<String> = emptyList(),
    val selectedContentTypeIndex: Int = -1,
    val selectedContentTypeName: String = "",
    val canAudition: Boolean = false,
    val shouldAudition: Boolean = false,
    val context: PopupBrowserContextSnapshot? = null,
    val columns: List<PopupBrowserColumnSnapshot> = emptyList(),
    val results: PopupBrowserColumnSnapshot = PopupBrowserColumnSnapshot(key = "results"),
)

data class ProjectDeviceChainSelectorSnapshot(
    val exists: Boolean = false,
    val chainCount: Int = 0,
    val activeChainIndex: Int = -1,
    val activeChainExists: Boolean = false,
    val activeChainChannelId: String = "",
    val activeChainName: String = "",
)

data class ProjectDeviceParameterFocusSnapshot(
    val requestedDeviceIndex: Int? = null,
    val requestedPageIndex: Int = 0,
    val ready: Boolean = false,
    val cursorDeviceExists: Boolean = false,
    val cursorDevicePosition: Int = -1,
    val cursorDeviceName: String = "",
    val cursorDevicePresetName: String = "",
    val cursorDeviceType: String = "",
    val sampleName: String = "",
    val hasSlots: Boolean = false,
    val slotNames: List<String> = emptyList(),
    val chainSelector: ProjectDeviceChainSelectorSnapshot = ProjectDeviceChainSelectorSnapshot(),
    val selectedPageIndex: Int = -1,
    val selectedPageName: String = "",
    val pageCount: Int = 0,
    val pageNames: List<String> = emptyList(),
    val parameterCapacity: Int = 8,
    val parameters: List<ProjectRemoteControlSnapshot> = emptyList(),
    val directParametersReady: Boolean = false,
    val directParameterCount: Int = 0,
    val directParameterStartIndex: Int = 0,
    val directParameterCapacity: Int = 0,
    val directParametersTruncated: Boolean = false,
    val directParameterDisplayCapacity: Int = 0,
    val directParameters: List<ProjectDirectParameterSnapshot> = emptyList(),
    val presetCategory: String = "",
    val presetCreator: String = "",
    val presetNamesReady: Boolean = false,
    val presetNameCount: Int = 0,
    val presetNamesTruncated: Boolean = false,
    val presetNames: List<String> = emptyList(),
    val presetCategoriesReady: Boolean = false,
    val presetCategoryCount: Int = 0,
    val presetCategoriesTruncated: Boolean = false,
    val presetCategories: List<String> = emptyList(),
    val presetCreatorsReady: Boolean = false,
    val presetCreatorCount: Int = 0,
    val presetCreatorsTruncated: Boolean = false,
    val presetCreators: List<String> = emptyList(),
    val layers: ProjectNestedChannelBankSnapshot = ProjectNestedChannelBankSnapshot(),
    val drumPads: ProjectNestedChannelBankSnapshot = ProjectNestedChannelBankSnapshot(),
    val nestedDeviceParameterFocus: ProjectNestedDeviceParameterFocusSnapshot =
        ProjectNestedDeviceParameterFocusSnapshot(),
)

data class ProjectNestedDeviceParameterFocusSnapshot(
    val requestedParentDeviceIndex: Int? = null,
    val requestedKind: String? = null,
    val requestedNestedChannelBankIndex: Int? = null,
    val requestedNestedChannelId: String = "",
    val requestedNestedChannelName: String = "",
    val requestedNestedDeviceBankIndex: Int? = null,
    val focusRequestPending: Boolean = false,
    val ready: Boolean = false,
    val cursorDeviceExists: Boolean = false,
    val cursorDevicePosition: Int = -1,
    val cursorDeviceName: String = "",
    val cursorDevicePresetName: String = "",
    val cursorDeviceType: String = "",
    val sampleName: String = "",
    val hasSlots: Boolean = false,
    val slotNames: List<String> = emptyList(),
    val chainSelector: ProjectDeviceChainSelectorSnapshot = ProjectDeviceChainSelectorSnapshot(),
    val requestedPageIndex: Int = 0,
    val selectedPageIndex: Int = -1,
    val selectedPageName: String = "",
    val pageCount: Int = 0,
    val pageNames: List<String> = emptyList(),
    val parameterCapacity: Int = 8,
    val parameters: List<ProjectRemoteControlSnapshot> = emptyList(),
    val directParametersReady: Boolean = false,
    val directParameterCount: Int = 0,
    val directParameterStartIndex: Int = 0,
    val directParameterCapacity: Int = 0,
    val directParametersTruncated: Boolean = false,
    val directParameterDisplayCapacity: Int = 0,
    val directParameters: List<ProjectDirectParameterSnapshot> = emptyList(),
    val presetCategory: String = "",
    val presetCreator: String = "",
    val presetNamesReady: Boolean = false,
    val presetNameCount: Int = 0,
    val presetNamesTruncated: Boolean = false,
    val presetNames: List<String> = emptyList(),
    val presetCategoriesReady: Boolean = false,
    val presetCategoryCount: Int = 0,
    val presetCategoriesTruncated: Boolean = false,
    val presetCategories: List<String> = emptyList(),
    val presetCreatorsReady: Boolean = false,
    val presetCreatorCount: Int = 0,
    val presetCreatorsTruncated: Boolean = false,
    val presetCreators: List<String> = emptyList(),
)

data class ProjectSendSnapshot(
    val index: Int,
    val name: String,
    val valueNormalized: Double,
    val valueRaw: Double,
    val valueDisplay: String,
    val preFader: Boolean,
    val mode: String,
    val enabled: Boolean,
    val targetIdentityReady: Boolean = false,
    val targetColorRed: Float = 0f,
    val targetColorGreen: Float = 0f,
    val targetColorBlue: Float = 0f,
    val targetRevision: Long = 0,
)

data class TrackPitchNameSnapshot(
    val pitch: Int,
    val name: String,
)

data class TrackPlayingNoteSnapshot(
    val pitch: Int,
    val velocity: Int,
)

data class TrackNoteAuditionSessionSnapshot(
    val status: String = "idle",
    val sessionId: String = "",
    val trackIndexAtStart: Int = -1,
    val channelId: String = "",
    val trackName: String = "",
    val notes: List<TrackAuditionNote> = emptyList(),
    val durationMilliseconds: Int = 0,
    val cursorPinned: Boolean = false,
    val cursorExists: Boolean = false,
    val cursorChannelId: String = "",
    val cursorReady: Boolean = false,
    val startedAtMilliseconds: Long = -1,
    val releaseDueAtMilliseconds: Long = -1,
    val releaseRequested: Boolean = false,
    val releasedAtMilliseconds: Long = -1,
    val releaseReason: String = "",
)

data class ProjectTrackSnapshot(
    val index: Int,
    val position: Int,
    val name: String,
    val trackType: String,
    val canHoldNoteData: Boolean,
    val canHoldAudioData: Boolean = false,
    val primaryDeviceExists: Boolean,
    val primaryDeviceName: String,
    val primaryDevicePresetName: String,
    val primaryDeviceType: String,
    val launcherPatternCount: Int,
    val launcherPatterns: List<LauncherPatternSnapshot>,
    val launcherPatternsTruncated: Boolean,
    val pitchNames: List<TrackPitchNameSnapshot> = emptyList(),
    val playingNotesReady: Boolean = false,
    val playingNotes: List<TrackPlayingNoteSnapshot> = emptyList(),
    val deviceCount: Int = 0,
    val deviceCapacity: Int = 0,
    val devicesTruncated: Boolean = false,
    val devices: List<ProjectDeviceSnapshot> = emptyList(),
    val instrumentDevices: List<ProjectDeviceSnapshot> = emptyList(),
    val deviceParameterFocus: ProjectDeviceParameterFocusSnapshot = ProjectDeviceParameterFocusSnapshot(),
    val sendCount: Int = 0,
    val sendCapacity: Int = 0,
    val sendsTruncated: Boolean = false,
    val sends: List<ProjectSendSnapshot> = emptyList(),
    val observedBankIndex: Int = index,
    val channelId: String = "",
    val channelIndex: Int = -1,
    val isGroup: Boolean = false,
    val isGroupExpanded: Boolean = false,
    val selectedInEditor: Boolean = false,
    val selectedInMixer: Boolean = false,
    val parentChannelId: String? = null,
    val parentName: String? = null,
    val activated: Boolean = false,
    val volumeNormalized: Double = 0.0,
    val volumeRaw: Double = 0.0,
    val volumeDisplay: String = "",
    val panNormalized: Double = 0.0,
    val panRaw: Double = 0.0,
    val panDisplay: String = "",
    val muted: Boolean = false,
    val soloed: Boolean = false,
    val armed: Boolean = false,
    val colorRed: Float = 0f,
    val colorGreen: Float = 0f,
    val colorBlue: Float = 0f,
    val monitoring: Boolean = false,
    val monitorMode: String = "",
    val crossFadeMode: String = "AB",
    val effectTrackPreFader: Boolean = false,
    val hasNoteInputSelected: Boolean = false,
    val hasAudioInputSelected: Boolean = false,
    val mutedBySolo: Boolean = false,
    val launcherStopped: Boolean = true,
    val launcherQueuedForStop: Boolean = false,
    val vuRange: Int = 128,
    val vuPeakLeft: Int = 0,
    val vuPeakRight: Int = 0,
    val vuRmsLeft: Int = 0,
    val vuRmsRight: Int = 0,
    val vuObservationReady: Boolean = false,
)

data class MasterTrackSnapshot(
    val ready: Boolean = false,
    val exists: Boolean = false,
    val channelId: String = "",
    val channelIndex: Int = -1,
    val name: String = "",
    val activated: Boolean = false,
    val volumeNormalized: Double = 0.0,
    val volumeRaw: Double = 0.0,
    val volumeDisplay: String = "",
    val panNormalized: Double = 0.0,
    val panRaw: Double = 0.0,
    val panDisplay: String = "",
    val muted: Boolean = false,
    val soloed: Boolean = false,
    val mutedBySolo: Boolean = false,
    val colorRed: Float = 0f,
    val colorGreen: Float = 0f,
    val colorBlue: Float = 0f,
    val vuRange: Int = 128,
    val vuPeakLeft: Int = 0,
    val vuPeakRight: Int = 0,
    val vuRmsLeft: Int = 0,
    val vuRmsRight: Int = 0,
    val vuObservationReady: Boolean = false,
    val deviceCount: Int = 0,
    val deviceCapacity: Int = 0,
    val devicesTruncated: Boolean = false,
    val devices: List<ProjectDeviceSnapshot> = emptyList(),
    val deviceParameterFocus: ProjectDeviceParameterFocusSnapshot = ProjectDeviceParameterFocusSnapshot(),
    val popupBrowser: PopupBrowserSnapshot = PopupBrowserSnapshot(),
)

data class MasterMixerUpdateRequest(
    val expectedChannelId: String,
    val volumeNormalized: Double? = null,
    val panNormalized: Double? = null,
    val muted: Boolean? = null,
    val soloed: Boolean? = null,
    val activated: Boolean? = null,
)

data class TrackColorUpdateRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val red: Float,
    val green: Float,
    val blue: Float,
)

data class TrackGroupExpandedUpdateRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val expanded: Boolean,
)

enum class TrackUiNavigationOperation {
    SELECT_EDITOR,
    SELECT_MIXER,
    SHOW_ARRANGER,
    SHOW_MIXER,
}

data class TrackUiNavigationRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val operation: TrackUiNavigationOperation,
)

data class TrackGroupEnterRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
)

data class TrackGroupParentNavigationRequest(
    val expectedShownTopLevelChannelId: String,
)

data class TrackGroupNavigationResult(
    val acceptedChannelId: String,
    val navigationRequested: Boolean,
)

data class TrackGroupViewSnapshot(
    val ready: Boolean = false,
    val exists: Boolean = false,
    val channelId: String = "",
    val name: String = "",
    val isGroup: Boolean = false,
)

data class MasterColorUpdateRequest(
    val expectedChannelId: String,
    val red: Float,
    val green: Float,
    val blue: Float,
)

data class TrackPerformanceRoutingUpdateRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val crossFadeMode: String? = null,
    val effectTrackPreFader: Boolean? = null,
)

data class ProjectSnapshot(
    val ready: Boolean = false,
    val scenesReady: Boolean = false,
    val projectName: String = "",
    val modified: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val cueVolumeNormalized: Double = 0.0,
    val cueVolumeRaw: Double = 0.0,
    val cueVolumeDisplay: String = "",
    val cueMixNormalized: Double = 0.0,
    val cueMixRaw: Double = 0.0,
    val cueMixDisplay: String = "",
    val hasSoloedTracks: Boolean = false,
    val hasMutedTracks: Boolean = false,
    val hasArmedTracks: Boolean = false,
    val totalTrackCount: Int = 0,
    val totalSceneCount: Int = 0,
    val trackScrollPosition: Int = 0,
    val sceneScrollPosition: Int = 0,
    val trackCapacity: Int = 0,
    val sceneCapacity: Int = 0,
    val tracksBeforeWindow: Boolean = false,
    val tracksAfterWindow: Boolean = false,
    val scenesBeforeWindow: Boolean = false,
    val scenesAfterWindow: Boolean = false,
    val tracksTruncated: Boolean = false,
    val scenesTruncated: Boolean = false,
    val cueMarkersReady: Boolean = false,
    val totalCueMarkerCount: Int = 0,
    val cueMarkerScrollPosition: Int = 0,
    val cueMarkerCapacity: Int = 0,
    val cueMarkersTruncated: Boolean = false,
    val projectObservationRevision: Long = 0,
    val projectChangeRevision: Long = 0,
    val sendTargetRevision: Long = 0,
    val arrangerClipEnumerationSupported: Boolean = false,
    val masterRecording: MasterRecordingSnapshot = MasterRecordingSnapshot(),
    val trackNoteAuditionSession: TrackNoteAuditionSessionSnapshot = TrackNoteAuditionSessionSnapshot(),
    val master: MasterTrackSnapshot = MasterTrackSnapshot(),
    val tracks: List<ProjectTrackSnapshot> = emptyList(),
    val scenes: List<ProjectSceneSnapshot> = emptyList(),
    val cueMarkers: List<ProjectCueMarkerSnapshot> = emptyList(),
    val popupBrowser: PopupBrowserSnapshot = PopupBrowserSnapshot(),
    val rootTrackGroup: TrackGroupViewSnapshot = TrackGroupViewSnapshot(),
    val shownTopLevelTrackGroup: TrackGroupViewSnapshot = TrackGroupViewSnapshot(),
)

data class CueMarkerAddressRequest(
    val markerIndex: Int,
    val expectedName: String,
    val expectedPositionBeats: Double,
)

data class CueMarkerRenameRequest(
    val target: CueMarkerAddressRequest,
    val name: String,
)

data class CueMarkerMoveRequest(
    val target: CueMarkerAddressRequest,
    val positionBeats: Double,
)

data class CueMarkerLaunchRequest(
    val target: CueMarkerAddressRequest,
    val quantized: Boolean,
)

data class LauncherClipTargetRequest(
    val trackIndex: Int,
    val sceneIndex: Int,
    val createIfMissing: Boolean,
    val clipLengthBeats: Int,
    val expectedChannelId: String? = null,
)

data class TrackMixerUpdateRequest(
    val trackIndex: Int,
    val expectedChannelId: String?,
    val volumeNormalized: Double?,
    val panNormalized: Double?,
    val muted: Boolean?,
    val soloed: Boolean?,
    val activated: Boolean?,
    val armed: Boolean?,
)

data class TrackAuditionNote(
    val pitch: Int,
    val velocity: Int,
)

data class TrackNotesAuditionRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val notes: List<TrackAuditionNote>,
    val durationMilliseconds: Int? = null,
)

data class TrackNotesAuditionResult(
    val acceptedChannelId: String,
    val mode: String,
    val sessionId: String = "",
    val sessionStatus: String = "",
)

data class TrackNotesAuditionStopRequest(
    val sessionId: String,
    val expectedChannelId: String,
    val expectedStatus: String,
)

data class TrackNotesAuditionStopResult(
    val sessionId: String,
    val acceptedChannelId: String,
    val previousStatus: String,
    val status: String,
)

data class ProjectCueUpdateRequest(
    val volumeNormalized: Double? = null,
    val mixNormalized: Double? = null,
)

data class ProjectTrackStateClearRequest(
    val clearSolo: Boolean,
    val clearMute: Boolean,
    val clearArm: Boolean,
)

enum class TrackCreationType {
    AUDIO,
    INSTRUMENT,
    EFFECT,
}

data class TrackCreateRequest(
    val type: TrackCreationType,
    val position: Int,
)

data class TrackRenameRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val name: String,
)

data class SceneBatchCreateRequest(
    val count: Int,
)

data class SceneTargetRequest(
    val sceneIndex: Int,
    val expectedName: String,
)

data class SceneLaunchRequest(
    val sceneIndex: Int,
    val expectedName: String,
    val quantization: String? = null,
    val launchMode: String? = null,
    val alternativeSettings: Boolean = false,
)

data class SceneLaunchReleaseRequest(
    val sceneIndex: Int,
    val expectedName: String,
    val alternativeSettings: Boolean = false,
)

data class SceneRenameRequest(
    val sceneIndex: Int,
    val expectedName: String,
    val name: String,
)

data class SceneColorUpdateRequest(
    val sceneIndex: Int,
    val expectedName: String,
    val red: Float,
    val green: Float,
    val blue: Float,
)

enum class SceneMovePlacement {
    BEFORE,
    AFTER,
}

data class SceneMoveRequest(
    val sourceSceneIndex: Int,
    val expectedSourceName: String,
    val destinationSceneIndex: Int,
    val expectedDestinationName: String,
    val placement: SceneMovePlacement,
)

data class SceneBatchItemRequest(
    val sceneIndex: Int,
    val expectedName: String,
    val expectedClipCount: Int,
    val expectedColorRed: Float,
    val expectedColorGreen: Float,
    val expectedColorBlue: Float,
)

data class SceneBatchTransferRequest(
    val expectedProjectName: String,
    val expectedTotalSceneCount: Int,
    val expectedSceneOrder: List<SceneBatchItemRequest>,
    val sources: List<SceneBatchItemRequest>,
    val destination: SceneBatchItemRequest,
    val placement: SceneMovePlacement,
)

data class LauncherClipAddressRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val sceneIndex: Int,
    val expectedClipName: String,
    val alternativeSettings: Boolean = false,
)

data class LauncherClipLaunchRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val sceneIndex: Int,
    val quantization: String? = null,
    val launchMode: String? = null,
    val alternativeSettings: Boolean = false,
    val expectedClipName: String? = null,
)

data class TrackLastLauncherClipLaunchRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val quantization: String? = null,
    val launchMode: String? = null,
)

data class TrackLauncherStopRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val alternativeSettings: Boolean = false,
)

data class LauncherStopRequest(
    val alternativeSettings: Boolean = false,
)

data class LauncherClipRecordRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val sceneIndex: Int,
    val expectedSceneName: String,
)

data class LauncherSlotTargetRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val sceneIndex: Int,
    val expectedSceneName: String,
    val expectedHasContent: Boolean,
    val expectedClipName: String? = null,
)

data class LauncherClipCreateAtOrAfterRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val absoluteSlotIndex: Int,
    val expectedTotalSceneCount: Int,
    val lengthInBeats: Int? = null,
)

data class LauncherClipRecordAtOrAfterRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val absoluteSlotIndex: Int,
    val expectedTotalSceneCount: Int,
)

data class LauncherAbsoluteSlotSelectRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val absoluteSlotIndex: Int,
    val expectedTotalSceneCount: Int,
    val expectedSceneName: String? = null,
)

data class LauncherClipDuplicateUnspecifiedRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val sceneIndex: Int,
    val expectedSceneName: String,
    val expectedClipName: String,
    val expectedTotalSceneCount: Int,
)

data class LauncherClipTransferRequest(
    val sourceTrackIndex: Int,
    val expectedSourceChannelId: String,
    val sourceSceneIndex: Int,
    val expectedSourceSceneName: String,
    val expectedSourceClipName: String,
    val destinationTrackIndex: Int,
    val expectedDestinationChannelId: String,
    val destinationSceneIndex: Int,
    val expectedDestinationSceneName: String,
)

data class LauncherClipDeleteRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val sceneIndex: Int,
    val expectedSceneName: String,
    val expectedClipName: String,
)

data class LauncherClipColorUpdateRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val sceneIndex: Int,
    val expectedSceneName: String,
    val expectedClipName: String,
    val red: Float,
    val green: Float,
    val blue: Float,
)

data class TrackAddressRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
)

data class TrackSendUpdateRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val sendIndex: Int,
    val expectedSendName: String,
    val volumeNormalized: Double?,
    val enabled: Boolean?,
    val mode: String?,
)

data class TrackSendUpdateResult(
    val channelId: String,
    val sendName: String,
)

enum class DeviceProvider {
    BITWIG,
    VST2,
    VST3,
    CLAP,
}

enum class DeviceInsertionLocation {
    START,
    END,
}

data class DeviceInsertRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val provider: DeviceProvider,
    val deviceId: String,
    val location: DeviceInsertionLocation,
)

data class DeviceReplaceRequest(
    val target: DeviceAddressRequest,
    val provider: DeviceProvider,
    val deviceId: String,
)

data class DeviceParameterFocusRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
    val pageIndex: Int,
)

data class DeviceRemoteControlUpdateRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
    val pageIndex: Int,
    val expectedPageName: String,
    val parameterIndex: Int,
    val expectedParameterName: String,
    val valueNormalized: Double,
)

data class DeviceRemoteControlUpdateResult(
    val channelId: String,
    val deviceName: String,
    val pageName: String,
    val parameterName: String,
)

enum class RemoteControlAutomationOperation {
    WRITE_GESTURE,
    RESET_VALUE,
    RESTORE_AUTOMATION_CONTROL,
    DELETE_ALL_AUTOMATION,
}

data class DeviceRemoteControlAutomationRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
    val pageIndex: Int,
    val expectedPageName: String,
    val parameterIndex: Int,
    val expectedParameterName: String,
    val expectedHasAutomation: Boolean,
    val operation: RemoteControlAutomationOperation,
    val valueNormalized: Double? = null,
    val confirmAutomationWrite: Boolean = false,
    val confirmDeleteAutomation: Boolean = false,
)

data class RemoteControlAutomationResult(
    val channelId: String,
    val deviceName: String,
    val pageName: String,
    val parameterName: String,
    val previousHasAutomation: Boolean,
)

data class DeviceDirectParameterUpdateRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
    val parameterIndex: Int,
    val expectedParameterId: String,
    val expectedParameterName: String,
    val valueNormalized: Double,
)

data class DeviceDirectParameterUpdateResult(
    val channelId: String,
    val deviceName: String,
    val parameterId: String,
    val parameterName: String,
)

data class DeviceDirectParameterPageRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
    val startIndex: Int,
)

data class DevicePresetFilterRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
    val categoryIndex: Int?,
    val expectedCategoryName: String?,
    val creatorIndex: Int?,
    val expectedCreatorName: String?,
)

data class DevicePresetLoadRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedCurrentPresetName: String,
    val presetIndex: Int,
    val expectedTargetPresetName: String,
)

enum class DeviceNestedBankKind {
    LAYERS,
    DRUM_PADS,
}

data class DeviceNestedBankPageRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
    val kind: DeviceNestedBankKind,
    val startIndex: Int,
)

data class DeviceNestedDevicePageRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
    val kind: DeviceNestedBankKind,
    val nestedChannelBankIndex: Int,
    val expectedNestedChannelId: String,
    val expectedNestedChannelName: String,
    val startIndex: Int,
)

data class DeviceNestedChannelMixerUpdateRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
    val kind: DeviceNestedBankKind,
    val nestedChannelBankIndex: Int,
    val expectedNestedChannelId: String,
    val expectedNestedChannelName: String,
    val volumeNormalized: Double?,
    val panNormalized: Double?,
    val muted: Boolean?,
    val soloed: Boolean?,
    val activated: Boolean?,
)

data class DeviceNestedChannelMixerUpdateResult(
    val channelId: String,
    val nestedChannelId: String,
    val nestedChannelName: String,
)

data class DeviceNestedChannelAddressRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
    val kind: DeviceNestedBankKind,
    val nestedChannelBankIndex: Int,
    val expectedNestedChannelId: String,
    val expectedNestedChannelName: String,
)

data class DeviceNestedDeviceAddressRequest(
    val channel: DeviceNestedChannelAddressRequest,
    val nestedDeviceBankIndex: Int,
    val expectedNestedDeviceName: String,
    val expectedNestedPresetName: String,
)

data class DeviceNestedDeviceInsertRequest(
    val channel: DeviceNestedChannelAddressRequest,
    val provider: DeviceProvider,
    val deviceId: String,
    val location: DeviceInsertionLocation,
)

data class DeviceNestedDeviceReplaceRequest(
    val target: DeviceNestedDeviceAddressRequest,
    val provider: DeviceProvider,
    val deviceId: String,
)

data class DeviceNestedDeviceEnabledUpdateRequest(
    val target: DeviceNestedDeviceAddressRequest,
    val enabled: Boolean,
)

data class DeviceNestedDeviceMoveRequest(
    val channel: DeviceNestedChannelAddressRequest,
    val sourceNestedDeviceBankIndex: Int,
    val expectedSourceNestedDeviceName: String,
    val expectedSourceNestedPresetName: String,
    val destinationNestedDeviceBankIndex: Int,
    val expectedDestinationNestedDeviceName: String,
    val expectedDestinationNestedPresetName: String,
    val placement: DeviceMovePlacement,
)

data class NestedDeviceParameterAddressRequest(
    val target: PopupBrowserTarget,
    val trackIndex: Int?,
    val expectedChannelId: String,
    val parentDeviceIndex: Int,
    val expectedParentDeviceName: String,
    val expectedParentPresetName: String,
    val kind: DeviceNestedBankKind,
    val nestedChannelBankIndex: Int,
    val expectedNestedChannelId: String,
    val expectedNestedChannelName: String,
    val nestedDeviceBankIndex: Int,
    val expectedNestedDeviceName: String,
    val expectedNestedPresetName: String,
)

data class NestedDeviceParameterFocusRequest(
    val address: NestedDeviceParameterAddressRequest,
    val pageIndex: Int,
)

data class NestedDeviceRemoteControlUpdateRequest(
    val address: NestedDeviceParameterAddressRequest,
    val pageIndex: Int,
    val expectedPageName: String,
    val parameterIndex: Int,
    val expectedParameterName: String,
    val valueNormalized: Double,
)

data class NestedDeviceRemoteControlAutomationRequest(
    val address: NestedDeviceParameterAddressRequest,
    val pageIndex: Int,
    val expectedPageName: String,
    val parameterIndex: Int,
    val expectedParameterName: String,
    val expectedHasAutomation: Boolean,
    val operation: RemoteControlAutomationOperation,
    val valueNormalized: Double? = null,
    val confirmAutomationWrite: Boolean = false,
    val confirmDeleteAutomation: Boolean = false,
)

data class NestedDeviceDirectParameterUpdateRequest(
    val address: NestedDeviceParameterAddressRequest,
    val parameterIndex: Int,
    val expectedParameterId: String,
    val expectedParameterName: String,
    val valueNormalized: Double,
)

data class NestedDeviceDirectParameterPageRequest(
    val address: NestedDeviceParameterAddressRequest,
    val startIndex: Int,
)

data class NestedDevicePresetFilterRequest(
    val address: NestedDeviceParameterAddressRequest,
    val categoryIndex: Int?,
    val expectedCategoryName: String?,
    val creatorIndex: Int?,
    val expectedCreatorName: String?,
)

data class NestedDevicePresetLoadRequest(
    val address: NestedDeviceParameterAddressRequest,
    val presetIndex: Int,
    val expectedTargetPresetName: String,
)

data class NestedDeviceCrossChainTransferRequest(
    val source: NestedDeviceParameterAddressRequest,
    val destinationKind: DeviceNestedBankKind,
    val destinationNestedChannelBankIndex: Int,
    val expectedDestinationNestedChannelId: String,
    val expectedDestinationNestedChannelName: String,
    val location: DeviceInsertionLocation,
)

data class TopLevelDeviceChainAddressRequest(
    val target: PopupBrowserTarget,
    val trackIndex: Int?,
    val expectedChannelId: String,
)

data class TopLevelDeviceAddressRequest(
    val chain: TopLevelDeviceChainAddressRequest,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
)

data class TopLevelDeviceCrossChainTransferRequest(
    val source: TopLevelDeviceAddressRequest,
    val destination: TopLevelDeviceChainAddressRequest,
    val location: DeviceInsertionLocation,
)

data class TopLevelDeviceCrossChainTransferResult(
    val sourceChannelId: String,
    val destinationChannelId: String,
)

data class TopLevelDeviceIdentityRequest(
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
    val expectedDeviceType: String,
)

enum class TopLevelDeviceBatchMovePlacement {
    START,
    END,
    BEFORE,
    AFTER,
}

data class TopLevelDeviceBatchMoveRequest(
    val sourceChain: TopLevelDeviceChainAddressRequest,
    val sources: List<TopLevelDeviceIdentityRequest>,
    val destination: TopLevelDeviceChainAddressRequest,
    val placement: TopLevelDeviceBatchMovePlacement,
    val destinationDevice: TopLevelDeviceIdentityRequest?,
)

data class DeviceActiveChainUpdateRequest(
    val target: TopLevelDeviceAddressRequest,
    val expectedChainCount: Int,
    val expectedActiveChainIndex: Int,
    val activeChainIndex: Int,
)

data class NestedDeviceActiveChainUpdateRequest(
    val address: NestedDeviceParameterAddressRequest,
    val expectedChainCount: Int,
    val expectedActiveChainIndex: Int,
    val activeChainIndex: Int,
)

data class NestedDeviceUiUpdateRequest(
    val target: NestedDeviceParameterAddressRequest,
    val windowOpen: Boolean? = null,
    val expanded: Boolean? = null,
    val macroSectionVisible: Boolean? = null,
    val remoteControlsSectionVisible: Boolean? = null,
    val parameterPageSectionVisible: Boolean? = null,
)

enum class PopupBrowserOperation {
    INSERT_START,
    INSERT_END,
    REPLACE,
    INSERT_CLIP,
}

enum class PopupBrowserTarget {
    TRACK,
    MASTER,
}

enum class PopupBrowserColumn {
    SMART_COLLECTION,
    LOCATION,
    DEVICE,
    CATEGORY,
    TAG,
    DEVICE_TYPE,
    FILE_TYPE,
    CREATOR,
    RESULTS,
}

data class PopupBrowserContextGuard(
    val operation: PopupBrowserOperation,
    val trackIndex: Int?,
    val expectedChannelId: String,
    val deviceIndex: Int? = null,
    val expectedDeviceName: String? = null,
    val expectedPresetName: String? = null,
    val target: PopupBrowserTarget = PopupBrowserTarget.TRACK,
    val sceneIndex: Int? = null,
    val expectedSceneName: String? = null,
    val expectedHasContent: Boolean? = null,
)

data class PopupBrowserContentTypeRequest(
    val context: PopupBrowserContextGuard,
    val contentTypeIndex: Int,
    val expectedContentTypeName: String,
)

data class PopupBrowserFilterRequest(
    val context: PopupBrowserContextGuard,
    val column: PopupBrowserColumn,
    val itemBankIndex: Int,
    val expectedItemName: String,
)

data class PopupBrowserPageRequest(
    val context: PopupBrowserContextGuard,
    val column: PopupBrowserColumn,
    val startIndex: Int,
)

data class PopupBrowserResultRequest(
    val context: PopupBrowserContextGuard,
    val resultBankIndex: Int,
    val expectedResultName: String,
)

data class PopupBrowserAuditionRequest(
    val context: PopupBrowserContextGuard,
    val shouldAudition: Boolean,
)

data class PopupBrowserCommitRequest(
    val context: PopupBrowserContextGuard,
    val resultBankIndex: Int,
    val expectedResultName: String,
)

data class DeviceAddressRequest(
    val trackIndex: Int,
    val expectedChannelId: String,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
)

enum class DeviceMovePlacement {
    BEFORE,
    AFTER,
}

data class DeviceMoveRequest(
    val source: DeviceAddressRequest,
    val destination: DeviceAddressRequest,
    val placement: DeviceMovePlacement,
)

data class DeviceEnabledUpdateRequest(
    val target: DeviceAddressRequest,
    val enabled: Boolean,
)

data class DeviceUiUpdateRequest(
    val target: DeviceAddressRequest,
    val windowOpen: Boolean?,
    val expanded: Boolean?,
    val macroSectionVisible: Boolean?,
    val remoteControlsSectionVisible: Boolean?,
    val parameterPageSectionVisible: Boolean?,
)

enum class TrackMovePlacement {
    BEFORE,
    AFTER,
}

data class TrackMoveRequest(
    val sourceTrackIndex: Int,
    val expectedSourceChannelId: String,
    val destinationTrackIndex: Int,
    val expectedDestinationChannelId: String,
    val placement: TrackMovePlacement,
)

data class TrackBatchMoveRequest(
    val sources: List<TrackAddressRequest>,
    val destination: TrackAddressRequest,
    val placement: TrackMovePlacement,
)

data class TrackBatchCopyRequest(
    val sources: List<TrackAddressRequest>,
    val destination: TrackAddressRequest,
    val placement: TrackMovePlacement,
)

interface ProjectCommands {
    fun invokeApplicationAction(request: ApplicationActionInvokeRequest): ApplicationActionSnapshot

    fun undo()

    fun redo()

    fun setTrackBankPage(startIndex: Int)

    fun setMasterMixer(request: MasterMixerUpdateRequest): String

    fun setTrackColor(request: TrackColorUpdateRequest): String

    fun setTrackGroupExpanded(request: TrackGroupExpandedUpdateRequest): String

    fun navigateTrackUi(request: TrackUiNavigationRequest): String

    fun enterTrackGroup(request: TrackGroupEnterRequest): TrackGroupNavigationResult

    fun navigateToParentTrackGroup(
        request: TrackGroupParentNavigationRequest,
    ): TrackGroupNavigationResult

    fun setMasterColor(request: MasterColorUpdateRequest): String

    fun setSceneBankPage(startIndex: Int)

    fun setProjectCue(request: ProjectCueUpdateRequest)

    fun clearProjectTrackStates(request: ProjectTrackStateClearRequest)

    fun createCueMarker()

    fun renameCueMarker(request: CueMarkerRenameRequest)

    fun moveCueMarker(request: CueMarkerMoveRequest)

    fun launchCueMarker(request: CueMarkerLaunchRequest)

    fun deleteCueMarker(request: CueMarkerAddressRequest)

    fun prepareLauncherClip(request: LauncherClipTargetRequest)

    fun setTrackMixer(request: TrackMixerUpdateRequest): String

    fun auditionTrackNotes(request: TrackNotesAuditionRequest): TrackNotesAuditionResult

    fun stopTrackNotesAudition(request: TrackNotesAuditionStopRequest): TrackNotesAuditionStopResult

    fun setTracksMixer(requests: List<TrackMixerUpdateRequest>): List<String>

    fun setTrackPerformanceRouting(request: TrackPerformanceRoutingUpdateRequest): String

    fun setTrackSend(request: TrackSendUpdateRequest): TrackSendUpdateResult

    fun insertDevice(request: DeviceInsertRequest): String

    fun replaceDevice(request: DeviceReplaceRequest): String

    fun focusDeviceParameters(request: DeviceParameterFocusRequest): String

    fun setDeviceRemoteControl(request: DeviceRemoteControlUpdateRequest): DeviceRemoteControlUpdateResult

    fun manageDeviceRemoteControlAutomation(
        request: DeviceRemoteControlAutomationRequest,
    ): RemoteControlAutomationResult

    fun setDeviceDirectParameter(request: DeviceDirectParameterUpdateRequest): DeviceDirectParameterUpdateResult

    fun setDeviceDirectParameterPage(request: DeviceDirectParameterPageRequest): String

    fun setDevicePresetFilter(request: DevicePresetFilterRequest): String

    fun loadDevicePreset(request: DevicePresetLoadRequest): String

    fun setDeviceNestedBankPage(request: DeviceNestedBankPageRequest): String

    fun setDeviceNestedDevicePage(request: DeviceNestedDevicePageRequest): String

    fun setDeviceNestedChannelMixer(
        request: DeviceNestedChannelMixerUpdateRequest,
    ): DeviceNestedChannelMixerUpdateResult

    fun focusNestedDeviceParameters(request: NestedDeviceParameterFocusRequest): String

    fun setNestedDeviceRemoteControl(
        request: NestedDeviceRemoteControlUpdateRequest,
    ): DeviceRemoteControlUpdateResult

    fun manageNestedDeviceRemoteControlAutomation(
        request: NestedDeviceRemoteControlAutomationRequest,
    ): RemoteControlAutomationResult

    fun setNestedDeviceDirectParameter(
        request: NestedDeviceDirectParameterUpdateRequest,
    ): DeviceDirectParameterUpdateResult

    fun setNestedDeviceDirectParameterPage(request: NestedDeviceDirectParameterPageRequest): String

    fun setNestedDevicePresetFilter(request: NestedDevicePresetFilterRequest): String

    fun loadNestedDevicePreset(request: NestedDevicePresetLoadRequest): String

    fun copyNestedDeviceToChain(request: NestedDeviceCrossChainTransferRequest): String

    fun moveNestedDeviceToChain(request: NestedDeviceCrossChainTransferRequest): String

    fun copyTopLevelDeviceToChain(
        request: TopLevelDeviceCrossChainTransferRequest,
    ): TopLevelDeviceCrossChainTransferResult

    fun moveTopLevelDeviceToChain(
        request: TopLevelDeviceCrossChainTransferRequest,
    ): TopLevelDeviceCrossChainTransferResult

    fun moveTopLevelDevicesBatch(
        request: TopLevelDeviceBatchMoveRequest,
    ): TopLevelDeviceCrossChainTransferResult

    fun setDeviceActiveChain(request: DeviceActiveChainUpdateRequest): String

    fun setNestedDeviceActiveChain(request: NestedDeviceActiveChainUpdateRequest): String

    fun setNestedDeviceUi(request: NestedDeviceUiUpdateRequest): String

    fun insertDeviceNestedDevice(request: DeviceNestedDeviceInsertRequest): String

    fun replaceDeviceNestedDevice(request: DeviceNestedDeviceReplaceRequest): String

    fun setDeviceNestedDeviceEnabled(request: DeviceNestedDeviceEnabledUpdateRequest): String

    fun duplicateDeviceNestedDevice(request: DeviceNestedDeviceAddressRequest): String

    fun moveDeviceNestedDevice(request: DeviceNestedDeviceMoveRequest): String

    fun deleteDeviceNestedDevice(request: DeviceNestedDeviceAddressRequest)

    fun openPopupBrowser(context: PopupBrowserContextGuard): String

    fun setPopupBrowserContentType(request: PopupBrowserContentTypeRequest): String

    fun setPopupBrowserFilter(request: PopupBrowserFilterRequest): String

    fun setPopupBrowserPage(request: PopupBrowserPageRequest): String

    fun setPopupBrowserResult(request: PopupBrowserResultRequest): String

    fun setPopupBrowserAudition(request: PopupBrowserAuditionRequest): String

    fun commitPopupBrowser(request: PopupBrowserCommitRequest): String

    fun cancelPopupBrowser(context: PopupBrowserContextGuard): String

    fun setDeviceEnabled(request: DeviceEnabledUpdateRequest): String

    fun setDeviceUi(request: DeviceUiUpdateRequest): String

    fun duplicateDevice(request: DeviceAddressRequest): String

    fun moveDevice(request: DeviceMoveRequest)

    fun deleteDevice(request: DeviceAddressRequest)

    fun duplicateTrack(request: TrackAddressRequest): String

    fun moveTrack(request: TrackMoveRequest)

    fun moveTracks(request: TrackBatchMoveRequest)

    fun copyTracks(request: TrackBatchCopyRequest)

    fun deleteTrack(request: TrackAddressRequest)

    fun createTrack(request: TrackCreateRequest)

    fun renameTrack(request: TrackRenameRequest): String

    fun createScenes(request: SceneBatchCreateRequest)

    fun createSceneFromPlayingLauncherClips()

    fun selectSceneInEditor(request: SceneTargetRequest)

    fun showSceneInEditor(request: SceneTargetRequest)

    fun renameScene(request: SceneRenameRequest)

    fun setSceneColor(request: SceneColorUpdateRequest)

    fun duplicateScene(request: SceneTargetRequest)

    fun moveScene(request: SceneMoveRequest)

    fun copyScenes(request: SceneBatchTransferRequest)

    fun moveScenes(request: SceneBatchTransferRequest)

    fun deleteScene(request: SceneTargetRequest)

    fun launchScene(request: SceneLaunchRequest)

    fun launchLauncherClip(request: LauncherClipLaunchRequest): String

    fun launchLastTrackLauncherClip(request: TrackLastLauncherClipLaunchRequest): String

    fun releaseSceneLaunch(request: SceneLaunchReleaseRequest)

    fun releaseLauncherClipLaunch(request: LauncherClipAddressRequest): String

    fun stopTrackLauncher(request: TrackLauncherStopRequest): String

    fun recordLauncherClip(request: LauncherClipRecordRequest): String

    fun selectLauncherSlot(request: LauncherSlotTargetRequest): String

    fun showLauncherSlotInEditor(request: LauncherSlotTargetRequest): String

    fun createLauncherClipAtOrAfter(request: LauncherClipCreateAtOrAfterRequest): String

    fun recordLauncherClipAtOrAfter(request: LauncherClipRecordAtOrAfterRequest): String

    fun selectAbsoluteLauncherSlot(request: LauncherAbsoluteSlotSelectRequest): String

    fun duplicateLauncherClipUnspecified(request: LauncherClipDuplicateUnspecifiedRequest): String

    fun copyLauncherClip(request: LauncherClipTransferRequest)

    fun moveLauncherClip(request: LauncherClipTransferRequest)

    fun deleteLauncherClip(request: LauncherClipDeleteRequest)

    fun setLauncherClipColor(request: LauncherClipColorUpdateRequest): String

    fun stopLauncher(request: LauncherStopRequest)

    fun returnAllToArrangement()

    fun returnTrackToArrangement(request: TrackAddressRequest): String
}

object UnavailableProjectCommands : ProjectCommands {
    override fun invokeApplicationAction(request: ApplicationActionInvokeRequest): ApplicationActionSnapshot {
        error("Project commands are not available")
    }

    override fun undo() {
        error("Project commands are not available")
    }

    override fun redo() {
        error("Project commands are not available")
    }

    override fun setTrackBankPage(startIndex: Int) {
        error("Project commands are not available")
    }

    override fun setMasterMixer(request: MasterMixerUpdateRequest): String {
        error("Project commands are not available")
    }

    override fun setTrackColor(request: TrackColorUpdateRequest): String {
        error("Project commands are not available")
    }

    override fun setTrackGroupExpanded(request: TrackGroupExpandedUpdateRequest): String {
        error("Project commands are not available")
    }

    override fun navigateTrackUi(request: TrackUiNavigationRequest): String {
        error("Project commands are not available")
    }

    override fun enterTrackGroup(request: TrackGroupEnterRequest): TrackGroupNavigationResult {
        error("Project commands are not available")
    }

    override fun navigateToParentTrackGroup(
        request: TrackGroupParentNavigationRequest,
    ): TrackGroupNavigationResult {
        error("Project commands are not available")
    }

    override fun setMasterColor(request: MasterColorUpdateRequest): String {
        error("Project commands are not available")
    }

    override fun setSceneBankPage(startIndex: Int) {
        error("Project commands are not available")
    }

    override fun setProjectCue(request: ProjectCueUpdateRequest) {
        error("Project commands are not available")
    }

    override fun clearProjectTrackStates(request: ProjectTrackStateClearRequest) {
        error("Project commands are not available")
    }

    override fun createCueMarker() {
        error("Project commands are not available")
    }

    override fun renameCueMarker(request: CueMarkerRenameRequest) {
        error("Project commands are not available")
    }

    override fun moveCueMarker(request: CueMarkerMoveRequest) {
        error("Project commands are not available")
    }

    override fun launchCueMarker(request: CueMarkerLaunchRequest) {
        error("Project commands are not available")
    }

    override fun deleteCueMarker(request: CueMarkerAddressRequest) {
        error("Project commands are not available")
    }

    override fun prepareLauncherClip(request: LauncherClipTargetRequest) {
        error("Project commands are not available")
    }

    override fun setTrackMixer(request: TrackMixerUpdateRequest): String {
        error("Project commands are not available")
    }

    override fun auditionTrackNotes(request: TrackNotesAuditionRequest): TrackNotesAuditionResult {
        error("Project commands are not available")
    }

    override fun stopTrackNotesAudition(request: TrackNotesAuditionStopRequest): TrackNotesAuditionStopResult {
        error("Project commands are not available")
    }

    override fun setTracksMixer(requests: List<TrackMixerUpdateRequest>): List<String> {
        error("Project commands are not available")
    }

    override fun setTrackPerformanceRouting(request: TrackPerformanceRoutingUpdateRequest): String {
        error("Project commands are not available")
    }

    override fun setTrackSend(request: TrackSendUpdateRequest): TrackSendUpdateResult {
        error("Project commands are not available")
    }

    override fun insertDevice(request: DeviceInsertRequest): String {
        error("Project commands are not available")
    }

    override fun replaceDevice(request: DeviceReplaceRequest): String {
        error("Project commands are not available")
    }

    override fun focusDeviceParameters(request: DeviceParameterFocusRequest): String {
        error("Project commands are not available")
    }

    override fun setDeviceRemoteControl(request: DeviceRemoteControlUpdateRequest): DeviceRemoteControlUpdateResult {
        error("Project commands are not available")
    }

    override fun manageDeviceRemoteControlAutomation(
        request: DeviceRemoteControlAutomationRequest,
    ): RemoteControlAutomationResult = error("Project commands are not available")

    override fun setDeviceDirectParameter(
        request: DeviceDirectParameterUpdateRequest,
    ): DeviceDirectParameterUpdateResult {
        error("Project commands are not available")
    }

    override fun setDeviceDirectParameterPage(request: DeviceDirectParameterPageRequest): String {
        error("Project commands are not available")
    }

    override fun setDevicePresetFilter(request: DevicePresetFilterRequest): String {
        error("Project commands are not available")
    }

    override fun loadDevicePreset(request: DevicePresetLoadRequest): String {
        error("Project commands are not available")
    }

    override fun setDeviceNestedBankPage(request: DeviceNestedBankPageRequest): String {
        error("Project commands are not available")
    }

    override fun setDeviceNestedDevicePage(request: DeviceNestedDevicePageRequest): String {
        error("Project commands are not available")
    }

    override fun setDeviceNestedChannelMixer(
        request: DeviceNestedChannelMixerUpdateRequest,
    ): DeviceNestedChannelMixerUpdateResult {
        error("Project commands are not available")
    }

    override fun focusNestedDeviceParameters(request: NestedDeviceParameterFocusRequest): String {
        error("Project commands are not available")
    }

    override fun setNestedDeviceRemoteControl(
        request: NestedDeviceRemoteControlUpdateRequest,
    ): DeviceRemoteControlUpdateResult = error("Project commands are not available")

    override fun manageNestedDeviceRemoteControlAutomation(
        request: NestedDeviceRemoteControlAutomationRequest,
    ): RemoteControlAutomationResult = error("Project commands are not available")

    override fun setNestedDeviceDirectParameter(
        request: NestedDeviceDirectParameterUpdateRequest,
    ): DeviceDirectParameterUpdateResult = error("Project commands are not available")

    override fun setNestedDeviceDirectParameterPage(request: NestedDeviceDirectParameterPageRequest): String {
        error("Project commands are not available")
    }

    override fun setNestedDevicePresetFilter(request: NestedDevicePresetFilterRequest): String {
        error("Project commands are not available")
    }

    override fun loadNestedDevicePreset(request: NestedDevicePresetLoadRequest): String {
        error("Project commands are not available")
    }

    override fun copyNestedDeviceToChain(request: NestedDeviceCrossChainTransferRequest): String {
        error("Project commands are not available")
    }

    override fun moveNestedDeviceToChain(request: NestedDeviceCrossChainTransferRequest): String {
        error("Project commands are not available")
    }

    override fun copyTopLevelDeviceToChain(
        request: TopLevelDeviceCrossChainTransferRequest,
    ): TopLevelDeviceCrossChainTransferResult {
        error("Project commands are not available")
    }

    override fun moveTopLevelDeviceToChain(
        request: TopLevelDeviceCrossChainTransferRequest,
    ): TopLevelDeviceCrossChainTransferResult {
        error("Project commands are not available")
    }

    override fun moveTopLevelDevicesBatch(
        request: TopLevelDeviceBatchMoveRequest,
    ): TopLevelDeviceCrossChainTransferResult {
        error("Project commands are not available")
    }

    override fun setDeviceActiveChain(request: DeviceActiveChainUpdateRequest): String {
        error("Project commands are not available")
    }

    override fun setNestedDeviceActiveChain(request: NestedDeviceActiveChainUpdateRequest): String {
        error("Project commands are not available")
    }

    override fun setNestedDeviceUi(request: NestedDeviceUiUpdateRequest): String {
        error("Project commands are not available")
    }

    override fun insertDeviceNestedDevice(request: DeviceNestedDeviceInsertRequest): String {
        error("Project commands are not available")
    }

    override fun replaceDeviceNestedDevice(request: DeviceNestedDeviceReplaceRequest): String {
        error("Project commands are not available")
    }

    override fun setDeviceNestedDeviceEnabled(request: DeviceNestedDeviceEnabledUpdateRequest): String {
        error("Project commands are not available")
    }

    override fun duplicateDeviceNestedDevice(request: DeviceNestedDeviceAddressRequest): String {
        error("Project commands are not available")
    }

    override fun moveDeviceNestedDevice(request: DeviceNestedDeviceMoveRequest): String {
        error("Project commands are not available")
    }

    override fun deleteDeviceNestedDevice(request: DeviceNestedDeviceAddressRequest) {
        error("Project commands are not available")
    }

    override fun openPopupBrowser(context: PopupBrowserContextGuard): String {
        error("Project commands are not available")
    }

    override fun setPopupBrowserContentType(request: PopupBrowserContentTypeRequest): String {
        error("Project commands are not available")
    }

    override fun setPopupBrowserFilter(request: PopupBrowserFilterRequest): String {
        error("Project commands are not available")
    }

    override fun setPopupBrowserPage(request: PopupBrowserPageRequest): String {
        error("Project commands are not available")
    }

    override fun setPopupBrowserResult(request: PopupBrowserResultRequest): String {
        error("Project commands are not available")
    }

    override fun setPopupBrowserAudition(request: PopupBrowserAuditionRequest): String {
        error("Project commands are not available")
    }

    override fun commitPopupBrowser(request: PopupBrowserCommitRequest): String {
        error("Project commands are not available")
    }

    override fun cancelPopupBrowser(context: PopupBrowserContextGuard): String {
        error("Project commands are not available")
    }

    override fun setDeviceEnabled(request: DeviceEnabledUpdateRequest): String {
        error("Project commands are not available")
    }

    override fun setDeviceUi(request: DeviceUiUpdateRequest): String {
        error("Project commands are not available")
    }

    override fun duplicateDevice(request: DeviceAddressRequest): String {
        error("Project commands are not available")
    }

    override fun moveDevice(request: DeviceMoveRequest) {
        error("Project commands are not available")
    }

    override fun deleteDevice(request: DeviceAddressRequest) {
        error("Project commands are not available")
    }

    override fun duplicateTrack(request: TrackAddressRequest): String {
        error("Project commands are not available")
    }

    override fun moveTrack(request: TrackMoveRequest) {
        error("Project commands are not available")
    }

    override fun moveTracks(request: TrackBatchMoveRequest) {
        error("Project commands are not available")
    }

    override fun copyTracks(request: TrackBatchCopyRequest) {
        error("Project commands are not available")
    }

    override fun deleteTrack(request: TrackAddressRequest) {
        error("Project commands are not available")
    }

    override fun createTrack(request: TrackCreateRequest) {
        error("Project commands are not available")
    }

    override fun renameTrack(request: TrackRenameRequest): String {
        error("Project commands are not available")
    }

    override fun createScenes(request: SceneBatchCreateRequest) {
        error("Project commands are not available")
    }

    override fun createSceneFromPlayingLauncherClips() {
        error("Project commands are not available")
    }

    override fun selectSceneInEditor(request: SceneTargetRequest) {
        error("Project commands are not available")
    }

    override fun showSceneInEditor(request: SceneTargetRequest) {
        error("Project commands are not available")
    }

    override fun renameScene(request: SceneRenameRequest) {
        error("Project commands are not available")
    }

    override fun setSceneColor(request: SceneColorUpdateRequest) {
        error("Project commands are not available")
    }

    override fun duplicateScene(request: SceneTargetRequest) {
        error("Project commands are not available")
    }

    override fun moveScene(request: SceneMoveRequest) {
        error("Project commands are not available")
    }

    override fun copyScenes(request: SceneBatchTransferRequest) {
        error("Project commands are not available")
    }

    override fun moveScenes(request: SceneBatchTransferRequest) {
        error("Project commands are not available")
    }

    override fun deleteScene(request: SceneTargetRequest) {
        error("Project commands are not available")
    }

    override fun launchScene(request: SceneLaunchRequest) {
        error("Project commands are not available")
    }

    override fun launchLauncherClip(request: LauncherClipLaunchRequest): String {
        error("Project commands are not available")
    }

    override fun launchLastTrackLauncherClip(request: TrackLastLauncherClipLaunchRequest): String {
        error("Project commands are not available")
    }

    override fun releaseSceneLaunch(request: SceneLaunchReleaseRequest) {
        error("Project commands are not available")
    }

    override fun releaseLauncherClipLaunch(request: LauncherClipAddressRequest): String {
        error("Project commands are not available")
    }

    override fun stopTrackLauncher(request: TrackLauncherStopRequest): String {
        error("Project commands are not available")
    }

    override fun recordLauncherClip(request: LauncherClipRecordRequest): String {
        error("Project commands are not available")
    }

    override fun selectLauncherSlot(request: LauncherSlotTargetRequest): String {
        error("Project commands are not available")
    }

    override fun showLauncherSlotInEditor(request: LauncherSlotTargetRequest): String {
        error("Project commands are not available")
    }

    override fun createLauncherClipAtOrAfter(request: LauncherClipCreateAtOrAfterRequest): String {
        error("Project commands are not available")
    }

    override fun recordLauncherClipAtOrAfter(request: LauncherClipRecordAtOrAfterRequest): String {
        error("Project commands are not available")
    }

    override fun selectAbsoluteLauncherSlot(request: LauncherAbsoluteSlotSelectRequest): String {
        error("Project commands are not available")
    }

    override fun duplicateLauncherClipUnspecified(request: LauncherClipDuplicateUnspecifiedRequest): String {
        error("Project commands are not available")
    }

    override fun copyLauncherClip(request: LauncherClipTransferRequest) {
        error("Project commands are not available")
    }

    override fun moveLauncherClip(request: LauncherClipTransferRequest) {
        error("Project commands are not available")
    }

    override fun deleteLauncherClip(request: LauncherClipDeleteRequest) {
        error("Project commands are not available")
    }

    override fun setLauncherClipColor(request: LauncherClipColorUpdateRequest): String {
        error("Project commands are not available")
    }

    override fun stopLauncher(request: LauncherStopRequest) {
        error("Project commands are not available")
    }

    override fun returnAllToArrangement() {
        error("Project commands are not available")
    }

    override fun returnTrackToArrangement(request: TrackAddressRequest): String {
        error("Project commands are not available")
    }
}
