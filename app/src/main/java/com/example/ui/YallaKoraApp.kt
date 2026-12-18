package com.example.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.local.AppThemeMode
import com.example.data.local.PredictionsRepository
import com.example.data.local.SessionPreferences
import com.example.data.local.YallaKoraDatabase
import com.example.data.remote.FootballRepository
import com.example.ui.matches.MatchDetailsScreen
import com.example.ui.matches.MatchesScreen
import com.example.ui.matches.MatchesViewModel
import com.example.ui.news.NewsScreen
import com.example.ui.news.NewsViewModel
import com.example.ui.predictions.PredictionsScreen
import com.example.ui.predictions.PredictionsViewModel
import com.example.ui.theme.IceWhite
import com.example.ui.theme.InkDark
import com.example.ui.theme.LightBackground
import com.example.ui.theme.LightEmerald
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.PitchNavyCard
import com.example.ui.theme.PitchNavyDeep
import com.example.sync.LiveMatchSyncService
import com.example.sync.MatchNotificationHelper
import com.example.ui.theme.YallaKoraTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

const val ROUTE_MATCHES = "matches"
const val ROUTE_MATCH_DETAILS = "match_details"
const val ROUTE_NEWS = "news"
const val ROUTE_PREDICTIONS = "predictions"

private data class YallaNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private sealed interface ThemeLoadState {
    data object Loading : ThemeLoadState
    data object NeedsSelection : ThemeLoadState
    data class Selected(val mode: AppThemeMode) : ThemeLoadState
}

private class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val footballRepository = FootballRepository()
    private val database = YallaKoraDatabase.getInstance(appContext)
    val sessionPreferences = SessionPreferences(appContext)
    val predictionsRepository = PredictionsRepository(
        userDao = database.userDao(),
        predictionDao = database.predictionDao(),
        sessionPreferences = sessionPreferences
    )
}

@Composable
fun YallaKoraApp(
    onThemeChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val container = remember(context) { AppContainer(context) }
    val scope = rememberCoroutineScope()

    val themeLoadState by remember(container) {
        container.sessionPreferences.appThemeModeFlow.map { mode ->
            if (mode == null) ThemeLoadState.NeedsSelection else ThemeLoadState.Selected(mode)
        }
    }.collectAsStateWithLifecycle(initialValue = ThemeLoadState.Loading)

    val isDarkTheme = when (val state = themeLoadState) {
        is ThemeLoadState.Selected -> state.mode == AppThemeMode.DARK
        else -> true
    }

    onThemeChanged(isDarkTheme)

    YallaKoraTheme(darkTheme = isDarkTheme) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            when (themeLoadState) {
                ThemeLoadState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                }

                ThemeLoadState.NeedsSelection -> {
                    FirstLaunchThemePickerScreen(
                        onSelectTheme = { chosenMode ->
                            scope.launch {
                                container.sessionPreferences.setAppThemeMode(chosenMode)
                            }
                        }
                    )
                }

                is ThemeLoadState.Selected -> {
                    YallaKoraMainShell(
                        container = container,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = {
                            val next = if (isDarkTheme) AppThemeMode.LIGHT else AppThemeMode.DARK
                            scope.launch {
                                container.sessionPreferences.setAppThemeMode(next)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FirstLaunchThemePickerScreen(
    onSelectTheme: (AppThemeMode) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchNavyDeep)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.app_icon_k_logo_1797599080813),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(22.dp))
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.theme_picker_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = IceWhite,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.theme_picker_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IceWhite.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectTheme(AppThemeMode.DARK) }
                    .testTag("choose_dark_theme_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = PitchNavyCard),
                border = BorderStroke(2.dp, PitchEmerald)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = PitchNavyDeep
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.DarkMode,
                                contentDescription = stringResource(R.string.theme_dark_title),
                                tint = PitchEmerald
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.theme_dark_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = IceWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.theme_dark_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = IceWhite.copy(alpha = 0.75f)
                        )
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectTheme(AppThemeMode.LIGHT) }
                    .testTag("choose_light_theme_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(2.dp, LightEmerald)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = LightBackground
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.LightMode,
                                contentDescription = stringResource(R.string.theme_light_title),
                                tint = LightEmerald
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.theme_light_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = InkDark,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.theme_light_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkDark.copy(alpha = 0.72f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun YallaKoraMainShell(
    container: AppContainer,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val matchesViewModel: MatchesViewModel = viewModel(
        factory = MatchesViewModel.Factory(
            context = LocalContext.current,
            footballRepository = container.footballRepository,
            predictionsRepository = container.predictionsRepository,
            sessionPreferences = container.sessionPreferences
        )
    )
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val settings = container.sessionPreferences.notificationSettingsFlow.first()
        if (settings.enabled && MatchNotificationHelper.hasNotificationPermission(context)) {
            LiveMatchSyncService.start(context)
        }
    }
    val newsViewModel: NewsViewModel = viewModel(
        factory = NewsViewModel.Factory(container.footballRepository)
    )
    val predictionsViewModel: PredictionsViewModel = viewModel(
        factory = PredictionsViewModel.Factory(container.predictionsRepository, container.footballRepository)
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_MATCHES
    val showBottomOrRailNav = currentRoute != ROUTE_MATCH_DETAILS

    val selectedMatch by matchesViewModel.selectedMatch.collectAsStateWithLifecycle()
    val detailsState by matchesViewModel.detailsState.collectAsStateWithLifecycle()

    val navItems = listOf(
        YallaNavItem(
            route = ROUTE_MATCHES,
            labelRes = R.string.tab_matches,
            selectedIcon = Icons.Filled.SportsSoccer,
            unselectedIcon = Icons.Outlined.SportsSoccer,
            testTag = "nav_matches"
        ),
        YallaNavItem(
            route = ROUTE_NEWS,
            labelRes = R.string.tab_news,
            selectedIcon = Icons.Filled.Newspaper,
            unselectedIcon = Icons.Outlined.Newspaper,
            testTag = "nav_news"
        ),
        YallaNavItem(
            route = ROUTE_PREDICTIONS,
            labelRes = R.string.tab_predictions,
            selectedIcon = Icons.Filled.EmojiEvents,
            unselectedIcon = Icons.Outlined.EmojiEvents,
            testTag = "nav_predictions"
        )
    )

    val navigateToTopTab: (String) -> Unit = { targetRoute ->
        navController.navigate(targetRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail && showBottomOrRailNav) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail && showBottomOrRailNav) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_MATCHES,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_MATCHES) {
                        MatchesScreen(
                            viewModel = matchesViewModel,
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = onToggleTheme,
                            onOpenMatchDetails = { match ->
                                matchesViewModel.openMatchDetails(match)
                                navController.navigate(ROUTE_MATCH_DETAILS)
                            }
                        )
                    }
                    composable(ROUTE_MATCH_DETAILS) {
                        val match = selectedMatch
                        if (match != null) {
                            MatchDetailsScreen(
                                match = match,
                                detailsState = detailsState,
                                onBack = {
                                    matchesViewModel.closeMatchDetails()
                                    navController.popBackStack()
                                },
                                onRetry = matchesViewModel::reloadSelectedMatchDetails,
                                onPredictClick = {
                                    matchesViewModel.closeMatchDetails()
                                    navController.popBackStack()
                                    navigateToTopTab(ROUTE_PREDICTIONS)
                                }
                            )
                        }
                    }
                    composable(ROUTE_NEWS) {
                        NewsScreen(viewModel = newsViewModel)
                    }
                    composable(ROUTE_PREDICTIONS) {
                        PredictionsScreen(viewModel = predictionsViewModel)
                    }
                }
            }
        }
    }
}
