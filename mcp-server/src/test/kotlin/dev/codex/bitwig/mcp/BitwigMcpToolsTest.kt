package dev.codex.bitwig.mcp

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BitwigMcpToolsTest {
    @Test
    fun `publishes transport project and clip safety annotations`() {
        val tools = bitwigTools(BitwigBridgeClient(host = "127.0.0.1", port = 1)).map { it.tool() }
        assertEquals(11, tools.size)
        assertTrue(tools.first { it.name() == "bitwig_get_transport" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_get_project_tracks" }.annotations().readOnlyHint())
        assertTrue(tools.first { it.name() == "bitwig_get_selected_clips" }.annotations().readOnlyHint())

        val prepareClip = tools.first { it.name() == "bitwig_prepare_launcher_clip" }
        assertFalse(prepareClip.annotations().readOnlyHint())
        assertFalse(prepareClip.annotations().destructiveHint())
        assertTrue(prepareClip.annotations().idempotentHint())

        val transportWrites = tools.filter { it.name().startsWith("bitwig_transport_") }
        assertEquals(4, transportWrites.size)
        transportWrites.forEach {
            assertFalse(it.annotations().readOnlyHint())
            assertFalse(it.annotations().destructiveHint())
            assertTrue(it.annotations().idempotentHint())
        }

        val clipWrite = tools.first { it.name() == "bitwig_write_note_clip" }
        assertFalse(clipWrite.annotations().readOnlyHint())
        assertTrue(clipWrite.annotations().destructiveHint())
        assertTrue(clipWrite.annotations().idempotentHint())
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun `publishes launcher target and compact note schemas`() {
        val tools = bitwigTools(BitwigBridgeClient(host = "127.0.0.1", port = 1)).map { it.tool() }
        val tempo = tools.first { it.name() == "bitwig_transport_set_tempo" }
        assertEquals(listOf("bpm"), tempo.inputSchema()["required"])

        val prepareClip = tools.first { it.name() == "bitwig_prepare_launcher_clip" }
        assertEquals(listOf("trackIndex", "sceneIndex"), prepareClip.inputSchema()["required"])
        val prepareProperties = prepareClip.inputSchema()["properties"] as Map<String, Any>
        assertEquals(63, (prepareProperties.getValue("trackIndex") as Map<String, Any>)["maximum"])
        assertEquals(127, (prepareProperties.getValue("sceneIndex") as Map<String, Any>)["maximum"])

        val clipWrite = tools.first { it.name() == "bitwig_write_note_clip" }
        assertEquals(listOf("target", "stepSizeBeats", "notes"), clipWrite.inputSchema()["required"])
        val properties = clipWrite.inputSchema()["properties"] as Map<String, Any>
        val notes = properties.getValue("notes") as Map<String, Any>
        assertEquals(2_048, notes["maxItems"])
        val tuple = notes.getValue("items") as Map<String, Any>
        assertEquals(3, tuple["minItems"])
        assertEquals(5, tuple["maxItems"])
    }
}
