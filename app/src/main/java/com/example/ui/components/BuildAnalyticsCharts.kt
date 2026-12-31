package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuildGraphLayout
import com.example.model.BuildRunOutcome
import com.example.model.BuildRunRecord
import com.example.model.BuildTaskNode
import com.example.model.formatDuration
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.PathDownstream
import com.example.ui.theme.PathUpstream
import com.example.ui.theme.StatusFailed
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TurboAzure
import com.example.ui.theme.TurboPink
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun BuildTrendLineChart(
    builds: List<BuildRunRecord>,
    selectedTaskId: String?,
    onSelectTask: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val availableTasks = remember(builds) {
        builds.flatMap { it.taskDurationsMs.keys }.distinct().sorted()
    }
    var selectedPointIndex by remember(builds, selectedTaskId) {
        mutableIntStateOf((builds.size - 1).coerceAtLeast(0))
    }

    val seriesValues = remember(builds, selectedTaskId) {
        builds.map { run ->
            if (selectedTaskId == null) run.totalDurationMs
            else run.taskDurationsMs[selectedTaskId] ?: 0L
        }
    }
    val maxVal = (seriesValues.maxOrNull() ?: 1000L).coerceAtLeast(500L)
    val minVal = seriesValues.minOrNull() ?: 0L
    val avgVal = if (seriesValues.isNotEmpty()) seriesValues.average().toLong() else 0L
    val latestVal = seriesValues.lastOrNull() ?: 0L
    val prevVal = if (seriesValues.size >= 2) seriesValues[seriesValues.size - 2] else latestVal
    val deltaMs = latestVal - prevVal

    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val primaryLine = TurboAzure

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("build_trend_line_chart"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Execution Time Trend",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Last ${builds.size} builds • ${selectedTaskId ?: "Total Build"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val improved = deltaMs <= 0L
                val badgeColor = if (improved) StatusSuccess else StatusFailed
                Surface(
                    color = badgeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (improved) Icons.Filled.TrendingDown else Icons.Filled.TrendingUp,
                            contentDescription = "Trend delta",
                            tint = badgeColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${if (deltaMs > 0) "+" else ""}${formatDuration(abs(deltaMs))}",
                            style = MonoLabelStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = badgeColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Task selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTaskId == null,
                    onClick = { onSelectTask(null) },
                    label = { Text("Total Build", fontSize = 11.sp) },
                    modifier = Modifier.testTag("trend_filter_total")
                )
                availableTasks.forEach { taskId ->
                    FilterChip(
                        selected = selectedTaskId == taskId,
                        onClick = { onSelectTask(taskId) },
                        label = { Text(taskId, fontSize = 11.sp) },
                        modifier = Modifier.testTag("trend_filter_$taskId")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Native Canvas Trend Line Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .pointerInput(builds) {
                        detectTapGestures { offset ->
                            if (builds.isNotEmpty()) {
                                val padLeft = 24f
                                val padRight = 24f
                                val usable = (size.width - padLeft - padRight).coerceAtLeast(1f)
                                val ratio = ((offset.x - padLeft) / usable).coerceIn(0f, 1f)
                                val idx = (ratio * (builds.size - 1)).roundToInt()
                                selectedPointIndex = idx.coerceIn(0, builds.size - 1)
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (builds.isEmpty()) return@Canvas
                    val padLeft = 24f
                    val padRight = 24f
                    val padTop = 22f
                    val padBottom = 30f
                    val chartW = (size.width - padLeft - padRight).coerceAtLeast(1f)
                    val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                    val yMax = maxVal * 1.15f
                    val yMin = (minVal * 0.6f).coerceAtLeast(0f)
                    val yRange = (yMax - yMin).coerceAtLeast(100f)

                    // Horizontal grid lines
                    for (i in 0..3) {
                        val y = padTop + chartH * (i / 3f)
                        drawLine(
                            color = gridColor,
                            start = Offset(padLeft, y),
                            end = Offset(size.width - padRight, y),
                            strokeWidth = 1f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        )
                    }

                    val points = seriesValues.mapIndexed { idx, value ->
                        val x = padLeft + if (builds.size == 1) chartW / 2f else chartW * (idx.toFloat() / (builds.size - 1))
                        val normY = ((value - yMin) / yRange).coerceIn(0f, 1f)
                        val y = padTop + chartH * (1f - normY)
                        Offset(x, y)
                    }

                    // Gradient area fill
                    val fillPath = Path().apply {
                        moveTo(points.first().x, padTop + chartH)
                        points.forEach { lineTo(it.x, it.y) }
                        lineTo(points.last().x, padTop + chartH)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(primaryLine.copy(alpha = 0.28f), primaryLine.copy(alpha = 0.02f)),
                            startY = padTop,
                            endY = padTop + chartH
                        )
                    )

                    // Line path
                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }
                    drawPath(
                        path = linePath,
                        color = primaryLine,
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    // Vertical crosshair for selected build
                    val selPoint = points.getOrNull(selectedPointIndex)
                    if (selPoint != null) {
                        drawLine(
                            color = TurboAzure.copy(alpha = 0.45f),
                            start = Offset(selPoint.x, padTop),
                            end = Offset(selPoint.x, padTop + chartH),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                        )
                    }

                    // Data point dots
                    points.forEachIndexed { idx, pt ->
                        val isFailed = builds[idx].outcome == BuildRunOutcome.FAILED
                        val dotColor = if (isFailed) StatusFailed else primaryLine
                        val isSelected = idx == selectedPointIndex
                        if (isSelected) {
                            drawCircle(
                                color = dotColor.copy(alpha = 0.24f),
                                radius = 14f,
                                center = pt
                            )
                        }
                        drawCircle(
                            color = dotColor,
                            radius = if (isSelected) 7f else 5f,
                            center = pt
                        )
                        drawCircle(
                            color = Color.White,
                            radius = if (isSelected) 3.2f else 2f,
                            center = pt
                        )
                    }
                }
            }

            // Build number axis labels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                builds.forEachIndexed { idx, run ->
                    if (idx == 0 || idx == builds.size / 2 || idx == builds.lastIndex || idx == selectedPointIndex) {
                        Text(
                            text = "#${run.buildNumber}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = if (idx == selectedPointIndex) FontWeight.Bold else FontWeight.Normal,
                            color = if (idx == selectedPointIndex) TurboAzure else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Selected point tooltip bar
            val selectedRun = builds.getOrNull(selectedPointIndex)
            if (selectedRun != null) {
                val selectedValue = seriesValues.getOrElse(selectedPointIndex) { 0L }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Build #${selectedRun.buildNumber} (${selectedRun.branch}) · ${selectedRun.commitSha}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${selectedRun.timestampLabel} • Cache hit ${selectedRun.cacheHitRatePercent}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatDuration(selectedValue),
                                style = MonoLabelStyle.copy(fontWeight = FontWeight.Bold),
                                color = if (selectedRun.outcome == BuildRunOutcome.FAILED) StatusFailed else TurboAzure
                            )
                            Text(
                                text = selectedRun.outcome.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selectedRun.outcome == BuildRunOutcome.FAILED) StatusFailed else StatusSuccess
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Min / Avg / Max summary row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(label = "MIN", value = formatDuration(minVal), modifier = Modifier.weight(1f))
                StatChip(label = "AVG", value = formatDuration(avgVal), modifier = Modifier.weight(1f))
                StatChip(label = "MAX", value = formatDuration(maxVal), modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun ParallelTimelineChart(
    layout: BuildGraphLayout,
    onSelectTask: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tasks = remember(layout.positionedTasks) {
        layout.positionedTasks
            .map { it.task }
            .sortedWith(compareBy({ it.startOffsetMs }, { -it.durationMs }))
    }
    val spanMs = layout.totalBuildSpanMs.coerceAtLeast(1000L)
    val bottleneckTask = remember(tasks) {
        tasks.maxByOrNull { it.durationMs }
    }
    val criticalCount = remember(tasks) { tasks.count { it.isCriticalPath } }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("parallel_timeline_chart"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Parallel Execution Timeline",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Total span ${formatDuration(spanMs)} • $criticalCount tasks on critical path",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (bottleneckTask != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = StatusFailed.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, StatusFailed.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "Bottleneck",
                            tint = StatusFailed,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Top bottleneck: ${bottleneckTask.displayId} (${formatDuration(bottleneckTask.durationMs)})",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Time axis ticks
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 112.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(0L, spanMs / 4, spanMs / 2, (spanMs * 3) / 4, spanMs).forEach { tick ->
                    Text(
                        text = formatDuration(tick),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Swimlane rows
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val trackBg = MaterialTheme.colorScheme.surfaceContainer
                val gridLine = MaterialTheme.colorScheme.outlineVariant
                tasks.forEach { task ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectTask(task.id) }
                            .padding(vertical = 3.dp)
                            .testTag("timeline_row_${task.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.width(108.dp)) {
                            Text(
                                text = task.displayId,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = if (task.isCriticalPath) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatDuration(task.durationMs),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                color = if (task.isCriticalPath) TurboPink else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Canvas(
                            modifier = Modifier
                                .weight(1f)
                                .height(22.dp)
                        ) {
                            drawRoundRect(
                                color = trackBg,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                            // Faint mid-line ticks
                            listOf(0.25f, 0.5f, 0.75f).forEach { f ->
                                drawLine(
                                    color = gridLine.copy(alpha = 0.7f),
                                    start = Offset(size.width * f, 0f),
                                    end = Offset(size.width * f, size.height),
                                    strokeWidth = 1f
                                )
                            }
                            val startFrac = (task.startOffsetMs.toFloat() / spanMs).coerceIn(0f, 0.98f)
                            val durFrac = (task.durationMs.toFloat() / spanMs).coerceAtLeast(0.03f)
                            val barX = size.width * startFrac
                            val barW = (size.width * durFrac).coerceAtMost(size.width - barX).coerceAtLeast(10f)
                            drawRoundRect(
                                color = task.status.color,
                                topLeft = Offset(barX, 2f),
                                size = Size(barW, size.height - 4f),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                            if (task.isCriticalPath) {
                                drawRoundRect(
                                    color = TurboPink,
                                    topLeft = Offset(barX, 2f),
                                    size = Size(barW, size.height - 4f),
                                    cornerRadius = CornerRadius(6f, 6f),
                                    style = Stroke(width = 2.2f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Tap any swimlane to inspect task details & dependency path.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun TaskComparisonView(
    tasks: List<BuildTaskNode>,
    layout: BuildGraphLayout,
    recentBuilds: List<BuildRunRecord>,
    taskAId: String?,
    taskBId: String?,
    onSelectTaskA: (String) -> Unit,
    onSelectTaskB: (String) -> Unit,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val taskA = tasks.find { it.id == taskAId } ?: tasks.firstOrNull()
    val taskB = tasks.find { it.id == taskBId } ?: tasks.getOrNull(1) ?: tasks.firstOrNull()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("task_comparison_view"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                Text(
                    text = "Side-by-Side Task Comparison",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Select two tasks to compare execution metrics and spot regressions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Pickers Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TaskDropdownSelector(
                    label = "Task A",
                    selected = taskA,
                    tasks = tasks,
                    accent = PathUpstream,
                    onSelect = onSelectTaskA,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("compare_picker_a")
                )
                IconButton(
                    onClick = onSwap,
                    modifier = Modifier.testTag("compare_swap_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = "Swap compared tasks",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                TaskDropdownSelector(
                    label = "Task B",
                    selected = taskB,
                    tasks = tasks,
                    accent = PathDownstream,
                    onSelect = onSelectTaskB,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("compare_picker_b")
                )
            }

            if (taskA != null && taskB != null) {
                val durDiff = taskA.durationMs - taskB.durationMs
                val pctDiff = if (taskB.durationMs > 0) ((durDiff.toDouble() / taskB.durationMs) * 100.0).roundToInt() else 0
                val summaryText = when {
                    durDiff > 0 -> "${taskA.displayId} is ${formatDuration(durDiff)} (+$pctDiff%) slower than ${taskB.displayId}"
                    durDiff < 0 -> "${taskA.displayId} is ${formatDuration(abs(durDiff))} (${abs(pctDiff)}%) faster than ${taskB.displayId}"
                    else -> "Both tasks completed in identical time"
                }
                val summaryColor = if (durDiff > 0) StatusFailed else StatusSuccess

                Surface(
                    color = summaryColor.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, summaryColor.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = summaryColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                // Side-by-side metric table
                CompareMetricRow("Status", taskA.status.label, taskB.status.label, taskA.status.color, taskB.status.color)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CompareMetricRow(
                    "Duration",
                    formatDuration(taskA.durationMs),
                    formatDuration(taskB.durationMs),
                    if (taskA.durationMs > taskB.durationMs) StatusFailed else StatusSuccess,
                    if (taskB.durationMs > taskA.durationMs) StatusFailed else StatusSuccess
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CompareMetricRow("Cache", taskA.cacheStatus.label, taskB.cacheStatus.label)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CompareMetricRow("Start Offset", formatDuration(taskA.startOffsetMs), formatDuration(taskB.startOffsetMs))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CompareMetricRow("CPU Peak", "${taskA.cpuPercent}%", "${taskB.cpuPercent}%")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CompareMetricRow("Memory", "${taskA.memoryMb} MB", "${taskB.memoryMb} MB")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CompareMetricRow("Inputs", "${taskA.inputFilesCount} files", "${taskB.inputFilesCount} files")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CompareMetricRow("Output Size", "${taskA.outputSizeKb} KB", "${taskB.outputSizeKb} KB")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CompareMetricRow(
                    "Fan-In / Out",
                    "${layout.upstreamMap[taskA.id]?.size ?: 0} / ${layout.downstreamMap[taskA.id]?.size ?: 0}",
                    "${layout.upstreamMap[taskB.id]?.size ?: 0} / ${layout.downstreamMap[taskB.id]?.size ?: 0}"
                )

                // Overlaid 10-build sparkline if history exists
                val histA = recentBuilds.map { it.taskDurationsMs[taskA.id] ?: taskA.durationMs }
                val histB = recentBuilds.map { it.taskDurationsMs[taskB.id] ?: taskB.durationMs }
                val maxHist = max(histA.maxOrNull() ?: 1000L, histB.maxOrNull() ?: 1000L).coerceAtLeast(500L)

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "10-Build Overlay",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(PathUpstream))
                                    Spacer(Modifier.width(4.dp))
                                    Text("A", style = MonoLabelStyle.copy(fontSize = 10.sp))
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(PathDownstream))
                                    Spacer(Modifier.width(4.dp))
                                    Text("B", style = MonoLabelStyle.copy(fontSize = 10.sp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(82.dp)
                        ) {
                            fun drawSeries(values: List<Long>, color: Color) {
                                if (values.size < 2) return
                                val path = Path()
                                values.forEachIndexed { idx, v ->
                                    val x = size.width * (idx.toFloat() / (values.size - 1))
                                    val y = size.height * (1f - (v.toFloat() / (maxHist * 1.1f)).coerceIn(0f, 1f))
                                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(
                                    path = path,
                                    color = color,
                                    style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                )
                            }
                            drawSeries(histA, PathUpstream)
                            drawSeries(histB, PathDownstream)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskDropdownSelector(
    label: String,
    selected: BuildTaskNode?,
    tasks: List<BuildTaskNode>,
    accent: Color,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MonoLabelStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = accent
                    )
                    Text(
                        text = selected?.displayId ?: "Select task",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = "Choose $label",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            tasks.forEach { task ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "${task.displayId} (${formatDuration(task.durationMs)})",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(task.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun CompareMetricRow(
    label: String,
    valueA: String,
    valueB: String,
    colorA: Color = MaterialTheme.colorScheme.onSurface,
    colorB: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueA,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = colorA,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueB,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = colorB,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MonoLabelStyle.copy(fontSize = 9.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MonoLabelStyle.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
