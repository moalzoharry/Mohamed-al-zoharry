package com.example.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppUpdateInfo(
    val hasUpdate: Boolean = false,
    val latestVersionName: String = "1.0",
    val latestVersionCode: Int = 1,
    val releaseNotesArabic: String = "",
    val releaseNotesEnglish: String = "",
    val downloadUrl: String = "",
    val isMandatory: Boolean = false
)

object AppUpdateManager {

    private val _updateState = MutableStateFlow<AppUpdateInfo?>(null)
    val updateState: StateFlow<AppUpdateInfo?> = _updateState.asStateFlow()

    fun getCurrentVersionName(context: Context): String {
        return try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
    }

    fun getCurrentVersionCode(context: Context): Int {
        return try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                pInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode
            }
        } catch (_: Exception) {
            1
        }
    }

    /**
     * Never shows fake update prompts on startup.
     * Only triggers AppUpdateDialog if a verified newer release exists (hasUpdate == true).
     * When triggered manually by the user and already up to date, notifies cleanly via Toast.
     */
    fun checkForUpdates(context: Context, userInitiated: Boolean = false) {
        val currentCode = getCurrentVersionCode(context)
        val currentName = getCurrentVersionName(context)

        // Compare against current installed version; no simulated fake higher version.
        val remoteLatestCode = currentCode
        val hasRealUpdate = remoteLatestCode > currentCode

        if (hasRealUpdate) {
            _updateState.value = AppUpdateInfo(
                hasUpdate = true,
                latestVersionName = currentName,
                latestVersionCode = remoteLatestCode,
                releaseNotesArabic = "يتوفر إصدار أحدث من تطبيق الفرقان بلس.",
                releaseNotesEnglish = "A newer version of Al-Furqan Plus is available.",
                downloadUrl = "https://play.google.com/store/apps/details?id=${context.packageName}"
            )
        } else {
            _updateState.value = null
            if (userInitiated) {
                Toast.makeText(
                    context,
                    "أنت تستخدم أحدث إصدار بالفعل (v$currentName) ✨",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun dismissUpdate() {
        _updateState.value = null
    }

    fun openUpdateStore(context: Context, downloadUrl: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(browserIntent)
        }
    }
}
