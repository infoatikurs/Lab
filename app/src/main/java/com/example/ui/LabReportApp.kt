package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pdf.LabReportPdfGenerator
import com.example.ui.components.AiInsightsBottomSheet
import com.example.ui.components.DefaultsSettingsScreen
import com.example.ui.components.GuidedEntryFlow
import com.example.ui.components.PatientInfoCard
import com.example.ui.components.PdfPreviewScreen
import com.example.ui.components.ReportHeaderAndColumnsCard
import com.example.ui.components.ReportMarginsCard
import com.example.ui.components.SaveTemplateDialog
import com.example.ui.components.SavedTemplatesDialog
import com.example.ui.components.TestActionsBar
import com.example.ui.components.TestRowCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabReportApp(
    viewModel: LabReportViewModel = viewModel()
) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val editorMode by viewModel.editorMode.collectAsStateWithLifecycle()
    val guidedStep by viewModel.guidedStep.collectAsStateWithLifecycle()
    val selectedTestKeys by viewModel.selectedTestKeys.collectAsStateWithLifecycle()
    val activeCatalogDepartment by viewModel.activeCatalogDepartment.collectAsStateWithLifecycle()
    val suggestedNextMemo by viewModel.suggestedNextMemo.collectAsStateWithLifecycle()
    val report by viewModel.reportState.collectAsStateWithLifecycle()
    val settings by viewModel.globalSettings.collectAsStateWithLifecycle()
    val savedTemplates by viewModel.savedTemplates.collectAsStateWithLifecycle()
    val previewPages by viewModel.previewPages.collectAsStateWithLifecycle()
    val previewPdfFile by viewModel.previewPdfFile.collectAsStateWithLifecycle()
    val isGeneratingPreview by viewModel.isGeneratingPreview.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val lastSavedResult by viewModel.lastSavedResult.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val showMarginGuides by viewModel.showMarginGuides.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val isAiSheetOpen by viewModel.isAiSheetOpen.collectAsStateWithLifecycle()

    var moreMenuExpanded by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var showSavedTemplatesDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val activeMargins = remember(report, settings) {
        LabReportPdfGenerator.resolveMargins(report, settings)
    }

    BackHandler(
        enabled = selectedTab != AppTab.EDITOR ||
            (editorMode == EditorMode.GUIDED && guidedStep != GuidedStep.PATIENT)
    ) {
        when {
            selectedTab != AppTab.EDITOR -> viewModel.selectTab(AppTab.EDITOR)
            editorMode == EditorMode.GUIDED && guidedStep == GuidedStep.RESULTS ->
                viewModel.setGuidedStep(GuidedStep.TESTS)
            editorMode == EditorMode.GUIDED && guidedStep == GuidedStep.TESTS ->
                viewModel.setGuidedStep(GuidedStep.PATIENT)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.primary
                    ),
                    title = {
                        Column {
                            Text(
                                text = "LabReport Pro",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${report.header.department} • Memo ${report.patient.memoNo.ifBlank { "-" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    },
                    actions = {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(20.dp),
                                strokeWidth = 2.dp
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { moreMenuExpanded = true },
                                modifier = Modifier.testTag("top_more_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = "More options"
                                )
                            }
                            DropdownMenu(
                                expanded = moreMenuExpanded,
                                onDismissRequest = { moreMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("New Patient") },
                                    leadingIcon = { Icon(Icons.Filled.PersonAdd, contentDescription = null) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        viewModel.newPatientKeepTemplate()
                                    },
                                    modifier = Modifier.testTag("menu_new_patient")
                                )
                                DropdownMenuItem(
                                    text = { Text("Save as Template") },
                                    leadingIcon = { Icon(Icons.Filled.BookmarkAdd, contentDescription = null) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        showSaveTemplateDialog = true
                                    },
                                    modifier = Modifier.testTag("menu_save_template")
                                )
                                DropdownMenuItem(
                                    text = {
                                        val suffix = if (savedTemplates.isNotEmpty()) " (${savedTemplates.size})" else ""
                                        Text("Saved Templates$suffix")
                                    },
                                    leadingIcon = { Icon(Icons.Filled.Bookmarks, contentDescription = null) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        showSavedTemplatesDialog = true
                                    },
                                    modifier = Modifier.testTag("menu_saved_templates")
                                )
                                DropdownMenuItem(
                                    text = { Text("Save PDF") },
                                    leadingIcon = { Icon(Icons.Filled.Save, contentDescription = null) },
                                    enabled = !isSaving,
                                    onClick = {
                                        moreMenuExpanded = false
                                        viewModel.savePdfNow()
                                    },
                                    modifier = Modifier.testTag("menu_save_pdf")
                                )
                                DropdownMenuItem(
                                    text = { Text("AI Insights") },
                                    leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                                    onClick = {
                                        moreMenuExpanded = false
                                        viewModel.openAiSheet()
                                    },
                                    modifier = Modifier.testTag("menu_ai_insights")
                                )
                                HorizontalDivider()
                                val nextMode = if (editorMode == EditorMode.GUIDED) {
                                    EditorMode.CUSTOMIZE
                                } else {
                                    EditorMode.GUIDED
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (nextMode == EditorMode.CUSTOMIZE) {
                                                "Full Customize Mode"
                                            } else {
                                                "Quick Guided Mode"
                                            }
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (nextMode == EditorMode.CUSTOMIZE) {
                                                Icons.Filled.Tune
                                            } else {
                                                Icons.Filled.Checklist
                                            },
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        moreMenuExpanded = false
                                        viewModel.setEditorMode(nextMode)
                                        viewModel.selectTab(AppTab.EDITOR)
                                    },
                                    modifier = Modifier.testTag("menu_toggle_editor_mode")
                                )
                            }
                        }
                    }
                )
            },
            floatingActionButton = {
                if (selectedTab == AppTab.EDITOR && editorMode == EditorMode.CUSTOMIZE && !isWideScreen) {
                    FloatingActionButton(
                        onClick = { viewModel.savePdfNow() },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_save_pdf")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = "One-click save PDF"
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == AppTab.EDITOR,
                            onClick = { viewModel.selectTab(AppTab.EDITOR) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == AppTab.EDITOR) Icons.Filled.EditNote else Icons.Outlined.EditNote,
                                    contentDescription = "Report Editor"
                                )
                            },
                            label = { Text("Report") },
                            modifier = Modifier.testTag("nav_editor")
                        )
                        NavigationBarItem(
                            selected = selectedTab == AppTab.PREVIEW,
                            onClick = { viewModel.selectTab(AppTab.PREVIEW) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == AppTab.PREVIEW) Icons.Filled.PictureAsPdf else Icons.Outlined.PictureAsPdf,
                                    contentDescription = "PDF Preview"
                                )
                            },
                            label = { Text("PDF Preview") },
                            modifier = Modifier.testTag("nav_preview")
                        )
                        NavigationBarItem(
                            selected = selectedTab == AppTab.DEFAULTS,
                            onClick = { viewModel.selectTab(AppTab.DEFAULTS) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == AppTab.DEFAULTS) Icons.Filled.Tune else Icons.Outlined.Tune,
                                    contentDescription = "Defaults & Folder"
                                )
                            },
                            label = { Text("Defaults") },
                            modifier = Modifier.testTag("nav_defaults")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        NavigationRailItem(
                            selected = selectedTab == AppTab.EDITOR,
                            onClick = { viewModel.selectTab(AppTab.EDITOR) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == AppTab.EDITOR) Icons.Filled.EditNote else Icons.Outlined.EditNote,
                                    contentDescription = "Report Editor"
                                )
                            },
                            label = { Text("Report") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == AppTab.PREVIEW,
                            onClick = { viewModel.selectTab(AppTab.PREVIEW) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == AppTab.PREVIEW) Icons.Filled.PictureAsPdf else Icons.Outlined.PictureAsPdf,
                                    contentDescription = "PDF Preview"
                                )
                            },
                            label = { Text("Preview") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == AppTab.DEFAULTS,
                            onClick = { viewModel.selectTab(AppTab.DEFAULTS) },
                            icon = {
                                Icon(
                                    imageVector = if (selectedTab == AppTab.DEFAULTS) Icons.Filled.Tune else Icons.Outlined.Tune,
                                    contentDescription = "Defaults"
                                )
                            },
                            label = { Text("Defaults") }
                        )
                    }
                }

                when (selectedTab) {
                    AppTab.EDITOR -> {
                        if (isWideScreen) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                EditorPaneWithMode(
                                    viewModel = viewModel,
                                    editorMode = editorMode,
                                    guidedStep = guidedStep,
                                    selectedTestKeys = selectedTestKeys,
                                    activeCatalogDepartment = activeCatalogDepartment,
                                    suggestedNextMemo = suggestedNextMemo,
                                    savedTemplates = savedTemplates,
                                    onRequestSaveTemplate = { showSaveTemplateDialog = true },
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .fillMaxHeight()
                                )
                                PdfPreviewScreen(
                                    pages = previewPages,
                                    previewFile = previewPdfFile,
                                    activeMargins = activeMargins,
                                    pageSize = settings.pdfPageSize,
                                    showMarginGuides = showMarginGuides,
                                    isGenerating = isGeneratingPreview,
                                    isSaving = isSaving,
                                    lastSavedResult = lastSavedResult,
                                    targetFolderLabel = settings.savedFolderDisplayName,
                                    onToggleMarginGuides = { viewModel.toggleMarginGuides() },
                                    onRefreshPreview = { viewModel.refreshPreview() },
                                    onSavePdf = { viewModel.savePdfNow() },
                                    onPrintPdf = { viewModel.printCurrentReport() },
                                    onCustomizeReport = { viewModel.openCustomizeFromPreview() },
                                    modifier = Modifier
                                        .weight(0.85f)
                                        .fillMaxHeight()
                                )
                            }
                        } else {
                            EditorPaneWithMode(
                                viewModel = viewModel,
                                editorMode = editorMode,
                                guidedStep = guidedStep,
                                selectedTestKeys = selectedTestKeys,
                                activeCatalogDepartment = activeCatalogDepartment,
                                suggestedNextMemo = suggestedNextMemo,
                                savedTemplates = savedTemplates,
                                onRequestSaveTemplate = { showSaveTemplateDialog = true },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    AppTab.PREVIEW -> {
                        PdfPreviewScreen(
                            pages = previewPages,
                            previewFile = previewPdfFile,
                            activeMargins = activeMargins,
                            pageSize = settings.pdfPageSize,
                            showMarginGuides = showMarginGuides,
                            isGenerating = isGeneratingPreview,
                            isSaving = isSaving,
                            lastSavedResult = lastSavedResult,
                            targetFolderLabel = settings.savedFolderDisplayName,
                            onToggleMarginGuides = { viewModel.toggleMarginGuides() },
                            onRefreshPreview = { viewModel.refreshPreview() },
                            onSavePdf = { viewModel.savePdfNow() },
                            onPrintPdf = { viewModel.printCurrentReport() },
                            onCustomizeReport = { viewModel.openCustomizeFromPreview() },
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        )
                    }

                    AppTab.DEFAULTS -> {
                        DefaultsSettingsScreen(
                            settings = settings,
                            onUpdateDefaultMargins = { viewModel.updateDefaultMargins(it) },
                            onSelectFolder = { viewModel.setSavedFolder(it) },
                            onResetFolder = { viewModel.resetSavedFolderToDefault() },
                            onUpdatePageSize = { viewModel.updatePdfPageSize(it) },
                            onUpdateSettings = { viewModel.updateGlobalSettings(it) },
                            onResetToDefaultCbc = { viewModel.resetToDefaultCbcTemplate() },
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        )
                    }
                }
            }
        }
    }

    if (isAiSheetOpen) {
        val enteredCount = remember(report.rows) {
            report.rows.count { !it.isSectionHeader && it.result.isNotBlank() }
        }
        AiInsightsBottomSheet(
            aiState = aiState,
            enteredCount = enteredCount,
            onRunAnalysis = { mode, customQuestion ->
                viewModel.runAiAnalysis(mode, customQuestion)
            },
            onDismiss = { viewModel.closeAiSheet() },
            onCopiedNotice = { msg -> viewModel.showNotice(msg) }
        )
    }

    if (showSaveTemplateDialog) {
        val testCount = report.rows.count { !it.isSectionHeader }
        SaveTemplateDialog(
            suggestedName = report.header.testTitle
                .replace("REPORT", "", ignoreCase = true)
                .trim()
                .ifBlank { "Custom Panel" },
            testCount = testCount,
            onDismiss = { showSaveTemplateDialog = false },
            onConfirmSave = { name ->
                viewModel.saveCurrentAsTemplate(name)
                showSaveTemplateDialog = false
            }
        )
    }

    if (showSavedTemplatesDialog) {
        SavedTemplatesDialog(
            templates = savedTemplates,
            onDismiss = { showSavedTemplatesDialog = false },
            onApplyTemplate = { viewModel.applySavedTemplate(it) },
            onDeleteTemplate = { viewModel.deleteSavedTemplate(it) }
        )
    }
}

