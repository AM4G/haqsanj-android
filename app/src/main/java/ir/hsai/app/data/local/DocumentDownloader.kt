package ir.hsai.app.data.local

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import ir.hsai.app.ApiResult
import ir.hsai.app.HsaiApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class DocumentDownloader(
    private val apiClient: HsaiApiClient
) {
    suspend fun downloadDocumentDocx(
        context: Context,
        documentId: String,
        title: String
    ): ApiResult<File> {
        val docsDir = File(context.cacheDir, "docs")
        return downloadToDirectory(docsDir, documentId, title)
    }

    internal suspend fun downloadToDirectory(
        docsDir: File,
        documentId: String,
        title: String
    ): ApiResult<File> = withContext(Dispatchers.IO) {
        if (!docsDir.exists()) {
            docsDir.mkdirs()
        }
        val safeName = sanitizeFileName(title, documentId)
        val finalFile = File(docsDir, safeName)
        val tempFile = File(docsDir, ".tmp_${System.nanoTime()}_$safeName")

        val res = apiClient.executeAuthenticatedDownloadToFile(
            path = apiClient.getDocumentDocxPath(documentId),
            targetFile = tempFile
        )

        if (!res.ok || !tempFile.exists() || tempFile.length() == 0L) {
            tempFile.delete()
            return@withContext ApiResult(
                ok = false,
                error = res.error ?: "خطا در دریافت فایل Word",
                statusCode = res.statusCode
            )
        }

        try {
            if (finalFile.exists()) {
                finalFile.delete()
            }
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }
            ApiResult(ok = true, data = finalFile, statusCode = res.statusCode)
        } catch (e: Exception) {
            tempFile.delete()
            ApiResult(
                ok = false,
                error = "خطا در ذخیره فایل: ${e.localizedMessage ?: "نامشخص"}",
                statusCode = res.statusCode
            )
        }
    }

    fun createViewOrShareIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, DOCX_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val canView = viewIntent.resolveActivity(context.packageManager) != null
        if (canView) {
            return viewIntent
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = DOCX_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(shareIntent, "اشتراک‌گذاری یا باز کردن سند Word")
    }

    companion object {
        const val DOCX_MIME_TYPE =
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

        internal fun sanitizeFileName(title: String, documentId: String): String {
            val fallbackId = documentId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "doc" }
            val raw = title.trim().ifBlank { "document_$fallbackId" }
            val withoutExt = raw.removeSuffix(".docx").removeSuffix(".DOCX")
            val sanitized = withoutExt
                .replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF._-]"), "_")
                .replace(Regex("_+"), "_")
                .trim('_', '.')
                .ifBlank { "document_$fallbackId" }
                .take(64)
            return "$sanitized.docx"
        }
    }
}
