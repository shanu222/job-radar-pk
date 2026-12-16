package com.sustainablesolution360.jobradar.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Help
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.sustainablesolution360.jobradar.BuildConfig
import com.sustainablesolution360.jobradar.data.Dates
import com.sustainablesolution360.jobradar.ui.components.openInBrowser
import com.sustainablesolution360.jobradar.data.Reference
import com.sustainablesolution360.jobradar.data.ThemeMode
import com.sustainablesolution360.jobradar.ui.LocalContainer
import com.sustainablesolution360.jobradar.ui.Routes
import com.sustainablesolution360.jobradar.ui.currentUser
import com.sustainablesolution360.jobradar.ui.components.Avatar
import com.sustainablesolution360.jobradar.ui.components.SettingsGroup
import com.sustainablesolution360.jobradar.ui.components.SettingsRow
import com.sustainablesolution360.jobradar.ui.components.TabTitleBar
import com.sustainablesolution360.jobradar.ui.components.Tag
import com.sustainablesolution360.jobradar.ui.components.openPlayListing
import com.sustainablesolution360.jobradar.ui.components.openUrl
import com.sustainablesolution360.jobradar.ui.components.shareApp
import com.sustainablesolution360.jobradar.ui.theme.JR
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(nav: NavController) {
    val container = LocalContainer.current
    val user = currentUser() ?: return
    val theme by container.session.theme.collectAsState(initial = ThemeMode.System)
    val notify by container.session.notificationsEnabled.collectAsState(initial = true)
    val plan by container.plan.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var themeDialog by remember { mutableStateOf(false) }
    var signOutDialog by remember { mutableStateOf(false) }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val s = JR.signals

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = { TabTitleBar("Profile", scroll) },
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
            // Account card
            Surface(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, s.line),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(user.name ?: user.email, 52.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(user.name ?: user.firstName, style = MaterialTheme.typography.titleLarge)
                            Text(user.email, style = MaterialTheme.typography.bodyMedium, color = s.inkSoft)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row {
                        val a = user.access
                        when {
                            user.isAdmin -> Tag("Admin", color = MaterialTheme.colorScheme.primary, background = MaterialTheme.colorScheme.primaryContainer)
                            // Subscriptions switched off by the admin: no plan badge at all
                            !a.subscriptions -> Unit
                            a.active && a.reason == "paid" -> Tag("Pro until ${Dates.short(a.paidUntil ?: user.paidUntil)}", color = s.match, background = s.matchTint)
                            a.active -> Tag("Pro · free access", color = s.match, background = s.matchTint)
                            a.reason == "expired" -> Tag("Pro expired", color = s.alert, background = s.alertTint)
                            else -> Tag("Free plan")
                        }
                        Spacer(Modifier.width(6.dp))
                        Tag(listOfNotNull(Reference.countries[user.country], user.domicile?.let { Reference.provinces[it] }).joinToString(" · ").ifBlank { "Location not set" })
                    }
                }
            }

            SettingsGroup("Job search") {
                SettingsRow(
                    "My CV", if (user.hasCv) "${user.skills.orEmpty().size} skills · ${user.titles.orEmpty().take(2).joinToString()}" else "Upload to unlock matching",
                    Icons.Outlined.Description, onClick = { nav.navigate(Routes.CV) },
                )
                SettingsRow("Preferences & eligibility", "Skills, titles, job types, locations, domicile", Icons.Outlined.Tune, onClick = { nav.navigate(Routes.PREFS) })
                if (user.access.subscriptions) SettingsRow(
                    "Pro plan",
                    when {
                        user.access.active && user.access.reason == "play" -> if (user.access.willRenew == false) "Cancelled · active until ${Dates.short(user.access.paidUntil)}" else "Renews ${Dates.short(user.access.paidUntil)}"
                        user.access.active -> "Active"
                        plan?.globalFree == true -> "Free for everyone right now"
                        else -> "Subscribe with Google Play"
                    },
                    Icons.Outlined.WorkspacePremium, onClick = { nav.navigate(Routes.BILLING) },
                )
            }

            if (user.isAdmin) SettingsGroup("Admin") {
                SettingsRow("Admin panel", "Payments, users, pricing, job sources", Icons.Outlined.AdminPanelSettings, onClick = { nav.navigate(Routes.ADMIN) })
            }

            SettingsGroup("App") {
                SettingsRow(
                    "Deadline reminders", "Notify me before saved jobs close" + if (user.access.active) " and about new strong matches" else "",
                    Icons.Outlined.Notifications,
                    trailing = { Switch(notify, { scope.launch { container.session.setNotifications(it) } }) },
                    onClick = { scope.launch { container.session.setNotifications(!notify) } },
                )
                SettingsRow(
                    "Use JobRadar on the web", "Open your account in any browser — same jobs, CV and saved list",
                    Icons.AutoMirrored.Outlined.OpenInNew, onClick = { context.openInBrowser(BuildConfig.WEB_URL) },
                )
                SettingsRow("Theme", when (theme) { ThemeMode.System -> "System default"; ThemeMode.Light -> "Light"; ThemeMode.Dark -> "Dark" }, Icons.Outlined.DarkMode, onClick = { themeDialog = true })
                SettingsRow("Password & account", if (user.hasPassword) "Change password, delete account" else "Set a password, delete account", Icons.Outlined.Lock, onClick = { nav.navigate(Routes.SECURITY) })
            }

            SettingsGroup("More") {
                SettingsRow("Help & contact", "WhatsApp or email us", Icons.AutoMirrored.Outlined.Help, onClick = { nav.navigate(Routes.ABOUT) })
                SettingsRow("Rate JobRadar PK", null, Icons.Outlined.StarOutline, onClick = { context.openPlayListing() })
                SettingsRow("Share with a friend", null, Icons.Outlined.Share, onClick = { context.shareApp() })
                SettingsRow("Privacy policy", null, Icons.Outlined.Policy, trailing = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, tint = s.inkSoft) }, onClick = { context.openUrl("${BuildConfig.WEB_URL}/privacy") })
            }

            SettingsGroup(null) {
                SettingsRow("Sign out", null, Icons.AutoMirrored.Outlined.Logout, destructive = true, onClick = { signOutDialog = true })
            }
            Text(
                "JobRadar PK ${BuildConfig.VERSION_NAME} · Resilience Technologies Labs",
                style = MaterialTheme.typography.bodySmall, color = s.inkSoft,
                modifier = Modifier.fillMaxWidth().padding(24.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }

    if (themeDialog) AlertDialog(
        onDismissRequest = { themeDialog = false },
        title = { Text("Theme") },
        text = {
            Column {
                ThemeMode.entries.forEach { m ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.RadioButton(selected = theme == m, onClick = { scope.launch { container.session.setTheme(m) }; themeDialog = false })
                        Text(when (m) { ThemeMode.System -> "System default"; ThemeMode.Light -> "Light"; ThemeMode.Dark -> "Dark" })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { themeDialog = false }) { Text("Done") } },
    )

    if (signOutDialog) AlertDialog(
        onDismissRequest = { signOutDialog = false },
        title = { Text("Sign out?") },
        text = { Text("Your saved jobs stay in your account. Reminders on this phone stop until you sign in again.") },
        confirmButton = { TextButton(onClick = { signOutDialog = false; container.session.signOut() }) { Text("Sign out") } },
        dismissButton = { TextButton(onClick = { signOutDialog = false }) { Text("Cancel") } },
    )
}
