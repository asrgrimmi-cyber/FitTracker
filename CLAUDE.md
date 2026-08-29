# CLAUDE.md — working context for this repo

Read this before touching anything. It is the short version; the long version lives in
`00-planning/`.

---

## What this is

**FitTrack** — an Android workout logger for one user (Aakash), built around a single rule:

> **Logging a set must be one tap, or it will not happen.**

The previous attempt at tracking was a spreadsheet. It died because it demanded discipline and
made you navigate to a specific sheet to enter anything. Every design decision here is a
reaction to that failure. When a change would add a tap, a field, or a decision to the logging
path, the answer is no — even if the feature is good.

**Success is measured as:** sessions logged per week, and median seconds per logged set.
Not screens shipped, not features added.

---

## Current state

**v1 is complete and builds.** Three tabs:

- **Train** — sessions, recency-sorted exercise picker, sets pre-filled from last performance,
  one-tap logging, auto-starting rest timer. Empty sessions delete themselves.
- **Body** — weigh-in (weight + optional waist), BMI with healthy range, goal weight,
  hand-drawn weight trend chart, honest projection to goal.
- **History** — finished sessions, expandable into their sets.

No permissions. No sensors. No network. No third-party dependencies beyond AndroidX + Compose.

---

## Roadmap and gates — do not build ahead of these

| Phase | Contents | Gate |
|---|---|---|
| v1 | shipped | done |
| v1.1 | trial. Nothing gets built | — |
| **v2** | Weekly review: 6 SQL rules + text template, **no AI** | 4 logged sessions |
| v2.1 | Local LLM as a second opinion beside the rules | v2 running 4 weeks |
| v3 | 2D morphing body silhouette (weight + waist) | v2 in use |
| v4 | Step counter, daily totals, walking speed | v3 in use |

Gates exist because a review of an empty database has nothing true to say, and because
building the interesting part early is how the boring part stops happening.
Full specs: `00-planning/plan.md`. The reasoning behind the scope: `00-planning/decision.md`.

---

## Architecture, and why it is deliberately boring

| Choice | Reason |
|---|---|
| Kotlin + Jetpack Compose, single module | Standard; UI stays in one language |
| **Plain `SQLiteOpenHelper` — no Room, no KSP** | No annotation processing means an entire class of Gradle failure cannot happen |
| Chart drawn on `Canvas`, no chart library | One less dependency to break on a Compose upgrade |
| Exercise catalogue as a Kotlin `object` | No asset parsing, no migration when the list changes |
| Profile in `SharedPreferences` | It is one row of settings, not a table |
| No navigation library | Three tabs and an `Int`. A nav graph would be ceremony |

**Adding a dependency requires a reason written down in the PR/commit message.** The current
count is zero beyond AndroidX and Compose, and that is a feature.

### Versions (change together or not at all)
AGP 8.7.3 · Gradle 8.9 · Kotlin 2.0.21 · Compose BOM 2024.12.01 · compileSdk/targetSdk 35 ·
minSdk 26 · JVM target 17

### Schema
```
weight_entry (id, date_epoch_day UNIQUE, weight_kg, waist_cm NULL)
session      (id, started_at, ended_at NULL)
set_entry    (id, session_id, exercise_id, set_index, reps, weight_kg, equipment, created_at)
```
`waist_cm` is collected but unused today. It exists so the v3 body visual needs no migration.
Bump `Db.VERSION` and write a real `onUpgrade` for any schema change. **Never drop user data.**

### File map
```
app/src/main/java/com/aakash/fittrack/
  MainActivity.kt          bottom nav + three screens
  data/
    Models.kt              plain data classes
    Exercises.kt           ~65 exercise catalogue
    Db.kt                  SQLiteOpenHelper + every query
    BodyMath.kt            BMI, healthy range, goal projection
    Repo.kt                single access point (prefs + db)
  ui/
    Theme.kt               dark palette; colour tokens live here only
    Components.kt          PanelCard, ValueStepper, StepButton, Meter, StatCell
    TrainScreen.kt         the logger  (+ fmtKg, used app-wide)
    BodyScreen.kt          weigh-in, BMI, goal, trend
    HistoryScreen.kt       past sessions
    WeightChart.kt         hand-drawn trend line
    *ViewModel.kt          one per screen, AndroidViewModel + StateFlow
```

