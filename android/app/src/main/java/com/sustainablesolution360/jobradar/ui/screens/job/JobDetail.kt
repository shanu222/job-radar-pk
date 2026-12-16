package com.sustainablesolution360.jobradar.ui.screens.job

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.sustainablesolution360.jobradar.data.ApiException
import com.sustainablesolution360.jobradar.data.AppContainer
import com.sustainablesolution360.jobradar.data.Dates
import com.sustainablesolution360.jobradar.data.Reference
import com.sustainablesolution360.jobradar.data.daysLeftSafe
import com.sustainablesolution360.jobradar.data.deadlineText
import com.sustainablesolution360.jobradar.data.model.Job
import com.sustainablesolution360.jobradar.data.model.Position
import com.sustainablesolution360.jobradar.data.whoCanApply
import com.sustainablesolution360.jobradar.ui.LocalContainer
import com.sustainablesolution360.jobradar.ui.Routes
import com.sustainablesolution360.jobradar.ui.currentUser
import com.sustainablesolution360.jobradar.ui.components.BackTopBar
import com.sustainablesolution360.jobradar.ui.components.CenteredLoader
import com.sustainablesolution360.jobradar.ui.components.EmptyState
import com.sustainablesolution360.jobradar.ui.components.ErrorState
import com.sustainablesolution360.jobradar.ui.components.LastDate
import com.sustainablesolution360.jobradar.ui.components.Load
import com.sustainablesolution360.jobradar.ui.components.MarkdownText
import com.sustainablesolution360.jobradar.ui.components.SkillChips
import com.sustainablesolution360.jobradar.ui.components.Tag
import com.sustainablesolution360.jobradar.ui.components.addDeadlineToCalendar
import com.sustainablesolution360.jobradar.ui.components.copy
import com.sustainablesolution360.jobradar.ui.components.openUrl
import com.sustainablesolution360.jobradar.ui.components.shareJob
import com.sustainablesolution360.jobradar.ui.components.toFailed
import com.sustainablesolution360.jobradar.ui.components.toast
import com.sustainablesolution360.jobradar.ui.components.findActivity
import com.sustainablesolution360.jobradar.ui.components.userMessage
import com.sustainablesolution360.jobradar.ui.theme.JR
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class JobViewModel(private val c: AppContainer, private val id: Int) : ViewModel() {
    private val _state = MutableStateFlow<Load<Job>>(Load.Loading)
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.value = Load.Loading
        viewModelScope.launch {
            _state.value = runCatching { c.api.job(id) }.fold({ Load.Ready(it) }, { it.toFailed() })
            // The full advertisement is being read in the background — check back a few times
            var tries = 0
            while ((_state.value as? Load.Ready)?.data?.detailsPending == true && tries++ < 6) {
                delay(5000)
                runCatching { c.api.job(id) }.onSuccess { _state.value = Load.Ready(it) }
            }
        }
    }
}

