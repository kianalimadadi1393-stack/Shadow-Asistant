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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.example.core.ShadowStrings
import com.example.ui.components.ShadowCard
import com.example.ui.components.ShadowScreenHeader
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.ShadowGraphite
import com.example.ui.theme.StatusError
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ShadowViewModel

@Composable
fun MemoryAliasesScreen(
    vm: ShadowViewModel,
    strings: ShadowStrings,
    onBack: () -> Unit
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val memories by vm.memories.collectAsStateWithLifecycle()
    val aliases by vm.aliases.collectAsStateWithLifecycle()

    var showAddMem by remember { mutableStateOf(false) }
    var showAddAlias by remember { mutableStateOf(false) }
    var memCat by remember { mutableStateOf("preference") }
    var memContent by remember { mutableStateOf("") }
    var aliasTrigger by remember { mutableStateOf("") }
    var aliasCommands by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ShadowScreenHeader(
                title = strings.pick("حافظه و دستورات سفارشی", "Memory & Custom Aliases"),
                subtitle = strings.pick("کنترل کامل کاربر روی اطلاعات ذخیره‌شده محلی", "User-controlled local memory & command aliases"),
                onBack = onBack
            )
        }

        // Memory master toggle
        item {
            ShadowCard(glowAccent = ElectricCyan) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.pick("استفاده از حافظه محلی", "Enable Memory Retrieval"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            strings.pick("رمز عبور یا کلیدهای حساس هرگز ذخیره نمی‌شوند.", "Passwords and tokens are never stored."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Switch(checked = settings.memoryEnabled, onCheckedChange = { vm.setMemoryEnabled(it) })
                }
            }
        }

        // Long-term Memories
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.pick("حافظه‌های تأییدشده (${memories.size})", "Saved Memories (${memories.size})"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                OutlinedButton(onClick = { memCat = "preference"; memContent = ""; showAddMem = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(4.dp))
                    Text(strings.pick("افزودن", "Add"), color = ElectricCyan)
                }
            }
        }

        if (memories.isEmpty()) {
            item { Text(strings.pick("حافظه بلندمدتی ثبت نشده است.", "No saved memories yet."), color = TextMuted) }
        } else {
            items(memories, key = { it.id }) { mem ->
                ShadowCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mem.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            Text(mem.content, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                        Switch(checked = mem.isApproved, onCheckedChange = { vm.toggleMemoryApproval(mem) })
                        IconButton(onClick = { vm.deleteMemory(mem) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StatusError)
                        }
                    }
                }
            }
        }

        // Custom Command Aliases
        item {
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(strings.pick("دستورات سفارشی (${aliases.size})", "Custom Aliases (${aliases.size})"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                OutlinedButton(onClick = { aliasTrigger = ""; aliasCommands = ""; showAddAlias = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = NeonPurpleBright)
                    Spacer(Modifier.width(4.dp))
                    Text(strings.pick("افزودن", "Add"), color = NeonPurpleBright)
                }
            }
        }

        items(aliases, key = { it.id }) { alias ->
            ShadowCard(glowAccent = NeonPurpleBright) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("«${alias.triggerPhrase}»", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(alias.commandsCsv.replace("|", " → "), style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                    }
                    IconButton(onClick = { vm.handleCommandInput(alias.triggerPhrase, openAutonomousIfMulti = true) }) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Run", tint = ElectricCyan)
                    }
                    IconButton(onClick = { vm.deleteAlias(alias) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StatusError)
                    }
                }
            }
        }
    }

    if (showAddMem) {
        AlertDialog(
            onDismissRequest = { showAddMem = false },
            containerColor = ShadowGraphite,
            title = { Text(strings.pick("افزودن حافظه", "Add Memory"), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = memCat, onValueChange = { memCat = it }, label = { Text(strings.pick("دسته (preference/project/fact)", "Category")) }, singleLine = true)
                    OutlinedTextField(value = memContent, onValueChange = { memContent = it }, label = { Text(strings.pick("محتوا", "Content")) }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (memContent.isNotBlank()) vm.addMemory(memCat.ifBlank { "preference" }, memContent)
                    showAddMem = false
                }) { Text(strings.save) }
            },
            dismissButton = { OutlinedButton(onClick = { showAddMem = false }) { Text(strings.cancel) } }
        )
    }

    if (showAddAlias) {
        AlertDialog(
            onDismissRequest = { showAddAlias = false },
            containerColor = ShadowGraphite,
            title = { Text(strings.pick("ساخت دستور سفارشی", "New Custom Alias"), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = aliasTrigger, onValueChange = { aliasTrigger = it }, label = { Text(strings.pick("عبارت کلیدی", "Trigger phrase")) }, singleLine = true)
                    OutlinedTextField(
                        value = aliasCommands,
                        onValueChange = { aliasCommands = it },
                        label = { Text(strings.pick("مراحل جداشده با |", "Steps separated by |")) },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val steps = aliasCommands.split("|").map { it.trim() }.filter { it.isNotBlank() }
                    if (aliasTrigger.isNotBlank() && steps.isNotEmpty()) {
                        vm.addAlias(aliasTrigger, "Custom workflow", steps)
                    }
                    showAddAlias = false
                }) { Text(strings.save) }
            },
            dismissButton = { OutlinedButton(onClick = { showAddAlias = false }) { Text(strings.cancel) } }
        )
    }
}
