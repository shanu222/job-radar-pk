package com.sustainablesolution360.jobradar.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.sustainablesolution360.jobradar.BuildConfig
import com.sustainablesolution360.jobradar.data.ApiException
import com.sustainablesolution360.jobradar.data.Reference
import com.sustainablesolution360.jobradar.data.patchOf
import com.sustainablesolution360.jobradar.ui.LocalContainer
import com.sustainablesolution360.jobradar.ui.components.AppTextField
import com.sustainablesolution360.jobradar.ui.components.Banner
import com.sustainablesolution360.jobradar.ui.components.BannerTone
import com.sustainablesolution360.jobradar.ui.components.PasswordField
import com.sustainablesolution360.jobradar.ui.components.PickerField
import com.sustainablesolution360.jobradar.ui.components.openUrl
import com.sustainablesolution360.jobradar.ui.components.userMessage
import com.sustainablesolution360.jobradar.ui.theme.JR
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface AuthStep {
    data object Welcome : AuthStep
    data object SignIn : AuthStep
    data object SignUp : AuthStep
    data class Verify(val email: String, val sentTo: String?) : AuthStep
}

@Composable
fun AuthFlow() {
    var step by remember { mutableStateOf<AuthStep>(AuthStep.Welcome) }
    BackHandler(enabled = step != AuthStep.Welcome) { step = AuthStep.Welcome }
    AnimatedContent(
        targetState = step,
        transitionSpec = {
            if (targetState == AuthStep.Welcome) (slideInHorizontally { -it / 5 } + fadeIn()) togetherWith (slideOutHorizontally { it / 5 } + fadeOut())
            else (slideInHorizontally { it / 5 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 5 } + fadeOut())
        },
        label = "auth",
    ) { s ->
        when (s) {
            AuthStep.Welcome -> Welcome(onSignIn = { step = AuthStep.SignIn }, onSignUp = { step = AuthStep.SignUp })
            AuthStep.SignIn -> SignIn(onBack = { step = AuthStep.Welcome }, onSignUp = { step = AuthStep.SignUp }, onVerify = { e, t -> step = AuthStep.Verify(e, t) })
            AuthStep.SignUp -> SignUp(onBack = { step = AuthStep.Welcome }, onSignIn = { step = AuthStep.SignIn }, onVerify = { e, t -> step = AuthStep.Verify(e, t) })
            is AuthStep.Verify -> Verify(s.email, s.sentTo, onBack = { step = AuthStep.SignIn })
        }
    }
}

/** Concentric radar arcs with a few "job" blips — the brand mark, drawn live. */
@Composable
private fun RadarArt(modifier: Modifier) {
    Canvas(modifier) {
        val origin = Offset(size.width * 0.12f, size.height * 0.95f)
        val maxR = size.width * 0.95f
        for (i in 1..5) {
            val r = maxR * i / 5f
            drawArc(
                color = Color.White.copy(alpha = 0.10f + 0.05f * (5 - i)),
                startAngle = -90f, sweepAngle = 90f, useCenter = false,
                topLeft = Offset(origin.x - r, origin.y - r), size = Size(r * 2, r * 2),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0x5534D399), Color.Transparent), center = origin, radius = maxR * 0.9f),
            radius = maxR * 0.9f, center = origin,
        )
        listOf(0.42f to 0.55f, 0.70f to 0.30f, 0.30f to 0.25f, 0.85f to 0.62f).forEachIndexed { i, (fx, fy) ->
            val c = Offset(size.width * fx, size.height * fy)
            val green = i == 0
            drawCircle(if (green) Color(0x5534D399) else Color(0x33FFFFFF), radius = 14.dp.toPx(), center = c)
            drawCircle(if (green) Color(0xFF34D399) else Color.White, radius = 5.dp.toPx(), center = c)
        }
        drawCircle(Color.White, radius = 6.dp.toPx(), center = origin)
    }
}

