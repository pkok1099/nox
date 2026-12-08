package com.onlasdan.nox.ui.viewmodel

import com.onlasdan.nox.data.local.NetworkLogEntry
import com.onlasdan.nox.data.local.SniffedResource
import com.onlasdan.nox.data.repository.NoxRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val NETWORK_LOG_BUFFER_CAPACITY = 250
private const val SNIFFED_BUFFER_CAPACITY = 150
private const val NETWORK_FLUSH_DELAY_MS = 250L

/**
 * A snapshot of pending network log data taken under the network lock.
 */
internal data class NetworkFlushSnapshot(
    val logs: List<NetworkLogEntry>?,
    val sniffed: List<SniffedResource>?,
    val blockedDelta: Long,
    val tabDeltas: Map<Long, Int>,
)

/**
 * Buffers network log entries, sniffed resources and blocked-count deltas
 * under one lock and flushes them to the exposed flows. The lock and the
 * mutable state stay exposed internally so the tab-close and page
 * lifecycle call sites can keep their synchronized blocks.
 */
internal class NetworkBufferHandler(
    private val repository: NoxRepository,
    private val scope: CoroutineScope,
    private val addBlockedSessionCount: (Int) -> Unit,
) {
    internal val networkLock = Any()
    internal val networkLogBuffer = ArrayDeque<NetworkLogEntry>(NETWORK_LOG_BUFFER_CAPACITY)
    internal val sniffedBuffer = ArrayDeque<SniffedResource>(SNIFFED_BUFFER_CAPACITY)
    internal var pendingBlockedDelta: Long = 0L
    internal val pendingTabBlockedDelta = mutableMapOf<Long, Int>()
    internal var networkDirty: Boolean = false
    internal var sniffedDirty: Boolean = false
    private var networkFlushJob: Job? = null

    internal val networkLogsState = MutableStateFlow<List<NetworkLogEntry>>(emptyList())
    internal val sniffedResourcesState = MutableStateFlow<List<SniffedResource>>(emptyList())
    internal val tabBlockedCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())

    /**
     * The current network logs as a flow.
     */
    public val networkLogs: StateFlow<List<NetworkLogEntry>> = networkLogsState.asStateFlow()

    /**
     * The current sniffed resources as a flow.
     */
    public val sniffedResources: StateFlow<List<SniffedResource>> = sniffedResourcesState.asStateFlow()

    public fun scheduleNetworkFlush() {
        if (networkFlushJob?.isActive == true) {
            return
        }
        networkFlushJob =
            scope.launch {
                delay(NETWORK_FLUSH_DELAY_MS)
                flushNetworkBuffers()
            }
    }

    /**
     * Takes the pending network log snapshot and clears its dirty flag.
     */
    private fun takeNetworkLogSnapshotLocked(): List<NetworkLogEntry>? {
        if (!networkDirty) {
            return null
        }
        networkDirty = false
        return networkLogBuffer.toList()
    }

    /**
     * Takes the pending sniffed resource snapshot and clears its dirty flag.
     */
    private fun takeSniffedSnapshotLocked(): List<SniffedResource>? {
        if (!sniffedDirty) {
            return null
        }
        sniffedDirty = false
        return sniffedBuffer.toList()
    }

    /**
     * Takes the pending per-tab blocked deltas and clears them.
     */
    private fun takeTabBlockedDeltasLocked(): Map<Long, Int> {
        if (pendingTabBlockedDelta.isEmpty()) {
            return emptyMap()
        }
        val copy = pendingTabBlockedDelta.toMap()
        pendingTabBlockedDelta.clear()
        return copy
    }

    /**
     * Takes the pending network log snapshot under the network lock.
     */
    private fun takeNetworkSnapshots(): NetworkFlushSnapshot =
        synchronized(networkLock) {
            val blockedDelta = pendingBlockedDelta
            pendingBlockedDelta = 0L
            NetworkFlushSnapshot(
                logs = takeNetworkLogSnapshotLocked(),
                sniffed = takeSniffedSnapshotLocked(),
                blockedDelta = blockedDelta,
                tabDeltas = takeTabBlockedDeltasLocked(),
            )
        }

    /**
     * Applies a blocked count delta to the session and per-tab counts.
     * @param blockedDelta the blocked count delta.
     * @param tabDeltas the per-tab blocked deltas.
     */
    private fun applyBlockedDelta(blockedDelta: Long, tabDeltas: Map<Long, Int>) {
        addBlockedSessionCount(blockedDelta.toInt())
        if (tabDeltas.isNotEmpty()) {
            val updatedMap = tabBlockedCounts.value.toMutableMap()
            tabDeltas.forEach { (tid, delta) ->
                updatedMap[tid] = (updatedMap[tid] ?: 0) + delta
            }
            tabBlockedCounts.value = updatedMap
        }
        scope.launch { repository.incrementAdsBlocked(blockedDelta) }
    }

    private fun flushNetworkBuffers() {
        val snapshot = takeNetworkSnapshots()
        if (snapshot.logs != null) {
            networkLogsState.value = snapshot.logs
        }
        if (snapshot.sniffed != null) {
            sniffedResourcesState.value = snapshot.sniffed
        }
        if (snapshot.blockedDelta > 0L) {
            applyBlockedDelta(snapshot.blockedDelta, snapshot.tabDeltas)
        }
    }

    /**
     * Buffers a network log entry and records its blocked delta.
     * @param entry the network log entry.
     */
    public fun bufferNetworkEntry(entry: NetworkLogEntry) {
        synchronized(networkLock) {
            networkLogBuffer.addFirst(entry)
            if (networkLogBuffer.size > NETWORK_LOG_BUFFER_CAPACITY) {
                networkLogBuffer.removeLast()
            }
            networkDirty = true
            if (entry.blocked) {
                pendingBlockedDelta += 1L
                pendingTabBlockedDelta[entry.tabId] = (pendingTabBlockedDelta[entry.tabId] ?: 0) + 1
            }
        }
    }

    /**
     * Buffers a sniffed resource and trims the buffer to its capacity.
     * @param item the sniffed resource.
     */
    public fun bufferSniffedResource(item: SniffedResource) {
        sniffedBuffer.addFirst(item)
        if (sniffedBuffer.size > SNIFFED_BUFFER_CAPACITY) {
            sniffedBuffer.removeLast()
        }
        sniffedDirty = true
    }
}
