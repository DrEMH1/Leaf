package com.yourapp.pdfreader.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.yourapp.pdfreader.ui.library.LibraryViewModel
import com.yourapp.pdfreader.ui.reader.ReaderViewModel

/**
 * Creates ViewModels with their dependencies from [AppContainer].
 * [bookId] is only needed for [ReaderViewModel].
 */
class AppViewModelFactory(
    private val container: AppContainer,
    private val bookId: String? = null
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when (modelClass) {
            LibraryViewModel::class.java ->
                LibraryViewModel(container.bookRepository) as T

            ReaderViewModel::class.java ->
                ReaderViewModel(
                    bookId = requireNotNull(bookId) { "bookId is required for ReaderViewModel" },
                    repo = container.bookRepository,
                    extractor = container.textExtractor,
                    appContext = container.appContext,
                    appScope = container.appScope
                ) as T

            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }
}
