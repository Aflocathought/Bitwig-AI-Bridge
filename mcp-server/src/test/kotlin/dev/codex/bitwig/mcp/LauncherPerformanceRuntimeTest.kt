package dev.codex.bitwig.mcp

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class LauncherPerformanceRuntimeTest {
    @Test
    fun `plans every guarded performance action with stable target identity digest`() {
        val cue = cue(
            """
            [
              {"type":"launch_scene","sceneIndex":1,"expectedSceneName":"Drop","quantization":"1/4","launchMode":"synced"},
              {"type":"launch_clip","trackIndex":0,"expectedChannelId":"track-bass","sceneIndex":1,"expectedClipName":"Drop Bass","quantization":"1/4"},
              {"type":"launch_last_track_clip","trackIndex":1,"expectedChannelId":"track-drums","launchMode":"continue_or_synced"},
              {"type":"release_scene_launch","sceneIndex":1,"expectedSceneName":"Drop","alternativeSettings":true},
              {"type":"release_clip_launch","trackIndex":0,"expectedChannelId":"track-bass","sceneIndex":1,"expectedClipName":"Drop Bass"},
              {"type":"stop_track_launcher","trackIndex":1,"expectedChannelId":"track-drums","alternativeSettings":true},
              {"type":"stop_launcher"},
              {"type":"return_track_to_arrangement","trackIndex":0,"expectedChannelId":"track-bass"},
              {"type":"return_all_to_arrangement"}
            ]
            """.trimIndent(),
        )
        val project = project()
        val plan = LauncherPerformancePlanner().evaluate(cue, project, json("""{"playing":true}"""), 2)

        assertEquals("Performance Test", plan.get("cueName").asString)
        assertEquals(9, plan.get("actionCount").asInt)
        assertEquals(3, plan.get("launchActionCount").asInt)
        assertEquals(64, plan.get("planDigest").asString.length)
        assertEquals(64, plan.get("targetSnapshotDigest").asString.length)
        assertTrue(plan.get("sequentialBridgeCalls").asBoolean)
        assertFalse(plan.get("atomicTimingGuaranteed").asBoolean)
        assertFalse(plan.get("transactionalRollbackSupported").asBoolean)
        assertTrue(plan.get("projectRevisionsInformationalOnly").asBoolean)
        assertEquals(2, plan.get("snapshotCaptureAttempts").asInt)
        assertEquals(
            listOf(
                "bitwig_launch_scene", "bitwig_launch_clip", "bitwig_launch_last_track_clip",
                "bitwig_release_scene_launch", "bitwig_release_clip_launch",
                "bitwig_stop_track_launcher", "bitwig_stop_launcher",
                "bitwig_return_track_to_arrangement", "bitwig_return_all_to_arrangement",
            ),
            plan.getAsJsonArray("actions").map { it.asJsonObject.get("tool").asString },
        )
        val clipArguments = plan.getAsJsonArray("actions")[1].asJsonObject.getAsJsonObject("arguments")
        assertEquals("Drop Bass", clipArguments.get("expectedClipName").asString)
        assertEquals("1/4", clipArguments.get("quantization").asString)
        assertTrue(plan.getAsJsonArray("warnings").size() >= 3)

        val revisionOnlyChange = project.deepCopy().apply {
            addProperty("projectObservationRevision", 999)
            addProperty("projectChangeRevision", 888)
            getAsJsonArray("tracks")[0].asJsonObject.getAsJsonArray("launcherPatterns")[0]
                .asJsonObject.addProperty("playing", true)
        }
        val sameTargets = LauncherPerformancePlanner().evaluate(
            cue,
            revisionOnlyChange,
            json("""{"playing":true,"positionBeats":128}"""),
        )
        assertEquals(plan.get("planDigest").asString, sameTargets.get("planDigest").asString)

        val renamedClip = project.deepCopy().apply {
            getAsJsonArray("tracks")[0].asJsonObject.getAsJsonArray("launcherPatterns")[0]
                .asJsonObject.addProperty("name", "Other Bass")
        }
        assertFailsWith<IllegalStateException> {
            LauncherPerformancePlanner().evaluate(cue, renamedClip, json("""{"playing":true}"""))
        }
        val changedCue = cue.deepCopy().apply { addProperty("cueName", "Other Cue") }
        val changedPlan = LauncherPerformancePlanner().evaluate(changedCue, project, json("""{"playing":true}"""))
        assertNotEquals(plan.get("planDigest").asString, changedPlan.get("planDigest").asString)
    }

    @Test
    fun `rejects stale targets ambiguous options and unsupported cue fields`() {
        val project = project()
        assertFailsWith<IllegalStateException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"stop_launcher"}]""").apply { addProperty("projectName", "Other") },
                project,
                json("{}"),
            )
        }
        assertFailsWith<IllegalStateException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"stop_track_launcher","trackIndex":0,"expectedChannelId":"old-bass"}]"""),
                project,
                json("{}"),
            )
        }
        assertFailsWith<IllegalStateException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"launch_scene","sceneIndex":1,"expectedSceneName":"Old Drop"}]"""),
                project,
                json("{}"),
            )
        }
        assertFailsWith<IllegalStateException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"launch_clip","trackIndex":0,"expectedChannelId":"track-bass","sceneIndex":1,"expectedClipName":"Old Bass"}]"""),
                project,
                json("{}"),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"launch_scene","sceneIndex":1,"expectedSceneName":"Drop","alternativeSettings":true,"quantization":"1/4"}]"""),
                project,
                json("{}"),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"launch_last_track_clip","trackIndex":1,"expectedChannelId":"track-drums","alternativeSettings":true}]"""),
                project,
                json("{}"),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"stop_launcher","force":true}]"""),
                project,
                json("{}"),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            LauncherPerformancePlanner().evaluate(cue("[]"), project, json("{}"))
        }
    }

    @Test
    fun `plans guarded Transport recording start transition and stop cues`() {
        val startCue = cue(
            """[
              {"type":"transport_set_position","positionBeats":0.0},
              {"type":"transport_record","confirmRecord":true},
              {"type":"launch_scene","sceneIndex":1,"expectedSceneName":"Drop","quantization":"1"}
            ]""",
        ).apply {
            addProperty("expectedTransportPlaying", false)
            addProperty("expectedTransportRecording", false)
            addProperty("expectedTransportPositionBeats", 8.0)
        }
        val start = LauncherPerformancePlanner().evaluate(
            startCue,
            project(),
            json("""{"playing":false,"recording":false,"positionBeats":8.0}"""),
        )
        assertEquals(1, start.get("destructiveActionCount").asInt)
        assertTrue(start.get("requiresDestructiveConfirmation").asBoolean)
        assertEquals(
            listOf("bitwig_transport_set_position", "bitwig_transport_record", "bitwig_launch_scene"),
            start.getAsJsonArray("actions").map { it.asJsonObject.get("tool").asString },
        )
        assertFalse(start.getAsJsonArray("actions")[0].asJsonObject.get("destructive").asBoolean)
        assertTrue(start.getAsJsonArray("actions")[1].asJsonObject.get("destructive").asBoolean)
        assertTrue(
            start.getAsJsonArray("actions")[1].asJsonObject.getAsJsonObject("arguments")
                .get("confirmRecord").asBoolean,
        )
        assertFalse(start.getAsJsonObject("transportGuard").get("expectedPlaying").asBoolean)
        assertEquals(8.0, start.getAsJsonObject("transportGuard").get("expectedPositionBeats").asDouble)
        assertEquals(
            0.0,
            start.getAsJsonArray("actions")[0].asJsonObject.getAsJsonObject("arguments")
                .get("positionBeats").asDouble,
        )
        val startWarnings = start.getAsJsonArray("warnings").map { it.asString }
        assertTrue(startWarnings.any { it.contains("sequential calls") })
        assertFalse(startWarnings.any { it.contains("not currently playing") })

        val transitionCue = cue(
            """[{"type":"launch_scene","sceneIndex":1,"expectedSceneName":"Drop"}]""",
        ).apply {
            addProperty("expectedTransportPlaying", true)
            addProperty("expectedTransportRecording", true)
        }
        val transition = LauncherPerformancePlanner().evaluate(
            transitionCue,
            project(),
            json("""{"playing":true,"recording":true,"positionBeats":64.0}"""),
        )
        assertEquals(0, transition.get("destructiveActionCount").asInt)
        assertFalse(transition.get("requiresDestructiveConfirmation").asBoolean)

        val stopCue = cue("""[{"type":"transport_stop"}]""").apply {
            addProperty("expectedTransportPlaying", true)
            addProperty("expectedTransportRecording", true)
        }
        val stop = LauncherPerformancePlanner().evaluate(
            stopCue,
            project(),
            json("""{"playing":true,"recording":true}"""),
        )
        assertEquals("bitwig_transport_stop", stop.getAsJsonArray("actions")[0].asJsonObject.get("tool").asString)
        assertEquals("transport", stop.getAsJsonArray("targetSnapshot")[0].asJsonObject.get("targetType").asString)
    }

    @Test
    fun `plans guarded real time Master Recording start and finalization cues`() {
        val startCue = cue(
            """[
              {"type":"transport_set_position","positionBeats":0.0},
              {"type":"master_recording_start","confirmStart":true},
              {"type":"transport_play"},
              {"type":"launch_scene","sceneIndex":1,"expectedSceneName":"Drop","quantization":"1"}
            ]""",
        ).apply {
            addProperty("expectedTransportPlaying", false)
            addProperty("expectedTransportRecording", false)
            addProperty("expectedTransportPositionBeats", 8.0)
            addProperty("expectedMasterRecordingActive", false)
        }
        val start = LauncherPerformancePlanner().evaluate(
            startCue,
            project(),
            json("""{"playing":false,"recording":false,"positionBeats":8.0}"""),
        )
        assertEquals(
            listOf(
                "bitwig_transport_set_position", "bitwig_start_master_recording",
                "bitwig_transport_play", "bitwig_launch_scene",
            ),
            start.getAsJsonArray("actions").map { it.asJsonObject.get("tool").asString },
        )
        assertEquals(0, start.get("destructiveActionCount").asInt)
        assertFalse(start.getAsJsonArray("actions")[1].asJsonObject.get("idempotent").asBoolean)
        val startArguments = start.getAsJsonArray("actions")[1].asJsonObject.getAsJsonObject("arguments")
        assertEquals("Song", startArguments.get("expectedProjectName").asString)
        assertFalse(startArguments.get("expectedActive").asBoolean)
        assertTrue(startArguments.get("confirmStart").asBoolean)
        assertFalse(start.getAsJsonObject("masterRecordingGuard").get("expectedActive").asBoolean)

        val activeProject = project().apply {
            getAsJsonObject("masterRecording").apply {
                addProperty("active", true)
                addProperty("durationMilliseconds", 5_000)
            }
        }
        val stopCue = cue(
            """[
              {"type":"transport_stop"},
              {"type":"master_recording_stop","expectedMinimumDurationMilliseconds":4000,"confirmStop":true}
            ]""",
        ).apply {
            addProperty("expectedTransportPlaying", true)
            addProperty("expectedTransportRecording", false)
            addProperty("expectedMasterRecordingActive", true)
        }
        val stop = LauncherPerformancePlanner().evaluate(
            stopCue,
            activeProject,
            json("""{"playing":true,"recording":false}"""),
        )
        assertEquals(
            listOf("bitwig_transport_stop", "bitwig_stop_master_recording"),
            stop.getAsJsonArray("actions").map { it.asJsonObject.get("tool").asString },
        )
        val stopArguments = stop.getAsJsonArray("actions")[1].asJsonObject.getAsJsonObject("arguments")
        assertTrue(stopArguments.get("expectedActive").asBoolean)
        assertEquals(4_000, stopArguments.get("expectedMinimumDurationMilliseconds").asInt)
        assertTrue(stopArguments.get("confirmStop").asBoolean)
        val laterDuration = activeProject.deepCopy().apply {
            getAsJsonObject("masterRecording").addProperty("durationMilliseconds", 6_000)
        }
        val laterPlan = LauncherPerformancePlanner().evaluate(
            stopCue,
            laterDuration,
            json("""{"playing":true,"recording":false}"""),
        )
        assertEquals(stop.get("planDigest").asString, laterPlan.get("planDigest").asString)
    }

    @Test
    fun `rejects unsafe Master Recording cue lifecycles`() {
        val inactive = project()
        assertFailsWith<IllegalArgumentException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"master_recording_start","confirmStart":true}]"""),
                inactive,
                json("{}"),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[
                  {"type":"transport_play"},
                  {"type":"master_recording_start","confirmStart":true}
                ]""").apply {
                    addProperty("expectedTransportPlaying", false)
                    addProperty("expectedTransportRecording", false)
                    addProperty("expectedMasterRecordingActive", false)
                },
                inactive,
                json("""{"playing":false,"recording":false}"""),
            )
        }
        val active = project().apply {
            getAsJsonObject("masterRecording").apply {
                addProperty("active", true)
                addProperty("durationMilliseconds", 1_000)
            }
        }
        assertFailsWith<IllegalStateException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{
                  "type":"master_recording_stop","expectedMinimumDurationMilliseconds":2000,"confirmStop":true
                }]""").apply { addProperty("expectedMasterRecordingActive", true) },
                active,
                json("{}"),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[
                  {"type":"master_recording_stop","expectedMinimumDurationMilliseconds":0,"confirmStop":true},
                  {"type":"stop_launcher"}
                ]""").apply { addProperty("expectedMasterRecordingActive", true) },
                active,
                json("{}"),
            )
        }
    }

    @Test
    fun `rejects unsafe or contradictory performance Transport actions`() {
        val project = project()
        assertFailsWith<IllegalArgumentException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"transport_record","confirmRecord":true}]"""),
                project,
                json("""{"playing":false,"recording":false}"""),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"transport_record","confirmRecord":false}]""").apply {
                    addProperty("expectedTransportPlaying", false)
                    addProperty("expectedTransportRecording", false)
                },
                project,
                json("""{"playing":false,"recording":false}"""),
            )
        }
        assertFailsWith<IllegalStateException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"transport_stop"}]""").apply {
                    addProperty("expectedTransportPlaying", false)
                    addProperty("expectedTransportRecording", false)
                },
                project,
                json("""{"playing":false,"recording":false}"""),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[
                  {"type":"launch_scene","sceneIndex":1,"expectedSceneName":"Drop"},
                  {"type":"transport_record","confirmRecord":true}
                ]""").apply {
                    addProperty("expectedTransportPlaying", false)
                    addProperty("expectedTransportRecording", false)
                },
                project,
                json("""{"playing":false,"recording":false}"""),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[
                  {"type":"transport_record","confirmRecord":true},
                  {"type":"transport_stop"}
                ]""").apply {
                    addProperty("expectedTransportPlaying", false)
                    addProperty("expectedTransportRecording", false)
                },
                project,
                json("""{"playing":false,"recording":false}"""),
            )
        }
        assertFailsWith<IllegalStateException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"transport_play"}]""").apply {
                    addProperty("expectedTransportPlaying", true)
                    addProperty("expectedTransportRecording", false)
                },
                project,
                json("""{"playing":true,"recording":false}"""),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"transport_set_position","positionBeats":0.0}]""").apply {
                    addProperty("expectedTransportPlaying", false)
                    addProperty("expectedTransportRecording", false)
                },
                project,
                json("""{"playing":false,"recording":false,"positionBeats":8.0}"""),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[
                  {"type":"transport_play"},
                  {"type":"transport_set_position","positionBeats":0.0}
                ]""").apply {
                    addProperty("expectedTransportPlaying", false)
                    addProperty("expectedTransportRecording", false)
                    addProperty("expectedTransportPositionBeats", 8.0)
                },
                project,
                json("""{"playing":false,"recording":false,"positionBeats":8.0}"""),
            )
        }
        assertFailsWith<IllegalStateException> {
            LauncherPerformancePlanner().evaluate(
                cue("""[{"type":"transport_set_position","positionBeats":0.0}]""").apply {
                    addProperty("expectedTransportPlaying", false)
                    addProperty("expectedTransportRecording", false)
                    addProperty("expectedTransportPositionBeats", 4.0)
                },
                project,
                json("""{"playing":false,"recording":false,"positionBeats":8.0}"""),
            )
        }
    }

    @Test
    fun `capture retries structural changes but ignores revision and playback feedback churn`() {
        val stable = project()
        val changed = stable.deepCopy().apply {
            getAsJsonArray("scenes")[0].asJsonObject.addProperty("name", "Renamed Drop")
        }
        var projectCalls = 0
        val captured = captureLauncherPerformanceSnapshot(callBridge = { method, _ ->
            when (method) {
                "get_transport" -> json("""{"playing":true,"positionBeats":$projectCalls}""")
                "get_project" -> when (projectCalls++) {
                    0 -> stable.deepCopy()
                    1 -> changed.deepCopy()
                    2 -> changed.deepCopy().apply { addProperty("projectObservationRevision", 100) }
                    else -> changed.deepCopy().apply {
                        addProperty("projectObservationRevision", 101)
                        getAsJsonArray("tracks")[0].asJsonObject.getAsJsonArray("launcherPatterns")[0]
                            .asJsonObject.addProperty("playing", true)
                    }
                }
                else -> error("Unexpected method $method")
            }
        })
        assertEquals(2, captured.captureAttempts)
        assertEquals("Renamed Drop", captured.project.getAsJsonArray("scenes")[0].asJsonObject.get("name").asString)
        assertEquals(64, captured.projectIdentityDigest.length)
    }

    @Test
    fun `executes a cue in order and never replays an execution key`() {
        val cue = cue(
            """
            [
              {"type":"launch_clip","trackIndex":0,"expectedChannelId":"track-bass","sceneIndex":1,"expectedClipName":"Drop Bass","quantization":"1/4"},
              {"type":"stop_track_launcher","trackIndex":1,"expectedChannelId":"track-drums"},
              {"type":"return_all_to_arrangement"}
            ]
            """.trimIndent(),
        )
        val project = project()
        val plan = LauncherPerformancePlanner().evaluate(cue, project, json("""{"playing":true}"""))
        val calls = mutableListOf<String>()
        val ledger = SongWorkflowRunLedger.inMemory()
        val executor = LauncherPerformanceCueExecutor({ method, params ->
            calls += method
            when (method) {
                "get_project" -> project.deepCopy()
                "get_transport" -> json("""{"playing":true}""")
                "launcher_launch_clip" -> {
                    assertEquals("Drop Bass", params!!.get("expectedClipName").asString)
                    json("""{"action":"launcher_launch_clip"}""")
                }
                "launcher_stop_track" -> json("""{"action":"launcher_stop_track"}""")
                "launcher_return_all_to_arrangement" -> json("""{"action":"launcher_return_all_to_arrangement"}""")
                else -> error("Unexpected method $method")
            }
        }, ledger)
        val input = json(
            """
            {
              "cue":${cue},
              "executionKey":"performance-drop-001",
              "expectedPlanDigest":"${plan.get("planDigest").asString}",
              "confirmExecute":true
            }
            """.trimIndent(),
        )
        val result = executor.execute(input)
        assertEquals("completed_awaiting_feedback", result.get("status").asString)
        assertEquals(3, result.get("completedActionCount").asInt)
        assertFalse(result.get("atomicTimingGuaranteed").asBoolean)
        assertFalse(result.get("replayed").asBoolean)
        assertEquals(
            listOf("bitwig_launch_clip", "bitwig_stop_track_launcher", "bitwig_return_all_to_arrangement"),
            result.getAsJsonArray("actions").map { it.asJsonObject.get("tool").asString },
        )
        val actionCallsBeforeReplay = calls.count { it.startsWith("launcher_") }
        val replay = executor.execute(input)
        assertTrue(replay.get("replayed").asBoolean)
        assertTrue(replay.get("noActionsReexecuted").asBoolean)
        assertEquals(actionCallsBeforeReplay, calls.count { it.startsWith("launcher_") })
        assertEquals(1, ledger.list().size)
        assertEquals("launcher_performance_cue", ledger.list().single().get("runType").asString)
    }

    @Test
    fun `executes and persists guarded Master Recording start`() {
        val cue = cue("""[{"type":"master_recording_start","confirmStart":true}]""").apply {
            addProperty("expectedMasterRecordingActive", false)
        }
        val project = project()
        val plan = LauncherPerformancePlanner().evaluate(cue, project, json("{}"))
        val actionCalls = mutableListOf<String>()
        val ledger = SongWorkflowRunLedger.inMemory()
        val executor = LauncherPerformanceCueExecutor({ method, params ->
            when (method) {
                "get_project" -> project.deepCopy()
                "get_transport" -> json("{}")
                "master_recording_start" -> {
                    actionCalls += method
                    assertEquals("Song", params!!.get("expectedProjectName").asString)
                    assertFalse(params.get("expectedActive").asBoolean)
                    assertTrue(params.get("confirmStart").asBoolean)
                    json("""{"requestedActive":true}""")
                }
                else -> error("Unexpected method $method")
            }
        }, ledger)
        val result = executor.execute(json("""
            {
              "cue":$cue,
              "executionKey":"master-capture-start-001",
              "expectedPlanDigest":"${plan.get("planDigest").asString}",
              "confirmExecute":true
            }
        """))
        assertEquals(listOf("master_recording_start"), actionCalls)
        assertEquals("completed_awaiting_feedback", result.get("status").asString)
        assertEquals(0, result.get("destructiveActionCount").asInt)
        assertFalse(result.getAsJsonArray("actions")[0].asJsonObject.get("idempotent").asBoolean)
    }

    @Test
    fun `requires destructive confirmation and persists guarded Transport recording actions`() {
        val cue = cue(
            """[
              {"type":"transport_set_position","positionBeats":0.0},
              {"type":"transport_record","confirmRecord":true},
              {"type":"launch_scene","sceneIndex":1,"expectedSceneName":"Drop"}
            ]""",
        ).apply {
            addProperty("expectedTransportPlaying", false)
            addProperty("expectedTransportRecording", false)
            addProperty("expectedTransportPositionBeats", 8.0)
        }
        val project = project()
        val transport = json("""{"playing":false,"recording":false,"positionBeats":8.0}""")
        val plan = LauncherPerformancePlanner().evaluate(cue, project, transport)
        val actionCalls = mutableListOf<String>()
        val ledger = SongWorkflowRunLedger.inMemory()
        val executor = LauncherPerformanceCueExecutor({ method, params ->
            when (method) {
                "get_project" -> project.deepCopy()
                "get_transport" -> transport.deepCopy()
                "transport_set_position" -> {
                    actionCalls += method
                    assertEquals(0.0, params!!.get("positionBeats").asDouble)
                    json("""{"positionBeats":0.0}""")
                }
                "transport_record" -> {
                    actionCalls += method
                    assertTrue(params!!.get("confirmRecord").asBoolean)
                    json("""{"recordingRequested":true}""")
                }
                "launcher_launch_scene" -> {
                    actionCalls += method
                    json("""{"action":"launcher_launch_scene"}""")
                }
                else -> error("Unexpected method $method")
            }
        }, ledger)
        val baseInput = json("""
            {
              "cue":$cue,
              "executionKey":"capture-start-001",
              "expectedPlanDigest":"${plan.get("planDigest").asString}",
              "confirmExecute":true
            }
        """)
        assertFailsWith<IllegalArgumentException> { executor.execute(baseInput) }
        assertTrue(actionCalls.isEmpty())
        assertTrue(ledger.list().isEmpty())

        val confirmed = baseInput.deepCopy().apply { addProperty("confirmDestructiveActions", true) }
        val result = executor.execute(confirmed)
        assertEquals(
            listOf("transport_set_position", "transport_record", "launcher_launch_scene"),
            actionCalls,
        )
        assertEquals(1, result.get("destructiveActionCount").asInt)
        assertFalse(result.getAsJsonArray("actions")[0].asJsonObject.get("destructive").asBoolean)
        assertTrue(result.getAsJsonArray("actions")[1].asJsonObject.get("destructive").asBoolean)
        assertFalse(result.getAsJsonArray("actions")[2].asJsonObject.get("destructive").asBoolean)
    }

    @Test
    fun `persists an uncertain action and stops later cue actions`() {
        val cue = cue(
            """
            [
              {"type":"launch_scene","sceneIndex":1,"expectedSceneName":"Drop"},
              {"type":"stop_track_launcher","trackIndex":1,"expectedChannelId":"track-drums"},
              {"type":"return_all_to_arrangement"}
            ]
            """.trimIndent(),
        )
        val project = project()
        val plan = LauncherPerformancePlanner().evaluate(cue, project, json("""{"playing":true}"""))
        val actionCalls = mutableListOf<String>()
        val ledger = SongWorkflowRunLedger.inMemory()
        val executor = LauncherPerformanceCueExecutor({ method, _ ->
            when (method) {
                "get_project" -> project.deepCopy()
                "get_transport" -> json("""{"playing":true}""")
                "launcher_launch_scene" -> json("""{"ok":true}""").also { actionCalls += method }
                "launcher_stop_track" -> {
                    actionCalls += method
                    throw IllegalStateException("connection lost")
                }
                "launcher_return_all_to_arrangement" -> error("must not execute")
                else -> error("Unexpected method $method")
            }
        }, ledger)
        val input = json(
            """{"cue":$cue,"executionKey":"uncertain-001","expectedPlanDigest":"${plan.get("planDigest").asString}","confirmExecute":true}""",
        )
        val result = executor.execute(input)
        assertEquals("failed_or_uncertain", result.get("status").asString)
        assertEquals(1, result.get("completedActionCount").asInt)
        assertTrue(result.get("recoveryRequired").asBoolean)
        assertEquals(listOf("launcher_launch_scene", "launcher_stop_track"), actionCalls)
        assertEquals("failed_or_uncertain", result.getAsJsonArray("actions")[1].asJsonObject.get("status").asString)

        val replay = executor.execute(input)
        assertTrue(replay.get("replayed").asBoolean)
        assertEquals(listOf("launcher_launch_scene", "launcher_stop_track"), actionCalls)
    }

    private fun cue(actions: String): JsonObject = json(
        """{"projectName":"Song","cueName":"Performance Test","actions":$actions}""",
    )

    private fun project(): JsonObject = json(
        """
        {
          "projectName":"Song",
          "projectObservationRevision":10,
          "projectChangeRevision":5,
          "trackScrollPosition":0,
          "sceneScrollPosition":0,
          "totalTrackCount":2,
          "totalSceneCount":2,
          "tracksReady":true,
          "scenesReady":true,
          "tracksBeforeWindow":false,
          "tracksAfterWindow":false,
          "scenesBeforeWindow":false,
          "scenesAfterWindow":false,
          "masterRecording":{"ready":true,"active":false,"durationMilliseconds":0},
          "tracks":[
            {
              "observedBankIndex":0,
              "index":0,
              "channelId":"track-bass",
              "name":"Bass",
              "parentChannelId":null,
              "launcherPatterns":[
                {"sceneIndex":1,"name":"Drop Bass","playing":false,"playbackQueued":false}
              ]
            },
            {
              "observedBankIndex":1,
              "index":1,
              "channelId":"track-drums",
              "name":"Drums",
              "parentChannelId":null,
              "launcherPatterns":[
                {"sceneIndex":1,"name":"Drop Drums","playing":false,"playbackQueued":false}
              ]
            }
          ],
          "scenes":[
            {"observedBankIndex":1,"index":1,"position":1,"name":"Drop"}
          ]
        }
        """.trimIndent(),
    )

    private fun json(value: String): JsonObject = JsonParser.parseString(value).asJsonObject
}
