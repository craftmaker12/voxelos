package com.movtery.zalithlauncher.setting

import android.content.Context

enum class DownloadMode(val label: String, val threads: Int) {
    NORMAL("عادي (4 اتصالات - للإنترنت الضعيف)", 4),
    FAST("سريع (16 اتصال - موصى به)", 16),
    TURBO("تيربو (32 اتصال - أقصى سرعة)", 32)
}

object DownloadModeManager {
    private const val PREF_NAME = "voxelos_download_prefs"
    private const val KEY_MODE = "download_mode"

    fun getMode(context: Context): DownloadMode {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val name = prefs.getString(KEY_MODE, DownloadMode.FAST.name)
        return try {
            DownloadMode.valueOf(name ?: DownloadMode.FAST.name)
        } catch (e: Exception) {
            DownloadMode.FAST
        }
    }

    fun setMode(context: Context, mode: DownloadMode) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_MODE, mode.name).apply()
    }
}
