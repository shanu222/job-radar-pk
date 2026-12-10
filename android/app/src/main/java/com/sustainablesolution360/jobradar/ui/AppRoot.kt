package com.sustainablesolution360.jobradar.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sustainablesolution360.jobradar.AppLink
import com.sustainablesolution360.jobradar.data.AppContainer
import com.sustainablesolution360.jobradar.data.SessionState
import com.sustainablesolution360.jobradar.ui.screens.admin.AdminAuditScreen
import com.sustainablesolution360.jobradar.ui.screens.admin.AdminHomeScreen
import com.sustainablesolution360.jobradar.ui.screens.admin.AdminPaymentsScreen
import com.sustainablesolution360.jobradar.ui.screens.admin.AdminSettingsScreen
import com.sustainablesolution360.jobradar.ui.screens.admin.AdminSourcesScreen
import com.sustainablesolution360.jobradar.ui.screens.admin.AdminUsersScreen
import com.sustainablesolution360.jobradar.ui.screens.auth.AuthFlow
import com.sustainablesolution360.jobradar.ui.screens.auth.CompleteProfileScreen
import com.sustainablesolution360.jobradar.ui.screens.billing.BillingScreen
import com.sustainablesolution360.jobradar.ui.screens.browse.BrowseScreen
import com.sustainablesolution360.jobradar.ui.screens.deadlines.DeadlinesScreen
import com.sustainablesolution360.jobradar.ui.screens.home.HomeScreen
import com.sustainablesolution360.jobradar.ui.screens.home.MatchesScreen
import com.sustainablesolution360.jobradar.ui.screens.job.JobDetailScreen
import com.sustainablesolution360.jobradar.ui.screens.profile.AboutScreen
import com.sustainablesolution360.jobradar.ui.screens.profile.CvScreen
import com.sustainablesolution360.jobradar.ui.screens.profile.PreferencesScreen
import com.sustainablesolution360.jobradar.ui.screens.profile.ProfileScreen
import com.sustainablesolution360.jobradar.ui.screens.profile.SecurityScreen
import com.sustainablesolution360.jobradar.ui.screens.tracker.TrackerScreen
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

val LocalContainer = staticCompositionLocalOf<AppContainer> { error("No container") }

/** The signed-in user, observed so screens update when the admin changes the account. */
@Composable
fun currentUser(): com.sustainablesolution360.jobradar.data.model.User? {
    val s by LocalContainer.current.session.state.collectAsState()
    return (s as? SessionState.SignedIn)?.user
}

object Routes {
    const val HOME = "home"
    const val BROWSE = "browse?category={category}&q={q}"
    const val DEADLINES = "deadlines"
    const val TRACKER = "tracker"
    const val PROFILE = "profile"
    const val JOB = "job/{id}"
    const val MATCHES = "matches"
    const val BILLING = "billing"
    const val CV = "cv"
    const val PREFS = "preferences"
    const val SECURITY = "security"
    const val ABOUT = "about"
    const val ADMIN = "admin"
    const val ADMIN_PAYMENTS = "admin/payments"
    const val ADMIN_USERS = "admin/users"
    const val ADMIN_SETTINGS = "admin/settings"
    const val ADMIN_SOURCES = "admin/sources"
    const val ADMIN_AUDIT = "admin/audit"

    fun job(id: Int) = "job/$id"
    fun browse(category: String? = null, q: String? = null) = "browse?category=${category.orEmpty()}&q=${q.orEmpty()}"
}

private data class Tab(val route: String, val nav: String, val label: String, val icon: ImageVector, val selected: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, Routes.HOME, "Home", Icons.Outlined.Home, Icons.Filled.Home),
    Tab(Routes.BROWSE, Routes.browse(), "Jobs", Icons.Outlined.Search, Icons.Filled.Search),
    Tab(Routes.DEADLINES, Routes.DEADLINES, "Deadlines", Icons.Outlined.Event, Icons.Filled.Event),
    Tab(Routes.TRACKER, Routes.TRACKER, "Tracker", Icons.Outlined.Bookmarks, Icons.Filled.Bookmarks),
    Tab(Routes.PROFILE, Routes.PROFILE, "Profile", Icons.Outlined.Person, Icons.Filled.Person),
)

