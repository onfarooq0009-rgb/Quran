package com.umarfarooq.quranbook

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

sealed interface Route {
    data object Home : Route
    data class Reader(val chapter: Int, val page: Int) : Route
    data object Bookmarks : Route
    data object Settings : Route
    data object ReadingSettings : Route
    data object AudioSettings : Route
    data object Notifications : Route
    data object About : Route
    data object Privacy : Route
    data object Player : Route
    data object Downloads : Route
    data object Prayer : Route
    data object Qibla : Route
    data object Duas : Route
    data object Names : Route
    data object Tasbih : Route
    data object Quotes : Route
}

@Composable
fun AppRoot(settings: AppSettings) {
    val ctx = LocalContext.current
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { Library.load(ctx) }
        delay(1300)
        ready = true
    }
    if (!ready) SplashScreen() else MainContent(settings)
}

@Composable
private fun MainContent(settings: AppSettings) {
    val stack = remember { mutableStateListOf<Route>(Route.Home) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val route = stack.last()

    fun go(r: Route) {
        stack.add(r)
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun openReader(ref: PageRef) = go(Route.Reader(ref.chapter, ref.page))

    fun play(surah: Int) {
        AudioController.play(surah)
        go(Route.Player)
    }

    BackHandler(enabled = stack.size > 1 || tab != 0) {
        if (stack.size > 1) back() else tab = 0
    }

    when (route) {
        Route.Home -> Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    0 -> HomeScreen(settings, ::openReader, ::go, { tab = it }, ::play)
                    1 -> QuranTab(::openReader, ::play)
                    2 -> AudioTab { go(Route.Player) }
                    else -> MoreTab(::go)
                }
            }
            MiniPlayer { go(Route.Player) }
            NavigationBar {
                listOf(
                    Triple("Home", Icons.Filled.Home, 0), Triple("Quran", Icons.Filled.MenuBook, 1),
                    Triple("Audio", Icons.Filled.Headphones, 2), Triple("More", Icons.Filled.MoreHoriz, 3),
                ).forEach { (label, icon, i) ->
                    NavigationBarItem(selected = tab == i, onClick = { tab = i }, icon = { Icon(icon, label) }, label = { Text(label) })
                }
            }
        }
        is Route.Reader -> key(route) {
            ReaderScreen(
                settings, PageRef(route.chapter, route.page), onBack = ::back,
                onOpenIndex = {
                    back()
                    tab = 1
                },
            )
        }
        Route.Bookmarks -> BookmarksScreen(settings, ::back, ::openReader)
        Route.Settings -> SettingsScreen(settings, ::back, ::go)
        Route.ReadingSettings -> ReadingSettingsScreen(settings, ::back)
        Route.AudioSettings -> AudioSettingsScreen(settings, ::back)
        Route.Notifications -> NotificationsScreen(settings, ::back)
        Route.About -> AboutScreen(::back)
        Route.Privacy -> PrivacyScreen(::back)
        Route.Player -> PlayerScreen(::back)
        Route.Downloads -> DownloadsScreen(::back)
        Route.Prayer -> PrayerTimesScreen(settings, ::back)
        Route.Qibla -> QiblaScreen(settings, ::back)
        Route.Duas -> DuaScreen(::back)
        Route.Names -> NamesScreen(::back)
        Route.Tasbih -> TasbihScreen(settings, ::back)
        Route.Quotes -> QuotesScreen(::back)
    }
}
