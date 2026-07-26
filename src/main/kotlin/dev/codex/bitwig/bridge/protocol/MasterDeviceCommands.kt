package dev.codex.bitwig.bridge.protocol

data class MasterDeviceAddressRequest(
    val expectedMasterChannelId: String,
    val deviceIndex: Int,
    val expectedDeviceName: String,
    val expectedPresetName: String,
)

data class MasterDeviceInsertRequest(
    val expectedMasterChannelId: String,
    val provider: DeviceProvider,
    val deviceId: String,
    val location: DeviceInsertionLocation,
)

data class MasterDeviceReplaceRequest(
    val target: MasterDeviceAddressRequest,
    val provider: DeviceProvider,
    val deviceId: String,
)

data class MasterDeviceParameterFocusRequest(
    val target: MasterDeviceAddressRequest,
    val pageIndex: Int,
)

data class MasterDeviceRemoteControlUpdateRequest(
    val target: MasterDeviceAddressRequest,
    val pageIndex: Int,
    val expectedPageName: String,
    val parameterIndex: Int,
    val expectedParameterName: String,
    val valueNormalized: Double,
)

data class MasterDeviceRemoteControlAutomationRequest(
    val target: MasterDeviceAddressRequest,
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

data class MasterDeviceDirectParameterUpdateRequest(
    val target: MasterDeviceAddressRequest,
    val parameterIndex: Int,
    val expectedParameterId: String,
    val expectedParameterName: String,
    val valueNormalized: Double,
)

data class MasterDeviceDirectParameterPageRequest(
    val target: MasterDeviceAddressRequest,
    val startIndex: Int,
)

data class MasterDevicePresetFilterRequest(
    val target: MasterDeviceAddressRequest,
    val categoryIndex: Int?,
    val expectedCategoryName: String?,
    val creatorIndex: Int?,
    val expectedCreatorName: String?,
)

data class MasterDevicePresetLoadRequest(
    val target: MasterDeviceAddressRequest,
    val presetIndex: Int,
    val expectedTargetPresetName: String,
)

data class MasterDeviceNestedBankPageRequest(
    val target: MasterDeviceAddressRequest,
    val kind: DeviceNestedBankKind,
    val startIndex: Int,
)

data class MasterDeviceNestedChannelAddressRequest(
    val target: MasterDeviceAddressRequest,
    val kind: DeviceNestedBankKind,
    val nestedChannelBankIndex: Int,
    val expectedNestedChannelId: String,
    val expectedNestedChannelName: String,
)

data class MasterDeviceNestedDevicePageRequest(
    val channel: MasterDeviceNestedChannelAddressRequest,
    val startIndex: Int,
)

data class MasterDeviceNestedChannelMixerUpdateRequest(
    val channel: MasterDeviceNestedChannelAddressRequest,
    val volumeNormalized: Double?,
    val panNormalized: Double?,
    val muted: Boolean?,
    val soloed: Boolean?,
    val activated: Boolean?,
)

data class MasterDeviceNestedDeviceAddressRequest(
    val channel: MasterDeviceNestedChannelAddressRequest,
    val nestedDeviceBankIndex: Int,
    val expectedNestedDeviceName: String,
    val expectedNestedPresetName: String,
)

data class MasterDeviceNestedDeviceInsertRequest(
    val channel: MasterDeviceNestedChannelAddressRequest,
    val provider: DeviceProvider,
    val deviceId: String,
    val location: DeviceInsertionLocation,
)

data class MasterDeviceNestedDeviceReplaceRequest(
    val target: MasterDeviceNestedDeviceAddressRequest,
    val provider: DeviceProvider,
    val deviceId: String,
)

data class MasterDeviceNestedDeviceEnabledUpdateRequest(
    val target: MasterDeviceNestedDeviceAddressRequest,
    val enabled: Boolean,
)

data class MasterDeviceNestedDeviceMoveRequest(
    val channel: MasterDeviceNestedChannelAddressRequest,
    val sourceNestedDeviceBankIndex: Int,
    val expectedSourceNestedDeviceName: String,
    val expectedSourceNestedPresetName: String,
    val destinationNestedDeviceBankIndex: Int,
    val expectedDestinationNestedDeviceName: String,
    val expectedDestinationNestedPresetName: String,
    val placement: DeviceMovePlacement,
)

data class MasterDeviceEnabledUpdateRequest(
    val target: MasterDeviceAddressRequest,
    val enabled: Boolean,
)

data class MasterDeviceUiUpdateRequest(
    val target: MasterDeviceAddressRequest,
    val windowOpen: Boolean? = null,
    val expanded: Boolean? = null,
    val macroSectionVisible: Boolean? = null,
    val remoteControlsSectionVisible: Boolean? = null,
    val parameterPageSectionVisible: Boolean? = null,
)

data class MasterDeviceMoveRequest(
    val source: MasterDeviceAddressRequest,
    val destination: MasterDeviceAddressRequest,
    val placement: DeviceMovePlacement,
)

interface MasterDeviceCommands {
    fun insertDevice(request: MasterDeviceInsertRequest): String

    fun replaceDevice(request: MasterDeviceReplaceRequest): String

    fun focusParameters(request: MasterDeviceParameterFocusRequest): String

    fun setRemoteControl(request: MasterDeviceRemoteControlUpdateRequest): DeviceRemoteControlUpdateResult

    fun manageRemoteControlAutomation(
        request: MasterDeviceRemoteControlAutomationRequest,
    ): RemoteControlAutomationResult

    fun setDirectParameter(request: MasterDeviceDirectParameterUpdateRequest): DeviceDirectParameterUpdateResult

    fun setDirectParameterPage(request: MasterDeviceDirectParameterPageRequest): String

    fun setPresetFilter(request: MasterDevicePresetFilterRequest): String

    fun loadPreset(request: MasterDevicePresetLoadRequest): String

    fun setNestedBankPage(request: MasterDeviceNestedBankPageRequest): String

    fun setNestedDevicePage(request: MasterDeviceNestedDevicePageRequest): String

    fun setNestedChannelMixer(
        request: MasterDeviceNestedChannelMixerUpdateRequest,
    ): DeviceNestedChannelMixerUpdateResult

    fun insertNestedDevice(request: MasterDeviceNestedDeviceInsertRequest): String

    fun replaceNestedDevice(request: MasterDeviceNestedDeviceReplaceRequest): String

    fun setNestedDeviceEnabled(request: MasterDeviceNestedDeviceEnabledUpdateRequest): String

    fun duplicateNestedDevice(request: MasterDeviceNestedDeviceAddressRequest): String

    fun moveNestedDevice(request: MasterDeviceNestedDeviceMoveRequest): String

    fun deleteNestedDevice(request: MasterDeviceNestedDeviceAddressRequest)

    fun setEnabled(request: MasterDeviceEnabledUpdateRequest): String

    fun setUi(request: MasterDeviceUiUpdateRequest): String

    fun duplicateDevice(request: MasterDeviceAddressRequest): String

    fun moveDevice(request: MasterDeviceMoveRequest)

    fun deleteDevice(request: MasterDeviceAddressRequest)
}

object UnavailableMasterDeviceCommands : MasterDeviceCommands {
    override fun insertDevice(request: MasterDeviceInsertRequest): String =
        error("Master device commands are not available")

    override fun replaceDevice(request: MasterDeviceReplaceRequest): String =
        error("Master device commands are not available")

    override fun focusParameters(request: MasterDeviceParameterFocusRequest): String =
        error("Master device commands are not available")

    override fun setRemoteControl(
        request: MasterDeviceRemoteControlUpdateRequest,
    ): DeviceRemoteControlUpdateResult = error("Master device commands are not available")

    override fun manageRemoteControlAutomation(
        request: MasterDeviceRemoteControlAutomationRequest,
    ): RemoteControlAutomationResult = error("Master device commands are not available")

    override fun setDirectParameter(
        request: MasterDeviceDirectParameterUpdateRequest,
    ): DeviceDirectParameterUpdateResult = error("Master device commands are not available")

    override fun setDirectParameterPage(request: MasterDeviceDirectParameterPageRequest): String =
        error("Master device commands are not available")

    override fun setPresetFilter(request: MasterDevicePresetFilterRequest): String =
        error("Master device commands are not available")

    override fun loadPreset(request: MasterDevicePresetLoadRequest): String =
        error("Master device commands are not available")

    override fun setNestedBankPage(request: MasterDeviceNestedBankPageRequest): String =
        error("Master device commands are not available")

    override fun setNestedDevicePage(request: MasterDeviceNestedDevicePageRequest): String =
        error("Master device commands are not available")

    override fun setNestedChannelMixer(
        request: MasterDeviceNestedChannelMixerUpdateRequest,
    ): DeviceNestedChannelMixerUpdateResult = error("Master device commands are not available")

    override fun insertNestedDevice(request: MasterDeviceNestedDeviceInsertRequest): String =
        error("Master device commands are not available")

    override fun replaceNestedDevice(request: MasterDeviceNestedDeviceReplaceRequest): String =
        error("Master device commands are not available")

    override fun setNestedDeviceEnabled(request: MasterDeviceNestedDeviceEnabledUpdateRequest): String =
        error("Master device commands are not available")

    override fun duplicateNestedDevice(request: MasterDeviceNestedDeviceAddressRequest): String =
        error("Master device commands are not available")

    override fun moveNestedDevice(request: MasterDeviceNestedDeviceMoveRequest): String =
        error("Master device commands are not available")

    override fun deleteNestedDevice(request: MasterDeviceNestedDeviceAddressRequest) {
        error("Master device commands are not available")
    }

    override fun setEnabled(request: MasterDeviceEnabledUpdateRequest): String =
        error("Master device commands are not available")

    override fun setUi(request: MasterDeviceUiUpdateRequest): String =
        error("Master device commands are not available")

    override fun duplicateDevice(request: MasterDeviceAddressRequest): String =
        error("Master device commands are not available")

    override fun moveDevice(request: MasterDeviceMoveRequest) {
        error("Master device commands are not available")
    }

    override fun deleteDevice(request: MasterDeviceAddressRequest) {
        error("Master device commands are not available")
    }
}
