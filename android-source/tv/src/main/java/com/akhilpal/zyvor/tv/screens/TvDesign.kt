package com.akhilpal.zyvor.tv.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.akhilpal.zyvor.tv.Movie

/** ZYVOR TV colour system: midnight black, smoky grey, pearl white, platinum silver. */
object TvColors {
    val Midnight = Color(0xFF06070A)
    val Coal = Color(0xFF0E1014)
    val Smoke = Color(0xFF171A1F)
    val Glass = Color(0xFF1D2128)
    val GlassEdge = Color(0xFF2C323B)
    val Pearl = Color(0xFFF5F6F8)
    val Muted = Color(0xFF9AA2AD)
    val Silver = Color(0xFFC6CDD6)
    val Platinum = Color(0xFFEDF1F6)
    val Accent = Color(0xFFB9C6D8)
    val Danger = Color(0xFFFF7A7A)
    val Good = Color(0xFF8BE0A4)
}

object TvText {
    val display = TextStyle(fontSize = 52.sp, fontWeight = FontWeight.Bold, color = TvColors.Pearl, letterSpacing = (-0.5).sp, lineHeight = 58.sp)
    val title = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.SemiBold, color = TvColors.Pearl, letterSpacing = (-0.2).sp)
    val section = TextStyle(fontSize = 23.sp, fontWeight = FontWeight.SemiBold, color = TvColors.Pearl)
    val body = TextStyle(fontSize = 19.sp, color = TvColors.Silver, lineHeight = 27.sp)
    val meta = TextStyle(fontSize = 16.sp, color = TvColors.Muted)
    val label = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Medium, color = TvColors.Pearl)
    val card = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Medium, color = TvColors.Pearl)
    val tiny = TextStyle(fontSize = 14.sp, color = TvColors.Muted)
}

@Composable
fun ZyvorTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = TvColors.Platinum,
            onPrimary = TvColors.Midnight,
            background = TvColors.Midnight,
            onBackground = TvColors.Pearl,
            surface = TvColors.Coal,
            onSurface = TvColors.Pearl,
        ),
        typography = Typography(bodyLarge = TvText.body, titleLarge = TvText.section),
        content = content,
    )
}

/**
 * Remote-first focusable surface. Focus scale is spring based, the focus ring is a
 * platinum outline, and the centre key / enter / click all activate the control.
 */
@Composable
internal fun TvFocusCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    focusedScale: Float = 1.035f,
    enabled: Boolean = true,
    onFocused: (() -> Unit)? = null,
    content: @Composable (Boolean) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (focused && enabled) focusedScale else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "tv-focus-scale",
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused?.invoke()
            }
            .clickable(interactionSource = interaction, indication = null, enabled = enabled) { onClick() },
    ) {
        content(focused)
        if (focused) {
            Box(Modifier.matchParentSize().border(2.dp, TvColors.Platinum, shape))
        }
    }
}

fun Modifier.tvFocusRing(focused: Boolean, shape: Shape = RoundedCornerShape(16.dp)): Modifier =
    if (focused) border(2.dp, TvColors.Platinum, shape) else border(1.dp, Color.White.copy(alpha = 0.06f), shape)

@Composable
internal fun TvActionButton(
    text: String,
    primary: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    TvFocusCard(onClick = onClick, shape = shape, modifier = modifier) { focused ->
        Box(
            Modifier
                .background(
                    when {
                        primary && focused -> TvColors.Platinum
                        primary -> TvColors.Pearl
                        focused -> TvColors.Glass
                        else -> Color.White.copy(alpha = 0.06f)
                    },
                )
                .padding(horizontal = 30.dp, vertical = 14.dp),
        ) {
            Text(
                text,
                style = TvText.label,
                color = if (primary) TvColors.Midnight else TvColors.Pearl,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun TvChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    TvFocusCard(onClick = onClick, shape = shape, modifier = modifier, focusedScale = 1.06f) { focused ->
        Box(
            Modifier
                .background(
                    when {
                        selected -> TvColors.Platinum
                        focused -> TvColors.Glass
                        else -> TvColors.Smoke
                    },
                )
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            Text(
                text,
                style = TvText.label.copy(fontSize = 16.sp),
                color = if (selected) TvColors.Midnight else TvColors.Pearl,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun TvSectionHeader(title: String, subtitle: String? = null, onSeeAll: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 280.dp, end = 44.dp, top = 26.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).height(24.dp).background(TvColors.Platinum, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = TvText.section)
            if (subtitle != null) Text(subtitle, style = TvText.meta)
        }
        if (onSeeAll != null) TvActionButton("See all", onClick = onSeeAll)
    }
}

@Composable
internal fun TvPosterCard(
    movie: Movie,
    onClick: () -> Unit,
    width: Dp = 170.dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(modifier = modifier.width(width)) {
        TvFocusCard(onClick = onClick, shape = shape) { focused ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .clip(shape)
                    .background(TvColors.Smoke),
            ) {
                AsyncImage(
                    model = movie.poster.ifBlank { movie.backdrop },
                    contentDescription = movie.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.6f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.72f),
                            ),
                        ),
                )
                Row(
                    Modifier.align(Alignment.TopEnd).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (movie.rating.isNotBlank() && movie.rating != "—") TvBadge(movie.rating)
                }
                if (focused) {
                    Text(
                        "▶",
                        modifier = Modifier.align(Alignment.Center),
                        color = TvColors.Pearl,
                        style = TvText.title.copy(fontSize = 34.sp),
                    )
                }
            }
        }
        Text(
            movie.title,
            style = TvText.card,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 9.dp, start = 2.dp, end = 2.dp),
        )
        Text(
            listOfNotNull(movie.year.take(4).takeIf { it.isNotBlank() }, movie.type.replaceFirstChar { it.uppercase() })
                .joinToString(" · "),
            style = TvText.tiny,
            maxLines = 1,
            modifier = Modifier.padding(start = 2.dp),
        )
    }
}

