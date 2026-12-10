package com.sustainablesolution360.jobradar.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sustainablesolution360.jobradar.data.Dates
import com.sustainablesolution360.jobradar.data.model.AdminOverview
import com.sustainablesolution360.jobradar.data.model.AdminSettings
import com.sustainablesolution360.jobradar.data.model.AdminUser
import com.sustainablesolution360.jobradar.data.model.AuditEntry
import com.sustainablesolution360.jobradar.data.model.Payment
import com.sustainablesolution360.jobradar.data.model.SourceInfo
import com.sustainablesolution360.jobradar.data.patchOf
import com.sustainablesolution360.jobradar.ui.LocalContainer
import com.sustainablesolution360.jobradar.ui.Routes
import com.sustainablesolution360.jobradar.ui.components.AppTextField
import com.sustainablesolution360.jobradar.ui.components.BackTopBar
import com.sustainablesolution360.jobradar.ui.components.Banner
import com.sustainablesolution360.jobradar.ui.components.BannerTone
import com.sustainablesolution360.jobradar.ui.components.CenteredLoader
import com.sustainablesolution360.jobradar.ui.components.EmptyState
import com.sustainablesolution360.jobradar.ui.components.ErrorState
import com.sustainablesolution360.jobradar.ui.components.Load
import com.sustainablesolution360.jobradar.ui.components.SettingsGroup
import com.sustainablesolution360.jobradar.ui.components.SettingsRow
import com.sustainablesolution360.jobradar.ui.components.StatTile
import com.sustainablesolution360.jobradar.ui.components.Tag
import com.sustainablesolution360.jobradar.ui.components.toFailed
import com.sustainablesolution360.jobradar.ui.components.toast
import com.sustainablesolution360.jobradar.ui.components.userMessage
import com.sustainablesolution360.jobradar.ui.theme.JR
import kotlinx.coroutines.launch

/** Loads data with pull-to-refresh; `key` changes force a reload. */
@Composable
private fun <T> rememberLoad(key: Any?, fetch: suspend () -> T): Pair<Load<T>, () -> Unit> {
    var state by remember { mutableStateOf<Load<T>>(Load.Loading) }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(key, tick) {
        if (state !is Load.Ready) state = Load.Loading
        state = runCatching { fetch() }.fold({ Load.Ready(it) }, { it.toFailed() })
    }
    return state to { tick++ }
}

// ── Overview ────────────────────────────────────────────────────────────────

@Composable
fun AdminHomeScreen(nav: NavController) {
    val container = LocalContainer.current
    val (state, reload) = rememberLoad(Unit) { container.api.adminOverview() }
    Scaffold(topBar = { BackTopBar("Admin panel", onBack = { nav.popBackStack() }, subtitle = "Changes apply to the website and app instantly") }) { pad ->
        PullToRefreshBox(isRefreshing = false, onRefresh = reload, modifier = Modifier.padding(pad).fillMaxSize()) {
            when (state) {
                Load.Loading -> CenteredLoader()
                is Load.Failed -> ErrorState(state, reload)
                is Load.Ready -> OverviewBody(state.data, nav)
            }
        }
    }
}

