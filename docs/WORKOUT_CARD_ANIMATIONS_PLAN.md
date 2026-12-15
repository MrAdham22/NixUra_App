# Workout card animations (plan 2026-12-13; all five scenes built 2026-12-14)

When the user records a workout (the + on a WORKOUT-theme good habit), the same man from the Add Habit form crosses
the habit's card in one short scene. Three scenes, played in turn (never the same one twice in a row).

## The three scenes (owner's ideas)

| # | Scene | New parts to make | Effort |
|---|---|---|---|
| 2 | Walks in holding dumbbells, does curls, tosses the dumbbells off the card (they spin away in an arc), walks off | Toss arc + spin; reuses the existing curl | Small |
| 1 | Walks to the middle, a barbell drops from above onto his shoulders (squash on impact), a shaky first rep, 3 clean reps, throws the bar up and out of the card, walks off | Barbell prop; squat (knees bend, hips drop) or overhead press; "struggle" shake; throw arc | Medium |
| 3 | Walks in, a bench drops, a bar is thrown at him, he catches it, falls back onto the bench, 3 bench presses, throws the bar away, gets up and walks off | Bench prop; a **side-view** man (lying down, catching, pressing), since the current man is drawn from the front and a front view of someone lying on a bench reads badly | Large |

Order: 2, then 1, then 3 (each one reuses the previous one's parts).

## How it is built

- **Cavalry:** split `tools/cavalry/human.js` into a shared rig (`human_rig.js`: body, arms, legs, poses, `strideWalk`)
  plus one choreography script per scene (`card_dumbbells.js`, `card_barbell.js`, `card_bench.js`). Props drop with an
  ease-in and a squash on landing; throws follow a parabola with spin. Hide and show parts with **scale, never
  opacity** (Cavalry's Lottie export drops opacity animation). Wide canvas (the card is wide and short), empty first and
  last frames, about 5–6 s each, 30 fps.
- **App:** a `WorkoutLogCelebration` overlay on the good-habit card: drawn over the card's fill, under its text and
  buttons, so nothing becomes hard to read or tap. It is sized to the card height and the walk is stretched sideways
  to start and end off the card, as on the form (`WorkoutFigureLayout`). A pure picker (`WorkoutSceneRotation`, tested)
  chooses the next scene. The ViewModel sends a one-shot "logged" event; undo stops the scene. Lottie files load only
  when a scene plays and are released after it (the test phone is short on memory).
- **Rules kept:** mirrored in right-to-left; "remove animations" plays nothing (the existing completion bounce stays);
  haptic taps on the drop and the catch (`ThemeHaptics`); decorative only, so no new strings and nothing read aloud.

## Owner answers (2026-12-13)

1. Places: the Build tab card **and** Home's compact row (he will be small there).
2. Scene 1: **squat** with the bar on his shoulders.
3. Scene 2 (walk off or flex first): **both** (2026-12-14): two dumbbell versions, one with a double-biceps flex, one
   that walks straight off.
5. (2026-12-14) Add a **jump rope** scene: skips, speeds up, trips on the rope, shakes it off, double-under, rope round
   the neck. Bench press: **side view** while he is on the bench. Scenes take **turns in order**.
4. Plays on **every + tap**.

## Progress

- **He grows with the streak (2026-12-15):** He grows with the streak (2026-12-15): one size per streak week, four sizes (`WorkoutGrowth`, worked out from the streak, never stored): the app widens the arm, shoulder and chest layers by name while drawing (Compottie dynamic properties), so the scene files stay the same. See DEVELOPMENT_STATUS.md for checks.
- **Scene 1 (barbell drop) is in the app (2026-12-13, owner OK after the shorts fix):** `tools/cavalry/card_barbell.js`
  -> `card_barbell.json` (720x360, 30 fps, 237 frames, about 7.9 s, one shot, first and last frames empty), copied
  minified to `shared/src/commonMain/composeResources/files/workout_card_barbell.json`. The man comes from the shared rig
  `tools/cavalry/human_rig.js` (also used by `human.js`); with `jointLegs` he has thigh + shin (solved per frame so the
  feet stay planted) and each half of his shorts rides on its thigh, so the leg openings follow the knees.
  In the app: `rememberWorkoutLogScene(theme, todayCount)` (`components/themeanim/WorkoutLogScene.kt`) returns a draw
  modifier for `NixCard`'s new `scene` slot (drawn on top of the card, text included; owner asked for above the text on 2026-12-13; taps pass through). It plays once each time today's count
  goes up on a workout-themed habit, on the Build tab card and Home's row; a log while he is still on the card does not
  restart him; undoing the log (- right after +) makes him vanish at once; nothing plays with "remove animations"; RTL mirrors him; the file loads when a workout card shows (only workout cards load it), so the first log starts at once.
  `WorkoutCardSceneLayout` (unit-tested) stretches his walk on cards wider than the scene, so he always enters and
  leaves fully outside the card.

- **All five scenes are in the app (2026-12-14):** `WorkoutCardScene` lists them in turn order: barbell (237 frames),
  dumbbells with the flex (`card_dumbbells.js`, 285), bench press (`card_bench.js`, 297), dumbbells without the flex
  (`card_dumbbells_quick.js`, 243), jump rope (`card_rope.js`, 285). `card_all.js` builds the four new ones in one
  Cavalry run. The scene for a log comes from the habit's all-time total (`forLog(totalTimesDone)`), so the order
  survives restarts with no stored state, the two dumbbell versions are never back to back, and + - + replays the same
  scene. The next scene's file is parsed while the card is idle. Every scene walks in on frames 0..52 and walks off
  over 44 frames from its own `walkOutStart`, so one layout covers them all; props (the bench, the flying dumbbells)
  only show from frame 40 to the walk-off, when the app does not shift the drawing (tested).
  - Dumbbells: curls one arm at a time, both together (the last rep grinds, sweat), swing back and toss; the hand
    weights vanish at the release and free copies fly off both sides, spinning.
  - Bench press: the bench drops in behind him (he flinches), he turns side-on (front figure squashes to nothing, the
    side figure grows), sits, lies back, unracks, 3 reps (the third sticks halfway and shakes), racks it with a clank,
    sits up, turns back, the bench lifts away, he walks off. The side figure is its own rig in `card_bench.js` with a
    2-bone solver for arms and legs; far limbs are darker and behind the bench.
  - Jump rope: one tall loop whose `scale.y = cos(phase)` swings it over his head and under his feet; a copy behind the
    body and one in front, switched at the top and bottom where both look the same.
- **+ - + fix (2026-12-14):** the progress snaps back to the first (empty) frame whenever he stops, so a new log never
  shows him for a moment where the undone one cut off.

## Why not parallel sessions

All three scenes are built in Cavalry, one desktop app driven by screen control, and they share one rig file. Parallel
sessions would fight over the same Cavalry window and file, so this runs in one session, scene by scene.
