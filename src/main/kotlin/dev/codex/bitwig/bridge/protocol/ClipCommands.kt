package dev.codex.bitwig.bridge.protocol

enum class ClipTarget {
    LAUNCHER,
    ARRANGER,
}

data class MidiNoteEvent(
    val step: Int,
    val pitch: Int,
    val velocity: Int,
    val durationBeats: Double,
    val channel: Int,
    val expression: NoteExpression? = null,
)

data class NoteExpression(
    val releaseVelocityNormalized: Double? = null,
    val velocitySpread: Double? = null,
    val pan: Double? = null,
    val timbre: Double? = null,
    val pressure: Double? = null,
    val gain: Double? = null,
    val transpose: Double? = null,
    val chance: Double? = null,
    val occurrence: String? = null,
    val recurrenceLength: Int? = null,
    val recurrenceMask: Int? = null,
    val repeatCount: Int? = null,
    val repeatCurve: Double? = null,
    val repeatVelocityEnd: Double? = null,
    val repeatVelocityCurve: Double? = null,
    val muted: Boolean? = null,
)

data class ClipWriteRequest(
    val target: ClipTarget,
    val stepSizeBeats: Double,
    val replaceExisting: Boolean,
    val notes: List<MidiNoteEvent>,
)

data class ClipPropertiesSnapshot(
    val name: String = "",
    val shuffleEnabled: Boolean = false,
    val accentNormalized: Double = 0.0,
    val accentRaw: Double = 0.0,
    val accentDisplay: String = "",
    val playStartBeats: Double = 0.0,
    val playStopBeats: Double = 0.0,
    val loopEnabled: Boolean = false,
    val loopStartBeats: Double = 0.0,
    val loopLengthBeats: Double = 0.0,
    val launchQuantization: String = "default",
    val useLoopStartAsQuantizationReference: Boolean = false,
    val launchLegato: Boolean = false,
    val launchMode: String = "default",
    val colorRed: Float = 0f,
    val colorGreen: Float = 0f,
    val colorBlue: Float = 0f,
    val noteGridStepSizeBeats: Double = 0.25,
    val noteGridStepCapacity: Int = 512,
    val noteGridStartStep: Int = 0,
    val noteGridEndStepExclusive: Int = 512,
    val canScrollStepsBackwards: Boolean = false,
    val canScrollStepsForwards: Boolean = false,
    val noteGridWindowMayExcludeNotes: Boolean = false,
    val playingStep: Int = -1,
    val observedNoteCount: Int = 0,
    val notesTruncated: Boolean = false,
    val notes: List<ClipNoteSnapshot> = emptyList(),
)

data class ClipNoteSnapshot(
    val step: Int,
    val startBeat: Double,
    val pitch: Int,
    val channel: Int,
    val durationBeats: Double,
    val velocityNormalized: Double,
    val velocityMidi: Int,
    val selected: Boolean,
    val releaseVelocityNormalized: Double,
    val velocitySpread: Double,
    val pan: Double,
    val timbre: Double,
    val pressure: Double,
    val gain: Double,
    val transpose: Double,
    val chanceEnabled: Boolean,
    val chance: Double,
    val occurrenceEnabled: Boolean,
    val occurrence: String,
    val recurrenceEnabled: Boolean,
    val recurrenceLength: Int,
    val recurrenceMask: Int,
    val repeatEnabled: Boolean,
    val repeatCount: Int,
    val repeatCurve: Double,
    val repeatVelocityEnd: Double,
    val repeatVelocityCurve: Double,
    val muted: Boolean,
)

data class ClipPropertiesUpdateRequest(
    val name: String? = null,
    val shuffleEnabled: Boolean? = null,
    val accentNormalized: Double? = null,
    val playStartBeats: Double? = null,
    val playStopBeats: Double? = null,
    val loopEnabled: Boolean? = null,
    val loopStartBeats: Double? = null,
    val loopLengthBeats: Double? = null,
    val launchQuantization: String? = null,
    val useLoopStartAsQuantizationReference: Boolean? = null,
    val launchLegato: Boolean? = null,
    val launchMode: String? = null,
    val colorRed: Float? = null,
    val colorGreen: Float? = null,
    val colorBlue: Float? = null,
)

