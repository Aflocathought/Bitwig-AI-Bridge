package dev.codex.bitwig.bridge.protocol

data class TransportSnapshot(
    val playing: Boolean = false,
    val recording: Boolean = false,
    val tempo: Double = 0.0,
    val positionBeats: Double = 0.0,
)
