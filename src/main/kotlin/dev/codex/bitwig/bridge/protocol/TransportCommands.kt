package dev.codex.bitwig.bridge.protocol

interface TransportCommands {
    fun play()
    fun stop()
    fun setTempo(bpm: Double)
    fun setPosition(positionBeats: Double)
}

internal object UnavailableTransportCommands : TransportCommands {
    override fun play() = unavailable()
    override fun stop() = unavailable()
    override fun setTempo(bpm: Double) = unavailable()
    override fun setPosition(positionBeats: Double) = unavailable()
    private fun unavailable(): Nothing = error("Transport commands are not configured")
}
