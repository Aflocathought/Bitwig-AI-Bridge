package dev.codex.bitwig.mcp

import com.google.gson.JsonObject
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SongWorkflowPlannerTest {
    @Test
    fun `verifies a satisfied guarded song blueprint`() {
        val result = planner().evaluate(blueprint(), snapshots(), includeActions = false)

        assertEquals("verify", result.get("mode").asString)
        assertTrue(result.get("projectMatched").asBoolean)
        assertTrue(result.get("completeTrackInventory").asBoolean)
        assertTrue(result.get("completeSceneInventory").asBoolean)
        assertTrue(result.get("complete").asBoolean)
        assertEquals(0, result.getAsJsonObject("summary").get("plannedActionCount").asInt)
        assertEquals(0, result.getAsJsonArray("nextActions").size())
    }

    @Test
    fun `orders configuration before structure and exposes refresh barriers`() {
        val changed = blueprint().apply {
            getAsJsonObject("transport").addProperty("tempoBpm", 128.0)
            getAsJsonArray("scenes")[0].asJsonObject.addProperty("name", "Chorus")
            getAsJsonArray("tracks")[0].asJsonObject.apply {
                addProperty("name", "Lead")
                remove("clips")
            }
        }
        val result = planner().evaluate(changed, snapshots(), includeActions = true)

        assertEquals(listOf("bitwig_transport_set_tempo"), result.actionTools("nextActions"))
        assertTrue(result.phaseActionTools("structure").contains("bitwig_rename_scene"))
        assertTrue(result.phaseActionTools("structure").contains("bitwig_rename_track"))

        val addScene = blueprint().apply {
            getAsJsonArray("scenes").add(json("""{"key":"chorus","name":"Chorus"}"""))
            getAsJsonArray("tracks")[0].asJsonObject.remove("clips")
        }
        val barrierResult = planner().evaluate(addScene, snapshots(), includeActions = true)
        val action = barrierResult.getAsJsonArray("nextActions")[0].asJsonObject
        assertEquals("bitwig_create_scenes", action.get("tool").asString)
        assertTrue(action.get("requiresRefreshBarrier").asBoolean)
        assertEquals(1, action.getAsJsonObject("arguments").get("count").asInt)
    }

    @Test
    fun `converges guarded Scene track and Master colors`() {
        val desired = blueprint().apply {
            getAsJsonArray("scenes")[0].asJsonObject.apply {
                addProperty("colorRed", 0.1)
                addProperty("colorGreen", 0.2)
                addProperty("colorBlue", 0.3)
            }
            getAsJsonArray("tracks")[0].asJsonObject.apply {
                addProperty("colorRed", 0.4)
                addProperty("colorGreen", 0.5)
                addProperty("colorBlue", 0.6)
            }
            getAsJsonObject("master").apply {
                addProperty("colorRed", 0.7)
                addProperty("colorGreen", 0.8)
                addProperty("colorBlue", 0.9)
            }
        }
        val result = planner().evaluate(desired, snapshots(), includeActions = true)
        assertTrue(result.phaseActionTools("structure").containsAll(listOf(
            "bitwig_set_scene_color", "bitwig_set_track_color",
        )))
        assertTrue(result.phaseActionTools("mixer").contains("bitwig_set_master_color"))
        val sceneArgs = result.phaseActions("structure").single {
            it.get("tool").asString == "bitwig_set_scene_color"
        }.getAsJsonObject("arguments")
        assertEquals("Verse", sceneArgs.get("expectedName").asString)
        assertEquals(0.1, sceneArgs.get("red").asDouble)
        val trackArgs = result.phaseActions("structure").single {
            it.get("tool").asString == "bitwig_set_track_color"
        }.getAsJsonObject("arguments")
        assertEquals("track-1", trackArgs.get("expectedChannelId").asString)
        val masterArgs = result.phaseActions("mixer").single {
            it.get("tool").asString == "bitwig_set_master_color"
        }.getAsJsonObject("arguments")
        assertEquals("master-1", masterArgs.get("expectedChannelId").asString)
        assertEquals(0.9, masterArgs.get("blue").asDouble)

        val matchingProject = projectSnapshot().apply {
            getAsJsonArray("scenes")[0].asJsonObject.apply {
                addProperty("colorRed", 0.1)
                addProperty("colorGreen", 0.2)
                addProperty("colorBlue", 0.3)
            }
            getAsJsonArray("tracks")[0].asJsonObject.apply {
                addProperty("colorRed", 0.4)
                addProperty("colorGreen", 0.5)
                addProperty("colorBlue", 0.6)
            }
            getAsJsonObject("master").apply {
                addProperty("colorRed", 0.7)
                addProperty("colorGreen", 0.8)
                addProperty("colorBlue", 0.9)
            }
        }
        val matched = planner().evaluate(
            desired,
            snapshots(project = matchingProject),
            includeActions = true,
        )
        assertFalse(matched.phaseActionTools("structure").any { it.endsWith("_color") })
        assertFalse(matched.phaseActionTools("mixer").contains("bitwig_set_master_color"))
    }

    @Test
    fun `defers Scene color until a guarded rename refresh and rejects malformed colors`() {
        val rename = blueprint().apply {
            getAsJsonArray("scenes")[0].asJsonObject.apply {
                addProperty("name", "Chorus")
                addProperty("colorRed", 0.1)
                addProperty("colorGreen", 0.2)
                addProperty("colorBlue", 0.3)
            }
            getAsJsonArray("tracks")[0].asJsonObject.remove("clips")
        }
        val renameResult = planner().evaluate(rename, snapshots(), includeActions = true)
        assertEquals(listOf("bitwig_rename_scene"), renameResult.actionTools("nextActions"))
        assertTrue(renameResult.getAsJsonArray("nextActions")[0].asJsonObject
            .get("requiresRefreshBarrier").asBoolean)
        assertFalse(renameResult.phaseActionTools("structure").contains("bitwig_set_scene_color"))

        listOf(
            json("""{"projectName":"Song","scenes":[{"key":"verse","name":"Verse","colorRed":0.5}]}"""),
            json("""{"projectName":"Song","master":{"colorRed":1.1,"colorGreen":0.5,"colorBlue":0.5}}"""),
        ).forEach { invalid ->
            assertFailsWith<IllegalArgumentException> {
                planner().evaluate(invalid, snapshots(), includeActions = true)
            }
        }
    }

    @Test
    fun `converges automation write preparation and recording quantization`() {
        val desired = blueprint().apply {
            add("automationWrite", json("""{
              "mode":"touch","arrangerEnabled":true,"launcherEnabled":false
            }"""))
            add("recordingQuantization", json("""{
              "grid":"1/16","quantizeNoteLength":true
            }"""))
        }
        val observed = json("""{
          "tempo":120.0,
          "automationWriteMode":"latch",
          "arrangerAutomationWriteEnabled":false,
          "launcherAutomationWriteEnabled":true,
          "recordQuantizationGrid":"OFF",
          "recordQuantizeNoteLength":false
        }""")
        val result = planner().evaluate(desired, snapshots(transport = observed), includeActions = true)
        assertEquals(
            listOf("bitwig_set_automation_write", "bitwig_set_recording_quantization"),
            result.phaseActionTools("configuration"),
        )
        val automation = result.phaseActions("configuration").first()
        assertTrue(automation.get("destructive").asBoolean)
        assertTrue(automation.get("idempotent").asBoolean)
        val automationArgs = automation.getAsJsonObject("arguments")
        assertEquals("touch", automationArgs.get("mode").asString)
        assertTrue(automationArgs.get("arrangerEnabled").asBoolean)
        assertFalse(automationArgs.get("launcherEnabled").asBoolean)
        assertTrue(automationArgs.get("confirmAutomationWrite").asBoolean)
        val quantizationArgs = result.phaseActions("configuration")[1].getAsJsonObject("arguments")
        assertEquals("1/16", quantizationArgs.get("grid").asString)
        assertTrue(quantizationArgs.get("quantizeNoteLength").asBoolean)

        val matching = observed.deepCopy().apply {
            addProperty("automationWriteMode", "touch")
            addProperty("arrangerAutomationWriteEnabled", true)
            addProperty("launcherAutomationWriteEnabled", false)
            addProperty("recordQuantizationGrid", "1/16")
            addProperty("recordQuantizeNoteLength", true)
        }
        val matched = planner().evaluate(desired, snapshots(transport = matching), includeActions = true)
        assertFalse(matched.phaseActionTools("configuration").contains("bitwig_set_automation_write"))
        assertFalse(matched.phaseActionTools("configuration").contains("bitwig_set_recording_quantization"))
    }

    @Test
    fun `rejects unsupported recording preparation values`() {
        listOf(
            json("""{"projectName":"Song","automationWrite":{"mode":"trim"}}"""),
            json("""{"projectName":"Song","automationWrite":{"resetOverrides":true}}"""),
            json("""{"projectName":"Song","recordingQuantization":{"grid":"1/64"}}"""),
            json("""{"projectName":"Song","recordingQuantization":{}}"""),
        ).forEach { invalid ->
            assertFailsWith<IllegalArgumentException> {
                planner().evaluate(invalid, snapshots(), includeActions = true)
            }
        }
    }

    @Test
    fun `converges guarded track performance routing`() {
        val desired = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.apply {
                addProperty("type", "effect")
                remove("clips")
                remove("devices")
                remove("sends")
                add("performanceRouting", json("""{
                  "crossFadeMode":"B","effectTrackPreFader":true
                }"""))
            }
        }
        val project = projectSnapshot().apply {
            getAsJsonArray("tracks")[0].asJsonObject.apply {
                addProperty("trackType", "Effect")
                addProperty("crossFadeMode", "AB")
                addProperty("effectTrackPreFader", false)
            }
        }
        val result = planner().evaluate(desired, snapshots(project = project), includeActions = true)
        val action = result.phaseActions("mixer").single {
            it.get("tool").asString == "bitwig_set_track_performance_routing"
        }
        assertFalse(action.get("destructive").asBoolean)
        assertTrue(action.get("idempotent").asBoolean)
        val arguments = action.getAsJsonObject("arguments")
        assertEquals(0, arguments.get("trackIndex").asInt)
        assertEquals("track-1", arguments.get("expectedChannelId").asString)
        assertEquals("B", arguments.get("crossFadeMode").asString)
        assertTrue(arguments.get("effectTrackPreFader").asBoolean)

        val matchingProject = project.deepCopy().apply {
            getAsJsonArray("tracks")[0].asJsonObject.apply {
                addProperty("crossFadeMode", "B")
                addProperty("effectTrackPreFader", true)
            }
        }
        val matched = planner().evaluate(
            desired,
            snapshots(project = matchingProject),
            includeActions = true,
        )
        assertFalse(matched.phaseActionTools("mixer").contains("bitwig_set_track_performance_routing"))
    }

    @Test
    fun `rejects unguarded or invalid track performance routing`() {
        val noIdentity = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.apply {
                remove("expectedChannelId")
                add("performanceRouting", json("""{"crossFadeMode":"A"}"""))
            }
        }
        val preFaderInstrument = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.add(
                "performanceRouting",
                json("""{"effectTrackPreFader":true}"""),
            )
        }
        val invalidMode = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.add(
                "performanceRouting",
                json("""{"crossFadeMode":"C"}"""),
            )
        }
        listOf(noIdentity, preFaderInstrument, invalidMode).forEach { invalid ->
            assertFailsWith<IllegalArgumentException> {
                planner().evaluate(invalid, snapshots(), includeActions = true)
            }
        }
    }

    @Test
    fun `converges guarded Group expanded UI state`() {
        val desired = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.apply {
                addProperty("type", "group")
                addProperty("groupExpanded", true)
                remove("clips")
            }
        }
        val project = projectSnapshot().apply {
            getAsJsonArray("tracks")[0].asJsonObject.apply {
                addProperty("trackType", "group")
                addProperty("isGroup", true)
                addProperty("isGroupExpanded", false)
            }
        }

        val result = planner().evaluate(desired, snapshots(project = project), includeActions = true)
        val action = result.phaseActions("structure").single {
            it.get("tool").asString == "bitwig_set_track_group_expanded"
        }
        val arguments = action.getAsJsonObject("arguments")
        assertEquals(0, arguments.get("trackIndex").asInt)
        assertEquals("track-1", arguments.get("expectedChannelId").asString)
        assertTrue(arguments.get("expanded").asBoolean)
        assertFalse(action.get("destructive").asBoolean)
        assertTrue(action.get("idempotent").asBoolean)

        project.getAsJsonArray("tracks")[0].asJsonObject.addProperty("isGroupExpanded", true)
        val matched = planner().evaluate(desired, snapshots(project = project), includeActions = true)
        assertFalse(matched.phaseActionTools("structure").contains("bitwig_set_track_group_expanded"))
    }

    @Test
    fun `rejects Group expanded state without exact Group identity`() {
        val nonGroup = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.addProperty("groupExpanded", true)
        }
        val unguardedGroup = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.apply {
                addProperty("type", "group")
                addProperty("groupExpanded", true)
                remove("expectedChannelId")
            }
        }
        listOf(nonGroup, unguardedGroup).forEach { invalid ->
            assertFailsWith<IllegalArgumentException> {
                planner().evaluate(invalid, snapshots(), includeActions = true)
            }
        }
    }

    @Test
    fun `converges normalized Project Cue output settings`() {
        val desired = blueprint().apply {
            add("cue", json("""{"volumeNormalized":0.35,"mixNormalized":0.7}"""))
        }
        val project = projectSnapshot().apply {
            addProperty("cueVolumeNormalized", 0.5)
            addProperty("cueMixNormalized", 0.5)
        }
        val result = planner().evaluate(desired, snapshots(project = project), includeActions = true)
        val action = result.phaseActions("configuration").single {
            it.get("tool").asString == "bitwig_set_project_cue"
        }
        assertFalse(action.get("destructive").asBoolean)
        assertTrue(action.get("idempotent").asBoolean)
        assertEquals(0.35, action.getAsJsonObject("arguments").get("volumeNormalized").asDouble)
        assertEquals(0.7, action.getAsJsonObject("arguments").get("mixNormalized").asDouble)

        val matching = project.deepCopy().apply {
            addProperty("cueVolumeNormalized", 0.35)
            addProperty("cueMixNormalized", 0.7)
        }
        val matched = planner().evaluate(desired, snapshots(project = matching), includeActions = true)
        assertFalse(matched.phaseActionTools("configuration").contains("bitwig_set_project_cue"))
    }

    @Test
    fun `rejects empty unsupported or out of range Project Cue settings`() {
        listOf(
            json("""{"projectName":"Song","cue":{}}"""),
            json("""{"projectName":"Song","cue":{"volumeNormalized":-0.1}}"""),
            json("""{"projectName":"Song","cue":{"mixNormalized":1.1}}"""),
            json("""{"projectName":"Song","cue":{"raw":0.5}}"""),
        ).forEach { invalid ->
            assertFailsWith<IllegalArgumentException> {
                planner().evaluate(invalid, snapshots(), includeActions = true)
            }
        }
    }

    @Test
    fun `converges clear only whole project Solo Mute and Arm invariants`() {
        val desired = blueprint().apply {
            add("globalTrackStates", json("""{
              "hasSoloedTracks":false,"hasMutedTracks":false,"hasArmedTracks":false
            }"""))
        }
        val project = projectSnapshot().apply {
            addProperty("hasSoloedTracks", true)
            addProperty("hasMutedTracks", false)
            addProperty("hasArmedTracks", true)
        }
        val result = planner().evaluate(desired, snapshots(project = project), includeActions = true)
        val action = result.phaseActions("configuration").single {
            it.get("tool").asString == "bitwig_clear_project_track_states"
        }
        assertFalse(action.get("destructive").asBoolean)
        assertTrue(action.get("idempotent").asBoolean)
        val arguments = action.getAsJsonObject("arguments")
        assertTrue(arguments.get("clearSolo").asBoolean)
        assertFalse(arguments.has("clearMute"))
        assertTrue(arguments.get("clearArm").asBoolean)

        val matching = project.deepCopy().apply {
            addProperty("hasSoloedTracks", false)
            addProperty("hasArmedTracks", false)
        }
        val matched = planner().evaluate(desired, snapshots(project = matching), includeActions = true)
        assertFalse(matched.phaseActionTools("configuration").contains("bitwig_clear_project_track_states"))
    }

    @Test
    fun `rejects empty true or unsupported global track state targets`() {
        listOf(
            json("""{"projectName":"Song","globalTrackStates":{}}"""),
            json("""{"projectName":"Song","globalTrackStates":{"hasSoloedTracks":true}}"""),
            json("""{"projectName":"Song","globalTrackStates":{"hasMonitoredTracks":false}}"""),
        ).forEach { invalid ->
            assertFailsWith<IllegalArgumentException> {
                planner().evaluate(invalid, snapshots(), includeActions = true)
            }
        }
    }

    @Test
    fun `plans exact existing-group hierarchy convergence before stale-sensitive renames`() {
        val desired = hierarchyBlueprint()
        val result = planner().evaluate(
            desired,
            snapshots(project = hierarchyProject()),
            includeActions = true,
        )

        assertEquals(
            listOf("bitwig_move_tracks_into_group", "bitwig_rename_track"),
            result.phaseActionTools("structure"),
        )
        assertEquals(listOf("bitwig_move_tracks_into_group"), result.actionTools("nextActions"))
        assertEquals(1, result.getAsJsonObject("summary").get("plannedGroupMoveCount").asInt)
        assertTrue(result.issueCodes().contains("parent_membership_mismatch"))
        val action = result.getAsJsonArray("nextActions")[0].asJsonObject
        assertTrue(action.get("requiresRefreshBarrier").asBoolean)
        assertFalse(action.get("destructive").asBoolean)
        assertTrue(action.get("idempotent").asBoolean)
        val arguments = action.getAsJsonObject("arguments")
        assertEquals("Song", arguments.get("expectedProjectName").asString)
        assertEquals(3, arguments.get("expectedTotalTrackCount").asInt)
        assertEquals(
            listOf("group-band", "track-drums", "track-synth"),
            arguments.getAsJsonArray("expectedTrackOrder").map { it.asString },
        )
        assertEquals("before", arguments.get("groupPlacement").asString)
        assertTrue(arguments.get("confirmMove").asBoolean)
        assertEquals(
            "track-synth",
            arguments.getAsJsonArray("sources")[0].asJsonObject.get("expectedChannelId").asString,
        )
        assertEquals(
            "Old Synth",
            arguments.getAsJsonArray("sources")[0].asJsonObject.get("expectedTrackName").asString,
        )
        assertTrue(
            arguments.getAsJsonArray("sources")[0].asJsonObject.get("expectedParentChannelId").isJsonNull,
        )
        assertEquals(
            "group-band",
            arguments.getAsJsonObject("targetGroup").get("expectedChannelId").asString,
        )
        assertTrue(
            arguments.getAsJsonObject("targetGroup").get("expectedParentChannelId").isJsonNull,
        )
        assertEquals(
            "track-drums",
            arguments.getAsJsonObject("targetChild").get("expectedChannelId").asString,
        )

        val afterBlueprint = hierarchyBlueprint().apply {
            val tracks = getAsJsonArray("tracks")
            val synth = tracks.remove(1).asJsonObject
            tracks.add(synth)
        }
        val afterResult = planner().evaluate(
            afterBlueprint,
            snapshots(project = hierarchyProject()),
            includeActions = true,
        )
        val afterArguments = afterResult.getAsJsonArray("nextActions")[0].asJsonObject
            .getAsJsonObject("arguments")
        assertEquals("after", afterArguments.get("groupPlacement").asString)
        assertEquals(
            "track-drums",
            afterArguments.getAsJsonObject("targetChild").get("expectedChannelId").asString,
        )

        val extraOnlyAnchorBlueprint = hierarchyBlueprint().apply {
            val tracks = getAsJsonArray("tracks")
            tracks.remove(2)
        }
        val endResult = planner().evaluate(
            extraOnlyAnchorBlueprint,
            snapshots(project = hierarchyProject()),
            includeActions = true,
        )
        val endArguments = endResult.getAsJsonArray("nextActions")[0].asJsonObject
            .getAsJsonObject("arguments")
        assertEquals("end", endArguments.get("groupPlacement").asString)
        assertFalse(endArguments.has("targetChild"))
    }

    @Test
    fun `plans exact top-level hierarchy convergence before stale-sensitive renames`() {
        val desired = hierarchyBlueprint().apply {
            getAsJsonArray("tracks")[1].asJsonObject.remove("parentKey")
        }
        val groupedProject = hierarchyProject().apply {
            getAsJsonArray("tracks")[2].asJsonObject.addProperty("parentChannelId", "group-band")
        }
        val result = planner().evaluate(
            desired,
            snapshots(project = groupedProject),
            includeActions = true,
        )

        assertEquals(
            listOf("bitwig_move_tracks_to_top_level", "bitwig_rename_track"),
            result.phaseActionTools("structure"),
        )
        assertEquals(listOf("bitwig_move_tracks_to_top_level"), result.actionTools("nextActions"))
        assertEquals(1, result.getAsJsonObject("summary").get("plannedTopLevelMoveCount").asInt)
        val action = result.getAsJsonArray("nextActions")[0].asJsonObject
        assertTrue(action.get("requiresRefreshBarrier").asBoolean)
        assertFalse(action.get("destructive").asBoolean)
        assertTrue(action.get("idempotent").asBoolean)
        val arguments = action.getAsJsonObject("arguments")
        assertEquals("after", arguments.get("topLevelPlacement").asString)
        assertTrue(arguments.get("confirmMove").asBoolean)
        assertEquals(
            "track-synth",
            arguments.getAsJsonArray("sources")[0].asJsonObject.get("expectedChannelId").asString,
        )
        assertEquals(
            "group-band",
            arguments.getAsJsonObject("targetTrack").get("expectedChannelId").asString,
        )
        val targetTrackGuard = arguments.getAsJsonObject("targetTrack")
        assertTrue(targetTrackGuard.has("expectedParentChannelId"), targetTrackGuard.toString())
        assertTrue(targetTrackGuard.get("expectedParentChannelId").isJsonNull)

        val missingId = desired.deepCopy().apply {
            getAsJsonArray("tracks")[1].asJsonObject.remove("expectedChannelId")
        }
        val blocked = planner().evaluate(
            missingId,
            snapshots(project = groupedProject),
            includeActions = true,
        )
        assertTrue(blocked.issueCodes().contains("parent_top_level_requires_channel_id"))
        assertFalse(blocked.phaseActionTools("structure").contains("bitwig_move_tracks_to_top_level"))

        val alreadyTopLevel = planner().evaluate(
            desired,
            snapshots(project = hierarchyProject()),
            includeActions = true,
        )
        assertFalse(
            alreadyTopLevel.phaseActionTools("structure").contains("bitwig_move_tracks_to_top_level"),
        )
    }

    @Test
    fun `blocks unsafe or impossible blueprint group convergence`() {
        val emptyGroup = hierarchyProject().apply {
            getAsJsonArray("tracks")[1].asJsonObject.apply {
                add("parentChannelId", com.google.gson.JsonNull.INSTANCE)
            }
        }
        val emptyResult = planner().evaluate(
            hierarchyBlueprint(),
            snapshots(project = emptyGroup),
            includeActions = true,
        )
        assertTrue(emptyResult.issueCodes().contains("parent_grouping_empty_group_unsupported"))
        assertFalse(emptyResult.phaseActionTools("structure").contains("bitwig_move_tracks_into_group"))

        val missingIds = hierarchyBlueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.remove("expectedChannelId")
        }
        val missingIdsResult = planner().evaluate(
            missingIds,
            snapshots(project = hierarchyProject()),
            includeActions = true,
        )
        assertTrue(missingIdsResult.issueCodes().contains("parent_grouping_requires_channel_ids"))
        assertFalse(missingIdsResult.phaseActionTools("structure").contains("bitwig_move_tracks_into_group"))

        val nonGroupParent = json("""
            {
              "projectName":"Song",
              "tracks":[
                {"key":"parent","name":"Parent","type":"instrument"},
                {"key":"child","name":"Child","type":"instrument","parentKey":"parent"}
              ]
            }
        """)
        assertFailsWith<IllegalArgumentException> {
            planner().evaluate(nonGroupParent, snapshots(), includeActions = true)
        }

        val cyclic = json("""
            {
              "projectName":"Song",
              "tracks":[
                {"key":"a","name":"A","type":"group","parentKey":"b"},
                {"key":"b","name":"B","type":"group","parentKey":"a"}
              ]
            }
        """)
        assertFailsWith<IllegalArgumentException> {
            planner().evaluate(cyclic, snapshots(), includeActions = true)
        }

        val currentAncestorProject = json("""
            {
              "ready":true,"scenesReady":true,"projectName":"Song",
              "trackScrollPosition":0,"sceneScrollPosition":0,
              "trackCapacity":64,"sceneCapacity":128,
              "totalTrackCount":3,"totalSceneCount":0,
              "tracksBeforeWindow":false,"tracksAfterWindow":false,
              "scenesBeforeWindow":false,"scenesAfterWindow":false,
              "tracksTruncated":false,"scenesTruncated":false,
              "projectObservationRevision":61,"projectChangeRevision":31,
              "tracks":[
                {
                  "observedBankIndex":0,"channelId":"group-source","name":"Source Group",
                  "trackType":"group","isGroup":true,"parentChannelId":null,
                  "devices":[],"sends":[],"launcherPatterns":[]
                },
                {
                  "observedBankIndex":1,"channelId":"group-target","name":"Target Group",
                  "trackType":"group","isGroup":true,"parentChannelId":"group-source",
                  "devices":[],"sends":[],"launcherPatterns":[]
                },
                {
                  "observedBankIndex":2,"channelId":"track-anchor","name":"Anchor",
                  "trackType":"instrument","isGroup":false,"parentChannelId":"group-target",
                  "devices":[],"sends":[],"launcherPatterns":[]
                }
              ],
              "scenes":[],"master":{"ready":false}
            }
        """)
        val currentAncestorBlueprint = json("""
            {
              "projectName":"Song",
              "tracks":[
                {
                  "key":"target","name":"Target Group","type":"group",
                  "expectedChannelId":"group-target"
                },
                {
                  "key":"source","name":"Source Group","type":"group",
                  "expectedChannelId":"group-source","parentKey":"target"
                },
                {
                  "key":"anchor","name":"Anchor","type":"instrument",
                  "expectedChannelId":"track-anchor","parentKey":"target"
                }
              ]
            }
        """)
        val currentAncestor = planner().evaluate(
            currentAncestorBlueprint,
            snapshots(project = currentAncestorProject),
            includeActions = true,
        )
        assertTrue(currentAncestor.issueCodes().contains("parent_grouping_current_ancestry_unsafe"))
        assertFalse(currentAncestor.phaseActionTools("structure").contains("bitwig_move_tracks_into_group"))
    }

    @Test
    fun `plans selected clip note replacement and blocks incomplete note windows`() {
        val mismatched = snapshots(selectedNotes = "[]")
        val result = planner().evaluate(blueprint(), mismatched, includeActions = true)
        val noteAction = result.phaseActions("clips").single {
            it.get("tool").asString == "bitwig_write_selected_launcher_clip_notes"
        }
        assertTrue(noteAction.get("destructive").asBoolean)
        assertFalse(noteAction.get("idempotent").asBoolean)
        val arguments = noteAction.getAsJsonObject("arguments")
        assertEquals("replace_all", arguments.get("writeMode").asString)
        assertTrue(arguments.get("confirmClearAllNotes").asBoolean)
        assertEquals("Song", arguments.get("expectedProjectName").asString)
        assertEquals("track-1", arguments.get("expectedChannelId").asString)
        assertEquals("Verse", arguments.get("expectedSceneName").asString)
        assertEquals(0.25, arguments.get("expectedNoteGridStepSizeBeats").asDouble)
        assertEquals(0, arguments.get("expectedObservedNoteCount").asInt)
        assertFalse(arguments.has("target"))
        assertFalse(arguments.has("replaceExisting"))

        val truncated = snapshots(selectedNotes = "[]", noteWindowIncomplete = true)
        val replaceTruncated = planner().evaluate(blueprint(), truncated, includeActions = true)
        val truncatedAction = replaceTruncated.phaseActions("clips").single {
            it.get("tool").asString == "bitwig_write_selected_launcher_clip_notes"
        }
        assertTrue(truncatedAction.getAsJsonObject("arguments").get("expectedNotesTruncated").asBoolean)

        val incomplete = snapshots(selectedNotes = "[]", gridWindowIncomplete = true)
        val blocked = planner().evaluate(blueprint(), incomplete, includeActions = true)
        assertTrue(blocked.issueCodes().contains("clip_note_window_incomplete"))
        assertFalse(blocked.phaseActionTools("clips").contains("bitwig_write_selected_launcher_clip_notes"))
    }

    @Test
    fun `plans Launcher append only for missing empty targets and reports occupied conflicts`() {
        val desired = blueprint().apply {
            val clip = getAsJsonArray("tracks")[0].asJsonObject
                .getAsJsonArray("clips")[0].asJsonObject
            clip.addProperty("replaceExisting", false)
            clip.getAsJsonArray("notes").add(JsonParser.parseString("[0.25,64,0.5,96,0]"))
            clip.add("noteExpressions", element("""[{"noteIndex":1,"chance":0.75,"pressure":0.4}]"""))
        }
        val append = planner().evaluate(desired, snapshots(), includeActions = true)
        val action = append.phaseActions("clips").single {
            it.get("tool").asString == "bitwig_write_selected_launcher_clip_notes"
        }
        assertFalse(action.get("destructive").asBoolean)
        val arguments = action.getAsJsonObject("arguments")
        assertEquals("append", arguments.get("writeMode").asString)
        assertFalse(arguments.has("confirmClearAllNotes"))
        assertEquals(1, arguments.getAsJsonArray("notes").size())
        assertEquals(64, arguments.getAsJsonArray("notes")[0].asJsonArray[1].asInt)
        val expression = arguments.getAsJsonArray("noteExpressions").single().asJsonObject
        assertEquals(0, expression.get("noteIndex").asInt)
        assertEquals(0.75, expression.get("chance").asDouble)
        assertEquals(0.4, expression.get("pressure").asDouble)

        val conflicting = planner().evaluate(
            desired,
            snapshots(
                selectedNotes =
                    """[{"startBeat":0.0,"pitch":60,"durationBeats":0.5,"velocityMidi":100,"channel":0}]""",
            ),
            includeActions = true,
        )
        assertTrue(conflicting.issueCodes().contains("clip_append_target_occupied"))
        assertFalse(
            conflicting.phaseActionTools("clips").contains("bitwig_write_selected_launcher_clip_notes"),
        )
    }

    @Test
    fun `verifies expressive Launcher notes and plans all sparse expression fields`() {
        val desired = blueprint().apply {
            val clip = getAsJsonArray("tracks")[0].asJsonObject
                .getAsJsonArray("clips")[0].asJsonObject
            clip.add("noteExpressions", element("""
                [{
                  "noteIndex":0,
                  "releaseVelocityNormalized":0.2,
                  "velocitySpread":0.1,
                  "pan":-0.2,
                  "timbre":0.3,
                  "pressure":0.4,
                  "gain":0.5,
                  "transpose":2.0,
                  "chance":0.75,
                  "occurrence":"fill",
                  "recurrenceLength":4,
                  "recurrenceMask":5,
                  "repeatCount":2,
                  "repeatCurve":-0.1,
                  "repeatVelocityEnd":0.2,
                  "repeatVelocityCurve":0.3,
                  "muted":true
                }]
            """))
        }
        val mismatch = planner().evaluate(desired, snapshots(), includeActions = true)
        val action = mismatch.phaseActions("clips").single {
            it.get("tool").asString == "bitwig_write_selected_launcher_clip_notes"
        }
        val planned = action.getAsJsonObject("arguments").getAsJsonArray("noteExpressions")
            .single().asJsonObject
        assertEquals("fill", planned.get("occurrence").asString)
        assertEquals(5, planned.get("recurrenceMask").asInt)
        assertEquals(2, planned.get("repeatCount").asInt)
        assertTrue(planned.get("muted").asBoolean)

        val observed = """[{
          "startBeat":0.0,"pitch":60,"durationBeats":1.0,"velocityMidi":100,"channel":0,
          "releaseVelocityNormalized":0.2,"velocitySpread":0.1,"pan":-0.2,"timbre":0.3,
          "pressure":0.4,"gain":0.5,"transpose":2.0,
          "chanceEnabled":true,"chance":0.75,
          "occurrenceEnabled":true,"occurrence":"fill",
          "recurrenceEnabled":true,"recurrenceLength":4,"recurrenceMask":5,
          "repeatEnabled":true,"repeatCount":2,"repeatCurve":-0.1,
          "repeatVelocityEnd":0.2,"repeatVelocityCurve":0.3,"muted":true
        }]"""
        val matched = planner().evaluate(desired, snapshots(selectedNotes = observed), includeActions = true)
        assertFalse(matched.phaseActionTools("clips").contains("bitwig_write_selected_launcher_clip_notes"))
    }

    @Test
    fun `blocks append when an occupied note has different managed expression state`() {
        val desired = blueprint().apply {
            val clip = getAsJsonArray("tracks")[0].asJsonObject
                .getAsJsonArray("clips")[0].asJsonObject
            clip.addProperty("replaceExisting", false)
            clip.add("noteExpressions", element("""[{"noteIndex":0,"chance":0.75}]"""))
        }
        val observed = """[{
          "startBeat":0.0,"pitch":60,"durationBeats":1.0,"velocityMidi":100,"channel":0,
          "chanceEnabled":true,"chance":0.5
        }]"""
        val result = planner().evaluate(desired, snapshots(selectedNotes = observed), includeActions = true)

        assertTrue(result.issueCodes().contains("clip_append_target_occupied"))
        assertFalse(result.phaseActionTools("clips").contains("bitwig_write_selected_launcher_clip_notes"))
    }

    @Test
    fun `uses a refresh barrier before writing notes after Launcher property changes`() {
        val desired = blueprint().apply {
            val properties = getAsJsonArray("tracks")[0].asJsonObject
                .getAsJsonArray("clips")[0].asJsonObject
                .getAsJsonObject("properties")
            properties.addProperty("loopLengthBeats", 8.0)
        }
        val result = planner().evaluate(desired, snapshots(selectedNotes = "[]"), includeActions = true)
        val actions = result.phaseActions("clips")
        assertEquals(1, actions.size)
        assertEquals("bitwig_set_launcher_clip_properties", actions.single().get("tool").asString)
        assertTrue(actions.single().get("requiresRefreshBarrier").asBoolean)
    }

    @Test
    fun `uses catalog aliases for one guarded device insertion at a time`() {
        val catalog = PluginCatalog.inMemory()
        catalog.upsert(
            alias = "surge",
            provider = "clap",
            deviceId = "org.surge-synth-team.surge-xt",
            displayName = "Surge XT",
            vendor = "Surge Synth Team",
            category = "Synth",
            notes = "",
            confirmInstalled = true,
        )
        val desired = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.apply {
                remove("clips")
                add("devices", element("""[
                    {
                      "expectedDeviceName":"Polymer",
                      "expectedPresetName":"Init",
                      "expectedDeviceType":"instrument"
                    },
                    {
                      "expectedDeviceName":"Surge XT",
                      "expectedPresetName":"Init",
                      "expectedDeviceType":"instrument",
                      "catalogAlias":"surge"
                    }
                ]"""))
            }
        }
        val result = SongWorkflowPlanner(catalog).evaluate(desired, snapshots(), includeActions = true)
        val insert = result.phaseActions("devices").single()

        assertEquals("bitwig_insert_device", insert.get("tool").asString)
        assertTrue(insert.get("requiresRefreshBarrier").asBoolean)
        assertFalse(insert.get("idempotent").asBoolean)
        assertEquals("surge", insert.getAsJsonObject("arguments").get("catalogAlias").asString)
    }

    @Test
    fun `blocks wrong projects ambiguous names and incomplete scene pages`() {
        val wrongProject = blueprint().apply { addProperty("projectName", "Another Song") }
        val wrong = planner().evaluate(wrongProject, snapshots(), includeActions = true)
        assertTrue(wrong.get("writesBlocked").asBoolean)
        assertEquals(0, wrong.getAsJsonArray("nextActions").size())
        assertTrue(wrong.issueCodes().contains("project_name_mismatch"))

        val ambiguousProject = snapshots().project.deepCopy().apply {
            getAsJsonArray("tracks").add(getAsJsonArray("tracks")[0].deepCopy())
            addProperty("totalTrackCount", 2)
        }
        val byName = blueprint().apply {
            addProperty("strictTrackOrder", false)
            getAsJsonArray("tracks")[0].asJsonObject.remove("expectedChannelId")
        }
        val ambiguous = planner().evaluate(byName, snapshots(project = ambiguousProject), includeActions = true)
        assertTrue(ambiguous.issueCodes().contains("track_match_ambiguous"))
        assertFalse(ambiguous.phaseActionTools("structure").contains("bitwig_create_track"))

        val pagedProject = snapshots().project.deepCopy().apply {
            addProperty("sceneScrollPosition", 8)
            addProperty("scenesBeforeWindow", true)
        }
        val paged = planner().evaluate(blueprint(), snapshots(project = pagedProject), includeActions = true)
        assertTrue(paged.get("writesBlocked").asBoolean)
        assertEquals(listOf("bitwig_set_scene_page"), paged.actionTools("nextActions"))
    }

    @Test
    fun `rejects duplicate keys notes beyond clip bounds and unresolved catalog aliases`() {
        val duplicate = blueprint().apply {
            getAsJsonArray("tracks").add(getAsJsonArray("tracks")[0].deepCopy())
        }
        assertFailsWith<IllegalArgumentException> {
            planner().evaluate(duplicate, snapshots(), includeActions = true)
        }

        val overrun = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject
                .getAsJsonArray("clips")[0].asJsonObject
                .add("notes", element("[[3.75,60,1.0]]"))
        }
        assertFailsWith<IllegalArgumentException> {
            planner().evaluate(overrun, snapshots(), includeActions = true)
        }

        listOf(
            """[{"noteIndex":1,"pressure":0.5}]""",
            """[{"noteIndex":0,"chance":1.1}]""",
            """[{"noteIndex":0,"recurrenceLength":4}]""",
            """[{"noteIndex":0,"unknownExpression":0.5}]""",
            """[{"noteIndex":0,"pressure":0.5},{"noteIndex":0,"gain":0.5}]""",
        ).forEach { invalidExpressions ->
            val invalid = blueprint().apply {
                getAsJsonArray("tracks")[0].asJsonObject
                    .getAsJsonArray("clips")[0].asJsonObject
                    .add("noteExpressions", element(invalidExpressions))
            }
            assertFailsWith<IllegalArgumentException> {
                planner().evaluate(invalid, snapshots(), includeActions = true)
            }
        }

        val unresolved = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.apply {
                remove("clips")
                add("devices", element("""[
                  {
                    "expectedDeviceName":"Polymer",
                    "expectedPresetName":"Init",
                    "expectedDeviceType":"instrument"
                  },
                  {
                    "expectedDeviceName":"Missing",
                    "expectedPresetName":"",
                    "expectedDeviceType":"instrument",
                    "catalogAlias":"not-installed"
                  }
                ]"""))
            }
        }
        val result = planner().evaluate(unresolved, snapshots(), includeActions = true)
        assertTrue(result.issueCodes().contains("catalog_alias_unresolved"))
    }

    @Test
    fun `plans guarded device enabled and focus actions before sound writes`() {
        val desired = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.getAsJsonArray("devices")[0].asJsonObject.apply {
                addProperty("enabled", false)
                remove("expectedPresetName")
                addProperty("presetName", "Bright")
            }
        }

        val result = planner().evaluate(desired, snapshots(), includeActions = true)
        val soundActions = result.phaseActions("sound_design")

        assertEquals(
            listOf("bitwig_set_device_enabled", "bitwig_focus_device_parameters"),
            soundActions.map { it.get("tool").asString },
        )
        assertFalse(soundActions[0].get("requiresRefreshBarrier").asBoolean)
        assertTrue(soundActions[1].get("requiresRefreshBarrier").asBoolean)
        assertEquals(0, soundActions[1].getAsJsonObject("arguments").get("deviceIndex").asInt)
        assertEquals("track-1", soundActions[1].getAsJsonObject("arguments").get("expectedChannelId").asString)
        assertEquals(
            listOf("bitwig_set_device_enabled", "bitwig_focus_device_parameters"),
            result.actionTools("nextActions"),
        )
    }

    @Test
    fun `loads one exact preset only after a matching focused catalog is ready`() {
        val desired = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.getAsJsonArray("devices")[0].asJsonObject.apply {
                remove("expectedPresetName")
                addProperty("presetName", "Bright")
            }
        }
        val project = projectSnapshot().withTrackFocus(
            presetNames = listOf("Init", "Bright"),
        )

        val result = planner().evaluate(desired, snapshots(project = project), includeActions = true)
        val action = result.phaseActions("sound_design").single()
        val arguments = action.getAsJsonObject("arguments")

        assertEquals("bitwig_load_device_preset", action.get("tool").asString)
        assertTrue(action.get("requiresRefreshBarrier").asBoolean)
        assertEquals("Init", arguments.get("expectedCurrentPresetName").asString)
        assertEquals(1, arguments.get("presetIndex").asInt)
        assertEquals("Bright", arguments.get("expectedTargetPresetName").asString)
        assertFalse(arguments.has("expectedPresetName"))
    }

    @Test
    fun `converges remote controls and confirmed semantic parameters with exact guards`() {
        val pluginCatalog = PluginCatalog.inMemory().apply {
            upsert("polymer", "vst3", "polymer-test-id", "Polymer", "Bitwig", "Synth", "", true)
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
                description = "Filter cutoff",
                notes = "",
                confirmObserved = true,
                pluginCatalog = pluginCatalog,
            )
        }
        val desired = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.getAsJsonArray("devices")[0].asJsonObject.apply {
                addProperty("catalogAlias", "polymer")
                add("remoteControls", element("""[
                    {
                      "pageIndex":0,
                      "expectedPageName":"Macros",
                      "parameterIndex":2,
                      "expectedParameterName":"Tone",
                      "valueNormalized":0.7
                    }
                ]"""))
                add("parameters", element("""[
                    {"parameterSemanticAlias":"polymer.filter.cutoff","valueNormalized":0.6}
                ]"""))
            }
        }
        val project = projectSnapshot().withTrackFocus(
            remoteParameters = """[{"index":2,"name":"Tone","valueNormalized":0.2}]""",
            directParameters = """[
                {"index":12,"id":"cutoff-id","name":"Cutoff","valueNormalized":0.3}
            ]""",
            directParameterCount = 13,
        )

        val result = SongWorkflowPlanner(pluginCatalog, parameterCatalog).evaluate(
            desired,
            snapshots(project = project),
            includeActions = true,
        )
        val actions = result.phaseActions("sound_design")

        assertEquals(
            listOf("bitwig_set_device_direct_parameter", "bitwig_set_device_remote_control"),
            actions.map { it.get("tool").asString },
        )
        val semanticArguments = actions[0].getAsJsonObject("arguments")
        assertEquals("polymer.filter.cutoff", semanticArguments.get("parameterSemanticAlias").asString)
        assertEquals(0.6, semanticArguments.get("valueNormalized").asDouble)
        assertEquals("Init", semanticArguments.get("expectedPresetName").asString)
        assertFalse(semanticArguments.has("parameterIndex"))
        val remoteArguments = actions[1].getAsJsonObject("arguments")
        assertEquals("Macros", remoteArguments.get("expectedPageName").asString)
        assertEquals("Tone", remoteArguments.get("expectedParameterName").asString)

        desired.getAsJsonArray("tracks")[0].asJsonObject.getAsJsonArray("devices")[0].asJsonObject
            .getAsJsonArray("parameters")[0].asJsonObject.addProperty("valueNormalized", 0.95)
        val rejected = SongWorkflowPlanner(pluginCatalog, parameterCatalog).evaluate(
            desired,
            snapshots(project = project),
            includeActions = true,
        )
        assertTrue(rejected.issueCodes().contains("parameter_semantic_value_out_of_range"))
        assertFalse(rejected.phaseActionTools("sound_design").contains("bitwig_set_device_direct_parameter"))
    }

    @Test
    fun `uses the independent Master device address for enabled convergence`() {
        val desired = blueprint().apply {
            getAsJsonObject("master").add(
                "devices",
                element("""[
                    {
                      "expectedDeviceName":"Peak Limiter",
                      "expectedDeviceType":"audio-effect",
                      "enabled":false
                    }
                ]"""),
            )
        }
        val project = projectSnapshot().apply {
            getAsJsonObject("master").add(
                "devices",
                element("""[
                    {
                      "name":"Peak Limiter",
                      "presetName":"Master",
                      "deviceType":"audio-effect",
                      "enabled":true
                    }
                ]"""),
            )
        }

        val result = planner().evaluate(desired, snapshots(project = project), includeActions = true)
        val action = result.phaseActions("sound_design").single()
        val arguments = action.getAsJsonObject("arguments")

        assertEquals("bitwig_set_master_device_enabled", action.get("tool").asString)
        assertEquals("master-1", arguments.get("expectedMasterChannelId").asString)
        assertEquals("Peak Limiter", arguments.get("expectedDeviceName").asString)
        assertEquals("Master", arguments.get("expectedPresetName").asString)
        assertFalse(arguments.has("trackIndex"))
    }

    @Test
    fun `pages one bounded direct parameter window before semantic writes`() {
        val pluginCatalog = PluginCatalog.inMemory().apply {
            upsert("polymer", "vst3", "polymer-test-id", "Polymer", "", "", "", true)
        }
        val parameterCatalog = ParameterSemanticCatalog.inMemory().apply {
            upsert(
                "polymer.deep.parameter",
                "polymer",
                "Polymer",
                600,
                "deep-id",
                "Deep Parameter",
                "sound.deep",
                "continuous",
                "",
                0.0,
                1.0,
                0.5,
                "",
                "",
                true,
                pluginCatalog,
            )
        }
        val desired = blueprint().apply {
            getAsJsonArray("tracks")[0].asJsonObject.getAsJsonArray("devices")[0].asJsonObject.apply {
                addProperty("catalogAlias", "polymer")
                add(
                    "parameters",
                    element("""[
                        {"parameterSemanticAlias":"polymer.deep.parameter","valueNormalized":0.75}
                    ]"""),
                )
            }
        }
        val project = projectSnapshot().withTrackFocus(directParameterCount = 601)

        val result = SongWorkflowPlanner(pluginCatalog, parameterCatalog).evaluate(
            desired,
            snapshots(project = project),
            includeActions = true,
        )
        val action = result.phaseActions("sound_design").single()

        assertEquals("bitwig_set_device_direct_parameter_page", action.get("tool").asString)
        assertEquals(600, action.getAsJsonObject("arguments").get("startIndex").asInt)
        assertTrue(action.get("requiresRefreshBarrier").asBoolean)
    }

    private fun planner() = SongWorkflowPlanner(PluginCatalog.inMemory())

    private fun blueprint(): JsonObject = json("""
        {
          "projectName":"Song",
          "strictTrackOrder":true,
          "requireCompleteTrackInventory":true,
          "transport":{"tempoBpm":120.0},
          "groove":{"enabled":false},
          "scenes":[{"key":"verse","name":"Verse"}],
          "tracks":[{
            "key":"synth",
            "name":"Synth",
            "type":"instrument",
            "expectedChannelId":"track-1",
            "mixer":{"volumeNormalized":0.8,"panNormalized":0.5,"muted":false,"soloed":false,"activated":true,"armed":false},
            "devices":[{"expectedDeviceName":"Polymer","expectedPresetName":"Init","expectedDeviceType":"instrument"}],
            "sends":[{"sendIndex":0,"expectedTargetName":"Reverb","volumeNormalized":0.2,"enabled":true,"mode":"auto"}],
            "clips":[{
              "sceneKey":"verse",
              "name":"Verse",
              "lengthBeats":4,
              "stepSizeBeats":0.25,
              "replaceExisting":true,
              "notes":[[0.0,60,1.0,100,0]],
              "properties":{}
            }]
          }],
          "master":{
            "expectedChannelId":"master-1",
            "mixer":{"volumeNormalized":0.9,"panNormalized":0.5,"muted":false,"soloed":false,"activated":true},
            "devices":[]
          }
        }
    """)

    private fun snapshots(
        project: JsonObject = projectSnapshot(),
        transport: JsonObject = json("""{"tempo":120.0}"""),
        selectedNotes: String = """[{"startBeat":0.0,"pitch":60,"durationBeats":1.0,"velocityMidi":100,"channel":0}]""",
        noteWindowIncomplete: Boolean = false,
        gridWindowIncomplete: Boolean = false,
    ): SongWorkflowSnapshots {
        val selectedNoteCount = JsonParser.parseString(selectedNotes).asJsonArray.size()
        return SongWorkflowSnapshots(
            project = project,
            transport = transport,
            groove = json("""{"ready":true,"enabled":false}"""),
            selectedClips = json("""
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
                    "observedNoteCount":$selectedNoteCount,
                    "notesTruncated":$noteWindowIncomplete,
                    "noteGridWindowMayExcludeNotes":$gridWindowIncomplete,
                    "notes":$selectedNotes
                  }
                }
            """),
        )
    }

    private fun projectSnapshot(): JsonObject = json("""
        {
          "ready":true,
          "scenesReady":true,
          "projectName":"Song",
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
          "projectObservationRevision":41,
          "projectChangeRevision":17,
          "tracks":[{
            "observedBankIndex":0,
            "position":0,
            "channelId":"track-1",
            "name":"Synth",
            "trackType":"instrument",
            "isGroup":false,
            "parentChannelId":null,
            "volumeNormalized":0.8,
            "panNormalized":0.5,
            "muted":false,
            "soloed":false,
            "activated":true,
            "armed":false,
            "devices":[{"name":"Polymer","presetName":"Init","deviceType":"instrument","enabled":true}],
            "sends":[{"index":0,"name":"Reverb","valueNormalized":0.2,"enabled":true,"mode":"AUTO"}],
            "launcherPatterns":[{"sceneIndex":0,"name":"Verse"}]
          }],
          "scenes":[{"observedBankIndex":0,"name":"Verse"}],
          "master":{
            "ready":true,
            "channelId":"master-1",
            "volumeNormalized":0.9,
            "panNormalized":0.5,
            "muted":false,
            "soloed":false,
            "activated":true,
            "devices":[]
          }
        }
    """)

    private fun hierarchyBlueprint(): JsonObject = json("""
        {
          "projectName":"Song",
          "tracks":[
            {
              "key":"band",
              "name":"Band",
              "type":"group",
              "expectedChannelId":"group-band"
            },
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
          "projectObservationRevision":51,
          "projectChangeRevision":23,
          "tracks":[
            {
              "observedBankIndex":0,
              "channelId":"group-band",
              "name":"Band",
              "trackType":"group",
              "isGroup":true,
              "parentChannelId":null,
              "devices":[],
              "sends":[],
              "launcherPatterns":[]
            },
            {
              "observedBankIndex":1,
              "channelId":"track-drums",
              "name":"Drums",
              "trackType":"instrument",
              "isGroup":false,
              "parentChannelId":"group-band",
              "devices":[],
              "sends":[],
              "launcherPatterns":[]
            },
            {
              "observedBankIndex":2,
              "channelId":"track-synth",
              "name":"Old Synth",
              "trackType":"instrument",
              "isGroup":false,
              "parentChannelId":null,
              "devices":[],
              "sends":[],
              "launcherPatterns":[]
            }
          ],
          "scenes":[],
          "master":{"ready":false}
        }
    """)

    private fun json(source: String): JsonObject = JsonParser.parseString(source).asJsonObject

    private fun element(source: String): JsonElement = JsonParser.parseString(source)

    private fun JsonObject.withTrackFocus(
        presetNames: List<String> = listOf("Init"),
        remoteParameters: String = "[]",
        directParameters: String = "[]",
        directParameterCount: Int = 0,
    ): JsonObject = deepCopy().apply {
        getAsJsonArray("tracks")[0].asJsonObject.add(
            "deviceParameterFocus",
            json("""
                {
                  "requestedDeviceIndex":0,
                  "requestedPageIndex":0,
                  "ready":true,
                  "cursorDeviceExists":true,
                  "cursorDevicePosition":0,
                  "cursorDeviceName":"Polymer",
                  "cursorDevicePresetName":"Init",
                  "cursorDeviceType":"instrument",
                  "selectedPageIndex":0,
                  "selectedPageName":"Macros",
                  "parameters":$remoteParameters,
                  "directParametersReady":true,
                  "directParameterCount":$directParameterCount,
                  "directParameterStartIndex":0,
                  "directParameterCapacity":512,
                  "directParametersTruncated":false,
                  "directParameters":$directParameters,
                  "presetNamesReady":true,
                  "presetNameCount":${presetNames.size},
                  "presetNamesTruncated":false,
                  "presetNames":${presetNames.joinToString(
                      prefix = "[\"",
                      postfix = "\"]",
                      separator = "\",\"",
                  )}
                }
            """),
        )
    }

    private fun JsonObject.issueCodes(): List<String> = getAsJsonArray("issues").map {
        it.asJsonObject.get("code").asString
    }

    private fun JsonObject.phaseActions(phase: String) = getAsJsonArray("phases")
        .map { it.asJsonObject }
        .single { it.get("phase").asString == phase }
        .getAsJsonArray("actions")
        .map { it.asJsonObject }

    private fun JsonObject.phaseActionTools(phase: String): List<String> = phaseActions(phase).map {
        it.get("tool").asString
    }

    private fun JsonObject.actionTools(name: String): List<String> = getAsJsonArray(name).map {
        it.asJsonObject.get("tool").asString
    }
}
