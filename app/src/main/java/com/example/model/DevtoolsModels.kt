package com.example.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min

@Serializable
data class PackageNode(
    val id: String,
    val name: String,
    val path: String,
    val scripts: List<String> = emptyList(),
    val isRoot: Boolean = false
)

@Serializable
data class TaskNode(
    val id: String,
    @SerialName("package")
    val packageName: String,
    val task: String,
    val script: String = ""
)

@Serializable
data class GraphEdge(
    val source: String,
    val target: String
)

@Serializable
data class PackageGraphData(
    val nodes: List<PackageNode> = emptyList(),
    val edges: List<GraphEdge> = emptyList()
)

@Serializable
data class TaskGraphData(
    val nodes: List<TaskNode> = emptyList(),
    val edges: List<GraphEdge> = emptyList()
)

@Serializable
data class GraphState(
    val packageGraph: PackageGraphData,
    val taskGraph: TaskGraphData,
    val repoRoot: String,
    val turboVersion: String
)

@Serializable
data class ServerMessage(
    val type: String,
    val data: GraphState? = null,
    val message: String? = null
)

enum class GraphView(val label: String) {
    PACKAGES("Packages"),
    TASKS("Tasks")
}

/**
 * Matches devtools-client.tsx 4-state click cycle:
 * none -> direct -> blocks -> dependsOn -> none
 */
enum class SelectionMode {
    NONE,
    DIRECT,
    BLOCKS,
    DEPENDS_ON;

    fun nextCycle(): SelectionMode = when (this) {
        NONE -> DIRECT
        DIRECT -> BLOCKS
        BLOCKS -> DEPENDS_ON
        DEPENDS_ON -> NONE
    }

    fun formatLabel(view: GraphView, nodeName: String): String = when (this) {
        NONE -> ""
        DIRECT -> "Direct neighbors of $nodeName"
        BLOCKS -> if (view == GraphView.TASKS) "Blocked by $nodeName" else "$nodeName affects..."
        DEPENDS_ON -> if (view == GraphView.TASKS) "$nodeName depends on..." else "Packages that affect $nodeName"
    }

    fun optionLabel(view: GraphView, nodeName: String): String = when (this) {
        NONE -> ""
        DIRECT -> "Direct neighbors of $nodeName"
        BLOCKS -> if (view == GraphView.TASKS) "Blocked by $nodeName" else "$nodeName affects..."
        DEPENDS_ON -> if (view == GraphView.TASKS) "$nodeName depends on..." else "Packages that affect $nodeName"
    }
}

data class GraphNodeItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val detailLines: List<String>,
    val isTask: Boolean
)

