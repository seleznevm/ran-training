package com.example.ran_training

import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ran_training.domain.model.StimulusLanguage
import com.example.ran_training.domain.model.UserPreferences
import com.example.ran_training.domain.repository.PreferencesRepository
import com.example.ran_training.ui.UiTestTags
import com.example.ran_training.ui.history.HistoryScreen
import com.example.ran_training.ui.home.HomeScreen
import com.example.ran_training.ui.navigation.RanDestinations
import com.example.ran_training.ui.session.SessionScreen
import com.example.ran_training.ui.settings.SettingsScreen
import com.example.ran_training.ui.settings.UiPreferencesStore
import com.example.ran_training.ui.summary.SummaryScreen
import com.example.ran_training.ui.theme.RANtrainingTheme
import org.koin.compose.koinInject
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RanTrainerRoot()
        }
    }
}

@Composable
fun RanTrainerRoot() {
    val preferencesRepository: PreferencesRepository = koinInject()
    val uiPreferencesStore: UiPreferencesStore = koinInject()

    val prefs by preferencesRepository.observePreferences()
        .collectAsStateWithLifecycle(initialValue = UserPreferences())
    val uiPrefs by uiPreferencesStore.state.collectAsStateWithLifecycle()

    val darkTheme = prefs.darkThemeOverride ?: isSystemInDarkTheme()
    val baseContext = LocalContext.current
    val activityResultRegistryOwner = LocalActivityResultRegistryOwner.current
    val onBackPressedDispatcherOwner = LocalOnBackPressedDispatcherOwner.current

    val localizedConfig = remember(baseContext, prefs.language) {
        val locale = when (prefs.language) {
            StimulusLanguage.EN -> Locale.ENGLISH
            StimulusLanguage.RU -> Locale.forLanguageTag("ru")
        }
        Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
        }
    }

    val localizedResources = remember(baseContext, localizedConfig) {
        baseContext.createConfigurationContext(localizedConfig).resources
    }

    val localizedContext = remember(baseContext, localizedResources) {
        object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = localizedResources
        }
    }

    val providedLocals = buildList {
        add(LocalContext provides localizedContext)
        add(LocalConfiguration provides localizedConfig)
        add(LocalResources provides localizedResources)
        if (activityResultRegistryOwner != null) {
            add(LocalActivityResultRegistryOwner provides activityResultRegistryOwner)
        }
        if (onBackPressedDispatcherOwner != null) {
            add(LocalOnBackPressedDispatcherOwner provides onBackPressedDispatcherOwner)
        }
    }.toTypedArray()

    CompositionLocalProvider(*providedLocals) {
        RANtrainingTheme(
            darkTheme = darkTheme,
            increasedLineSpacing = uiPrefs.increasedLineSpacing
        ) {
            RanTrainerNavScaffold()
        }
    }
}

@Composable
private fun RanTrainerNavScaffold() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in setOf(
        RanDestinations.HOME,
        RanDestinations.HISTORY,
        RanDestinations.SETTINGS
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == RanDestinations.HOME,
                        onClick = {
                            navController.navigate(RanDestinations.HOME) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.GridView, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_home)) },
                        modifier = Modifier.testTag(UiTestTags.BottomNavHome)
                    )
                    NavigationBarItem(
                        selected = currentRoute == RanDestinations.HISTORY,
                        onClick = {
                            navController.navigate(RanDestinations.HISTORY) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_history)) },
                        modifier = Modifier.testTag(UiTestTags.BottomNavHistory)
                    )
                    NavigationBarItem(
                        selected = currentRoute == RanDestinations.SETTINGS,
                        onClick = {
                            navController.navigate(RanDestinations.SETTINGS) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_settings)) },
                        modifier = Modifier.testTag(UiTestTags.BottomNavSettings)
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = RanDestinations.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(RanDestinations.HOME) {
                HomeScreen(
                    onStartTraining = {
                        navController.navigate(RanDestinations.SESSION)
                    }
                )
            }

            composable(RanDestinations.SESSION) {
                SessionScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToSummary = { sessionId ->
                        navController.navigate(RanDestinations.summaryRoute(sessionId)) {
                            popUpTo(RanDestinations.SESSION) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = RanDestinations.SUMMARY_ROUTE,
                arguments = listOf(navArgument(RanDestinations.SUMMARY_ARG_ID) { type = NavType.LongType })
            ) { entry ->
                val sessionId = entry.arguments?.getLong(RanDestinations.SUMMARY_ARG_ID) ?: 0L
                SummaryScreen(
                    sessionId = sessionId,
                    onRepeatSameMatrix = {
                        navController.navigate(RanDestinations.SESSION) {
                            popUpTo(RanDestinations.HOME) { inclusive = false }
                        }
                    },
                    onNewMatrix = {
                        navController.navigate(RanDestinations.SESSION) {
                            popUpTo(RanDestinations.HOME) { inclusive = false }
                        }
                    },
                    onGoHome = {
                        navController.navigate(RanDestinations.HOME) {
                            popUpTo(RanDestinations.HOME) { inclusive = true }
                        }
                    }
                )
            }

            composable(RanDestinations.HISTORY) {
                HistoryScreen(
                    onOpenSummary = { sessionId ->
                        navController.navigate(RanDestinations.summaryRoute(sessionId))
                    }
                )
            }

            composable(RanDestinations.SETTINGS) {
                SettingsScreen()
            }
        }
    }
}
