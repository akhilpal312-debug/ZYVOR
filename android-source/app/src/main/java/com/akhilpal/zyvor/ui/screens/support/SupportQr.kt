package com.akhilpal.zyvor.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

/** Loads, saves and shares the UPI QR that the developer supplies for the Donate screen. */
internal object SupportQr {
    private const val ASSET_PATH = "support/upi-qr.png"
    private const val FILE_NAME = "zyvor-support-qr.png"

    fun load(context: Context): Bitmap? = runCatching {
        context.assets.open(ASSET_PATH).use { BitmapFactory.decodeStream(it) }
    }.getOrNull()

    /** Returns a short, human readable result message for the save toast. */
    fun save(context: Context, bitmap: Bitmap): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "zyvor-support-qr-${System.currentTimeMillis()}.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ZYVOR")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return "Could not save the QR image."
            resolver.openOutputStream(uri)?.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    return "Could not save the QR image."
                }
            } ?: return "Could not save the QR image."
            val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
            return "QR image saved to Pictures/ZYVOR."
        }
        val directory = File(
            context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir,
            "ZYVOR",
        ).apply { mkdirs() }
        val file = File(directory, "zyvor-support-qr-${System.currentTimeMillis()}.png")
        file.outputStream().use { stream -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream) }
        return "QR image saved to ${file.absolutePath}"
    }

    fun share(context: Context, bitmap: Bitmap) {
        val directory = File(context.cacheDir, "support").apply { mkdirs() }
        val file = File(directory, FILE_NAME)
        file.outputStream().use { stream -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream) }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.supportfiles", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Support ZYVOR")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share ZYVOR support QR"))
    }
}