@Composable
fun JobDetailScreen(nav: NavController, id: Int) {
    val container = LocalContainer.current
    val vm: JobViewModel = viewModel(key = "job$id") { JobViewModel(container, id) }
    val state by vm.state.collectAsState()
    val savedIds by container.session.savedIds.collectAsState()
    val user = currentUser()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    var menu by remember { mutableStateOf(false) }
    var aiKind by remember { mutableStateOf<String?>(null) }
    val job = (state as? Load.Ready)?.data
    val saved = id in savedIds
    val pro = user?.access?.active == true
    val credits = user?.access?.aiCredits ?: 0
    val showAds = com.sustainablesolution360.jobradar.ads.adsAllowed()
    // Free users can unlock one AI result per rewarded ad (only while Pro is on sale and ads are on)
    val canReward = !pro && showAds && user?.access?.subscriptions == true
    var rewardFor by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            BackTopBar(job?.company ?: "Job", onBack = { nav.popBackStack() }, scroll = scroll) {
                if (job != null) {
                    IconButton(onClick = { context.shareJob(job) }) { Icon(Icons.Outlined.Share, "Share") }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "More") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            if (job.deadline != null) DropdownMenuItem(
                                text = { Text("Add last date to calendar") }, leadingIcon = { Icon(Icons.Outlined.EditCalendar, null) },
                                onClick = { menu = false; context.addDeadlineToCalendar(job) },
                            )
                            DropdownMenuItem(
                                text = { Text("Copy link") }, leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                                onClick = { menu = false; context.copy("Link", job.url) },
                            )
                            DropdownMenuItem(
                                text = { Text("Open original advertisement") }, leadingIcon = { Icon(Icons.AutoMirrored.Outlined.OpenInNew, null) },
                                onClick = { menu = false; context.openUrl(job.url) },
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (job != null) Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
              Column {
                com.sustainablesolution360.jobradar.ads.BannerAd()
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalIconButton(
                        onClick = { scope.launch { container.toggleSave(job.id).onSuccess { context.toast(if (it) "Saved — we’ll remind you before it closes" else "Removed from tracker") }.onFailure { context.toast(it.userMessage()) } } },
                        modifier = Modifier.size(52.dp),
                    ) { Icon(if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder, if (saved) "Saved" else "Save") }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = { context.openUrl(job.details?.applyUrl ?: job.url) },
                        enabled = (job.daysLeftSafe() ?: 0) >= 0,
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) {
                        Text(if ((job.daysLeftSafe() ?: 0) < 0) "Closed" else "Apply")
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(18.dp))
                    }
                }
              }
            }
        },
    ) { pad ->
        when (val s = state) {
            Load.Loading -> CenteredLoader(Modifier.padding(pad))
            is Load.Failed -> Box(Modifier.padding(pad)) {
                if (s.message.contains("not found", true)) EmptyState(Icons.Outlined.SearchOff, "This job is no longer listed", "It may have closed or been removed by the source.", action = "Go back", onAction = { nav.popBackStack() })
                else ErrorState(s, vm::load)
            }
            is Load.Ready -> JobBody(
                s.data, Modifier.padding(pad), pro || credits > 0,
                lockedHint = when {
                    pro -> null
                    credits > 0 -> "You have $credits free unlock${if (credits == 1) "" else "s"} from ads."
                    canReward -> "Watch a short ad to unlock one, or get Pro for unlimited use."
                    else -> null
                },
                onAi = { kind ->
                    when {
                        pro || credits > 0 -> aiKind = kind
                        canReward -> rewardFor = kind
                        else -> nav.navigate(Routes.BILLING)
                    }
                },
                hasCv = user?.hasCv == true,
                onUploadCv = { nav.navigate(Routes.CV) },
            )
        }
    }

    if (aiKind != null && job != null) AiSheet(job, aiKind!!, onDismiss = { aiKind = null; if (!pro) container.refreshUser() }, onUploadCv = { aiKind = null; nav.navigate(Routes.CV) })

    rewardFor?.let { kind ->
        AlertDialog(
            onDismissRequest = { rewardFor = null },
            icon = { Icon(Icons.Outlined.AutoAwesome, null) },
            title = { Text("Unlock with a short ad") },
            text = { Text("Watch a short video ad to get this ${if (kind == "cover_letter") "cover letter" else "fit check"} free. JobRadar Pro gives you unlimited AI tools with no ads.") },
            confirmButton = {
                TextButton(onClick = {
                    rewardFor = null
                    val activity = context.findActivity()
                    val shown = activity != null && com.sustainablesolution360.jobradar.ads.Ads.showRewarded(activity, onEarned = {
                        scope.launch {
                            runCatching { container.api.adReward() }
                                .onSuccess { u -> container.session.updateUser(u); aiKind = kind }
                                .onFailure { context.toast(it.userMessage()) }
                        }
                    })
                    if (!shown) context.toast("No ad is ready yet. Try again in a few seconds.")
                }) { Text("Watch ad") }
            },
            dismissButton = { TextButton(onClick = { rewardFor = null; nav.navigate(Routes.BILLING) }) { Text("Get Pro") } },
        )
    }
}

