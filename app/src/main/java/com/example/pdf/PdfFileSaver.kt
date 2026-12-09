package com.example.pdf

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.GlobalSettings
import com.example.model.LabReportData
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedPdfResult(
    val uri: Uri,
    val fileName: String,
    val locationLabel: String
)

object PdfFileSaver {

    fun buildFileName(report: LabReportData): String {
        val titleSlug = report.header.testTitle
            .replace(Regex("""[^A-Za-z0-9]+"""), "_")
            .trim('_')
            .take(18)
            .ifBlank { "LabReport" }
        val memoSlug = report.patient.memoNo
            .replace(Regex("""[^A-Za-z0-9-]+"""), "")
            .take(14)
        val patientSlug = report.patient.patientName
            .replace(Regex("""[^A-Za-z0-9]+"""), "_")
            .trim('_')
            .take(20)
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ENGLISH).format(Date())

        val parts = listOfNotNull(
            titleSlug,
            memoSlug.takeIf { it.isNotBlank() }?.let { "M$it" },
            patientSlug.takeIf { it.isNotBlank() },
            stamp
        )
        return parts.joinToString("_") + ".pdf"
    }

    fun savePdfToConfiguredFolder(
        context: Context,
        report: LabReportData,
        settings: GlobalSettings
    ): SavedPdfResult {
        val fileName = buildFileName(report)
        val folderUriString = settings.savedFolderUri

        if (!folderUriString.isNullOrBlank()) {
            val savedToTree = runCatching {
                val treeUri = Uri.parse(folderUriString)
                val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
                val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
                val createdUri = DocumentsContract.createDocument(
                    context.contentResolver,
                    parentDocUri,
                    "application/pdf",
                    fileName
                ) ?: error("Unable to create file in selected folder")

                context.contentResolver.openOutputStream(createdUri)?.use { out ->
                    LabReportPdfGenerator.writePdfToStream(context, report, settings, out)
                } ?: error("Unable to open output stream for selected folder")

                SavedPdfResult(
                    uri = createdUri,
                    fileName = fileName,
                    locationLabel = "${settings.savedFolderDisplayName}/$fileName"
                )
            }.getOrNull()

            if (savedToTree != null) return savedToTree
        }

        // Default zero-permission save to Downloads/LabReports via MediaStore (API 29+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/LabReports")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (itemUri != null) {
                resolver.openOutputStream(itemUri)?.use { out ->
                    LabReportPdfGenerator.writePdfToStream(context, report, settings, out)
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)

                return SavedPdfResult(
                    uri = itemUri,
                    fileName = fileName,
                    locationLabel = "Downloads/LabReports/$fileName"
                )
            }
        }

        // Fallback for API < 29: App-specific Documents/LabReports directory
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        val outDir = File(baseDir, "LabReports").apply { mkdirs() }
        val outFile = File(outDir, fileName)
        FileOutputStream(outFile).use { out ->
            LabReportPdfGenerator.writePdfToStream(context, report, settings, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        return SavedPdfResult(
            uri = uri,
            fileName = fileName,
            locationLabel = "Documents/LabReports/$fileName"
        )
    }

    fun getFolderDisplayName(context: Context, treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        if (!docId.isNullOrBlank()) {
            val cleaned = docId.substringAfter(':', docId).trim('/')
            if (cleaned.isNotBlank()) return cleaned
        }
        return treeUri.lastPathSegment ?: "Selected Folder"
    }

    fun openPdf(context: Context, uri: Uri): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun sharePdf(context: Context, uri: Uri, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Lab Report PDF").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }
}