@Composable
private fun OverviewBody(o: AdminOverview, nav: NavController) {
    val s = JR.signals
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
        if (o.globalFree) Banner("Free-for-everyone is ON — nobody is charged for Pro.", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), tone = BannerTone.Warn)
        if (!o.email) Banner("Email is not configured — users can’t receive codes or payment emails.", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), tone = BannerTone.Bad)
        Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("Rs ${"%,d".format(o.payments.revenueMonth)}", "Revenue this month", Modifier.weight(1f), accent = s.match)
            StatTile("Rs ${"%,d".format(o.payments.revenueTotal)}", "Revenue all time", Modifier.weight(1f))
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("${o.users.users}", "Users (+${o.users.newWeek} this week)", Modifier.weight(1f))
            StatTile("${o.users.paying}", "Paying now", Modifier.weight(1f))
            StatTile("${o.users.withCv}", "With CV", Modifier.weight(1f))
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("%,d".format(o.jobs.jobs), "Jobs in database", Modifier.weight(1f))
            StatTile("%,d".format(o.jobs.jobsToday), "Added in 24h", Modifier.weight(1f))
            StatTile(if (o.ai) "On" else "Off", "AI tools", Modifier.weight(1f), accent = if (o.ai) s.match else s.danger)
        }
        Spacer(Modifier.height(8.dp))
        SettingsGroup("Manage") {
            SettingsRow(
                "Payments", "Approve or reject Easypaisa / JazzCash / bank payments", Icons.Outlined.Payments,
                trailing = { if (o.payments.pending > 0) Badge { Text("${o.payments.pending}") } },
                onClick = { nav.navigate(Routes.ADMIN_PAYMENTS) },
            )
            SettingsRow("Users", "Free access, add days, suspend, make admin", Icons.Outlined.Group, onClick = { nav.navigate(Routes.ADMIN_USERS) })
            SettingsRow("Pricing & payment accounts", "Price, plan days, wallet numbers, free-for-all", Icons.Outlined.Settings, onClick = { nav.navigate(Routes.ADMIN_SETTINGS) })
            SettingsRow("Job sources", "Last fetch per source, run now", Icons.Outlined.Storage, onClick = { nav.navigate(Routes.ADMIN_SOURCES) })
            SettingsRow("Audit log", "Every admin action", Icons.Outlined.History, onClick = { nav.navigate(Routes.ADMIN_AUDIT) })
        }
        Text(
            "AI provider keys and email (Resend) settings are managed on the website admin panel.",
            style = MaterialTheme.typography.bodySmall, color = s.inkSoft, modifier = Modifier.padding(20.dp),
        )
    }
}

// ── Payments ────────────────────────────────────────────────────────────────

@Composable
fun AdminPaymentsScreen(nav: NavController) {
    val container = LocalContainer.current
    val statuses = listOf("pending" to "Pending", "approved" to "Approved", "rejected" to "Rejected")
    var tab by remember { mutableIntStateOf(0) }
    val (state, reload) = rememberLoad(tab) { container.api.adminPayments(statuses[tab].first) }
    var reviewing by remember { mutableStateOf<Pair<Payment, Boolean>?>(null) }
    var viewing by remember { mutableStateOf<Payment?>(null) }

    Scaffold(topBar = { BackTopBar("Payments", onBack = { nav.popBackStack() }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                statuses.forEachIndexed { i, (_, label) -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label) }) }
            }
            PullToRefreshBox(isRefreshing = false, onRefresh = reload, modifier = Modifier.fillMaxSize()) {
                when (state) {
                    Load.Loading -> CenteredLoader()
                    is Load.Failed -> ErrorState(state, reload)
                    is Load.Ready -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (state.data.isEmpty()) item { EmptyState(Icons.AutoMirrored.Outlined.ReceiptLong, "No ${statuses[tab].second.lowercase()} payments", "New submissions appear here and are emailed to you.") }
                        items(state.data, key = { it.id }) { p ->
                            PaymentCard(p, onScreenshot = { viewing = p }, onApprove = { reviewing = p to true }, onReject = { reviewing = p to false })
                        }
                    }
                }
            }
        }
    }

    viewing?.let { p ->
        ModalBottomSheet(onDismissRequest = { viewing = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.navigationBarsPadding().padding(16.dp)) {
                Text("Screenshot · TID ${p.txnId}", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Screenshot(p.id, Modifier.fillMaxWidth().heightIn(max = 560.dp), ContentScale.Fit)
            }
        }
    }

    reviewing?.let { (p, approve) ->
        ReviewDialog(p, approve, onDismiss = { reviewing = null }, onDone = { reviewing = null; reload() })
    }
}

@Composable
private fun Screenshot(paymentId: Int, modifier: Modifier, scale: ContentScale) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val req = remember(paymentId) {
        ImageRequest.Builder(context)
            .data(container.api.screenshotUrl(paymentId))
            .addHeader("Authorization", "Bearer ${container.session.token}")
            .memoryCacheKey("pay$paymentId").diskCacheKey("pay$paymentId")
            .crossfade(true).build()
    }
    AsyncImage(model = req, contentDescription = "Payment screenshot", contentScale = scale, modifier = modifier.clip(MaterialTheme.shapes.small))
}

