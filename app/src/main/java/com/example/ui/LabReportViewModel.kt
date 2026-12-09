package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ReportPreferencesRepository
import com.example.model.CbcTemplates
import com.example.model.GlobalSettings
import com.example.model.LabReportData
import com.example.model.PageMargins
import com.example.model.PatientInfo
import com.example.model.PdfPageSize
import com.example.model.ReportHeaderConfig
import com.example.model.ReportPanelPreset
import com.example.model.TableColumnConfig
import com.example.model.TestRow
import com.example.model.incrementMemoNumber
import com.example.model.todayFormatted
import com.example.pdf.LabReportPdfGenerator
import com.example.pdf.PdfFileSaver
import com.example.pdf.SavedPdfResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

enum class AppTab {
    EDITOR, PREVIEW, DEFAULTS
}

@OptIn(FlowPreview::class)
class LabReportViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ReportPreferencesRepository(application.applicationContext)

    private val _selectedTab = MutableStateFlow(AppTab.EDITOR)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _reportState = MutableStateFlow(CbcTemplates.defaultReport())
    val reportState: StateFlow<LabReportData> = _reportState.asStateFlow()

    private val _globalSettings = MutableStateFlow(GlobalSettings())
    val globalSettings: StateFlow<GlobalSettings> = _globalSettings.asStateFlow()

    private val _previewPages = MutableStateFlow<List<Bitmap>>(emptyList())
    val previewPages: StateFlow<List<Bitmap>> = _previewPages.asStateFlow()

    private val _previewPdfFile = MutableStateFlow<File?>(null)
    val previewPdfFile: StateFlow<File?> = _previewPdfFile.asStateFlow()

    private val _isGeneratingPreview = MutableStateFlow(false)
    val isGeneratingPreview: StateFlow<Boolean> = _isGeneratingPreview.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _lastSavedResult = MutableStateFlow<SavedPdfResult?>(null)
    val lastSavedResult: StateFlow<SavedPdfResult?> = _lastSavedResult.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _showMarginGuides = MutableStateFlow(true)
    val showMarginGuides: StateFlow<Boolean> = _showMarginGuides.asStateFlow()

    init {
        viewModelScope.launch {
            val loadedSettings = repository.globalSettingsFlow.first()
            val loadedReport = repository.lastReportFlow.first()
            _globalSettings.value = loadedSettings
            _reportState.value = loadedReport
            refreshPreview()

            // Auto-persist latest report edits (no history list, only last report)
            launch {
                _reportState
                    .drop(1)
                    .debounce(350L)
                    .collectLatest { report ->
                        repository.saveLastReport(report)
                    }
            }

            launch {
                _globalSettings
                    .drop(1)
                    .debounce(250L)
                    .collectLatest { settings ->
                        repository.saveGlobalSettings(settings)
                    }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
        if (tab == AppTab.PREVIEW) {
            refreshPreview()
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun toggleMarginGuides() {
        _showMarginGuides.update { !it }
    }

    // --- Patient Updates ---

    fun updatePatient(transform: (PatientInfo) -> PatientInfo) {
        _reportState.update { it.copy(patient = transform(it.patient)) }
    }

    fun setReportDateToday() {
        updatePatient { it.copy(reportDate = todayFormatted()) }
    }

    // --- Header & Column Updates ---

    fun updateHeader(transform: (ReportHeaderConfig) -> ReportHeaderConfig) {
        _reportState.update { it.copy(header = transform(it.header)) }
    }

    fun updateColumns(transform: (TableColumnConfig) -> TableColumnConfig) {
        _reportState.update { it.copy(columns = transform(it.columns)) }
    }

    fun hasEnteredResults(): Boolean {
        return _reportState.value.rows.any { !it.isSectionHeader && it.result.isNotBlank() }
    }

    fun applyPanelPreset(preset: ReportPanelPreset, replaceRows: Boolean = true) {
        _reportState.update { state ->
            if (replaceRows) {
                state.copy(
                    header = state.header.copy(
                        department = preset.department,
                        testTitle = preset.testTitle,
                        subTitle = preset.subTitle
                    ),
                    columns = preset.columns,
                    rows = preset.rowsBuilder()
                )
            } else {
                state.copy(
                    header = state.header.copy(
                        department = preset.department,
                        testTitle = preset.testTitle,
                        subTitle = preset.subTitle
                    )
                )
            }
        }
        if (replaceRows) {
            _snackbarMessage.value = "Loaded ${preset.department}: ${preset.testTitle}"
        }
    }

    // --- Per-report Margins ---

    fun setUseGlobalMargins(useGlobal: Boolean) {
        _reportState.update { current ->
            val updatedCustom = if (!useGlobal && current.useGlobalMargins) {
                _globalSettings.value.defaultMargins
            } else {
                current.customMargins
            }
            current.copy(useGlobalMargins = useGlobal, customMargins = updatedCustom)
        }
    }

    fun updateCustomMargins(transform: (PageMargins) -> PageMargins) {
        _reportState.update {
            it.copy(
                useGlobalMargins = false,
                customMargins = transform(it.customMargins)
            )
        }
    }

    // --- Global Defaults ---

    fun updateGlobalSettings(transform: (GlobalSettings) -> GlobalSettings) {
        _globalSettings.update(transform)
    }

    fun updateDefaultMargins(transform: (PageMargins) -> PageMargins) {
        _globalSettings.update { it.copy(defaultMargins = transform(it.defaultMargins)) }
    }

    fun updatePdfPageSize(size: PdfPageSize) {
        _globalSettings.update { it.copy(pdfPageSize = size) }
    }

    fun setSavedFolder(treeUri: Uri) {
        val name = PdfFileSaver.getFolderDisplayName(getApplication(), treeUri)
        _globalSettings.update {
            it.copy(
                savedFolderUri = treeUri.toString(),
                savedFolderDisplayName = name
            )
        }
        _snackbarMessage.value = "Save folder set to: $name"
    }

    fun resetSavedFolderToDefault() {
        _globalSettings.update {
            it.copy(
                savedFolderUri = null,
                savedFolderDisplayName = "Downloads / LabReports"
            )
        }
        _snackbarMessage.value = "Save folder reset to Downloads / LabReports"
    }

    // --- Test Rows ---

    fun updateRow(rowId: String, transform: (TestRow) -> TestRow) {
        _reportState.update { state ->
            state.copy(
                rows = state.rows.map { if (it.id == rowId) transform(it) else it }
            )
        }
    }

    fun addTestRow(isSectionHeader: Boolean = false) {
        val newRow = if (isSectionHeader) {
            TestRow(
                id = UUID.randomUUID().toString(),
                name = "NEW SECTION",
                isSectionHeader = true,
                printWhenBlank = false
            )
        } else {
            TestRow(
                id = UUID.randomUUID().toString(),
                name = "New Parameter",
                result = "",
                unit = "mg/dL",
                referenceRange = "",
                normalValue = "",
                printWhenBlank = false,
                unitOptions = CbcTemplates.COMMON_UNITS
            )
        }
        _reportState.update { it.copy(rows = it.rows + newRow) }
    }

    fun removeRow(rowId: String) {
        _reportState.update { state ->
            state.copy(rows = state.rows.filterNot { it.id == rowId })
        }
    }

    fun moveRow(rowId: String, delta: Int) {
        _reportState.update { state ->
            val list = state.rows.toMutableList()
            val idx = list.indexOfFirst { it.id == rowId }
            if (idx == -1) return@update state
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (idx == target) return@update state
            val item = list.removeAt(idx)
            list.add(target, item)
            state.copy(rows = list)
        }
    }

    fun fillAllNormalValues() {
        var filledCount = 0
        _reportState.update { state ->
            state.copy(
                rows = state.rows.map { row ->
                    if (!row.isSectionHeader && row.normalValue.isNotBlank()) {
                        filledCount++
                        row.copy(result = row.normalValue, flag = "")
                    } else {
                        row
                    }
                }
            )
        }
        _snackbarMessage.value = "Filled $filledCount normal values"
    }

    fun clearAllResults() {
        _reportState.update { state ->
            state.copy(
                rows = state.rows.map { row ->
                    row.copy(result = "", flag = "")
                }
            )
        }
        _snackbarMessage.value = "All test results cleared"
    }

    fun newPatientKeepTemplate() {
        val autoInc = _globalSettings.value.autoIncrementMemo
        _reportState.update { state ->
            val nextMemo = if (autoInc) incrementMemoNumber(state.patient.memoNo) else ""
            state.copy(
                patient = state.patient.copy(
                    patientName = "",
                    age = "",
                    phone = "",
                    memoNo = nextMemo,
                    reportDate = todayFormatted()
                ),
                rows = state.rows.map { it.copy(result = "", flag = "") }
            )
        }
        _lastSavedResult.value = null
        viewModelScope.launch {
            repository.saveLastReport(_reportState.value)
        }
        _snackbarMessage.value = "Ready for next patient (template preserved)"
    }

    fun resetToDefaultCbcTemplate() {
        _reportState.update { state ->
            state.copy(
                header = ReportHeaderConfig(),
                columns = TableColumnConfig(),
                rows = CbcTemplates.defaultCbcRows()
            )
        }
        _snackbarMessage.value = "Restored default CBC template"
    }

    // --- PDF Preview, Save & Print ---

    fun refreshPreview() {
        val report = _reportState.value
        val settings = _globalSettings.value
        viewModelScope.launch {
            _isGeneratingPreview.value = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val file = LabReportPdfGenerator.generatePreviewFile(
                        getApplication(),
                        report,
                        settings
                    )
                    val bitmaps = LabReportPdfGenerator.renderPdfPagesForPreview(file)
                    file to bitmaps
                }
            }
            result.onSuccess { (file, bitmaps) ->
                _previewPdfFile.value = file
                _previewPages.value = bitmaps
            }.onFailure { err ->
                _snackbarMessage.value = "Preview error: ${err.localizedMessage ?: "Failed"}"
            }
            _isGeneratingPreview.value = false
        }
    }

    fun savePdfNow() {
        val report = _reportState.value
        val settings = _globalSettings.value
        viewModelScope.launch {
            _isSaving.value = true
            withContext(Dispatchers.IO) {
                repository.saveLastReport(report)
            }
            val saveOutcome = withContext(Dispatchers.IO) {
                runCatching {
                    val saved = PdfFileSaver.savePdfToConfiguredFolder(
                        getApplication(),
                        report,
                        settings
                    )
                    val previewFile = LabReportPdfGenerator.generatePreviewFile(
                        getApplication(),
                        report,
                        settings
                    )
                    val bitmaps = LabReportPdfGenerator.renderPdfPagesForPreview(previewFile)
                    Triple(saved, previewFile, bitmaps)
                }
            }
            saveOutcome.onSuccess { (saved, previewFile, bitmaps) ->
                _lastSavedResult.value = saved
                _previewPdfFile.value = previewFile
                _previewPages.value = bitmaps
                _snackbarMessage.value = "Saved PDF to ${saved.locationLabel}"
            }.onFailure { err ->
                _snackbarMessage.value = "Save failed: ${err.localizedMessage ?: "Unknown error"}"
            }
            _isSaving.value = false
        }
    }

    fun printCurrentReport() {
        val report = _reportState.value
        val settings = _globalSettings.value
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.saveLastReport(report)
                if (settings.autoSaveOnPrint) {
                    runCatching {
                        val saved = PdfFileSaver.savePdfToConfiguredFolder(
                            getApplication(),
                            report,
                            settings
                        )
                        _lastSavedResult.value = saved
                    }
                }
            }
            val file = withContext(Dispatchers.IO) {
                runCatching {
                    LabReportPdfGenerator.generatePreviewFile(getApplication(), report, settings)
                }.getOrNull()
            }
            if (file != null) {
                _previewPdfFile.value = file
                val jobName = "LabReport_${report.patient.memoNo.ifBlank { "Report" }}"
                PdfFileSaver.printPdfFile(getApplication(), file, jobName)
            } else {
                _snackbarMessage.value = "Unable to prepare PDF for printing"
            }
        }
    }
}
