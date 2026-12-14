package com.sustainablesolution360.jobradar.ui.screens.tracker

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.sustainablesolution360.jobradar.data.AppContainer
import com.sustainablesolution360.jobradar.data.Reference
import com.sustainablesolution360.jobradar.data.deadlineText
import com.sustainablesolution360.jobradar.data.model.Job
import com.sustainablesolution360.jobradar.ui.LocalContainer
import com.sustainablesolution360.jobradar.ui.Routes
import com.sustainablesolution360.jobradar.ui.components.EmptyState
import com.sustainablesolution360.jobradar.ui.components.ErrorState
import com.sustainablesolution360.jobradar.ui.components.JobListSkeleton
import com.sustainablesolution360.jobradar.ui.components.LastDate
import com.sustainablesolution360.jobradar.ui.components.Load
import com.sustainablesolution360.jobradar.ui.components.TabTitleBar
import com.sustainablesolution360.jobradar.ui.components.addDeadlineToCalendar
import com.sustainablesolution360.jobradar.ui.components.toFailed
import com.sustainablesolution360.jobradar.ui.components.toast
import com.sustainablesolution360.jobradar.ui.components.userMessage
import com.sustainablesolution360.jobradar.ui.goTab
import com.sustainablesolution360.jobradar.ui.theme.JR
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TrackerViewModel(private val c: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow<Load<List<Job>>>(Load.Loading)
    val state = _state.asStateFlow()
    val refreshing = MutableStateFlow(false)

    init { load() }

    fun load(pull: Boolean = false) {
        if (pull) refreshing.value = true
        viewModelScope.launch {
            runCatching { c.api.saved() }
                .onSuccess { list -> _state.value = Load.Ready(list); c.session.setSavedIds(list.map { it.id }.toSet()) }
                .onFailure { if (_state.value !is Load.Ready) _state.value = it.toFailed() }
            refreshing.value = false
        }
    }

    private fun mutate(f: (List<Job>) -> List<Job>) {
        (_state.value as? Load.Ready)?.let { _state.value = Load.Ready(f(it.data)) }
    }

    suspend fun setStatus(job: Job, status: String): Result<Unit> {
        val before = job.status
        mutate { l -> l.map { if (it.id == job.id) it.copy(status = status) else it } }
        return runCatching { c.api.setStatus(job.id, status) }.onFailure { mutate { l -> l.map { if (it.id == job.id) it.copy(status = before) else it } } }
    }

    fun removeLocal(job: Job) = mutate { l -> l.filterNot { it.id == job.id } }
    fun restoreLocal(job: Job) = mutate { l -> (l + job).sortedWith(compareBy<Job> { it.deadline == null }.thenBy { it.deadline }) }

    suspend fun remove(job: Job): Result<Unit> = runCatching { c.api.unsave(job.id); c.session.toggleSavedLocal(job.id, false) }
}

@Composable
fun TrackerScreen(nav: NavController) {
    val container = LocalContainer.current
    val vm: TrackerViewModel = viewModel { TrackerViewModel(container) }
    val state by vm.state.collectAsState()
    val refreshing by vm.refreshing.collectAsState()
    var tab by rememberSaveable { mutableStateOf("saved") }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val all = (state as? Load.Ready)?.data.orEmpty()
    val statuses = Reference.statuses.keys.toList()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = { TabTitleBar("Tracker", scroll) },
        snackbarHost = { SnackbarHost(snackbar) },
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            PrimaryScrollableTabRow(
                selectedTabIndex = statuses.indexOf(tab).coerceAtLeast(0),
                edgePadding = 16.dp,
                containerColor = MaterialTheme.colorScheme.background,
                divider = {},
            ) {
                statuses.forEach { st ->
                    val n = all.count { (it.status ?: "saved") == st }
                    Tab(selected = tab == st, onClick = { tab = st }, text = { Text(if (n > 0) "${Reference.statuses[st]} · $n" else Reference.statuses[st]!!) })
                }
            }
            PullToRefreshBox(isRefreshing = refreshing, onRefresh = { vm.load(true) }, modifier = Modifier.fillMaxSize()) {
                when (val s = state) {
                    Load.Loading -> JobListSkeleton()
                    is Load.Failed -> LazyColumn(Modifier.fillMaxSize()) { item { ErrorState(s, { vm.load() }) } }
                    is Load.Ready -> {
                        val list = s.data.filter { (it.status ?: "saved") == tab }
                        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)) {
                            if (list.isEmpty()) item {
                                if (s.data.isEmpty()) EmptyState(
                                    Icons.Outlined.BookmarkBorder, "Save jobs to track them",
                                    "Tap the bookmark on any job. We’ll remind you before the last date, and you can move it to Applied → Interview → Offer here.",
                                    action = "Find jobs", onAction = { nav.goTab(Routes.browse()) },
                                ) else EmptyState(Icons.Outlined.BookmarkBorder, "Nothing here yet", "Move a job to “${Reference.statuses[tab]}” from its menu.")
                            }
                            items(list, key = { it.id }) { job ->
                                TrackerRow(
                                    job = job,
                                    onOpen = { nav.navigate(Routes.job(job.id)) },
                                    onStatus = { st -> scope.launch { vm.setStatus(job, st).onFailure { context.toast(it.userMessage()) } } },
                                    onCalendar = { context.addDeadlineToCalendar(job) },
                                    onRemove = {
                                        vm.removeLocal(job)
                                        scope.launch {
                                            val r = snackbar.showSnackbar("Removed from tracker", actionLabel = "Undo", withDismissAction = true)
                                            if (r == SnackbarResult.ActionPerformed) vm.restoreLocal(job)
                                            else vm.remove(job).onFailure { vm.restoreLocal(job); context.toast(it.userMessage()) }
                                        }
                                    },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackerRow(job: Job, onOpen: () -> Unit, onStatus: (String) -> Unit, onCalendar: () -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    val dismiss = rememberSwipeToDismissBoxState(confirmValueChange = { if (it == SwipeToDismissBoxValue.EndToStart) { onRemove(); true } else false })
    SwipeToDismissBox(
        state = dismiss,
        enableDismissFromStartToEnd = false,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 5.dp),
        backgroundContent = {
            Box(
                Modifier.fillMaxSize().background(JR.signals.dangerTint, MaterialTheme.shapes.medium).padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) { Icon(Icons.Outlined.Delete, "Remove", tint = JR.signals.danger) }
        },
    ) {
        var menu by remember { mutableStateOf(false) }
        Surface(onClick = onOpen, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, JR.signals.line)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
                LastDate(job)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(job.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(job.company.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = JR.signals.inkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            TextButton(onClick = { menu = true }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)) {
                                Text(Reference.statuses[job.status ?: "saved"] ?: "To apply")
                                Icon(Icons.Outlined.ExpandMore, null)
                            }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                Reference.statuses.forEach { (k, v) ->
                                    DropdownMenuItem(text = { Text(v) }, onClick = { menu = false; onStatus(k) })
                                }
                                DropdownMenuItem(text = { Text("Remove", color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; onRemove() })
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Text(job.deadlineText(), style = MaterialTheme.typography.labelMedium, color = JR.signals.inkSoft)
                        if (job.deadline != null) IconButton(onClick = onCalendar) { Icon(Icons.Outlined.EditCalendar, "Add to calendar", tint = JR.signals.inkSoft) }
                    }
                }
            }
        }
    }
}
