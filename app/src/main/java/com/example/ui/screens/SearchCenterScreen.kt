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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.core.ShadowStrings
import com.example.ui.components.ShadowCard
import com.example.ui.components.ShadowScreenHeader
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ShadowGraphite
import com.example.ui.theme.ShadowSurfaceBorder
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ShadowViewModel

@Composable
fun SearchCenterScreen(
    vm: ShadowViewModel,
    strings: ShadowStrings,
    onBack: () -> Unit
) {
    val apps by vm.installedApps.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val isOnline by vm.isOnline.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()

    val appMatches = remember(apps, q) {
        if (q.isBlank()) emptyList() else apps.filter { it.label.lowercase().contains(q) }.take(6)
    }
    val noteMatches = remember(notes, q) {
        if (q.isBlank()) emptyList() else notes.filter { it.title.lowercase().contains(q) || it.content.lowercase().contains(q) }.take(6)
    }
    val taskMatches = remember(tasks, q) {
        if (q.isBlank()) emptyList() else tasks.filter { it.title.lowercase().contains(q) }.take(6)
    }
    val remMatches = remember(reminders, q) {
        if (q.isBlank()) emptyList() else reminders.filter { it.title.lowercase().contains(q) }.take(6)
    }
    val chatMatches = remember(messages, q) {
        if (q.isBlank()) emptyList() else messages.filter { it.content.lowercase().contains(q) }.take(5)
    }

    Column(modifier = Modifier.fillMaxSize().testTag("search_center_screen")) {
        ShadowScreenHeader(
            title = strings.pick("مرکز جست‌وجو", "Search Center"),
            subtitle = strings.pick("ابتدا محلی و آفلاین، وب فقط با درخواست شما", "Local-first search • Web only on request"),
            onBack = onBack
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(strings.search, color = TextMuted) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ElectricCyan) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ShadowGraphite,
                unfocusedContainerColor = ShadowGraphite,
                focusedBorderColor = ElectricCyan,
                unfocusedBorderColor = ShadowSurfaceBorder,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (q.isNotBlank()) {
                item {
                    ShadowCard(glowAccent = if (isOnline) ElectricBlue else StatusWarning) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (isOnline) Icons.Rounded.Public else Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = if (isOnline) ElectricCyan else StatusWarning
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isOnline) strings.pick("جست‌وجوی وب اختیاری", "Optional Web Search")
                                    else strings.pick("آفلاین — جست‌وجوی وب در دسترس نیست", "Offline — Web search unavailable"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    strings.pick("عبارت فقط پس از زدن دکمه در مرورگر باز می‌شود.", "Query is only sent when you open it in the browser."),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        if (isOnline) {
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { vm.systemActions.openWebSearch(query) },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                            ) {
                                Text(strings.pick("باز کردن نتایج وب در مرورگر", "Search Web in Browser"))
                            }
                        }
                    }
                }
            }

            if (appMatches.isNotEmpty()) {
                item { Text(strings.pick("برنامه‌ها (${appMatches.size})", "Apps (${appMatches.size})"), style = MaterialTheme.typography.titleMedium, color = ElectricCyan) }
                items(appMatches, key = { "app_${it.packageName}" }) { app ->
                    ShadowCard(onClick = { vm.launchInstalledApp(app.packageName) }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = ElectricCyan)
                            Text(app.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                    }
                }
            }
            if (taskMatches.isNotEmpty()) {
                item { Text(strings.pick("کارها (${taskMatches.size})", "Tasks (${taskMatches.size})"), style = MaterialTheme.typography.titleMedium, color = ElectricCyan) }
                items(taskMatches, key = { "task_${it.id}" }) { t ->
                    ShadowCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Checklist, contentDescription = null, tint = ElectricBlue)
                            Text(t.title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        }
                    }
                }
            }
            if (noteMatches.isNotEmpty()) {
                item { Text(strings.pick("یادداشت‌ها (${noteMatches.size})", "Notes (${noteMatches.size})"), style = MaterialTheme.typography.titleMedium, color = ElectricCyan) }
                items(noteMatches, key = { "note_${it.id}" }) { n ->
                    ShadowCard {
                        Text(n.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(n.content, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2)
                    }
                }
            }
            if (remMatches.isNotEmpty()) {
                item { Text(strings.pick("یادآوری‌ها (${remMatches.size})", "Reminders (${remMatches.size})"), style = MaterialTheme.typography.titleMedium, color = ElectricCyan) }
                items(remMatches, key = { "rem_${it.id}" }) { r ->
                    ShadowCard {
                        Text(r.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                }
            }
            if (chatMatches.isNotEmpty()) {
                item { Text(strings.pick("تاریخچه گفت‌وگو (${chatMatches.size})", "Chat History (${chatMatches.size})"), style = MaterialTheme.typography.titleMedium, color = ElectricCyan) }
                items(chatMatches, key = { "chat_${it.id}" }) { m ->
                    ShadowCard {
                        Text(m.content, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 3)
                    }
                }
            }
        }
    }
}
