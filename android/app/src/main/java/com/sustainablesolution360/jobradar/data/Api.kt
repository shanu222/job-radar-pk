package com.sustainablesolution360.jobradar.data

import com.sustainablesolution360.jobradar.BuildConfig
import com.sustainablesolution360.jobradar.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.JsonNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** An error the user can read. Messages come from the API, which writes them for users. */
class ApiException(
    message: String,
    val status: Int,
    val needsVerification: Boolean = false,
    val sentTo: String? = null,
    val code: String? = null,
) : Exception(message) {
    val isOffline get() = status == 0
    val paymentRequired get() = status == 402 || code == "PAYMENT_REQUIRED"
}

val AppJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
    isLenient = true
}

class Api(private val tokenProvider: () -> String?, private val onUnauthorized: () -> Unit) {

    private val base: HttpUrl = BuildConfig.API_URL.trimEnd('/').toHttpUrl()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS) // CV parsing and AI replies can take a while
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("Accept", "application/json")
                .header("User-Agent", "JobRadarPK-Android/${BuildConfig.VERSION_NAME}")
            tokenProvider()?.let { req.header("Authorization", "Bearer $it") }
            chain.proceed(req.build())
        }
        .build()

    fun url(path: String, query: Map<String, Any?> = emptyMap()): HttpUrl {
        val b = base.newBuilder()
        path.trimStart('/').split('/').filter { it.isNotEmpty() }.forEach { b.addPathSegment(it) }
        query.forEach { (k, v) ->
            when (v) {
                null, false, "" -> Unit
                else -> b.addQueryParameter(k, v.toString())
            }
        }
        return b.build()
    }

    private suspend fun raw(method: String, path: String, query: Map<String, Any?> = emptyMap(), body: RequestBody? = null): String =
        withContext(Dispatchers.IO) {
            val request = Request.Builder().url(url(path, query)).method(
                method,
                body ?: if (method == "GET" || method == "DELETE") null else "{}".toRequestBody(jsonType),
            ).build()
            val response = try {
                client.newCall(request).execute()
            } catch (e: IOException) {
                throw ApiException("Can’t reach the server. Check your internet connection and try again.", 0)
            }
            response.use { res ->
                val text = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    val obj = runCatching { AppJson.parseToJsonElement(text).jsonObject }.getOrNull()
                    val err = (obj?.get("error") as? JsonPrimitive)?.contentOrNull
                    val msg = when {
                        err != null && res.code < 500 -> err
                        res.code == 429 -> "Too many requests. Please wait a moment and try again."
                        res.code >= 500 -> "Something went wrong on our side. Please try again in a minute."
                        else -> "Something went wrong. Please try again."
                    }
                    val needsVerification = (obj?.get("needsVerification") as? JsonPrimitive)?.booleanOrNull == true
                    if (res.code == 401 && !needsVerification && tokenProvider() != null && !path.startsWith("api/auth/login") && !path.startsWith("/api/auth/login")) onUnauthorized()
                    throw ApiException(
                        msg, res.code, needsVerification,
                        (obj?.get("sentTo") as? JsonPrimitive)?.contentOrNull,
                        (obj?.get("code") as? JsonPrimitive)?.contentOrNull,
                    )
                }
                text
            }
        }

    private suspend inline fun <reified T> get(path: String, query: Map<String, Any?> = emptyMap()): T =
        AppJson.decodeFromString(raw("GET", path, query))

    private suspend inline fun <reified T> send(method: String, path: String, body: JsonObject? = null): T =
        AppJson.decodeFromString(raw(method, path, body = (body ?: JsonObject(emptyMap())).toString().toRequestBody(jsonType)))

    // ── Auth ────────────────────────────────────────────────────────────────
    suspend fun login(email: String, password: String): AuthResponse =
        send("POST", "/api/auth/login", buildJsonObject { put("email", email); put("password", password) })

    suspend fun register(name: String, email: String, password: String, country: String, domicile: String?): AuthResponse =
        send("POST", "/api/auth/register", buildJsonObject {
            put("name", name); put("email", email); put("password", password); put("country", country)
            if (country == "PK" && domicile != null) put("domicile", domicile)
        })

    suspend fun verify(email: String, code: String): AuthResponse =
        send("POST", "/api/auth/verify", buildJsonObject { put("email", email); put("code", code) })

    suspend fun resendCode(email: String): SentTo =
        send("POST", "/api/auth/verify/resend", buildJsonObject { put("email", email) })

    suspend fun google(idToken: String): AuthResponse =
        send("POST", "/api/auth/google", buildJsonObject { put("idToken", idToken) })

    suspend fun me(): User = get<UserEnvelope>("/api/auth/me").user

    suspend fun updateMe(patch: JsonObject): UserEnvelope = send("PATCH", "/api/auth/me", patch)

    suspend fun changePassword(current: String?, next: String): AuthResponse =
        send("POST", "/api/auth/password", buildJsonObject { if (current != null) put("current", current); put("next", next) })

    suspend fun requestDelete(): SentTo = send("POST", "/api/auth/delete/request")
    suspend fun confirmDelete(code: String): SentTo =
        send("POST", "/api/auth/delete/confirm", buildJsonObject { put("code", code) })

    // ── Jobs ────────────────────────────────────────────────────────────────
    suspend fun jobs(query: Map<String, Any?>): JobsPage = get("/api/jobs", query)
    suspend fun job(id: Int): Job = get<JobEnvelope>("/api/jobs/$id").job
    suspend fun stats(): Stats = get("/api/jobs/stats")
    suspend fun deadlines(days: Int, category: String?, all: Boolean): Deadlines =
        get("/api/deadlines", mapOf("days" to days, "category" to category, "eligible" to if (all) "all" else null))

    suspend fun matches(category: String?, closing: Int?, remote: Boolean, minScore: Int = 40): List<Job> =
        get<JobsEnvelope>("/api/me/matches", mapOf("category" to category, "closing" to closing, "remote" to remote, "minScore" to minScore, "limit" to 80)).jobs

    // ── Tracker ─────────────────────────────────────────────────────────────
    suspend fun saved(): List<Job> = get<JobsEnvelope>("/api/me/saved").jobs
    suspend fun save(jobId: Int) { raw("POST", "/api/me/saved/$jobId") }
    suspend fun unsave(jobId: Int) { raw("DELETE", "/api/me/saved/$jobId") }
    suspend fun setStatus(jobId: Int, status: String) {
        raw("PATCH", "/api/me/saved/$jobId", body = buildJsonObject { put("status", status) }.toString().toRequestBody(jsonType))
    }

    // ── CV + AI ─────────────────────────────────────────────────────────────
    suspend fun uploadCv(fileName: String, mime: String, bytes: ByteArray): CvResult {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("cv", fileName, bytes.toRequestBody(mime.toMediaType()))
            .build()
        return AppJson.decodeFromString(raw("POST", "/api/me/cv", body = body))
    }

    suspend fun aiAvailable(): Boolean =
        runCatching { (AppJson.parseToJsonElement(raw("GET", "/api/me/ai/status")).jsonObject["available"] as? JsonPrimitive)?.booleanOrNull == true }.getOrDefault(false)

    suspend fun ai(kind: String, jobId: Int, refresh: Boolean): AiContent =
        AppJson.decodeFromString(raw("POST", "/api/me/ai/$kind/$jobId", mapOf("refresh" to if (refresh) "true" else null)))

    // ── Billing ─────────────────────────────────────────────────────────────
    suspend fun plan(): Plan = get("/api/billing/plan")
    suspend fun myPayments(): List<Payment> = get<PaymentsEnvelope>("/api/billing/payments").payments

    suspend fun submitPayment(method: String, txnId: String, sender: String, fileName: String, mime: String, bytes: ByteArray): Payment {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("method", method)
            .addFormDataPart("txn_id", txnId)
            .addFormDataPart("sender_number", sender)
            .addFormDataPart("screenshot", fileName, bytes.toRequestBody(mime.toMediaType()))
            .build()
        val obj = AppJson.parseToJsonElement(raw("POST", "/api/billing/payments", body = body)).jsonObject
        return AppJson.decodeFromJsonElement(Payment.serializer(), obj["payment"]!!)
    }

    // ── Admin ───────────────────────────────────────────────────────────────
    suspend fun adminOverview(): AdminOverview = get("/api/admin/overview")
    suspend fun adminPayments(status: String?): List<Payment> = get<PaymentsEnvelope>("/api/admin/payments", mapOf("status" to status)).payments
    fun screenshotUrl(paymentId: Int): String = url("/api/admin/payments/$paymentId/screenshot").toString()

    suspend fun reviewPayment(id: Int, approve: Boolean, note: String?, days: Int?) {
        send<JsonObject>("POST", "/api/admin/payments/$id/review", buildJsonObject {
            put("action", if (approve) "approve" else "reject")
            if (!note.isNullOrBlank()) put("note", note)
            if (approve && days != null) put("days", days)
        })
    }

    suspend fun adminUsers(q: String, filter: String?, page: Int): AdminUsers =
        get("/api/admin/users", mapOf("q" to q, "filter" to filter, "page" to page))

    suspend fun adminPatchUser(id: Int, patch: JsonObject) { send<JsonObject>("PATCH", "/api/admin/users/$id", patch) }
    suspend fun adminDeleteUser(id: Int) { raw("DELETE", "/api/admin/users/$id") }

    suspend fun adminSettings(): AdminSettings = get<AdminSettingsEnvelope>("/api/admin/settings").settings

    suspend fun adminSaveSettings(s: AdminSettings): AdminSettings = send<AdminSettingsEnvelope>("PUT", "/api/admin/settings", buildJsonObject {
        put("global_free", s.globalFree)
        put("price_pkr", s.pricePkr)
        put("plan_days", s.planDays)
        putJsonObject("easypaisa") { put("title", s.easypaisa.title); put("number", s.easypaisa.number) }
        putJsonObject("jazzcash") { put("title", s.jazzcash.title); put("number", s.jazzcash.number) }
        putJsonObject("bank") {
            put("title", s.bank.title); put("bank", s.bank.bank); put("accountNumber", s.bank.accountNumber)
            put("iban", s.bank.iban); put("branch", s.bank.branch)
        }
        put("payment_instructions", s.paymentInstructions)
        put("ai_daily_limit", s.aiDailyLimit)
    }).settings

    suspend fun adminSources(): List<SourceInfo> = get<SourcesEnvelope>("/api/admin/sources").sources
    suspend fun adminIngest() { raw("POST", "/api/admin/ingest") }
    suspend fun adminReminders() { raw("POST", "/api/admin/reminders") }
    suspend fun adminAudit(): List<AuditEntry> = get<AuditEnvelope>("/api/admin/audit").log
}

/** Small helpers for building PATCH bodies. */
fun patchOf(vararg pairs: Pair<String, Any?>): JsonObject = buildJsonObject {
    for ((k, v) in pairs) when (v) {
        null -> put(k, JsonNull)
        is Boolean -> put(k, v)
        is Int -> put(k, v)
        is String -> put(k, v)
        is List<*> -> putJsonArray(k) { v.forEach { add(it.toString()) } }
        else -> put(k, v.toString())
    }
}
