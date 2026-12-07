# IWT Android – Full Application Audit

Single reference for accessibility, Crashlytics, minification, security, and code quality.  
**Audit date:** March 2025.

---

## 1. Accessibility

**Detailed report:** See [ACCESSIBILITY_AUDIT.md](ACCESSIBILITY_AUDIT.md).

### Status: ✅ Compliant (post-fixes)

| Area | Status | Notes |
|------|--------|--------|
| Content descriptions | ✅ | All interactive elements use `strings_accessibility.xml`; widget uses `context.getString(R.string.a11y_*)`. |
| Touch targets | ✅ | Widget 48dp; ThemeModeButton uses `minimumInteractiveComponentSize()`. |
| Timer & progress semantics | ✅ | MainScreen timer and WorkoutProgressCard have semantics with `a11y_time_remaining` / `a11y_workout_progress`. |
| Screen tagging | ✅ | Routes set `CrashlyticsHelper.setScreen()` (onboarding, home, settings). |
| Decorative icons | ✅ | Correctly use `contentDescription = null`. |

### Optional follow-ups (low priority)

- Bottom nav: add `minimumInteractiveComponentSize()` for consistency.
- Checkbox state descriptions: optional if TalkBack needs explicit “checked”/“unchecked”.

---

## 2. Crashlytics

### Status: ✅ Implemented

| Item | Status | Notes |
|------|--------|--------|
| Initialization | ✅ | `IwtApplication` initializes Firebase and Crashlytics. |
| Build/device keys | ✅ | `build_type`, `app_version`, `version_code`, `device_manufacturer`, `device_model`, `os_version`, `sdk_int`. |
| Workout context | ✅ | ViewModel syncs `workout_state`, `time_remaining_sec`, `current_activity`, `workout_duration_min`. |
| Screen context | ✅ | `screen` set on navigation (onboarding, home, settings). |
| Breadcrumbs | ✅ | Logs: "Workout started", "Workout paused", "Workout resumed", "Workout reset". |
| Non-fatal API | ✅ | `CrashlyticsHelper.recordException()`, `log()`, `setCustomKey()`, `setWorkoutContext()`, `setScreen()`. |
| Test crash | ✅ | Debug-only "Send test crash" in Settings. |
| ProGuard | ✅ | Crashlytics keep rules and mapping upload enabled. |

### Recommendation

- Use `CrashlyticsHelper.recordException(e)` in `catch` blocks for important handled errors so they appear in the dashboard.

---

## 3. Minification & existing user data

### Status: ✅ Safe for existing customers

Release build: `isMinifyEnabled = true`, `isShrinkResources = true`.

| Data / component | Risk if obfuscated | Mitigation |
|------------------|--------------------|------------|
| Room DB (workout_sessions, user_settings) | Column/field name mismatch | `-keep` for `WorkoutSession`, `UserSettings`, `Converters`. |
| JSON in Room (intervals, streakInfo) | Gson field names change | `-keep` for `WorkoutInterval`, `StreakInfo`; Gson TypeToken rules. |
| DataStore preferences | Key strings obfuscated | Keys are string literals; not obfuscated. No rule needed. |

ProGuard rules in `app/proguard-rules.pro` keep Room entities, TypeConverters, and Gson models so schema and JSON shape stay stable across updates.

---

## 4. Security & manifest

### Status: ✅ No critical issues

| Item | Status | Notes |
|------|--------|--------|
| Permissions | ✅ | Only requested: FOREGROUND_SERVICE*, POST_NOTIFICATIONS, INTERNET, VIBRATE, WAKE_LOCK. |
| Exported components | ✅ | MainActivity `exported=true` (launcher); Service and FileProvider `exported=false`; Widget `exported=true` (required). |
| Backup | ✅ | `allowBackup="true"` (user data in Room/DataStore; no sensitive secrets in backup). |
| Firebase / API keys | ✅ | `google-services.json` used as intended; no hardcoded API keys in source. |
| Play Integrity | ✅ | Tokens requested client-side; doc recommends server-side verification for production. |

### Recommendation

- Ensure no PII is sent to Crashlytics (e.g. `setUserId` with opaque id only). Current usage is safe.

---

## 5. Code quality & technical debt

### Deprecations

| Location | Issue | Priority |
|----------|--------|----------|
| `MainActivity.onRequestPermissionsResult` | Deprecated in favor of Activity Result API (e.g. `registerForActivityResult(RequestMultiplePermissions)`). | Low – works; migrate when touching permissions. |

### Optional improvements

- Replace deprecated permission callback with `ActivityResultContracts.RequestMultiplePermissions` and `registerForActivityResult`.
- Remove `package="com.tatav.iwt"` from `AndroidManifest.xml` (namespace is set in `build.gradle.kts`).

---

## 6. Summary

| Area | Overall | Action |
|------|---------|--------|
| Accessibility | ✅ | Re-check after major UI changes; see ACCESSIBILITY_AUDIT.md. |
| Crashlytics | ✅ | Use `CrashlyticsHelper` for non-fatals where useful. |
| Minification | ✅ | ProGuard rules preserve Room and Gson; safe for existing data. |
| Security | ✅ | Permissions and exports are appropriate; no secrets in repo. |
| Technical debt | ⚠️ | One deprecation (permissions); optional migration. |

---

*Re-audit after major feature or dependency changes.*
