package com.sustainablesolution360.jobradar.ui.screens.billing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.revenuecat.purchases.Package
import com.revenuecat.purchases.PackageType
import com.sustainablesolution360.jobradar.BuildConfig
import com.sustainablesolution360.jobradar.data.Billing
import com.sustainablesolution360.jobradar.data.Dates
import com.sustainablesolution360.jobradar.data.model.User
import com.sustainablesolution360.jobradar.ui.LocalContainer
import com.sustainablesolution360.jobradar.ui.Routes
import com.sustainablesolution360.jobradar.ui.currentUser
import com.sustainablesolution360.jobradar.ui.components.BackTopBar
import com.sustainablesolution360.jobradar.ui.components.Banner
import com.sustainablesolution360.jobradar.ui.components.BannerTone
import com.sustainablesolution360.jobradar.ui.components.findActivity
import com.sustainablesolution360.jobradar.ui.components.openUrl
import com.sustainablesolution360.jobradar.ui.components.toast
import com.sustainablesolution360.jobradar.ui.components.userMessage
import com.sustainablesolution360.jobradar.ui.components.whatsappSupport
import com.sustainablesolution360.jobradar.ui.theme.JR
import kotlinx.coroutines.launch

private fun Package.label(): String = when (packageType) {
    PackageType.MONTHLY -> "Monthly"
    PackageType.THREE_MONTH -> "3 months"
    PackageType.SIX_MONTH -> "6 months"
    PackageType.ANNUAL -> "Yearly"
    PackageType.WEEKLY -> "Weekly"
    PackageType.LIFETIME -> "Lifetime"
    else -> product.title.substringBefore(" (").ifBlank { identifier }
}

private fun Package.per(): String = when (packageType) {
    PackageType.MONTHLY -> "/ month"
    PackageType.THREE_MONTH -> "/ 3 months"
    PackageType.SIX_MONTH -> "/ 6 months"
    PackageType.ANNUAL -> "/ year"
    PackageType.WEEKLY -> "/ week"
    else -> ""
}

private fun String.toReadable(): String {
    val m = Regex("P(\\d+)([DWMY])").find(this) ?: return this
    val n = m.groupValues[1].toInt()
    val unit = when (m.groupValues[2]) { "D" -> "day"; "W" -> "week"; "M" -> "month"; else -> "year" }
    return "$n $unit${if (n == 1) "" else "s"}"
}

/** A free trial or intro price, if the Play base plan has one. */
private fun Package.offerNote(): String? {
    val opt = product.defaultOption ?: return null
    opt.freePhase?.let { return "Free for ${it.billingPeriod.iso8601.toReadable()}, then ${product.price.formatted}" }
    opt.introPhase?.let { return "${it.price.formatted} for ${it.billingPeriod.iso8601.toReadable()}, then ${product.price.formatted}" }
    return null
}

