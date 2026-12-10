package com.akhilpal.zyvor.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.akhilpal.zyvor.R
import com.akhilpal.zyvor.ZyvorProfile
import com.akhilpal.zyvor.ZyvorProfiles
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/* ── Who's watching / profile switcher ─────────────────────────────────── */

/**
 * Netflix-style switcher shown over the app. Lists every profile, keeps Add Profile and
 * Manage Profiles one tap away and reports the chosen profile to the caller.
 */
@Composable
internal fun ZyvorProfileSwitcher(
    profiles: List<ZyvorProfile>,
    activeId: String,
    onSelect: (ZyvorProfile) -> Unit,
    onAdd: () -> Unit,
    onManage: () -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler { onDismiss() }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = .82f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clickable(enabled = false) {}
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Who's watching?",
                color = Color.White,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
            )
            Text(
                "Each profile keeps its own history, watchlist and player settings.",
                color = Color.White.copy(alpha = .62f),
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, bottom = 22.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                profiles.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        row.forEach { profile ->
                            ProfileSwitchTile(
                                profile = profile,
                                active = profile.id == activeId,
                                onClick = { onSelect(profile) },
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    AddProfileTile(onAdd)
                }
            }
            Spacer(Modifier.height(26.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ProfileTextAction("Manage Profiles", onManage)
                ProfileTextAction("Done", onDismiss)
            }
        }
    }
}

@Composable
private fun ProfileSwitchTile(profile: ZyvorProfile, active: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.width(92.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(82.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(
                    width = if (active) 2.dp else 1.dp,
                    color = if (active) Color.White else Color.White.copy(alpha = .18f),
                    shape = RoundedCornerShape(20.dp),
                ),
        ) {
            ProfileAvatar(profile, 82.dp, ring = false)
            if (active) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = .62f))
                        .padding(vertical = 3.dp),
                ) {
                    Text(
                        "ACTIVE",
                        Modifier.fillMaxWidth(),
                        color = Color.White,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.2.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Text(
            profile.name,
            Modifier.padding(top = 8.dp),
            color = if (active) Color.White else Color.White.copy(alpha = .74f),
            fontSize = 12.5.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AddProfileTile(onClick: () -> Unit) {
    Column(
        Modifier.width(92.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(82.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = .08f))
                .border(1.dp, Color.White.copy(alpha = .20f), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("+", color = Color.White.copy(alpha = .82f), fontSize = 34.sp, fontWeight = FontWeight.Light)
        }
        Text(
            "Add Profile",
            Modifier.padding(top = 8.dp),
            color = Color.White.copy(alpha = .74f),
            fontSize = 12.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun ProfileTextAction(label: String, onClick: () -> Unit) {
    Text(
        label,
        Modifier
            .clip(CircleShape)
            .border(.8.dp, Color.White.copy(alpha = .30f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        color = Color.White.copy(alpha = .88f),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
    )
}

/* ── Launch profile gate ───────────────────────────────────────────────── */

/**
 * Full-screen "Who's watching?" chooser shown every time the app opens, before any
 * catalogue content. Picking a profile hands the app that profile's history, watchlist
 * and player settings; the home screen behind it is already loading in the background.
 */
@Composable
internal fun ZyvorProfileGate(
    profiles: List<ZyvorProfile>,
    activeId: String,
    onSelect: (ZyvorProfile) -> Unit,
    onAdd: () -> Unit,
    onManage: () -> Unit,
    artworks: List<String> = emptyList(),
) {
    val banners = remember(artworks) { artworks.filter { it.isNotBlank() }.distinct().take(10) }
    var banner by remember { mutableIntStateOf(0) }
    // Real catalogue artwork rotates behind the chooser so the gate already feels like content.
    LaunchedEffect(banners) {
        if (banners.size <= 1) return@LaunchedEffect
        while (true) {
            delay(6000)
            banner = (banner + 1) % banners.size
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(272.dp),
        ) {
            Crossfade(targetState = banner, animationSpec = tween(1200), label = "gate banner") { current ->
                val artwork = banners.getOrNull(current).orEmpty()
                if (artwork.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current).data(artwork).crossfade(true).build(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(Color(0xFF241016), Color(0xFF0A0406))),
                        ),
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = .20f),
                            .60f to Color.Black.copy(alpha = .55f),
                            1f to Color.Black,
                        ),
                    ),
            )
            Text(
                "ZYVOR",
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp),
                color = Color.White.copy(alpha = .62f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 6.sp,
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(horizontal = 26.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "Who's watching?",
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    )
                    Text(
                        "Pick a profile to load its library, history and player settings.",
                        color = Color.White.copy(alpha = .60f),
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 7.dp),
                    )
                }
            }
            items(profiles, key = { it.id }) { profile ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    ProfileSwitchTile(
                        profile = profile,
                        active = profile.id == activeId,
                        onClick = { onSelect(profile) },
                    )
                }
            }
            item(key = "add-profile") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { AddProfileTile(onAdd) }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    Modifier.fillMaxWidth().padding(top = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.Center) {
                        ProfileTextAction("Manage Profiles", onManage)
                    }
                }
            }
        }
    }
}

