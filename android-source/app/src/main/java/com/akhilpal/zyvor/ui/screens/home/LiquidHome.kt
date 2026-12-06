package com.akhilpal.zyvor.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import android.os.SystemClock
import coil.compose.AsyncImage
import com.akhilpal.zyvor.ProviderContentRef
import com.akhilpal.zyvor.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/* ── Liquid glass vocabulary ─────────────────────────────────────────────── */

internal enum class HomeCategory(val label: String) {
    Home("Home"),
    Movies("Movies"),
    Series("Series"),
    TvShows("TV Shows"),
}

/** One provider catalog rendered as its own poster shelf below the hero deck. */
internal data class HomeShelf(
    val title: String,
    val filter: String,
    val posts: List<ProviderContentRef>,
    /** Provider identity kept on the shelf so sources stay separate and labelled on Home. */
    val providerLabel: String = "",
    val providerIcon: String = "",
    val providerKey: String = "",
)

private val LiquidBurgundy = Color(0xFF7A1030)
private val LiquidBurgundyBright = Color(0xFFC4144B)
private val LiquidPink = Color(0xFFFF5C8A)

private data class LiquidSkin(
    val text: Color,
    val muted: Color,
    val glassTint: Color,
    val edge: Color,
    val glow: Color,
    val badge: Color,
)

@Composable
private fun liquidSkin(light: Boolean): LiquidSkin = if (light) {
    LiquidSkin(
        text = Color(0xFF1A1013),
        muted = Color(0xFF6C5A60),
        glassTint = Color(0xFFFFFFFF),
        edge = Color(0xFF1A1013).copy(alpha = .10f),
        glow = LiquidBurgundy,
        badge = Color(0xFF8C1030),
    )
} else {
    LiquidSkin(
        text = Color(0xFFF8F4F6),
        muted = Color(0xFFB5A5AC),
        glassTint = Color(0xFF170D11),
        edge = Color.White.copy(alpha = .16f),
        glow = LiquidBurgundy,
        badge = Color(0xFFF3C34A),
    )
}

/** Translucent, frosted surface with a lifted specular rim — the shared glass primitive. */
@Composable
internal fun Modifier.liquidGlass(
    shape: Shape = RoundedCornerShape(24.dp),
    elevation: Dp = 14.dp,
    tint: Color = Color(0xFF170D11),
    glow: Color = LiquidBurgundy,
    strength: Float = 1f,
): Modifier {
    val light = isZyvorLightMode
    val topTint = if (light) Color.White.copy(alpha = .92f) else Color.White.copy(alpha = .11f * strength)
    val midTint = if (light) Color.White.copy(alpha = .74f) else tint.copy(alpha = .62f)
    val bottomTint = if (light) Color.White.copy(alpha = .86f) else Color.Black.copy(alpha = .34f * strength)
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = glow.copy(alpha = .55f),
            spotColor = Color.Black.copy(alpha = .82f),
        )
        .clip(shape)
        .background(Brush.verticalGradient(listOf(topTint, midTint, bottomTint)), shape)
        .border(
            width = .8.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = .38f * strength),
                    Color.White.copy(alpha = .06f),
                    Color.White.copy(alpha = .22f * strength),
                ),
            ),
            shape = shape,
        )
}

/* ── Screen ─────────────────────────────────────────────────────────────── */

/**
 * Cinematic home screen: glass header, sliding category rail, a spring-driven
 * layered card deck and a real-artwork "For You" shelf. Every piece of content
 * comes from the installed provider; nothing here is hard-coded.
 */
