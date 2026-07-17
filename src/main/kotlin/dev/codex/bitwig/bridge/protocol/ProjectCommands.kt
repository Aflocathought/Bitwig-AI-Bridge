package dev.codex.bitwig.bridge.protocol

data class LauncherPatternSnapshot(
    val sceneIndex: Int,
    val name: String,
)

data class ProjectDeviceSnapshot(
    val index: Int,
    val name: String,
    val presetName: String,
    val deviceType: String,
)

data class ProjectTrackSnapshot(
    val index: Int,
    val position: Int,
    val name: String,
    val trackType: String,
    val canHoldNoteData: Boolean,
    val primaryDeviceExists: Boolean,
    val primaryDeviceName: String,
    val primaryDevicePresetName: String,
    val primaryDeviceType: String,
    val launcherPatternCount: Int,
    val launcherPatterns: List<LauncherPatternSnapshot>,
    val launcherPatternsTruncated: Boolean,
    val deviceCount: Int = 0,
    val deviceCapacity: Int = 0,
    val devicesTruncated: Boolean = false,
    val devices: List<ProjectDeviceSnapshot> = emptyList(),
    val instrumentDevices: List<ProjectDeviceSnapshot> = emptyList(),
)

data class ProjectSnapshot(
    val ready: Boolean = false,
    val totalTrackCount: Int = 0,
    val totalSceneCount: Int = 0,
    val trackCapacity: Int = 0,
    val sceneCapacity: Int = 0,
    val tracksTruncated: Boolean = false,
    val arrangerClipEnumerationSupported: Boolean = false,
    val tracks: List<ProjectTrackSnapshot> = emptyList(),
)

data class LauncherClipTargetRequest(
    val trackIndex: Int,
    val sceneIndex: Int,
    val createIfMissing: Boolean,
    val clipLengthBeats: Int,
)

interface ProjectCommands {
    fun prepareLauncherClip(request: LauncherClipTargetRequest)
}

object UnavailableProjectCommands : ProjectCommands {
    override fun prepareLauncherClip(request: LauncherClipTargetRequest) {
        error("Project commands are not available")
    }
}
