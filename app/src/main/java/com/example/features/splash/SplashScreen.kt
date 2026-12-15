package com.example.features.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.delay

/**
 * Branded Splash Screen shown immediately on app icon tap, then routing directly to the Home dashboard
 * once local offline question & note banks are ready (with a brief 1.1s display and 2.5s fail-safe ceiling).
 */
@Composable
fun SplashScreen(
    isLoadingData: Boolean,
    onNavigateToHome: () -> Unit
) {
    val scale = remember { Animatable(0.75f) }
    val alpha = remember { Animatable(0f) }
    var minDisplayElapsed by remember { mutableStateOf(false) }
    var hasNavigated by remember { mutableStateOf(false) }
    val latestOnNavigateToHome by rememberUpdatedState(onNavigateToHome)

    fun navigateToHomeOnce() {
        if (hasNavigated) return
        hasNavigated = true
        latestOnNavigateToHome()
    }

    LaunchedEffect(Unit) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(420))
    }

    // Ensure the Splash screen displays smoothly after tapping the launcher icon
    LaunchedEffect(Unit) {
        delay(1_100L)
        minDisplayElapsed = true
    }

    // Route directly to Home as soon as minimum splash display and offline data load both finish
    LaunchedEffect(minDisplayElapsed, isLoadingData) {
        if (minDisplayElapsed && !isLoadingData) {
            navigateToHomeOnce()
        }
    }

    // Fail-safe ceiling so SplashScreen can never stall indefinitely on any device
    LaunchedEffect(Unit) {
        delay(2_500L)
        navigateToHomeOnce()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0E4525),
                        Color(0xFF145A32),
                        Color(0xFF0B2F1A)
                    )
                )
            )
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .padding(32.dp)
                .alpha(alpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                modifier = Modifier
                    .size(112.dp)
                    .scale(scale.value),
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 12.dp,
                color = Color(0xFF145A32)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_jharkhand_gk_fg_1795108347617),
                    contentDescription = "Jharkhand GK emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(28.dp))
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Jharkhand GK",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "झारखंड सामान्य ज्ञान",
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFFF6C65B),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "JPSC • JSSC CGL • JTET • 100% Offline",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFD6F2E0),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }
            Spacer(modifier = Modifier.height(28.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .width(156.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = Color(0xFFF6C65B),
                trackColor = Color.White.copy(alpha = 0.18f)
            )
        }
    }
}
