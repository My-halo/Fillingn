package com.example.data

import com.example.model.ApiParamSpec
import com.example.model.ApiResponseSpec
import com.example.model.HttpMethod
import com.example.model.RemoteCacheEndpoint

object OpenApiCatalog {
    const val SPEC_TITLE = "Turborepo Remote Cache API"
    const val SPEC_VERSION = "1.0.0 (OpenAPI 3.0.3 / v8)"
    const val DEFAULT_BASE_URL = "https://api.vercel.com/v8"

    val endpoints: List<RemoteCacheEndpoint> = listOf(
        RemoteCacheEndpoint(
            id = "get-status",
            operationId = "getArtifactStatus",
            method = HttpMethod.GET,
            path = "/artifacts/status",
            summary = "Get remote caching status",
            description = "Check the status of Remote Caching for the authenticated user or team. Returns enabled, disabled, over_limit, or paused.",
            tag = "artifacts",
            parameters = listOf(
                ApiParamSpec("teamId", "query", false, "Team identifier for multi-tenant cache", "team_123abc"),
                ApiParamSpec("slug", "query", false, "Team slug alternative to teamId", "acme-corp")
            ),
            responses = listOf(
                ApiResponseSpec(
                    "200",
                    "Remote caching status retrieved successfully",
                    """
                    {
                      "status": "enabled"
                    }
                    """.trimIndent()
                ),
                ApiResponseSpec("401", "Unauthorized: Missing or invalid bearer token"),
                ApiResponseSpec("403", "Forbidden: Insufficient permissions")
            )
        ),
        RemoteCacheEndpoint(
            id = "head-artifact",
            operationId = "artifactExists",
            method = HttpMethod.HEAD,
            path = "/artifacts/{hash}",
            summary = "Check if artifact exists",
            description = "Check that a cache artifact with the given content-addressable hash exists. Returns headers only (Content-Length, x-artifact-duration, x-artifact-sha).",
            tag = "artifacts",
            parameters = listOf(
                ApiParamSpec("hash", "path", true, "Content-addressable hex hash of the task inputs", "a1b2c3d4e5f67890"),
                ApiParamSpec("teamId", "query", false, "Team identifier", "team_123abc"),
                ApiParamSpec("slug", "query", false, "Team slug", "acme-corp")
            ),
            responses = listOf(
                ApiResponseSpec("200", "Artifact exists (headers: Content-Length, x-artifact-duration, x-artifact-sha)"),
                ApiResponseSpec("404", "Artifact not found")
            )
        ),
        RemoteCacheEndpoint(
            id = "download-artifact",
            operationId = "downloadArtifact",
            method = HttpMethod.GET,
            path = "/artifacts/{hash}",
            summary = "Download a cache artifact",
            description = "Downloads a gzip-compressed tarball artifact identified by its hash as application/octet-stream, along with signature and duration headers.",
            tag = "artifacts",
            parameters = listOf(
                ApiParamSpec("hash", "path", true, "Artifact content hash", "a1b2c3d4e5f67890"),
                ApiParamSpec("x-artifact-client-ci", "header", false, "CI provider identifier (e.g. github-actions)", "github-actions"),
                ApiParamSpec("x-artifact-client-interactive", "header", false, "1 for interactive shell, 0 for CI", "0")
            ),
            responses = listOf(
                ApiResponseSpec("200", "Binary gzip tarball stream returned with Content-Length and x-artifact-tag"),
                ApiResponseSpec("404", "Artifact not found")
            )
        ),
        RemoteCacheEndpoint(
            id = "upload-artifact",
            operationId = "uploadArtifact",
            method = HttpMethod.PUT,
            path = "/artifacts/{hash}",
            summary = "Upload a cache artifact",
            description = "Uploads a gzip-compressed tarball of cached task outputs under the specified hash. Supports optional HMAC verification tag via x-artifact-tag.",
            tag = "artifacts",
            parameters = listOf(
                ApiParamSpec("hash", "path", true, "Artifact content hash", "a1b2c3d4e5f67890"),
                ApiParamSpec("Content-Length", "header", true, "Artifact size in bytes", "48120"),
                ApiParamSpec("x-artifact-duration", "header", false, "Task generation duration in ms", "1840"),
                ApiParamSpec("x-artifact-tag", "header", false, "Base64 HMAC-SHA256 signature tag", "k9xP...=="),
                ApiParamSpec("x-artifact-sha", "header", false, "Git HEAD commit SHA", "9fceb02")
            ),
            requestBodySample = "<application/octet-stream: gzip tarball of cached outputs>",
            responses = listOf(
                ApiResponseSpec(
                    "202",
                    "Artifact accepted for storage",
                    """
                    {
                      "urls": [
                        "https://cache.example.com/artifacts/a1b2c3d4e5f67890"
                      ]
                    }
                    """.trimIndent()
                )
            )
        ),
        RemoteCacheEndpoint(
            id = "query-artifacts",
            operationId = "queryArtifacts",
            method = HttpMethod.POST,
            path = "/artifacts",
            summary = "Query artifact information",
            description = "Batch-query metadata (size, taskDurationMs, tag) for multiple artifact hashes in a single HTTP request.",
            tag = "artifacts",
            parameters = listOf(
                ApiParamSpec("teamId", "query", false, "Team identifier", "team_123abc"),
                ApiParamSpec("slug", "query", false, "Team slug", "acme-corp")
            ),
            requestBodySample = """
                {
                  "hashes": [
                    "a1b2c3d4e5f67890",
                    "9876fedcba543210"
                  ]
                }
            """.trimIndent(),
            responses = listOf(
                ApiResponseSpec(
                    "200",
                    "Map of artifact hashes to metadata (or null if missing)",
                    """
                    {
                      "a1b2c3d4e5f67890": {
                        "size": 48120,
                        "taskDurationMs": 1840,
                        "tag": "k9xP...=="
                      },
                      "9876fedcba543210": null
                    }
                    """.trimIndent()
                )
            )
        ),
        RemoteCacheEndpoint(
            id = "record-events",
            operationId = "recordCacheEvents",
            method = HttpMethod.POST,
            path = "/artifacts/events",
            summary = "Record cache usage events",
            description = "Records HIT/MISS telemetry events for LOCAL and REMOTE cache lookups to enable analytics and storage optimization.",
            tag = "analytics",
            parameters = listOf(
                ApiParamSpec("x-artifact-client-ci", "header", false, "CI provider identifier", "github-actions"),
                ApiParamSpec("teamId", "query", false, "Team identifier", "team_123abc")
            ),
            requestBodySample = """
                [
                  {
                    "sessionId": "550e8400-e29b-41d4-a716-446655440000",
                    "source": "REMOTE",
                    "event": "HIT",
                    "hash": "a1b2c3d4e5f67890",
                    "duration": 1840
                  }
                ]
            """.trimIndent(),
            responses = listOf(
                ApiResponseSpec("200", "Events recorded successfully")
            )
        )
    )
}
