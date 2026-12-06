package com.akhilpal.zyvor.ui.screens

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.akhilpal.zyvor.ProviderExtension
import com.akhilpal.zyvor.R

/**
 * Shared bottom-bar visibility. Screens push it down while their list scrolls away and pull it
 * straight back the moment the user scrolls up, the way streaming apps get out of the way.
 */
internal object ZyvorNavBar {
    var hidden by mutableStateOf(false)
}

/** Watches one list and drives [ZyvorNavBar] from its scroll direction. */
@Composable
internal fun NavBarAutoHide(listState: LazyListState) {
    val scroll = listState
    androidx.compose.runtime.LaunchedEffect(scroll) {
        var previous = scroll.firstVisibleItemIndex * 100_000 + scroll.firstVisibleItemScrollOffset
        snapshotFlow { scroll.firstVisibleItemIndex * 100_000 + scroll.firstVisibleItemScrollOffset }
            .collect { position ->
                when {
                    position > previous + 60 -> ZyvorNavBar.hidden = true
                    position < previous - 2 -> ZyvorNavBar.hidden = false
                }
                previous = position
            }
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { ZyvorNavBar.hidden = false }
    }
}

@Composable
internal fun ZyvorNavigationBar(
    selected: String,
    labels: Boolean,
    hideDownloads: Boolean,
    dynamicHomeScreen: Boolean = true,
    backdrop: GraphicsLayer? = null,
    origin: Offset = Offset.Zero,
    palette: SynopsisPalette? = null,
    onSelect: (String) -> Unit,
) {
    if (dynamicHomeScreen) {
        FloatingPillNavigationBar(
            selected = selected,
            labels = labels,
            hideDownloads = hideDownloads,
            backdrop = backdrop,
            origin = origin,
            palette = palette,
            onSelect = onSelect,
        )
    } else {
        ClassicNavigationBar(
            selected = selected,
            labels = labels,
            hideDownloads = hideDownloads,
            onSelect = onSelect,
        )
    }
}

