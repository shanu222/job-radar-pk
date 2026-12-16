package com.sustainablesolution360.jobradar.ui.screens.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.sustainablesolution360.jobradar.data.AppContainer
import com.sustainablesolution360.jobradar.data.Reference
import com.sustainablesolution360.jobradar.data.model.Job
import com.sustainablesolution360.jobradar.ui.LocalContainer
import com.sustainablesolution360.jobradar.ui.Routes
import com.sustainablesolution360.jobradar.ui.components.BackTopBar
import com.sustainablesolution360.jobradar.ui.components.EmptyState
import com.sustainablesolution360.jobradar.ui.components.ErrorState
import com.sustainablesolution360.jobradar.ui.components.JobCard
import com.sustainablesolution360.jobradar.ui.components.JobListSkeleton
import com.sustainablesolution360.jobradar.ui.components.Load
import com.sustainablesolution360.jobradar.ui.components.toFailed
import com.sustainablesolution360.jobradar.ui.components.toast
import com.sustainablesolution360.jobradar.ui.components.userMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MatchesViewModel(private val c: AppContainer) : ViewModel() {
    val category = MutableStateFlow<String?>(null)
    val closingSoon = MutableStateFlow(false)
    val remoteOnly = MutableStateFlow(false)
    private val _state = MutableStateFlow<Load<List<Job>>>(Load.Loading)
    val state = _state.asStateFlow()
    val refreshing = MutableStateFlow(false)

    init { load() }

    fun load(pull: Boolean = false) {
        if (pull) refreshing.value = true else _state.value = Load.Loading
        viewModelScope.launch {
            _state.value = runCatching { c.api.matches(category.value, if (closingSoon.value) 7 else null, remoteOnly.value) }
                .fold({ Load.Ready(it) }, { it.toFailed() })
            refreshing.value = false
        }
    }
}

@Composable
fun MatchesScreen(nav: NavController) {
    val container = LocalContainer.current
    val vm: MatchesViewModel = viewModel { MatchesViewModel(container) }
    val state by vm.state.collectAsState()
    val category by vm.category.collectAsState()
    val closing by vm.closingSoon.collectAsState()
    val remote by vm.remoteOnly.collectAsState()
    val refreshing by vm.refreshing.collectAsState()
    val saved by container.session.savedIds.collectAsState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = { BackTopBar("My matches", onBack = { nav.popBackStack() }, subtitle = "Jobs ranked against your CV", scroll = scroll) },
    ) { pad ->
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = { vm.load(true) }, modifier = Modifier.padding(pad).fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(category == null, { vm.category.value = null; vm.load() }, label = { Text("All") }) }
                        items(Reference.categories.entries.toList()) { (k, v) ->
                            FilterChip(category == k, { vm.category.value = if (category == k) null else k; vm.load() }, label = { Text(v) })
                        }
                        item { FilterChip(closing, { vm.closingSoon.value = !closing; vm.load() }, label = { Text("Closing in 7 days") }) }
                        item { FilterChip(remote, { vm.remoteOnly.value = !remote; vm.load() }, label = { Text("Remote only") }) }
                    }
                }
                when (val s = state) {
                    Load.Loading -> item { JobListSkeleton() }
                    is Load.Failed -> item {
                        if (s.paymentRequired) EmptyState(
                            Icons.Outlined.Lock, "CV matching is a Pro feature",
                            "Subscribe to JobRadar Pro to see jobs ranked against your CV.",
                            action = "Get Pro", onAction = { nav.navigate(Routes.BILLING) },
                        ) else ErrorState(s, { vm.load() })
                    }
                    is Load.Ready -> if (s.data.isEmpty()) item {
                        val hasCv = container.session.user?.hasCv == true
                        if (!hasCv) EmptyState(Icons.Outlined.Description, "Upload your CV first", "We read your skills and job titles to find jobs that really fit.", action = "Upload CV", onAction = { nav.navigate(Routes.CV) })
                        else EmptyState(Icons.Outlined.SearchOff, "No strong matches yet", "New jobs arrive every 3 hours. Try removing a filter, or add more skills and job titles to your profile.", action = "Edit profile", onAction = { nav.navigate(Routes.PREFS) })
                    } else itemsIndexed(s.data, key = { _, job -> job.id }) { i, job ->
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
