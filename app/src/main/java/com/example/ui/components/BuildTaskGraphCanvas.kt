package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuildGraphLayout
import com.example.model.BuildTaskStatus
import com.example.model.DependencyPathResult
import com.example.model.PositionedBuildTask
import com.example.model.StickyNoteAnnotation
import com.example.model.formatDuration
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.NoteTextDark
import com.example.ui.theme.PathDownstream
import com.example.ui.theme.PathUpstream
import com.example.ui.theme.TurboAzure
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BuildTaskGraphCanvas(
    layout: BuildGraphLayout,
    dependencyPath: DependencyPathResult?,
    searchQuery: String,
    hiddenStatuses: Set<BuildTaskStatus>,
    stickyNotes: List<StickyNoteAnnotation>,
    onNodeClick: (String) -> Unit,
    onClearSelection: () -> Unit,
    onMoveNote: (String, Float, Float) -> Unit,
    onEditNote: (StickyNoteAnnotation) -> Unit,
    onAddNoteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceBg = MaterialTheme.colorScheme.background
    val gridDotColor = MaterialTheme.colorScheme.outlineVariant
    val defaultEdgeColor = MaterialTheme.colorScheme.outline

    var userScale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var resetNonce by remember { mutableStateOf(0) }

    val infiniteTransition = rememberInfiniteTransition(label = "running_pulse")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_phase"
    )

    val normalizedQuery = remember(searchQuery) { searchQuery.trim().lowercase(Locale.US) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(surfaceBg)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .testTag("build_task_graph_canvas")
    ) {
        val viewportW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val viewportH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        val graphW = (layout.boundsMaxX - layout.boundsMinX).coerceAtLeast(400f)
        val graphH = (layout.boundsMaxY - layout.boundsMinY).coerceAtLeast(300f)

        val fitScale = minOf((viewportW * 0.92f) / graphW, (viewportH * 0.88f) / graphH)
            .coerceIn(0.38f, 1.45f)
        val baseOffsetX = (viewportW - graphW * fitScale) / 2f - layout.boundsMinX * fitScale
        val baseOffsetY = (viewportH - graphH * fitScale) / 2f - layout.boundsMinY * fitScale

        LaunchedEffect(resetNonce, layout.positionedTasks.size) {
            if (resetNonce > 0) {
                userScale = 1f
                panX = 0f
                panY = 0f
            }
        }

        val effectiveScale = (fitScale * userScale).coerceIn(0.3f, 3.0f)
        val centerX = viewportW / 2f
        val centerY = viewportH / 2f

        fun graphToScreenX(gx: Float): Float =
            centerX + ((gx * fitScale + baseOffsetX) - centerX) * userScale + panX

        fun graphToScreenY(gy: Float): Float =
            centerY + ((gy * fitScale + baseOffsetY) - centerY) * userScale + panY

        val nodeMap = remember(layout.positionedTasks) {
            layout.positionedTasks.associateBy { it.task.id }
        }

        // Gesture layer + Background Canvas (dot grid, edges, pulsing rings, node borders)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onClearSelection() })
                }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val prevScale = userScale
                        val nextScale = (prevScale * zoom).coerceIn(0.45f, 3.2f)
                        val ratio = nextScale / prevScale
                        panX = (panX + centerX - centroid.x) * ratio - (centerX - centroid.x) + pan.x
                        panY = (panY + centerY - centroid.y) * ratio - (centerY - centroid.y) + pan.y
                        userScale = nextScale
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Subtle dotted engineering grid
                val gridSpacing = (32f * effectiveScale.coerceIn(0.6f, 1.8f)).coerceAtLeast(22f)
                val startGridX = ((panX % gridSpacing) + gridSpacing) % gridSpacing
                val startGridY = ((panY % gridSpacing) + gridSpacing) % gridSpacing
                var gx = startGridX
                while (gx < size.width) {
                    var gy = startGridY
                    while (gy < size.height) {
                        drawCircle(
                            color = gridDotColor.copy(alpha = 0.55f),
                            radius = 1.6f,
                            center = Offset(gx, gy)
                        )
                        gy += gridSpacing
                    }
                    gx += gridSpacing
                }

                // Draw dependency edges
                for (edge in layout.edges) {
                    val src = nodeMap[edge.upstreamId] ?: continue
                    val dst = nodeMap[edge.downstreamId] ?: continue

                    val isUpEdge = dependencyPath?.upstreamEdgeKeys
                        ?.contains(edge.upstreamId to edge.downstreamId) == true
                    val isDownEdge = dependencyPath?.downstreamEdgeKeys
                        ?.contains(edge.upstreamId to edge.downstreamId) == true
                    val srcHidden = src.task.status in hiddenStatuses
                    val dstHidden = dst.task.status in hiddenStatuses

                    val sx = graphToScreenX(src.x + src.width / 2f)
                    val sy = graphToScreenY(src.y + src.height)
                    val ex = graphToScreenX(dst.x + dst.width / 2f)
                    val ey = graphToScreenY(dst.y)
                    val ctrl = max(26f * effectiveScale, (ey - sy) * 0.48f)

                    val path = Path().apply {
                        moveTo(sx, sy)
                        cubicTo(sx, sy + ctrl, ex, ey - ctrl, ex, ey)
                    }

                    val edgeColor = when {
                        isUpEdge -> PathUpstream
                        isDownEdge -> PathDownstream
                        else -> defaultEdgeColor
                    }
                    val edgeAlpha = when {
                        srcHidden || dstHidden -> 0.14f
                        isUpEdge || isDownEdge -> 0.96f
                        dependencyPath != null -> 0.16f
                        else -> 0.65f
                    }
                    val strokeW = when {
                        isUpEdge || isDownEdge -> 3.6f * effectiveScale.coerceIn(0.8f, 1.6f)
                        else -> 2.0f * effectiveScale.coerceIn(0.75f, 1.4f)
                    }

                    drawPath(
                        path = path,
                        color = edgeColor.copy(alpha = edgeAlpha),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    // Arrowhead at destination top center
                    val angle = atan2((ey - (ey - ctrl)).toDouble(), 0.0)
                    val arrowLen = 10f * effectiveScale.coerceIn(0.75f, 1.5f)
                    val arrowPath = Path().apply {
                        moveTo(ex, ey)
                        lineTo(
                            ex - (arrowLen * cos(angle - 0.52)).toFloat(),
                            ey - (arrowLen * sin(angle - 0.52)).toFloat()
                        )
                        lineTo(
                            ex - (arrowLen * cos(angle + 0.52)).toFloat(),
                            ey - (arrowLen * sin(angle + 0.52)).toFloat()
                        )
                        close()
                    }
                    drawPath(path = arrowPath, color = edgeColor.copy(alpha = edgeAlpha))
                }

                // Draw pulsing halo rings for RUNNING tasks & alert glow for FAILED tasks
                for (pNode in layout.positionedTasks) {
                    val left = graphToScreenX(pNode.x)
                    val top = graphToScreenY(pNode.y)
                    val w = pNode.width * effectiveScale
                    val h = pNode.height * effectiveScale
                    val r = 14f * effectiveScale

                    if (pNode.task.status == BuildTaskStatus.RUNNING && pNode.task.status !in hiddenStatuses) {
                        val expand = (4f + pulsePhase * 16f) * effectiveScale
                        drawRoundRect(
                            color = pNode.task.status.color.copy(alpha = (1f - pulsePhase) * 0.55f),
                            topLeft = Offset(left - expand, top - expand),
                            size = Size(w + expand * 2f, h + expand * 2f),
                            cornerRadius = CornerRadius(r + expand, r + expand),
                            style = Stroke(width = 2.6f * effectiveScale.coerceAtLeast(1.5f))
                        )
                    } else if (pNode.task.status == BuildTaskStatus.FAILED && pNode.task.status !in hiddenStatuses) {
                        val glowPad = 5f * effectiveScale
                        drawRoundRect(
                            color = pNode.task.status.color.copy(alpha = 0.28f),
                            topLeft = Offset(left - glowPad, top - glowPad),
                            size = Size(w + glowPad * 2f, h + glowPad * 2f),
                            cornerRadius = CornerRadius(r + glowPad, r + glowPad),
                            style = Stroke(width = 6f * effectiveScale.coerceAtLeast(3f))
                        )
                    }

                    // Dashed border overlay for PENDING tasks
                    if (pNode.task.status == BuildTaskStatus.PENDING) {
                        val alpha = if (pNode.task.status in hiddenStatuses) 0.18f else 0.9f
                        drawRoundRect(
                            color = pNode.task.status.color.copy(alpha = alpha),
                            topLeft = Offset(left, top),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(r, r),
                            style = Stroke(
                                width = 2.2f * effectiveScale.coerceAtLeast(1.5f),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f), 0f)
                            )
                        )
                    }

                    // Inner double border for CACHED tasks
                    if (pNode.task.status == BuildTaskStatus.CACHED && pNode.task.status !in hiddenStatuses) {
                        val inset = 5f * effectiveScale
                        drawRoundRect(
                            color = pNode.task.status.color.copy(alpha = 0.55f),
                            topLeft = Offset(left + inset, top + inset),
                            size = Size((w - inset * 2f).coerceAtLeast(1f), (h - inset * 2f).coerceAtLeast(1f)),
                            cornerRadius = CornerRadius((r - inset).coerceAtLeast(2f), (r - inset).coerceAtLeast(2f)),
                            style = Stroke(width = 1.4f * effectiveScale.coerceAtLeast(1f))
                        )
                    }

                    // Outer selection ring
                    if (dependencyPath?.selectedId == pNode.task.id) {
                        val pad = 6f * effectiveScale
                        drawRoundRect(
                            color = TurboAzure.copy(alpha = 0.85f),
                            topLeft = Offset(left - pad, top - pad),
                            size = Size(w + pad * 2f, h + pad * 2f),
                            cornerRadius = CornerRadius(r + pad, r + pad),
                            style = Stroke(width = 3.0f * effectiveScale.coerceAtLeast(2f))
                        )
                    }
                }
            }

            // Task Node Cards (tappable, crisp text, accessible)
            layout.positionedTasks.forEach { pNode ->
                val task = pNode.task
                val hidden = task.status in hiddenStatuses
                val matchesSearch = normalizedQuery.isEmpty() ||
                    task.displayId.lowercase(Locale.US).contains(normalizedQuery) ||
                    task.script.lowercase(Locale.US).contains(normalizedQuery)
                val isSelected = dependencyPath?.selectedId == task.id
                val isUpstream = dependencyPath?.upstreamNodeIds?.contains(task.id) == true
                val isDownstream = dependencyPath?.downstreamNodeIds?.contains(task.id) == true
                val inPath = dependencyPath == null || isSelected || isUpstream || isDownstream

                val nodeAlpha = when {
                    hidden -> 0.16f
                    !matchesSearch -> 0.24f
                    !inPath -> 0.28f
                    else -> 1f
                }

                val accentColor = when {
                    isSelected -> TurboAzure
                    isUpstream -> PathUpstream
                    isDownstream -> PathDownstream
                    normalizedQuery.isNotEmpty() && matchesSearch -> TurboAzure
                    else -> task.status.color
                }

                val nodeScreenX = graphToScreenX(pNode.x)
                val nodeScreenY = graphToScreenY(pNode.y)
                val nodeWdp = with(density) { (pNode.width * effectiveScale).toDp() }
                val nodeHdp = with(density) { (pNode.height * effectiveScale).toDp() }

                GraphTaskNodeCard(
                    positioned = pNode,
                    accentColor = accentColor,
                    isSelected = isSelected,
                    isUpstream = isUpstream,
                    isDownstream = isDownstream,
                    surfaceColor = surfaceColor,
                    scale = effectiveScale,
                    modifier = Modifier
                        .offset { IntOffset(nodeScreenX.roundToInt(), nodeScreenY.roundToInt()) }
                        .size(width = nodeWdp, height = nodeHdp)
                        .alpha(nodeAlpha)
                        .clickable { onNodeClick(task.id) }
                        .testTag("graph_node_${task.id}")
                )
            }

            // Draggable Sticky Notes in Graph Space
            stickyNotes.forEach { note ->
                val noteScreenX = graphToScreenX(note.graphX)
                val noteScreenY = graphToScreenY(note.graphY)
                val noteWdp = with(density) { (176f * effectiveScale.coerceIn(0.65f, 1.35f)).toDp() }

                Surface(
                    color = note.color.backgroundColor,
                    border = BorderStroke(1.5.dp, note.color.borderColor),
                    shape = RoundedCornerShape(10.dp),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .offset { IntOffset(noteScreenX.roundToInt(), noteScreenY.roundToInt()) }
                        .width(noteWdp)
                        .pointerInput(note.id, effectiveScale) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                onMoveNote(
                                    note.id,
                                    dragAmount.x / effectiveScale,
                                    dragAmount.y / effectiveScale
                                )
                            }
                        }
                        .clickable { onEditNote(note) }
                        .testTag("sticky_note_${note.id}")
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.StickyNote2,
                                    contentDescription = "Sticky note",
                                    tint = note.color.borderColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Note",
                                    style = MonoLabelStyle.copy(fontSize = 9.sp),
                                    color = NoteTextDark.copy(alpha = 0.72f)
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit sticky note",
                                tint = NoteTextDark.copy(alpha = 0.7f),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = note.text,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = (11f * effectiveScale.coerceIn(0.8f, 1.1f)).sp,
                                lineHeight = (14f * effectiveScale.coerceIn(0.8f, 1.1f)).sp
                            ),
                            color = NoteTextDark,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Top-left dependency path legend chip when a node is selected
        if (dependencyPath != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .testTag("dependency_path_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(PathUpstream)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${dependencyPath.upstreamNodeIds.size} up",
                            style = MonoLabelStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(PathDownstream)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${dependencyPath.downstreamNodeIds.size} down",
                            style = MonoLabelStyle.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Top-right Zoom Percentage indicator
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        ) {
            Text(
                text = "${(userScale * 100).roundToInt()}%",
                style = MonoLabelStyle.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        // Floating Canvas Controls (Zoom In, Zoom Out, Reset Fit, Add Note)
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 3.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = { userScale = (userScale * 1.25f).coerceAtMost(3.2f) },
                    modifier = Modifier.testTag("graph_zoom_in_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Zoom in",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = { userScale = (userScale / 1.25f).coerceAtLeast(0.45f) },
                    modifier = Modifier.testTag("graph_zoom_out_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Zoom out",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = { resetNonce++ },
                    modifier = Modifier.testTag("graph_zoom_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CenterFocusStrong,
                        contentDescription = "Reset zoom and pan",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onAddNoteClick,
                    modifier = Modifier.testTag("graph_add_note_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.StickyNote2,
                        contentDescription = "Add sticky note annotation",
                        tint = TurboAzure
                    )
                }
            }
        }
    }
}

@Composable
private fun GraphTaskNodeCard(
    positioned: PositionedBuildTask,
    accentColor: Color,
    isSelected: Boolean,
    isUpstream: Boolean,
    isDownstream: Boolean,
    surfaceColor: Color,
    scale: Float,
    modifier: Modifier = Modifier
) {
    val task = positioned.task
    val isPending = task.status == BuildTaskStatus.PENDING
    val borderWidth = if (isSelected) 2.5.dp else 1.5.dp
    val corner = (12f * scale).coerceIn(6f, 16f).dp

    val statusIcon = when (task.status) {
        BuildTaskStatus.PENDING -> Icons.Filled.Schedule
        BuildTaskStatus.RUNNING -> Icons.Filled.Sync
        BuildTaskStatus.CACHED -> Icons.Filled.Bolt
        BuildTaskStatus.SUCCESS -> Icons.Filled.Check
        BuildTaskStatus.FAILED -> Icons.Filled.Close
    }

    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .shadow(if (isSelected) 6.dp else 2.dp, shape)
            .clip(shape)
            .background(surfaceColor)
            .then(
                if (!isPending) {
                    Modifier.border(borderWidth, accentColor, shape)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = (10f * scale).coerceIn(4f, 14f).dp, vertical = (7f * scale).coerceIn(3f, 10f).dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size((18f * scale).coerceIn(10f, 22f).dp)
                            .clip(CircleShape)
                            .background(task.status.color.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = task.status.label,
                            tint = task.status.color,
                            modifier = Modifier.size((11f * scale).coerceIn(7f, 14f).dp)
                        )
                    }
                    Spacer(modifier = Modifier.width((5f * scale).coerceIn(2f, 7f).dp))
                    Text(
                        text = task.taskName,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (12.5f * scale).coerceIn(7f, 15f).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isUpstream || isDownstream) {
                    Box(
                        modifier = Modifier
                            .size((7f * scale).coerceIn(4f, 9f).dp)
                            .clip(CircleShape)
                            .background(if (isUpstream) PathUpstream else PathDownstream)
                    )
                }
            }

            Text(
                text = task.packageName,
                fontSize = (10.5f * scale).coerceIn(6f, 12.5f).sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = task.status.label.uppercase(Locale.US),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = (8.5f * scale).coerceIn(5f, 10f).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = task.status.color,
                    maxLines = 1
                )
                Text(
                    text = formatDuration(task.durationMs),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = (9.5f * scale).coerceIn(6f, 11.5f).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}
