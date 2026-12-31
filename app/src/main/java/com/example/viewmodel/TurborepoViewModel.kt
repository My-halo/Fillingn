package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BlogAndShowcaseCatalog
import com.example.data.MockBuildGraphRepository
import com.example.data.OpenApiCatalog
import com.example.data.RemoteCacheNetworkClient
import com.example.data.TurborepoCatalog
import com.example.model.BlogPost
import com.example.model.BuildGraphLayout
import com.example.model.BuildGraphLayoutEngine
import com.example.model.BuildGraphSnapshot
import com.example.model.BuildTaskStatus
import com.example.model.DependencyPathResult
import com.example.model.DevtoolsPreset
import com.example.model.DocArticle
import com.example.model.DocCategory
import com.example.model.GraphLayoutEngine
import com.example.model.GraphLayoutResult
import com.example.model.GraphState
import com.example.model.GraphView
import com.example.model.OpenApiExecutionResult
import com.example.model.RemoteCacheEndpoint
import com.example.model.RemoteCacheMetrics
import com.example.model.SelectionMode
import com.example.model.ShowcaseCompany
import com.example.model.StickyNoteAnnotation
import com.example.model.StickyNoteColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.WebSocket
import java.util.UUID

sealed interface ConnectionStatus {
    data object PresetMode : ConnectionStatus
    data object Connecting : ConnectionStatus
    data class Connected(val hostPort: String) : ConnectionStatus
    data class Error(val message: String) : ConnectionStatus
}

data class DevtoolsUiState(
    val presets: List<DevtoolsPreset> = TurborepoCatalog.devtoolsPresets,
    val activePresetId: String = TurborepoCatalog.devtoolsPresets.first().id,
    val graphState: GraphState = TurborepoCatalog.devtoolsPresets.first().graphState,
    val view: GraphView = GraphView.PACKAGES,
    val layout: GraphLayoutResult = GraphLayoutEngine.layout(
        TurborepoCatalog.devtoolsPresets.first().graphState,
        GraphView.PACKAGES
    ),
    val selectedNodeId: String? = null,
    val selectionMode: SelectionMode = SelectionMode.NONE,
    val highlightedNodeIds: Set<String>? = null,
    val searchQuery: String = "",
    val showDisconnected: Boolean = false,
    val connectionStatus: ConnectionStatus = ConnectionStatus.PresetMode,
    val wsHost: String = "10.0.2.2",
    val wsPort: String = "9001",
    val wsToken: String = ""
)

data class DocsUiState(
    val selectedCategory: DocCategory? = null,
    val searchQuery: String = "",
    val articles: List<DocArticle> = TurborepoCatalog.docsArticles
)

data class OpenApiUiState(
    val endpoints: List<RemoteCacheEndpoint> = OpenApiCatalog.endpoints,
    val selectedEndpointId: String = OpenApiCatalog.endpoints.first().id,
    val baseUrl: String = OpenApiCatalog.DEFAULT_BASE_URL,
    val bearerToken: String = "",
    val teamId: String = "",
    val artifactHash: String = "a1b2c3d4e5f67890",
    val customRequestBody: String = "",
    val isExecuting: Boolean = false,
    val executionResult: OpenApiExecutionResult? = null
)

enum class BuildGraphSubTab {
    GRAPH, ANALYTICS, COMPARE, LIVE_WS
}

data class BuildGraphUiState(
    val snapshot: BuildGraphSnapshot,
    val layout: BuildGraphLayout = BuildGraphLayoutEngine.layout(snapshot.tasks, snapshot.edges),
    val selectedTaskId: String? = null,
    val dependencyPath: DependencyPathResult? = null,
    val searchQuery: String = "",
    val hiddenStatuses: Set<BuildTaskStatus> = emptySet(),
    val stickyNotes: List<StickyNoteAnnotation> = snapshot.defaultNotes,
    val isLoading: Boolean = false,
    val isDetailsExpanded: Boolean = true,
    val activeSubTab: BuildGraphSubTab = BuildGraphSubTab.GRAPH,
    val selectedTrendTaskId: String? = null,
    val compareTaskAId: String? = snapshot.tasks.find { it.id == "web#build" }?.id ?: snapshot.tasks.firstOrNull()?.id,
    val compareTaskBId: String? = snapshot.tasks.find { it.id == "docs#build" }?.id ?: snapshot.tasks.getOrNull(1)?.id
)

