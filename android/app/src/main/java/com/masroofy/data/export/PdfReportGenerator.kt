package com.masroofy.data.export

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.masroofy.data.models.Account
import com.masroofy.data.models.Category
import com.masroofy.data.models.Transaction
import com.masroofy.presentation.ui.components.currencySymbol
import com.masroofy.presentation.ui.components.formatAmount
import com.masroofy.presentation.ui.components.transactionTypeLabel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ReportPdfRequest(
    val userName: String,
    val userEmail: String?,
    val periodLabel: String,
    val homeCurrency: String,
    val totalIncome: Double,
    val totalExpenses: Double,
    val netSavings: Double,
    val categoryBreakdown: List<Triple<String, Int, Double>>, // name, argbColor, convertedAmount
    val accountBreakdown: List<Triple<String, Int, Double>>,  // name, argbColor, convertedAmount
    val transactions: List<Transaction>,
    val categoryNameMap: Map<Int, String>,
    val accountNameMap: Map<Int, String>,
    val convertToHome: (Double, String) -> Double,
)

object PdfReportGenerator {

    /** Where the report was persisted. */
    sealed interface SavedReport {
        /** API 29+: content URI in the public Downloads/Masroofi folder. */
        data class MediaStoreUri(val uri: Uri) : SavedReport

        /** API 26–28: an accessible file in the public Downloads folder. */
        data class LegacyFile(val file: File) : SavedReport

        /** API 26–28: public storage unavailable; kept in app-external files. */
        data class AppFile(val file: File) : SavedReport
    }

    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 32f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    private val COLOR_NAVY = Color.parseColor("#101D35")
    private val COLOR_NAVY_LIGHT = Color.parseColor("#17324D")
    private val COLOR_EMERALD = Color.parseColor("#16B98A")
    private val COLOR_CORAL = Color.parseColor("#EF6474")
    private val COLOR_TEXT_DARK = Color.parseColor("#101D35")
    private val COLOR_TEXT_MUTED = Color.parseColor("#64748B")
    private val COLOR_SURFACE = Color.parseColor("#F5F7FA")
    private val COLOR_BORDER = Color.parseColor("#E2E8F0")

    /**
     * Renders the report and saves it directly to the public Downloads folder
     * (no Share sheet, no user action needed).
     *
     * - API 29+: MediaStore.Downloads in `Download/Masroofi`, IS_PENDING lifecycle.
     * - API 26–28: public Downloads dir, falling back to app-external files when
     *   the public dir is not writable.
     */
    suspend fun generateReportPdf(
        context: Context,
        request: ReportPdfRequest,
    ): Result<SavedReport> = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        try {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val displayName = "Masroofi_Report_$stamp.pdf"
            val generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
            val sym = currencySymbol(request.homeCurrency)

            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val regularPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas
            var y = 0f

            fun drawFooter(c: Canvas, pNum: Int) {
                strokePaint.color = COLOR_BORDER
                c.drawLine(MARGIN, PAGE_HEIGHT - 36f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 36f, strokePaint)
                regularPaint.color = COLOR_TEXT_MUTED
                regularPaint.textSize = 9f
                regularPaint.textAlign = Paint.Align.LEFT
                c.drawText("Masroofi - Financial Report", MARGIN, PAGE_HEIGHT - 20f, regularPaint)
                regularPaint.textAlign = Paint.Align.RIGHT
                c.drawText("Page $pNum", PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 20f, regularPaint)
            }

            fun startNewPage() {
                drawFooter(canvas, pageNumber)
                document.finishPage(page)
                pageNumber += 1
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                // Slim branded top strip on continuation pages
                fillPaint.color = COLOR_NAVY
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 36f, fillPaint)
                fillPaint.color = COLOR_EMERALD
                canvas.drawRect(0f, 36f, PAGE_WIDTH.toFloat(), 39f, fillPaint)
                boldPaint.color = Color.WHITE
                boldPaint.textSize = 11f
                boldPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("مصروفي — التقرير المالي (${request.periodLabel})", PAGE_WIDTH - MARGIN, 23f, boldPaint)
                y = 58f
            }

            fun ensureSpace(neededHeight: Float) {
                if (y + neededHeight > PAGE_HEIGHT - 48f) {
                    startNewPage()
                }
            }

