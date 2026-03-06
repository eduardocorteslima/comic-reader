package com.comicreader.util

import android.content.Context
import android.net.Uri
import com.github.junrar.Archive
import com.github.junrar.rarfile.FileHeader
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

object ArchiveExtractor {

    private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")

    fun extract(context: Context, uri: Uri): List<File> {
        val cacheDir = File(context.cacheDir, "comic_${uri.hashCode()}")
        if (cacheDir.exists()) {
            val cached = getSortedImages(cacheDir)
            if (cached.isNotEmpty()) return cached
        }
        cacheDir.mkdirs()

        val type = detectType(context, uri)
        return when (type) {
            ArchiveType.CBZ -> extractZip(context, uri, cacheDir)
            ArchiveType.CBR -> extractRar(context, uri, cacheDir)
            ArchiveType.PDF -> emptyList() // PDF handled by PdfRenderer directly
            ArchiveType.UNKNOWN -> emptyList()
        }
    }

    fun detectType(context: Context, uri: Uri): ArchiveType {
        val mimeType = context.contentResolver.getType(uri)
        val lastSeg = uri.lastPathSegment?.lowercase() ?: ""
        val path = uri.path?.lowercase() ?: ""

        return when {
            lastSeg.endsWith(".cbz") || mimeType == "application/x-cbz" || mimeType == "application/zip" -> ArchiveType.CBZ
            lastSeg.endsWith(".cbr") || mimeType == "application/x-cbr"
                || mimeType == "application/x-rar-compressed" -> ArchiveType.CBR
            lastSeg.endsWith(".pdf") || mimeType == "application/pdf" -> ArchiveType.PDF
            path.endsWith(".cbz") -> ArchiveType.CBZ
            path.endsWith(".cbr") -> ArchiveType.CBR
            path.endsWith(".pdf") -> ArchiveType.PDF
            else -> detectByMagicBytes(context, uri)
        }
    }

    private fun detectByMagicBytes(context: Context, uri: Uri): ArchiveType {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val header = ByteArray(8)
                stream.read(header)
                when {
                    header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() -> ArchiveType.CBZ
                    header[0] == 0x52.toByte() && header[1] == 0x61.toByte() -> ArchiveType.CBR
                    header[0] == 0x25.toByte() && header[1] == 0x50.toByte() -> ArchiveType.PDF
                    else -> ArchiveType.UNKNOWN
                }
            } ?: ArchiveType.UNKNOWN
        } catch (e: Exception) {
            ArchiveType.UNKNOWN
        }
    }

    private fun extractZip(context: Context, uri: Uri, cacheDir: File): List<File> {
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            ZipInputStream(inputStream.buffered(65536)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && isImageFile(entry.name)) {
                        val outFile = File(cacheDir, sanitizeFilename(entry.name))
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            zis.copyTo(fos, bufferSize = 65536)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return getSortedImages(cacheDir)
    }

    private fun extractRar(context: Context, uri: Uri, cacheDir: File): List<File> {
        val tempFile = File(cacheDir.parent, "temp_${System.currentTimeMillis()}.rar")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output, bufferSize = 65536)
                }
            }
            Archive(tempFile).use { archive ->
                var header: FileHeader? = archive.nextFileHeader()
                while (header != null) {
                    if (!header.isDirectory && isImageFile(header.fileName)) {
                        val outFile = File(cacheDir, sanitizeFilename(header.fileName))
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            archive.extractFile(header, fos)
                        }
                    }
                    header = archive.nextFileHeader()
                }
            }
        } finally {
            tempFile.delete()
        }
        return getSortedImages(cacheDir)
    }

    fun clearCache(context: Context, uri: Uri) {
        File(context.cacheDir, "comic_${uri.hashCode()}").deleteRecursively()
    }

    fun clearAllCache(context: Context) {
        context.cacheDir.listFiles()?.forEach { file ->
            if (file.isDirectory && file.name.startsWith("comic_")) {
                file.deleteRecursively()
            }
        }
    }

    private fun getSortedImages(dir: File): List<File> {
        return dir.listFiles()
            ?.filter { it.isFile && isImageFile(it.name) }
            ?.sortedWith(compareBy { it.name.naturalSortKey() })
            ?: emptyList()
    }

    private fun isImageFile(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in IMAGE_EXTENSIONS
    }

    private fun sanitizeFilename(name: String): String {
        return name.replace('/', '_').replace('\\', '_').ifEmpty { "page" }
    }

    private fun String.naturalSortKey(): String {
        return replace(Regex("\\d+")) { it.value.padStart(10, '0') }
    }
}

enum class ArchiveType { CBZ, CBR, PDF, UNKNOWN }
