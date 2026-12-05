package com.akhilpal.zyvor.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.akhilpal.zyvor.ZyvorProfile
import org.json.JSONObject
import java.io.File

/** One bundled avatar; artwork lives in assets/avatars so profiles render offline. */
internal data class AvatarOption(
    val id: String,
    val style: String,
    val styleLabel: String,
    val label: String,
    val file: String,
) {
    val uri: String get() = "file:///android_asset/$file"
}

internal data class AvatarStyle(
    val id: String,
    val name: String,
    val artist: String,
    val license: String,
)

internal data class AvatarLibrary(
    val styles: List<AvatarStyle>,
    val avatars: List<AvatarOption>,
) {
    fun forStyle(style: String?): List<AvatarOption> =
        if (style.isNullOrBlank() || style == "all") avatars else avatars.filter { it.style == style }
}

/**
 * Reads the bundled avatar manifest once per process. 120 avatars from the three requested
 * DiceBear styles ship inside the APK, so browsing and rendering never hit a network API.
 */
internal object AvatarCatalog {
    @Volatile
    private var cached: AvatarLibrary? = null

    fun load(context: Context): AvatarLibrary {
        cached?.let { return it }
        val library = runCatching {
            val raw = context.assets.open("avatars/manifest.json").bufferedReader().use { it.readText() }
            val json = JSONObject(raw)
            val stylesJson = json.optJSONArray("styles") ?: org.json.JSONArray()
            val styles = (0 until stylesJson.length()).mapNotNull { index ->
                stylesJson.optJSONObject(index)?.let { item ->
                    AvatarStyle(
                        id = item.optString("id"),
                        name = item.optString("name"),
                        artist = item.optString("artist"),
                        license = item.optString("license"),
                    )
                }
            }
            val avatarsJson = json.optJSONArray("avatars") ?: org.json.JSONArray()
            val avatars = (0 until avatarsJson.length()).mapNotNull { index ->
                avatarsJson.optJSONObject(index)?.let { item ->
                    val id = item.optString("id").takeIf(String::isNotBlank) ?: return@mapNotNull null
                    AvatarOption(
                        id = id,
                        style = item.optString("style"),
                        styleLabel = styles.firstOrNull { it.id == item.optString("style") }?.name.orEmpty(),
                        label = item.optString("label").ifBlank { id },
                        file = item.optString("file"),
                    )
                }
            }
            AvatarLibrary(styles, avatars)
        }.getOrDefault(AvatarLibrary(emptyList(), emptyList()))
        cached = library
        return library
    }

    fun option(context: Context, id: String): AvatarOption? =
        load(context).avatars.firstOrNull { it.id == id }
}

/** Circular profile picture: uploaded photo first, otherwise the bundled avatar, otherwise initials. */
@Composable
internal fun ProfileAvatar(
    profile: ZyvorProfile?,
    size: Dp,
    modifier: Modifier = Modifier,
    ring: Boolean = true,
) {
    val context = LocalContext.current
    val model: Any? = when {
        profile == null -> null
        profile.hasPhoto -> File(profile.photoPath)
        profile.avatarId.isNotBlank() -> "file:///android_asset/avatars/${profile.avatarId}.png"
        else -> null
    }
    val shape = CircleShape
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.verticalGradient(listOf(Color(0xFF2A2F36), Color(0xFF14171B))),
                shape,
            )
            .then(if (ring) Modifier.border(1.dp, Color.White.copy(alpha = .28f), shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (model != null) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(model).crossfade(true).build(),
                contentDescription = profile?.name ?: "Profile",
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text(
                (profile?.name?.trim()?.firstOrNull() ?: 'Z').uppercase(),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
