package com.example.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object MediaUtils {
    private const val MAX_IMAGE_DIM = 1440
    private const val MAX_PDF_BYTES = 12 * 1024 * 1024 // 12MB safe under 20MB inline limit

    fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return null

            var sampleSize = 1
            while (max(srcW / sampleSize, srcH / sampleSize) > MAX_IMAGE_DIM) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun readPdfBytes(context: Context, uri: Uri): Result<Pair<String, ByteArray>> {
        return try {
            val name = queryDisplayName(context, uri) ?: "document.pdf"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return Result.failure(IllegalStateException("Could not open the selected PDF file."))
            if (bytes.isEmpty()) {
                return Result.failure(IllegalStateException("The selected PDF file is empty."))
            }
            if (bytes.size > MAX_PDF_BYTES) {
                return Result.failure(IllegalStateException("PDF is larger than 12 MB. Please choose a smaller chapter file."))
            }
            Result.success(name to bytes)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }

    fun createCameraCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun exportNoteAsPdfAndShare(context: Context, title: String, subtitle: String, content: String): Result<Unit> {
        val pdfDoc = PdfDocument()
        return try {
            val pageWidth = 595 // A4 width in points
            val pageHeight = 842 // A4 height in points
            val margin = 42
            val contentWidth = pageWidth - margin * 2

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0E2244")
                textSize = 18f
                isFakeBoldText = true
            }
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C89B3C")
                textSize = 11f
                isFakeBoldText = true
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1A2233")
                textSize = 11.5f
            }

            val fullText = content.trim().ifBlank { "No content available." }
            val staticLayout = StaticLayout.Builder
                .obtain(fullText, 0, fullText.length, bodyPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.15f)
                .build()

            var lineIdx = 0
            var pageNum = 1
            while (lineIdx < staticLayout.lineCount) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                val page = pdfDoc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                var y = margin.toFloat()
                if (pageNum == 1) {
                    canvas.drawText("HIJAZI AI SMART TEACHER", margin.toFloat(), y + 10f, subPaint)
                    y += 28f
                    canvas.drawText(title.take(64), margin.toFloat(), y + 12f, titlePaint)
                    y += 24f
                    canvas.drawText(subtitle.take(80), margin.toFloat(), y + 8f, subPaint)
                    y += 18f
                    canvas.drawLine(margin.toFloat(), y, (pageWidth - margin).toFloat(), y, subPaint)
                    y += 18f
                }

                val availableHeight = pageHeight - margin - y
                var drawnHeight = 0f
                while (lineIdx < staticLayout.lineCount) {
                    val lineTop = staticLayout.getLineTop(lineIdx)
                    val lineBottom = staticLayout.getLineBottom(lineIdx)
                    val lineH = (lineBottom - lineTop).toFloat()
                    if (drawnHeight + lineH > availableHeight && drawnHeight > 0f) break

                    val start = staticLayout.getLineStart(lineIdx)
                    val end = staticLayout.getLineEnd(lineIdx)
                    val lineStr = fullText.substring(start, end).trimEnd('\n')
                    canvas.drawText(lineStr, margin.toFloat(), y + drawnHeight + bodyPaint.textSize, bodyPaint)
                    drawnHeight += lineH
                    lineIdx++
                }

                pdfDoc.finishPage(page)
                pageNum++
            }

            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "hijazi_notes" }.take(40)
            val file = File(exportDir, "${safeName}.pdf")
            FileOutputStream(file).use { out -> pdfDoc.writeTo(out) }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Study PDF"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            pdfDoc.close()
        }
    }
}
