package com.akhilpal.zyvor.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.akhilpal.zyvor.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * ZYVOR launch screen: midnight black, the supplied chrome Z mark, a platinum
 * wordmark and the tagline. Monochrome only — no neon washes, no bright cycles.
 */
@Composable
internal fun ZyvorSplashScreen(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enter = remember { Animatable(0f) }
    val wordmark = remember { Animatable(0f) }
    val tagline = remember { Animatable(0f) }
    val sheen = rememberInfiniteTransition(label = "splash sheen")
    val sweep by sheen.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep",
    )

    LaunchedEffect(Unit) {
        launch { enter.animateTo(1f, tween(620, easing = CubicBezierEasing(.2f, .9f, .25f, 1f))) }
        delay(180)
        launch { wordmark.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        delay(260)
        launch { tagline.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        delay(1500)
        onSplashFinished()
    }

    Box(
        modifier
            .fillMaxSize()
            .background(ZyvorMidnight),
        contentAlignment = Alignment.Center,
    ) {
        // Soft platinum vignette, very low intensity.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = .07f), Color.Transparent),
                        center = Offset(0.5f, 0.42f),
                        radius = 1200f,
                    ),
                ),
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp),
        ) {
            Box(
                Modifier
                    .size(108.dp)
                    .graphicsLayer {
                        alpha = enter.value
                        scaleX = .86f + .14f * enter.value
                        scaleY = .86f + .14f * enter.value
                    }
                    .clip(RoundedCornerShape(26.dp)),
            ) {
                Image(
                    painter = painterResource(R.drawable.zyvor_icon),
                    contentDescription = "ZYVOR",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                // Platinum light sweep across the mark.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color.Transparent, Color.White.copy(alpha = .16f), Color.Transparent),
                                start = Offset(-260f + sweep * 620f, -260f + sweep * 620f),
                                end = Offset(-120f + sweep * 620f, -120f + sweep * 620f),
                            ),
                        ),
                )
            }
            Spacer(Modifier.height(30.dp))
            Text(
                "ZYVOR",
                modifier = Modifier
                    .alpha(wordmark.value)
                    .graphicsLayer { translationY = (1f - wordmark.value) * 16f },
                color = Color(0xFFF6F7F9),
                fontSize = 30.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 12.sp,
            )
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .width(46.dp)
                    .height(1.dp)
                    .alpha(wordmark.value)
                    .background(Color.White.copy(alpha = .30f)),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "CINEMA WITHOUT LIMITS",
                modifier = Modifier.alpha(tagline.value),
                color = ZyvorPlatinum.copy(alpha = .82f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 3.6.sp,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            "Developed by Akhil Pal",
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 42.dp)
                .alpha(tagline.value * .8f),
            color = Color.White.copy(alpha = .42f),
            fontSize = 11.sp,
            letterSpacing = .8.sp,
        )
    }
}

