package com.example.ai

import com.example.core.DateTimeUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class LocalShadowAi : AiProvider {
    override val kind: AiProviderKind = AiProviderKind.LOCAL_RULE
    override val displayName: String = "SHADOW Local Core"
    override val isLocal: Boolean = true

    override fun respondStream(request: AiRequest): Flow<AiStreamEvent> = flow {
        val text = buildLocalResponse(request)
        emit(AiStreamEvent.Delta(text))
        emit(AiStreamEvent.Completed(text, displayName))
    }

    private fun buildLocalResponse(req: AiRequest): String {
        val q = req.prompt.trim()
        val lower = q.lowercase()
        val isFa = if (DateTimeUtils.detectPersian(q)) true else req.languageCode == "fa"

        val memoryHint = if (req.memoryContext.isNotEmpty()) {
            if (isFa) "\n\n(حافظه مرتبط: ${req.memoryContext.first()})"
            else "\n\n(Relevant memory: ${req.memoryContext.first()})"
        } else ""

        // Summarize conversation request
        if (lower.contains("خلاصه") || lower.contains("summarize") || lower.contains("summary")) {
            val turns = req.history.takeLast(8)
            if (turns.isEmpty()) {
                return if (isFa) "گفت‌وگویی برای خلاصه‌سازی در این نشست وجود ندارد."
                else "There are no messages in this session to summarize yet."
            }
            val topics = turns.filter { it.isUser }.map { it.text.take(48) }
            return if (isFa) {
                "خلاصه محلی (${turns.size} پیام اخیر):\n" + topics.joinToString("\n") { "• $it" }
            } else {
                "Local summary (${turns.size} recent messages):\n" + topics.joinToString("\n") { "• $it" }
            }
        }

        // Greeting
        if (Regex("^(سلام|درود|hi|hello|hey|صبح بخیر|عصر بخیر|خوبی)[!؟?.\\s]*$", RegexOption.IGNORE_CASE).matches(q)) {
            return if (isFa) {
                "سلام! من ${req.assistantName} هستم (موتور آفلاین محلی فعال است). می‌تونم برنامه‌ها را باز کنم، یادآوری آفلاین بسازم، فایل‌ها را مدیریت کنم، کد تحلیل کنم یا درباره موضوعات فنی کمکت کنم.$memoryHint"
            } else {
                "Hello! I am ${req.assistantName} running on the local offline core. I can launch apps, schedule local reminders, manage SAF files, analyze code, and answer core technical questions.$memoryHint"
            }
        }

        // Identity / capabilities
        if (lower.contains("چی هستی") || lower.contains("کی هستی") || lower.contains("who are you") || lower.contains("capabilities") || lower.contains("قابلیت")) {
            return if (isFa) {
                """
                من ${req.assistantName} هستم — موتور هوشمند دستیار Shadow Assistant.
                • حالت آفلاین محلی: اجرا بدون اینترنت و بدون VPN برای دستورات، باز کردن برنامه‌ها، مدیریت فایل‌های مجاز، یادآوری و تحلیل کد.
                • حالت ابری اختیاری (Gemini): فقط با تأیید صریح شما و در صورت اتصال اینترنت فعال می‌شود.
                """.trimIndent()
            } else {
                """
                I am ${req.assistantName}, powering Shadow Assistant.
                • Local offline core: handles commands, app launches, scoped file actions, reminders, and static code analysis with zero VPN or cloud dependency.
                • Optional cloud mode (Gemini): activates only after your explicit approval when online.
                """.trimIndent()
            }
        }

        // Programming / technical topics
        if (lower.contains("پایتون") || lower.contains("python")) {
            return styleWrap(
                req.responseStyleId, isFa,
                short = if (isFa) "پایتون زبان برنامه‌نویسی خوانا و چندمنظوره برای اتوماسیون، هوش مصنوعی و توسعه وب است. می‌توانم همین الان یک اسکریپت پایتون در بخش کد بسازم." else "Python is a readable, versatile language used for automation, AI, and backend systems. I can create a starter script in Code Workspace right away.",
                detail = if (isFa) "در Shadow Assistant می‌توانی از دستور «یک پروژه پایتون ایجاد کن» استفاده کنی تا فایل واقعی ساخته و در محیط ایزوله محلی بررسی شود. برای توابع، از def نام_تابع(): و تورفتگی دقیق ۴ فاصله استفاده کن." else "Use the command \"create a python project\" to generate a real script and inspect it inside Code Workspace. Follow 4-space indentation and clear function boundaries with def."
            ) + memoryHint
        }
        if (lower.contains("kotlin") || lower.contains("کاتلین") || lower.contains("compose") || lower.contains("کامپوز")) {
            return styleWrap(
                req.responseStyleId, isFa,
                short = if (isFa) "کاتلین زبان اصلی توسعه اندروید مدرن است و با Jetpack Compose رابط کاربری اعلامی و واکنش‌گرا می‌سازد." else "Kotlin is the primary language for modern Android apps, paired with Jetpack Compose for declarative, reactive UI.",
                detail = if (isFa) "برای مدیریت وضعیت در Compose از ViewModel + StateFlow و collectAsStateWithLifecycle استفاده کن، و عملیات سنگین یا دیتابیس را همیشه با Coroutines از Main Thread جدا نگه دار." else "Combine ViewModel + StateFlow with collectAsStateWithLifecycle, and keep Room/file operations off the main thread using Kotlin Coroutines."
            ) + memoryHint
        }
        if (lower.contains("api") || lower.contains("rest") || lower.contains("json")) {
            return if (isFa) {
                "REST API روشی استاندارد برای تبادل داده (معمولاً با فرمت JSON) بین کلاینت و سرور است. کدهای مهم: 200 موفق، 400 درخواست نامعتبر، 401/403 عدم مجوز، 429 محدودیت نرخ و 500 خطای سرور. می‌توانی متن JSON را در بخش کد بررسی نحوی کنی.$memoryHint"
            } else {
                "REST APIs exchange structured data (commonly JSON) over HTTP. Key status codes: 200 OK, 400 Bad Request, 401/403 Auth failure, 429 Rate Limit, 500 Server Error. Paste JSON into Code Workspace to validate syntax offline.$memoryHint"
            }
        }
        if (lower.contains("offline") || lower.contains("آفلاین") || lower.contains("vpn")) {
            return if (isFa) {
                "هسته محلی Shadow Assistant بدون اینترنت و بدون VPN کار می‌کند: تفسیر دستورات، باز کردن برنامه‌ها، اطلاعات دستگاه، یادآوری‌ها، وظایف، یادداشت‌ها، مدیریت فایل‌های انتخابی و تحلیل استاتیک کد همگی محلی هستند. برای پاسخ‌های زبانی پیشرفته یا جست‌وجوی وب نیاز به اینترنت است.$memoryHint"
            } else {
                "The local core operates without internet or VPN: command planning, app launching, device telemetry, reminders, notes, tasks, SAF files, and static code analysis run locally. Open-ended cloud AI and web search require connectivity.$memoryHint"
            }
        }

        // Honest limitation notice
        return if (isFa) {
            "در حالت آفلاین محلی، پاسخ‌های بازِ گفت‌وگویی محدود به دانش پایه محلی هستند و مدل زبانی سنگین روی دستگاه نصب نشده است.\n" +
                "برای اجرای واقعی کارها می‌توانید دستوراتی مثل «تنظیمات را باز کن»، «یادآوری برای فردا»، «یک پروژه پایتون ایجاد کن» یا «اطلاعات دستگاه» بدهید؛ یا برای پاسخ‌های پیشرفته، ارائه‌دهنده Gemini را در بخش «ارائه‌دهنده هوش مصنوعی» فعال کنید.$memoryHint"
        } else {
            "In local offline mode, open-ended responses use lightweight local rules because no on-device LLM weights are installed yet.\n" +
                "You can run real local actions like \"open settings\", \"remind me tomorrow\", \"create a python project\", or \"device info\" — or enable Gemini Cloud in AI Providers when online.$memoryHint"
        }
    }

    private fun styleWrap(styleId: String, isFa: Boolean, short: String, detail: String): String {
        return when (styleId) {
            "short" -> short
            "steps" -> if (isFa) "$short\n۱. هدف را مشخص کن.\n۲. در فضای کد یا بخش کارها اجرا کن.\n۳. نتیجه و خطاها را بررسی کن."
            else "$short\n1. Define the target.\n2. Run it in Workspace or Autonomous Mode.\n3. Verify output and issues."
            else -> "$short\n\n$detail"
        }
    }
}
