package com.app.haven.view.homeUI

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.haven.domain.grocerylist.GroceryItem
import com.app.haven.ui.theme.DashboardColors

private const val MAX_ITEMS = 5

@Composable
fun HomeGroceryCard(items: List<GroceryItem>, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Grocery list", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (items.isNotEmpty()) {
                Text("${items.size} to buy", fontSize = 12.sp, color = DashboardColors.Muted)
            }
        }
        DashCard(onClick) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (items.isEmpty()) {
                    Text("All stocked up, nothing to buy!", fontSize = 14.sp)
                } else {
                    items.take(MAX_ITEMS).forEach { GroceryCardRow(it) }
                    if (items.size > MAX_ITEMS) {
                        Text("+${items.size - MAX_ITEMS} more", fontSize = 12.sp, color = DashboardColors.Muted)
                    }
                }
            }
        }
    }
}

@Composable
fun GroceryCardRow(item: GroceryItem) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).border(1.5.dp, DashboardColors.Line, CircleShape))
        Spacer(Modifier.width(14.dp))
        Text(
            item.description, fontSize = 14.sp, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
        )
    }
}