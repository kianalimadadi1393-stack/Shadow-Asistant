package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ShadowStrings
import com.example.system.IssueSeverity
import com.example.ui.components.ShadowCard
import com.example.ui.components.ShadowScreenHeader
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.ShadowGraphiteElevated
import com.example.ui.theme.ShadowSurfaceBorder
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ShadowViewModel

@Composable
fun CodeWorkspaceScreen(
    vm: ShadowViewModel,
    strings: ShadowStrings,
    onBack: () -> Unit
) {
    val state by vm.codeState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("code_workspace_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ShadowScreenHeader(
                title = strings.pick("فضای کدنویسی و تحلیل", "Code Workspace"),
                subtitle = strings.pick("Python • Kotlin • JS • HTML • CSS • JSON • SQL • Dart", "Static analyzer, diff preview & safe sandbox"),
                onBack = onBack
            )
        }

        item {
            ShadowCard(glowAccent = ElectricBlue) {
                OutlinedTextField(
                    value = state.fileName,
                    onValueChange = { vm.updateCodeInput(it, state.codeText) },
                    label = { Text(strings.pick("نام فایل", "File name")) },
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, color = ElectricCyan, fontSize = 14.sp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.codeText,
                    onValueChange = { vm.updateCodeInput(state.fileName, it) },
                    label = { Text(strings.pick("کد منبع", "Source code")) },
                    minLines = 7,
                    maxLines = 14,
                    textStyle = TextStyle(fontFamily = JetBrainsMonoFamily, color = TextPrimary, fontSize = 13.sp, lineHeight = 19.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ShadowGraphiteElevated,
                        unfocusedContainerColor = ShadowGraphiteElevated,
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = ShadowSurfaceBorder
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("code_editor_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.analyzeCurrentCode() },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.weight(1f).testTag("code_analyze_button")
                    ) {
                        Icon(Icons.Rounded.BugReport, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.pick("تحلیل کد", "Analyze"))
                    }
                    Button(
                        onClick = { vm.runCurrentCodeInSandbox() },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                        modifier = Modifier.weight(1f).testTag("code_run_sandbox_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.pick("اجرای امن", "Safe Run"))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { vm.generateStarterPythonInWorkspace("shadow_task") },
                        border = BorderStroke(1.dp, ElectricCyan),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = ElectricCyan)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.pick("قالب پایتون", "Starter .py"), color = ElectricCyan)
                    }
                    OutlinedButton(
                        onClick = { vm.saveWorkspaceFileToSaf() },
                        border = BorderStroke(1.dp, StatusSuccess),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, tint = StatusSuccess)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.pick("ذخیره در SAF", "Save SAF"), color = StatusSuccess)
                    }
                }
            }
        }

        // Sandbox Output
        if (state.sandboxOutput != null || state.sandboxError != null) {
            item {
                val hasErr = state.sandboxError != null
                ShadowCard(glowAccent = if (hasErr) StatusError else StatusSuccess) {
                    Text(
                        strings.pick("خروجی محیط ایزوله محلی", "Local Safe Sandbox Output"),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (hasErr) StatusError else StatusSuccess
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.sandboxError ?: state.sandboxOutput.orEmpty(),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }

        // Analysis Report
        val report = state.report
        if (report != null) {
            item {
                ShadowCard(glowAccent = ElectricCyan) {
                    Text(
                        strings.pick("گزارش تحلیل پروژه (${report.language})", "Project Analysis Report (${report.language})"),
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricCyan
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(report.summary, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    if (report.dependencies.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(strings.pick("وابستگی‌ها:", "Dependencies:"), style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        report.dependencies.forEach { dep ->
                            Text("• $dep", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                    }
                }
            }
            items(report.issues) { issue ->
                val sevColor = when (issue.severity) {
                    IssueSeverity.CRITICAL, IssueSeverity.HIGH -> StatusError
                    IssueSeverity.MEDIUM -> StatusWarning
                    IssueSeverity.LOW -> ElectricBlue
                    IssueSeverity.INFO -> StatusSuccess
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ShadowGraphiteElevated,
                    border = BorderStroke(1.dp, sevColor.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${issue.severity.label(strings.isPersian)}${issue.line?.let { " • L$it" } ?: ""} • ${if (issue.isConfirmedError) strings.pick("خطای قطعی", "Confirmed") else strings.pick("هشدار", "Advisory")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = sevColor
                        )
                        Text(issue.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(issue.detail, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }
        }

        // Diff preview
        if (!state.diffPreview.isNullOrBlank()) {
            item {
                ShadowCard(glowAccent = NeonPurple) {
                    Text(strings.pick("پیش‌نمایش تغییرات (Diff)", "Diff Preview"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = state.diffPreview.orEmpty(),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        item {
            Text(
                strings.pick(
                    "محیط اجرای محلی فقط عبارات ریاضی، متغیرها و print() را بدون دسترسی به شل اندروید ارزیابی می‌کند.",
                    "The local sandbox safely evaluates variables, arithmetic, and print() only — zero shell execution."
                ),
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted
            )
        }
    }
}
