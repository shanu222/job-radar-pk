package com.sustainablesolution360.jobradar.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

// Mirrors the JSON returned by the JobRadar PK backend (backend/src/routes/*.js).
// Every field is optional/defaulted so a new field on the server never breaks the app.

@Serializable
data class Access(
    val active: Boolean = false,
    val reason: String? = null,
    @SerialName("paid_until") val paidUntil: String? = null,
    @SerialName("will_renew") val willRenew: Boolean? = null,
    /** false = the admin switched subscriptions off: every feature is free and nothing about Pro is shown. */
    val subscriptions: Boolean = true,
    /** Show AdMob ads to this user (admin switch on, and the user hasn't paid). */
    @SerialName("show_ads") val showAds: Boolean = false,
    /** AI results unlocked by watching rewarded ads. */
    @SerialName("ai_credits") val aiCredits: Int = 0,
)

@Serializable
data class User(
    val id: Int,
    val email: String,
    val name: String? = null,
    val role: String = "user",
    val skills: List<String>? = null,
    val titles: List<String>? = null,
    @SerialName("experience_years") val experienceYears: Int? = null,
    @SerialName("pref_locations") val prefLocations: List<String>? = null,
    @SerialName("pref_categories") val prefCategories: List<String>? = null,
    @SerialName("email_alerts") val emailAlerts: Boolean? = true,
    @SerialName("has_cv") val hasCv: Boolean = false,
    val google: Boolean = false,
    @SerialName("has_password") val hasPassword: Boolean = true,
    val country: String? = null,
    val domicile: String? = null,
    @SerialName("is_free") val isFree: Boolean? = false,
    @SerialName("paid_until") val paidUntil: String? = null,
    @SerialName("play_until") val playUntil: String? = null,
    @SerialName("play_will_renew") val playWillRenew: Boolean? = null,
    val access: Access = Access(),
) {
    val isAdmin get() = role == "admin"
    val firstName get() = name?.trim()?.split(" ")?.firstOrNull()?.takeIf { it.isNotBlank() } ?: email.substringBefore("@")
}

@Serializable
data class AuthResponse(val token: String? = null, val user: User? = null)

@Serializable
data class UserEnvelope(val user: User, val searching: Boolean = false)

@Serializable
data class Position(
    val title: String? = null,
    val bps: String? = null,
    val count: Int? = null,
    val qualification: String? = null,
    val experience: String? = null,
    @SerialName("age_limit") val ageLimit: String? = null,
    @SerialName("domicile_quota") val domicileQuota: String? = null,
    val salary: String? = null,
    val single: Boolean? = null,
)

@Serializable
data class JobDetails(
    val summary: String? = null,
    val organization: String? = null,
    val positions: List<Position>? = null,
    val requirements: List<String>? = null,
    val responsibilities: List<String>? = null,
    @SerialName("how_to_apply") val howToApply: List<String>? = null,
    @SerialName("apply_url") val applyUrl: String? = null,
    @SerialName("test_service") val testService: String? = null,
    val fee: String? = null,
    val location: String? = null,
    @SerialName("applicant_location") val applicantLocation: String? = null,
)

@Serializable
data class Job(
    val id: Int,
    val source: String = "",
    val title: String = "",
    val company: String? = null,
    val location: String? = null,
    val country: String? = null,
    val category: String = "private",
    @SerialName("is_remote") val isRemote: Boolean? = false,
    val tags: List<String>? = null,
    val salary: String? = null,
    val url: String = "",
    @SerialName("posted_at") val postedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val deadline: String? = null,
    @SerialName("deadline_estimated") val deadlineEstimated: Boolean? = null,
    val eligible: List<String>? = null,
    val domiciles: List<String>? = null,
    val summary: String? = null,
    val snippet: String? = null,
    @SerialName("days_left") val daysLeft: Int? = null,
    val description: String? = null,
    val details: JobDetails? = null,
    @SerialName("details_status") val detailsStatus: String? = null,
    @SerialName("details_pending") val detailsPending: Boolean = false,
    val score: Double? = null,
    val relevant: Boolean? = null,
    val matchedSkills: List<String>? = null,
    val missingSkills: List<String>? = null,
    @SerialName("matched_position") val matchedPosition: Position? = null,
    // Tracker fields
    val status: String? = null,
    @SerialName("saved_at") val savedAt: String? = null,
)

@Serializable
data class JobsPage(
    val jobs: List<Job> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val pages: Int = 1,
    val mode: String? = null,
)

@Serializable
data class JobEnvelope(val job: Job)

@Serializable
data class JobsEnvelope(val jobs: List<Job> = emptyList(), val profileReady: Boolean? = null)

@Serializable
data class DeadlineGroup(val date: String, val jobs: List<Job> = emptyList())

@Serializable
data class Deadlines(val days: Int = 14, val groups: List<DeadlineGroup> = emptyList())

@Serializable
data class Stats(
    val total: Int = 0,
    val govt: Int = 0,
    val private: Int = 0,
    val remote: Int = 0,
    val freelance: Int = 0,
    val pakistan: Int = 0,
    @SerialName("closing_week") val closingWeek: Int = 0,
    @SerialName("new_today") val newToday: Int = 0,
)

@Serializable
data class WalletAccount(val title: String = "", val number: String = "")

@Serializable
data class BankAccount(
    val title: String = "",
    val bank: String = "",
    val accountNumber: String = "",
    val iban: String = "",
    val branch: String = "",
)

