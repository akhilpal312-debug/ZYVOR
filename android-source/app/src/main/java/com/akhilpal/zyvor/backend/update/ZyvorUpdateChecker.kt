package com.akhilpal.zyvor.backend.update

import com.akhilpal.zyvor.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal data class ZyvorUpdate(
    val versionName: String,
    val versionCode: Int,
    val apkUrl: String,
    val notes: String,
)

/**
 * Looks for a newer ZYVOR build in the project repository.
 *
 * Primary source is `update.json` on the main branch, which is small and can be
 * pointed at any download URL. If that file is missing, the latest published
 * GitHub release is used instead. Nothing is ever installed silently: the app
 * only opens the download link after the user taps Update.
 */
internal object ZyvorUpdateChecker {
    private const val OWNER = "akhilpal312-debug"
    private const val REPOSITORY = "ZYVOR"
    private const val MANIFEST_URL = "https://raw.githubusercontent.com/$OWNER/$REPOSITORY/main/update.json"
    private const val RELEASE_URL = "https://api.github.com/repos/$OWNER/$REPOSITORY/releases/latest"

    suspend fun latest(): ZyvorUpdate? = withContext(Dispatchers.IO) {
        fetchManifest() ?: fetchLatestRelease()
    }

    private fun fetchManifest(): ZyvorUpdate? {
        val body = get(MANIFEST_URL) ?: return null
        return runCatching {
            val json = JSONObject(body)
            val versionName = json.optString("versionName").trim()
            val versionCode = json.optInt("versionCode", 0)
            val apkUrl = json.optString("apkUrl").trim()
            val notes = json.optString("notes").trim()
            if (!versionName.startsWith("http") && apkUrl.startsWith("https://") &&
                isNewer(versionName, versionCode)
            ) {
                ZyvorUpdate(versionName, versionCode, apkUrl, notes)
            } else {
                null
            }
        }.getOrNull()
    }

    private fun fetchLatestRelease(): ZyvorUpdate? {
        val body = get(RELEASE_URL) ?: return null
        return runCatching {
            val json = JSONObject(body)
            val tag = json.optString("tag_name").trim().removePrefix("v").removePrefix("V")
            val page = json.optString("html_url").trim()
            val notes = json.optString("body").orEmpty().trim()
            val asset = json.optJSONArray("assets")?.let { assets ->
                (0 until assets.length())
                    .map { assets.optJSONObject(it) }
                    .firstOrNull { it?.optString("name").orEmpty().endsWith(".apk", ignoreCase = true) }
            }
            val apkUrl = asset?.optString("browser_download_url")?.takeIf { it.startsWith("https://") } ?: page
            val versionCode = Regex("versionCode\\s*[:=]\\s*(\\d+)")
                .find(notes)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            if (tag.isNotBlank() && apkUrl.startsWith("https://") && isNewer(tag, versionCode)) {
                ZyvorUpdate(tag, versionCode, apkUrl, notes)
            } else {
                null
            }
        }.getOrNull()
    }

    private fun get(url: String): String? = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "ZYVOR/${BuildConfig.VERSION_NAME} (Android; ${BuildConfig.APPLICATION_ID})")
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            if (connection.responseCode != 200) null
            else connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun isNewer(versionName: String, versionCode: Int): Boolean {
        if (versionCode > BuildConfig.VERSION_CODE) return true
        if (versionCode in 1..BuildConfig.VERSION_CODE) return false
        return compareVersions(versionName, BuildConfig.VERSION_NAME) > 0
    }

    private fun compareVersions(candidate: String, current: String): Int {
        val left = candidate.split('.', '-').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        val right = current.split('.', '-').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
        for (index in 0 until maxOf(left.size, right.size)) {
            val difference = (left.getOrNull(index) ?: 0) - (right.getOrNull(index) ?: 0)
            if (difference != 0) return difference
        }
        return 0
    }
}
