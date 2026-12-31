package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.GraphLayoutResult
import com.example.model.GraphNodeItem
import com.example.model.GraphView
import com.example.model.PositionedGraphNode
import com.example.model.SelectionMode
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.TurboAzure
import com.example.ui.theme.TurboEmerald
import com.example.ui.theme.TurboPink
import com.example.ui.theme.TurboRose
import com.example.ui.theme.TurboViolet
import com.example.viewmodel.ConnectionStatus
import com.example.viewmodel.DevtoolsUiState
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun DevtoolsScreen(
    state: DevtoolsUiState,
    onSelectPreset: (String) -> Unit,
    onSwitchView: (GraphView) -> Unit,
    onNodeClick: (String) -> Unit,
    onSelectMode: (SelectionMode) -> Unit,
    onClearSelection: () -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleDisconnected: () -> Unit,
    onConnectWebSocket: (String, String, String) -> Unit,
    onDisconnectWebSocket: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showConnectDialog by remember { mutableStateOf(false) }
    var showPresetMenu by remember { mutableStateOf(false) }
    var showSelectionDropdown by remember { mutableStateOf(false) }
    var showNodeDrawer by remember { mutableStateOf(true) }

    val layout = state.layout
    val nodeLabel = if (state.view == GraphView.PACKAGES) "packages" else "tasks"

    val filteredConnected = remember(
        layout.connectedNodeItems,
        state.searchQuery,
        state.selectedNodeId,
        state.highlightedNodeIds
    ) {
        val q = state.searchQuery.trim()
        val base = if (q.isEmpty()) layout.connectedNodeItems
        else layout.connectedNodeItems.filter {
            it.title.contains(q, ignoreCase = true) || it.subtitle.contains(q, ignoreCase = true)
        }
        if (state.selectedNodeId != null || state.highlightedNodeIds != null) {
            base.sortedWith(
                compareBy<GraphNodeItem>(
                    { if (it.id == state.selectedNodeId) 0 else 1 },
                    { if (state.highlightedNodeIds?.contains(it.id) == true) 0 else 1 },
                    { it.title },
                    { it.subtitle }
                )
            )
        } else base
    }

    val filteredDisconnected = remember(layout.disconnectedNodes, state.searchQuery) {
        val q = state.searchQuery.trim()
        if (q.isEmpty()) layout.disconnectedNodes
        else layout.disconnectedNodes.filter {
            it.title.contains(q, ignoreCase = true) || it.subtitle.contains(q, ignoreCase = true)
        }
    }

    val selectedNodeItem = remember(state.selectedNodeId, layout) {
        layout.connectedNodeItems.find { it.id == state.selectedNodeId }
            ?: layout.disconnectedNodes.find { it.id == state.selectedNodeId }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header controls bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Preset selector
                    Box {
                        val activePreset = state.presets.find { it.id == state.activePresetId }
                        val label = when (state.connectionStatus) {
                            is ConnectionStatus.Connected -> "Live: ${state.connectionStatus.hostPort}"
                            is ConnectionStatus.Connecting -> "Connecting..."
                            else -> activePreset?.title ?: "Workspace"
                        }
                        OutlinedButton(
                            onClick = { showPresetMenu = true },
                            modifier = Modifier.testTag("preset_selector_button"),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (state.connectionStatus) {
                                            is ConnectionStatus.Connected -> TurboEmerald
                                            is ConnectionStatus.Error -> TurboRose
                                            else -> TurboAzure
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
                        }

                        DropdownMenu(
                            expanded = showPresetMenu,
                            onDismissRequest = { showPresetMenu = false }
                        ) {
                            state.presets.forEach { preset ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(preset.title, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                preset.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        showPresetMenu = false
                                        onSelectPreset(preset.id)
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (state.connectionStatus is ConnectionStatus.Connected) {
                            IconButton(
                                onClick = onDisconnectWebSocket,
                                modifier = Modifier.testTag("ws_disconnect_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LinkOff,
                                    contentDescription = "Disconnect live devtools",
                                    tint = TurboRose
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { showConnectDialog = true },
                                modifier = Modifier.testTag("ws_connect_dialog_button"),
                                border = BorderStroke(1.dp, TurboAzure.copy(alpha = 0.5f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Link,
                                    contentDescription = null,
                                    tint = TurboAzure,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Connect", color = TurboAzure)
                            }
                        }
                    }
                }

                // Packages / Tasks Segmented Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                        GraphView.entries.forEachIndexed { index, graphView ->
                            SegmentedButton(
                                selected = state.view == graphView,
                                onClick = { onSwitchView(graphView) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = GraphView.entries.size
                                ),
                                modifier = Modifier.testTag("graph_view_${graphView.name.lowercase()}")
                            ) {
                                Text(graphView.label)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${layout.connectedNodeItems.size + layout.disconnectedNodes.size} $nodeLabel",
                        style = MonoLabelStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (state.connectionStatus is ConnectionStatus.Error) {
                    Text(
                        text = state.connectionStatus.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = TurboRose
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Interactive Graph Canvas
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(MaterialTheme.colorScheme.background)
                .clipToBounds()
        ) {
            val density = LocalDensity.current
            val viewportWidthPx = with(density) { maxWidth.toPx() }
            val viewportHeightPx = with(density) { maxHeight.toPx() }

            var scale by remember(state.activePresetId, state.view) { mutableFloatStateOf(1f) }
            var panOffset by remember(state.activePresetId, state.view) { mutableStateOf(Offset.Zero) }

            fun resetCamera() {
                val graphWidth = (layout.boundsMaxX - layout.boundsMinX).coerceAtLeast(300f)
                val graphHeight = (layout.boundsMaxY - layout.boundsMinY).coerceAtLeast(240f)
                val fitScale = minOf(
                    (viewportWidthPx * 0.88f) / graphWidth,
                    (viewportHeightPx * 0.85f) / graphHeight
                ).coerceIn(0.45f, 1.15f)
                scale = fitScale
                val centerX = (layout.boundsMinX + layout.boundsMaxX) / 2f
                val centerY = (layout.boundsMinY + layout.boundsMaxY) / 2f
                panOffset = Offset(
                    x = viewportWidthPx / 2f - centerX * fitScale,
                    y = viewportHeightPx / 2f - centerY * fitScale
                )
            }

            LaunchedEffect(layout, viewportWidthPx, viewportHeightPx) {
                resetCamera()
            }

            val nodeMap = remember(layout.positionedNodes) {
                layout.positionedNodes.associateBy { it.item.id }
            }

            // Gesture surface + Bezier gradient edges
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(layout) {
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(0.35f, 2.2f)
                            val scaleRatio = newScale / scale
                            panOffset = (panOffset - centroid) * scaleRatio + centroid + pan
                            scale = newScale
                        }
                    }
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = {
                            if (showSelectionDropdown) {
                                showSelectionDropdown = false
                            } else if (state.selectionMode != SelectionMode.NONE) {
                                onClearSelection()
                            }
                        }
                    )
            ) {
                val showArrows = state.selectionMode == SelectionMode.BLOCKS ||
                    state.selectionMode == SelectionMode.DEPENDS_ON

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val edgeBrush = Brush.verticalGradient(listOf(TurboViolet, TurboAzure))
                    for (edge in layout.edges) {
                        val src = nodeMap[edge.source] ?: continue
                        val dst = nodeMap[edge.target] ?: continue

                        val isHighlighted = state.highlightedNodeIds == null ||
                            (edge.source in state.highlightedNodeIds && edge.target in state.highlightedNodeIds)
                        val alpha = if (isHighlighted) 0.85f else 0.14f

                        val start = Offset(
                            x = (src.x + src.width / 2f) * scale + panOffset.x,
                            y = (src.y + src.height) * scale + panOffset.y
                        )
                        val end = Offset(
                            x = (dst.x + dst.width / 2f) * scale + panOffset.x,
                            y = dst.y * scale + panOffset.y
                        )

                        val ctrlOffset = ((end.y - start.y) * 0.5f).coerceAtLeast(32f * scale)
                        val path = Path().apply {
                            moveTo(start.x, start.y)
                            cubicTo(
                                start.x, start.y + ctrlOffset,
                                end.x, end.y - ctrlOffset,
                                end.x, end.y
                            )
                        }
                        drawPath(
                            path = path,
                            brush = edgeBrush,
                            alpha = alpha,
                            style = Stroke(width = 2.2.dp.toPx() * scale.coerceIn(0.7f, 1.3f), cap = StrokeCap.Round)
                        )

                        if (showArrows && isHighlighted) {
                            val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
                            val arrowLen = 10.dp.toPx() * scale.coerceIn(0.7f, 1.2f)
                            val a1 = Offset(
                                x = end.x - (arrowLen * cos(angle - 0.45)).toFloat(),
                                y = end.y - (arrowLen * sin(angle - 0.45)).toFloat()
                            )
                            val a2 = Offset(
                                x = end.x - (arrowLen * cos(angle + 0.45)).toFloat(),
                                y = end.y - (arrowLen * sin(angle + 0.45)).toFloat()
                            )
                            val arrowPath = Path().apply {
                                moveTo(end.x, end.y)
                                lineTo(a1.x, a1.y)
                                lineTo(a2.x, a2.y)
                                close()
                            }
                            drawPath(arrowPath, color = TurboAzure, alpha = 0.95f)
                        }
                    }
                }

                // Positioned TurboNodes
                layout.positionedNodes.forEach { pNode ->
                    val isSelected = pNode.item.id == state.selectedNodeId
                    val isHighlighted = state.highlightedNodeIds == null ||
                        pNode.item.id in state.highlightedNodeIds

                    TurboGraphNodeCard(
                        positioned = pNode,
                        scale = scale,
                        panOffset = panOffset,
                        isSelected = isSelected,
                        isHighlighted = isHighlighted,
                        onClick = { onNodeClick(pNode.item.id) }
                    )
                }
            }

            // Top-Left Selection Mode Indicator Pill (matching devtools-client.tsx)
            if (state.selectedNodeId != null && state.selectionMode != SelectionMode.NONE) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Surface(
                        color = TurboAzure.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, TurboAzure.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clickable { showSelectionDropdown = !showSelectionDropdown }
                                    .testTag("selection_mode_pill")
                            ) {
                                Text(
                                    text = state.selectionMode.formatLabel(
                                        state.view,
                                        selectedNodeItem?.title ?: state.selectedNodeId
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TurboAzure
                                )
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Change filter mode",
                                    tint = TurboAzure,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = onClearSelection,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("clear_node_selection_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Clear selection",
                                    tint = TurboAzure,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    DropdownMenu(
                        expanded = showSelectionDropdown,
                        onDismissRequest = { showSelectionDropdown = false }
                    ) {
                        listOf(
                            SelectionMode.DIRECT,
                            SelectionMode.BLOCKS,
                            SelectionMode.DEPENDS_ON
                        ).forEach { mode ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = mode.optionLabel(
                                            state.view,
                                            selectedNodeItem?.title ?: state.selectedNodeId
                                        ),
                                        color = if (mode == state.selectionMode) TurboAzure else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    showSelectionDropdown = false
                                    onSelectMode(mode)
                                }
                            )
                        }
                    }
                }
            }

            // Bottom-Right Zoom & Fit Controls
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { scale = (scale * 1.2f).coerceAtMost(2.2f) },
                        modifier = Modifier.testTag("zoom_in_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Zoom in")
                    }
                    IconButton(
                        onClick = { scale = (scale * 0.82f).coerceAtLeast(0.35f) },
                        modifier = Modifier.testTag("zoom_out_button")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Zoom out")
                    }
                    IconButton(
                        onClick = { resetCamera() },
                        modifier = Modifier.testTag("fit_view_button")
                    ) {
                        Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Fit graph to view")
                    }
                }
            }
        }

        // Collapsible Bottom Inspector & Node Search Drawer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showNodeDrawer = !showNodeDrawer }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AccountTree,
                            contentDescription = null,
                            tint = TurboAzure,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = selectedNodeItem?.let { "${it.title} (${it.subtitle})" }
                                ?: "Workspace Explorer (${filteredConnected.size} connected)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = if (showNodeDrawer) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                        contentDescription = "Toggle explorer drawer"
                    )
                }

                if (showNodeDrawer) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 10.dp)
                    ) {
                        if (selectedNodeItem != null && selectedNodeItem.detailLines.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                Text(
                                    text = (if (selectedNodeItem.isTask) "Script: " else "Scripts: ") +
                                        selectedNodeItem.detailLines.joinToString(", "),
                                    style = MonoLabelStyle,
                                    color = TurboAzure,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("Search $nodeLabel...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (state.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("devtools_search_input")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filteredConnected, key = { it.id }) { node ->
                                val isSelected = node.id == state.selectedNodeId
                                val isHighlighted = state.highlightedNodeIds == null ||
                                    node.id in state.highlightedNodeIds
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (isHighlighted) 1f else 0.4f)
                                        .clickable { onNodeClick(node.id) }
                                        .testTag("sidebar_node_${node.id}"),
                                    color = if (isSelected) TurboAzure.copy(alpha = 0.14f) else Color.Transparent,
                                    border = if (isSelected) BorderStroke(1.dp, TurboAzure.copy(alpha = 0.6f)) else null,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = node.title,
                                            style = MonoLabelStyle.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = node.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (filteredDisconnected.isNotEmpty()) {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(onClick = onToggleDisconnected)
                                            .padding(vertical = 8.dp, horizontal = 4.dp)
                                            .testTag("toggle_disconnected_nodes"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${filteredDisconnected.size} $nodeLabel with no dependencies",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (state.showDisconnected) "−" else "+",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (state.showDisconnected) {
                                    items(filteredDisconnected, key = { "disc_${it.id}" }) { node ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = node.title,
                                                style = MonoLabelStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = node.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConnectDialog) {
        ConnectDevtoolsDialog(
            initialHost = state.wsHost,
            initialPort = state.wsPort,
            initialToken = state.wsToken,
            onDismiss = { showConnectDialog = false },
            onConnect = { host, port, token ->
                showConnectDialog = false
                onConnectWebSocket(host, port, token)
            }
        )
    }
}

@Composable
private fun TurboGraphNodeCard(
    positioned: PositionedGraphNode,
    scale: Float,
    panOffset: Offset,
    isSelected: Boolean,
    isHighlighted: Boolean,
    onClick: () -> Unit
) {
    val density = LocalDensity.current
    val screenX = (positioned.x * scale + panOffset.x).roundToInt()
    val screenY = (positioned.y * scale + panOffset.y).roundToInt()
    val widthDp = with(density) { (positioned.width * scale).toDp() }
    val heightDp = with(density) { (positioned.height * scale).toDp() }

    val borderBrush = Brush.linearGradient(
        colors = listOf(TurboRose, TurboViolet, TurboAzure)
    )

    Card(
        modifier = Modifier
            .offset { IntOffset(screenX, screenY) }
            .size(width = widthDp, height = heightDp)
            .alpha(if (isHighlighted) 1f else 0.25f)
            .clickable(onClick = onClick)
            .testTag("graph_node_${positioned.item.id}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(if (isSelected) 2.5.dp else 1.5.dp, borderBrush),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 8.dp else 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (positioned.item.isTask) Icons.Filled.Functions else Icons.Filled.Inventory2,
                contentDescription = null,
                tint = if (isSelected) TurboAzure else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size((16f * scale.coerceIn(0.75f, 1.15f)).dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = positioned.item.title,
                    style = MonoLabelStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = positioned.item.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ConnectDevtoolsDialog(
    initialHost: String,
    initialPort: String,
    initialToken: String,
    onDismiss: () -> Unit,
    onConnect: (String, String, String) -> Unit
) {
    var host by remember { mutableStateOf(initialHost) }
    var port by remember { mutableStateOf(initialPort) }
    var token by remember { mutableStateOf(initialToken) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Connect to turbo devtools") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Run `turbo devtools` in your repository and enter the host (10.0.2.2 reaches host localhost from Android emulator), port, and session token.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    label = { Text("Host") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = { port = it },
                    label = { Text("Port") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it },
                    label = { Text("Session Token (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConnect(host, port, token) },
                modifier = Modifier.testTag("confirm_ws_connect_button")
            ) {
                Text("Connect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
