package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ShadowApplication
import com.example.action.ActionPlan
import com.example.action.ActionStep
import com.example.action.ActionType
import com.example.action.BenchmarkResult
import com.example.action.PlanStatus
import com.example.action.SessionContext
import com.example.action.StepStatus
import com.example.ai.AiRequest
import com.example.ai.AiStreamEvent
import com.example.ai.ConversationTurn
import com.example.core.AppLanguage
import com.example.core.DateTimeUtils
import com.example.core.ResponseStyle
import com.example.data.local.AliasEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.FlashcardEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.TaskEntity
import com.example.data.prefs.ShadowSettings
import com.example.system.CodeAnalysisReport
import com.example.system.DeviceSnapshot
import com.example.system.InstalledAppInfo
import com.example.system.PermissionStatusItem
import com.example.system.SafFileItem
import com.example.system.VoiceAssistantManager
import com.example.system.VoiceState
import com.example.ui.navigation.ShadowRouteNames
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FileBrowserState(
    val rootTreeUri: Uri? = null,
    val folderStack: List<Pair<String, String>> = emptyList(), // (docId, displayName)
    val items: List<SafFileItem> = emptyList(),
    val query: String = "",
    val isLoading: Boolean = false,
    val previewFileName: String? = null,
    val previewContent: String? = null,
    val errorMessage: String? = null
)

data class CodeWorkspaceState(
    val fileName: String = "shadow_demo.py",
    val codeText: String = "x = 12\ny = 8\nprint(\"Result:\")\nprint(x + y)\n",
    val originalSnapshot: String = "",
    val proposedCode: String = "",
    val report: CodeAnalysisReport? = null,
    val sandboxOutput: String? = null,
    val sandboxError: String? = null,
    val diffPreview: String? = null
)

data class FocusTimerState(
    val totalMinutes: Int = 25,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val label: String = "Focus Session"
)

class ShadowViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ShadowApplication
    private val repo = app.repository
    private val prefs = app.preferences
    private val networkMonitor = app.networkMonitor
    val appLauncher = app.appLauncher
    val systemActions = app.systemActions
    val fileAssistant = app.fileAssistant
    val codeWorkspace = app.codeWorkspace
    val reminderScheduler = app.reminderScheduler
    val permissionManager = app.permissionManager
    val toolRegistry = app.toolRegistry

    // Navigation event channel for autonomous actions that open in-app screens
    private val _navigateTo = MutableStateFlow<String?>(null)
    val navigateTo: StateFlow<String?> = _navigateTo.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Reactive persistent flows
    val settings: StateFlow<ShadowSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ShadowSettings())

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
    val messages = repo.messages.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val actionLogs = repo.actionLogs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tasks = repo.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val notes = repo.notes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val reminders = repo.reminders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val memories = repo.memories.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val aliases = repo.aliases.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val flashcards = repo.flashcards.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val focusSessions = repo.focusSessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val fileOpLogs = repo.fileOpLogs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live installed apps
    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _appsLoading = MutableStateFlow(false)
    val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

    // Device snapshot
    private val _deviceSnapshot = MutableStateFlow(systemActions.readDeviceSnapshot())
    val deviceSnapshot: StateFlow<DeviceSnapshot> = _deviceSnapshot.asStateFlow()

    // Permissions snapshot
    private val _permissions = MutableStateFlow<List<PermissionStatusItem>>(emptyList())
    val permissions: StateFlow<List<PermissionStatusItem>> = _permissions.asStateFlow()

    // Chat streaming state
    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isAiThinking = MutableStateFlow(false)
    val isAiThinking: StateFlow<Boolean> = _isAiThinking.asStateFlow()

    private val _lastAiError = MutableStateFlow<String?>(null)
    val lastAiError: StateFlow<String?> = _lastAiError.asStateFlow()

    // Autonomous Execution Engine state
    private val _currentPlan = MutableStateFlow<ActionPlan?>(null)
    val currentPlan: StateFlow<ActionPlan?> = _currentPlan.asStateFlow()

    private val _sessionContext = MutableStateFlow(SessionContext())
    private var executionJob: Job? = null

    // File browser state
    private val _fileState = MutableStateFlow(FileBrowserState())
    val fileState: StateFlow<FileBrowserState> = _fileState.asStateFlow()

    // Code workspace state
    private val _codeState = MutableStateFlow(CodeWorkspaceState())
    val codeState: StateFlow<CodeWorkspaceState> = _codeState.asStateFlow()

    // Focus timer state
    private val _focusTimer = MutableStateFlow(FocusTimerState())
    val focusTimer: StateFlow<FocusTimerState> = _focusTimer.asStateFlow()
    private var timerJob: Job? = null

    // Benchmark result
    private val _benchmarkResult = MutableStateFlow<BenchmarkResult?>(null)
    val benchmarkResult: StateFlow<BenchmarkResult?> = _benchmarkResult.asStateFlow()

    // Voice assistant
    val voiceManager: VoiceAssistantManager = VoiceAssistantManager(application) { spokenText ->
        handleCommandInput(spokenText, fromVoice = true, openAutonomousIfMulti = true)
    }
    val voiceState: StateFlow<VoiceState> = voiceManager.state
    val voicePartialText: StateFlow<String> = voiceManager.partialText
    val voiceRmsLevel: StateFlow<Float> = voiceManager.rmsLevel
    val voiceError: StateFlow<String?> = voiceManager.errorMessage

    init {
        refreshInstalledApps()
        refreshDeviceAndPermissions()
        seedStarterAliasIfEmpty()
        viewModelScope.launch {
            val savedUri = prefs.settingsFlow.first().savedFolderUri
            if (!savedUri.isNullOrBlank()) {
                runCatching { loadSafFolder(Uri.parse(savedUri), persist = false) }
            }
        }
    }

    private fun isFa(): Boolean = settings.value.language == AppLanguage.PERSIAN

    private fun seedStarterAliasIfEmpty() {
        viewModelScope.launch {
            if (repo.getAllAliases().isEmpty()) {
                repo.addAlias(
                    trigger = "حالت مطالعه",
                    description = "باز کردن بخش مطالعه و تنظیم تایمر تمرکز ۲۵ دقیقه‌ای",
                    commands = listOf("حالت مطالعه")
                )
            }
        }
    }

    fun consumeNavigation() { _navigateTo.value = null }
    fun consumeToast() { _toastMessage.value = null }
    fun showMessage(msg: String) { _toastMessage.value = msg }

    fun refreshDeviceAndPermissions() {
        _deviceSnapshot.value = systemActions.readDeviceSnapshot()
        _permissions.value = permissionManager.getPermissionSnapshot(
            hasSafFolder = _fileState.value.rootTreeUri != null
        )
        networkMonitor.refresh()
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _appsLoading.value = true
            _installedApps.value = appLauncher.getInstalledApps(includeIcons = true)
            _appsLoading.value = false
        }
    }

    // ---------- Settings & Preferences ----------
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { prefs.setLanguage(lang) }
    fun setAssistantName(name: String) = viewModelScope.launch { prefs.setAssistantName(name) }
    fun setResponseStyle(style: ResponseStyle) = viewModelScope.launch { prefs.setResponseStyle(style) }
    fun setVoiceSpeed(speed: Float) = viewModelScope.launch { prefs.setVoiceSpeed(speed) }
    fun setAutoSpeak(enabled: Boolean) = viewModelScope.launch { prefs.setAutoSpeak(enabled) }
    fun setMemoryEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setMemoryEnabled(enabled) }
    fun setCloudAiApproved(approved: Boolean) = viewModelScope.launch { prefs.setCloudAiApproved(approved) }
    fun setForceOfflineMode(forced: Boolean) = viewModelScope.launch { prefs.setForceOfflineMode(forced) }
    fun setPanelVisibility(panel: String, visible: Boolean) = viewModelScope.launch {
        prefs.setPanelVisibility(panel, visible)
    }
    fun toggleFavoriteApp(pkg: String) = viewModelScope.launch { prefs.toggleFavoritePackage(pkg) }

    fun launchInstalledApp(pkg: String) {
        viewModelScope.launch {
            val start = System.currentTimeMillis()
            val result = appLauncher.launchApp(pkg)
            val dur = System.currentTimeMillis() - start
            result.onSuccess { label ->
                prefs.recordRecentPackage(pkg)
                _sessionContext.update { it.copy(lastOpenedApp = label, lastIntent = ActionType.OPEN_APP) }
                repo.logAction(
                    "open_app", pkg, "android_intent_app",
                    "SUCCESS", "AUTO",
                    if (isFa()) "برنامه $label باز شد." else "Launched $label.",
                    durationMs = dur
                )
            }.onFailure { err ->
                val msg = if (isFa()) "امکان باز کردن این برنامه وجود ندارد." else "Unable to launch app."
                showMessage(msg)
                repo.logAction(
                    "open_app", pkg, "android_intent_app",
                    "FAILED", "AUTO", msg, err.localizedMessage, dur
                )
            }
        }
    }

    // ---------- Voice Controls ----------
    fun toggleVoiceListening() {
        val current = voiceState.value
        when (current) {
            VoiceState.LISTENING -> voiceManager.stopListening()
            VoiceState.SPEAKING -> voiceManager.stopSpeaking()
            else -> voiceManager.startListening(settings.value.language.code)
        }
    }

    fun speakText(text: String) {
        val lang = if (DateTimeUtils.detectPersian(text)) "fa" else settings.value.language.code
        voiceManager.speak(text, lang, settings.value.voiceSpeed)
    }

    fun stopSpeaking() = voiceManager.stopSpeaking()
    fun repeatLastSpeech() = voiceManager.repeatLast(settings.value.language.code, settings.value.voiceSpeed)

    // ---------- Central Command Intake ----------
    fun handleCommandInput(
        rawInput: String,
        fromVoice: Boolean = false,
        openAutonomousIfMulti: Boolean = false,
        forceChatOnly: Boolean = false
    ) {
        val text = rawInput.trim()
        if (text.isBlank()) return

        if (forceChatOnly) {
            sendChatMessage(text, fromVoice)
            return
        }

        viewModelScope.launch {
            val currentAliases = repo.getAllAliases()
            val plan = app.commandInterpreter.plan(
                rawInput = text,
                isPersianDefault = isFa(),
                context = _sessionContext.value,
                aliases = currentAliases
            )

            // Route pure conversation turns directly to chat engine
            if (plan.steps.size == 1 && plan.steps.first().actionType == ActionType.CONVERSATION) {
                sendChatMessage(text, fromVoice)
                return@launch
            }

            // Otherwise execute via SHADOW ACTION CORE (Autonomous Execution Mode)
            repo.addMessage("user", text, if (fromVoice) "Voice Input" else "Command", if (DateTimeUtils.detectPersian(text)) "fa" else settings.value.language.code)
            _currentPlan.value = plan.copy(status = PlanStatus.PLANNING)
            if (openAutonomousIfMulti || plan.steps.size > 1 || plan.steps.any { it.requiresConfirmation }) {
                _navigateTo.value = ShadowRouteNames.AUTONOMOUS
            }
            executePlanFromStep(0)
        }
    }

    // ---------- AI Conversation Engine ----------
    fun sendChatMessage(text: String, speakAfter: Boolean = false) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return

        viewModelScope.launch {
            val lang = if (DateTimeUtils.detectPersian(trimmed)) "fa" else settings.value.language.code
            repo.addMessage("user", trimmed, "User", lang)
            _lastAiError.value = null
            _isAiThinking.value = true
            _streamingReply.value = ""

            val recent = repo.getRecentMessages(12).dropLast(1).map {
                ConversationTurn(isUser = it.role == "user", text = it.content)
            }
            val memContext = if (settings.value.memoryEnabled) {
                repo.getRelevantMemories(trimmed, 4).map { it.content }
            } else emptyList()

            val request = AiRequest(
                prompt = trimmed,
                languageCode = lang,
                responseStyleId = settings.value.responseStyle.id,
                assistantName = settings.value.assistantName,
                history = recent,
                memoryContext = memContext
            )

            val useCloud = settings.value.cloudAiApproved &&
                !settings.value.forceOfflineMode &&
                networkMonitor.refresh()

            val provider = if (useCloud) app.cloudGemini else app.localAi
            var finalReply: String? = null
            var usedLabel = provider.displayName

            provider.respondStream(request).collect { event ->
                when (event) {
                    is AiStreamEvent.Delta -> {
                        _streamingReply.value = event.accumulated
                    }
                    is AiStreamEvent.Completed -> {
                        finalReply = event.text
                        usedLabel = event.providerLabel
                    }
                    is AiStreamEvent.Failed -> {
                        _lastAiError.value = event.message
                    }
                }
            }

            _isAiThinking.value = false
            _streamingReply.value = null

            val replyText = finalReply
            if (!replyText.isNullOrBlank()) {
                repo.addMessage("assistant", replyText, usedLabel, lang)
                if (speakAfter || settings.value.autoSpeakReplies) {
                    speakText(replyText)
                }
            } else if (_lastAiError.value != null) {
                val errMsg = if (lang == "fa") {
                    "خطا از ارائه‌دهنده ابری: ${_lastAiError.value}\nمی‌توانید حالت آفلاین محلی را انتخاب کنید."
                } else {
                    "Cloud AI error: ${_lastAiError.value}\nYou can switch back to Local Offline Core."
                }
                repo.addMessage("assistant", errMsg, "Error", lang)
            }
        }
    }

    fun setMessageFeedback(msgId: Long, feedback: String) = viewModelScope.launch {
        repo.setFeedback(msgId, feedback)
        showMessage(if (isFa()) "بازخورد ثبت شد." else "Feedback saved.")
    }

    fun summarizeConversation() {
        sendChatMessage(if (isFa()) "این گفت‌وگو را خلاصه کن" else "Summarize our conversation")
    }

    // ---------- Autonomous Action Executor ----------
    fun pausePlan() {
        executionJob?.cancel()
        _currentPlan.update { it?.copy(status = PlanStatus.PAUSED) }
    }

    fun resumePlan() {
        val plan = _currentPlan.value ?: return
        val nextIdx = plan.steps.indexOfFirst { it.status == StepStatus.PENDING || it.status == StepStatus.AWAITING_CONFIRMATION }
        if (nextIdx >= 0) executePlanFromStep(nextIdx)
    }

    fun cancelPlan() {
        executionJob?.cancel()
        _currentPlan.update { plan ->
            plan?.copy(
                status = PlanStatus.CANCELLED,
                steps = plan.steps.map {
                    if (it.status == StepStatus.PENDING || it.status == StepStatus.RUNNING || it.status == StepStatus.AWAITING_CONFIRMATION) {
                        it.copy(status = StepStatus.CANCELLED)
                    } else it
                }
            )
        }
    }

    fun approvePendingStep(stepId: String) {
        val plan = _currentPlan.value ?: return
        val idx = plan.steps.indexOfFirst { it.id == stepId }
        if (idx >= 0) {
            executePlanFromStep(idx, approvedStepId = stepId)
        }
    }

    fun rejectPendingStep(stepId: String) {
        val plan = _currentPlan.value ?: return
        val step = plan.steps.firstOrNull { it.id == stepId } ?: return
        viewModelScope.launch {
            repo.logAction(
                step.actionType.id, plan.userGoal, step.toolId,
                "DENIED", "REJECTED",
                if (isFa()) "توسط کاربر رد شد." else "Rejected by user."
            )
        }
        _currentPlan.update { p ->
            p?.copy(
                status = PlanStatus.CANCELLED,
                steps = p.steps.map {
                    if (it.id == stepId) it.copy(
                        status = StepStatus.SKIPPED,
                        resultMessage = if (isFa()) "لغو توسط کاربر" else "Rejected by user"
                    ) else if (it.index > step.index && it.status == StepStatus.PENDING) {
                        it.copy(status = StepStatus.CANCELLED)
                    } else it
                }
            )
        }
    }

    fun retryFailedStep(stepId: String) {
        val plan = _currentPlan.value ?: return
        val idx = plan.steps.indexOfFirst { it.id == stepId }
        if (idx >= 0) {
            updateStep(idx) { it.copy(status = StepStatus.PENDING, errorDetails = null, retries = it.retries + 1) }
            executePlanFromStep(idx)
        }
    }

    private fun executePlanFromStep(startIndex: Int, approvedStepId: String? = null) {
        executionJob?.cancel()
        executionJob = viewModelScope.launch {
            val initial = _currentPlan.value ?: return@launch
            _currentPlan.update { it?.copy(status = PlanStatus.RUNNING, activeStepIndex = startIndex) }

            val outputs = mutableListOf<String>()
            var hadFailure = false

            for (idx in startIndex until initial.steps.size) {
                val step = _currentPlan.value?.steps?.getOrNull(idx) ?: break

                // Gate sensitive operations behind explicit confirmation
                if (step.requiresConfirmation && step.id != approvedStepId) {
                    updateStep(idx) { it.copy(status = StepStatus.AWAITING_CONFIRMATION) }
                    _currentPlan.update { it?.copy(status = PlanStatus.AWAITING_CONFIRMATION, activeStepIndex = idx) }
                    return@launch
                }

                updateStep(idx) { it.copy(status = StepStatus.RUNNING, errorDetails = null) }
                _currentPlan.update { it?.copy(status = PlanStatus.RUNNING, activeStepIndex = idx) }
                val startedAt = System.currentTimeMillis()
                val outcome = runSingleStep(step)
                val duration = System.currentTimeMillis() - startedAt

                val confirmStatus = if (step.requiresConfirmation) "APPROVED" else "AUTO"
                if (outcome.isSuccess) {
                    val msg = outcome.getOrThrow()
                    outputs.add(msg)
                    updateStep(idx) { it.copy(status = StepStatus.SUCCESS, resultMessage = msg) }
                    repo.logAction(step.actionType.id, initial.userGoal, step.toolId, "SUCCESS", confirmStatus, msg, durationMs = duration)
                } else {
                    hadFailure = true
                    val err = outcome.exceptionOrNull()?.localizedMessage ?: "Execution error"
                    val hint = recoveryHintFor(step.actionType)
                    updateStep(idx) { it.copy(status = StepStatus.FAILED, errorDetails = err, recoveryHint = hint) }
                    repo.logAction(step.actionType.id, initial.userGoal, step.toolId, "FAILED", confirmStatus, hint, err, duration)
                    // Stop dependent actions on failure (Task Recovery policy)
                    break
                }
            }

            val finalSummary = outputs.joinToString("\n• ", prefix = if (outputs.isNotEmpty()) "• " else "")
            val status = if (hadFailure) PlanStatus.PARTIAL_FAILURE else PlanStatus.COMPLETED
            _currentPlan.update {
                it?.copy(
                    status = status,
                    activeStepIndex = -1,
                    finalOutput = finalSummary.ifBlank { null }
                )
            }
            if (finalSummary.isNotBlank()) {
                repo.addMessage("assistant", finalSummary, "Action Core", settings.value.language.code)
            }
        }
    }

    private fun updateStep(index: Int, transform: (ActionStep) -> ActionStep) {
        _currentPlan.update { plan ->
            plan?.copy(steps = plan.steps.mapIndexed { i, s -> if (i == index) transform(s) else s })
        }
    }

    private suspend fun runSingleStep(step: ActionStep): Result<String> {
        val fa = isFa()
        return when (step.actionType) {
            ActionType.OPEN_APP -> {
                val query = step.params["query"].orEmpty()
                val match = appLauncher.findBestMatch(query)
                    ?: return Result.failure(
                        IllegalStateException(
                            if (fa) "برنامه‌ای با نام «$query» روی دستگاه پیدا نشد یا قابل اجرا نیست."
                            else "No launchable app matched \"$query\"."
                        )
                    )
                appLauncher.launchApp(match.packageName).map { label ->
                    prefs.recordRecentPackage(match.packageName)
                    _sessionContext.update { it.copy(lastOpenedApp = label, lastIntent = ActionType.OPEN_APP) }
                    if (fa) "درخواست باز کردن «$label» به اندروید ارسال شد."
                    else "Launch intent sent for \"$label\"."
                }
            }
            ActionType.LIST_APPS -> {
                refreshInstalledApps()
                _navigateTo.value = ShadowRouteNames.APPS
                val count = appLauncher.getInstalledApps(includeIcons = false).size
                Result.success(
                    if (fa) "فهرست $count برنامه قابل اجرا آماده و نمایش داده شد."
                    else "Loaded and opened $count launchable apps."
                )
            }
            ActionType.OPEN_SETTINGS -> {
                val section = step.params["section"] ?: "main"
                val res = when (section) {
                    "wifi" -> systemActions.openWifiSettings()
                    "bluetooth" -> systemActions.openBluetoothSettings()
                    "display" -> systemActions.openDisplaySettings()
                    "sound" -> systemActions.openSoundSettings()
                    "battery" -> systemActions.openBatterySettings()
                    "location" -> systemActions.openLocationSettings()
                    "apps" -> systemActions.openApplicationSettings()
                    else -> systemActions.openMainSettings()
                }
                res.map {
                    if (fa) "صفحه تنظیمات «$section» باز شد (تغییر تنظیمات نیازمند تأیید شما در سیستم است)."
                    else "Opened Android $section settings."
                }
            }
            ActionType.DEVICE_INFO -> {
                refreshDeviceAndPermissions()
                Result.success(systemActions.formatDeviceSummary(fa))
            }
            ActionType.OPEN_CAMERA -> {
                systemActions.openCamera().map {
                    if (fa) "دوربین سیستم باز شد." else "System camera launched."
                }
            }
            ActionType.OPEN_DIALER -> {
                val number = step.params["number"].orEmpty()
                systemActions.openDialer(number).map {
                    if (fa) "شماره‌گیر سیستم برای بررسی شماره باز شد (تماس خودکار گرفته نشد)."
                    else "Dialer opened for your review (no call placed)."
                }
            }
            ActionType.OPEN_BROWSER -> {
                systemActions.openUrl("https://duckduckgo.com").map {
                    _sessionContext.update { it.copy(lastOpenedApp = "browser", lastIntent = ActionType.OPEN_BROWSER) }
                    if (fa) "مرورگر پیش‌فرض باز شد." else "Default browser opened."
                }
            }
            ActionType.WEB_SEARCH -> {
                if (!networkMonitor.refresh()) {
                    return Result.failure(
                        IllegalStateException(
                            if (fa) "اینترنت متصل نیست. جست‌وجوی وب به‌صورت آفلاین کار نمی‌کند."
                            else "No internet connection. Web search requires connectivity."
                        )
                    )
                }
                val q = step.params["query"].orEmpty()
                _sessionContext.update { it.copy(lastSearchQuery = q, lastIntent = ActionType.WEB_SEARCH) }
                systemActions.openWebSearch(q).map {
                    if (fa) "جست‌وجوی وب برای «$q» در مرورگر باز شد."
                    else "Opened web search for \"$q\" in browser."
                }
            }
            ActionType.CREATE_REMINDER -> {
                val title = step.params["title"] ?: if (fa) "یادآوری" else "Reminder"
                val delayMs = step.params["delayMs"]?.toLongOrNull() ?: 3_600_000L
                val triggerAt = System.currentTimeMillis() + delayMs
                val id = repo.addReminder(title, title, triggerAt)
                val scheduled = reminderScheduler.scheduleReminder(id, title, title, triggerAt)
                val whenStr = DateTimeUtils.formatDateTime(triggerAt, fa)
                val notifNote = if (!reminderScheduler.hasNotificationPermission()) {
                    if (fa) " (توجه: مجوز اعلان خاموش است؛ برای نمایش نوتیفیکیشن آن را فعال کنید)"
                    else " (Note: grant notification permission to receive alerts)"
                } else ""
                if (scheduled) {
                    Result.success(
                        if (fa) "یادآوری آفلاین «$title» برای $whenStr ثبت شد.$notifNote"
                        else "Offline reminder \"$title\" scheduled for $whenStr.$notifNote"
                    )
                } else {
                    Result.success(
                        if (fa) "یادآوری در پایگاه داده محلی ذخیره شد ($whenStr)، اما زمان‌بندی اعلان توسط سیستم پذیرفته نشد."
                        else "Reminder saved locally ($whenStr), though AlarmManager scheduling failed."
                    )
                }
            }
            ActionType.CREATE_TASK -> {
                val title = step.params["title"] ?: "Task"
                repo.addTask(title)
                Result.success(if (fa) "وظیفه «$title» به کارهای من اضافه شد." else "Task \"$title\" added to My Tasks.")
            }
            ActionType.CREATE_NOTE -> {
                val title = step.params["title"] ?: "Note"
                val content = step.params["content"].orEmpty()
                repo.addNote(title, content)
                Result.success(if (fa) "یادداشت «$title» ذخیره شد." else "Note \"$title\" saved locally.")
            }
            ActionType.BROWSE_FILES -> {
                _navigateTo.value = ShadowRouteNames.FILES
                val root = _fileState.value.rootTreeUri
                if (root == null) {
                    Result.success(
                        if (fa) "بخش فایل‌ها باز شد. برای اسکن واقعی، یک پوشه را با Storage Access Framework انتخاب کنید."
                        else "Opened Files. Select a folder via Storage Access Framework to browse."
                    )
                } else {
                    val count = _fileState.value.items.size
                    Result.success(
                        if (fa) "پوشه مجاز اسکن شد: $count فایل/پوشه یافت شد."
                        else "Scanned authorized folder: $count item(s) found."
                    )
                }
            }
            ActionType.ORGANIZE_FILES_PLAN -> {
                val root = _fileState.value.rootTreeUri
                    ?: return Result.failure(
                        IllegalStateException(
                            if (fa) "هنوز پوشه‌ای انتخاب نشده است. ابتدا در بخش فایل‌ها یک پوشه را مجاز کنید."
                            else "No folder selected yet. Pick a folder in Files first."
                        )
                    )
                val parentId = _fileState.value.folderStack.lastOrNull()?.first
                val categories = step.params["categories"]?.split(",") ?: listOf("Documents", "Images", "Code")
                val existingNames = _fileState.value.items.map { it.name.lowercase() }.toSet()
                val created = mutableListOf<String>()
                for (cat in categories) {
                    if (cat.lowercase() !in existingNames) {
                        fileAssistant.createFolder(root, parentId, cat).onSuccess {
                            created.add(cat)
                            repo.logFileOp("CREATE_FOLDER", cat, "Created category folder", true)
                        }
                    }
                }
                reloadCurrentSafFolder()
                Result.success(
                    if (fa) "ساخت پوشه‌های دسته‌بندی تکمیل شد (${created.size} پوشه جدید: ${created.joinToString("، ")})."
                    else "Category folders prepared (${created.size} created: ${created.joinToString(", ")})."
                )
            }
            ActionType.DELETE_FILE -> {
                _navigateTo.value = ShadowRouteNames.FILES
                Result.success(
                    if (fa) "برای امنیت بیشتر، لطفاً فایل دقیق را در صفحه فایل‌ها انتخاب و حذف را دوباره تأیید کنید."
                    else "For safety, select the exact file in the Files tab to confirm permanent deletion."
                )
            }
            ActionType.CREATE_PYTHON_PROJECT -> {
                val topic = step.params["topic"] ?: "shadow_project"
                val (fileName, code) = codeWorkspace.generateStarterPythonScript(topic, fa)
                _codeState.update {
                    it.copy(
                        fileName = fileName,
                        codeText = code,
                        originalSnapshot = code,
                        proposedCode = code,
                        sandboxOutput = null,
                        sandboxError = null
                    )
                }
                _sessionContext.update { it.copy(lastCodeFile = fileName, lastIntent = ActionType.CREATE_PYTHON_PROJECT) }
                _navigateTo.value = ShadowRouteNames.CODE_WORKSPACE
                Result.success(
                    if (fa) "فایل پایتون «$fileName» ساخته و در فضای کدنویسی بارگذاری شد."
                    else "Starter Python file \"$fileName\" generated in Code Workspace."
                )
            }
            ActionType.ANALYZE_CODE -> {
                val st = _codeState.value
                val report = codeWorkspace.analyze(st.fileName, st.codeText, fa)
                _codeState.update { it.copy(report = report) }
                _navigateTo.value = ShadowRouteNames.CODE_WORKSPACE
                Result.success(report.summary)
            }
            ActionType.RUN_SAFE_CODE -> {
                val snippet = step.params["code"] ?: _codeState.value.codeText
                _codeState.update { it.copy(codeText = snippet, fileName = "sandbox.py") }
                val res = codeWorkspace.runSafeSandbox(snippet, fa)
                _navigateTo.value = ShadowRouteNames.CODE_WORKSPACE
                res.onSuccess { out ->
                    _codeState.update { it.copy(sandboxOutput = out, sandboxError = null) }
                }.onFailure { err ->
                    _codeState.update { it.copy(sandboxOutput = null, sandboxError = err.localizedMessage) }
                }
                res.map { out ->
                    if (fa) "خروجی محیط ایزوله:\n$out" else "Sandbox output:\n$out"
                }
            }
            ActionType.OPEN_STUDY_MODE -> {
                _navigateTo.value = ShadowRouteNames.STUDY_FOCUS
                Result.success(if (fa) "داشبورد مطالعه و تمرکز باز شد." else "Study & Focus Dashboard opened.")
            }
            ActionType.START_FOCUS_TIMER -> {
                val mins = step.params["minutes"]?.toIntOrNull()?.coerceIn(1, 180) ?: 25
                startFocusTimer(mins, if (fa) "جلسه تمرکز" else "Focus Session")
                _navigateTo.value = ShadowRouteNames.STUDY_FOCUS
                Result.success(if (fa) "تایمر تمرکز روی $mins دقیقه شروع شد." else "Focus timer started for $mins minutes.")
            }
            ActionType.UNSUPPORTED -> {
                Result.failure(
                    IllegalStateException(
                        step.params["reason"] ?: if (fa) "این درخواست پشتیبانی نمی‌شود." else "Request is unsupported."
                    )
                )
            }
            ActionType.CONVERSATION -> Result.success("")
        }
    }

    private fun recoveryHintFor(type: ActionType): String = when (type) {
        ActionType.WEB_SEARCH -> if (isFa()) "اتصال اینترنت را بررسی کنید یا از جست‌وجوی محلی استفاده کنید." else "Check internet connectivity or use Local Search."
        ActionType.OPEN_APP -> if (isFa()) "نام برنامه را در تب برنامه‌ها جست‌وجو کنید." else "Search installed apps in the Apps tab."
        ActionType.ORGANIZE_FILES_PLAN -> if (isFa()) "ابتدا یک پوشه را در تب فایل‌ها مجاز کنید." else "Grant access to a folder in the Files tab first."
        else -> if (isFa()) "در صورت نیاز می‌توانید این مرحله را دوباره اجرا یا لغو کنید." else "You can retry or cancel this step safely."
    }

    // ---------- SAF File Manager ----------
    fun onSafFolderPicked(treeUri: Uri) {
        viewModelScope.launch { loadSafFolder(treeUri, persist = true) }
    }

    private suspend fun loadSafFolder(treeUri: Uri, persist: Boolean) {
        if (persist) {
            fileAssistant.persistTreePermission(treeUri)
            prefs.setSavedFolderUri(treeUri.toString())
        }
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootLabel = rootDocId.substringAfterLast(':').ifBlank { "Folder" }
        _fileState.update {
            it.copy(
                rootTreeUri = treeUri,
                folderStack = listOf(rootDocId to rootLabel),
                isLoading = true,
                errorMessage = null
            )
        }
        reloadCurrentSafFolder()
        refreshDeviceAndPermissions()
    }

    fun reloadCurrentSafFolder() {
        val st = _fileState.value
        val root = st.rootTreeUri ?: return
        val docId = st.folderStack.lastOrNull()?.first
        viewModelScope.launch {
            _fileState.update { it.copy(isLoading = true, errorMessage = null) }
            fileAssistant.listChildren(root, docId).onSuccess { list ->
                _fileState.update { it.copy(items = list, isLoading = false) }
            }.onFailure { err ->
                _fileState.update { it.copy(isLoading = false, errorMessage = err.localizedMessage) }
            }
        }
    }

    fun enterSafFolder(item: SafFileItem) {
        if (!item.isDirectory) return
        _fileState.update { it.copy(folderStack = it.folderStack + (item.documentId to item.name)) }
        reloadCurrentSafFolder()
    }

    fun navigateSafUp(): Boolean {
        val stack = _fileState.value.folderStack
        if (stack.size <= 1) return false
        _fileState.update { it.copy(folderStack = stack.dropLast(1)) }
        reloadCurrentSafFolder()
        return true
    }

    fun setFileSearchQuery(q: String) {
        _fileState.update { it.copy(query = q) }
    }

    fun createSafFolder(name: String) {
        val st = _fileState.value
        val root = st.rootTreeUri ?: return
        val parent = st.folderStack.lastOrNull()?.first
        viewModelScope.launch {
            fileAssistant.createFolder(root, parent, name).onSuccess {
                repo.logFileOp("CREATE_FOLDER", name, "Folder created", true)
                reloadCurrentSafFolder()
                showMessage(if (isFa()) "پوشه ساخته شد." else "Folder created.")
            }.onFailure { err ->
                repo.logFileOp("CREATE_FOLDER", name, err.localizedMessage ?: "error", false)
                showMessage(err.localizedMessage ?: "Failed")
            }
        }
    }

    fun createSafFile(name: String, content: String, mime: String = "text/plain") {
        val st = _fileState.value
        val root = st.rootTreeUri ?: return
        val parent = st.folderStack.lastOrNull()?.first
        viewModelScope.launch {
            fileAssistant.createTextFile(root, parent, name, mime, content).onSuccess {
                repo.logFileOp("CREATE_FILE", name, "File created (${content.length} chars)", true)
                reloadCurrentSafFolder()
                showMessage(if (isFa()) "فایل ساخته شد." else "File created.")
            }.onFailure { err ->
                repo.logFileOp("CREATE_FILE", name, err.localizedMessage ?: "error", false)
                showMessage(err.localizedMessage ?: "Failed")
            }
        }
    }

    fun previewSafFile(item: SafFileItem) {
        viewModelScope.launch {
            fileAssistant.readTextPreview(item.uri).onSuccess { text ->
                _fileState.update { it.copy(previewFileName = item.name, previewContent = text) }
                _sessionContext.update { it.copy(lastFileName = item.name) }
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Cannot read file")
            }
        }
    }

    fun closeFilePreview() {
        _fileState.update { it.copy(previewFileName = null, previewContent = null) }
    }

    fun sendFileToCodeWorkspace(item: SafFileItem) {
        viewModelScope.launch {
            fileAssistant.readTextPreview(item.uri).onSuccess { text ->
                val report = codeWorkspace.analyze(item.name, text, isFa())
                _codeState.update {
                    it.copy(
                        fileName = item.name,
                        codeText = text,
                        originalSnapshot = text,
                        proposedCode = text,
                        report = report,
                        diffPreview = null
                    )
                }
                repo.logFileOp("ANALYZE", item.name, report.summary, true)
                _navigateTo.value = ShadowRouteNames.CODE_WORKSPACE
            }
        }
    }

    fun renameSafItem(item: SafFileItem, newName: String) {
        viewModelScope.launch {
            fileAssistant.renameDocument(item.uri, newName).onSuccess {
                repo.logFileOp("RENAME", item.name, "Renamed to $newName", true)
                reloadCurrentSafFolder()
            }.onFailure { err ->
                repo.logFileOp("RENAME", item.name, err.localizedMessage ?: "error", false)
                showMessage(err.localizedMessage ?: "Rename failed")
            }
        }
    }

    fun deleteSafItem(item: SafFileItem) {
        viewModelScope.launch {
            fileAssistant.deleteDocument(item.uri).onSuccess { ok ->
                repo.logFileOp("DELETE", item.name, if (ok) "Deleted after confirmation" else "Denied by provider", ok)
                reloadCurrentSafFolder()
                showMessage(if (ok) (if (isFa()) "فایل حذف شد." else "File deleted.") else (if (isFa()) "حذف انجام نشد." else "Delete failed."))
            }.onFailure { err ->
                repo.logFileOp("DELETE", item.name, err.localizedMessage ?: "error", false)
                showMessage(err.localizedMessage ?: "Delete failed")
            }
        }
    }

    fun copySafItem(item: SafFileItem, copyName: String) {
        val root = _fileState.value.rootTreeUri ?: return
        val parent = _fileState.value.folderStack.lastOrNull()?.first ?: return
        viewModelScope.launch {
            fileAssistant.copyFileToFolder(item, root, parent, copyName).onSuccess {
                repo.logFileOp("COPY", item.name, "Copied to $copyName", true)
                reloadCurrentSafFolder()
                showMessage(if (isFa()) "کپی انجام شد." else "Copied successfully.")
            }.onFailure { err ->
                repo.logFileOp("COPY", item.name, err.localizedMessage ?: "error", false)
                showMessage(err.localizedMessage ?: "Copy failed")
            }
        }
    }

    // ---------- Code Workspace ----------
    fun updateCodeInput(fileName: String, code: String) {
        _codeState.update { it.copy(fileName = fileName, codeText = code) }
    }

    fun analyzeCurrentCode() {
        val st = _codeState.value
        val report = codeWorkspace.analyze(st.fileName, st.codeText, isFa())
        val diff = if (st.originalSnapshot.isNotBlank() && st.originalSnapshot != st.codeText) {
            codeWorkspace.generateSimpleDiff(st.originalSnapshot, st.codeText)
        } else null
        _codeState.update { it.copy(report = report, diffPreview = diff) }
    }

    fun runCurrentCodeInSandbox() {
        val st = _codeState.value
        codeWorkspace.runSafeSandbox(st.codeText, isFa()).onSuccess { out ->
            _codeState.update { it.copy(sandboxOutput = out, sandboxError = null) }
        }.onFailure { err ->
            _codeState.update { it.copy(sandboxOutput = null, sandboxError = err.localizedMessage) }
        }
    }

    fun generateStarterPythonInWorkspace(topic: String) {
        val (name, code) = codeWorkspace.generateStarterPythonScript(topic, isFa())
        _codeState.update {
            it.copy(
                fileName = name,
                codeText = code,
                originalSnapshot = code,
                sandboxOutput = null,
                sandboxError = null
            )
        }
        analyzeCurrentCode()
    }

    fun saveWorkspaceFileToSaf() {
        val st = _codeState.value
        if (_fileState.value.rootTreeUri == null) {
            showMessage(if (isFa()) "ابتدا در تب فایل‌ها یک پوشه را انتخاب کنید." else "Select a folder in Files first.")
            return
        }
        createSafFile(st.fileName, st.codeText, "text/plain")
    }

    // ---------- Workspace CRUD ----------
    fun addTask(title: String, notes: String = "", priority: String = "MEDIUM") =
        viewModelScope.launch { repo.addTask(title, notes, priority) }
    fun toggleTask(task: TaskEntity) =
        viewModelScope.launch { repo.updateTask(task.copy(isCompleted = !task.isCompleted)) }
    fun deleteTask(task: TaskEntity) =
        viewModelScope.launch { repo.deleteTask(task) }

    fun addNote(title: String, content: String, category: String = "general") =
        viewModelScope.launch { repo.addNote(title, content, category) }
    fun updateNote(note: NoteEntity) =
        viewModelScope.launch { repo.updateNote(note) }
    fun deleteNote(note: NoteEntity) =
        viewModelScope.launch { repo.deleteNote(note) }

    fun addReminder(title: String, message: String, delayMinutes: Int) = viewModelScope.launch {
        val trigger = System.currentTimeMillis() + delayMinutes * 60_000L
        val id = repo.addReminder(title, message, trigger)
        reminderScheduler.scheduleReminder(id, title, message, trigger)
        showMessage(if (isFa()) "یادآوری آفلاین تنظیم شد." else "Offline reminder scheduled.")
    }
    fun toggleReminder(rem: ReminderEntity) = viewModelScope.launch {
        val active = !rem.isActive
        repo.updateReminder(rem.copy(isActive = active))
        if (active) reminderScheduler.scheduleReminder(rem.id, rem.title, rem.message, rem.triggerAtMs)
        else reminderScheduler.cancelReminder(rem.id)
    }
    fun deleteReminder(rem: ReminderEntity) = viewModelScope.launch {
        reminderScheduler.cancelReminder(rem.id)
        repo.deleteReminder(rem)
    }

    // ---------- Memory & Aliases ----------
    fun addMemory(category: String, content: String) =
        viewModelScope.launch { repo.addMemory(category, content, true) }
    fun toggleMemoryApproval(mem: MemoryEntity) =
        viewModelScope.launch { repo.updateMemory(mem.copy(isApproved = !mem.isApproved)) }
    fun deleteMemory(mem: MemoryEntity) =
        viewModelScope.launch { repo.deleteMemory(mem) }
    fun clearMemories() =
        viewModelScope.launch { repo.clearMemories() }

    fun addAlias(trigger: String, desc: String, commands: List<String>) =
        viewModelScope.launch { repo.addAlias(trigger, desc, commands) }
    fun deleteAlias(alias: AliasEntity) =
        viewModelScope.launch { repo.deleteAlias(alias) }

    // ---------- Study & Focus ----------
    fun addFlashcard(subject: String, front: String, back: String) =
        viewModelScope.launch { repo.addFlashcard(subject, front, back) }
    fun toggleFlashcardMastered(card: FlashcardEntity) =
        viewModelScope.launch { repo.updateFlashcard(card.copy(mastered = !card.mastered, reviewCount = card.reviewCount + 1)) }
    fun deleteFlashcard(card: FlashcardEntity) =
        viewModelScope.launch { repo.deleteFlashcard(card) }

    fun startFocusTimer(minutes: Int, label: String) {
        timerJob?.cancel()
        _focusTimer.value = FocusTimerState(minutes, minutes * 60, true, label)
        timerJob = viewModelScope.launch {
            while (_focusTimer.value.remainingSeconds > 0 && _focusTimer.value.isRunning) {
                delay(1000L)
                _focusTimer.update { it.copy(remainingSeconds = (it.remainingSeconds - 1).coerceAtLeast(0)) }
            }
            if (_focusTimer.value.remainingSeconds == 0 && _focusTimer.value.isRunning) {
                _focusTimer.update { it.copy(isRunning = false) }
                repo.addFocusSession(label, minutes)
                showMessage(if (isFa()) "جلسه تمرکز با موفقیت کامل شد!" else "Focus session completed!")
            }
        }
    }

    fun pauseFocusTimer() {
        timerJob?.cancel()
        _focusTimer.update { it.copy(isRunning = false) }
    }

    fun resetFocusTimer(minutes: Int = _focusTimer.value.totalMinutes) {
        timerJob?.cancel()
        _focusTimer.value = FocusTimerState(minutes, minutes * 60, false, _focusTimer.value.label)
    }

    // ---------- Benchmarks & Data Controls ----------
    fun runEvaluationBenchmark() {
        _benchmarkResult.value = app.evaluationSuite.runBenchmark()
    }

    fun clearChatHistory() = viewModelScope.launch { repo.clearMessages() }
    fun clearActionLogs() = viewModelScope.launch { repo.clearActionLogs() }
    fun clearFileOpLogs() = viewModelScope.launch { repo.clearFileOpLogs() }
    suspend fun exportLocalDataJson(): String = repo.exportAllLocalDataAsJson()

    fun resetAllPreferences() = viewModelScope.launch {
        prefs.resetAll()
        showMessage(if (isFa()) "تنظیمات بازنشانی شد." else "Preferences reset.")
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
        networkMonitor.unregister()
    }
}
