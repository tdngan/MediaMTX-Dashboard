package vn.id.tdngan.mediamtxdashboard.data.remote

import vn.id.tdngan.mediamtxdashboard.data.model.PathRuntimeItem
import vn.id.tdngan.mediamtxdashboard.data.model.TelemetryAggregate

/**
 * Computes real-time RX/TX bitrates (bits per second) from cumulative MediaMTX byte counters
 * across polling intervals and keeps bounded sparkline history per path and globally.
 */
class BitrateCalculator(private val maxSamples: Int = 24) {
    private data class CounterSample(
        val bytesReceived: Long,
        val bytesSent: Long,
        val timestampMs: Long,
    )

    private val previousByPath = mutableMapOf<String, CounterSample>()
    private val historyByPath = mutableMapOf<String, MutableList<Float>>()
    private val globalRxHistory = mutableListOf<Float>()
    private val globalTxHistory = mutableListOf<Float>()

    fun reset() {
        previousByPath.clear()
        historyByPath.clear()
        globalRxHistory.clear()
        globalTxHistory.clear()
    }

    fun enrich(
        items: List<PathRuntimeItem>,
        timestampMs: Long = System.currentTimeMillis(),
    ): Pair<List<PathRuntimeItem>, TelemetryAggregate> {
        val activeNames = items.mapTo(mutableSetOf()) { it.name }
        previousByPath.keys.retainAll(activeNames)
        historyByPath.keys.retainAll(activeNames)

        var sumRxBps = 0.0
        var sumTxBps = 0.0
        var sumBytesRx = 0L
        var sumBytesTx = 0L
        var sumViewers = 0
        var readyCount = 0

        val enriched = items.map { item ->
            sumBytesRx += item.bytesReceived
            sumBytesTx += item.bytesSent
            sumViewers += item.viewerCount
            if (item.ready) readyCount++

            val prev = previousByPath[item.name]
            val dtSec = if (prev != null) (timestampMs - prev.timestampMs) / 1000.0 else 0.0

            val rxBps = if (prev != null && dtSec > 0.15 && item.bytesReceived >= prev.bytesReceived) {
                ((item.bytesReceived - prev.bytesReceived) * 8.0) / dtSec
            } else {
                0.0
            }
            val txBps = if (prev != null && dtSec > 0.15 && item.bytesSent >= prev.bytesSent) {
                ((item.bytesSent - prev.bytesSent) * 8.0) / dtSec
            } else {
                0.0
            }

            previousByPath[item.name] = CounterSample(item.bytesReceived, item.bytesSent, timestampMs)

            val history = historyByPath.getOrPut(item.name) { mutableListOf() }
            if (prev != null && dtSec > 0.15) {
                history.add((rxBps / 1000.0).toFloat())
                while (history.size > maxSamples) history.removeAt(0)
            }

            sumRxBps += rxBps
            sumTxBps += txBps

            item.copy(
                rxBitrateBps = rxBps,
                txBitrateBps = txBps,
                bitrateHistory = history.toList(),
            )
        }

        if (items.isNotEmpty() || globalRxHistory.isNotEmpty()) {
            globalRxHistory.add((sumRxBps / 1000.0).toFloat())
            globalTxHistory.add((sumTxBps / 1000.0).toFloat())
            while (globalRxHistory.size > maxSamples) globalRxHistory.removeAt(0)
            while (globalTxHistory.size > maxSamples) globalTxHistory.removeAt(0)
        }

        val aggregate = TelemetryAggregate(
            totalPaths = enriched.size,
            activePaths = readyCount,
            totalViewers = sumViewers,
            totalRxBitrateBps = sumRxBps,
            totalTxBitrateBps = sumTxBps,
            totalBytesReceived = sumBytesRx,
            totalBytesSent = sumBytesTx,
            rxHistory = globalRxHistory.toList(),
            txHistory = globalTxHistory.toList(),
        )
        return enriched to aggregate
    }
}
