package com.safemode.llconnect.ui.common

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

/** File types offered when picking a document to upload, by extension. */
private val UploadTypes = linkedMapOf(
    "png" to "image/png",
    "jpg" to "image/jpeg",
    "jpeg" to "image/jpeg",
    "pdf" to "application/pdf",
    "xls" to "application/vnd.ms-excel",
    "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
)

/** MIME types to open the system file picker with. */
val UploadMimeTypes: Array<String> = UploadTypes.values.distinct().toTypedArray()

/** The MIME type for one of the extensions returned by [uploadExtension]. */
fun uploadMimeType(extension: String): String = UploadTypes[extension] ?: "application/octet-stream"

/**
 * The extension to upload a picked file with, or null when it isn't one of the offered types. The
 * MIME type decides when it's a known one; otherwise (some file providers report a generic type)
 * the file's own extension does.
 */
fun uploadExtension(fileName: String, mimeType: String?): String? =
    UploadTypes.entries.firstOrNull { it.value.equals(mimeType, ignoreCase = true) }?.key
        ?: fileName.substringAfterLast('.', "").lowercase().takeIf { it in UploadTypes }

/** A document picked by the user, copied to the temporary [file]. */
class PickedFile(val file: File, val name: String, val mimeType: String?)

/**
 * Copies a picked document into the cache so it can be streamed to the server; reading it into
 * memory instead would crash on a large file. Returns null when it can't be read. Blocking - call
 * off the main thread.
 */
fun copyPickedFile(context: Context, uri: Uri): PickedFile? {
    var file: File? = null
    return try {
        val resolver = context.contentResolver
        var name = "upload"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) c.getString(idx)?.let { name = it }
            }
        }
        val input = resolver.openInputStream(uri) ?: return null
        input.use {
            val dir = File(context.cacheDir, "attachment-uploads").apply { mkdirs() }
            val copy = File.createTempFile("upload", null, dir).also { file = it }
            copy.outputStream().use { out -> input.copyTo(out) }
            PickedFile(copy, name, resolver.getType(uri))
        }
    } catch (e: Exception) {
        file?.delete()
        null
    }
}