@Composable
internal fun LiquidHomeScreen(
    deck: List<ProviderContentRef>,
    forYou: List<ProviderContentRef>,
    shelves: List<HomeShelf> = emptyList(),
    loading: Boolean,
    error: String?,
    resetKey: String,
    accent: Color = Color.White,
    dynamicWash: Color? = null,
    continueWatching: (@Composable () -> Unit)? = null,
    loadMeta: suspend (ProviderContentRef) -> Map<String, Any?>?,
    onCoverArtwork: (String) -> Unit = {},
    onSelect: (ProviderContentRef) -> Unit,
    onSeeAll: (() -> Unit)?,
    onGenres: (() -> Unit)?,
    onShelfAll: ((HomeShelf) -> Unit)? = null,
    onRetry: () -> Unit,
    onCategory: (HomeCategory) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenCast: () -> Unit,
    isCasting: Boolean,
    profile: com.akhilpal.zyvor.ZyvorProfile? = null,
    onOpenProfiles: () -> Unit = {},
) {
    val light = isZyvorLightMode
    val skin = liquidSkin(light)
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    val cardWidth = (screenWidth * .68f).coerceIn(200.dp, 316.dp)
    val cardHeight = cardWidth * 1.36f

    val deckKeys = remember(deck) { deck.map { it.link } }
    var index by remember(deckKeys) { mutableIntStateOf(0) }
    val metaCache = remember(deckKeys) { mutableStateMapOf<String, Map<String, Any?>?>() }
    val current = deck.getOrNull(index)

    // Every catalog becomes its own shelf so the home screen keeps scrolling past
    // the deck and "For You" instead of ending there.
    val shelfRows = remember(shelves, deck, forYou) {
        // Keep every provider title on every shelf. Repeating titles across shelves is
        // intentional (each provider's catalog is its own source); never drop them.
        shelves.mapNotNull { shelf ->
            val posts = shelf.posts
            if (posts.isEmpty()) null else shelf.copy(posts = posts)
        }
    }

    LaunchedEffect(deckKeys, index) {
        val card = deck.getOrNull(index) ?: return@LaunchedEffect
        if (!metaCache.containsKey(card.link)) {
            metaCache[card.link] = null
            metaCache[card.link] = loadMeta(card)
        }
    }
    LaunchedEffect(current?.link, current?.image, resetKey) {
        current?.image?.takeIf { it.isNotBlank() }?.let(onCoverArtwork)
    }

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(resetKey) { entered = true }
    // Netflix-style hero rotation: the featured banner advances on its own. `index` is part
    // of the key, so a manual swipe also restarts the seven-second timer instead of fighting it.
    LaunchedEffect(deckKeys, index, entered) {
        if (deck.size > 1 && entered) {
            delay(7_000)
            index = (index + 1) % deck.size
        }
    }
    val enter by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(560, easing = CubicBezierEasing(.22f, 1f, .36f, 1f)),
        label = "Home entrance",
    )

    Box(
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val vertical = Brush.verticalGradient(
                    0f to (if (light) Color(0xFFF8F0F3) else Color(0xFF0A0406)),
                    .32f to (if (light) Color(0xFFF3E6EA) else Color(0xFF170810)),
                    .72f to (if (light) Color(0xFFF7EFF2) else Color(0xFF0E0509)),
                    1f to (if (light) Color(0xFFF4EAEE) else Color(0xFF060204)),
                )
                val centerGlow = Brush.radialGradient(
                    listOf(skin.glow.copy(alpha = if (light) .20f else .48f), Color.Transparent),
                    center = Offset(size.width * .5f, size.height * .34f),
                    radius = size.width * .92f,
                )
                val cornerGlow = Brush.radialGradient(
                    listOf(
                        LiquidPink.copy(alpha = if (light) .12f else .20f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 1.02f, size.height * .06f),
                    radius = size.width * .78f,
                )
                onDrawBehind {
                    drawRect(vertical)
                    if (dynamicWash != null) {
                        drawRect(dynamicWash.copy(alpha = if (light) .10f else .22f))
                    }
                    drawRect(centerGlow)
                    drawRect(cornerGlow)
                }
            },
    ) {
        Column(Modifier.fillMaxSize()) {
            LiquidHeader(
                skin = skin,
                onMenu = onOpenMenu,
                onSearch = onOpenSearch,
                onNotifications = onOpenNotifications,
                onCast = onOpenCast,
                isCasting = isCasting,
                profile = profile,
                onOpenProfiles = onOpenProfiles,
            )
            LiquidCategoryRail(
                skin = skin,
                accent = accent,
                selected = HomeCategory.Home,
                onSelect = onCategory,
            )
            val listState = rememberLazyListState()
            // The bottom bar drops away while the catalogue is scrolled down and snaps back
            // the instant the user scrolls up, keeping the poster wall full-bleed.
            NavBarAutoHide(listState)
            LazyColumn(
                Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(top = 10.dp, bottom = 128.dp),
            ) {
                item(key = "deck") {
                    Column(
                        Modifier.graphicsLayer {
                            alpha = enter
                            translationY = (1f - enter) * 28.dp.toPx()
                        },
                    ) {
                        if (deck.isEmpty()) {
                            LiquidDeckPlaceholder(
                                skin = skin,
                                loading = loading,
                                error = error,
                                cardWidth = cardWidth,
                                cardHeight = cardHeight,
                                onRetry = onRetry,
                            )
                        } else {
                            val layoutStep = with(LocalDensity.current) { (cardWidth * .42f).toPx() }
                            LiquidDeck(
                                cards = deck,
                                index = index,
                                onIndexChange = { index = it },
                                onOpen = onSelect,
                                cardWidth = cardWidth,
                                cardHeight = cardHeight,
                                layoutStep = layoutStep,
                                glow = skin.glow,
                                skin = skin,
                            )
                            LiquidPagination(
                                count = deck.size,
                                index = index,
                                skin = skin,
                                onSelect = { index = it },
                            )
                            LiquidFeaturedInfo(
                                skin = skin,
                                title = current?.let { card ->
                                    metaText(metaCache[card.link], "title").ifBlank { card.title }
                                }.orEmpty(),
                                year = current?.let { card ->
                                    firstNonBlank(
                                        metaText(metaCache[card.link], "year"),
                                        metaText(card.post, "year"),
                                        metaText(metaCache[card.link], "releaseInfo"),
                                    )
                                }.orEmpty(),
                                genres = current?.let { card ->
                                    metaGenres(metaCache[card.link])
                                        .ifEmpty { metaGenres(card.post) }
                                        .ifEmpty {
                                            metaText(metaCache[card.link], "genre")
                                                .split(',')
                                                .map { it.trim() }
                                                .filter { it.isNotBlank() }
                                        }
                                }.orEmpty(),
                                rating = current?.let { card ->
                                    firstNonBlank(
                                        metaText(metaCache[card.link], "rating"),
                                        metaText(card.post, "rating"),
                                        metaText(metaCache[card.link], "imdbRating"),
                                    ).ifBlank { null }
                                },
                                image = current?.image.orEmpty(),
                                onWatch = { current?.let(onSelect) },
                            )
                        }
                    }
                }
                if (continueWatching != null) {
                    item(key = "continue-watching") { continueWatching() }
                }
                item(key = "for-you-header") {
                    LiquidSectionHeader(
                        title = "For You",
                        skin = skin,
                        onSeeAll = onSeeAll,
                        onGenres = onGenres,
                    )
                }
                if (forYou.isEmpty()) {
                    if (!loading) item(key = "for-you-empty") {
                        Text(
                            "No more titles to recommend yet.",
                            Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            color = skin.muted,
                            fontSize = 13.sp,
                        )
                    }
                } else {
                    item(key = "for-you") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            itemsIndexed(forYou, key = { index, post -> "${post.link.ifBlank { post.title }}#$index" }) { _, post ->
                                LiquidPosterTile(post = post, skin = skin) { onSelect(it) }
                            }
                        }
                    }
                }
                itemsIndexed(shelfRows, key = { index, shelf -> "shelf-${shelf.providerKey}-${shelf.title}-${shelf.filter}-$index" }) { index, shelf ->
                    Column(Modifier.padding(top = 4.dp)) {
                        val previousProvider = shelfRows.getOrNull(index - 1)?.providerKey
                        if (shelf.providerKey.isNotBlank() && shelf.providerKey != previousProvider) {
                            LiquidProviderHeader(shelf = shelf, skin = skin)
                        }
                        LiquidSectionHeader(
                            title = shelf.title,
                            skin = skin,
                            onSeeAll = onShelfAll?.let { action -> { action(shelf) } },
                            onGenres = null,
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            itemsIndexed(shelf.posts, key = { index, post -> "${post.link.ifBlank { post.title }}#$index" }) { _, post ->
                                LiquidPosterTile(post = post, skin = skin) { onSelect(it) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ── Header ─────────────────────────────────────────────────────────────── */

@Composable
private fun LiquidHeader(
    skin: LiquidSkin,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
    onCast: () -> Unit,
    isCasting: Boolean,
    profile: com.akhilpal.zyvor.ZyvorProfile? = null,
    onOpenProfiles: () -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The old square logo is gone: the app signs itself in a decorative wordmark that
        // also keeps the source drawer reachable (tap the name).
        Text(
            "乙丫Ѵ口尺",
            Modifier
                .weight(1f)
                .pressAction(onClick = onMenu)
                .padding(vertical = 4.dp),
            color = skin.text,
            fontSize = 24.sp,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.5.sp,
            maxLines = 1,
        )
        if (isCasting) {
            LiquidGlassCircle(
                size = 44.dp,
                onClick = onCast,
                contentDescription = "Cast controller",
            ) {
                Icon(
                    painterResource(R.drawable.ic_cast),
                    null,
                    Modifier.size(19.dp),
                    tint = LiquidPink,
                )
            }
            Spacer(Modifier.width(10.dp))
        }
        // Search lives in the bottom bar, so the header carries no second search button.
        LiquidGlassCircle(size = 44.dp, onClick = onNotifications, contentDescription = "Notifications") {
            Icon(
                painterResource(R.drawable.ic_settings_notifications),
                null,
                Modifier.size(20.dp),
                tint = skin.text,
            )
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .pressAction(onClick = onOpenProfiles),
            contentAlignment = Alignment.Center,
        ) {
            ProfileAvatar(profile, 40.dp)
        }
    }
}

/** Provider identity band shown once above that provider's own rows. */
@Composable
private fun LiquidProviderHeader(shelf: HomeShelf, skin: LiquidSkin) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White.copy(alpha = .08f)),
            contentAlignment = Alignment.Center,
        ) {
            if (shelf.providerIcon.isNotBlank()) {
                AsyncImage(
                    model = shelf.providerIcon,
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Text(
                    shelf.providerLabel.take(1).uppercase(),
                    color = skin.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(
                shelf.providerLabel.uppercase(),
                color = skin.text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text("Source", color = skin.muted, fontSize = 9.5.sp, letterSpacing = .8.sp)
        }
        Box(
            Modifier
                .width(28.dp)
                .height(1.dp)
                .background(Color.White.copy(alpha = .18f)),
        )
    }
}

@Composable
private fun LiquidGlassCircle(
    size: Dp,
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = .13f),
                        Color.White.copy(alpha = .04f),
                        Color.Black.copy(alpha = .16f),
                    ),
                ),
                CircleShape,
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = .34f),
                        Color.White.copy(alpha = .07f),
                        Color.White.copy(alpha = .22f),
                    ),
                ),
                CircleShape,
            )
            .pressFeedback(interaction)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = false, radius = size / 2),
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/* ── Category rail ──────────────────────────────────────────────────────── */

