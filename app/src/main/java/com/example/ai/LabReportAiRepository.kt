package com.example.ai

import android.util.Log
import com.example.model.LabReportData
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "LabReportAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

enum class AiAnalysisMode(val label: String, val instruction: String) {
    CLINICAL_SUMMARY(
        label = "Analyze Report",
        instruction = "Provide a concise clinical interpretation of these lab findings: highlight abnormal or borderline parameters, summarize potential clinical patterns, and suggest standard confirmatory follow-up tests if relevant."
    ),
    CONSISTENCY_CHECK(
        label = "Check Consistency",
        instruction = "Perform a laboratory quality-control & mathematical consistency check on these entered values (e.g., differential leucocyte count sum = 100%, Rule of Three between Hb/RBC/PCV, MCV/MCH/MCHC checks, bilirubin fractions, cholesterol ratios, or mismatched units/ranges). Note any discrepancies clearly."
    ),
    PATIENT_EXPLANATION(
        label = "Plain Summary",
        instruction = "Explain these lab results in clear, calm, plain English that is easy for a patient to understand, noting which values are within normal range and which should be discussed with their doctor."
    )
}

class LabReportAiRepository {

    private val sharedSystemInstruction = content {
        text(
            "You are a clinical laboratory decision-support assistant for diagnostic lab technicians and clinicians. " +
                "Only analyze the test parameters and values explicitly provided in the prompt—never invent missing results. " +
                "Be concise, structured with clear bullet points, and end with a brief reminder that final interpretation must be confirmed by a qualified pathologist or physician."
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = sharedSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun streamReportAnalysis(
        report: LabReportData,
        mode: AiAnalysisMode,
        customQuestion: String? = null
    ): Flow<AiUiState> = flow {
        val enteredRows = report.rows.filter { !it.isSectionHeader && it.result.isNotBlank() }
        if (enteredRows.isEmpty() && customQuestion.isNullOrBlank()) {
            emit(AiUiState.Error("Enter at least one test result (or ask a question) before running AI analysis."))
            return@flow
        }

        val prompt = buildPrompt(report, mode, customQuestion)
        emit(AiUiState.Loading)

        try {
            val fullText = runWithFallback { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(AiUiState.Streaming(accumulated.toString()))
                    }
                }
                accumulated.toString()
            }

            if (fullText.isNotBlank()) {
                emit(AiUiState.Success(fullText))
            } else {
                emit(AiUiState.Error("Gemini returned an empty response. Please try again."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI analysis timed out after fallback attempt", e)
            emit(AiUiState.Error("Request timed out. Check your network connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI analysis failed", e)
            emit(AiUiState.Error(e.localizedMessage ?: "AI request failed."))
        }
    }

    private fun buildPrompt(
        report: LabReportData,
        mode: AiAnalysisMode,
        customQuestion: String?
    ): String = buildString {
        appendLine("Department: ${report.header.department}")
        appendLine("Test Panel: ${report.header.testTitle}")
        appendLine(
            "Patient Demographics: Age=${report.patient.age.ifBlank { "Not specified" }}, " +
                "Sex=${report.patient.sex.ifBlank { "Not specified" }}"
        )
        appendLine()

        val enteredRows = report.rows.filter { !it.isSectionHeader && it.result.isNotBlank() }
        if (enteredRows.isNotEmpty()) {
            appendLine("Entered Test Results:")
            enteredRows.forEach { row ->
                val unitPart = if (row.unit.isNotBlank()) " ${row.unit}" else ""
                val rangePart = if (row.referenceRange.isNotBlank()) " (Ref: ${row.referenceRange})" else ""
                appendLine("- ${row.name}: ${row.result}$unitPart$rangePart")
            }
            appendLine()
        }

        if (!customQuestion.isNullOrBlank()) {
            appendLine("User Question: ${customQuestion.trim()}")
        } else {
            appendLine("Task: ${mode.instruction}")
        }
    }
}
