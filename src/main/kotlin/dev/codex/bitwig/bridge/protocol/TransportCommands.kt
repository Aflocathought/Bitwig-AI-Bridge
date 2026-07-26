package dev.codex.bitwig.bridge.protocol

data class TransportSettingsRequest(
    val arrangerOverdubEnabled: Boolean?,
    val launcherOverdubEnabled: Boolean?,
    val loopEnabled: Boolean?,
    val loopStartBeats: Double?,
    val loopDurationBeats: Double?,
    val punchInEnabled: Boolean?,
    val punchOutEnabled: Boolean?,
    val punchInPositionBeats: Double?,
    val punchOutPositionBeats: Double?,
    val metronomeEnabled: Boolean?,
    val metronomeTicksEnabled: Boolean?,
    val metronomeVolumeNormalized: Double?,
    val preRoll: String?,
    val timeSignatureNumerator: Int?,
    val timeSignatureDenominator: Int?,
    val fillModeActive: Boolean?,
    val defaultLaunchQuantization: String?,
    val metronomeAudibleDuringPreRoll: Boolean?,
    val playStartPositionBeats: Double?,
    val crossfadeNormalized: Double?,
    val clipLauncherPostRecordingAction: String?,
    val clipLauncherPostRecordingTimeOffsetBeats: Double?,
)

data class AutomationWriteSettingsRequest(
    val mode: String?,
    val arrangerEnabled: Boolean?,
    val launcherEnabled: Boolean?,
    val resetOverrides: Boolean,
)

data class RecordingQuantizationSettingsRequest(
    val grid: String?,
    val quantizeNoteLength: Boolean?,
)

data class TransportNavigationRequest(
    val expectedPlaying: Boolean,
    val expectedRecording: Boolean,
    val expectedPositionBeats: Double,
    val expectedPlayStartPositionBeats: Double,
)

interface TransportCommands {
    fun play()
    fun continuePlayback(request: TransportNavigationRequest)
    fun restartPlayback(request: TransportNavigationRequest)
    fun jumpToPlayStartPosition(request: TransportNavigationRequest)
    fun stop()
    fun startRecording()
    fun setTempo(bpm: Double)
    fun setPosition(positionBeats: Double)
    fun setSettings(request: TransportSettingsRequest)
    fun setAutomationWrite(request: AutomationWriteSettingsRequest)
    fun setRecordingQuantization(request: RecordingQuantizationSettingsRequest)
    fun setAudioEngineActive(active: Boolean)
}

internal object UnavailableTransportCommands : TransportCommands {
    override fun play() = unavailable()
    override fun continuePlayback(request: TransportNavigationRequest) = unavailable()
    override fun restartPlayback(request: TransportNavigationRequest) = unavailable()
    override fun jumpToPlayStartPosition(request: TransportNavigationRequest) = unavailable()
    override fun stop() = unavailable()
    override fun startRecording() = unavailable()
    override fun setTempo(bpm: Double) = unavailable()
    override fun setPosition(positionBeats: Double) = unavailable()
    override fun setSettings(request: TransportSettingsRequest) = unavailable()
    override fun setAutomationWrite(request: AutomationWriteSettingsRequest) = unavailable()
    override fun setRecordingQuantization(request: RecordingQuantizationSettingsRequest) = unavailable()
    override fun setAudioEngineActive(active: Boolean) = unavailable()
    private fun unavailable(): Nothing = error("Transport commands are not configured")
}
