package com.akhilpal.zyvor

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** One viewer profile. Avatar artwork is either a bundled asset id or a photo copied into app storage. */
internal data class ZyvorProfile(
    val id: String,
    val name: String,
    val avatarId: String = "",
    val photoPath: String = "",
    val createdAt: Long = 0L,
) {
    val hasPhoto: Boolean get() = photoPath.isNotBlank() && File(photoPath).isFile
}

/**
 * Profile storage. The first profile keeps the legacy preference file names so an existing
 * installation keeps its history and watchlist; every additional profile gets its own
 * suffixed files, which keeps library data isolated without touching working stores.
 */
internal object ZyvorProfiles {
    const val DEFAULT_ID = "profile-default"
    private const val PREFS = "zyvor-profiles"
    private const val KEY_PROFILES = "profiles"
    private const val KEY_ACTIVE = "activeProfileId"
    private const val APP_PREFS = "style"
    private const val PHOTO_DIR = "profile-photos"

    private var appContext: Context? = null
    private val _profiles = MutableStateFlow<List<ZyvorProfile>>(emptyList())
    val profiles: StateFlow<List<ZyvorProfile>> = _profiles.asStateFlow()
    private val _activeId = MutableStateFlow(DEFAULT_ID)
    val activeId: StateFlow<String> = _activeId.asStateFlow()

    @Synchronized
    fun initialize(context: Context) {
        if (appContext != null) return
        val ctx = context.applicationContext
        appContext = ctx
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stored = read(prefs)
        val list = if (stored.isEmpty()) {
            listOf(
                ZyvorProfile(
                    id = DEFAULT_ID,
                    name = ctx.getSharedPreferences(APP_PREFS, 0)
                        .getString("userName", "").orEmpty().trim().ifBlank { "My Profile" },
                    avatarId = "op-01",
                    createdAt = System.currentTimeMillis(),
                ),
            ).also { write(prefs, it) }
        } else {
            stored
        }
        _profiles.value = list
        val remembered = ctx.getSharedPreferences(APP_PREFS, 0).getString(KEY_ACTIVE, null)
        _activeId.value = list.firstOrNull { it.id == remembered }?.id ?: list.first().id
    }

    fun isReady(): Boolean = appContext != null

    fun all(): List<ZyvorProfile> = _profiles.value

    fun activeId(): String = _activeId.value

    fun active(): ZyvorProfile =
        _profiles.value.firstOrNull { it.id == _activeId.value } ?: _profiles.value.first()

    fun setActive(id: String) {
        val ctx = appContext ?: return
        if (_profiles.value.none { it.id == id }) return
        _activeId.value = id
        ctx.getSharedPreferences(APP_PREFS, 0).edit().putString(KEY_ACTIVE, id).apply()
    }

    fun create(name: String, avatarId: String, photoPath: String): ZyvorProfile {
        val ctx = appContext ?: error("Profiles are not initialized.")
        val profile = ZyvorProfile(
            id = "profile-" + UUID.randomUUID().toString().take(8),
            name = name.trim().take(24).ifBlank { "Profile" },
            avatarId = avatarId,
            photoPath = photoPath,
            createdAt = System.currentTimeMillis(),
        )
        _profiles.value = _profiles.value + profile
        write(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE), _profiles.value)
        setActive(profile.id)
        return profile
    }

    fun update(profile: ZyvorProfile): Boolean {
        val ctx = appContext ?: return false
        val current = _profiles.value
        val index = current.indexOfFirst { it.id == profile.id }
        if (index < 0) return false
        val previous = current[index]
        if (previous.photoPath.isNotBlank() && previous.photoPath != profile.photoPath) {
            runCatching { File(previous.photoPath).delete() }
        }
        _profiles.value = current.toMutableList().also {
            it[index] = profile.copy(
                name = profile.name.trim().take(24).ifBlank { "Profile" },
                photoPath = if (profile.hasPhoto) profile.photoPath else "",
            )
        }
        write(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE), _profiles.value)
        return true
    }

    /** Deleting the last remaining profile is refused so the app always has a viewer. */
    fun delete(id: String): Boolean {
        val ctx = appContext ?: return false
        val current = _profiles.value
        if (current.size <= 1) return false
        val removed = current.firstOrNull { it.id == id } ?: return false
        _profiles.value = current.filterNot { it.id == id }
        write(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE), _profiles.value)
        if (removed.photoPath.isNotBlank()) runCatching { File(removed.photoPath).delete() }
        if (_activeId.value == id) setActive(_profiles.value.first().id)
        return true
    }

    /**
     * Copy a picked gallery image into app storage, downscaled to a profile-sized square.
     * Returns the stored path, or the empty string when the image could not be read.
     */
    suspend fun importPhoto(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching ""
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 512 && bounds.outHeight / (sample * 2) >= 512) sample *= 2
            val decoded = resolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching ""
            val side = minOf(decoded.width, decoded.height)
            val square = Bitmap.createBitmap(
                decoded,
                (decoded.width - side) / 2,
                (decoded.height - side) / 2,
                side,
                side,
            )
            val target = 512
            val scaled = Bitmap.createScaledBitmap(square, target, target, true)
            val directory = File(context.filesDir, PHOTO_DIR).apply { mkdirs() }
            val file = File(directory, "avatar-${System.currentTimeMillis()}.jpg")
            file.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            if (scaled !== square) scaled.recycle()
            if (square !== decoded) square.recycle()
            decoded.recycle()
            file.absolutePath
        }.getOrDefault("")
    }

    /** Preference file for the active profile; the first profile keeps the original name. */
    fun prefs(context: Context, base: String): SharedPreferences =
        context.applicationContext.getSharedPreferences(scopeName(base), Context.MODE_PRIVATE)

    fun scopeName(base: String): String {
        val id = _activeId.value
        return if (id == DEFAULT_ID || id.isBlank()) base else "$base-$id"
    }

    private fun read(prefs: SharedPreferences): List<ZyvorProfile> = runCatching {
        val array = JSONArray(prefs.getString(KEY_PROFILES, "[]") ?: "[]")
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            val id = item.optString("id").takeIf(String::isNotBlank) ?: return@mapNotNull null
            ZyvorProfile(
                id = id,
                name = item.optString("name").ifBlank { "Profile" },
                avatarId = item.optString("avatarId"),
                photoPath = item.optString("photoPath"),
                createdAt = item.optLong("createdAt"),
            )
        }
    }.getOrDefault(emptyList())

    private fun write(prefs: SharedPreferences, profiles: List<ZyvorProfile>) {
        val array = JSONArray().apply {
            profiles.forEach { profile ->
                put(
                    JSONObject()
                        .put("id", profile.id)
                        .put("name", profile.name)
                        .put("avatarId", profile.avatarId)
                        .put("photoPath", profile.photoPath)
                        .put("createdAt", profile.createdAt),
                )
            }
        }
        prefs.edit().putString(KEY_PROFILES, array.toString()).commit()
    }
}
