package com.sahithi.kinora

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sahithi.kinora.data.repo.Genre
import com.sahithi.kinora.data.repo.MediaItem
import com.sahithi.kinora.data.repo.MediaType
import com.sahithi.kinora.data.repo.PlaybackRequest
import com.sahithi.kinora.ui.components.Tab
import com.sahithi.kinora.ui.components.services
import com.sahithi.kinora.ui.details.DetailsScreen
import com.sahithi.kinora.ui.genre.GenreScreen
import com.sahithi.kinora.ui.home.HomeScreen
import com.sahithi.kinora.ui.mylist.MyListScreen
import com.sahithi.kinora.ui.player.PlayerScreen
import com.sahithi.kinora.ui.profiles.ProfilesScreen
import com.sahithi.kinora.ui.search.SearchScreen
import com.sahithi.kinora.ui.splash.SplashScreen
import com.sahithi.kinora.ui.theme.KinoraColors
import com.sahithi.kinora.ui.theme.KinoraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Full-screen, edge-to-edge TV experience
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        setContent {
            KinoraTheme {
                Box(Modifier.fillMaxSize().background(KinoraColors.Background)) {
                    KinoraNavHost()
                }
            }
        }
    }
}

private object Routes {
    const val SPLASH = "splash"
    const val PROFILES = "profiles"
    const val HOME = "home"
    const val SEARCH = "search"
    const val MY_LIST = "mylist"
    const val DETAILS = "details/{type}/{id}"
    const val GENRE = "genre/{type}/{id}/{name}"
    const val PLAYER = "player"

    fun details(item: MediaItem) = "details/${item.type.path}/${item.id}"
    fun genre(g: Genre) = "genre/${g.type.path}/${g.id}/${Uri.encode(g.name)}"
}

@Composable
private fun KinoraNavHost() {
    val nav = rememberNavController()
    val locator = services()
    val activeProfile by locator.library.activeProfile.collectAsState()

    val openDetails: (MediaItem) -> Unit = { nav.navigate(Routes.details(it)) }
    val play: (PlaybackRequest) -> Unit = {
        locator.pendingPlayback = it
        nav.navigate(Routes.PLAYER)
    }
    val openGenre: (Genre) -> Unit = { nav.navigate(Routes.genre(it)) }
    val switchProfile: () -> Unit = {
        nav.navigate(Routes.PROFILES) { popUpTo(0) { inclusive = true } }
    }
    val onTab: (Tab) -> Unit = { tab ->
        val route = when (tab) {
            Tab.HOME -> Routes.HOME
            Tab.SEARCH -> Routes.SEARCH
            Tab.MY_LIST -> Routes.MY_LIST
        }
        nav.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(navController = nav, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) {
            SplashScreen(onFinished = {
                nav.navigate(Routes.PROFILES) { popUpTo(Routes.SPLASH) { inclusive = true } }
            })
        }
        composable(Routes.PROFILES) {
            ProfilesScreen(onProfileChosen = {
                nav.navigate(Routes.HOME) { popUpTo(Routes.PROFILES) { inclusive = true } }
            })
        }
        composable(Routes.HOME) {
            RequireProfile(activeProfile != null, nav) {
                HomeScreen(onTab, switchProfile, openDetails, play, openGenre)
            }
        }
        composable(Routes.SEARCH) {
            RequireProfile(activeProfile != null, nav) { SearchScreen(onTab, switchProfile, openDetails) }
        }
        composable(Routes.MY_LIST) {
            RequireProfile(activeProfile != null, nav) { MyListScreen(onTab, switchProfile, openDetails) }
        }
        composable(
            Routes.DETAILS,
            arguments = listOf(navArgument("type") { type = NavType.StringType }, navArgument("id") { type = NavType.IntType }),
        ) { entry ->
            val type = MediaType.from(entry.arguments?.getString("type")) ?: MediaType.MOVIE
            val id = entry.arguments?.getInt("id") ?: 0
            RequireProfile(activeProfile != null, nav) { DetailsScreen(type, id, openDetails, play) }
        }
        composable(
            Routes.GENRE,
            arguments = listOf(
                navArgument("type") { type = NavType.StringType },
                navArgument("id") { type = NavType.IntType },
                navArgument("name") { type = NavType.StringType },
            ),
        ) { entry ->
            val genre = Genre(
                id = entry.arguments?.getInt("id") ?: 0,
                name = entry.arguments?.getString("name").orEmpty(),
                type = MediaType.from(entry.arguments?.getString("type")) ?: MediaType.MOVIE,
            )
            RequireProfile(activeProfile != null, nav) { GenreScreen(genre, openDetails) }
        }
        composable(Routes.PLAYER) {
            RequireProfile(activeProfile != null, nav) { PlayerScreen(onBack = { nav.popBackStack() }) }
        }
    }
}

/** Every launch must pass through profile selection (e.g. after the app process was killed). */
@Composable
private fun RequireProfile(hasProfile: Boolean, nav: NavHostController, content: @Composable () -> Unit) {
    if (hasProfile) content()
    else LaunchedEffect(Unit) { nav.navigate(Routes.PROFILES) { popUpTo(0) { inclusive = true } } }
}