@Composable
private fun LiquidCategoryRail(
    skin: LiquidSkin,
    accent: Color,
    selected: HomeCategory,
    onSelect: (HomeCategory) -> Unit,
) {
    val categories = HomeCategory.values()
    BoxWithConstraints(
        Modifier
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .fillMaxWidth()
            .height(48.dp)
            .liquidGlass(
                shape = CircleShape,
                elevation = 10.dp,
                tint = skin.glassTint,
                glow = skin.glow,
                strength = .85f,
            ),
    ) {
        val itemWidth = maxWidth / categories.size
        val selectedIndex = categories.indexOfFirst { it == selected }.coerceAtLeast(0)
        val offset by animateDpAsState(
            targetValue = itemWidth * selectedIndex,
            animationSpec = spring(dampingRatio = .84f, stiffness = 420f),
            label = "Category indicator",
        )
        Box(
            Modifier
                .offset(x = offset)
                .width(itemWidth)
                .fillMaxHeight()
                .padding(4.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = LiquidBurgundyBright.copy(alpha = .85f),
                    spotColor = LiquidPink.copy(alpha = .55f),
                )
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF8B1030), LiquidBurgundyBright, Color(0xFF7C0D28)),
                    ),
                )
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = .38f), LiquidPink.copy(alpha = .22f)),
                    ),
                    CircleShape,
                ),
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = .24f), Color.Transparent, Color.Black.copy(alpha = .18f)),
                        ),
                        CircleShape,
                    ),
            )
        }
        Row(Modifier.fillMaxSize()) {
            categories.forEach { category ->
                val active = category == selected
                val labelColor by animateColorAsState(
                    targetValue = if (active) Color.White else skin.muted,
                    animationSpec = tween(180),
                    label = "Category label",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                            onClick = { onSelect(category) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        category.label,
                        color = labelColor,
                        fontSize = 13.5.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/* ── Layered spring deck ────────────────────────────────────────────────── */

private fun deckSpring() = spring<Float>(
    dampingRatio = .86f,
    stiffness = 320f,
    visibilityThreshold = .004f,
)

@Composable
private fun LiquidDeck(
    cards: List<ProviderContentRef>,
    index: Int,
    onIndexChange: (Int) -> Unit,
    onOpen: (ProviderContentRef) -> Unit,
    cardWidth: Dp,
    cardHeight: Dp,
    layoutStep: Float,
    glow: Color,
    skin: LiquidSkin,
) {
    val scope = rememberCoroutineScope()
    val last = (cards.size - 1).coerceAtLeast(0)
    val page = remember(cards) { Animatable(index.toFloat().coerceIn(0f, last.toFloat())) }
    var dragPx by remember(cards) { mutableFloatStateOf(0f) }
    // A drag must never also count as a tap: the card's own click is ignored for a short
    // window around the gesture so a swipe can't launch a title by accident.
    var tapBlockedUntil by remember(cards) { mutableLongStateOf(0L) }
    val visual = page.value + dragPx / layoutStep

    LaunchedEffect(index, cards.size) {
        val target = index.toFloat().coerceIn(0f, last.toFloat())
        if (abs(page.value - target) > .55f) page.animateTo(target, deckSpring())
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(cardHeight + 34.dp)
            .draggable(
                state = rememberDraggableState { delta ->
                    if (cards.size > 1) {
                        dragPx = (dragPx + delta).coerceIn(-layoutStep * .95f, layoutStep * .95f)
                    }
                },
                orientation = Orientation.Horizontal,
                onDragStarted = {
                    tapBlockedUntil = SystemClock.uptimeMillis() + 260L
                    scope.launch { page.stop() }
                },
                onDragStopped = { velocity ->
                    tapBlockedUntil = SystemClock.uptimeMillis() + 260L
                    if (cards.isNotEmpty()) {
                        scope.launch {
                            val settled = page.value + dragPx / layoutStep
                            dragPx = 0f
                            page.snapTo(settled)
                            val fling = (-velocity / layoutStep) * .16f
                            val target = (settled + fling).roundToInt().coerceIn(0, last)
                            onIndexChange(target)
                            page.animateTo(
                                targetValue = target.toFloat(),
                                animationSpec = deckSpring(),
                                initialVelocity = -velocity / layoutStep,
                            )
                        }
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .width(cardWidth * .94f)
                .height(cardHeight * .86f)
                .graphicsLayer { alpha = .85f }
                .background(
                    Brush.radialGradient(
                        listOf(glow.copy(alpha = .42f), Color.Transparent),
                    ),
                    RoundedCornerShape(44.dp),
                ),
        )
        cards.forEachIndexed { i, card ->
            val rel = i - visual
            val distance = abs(rel)
            if (distance > 2.6f) return@forEachIndexed
            LiquidDeckCard(
                card = card,
                rel = rel,
                foreground = distance < .5f,
                cardWidth = cardWidth,
                cardHeight = cardHeight,
                translationStep = layoutStep * .62f,
                glow = glow,
                text = skin.text,
                onClick = {
                    if (SystemClock.uptimeMillis() >= tapBlockedUntil) {
                        if (distance < .5f) onOpen(card) else onIndexChange(i)
                    }
                },
            )
        }
    }
}

@Composable
private fun LiquidDeckCard(
    card: ProviderContentRef,
    rel: Float,
    foreground: Boolean,
    cardWidth: Dp,
    cardHeight: Dp,
    translationStep: Float,
    glow: Color,
    text: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && foreground) .963f else 1f,
        animationSpec = spring(dampingRatio = .68f, stiffness = 640f),
        label = "Card press",
    )
    val highlight by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(160),
        label = "Card highlight",
    )
    val shape = RoundedCornerShape(28.dp)
    val density = LocalDensity.current.density
    val distance = abs(rel).coerceAtMost(2.6f)

    Box(
        Modifier
            .zIndex(10f - distance)
            .size(cardWidth, cardHeight)
            .graphicsLayer {
                translationX = rel * translationStep
                translationY = distance * 9.dp.toPx()
                scaleX = 1f - distance * .078f
                scaleY = 1f - distance * .078f
                rotationY = (-rel * 11f).coerceIn(-28f, 28f)
                rotationZ = (-rel * 1.1f).coerceIn(-4f, 4f)
                cameraDistance = 18f * density
            }
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = if (foreground) 26.dp else 14.dp,
                shape = shape,
                clip = false,
                ambientColor = glow.copy(alpha = if (foreground) .85f else .55f),
                spotColor = Color.Black.copy(alpha = .92f),
            )
            .clip(shape)
            .background(Color(0xFF120A0E))
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (foreground) .32f else .22f),
                        Color.White.copy(alpha = .05f),
                        Color.White.copy(alpha = .20f),
                    ),
                ),
                shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = card.title,
                onClick = onClick,
            ),
    ) {
        if (card.image.isBlank()) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF2A1018), Color(0xFF120A0E))),
                    ),
            ) {
                Text(
                    card.title,
                    Modifier
                        .align(Alignment.Center)
                        .padding(22.dp),
                    color = text.copy(alpha = .86f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            AsyncImage(
                model = card.image,
                contentDescription = card.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = 1.08f
                        scaleY = 1.08f
                        translationX = -rel * 10.dp.toPx()
                    },
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .drawWithCache {
                    val scrim = Brush.verticalGradient(
                        .0f to Color.Black.copy(alpha = .12f),
                        .52f to Color.Transparent,
                        .82f to Color.Black.copy(alpha = .34f),
                        1f to Color.Black.copy(alpha = .74f),
                    )
                    val sheen = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (foreground) .16f else .08f),
                            Color.Transparent,
                            Color.Transparent,
                            Color.White.copy(alpha = .05f),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width * .92f, size.height * .78f),
                    )
                    val vignette = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = .32f)),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.maxDimension * .82f,
                    )
                    onDrawBehind {
                        drawRect(scrim)
                        drawRect(sheen)
                        drawRect(vignette)
                        if (highlight > 0f) drawRect(Color.White.copy(alpha = .07f * highlight))
                    }
                },
        )
        // Depth veil: cards behind the featured one recede without needing an offscreen
        // alpha layer, which keeps the swipe at full frame rate on low-end hardware.
        if (!foreground) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = (.40f * distance).coerceAtMost(.66f))),
            )
        }
        // Specular edge keeps the glass reading as a physical object in front of the artwork.
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = .05f), Color.Transparent),
                    ),
                ),
        )
    }
}

