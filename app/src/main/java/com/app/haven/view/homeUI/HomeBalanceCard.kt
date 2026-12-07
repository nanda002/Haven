package com.app.haven.view.homeUI

import com.app.haven.ui.theme.LocalHavenDark

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.haven.ui.theme.DashboardColors
import com.app.haven.view.expenseUI.money
import com.app.haven.viewmodel.home.HomeBalanceState

@Composable
fun HomeBalanceCard(state: HomeBalanceState, showGradient: Boolean = true, onClick: () -> Unit) {
    when (val s = state) {
        HomeBalanceState.Loading -> Box(
            Modifier.fillMaxWidth().height(110.dp), contentAlignment = Alignment.Center
        ) { CircularProgressIndicator() }
        is HomeBalanceState.Error -> Text(s.message, color = MaterialTheme.colorScheme.error)
        is HomeBalanceState.Success -> {
            val frame = RoundedCornerShape(28.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(frame)
                    .then(if (showGradient) Modifier.background(Brush.linearGradient(listOf(DashboardColors.FrameStart, DashboardColors.FrameEnd))) else Modifier)
                    .then(if (showGradient) Modifier.border(1.dp, (if (LocalHavenDark.current) DashboardColors.Line else Color.White).copy(alpha = 0.7f), frame) else Modifier)
                    .clickable(onClick = onClick)
                    .padding(if (showGradient) 12.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BalanceBox(
                    "You are owed", s.balance.owedToMeCents.money(),
                    DashboardColors.OwedBox, Color.White, Modifier.weight(1f)
                )
                BalanceBox(
                    "You owe", s.balance.iOweCents.money(),
                    DashboardColors.OweBox, DashboardColors.Ink, Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BalanceBox(label: String, amount: String, fill: Color, text: Color, modifier: Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .background(fill)
            .border(1.dp, (if (LocalHavenDark.current) DashboardColors.Line else Color.White).copy(alpha = 0.55f), shape)
            .padding(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(label, fontSize = 12.sp, color = text.copy(alpha = 0.85f))
        Text(amount, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = text)
    }
}