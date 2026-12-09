package com.example.model

import com.squareup.moshi.JsonClass
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class PdfPageSize(val label: String, val widthPt: Int, val heightPt: Int) {
    A4("A4 (210 × 297 mm)", 595, 842),
    LETTER("Letter (8.5 × 11 in)", 612, 792)
}

@JsonClass(generateAdapter = true)
data class PageMargins(
    val headerTopMm: Float = 38f,
    val footerBottomMm: Float = 26f,
    val leftMm: Float = 14f,
    val rightMm: Float = 14f
)

@JsonClass(generateAdapter = true)
data class TableColumnConfig(
    val testNameLabel: String = "Test Name",
    val resultLabel: String = "Result",
    val unitLabel: String = "Unit",
    val rangeLabel: String = "Reference Range",
    val flagLabel: String = "Flag",
    val showUnit: Boolean = true,
    val showRange: Boolean = true,
    val showFlag: Boolean = false,
    val testNameWeight: Float = 0.36f,
    val resultWeight: Float = 0.18f,
    val unitWeight: Float = 0.16f,
    val rangeWeight: Float = 0.30f,
    val flagWeight: Float = 0.10f
)

@JsonClass(generateAdapter = true)
data class TestRow(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val result: String = "",
    val unit: String = "",
    val referenceRange: String = "",
    val normalValue: String = "",
    val flag: String = "",
    val printWhenBlank: Boolean = false,
    val isSectionHeader: Boolean = false,
    val unitOptions: List<String> = emptyList(),
    val rangeOptions: List<String> = emptyList(),
    val resultOptions: List<String> = emptyList()
) {
    val shouldPrint: Boolean
        get() = if (isSectionHeader) {
            printWhenBlank
        } else {
            result.isNotBlank() || printWhenBlank
        }
}

@JsonClass(generateAdapter = true)
data class PatientInfo(
    val patientName: String = "",
    val age: String = "",
    val sex: String = "Male",
    val phone: String = "",
    val memoNo: String = "1001",
    val reportDate: String = todayFormatted(),
    val referredBy: String = "Self"
)

@JsonClass(generateAdapter = true)
data class ReportHeaderConfig(
    val department: String = "HAEMATOLOGY",
    val testTitle: String = "COMPLETE BLOOD COUNT (CBC)",
    val subTitle: String = "Automated 5-Part Hematology Analyzer (EDTA Whole Blood)",
    val showSubTitle: Boolean = true
)

@JsonClass(generateAdapter = true)
data class LabReportData(
    val patient: PatientInfo = PatientInfo(),
    val header: ReportHeaderConfig = ReportHeaderConfig(),
    val columns: TableColumnConfig = TableColumnConfig(),
    val rows: List<TestRow> = emptyList(),
    val useGlobalMargins: Boolean = true,
    val customMargins: PageMargins = PageMargins()
)

@JsonClass(generateAdapter = true)
data class GlobalSettings(
    val defaultMargins: PageMargins = PageMargins(),
    val savedFolderUri: String? = null,
    val savedFolderDisplayName: String = "Downloads / LabReports",
    val autoSaveOnPrint: Boolean = false,
    val autoIncrementMemo: Boolean = true,
    val pdfPageSize: PdfPageSize = PdfPageSize.A4,
    val highlightAbnormalInPdf: Boolean = true
)

fun todayFormatted(): String {
    return SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())
}

enum class ResultStatus {
    NONE, NORMAL, LOW, HIGH
}

fun evaluateResultStatus(resultText: String, rangeText: String, sex: String): ResultStatus {
    val trimmedResult = resultText.trim()
    if (trimmedResult.isEmpty() || rangeText.isBlank()) return ResultStatus.NONE

    val lines = rangeText.split('\n', '|').map { it.trim() }.filter { it.isNotEmpty() }
    val matchingLine = when {
        lines.size == 1 -> lines.first()
        sex.equals("Female", ignoreCase = true) ->
            lines.firstOrNull { it.startsWith("F", ignoreCase = true) } ?: lines.first()
        sex.equals("Male", ignoreCase = true) ->
            lines.firstOrNull { it.startsWith("M", ignoreCase = true) } ?: lines.first()
        else -> lines.first()
    }

    val value = trimmedResult.replace(",", "").toDoubleOrNull()
    if (value != null) {
        val cleanLine = matchingLine.replace(",", "")
        val rangeRegex = Regex("""(\d+(?:\.\d+)?)\s*[-–to]+\s*(\d+(?:\.\d+)?)""")
        val rangeMatch = rangeRegex.find(cleanLine)
        if (rangeMatch != null) {
            val min = rangeMatch.groupValues[1].toDoubleOrNull() ?: return ResultStatus.NONE
            val max = rangeMatch.groupValues[2].toDoubleOrNull() ?: return ResultStatus.NONE
            return when {
                value < min -> ResultStatus.LOW
                value > max -> ResultStatus.HIGH
                else -> ResultStatus.NORMAL
            }
        }

        val lessThanRegex = Regex("""(?:<|Up to|up to)\s*(\d+(?:\.\d+)?)""")
        val ltMatch = lessThanRegex.find(cleanLine)
        if (ltMatch != null) {
            val max = ltMatch.groupValues[1].toDoubleOrNull() ?: return ResultStatus.NONE
            return if (value > max) ResultStatus.HIGH else ResultStatus.NORMAL
        }

        val greaterThanRegex = Regex("""(?:>|Above|above)\s*(\d+(?:\.\d+)?)""")
        val gtMatch = greaterThanRegex.find(cleanLine)
        if (gtMatch != null) {
            val min = gtMatch.groupValues[1].toDoubleOrNull() ?: return ResultStatus.NONE
            return if (value < min) ResultStatus.LOW else ResultStatus.NORMAL
        }
        return ResultStatus.NONE
    }

    // Qualitative evaluation (e.g. Negative / Non-Reactive / Nil vs Positive / Reactive / +)
    val normLower = matchingLine.lowercase()
    val resLower = trimmedResult.lowercase()
    val normalKeywords = listOf("negative", "non-reactive", "nil", "absent", "none", "not seen", "sensitive")
    val abnormalKeywords = listOf("positive", "reactive", "present", "detected", "trace", "+", "resistant")

    return when {
        normalKeywords.any { normLower.contains(it) } && normalKeywords.any { resLower == it } ->
            ResultStatus.NORMAL
        normalKeywords.any { normLower.contains(it) } && abnormalKeywords.any { resLower.contains(it) } ->
            ResultStatus.HIGH
        else -> ResultStatus.NONE
    }
}

fun incrementMemoNumber(current: String): String {
    val trimmed = current.trim()
    val regex = Regex("""^(.*?)(\d+)$""")
    val match = regex.find(trimmed) ?: return if (trimmed.isEmpty()) "1001" else trimmed
    val prefix = match.groupValues[1]
    val numStr = match.groupValues[2]
    val nextNum = (numStr.toLongOrNull() ?: 0L) + 1L
    val padded = nextNum.toString().padStart(numStr.length, '0')
    return "$prefix$padded"
}