---

## Conventions

- **State:** `AndroidViewModel` + `MutableStateFlow` of one immutable state data class per
  screen. Screens read it with `collectAsState()`. No state in composables beyond transient
  UI concerns (text field contents, dialog open/closed).
- **Threading:** every DB call inside `withContext(Dispatchers.IO)`. Never touch `Db` from a
  composable.
- **Colours:** only from `Theme.kt` tokens (`Orange`, `Ink`, `Panel`, `PanelHi`, `TextHi`,
  `TextMid`, `Good`, `Warn`, `Stroke`). No hardcoded hex in screens.
- **Containers:** use `PanelCard { }` from `Components.kt`, not a raw `Surface`.
  (`PanelCard` is the composable; `Panel` is a colour token. Do not confuse them.)
- **Numbers on screen:** format with `fmtKg()`. Never raw `Double.toString()`.
- **No experimental APIs** unless there is no stable alternative. If one is unavoidable, add
  `@OptIn` at the narrowest possible scope and say why in a comment.
- Comments explain **why**, not what. The code says what.

---

## Honesty rules — these are product requirements, not style

The app makes claims about a person's body. Every one of them must be defensible.

- **No invented numbers.** Anything shown is either measured, logged, or arithmetic on the two.
- **Estimates are labelled estimates**, on screen, in the same view — not in a settings page.
  `BodyMath` returns projections as *ranges*, and the UI prints why they are ranges.
- **Never imply a fixed rep-to-kilogram exchange rate.** It does not exist. Fat loss is
  dominated by energy balance. The app says so in `GoalPanel` and must keep saying it.
- **No cheerleading.** "Great job!" for a week with one session is a lie the user can see
  through, and it destroys trust in every other number on the screen.

---

## Building

See **`BUILD.md`** — Android Studio, command-line APK, signing, and installing to the phone.

Quick version:
```
gradlew.bat assembleDebug
# app\build\outputs\apk\debug\app-debug.apk
```

## Networking (v2.1 only — not yet built)

See **`NETWORKING.md`** — the phone-to-PC connection for the local LLM: Ollama server setup,
Android cleartext policy, the API contract, client shape, and error handling.

**The app has no `INTERNET` permission today and must not gain one until v2.1 is actually
being built.** Nothing in v1–v2 needs the network.

---

## What not to do

1. **Do not build ahead of a gate.** If the gate has not been met, say so and stop.
2. **Do not add a dependency** without writing down why the platform cannot do it.
3. **Do not add a tap to the logging path.** This is the one hard product constraint.
4. **Do not use an LLM for what SQL can do.** BMI, volume, weeks-to-goal, stalled lifts,
   next-weight suggestions are all arithmetic or queries. Running them through a 3B model
   makes them slower and occasionally wrong.
5. **Do not use an LLM for form or exercise instruction.** It will confidently invent things,
   and this is the one part of a fitness app where being wrong has a physical cost.
6. **Do not migrate to Room** to "clean up" the data layer. The absence of annotation
   processing is deliberate.
7. **Do not add analytics, crash reporting, or accounts.** Single user, local data, no server.

---

## Verifying a change

There is no test suite yet — for a single-user app at this stage that is a deliberate trade,
not an oversight. Until there is one, a change is not done until:

1. `gradlew.bat assembleDebug` completes clean.
2. It has been run on a real device, not just the emulator preview.
3. The specific path touched has been exercised by hand: log a set, finish a session, save a
   weigh-in, open history.
4. Existing data still opens. If the schema changed, install **over** the previous build
   rather than uninstalling first — that is the only way to find a broken `onUpgrade`.

If you add anything to `BodyMath` or a future `ReviewEngine`, write plain JUnit tests for it.
Pure functions over numbers are exactly what tests are for, and those are the numbers a person
will make decisions about.
