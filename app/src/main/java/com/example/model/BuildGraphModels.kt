package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.NoteAmberBg
import com.example.ui.theme.NoteAmberBorder
import com.example.ui.theme.NoteCyanBg
import com.example.ui.theme.NoteCyanBorder
import com.example.ui.theme.NoteLimeBg
import com.example.ui.theme.NoteLimeBorder
import com.example.ui.theme.NotePinkBg
import com.example.ui.theme.NotePinkBorder
import com.example.ui.theme.StatusCached
import com.example.ui.theme.StatusFailed
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusRunning
import com.example.ui.theme.StatusSuccess
import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min

@Serializable
enum class BuildTaskStatus(
    val label: String,
    val styleHint: String
) {
    PENDING("Pending", "Dashed border"),
    RUNNING("Running", "Pulsing ring"),
    CACHED("Cached", "Double border"),
    SUCCESS("Success", "Solid border"),
    FAILED("Failed", "Alert glow");

    val color: Color
        get() = when (this) {
            PENDING -> StatusPending
            RUNNING -> StatusRunning
            CACHED -> StatusCached
            SUCCESS -> StatusSuccess
            FAILED -> StatusFailed
        }
}

@Serializable
enum class CacheStatus(val label: String) {
    REMOTE_HIT("Remote Hit"),
    LOCAL_HIT("Local Hit"),
    MISS("Cache Miss"),
    DISABLED("No Cache")
}

@Serializable
enum class LogLevel(val label: String) {
    INFO("INFO"),
    CACHE("CACHE"),
    WARN("WARN"),
    ERROR("ERROR")
}

@Serializable
data class TaskLogEntry(
    val timestamp: String,
    val level: LogLevel,
    val message: String
)

@Serializable
data class BuildTaskNode(
    val id: String,
    val packageName: String,
    val taskName: String,
    val script: String,
    val status: BuildTaskStatus,
    val durationMs: Long,
    val startOffsetMs: Long,
    val cacheStatus: CacheStatus,
    val cacheHash: String,
    val savedMs: Long,
    val cpuPercent: Int,
    val memoryMb: Int,
    val inputFilesCount: Int,
    val outputSizeKb: Int,
    val logs: List<TaskLogEntry>,
    val isCriticalPath: Boolean = false
) {
    val displayId: String get() = "$packageName#$taskName"
}

@Serializable
data class TaskLogExportPayload(
    val exportedAt: String,
    val taskId: String,
    val packageName: String,
    val taskName: String,
    val status: String,
    val durationMs: Long,
    val cacheStatus: String,
    val cacheHash: String,
    val savedMs: Long,
    val logs: List<TaskLogEntry>
)

@Serializable
data class BuildEdge(
    val upstreamId: String,
    val downstreamId: String
)

@Serializable
enum class BuildRunOutcome(val label: String) {
    PASSED("Passed"),
    FAILED("Failed")
}

@Serializable
data class BuildRunRecord(
    val buildNumber: Int,
    val commitSha: String,
    val branch: String,
    val timestampLabel: String,
    val totalDurationMs: Long,
    val outcome: BuildRunOutcome,
    val cacheHitRatePercent: Int,
    val taskDurationsMs: Map<String, Long>
)

@Serializable
enum class StickyNoteColor(val label: String) {
    AMBER("Amber"),
    CYAN("Cyan"),
    PINK("Pink"),
    LIME("Lime");

    val backgroundColor: Color
        get() = when (this) {
            AMBER -> NoteAmberBg
            CYAN -> NoteCyanBg
            PINK -> NotePinkBg
            LIME -> NoteLimeBg
        }

    val borderColor: Color
        get() = when (this) {
            AMBER -> NoteAmberBorder
            CYAN -> NoteCyanBorder
            PINK -> NotePinkBorder
            LIME -> NoteLimeBorder
        }
}

@Serializable
data class StickyNoteAnnotation(
    val id: String,
    val text: String,
    val graphX: Float,
    val graphY: Float,
    val color: StickyNoteColor = StickyNoteColor.AMBER
)

data class BuildGraphSnapshot(
    val runId: String,
    val buildNumber: Int,
    val repoName: String,
    val tasks: List<BuildTaskNode>,
    val edges: List<BuildEdge>,
    val recentBuilds: List<BuildRunRecord>,
    val defaultNotes: List<StickyNoteAnnotation>
)

