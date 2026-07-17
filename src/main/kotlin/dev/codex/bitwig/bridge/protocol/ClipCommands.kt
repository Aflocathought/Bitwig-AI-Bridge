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
)

data class ClipWriteRequest(
    val target: ClipTarget,
    val stepSizeBeats: Double,
    val replaceExisting: Boolean,
    val notes: List<MidiNoteEvent>,
)

data class ClipSelectionSnapshot(
    val launcherExists: Boolean = false,
    val arrangerExists: Boolean = false,
    val launcherTrackIndex: Int? = null,
    val launcherSceneIndex: Int? = null,
) {
    fun exists(target: ClipTarget): Boolean = when (target) {
        ClipTarget.LAUNCHER -> launcherExists
        ClipTarget.ARRANGER -> arrangerExists
    }
}

interface ClipCommands {
    fun writeNotes(request: ClipWriteRequest)
}

object UnavailableClipCommands : ClipCommands {
    override fun writeNotes(request: ClipWriteRequest) {
        error("Clip commands are not available")
    }
}
