package dev.codex.bitwig.bridge.protocol

data class GrooveParameterSnapshot(
    val normalized: Double = 0.0,
    val raw: Double = 0.0,
    val display: String = "",
)

data class GrooveSnapshot(
    val ready: Boolean = false,
    val enabled: Boolean = false,
    val enabledParameter: GrooveParameterSnapshot = GrooveParameterSnapshot(),
    val shuffleAmount: GrooveParameterSnapshot = GrooveParameterSnapshot(),
    val shuffleRate: GrooveParameterSnapshot = GrooveParameterSnapshot(),
    val accentAmount: GrooveParameterSnapshot = GrooveParameterSnapshot(),
    val accentRate: GrooveParameterSnapshot = GrooveParameterSnapshot(),
    val accentPhase: GrooveParameterSnapshot = GrooveParameterSnapshot(),
)

data class GrooveSettingsRequest(
    val enabled: Boolean? = null,
    val shuffleAmountNormalized: Double? = null,
    val shuffleRateNormalized: Double? = null,
    val accentAmountNormalized: Double? = null,
    val accentRateNormalized: Double? = null,
    val accentPhaseNormalized: Double? = null,
)

interface GrooveCommands {
    fun setSettings(request: GrooveSettingsRequest)
}

internal object UnavailableGrooveCommands : GrooveCommands {
    override fun setSettings(request: GrooveSettingsRequest): Unit =
        error("Groove commands are not configured")
}