@Composable
private fun FloatingPillNavigationBar(
    selected: String,
    labels: Boolean,
    hideDownloads: Boolean,
    backdrop: GraphicsLayer? = null,
    origin: Offset = Offset.Zero,
    palette: SynopsisPalette? = null,
    onSelect: (String) -> Unit,
) {
    val lightMode = isZyvorLightMode
    val wash = palette?.wash ?: if (lightMode) Color(0xFFFFFFFF) else Color(0xFF140A0E)
    val navTint = ZyvorOnSurface
    val pillBg = remember(wash, backdrop, lightMode) {
        wash.copy(alpha = if (backdrop != null) (if (lightMode) 0.80f else 0.46f) else (if (lightMode) 0.94f else 0.90f))
    }
    val destinations = remember(hideDownloads) {
        listOf("Home", "Anime", "Search", "Downloads", "More")
            .filterNot { hideDownloads && it == "Downloads" }
    }
    val activeIndex = destinations.indexOf(selected).coerceAtLeast(0)
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Dragging the pill sideways walks the tabs, and the stretch it shows is the liquid feel.
    var swipePx by remember { mutableFloatStateOf(0f) }
    var swipeLimitPx by remember { mutableFloatStateOf(1f) }
    val stepWidth = if (destinations.isEmpty()) 1f else swipeLimitPx / destinations.size

    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 430.dp)
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 22.dp,
                    shape = CircleShape,
                    ambientColor = Color(0xFF7A1030).copy(alpha = 0.60f),
                    spotColor = Color.Black.copy(alpha = 0.90f),
                )
                .clip(CircleShape)
                .draggable(
                    state = rememberDraggableState { delta ->
                        swipePx = (swipePx + delta).coerceIn(-stepWidth, stepWidth)
                    },
                    orientation = Orientation.Horizontal,
                    onDragStarted = { swipePx = 0f },
                    onDragStopped = { velocity ->
                        val farEnough = with(density) { 38.dp.toPx() }
                        val step = when {
                            velocity < -650f || swipePx < -farEnough -> 1
                            velocity > 650f || swipePx > farEnough -> -1
                            else -> 0
                        }
                        swipePx = 0f
                        val next = (activeIndex + step).coerceIn(0, destinations.lastIndex)
                        if (step != 0 && next != activeIndex) onSelect(destinations[next])
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Real-time backdrop blur + refraction lens sample if available
            if (backdrop != null) {
                BackdropSample(backdrop, origin, Modifier.matchParentSize(), lens = true)
            }

            Box(
                Modifier
                    .matchParentSize()
                    .background(pillBg)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (lightMode) 0.10f else 0.15f),
                                Color(0xFF2A0E16).copy(alpha = if (lightMode) 0.04f else 0.30f),
                                Color.Black.copy(alpha = 0.32f),
                            )
                        )
                    )
            )

            Box(
                Modifier
                    .matchParentSize()
                    .border(
                        0.9.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.30f),
                                Color.White.copy(alpha = 0.05f),
                                Color(0xFFE2336B).copy(alpha = 0.24f),
                            )
                        ),
                        CircleShape,
                    )
            )

            BoxWithConstraints(Modifier.matchParentSize().padding(horizontal = 7.dp)) {
                val itemWidth = maxWidth / destinations.size
                swipeLimitPx = with(density) { itemWidth.toPx() }
                val indicatorOffset by animateDpAsState(
                    targetValue = itemWidth * activeIndex,
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 460f),
                    label = "Nav indicator",
                )

                // Burgundy selection capsule that slides between destinations.
                Box(
                    Modifier
                        .offset(x = indicatorOffset)
                        .width(itemWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            // The capsule stretches towards the finger while swiping, then settles.
                            val stretch = (swipePx / stepWidth.coerceAtLeast(1f)).coerceIn(-1f, 1f)
                            scaleX = 1f + kotlin.math.abs(stretch) * .12f
                            scaleY = 1f - kotlin.math.abs(stretch) * .08f
                            translationX = swipePx * .18f
                        }
                        .padding(horizontal = 4.dp, vertical = 7.dp)
                        .shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(26.dp),
                            clip = false,
                            ambientColor = Color(0xFFC4144B).copy(alpha = 0.85f),
                            spotColor = Color(0xFFFF5C8A).copy(alpha = 0.50f),
                        )
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF8B1030), Color(0xFF5C0A1E)),
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.32f),
                                    Color(0xFFFF5C8A).copy(alpha = 0.25f),
                                )
                            ),
                            RoundedCornerShape(26.dp),
                        ),
                ) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.18f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.22f),
                                    )
                                ),
                                RoundedCornerShape(26.dp),
                            )
                    )
                }

                Row(
                    Modifier
                        .fillMaxSize()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    destinations.forEach { destination ->
                        val active = selected == destination
                        val interactionSource = remember(destination) { MutableInteractionSource() }
                        val tint by animateColorAsState(
                            targetValue = if (active) Color.White else navTint.copy(alpha = 0.62f),
                            animationSpec = tween(180),
                            label = "Nav tint",
                        )
                        val glyphScale by animateFloatAsState(
                            targetValue = if (active) 1f else 0.94f,
                            animationSpec = spring(dampingRatio = 0.70f, stiffness = 500f),
                            label = "Nav icon",
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .pressFeedback(interactionSource)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(bounded = true, radius = 30.dp),
                                    role = Role.Tab,
                                    onClick = { onSelect(destination) },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Box(Modifier.graphicsLayer { scaleX = glyphScale; scaleY = glyphScale }) {
                                    ZyvorIcon(
                                        name = navGlyph(destination),
                                        size = 22.dp,
                                        color = tint,
                                    )
                                }
                                if (labels) {
                                    Text(
                                        text = destination,
                                        modifier = Modifier.padding(top = 3.dp),
                                        color = tint,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun navGlyph(destination: String): String = when (destination) {
    "Home" -> "home"
    "Anime" -> "anime"
    "Search" -> "search"
    "Downloads" -> "download"
    else -> "menu"
}

@Composable
private fun ClassicNavigationBar(
    selected: String,
    labels: Boolean,
    hideDownloads: Boolean,
    onSelect: (String) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface, contentColor = ZyvorOnSurface) {
        Row(
            Modifier.fillMaxWidth().selectableGroup().navigationBarsPadding().height(if (labels) 66.dp else 54.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("Home", "Anime", "Search", "Downloads", "More").filterNot { hideDownloads && it == "Downloads" }.forEach { destination ->
                val active = selected == destination
                val glyph = when (destination) {
                    "Home" -> "home"
                    "Anime" -> "anime"
                    "Search" -> "search"
                    "Downloads" -> "download"
                    else -> "menu"
                }
                val interactionSource = remember(destination) { MutableInteractionSource() }
                Column(
                    Modifier.weight(1f).fillMaxHeight().semantics { if (!labels) contentDescription = destination }
                        .pressFeedback(interactionSource)
                        .selectable(selected = active, interactionSource = interactionSource, indication = null,
                            role = Role.Tab) { onSelect(destination) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.size(52.dp, 30.dp).background(if (active) ZyvorRaised else Color.Transparent,
                        CircleShape), contentAlignment = Alignment.Center) {
                        ZyvorIcon(glyph, size = 22.dp, color = if (active) ZyvorOnSurface else ZyvorMuted)
                    }
                    if (labels) {
                        Text(
                            destination,
                            Modifier.padding(top = 3.dp),
                            color = if (active) ZyvorOnSurface else ZyvorMuted,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProviderDrawerPanel(
    visible: Boolean,
    providers: List<ProviderExtension>,
    selectedProvider: String,
    dynamicHomeScreen: Boolean = true,
    amoled: Boolean = false,
    lightMode: Boolean = isZyvorLightMode,
    backdrop: GraphicsLayer? = null,
    origin: Offset = Offset.Zero,
    palette: SynopsisPalette? = null,
    onClose: () -> Unit,
    onSelectProvider: (ProviderExtension) -> Unit,
    allSelected: Boolean = false,
    onSelectAll: () -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onOpenCast: () -> Unit = {},
    onSelectDownloads: () -> Unit,
    onSelectSettings: () -> Unit,
    onManageProviders: () -> Unit,
) {
    val wash = palette?.wash ?: if (lightMode) Color(0xFFFFFFFF) else Color(0xFF141416)
    val accent = palette?.accent ?: ZyvorOnSurface
    val sheetShape = RoundedCornerShape(topEnd = 22.dp, bottomEnd = 22.dp)
    val sheetBg = when {
        dynamicHomeScreen -> wash.copy(alpha = if (backdrop != null) (if (lightMode) 0.84f else 0.56f) else (if (lightMode) 0.96f else 0.88f))
        lightMode -> Color(0xFFFFFFFF)
        amoled -> Color.Black
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(durationMillis = 280, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(durationMillis = 230, easing = FastOutSlowInEasing)),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x88000000))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        ) {
            Box(
                modifier = Modifier
                    .animateEnterExit(
                        enter = slideInHorizontally(
                            animationSpec = tween(durationMillis = 340, easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)),
                            initialOffsetX = { -it },
                        ),
                        exit = slideOutHorizontally(
                            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                            targetOffsetX = { -it },
                        ),
                    )
                    .width(310.dp)
                    .fillMaxHeight()
                    .shadow(
                        elevation = 24.dp,
                        shape = sheetShape,
                        ambientColor = if (dynamicHomeScreen) wash.copy(alpha = 0.70f) else Color.Black.copy(alpha = 0.85f),
                        spotColor = Color.Black.copy(alpha = 0.90f),
                    )
                    .clip(sheetShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                if (dynamicHomeScreen && backdrop != null) {
                    BackdropSample(backdrop, origin, Modifier.matchParentSize(), lens = false)
                }
                Box(
                    Modifier
                        .matchParentSize()
                        .background(sheetBg)
                        .then(
                            if (dynamicHomeScreen) {
                                Modifier.background(
                                    Brush.verticalGradient(
                                        listOf(
                                            accent.copy(alpha = if (lightMode) 0.08f else 0.16f),
                                            wash.copy(alpha = 0.08f),
                                            if (lightMode) Color.Black.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.34f),
                                        )
                                    )
                                )
                            } else Modifier
                        )
                        .border(
                            width = 0.6.dp,
                            brush = if (dynamicHomeScreen) {
                                Brush.verticalGradient(
                                    listOf(
                                        accent.copy(alpha = 0.42f),
                                        wash.copy(alpha = 0.18f),
                                        accent.copy(alpha = 0.28f),
                                    )
                                )
                            } else {
                                SolidColor(if (amoled) Color.White.copy(alpha = 0.12f) else ZyvorEdge)
                            },
                            shape = sheetShape,
                        )
                )

                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    Column(Modifier.padding(start = 22.dp, end = 16.dp, top = 20.dp, bottom = 14.dp)) {
                        ZyvorWordmark(
                            modifier = Modifier.padding(bottom = 12.dp),
                            markSize = 26.dp,
                            fontSize = 15,
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Choose source",
                                modifier = Modifier.weight(1f),
                                color = ZyvorOnSurface,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(ZyvorRaised)
                                    .border(0.5.dp, ZyvorEdge, CircleShape)
                                    .pressAction(onClick = onToggleTheme),
                                contentAlignment = Alignment.Center,
                            ) {
                                ZyvorIcon(
                                    name = if (lightMode) "moon" else "sun",
                                    size = 19.dp,
                                    color = ZyvorOnSurface,
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = ZyvorEdge)
                    androidx.compose.foundation.lazy.LazyColumn(
                        Modifier.springEdge().weight(1f).padding(horizontal = 8.dp),
                    ) {
                        item(key = "all-sources") {
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                    .clip(ZyvorCardShape)
                                    .then(
                                        if (allSelected) {
                                            if (dynamicHomeScreen) {
                                                Modifier
                                                    .background(
                                                        Brush.horizontalGradient(
                                                            listOf(
                                                                accent.copy(alpha = 0.22f),
                                                                wash.copy(alpha = 0.15f),
                                                                accent.copy(alpha = 0.22f),
                                                            )
                                                        )
                                                    )
                                                    .border(0.5.dp, accent.copy(alpha = 0.35f), ZyvorCardShape)
                                            } else {
                                                Modifier.background(ZyvorOnSurface.copy(alpha = if (amoled) .10f else .08f))
                                            }
                                        } else Modifier
                                    )
                                    .pressAction(onClick = onSelectAll)
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.zyvor_icon),
                                    contentDescription = null,
                                    modifier = Modifier.size(25.dp).clip(RoundedCornerShape(6.dp)),
                                )
                                Text(
                                    "All sources",
                                    Modifier.weight(1f).padding(start = 12.dp),
                                    color = ZyvorOnSurface,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (allSelected) ZyvorIcon("check", size = 18.dp, color = ZyvorOnSurface)
                            }
                        }
                        items(providers.size, key = { providers[it].value }) { index ->
                            val provider = providers[index]
                            val chosen = provider.value == selectedProvider
                            val chosenModifier = if (chosen) {
                                if (dynamicHomeScreen) {
                                    Modifier
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    accent.copy(alpha = 0.22f),
                                                    wash.copy(alpha = 0.15f),
                                                    accent.copy(alpha = 0.22f),
                                                )
                                            )
                                        )
                                        .border(0.5.dp, accent.copy(alpha = 0.35f), ZyvorCardShape)
                                } else {
                                    Modifier.background(ZyvorOnSurface.copy(alpha = if (amoled) .10f else .08f))
                                }
                            } else Modifier

                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 3.dp)
                                    .clip(ZyvorCardShape)
                                    .then(chosenModifier)
                                    .pressAction { onSelectProvider(provider) }
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (provider.value.equals("zyvor", true) || provider.value.equals("airflix", true)) {
                                    Image(
                                        painter = painterResource(R.drawable.zyvor_icon),
                                        contentDescription = null,
                                        modifier = Modifier.size(25.dp).clip(RoundedCornerShape(6.dp)),
                                    )
                                } else if (provider.icon.isNotBlank()) {
                                    AsyncImage(provider.icon, provider.displayName, Modifier.size(25.dp).clip(RoundedCornerShape(6.dp)))
                                } else {
                                    ZyvorIcon("play", Modifier.size(24.dp), size = 21.dp, color = if (chosen) ZyvorOnSurface else ZyvorMuted)
                                }
                                Text(
                                    provider.displayName,
                                    Modifier.weight(1f).padding(start = 12.dp),
                                    color = if (chosen) ZyvorOnSurface else ZyvorOnSurface.copy(alpha = 0.82f),
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (chosen) ZyvorIcon("check", size = 18.dp, color = ZyvorOnSurface)
                            }
                        }
                        if (providers.isEmpty()) {
                            item {
                                Text(
                                    "No providers installed",
                                    Modifier.padding(20.dp),
                                    color = ZyvorMuted,
                                )
                            }
                        }
                        item(key = "add-new-source") {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(ZyvorCardShape)
                                    .border(0.6.dp, ZyvorEdge, ZyvorCardShape)
                                    .pressAction(onClick = onManageProviders)
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(25.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ZyvorRaised),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.provider_add),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = ZyvorOnSurface,
                                    )
                                }
                                Text(
                                    "+ Add new source",
                                    Modifier.weight(1f).padding(start = 12.dp),
                                    color = ZyvorOnSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = ZyvorEdge)
                    DrawerAction(
                        title = if (lightMode) "Switch to Dark Mode" else "Switch to Light Mode",
                        icon = if (lightMode) "moon" else "sun",
                        onClick = onToggleTheme,
                    )
                    DrawerAction("Cast to Device", "cast", onOpenCast)
                    DrawerAction("Downloads", "download", onSelectDownloads)
                    DrawerAction("Provider Manager", "play", onManageProviders)
                    DrawerAction("Settings", "settings", onSelectSettings)
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun DrawerAction(title: String, icon: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(ZyvorCardShape).pressAction(onClick = onClick).padding(horizontal = 21.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ZyvorIcon(icon, size = 22.dp, color = ZyvorMuted)
        Text(title, Modifier.padding(start = 17.dp), color = ZyvorOnSurface, fontSize = 16.sp)
    }
}

@Composable
internal fun HomeGlassAction(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    active: Boolean = false,
) {
    val source = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (active) Color(0xFF0A84FF).copy(alpha = 0.45f)
                else Color.Black.copy(alpha = 0.35f),
                CircleShape,
            )
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.06f),
                        Color.Black.copy(alpha = 0.18f),
                    )
                ),
                CircleShape,
            )
            .border(
                0.5.dp,
                Brush.linearGradient(
                    listOf(
                        if (active) Color(0xFF70B8FF) else Color.White.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.12f),
                        if (active) Color(0xFF409CFF) else Color.White.copy(alpha = 0.32f),
                    )
                ),
                CircleShape,
            )
            .pressFeedback(source)
            .clickable(
                interactionSource = source,
                indication = ripple(bounded = false, radius = size / 2),
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = label,
            modifier = Modifier.size(iconSize),
            tint = if (active) Color(0xFF82C4FF) else Color.White,
        )
    }
}

