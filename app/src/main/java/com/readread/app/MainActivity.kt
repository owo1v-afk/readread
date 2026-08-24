package com.readread.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.readread.app.data.Store
import com.readread.app.ui.BottomBar
import com.readread.app.ui.LibraryScreen
import com.readread.app.ui.QuotesScreen
import com.readread.app.ui.ReaderScreen
import com.readread.app.ui.ReadReadTheme
import com.readread.app.ui.SettingsScreen
import com.readread.app.ui.StatsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = Store.get(applicationContext)
        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) store.flush()
        })
        setContent {
            ReadReadRoot(store)
        }
    }
}

@Composable
fun ReadReadRoot(store: Store) {
    val data by store.data.collectAsStateWithLifecycle()
    val sysDark = isSystemInDarkTheme()
    val dark = when (data.settings.themeMode) {
        "dark" -> true
        "light" -> false
        else -> sysDark
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? ComponentActivity ?: return@SideEffect
            val ctrl = WindowCompat.getInsetsController(activity.window, view)
            ctrl.isAppearanceLightStatusBars = !dark
            ctrl.isAppearanceLightNavigationBars = !dark
        }
    }

    ReadReadTheme(dark = dark) {
        MainScaffold(store)
    }
}

@Composable
fun MainScaffold(store: Store) {
    val c = com.readread.app.ui.appColors()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var readerBookId by rememberSaveable { mutableStateOf<String?>(null) }
    var readerChapter by rememberSaveable { mutableIntStateOf(-1) }

    fun closeReader() {
        readerChapter = -1
        readerBookId = null
    }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(260)) { w -> dir * w / 4 } +
                    fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(260)) { w -> -dir * w / 4 } +
                        fadeOut(tween(180)))
            },
            label = "tabs"
        ) { t ->
            when (t) {
                0 -> LibraryScreen(store) { id ->
                    readerChapter = -1
                    readerBookId = id
                }
                1 -> QuotesScreen(store) { id, ch ->
                    readerChapter = ch
                    readerBookId = id
                }
                2 -> StatsScreen(store) { id ->
                    readerChapter = -1
                    readerBookId = id
                }
                else -> SettingsScreen(store)
            }
        }

        BottomBar(visible = readerBookId == null, selected = tab, onSelect = { tab = it })

        AnimatedContent(
            targetState = readerBookId,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = tween(240))) togetherWith
                    (fadeOut(tween(180)) + scaleOut(targetScale = 0.98f, animationSpec = tween(200)))
            },
            label = "reader"
        ) { id ->
            if (id != null) {
                ReaderScreen(
                    store = store,
                    bookId = id,
                    startChapter = readerChapter.takeIf { it >= 0 },
                    onClose = { closeReader() }
                )
            } else {
                Box(Modifier.fillMaxSize())
            }
        }

        androidx.activity.compose.BackHandler(enabled = true) {
            when {
                readerBookId != null -> closeReader()
                tab != 0 -> tab = 0
            }
        }
    }
}