@Composable
internal fun TvBadge(text: String) {
    Box(
        Modifier
            .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(6.dp))
            .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    ) {
        Text(text, style = TvText.tiny.copy(fontSize = 12.sp, color = TvColors.Pearl), maxLines = 1)
    }
}

@Composable
internal fun TvRail(
    title: String,
    movies: List<Movie>,
    onOpen: (Movie) -> Unit,
    onSeeAll: (() -> Unit)? = null,
    subtitle: String? = null,
) {
    if (movies.isEmpty()) return
    Column(Modifier.fillMaxWidth()) {
        TvSectionHeader(title, subtitle, onSeeAll)
        LazyRow(
            contentPadding = PaddingValues(start = 280.dp, end = 44.dp, top = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            items(movies, key = { it.id.ifBlank { it.title } }) { movie ->
                TvPosterCard(movie = movie, onClick = { onOpen(movie) })
            }
        }
    }
}

@Composable
internal fun TvLoading(message: String = "Loading") {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, style = TvText.body, color = TvColors.Muted)
    }
}

@Composable
internal fun TvMessage(
    title: String,
    detail: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        Modifier.fillMaxSize().padding(60.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = TvText.title)
        Spacer(Modifier.height(10.dp))
        Text(detail, style = TvText.body, color = TvColors.Muted)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(24.dp))
            TvActionButton(actionLabel, primary = true, onClick = onAction)
        }
    }
}

@Composable
internal fun TvProgressBar(fraction: Float, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.16f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxSize()
                .background(TvColors.Platinum, RoundedCornerShape(50)),
        )
    }
}

/** Horizontal rails fade the edges so posters do not collide with the screen border. */
@Composable
internal fun TvEdgeScrim() {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    0f to TvColors.Midnight.copy(alpha = 0.9f),
                    0.03f to Color.Transparent,
                    0.97f to Color.Transparent,
                    1f to TvColors.Midnight.copy(alpha = 0.9f),
                ),
            ),
    )
}

enum class TvGlyphKind { Home, Movies, Shows, Web, Anime, Search, Downloads, Watchlist, History, Settings, Providers, Bell, Person, About, Play }