@Composable
private fun EditorPaneWithMode(
    viewModel: LabReportViewModel,
    editorMode: EditorMode,
    guidedStep: GuidedStep,
    selectedTestKeys: Set<String>,
    activeCatalogDepartment: String,
    suggestedNextMemo: String,
    savedTemplates: List<com.example.model.SavedReportTemplate>,
    onRequestSaveTemplate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val report by viewModel.reportState.collectAsStateWithLifecycle()
    val lipidMode by viewModel.lipidProfileMode.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        when (editorMode) {
            EditorMode.GUIDED -> {
                GuidedEntryFlow(
                    report = report,
                    currentStep = guidedStep,
                    selectedTestKeys = selectedTestKeys,
                    activeDepartment = activeCatalogDepartment,
                    lipidMode = lipidMode,
                    suggestedMemo = suggestedNextMemo,
                    savedTemplates = savedTemplates,
                    onSelectStep = { viewModel.setGuidedStep(it) },
                    onUpdatePatient = { viewModel.updatePatient(it) },
                    onApplySuggestedMemo = { viewModel.applySuggestedMemo() },
                    onSetToday = { viewModel.setReportDateToday() },
                    onSelectDepartment = { viewModel.setActiveCatalogDepartment(it) },
                    onSelectLipidMode = { viewModel.setLipidProfileMode(it) },
                    onToggleTest = { viewModel.toggleTestSelection(it) },
                    onToggleQuickPanel = { viewModel.toggleQuickPanel(it) },
                    onClearSelectedTests = { viewModel.clearSelectedTests() },
                    onAddCustomTest = { n, u, r -> viewModel.addCustomTestInGuided(n, u, r) },
                    onRemoveRow = { viewModel.removeRow(it) },
                    onApplySavedTemplate = { viewModel.applySavedTemplate(it) },
                    onRequestSaveTemplate = onRequestSaveTemplate,
                    onUpdateRow = { id, transform -> viewModel.updateRow(id, transform) },
                    onFillNormal = { viewModel.fillAllNormalValues() },
                    onClearResults = { viewModel.clearAllResults() },
                    onSubmitToPreview = { viewModel.submitGuidedToPreview() },
                    modifier = Modifier.weight(1f)
                )
            }

            EditorMode.CUSTOMIZE -> {
                EditorScrollableBody(
                    viewModel = viewModel,
                    onBackToGuided = { viewModel.setEditorMode(EditorMode.GUIDED) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EditorScrollableBody(
    viewModel: LabReportViewModel,
    onBackToGuided: () -> Unit,
    modifier: Modifier = Modifier
) {
    val report by viewModel.reportState.collectAsStateWithLifecycle()
    val settings by viewModel.globalSettings.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBackToGuided) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(4.dp))
                    Text("Quick Guided Mode")
                }
            }
            PatientInfoCard(
                patient = report.patient,
                onUpdatePatient = { viewModel.updatePatient(it) },
                onSetToday = { viewModel.setReportDateToday() },
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }

        item {
            ReportHeaderAndColumnsCard(
                header = report.header,
                columns = report.columns,
                hasEnteredResults = viewModel.hasEnteredResults(),
                onUpdateHeader = { viewModel.updateHeader(it) },
                onUpdateColumns = { viewModel.updateColumns(it) },
                onApplyPanelPreset = { preset, replaceRows ->
                    viewModel.applyPanelPreset(preset, replaceRows)
                },
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }

        item {
            ReportMarginsCard(
                useGlobalMargins = report.useGlobalMargins,
                globalMargins = settings.defaultMargins,
                customMargins = report.customMargins,
                onSetUseGlobal = { viewModel.setUseGlobalMargins(it) },
                onUpdateCustomMargins = { viewModel.updateCustomMargins(it) },
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }

        item {
            TestActionsBar(
                rows = report.rows,
                onFillNormal = { viewModel.fillAllNormalValues() },
                onClearResults = { viewModel.clearAllResults() },
                onAddRow = { viewModel.addTestRow(isSectionHeader = false) },
                onAddSection = { viewModel.addTestRow(isSectionHeader = true) },
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }

        itemsIndexed(
            items = report.rows,
            key = { _, row -> row.id }
        ) { index, row ->
            TestRowCard(
                row = row,
                index = index,
                totalCount = report.rows.size,
                patientSex = report.patient.sex,
                columns = report.columns,
                onUpdateRow = { transform -> viewModel.updateRow(row.id, transform) },
                onMoveUp = { viewModel.moveRow(row.id, -1) },
                onMoveDown = { viewModel.moveRow(row.id, +1) },
                onDelete = { viewModel.removeRow(row.id) },
                modifier = Modifier.widthIn(max = 680.dp)
            )
        }

        item {
            Spacer(Modifier.height(84.dp))
        }
    }
}