@Composable
internal fun HomeActions(
    openMenu: () -> Unit,
    openSearch: () -> Unit,
    openCast: (() -> Unit)? = null,
    isCasting: Boolean = false,
    openNotifications: (() -> Unit)? = null,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        HomeGlassAction(
            icon = R.drawable.menu_lines,
            label = "Open menu",
            onClick = openMenu,
            modifier = Modifier.align(Alignment.CenterStart),
            size = 44.dp,
            iconSize = 22.dp,
        )
        ZyvorWordmark(
            modifier = Modifier.align(Alignment.Center),
            markSize = 24.dp,
            fontSize = 14,
            tracking = 4.6f,
        )
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (openCast != null) {
                HomeGlassAction(
                    icon = R.drawable.ic_cast,
                    label = if (isCasting) "Cast Controller (Connected)" else "Cast to device",
                    onClick = openCast,
                    size = 44.dp,
                    iconSize = 20.dp,
                    active = isCasting,
                )
            }
            HomeGlassAction(R.drawable.provider_search, "Search titles", openSearch, size = 44.dp, iconSize = 22.dp)
            if (openNotifications != null) {
                HomeGlassAction(
                    icon = R.drawable.ic_settings_notifications,
                    label = "Notifications",
                    onClick = openNotifications,
                    size = 44.dp,
                    iconSize = 20.dp,
                )
            }
        }
    }
}

