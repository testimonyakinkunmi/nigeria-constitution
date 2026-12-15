package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.aistudio.constitutionng.core.designsystem.theme.ConstitutionTheme
import com.aistudio.constitutionng.core.model.ReaderThemeMode
import com.aistudio.constitutionng.feature.home.BrowseChapterScreen
import com.aistudio.constitutionng.feature.home.HomeScreen
import com.aistudio.constitutionng.feature.reader.ReaderScreen
import com.aistudio.constitutionng.feature.saved.SavedScreen
import com.aistudio.constitutionng.feature.search.RightsScreen
import com.aistudio.constitutionng.feature.search.SearchScreen
import com.aistudio.constitutionng.feature.search.TimelineScreen
import com.example.navigation.AboutRoute
import com.example.navigation.BrowseChapterRoute
import com.example.navigation.HomeRoute
import com.example.navigation.ReaderRoute
import com.example.navigation.RightsRoute
import com.example.navigation.SavedRoute
import com.example.navigation.SearchRoute
import com.example.navigation.SettingsRoute
import com.example.navigation.TimelineRoute
import com.example.ui.AboutScreen
import com.example.ui.AppShellViewModel
import com.example.ui.FirstLaunchDisclaimerDialog
import com.example.ui.SettingsScreen
import dagger.hilt.android.AndroidEntryPoint

private data class TopLevelNavItem(
  val label: String,
  val route: Any,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

  @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      val widthSizeClass = calculateWindowSizeClass(this).widthSizeClass
      val shellViewModel: AppShellViewModel = hiltViewModel()
      val prefs by shellViewModel.preferences.collectAsStateWithLifecycle()

      val effectiveTheme =
        if (prefs.readerThemeMode == ReaderThemeMode.GOLD &&
          System.currentTimeMillis() >= prefs.goldThemeUnlockedUntilEpochMs
        ) {
          ReaderThemeMode.SYSTEM
        } else {
          prefs.readerThemeMode
        }

      // Deferred post-first-frame UMP + MobileAds init (runs only when online and after disclaimer)
      LaunchedEffect(prefs.disclaimerAccepted) {
        if (prefs.disclaimerAccepted) {
          shellViewModel.adController.initializePostFrameAndConsent(this@MainActivity)
        }
      }

      ConstitutionTheme(themeMode = effectiveTheme) {
        ConstitutionAppShell(
          widthSizeClass = widthSizeClass,
          shellViewModel = shellViewModel,
        )

        if (!prefs.disclaimerAccepted) {
          FirstLaunchDisclaimerDialog(
            onAccept = { shellViewModel.acceptDisclaimer() },
          )
        }
      }
    }
  }
}

