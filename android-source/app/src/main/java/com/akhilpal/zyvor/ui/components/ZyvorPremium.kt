package com.akhilpal.zyvor.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.akhilpal.zyvor.R

/* ------------------------------------------------------------------ */
/* Cinematic reference tokens                                          */
/* ------------------------------------------------------------------ */

internal val PremiumBlack: Color get() = if (isZyvorLightMode) Color(0xFFF4F5F7) else Color(0xFF050506)
internal val PremiumGlass: Color get() = if (isZyvorLightMode) Color(0xFFFFFFFF) else Color(0xFF121316)
internal val PremiumGlassRaised: Color get() = if (isZyvorLightMode) Color(0xFFEDEFF2) else Color(0xFF1A1C20)
internal val PremiumHairline: Color get() = if (isZyvorLightMode) Color.Black.copy(alpha = .08f) else Color.White.copy(alpha = .10f)
internal val PremiumPosterShape = RoundedCornerShape(12.dp)
internal val PremiumTileShape = RoundedCornerShape(16.dp)

/** Subtle depth behind every redesigned page: black with a faint silver wash at the top. */
@Composable
internal fun Modifier.premiumBackdrop(): Modifier = background(
    Brush.verticalGradient(
        0f to if (isZyvorLightMode) Color(0xFFF7F8FA) else Color(0xFF0B0C0F),
        0.35f to MaterialTheme.colorScheme.background,
        1f to MaterialTheme.colorScheme.background,
    ),
)

/** Section title with the reference's quiet "See All  ›" affordance. */
@Composable
internal fun ZyvorSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = "See All",
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 6.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            Modifier.weight(1f),
            color = ZyvorOnSurface,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (actionLabel != null && onAction != null) {
            Row(
                Modifier.clip(CircleShape).pressAction(onClick = onAction)
                    .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(actionLabel, color = ZyvorMuted, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                ZyvorIcon("chevron_left", size = 13.dp, color = ZyvorMuted, modifier = Modifier.padding(start = 2.dp))
            }
        }
    }
}

/** Small uppercase group label ("LIBRARY", "SYSTEM NOTIFICATIONS"). */
@Composable
internal fun ZyvorGroupLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
        color = ZyvorMuted,
        fontSize = 11.sp,
        letterSpacing = 1.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

/**
 * Poster tile from the reference: 2:3 artwork with the title underneath and an
 * optional provider / quality caption that keeps duplicate sources distinguishable.
 */
