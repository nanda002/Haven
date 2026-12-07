package com.app.haven.view.choreUI

import com.app.haven.ui.theme.AdaptiveColors

import com.app.haven.ui.theme.FrostedGlassBackground

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.domain.chore.ChoreCompletion
import com.app.haven.domain.chore.formatEpochDay
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.app.haven.ui.theme.HavenBlue
import com.app.haven.ui.theme.HavenPageTitleStyle
import com.app.haven.ui.theme.Apricot
import com.app.haven.ui.theme.ApricotSoft
import com.app.haven.ui.theme.OffWhite
import com.app.haven.ui.theme.Hairline
import com.app.haven.viewmodel.chore.ChoreHistoryState
import com.app.haven.viewmodel.chore.ChoreHistoryViewModel

// Every finished household chore, grouped by the day it was completed
@Composable
fun ChoreHistoryScreen(
    householdId: String,
    onBack: () -> Unit,
    vm: ChoreHistoryViewModel = viewModel(factory = ChoreHistoryViewModel.factory(householdId))
) {
    val state by vm.state.collectAsStateWithLifecycle()

    Column(
        Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AdaptiveColors.chores)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = AdaptiveColors.ink
                    )
                }

                Text(
                    "CHORE HISTORY",
                    style = HavenPageTitleStyle.copy(
                        fontSize = 22.sp,
                        letterSpacing = 2.sp
                    ),
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Text(
                "A little progress, every day.",
                style = MaterialTheme.typography.bodySmall,
                color = AdaptiveColors.ink.copy(alpha = 0.65f)
            )
        }
        when (val s = state) {
            ChoreHistoryState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            ChoreHistoryState.Error -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text("Couldn't load the history. Check your connection and try again.", color = MaterialTheme.colorScheme.error)
            }
            is ChoreHistoryState.Loaded ->
                if (s.items.isEmpty()) {
                    Box(Modifier.fillMaxSize(), Alignment.Center) { Text("No finished chores yet") }
                } else {
                    val byDay = s.items.groupBy { it.completedEpochDay }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)) {
                        byDay.forEach { (day, list) ->
                            item(key = "day_$day") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        formatEpochDay(day),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = AdaptiveColors.ink,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.weight(1f),
                                        color = Apricot.copy(alpha = 0.45f)
                                    )
                                }
                            }
                            items(list, key = { it.id }) { HistoryRow(it) }
                        }
                    }
                }
        }
    }
}

@Composable
private fun HistoryRow(c: ChoreCompletion) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = AdaptiveColors.card,
            contentColor = AdaptiveColors.ink
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(AdaptiveColors.chores, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Completed",
                    tint = AdaptiveColors.ink,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
            Text(
                c.choreTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = AdaptiveColors.ink
            )
            Text(
                "Done by ${c.completedByName}",
                style = MaterialTheme.typography.bodySmall,
                color = AdaptiveColors.ink.copy(alpha = 0.65f)
            )
            if (c.completedByUid != c.assignedToUid) {
                Text("It was assigned to someone else, picked up when overdue",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (c.originalAssigneeUid.isNotBlank() && c.originalAssigneeUid != c.assignedToUid) {
                Text("Handed over before it was done",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    }
}
