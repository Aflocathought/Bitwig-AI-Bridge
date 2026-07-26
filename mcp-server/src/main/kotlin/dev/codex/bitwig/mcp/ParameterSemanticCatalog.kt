package dev.codex.bitwig.mcp

import com.google.gson.GsonBuilder
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption

internal data class ParameterSemanticEntry(
    val alias: String,
    val pluginCatalogAlias: String,
    val expectedDeviceName: String,
    val parameterIndex: Int,
    val parameterId: String,
    val parameterName: String,
    val semanticRole: String,
    val valueKind: String,
    val unit: String = "",
    val minimumNormalized: Double = 0.0,
    val maximumNormalized: Double = 1.0,
    val defaultNormalized: Double? = null,
    val description: String = "",
    val notes: String = "",
    val confirmedObserved: Boolean = true,
    val updatedAtEpochMillis: Long,
)

internal data class ParameterSemanticUpsertResult(
    val entry: ParameterSemanticEntry,
    val created: Boolean,
)

internal class ParameterSemanticCatalog private constructor(
    private val storagePath: Path?,
) {
    private val lock = Any()
    private val gson = GsonBuilder().setPrettyPrinting().create()
    private var loaded = false
    private val entries = linkedMapOf<String, ParameterSemanticEntry>()

    fun storageDescription(): String = storagePath?.toAbsolutePath()?.normalize()?.toString() ?: "memory"

    fun list(
        query: String? = null,
        pluginCatalogAlias: String? = null,
        valueKind: String? = null,
    ): List<ParameterSemanticEntry> = synchronized(lock) {
        loadIfNeeded()
        val normalizedQuery = query?.trim()?.lowercase()?.takeIf(String::isNotEmpty)
        val normalizedPluginAlias = pluginCatalogAlias?.let(::normalizeAlias)
        val normalizedValueKind = valueKind?.let(::normalizeValueKind)
        entries.values.asSequence()
            .filter { normalizedPluginAlias == null || it.pluginCatalogAlias == normalizedPluginAlias }
            .filter { normalizedValueKind == null || it.valueKind == normalizedValueKind }
            .filter { entry ->
                normalizedQuery == null || listOf(
                    entry.alias,
                    entry.pluginCatalogAlias,
                    entry.expectedDeviceName,
                    entry.parameterId,
                    entry.parameterName,
                    entry.semanticRole,
                    entry.valueKind,
                    entry.unit,
                    entry.description,
                    entry.notes,
                ).any { it.lowercase().contains(normalizedQuery) }
            }
            .sortedBy { it.alias }
            .toList()
    }

    fun resolve(alias: String): ParameterSemanticEntry = synchronized(lock) {
        loadIfNeeded()
        entries[normalizeAlias(alias)]
            ?: throw IllegalArgumentException("Parameter semantic alias '${alias.trim()}' was not found")
    }

    fun matching(
        expectedDeviceName: String,
        parameterIndex: Int,
        parameterId: String,
        parameterName: String,
    ): List<ParameterSemanticEntry> = synchronized(lock) {
        loadIfNeeded()
        entries.values.filter {
            it.expectedDeviceName == expectedDeviceName &&
                it.parameterIndex == parameterIndex &&
                it.parameterId == parameterId &&
                it.parameterName == parameterName
        }.sortedBy { it.alias }
    }

    fun referencesPlugin(pluginCatalogAlias: String): List<ParameterSemanticEntry> = synchronized(lock) {
        loadIfNeeded()
        val normalizedAlias = normalizeAlias(pluginCatalogAlias)
        entries.values.filter { it.pluginCatalogAlias == normalizedAlias }.sortedBy { it.alias }
    }

    @Suppress("LongParameterList")
    fun upsert(
        alias: String,
        pluginCatalogAlias: String,
        expectedDeviceName: String,
        parameterIndex: Int,
        parameterId: String,
        parameterName: String,
        semanticRole: String,
        valueKind: String,
        unit: String,
        minimumNormalized: Double,
        maximumNormalized: Double,
        defaultNormalized: Double?,
        description: String,
        notes: String,
        confirmObserved: Boolean,
        pluginCatalog: PluginCatalog,
    ): ParameterSemanticUpsertResult = synchronized(lock) {
        if (!confirmObserved) throw IllegalArgumentException("confirmObserved must be true")
        loadIfNeeded()
        val normalizedAlias = normalizeAlias(alias)
        val pluginEntry = pluginCatalog.resolve(pluginCatalogAlias)
        val normalizedDeviceName = validateText(
            expectedDeviceName,
            "expectedDeviceName",
            MAX_DEVICE_NAME_LENGTH,
            allowEmpty = false,
        )
        if (parameterIndex !in 0..MAX_PARAMETER_INDEX) {
            throw IllegalArgumentException("parameterIndex must be between 0 and $MAX_PARAMETER_INDEX")
        }
        val normalizedParameterId = validateText(
            parameterId,
            "parameterId",
            MAX_PARAMETER_ID_LENGTH,
            allowEmpty = false,
        )
        val normalizedParameterName = validateText(
            parameterName,
            "parameterName",
            MAX_PARAMETER_NAME_LENGTH,
            allowEmpty = true,
        )
        val normalizedRole = validateText(
            semanticRole,
            "semanticRole",
            MAX_SEMANTIC_ROLE_LENGTH,
            allowEmpty = false,
        )
        val normalizedKind = normalizeValueKind(valueKind)
        val normalizedUnit = validateText(unit, "unit", MAX_UNIT_LENGTH, allowEmpty = true)
        val minimum = validateNormalized(minimumNormalized, "minimumNormalized")
        val maximum = validateNormalized(maximumNormalized, "maximumNormalized")
        if (maximum < minimum) {
            throw IllegalArgumentException("maximumNormalized must be greater than or equal to minimumNormalized")
        }
        val default = defaultNormalized?.let { validateNormalized(it, "defaultNormalized") }
        if (default != null && default !in minimum..maximum) {
            throw IllegalArgumentException("defaultNormalized must be within the configured normalized range")
        }
        val normalizedDescription = validateText(
            description,
            "description",
            MAX_DESCRIPTION_LENGTH,
            allowEmpty = true,
        )
        val normalizedNotes = validateText(notes, "notes", MAX_NOTES_LENGTH, allowEmpty = true)
        val created = normalizedAlias !in entries
        val entry = ParameterSemanticEntry(
            alias = normalizedAlias,
            pluginCatalogAlias = pluginEntry.alias,
            expectedDeviceName = normalizedDeviceName,
            parameterIndex = parameterIndex,
            parameterId = normalizedParameterId,
            parameterName = normalizedParameterName,
            semanticRole = normalizedRole,
            valueKind = normalizedKind,
            unit = normalizedUnit,
            minimumNormalized = minimum,
            maximumNormalized = maximum,
            defaultNormalized = default,
            description = normalizedDescription,
            notes = normalizedNotes,
            confirmedObserved = true,
            updatedAtEpochMillis = System.currentTimeMillis(),
        )
        val previous = entries.put(normalizedAlias, entry)
        try {
            persist()
        } catch (error: Exception) {
            if (previous == null) entries.remove(normalizedAlias) else entries[normalizedAlias] = previous
            throw error
        }
        ParameterSemanticUpsertResult(entry, created)
    }

    fun remove(
        alias: String,
        expectedPluginCatalogAlias: String,
        expectedParameterId: String,
        confirmRemove: Boolean,
    ): ParameterSemanticEntry = synchronized(lock) {
        if (!confirmRemove) throw IllegalArgumentException("confirmRemove must be true")
        loadIfNeeded()
        val normalizedAlias = normalizeAlias(alias)
        val existing = entries[normalizedAlias]
            ?: throw IllegalArgumentException("Parameter semantic alias '$normalizedAlias' was not found")
        val normalizedPluginAlias = normalizeAlias(expectedPluginCatalogAlias)
        val normalizedParameterId = validateText(
            expectedParameterId,
            "expectedParameterId",
            MAX_PARAMETER_ID_LENGTH,
            allowEmpty = false,
        )
        if (existing.pluginCatalogAlias != normalizedPluginAlias || existing.parameterId != normalizedParameterId) {
            throw IllegalStateException(
                "Parameter semantic identity no longer matches the expected pluginCatalogAlias/parameterId",
            )
        }
        entries.remove(normalizedAlias)
        try {
            persist()
        } catch (error: Exception) {
            entries[normalizedAlias] = existing
            throw error
        }
        existing
    }

    private fun loadIfNeeded() {
        if (loaded) return
        val path = storagePath
        if (path == null || !Files.exists(path)) {
            loaded = true
            return
        }
        val catalog = Files.newBufferedReader(path, StandardCharsets.UTF_8).use { reader ->
            gson.fromJson(reader, StoredParameterSemanticCatalog::class.java)
        } ?: throw IllegalStateException("Parameter semantic catalog file is empty: $path")
        if (catalog.version != STORAGE_VERSION) {
            throw IllegalStateException("Unsupported parameter semantic catalog version ${catalog.version}: $path")
        }
        val loadedEntries = linkedMapOf<String, ParameterSemanticEntry>()
        catalog.entries.forEach { entry ->
            if (!entry.confirmedObserved) {
                throw IllegalStateException("Parameter semantic alias '${entry.alias}' is not confirmed observed: $path")
            }
            val normalizedAlias = normalizeAlias(entry.alias)
            val normalizedPluginAlias = normalizeAlias(entry.pluginCatalogAlias)
            val normalizedDeviceName = validateText(
                entry.expectedDeviceName,
                "expectedDeviceName",
                MAX_DEVICE_NAME_LENGTH,
                allowEmpty = false,
            )
            if (entry.parameterIndex !in 0..MAX_PARAMETER_INDEX) {
                throw IllegalStateException("Invalid parameterIndex for '$normalizedAlias': $path")
            }
            val minimum = validateNormalized(entry.minimumNormalized, "minimumNormalized")
            val maximum = validateNormalized(entry.maximumNormalized, "maximumNormalized")
            if (maximum < minimum) {
                throw IllegalStateException("Invalid normalized range for '$normalizedAlias': $path")
            }
            val default = entry.defaultNormalized?.let { validateNormalized(it, "defaultNormalized") }
            if (default != null && default !in minimum..maximum) {
                throw IllegalStateException("Invalid defaultNormalized for '$normalizedAlias': $path")
            }
            val normalizedEntry = entry.copy(
                alias = normalizedAlias,
                pluginCatalogAlias = normalizedPluginAlias,
                expectedDeviceName = normalizedDeviceName,
                parameterId = validateText(
                    entry.parameterId,
                    "parameterId",
                    MAX_PARAMETER_ID_LENGTH,
                    allowEmpty = false,
                ),
                parameterName = validateText(
                    entry.parameterName,
                    "parameterName",
                    MAX_PARAMETER_NAME_LENGTH,
                    allowEmpty = true,
                ),
                semanticRole = validateText(
                    entry.semanticRole,
                    "semanticRole",
                    MAX_SEMANTIC_ROLE_LENGTH,
                    allowEmpty = false,
                ),
                valueKind = normalizeValueKind(entry.valueKind),
                unit = validateText(entry.unit, "unit", MAX_UNIT_LENGTH, allowEmpty = true),
                minimumNormalized = minimum,
                maximumNormalized = maximum,
                defaultNormalized = default,
                description = validateText(
                    entry.description,
                    "description",
                    MAX_DESCRIPTION_LENGTH,
                    allowEmpty = true,
                ),
                notes = validateText(entry.notes, "notes", MAX_NOTES_LENGTH, allowEmpty = true),
                confirmedObserved = true,
            )
            if (loadedEntries.put(normalizedAlias, normalizedEntry) != null) {
                throw IllegalStateException("Duplicate parameter semantic alias '$normalizedAlias': $path")
            }
        }
        entries.putAll(loadedEntries)
        loaded = true
    }

    private fun persist() {
        val path = storagePath ?: return
        val parent = path.toAbsolutePath().normalize().parent
            ?: throw IllegalStateException("Parameter semantic catalog path must have a parent directory")
        Files.createDirectories(parent)
        val temporary = Files.createTempFile(parent, path.fileName.toString(), ".tmp")
        try {
            Files.writeString(
                temporary,
                gson.toJson(StoredParameterSemanticCatalog(STORAGE_VERSION, entries.values.sortedBy { it.alias })),
                StandardCharsets.UTF_8,
                StandardOpenOption.WRITE,
                StandardOpenOption.TRUNCATE_EXISTING,
            )
            try {
                Files.move(
                    temporary,
                    path,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    private fun normalizeAlias(alias: String): String {
        val normalized = alias.trim().lowercase()
        if (!ALIAS_PATTERN.matches(normalized)) {
            throw IllegalArgumentException(
                "alias must match ${ALIAS_PATTERN.pattern} and be at most $MAX_ALIAS_LENGTH characters",
            )
        }
        return normalized
    }

    private fun normalizeValueKind(valueKind: String): String {
        val normalized = valueKind.trim().lowercase()
        if (normalized !in VALUE_KINDS) {
            throw IllegalArgumentException("valueKind must be one of ${VALUE_KINDS.joinToString()}")
        }
        return normalized
    }

    private fun validateNormalized(value: Double, label: String): Double {
        if (!value.isFinite() || value !in 0.0..1.0) {
            throw IllegalArgumentException("$label must be a finite number between 0 and 1")
        }
        return value
    }

    private fun validateText(value: String, label: String, maxLength: Int, allowEmpty: Boolean): String {
        val normalized = value.trim()
        if ((!allowEmpty && normalized.isEmpty()) || normalized.length > maxLength) {
            val length = if (allowEmpty) "0..$maxLength" else "1..$maxLength"
            throw IllegalArgumentException("$label must contain $length characters")
        }
        return normalized
    }

    private data class StoredParameterSemanticCatalog(
        val version: Int = STORAGE_VERSION,
        val entries: List<ParameterSemanticEntry> = emptyList(),
    )

    companion object {
        private const val STORAGE_VERSION = 1
        private const val MAX_ALIAS_LENGTH = 96
        private const val MAX_DEVICE_NAME_LENGTH = 256
        private const val MAX_PARAMETER_INDEX = 1_000_000
        private const val MAX_PARAMETER_ID_LENGTH = 1_024
        private const val MAX_PARAMETER_NAME_LENGTH = 256
        private const val MAX_SEMANTIC_ROLE_LENGTH = 128
        private const val MAX_UNIT_LENGTH = 64
        private const val MAX_DESCRIPTION_LENGTH = 2_048
        private const val MAX_NOTES_LENGTH = 2_048
        private val ALIAS_PATTERN = Regex("[a-z0-9][a-z0-9._-]{0,95}")
        val VALUE_KINDS = listOf("continuous", "bipolar", "toggle", "enum", "integer", "unknown")

        fun fromEnvironment(): ParameterSemanticCatalog {
            val configured = System.getenv("BITWIG_AI_BRIDGE_PARAMETER_SEMANTICS_PATH")?.trim()
                ?.takeIf(String::isNotEmpty)
            val path = configured?.let(Paths::get) ?: Paths.get(
                System.getProperty("user.home"),
                ".codex",
                "bitwig-ai-bridge",
                "parameter-semantics.json",
            )
            return ParameterSemanticCatalog(path)
        }

        fun atPath(path: Path): ParameterSemanticCatalog = ParameterSemanticCatalog(path)

        fun inMemory(): ParameterSemanticCatalog = ParameterSemanticCatalog(null)
    }
}
