package com.akhilpal.zyvor.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhilpal.zyvor.NativeProviderManager
import com.akhilpal.zyvor.ProviderExtension
import com.akhilpal.zyvor.ProviderInstallProgress
import com.akhilpal.zyvor.ProviderInstallStatus
import com.akhilpal.zyvor.ProviderInstaller
import com.akhilpal.zyvor.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * First-launch provider setup. It appears only while ZYVOR has no provider
 * installed beyond the bundled one, and can always be skipped so a failed
 * download never blocks the app.
 */
@Composable
internal fun ProviderSetupScreen(
    manager: NativeProviderManager,
    onFinished: () -> Unit,
    onSkip: () -> Unit,
    onOpenManager: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val installer = remember(manager) { ProviderInstaller(manager) }
    var catalog by remember { mutableStateOf(emptyList<ProviderExtension>()) }
    var progress by remember { mutableStateOf(emptyList<ProviderInstallProgress>()) }
    var installedCount by remember { mutableIntStateOf(manager.repository.installedProviders().size) }
    var loading by remember { mutableStateOf(true) }
    var installing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(attempt) {
        loading = true
        error = null
        if (attempt > 0) progress = emptyList()
        val discovery = installer.discover(force = attempt > 0)
        catalog = discovery.providers
        installedCount = discovery.installed.size
        error = discovery.error
        loading = false
    }

    val rows = catalog
    val succeeded = progress.count { it.status == ProviderInstallStatus.Installed || it.status == ProviderInstallStatus.Updated }
    val failed = progress.count { it.status == ProviderInstallStatus.Failed }
    val unsupported = progress.count { it.status == ProviderInstallStatus.Unsupported }
    val installingNow = progress.count { it.status == ProviderInstallStatus.Installing }

    fun installAll() {
        if (installing || rows.isEmpty()) return
        installing = true
        scope.launch {
            try {
                val result = installer.installAll(rows) { progress = it }
                progress = result
                installedCount = manager.repository.installedProviders().size
            } catch (cancelled: CancellationException) {
                throw cancelled
            } finally {
                installing = false
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0A0B0D), Color(0xFF07080A), Color.Black)))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                ZyvorWordmark(markSize = 26.dp, fontSize = 15, tracking = 5f)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onOpenManager, enabled = !installing) {
                    Text("Manage", color = ZyvorMuted, fontSize = 13.sp)
                }
            }
            Text(
                "WELCOME TO ZYVOR",
                Modifier.padding(start = 24.dp, end = 24.dp, top = 6.dp),
                color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp,
            )
            Text(
                "Set up your streaming providers to explore available content in one place.",
                Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
                color = ZyvorMuted, fontSize = 13.5.sp, lineHeight = 19.sp,
            )
            ProviderSetupSummary(
                discovered = rows.size,
                installed = installedCount,
                installing = installingNow,
                succeeded = succeeded,
                failed = failed,
                unsupported = unsupported,
                loading = loading,
                error = error,
            )
            if (error != null && rows.isEmpty()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(error.orEmpty(), Modifier.weight(1f), color = Color(0xFFEFBDBD), fontSize = 12.5.sp, lineHeight = 18.sp)
                    TextButton(onClick = { attempt++ }) { Text("Retry", color = Color.White) }
                }
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text(
                        "ABOUT THESE PROVIDERS",
                        Modifier.padding(start = 4.dp, top = 6.dp, bottom = 4.dp),
                        color = ZyvorMuted, fontSize = 10.5.sp, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
                item {
                    PremiumCard {
                        Text(
                            "Each provider is a JavaScript module set served over HTTPS from the source below. ZYVOR checks the source, provider ID and module set, keeps every provider sandboxed, and never side-loads APKs, asks Android to install packages, or runs downloaded code outside that sandbox.",
                            color = ZyvorMuted, fontSize = 11.5.sp, lineHeight = 17.sp,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Source · ${manager.repository.defaultSource().author}",
                            color = ZyvorOnSurface, fontSize = 11.5.sp, fontWeight = FontWeight.Medium,
                        )
                        Text(
                            "Permissions · network access only (no storage or installer permission)",
                            color = ZyvorMuted, fontSize = 11.sp,
                        )
                    }
                }
                item {
                    Text(
                        "AVAILABLE PROVIDERS",
                        Modifier.padding(start = 4.dp, top = 12.dp, bottom = 2.dp),
                        color = ZyvorMuted, fontSize = 10.5.sp, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
                if (loading && rows.isEmpty()) {
                    items(4) { ProviderSetupSkeleton() }
                }
                items(rows, key = { "${it.source.author}:${it.value}" }) { provider ->
                    val state = progress.firstOrNull { it.provider.value == provider.value && it.provider.source.author == provider.source.author }
                    ProviderSetupRow(provider, state, manager.repository.installedProviders().any {
                        it.value == provider.value && it.source.author == provider.source.author
                    })
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 16.dp)) {
                PremiumPrimaryPill(
                    label = when {
                        installing -> "Installing ${installingNow.coerceAtLeast(1)}…"
                        succeeded > 0 && failed == 0 -> "CONTINUE TO ZYVOR"
                        else -> "INSTALL ALL PROVIDERS"
                    },
                    modifier = Modifier.fillMaxWidth(),
                    icon = if (succeeded > 0 && failed == 0) R.drawable.play else R.drawable.ic_download,
                    enabled = !installing && rows.isNotEmpty(),
                    onClick = {
                        if (succeeded > 0 && failed == 0 && !installing) onFinished() else installAll()
                    },
                )
                Spacer(Modifier.height(10.dp))
                PremiumGlassPill(
                    label = "SKIP FOR NOW",
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !installing,
                    onClick = onSkip,
                )
                if (succeeded > 0 && failed > 0) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onFinished, modifier = Modifier.fillMaxWidth()) {
                        Text("Continue anyway — ${failed} provider(s) failed", color = ZyvorMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ProviderSetupSummary(
    discovered: Int,
    installed: Int,
    installing: Int,
    succeeded: Int,
    failed: Int,
    unsupported: Int,
    loading: Boolean,
    error: String?,
) {
    val chips = listOf(
        "Discovered" to discovered.toString(),
        "Installed" to installed.toString(),
        "Installing" to installing.toString(),
        "Succeeded" to succeeded.toString(),
        "Failed" to failed.toString(),
        "Unsupported" to unsupported.toString(),
    )
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        chips.forEach { (label, value) ->
            Row(
                Modifier.clip(CircleShape).background(PremiumGlass).border(.6.dp, PremiumHairline, CircleShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, color = ZyvorMuted, fontSize = 10.5.sp)
                Spacer(Modifier.width(5.dp))
                Text(value, color = ZyvorOnSurface, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
    if (loading || error != null) {
        Spacer(Modifier.height(10.dp))
        LinearProgressIndicator(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp).height(3.dp).clip(CircleShape),
            color = if (error == null) ZyvorOnSurface else Color(0xFFEFBDBD),
            trackColor = PremiumGlassRaised,
        )
    }
}

@Composable
private fun ProviderSetupRow(provider: ProviderExtension, state: ProviderInstallProgress?, installed: Boolean) {
    val status = state?.status
    val (label, tone) = when (status) {
        ProviderInstallStatus.Installed -> "Installed" to PremiumTone.Positive
        ProviderInstallStatus.Updated -> "Updated" to PremiumTone.Positive
        ProviderInstallStatus.Installing -> "Installing" to PremiumTone.Neutral
        ProviderInstallStatus.Failed -> "Failed" to PremiumTone.Negative
        ProviderInstallStatus.Unsupported -> "Unsupported" to PremiumTone.Warning
        ProviderInstallStatus.Skipped -> "Already installed" to PremiumTone.Positive
        ProviderInstallStatus.Pending -> "Pending" to PremiumTone.Neutral
        null -> if (installed) "Installed" to PremiumTone.Positive else "Available" to PremiumTone.Neutral
    }
    Row(
        Modifier.fillMaxWidth().clip(PremiumTileShape)
            .background(PremiumGlass.copy(alpha = .88f))
            .border(.6.dp, PremiumHairline, PremiumTileShape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(PremiumGlassRaised)
                .border(.6.dp, PremiumHairline, RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                provider.displayName.take(1).uppercase(),
                color = ZyvorOnSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            )
        }
        Column(Modifier.weight(1f).padding(start = 11.dp)) {
            Text(provider.displayName, color = ZyvorOnSurface, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "v${provider.version.ifBlank { "—" }} · ${provider.type} · ${provider.source.author}",
                color = ZyvorMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (status == ProviderInstallStatus.Installing) {
                Spacer(Modifier.height(6.dp))
                PremiumProgressBar(state?.fraction ?: 0f, height = 3.dp)
            }
            val message = state?.message.orEmpty()
            if (message.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    message,
                    color = if (status == ProviderInstallStatus.Failed) Color(0xFFEFBDBD) else ZyvorMuted,
                    fontSize = 10.5.sp, lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        PremiumStatusChip(label, tone)
    }
}

@Composable
private fun ProviderSetupSkeleton() {
    Row(
        Modifier.fillMaxWidth().clip(PremiumTileShape).background(PremiumGlass.copy(alpha = .6f))
            .border(.6.dp, PremiumHairline, PremiumTileShape).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ZyvorShimmer(Modifier.size(38.dp), radius = 11.dp, color = PremiumGlassRaised)
        Column(Modifier.weight(1f).padding(start = 11.dp)) {
            ZyvorShimmer(Modifier.fillMaxWidth(.55f).height(12.dp), radius = 4.dp, color = PremiumGlassRaised)
            Spacer(Modifier.height(6.dp))
            ZyvorShimmer(Modifier.fillMaxWidth(.35f).height(10.dp), radius = 4.dp, color = PremiumGlassRaised)
        }
    }
}
