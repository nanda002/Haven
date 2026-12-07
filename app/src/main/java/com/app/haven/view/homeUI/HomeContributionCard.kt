package com.app.haven.view.homeUI

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import com.app.haven.ui.theme.*
import com.app.haven.viewmodel.home.HomeContributionState
import kotlin.math.roundToInt

@Composable
fun HomeContributionCard(
    state: HomeContributionState,
    myUid: String
) {
    val ringLine = DashboardColors.Line
    val colors = listOf(
        DashboardColors.CategoryRent,
        DashboardColors.CategoryUtilities,
        SageMuted,
        DashboardColors.CategoryGroceries,
        if (LocalHavenDark.current) DashboardColors.CategoryOther else DashboardColors.FrameEnd,
        DashboardColors.SlateSoft
    )

    Card(
        modifier = Modifier.fillMaxWidth().height(240.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, DashboardColors.Line.copy(alpha = 0.6f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(18.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            when (state) {
                HomeContributionState.Loading ->
                    CircularProgressIndicator()

                HomeContributionState.Error ->
                    Text("Couldn't load contribution")

                is HomeContributionState.Success -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "Household contribution",
                                    color = DashboardColors.Muted,
                                    fontSize = 13.sp
                                )

                                Text(
                                    state.total.toString(),
                                    fontFamily = HavenHeadingFont,
                                    fontSize = 36.sp,
                                    color = DashboardColors.Ink
                                )

                                Text(
                                    "Shared chores completed",
                                    fontSize = 12.sp,
                                    color = DashboardColors.Muted
                                )
                            }

                            Box(
                                modifier = Modifier.size(110.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val stroke = 14.dp.toPx()
                                    val inset = stroke / 2

                                    drawCircle(
                                        color = ringLine,
                                        radius = (size.minDimension - stroke) / 2,
                                        style = Stroke(stroke)
                                    )

                                    var start = -90f

                                    state.members.forEachIndexed { index, member ->
                                        val sweep =
                                            (member.percentage * 3.6).toFloat()

                                        if (sweep > 0f) {
                                            drawArc(
                                                color = colors[index % colors.size],
                                                startAngle = start,
                                                sweepAngle = sweep,
                                                useCenter = false,
                                                topLeft = Offset(inset, inset),
                                                size = Size(
                                                    size.width - stroke,
                                                    size.height - stroke
                                                ),
                                                style = Stroke(stroke)
                                            )
                                        }

                                        start += sweep
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        state.myCount.toString(),
                                        fontFamily = HavenHeadingFont,
                                        fontSize = 30.sp,
                                        color = DashboardColors.Ink
                                    )

                                    Text(
                                        "By you",
                                        fontSize = 11.sp,
                                        color = DashboardColors.Muted
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.members.forEachIndexed { index, member ->
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .background(
                                                colors[index % colors.size],
                                                CircleShape
                                            )
                                    )

                                    Text(
                                        if (member.uid == myUid)
                                            "${member.name} (You)"
                                        else member.name,
                                        fontSize = 11.sp,
                                        color = DashboardColors.Muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Text(
                                        "${member.percentage.roundToInt()}%",
                                        fontSize = 13.sp,
                                        color = DashboardColors.Ink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
