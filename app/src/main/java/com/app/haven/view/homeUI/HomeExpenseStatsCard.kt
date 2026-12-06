package com.app.haven.view.homeUI

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.haven.domain.expense.ExpenseCategory
import com.app.haven.ui.theme.DashboardColors
import com.app.haven.ui.theme.HavenHeadingFont
import com.app.haven.view.expenseUI.money
import com.app.haven.viewmodel.home.HomeExpenseStatsState

@Composable
fun HomeExpenseStatsCard(state: HomeExpenseStatsState, onClick: () -> Unit = {}) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, DashboardColors.Line.copy(alpha = 0.6f))
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            when (val s = state) {
                HomeExpenseStatsState.Loading -> Box(
                    Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
                is HomeExpenseStatsState.Error -> Text(s.message, color = MaterialTheme.colorScheme.error)
                is HomeExpenseStatsState.Success -> {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Monthly expenses", fontSize = 13.sp, color = DashboardColors.Muted)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                s.total.money(),
                                style = TextStyle(
                                    fontFamily = HavenHeadingFont,
                                    fontSize = 36.sp,
                                    color = DashboardColors.Ink
                                )
                            )
                            Text("Total", fontSize = 12.sp, color = DashboardColors.Muted)
                        }
                        Ring(s.byCategory, s.total)
                    }
                    Legend(s.byCategory)
                }
            }
        }
    }
}

private fun categoryColor(category: ExpenseCategory): Color = when (category) {
    ExpenseCategory.RENT -> DashboardColors.CategoryRent
    ExpenseCategory.UTILITIES -> DashboardColors.CategoryUtilities
    ExpenseCategory.GROCERIES -> DashboardColors.CategoryGroceries
    ExpenseCategory.OTHER -> DashboardColors.CategoryOther
}

private fun ExpenseCategory.label() = name.lowercase().replaceFirstChar { it.uppercase() }

@Composable
private fun Ring(byCategory: Map<ExpenseCategory, Long>, total: Long) {
    val slices = byCategory.filterValues { it > 0 }
    Canvas(Modifier.size(104.dp)) {
        val strokeWidth = 14.dp.toPx()
        val inset = strokeWidth / 2
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        if (total <= 0L) {
            drawArc(
                DashboardColors.SlateSoft, 0f, 360f, false,
                Offset(inset, inset), arcSize, style = Stroke(strokeWidth)
            )
        } else {
            var start = -90f
            slices.forEach { (category, cents) ->
                val sweep = cents.toFloat() / total * 360f
                drawArc(
                    categoryColor(category), start, sweep, false,
                    Offset(inset, inset), arcSize, style = Stroke(strokeWidth)
                )
                start += sweep
            }
        }
    }
}

@Composable
private fun Legend(byCategory: Map<ExpenseCategory, Long>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        byCategory.keys.forEach { category ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).background(categoryColor(category), CircleShape))
                Spacer(Modifier.width(6.dp))
                Text(category.label(), fontSize = 11.sp, color = DashboardColors.Muted)
            }
        }
    }
}