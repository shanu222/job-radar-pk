package com.sustainablesolution360.jobradar.ui.screens.billing

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.sustainablesolution360.jobradar.BuildConfig
import com.sustainablesolution360.jobradar.data.Dates
import com.sustainablesolution360.jobradar.data.model.Payment
import com.sustainablesolution360.jobradar.data.model.Plan
import com.sustainablesolution360.jobradar.ui.LocalContainer
import com.sustainablesolution360.jobradar.ui.Routes
import com.sustainablesolution360.jobradar.ui.currentUser
import com.sustainablesolution360.jobradar.ui.components.AppTextField
import com.sustainablesolution360.jobradar.ui.components.BackTopBar
import com.sustainablesolution360.jobradar.ui.components.Banner
import com.sustainablesolution360.jobradar.ui.components.BannerTone
import com.sustainablesolution360.jobradar.ui.components.CenteredLoader
import com.sustainablesolution360.jobradar.ui.components.Tag
import com.sustainablesolution360.jobradar.ui.components.copy
import com.sustainablesolution360.jobradar.ui.components.userMessage
import com.sustainablesolution360.jobradar.ui.components.whatsappSupport
import com.sustainablesolution360.jobradar.ui.theme.JR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val methods = listOf("easypaisa" to "Easypaisa", "jazzcash" to "JazzCash", "bank" to "Bank")

@Composable
fun BillingScreen(nav: NavController) {
    val container = LocalContainer.current
    val plan by container.plan.collectAsState()
    val user = currentUser()
    var payments by remember { mutableStateOf<List<Payment>?>(null) }
    var reloadKey by remember { mutableStateOf(0) }
    val active = user?.access?.active == true

    LaunchedEffect(reloadKey) {
        container.refreshPlan()
        container.refreshUser()
        payments = runCatching { container.api.myPayments() }.getOrDefault(emptyList())
    }

    Scaffold(topBar = { BackTopBar("JobRadar Pro", onBack = { nav.popBackStack() }) }) { pad ->
        val p = plan
        if (p == null || payments == null) { CenteredLoader(Modifier.padding(pad)); return@Scaffold }
        val pending = payments!!.firstOrNull { it.status == "pending" }
        Column(Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            PlanCard(p, user?.access?.reason, user?.paidUntil ?: user?.access?.paidUntil)
            Spacer(Modifier.height(14.dp))
            when {
                p.globalFree -> Banner("CV matching is free for everyone right now — no payment needed.", tone = BannerTone.Good, action = "Upload CV", onAction = { nav.navigate(Routes.CV) })
                pending != null -> Surface(shape = MaterialTheme.shapes.medium, color = JR.signals.alertTint) {
                    Row(Modifier.padding(16.dp)) {
                        Icon(Icons.Outlined.HourglassTop, null, tint = JR.signals.alert)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Payment under review", style = MaterialTheme.typography.titleMedium, color = JR.signals.alert)
                            Text("TID ${pending.txnId} · Rs ${pending.amount ?: p.pricePkr}. We check it in our wallet and email you once it’s approved — usually within a few hours.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                BuildConfig.IN_APP_PAYMENTS -> PayForm(p, active, onDone = { reloadKey++ })
                !active -> Banner("JobRadar Pro can’t be bought in this app. If your account already has Pro, it unlocks here automatically.")
            }
            if (payments!!.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text("Payment history", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, JR.signals.line)) {
                    Column {
                        payments!!.forEachIndexed { i, pay ->
                            if (i > 0) HorizontalDivider(color = JR.signals.line)
                            PaymentRow(pay)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(if (BuildConfig.IN_APP_PAYMENTS) "Questions about a payment? Message us on WhatsApp." else "Questions about your account? Message us on WhatsApp.", style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft)
            val ctx = LocalContext.current
            androidx.compose.material3.TextButton(onClick = { ctx.whatsappSupport() }) { Text("WhatsApp support") }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PlanCard(p: Plan, reason: String?, paidUntil: String?) {
    Surface(shape = MaterialTheme.shapes.large, color = JR.signals.hero) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text("JobRadar Pro", style = MaterialTheme.typography.titleMedium, color = JR.signals.onHero.copy(alpha = 0.8f))
            if (BuildConfig.IN_APP_PAYMENTS) Row(verticalAlignment = Alignment.Bottom) {
                Text("Rs ${"%,d".format(p.pricePkr)}", style = MaterialTheme.typography.displaySmall, color = JR.signals.onHero)
                Text(" / ${p.planDays} days", style = MaterialTheme.typography.titleMedium, color = JR.signals.onHero.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 6.dp))
            } else Text("Everything in Free, plus:", style = MaterialTheme.typography.headlineSmall, color = JR.signals.onHero)
            Spacer(Modifier.height(10.dp))
            listOf(
                "Upload your CV — skills and experience read automatically",
                "Match score on every job, best matches first",
                "Google Jobs searches built from your CV (LinkedIn, Indeed, Rozee)",
                "AI fit check and cover letter for any job",
                "Email alerts for new strong matches",
            ).forEach {
                Row(Modifier.padding(vertical = 3.dp)) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = androidx.compose.ui.graphics.Color(0xFF4ADE80), modifier = Modifier.size(18.dp).padding(top = 2.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = JR.signals.onHero)
                }
            }
            val status = when (reason) {
                "paid" -> "Active until ${Dates.full(paidUntil)}"
                "admin" -> "Active (admin)"
                "free_user", "free_for_all" -> "Active — free access"
                "expired" -> "Expired on ${Dates.full(paidUntil)}"
                else -> null
            }
            if (status != null) {
                Spacer(Modifier.height(12.dp))
                Text(status, style = MaterialTheme.typography.labelLarge, color = JR.signals.onHero, modifier = Modifier.background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun PayForm(p: Plan, active: Boolean, onDone: () -> Unit) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var method by rememberSaveable { mutableStateOf("easypaisa") }
    var txn by rememberSaveable { mutableStateOf("") }
    var sender by rememberSaveable { mutableStateOf("") }
    var shot by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var done by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) shot = it }

    if (done) {
        Banner("Payment submitted. We’ll email you as soon as it’s approved.", tone = BannerTone.Good)
        return
    }

    Text(if (active) "Renew or add days" else "Pay and unlock", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(4.dp))
    Text("1. Send Rs ${"%,d".format(p.pricePkr)} to the account below.  2. Enter the transaction ID and attach the screenshot.", style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft)
    Spacer(Modifier.height(12.dp))
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        methods.forEachIndexed { i, (k, v) ->
            SegmentedButton(selected = method == k, onClick = { method = k; error = null }, shape = SegmentedButtonDefaults.itemShape(i, methods.size)) { Text(v) }
        }
    }
    Spacer(Modifier.height(12.dp))
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, JR.signals.line)) {
        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            when (method) {
                "easypaisa" -> { CopyRow("Account title", p.easypaisa?.title); CopyRow("Easypaisa number", p.easypaisa?.number) }
                "jazzcash" -> { CopyRow("Account title", p.jazzcash?.title); CopyRow("JazzCash number", p.jazzcash?.number) }
                else -> {
                    CopyRow("Bank", p.bank?.bank); CopyRow("Account title", p.bank?.title); CopyRow("Account number", p.bank?.accountNumber)
                    CopyRow("IBAN", p.bank?.iban); CopyRow("Branch", p.bank?.branch, copyable = false)
                }
            }
            CopyRow("Amount", "Rs ${p.pricePkr}", copyValue = p.pricePkr.toString())
        }
    }
    p.paymentInstructions?.takeIf { it.isNotBlank() }?.let {
        Spacer(Modifier.height(10.dp)); Banner(it)
    }
    Spacer(Modifier.height(16.dp))
    AppTextField(txn, { txn = it.trim() }, if (method == "bank") "Transaction reference / STAN" else "Transaction ID (TID)")
    Spacer(Modifier.height(10.dp))
    AppTextField(
        sender, { sender = it }, if (method == "bank") "Name or account you paid from" else "Mobile number you paid from",
        keyboardType = if (method == "bank") KeyboardType.Text else KeyboardType.Phone,
        supporting = if (method == "bank") null else "e.g. 03001234567",
    )
    Spacer(Modifier.height(10.dp))
    Surface(
        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), modifier = Modifier.fillMaxWidth(),
    ) {
        if (shot == null) Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AddPhotoAlternate, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Attach payment screenshot", style = MaterialTheme.typography.titleSmall)
                Text("PNG, JPG or WEBP, up to 4 MB", style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft)
            }
        } else Box {
            AsyncImage(model = shot, contentDescription = "Screenshot", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(180.dp).clip(MaterialTheme.shapes.medium))
            Tag("Tap to change", modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp))
        }
    }
    error?.let { Spacer(Modifier.height(10.dp)); Banner(it, tone = BannerTone.Bad) }
    Spacer(Modifier.height(16.dp))
    Button(
        onClick = {
            val uri = shot ?: run { error = "Attach a screenshot of the payment"; return@Button }
            busy = true; error = null
            scope.launch {
                try {
                    val (name, mime, bytes) = withContext(Dispatchers.IO) {
                        val cr = context.contentResolver
                        val mime = cr.getType(uri) ?: "image/jpeg"
                        val name = cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "screenshot.jpg"
                        val bytes = cr.openInputStream(uri)!!.use { it.readBytes() }
                        Triple(name, mime, bytes)
                    }
                    if (bytes.size > 4 * 1024 * 1024) { error = "The screenshot is larger than 4 MB. Crop it or take a new one."; return@launch }
                    container.api.submitPayment(method, txn.trim(), sender.trim(), name, mime, bytes)
                    done = true
                    onDone()
                } catch (e: Exception) { error = e.userMessage() } finally { busy = false }
            }
        },
        enabled = !busy && txn.length >= 4 && sender.length >= 3,
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp) else Text("Submit for review")
    }
}

