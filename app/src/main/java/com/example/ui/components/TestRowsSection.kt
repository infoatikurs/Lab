package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CbcTemplates
import com.example.model.ResultStatus
import com.example.model.TableColumnConfig
import com.example.model.TestRow
import com.example.model.evaluateResultStatus
import com.example.pdf.LabReportPdfGenerator
import com.example.ui.theme.AbnormalCrimson
import com.example.ui.theme.AbnormalCrimsonBg
import com.example.ui.theme.NormalEmerald
import com.example.ui.theme.NormalEmeraldBg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TestActionsBar(
    rows: List<TestRow>,
    onFillNormal: () -> Unit,
    onClearResults: () -> Unit,
    onAddRow: () -> Unit,
    onAddSection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val printableCount = remember(rows) {
        LabReportPdfGenerator.filterPrintableRows(rows).count { !it.isSectionHeader }
    }
    val totalTestCount = remember(rows) { rows.count { !it.isSectionHeader } }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Test Parameters",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "$printableCount / $totalTestCount will print",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "Blank results are skipped in PDF unless \"Print blank\" is ticked.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onFillNormal,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    ),
                    modifier = Modifier.testTag("fill_normal_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Fill Normal")
                }

                OutlinedButton(
                    onClick = onClearResults,
                    modifier = Modifier.testTag("clear_results_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ClearAll,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Clear")
                }

                OutlinedButton(
                    onClick = onAddRow,
                    modifier = Modifier.testTag("add_test_row_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Add Row")
                }

                TextButton(
                    onClick = onAddSection,
                    modifier = Modifier.testTag("add_section_button")
                ) {
                    Text("+ Section")
                }
            }
        }
    }
}

