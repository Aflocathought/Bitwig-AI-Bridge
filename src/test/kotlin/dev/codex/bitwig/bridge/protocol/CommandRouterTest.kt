package dev.codex.bitwig.bridge.protocol

import com.google.gson.JsonParser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommandRouterTest {
    private val transportCommands = RecordingTransportCommands()
    private val clipCommands = RecordingClipCommands()
    private val projectCommands = RecordingProjectCommands()
    private val projectSnapshot = ProjectSnapshot(
        ready = true,
        totalTrackCount = 2,
        totalSceneCount = 8,
        trackCapacity = 64,
        sceneCapacity = 128,
        tracks = listOf(
            ProjectTrackSnapshot(
                index = 0,
                position = 0,
                name = "Piano",
                trackType = "Instrument",
                canHoldNoteData = true,
                primaryDeviceExists = true,
                primaryDeviceName = "Polymer",
                primaryDevicePresetName = "Soft Piano",
                primaryDeviceType = "INSTRUMENT",
                launcherPatternCount = 1,
                launcherPatterns = listOf(LauncherPatternSnapshot(2, "Verse")),
                launcherPatternsTruncated = false,
                deviceCount = 2,
                deviceCapacity = 16,
                devices = listOf(
                    ProjectDeviceSnapshot(0, "Humanize", "init", "note-effect"),
                    ProjectDeviceSnapshot(1, "Kontakt 8", "Grand Piano", "instrument"),
                ),
                instrumentDevices = listOf(
                    ProjectDeviceSnapshot(1, "Kontakt 8", "Grand Piano", "instrument"),
                ),
            ),
        ),
    )
    private val router = CommandRouter(
        transportSnapshot = { TransportSnapshot(true, false, 128.0, 16.5) },
        transportCommands = transportCommands,
        clipSelectionSnapshot = {
            ClipSelectionSnapshot(
                launcherExists = true,
                arrangerExists = false,
                launcherTrackIndex = 0,
                launcherSceneIndex = 2,
            )
        },
        clipCommands = clipCommands,
        projectSnapshot = { projectSnapshot },
        projectCommands = projectCommands,
    )

    @Test
    fun `ping returns service information`() {
        val response = parse(router.handle("""{"id":"one","method":"ping"}"""))
        assertTrue(response.get("ok").asBoolean)
        assertEquals("one", response.get("id").asString)
        assertEquals("0.5.0", response.getAsJsonObject("result").get("version").asString)
    }

    @Test
    fun `transport returns latest snapshot`() {
        val result = parse(router.handle("""{"id":2,"method":"get_transport"}""")).getAsJsonObject("result")
        assertTrue(result.get("playing").asBoolean)
        assertFalse(result.get("recording").asBoolean)
        assertEquals(128.0, result.get("tempo").asDouble)
        assertEquals(16.5, result.get("positionBeats").asDouble)
    }

    @Test
    fun `selected clips reports cursor target coordinates`() {
        val result = parse(router.handle("""{"id":3,"method":"get_selected_clips"}""")).getAsJsonObject("result")
        assertTrue(result.get("launcherExists").asBoolean)
        assertFalse(result.get("arrangerExists").asBoolean)
        assertEquals(0, result.get("launcherTrackIndex").asInt)
        assertEquals(2, result.get("launcherSceneIndex").asInt)
    }

    @Test
    fun `project tracks include instruments presets and launcher patterns`() {
        val result = parse(router.handle("""{"id":4,"method":"get_project_tracks"}""")).getAsJsonObject("result")
        assertTrue(result.get("ready").asBoolean)
        assertEquals(2, result.get("totalTrackCount").asInt)
        assertFalse(result.get("arrangerClipEnumerationSupported").asBoolean)
        val piano = result.getAsJsonArray("tracks")[0].asJsonObject
        assertEquals("Piano", piano.get("name").asString)
        assertEquals("Instrument", piano.get("trackType").asString)
        assertEquals("Soft Piano", piano.get("primaryDevicePresetName").asString)
        assertEquals("Kontakt 8", piano.getAsJsonArray("instrumentDevices")[0].asJsonObject.get("name").asString)
        assertEquals("Grand Piano", piano.getAsJsonArray("instrumentDevices")[0].asJsonObject.get("presetName").asString)
        assertEquals(1, piano.get("launcherPatternCount").asInt)
        assertEquals(2, piano.getAsJsonArray("launcherPatterns")[0].asJsonObject.get("sceneIndex").asInt)
    }

    @Test
    fun `prepares existing or newly created launcher clips by coordinates`() {
        val existing = parse(router.handle(
            """{"id":5,"method":"launcher_prepare_clip","params":{"trackIndex":0,"sceneIndex":2}}""",
        ))
        assertTrue(existing.get("ok").asBoolean)
        assertFalse(existing.getAsJsonObject("result").get("created").asBoolean)
        assertEquals(LauncherClipTargetRequest(0, 2, false, 4), projectCommands.lastRequest)

        val empty = parse(router.handle(
            """{"id":6,"method":"launcher_prepare_clip","params":{"trackIndex":0,"sceneIndex":3}}""",
        ))
        assertFalse(empty.get("ok").asBoolean)
        assertEquals("invalid_state", empty.getAsJsonObject("error").get("code").asString)

        val create = parse(router.handle(
            """{"id":7,"method":"launcher_prepare_clip","params":{"trackIndex":0,"sceneIndex":3,"createIfMissing":true,"clipLengthBeats":8}}""",
        ))
        assertTrue(create.get("ok").asBoolean)
        assertTrue(create.getAsJsonObject("result").get("created").asBoolean)
        assertEquals(LauncherClipTargetRequest(0, 3, true, 8), projectCommands.lastRequest)
    }

    @Test
    fun `executes validated transport commands`() {
        assertTrue(parse(router.handle("""{"id":8,"method":"transport_play"}""")).get("ok").asBoolean)
        assertTrue(parse(router.handle("""{"id":9,"method":"transport_stop"}""")).get("ok").asBoolean)
        assertTrue(parse(router.handle("""{"id":10,"method":"transport_set_tempo","params":{"bpm":129.5}}""")).get("ok").asBoolean)
        assertTrue(parse(router.handle("""{"id":11,"method":"transport_set_position","params":{"positionBeats":32.0}}""")).get("ok").asBoolean)
        assertEquals(1, transportCommands.playCount)
        assertEquals(1, transportCommands.stopCount)
        assertEquals(129.5, transportCommands.tempo)
        assertEquals(32.0, transportCommands.positionBeats)
    }

    @Test
    fun `parses compact note tuples and defaults`() {
        val response = parse(router.handle(
            """{"id":12,"method":"clip_write_notes","params":{"target":"launcher","stepSizeBeats":0.25,"replaceExisting":true,"defaultVelocity":96,"defaultChannel":2,"notes":[[0,60,0.5],[0.25,64,0.25,110,3]]}}""",
        ))
        assertTrue(response.get("ok").asBoolean)
        val request = clipCommands.lastRequest!!
        assertEquals(ClipTarget.LAUNCHER, request.target)
        assertEquals(0.25, request.stepSizeBeats)
        assertTrue(request.replaceExisting)
        assertEquals(
            listOf(
                MidiNoteEvent(step = 0, pitch = 60, velocity = 96, durationBeats = 0.5, channel = 2),
                MidiNoteEvent(step = 1, pitch = 64, velocity = 110, durationBeats = 0.25, channel = 3),
            ),
            request.notes,
        )
        assertEquals(2, response.getAsJsonObject("result").get("noteCount").asInt)
    }

    @Test
    fun `rejects unsafe transport and note values`() {
        val tempo = parse(router.handle("""{"id":13,"method":"transport_set_tempo","params":{"bpm":10}}"""))
        val position = parse(router.handle("""{"id":14,"method":"transport_set_position","params":{"positionBeats":-1}}"""))
        val note = parse(router.handle(
            """{"id":15,"method":"clip_write_notes","params":{"target":"launcher","stepSizeBeats":0.25,"notes":[[0.1,60,0.5]]}}""",
        ))
        assertFalse(tempo.get("ok").asBoolean)
        assertEquals("invalid_params", tempo.getAsJsonObject("error").get("code").asString)
        assertFalse(position.get("ok").asBoolean)
        assertEquals("invalid_params", position.getAsJsonObject("error").get("code").asString)
        assertFalse(note.get("ok").asBoolean)
        assertEquals("invalid_params", note.getAsJsonObject("error").get("code").asString)
        assertNull(transportCommands.tempo)
        assertNull(transportCommands.positionBeats)
        assertNull(clipCommands.lastRequest)
    }

    @Test
    fun `rejects note writes when target clip is not selected`() {
        val noSelectionRouter = CommandRouter(
            transportSnapshot = { TransportSnapshot() },
            clipSelectionSnapshot = { ClipSelectionSnapshot() },
            clipCommands = clipCommands,
        )
        val response = parse(noSelectionRouter.handle(
            """{"id":16,"method":"clip_write_notes","params":{"target":"arranger","stepSizeBeats":0.25,"notes":[[0,60,1]]}}""",
        ))
        assertFalse(response.get("ok").asBoolean)
        assertEquals("invalid_state", response.getAsJsonObject("error").get("code").asString)
        assertNull(clipCommands.lastRequest)
    }

    @Test
    fun `unknown methods return structured errors`() {
        val response = parse(router.handle("""{"id":17,"method":"missing"}"""))
        assertFalse(response.get("ok").asBoolean)
        assertEquals("method_not_found", response.getAsJsonObject("error").get("code").asString)
    }

    private fun parse(json: String) = JsonParser.parseString(json).asJsonObject

    private class RecordingTransportCommands : TransportCommands {
        var playCount = 0
        var stopCount = 0
        var tempo: Double? = null
        var positionBeats: Double? = null
        override fun play() { playCount++ }
        override fun stop() { stopCount++ }
        override fun setTempo(bpm: Double) { tempo = bpm }
        override fun setPosition(positionBeats: Double) { this.positionBeats = positionBeats }
    }

    private class RecordingClipCommands : ClipCommands {
        var lastRequest: ClipWriteRequest? = null
        override fun writeNotes(request: ClipWriteRequest) {
            lastRequest = request
        }
    }

    private class RecordingProjectCommands : ProjectCommands {
        var lastRequest: LauncherClipTargetRequest? = null
        override fun prepareLauncherClip(request: LauncherClipTargetRequest) {
            lastRequest = request
        }
    }
}

