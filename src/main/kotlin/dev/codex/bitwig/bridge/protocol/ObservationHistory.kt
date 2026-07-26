package dev.codex.bitwig.bridge.protocol

data class VuMeterLevelSnapshot(
    val ready: Boolean = false,
    val peakLeft: Int = 0,
    val peakRight: Int = 0,
    val rmsLeft: Int = 0,
    val rmsRight: Int = 0,
    val peakLeftNormalized: Double = 0.0,
    val peakRightNormalized: Double = 0.0,
    val rmsLeftNormalized: Double = 0.0,
    val rmsRightNormalized: Double = 0.0,
)

data class VuMeterChannelSnapshot(
    val observedBankIndex: Int? = null,
    val channelId: String = "",
    val name: String = "",
    val level: VuMeterLevelSnapshot = VuMeterLevelSnapshot(),
)

data class VuMeterFrameSnapshot(
    val sequence: Long,
    val capturedAtMilliseconds: Long,
    val master: VuMeterChannelSnapshot? = null,
    val tracks: List<VuMeterChannelSnapshot> = emptyList(),
)

data class VuMeterHistorySnapshot(
    val ready: Boolean = false,
    val range: Int = 128,
    val sampleIntervalMilliseconds: Long = 100,
    val capacity: Int = 0,
    val extensionUptimeMilliseconds: Long = 0,
    val oldestAvailableSequence: Long? = null,
    val latestSequence: Long = 0,
    val framesDropped: Long = 0,
    val frames: List<VuMeterFrameSnapshot> = emptyList(),
)

class BoundedVuMeterHistory(
    private val capacity: Int,
    private val range: Int,
    private val sampleIntervalMilliseconds: Long,
) {
    private val frames = ArrayDeque<VuMeterFrameSnapshot>()
    private var latestSequence = 0L
    private var framesDropped = 0L

    init {
        require(capacity > 0) { "capacity must be positive" }
        require(range > 1) { "range must be greater than one" }
        require(sampleIntervalMilliseconds > 0) { "sampleIntervalMilliseconds must be positive" }
    }

    @Synchronized
    fun append(
        capturedAtMilliseconds: Long,
        master: VuMeterChannelSnapshot?,
        tracks: List<VuMeterChannelSnapshot>,
    ): VuMeterFrameSnapshot {
        require(capturedAtMilliseconds >= 0) { "capturedAtMilliseconds must not be negative" }
        latestSequence++
        if (frames.size == capacity) {
            frames.removeFirst()
            framesDropped++
        }
        return VuMeterFrameSnapshot(
            sequence = latestSequence,
            capturedAtMilliseconds = capturedAtMilliseconds,
            master = master,
            tracks = tracks.toList(),
        ).also(frames::addLast)
    }

    @Synchronized
    fun snapshot(extensionUptimeMilliseconds: Long): VuMeterHistorySnapshot = VuMeterHistorySnapshot(
        ready = frames.isNotEmpty(),
        range = range,
        sampleIntervalMilliseconds = sampleIntervalMilliseconds,
        capacity = capacity,
        extensionUptimeMilliseconds = extensionUptimeMilliseconds.coerceAtLeast(0),
        oldestAvailableSequence = frames.firstOrNull()?.sequence,
        latestSequence = latestSequence,
        framesDropped = framesDropped,
        frames = frames.toList(),
    )
}

data class SendTargetIdentitySnapshot(
    val name: String,
    val colorRed: Float,
    val colorGreen: Float,
    val colorBlue: Float,
)

data class SendTargetChangeSnapshot(
    val revision: Long,
    val observedAtMilliseconds: Long,
    val kind: String,
    val trackIndex: Int,
    val trackChannelId: String,
    val trackName: String,
    val sendIndex: Int,
    val previous: SendTargetIdentitySnapshot? = null,
    val current: SendTargetIdentitySnapshot? = null,
)

data class SendTargetChangeFeedSnapshot(
    val capacity: Int = 0,
    val extensionUptimeMilliseconds: Long = 0,
    val oldestAvailableRevision: Long? = null,
    val latestRevision: Long = 0,
    val changesDropped: Long = 0,
    val changes: List<SendTargetChangeSnapshot> = emptyList(),
)

class BoundedSendTargetChangeFeed(private val capacity: Int) {
    private val changes = ArrayDeque<SendTargetChangeSnapshot>()
    private var latestRevision = 0L
    private var changesDropped = 0L

    init {
        require(capacity > 0) { "capacity must be positive" }
    }

    @Synchronized
    fun record(
        observedAtMilliseconds: Long,
        kind: String,
        trackIndex: Int,
        trackChannelId: String,
        trackName: String,
        sendIndex: Int,
        previous: SendTargetIdentitySnapshot?,
        current: SendTargetIdentitySnapshot?,
    ): Long {
        require(observedAtMilliseconds >= 0) { "observedAtMilliseconds must not be negative" }
        require(kind.isNotBlank()) { "kind must not be blank" }
        latestRevision++
        if (changes.size == capacity) {
            changes.removeFirst()
            changesDropped++
        }
        changes.addLast(
            SendTargetChangeSnapshot(
                revision = latestRevision,
                observedAtMilliseconds = observedAtMilliseconds,
                kind = kind,
                trackIndex = trackIndex,
                trackChannelId = trackChannelId,
                trackName = trackName,
                sendIndex = sendIndex,
                previous = previous,
                current = current,
            ),
        )
        return latestRevision
    }

