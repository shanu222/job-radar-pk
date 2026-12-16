package com.sustainablesolution360.jobradar.ui.screens.browse

import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import com.sustainablesolution360.jobradar.ui.currentUser
import com.sustainablesolution360.jobradar.ui.components.EmptyState
import com.sustainablesolution360.jobradar.ui.components.ErrorState
import com.sustainablesolution360.jobradar.ui.components.JobCard
import com.sustainablesolution360.jobradar.ui.components.JobListSkeleton
import com.sustainablesolution360.jobradar.ui.components.Load
import com.sustainablesolution360.jobradar.ui.components.toFailed
import com.sustainablesolution360.jobradar.ui.components.toast
import com.sustainablesolution360.jobradar.ui.components.userMessage
import com.sustainablesolution360.jobradar.ui.theme.JR
import kotlinx.coroutines.Job as CJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Filters(
    val q: String = "",
    val category: String? = null,
    val country: String? = null,     // "PK" | "INTL" | null
    val remote: Boolean = false,
    val deadline: String? = null,    // "3" | "7" | "30" | "has" | null
    val sort: String = "newest",     // newest | deadline | relevance
    val showAll: Boolean = false,    // include jobs the user may not be eligible for
    val cvOnly: Boolean = false,
) {
    val activeCount get() = listOf(country != null, remote, deadline != null, sort != "newest", showAll, cvOnly).count { it }
    fun query(page: Int) = mapOf(
        "q" to q.trim(), "category" to category, "country" to country, "remote" to if (remote) "true" else null,
        "deadline" to deadline, "sort" to sort, "eligible" to if (showAll) "all" else null, "cv" to if (cvOnly) "1" else null,
        "page" to page, "size" to 20,
    )
}

data class BrowseState(
    val load: Load<Unit> = Load.Loading,
    val jobs: List<Job> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val pages: Int = 1,
    val loadingMore: Boolean = false,
    val refreshing: Boolean = false,
)

class BrowseViewModel(private val c: AppContainer, category: String, q: String) : ViewModel() {
    private val _filters = MutableStateFlow(Filters(q = q, category = category.ifBlank { null }))
    val filters = _filters.asStateFlow()
    private val _state = MutableStateFlow(BrowseState())
    val state = _state.asStateFlow()
    private var job: CJob? = null

    init { reload() }

    fun update(f: Filters, debounce: Boolean = false) {
        _filters.value = f
        reload(debounce)
    }

    fun reload(debounce: Boolean = false, pull: Boolean = false) {
        job?.cancel()
        job = viewModelScope.launch {
            if (debounce) delay(350)
            if (pull) _state.update { it.copy(refreshing = true) } else _state.update { it.copy(load = Load.Loading) }
            runCatching { c.api.jobs(_filters.value.query(1)) }
                .onSuccess { p -> _state.value = BrowseState(Load.Ready(Unit), p.jobs, p.total, p.page, p.pages) }
                .onFailure { e -> _state.update { it.copy(load = e.toFailed(), refreshing = false) } }
        }
    }

    fun loadMore() {
        val s = _state.value
        if (s.loadingMore || s.page >= s.pages || s.load !is Load.Ready) return
        _state.update { it.copy(loadingMore = true) }
        viewModelScope.launch {
            runCatching { c.api.jobs(_filters.value.query(s.page + 1)) }
                .onSuccess { p -> _state.update { st -> st.copy(jobs = (st.jobs + p.jobs).distinctBy { it.id }, page = p.page, pages = p.pages, loadingMore = false) } }
                .onFailure { _state.update { it.copy(loadingMore = false) } }
        }
    }
}

