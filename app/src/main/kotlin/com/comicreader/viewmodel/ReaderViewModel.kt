package com.comicreader.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.comicreader.data.db.ComicDatabase
import com.comicreader.data.repository.ComicRepository
import com.comicreader.util.ArchiveExtractor
import com.comicreader.util.ArchiveType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class ReaderState(
    val isLoading: Boolean = true,
    val pages: List<File> = emptyList(),
    val currentPage: Int = 0,
    val totalPages: Int = 0,
    val title: String = "",
    val archiveType: ArchiveType = ArchiveType.UNKNOWN,
    val uri: Uri? = null,
    val error: String? = null,
    val isVerticalMode: Boolean = false
)

class ReaderViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ComicRepository(
        application,
        ComicDatabase.getInstance(application).comicDao()
    )

    private val _state = MutableStateFlow(ReaderState())
    val state: StateFlow<ReaderState> = _state.asStateFlow()

    fun loadComic(uri: Uri, initialPage: Int = 0) {
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = ReaderState(isLoading = true, uri = uri)
            try {
                val type = ArchiveExtractor.detectType(getApplication(), uri)

                if (type == ArchiveType.PDF) {
                    val entity = repository.getComic(uri.toString())
                    val startPage = if (initialPage > 0) initialPage else (entity?.lastPage ?: 0)
                    _state.value = ReaderState(
                        isLoading = false,
                        currentPage = startPage,
                        totalPages = 0, // PDF adapter determines total
                        title = entity?.title ?: "",
                        archiveType = type,
                        uri = uri
                    )
                    return@launch
                }

                val pages = ArchiveExtractor.extract(getApplication(), uri)
                val entity = repository.getComic(uri.toString())
                val startPage = if (initialPage > 0) initialPage else (entity?.lastPage ?: 0)

                _state.value = ReaderState(
                    isLoading = false,
                    pages = pages,
                    currentPage = startPage.coerceAtMost((pages.size - 1).coerceAtLeast(0)),
                    totalPages = pages.size,
                    title = entity?.title ?: "",
                    archiveType = type,
                    uri = uri,
                    error = null
                )

                if (pages.isNotEmpty()) {
                    repository.updateTotalPages(uri.toString(), pages.size)
                    if (entity?.thumbnailPath == null) {
                        val first = pages.first()
                        if (first.exists()) {
                            repository.updateThumbnail(uri.toString(), first.absolutePath)
                        }
                    }
                }
            } catch (e: Exception) {
                _state.value = ReaderState(
                    isLoading = false,
                    error = e.message ?: "Failed to open file",
                    uri = uri
                )
            }
        }
    }

    fun onPageChanged(page: Int) {
        val current = _state.value
        if (current.uri == null) return
        _state.value = current.copy(currentPage = page)
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateProgress(current.uri.toString(), page)
        }
    }

    fun updateTotalPages(total: Int) {
        val current = _state.value
        _state.value = current.copy(totalPages = total)
        current.uri?.let { uri ->
            viewModelScope.launch(Dispatchers.IO) {
                repository.updateTotalPages(uri.toString(), total)
            }
        }
    }

    fun toggleReadingMode() {
        _state.value = _state.value.copy(isVerticalMode = !_state.value.isVerticalMode)
    }

    fun clearCache() {
        val uri = _state.value.uri ?: return
        val type = _state.value.archiveType
        if (type != ArchiveType.PDF) {
            viewModelScope.launch(Dispatchers.IO) {
                ArchiveExtractor.clearCache(getApplication(), uri)
            }
        }
    }
}
