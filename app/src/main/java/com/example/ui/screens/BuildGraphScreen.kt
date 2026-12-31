package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BuildTaskNode
import com.example.model.BuildTaskStatus
import com.example.model.StickyNoteAnnotation
import com.example.model.StickyNoteColor
import com.example.ui.components.BuildTaskGraphCanvas
import com.example.ui.components.BuildTrendLineChart
import com.example.ui.components.ParallelTimelineChart
import com.example.ui.components.TaskComparisonView
import com.example.ui.components.TaskDetailsPanel
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.TurboAzure
import com.example.util.GraphExportUtils
import com.example.viewmodel.BuildGraphSubTab
import com.example.viewmodel.BuildGraphUiState
import com.example.viewmodel.DevtoolsUiState
import com.example.model.GraphView
import com.example.model.SelectionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun BuildGraphScreen(
    state: BuildGraphUiState,
    devtoolsState: DevtoolsUiState,
    isDarkTheme: Boolean,
    onSelectSubTab: (BuildGraphSubTab) -> Unit,
    onRefreshGraph: () -> Unit,
    onSelectTask: (String) -> Unit,
    onClearTaskSelection: () -> Unit,
    onToggleDetailsExpanded: () -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleStatusFilter: (BuildTaskStatus) -> Unit,
    onResetStatusFilters: () -> Unit,
    onAddStickyNote: (String, StickyNoteColor) -> Unit,
    onUpdateStickyNote: (String, String, StickyNoteColor) -> Unit,
    onMoveStickyNote: (String, Float, Float) -> Unit,
    onDeleteStickyNote: (String) -> Unit,
    onSelectTrendTask: (String?) -> Unit,
    onSetCompareTaskA: (String) -> Unit,
    onSetCompareTaskB: (String) -> Unit,
    onSwapCompareTasks: () -> Unit,
    // Existing live WebSocket Devtools callbacks
    onSelectPreset: (String) -> Unit,
    onSwitchGraphView: (GraphView) -> Unit,
    onLiveNodeClick: (String) -> Unit,
    onLiveSelectMode: (SelectionMode) -> Unit,
    onLiveClearSelection: () -> Unit,
    onLiveSearchChange: (String) -> Unit,
    onToggleDisconnected: () -> Unit,
    onConnectWebSocket: (String, String, String) -> Unit,
    onDisconnectWebSocket: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingExportTask by remember { mutableStateOf<BuildTaskNode?>(null) }
    var isSavingScreenshot by remember { mutableStateOf(false) }

    // Sticky note dialog state
    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<StickyNoteAnnotation?>(null) }

    // Zero-permission SAF JSON log exporter
    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val task = pendingExportTask
        pendingExportTask = null
        if (uri != null && task != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = GraphExportUtils.encodeTaskLogsJson(task)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Unable to open destination file")
                    }
                }
                Toast.makeText(
                    context,
                    if (result.isSuccess) "Exported ${task.displayId} logs as JSON" else "Failed to export logs: ${result.exceptionOrNull()?.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val selectedTask = remember(state.snapshot.tasks, state.selectedTaskId) {
        state.snapshot.tasks.find { it.id == state.selectedTaskId }
    }

    val matchingCount = remember(state.snapshot.tasks, state.searchQuery) {
        val q = state.searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) state.snapshot.tasks.size
        else state.snapshot.tasks.count {
            it.displayId.lowercase(Locale.US).contains(q) || it.script.lowercase(Locale.US).contains(q)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Sub-Tab Switcher Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SubTabChip(
                selected = state.activeSubTab == BuildGraphSubTab.GRAPH,
                label = "Graph",
                icon = Icons.Filled.AccountTree,
                onClick = { onSelectSubTab(BuildGraphSubTab.GRAPH) },
                testTag = "subtab_graph"
            )
            SubTabChip(
                selected = state.activeSubTab == BuildGraphSubTab.ANALYTICS,
                label = "Analytics",
                icon = Icons.Filled.Analytics,
                onClick = { onSelectSubTab(BuildGraphSubTab.ANALYTICS) },
                testTag = "subtab_analytics"
            )
            SubTabChip(
                selected = state.activeSubTab == BuildGraphSubTab.COMPARE,
                label = "Compare",
                icon = Icons.Filled.CompareArrows,
                onClick = { onSelectSubTab(BuildGraphSubTab.COMPARE) },
                testTag = "subtab_compare"
            )
            SubTabChip(
                selected = state.activeSubTab == BuildGraphSubTab.LIVE_WS,
                label = "Live WS",
                icon = Icons.Filled.Hub,
                onClick = { onSelectSubTab(BuildGraphSubTab.LIVE_WS) },
                testTag = "subtab_live_ws"
            )
        }

        if (state.isLoading || isSavingScreenshot) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        when (state.activeSubTab) {
            BuildGraphSubTab.GRAPH -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    // Toolbar: Build Run Info + Refresh + Screenshot + Note
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Build #${state.snapshot.buildNumber} Dependency Graph",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${state.snapshot.repoName} • ${state.snapshot.tasks.size} tasks",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    editingNote = null
                                    showNoteDialog = true
                                },
                                modifier = Modifier.testTag("toolbar_add_note_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.StickyNote2,
                                    contentDescription = "Add sticky note",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (!isSavingScreenshot) {
                                        isSavingScreenshot = true
                                        scope.launch {
                                            val result = withContext(Dispatchers.IO) {
                                                GraphExportUtils.saveGraphScreenshotToStorage(
                                                    context = context,
                                                    buildNumber = state.snapshot.buildNumber,
                                                    repoName = state.snapshot.repoName,
                                                    layout = state.layout,
                                                    stickyNotes = state.stickyNotes,
                                                    dependencyPath = state.dependencyPath,
                                                    searchQuery = state.searchQuery,
                                                    hiddenStatuses = state.hiddenStatuses,
                                                    isDarkTheme = isDarkTheme
                                                )
                                            }
                                            isSavingScreenshot = false
                                            val msg = result.fold(
                                                onSuccess = { "Saved high-res PNG to $it" },
                                                onFailure = { "Screenshot failed: ${it.message}" }
                                            )
                                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("capture_graph_screenshot_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = "Save high-resolution screenshot of dependency graph",
                                    tint = TurboAzure
                                )
                            }
                            IconButton(
                                onClick = onRefreshGraph,
                                modifier = Modifier.testTag("refresh_build_graph_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = "Refresh build graph data",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Search Bar above the dependency graph
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        placeholder = { Text("Filter tasks by name or package…", fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search tasks"
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (state.searchQuery.isNotBlank()) {
                                    Surface(
                                        color = TurboAzure.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.padding(end = 4.dp)
                                    ) {
                                        Text(
                                            text = "$matchingCount/${state.snapshot.tasks.size}",
                                            style = MonoLabelStyle.copy(fontSize = 10.sp),
                                            color = TurboAzure,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onSearchChange("") },
                                        modifier = Modifier.testTag("clear_graph_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear search"
                                        )
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("graph_search_input")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Interactive Status Legend (tap to toggle filter/highlight)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BuildTaskStatus.entries.forEach { status ->
                            val isHidden = status in state.hiddenStatuses
                            StatusLegendChip(
                                status = status,
                                isHidden = isHidden,
                                count = state.snapshot.tasks.count { it.status == status },
                                onClick = { onToggleStatusFilter(status) }
                            )
                        }
                        if (state.hiddenStatuses.isNotEmpty()) {
                            TextButton(
                                onClick = onResetStatusFilters,
                                modifier = Modifier.testTag("legend_reset_button")
                            ) {
                                Text("Reset")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Interactive Dependency Graph Canvas
                    BuildTaskGraphCanvas(
                        layout = state.layout,
                        dependencyPath = state.dependencyPath,
                        searchQuery = state.searchQuery,
                        hiddenStatuses = state.hiddenStatuses,
                        stickyNotes = state.stickyNotes,
                        onNodeClick = onSelectTask,
                        onClearSelection = onClearTaskSelection,
                        onMoveNote = onMoveStickyNote,
                        onEditNote = { note ->
                            editingNote = note
                            showNoteDialog = true
                        },
                        onAddNoteClick = {
                            editingNote = null
                            showNoteDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Slide-in Expandable Task Details Panel with Export JSON FAB
                TaskDetailsPanel(
                    task = selectedTask,
                    upstreamIds = selectedTask?.let { state.layout.upstreamMap[it.id].orEmpty() }.orEmpty(),
                    downstreamIds = selectedTask?.let { state.layout.downstreamMap[it.id].orEmpty() }.orEmpty(),
                    isExpanded = state.isDetailsExpanded,
                    onToggleExpand = onToggleDetailsExpanded,
                    onDismiss = onClearTaskSelection,
                    onSelectRelatedTask = onSelectTask,
                    onSetCompareA = { id ->
                        onSetCompareTaskA(id)
                        onSelectSubTab(BuildGraphSubTab.COMPARE)
                    },
                    onSetCompareB = { id ->
                        onSetCompareTaskB(id)
                        onSelectSubTab(BuildGraphSubTab.COMPARE)
                    },
                    onExportLogsJson = { task ->
                        pendingExportTask = task
                        val safeName = task.displayId.replace(Regex("[^A-Za-z0-9_-]"), "_")
                        createJsonLauncher.launch("${safeName}_logs.json")
                    }
                )
            }

            BuildGraphSubTab.ANALYTICS -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        BuildTrendLineChart(
                            builds = state.snapshot.recentBuilds,
                            selectedTaskId = state.selectedTrendTaskId,
                            onSelectTask = onSelectTrendTask
                        )
                    }
                    item {
                        ParallelTimelineChart(
                            layout = state.layout,
                            onSelectTask = { taskId ->
                                onSelectTask(taskId)
                                onSelectSubTab(BuildGraphSubTab.GRAPH)
                            }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            BuildGraphSubTab.COMPARE -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        TaskComparisonView(
                            tasks = state.snapshot.tasks,
                            layout = state.layout,
                            recentBuilds = state.snapshot.recentBuilds,
                            taskAId = state.compareTaskAId,
                            taskBId = state.compareTaskBId,
                            onSelectTaskA = onSetCompareTaskA,
                            onSelectTaskB = onSetCompareTaskB,
                            onSwap = onSwapCompareTasks
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            BuildGraphSubTab.LIVE_WS -> {
                DevtoolsScreen(
                    state = devtoolsState,
                    onSelectPreset = onSelectPreset,
                    onSwitchView = onSwitchGraphView,
                    onNodeClick = onLiveNodeClick,
                    onSelectMode = onLiveSelectMode,
                    onClearSelection = onLiveClearSelection,
                    onSearchChange = onLiveSearchChange,
                    onToggleDisconnected = onToggleDisconnected,
                    onConnectWebSocket = onConnectWebSocket,
                    onDisconnectWebSocket = onDisconnectWebSocket,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showNoteDialog) {
        StickyNoteEditorDialog(
            existing = editingNote,
            onDismiss = {
                showNoteDialog = false
                editingNote = null
            },
            onSave = { text, color ->
                val target = editingNote
                if (target == null) {
                    onAddStickyNote(text, color)
                } else {
                    onUpdateStickyNote(target.id, text, color)
                }
                showNoteDialog = false
                editingNote = null
            },
            onDelete = editingNote?.let { note ->
                {
                    onDeleteStickyNote(note.id)
                    showNoteDialog = false
                    editingNote = null
                }
            }
        )
    }
}

@Composable
private fun SubTabChip(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontSize = 12.sp) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(16.dp)
            )
        },
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun StatusLegendChip(
    status: BuildTaskStatus,
    isHidden: Boolean,
    count: Int,
    onClick: () -> Unit
) {
    val activeAlpha = if (isHidden) 0.4f else 1f
    Surface(
        color = if (isHidden) MaterialTheme.colorScheme.surfaceContainer else status.color.copy(alpha = 0.12f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isHidden) MaterialTheme.colorScheme.outline else status.color.copy(alpha = 0.55f)
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("legend_status_${status.name.lowercase(Locale.US)}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Visual cue matching node border style
            Canvas(modifier = Modifier.size(14.dp)) {
                val r = size.minDimension / 2f - 1.5f
                val c = Offset(size.width / 2f, size.height / 2f)
                val col = status.color.copy(alpha = activeAlpha)
                when (status) {
                    BuildTaskStatus.PENDING -> drawCircle(
                        color = col,
                        radius = r,
                        center = c,
                        style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f), 0f))
                    )
                    BuildTaskStatus.RUNNING -> {
                        drawCircle(color = col.copy(alpha = activeAlpha * 0.35f), radius = r + 1.5f, center = c, style = Stroke(2f))
                        drawCircle(color = col, radius = r - 1.8f, center = c)
                    }
                    BuildTaskStatus.CACHED -> {
                        drawCircle(color = col, radius = r, center = c, style = Stroke(2f))
                        drawCircle(color = col, radius = r - 3.2f, center = c, style = Stroke(1.3f))
                    }
                    BuildTaskStatus.SUCCESS -> drawCircle(color = col, radius = r, center = c)
                    BuildTaskStatus.FAILED -> {
                        drawCircle(color = col.copy(alpha = activeAlpha * 0.32f), radius = r + 1.5f, center = c)
                        drawCircle(color = col, radius = r - 1.5f, center = c)
                    }
                }
            }
            Column {
                Text(
                    text = "${status.label} ($count)",
                    style = MonoLabelStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                    color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = status.styleHint,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StickyNoteEditorDialog(
    existing: StickyNoteAnnotation?,
    onDismiss: () -> Unit,
    onSave: (String, StickyNoteColor) -> Unit,
    onDelete: (() -> Unit)?
) {
    var text by remember(existing) { mutableStateOf(existing?.text.orEmpty()) }
    var color by remember(existing) { mutableStateOf(existing?.color ?: StickyNoteColor.AMBER) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Sticky Note" else "Edit Sticky Note") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Annotation text") },
                    placeholder = { Text("Document this build stage or bottleneck…") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sticky_note_text_input")
                )
                Text(
                    text = "Note color",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StickyNoteColor.entries.forEach { swatch ->
                        val isSelected = swatch == color
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(swatch.backgroundColor)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) TurboAzure else swatch.borderColor,
                                    shape = CircleShape
                                )
                                .clickable { color = swatch }
                                .testTag("sticky_color_${swatch.name.lowercase(Locale.US)}")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank()) onSave(text.trim(), color) },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag("sticky_note_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("sticky_note_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete sticky note",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
