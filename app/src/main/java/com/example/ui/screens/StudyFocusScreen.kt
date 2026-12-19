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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DateTimeUtils
import com.example.core.ShadowStrings
import com.example.ui.components.ShadowCard
import com.example.ui.components.ShadowScreenHeader
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.ShadowGraphite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ShadowViewModel

@Composable
fun StudyFocusScreen(
    vm: ShadowViewModel,
    strings: ShadowStrings,
    onBack: () -> Unit
) {
    val timer by vm.focusTimer.collectAsStateWithLifecycle()
    val flashcards by vm.flashcards.collectAsStateWithLifecycle()
    val sessions by vm.focusSessions.collectAsStateWithLifecycle()

    var showAddCard by remember { mutableStateOf(false) }
    var subject by remember { mutableStateOf("") }
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }
    var revealedId by remember { mutableStateOf<Long?>(null) }

    val mins = timer.remainingSeconds / 60
    val secs = timer.remainingSeconds % 60
    val timerText = "%02d:%02d".format(mins, secs)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ShadowScreenHeader(
                title = strings.pick("مطالعه و تمرکز", "Study & Focus Mode"),
                subtitle = strings.pick("تایمر محلی و فلش‌کارت‌های آفلاین", "Offline timer & flashcards"),
                onBack = onBack
            )
        }

        // Focus Timer Card
        item {
            ShadowCard(glowAccent = ElectricCyan) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (strings.isPersian) DateTimeUtils.toPersianDigits(timerText) else timerText,
                        style = MaterialTheme.typography.displayLarge,
                        color = ElectricCyan
                    )
                    Text(timer.label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 25, 45).forEach { m ->
                            OutlinedButton(onClick = { vm.resetFocusTimer(m) }) {
                                Text("${m}m", color = TextPrimary)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (timer.isRunning) vm.pauseFocusTimer()
                                else vm.startFocusTimer(timer.totalMinutes, strings.pick("جلسه تمرکز", "Focus Session"))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                        ) {
                            Icon(if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (timer.isRunning) strings.pick("توقف", "Pause") else strings.pick("شروع", "Start"))
                        }
                        OutlinedButton(onClick = { vm.resetFocusTimer() }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = TextPrimary)
                        }
                    }
                }
            }
        }

        // Flashcards Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.pick("فلش‌کارت‌ها (${flashcards.size})", "Flashcards (${flashcards.size})"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                OutlinedButton(onClick = { subject = ""; front = ""; back = ""; showAddCard = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(4.dp))
                    Text(strings.pick("افزودن", "Add"), color = ElectricCyan)
                }
            }
        }

        if (flashcards.isEmpty()) {
            item {
                Text(strings.pick("برای مرور آفلاین، اولین فلش‌کارت خود را بسازید.", "Create your first flashcard for offline revision."), color = TextMuted)
            }
        } else {
            items(flashcards, key = { it.id }) { card ->
                val isRevealed = revealedId == card.id
                ShadowCard(
                    glowAccent = if (card.mastered) StatusSuccess else NeonPurpleBright,
                    onClick = { revealedId = if (isRevealed) null else card.id }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(card.subject.ifBlank { strings.pick("عمومی", "General") }, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            Text(card.front, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            if (isRevealed) {
                                Spacer(Modifier.height(6.dp))
                                Text(card.back, style = MaterialTheme.typography.bodyMedium, color = StatusSuccess)
                            }
                        }
                        IconButton(onClick = { vm.toggleFlashcardMastered(card) }) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Mastered", tint = if (card.mastered) StatusSuccess else TextMuted)
                        }
                        IconButton(onClick = { vm.deleteFlashcard(card) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StatusError)
                        }
                    }
                }
            }
        }

        if (sessions.isNotEmpty()) {
            item {
                Text(strings.pick("جلسات کامل‌شده (${sessions.size})", "Completed Sessions (${sessions.size})"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            items(sessions.take(5), key = { it.id }) { s ->
                ShadowCard {
                    Text("${s.label} • ${s.durationMinutes} min", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text(DateTimeUtils.formatDateTime(s.timestampMs, strings.isPersian), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
        }
    }

    if (showAddCard) {
        AlertDialog(
            onDismissRequest = { showAddCard = false },
            containerColor = ShadowGraphite,
            title = { Text(strings.pick("فلش‌کارت جدید", "New Flashcard"), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text(strings.pick("موضوع", "Subject")) }, singleLine = true)
                    OutlinedTextField(value = front, onValueChange = { front = it }, label = { Text(strings.pick("سؤال", "Question")) })
                    OutlinedTextField(value = back, onValueChange = { back = it }, label = { Text(strings.pick("پاسخ", "Answer")) })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (front.isNotBlank() && back.isNotBlank()) vm.addFlashcard(subject, front, back)
                    showAddCard = false
                }) { Text(strings.save) }
            },
            dismissButton = { OutlinedButton(onClick = { showAddCard = false }) { Text(strings.cancel) } }
        )
    }
}
