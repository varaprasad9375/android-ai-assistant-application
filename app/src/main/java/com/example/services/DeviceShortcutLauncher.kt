package com.example.services

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.provider.Settings
import androidx.core.net.toUri

enum class DeviceShortcutType(
    val id: String,
    val label: String,
    val description: String,
    val confirmationDetail: String
) {
    BROWSER("browser", "Web Browser", "Open your default browser", "Launch the browser to https://www.google.com"),
    ALARMS("alarms", "Alarms & Clock", "Open device alarms", "Launch the Android Clock app"),
    CALENDAR("calendar", "Calendar", "View your schedule", "Launch the Calendar app"),
    CALCULATOR("calculator", "Calculator", "Quick calculations", "Launch the Calculator app"),
    DIALER("dialer", "Phone Dialer", "Open keypad", "Launch the Phone dialer screen"),
    SETTINGS("settings", "System Settings", "Device configuration", "Open Android System Settings"),
    WIFI("wifi", "Wi-Fi Settings", "Network controls", "Open Android Wi-Fi settings")
}

object DeviceShortcutLauncher {

    fun launchShortcut(context: Context, shortcut: DeviceShortcutType): Result<String> {
        val intent = when (shortcut) {
            DeviceShortcutType.BROWSER -> Intent(Intent.ACTION_VIEW, "https://www.google.com".toUri())
            DeviceShortcutType.ALARMS -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
            DeviceShortcutType.CALENDAR -> Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR)
            DeviceShortcutType.CALCULATOR -> Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR)
            DeviceShortcutType.DIALER -> Intent(Intent.ACTION_DIAL)
            DeviceShortcutType.SETTINGS -> Intent(Settings.ACTION_SETTINGS)
            DeviceShortcutType.WIFI -> Intent(Settings.ACTION_WIFI_SETTINGS)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return runCatching {
            context.startActivity(intent)
            "Opened ${shortcut.label}."
        }.recoverCatching {
            throw IllegalStateException("No compatible app found for ${shortcut.label} on this device.")
        }
    }

    fun openExternalUrl(context: Context, rawUrl: String): Result<String> {
        val cleanUrl = rawUrl.trim()
        if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
            return Result.failure(IllegalArgumentException("Only HTTP/HTTPS links can be opened."))
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, cleanUrl.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            "Opened link in browser."
        }
    }
}
