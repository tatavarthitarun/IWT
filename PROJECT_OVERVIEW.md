# IWT – Interval Walking Training App  
## Project Overview & Understanding

This document describes the **concept**, **app purpose**, **screens**, **functionality**, and **UI** of the IWT Android application, based on a full pass through the codebase. No code changes are proposed here; this is a structured understanding document.

---

## 1. Concept & Idea

### 1.1 What is IWT?

**IWT (Interval Walking Training)** is a Japanese walking method that alternates between:

- **Fast walking** – ~70% of peak aerobic capacity, 3 minutes  
- **Slow walking** – ~40% of peak aerobic capacity, 3 minutes  

This 3 min fast / 3 min slow cycle is repeated for a configurable total duration (default 30 minutes). Optional **Warm Up** and **Cool Down** phases (3 minutes each in the current logic) can be added at the start and end.

### 1.2 App Purpose

The app is a **guided interval walking trainer** that:

- Runs timed intervals (Warm Up → alternating Slow/Fast → Cool Down).
- Notifies the user at phase changes via **haptic feedback** (single vibration = start/end, double = phase change) and optional **audio** (start, transition, end).
- Tracks **workout history** (sessions, duration, intervals) in a local Room database.
- Encourages consistency via **daily** and **weekly streaks** and **achievements**.
- Lets users **customize** workout duration, theme, and warm-up/cool-down.
- Provides a **home screen widget** and **foreground notification** so workouts can be controlled and monitored without keeping the app open.

### 1.3 Target Users

- People who want structured, time-based walking workouts.
- Users who prefer simple, no-equipment, interval-based cardio.
- Anyone who benefits from streaks and achievements to stay consistent.

---

## 2. App Architecture (High Level)

- **Platform:** Android (Kotlin, Jetpack Compose).  
- **Navigation:** Single-Activity with Compose `NavHost`; routes: `onboarding` → `main` → `info` | `settings` | `history`.  
- **State:** `WorkoutViewModel` holds workout UI state, timer, and user stats; settings and history use DataStore + Room.  
- **Persistence:** DataStore for onboarding flag and legacy settings; Room DB for workout sessions and user settings (with sync-ready structure).  
- **Side features:** Play Integrity check (optional), foreground workout notification, home widget, haptics, and audio for feedback.

---

## 3. Screens – Summary

| Screen        | Route        | Purpose |
|---------------|-------------|---------|
| Onboarding    | `onboarding` | First-time intro to IWT and app features; gate to main. |
| Main          | `main`      | Timer, phase progress, stats, and workout controls. |
| Settings      | `settings`  | Duration, theme, warm-up/cool-down. |
| Info          | `info`      | About IWT, privacy, terms, haptics, widget, disclaimer, contact, feedback. |
| Workout History | `history` | List of past sessions; tap for details, long-press to delete; share completed workouts. |

---

## 4. Screen-by-Screen: Functionality & UI

### 4.1 Onboarding Screen

**Route:** `onboarding`  
**When shown:** Only when the user has not completed onboarding (DataStore flag `onboarding_complete` is false). After “Get Started”, the flag is set and navigation goes to `main` (with `onboarding` popped).

**Functionality:**

- **Horizontal pager** with 2 pages:
  - **Page 0 – “What is IWT?”**  
    Explains Interval Walking Training: 3 min fast / 3 min slow, benefits (fitness, muscle, blood sugar, blood pressure), accessibility, and getting started (consult doctor, comfortable pace, consistency, gradual intensity).
  - **Page 1 – “Welcome to IWT”**  
    App intro plus feature highlights: Streaks & Achievements, Easy Workouts, Home Screen Widget, Personalized Settings.
- **Page indicator:** Dots for the two pages.
- **Navigation:** “Back” (when not on first page), “Next” (to second page), “Get Started” (on second page) to complete onboarding and go to main.

**UI:**

- Full-screen column with pager taking most space.
- Centered content per page: headings, body text, and on page 0 an emoji sequence (e.g. 🚶‍♂️ ➡️ 🏃 ➡️ 🚶‍♂️).
- Page 1: circular “IWT” logo, title, short description, then a list of feature rows (icon + title + short description).
- Bottom: dot indicator, then Back / Next or Get Started buttons.
- Uses `Scaffold` and `MaterialTheme`; no app bar.

---

### 4.2 Main Screen

**Route:** `main`  
**When shown:** After onboarding (or if onboarding was already completed). This is the primary workout screen.

