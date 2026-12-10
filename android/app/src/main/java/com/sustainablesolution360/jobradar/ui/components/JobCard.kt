package com.sustainablesolution360.jobradar.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sustainablesolution360.jobradar.data.Dates
import com.sustainablesolution360.jobradar.data.Reference
import com.sustainablesolution360.jobradar.data.daysLeftSafe
import com.sustainablesolution360.jobradar.data.displayTitle
import com.sustainablesolution360.jobradar.data.model.Job
import com.sustainablesolution360.jobradar.data.whoCanApply
import com.sustainablesolution360.jobradar.ui.theme.JR

/** The "last date" block, set like the date printed on a job advertisement. */
@Composable
fun LastDate(job: Job, modifier: Modifier = Modifier, large: Boolean = false) {
    val s = JR.signals
    val d = job.daysLeftSafe()
    val date = Dates.parseDate(job.deadline)
    val (fg, bg, border) = when {
        d == null -> Triple(s.inkSoft, MaterialTheme.colorScheme.surfaceContainer, s.line)
        d <= 1 -> Triple(s.danger, s.dangerTint, s.danger.copy(alpha = 0.35f))
        d <= 7 -> Triple(s.alert, s.alertTint, s.alert.copy(alpha = 0.35f))
        else -> Triple(MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.surface, s.line)
    }
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier
            .width(if (large) 76.dp else 58.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .padding(vertical = if (large) 10.dp else 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (date == null) {
            Text("Closes", style = MaterialTheme.typography.labelSmall, color = fg)
            Text("Open", style = MaterialTheme.typography.titleSmall, color = fg)
        } else {
            Text(date.month.name.take(3).lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.85f))
            Text(date.dayOfMonth.toString(), fontSize = if (large) 28.sp else 22.sp, fontWeight = FontWeight.Bold, color = fg, lineHeight = if (large) 30.sp else 24.sp)
            Text(
                when (d) { 0 -> "Today"; 1 -> "Tomorrow"; else -> "$d days" },
                style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
            )
        }
    }
}

/** CV match: a number and a short bar — green only when it's a strong fit. */
@Composable
fun MatchMeter(score: Int, modifier: Modifier = Modifier) {
    val strong = score >= 70
    val color = if (strong) JR.signals.match else MaterialTheme.colorScheme.onSurface
    Column(modifier.width(64.dp)) {
        Text("$score%", style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(JR.signals.line)) {
            Box(Modifier.fillMaxWidth(score / 100f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(if (strong) JR.signals.match else JR.signals.inkSoft))
        }
        Text("CV match", style = MaterialTheme.typography.labelSmall, color = JR.signals.inkSoft, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
fun SaveButton(saved: Boolean, onToggle: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(if (saved) 1.12f else 1f, label = "save")
    IconButton(onClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onToggle() }) {
        Icon(
            if (saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
            contentDescription = if (saved) "Saved" else "Save",
            tint = if (saved) MaterialTheme.colorScheme.primary else JR.signals.inkSoft,
            modifier = Modifier.scale(scale),
        )
    }
}

@Composable
fun JobCard(job: Job, saved: Boolean, onToggleSave: () -> Unit, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val s = JR.signals
    val title = job.displayTitle()
    val inConsolidated = title != job.title
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, s.line),
    ) {
        Row(Modifier.padding(start = 14.dp, top = 14.dp, bottom = 12.dp, end = 4.dp)) {
            LastDate(job)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (inConsolidated) {
                    Text("in: ${job.title}", style = MaterialTheme.typography.bodySmall, color = s.inkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val org = listOfNotNull(job.company?.takeIf { it.isNotBlank() }, job.location?.takeIf { it.isNotBlank() }).joinToString(" · ")
                if (org.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(org, style = MaterialTheme.typography.bodyMedium, color = s.inkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val blurb = job.summary ?: job.snippet
                if (!blurb.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(blurb.replace(Regex("\\s+"), " "), style = MaterialTheme.typography.bodySmall, color = s.inkSoft, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag(Reference.categoryLabel(job.category))
                    if (job.isRemote == true && job.category != "remote") Tag("Remote")
                    job.whoCanApply()?.let { Tag(it) }
                    if (!job.salary.isNullOrBlank()) Tag(job.salary.take(28))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    listOfNotNull("via ${Reference.sourceLabel(job.source)}", Dates.ago(job.postedAt ?: job.createdAt).ifBlank { null }).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall, color = s.inkSoft,
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                SaveButton(saved, onToggleSave)
                job.score?.let { if (it > 0) MatchMeter(it.toInt(), Modifier.padding(end = 6.dp)) }
            }
        }
    }
}

/** Narrow card for horizontal carousels ("Closing soon"). */
@Composable
fun MiniJobCard(job: Job, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.width(250.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, JR.signals.line),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            LastDate(job)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(job.displayTitle(), style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(job.company.orEmpty(), style = MaterialTheme.typography.bodySmall, color = JR.signals.inkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun SkillChips(skills: List<String>, positive: Boolean) {
    val s = JR.signals
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        skills.forEach {
            Tag(
                (if (positive) "✓ " else "+ ") + it,
                color = if (positive) s.match else s.inkSoft,
                background = if (positive) s.matchTint else MaterialTheme.colorScheme.surfaceVariant,
            )
        }
    }
}

@Composable
fun Dot(modifier: Modifier = Modifier) {
    Box(modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.error))
}

