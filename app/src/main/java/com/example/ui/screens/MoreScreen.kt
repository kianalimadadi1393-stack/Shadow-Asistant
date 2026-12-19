package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.ShadowStrings
import com.example.ui.components.ShadowCard
import com.example.ui.components.ShadowScreenHeader
import com.example.ui.navigation.ShadowRouteNames
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ShadowViewModel

private data class HubEntry(
    val route: String,
    val titleFa: String,
    val titleEn: String,
    val descFa: String,
    val descEn: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun MoreScreen(
    vm: ShadowViewModel,
    strings: ShadowStrings,
    onNavigate: (String) -> Unit
) {
    val entries = listOf(
        HubEntry(ShadowRouteNames.CHAT, "گفت‌وگو با SHADOW AI", "SHADOW AI Chat", "موتور آفلاین محلی و Gemini ابری اختیاری", "Local offline core & opt-in Gemini Cloud", Icons.Rounded.ChatBubbleOutline, ElectricCyan),
        HubEntry(ShadowRouteNames.WORKSPACE, "فضای کاری من", "Personal Workspace", "وظایف، یادداشت‌ها و یادآوری‌های آفلاین", "Tasks, notes, and local reminders", Icons.Rounded.Checklist, ElectricBlue),
        HubEntry(ShadowRouteNames.CODE_WORKSPACE, "تحلیل و فضای کدنویسی", "Code Workspace", "تحلیل استاتیک، Diff و محیط ایزوله پایتون", "Static analysis, diff preview, safe sandbox", Icons.Rounded.Code, NeonPurpleBright),
        HubEntry(ShadowRouteNames.STUDY_FOCUS, "مطالعه و تمرکز", "Study & Focus Mode", "فلش‌کارت، تایمر پومودورو و آمار جلسات", "Flashcards, focus timer & session log", Icons.Rounded.School, StatusSuccess),
        HubEntry(ShadowRouteNames.SEARCH_CENTER, "مرکز جست‌وجوی هوشمند", "Unified Search Center", "جست‌وجوی محلی در برنامه‌ها، یادداشت‌ها و وب", "Local-first search across app data + web", Icons.Rounded.Search, ElectricCyan),
        HubEntry(ShadowRouteNames.MEMORY_ALIASES, "حافظه و دستورات سفارشی", "Memory & Aliases", "مدیریت حافظه بلندمدت و میانبرهای متنی", "Manage saved memories & custom aliases", Icons.Rounded.Memory, NeonPurpleBright),
        HubEntry(ShadowRouteNames.AI_PROVIDERS, "ارائه‌دهنده AI و ارزیابی", "AI Providers & Benchmarks", "انتخاب موتور محلی/ابری و تست دقت واقعی", "Local vs Gemini Cloud & real benchmark", Icons.Rounded.Psychology, ElectricBlue),
        HubEntry(ShadowRouteNames.SECURITY_HISTORY, "امنیت، حریم خصوصی و تاریخچه", "Security & Action History", "مجوزها، خروجی JSON و گزارش اجرای عملیات", "Permissions, privacy export & action logs", Icons.Rounded.Security, StatusWarning),
        HubEntry(ShadowRouteNames.SETTINGS_ABOUT, "تنظیمات و درباره برنامه", "Settings & About", "زبان فارسی/انگلیسی، صدا، چیدمان و معماری", "Language RTL/LTR, voice, layout & info", Icons.Rounded.Settings, ElectricCyan)
    )

    val quickSystemActions = listOf(
        Triple(strings.pick("وای‌فای", "Wi-Fi"), Icons.Rounded.Wifi) { vm.systemActions.openWifiSettings() },
        Triple(strings.pick("بلوتوث", "Bluetooth"), Icons.Rounded.Bluetooth) { vm.systemActions.openBluetoothSettings() },
        Triple(strings.pick("نمایشگر", "Display"), Icons.Rounded.Brightness6) { vm.systemActions.openDisplaySettings() },
        Triple(strings.pick("صدا", "Sound"), Icons.Rounded.VolumeUp) { vm.systemActions.openSoundSettings() },
        Triple(strings.pick("باتری", "Battery"), Icons.Rounded.BatteryStd) { vm.systemActions.openBatterySettings() },
        Triple(strings.pick("مکان", "Location"), Icons.Rounded.LocationOn) { vm.systemActions.openLocationSettings() },
        Triple(strings.pick("دوربین", "Camera"), Icons.Rounded.CameraAlt) { vm.systemActions.openCamera() },
        Triple(strings.pick("شماره‌گیر", "Dialer"), Icons.Rounded.Phone) { vm.systemActions.openDialer("") }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("more_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ShadowScreenHeader(
                title = strings.navMore,
                subtitle = strings.pick("تمام ماژول‌های اجرایی و ابزارهای سیستمی Shadow", "All Shadow modules & safe Android shortcuts")
            )
        }

        item {
            Text(
                strings.pick("اقدامات سریع سیستم", "Quick Phone Actions"),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickSystemActions) { (label, icon, action) ->
                    AssistChip(
                        onClick = { action() },
                        label = { Text(label, color = TextPrimary) },
                        leadingIcon = { Icon(icon, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp)) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = com.example.ui.theme.ShadowGraphite)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        items(entries, key = { it.route }) { entry ->
            ShadowCard(
                onClick = { onNavigate(entry.route) },
                glowAccent = entry.accent,
                modifier = Modifier.testTag("more_${entry.route}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(entry.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(entry.icon, contentDescription = null, tint = entry.accent, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.pick(entry.titleFa, entry.titleEn), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(strings.pick(entry.descFa, entry.descEn), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = entry.accent.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