@Composable
fun BrowseScreen(nav: NavController, initialCategory: String, initialQuery: String) {
    val container = LocalContainer.current
    val vm: BrowseViewModel = viewModel(key = "browse") { BrowseViewModel(container, initialCategory, initialQuery) }
    val f by vm.filters.collectAsState()
    val s by vm.state.collectAsState()
    val saved by container.session.savedIds.collectAsState()
    val user = currentUser()
    val canCv = user?.access?.active == true && user?.hasCv == true
    var sheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val list = rememberLazyListState()

    // When opened from a Home category tile while already on this tab
    LaunchedEffect(initialCategory, initialQuery) {
        if (initialCategory.isNotBlank() && initialCategory != f.category) vm.update(f.copy(category = initialCategory))
    }

    val nearEnd by remember { derivedStateOf { list.layoutInfo.visibleItemsInfo.lastOrNull()?.index?.let { it >= list.layoutInfo.totalItemsCount - 5 } == true } }
    LaunchedEffect(nearEnd) { if (nearEnd) vm.loadMore() }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        // Search bar
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            TextField(
                value = f.q,
                onValueChange = { vm.update(f.copy(q = it), debounce = true) },
                placeholder = { Text("Search jobs, skills, organisations") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = { if (f.q.isNotEmpty()) IconButton(onClick = { vm.update(f.copy(q = "")) }) { Icon(Icons.Outlined.Close, "Clear") } },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { sheet = true }) {
                BadgedBox(badge = { if (f.activeCount > 0) Badge { Text("${f.activeCount}") } }) { Icon(Icons.Outlined.Tune, "Filters") }
            }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(f.category == null, { vm.update(f.copy(category = null)) }, label = { Text("All") }) }
            items(Reference.categories.entries.toList()) { (k, v) ->
                FilterChip(f.category == k, { vm.update(f.copy(category = if (f.category == k) null else k)) }, label = { Text(v) })
            }
        }
        if (s.load is Load.Ready) {
            Text(
                "%,d jobs".format(s.total) + if (f.cvOnly) " that fit your CV" else if (!f.showAll) " you can apply for" else "",
                style = MaterialTheme.typography.labelMedium, color = JR.signals.inkSoft, modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
            )
        }
        PullToRefreshBox(isRefreshing = s.refreshing, onRefresh = { vm.reload(pull = true) }, modifier = Modifier.fillMaxSize()) {
            when (val l = s.load) {
                Load.Loading -> JobListSkeleton()
                is Load.Failed -> LazyColumn(Modifier.fillMaxSize()) { item { ErrorState(l, { vm.reload() }) } }
                is Load.Ready -> LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp)) {
                    if (s.jobs.isEmpty()) item {
                        EmptyState(
                            Icons.Outlined.SearchOff, "No jobs found",
                            if (f.q.isNotBlank()) "Nothing matches “${f.q}”. Try a shorter word or remove some filters." else "Try removing some filters.",
                            action = if (f.activeCount > 0 || f.category != null) "Clear filters" else null,
                            onAction = { vm.update(Filters(q = f.q)) },
                        )
                    }
                    itemsIndexed(s.jobs, key = { _, job -> job.id }) { i, job ->
                        Column(Modifier.animateItem()) {
                            JobCard(
                                job, saved = job.id in saved,
                                onToggleSave = { scope.launch { container.toggleSave(job.id).onFailure { context.toast(it.userMessage()) } } },
                                onClick = { nav.navigate(Routes.job(job.id)) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                            )
                            if (i % 8 == 7) com.sustainablesolution360.jobradar.ads.NativeAdCard(Modifier.padding(horizontal = 16.dp, vertical = 5.dp))
                        }
                    }
                    if (s.loadingMore) item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) }
                    }
                }
            }
        }
    }

    if (sheet) FilterSheet(f, canCv, onDismiss = { sheet = false }, onApply = { vm.update(it); sheet = false })
}

@Composable
private fun FilterSheet(initial: Filters, canCv: Boolean, onDismiss: () -> Unit, onApply: (Filters) -> Unit) {
    var f by remember { mutableStateOf(initial) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding()) {
            Text("Filters", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            Text("Sort by", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            val sorts = listOf("newest" to "Newest", "deadline" to "Last date", "relevance" to "Relevance")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                sorts.forEachIndexed { i, (k, v) ->
                    SegmentedButton(selected = f.sort == k, onClick = { f = f.copy(sort = k) }, shape = SegmentedButtonDefaults.itemShape(i, sorts.size)) { Text(v) }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("Where", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to "Anywhere", "PK" to "Pakistan", "INTL" to "International").forEach { (k, v) ->
                    FilterChip(f.country == k, { f = f.copy(country = k) }, label = { Text(v) })
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Last date", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(null to "Any", "3" to "3 days", "7" to "7 days", "30" to "30 days", "has" to "Has a last date").forEach { (k, v) ->
                    FilterChip(f.deadline == k, { f = f.copy(deadline = k) }, label = { Text(v) })
                }
            }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = JR.signals.line)
            SwitchRow("Remote only", "Work from home jobs", f.remote) { f = f.copy(remote = it) }
            if (canCv) SwitchRow("Only jobs that fit my CV", "Ranked by match score", f.cvOnly) { f = f.copy(cvOnly = it) }
            SwitchRow("Show jobs I may not be eligible for", "Other provinces’ quotas, region-locked remote jobs", f.showAll) { f = f.copy(showAll = it) }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { f = Filters(q = initial.q, category = initial.category) }, modifier = Modifier.weight(1f).height(50.dp)) { Text("Reset") }
                Button(onClick = { onApply(f) }, modifier = Modifier.weight(1f).height(50.dp)) { Text("Show jobs") }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle, color = JR.signals.inkSoft) },
        trailingContent = { Switch(checked, onChange) },
        colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
        modifier = Modifier.padding(horizontal = 0.dp),
    )
}
