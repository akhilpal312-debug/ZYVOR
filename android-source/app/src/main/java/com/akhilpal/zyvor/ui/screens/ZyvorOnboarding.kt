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

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        PageHeader("Notifications", onBack)
        LazyColumn(
            Modifier.fillMaxSize().springEdge(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 28.dp),
        ) {
            item {
                InfoCard("System notifications") {
                    InfoRow(
                        "Permission",
                        if (notificationsAllowed) "Allowed — download and playback alerts can appear" else "Not allowed — alerts stay inside the app",
                    )
                    ActionRow("Open notification settings", "Manage ZYVOR alerts in Android") {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
            item {
                InfoCard("Downloads") {
                    if (records.isEmpty()) {
                        InfoRow("No downloads yet", "Save a title from its download sheet to see progress here.")
                    } else {
                        records.take(6).forEach { record ->
                            InfoRow(record.title, record.statusText)
                        }
                        ActionRow("Open download manager", "${records.size} item(s) in the queue") { onOpenDownloads() }
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
            item {
                InfoCard("Provider alerts") {
                    if (failures.isEmpty()) {
                        InfoRow("No provider failures recorded", "Run a health check in Provider Diagnostics to verify sources.")
                    } else {
                        failures.entries.take(6).forEach { (key, value) ->
                            InfoRow(key, value.error.ifBlank { value.message })
                        }
                    }
                }
            }
        }
    }
}