@Composable
internal fun PremiumPosterTile(
    title: String,
    image: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    showTitle: Boolean = true,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) .97f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "poster press",
    )
    Column(modifier.graphicsLayer { scaleX = scale; scaleY = scale }) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .clip(PremiumPosterShape)
                .background(PremiumGlassRaised)
                .border(.6.dp, PremiumHairline, PremiumPosterShape)
                .pressAction(onClick = onClick),
        ) {
            if (image.isNotBlank()) {
                AsyncImage(
                    model = image,
                    contentDescription = title,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    Modifier.matchParentSize().background(
                        Brush.verticalGradient(0f to Color.Transparent, 0.72f to Color.Transparent, 1f to Color.Black.copy(alpha = .34f)),
                    ),
                )
            }
        }
        if (showTitle) {
            Text(
                title,
                Modifier.padding(top = 7.dp, start = 2.dp, end = 2.dp),
                color = ZyvorOnSurface,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    Modifier.padding(top = 2.dp, start = 2.dp, end = 2.dp),
                    color = ZyvorMuted,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Genre / category tile with artwork and a bottom-left label, as in the search reference. */
@Composable
internal fun PremiumCategoryTile(
    title: String,
    @DrawableRes artwork: Int?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    badge: String? = null,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .aspectRatio(1.32f)
            .clip(shape)
            .background(PremiumGlassRaised)
            .border(.7.dp, PremiumHairline, shape)
            .pressAction(onClick = onClick),
    ) {
        if (artwork != null) {
            Image(
                painterResource(artwork),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = .10f),
                        0.55f to Color.Black.copy(alpha = .30f),
                        1f to Color.Black.copy(alpha = .82f),
                    ),
                ),
            )
        }
        if (badge != null) {
            Text(
                badge,
                Modifier.align(Alignment.TopEnd).padding(8.dp)
                    .clip(CircleShape).background(Color.Black.copy(alpha = .55f))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                color = Color.White,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = .3.sp,
            )
        }
        Text(
            title,
            Modifier.align(Alignment.BottomStart).padding(start = 11.dp, end = 10.dp, bottom = 9.dp),
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.2).sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Primary white pill ("Watch Now") and glass secondary pill ("+ Watchlist"). */
@Composable
internal fun PremiumPrimaryPill(
    label: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = R.drawable.play,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier.height(46.dp).clip(CircleShape)
            .background(if (enabled) ZyvorOnSurface else ZyvorOnSurface.copy(alpha = .4f))
            .pressAction(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                painterResource(icon), null,
                Modifier.size(16.dp).padding(end = 2.dp),
                tint = if (isZyvorLightMode) Color.White else Color.Black,
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            label,
            color = if (isZyvorLightMode) Color.White else Color.Black,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
internal fun PremiumGlassPill(
    label: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    iconName: String? = null,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier.height(46.dp).clip(CircleShape)
            .background(if (selected) ZyvorOnSurface.copy(alpha = .18f) else PremiumGlass)
            .border(1.dp, if (selected) ZyvorOnSurface.copy(alpha = .45f) else PremiumHairline, CircleShape)
            .pressAction(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        when {
            icon != null -> Icon(painterResource(icon), null, Modifier.size(16.dp), tint = ZyvorOnSurface)
            iconName != null -> ZyvorIcon(iconName, size = 16.dp, color = ZyvorOnSurface)
        }
        if (icon != null || iconName != null) Spacer(Modifier.width(8.dp))
        Text(label, color = ZyvorOnSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** Rounded glass row used by More, Provider Manager, Downloads and settings. */
@Composable
internal fun PremiumRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    iconName: String? = null,
    @DrawableRes icon: Int? = null,
    trailing: (@Composable () -> Unit)? = null,
    chevron: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().clip(PremiumTileShape)
            .background(PremiumGlass.copy(alpha = if (isZyvorLightMode) 1f else .86f))
            .border(.6.dp, PremiumHairline, PremiumTileShape)
            .pressAction(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(PremiumGlassRaised),
            contentAlignment = Alignment.Center,
        ) {
            when {
                icon != null -> Icon(painterResource(icon), null, Modifier.size(17.dp), tint = ZyvorOnSurface)
                iconName != null -> ZyvorIcon(iconName, size = 17.dp, color = ZyvorOnSurface)
            }
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, color = ZyvorOnSurface, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = ZyvorMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (trailing != null) trailing()
        if (chevron) ZyvorIcon("chevron_left", size = 14.dp, color = ZyvorMuted)
    }
}

/** Elevated glass card container. */
@Composable
internal fun PremiumCard(
    modifier: Modifier = Modifier,
    shape: Shape = PremiumTileShape,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(PremiumGlass.copy(alpha = if (isZyvorLightMode) 1f else .88f))
            .border(.6.dp, PremiumHairline, shape)
            .padding(14.dp),
        content = content,
    )
}

/** Compact status chip for provider installation / health states. */
@Composable
internal fun PremiumStatusChip(label: String, tone: PremiumTone, modifier: Modifier = Modifier) {
    val (bg, fg) = when (tone) {
        PremiumTone.Positive -> Color(0xFF16301F) to Color(0xFFB4E4C4)
        PremiumTone.Negative -> Color(0xFF331B1B) to Color(0xFFE9BBBB)
        PremiumTone.Warning -> Color(0xFF33280F) to Color(0xFFEBD3A0)
        PremiumTone.Neutral -> PremiumGlassRaised to ZyvorMuted
    }
    Text(
        label,
        modifier.clip(CircleShape).background(bg).padding(horizontal = 9.dp, vertical = 3.5.dp),
        color = fg,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
    )
}

internal enum class PremiumTone { Positive, Negative, Warning, Neutral }

/** Thin progress rail used for provider installation progress. */
@Composable
internal fun PremiumProgressBar(progress: Float, modifier: Modifier = Modifier, height: Dp = 4.dp) {
    Box(
        modifier.fillMaxWidth().height(height).clip(CircleShape).background(PremiumGlassRaised),
    ) {
        if (progress > 0f) {
            Box(
                Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight()
                    .clip(CircleShape).background(ZyvorOnSurface),
            )
        }
    }
}
