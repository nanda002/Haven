package com.app.haven.view.authUI

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.haven.ui.theme.HavenColors

// First screen for signed-out users: app name, tagline, Get started button and a sign-in link.
// onSignIn defaults to onGetStarted, so existing calls keep working.
@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onSignIn: () -> Unit = onGetStarted
) {
    val tileShape = RoundedCornerShape(24.dp)
    val pill = RoundedCornerShape(50)

    Box(
        Modifier
            .fillMaxSize()
            .background(HavenColors.WelcomeBackground)
            .systemBarsPadding()
            .padding(32.dp)
    ) {
        // soft glow behind the logo
        Box(
            Modifier
                .size(340.dp)
                .align(Alignment.Center)
                .offset(y = (-90).dp)
                .background(
                    Brush.radialGradient(listOf(HavenColors.Glow.copy(alpha = 0.7f), Color.Transparent)),
                    CircleShape
                )
        )

        Column(
            Modifier.align(Alignment.Center).padding(bottom = 48.dp),   // sits a little above the middle
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(80.dp)
                    .shadow(12.dp, tileShape, ambientColor = HavenColors.BlueShadow, spotColor = HavenColors.BlueShadow)
                    .clip(tileShape)
                    .background(HavenColors.TileGradient)
                    .border(1.dp, HavenColors.TileBorder, tileShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Home, contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp))
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "HAVEN",
                fontSize = 40.sp,
                letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold,
                color = HavenColors.InkNavy
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Roommate life, minus the chaos.",
                style = MaterialTheme.typography.bodyLarge,
                color = HavenColors.Slate,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(40.dp))

            Button(
                onClick = onGetStarted,
                shape = pill,
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .shadow(4.dp, pill, ambientColor = HavenColors.BlueShadow, spotColor = HavenColors.BlueShadow)
            ) {
                Box(
                    Modifier.fillMaxSize().background(HavenColors.TileGradient, pill),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Get started", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
            }

            TextButton(onClick = onSignIn) {
                Text("I already have an account", color = HavenColors.Slate)
            }
        }

        Text(
            "COZY  ·  CALM  ·  CONNECTED",
            style = MaterialTheme.typography.labelMedium,
            letterSpacing = 1.sp,
            color = HavenColors.Slate.copy(alpha = 0.7f),
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}