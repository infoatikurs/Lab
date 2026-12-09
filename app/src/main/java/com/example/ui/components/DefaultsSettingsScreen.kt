package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Margin
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.GlobalSettings
import com.example.model.PageMargins
import com.example.model.PdfPageSize
import com.example.ui.theme.MarginGuideBlue
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DefaultsSettingsScreen(
    settings: GlobalSettings,
    onUpdateDefaultMargins: ((PageMargins) -> PageMargins) -> Unit,
    onSelectFolder: (android.net.Uri) -> Unit,
    onResetFolder: () -> Unit,
    onUpdatePageSize: (PdfPageSize) -> Unit,
    onUpdateSettings: ((GlobalSettings) -> GlobalSettings) -> Unit,
    onResetToDefaultCbc: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showResetCbcDialog by remember { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(treeUri, flags)
            }
            onSelectFolder(treeUri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Save Folder Card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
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
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "PDF Output Folder",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Current Save Destination",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = settings.savedFolderDisplayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { folderPickerLauncher.launch(null) },
                        modifier = Modifier.testTag("choose_folder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Choose Save Folder")
                    }

                    if (settings.savedFolderUri != null) {
                        OutlinedButton(
                            onClick = onResetFolder,
                            modifier = Modifier.testTag("reset_folder_button")
                        ) {
                            Text("Use Downloads/LabReports")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-save PDF when Printing",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Automatically saves a copy to your folder whenever you tap Print",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.autoSaveOnPrint,
                        onCheckedChange = { c ->
                            onUpdateSettings { it.copy(autoSaveOnPrint = c) }
                        }
                    )
                }
            }
        }

        // Global Margins Card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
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
                        imageVector = Icons.Outlined.Margin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Global Default Margins",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "Reserve space for your pre-printed diagnostic lab header and footer (no logo, signature, or QR code is printed).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LetterheadDiagram(
                        margins = settings.defaultMargins,
                        modifier = Modifier
                            .width(96.dp)
                            .aspectRatio(210f / 297f)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        MarginSliderControl(
                            label = "Header Top Space",
                            valueMm = settings.defaultMargins.headerTopMm,
                            range = 5f..95f,
                            onValueChange = { v ->
                                onUpdateDefaultMargins { it.copy(headerTopMm = v) }
                            }
                        )
                        MarginSliderControl(
                            label = "Footer Bottom Space",
                            valueMm = settings.defaultMargins.footerBottomMm,
                            range = 5f..80f,
                            onValueChange = { v ->
                                onUpdateDefaultMargins { it.copy(footerBottomMm = v) }
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        MarginSliderControl(
                            label = "Left Margin",
                            valueMm = settings.defaultMargins.leftMm,
                            range = 5f..40f,
                            onValueChange = { v ->
                                onUpdateDefaultMargins { it.copy(leftMm = v) }
                            }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        MarginSliderControl(
                            label = "Right Margin",
                            valueMm = settings.defaultMargins.rightMm,
                            range = 5f..40f,
                            onValueChange = { v ->
                                onUpdateDefaultMargins { it.copy(rightMm = v) }
                            }
                        )
                    }
                }
            }
        }

        // Paper & Behavior Card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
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
                        imageVector = Icons.Outlined.Print,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Paper & Report Behavior",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PdfPageSize.entries.forEach { size ->
                        FilterChip(
                            selected = settings.pdfPageSize == size,
                            onClick = { onUpdatePageSize(size) },
                            label = { Text(size.label) }
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-increment Memo No.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Increments Memo No. when tapping New Patient",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.autoIncrementMemo,
                        onCheckedChange = { c ->
                            onUpdateSettings { it.copy(autoIncrementMemo = c) }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Highlight High/Low Results in PDF",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Highlights out-of-range numeric values in crimson",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.highlightAbnormalInPdf,
                        onCheckedChange = { c ->
                            onUpdateSettings { it.copy(highlightAbnormalInPdf = c) }
                        }
                    )
                }
            }
        }

        // Template & Persistence Note Card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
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
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Template & Last Report Storage",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "Only the latest report's data is automatically saved so you can resume or edit it next time (no history list is kept).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = { showResetCbcDialog = true },
                    modifier = Modifier.testTag("reset_cbc_template_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Reset to Default CBC Template")
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showResetCbcDialog) {
        AlertDialog(
            onDismissRequest = { showResetCbcDialog = false },
            title = { Text("Reset to Default CBC Template?") },
            text = {
                Text("This restores the default CBC test rows, units, reference ranges, and column headers while keeping your patient info and global margins.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetToDefaultCbc()
                        showResetCbcDialog = false
                    }
                ) {
                    Text("Reset Template")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetCbcDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LetterheadDiagram(
    margins: PageMargins,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color.White, RoundedCornerShape(4.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topPx = (margins.headerTopMm / 297f) * size.height
            val bottomPx = size.height - (margins.footerBottomMm / 297f) * size.height
            val leftPx = (margins.leftMm / 210f) * size.width
            val rightPx = size.width - (margins.rightMm / 210f) * size.width

            val guideColor = MarginGuideBlue.copy(alpha = 0.16f)
            drawRect(guideColor, Offset.Zero, Size(size.width, topPx))
            drawRect(guideColor, Offset(0f, bottomPx), Size(size.width, size.height - bottomPx))

            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
            drawLine(MarginGuideBlue, Offset(0f, topPx), Offset(size.width, topPx), 1.5f, pathEffect = dash)
            drawLine(MarginGuideBlue, Offset(0f, bottomPx), Offset(size.width, bottomPx), 1.5f, pathEffect = dash)

            // Mini content lines inside printable body
            val bodyW = (rightPx - leftPx).coerceAtLeast(10f)
            val bodyTop = topPx + 6f
            if (bottomPx - bodyTop > 16f) {
                drawRect(Color(0xFF0B3C5D), Offset(leftPx, bodyTop), Size(bodyW, 5f))
                drawRect(Color(0xFFCBD5E1), Offset(leftPx, bodyTop + 9f), Size(bodyW, 3f))
                drawRect(Color(0xFFE2E8F0), Offset(leftPx, bodyTop + 15f), Size(bodyW * 0.8f, 3f))
                drawRect(Color(0xFFE2E8F0), Offset(leftPx, bodyTop + 21f), Size(bodyW * 0.9f, 3f))
            }
        }
        Text(
            text = "${margins.headerTopMm.roundToInt()} / ${margins.footerBottomMm.roundToInt()}",
            style = MaterialTheme.typography.labelSmall,
            color = MarginGuideBlue,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 3.dp)
        )
    }
}
