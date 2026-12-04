package com.akhilpal.zyvor.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.akhilpal.zyvor.NativeDownloadRepository
import kotlinx.coroutines.launch
import com.akhilpal.zyvor.ProviderHealthStore
import com.akhilpal.zyvor.R
import com.akhilpal.zyvor.statusText

private data class OnboardingPage(val title: String, val body: String, val icon: String)

private val onboardingPages = listOf(
    OnboardingPage(
        "Welcome to ZYVOR",
        "A cinematic home for everything you watch. Midnight-black surfaces, platinum accents and nothing between you and the film.",
        "play",
    ),
    OnboardingPage(
        "Bring your own sources",
        "ZYVOR ships no media. Add the providers you trust in Provider Manager, then search across every enabled source at once.",
        "globe",
    ),
    OnboardingPage(
        "Built for how you watch",
        "Resume anywhere with Continue Watching, keep titles for later, download for offline, and tune subtitles and playback to taste.",
        "download",
    ),
)

@Composable
internal fun OnboardingScreen(onFinished: () -> Unit, onOpenProviders: () -> Unit) {
    val pager = rememberPagerState { onboardingPages.size }
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0B0D), Color(0xFF07080A), Color.Black),
                ),
            ),
    ) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                ZyvorWordmark(markSize = 24.dp, fontSize = 14, tracking = 4.8f)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onFinished) { Text("Skip", color = ZyvorMuted) }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { index ->
                val page = onboardingPages[index]
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(ZyvorSurface)
                            .border(.8.dp, ZyvorEdge, RoundedCornerShape(28.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        ZyvorIcon(page.icon, size = 42.dp, color = ZyvorPlatinum)
                    }
                    Spacer(Modifier.height(28.dp))
                    Text(page.title, color = ZyvorOnSurface, fontSize = 26.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        page.body,
                        color = ZyvorMuted,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 30.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(onboardingPages.size) { index ->
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (pager.currentPage == index) 18.dp else 6.dp, 6.dp)
                            .clip(CircleShape)
                            .background(if (pager.currentPage == index) ZyvorOnSurface else ZyvorOnSurface.copy(alpha = .25f)),
                    )
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 22.dp)) {
                Button(
                    onClick = {
                        if (pager.currentPage < onboardingPages.lastIndex) {
                            scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                        } else {
                            onOpenProviders()
                            onFinished()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ZyvorOnSurface, contentColor = Color(0xFF0A0B0D)),
                ) {
                    Text(
                        if (pager.currentPage == onboardingPages.lastIndex) "Add a source" else "Continue",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (pager.currentPage == onboardingPages.lastIndex) {
                    TextButton(onClick = onFinished, modifier = Modifier.fillMaxWidth()) {
                        Text("Explore first", color = ZyvorMuted)
                    }
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Notifications                                                       */
/* ------------------------------------------------------------------ */

@Composable
internal fun NotificationsScreen(onBack: () -> Unit, onOpenDownloads: () -> Unit) {
    val context = LocalContext.current
    val downloads = remember(context) { NativeDownloadRepository(context) }
    val records by remember(downloads) { downloads.observe() }.collectAsState(initial = remember(downloads) { downloads.list() })
    val health = remember(context) { ProviderHealthStore(context) }
    val failures = remember(health) { health.all().filterValues { !it.ok } }
    val notificationsAllowed = remember {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
    fun openSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }
    }

    Column(Modifier.fillMaxSize().premiumBackdrop().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(42.dp).clip(CircleShape)
                    .background(PremiumGlass).border(.7.dp, PremiumHairline, CircleShape),
            ) { Icon(painterResource(R.drawable.provider_back), "Back", Modifier.size(18.dp), tint = ZyvorOnSurface) }
            Text(
                "Notifications",
                Modifier.weight(1f).padding(start = 10.dp),
                color = ZyvorOnSurface, fontSize = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp,
            )
            IconButton(
                onClick = ::openSettings,
                modifier = Modifier.size(42.dp).clip(CircleShape)
                    .background(PremiumGlass).border(.7.dp, PremiumHairline, CircleShape),
            ) { Icon(painterResource(R.drawable.provider_close), "Clear alerts", Modifier.size(17.dp), tint = ZyvorOnSurface) }
        }
        LazyColumn(
            Modifier.fillMaxSize().springEdge(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { ZyvorGroupLabel("System notifications") }
            item {
                NotificationCard(
                    iconName = "bell",
                    title = "Permission",
                    meta = if (notificationsAllowed) "Allowed" else "Action needed",
                    subtitle = if (notificationsAllowed)
                        "Download and playback alerts can appear outside ZYVOR."
                    else "Allow notifications to see download and playback alerts.",
                    tone = if (notificationsAllowed) PremiumTone.Positive else PremiumTone.Warning,
                    onClick = ::openSettings,
                )
            }
            item {
                NotificationCard(
                    iconName = "info",
                    title = "Open notification settings",
                    meta = "Android settings",
                    subtitle = "Manage ZYVOR alerts in Android settings.",
                    onClick = ::openSettings,
                )
            }
            item { ZyvorGroupLabel("Downloads") }
            if (records.isEmpty()) {
                item {
                    NotificationCard(
                        iconName = "download",
                        title = "No downloads yet",
                        subtitle = "Save a title from its download sheet to see progress here.",
                        onClick = onOpenDownloads,
                    )
                }
            } else {
                items(records.take(8), key = { "dl:${it.id}" }) { record ->
                    NotificationCard(
                        iconName = "download",
                        title = record.displayTitle,
                        meta = "Download",
                        subtitle = record.statusText,
                        onClick = onOpenDownloads,
                    )
                }
            }
            item { ZyvorGroupLabel("Provider alerts") }
            if (failures.isEmpty()) {
                item {
                    NotificationCard(
                        iconName = "badge",
                        title = "No provider failures recorded",
                        subtitle = "Run a health check in Provider Diagnostics to verify sources.",
                        tone = PremiumTone.Positive,
                        onClick = onBack,
                    )
                }
            } else {
                items(failures.entries.take(8).toList(), key = { "health:${it.key}" }) { (key, value) ->
                    NotificationCard(
                        iconName = "warning",
                        title = key.substringAfter(':').ifBlank { key },
                        meta = "Provider",
                        subtitle = value.error.ifBlank { value.message },
                        tone = PremiumTone.Warning,
                        onClick = onBack,
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    title: String,
    subtitle: String,
    iconName: String,
    meta: String = "",
    tone: PremiumTone = PremiumTone.Neutral,
    onClick: () -> Unit,
) {
    val accent = when (tone) {
        PremiumTone.Positive -> Color(0xFFB9E7C8)
        PremiumTone.Warning -> Color(0xFFEFD79C)
        PremiumTone.Negative -> Color(0xFFEFBDBD)
        PremiumTone.Neutral -> ZyvorOnSurface
    }
    Row(
        Modifier.fillMaxWidth().clip(PremiumTileShape)
            .background(PremiumGlass.copy(alpha = if (isZyvorLightMode) 1f else .9f))
            .border(.7.dp, PremiumHairline, PremiumTileShape)
            .pressAction(onClick = onClick)
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(PremiumGlassRaised),
            contentAlignment = Alignment.Center,
        ) {
            if (iconName == "bell") Icon(painterResource(R.drawable.ic_settings_notifications), null, Modifier.size(18.dp), tint = accent)
            else if (iconName == "download") Icon(painterResource(R.drawable.ic_download), null, Modifier.size(18.dp), tint = accent)
            else if (iconName == "warning") ZyvorIcon("warning", size = 18.dp, color = accent)
            else ZyvorIcon(iconName, size = 18.dp, color = accent)
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), color = ZyvorOnSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (meta.isNotBlank()) Text(meta, color = ZyvorMuted, fontSize = 10.5.sp, maxLines = 1)
            }
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = ZyvorMuted, fontSize = 11.5.sp, lineHeight = 16.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        ZyvorIcon("chevron_left", size = 14.dp, color = ZyvorMuted, modifier = Modifier.padding(start = 6.dp))
    }
}
