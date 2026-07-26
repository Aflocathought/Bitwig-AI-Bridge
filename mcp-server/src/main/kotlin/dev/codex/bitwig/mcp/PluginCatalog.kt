package dev.codex.bitwig.mcp

import com.google.gson.GsonBuilder
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.util.UUID

internal data class PluginCatalogEntry(
    val alias: String,
    val provider: String,
    val deviceId: String,
    val displayName: String,
    val vendor: String = "",
    val category: String = "",
    val notes: String = "",
    val confirmedInstalled: Boolean = true,
    val updatedAtEpochMillis: Long,
)

internal data class PluginCatalogUpsertResult(
    val entry: PluginCatalogEntry,
    val created: Boolean,
)

internal class PluginCatalog private constructor(
    private val storagePath: Path?,
) {
    private val lock = Any()
    private val gson = GsonBuilder().setPrettyPrinting().create()
    private var loaded = false
    private val entries = linkedMapOf<String, PluginCatalogEntry>()

    fun storageDescription(): String = storagePath?.toAbsolutePath()?.normalize()?.toString() ?: "memory"

    fun list(query: String? = null, provider: String? = null): List<PluginCatalogEntry> = synchronized(lock) {
        loadIfNeeded()
        val normalizedQuery = query?.trim()?.lowercase()?.takeIf(String::isNotEmpty)
        val normalizedProvider = provider?.let(::normalizeProvider)
        entries.values.asSequence()
            .filter { entry -> normalizedProvider == null || entry.provider == normalizedProvider }
            .filter { entry ->
                normalizedQuery == null || listOf(
                    entry.alias,
                    entry.displayName,
                    entry.vendor,
                    entry.category,
                    entry.notes,
                    entry.deviceId,
                ).any { it.lowercase().contains(normalizedQuery) }
            }
            .sortedBy { it.alias }
            .toList()
    }

    fun resolve(alias: String): PluginCatalogEntry = synchronized(lock) {
        loadIfNeeded()
        entries[normalizeAlias(alias)]
            ?: throw IllegalArgumentException("Plugin catalog alias '${alias.trim()}' was not found")
    }

    fun upsert(
        alias: String,
        provider: String,
        deviceId: String,
        displayName: String,
        vendor: String,
        category: String,
        notes: String,
        confirmInstalled: Boolean,
    ): PluginCatalogUpsertResult = synchronized(lock) {
        if (!confirmInstalled) {
            throw IllegalArgumentException("confirmInstalled must be true")
        }
        loadIfNeeded()
        val normalizedAlias = normalizeAlias(alias)
        val normalizedProvider = normalizeProvider(provider)
        val normalizedDeviceId = validateDeviceId(normalizedProvider, deviceId)
        val normalizedDisplayName = validateText(displayName, "displayName", MAX_DISPLAY_NAME_LENGTH, false)
        val normalizedVendor = validateText(vendor, "vendor", MAX_METADATA_LENGTH, true)
        val normalizedCategory = validateText(category, "category", MAX_METADATA_LENGTH, true)
        val normalizedNotes = validateText(notes, "notes", MAX_NOTES_LENGTH, true)
        val created = normalizedAlias !in entries
        val entry = PluginCatalogEntry(
            alias = normalizedAlias,
            provider = normalizedProvider,
            deviceId = normalizedDeviceId,
            displayName = normalizedDisplayName,
            vendor = normalizedVendor,
            category = normalizedCategory,
            notes = normalizedNotes,
            confirmedInstalled = true,
            updatedAtEpochMillis = System.currentTimeMillis(),
        )
        entries[normalizedAlias] = entry
        persist()
        PluginCatalogUpsertResult(entry, created)
    }

    fun remove(
        alias: String,
        expectedProvider: String,
        expectedDeviceId: String,
        confirmRemove: Boolean,
    ): PluginCatalogEntry = synchronized(lock) {
        if (!confirmRemove) throw IllegalArgumentException("confirmRemove must be true")
        loadIfNeeded()
        val normalizedAlias = normalizeAlias(alias)
        val existing = entries[normalizedAlias]
            ?: throw IllegalArgumentException("Plugin catalog alias '$normalizedAlias' was not found")
        val normalizedProvider = normalizeProvider(expectedProvider)
        val normalizedDeviceId = validateDeviceId(normalizedProvider, expectedDeviceId)
        if (existing.provider != normalizedProvider || existing.deviceId != normalizedDeviceId) {
            throw IllegalStateException("Plugin catalog identity no longer matches the expected provider/deviceId")
        }
        entries.remove(normalizedAlias)
        persist()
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
            gson.fromJson(reader, StoredPluginCatalog::class.java)
        } ?: throw IllegalStateException("Plugin catalog file is empty: $path")
        if (catalog.version != STORAGE_VERSION) {
            throw IllegalStateException("Unsupported plugin catalog version ${catalog.version}: $path")
        }
        val loadedEntries = linkedMapOf<String, PluginCatalogEntry>()
        catalog.entries.forEach { entry ->
            val normalizedAlias = normalizeAlias(entry.alias)
            val normalizedProvider = normalizeProvider(entry.provider)
            if (!entry.confirmedInstalled) {
                throw IllegalStateException("Plugin catalog alias '$normalizedAlias' is not confirmed installed: $path")
            }
            val normalizedEntry = entry.copy(
                alias = normalizedAlias,
                provider = normalizedProvider,
                deviceId = validateDeviceId(normalizedProvider, entry.deviceId),
                displayName = validateText(entry.displayName, "displayName", MAX_DISPLAY_NAME_LENGTH, false),
                vendor = validateText(entry.vendor, "vendor", MAX_METADATA_LENGTH, true),
                category = validateText(entry.category, "category", MAX_METADATA_LENGTH, true),
                notes = validateText(entry.notes, "notes", MAX_NOTES_LENGTH, true),
                confirmedInstalled = true,
            )
            if (loadedEntries.put(normalizedAlias, normalizedEntry) != null) {
                throw IllegalStateException("Duplicate plugin catalog alias '$normalizedAlias': $path")
            }
        }
        entries.putAll(loadedEntries)
        loaded = true
    }

    private fun persist() {
        val path = storagePath ?: return
        val parent = path.toAbsolutePath().normalize().parent
            ?: throw IllegalStateException("Plugin catalog path must have a parent directory")
        Files.createDirectories(parent)
        val temporary = Files.createTempFile(parent, path.fileName.toString(), ".tmp")
        try {
            Files.writeString(
                temporary,
                gson.toJson(StoredPluginCatalog(STORAGE_VERSION, entries.values.sortedBy { it.alias })),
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

    private fun normalizeProvider(provider: String): String {
        val normalized = provider.trim().lowercase()
        if (normalized !in PROVIDERS) {
            throw IllegalArgumentException("provider must be one of ${PROVIDERS.joinToString()}")
        }
        return normalized
    }

    private fun validateDeviceId(provider: String, deviceId: String): String {
        val normalized = deviceId.trim()
        if (normalized.isEmpty() || normalized.length > MAX_DEVICE_ID_LENGTH) {
            throw IllegalArgumentException("deviceId must contain 1..$MAX_DEVICE_ID_LENGTH characters")
        }
        when (provider) {
            "bitwig" -> {
                val uuid = runCatching { UUID.fromString(normalized) }
                    .getOrElse { throw IllegalArgumentException("Bitwig deviceId must be a UUID") }
                if (!uuid.toString().equals(normalized, ignoreCase = true)) {
                    throw IllegalArgumentException("Bitwig deviceId must use canonical UUID form")
                }
                return uuid.toString()
            }
            "vst2" -> {
                if (!VST2_ID_PATTERN.matches(normalized)) {
                    throw IllegalArgumentException("VST2 deviceId must be signed decimal or 0x hexadecimal")
                }
            }
        }
        return normalized
    }

    private fun validateText(value: String, label: String, maxLength: Int, allowEmpty: Boolean): String {
        val normalized = value.trim()
        if ((!allowEmpty && normalized.isEmpty()) || normalized.length > maxLength) {
            val length = if (allowEmpty) "0..$maxLength" else "1..$maxLength"
            throw IllegalArgumentException("$label must contain $length characters")
        }
        return normalized
    }

    private data class StoredPluginCatalog(
        val version: Int = STORAGE_VERSION,
        val entries: List<PluginCatalogEntry> = emptyList(),
    )

    companion object {
        private const val STORAGE_VERSION = 1
        private const val MAX_ALIAS_LENGTH = 64
        private const val MAX_DEVICE_ID_LENGTH = 512
        private const val MAX_DISPLAY_NAME_LENGTH = 256
        private const val MAX_METADATA_LENGTH = 256
        private const val MAX_NOTES_LENGTH = 2_048
        private val PROVIDERS = listOf("bitwig", "vst2", "vst3", "clap")
        private val ALIAS_PATTERN = Regex("[a-z0-9][a-z0-9._-]{0,63}")
        private val VST2_ID_PATTERN = Regex("(?:-?[0-9]+|0[xX][0-9a-fA-F]{1,8})")

        fun fromEnvironment(): PluginCatalog {
            val configured = System.getenv("BITWIG_AI_BRIDGE_PLUGIN_CATALOG_PATH")?.trim()
                ?.takeIf(String::isNotEmpty)
            val path = configured?.let(Paths::get) ?: Paths.get(
                System.getProperty("user.home"),
                ".codex",
                "bitwig-ai-bridge",
                "plugin-catalog.json",
            )
            return PluginCatalog(path)
        }

        fun atPath(path: Path): PluginCatalog = PluginCatalog(path)

        fun inMemory(): PluginCatalog = PluginCatalog(null)
    }
}
