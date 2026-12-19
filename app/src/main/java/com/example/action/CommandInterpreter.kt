package com.example.action

import com.example.core.DateTimeUtils
import com.example.data.local.AliasEntity
import java.util.UUID

class CommandInterpreter(
    private val registry: ToolRegistry = ToolRegistry()
) {
    fun plan(
        rawInput: String,
        isPersianDefault: Boolean,
        context: SessionContext = SessionContext(),
        aliases: List<AliasEntity> = emptyList()
    ): ActionPlan {
        val input = rawInput.trim()
        val lower = input.lowercase()
        val isFa = if (DateTimeUtils.detectPersian(input)) true else isPersianDefault

        // Expand custom user-defined alias (prevents circular loops by single-pass expansion)
        val matchedAlias = aliases.firstOrNull {
            it.triggerPhrase.trim().equals(input, ignoreCase = true)
        }
        if (matchedAlias != null) {
            val subCommands = matchedAlias.commandsCsv.split("|").map { it.trim() }.filter { it.isNotBlank() }.take(6)
            val expandedSteps = subCommands.flatMap { sub ->
                planSingle(sub, isFa, context)
            }.mapIndexed { idx, step -> step.copy(id = UUID.randomUUID().toString(), index = idx) }
            return ActionPlan(
                id = UUID.randomUUID().toString(),
                userGoal = input,
                detectedIntent = "CUSTOM_ALIAS:${matchedAlias.triggerPhrase}",
                summary = if (isFa) "اجرای دستور سفارشی «${matchedAlias.triggerPhrase}» (${expandedSteps.size} مرحله)"
                else "Running custom alias \"${matchedAlias.triggerPhrase}\" (${expandedSteps.size} steps)",
                steps = expandedSteps
            )
        }

        // Split multi-step commands joined by "و سپس", "بعد", "and then", "then"
        val segments = splitMultiStep(input)
        val steps = if (segments.size > 1) {
            segments.flatMap { seg -> planSingle(seg, isFa, context) }
        } else {
            planSingle(input, isFa, context)
        }.mapIndexed { idx, step -> step.copy(id = UUID.randomUUID().toString(), index = idx) }

        val primaryIntent = steps.firstOrNull()?.actionType?.id ?: ActionType.CONVERSATION.id
        return ActionPlan(
            id = UUID.randomUUID().toString(),
            userGoal = input,
            detectedIntent = primaryIntent,
            summary = if (isFa) "${steps.size} مرحله برای درخواست شما برنامه‌ریزی شد."
            else "${steps.size} step(s) planned for your request.",
            steps = steps
        )
    }

    private fun splitMultiStep(input: String): List<String> {
        val delimiter = Regex("\\s+(?:و\\s*سپس|و\\s*بعد|بعدش|و\\s*همینطور|and\\s+then|then)\\s+", RegexOption.IGNORE_CASE)
        val parts = input.split(delimiter).map { it.trim() }.filter { it.length >= 2 }
        return if (parts.size in 2..5) parts else listOf(input)
    }

    private fun planSingle(input: String, isFa: Boolean, context: SessionContext): List<ActionStep> {
        val lower = input.lowercase().trim()

        // 1. Unsupported / blocked security requests (honest guardrails)
        if (lower.contains("پاسورد") || lower.contains("رمز عبور") || lower.contains("hack") ||
            lower.contains("bypass") || lower.contains("shell") || lower.contains("rm -rf") ||
            lower.contains("خرید کن") || lower.contains("پرداخت کن") || lower.contains("pay now") ||
            lower.contains("send whatsapp") || lower.contains("پیامک بفرست")
        ) {
            return listOf(
                step(
                    title = if (isFa) "بررسی محدودیت امنیتی" else "Security boundary check",
                    type = ActionType.UNSUPPORTED,
                    params = mapOf(
                        "reason" to if (isFa) {
                            "این درخواست به دلیل سیاست امنیتی اندروید یا نیاز به تأیید مستقیم کاربر در برنامه مبدأ، به‌صورت خودکار اجرا نمی‌شود."
                        } else {
                            "Blocked by Shadow safety policy: sensitive payments, hidden messaging, arbitrary shell commands, or credential access cannot run autonomously."
                        }
                    )
                )
            )
        }

        // 2. Delete file request (strictly requires explicit confirmation)
        if ((lower.contains("حذف") || lower.contains("پاک کن") || lower.contains("delete")) &&
            (lower.contains("فایل") || lower.contains("file"))
        ) {
            return listOf(
                step(
                    title = if (isFa) "حذف محافظت‌شده فایل" else "Protected file deletion",
                    type = ActionType.DELETE_FILE,
                    params = mapOf("target" to input)
                )
            )
        }

        // 3. Organize downloads / files
        if ((lower.contains("مرتب") || lower.contains("organize") || lower.contains("sort")) &&
            (lower.contains("فایل") || lower.contains("دانلود") || lower.contains("download") || lower.contains("file"))
        ) {
            return listOf(
                step(
                    title = if (isFa) "اسکن پوشه انتخاب‌شده" else "Scan authorized folder",
                    type = ActionType.BROWSE_FILES,
                    params = mapOf("mode" to "scan")
                ),
                step(
                    title = if (isFa) "ساخت پوشه‌های دسته‌بندی (با تأیید)" else "Create category folders (with approval)",
                    type = ActionType.ORGANIZE_FILES_PLAN,
                    params = mapOf("categories" to "Documents,Images,Code,Media")
                )
            )
        }

        // 4. Create Python project / script
        if ((lower.contains("پایتون") || lower.contains("python")) &&
            (lower.contains("پروژه") || lower.contains("اسکریپت") || lower.contains("فایل") ||
                lower.contains("بنویس") || lower.contains("بساز") || lower.contains("ایجاد") ||
                lower.contains("create") || lower.contains("project") || lower.contains("script"))
        ) {
            return listOf(
                step(
                    title = if (isFa) "ساخت فایل اسکریپت پایتون" else "Generate Python script",
                    type = ActionType.CREATE_PYTHON_PROJECT,
                    params = mapOf("topic" to input)
                ),
                step(
                    title = if (isFa) "تحلیل ساختار و خطاهای کد" else "Analyze code structure & issues",
                    type = ActionType.ANALYZE_CODE,
                    params = mapOf("source" to "generated")
                )
            )
        }

        // 5. Run code request
        if (lower.contains("اجرا") && (lower.contains("کد") || lower.contains("پایتون")) ||
            (lower.contains("run") && (lower.contains("code") || lower.contains("python")))
        ) {
            return listOf(
                step(
                    title = if (isFa) "باز کردن محیط ایزوله و اجرای کد" else "Run code in local safe sandbox",
                    type = ActionType.RUN_SAFE_CODE,
                    params = mapOf("code" to extractInlineCode(input))
                )
            )
        }

        // 6. Analyze code / file request
        if ((lower.contains("تحلیل") || lower.contains("بررسی") || lower.contains("analyze") || lower.contains("debug") || lower.contains("خطای")) &&
            (lower.contains("کد") || lower.contains("فایل") || lower.contains("پروژه") || lower.contains("code") || lower.contains("file"))
        ) {
            return listOf(
                step(
                    title = if (isFa) "تحلیل استاتیک کد و تولید گزارش" else "Run static code analysis & report",
                    type = ActionType.ANALYZE_CODE,
                    params = mapOf("source" to "workspace")
                )
            )
        }

        // 7. Create Reminder
        if (lower.contains("یادآوری") || lower.contains("یادم بنداز") || lower.contains("remind")) {
            val delayMs = parseReminderDelayMs(lower)
            val title = cleanReminderTitle(input)
            return listOf(
                step(
                    title = if (isFa) "ثبت یادآوری محلی: $title" else "Schedule reminder: $title",
                    type = ActionType.CREATE_REMINDER,
                    params = mapOf("title" to title, "delayMs" to delayMs.toString())
                )
            )
        }

        // 8. Create Task
        if (lower.startsWith("کار جدید") || lower.startsWith("تسک") || lower.startsWith("add task") ||
            lower.contains("وظیفه اضافه") || lower.startsWith("todo ")
        ) {
            val title = input.replace(Regex("^(کار جدید|تسک|وظیفه|add task|todo)[:\\s-]*", RegexOption.IGNORE_CASE), "").trim()
                .ifBlank { input }
            return listOf(
                step(
                    title = if (isFa) "افزودن وظیفه: $title" else "Create task: $title",
                    type = ActionType.CREATE_TASK,
                    params = mapOf("title" to title)
                )
            )
        }

        // 9. Create Note
        if (lower.startsWith("یادداشت") || lower.startsWith("نوت") || lower.startsWith("note:") || lower.startsWith("save note")) {
            val body = input.replace(Regex("^(یادداشت کن|یادداشت|نوت|save note|note)[:\\s-]*", RegexOption.IGNORE_CASE), "").trim()
                .ifBlank { input }
            return listOf(
                step(
                    title = if (isFa) "ذخیره یادداشت محلی" else "Save local note",
                    type = ActionType.CREATE_NOTE,
                    params = mapOf("title" to body.take(36), "content" to body)
                )
            )
        }

        // 10. Study & Focus modes
        if (lower.contains("حالت مطالعه") || lower.contains("study mode") || lower.contains("شروع مطالعه")) {
            return listOf(
                step(
                    title = if (isFa) "باز کردن داشبورد مطالعه" else "Open Study Dashboard",
                    type = ActionType.OPEN_STUDY_MODE
                ),
                step(
                    title = if (isFa) "آماده‌سازی تایمر تمرکز ۲۵ دقیقه‌ای" else "Start 25-minute focus timer",
                    type = ActionType.START_FOCUS_TIMER,
                    params = mapOf("minutes" to "25")
                )
            )
        }
        if (lower.contains("تایمر") || lower.contains("تمرکز") || lower.contains("focus timer") || lower.contains("pomodoro")) {
            val mins = Regex("(\\d{1,3})").find(input)?.groupValues?.get(1) ?: "25"
            return listOf(
                step(
                    title = if (isFa) "شروع تایمر تمرکز ($mins دقیقه)" else "Start focus timer ($mins min)",
                    type = ActionType.START_FOCUS_TIMER,
                    params = mapOf("minutes" to mins)
                )
            )
        }

        // 11. Settings shortcuts (specific)
        val settingsKey = detectSettingsKey(lower)
        if (settingsKey != null) {
            return listOf(
                step(
                    title = if (isFa) "باز کردن تنظیمات $settingsKey" else "Open $settingsKey settings",
                    type = ActionType.OPEN_SETTINGS,
                    params = mapOf("section" to settingsKey)
                )
            )
        }

        // 12. Device & Battery Info
        if (lower.contains("باتری") || lower.contains("اطلاعات دستگاه") || lower.contains("مشخصات گوشی") ||
            lower.contains("حافظه گوشی") || lower.contains("battery") || lower.contains("device info") ||
            lower.contains("system info") || lower.contains("ram")
        ) {
            return listOf(
                step(
                    title = if (isFa) "خواندن وضعیت واقعی دستگاه و باتری" else "Read live device & battery info",
                    type = ActionType.DEVICE_INFO
                )
            )
        }

        // 13. Find / browse files
        if (lower.contains("فایل") || lower.contains("file manager") || lower.contains("my files") ||
            lower.contains("مدیریت فایل") || lower.contains("پوشه")
        ) {
            return listOf(
                step(
                    title = if (isFa) "باز کردن و جست‌وجوی فایل‌های انتخابی" else "Open authorized file browser",
                    type = ActionType.BROWSE_FILES
                )
            )
        }

        // 14. List installed apps
        if ((lower.contains("نمایش") || lower.contains("لیست") || lower.contains("show") || lower.contains("list")) &&
            (lower.contains("برنامه") || lower.contains("اپ") || lower.contains("apps"))
        ) {
            return listOf(
                step(
                    title = if (isFa) "نمایش برنامه‌های نصب‌شده" else "Show installed applications",
                    type = ActionType.LIST_APPS
                )
            )
        }

        // 15. Camera
        if (lower.contains("دوربین") || lower.contains("camera") || lower.contains("عکس بگیر")) {
            return listOf(
                step(
                    title = if (isFa) "باز کردن دوربین سیستم" else "Open system camera",
                    type = ActionType.OPEN_CAMERA
                )
            )
        }

        // 16. Dialer
        if (lower.contains("شماره‌گیر") || lower.contains("زنگ بزن") || lower.contains("تماس بگیر") ||
            lower.contains("call ") || lower.contains("dial ")
        ) {
            val phone = Regex("[+\\d][\\d\\s-]{4,}").find(input)?.value.orEmpty()
            return listOf(
                step(
                    title = if (isFa) "آماده‌سازی شماره در شماره‌گیر" else "Open dialer for review",
                    type = ActionType.OPEN_DIALER,
                    params = mapOf("number" to phone)
                )
            )
        }

        // 17. Web search & contextual follow-up
        if (lower.contains("جستجو") || lower.contains("جست‌وجو") || lower.contains("سرچ") ||
            lower.contains("تحقیق") || lower.contains("search") || lower.contains("research") ||
            lower.contains("google ")
        ) {
            val query = input
                .replace(Regex("(الان|حالا|درباره|در مورد|برام|توی اینترنت|در وب|جستجو کن|جست‌وجو کن|جستجو|جست‌وجو|سرچ کن|سرچ|تحقیق کن|تحقیق|و نتیجه را آماده کن|now|search for|search|research|google|for me)", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { context.lastSearchQuery ?: input }
            return listOf(
                step(
                    title = if (isFa) "جست‌وجوی وب برای: $query" else "Web search: $query",
                    type = ActionType.WEB_SEARCH,
                    params = mapOf("query" to query)
                )
            )
        }

        // 18. Open installed app
        if (lower.contains("باز کن") || lower.startsWith("باز ") || lower.startsWith("open ") ||
            lower.startsWith("launch ") || lower.contains("اجرا کن برنامه")
        ) {
            val appQuery = input
                .replace(Regex("(برنامه|اپلیکیشن|اپ|موردنظرم|رو|را|باز کن|باز|open|launch|the|my|app)", RegexOption.IGNORE_CASE), "")
                .trim()
            if (appQuery.isBlank() || appQuery.equals("برنامه", true)) {
                return listOf(
                    step(
                        title = if (isFa) "نمایش فهرست برنامه‌ها برای انتخاب" else "List installed apps to launch",
                        type = ActionType.LIST_APPS
                    )
                )
            }
            if (appQuery.contains("مرورگر") || appQuery.contains("browser") || appQuery.contains("chrome")) {
                return listOf(
                    step(
                        title = if (isFa) "باز کردن مرورگر پیش‌فرض" else "Open default browser",
                        type = ActionType.OPEN_BROWSER,
                        params = mapOf("app" to appQuery)
                    )
                )
            }
            return listOf(
                step(
                    title = if (isFa) "پیدا کردن و باز کردن «$appQuery»" else "Find & open \"$appQuery\"",
                    type = ActionType.OPEN_APP,
                    params = mapOf("query" to appQuery)
                )
            )
        }

        // Default: route cleanly to SHADOW AI conversation engine (not falsely treated as an executed action!)
        return listOf(
            step(
                title = if (isFa) "پاسخ‌گویی با SHADOW AI" else "Respond via SHADOW AI",
                type = ActionType.CONVERSATION,
                params = mapOf("prompt" to input)
            )
        )
    }

    private fun detectSettingsKey(lower: String): String? = when {
        lower.contains("وای‌فای") || lower.contains("وای فای") || lower.contains("wifi") || lower.contains("wi-fi") -> "wifi"
        lower.contains("بلوتوث") || lower.contains("bluetooth") -> "bluetooth"
        lower.contains("صفحه نمایش") || lower.contains("نور صفحه") || lower.contains("display") -> "display"
        lower.contains("صدا") || lower.contains("sound") || lower.contains("volume") -> "sound"
        lower.contains("تنظیمات باتری") || lower.contains("battery settings") -> "battery"
        lower.contains("مکان") || lower.contains("موقعیت") || lower.contains("location") || lower.contains("gps") -> "location"
        lower.contains("تنظیمات برنامه") || lower.contains("app settings") -> "apps"
        lower.contains("تنظیمات") || lower.contains("settings") -> "main"
        else -> null
    }

    private fun parseReminderDelayMs(lower: String): Long {
        val minuteMatch = Regex("(\\d+)\\s*(دقیقه|min|minute)").find(lower)
        if (minuteMatch != null) return minuteMatch.groupValues[1].toLong() * 60_000L

        val hourMatch = Regex("(\\d+)\\s*(ساعت|hour|hr)").find(lower)
        if (hourMatch != null) return hourMatch.groupValues[1].toLong() * 3_600_000L

        if (lower.contains("فردا") || lower.contains("tomorrow")) return 24L * 3_600_000L
        if (lower.contains("امشب") || lower.contains("tonight")) return 4L * 3_600_000L
        return 3_600_000L // default 1 hour from now
    }

    private fun cleanReminderTitle(input: String): String {
        return input.replace(
            Regex("(یک\\s+)?(یادآوری|یادم بنداز|remind me|reminder)( برای| که| to| in)?", RegexOption.IGNORE_CASE),
            ""
        ).trim().take(60).ifBlank { "Shadow Reminder" }
    }

    private fun extractInlineCode(input: String): String {
        val quoted = Regex("`([^`]+)`").find(input)?.groupValues?.get(1)
        if (!quoted.isNullOrBlank()) return quoted
        return "x = 12\ny = 8\nprint(x + y)"
    }

    private fun step(
        title: String,
        type: ActionType,
        params: Map<String, String> = emptyMap()
    ): ActionStep {
        val tool = registry.findByAction(type)
        return ActionStep(
            id = UUID.randomUUID().toString(),
            index = 0,
            title = title,
            toolId = tool.id,
            actionType = type,
            params = params,
            riskLevel = tool.riskLevel,
            requiresConfirmation = tool.requiresConfirmation,
            requiredPermission = tool.requiredPermission
        )
    }
}
