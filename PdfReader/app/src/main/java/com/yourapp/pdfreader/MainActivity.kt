package com.yourapp.pdfreader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yourapp.pdfreader.di.AppViewModelFactory
import com.yourapp.pdfreader.ui.library.LibraryScreen
import com.yourapp.pdfreader.ui.library.LibraryViewModel
import com.yourapp.pdfreader.ui.reader.ReaderScreen
import com.yourapp.pdfreader.ui.reader.ReaderViewModel
import com.yourapp.pdfreader.ui.splash.LeafSplashScreen
import com.yourapp.pdfreader.ui.theme.PdfReaderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as PdfReaderApp).container

        setContent {
            val systemDark = isSystemInDarkTheme()
            var readerDarkOverride by remember { mutableStateOf<Boolean?>(null) }
            val effectiveDark = readerDarkOverride ?: systemDark

            PdfReaderTheme(darkTheme = effectiveDark) {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "splash") {
                    composable("splash") {
                        LeafSplashScreen(
                            onFinished = {
                                nav.navigate("library") {
                                    popUpTo("splash") { inclusive = true }
                                }
                            }
                        )
                    }
                    composable("library") {
                        LaunchedEffect(Unit) { readerDarkOverride = null }
                        val vm: LibraryViewModel = viewModel(
                            factory = AppViewModelFactory(container)
                        )
                        LibraryScreen(
                            vm = vm,
                            coverStore = container.coverStore,
                            onOpen = { id -> nav.navigate("reader/$id") }
                        )
                    }
                    composable(
                        route = "reader/{bookId}",
                        arguments = listOf(navArgument("bookId") { type = NavType.StringType })
                    ) { entry ->
                        val bookId = entry.arguments?.getString("bookId") ?: return@composable
                        val vm: ReaderViewModel = viewModel(
                            factory = AppViewModelFactory(container, bookId = bookId)
                        )
                        ReaderScreen(
                            vm = vm,
                            onBack = { nav.popBackStack() },
                            onDarkModeChanged = { readerDarkOverride = it }
                        )
                    }
                }
            }
        }
    }
}
