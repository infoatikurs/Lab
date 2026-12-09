package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.model.PageMargins
import com.example.model.PdfPageSize
import com.example.pdf.PdfFileSaver
import com.example.pdf.SavedPdfResult
import com.example.ui.theme.MarginGuideBlue
import com.example.ui.theme.NormalEmerald
import com.example.ui.theme.NormalEmeraldBg
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PdfPreviewScreen(
    pages: List<Bitmap>,
    previewFile: File?,
    activeMargins: PageMargins,
    pageSize: PdfPageSize,
    showMarginGuides: Boolean,
    isGenerating: Boolean,
    isSaving: Boolean,
    lastSavedResult: SavedPdfResult?,
    targetFolderLabel: String,
    onToggleMarginGuides: () -> Unit,
    onRefreshPreview: () -> Unit,
    onSavePdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onCustomizeReport: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PDF Preview (${pageSize.name})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Header ${activeMargins.headerTopMm.roundToInt()}mm • Footer ${activeMargins.footerBottomMm.roundToInt()}mm • Save: $targetFolderLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilterChip(
                        selected = showMarginGuides,
                        onClick = onToggleMarginGuides,
                        label = { Text("Guides") },
                        modifier = Modifier.testTag("toggle_margin_guides_chip")
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSavePdf,
                        enabled = !isSaving,
                        modifier = Modifier.testTag("preview_save_pdf_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                Icons.Filled.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Save PDF")
                    }

                    OutlinedButton(
                        onClick = onPrintPdf,
                        modifier = Modifier.testTag("preview_print_button")
                    ) {
                        Icon(
                            Icons.Filled.Print,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Print")
                    }

                    OutlinedButton(
                        onClick = onRefreshPreview,
                        modifier = Modifier.testTag("preview_refresh_button")
                    ) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Refresh")
                    }

                    if (onCustomizeReport != null) {
                        androidx.compose.material3.FilledTonalButton(
                            onClick = onCustomizeReport,
                            modifier = Modifier.testTag("preview_customize_button")
                        ) {
                            Icon(
                                Icons.Filled.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Customize")
                        }
                    }

                    val shareUri = lastSavedResult?.uri ?: previewFile?.let {
                        runCatching {
                            FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                it
                            )
                        }.getOrNull()
                    }
                    if (shareUri != null) {
                        TextButton(
                            onClick = { PdfFileSaver.sharePdf(context, shareUri, "Lab Report PDF") },
                            modifier = Modifier.testTag("preview_share_button")
                        ) {
                            Icon(
                                Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Share")
                        }
                    }
                }

                if (lastSavedResult != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NormalEmeraldBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = NormalEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Saved: ${lastSavedResult.locationLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NormalEmerald
                                )
                            }
                            TextButton(
                                onClick = { PdfFileSaver.openPdf(context, lastSavedResult.uri) }
                            ) {
                                Icon(
                                    Icons.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Open")
                            }
                        }
                    }
                }
            }
        }

        if (isGenerating && pages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "Rendering PDF preview...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else if (pages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Tap Refresh to render the PDF preview.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onRefreshPreview) {
                        Text("Generate Preview")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                itemsIndexed(pages) { index, bitmap ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Page ${index + 1} of ${pages.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PdfPagePreviewCard(
                            bitmap = bitmap,
                            margins = activeMargins,
                            pageSize = pageSize,
                            showGuides = showMarginGuides
                        )
                    }
                }
                item {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun PdfPagePreviewCard(
    bitmap: Bitmap,
    margins: PageMargins,
    pageSize: PdfPageSize,
    showGuides: Boolean
) {
    val aspect = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
    val pageWidthMm = if (pageSize == PdfPageSize.A4) 210f else 215.9f
    val pageHeightMm = if (pageSize == PdfPageSize.A4) 297f else 279.4f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .background(Color.White, RoundedCornerShape(6.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "PDF report page preview",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )

        if (showGuides) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val topPx = (margins.headerTopMm / pageHeightMm) * size.height
                val bottomPx = size.height - (margins.footerBottomMm / pageHeightMm) * size.height
                val leftPx = (margins.leftMm / pageWidthMm) * size.width
                val rightPx = size.width - (margins.rightMm / pageWidthMm) * size.width

                val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                val tint = MarginGuideBlue.copy(alpha = 0.07f)

                // Shaded header & footer pre-printed pad zones
                drawRect(
                    color = tint,
                    topLeft = Offset.Zero,
                    size = androidx.compose.ui.geometry.Size(size.width, topPx)
                )
                drawRect(
                    color = tint,
                    topLeft = Offset(0f, bottomPx),
                    size = androidx.compose.ui.geometry.Size(size.width, size.height - bottomPx)
                )

                drawLine(
                    color = MarginGuideBlue.copy(alpha = 0.75f),
                    start = Offset(0f, topPx),
                    end = Offset(size.width, topPx),
                    strokeWidth = 2f,
                    pathEffect = dash
                )
                drawLine(
                    color = MarginGuideBlue.copy(alpha = 0.75f),
                    start = Offset(0f, bottomPx),
                    end = Offset(size.width, bottomPx),
                    strokeWidth = 2f,
                    pathEffect = dash
                )
                drawLine(
                    color = MarginGuideBlue.copy(alpha = 0.45f),
                    start = Offset(leftPx, 0f),
                    end = Offset(leftPx, size.height),
                    strokeWidth = 1.5f,
                    pathEffect = dash
                )
                drawLine(
                    color = MarginGuideBlue.copy(alpha = 0.45f),
                    start = Offset(rightPx, 0f),
                    end = Offset(rightPx, size.height),
                    strokeWidth = 1.5f,
                    pathEffect = dash
                )
            }
        }
    }
}
