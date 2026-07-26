package dev.codex.bitwig.mcp

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.io.TempDir

class SongWorkflowRuntimeTest {
    @TempDir
    lateinit var temporaryDirectory: Path

    @Test
    fun `canonical digest ignores object property order`() {
        val first = JsonParser.parseString("""{"b":2,"a":{"z":3,"x":[1,true]}}""")
        val second = JsonParser.parseString("""{"a":{"x":[1,true],"z":3},"b":2}""")
        val changed = JsonParser.parseString("""{"a":{"x":[1,false],"z":3},"b":2}""")

        assertEquals(songWorkflowDigest(first), songWorkflowDigest(second))
        assertFalse(songWorkflowDigest(first) == songWorkflowDigest(changed))
    }

    @Test
    fun `snapshot capture retries when the project revision changes mid-read`() {
        var projectCalls = 0
        val captured = captureSongWorkflowSnapshots({ method, _ ->
            when (method) {
                "get_project" -> {
                    projectCalls += 1
                    project(if (projectCalls == 1) 1 else 2)
                }
                "get_transport" -> json("""{"tempo":120.0}""")
                "get_groove" -> json("""{"ready":true}""")
                "get_selected_clips" -> JsonObject()
                else -> error(method)
            }
        })

        assertEquals(2, captured.captureAttempts)
        assertEquals(2, captured.snapshots.project.get("projectObservationRevision").asInt)
        assertEquals(4, projectCalls)
    }

    @Test
    fun `dispatcher resolves catalog aliases before calling bridge`() {
        val catalog = PluginCatalog.inMemory()
        catalog.upsert(
            "surge", "clap", "org.surge-synth-team.surge-xt", "Surge XT", "", "", "", true,
        )
        var acceptedMethod = ""
        var acceptedArguments = JsonObject()
        val dispatcher = SongWorkflowActionDispatcher({ method, arguments ->
            acceptedMethod = method
            acceptedArguments = arguments!!.deepCopy()
            json("""{"action":"accepted"}""")
        }, catalog)
        val action = json("""
            {
              "tool":"bitwig_insert_device",
              "arguments":{"trackIndex":0,"expectedChannelId":"track-1","location":"end","catalogAlias":"surge"}
            }
        """)

        dispatcher.dispatch(action)

        assertEquals("device_insert", acceptedMethod)
        assertEquals("clap", acceptedArguments.get("provider").asString)
        assertEquals("org.surge-synth-team.surge-xt", acceptedArguments.get("deviceId").asString)
        assertFalse(acceptedArguments.has("catalogAlias"))
    }

    @Test
    fun `dispatcher preserves guarded group arguments and calls track group bridge method`() {
        var acceptedMethod = ""
        var acceptedArguments = JsonObject()
        val dispatcher = SongWorkflowActionDispatcher({ method, arguments ->
            acceptedMethod = method
            acceptedArguments = arguments!!.deepCopy()
            JsonObject()
        }, PluginCatalog.inMemory())
        val action = json("""
            {
              "tool":"bitwig_move_tracks_into_group",
              "arguments":{
                "expectedProjectName":"Song",
                "expectedTotalTrackCount":3,
                "expectedTrackOrder":["group-band","track-drums","track-synth"],
                "sources":[{
                  "trackIndex":2,
                  "expectedChannelId":"track-synth",
                  "expectedTrackName":"Old Synth",
                  "expectedParentChannelId":null
                }],
                "targetGroup":{
                  "trackIndex":0,
                  "expectedChannelId":"group-band",
                  "expectedTrackName":"Band",
                  "expectedParentChannelId":null
                },
                "targetChild":{
                  "trackIndex":1,
                  "expectedChannelId":"track-drums",
                  "expectedTrackName":"Drums",
                  "expectedParentChannelId":"group-band"
                },
                "groupPlacement":"before",
                "confirmMove":true
              }
            }
        """)

        dispatcher.dispatch(action)

        assertEquals("track_group", acceptedMethod)
        assertEquals(action.getAsJsonObject("arguments"), acceptedArguments)
    }

