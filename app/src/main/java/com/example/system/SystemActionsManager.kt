package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import android.provider.Settings
import java.net.URLEncoder

data class DeviceSnapshot(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val batteryTempC: Float,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val totalStorageGb: Double,
    val freeStorageGb: Double
)

class SystemActionsManager(private val context: Context) {

    fun openSettingsScreen(action: String): Result<String> {
        return runCatching {
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (intent.resolveActivity(context.packageManager) == null) {
                val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
                "settings_fallback"
            } else {
                context.startActivity(intent)
                action
            }
        }
    }

    fun openWifiSettings() = openSettingsScreen(Settings.ACTION_WIFI_SETTINGS)
    fun openBluetoothSettings() = openSettingsScreen(Settings.ACTION_BLUETOOTH_SETTINGS)
    fun openDisplaySettings() = openSettingsScreen(Settings.ACTION_DISPLAY_SETTINGS)
    fun openSoundSettings() = openSettingsScreen(Settings.ACTION_SOUND_SETTINGS)
    fun openBatterySettings() = openSettingsScreen(Intent.ACTION_POWER_USAGE_SUMMARY)
    fun openLocationSettings() = openSettingsScreen(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
    fun openApplicationSettings() = openSettingsScreen(Settings.ACTION_APPLICATION_SETTINGS)
    fun openMainSettings() = openSettingsScreen(Settings.ACTION_SETTINGS)

    fun openCamera(): Result<Unit> = runCatching {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openDialer(phoneNumber: String): Result<Unit> = runCatching {
        val clean = phoneNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        val intent = Intent(Intent.ACTION_DIAL).apply {
            if (clean.isNotBlank()) data = Uri.parse("tel:$clean")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openUrl(url: String): Result<Unit> = runCatching {
        val finalUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openWebSearch(query: String): Result<String> = runCatching {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "https://duckduckgo.com/?q=$encoded"
        openUrl(url).getOrThrow()
        url
    }

    fun readDeviceSnapshot(): DeviceSnapshot {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val actMgr = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actMgr.getMemoryInfo(memInfo)

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.blockCountLong * stat.blockSizeLong
        val freeBytes = stat.availableBlocksLong * stat.blockSizeLong
        val gb = 1024.0 * 1024.0 * 1024.0

        return DeviceSnapshot(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE ?: "?",
            sdkInt = Build.VERSION.SDK_INT,
            batteryPercent = pct,
            isCharging = charging,
            batteryTempC = tempTenths / 10f,
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            totalStorageGb = totalBytes / gb,
            freeStorageGb = freeBytes / gb
        )
    }

    fun formatDeviceSummary(isPersian: Boolean): String {
        val s = readDeviceSnapshot()
        return if (isPersian) {
            buildString {
                appendLine("دستگاه: ${s.manufacturer} ${s.model}")
                appendLine("اندروید: ${s.androidVersion} (API ${s.sdkInt})")
                appendLine("باتری: ${if (s.batteryPercent >= 0) "${s.batteryPercent}%" else "نامشخص"} ${if (s.isCharging) "(در حال شارژ)" else ""}")
                appendLine("حافظه رم آزاد: ${s.availableRamMb} MB از ${s.totalRamMb} MB")
                append("فضای ذخیره‌سازی آزاد: %.1f GB از %.1f GB".format(s.freeStorageGb, s.totalStorageGb))
            }
        } else {
            buildString {
                appendLine("Device: ${s.manufacturer} ${s.model}")
                appendLine("Android: ${s.androidVersion} (API ${s.sdkInt})")
                appendLine("Battery: ${if (s.batteryPercent >= 0) "${s.batteryPercent}%" else "Unknown"} ${if (s.isCharging) "(Charging)" else ""}")
                appendLine("Available RAM: ${s.availableRamMb} MB / ${s.totalRamMb} MB")
                append("Free Storage: %.1f GB / %.1f GB".format(s.freeStorageGb, s.totalStorageGb))
            }
        }
    }
}