@Composable
private fun LiquidDeckPlaceholder(
    skin: LiquidSkin,
    loading: Boolean,
    error: String?,
    cardWidth: Dp,
    cardHeight: Dp,
    onRetry: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .padding(top = 6.dp)
                .size(cardWidth, cardHeight)
                .clip(RoundedCornerShape(28.dp))
                .border(1.dp, Color.White.copy(alpha = .16f), RoundedCornerShape(28.dp)),
        ) {
            if (loading) {
                ZyvorShimmer(Modifier.matchParentSize(), radius = 28.dp, color = Color(0xFF1B0F14))
            } else {
                Column(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF2A1018), Color(0xFF120A0E))),
                        )
                        .padding(26.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "Nothing to show yet",
                        color = skin.text,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        error ?: "Your provider didn’t return any titles.",
                        Modifier.padding(top = 8.dp),
                        color = skin.muted,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    LiquidPrimaryButton(label = "Retry", onClick = onRetry)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/* ── Pagination + featured metadata ─────────────────────────────────────── */

@Composable
private fun LiquidPagination(
    count: Int,
    index: Int,
    skin: LiquidSkin,
    onSelect: (Int) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { dot ->
            val active = dot == index
            val width by animateDpAsState(
                targetValue = if (active) 18.dp else 6.dp,
                animationSpec = spring(dampingRatio = .8f, stiffness = 520f),
                label = "Dot width",
            )
            val color by animateColorAsState(
                targetValue = if (active) skin.text else skin.text.copy(alpha = .26f),
                animationSpec = tween(200),
                label = "Dot color",
            )
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .height(6.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(color)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(dot) },
                    ),
            )
        }
    }
}

