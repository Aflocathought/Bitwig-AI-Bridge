package dev.codex.bitwig.bridge

import com.bitwig.extension.api.PlatformType
import com.bitwig.extension.controller.AutoDetectionMidiPortNamesList
import com.bitwig.extension.controller.ControllerExtension
import com.bitwig.extension.controller.ControllerExtensionDefinition
import com.bitwig.extension.controller.api.ControllerHost
import java.util.UUID

class AiBridgeExtensionDefinition : ControllerExtensionDefinition() {
    override fun getName() = "AI Bridge"

    override fun getAuthor() = "Local"

    override fun getVersion() = "0.54.0"

    override fun getId(): UUID = EXTENSION_ID

    override fun getRequiredAPIVersion() = 25

    override fun getHardwareVendor() = "Custom"

    override fun getHardwareModel() = "AI Bridge"

    override fun getNumMidiInPorts() = 0

    override fun getNumMidiOutPorts() = 0

    override fun listAutoDetectionMidiPortNames(
        list: AutoDetectionMidiPortNamesList,
        platformType: PlatformType,
    ) = Unit

    override fun createInstance(host: ControllerHost): ControllerExtension =
        AiBridgeExtension(this, host)

    private companion object {
        val EXTENSION_ID: UUID = UUID.fromString("d05395d9-49dc-4dc6-b350-64955f35a719")
    }
}
