package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OpenApiCatalog
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.HttpMethodBadge
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.TurboAzure
import com.example.ui.theme.TurboEmerald
import com.example.ui.theme.TurboRose
import com.example.viewmodel.OpenApiUiState

@Composable
fun OpenApiScreen(
    state: OpenApiUiState,
    onSelectEndpoint: (String) -> Unit,
    onUpdateBaseUrl: (String) -> Unit,
    onUpdateToken: (String) -> Unit,
    onUpdateTeamId: (String) -> Unit,
    onUpdateHash: (String) -> Unit,
    onUpdateBody: (String) -> Unit,
    onExecuteRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedEndpoint = state.endpoints.find { it.id == state.selectedEndpointId }
        ?: state.endpoints.first()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Illustration Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_remote_cache_banner),
                            contentDescription = stringResource(id = R.string.cd_remote_cache_banner),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                                    )
                                )
                        )
                    }
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = OpenApiCatalog.SPEC_TITLE,
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = OpenApiCatalog.SPEC_VERSION,
                            style = MonoLabelStyle,
                            color = TurboAzure
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "HTTP interface for self-hosted and Vercel Remote Cache servers. Select an endpoint below to inspect schemas or test a live request.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Endpoint Selector List
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Endpoints (${state.endpoints.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                state.endpoints.forEach { endpoint ->
                    val isSelected = endpoint.id == selectedEndpoint.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectEndpoint(endpoint.id) }
                            .testTag("openapi_endpoint_${endpoint.id}"),
                        color = if (isSelected) TurboAzure.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) TurboAzure else MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HttpMethodBadge(method = endpoint.method)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = endpoint.path,
                                    style = MonoLabelStyle.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = endpoint.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected Endpoint Specification & Live Runner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HttpMethodBadge(method = selectedEndpoint.method)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = selectedEndpoint.path,
                            style = MonoLabelStyle.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Text(
                        text = selectedEndpoint.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Parameters",
                        style = MaterialTheme.typography.titleSmall
                    )
                    selectedEndpoint.parameters.forEach { param ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = param.name,
                                        style = MonoLabelStyle.copy(fontWeight = FontWeight.SemiBold),
                                        color = TurboAzure
                                    )
                                    Text(
                                        text = "(${param.location}${if (param.required) ", required" else ""})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = param.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    selectedEndpoint.responses.forEach { resp ->
                        if (resp.sampleJson != null) {
                            CodeBlockCard(
                                title = "Response ${resp.statusCode} — ${resp.description}",
                                code = resp.sampleJson
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "Live Request Tester",
                        style = MaterialTheme.typography.titleMedium
                    )

                    OutlinedTextField(
                        value = state.baseUrl,
                        onValueChange = onUpdateBaseUrl,
                        label = { Text("Server Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.bearerToken,
                        onValueChange = onUpdateToken,
                        label = { Text("Bearer Token (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = state.teamId,
                            onValueChange = onUpdateTeamId,
                            label = { Text("teamId (optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedEndpoint.path.contains("{hash}")) {
                            OutlinedTextField(
                                value = state.artifactHash,
                                onValueChange = onUpdateHash,
                                label = { Text("Artifact Hash") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (selectedEndpoint.requestBodySample != null) {
                        OutlinedTextField(
                            value = state.customRequestBody,
                            onValueChange = onUpdateBody,
                            label = { Text("Request Body") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = onExecuteRequest,
                        enabled = !state.isExecuting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("execute_openapi_button")
                    ) {
                        if (state.isExecuting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sending request...")
                        } else {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Send ${selectedEndpoint.method.label} Request")
                        }
                    }

                    state.executionResult?.let { res ->
                        val statusColor = if (res.isSuccess) TurboEmerald else TurboRose
                        Surface(
                            color = statusColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = if (res.statusCode > 0) {
                                        "HTTP ${res.statusCode} • ${res.durationMs} ms"
                                    } else {
                                        "Request Error • ${res.durationMs} ms"
                                    },
                                    style = MonoLabelStyle.copy(fontWeight = FontWeight.SemiBold),
                                    color = statusColor
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = res.errorMessage ?: res.responseBody,
                                    style = MonoLabelStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