**Functionality:**

- **Timer:** Countdown in seconds; format `M:SS`. Value comes from `WorkoutUiState.timeRemaining` (derived from settings duration when idle).
- **Phases:** Workout is built from settings:
  - Optional **Warm Up** (3 min).
  - Repeated **Slow** / **Fast** blocks (3 min each) until total duration is used (minus warm-up/cool-down if present).
  - Optional **Cool Down** (3 min).
- **Workout states:** `IDLE` → **Start** (may trigger notification permission) → `RUNNING` → **Pause** → `PAUSED` → **Resume** or **End** → back to `IDLE` or finish. On completion, state becomes `FINISHED` then user can **Reset**.
- **Persistence:** Completed workouts (and partial workouts ≥ 1 minute) are saved to Room; streaks and achievements are updated.
- **Widget & notification:** State and timer are pushed to the home widget; a foreground notification shows timer and activity when the app is in background.
- **Recovery:** If app was in RUNNING with time left, a `LaunchedEffect` can resume the timer when returning to main.
- **Top bar actions:** Settings, Info, History (navigation).

**UI:**

- **Scaffold:**
  - **Top bar:** Circular “IWT” badge (primary color) as title; icons for Settings, Info, History.
  - **Content:** Vertically scrollable column with gradient background (surface → surfaceVariant).
- **Cards (in order):**
  1. **Timer card**  
     Large monospace time (e.g. `30:00`), “Time Remaining” label. Radial gradient (primaryContainer → surface). Rounded (20 dp), elevated.
  2. **Workout progress card**  
     - Current phase: icon (🔥 Warm Up, 🚶 Slow, 🏃 Fast, ❄️ Cool Down) in a colored rounded box, “Current Activity” label, phase name (color-coded), short description, and “X:XX left in this phase” when running.  
     - Progress bar: “Workout Progress” with “Phase N of M”, horizontal gradient bar showing progress through phases, 0% / current % / 100%.  
     - Phase colors: Warm Up (blue), Slow (green), Fast (red), Cool Down (purple). Optional pulse/glow when running.
  3. **Streak / progress card (“Your Progress”)**  
     - Row of three **StatItem**s: Day Streak (🔥), Week Streak (📅), Total workouts (💪).  
     - If there are achievements, “Recent Achievements” and a horizontal list of **AchievementBadge** items (last 3).
- **Bottom (fixed):** **ControlButtonsCard**  
  - Title: “Workout Controls”.  
  - Buttons by state:  
    - **IDLE:** “Start Workout” (primary).  
    - **RUNNING:** “Pause Workout” (secondary).  
    - **PAUSED:** “Resume” (primary) and “End” (error).  
    - **FINISHED:** “Reset Workout” (tertiary).  
  - Start may trigger notification permission (Android 13+) before actually starting.

**Integrity:** An integrity dialog can be shown (e.g. from a separate trigger); it displays Play Integrity status (Verified / Failed / Checking / Unknown) and Refresh / Close.

---

### 4.3 Settings Screen

**Route:** `settings`  
**When shown:** From main screen via top bar Settings icon. Back or “Save” returns to main.

**Functionality:**

- **Workout duration:** Slider 5–60 minutes (steps every 5). Stored in DataStore and Room; when applied and workout is IDLE, timer is reset to new duration.
- **Theme:** Three options – System, Light, Dark. Stored as nullable boolean (null = system).
- **Workout options:**  
  - Include **Warm Up** (checkbox).  
  - Include **Cool Down** (checkbox).  
  - In code, warm-up and cool-down are 3 minutes each; UI labels in Settings say “5 min” in one place and “3 min” in another – functionally the logic uses 3 min.
- **Persistence:** On “Save”, settings are written to DataStore and to Room `UserSettings`; theme is applied immediately via `IWTTheme(darkTheme = …)`.

**UI:**

- **Scaffold** with top bar: “Settings” title, back arrow, “Save” text button.
- **Content:** Vertical scroll, gradient background (primary tint → surface), padding.
- **Cards (reusable SettingsCard with icon + title + content):**
  1. **Workout Duration**  
     Timer icon. Current value as “X minutes”; slider; “5 - 60 minutes” hint.
  2. **Theme**  
     Palette icon. Row of three buttons: SYSTEM, LIGHT, DARK (selected = primary, else secondary).
  3. **Workout Options**  
     Fitness icon. Two rows: checkbox + “Include 5 min Warm Up” + subtitle; checkbox + “Include 5 min Cool Down” + subtitle.