@Composable
private fun PaymentCard(p: Payment, onScreenshot: () -> Unit, onApprove: () -> Unit, onReject: () -> Unit) {
    val s = JR.signals
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, s.line)) {
        Column(Modifier.padding(14.dp)) {
            Row {
                Screenshot(p.id, Modifier.size(76.dp).clickable(onClick = onScreenshot), ContentScale.Crop)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Rs ${p.amount ?: 0} · ${p.method.replaceFirstChar { it.uppercase() }}", style = MaterialTheme.typography.titleMedium)
                    Text(p.name ?: p.email.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                    Text(p.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = s.inkSoft)
                    Text("TID ${p.txnId} · from ${p.senderNumber.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = s.inkSoft)
                    Text("${Dates.ago(p.createdAt)}" + if ((p.approvedBefore ?: 0) > 0) " · ${p.approvedBefore} earlier approved" else " · first payment", style = MaterialTheme.typography.labelSmall, color = s.inkSoft)
                }
            }
            p.adminNote?.takeIf { it.isNotBlank() }?.let { Text("Note: $it", style = MaterialTheme.typography.bodySmall, color = s.inkSoft, modifier = Modifier.padding(top = 8.dp)) }
            if (p.status == "pending") {
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onReject, modifier = Modifier.weight(1f), border = BorderStroke(1.dp, s.danger)) { Text("Reject", color = s.danger) }
                    Button(onClick = onApprove, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = s.match)) { Text("Approve") }
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Tag(
                    if (p.status == "approved") "Approved ${p.daysGranted?.let { "· $it days " } ?: ""}· ${Dates.short(p.reviewedAt)}" else "Rejected · ${Dates.short(p.reviewedAt)}",
                    color = if (p.status == "approved") s.match else s.danger, background = if (p.status == "approved") s.matchTint else s.dangerTint,
                )
            }
        }
    }
}

@Composable
private fun ReviewDialog(p: Payment, approve: Boolean, onDismiss: () -> Unit, onDone: () -> Unit) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val plan = container.plan.value
    var days by remember { mutableStateOf((plan?.planDays ?: 30).toString()) }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (approve) "Approve payment?" else "Reject payment?") },
        text = {
            Column {
                Text(
                    if (approve) "Check that TID ${p.txnId} for Rs ${p.amount} is in your ${p.method} account first. The user is emailed when you approve."
                    else "The user is emailed with your note.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(12.dp))
                if (approve) { AppTextField(days, { days = it.filter(Char::isDigit).take(4) }, "Days to add", keyboardType = KeyboardType.Number); Spacer(Modifier.height(8.dp)) }
                AppTextField(note, { note = it }, if (approve) "Note (optional)" else "Reason (shown to the user)", singleLine = false)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    try {
                        container.api.reviewPayment(p.id, approve, note, days.toIntOrNull())
                        context.toast(if (approve) "Approved — ${days} days added" else "Rejected")
                        onDone()
                    } catch (e: Exception) { error = e.userMessage() } finally { busy = false }
                }
            }) { Text(if (approve) "Approve" else "Reject", color = if (approve) JR.signals.match else JR.signals.danger) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ── Users ───────────────────────────────────────────────────────────────────

@Composable
fun AdminUsersScreen(nav: NavController) {
    val container = LocalContainer.current
    var q by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<String?>(null) }
    var debounced by remember { mutableStateOf("") }
    LaunchedEffect(q) { kotlinx.coroutines.delay(350); debounced = q }
    val (state, reload) = rememberLoad(debounced to filter) { container.api.adminUsers(debounced, filter, 1) }
    var selected by remember { mutableStateOf<AdminUser?>(null) }
    val filters = listOf(null to "All", "paying" to "Paying", "free" to "Free access", "admins" to "Admins", "disabled" to "Suspended", "unverified" to "Unverified")

    Scaffold(topBar = { BackTopBar("Users", onBack = { nav.popBackStack() }, subtitle = (state as? Load.Ready)?.data?.total?.let { "$it users" }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            AppTextField(q, { q = it }, "Search by name or email", modifier = Modifier.padding(horizontal = 16.dp), leading = { Icon(Icons.Outlined.Search, null) })
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { (k, v) -> FilterChip(filter == k, { filter = k }, label = { Text(v) }) }
            }
            PullToRefreshBox(isRefreshing = false, onRefresh = reload, modifier = Modifier.fillMaxSize()) {
                when (state) {
                    Load.Loading -> CenteredLoader()
                    is Load.Failed -> ErrorState(state, reload)
                    is Load.Ready -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                        if (state.data.users.isEmpty()) item { EmptyState(Icons.Outlined.Group, "No users found", "Try another search or filter.") }
                        items(state.data.users, key = { it.id }) { u ->
                            ListItem(
                                headlineContent = { Text(u.name ?: u.email) },
                                supportingContent = { Text(u.email + " · joined " + Dates.short(u.createdAt), color = JR.signals.inkSoft) },
                                trailingContent = { UserBadge(u) },
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
                                modifier = Modifier.clickable { selected = u },
                            )
                            HorizontalDivider(color = JR.signals.line, modifier = Modifier.padding(start = 16.dp))
                        }
                    }
                }
            }
        }
    }
    selected?.let { u -> UserSheet(u, onDismiss = { selected = null }, onChanged = { selected = null; reload() }) }
}

