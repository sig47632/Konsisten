package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.os.Environment
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

enum class FileCategory(val label: String) {
    ALL("Folder"),
    IMAGES("Gambar"),
    VIDEOS("Video"),
    DOCUMENTS("Dokumen"),
    DOWNLOADS("Unduhan"),
    APK("APK")
}

data class FileEntry(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val extension: String
)

class FileManagerRepository(private val context: Context) {

    fun rootDirectory(): File = Environment.getExternalStorageDirectory()

    suspend fun listDirectory(dir: File, query: String = ""): List<FileEntry> =
        withContext(Dispatchers.IO) {
            val files = dir.listFiles() ?: return@withContext emptyList()
            files.filter { file ->
                !file.name.startsWith(".") &&
                    (query.isBlank() || file.name.contains(query, ignoreCase = true))
            }.map { it.toEntry() }
                .sortedWith(
                    compareByDescending<FileEntry> { it.isDirectory }
                        .thenBy { it.name.lowercase() }
                )
        }

    suspend fun listByCategory(category: FileCategory, query: String = ""): List<FileEntry> =
        withContext(Dispatchers.IO) {
            if (category == FileCategory.DOWNLOADS) {
                val dlDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                return@withContext listDirectory(dlDir, query)
            }

            val extensions = when (category) {
                FileCategory.IMAGES -> setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "bmp")
                FileCategory.VIDEOS -> setOf("mp4", "mkv", "mov", "avi", "webm", "3gp")
                FileCategory.DOCUMENTS -> setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "md")
                FileCategory.APK -> setOf("apk")
                else -> emptySet()
            }

            val results = mutableListOf<FileEntry>()
            val root = rootDirectory()
            scanRecursive(
                dir = root,
                allowedExtensions = extensions,
                query = query,
                depth = 0,
                maxDepth = 5,
                maxResults = 250,
                out = results
            )
            results.sortedByDescending { it.lastModified }
        }

    private fun scanRecursive(
        dir: File,
        allowedExtensions: Set<String>,
        query: String,
        depth: Int,
        maxDepth: Int,
        maxResults: Int,
        out: MutableList<FileEntry>
    ) {
        if (depth > maxDepth || out.size >= maxResults) return
        val name = dir.name
        if (depth > 0 && (name.startsWith(".") || name.equals("Android", ignoreCase = true))) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (out.size >= maxResults) return
            if (child.name.startsWith(".")) continue
            if (child.isDirectory) {
                scanRecursive(child, allowedExtensions, query, depth + 1, maxDepth, maxResults, out)
            } else {
                val ext = child.extension.lowercase()
                val matchesExt = allowedExtensions.isEmpty() || ext in allowedExtensions
                val matchesQuery = query.isBlank() || child.name.contains(query, ignoreCase = true)
                if (matchesExt && matchesQuery) {
                    out.add(child.toEntry())
                }
            }
        }
    }

    suspend fun searchInDirectory(dir: File, query: String): List<FileEntry> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext listDirectory(dir)
            val results = mutableListOf<FileEntry>()
            scanRecursive(dir, emptySet(), query, 0, 4, 200, results)
            results.sortedWith(
                compareByDescending<FileEntry> { it.isDirectory }
                    .thenBy { it.name.lowercase() }
            )
        }

    suspend fun createFolder(parentDir: File, folderName: String): Boolean =
        withContext(Dispatchers.IO) {
            val cleaned = folderName.trim()
            if (cleaned.isEmpty() || cleaned.contains("/")) return@withContext false
            val target = File(parentDir, cleaned)
            if (target.exists()) return@withContext false
            runCatching { target.mkdirs() }.getOrDefault(false)
        }

    suspend fun rename(path: String, newName: String): Boolean = withContext(Dispatchers.IO) {
        val cleaned = newName.trim()
        if (cleaned.isEmpty() || cleaned.contains("/")) return@withContext false
        val source = File(path)
        if (!source.exists()) return@withContext false
        val target = File(source.parentFile ?: return@withContext false, cleaned)
        if (target.exists()) return@withContext false
        runCatching { source.renameTo(target) }.getOrDefault(false)
    }

    suspend fun delete(path: String): Boolean = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext false
        runCatching { file.deleteRecursively() }.getOrDefault(false)
    }

    suspend fun copyTo(sourcePath: String, destinationDir: File): Boolean =
        withContext(Dispatchers.IO) {
            val src = File(sourcePath)
            if (!src.exists() || !destinationDir.isDirectory) return@withContext false
            val target = resolveUniqueTarget(destinationDir, src.name)
            runCatching {
                if (src.isDirectory) {
                    copyDirectoryRecursively(src, target)
                } else {
                    copySingleFile(src, target)
                }
                true
            }.getOrDefault(false)
        }

    suspend fun moveTo(sourcePath: String, destinationDir: File): Boolean =
        withContext(Dispatchers.IO) {
            val src = File(sourcePath)
            if (!src.exists() || !destinationDir.isDirectory) return@withContext false
            if (src.parentFile?.absolutePath == destinationDir.absolutePath) return@withContext true
            val target = resolveUniqueTarget(destinationDir, src.name)
            val renamed = runCatching { src.renameTo(target) }.getOrDefault(false)
            if (renamed) return@withContext true
            // Fallback copy + delete across mount points
            val copied = runCatching {
                if (src.isDirectory) copyDirectoryRecursively(src, target)
                else copySingleFile(src, target)
                true
            }.getOrDefault(false)
            if (copied) src.deleteRecursively() else false
        }

    private fun copyDirectoryRecursively(src: File, dst: File) {
        if (!dst.exists()) dst.mkdirs()
        src.listFiles()?.forEach { child ->
            val targetChild = File(dst, child.name)
            if (child.isDirectory) copyDirectoryRecursively(child, targetChild)
            else copySingleFile(child, targetChild)
        }
    }

    private fun copySingleFile(src: File, dst: File) {
        FileInputStream(src).use { input ->
            FileOutputStream(dst).use { output ->
                input.copyTo(output)
            }
        }
    }

    private fun resolveUniqueTarget(dir: File, originalName: String): File {
        var candidate = File(dir, originalName)
        if (!candidate.exists()) return candidate
        val dotIdx = originalName.lastIndexOf('.')
        val base = if (dotIdx > 0) originalName.substring(0, dotIdx) else originalName
        val ext = if (dotIdx > 0) originalName.substring(dotIdx) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "$base ($counter)$ext")
            counter++
        }
        return candidate
    }

    fun openFile(path: String): Boolean {
        val file = File(path)
        if (!file.exists() || file.isDirectory) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val ext = file.extension.lowercase()
            val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Buka dengan"))
            true
        }.getOrDefault(false)
    }

    private fun File.toEntry(): FileEntry = FileEntry(
        path = absolutePath,
        name = name,
        isDirectory = isDirectory,
        sizeBytes = if (isDirectory) 0L else length(),
        lastModified = lastModified(),
        extension = extension.lowercase()
    )
}
