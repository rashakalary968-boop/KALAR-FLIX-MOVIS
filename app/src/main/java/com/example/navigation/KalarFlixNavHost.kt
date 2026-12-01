package com.example.navigation

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.AuthState
import com.example.di.AppContainer
import com.example.player.PlayerScreen
import com.example.player.PlayerViewModel
import com.example.ui.components.FloatingGlassBottomBar
import com.example.ui.components.KalarNavigationRail
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MoviesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SeriesScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.KalarFlixTheme
import com.example.ui.viewmodel.AccountViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.DetailViewModel
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.SearchViewModel

@Composable
fun KalarFlixApp(container: AppContainer) {
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.Factory(
            authRepository = container.authRepository,
            accountRepository = container.accountRepository,
            prefs = container.preferences
        )
    )

    val language by authViewModel.language.collectAsStateWithLifecycle()
    val authState by authViewModel.authState.collectAsStateWithLifecycle()

    KalarFlixTheme(language = language) {
        when (val state = authState) {
            is AuthState.CheckingSession -> SplashScreen()
            is AuthState.Unauthenticated, is AuthState.Blocked -> LoginScreen(viewModel = authViewModel)
            is AuthState.Authenticated -> AuthenticatedRoot(
                container = container,
                authViewModel = authViewModel,
                session = state.session
            )
        }
    }
}

@Composable
private fun AuthenticatedRoot(
    container: AppContainer,
    authViewModel: AuthViewModel,
    session: com.example.data.model.UserSession
) {
    val navController = rememberNavController()
    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(
            catalogRepository = container.catalogRepository,
            adRepository = container.adRepository,
            favoritesRepository = container.favoritesRepository,
            watchProgressRepository = container.watchProgressRepository,
            accountRepository = container.accountRepository,
            prefs = container.preferences
        )
    )
    val accountViewModel: AccountViewModel = viewModel(
        factory = AccountViewModel.Factory(
            accountRepository = container.accountRepository,
            prefs = container.preferences
        )
    )

    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }

    NavHost(
        navController = navController,
        startDestination = Routes.MAIN,
        enterTransition = { fadeIn(animationSpec = tween(220)) },
        exitTransition = { fadeOut(animationSpec = tween(180)) }
    ) {
        composable(Routes.MAIN) {
            if (currentTab != MainTab.HOME) {
                BackHandler { currentTab = MainTab.HOME }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp
                val bottomPad = if (useRail) PaddingValues(bottom = 16.dp) else PaddingValues(bottom = 96.dp)

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        KalarNavigationRail(
                            currentTab = currentTab,
                            onSelectTab = { currentTab = it }
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentTab) {
                            MainTab.HOME -> HomeScreen(
                                viewModel = homeViewModel,
                                onOpenMovie = { id -> navController.navigate(Routes.details(id)) },
                                onPlayMovie = { id, epId -> navController.navigate(Routes.player(id, epId)) },
                                onOpenSearch = { navController.navigate(Routes.SEARCH) },
                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                onOpenAccount = { currentTab = MainTab.ACCOUNT },
                                onSeeAllMovies = { currentTab = MainTab.MOVIES },
                                onSeeAllSeries = { currentTab = MainTab.SERIES },
                                bottomBarContentPadding = bottomPad
                            )
                            MainTab.MOVIES -> MoviesScreen(
                                viewModel = homeViewModel,
                                onOpenMovie = { id -> navController.navigate(Routes.details(id)) },
                                onPlayMovie = { id -> navController.navigate(Routes.player(id)) },
                                bottomBarContentPadding = bottomPad
                            )
                            MainTab.SERIES -> SeriesScreen(
                                viewModel = homeViewModel,
                                onOpenMovie = { id -> navController.navigate(Routes.details(id)) },
                                onPlayMovie = { id -> navController.navigate(Routes.player(id)) },
                                bottomBarContentPadding = bottomPad
                            )
                            MainTab.FAVORITES -> FavoritesScreen(
                                viewModel = homeViewModel,
                                onOpenMovie = { id -> navController.navigate(Routes.details(id)) },
                                bottomBarContentPadding = bottomPad
                            )
                            MainTab.ACCOUNT -> AccountScreen(
                                session = session,
                                accountViewModel = accountViewModel,
                                authViewModel = authViewModel,
                                onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                                bottomBarContentPadding = bottomPad
                            )
                        }

                        if (!useRail) {
                            FloatingGlassBottomBar(
                                currentTab = currentTab,
                                onSelectTab = { currentTab = it },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }

        composable(Routes.SEARCH) {
            val searchViewModel: SearchViewModel = viewModel(
                factory = SearchViewModel.Factory(
                    catalogRepository = container.catalogRepository,
                    prefs = container.preferences
                )
            )
            SearchScreen(
                viewModel = searchViewModel,
                onBack = { navController.popBackStack() },
                onOpenMovie = { id -> navController.navigate(Routes.details(id)) }
            )
        }

        composable(
            route = Routes.DETAILS,
            arguments = listOf(navArgument("movieId") { type = NavType.StringType })
        ) { backStackEntry ->
            val movieId = Uri.decode(backStackEntry.arguments?.getString("movieId").orEmpty())
            val detailViewModel: DetailViewModel = viewModel(
                key = "detail_$movieId",
                factory = DetailViewModel.Factory(
                    movieId = movieId,
                    catalogRepository = container.catalogRepository,
                    adRepository = container.adRepository,
                    favoritesRepository = container.favoritesRepository,
                    accountRepository = container.accountRepository,
                    prefs = container.preferences
                )
            )
            DetailScreen(
                viewModel = detailViewModel,
                onBack = { navController.popBackStack() },
                onPlay = { mId, epId, isTrailer ->
                    navController.navigate(Routes.player(mId, epId, isTrailer))
                },
                onOpenRelated = { relId ->
                    navController.navigate(Routes.details(relId))
                }
            )
        }

        composable(
            route = Routes.PLAYER,
            arguments = listOf(
                navArgument("movieId") { type = NavType.StringType },
                navArgument("episodeId") { type = NavType.StringType; defaultValue = "" },
                navArgument("trailer") { type = NavType.BoolType; defaultValue = false }
            )
        ) { backStackEntry ->
            val movieId = Uri.decode(backStackEntry.arguments?.getString("movieId").orEmpty())
            val rawEpisode = backStackEntry.arguments?.getString("episodeId").orEmpty()
            val episodeId = Uri.decode(rawEpisode).takeIf { it.isNotBlank() }
            val isTrailer = backStackEntry.arguments?.getBoolean("trailer") ?: false

            val playerViewModel: PlayerViewModel = viewModel(
                key = "player_${movieId}_${episodeId}_$isTrailer",
                factory = PlayerViewModel.Factory(
                    movieId = movieId,
                    episodeId = episodeId,
                    isTrailer = isTrailer,
                    catalogRepository = container.catalogRepository,
                    adRepository = container.adRepository,
                    watchProgressRepository = container.watchProgressRepository,
                    accountRepository = container.accountRepository,
                    prefs = container.preferences
                )
            )
            PlayerScreen(
                viewModel = playerViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.NOTIFICATIONS) {
            NotificationsScreen(
                viewModel = accountViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
