package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DateTimeUtils
import com.example.core.ShadowStrings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ShadowCard
import com.example.ui.components.ShadowScreenHeader
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ShadowGraphite
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ShadowViewModel

@Composable
fun WorkspaceScreen(
    vm: ShadowViewModel,
    strings: ShadowStrings,
    onBack: () -> Unit
) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()

    var tab by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var titleInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }
    var delayMinutes by remember { mutableStateOf("60") }
    var confirmDelete by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { titleInput = ""; bodyInput = ""; delayMinutes = "60"; showAdd = true },
                containerColor = ElectricBlue,
                contentColor = TextPrimary,
                modifier = Modifier.testTag("workspace_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add")
            }
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            ShadowScreenHeader(
                title = strings.pick("فضای کاری من", "Personal Workspace"),
                subtitle = strings.pick("ذخیره‌سازی محلی آفلاین", "Stored locally offline"),
                onBack = onBack
            )

            TabRow(selectedTabIndex = tab, containerColor = ShadowGraphite, contentColor = ElectricCyan) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(strings.pick("کارها (${tasks.size})", "Tasks (${tasks.size})")) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(strings.pick("یادداشت‌ها (${notes.size})", "Notes (${notes.size})")) })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(strings.pick("یادآوری‌ها (${reminders.size})", "Reminders (${reminders.size})")) })
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                when (tab) {
                    0 -> {
                        if (tasks.isEmpty()) item { EmptyHint(strings.pick("هنوز کاری اضافه نشده.", "No tasks yet.")) }
                        items(tasks, key = { it.id }) { t ->
                            ShadowCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = t.isCompleted, onCheckedChange = { vm.toggleTask(t) })
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            t.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (t.isCompleted) TextMuted else TextPrimary,
                                            textDecoration = if (t.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        if (t.notes.isNotBlank()) Text(t.notes, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    }
                                    IconButton(onClick = { confirmDelete = t.title to { vm.deleteTask(t) } }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StatusError)
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (notes.isEmpty()) item { EmptyHint(strings.pick("هنوز یادداشتی ثبت نشده.", "No notes yet.")) }
                        items(notes, key = { it.id }) { n ->
                            ShadowCard {
                                Row(verticalAlignment = Alignment.Top) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(n.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Spacer(Modifier.height(4.dp))
                                        Text(n.content, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                        Spacer(Modifier.height(4.dp))
                                        Text(DateTimeUtils.formatDateTime(n.updatedAtMs, strings.isPersian), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                    IconButton(onClick = { confirmDelete = n.title to { vm.deleteNote(n) } }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StatusError)
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        if (reminders.isEmpty()) item { EmptyHint(strings.pick("یادآوری فعالی وجود ندارد.", "No reminders scheduled.")) }
                        items(reminders, key = { it.id }) { r ->
                            ShadowCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(r.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(DateTimeUtils.formatDateTime(r.triggerAtMs, strings.isPersian), style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                                    }
                                    Switch(checked = r.isActive, onCheckedChange = { vm.toggleReminder(r) })
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(onClick = { confirmDelete = r.title to { vm.deleteReminder(r) } }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StatusError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = ShadowGraphite,
            title = {
                Text(
                    when (tab) {
                        0 -> strings.pick("کار جدید", "New Task")
                        1 -> strings.pick("یادداشت جدید", "New Note")
                        else -> strings.pick("یادآوری جدید", "New Reminder")
                    },
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleInput, onValueChange = { titleInput = it }, label = { Text(strings.pick("عنوان", "Title")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bodyInput, onValueChange = { bodyInput = it }, label = { Text(strings.pick("توضیحات", "Details")) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    if (tab == 2) {
                        OutlinedTextField(value = delayMinutes, onValueChange = { delayMinutes = it.filter { c -> c.isDigit() } }, label = { Text(strings.pick("زمان به دقیقه از الان", "Minutes from now")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (titleInput.isNotBlank()) {
                        when (tab) {
                            0 -> vm.addTask(titleInput, bodyInput)
                            1 -> vm.addNote(titleInput, bodyInput)
                            2 -> vm.addReminder(titleInput, bodyInput, delayMinutes.toIntOrNull()?.coerceAtLeast(1) ?: 60)
                        }
                    }
                    showAdd = false
                }) { Text(strings.save) }
            },
            dismissButton = { OutlinedButton(onClick = { showAdd = false }) { Text(strings.cancel) } }
        )
    }

    confirmDelete?.let { (label, action) ->
        ConfirmActionDialog(
            title = strings.pick("تأیید حذف", "Confirm Delete"),
            message = strings.pick("آیا «$label» حذف شود؟", "Delete \"$label\"?"),
            confirmText = strings.delete,
            cancelText = strings.cancel,
            isDestructive = true,
            onConfirm = { action(); confirmDelete = null },
            onDismiss = { confirmDelete = null }
        )
    }
}

@Composable
private fun EmptyHint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = TextMuted, modifier = Modifier.padding(vertical = 20.dp))
}
