package com.comicreader.data.repository

import android.content.Context
import android.net.Uri
import com.comicreader.data.db.ComicDao
import com.comicreader.data.db.ComicEntity
import com.comicreader.util.ArchiveExtractor
import kotlinx.coroutines.flow.Flow
import java.io.File

class ComicRepository(
    private val context: Context,
    private val comicDao: ComicDao
) {

    fun getAllComics(): Flow<List<ComicEntity>> = comicDao.getAllComics()

    suspend fun getComic(uri: String): ComicEntity? = comicDao.getComic(uri)

    suspend fun openComic(uri: Uri): ComicEntity {
        val uriString = uri.toString()
        val existing = comicDao.getComic(uriString)
        if (existing != null) {
            comicDao.updateProgress(uriString, existing.lastPage)
            return existing
        }

        val title = resolveTitle(uri)
        val entity = ComicEntity(
            uri = uriString,
            title = title,
            lastPage = 0,
            lastOpenedDate = System.currentTimeMillis()
        )
        comicDao.insertComic(entity)
        return entity
    }

    suspend fun updateProgress(uri: String, page: Int) {
        comicDao.updateProgress(uri, page)
    }

    suspend fun updateTotalPages(uri: String, total: Int) {
        comicDao.updateTotalPages(uri, total)
    }

    suspend fun updateThumbnail(uri: String, path: String) {
        comicDao.updateThumbnail(uri, path)
    }

    suspend fun deleteComic(uri: String) {
        val entity = comicDao.getComic(uri) ?: return
        comicDao.deleteComic(entity)
    }

    fun extractComic(uri: Uri): List<File> {
        return ArchiveExtractor.extract(context, uri)
    }

    private fun resolveTitle(uri: Uri): String {
        return when (uri.scheme) {
            "content" -> {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && idx >= 0) cursor.getString(idx) else null
                } ?: uri.lastPathSegment ?: "Unknown"
            }
            else -> uri.lastPathSegment ?: "Unknown"
        }
    }
}
