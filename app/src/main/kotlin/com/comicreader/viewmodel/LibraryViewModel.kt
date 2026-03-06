package com.comicreader.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.comicreader.data.db.ComicDatabase
import com.comicreader.data.db.ComicEntity
import com.comicreader.data.repository.ComicRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ComicRepository(
        application,
        ComicDatabase.getInstance(application).comicDao()
    )

    val comics: StateFlow<List<ComicEntity>> = repository.getAllComics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun openComic(uri: Uri, onReady: (ComicEntity) -> Unit) {
        viewModelScope.launch {
            val entity = repository.openComic(uri)
            onReady(entity)
        }
    }

    fun deleteComic(uri: String) {
        viewModelScope.launch {
            repository.deleteComic(uri)
        }
    }
}
