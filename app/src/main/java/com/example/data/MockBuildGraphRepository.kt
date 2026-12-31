package com.example.data

import com.example.model.BuildEdge
import com.example.model.BuildGraphSnapshot
import com.example.model.BuildRunOutcome
import com.example.model.BuildRunRecord
import com.example.model.BuildTaskNode
import com.example.model.BuildTaskStatus
import com.example.model.CacheStatus
import com.example.model.LogLevel
import com.example.model.StickyNoteAnnotation
import com.example.model.StickyNoteColor
import com.example.model.TaskLogEntry
import kotlinx.coroutines.delay

class MockBuildGraphRepository {
    private var fetchIndex = 0

    suspend fun fetchBuildGraph(): BuildGraphSnapshot {
        // Simulate async repository/API fetch
        delay(350)
        val snapshot = if (fetchIndex % 2 == 0) primarySnapshot() else secondarySnapshot()
        fetchIndex++
        return snapshot
    }

    fun getInitialSnapshot(): BuildGraphSnapshot = primarySnapshot()

    private fun primarySnapshot(): BuildGraphSnapshot {
        val tasks = listOf(
            BuildTaskNode(
                id = "@repo/types#build",
                packageName = "@repo/types",
                taskName = "build",
                script = "tsc --build",
                status = BuildTaskStatus.CACHED,
                durationMs = 140,
                startOffsetMs = 0,
                cacheStatus = CacheStatus.REMOTE_HIT,
                cacheHash = "9a3f8c12e4b017d6",
                savedMs = 1820,
                cpuPercent = 12,
                memoryMb = 148,
                inputFilesCount = 42,
                outputSizeKb = 310,
                isCriticalPath = true,
                logs = listOf(
                    TaskLogEntry("20:45:01.012", LogLevel.CACHE, "cache hit, replaying logs 9a3f8c12e4b017d6"),
                    TaskLogEntry("20:45:01.045", LogLevel.INFO, "Restored 42 declaration files from Remote Cache (Vercel)"),
                    TaskLogEntry("20:45:01.140", LogLevel.INFO, "Completed in 140ms (saved 1.82s)")
                )
            ),
            BuildTaskNode(
                id = "@repo/utils#build",
                packageName = "@repo/utils",
                taskName = "build",
                script = "tsup src/index.ts --dts",
                status = BuildTaskStatus.SUCCESS,
                durationMs = 1320,
                startOffsetMs = 0,
                cacheStatus = CacheStatus.MISS,
                cacheHash = "4e7b2d91f5c301aa",
                savedMs = 0,
                cpuPercent = 58,
                memoryMb = 312,
                inputFilesCount = 67,
                outputSizeKb = 485,
                isCriticalPath = false,
                logs = listOf(
                    TaskLogEntry("20:45:01.020", LogLevel.CACHE, "cache miss, executing 4e7b2d91f5c301aa"),
                    TaskLogEntry("20:45:01.410", LogLevel.INFO, "CLI Building entry: src/index.ts"),
                    TaskLogEntry("20:45:01.890", LogLevel.INFO, "ESM dist/index.mjs 18.42 KB"),
                    TaskLogEntry("20:45:02.310", LogLevel.INFO, "DTS Build success in 910ms"),
                    TaskLogEntry("20:45:02.340", LogLevel.CACHE, "Uploaded artifact 485KB to Remote Cache")
                )
            ),
            BuildTaskNode(
                id = "@repo/ui#build",
                packageName = "@repo/ui",
                taskName = "build",
                script = "tsup src/index.tsx --dts",
                status = BuildTaskStatus.SUCCESS,
                durationMs = 2480,
                startOffsetMs = 160,
                cacheStatus = CacheStatus.MISS,
                cacheHash = "7c12a0f4b8e29430",
                savedMs = 0,
                cpuPercent = 76,
                memoryMb = 540,
                inputFilesCount = 138,
                outputSizeKb = 1240,
                isCriticalPath = true,
                logs = listOf(
                    TaskLogEntry("20:45:01.160", LogLevel.CACHE, "cache miss, executing 7c12a0f4b8e29430"),
                    TaskLogEntry("20:45:01.520", LogLevel.INFO, "Bundling 48 design-system components..."),
                    TaskLogEntry("20:45:02.410", LogLevel.WARN, "Unused export 'LegacyTooltip' in src/tooltip.tsx"),
                    TaskLogEntry("20:45:03.640", LogLevel.INFO, "Build completed in 2.48s")
                )
            ),
            BuildTaskNode(
                id = "@repo/api-client#build",
                packageName = "@repo/api-client",
                taskName = "build",
                script = "tsc --build && node scripts/gen.mjs",
                status = BuildTaskStatus.CACHED,
                durationMs = 210,
                startOffsetMs = 160,
                cacheStatus = CacheStatus.LOCAL_HIT,
                cacheHash = "2b9f4e77d1c83201",
                savedMs = 2150,
                cpuPercent = 9,
                memoryMb = 112,
                inputFilesCount = 54,
                outputSizeKb = 620,
                isCriticalPath = false,
                logs = listOf(
                    TaskLogEntry("20:45:01.165", LogLevel.CACHE, "cache hit (local), replaying logs 2b9f4e77d1c83201"),
                    TaskLogEntry("20:45:01.375", LogLevel.INFO, "Restored OpenAPI generated client in 210ms")
                )
            ),
            BuildTaskNode(
                id = "web#lint",
                packageName = "web",
                taskName = "lint",
                script = "eslint --max-warnings 0",
                status = BuildTaskStatus.CACHED,
                durationMs = 190,
                startOffsetMs = 1350,
                cacheStatus = CacheStatus.REMOTE_HIT,
                cacheHash = "6d41c8b0a9f1552e",
                savedMs = 3100,
                cpuPercent = 10,
                memoryMb = 164,
                inputFilesCount = 214,
                outputSizeKb = 12,
                logs = listOf(
                    TaskLogEntry("20:45:02.350", LogLevel.CACHE, "cache hit, replaying logs 6d41c8b0a9f1552e"),
                    TaskLogEntry("20:45:02.540", LogLevel.INFO, "0 errors, 0 warnings")
                )
            ),
            BuildTaskNode(
                id = "web#build",
                packageName = "web",
                taskName = "build",
                script = "next build",
                status = BuildTaskStatus.RUNNING,
                durationMs = 4650,
                startOffsetMs = 2660,
                cacheStatus = CacheStatus.MISS,
                cacheHash = "f12d84a90ce7311b",
                savedMs = 0,
                cpuPercent = 91,
                memoryMb = 1280,
                inputFilesCount = 412,
                outputSizeKb = 8420,
                isCriticalPath = true,
                logs = listOf(
                    TaskLogEntry("20:45:03.660", LogLevel.CACHE, "cache miss, executing f12d84a90ce7311b"),
                    TaskLogEntry("20:45:04.010", LogLevel.INFO, "Next.js 16.0.2 (Turbopack)"),
                    TaskLogEntry("20:45:05.840", LogLevel.INFO, "Compiling /dashboard, /billing, /settings..."),
                    TaskLogEntry("20:45:07.120", LogLevel.INFO, "Generating static pages (18/26)...")
                )
            ),
            BuildTaskNode(
                id = "docs#build",
                packageName = "docs",
                taskName = "build",
                script = "next build",
                status = BuildTaskStatus.SUCCESS,
                durationMs = 3120,
                startOffsetMs = 2660,
                cacheStatus = CacheStatus.MISS,
                cacheHash = "8e01fa339b7d420c",
                savedMs = 0,
                cpuPercent = 68,
                memoryMb = 890,
                inputFilesCount = 290,
                outputSizeKb = 5140,
                logs = listOf(
                    TaskLogEntry("20:45:03.665", LogLevel.CACHE, "cache miss, executing 8e01fa339b7d420c"),
                    TaskLogEntry("20:45:04.520", LogLevel.INFO, "MDX content compiled (142 pages)"),
                    TaskLogEntry("20:45:06.785", LogLevel.INFO, "Static export finished in 3.12s")
                )
            ),
            BuildTaskNode(
                id = "api#build",
                packageName = "api",
                taskName = "build",
                script = "tsc --build && esbuild dist/server.js",
                status = BuildTaskStatus.FAILED,
                durationMs = 1940,
                startOffsetMs = 1350,
                cacheStatus = CacheStatus.MISS,
                cacheHash = "c509e1234a8d6f00",
                savedMs = 0,
                cpuPercent = 63,
                memoryMb = 420,
                inputFilesCount = 119,
                outputSizeKb = 0,
                logs = listOf(
                    TaskLogEntry("20:45:02.350", LogLevel.CACHE, "cache miss, executing c509e1234a8d6f00"),
                    TaskLogEntry("20:45:03.110", LogLevel.WARN, "Deprecated env key RATE_LIMIT_MAX found"),
                    TaskLogEntry("20:45:04.240", LogLevel.ERROR, "src/routes/cache.ts(48,14): error TS2345: Argument of type 'string | undefined' is not assignable to parameter of type 'string'"),
                    TaskLogEntry("20:45:04.290", LogLevel.ERROR, "ELIFECYCLE Command failed with exit code 2.")
                )
            ),
            BuildTaskNode(
                id = "web#test-e2e",
                packageName = "web",
                taskName = "test-e2e",
                script = "playwright test",
                status = BuildTaskStatus.PENDING,
                durationMs = 2850,
                startOffsetMs = 7350,
                cacheStatus = CacheStatus.DISABLED,
                cacheHash = "—",
                savedMs = 0,
                cpuPercent = 0,
                memoryMb = 0,
                inputFilesCount = 86,
                outputSizeKb = 0,
                isCriticalPath = true,
                logs = listOf(
                    TaskLogEntry("20:45:01.000", LogLevel.INFO, "Waiting for upstream dependencies: web#build, api#build")
                )
            ),
            BuildTaskNode(
                id = "docs#deploy-preview",
                packageName = "docs",
                taskName = "deploy-preview",
                script = "vercel deploy --prebuilt",
                status = BuildTaskStatus.PENDING,
                durationMs = 1540,
                startOffsetMs = 5820,
                cacheStatus = CacheStatus.DISABLED,
                cacheHash = "—",
                savedMs = 0,
                cpuPercent = 0,
                memoryMb = 0,
                inputFilesCount = 34,
                outputSizeKb = 0,
                logs = listOf(
                    TaskLogEntry("20:45:01.000", LogLevel.INFO, "Queued behind docs#build completion")
                )
            )
        )

        val edges = listOf(
            BuildEdge("@repo/types#build", "@repo/ui#build"),
            BuildEdge("@repo/types#build", "@repo/api-client#build"),
            BuildEdge("@repo/utils#build", "@repo/ui#build"),
            BuildEdge("@repo/utils#build", "api#build"),
            BuildEdge("@repo/utils#build", "web#lint"),
            BuildEdge("@repo/ui#build", "web#build"),
            BuildEdge("@repo/ui#build", "docs#build"),
            BuildEdge("@repo/api-client#build", "web#build"),
            BuildEdge("@repo/api-client#build", "api#build"),
            BuildEdge("web#build", "web#test-e2e"),
            BuildEdge("api#build", "web#test-e2e"),
            BuildEdge("docs#build", "docs#deploy-preview")
        )

        val recentBuilds = listOf(
            BuildRunRecord(41, "a81c2e1", "main", "2d ago", 14_200, BuildRunOutcome.PASSED, 62, mapOf("web#build" to 6100, "docs#build" to 4200, "@repo/ui#build" to 3100, "api#build" to 2400, "@repo/utils#build" to 1600)),
            BuildRunRecord(42, "b04d9f2", "main", "2d ago", 12_850, BuildRunOutcome.PASSED, 70, mapOf("web#build" to 5400, "docs#build" to 3800, "@repo/ui#build" to 2800, "api#build" to 2100, "@repo/utils#build" to 1500)),
            BuildRunRecord(43, "c72e11a", "feat/cache", "1d ago", 16_900, BuildRunOutcome.FAILED, 45, mapOf("web#build" to 7200, "docs#build" to 4400, "@repo/ui#build" to 3500, "api#build" to 3200, "@repo/utils#build" to 1900)),
            BuildRunRecord(44, "d93a5b0", "main", "1d ago", 11_400, BuildRunOutcome.PASSED, 78, mapOf("web#build" to 4950, "docs#build" to 3300, "@repo/ui#build" to 2400, "api#build" to 1950, "@repo/utils#build" to 1350)),
            BuildRunRecord(45, "e11f08c", "main", "18h ago", 9_850, BuildRunOutcome.PASSED, 84, mapOf("web#build" to 4120, "docs#build" to 2900, "@repo/ui#build" to 2100, "api#build" to 1700, "@repo/utils#build" to 1200)),
            BuildRunRecord(46, "f55b72d", "main", "12h ago", 10_600, BuildRunOutcome.PASSED, 76, mapOf("web#build" to 4500, "docs#build" to 3100, "@repo/ui#build" to 2300, "api#build" to 1800, "@repo/utils#build" to 1280)),
            BuildRunRecord(47, "12c4e9b", "fix/auth", "6h ago", 11_950, BuildRunOutcome.PASSED, 68, mapOf("web#build" to 5100, "docs#build" to 3450, "@repo/ui#build" to 2600, "api#build" to 2050, "@repo/utils#build" to 1400)),
            BuildRunRecord(48, "34d8a11", "main", "3h ago", 9_200, BuildRunOutcome.PASSED, 86, mapOf("web#build" to 3980, "docs#build" to 2750, "@repo/ui#build" to 1980, "api#build" to 1620, "@repo/utils#build" to 1180)),
            BuildRunRecord(49, "78e2c40", "feat/ui", "45m ago", 10_180, BuildRunOutcome.PASSED, 80, mapOf("web#build" to 4400, "docs#build" to 3050, "@repo/ui#build" to 2350, "api#build" to 1780, "@repo/utils#build" to 1300)),
            BuildRunRecord(50, "9fceb02", "main", "Now", 10_340, BuildRunOutcome.FAILED, 60, mapOf("web#build" to 4650, "docs#build" to 3120, "@repo/ui#build" to 2480, "api#build" to 1940, "@repo/utils#build" to 1320))
        )

        val defaultNotes = listOf(
            StickyNoteAnnotation(
                id = "note-1",
                text = "Bottleneck: web#build waits for @repo/ui#build before E2E can start.",
                graphX = 250f,
                graphY = 255f,
                color = StickyNoteColor.AMBER
            )
        )

        return BuildGraphSnapshot(
            runId = "run-2026-11-27-050",
            buildNumber = 50,
            repoName = "vercel/turborepo-demo",
            tasks = tasks,
            edges = edges,
            recentBuilds = recentBuilds,
            defaultNotes = defaultNotes
        )
    }

