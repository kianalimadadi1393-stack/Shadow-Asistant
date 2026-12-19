package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ShadowStrings
import com.example.ui.components.ShadowCard
import com.example.ui.components.ShadowScreenHeader
import com.example.ui.components.ShadowStatusChip
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ShadowViewModel
import java.util.Locale

@Composable
fun AiProvidersEvalScreen(
    vm: ShadowViewModel,
    strings: ShadowStrings,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val benchmark by vm.benchmarkResult.collectAsStateWithLifecycle()
    val device by vm.deviceSnapshot.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("ai_providers_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ShadowScreenHeader(
                title = strings.pick("ارائه‌دهنده هوش مصنوعی و ارزیابی", "AI Providers & Benchmarks"),
                subtitle = strings.pick("شفافیت کامل درباره پردازش محلی و ابری", "Transparent local vs cloud AI routing"),
                onBack = onBack
            )
        }

        // Provider 1: Local Rule Engine
        item {
            ShadowCard(glowAccent = StatusSuccess) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("SHADOW Local Core", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    ShadowStatusChip(strings.pick("فعال محلی", "Active Local"), StatusSuccess)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    strings.pick(
                        "طبقه‌بندی دستورات، برنامه‌ریزی چندمرحله‌ای، باز کردن برنامه‌ها، مدیریت فایل، یادآوری و تحلیل کد بدون نیاز به اینترنت یا VPN.",
                        "Handles intent parsing, multi-step planning, apps, files, reminders, and static code analysis with zero internet or VPN dependency."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Provider 2: Gemini Cloud via Firebase AI Logic
        item {
            val activeCloud = settings.cloudAiApproved && !settings.forceOfflineMode && isOnline
            ShadowCard(glowAccent = if (activeCloud) NeonPurpleBright else ElectricBlue) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Gemini Cloud (Firebase AI Logic)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    ShadowStatusChip(
                        if (activeCloud) strings.pick("آماده", "Ready") else strings.pick("غیرفعال", "Standby"),
                        if (activeCloud) NeonPurpleBright else StatusWarning
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    strings.pick(
                        "مدل‌ها: gemini-4-hydrogen (پشتیبان: gemini-3.5-flash-lite). بدون نیاز به API Key سمت کلاینت. فقط با تأیید صریح شما و هنگام آنلاین بودن استفاده می‌شود.",
                        "Models: gemini-4-hydrogen with gemini-3.5-flash-lite failover. Secured via App Check (no client API key). Activated strictly with your approval when online."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.pick("اجازه استفاده از Gemini ابری", "Approve Gemini Cloud AI"), color = TextPrimary, modifier = Modifier.weight(1f))
                    Switch(checked = settings.cloudAiApproved, onCheckedChange = { vm.setCloudAiApproved(it) })
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.pick("اجبار حالت کاملاً آفلاین", "Force Strict Offline Mode"), color = TextPrimary, modifier = Modifier.weight(1f))
                    Switch(checked = settings.forceOfflineMode, onCheckedChange = { vm.setForceOfflineMode(it) })
                }
            }
        }

        // Provider 3: Future Local Model Runtime slot (honest status!)
        item {
            ShadowCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("On-Device LLM Runtime", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    ShadowStatusChip(strings.pick("نصب نشده", "Not Installed"), TextMuted)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    strings.pick(
                        "در این نسخه هیچ وزن مدل زبانی محلی (GGUF/LiteRT) همراه برنامه نیست. حافظه رم آزاد دستگاه: ${device.availableRamMb} MB از ${device.totalRamMb} MB.",
                        "No local LLM weights are bundled in this build. Available RAM: ${device.availableRamMb} MB / ${device.totalRamMb} MB."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Real Runnable Evaluation Benchmark
        item {
            ShadowCard(glowAccent = ElectricCyan) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = ElectricCyan)
                    Text(strings.pick("آزمون واقعی دقت موتور محلی", "Live Local Engine Benchmark"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    strings.pick(
                        "۲۲ دستور فارسی و انگلیسی ثابت را روی دستگاه اجرا کرده و دقت و زمان واقعی را اندازه‌گیری می‌کند.",
                        "Runs 22 fixed Persian & English test cases live on device to measure real accuracy and latency."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { vm.runEvaluationBenchmark() },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier.testTag("run_benchmark_button")
                ) {
                    Text(strings.pick("اجرای بنچمارک واقعی", "Run Live Benchmark"))
                }

                benchmark?.let { res ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "Passed: %d/%d (%.1f%%) • Avg latency: %d µs • Offline capable: %.1f%%",
                            res.passedCases, res.totalCases, res.accuracyPercent,
                            res.averageLatencyMicros, res.offlineRatioPercent
                        ),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (res.failedCases == 0) StatusSuccess else StatusWarning
                    )
                    if (res.failures.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        res.failures.forEach { f ->
                            Text("• $f", style = MaterialTheme.typography.labelSmall, color = StatusError)
                        }
                    }
                }
            }
        }
    }
}
