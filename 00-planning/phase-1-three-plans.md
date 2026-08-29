# Phase 1 — Three Execution Strategies

_Decided inputs: 2D avatar (3D deferred). Prior attempt = a spreadsheet. It died because it demanded discipline and made you navigate to a specific sheet to enter anything._

**That failure is the design brief.** Every plan below is a different answer to one question: *how do we stop the logging from dying on day three?*

Effort unit: **loop** = one Claude Code build → Aakash reviews/runs on device → correction. Roughly one evening.

---

## Plan A — Zero-Input Avatar
**Shape:** Delete logging from v1 entirely. The body moves on data you never have to enter — phone step counter — plus one number a week. If the hook works with zero discipline required, logging can be added later on top of a habit that already exists.

### To-do
| # | Task | Effort |
|---|---|---|
| 1 | Kotlin/Compose scaffold, minSdk 26, Gradle KTS, single module | 1 |
| 2 | Room: `profile` (height, sex, birth year, goal weight), `weight_entry`, `daily_steps` | 1 |
| 3 | Step pipeline: `TYPE_STEP_COUNTER` + ACTIVITY_RECOGNITION permission, boot-reset handling, midnight rollover, WorkManager persist | 2 |
| 4 | Body math module: BMI, body-fat estimate, energy-balance projection to goal weight — every output labelled a projection | 1 |
| 5 | **Avatar renderer**: parametric Compose Canvas silhouette. Two inputs only — `adiposity` 0-1, `definition` 0-1. Animated tween between states | 3 |
| 6 | Home screen: avatar full-bleed, today's steps, weight sparkline, "X kg from goal" | 2 |
| 7 | Onboarding: 5 fields, one screen, under 30 seconds | 1 |
| 8 | Weekly weigh-in notification (WorkManager, Sunday 08:00) | 1 |
| 9 | Build, install, self-use for 3 weeks | Aakash |
| 10 | Instrument daily opens. Hard decision gate at week 3 | 0.5 |

### Sequencing
1 → 2 → 3 → 4 → **5 (prototype standalone first — this is the whole product)** → 6 → 7 → 8 → 9 → 10.
Blockers: 5 and 3 both block 6. Nothing else is on the critical path.

### Skills & resources
Claude Code: all Kotlin. Aakash: onboarding copy, avatar look approval, device testing, the week-3 verdict. Avatar silhouette geometry drafted as SVG before any Kotlin is written.

---

## Plan B — Friction-Killer Logger
**Shape:** Build the real app you described, but treat *seconds-per-logged-set* as the primary engineering metric. The spreadsheet failed on friction, so attack friction head-on rather than avoiding logging. Avatar ships simple in v1 and gets better later.

### To-do
| # | Task | Effort |
|---|---|---|
| 1 | Scaffold (as A) | 1 |
| 2 | Room schema: `exercise`, `equipment`, `workout_session`, `set_entry`, `profile`, `weight_entry`, `daily_steps` | 2 |
| 3 | Seed exercise library (~60 exercises, equipment + muscle-group tags) as bundled JSON | 1 |
| 4 | **Logging UI — the entire bet.** Start session → exercise picker sorted by recency → set row prefilled from last time → one tap commits → rest timer auto-starts. Instrumented: median seconds per set, target under 5 | 4 |
| 5 | Rest timer + ongoing notification with the timer on the lock screen | 1 |
| 6 | Session history + per-exercise progression chart | 2 |
| 7 | Body metrics: height, weight, BMI, goal weight, trend | 1 |
| 8 | Step pipeline (as A #3) | 2 |
| 9 | Avatar v0: same parametric silhouette, driven by weight trend + training volume | 2 |
| 10 | Build, install, 4-week trial. Metrics: sessions/week, median sec/set | Aakash |

### Sequencing
1 → 2 → 3 → **4** → 5 → 6 → 7 → 8 → 9 → 10.
Everything hangs off 4. If 4 does not hit the sub-5-second bar, the rest of the plan is worthless and should stop there.

### Skills & resources
Claude Code: all Kotlin. Aakash: exercise library review (which lifts he actually does), and hard timing tests on the logging screen — he is the only person who can judge whether it feels fast in a real gym.

---

## Plan C — Widget-First (the anti-app)
**Shape:** The primary surface is not an app. Your body sits on your homescreen and changes daily from steps. You never "go to the sheet" because there is no sheet to go to. Highest behaviour-change leverage, highest platform risk.

### To-do
| # | Task | Effort |
|---|---|---|
| 1 | Scaffold + Room profile | 2 |
| 2 | Step pipeline **plus** OEM battery-exemption flow (Xiaomi/Realme/Samsung aggressively kill background work) | 3 |
| 3 | Avatar renderer as an off-screen bitmap produced by a WorkManager job | 3 |
| 4 | **Jetpack Glance app widget** displaying that bitmap, refreshed daily | 4 |
| 5 | Daily 20:00 notification: "your outline is 2% leaner than Monday" | 1 |
| 6 | Quick-log action straight from the notification / widget tap | 2 |
| 7 | Minimal app: settings, weigh-in, history | 2 |
| 8 | Trial. Metric: does he *look* at it — widget impressions, not app opens | Aakash |

### Sequencing
1 → 2 → 3 → 4 → 5 → 6 → 7 → 8. Steps 2 and 4 are both genuinely uncertain on Android; neither should be attempted after the other is already built on top of it. Spike both in week one before committing.

### Skills & resources
Claude Code: Kotlin + Glance. Aakash: must test on his actual phone brand early — the battery-killer behaviour is device-specific and cannot be assessed from a spec.

---

## What is deliberately absent from all three
Cloud sync, accounts, social, Health Connect, wearables, 3D, Play Store listing, monetisation. None of them serve the six-month success test. They come back only if the app survives its trial.
