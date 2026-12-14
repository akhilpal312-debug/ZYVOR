package com.akhilpal.zyvor.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.akhilpal.zyvor.R
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/* ------------------------------------------------------------------ */
/* Copy and animation sets                                             */
/* ------------------------------------------------------------------ */

private data class SupportMoment(val headline: String, val body: String)

private val supportMoments = listOf(
    SupportMoment(
        "Support ZYVOR ❤️",
        "Enjoying ZYVOR? 🥺\n\nI work hard to keep this application improving and available for everyone. " +
            "My home situation is a little difficult, and your small support could make a meaningful difference.\n\n" +
            "If you enjoy using ZYVOR, consider supporting this project. Every bit of kindness is appreciated. ❤️",
    ),
    SupportMoment(
        "A little help goes a long way 💛",
        "ZYVOR is free, ad-light and built in my own time. If it makes your evenings better, " +
            "a small contribution helps me pay for the things that keep it running.\n\n" +
            "There is no pressure. Watching, sharing and kind words already mean a lot. 🥺",
    ),
    SupportMoment(
        "You keep ZYVOR alive ❤️",
        "Every update takes late nights, testing and a lot of coffee. Your support helps me fix bugs faster " +
            "and add the features you ask for.\n\n" +
            "If you can help, thank you from the bottom of my heart. If you cannot, enjoy the app — that is enough. 💛",
    ),
    SupportMoment(
        "Thank you for being here 🥺",
        "I built ZYVOR because I love movies and wanted a calm, beautiful place to watch them. " +
            "Your kindness keeps that dream going.\n\n" +
            "Support is always optional. Every single share, rating and message helps too. ❤️",
    ),
)

private val supportAnimations = listOf(
    R.raw.support_pleading,
    R.raw.support_crying,
    R.raw.support_teary,
    R.raw.support_grateful,
)

/* ------------------------------------------------------------------ */
/* Overlay                                                             */
/* ------------------------------------------------------------------ */

/**
 * The Donate / Support experience. [prompt] shows the short, dismissible first-launch and
 * update card; the full screen with the UPI QR opens from the heart icon and from that card.
 */
