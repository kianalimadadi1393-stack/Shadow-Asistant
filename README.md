# Shadow Assistant

Shadow Assistant is an offline-first Android personal assistant built with Kotlin, Jetpack Compose, and Material 3, powered by **SHADOW AI** and the **SHADOW ACTION CORE** execution pipeline.

## Key Modules
- `core/` — App Check bootstrap, connectivity monitor, Persian Jalali / Gregorian formatting, runtime FA (RTL) / EN (LTR) strings.
- `data/` — Local Room database (chats, action logs, tasks, notes, reminders, memories, aliases, flashcards, focus sessions, file operation logs) and DataStore preferences.
- `ai/` — Replaceable `AiProvider` interface with `LocalShadowAi` (offline rule engine) and opt-in `CloudGeminiProvider` (Firebase AI Logic with `gemini-4-hydrogen` primary and `gemini-3.5-flash-lite` fallback; no client-side API key).
- `action/` — `ToolRegistry` allowlist, bilingual `CommandInterpreter` (single- and multi-step planning + custom alias expansion + risk classification), and `EvaluationSuite` runnable benchmark.
- `system/` — Real Android integrations: `AppLauncherManager` (`<queries>`-compliant), `SystemActionsManager` (settings/device/camera/dialer/browser intents), `ReminderScheduler` (`AlarmManager` + NotificationChannel), `FileAssistantManager` (Storage Access Framework), `CodeWorkspaceManager` (static analyzer, diff preview, safe arithmetic/print sandbox), `VoiceAssistantManager` (`SpeechRecognizer` + `TextToSpeech`), and `SecurityPermissionManager`.
- `ui/` — Futuristic obsidian, electric-blue, cyan, and neon-purple interface with Home Dashboard, **AUTONOMOUS MODE**, Apps Launcher, Scoped Files Browser, SHADOW AI Chat, Workspace, Code Workspace, Study & Focus, Search Center, Memory & Aliases, AI Providers & Benchmarks, Security & History, and Settings.

## Offline Behavior & Security
- Core features (app launching, device telemetry, reminders, notes, tasks, SAF files, code analysis, local command engine) work offline without VPN dependency.
- Web search and optional Gemini Cloud AI require internet connectivity and explicit user opt-in.
- Sensitive operations (permanent file deletion, folder organization, dialer actions) require explicit confirmation.
- No broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_*`), no `QUERY_ALL_PACKAGES`, and no arbitrary shell execution.
- Voice recording activates strictly on user tap and can always be stopped.

## Building an APK
1. Open the project in Android Studio.
2. Ensure JDK 11+ and Android SDK matching `compileSdk` in `app/build.gradle.kts` are installed.
3. For a debug APK: `./gradlew :app:assembleDebug`
4. For unit tests: `./gradlew :app:testDebugUnitTest`
5. For a signed release APK, configure your private release keystore environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and run `./gradlew :app:assembleRelease`.