    @Test
    fun `dispatcher preserves guarded top-level arguments and calls top-level bridge method`() {
        var acceptedMethod = ""
        var acceptedArguments = JsonObject()
        val dispatcher = SongWorkflowActionDispatcher({ method, arguments ->
            acceptedMethod = method
            acceptedArguments = arguments!!.deepCopy()
            JsonObject()
        }, PluginCatalog.inMemory())
        val action = json("""
            {
              "tool":"bitwig_move_tracks_to_top_level",
              "arguments":{
                "expectedProjectName":"Song",
                "expectedTotalTrackCount":3,
                "expectedTrackOrder":["group-band","track-drums","track-synth"],
                "sources":[{
                  "trackIndex":2,
                  "expectedChannelId":"track-synth",
                  "expectedTrackName":"Old Synth",
                  "expectedParentChannelId":"group-band"
                }],
                "targetTrack":{
                  "trackIndex":0,
                  "expectedChannelId":"group-band",
                  "expectedTrackName":"Band",
                  "expectedParentChannelId":null
                },
                "topLevelPlacement":"after",
                "confirmMove":true
              }
            }
        """)

        dispatcher.dispatch(action)

        assertEquals("track_move_top_level", acceptedMethod)
        assertEquals(action.getAsJsonObject("arguments"), acceptedArguments)
    }

    @Test
    fun `dispatcher preserves expressive Launcher note writes`() {
        var acceptedMethod = ""
        var acceptedArguments = JsonObject()
        val dispatcher = SongWorkflowActionDispatcher({ method, arguments ->
            acceptedMethod = method
            acceptedArguments = arguments!!.deepCopy()
            JsonObject()
        }, PluginCatalog.inMemory())
        val action = json("""
            {
              "tool":"bitwig_write_selected_launcher_clip_notes",
              "arguments":{
                "expectedProjectName":"Song",
                "trackIndex":0,
                "expectedChannelId":"track-1",
                "writeMode":"replace_all",
                "notes":[[0.0,60,1.0,100,0]],
                "noteExpressions":[{
                  "noteIndex":0,"chance":0.75,"occurrence":"fill","pressure":0.4
                }]
              }
            }
        """)

        dispatcher.dispatch(action)

        assertEquals("launcher_clip_write_notes", acceptedMethod)
        assertEquals(action.getAsJsonObject("arguments"), acceptedArguments)
    }

    @Test
    fun `dispatcher maps guarded Song Workflow color actions`() {
        val calls = mutableListOf<Pair<String, JsonObject>>()
        val dispatcher = SongWorkflowActionDispatcher({ method, arguments ->
            calls += method to arguments!!.deepCopy()
            JsonObject()
        }, PluginCatalog.inMemory())
        listOf(
            json("""{
              "tool":"bitwig_set_scene_color",
              "arguments":{"sceneIndex":0,"expectedName":"Verse","red":0.1,"green":0.2,"blue":0.3}
            }"""),
            json("""{
              "tool":"bitwig_set_track_color",
              "arguments":{"trackIndex":0,"expectedChannelId":"track-1","red":0.4,"green":0.5,"blue":0.6}
            }"""),
            json("""{
              "tool":"bitwig_set_master_color",
              "arguments":{"expectedChannelId":"master-1","red":0.7,"green":0.8,"blue":0.9}
            }"""),
        ).forEach(dispatcher::dispatch)

        assertEquals(
            listOf("scene_set_color", "track_set_color", "master_set_color"),
            calls.map { it.first },
        )
        assertEquals(0.9, calls.last().second.get("blue").asDouble)
    }

    @Test
    fun `dispatcher maps Song Workflow recording preparation actions`() {
        val calls = mutableListOf<Pair<String, JsonObject>>()
        val dispatcher = SongWorkflowActionDispatcher({ method, arguments ->
            calls += method to arguments!!.deepCopy()
            JsonObject()
        }, PluginCatalog.inMemory())
        listOf(
            json("""{
              "tool":"bitwig_set_automation_write",
              "arguments":{"mode":"touch","arrangerEnabled":true,"confirmAutomationWrite":true}
            }"""),
            json("""{
              "tool":"bitwig_set_recording_quantization",
              "arguments":{"grid":"1/16","quantizeNoteLength":true}
            }"""),
        ).forEach(dispatcher::dispatch)

        assertEquals(
            listOf("transport_set_automation_write", "transport_set_recording_quantization"),
            calls.map { it.first },
        )
        assertTrue(calls.first().second.get("confirmAutomationWrite").asBoolean)
    }

