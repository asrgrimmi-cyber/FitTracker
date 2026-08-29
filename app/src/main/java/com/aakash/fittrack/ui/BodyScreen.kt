package com.aakash.fittrack.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aakash.fittrack.data.BodyMath

@Composable
fun BodyScreen(vm: BodyViewModel) {
    val state by vm.state.collectAsState()
    val p = state.profile
    val current = state.currentWeight

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Ink),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text("Body", style = MaterialTheme.typography.displaySmall, color = TextHi)
                Spacer(Modifier.height(2.dp))
                Text(
                    if (current != null) "Last weigh-in ${fmtKg(current)} kg"
                    else "No weigh-in yet",
                    style = MaterialTheme.typography.bodyMedium, color = TextMid,
                )
            }
        }

        // Trend card first (if data exists)
        if (state.entries.size >= 2) {
            item { TrendCard(state, p.goalWeightKg) }
        }

        // Weigh-in stepper (no keyboard)
        item { WeighInStepper(vm, state) }

        // Waist with present-tense reason
        item { WaistCard(state, vm) }

        // Goal panel
        if (current != null) {
            item { GoalPanel(current, p.goalWeightKg, state.entries.size) }
        }

        // BMI demoted to one gray line
        if (current != null) {
            item { BmiLine(current, p.heightCm) }
        }

        item { ProfilePanel(vm) }
    }
}

@Composable
private fun TrendCard(state: BodyState, goalKg: Double) {
    PanelCard(modifier = Modifier.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
        SectionLabel("Trend")
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(fmtKg(state.currentWeight ?: 0.0),
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp), color = TextHi)
            Spacer(Modifier.width(10.dp))
            Text("kg", style = MaterialTheme.typography.bodyMedium, color = TextMid)
            Spacer(Modifier.weight(1f))
            val trend = BodyMath.weeklyTrend(state.entries)
            if (trend != null) {
                val trendText = when {
                    trend < -0.05 -> "\u2212${fmtKg(-trend)} this week"
                    trend > 0.05 -> "+${fmtKg(trend)} this week"
                    else -> "Steady"
                }
                Text(trendText, style = MaterialTheme.typography.titleMedium,
                    color = if (trend < -0.05) Good else if (trend > 0.05) Warn else TextMid)
            }
        }
        Spacer(Modifier.height(16.dp))
        WeightChart(entries = state.entries, goalKg = goalKg)
        Spacer(Modifier.height(10.dp))
        val trend = BodyMath.weeklyTrend(state.entries)
        Text(
            when {
                trend == null -> "Log a few more weigh-ins to see a trend."
                trend < -0.05 -> "Trending down about ${fmtKg(-trend)} kg per week."
                trend > 0.05 -> "Trending up about ${fmtKg(trend)} kg per week."
                else -> "Holding steady."
            },
            style = MaterialTheme.typography.bodyMedium, color = TextMid,
        )
    }
}

@Composable
private fun WeighInStepper(vm: BodyViewModel, state: BodyState) {
    // Pre-fill from last entry
    var weighInKg by remember(state.currentWeight) {
        mutableStateOf(state.currentWeight ?: 70.0)
    }
    var saved by remember { mutableStateOf(false) }

    PanelCard(modifier = Modifier.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel("Today's weigh-in")
            Text("tap number to type", style = MaterialTheme.typography.labelMedium, color = TextMid)
        }
        Spacer(Modifier.height(18.dp))
        ValueStepper(
            value = fmtKg(weighInKg), unit = "KG",
            onDecrement = { weighInKg = (weighInKg - 0.1).coerceAtLeast(30.0); weighInKg = Math.round(weighInKg * 10.0) / 10.0; saved = false },
            onIncrement = { weighInKg = (weighInKg + 0.1).coerceAtMost(300.0); weighInKg = Math.round(weighInKg * 10.0) / 10.0; saved = false },
            onValueChange = { typed -> typed.toDoubleOrNull()?.let { weighInKg = it.coerceIn(30.0, 300.0); saved = false } },
            decLabel = "\u2212", incLabel = "+",
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            MicroBtn("\u22121") { weighInKg = (weighInKg - 1.0).coerceAtLeast(30.0); saved = false }
            Spacer(Modifier.width(12.dp))
            MicroBtn("+1") { weighInKg = (weighInKg + 1.0).coerceAtMost(300.0); saved = false }
        }
        Spacer(Modifier.height(12.dp))
        Text("Starts at last week's number. Two taps is a normal weigh-in.",
            style = MaterialTheme.typography.labelMedium, color = TextMid,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                vm.logWeight(weighInKg, null)
                saved = true
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (saved) Good else Orange
            ),
        ) {
            Text(
                if (saved) "Saved" else "Save",
                fontWeight = FontWeight.SemiBold, fontSize = 17.sp,
                color = Ink,
            )
        }
    }
}

@Composable
private fun MicroBtn(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(PanelHi)
            .clickable { onClick() }.padding(horizontal = 16.dp, vertical = 8.dp)
    ) { Text(label, style = MaterialTheme.typography.labelMedium, color = TextMid) }
}