@Composable
internal fun ZyvorSupportOverlay(
    visible: Boolean,
    prompt: Boolean,
    onDismiss: () -> Unit,
    onOpenFull: () -> Unit,
) {
    var moment by remember { mutableIntStateOf(0) }
    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        while (true) {
            delay(9_000)
            moment++
        }
    }
    BackHandler(enabled = visible) { onDismiss() }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(180)),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = .62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = visible,
                enter = scaleIn(tween(240), initialScale = .94f) + fadeIn(tween(200)),
                exit = scaleOut(tween(180), targetScale = .96f) + fadeOut(tween(140)),
            ) {
                Box(Modifier.padding(horizontal = 16.dp).clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )) {
                    if (prompt) {
                        SupportPromptCard(
                            moment = supportMoments[moment % supportMoments.size],
                            animation = supportAnimations[moment % supportAnimations.size],
                            onDismiss = onDismiss,
                            onOpenFull = onOpenFull,
                        )
                    } else {
                        SupportFullCard(
                            moment = supportMoments[moment % supportMoments.size],
                            animation = supportAnimations[moment % supportAnimations.size],
                            onClose = onDismiss,
                        )
                    }
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Cards                                                               */
/* ------------------------------------------------------------------ */

@Composable
private fun SupportPromptCard(
    moment: SupportMoment,
    animation: Int,
    onDismiss: () -> Unit,
    onOpenFull: () -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .widthIn(max = 380.dp)
            .clip(shape)
            .background(PremiumGlass)
            .border(1.dp, PremiumHairline, shape)
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth()) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(PremiumGlassRaised)
                    .border(.7.dp, PremiumHairline, CircleShape),
            ) {
                Icon(
                    painterResource(R.drawable.provider_close),
                    "Dismiss support message",
                    Modifier.size(15.dp),
                    tint = ZyvorOnSurface,
                )
            }
            AnimatedEmoji(animation, Modifier.align(Alignment.TopCenter).size(96.dp))
        }
        AnimatedContent(
            targetState = moment,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) },
            label = "Support prompt copy",
        ) { current ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    current.headline,
                    color = ZyvorOnSurface,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    current.body,
                    color = ZyvorMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SupportGlassButton(
                label = "Maybe later",
                modifier = Modifier.weight(1f),
                onClick = onDismiss,
            )
            SupportPrimaryButton(
                label = "Support",
                icon = R.drawable.ic_donate,
                modifier = Modifier.weight(1f),
                onClick = onOpenFull,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Support is always optional.",
            color = ZyvorMuted,
            fontSize = 10.5.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SupportFullCard(
    moment: SupportMoment,
    animation: Int,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val qr = remember(context) { SupportQr.load(context) }
    var zoomed by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .widthIn(max = 430.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(PremiumGlassRaised, PremiumGlass),
                ),
            )
            .border(1.dp, PremiumHairline, shape)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Support ZYVOR",
                Modifier.weight(1f),
                color = ZyvorOnSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(PremiumGlassRaised)
                    .border(.7.dp, PremiumHairline, CircleShape),
            ) {
                Icon(
                    painterResource(R.drawable.provider_close),
                    "Close support screen",
                    Modifier.size(15.dp),
                    tint = ZyvorOnSurface,
                )
            }
        }
        AnimatedEmoji(animation, Modifier.size(104.dp).padding(top = 4.dp))
        AnimatedContent(
            targetState = moment,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) },
            label = "Support screen copy",
        ) { current ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    current.headline,
                    color = ZyvorOnSurface,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    current.body,
                    color = ZyvorMuted,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "SCAN TO SUPPORT",
            color = ZyvorMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.6.sp,
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .size(228.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White)
                .border(1.dp, PremiumHairline, RoundedCornerShape(20.dp))
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (qr != null) {
                Image(
                    bitmap = qr.asImageBitmap(),
                    contentDescription = "UPI QR code to support ZYVOR",
                    modifier = Modifier.fillMaxSize().clickable { zoomed = true },
                    contentScale = ContentScale.Fit,
                )
            } else {
                Column(
                    Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "QR not available yet",
                        color = Color(0xFF1A1A1A),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "The support QR image is missing from this build. Please try again in the next update.",
                        color = Color(0xFF555555),
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        if (qr != null) {
            Text(
                "Open any UPI app and scan this code.",
                Modifier.padding(top = 8.dp),
                color = ZyvorMuted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(16.dp))
        SupportPrimaryButton(
            label = "Donate via UPI",
            icon = R.drawable.ic_donate,
            modifier = Modifier.fillMaxWidth(),
            enabled = qr != null,
            onClick = { zoomed = true },
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SupportGlassButton(
                label = "Save QR",
                modifier = Modifier.weight(1f),
                enabled = qr != null,
                iconName = "download",
                onClick = {
                    val bitmap = qr ?: return@SupportGlassButton
                    scope.launch {
                        val message = withContext(Dispatchers.IO) {
                            runCatching { SupportQr.save(context, bitmap) }
                                .getOrDefault("Could not save the QR image.")
                        }
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
                },
            )
            SupportGlassButton(
                label = "Share QR",
                modifier = Modifier.weight(1f),
                enabled = qr != null,
                icon = R.drawable.ic_share,
                onClick = {
                    val bitmap = qr ?: return@SupportGlassButton
                    runCatching { SupportQr.share(context, bitmap) }
                        .onFailure {
                            Toast.makeText(context, "No app is available to share the QR.", Toast.LENGTH_SHORT).show()
                        }
                },
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Support is optional. ZYVOR stays free and works the same without it.\n" +
                "Your UPI app handles the payment; ZYVOR cannot verify a payment.",
            color = ZyvorMuted,
            fontSize = 10.sp,
            lineHeight = 14.sp,
            textAlign = TextAlign.Center,
        )
    }

    if (zoomed && qr != null) {
        Dialog(onDismissRequest = { zoomed = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Scan to Support",
                    color = Color(0xFF111111),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))
                Image(
                    bitmap = qr.asImageBitmap(),
                    contentDescription = "UPI QR code to support ZYVOR",
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    contentScale = ContentScale.Fit,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Open any UPI app and scan this code. Check the payee name in your app before you pay.",
                    color = Color(0xFF444444),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Small pieces                                                        */
/* ------------------------------------------------------------------ */

@Composable
private fun AnimatedEmoji(animation: Int, modifier: Modifier = Modifier) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(animation))
    LottieAnimation(
        composition = composition,
        iterations = LottieConstants.IterateForever,
        modifier = modifier,
    )
}

@Composable
private fun SupportPrimaryButton(
    label: String,
    modifier: Modifier = Modifier,
    icon: Int? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .height(46.dp)
            .clip(CircleShape)
            .background(if (enabled) ZyvorOnSurface else ZyvorOnSurface.copy(alpha = .35f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                painterResource(icon),
                null,
                Modifier.size(15.dp),
                tint = if (isZyvorLightMode) Color.White else Color.Black,
            )
            Spacer(Modifier.width(7.dp))
        }
        Text(
            label,
            color = if (isZyvorLightMode) Color.White else Color.Black,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun SupportGlassButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: Int? = null,
    iconName: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .height(46.dp)
            .clip(CircleShape)
            .background(PremiumGlassRaised)
            .border(.8.dp, PremiumHairline, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val tint = if (enabled) ZyvorOnSurface else ZyvorMuted
        when {
            icon != null -> Icon(painterResource(icon), null, Modifier.size(15.dp), tint = tint)
            iconName != null -> ZyvorIcon(iconName, size = 15.dp, color = tint)
        }
        if (icon != null || iconName != null) Spacer(Modifier.width(7.dp))
        Text(
            label,
            color = tint,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}