@Composable
private fun LiquidFeaturedInfo(
    skin: LiquidSkin,
    title: String,
    year: String,
    genres: List<String>,
    rating: String?,
    image: String,
    onWatch: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 22.dp, top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (year.isNotBlank()) {
            Text(
                year.take(9),
                color = skin.muted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 3.sp,
            )
        }
        Text(
            title.ifBlank { "—" },
            Modifier.padding(top = 4.dp),
            color = skin.text,
            fontSize = 29.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = .6.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (genres.isNotEmpty()) {
            Row(
                Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                genres.take(3).forEach { genre ->
                    Box(
                        Modifier
                            .liquidGlass(
                                shape = CircleShape,
                                elevation = 6.dp,
                                tint = skin.glassTint,
                                glow = skin.glow,
                                strength = .75f,
                            )
                            .padding(horizontal = 17.dp, vertical = 8.dp),
                    ) {
                        Text(
                            genre,
                            color = skin.text.copy(alpha = .88f),
                            fontSize = 12.5.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        Row(
            Modifier.padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!rating.isNullOrBlank()) {
                Box(
                    Modifier
                        .height(54.dp)
                        .liquidGlass(
                            shape = CircleShape,
                            elevation = 8.dp,
                            tint = skin.glassTint,
                            glow = skin.glow,
                            strength = .75f,
                        )
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ZyvorIcon("star", size = 17.dp, color = skin.badge)
                        Text(
                            rating,
                            Modifier.padding(start = 8.dp),
                            color = skin.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
            LiquidPrimaryButton(
                label = "Watch Now",
                onClick = onWatch,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        if (image.isNotBlank()) Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun LiquidPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) .962f else 1f,
        animationSpec = spring(dampingRatio = .62f, stiffness = 640f),
        label = "Button press",
    )
    Box(
        modifier
            .height(54.dp)
            .widthIn(min = 196.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 18.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = LiquidBurgundyBright.copy(alpha = .9f),
                spotColor = LiquidPink.copy(alpha = .55f),
            )
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF8A1030), Color(0xFF5C0A1E)),
                ),
            )
            .border(
                1.2.dp,
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFFFF9DBB).copy(alpha = .8f),
                        LiquidPink.copy(alpha = .35f),
                        Color(0xFF9E1436),
                    ),
                ),
                CircleShape,
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = false, radius = 100.dp),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(LiquidPink.copy(alpha = .22f), Color.Transparent, Color.Black.copy(alpha = .26f)),
                    ),
                    CircleShape,
                ),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            ZyvorIcon("play", size = 17.dp, color = Color.White)
            Text(
                label,
                Modifier.padding(start = 11.dp),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/* ── For You shelf ──────────────────────────────────────────────────────── */

@Composable
private fun LiquidSectionHeader(
    title: String,
    skin: LiquidSkin,
    onSeeAll: (() -> Unit)?,
    onGenres: (() -> Unit)?,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 22.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            Modifier.weight(1f),
            color = skin.text,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
        )
        if (onGenres != null) {
            Text(
                "Genres",
                Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onGenres)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                color = skin.muted,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.width(4.dp))
        }
        if (onSeeAll != null) {
            Row(
                Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onSeeAll)
                    .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "See All",
                    color = skin.text.copy(alpha = .92f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                Icon(
                    painterResource(R.drawable.ic_chevron_right),
                    null,
                    Modifier
                        .padding(start = 3.dp)
                        .size(15.dp),
                    tint = skin.text.copy(alpha = .92f),
                )
            }
        }
    }
}

