package com.aakash.fittrack.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.aakash.fittrack.data.Exercises
import com.aakash.fittrack.data.SetEntry
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun TrainScreen(vm: TrainViewModel) {
    val state by vm.state.collectAsState()
    var pickerOpen by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(Ink)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { TrainHeader(state, onFinish = { vm.finishSession() }) }

            // Chain strip
            if (state.chainDays.isNotEmpty() && state.session == null) {
                item { ChainStrip(state) }
            }

            if (state.session == null) {
                item { IdleCta(state, vm, onPickExercises = { pickerOpen = true }) }
            } else {
                state.restEndsAt?.let { endsAt ->
                    item { RestBar(endsAt, state.restSeconds, state, onDismiss = { vm.dismissRest() }) }
                }

                item {
                    if (state.currentExerciseId == null) {
                        Button(
                            onClick = { pickerOpen = true },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Orange),
                        ) {
                            Text("Add Exercise", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        }
                    } else {
                        CurrentExerciseCard(vm = vm, state = state, onChange = { pickerOpen = true })
                    }
                }

                if (state.sets.isNotEmpty()) {
                    item { SectionLabel("This session \u00B7 ${state.sets.size} sets") }
                    items(state.sets.reversed(), key = { it.id }) { set ->
                        SetRow(set, state) { vm.deleteSet(set.id) }
                    }
                }
            }
        }

        // Session summary sheet
        if (state.showSummary) {
            SessionSummarySheet(state, onDismiss = { vm.dismissSummary() })
        }
    }

    if (pickerOpen) {
        ExercisePicker(
            recentIds = state.recentExerciseIds,
            onDismiss = { pickerOpen = false },
            onPick = { vm.selectExercise(it); pickerOpen = false },
        )
    }
}

@Composable
private fun TrainHeader(state: TrainState, onFinish: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text("Train", style = MaterialTheme.typography.displaySmall, color = TextHi)
            Spacer(Modifier.height(2.dp))
            if (state.session != null) {
                Text(
                    "${state.sets.size} sets  \u00B7  ${fmtKg(state.totalVolume)} kg volume",
                    style = MaterialTheme.typography.bodyMedium, color = TextMid,
                )
            } else if (state.chainLength > 0) {
                Text(
                    "${state.chainLength} day chain",
                    style = MaterialTheme.typography.bodyMedium, color = Orange,
                )
            } else {
                Text("Ready when you are", style = MaterialTheme.typography.bodyMedium, color = TextMid)
            }
        }
        if (state.session != null) {
            TextButton(onClick = onFinish) {
                Text("Done", color = Orange, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            }
        }
    }
}

@Composable
private fun ChainStrip(state: TrainState) {
    val borderColor = when {
        state.daysSinceLastSession >= 3 -> MaterialTheme.colorScheme.error
        state.daysSinceLastSession == 2 -> Warn
        else -> Stroke
    }
    PanelCard(modifier = Modifier.border(1.dp, borderColor, RoundedCornerShape(16.dp))) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val title = when {
                state.daysSinceLastSession >= 4 -> "Chain broken at ${state.longestChain}"
                state.daysSinceLastSession == 3 -> "Chain at ${state.chainLength} \u2014 it dies tomorrow"
                else -> "${state.chainLength} day chain"
            }
            val titleColor = when {
                state.daysSinceLastSession >= 4 -> MaterialTheme.colorScheme.error
                state.daysSinceLastSession == 3 -> Warn
                else -> TextHi
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = titleColor)
            Text(
                if (state.longestChain > state.chainLength) "Best: ${state.longestChain}" else "",
                style = MaterialTheme.typography.labelMedium, color = TextMid,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.chainDays.forEach { day ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (day.trained) 28.dp else 14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (day.trained) Orange else PanelHi)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(day.label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp), color = TextMid)
                }
            }
        }
        if (state.daysSinceLastSession in 1..3) {
            Spacer(Modifier.height(12.dp))
            Text(
                "${state.daysSinceLastSession} days off. Train today to keep it alive.",
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.daysSinceLastSession >= 3) Warn else TextMid,
            )
        }
    }
}

