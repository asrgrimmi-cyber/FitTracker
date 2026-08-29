package com.aakash.fittrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.saveable.rememberSaveable
import com.aakash.fittrack.ui.BodyScreen
import com.aakash.fittrack.ui.BodyViewModel
import com.aakash.fittrack.ui.FitTrackTheme
import com.aakash.fittrack.ui.HistoryScreen
import com.aakash.fittrack.ui.HistoryViewModel
import com.aakash.fittrack.ui.Ink
import com.aakash.fittrack.ui.Orange
import com.aakash.fittrack.ui.Panel
import com.aakash.fittrack.ui.TextMid
import com.aakash.fittrack.ui.TrainScreen
import com.aakash.fittrack.ui.TrainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FitTrackTheme {
                AppRoot()
            }
        }
    }
}

private data class Tab(val label: String, val glyph: String)

private val TABS = listOf(
    Tab("Train", "\uD83C\uDFCB"),      // 🏋 person lifting weights
    Tab("Body", "\uD83E\uDDCD"),        // 🧍 person standing
    Tab("History", "\uD83D\uDD50"),     // 🕐 clock
)

@Composable
fun AppRoot() {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val trainVm: TrainViewModel = viewModel()
    val bodyVm: BodyViewModel = viewModel()
    val historyVm: HistoryViewModel = viewModel()

    LaunchedEffect(tab) {
        when (tab) {
            0 -> trainVm.refresh()
            1 -> bodyVm.refresh()
            2 -> historyVm.refresh()
        }
    }

    Scaffold(
        containerColor = Ink,
        bottomBar = {
            NavigationBar(
                containerColor = Panel,
                tonalElevation = 0.dp,
            ) {
                TABS.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = {
                            Text(
                                item.glyph,
                                fontSize = 20.sp,
                                color = if (tab == index) Orange else TextMid,
                            )
                        },
                        label = {
                            Text(
                                item.label,
                                fontSize = 11.sp,
                                fontWeight = if (tab == index) FontWeight.SemiBold else FontWeight.Normal,
                                letterSpacing = 0.sp,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedTextColor = Orange,
                            unselectedTextColor = TextMid,
                            indicatorColor = Color.Transparent,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (tab) {
                0 -> TrainScreen(trainVm)
                1 -> BodyScreen(bodyVm)
                else -> HistoryScreen(historyVm)
            }
        }
    }
}
