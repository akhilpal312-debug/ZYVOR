package com.akhilpal.zyvor

import android.content.Context

/**
 * Remembers which app version already showed the Donate prompt. The prompt is shown once per
 * installed versionCode, so a fresh install and every app update see it exactly one time.
 */
internal class SupportPreferences(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("zyvor-support", Context.MODE_PRIVATE)

    fun lastPromptedVersion(): Int = prefs.getInt(KEY_LAST_PROMPT, 0)

    fun shouldPrompt(versionCode: Int): Boolean = lastPromptedVersion() != versionCode

    fun markPrompted(versionCode: Int) {
        prefs.edit().putInt(KEY_LAST_PROMPT, versionCode).apply()
    }

    private companion object {
        const val KEY_LAST_PROMPT = "lastPromptedVersionCode"
    }
}