private fun AdminUser.paidActive() = Dates.parseInstant(paidUntil)?.isAfter(java.time.Instant.now()) == true

@Composable
private fun UserBadge(u: AdminUser) {
    val s = JR.signals
    when {
        u.disabled == true -> Tag("Suspended", color = s.danger, background = s.dangerTint)
        u.role == "admin" -> Tag("Admin", color = MaterialTheme.colorScheme.primary, background = MaterialTheme.colorScheme.primaryContainer)
        u.isFree == true -> Tag("Free", color = s.match, background = s.matchTint)
        u.paidActive() -> Tag("Pro", color = s.match, background = s.matchTint)
        u.emailVerified == false -> Tag("Unverified", color = s.alert, background = s.alertTint)
        else -> Unit
    }
}

@Composable
private fun UserSheet(u: AdminUser, onDismiss: () -> Unit, onChanged: () -> Unit) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val me = container.session.user?.id == u.id

    fun patch(msg: String, vararg pairs: Pair<String, Any?>) {
        busy = true
        scope.launch {
            try { container.api.adminPatchUser(u.id, patchOf(*pairs)); context.toast(msg); onChanged() }
            catch (e: Exception) { context.toast(e.userMessage()) } finally { busy = false }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState())) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(u.name ?: u.email, style = MaterialTheme.typography.titleLarge)
                Text(u.email, style = MaterialTheme.typography.bodyMedium, color = JR.signals.inkSoft)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserBadge(u)
                    Tag(if (u.google == true) "Google sign-in" else "Email sign-in")
                    Tag(if (u.hasCv == true) "Has CV" else "No CV")
                    u.paidUntil?.let { Tag("Paid until ${Dates.short(it)}") }
                    u.lastLogin?.let { Tag("Last seen ${Dates.ago(it)}") }
                }
                if (busy) { Spacer(Modifier.height(10.dp)); androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth()) }
            }
            Spacer(Modifier.height(8.dp))
            AdminAction("Add ${container.plan.value?.planDays ?: 30} days of Pro", Icons.Outlined.CheckCircle) { patch("Days added", "extend_days" to (container.plan.value?.planDays ?: 30)) }
            AdminAction(if (u.isFree == true) "Remove free access" else "Give free Pro access", Icons.Outlined.CheckCircle) { patch("Updated", "is_free" to (u.isFree != true)) }
            if (u.emailVerified == false) AdminAction("Mark email as verified", Icons.Outlined.CheckCircle) { patch("Verified", "email_verified" to true) }
            AdminAction("Sign out on all devices", Icons.Outlined.History) { patch("Signed out everywhere", "logout_everywhere" to true) }
            if (!me) {
                AdminAction(if (u.role == "admin") "Remove admin role" else "Make admin", Icons.Outlined.Settings) { patch("Role changed", "role" to if (u.role == "admin") "user" else "admin") }
                AdminAction(if (u.disabled == true) "Unsuspend account" else "Suspend account", Icons.Outlined.Close, danger = u.disabled != true) { patch("Updated", "disabled" to (u.disabled != true)) }
                AdminAction("Delete user", Icons.Outlined.Close, danger = true) { confirmDelete = true }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete ${u.email}?") },
        text = { Text("Their CV, saved jobs and payment records are deleted permanently.") },
        confirmButton = {
            TextButton(onClick = {
                confirmDelete = false
                scope.launch {
                    try { container.api.adminDeleteUser(u.id); context.toast("User deleted"); onChanged() }
                    catch (e: Exception) { context.toast(e.userMessage()) }
                }
            }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
    )
}

@Composable
private fun AdminAction(title: String, icon: ImageVector, danger: Boolean = false, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title, color = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface) },
        leadingContent = { Icon(icon, null, tint = if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) },
        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

