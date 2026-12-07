package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

object EmployeeDocumentStorage {
    private const val ROOT_DIR = "employees"

    fun employeeFolder(context: Context, employeeIdOrName: String): File {
        val safeName = employeeIdOrName.trim()
            .replace(Regex("[^\\p{L}\\p{N}_\\-]+"), "_")
            .trim('_')
            .ifBlank { "emp_folder" }
            .take(60)
        val dir = File(File(context.filesDir, ROOT_DIR), safeName)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun savePickedDocument(
        context: Context,
        employeeFolderKey: String,
        docSlotKey: String,
        sourceUri: Uri
    ): String {
        val dir = employeeFolder(context, employeeFolderKey)
        val mime = context.contentResolver.getType(sourceUri).orEmpty()
        val ext = when {
            mime.contains("pdf", ignoreCase = true) -> "pdf"
            mime.contains("png", ignoreCase = true) -> "png"
            else -> "jpg"
        }
        val target = File(dir, "${docSlotKey}_${System.currentTimeMillis()}.$ext")
        // Clean previous files for this slot to save disk space
        dir.listFiles()?.filter { it.name.startsWith("${docSlotKey}_") }?.forEach { it.delete() }

        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("تعذر فتح المستند المختار")

        return target.absolutePath
    }

    fun copyFileToDestinationUri(context: Context, sourcePath: String, destinationUri: Uri): Boolean {
        if (sourcePath.isBlank()) return false
        val src = File(sourcePath)
        if (!src.exists()) return false
        return runCatching {
            src.inputStream().use { input ->
                context.contentResolver.openOutputStream(destinationUri)?.use { output ->
                    input.copyTo(output)
                } ?: return false
            }
            true
        }.getOrDefault(false)
    }

    fun writeTextToUri(context: Context, content: String, destinationUri: Uri): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(destinationUri)?.use { output ->
                output.write(content.toByteArray(Charsets.UTF_8))
            } ?: return false
            true
        }.getOrDefault(false)
    }

    fun deleteDocumentFile(path: String) {
        if (path.isBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    fun loadScaledBitmap(path: String, maxDim: Int = 900): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()
    }
}