@Composable
private fun IdleCta(state: TrainState, vm: TrainViewModel, onPickExercises: () -> Unit) {
    PanelCard(modifier = Modifier.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
        if (state.hasLastSession) {
            val exNames = state.lastSessionExerciseIds.take(3).joinToString(", ") { Exercises.byId(it).name }
            SectionLabel("Today")
            Spacer(Modifier.height(10.dp))
            Text(exNames, style = MaterialTheme.typography.titleLarge, color = TextHi)
            Spacer(Modifier.height(6.dp))
            Text(
                "${state.lastSessionExerciseIds.size} exercises \u00B7 weights carried over",
                style = MaterialTheme.typography.bodyMedium, color = TextMid,
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { vm.repeatLastWorkout() },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Orange),
            ) {
                Text("Repeat last workout", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            }
            Spacer(Modifier.height(10.dp))
            TextButton(
                onClick = onPickExercises,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Pick exercises myself", color = Blue, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            }
        } else {
            Text("Start with 3 moves", style = MaterialTheme.typography.titleLarge, color = TextHi)
            Spacer(Modifier.height(6.dp))
            Text(
                "Bench Press, Back Squat, Lat Pulldown \u2014 pre-weighted for a first session.",
                style = MaterialTheme.typography.bodyMedium, color = TextMid,
            )
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { vm.startStarter() },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Orange),
            ) {
                Text("Start Workout", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            }
            Spacer(Modifier.height(10.dp))
            TextButton(
                onClick = onPickExercises,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Pick exercises myself", color = Blue, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun CurrentExerciseCard(vm: TrainViewModel, state: TrainState, onChange: () -> Unit) {
    val exercise = Exercises.byId(state.currentExerciseId ?: return)
    val isBodyweight = state.equipment == "Bodyweight"
    val view = LocalView.current

    PanelCard(modifier = Modifier.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(exercise.name, style = MaterialTheme.typography.titleLarge, color = TextHi)
                Spacer(Modifier.height(2.dp))
                val last = state.last
                Text(
                    if (last != null) "Last \u00B7 ${last.reps} \u00D7 ${fmtKg(last.weightKg)} kg"
                    else "First time",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (last != null) Good else TextMid,
                )
            }
            TextButton(onClick = onChange) {
                Text("Change", color = Blue, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            }
        }

        Spacer(Modifier.height(16.dp))
        EquipmentRow(selected = state.equipment, onSelect = { vm.setEquipment(it) })

        Spacer(Modifier.height(20.dp))
        if (!isBodyweight) {
            ValueStepper(
                value = fmtKg(state.weightKg), unit = "KG",
                onDecrement = { vm.adjustWeight(-2.5) }, onIncrement = { vm.adjustWeight(2.5) },
                onValueChange = { typed ->
                    typed.toDoubleOrNull()?.let { kg ->
                        val clamped = kg.coerceIn(0.0, 500.0)
                        vm.setWeight(clamped)
                    }
                },
                decLabel = "\u2212", incLabel = "+",
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                MicroButton("\u22120.5") { vm.adjustWeight(-0.5) }
                Spacer(Modifier.width(12.dp))
                MicroButton("+0.5") { vm.adjustWeight(0.5) }
            }
            Spacer(Modifier.height(16.dp))
        }

        ValueStepper(
            value = state.reps.toString(), unit = "REPS",
            onDecrement = { vm.adjustReps(-1) }, onIncrement = { vm.adjustReps(1) },
            onValueChange = { typed ->
                typed.toIntOrNull()?.let { r ->
                    vm.setReps(r.coerceIn(1, 200))
                }
            },
            decLabel = "\u2212", incLabel = "+",
        )

        // Beat-last badge
        state.deltaText?.let { delta ->
            Spacer(Modifier.height(16.dp))
            Text(
                delta,
                style = MaterialTheme.typography.labelLarge,
                color = if (state.deltaIsPositive) Good else TextMid,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                vm.logSet()
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Orange),
        ) {
            Text("Log Set", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        }

        val done = state.setsForCurrent
        if (done.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(
                done.joinToString("   ") { "${it.reps}\u00D7${fmtKg(it.weightKg)}" },
                style = MaterialTheme.typography.bodyMedium, color = TextMid,
            )
        }
    }
}

@Composable
private fun MicroButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(PanelHi)
            .clickable { onClick() }.padding(horizontal = 16.dp, vertical = 8.dp)
    ) { Text(label, style = MaterialTheme.typography.labelMedium, color = TextMid) }
}

@Composable
private fun EquipmentRow(selected: String, onSelect: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(Exercises.EQUIPMENT, key = { it }) { item ->
            val active = item == selected
            Box(
                modifier = Modifier.clip(RoundedCornerShape(20.dp))
                    .background(if (active) OrangeDim else PanelHi)
                    .clickable { onSelect(item) }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(item, style = MaterialTheme.typography.labelMedium,
                    color = if (active) Orange else TextMid)
            }
        }
    }
}

