package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import com.example.model.BuildGraphLayout
import com.example.model.BuildRunRecord
import com.example.model.BuildTaskNode
import com.example.model.BuildTaskStatus
import com.example.model.DependencyPathResult
import com.example.model.StickyNoteAnnotation
import com.example.model.TaskLogExportPayload
import com.example.model.formatDuration
import com.example.ui.theme.NoteTextDark
import com.example.ui.theme.PathDownstream
import com.example.ui.theme.PathUpstream
import com.example.ui.theme.TurboAzure
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

object GraphExportUtils {
    private val prettyJson = Json { prettyPrint = true }

    fun encodeTaskLogsJson(task: BuildTaskNode): String {
        val timestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        val payload = TaskLogExportPayload(
            exportedAt = timestamp,
            taskId = task.id,
            packageName = task.packageName,
            taskName = task.taskName,
            status = task.status.label,
            durationMs = task.durationMs,
            cacheStatus = task.cacheStatus.label,
            cacheHash = task.cacheHash,
            savedMs = task.savedMs,
            logs = task.logs
        )
        return prettyJson.encodeToString(payload)
    }

    fun saveGraphScreenshotToStorage(
        context: Context,
        buildNumber: Int,
        repoName: String,
        layout: BuildGraphLayout,
        stickyNotes: List<StickyNoteAnnotation>,
        dependencyPath: DependencyPathResult?,
        searchQuery: String,
        hiddenStatuses: Set<BuildTaskStatus>,
        isDarkTheme: Boolean
    ): Result<String> {
        return runCatching {
            val bitmap = renderHighResGraphBitmap(
                buildNumber = buildNumber,
                repoName = repoName,
                layout = layout,
                stickyNotes = stickyNotes,
                dependencyPath = dependencyPath,
                searchQuery = searchQuery,
                hiddenStatuses = hiddenStatuses,
                isDarkTheme = isDarkTheme
            )

            val fileName = "turborepo_graph_build_${buildNumber}_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Turborepo")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore entry")
                resolver.openOutputStream(uri)?.use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        error("Bitmap compression failed")
                    }
                } ?: error("Failed to open output stream")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Pictures/Turborepo/$fileName"
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Turborepo")
                dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
                file.absolutePath
            }
        }
    }

    private fun renderHighResGraphBitmap(
        buildNumber: Int,
        repoName: String,
        layout: BuildGraphLayout,
        stickyNotes: List<StickyNoteAnnotation>,
        dependencyPath: DependencyPathResult?,
        searchQuery: String,
        hiddenStatuses: Set<BuildTaskStatus>,
        isDarkTheme: Boolean
    ): Bitmap {
        val scale = 2.5f
        val padding = 80f
        val headerHeight = 130f
        val legendHeight = 76f

        val contentMinX = minOf(
            layout.boundsMinX,
            stickyNotes.minOfOrNull { it.graphX - 30f } ?: layout.boundsMinX
        )
        val contentMaxX = maxOf(
            layout.boundsMaxX,
            stickyNotes.maxOfOrNull { it.graphX + 210f } ?: layout.boundsMaxX
        )
        val contentMinY = minOf(
            layout.boundsMinY,
            stickyNotes.minOfOrNull { it.graphY - 20f } ?: layout.boundsMinY
        )
        val contentMaxY = maxOf(
            layout.boundsMaxY,
            stickyNotes.maxOfOrNull { it.graphY + 120f } ?: layout.boundsMaxY
        )

        val graphW = (contentMaxX - contentMinX).coerceAtLeast(700f)
        val graphH = (contentMaxY - contentMinY).coerceAtLeast(450f)

        val bitmapW = ((graphW + padding * 2f) * scale).toInt().coerceIn(1200, 3200)
        val bitmapH = ((graphH + headerHeight + legendHeight + padding * 2f) * scale).toInt().coerceIn(900, 3200)

        val bitmap = Bitmap.createBitmap(bitmapW, bitmapH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = if (isDarkTheme) android.graphics.Color.parseColor("#0A0C12") else android.graphics.Color.parseColor("#FAFAFC")
        val cardBg = if (isDarkTheme) android.graphics.Color.parseColor("#11141E") else android.graphics.Color.WHITE
        val textPrimary = if (isDarkTheme) android.graphics.Color.parseColor("#F4F6FB") else android.graphics.Color.parseColor("#11131A")
        val textSecondary = if (isDarkTheme) android.graphics.Color.parseColor("#9AA4BD") else android.graphics.Color.parseColor("#5A647B")
        val gridDotColor = if (isDarkTheme) android.graphics.Color.parseColor("#23293A") else android.graphics.Color.parseColor("#DCE2EE")
        val defaultEdgeColor = if (isDarkTheme) android.graphics.Color.parseColor("#4C5570") else android.graphics.Color.parseColor("#9AA5B8")

        canvas.drawColor(bgColor)

        // Subtle grid dots
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gridDotColor }
        val step = 64f
        var gx = 0f
        while (gx < bitmapW) {
            var gy = 0f
            while (gy < bitmapH) {
                canvas.drawCircle(gx, gy, 2.5f, dotPaint)
                gy += step
            }
            gx += step
        }

        // Header
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textPrimary
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textSecondary
            textSize = 26f
            typeface = Typeface.MONOSPACE
        }
        canvas.drawText("Turborepo Task Dependency Graph — Build #$buildNumber", 64f, 84f, titlePaint)
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        canvas.drawText("$repoName  •  Exported $ts  •  ${layout.positionedTasks.size} tasks", 64f, 126f, subtitlePaint)

        // Legend row
        var lx = 64f
        val ly = 186f
        val legendPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 24f
            color = textSecondary
        }
        BuildTaskStatus.entries.forEach { status ->
            val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = status.color.toArgb() }
            canvas.drawCircle(lx + 10f, ly - 8f, 10f, circlePaint)
            canvas.drawText(status.label, lx + 28f, ly, legendPaint)
            lx += legendPaint.measureText(status.label) + 74f
        }

        // Translate to graph space
        val drawAreaTop = (headerHeight + legendHeight) * scale * 0.55f + 40f
        val availableW = bitmapW - 128f
        val availableH = bitmapH - drawAreaTop - 80f
        val fitScale = minOf(availableW / graphW, availableH / graphH)
        val offsetX = 64f + (availableW - graphW * fitScale) / 2f - contentMinX * fitScale
        val offsetY = drawAreaTop + (availableH - graphH * fitScale) / 2f - contentMinY * fitScale

        val nodeMap = layout.positionedTasks.associateBy { it.task.id }
        val q = searchQuery.trim().lowercase(Locale.US)

        // Draw edges
        for (edge in layout.edges) {
            val src = nodeMap[edge.upstreamId] ?: continue
            val dst = nodeMap[edge.downstreamId] ?: continue
            val isUp = dependencyPath?.upstreamEdgeKeys?.contains(edge.upstreamId to edge.downstreamId) == true
            val isDown = dependencyPath?.downstreamEdgeKeys?.contains(edge.upstreamId to edge.downstreamId) == true

            val startX = (src.x + src.width / 2f) * fitScale + offsetX
            val startY = (src.y + src.height) * fitScale + offsetY
            val endX = (dst.x + dst.width / 2f) * fitScale + offsetX
            val endY = dst.y * fitScale + offsetY
            val ctrl = max(36f * fitScale, (endY - startY) * 0.5f)

            val path = Path().apply {
                moveTo(startX, startY)
                cubicTo(startX, startY + ctrl, endX, endY - ctrl, endX, endY)
            }

            val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeWidth = if (isUp || isDown) 6f else 3.5f
                color = when {
                    isUp -> PathUpstream.toArgb()
                    isDown -> PathDownstream.toArgb()
                    else -> defaultEdgeColor
                }
                alpha = when {
                    isUp || isDown -> 240
                    dependencyPath != null -> 50
                    else -> 170
                }
            }
            canvas.drawPath(path, edgePaint)

            // Arrowhead
            val angle = atan2((endY - (endY - ctrl)).toDouble(), 0.0)
            val arrowLen = 16f
            val arrowPath = Path().apply {
                moveTo(endX, endY)
                lineTo(endX - (arrowLen * cos(angle - 0.5)).toFloat(), endY - (arrowLen * sin(angle - 0.5)).toFloat())
                lineTo(endX - (arrowLen * cos(angle + 0.5)).toFloat(), endY - (arrowLen * sin(angle + 0.5)).toFloat())
                close()
            }
            val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = edgePaint.color
                alpha = edgePaint.alpha
            }
            canvas.drawPath(arrowPath, arrowPaint)
        }

        // Draw nodes
        for (pNode in layout.positionedTasks) {
            val task = pNode.task
            val hidden = task.status in hiddenStatuses
            val matchesSearch = q.isEmpty() || task.displayId.lowercase(Locale.US).contains(q)
            val inPath = dependencyPath == null || task.id in dependencyPath.allRelatedNodeIds
            val isSelected = dependencyPath?.selectedId == task.id

            val nodeAlpha = when {
                hidden -> 45
                !matchesSearch -> 65
                !inPath -> 75
                else -> 255
            }

            val left = pNode.x * fitScale + offsetX
            val top = pNode.y * fitScale + offsetY
            val right = (pNode.x + pNode.width) * fitScale + offsetX
            val bottom = (pNode.y + pNode.height) * fitScale + offsetY
            val rect = RectF(left, top, right, bottom)
            val radius = 16f * fitScale

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = cardBg
                alpha = nodeAlpha
            }
            canvas.drawRoundRect(rect, radius, radius, fillPaint)

            val strokeColor = when {
                isSelected -> TurboAzure.toArgb()
                dependencyPath?.upstreamNodeIds?.contains(task.id) == true -> PathUpstream.toArgb()
                dependencyPath?.downstreamNodeIds?.contains(task.id) == true -> PathDownstream.toArgb()
                else -> task.status.color.toArgb()
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = if (isSelected) 6f else 4f
                color = strokeColor
                alpha = nodeAlpha
                if (task.status == BuildTaskStatus.PENDING) {
                    pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
                }
            }
            canvas.drawRoundRect(rect, radius, radius, borderPaint)

            if (task.status == BuildTaskStatus.CACHED) {
                val inset = RectF(rect.left + 8f, rect.top + 8f, rect.right - 8f, rect.bottom - 8f)
                val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.8f
                    color = strokeColor
                    alpha = (nodeAlpha * 0.55f).toInt()
                }
                canvas.drawRoundRect(inset, radius * 0.7f, radius * 0.7f, innerBorder)
            }

            // Status accent bar
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = task.status.color.toArgb()
                alpha = nodeAlpha
            }
            canvas.drawCircle(left + 26f * fitScale, top + 28f * fitScale, 8f * fitScale, badgePaint)

            val taskTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textPrimary
                alpha = nodeAlpha
                textSize = (18f * fitScale).coerceAtLeast(18f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val pkgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textSecondary
                alpha = nodeAlpha
                textSize = (13f * fitScale).coerceAtLeast(14f)
            }
            val durPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = task.status.color.toArgb()
                alpha = nodeAlpha
                textSize = (13f * fitScale).coerceAtLeast(14f)
                typeface = Typeface.MONOSPACE
            }

            canvas.drawText(task.taskName, left + 44f * fitScale, top + 34f * fitScale, taskTitlePaint)
            canvas.drawText(task.packageName, left + 18f * fitScale, top + 58f * fitScale, pkgPaint)
            val durText = formatDuration(task.durationMs)
            canvas.drawText(durText, right - durPaint.measureText(durText) - 18f * fitScale, bottom - 18f * fitScale, durPaint)
        }

        // Draw sticky notes
        for (note in stickyNotes) {
            val left = note.graphX * fitScale + offsetX
            val top = note.graphY * fitScale + offsetY
            val width = 185f * fitScale
            val height = 88f * fitScale
            val noteRect = RectF(left, top, left + width, top + height)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = note.color.backgroundColor.toArgb() }
            val bdPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = note.color.borderColor.toArgb()
            }
            canvas.drawRoundRect(noteRect, 12f, 12f, bgPaint)
            canvas.drawRoundRect(noteRect, 12f, 12f, bdPaint)

            val noteTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = NoteTextDark.toArgb()
                textSize = (13f * fitScale).coerceAtLeast(14f)
            }
            val clipped = if (note.text.length > 52) note.text.take(49) + "…" else note.text
            val lines = clipped.chunked(26).take(3)
            lines.forEachIndexed { idx, line ->
                canvas.drawText(line, left + 14f, top + 28f + idx * 22f, noteTextPaint)
            }
        }

        // Bottom subtle accent bar
        val accentPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, bitmapW.toFloat(), 0f,
                intArrayOf(
                    android.graphics.Color.parseColor("#FF1E56"),
                    android.graphics.Color.parseColor("#A853BA"),
                    android.graphics.Color.parseColor("#0196FF")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, bitmapH - 10f, bitmapW.toFloat(), bitmapH.toFloat(), accentPaint)

        return bitmap
    }
}

fun calculateLast5BuildHealth(builds: List<BuildRunRecord>): Triple<Int, Int, List<BuildRunRecord>> {
    val last5 = builds.takeLast(5)
    if (last5.isEmpty()) return Triple(100, 0, emptyList())
    val failed = last5.count { it.outcome == com.example.model.BuildRunOutcome.FAILED }
    val passed = last5.size - failed
    val rate = (passed * 100) / last5.size
    return Triple(rate, failed, last5)
}
