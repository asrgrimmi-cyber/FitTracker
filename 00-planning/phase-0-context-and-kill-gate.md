# Phase 0 — Context & Kill Gate
_Fitness tracker app · Android / Kotlin · planning session 2026-08-29_

## Context established

| | |
|---|---|
| Who it's for | The guy who tracks nothing and quits in 3 weeks. The mirror lies to him daily. |
| Success test (6 months) | Aakash personally trained consistently for 6 months because of it |
| Business? | Undecided — but the success test above is a personal-tool answer |
| Avatar (stated preference) | Stylized rotatable 3D with fat/muscle blend-shapes |
| Data in | Phone sensors (step counter + GPS) and manual entry |
| Rep→weight math | Honest estimate, clearly framed as a projection |
| v1 "done" (stated) | Avatar + full set/rep/equipment logging + BMI/target/charts + steps/speed |
| Build capacity | Claude Code writes the Kotlin; Aakash directs |
| Workspace | C:\Users\Aakashsingh\Downloads\Fightness Tracker |

## Kill gate (outcome-enforcer)

**Verdict on the idea: OUTCOME.** Real pain, real named user, measurable non-vanity success condition.

**Verdict on the plan as shaped: WRONG WALL + SIMPLE SCALES, COMPLEX FAILS.**

1. **The business question is already answered.** Success = personal 6-month consistency. That is a personal tool. Own it. Self-retention for 8 straight weeks is the only market validation worth having.
2. **The rotatable 3D avatar is the most expensive thing here and the least connected to the outcome.** Rotatable does not make you train. *Visibly changing* makes you train. 3D means an artist, a rigged mesh, blend-shapes, a renderer and a fat APK — spent before a single set is logged. Build the 2D morphing silhouette behind a clean interface; swap in 3D later when usage earns it. Nothing is thrown away.
3. **All four v1 items = four apps.** Logging alone is Hevy. Steps alone is Google Fit. BMI is a calculator. The avatar is the only unclaimed ground.

**The real killer, and it is not code:** the target user will not log exercise + sets + reps + weight + equipment for every set. He stops on day 3. When logging stops, the avatar freezes — and a frozen avatar is worse than no avatar, because it now tells him he is failing. Design rule for everything downstream: *what is the least a user can do and still see the body move?* Answer: steps are passive and free. The avatar must move on steps alone.

## Verdict: PLAN

Survives. Planned as a personal behaviour-change tool with one hook and a 2D avatar — not a four-feature platform with a 3D body model.

## Toolchain reality (checked 2026-08-29)

- Local Linux VM reachable in this folder: has `java`, `git`, `python3`, `curl` — but **no `javac`, no `gradle`, no `adb`, and no network egress**. It cannot compile or install an APK.
- Therefore: **source of truth = this folder; the build happens on Windows in Android Studio.** (`.android` exists in the Windows home directory, so a toolchain is likely already installed — to be confirmed.)
- Fallback if the Windows toolchain is broken: build the APK in the cloud container (which does have network) and commit the signed debug APK back into this folder for sideloading.

## Open questions carried into Phase 1

1. What is already half-built or previously tried — and why did the last tracking attempt die?
2. Is the 3D avatar an immovable constraint, or negotiable for 2D-first?
