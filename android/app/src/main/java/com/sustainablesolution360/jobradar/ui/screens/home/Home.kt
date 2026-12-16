package com.sustainablesolution360.jobradar.ui.screens.home

import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.sustainablesolution360.jobradar.data.AppContainer
import com.sustainablesolution360.jobradar.data.model.Job
import com.sustainablesolution360.jobradar.data.model.Stats
import com.sustainablesolution360.jobradar.data.model.User
import com.sustainablesolution360.jobradar.ui.LocalContainer
import com.sustainablesolution360.jobradar.ui.Routes
import com.sustainablesolution360.jobradar.ui.currentUser
import com.sustainablesolution360.jobradar.ui.components.JobCard
import com.sustainablesolution360.jobradar.ui.components.JobListSkeleton
import com.sustainablesolution360.jobradar.ui.components.MiniJobCard
import com.sustainablesolution360.jobradar.ui.components.SectionHeader
import com.sustainablesolution360.jobradar.ui.components.Skeleton
import com.sustainablesolution360.jobradar.ui.components.toast
import com.sustainablesolution360.jobradar.ui.components.userMessage
import com.sustainablesolution360.jobradar.ui.goTab
import com.sustainablesolution360.jobradar.ui.theme.JR
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime

data class HomeState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val stats: Stats? = null,
    val latest: List<Job> = emptyList(),
    val closing: List<Job> = emptyList(),
    val matches: List<Job> = emptyList(),
    val error: String? = null,
)

class HomeViewModel(private val c: AppContainer) : ViewModel() {
    private val _s = MutableStateFlow(HomeState())
    val state = _s.asStateFlow()

    init {
        viewModelScope.launch {
            val cached = c.session.cachedHome()
            if (cached.isNotEmpty()) _s.update { it.copy(latest = cached, loading = false) }
            load()
        }
    }

    fun refresh() { _s.update { it.copy(refreshing = true) }; viewModelScope.launch { load() } }

    private suspend fun load() {
        val user = c.session.user
        val pro = user?.access?.active == true && user?.hasCv == true
        val stats = viewModelScope.async { runCatching { c.api.stats() } }
        val latest = viewModelScope.async { runCatching { c.api.jobs(mapOf("sort" to "newest", "size" to 15)).jobs } }
        val closing = viewModelScope.async { runCatching { c.api.deadlines(7, null, false).groups.flatMap { it.jobs }.take(12) } }
        val matches = viewModelScope.async { if (pro) runCatching { c.api.matches(null, null, false, 50).take(8) } else Result.success(emptyList()) }
        val l = latest.await()
        l.onSuccess { c.session.cacheHome(it) }
        _s.update {
            it.copy(
                loading = false, refreshing = false,
                stats = stats.await().getOrNull() ?: it.stats,
                latest = l.getOrNull() ?: it.latest,
                closing = closing.await().getOrNull() ?: it.closing,
                matches = matches.await().getOrNull() ?: it.matches,
                error = l.exceptionOrNull()?.userMessage(),
            )
        }
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

@Composable
fun HomeScreen(nav: NavController) {
    val container = LocalContainer.current
    val vm: HomeViewModel = viewModel { HomeViewModel(container) }
    val s by vm.state.collectAsState()
    val user = currentUser()
    val saved by container.session.savedIds.collectAsState()
    val plan by container.plan.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(user?.access?.active, user?.hasCv) { if (!s.loading) vm.refresh() }
    com.sustainablesolution360.jobradar.ui.theme.LightStatusBarIcons()

    PullToRefreshBox(isRefreshing = s.refreshing, onRefresh = vm::refresh, modifier = Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Hero(user, s.stats, onSearch = { nav.goTab(Routes.browse()) })
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CategoryTile("Government", s.stats?.govt, Icons.Outlined.AccountBalance, Modifier.weight(1f)) { nav.goTab(Routes.browse("govt")) }
                    CategoryTile("Private / NGO", s.stats?.private, Icons.Outlined.Business, Modifier.weight(1f)) { nav.goTab(Routes.browse("private")) }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CategoryTile("Remote", s.stats?.remote, Icons.Outlined.Laptop, Modifier.weight(1f)) { nav.goTab(Routes.browse("remote")) }
                    CategoryTile("Freelance", s.stats?.freelance, Icons.Outlined.Work, Modifier.weight(1f)) { nav.goTab(Routes.browse("freelance")) }
                }
            }
            item {
                Spacer(Modifier.height(18.dp))
                ProCard(
                    user = user,
                    matches = s.matches,
                    price = plan?.pricePkr,
                    days = plan?.planDays,
                    freeForAll = plan?.globalFree == true,
                    onOpenMatches = { nav.navigate(Routes.MATCHES) },
                    onUploadCv = { nav.navigate(Routes.CV) },
                    onUpgrade = { nav.navigate(Routes.BILLING) },
                    onJob = { nav.navigate(Routes.job(it)) },
                )
            }
            if (s.closing.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    SectionHeader("Closing this week", subtitle = "Last dates in the next 7 days", action = "All deadlines", onAction = { nav.goTab(Routes.DEADLINES) })
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(s.closing, key = { it.id }) { MiniJobCard(it, onClick = { nav.navigate(Routes.job(it.id)) }) }
                    }
                }
            }
            item {
                Spacer(Modifier.height(18.dp))
                SectionHeader("Just added", subtitle = "Newest jobs you can apply for", action = "Browse all", onAction = { nav.goTab(Routes.browse()) })
            }
            if (s.loading && s.latest.isEmpty()) item { JobListSkeleton(4) }
            itemsIndexed(s.latest, key = { _, job -> "l${job.id}" }) { i, job ->
                Column {
                    JobCard(
                        job, saved = job.id in saved,
                        onToggleSave = { scope.launch { container.toggleSave(job.id).onFailure { context.toast(it.userMessage()) } } },
                        onClick = { nav.navigate(Routes.job(job.id)) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                    )
                    if (i % 6 == 2) com.sustainablesolution360.jobradar.ads.NativeAdCard(Modifier.padding(horizontal = 16.dp, vertical = 5.dp))
                }
            }
            if (!s.loading && s.latest.isEmpty() && s.error != null) item {
                Text(s.error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(20.dp))
            }
        }
    }
}