/* ── Manage profiles ───────────────────────────────────────────────────── */

@Composable
internal fun ZyvorProfileManager(
    profiles: List<ZyvorProfile>,
    activeId: String,
    onEdit: (ZyvorProfile) -> Unit,
    onDelete: (ZyvorProfile) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<ZyvorProfile?>(null) }
    val canDelete = profiles.size > 1
    BackHandler { onBack() }
    Column(Modifier.fillMaxSize().premiumBackdrop().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 6.dp, end = 20.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(46.dp)) {
                Icon(
                    painterResource(R.drawable.provider_back),
                    "Back",
                    Modifier.size(20.dp),
                    tint = ZyvorOnSurface,
                )
            }
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Text("Manage Profiles", color = ZyvorOnSurface, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("${profiles.size} profile${if (profiles.size == 1) "" else "s"}", color = ZyvorMuted, fontSize = 12.5.sp)
            }
            TextButton(onClick = onAdd) { Text("Add", color = ZyvorOnSurface, fontWeight = FontWeight.SemiBold) }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize().springEdge(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(profiles, key = { it.id }) { profile ->
                Column(
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(PremiumGlass)
                        .border(.7.dp, PremiumHairline, RoundedCornerShape(20.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ProfileAvatar(profile, 76.dp)
                    Text(
                        profile.name,
                        Modifier.padding(top = 10.dp),
                        color = ZyvorOnSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (profile.id == activeId) "Watching now" else if (profile.hasPhoto) "Photo" else "Avatar",
                        color = ZyvorMuted,
                        fontSize = 10.5.sp,
                    )
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { onEdit(profile) }) {
                            Text("Edit", color = ZyvorOnSurface, fontSize = 12.sp)
                        }
                        TextButton(enabled = canDelete, onClick = { pendingDelete = profile }) {
                            Text(
                                "Delete",
                                color = if (canDelete) Color(0xFFFF8A8A) else ZyvorMuted.copy(alpha = .5f),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
    }
    pendingDelete?.let { profile ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${profile.name}?", color = ZyvorOnSurface) },
            text = {
                Text(
                    "This removes the profile with its watch history, watchlist and preferences. This cannot be undone.",
                    color = ZyvorMuted,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(profile)
                    pendingDelete = null
                }) { Text("Delete", color = Color(0xFFFF8A8A)) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel", color = ZyvorOnSurface) } },
        )
    }
}

/* ── Cinematic create / edit profile ───────────────────────────────────── */

/**
 * Profile editor with a rotating cinematic banner built from real provider artwork that the
 * home screen has already loaded. No placeholder art and no extra network requests.
 */
@Composable
internal fun ZyvorProfileEditor(
    initial: ZyvorProfile?,
    artworks: List<String>,
    onSave: (name: String, avatarId: String, photoPath: String) -> Unit,
    onCancel: () -> Unit,
) {
    BackHandler { onCancel() }
    val context = LocalContext.current
    val library = remember { AvatarCatalog.load(context) }
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var avatarId by remember(initial) { mutableStateOf(initial?.avatarId.orEmpty()) }
    var photoPath by remember(initial) { mutableStateOf(initial?.photoPath.orEmpty()) }
    var style by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<AvatarOption?>(null) }
    var uploading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            uploading = true
            scope.launch {
                val stored = ZyvorProfiles.importPhoto(context, uri)
                if (stored.isNotBlank()) {
                    photoPath = stored
                    avatarId = ""
                }
                uploading = false
            }
        }
    }

    val visible = remember(library, style, query) {
        val trimmed = query.trim()
        library.forStyle(style).filter { option ->
            trimmed.isBlank() ||
                option.label.contains(trimmed, ignoreCase = true) ||
                option.id.contains(trimmed, ignoreCase = true) ||
                option.styleLabel.contains(trimmed, ignoreCase = true)
        }
    }
    val selectedProfile = remember(avatarId, photoPath, name) {
        ZyvorProfile("preview", name.ifBlank { "New profile" }, avatarId, photoPath)
    }
    val canSave = name.trim().isNotEmpty()

    Column(Modifier.fillMaxSize().background(Color(0xFF07080A))) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            state = rememberLazyGridState(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ProfileHeroBanner(
                    artworks = artworks,
                    title = if (initial == null) "Create your profile" else "Edit profile",
                    subtitle = if (initial == null) {
                        "A name and a face is all ZYVOR needs. Everything you watch stays on this profile."
                    } else {
                        "Change how this profile looks. Your history is untouched."
                    },
                    profile = selectedProfile,
                    onClose = onCancel,
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 24) name = it },
                        label = { Text("Profile name", color = ZyvorMuted) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White.copy(alpha = .55f),
                            unfocusedBorderColor = Color.White.copy(alpha = .18f),
                            cursorColor = Color.White,
                        ),
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = .06f))
                            .border(.7.dp, Color.White.copy(alpha = .14f), RoundedCornerShape(14.dp))
                            .clickable {
                                picker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painterResource(R.drawable.provider_add),
                            null,
                            Modifier.size(18.dp),
                            tint = Color.White.copy(alpha = .82f),
                        )
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(
                                if (uploading) "Preparing photo…" else "Upload your own picture",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                if (photoPath.isNotBlank()) "Custom photo selected" else "Pick from your gallery",
                                color = Color.White.copy(alpha = .55f),
                                fontSize = 11.sp,
                            )
                        }
                        if (photoPath.isNotBlank()) {
                            Text(
                                "Remove",
                                Modifier.clickable {
                                    photoPath = ""
                                },
                                color = Color(0xFFFF9A9A),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    SectionLabel("Avatar style")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            FilterPill("All", selected = style == null) { style = null }
                        }
                        items(library.styles, key = { it.id }) { item ->
                            FilterPill(item.name, selected = style == item.id) {
                                style = if (style == item.id) null else item.id
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search avatars", color = ZyvorMuted, fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color.White.copy(alpha = .45f),
                            unfocusedBorderColor = Color.White.copy(alpha = .15f),
                            cursorColor = Color.White,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (visible.isEmpty()) "No avatars match that search." else "${visible.size} bundled avatars · offline",
                        Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        color = ZyvorMuted,
                        fontSize = 11.sp,
                    )
                }
            }
            items(visible, key = { it.id }) { option ->
                AvatarCell(
                    option = option,
                    selected = photoPath.isBlank() && avatarId == option.id,
                    onClick = { preview = option },
                )
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                    Text(
                        "Avatars: DiceBear Notionists, Open Peeps and Lorelei · CC0 1.0. Bundled in the app for offline use.",
                        color = ZyvorMuted,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                            Text("Cancel", color = ZyvorMuted)
                        }
                        Box(
                            Modifier
                                .weight(1.4f)
                                .clip(CircleShape)
                                .background(if (canSave) Color.White else Color.White.copy(alpha = .16f))
                                .clickable(enabled = canSave) {
                                    onSave(name.trim(), if (photoPath.isBlank()) avatarId else "", photoPath)
                                }
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (initial == null) "Create Profile" else "Save Profile",
                                color = if (canSave) Color.Black else Color.White.copy(alpha = .45f),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }

    preview?.let { option ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text(option.label, color = ZyvorOnSurface) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(option.uri).crossfade(true).build(),
                        contentDescription = option.label,
                        modifier = Modifier.size(148.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                    Text(
                        "${option.styleLabel} · bundled offline",
                        Modifier.padding(top = 12.dp),
                        color = ZyvorMuted,
                        fontSize = 11.5.sp,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    avatarId = option.id
                    photoPath = ""
                    preview = null
                }) { Text("Use this avatar", color = ZyvorOnSurface) }
            },
            dismissButton = { TextButton(onClick = { preview = null }) { Text("Back", color = ZyvorMuted) } },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 8.dp),
        color = ZyvorMuted,
        fontSize = 10.sp,
        letterSpacing = 1.4.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun AvatarCell(option: AvatarOption, selected: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    Box(
        Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = .05f))
            .border(
                width = if (selected) 2.dp else .7.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = .12f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context).data(option.uri).crossfade(true).build(),
            contentDescription = option.label,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun ProfileHeroBanner(
    artworks: List<String>,
    title: String,
    subtitle: String,
    profile: ZyvorProfile,
    onClose: () -> Unit,
) {
    val banners = remember(artworks) { artworks.filter { it.isNotBlank() }.distinct().take(10) }
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(banners) {
        if (banners.size <= 1) return@LaunchedEffect
        while (true) {
            delay(6500)
            index = (index + 1) % banners.size
        }
    }
    Box(
        Modifier
            .fillMaxWidth()
            .height(320.dp)
            .statusBarsPadding(),
    ) {
        Crossfade(targetState = index, animationSpec = tween(1100), label = "profile banner") { current ->
            val artwork = banners.getOrNull(current).orEmpty()
            if (artwork.isNotBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(artwork).crossfade(true).build(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(Color(0xFF241016), Color(0xFF0A0406))),
                    ),
                )
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = .35f),
                        .55f to Color.Black.copy(alpha = .55f),
                        1f to Color(0xFF07080A),
                    ),
                ),
        )
        Box(
            Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(12.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = .45f))
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.provider_close),
                "Close",
                Modifier.size(16.dp),
                tint = Color.White,
            )
        }
        Row(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            ProfileAvatar(profile, 66.dp, ring = true)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(
                    title,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                )
                Text(
                    subtitle,
                    Modifier.padding(top = 4.dp),
                    color = Color.White.copy(alpha = .74f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}
