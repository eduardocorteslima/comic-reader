package com.comicreader.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "comics")
data class ComicEntity(
    @PrimaryKey
    val uri: String,
    val title: String,
    val lastPage: Int = 0,
    val totalPages: Int = 0,
    val lastOpenedDate: Long = System.currentTimeMillis(),
    val thumbnailPath: String? = null
)