@Composable
private fun Hero(user: User?, stats: Stats?, onSearch: () -> Unit) {
    Box(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(JR.signals.hero, MaterialTheme.colorScheme.primary.copy(alpha = 0.92f).compositeOver(JR.signals.hero))))
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
    ) {
        Column {
            Text("${greeting()}, ${user?.firstName ?: "there"}", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
            Spacer(Modifier.height(4.dp))
            Text("Find your next job", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Spacer(Modifier.height(16.dp))
            Surface(onClick = onSearch, shape = RoundedCornerShape(14.dp), color = Color.White, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Search, null, tint = Color(0xFF5B6576))
                    Spacer(Modifier.width(12.dp))
                    Text("Job title, skill or organisation", color = Color(0xFF5B6576), style = MaterialTheme.typography.bodyLarge)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HeroStat(stats?.newToday, "new today", Modifier.weight(1f))
                HeroStat(stats?.closingWeek, "close this week", Modifier.weight(1f))
                HeroStat(stats?.total, "live jobs", Modifier.weight(1f))
            }
        }
    }
}

private fun Color.compositeOver(bg: Color): Color {
    val a = alpha
    return Color(red * a + bg.red * (1 - a), green * a + bg.green * (1 - a), blue * a + bg.blue * (1 - a), 1f)
}

@Composable
private fun HeroStat(value: Int?, label: String, modifier: Modifier) {
    Column(modifier.background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        if (value == null) Skeleton(Modifier.width(40.dp).height(22.dp))
        else Text("%,d".format(value), style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f), maxLines = 1)
    }
}

@Composable
private fun CategoryTile(label: String, count: Int?, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, JR.signals.line)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(label, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(count?.let { "%,d jobs".format(it) } ?: "—", style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft)
            }
        }
    }
}

@Composable
private fun ProCard(
    user: User?, matches: List<Job>, price: Int?, days: Int?, freeForAll: Boolean,
    onOpenMatches: () -> Unit, onUploadCv: () -> Unit, onUpgrade: () -> Unit, onJob: (Int) -> Unit,
) {
    val active = user?.access?.active == true
    when {
        active && user?.hasCv == true -> {
            SectionHeader("Best matches for your CV", subtitle = "Ranked by how well you fit", action = "See all", onAction = onOpenMatches)
            if (matches.isEmpty()) {
                Text("We’re finding jobs that fit your CV. Pull down to refresh in a minute.", style = MaterialTheme.typography.bodyMedium, color = JR.signals.inkSoft, modifier = Modifier.padding(horizontal = 20.dp))
            } else LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(matches, key = { it.id }) { j ->
                    Surface(onClick = { onJob(j.id) }, modifier = Modifier.width(260.dp), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, JR.signals.line)) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${j.score?.toInt() ?: 0}%", style = MaterialTheme.typography.titleLarge, color = if ((j.score ?: 0.0) >= 70) JR.signals.match else MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.width(6.dp))
                                Text("match", style = MaterialTheme.typography.labelMedium, color = JR.signals.inkSoft)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(j.matchedPosition?.title?.takeIf { j.matchedPosition?.single != true } ?: j.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                            Text(j.company.orEmpty(), style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft, maxLines = 1)
                        }
                    }
                }
            }
        }
        else -> Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.tertiaryContainer,
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(Modifier.width(8.dp))
                    Text("Jobs that fit your CV", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    when {
                        active -> "Upload your CV and we’ll rank every job by how well you fit — with the skills you have and the ones you’re missing."
                        freeForAll -> "CV matching, AI fit checks and cover letters are free for everyone right now."
                        else -> "Upload your CV to see a match score on every job, AI fit checks and cover letters. Subscribe with Google Play — it works on the website too."
                    },
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = if (active || freeForAll) onUploadCv else onUpgrade,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary),
                ) {
                    Text(if (active || freeForAll) "Upload my CV" else "Unlock CV matching")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(18.dp))
                }
            }
        }
    }
}

