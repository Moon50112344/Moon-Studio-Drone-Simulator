package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppStrings
import com.example.ui.components.MoonStudioLogo
import com.example.ui.components.MoonStudioWordmark
import com.example.ui.theme.MoonBgMain
import com.example.ui.theme.MoonPrimaryBlue
import com.example.ui.theme.MoonSurface
import com.example.ui.theme.MoonTextMuted
import com.example.ui.theme.MoonTextPrimary
import com.example.ui.theme.MoonTextSecondary
import com.example.viewmodel.StartupState

@Composable
fun SplashScreen(
    startup: StartupState,
    strings: AppStrings,
    onFinished: () -> Unit
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.84f) }
    val textAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        logoScale.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
        textAlpha.animateTo(1f, tween(400))
    }

    LaunchedEffect(startup.isReady) {
        if (startup.isReady) {
            kotlinx.coroutines.delay(350)
            onFinished()
        }
    }

    val statusText = when (startup.statusKey) {
        "shaders" -> strings.loadingShaders
        "database" -> strings.loadingDatabase
        "world" -> strings.loadingWorld
        "audio" -> strings.loadingAudio
        else -> strings.ready
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Subtle radial blue aura behind official logo
        Box(
            modifier = Modifier
                .size(260.dp)
                .alpha(logoAlpha.value * 0.32f)
                .background(
                    Brush.radialGradient(
                        colors = listOf(MoonPrimaryBlue.copy(alpha = 0.55f), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )

        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            MoonStudioLogo(
                size = 112.dp,
                retryLabel = strings.retryLoadLogo,
                unavailableLabel = strings.logoUnavailable,
                modifier = Modifier
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
            )

            Spacer(Modifier.height(24.dp))

            Column(
                modifier = Modifier.alpha(textAlpha.value),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MoonStudioWordmark(fontSize = 24.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.productSubtitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MoonTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.madeByMoonStudio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MoonTextSecondary
                )
            }

            Spacer(Modifier.height(40.dp))

            LinearProgressIndicator(
                progress = { startup.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = MoonPrimaryBlue,
                trackColor = MoonSurface
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "$statusText ${(startup.progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MoonTextMuted
            )
        }
    }
}
