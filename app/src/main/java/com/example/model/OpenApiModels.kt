package com.example.model

enum class HttpMethod(val label: String) {
    GET("GET"),
    HEAD("HEAD"),
    PUT("PUT"),
    POST("POST")
}

data class ApiParamSpec(
    val name: String,
    val location: String,
    val required: Boolean,
    val description: String,
    val example: String
)

data class ApiResponseSpec(
    val statusCode: String,
    val description: String,
    val sampleJson: String? = null
)

data class RemoteCacheEndpoint(
    val id: String,
    val operationId: String,
    val method: HttpMethod,
    val path: String,
    val summary: String,
    val description: String,
    val tag: String,
    val parameters: List<ApiParamSpec>,
    val requestBodySample: String? = null,
    val responses: List<ApiResponseSpec>
)

data class OpenApiExecutionResult(
    val endpointId: String,
    val statusCode: Int,
    val durationMs: Long,
    val responseHeaders: Map<String, String>,
    val responseBody: String,
    val isSuccess: Boolean,
    val errorMessage: String? = null
)
