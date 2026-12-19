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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DateTimeUtils
import com.example.core.ResponseStyle
import com.example.core.ShadowStrings
import com.example.system.VoiceState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ShadowScreenHeader
import com.example.ui.components.ShadowStatusChip
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.ShadowGraphite
import com.example.ui.theme.ShadowGraphiteElevated
import com.example.ui.theme.ShadowSurfaceBorder
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ShadowViewModel

@Composable
fun ChatScreen(
    vm: ShadowViewModel,
    strings: ShadowStrings,
    onBack: () -> Unit,
    onRequestMicAndListen: () -> Unit
) {
    val messages by vm.messages.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()
    val isThinking by vm.isAiThinking.collectAsStateWithLifecycle()
    val streamingReply by vm.streamingReply.collectAsStateWithLifecycle()
    val voiceState by vm.voiceState.collectAsStateWithLifecycle()

    var input by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val cloudActive = settings.cloudAiApproved && !settings.forceOfflineMode && isOnline

    LaunchedEffect(messages.size, streamingReply) {
        if (messages.isNotEmpty() || streamingReply != null) {
            listState.animateScrollToItem((messages.size).coerceAtLeast(0))
        }
    }

    Column(modifier = Modifier.fillMaxSize().testTag("chat_screen")) {
        ShadowScreenHeader(
            title = settings.assistantName,
            subtitle = if (cloudActive) strings.pick("متصل به Gemini ابری (تأیید‌شده)", "Connected to Gemini Cloud (Opt-in)")
            else strings.pick("حالت آفلاین محلی فعال است", "Local offline core active"),
            onBack = onBack,
            trailing = {
                IconButton(onClick = { vm.summarizeConversation() }) {
                    Icon(Icons.Rounded.Summarize, contentDescription = "Summarize", tint = ElectricCyan)
                }
                IconButton(onClick = { confirmClear = true }) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear", tint = TextSecondary)
                }
            }
        )

        // Response style bar
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                ShadowStatusChip(
                    label = if (cloudActive) strings.cloudActiveBadge else strings.offlineBadge,
                    dotColor = if (cloudActive) NeonPurpleBright else StatusSuccess
                )
            }
            items(ResponseStyle.entries) { style ->
                val selected = settings.responseStyle == style
                FilterChip(
                    selected = selected,
                    onClick = { vm.setResponseStyle(style) },
                    label = { Text(style.label(strings.isPersian), style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue.copy(alpha = 0.25f),
                        selectedLabelColor = ElectricCyan
                    )
                )
            }
        }

        if (isThinking) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                color = ElectricCyan,
                trackColor = ShadowGraphite
            )
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (messages.isEmpty() && streamingReply == null) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = NeonPurpleBright, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            strings.pick("گفت‌وگو با ${settings.assistantName}", "Start chatting with ${settings.assistantName}"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            strings.pick(
                                "فارسی یا انگلیسی بنویسید؛ زبان به‌طور خودکار تشخیص داده می‌شود.",
                                "Write in Persian or English — language is detected automatically."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp
                        ),
                        color = if (isUser) ElectricBlue.copy(alpha = 0.28f) else ShadowGraphite,
                        border = BorderStroke(1.dp, if (isUser) ElectricBlue.copy(alpha = 0.6f) else ShadowSurfaceBorder),
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(msg.content, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${msg.engineLabel} • ${DateTimeUtils.formatTime(msg.timestampMs, strings.isPersian)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (!isUser) {
                                    IconButton(
                                        onClick = { vm.speakText(msg.content) },
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { vm.setMessageFeedback(msg.id, "helpful") }) {
                                        Icon(
                                            Icons.Rounded.ThumbUp,
                                            contentDescription = "Helpful",
                                            tint = if (msg.feedback == "helpful") StatusSuccess else TextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(onClick = { vm.setMessageFeedback(msg.id, "incorrect") }) {
                                        Icon(
                                            Icons.Rounded.ThumbDown,
                                            contentDescription = "Incorrect",
                                            tint = if (msg.feedback == "incorrect") StatusError else TextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!streamingReply.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ShadowGraphite,
                        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.6f)),
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        Text(
                            streamingReply.orEmpty(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Bottom composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    if (voiceState == VoiceState.SPEAKING) vm.stopSpeaking()
                    else onRequestMicAndListen()
                }
            ) {
                Icon(
                    imageVector = if (voiceState == VoiceState.LISTENING || voiceState == VoiceState.SPEAKING) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = "Voice",
                    tint = if (voiceState == VoiceState.LISTENING) ElectricCyan else NeonPurpleBright
                )
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text(strings.commandPlaceholder, color = TextMuted) },
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ShadowGraphiteElevated,
                    unfocusedContainerColor = ShadowGraphite,
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = ShadowSurfaceBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.weight(1f).testTag("chat_message_input")
            )
            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        val txt = input
                        input = ""
                        vm.sendChatMessage(txt)
                    }
                },
                modifier = Modifier.testTag("chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = ElectricCyan)
            }
        }
    }

    if (confirmClear) {
        ConfirmActionDialog(
            title = strings.pick("پاک‌سازی تاریخچه گفت‌وگو", "Clear Conversation History"),
            message = strings.pick("تمام پیام‌های محلی حذف می‌شوند. ادامه می‌دهید؟", "All local messages will be deleted. Continue?"),
            confirmText = strings.clear,
            cancelText = strings.cancel,
            isDestructive = true,
            onConfirm = { vm.clearChatHistory(); confirmClear = false },
            onDismiss = { confirmClear = false }
        )
    }
}
