package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.action.PlanStatus
import com.example.core.DateTimeUtils
import com.example.core.ShadowStrings
import com.example.system.VoiceState
import com.example.ui.components.ShadowBrandTitle
import com.example.ui.components.ShadowCard
import com.example.ui.components.ShadowLogoMark
import com.example.ui.components.ShadowStatusChip
import com.example.ui.components.ShadowVoiceOrbWithWaveform
import com.example.ui.navigation.ShadowRouteNames
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.ShadowGraphite
import com.example.ui.theme.ShadowGraphiteElevated
import com.example.ui.theme.ShadowSurfaceBorder
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ShadowViewModel
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    vm: ShadowViewModel,
    strings: ShadowStrings,
    onNavigate: (String) -> Unit,
    onRequestMicAndListen: () -> Unit
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val voiceState by vm.voiceState.collectAsStateWithLifecycle()
    val voicePartial by vm.voicePartialText.collectAsStateWithLifecycle()
    val voiceRms by vm.voiceRmsLevel.collectAsStateWithLifecycle()
    val voiceError by vm.voiceError.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val installedApps by vm.installedApps.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val currentPlan by vm.currentPlan.collectAsStateWithLifecycle()
    val isAiThinking by vm.isAiThinking.collectAsStateWithLifecycle()

    var commandText by remember { mutableStateOf("") }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    val fa = strings.isPersian
    val useCloud = settings.cloudAiApproved && !settings.forceOfflineMode && isOnline
    val statusChipLabel = when {
        useCloud -> strings.cloudActiveBadge
        isOnline && !settings.forceOfflineMode -> strings.onlineLocalBadge
        else -> strings.offlineBadge
    }
    val statusChipColor = when {
        useCloud -> NeonPurpleBright
        isOnline && !settings.forceOfflineMode -> ElectricCyan
        else -> StatusSuccess
    }

    val assistantStatus = when {
        voiceState == VoiceState.LISTENING -> strings.statusListening
        voiceState == VoiceState.PROCESSING -> strings.statusProcessing
        voiceState == VoiceState.SPEAKING -> strings.statusSpeaking
        voiceState == VoiceState.ERROR -> voiceError ?: strings.pick("خطای صوتی", "Voice error")
        currentPlan?.status == PlanStatus.AWAITING_CONFIRMATION -> strings.statusAwaitingConfirm
        currentPlan?.status == PlanStatus.RUNNING || isAiThinking -> strings.statusExecuting
        else -> strings.statusReady
    }

    val favoriteApps = remember(installedApps, settings.favoritePackages, settings.recentPackages) {
        val favs = installedApps.filter { it.packageName in settings.favoritePackages }
        if (favs.isNotEmpty()) favs.take(6)
        else {
            val recents = settings.recentPackages.mapNotNull { pkg -> installedApps.firstOrNull { it.packageName == pkg } }
            (recents + installedApps).distinctBy { it.packageName }.take(6)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShadowLogoMark(size = 42.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f)) {
                    ShadowBrandTitle()
                }
                ShadowStatusChip(label = statusChipLabel, dotColor = statusChipColor)
                IconButton(
                    onClick = { onNavigate(ShadowRouteNames.SETTINGS_ABOUT) },
                    modifier = Modifier.testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = strings.pick("تنظیمات", "Settings"),
                        tint = TextPrimary
                    )
                }
            }
        }

        // Date & Time Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DateTimeUtils.formatHeaderDate(nowMs, fa),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Text(
                    text = DateTimeUtils.formatTime(nowMs, fa),
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Central Glowing Voice Orb + Live Waveform
        item {
            ShadowVoiceOrbWithWaveform(
                voiceState = voiceState,
                rmsLevel = voiceRms,
                isBusy = isAiThinking || currentPlan?.status == PlanStatus.RUNNING,
                statusLabel = assistantStatus,
                onClick = { onRequestMicAndListen() }
            )
            if (voicePartial.isNotBlank() && voiceState == VoiceState.LISTENING) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = voicePartial,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ElectricCyan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                )
            }
        }

        // Direct Command Input Bar
        item {
            OutlinedTextField(
                value = commandText,
                onValueChange = { commandText = it },
                placeholder = {
                    Text(strings.commandPlaceholder, color = TextMuted)
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ShadowGraphite,
                    unfocusedContainerColor = ShadowGraphite,
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = ShadowSurfaceBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = ElectricCyan
                ),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (commandText.isNotBlank()) {
                                val cmd = commandText
                                commandText = ""
                                vm.handleCommandInput(cmd, openAutonomousIfMulti = true)
                            }
                        },
                        modifier = Modifier.testTag("home_command_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = strings.pick("اجرا", "Execute"),
                            tint = if (commandText.isNotBlank()) ElectricCyan else TextMuted
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (commandText.isNotBlank()) {
                        val cmd = commandText
                        commandText = ""
                        vm.handleCommandInput(cmd, openAutonomousIfMulti = true)
                    }
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_command_input")
            )
        }

        // Primary Quick Action Pills (matching visual design identity)
        if (settings.showQuickActionsPanel) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionBanner(
                        title = strings.pick("برنامه موردنظرم رو باز کن", "Open my app"),
                        icon = Icons.Rounded.RocketLaunch,
                        accent = NeonPurpleBright,
                        testTag = "quick_open_app",
                        onClick = { onNavigate(ShadowRouteNames.APPS) }
                    )
                    QuickActionBanner(
                        title = strings.pick("یادآوری برای فردا تنظیم کن", "Set a reminder for tomorrow"),
                        icon = Icons.Rounded.CalendarMonth,
                        accent = ElectricCyan,
                        testTag = "quick_set_reminder",
                        onClick = {
                            vm.handleCommandInput(
                                strings.pick("یک یادآوری برای فردا تنظیم کن", "Remind me tomorrow to review tasks"),
                                openAutonomousIfMulti = true
                            )
                        }
                    )
                    QuickActionBanner(
                        title = strings.pick("فایل‌هام رو پیدا کن", "Find my files"),
                        icon = Icons.Rounded.Folder,
                        accent = StatusWarning,
                        testTag = "quick_find_files",
                        onClick = { onNavigate(ShadowRouteNames.FILES) }
                    )
                    QuickActionBanner(
                        title = strings.pick("کد پایتون رو اجرا کن", "Run Python code"),
                        icon = Icons.Rounded.Code,
                        accent = ElectricBlue,
                        testTag = "quick_run_python",
                        onClick = { onNavigate(ShadowRouteNames.CODE_WORKSPACE) }
                    )
                }
            }
        }

        // Active Autonomous Plan Banner (if one exists)
        val plan = currentPlan
        if (plan != null) {
            item {
                ShadowCard(
                    glowAccent = if (plan.status == PlanStatus.AWAITING_CONFIRMATION) StatusWarning else NeonPurple,
                    onClick = { onNavigate(ShadowRouteNames.AUTONOMOUS) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_active_plan_card")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (plan.status == PlanStatus.AWAITING_CONFIRMATION) StatusWarning else ElectricCyan
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.pick("حالت اجرایی خودکار • ${plan.steps.size} مرحله", "Autonomous Plan • ${plan.steps.size} steps"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = plan.status.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = plan.userGoal,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Workspace Summary
        if (settings.showWorkspaceSummaryPanel) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricMiniCard(
                        title = strings.pick("کارهای فعال", "Active Tasks"),
                        value = tasks.count { !it.isCompleted }.toString(),
                        accent = ElectricBlue,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(ShadowRouteNames.WORKSPACE) }
                    )
                    MetricMiniCard(
                        title = strings.pick("یادآوری‌ها", "Reminders"),
                        value = reminders.count { it.isActive }.toString(),
                        accent = NeonPurpleBright,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(ShadowRouteNames.WORKSPACE) }
                    )
                }
            }
        }

        // Favorite / Recent App Shortcuts
        if (settings.showAppShortcutsPanel && favoriteApps.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.pick("میانبر برنامه‌ها", "App Shortcuts"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = strings.pick("همه", "All"),
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigate(ShadowRouteNames.APPS) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(favoriteApps, key = { it.packageName }) { app ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ShadowGraphite,
                                border = BorderStroke(1.dp, ShadowSurfaceBorder),
                                modifier = Modifier
                                    .width(88.dp)
                                    .clickable { vm.launchInstalledApp(app.packageName) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (app.icon != null) {
                                        Image(
                                            bitmap = app.icon,
                                            contentDescription = app.label,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(ShadowGraphiteElevated),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = ElectricCyan)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Conversations
        if (settings.showRecentChatsPanel) {
            item {
                ShadowCard(
                    onClick = { onNavigate(ShadowRouteNames.CHAT) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.pick("گفت‌وگوهای اخیر با SHADOW AI", "Recent SHADOW AI Chats"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        if (!isOnline) {
                            Icon(
                                Icons.Rounded.WifiOff,
                                contentDescription = strings.offlineBadge,
                                tint = StatusSuccess,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val latest = messages.takeLast(2)
                    if (latest.isEmpty()) {
                        Text(
                            text = strings.pick(
                                "هنوز پیامی ثبت نشده. برای شروع گفت‌وگو یا اجرای دستور لمس کنید.",
                                "No messages yet. Tap to start chatting with SHADOW AI."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    } else {
                        latest.forEach { msg ->
                            Text(
                                text = (if (msg.role == "user") "• " else "▸ ") + msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.role == "user") TextSecondary else ElectricCyan,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionBanner(
    title: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(accent.copy(alpha = 0.65f), ShadowSurfaceBorder, ElectricBlue.copy(alpha = 0.45f))
                ),
                shape = RoundedCornerShape(28.dp)
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(28.dp),
        color = Color(0xCC11182B)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MetricMiniCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ShadowCard(
        modifier = modifier,
        glowAccent = accent,
        onClick = onClick
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall,
            color = accent
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}
