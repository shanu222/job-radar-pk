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
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Simple manual dependency container, created once in [com.sustainablesolution360.jobradar.JobRadarApp]. */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext
    val session = Session(context.applicationContext)
    val api = Api(tokenProvider = { session.token }, onUnauthorized = { session.signOut() })
    val billing = Billing(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    init {
        billing.configure()
        // Google Play reported a change (purchase, renewal, cancellation, refund): let the backend re-read it
        billing.onCustomerInfo = { syncBilling() }
        // "Deadline reminders" switch in Profile turns phone notifications on/off for this device
        scope.launch {
            session.notificationsEnabled.drop(1).collect { on ->
                if (session.token == null) return@collect
                if (on) com.sustainablesolution360.jobradar.push.Push.register(appContext) else com.sustainablesolution360.jobradar.push.Push.unregister(appContext)
            }
        }
        // Keep RevenueCat's user in step with the signed-in JobRadar account
        scope.launch {
            var lastId: Int? = null
            session.state.collect { st ->
                when (st) {
                    is SessionState.SignedIn -> if (st.user.id != lastId) {
                        lastId = st.user.id; billing.identify(st.user.id); syncBilling()
                        if (session.notificationsEnabled.first()) com.sustainablesolution360.jobradar.push.Push.register(appContext)
                    }
                    SessionState.SignedOut -> if (lastId != null) {
                        lastId = null; billing.reset()
                        com.sustainablesolution360.jobradar.push.Push.unregister(appContext)
                    }
                    SessionState.Loading -> Unit
                }
            }
        }
    }

    /** Ask the backend to re-read this account's Google Play subscription and update the user. */
    fun syncBilling() = scope.launch {
        if (session.token == null || !billing.enabled) return@launch
        runCatching { api.syncBilling() }.onSuccess { session.updateUser(it) }
    }

    /** Live plan/pricing/payment accounts as set in the admin panel. */
    private val _plan = MutableStateFlow<Plan?>(null)
    val plan: StateFlow<Plan?> = _plan.asStateFlow()

    fun refreshPlan() = scope.launch {
        runCatching { api.plan() }.onSuccess { p ->
            _plan.value = p
            // Billing key comes from the server, so subscriptions switch on without an app update
            if (billing.configure(p.revenuecatAndroidKey)) session.user?.let { billing.identify(it.id); syncBilling() }
        }
    }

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
