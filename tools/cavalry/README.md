# Workout character animations (Cavalry → Lottie)

Three original characters for the WORKOUT habit theme. Each one walks in from the start side, then works out.

| Character | Script | Lottie | Frames | Walk-in (play once) | Workout loop |
|---|---|---|---|---|---|
| Human (curls + double-biceps flex) | `human.js` | `human.json` | 362 | 0–76 | 77–262 (breath 263–276, walk-out 277–361) |
| Chonk (bean creature, hop + flex) | `creature.js` | `creature.json` | 170 | 0–57 | 58–169 |
| Card scene 1: barbell drop (catch, shaky squat, 3 squats, throw) | `card_barbell.js` | `card_barbell.json` | 236 | one shot, 720×360 | (not a loop) |
| Card scene 2: dumbbell curls, toss, flex | `card_dumbbells.js` | `card_dumbbells.json` | 284 | one shot, 720×360 | (not a loop) |
| Card scene 3: bench press (side view on the bench) | `card_bench.js` | `card_bench.json` | 296 | one shot, 720×360 | (not a loop) |
| Card scene 4: dumbbell curls and toss, no flex | `card_dumbbells_quick.js` | `card_dumbbells_quick.json` | 242 | one shot, 720×360 | (not a loop) |
| Card scene 5: jump rope (trip, double-under) | `card_rope.js` | `card_rope.json` | 284 | one shot, 720×360 | (not a loop) |
| Gym tabby (3 curls + flex) | `cat.js` | `cat.json` | 216 | 0–65 | 66–215 |

All are 400×500, 30 fps, flat two-tone shapes in the NixUra palette, on the navy background. The loop part ends in its
first pose, so it can repeat cleanly. In the app (Compottie), play the walk-in once, then loop the workout frames.
**Human (the one picked for the app):** the whole file is one seamless loop: walk in, work out, walk off the end side.
In the app it is `shared/src/commonMain/composeResources/files/workout_human.json` (the same file, minified), played by
`WorkoutScene.kt`. After a rebuild here, copy it there again.
Frames 0 and 361 are both empty, so it can simply repeat forever in the background (no pop in the middle of the screen).
`previews/` has GIFs; `preview.html` plays the real Lottie files (open it in Chrome; it loads lottie-web from a CDN).

## Rebuild

1. Copy `nixura_run.js` into `%APPDATA%\Cavalry\Scripts\` (edit `NX_ROOT` if the repo moved).
2. Put the character name (`human`, `creature` or `cat`) in `target.txt` (or a card scene such as `card_rope`; `card_all` builds the four newer card scenes in one run). The app grows the man by scaling shape layers by name (`WorkoutGrowth`), so keep those names (`torso`, `deltoid`, `bicep`, `upperarm`, `forearm`, `shirt`) on shapes only: nulls get their own names (`deltoid_pv`, `bicep_pv`, `side_torso`); `WorkoutGrowthLayersTest` checks it.
3. In Cavalry: **Scripts > nixura_run**. It clears the active composition, builds the character, renders preview PNGs,
   exports `<name>.json` (Lottie) here and saves `<name>.cv`.

`human_rig.js` builds the man for every scene that uses him (`buildHuman({ dumbbells, jointLegs, behindTorso })`); `jointLegs` swaps the one-piece legs for thigh + shin, and `squatTrack`/`keySquat` solve them per frame so the feet stay planted. Preview PNGs go to `previews/frames/` (git-ignored).

`lib.js` holds the shared helpers (shapes, two-tone limbs, pivots, walk-ins, Lottie export). The human uses `strideWalk` (speed pulses with each step, hip sway, shoulder counter-tilt, knee bend); the cat and Chonk still use the older `walkIn`. Note: in Cavalry,
`api.parent()` keeps the world transform, and 2D rotation is `rotation.z`; the helpers handle both.
- Cavalry's Lottie export **drops shape opacity animation** (it writes a fixed 100%). Hide or show parts with scale
  instead (the human's shine lines do). `cat.js` and `creature.js` still use opacity (sweat drop, shine, smug eyes),
  so in a Lottie player those parts would show all the time: switch them to scale before using those files.
