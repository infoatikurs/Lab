package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.GlobalSettings
import com.example.model.LabReportData
import com.example.model.PageMargins
import com.example.model.ResultStatus
import com.example.model.TableColumnConfig
import com.example.model.TestRow
import com.example.model.evaluateResultStatus
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object LabReportPdfGenerator {

    private const val PT_PER_MM = 72f / 25.4f

    private data class Fonts(
        val heading: Typeface,
        val headingBold: Typeface,
        val body: Typeface,
        val bodyBold: Typeface,
        val monoBold: Typeface
    )

    private fun loadFonts(context: Context): Fonts {
        val jakarta = runCatching {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        }.getOrNull() ?: Typeface.SANS_SERIF
        val inter = runCatching {
            ResourcesCompat.getFont(context, R.font.inter)
        }.getOrNull() ?: Typeface.SANS_SERIF
        val mono = runCatching {
            ResourcesCompat.getFont(context, R.font.jetbrains_mono)
        }.getOrNull() ?: Typeface.MONOSPACE

        return Fonts(
            heading = jakarta,
            headingBold = Typeface.create(jakarta, Typeface.BOLD),
            body = inter,
            bodyBold = Typeface.create(inter, Typeface.BOLD),
            monoBold = Typeface.create(mono, Typeface.BOLD)
        )
    }

    fun resolveMargins(report: LabReportData, settings: GlobalSettings): PageMargins {
        return if (report.useGlobalMargins) settings.defaultMargins else report.customMargins
    }

    fun filterPrintableRows(rows: List<TestRow>): List<TestRow> {
        val result = mutableListOf<TestRow>()
        var i = 0
        while (i < rows.size) {
            val row = rows[i]
            if (row.isSectionHeader) {
                val sectionChildren = mutableListOf<TestRow>()
                var j = i + 1
                while (j < rows.size && !rows[j].isSectionHeader) {
                    val child = rows[j]
                    if (child.result.isNotBlank() || child.printWhenBlank) {
                        sectionChildren.add(child)
                    }
                    j++
                }
                if (row.printWhenBlank || sectionChildren.isNotEmpty()) {
                    result.add(row)
                    result.addAll(sectionChildren)
                }
                i = j
            } else {
                if (row.result.isNotBlank() || row.printWhenBlank) {
                    result.add(row)
                }
                i++
            }
        }
        return result
    }

    fun writePdfToStream(
        context: Context,
        report: LabReportData,
        settings: GlobalSettings,
        outputStream: OutputStream
    ) {
        val fonts = loadFonts(context)
        val pageSize = settings.pdfPageSize
        val pageWidth = pageSize.widthPt
        val pageHeight = pageSize.heightPt

        val rawMargins = resolveMargins(report, settings)
        val leftPt = (rawMargins.leftMm * PT_PER_MM).coerceIn(12f, pageWidth * 0.30f)
        val rightPt = (rawMargins.rightMm * PT_PER_MM).coerceIn(12f, pageWidth * 0.30f)
        val topPt = (rawMargins.headerTopMm * PT_PER_MM).coerceIn(14f, pageHeight * 0.45f)
        val bottomPt = (rawMargins.footerBottomMm * PT_PER_MM).coerceIn(14f, pageHeight * 0.40f)

        val contentWidth = (pageWidth - leftPt - rightPt).coerceAtLeast(160f)
        val maxContentY = (pageHeight - bottomPt).coerceAtLeast(topPt + 120f)

        val printableRows = filterPrintableRows(report.rows)
        val document = PdfDocument()

        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        )
        var canvas = page.canvas
        var y = topPt

        if (report.header.showTopBanner && report.header.topBannerTitle.isNotBlank()) {
            y = drawTopBannerTitle(canvas, fonts, report.header.topBannerTitle, leftPt, y, contentWidth)
            y += 8f
        }
        y = drawFullPatientBox(canvas, fonts, report, leftPt, y, contentWidth)
        y += 12f
        y = drawReportTitleBlock(canvas, fonts, report, leftPt, y, contentWidth)
        y += 10f
        y = drawTableHeader(canvas, fonts, report.columns, leftPt, y, contentWidth)

        for (row in printableRows) {
            val neededHeight = measureRowHeight(fonts, row, report.columns, contentWidth)
            if (y + neededHeight > maxContentY) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(
                    PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                )
                canvas = page.canvas
                y = topPt
                y = drawContinuationHeader(canvas, fonts, report, pageNumber, leftPt, y, contentWidth)
                y += 8f
                y = drawTableHeader(canvas, fonts, report.columns, leftPt, y, contentWidth)
            }

            y = drawTestRow(
                canvas = canvas,
                fonts = fonts,
                row = row,
                report = report,
                highlightAbnormal = settings.highlightAbnormalInPdf,
                left = leftPt,
                topY = y,
                width = contentWidth
            )
        }

        if (printableRows.isEmpty()) {
            val emptyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.body
                textSize = 9.5f
                color = Color.parseColor("#64748B")
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "No test results entered for printing.",
                leftPt + contentWidth / 2f,
                y + 24f,
                emptyPaint
            )
        }

        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    fun generatePreviewFile(
        context: Context,
        report: LabReportData,
        settings: GlobalSettings
    ): File {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "preview_latest.pdf")
        FileOutputStream(file).use { out ->
            writePdfToStream(context, report, settings, out)
        }
        return file
    }

    fun renderPdfPagesForPreview(pdfFile: File, maxWidthPx: Int = 1240): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
        pfd.use { fd ->
            PdfRenderer(fd).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { pdfPage ->
                        val scale = maxWidthPx.toFloat() / pdfPage.width.toFloat()
                        val w = (pdfPage.width * scale).roundToInt().coerceAtLeast(1)
                        val h = (pdfPage.height * scale).roundToInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        pdfPage.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                    }
                }
            }
        }
        return bitmaps
    }

    private fun drawTopBannerTitle(
        canvas: Canvas,
        fonts: Fonts,
        title: String,
        left: Float,
        topY: Float,
        width: Float
    ): Float {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.headingBold
            textSize = 12.0f
            letterSpacing = 0.05f
            color = Color.parseColor("#0F172A")
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(title.uppercase(), left + width / 2f, topY + 11f, paint)
        return topY + 14f
    }

    private fun drawFullPatientBox(
        canvas: Canvas,
        fonts: Fonts,
        report: LabReportData,
        left: Float,
        topY: Float,
        width: Float
    ): Float {
        val p = report.patient
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.body
            textSize = 8.7f
            color = Color.parseColor("#1E293B")
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.body
            textSize = 9.0f
            color = Color.parseColor("#0F172A")
        }
        val valueBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.bodyBold
            textSize = 9.3f
            color = Color.parseColor("#0F172A")
        }
        val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.monoBold
            textSize = 9.0f
            color = Color.parseColor("#0F172A")
        }

        val rowHeight = 14.5f
        val padX = 11f
        val padY = 7f
        val boxHeight = padY * 2 + rowHeight * 5
        val rect = RectF(left, topY, left + width, topY + boxHeight)

        canvas.drawRoundRect(rect, 7f, 7f, bgPaint)
        canvas.drawRoundRect(rect, 7f, 7f, boxPaint)

        val colDividerX = left + width * 0.62f
        val leftLabelX = left + padX
        val leftValX = left + padX + 76f
        val rightLabelX = colDividerX + padX
        val rightValX = colDividerX + padX + 44f

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.7f
        }
        canvas.drawLine(colDividerX, topY + 6f, colDividerX, topY + boxHeight - 6f, dividerPaint)

        val row1Y = topY + padY + 10.5f
        val row2Y = row1Y + rowHeight
        val row3Y = row2Y + rowHeight
        val row4Y = row3Y + rowHeight
        val row5Y = row4Y + rowHeight

        // Left Row 1: ID No.
        canvas.drawText("ID No.", leftLabelX, row1Y, labelPaint)
        canvas.drawText(":", leftValX - 6f, row1Y, labelPaint)
        canvas.drawText(
            ellipsize(p.memoNo.ifBlank { "-" }, monoPaint, colDividerX - leftValX - 8f),
            leftValX,
            row1Y,
            monoPaint
        )

        // Left Row 2: Patient Name
        canvas.drawText("Patient Name", leftLabelX, row2Y, labelPaint)
        canvas.drawText(":", leftValX - 6f, row2Y, labelPaint)
        canvas.drawText(
            ellipsize(p.patientName.ifBlank { "-" }, valueBoldPaint, colDividerX - leftValX - 8f),
            leftValX,
            row2Y,
            valueBoldPaint
        )

        // Left Row 3: Age
        val ageDisplay = buildString {
            append(p.age.ifBlank { "-" })
            if (p.age.isNotBlank() && p.age.none { it.isLetter() }) append(" Yrs")
        }
        canvas.drawText("Age", leftLabelX, row3Y, labelPaint)
        canvas.drawText(":", leftValX - 6f, row3Y, labelPaint)
        canvas.drawText(
            ellipsize(ageDisplay, valuePaint, colDividerX - leftValX - 8f),
            leftValX,
            row3Y,
            valuePaint
        )

        // Left Row 4: Sex
        canvas.drawText("Sex", leftLabelX, row4Y, labelPaint)
        canvas.drawText(":", leftValX - 6f, row4Y, labelPaint)
        canvas.drawText(
            ellipsize(p.sex.ifBlank { "-" }, valuePaint, colDividerX - leftValX - 8f),
            leftValX,
            row4Y,
            valuePaint
        )

        // Left Row 5: Referred By (directly under Sex on the left)
        canvas.drawText("Referred By", leftLabelX, row5Y, labelPaint)
        canvas.drawText(":", leftValX - 6f, row5Y, labelPaint)
        canvas.drawText(
            ellipsize(p.referredBy.ifBlank { "-" }, valuePaint, colDividerX - leftValX - 8f),
            leftValX,
            row5Y,
            valuePaint
        )

        // Right Row 1: Date
        canvas.drawText("Date", rightLabelX, row1Y, labelPaint)
        canvas.drawText(":", rightValX - 6f, row1Y, labelPaint)
        canvas.drawText(
            ellipsize(p.reportDate.ifBlank { "-" }, valuePaint, left + width - rightValX - 8f),
            rightValX,
            row1Y,
            valuePaint
        )

        // Right Row 2: Lab ID (directly under Date)
        canvas.drawText("Lab ID", rightLabelX, row2Y, labelPaint)
        canvas.drawText(":", rightValX - 6f, row2Y, labelPaint)
        canvas.drawText(
            ellipsize(p.labId.ifBlank { "-" }, monoPaint, left + width - rightValX - 8f),
            rightValX,
            row2Y,
            monoPaint
        )

        // Right Row 3: Phone (optional)
        canvas.drawText("Phone", rightLabelX, row3Y, labelPaint)
        canvas.drawText(":", rightValX - 6f, row3Y, labelPaint)
        canvas.drawText(
            ellipsize(p.phone.ifBlank { "-" }, valuePaint, left + width - rightValX - 8f),
            rightValX,
            row3Y,
            valuePaint
        )

        return topY + boxHeight
    }

    private fun drawContinuationHeader(
        canvas: Canvas,
        fonts: Fonts,
        report: LabReportData,
        pageNumber: Int,
        left: Float,
        topY: Float,
        width: Float
    ): Float {
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.bodyBold
            textSize = 8.5f
            color = Color.parseColor("#334155")
        }
        val rightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.body
            textSize = 8.5f
            color = Color.parseColor("#475569")
            textAlign = Paint.Align.RIGHT
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        }
        val p = report.patient
        val summary = "Patient: ${p.patientName.ifBlank { "-" }}   |   Memo: ${p.memoNo.ifBlank { "-" }}   |   ${report.header.testTitle}"
        canvas.drawText(ellipsize(summary, textPaint, width - 55f), left, topY + 10f, textPaint)
        canvas.drawText("Page $pageNumber", left + width, topY + 10f, rightPaint)
        canvas.drawLine(left, topY + 15f, left + width, topY + 15f, linePaint)
        return topY + 18f
    }

    private fun drawReportTitleBlock(
        canvas: Canvas,
        fonts: Fonts,
        report: LabReportData,
        left: Float,
        topY: Float,
        width: Float
    ): Float {
        var y = topY
        val centerX = left + width / 2f
        val h = report.header

        val titleIncludesDept = h.testTitle.contains(h.department, ignoreCase = true) ||
            (h.department.equals("BIOCHEMISTRY", ignoreCase = true) && h.testTitle.contains("BIOCHEM", ignoreCase = true)) ||
            (h.department.contains("SEROLOGY", ignoreCase = true) && h.testTitle.contains("SEROLOG", ignoreCase = true))

        if (h.department.isNotBlank() && !titleIncludesDept) {
            val deptPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.headingBold
                textSize = 8.6f
                letterSpacing = 0.14f
                color = Color.parseColor("#334155")
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(h.department.uppercase(), centerX, y + 8f, deptPaint)
            y += 12f
        }

        val displayTitle = h.testTitle.ifBlank { h.department }
        if (displayTitle.isNotBlank()) {
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.headingBold
                textSize = 11.5f
                letterSpacing = 0.04f
                color = Color.parseColor("#0F172A")
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(displayTitle.uppercase(), centerX, y + 10.5f, titlePaint)
            y += 15f
        }

        if (h.showSubTitle && h.subTitle.isNotBlank()) {
            val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.body
                textSize = 8.3f
                color = Color.parseColor("#334155")
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(h.subTitle, centerX, y + 9f, subPaint)
            y += 13f
        }

        return y
    }

    private data class ColumnBounds(
        val nameLeft: Float,
        val nameWidth: Float,
        val resultLeft: Float,
        val resultWidth: Float,
        val unitLeft: Float,
        val unitWidth: Float,
        val rangeLeft: Float,
        val rangeWidth: Float,
        val flagLeft: Float,
        val flagWidth: Float
    )

    private fun computeColumnBounds(
        columns: TableColumnConfig,
        left: Float,
        totalWidth: Float
    ): ColumnBounds {
        val wName = columns.testNameWeight.coerceAtLeast(0.15f)
        val wResult = columns.resultWeight.coerceAtLeast(0.10f)
        val wUnit = if (columns.showUnit) columns.unitWeight.coerceAtLeast(0.08f) else 0f
        val wRange = if (columns.showRange) columns.rangeWeight.coerceAtLeast(0.12f) else 0f
        val wFlag = if (columns.showFlag) columns.flagWeight.coerceAtLeast(0.06f) else 0f
        val sum = wName + wResult + wUnit + wRange + wFlag

        val nameW = totalWidth * (wName / sum)
        val resW = totalWidth * (wResult / sum)
        val unitW = totalWidth * (wUnit / sum)
        val rangeW = totalWidth * (wRange / sum)
        val flagW = totalWidth * (wFlag / sum)

        var x = left
        val nameL = x; x += nameW
        val resL = x; x += resW
        val unitL = x; x += unitW
        val rangeL = x; x += rangeW
        val flagL = x

        return ColumnBounds(
            nameLeft = nameL, nameWidth = nameW,
            resultLeft = resL, resultWidth = resW,
            unitLeft = unitL, unitWidth = unitW,
            rangeLeft = rangeL, rangeWidth = rangeW,
            flagLeft = flagL, flagWidth = flagW
        )
    }

    private fun drawTableHeader(
        canvas: Canvas,
        fonts: Fonts,
        columns: TableColumnConfig,
        left: Float,
        topY: Float,
        width: Float
    ): Float {
        val headerHeight = 19f
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            strokeWidth = 0.9f
        }
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.headingBold
            textSize = 8.8f
            color = Color.parseColor("#0F172A")
        }

        canvas.drawLine(left, topY, left + width, topY, rulePaint)
        canvas.drawLine(left, topY + headerHeight, left + width, topY + headerHeight, rulePaint)
        val bounds = computeColumnBounds(columns, left, width)
        val textY = topY + 13f

        canvas.drawText(
            ellipsize(columns.testNameLabel, textPaint, bounds.nameWidth - 10f),
            bounds.nameLeft + 6f,
            textY,
            textPaint
        )
        canvas.drawText(
            ellipsize(columns.resultLabel, textPaint, bounds.resultWidth - 8f),
            bounds.resultLeft + 4f,
            textY,
            textPaint
        )
        if (columns.showUnit) {
            canvas.drawText(
                ellipsize(columns.unitLabel, textPaint, bounds.unitWidth - 8f),
                bounds.unitLeft + 4f,
                textY,
                textPaint
            )
        }
        if (columns.showRange) {
            canvas.drawText(
                ellipsize(columns.rangeLabel, textPaint, bounds.rangeWidth - 10f),
                bounds.rangeLeft + 4f,
                textY,
                textPaint
            )
        }
        if (columns.showFlag) {
            canvas.drawText(
                ellipsize(columns.flagLabel, textPaint, bounds.flagWidth - 6f),
                bounds.flagLeft + 4f,
                textY,
                textPaint
            )
        }

        return topY + headerHeight
    }

    private fun measureRowHeight(
        fonts: Fonts,
        row: TestRow,
        columns: TableColumnConfig,
        width: Float
    ): Float {
        if (row.isSectionHeader) return 18f
        val bounds = computeColumnBounds(columns, 0f, width)
        val indentPt = row.indentLevel.coerceIn(0, 3) * 10f
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (row.isBold) fonts.bodyBold else fonts.body
            textSize = 8.8f
        }
        val rangePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.body
            textSize = 8.3f
        }
        val nameLayout = buildStaticLayout(
            row.name,
            namePaint,
            (bounds.nameWidth - 10f - indentPt).toInt().coerceAtLeast(30)
        )
        val rangeLayout = if (columns.showRange && row.referenceRange.isNotBlank()) {
            buildStaticLayout(
                row.referenceRange,
                rangePaint,
                (bounds.rangeWidth - 10f).toInt().coerceAtLeast(30)
            )
        } else null

        val maxTextHeight = max(nameLayout.height, rangeLayout?.height ?: 0)
        return max(15.5f, maxTextHeight + 5.5f)
    }

    private fun drawTestRow(
        canvas: Canvas,
        fonts: Fonts,
        row: TestRow,
        report: LabReportData,
        highlightAbnormal: Boolean,
        left: Float,
        topY: Float,
        width: Float
    ): Float {
        val columns = report.columns
        val rowHeight = measureRowHeight(fonts, row, columns, width)

        if (row.isSectionHeader) {
            val secTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = fonts.headingBold
                textSize = 8.8f
                color = Color.parseColor("#0F172A")
            }
            val secDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                strokeWidth = 0.6f
            }
            canvas.drawText(
                ellipsize(row.name, secTextPaint, width - 12f),
                left + 6f,
                topY + 13f,
                secTextPaint
            )
            canvas.drawLine(left, topY + rowHeight, left + width, topY + rowHeight, secDividerPaint)
            return topY + rowHeight
        }

        val bounds = computeColumnBounds(columns, left, width)
        val indentPt = row.indentLevel.coerceIn(0, 3) * 10f
        val status = evaluateResultStatus(row.result, row.referenceRange, report.patient.sex)
        val isAbnormal = highlightAbnormal && (status == ResultStatus.HIGH || status == ResultStatus.LOW)
        val isClinicalBoldResults = report.header.department.contains("BIOCHEM", ignoreCase = true) ||
            report.header.department.contains("SEROLOG", ignoreCase = true)

        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (row.isBold) fonts.bodyBold else fonts.body
            textSize = 8.8f
            color = Color.parseColor("#0F172A")
        }
        val resultPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (row.isBold || isAbnormal || isClinicalBoldResults) fonts.bodyBold else fonts.body
            textSize = 9.0f
            color = if (isAbnormal) Color.parseColor("#B91C1C") else Color.parseColor("#0F172A")
        }
        val unitPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (row.isBold) fonts.bodyBold else fonts.body
            textSize = 8.5f
            color = Color.parseColor("#1E293B")
        }
        val rangePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = fonts.body
            textSize = 8.3f
            color = Color.parseColor("#334155")
        }

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
            strokeWidth = 0.5f
        }

        // Draw Test Name (indented if sub-item, bold if primary parameter)
        val nameLayout = buildStaticLayout(
            row.name,
            namePaint,
            (bounds.nameWidth - 10f - indentPt).toInt().coerceAtLeast(30)
        )
        canvas.save()
        canvas.translate(bounds.nameLeft + 6f + indentPt, topY + 2.5f)
        nameLayout.draw(canvas)
        canvas.restore()

        // Draw Result
        val baselineY = topY + 11.5f
        if (row.result.isNotBlank()) {
            canvas.drawText(
                ellipsize(row.result, resultPaint, bounds.resultWidth - 8f),
                bounds.resultLeft + 4f,
                baselineY,
                resultPaint
            )
        }

        // Draw Unit
        if (columns.showUnit && row.unit.isNotBlank()) {
            canvas.drawText(
                ellipsize(row.unit, unitPaint, bounds.unitWidth - 8f),
                bounds.unitLeft + 4f,
                baselineY,
                unitPaint
            )
        }

        // Draw Reference Range (wrapped cleanly)
        if (columns.showRange && row.referenceRange.isNotBlank()) {
            val rangeLayout = buildStaticLayout(
                row.referenceRange,
                rangePaint,
                (bounds.rangeWidth - 10f).toInt().coerceAtLeast(30)
            )
            canvas.save()
            canvas.translate(bounds.rangeLeft + 4f, topY + 2.5f)
            rangeLayout.draw(canvas)
            canvas.restore()
        }

        // Draw Flag
        if (columns.showFlag) {
            val flagText = row.flag.ifBlank {
                when (status) {
                    ResultStatus.HIGH -> "H"
                    ResultStatus.LOW -> "L"
                    else -> ""
                }
            }
            if (flagText.isNotBlank()) {
                val flagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = fonts.monoBold
                    textSize = 8.4f
                    color = if (isAbnormal) Color.parseColor("#B91C1C") else Color.parseColor("#334155")
                }
                canvas.drawText(
                    ellipsize(flagText, flagPaint, bounds.flagWidth - 6f),
                    bounds.flagLeft + 4f,
                    baselineY,
                    flagPaint
                )
            }
        }

        canvas.drawLine(left, topY + rowHeight, left + width, topY + rowHeight, dividerPaint)
        return topY + rowHeight
    }

    private fun buildStaticLayout(text: String, paint: TextPaint, widthPx: Int): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.05f)
            .setIncludePad(false)
            .build()
    }

    private fun ellipsize(text: String, paint: TextPaint, maxWidth: Float): String {
        if (maxWidth <= 4f || text.isEmpty()) return ""
        val measured = paint.measureText(text)
        if (measured <= maxWidth) return text
        val ellipsis = "…"
        val ellW = paint.measureText(ellipsis)
        val count = paint.breakText(text, true, (maxWidth - ellW).coerceAtLeast(1f), null)
        return if (count <= 0) ellipsis else text.substring(0, count) + ellipsis
    }
}
