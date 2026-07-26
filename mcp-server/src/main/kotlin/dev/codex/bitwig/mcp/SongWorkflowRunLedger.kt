package dev.codex.bitwig.mcp

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.util.UUID

internal class SongWorkflowRunLedger private constructor(
    private val storagePath: Path?,
) {
    private val lock = Any()
    private val gson = GsonBuilder().setPrettyPrinting().create()
    private val runs = linkedMapOf<String, JsonObject>()
    private var loaded = false

    fun storageDescription(): String = storagePath?.toAbsolutePath()?.normalize()?.toString() ?: "memory"

    fun findByExecutionKey(executionKey: String): JsonObject? = synchronized(lock) {
        loadIfNeeded()
        runs.values.firstOrNull { it.stringValue("executionKey") == executionKey }?.deepCopy()
    }

    fun get(runId: String): JsonObject? = synchronized(lock) {
        loadIfNeeded()
        runs[runId]?.deepCopy()
    }

    fun list(maximumRuns: Int = 20): List<JsonObject> = synchronized(lock) {
        require(maximumRuns in 1..MAX_RETURNED_RUNS) { "maximumRuns must be 1..$MAX_RETURNED_RUNS" }
        loadIfNeeded()
        runs.values.toList().takeLast(maximumRuns).asReversed().map(JsonObject::deepCopy)
    }

    fun create(run: JsonObject): JsonObject = synchronized(lock) {
        loadIfNeeded()
        val runId = run.requiredLedgerString("runId")
        val executionKey = run.requiredLedgerString("executionKey")
        if (runId in runs) throw IllegalStateException("Workflow runId '$runId' already exists")
        if (runs.values.any { it.stringValue("executionKey") == executionKey }) {
            throw IllegalStateException("Workflow executionKey '$executionKey' already exists")
        }
        while (runs.size >= MAX_STORED_RUNS) {
            val removable = runs.entries.firstOrNull {
                it.value.stringValue("status") !in setOf("running", "failed_or_uncertain")
            }
                ?: throw IllegalStateException("Workflow run ledger is full of unfinished runs")
            runs.remove(removable.key)
        }
        runs[runId] = run.deepCopy()
        persist()
        runs.getValue(runId).deepCopy()
    }

    fun update(runId: String, update: (JsonObject) -> Unit): JsonObject = synchronized(lock) {
        loadIfNeeded()
        val existing = runs[runId] ?: throw IllegalArgumentException("Workflow runId '$runId' was not found")
        val copy = existing.deepCopy()
        update(copy)
        copy.addProperty("updatedAtEpochMillis", System.currentTimeMillis())
        runs[runId] = copy
        persist()
        copy.deepCopy()
    }

    private fun loadIfNeeded() {
        if (loaded) return
        val path = storagePath
        if (path == null || !Files.exists(path)) {
            loaded = true
            return
        }
        val root = Files.newBufferedReader(path, StandardCharsets.UTF_8).use(JsonParser::parseReader)
        if (!root.isJsonObject) throw IllegalStateException("Workflow run ledger root must be an object: $path")
        val rootObject = root.asJsonObject
        if (rootObject.get("version")?.asInt != STORAGE_VERSION) {
            throw IllegalStateException("Unsupported workflow run ledger version: $path")
        }
        val storedRuns = rootObject.getAsJsonArray("runs")
            ?: throw IllegalStateException("Workflow run ledger has no runs array: $path")
        storedRuns.forEachIndexed { index, element ->
            if (!element.isJsonObject) throw IllegalStateException("Workflow run ledger runs[$index] is invalid: $path")
            val run = element.asJsonObject
            val runId = run.requiredLedgerString("runId")
            val executionKey = run.requiredLedgerString("executionKey")
            if (runs.put(runId, run.deepCopy()) != null) {
                throw IllegalStateException("Duplicate workflow runId '$runId': $path")
            }
            if (runs.values.count { it.stringValue("executionKey") == executionKey } > 1) {
                throw IllegalStateException("Duplicate workflow executionKey '$executionKey': $path")
            }
        }
        if (runs.size > MAX_STORED_RUNS) throw IllegalStateException("Workflow run ledger exceeds capacity: $path")
        loaded = true
    }

    private fun persist() {
        val path = storagePath ?: return
        val parent = path.toAbsolutePath().normalize().parent
            ?: throw IllegalStateException("Workflow run ledger path must have a parent directory")
        Files.createDirectories(parent)
        val temporary = Files.createTempFile(parent, path.fileName.toString(), ".tmp")
        try {
            val root = JsonObject().apply {
                addProperty("version", STORAGE_VERSION)
                add("runs", gson.toJsonTree(runs.values))
            }
            Files.writeString(
                temporary,
                gson.toJson(root),
                StandardCharsets.UTF_8,
                StandardOpenOption.WRITE,
                StandardOpenOption.TRUNCATE_EXISTING,
            )
            try {
                Files.move(
                    temporary,
                    path,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(temporary)
        }
    }

    companion object {
        private const val STORAGE_VERSION = 1
        private const val MAX_STORED_RUNS = 256
        const val MAX_RETURNED_RUNS = 100

        fun inMemory(): SongWorkflowRunLedger = SongWorkflowRunLedger(null)

        fun atPath(path: Path): SongWorkflowRunLedger = SongWorkflowRunLedger(path.toAbsolutePath().normalize())

        fun fromEnvironment(environment: Map<String, String> = System.getenv()): SongWorkflowRunLedger {
            val configured = environment["BITWIG_AI_BRIDGE_WORKFLOW_RUNS_PATH"]?.trim()?.takeIf(String::isNotEmpty)
            val path = if (configured != null) {
                Paths.get(configured)
            } else {
                val userHome = environment["USERPROFILE"] ?: environment["HOME"] ?: System.getProperty("user.home")
                Paths.get(userHome, ".codex", "bitwig-ai-bridge", "workflow-runs.json")
            }
            return atPath(path)
        }

        fun launcherPerformanceFromEnvironment(
            environment: Map<String, String> = System.getenv(),
        ): SongWorkflowRunLedger {
            val configured = environment["BITWIG_AI_BRIDGE_LAUNCHER_PERFORMANCE_RUNS_PATH"]
                ?.trim()
                ?.takeIf(String::isNotEmpty)
            val path = if (configured != null) {
                Paths.get(configured)
            } else {
                val userHome = environment["USERPROFILE"] ?: environment["HOME"] ?: System.getProperty("user.home")
                Paths.get(userHome, ".codex", "bitwig-ai-bridge", "launcher-performance-runs.json")
            }
            return atPath(path)
        }
    }
}

internal class SongWorkflowStepExecutor(
    private val callBridge: (String, JsonObject?) -> JsonObject,
    private val pluginCatalog: PluginCatalog,
    private val ledger: SongWorkflowRunLedger,
    private val parameterSemanticCatalog: ParameterSemanticCatalog = ParameterSemanticCatalog.inMemory(),
) {
    fun execute(input: JsonObject): JsonObject {
        val executionKey = input.requiredExecutionKey()
        val expectedPlanDigest = input.requiredExecutionString("expectedPlanDigest").lowercase()
        if (!PLAN_DIGEST_PATTERN.matches(expectedPlanDigest)) {
            throw IllegalArgumentException("expectedPlanDigest must be a 64-character SHA-256 hex digest")
        }
        if (!input.requiredExecutionBoolean("confirmExecute")) {
            throw IllegalArgumentException("confirmExecute must be true")
        }
        val confirmDestructive = input.optionalExecutionBoolean("confirmDestructiveActions", false)
        val maximumActions = input.optionalExecutionInteger("maximumActions", 16, 1, 32)
        val blueprint = input.get("blueprint")?.takeIf { it.isJsonObject }?.asJsonObject
            ?: throw IllegalArgumentException("blueprint must be an object")

        ledger.findByExecutionKey(executionKey)?.let { existing ->
            if (existing.stringValue("planDigest") != expectedPlanDigest) {
                throw IllegalStateException("executionKey '$executionKey' is already bound to a different planDigest")
            }
            return existing.apply {
                addProperty("replayed", true)
                addProperty("noActionsReexecuted", true)
                addProperty("recoveryRequired", stringValue("status") in setOf("running", "failed_or_uncertain"))
            }
        }

        val captured = captureSongWorkflowSnapshots(callBridge)
        val plan = SongWorkflowPlanner(pluginCatalog, parameterSemanticCatalog)
            .evaluate(blueprint, captured.snapshots, includeActions = true)
        val actualPlanDigest = plan.stringValue("planDigest")
        if (actualPlanDigest != expectedPlanDigest) {
            throw IllegalStateException(
                "Song Workflow plan changed: expected $expectedPlanDigest but fresh plan is $actualPlanDigest",
            )
        }
        val allNextActions = plan.getAsJsonArray("nextActions")?.deepCopyObjects() ?: emptyList()
        if (allNextActions.isEmpty()) {
            return JsonObject().apply {
                addProperty("status", if (plan.get("complete")?.asBoolean == true) "already_satisfied" else "blocked")
                addProperty("executionKey", executionKey)
                addProperty("planDigest", actualPlanDigest)
                addProperty("blueprintDigest", plan.stringValue("blueprintDigest"))
                addProperty("executedActionCount", 0)
                addProperty("verificationRequired", false)
                add("plan", plan)
            }
        }
        val selectedActions = allNextActions.take(maximumActions)
        if (selectedActions.any { it.get("destructive")?.asBoolean == true } && !confirmDestructive) {
            throw IllegalArgumentException(
                "confirmDestructiveActions must be true because the selected action prefix contains a destructive write",
            )
        }

        val finalFence = callBridge("get_project", null)
        if (
            finalFence.longValue("projectObservationRevision") != plan.longValue("projectObservationRevision") ||
            finalFence.longValue("projectChangeRevision") != plan.longValue("projectChangeRevision")
        ) {
            throw IllegalStateException("Project changed after planning and before execution; request a fresh plan")
        }

        val now = System.currentTimeMillis()
        val runId = UUID.randomUUID().toString()
        ledger.create(JsonObject().apply {
            addProperty("runId", runId)
            addProperty("executionKey", executionKey)
            addProperty("status", "running")
            addProperty("projectName", plan.stringValue("observedProjectName"))
            addProperty("blueprintDigest", plan.stringValue("blueprintDigest"))
            addProperty("planDigest", actualPlanDigest)
            addProperty("projectObservationRevisionBefore", plan.longValue("projectObservationRevision"))
            addProperty("projectChangeRevisionBefore", plan.longValue("projectChangeRevision"))
            addProperty("snapshotCaptureAttempts", captured.captureAttempts)
            addProperty("plannedNextActionCount", allNextActions.size)
            addProperty("selectedActionCount", selectedActions.size)
            addProperty("maximumActions", maximumActions)
            addProperty("startedAtEpochMillis", now)
            addProperty("updatedAtEpochMillis", now)
            add("actions", com.google.gson.JsonArray())
        })

        val dispatcher = SongWorkflowActionDispatcher(callBridge, pluginCatalog, parameterSemanticCatalog)
        var failure: Exception? = null
        selectedActions.forEachIndexed { index, action ->
            if (failure != null) return@forEachIndexed
            val actionStarted = System.currentTimeMillis()
            ledger.update(runId) { run ->
                run.getAsJsonArray("actions").add(JsonObject().apply {
                    addProperty("actionIndex", index)
                    addProperty("tool", action.stringValue("tool"))
                    addProperty("status", "started")
                    addProperty("startedAtEpochMillis", actionStarted)
                    addProperty("requiresRefreshBarrier", action.get("requiresRefreshBarrier")?.asBoolean ?: false)
                    addProperty("destructive", action.get("destructive")?.asBoolean ?: false)
                    addProperty("idempotent", action.get("idempotent")?.asBoolean ?: false)
                    add("arguments", action.getAsJsonObject("arguments")?.deepCopy() ?: JsonObject())
                })
            }
            try {
                val dispatchResult = dispatcher.dispatch(action)
                ledger.update(runId) { run ->
                    run.getAsJsonArray("actions").last().asJsonObject.apply {
                        addProperty("status", "completed")
                        addProperty("completedAtEpochMillis", System.currentTimeMillis())
                        add("result", dispatchResult)
                    }
                }
            } catch (error: Exception) {
                failure = error
                ledger.update(runId) { run ->
                    run.getAsJsonArray("actions").last().asJsonObject.apply {
                        addProperty("status", "failed_or_uncertain")
                        addProperty("completedAtEpochMillis", System.currentTimeMillis())
                        addProperty("error", error.message ?: error.javaClass.simpleName)
                        addProperty("outcomeKnown", false)
                    }
                    run.addProperty("status", "failed_or_uncertain")
                    run.addProperty("lastError", error.message ?: error.javaClass.simpleName)
                    run.addProperty("recoveryRequired", true)
                    run.addProperty("verificationRequired", true)
                }
            }
        }

        val postProject = runCatching { callBridge("get_project", null) }
        val barrierExecuted = selectedActions.any { it.get("requiresRefreshBarrier")?.asBoolean == true }
        val completed = ledger.update(runId) { run ->
            if (failure == null) run.addProperty("status", "awaiting_refresh")
            run.addProperty("completedActionCount", run.getAsJsonArray("actions").count {
                it.asJsonObject.stringValue("status") == "completed"
            })
            run.addProperty("actionLimitReached", selectedActions.size < allNextActions.size)
            run.addProperty("refreshBarrierExecuted", barrierExecuted)
            run.addProperty("verificationRequired", true)
            run.addProperty("nextInstruction", "Wait for observer changes, then call bitwig_plan_song_workflow again")
            postProject.getOrNull()?.let { project ->
                run.addProperty("projectObservationRevisionImmediatelyAfter", project.longValue("projectObservationRevision"))
                run.addProperty("projectChangeRevisionImmediatelyAfter", project.longValue("projectChangeRevision"))
            }
            postProject.exceptionOrNull()?.let { error ->
                run.addProperty("postExecutionSnapshotError", error.message ?: error.javaClass.simpleName)
            }
        }
        return completed.apply {
            addProperty("replayed", false)
            addProperty("noActionsReexecuted", false)
            addProperty("ledgerStoragePath", ledger.storageDescription())
        }
    }

    companion object {
        private val PLAN_DIGEST_PATTERN = Regex("^[0-9a-fA-F]{64}$")
    }
}

private fun JsonObject.requiredExecutionKey(): String = requiredExecutionString("executionKey").also {
    if (!Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,95}$").matches(it)) {
        throw IllegalArgumentException("executionKey must match ^[A-Za-z0-9][A-Za-z0-9._-]{0,95}$")
    }
}

private fun JsonObject.requiredExecutionString(name: String): String {
    val value = get(name)
    if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isString || value.asString.isBlank()) {
        throw IllegalArgumentException("$name must be a non-blank string")
    }
    return value.asString
}

