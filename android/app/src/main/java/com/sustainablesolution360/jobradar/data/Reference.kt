package com.sustainablesolution360.jobradar.data

import com.sustainablesolution360.jobradar.data.model.Job
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Same lists as backend/src/lib/eligibility.js. */
object Reference {
    val provinces = linkedMapOf(
        "punjab" to "Punjab", "sindh" to "Sindh", "kp" to "Khyber Pakhtunkhwa", "balochistan" to "Balochistan",
        "ict" to "Islamabad (ICT)", "gb" to "Gilgit-Baltistan", "ajk" to "Azad Jammu & Kashmir", "merged" to "Merged Districts (ex-FATA)",
    )

    val countries = linkedMapOf(
        "PK" to "Pakistan", "IN" to "India", "BD" to "Bangladesh", "LK" to "Sri Lanka", "NP" to "Nepal", "AF" to "Afghanistan",
        "AE" to "United Arab Emirates", "SA" to "Saudi Arabia", "QA" to "Qatar", "KW" to "Kuwait", "OM" to "Oman", "BH" to "Bahrain",
        "TR" to "Turkey", "EG" to "Egypt", "GB" to "United Kingdom", "IE" to "Ireland", "DE" to "Germany", "FR" to "France",
        "NL" to "Netherlands", "IT" to "Italy", "ES" to "Spain", "SE" to "Sweden", "US" to "United States", "CA" to "Canada",
        "AU" to "Australia", "NZ" to "New Zealand", "MY" to "Malaysia", "SG" to "Singapore", "CN" to "China", "JP" to "Japan",
        "PH" to "Philippines", "ID" to "Indonesia", "NG" to "Nigeria", "KE" to "Kenya", "ZA" to "South Africa",
    )

    val categories = linkedMapOf(
        "govt" to "Government", "private" to "Private / NGO", "remote" to "Remote", "freelance" to "Freelance",
    )

    val sources = mapOf(
        "pkgov" to "Commission website", "jsearch" to "Google Jobs", "reliefweb" to "ReliefWeb", "remotive" to "Remotive",
        "remoteok" to "Remote OK", "arbeitnow" to "Arbeitnow", "jobicy" to "Jobicy", "himalayas" to "Himalayas", "rss" to "RSS", "reddit" to "Reddit",
    )

    val statuses = linkedMapOf(
        "saved" to "To apply", "applied" to "Applied", "interview" to "Interview", "offer" to "Offer", "rejected" to "Closed",
    )

    fun categoryLabel(c: String?) = categories[c] ?: "Private / NGO"
    fun sourceLabel(s: String?) = sources[s] ?: s.orEmpty().replaceFirstChar { it.uppercase() }
}

object Dates {
    private val dayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val full = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
    private val weekday = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)

    fun parseDate(s: String?): LocalDate? = s?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    fun parseInstant(s: String?): Instant? = s?.let {
        runCatching { OffsetDateTime.parse(it).toInstant() }.getOrNull() ?: runCatching { Instant.parse(it) }.getOrNull()
    }

    fun full(s: String?): String = parseDate(s)?.format(full).orEmpty()
    fun short(s: String?): String = parseDate(s)?.format(dayMonth).orEmpty()

    fun ago(s: String?): String {
        val t = parseInstant(s) ?: return ""
        val secs = ChronoUnit.SECONDS.between(t, Instant.now()).coerceAtLeast(0)
        return when {
            secs < 3600 -> "${(secs / 60).coerceAtLeast(1)}m ago"
            secs < 86400 -> "${secs / 3600}h ago"
            secs < 86400 * 30 -> "${secs / 86400}d ago"
            else -> t.atZone(java.time.ZoneId.systemDefault()).toLocalDate().format(dayMonth)
        }
    }

    /** "Today", "Tomorrow", "Friday", or "Fri, 19 Dec 2026" for deadline group headers. */
    fun relativeDay(s: String?): String {
        val d = parseDate(s) ?: return ""
        val diff = ChronoUnit.DAYS.between(LocalDate.now(), d)
        return when {
            diff == 0L -> "Today"
            diff == 1L -> "Tomorrow"
            diff in 2..6 -> d.format(weekday)
            else -> d.format(full)
        }
    }

    fun daysUntil(s: String?): Long? = parseDate(s)?.let { ChronoUnit.DAYS.between(LocalDate.now(), it) }
}

fun Job.daysLeftSafe(): Int? = daysLeft ?: Dates.daysUntil(deadline)?.toInt()

fun Job.deadlineText(): String {
    val d = daysLeftSafe() ?: return "Open until filled"
    return when {
        d < 0 -> "Closed"
        d == 0 -> "Closes today"
        d == 1 -> "Closes tomorrow"
        else -> "$d days left"
    }
}

/** Who can apply, in plain words (mirrors frontend/lib/places.js eligibilityLabel roughly). */
fun Job.whoCanApply(): String? {
    val e = eligible.orEmpty()
    return when {
        "WORLD" in e -> if (country == "PK") null else "Worldwide"
        "VISA" in e -> "Visa sponsorship"
        domiciles.orEmpty().isNotEmpty() && "ALL" !in domiciles.orEmpty() ->
            domiciles.orEmpty().mapNotNull { Reference.provinces[it] }.take(2).joinToString(" · ").ifBlank { null }?.let { "Domicile: $it" }
        else -> null
    }
}

fun Job.displayTitle(): String {
    val p = matchedPosition
    return if (p != null && p.single != true && !p.title.isNullOrBlank()) p.title else title
}