data class PositionedBuildTask(
    val task: BuildTaskNode,
    val depth: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

data class BuildGraphLayout(
    val positionedTasks: List<PositionedBuildTask>,
    val edges: List<BuildEdge>,
    val upstreamMap: Map<String, List<String>>,
    val downstreamMap: Map<String, List<String>>,
    val boundsMinX: Float,
    val boundsMinY: Float,
    val boundsMaxX: Float,
    val boundsMaxY: Float,
    val totalBuildSpanMs: Long
)

data class DependencyPathResult(
    val selectedId: String,
    val upstreamNodeIds: Set<String>,
    val downstreamNodeIds: Set<String>,
    val upstreamEdgeKeys: Set<Pair<String, String>>,
    val downstreamEdgeKeys: Set<Pair<String, String>>
) {
    val allRelatedNodeIds: Set<String>
        get() = upstreamNodeIds + downstreamNodeIds + selectedId
}

object BuildGraphLayoutEngine {
    const val NODE_WIDTH = 196f
    const val NODE_HEIGHT = 82f
    private const val H_SPACING = 42f
    private const val V_SPACING = 136f

    fun layout(tasks: List<BuildTaskNode>, edges: List<BuildEdge>): BuildGraphLayout {
        val upstreamMap = mutableMapOf<String, MutableList<String>>()
        val downstreamMap = mutableMapOf<String, MutableList<String>>()
        for (edge in edges) {
            upstreamMap.getOrPut(edge.downstreamId) { mutableListOf() }.add(edge.upstreamId)
            downstreamMap.getOrPut(edge.upstreamId) { mutableListOf() }.add(edge.downstreamId)
        }

        val depths = mutableMapOf<String, Int>()
        val inDegree = tasks.associate { it.id to (upstreamMap[it.id]?.size ?: 0) }.toMutableMap()
        val queue = ArrayDeque<String>()
        tasks.forEach { t ->
            if ((inDegree[t.id] ?: 0) == 0) {
                depths[t.id] = 0
                queue.add(t.id)
            }
        }

        var guard = 0
        val maxGuard = max(64, tasks.size * (edges.size + 2))
        while (queue.isNotEmpty() && guard < maxGuard) {
            guard++
            val current = queue.removeFirst()
            val curDepth = depths[current] ?: 0
            for (next in downstreamMap[current].orEmpty()) {
                val nextDepth = max(depths[next] ?: 0, curDepth + 1)
                depths[next] = nextDepth
                inDegree[next] = (inDegree[next] ?: 1) - 1
                if ((inDegree[next] ?: 0) <= 0) {
                    queue.add(next)
                }
            }
        }
        tasks.forEach { depths.putIfAbsent(it.id, 0) }

        val grouped = tasks.groupBy { depths[it.id] ?: 0 }
        val sortedDepths = grouped.keys.sorted()

        val positioned = mutableListOf<PositionedBuildTask>()
        var minX = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE
        var currentY = 60f

        for (depth in sortedDepths) {
            val row = grouped[depth].orEmpty().sortedWith(compareBy({ it.startOffsetMs }, { it.displayId }))
            val totalWidth = row.size * NODE_WIDTH + max(0, row.size - 1) * H_SPACING
            var startX = -totalWidth / 2f
            for (task in row) {
                positioned.add(
                    PositionedBuildTask(
                        task = task,
                        depth = depth,
                        x = startX,
                        y = currentY,
                        width = NODE_WIDTH,
                        height = NODE_HEIGHT
                    )
                )
                minX = min(minX, startX)
                maxX = max(maxX, startX + NODE_WIDTH)
                startX += NODE_WIDTH + H_SPACING
            }
            currentY += V_SPACING
        }

        val totalSpan = tasks.maxOfOrNull { it.startOffsetMs + it.durationMs } ?: 1000L

        return BuildGraphLayout(
            positionedTasks = positioned,
            edges = edges,
            upstreamMap = upstreamMap,
            downstreamMap = downstreamMap,
            boundsMinX = if (minX == Float.MAX_VALUE) -200f else minX - 60f,
            boundsMinY = 0f,
            boundsMaxX = if (maxX == Float.MIN_VALUE) 200f else maxX + 60f,
            boundsMaxY = currentY + 40f,
            totalBuildSpanMs = totalSpan.coerceAtLeast(1000L)
        )
    }

    fun computeFullDependencyPath(
        selectedId: String?,
        layout: BuildGraphLayout
    ): DependencyPathResult? {
        if (selectedId == null) return null

        val upstreamNodes = mutableSetOf<String>()
        val upstreamEdges = mutableSetOf<Pair<String, String>>()
        val upQueue = ArrayDeque<String>()
        upQueue.add(selectedId)
        while (upQueue.isNotEmpty()) {
            val cur = upQueue.removeFirst()
            for (up in layout.upstreamMap[cur].orEmpty()) {
                upstreamEdges.add(up to cur)
                if (upstreamNodes.add(up)) {
                    upQueue.add(up)
                }
            }
        }

        val downstreamNodes = mutableSetOf<String>()
        val downstreamEdges = mutableSetOf<Pair<String, String>>()
        val downQueue = ArrayDeque<String>()
        downQueue.add(selectedId)
        while (downQueue.isNotEmpty()) {
            val cur = downQueue.removeFirst()
            for (down in layout.downstreamMap[cur].orEmpty()) {
                downstreamEdges.add(cur to down)
                if (downstreamNodes.add(down)) {
                    downQueue.add(down)
                }
            }
        }

        return DependencyPathResult(
            selectedId = selectedId,
            upstreamNodeIds = upstreamNodes,
            downstreamNodeIds = downstreamNodes,
            upstreamEdgeKeys = upstreamEdges,
            downstreamEdgeKeys = downstreamEdges
        )
    }
}

fun formatDuration(ms: Long): String {
    return when {
        ms < 1000L -> "${ms}ms"
        ms < 60_000L -> String.format(java.util.Locale.US, "%.2fs", ms / 1000f)
        else -> {
            val mins = ms / 60_000L
            val secs = (ms % 60_000L) / 1000L
            "${mins}m ${secs}s"
        }
    }
}
