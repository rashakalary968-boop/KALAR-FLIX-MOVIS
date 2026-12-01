package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.Cinematic3DBackground
import com.example.ui.components.KalarFlixLogo
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.LuxuryGold
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay

@Composable
fun SplashScreen() {
    val strings = LocalAppStrings.current
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(50)
        visible = true
    }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.78f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "splash_logo_scale"
    )
    val tiltX by animateFloatAsState(
        targetValue = if (visible) 0f else 18f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "splash_logo_tilt"
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "splash_logo_alpha"
    )
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0.05f,
        animationSpec = tween(durationMillis = 1080, easing = LinearEasing),
        label = "splash_progress"
    )

    Cinematic3DBackground(showTheaterGlow = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
                .testTag("splash_screen"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationX = tiltX
                    cameraDistance = 14f * density
                    this.alpha = alpha
                }
            ) {
                KalarFlixLogo(
                    size = 204.dp,
                    contentDescription = strings.appName,
                    animate3D = true
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite
                )

                Spacer(modifier = Modifier.height(22.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    color = LuxuryGold,
                    trackColor = CinemaRed.copy(alpha = 0.28f),
                    modifier = Modifier
                        .width(210.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .testTag("splash_progress_bar")
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = strings.welcomeMessage,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = LuxuryGold,
                    modifier = Modifier.testTag("splash_welcome_text")
                )
            }
        }
    }
}
