# FitTrack — Master Plan

| | |
|---|---|
| Owner | Aakash |
| Success test | Trained consistently for 6 months because of this app |
| Workspace | `C:\Users\Aakashsingh\Downloads\Fightness Tracker` |
| Build | Android Studio on Windows. Source of truth is this folder |
| Last updated | 2026-08-29 |

---

## Roadmap

| Phase | Contents | Gate to start |
|---|---|---|
| **v1 — shipped** | Workout logging, body metrics + BMI + goal + trend chart, session history | done |
| **v1.1 — trial** | Use it. Nothing new gets built | — |
| **v2 — weekly review, NO AI** | Five SQL rules + a text template | **4 logged sessions** |
| **v2.1 — AI second opinion** | Local LLM alongside the rules, kept only if it beats them | v2 running for 4 weeks |
| **v3 — visual** | 2D morphing body silhouette driven by weight + waist | v2 in use |
| **v4 — passive** | Step counter, daily totals, walking speed | v3 in use |

**Nothing past v1 gets built before 4 logged sessions.** A review of an empty database has
nothing true to say, and building the interesting part early is how the boring part stops
happening. The review is the **reward for having logged** — the job the avatar was meant to do.

---

# v2 — Weekly review, with no AI in it

Deliberately no model. Almost everything a fitness app calls "AI coaching" is a SQL query
wearing a costume. Build the queries first; they are instant, offline, free, work in the gym,
and need no GPU switched on at home.

## The rule set

Six rules. The template mentions only the ones that fired, so a quiet week produces a short
review rather than padding.

| # | Rule | Definition |
|---|---|---|
| R1 | **Volume trend** | `SUM(reps * weight_kg)` this week vs last, overall and per muscle group |
| R2 | **Stalled lift** | An exercise with ≥3 sessions where top-set weight and reps have not increased across the last 3 |
| R3 | **Neglected group** | >10 days since the last set in a muscle group that appeared in the previous 4 weeks |
| R4 | **Next weight** | All sets of an exercise hit target reps at one weight → suggest +2.5 kg upper body, +5 kg lower |
| R5 | **Consistency** | Sessions this week vs the 4-week average; current streak of weeks at or above target |
| R6 | **Weight vs goal** | kg/week trend from `weight_entry`, direction relative to `goal_weight_kg` |

## Output

A short paragraph, blunt, no cheerleading. Something like:

> 3 sessions, 3,020 kg — down 28% on last week. Bench has not moved in 3 sessions at 60 kg;
> you completed all reps last time, so go 62.5. No legs in 11 days. Weight down 0.4 kg/week,
> which is on pace for 70 kg around mid-November.

Every clause traces to a rule. Nothing in it is generated, invented, or approximate.

## Code shape

```
data/ReviewEngine.kt     the six rules, pure functions over the existing tables
data/ReviewText.kt       template that composes the fired rules into prose
ui/ReviewScreen.kt       Sunday review + a "review any week" picker
```

New dependencies: none.

---

# v2.1 — AI second opinion (build only after v2 has run 4 weeks)

The model does **not** replace the rules. It reads the same digest the rules read and gets one
job: say something true that the rules did not catch. It sits next to the rule output on the
same screen so the comparison is unavoidable.

## Why this is the only defensible framing

Three things a language model can do that a query cannot:

1. **Answer a question nobody wrote a rule for** — "why hasn't my squat moved in a month".
   No substitute exists for this.
2. **Notice a combination never anticipated** — "bench stalled during the same three weeks
   bodyweight dropped 2 kg". The real prize, and also where a 3B model is weakest.
3. **Turn a table into readable prose** — real but small; a template already covers most of it.

Everything else attributed to AI in fitness apps is rows R1–R6 above.

## Hardware budget — 4 GB VRAM

~0.6 GB per billion parameters at Q4, plus context. Ceiling is the **3–4B class**, leaving
~1.5 GB for context and the desktop.

| Model | Quant | VRAM | Note |
|---|---|---|---|
| `llama3.2:3b` | Q4_K_M | ~2.0 GB | Reliable, well-tested |
| `phi4-mini` (3.8B) | Q4_K_M | ~2.5 GB | Function calling |
| `qwen3:4b` | Q4_K_M | ~2.5 GB | Strongest of the group |
| `granite4.1:3b` | Q4_K_M | ~2.1 GB | Apache-2.0, tool calling |
| `gemma3:1b` | Q4 | ~0.8 GB | If the GPU also drives the monitors |

**Does not fit:** 7B and above — it spills into system RAM and drops to 2–8 tokens/sec.
**Cap context at 2–4K tokens**; context eats VRAM faster than parameters do.

Currently installed: `tinyllama` (1.1B) and `orca-mini` (3B) — both old and weak.
First action is `ollama pull llama3.2:3b` or `qwen3:4b`.

## Architecture

```
Phone (FitTrack)  --HTTP-->  PC on the same WiFi
   Review screen             Ollama :11434  POST /api/chat
```

Home only, which is fine — a weekly review is a Sunday-evening activity, not a gym-floor one.

## The four things that will actually break

1. **Ollama binds `127.0.0.1`.** Set `OLLAMA_HOST=0.0.0.0` on Windows and restart, or the
   phone gets connection refused.
2. **Windows Firewall** blocks inbound 11434 — add an inbound rule, private networks only.
3. **Android blocks cleartext HTTP.** Add `network_security_config.xml` permitting the PC's
   IP specifically. Do not blanket-enable `usesCleartextTraffic`.
4. **The LAN IP moves.** Make it a setting, with a "Test connection" button hitting
   `GET /api/tags` to show which models are loaded.

## Prompt

```
system: You are reviewing one person's logged training. Be blunt and specific.
        Use ONLY the data given. Never invent a session or a number.
        These findings are already known, do not repeat them: <rule output>
        Say something the list above missed, or reply exactly "nothing to add".
        Max 60 words.
user:   <the same digest the rules consumed>
```

"Nothing to add" must be an allowed answer, or the model will manufacture an insight every
single week. That escape hatch is the most important line in the prompt.

## Ship it with a debug strip

Exact prompt sent, tokens streaming in, context size, latency. This is where the learning
actually is, and it costs almost nothing.

## Kill criterion — decide this in advance, not afterwards

After 4 weeks running both side by side:

- **Keep** if the model produced at least one true, non-obvious observation the rules missed
  in **3 of 4 weeks**.
- **Delete** otherwise. The Coach code is isolated in its own files precisely so it can be
  removed without touching the app.
- **Immediate fail, no appeal:** any invented session or invented number, once.

## What the LLM must never be used for

- **Natural-language set entry.** A 40-line parser does it instantly, offline, in the gym,
  with zero VRAM. Do not use a 3B model where a regex wins.
- **Form tips or exercise instruction.** A 3B model will confidently invent things, and this
  is the one area of a fitness app where being wrong has a physical cost.
- **Any number the app can compute.** BMI, volume, weeks-to-goal are arithmetic.
  Arithmetic through a language model is a downgrade.
