# Workout card animations (plan, 2026-12-13, not started)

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

## Open questions for the owner

1. Which places: only the Build tab card (about 190dp tall, room for him), or also Home's compact row (about 64dp,
   he would be tiny) and the habit's detail screen?
2. Scene 1: squat with the bar on his shoulders, or an overhead press?
3. Scene 2: after tossing the dumbbells, does he walk off, or keep working out (for example a flex) and then walk off?
4. Should he play on every + tap, or only when the day's target is reached (once a day for most workouts)?

## Why not parallel sessions

All three scenes are built in Cavalry, one desktop app driven by screen control, and they share one rig file. Parallel
sessions would fight over the same Cavalry window and file, so this runs in one session, scene by scene.