@Composable
fun BillingScreen(nav: NavController) {
    val container = LocalContainer.current
    val user = currentUser() ?: return
    val plan by container.plan.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var packages by remember { mutableStateOf<List<Package>?>(null) }
    var selected by remember { mutableStateOf<Package?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val billing = container.billing

    // Admin switched subscriptions off: there is nothing to sell, so leave this screen
    if (!user.access.subscriptions) {
        LaunchedEffect(Unit) { nav.popBackStack() }
        return
    }

    LaunchedEffect(Unit) {
        container.refreshPlan()
        container.syncBilling()
        val list = runCatching { billing.packages() }.getOrElse { error = it.userMessage(); emptyList() }
        packages = list
        selected = list.firstOrNull { it.packageType == PackageType.MONTHLY } ?: list.firstOrNull()
    }

    Scaffold(topBar = { BackTopBar("JobRadar Pro", onBack = { nav.popBackStack() }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            PlanCard(user)
            Spacer(Modifier.height(16.dp))
            val a = user.access
            val list = packages
            when {
                a.active && a.reason == "free_for_all" || (plan?.globalFree == true && !a.active) ->
                    Banner("CV matching is free for everyone right now.", tone = BannerTone.Good, action = "Upload CV", onAction = { nav.navigate(Routes.CV) })
                a.active && a.reason == "play" -> {
                    Banner(
                        if (a.willRenew == false) "Your subscription is cancelled. Pro stays active until ${Dates.full(a.paidUntil)}."
                        else "Subscribed through Google Play. Renews on ${Dates.full(a.paidUntil)}. Pro also works on the website.",
                        tone = BannerTone.Good,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = { context.openUrl(Billing.manageUrl(context.packageName)) }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                        Text("Manage or cancel on Google Play")
                    }
                }
                a.active -> Banner(
                    when (a.reason) {
                        "admin" -> "You’re an admin, so Pro is always on."
                        "paid" -> "Pro is active until ${Dates.full(a.paidUntil)}."
                        else -> "Your account has free Pro access."
                    },
                    tone = BannerTone.Good,
                )
                !billing.enabled -> Banner("Subscriptions will be available here soon.")
                list == null -> Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) { CircularProgressIndicator() }
                list.isEmpty() -> Banner(
                    error ?: "Subscriptions couldn’t be loaded from Google Play. Check your connection and that the Play Store app is signed in.",
                    tone = BannerTone.Warn,
                )
                else -> {
                    Text(if (a.reason == "expired") "Renew JobRadar Pro" else "Choose your plan", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    list.forEach { p -> PackageRow(p, selected?.identifier == p.identifier) { selected = p } }
                    error?.let { Spacer(Modifier.height(8.dp)); Banner(it, tone = BannerTone.Bad) }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        enabled = !busy && selected != null,
                        onClick = {
                            val activity = context.findActivity() ?: return@Button
                            val pkg = selected ?: return@Button
                            busy = true; error = null
                            scope.launch {
                                when (val r = billing.purchase(activity, pkg)) {
                                    Billing.Outcome.Success -> {
                                        runCatching { container.api.syncBilling() }.onSuccess { container.session.updateUser(it) }
                                        context.toast("Welcome to JobRadar Pro!")
                                    }
                                    Billing.Outcome.Cancelled -> Unit
                                    is Billing.Outcome.Failed -> error = r.message
                                }
                                busy = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        else Text(selected?.let { "Subscribe · ${it.product.price.formatted} ${it.per()}" } ?: "Subscribe")
                    }
                    Text(
                        "Billed to your Google Play account and renews automatically until you cancel. Cancel any time in Google Play → Payments & subscriptions; Pro stays on until the end of the period you paid for. Works on the JobRadar PK website with this same account.",
                        style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    )
                }
            }
            if (billing.enabled && a.reason != "admin") {
                TextButton(
                    enabled = !busy,
                    onClick = {
                        busy = true
                        scope.launch {
                            val ok = runCatching { billing.restore() }.getOrDefault(false)
                            runCatching { container.api.syncBilling() }.onSuccess { container.session.updateUser(it) }
                            context.toast(if (ok) "Purchase restored — Pro is active" else "No JobRadar Pro subscription found on this Google account")
                            busy = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) { Text("Restore purchase") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                TextButton(onClick = { context.openUrl("${BuildConfig.WEB_URL}/privacy") }) { Text("Privacy policy") }
                TextButton(onClick = { context.whatsappSupport() }) { Text("Help") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PackageRow(p: Package, selected: Boolean, onSelect: () -> Unit) {
    Surface(
        onClick = onSelect,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else JR.signals.line),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = onSelect)
            Column(Modifier.weight(1f)) {
                Text(p.label(), style = MaterialTheme.typography.titleMedium)
                p.offerNote()?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = JR.signals.match) }
            }
            Text(p.product.price.formatted, style = MaterialTheme.typography.titleMedium)
            Text(" ${p.per()}", style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft, modifier = Modifier.padding(end = 8.dp))
        }
    }
}

@Composable
private fun PlanCard(user: User) {
    Surface(shape = MaterialTheme.shapes.large, color = JR.signals.hero) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text("JobRadar Pro", style = MaterialTheme.typography.titleMedium, color = JR.signals.onHero.copy(alpha = 0.8f))
            Text("Let your CV find the jobs", style = MaterialTheme.typography.headlineSmall, color = JR.signals.onHero)
            Spacer(Modifier.height(10.dp))
            listOf(
                "Upload your CV — skills and experience read automatically",
                "Match score on every job, best matches first",
                "Google Jobs searches built from your CV (LinkedIn, Indeed, Rozee)",
                "AI fit check and cover letter for any job",
                "Alerts for new strong matches",
                "Works in the app and on the website",
            ).forEach {
                Row(Modifier.padding(vertical = 3.dp)) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(18.dp).padding(top = 2.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = JR.signals.onHero)
                }
            }
            if (user.access.active) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Active", style = MaterialTheme.typography.labelLarge, color = JR.signals.onHero,
                    modifier = Modifier.background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}
