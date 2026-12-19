package com.example.system

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

data class PermissionStatusItem(
    val id: String,
    val titleFa: String,
    val titleEn: String,
    val purposeFa: String,
    val purposeEn: String,
    val featureFa: String,
    val featureEn: String,
    val isGranted: Boolean,
    val isOptional: Boolean
)

class SecurityPermissionManager(private val context: Context) {

    fun getPermissionSnapshot(hasSafFolder: Boolean): List<PermissionStatusItem> {
        val micGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

        val accessibilityEnabled = !Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).isNullOrBlank() && Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )?.contains(context.packageName) == true

        return listOf(
            PermissionStatusItem(
                id = "mic",
                titleFa = "دسترسی میکروفون",
                titleEn = "Microphone Access",
                purposeFa = "فقط زمانی که کاربر دکمه میکروفون را لمس کند برای تبدیل گفتار به متن فعال می‌شود.",
                purposeEn = "Used strictly on user activation for speech-to-text input. Never records silently.",
                featureFa = "دستیار صوتی",
                featureEn = "Voice Assistant",
                isGranted = micGranted,
                isOptional = true
            ),
            PermissionStatusItem(
                id = "notifications",
                titleFa = "دسترسی اعلان‌ها",
                titleEn = "Notifications",
                purposeFa = "برای نمایش یادآوری‌های آفلاین زمان‌بندی‌شده توسط کاربر.",
                purposeEn = "Delivers local offline reminders scheduled by you.",
                featureFa = "یادآوری‌ها",
                featureEn = "Reminders",
                isGranted = notifGranted,
                isOptional = true
            ),
            PermissionStatusItem(
                id = "saf",
                titleFa = "دسترسی پوشه انتخابی (SAF)",
                titleEn = "Selected Folder Access (SAF)",
                purposeFa = "به‌جای دسترسی کامل به حافظه، فقط پوشه‌ای را که شما انتخاب کنید باز می‌کند.",
                purposeEn = "Grants scoped access only to folders you explicitly pick via Android Storage Access Framework.",
                featureFa = "مدیریت فایل و کد",
                featureEn = "Files & Code Workspace",
                isGranted = hasSafFolder,
                isOptional = true
            ),
            PermissionStatusItem(
                id = "accessibility",
                titleFa = "سرویس دسترس‌پذیری (اختیاری)",
                titleEn = "Accessibility Service (Optional)",
                purposeFa = "در این نسخه هیچ سرویس دسترس‌پذیری خودکار فعال نیست تا حریم خصوصی کامل حفظ شود.",
                purposeEn = "Not active or required in this build to preserve full user control and privacy.",
                featureFa = "عدم نیاز در این نسخه",
                featureEn = "Unused in this release",
                isGranted = accessibilityEnabled,
                isOptional = true
            )
        )
    }

    fun openAppDetailsSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openNotificationSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun openAccessibilitySettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
