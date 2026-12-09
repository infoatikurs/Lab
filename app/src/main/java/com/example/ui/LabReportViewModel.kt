package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAnalysisMode
import com.example.ai.AiUiState
import com.example.ai.LabReportAiRepository
import com.example.data.ReportPreferencesRepository
import com.example.model.CbcTemplates
import com.example.model.GlobalSettings
import com.example.model.LabReportData
import com.example.model.LipidProfileMode
import com.example.model.PageMargins
import com.example.model.PatientInfo
import com.example.model.PdfPageSize
import com.example.model.QuickPanelChip
import com.example.model.ReportHeaderConfig
import com.example.model.ReportPanelPreset
import com.example.model.SavedReportTemplate
import com.example.model.TableColumnConfig
import com.example.model.TestCatalog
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

enum class EditorMode {
    GUIDED, CUSTOMIZE
}

enum class GuidedStep {
    PATIENT, TESTS, RESULTS
}

@OptIn(FlowPreview::class)
class LabReportViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ReportPreferencesRepository(application.applicationContext)
    private val aiRepository = LabReportAiRepository()

    private val _selectedTab = MutableStateFlow(AppTab.EDITOR)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _editorMode = MutableStateFlow(EditorMode.GUIDED)
    val editorMode: StateFlow<EditorMode> = _editorMode.asStateFlow()

    private val _guidedStep = MutableStateFlow(GuidedStep.PATIENT)
    val guidedStep: StateFlow<GuidedStep> = _guidedStep.asStateFlow()

    private val _selectedTestKeys = MutableStateFlow<Set<String>>(emptySet())
    val selectedTestKeys: StateFlow<Set<String>> = _selectedTestKeys.asStateFlow()

    private val _activeCatalogDepartment = MutableStateFlow("HAEMATOLOGY")
    val activeCatalogDepartment: StateFlow<String> = _activeCatalogDepartment.asStateFlow()

    private val _lipidProfileMode = MutableStateFlow(LipidProfileMode.RANDOM)
    val lipidProfileMode: StateFlow<LipidProfileMode> = _lipidProfileMode.asStateFlow()

    private val _suggestedNextMemo = MutableStateFlow("1001")
    val suggestedNextMemo: StateFlow<String> = _suggestedNextMemo.asStateFlow()

    private val _reportState = MutableStateFlow(CbcTemplates.defaultReport())
    val reportState: StateFlow<LabReportData> = _reportState.asStateFlow()

    private val _globalSettings = MutableStateFlow(GlobalSettings())
    val globalSettings: StateFlow<GlobalSettings> = _globalSettings.asStateFlow()

    private val _savedTemplates = MutableStateFlow<List<SavedReportTemplate>>(emptyList())
    val savedTemplates: StateFlow<List<SavedReportTemplate>> = _savedTemplates.asStateFlow()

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

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _isAiSheetOpen = MutableStateFlow(false)
    val isAiSheetOpen: StateFlow<Boolean> = _isAiSheetOpen.asStateFlow()

    private var aiJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            val loadedSettings = repository.globalSettingsFlow.first()
            val loadedTemplates = repository.savedTemplatesFlow.first()
            val rawReport = repository.lastReportFlow.first()
            val baseReport = when {
                rawReport.templateVersion < 2 && rawReport.rows.all { it.result.isBlank() } -> {
                    CbcTemplates.defaultReport().copy(
                        patient = rawReport.patient,
                        useGlobalMargins = rawReport.useGlobalMargins,
                        customMargins = rawReport.customMargins
                    )
                }
                rawReport.templateVersion < 3 -> {
                    rawReport.copy(
                        header = rawReport.header.copy(showSubTitle = false),
                        templateVersion = 3
                    )
                }
                else -> rawReport
            }

            val isFreshBlankReport = baseReport.patient.patientName.isBlank() &&
                baseReport.rows.all { it.result.isBlank() }

            val loadedReport = if (isFreshBlankReport) {
                _suggestedNextMemo.value = baseReport.patient.memoNo.ifBlank { "1001" }
                _selectedTestKeys.value = emptySet()
                baseReport.copy(
                    patient = baseReport.patient.copy(memoNo = ""),
                    rows = emptyList()
                )
            } else {
                val inferred = TestCatalog.inferSelectedKeysFromRows(baseReport.rows)
                _selectedTestKeys.value = inferred
                if (baseReport.header.department.isNotBlank()) {
                    _activeCatalogDepartment.value = baseReport.header.department
                }
                baseReport
            }

            _globalSettings.value = loadedSettings
            _savedTemplates.value = loadedTemplates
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

    fun setEditorMode(mode: EditorMode) {
        _editorMode.value = mode
        if (mode == EditorMode.CUSTOMIZE && _reportState.value.rows.isEmpty()) {
            _reportState.update { state ->
                val fallback = CbcTemplates.defaultReport()
                state.copy(
                    header = fallback.header,
                    columns = fallback.columns,
                    rows = fallback.rows
                )
            }
        } else if (mode == EditorMode.GUIDED) {
            val inferred = TestCatalog.inferSelectedKeysFromRows(_reportState.value.rows)
            if (inferred.isNotEmpty()) {
                _selectedTestKeys.value = inferred
            }
        }
    }

    fun setGuidedStep(step: GuidedStep) {
        if (step == GuidedStep.RESULTS) {
            val hasCustomRows = _reportState.value.rows.any { !it.isSectionHeader }
            if (_selectedTestKeys.value.isEmpty() && !hasCustomRows) {
                _snackbarMessage.value = "Please tap at least one test to enter results"
                return
            }
            if (_selectedTestKeys.value.isNotEmpty() && _reportState.value.rows.isEmpty()) {
                syncSelectedTestsToReport(_selectedTestKeys.value)
            }
        }
        _guidedStep.value = step
    }

    fun setActiveCatalogDepartment(dept: String) {
        _activeCatalogDepartment.value = dept
    }

    fun setLipidProfileMode(mode: LipidProfileMode) {
        _lipidProfileMode.value = mode
        if (_selectedTestKeys.value.isNotEmpty()) {
            syncSelectedTestsToReport(_selectedTestKeys.value)
        }
    }

    fun applySuggestedMemo() {
        val suggestion = _suggestedNextMemo.value.ifBlank { "1001" }
        updatePatient { it.copy(memoNo = suggestion) }
    }

    fun toggleTestSelection(key: String) {
        val current = _selectedTestKeys.value
        val updated = if (key in current) {
            current - key
        } else {
            val conflicts = TestCatalog.conflictingKeysFor(setOf(key))
            (current - conflicts) + key
        }
        _selectedTestKeys.value = updated
        syncSelectedTestsToReport(updated)
    }

    fun toggleQuickPanel(panel: QuickPanelChip) {
        val current = _selectedTestKeys.value
        val allSelected = panel.memberKeys.isNotEmpty() && panel.memberKeys.all { it in current }
        val switchingLipidMode = panel.preferredLipidMode != null &&
            panel.preferredLipidMode != _lipidProfileMode.value
        panel.preferredLipidMode?.let { _lipidProfileMode.value = it }

        val updated = if (allSelected && !switchingLipidMode) {
            current - panel.memberKeys
        } else {
            val conflicts = TestCatalog.conflictingKeysFor(panel.memberKeys)
            (current - conflicts) + panel.memberKeys
        }
        _selectedTestKeys.value = updated
        syncSelectedTestsToReport(updated)
    }

    fun clearSelectedTests() {
        _selectedTestKeys.value = emptySet()
        _reportState.update { it.copy(rows = emptyList()) }
    }

    fun addCustomTestInGuided(name: String, unit: String, range: String) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        val normTarget = TestCatalog.normalizeName(trimmedName)
        val alreadyExists = _reportState.value.rows.any {
            !it.isSectionHeader && TestCatalog.normalizeName(it.name) == normTarget
        }
        if (alreadyExists) {
            _snackbarMessage.value = "\"$trimmedName\" is already in this report"
            return
        }

        val catalogKey = TestCatalog.findKeyByName(trimmedName)
        if (catalogKey != null) {
            val updatedKeys = (_selectedTestKeys.value - TestCatalog.conflictingKeysFor(setOf(catalogKey))) + catalogKey
            _selectedTestKeys.value = updatedKeys
            syncSelectedTestsToReport(updatedKeys)
            if (unit.isNotBlank() || range.isNotBlank()) {
                _reportState.update { state ->
                    state.copy(
                        rows = state.rows.map { r ->
                            if (r.id == catalogKey) {
                                r.copy(
                                    unit = unit.trim().ifBlank { r.unit },
                                    referenceRange = range.trim().ifBlank { r.referenceRange }
                                )
                            } else r
                        }
                    )
                }
            }
            return
        }

        val newRow = TestRow(
            id = "custom_${UUID.randomUUID()}",
            name = trimmedName,
            unit = unit.trim(),
            referenceRange = range.trim(),
            unitOptions = CbcTemplates.COMMON_UNITS
        )
        _reportState.update { state ->
            state.copy(rows = state.rows + newRow)
        }
    }

    private fun syncSelectedTestsToReport(keys: Set<String>) {
        val lipidMode = _lipidProfileMode.value
        _reportState.update { state ->
            val built = TestCatalog.buildReportFromSelectedKeys(
                selectedKeys = keys,
                existingRows = state.rows,
                lipidMode = lipidMode
            )
            state.copy(
                header = built.header,
                columns = built.columns,
                rows = built.rows
            )
        }
    }

    fun submitGuidedToPreview() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.saveLastReport(_reportState.value)
            }
        }
        _selectedTab.value = AppTab.PREVIEW
        refreshPreview()
    }

    fun openCustomizeFromPreview() {
        _editorMode.value = EditorMode.CUSTOMIZE
        _selectedTab.value = AppTab.EDITOR
    }

    // --- Saved Custom Templates ---

    fun saveCurrentAsTemplate(templateName: String) {
        val cleanName = templateName.trim()
        if (cleanName.isEmpty()) {
            _snackbarMessage.value = "Please enter a template name"
            return
        }
        val current = _reportState.value
        val hasTests = current.rows.any { !it.isSectionHeader }
        if (!hasTests) {
            _snackbarMessage.value = "Select at least one test before saving a template"
            return
        }
        val cleanRows = current.rows.map { row ->
            row.copy(result = "", flag = "")
        }
        val newTemplate = SavedReportTemplate(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            header = current.header,
            columns = current.columns,
            rows = cleanRows,
            lipidModeName = _lipidProfileMode.value.name
        )
        val updatedList = listOf(newTemplate) + _savedTemplates.value.filterNot {
            it.name.equals(cleanName, ignoreCase = true)
        }
        _savedTemplates.value = updatedList
        viewModelScope.launch {
            repository.saveTemplates(updatedList)
        }
        _snackbarMessage.value = "Template \"$cleanName\" saved (${cleanRows.count { !it.isSectionHeader }} tests)"
    }

    fun applySavedTemplate(template: SavedReportTemplate) {
        val lipidMode = runCatching { LipidProfileMode.valueOf(template.lipidModeName) }
            .getOrDefault(LipidProfileMode.RANDOM)
        _lipidProfileMode.value = lipidMode

        val cleanRows = template.rows.map { it.copy(result = "", flag = "") }
        _reportState.update { state ->
            state.copy(
                header = template.header,
                columns = template.columns,
                rows = cleanRows
            )
        }

        val inferredKeys = TestCatalog.inferSelectedKeysFromRows(cleanRows)
        _selectedTestKeys.value = inferredKeys
        if (template.header.department.isNotBlank()) {
            _activeCatalogDepartment.value = template.header.department
        }

        val hasPatientContext = _reportState.value.patient.memoNo.isNotBlank() ||
            _reportState.value.patient.patientName.isNotBlank()
        _selectedTab.value = AppTab.EDITOR
        if (_editorMode.value == EditorMode.GUIDED) {
            _guidedStep.value = if (hasPatientContext || _guidedStep.value != GuidedStep.PATIENT) {
                GuidedStep.RESULTS
            } else {
                GuidedStep.PATIENT
            }
        }
        val testCount = cleanRows.count { !it.isSectionHeader }
        _snackbarMessage.value = "Loaded \"${template.name}\" ($testCount tests)"
    }

    fun deleteSavedTemplate(templateId: String) {
        val target = _savedTemplates.value.firstOrNull { it.id == templateId }
        val updatedList = _savedTemplates.value.filterNot { it.id == templateId }
        _savedTemplates.value = updatedList
        viewModelScope.launch {
            repository.saveTemplates(updatedList)
        }
        if (target != null) {
            _snackbarMessage.value = "Deleted template \"${target.name}\""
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
        if (preset.id == "bio_lipid") _lipidProfileMode.value = LipidProfileMode.RANDOM
        if (preset.id == "bio_lipid_fasting") _lipidProfileMode.value = LipidProfileMode.FASTING

        _reportState.update { state ->
            if (replaceRows) {
                state.copy(
                    header = state.header.copy(
                        topBannerTitle = preset.topBannerTitle,
                        showTopBanner = preset.showTopBanner,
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
                        topBannerTitle = preset.topBannerTitle,
                        showTopBanner = preset.showTopBanner,
                        department = preset.department,
                        testTitle = preset.testTitle,
                        subTitle = preset.subTitle
                    )
                )
            }
        }
        if (replaceRows) {
            _selectedTestKeys.value = TestCatalog.inferSelectedKeysFromRows(_reportState.value.rows)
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
        val existingNames = _reportState.value.rows
            .filter { !it.isSectionHeader }
            .map { TestCatalog.normalizeName(it.name) }
            .toSet()

        val newRow = if (isSectionHeader) {
            TestRow(
                id = UUID.randomUUID().toString(),
                name = "NEW SECTION",
                isSectionHeader = true,
                printWhenBlank = false
            )
        } else {
            var candidate = "New Parameter"
            var counter = 2
            while (TestCatalog.normalizeName(candidate) in existingNames) {
                candidate = "New Parameter $counter"
                counter++
            }
            TestRow(
                id = UUID.randomUUID().toString(),
                name = candidate,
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
        val filtered = _reportState.value.rows.filterNot { it.id == rowId }
        val inferred = TestCatalog.inferSelectedKeysFromRows(filtered)
        _selectedTestKeys.value = inferred

        if (_editorMode.value == EditorMode.GUIDED) {
            val built = TestCatalog.buildReportFromSelectedKeys(
                selectedKeys = inferred,
                existingRows = filtered,
                lipidMode = _lipidProfileMode.value
            )
            _reportState.update { state ->
                state.copy(
                    header = built.header.copy(showSubTitle = state.header.showSubTitle),
                    columns = built.columns,
                    rows = built.rows
                )
            }
        } else {
            val pruned = pruneEmptySectionHeaders(filtered)
            _reportState.update { it.copy(rows = pruned) }
        }
    }

    private fun pruneEmptySectionHeaders(rows: List<TestRow>): List<TestRow> {
        val result = mutableListOf<TestRow>()
        var i = 0
        while (i < rows.size) {
            val row = rows[i]
            if (row.isSectionHeader) {
                var hasChild = false
                var j = i + 1
                while (j < rows.size && !rows[j].isSectionHeader) {
                    hasChild = true
                    j++
                }
                if (hasChild || row.printWhenBlank) {
                    result.add(row)
                }
            } else {
                result.add(row)
            }
            i++
        }
        return result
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
        val currentMemo = _reportState.value.patient.memoNo.ifBlank { _suggestedNextMemo.value }
        val nextMemo = if (autoInc) incrementMemoNumber(currentMemo) else ""
        _suggestedNextMemo.value = nextMemo.ifBlank { "1001" }

        if (_editorMode.value == EditorMode.GUIDED) {
            _selectedTestKeys.value = emptySet()
            _guidedStep.value = GuidedStep.PATIENT
            _selectedTab.value = AppTab.EDITOR
            _reportState.update { state ->
                state.copy(
                    patient = state.patient.copy(
                        patientName = "",
                        age = "",
                        phone = "",
                        memoNo = "",
                        labId = "",
                        reportDate = todayFormatted()
                    ),
                    rows = emptyList()
                )
            }
            _lastSavedResult.value = null
            viewModelScope.launch {
                repository.saveLastReport(_reportState.value)
            }
            _snackbarMessage.value = "Enter new Patient ID to begin"
        } else {
            _reportState.update { state ->
                state.copy(
                    patient = state.patient.copy(
                        patientName = "",
                        age = "",
                        phone = "",
                        memoNo = nextMemo,
                        labId = "",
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
    }

    fun resetToDefaultCbcTemplate() {
        val defaultRows = CbcTemplates.defaultCbcRows()
        _selectedTestKeys.value = TestCatalog.inferSelectedKeysFromRows(defaultRows)
        _reportState.update { state ->
            state.copy(
                header = ReportHeaderConfig(),
                columns = TableColumnConfig(),
                rows = defaultRows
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

    // --- Gemini AI Insights ---

    fun openAiSheet() {
        _isAiSheetOpen.value = true
    }

    fun closeAiSheet() {
        _isAiSheetOpen.value = false
    }

    fun showNotice(message: String) {
        _snackbarMessage.value = message
    }

    fun runAiAnalysis(mode: AiAnalysisMode, customQuestion: String? = null) {
        aiJob?.cancel()
        val snapshot = _reportState.value
        aiJob = viewModelScope.launch {
            aiRepository.streamReportAnalysis(snapshot, mode, customQuestion).collect { state ->
                _aiState.value = state
            }
        }
    }
}
