package com.example.core

import androidx.compose.runtime.Immutable

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    PERSIAN("fa", true),
    ENGLISH("en", false);

    companion object {
        fun fromCode(code: String): AppLanguage =
            if (code.equals("en", ignoreCase = true)) ENGLISH else PERSIAN
    }
}

enum class ResponseStyle(val id: String, val titleFa: String, val titleEn: String) {
    SHORT("short", "کوتاه و دقیق", "Concise"),
    DETAILED("detailed", "توضیح کامل", "Detailed"),
    STEP_BY_STEP("steps", "گام‌به‌گام", "Step-by-step"),
    TECHNICAL("technical", "فنی و مهندسی", "Technical"),
    EDUCATIONAL("educational", "آموزشی", "Educational");

    fun label(isPersian: Boolean): String = if (isPersian) titleFa else titleEn

    companion object {
        fun fromId(id: String): ResponseStyle =
            entries.firstOrNull { it.id == id } ?: SHORT
    }
}

@Immutable
data class ShadowStrings(
    val isPersian: Boolean
) {
    fun pick(fa: String, en: String): String = if (isPersian) fa else en

    val navHome get() = pick("خانه", "Home")
    val navApps get() = pick("برنامه‌ها", "Apps")
    val navFiles get() = pick("فایل‌ها", "Files")
    val navTasks get() = pick("کارها", "Autonomous")
    val navMore get() = pick("بیشتر", "More")

    val statusReady get() = pick("آماده اجرا", "Ready")
    val statusListening get() = pick("در حال گوش دادن...", "Listening...")
    val statusProcessing get() = pick("در حال تحلیل و برنامه‌ریزی...", "Analyzing & planning...")
    val statusSpeaking get() = pick("در حال پاسخ صوتی...", "Speaking...")
    val statusExecuting get() = pick("در حال اجرای مراحل...", "Executing plan...")
    val statusAwaitingConfirm get() = pick("منتظر تأیید شما", "Awaiting confirmation")

    val offlineBadge get() = pick("آفلاین محلی", "Local Offline")
    val onlineLocalBadge get() = pick("آنلاین • هسته محلی", "Online • Local Core")
    val cloudActiveBadge get() = pick("Gemini فعال", "Gemini Active")

    val commandPlaceholder get() = pick("هدفت رو بگو یا بنویس...", "Describe your goal or command...")
    val cancel get() = pick("لغو", "Cancel")
    val confirm get() = pick("تأیید", "Confirm")
    val close get() = pick("بستن", "Close")
    val save get() = pick("ذخیره", "Save")
    val delete get() = pick("حذف", "Delete")
    val edit get() = pick("ویرایش", "Edit")
    val open get() = pick("باز کردن", "Open")
    val retry get() = pick("تلاش مجدد", "Retry")
    val back get() = pick("بازگشت", "Back")
    val clear get() = pick("پاک‌سازی", "Clear")
    val search get() = pick("جست‌وجو...", "Search...")
}