    @Test
    fun `dispatcher maps guarded track performance routing`() {
        var acceptedMethod = ""
        var acceptedArguments = JsonObject()
        val dispatcher = SongWorkflowActionDispatcher({ method, arguments ->
            acceptedMethod = method
            acceptedArguments = arguments!!.deepCopy()
            JsonObject()
        }, PluginCatalog.inMemory())
        val action = json("""{
          "tool":"bitwig_set_track_performance_routing",
          "arguments":{
            "trackIndex":2,"expectedChannelId":"effect-1",
            "crossFadeMode":"B","effectTrackPreFader":true
          }
        }""")

        dispatcher.dispatch(action)

        assertEquals("track_set_performance_routing", acceptedMethod)
        assertEquals(action.getAsJsonObject("arguments"), acceptedArguments)
    }

    @Test
    fun `dispatcher maps guarded Group expansion`() {
        var acceptedMethod = ""
        var acceptedArguments = JsonObject()
        val dispatcher = SongWorkflowActionDispatcher({ method, arguments ->
            acceptedMethod = method
            acceptedArguments = arguments!!.deepCopy()
            JsonObject()
        }, PluginCatalog.inMemory())
        val action = json("""{
          "tool":"bitwig_set_track_group_expanded",
          "arguments":{"trackIndex":0,"expectedChannelId":"group-1","expanded":true}
        }""")

        dispatcher.dispatch(action)

        assertEquals("track_set_group_expanded", acceptedMethod)
        assertEquals(action.getAsJsonObject("arguments"), acceptedArguments)
    }

    @Test
    fun `dispatcher maps Project Cue convergence`() {
        var acceptedMethod = ""
        var acceptedArguments = JsonObject()
        val dispatcher = SongWorkflowActionDispatcher({ method, arguments ->
            acceptedMethod = method
            acceptedArguments = arguments!!.deepCopy()
            JsonObject()
        }, PluginCatalog.inMemory())
        val action = json("""{
          "tool":"bitwig_set_project_cue",
          "arguments":{"volumeNormalized":0.35,"mixNormalized":0.7}
        }""")

        dispatcher.dispatch(action)

        assertEquals("project_set_cue", acceptedMethod)
        assertEquals(action.getAsJsonObject("arguments"), acceptedArguments)
    }

    @Test
    fun `dispatcher maps whole project track state clearing`() {
        var acceptedMethod = ""
        var acceptedArguments = JsonObject()
        val dispatcher = SongWorkflowActionDispatcher({ method, arguments ->
            acceptedMethod = method
            acceptedArguments = arguments!!.deepCopy()
            JsonObject()
        }, PluginCatalog.inMemory())
        val action = json("""{
          "tool":"bitwig_clear_project_track_states",
          "arguments":{"clearSolo":true,"clearArm":true}
        }""")

        dispatcher.dispatch(action)

        assertEquals("project_clear_track_states", acceptedMethod)
        assertEquals(action.getAsJsonObject("arguments"), acceptedArguments)
    }

    @Test
    fun `dispatcher resolves semantic aliases to exact official parameter guards`() {
        val pluginCatalog = PluginCatalog.inMemory().apply {
            upsert("polymer", "vst3", "polymer-test-id", "Polymer", "", "", "", true)
        }
        val parameterCatalog = ParameterSemanticCatalog.inMemory().apply {
            upsert(
                alias = "polymer.filter.cutoff",
                pluginCatalogAlias = "polymer",
                expectedDeviceName = "Polymer",
                parameterIndex = 12,
                parameterId = "cutoff-id",
                parameterName = "Cutoff",
                semanticRole = "filter.cutoff",
                valueKind = "continuous",
                unit = "Hz",
                minimumNormalized = 0.1,
                maximumNormalized = 0.9,
                defaultNormalized = 0.5,
                description = "",
                notes = "",
                confirmObserved = true,
                pluginCatalog = pluginCatalog,
            )
        }
        var acceptedMethod = ""
        var acceptedArguments = JsonObject()
        val dispatcher = SongWorkflowActionDispatcher({ method, arguments ->
            acceptedMethod = method
            acceptedArguments = arguments!!.deepCopy()
            JsonObject()
        }, pluginCatalog, parameterCatalog)

        dispatcher.dispatch(json("""
            {
              "tool":"bitwig_set_device_direct_parameter",
              "arguments":{
                "trackIndex":0,
                "expectedChannelId":"track-1",
                "deviceIndex":0,
                "expectedDeviceName":"Polymer",
                "expectedPresetName":"Init",
                "parameterSemanticAlias":"polymer.filter.cutoff",
                "valueNormalized":0.6
              }
            }
        """))

        assertEquals("device_set_direct_parameter", acceptedMethod)
        assertEquals(12, acceptedArguments.get("parameterIndex").asInt)
        assertEquals("cutoff-id", acceptedArguments.get("expectedParameterId").asString)
        assertEquals("Cutoff", acceptedArguments.get("expectedParameterName").asString)
        assertFalse(acceptedArguments.has("parameterSemanticAlias"))
    }

