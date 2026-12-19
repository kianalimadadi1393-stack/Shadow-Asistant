package com.example

import android.app.Application
import com.example.action.CommandInterpreter
import com.example.action.EvaluationSuite
import com.example.action.ToolRegistry
import com.example.ai.CloudGeminiProvider
import com.example.ai.LocalShadowAi
import com.example.core.NetworkMonitor
import com.example.data.local.ShadowDatabase
import com.example.data.prefs.UserPreferences
import com.example.data.repository.ShadowRepository
import com.example.system.AppLauncherManager
import com.example.system.CodeWorkspaceManager
import com.example.system.FileAssistantManager
import com.example.system.ReminderScheduler
import com.example.system.SecurityPermissionManager
import com.example.system.SystemActionsManager

class ShadowApplication : Application() {
    val database by lazy { ShadowDatabase.getInstance(this) }
    val repository by lazy { ShadowRepository(database.shadowDao()) }
    val preferences by lazy { UserPreferences(this) }
    val networkMonitor by lazy { NetworkMonitor(this) }
    val appLauncher by lazy { AppLauncherManager(this) }
    val systemActions by lazy { SystemActionsManager(this) }
    val fileAssistant by lazy { FileAssistantManager(this) }
    val codeWorkspace by lazy { CodeWorkspaceManager() }
    val reminderScheduler by lazy { ReminderScheduler(this) }
    val permissionManager by lazy { SecurityPermissionManager(this) }
    val toolRegistry by lazy { ToolRegistry() }
    val commandInterpreter by lazy { CommandInterpreter(toolRegistry) }
    val evaluationSuite by lazy { EvaluationSuite(commandInterpreter) }
    val localAi by lazy { LocalShadowAi() }
    val cloudGemini by lazy { CloudGeminiProvider() }
}