Cards use 16 dp rounded corners, 4 dp elevation; icons 28 dp, primary tint.

---

### 4.4 Info Screen

**Route:** `info`  
**When shown:** From main screen via top bar Info icon. Back returns to main.

**Functionality:**

- **About IWT:** Expandable card with detailed text: definition, 3 min fast/slow, benefits, accessibility, how to get started.
- **Privacy Policy:** Expandable; data kept locally, no collection/sharing.
- **Terms and Conditions:** Expandable; use at own risk, consult healthcare professional.
- **Haptic Feedback:** Expandable; single = start/end, double = phase change.
- **Disclaimer:** Expandable; general fitness guidance, consult professional.
- **Home Screen Widget:** Expandable; steps to add widget and what it shows.
- **Contact:** Card with “Contact Us” and email (tatavarthitarun@gmail.com).
- **Send Feedback:** Bottom card; tap opens dialog with text field; “Send” opens email intent (same address, subject “IWT App Feedback”, body = user text). “Cancel” closes dialog.

**UI:**

- **Scaffold:** Top bar “About & Info”, back arrow.
- **Content:** Scrollable column, gradient (primary tint → surface), padding.
- **Header:** Circular “IWT” logo (primary), “IWT - Interval Walking Training”, version from `BuildConfig.VERSION_NAME`.
- **Expandable cards:** Each has icon, title, expand/collapse chevron; when expanded, body text. Rounded, elevated.
- **Contact card:** Secondary container color, icon + “Contact Us” + email.
- **Feedback card:** Primary container, fixed near bottom; “Send Feedback” and short subtitle.
- **Dialog:** Title “Send Feedback”, short description, multiline outlined text field, Send (enabled when non-empty) and Cancel.

---

### 4.5 Workout History Screen

**Route:** `history`  
**When shown:** From main screen via top bar History icon. Back returns to main.

**Functionality:**

- **Data:** List of `WorkoutSession` from Room (via `WorkoutHistoryViewModel` and `WorkoutHistoryRepository`). Loaded on first composition.
- **List item:**  
  - Date/time (e.g. “MMM dd, yyyy 'at' HH:mm”).  
  - “X minutes • N intervals”.  
  - Optional notes.  
  - If `streakInfo` present: streak icon, “X day streak”, and first achievement.  
  - If completed (notes contain “Workout completed”): green check and “Full workout completed”; share icon to share workout.
- **Tap item:** Opens **Workout details dialog** (date, duration, total intervals, fast/slow counts, fast/slow time, notes, and if present streak/achievements).
- **Long-press item:** Opens **delete confirmation dialog**; confirm deletes session from DB and closes dialog.
- **Share (completed workouts):** Generates a completion image (gradient background, confetti, “COMPLETED!”, stats, streak, achievement, app logo, QR to Play Store) and shares via intent (image + text). Fallback: text-only share with workout summary and hashtags.

**UI:**

- **Scaffold:** Top bar “Workout History”, back arrow.
- **Content:** `LazyColumn` of session cards; each card has padding, rounded corners, and tap/long-press handling.
- **Details dialog:** AlertDialog with title “Workout Details”, key-value rows (DetailRow), optional notes block, optional achievements card; actions: “Share” (if completed) and “Close”.
- **Delete dialog:** AlertDialog “Delete Workout”, message about irreversibility, “Delete” (red) and “Cancel”.

---

## 5. Shared Components & Patterns

- **WorkoutProgressCard:** Phase icon, name, description, phase time remaining, and overall phase progress bar; phase colors and optional animation. Used on main.
- **StreakCard:** “Your Progress” title, row of StatItem (day streak, week streak, total), optional “Recent Achievements” with AchievementBadge. Used on main.
- **StatItem:** Icon (emoji), value (bold headline), label (small, surfaceVariant).
- **AchievementBadge:** Small card with achievement icon and title (from `Achievement` enum).
- **ControlButtonsCard:** “Workout Controls” + state-based buttons (Start / Pause / Resume & End / Reset). Used in main bottom area and referenced for widget behavior.
- **ExpandableInfoCard / ExpandableSection:** Title row with icon and chevron; expand to show body text. Used in Info and in dialogs in MainActivity.
- **SettingsCard:** Icon + title + composable content block. Used on Settings screen.
- **ThemeModeButton / ThemeMode:** SYSTEM, LIGHT, DARK for theme selection.
- **CircularProgressBar:** Optional circular timer display (e.g. minutes:seconds in center); used in MainActivity composables.
- **IntegrityDialog:** Shows integrity state (icon + message), description, Refresh and Close.