            // 1. Branded Header Band
            fillPaint.color = COLOR_NAVY
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 118f, fillPaint)
            fillPaint.color = COLOR_EMERALD
            canvas.drawRect(0f, 118f, PAGE_WIDTH.toFloat(), 123f, fillPaint)

            boldPaint.color = Color.WHITE
            boldPaint.textSize = 22f
            boldPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("مصروفي — التقرير المالي", PAGE_WIDTH - MARGIN, 42f, boldPaint)

            regularPaint.color = Color.parseColor("#CBD5E1")
            regularPaint.textSize = 11f
            regularPaint.textAlign = Paint.Align.RIGHT
            val safeName = request.userName.ifBlank { "مستخدم مصروفي" }
            val safeEmail = request.userEmail?.ifBlank { null } ?: "حساب محلي (غير مربوط بجوجل)"
            canvas.drawText("المستخدم: $safeName", PAGE_WIDTH - MARGIN, 68f, regularPaint)
            canvas.drawText("البريد: $safeEmail", PAGE_WIDTH - MARGIN, 86f, regularPaint)
            canvas.drawText("الفترة: ${request.periodLabel}", PAGE_WIDTH - MARGIN, 104f, regularPaint)

            // Period/Timestamp badge on left side
            fillPaint.color = COLOR_NAVY_LIGHT
            canvas.drawRoundRect(RectF(MARGIN, 28f, MARGIN + 150f, 92f), 10f, 10f, fillPaint)
            regularPaint.color = Color.parseColor("#94A3B8")
            regularPaint.textSize = 9f
            regularPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("تاريخ الإصدار", MARGIN + 75f, 48f, regularPaint)
            boldPaint.color = Color.WHITE
            boldPaint.textSize = 10.5f
            boldPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(generatedAt, MARGIN + 75f, 67f, boldPaint)
            regularPaint.color = COLOR_EMERALD
            canvas.drawText("العملة: ${request.homeCurrency}", MARGIN + 75f, 82f, regularPaint)

            y = 142f

            // 2. Summary KPI Cards Row
            val gap = 12f
            val cardW = (CONTENT_WIDTH - gap * 2) / 3f
            val cardH = 68f

            fun drawSummaryBox(x: Float, title: String, valueText: String, accentColor: Int) {
                fillPaint.color = COLOR_SURFACE
                canvas.drawRoundRect(RectF(x, y, x + cardW, y + cardH), 10f, 10f, fillPaint)
                strokePaint.color = COLOR_BORDER
                canvas.drawRoundRect(RectF(x, y, x + cardW, y + cardH), 10f, 10f, strokePaint)
                fillPaint.color = accentColor
                canvas.drawRoundRect(RectF(x, y, x + cardW, y + 5f), 4f, 4f, fillPaint)

                regularPaint.color = COLOR_TEXT_MUTED
                regularPaint.textSize = 10f
                regularPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(title, x + cardW / 2f, y + 27f, regularPaint)

                boldPaint.color = accentColor
                boldPaint.textSize = 14f
                boldPaint.textAlign = Paint.Align.CENTER
                canvas.drawText(valueText, x + cardW / 2f, y + 50f, boldPaint)
            }

            val netSign = if (request.netSavings < 0) "-" else if (request.netSavings > 0) "+" else ""
            drawSummaryBox(
                MARGIN,
                "صافي التوفير",
                "$netSign${formatAmount(kotlin.math.abs(request.netSavings))} $sym",
                if (request.netSavings >= 0) COLOR_NAVY else COLOR_CORAL
            )
            drawSummaryBox(
                MARGIN + cardW + gap,
                "إجمالي المصروفات",
                "${formatAmount(request.totalExpenses)} $sym",
                COLOR_CORAL
            )
            drawSummaryBox(
                MARGIN + (cardW + gap) * 2,
                "إجمالي الدخل",
                "${formatAmount(request.totalIncome)} $sym",
                COLOR_EMERALD
            )
            y += cardH + 22f

            // Helper to draw breakdown tables
            fun drawBreakdownSection(
                title: String,
                items: List<Triple<String, Int, Double>>,
                emptyText: String
            ) {
                ensureSpace(54f)
                boldPaint.color = COLOR_TEXT_DARK
                boldPaint.textSize = 13f
                boldPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(title, PAGE_WIDTH - MARGIN, y, boldPaint)
                y += 10f
                strokePaint.color = COLOR_BORDER
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, strokePaint)
                y += 14f

                if (items.isEmpty()) {
                    regularPaint.color = COLOR_TEXT_MUTED
                    regularPaint.textSize = 10f
                    regularPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText(emptyText, PAGE_WIDTH - MARGIN, y, regularPaint)
                    y += 20f
                    return
                }

                val total = items.sumOf { it.third }.coerceAtLeast(1.0)
                items.forEach { (name, color, amount) ->
                    ensureSpace(24f)
                    val pct = (amount / total) * 100.0
                    // Colored dot
                    fillPaint.color = color
                    canvas.drawCircle(PAGE_WIDTH - MARGIN - 6f, y - 3.5f, 4.5f, fillPaint)
                    // Label
                    boldPaint.color = COLOR_TEXT_DARK
                    boldPaint.textSize = 10f
                    boldPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText(truncateText(name, 26), PAGE_WIDTH - MARGIN - 16f, y, boldPaint)
                    // Progress bar in middle
                    val barLeft = MARGIN + 135f
                    val barRight = PAGE_WIDTH - MARGIN - 150f
                    val barW = (barRight - barLeft).coerceAtLeast(40f)
                    fillPaint.color = COLOR_SURFACE
                    canvas.drawRoundRect(RectF(barLeft, y - 7f, barLeft + barW, y + 1f), 4f, 4f, fillPaint)
                    fillPaint.color = color
                    val fillW = (barW * (amount / total).toFloat()).coerceIn(3f, barW)
                    canvas.drawRoundRect(RectF(barLeft, y - 7f, barLeft + fillW, y + 1f), 4f, 4f, fillPaint)
                    // Percent & amount on left
                    regularPaint.color = COLOR_TEXT_MUTED
                    regularPaint.textSize = 9.5f
                    regularPaint.textAlign = Paint.Align.LEFT
                    canvas.drawText(String.format(Locale.US, "%.1f%%", pct), MARGIN, y, regularPaint)
                    boldPaint.color = COLOR_TEXT_DARK
                    boldPaint.textSize = 10f
                    boldPaint.textAlign = Paint.Align.LEFT
                    canvas.drawText("${formatAmount(amount)} $sym", MARGIN + 46f, y, boldPaint)
                    y += 20f
                }
                y += 10f
            }

            // 3. Category Breakdown
            drawBreakdownSection(
                title = "المصروفات حسب التصنيف",
                items = request.categoryBreakdown,
                emptyText = "لا توجد مصروفات خلال هذه الفترة."
            )

            // 4. Account Breakdown
            drawBreakdownSection(
                title = "المصروفات حسب الحساب",
                items = request.accountBreakdown,
                emptyText = "لا توجد مصروفات مرتبطة بحسابات خلال هذه الفترة."
            )

            // 5. Transactions Table with Pagination
            ensureSpace(64f)
            boldPaint.color = COLOR_TEXT_DARK
            boldPaint.textSize = 13f
            boldPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("سجل العمليات (${request.transactions.size})", PAGE_WIDTH - MARGIN, y, boldPaint)
            y += 12f

            fun drawTxTableHeader() {
                fillPaint.color = COLOR_NAVY
                canvas.drawRoundRect(RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f), 4f, 4f, fillPaint)
                boldPaint.color = Color.WHITE
                boldPaint.textSize = 9.5f
                boldPaint.textAlign = Paint.Align.LEFT
                canvas.drawText("المبلغ", MARGIN + 8f, y + 14.5f, boldPaint)
                canvas.drawText("النوع", MARGIN + 92f, y + 14.5f, boldPaint)
                canvas.drawText("الحساب", MARGIN + 148f, y + 14.5f, boldPaint)
                canvas.drawText("التصنيف", MARGIN + 236f, y + 14.5f, boldPaint)
                canvas.drawText("الوصف", MARGIN + 322f, y + 14.5f, boldPaint)
                boldPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("التاريخ", PAGE_WIDTH - MARGIN - 8f, y + 14.5f, boldPaint)
                y += 26f
            }

            if (request.transactions.isEmpty()) {
                regularPaint.color = COLOR_TEXT_MUTED
                regularPaint.textSize = 10f
                regularPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText("لا توجد عمليات خلال الفترة المحددة.", PAGE_WIDTH - MARGIN, y + 10f, regularPaint)
            } else {
                drawTxTableHeader()
                request.transactions.forEachIndexed { idx, tx ->
                    if (y + 22f > PAGE_HEIGHT - 48f) {
                        startNewPage()
                        drawTxTableHeader()
                    }
                    if (idx % 2 == 1) {
                        fillPaint.color = COLOR_SURFACE
                        canvas.drawRect(MARGIN, y - 3f, PAGE_WIDTH - MARGIN, y + 17f, fillPaint)
                    }
                    val amountConverted = request.convertToHome(tx.amount, tx.currency)
                    val isIncome = tx.type == "income"
                    val isTransfer = tx.type == "transfer"
                    val sign = when {
                        isIncome -> "+"
                        isTransfer -> ""
                        else -> "-"
                    }
                    boldPaint.color = when {
                        isIncome -> COLOR_EMERALD
                        isTransfer -> COLOR_NAVY
                        else -> COLOR_CORAL
                    }
                    boldPaint.textSize = 9f
                    boldPaint.textAlign = Paint.Align.LEFT
                    canvas.drawText("$sign${formatAmount(amountConverted)} $sym", MARGIN + 8f, y + 10f, boldPaint)

                    regularPaint.color = COLOR_TEXT_DARK
                    regularPaint.textSize = 9f
                    regularPaint.textAlign = Paint.Align.LEFT
                    canvas.drawText(transactionTypeLabel(context, tx.type), MARGIN + 92f, y + 10f, regularPaint)
                    canvas.drawText(
                        truncateText(request.accountNameMap[tx.accountId] ?: "-", 14),
                        MARGIN + 148f,
                        y + 10f,
                        regularPaint
                    )
                    canvas.drawText(
                        truncateText(request.categoryNameMap[tx.categoryId] ?: "-", 14),
                        MARGIN + 236f,
                        y + 10f,
                        regularPaint
                    )
                    canvas.drawText(
                        truncateText(tx.description?.ifBlank { null } ?: "-", 20),
                        MARGIN + 322f,
                        y + 10f,
                        regularPaint
                    )
                    regularPaint.color = COLOR_TEXT_MUTED
                    regularPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText(tx.date, PAGE_WIDTH - MARGIN - 8f, y + 10f, regularPaint)
                    y += 20f
                }
            }

            drawFooter(canvas, pageNumber)
            document.finishPage(page)

            val saved: Result<SavedReport> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                writeToMediaStoreDownloads(context, document, displayName).onFailure {
                    writeLegacy(context, document, displayName)
                }
            } else {
                writeLegacy(context, document, displayName)
            }
            return@withContext saved
        } catch (_: Exception) {
            Result.failure(Exception("تعذر إنشاء ملف PDF. حاول مرة أخرى."))
        } finally {
            document.close()
        }
    }

    /** API 29+: writes the PDF to public Downloads/Masroofi via MediaStore (IS_PENDING lifecycle, no permission needed). */
    private fun writeToMediaStoreDownloads(
        context: Context,
        document: PdfDocument,
        displayName: String,
    ): Result<SavedReport> {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, displayName)
            put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Masroofi")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        var uri: Uri? = null
        try {
            uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return Result.failure(Exception("تعذر إنشاء ملف في مجلد التنزيلات."))
            resolver.openOutputStream(uri).use { stream ->
                document.writeTo(stream)
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return Result.success(SavedReport.MediaStoreUri(uri))
        } catch (_: Exception) {
            uri?.let {
                try {
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(it, values, null, null)
                    resolver.delete(it, null, null)
                } catch (_: Exception) {
                }
            }
            return Result.failure(Exception("تعذر حفظ ملف PDF في مجلد التنزيلات."))
        }
    }

    /** API 26–28: public Downloads dir first, then app-external files as graceful fallback. */
    private fun writeLegacy(
        context: Context,
        document: PdfDocument,
        displayName: String,
    ): Result<SavedReport> {
        val publicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (publicDir != null && tryWrite(document, File(publicDir, displayName))) {
            return Result.success(SavedReport.LegacyFile(File(publicDir, displayName)))
        }
        val appDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "Downloads")
        if (tryWrite(document, File(appDir, displayName))) {
            return Result.success(SavedReport.AppFile(File(appDir, displayName)))
        }
        return Result.failure(Exception("تعذر حفظ ملف PDF. حاول مرة أخرى."))
    }

    private fun tryWrite(document: PdfDocument, target: File): Boolean {
        try {
            target.parentFile?.let { if (!it.exists()) it.mkdirs() }
            FileOutputStream(target).use { stream ->
                document.writeTo(stream)
            }
            return target.exists() && target.length() > 0
        } catch (_: Exception) {
            target.delete()
            return false
        }
    }

    /** Opens the saved report with a PDF viewer; fails cleanly if none is installed. */
    fun openPdf(context: Context, report: SavedReport): Result<Unit> {
        val uri: Uri = when (report) {
            is SavedReport.MediaStoreUri -> report.uri
            // API 26–28 has no file-URI restriction, so plain file URIs work directly.
            is SavedReport.LegacyFile -> Uri.fromFile(report.file)
            is SavedReport.AppFile   -> Uri.fromFile(report.file)
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(Intent.EXTRA_TITLE, "تقرير مصروفي")
        }
        return try {
            context.startActivity(intent)
            Result.success(Unit)
        } catch (_: ActivityNotFoundException) {
            Result.failure(Exception("لا يوجد تطبيق على هذا الجهاز لفتح ملفات PDF"))
        } catch (_: Exception) {
            Result.failure(Exception("تعذر فتح ملف PDF"))
        }
    }

    private fun truncateText(text: String, maxChars: Int): String =
        if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
}
