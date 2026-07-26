package dev.codex.bitwig.mcp

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class ParameterSemanticCatalogTest {
    @TempDir
    lateinit var temporaryDirectory: Path

    @Test
    fun `persists confirmed semantics and matches exact official parameter identity`() {
        val pluginCatalog = pluginCatalog()
        val path = temporaryDirectory.resolve("parameter-semantics.json")
        val catalog = ParameterSemanticCatalog.atPath(path)
        val created = upsertCutoff(catalog, pluginCatalog)

        assertTrue(created.created)
        assertEquals("serum.filter.cutoff", created.entry.alias)
        assertEquals("serum", created.entry.pluginCatalogAlias)
        assertEquals("filter.cutoff", created.entry.semanticRole)
        assertEquals(0.1, created.entry.minimumNormalized)
        assertEquals(0.9, created.entry.maximumNormalized)
        assertTrue(created.entry.confirmedObserved)

        val reloaded = ParameterSemanticCatalog.atPath(path)
        assertEquals(created.entry, reloaded.resolve("SERUM.FILTER.CUTOFF"))
        assertEquals(listOf(created.entry), reloaded.list(query = "low-pass"))
        assertEquals(listOf(created.entry), reloaded.list(pluginCatalogAlias = "SERUM"))
        assertEquals(listOf(created.entry), reloaded.list(valueKind = "CONTINUOUS"))
        assertEquals(
            listOf(created.entry),
            reloaded.matching("Serum", 12, "cutoff-id", "Cutoff"),
        )
        assertTrue(reloaded.matching("Serum", 13, "cutoff-id", "Cutoff").isEmpty())

        val updated = upsertCutoff(reloaded, pluginCatalog, description = "Updated description")
        assertFalse(updated.created)
        assertEquals(
            "Updated description",
            ParameterSemanticCatalog.atPath(path).resolve(created.entry.alias).description,
        )
    }

    @Test
    fun `rejects unconfirmed unknown and invalid semantic definitions`() {
        val pluginCatalog = pluginCatalog()
        val catalog = ParameterSemanticCatalog.inMemory()

        assertFailsWith<IllegalArgumentException> {
            upsertCutoff(catalog, pluginCatalog, confirmObserved = false)
        }
        assertFailsWith<IllegalArgumentException> {
            catalog.upsert(
                alias = "missing.cutoff",
                pluginCatalogAlias = "missing-plugin",
                expectedDeviceName = "Missing",
                parameterIndex = 0,
                parameterId = "id",
                parameterName = "Cutoff",
                semanticRole = "filter.cutoff",
                valueKind = "continuous",
                unit = "Hz",
                minimumNormalized = 0.0,
                maximumNormalized = 1.0,
                defaultNormalized = null,
                description = "",
                notes = "",
                confirmObserved = true,
                pluginCatalog = pluginCatalog,
            )
        }
        assertFailsWith<IllegalArgumentException> {
            upsertCutoff(catalog, pluginCatalog, minimum = 0.8, maximum = 0.2)
        }
        assertFailsWith<IllegalArgumentException> {
            upsertCutoff(catalog, pluginCatalog, minimum = 0.2, maximum = 0.8, default = 0.9)
        }
        assertFailsWith<IllegalArgumentException> {
            upsertCutoff(catalog, pluginCatalog, valueKind = "frequency")
        }
    }

    @Test
    fun `removal uses exact guards and reports plugin references`() {
        val pluginCatalog = pluginCatalog()
        val path = temporaryDirectory.resolve("parameter-semantics.json")
        val catalog = ParameterSemanticCatalog.atPath(path)
        val entry = upsertCutoff(catalog, pluginCatalog).entry

        assertEquals(listOf(entry), catalog.referencesPlugin("SERUM"))
        assertFailsWith<IllegalArgumentException> {
            catalog.remove(entry.alias, entry.pluginCatalogAlias, entry.parameterId, confirmRemove = false)
        }
        assertFailsWith<IllegalStateException> {
            catalog.remove(entry.alias, "other", entry.parameterId, confirmRemove = true)
        }
        assertFailsWith<IllegalStateException> {
            catalog.remove(entry.alias, entry.pluginCatalogAlias, "other-id", confirmRemove = true)
        }

        assertEquals(
            entry,
            catalog.remove(entry.alias, entry.pluginCatalogAlias, entry.parameterId, confirmRemove = true),
        )
        assertTrue(ParameterSemanticCatalog.atPath(path).list().isEmpty())
    }

    @Test
    fun `semantic alias resolution enforces device identity range and plugin reference`() {
        val pluginCatalog = pluginCatalog()
        val catalog = ParameterSemanticCatalog.inMemory()
        val entry = upsertCutoff(catalog, pluginCatalog).entry
        val original = JsonObject().apply {
            addProperty("expectedDeviceName", "Serum")
            addProperty("parameterSemanticAlias", "SERUM.FILTER.CUTOFF")
            addProperty("valueNormalized", 0.5)
        }

        val resolved = resolveParameterSemanticIdentity(
            original,
            pluginCatalog,
            catalog,
            "expectedDeviceName",
        )
        assertEquals(entry, resolved.entry)
        assertEquals(12, resolved.params.get("parameterIndex").asInt)
        assertEquals("cutoff-id", resolved.params.get("expectedParameterId").asString)
        assertEquals("Cutoff", resolved.params.get("expectedParameterName").asString)
        assertFalse(resolved.params.has("parameterSemanticAlias"))
        assertTrue(original.has("parameterSemanticAlias"), "Resolution must not mutate caller arguments")

        assertFailsWith<IllegalStateException> {
            resolveParameterSemanticIdentity(JsonObject().apply {
                addProperty("expectedDeviceName", "Wrong Device")
                addProperty("parameterSemanticAlias", entry.alias)
                addProperty("valueNormalized", 0.5)
            }, pluginCatalog, catalog, "expectedDeviceName")
        }
        assertFailsWith<IllegalArgumentException> {
            resolveParameterSemanticIdentity(JsonObject().apply {
                addProperty("expectedDeviceName", "Serum")
                addProperty("parameterSemanticAlias", entry.alias)
                addProperty("valueNormalized", 0.95)
            }, pluginCatalog, catalog, "expectedDeviceName")
        }
        assertFailsWith<IllegalArgumentException> {
            resolveParameterSemanticIdentity(JsonObject().apply {
                addProperty("expectedDeviceName", "Serum")
                addProperty("parameterSemanticAlias", entry.alias)
                addProperty("parameterIndex", 12)
                addProperty("valueNormalized", 0.5)
            }, pluginCatalog, catalog, "expectedDeviceName")
        }

        val direct = JsonObject().apply {
            addProperty("expectedDeviceName", "Serum")
            addProperty("parameterIndex", 12)
            addProperty("expectedParameterId", "cutoff-id")
            addProperty("expectedParameterName", "Cutoff")
            addProperty("valueNormalized", 1.0)
        }
        val resolvedDirect = resolveParameterSemanticIdentity(
            direct,
            pluginCatalog,
            catalog,
            "expectedDeviceName",
        )
        assertNull(resolvedDirect.entry)
        assertEquals(direct, resolvedDirect.params)

        pluginCatalog.remove("serum", "vst3", "5653545372756d736572756d00000000", confirmRemove = true)
        assertFailsWith<IllegalArgumentException> {
            resolveParameterSemanticIdentity(original, pluginCatalog, catalog, "expectedDeviceName")
        }
    }

    @Test
    fun `snapshot enrichment attaches semantics only to exact focused parameter matches`() {
        val pluginCatalog = pluginCatalog()
        val catalog = ParameterSemanticCatalog.inMemory()
        val entry = upsertCutoff(catalog, pluginCatalog).entry
        val result = JsonParser.parseString(
            """
            {
              "tracks": [{
                "deviceParameterFocus": {
                  "cursorDeviceName": "Serum",
                  "directParameters": [
                    {"index": 12, "id": "cutoff-id", "name": "Cutoff", "valueNormalized": 0.5},
                    {"index": 13, "id": "resonance-id", "name": "Resonance", "valueNormalized": 0.3}
                  ],
                  "nestedDeviceParameterFocus": {
                    "cursorDeviceName": "Other",
                    "directParameters": [{"index": 12, "id": "cutoff-id", "name": "Cutoff"}]
                  }
                }
              }]
            }
            """.trimIndent(),
        ).asJsonObject

        enrichParameterSemanticSnapshots(result, catalog, pluginCatalog)

        assertEquals(true, result.get("mcpParameterSemanticCatalogSupported").asBoolean)
        assertEquals(1, result.get("mcpParameterSemanticCatalogEntryCount").asInt)
        assertEquals(false, result.get("automaticParameterSemanticInferenceSupported").asBoolean)
        val focus = result.getAsJsonArray("tracks")[0].asJsonObject
            .getAsJsonObject("deviceParameterFocus")
        assertEquals(1, focus.get("parameterSemanticMatchCount").asInt)
        val parameters = focus.getAsJsonArray("directParameters")
        val semantics = parameters[0].asJsonObject.getAsJsonArray("semanticCatalogEntries")
        assertEquals(entry.alias, semantics[0].asJsonObject.get("alias").asString)
        assertEquals(true, semantics[0].asJsonObject.get("pluginCatalogEntryPresent").asBoolean)
        assertFalse(parameters[1].asJsonObject.has("semanticCatalogEntries"))
        assertEquals(
            0,
            focus.getAsJsonObject("nestedDeviceParameterFocus").get("parameterSemanticMatchCount").asInt,
        )
    }

    private fun pluginCatalog(): PluginCatalog = PluginCatalog.inMemory().also { catalog ->
        catalog.upsert(
            alias = "serum",
            provider = "vst3",
            deviceId = "5653545372756d736572756d00000000",
            displayName = "Serum",
            vendor = "Xfer Records",
            category = "Synth",
            notes = "",
            confirmInstalled = true,
        )
    }

    private fun upsertCutoff(
        catalog: ParameterSemanticCatalog,
        pluginCatalog: PluginCatalog,
        minimum: Double = 0.1,
        maximum: Double = 0.9,
        default: Double? = 0.5,
        valueKind: String = "continuous",
        description: String = "Low-pass cutoff frequency",
        confirmObserved: Boolean = true,
    ): ParameterSemanticUpsertResult = catalog.upsert(
        alias = "  Serum.Filter.Cutoff  ",
        pluginCatalogAlias = "SERUM",
        expectedDeviceName = " Serum ",
        parameterIndex = 12,
        parameterId = " cutoff-id ",
        parameterName = " Cutoff ",
        semanticRole = " filter.cutoff ",
        valueKind = valueKind,
        unit = " Hz ",
        minimumNormalized = minimum,
        maximumNormalized = maximum,
        defaultNormalized = default,
        description = description,
        notes = " Avoid harsh highs ",
        confirmObserved = confirmObserved,
        pluginCatalog = pluginCatalog,
    )
}
