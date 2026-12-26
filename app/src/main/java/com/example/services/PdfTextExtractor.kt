package com.example.services

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

data class ExtractedPdfData(
    val title: String,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val text: String
)

class PdfTextExtractor(private val context: Context) {

    @Volatile
    private var pdfBoxReady = false

    suspend fun extractFromUri(uri: Uri): Result<ExtractedPdfData> = withContext(Dispatchers.IO) {
        try {
            if (!pdfBoxReady) {
                PDFBoxResourceLoader.init(context.applicationContext)
                pdfBoxReady = true
            }
            val metadata = readDocumentMeta(uri)
            if (metadata.second > MAX_BYTES) {
                return@withContext Result.failure(IOException("File exceeds 20 MB limit."))
            }
            val stream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IOException("Cannot open selected PDF."))

            stream.use { input ->
                val document = PDDocument.load(input)
                document.use { doc ->
                    val pages = doc.numberOfPages
                    val stripper = PDFTextStripper()
                    stripper.startPage = 1
                    stripper.endPage = minOf(pages, MAX_PAGE_SCAN)
                    val cleaned = stripper.getText(doc)
                        .replace(Regex("\\s+"), " ")
                        .trim()
                    if (cleaned.isEmpty()) {
                        return@withContext Result.failure(
                            IOException("This PDF contains no extractable text.")
                        )
                    }
                    Result.success(
                        ExtractedPdfData(
                            title = metadata.first,
                            fileSizeBytes = if (metadata.second > 0L) metadata.second else cleaned.length.toLong(),
                            pageCount = pages,
                            text = cleaned.take(MAX_TEXT_LENGTH)
                        )
                    )
                }
            }
        } catch (ex: Exception) {
            Result.failure(IOException(ex.message ?: "Unable to parse PDF file."))
        }
    }

    private fun readDocumentMeta(uri: Uri): Pair<String, Long> {
        var fileName = "Document.pdf"
        var fileSize = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameCol = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameCol >= 0) {
                    val value = cursor.getString(nameCol)
                    if (!value.isNullOrBlank()) fileName = value
                }
                if (sizeCol >= 0 && !cursor.isNull(sizeCol)) {
                    fileSize = cursor.getLong(sizeCol)
                }
            }
        }
        return Pair(fileName, fileSize)
    }

    companion object {
        private const val MAX_BYTES = 20_971_520L
        private const val MAX_PAGE_SCAN = 120
        private const val MAX_TEXT_LENGTH = 36_000
    }
}
