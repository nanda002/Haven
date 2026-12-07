package com.app.haven.view.common

import com.app.haven.ui.theme.AdaptiveColors

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.app.haven.ui.theme.HavenHeadingFont
import com.app.haven.ui.theme.HavenBlue
import com.app.haven.ui.theme.PlaqueCream

private val CollapseDistance = 100.dp

@Composable
fun HavenNameplate(title: String, scrollState: ScrollState, onMenu: (() -> Unit)?, onClick: (() -> Unit)? = null) {
    val collapsePx = with(LocalDensity.current) { CollapseDistance.toPx() }
    val p = (scrollState.value / collapsePx).coerceIn(0f, 1f)

    val outerRadius = lerp(16.dp, 10.dp, p)
    val lineInset = lerp(6.dp, 3.dp, p)
    val innerInset = lerp(4.dp, 3.dp, p)
    val dot = lerp(6.dp, 4.dp, p)
    val vPad = lerp(10.dp, 5.dp, p)
    val hPad = lerp(22.dp, 16.dp, p)

    Box(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = lerp(10.dp, 6.dp, p))
    ) {
        // no menu button when onMenu is null (e.g. the welcome step)
        if (onMenu != null) IconButton(onClick = onMenu, modifier = Modifier.align(Alignment.CenterStart)) {
            val menuColor = AdaptiveColors.ink
            Canvas(
                modifier = Modifier
                    .size(26.dp)
                    .semantics { contentDescription = "Open menu" }
            ) {
                val stroke = 2.dp.toPx()

                listOf(0.95f, 0.70f, 0.45f).forEachIndexed { index, length ->
                    val y = size.height * (0.25f + index * 0.25f)

                    drawLine(
                        color = menuColor,
                        start = Offset(stroke / 2, y),
                        end = Offset(size.width * length, y),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        val outer = RoundedCornerShape(outerRadius)
        Box(
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 52.dp)
                .widthIn(min = lerp(190.dp, 120.dp, p))
                .clip(outer)
                .then(
                    if (onClick != null)
                        Modifier.clickable(onClickLabel = "Open household details", onClick = onClick)
                        else Modifier
                )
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
                            fontSize = lerp(30.sp, 18.sp, p)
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