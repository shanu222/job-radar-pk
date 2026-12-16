package com.sustainablesolution360.jobradar.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import android.widget.Toast
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.sustainablesolution360.jobradar.BuildConfig
import com.sustainablesolution360.jobradar.data.Dates
import com.sustainablesolution360.jobradar.data.model.Job
import java.time.ZoneId

fun Context.openUrl(url: String) {
    if (url.isBlank()) return
    val uri = Uri.parse(url)
    try {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .setDefaultColorSchemeParams(CustomTabColorSchemeParams.Builder().setToolbarColor(0xFF0E2A52.toInt()).build())
            .build()
            .launchUrl(this, uri)
    } catch (_: ActivityNotFoundException) {
        try { startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { toast("No browser found") }
    }
}

/** Opens a page in the user's own browser (not an in-app tab), so they can keep using JobRadar there. */
fun Context.openInBrowser(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) { openUrl(url) }
}

fun Context.toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

fun Context.copy(label: String, text: String) {
    (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(label, text))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) toast("$label copied")
}

fun Context.shareJob(job: Job) {
    val link = "${BuildConfig.WEB_URL}/jobs/${job.id}"
    val text = buildString {
        append(job.title)
        job.company?.let { append(" — ").append(it) }
        job.deadline?.let { append("\nLast date: ").append(Dates.full(it)) }
        append("\n").append(link)
        append("\n\nFound on JobRadar PK")
    }
    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Share job"))
}

fun Context.shareApp() {
    val text = "Every job in Pakistan + remote work, with deadlines and CV matching — JobRadar PK\nhttps://play.google.com/store/apps/details?id=$packageName"
    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Share JobRadar PK"))
}

/** Adds the deadline to the phone's calendar app as an all-day event. */
fun Context.addDeadlineToCalendar(job: Job) {
    val date = Dates.parseDate(job.deadline) ?: return toast("This job has no closing date")
    val start = date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
    val intent = Intent(Intent.ACTION_INSERT)
        .setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.Events.TITLE, "Last date: ${job.title}")
        .putExtra(CalendarContract.Events.DESCRIPTION, listOfNotNull(job.company, job.url).joinToString("\n"))
        .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + 86_400_000L)
    try { startActivity(intent) } catch (_: ActivityNotFoundException) { toast("No calendar app found") }
}

fun Context.emailSupport(subject: String) {
    val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${BuildConfig.SUPPORT_EMAIL}")).putExtra(Intent.EXTRA_SUBJECT, subject)
    try { startActivity(i) } catch (_: ActivityNotFoundException) { copy("Email", BuildConfig.SUPPORT_EMAIL) }
}

fun Context.whatsappSupport() = openUrl("https://wa.me/${BuildConfig.SUPPORT_WHATSAPP}")

fun Context.openPlayListing() {
    try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))) }
    catch (_: ActivityNotFoundException) { openUrl("https://play.google.com/store/apps/details?id=$packageName") }
}

private fun inline(text: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    val re = Regex("\\*\\*(.+?)\\*\\*")
    re.findAll(text).forEach { m ->
        append(text.substring(i, m.range.first))
        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(m.groupValues[1]) }
        i = m.range.last + 1
    }
    append(text.substring(i))
}

/** Renders the small subset of Markdown the AI tools return: bold, bullets, numbered lists, paragraphs. */
@Composable
fun MarkdownText(md: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        md.lines().forEach { raw ->
            val line = raw.trimEnd()
            when {
                line.isBlank() -> Text(" ", style = MaterialTheme.typography.bodySmall)
                line.trimStart().startsWith("#") ->
                    Text(inline(line.trimStart('#', ' ')), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp, bottom = 2.dp))
                Regex("^\\s*[-*•]\\s+").containsMatchIn(line) -> Row(Modifier.padding(start = 4.dp, bottom = 3.dp)) {
                    Text("•  ", style = MaterialTheme.typography.bodyMedium)
                    Text(inline(line.replaceFirst(Regex("^\\s*[-*•]\\s+"), "")), style = MaterialTheme.typography.bodyMedium)
                }
                Regex("^\\s*\\d+[.)]\\s+").containsMatchIn(line) -> Row(Modifier.padding(start = 4.dp, bottom = 3.dp)) {
                    val n = Regex("^\\s*(\\d+)").find(line)!!.groupValues[1]
                    Text("$n.  ", style = MaterialTheme.typography.bodyMedium)
                    Text(inline(line.replaceFirst(Regex("^\\s*\\d+[.)]\\s+"), "")), style = MaterialTheme.typography.bodyMedium)
                }
                else -> Text(inline(line), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 2.dp))
            }
        }
    }
}

tailrec fun Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}
