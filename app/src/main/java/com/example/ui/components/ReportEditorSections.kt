package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Margin
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.CbcTemplates
import com.example.model.PageMargins
import com.example.model.PatientInfo
import com.example.model.ReportHeaderConfig
import com.example.model.ReportPanelPreset
import com.example.model.TableColumnConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PatientInfoCard(
    patient: PatientInfo,
    onUpdatePatient: ((PatientInfo) -> PatientInfo) -> Unit,
    onSetToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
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
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Patient & Memo Information",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = patient.patientName,
                    onValueChange = { v -> onUpdatePatient { it.copy(patientName = v) } },
                    label = { Text("Patient Name") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("patient_name_input")
                )
                OutlinedTextField(
                    value = patient.memoNo,
                    onValueChange = { v -> onUpdatePatient { it.copy(memoNo = v) } },
                    label = { Text("Memo No.") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("memo_no_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = patient.age,
                    onValueChange = { v -> onUpdatePatient { it.copy(age = v) } },
                    label = { Text("Age") },
                    placeholder = { Text("e.g. 28 Yrs") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("age_input")
                )
                OutlinedTextField(
                    value = patient.phone,
                    onValueChange = { v -> onUpdatePatient { it.copy(phone = v) } },
                    label = { Text("Phone") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("phone_input")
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
                            modifier = Modifier.testTag("sex_chip_${option.lowercase()}")
                        )
                    }
                }
            }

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
                        .testTag("report_date_input")
                )
                TextButton(
                    onClick = onSetToday,
                    modifier = Modifier.testTag("today_date_button")
                ) {
                    Text("Today")
                }
            }

            OutlinedTextField(
                value = patient.labId,
                onValueChange = { v -> onUpdatePatient { it.copy(labId = v) } },
                label = { Text("Lab ID") },
                placeholder = { Text("e.g. L-204") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lab_id_input")
            )

            OutlinedTextField(
                value = patient.referredBy,
                onValueChange = { v -> onUpdatePatient { it.copy(referredBy = v) } },
                label = { Text("Referred By") },
                placeholder = { Text("Dr. Name / Self") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("referred_by_input")
            )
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
fun ReportHeaderAndColumnsCard(
    header: ReportHeaderConfig,
    columns: TableColumnConfig,
    hasEnteredResults: Boolean,
    onUpdateHeader: ((ReportHeaderConfig) -> ReportHeaderConfig) -> Unit,
    onUpdateColumns: ((TableColumnConfig) -> TableColumnConfig) -> Unit,
    onApplyPanelPreset: (ReportPanelPreset, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var deptMenuExpanded by remember { mutableStateOf(false) }
    var titleMenuExpanded by remember { mutableStateOf(false) }
    var pendingPresetSwitch by remember { mutableStateOf<ReportPanelPreset?>(null) }

    val departmentPresets = remember(header.department) {
        CbcTemplates.presetsForDepartment(header.department)
    }

    val requestPresetSwitch: (ReportPanelPreset) -> Unit = { preset ->
        if (hasEnteredResults) {
            pendingPresetSwitch = preset
        } else {
            onApplyPanelPreset(preset, true)
        }
    }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp)
                    .testTag("toggle_header_columns_section"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Badge,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Department, Title & Table Columns",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${header.department} • ${header.testTitle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand"
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Quick Department & Panel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CbcTemplates.COMMON_DEPARTMENTS.forEach { dept ->
                            FilterChip(
                                selected = header.department.equals(dept, ignoreCase = true),
                                onClick = {
                                    val defaultPreset = CbcTemplates.defaultPresetForDepartment(dept)
                                    if (defaultPreset != null) {
                                        requestPresetSwitch(defaultPreset)
                                    } else {
                                        onUpdateHeader { it.copy(department = dept) }
                                    }
                                },
                                label = { Text(dept, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }

                    Box {
                        OutlinedTextField(
                            value = header.department,
                            onValueChange = { v -> onUpdateHeader { it.copy(department = v) } },
                            label = { Text("Department") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { deptMenuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDropDown,
                                        contentDescription = "Choose department preset"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("department_input")
                        )
                        DropdownMenu(
                            expanded = deptMenuExpanded,
                            onDismissRequest = { deptMenuExpanded = false }
                        ) {
                            CbcTemplates.COMMON_DEPARTMENTS.forEach { dept ->
                                DropdownMenuItem(
                                    text = { Text(dept) },
                                    onClick = {
                                        deptMenuExpanded = false
                                        val defaultPreset = CbcTemplates.defaultPresetForDepartment(dept)
                                        if (defaultPreset != null) {
                                            requestPresetSwitch(defaultPreset)
                                        } else {
                                            onUpdateHeader { it.copy(department = dept) }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        OutlinedTextField(
                            value = header.testTitle,
                            onValueChange = { v -> onUpdateHeader { it.copy(testTitle = v) } },
                            label = { Text("Test Title (${header.department})") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { titleMenuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDropDown,
                                        contentDescription = "Choose test panel for department"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("test_title_input")
                        )
                        DropdownMenu(
                            expanded = titleMenuExpanded,
                            onDismissRequest = { titleMenuExpanded = false }
                        ) {
                            departmentPresets.forEach { preset ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(preset.testTitle)
                                            Text(
                                                text = preset.department,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        titleMenuExpanded = false
                                        requestPresetSwitch(preset)
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Top Banner Above Patient Info",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(
                            checked = header.showTopBanner,
                            onCheckedChange = { checked ->
                                onUpdateHeader { it.copy(showTopBanner = checked) }
                            },
                            modifier = Modifier.testTag("show_top_banner_switch")
                        )
                    }

                    if (header.showTopBanner) {
                        OutlinedTextField(
                            value = header.topBannerTitle,
                            onValueChange = { v -> onUpdateHeader { it.copy(topBannerTitle = v) } },
                            label = { Text("Top Banner Title") },
                            placeholder = { Text("BLOOD EXAMINATION REPORT") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("top_banner_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Show Sub-Title on Report",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(
                            checked = header.showSubTitle,
                            onCheckedChange = { checked ->
                                onUpdateHeader { it.copy(showSubTitle = checked) }
                            },
                            modifier = Modifier.testTag("show_subtitle_switch")
                        )
                    }

                    if (header.showSubTitle) {
                        OutlinedTextField(
                            value = header.subTitle,
                            onValueChange = { v -> onUpdateHeader { it.copy(subTitle = v) } },
                            label = { Text("Sub-Title / Method") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("subtitle_input")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TableChart,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Table Columns",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = columns.testNameLabel,
                            onValueChange = { v -> onUpdateColumns { it.copy(testNameLabel = v) } },
                            label = { Text("Col 1") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = columns.resultLabel,
                            onValueChange = { v -> onUpdateColumns { it.copy(resultLabel = v) } },
                            label = { Text("Col 2") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = columns.unitLabel,
                            onValueChange = { v -> onUpdateColumns { it.copy(unitLabel = v) } },
                            label = { Text("Col 3 (Unit)") },
                            enabled = columns.showUnit,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = columns.rangeLabel,
                            onValueChange = { v -> onUpdateColumns { it.copy(rangeLabel = v) } },
                            label = { Text("Col 4 (Range)") },
                            enabled = columns.showRange,
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ColumnToggleItem(
                            label = "Show Unit",
                            checked = columns.showUnit,
                            onCheckedChange = { c -> onUpdateColumns { it.copy(showUnit = c) } }
                        )
                        ColumnToggleItem(
                            label = "Show Range",
                            checked = columns.showRange,
                            onCheckedChange = { c -> onUpdateColumns { it.copy(showRange = c) } }
                        )
                        ColumnToggleItem(
                            label = "Show Flag",
                            checked = columns.showFlag,
                            onCheckedChange = { c -> onUpdateColumns { it.copy(showFlag = c) } }
                        )
                    }

                    if (columns.showFlag) {
                        OutlinedTextField(
                            value = columns.flagLabel,
                            onValueChange = { v -> onUpdateColumns { it.copy(flagLabel = v) } },
                            label = { Text("Col 5 (Flag Header)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    val presetToConfirm = pendingPresetSwitch
    if (presetToConfirm != null) {
        AlertDialog(
            onDismissRequest = { pendingPresetSwitch = null },
            title = { Text("Switch Test Template?") },
            text = {
                Text(
                    "Load ${presetToConfirm.department} — ${presetToConfirm.testTitle} test rows? Your currently entered test results will be replaced."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onApplyPanelPreset(presetToConfirm, true)
                        pendingPresetSwitch = null
                    }
                ) {
                    Text("Load Template")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = {
                            onApplyPanelPreset(presetToConfirm, false)
                            pendingPresetSwitch = null
                        }
                    ) {
                        Text("Title Only")
                    }
                    TextButton(onClick = { pendingPresetSwitch = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }
}

@Composable
private fun ColumnToggleItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun ReportMarginsCard(
    useGlobalMargins: Boolean,
    globalMargins: PageMargins,
    customMargins: PageMargins,
    onSetUseGlobal: (Boolean) -> Unit,
    onUpdateCustomMargins: ((PageMargins) -> PageMargins) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val active = if (useGlobalMargins) globalMargins else customMargins

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp)
                    .testTag("toggle_margins_section"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Margin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Header & Footer Margins",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${if (useGlobalMargins) "Global" else "Custom"} • Top ${active.headerTopMm.roundToInt()}mm • Bottom ${active.footerBottomMm.roundToInt()}mm",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand"
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Use Global Default Margins",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Turn off to override margins just for this report",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = useGlobalMargins,
                            onCheckedChange = onSetUseGlobal,
                            modifier = Modifier.testTag("use_global_margins_switch")
                        )
                    }

                    if (!useGlobalMargins) {
                        MarginSliderControl(
                            label = "Header Top Space",
                            valueMm = customMargins.headerTopMm,
                            range = 5f..95f,
                            onValueChange = { v ->
                                onUpdateCustomMargins { it.copy(headerTopMm = v) }
                            }
                        )
                        MarginSliderControl(
                            label = "Footer Bottom Space",
                            valueMm = customMargins.footerBottomMm,
                            range = 5f..80f,
                            onValueChange = { v ->
                                onUpdateCustomMargins { it.copy(footerBottomMm = v) }
                            }
                        )
                        MarginSliderControl(
                            label = "Left Margin",
                            valueMm = customMargins.leftMm,
                            range = 5f..40f,
                            onValueChange = { v ->
                                onUpdateCustomMargins { it.copy(leftMm = v) }
                            }
                        )
                        MarginSliderControl(
                            label = "Right Margin",
                            valueMm = customMargins.rightMm,
                            range = 5f..40f,
                            onValueChange = { v ->
                                onUpdateCustomMargins { it.copy(rightMm = v) }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MarginSliderControl(
    label: String,
    valueMm: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${valueMm.roundToInt()} mm",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = valueMm.coerceIn(range.start, range.endInclusive),
            onValueChange = { onValueChange(it.roundToInt().toFloat()) },
            valueRange = range,
            modifier = Modifier.height(34.dp)
        )
    }
}
