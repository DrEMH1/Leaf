package com.yourapp.pdfreader

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.yourapp.pdfreader.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class PdfReaderApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Required by PDFBox-Android before any PDDocument is loaded.
        PDFBoxResourceLoader.init(applicationContext)

        container = AppContainer(
            appContext = this,
            appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        )
    }
}
