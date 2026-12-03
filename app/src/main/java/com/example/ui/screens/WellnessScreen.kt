package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.components.SoftSegmentedTabs
import com.example.ui.components.diaryPixelBackground
import com.example.ui.theme.SoftSpacing
import com.example.ui.viewmodel.SoftHotterAppData
import com.example.ui.viewmodel.SoftHotterViewModel

@Composable
fun WellnessScreen(
    data: SoftHotterAppData,
    viewModel: SoftHotterViewModel
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .diaryPixelBackground()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SoftSpacing.lg, vertical = 10.dp)
        ) {
            SoftSegmentedTabs(
                tabs = listOf("Workouts", "Skincare", "Hair & Body", "Habits"),
                selectedIndex = selectedTab,
                onSelectTab = { selectedTab = it },
                testTagPrefix = "wellness_tab"
            )
        }

        when (selectedTab) {
            0 -> WorkoutScreen(data, viewModel)
            1 -> SelfCareScreen(
                data = data,
                viewModel = viewModel,
                lockedSubsections = listOf("SKINCARE" to "Skincare")
            )
            2 -> SelfCareScreen(
                data = data,
                viewModel = viewModel,
                lockedSubsections = listOf(
                    "HAIR_CARE" to "Hair Care",
                    "BODY_CARE" to "Body & Personal Care"
                )
            )
            else -> HabitsScreen(data, viewModel)
        }
    }
}
