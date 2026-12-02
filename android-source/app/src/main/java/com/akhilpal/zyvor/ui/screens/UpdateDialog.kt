package com.akhilpal.zyvor.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akhilpal.zyvor.BuildConfig
import com.akhilpal.zyvor.backend.update.ZyvorUpdate

@Composable
internal fun ZyvorUpdateDialog(update: ZyvorUpdate, onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update available") },
        text = {
            Column {
                Text(
                    "ZYVOR ${update.versionName} is available. You are on ${BuildConfig.VERSION_NAME}.",
                    fontSize = 14.sp,
                )
                if (update.notes.isNotBlank()) {
                    Text(
                        update.notes.take(400),
                        color = ZyvorMuted,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Text(
                    "The download opens in your browser. Android will ask you to allow installing the update over this version.",
                    color = ZyvorMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(update.apkUrl)))
                }
                onDismiss()
            }) { Text("Update now") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Later") } },
    )
}
