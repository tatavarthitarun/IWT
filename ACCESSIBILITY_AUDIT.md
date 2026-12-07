# IWT Android – Accessibility Compliance Audit

This document audits the application against Android accessibility guidelines (TalkBack, touch targets, semantics, and best practices).

---

## 1. Content descriptions (images, icons, controls)

### ✅ Compliant
- **Navigation:** Back, Settings, History, Information use `stringResource(R.string.a11y_*)` in Compose and are announced correctly.
- **Workout controls:** Start, Pause, Resume, End, Reset, Quick Start, Control use centralized strings in `ControlButtonsCard`, `MainScreen`, and `MainActivity`.
- **Expand/Collapse:** Expandable cards and dialogs use `a11y_expand` / `a11y_collapse`.
- **Sliders:** Workout duration sliders have semantics with `a11y_adjust_workout_duration`.
- **Status:** Integrity Status, Completed, Share workout, Streak use string resources.
- **Widget (XML):** All `ImageButton`s in `workout_widget.xml` use `@string/a11y_*` and root has `a11y_widget_title`.
- **Decorative icons:** Icons that duplicate adjacent text or are purely visual correctly use `contentDescription = null` (e.g. logo in app bar, phase emoji, theme icons next to labels).

### ✅ Resolved / optional
- **WorkoutWidgetProvider:** Now uses `context.getString(R.string.a11y_button_start)` etc. for all widget button states. ✅
- **ThemeModeButton (Settings):** Icon has `contentDescription = null` (decorative; label is next to it). Optional: add a single description for the whole control (e.g. "Theme: System") for clarity.

---

## 2. Touch target size

**Guideline:** Interactive elements should have a minimum of **48dp × 48dp** (or use `minimumInteractiveComponentSize` in Compose).

### ✅ Compliant
- **Widget:** All widget buttons use 48dp height/width (or full width with 48dp height).
- **Compose:** `IconButton`, `Button`, `TextButton` from Material3 use default minimum touch target (48dp). Bottom nav items use `Modifier.clickable` on a full-width column with padding.

### ✅ Resolved / optional
- **ThemeModeButton (ThemeMode.kt):** Now uses `Modifier.minimumInteractiveComponentSize()`. ✅
- **Bottom nav (HomeScreen):** Entire row is clickable; optional: add `Modifier.minimumInteractiveComponentSize()` for consistency.
- **ExpandableInfoCard / dialog expand rows:** Whole row is clickable; padding gives adequate target.

---

## 3. Focus order and semantics

### ✅ Compliant
- Logical flow: TopAppBar (back, actions) → main content → bottom bar. No custom `focusOrder` needed for typical flow.
- Sliders have explicit `contentDescription` for "Adjust workout duration".
- Buttons and links are focusable by default.

### ✅ Resolved / optional
- **Main timer (MainScreen):** Timer column now has `Modifier.semantics { contentDescription = timeRemainingDesc }` using `a11y_time_remaining` (e.g. "Time remaining, 5 minutes 30 seconds"). ✅
- **WorkoutProgressCard:** Card now has `Modifier.semantics { contentDescription = progressDesc }` using `a11y_workout_progress` (phase N of M, next phase). ✅
- **Widget:** Timer and activity TextViews are read by TalkBack by their text; no extra contentDescription in XML required.

---

## 4. Dynamic content (live regions)

- **Timer in app:** Updates every second. No live region is set; TalkBack will not re-announce every second (acceptable to avoid annoyance). First focus still reads the current time from the text.
- **Widget:** Timer/activity text is updated via `RemoteViews`; users see new content when they focus again. No change required for typical widget behavior.

---

## 5. Color and contrast

- **Theme:** App uses Material 3 `MaterialTheme.colorScheme` (primary, onPrimary, surface, onSurface, etc.), which is designed for contrast.
- **Custom colors:** `Color.kt` defines semantic colors (e.g. `StitchSuccess`, `StitchWarning`). These are used for status and phase; ensure they are used on appropriate backgrounds (e.g. on surface/surfaceVariant) so contrast is sufficient. No raw low-contrast combinations were found in the audit.
- **Widget:** White/light text on dark background (`#FFFFFF`, `#BBDEFB` on dark blue); generally sufficient. "Last: --" uses `#B3FFFFFF`; verify contrast if needed for strict WCAG AA.