    @Test
    fun `executes an exact plan once and persists replay protection`() {
        val catalog = PluginCatalog.inMemory()
        val path = temporaryDirectory.resolve("workflow-runs.json")
        val ledger = SongWorkflowRunLedger.atPath(path)
        val blueprint = json("""{"projectName":"Song","transport":{"tempoBpm":128.0}}""")
        val snapshots = SongWorkflowSnapshots(
            project = project(7),
            transport = json("""{"tempo":120.0}"""),
            groove = json("""{"ready":true}"""),
            selectedClips = JsonObject(),
        )
        val plan = SongWorkflowPlanner(catalog).evaluate(blueprint, snapshots, includeActions = true)
        var tempoWrites = 0
        val caller: (String, JsonObject?) -> JsonObject = { method, arguments ->
            when (method) {
                "get_project" -> project(7)
                "get_transport" -> json("""{"tempo":120.0}""")
                "get_groove" -> json("""{"ready":true}""")
                "get_selected_clips" -> JsonObject()
                "transport_set_tempo" -> {
                    tempoWrites += 1
                    assertEquals(128.0, arguments!!.get("bpm").asDouble)
                    json("""{"action":"transport_set_tempo"}""")
                }
                else -> error(method)
            }
        }
        val request = executionRequest(blueprint, plan.stringValue("planDigest"), "song.step.1")
        val executor = SongWorkflowStepExecutor(caller, catalog, ledger)

        val result = executor.execute(request)
        assertEquals("awaiting_refresh", result.get("status").asString)
        assertEquals(1, result.get("completedActionCount").asInt)
        assertTrue(result.get("verificationRequired").asBoolean)
        assertEquals(1, tempoWrites)

        val replay = executor.execute(request)
        assertTrue(replay.get("replayed").asBoolean)
        assertTrue(replay.get("noActionsReexecuted").asBoolean)
        assertEquals(1, tempoWrites)

        val reloaded = SongWorkflowRunLedger.atPath(path).findByExecutionKey("song.step.1")!!
        assertEquals(result.get("runId").asString, reloaded.get("runId").asString)
        assertEquals("completed", reloaded.getAsJsonArray("actions")[0].asJsonObject.get("status").asString)
    }

    @Test
    fun `executes one existing-group convergence barrier through the crash-safe ledger`() {
        val catalog = PluginCatalog.inMemory()
        val ledger = SongWorkflowRunLedger.inMemory()
        val project = hierarchyProject()
        val blueprint = hierarchyBlueprint()
        val plan = SongWorkflowPlanner(catalog).evaluate(
            blueprint,
            SongWorkflowSnapshots(
                project,
                json("""{"tempo":120.0}"""),
                json("""{"ready":true}"""),
                JsonObject(),
            ),
            includeActions = true,
        )
        assertEquals(
            "bitwig_move_tracks_into_group",
            plan.getAsJsonArray("nextActions")[0].asJsonObject.get("tool").asString,
        )
        var groupWrites = 0
        val caller: (String, JsonObject?) -> JsonObject = { method, arguments ->
            when (method) {
                "get_project" -> project.deepCopy()
                "get_transport" -> json("""{"tempo":120.0}""")
                "get_groove" -> json("""{"ready":true}""")
                "get_selected_clips" -> JsonObject()
                "track_group" -> {
                    groupWrites += 1
                    assertEquals("before", arguments!!.get("groupPlacement").asString)
                    assertTrue(arguments.get("confirmMove").asBoolean)
                    assertEquals(
                        "track-drums",
                        arguments.getAsJsonObject("targetChild").get("expectedChannelId").asString,
                    )
                    json("""{"action":"track_group","movementSubmitted":true}""")
                }
                else -> error(method)
            }
        }
        val executor = SongWorkflowStepExecutor(caller, catalog, ledger)
        val result = executor.execute(
            executionRequest(blueprint, plan.stringValue("planDigest"), "song.group.step.1"),
        )

        assertEquals("awaiting_refresh", result.get("status").asString)
        assertTrue(result.get("refreshBarrierExecuted").asBoolean)
        assertEquals(1, result.get("completedActionCount").asInt)
        assertEquals(1, groupWrites)
        assertEquals(
            "bitwig_move_tracks_into_group",
            result.getAsJsonArray("actions")[0].asJsonObject.get("tool").asString,
        )
    }

