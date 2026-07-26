package dev.codex.bitwig.bridge.protocol

data class MasterRecordingSnapshot(
    val ready: Boolean = false,
    val active: Boolean = false,
    val durationMilliseconds: Int = 0,
)

interface MasterRecordingCommands {
    fun start()
    fun stop()
}

internal object UnavailableMasterRecordingCommands : MasterRecordingCommands {
    override fun start() = unavailable()
    override fun stop() = unavailable()

    private fun unavailable(): Nothing = error("Master recording commands are not configured")
}