@Composable
private fun LiquidPosterTile(
    post: ProviderContentRef,
    skin: LiquidSkin,
    onOpen: (ProviderContentRef) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) .962f else 1f,
        animationSpec = spring(dampingRatio = .72f, stiffness = 620f),
        label = "Poster press",
    )
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .width(198.dp)
            .aspectRatio(1.48f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 16.dp,
                shape = shape,
                clip = false,
                ambientColor = skin.glow.copy(alpha = .55f),
                spotColor = Color.Black.copy(alpha = .85f),
            )
            .clip(shape)
            .background(Color(0xFF150C10))
            .border(
                .9.dp,
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = .22f), Color.White.copy(alpha = .04f)),
                ),
                shape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = post.title,
                onClick = { onOpen(post) },
            ),
    ) {
        if (post.image.isNotBlank()) {
            AsyncImage(
                model = post.image,
                contentDescription = post.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        .45f to Color.Transparent,
                        .82f to Color.Black.copy(alpha = .42f),
                        1f to Color.Black.copy(alpha = .78f),
                    ),
                ),
        )
        Text(
            post.title,
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/* ── Metadata helpers ───────────────────────────────────────────────────── */

private fun metaText(values: Map<String, Any?>?, key: String): String =
    values?.get(key)?.toString()?.takeUnless { it == "null" }?.trim().orEmpty()

private fun metaGenres(values: Map<String, Any?>?): List<String> =
    values?.genreLabels().orEmpty().filter { it.isNotBlank() }

private fun firstNonBlank(vararg values: String): String =
    values.firstOrNull { it.isNotBlank() && it != "0.0" }.orEmpty()