@Composable
internal fun TvGlyph(kind: TvGlyphKind, tint: Color, size: Dp = 22.dp) {
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(tint, Offset(x1 * w, y1 * h), Offset(x2 * w, y2 * h), stroke.width, StrokeCap.Round)
        when (kind) {
            TvGlyphKind.Home -> {
                val path = Path().apply {
                    moveTo(0.14f * w, 0.46f * h); lineTo(0.5f * w, 0.16f * h); lineTo(0.86f * w, 0.46f * h)
                }
                drawPath(path, tint, style = stroke)
                line(0.22f, 0.44f, 0.22f, 0.84f); line(0.78f, 0.44f, 0.78f, 0.84f); line(0.22f, 0.84f, 0.78f, 0.84f)
            }
            TvGlyphKind.Movies -> {
                drawRoundRect(tint, Offset(0.12f * w, 0.22f * h), Size(0.76f * w, 0.56f * h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.09f), style = stroke)
                listOf(0.24f, 0.5f, 0.76f).forEach { x -> line(x, 0.2f, x, 0.3f); line(x, 0.7f, x, 0.8f) }
            }
            TvGlyphKind.Shows -> {
                drawRoundRect(tint, Offset(0.12f * w, 0.3f * h), Size(0.76f * w, 0.52f * h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f), style = stroke)
                line(0.34f, 0.9f, 0.66f, 0.9f)
            }
            TvGlyphKind.Web -> {
                val path = Path().apply {
                    moveTo(0.56f * w, 0.1f * h); lineTo(0.3f * w, 0.54f * h); lineTo(0.48f * w, 0.54f * h)
                    lineTo(0.4f * w, 0.9f * h); lineTo(0.7f * w, 0.44f * h); lineTo(0.52f * w, 0.44f * h); close()
                }
                drawPath(path, tint, style = stroke)
            }
            TvGlyphKind.Anime -> {
                val path = Path().apply {
                    moveTo(0.5f * w, 0.08f * h)
                    lineTo(0.6f * w, 0.4f * h); lineTo(0.92f * w, 0.5f * h); lineTo(0.6f * w, 0.6f * h)
                    lineTo(0.5f * w, 0.92f * h); lineTo(0.4f * w, 0.6f * h); lineTo(0.08f * w, 0.5f * h)
                    lineTo(0.4f * w, 0.4f * h); close()
                }
                drawPath(path, tint, style = stroke)
            }
            TvGlyphKind.Search -> {
                drawCircle(tint, radius = 0.29f * w, center = Offset(0.44f * w, 0.44f * h), style = stroke)
                line(0.65f, 0.65f, 0.9f, 0.9f)
            }
            TvGlyphKind.Downloads -> {
                line(0.5f, 0.12f, 0.5f, 0.64f)
                val path = Path().apply {
                    moveTo(0.3f * w, 0.48f * h); lineTo(0.5f * w, 0.7f * h); lineTo(0.7f * w, 0.48f * h)
                }
                drawPath(path, tint, style = stroke)
                line(0.2f, 0.86f, 0.8f, 0.86f)
            }
            TvGlyphKind.Watchlist -> {
                val path = Path().apply {
                    moveTo(0.26f * w, 0.12f * h); lineTo(0.74f * w, 0.12f * h); lineTo(0.74f * w, 0.9f * h)
                    lineTo(0.5f * w, 0.68f * h); lineTo(0.26f * w, 0.9f * h); close()
                }
                drawPath(path, tint, style = stroke)
            }
            TvGlyphKind.History -> {
                drawCircle(tint, radius = 0.34f * w, center = Offset(0.5f * w, 0.5f * h), style = stroke)
                line(0.5f, 0.5f, 0.5f, 0.28f); line(0.5f, 0.5f, 0.68f, 0.58f)
            }
            TvGlyphKind.Settings -> {
                drawCircle(tint, radius = 0.15f * w, center = Offset(0.5f * w, 0.5f * h), style = stroke)
                drawCircle(tint, radius = 0.36f * w, center = Offset(0.5f * w, 0.5f * h), style = stroke)
            }
            TvGlyphKind.Providers -> {
                drawCircle(tint, radius = 0.1f * w, center = Offset(0.28f * w, 0.5f * h), style = stroke)
                drawCircle(tint, radius = 0.1f * w, center = Offset(0.5f * w, 0.5f * h), style = stroke)
                drawCircle(tint, radius = 0.1f * w, center = Offset(0.72f * w, 0.5f * h), style = stroke)
            }
            TvGlyphKind.Bell -> {
                val path = Path().apply {
                    moveTo(0.24f * w, 0.7f * h); lineTo(0.76f * w, 0.7f * h)
                    cubicTo(0.7f * w, 0.6f * h, 0.72f * w, 0.2f * h, 0.5f * w, 0.18f * h)
                    cubicTo(0.28f * w, 0.2f * h, 0.3f * w, 0.6f * h, 0.24f * w, 0.7f * h)
                }
                drawPath(path, tint, style = stroke)
                line(0.42f, 0.8f, 0.58f, 0.8f)
            }
            TvGlyphKind.Person -> {
                drawCircle(tint, radius = 0.18f * w, center = Offset(0.5f * w, 0.34f * h), style = stroke)
                val path = Path().apply {
                    moveTo(0.2f * w, 0.88f * h)
                    cubicTo(0.24f * w, 0.62f * h, 0.76f * w, 0.62f * h, 0.8f * w, 0.88f * h)
                }
                drawPath(path, tint, style = stroke)
            }
            TvGlyphKind.About -> {
                drawCircle(tint, radius = 0.36f * w, center = Offset(0.5f * w, 0.5f * h), style = stroke)
                drawCircle(tint, radius = 0.045f * w, center = Offset(0.5f * w, 0.32f * h))
                line(0.5f, 0.46f, 0.5f, 0.7f)
            }
            TvGlyphKind.Play -> {
                val path = Path().apply {
                    moveTo(0.32f * w, 0.16f * h); lineTo(0.82f * w, 0.5f * h); lineTo(0.32f * w, 0.84f * h); close()
                }
                drawPath(path, tint)
            }
        }
    }
}

private fun DrawScope.noop() = Unit