@Composable
private fun CopyRow(label: String, value: String?, copyable: Boolean = true, copyValue: String? = null) {
    if (value.isNullOrBlank()) return
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = JR.signals.inkSoft)
            Text(value, style = MaterialTheme.typography.titleMedium, fontFamily = if (label.contains("number", true) || label == "IBAN") FontFamily.Monospace else FontFamily.Default)
        }
        if (copyable) IconButton(onClick = { context.copy(label, copyValue ?: value) }) { Icon(Icons.Outlined.ContentCopy, "Copy $label", tint = MaterialTheme.colorScheme.primary) }
    }
}

@Composable
private fun PaymentRow(p: Payment) {
    val s = JR.signals
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
            Text("Rs ${p.amount ?: 0} · ${p.method.replaceFirstChar { it.uppercase() }}", style = MaterialTheme.typography.titleSmall)
            Text("TID ${p.txnId} · ${Dates.full(p.createdAt)}", style = MaterialTheme.typography.bodySmall, color = s.inkSoft)
            p.adminNote?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = s.inkSoft) }
        }
        when (p.status) {
            "approved" -> Tag("Approved" + (p.daysGranted?.let { " · $it days" } ?: ""), color = s.match, background = s.matchTint)
            "rejected" -> Tag("Rejected", color = s.danger, background = s.dangerTint)
            else -> Tag("In review", color = s.alert, background = s.alertTint)
        }
    }
}
