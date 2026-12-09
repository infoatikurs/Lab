package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CbcTemplates
import com.example.model.LabReportData
import com.example.model.LipidProfileMode
import com.example.model.PatientInfo
import com.example.model.QuickPanelChip
import com.example.model.SavedReportTemplate
import com.example.model.SelectableTestEntry
import com.example.model.TestCatalog
import com.example.model.TestRow
import com.example.ui.EditorMode
import com.example.ui.GuidedStep
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorModeSwitcherBar(
    editorMode: EditorMode,
    onSelectMode: (EditorMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            ) {
                SegmentedButton(
                    selected = editorMode == EditorMode.GUIDED,
                    onClick = { onSelectMode(EditorMode.GUIDED) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        SegmentedButtonDefaults.Icon(active = editorMode == EditorMode.GUIDED) {
                            Icon(
                                imageVector = Icons.Filled.Checklist,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    modifier = Modifier.testTag("mode_guided_button")
                ) {
                    Text("Quick Guided")
                }
                SegmentedButton(
                    selected = editorMode == EditorMode.CUSTOMIZE,
                    onClick = { onSelectMode(EditorMode.CUSTOMIZE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        SegmentedButtonDefaults.Icon(active = editorMode == EditorMode.CUSTOMIZE) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    modifier = Modifier.testTag("mode_customize_button")
                ) {
                    Text("Full Customize")
                }
            }
        }
    }
}

@Composable
fun GuidedEntryFlow(
    report: LabReportData,
    currentStep: GuidedStep,
    selectedTestKeys: Set<String>,
    activeDepartment: String,
    lipidMode: LipidProfileMode,
    suggestedMemo: String,
    savedTemplates: List<SavedReportTemplate>,
    onSelectStep: (GuidedStep) -> Unit,
    onUpdatePatient: ((PatientInfo) -> PatientInfo) -> Unit,
    onApplySuggestedMemo: () -> Unit,
    onSetToday: () -> Unit,
    onSelectDepartment: (String) -> Unit,
    onSelectLipidMode: (LipidProfileMode) -> Unit,
    onToggleTest: (String) -> Unit,
    onToggleQuickPanel: (QuickPanelChip) -> Unit,
    onClearSelectedTests: () -> Unit,
    onAddCustomTest: (String, String, String) -> Unit,
    onRemoveRow: (String) -> Unit,
    onApplySavedTemplate: (SavedReportTemplate) -> Unit,
    onRequestSaveTemplate: () -> Unit,
    onUpdateRow: (String, (TestRow) -> TestRow) -> Unit,
    onFillNormal: () -> Unit,
    onClearResults: () -> Unit,
    onSubmitToPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val customRows = remember(report.rows) {
        report.rows.filter { !it.isSectionHeader && it.id.startsWith("custom_") }
    }

    Column(modifier = modifier.fillMaxSize()) {
        GuidedStepperHeader(
            currentStep = currentStep,
            selectedCount = report.rows.count { !it.isSectionHeader },
            onSelectStep = onSelectStep
        )

        when (currentStep) {
            GuidedStep.PATIENT -> {
                GuidedPatientStep(
                    patient = report.patient,
                    suggestedMemo = suggestedMemo,
                    onUpdatePatient = onUpdatePatient,
                    onApplySuggestedMemo = onApplySuggestedMemo,
                    onSetToday = onSetToday,
                    onNextToTests = { onSelectStep(GuidedStep.TESTS) },
                    modifier = Modifier.weight(1f)
                )
            }

            GuidedStep.TESTS -> {
                GuidedTestSelectionStep(
                    patient = report.patient,
                    selectedTestKeys = selectedTestKeys,
                    customRows = customRows,
                    totalSelectedCount = report.rows.count { !it.isSectionHeader },
                    activeDepartment = activeDepartment,
                    lipidMode = lipidMode,
                    savedTemplates = savedTemplates,
                    onSelectDepartment = onSelectDepartment,
                    onSelectLipidMode = onSelectLipidMode,
                    onToggleTest = onToggleTest,
                    onToggleQuickPanel = onToggleQuickPanel,
                    onClearAll = onClearSelectedTests,
                    onAddCustomTest = onAddCustomTest,
                    onRemoveCustomTest = onRemoveRow,
                    onApplySavedTemplate = onApplySavedTemplate,
                    onRequestSaveTemplate = onRequestSaveTemplate,
                    onBackToPatient = { onSelectStep(GuidedStep.PATIENT) },
                    onNextToResults = { onSelectStep(GuidedStep.RESULTS) },
                    modifier = Modifier.weight(1f)
                )
            }

            GuidedStep.RESULTS -> {
                GuidedResultEntryStep(
                    report = report,
                    onUpdateRow = onUpdateRow,
                    onRemoveRow = onRemoveRow,
                    onAddCustomTest = onAddCustomTest,
                    onFillNormal = onFillNormal,
                    onClearResults = onClearResults,
                    onBackToTests = { onSelectStep(GuidedStep.TESTS) },
                    onSubmitToPreview = onSubmitToPreview,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun GuidedStepperHeader(
    currentStep: GuidedStep,
    selectedCount: Int,
    onSelectStep: (GuidedStep) -> Unit
) {
    val steps = listOf(
        Triple(GuidedStep.PATIENT, "1. Patient ID", true),
        Triple(GuidedStep.TESTS, "2. Tests ($selectedCount)", true),
        Triple(GuidedStep.RESULTS, "3. Results", selectedCount > 0)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        steps.forEach { (step, label, enabled) ->
            val selected = currentStep == step
            val completed = step.ordinal < currentStep.ordinal
            val bgColor by animateColorAsState(
                targetValue = when {
                    selected -> MaterialTheme.colorScheme.primary
                    completed -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
                label = "stepBg"
            )
            val contentColor = when {
                selected -> MaterialTheme.colorScheme.onPrimary
                completed -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bgColor,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clickable(enabled = enabled) { onSelectStep(step) }
                    .testTag("guided_step_${step.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (completed) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun GuidedPatientStep(
    patient: PatientInfo,
    suggestedMemo: String,
    onUpdatePatient: ((PatientInfo) -> PatientInfo) -> Unit,
    onApplySuggestedMemo: () -> Unit,
    onSetToday: () -> Unit,
    onNextToTests: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nameFocus = remember { FocusRequester() }
    val ageFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    var showDatePicker by remember { mutableStateOf(false) }
    var skipIdRequested by remember { mutableStateOf(false) }

    val showDetails = patient.memoNo.isNotBlank() ||
        patient.patientName.isNotBlank() ||
        skipIdRequested

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(top = 4.dp, bottom = 92.dp)
    ) {
        item {
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Step 1: Enter Patient ID",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Enter ID / Memo No. to fill Name, Age, Sex & Date",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = patient.memoNo,
                        onValueChange = { v -> onUpdatePatient { it.copy(memoNo = v) } },
                        label = { Text("Patient ID / Memo No.") },
                        placeholder = { Text("e.g. 5774 or $suggestedMemo") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(
                            onNext = {
                                skipIdRequested = true
                                runCatching { nameFocus.requestFocus() }
                            }
                        ),
                        trailingIcon = {
                            if (patient.memoNo.isNotEmpty()) {
                                IconButton(onClick = { onUpdatePatient { it.copy(memoNo = "") } }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear ID")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guided_patient_id_input")
                    )

                    if (patient.memoNo.isBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SuggestionChip(
                                onClick = {
                                    onApplySuggestedMemo()
                                },
                                label = { Text("Use Auto ID: $suggestedMemo") },
                                modifier = Modifier.testTag("use_suggested_id_chip")
                            )
                            if (!skipIdRequested) {
                                TextButton(onClick = { skipIdRequested = true }) {
                                    Text("Enter details first")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            AnimatedVisibility(
                visible = showDetails,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Patient Details",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OutlinedTextField(
                            value = patient.patientName,
                            onValueChange = { v -> onUpdatePatient { it.copy(patientName = v) } },
                            label = { Text("Patient Name") },
                            placeholder = { Text("Full Name") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(
                                onNext = { runCatching { ageFocus.requestFocus() } }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(nameFocus)
                                .testTag("guided_name_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = patient.age,
                                onValueChange = { v -> onUpdatePatient { it.copy(age = v) } },
                                label = { Text("Age") },
                                placeholder = { Text("e.g. 31 Years") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = { focusManager.clearFocus() }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(ageFocus)
                                    .testTag("guided_age_input")
                            )
                            OutlinedTextField(
                                value = patient.phone,
                                onValueChange = { v -> onUpdatePatient { it.copy(phone = v) } },
                                label = { Text("Phone (Optional)") },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone,
                                    imeAction = ImeAction.Done
                                ),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("guided_phone_input")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Sex",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CbcTemplates.SEX_OPTIONS.forEach { option ->
                                    FilterChip(
                                        selected = patient.sex.equals(option, ignoreCase = true),
                                        onClick = { onUpdatePatient { it.copy(sex = option) } },
                                        label = { Text(option) },
                                        modifier = Modifier.testTag("guided_sex_${option.lowercase()}")
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = patient.referredBy,
                            onValueChange = { v -> onUpdatePatient { it.copy(referredBy = v) } },
                            label = { Text("Referred By (Dr.)") },
                            placeholder = { Text("Dr. Name / Self") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guided_referred_by_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = patient.reportDate,
                                onValueChange = { v -> onUpdatePatient { it.copy(reportDate = v) } },
                                label = { Text("Date") },
                                singleLine = true,
                                trailingIcon = {
                                    IconButton(onClick = { showDatePicker = true }) {
                                        Icon(
                                            imageVector = Icons.Filled.CalendarToday,
                                            contentDescription = "Pick report date"
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("guided_date_input")
                            )
                            TextButton(onClick = onSetToday) {
                                Text("Today")
                            }
                        }

                        OutlinedTextField(
                            value = patient.labId,
                            onValueChange = { v -> onUpdatePatient { it.copy(labId = v) } },
                            label = { Text("Lab ID") },
                            placeholder = { Text("e.g. L-204") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guided_lab_id_input")
                        )
                    }
                }
            }
        }

        item {
            Button(
                onClick = onNextToTests,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .heightIn(min = 52.dp)
                    .testTag("guided_next_to_tests_button")
            ) {
                Text(
                    text = "Next: Select Tests",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val formatted = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
                                .format(Date(millis))
                            onUpdatePatient { it.copy(reportDate = formatted) }
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Set Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuidedTestSelectionStep(
    patient: PatientInfo,
    selectedTestKeys: Set<String>,
    customRows: List<TestRow>,
    totalSelectedCount: Int,
    activeDepartment: String,
    lipidMode: LipidProfileMode,
    savedTemplates: List<SavedReportTemplate>,
    onSelectDepartment: (String) -> Unit,
    onSelectLipidMode: (LipidProfileMode) -> Unit,
    onToggleTest: (String) -> Unit,
    onToggleQuickPanel: (QuickPanelChip) -> Unit,
    onClearAll: () -> Unit,
    onAddCustomTest: (String, String, String) -> Unit,
    onRemoveCustomTest: (String) -> Unit,
    onApplySavedTemplate: (SavedReportTemplate) -> Unit,
    onRequestSaveTemplate: () -> Unit,
    onBackToPatient: () -> Unit,
    onNextToResults: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showCustomDialog by remember { mutableStateOf(false) }

    val activeCatalog = remember(activeDepartment) {
        TestCatalog.ALL_DEPARTMENTS.firstOrNull {
            it.department.equals(activeDepartment, ignoreCase = true)
        } ?: TestCatalog.ALL_DEPARTMENTS.first()
    }

    val filteredEntries = remember(searchQuery, activeCatalog) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            activeCatalog.entries
        } else {
            TestCatalog.ALL_DEPARTMENTS.flatMap { it.entries }.filter {
                it.templateRow.name.contains(q, ignoreCase = true) ||
                    it.sectionName.contains(q, ignoreCase = true) ||
                    it.department.contains(q, ignoreCase = true)
            }
        }
    }

    val groupedEntries = remember(filteredEntries, searchQuery) {
        if (searchQuery.isNotBlank()) {
            filteredEntries.groupBy { "${it.department} — ${it.sectionName}" }
        } else {
            filteredEntries.groupBy { it.sectionName }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tap the tests ordered for this patient",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "ID: ${patient.memoNo.ifBlank { "-" }} • ${patient.patientName.ifBlank { "Patient" }} (${patient.sex})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        TextButton(onClick = { showCustomDialog = true }) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Custom")
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search any test (e.g. Hemoglobin, RBS, TSH, Creatinine)") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .testTag("guided_test_search_input")
                )
            }

            if (customRows.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Custom Tests Added (Tap × to remove)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            customRows.forEach { custom ->
                                InputChip(
                                    selected = true,
                                    onClick = { onRemoveCustomTest(custom.id) },
                                    label = { Text(custom.name) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove ${custom.name}",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("remove_custom_chip_${custom.id}")
                                )
                            }
                        }
                    }
                }
            }

            if (searchQuery.isBlank()) {
                if (savedTemplates.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Saved Templates",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                savedTemplates.forEach { template ->
                                    val count = template.rows.count { !it.isSectionHeader }
                                    AssistChip(
                                        onClick = { onApplySavedTemplate(template) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Bookmark,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        label = { Text("${template.name} ($count)") },
                                        modifier = Modifier.testTag("guided_saved_template_${template.id}")
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TestCatalog.ALL_DEPARTMENTS.forEach { deptCat ->
                            val countInDept = deptCat.entries.count { it.key in selectedTestKeys }
                            val isSelectedDept = deptCat.department.equals(activeCatalog.department, ignoreCase = true)
                            FilterChip(
                                selected = isSelectedDept,
                                onClick = { onSelectDepartment(deptCat.department) },
                                label = {
                                    val badge = if (countInDept > 0) " ($countInDept)" else ""
                                    Text("${shortDepartmentLabel(deptCat.department)}$badge")
                                },
                                modifier = Modifier.testTag("catalog_dept_${deptCat.department.lowercase()}")
                            )
                        }
                    }
                }

                if (activeCatalog.quickPanels.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "One-Tap Full Panels (${shortDepartmentLabel(activeCatalog.department)})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                activeCatalog.quickPanels.forEach { panel ->
                                    val panelSelected = panel.memberKeys.isNotEmpty() &&
                                        panel.memberKeys.all { it in selectedTestKeys } &&
                                        (panel.preferredLipidMode == null || panel.preferredLipidMode == lipidMode)
                                    FilterChip(
                                        selected = panelSelected,
                                        onClick = { onToggleQuickPanel(panel) },
                                        leadingIcon = if (panelSelected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        label = { Text(panel.label) },
                                        modifier = Modifier.testTag("quick_panel_${panel.preset.id}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            groupedEntries.forEach { (sectionTitle, entries) ->
                item(key = "header_$sectionTitle") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sectionTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (sectionTitle.endsWith("Lipid Profile")) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LipidProfileMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = lipidMode == mode,
                                        onClick = { onSelectLipidMode(mode) },
                                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                        val allInSectionSelected = entries.all { it.key in selectedTestKeys }
                        TextButton(
                            onClick = {
                                entries.forEach { entry ->
                                    val isChecked = entry.key in selectedTestKeys
                                    if (allInSectionSelected && isChecked) {
                                        onToggleTest(entry.key)
                                    } else if (!allInSectionSelected && !isChecked) {
                                        onToggleTest(entry.key)
                                    }
                                }
                            }
                        ) {
                            Text(if (allInSectionSelected) "Unselect All" else "Select All")
                        }
                    }
                }

                item(key = "grid_$sectionTitle") {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        entries.forEach { entry ->
                            SelectableTestTile(
                                entry = entry,
                                selected = entry.key in selectedTestKeys,
                                onToggle = { onToggleTest(entry.key) }
                            )
                        }
                    }
                }
            }
        }

        // Bottom Selection Action Bar
        Surface(
            tonalElevation = 3.dp,
            shadowElevation = 4.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onBackToPatient,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("ID")
                }

                if (totalSelectedCount > 0) {
                    IconButton(
                        onClick = onRequestSaveTemplate,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("guided_save_template_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = "Save selection as template",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    TextButton(onClick = onClearAll) {
                        Text("Clear")
                    }
                }

                Button(
                    onClick = onNextToResults,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("guided_next_to_results_button")
                ) {
                    Text(
                        text = if (totalSelectedCount > 0) {
                            "Enter Results ($totalSelectedCount)"
                        } else {
                            "Tap Tests Above"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showCustomDialog) {
        AddCustomTestDialog(
            onDismiss = { showCustomDialog = false },
            onAdd = { name, unit, range ->
                onAddCustomTest(name, unit, range)
                showCustomDialog = false
            }
        )
    }
}

@Composable
private fun SelectableTestTile(
    entry: SelectableTestEntry,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        label = "tileBg"
    )
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onToggle)
            .testTag("select_test_tile_${entry.key}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.Add,
                contentDescription = if (selected) "Selected" else "Tap to select",
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = entry.templateRow.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
                if (entry.templateRow.unit.isNotBlank()) {
                    Text(
                        text = entry.templateRow.unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun AddCustomTestDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("mg/dl") }
    var range by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Test") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Test Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = range,
                    onValueChange = { range = it },
                    label = { Text("Reference Range") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, unit, range) },
                enabled = name.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun shortDepartmentLabel(dept: String): String = when {
    dept.contains("HAEMATOLOGY", ignoreCase = true) -> "Haematology"
    dept.contains("BIOCHEM", ignoreCase = true) -> "Biochemistry"
    dept.contains("SEROLOGY", ignoreCase = true) -> "Serology"
    dept.contains("URINE", ignoreCase = true) -> "Urine R/E"
    dept.contains("STOOL", ignoreCase = true) -> "Stool R/E"
    dept.contains("MICROBIOLOGY", ignoreCase = true) -> "Microbiology"
    else -> dept
}
