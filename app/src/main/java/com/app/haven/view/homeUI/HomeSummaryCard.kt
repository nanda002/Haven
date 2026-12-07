package com.app.haven.view.homeUI

import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.app.haven.ui.theme.DashboardColors
import com.app.haven.viewmodel.home.HomeExpenseStatsState
import com.app.haven.viewmodel.home.HomeContributionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeSummaryCard(
    expenseState: HomeExpenseStatsState,
    contributionState: HomeContributionState,
    myUid: String,
    onOpenLedger: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()

    val context = LocalContext.current
    val talkBackOn = remember {
        context.getSystemService(AccessibilityManager::class.java)
            ?.isTouchExplorationEnabled == true
    }

    LaunchedEffect(pagerState, talkBackOn) {
        if (talkBackOn) return@LaunchedEffect

        while (true) {
            delay(7_000)

            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage(
                    (pagerState.currentPage + 1) % 2
                )
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) { page ->
            when (page) {
                0 -> HomeExpenseStatsCard(
                    expenseState,
                    onClick = onOpenLedger
                )

                1 -> HomeContributionCard(
                    contributionState,
                    myUid
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(2) { page ->
                val selected = pagerState.currentPage == page

                val width by animateDpAsState(
                    targetValue = if (selected) 22.dp else 6.dp,
                    label = "indicatorWidth"
                )

                Box(
                    modifier = Modifier
                        .height(24.dp)
                        .width(width + 8.dp)
                        .semantics {
                            contentDescription =
                                if (page == 0) "Expense summary"
                                else "Contribution summary"
                        }
                        .clickable {
                            scope.launch {
                                pagerState.animateScrollToPage(page)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .width(width)
                            .height(5.dp)
                            .background(
                                if (selected) DashboardColors.Slate
                                else DashboardColors.Line,
                                CircleShape
                            )
                    )
                }
            }
        }
    }
}
