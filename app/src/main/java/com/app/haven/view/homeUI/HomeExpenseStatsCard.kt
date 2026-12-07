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
        modifier = Modifier.fillMaxWidth().height(240.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, DashboardColors.Line.copy(alpha = 0.6f))
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            when (val s = state) {
                HomeExpenseStatsState.Loading -> Box(
                    Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
                is HomeExpenseStatsState.Error -> Text(s.message, color = MaterialTheme.colorScheme.error)
                is HomeExpenseStatsState.Success -> {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Your spending this month", fontSize = 13.sp, color = DashboardColors.Muted)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                s.total.money(),
                                style = TextStyle(
                                    fontFamily = HavenHeadingFont,
                                    fontSize = 36.sp,
                                    color = DashboardColors.Ink
                                )
                            )
                            Text("Total this month", fontSize = 12.sp, color = DashboardColors.Muted)
                        }
                        Ring(s.byCategory, s.total)
                    }
                    Legend(s.byCategory)
                }
            }
        }
    }
}

@Composable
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
    val emptyRing = DashboardColors.SlateSoft
    val colors = mapOf(
        ExpenseCategory.RENT to DashboardColors.CategoryRent,
        ExpenseCategory.UTILITIES to DashboardColors.CategoryUtilities,
        ExpenseCategory.GROCERIES to DashboardColors.CategoryGroceries,
        ExpenseCategory.OTHER to DashboardColors.CategoryOther
    )
    Canvas(Modifier.size(110.dp)) {
        val strokeWidth = 14.dp.toPx()
        val inset = strokeWidth / 2
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        if (total <= 0L) {
            drawArc(
                emptyRing, 0f, 360f, false,
                Offset(inset, inset), arcSize, style = Stroke(strokeWidth)
            )
        } else {
            var start = -90f
            slices.forEach { (category, cents) ->
                val sweep = cents.toFloat() / total * 360f
                drawArc(
                    colors.getValue(category), start, sweep, false,
                    Offset(inset, inset), arcSize, style = Stroke(strokeWidth)
                )
                start += sweep
            }
        }
    }
}

@Composable
private fun Legend(byCategory: Map<ExpenseCategory, Long>) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        ExpenseCategory.values().forEach { category ->
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(7.dp)
                            .background(categoryColor(category), CircleShape)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        category.label(),
                        fontSize = 11.sp,
                        color = DashboardColors.Muted
                    )
                }
                Text(
                    (byCategory[category] ?: 0L).money(),
                    fontSize = 13.sp,
                    color = DashboardColors.Ink
                )
            }
        }
    }
}