data class PositionedGraphNode(
    val item: GraphNodeItem,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

data class AdjacencyMaps(
    val dependentsMap: Map<String, List<String>>,
    val dependenciesMap: Map<String, List<String>>,
    val neighborsMap: Map<String, Set<String>>
)

data class GraphLayoutResult(
    val positionedNodes: List<PositionedGraphNode>,
    val disconnectedNodes: List<GraphNodeItem>,
    val connectedNodeItems: List<GraphNodeItem>,
    val edges: List<GraphEdge>,
    val adjacencyMaps: AdjacencyMaps,
    val boundsMinX: Float,
    val boundsMinY: Float,
    val boundsMaxX: Float,
    val boundsMaxY: Float
)

object GraphLayoutEngine {
    private const val NODE_HEIGHT = 76f
    private const val MIN_NODE_WIDTH = 170f
    private const val MAX_NODE_WIDTH = 260f
    private const val VERTICAL_SPACING = NODE_HEIGHT + 48f
    private const val HORIZONTAL_SPACING = 44f

    private fun calculateNodeWidth(title: String): Float {
        val estimated = title.length * 9.5f + 64f
        return min(MAX_NODE_WIDTH, max(MIN_NODE_WIDTH, estimated))
    }

    fun buildAdjacencyMaps(edges: List<GraphEdge>): AdjacencyMaps {
        val dependentsMap = mutableMapOf<String, MutableList<String>>()
        val dependenciesMap = mutableMapOf<String, MutableList<String>>()
        val neighborsMap = mutableMapOf<String, MutableSet<String>>()

        for (edge in edges) {
            dependentsMap.getOrPut(edge.target) { mutableListOf() }.add(edge.source)
            dependenciesMap.getOrPut(edge.source) { mutableListOf() }.add(edge.target)
            neighborsMap.getOrPut(edge.source) { mutableSetOf() }.add(edge.target)
            neighborsMap.getOrPut(edge.target) { mutableSetOf() }.add(edge.source)
        }

        return AdjacencyMaps(dependentsMap, dependenciesMap, neighborsMap)
    }

    fun getHighlightedNodes(
        nodeId: String?,
        mode: SelectionMode,
        adjacencyMaps: AdjacencyMaps
    ): Set<String>? {
        if (nodeId == null || mode == SelectionMode.NONE) return null

        return when (mode) {
            SelectionMode.NONE -> null
            SelectionMode.DIRECT -> buildSet {
                add(nodeId)
                adjacencyMaps.neighborsMap[nodeId]?.let { addAll(it) }
            }
            SelectionMode.BLOCKS -> bfsTraverse(nodeId, adjacencyMaps.dependentsMap)
            SelectionMode.DEPENDS_ON -> bfsTraverse(nodeId, adjacencyMaps.dependenciesMap)
        }
    }

    private fun bfsTraverse(startId: String, map: Map<String, List<String>>): Set<String> {
        val visited = linkedSetOf(startId)
        val queue = ArrayDeque<String>()
        queue.add(startId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (next in map[current].orEmpty()) {
                if (visited.add(next)) {
                    queue.add(next)
                }
            }
        }
        return visited
    }

    fun layout(state: GraphState, view: GraphView): GraphLayoutResult {
        val rawEdges = if (view == GraphView.PACKAGES) {
            state.packageGraph.edges
        } else {
            state.taskGraph.edges
        }

        val allItems = if (view == GraphView.PACKAGES) {
            state.packageGraph.nodes.map { pkg ->
                GraphNodeItem(
                    id = pkg.id,
                    title = pkg.name,
                    subtitle = pkg.path.ifBlank { "." },
                    detailLines = pkg.scripts,
                    isTask = false
                )
            }
        } else {
            state.taskGraph.nodes.map { task ->
                GraphNodeItem(
                    id = task.id,
                    title = task.task,
                    subtitle = task.packageName,
                    detailLines = if (task.script.isNotBlank()) listOf(task.script) else emptyList(),
                    isTask = true
                )
            }
        }

        val connectedIds = buildSet {
            for (edge in rawEdges) {
                add(edge.source)
                add(edge.target)
            }
        }

        val connected = allItems.filter { it.id in connectedIds }
            .sortedWith(compareBy({ it.title }, { it.subtitle }))
        val disconnected = allItems.filter { it.id !in connectedIds }
            .sortedWith(compareBy({ it.title }, { it.subtitle }))

        val adjacencyMaps = buildAdjacencyMaps(rawEdges)

        if (connected.isEmpty()) {
            return GraphLayoutResult(
                positionedNodes = emptyList(),
                disconnectedNodes = disconnected,
                connectedNodeItems = connected,
                edges = rawEdges,
                adjacencyMaps = adjacencyMaps,
                boundsMinX = 0f,
                boundsMinY = 0f,
                boundsMaxX = 400f,
                boundsMaxY = 400f
            )
        }

        val depths = calculateDepths(connected.map { it.id }.toSet(), rawEdges)
        val byDepth = connected.groupBy { depths[it.id] ?: 0 }
        val sortedDepths = byDepth.keys.sorted()

        val positioned = mutableListOf<PositionedGraphNode>()
        var currentY = 40f
        var minX = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE

        for (depth in sortedDepths) {
            val rowNodes = byDepth[depth].orEmpty()
            val widths = rowNodes.map { calculateNodeWidth(it.title) }
            val subRows = splitSubRows(rowNodes.zip(widths), maxRowWidth = 760f)

            for (subRow in subRows) {
                val totalWidth = subRow.sumOf { it.second.toDouble() }.toFloat() +
                    max(0, subRow.size - 1) * HORIZONTAL_SPACING
                var x = -totalWidth / 2f

                for ((item, width) in subRow) {
                    positioned.add(
                        PositionedGraphNode(
                            item = item,
                            x = x,
                            y = currentY,
                            width = width,
                            height = NODE_HEIGHT
                        )
                    )
                    minX = min(minX, x)
                    maxX = max(maxX, x + width)
                    x += width + HORIZONTAL_SPACING
                }
                currentY += VERTICAL_SPACING
            }
        }

        return GraphLayoutResult(
            positionedNodes = positioned,
            disconnectedNodes = disconnected,
            connectedNodeItems = connected,
            edges = rawEdges,
            adjacencyMaps = adjacencyMaps,
            boundsMinX = if (minX == Float.MAX_VALUE) 0f else minX - 40f,
            boundsMinY = 0f,
            boundsMaxX = if (maxX == Float.MIN_VALUE) 400f else maxX + 40f,
            boundsMaxY = currentY + 40f
        )
    }

    private fun splitSubRows(
        nodesWithWidth: List<Pair<GraphNodeItem, Float>>,
        maxRowWidth: Float
    ): List<List<Pair<GraphNodeItem, Float>>> {
        if (nodesWithWidth.isEmpty()) return emptyList()
        val rows = mutableListOf<List<Pair<GraphNodeItem, Float>>>()
        var current = mutableListOf<Pair<GraphNodeItem, Float>>()
        var currentWidth = 0f

        for (pair in nodesWithWidth) {
            val addWidth = pair.second + if (current.isNotEmpty()) HORIZONTAL_SPACING else 0f
            if (current.isNotEmpty() && currentWidth + addWidth > maxRowWidth) {
                rows.add(current)
                current = mutableListOf(pair)
                currentWidth = pair.second
            } else {
                current.add(pair)
                currentWidth += addWidth
            }
        }
        if (current.isNotEmpty()) rows.add(current)
        return rows
    }

    private fun calculateDepths(nodeIds: Set<String>, edges: List<GraphEdge>): Map<String, Int> {
        val depths = mutableMapOf<String, Int>()
        val incoming = mutableMapOf<String, MutableList<String>>()
        for (edge in edges) {
            incoming.getOrPut(edge.target) { mutableListOf() }.add(edge.source)
        }

        val queue = ArrayDeque<String>()
        for (id in nodeIds) {
            if (incoming[id].isNullOrEmpty()) {
                depths[id] = 0
                queue.add(id)
            }
        }

        var safetyCounter = 0
        val maxIterations = max(100, nodeIds.size * (edges.size + 2))
        while (queue.isNotEmpty() && safetyCounter < maxIterations) {
            safetyCounter++
            val current = queue.removeFirst()
            val currentDepth = depths[current] ?: 0
            for (edge in edges) {
                if (edge.source == current) {
                    val targetDepth = depths[edge.target]
                    if (targetDepth == null || targetDepth < currentDepth + 1) {
                        depths[edge.target] = currentDepth + 1
                        queue.add(edge.target)
                    }
                }
            }
        }

        for (id in nodeIds) {
            depths.putIfAbsent(id, 0)
        }
        return depths
    }
}