data class TurborepoUiState(
    val isDarkTheme: Boolean = true,
    val metrics: RemoteCacheMetrics = RemoteCacheMetrics(
        totalHoursSaved = 1_666_667L,
        remoteCacheMinutesSaved = 50_000_000L,
        localCacheMinutesSaved = 50_000_000L,
        isLive = false
    ),
    val selectedPackageManager: String = "npm",
    val buildGraph: BuildGraphUiState,
    val devtools: DevtoolsUiState = DevtoolsUiState(),
    val docs: DocsUiState = DocsUiState(),
    val openApi: OpenApiUiState = OpenApiUiState(),
    val blogPosts: List<BlogPost> = BlogAndShowcaseCatalog.blogPosts,
    val showcaseCompanies: List<ShowcaseCompany> = BlogAndShowcaseCatalog.showcaseCompanies,
    val showcaseSearchQuery: String = ""
)

class TurborepoViewModel(
    private val networkClient: RemoteCacheNetworkClient = RemoteCacheNetworkClient(),
    private val buildGraphRepository: MockBuildGraphRepository = MockBuildGraphRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TurborepoUiState(
            buildGraph = BuildGraphUiState(snapshot = buildGraphRepository.getInitialSnapshot())
        )
    )
    val uiState: StateFlow<TurborepoUiState> = _uiState.asStateFlow()

    private var activeWebSocket: WebSocket? = null

    init {
        refreshRemoteCacheMetrics()
        refreshBuildGraph()
    }

    fun toggleTheme() {
        _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun refreshRemoteCacheMetrics() {
        viewModelScope.launch {
            val metrics = networkClient.fetchRemoteCacheMetrics()
            _uiState.update { it.copy(metrics = metrics) }
        }
    }

    fun selectPackageManager(pm: String) {
        _uiState.update { it.copy(selectedPackageManager = pm) }
    }

    // --- Build Graph & Analytics Actions ---

    fun refreshBuildGraph() {
        viewModelScope.launch {
            _uiState.update { it.copy(buildGraph = it.buildGraph.copy(isLoading = true)) }
            val snapshot = buildGraphRepository.fetchBuildGraph()
            _uiState.update { state ->
                val layout = BuildGraphLayoutEngine.layout(snapshot.tasks, snapshot.edges)
                val keepSelected = state.buildGraph.selectedTaskId?.takeIf { id -> snapshot.tasks.any { it.id == id } }
                val depPath = BuildGraphLayoutEngine.computeFullDependencyPath(keepSelected, layout)
                state.copy(
                    buildGraph = state.buildGraph.copy(
                        snapshot = snapshot,
                        layout = layout,
                        selectedTaskId = keepSelected,
                        dependencyPath = depPath,
                        isLoading = false
                    )
                )
            }
        }
    }

    fun selectBuildGraphSubTab(tab: BuildGraphSubTab) {
        _uiState.update { it.copy(buildGraph = it.buildGraph.copy(activeSubTab = tab)) }
    }

    fun selectBuildTask(taskId: String) {
        _uiState.update { state ->
            val bg = state.buildGraph
            val depPath = BuildGraphLayoutEngine.computeFullDependencyPath(taskId, bg.layout)
            state.copy(
                buildGraph = bg.copy(
                    selectedTaskId = taskId,
                    dependencyPath = depPath,
                    isDetailsExpanded = true
                )
            )
        }
    }

    fun clearBuildTaskSelection() {
        _uiState.update {
            it.copy(
                buildGraph = it.buildGraph.copy(
                    selectedTaskId = null,
                    dependencyPath = null
                )
            )
        }
    }

    fun toggleDetailsExpanded() {
        _uiState.update {
            it.copy(buildGraph = it.buildGraph.copy(isDetailsExpanded = !it.buildGraph.isDetailsExpanded))
        }
    }

    fun updateBuildGraphSearch(query: String) {
        _uiState.update { it.copy(buildGraph = it.buildGraph.copy(searchQuery = query)) }
    }

    fun toggleStatusFilter(status: BuildTaskStatus) {
        _uiState.update { state ->
            val cur = state.buildGraph.hiddenStatuses
            val next = if (status in cur) cur - status else cur + status
            state.copy(buildGraph = state.buildGraph.copy(hiddenStatuses = next))
        }
    }

    fun resetStatusFilters() {
        _uiState.update { it.copy(buildGraph = it.buildGraph.copy(hiddenStatuses = emptySet())) }
    }

    fun addStickyNote(text: String, color: StickyNoteColor) {
        _uiState.update { state ->
            val idx = state.buildGraph.stickyNotes.size
            val newNote = StickyNoteAnnotation(
                id = UUID.randomUUID().toString().take(8),
                text = text,
                graphX = -260f + (idx % 3) * 190f,
                graphY = 120f + (idx / 3) * 110f,
                color = color
            )
            state.copy(buildGraph = state.buildGraph.copy(stickyNotes = state.buildGraph.stickyNotes + newNote))
        }
    }

    fun updateStickyNote(noteId: String, text: String, color: StickyNoteColor) {
        _uiState.update { state ->
            val updated = state.buildGraph.stickyNotes.map { note ->
                if (note.id == noteId) note.copy(text = text, color = color) else note
            }
            state.copy(buildGraph = state.buildGraph.copy(stickyNotes = updated))
        }
    }

    fun moveStickyNote(noteId: String, dx: Float, dy: Float) {
        _uiState.update { state ->
            val updated = state.buildGraph.stickyNotes.map { note ->
                if (note.id == noteId) note.copy(graphX = note.graphX + dx, graphY = note.graphY + dy) else note
            }
            state.copy(buildGraph = state.buildGraph.copy(stickyNotes = updated))
        }
    }

    fun deleteStickyNote(noteId: String) {
        _uiState.update { state ->
            state.copy(
                buildGraph = state.buildGraph.copy(
                    stickyNotes = state.buildGraph.stickyNotes.filterNot { it.id == noteId }
                )
            )
        }
    }

    fun selectTrendTask(taskId: String?) {
        _uiState.update { it.copy(buildGraph = it.buildGraph.copy(selectedTrendTaskId = taskId)) }
    }

    fun setCompareTaskA(taskId: String) {
        _uiState.update { it.copy(buildGraph = it.buildGraph.copy(compareTaskAId = taskId)) }
    }

    fun setCompareTaskB(taskId: String) {
        _uiState.update { it.copy(buildGraph = it.buildGraph.copy(compareTaskBId = taskId)) }
    }

    fun swapCompareTasks() {
        _uiState.update { state ->
            val bg = state.buildGraph
            state.copy(buildGraph = bg.copy(compareTaskAId = bg.compareTaskBId, compareTaskBId = bg.compareTaskAId))
        }
    }

    // --- Devtools Actions ---

    fun selectDevtoolsPreset(presetId: String) {
        disconnectWebSocket(resetToPreset = false)
        val preset = TurborepoCatalog.devtoolsPresets.find { it.id == presetId } ?: return
        _uiState.update { state ->
            val currentView = state.devtools.view
            val layout = GraphLayoutEngine.layout(preset.graphState, currentView)
            state.copy(
                devtools = state.devtools.copy(
                    activePresetId = preset.id,
                    graphState = preset.graphState,
                    layout = layout,
                    selectedNodeId = null,
                    selectionMode = SelectionMode.NONE,
                    highlightedNodeIds = null,
                    connectionStatus = ConnectionStatus.PresetMode
                )
            )
        }
    }

    fun switchGraphView(view: GraphView) {
        _uiState.update { state ->
            val layout = GraphLayoutEngine.layout(state.devtools.graphState, view)
            state.copy(
                devtools = state.devtools.copy(
                    view = view,
                    layout = layout,
                    selectedNodeId = null,
                    selectionMode = SelectionMode.NONE,
                    highlightedNodeIds = null
                )
            )
        }
    }

    fun onGraphNodeClick(nodeId: String) {
        _uiState.update { state ->
            val dt = state.devtools
            val (nextNodeId, nextMode) = if (dt.selectedNodeId == nodeId) {
                val cycled = dt.selectionMode.nextCycle()
                if (cycled == SelectionMode.NONE) null to SelectionMode.NONE else nodeId to cycled
            } else {
                nodeId to SelectionMode.DIRECT
            }
            val highlighted = GraphLayoutEngine.getHighlightedNodes(
                nextNodeId,
                nextMode,
                dt.layout.adjacencyMaps
            )
            state.copy(
                devtools = dt.copy(
                    selectedNodeId = nextNodeId,
                    selectionMode = nextMode,
                    highlightedNodeIds = highlighted
                )
            )
        }
    }

    fun setSelectionMode(mode: SelectionMode) {
        _uiState.update { state ->
            val dt = state.devtools
            val nodeId = if (mode == SelectionMode.NONE) null else dt.selectedNodeId
            val highlighted = GraphLayoutEngine.getHighlightedNodes(
                nodeId,
                mode,
                dt.layout.adjacencyMaps
            )
            state.copy(
                devtools = dt.copy(
                    selectedNodeId = nodeId,
                    selectionMode = mode,
                    highlightedNodeIds = highlighted
                )
            )
        }
    }

    fun clearGraphSelection() {
        setSelectionMode(SelectionMode.NONE)
    }

    fun updateDevtoolsSearch(query: String) {
        _uiState.update { it.copy(devtools = it.devtools.copy(searchQuery = query)) }
    }

    fun toggleShowDisconnected() {
        _uiState.update {
            it.copy(devtools = it.devtools.copy(showDisconnected = !it.devtools.showDisconnected))
        }
    }

    fun updateWsConfig(host: String, port: String, token: String) {
        _uiState.update {
            it.copy(
                devtools = it.devtools.copy(
                    wsHost = host,
                    wsPort = port,
                    wsToken = token
                )
            )
        }
    }

    fun connectLiveDevtools(host: String, port: String, token: String) {
        disconnectWebSocket(resetToPreset = false)
        _uiState.update {
            it.copy(
                devtools = it.devtools.copy(
                    wsHost = host,
                    wsPort = port,
                    wsToken = token,
                    connectionStatus = ConnectionStatus.Connecting
                )
            )
        }

        activeWebSocket = networkClient.connectDevtoolsWebSocket(
            host = host,
            port = port,
            token = token,
            onConnected = {
                _uiState.update { state ->
                    state.copy(
                        devtools = state.devtools.copy(
                            connectionStatus = ConnectionStatus.Connected("${host.ifBlank { "10.0.2.2" }}:${port.ifBlank { "9001" }}")
                        )
                    )
                }
            },
            onGraphReceived = { graphState ->
                _uiState.update { state ->
                    val layout = GraphLayoutEngine.layout(graphState, state.devtools.view)
                    state.copy(
                        devtools = state.devtools.copy(
                            graphState = graphState,
                            layout = layout,
                            selectedNodeId = null,
                            selectionMode = SelectionMode.NONE,
                            highlightedNodeIds = null
                        )
                    )
                }
            },
            onError = { msg ->
                _uiState.update { state ->
                    state.copy(
                        devtools = state.devtools.copy(
                            connectionStatus = ConnectionStatus.Error(msg)
                        )
                    )
                }
            },
            onDisconnected = {
                _uiState.update { state ->
                    if (state.devtools.connectionStatus is ConnectionStatus.Connected) {
                        state.copy(
                            devtools = state.devtools.copy(
                                connectionStatus = ConnectionStatus.Error("Disconnected from turbo devtools")
                            )
                        )
                    } else {
                        state
                    }
                }
            }
        )
    }

    fun disconnectWebSocket(resetToPreset: Boolean = true) {
        activeWebSocket?.close(1000, "User disconnected")
        activeWebSocket = null
        if (resetToPreset) {
            selectDevtoolsPreset(_uiState.value.devtools.activePresetId)
        }
    }

    // --- Docs Actions ---

    fun selectDocCategory(category: DocCategory?) {
        _uiState.update { it.copy(docs = it.docs.copy(selectedCategory = category)) }
    }

    fun updateDocsSearch(query: String) {
        _uiState.update { it.copy(docs = it.docs.copy(searchQuery = query)) }
    }

    fun getDocArticle(articleId: String): DocArticle? =
        _uiState.value.docs.articles.find { it.id == articleId }

    // --- OpenAPI Actions ---

    fun selectOpenApiEndpoint(endpointId: String) {
        val endpoint = OpenApiCatalog.endpoints.find { it.id == endpointId } ?: return
        _uiState.update { state ->
            state.copy(
                openApi = state.openApi.copy(
                    selectedEndpointId = endpointId,
                    customRequestBody = endpoint.requestBodySample.orEmpty(),
                    executionResult = null
                )
            )
        }
    }

    fun updateOpenApiConfig(
        baseUrl: String = _uiState.value.openApi.baseUrl,
        bearerToken: String = _uiState.value.openApi.bearerToken,
        teamId: String = _uiState.value.openApi.teamId,
        artifactHash: String = _uiState.value.openApi.artifactHash,
        customBody: String = _uiState.value.openApi.customRequestBody
    ) {
        _uiState.update { state ->
            state.copy(
                openApi = state.openApi.copy(
                    baseUrl = baseUrl,
                    bearerToken = bearerToken,
                    teamId = teamId,
                    artifactHash = artifactHash,
                    customRequestBody = customBody
                )
            )
        }
    }

    fun executeSelectedEndpoint() {
        val apiState = _uiState.value.openApi
        val endpoint = apiState.endpoints.find { it.id == apiState.selectedEndpointId } ?: return

        _uiState.update { it.copy(openApi = it.openApi.copy(isExecuting = true)) }
        viewModelScope.launch {
            val result = networkClient.executeEndpoint(
                baseUrl = apiState.baseUrl,
                bearerToken = apiState.bearerToken,
                teamId = apiState.teamId,
                artifactHash = apiState.artifactHash,
                endpoint = endpoint,
                customBody = apiState.customRequestBody
            )
            _uiState.update { state ->
                state.copy(
                    openApi = state.openApi.copy(
                        isExecuting = false,
                        executionResult = result
                    )
                )
            }
        }
    }

    // --- Blog & Showcase Actions ---

    fun getBlogPost(postId: String): BlogPost? =
        _uiState.value.blogPosts.find { it.id == postId }

    fun updateShowcaseSearch(query: String) {
        _uiState.update { it.copy(showcaseSearchQuery = query) }
    }

    override fun onCleared() {
        super.onCleared()
        activeWebSocket?.close(1000, "ViewModel cleared")
    }
}
