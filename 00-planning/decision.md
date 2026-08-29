# Decision — 2026-08-29

**Chosen path:** Plan B (Friction-Killer Logger), with the avatar removed from v1.

## Scope locked
- IN: workout logging (exercise, sets, reps, weight, equipment); body metrics (height, weight,
  BMI, goal weight, trend chart); session history.
- OUT of v1: the body avatar, step counting, walking speed, everything else.
- The avatar is **deferred, not cancelled**. `weight_entry.waist_cm` is collected now so the
  body-shape view can be added later without a schema migration.

## Rationale against the three constraints
- **Goal.** The six-month test is personal training consistency. A logger that is genuinely
  fast is a plausible route to that; a logger that feels like the old spreadsheet is not.
- **Timeline.** Removing the avatar removes the single largest and least certain work item
  (art assets, a renderer, a body model) from the critical path.
- **Budget.** Zero third-party dependencies beyond AndroidX/Compose. No annotation processing.
  Nothing to license, nothing to maintain.

## Rejected
- **Plan A (Zero-Input Avatar)** — rejected by removing the avatar; without it Plan A has no content.
- **Plan C (Widget-First)** — rejected as v1. Still the most interesting idea here and worth
  revisiting once there is a logging habit to display.

## The risk this decision accepts, stated plainly
The avatar was the hook that distinguished this from every other tracker, and the reason a
person who "tracks nothing" would open it. Removing it means **v1 has no reward layer** — the
only things pulling you back are prefill speed and seeing your numbers go up.

That is a real bet, not a safe choice. The instrumented test is: four logged sessions in three
weeks. Miss that, and the honest conclusion is that speed alone is not enough motivation and
the visual reward has to come back.

## Carried forward to v2 (in priority order)
1. Body-shape visual driven by weight + waist (2D morphing silhouette).
2. Per-exercise progression charts.
3. Step counter and daily totals.