@Composable
private fun JobBody(job: Job, modifier: Modifier, pro: Boolean, hasCv: Boolean, onAi: (String) -> Unit, onUploadCv: () -> Unit, lockedHint: String? = null) {
    val s = JR.signals
    val d = job.details
    val context = LocalContext.current
    var fullText by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        // Header
        Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(job.title, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp))
                val org = listOfNotNull(job.company ?: d?.organization, job.location ?: d?.location).filter { it.isNotBlank() }.joinToString(" · ")
                if (org.isNotBlank()) Text(org, style = MaterialTheme.typography.bodyLarge, color = s.inkSoft)
            }
            Spacer(Modifier.width(12.dp))
            LastDate(job, large = true)
        }
        FlowRow(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Tag(Reference.categoryLabel(job.category))
            if (job.isRemote == true) Tag("Remote")
            job.whoCanApply()?.let { Tag(it) }
            if (!job.salary.isNullOrBlank()) Tag(job.salary)
            d?.testService?.let { Tag("Test: $it") }
        }
        Text(
            buildString {
                append(job.deadlineText())
                job.deadline?.let { append(" · Last date ").append(Dates.full(it)) }
                if (job.deadlineEstimated == true) append(" (estimated)")
            },
            style = MaterialTheme.typography.bodySmall, color = s.inkSoft, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )

        if (job.detailsPending) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Reading the full advertisement… details will appear here in a moment.", style = MaterialTheme.typography.bodySmall, color = s.inkSoft, modifier = Modifier.padding(top = 6.dp))
            }
        }

        // CV match
        job.score?.let { score ->
            Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).background(if (score >= 70) s.matchTint else MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text("${score.toInt()}%", fontWeight = FontWeight.Bold, color = if (score >= 70) s.match else MaterialTheme.colorScheme.onSurface) }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            when { score >= 70 -> "Strong fit for your CV"; score >= 50 -> "Good fit"; else -> "Partial fit" },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        job.matchedPosition?.takeIf { it.single != true && !it.title.isNullOrBlank() }?.let {
                            Text("Best post for you: ${it.title}", style = MaterialTheme.typography.bodySmall, color = s.inkSoft)
                        }
                    }
                }
                if (!job.matchedSkills.isNullOrEmpty()) {
                    Spacer(Modifier.height(12.dp)); Text("You have", style = MaterialTheme.typography.labelLarge); Spacer(Modifier.height(6.dp))
                    SkillChips(job.matchedSkills, positive = true)
                }
                if (!job.missingSkills.isNullOrEmpty()) {
                    Spacer(Modifier.height(12.dp)); Text("They also ask for", style = MaterialTheme.typography.labelLarge); Spacer(Modifier.height(6.dp))
                    SkillChips(job.missingSkills, positive = false)
                }
            }
        }

        // AI tools
        Card {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.tertiary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("AI career tools", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (lockedHint != null && !hasCv && pro) "Upload your CV to use these."
                        else if (lockedHint != null) lockedHint
                        else if (!pro) "Pro: an honest fit check and a tailored cover letter for this job."
                        else if (!hasCv) "Upload your CV to use these." else "Based on your CV and this advertisement.",
                        style = MaterialTheme.typography.bodySmall, color = s.inkSoft,
                    )
                }
                if (!pro) Icon(Icons.Outlined.Lock, null, tint = s.inkSoft)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { if (pro && !hasCv) onUploadCv() else onAi("insight") }, modifier = Modifier.weight(1f)) { Text("Fit check") }
                OutlinedButton(onClick = { if (pro && !hasCv) onUploadCv() else onAi("cover_letter") }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.EditNote, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Cover letter")
                }
            }
        }

        (d?.summary ?: job.summary)?.takeIf { it.isNotBlank() }?.let { Section("Summary") { Text(it, style = MaterialTheme.typography.bodyLarge) } }

        d?.positions?.takeIf { it.isNotEmpty() }?.let { posts ->
            Section(if (posts.size > 1) "Posts in this advertisement (${posts.size})" else "The post") {
                posts.forEachIndexed { i, p ->
                    if (i > 0) HorizontalDivider(Modifier.padding(vertical = 10.dp), color = s.line)
                    PositionRow(p, highlight = p.title == job.matchedPosition?.title)
                }
            }
        }
        d?.requirements?.takeIf { it.isNotEmpty() }?.let { Section("Requirements") { Bullets(it) } }
        d?.responsibilities?.takeIf { it.isNotEmpty() }?.let { Section("What you’ll do") { Bullets(it) } }
        d?.howToApply?.takeIf { it.isNotEmpty() }?.let { steps ->
            Section("How to apply") {
                steps.forEachIndexed { i, st ->
                    Row(Modifier.padding(vertical = 4.dp)) {
                        Box(Modifier.size(24.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(st, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                }
                d?.fee?.let { Text("Fee: $it", style = MaterialTheme.typography.bodySmall, color = s.inkSoft, modifier = Modifier.padding(top = 6.dp)) }
            }
        }

        job.description?.takeIf { it.isNotBlank() }?.let { desc ->
            Section("Full advertisement") {
                SelectionContainer {
                    Text(
                        desc.replace(Regex("\n{3,}"), "\n\n").trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = if (fullText) Int.MAX_VALUE else 12,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
                if (desc.length > 600) TextButton(onClick = { fullText = !fullText }) { Text(if (fullText) "Show less" else "Read all") }
            }
        }

        Text(
            "Listed via ${Reference.sourceLabel(job.source)}" + (Dates.ago(job.postedAt).takeIf { it.isNotBlank() }?.let { " · posted $it" } ?: "") +
                ". Always confirm details on the original advertisement before applying." +
                (if (job.category == "govt") " JobRadar PK is not affiliated with any government body." else ""),
            style = MaterialTheme.typography.bodySmall, color = s.inkSoft, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        TextButton(onClick = { context.openUrl(job.url) }, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text("View original advertisement"); Spacer(Modifier.width(6.dp)); Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, Modifier.size(16.dp))
        }
    }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, JR.signals.line),
    ) { Column(Modifier.padding(16.dp)) { content() } }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun Bullets(items: List<String>) {
    items.forEach {
        Row(Modifier.padding(vertical = 3.dp)) {
            Text("•", color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(16.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun PositionRow(p: Position, highlight: Boolean) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.title.orEmpty(), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (highlight) Tag("Fits your CV", color = JR.signals.match, background = JR.signals.matchTint)
        }
        val facts = listOfNotNull(
            p.bps?.let { "Scale" to it }, p.count?.let { "Seats" to it.toString() }, p.qualification?.let { "Qualification" to it },
            p.experience?.let { "Experience" to it }, p.ageLimit?.let { "Age limit" to it }, p.domicileQuota?.let { "Quota" to it }, p.salary?.let { "Pay" to it },
        )
        facts.forEach { (k, v) ->
            Row(Modifier.padding(top = 4.dp)) {
                Text(k, style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft, modifier = Modifier.width(96.dp))
                Text(v, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AiSheet(job: Job, kind: String, onDismiss: () -> Unit, onUploadCv: () -> Unit) {
    val container = LocalContainer.current
    val context = LocalContext.current
    var content by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refreshKey by remember { mutableStateOf(0) }
    LaunchedEffect(refreshKey) {
        loading = true; error = null
        try { content = container.api.ai(kind, job.id, refresh = refreshKey > 0).content }
        catch (e: ApiException) { error = e.message }
        catch (e: Exception) { error = e.userMessage() }
        loading = false
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding().verticalScroll(rememberScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (kind == "insight") "Fit check" else "Cover letter", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (content != null) {
                    if (kind == "cover_letter") IconButton(onClick = { context.copy("Cover letter", content!!) }) { Icon(Icons.Outlined.ContentCopy, "Copy") }
                    IconButton(onClick = { refreshKey++ }, enabled = !loading) { Icon(Icons.Outlined.Refresh, "Write again") }
                }
            }
            Text(job.title, style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft)
            Spacer(Modifier.height(16.dp))
            when {
                loading -> Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text(if (kind == "insight") "Comparing your CV with this job…" else "Writing your cover letter…", color = JR.signals.inkSoft)
                }
                error != null -> Column {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    if (error!!.contains("CV", true)) { Spacer(Modifier.height(12.dp)); Button(onClick = onUploadCv) { Text("Upload CV") } }
                }
                else -> SelectionContainer { MarkdownText(content.orEmpty()) }
            }
            Spacer(Modifier.height(16.dp))
            Text("AI can make mistakes. Check before sending.", style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft)
            Spacer(Modifier.height(20.dp))
        }
    }
}

