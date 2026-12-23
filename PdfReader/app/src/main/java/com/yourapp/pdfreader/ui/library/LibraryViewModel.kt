package com.yourapp.pdfreader.ui.library

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourapp.pdfreader.data.BookEntity
import com.yourapp.pdfreader.data.BookRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(private val repo: BookRepository) : ViewModel() {

    val books: StateFlow<List<BookEntity>> = repo.books
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _importing = MutableStateFlow(false)
    val importing: StateFlow<Boolean> = _importing.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun importPdf(uri: Uri) {
        viewModelScope.launch {
            _importing.value = true
            try {
                repo.importBook(uri)
            } catch (e: Exception) {
                _error.value = e.message ?: "Could not import this file"
            } finally {
                _importing.value = false
            }
        }
    }

    fun delete(book: BookEntity) {
        viewModelScope.launch {
            try {
                repo.deleteBook(book)
            } catch (e: Exception) {
                _error.value = "Could not delete \"${book.title}\""
            }
        }
    }

    fun dismissError() {
        _error.value = null
    }
}
