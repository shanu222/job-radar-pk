package com.sustainablesolution360.jobradar.ui.screens.profile

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.sustainablesolution360.jobradar.BuildConfig
import com.sustainablesolution360.jobradar.data.ApiException
import com.sustainablesolution360.jobradar.data.Reference
import com.sustainablesolution360.jobradar.data.patchOf
import com.sustainablesolution360.jobradar.ui.LocalContainer
import com.sustainablesolution360.jobradar.ui.Routes
import com.sustainablesolution360.jobradar.ui.currentUser
import com.sustainablesolution360.jobradar.ui.components.AppTextField
import com.sustainablesolution360.jobradar.ui.components.BackTopBar
import com.sustainablesolution360.jobradar.ui.components.Banner
import com.sustainablesolution360.jobradar.ui.components.BannerTone
import com.sustainablesolution360.jobradar.ui.components.ChipsEditor
import com.sustainablesolution360.jobradar.ui.components.PasswordField
import com.sustainablesolution360.jobradar.ui.components.PickerField
import com.sustainablesolution360.jobradar.ui.components.SettingsGroup
import com.sustainablesolution360.jobradar.ui.components.SettingsRow
import com.sustainablesolution360.jobradar.ui.components.Tag
import com.sustainablesolution360.jobradar.ui.components.emailSupport
import com.sustainablesolution360.jobradar.ui.components.openUrl
import com.sustainablesolution360.jobradar.ui.components.toast
import com.sustainablesolution360.jobradar.ui.components.userMessage
import com.sustainablesolution360.jobradar.ui.components.whatsappSupport
import com.sustainablesolution360.jobradar.ui.theme.JR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ── CV upload ───────────────────────────────────────────────────────────────

@Composable
fun CvScreen(nav: NavController) {
    val container = LocalContainer.current
    val user = currentUser() ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf<String?>(null) }
    val active = user.access.active

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true; error = null; done = null
        scope.launch {
            try {
                val (name, mime, bytes) = withContext(Dispatchers.IO) {
                    val cr = context.contentResolver
                    val name = cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "cv.pdf"
                    Triple(name, cr.getType(uri) ?: "application/pdf", cr.openInputStream(uri)!!.use { it.readBytes() })
                }
                if (bytes.size > 5 * 1024 * 1024) { error = "This file is over 5 MB. Upload a smaller PDF or DOCX."; return@launch }
                val r = container.api.uploadCv(name, mime, bytes)
                container.session.updateUser(r.user)
                done = buildString {
                    append("Found ${r.extracted?.skills?.size ?: r.user.skills.orEmpty().size} skills")
                    r.extracted?.experienceYears?.let { append(" and $it years of experience") }
                    append(". ")
                    append(if (r.searching) "We’re searching LinkedIn, Indeed and Rozee for jobs that fit — matches will update in a minute." else "Your matches are ready.")
                }
            } catch (e: ApiException) {
                if (e.paymentRequired) nav.navigate(Routes.BILLING) else error = e.message
            } catch (e: Exception) { error = e.userMessage() } finally { busy = false }
        }
    }

    Scaffold(topBar = { BackTopBar("My CV", onBack = { nav.popBackStack() }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, JR.signals.line)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.UploadFile, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(10.dp))
                    Text(if (user.hasCv) "Update your CV" else "Upload your CV", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "PDF, DOCX or TXT up to 5 MB. We read your skills, job titles and experience — the file itself isn’t shared with employers.",
                        style = MaterialTheme.typography.bodyMedium, color = JR.signals.inkSoft, textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    if (busy) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text("Reading your CV…", style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft, modifier = Modifier.padding(top = 8.dp))
                    } else Button(onClick = {
                        if (!active) nav.navigate(Routes.BILLING)
                        else picker.launch(arrayOf("application/pdf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "text/plain"))
                    }) { Text(if (active) "Choose file" else "Get JobRadar Pro") }
                }
            }
            done?.let { Spacer(Modifier.height(12.dp)); Banner(it, tone = BannerTone.Good, action = "See matches", onAction = { nav.navigate(Routes.MATCHES) }) }
            error?.let { Spacer(Modifier.height(12.dp)); Banner(it, tone = BannerTone.Bad) }
            if (user.hasCv) {
                Spacer(Modifier.height(20.dp))
                if (!user.titles.isNullOrEmpty()) {
                    Text("Job titles we found", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { user.titles.forEach { Tag(it) } }
                    Spacer(Modifier.height(16.dp))
                }
                Text("Skills (${user.skills.orEmpty().size})", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { user.skills.orEmpty().forEach { Tag(it) } }
                user.experienceYears?.let { Text("Experience: $it years", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp)) }
                TextButton(onClick = { nav.navigate(Routes.PREFS) }, modifier = Modifier.padding(top = 8.dp)) { Text("Edit skills and titles") }
            }
        }
    }
}

// ── Preferences ─────────────────────────────────────────────────────────────

