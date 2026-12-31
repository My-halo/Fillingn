package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuildTaskNode
import com.example.model.CacheStatus
import com.example.model.LogLevel
import com.example.model.formatDuration
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.PathDownstream
import com.example.ui.theme.PathUpstream
import com.example.ui.theme.StatusCached
import com.example.ui.theme.StatusFailed
import com.example.ui.theme.StatusRunning
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TurboAzure

@Composable
fun TaskDetailsPanel(
    task: BuildTaskNode?,
    upstreamIds: List<String>,
    downstreamIds: List<String>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onDismiss: () -> Unit,
    onSelectRelatedTask: (String) -> Unit,
    onSetCompareA: (String) -> Unit,
    onSetCompareB: (String) -> Unit,
    onExportLogsJson: (BuildTaskNode) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = task != null,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + expandVertically() + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + shrinkVertically() + fadeOut(),
        modifier = modifier.fillMaxWidth()
    ) {
        if (task != null) {
            val cacheColor = when (task.cacheStatus) {
                CacheStatus.REMOTE_HIT, CacheStatus.LOCAL_HIT -> StatusCached
                CacheStatus.MISS -> StatusRunning
                CacheStatus.DISABLED -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_details_panel")
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        // Drag handle pill
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outline)
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // Header Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = task.status.color.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, task.status.color.copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = task.status.label.uppercase(),
                                            style = MonoLabelStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                            color = task.status.color,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "Task Details",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = task.displayId,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onToggleExpand,
                                    modifier = Modifier.testTag("task_details_expand_button")
                                ) {
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                                        contentDescription = if (isExpanded) "Collapse task details" else "Expand task details",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier.testTag("task_details_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Close task details",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Key metrics row (Execution time, Cache status, CPU, Memory)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DetailMetricPill(
                                icon = Icons.Filled.Timer,
                                label = "Duration",
                                value = formatDuration(task.durationMs),
                                accent = TurboAzure
                            )
                            DetailMetricPill(
                                icon = Icons.Filled.Bolt,
                                label = "Cache",
                                value = task.cacheStatus.label,
                                accent = cacheColor
                            )
                            DetailMetricPill(
                                icon = Icons.Filled.Speed,
                                label = "CPU",
                                value = "${task.cpuPercent}%",
                                accent = MaterialTheme.colorScheme.onSurface
                            )
                            DetailMetricPill(
                                icon = Icons.Filled.Memory,
                                label = "Memory",
                                value = "${task.memoryMb} MB",
                                accent = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // Expanded body
                        if (isExpanded) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Script + Cache Hash card
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "$ ${task.script}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Hash: ${task.cacheHash}  •  Inputs: ${task.inputFilesCount} files  •  Output: ${task.outputSizeKb} KB" +
                                                if (task.savedMs > 0) "  •  Saved: ${formatDuration(task.savedMs)}" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Compare shortcut buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onSetCompareA(task.id) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("set_compare_a_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CompareArrows,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Compare as A")
                                    }
                                    OutlinedButton(
                                        onClick = { onSetCompareB(task.id) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("set_compare_b_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CompareArrows,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Compare as B")
                                    }
                                }

                                // Upstream & Downstream links
                                if (upstreamIds.isNotEmpty() || downstreamIds.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (upstreamIds.isNotEmpty()) {
                                            Text(
                                                text = "Upstream dependencies (${upstreamIds.size})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PathUpstream
                                            )
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                upstreamIds.forEach { depId ->
                                                    AssistChip(
                                                        onClick = { onSelectRelatedTask(depId) },
                                                        label = { Text(depId, fontSize = 11.sp) },
                                                        border = AssistChipDefaults.assistChipBorder(
                                                            enabled = true,
                                                            borderColor = PathUpstream.copy(alpha = 0.55f)
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                        if (downstreamIds.isNotEmpty()) {
                                            Text(
                                                text = "Downstream dependents (${downstreamIds.size})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PathDownstream
                                            )
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                downstreamIds.forEach { depId ->
                                                    AssistChip(
                                                        onClick = { onSelectRelatedTask(depId) },
                                                        label = { Text(depId, fontSize = 11.sp) },
                                                        border = AssistChipDefaults.assistChipBorder(
                                                            enabled = true,
                                                            borderColor = PathDownstream.copy(alpha = 0.55f)
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                // Logs section
                                Text(
                                    text = "Task Logs (${task.logs.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 68.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        task.logs.forEach { entry ->
                                            val levelColor = when (entry.level) {
                                                LogLevel.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
                                                LogLevel.CACHE -> StatusSuccess
                                                LogLevel.WARN -> StatusRunning
                                                LogLevel.ERROR -> StatusFailed
                                            }
                                            Row(modifier = Modifier.fillMaxWidth()) {
                                                Text(
                                                    text = "${entry.timestamp} ",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                                )
                                                Text(
                                                    text = "[${entry.level.label}] ",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = levelColor
                                                )
                                                Text(
                                                    text = entry.message,
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 10.5.sp,
                                                    color = if (entry.level == LogLevel.ERROR) StatusFailed else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Space for compact FAB placement
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }

                    // Dedicated FAB inside the Task Details panel to export logs as local JSON
                    ExtendedFloatingActionButton(
                        onClick = { onExportLogsJson(task) },
                        containerColor = TurboAzure,
                        contentColor = Color.White,
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = "Export task logs to JSON"
                            )
                        },
                        text = { Text("Export JSON") },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 14.dp)
                            .testTag("export_task_logs_fab")
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailMetricPill(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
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
}