@Composable
private fun ConstitutionAppShell(
  widthSizeClass: WindowWidthSizeClass,
  shellViewModel: AppShellViewModel,
) {
  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = backStackEntry?.destination

  val topLevelItems =
    listOf(
      TopLevelNavItem(
        label = "Home",
        route = HomeRoute,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home",
      ),
      TopLevelNavItem(
        label = "Rights",
        route = RightsRoute,
        selectedIcon = Icons.Filled.Gavel,
        unselectedIcon = Icons.Outlined.Gavel,
        testTag = "nav_rights",
      ),
      TopLevelNavItem(
        label = "Search",
        route = SearchRoute,
        selectedIcon = Icons.Filled.Search,
        unselectedIcon = Icons.Outlined.Search,
        testTag = "nav_search",
      ),
      TopLevelNavItem(
        label = "Saved",
        route = SavedRoute,
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_saved",
      ),
    )

  val showTopLevelChrome =
    currentDestination == null ||
      currentDestination.hasRoute<HomeRoute>() ||
      currentDestination.hasRoute<RightsRoute>() ||
      currentDestination.hasRoute<SearchRoute>() ||
      currentDestination.hasRoute<SavedRoute>()

  val useRail = widthSizeClass != WindowWidthSizeClass.Compact

  val navigateTopLevel: (Any) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    bottomBar = {
      if (showTopLevelChrome && !useRail) {
        NavigationBar {
          topLevelItems.forEach { item ->
            val selected = isTopLevelSelected(currentDestination, item.route)
            NavigationBarItem(
              selected = selected,
              onClick = { navigateTopLevel(item.route) },
              icon = {
                Icon(
                  imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                  contentDescription = item.label,
                )
              },
              label = { Text(item.label) },
              modifier = Modifier.testTag(item.testTag),
            )
          }
        }
      }
    },
  ) { innerPadding ->
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      if (showTopLevelChrome && useRail) {
        NavigationRail {
          topLevelItems.forEach { item ->
            val selected = isTopLevelSelected(currentDestination, item.route)
            NavigationRailItem(
              selected = selected,
              onClick = { navigateTopLevel(item.route) },
              icon = {
                Icon(
                  imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                  contentDescription = item.label,
                )
              },
              label = { Text(item.label) },
              modifier = Modifier.testTag(item.testTag),
            )
          }
        }
      }

      Box(modifier = Modifier.weight(1f).fillMaxSize()) {
        NavHost(
          navController = navController,
          startDestination = HomeRoute,
        ) {
          composable<HomeRoute> {
            HomeScreen(
              onOpenSection = { section -> navController.navigate(ReaderRoute(section)) },
              onOpenChapter = { chapter -> navController.navigate(BrowseChapterRoute(chapter)) },
              onOpenRights = { navigateTopLevel(RightsRoute) },
              onOpenTimeline = { navController.navigate(TimelineRoute) },
              onOpenSearch = { navigateTopLevel(SearchRoute) },
              onOpenSaved = { navigateTopLevel(SavedRoute) },
              onOpenSettings = { navController.navigate(SettingsRoute) },
              onOpenAbout = { navController.navigate(AboutRoute) },
            )
          }

          composable<BrowseChapterRoute> { entry ->
            val route = entry.toRoute<BrowseChapterRoute>()
            BrowseChapterScreen(
              chapter = route.chapter,
              adController = shellViewModel.adController,
              onBack = { navController.popBackStack() },
              onOpenSection = { section -> navController.navigate(ReaderRoute(section)) },
            )
          }

          composable<ReaderRoute> { entry ->
            val route = entry.toRoute<ReaderRoute>()
            ReaderScreen(
              sectionNumber = route.sectionNumber,
              adController = shellViewModel.adController,
              onNavigateBack = { navController.popBackStack() },
              onNavigateToSection = { nextSection ->
                navController.navigate(ReaderRoute(nextSection)) {
                  popUpTo(ReaderRoute(route.sectionNumber)) { inclusive = true }
                }
              },
            )
          }

          composable<RightsRoute> {
            RightsScreen(
              onOpenSection = { section -> navController.navigate(ReaderRoute(section)) },
            )
          }

          composable<SearchRoute> {
            SearchScreen(
              onOpenSection = { section -> navController.navigate(ReaderRoute(section)) },
              onOpenRightsTab = { navigateTopLevel(RightsRoute) },
            )
          }

          composable<SavedRoute> {
            SavedScreen(
              onOpenSection = { section -> navController.navigate(ReaderRoute(section)) },
            )
          }

          composable<TimelineRoute> {
            TimelineScreen(
              onBack = { navController.popBackStack() },
              onOpenSection = { section -> navController.navigate(ReaderRoute(section)) },
            )
          }

          composable<SettingsRoute> {
            SettingsScreen(
              onBack = { navController.popBackStack() },
              onOpenAbout = { navController.navigate(AboutRoute) },
              viewModel = shellViewModel,
            )
          }

          composable<AboutRoute> {
            AboutScreen(
              onBack = { navController.popBackStack() },
              onOpenTimeline = { navController.navigate(TimelineRoute) },
              viewModel = shellViewModel,
            )
          }
        }
      }
    }
  }
}

private fun isTopLevelSelected(
  destination: androidx.navigation.NavDestination?,
  route: Any,
): Boolean {
  if (destination == null) return route is HomeRoute
  return when (route) {
    is HomeRoute -> destination.hasRoute<HomeRoute>()
    is RightsRoute -> destination.hasRoute<RightsRoute>()
    is SearchRoute -> destination.hasRoute<SearchRoute>()
    is SavedRoute -> destination.hasRoute<SavedRoute>()
    else -> false
  }
}