@Composable
internal fun ProviderHero(
    image: String,
    title: String,
    genres: List<String>,
    logo: String?,
    imdbId: String?,
    palette: SynopsisPalette? = null,
    dynamicBg: Boolean = false,
    onSelect: () -> Unit,
) {
    var loadingArtwork by remember(image) { mutableStateOf(image.isNotBlank()) }
    val heroBg = if (dynamicBg && palette != null) palette.wash else ZyvorSurface
    val heroShape = if (dynamicBg) RectangleShape else HomeHeroShape
    Box(Modifier.fillMaxWidth().height(HomeHeroHeight).clip(heroShape).background(heroBg)) {
        if (loadingArtwork) HomeArtworkSkeleton(Modifier.matchParentSize())
        AsyncImage(
            model = image,
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
            onSuccess = { loadingArtwork = false },
            onError = { loadingArtwork = false },
        )
        if (dynamicBg && palette != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && image.isNotBlank()) {
            Box(
                Modifier.matchParentSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
                    val mask = Brush.verticalGradient(.55f to Color.Transparent, .85f to Color.Black)
                    onDrawWithContent {
                        drawContent()
                        drawRect(mask, blendMode = BlendMode.DstIn)
                    }
                },
            ) {
                AsyncImage(
                    model = image,
                    contentDescription = null,
                    modifier = Modifier.matchParentSize().blur(48.dp, BlurredEdgeTreatment.Rectangle),
                    contentScale = ContentScale.Crop,
                )
            }
        }
        val scrim = if (dynamicBg && palette != null) {
            Brush.verticalGradient(
                .0f to Color.Black.copy(alpha = .22f),
                .28f to Color.Black.copy(alpha = .08f),
                .45f to Color.Transparent,
                .65f to palette.wash.copy(.30f),
                .82f to palette.wash.copy(.72f),
                .94f to palette.wash.copy(.95f),
                1f to palette.wash,
            )
        } else {
            HomeHeroScrim
        }
        Box(Modifier.matchParentSize().background(scrim))
        Column(
            Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SynopsisTitle(title, logo, imdbId, centered = true)
            if (genres.isNotEmpty()) Text(
                genres.take(3).joinToString("  ·  "),
                Modifier.padding(top = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val btnContainer = if (dynamicBg && palette != null) palette.accent else MaterialTheme.colorScheme.primary
            val isLight = btnContainer.luminance() > 0.5f
            val btnContent = if (isLight) Color.Black else Color.White
            Button(
                onClick = onSelect,
                modifier = Modifier.padding(top = 14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = btnContainer,
                    contentColor = btnContent,
                ),
            ) {
                Icon(painterResource(R.drawable.flow_play), null, Modifier.size(16.dp), tint = btnContent)
                Spacer(Modifier.width(8.dp))
                Text("Watch now", color = btnContent)
            }
        }
    }
}

internal val HomeHeroShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
internal val HomeHeroHeight = 410.dp
internal val HomeHeroScrim = Brush.verticalGradient(
    0f to Color.Black.copy(.2f), .28f to Color.Black.copy(.08f),
    .7f to Color.Black.copy(.72f), 1f to ZyvorBlack,
)
