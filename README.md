# FitTrack — v1

An Android workout logger built around one rule: **logging a set must be one tap, or it will not happen.**

The previous attempt at tracking was a spreadsheet. It died because it demanded discipline
and made you navigate to a specific sheet to enter anything. Every decision in this app is a
reaction to that.

---

## Open and run

1. Android Studio → **File ▸ Open** → select this folder (`Fightness Tracker`).
2. Let Gradle sync. It downloads Gradle 8.9, AGP 8.7.3 and the Compose libraries on first run — a few minutes.
3. If it asks for an SDK: **compileSdk 35** (Android 15). Install via SDK Manager if missing.
4. Plug in your phone with USB debugging on → hit **Run**.

Minimum Android version: **8.0 (API 26)**.

### If the sync fails
- *"Unsupported Gradle/AGP version"* → Android Studio is older than the AGP version. Use
  **Tools ▸ AGP Upgrade Assistant**, or lower `com.android.application version` in the root
  `build.gradle.kts` to match your Studio.
- *"SDK location not found"* → Studio writes `local.properties` itself on first open; if not,
  create it with `sdk.dir=C\:\\Users\\Aakashsingh\\AppData\\Local\\Android\\Sdk`.

---

## What is in v1

**Train tab** — the whole bet.
- Start a session, add an exercise, log sets.
- The picker sorts by what you used most recently, so your usual lifts are at the top.
- Weight, reps and equipment are **pre-filled from the last time you did that exercise**, and
  the card tells you what that was. The common case is: open exercise → tap LOG SET. No typing.
- ±2.5 kg and ±1 rep buttons sized for a thumb, not a cursor.
- Rest timer starts itself the moment a set is logged.
- An empty session is deleted rather than saved. History stays honest.

**Body tab**
- Weigh-in (weight, optional waist), BMI with the healthy-weight range for your height,
  goal weight, kg remaining, and a hand-drawn weight trend chart with your goal as a dashed line.
- The projection to goal is presented as a **range**, labelled an estimate, with the reason it
  is an estimate written on the screen. Reps do not convert to kilograms at a fixed rate and
  the app does not pretend otherwise.

**History tab**
- Finished sessions with set count, volume and duration. Tap to expand into the sets.

## What is deliberately not in v1

Step counting, walking speed, the body avatar, cloud sync, accounts, social, wearables,
Health Connect, a Play Store listing, monetisation. None of them serve the six-month test.

The **avatar is deferred, not cancelled** — `weight_entry.waist_cm` already exists and is
collected, because waist is the input a body-shape view actually needs. Nothing has to be
rewritten to add it.

---

## Architecture, and why it is this boring

| Choice | Reason |
|---|---|
| Kotlin + Jetpack Compose, single module | Standard, and Compose keeps the UI in one language |
| **Plain `SQLiteOpenHelper`, no Room, no KSP** | No annotation processing means one entire class of Gradle failure cannot happen. The schema is four tables |
| Chart drawn on `Canvas`, no chart library | One less dependency to break on a Compose upgrade |
| Exercise catalogue as a Kotlin `object` | No asset parsing, no migration when the list changes |
| Profile in `SharedPreferences` | It is one row of settings, not a table |
| No permissions in the manifest | v1 touches no sensors. Nothing to grant, nothing to refuse |

```
app/src/main/java/com/aakash/fittrack/
  MainActivity.kt          bottom nav + three screens
  data/
    Models.kt              plain data classes
    Exercises.kt           ~65 exercise catalogue
    Db.kt                  SQLiteOpenHelper + every query
    BodyMath.kt            BMI, healthy range, goal projection (all estimates, labelled)
    Repo.kt                single access point; prefs + db
  ui/
    Theme.kt               dark palette
    Components.kt          PanelCard, steppers, meter
    TrainScreen.kt         the logger
    BodyScreen.kt          weigh-in, BMI, goal, trend
    HistoryScreen.kt       past sessions
    WeightChart.kt         hand-drawn trend line
    *ViewModel.kt          state per screen
```

### Schema
```
weight_entry (id, date_epoch_day UNIQUE, weight_kg, waist_cm NULL)
session      (id, started_at, ended_at NULL)
set_entry    (id, session_id, exercise_id, set_index, reps, weight_kg, equipment, created_at)
```

---

## The only metric that matters

Not screens shipped. **Sessions logged per week, and seconds per logged set.**

If in three weeks you have not logged four sessions, the app is not the problem to fix —
the friction is, and the answer is to cut something, not add something.
