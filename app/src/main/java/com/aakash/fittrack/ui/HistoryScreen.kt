package com.aakash.fittrack.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aakash.fittrack.data.Exercises
import com.aakash.fittrack.data.Session
import com.aakash.fittrack.data.StrengthReceipt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private val dayFormat = SimpleDateFormat("EEE d MMM", Locale.getDefault())
private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

@Composable
fun HistoryScreen(vm: HistoryViewModel) {
    val state by vm.state.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Ink),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text("History", style = MaterialTheme.typography.displaySmall, color = TextHi)
                Spacer(Modifier.height(2.dp))
                Text(
                    if (state.sessions.isEmpty()) "Nothing finished yet"
                    else "${state.sessions.size} sessions logged",
                    style = MaterialTheme.typography.bodyMedium, color = TextMid,
                )
            }
        }

        // Strength receipts
        if (state.receipts.isNotEmpty()) {
            item { SectionLabel("You are stronger than you were") }
            val top = state.receipts.take(3)
            if (top.size == 1) {
                items(top, key = { "r_" + it.exerciseId }) { r -> StrengthReceiptCard(r) }
            } else {
                item { StrengthReceiptCard(top.first()) }
                if (top.size >= 2) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            top.drop(1).forEach { r ->
                                Box(Modifier.weight(1f)) { StrengthReceiptSmall(r) }
                            }
                        }
                    }
                }
            }
        }

        // Activity grid (8 weeks)
        if (state.activityGrid.isNotEmpty()) {
            item { SectionLabel("Last 8 weeks") }
            item { ActivityGrid(state) }
        }

        // Gap markers
        state.gaps.forEach { gap ->
            item {
                Row(
                    modifier = Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.error,
                        shape = RoundedCornerShape(2.dp)
                    ).padding(start = 14.dp, top = 4.dp, bottom = 4.dp),
                ) {
                    Column {
                        Text("${gap.daysOff} days off \u00B7 ${gap.label}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        if (state.sessions.isEmpty()) {
            item {
                PanelCard(modifier = Modifier.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
                    Text(
                        "Finish a workout on the Train tab and it shows up here. " +
                            "Sessions with no sets in them are discarded automatically.",
                        style = MaterialTheme.typography.bodyMedium, color = TextMid,
                    )
                }
            }
        }

        items(state.sessions, key = { it.id }) { session ->
            SessionCard(
                session = session,
                expanded = state.expandedId == session.id,
                onToggle = { vm.toggle(session.id) },
                onDelete = { vm.deleteSession(session.id) },
                setsContent = {
                    Column {
                        state.expandedSets.groupBy { it.exerciseId }.forEach { (exId, sets) ->
                            Spacer(Modifier.height(12.dp))
                            Text(Exercises.byId(exId).name,
                                style = MaterialTheme.typography.titleMedium, color = TextHi)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                sets.joinToString("   ") {
                                    if (it.weightKg > 0) "${it.reps}\u00D7${fmtKg(it.weightKg)}kg"
                                    else "${it.reps} reps"
                                },
                                style = MaterialTheme.typography.bodyMedium, color = TextMid,
                            )
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun StrengthReceiptCard(r: StrengthReceipt) {
    PanelCard(modifier = Modifier.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
        Text(Exercises.byId(r.exerciseId).name,
            style = MaterialTheme.typography.titleMedium, color = TextHi)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(fmtKg(r.firstKg), style = MaterialTheme.typography.titleMedium, color = TextMid)
            Spacer(Modifier.width(8.dp))
            Text("\u2192", style = MaterialTheme.typography.bodyMedium, color = TextMid)
            Spacer(Modifier.width(8.dp))
            Text(fmtKg(r.bestKg), style = MaterialTheme.typography.headlineMedium, color = Orange)
            Spacer(Modifier.width(8.dp))
            Text("kg", style = MaterialTheme.typography.bodyMedium, color = TextMid)
            Spacer(Modifier.weight(1f))
            Text("+${r.gainPct}%", style = MaterialTheme.typography.titleMedium, color = Good)
        }
        Spacer(Modifier.height(10.dp))
        Meter(fraction = (r.bestKg / (r.bestKg + 10)).toFloat().coerceIn(0.2f, 0.95f))
        Spacer(Modifier.height(10.dp))
        Text("${r.weeksSpan} weeks \u00B7 ${r.totalSets} sets",
            style = MaterialTheme.typography.labelMedium, color = TextMid)
    }
}

@Composable
private fun StrengthReceiptSmall(r: StrengthReceipt) {
    PanelCard(modifier = Modifier.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
        Text(Exercises.byId(r.exerciseId).name,
            style = MaterialTheme.typography.titleMedium, color = TextHi)
        Spacer(Modifier.height(8.dp))
        Text("+${fmtKg(r.bestKg - r.firstKg)} kg",
            style = MaterialTheme.typography.headlineMedium, color = Orange)
        Spacer(Modifier.height(6.dp))
        Text("${fmtKg(r.firstKg)} \u2192 ${fmtKg(r.bestKg)} kg",
            style = MaterialTheme.typography.labelMedium, color = TextMid)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActivityGrid(state: HistoryState) {
    PanelCard(modifier = Modifier.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            maxItemsInEachRow = 8,
        ) {
            state.activityGrid.forEach { day ->
                Box(
                    modifier = Modifier
                        .size(((1f / 8f) * 280).dp.coerceAtMost(36.dp))
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (day.trained) Orange else PanelHi)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${state.gridTrainedCount} of ${state.activityGrid.size} days trained",
                style = MaterialTheme.typography.labelMedium, color = TextMid)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LegendDot(Orange, "trained")
                LegendDot(PanelHi, "rest")
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(9.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = TextMid)
    }
}

@Composable
private fun SessionCard(
    session: Session, expanded: Boolean,
    onToggle: () -> Unit, onDelete: () -> Unit,
    setsContent: @Composable () -> Unit,
) {
    val minutes = session.endedAt?.let {
        TimeUnit.MILLISECONDS.toMinutes(it - session.startedAt)
    } ?: 0L

    PanelCard(modifier = Modifier.clickable { onToggle() }.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(dayFormat.format(Date(session.startedAt)),
                    style = MaterialTheme.typography.titleLarge, color = TextHi)
                Spacer(Modifier.height(2.dp))
                Text(timeFormat.format(Date(session.startedAt)) + "  \u00B7  ${minutes} min",
                    style = MaterialTheme.typography.labelMedium, color = TextMid)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatCell(session.setCount.toString(), "sets", Orange)
                Spacer(Modifier.width(20.dp))
                StatCell(fmtKg(session.volume), "kg vol", TextHi)
            }
        }

        if (expanded) {
            setsContent()
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = onDelete) {
                Text("Delete Session", color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium, fontSize = 15.sp)
            }
        }
    }
}
