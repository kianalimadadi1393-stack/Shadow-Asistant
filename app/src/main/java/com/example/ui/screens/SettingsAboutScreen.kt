package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLanguage
import com.example.core.ShadowStrings
import com.example.ui.components.ShadowCard
import com.example.ui.components.ShadowLogoMark
import com.example.ui.components.ShadowScreenHeader
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ShadowViewModel
import java.util.Locale

@Composable
fun SettingsAboutScreen(
    vm: ShadowViewModel,
    strings: ShadowStrings,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val device by vm.deviceSnapshot.collectAsStateWithLifecycle()
    var nameDraft by remember(settings.assistantName) { mutableStateOf(settings.assistantName) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("settings_about_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ShadowScreenHeader(
                title = strings.pick("تنظیمات و درباره", "Settings & About"),
                subtitle = "Shadow Assistant • SHADOW AI",
                onBack = onBack
            )
        }

        // Language & Direction
        item {
            ShadowCard(glowAccent = ElectricCyan) {
                Text(strings.pick("زبان و جهت رابط کاربری", "Language & Layout Direction"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = settings.language == AppLanguage.PERSIAN,
                        onClick = { vm.setLanguage(AppLanguage.PERSIAN) },
                        label = { Text("فارسی (RTL)") },
                        modifier = Modifier.testTag("lang_persian_chip")
                    )
                    FilterChip(
                        selected = settings.language == AppLanguage.ENGLISH,
                        onClick = { vm.setLanguage(AppLanguage.ENGLISH) },
                        label = { Text("English (LTR)") },
                        modifier = Modifier.testTag("lang_english_chip")
                    )
                }
            }
        }

        // Personalization & Voice
        item {
            ShadowCard {
                Text(strings.pick("شخصی‌سازی و صدا", "Assistant & Voice"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text(strings.pick("نام موتور هوش مصنوعی", "Assistant engine name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.setAssistantName(nameDraft) }) { Text(strings.save) }

                Spacer(Modifier.height(10.dp))
                Text(
                    strings.pick("سرعت خواندن صوتی: ${String.format(Locale.US, "%.1fx", settings.voiceSpeed)}", "Speech rate: ${String.format(Locale.US, "%.1fx", settings.voiceSpeed)}"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Slider(
                    value = settings.voiceSpeed,
                    onValueChange = { vm.setVoiceSpeed(it) },
                    valueRange = 0.6f..1.8f
                )
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.pick("خواندن خودکار پاسخ‌ها", "Auto-speak AI replies"), color = TextPrimary, modifier = Modifier.weight(1f))
                    Switch(checked = settings.autoSpeakReplies, onCheckedChange = { vm.setAutoSpeak(it) })
                }
            }
        }

        // Dashboard panel controls
        item {
            ShadowCard {
                Text(strings.pick("پنل‌های صفحه خانه", "Dashboard Panels"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                ToggleRow(strings.pick("اقدامات سریع", "Quick Actions"), settings.showQuickActionsPanel) { vm.setPanelVisibility("quick", it) }
                ToggleRow(strings.pick("خلاصه فضای کاری", "Workspace Summary"), settings.showWorkspaceSummaryPanel) { vm.setPanelVisibility("workspace", it) }
                ToggleRow(strings.pick("میانبر برنامه‌ها", "App Shortcuts"), settings.showAppShortcutsPanel) { vm.setPanelVisibility("apps", it) }
                ToggleRow(strings.pick("گفت‌وگوهای اخیر", "Recent Chats"), settings.showRecentChatsPanel) { vm.setPanelVisibility("recent", it) }
            }
        }

        // Live Device Info
        item {
            ShadowCard {
                Text(strings.pick("اطلاعات واقعی دستگاه", "Device Telemetry"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(vm.systemActions.formatDeviceSummary(strings.isPersian), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }

        // About Shadow Assistant
        item {
            ShadowCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShadowLogoMark(size = 48.dp)
                    Column {
                        Text("SHADOW ASSISTANT", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("v1.0 • Powered by SHADOW AI", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    strings.pick(
                        "دستیار اندرویدی مستقل و آفلاین‌محور با معماری ماژولار، هسته اجرایی SHADOW ACTION CORE، پشتیبانی دوزبانه فارسی و انگلیسی، مدیریت فایل SAF، تحلیل کد و اتصال اختیاری به Gemini از طریق Firebase AI Logic.",
                        "Independent offline-first Android assistant built with Jetpack Compose, SHADOW ACTION CORE execution pipeline, bilingual Persian/English RTL/LTR UI, SAF file management, static code analysis, and opt-in Gemini Cloud via Firebase AI Logic."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = { vm.resetAllPreferences() }) {
                    Text(strings.pick("بازنشانی تنظیمات", "Reset Preferences"), color = TextMuted)
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
