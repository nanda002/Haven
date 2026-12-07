package com.app.haven.view.authUI

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.app.haven.R
import com.app.haven.ui.theme.HavenBrandStyle

private val Night = Color(0xFF08080B)
private val Accent = Color(0xFFDCEBF7)
private val TextLight = Color(0xFFF1F5FB)

private const val STAGE_W = 360f
private const val STAGE_H = 760f
private const val LOCKUP_TOP = 478f
private const val LOCKUP_H = 190f
private const val FADE_START = 0.50f
private const val SHOW_ICON = true

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onSignIn: () -> Unit = onGetStarted,
    authContent: (@Composable (onBack: () -> Unit) -> Unit)? = null
) {
    val activity = LocalActivity.current
    val view = LocalView.current
    DisposableEffect(Unit) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = false
        onDispose { if (previous != null) controller.isAppearanceLightStatusBars = previous }
    }

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    var showCard by rememberSaveable { mutableStateOf(false) }
    val lockupAlpha by animateFloatAsState(
        if (visible && !showCard) 1f else 0f, tween(if (showCard) 700 else 1000), label = "lockupAlpha"
    )
    BackHandler(enabled = showCard) { showCard = false }

    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(Modifier.fillMaxSize().background(Night)) {
        val s = maxOf(maxWidth.value / STAGE_W, maxHeight.value / STAGE_H)
        fun d(v: Float): Dp = (v * s).dp
        fun t(v: Float) = (v * s).sp

        val stageW = d(STAGE_W)
        val stageH = d(STAGE_H)
        val stageTop = (maxHeight - stageH) / 2

        Box(Modifier.align(Alignment.Center).size(stageW, stageH)) {
            Image(
                painter = painterResource(R.drawable.option7),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.30f),
                        0.12f to Color.Transparent,
                        FADE_START to Color.Transparent,
                        0.78f to Night.copy(alpha = 0.85f),
                        1f to Night
                    )
                )
            )
        }

        val wantedTop = stageTop + d(LOCKUP_TOP)
        val lowestTop = maxHeight - bottomInset - d(LOCKUP_H) - 60.dp
        val lockupTop = if (wantedTop < lowestTop) wantedTop else lowestTop

        Column(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = lockupTop)
                .alpha(lockupAlpha),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (SHOW_ICON) {
                HouseOutline(d(36f), d(1.4f))
                Spacer(Modifier.height(d(8f)))
            }
            Text(
                "HAVEN",
                style = HavenBrandStyle.copy(
                    color = TextLight,
                    fontSize = t(54f),
                    letterSpacing = t(14f)
                )
            )
            Spacer(Modifier.height(d(10f)))
            Text(
                "COZY  ·  CALM  ·  COMFORT",
                style = TextStyle(
                    color = TextLight.copy(alpha = 0.85f),
                    fontSize = t(10f),
                    letterSpacing = t(3.5f)
                )
            )
            Spacer(Modifier.height(d(25f)))
            OutlinedButton(
                onClick = { if (authContent != null) showCard = true else onGetStarted() },
                enabled = !showCard,
                shape = RoundedCornerShape(50),
                border = BorderStroke(d(1.5f), Accent),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = Accent,
                    disabledContentColor = Accent
                ),
                contentPadding = PaddingValues(horizontal = d(28f)),
                modifier = Modifier.height(d(44f))
            ) {
                Text("WELCOME", fontSize = t(15f), letterSpacing = t(2f))
                Spacer(Modifier.width(d(8f)))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(d(18f)))
            }
        }

        AnimatedVisibility(
            visible = showCard,
            modifier = Modifier.align(Alignment.Center).imePadding(),
            enter = fadeIn(tween(700, delayMillis = 350)) +
                    slideInVertically(tween(700, delayMillis = 350)) { it / 8 },
            exit = fadeOut(tween(400))
        ) {
            val cardShape = RoundedCornerShape(32.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .clip(cardShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.92f), Color(0xFFE6F0FA).copy(alpha = 0.86f))
                        )
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.3f))),
                        cardShape
                    )
                    .padding(24.dp)
            ) {
                authContent?.invoke { showCard = false }
            }
        }
    }
}

@Composable
private fun HouseOutline(size: Dp, strokeWidth: Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.06f, h * 0.50f); lineTo(w * 0.50f, h * 0.10f); lineTo(w * 0.94f, h * 0.50f)
            moveTo(w * 0.20f, h * 0.42f); lineTo(w * 0.20f, h * 0.90f)
            lineTo(w * 0.80f, h * 0.90f); lineTo(w * 0.80f, h * 0.42f)
            moveTo(w * 0.42f, h * 0.90f); lineTo(w * 0.42f, h * 0.64f)
            lineTo(w * 0.58f, h * 0.64f); lineTo(w * 0.58f, h * 0.90f)
        }
        drawPath(path, Accent, style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}