@Composable
private fun WaistCard(state: BodyState, vm: BodyViewModel) {
    val entries = state.entries
    val latestWaist = entries.lastOrNull { it.waistCm != null }?.waistCm
    val firstWaist = entries.firstOrNull { it.waistCm != null }?.waistCm
    var waistInput by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }

    PanelCard(modifier = Modifier.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
        if (latestWaist != null && !editing) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Waist ${fmtKg(latestWaist)} cm",
                        style = MaterialTheme.typography.titleMedium, color = TextHi)
                    if (firstWaist != null && firstWaist != latestWaist) {
                        val waistDiff = latestWaist - firstWaist
                        val current = state.currentWeight ?: 0.0
                        val first = entries.firstOrNull()?.weightKg ?: current
                        val weightDiff = current - first
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "${if (waistDiff < 0) "" else "+"}${fmtKg(waistDiff)} cm while weight moved ${if (weightDiff < 0) "" else "+"}${fmtKg(weightDiff)} kg",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (waistDiff < 0) Good else TextMid,
                        )
                    }
                }
                TextButton(onClick = { editing = true }) {
                    Text("Edit", color = Blue, fontWeight = FontWeight.Medium)
                }
            }
            if (firstWaist != null && latestWaist < firstWaist) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "The scale barely moved and you still lost centimetres. " +
                        "That is the number the scale cannot show you.",
                    style = MaterialTheme.typography.labelMedium, color = TextMid,
                )
            }
        } else {
            SectionLabel("Waist measurement")
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = waistInput,
                    onValueChange = { waistInput = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Waist (cm)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = {
                        val cm = waistInput.toDoubleOrNull()
                        if (cm != null) {
                            val kg = state.currentWeight ?: return@Button
                            vm.logWeight(kg, cm)
                            editing = false
                            waistInput = ""
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Orange),
                ) { Text("Save", color = Ink) }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Waist tracks fat loss better than the scale does.",
                style = MaterialTheme.typography.labelMedium, color = TextMid,
            )
        }
    }
}

@Composable
private fun GoalPanel(currentKg: Double, goalKg: Double, entryCount: Int) {
    val delta = currentKg - goalKg
    val weeks = BodyMath.weeksToGoal(currentKg, goalKg)

    PanelCard(modifier = Modifier.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
        SectionLabel("Goal")
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StatCell(fmtKg(goalKg) + " kg", "Target", TextHi)
            StatCell(
                (if (delta > 0) "\u2212" else "+") + fmtKg(kotlin.math.abs(delta)) + " kg",
                "To go", Orange
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            when {
                weeks == null -> "You are at your target weight."
                else -> "Estimate: roughly ${weeks.first}\u2013${weeks.last} weeks at a modest daily calorie deficit."
            },
            style = MaterialTheme.typography.bodyLarge, color = TextHi,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "This is a projection from energy balance, not a promise. Training builds the body; " +
                "what you eat decides the number on the scale.",
            style = MaterialTheme.typography.labelMedium, color = TextMid,
        )
        if (entryCount < 4) {
            Spacer(Modifier.height(10.dp))
            Text("Log at least 4 weigh-ins before trusting any of this.",
                style = MaterialTheme.typography.labelMedium, color = Warn)
        }
    }
}

@Composable
private fun BmiLine(weightKg: Double, heightCm: Double) {
    val bmi = BodyMath.bmi(weightKg, heightCm)
    val (lowKg, highKg) = BodyMath.healthyWeightRange(heightCm)

    PanelCard(modifier = Modifier.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
        Text(
            "BMI ${String.format(java.util.Locale.US, "%.1f", bmi)} \u00B7 healthy range ${fmtKg(lowKg)}\u2013${fmtKg(highKg)} kg for ${fmtKg(heightCm)} cm",
            style = MaterialTheme.typography.bodyMedium, color = TextMid,
        )
        Spacer(Modifier.height(8.dp))
        Text("One signal, not a verdict. No category label needed.",
            style = MaterialTheme.typography.labelMedium, color = TextMid)
    }
}

@Composable
private fun ProfilePanel(vm: BodyViewModel) {
    val state by vm.state.collectAsState()
    val p = state.profile
    var height by remember(p.heightCm) { mutableStateOf(fmtKg(p.heightCm)) }
    var goal by remember(p.goalWeightKg) { mutableStateOf(fmtKg(p.goalWeightKg)) }
    var year by remember(p.birthYear) { mutableStateOf(p.birthYear.toString()) }

    PanelCard(modifier = Modifier.border(1.dp, Stroke, RoundedCornerShape(16.dp))) {
        SectionLabel("Profile")
        Spacer(Modifier.height(14.dp))
        Row {
            OutlinedTextField(
                value = height,
                onValueChange = { height = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Height (cm)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
            )
            Spacer(Modifier.width(10.dp))
            OutlinedTextField(
                value = goal,
                onValueChange = { goal = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Goal (kg)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = year,
                onValueChange = { year = it.filter { c -> c.isDigit() }.take(4) },
                label = { Text("Birth year") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
            )
            Spacer(Modifier.width(10.dp))
            Row(modifier = Modifier.weight(1f)) {
                SexChip("M", p.sex == "M") { vm.saveProfile(p.copy(sex = "M")) }
                Spacer(Modifier.width(8.dp))
                SexChip("F", p.sex == "F") { vm.saveProfile(p.copy(sex = "F")) }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = {
                vm.saveProfile(p.copy(
                    heightCm = height.toDoubleOrNull() ?: p.heightCm,
                    goalWeightKg = goal.toDoubleOrNull() ?: p.goalWeightKg,
                    birthYear = year.toIntOrNull() ?: p.birthYear,
                ))
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PanelHi),
        ) {
            Text("Save Profile", color = TextHi, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
        Spacer(Modifier.height(10.dp))
        val suggested = BodyMath.suggestedGoalWeight(p.heightCm)
        Text("A goal of ${fmtKg(suggested)} kg would put you mid-range on BMI for your height.",
            style = MaterialTheme.typography.labelMedium, color = TextMid)
    }
}

@Composable
private fun SexChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(12.dp))
            .background(if (active) OrangeDim else PanelHi)
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (active) Orange else TextMid,
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