    @Synchronized
    fun latestRevision(): Long = latestRevision

    @Synchronized
    fun snapshot(extensionUptimeMilliseconds: Long = 0): SendTargetChangeFeedSnapshot = SendTargetChangeFeedSnapshot(
        capacity = capacity,
        extensionUptimeMilliseconds = extensionUptimeMilliseconds.coerceAtLeast(0),
        oldestAvailableRevision = changes.firstOrNull()?.revision,
        latestRevision = latestRevision,
        changesDropped = changesDropped,
        changes = changes.toList(),
    )
}

data class ProjectChangeSnapshot(
    val revision: Long,
    val observedAtMilliseconds: Long,
    val sourceObservationRevision: Long,
    val kind: String,
    val domains: List<String>,
    val projectName: String,
    val totalTrackCount: Int,
    val totalSceneCount: Int,
    val trackScrollPosition: Int,
    val sceneScrollPosition: Int,
    val recommendedRefreshTools: List<String>,
    val coalesced: Boolean = true,
)

data class ProjectChangeFeedSnapshot(
    val capacity: Int = 0,
    val coalescingIntervalMilliseconds: Long = 0,
    val extensionUptimeMilliseconds: Long = 0,
    val currentObservationRevision: Long = 0,
    val oldestAvailableRevision: Long? = null,
    val latestRevision: Long = 0,
    val changesDropped: Long = 0,
    val changes: List<ProjectChangeSnapshot> = emptyList(),
)

class BoundedProjectChangeFeed(
    private val capacity: Int,
    private val coalescingIntervalMilliseconds: Long,
) {
    private val changes = ArrayDeque<ProjectChangeSnapshot>()
    private var latestRevision = 0L
    private var changesDropped = 0L

    init {
        require(capacity > 0) { "capacity must be positive" }
        require(coalescingIntervalMilliseconds > 0) {
            "coalescingIntervalMilliseconds must be positive"
        }
    }

    @Synchronized
    fun record(
        observedAtMilliseconds: Long,
        sourceObservationRevision: Long,
        kind: String,
        domains: Collection<String>,
        projectName: String,
        totalTrackCount: Int,
        totalSceneCount: Int,
        trackScrollPosition: Int,
        sceneScrollPosition: Int,
        recommendedRefreshTools: Collection<String>,
    ): Long {
        require(observedAtMilliseconds >= 0) { "observedAtMilliseconds must not be negative" }
        require(sourceObservationRevision >= 0) { "sourceObservationRevision must not be negative" }
        require(kind.isNotBlank()) { "kind must not be blank" }
        require(domains.isNotEmpty()) { "domains must not be empty" }
        require(domains.all(String::isNotBlank)) { "domains must not contain blank values" }
        require(totalTrackCount >= 0) { "totalTrackCount must not be negative" }
        require(totalSceneCount >= 0) { "totalSceneCount must not be negative" }
        require(trackScrollPosition >= 0) { "trackScrollPosition must not be negative" }
        require(sceneScrollPosition >= 0) { "sceneScrollPosition must not be negative" }
        require(recommendedRefreshTools.isNotEmpty()) { "recommendedRefreshTools must not be empty" }
        require(recommendedRefreshTools.all(String::isNotBlank)) {
            "recommendedRefreshTools must not contain blank values"
        }
        latestRevision++
        if (changes.size == capacity) {
            changes.removeFirst()
            changesDropped++
        }
        changes.addLast(
            ProjectChangeSnapshot(
                revision = latestRevision,
                observedAtMilliseconds = observedAtMilliseconds,
                sourceObservationRevision = sourceObservationRevision,
                kind = kind,
                domains = domains.toSortedSet().toList(),
                projectName = projectName,
                totalTrackCount = totalTrackCount,
                totalSceneCount = totalSceneCount,
                trackScrollPosition = trackScrollPosition,
                sceneScrollPosition = sceneScrollPosition,
                recommendedRefreshTools = recommendedRefreshTools.distinct(),
            ),
        )
        return latestRevision
    }

    @Synchronized
    fun latestRevision(): Long = latestRevision

    @Synchronized
    fun snapshot(
        extensionUptimeMilliseconds: Long = 0,
        currentObservationRevision: Long = 0,
    ): ProjectChangeFeedSnapshot = ProjectChangeFeedSnapshot(
        capacity = capacity,
        coalescingIntervalMilliseconds = coalescingIntervalMilliseconds,
        extensionUptimeMilliseconds = extensionUptimeMilliseconds.coerceAtLeast(0),
        currentObservationRevision = currentObservationRevision.coerceAtLeast(0),
        oldestAvailableRevision = changes.firstOrNull()?.revision,
        latestRevision = latestRevision,
        changesDropped = changesDropped,
        changes = changes.toList(),
    )
}