---

## 6. Data & Business Rules

- **WorkoutSession:** id, timestamp, durationMinutes, intervals (list of type + durationSeconds), notes, streakInfo (dailyStreak, weeklyStreak, achievements list). Stored in Room with type converters for intervals and streakInfo.
- **UserSettings:** userId (default), workoutDuration, isDarkMode (nullable), includeWarmUp, includeCoolDown, lastUpdated. Stored in Room; also mirrored to DataStore for compatibility.
- **Phases:** Warm Up 3 min (if enabled); then (total − warm − cool) / 180 seconds of 3-min blocks, alternating “Slow” and “Fast”; Cool Down 3 min (if enabled).
- **Streaks:**  
  - Daily: consecutive calendar days with at least one workout; today counts if there’s a workout today.  
  - Weekly: consecutive weeks (week-of-year) with at least one workout.
- **Achievements:** Unlocked by streak lengths (e.g. 3, 7, 14, 30 days; 2, 4 weeks) and total workout counts (10, 50, 100). Stored in session’s streakInfo and aggregated for main screen stats.
- **Partial workouts:** If user ends or resets while RUNNING/PAUSED and at least 1 minute has elapsed, a partial session is saved (elapsed minutes, partial intervals); streaks/achievements are updated for that partial session.

---

## 7. Non-UI Features

- **WorkoutNotificationService:** Foreground service. Shows ongoing notification with time remaining and current activity; can receive pause/resume/stop from notification actions; updates in sync with ViewModel (via intents from MainActivity/ViewModel).
- **WorkoutWidgetProvider:** Home screen widget. Displays timer, current activity, streak, last workout date; buttons to start, pause, resume, stop (intents to MainActivity). Widget state updated from ViewModel.
- **HapticManager:** Single vibration (start/end), double (phase change).
- **AudioManager:** Start, transition, and end sounds; released when ViewModel is cleared.
- **IntegrityManager / PlayIntegrityService:** Optional device/app integrity check; result (Verified / Failed / Checking / Unknown) can be shown in IntegrityDialog. Used for optional gating or display only.

---

## 8. Theme & Styling

- **IWTTheme:** Light/dark from settings or system. Light: primary blue, secondary green, tertiary orange. Dark: lighter blue, green, orange.
- **Typography:** Material 3 Typography (Typography from theme).
- **Surfaces:** Cards use Material color scheme (surface, primaryContainer, secondaryContainer, etc.), rounded corners (16–24 dp), elevation (4–8 dp). Gradients used on main and settings (surface/surfaceVariant or primary tint to surface).

---

## 9. Navigation Flow

```
[App launch]
    → if onboarding not complete → Onboarding → "Get Started" → Main
    → else → Main

Main
    → Settings (top bar) → Back / Save → Main
    → Info (top bar) → Back → Main
    → History (top bar) → Back → Main
```

No deep links or secondary activities for these flows; widget and notification start/pause/resume/stop are handled by MainActivity via intents.

---

## 10. Inconsistencies Noted (For Future Fixes)

- **Warm-up/cool-down duration:** Logic uses **3 minutes** for both (in `getPhases()` and WorkoutProgressCard). Settings screen labels say “**5 min** Warm Up” and “**5 min** Cool Down” in the visible text; one place in MainActivity dialog says “3 min”. Align labels with actual 3 min or change logic to 5 min if desired.
- **Phase names:** Progress card uses “Slow Walk” / “Fast Walk”; ViewModel phases use “Slow” / “Fast”. Display is consistent in UI; only naming in code differs slightly.

---

## 11. Summary

IWT is a **focused interval walking app**: it guides users through configurable Slow/Fast (and optional Warm Up/Cool Down) phases with a countdown timer, haptic and optional audio feedback, and persists sessions locally. **Main** is the hub (timer, phase progress, streaks, controls); **Settings** customizes duration and theme and phases; **Info** explains IWT and app policies; **History** lists and shares past workouts. The **widget** and **foreground notification** extend control and visibility outside the app. The codebase is Android Compose + ViewModel + Room + DataStore, with a clear separation between main, settings, info, and history screens and reusable UI components for progress, streaks, and controls.
