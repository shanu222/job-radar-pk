package com.sustainablesolution360.jobradar.ui.screens.deadlines

import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.sustainablesolution360.jobradar.data.AppContainer
import com.sustainablesolution360.jobradar.data.Dates
import com.sustainablesolution360.jobradar.data.Reference
import com.sustainablesolution360.jobradar.data.model.Deadlines
import com.sustainablesolution360.jobradar.ui.LocalContainer
import com.sustainablesolution360.jobradar.ui.Routes
import com.sustainablesolution360.jobradar.ui.components.EmptyState
import com.sustainablesolution360.jobradar.ui.components.ErrorState
import com.sustainablesolution360.jobradar.ui.components.JobCard
import com.sustainablesolution360.jobradar.ui.components.JobListSkeleton
import com.sustainablesolution360.jobradar.ui.components.Load
import com.sustainablesolution360.jobradar.ui.components.TabTitleBar
import com.sustainablesolution360.jobradar.ui.components.toFailed
import com.sustainablesolution360.jobradar.ui.components.toast
import com.sustainablesolution360.jobradar.ui.components.userMessage
import com.sustainablesolution360.jobradar.ui.theme.JR
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DeadlinesViewModel(private val c: AppContainer) : ViewModel() {
    val days = MutableStateFlow(14)
    val category = MutableStateFlow<String?>(null)
    val refreshing = MutableStateFlow(false)
    private val _state = MutableStateFlow<Load<Deadlines>>(Load.Loading)
    val state = _state.asStateFlow()

    init { load() }

    fun load(pull: Boolean = false) {
        if (pull) refreshing.value = true else _state.value = Load.Loading
        viewModelScope.launch {
            _state.value = runCatching { c.api.deadlines(days.value, category.value, false) }.fold({ Load.Ready(it) }, { it.toFailed() })
            refreshing.value = false
        }
    }
}

@Composable
fun DeadlinesScreen(nav: NavController) {
    val container = LocalContainer.current
    val vm: DeadlinesViewModel = viewModel { DeadlinesViewModel(container) }
    val state by vm.state.collectAsState()
    val days by vm.days.collectAsState()
    val category by vm.category.collectAsState()
    val refreshing by vm.refreshing.collectAsState()
    val saved by container.session.savedIds.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = { TabTitleBar("Deadlines", scroll) },
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            val ranges = listOf(7, 14, 30, 60)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                ranges.forEachIndexed { i, d ->
                    SegmentedButton(selected = days == d, onClick = { vm.days.value = d; vm.load() }, shape = SegmentedButtonDefaults.itemShape(i, ranges.size)) {
                        Text("$d days")
                    }
                }
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item { FilterChip(category == null, { vm.category.value = null; vm.load() }, label = { Text("All") }) }
                items(Reference.categories.entries.toList()) { (k, v) ->
                    FilterChip(category == k, { vm.category.value = if (category == k) null else k; vm.load() }, label = { Text(v) })
                }
            }
            PullToRefreshBox(isRefreshing = refreshing, onRefresh = { vm.load(true) }, modifier = Modifier.fillMaxSize()) {
                when (val s = state) {
                    Load.Loading -> JobListSkeleton()
                    is Load.Failed -> LazyColumn(Modifier.fillMaxSize()) { item { ErrorState(s, { vm.load() }) } }
                    is Load.Ready -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                        if (s.data.groups.isEmpty()) item {
                            EmptyState(Icons.Outlined.EventAvailable, "Nothing closing soon", "No jobs with a last date in the next $days days. Remote jobs often stay open until filled.")
                        }
                        s.data.groups.forEach { g ->
                            stickyHeader(key = "h${g.date}") {
                                val d = (Dates.daysUntil(g.date) ?: 99L).toInt()
                                val color = when { d <= 1 -> JR.signals.danger; d <= 7 -> JR.signals.alert; else -> JR.signals.inkSoft }
                                Row(
                                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(horizontal = 20.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Spacer(Modifier.size(8.dp).background(color, CircleShape))
                                    Spacer(Modifier.width(10.dp))
                                    Text(Dates.relativeDay(g.date), style = MaterialTheme.typography.titleSmall)
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (d in 0..6) Dates.short(g.date) else "", style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft)
                                    Spacer(Modifier.weight(1f))
                                    Text("${g.jobs.size} ${if (g.jobs.size == 1) "job" else "jobs"}", style = MaterialTheme.typography.labelMedium, color = JR.signals.inkSoft)
                                }
                            }
                            itemsIndexed(g.jobs, key = { _, job -> "${g.date}-${job.id}" }) { i, job ->
                                Column {
                                    JobCard(
                                        job, saved = job.id in saved,
                                        onToggleSave = { scope.launch { container.toggleSave(job.id).onFailure { context.toast(it.userMessage()) } } },
                                        onClick = { nav.navigate(Routes.job(job.id)) },
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                                    )
                                    if (i % 8 == 7) com.sustainablesolution360.jobradar.ads.NativeAdCard(Modifier.padding(horizontal = 16.dp, vertical = 5.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