    @Test
    fun `executes one top-level convergence barrier through the crash-safe ledger`() {
        val catalog = PluginCatalog.inMemory()
        val ledger = SongWorkflowRunLedger.inMemory()
        val project = hierarchyProject().apply {
            getAsJsonArray("tracks")[2].asJsonObject.addProperty("parentChannelId", "group-band")
        }
        val blueprint = hierarchyBlueprint().apply {
            getAsJsonArray("tracks")[1].asJsonObject.remove("parentKey")
        }
        val plan = SongWorkflowPlanner(catalog).evaluate(
            blueprint,
            SongWorkflowSnapshots(
                project,
                json("""{"tempo":120.0}"""),
                json("""{"ready":true}"""),
                JsonObject(),
            ),
            includeActions = true,
        )
        assertEquals(
            "bitwig_move_tracks_to_top_level",
            plan.getAsJsonArray("nextActions")[0].asJsonObject.get("tool").asString,
        )
        var topLevelWrites = 0
        val caller: (String, JsonObject?) -> JsonObject = { method, arguments ->
            when (method) {
                "get_project" -> project.deepCopy()
                "get_transport" -> json("""{"tempo":120.0}""")
                "get_groove" -> json("""{"ready":true}""")
                "get_selected_clips" -> JsonObject()
                "track_move_top_level" -> {
                    topLevelWrites += 1
                    assertEquals("after", arguments!!.get("topLevelPlacement").asString)
                    assertTrue(arguments.get("confirmMove").asBoolean)
                    assertEquals(
                        "group-band",
                        arguments.getAsJsonObject("targetTrack").get("expectedChannelId").asString,
                    )
                    json("""{"action":"track_move_top_level","movementSubmitted":true}""")
                }
                else -> error(method)
            }
        }
        val executor = SongWorkflowStepExecutor(caller, catalog, ledger)
        val result = executor.execute(
            executionRequest(blueprint, plan.stringValue("planDigest"), "song.top-level.step.1"),
        )

        assertEquals("awaiting_refresh", result.get("status").asString)
        assertTrue(result.get("refreshBarrierExecuted").asBoolean)
        assertEquals(1, result.get("completedActionCount").asInt)
        assertEquals(1, topLevelWrites)
        assertEquals(
            "bitwig_move_tracks_to_top_level",
            result.getAsJsonArray("actions")[0].asJsonObject.get("tool").asString,
        )
    }

    @Test
    fun `rejects changed plans and destructive prefixes before writing`() {
        val catalog = PluginCatalog.inMemory()
        val project = clipProject()
        val selected = selectedClip(notes = "[]")
        val blueprint = clipBlueprint()
        val plan = SongWorkflowPlanner(catalog).evaluate(
            blueprint,
            SongWorkflowSnapshots(
                project,
                json("""{"tempo":120.0}"""),
                json("""{"ready":true}"""),
                selected,
            ),
            includeActions = true,
        )
        assertEquals(
            "bitwig_write_selected_launcher_clip_notes",
            plan.getAsJsonArray("nextActions")[0].asJsonObject.get("tool").asString,
        )
        var writes = 0
        val caller: (String, JsonObject?) -> JsonObject = { method, _ ->
            when (method) {
                "get_project" -> project.deepCopy()
                "get_transport" -> json("""{"tempo":120.0}""")
                "get_groove" -> json("""{"ready":true}""")
                "get_selected_clips" -> selected.deepCopy()
                "launcher_clip_write_notes" -> {
                    writes += 1
                    JsonObject()
                }
                else -> error(method)
            }
        }
        val executor = SongWorkflowStepExecutor(caller, catalog, SongWorkflowRunLedger.inMemory())
        assertFailsWith<IllegalStateException> {
            executor.execute(executionRequest(blueprint, "0".repeat(64), "song.bad.digest"))
        }
        assertEquals(0, writes)

        assertFailsWith<IllegalArgumentException> {
            executor.execute(executionRequest(blueprint, plan.stringValue("planDigest"), "song.destructive"))
        }
        assertEquals(0, writes)

        val confirmed = executionRequest(blueprint, plan.stringValue("planDigest"), "song.destructive.confirmed").apply {
            addProperty("confirmDestructiveActions", true)
        }
        val result = executor.execute(confirmed)
        assertEquals(1, writes)
        assertEquals("awaiting_refresh", result.get("status").asString)
    }