**Recommendation:** Run contrast checks (e.g. Android Lint or manual checks) on any custom text/background pairs if you add new UI.

---

## 6. Text scaling

- **Compose:** All text uses `MaterialTheme.typography` (e.g. `titleLarge`, `bodyMedium`). Compose and the system respect user font scale; no fixed `sp` in typography that would prevent scaling.
- **Custom `sp`:** A few composables use explicit `fontSize = X.sp` (e.g. `StatItem`, `AchievementBadge`, emoji). These will still scale with system font size. Only `WorkoutProgressCard` and similar use theme typography; no issues found.
- **Widget (XML):** Uses `android:textSize="14sp"`, `24sp`, `12sp`, `11sp`. These scale with user font size. Ensure very large font sizes do not break the widget layout (wrap_content and padding help).

---

## 7. Checkboxes and controls

- **Checkboxes (Settings):** Material 3 `Checkbox` exposes role and state (checked/unchecked) to TalkBack. The label text ("Include 3 min Warm Up", etc.) is adjacent and associated by layout. Optional: add `Modifier.semantics { stateDescription = "Checked" / "Unchecked" }` if you want explicit state phrasing; Material 3 often provides this already.
- **Slider:** Slider has content description; value is available through the component semantics.

---

## 8. Notifications and services

- **WorkoutNotificationService:** Notification content (title, text, actions) is built in code. Actions (e.g. Pause/Resume) are standard notification actions. No accessibility-specific API required for notification content; ensure action labels are clear (e.g. "Pause workout") if you add custom actions.

---

## 9. Manifest and configuration

- **AndroidManifest:** `android:label="@string/app_name"` and `android:supportsRtl="true"` are set. No `android:screenOrientation` lock that would conflict with accessibility. Good.

---

## 10. Summary: required vs optional

| Item | Priority | Status |
|------|----------|--------|
| Widget provider content descriptions | High | ✅ Done – uses `context.getString(R.string.a11y_*)`. |
| Main timer semantics | Medium | ✅ Done – semantics with `a11y_time_remaining`. |
| WorkoutProgressCard semantics | Low | ✅ Done – semantics with `a11y_workout_progress`. |
| ThemeModeButton touch target | Low | ✅ Done – `minimumInteractiveComponentSize()`. |
| Bottom nav / other clickables | Low | Optional – add `minimumInteractiveComponentSize` for consistency. |

---

## 11. Files touched by accessibility work

- **Strings:** `res/values/strings_accessibility.xml` – single place for a11y strings.
- **Layout:** `res/layout/workout_widget.xml` – content descriptions and 48dp targets.
- **Compose:** `MainScreen`, `HomeScreen`, `ControlButtonsCard`, `SettingsScreen`, `InfoScreen`, `WorkoutHistoryScreen`, `OnboardingScreen`, `ExpandableInfoCard`, `MainActivity` (inlined composables) – all use `stringResource(R.string.a11y_*)` for descriptions.
- **WorkoutWidgetProvider.kt:** Now uses `context.getString(R.string.a11y_*)` for all widget button content descriptions.

---

## 12. Implemented after audit

- **WorkoutWidgetProvider:** All `setContentDescription()` calls use `context.getString(R.string.a11y_button_start)` etc.
- **MainScreen:** Timer column has `Modifier.semantics { contentDescription = timeRemainingDesc }` using `a11y_time_remaining` (e.g. "Time remaining, 5 minutes 30 seconds").
- **WorkoutProgressCard:** Card has `Modifier.semantics { contentDescription = progressDesc }` using `a11y_workout_progress` (phase N of M, next phase).
- **ThemeModeButton:** `Modifier.minimumInteractiveComponentSize()` added so theme chips meet 48dp minimum touch target.
- **New strings:** `a11y_time_remaining`, `a11y_workout_progress` in `strings_accessibility.xml`.

---

*Audit date: March 2025. Re-check after major UI or flow changes.*