@Composable
private fun Welcome(onSignIn: () -> Unit, onSignUp: () -> Unit) {
    val s = JR.signals
    com.sustainablesolution360.jobradar.ui.theme.LightStatusBarIcons()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            Modifier.fillMaxWidth().weight(1f)
                .clipToBounds()
                .background(Brush.verticalGradient(listOf(Color(0xFF0E2A52), Color(0xFF1B4A8A)))),
        ) {
            RadarArt(Modifier.fillMaxSize().padding(top = 40.dp))
            Column(Modifier.statusBarsPadding().padding(24.dp)) {
                Text("JobRadar PK", color = Color.White, style = MaterialTheme.typography.titleMedium)
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 28.dp).navigationBarsPadding()) {
            Text("Every job in Pakistan.\nOne place.", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(12.dp))
            listOf(
                "FPSC, PPSC, NTS, private companies, UN/NGOs and remote work",
                "Last dates up front, with reminders before they close",
                "Jobs that actually fit your CV, ranked for you",
            ).forEach {
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = s.match, modifier = Modifier.size(18.dp).padding(top = 2.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = s.inkSoft)
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(onClick = onSignUp, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Create free account") }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onSignIn, modifier = Modifier.fillMaxWidth().height(52.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) { Text("Sign in") }
            GoogleButton()
            Spacer(Modifier.height(16.dp))
        }
    }
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

/** "Continue with Google" via Android Credential Manager; the Google ID token is verified by our backend. */
@Composable
private fun GoogleButton() {
    if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) return
    val context = LocalContext.current
    val container = LocalContainer.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Spacer(Modifier.height(10.dp))
    OutlinedButton(
        onClick = {
            val activity = context.activity() ?: return@OutlinedButton
            busy = true; error = null
            scope.launch {
                try {
                    val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build()
                    val result = CredentialManager.create(activity).getCredential(activity, GetCredentialRequest.Builder().addCredentialOption(option).build())
                    val cred = result.credential
                    if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                        val res = container.api.google(idToken)
                        if (res.token != null && res.user != null) container.completeSignIn(res.token, res.user)
                        else error = "Google sign-in didn't return an account. Please try again."
                    } else error = "Google sign-in failed. Please try again."
                } catch (e: GetCredentialCancellationException) {
                    // A real "back" press says "cancelled by the user"; anything else is Google refusing the app
                    val m = e.message.orEmpty()
                    if (!m.contains("cancel", ignoreCase = true) || m.contains("[16]") || m.contains("reauth", ignoreCase = true))
                        error = "Google couldn't finish sign-in (${m.ifBlank { "cancelled" }}). Please try again, or use email."
                } catch (e: ApiException) {
                    error = e.message
                } catch (e: Exception) {
                    android.util.Log.w("JobRadarAuth", "Google sign-in failed", e)
                    error = "Google sign-in failed: ${e.javaClass.simpleName}${e.message?.let { " – $it" } ?: ""}"
                } finally { busy = false }
            }
        },
        enabled = !busy,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        else {
            Text("G", fontWeight = FontWeight.Black, color = Color(0xFF4285F4), fontSize = 18.sp)
            Spacer(Modifier.width(10.dp))
            Text("Continue with Google")
        }
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp)) }
}

@Composable
private fun FormScaffold(title: String, subtitle: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().imePadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(8.dp)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = JR.signals.inkSoft)
            Spacer(Modifier.height(24.dp))
            content()
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun PrimaryButton(text: String, busy: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled && !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp) else Text(text)
    }
}

@Composable
private fun SignIn(onBack: () -> Unit, onSignUp: () -> Unit, onVerify: (String, String?) -> Unit) {
    val container = LocalContainer.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (busy) return
        busy = true; error = null
        scope.launch {
            try {
                val r = container.api.login(email.trim(), password)
                if (r.token != null && r.user != null) container.completeSignIn(r.token, r.user)
            } catch (e: ApiException) {
                if (e.needsVerification) onVerify(email.trim().lowercase(), e.sentTo) else error = e.message
            } finally { busy = false }
        }
    }

    FormScaffold("Welcome back", "Sign in to see your matches, saved jobs and reminders.", onBack) {
        AppTextField(email, { email = it }, "Email", keyboardType = KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        PasswordField(password, { password = it }, onDone = ::submit)
        error?.let { Spacer(Modifier.height(12.dp)); Banner(it, tone = BannerTone.Bad) }
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Sign in", busy, enabled = email.isNotBlank() && password.isNotBlank(), onClick = ::submit)
        GoogleButton()
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onSignUp, modifier = Modifier.fillMaxWidth()) { Text("New here? Create a free account") }
    }
}