private fun JsonObject.requiredExecutionBoolean(name: String): Boolean {
    val value = get(name)
    if (value == null || !value.isJsonPrimitive || !value.asJsonPrimitive.isBoolean) {
        throw IllegalArgumentException("$name must be a boolean")
    }
    return value.asBoolean
}

private fun JsonObject.optionalExecutionBoolean(name: String, default: Boolean): Boolean {
    val value = get(name) ?: return default
    if (!value.isJsonPrimitive || !value.asJsonPrimitive.isBoolean) {
        throw IllegalArgumentException("$name must be a boolean")
    }
    return value.asBoolean
}

private fun JsonObject.optionalExecutionInteger(name: String, default: Int, minimum: Int, maximum: Int): Int {
    val value = get(name) ?: return default
    if (!value.isJsonPrimitive || !value.asJsonPrimitive.isNumber) throw IllegalArgumentException("$name must be an integer")
    val number = value.asDouble
    if (!number.isFinite() || number % 1.0 != 0.0 || number !in minimum.toDouble()..maximum.toDouble()) {
        throw IllegalArgumentException("$name must be an integer in $minimum..$maximum")
    }
    return number.toInt()
}

private fun JsonObject.requiredLedgerString(name: String): String = stringValue(name).also {
    if (it.isBlank()) throw IllegalStateException("Workflow run ledger $name must be a non-blank string")
}

internal fun JsonObject.stringValue(name: String): String = get(name)?.takeIf {
    it.isJsonPrimitive && it.asJsonPrimitive.isString
}?.asString ?: ""

internal fun JsonObject.longValue(name: String): Long = get(name)?.takeIf {
    it.isJsonPrimitive && it.asJsonPrimitive.isNumber
}?.asLong ?: 0L