data class ClipNoteAddress(
    val step: Int,
    val pitch: Int,
    val channel: Int,
)

data class ClipNoteMove(
    val sourceStep: Int,
    val sourcePitch: Int,
    val destinationStep: Int,
    val destinationPitch: Int,
    val channel: Int,
)

data class ClipNoteUpdate(
    val address: ClipNoteAddress,
    val durationBeats: Double? = null,
    val velocityNormalized: Double? = null,
    val expression: NoteExpression = NoteExpression(),
    val chanceEnabled: Boolean? = null,
    val occurrenceEnabled: Boolean? = null,
    val recurrenceEnabled: Boolean? = null,
    val repeatEnabled: Boolean? = null,
)

data class ClipNoteEditRequest(
    val stepSizeBeats: Double,
    val clearNotes: List<ClipNoteAddress>,
    val moveNotes: List<ClipNoteMove>,
    val updateNotes: List<ClipNoteUpdate> = emptyList(),
)

data class LauncherClipTransformRequest(
    val stepSizeBeats: Double,
    val transposeSemitones: Int? = null,
    val quantizeAmount: Double? = null,
)

data class ClipTrackSnapshot(
    val exists: Boolean = false,
    val channelId: String = "",
    val name: String = "",
    val position: Int = -1,
    val trackType: String = "",
    val canHoldNoteData: Boolean = false,
)

data class SelectedArrangerClipGuardRequest(
    val expectedProjectName: String,
    val expectedTrackChannelId: String,
    val expectedTrackName: String,
    val expectedTrackPosition: Int,
    val expectedPlayStartBeats: Double,
    val expectedPlayStopBeats: Double,
    val expectedLoopEnabled: Boolean,
    val expectedLoopStartBeats: Double,
    val expectedLoopLengthBeats: Double,
    val expectedColorRed: Float,
    val expectedColorGreen: Float,
    val expectedColorBlue: Float,
    val expectedShuffleEnabled: Boolean? = null,
    val expectedAccentNormalized: Double? = null,
    val expectedNoteGridStepSizeBeats: Double? = null,
    val expectedObservedNoteCount: Int? = null,
    val expectedNotesTruncated: Boolean? = null,
)

data class SelectedLauncherClipGuardRequest(
    val expectedProjectName: String,
    val trackIndex: Int,
    val expectedTrackChannelId: String,
    val expectedTrackName: String,
    val expectedTrackPosition: Int,
    val sceneIndex: Int,
    val expectedSceneName: String,
    val expectedClipName: String,
    val expectedPlayStartBeats: Double,
    val expectedPlayStopBeats: Double,
    val expectedLoopEnabled: Boolean,
    val expectedLoopStartBeats: Double,
    val expectedLoopLengthBeats: Double,
    val expectedColorRed: Float,
    val expectedColorGreen: Float,
    val expectedColorBlue: Float,
    val expectedShuffleEnabled: Boolean,
    val expectedAccentNormalized: Double,
    val expectedLaunchQuantization: String,
    val expectedUseLoopStartAsQuantizationReference: Boolean,
    val expectedLaunchLegato: Boolean,
    val expectedLaunchMode: String,
    val expectedNoteGridStepSizeBeats: Double,
    val expectedObservedNoteCount: Int,
    val expectedNotesTruncated: Boolean,
)

data class ClipSelectionSnapshot(
    val launcherExists: Boolean = false,
    val arrangerExists: Boolean = false,
    val launcherTrackIndex: Int? = null,
    val launcherSceneIndex: Int? = null,
    val launcherTrack: ClipTrackSnapshot = ClipTrackSnapshot(),
    val arrangerTrack: ClipTrackSnapshot = ClipTrackSnapshot(),
    val launcherProperties: ClipPropertiesSnapshot = ClipPropertiesSnapshot(),
    val arrangerProperties: ClipPropertiesSnapshot = ClipPropertiesSnapshot(),
) {
    fun exists(target: ClipTarget): Boolean = when (target) {
        ClipTarget.LAUNCHER -> launcherExists
        ClipTarget.ARRANGER -> arrangerExists
    }
}