// ── Settings ────────────────────────────────────────────────────────────────

@Composable
fun AdminSettingsScreen(nav: NavController) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (state, reload) = rememberLoad(Unit) { container.api.adminSettings() }
    var form by remember { mutableStateOf<AdminSettings?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state) { if (state is Load.Ready && form == null) form = state.data }

    Scaffold(topBar = {
        BackTopBar("Pricing & payments", onBack = { nav.popBackStack() }) {
            TextButton(enabled = form != null && !busy, onClick = {
                val f = form ?: return@TextButton
                busy = true; error = null
                scope.launch {
                    try {
                        form = container.api.adminSaveSettings(f)
                        container.refreshPlan()
                        context.toast("Saved — live on the website and app")
                    } catch (e: Exception) { error = e.userMessage() } finally { busy = false }
                }
            }) { if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Save") }
        }
    }) { pad ->
        val f = form
        when {
            state is Load.Failed -> Box(Modifier.padding(pad)) { ErrorState(state, reload) }
            f == null -> CenteredLoader(Modifier.padding(pad))
            else -> Column(Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
                error?.let { Banner(it, tone = BannerTone.Bad); Spacer(Modifier.height(12.dp)) }
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, JR.signals.line)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Free for everyone", style = MaterialTheme.typography.titleMedium)
                            Text("Everyone gets CV matching and AI tools without paying", style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft)
                        }
                        Switch(f.globalFree, { form = f.copy(globalFree = it) })
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppTextField(f.pricePkr.toString(), { v -> v.filter(Char::isDigit).take(7).toIntOrNull()?.let { form = f.copy(pricePkr = it) } ?: run { if (v.isEmpty()) form = f.copy(pricePkr = 0) } }, "Price (Rs)", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                    AppTextField(f.planDays.toString(), { v -> v.filter(Char::isDigit).take(4).toIntOrNull()?.let { form = f.copy(planDays = it) } }, "Plan days", keyboardType = KeyboardType.Number, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                AppTextField(f.aiDailyLimit.toString(), { v -> v.filter(Char::isDigit).take(4).toIntOrNull()?.let { form = f.copy(aiDailyLimit = it) } }, "AI uses per user per day", keyboardType = KeyboardType.Number)
                Head("Easypaisa")
                AppTextField(f.easypaisa.title, { form = f.copy(easypaisa = f.easypaisa.copy(title = it)) }, "Account title")
                Spacer(Modifier.height(8.dp))
                AppTextField(f.easypaisa.number, { form = f.copy(easypaisa = f.easypaisa.copy(number = it)) }, "Number", keyboardType = KeyboardType.Phone)
                Head("JazzCash")
                AppTextField(f.jazzcash.title, { form = f.copy(jazzcash = f.jazzcash.copy(title = it)) }, "Account title")
                Spacer(Modifier.height(8.dp))
                AppTextField(f.jazzcash.number, { form = f.copy(jazzcash = f.jazzcash.copy(number = it)) }, "Number", keyboardType = KeyboardType.Phone)
                Head("Bank transfer")
                AppTextField(f.bank.bank, { form = f.copy(bank = f.bank.copy(bank = it)) }, "Bank")
                Spacer(Modifier.height(8.dp))
                AppTextField(f.bank.title, { form = f.copy(bank = f.bank.copy(title = it)) }, "Account title")
                Spacer(Modifier.height(8.dp))
                AppTextField(f.bank.accountNumber, { form = f.copy(bank = f.bank.copy(accountNumber = it)) }, "Account number")
                Spacer(Modifier.height(8.dp))
                AppTextField(f.bank.iban, { form = f.copy(bank = f.bank.copy(iban = it)) }, "IBAN")
                Spacer(Modifier.height(8.dp))
                AppTextField(f.bank.branch, { form = f.copy(bank = f.bank.copy(branch = it)) }, "Branch")
                Head("Instructions shown on the payment page")
                AppTextField(f.paymentInstructions, { form = f.copy(paymentInstructions = it.take(1000)) }, "Optional note", singleLine = false, minLines = 3)
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun Head(t: String) {
    Text(t, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 20.dp, bottom = 8.dp))
}

// ── Sources ─────────────────────────────────────────────────────────────────

@Composable
fun AdminSourcesScreen(nav: NavController) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val (state, reload) = rememberLoad(Unit) { container.api.adminSources() }
    var running by remember { mutableStateOf<String?>(null) }

    fun run(label: String, block: suspend () -> Unit) {
        running = label
        scope.launch {
            try { block(); context.toast("$label finished"); reload() }
            catch (e: Exception) { context.toast(e.userMessage()) } finally { running = null }
        }
    }

    Scaffold(topBar = { BackTopBar("Job sources", onBack = { nav.popBackStack() }) }) { pad ->
        PullToRefreshBox(isRefreshing = false, onRefresh = reload, modifier = Modifier.padding(pad).fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(enabled = running == null, onClick = { run("Fetching jobs") { container.api.adminIngest() } }, modifier = Modifier.weight(1f)) {
                            if (running == "Fetching jobs") CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Fetch jobs now")
                        }
                        OutlinedButton(enabled = running == null, onClick = { run("Reminders") { container.api.adminReminders() } }, modifier = Modifier.weight(1f)) {
                            if (running == "Reminders") CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Send reminders")
                        }
                    }
                    Text("Fetching runs automatically every 3 hours and can take a few minutes.", style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft, modifier = Modifier.padding(top = 6.dp))
                }
                when (state) {
                    Load.Loading -> item { CenteredLoader(Modifier.height(200.dp)) }
                    is Load.Failed -> item { ErrorState(state, reload) }
                    is Load.Ready -> items(state.data, key = { it.name }) { SourceRow(it) }
                }
            }
        }
    }
}