@Composable
fun PreferencesScreen(nav: NavController) {
    val container = LocalContainer.current
    val user = currentUser() ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(user.name.orEmpty()) }
    var skills by remember { mutableStateOf(user.skills.orEmpty()) }
    var titles by remember { mutableStateOf(user.titles.orEmpty()) }
    var locations by remember { mutableStateOf(user.prefLocations.orEmpty()) }
    var categories by remember { mutableStateOf(user.prefCategories.orEmpty().toSet()) }
    var experience by remember { mutableStateOf(user.experienceYears?.toString().orEmpty()) }
    var alerts by remember { mutableStateOf(user.emailAlerts != false) }
    var country by remember { mutableStateOf(user.country ?: "PK") }
    var domicile by remember { mutableStateOf(user.domicile) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = {
        BackTopBar("Preferences", onBack = { nav.popBackStack() }) {
            TextButton(enabled = !busy, onClick = {
                if (country == "PK" && domicile == null) { error = "Choose your domicile province"; return@TextButton }
                busy = true; error = null
                scope.launch {
                    try {
                        val r = container.api.updateMe(
                            patchOf(
                                "name" to name.trim(), "skills" to skills, "titles" to titles.take(10), "pref_locations" to locations.take(20),
                                "pref_categories" to categories.toList(), "experience_years" to experience.toIntOrNull(),
                                "email_alerts" to alerts, "country" to country, "domicile" to if (country == "PK") domicile else null,
                            ),
                        )
                        container.session.updateUser(r.user)
                        context.toast(if (r.searching) "Saved — searching for new matches" else "Saved")
                        nav.popBackStack()
                    } catch (e: Exception) { error = e.userMessage() } finally { busy = false }
                }
            }) { if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Save") }
        }
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
            error?.let { Banner(it, tone = BannerTone.Bad); Spacer(Modifier.height(12.dp)) }
            AppTextField(name, { name = it }, "Full name")
            Spacer(Modifier.height(20.dp))
            ChipsEditor("Job titles you want", titles, { titles = it }, "Add a title, e.g. Civil Engineer", max = 10)
            Spacer(Modifier.height(20.dp))
            ChipsEditor("Skills", skills, { skills = it }, "Add a skill, e.g. AutoCAD")
            Spacer(Modifier.height(20.dp))
            AppTextField(experience, { experience = it.filter(Char::isDigit).take(2) }, "Years of experience", keyboardType = KeyboardType.Number)
            Spacer(Modifier.height(20.dp))
            Text("Job types", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Reference.categories.forEach { (k, v) ->
                    FilterChip(k in categories, { categories = if (k in categories) categories - k else categories + k }, label = { Text(v) })
                }
            }
            Spacer(Modifier.height(20.dp))
            ChipsEditor("Preferred cities", locations, { locations = it }, "Add a city, e.g. Islamabad or Remote", max = 20)
            Spacer(Modifier.height(20.dp))
            Text("Eligibility", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            PickerField("Country you live in", country, Reference.countries, { country = it }, searchable = true)
            if (country == "PK") {
                Spacer(Modifier.height(10.dp))
                PickerField("Domicile province", domicile, Reference.provinces, { domicile = it })
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Email alerts", style = MaterialTheme.typography.titleSmall)
                    Text("Daily email with jobs closing soon and new matches", style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft)
                }
                Switch(alerts, { alerts = it })
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

// ── Password & account ──────────────────────────────────────────────────────

@Composable
fun SecurityScreen(nav: NavController) {
    val container = LocalContainer.current
    val user = currentUser() ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var deleteStep by remember { mutableStateOf(0) } // 0 none, 1 confirm, 2 code
    var sentTo by remember { mutableStateOf<String?>(null) }
    var code by remember { mutableStateOf("") }
    var delError by remember { mutableStateOf<String?>(null) }

    Scaffold(topBar = { BackTopBar("Password & account", onBack = { nav.popBackStack() }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(if (user.hasPassword) "Change password" else "Set a password", style = MaterialTheme.typography.titleMedium)
            Text(
                if (user.hasPassword) "Changing it signs you out on every other device." else "You sign in with Google. A password lets you sign in with email too.",
                style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft,
            )
            Spacer(Modifier.height(12.dp))
            if (user.hasPassword) { PasswordField(current, { current = it }, "Current password", imeAction = androidx.compose.ui.text.input.ImeAction.Next); Spacer(Modifier.height(10.dp)) }
            PasswordField(next, { next = it }, "New password", supporting = "At least 8 characters, with letters and numbers")
            error?.let { Spacer(Modifier.height(10.dp)); Banner(it, tone = BannerTone.Bad) }
            Spacer(Modifier.height(12.dp))
            Button(
                enabled = !busy && next.length >= 8,
                onClick = {
                    busy = true; error = null
                    scope.launch {
                        try {
                            val r = container.api.changePassword(if (user.hasPassword) current else null, next)
                            if (r.token != null && r.user != null) container.session.signIn(r.token, r.user)
                            current = ""; next = ""
                            context.toast("Password updated")
                        } catch (e: Exception) { error = e.userMessage() } finally { busy = false }
                    }
                },
            ) { Text("Update password") }

            Spacer(Modifier.height(36.dp))
            Text("Delete account", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
            Text(
                "Permanently deletes your account, CV, saved jobs and payment records. This can’t be undone.",
                style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft,
            )
            Spacer(Modifier.height(10.dp))
            androidx.compose.material3.OutlinedButton(
                onClick = { deleteStep = 1; delError = null },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            ) { Text("Delete my account", color = MaterialTheme.colorScheme.error) }
        }
    }

    if (deleteStep == 1) AlertDialog(
        onDismissRequest = { deleteStep = 0 },
        title = { Text("Delete your account?") },
        text = {
            Column {
                Text("We’ll email a 6-digit code to ${user.email} to confirm it’s you.")
                delError?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch {
                    try { sentTo = container.api.requestDelete().sentTo; deleteStep = 2; delError = null }
                    catch (e: Exception) { delError = e.userMessage() }
                }
            }) { Text("Email me a code", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = { deleteStep = 0 }) { Text("Cancel") } },
    )
    if (deleteStep == 2) AlertDialog(
        onDismissRequest = { deleteStep = 0 },
        title = { Text("Enter the code") },
        text = {
            Column {
                Text("Sent to ${sentTo ?: user.email}.")
                Spacer(Modifier.height(10.dp))
                AppTextField(code, { code = it.filter(Char::isDigit).take(6) }, "6-digit code", keyboardType = KeyboardType.NumberPassword)
                delError?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
            }
        },
        confirmButton = {
            TextButton(enabled = code.length == 6, onClick = {
                scope.launch {
                    try { container.api.confirmDelete(code); deleteStep = 0; container.session.signOut(); context.toast("Your account has been deleted") }
                    catch (e: Exception) { delError = e.userMessage() }
                }
            }) { Text("Delete forever", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = { deleteStep = 0 }) { Text("Cancel") } },
    )
}

// ── Help & about ────────────────────────────────────────────────────────────

@Composable
fun AboutScreen(nav: NavController) {
    val context = LocalContext.current
    val subscriptions = currentUser()?.access?.subscriptions ?: (LocalContainer.current.plan.collectAsState().value?.subscriptionsEnabled ?: true)
    Scaffold(topBar = { BackTopBar("Help & contact", onBack = { nav.popBackStack() }) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
            Text(
                "JobRadar PK collects government, private, NGO and remote jobs from public commission websites, ReliefWeb, Google Jobs and trusted remote boards, every 3 hours. We always link to the original advertisement — apply there.\n\nJobRadar PK is an independent service. It is not affiliated with, endorsed by or acting for the Government of Pakistan, FPSC, PPSC, NTS or any other public body or employer.",
                style = MaterialTheme.typography.bodyMedium, color = JR.signals.inkSoft, modifier = Modifier.padding(20.dp),
            )
            SettingsGroup("Contact us") {
                SettingsRow("WhatsApp", "+92 340 3318127", Icons.Outlined.Chat, onClick = { context.whatsappSupport() })
                SettingsRow("Email", BuildConfig.SUPPORT_EMAIL, Icons.Outlined.Email, onClick = { context.emailSupport("JobRadar PK app") })
                SettingsRow("Website", BuildConfig.WEB_URL.removePrefix("https://"), Icons.Outlined.Language, onClick = { context.openUrl(BuildConfig.WEB_URL) })
            }
            SettingsGroup("Legal") {
                SettingsRow("Privacy policy", null, Icons.Outlined.Lock, onClick = { context.openUrl("${BuildConfig.WEB_URL}/privacy") })
            }
            SettingsGroup("Common questions") {
                if (subscriptions) {
                    Faq("Is JobRadar PK free?", "Yes — browsing, deadlines, saving jobs and reminders are free. CV matching and AI tools are part of JobRadar Pro.")
                    Faq("How do I get Pro?", "Subscribe in Profile → Pro plan. Google Play handles the payment, and Pro also unlocks on the JobRadar website when you sign in with the same account. Cancel any time in Google Play → Subscriptions.")
                } else {
                    Faq("Is JobRadar PK free?", "Yes — every feature, including CV matching and the AI tools, is free.")
                }
                Faq("Can I use JobRadar in a browser?", "Yes. Profile → Use JobRadar on the web opens your account in your browser, with the same jobs, CV and saved list.")
                Faq("Why don’t I see some jobs?", "By default we hide jobs you can’t apply for (other provinces’ quotas, region-locked remote jobs). Turn on “Show jobs I may not be eligible for” in Filters.")
                Faq("Are you an employer or agency?", "No. We list public advertisements and never charge you to apply. Beware of anyone asking for money for a job.")
            }
            Text(
                "Made in Islamabad by Resilience Technologies Labs (Sustainable Solution 360)",
                style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(24.dp),
            )
        }
    }
}

@Composable
private fun Faq(q: String, a: String) {
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        TextButton(onClick = { open = !open }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            Text(q, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Text(if (open) "−" else "+", style = MaterialTheme.typography.titleMedium)
        }
        if (open) Text(a, style = MaterialTheme.typography.bodyMedium, color = JR.signals.inkSoft, modifier = Modifier.padding(bottom = 10.dp))
    }
}

