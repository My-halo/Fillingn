package com.example.data

import com.example.model.GraphState
import com.example.model.OpenApiExecutionResult
import com.example.model.RemoteCacheEndpoint
import com.example.model.RemoteCacheMetrics
import com.example.model.ServerMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

class RemoteCacheNetworkClient {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    fun connectDevtoolsWebSocket(
        host: String,
        port: String,
        token: String,
        onConnected: () -> Unit,
        onGraphReceived: (GraphState) -> Unit,
        onError: (String) -> Unit,
        onDisconnected: () -> Unit
    ): WebSocket {
        val cleanHost = host.trim().ifBlank { "10.0.2.2" }
        val cleanPort = port.trim().ifBlank { "9001" }
        val url = buildString {
            append("ws://")
            append(cleanHost)
            append(":")
            append(cleanPort)
            if (token.isNotBlank()) {
                append("/?token=")
                append(token.trim())
            }
        }

        val request = Request.Builder().url(url).build()
        return client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                onConnected()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val msg = json.decodeFromString<ServerMessage>(text)
                    when (msg.type) {
                        "init", "update" -> msg.data?.let(onGraphReceived)
                        "ping" -> webSocket.send("""{"type":"pong"}""")
                        "error" -> onError(msg.message ?: "Devtools server returned an error")
                    }
                } catch (e: Exception) {
                    onError("Failed to parse devtools message: ${e.localizedMessage ?: "unknown"}")
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                onDisconnected()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                onDisconnected()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                onError(t.localizedMessage ?: "Connection failed")
                onDisconnected()
            }
        })
    }

    suspend fun executeEndpoint(
        baseUrl: String,
        bearerToken: String,
        teamId: String,
        artifactHash: String,
        endpoint: RemoteCacheEndpoint,
        customBody: String
    ): OpenApiExecutionResult = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            val normalizedBase = baseUrl.trim().trimEnd('/')
            val resolvedPath = endpoint.path.replace("{hash}", artifactHash.trim().ifBlank { "a1b2c3d4e5f67890" })
            val urlWithQuery = buildString {
                append(normalizedBase)
                append(resolvedPath)
                if (teamId.isNotBlank()) {
                    append("?teamId=")
                    append(teamId.trim())
                }
            }

            val builder = Request.Builder().url(urlWithQuery)
            if (bearerToken.isNotBlank()) {
                builder.header("Authorization", "Bearer ${bearerToken.trim()}")
            }
            builder.header("Accept", "application/json")

            val jsonMedia = "application/json; charset=utf-8".toMediaType()
            when (endpoint.method) {
                com.example.model.HttpMethod.GET -> builder.get()
                com.example.model.HttpMethod.HEAD -> builder.head()
                com.example.model.HttpMethod.POST -> {
                    val payload = customBody.ifBlank { endpoint.requestBodySample ?: "{}" }
                    builder.post(payload.toRequestBody(jsonMedia))
                }
                com.example.model.HttpMethod.PUT -> {
                    val payload = customBody.ifBlank { "sample-artifact-bytes" }
                    builder.put(payload.toRequestBody("application/octet-stream".toMediaType()))
                }
            }

            client.newCall(builder.build()).execute().use { response ->
                val elapsed = System.currentTimeMillis() - start
                val headers = response.headers.toMultimap().mapValues { it.value.joinToString(", ") }
                val bodyString = response.body?.string().orEmpty()
                OpenApiExecutionResult(
                    endpointId = endpoint.id,
                    statusCode = response.code,
                    durationMs = elapsed,
                    responseHeaders = headers,
                    responseBody = bodyString.ifBlank { "(Empty body — HTTP ${response.code} ${response.message})" },
                    isSuccess = response.isSuccessful
                )
            }
        } catch (e: Exception) {
            OpenApiExecutionResult(
                endpointId = endpoint.id,
                statusCode = 0,
                durationMs = System.currentTimeMillis() - start,
                responseHeaders = emptyMap(),
                responseBody = "",
                isSuccess = false,
                errorMessage = e.localizedMessage ?: "Network request failed"
            )
        }
    }

    suspend fun fetchRemoteCacheMetrics(): RemoteCacheMetrics = withContext(Dispatchers.IO) {
        // Matches apps/docs/app/api/remote-cache-minutes-saved/route.ts fallback & live pattern
        try {
            val request = Request.Builder()
                .url("https://turborepo.dev/api/remote-cache-minutes-saved")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val raw = response.body?.string().orEmpty()
                    val parsed = json.decodeFromString<MinutesSavedDto>(raw)
                    val totalHours = parsed.total / 60L
                    return@withContext RemoteCacheMetrics(
                        totalHoursSaved = totalHours,
                        remoteCacheMinutesSaved = parsed.remoteCacheMinutesSaved,
                        localCacheMinutesSaved = parsed.localCacheMinutesSaved,
                        isLive = true
                    )
                }
            }
        } catch (_: Exception) {
            // Fallback offline/sandbox estimate matching route.ts structure
        }
        RemoteCacheMetrics(
            totalHoursSaved = 1_666_667L,
            remoteCacheMinutesSaved = 50_000_000L,
            localCacheMinutesSaved = 50_000_000L,
            isLive = false
        )
    }

    @kotlinx.serialization.Serializable
    private data class MinutesSavedDto(
        val total: Long,
        val remoteCacheMinutesSaved: Long,
        val localCacheMinutesSaved: Long
    )
}
