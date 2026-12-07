package com.app.haven.view.groceryItemUI

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.app.haven.domain.grocerylist.GroceryItem
import com.app.haven.domain.grocerylist.boughtDayLabel
import com.app.haven.ui.theme.AdaptiveColors
import com.app.haven.ui.theme.HavenPageTitleStyle
import com.app.haven.viewmodel.groceryitem.BoughtHistoryViewModel

//opened from "Show Bought Items"
@Composable
fun BoughtHistoryScreen(
    householdId: String,
    onBack: () -> Unit,
    vm: BoughtHistoryViewModel = viewModel(factory = BoughtHistoryViewModel.factory(householdId))
) {
    val s by vm.uiState.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(AdaptiveColors.groceries)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AdaptiveColors.ink)
                }
                Text(
                    "BOUGHT ITEMS",
                    style = HavenPageTitleStyle.copy(fontSize = 22.sp, letterSpacing = 2.sp),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            Text(
                "Your household's grocery archive.",
                style = MaterialTheme.typography.bodySmall,
                color = AdaptiveColors.ink.copy(alpha = 0.65f)
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                s.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                s.error != null -> Text(
                    s.error!!,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center).padding(16.dp)
                )
                s.days.isEmpty() -> Text("Nothing bought yet", Modifier.align(Alignment.Center))
                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    s.days.forEach { day ->
                        //date heading
                        item(key = "day-${day.dayKey}") {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    boughtDayLabel(day.dayKey),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AdaptiveColors.ink
                                )
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = AdaptiveColors.sageInk.copy(alpha = 0.35f)
                                )
                            }
                        }
                        //items bought that day
                        items(day.items, key = { it.id }) { item -> BoughtRow(item) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoughtRow(item: GroceryItem) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = AdaptiveColors.card,
            contentColor = AdaptiveColors.ink
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(40.dp).background(AdaptiveColors.groceries, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.ShoppingBasket,
                    contentDescription = null,
                    tint = AdaptiveColors.ink,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    item.description,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = AdaptiveColors.ink
                )
                Text(
                    "Bought by ${item.paidByName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AdaptiveColors.ink.copy(alpha = 0.65f)
                )
                if (item.addedToExpense) {
                    Text(
                        "Added to an expense",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
