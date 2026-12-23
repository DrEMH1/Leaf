package com.yourapp.pdfreader.di

import android.content.Context
import com.yourapp.pdfreader.data.AppDatabase
import com.yourapp.pdfreader.data.BookRepository
import com.yourapp.pdfreader.data.CoverStore
import com.yourapp.pdfreader.pdf.PdfTextExtractor
import kotlinx.coroutines.CoroutineScope

/**
 * Manual dependency container. Everything is created lazily, once per process.
 * [appScope] outlives any ViewModel and is used for final saves on exit.
 */
class AppContainer(
    val appContext: Context,
    val appScope: CoroutineScope
) {
    val database: AppDatabase by lazy { AppDatabase.create(appContext) }
    val coverStore: CoverStore by lazy { CoverStore(appContext) }
    val textExtractor: PdfTextExtractor by lazy { PdfTextExtractor(appContext) }
    val bookRepository: BookRepository by lazy {
        BookRepository(appContext, database, coverStore, textExtractor)
    }
}
