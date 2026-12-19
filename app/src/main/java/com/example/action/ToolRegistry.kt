package com.example.action

class ToolRegistry {
    private val tools: List<ToolDefinition> = listOf(
        ToolDefinition(
            id = "android_intent_app",
            actionType = ActionType.OPEN_APP,
            nameFa = "اجراکننده برنامه",
            nameEn = "Android Intent Manager",
            descriptionFa = "باز کردن برنامه‌های نصب‌شده با Intent صریح",
            descriptionEn = "Launch installed apps using explicit Android intents",
            requiredPermission = null,
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false,
            worksOffline = true
        ),
        ToolDefinition(
            id = "app_discovery",
            actionType = ActionType.LIST_APPS,
            nameFa = "کاوشگر برنامه‌ها",
            nameEn = "App Discovery",
            descriptionFa = "نمایش فهرست برنامه‌های قابل اجرا",
            descriptionEn = "List launchable apps permitted by manifest queries",
            requiredPermission = null,
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false,
            worksOffline = true
        ),
        ToolDefinition(
            id = "android_settings",
            actionType = ActionType.OPEN_SETTINGS,
            nameFa = "مدیر تنظیمات سیستم",
            nameEn = "Settings Navigator",
            descriptionFa = "باز کردن صفحه تنظیمات مربوطه بدون تغییر مخفی",
            descriptionEn = "Open Android system settings screens safely",
            requiredPermission = null,
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false,
            worksOffline = true
        ),
        ToolDefinition(
            id = "device_telemetry",
            actionType = ActionType.DEVICE_INFO,
            nameFa = "اطلاعات دستگاه",
            nameEn = "Device Telemetry",
            descriptionFa = "خواندن باتری، رم و فضای ذخیره‌سازی واقعی",
            descriptionEn = "Read live battery, RAM, storage, and build info",
            requiredPermission = null,
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false,
            worksOffline = true
        ),
        ToolDefinition(
            id = "camera_intent",
            actionType = ActionType.OPEN_CAMERA,
            nameFa = "دوربین سیستم",
            nameEn = "Camera Intent",
            descriptionFa = "باز کردن دوربین پیش‌فرض اندروید",
            descriptionEn = "Launch the system camera app via standard intent",
            requiredPermission = null,
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false,
            worksOffline = true
        ),
        ToolDefinition(
            id = "dialer_intent",
            actionType = ActionType.OPEN_DIALER,
            nameFa = "شماره‌گیر امن",
            nameEn = "Safe Dialer Intent",
            descriptionFa = "آماده‌سازی شماره برای بررسی کاربر (بدون تماس خودکار)",
            descriptionEn = "Prepare number in system dialer for review without calling",
            requiredPermission = null,
            riskLevel = RiskLevel.HIGH,
            requiresConfirmation = true,
            worksOffline = true
        ),
        ToolDefinition(
            id = "web_search_connector",
            actionType = ActionType.WEB_SEARCH,
            nameFa = "رابط جست‌وجوی وب",
            nameEn = "Browser/Search Connector",
            descriptionFa = "باز کردن جست‌وجوی وب در صورت اتصال اینترنت",
            descriptionEn = "Launch web search when network connectivity is available",
            requiredPermission = "INTERNET",
            riskLevel = RiskLevel.MEDIUM,
            requiresConfirmation = false,
            worksOffline = false
        ),
        ToolDefinition(
            id = "reminder_manager",
            actionType = ActionType.CREATE_REMINDER,
            nameFa = "مدیر یادآوری‌ها",
            nameEn = "Reminder Manager",
            descriptionFa = "ثبت و زمان‌بندی اعلان آفلاین محلی",
            descriptionEn = "Schedule offline local reminders and notifications",
            requiredPermission = "POST_NOTIFICATIONS",
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false,
            worksOffline = true
        ),
        ToolDefinition(
            id = "workspace_task_manager",
            actionType = ActionType.CREATE_TASK,
            nameFa = "مدیر وظایف",
            nameEn = "Task Workspace",
            descriptionFa = "ایجاد کار جدید در پایگاه داده محلی",
            descriptionEn = "Add a new task to local Room workspace",
            requiredPermission = null,
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false,
            worksOffline = true
        ),
        ToolDefinition(
            id = "workspace_note_manager",
            actionType = ActionType.CREATE_NOTE,
            nameFa = "مدیر یادداشت‌ها",
            nameEn = "Notes Workspace",
            descriptionFa = "ذخیره یادداشت در حافظه محلی",
            descriptionEn = "Save a local note inside Shadow workspace",
            requiredPermission = null,
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false,
            worksOffline = true
        ),
        ToolDefinition(
            id = "file_ops_manager",
            actionType = ActionType.BROWSE_FILES,
            nameFa = "مدیر فایل‌های SAF",
            nameEn = "File Operations Manager",
            descriptionFa = "مرور و جست‌وجوی پوشه‌های انتخاب‌شده توسط کاربر",
            descriptionEn = "Browse and search user-authorized SAF folders",
            requiredPermission = "SAF_FOLDER",
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false,
            worksOffline = true
        ),
        ToolDefinition(
            id = "file_organize_tool",
            actionType = ActionType.ORGANIZE_FILES_PLAN,
            nameFa = "سازمان‌دهی فایل‌ها",
            nameEn = "File Organizer",
            descriptionFa = "ساخت پوشه‌های دسته‌بندی و بررسی فایل‌های انتخابی",
            descriptionEn = "Inspect selected folder and prepare category folders safely",
            requiredPermission = "SAF_FOLDER",
            riskLevel = RiskLevel.HIGH,
            requiresConfirmation = true,
            worksOffline = true
        ),
        ToolDefinition(
            id = "file_delete_guard",
            actionType = ActionType.DELETE_FILE,
            nameFa = "حذف محافظت‌شده فایل",
            nameEn = "Protected Delete Tool",
            descriptionFa = "حذف دائمی فقط پس از تأیید صریح کاربر",
            descriptionEn = "Permanent deletion strictly after explicit user confirmation",
            requiredPermission = "SAF_FOLDER",
            riskLevel = RiskLevel.CRITICAL,
            requiresConfirmation = true,
            worksOffline = true
        ),
        ToolDefinition(
            id = "code_workspace",
            actionType = ActionType.CREATE_PYTHON_PROJECT,
            nameFa = "فضای کدنویسی",
            nameEn = "Code Workspace",
            descriptionFa = "ساخت اسکریپت، تحلیل استاتیک و بررسی ساختار پروژه",
            descriptionEn = "Generate scripts, analyze code structure, and inspect issues",
            requiredPermission = null,
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false,
            worksOffline = true
        ),
        ToolDefinition(
            id = "safe_code_sandbox",
            actionType = ActionType.RUN_SAFE_CODE,
            nameFa = "محیط ایزوله کد",
            nameEn = "Safe Code Sandbox",
            descriptionFa = "اجرای امن عبارات و محاسبات بدون دسترسی شل",
            descriptionEn = "Evaluate simple Python-like expressions with no shell access",
            requiredPermission = null,
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false,
            worksOffline = true
        ),
        ToolDefinition(
            id = "shadow_ai_chat",
            actionType = ActionType.CONVERSATION,
            nameFa = "موتور SHADOW AI",
            nameEn = "SHADOW AI Engine",
            descriptionFa = "پاسخ‌گویی محلی آفلاین یا Gemini ابری (با تأیید کاربر)",
            descriptionEn = "Offline local rule engine or opt-in Gemini cloud provider",
            requiredPermission = null,
            riskLevel = RiskLevel.LOW,
            requiresConfirmation = false,
            worksOffline = true
        )
    )

    fun allTools(): List<ToolDefinition> = tools

    fun findByAction(type: ActionType): ToolDefinition {
        return tools.firstOrNull { it.actionType == type } ?: tools.last()
    }

    fun findById(id: String): ToolDefinition? = tools.firstOrNull { it.id == id }
}