@Serializable
data class Plan(
    @SerialName("global_free") val globalFree: Boolean = false,
    @SerialName("price_pkr") val pricePkr: Int = 1000,
    @SerialName("plan_days") val planDays: Int = 30,
    val easypaisa: WalletAccount? = null,
    val jazzcash: WalletAccount? = null,
    val bank: BankAccount? = null,
    @SerialName("payment_instructions") val paymentInstructions: String? = null,
    val billing: String? = null,
    @SerialName("play_store_url") val playStoreUrl: String? = null,
    @SerialName("revenuecat_android_key") val revenuecatAndroidKey: String? = null,
    @SerialName("subscriptions_enabled") val subscriptionsEnabled: Boolean = true,
    @SerialName("ads_enabled") val adsEnabled: Boolean = true,
)

@Serializable
data class Payment(
    val id: Int,
    val method: String = "",
    val amount: Int? = null,
    @SerialName("txn_id") val txnId: String = "",
    @SerialName("sender_number") val senderNumber: String? = null,
    val status: String = "pending",
    @SerialName("admin_note") val adminNote: String? = null,
    @SerialName("days_granted") val daysGranted: Int? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("reviewed_at") val reviewedAt: String? = null,
    // Admin-only fields
    @SerialName("user_id") val userId: Int? = null,
    val email: String? = null,
    val name: String? = null,
    @SerialName("paid_until") val paidUntil: String? = null,
    @SerialName("approved_before") val approvedBefore: Int? = null,
)

@Serializable
data class PaymentsEnvelope(val payments: List<Payment> = emptyList())

@Serializable
data class CvResult(val user: User, val extracted: CvExtract? = null, val searching: Boolean = false)

@Serializable
data class CvExtract(
    val skills: List<String>? = null,
    val titles: List<String>? = null,
    @SerialName("experience_years") val experienceYears: Int? = null,
)

@Serializable
data class AiContent(val content: String = "", val cached: Boolean = false)

@Serializable
data class SentTo(val sentTo: String? = null, val ok: Boolean? = null)

// ── Admin ────────────────────────────────────────────────────────────────────

@Serializable
data class AdminOverview(
    val users: UserCounts = UserCounts(),
    val payments: PaymentCounts = PaymentCounts(),
    val jobs: JobCounts = JobCounts(),
    @SerialName("global_free") val globalFree: Boolean = false,
    @SerialName("ads_enabled") val adsEnabled: Boolean = true,
    val ai: Boolean = false,
    val email: Boolean = false,
    val revenuecat: Boolean = false,
)

@Serializable
data class UserCounts(
    val users: Int = 0,
    @SerialName("new_week") val newWeek: Int = 0,
    val paying: Int = 0,
    @SerialName("play_subscribers") val playSubscribers: Int = 0,
    @SerialName("play_cancelling") val playCancelling: Int = 0,
    @SerialName("free_users") val freeUsers: Int = 0,
    @SerialName("with_cv") val withCv: Int = 0,
    val disabled: Int = 0,
)

@Serializable
data class PaymentCounts(
    val pending: Int = 0,
    @SerialName("revenue_month") val revenueMonth: Int = 0,
    @SerialName("revenue_total") val revenueTotal: Int = 0,
)

@Serializable
data class JobCounts(val jobs: Int = 0, @SerialName("jobs_today") val jobsToday: Int = 0)

@Serializable
data class AdminUser(
    val id: Int,
    val email: String,
    val name: String? = null,
    val role: String = "user",
    @SerialName("is_free") val isFree: Boolean? = false,
    @SerialName("paid_until") val paidUntil: String? = null,
    @SerialName("play_until") val playUntil: String? = null,
    @SerialName("play_will_renew") val playWillRenew: Boolean? = null,
    val disabled: Boolean? = false,
    @SerialName("email_alerts") val emailAlerts: Boolean? = true,
    @SerialName("email_verified") val emailVerified: Boolean? = true,
    val google: Boolean? = false,
    @SerialName("has_cv") val hasCv: Boolean? = false,
    val skills: List<String>? = null,
    val titles: List<String>? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("last_login") val lastLogin: String? = null,
)

@Serializable
data class AdminUsers(val users: List<AdminUser> = emptyList(), val total: Int = 0, val page: Int = 1)

@Serializable
data class AdminSettings(
    @SerialName("global_free") val globalFree: Boolean = false,
    @SerialName("ads_enabled") val adsEnabled: Boolean = true,
    @SerialName("price_pkr") val pricePkr: Int = 1000,
    @SerialName("plan_days") val planDays: Int = 30,
    val easypaisa: WalletAccount = WalletAccount(),
    val jazzcash: WalletAccount = WalletAccount(),
    val bank: BankAccount = BankAccount(),
    @SerialName("payment_instructions") val paymentInstructions: String = "",
    @SerialName("ai_daily_limit") val aiDailyLimit: Int = 20,
)

@Serializable
data class AdminSettingsEnvelope(val settings: AdminSettings)

@Serializable
data class SourceRun(
    val fetched: Int? = null,
    val upserted: Int? = null,
    val error: String? = null,
    @SerialName("ran_at") val ranAt: String? = null,
)

@Serializable
data class SourceInfo(val name: String, val label: String? = null, val enabled: Boolean = true, val last: SourceRun? = null)

@Serializable
data class SourcesEnvelope(val sources: List<SourceInfo> = emptyList())

@Serializable
data class AuditEntry(
    val id: Int,
    val action: String = "",
    val target: String? = null,
    val detail: JsonElement? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val admin: String? = null,
)

@Serializable
data class AuditEnvelope(val log: List<AuditEntry> = emptyList())
