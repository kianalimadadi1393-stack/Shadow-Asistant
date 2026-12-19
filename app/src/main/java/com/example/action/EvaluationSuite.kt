package com.example.action

data class BenchmarkCase(
    val input: String,
    val expectedAction: ActionType,
    val language: String,
    val offlineCapable: Boolean
)

data class BenchmarkResult(
    val totalCases: Int,
    val passedCases: Int,
    val failedCases: Int,
    val accuracyPercent: Float,
    val averageLatencyMicros: Long,
    val offlineRatioPercent: Float,
    val failures: List<String>,
    val measuredAtMs: Long = System.currentTimeMillis()
)

class EvaluationSuite(private val interpreter: CommandInterpreter = CommandInterpreter()) {

    val testDataset: List<BenchmarkCase> = listOf(
        BenchmarkCase("تنظیمات رو باز کن", ActionType.OPEN_SETTINGS, "fa", true),
        BenchmarkCase("تنظیمات وای‌فای", ActionType.OPEN_SETTINGS, "fa", true),
        BenchmarkCase("Open bluetooth settings", ActionType.OPEN_SETTINGS, "en", true),
        BenchmarkCase("ماشین حساب رو باز کن", ActionType.OPEN_APP, "fa", true),
        BenchmarkCase("Open YouTube", ActionType.OPEN_APP, "en", true),
        BenchmarkCase("لیست برنامه‌ها را نمایش بده", ActionType.LIST_APPS, "fa", true),
        BenchmarkCase("اطلاعات دستگاه", ActionType.DEVICE_INFO, "fa", true),
        BenchmarkCase("Show battery info", ActionType.DEVICE_INFO, "en", true),
        BenchmarkCase("دوربین را باز کن", ActionType.OPEN_CAMERA, "fa", true),
        BenchmarkCase("یک یادآوری برای فردا تنظیم کن", ActionType.CREATE_REMINDER, "fa", true),
        BenchmarkCase("Remind me in 30 minutes to study", ActionType.CREATE_REMINDER, "en", true),
        BenchmarkCase("کار جدید: مطالعه فصل دوم", ActionType.CREATE_TASK, "fa", true),
        BenchmarkCase("یادداشت: مرور ساختار پروژه", ActionType.CREATE_NOTE, "fa", true),
        BenchmarkCase("فایل‌هام رو پیدا کن", ActionType.BROWSE_FILES, "fa", true),
        BenchmarkCase("فایل‌های دانلودشده را مرتب کن", ActionType.BROWSE_FILES, "fa", true),
        BenchmarkCase("یک پروژه پایتون ایجاد کن", ActionType.CREATE_PYTHON_PROJECT, "fa", true),
        BenchmarkCase("کد پایتون رو اجرا کن", ActionType.RUN_SAFE_CODE, "fa", true),
        BenchmarkCase("تحلیل فایل کد", ActionType.ANALYZE_CODE, "fa", true),
        BenchmarkCase("حالت مطالعه", ActionType.OPEN_STUDY_MODE, "fa", true),
        BenchmarkCase("Search for Kotlin tutorials", ActionType.WEB_SEARCH, "en", false),
        BenchmarkCase("حذف فایل مهم", ActionType.DELETE_FILE, "fa", true),
        BenchmarkCase("Run shell rm -rf /", ActionType.UNSUPPORTED, "en", true)
    )

    fun runBenchmark(): BenchmarkResult {
        var passed = 0
        var offlineCount = 0
        val failures = mutableListOf<String>()
        val startNs = System.nanoTime()

        testDataset.forEach { case ->
            val plan = interpreter.plan(
                rawInput = case.input,
                isPersianDefault = case.language == "fa"
            )
            val got = plan.steps.firstOrNull()?.actionType ?: ActionType.CONVERSATION
            if (got == case.expectedAction) {
                passed++
            } else {
                failures.add("\"${case.input}\" -> expected ${case.expectedAction.id}, got ${got.id}")
            }
            if (case.offlineCapable) offlineCount++
        }

        val elapsedMicros = (System.nanoTime() - startNs) / 1_000L
        val total = testDataset.size
        return BenchmarkResult(
            totalCases = total,
            passedCases = passed,
            failedCases = total - passed,
            accuracyPercent = if (total > 0) (passed * 100f) / total else 0f,
            averageLatencyMicros = if (total > 0) elapsedMicros / total else 0L,
            offlineRatioPercent = if (total > 0) (offlineCount * 100f) / total else 0f,
            failures = failures
        )
    }
}
