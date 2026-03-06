package com.comicreader.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ComicDao {

    @Query("SELECT * FROM comics ORDER BY lastOpenedDate DESC")
    fun getAllComics(): Flow<List<ComicEntity>>

    @Query("SELECT * FROM comics WHERE uri = :uri LIMIT 1")
    suspend fun getComic(uri: String): ComicEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComic(comic: ComicEntity)

    @Update
    suspend fun updateComic(comic: ComicEntity)

    @Delete
    suspend fun deleteComic(comic: ComicEntity)

    @Query("UPDATE comics SET lastPage = :page, lastOpenedDate = :date WHERE uri = :uri")
    suspend fun updateProgress(uri: String, page: Int, date: Long = System.currentTimeMillis())

    @Query("UPDATE comics SET totalPages = :total WHERE uri = :uri")
    suspend fun updateTotalPages(uri: String, total: Int)

    @Query("UPDATE comics SET thumbnailPath = :path WHERE uri = :uri")
    suspend fun updateThumbnail(uri: String, path: String)
}