@Composable
fun AppRoot(pendingLink: StateFlow<AppLink?>, onLinkConsumed: () -> Unit) {
    val container = LocalContainer.current
    val state by container.session.state.collectAsState()

    androidx.compose.material3.Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    AnimatedContent(
        targetState = when (val s = state) {
            SessionState.Loading -> 0
            SessionState.SignedOut -> 1
            is SessionState.SignedIn -> if (s.user.country == null) 2 else 3
        },
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "root",
    ) { screen ->
        when (screen) {
            0 -> Box(Modifier.fillMaxSize())
            1 -> AuthFlow()
            2 -> CompleteProfileScreen()
            else -> MainApp(pendingLink, onLinkConsumed)
        }
    }
    }
}

fun NavController.goTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun MainApp(pendingLink: StateFlow<AppLink?>, onLinkConsumed: () -> Unit) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    val showBar = tabs.any { it.route == current }
    val link by pendingLink.collectAsState()

    AskNotificationPermission()

    LaunchedEffect(link) {
        when (val l = link) {
            is AppLink.JobLink -> nav.navigate(Routes.job(l.id))
            is AppLink.Tab -> when (l.route) {
                "browse" -> nav.goTab(Routes.browse())
                "deadlines" -> nav.goTab(Routes.DEADLINES)
                "tracker" -> nav.goTab(Routes.TRACKER)
                "matches" -> nav.navigate(Routes.MATCHES)
                else -> nav.goTab(Routes.HOME)
            }
            null -> return@LaunchedEffect
        }
        onLinkConsumed()
    }

    Scaffold(
        bottomBar = {
            AnimatedVisibility(showBar, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    tabs.forEach { tab ->
                        val selected = current == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { if (!selected) nav.goTab(tab.nav) },
                            icon = { Icon(if (selected) tab.selected else tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                        )
                    }
                }
            }
        },
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
            enterTransition = { slideInHorizontally { it / 6 } + fadeIn() },
            exitTransition = { fadeOut() },
            popEnterTransition = { fadeIn() },
            popExitTransition = { slideOutHorizontally { it / 6 } + fadeOut() },
        ) {
            composable(Routes.HOME, enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) { HomeScreen(nav) }
            composable(
                Routes.BROWSE,
                arguments = listOf(
                    navArgument("category") { type = NavType.StringType; defaultValue = "" },
                    navArgument("q") { type = NavType.StringType; defaultValue = "" },
                ),
                enterTransition = { fadeIn() }, exitTransition = { fadeOut() },
            ) { e -> BrowseScreen(nav, e.arguments?.getString("category").orEmpty(), e.arguments?.getString("q").orEmpty()) }
            composable(Routes.DEADLINES, enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) { DeadlinesScreen(nav) }
            composable(Routes.TRACKER, enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) { TrackerScreen(nav) }
            composable(Routes.PROFILE, enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) { ProfileScreen(nav) }
            composable(Routes.JOB, arguments = listOf(navArgument("id") { type = NavType.IntType })) { e ->
                JobDetailScreen(nav, e.arguments?.getInt("id") ?: 0)
            }
            composable(Routes.MATCHES) { MatchesScreen(nav) }
            composable(Routes.BILLING) { BillingScreen(nav) }
            composable(Routes.CV) { CvScreen(nav) }
            composable(Routes.PREFS) { PreferencesScreen(nav) }
            composable(Routes.SECURITY) { SecurityScreen(nav) }
            composable(Routes.ABOUT) { AboutScreen(nav) }
            composable(Routes.ADMIN) { AdminHomeScreen(nav) }
            composable(Routes.ADMIN_PAYMENTS) { AdminPaymentsScreen(nav) }
            composable(Routes.ADMIN_USERS) { AdminUsersScreen(nav) }
            composable(Routes.ADMIN_SETTINGS) { AdminSettingsScreen(nav) }
            composable(Routes.ADMIN_SOURCES) { AdminSourcesScreen(nav) }
            composable(Routes.ADMIN_AUDIT) { AdminAuditScreen(nav) }
        }
    }
}

@Composable
private fun AskNotificationPermission() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val container = LocalContainer.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        scope.launch { container.session.setNotifications(granted) }
    }
    LaunchedEffect(Unit) { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
}
