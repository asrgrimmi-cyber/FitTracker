# What a 3D animated body avatar actually requires

Answering "what do we need" in full. Read the last section before deciding.
This is a requirements study, not an approved plan. Current roadmap still has v3 as **2D**.

---

## The short version

Four things, in descending order of cost:

1. **A rigged parametric human mesh with morph targets** ← the real cost, and it is art, not code
2. **A 3D renderer inside the Compose app**
3. **A mapping layer** turning weight/waist/volume into morph weights
4. **Build and size handling** for native renderer libraries

The code is the easy part. Everyone underestimates this and starts with item 2.

---

## 1. The mesh — the actual bottleneck

You need a humanoid model authored with **blendshapes** (morph targets): a base mesh plus
named deformations like *bodyfat 0→1*, *muscle 0→1*, ideally per-region (belly, chest, arms).
A normal 3D character model does not have these. You cannot add them without an artist or a
parametric generator.

### Options

| Source | Licence | Verdict |
|---|---|---|
| **Anny** (NAVER Labs) | **Apache 2.0**, no registration | **Best fit.** Parametric human with direct controls for age, height, **weight and muscle mass** — exactly the two axes needed. MakeHuman base mesh, ~13k vertices, 163 bones, 564 artist-defined blendshapes |
| **MakeHuman** | AGPL tool, CC0 assets | Free, mature, has body-fat/muscle sliders. Anny is built on its base mesh |
| **MB-Lab** (Blender addon) | GPL | Parametric humans with body-mass sliders, works inside Blender |
| **SMPL / SMPL-X** | Restricted academic/commercial | Research standard, but gated licensing. Fine personally, a problem if this ever ships |
| Character Creator, Daz3D | Paid | Best quality, costs money, heavier meshes |

**Recommendation: Anny.** It is the only one that is both permissively licensed and
parameterised on precisely the axes this app has data for.

### The pipeline you would actually run (once, offline — not in the app)

1. Generate the base body in Anny/Blender at your own height and sex.
2. Export **4–6 baked states** across the two axes you care about:
   `(lean, average, heavy) × (untrained, trained)`.
3. In Blender, make one of them the base mesh and the others **shape keys** relative to it.
4. Decimate to **10–20k triangles**, bake one texture atlas, delete the skeleton — a body
   that morphs does not need 163 bones, and every bone is runtime cost.
5. Export a single **`.glb`** (glTF 2.0 binary) with the morph targets embedded. Target
   under 4 MB.

Do **not** ship 564 blendshapes to a phone. Three or four is the whole feature.

---

## 2. The renderer

| Option | Verdict |
|---|---|
| **SceneView** `io.github.sceneview:sceneview:4.33.x` | **The pick.** Compose-native (`Scene { }` composable), built on Google's Filament, loads glTF/GLB, minSdk 24. Successor to Google's archived Sceneform |
| **Filament directly** | What SceneView wraps. More control, considerably more boilerplate — a `SurfaceView`, manual lifecycle, your own asset loader |
| Sceneform | Archived by Google. Do not start here |
| Unity as a Library | 50 MB+, painful integration, absurd for one rotating body |
| Raw OpenGL ES | You would be writing a renderer. No |

Verify morph-target support in SceneView's current version **with a throwaway project before
committing** — Filament supports morphing, but the number of simultaneous targets and how they
are exposed through the wrapper has changed across versions. This is the single riskiest
assumption in the whole feature. Spike it first, in an afternoon, before any pipeline work.

---

## 3. The mapping layer — data to morph weights

This part is genuinely straightforward, and it is also where the app must stay honest.

**Adiposity weight (0..1)** — from an estimated body-fat percentage:

- *Deurenberg* (needs only what we already store):
  `BF% = 1.20×BMI + 0.23×age − 10.8×(1 if male else 0) − 5.4`
- *US Navy* (more accurate, needs waist **and neck**):
  `BF% = 495 / (1.0324 − 0.19077×log10(waist−neck) + 0.15456×log10(height)) − 450`
  → **requires adding `neck_cm` to `weight_entry`.** We already collect waist for this reason.

Normalise across a sensible band (roughly 8–35% for men) and clamp.

**Muscle weight (0..1)** — from a 4-week rolling training volume against the user's own
baseline, not an absolute number. Clamp so it can rise slowly and never spike from one session.

**Animate, don't snap.** Interpolate morph weights over ~800 ms when the screen opens.
The change between two weigh-ins is small; the animation is what makes it readable.

---

## 4. Build and size

- Filament ships **native libraries per ABI**. Expect roughly **+4–8 MB** to the APK before
  the mesh. Use an Android App Bundle or ABI splits so a phone downloads only its own.
- The mesh and texture add whatever you let them. Budget 4 MB, enforce it.
- Rendering happens on the **phone's** GPU. Your PC's 4 GB card is irrelevant here — that was
  for the language model. A mid-range phone renders a 15k-triangle mesh at 60fps without noticing.
- First-time asset load is the visible cost. Load asynchronously, show the 2D silhouette until
  the model is ready.

---

## 5. Honest effort

| Task | Realistic evenings |
|---|---|
| Spike: prove morph targets work through SceneView | 1 |
| Learn enough Blender to run the Anny pipeline | 2–4 |
| Produce the final `.glb` with clean morph targets | 1–2 |
| SceneView integration, camera, lighting, Compose screen | 2 |
| Mapping layer, smoothing, animation | 1–2 |
| **Total** | **7–11** |

The 2D silhouette is **one file, roughly 200 lines of Compose Canvas, no assets, no
dependencies, no APK growth** — under one evening.

---

## 6. The part worth sitting with before you spend eleven evenings

A 3D body driven by blendshapes is **not showing you your body.** It is a generic mesh being
interpolated between two artist-authored states by two numbers — your estimated body fat and
your recent training volume. The 2D silhouette is driven by the *exact same two numbers*.

The information content is identical. 3D adds production value, not information.

That is not an argument against ever doing it — production value is real, and a body you can
rotate is more satisfying to look at than an outline. It is an argument about **order**: the
2D version proves whether *seeing your body change* makes you train. If it does, 3D is a
worthwhile upgrade to a thing that already works. If it doesn't, you saved ten evenings and
learned the same lesson.

And the failure mode is specific and worth naming: eleven evenings in Blender is eleven
evenings not spent logging workouts, on a feature whose entire purpose is to make you log
workouts.

**Recommendation: keep v3 as 2D. Build the renderer behind an interface**
(`BodyRenderer(adiposity: Float, muscle: Float)`) **so the 3D implementation drops in behind
it later without touching a single screen.** Then do the one-evening SceneView morph-target
spike whenever you're curious — it's cheap, it's fun, and it de-risks the decision without
committing to it.