interface ClipCommands {
    fun writeNotes(request: ClipWriteRequest)

    fun setLauncherProperties(request: ClipPropertiesUpdateRequest)

    fun editLauncherNotes(request: ClipNoteEditRequest)

    fun transformLauncherClip(request: LauncherClipTransformRequest)

    fun duplicateLauncherContent()

    fun writeSelectedLauncherNotes(
        guard: SelectedLauncherClipGuardRequest,
        request: ClipWriteRequest,
        confirmClearAllNotes: Boolean,
    ): String

    fun showSelectedArrangerClipInEditor(request: SelectedArrangerClipGuardRequest): String

    fun duplicateSelectedArrangerClipUnspecified(request: SelectedArrangerClipGuardRequest): String

    fun setSelectedArrangerProperties(
        guard: SelectedArrangerClipGuardRequest,
        request: ClipPropertiesUpdateRequest,
    ): String

    fun editSelectedArrangerNotes(
        guard: SelectedArrangerClipGuardRequest,
        request: ClipNoteEditRequest,
    ): String

    fun transformSelectedArrangerClip(
        guard: SelectedArrangerClipGuardRequest,
        request: LauncherClipTransformRequest,
    ): String

    fun duplicateSelectedArrangerContent(request: SelectedArrangerClipGuardRequest): String

    fun writeSelectedArrangerNotes(
        guard: SelectedArrangerClipGuardRequest,
        request: ClipWriteRequest,
        confirmClearAllNotes: Boolean,
    ): String
}

object UnavailableClipCommands : ClipCommands {
    override fun writeNotes(request: ClipWriteRequest) {
        error("Clip commands are not available")
    }

    override fun setLauncherProperties(request: ClipPropertiesUpdateRequest) {
        error("Clip commands are not available")
    }

    override fun editLauncherNotes(request: ClipNoteEditRequest) {
        error("Clip commands are not available")
    }

    override fun transformLauncherClip(request: LauncherClipTransformRequest) {
        error("Clip commands are not available")
    }

    override fun duplicateLauncherContent() {
        error("Clip commands are not available")
    }

    override fun writeSelectedLauncherNotes(
        guard: SelectedLauncherClipGuardRequest,
        request: ClipWriteRequest,
        confirmClearAllNotes: Boolean,
    ): String {
        error("Clip commands are not available")
    }

    override fun showSelectedArrangerClipInEditor(request: SelectedArrangerClipGuardRequest): String {
        error("Clip commands are not available")
    }

    override fun duplicateSelectedArrangerClipUnspecified(request: SelectedArrangerClipGuardRequest): String {
        error("Clip commands are not available")
    }

    override fun setSelectedArrangerProperties(
        guard: SelectedArrangerClipGuardRequest,
        request: ClipPropertiesUpdateRequest,
    ): String {
        error("Clip commands are not available")
    }

    override fun editSelectedArrangerNotes(
        guard: SelectedArrangerClipGuardRequest,
        request: ClipNoteEditRequest,
    ): String {
        error("Clip commands are not available")
    }

    override fun transformSelectedArrangerClip(
        guard: SelectedArrangerClipGuardRequest,
        request: LauncherClipTransformRequest,
    ): String {
        error("Clip commands are not available")
    }

    override fun duplicateSelectedArrangerContent(request: SelectedArrangerClipGuardRequest): String {
        error("Clip commands are not available")
    }

    override fun writeSelectedArrangerNotes(
        guard: SelectedArrangerClipGuardRequest,
        request: ClipWriteRequest,
        confirmClearAllNotes: Boolean,
    ): String {
        error("Clip commands are not available")
    }
}
