package com.sustainablesolution360.jobradar

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.sustainablesolution360.jobradar.data.SessionState
import com.sustainablesolution360.jobradar.data.ThemeMode
import com.sustainablesolution360.jobradar.ui.AppRoot
import com.sustainablesolution360.jobradar.ui.LocalContainer
import com.sustainablesolution360.jobradar.ui.theme.JobRadarTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** A link the app was opened with: a job or one of the main tabs. */
sealed interface AppLink {
    data class JobLink(val id: Int) : AppLink
    data class Tab(val route: String) : AppLink
}

class MainActivity : ComponentActivity() {

    private val pendingLink = MutableStateFlow<AppLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as JobRadarApp).container

        splash.setKeepOnScreenCondition { container.session.state.value is SessionState.Loading }
        lifecycleScope.launch {
            container.session.load()
            container.refreshPlan()
            container.refreshUser()
        }
        handle(intent)
        // AdMob: asks for consent where required (EU/UK), then starts the SDK. Whether ads show is decided per user by the backend.
        com.sustainablesolution360.jobradar.ads.Ads.start(this)

        setContent {
            val theme by container.session.theme.collectAsState(initial = ThemeMode.System)
            CompositionLocalProvider(LocalContainer provides container) {
                JobRadarTheme(theme) {
                    AppRoot(pendingLink = pendingLink, onLinkConsumed = { pendingLink.value = null })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onResume() {
        super.onResume()
        // Admin changes (prices, access, suspension) take effect as soon as the user comes back to the app
        val container = (application as JobRadarApp).container
        container.refreshPlan()
        container.refreshUser()
    }

    private fun handle(intent: Intent?) {
        val uri: Uri = intent?.data ?: run {
            intent?.getIntExtra(EXTRA_JOB_ID, -1)?.takeIf { it > 0 }?.let { pendingLink.value = AppLink.JobLink(it) }
            intent?.getStringExtra(EXTRA_TAB)?.let { pendingLink.value = AppLink.Tab(it) }
            return
        }
        val seg = uri.pathSegments
        pendingLink.value = when {
            uri.scheme == "jobradar" && seg.firstOrNull() == "tab" -> seg.getOrNull(1)?.let { AppLink.Tab(it) }
            uri.scheme == "jobradar" -> seg.firstOrNull()?.toIntOrNull()?.let { AppLink.JobLink(it) }
            seg.firstOrNull() == "jobs" -> seg.getOrNull(1)?.toIntOrNull()?.let { AppLink.JobLink(it) }
            else -> null
        }
    }

    companion object {
        const val EXTRA_JOB_ID = "job_id"
        const val EXTRA_TAB = "tab"
    }
}
