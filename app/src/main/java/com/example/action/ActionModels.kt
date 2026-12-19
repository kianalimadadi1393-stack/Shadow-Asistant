package com.example.action

enum class ActionType(val id: String) {
    OPEN_APP("open_app"),
    LIST_APPS("list_apps"),
    OPEN_SETTINGS("open_settings"),
    DEVICE_INFO("device_info"),
    OPEN_CAMERA("open_camera"),
    OPEN_DIALER("open_dialer"),
    OPEN_BROWSER("open_browser"),
    WEB_SEARCH("web_search"),
    CREATE_REMINDER("create_reminder"),
    CREATE_TASK("create_task"),
    CREATE_NOTE("create_note"),
    BROWSE_FILES("browse_files"),
    ORGANIZE_FILES_PLAN("organize_files_plan"),
    DELETE_FILE("delete_file"),
    CREATE_PYTHON_PROJECT("create_python_project"),
    RUN_SAFE_CODE("run_safe_code"),
    ANALYZE_CODE("analyze_code"),
    OPEN_STUDY_MODE("open_study_mode"),
    START_FOCUS_TIMER("start_focus_timer"),
    CONVERSATION("conversation"),
    UNSUPPORTED("unsupported")
}

enum class RiskLevel(val labelFa: String, val labelEn: String) {
    LOW("کم‌خطر", "Low"),
    MEDIUM("متوسط", "Medium"),
    HIGH("نیازمند تأیید", "Approval Required"),
    CRITICAL("حساس", "Critical");

    fun label(isPersian: Boolean) = if (isPersian) labelFa else labelEn
}

enum class StepStatus {
    PENDING,
    RUNNING,
    AWAITING_CONFIRMATION,
    SUCCESS,
    FAILED,
    SKIPPED,
    CANCELLED
}

enum class PlanStatus {
    IDLE,
    PLANNING,
    RUNNING,
    PAUSED,
    AWAITING_CONFIRMATION,
    COMPLETED,
    PARTIAL_FAILURE,
    CANCELLED
}

data class ToolDefinition(
    val id: String,
    val actionType: ActionType,
    val nameFa: String,
    val nameEn: String,
    val descriptionFa: String,
    val descriptionEn: String,
    val requiredPermission: String?,
    val riskLevel: RiskLevel,
    val requiresConfirmation: Boolean,
    val worksOffline: Boolean
)

data class ActionStep(
    val id: String,
    val index: Int,
    val title: String,
    val toolId: String,
    val actionType: ActionType,
    val params: Map<String, String> = emptyMap(),
    val riskLevel: RiskLevel = RiskLevel.LOW,
    val requiresConfirmation: Boolean = false,
    val requiredPermission: String? = null,
    val status: StepStatus = StepStatus.PENDING,
    val resultMessage: String? = null,
    val errorDetails: String? = null,
    val recoveryHint: String? = null,
    val retries: Int = 0
)

data class ActionPlan(
    val id: String,
    val userGoal: String,
    val detectedIntent: String,
    val summary: String,
    val steps: List<ActionStep>,
    val status: PlanStatus = PlanStatus.IDLE,
    val activeStepIndex: Int = -1,
    val finalOutput: String? = null,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class SessionContext(
    val lastOpenedApp: String? = null,
    val lastSearchQuery: String? = null,
    val lastFileName: String? = null,
    val lastCodeFile: String? = null,
    val lastIntent: ActionType? = null
)
