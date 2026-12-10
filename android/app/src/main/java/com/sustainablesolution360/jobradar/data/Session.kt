package com.sustainablesolution360.jobradar.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sustainablesolution360.jobradar.data.model.Job
import com.sustainablesolution360.jobradar.data.model.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer

private val Context.sessionStore by preferencesDataStore("session")
private val Context.prefsStore by preferencesDataStore("prefs")

enum class ThemeMode { System, Light, Dark }

sealed interface SessionState {
    data object Loading : SessionState
    data object SignedOut : SessionState
    data class SignedIn(val user: User) : SessionState
}

/**
 * Holds the signed-in user. The token lives in app-private DataStore (excluded from backups).
 * The cached user lets the app open instantly offline; it is refreshed from the server on every start/resume,
 * so plan changes made by the admin (free access, extra days, suspension) apply right away.
 */
class Session(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val tokenKey = stringPreferencesKey("token")
    private val userKey = stringPreferencesKey("user")
    private val themeKey = stringPreferencesKey("theme")
    private val notifyKey = booleanPreferencesKey("notify")
    private val notifiedKey = stringSetPreferencesKey("notified")
    private val seenMatchesKey = stringSetPreferencesKey("seen_matches")
    private val savedIdsKey = stringSetPreferencesKey("saved_ids")
    private val homeCacheKey = stringPreferencesKey("home_cache")
    private val onboardedKey = booleanPreferencesKey("onboarded")

    @Volatile var token: String? = null
        private set

    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private val _savedIds = MutableStateFlow<Set<Int>>(emptySet())
    val savedIds: StateFlow<Set<Int>> = _savedIds.asStateFlow()

    val theme = context.prefsStore.data.map { p -> runCatching { ThemeMode.valueOf(p[themeKey] ?: "System") }.getOrDefault(ThemeMode.System) }
    val notificationsEnabled = context.prefsStore.data.map { it[notifyKey] ?: true }
    val onboarded = context.prefsStore.data.map { it[onboardedKey] ?: false }

    suspend fun load() {
        val p = context.sessionStore.data.first()
        token = p[tokenKey]
        val user = p[userKey]?.let { runCatching { AppJson.decodeFromString(User.serializer(), it) }.getOrNull() }
        _savedIds.value = p[savedIdsKey].orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
        _state.value = if (token != null && user != null) SessionState.SignedIn(user) else SessionState.SignedOut
    }

    val user: User? get() = (state.value as? SessionState.SignedIn)?.user

    suspend fun signIn(token: String, user: User) {
        this.token = token
        context.sessionStore.edit {
            it[tokenKey] = token
            it[userKey] = AppJson.encodeToString(User.serializer(), user)
        }
        _state.value = SessionState.SignedIn(user)
    }

    fun updateUser(user: User) {
        if (token == null) return
        _state.value = SessionState.SignedIn(user)
        scope.launch { context.sessionStore.edit { it[userKey] = AppJson.encodeToString(User.serializer(), user) } }
    }

    fun setSavedIds(ids: Set<Int>) {
        _savedIds.value = ids
        scope.launch { context.sessionStore.edit { it[savedIdsKey] = ids.map(Int::toString).toSet() } }
    }

    fun toggleSavedLocal(id: Int, saved: Boolean) = setSavedIds(if (saved) _savedIds.value + id else _savedIds.value - id)

    fun signOut() {
        token = null
        _state.value = SessionState.SignedOut
        _savedIds.update { emptySet() }
        scope.launch { context.sessionStore.edit { it.clear() } }
    }

    suspend fun setTheme(mode: ThemeMode) { context.prefsStore.edit { it[themeKey] = mode.name } }
    suspend fun setNotifications(on: Boolean) { context.prefsStore.edit { it[notifyKey] = on } }
    suspend fun setOnboarded() { context.prefsStore.edit { it[onboardedKey] = true } }

    // Remembering what was already notified, so a reminder is never repeated
    suspend fun notified(): Set<String> = context.prefsStore.data.first()[notifiedKey].orEmpty()
    suspend fun addNotified(keys: Collection<String>) {
        context.prefsStore.edit { p -> p[notifiedKey] = (p[notifiedKey].orEmpty() + keys).toList().takeLast(400).toSet() }
    }
    suspend fun seenMatches(): Set<String> = context.prefsStore.data.first()[seenMatchesKey].orEmpty()
    suspend fun setSeenMatches(ids: Collection<String>) {
        context.prefsStore.edit { it[seenMatchesKey] = ids.toList().takeLast(500).toSet() }
    }

    // Last home feed, shown immediately (and offline) while fresh data loads
    suspend fun cachedHome(): List<Job> = context.sessionStore.data.first()[homeCacheKey]
        ?.let { runCatching { AppJson.decodeFromString(ListSerializer(Job.serializer()), it) }.getOrNull() }.orEmpty()

    fun cacheHome(jobs: List<Job>) {
        scope.launch { context.sessionStore.edit { it[homeCacheKey] = AppJson.encodeToString(ListSerializer(Job.serializer()), jobs.take(30)) } }
    }
}
