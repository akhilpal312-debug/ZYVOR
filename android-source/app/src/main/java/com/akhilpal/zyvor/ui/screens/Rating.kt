package com.akhilpal.zyvor.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhilpal.zyvor.BuildConfig
import com.akhilpal.zyvor.R

/**
 * Ratings are kept on the device and, when the user submits, forwarded to the
 * project repository as a GitHub issue. No account or backend is involved.
 */
internal class RatingStore(context: Context) {
    private val prefs = context.getSharedPreferences("zyvor-rating", Context.MODE_PRIVATE)

    fun stars(): Int = prefs.getInt("stars", 0)
    fun comment(): String = prefs.getString("comment", "").orEmpty()

    fun registerLaunch() {
        prefs.edit().putInt("launches", prefs.getInt("launches", 0) + 1).apply()
    }

    fun shouldPrompt(): Boolean = stars() == 0 &&
        !prefs.getBoolean("prompted", false) &&
        prefs.getInt("launches", 0) >= 3

    fun save(stars: Int, comment: String) {
        prefs.edit()
            .putInt("stars", stars)
            .putString("comment", comment)
            .putBoolean("prompted", true)
            .apply()
    }

    fun markPrompted() {
        prefs.edit().putBoolean("prompted", true).apply()
    }
}

@Composable
internal fun ZyvorRatingDialog(
    store: RatingStore,
    onDismiss: () -> Unit,
    onSubmitted: (Int) -> Unit,
) {
    val context = LocalContext.current
    var stars by remember { mutableIntStateOf(store.stars()) }
    var comment by remember { mutableStateOf(store.comment()) }

    AlertDialog(
        onDismissRequest = { store.markPrompted(); onDismiss() },
        title = { Text(if (stars == 0) "Enjoying ZYVOR?" else "Thanks for rating") },
        text = {
            Column {
                Text(
                    "Tap a star to rate the app. The rating is saved on this device and posted to the project repository so the developer can read it.",
                    color = ZyvorMuted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { value ->
                        ZyvorIcon(
                            name = "star",
                            modifier = Modifier.size(34.dp).clickable { stars = value },
                            size = 32.dp,
                            color = if (value <= stars) Color(0xFFE8C978) else ZyvorMuted.copy(alpha = 0.45f),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = comment,
                    onValueChange = { if (it.length <= 400) comment = it },
                    label = { Text("What could be better? (optional)") },
                    minLines = 2,
                    maxLines = 4,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = stars > 0,
                onClick = {
                    val trimmed = comment.trim()
                    store.save(stars, trimmed)
                    openRepositoryIssue(context, stars, trimmed)
                    onSubmitted(stars)
                },
            ) { Text("Submit") }
        },
        dismissButton = {
            TextButton(onClick = { store.markPrompted(); onDismiss() }) { Text("Not now") }
        },
    )
}

private fun openRepositoryIssue(context: Context, stars: Int, comment: String) {
    val repository = context.getString(R.string.repository_url).trim().trimEnd('/')
    if (repository.isBlank()) {
        Toast.makeText(context, "Rating saved on this device.", Toast.LENGTH_SHORT).show()
        return
    }
    val body = buildString {
        appendLine("**Rating:** $stars / 5")
        if (comment.isNotBlank()) {
            appendLine()
            appendLine(comment)
        }
        appendLine()
        appendLine("---")
        appendLine("ZYVOR ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Package: ${BuildConfig.APPLICATION_ID}")
        appendLine(
            "Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})" +
                " · ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
        )
    }
    val url = "$repository/issues/new" +
        "?title=${Uri.encode("ZYVOR rating: $stars/5")}" +
        "&body=${Uri.encode(body)}"
    val opened = runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.isSuccess
    if (!opened) {
        Toast.makeText(context, "Rating saved on this device.", Toast.LENGTH_SHORT).show()
    }
}
