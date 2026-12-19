package com.example.system

import org.json.JSONArray
import org.json.JSONObject

enum class IssueSeverity(val labelFa: String, val labelEn: String) {
    CRITICAL("بحرانی", "Critical"),
    HIGH("بالا", "High"),
    MEDIUM("متوسط", "Medium"),
    LOW("کم", "Low"),
    INFO("اطلاع‌رسانی", "Informational");

    fun label(isPersian: Boolean) = if (isPersian) labelFa else labelEn
}

data class CodeIssue(
    val severity: IssueSeverity,
    val line: Int?,
    val title: String,
    val detail: String,
    val isConfirmedError: Boolean
)

data class CodeAnalysisReport(
    val fileName: String,
    val language: String,
    val lineCount: Int,
    val nonEmptyLines: Int,
    val functionCount: Int,
    val duplicateLinesCount: Int,
    val dependencies: List<String>,
    val issues: List<CodeIssue>,
    val summary: String
)

class CodeWorkspaceManager {

    fun detectLanguage(fileName: String, code: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "py" -> "Python"
            "kt", "kts" -> "Kotlin"
            "js", "mjs", "jsx" -> "JavaScript"
            "html", "htm" -> "HTML"
            "css" -> "CSS"
            "dart" -> "Dart"
            "json" -> "JSON"
            "sql" -> "SQL"
            else -> when {
                code.trimStart().startsWith("{") || code.trimStart().startsWith("[") -> "JSON"
                code.contains("def ") && code.contains(":") -> "Python"
                code.contains("fun ") && code.contains("val ") -> "Kotlin"
                code.contains("<html", ignoreCase = true) || code.contains("<!DOCTYPE", ignoreCase = true) -> "HTML"
                code.contains("SELECT ", ignoreCase = true) && code.contains("FROM ", ignoreCase = true) -> "SQL"
                code.contains("void main(") && code.contains("Widget") -> "Dart"
                code.contains("function ") || code.contains("const ") -> "JavaScript"
                else -> "Text"
            }
        }
    }

    fun analyze(fileName: String, code: String, isPersian: Boolean): CodeAnalysisReport {
        val language = detectLanguage(fileName, code)
        val lines = code.lines()
        val nonEmpty = lines.count { it.isNotBlank() }
        val issues = mutableListOf<CodeIssue>()
        val deps = mutableListOf<String>()

        // JSON exact parse validation
        if (language == "JSON") {
            val trimmed = code.trim()
            try {
                if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed)
                issues.add(
                    CodeIssue(
                        IssueSeverity.INFO, null,
                        if (isPersian) "ساختار JSON معتبر است" else "Valid JSON structure",
                        if (isPersian) "تجزیه‌گر استاندارد JSON بدون خطا اجرا شد." else "Standard JSON parser succeeded with no errors.",
                        false
                    )
                )
            } catch (e: Exception) {
                issues.add(
                    CodeIssue(
                        IssueSeverity.CRITICAL, null,
                        if (isPersian) "خطای نحوی JSON" else "JSON syntax error",
                        e.localizedMessage ?: "Invalid JSON",
                        true
                    )
                )
            }
        }

        // Bracket balance check
        if (language != "HTML") {
            val stack = ArrayDeque<Pair<Char, Int>>()
            val pairs = mapOf(')' to '(', '}' to '{', ']' to '[')
            lines.forEachIndexed { idx, line ->
                for (ch in line) {
                    if (ch == '(' || ch == '{' || ch == '[') {
                        stack.addLast(ch to idx + 1)
                    } else if (ch in pairs) {
                        val expected = pairs[ch]
                        if (stack.isEmpty() || stack.last().first != expected) {
                            issues.add(
                                CodeIssue(
                                    IssueSeverity.CRITICAL, idx + 1,
                                    if (isPersian) "عدم تطابق پرانتز/کروشه '$ch'" else "Unmatched closing '$ch'",
                                    if (isPersian) "در خط ${idx + 1} علامت بسته‌شده با بازشدن قبلی مطابقت ندارد." else "Line ${idx + 1} has an unmatched closing bracket.",
                                    true
                                )
                            )
                        } else {
                            stack.removeLast()
                        }
                    }
                }
            }
            if (stack.isNotEmpty()) {
                val (openCh, openLine) = stack.last()
                issues.add(
                    CodeIssue(
                        IssueSeverity.CRITICAL, openLine,
                        if (isPersian) "علامت '$openCh' بسته نشده است" else "Unclosed '$openCh'",
                        if (isPersian) "در خط $openLine علامت باز شده ولی بسته نشده است." else "Opened at line $openLine without matching close.",
                        true
                    )
                )
            }
        }

        // Language-specific checks and dependency extraction
        var funcCount = 0
        lines.forEachIndexed { idx, raw ->
            val trimmed = raw.trim()
            val lineNum = idx + 1
            when (language) {
                "Python" -> {
                    if (trimmed.startsWith("import ") || trimmed.startsWith("from ")) deps.add(trimmed)
                    if (trimmed.startsWith("def ") || trimmed.startsWith("class ")) {
                        funcCount++
                        if (!trimmed.endsWith(":") && !trimmed.contains(":")) {
                            issues.add(
                                CodeIssue(
                                    IssueSeverity.HIGH, lineNum,
                                    if (isPersian) "نبود دونقطه در تعریف تابع/کلاس" else "Missing ':' on definition",
                                    trimmed,
                                    true
                                )
                            )
                        }
                    }
                    if (trimmed.contains("except:") && !trimmed.contains("except Exception")) {
                        issues.add(
                            CodeIssue(
                                IssueSeverity.MEDIUM, lineNum,
                                if (isPersian) "استفاده از except بدون نوع خطا" else "Bare except clause",
                                if (isPersian) "ممکن است خطاهای مهم را پنهان کند." else "Catching all exceptions silently hides bugs.",
                                false
                            )
                        )
                    }
                    if (trimmed.contains("eval(") || trimmed.contains("exec(")) {
                        issues.add(
                            CodeIssue(
                                IssueSeverity.HIGH, lineNum,
                                if (isPersian) "استفاده پرخطر از eval/exec" else "Unsafe eval/exec usage",
                                if (isPersian) "اجرای کد پویا ریسک امنیتی دارد." else "Dynamic code execution poses security risks.",
                                false
                            )
                        )
                    }
                }
                "Kotlin", "Dart" -> {
                    if (trimmed.startsWith("import ")) deps.add(trimmed.removePrefix("import ").trim())
                    if (Regex("\\bfun\\s+\\w+|\\bvoid\\s+\\w+\\(|\\bFuture<").containsMatchIn(trimmed)) funcCount++
                    if (trimmed.contains("!!") && language == "Kotlin") {
                        issues.add(
                            CodeIssue(
                                IssueSeverity.MEDIUM, lineNum,
                                if (isPersian) "استفاده از عملگر !! (خطر NullPointer)" else "Non-null assertion (!!)",
                                if (isPersian) "بهتر است از ?. یا بررسی null استفاده شود." else "Prefer safe calls (?.) to avoid runtime crashes.",
                                false
                            )
                        )
                    }
                }
                "JavaScript" -> {
                    if (trimmed.startsWith("import ") || trimmed.contains("require(")) deps.add(trimmed)
                    if (trimmed.startsWith("function ") || trimmed.contains("=> {")) funcCount++
                    if (Regex("\\beval\\(").containsMatchIn(trimmed)) {
                        issues.add(
                            CodeIssue(
                                IssueSeverity.HIGH, lineNum,
                                if (isPersian) "استفاده از eval()" else "Unsafe eval()",
                                if (isPersian) "ریسک تزریق کد دارد." else "Risk of code injection.",
                                false
                            )
                        )
                    }
                }
                "SQL" -> {
                    val upper = trimmed.uppercase()
                    if ((upper.startsWith("DELETE FROM") || upper.startsWith("UPDATE ")) && !upper.contains("WHERE")) {
                        issues.add(
                            CodeIssue(
                                IssueSeverity.HIGH, lineNum,
                                if (isPersian) "کوئری DELETE/UPDATE بدون شرط WHERE" else "DELETE/UPDATE without WHERE",
                                if (isPersian) "ممکن است تمام ردیف‌های جدول تغییر یا حذف شوند." else "May affect every row in the table.",
                                false
                            )
                        )
                    }
                }
            }
            if (Regex("(password|api_key|secret)\\s*=\\s*['\"][^'\"]+['\"]", RegexOption.IGNORE_CASE).containsMatchIn(trimmed)) {
                issues.add(
                    CodeIssue(
                        IssueSeverity.HIGH, lineNum,
                        if (isPersian) "احتمال کلید یا رمز ثابت در کد" else "Possible hardcoded secret",
                        if (isPersian) "از ذخیره رمز یا API Key مستقیم در سورس خودداری کنید." else "Avoid committing credentials directly into source code.",
                        false
                    )
                )
            }
            if (trimmed.contains("TODO", ignoreCase = true) || trimmed.contains("FIXME", ignoreCase = true)) {
                issues.add(
                    CodeIssue(
                        IssueSeverity.LOW, lineNum,
                        if (isPersian) "یادداشت پیگیری (TODO/FIXME)" else "Pending TODO/FIXME note",
                        trimmed.take(80),
                        false
                    )
                )
            }
        }

        // Duplicate line block check
        val normalizedCounts = lines.map { it.trim() }
            .filter { it.length >= 18 && !it.startsWith("//") && !it.startsWith("#") }
            .groupingBy { it }.eachCount()
        val duplicates = normalizedCounts.filterValues { it >= 2 }.values.sumOf { it - 1 }
        if (duplicates >= 3) {
            issues.add(
                CodeIssue(
                    IssueSeverity.MEDIUM, null,
                    if (isPersian) "احتمال کد تکراری ($duplicates خط)" else "Potential duplicate code ($duplicates lines)",
                    if (isPersian) "می‌توان بخش‌های تکراری را به یک تابع مستقل تبدیل کرد." else "Consider extracting repeated blocks into a helper function.",
                    false
                )
            )
        }

        val summary = if (isPersian) {
            "تحلیل فایل $fileName ($language): ${lines.size} خط، $funcCount تابع/کلاس، ${issues.count { it.isConfirmedError }} خطای قطعی و ${issues.count { !it.isConfirmedError }} هشدار/اطلاع‌رسانی."
        } else {
            "Analyzed $fileName ($language): ${lines.size} lines, $funcCount functions/classes, ${issues.count { it.isConfirmedError }} confirmed errors, ${issues.count { !it.isConfirmedError }} warnings/notes."
        }

        return CodeAnalysisReport(
            fileName = fileName,
            language = language,
            lineCount = lines.size,
            nonEmptyLines = nonEmpty,
            functionCount = funcCount,
            duplicateLinesCount = duplicates,
            dependencies = deps.distinct().take(20),
            issues = issues.sortedBy { it.severity.ordinal },
            summary = summary
        )
    }

    fun generateSimpleDiff(original: String, proposed: String): String {
        val oldLines = original.lines()
        val newLines = proposed.lines()
        val max = maxOf(oldLines.size, newLines.size)
        return buildString {
            for (i in 0 until max) {
                val o = oldLines.getOrNull(i)
                val n = newLines.getOrNull(i)
                if (o == n) {
                    if (o != null) appendLine("  $o")
                } else {
                    if (o != null) appendLine("- $o")
                    if (n != null) appendLine("+ $n")
                }
            }
        }.trimEnd()
    }

    /**
     * Safe in-app sandbox evaluator supporting simple Python-like variable assignments,
     * arithmetic expressions, and print() statements without executing arbitrary shell or native code.
     */
    fun runSafeSandbox(code: String, isPersian: Boolean): Result<String> {
        return runCatching {
            val vars = mutableMapOf<String, Double>()
            val outputs = mutableListOf<String>()

            code.lines().forEachIndexed { idx, raw ->
                val line = raw.substringBefore("#").trim()
                if (line.isBlank()) return@forEachIndexed

                when {
                    line.startsWith("print(") && line.endsWith(")") -> {
                        val inner = line.removePrefix("print(").removeSuffix(")").trim()
                        if ((inner.startsWith("\"") && inner.endsWith("\"")) ||
                            (inner.startsWith("'") && inner.endsWith("'"))
                        ) {
                            outputs.add(inner.substring(1, inner.length - 1))
                        } else {
                            val value = evalArithmetic(inner, vars)
                            outputs.add(formatNumber(value))
                        }
                    }
                    Regex("^[a-zA-Z_]\\w*\\s*=\\s*.+$").matches(line) -> {
                        val name = line.substringBefore("=").trim()
                        val expr = line.substringAfter("=").trim()
                        vars[name] = evalArithmetic(expr, vars)
                    }
                    else -> {
                        // Try evaluating as standalone expression
                        val res = runCatching { evalArithmetic(line, vars) }.getOrNull()
                        if (res != null) {
                            outputs.add(formatNumber(res))
                        } else {
                            throw IllegalArgumentException(
                                if (isPersian) "خط ${idx + 1}: این دستور در محیط ایزوله محلی پشتیبانی نمی‌شود ($line)"
                                else "Line ${idx + 1}: Unsupported statement in local safe sandbox ($line)"
                            )
                        }
                    }
                }
            }

            if (outputs.isEmpty()) {
                if (isPersian) "اجرا پایان یافت (بدون خروجی چاپی)." else "Finished with no printed output."
            } else {
                outputs.joinToString("\n")
            }
        }
    }

    fun generateStarterPythonScript(topic: String, isPersian: Boolean): Pair<String, String> {
        val safeName = topic.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "shadow_script" }
        val fileName = "${safeName.take(28)}.py"
        val comment = if (isPersian) "# ساخته شده توسط SHADOW ASSISTANT" else "# Generated by SHADOW ASSISTANT"
        val code = """
            $comment
            import datetime

            def main():
                now = datetime.datetime.now().strftime("%Y-%m-%d %H:%M")
                print("Shadow Workspace Task Ready:", now)
                items = ["analyze", "plan", "verify"]
                for idx, step in enumerate(items, start=1):
                    print(f"{idx}. {step}")

            if __name__ == "__main__":
                main()
        """.trimIndent()
        return fileName to code
    }

    private fun formatNumber(value: Double): String {
        return if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e15) {
            value.toLong().toString()
        } else {
            value.toString()
        }
    }

    private fun evalArithmetic(expr: String, vars: Map<String, Double>): Double {
        return ExprParser(expr.replace(" ", ""), vars).parse()
    }

    private class ExprParser(private val s: String, private val vars: Map<String, Double>) {
        private var pos = 0

        fun parse(): Double {
            val result = parseExpr()
            if (pos < s.length) throw IllegalArgumentException("Unexpected trailing characters: ${s.substring(pos)}")
            return result
        }

        private fun parseExpr(): Double {
            var x = parseTerm()
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> { pos++; x += parseTerm() }
                    '-' -> { pos++; x -= parseTerm() }
                    else -> return x
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> { pos++; x *= parseFactor() }
                    '/' -> {
                        pos++
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Division by zero")
                        x /= d
                    }
                    '%' -> { pos++; x %= parseFactor() }
                    else -> return x
                }
            }
            return x
        }

        private fun parseFactor(): Double {
            if (pos < s.length && s[pos] == '+') { pos++; return parseFactor() }
            if (pos < s.length && s[pos] == '-') { pos++; return -parseFactor() }
            if (pos < s.length && s[pos] == '(') {
                pos++
                val v = parseExpr()
                if (pos < s.length && s[pos] == ')') pos++
                return v
            }
            val start = pos
            while (pos < s.length && (s[pos].isLetterOrDigit() || s[pos] == '.' || s[pos] == '_')) {
                pos++
            }
            val token = s.substring(start, pos)
            if (token.isEmpty()) throw IllegalArgumentException("Unexpected token near index $pos")
            return token.toDoubleOrNull() ?: vars[token]
                ?: throw IllegalArgumentException("Unknown variable: $token")
        }
    }
}