@Composable
private fun RestBar(endsAt: Long, restSeconds: Int, state: TrainState, onDismiss: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(endsAt) {
        while (System.currentTimeMillis() < endsAt) { now = System.currentTimeMillis(); delay(250) }
        now = endsAt
    }
    val remaining = ((endsAt - now) / 1000L).coerceAtLeast(0L)
    val fraction = if (restSeconds <= 0) 0f else remaining.toFloat() / restSeconds.toFloat()

    // Open loop: announce next set
    val nextSetLine = state.currentExerciseId?.let { exId ->
        val ex = Exercises.byId(exId)
        val nextIdx = state.setsForCurrent.size + 1
        if (state.equipment != "Bodyweight")
            "${ex.name}, set $nextIdx, ${state.reps}\u00D7${fmtKg(state.weightKg)}"
        else "${ex.name}, set $nextIdx, ${state.reps} reps"
    }

    PanelCard(modifier = Modifier.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (remaining > 0) "Rest  ${remaining}s" else "Rest complete",
                style = MaterialTheme.typography.titleMedium,
                color = if (remaining > 0) TextHi else Good,
            )
            TextButton(onClick = onDismiss) {
                Text("Skip", color = Blue, fontWeight = FontWeight.Medium)
            }
        }
        Spacer(Modifier.height(10.dp))
        Meter(fraction, color = if (remaining > 0) Orange else Good)
        if (nextSetLine != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                "Up next \u00B7 $nextSetLine",
                style = MaterialTheme.typography.bodyMedium, color = TextMid,
            )
        }
    }
}

@Composable
private fun SetRow(set: SetEntry, state: TrainState, onDelete: () -> Unit) {
    val exercise = Exercises.byId(set.exerciseId)
    // Show delta on the set row
    val deltaText = state.last?.let { last ->
        val diff = set.weightKg - last.weightKg
        when {
            set.exerciseId != state.currentExerciseId -> null
            diff > 0.01 -> "+${fmtKg(diff)} kg"
            else -> null
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(Panel).border(1.dp, Stroke, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(exercise.name, style = MaterialTheme.typography.titleMedium, color = TextHi,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row {
                Text("Set ${set.setIndex}  \u00B7  ${set.equipment}",
                    style = MaterialTheme.typography.labelMedium, color = TextMid)
                if (deltaText != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(deltaText, style = MaterialTheme.typography.labelMedium, color = Good)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (set.weightKg > 0) "${set.reps} \u00D7 ${fmtKg(set.weightKg)}kg" else "${set.reps} reps",
                style = MaterialTheme.typography.titleMedium, color = Orange,
            )
            // Larger delete target (44x44)
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(22.dp))
                    .clickable { onDelete() },
                contentAlignment = Alignment.Center,
            ) {
                Text("\u2715", color = TextMid, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun SessionSummarySheet(state: TrainState, onDismiss: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Ink.copy(alpha = 0.72f)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = Panel,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                SectionLabel("Session logged")
                Spacer(Modifier.height(12.dp))
                Text(
                    "${state.summarySetCount} sets \u00B7 ${fmtKg(state.summaryVolume)} kg \u00B7 ${state.summaryDurationMin} min",
                    style = MaterialTheme.typography.titleLarge, color = TextHi,
                )

                if (state.chainLength > 0) {
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp)).background(PanelHi)
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Chain", style = MaterialTheme.typography.titleMedium, color = TextHi)
                        Text("${state.chainLength}", style = MaterialTheme.typography.headlineMedium, color = Orange)
                    }
                }

                if (state.summaryPrs.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    state.summaryPrs.forEach { pr ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .border(1.dp, Good, RoundedCornerShape(12.dp))
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(pr.exerciseName, style = MaterialTheme.typography.titleMedium, color = TextHi)
                            Text(pr.text, style = MaterialTheme.typography.titleMedium, color = Good)
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Orange),
                ) {
                    Text("Done", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                }
            }
        }
    }
}

@Composable
private fun ExercisePicker(
    recentIds: List<String>, onDismiss: () -> Unit, onPick: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val recent = recentIds.map { Exercises.byId(it) }
    val results = Exercises.search(query)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp), color = Panel,
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Choose Exercise", style = MaterialTheme.typography.titleLarge, color = TextHi)
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = Blue, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    placeholder = { Text("Search", color = TextMid) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (query.isBlank() && recent.isNotEmpty()) {
                        item { SectionLabel("Recent", Modifier.padding(vertical = 10.dp)) }
                        items(recent, key = { "r_" + it.id }) { ex ->
                            PickerRow(ex.name, ex.muscle) { onPick(ex.id) }
                        }
                        item { SectionLabel("All exercises", Modifier.padding(vertical = 10.dp)) }
                    }
                    items(results, key = { "a_" + it.id }) { ex ->
                        PickerRow(ex.name, ex.muscle) { onPick(ex.id) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerRow(name: String, muscle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.bodyLarge, color = TextHi)
        Text(muscle, style = MaterialTheme.typography.labelMedium, color = TextMid)
    }
}

fun fmtKg(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString()
    else String.format(Locale.US, "%.1f", value)