    @Test
    fun `records uncertain bridge failures and never retries the same execution key`() {
        val catalog = PluginCatalog.inMemory()
        val ledger = SongWorkflowRunLedger.inMemory()
        val blueprint = json("""{"projectName":"Song","transport":{"tempoBpm":128.0}}""")
        val plan = SongWorkflowPlanner(catalog).evaluate(
            blueprint,
            SongWorkflowSnapshots(
                project(11),
                json("""{"tempo":120.0}"""),
                json("""{"ready":true}"""),
                JsonObject(),
            ),
            includeActions = true,
        )
        var attempts = 0
        val caller: (String, JsonObject?) -> JsonObject = { method, _ ->
            when (method) {
                "get_project" -> project(11)
                "get_transport" -> json("""{"tempo":120.0}""")
                "get_groove" -> json("""{"ready":true}""")
                "get_selected_clips" -> JsonObject()
                "transport_set_tempo" -> {
                    attempts += 1
                    throw BitwigBridgeException("connection lost after request")
                }
                else -> error(method)
            }
        }
        val request = executionRequest(blueprint, plan.stringValue("planDigest"), "song.uncertain")
        val executor = SongWorkflowStepExecutor(caller, catalog, ledger)

        val failed = executor.execute(request)
        assertEquals("failed_or_uncertain", failed.get("status").asString)
        assertTrue(failed.get("recoveryRequired").asBoolean)
        assertEquals(
            "failed_or_uncertain",
            failed.getAsJsonArray("actions")[0].asJsonObject.get("status").asString,
        )
        assertEquals(1, attempts)

        val replay = executor.execute(request)
        assertTrue(replay.get("replayed").asBoolean)
        assertTrue(replay.get("recoveryRequired").asBoolean)
        assertEquals(1, attempts)
    }

    private fun executionRequest(blueprint: JsonObject, digest: String, key: String) = JsonObject().apply {
        add("blueprint", blueprint.deepCopy())
        addProperty("executionKey", key)
        addProperty("expectedPlanDigest", digest)
        addProperty("confirmExecute", true)
    }

    private fun project(revision: Int): JsonObject = json("""
        {
          "ready":true,
          "scenesReady":true,
          "projectName":"Song",
          "projectObservationRevision":$revision,
          "projectChangeRevision":$revision,
          "trackScrollPosition":0,
          "sceneScrollPosition":0,
          "trackCapacity":64,
          "sceneCapacity":128,
          "totalTrackCount":0,
          "totalSceneCount":0,
          "tracksBeforeWindow":false,
          "tracksAfterWindow":false,
          "scenesBeforeWindow":false,
          "scenesAfterWindow":false,
          "tracksTruncated":false,
          "scenesTruncated":false,
          "tracks":[],
          "scenes":[]
        }
    """)

    private fun clipProject(): JsonObject = json("""
        {
          "ready":true,
          "scenesReady":true,
          "projectName":"Song",
          "projectObservationRevision":9,
          "projectChangeRevision":9,
          "trackScrollPosition":0,
          "sceneScrollPosition":0,
          "trackCapacity":64,
          "sceneCapacity":128,
          "totalTrackCount":1,
          "totalSceneCount":1,
          "tracksBeforeWindow":false,
          "tracksAfterWindow":false,
          "scenesBeforeWindow":false,
          "scenesAfterWindow":false,
          "tracksTruncated":false,
          "scenesTruncated":false,
          "tracks":[{
            "observedBankIndex":0,
            "position":0,
            "channelId":"track-1",
            "name":"Synth",
            "trackType":"instrument",
            "isGroup":false,
            "parentChannelId":null,
            "devices":[],
            "sends":[],
            "launcherPatterns":[{"sceneIndex":0,"name":"Verse"}]
          }],
          "scenes":[{"observedBankIndex":0,"name":"Verse"}]
        }
    """)