@Composable
private fun SignUp(onBack: () -> Unit, onSignIn: () -> Unit, onVerify: (String, String?) -> Unit) {
    val container = LocalContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var country by rememberSaveable { mutableStateOf("PK") }
    var domicile by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val pwOk = password.length >= 8 && password.any { it.isLetter() } && password.any { it.isDigit() }

    fun submit() {
        if (busy) return
        if (country == "PK" && domicile == null) { error = "Choose your domicile province (needed for government jobs)"; return }
        busy = true; error = null
        scope.launch {
            try {
                val r = container.api.register(name.trim(), email.trim(), password, country, domicile)
                if (r.token != null && r.user != null) container.completeSignIn(r.token, r.user)
            } catch (e: ApiException) {
                if (e.needsVerification) onVerify(email.trim().lowercase(), e.sentTo) else error = e.message
            } finally { busy = false }
        }
    }

    FormScaffold("Create your account", "Free forever for browsing, deadlines and reminders.", onBack) {
        AppTextField(name, { name = it }, "Full name", capitalization = KeyboardCapitalization.Words)
        Spacer(Modifier.height(12.dp))
        AppTextField(email, { email = it }, "Email", keyboardType = KeyboardType.Email)
        Spacer(Modifier.height(12.dp))
        PasswordField(password, { password = it }, imeAction = ImeAction.Next, supporting = "At least 8 characters, with letters and numbers")
        Spacer(Modifier.height(12.dp))
        PickerField("Country you live in", country, Reference.countries, { country = it; if (it != "PK") domicile = null }, searchable = true)
        if (country == "PK") {
            Spacer(Modifier.height(12.dp))
            PickerField("Domicile province", domicile, Reference.provinces, { domicile = it })
            Text("Used to show government jobs you are eligible for.", style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft, modifier = Modifier.padding(top = 4.dp, start = 4.dp))
        }
        error?.let { Spacer(Modifier.height(12.dp)); Banner(it, tone = BannerTone.Bad) }
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Create account", busy, enabled = email.isNotBlank() && pwOk && name.isNotBlank(), onClick = ::submit)
        Spacer(Modifier.height(10.dp))
        Text(
            "By continuing you agree to our Terms and Privacy Policy.",
            style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
        TextButton(onClick = { context.openUrl("${BuildConfig.WEB_URL}/privacy") }, modifier = Modifier.fillMaxWidth()) { Text("Read the Privacy Policy") }
        TextButton(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) { Text("Already have an account? Sign in") }
    }
}

@Composable
private fun Verify(email: String, sentTo: String?, onBack: () -> Unit) {
    val container = LocalContainer.current
    val scope = rememberCoroutineScope()
    var code by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var wait by remember { mutableIntStateOf(60) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(wait) { if (wait > 0) { delay(1000); wait-- } }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    fun submit(c: String = code) {
        if (busy || c.length != 6) return
        busy = true; error = null
        scope.launch {
            try {
                val r = container.api.verify(email, c)
                if (r.token != null && r.user != null) container.completeSignIn(r.token, r.user)
            } catch (e: Exception) { error = e.userMessage(); code = "" } finally { busy = false }
        }
    }

    FormScaffold("Check your email", "We sent a 6-digit code to ${sentTo ?: email}. It expires in 15 minutes.", onBack) {
        BasicTextField(
            value = code,
            onValueChange = { v -> val d = v.filter(Char::isDigit).take(6); code = d; if (d.length == 6) submit(d) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            modifier = Modifier.focusRequester(focus),
            decorationBox = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(6) { i ->
                        val ch = code.getOrNull(i)?.toString().orEmpty()
                        val active = i == code.length
                        Box(
                            Modifier.weight(1f).height(58.dp)
                                .border(if (active) 2.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) { Text(ch, style = MaterialTheme.typography.headlineSmall) }
                    }
                }
            },
        )
        error?.let { Spacer(Modifier.height(12.dp)); Banner(it, tone = BannerTone.Bad) }
        info?.let { Spacer(Modifier.height(12.dp)); Banner(it, tone = BannerTone.Good) }
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Verify and continue", busy, enabled = code.length == 6) { submit() }
        Spacer(Modifier.height(8.dp))
        TextButton(
            enabled = wait == 0,
            onClick = {
                scope.launch {
                    try { val r = container.api.resendCode(email); info = "New code sent to ${r.sentTo ?: email}"; error = null; wait = 60 }
                    catch (e: Exception) { error = e.userMessage() }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (wait > 0) "Send a new code in ${wait}s" else "Send a new code") }
        Text("Can’t find it? Check your Spam or Promotions folder.", style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** Google sign-ups (and older accounts) are asked once where they live, so only real, eligible jobs are shown. */
@Composable
fun CompleteProfileScreen() {
    val container = LocalContainer.current
    val scope = rememberCoroutineScope()
    var country by rememberSaveable { mutableStateOf("PK") }
    var domicile by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    FormScaffold("One last thing", "Tell us where you live so we only show jobs you can actually apply for.", onBack = { container.session.signOut() }) {
        PickerField("Country you live in", country, Reference.countries, { country = it; if (it != "PK") domicile = null }, searchable = true)
        if (country == "PK") {
            Spacer(Modifier.height(12.dp))
            PickerField("Domicile province", domicile, Reference.provinces, { domicile = it })
        }
        error?.let { Spacer(Modifier.height(12.dp)); Banner(it, tone = BannerTone.Bad) }
        Spacer(Modifier.height(20.dp))
        PrimaryButton("Continue", busy, enabled = country != "PK" || domicile != null) {
            busy = true; error = null
            scope.launch {
                try {
                    val r = container.api.updateMe(patchOf("country" to country, "domicile" to domicile))
                    container.session.updateUser(r.user)
                } catch (e: Exception) { error = e.userMessage() } finally { busy = false }
            }
        }
    }
}
