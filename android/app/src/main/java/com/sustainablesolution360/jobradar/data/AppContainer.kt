package com.sustainablesolution360.jobradar.data

import android.content.Context
import com.sustainablesolution360.jobradar.data.model.Plan
import com.sustainablesolution360.jobradar.data.model.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Simple manual dependency container, created once in [com.sustainablesolution360.jobradar.JobRadarApp]. */
class AppContainer(context: Context) {
    val session = Session(context.applicationContext)
    val api = Api(tokenProvider = { session.token }, onUnauthorized = { session.signOut() })
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Live plan/pricing/payment accounts as set in the admin panel. */
    private val _plan = MutableStateFlow<Plan?>(null)
    val plan: StateFlow<Plan?> = _plan.asStateFlow()

    fun refreshPlan() = scope.launch { runCatching { api.plan() }.onSuccess { _plan.value = it } }

    /** Pull the latest account state (role, access, CV, preferences) and saved ids from the server. */
    fun refreshUser() = scope.launch {
        if (session.token == null) return@launch
        runCatching { api.me() }.onSuccess { session.updateUser(it) }
        runCatching { api.saved() }.onSuccess { list -> session.setSavedIds(list.map { it.id }.toSet()) }
    }

    suspend fun completeSignIn(token: String, user: User) {
        session.signIn(token, user)
        refreshUser()
    }

    /** Save or unsave with an optimistic UI update. Returns the new state. */
    suspend fun toggleSave(jobId: Int): Result<Boolean> {
        val wasSaved = jobId in session.savedIds.value
        session.toggleSavedLocal(jobId, !wasSaved)
        return runCatching {
            if (wasSaved) api.unsave(jobId) else api.save(jobId)
            !wasSaved
        }.onFailure { session.toggleSavedLocal(jobId, wasSaved) }
    }
}
