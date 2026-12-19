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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.DateTimeUtils
import com.example.core.ShadowStrings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.ShadowCard
import com.example.ui.components.ShadowScreenHeader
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
import kotlinx.coroutines.launch

@Composable
fun SecurityHistoryScreen(
    vm: ShadowViewModel,
    strings: ShadowStrings,
    onBack: () -> Unit
) {
    val permissions by vm.permissions.collectAsStateWithLifecycle()
    val logs by vm.actionLogs.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var exportJson by remember { mutableStateOf<String?>(null) }
    var confirmClearLogs by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.refreshDeviceAndPermissions() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ShadowScreenHeader(
                title = strings.pick("امنیت، مجوزها و تاریخچه", "Security & Action History"),
                subtitle = strings.pick("وضعیت واقعی مجوزهای اندروید و گزارش عملیات", "Live Android permission states & action audit log"),
                onBack = onBack
            )
        }

        // Permissions List
        item { Text(strings.pick("مرکز مدیریت مجوزها", "Permission Center"), style = MaterialTheme.typography.titleMedium, color = TextPrimary) }
        items(permissions, key = { it.id }) { p ->
            ShadowCard(glowAccent = if (p.isGranted) StatusSuccess else StatusWarning) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.pick(p.titleFa, p.titleEn), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Icon(
                        imageVector = if (p.isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.Security,
                        contentDescription = null,
                        tint = if (p.isGranted) StatusSuccess else StatusWarning
                    )
                }
                Text(strings.pick(p.purposeFa, p.purposeEn), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Text(
                    strings.pick("وضعیت: ${if (p.isGranted) "فعال" else "غیرفعال"} • کاربرد: ${p.featureFa}", "Status: ${if (p.isGranted) "Granted" else "Not granted"} • Feature: ${p.featureEn}"),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (p.isGranted) StatusSuccess else TextMuted
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { vm.permissionManager.openAppDetailsSettings() },
                    border = BorderStroke(1.dp, ElectricCyan),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.pick("تنظیمات مجوز اپ", "App Permissions"), color = ElectricCyan)
                }
                OutlinedButton(
                    onClick = { vm.permissionManager.openNotificationSettings() },
                    border = BorderStroke(1.dp, ShadowSurfaceBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.pick("تنظیمات اعلان", "Notifications"), color = TextPrimary)
                }
            }
        }

        // Privacy Controls
        item {
            ShadowCard(glowAccent = ElectricCyan) {
                Text(strings.pick("حریم خصوصی و خروجی داده", "Privacy & Data Export"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { scope.launch { exportJson = vm.exportLocalDataJson() } },
                        border = BorderStroke(1.dp, ElectricCyan),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = ElectricCyan)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.pick("خروجی JSON", "Export JSON"), color = ElectricCyan)
                    }
                    OutlinedButton(
                        onClick = { confirmClearLogs = true },
                        border = BorderStroke(1.dp, StatusError),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StatusError)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.pick("پاک کردن لاگ", "Clear Logs"), color = StatusError)
                    }
                }
            }
        }

        // Action History Log
        item {
            Text(strings.pick("گزارش کامل اجرای عملیات (${logs.size})", "Full Action Log (${logs.size})"), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
        items(logs, key = { it.id }) { log ->
            val col = when (log.status) {
                "SUCCESS" -> StatusSuccess
                "FAILED" -> StatusError
                else -> StatusWarning
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ShadowGraphite,
                border = BorderStroke(1.dp, ShadowSurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${log.toolName} (${log.status})", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = col)
                        Text(DateTimeUtils.formatDateTime(log.timestampMs, strings.isPersian), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    Text(log.resultSummary, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    if (!log.errorDetails.isNullOrBlank()) {
                        Text(log.errorDetails, style = MaterialTheme.typography.labelSmall, color = StatusError)
                    }
                }
            }
        }
    }

    exportJson?.let { json ->
        AlertDialog(
            onDismissRequest = { exportJson = null },
            containerColor = ShadowGraphite,
            title = { Text(strings.pick("خروجی داده‌های محلی (JSON)", "Local Data Export (JSON)"), color = TextPrimary) },
            text = {
                Text(
                    json,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    modifier = Modifier.height(260.dp).verticalScroll(rememberScrollState())
                )
            },
            confirmButton = { Button(onClick = { exportJson = null }) { Text(strings.close) } }
        )
    }

    if (confirmClearLogs) {
        ConfirmActionDialog(
            title = strings.pick("پاک‌سازی گزارش عملیات", "Clear Action History"),
            message = strings.pick("تمام تاریخچه اجرای عملیات پاک شود؟", "Delete all action log entries?"),
            confirmText = strings.clear,
            cancelText = strings.cancel,
            isDestructive = true,
            onConfirm = { vm.clearActionLogs(); confirmClearLogs = false },
            onDismiss = { confirmClearLogs = false }
        )
    }
}