    private fun secondarySnapshot(): BuildGraphSnapshot {
        val base = primarySnapshot()
        val updatedTasks = base.tasks.map { task ->
            when (task.id) {
                "api#build" -> task.copy(
                    status = BuildTaskStatus.SUCCESS,
                    durationMs = 1580,
                    logs = listOf(
                        TaskLogEntry("20:48:11.010", LogLevel.CACHE, "cache miss, executing c509e1234a8d6f99"),
                        TaskLogEntry("20:48:12.590", LogLevel.INFO, "Fixed type guard in src/routes/cache.ts — 0 errors")
                    )
                )
                "web#build" -> task.copy(
                    status = BuildTaskStatus.CACHED,
                    cacheStatus = CacheStatus.REMOTE_HIT,
                    durationMs = 310,
                    savedMs = 4340,
                    logs = listOf(
                        TaskLogEntry("20:48:11.200", LogLevel.CACHE, "cache hit (remote), replaying logs f12d84a90ce7311b"),
                        TaskLogEntry("20:48:11.510", LogLevel.INFO, "Restored .next output in 310ms")
                    )
                )
                "web#test-e2e" -> task.copy(
                    status = BuildTaskStatus.SUCCESS,
                    startOffsetMs = 3200,
                    durationMs = 2210,
                    logs = listOf(
                        TaskLogEntry("20:48:14.200", LogLevel.INFO, "Running 24 Playwright specs across 4 workers..."),
                        TaskLogEntry("20:48:16.410", LogLevel.INFO, "24 passed (2.21s)")
                    )
                )
                "docs#deploy-preview" -> task.copy(
                    status = BuildTaskStatus.SUCCESS,
                    startOffsetMs = 5820,
                    durationMs = 1120,
                    logs = listOf(
                        TaskLogEntry("20:48:16.800", LogLevel.INFO, "Preview ready: https://docs-turbo-51.vercel.app")
                    )
                )
                else -> task
            }
        }
        val updatedBuilds = base.recentBuilds.drop(1) + BuildRunRecord(
            buildNumber = 51,
            commitSha = "aa4e812",
            branch = "main",
            timestampLabel = "Now",
            totalDurationMs = 6_940,
            outcome = BuildRunOutcome.PASSED,
            cacheHitRatePercent = 88,
            taskDurationsMs = mapOf(
                "web#build" to 310,
                "docs#build" to 3120,
                "@repo/ui#build" to 2480,
                "api#build" to 1580,
                "@repo/utils#build" to 1320
            )
        )
        return base.copy(
            runId = "run-2026-11-27-051",
            buildNumber = 51,
            tasks = updatedTasks,
            recentBuilds = updatedBuilds
        )
    }
}
