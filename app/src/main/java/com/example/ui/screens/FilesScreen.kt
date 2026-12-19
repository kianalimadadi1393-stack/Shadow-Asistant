package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DateTimeUtils
import com.example.core.ShadowStrings
import com.example.system.SafFileItem
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ShadowCard
import com.example.ui.components.ShadowScreenHeader
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ShadowGraphite
import com.example.ui.theme.ShadowSurfaceBorder
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ShadowViewModel

@Composable
fun FilesScreen(
    vm: ShadowViewModel,
    strings: ShadowStrings
) {
    val fileState by vm.fileState.collectAsStateWithLifecycle()
    val opLogs by vm.fileOpLogs.collectAsStateWithLifecycle()

    val pickFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) vm.onSafFolderPicked(uri)
    }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<SafFileItem?>(null) }
    var copyTarget by remember { mutableStateOf<SafFileItem?>(null) }
    var deleteTarget by remember { mutableStateOf<SafFileItem?>(null) }
    var textInput by remember { mutableStateOf("") }
    var contentInput by remember { mutableStateOf("") }

    val filtered = remember(fileState.items, fileState.query) {
        val q = fileState.query.trim().lowercase()
        fileState.items.filter { q.isBlank() || it.name.lowercase().contains(q) }
    }

    Column(modifier = Modifier.fillMaxSize().testTag("files_screen")) {
        ShadowScreenHeader(
            title = strings.navFiles,
            subtitle = if (fileState.rootTreeUri == null) {
                strings.pick("دسترسی ایمن با Storage Access Framework", "Scoped access via Storage Access Framework")
            } else {
                fileState.folderStack.joinToString(" / ") { it.second }
            },
            trailing = {
                if (fileState.folderStack.size > 1) {
                    IconButton(onClick = { vm.navigateSafUp() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Up", tint = ElectricCyan)
                    }
                }
                IconButton(
                    onClick = { pickFolderLauncher.launch(null) },
                    modifier = Modifier.testTag("files_pick_folder_button")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = "Pick folder", tint = ElectricCyan)
                }
            }
        )

        if (fileState.rootTreeUri == null) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                ShadowCard(glowAccent = ElectricBlue) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            strings.pick("یک پوشه مجاز انتخاب کنید", "Select an Authorized Folder"),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            strings.pick(
                                "Shadow بدون دسترسی گسترده به حافظه کار می‌کند و فقط فایل‌های داخل پوشه انتخاب‌شده را مدیریت می‌کند.",
                                "Shadow uses scoped SAF access — never broad storage permissions or private data from other apps."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { pickFolderLauncher.launch(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier.testTag("files_select_folder_cta")
                        ) {
                            Text(strings.pick("انتخاب پوشه", "Choose Folder"), color = TextPrimary)
                        }
                    }
                }
            }
        } else {
            // Toolbar + Search
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = fileState.query,
                    onValueChange = { vm.setFileSearchQuery(it) },
                    placeholder = { Text(strings.search, color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ShadowGraphite,
                        unfocusedContainerColor = ShadowGraphite,
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = ShadowSurfaceBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { textInput = ""; showNewFolderDialog = true }) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New Folder", tint = StatusWarning)
                }
                IconButton(onClick = { textInput = "note.txt"; contentInput = ""; showNewFileDialog = true }) {
                    Icon(Icons.Rounded.NoteAdd, contentDescription = "New File", tint = ElectricCyan)
                }
            }

            if (fileState.isLoading) {
                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricCyan)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.documentId }) { item ->
                    ShadowCard(
                        onClick = {
                            if (item.isDirectory) vm.enterSafFolder(item)
                            else vm.previewSafFile(item)
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isDirectory) Icons.Rounded.Folder else Icons.Rounded.Description,
                                contentDescription = null,
                                tint = if (item.isDirectory) StatusWarning else ElectricCyan,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val sizeStr = if (item.isDirectory) strings.pick("پوشه", "Folder")
                                else DateTimeUtils.formatFileSize(item.sizeBytes, strings.isPersian)
                                Text(sizeStr, style = MaterialTheme.typography.labelMedium, color = TextMuted)
                            }
                            if (!item.isDirectory) {
                                IconButton(onClick = { vm.sendFileToCodeWorkspace(item) }) {
                                    Icon(Icons.Rounded.Code, contentDescription = "Analyze", tint = ElectricBlue, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { textInput = "copy_${item.name}"; copyTarget = item }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = TextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { textInput = item.name; renameTarget = item }) {
                                Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename", tint = TextSecondary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { deleteTarget = item }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StatusError, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (opLogs.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            strings.pick("تاریخچه عملیات فایل", "Operation History"),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    items(opLogs.take(6), key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ShadowGraphite,
                            border = BorderStroke(1.dp, ShadowSurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${log.operation} • ${log.targetName}", style = MaterialTheme.typography.labelLarge, color = if (log.succeeded) StatusSuccess else StatusError)
                                    Text(log.details, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // File Preview Dialog
    if (fileState.previewFileName != null && fileState.previewContent != null) {
        AlertDialog(
            onDismissRequest = { vm.closeFilePreview() },
            containerColor = ShadowGraphite,
            title = { Text(fileState.previewFileName.orEmpty(), color = TextPrimary) },
            text = {
                Text(
                    text = fileState.previewContent.orEmpty(),
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    modifier = Modifier.verticalScroll(rememberScrollState()).height(260.dp)
                )
            },
            confirmButton = {
                Button(onClick = { vm.closeFilePreview() }) { Text(strings.close) }
            }
        )
    }

    // New Folder Dialog
    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = ShadowGraphite,
            title = { Text(strings.pick("ایجاد پوشه جدید", "New Folder"), color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text(strings.pick("نام پوشه", "Folder name")) },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (textInput.isNotBlank()) vm.createSafFolder(textInput)
                    showNewFolderDialog = false
                }) { Text(strings.confirm) }
            },
            dismissButton = { OutlinedButton(onClick = { showNewFolderDialog = false }) { Text(strings.cancel) } }
        )
    }

    // New File Dialog
    if (showNewFileDialog) {
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            containerColor = ShadowGraphite,
            title = { Text(strings.pick("ایجاد فایل جدید", "New Text File"), color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = textInput, onValueChange = { textInput = it }, label = { Text(strings.pick("نام فایل", "File name")) }, singleLine = true)
                    OutlinedTextField(value = contentInput, onValueChange = { contentInput = it }, label = { Text(strings.pick("محتوا", "Content")) }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (textInput.isNotBlank()) vm.createSafFile(textInput, contentInput)
                    showNewFileDialog = false
                }) { Text(strings.save) }
            },
            dismissButton = { OutlinedButton(onClick = { showNewFileDialog = false }) { Text(strings.cancel) } }
        )
    }

    // Rename Dialog
    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = ShadowGraphite,
            title = { Text(strings.pick("تغییر نام (تأیید کاربر)", "Confirm Rename"), color = TextPrimary) },
            text = { OutlinedTextField(value = textInput, onValueChange = { textInput = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (textInput.isNotBlank()) vm.renameSafItem(target, textInput)
                    renameTarget = null
                }) { Text(strings.confirm) }
            },
            dismissButton = { OutlinedButton(onClick = { renameTarget = null }) { Text(strings.cancel) } }
        )
    }

    // Copy Dialog
    copyTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { copyTarget = null },
            containerColor = ShadowGraphite,
            title = { Text(strings.pick("کپی فایل (تأیید کاربر)", "Confirm Copy"), color = TextPrimary) },
            text = { OutlinedTextField(value = textInput, onValueChange = { textInput = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (textInput.isNotBlank()) vm.copySafItem(target, textInput)
                    copyTarget = null
                }) { Text(strings.confirm) }
            },
            dismissButton = { OutlinedButton(onClick = { copyTarget = null }) { Text(strings.cancel) } }
        )
    }

    // Delete Confirmation Dialog (strictly explicit confirmation)
    deleteTarget?.let { target ->
        ConfirmActionDialog(
            title = strings.pick("تأیید حذف دائمی", "Confirm Permanent Delete"),
            message = strings.pick(
                "آیا مطمئن هستید که می‌خواهید «${target.name}» برای همیشه حذف شود؟",
                "Are you sure you want to permanently delete \"${target.name}\"?"
            ),
            confirmText = strings.delete,
            cancelText = strings.cancel,
            isDestructive = true,
            onConfirm = {
                vm.deleteSafItem(target)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