@Composable
fun TestRowCard(
    row: TestRow,
    index: Int,
    totalCount: Int,
    patientSex: String,
    columns: TableColumnConfig,
    onUpdateRow: ((TestRow) -> TestRow) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (row.isSectionHeader) {
        SectionHeaderRowCard(
            row = row,
            index = index,
            totalCount = totalCount,
            onUpdateRow = onUpdateRow,
            onMoveUp = onMoveUp,
            onMoveDown = onMoveDown,
            onDelete = onDelete,
            modifier = modifier
        )
        return
    }

    var showCustomize by remember { mutableStateOf(false) }
    var resultDropdownExpanded by remember { mutableStateOf(false) }
    var unitDropdownExpanded by remember { mutableStateOf(false) }
    var rangeDropdownExpanded by remember { mutableStateOf(false) }

    val status = remember(row.result, row.referenceRange, patientSex) {
        evaluateResultStatus(row.result, row.referenceRange, patientSex)
    }
    val willPrint = row.result.isNotBlank() || row.printWhenBlank

    val combinedUnits = remember(row.unitOptions) {
        (row.unitOptions + CbcTemplates.COMMON_UNITS).distinct()
    }

    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("test_row_card_${row.id}"),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (willPrint) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            }
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = if (willPrint) 1.5.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top bar: Parameter name + Print status badge + customize/delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = row.name.ifBlank { "Unnamed Test" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (status == ResultStatus.HIGH || status == ResultStatus.LOW) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AbnormalCrimsonBg
                        ) {
                            Text(
                                text = if (status == ResultStatus.HIGH) "HIGH" else "LOW",
                                style = MaterialTheme.typography.labelSmall,
                                color = AbnormalCrimson,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (status == ResultStatus.NORMAL) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NormalEmeraldBg
                        ) {
                            Text(
                                text = "NORMAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = NormalEmerald,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showCustomize = !showCustomize },
                        modifier = Modifier.testTag("customize_row_${row.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Customize test name and normal value",
                            tint = if (showCustomize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_row_${row.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete row",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Primary entry line: Result + Unit dropdown + Print blank checkbox
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1.1f)) {
                    OutlinedTextField(
                        value = row.result,
                        onValueChange = { v -> onUpdateRow { it.copy(result = v) } },
                        label = { Text(columns.resultLabel) },
                        placeholder = {
                            if (row.normalValue.isNotBlank()) Text(row.normalValue)
                        },
                        singleLine = true,
                        trailingIcon = if (row.resultOptions.isNotEmpty()) {
                            {
                                IconButton(onClick = { resultDropdownExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDropDown,
                                        contentDescription = "Select result"
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("result_input_${row.id}")
                    )
                    if (row.resultOptions.isNotEmpty()) {
                        DropdownMenu(
                            expanded = resultDropdownExpanded,
                            onDismissRequest = { resultDropdownExpanded = false }
                        ) {
                            row.resultOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        onUpdateRow { it.copy(result = option) }
                                        resultDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (columns.showUnit) {
                    Box(modifier = Modifier.weight(0.95f)) {
                        OutlinedTextField(
                            value = row.unit,
                            onValueChange = { v -> onUpdateRow { it.copy(unit = v) } },
                            label = { Text(columns.unitLabel) },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { unitDropdownExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDropDown,
                                        contentDescription = "Select unit"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("unit_input_${row.id}")
                        )
                        DropdownMenu(
                            expanded = unitDropdownExpanded,
                            onDismissRequest = { unitDropdownExpanded = false }
                        ) {
                            combinedUnits.forEach { u ->
                                DropdownMenuItem(
                                    text = { Text(u) },
                                    onClick = {
                                        onUpdateRow { it.copy(unit = u) }
                                        unitDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Reference Range dropdown + Print Blank checkbox row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (columns.showRange) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = row.referenceRange,
                            onValueChange = { v -> onUpdateRow { it.copy(referenceRange = v) } },
                            label = { Text(columns.rangeLabel) },
                            singleLine = true,
                            trailingIcon = if (row.rangeOptions.isNotEmpty()) {
                                {
                                    IconButton(onClick = { rangeDropdownExpanded = true }) {
                                        Icon(
                                            imageVector = Icons.Filled.ArrowDropDown,
                                            contentDescription = "Select reference range"
                                        )
                                    }
                                }
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("range_input_${row.id}")
                        )
                        DropdownMenu(
                            expanded = rangeDropdownExpanded,
                            onDismissRequest = { rangeDropdownExpanded = false }
                        ) {
                            row.rangeOptions.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text(r) },
                                    onClick = {
                                        onUpdateRow { it.copy(referenceRange = r) }
                                        rangeDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Checkbox(
                        checked = row.printWhenBlank,
                        onCheckedChange = { checked ->
                            onUpdateRow { it.copy(printWhenBlank = checked) }
                        },
                        modifier = Modifier.testTag("print_blank_checkbox_${row.id}")
                    )
                    Text(
                        text = "Print blank",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (willPrint) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            // Expandable customization: Test Name, Normal Value, Flag, Reorder
            AnimatedVisibility(visible = showCustomize) {
                Column(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider()
                    OutlinedTextField(
                        value = row.name,
                        onValueChange = { v -> onUpdateRow { it.copy(name = v) } },
                        label = { Text(columns.testNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = row.normalValue,
                            onValueChange = { v -> onUpdateRow { it.copy(normalValue = v) } },
                            label = { Text("Default Normal Value") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (columns.showFlag) {
                            OutlinedTextField(
                                value = row.flag,
                                onValueChange = { v -> onUpdateRow { it.copy(flag = v) } },
                                label = { Text("${columns.flagLabel} (auto if blank)") },
                                singleLine = true,
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Reorder",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        IconButton(onClick = onMoveUp, enabled = index > 0) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Move row up")
                        }
                        IconButton(onClick = onMoveDown, enabled = index < totalCount - 1) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Move row down")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRowCard(
    row: TestRow,
    index: Int,
    totalCount: Int,
    onUpdateRow: ((TestRow) -> TestRow) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 28.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            OutlinedTextField(
                value = row.name,
                onValueChange = { v -> onUpdateRow { it.copy(name = v) } },
                label = { Text("Section Header") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Checkbox(
                checked = row.printWhenBlank,
                onCheckedChange = { c -> onUpdateRow { it.copy(printWhenBlank = c) } }
            )
            IconButton(onClick = onMoveUp, enabled = index > 0) {
                Icon(Icons.Filled.ArrowUpward, contentDescription = "Move section up")
            }
            IconButton(onClick = onMoveDown, enabled = index < totalCount - 1) {
                Icon(Icons.Filled.ArrowDownward, contentDescription = "Move section down")
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.DeleteOutline,
                    contentDescription = "Delete section",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
