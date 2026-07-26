package dev.codex.bitwig.bridge.protocol

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ObservationHistoryTest {
    @Test
    fun `VU history uses monotonic sequences and evicts oldest frames`() {
        val history = BoundedVuMeterHistory(capacity = 2, range = 128, sampleIntervalMilliseconds = 100)
        val level = VuMeterLevelSnapshot(ready = true, peakLeft = 100)
        val track = VuMeterChannelSnapshot(0, "track-piano", "Piano", level)

        assertEquals(1, history.append(100, null, listOf(track)).sequence)
        assertEquals(2, history.append(200, null, listOf(track)).sequence)
        assertEquals(3, history.append(300, null, listOf(track)).sequence)

        val snapshot = history.snapshot(350)
        assertTrue(snapshot.ready)
        assertEquals(2, snapshot.oldestAvailableSequence)
        assertEquals(3, snapshot.latestSequence)
        assertEquals(1, snapshot.framesDropped)
        assertEquals(listOf(2L, 3L), snapshot.frames.map { it.sequence })
        assertEquals(350, snapshot.extensionUptimeMilliseconds)
    }

    @Test
    fun `Send target feed revisions survive bounded eviction`() {
        val feed = BoundedSendTargetChangeFeed(capacity = 2)
        val reverb = SendTargetIdentitySnapshot("Reverb", 0.4f, 0.2f, 0.8f)
        val longVerb = reverb.copy(name = "Long Verb")

        assertEquals(1, feed.record(100, "target_observed", 0, "track-piano", "Piano", 0, null, reverb))
        assertEquals(2, feed.record(200, "target_changed", 0, "track-piano", "Piano", 0, reverb, longVerb))
        assertEquals(3, feed.record(300, "removed", 0, "track-piano", "Piano", 0, longVerb, null))

        val snapshot = feed.snapshot(350)
        assertEquals(2, snapshot.oldestAvailableRevision)
        assertEquals(3, snapshot.latestRevision)
        assertEquals(1, snapshot.changesDropped)
        assertEquals(listOf("target_changed", "removed"), snapshot.changes.map { it.kind })
        assertEquals(350, snapshot.extensionUptimeMilliseconds)
    }

    @Test
    fun `Project change feed coalesces domains and preserves observation revisions`() {
        val feed = BoundedProjectChangeFeed(capacity = 2, coalescingIntervalMilliseconds = 500)

        assertEquals(
            1,
            feed.record(
                observedAtMilliseconds = 100,
                sourceObservationRevision = 8,
                kind = "baseline_observed",
                domains = listOf("transport", "project", "project"),
                projectName = "Song",
                totalTrackCount = 2,
                totalSceneCount = 4,
                trackScrollPosition = 0,
                sceneScrollPosition = 0,
                recommendedRefreshTools = listOf("bitwig_get_project", "bitwig_get_transport"),
            ),
        )
        feed.record(200, 12, "snapshot_changed", listOf("mixer_routing"), "Song", 2, 4, 0, 0,
            listOf("bitwig_get_project"))
        feed.record(300, 15, "snapshot_changed", listOf("selected_clips"), "Song", 2, 4, 0, 0,
            listOf("bitwig_get_selected_clips"))

        val snapshot = feed.snapshot(extensionUptimeMilliseconds = 350, currentObservationRevision = 18)
        assertEquals(2, snapshot.oldestAvailableRevision)
        assertEquals(3, snapshot.latestRevision)
        assertEquals(1, snapshot.changesDropped)
        assertEquals(18, snapshot.currentObservationRevision)
        assertEquals(500, snapshot.coalescingIntervalMilliseconds)
        assertEquals(listOf("mixer_routing", "selected_clips"), snapshot.changes.flatMap { it.domains })
        assertEquals(15, snapshot.changes.last().sourceObservationRevision)
    }
}
