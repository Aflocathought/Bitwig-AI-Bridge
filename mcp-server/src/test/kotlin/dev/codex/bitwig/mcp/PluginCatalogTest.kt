package dev.codex.bitwig.mcp

import com.google.gson.JsonObject
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class PluginCatalogTest {
    @TempDir
    lateinit var temporaryDirectory: Path

    @Test
    fun `persists normalized confirmed entries and supports filtering`() {
        val path = temporaryDirectory.resolve("catalog.json")
        val catalog = PluginCatalog.atPath(path)

        val created = catalog.upsert(
            alias = "  Serum.Main  ",
            provider = "VST3",
            deviceId = "5653545372756d736572756d00000000",
            displayName = " Serum ",
            vendor = " Xfer Records ",
            category = " Synth ",
            notes = " Main wavetable synth ",
            confirmInstalled = true,
        )

        assertTrue(created.created)
        assertEquals("serum.main", created.entry.alias)
        assertEquals("vst3", created.entry.provider)
        assertEquals("Serum", created.entry.displayName)
        assertTrue(created.entry.confirmedInstalled)
        assertTrue(created.entry.updatedAtEpochMillis > 0)

        val reloaded = PluginCatalog.atPath(path)
        assertEquals(created.entry, reloaded.resolve("SERUM.MAIN"))
        assertEquals(listOf(created.entry), reloaded.list(query = "wavetable"))
        assertEquals(listOf(created.entry), reloaded.list(provider = "VST3"))
        assertTrue(reloaded.list(provider = "clap").isEmpty())

        val updated = reloaded.upsert(
            alias = "serum.main",
            provider = "vst3",
            deviceId = created.entry.deviceId,
            displayName = "Serum 2",
            vendor = "Xfer Records",
            category = "Synth",
            notes = "",
            confirmInstalled = true,
        )
        assertFalse(updated.created)
        assertEquals("Serum 2", PluginCatalog.atPath(path).resolve("serum.main").displayName)
    }

    @Test
    fun `removal requires confirmation and exact identity guards`() {
        val path = temporaryDirectory.resolve("catalog.json")
        val catalog = PluginCatalog.atPath(path)
        val entry = catalog.upsert(
            alias = "surge",
            provider = "clap",
            deviceId = "org.surge-synth-team.surge-xt",
            displayName = "Surge XT",
            vendor = "Surge Synth Team",
            category = "Synth",
            notes = "",
            confirmInstalled = true,
        ).entry

        assertFailsWith<IllegalArgumentException> {
            catalog.remove(entry.alias, entry.provider, entry.deviceId, confirmRemove = false)
        }
        assertFailsWith<IllegalStateException> {
            catalog.remove(entry.alias, "vst3", entry.deviceId, confirmRemove = true)
        }
        assertEquals(entry, catalog.resolve(entry.alias))

        assertEquals(entry, catalog.remove(entry.alias, entry.provider, entry.deviceId, confirmRemove = true))
        assertTrue(PluginCatalog.atPath(path).list().isEmpty())
        assertFailsWith<IllegalArgumentException> { catalog.resolve(entry.alias) }
    }

    @Test
    fun `rejects unconfirmed and malformed catalog identities`() {
        val catalog = PluginCatalog.inMemory()

        assertFailsWith<IllegalArgumentException> {
            catalog.upsert("synth", "clap", "org.example.synth", "Synth", "", "", "", false)
        }
        assertFailsWith<IllegalArgumentException> {
            catalog.upsert("bad alias", "clap", "org.example.synth", "Synth", "", "", "", true)
        }
        assertFailsWith<IllegalArgumentException> {
            catalog.upsert("polymer", "bitwig", "not-a-uuid", "Polymer", "Bitwig", "Synth", "", true)
        }
        assertFailsWith<IllegalArgumentException> {
            catalog.upsert("legacy", "vst2", "not-a-vst2-id", "Legacy", "", "", "", true)
        }
    }

    @Test
    fun `resolves catalog aliases without changing direct identities`() {
        val catalog = PluginCatalog.inMemory()
        val entry = catalog.upsert(
            alias = "vital",
            provider = "clap",
            deviceId = "audio.vital.synth",
            displayName = "Vital",
            vendor = "Vital Audio",
            category = "Synth",
            notes = "",
            confirmInstalled = true,
        ).entry
        val aliasArguments = JsonObject().apply {
            addProperty("trackIndex", 2)
            addProperty("catalogAlias", "VITAL")
            addProperty("location", "end")
        }

        val resolvedAlias = resolveCatalogDeviceIdentity(aliasArguments, catalog)
        assertEquals(entry, resolvedAlias.entry)
        assertEquals("clap", resolvedAlias.params.get("provider").asString)
        assertEquals("audio.vital.synth", resolvedAlias.params.get("deviceId").asString)
        assertFalse(resolvedAlias.params.has("catalogAlias"))
        assertTrue(aliasArguments.has("catalogAlias"), "Resolution must not mutate the caller's JSON object")

        val directArguments = JsonObject().apply {
            addProperty("provider", "vst2")
            addProperty("deviceId", "0x1234ABCD")
        }
        val resolvedDirect = resolveCatalogDeviceIdentity(directArguments, catalog)
        assertNull(resolvedDirect.entry)
        assertEquals(directArguments, resolvedDirect.params)

        assertFailsWith<IllegalArgumentException> {
            resolveCatalogDeviceIdentity(JsonObject().apply {
                addProperty("catalogAlias", "vital")
                addProperty("provider", "clap")
                addProperty("deviceId", "audio.vital.synth")
            }, catalog)
        }
        assertFailsWith<IllegalArgumentException> {
            resolveCatalogDeviceIdentity(JsonObject(), catalog)
        }
    }
}