    private fun hierarchyBlueprint(): JsonObject = json("""
        {
          "projectName":"Song",
          "tracks":[
            {"key":"band","name":"Band","type":"group","expectedChannelId":"group-band"},
            {
              "key":"synth",
              "name":"Synth",
              "type":"instrument",
              "expectedChannelId":"track-synth",
              "parentKey":"band"
            },
            {
              "key":"drums",
              "name":"Drums",
              "type":"instrument",
              "expectedChannelId":"track-drums",
              "parentKey":"band"
            }
          ]
        }
    """)

    private fun hierarchyProject(): JsonObject = json("""
        {
          "ready":true,
          "scenesReady":true,
          "projectName":"Song",
          "projectObservationRevision":13,
          "projectChangeRevision":13,
          "trackScrollPosition":0,
          "sceneScrollPosition":0,
          "trackCapacity":64,
          "sceneCapacity":128,
          "totalTrackCount":3,
          "totalSceneCount":0,
          "tracksBeforeWindow":false,
          "tracksAfterWindow":false,
          "scenesBeforeWindow":false,
          "scenesAfterWindow":false,
          "tracksTruncated":false,
          "scenesTruncated":false,
          "tracks":[
            {
              "observedBankIndex":0,
              "channelId":"group-band",
              "name":"Band",
              "trackType":"group",
              "isGroup":true,
              "parentChannelId":null,
              "devices":[],"sends":[],"launcherPatterns":[]
            },
            {
              "observedBankIndex":1,
              "channelId":"track-drums",
              "name":"Drums",
              "trackType":"instrument",
              "isGroup":false,
              "parentChannelId":"group-band",
              "devices":[],"sends":[],"launcherPatterns":[]
            },
            {
              "observedBankIndex":2,
              "channelId":"track-synth",
              "name":"Old Synth",
              "trackType":"instrument",
              "isGroup":false,
              "parentChannelId":null,
              "devices":[],"sends":[],"launcherPatterns":[]
            }
          ],
          "scenes":[],
          "master":{"ready":false}
        }
    """)

    private fun clipBlueprint(): JsonObject = json("""
        {
          "projectName":"Song",
          "scenes":[{"key":"verse","name":"Verse"}],
          "tracks":[{
            "key":"synth",
            "name":"Synth",
            "type":"instrument",
            "expectedChannelId":"track-1",
            "clips":[{
              "sceneKey":"verse",
              "name":"Verse",
              "lengthBeats":4,
              "notes":[[0,60,1,100,0]]
            }]
          }]
        }
    """)

    private fun selectedClip(notes: String): JsonObject = json("""
        {
          "launcherExists":true,
          "launcherTrackIndex":0,
          "launcherSceneIndex":0,
          "launcherTrack":{
            "exists":true,
            "channelId":"track-1",
            "name":"Synth",
            "position":0,
            "trackType":"instrument",
            "canHoldNoteData":true
          },
          "launcherProperties":{
            "name":"Verse",
            "shuffleEnabled":false,
            "accentNormalized":0.0,
            "playStartBeats":0.0,
            "playStopBeats":4.0,
            "loopEnabled":true,
            "loopStartBeats":0.0,
            "loopLengthBeats":4.0,
            "launchQuantization":"default",
            "useLoopStartAsQuantizationReference":false,
            "launchLegato":false,
            "launchMode":"default",
            "colorRed":0.1,
            "colorGreen":0.2,
            "colorBlue":0.3,
            "noteGridStepSizeBeats":0.25,
            "observedNoteCount":0,
            "notesTruncated":false,
            "noteGridWindowMayExcludeNotes":false,
            "notes":$notes
          }
        }
    """)

    private fun json(source: String): JsonObject = JsonParser.parseString(source).asJsonObject
}
