package com.app.haven.view.homeUI

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.haven.domain.chore.Chore
import com.app.haven.domain.chore.dueLabel
import com.app.haven.domain.chore.todayEpochDay
import com.app.haven.ui.theme.DashboardColors
import com.app.haven.view.choreUI.amberTextColor

private const val MAX_TILES = 4

@Composable
fun HomeChoresCard(chores: List<Chore>, onClick: () -> Unit) {
    val today = todayEpochDay()
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Upcoming chores", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "View all", fontSize = 12.sp, color = DashboardColors.Muted,
                modifier = Modifier.clickable(onClick = onClick)
            )
        }
        if (chores.isEmpty()) {
            DashCard(onClick) {
                Text("You're all caught up, no chores for now!", Modifier.padding(20.dp), fontSize = 14.sp)
            }
        } else {
            chores.take(MAX_TILES).chunked(2).forEach { pair ->
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { ChoreTile(it, today, onClick, Modifier.weight(1f).fillMaxHeight()) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (chores.size > MAX_TILES) {
                Text("+${chores.size - MAX_TILES} more", fontSize = 12.sp, color = DashboardColors.Muted)
            }
        }
    }
}

@Composable
private fun ChoreTile(chore: Chore, today: Long, onClick: () -> Unit, modifier: Modifier) {
    val soon = chore.dueEpochDay <= today
    DashCard(onClick, modifier) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).background(
                        if (soon) DashboardColors.ChoreSoonBg else DashboardColors.ChoreLaterBg, CircleShape
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.CleaningServices, contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (soon) DashboardColors.ChoreSoonIcon else DashboardColors.ChoreLaterIcon
                    )
                }
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(18.dp).border(1.5.dp, DashboardColors.Line, CircleShape))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                chore.title, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                chore.dueLabel(today), fontSize = 11.sp,
                color = if (chore.dueEpochDay < today) amberTextColor() else DashboardColors.Muted
            )
        }
    }
}

@Composable
internal fun DashCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, DashboardColors.Line.copy(alpha = 0.6f)),
        content = content
    )
}