@Composable
private fun SourceRow(src: SourceInfo) {
    val s = JR.signals
    val last = src.last
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, s.line)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(src.label ?: src.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                when {
                    !src.enabled -> Tag("Off")
                    last?.error != null -> Tag("Error", color = s.danger, background = s.dangerTint)
                    (last?.fetched ?: 0) == 0 -> Tag("0 rows", color = s.alert, background = s.alertTint)
                    else -> Tag("OK", color = s.match, background = s.matchTint)
                }
            }
            if (last != null) {
                Text("Fetched ${last.fetched ?: 0} · saved ${last.upserted ?: 0} · ${Dates.ago(last.ranAt)}", style = MaterialTheme.typography.bodySmall, color = s.inkSoft)
                last.error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = s.danger, maxLines = 3) }
            } else Text("Not run yet", style = MaterialTheme.typography.bodySmall, color = s.inkSoft)
        }
    }
}

// ── Audit ───────────────────────────────────────────────────────────────────

@Composable
fun AdminAuditScreen(nav: NavController) {
    val container = LocalContainer.current
    val (state, reload) = rememberLoad(Unit) { container.api.adminAudit() }
    Scaffold(topBar = { BackTopBar("Audit log", onBack = { nav.popBackStack() }) }) { pad ->
        PullToRefreshBox(isRefreshing = false, onRefresh = reload, modifier = Modifier.padding(pad).fillMaxSize()) {
            when (state) {
                Load.Loading -> CenteredLoader()
                is Load.Failed -> ErrorState(state, reload)
                is Load.Ready -> LazyColumn(Modifier.fillMaxSize()) {
                    if (state.data.isEmpty()) item { EmptyState(Icons.Outlined.History, "No admin actions yet", "Every change made in the admin panel is recorded here.") }
                    items(state.data, key = { it.id }) { AuditRow(it) }
                }
            }
        }
    }
}

@Composable
private fun AuditRow(e: AuditEntry) {
    ListItem(
        headlineContent = { Text(e.action.replace('.', ' ').replaceFirstChar { it.uppercase() } + (e.target?.let { " · $it" } ?: "")) },
        supportingContent = {
            Text(
                listOfNotNull(e.admin, Dates.ago(e.createdAt), e.detail?.toString()?.take(140)).joinToString(" · "),
                color = JR.signals.inkSoft, maxLines = 3,
            )
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
    )
    HorizontalDivider(color = JR.signals.line, modifier = Modifier.padding(start = 16.dp))
}

