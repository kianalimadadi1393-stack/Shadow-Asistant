package com.example

import com.example.action.ActionType
import com.example.action.CommandInterpreter
import com.example.action.EvaluationSuite
import com.example.data.local.AliasEntity
import com.example.system.CodeWorkspaceManager
import com.example.system.IssueSeverity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShadowCoreUnitTest {
    private val interpreter = CommandInterpreter()
    private val codeManager = CodeWorkspaceManager()

    @Test
    fun parsesPersianAndEnglishAppAndSettingsCommands() {
        val faSettings = interpreter.plan("تنظیمات وای‌فای را باز کن", isPersianDefault = true)
        assertEquals(ActionType.OPEN_SETTINGS, faSettings.steps.first().actionType)
        assertEquals("wifi", faSettings.steps.first().params["section"])

        val enApp = interpreter.plan("Open YouTube", isPersianDefault = false)
        assertEquals(ActionType.OPEN_APP, enApp.steps.first().actionType)
    }

    @Test
    fun expandsMultiStepAndCustomAliases() {
        val multi = interpreter.plan("یک پروژه پایتون ایجاد کن و سپس تحلیل فایل کد", isPersianDefault = true)
        assertTrue(multi.steps.size >= 2)

        val alias = AliasEntity(
            id = 1,
            triggerPhrase = "شروع کار",
            description = "Workflow",
            commandsCsv = "اطلاعات دستگاه|حالت مطالعه"
        )
        val expanded = interpreter.plan("شروع کار", isPersianDefault = true, aliases = listOf(alias))
        assertTrue(expanded.steps.size >= 2)
        assertEquals(ActionType.DEVICE_INFO, expanded.steps.first().actionType)
    }

    @Test
    fun gatesSensitiveAndBlockedOperations() {
        val delPlan = interpreter.plan("حذف فایل مهم", isPersianDefault = true)
        assertEquals(ActionType.DELETE_FILE, delPlan.steps.first().actionType)
        assertTrue(delPlan.steps.first().requiresConfirmation)

        val blocked = interpreter.plan("Run shell rm -rf /", isPersianDefault = false)
        assertEquals(ActionType.UNSUPPORTED, blocked.steps.first().actionType)
    }

    @Test
    fun codeAnalyzerAndSandboxWorkOffline() {
        val jsonReport = codeManager.analyze("broken.json", "{ \"a\": 1 ", isPersian = false)
        assertTrue(jsonReport.issues.any { it.severity == IssueSeverity.CRITICAL })

        val sandbox = codeManager.runSafeSandbox("x = 12\ny = 8\nprint(x * y)", isPersian = false)
        assertTrue(sandbox.isSuccess)
        assertEquals("96", sandbox.getOrNull())
    }

    @Test
    fun evaluationSuiteExecutesAccurately() {
        val result = EvaluationSuite(interpreter).runBenchmark()
        assertTrue("Expected >= 90% accuracy on fixed suite, got ${result.accuracyPercent}%", result.accuracyPercent >= 90f)
        assertTrue(result.totalCases >= 20)
    }
}
