package com.example.ui.components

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LabReportData
import com.example.model.ResultStatus
import com.example.model.TestRow
import com.example.model.evaluateResultStatus
import com.example.ui.theme.AbnormalCrimson
import com.example.ui.theme.AbnormalCrimsonBg
import com.example.ui.theme.NormalEmerald
import com.example.ui.theme.NormalEmeraldBg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuidedResultEntryStep(
    report: LabReportData,
    onUpdateRow: (String, (TestRow) -> TestRow) -> Unit,
    onRemoveRow: (String) -> Unit,
    onAddCustomTest: (String, String, String) -> Unit,
    onFillNormal: () -> Unit,
    onClearResults: () -> Unit,
    onBackToTests: () -> Unit,
    onSubmitToPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val testRows = remember(report.rows) { report.rows.filter { !it.isSectionHeader } }
    val sectionForRowId = remember(report.rows) {
        val map = mutableMapOf<String, String>()
        var currentSec = ""
        report.rows.forEach { r ->
            if (r.isSectionHeader) currentSec = r.name
            else if (currentSec.isNotBlank() && r.indentLevel > 0) map[r.id] = currentSec
        }
        map
    }

    var activeIndex by remember { mutableIntStateOf(0) }
    var isListView by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var editingMetaRowId by remember { mutableStateOf<String?>(null) }

    if (testRows.isNotEmpty() && activeIndex >= testRows.size) {
        activeIndex = testRows.lastIndex
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (testRows.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "No tests selected",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onBackToTests) {
                            Text("Pick Tests")
                        }
                        Button(onClick = { showCustomDialog = true }) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Custom")
                        }
                    }
                }
            }
        } else if (!isListView) {
            val safeIdx = activeIndex.coerceIn(0, testRows.lastIndex)
            val currentRow = testRows[safeIdx]
            val currentSection = sectionForRowId[currentRow.id].orEmpty()
            val focusRequester = remember { FocusRequester() }

            LaunchedEffect(currentRow.id) {
                runCatching { focusRequester.requestFocus() }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Minimal progress header with Add / View toggle
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Test ${safeIdx + 1} of ${testRows.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("guided_step_counter")
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                TextButton(
                                    onClick = { showAddMenu = true },
                                    modifier = Modifier.testTag("guided_results_add_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("Add")
                                }
                                DropdownMenu(
                                    expanded = showAddMenu,
                                    onDismissRequest = { showAddMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Pick from Test Catalog") },
                                        onClick = {
                                            showAddMenu = false
                                            onBackToTests()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Add Custom Test") },
                                        onClick = {
                                            showAddMenu = false
                                            showCustomDialog = true
                                        }
                                    )
                                }
                            }
                            IconButton(
                                onClick = { isListView = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("toggle_list_view_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ViewStream,
                                    contentDescription = "Switch to list view",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (safeIdx + 1).toFloat() / testRows.size.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                    )
                }

                // Single Focused Test Card
                val status = remember(currentRow.result, currentRow.referenceRange, report.patient.sex) {
                    evaluateResultStatus(currentRow.result, currentRow.referenceRange, report.patient.sex)
                }

                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                if (currentSection.isNotBlank()) {
                                    Text(
                                        text = currentSection,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = currentRow.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (status == ResultStatus.HIGH || status == ResultStatus.LOW) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = AbnormalCrimsonBg) {
                                        Text(
                                            text = if (status == ResultStatus.HIGH) "HIGH" else "LOW",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AbnormalCrimson,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                } else if (status == ResultStatus.NORMAL) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = NormalEmeraldBg) {
                                        Text(
                                            text = "NORMAL",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NormalEmerald,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onRemoveRow(currentRow.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("guided_remove_current_test_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove this test",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = currentRow.result,
                            onValueChange = { v ->
                                onUpdateRow(currentRow.id) { it.copy(result = v) }
                            },
                            label = { Text("Enter Result") },
                            placeholder = {
                                if (currentRow.normalValue.isNotBlank()) {
                                    Text("Normal: ${currentRow.normalValue}")
                                }
                            },
                            suffix = if (currentRow.unit.isNotBlank()) {
                                { Text(currentRow.unit, style = MaterialTheme.typography.bodyMedium) }
                            } else null,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium,
                            keyboardOptions = KeyboardOptions(
                                imeAction = if (safeIdx < testRows.lastIndex) ImeAction.Next else ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = {
                                    if (safeIdx < testRows.lastIndex) activeIndex = safeIdx + 1
                                },
                                onDone = { onSubmitToPreview() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .testTag("guided_result_input_${currentRow.id}")
                        )

                        if (currentRow.resultOptions.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                currentRow.resultOptions.forEach { option ->
                                    FilterChip(
                                        selected = currentRow.result.equals(option, ignoreCase = true),
                                        onClick = {
                                            onUpdateRow(currentRow.id) { it.copy(result = option) }
                                        },
                                        label = { Text(option) },
                                        modifier = Modifier.testTag("result_option_${option.lowercase()}")
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = buildString {
                                    append("Unit: ${currentRow.unit.ifBlank { "-" }}")
                                    append("  •  Ref: ${currentRow.referenceRange.ifBlank { "-" }}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { editingMetaRowId = currentRow.id },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("guided_edit_unit_ref_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit Unit / Ref")
                                }
                                if (currentRow.normalValue.isNotBlank()) {
                                    TextButton(
                                        onClick = {
                                            onUpdateRow(currentRow.id) { it.copy(result = currentRow.normalValue) }
                                        },
                                        modifier = Modifier.testTag("guided_single_normal_button")
                                    ) {
                                        Text("Use Normal (${currentRow.normalValue})")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Clean Next / Previous Action Bar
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            if (safeIdx > 0) activeIndex = safeIdx - 1 else onBackToTests()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("guided_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (safeIdx > 0) "Prev" else "Tests")
                    }

                    if (safeIdx < testRows.lastIndex) {
                        Button(
                            onClick = { activeIndex = safeIdx + 1 },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("guided_next_item_button")
                        ) {
                            Text(
                                text = "Next (${safeIdx + 2}/${testRows.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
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
                    } else {
                        Button(
                            onClick = onSubmitToPreview,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("guided_submit_preview_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Submit & Preview",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        } else {
            // Optional All-List View for quick overview or bulk Fill Normal
            val lastTestRowId = testRows.lastOrNull()?.id
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(top = 6.dp, bottom = 16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = onFillNormal,
                                modifier = Modifier.testTag("guided_fill_normal_button")
                            ) {
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Fill Normal")
                            }
                            TextButton(onClick = onClearResults) {
                                Text("Clear")
                            }
                        }
                        TextButton(
                            onClick = { isListView = false },
                            modifier = Modifier.testTag("toggle_single_view_button")
                        ) {
                            Icon(Icons.Filled.ViewAgenda, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("1-by-1")
                        }
                    }
                }

                itemsIndexed(
                    items = report.rows,
                    key = { _, row -> row.id }
                ) { _, row ->
                    if (row.isSectionHeader) {
                        Text(
                            text = row.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                                .padding(top = 4.dp, start = 4.dp)
                        )
                    } else {
                        GuidedListResultCard(
                            row = row,
                            patientSex = report.patient.sex,
                            isLast = row.id == lastTestRowId,
                            onUpdateRow = { transform -> onUpdateRow(row.id, transform) },
                            onEditUnitRef = { editingMetaRowId = row.id },
                            onRemoveRow = { onRemoveRow(row.id) },
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                    }
                }
            }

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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onBackToTests,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tests")
                    }
                    Button(
                        onClick = onSubmitToPreview,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("guided_submit_preview_button")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Submit & Preview")
                    }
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

    val rowBeingEdited = editingMetaRowId?.let { id -> testRows.firstOrNull { it.id == id } }
    if (rowBeingEdited != null) {
        EditUnitAndRangeDialog(
            row = rowBeingEdited,
            onDismiss = { editingMetaRowId = null },
            onSave = { newUnit, newRange ->
                onUpdateRow(rowBeingEdited.id) {
                    it.copy(unit = newUnit.trim(), referenceRange = newRange.trim())
                }
                editingMetaRowId = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditUnitAndRangeDialog(
    row: TestRow,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var unit by remember(row.id) { mutableStateOf(row.unit) }
    var range by remember(row.id) { mutableStateOf(row.referenceRange) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(row.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_unit_input")
                )
                val unitPresets = remember(row.unitOptions) {
                    row.unitOptions.filter { it.isNotBlank() }
                }
                if (unitPresets.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        unitPresets.forEach { preset ->
                            FilterChip(
                                selected = unit == preset,
                                onClick = { unit = preset },
                                label = { Text(preset) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = range,
                    onValueChange = { range = it },
                    label = { Text("Reference Range") },
                    minLines = 1,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_range_input")
                )
                val rangePresets = remember(row.rangeOptions) {
                    row.rangeOptions.filter { it.isNotBlank() }
                }
                if (rangePresets.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        rangePresets.forEach { preset ->
                            FilterChip(
                                selected = range == preset,
                                onClick = { range = preset },
                                label = { Text(preset, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(unit, range) },
                modifier = Modifier.testTag("save_unit_ref_button")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuidedListResultCard(
    row: TestRow,
    patientSex: String,
    isLast: Boolean,
    onUpdateRow: ((TestRow) -> TestRow) -> Unit,
    onEditUnitRef: () -> Unit,
    onRemoveRow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val status = remember(row.result, row.referenceRange, patientSex) {
        evaluateResultStatus(row.result, row.referenceRange, patientSex)
    }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = row.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (status == ResultStatus.HIGH || status == ResultStatus.LOW) {
                    Surface(shape = RoundedCornerShape(6.dp), color = AbnormalCrimsonBg) {
                        Text(
                            text = if (status == ResultStatus.HIGH) "HIGH" else "LOW",
                            style = MaterialTheme.typography.labelSmall,
                            color = AbnormalCrimson,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onRemoveRow,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Remove test",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            OutlinedTextField(
                value = row.result,
                onValueChange = { v -> onUpdateRow { it.copy(result = v) } },
                label = { Text("Result") },
                suffix = if (row.unit.isNotBlank()) {
                    { Text(row.unit, style = MaterialTheme.typography.bodySmall) }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = if (isLast) ImeAction.Done else ImeAction.Next),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guided_result_input_${row.id}")
            )

            if (row.resultOptions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    row.resultOptions.forEach { option ->
                        FilterChip(
                            selected = row.result.equals(option, ignoreCase = true),
                            onClick = { onUpdateRow { it.copy(result = option) } },
                            label = { Text(option) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Unit: ${row.unit.ifBlank { "-" }} • Ref: ${row.referenceRange.ifBlank { "-" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onEditUnitRef,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
