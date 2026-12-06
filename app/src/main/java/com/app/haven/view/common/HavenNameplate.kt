package com.app.haven.view.common

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.app.haven.ui.theme.HavenHeadingFont
import com.app.haven.ui.theme.HavenBlue
import com.app.haven.ui.theme.PlaqueCream

private val CollapseDistance = 120.dp

@Composable
fun HavenNameplate(title: String, scrollState: ScrollState, onMenu: () -> Unit) {
    val collapsePx = with(LocalDensity.current) { CollapseDistance.toPx() }
    val p = (scrollState.value / collapsePx).coerceIn(0f, 1f)

    val outerRadius = lerp(16.dp, 10.dp, p)
    val lineInset = lerp(6.dp, 3.dp, p)
    val innerInset = lerp(4.dp, 3.dp, p)
    val dot = lerp(6.dp, 4.dp, p)
    val vPad = lerp(14.dp, 5.dp, p)
    val hPad = lerp(26.dp, 16.dp, p)

    Box(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = lerp(10.dp, 6.dp, p))
    ) {
        IconButton(onClick = onMenu, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.Filled.Menu, contentDescription = "Open menu", tint = HavenBlue)
        }

        val outer = RoundedCornerShape(outerRadius)
        Box(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 52.dp)
                .widthIn(min = lerp(190.dp, 120.dp, p))
                .background(HavenBlue, outer)
                .padding(lineInset)
                .border(1.5.dp, PlaqueCream, RoundedCornerShape(lerp(12.dp, 7.dp, p)))
                .padding(innerInset)
                .border(0.75.dp, PlaqueCream.copy(alpha = 0.8f), RoundedCornerShape(lerp(9.dp, 5.dp, p)))
        ) {
            Row(
                Modifier.padding(horizontal = hPad, vertical = vPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(lerp(14.dp, 8.dp, p))
            ) {
                Box(Modifier.size(dot).background(PlaqueCream, CircleShape))
                Column(
                    Modifier.weight(1f, fill = false),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "HOME",
                        style = TextStyle(
                            fontFamily = HavenHeadingFont,
                            color = PlaqueCream,
                            fontSize = lerp(11.sp, 7.sp, p),
                            letterSpacing = lerp(5.sp, 3.sp, p)
                        )
                    )
                    Text(
                        title,
                        style = TextStyle(
                            fontFamily = HavenHeadingFont,
                            color = PlaqueCream,
                            fontSize = lerp(34.sp, 18.sp, p)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(Modifier.size(dot).background(PlaqueCream, CircleShape))
            }
        }
    }
}