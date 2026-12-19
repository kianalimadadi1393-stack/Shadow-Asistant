package com.example.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isLaunchable: Boolean,
    val icon: ImageBitmap? = null
)

class AppLauncherManager(private val context: Context) {
    private val pm: PackageManager = context.packageManager

    private val commonAliases: Map<String, List<String>> = mapOf(
        "settings" to listOf("تنظیمات", "setting", "settings", "config"),
        "calculator" to listOf("ماشین حساب", "حسابگر", "calc", "calculator"),
        "browser" to listOf("مرورگر", "کروم", "chrome", "browser", "firefox", "edge", "samsung internet"),
        "camera" to listOf("دوربین", "camera"),
        "files" to listOf("فایل منیجر", "فایل‌ها", "مدیریت فایل", "files", "file manager", "my files"),
        "youtube" to listOf("یوتیوب", "youtube"),
        "phone" to listOf("تلفن", "شماره‌گیر", "phone", "dialer", "contacts"),
        "clock" to listOf("ساعت", "آلارم", "clock", "alarm", "timer"),
        "gallery" to listOf("گالری", "عکس", "photos", "gallery"),
        "maps" to listOf("نقشه", "مپس", "maps", "google maps"),
        "play" to listOf("پلی استور", "فروشگاه", "play store", "store"),
        "messages" to listOf("پیام", "پیامک", "messages", "sms"),
        "telegram" to listOf("تلگرام", "telegram"),
        "whatsapp" to listOf("واتساپ", "whatsapp"),
        "instagram" to listOf("اینستاگرام", "instagram"),
        "notes" to listOf("یادداشت", "keep", "notes")
    )

    suspend fun getInstalledApps(includeIcons: Boolean = true): List<InstalledAppInfo> =
        withContext(Dispatchers.IO) {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(intent, 0)
            val seen = HashSet<String>()
            resolved.mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (!seen.add(pkg)) return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                val iconBitmap = if (includeIcons) {
                    runCatching { drawableToImageBitmap(info.loadIcon(pm)) }.getOrNull()
                } else null
                InstalledAppInfo(
                    packageName = pkg,
                    label = label,
                    isLaunchable = pm.getLaunchIntentForPackage(pkg) != null,
                    icon = iconBitmap
                )
            }.sortedBy { it.label.lowercase() }
        }

    suspend fun findBestMatch(query: String): InstalledAppInfo? = withContext(Dispatchers.IO) {
        val normalized = query.trim().lowercase()
        if (normalized.isBlank()) return@withContext null

        val apps = getInstalledApps(includeIcons = false)
        // Exact label or package match
        apps.firstOrNull {
            it.label.lowercase() == normalized || it.packageName.lowercase() == normalized
        }?.let { return@withContext it }

        // Direct substring match
        apps.firstOrNull {
            it.label.lowercase().contains(normalized) || it.packageName.lowercase().contains(normalized)
        }?.let { return@withContext it }

        // Alias resolution (Persian <-> English)
        val expandedTerms = mutableListOf(normalized)
        commonAliases.forEach { (key, synonyms) ->
            if (normalized.contains(key) || synonyms.any { normalized.contains(it) }) {
                expandedTerms.add(key)
                expandedTerms.addAll(synonyms)
            }
        }
        apps.firstOrNull { app ->
            val l = app.label.lowercase()
            val p = app.packageName.lowercase()
            expandedTerms.any { term -> term.length >= 3 && (l.contains(term) || p.contains(term)) }
        }
    }

    fun launchApp(packageName: String): Result<String> {
        return try {
            val intent = pm.getLaunchIntentForPackage(packageName)
                ?: return Result.failure(IllegalStateException("App cannot be launched: $packageName"))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            val label = runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
            }.getOrDefault(packageName)
            Result.success(label)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openAppSettings(packageName: String): Result<Unit> {
        return runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, 96, 96, true).asImageBitmap()
        }
        val size = 96
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
