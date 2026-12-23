package com.yourapp.pdfreader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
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
import com.yourapp.pdfreader.ui.theme.PdfReaderTheme
import kotlinx.coroutines.delay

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

@Composable
private fun LeafSplashScreen(onFinished: () -> Unit) {
    val drawProgress = remember { Animatable(0f) }
    val crossProgress = remember { Animatable(0f) }
    val dotAlpha = remember { Animatable(0f) }
    val screenAlpha = remember { Animatable(1f) }

    val wordPath = remember { buildLeafScriptPath() }
    val crossPath = remember { buildFCrossPath() }
    val wordMeasure = remember { PathMeasure().apply { setPath(wordPath, false) } }
    val crossMeasure = remember { PathMeasure().apply { setPath(crossPath, false) } }

    LaunchedEffect(Unit) {
        drawProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1750, easing = FastOutSlowInEasing)
        )
        crossProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
        dotAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 280)
        )
        delay(550)
        screenAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 360)
        )
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF111113))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val virtualW = 400f
            val virtualH = 170f
            val scale = minOf(size.width * 0.72f / virtualW, size.height * 0.25f / virtualH)
            val tx = (size.width - virtualW * scale) / 2f
            val ty = (size.height - virtualH * scale) / 2f

            val segment = Path()
            val crossSegment = Path()

            wordMeasure.getSegment(0f, wordMeasure.length * drawProgress.value, segment, true)
            crossMeasure.getSegment(0f, crossMeasure.length * crossProgress.value, crossSegment, true)

            val alpha = screenAlpha.value
            val inkColor = Color(0xFFF7F7F5).copy(alpha = alpha)
            val glowColor = Color(0xFFFFFFFF).copy(alpha = alpha * 0.16f)
            val accentColor = Color(0xFFFF6B00).copy(alpha = alpha * dotAlpha.value)

            val strokeWidth = 9.5f
            val glowWidth = 22f

            withTransform({
                translate(left = tx, top = ty)
                scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            }) {
                drawPath(
                    path = segment,
                    color = glowColor,
                    style = Stroke(width = glowWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = segment,
                    color = inkColor,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                if (crossProgress.value > 0f) {
                    drawPath(
                        path = crossSegment,
                        color = glowColor,
                        style = Stroke(width = glowWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = crossSegment,
                        color = inkColor,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                if (dotAlpha.value > 0f) {
                    drawCircle(
                        color = accentColor.copy(alpha = accentColor.alpha * 0.25f),
                        radius = 12f,
                        center = Offset(358f, 114f)
                    )
                    drawCircle(
                        color = accentColor,
                        radius = 5.5f,
                        center = Offset(358f, 114f)
                    )
                }
            }
        }
    }
}

private fun buildLeafScriptPath(): Path = Path().apply {
    moveTo(32f, 116f)
    cubicTo(62f, 108f, 94f, 64f, 96f, 34f)
    cubicTo(97f, 16f, 76f, 14f, 70f, 34f)
    cubicTo(62f, 62f, 60f, 100f, 74f, 116f)
    cubicTo(84f, 126f, 104f, 116f, 118f, 100f)

    cubicTo(140f, 88f, 162f, 72f, 158f, 62f)
    cubicTo(154f, 52f, 128f, 56f, 120f, 78f)
    cubicTo(112f, 100f, 124f, 122f, 148f, 120f)
    cubicTo(164f, 119f, 180f, 106f, 194f, 88f)

    cubicTo(208f, 68f, 232f, 58f, 244f, 68f)
    cubicTo(222f, 56f, 192f, 72f, 188f, 96f)
    cubicTo(185f, 114f, 200f, 124f, 218f, 118f)
    cubicTo(234f, 112f, 246f, 92f, 248f, 72f)
    cubicTo(246f, 98f, 246f, 118f, 260f, 120f)
    cubicTo(274f, 122f, 290f, 106f, 300f, 86f)

    cubicTo(318f, 58f, 340f, 30f, 338f, 20f)
    cubicTo(336f, 12f, 318f, 18f, 312f, 40f)
    cubicTo(304f, 72f, 302f, 116f, 296f, 146f)
    cubicTo(293f, 158f, 278f, 156f, 276f, 144f)
}

private fun buildFCrossPath(): Path = Path().apply {
    moveTo(286f, 76f)
    cubicTo(306f, 74f, 326f, 72f, 346f, 72f)
}
