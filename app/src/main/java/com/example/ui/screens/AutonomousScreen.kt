package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.action.ActionStep
import com.example.action.PlanStatus
import com.example.action.RiskLevel
import com.example.action.StepStatus
import com.example.core.DateTimeUtils
import com.example.core.ShadowStrings
import com.example.ui.components.ShadowCard
import com.example.ui.components.ShadowScreenHeader
import com.example.ui.components.ShadowStatusChip
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.ShadowGraphite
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
fun AutonomousScreen(
    vm: ShadowViewModel,
    strings: ShadowStrings
) {
    val plan by vm.currentPlan.collectAsStateWithLifecycle()
    val logs by vm.actionLogs.collectAsStateWithLifecycle()
    var goalInput by remember { mutableStateOf("") }
    val fa = strings.isPersian

    val suggestions = remember(fa) {
        if (fa) listOf(
            "اطلاعات دستگاه",
            "یک پروژه پایتون ایجاد کن",
            "فایل‌های دانلودشده را مرتب کن",
            "حالت مطالعه",
            "یک یادآوری برای ۲ ساعت دیگه تنظیم کن"
        ) else listOf(
            "Device info",
            "Create a python project",
            "Organize downloaded files",
            "Study mode",
            "Remind me in 2 hours"
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("autonomous_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ShadowScreenHeader(
                title = "AUTONOMOUS MODE",
                subtitle = strings.pick(
                    "هدف را مشخص کنید؛ SHADOW مراحل مجاز را اجرا و راستی‌آزمایی می‌کند.",
                    "Define the goal; SHADOW plans, executes, and verifies permitted steps."
                )
            )
        }

        // Goal Composer
        item {
            ShadowCard(glowAccent = ElectricBlue) {
                OutlinedTextField(
                    value = goalInput,
                    onValueChange = { goalInput = it },
                    placeholder = {
                        Text(
                            strings.pick("مثلاً: یک پروژه پایتون ایجاد کن و سپس تحلیل کن", "e.g., Create a python project and analyze it"),
                            color = TextMuted
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ShadowGraphiteElevated,
                        unfocusedContainerColor = ShadowGraphiteElevated,
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = ShadowSurfaceBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (goalInput.isNotBlank()) {
                                    val g = goalInput
                                    goalInput = ""
                                    vm.handleCommandInput(g, openAutonomousIfMulti = true)
                                }
                            },
                            modifier = Modifier.testTag("autonomous_run_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Run", tint = ElectricCyan)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("autonomous_goal_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        strings.pick("سناریوهای واقعی آماده اجرا:", "Executable sample goals:"),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    suggestions.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { sample ->
                                Surface(
                                    onClick = { vm.handleCommandInput(sample, openAutonomousIfMulti = true) },
                                    shape = RoundedCornerShape(50),
                                    color = ShadowGraphiteElevated,
                                    border = BorderStroke(1.dp, ShadowSurfaceBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = sample,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricCyan,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active Execution Plan Card
        val activePlan = plan
        if (activePlan != null) {
            item {
                val chipColor = when (activePlan.status) {
                    PlanStatus.COMPLETED -> StatusSuccess
                    PlanStatus.RUNNING -> ElectricCyan
                    PlanStatus.AWAITING_CONFIRMATION -> StatusWarning
                    PlanStatus.PARTIAL_FAILURE -> StatusError
                    PlanStatus.CANCELLED -> TextMuted
                    else -> NeonPurpleBright
                }
                ShadowCard(glowAccent = chipColor) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.pick("درخواست فعلی", "Active Goal"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        ShadowStatusChip(label = activePlan.status.name, dotColor = chipColor)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(activePlan.userGoal, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${activePlan.detectedIntent} • ${activePlan.summary}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    // Controls: Pause / Resume / Cancel
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (activePlan.status == PlanStatus.RUNNING) {
                            OutlinedButton(
                                onClick = { vm.pausePlan() },
                                border = BorderStroke(1.dp, StatusWarning),
                                modifier = Modifier.weight(1f).testTag("autonomous_pause_button")
                            ) {
                                Icon(Icons.Rounded.Pause, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.pick("توقف", "Pause"), color = StatusWarning)
                            }
                        } else if (activePlan.status == PlanStatus.PAUSED) {
                            Button(
                                onClick = { vm.resumePlan() },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                                modifier = Modifier.weight(1f).testTag("autonomous_resume_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.pick("ادامه", "Resume"))
                            }
                        }
                        if (activePlan.status == PlanStatus.RUNNING || activePlan.status == PlanStatus.PAUSED || activePlan.status == PlanStatus.AWAITING_CONFIRMATION) {
                            OutlinedButton(
                                onClick = { vm.cancelPlan() },
                                border = BorderStroke(1.dp, StatusError),
                                modifier = Modifier.weight(1f).testTag("autonomous_cancel_button")
                            ) {
                                Icon(Icons.Rounded.Cancel, contentDescription = null, tint = StatusError, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.cancel, color = StatusError)
                            }
                        }
                    }
                }
            }

            // Steps Timeline
            items(activePlan.steps, key = { it.id }) { step ->
                StepTimelineCard(
                    step = step,
                    strings = strings,
                    onApprove = { vm.approvePendingStep(step.id) },
                    onReject = { vm.rejectPendingStep(step.id) },
                    onRetry = { vm.retryFailedStep(step.id) }
                )
            }

            if (!activePlan.finalOutput.isNullOrBlank()) {
                item {
                    ShadowCard(glowAccent = StatusSuccess) {
                        Text(
                            text = strings.pick("نتیجه نهایی تأییدشده", "Verified Final Output"),
                            style = MaterialTheme.typography.titleMedium,
                            color = StatusSuccess
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = activePlan.finalOutput,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        } else {
            item {
                ShadowCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = NeonPurpleBright,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            strings.pick("آماده دریافت هدف جدید", "Ready for your next goal"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            strings.pick(
                                "کارهای کم‌خطر خودکار اجرا می‌شوند و عملیات حساس قبل از اجرا تأیید شما را می‌گیرند.",
                                "Low-risk steps run automatically. Sensitive operations always pause for your approval."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Execution History Section
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = strings.pick("تاریخچه اجرای عملیات (${logs.size})", "Execution History (${logs.size})"),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }
        if (logs.isEmpty()) {
            item {
                Text(
                    strings.pick("هنوز عملیاتی ثبت نشده است.", "No executed actions logged yet."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
        } else {
            items(logs.take(15), key = { it.id }) { log ->
                val color = when (log.status) {
                    "SUCCESS" -> StatusSuccess
                    "FAILED" -> StatusError
                    "DENIED", "CANCELLED" -> StatusWarning
                    else -> ElectricCyan
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ShadowGraphite,
                    border = BorderStroke(1.dp, ShadowSurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = log.toolName,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                                Text(
                                    text = DateTimeUtils.formatTime(log.timestampMs, fa),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Text(log.resultSummary, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text(
                                text = "${log.status} • ${log.confirmationStatus} • ${log.durationMs}ms",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepTimelineCard(
    step: ActionStep,
    strings: ShadowStrings,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onRetry: () -> Unit
) {
    val accent = when (step.status) {
        StepStatus.SUCCESS -> StatusSuccess
        StepStatus.RUNNING -> ElectricCyan
        StepStatus.AWAITING_CONFIRMATION -> StatusWarning
        StepStatus.FAILED -> StatusError
        StepStatus.CANCELLED, StepStatus.SKIPPED -> TextMuted
        StepStatus.PENDING -> NeonPurple
    }

    ShadowCard(glowAccent = accent) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            when (step.status) {
                StepStatus.RUNNING -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = ElectricCyan)
                StepStatus.SUCCESS -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(22.dp))
                StepStatus.FAILED -> Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusError, modifier = Modifier.size(22.dp))
                StepStatus.AWAITING_CONFIRMATION -> Icon(Icons.Rounded.Security, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(22.dp))
                StepStatus.SKIPPED -> Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = TextMuted, modifier = Modifier.size(22.dp))
                else -> Box(
                    modifier = Modifier.size(22.dp).clip(CircleShape).background(accent.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${step.index + 1}", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(step.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Build, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(13.dp))
                    Text(
                        text = step.toolId,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    Text(
                        text = "• ${step.riskLevel.label(strings.isPersian)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (step.riskLevel == RiskLevel.CRITICAL || step.riskLevel == RiskLevel.HIGH) StatusWarning else TextMuted
                    )
                }
            }
        }

        if (!step.resultMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(step.resultMessage, style = MaterialTheme.typography.bodyMedium, color = StatusSuccess)
        }
        if (!step.errorDetails.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(step.errorDetails, style = MaterialTheme.typography.bodyMedium, color = StatusError)
            if (!step.recoveryHint.isNullOrBlank()) {
                Text(
                    text = strings.pick("پیشنهاد بازیابی: ${step.recoveryHint}", "Recovery: ${step.recoveryHint}"),
                    style = MaterialTheme.typography.labelMedium,
                    color = StatusWarning
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onRetry,
                border = BorderStroke(1.dp, ElectricCyan)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.retry, color = ElectricCyan)
            }
        }

        if (step.status == StepStatus.AWAITING_CONFIRMATION) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = strings.pick(
                    "این مرحله حساس است و برای حفظ امنیت بدون تأیید شما اجرا نمی‌شود.",
                    "This operation is sensitive and requires your explicit confirmation to run."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = StatusWarning
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                    modifier = Modifier.weight(1f).testTag("step_approve_button")
                ) {
                    Text(strings.pick("تأیید و اجرا", "Approve & Run"), color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onReject,
                    border = BorderStroke(1.dp, StatusError),
                    modifier = Modifier.weight(1f).testTag("step_reject_button")
                ) {
                    Text(strings.pick("رد کردن", "Reject"), color = StatusError)
                }
            }
        }
    }
}
