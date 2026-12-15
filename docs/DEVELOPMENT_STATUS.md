# NixUra — Development Status



## Coach replies written in live (2026-12-15, branch `claude/coach-typing-reveal`)

- **Owner request:** coach replies should not appear all at once but as if written live. Chosen: an in-app animation (the full reply still arrives at once from the Worker; true streaming was not chosen).
- **Change:** `CoachUiState.revealAfterId` (set in `onSend` to the newest message id on screen; reset on new chat, open chat, and deleting the open chat; raised by `onRevealed`). `CoachScreen` reveals coach replies above it word by word: `wordEnds` + `revealMillis` (40 ms a word, 0.3 to 1.6 s), words not yet shown drawn `Color.Transparent` so the bubble keeps its final size and screen readers get the whole text. Tap shows it whole; progress cards appear after the text; `rememberReducedMotion()` shows it at once. No new strings.
- **Verification:** `CoachRevealTest` 3/3; full `:shared:testAndroidHostTest` run 1083 tests with only the new test's own expectations wrong at first (fixed, re-run 3/3); `:androidApp:assembleDebug` and `:androidApp:assembleRelease` OK. A separate checker (proven first on a planted copy) found one bug: a reply cut short by the next send stayed half see-through; fixed (a reveal that stops animating shows whole) and re-checked clean. Release build (R8) installed on the owner's phone and confirmed by the owner. Not looked at: Arabic/RTL on the phone. iOS not built (common Compose code only; unverified there).
- **Phone signing note:** the phone's app is a release build signed with the debug key; `assembleRelease` now signs with the Play upload key (`~/.gradle/gradle.properties`), which Android refuses as an update. To keep the phone's data, the release APK was re-signed with the debug key (`apksigner`) before `adb install -r`.

## AI coach: separate chains for chat and voice notes (2026-12-15)

- **Problem:** chat and voice notes shared one `AI_CHAIN` starting with Gemini Flash-Lite. A voice note can take up to 3 AI calls. On 2026-12-13 three testers sent 35 voice notes and no chats, which used up Flash-Lite's free daily quota (about 500 requests), so chat fell back to slower services.
- **Change (`workers/notion`):** new vars `AI_CHAT_CHAIN` (`gemma,cloudflare,groq,openrouter,gemini`) and `AI_VOICE_CHAIN` (`gemini,groq,gemma,cloudflare`); blank or missing means `AI_CHAIN`. `CoachService` takes `{ chat, voice }` lists (a plain array still works). New `gemma` provider on `GEMINI_API_KEY` (`GEMMA_MODEL=gemma-4-26b-a4b-it`, no JSON mode, no audio; its own free quota, about 14,400 a day by third-party readings). `CF_MODEL` moved from Llama 3.3 70B to `@cf/google/gemma-4-26b-a4b-it` with `CF_THINKING=off` (`chat_template_kwargs.enable_thinking=false`): about 26 Neurons a chat instead of about 115.
- **Verification:** `npm test` 24/24 (4 new AI tests), `npm run typecheck` clean. The Workers AI model and its `enable_thinking` switch were checked in the live catalogue (`wrangler ai models`). Gemma on the AI Studio key is **unverified** until a real chat after deploy.
- **Live vars checked (version 561ab75d):** all match `wrangler.jsonc` except `AI_VOICE_PER_DAY` (live 50 for testing, repo 2); deploys must keep passing `--var AI_VOICE_PER_DAY:50` until the Play release.
- **Deployed 2026-12-15 (owner OK):** `npx wrangler deploy --var AI_VOICE_PER_DAY:50`, Worker version `19a91f88` (voice limit confirmed 50 live). First app test (owner's phone, 15:58-16:00 local): chat 1 answered by Gemma with no fallback; chat 2 Gemma 503 then Workers AI (Gemma 4, thinking off) answered; voice note: Gemini listen 503, Groq transcribed, then the pick step went Gemini 408, Groq 204 (empty answer), Gemma 408, and Workers AI answered. Gemini/Gemma 503s look like load on Google's side; the Gemma 408 in the voice pick step costs up to 11 s before Workers AI. **Second deploy (same day, owner OK), version `9970af02`:** Gemma 4 on the Gemini API thinks before every answer by default (hidden thought parts the Worker drops, but the wait stays; that caused the Gemma 408s), so the `gemma` provider now sends `thinkingConfig.thinkingLevel: MINIMAL` (zero thought tokens; `includeThoughts: false` is ignored on Gemma 4). `AI_VOICE_CHAIN` is now `gemini,groq,cloudflare,gemma`. Tests 24/24, typecheck clean, voice limit still 50 live. Re-test: the voice note was handled by Gemini in one call, but both chats still had `gemma 408` (11 s) before Workers AI answered, so thinking was not the cause; Gemma on the free Gemini API is just slow or busy. **Third deploy (owner OK), version `e6b00c01`:** `AI_CHAT_CHAIN` is now `cloudflare,gemma,groq,openrouter,gemini`, and every attempt is logged with its time (`ai_ok <service> <ms>` and `ai_fallback <service> <status> <ms>`; no user text). Workers AI's free 10,000 Neurons a day are about 380 chats; past that, chat falls to Gemma. Still to check: Workers AI Neurons in the dashboard the next day; `npx wrangler rollback` to the previous version `561ab75d` if it breaks.

## Resting pages draw a quarter of the frames (2026-12-14)

- **Owner report:** the app felt heavy on the phone. Measured on the owner's Oppo (120 Hz, debug build), nobody touching it: Home ~72 frames a second and 110 to 129% CPU, Build ~71, Quit ~41, Events ~32, the Coach chat 12 (sky twinkle only).
- **Causes:** (1) a looping card kept looping when scrolled out of view: only whole tab pages paused, so a half-full water card below the fold redrew the window 60 times a second; (2) ambient loops stepped 60 times a second; (3) the sky twinkle stepped 12 times a second on its own timer, on frames of its own. Quit and Events had no loops: their extra frames were a meteor in the sample (1.1 s at full rate every 9 to 20 s, kept as is: a fast streak needs the full rate).
- **Fix:** `OnScreenGate` (`components/AnimationGate.kt`, `Modifier.onVisibilityChanged`) wraps `GoodHabitCard`, `EventCard` and Home's `TodayRow`, so their loops run only while any sliver is in view (it starts as hidden: the callback only reports changes, so a card that starts out of view never heard "false" when it started as visible). `AMBIENT_FRAME_MILLIS` 16 -> 33 ms (30 steps a second). The twinkle now sleeps to the next step on the frame clock, every 3 ambient steps (99 ms, about 10 a second), so it lands on frames the loops draw anyway.
- **Measured, owner's phone, idle 10 s, before -> after:** Home 708 to 725 -> 119 to 221 frames (CPU mostly 32 to 53%); Build ~710 -> 111 to 232. Pixel 9 emulator on the host GPU (60 Hz; the default SwiftShader emulator renders in software and cannot measure this): Home with the water row out of view 578 to 587 -> 120 to 174; with it in view 603 -> 372, and the wave still moves.
- **Verification:** `:shared:testAndroidHostTest` 1077 tests, 0 failures; `installDebug` on the emulator and the phone (compiled for speed). Not looked at: the water wave and prayer art at 30 steps on the phone by eye (owner to judge), the event glow, Arabic/RTL; iOS not built (`onVisibilityChanged` is common Compose UI; unverified there).
## Add-habit form: cards show the theme animation, "morning walk" gets its theme (2026-12-14)

- **Owner feedback (phone):** the cards on the New good habit form showed the stars behind them but hid the theme animation (footprints, pages); and "walk" got the walk theme while "morning walk" did not.
- **Cards:** frosted cards drew a pre-frosted picture of the sky, never the live layer under them. Now `HabitThemeBackdrop` records its scenes (`frostSource`) and hands them to the page through `LocalFrostBehind`; `NixCard` passes it to `FrostedBackdrop`, which draws the scenes under a light 6dp blur (`CardLensBlur`) between the frosted sky and the card tint. Only on this form (the one screen with a theme backdrop) and only with a live blur (Android 12+ and iOS); on Android 11 and older the cards look as before.
- **"morning walk":** the lexicon had a mixed `morning` entry owning "morning walk", "morning stretch", "مشي الصباح" and "رياضه الصباح"; the longer phrase beat "walk", and `morning` has no theme. Moved them to `walk`, `stretch` and `workout` (and "nature walk" from `sunlight` to `walk`); `morning` keeps "make coffee mindfully". Coach topics are unchanged (all were already Movement except "nature walk", now Movement instead of Morning). Tests: `HabitThemeDetectorTest` (walk, workout and reading inside longer names).
- **Existing habits** keep the theme stored when they were saved: a "morning walk" saved before this fix keeps the default look until it is opened and saved again (every save detects the theme from the name again).
- **Verification:** `:shared:testAndroidHostTest` 1080 tests, 0 failures; `:androidApp:installDebug` OK. On the Pixel 9 emulator (English UI, Arabic digits): the "Morning walk" quick pick now plays the footprints, and the trail shows blurred through the How often and Reminders cards, text still clear. On the owner's phone (Oppo Reno 10, Android 15, 360dp; installed and compiled for speed): the same, footprints blurred through both cards. Cost, A/B on the phone (debug build, same conditions, 8 s on the form): see-through off 0.4% janky, median frame 10 ms, GPU 5 ms; on 0% janky, 11 ms, GPU 6 ms (about 1 ms more per frame). A first test showed 39 to 41% janky on the form and the Build tab, but that was WhatsApp (109 to 167% CPU) and Link to Windows (119%) busy in the background right after an install; with them quiet the Build tab scrolled at 0.14% janky. Not checked on a screen: the pages, water and workout scenes through the cards, Arabic/RTL, the light theme (no sky, so cards stay solid by design); iOS not built (unverified).

## Quit counters with Arabic digits in the English UI (fixed 2026-12-14)

- **Bug (owner's phone):** English UI + Arabic digits: the quit counters showed one digit per block ("٢" where 23 was meant), so the seconds looked stuck (only the tens digit was visible, and it changes every 10 s).
- **Root cause:** letter spacing. The counter style (`NixType.counter`) has `letterSpacing = -0.5sp`. Android draws Arabic-Indic digits as an Arabic-script run, and tracking on such a run drew the two digits on top of each other. The Arabic UI already sets tracking to 0, but in the English UI `AppLocale.style`/`letterSpacing` kept it, because `hasArabicLetters` (on purpose) leaves out the digits. The 1 s tick in `HabitsViewModel`, `toCounterParts` and the digit conversion were all correct. Reproduced on the Pixel 9 emulator at 360dp ("00" hours drawn as one "٠").
- **Fix:** `locale/LocaleTypography.kt`: new `hasArabicDigits`; any text with Arabic-Indic digits drops letter spacing (`style` sets it to 0, `letterSpacing` returns Unspecified), the same rule Arabic letters already had. This covers every `Text` with Arabic digits, not only the counters. Also `CounterBlocks` now sizes its digits by measuring what it really draws (chosen digits, same locale style, widest digit) instead of a Latin "88" (`components/CounterText.kt`). Test: `CounterTextTest` (value text, width sample, tracking in both languages).
- **Verification:** `:shared:testAndroidHostTest` 1077 tests, 0 failures, and `:androidApp:assembleDebug` OK, both on top of PR 77. On the Pixel 9 emulator at 360dp, all four combos (English/Arabic UI × Latin/Arabic digits) show two digits per block and tick every second on the quit card; the quit detail screen checked in English + Arabic digits. **Not on the phone yet** (to be installed with the merged master build). iOS not built (same shared code; unverified).
- **Seen, not changed:** in the English UI with Arabic digits, short durations such as "3d 23h" stay in Latin digits, because `Digits.localize` keeps digits glued to Latin letters (meant for typed codes like "mp3").

## Workout theme characters, Lottie (2026-12-13, the human is in the app)

- **What:** three original workout characters made in Cavalry from scripts, exported as Lottie: a human (curls + double-biceps flex), "Chonk" (bean creature, hop + flex) and a gym tabby cat (3 curls + flex). Each walks in from the start side, then loops its workout. Files, frame ranges and rebuild steps: `tools/cavalry/README.md`.
- **Owner pick (2026-12-13): the human.** Polished after review: the leg tops no longer show red past the shorts at the hips, the arms are one tapering shape (shoulder cap, bicep and elbow blend), the flexed arm has a shoulder cap, a small dip and a teardrop bicep peak that grows up to 2.75x on each pump, and the walk is a 5-step stride with pulsing speed, hip sway and shoulder counter-tilt, a level shirt hem with the shorts tucked under it, a chin shadow under the head, a V-neck cut into the shirt with the neck running down behind it and curving into the shoulders (one continuous skin shape, no line between neck and chest), and the whole file is now one seamless loop: walk in, work out, take a breath, stroll off the end side (362 frames, about 12 s: walk-in 0–76, workout 77–262, breath 263–276, walk-out 277–361; first and last frames empty).
- **Why original:** the owner showed Stitch and Tom as references; recognisable lookalikes of studio characters are not safe in a store app, so these only borrow the mood.
- **In the app (2026-12-13, owner OK):** Compottie 2.3.3 added (2.4.0 needs Compose 1.13 and Kotlin 2.4.21, so not taken). `WorkoutScene` replaces `EnergyScene` (deleted); the enum value `ENERGY_PARTICLES` became `WORKOUT_FIGURE` (only used in code, never stored). He loops forever behind the Add/Edit Good Habit form when a workout name is typed. **Placement (owner's pick, 2026-12-13, "version B"):** he stands in the empty space under the form, never behind the cards: the form marks where its content ends (`ThemeFreeSpaceMarker`, read through `ThemeSceneParams.freeSpace`), he is sized to fit that gap (at most 2/3 of the page), and with too little room (keyboard open, a long form) he fades away instead of shrinking. A small figure gets its walk stretched sideways so his first and last frames are always fully off screen (pure math in `WorkoutFigureLayout`, tested in `WorkoutFigureLayoutTest`); on a 360dp phone the stretch can make his feet slide a little during the walk. Tried and dropped the same day ("version A"): a big figure behind the cards with the cards turning see-through as he passed. Drawn at 85% as one faded layer, mirrored in RTL (walks in from the right), the flex as a still frame with "remove animations". The shine lines at the flex use scale instead of opacity: Cavalry's Lottie export drops opacity animation, so they used to show all the time.
- **Verified:** `:shared:testAndroidHostTest` 1069 tests, 0 failures; `:androidApp:assembleDebug` OK; on two emulators (Pixel 10 Pro in English, Pixel 9 in Arabic): he walks in from fully off screen (from the right in Arabic), curls, flexes and walks fully off, standing under the Add habit button. Not yet on the owner's phone (it was disconnected).
- **Not done:** "remove animations", the light theme and the keyboard-open fade were not looked at on a screen (code only); not on the phone yet; iOS not built (Compottie supports iOS; unverified). `cat.js` and `creature.js` still use opacity animation, so their Lottie files would show those parts all the time.
- **Card scenes (built 2026-12-14, `docs/WORKOUT_CARD_ANIMATIONS_PLAN.md`):** five workouts take turns over the workout card (Build tab and Home row) each time a workout is logged: barbell squats, dumbbells with a flex, bench press (side view), dumbbells without the flex, jump rope (`WorkoutLogScene.kt`, `WorkoutCardScene`, `NixCard(scene = ...)`, `WorkoutCardSceneLayout`). The man draws on top of the card text, fully opaque (owner, 2026-12-13); + then - makes him vanish at once and the next + starts clean (the + - + flicker is fixed). The Add habit figure is fully opaque too. Verified: `:shared:testAndroidHostTest` 1074 tests, 0 failures; `:androidApp:assembleDebug` OK; on the Pixel 10 Pro emulator (English) five logs on a test habit played the five scenes in order over the card (test habit deleted after). Not checked: Arabic/RTL on a screen, light theme, the phone for scenes 2 to 5; iOS unverified.
- **Workout man grows with the streak (2026-12-15):** one size per streak week (days / 7 for a daily habit, weeks for a weekly one), four sizes; `WorkoutGrowth` lists the scene layers it widens and how much, `rememberWorkoutLogScene(habit)` passes the level, and Compottie dynamic properties scale those layers while drawing (no new files, nothing stored). Compottie 2.3.3 hands the scale over in percent but reads the answer as a factor (`WorkoutGrowth.grownAxis` converts). The rig's nulls that shared a name with a shape are now `bicep_pv`, `deltoid_pv` and the bench's `side_torso` (renamed in the scene files too), so nothing grows twice. Tests: `WorkoutGrowthTest`, `WorkoutGrowthLayersTest` (reads the five files). Verified: `:shared:testAndroidHostTest` 1088 tests, 0 failures; `:androidApp:assembleDebug` OK; on the Pixel 10 Pro emulator a build forced to the biggest size played the barbell, bench and dumbbell scenes with wider shoulders and chest and thicker arms, joints in place (test habit deleted after). Not checked: a real multi-week streak, the phone, RTL; iOS unverified.

## Narrow phones, Home spacing, alarm self-repair, version 1.3 (2026-12-12)

- **Why layouts differed:** the owner's phone (Oppo Reno 10) is 360dp wide; the emulator is 427dp (same 480 dpi and font scale 1.0). Screens checked on the emulator had ~16% more room. Check at 360dp with `adb -s emulator-5554 shell wm density 569` and undo with `wm density reset`.
- **Quit summary card:** two rows (total on top; Saved and "Longest now" as two equal small stats). New `FitText` (`components/NixText.kt`, Compose `TextAutoSize`) shrinks money and totals instead of cutting them. New string `summaryLongestLabel` (EN + AR).
- **Home:** sections 16dp apart (was 18), and each label sits 4dp above its own cards; the See-all link's 48dp touch height is trimmed from the layout (`HomeSection`), so it no longer adds a gap.
- **Coach:** the 2x2 quick actions share one height per row (a wrapped label no longer makes uneven cards).
- **Exact alarms:** `AndroidNotificationScheduler.rearmIfExactAccessChanged()` runs on every `MainActivity.onResume`: if exact alarms were switched on or off since the plan was armed, it re-arms (ColorOS held the system broadcast while the app slept). The good-habit reminder sheet now shows "Exact alarms are off… Allow exact alarms" when they are off (the event form already did); the text now says reminders can arrive up to an hour late (EN + AR).
- **Version:** 1.3 (build 4) on Android and iOS, so the release APK installs over 1.2.
- **Merged 2026-12-12:** the voice-note set-times branch (`claude/beautiful-pasteur-cb251d`, Room v14) is in this build and in the 1.3 release APK. Its Worker prompt change is **not deployed** yet (needs the owner's OK), so spoken times work in the app only after that deploy. Emulator upgraded v13 → v14 with data kept.
- **Verification:** `:shared:testAndroidHostTest` and `:androidApp:assembleDebug` pass; the Quit, Home, Build, Events and Coach tabs were checked on the emulator at 360dp. Not checked on the phone (it disconnected before install).

## Water reminders lost during the day (fixed 2026-12-12)

- **Symptom (owner, phone):** good-habit reminders came in the morning, then none during the day.
- **Cause:** water nudges were armed with `setWindow`, which Doze holds while the phone sleeps; when the screen woke they arrived over 45 min late and `ReminderReceiver` dropped them silently. Mornings worked because the phone was in use.
- **Fix:** water is armed with `setExactAndAllowWhileIdle` (exact alarms allowed) or `setAndAllowWhileIdle` (not allowed), still never an alarm clock. Late nudges go through `domain/notification/LateNudgePolicy`: shown unless a newer nudge for the same habit is already due, or over 3 h late. `LateNudgePolicyTest` (5 tests).
- **Also found:** today's reinstall reset NixUra's "Alarms & reminders" (exact alarm) permission on the phone; until it is turned back on, on-time reminders may arrive up to 1 h late on ColorOS.
- **Verification:** `:shared:testAndroidHostTest` and `:androidApp:assembleDebug` pass; installed on the phone, and `dumpsys alarm` shows water now armed allow-while-idle (flag 0x20, was 0x0). Not yet seen: a real daytime water nudge arriving after the phone slept.

## Voice reminders: set times (2026-12-12, branch `claude/beautiful-pasteur-cb251d`, on top of `claude/good-habit-detail`)

- **Problem (owner):** "medicine, remind me 4 times a day" or "remind me at 3, 6 and 8" made a habit with the default
  reminders (every 5 h, 9 AM to 9 PM; the sheet then said only 3 fit). Causes: the Worker change from 2026-12-12 (#59)
  was never deployed, and the reminder model could only store a window + interval, so exact times were lost
  ("3, 6, 8" became 3 PM and 6 PM).
- **Owner decisions (2026-12-12):** a new "At set times" mode with **Room v14** (approved); "N times a day" = N set times
  spread over the window, ends included; bare hours = PM unless morning/AM is said; Egyptian-day meal times.
- **Built:** `HabitReminderSettings.timesMinutes` + `good_habits.reminder_times` (`MIGRATION_13_14`, nullable TEXT
  "540,780", synced as `reminderTimes`; nothing deleted, existing habits keep their interval). `HabitReminderRules`
  (`setTimesOf`, `spreadTimes`, `cleanTimes`; set times for any habit but prayer, water with set times follows them),
  `HabitReminderPlanner` (fixed times, no drift after a log, stop once the goal is met), `SpokenReminderMapper` (times
  said = set times, N a day = spread). Reminder sheet: "Every few hours | At set times" chips, one row per time (tap to
  change, × to remove, never the last), "Add a time" (up to 12); status "On · 4 set times". Voice review card:
  "4 reminders · 9:00 AM, 1:00 PM, …". Edge cases: a once-a-day goal with several set times grows to their count
  (reminders would stop after the first dose); event reminders that are all already past become one at the event time
  instead of none. Worker prompt: PM rule, meal times, "remind me" = perDay, quit habits get no reminders, event
  "the morning of" (+ tests).
- **Verified:** `:shared:testAndroidHostTest` and `:androidApp:assembleDebug` pass; `npm test` in `workers/notion`
  (20 tests); `tools/room_migration_check.py` ALL OK. On a separate emulator (`NixUra_Perf_Clean`, not the shared one,
  so other sessions' v13 builds keep working there): v13 → v14 upgrade with data kept, the sheet in Arabic (chips, seeded
  9 ص / 1 م / 5 م / 9 م, remove, add 10 م via the picker), detail line "مفعّلة · 4 أوقات".
- **Worker deployed** 2026-12-12 with the owner's OK (version `0ceb30d3`, from this branch; it also carries #59's
  reminder fields): `/health` 200, `/v1/coach/voice` without sign-in = 401.
- **Not verified:** a real voice note on the phone (the app side needs this branch installed); alarms firing (notifications were blocked on that emulator); English and light theme on screen; the phone;
  iOS (no Mac). Note: `NixUra_Perf_Clean` now holds a v14 database; the shared `emulator-5554` was not touched.

## Quit tab fixes from the critique (2026-12-12, branch `claude/quit-tab-fixes-96feda`)

- **Form:** start time right under the name; button "Start tracking · Counter starts <choice>" (plain for "Just now"); hint "The counter starts from the moment you pick."; neutral coach card with "More about this"; muted hide-name eye and even spacing; "You're already tracking X · Open X" (name, or category when recognised with confidence; never blocks); "Discard this habit?" on Back with a typed name (`Navigator.setBackGuard`/`userBack`, the same code as the Build branch); colour circles read out by name. Edit shows a read-only "Counting since" row (no start-time editing, no DB writes).
- **Quit tab:** summary card = clear time of all habits, longest habit, Saved in the card's exact format (`QuitListSummary`, tested), chevron; "Quitting N" without money; new `infoNextWin` text. Skeleton while loading. Long-press + drag reorders (saves `habits.sort_order`); ⋯ opens the options. Home unchanged.
- **Quit card (Quit tab only; Home uses `QuitHabitRow`):** next milestone replaces the category line; stage dots and their label removed. Counter and streak colours unchanged.
- **Verification:** `:shared:testAndroidHostTest` (1033 tests) and `:androidApp:assembleDebug` pass. Emulator (2 habits): summary card (Saved matches the card to the cent), next-milestone subtitle, ⋯ sheet, drag reorder and the order after a force-stop and restart, Edit "Counting since", add form (banner, coach card, button text, discard prompt on system Back). Not checked: TalkBack (Move up/down, colour names), the loading skeleton (data loads too fast to see), the phone, Arabic on screen, light theme, iOS (no Mac).

## Build tab fixes (2026-12-12, branch `claude/build-tab-fixes-55038c`, merged 2026-12-12)

From the owner-approved Build tab critique (cards unchanged):
- Build tab: long-press a card = drag to reorder (`ReorderableColumn` + `GoodHabitsViewModel.onReorder`, `good_habits.sort_order`, no schema change). The tab's long-press sheet code is gone (it lives on the detail's ⋯); Home unchanged. Header copy: "Replace the old" / "Habits to build" / "Small wins that take the old habit's place." (Arabic too).
- Good-habit form: quick picks fold away once a name is typed; "+ Write my own" removed (string deleted); "Give it a name first" hint; weekly stepper label "How many days" (also in the voice-note editor, same string); the water goal sits inside "How often" in place of the Daily target row (`WaterGoalFields`); water page selections in `waterDeep` (`NixColors.withWaterSelections()`), the water steppers' live buttons filled with the page accent; duplicate name = frosted strip with "Open <habit>" and "Add a second card" (hides the strip, never blocks).
- Discard prompt: `Navigator.setBackGuard/clearBackGuard/userBack`; Android's system Back and the form's arrow go through `userBack`, Save and "Open" leave directly. iOS has no system Back, the arrow works the same.
- Water first pour: the stream starts wide at the top of the screen and narrows as it falls (gravity easing, 520 ms), with a soft glow and a light streak; a larger splash burst when it lands. Bubbles unchanged.
- Verified: `:shared:testAndroidHostTest` and `:androidApp:assembleDebug` pass. On the emulator (English): drag reorder, order kept after an app restart (then put back), header, folding picks, hint, "How many days", water look and pour, strip on water and prayer pages, "Open" to the detail, discard prompt from system Back and the arrow, no prompt once the form is back to its start. **Not checked:** the owner's phone, Arabic/RTL on screen, light theme, TalkBack Move up/down, iOS (no Mac).

## Voice note sheet: Dawn horizon (2026-12-13)

- Owner picked concept A ("Dawn horizon") from five sets of animated proposals. `presentation/voice/DawnHorizon.kt` replaces the round mic (`MicOrb`, removed) in Listening, Understanding and Done: voice-driven hills, a sky that warms with the voice, the sun rising while understanding, a tick on the sun when done. Listening and understanding share one scene (`contentKey` "dawn"), so the sun rises in place. The whole scene stops the recording; the hint now reads "Tap anywhere to finish" (EN and AR). Owner follow-up (same day): stars scattered at random, the sheet taller (520dp), and the scene fills the whole sheet top to bottom (`NixSheet(edgeToEdge = true)`), with the Done buttons in the ground. Second follow-up: the sun now emerges from fully hidden with its glow growing (no sudden halo), matches the proposal's flat orange disc and bold tick, and Done shows the added items as cards that slide up (`VoiceStage.Done.items`). Understanding and Done were checked on the emulator with a temporary, uncommitted preview path (the emulator has no microphone). Third follow-up: the review step moved into the same scene like the proposal (title, items as cards with a check, the Add button; the transcript and the long hint are gone, `voiceReviewHint` replaced by `voiceReviewSubtitle` in EN and AR). Checked on the emulator the same way: the cards, the check toggle and the count on Add, tap a card to open the fix form, Cancel back with the sun still up. Fourth follow-up: a pencil on each review card, the tick draws on the sun as soon as the review shows, and Back from the fix form now returns to the list instead of closing the sheet (new `NixSheet(onBack)` + `SheetBackHandler` expect/actual: Android registers on the sheet dialog's Back dispatcher, iOS is a no-op since it has no Back button; iOS unverified). Checked on the emulator: tick, pencil, Back to the list, a second Back closes. Fifth follow-up: the sheet jumped at the result with one or two items because the review and the result each called `DawnHorizon` from a different place, so Compose rebuilt the scene (height snapped, sun reset) and the sheet slid to catch up. Now one `DawnStage` call draws every dawn step and the result keeps the review's 400dp height; logged on the emulator, the height now glides (1311 to 1451 px) and the sheet follows in one direction. The tick draws like a pen stroke (950 ms, logged frame by frame). Voice water habits default to 12 cups of 250 ml (3 L) through the Worker prompt (deployed 2026-12-13, version 561ab75d, still with the 50-a-day test limit).
- Verified: `:androidApp:assembleDebug` passed; Listening and Understanding seen on the emulator (it has no microphone, so the hills stayed calm and the note failed as "couldn't hear anything"). **Not yet seen:** the hills moving with a real voice and the Done scene; both need a phone.

## README voice screenshots (2026-12-13)

- The single `voice-note.png` is replaced by the owner's three phone captures of the Dawn horizon sheet (`voice-listening.png`, `voice-understanding.png`, `voice-review.png`, scaled to the other screenshots' 600x1347), shown as their own row under "Coach, voice and widgets".

## README screenshots refreshed (2026-12-13)

- `docs/screenshots`: 24 screens retaken on the Pixel 10 Pro emulator (version 1.3, clock set to 2:00 PM, status bar in demo mode), plus 7 new ones: `water-detail`, `rewards`, `reward-coins`, `reward-moment` (a real backdated habit's reward moment), `profile`, `guide`, `voice-note`. README gallery updated (new Rewards row; "Coach, voice and widgets"). `welcome`, `sign-in` and `widgets` are still the November pictures (taking them needs signing out or a home-screen widget setup).
- Not redone: the Play store slides in `docs/store/screenshots` (`tools/make_store_graphics.py` can rebuild them from these).
- Seen while taking them (not fixed): after cancelling a voice note with Back, taps on the bottom of Home stop working until the app restarts; the Arabic coach welcome shows "days 8" in English; "Today's thought" stays Arabic after switching back to English until the app restarts.

## Drag-to-reorder: edge scrolling and motion (2026-12-12)

- `ReorderableColumn` rewritten: the held card stays exactly under the finger, lifts with a spring (scale 1.035 + shadow), neighbours glide out of its way (spring) instead of jumping, a light tick on each slot change, and on release it springs into its slot. "Remove animations" turns the slides off.
- Edge scrolling: `TabScreen` now shares its scroll state and visible band (`LocalScrollViewport`, nav bar excluded). Within 96dp of the top or bottom the page scrolls with the card, up to ~18dp per frame, faster nearer the edge; swaps keep up while it scrolls.
- Glitch fix (same day, owner report "cards glitch to their place then move"): slides used to start from `onGloballyPositioned`, one frame after layout, so a passed card showed for a frame in its new slot. Slot tops are now worked out from the measured heights in composition, and each glide is a time-based critically damped spring (`Glide`) started in the same frame; the drop no longer flashes its slot either (the draw reads the held key live).
- Verified: `:shared:testAndroidHostTest` and `:androidApp:assembleDebug` pass. Emulator (Build tab): a temporary per-frame position log while dragging one card past two showed no jumps or back-and-forth on any card; edge scrolling both ways. Not checked: the phone (it was unplugged), Quit tab by hand (same component), TalkBack, iOS.
- PR: the first version (#71) was closed unmerged at the owner's request; this fix goes in a new PR after the owner tries it.

## Reorder base and quit detail touches (2026-12-12)

- **Room v13** (owner-approved): `MIGRATION_12_13` adds `sort_order INTEGER NOT NULL DEFAULT 0` to `habits` and `good_habits` and numbers existing rows in the old order (created_at, id), so nothing moves. Lists order by `sort_order, created_at, id`; new habits go last (`nextSortOrder`). Synced as an optional `sortOrder` in both payloads (older records keep the phone's place). Nothing deleted. `tools/room_migration_check.py`: ALL OK. Upgrade checked on the emulator (v12 data kept, order unchanged).
- `HabitOrderRepository` (domain) + `HabitOrderRepositoryImpl`; `HabitsViewModel.onReorder` / `GoodHabitsViewModel.onReorder`. `presentation/components/ReorderableColumn`: long-press (from the card's own long-press) then drag, swaps past half a neighbour, saves once on release, TalkBack "Move up / Move down". The Quit and Build tabs are wired to it by their own sessions (not yet). Not checked on the phone.
- Quit detail: the record line (Best · Slips · Since) sits in a quiet card; "a slip is not a failure" shows only under the relapse calendar once a slip exists.

**Last updated:** 2026-11-03 (Round 3: water fill, widget parity, delete with undo, money saved, calendar imports)

## Events tab fixes from the critique (2026-12-12)

Owner-approved fixes 1-4, 5a and quit link option A (critique score before: 27/40).
- **One save model (P1):** the event form keeps name, date, category and reminders in one draft (`presentation/events/EventFormDraft`), saved by one Save. New reminders in Edit show "Not saved yet"; "Save changes" is greyed out until something changed. Back with changes asks "Discard your changes?" (Keep editing / Discard). New back hook: `Navigator.guardBack` / `releaseBack` / `backPastGuard` and the `BackGuard` composable (covers the screen's arrow and Android system / predictive back; iOS has no edge-swipe back in the app yet, so there it covers the arrow). Trade-off agreed with the owner: OS alarms update on Save, not on each reminder tap.
- **List:** `domain/event/EventTimelineBuilder` = next event (full `EventCard`, "Next up"), later events as `EventCompactRow` under This week / This month / Later, past events folded into "Past events (n)". Bell chip reads "N reminders" aloud; dates in the current year drop the year.
- **Form:** live card preview, order Name → Date & time → Category → Reminders, category chips with colour dots, "Give it a name to save.", primary button pinned in `SubScreen(bottomBar)`, Add to Home screen and Delete in the header ⋯ sheet (the old bottom stack is gone).
- **Empty state:** ghost "Import from a calendar" → Settings > Calendars (`EmptyState` gained an optional secondary action).
- **Quit link (option A):** the next event's card shows "By then: N days clear of <habit>" from `domain/calculator/StreakAtTimeCalculator` (app only; widgets, notifications and shares untouched). No Room change.
- **Verification:** `:shared:testAndroidHostTest` (1050 tests, new: `BackGuardTest`, `EventFormDraftTest`, `StreakAtTimeCalculatorTest`, `EventTimelineBuilderTest`) and `:androidApp:assembleDebug` pass. **Not checked on the emulator or a phone yet:** the shared emulator's database is at Room v13 from another branch, so this v12 branch cannot be installed there without clearing data; it goes into the lead session's combined build for the dark/light screen check. iOS not compiled (needs macOS): unverified.
- **Owner change after the merge:** later events keep their category theme (gradient, edge, glow from `eventCardLook`) at the compact row size, instead of a plain row with a colour bar. Checked on the emulator.
- **Merged 2026-12-12** into the combined build: its route-scoped Back guard was replaced by the shared `Navigator.setBackGuard` / `clearBackGuard` / `userBack` (the Quit and Build forms use it); `BackGuard` composable kept as a thin wrapper, `BackGuardTest` rewritten for it. Checked on the emulator after the merge (see below).

## Home fixes from the critique (2026-12-12)

- **Night order:** when the greeting is "Up late" (`DayPart.NIGHT`, 0:00-4:59) the Quitting list moves to the top of Home; the rest of the day keeps Scores, thought, Building, Quitting, Next event.
- **Score card:** label "This week" (`homeThisWeek`, replaces `homeToday`); caption under the rings "Breaking free and Discipline together" (`momentumCaption`), Arabic for both.
- **See all:** new shared `SeeAllLink` next to `SectionLabel` (`components/Primitives.kt`): textSecondary (rose on navy was ~3:1), small chevron, 48dp touch height, 12dp side padding, nudged 12dp toward the end so the chevron lines up with the cards. Used on Home; other tabs can switch to it.
- **Greeting:** no longer cut to one line; a long first name wraps under the greeting beside the mic.
- **Mic:** unchanged (owner choice). Quit card on Home untouched (the Quit session owns it).
- **Verification:** `:shared:testAndroidHostTest` (1030 tests, 0 failures) and `:androidApp:assembleDebug` pass; installed on the emulator and checked in the evening: "This week" label, caption under the rings, See all with chevron, greeting row. Not checked on screen: the night order (needs 0:00-4:59; the emulator clock was not changed), a long name wrapping and Arabic (the shared emulator's profile and language were left alone), the phone. The See all row is now 48dp tall, so the gap above the first card is a little larger.

## Good-habit detail redesign from the critique (2026-12-12)

- **Reminder line** under today's card ("Reminders: On · every 2 h"); tap opens the same reminder sheet as the long-press row (`HabitReminders.rowText` / `openFor`).
- **Stats (owner kept the old layout, 2026-12-12):** the four stat tiles and the 7/30-day card stay. "Days completed" reads "x of y" (days so far, today once done). The 7-day row says "Since you started" for a habit under a week old. The 30-day (weekly: 4-week) share says "Shows in N days" until the habit is that old. A "This week" card version was tried and dropped by the owner. Not checked on the phone yet.
- **Calendar** sits higher (first scroll); water's legend reads "Less water / More water" (`MonthCalendar` legend labels).
- **Header:** pencil + ⋯ (the card's long-press sheet: Edit, Reminders, Today notification, Add to Home screen, Delete). The red trash icon is gone.
- **Verification:** `:shared:testAndroidHostTest` passes; installed and checked on the emulator (Drink water: layout, ⋯ sheet, reminder sheet). Not checked: a weekly habit on screen, Arabic, light theme, the phone.

## Quit detail redesign from the critique (2026-12-12)

- **Pinned bar:** "Craving? Talk it through" (opens the coach about this habit, like the card's Craving?) and "I slipped" stay at the bottom on every scroll (`SubScreen` gained an optional `bottomBar`). The old full-width "Record relapse" button at the end of the page is gone.
- **Record line:** best streak · slips · since, in one row; the current streak is not repeated (the hero shows it). Each opens its info sheet.
- **Timeline:** folded to the Up next step; "See the full timeline" / "Show less".
- **Header:** pencil + ⋯ (the quit card's options sheet: I slipped, Edit habit, Hide name, Add to Home screen, Delete). No archive: habits have no archive action in code.
- **Timing:** `Strings.untilWords` rounds a day or more up to whole days, so 6 d 23 h reads "in 7 days" in the hero and the timeline. Home's quit card still says "Next: 2 weeks · 6d 23h" (Home is being critiqued in its own session).
- **Verification:** `:shared:testAndroidHostTest` passes; installed and checked on the emulator (pinned bar, record line, folded and opened timeline, ⋯ sheet). Not checked on the phone, in Arabic or in the light theme.

## Profile "Trends", gender, Home labels, sunrise mic (2026-12-12)

- **Profile:** compact header (ring avatar, name + pencil opens the edit form, "Since <month year>" from the first habit, age, gender, email). "Last 30 days" tiles show each score with a sparkline and the change (▲/▼) over 30 days (`domain/calculator/ProfileTrends`, tested in `ProfileTrendsTest`: scores re-computed every 3 days from history, a habit counts only from its start). Rewards row shows the count earned and "Next reward in N days". "Habits tracked" became "Days with NixUra"; the nearest event section is gone (it lives on Home and Events).
- **Gender:** optional Male / Female chips next to age in the edit form. Stored in `preferences` under `profile.gender` (no schema change), cleared with the account data, kept local on sign-in merge. Like age it is **not** backed up to the cloud yet. Not used anywhere else yet (planned: Arabic wording and the AI coach context).
- **Home:** "Today" label above the score card; the good-habit list label is "Building".
- **Mic:** sunrise gold (orange to light gold) with a soft halo and a navy icon, so it stands apart from the rose log "+" buttons (owner kept those as they are).
- **Verification:** `:shared:testAndroidHostTest` passes; installed and checked on the emulator signed in (Home, Profile, edit form). Not checked on the phone (none attached), not checked in Arabic.

## Home: mic in the greeting row, coach thought under the scores (2026-12-12)

- **Mic:** the full-width "Say it, I'll add it" card on Home is gone. A round gradient mic (`VoiceMicButton` in `presentation/voice/VoiceNoteSheet.kt`, 42dp inside a 48dp touch area, read out as "Say it, I'll add it") now sits at the end of the greeting row. It still shows only where voice notes work (`voiceVm.supported`), carries `GuideTarget.Voice` (first-visit tip and Help "Show me"), and is on screen while Home loads or is empty, like the card was. The greeting is now one line with an ellipsis so a long first name cannot push the mic off.
- **Coach thought:** moved from the bottom of Home to just under the score card (Ready state only).
- **Account sheet:** the Profile row uses the person icon (`NixIcon.User`) instead of the leaf.
- **Bigger mic, fewer gradients:** the mic is a 54dp disc (56dp touch area) with the soft lift. The header "+" (`GlowIconButton`) is a flat rose tint and the avatar a navy disc in a thin gradient ring, so the mic is the one solid gradient at the top of Home (DESIGN.md updated).
- **Greeting in four parts:** `domain/time/DayPart` (night 00-04, morning 05-11, afternoon 12-17, evening 18-23, tested in `DayPartTest`). New `greetingNight`: "Up late" / "سهرة طيبة".
- **Verification:** `:androidApp:assembleDebug` and `:shared:testAndroidHostTest` pass. Not checked on a device: no phone was attached.

## Relapse calendar on the quit-habit detail screen (2026-12-12)

- **Owner request:** the relapse history was a list of bare dates. It is now a month calendar like the good habits':
  days with a slip are marked in a new `NixColors.slip` token (plum in dark, rose in light; never alarm red, never the
  action colour), clear days stay quiet, days before tracking began and days to come are inactive, today has the usual
  border. "N slips this month" under the month; arrows go from the tracking-start month to now. Tapping a marked day
  opens a sheet with the date and the time of every slip that day, earliest first.
- **Code:** `domain/relapse/RelapseDays` (group by local day + minute of day, `RelapseDaysTest`),
  `presentation/components/MonthGrid` (new shared month header + grid), `presentation/screen/RelapseCalendarSection`,
  4 new strings with Arabic. No database change (relapse timestamps were already stored).
- **Verified:** `:shared:testAndroidHostTest` (incl. `RelapseDaysTest`, `ArabicCoverageTest`) and
  `:androidApp:assembleDebug` pass on Windows; installed on the Pixel_10_Pro emulator, calendar and day sheet seen in
  English, dark theme.
- **Not verified:** Arabic/RTL and light theme not looked at on screen; not on the owner's phone; iOS not built.
- **Also (owner request):** the "Add to Home screen" button at the bottom of the quit and good habit detail screens is
  gone; the card's long-press / ⋯ sheet already has it. The event edit screen keeps its button.
- **Follow-up:** `MonthCalendar` (good habits, `HabitComponents.kt`) still draws its own header and grid; it can switch
  to `MonthGrid` once the parallel Home/Profile session is done with that file.

## Voice notes understand reminder requests (2026-12-12)

- **Problem (owner's phone):** "I want to take a kidney medicine 5 times a day and be reminded every 3 hours during the
  day" made the habit with 5 a day, but the reminders stayed at the defaults. The Worker's action list had no reminder
  fields, so the AI was never asked, and voice/chat events were always saved with no reminders.
- **Fix:** Worker prompt and `cleanActions` (`workers/notion/src/ai`) get an optional `remind` part on good habits
  (`everyHours`, `from`, `until`, `at`, `timesADay`) and `remindBefore` (minutes) on events, with English and Arabic
  examples. App: `AiActionDto` reads them, `domain/reminder/SpokenReminderMapper` turns them into the closest
  `HabitReminderSettings` (interval 1-12 h, window of at least 2 h; "during the day" = 09:00-21:00),
  `ApplyCoachActionsUseCase` saves them (event reminders already past are dropped), and the review card shows a bell
  line. Nothing said about reminders = today's defaults. No database change.
- **Verified:** `npm test` in `workers/notion` (20 tests) and `tsc --noEmit`; `:shared:testAndroidHostTest` (new
  `SpokenReminderMapperTest`, plus `AiCoachClientTest`, `ApplyCoachActionsUseCaseTest`, `ArabicCoverageTest`) and
  `:androidApp:assembleDebug` pass on Windows.
- **Not verified:** not tried with a real voice note (needs the Worker deployed; owner's OK first:
  `cd workers/notion; npx wrangler deploy`), not installed on the phone (none attached), the bell line not seen on screen,
  iOS not built.

## Repeating reminders for every good habit (2026-12-10)

Owner rules (2026-12-10):
- Reminders are on by default for every new and existing habit (an explicit "off" stays off).
- Every habit but prayer has "Every N hours" (1-12, default 5 h; water keeps 2 h) and From/Until (default 09:00-21:00).
- Daily and weekly (on due days) habits: first reminder at the window's start, then N hours after the **last log**
  (eye drops 4 a day every 4 h), until done for the day; tomorrow starts again at the window's start. At most 12 a day.
- Any two notifications closer than 2 minutes come 2 minutes apart (`domain/notification/NotificationStagger`).
- The reminders sheet text was cut to one short line per habit type.
- 2026-12-11: when a daily habit's window fits fewer reminders than its daily goal, the sheet's hint line says so in
  orange ("Only 1 reminder fits between 12:00 PM and 2:00 PM.") and the Until time turns orange
  (`HabitReminderRules.tooFewFit`; no new element). Found on the owner's phone: eye drops 4 a day every 4 h had
  12:00 PM to 2:00 PM picked instead of 2:00 AM, so only one reminder could come.

Database: Room **v12**, `MIGRATION_11_12` adds the nullable `good_habits.reminder_interval` (owner-approved; synced as
`reminderInterval`). The old `reminder_time` column is no longer read. `tools/room_migration_check.py`: ALL OK.

Verified: `:shared:testAndroidHostTest` (1010 tests) and `:androidApp:assembleDebug` pass on Windows.
On the phone (2026-12-11): the owner ran the release build since 2026-12-10 and every habit's reminders came as
picked. The window hint build passes `:shared:testAndroidHostTest` and `:androidApp:assembleRelease` and is installed
on the phone; the hint itself was not looked at on screen yet.
**Not verified:** iOS (not built here).

## Google sign-in only worked for test users (2026-12-09, fixed in Google Cloud)

- **Symptom:** a friend with the release APK tapped "Continue with Google" and nothing happened, even after the fingerprint fix below.
- **Cause:** the Google sign-in screen (Google Cloud > Google Auth Platform) was still in **Testing**, so only the two listed test users could sign in.
- **Fix (owner-approved, done in the console):** Branding now has the home page `https://nixura.web.app`, privacy `https://nixura.web.app/privacy`, terms `https://nixura.web.app/terms` and the authorized domain `nixura.web.app`; the publishing status is now **In production**. No app change or rebuild.
- **Still open:** the console says the app "requires verification" because Data Access lists two sensitive scopes, `calendar.readonly` and `tasks.readonly` (Google Calendar and Tasks import on the Integrations screen). Plain sign-in only uses name and email, so it does not need verification. Until verification, people who connect Google Calendar see Google's "unverified app" warning and the Calendar link is capped at 100 users. Verification needs a written justification and a YouTube demo video; do it before the public Play release.
- **Not verified:** the friend's sign-in after the change.

## Google sign-in "nothing happens" (2026-12-08, fixed in Firebase)

- **Symptom (owner, 1.2 release APK):** tap Google, the account chooser shows, then it closes and nothing happens.
- **Cause:** the Firebase Android app `com.adhamelgendy.nixura` had **no SHA certificate fingerprints**. Without them
  Google won't hand an ID token to an app signed with that key. Credential Manager reports it as a cancel, so the
  app stayed quiet (`AndroidSocialSignIn` maps `GetCredentialCancellationException` to `SocialToken.Cancelled`).
- **Fix (console only, no code change):** added 4 fingerprints in Firebase → Project settings → Android app:
  upload key SHA-1 `CF:E3:…:C2:19` and SHA-256 `D7:BF:…:C1:8A`, debug key SHA-1 `9B:AA:…:C3:F3` and SHA-256
  `54:7B:…:05:58`. Google is enabled under Authentication → Sign-in method. The app passes only the web client id
  (`default_web_client_id`), which was already right, so no rebuild is needed.
- **Not verified yet:** sign-in on the phone after the change (the phone was disconnected).
- **Before Play release:** add the Play **app signing key** fingerprints too (PLAY_RELEASE.md A5). Play re-signs
  the app with that key, so installs from Play fail the same way without it.

## Weekly reminders: every day until done (2026-12-08)

Owner rules (2026-12-08), changing PR #50's spread-from-Saturday plan in `WeeklySchedule`:
- Every day is due until the habit is done; rest days count from the day it was done (the days still needed are
  spread over the days after it). Doing it on a due day never moves the plan.
- A missed due day: every day is due again until it is done, then rest days are spread from that day.
- A week that can no longer be finished: still reminded every day, with the new `KEEP_GOING` pool (encouraging, no
  numbers), and it counts in "Today: x of y done". (Before: silent.)
- Picked days: reminders on the picked days, plus one heads-up the day after a picked day goes undone (new
  `PICKED_DAY_HEADS_UP` pool, gentle, "keep your week on plan"), also on a day that was not picked.
- New pools have 12 templates each in English and Arabic.

**Verified:** `:shared:testAndroidHostTest` 1004 tests, 0 failures; `:androidApp:assembleDebug` OK.
**Unverified:** real-device notifications (no phone connected), iOS (Windows).

## Version 1.1 (2026-12-06)

- Android `versionCode` 1 → 2 and `versionName` "1.0" → "1.1"; iOS `CURRENT_PROJECT_VERSION` 1 → 2 and
  `MARKETING_VERSION` 1.0 → 1.1 (`iosApp/Configuration/Config.xcconfig`). Why: the owner shares a release APK with
  friends, and the next one must install over their 1.0 copy (same upload key, higher version) without losing data.
- Release APK 1.1 built from this master (all of #38–#47). Not yet checked on the owner's phone (owner away);
  iOS not built (Windows).
- Upload key and debug key fingerprints were added to Firebase on 2026-12-08 (see "Google sign-in" above).

## Faster start and lighter memory (2026-12-06, merged)

**Measured on emulators only; the owner's phone still needs a final check** (the owner was away). Emulator times are
not phone times: each pair below is before vs after on the same emulator, same script, medians.

| | Before | After | Where |
|---|---|---|---|
| Release, first frame (`am start -W -S` TotalTime) | 578 ms | 559 ms | clean emulator, guest, no habits, 8 runs each |
| Release, Home with its data ("Fully drawn") | 1,437 ms | 1,451 ms | same |
| Release, memory (TOTAL PSS ~10 s after start) | 52.1 MB | 51.8 MB | same |
| Debug, first frame | 2,401 ms | 1,194 ms | signed-in emulator with the owner's data, 6 runs each |
| Debug, time to Home with its data | 6,234 ms | 4,982 ms | same |
| Debug, memory 40 s after start | 82.9 MB | 84.1 MB | same, 3 runs each (ranges overlap: no real change) |

- Release on the clean emulator is **the same speed** (differences are inside the run-to-run noise): it has no habits,
  so the work moved off the main thread has little to do there. The debug numbers with real data show the gain.
- Memory at ~10 s in debug read 76.9 vs 85.7 MB, but the 40 s readings show that was garbage-collection timing.
- Not measured: the reward-art memory saving (needs a reward pop-up; each picture was ~4 MB at full size).

**Found (simpleperf on the phone, earlier):** fuzzy habit-name matching for the notification planner took about a
third of the main thread's start; Home's quit list waited on the main thread for the catalog index; the Facebook SDK
start was ~80% of `MainActivity.onCreate`; widgets and "Today" were redone on every start; Compose's resource loader
kept every decoded reward picture full size for the app's life.

**Done:**
- `HabitMatcher.outcome` keeps results by text (copy-on-write map, max 256); test `HabitMatcherCacheTest`.
- `NotificationSyncService` runs on `Dispatchers.Default`; `HabitsViewModel` builds its cards there.
- `FirstContentSignal`: the notification sync, Facebook SDK start, widget resync and "Today" refresh wait for the first
  real screen; `MainActivity` then calls `reportFullyDrawn()`.
- Reward art decoded only as large as drawn (`RewardArtBitmaps`, `inSampleSize` on Android, scaled copy on iOS), last
  24 kept; test `RewardArtBitmapsTest`. Should look identical: **not checked on a device.**
- **Baseline profile tried and dropped.** Wildcard rules for all the app's code: first frame ~20-55 ms sooner, Home no
  sooner, +6.5 MB memory; trimmed to the start path: same speed, +4.2 MB. Left out (owner rule: no memory for no
  speed). Details in `docs/PLAY_RELEASE.md` A3.
- Verified: `:shared:testAndroidHostTest` 900 tests, 0 failures; `:androidApp:assembleDebug`,
  `:androidApp:assembleRelease`. **iOS not compiled** (needs macOS): `RewardArtBitmaps.ios.kt` is unverified; on a
  Mac run `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:iosSimulatorArm64Test`.

**Next (owner):** on the phone, install the release APK and check the start feels faster with real data and that
the reward pop-up and rewards screen look the same. The phone still has `/data/local/tmp/simpleperf` and
`tracepoint_events` from profiling (delete with `adb shell rm -rf /data/local/tmp/simpleperf
/data/local/tmp/tracepoint_events`) and a mid-work debug build. Possible later win: Home recomposes every second
because the 1 s clock is read at the top of `HomeScreen`.

## First-run guide: rewards teaser and master merge (2026-12-05)

- Merged `master` (streak rewards #43 and #44, widget layout #35, night sky #42, Today rings #41, Settings cleanup #39, Google sign-in fix #38)
  into the guide branch; conflicts in AppShell, Settings, strings, navigation and docs kept both sides.
- **Rewards teaser** (owner: explain, show at most one or two, keep the rest a surprise): a 4th intro page
  "Every day clear earns something" and an 11th help topic "Rewards" (opens the rewards screen), both with
  `RewardsTeaser`: the first Night Journey coin, the first Dawn Badge and one locked reward drawn as the rewards screen's dark "?" mystery tile (`MysteryReward`, #44; never the badge art). English and Arabic.
- **Home:** while a new reward pops up on the progress card's corner, the "Your scores" tip waits (`TipHost(busy)`),
  so the spotlight never cuts through the pop-up; the voice tip can still show.
- **Verified:** `:shared:testAndroidHostTest` 896 tests, 0 failures (after the second master merge); `:androidApp:assembleDebug`. Installed on the
  owner's phone (debug, compiled after install): the merged app with the night sky and the reward pop-up runs; the
  Rewards help topic and the new intro page look right. **Unverified:** the scores tip waiting for the pop-up (the
  phone had already seen that tip), Arabic on a device, iOS.

## First-run guide (2026-12-03, option A of `docs/ONBOARDING_GUIDE_PLAN.md`)

The 8-stop spotlight tour is replaced by a guide that teaches by doing:

- **Intro** (`presentation/guide/IntroFlow.kt`): 5 swipeable pages (quit, build, coach, rewards since 2026-12-05, choose a first step) with Skip.
  The first step is Quit / Build / Event / **Just say it** (opens the voice sheet so the AI adds what the user says;
  guests are offered sign-in) / Look around. The name field shows only when no name is saved.
- **Getting started card** on Home (`GettingStartedCard.kt`): up to 7 real actions with ticks; ticks come from the
  user's data or from doing the thing, are saved, and the card leaves when all are done or hidden.
- **First-visit tips** (`ScreenTips.kt`): one spotlight per screen element, at most 2 per screen, shown once, only
  when the element is on screen and the voice sheet is closed. Form tips (`FirstTimeTip.kt`) on the three add forms.
- **"How NixUra works"** (`presentation/support/HelpScreens.kt`): searchable help (Arabic letter folding), 10 topics
  with "Show me", quick answers, replay intro / show tips again / show checklist. Reached from the account sheet
  (profile picture), Settings > About and the launcher shortcut.
- **Owner changes after the first phone check (2026-12-03):** the quit intro page tells the dark-night-to-light
  story instead of listing days; the coach page shows a sample quit card with its Craving? button ringed; the "?" in
  the top bar is gone (Help stays in the account sheet); a tip closes only from its own button (stray taps and
  scrolls are ignored).
- Stored in the `preferences` table (`guide.tips_seen`, `guide.steps_done`, `guide.checklist_hidden`): no Room
  migration. Full English and Arabic text.

**Verified:** `:androidApp:assembleDebug` and `:shared:testAndroidHostTest` pass (867 tests, 0 failures; new
`GuideRulesTest`, `ScreenTipsTest`, `ArabicCoverageTest` sample). **Checked on the Oppo (debug build, 2026-12-03):** the Home
score and "Just say it" tips land on the right elements, the Getting started card shows 3 of 7 ticked from existing
data, and "How NixUra works" opens. **Unverified:** the intro pages (the phone had already
finished the old guide; replay them from Help > Replay the intro), tips on the other screens, the voice step from the
intro, Arabic layout on a device; iOS not compiled (needs macOS: `:shared:compileKotlinIosSimulatorArm64`).
## Each reward says which habit it was for (2026-12-06)
- **Owner:** after tapping a new badge on Home, "I don't know this badge, I want it for which habit". Every earned reward now shows its habit: the corner pop-up has the habit's mark (a small disc in the habit's own colour with its icon) on the coin's lower start edge; the reveal and the reward sheet show an "Earned for: Drink water" pill under the coin; the rewards screen's chips and habit cards show the mark next to the name. Good habits use their stored theme (`HabitThemes.visualFor`: water blue, prayer gold, the theme icon); quit habits use the colour picked for their card, or the brand colours, with the icon their card shows (the recognised topic, or the shield). `HabitJourney` now carries `theme`, `colorArgb` and `topic` (`EarnedFor.kt`, `HabitMarkTest`). Screen readers hear the habit too ("New reward for Drink water: Sunrise", "Sunrise, 365 days, earned for Drink water"). English and Arabic. Every reward belongs to one habit, so there is no habit-less case. Rewards never appear outside the app today, so no `OutsideAppPrivacy` change; the future "new coin" notification must use it.
- **Verified:** `:shared:testAndroidHostTest` 905 tests, 0 failures; `:androidApp:assembleDebug` and `:androidApp:assembleRelease`. On a clean guest emulator (not the owner's signed-in one): a quit habit "Sodas" in blue, stopped a week ago, showed the pop-up with a count of 3 and a blue soda-cup mark; the reveal showed "Earned for: Sodas"; the rewards screen showed the mark on the chip and the card; TalkBack labels read "Hilal, 1 day, earned for Sodas"; in Arabic the sheet read "لعادة: Sodas", right to left. Not checked on the owner's phone; a good-habit badge was not tried on a device; iOS unverified.

## Rewards still to come are a mystery (2026-12-05)
- **Owner:** locked rewards must not be visible ("a question mark, or a dark thing", to make the user curious). Every coin or badge not earned yet is now a `MysteryReward` tile: a dark Night Into Dawn disc with "?" (؟ in Arabic), no art, colour or name; only the aim shows ("Reach 30 days"). The next one to unlock glows and catches the light now and then (still with reduced motion). "Next: Badr in 7 days" became "Next reward in 7 days". Screen readers hear "Locked reward, reach 30 days". The earned moment is now a reveal: the "?" tile drops in and turns into the reward when it turns edge-on. `MysteryReward` is public so the guide's rewards teaser can use the same look.
- **Verified:** `:shared:testAndroidHostTest` 882 tests, 0 failures; `:androidApp:assembleDebug`; installed on the owner's Oppo (compiled with `-m speed`). The owner's phone had 6 unseen rewards waiting in the corner pop-up; they were left for the owner to open, so the mystery tiles and the reveal were **not looked at on a device** yet. iOS unverified.

## Streak rewards: Dawn Badges and the corner pop-up (2026-12-05)
Built from `docs/STREAK_REWARDS_DESIGN.md` (section 10 has the owner's redesign). Every span is counted in days (180 days, 365 days; owner choice), weeks for weekly habits; Further Than Ever uses the flag-and-trail coin from `docs/design/constellation-art-and-record-token.html`. Pictures are 1024 px, so they stay sharp at the 168 dp earned moment.
- **Done:** reward rules in `domain/reward` (coins, comeback tokens, Further Than Ever); **Night Journey** coins for quit habits and **Dawn Badges** (Sun seal) for good habits, shipped as pictures exported unchanged from the approved sample `docs/design/dawn-coins-v2.html` (`composeResources/drawable/reward_*.webp`, 31 files, about 1 MB; the Night Journey label is drawn as text so it follows the language); the corner pop-up on Home's progress card (newest unseen reward, the one before peeking, a count; breathes and shines, still with reduced motion) that opens the rewards screen; the rewards screen (habits overview, each habit's nine coins or badges with the ones to come faded, comebacks and records, detail sheet with Play again); the full-screen earned moment, now played on the rewards screen; a Rewards row on Profile. English and Arabic text.
- **Removed (owner, 2026-12-05):** constellations and their paintings, the Sand Bottle, the flip card.
- **Verified:** `:shared:testAndroidHostTest` 872 tests, 0 failures; `:androidApp:assembleDebug`; on the Pixel 9 emulator (English and Arabic data): no pop-up on first launch, the corner pop-up with a count and the earlier reward peeking, the earned moments played in order from the rewards screen and the pop-up gone after Keep it, the overview, a habit's nine coins with the ones to come faded, comebacks and records, the Profile row.
- **Unverified:** the owner's phone was not connected for this round; Arabic on a device; iOS.
- **Not built yet:** sounds (free licensed sounds to be chosen with the owner), the "new coin" notification (must use `OutsideAppPrivacy`), the share card (owner postponed it).

## Streak rewards: design only (2026-12-03)

Research and four reward directions (Dawn Tokens, Your Sky, Dawn Box, Milestone Moments) plus a recommended blend are in `docs/STREAK_REWARDS_DESIGN.md`, with an interactive prototype in `docs/design/streak-rewards-prototype.html`. **No app code yet:** waiting for the owner to choose a direction and answer the questions at the end of the doc.

## Google sign-in button missing in release builds (2026-12-03, fixed)

- **Bug:** after the R8 release work (#36) the sign-in screen showed only Facebook. The phone had the release APK.
- **Cause:** release resource shrinking (`isShrinkResources = true`) removed the string `default_web_client_id`,
  because `AndroidFirebaseConfig` reads it by name (`getIdentifier`) and the shrinker cannot see that. With an empty
  web client id, `AndroidSocialSignIn.isAvailable(Google)` is false, so the button is hidden. Checked with
  `aapt2 dump resources` on the installed APK: `google_api_key` and `project_id` were there, `default_web_client_id`
  was not. Debug builds do not shrink, so they never had the bug. No Firebase or Google Cloud change was needed.
- **Fix:** `androidApp/src/main/res/raw/keep.xml` keeps every string `AndroidFirebaseConfig` reads by name.
  No unit test: the bug is in the build's resource shrinking, not in testable logic; the check is the resource dump of
  the release APK below.
- **Verification:** `:shared:testAndroidHostTest`, `:androidApp:assembleDebug` and `:androidApp:assembleRelease`
  pass; `aapt2 dump resources` shows `default_web_client_id` in both the debug and the release APK. Debug build
  installed on the owner's phone (data kept: the old release APK was signed with the same debug key). The owner
  confirmed on the phone (2026-12-03) that the Google button shows and sign-in works.
- iOS: not affected (no resource shrinking); Google and Facebook sign-in are not built on iOS yet
  (`isAvailable` returns false in `PlatformModule.ios.kt`), unchanged.

## Night sky background (2026-12-04)

Owner-approved design (mock `docs/design/night-sky-background-mock.html` on `claude/streak-rewards-design-c06aaa`):
the dark theme's solid navy background is replaced by a layered night sky. Code: `presentation/components/sky`
(`NightSkyHost`, `FrostedBackdrop`, `SkyCopy`, pure math in `SkyMath.kt`), `navigation/RouteSky.kt`, platform ports
`rememberDeviceTilt2D` (`DeviceTilt.*`) and `rememberPowerSaveMode` (`PowerSave.*`).

- **Owner decisions (2026-12-04):** Balanced on Home and the tab pages, Quiet on text-heavy screens (Coach, Settings,
  forms, details) and while a sheet is open, with the mock's numbers. Meteors every 9 to 20 s at random, at a random
  place fully on screen, **on Quiet screens too** (owner answer in this session), never under reduced motion or
  battery saver. Frosted plain cards, good-habit and event cards, the nav bar and the Coach input; quit cards stay
  opaque. Depth from scroll (0.04 / 0.11 / 0.22) and tilt; still under reduced motion. Settings > Appearance >
  "Night sky background", on by default, per device (`settings.night_sky` in `preferences`; no Room change).
- **Choices made here (owner may change):** the four tab pages (Home, Quit, Build, Events) are Balanced, every other
  route Quiet. The light theme has no sky. The sign-in screens keep their own solid background. Coach chat bubbles
  and quick-action tiles stay solid (not in the frosted list). Battery saver also stops twinkles and tilt, not only
  meteors. The middle and near star layers are recorded drawing layers moved by `graphicsLayer`, not bitmaps: a
  full-resolution star bitmap would cost ~10 MB per layer; only the soft far layer is a cached bitmap (~3 MB per
  strength at 1.25 px per dp).
- **Bug found and fixed while checking on the phone:** fading layers with `graphicsLayer { alpha }` made Android keep
  offscreen buffers (the middle layer is two screens tall), +47 MB graphics memory. With
  `CompositingStrategy.ModulateAlpha` the sky's graphics memory is within noise of the sky switched off (129 MB on,
  140 MB off in the same session).
- **Frosted glass made visible (owner feedback 2026-12-04, "I don't feel anything is frosted"):** the glass first
  blurred only the far layer at 14dp, so the visible stars vanished at the card edge and the cards read as solid.
  Now the glass shows the whole sky (stars as soft 9dp blooms, near stars at a still light so the glass does not
  repaint 20 times a second, dawn glow and hills), blurred 6dp, tint 50% (was 58%), painted cards at 62% (was 74%),
  plus a faint white sheen along the top. Checked by screenshot on the phone (Home and Settings).
- **Lighter, premium glass (owner feedback 2026-12-04: "heavier and a bit laggy", nav bar should show what goes
  behind it, no glass on the prayer card, the boxes in the details screen had "a glow on top", should feel like
  Apple designed it):**
  - Cause of the lag: every frosted card redrew the whole sky (about 100 gradient stars) and ran its own blur on every
    scroll frame and on every small tilt of the phone in the hand. Now the sky as frosted glass sees it is drawn
    once into four small soft pictures (`drawFrostFar` per strength, `drawFrostStars` for the Quiet stars and the
    Balanced extras; 0.75 px per dp, ~1 MB each), built with the far bitmaps off the main thread; a card only copies
    its piece (one image draw), follows scroll but not tilt (a few dp, hidden by the frost), and needs no
    RenderEffect, so it also looks frosted on Android below 12. Twinkles step 12 times a second (was 20).
  - Nav bar: the pager is marked `frostSource` (its drawing recorded once into a `GraphicsLayer`) and the bar replays
    it under an 18dp live blur over the frosted sky, so cards scrolling under the bar show through it, blurred.
    Android 12+ and iOS (`backdropBlurSupported`); older Android shows the frosted sky only.
  - Glass look: the top sheen is gone (it covered almost half of a small tile); the edge is now `frostRim`, a 0.8dp
    hairline, white 24% at the top fading to 4%, like light catching the edge of a pane.
  - The prayer card is no longer frosted (opaque, with its lift, as before the sky).
  - Checked on the phone: Build tab (the water card shows blurred under the bar), Home (the prayer card's gold glow
    under the bar), the good-habit details tiles (no glow). Scroll test on the debug build: 19 to 21% janky frames
    (was 35%), graphics memory ~47 to 56 MB. Found while measuring: the tab pages draw about 60 frames a second at
    rest with the sky on or off, from the water wave and prayer art loops (by design, not new).
- **"Glass nav bar" setting (owner request 2026-12-04, answers: glass always, on by default):** Settings >
  Appearance, under "Night sky background". On: the nav bar is frosted glass blurring the page under it with the
  night sky on or off (dark theme; Android 12+ and iOS, older Android keeps the solid bar without the sky). Off: the
  bar was glass only over the night sky (changed the same day: off is now always solid, see below). `AppSettings.glassNavBar`, key `settings.glass_nav_bar` in
  `preferences` (per device, not synced; no Room change), `LocalGlassNavBar` from `NightSkyHost`; strings in English
  and Arabic. Checked on the phone: sky off + switch on gives the glass bar over the Quit cards; both off gives the
  solid bar; both switched back on afterwards. Light theme: not checked (the bar stays solid there by design).
- **One-colour sky, and the switch alone decides the glass (owner, 2026-12-04, after seeing a preview on the phone):**
  the sky is one flat Night Navy with only the stars and the faint milky band: the plum and rose nebula, the
  top-to-bottom gradient, the dawn glow and hills at the bottom and the pink halos around stars are removed
  (`SkyParams` keeps only star counts and the milky band's light; `MidStar` lost its glow, its random draw is kept
  so every star stays in place). The nav bar is glass only while "Glass nav bar" is on, now also over the night
  sky: off, it is solid with its shadow. Checked on the phone: sky on + switch off gives the solid bar, switch on
  again gives the glass bar over the Build cards; 868 tests pass, `assembleDebug` passes.
- **Verification:** `:shared:testAndroidHostTest` (868 tests, 0 failures; `NightSkyMathTest` adds 10) and
  `:androidApp:assembleDebug` passed on Windows. **Installed on the owner's phone** (`installDebug`, then
  `cmd package compile -m speed`) and checked by screenshot: Home (Balanced, nebula and stars through frosted cards
  and nav bar, quit cards opaque), Coach (Quiet, frosted input, text reads), Settings (Quiet, frosted groups, the new
  switch; off gives plain navy and keeps the scroll place, on brings the sky back), the account sheet stays solid.
  Jank in a Home scroll test was not worse than with the sky off (35% vs 52% on this loaded debug build).
  **Not checked on a device:** a meteor passing (random, 1.1 s), tilt depth, the slide copy mid-transition, the nav
  bar on Android below 12 (should show the frosted sky only), Arabic/RTL screens. **iOS unverified** (not built; needs a Mac):
  run `:shared:compileKotlinIosSimulatorArm64`, `:shared:iosSimulatorArm64Test` and the Xcode app; check Core Motion
  tilt direction and Low Power Mode.

## "Today" notification: rings (2026-12-03)

The owner found the ongoing "Today" notification messy ("a pile of text upon each other") and chose option C of
`docs/TODAY_NOTIFICATION_REDESIGN.md` (mockups in `docs/mockups/today-notification.html`).

- **Built:** a progress ring per good habit in its card colour inside `DecoratedCustomViewStyle` (`TodayRemoteViews`,
  `res/layout/notification_today_*`). Collapsed: title, "Next 8:40 PM" on the end side, small rings with the habit's
  glyph. Expanded: up to two rows of four rings (count inside, name under; a ninth habit and beyond = one "+N" ring),
  then next reminder, event and streak lines with small icons. Unfinished habits first, names with a capital first
  letter. Removed: the ticking header countdown and the Android 17 `MetricStyle` path (`TodayMetricStyle.kt`,
  `TodayMetric`, `TodayClock`), so every version has one look. New strings `todayRingMore`, `todayNextShort` (+ Arabic).
- **Bug found and fixed while testing:** the first install showed no notification at all: the shade refused it
  ("Error inflating class android.view.View") because the divider was a plain `View`, which `RemoteViews` does not
  allow. It is a `FrameLayout` now.
- **Verified:** `:shared:testAndroidHostTest` 861 tests, 0 failures (3 new in `TodaySummaryTest`: ring order and
  names, "+N" after 8, no event or quit-habit name anywhere); `:androidApp:assembleDebug`; installed on the owner's
  Oppo (ColorOS, Android 15, dark shade): collapsed and expanded both draw correctly, buttons kept.
- **Unverified:** light shade, Arabic (right to left) and 5-8 habits on a real phone; other skins (One UI, MIUI).
  ColorOS still shows "Just now" in the header (its own choice; `setShowWhen(false)` is set). Glyph bitmaps keep the
  old shade's colour after a dark/light switch until the next refresh.
- **iOS:** no change (iOS has no ongoing notification; `NoOpTodayPresenter`).
- **Follow-up (2026-12-04, owner):** other-habit rings are Done Green like the app (`#4CC38A` / `#2F9E6B`); an
  unrecognised habit shows its first letter in the collapsed ring (`TodayRing.initial`, `null` for an emoji); the
  NixUra mark in every notification that shows it is the app icon's violet (`#A66BEA` dark, `#7E36C9` light,
  `NixNotificationStyle.accentRes`). Verified: 862 tests, 0 failures; `assembleDebug`; on the Oppo (dark shade) with
  7 habits: green rings, "D" initial, violet mark, two rows of rings (4 + 3) when expanded.
- **Per-habit choice (2026-12-04, owner):** the good-habit sheet row was "Today on the lock screen: On/Off" and
  switched the whole notification. It is now "Show in Today notification: On/Off" (Arabic «إظهارها في إشعار
  «اليوم»») and leaves only that habit out: no ring, line, "next" or button for it. Stored on this phone
  (`ReminderDeviceRepository.setShownInToday`, preferences keys `device.today.excluded.<id>`, never synced, no Room
  change). Showing a habit while Today is off turns Today on. Settings keeps the switch for the whole notification.
  Verified: 865 tests, 0 failures; `assembleDebug`; on the Oppo: Workout off → "0 of 6 done" without its ring, back
  on → "0 of 7 done".

## Settings: AI coach switch removed, usage stats moved (2026-12-03)

Owner decisions (2026-12-03):

- **AI coach:** signed-in users always get the real AI coach; there is no on/off switch. The consent is part of the
  terms accepted at sign-up and sign-in: `AuthTermsNote` (`presentation/auth/AuthScreens.kt`) shows the agree line,
  the Terms / Privacy links and `authAiNote` (what is sent to the AI) on both screens (Google or Facebook sign-in
  can make an account from the sign-in screen). `AiMode` is now only Guest / On, read from the session;
  `AppSettings.aiCoachConsent`, `SetAiConsentUseCase`, the consent sheet (`AiConsentContent`), `VoiceStage.NeedsConsent`
  and their strings are gone. The old `settings.ai_coach` row is deleted on the next settings save. Users who had
  turned the AI off now get it (owner accepted; the terms and privacy policy say so). Guests keep the offline coach
  and see a "Get the AI coach" card on the coach welcome that opens sign-in.
- **Usage stats:** the "Share anonymous usage stats" card left the Settings list. One quiet line with a switch sits
  under Settings > Account > Legal > Privacy Policy (`UsageStatsOptOut` in `AccountScreens.kt`), because Play and EU
  rules expect a way to turn analytics off. Still on by default.
- **Legal text:** `docs/legal/TERMS_OF_USE.md` has a new item 4 "The AI coach" (later items renumbered),
  `PRIVACY_POLICY.md` and `PLAY_DATA_SAFETY.md` give the new paths; both dated 3 December 2026. `LegalContent.kt` and
  `hosting/public/*.html` regenerated. **Deployed 2026-12-04** with the owner's OK (`firebase deploy --only hosting
  --project nixura`, after PR #39 merged); nixura.web.app/terms and /privacy now show the 3 December 2026 text.
- **Verification:** `:shared:testAndroidHostTest` (858 tests, 0 failures) and `:androidApp:assembleDebug` passed on
  Windows. **Checked on the owner's phone (2026-12-04, debug build via `installDebug`):** Settings no longer shows the
  AI coach or usage-stats switches, the quiet usage-stats switch sits under Settings > Account > Privacy Policy, and
  the AI note shows on the sign-up and sign-in screens (owner-confirmed). iOS not compiled (needs a Mac;
  the change is in `commonMain` only).

## Release readiness for Google Play (2026-12-01)

Everything for the first Play release is ready; only the Play Console account (and the steps that need it, such as
adding the Play signing key's fingerprints to Firebase) is left. The full list and order: `docs/PLAY_RELEASE.md`,
"Where things stand".

- **Done by the owner (2026-12-01):** upload key created with `tools\setup_upload_key.ps1`; `bundleRelease` is signed
  with it (checked with `keytool -printcert`, owner "CN=Adham Elgendy, O=NixUra, C=EG"). Legal pages deployed; checked
  live (HTTP 200): https://nixura.web.app/privacy, /terms, /delete-account.

- **Bug fixed:** the in-app Privacy Policy and Terms showed the owner note "Have this policy reviewed by a lawyer
  before release" to users. The notes are now `<!-- -->` comments in `docs/legal/*.md` (skipped by both generators).
  A lawyer review is still the owner's call; it does not block Play.
- **Legal web pages:** `tools/gen_legal_pages.py` builds `hosting/public/privacy.html`, `terms.html`,
  `delete-account.html` from `docs/legal/*.md` (served as `/privacy`, `/terms`, `/delete-account`); the home page
  links them. Checked in a local browser and live after the owner's deploy.
- **Store listing:** `docs/store/LISTING.md` (English + Arabic, Play limits checked by `tools/check_listing.py`),
  `docs/store/feature-graphic.png` (1024×500) and 1080×1920 screenshots (`docs/store/screenshots/en` 8,
  `ar` 6) made by `tools/make_store_graphics.py` from `docs/screenshots`.
- **Upload key:** `tools/setup_upload_key.ps1` creates `%USERPROFILE%\nixura-upload.jks` and writes the Gradle
  settings; the owner types the password, it never goes into the repo.
- **Checked on the phone with the R8 release build:** the AI coach answered a real signed-in message (so the AI reply
  is no longer unverified); no errors in the log.
- **Screenshots:** `docs/screenshots` now holds the latest set from the portfolio site (adham-portfolio,
  `public/img/nixura`, 21 screens incl. the new widgets, milestones, slip support, event detail); the store slides are
  built from them. `add-*`, `build-light`, `quit-light` and `sign-in` have no newer copy and are used only by the README.
- **Known gaps (not blockers):** no baseline profile; the widgets slide shows Google's home-screen icons.

## Release build: R8 and upload-key signing (2026-12-01)

- `release` now has R8 (`isMinifyEnabled`, `isShrinkResources`) and signs with the Play upload key from
  `~/.gradle/gradle.properties` (`nixuraUpload*`), else the debug key. `*.jks` / `*.keystore` are git-ignored.
- **Verified:** `:androidApp:bundleRelease` and `:androidApp:assembleRelease` pass (12.5 MB APK, 31.3 MB debug).
  Release APK installed on the owner's phone (Oppo Reno 10 5G): starts, reads the data, signed in, Settings shows
  "Rate NixUra". One R8 rule was needed for review-ktx (`-dontwarn ...NoNullnessRewrite`).

## Store rating card (2026-12-01)

- **What:** Google Play's rating card after a good moment, plus Settings → About → "Rate NixUra". Rules and files in
  `docs/PROJECT_CONTEXT.md`, "Store rating card". New dependency `com.google.android.play:review-ktx` 2.0.2.
- **Verified:** `:shared:testAndroidHostTest` passes (9 new tests in `ReviewPromptTest`) and `:androidApp:assembleDebug`
  passes. **Not checked on a device** (none connected). The Play card itself only shows for an app installed from
  Google Play, so it can only be seen through the internal testing track or internal app sharing; a debug build shows
  nothing (expected). The "Rate NixUra" row will open a "not found" Play page until the app is published.
- **iOS:** `IosAppReview` (StoreKit) is **unverified** (needs a Mac: `:shared:compileKotlinIosSimulatorArm64`). The
  Settings row stays hidden on iOS until `APP_STORE_ID` is set in that file.
- **Release guide:** `docs/PLAY_RELEASE.md` (signing, R8, Firebase SHA-1 for the Play signing key, Play Console forms,
  closed testing with 12 testers for 14 days for new personal accounts).

## Support after a slip (2026-11-28)

- **What:** after "I slipped", a warm support sheet (comfort line that fits the numbers and the picked feeling, the
  user's own numbers, feeling chips, Talk it through / Breathe 1 min / I'm okay), a calmer confirmation, and a private
  "new day" note as the next check-in. Details in `docs/PROJECT_CONTEXT.md`, "Support after a slip".
- **Not repeating:** comfort lines rotate through a no-repeat history on the phone (`comfort.shown`).
- **Chosen differently from the first idea:** the sheet's words come from the built-in pool for everyone (instant,
  offline, no AI message used up); the AI comes in when the user taps *Talk it through*.
- **Verified:** `:shared:testAndroidHostTest` passes (849 tests; new: `SlipComfortTest`, `RecordSlipUseCaseTest`,
  3 planner tests, a coach test, Arabic coverage samples) and `:androidApp:assembleDebug` passes. **Checked on the
  Pixel 9 emulator (Arabic, guest):** the calm confirmation, the sheet with the user's numbers, a feeling chip changing
  the words, the breathing circle, Skip, the calm ending, and *Talk it through* opening the coach on the habit with the
  feeling. Not seen on a device: the next-morning note (time-based; covered by planner tests), English, reduced motion.
- **Coach fix found on the emulator:** the offline coach told the user to "Record relapse" right after the sheet had
  recorded it; `CoachEngine.relapseReply` now leaves that line out when the focused habit's counter is under an hour.
- **Not done:** iOS not built (shared code only; the haptic and sheet are Compose Multiplatform). The detail screen's
  "Record relapse" button keeps its red style (only the dialog changed).

## AI coach gets richer context (2026-11-28)

- **What:** the AI coach now knows, per quit habit, the last milestone reached and the next one (from the catalog,
  recognised habits only), the part of the day most slips happen in, money saved this streak, the catalog's safety note,
  and up to two craving tips (habit in focus, else the first two). Good habits add best streak and the last 7 days.
  App: `domain/coach/ai/AiHabitInsights.kt`, `BuildAiContextUseCase` (now takes `HabitKnowledgeBase` and the focus
  habit), `AiCoachClient` DTOs. Worker: `model.ts` (`quitExtras`), `prompts.ts` (`timeline:`/`tips:`/`safety:` lines and
  one prompt line on how to use them). Details in `docs/AI_COACH_UPGRADE.md`, "Richer context".
- **Owner decision (2026-11-28):** quit habits with "Hide name outside the app" are still sent to the AI in full.
- **Coach voice (same day, owner request):** the system prompt was rewritten: expert in psychology, addiction,
  medicine, sleep and nutrition, warm and professional, no repeated "I'm not a doctor" line; safety rules kept (see
  `docs/AI_COACH_UPGRADE.md`, "Coach voice"). Worker tests and typecheck pass; deployed 2026-11-28 (see below), but
  a real signed-in reply in the new voice is still **unverified**.
- **Qwen and OpenAI providers (same day, owner request):** `AI_CHAIN` is now `gemini,groq,qwen,cloudflare,mistral,openrouter,openai`.
  Qwen goes through Alibaba Model Studio's OpenAI-compatible address (`QWEN_BASE_URL`, Singapore; `qwen-plus`); OpenAI
  (`gpt-6-luna`, paid, last) is sent `max_completion_tokens` and `reasoning_effort: none` instead of `max_tokens` and
  temperature. Both are skipped until their keys are set (`QWEN_API_KEY`, `OPENAI_API_KEY`); neither was called for
  real. Worker tests (19) and typecheck pass.
- **Verified:** `npm test` in `workers/notion` (18 tests, one new) and `npm run typecheck` pass;
  `:shared:testAndroidHostTest` passes (834 tests, 8 new in `AiHabitInsightsTest` and `BuildAiContextUseCaseTest`);
  `:androidApp:assembleDebug` passes. Not installed on a device (none was connected).
- **Deployed (2026-11-28, owner's OK):** merged as PR #31, then `npx wrangler deploy` from `workers/notion`
  (version `e7960441`). Checked live: the coach routes still answer 401 without a sign-in. Active services (keys set):
  Gemini, Groq, OpenRouter, plus Cloudflare Workers AI (no key). Skipped until a key is set: Qwen, OpenAI, Mistral
  (`npx wrangler secret put QWEN_API_KEY` / `OPENAI_API_KEY`; no redeploy needed). Every AI reply now uses the new
  voice; the richer context arrives once a phone runs an app build from PR #31 or later.
- **Free services only (owner decision, 2026-11-28):** no Qwen or OpenAI keys. Alibaba removed the new-user free quota
  from almost every Qwen chat model (`qwen-plus` included), and the OpenAI API is paid (a ChatGPT Go subscription does
  not cover it). The code stays wired in and is skipped without a key.
- **Not done yet:** a real signed-in reply (voice and context) is **unverified**. The build from `master` (PR #31) was
  installed on the owner's phone on 2026-11-28, so the richer context now reaches the AI from there. The iOS build was not run (shared code only, no iOS-specific change).

## Prayer card light froze after "+" then "-" (2026-11-24, fixed)

- **Bug:** on a prayer card, tapping "+" starts a 1.7 s light burst; tapping "-" before it ended cancelled the animation and nothing reset it, so the light stayed frozen mid-sweep (more "-" taps did not clear it). Same flaw in the completion bounce (a card undone mid-bounce could stay slightly enlarged).
- **Fix:** `rememberPrayerArt` (`IslamicArt.kt`) snaps the burst to its end when the count did not grow; `rememberCompletionPulse` (`HabitComponents.kt`) snaps the scale back to 1 when the habit is undone. Both now record the last value before animating, so a cancelled run cannot leave it stale.
- **Verified:** `:shared:testAndroidHostTest` and `:androidApp:assembleDebug` pass. **Not yet checked on the phone** (it was not connected).

## Privacy policy updated for usage stats (2026-11-24)

`docs/legal/PRIVACY_POLICY.md` now lists the anonymous usage stats (on by default, what is and isn't sent, Firebase as
service provider, how to turn them off) and the AI coach row that was only in the generated file; the in-app text
(`LegalContent.kt`) was regenerated with `tools/gen_legal_text.py`, so the location row is now in the app too.
`docs/legal/PLAY_DATA_SAFETY.md` has the usage-stats rows. The Settings hint mentions screens (EN + AR).
**Done 2026-11-24:** all bracketed fields filled (24 November 2026; developer Adham Elgendy, individual developer, Egypt;
governing law Egypt; liability capped at what was paid in 12 months; Analytics retention 2 months). Sections 2-5 now
describe the real setup: Firebase Authentication, Firestore in europe-west1 with no backups (point-in-time recovery off),
Cloudflare Worker (AI relay, Notion link, AI message counts deleted after 3 days), bug reports in `bugReports` (kept;
not erased by account deletion). `ACCOUNT_DELETION.md` and `PLAY_DATA_SAFETY.md` match. **Still for the owner:** a
legal review; keep Firebase Analytics retention at 2 months; "Egypt" was inferred, so correct it if wrong; consider an
EU/UK consent step; publish the policy and deletion page at public URLs.

## Navigation, Settings and screen-reader fixes (2026-11-23)

Branch `claude/nav-settings-improvements-63aa4a`. `:androidApp:assembleDebug` and `:shared:testAndroidHostTest` pass;
checked on the Pixel 9 emulator (Arabic, guest).

- **Swipe reversal fixed** (`AppShell.TabsHost`): swiping toward a tab and quickly swiping back no longer stops and then
  carries on to the first tab. Cause: a touch that stops a fling lets the pager settle for a moment; the pager reported
  that page to the `Navigator`, and the navigator-to-pager effect then animated to it against the user's reverse swipe.
  The page the pager reports itself is no longer sent back as an animation. Emulator: reverse swipes with 0.1/0.2/0.3 s
  gaps land back on the starting tab; single swipes and taps still move tabs. Real-finger feel on the phone: **unverified**.
- **Sign-out row:** one arrow only (the trailing chevron is gone, in the account sheet and on the Account screen; it is an
  action, not a place to go). Not seen on the emulator (guest has no sign-out row).
- **Language order:** English, Arabic, then "System default" last, like "Same as phone" last in Appearance.
- **Usage stats on by default** (owner decision 2026-11-23): `AppSettings.usageStatsEnabled = true`; `NixUraApplication`
  applies the stored choice to Firebase at every start (the manifest still keeps collection off until then). An install
  that already saved "off" keeps it. **To do for the owner:** update `docs/legal/PRIVACY_POLICY.md` and the Play Data
  safety form (analytics collected by default, user can turn it off); consider an EU/UK consent prompt before release.
- **Impeccable audit fixes** (Settings, Good habits, Events): `NixSwitch` is a real switch for TalkBack (role and
  on/off state) with a 48 dp touch area; chips and the theme options announce "selected"; the good-habit + / - buttons
  and the header + buttons have spoken labels (new strings `goodPlusA11y`, `goodMinusA11y`, EN + AR); the "Replay the
  guide" row uses the Info icon (Sparkle stays for the AI coach); Events builds both lists with one card function.
  Checked with a UI dump on the emulator.
- **Screen and action tracking** (owner decision 2026-11-23): `UsageStats.logScreen` / `logAction` (no-op on iOS,
  `NoUsageStats`). `AppRoot` logs a `screen_view` on every screen change with a fixed name (`screenNameOf`, never an
  id or the email; `ScreenNamesTest`). ViewModels log `quit_habit_created`, `relapse_logged`, `good_habit_created`,
  `good_habit_logged`, `good_habit_unlogged`, `event_created`, `coach_message_sent`, `craving_help_used`,
  `voice_note_added` (an optional `usageStats` constructor parameter, wired in `AppModules`). No habit category or
  theme is sent (addictions and prayer are sensitive). Emulator: `screen_view` (home, good_habits, events) and
  `good_habit_logged` seen in the Firebase debug log; the other actions are type-checked, not exercised. Firebase
  console (DebugView, Events, Pages and screens): **unverified**. On the owner's phone, collection is on and Firebase
  logs `screen_view` events. The re-downloaded `google-services.json` is identical to the old one (Analytics is linked
  on Firebase's side), so no file change was needed.
- **Battery and smoothness pass, every animation kept** (owner, 2026-11-23): all looping animations now go through
  `rememberLoop` (`components/AnimationGate.kt`, `LoopMath` + `LoopMathTest`), which freezes in place while
  `LocalAnimationsRunning` is false (app below STARTED via `AnimationsWhileVisible` in `AppRoot`; tab pages not on screen,
  provided per page in `TabsHost`) and steps ambient loops at most every 16 ms on one shared clock. Converted: prayer
  shimmer, star spin, gold button sweep, gold wash twinkle (now only created while the wash shows), loading shimmer,
  event "breath", quit-detail halo, coach typing dots, voice orb, sign-in aura, water wave; theme scenes and
  `rememberNowMillis` also pause. The event breath, halo, typing dots and orb no longer recompose every frame (read
  while drawing). The prayer card paints its still parts once into an offscreen `GraphicsLayer`. The quit counter's
  1 s tick is a cold flow that stops with `WhileSubscribed`. Measured: emulator idle frames in 5 s, Quit 131 -> 0 and
  Events 134 -> 0; owner's phone (debug build, 120 Hz) Home 178% -> 91% of one core, about 64 frames a second, and 0% in
  the background. Release builds still have `isMinifyEnabled = false`; R8 and a baseline profile before launch would
  cut more (not done).
- **Fast taps on the nav bar fixed** (`AppShell.TabsHost`): tapping Events then Home quickly could land on Quit or
  freeze half-way between pages. A tap that cuts off the previous tap's animation lets the pager "settle" for a moment
  on the page it was passing, and that page was taken as the user's choice. Now a settled page only counts after a
  finger dragged the pages (`DragInteraction.Start`); a tap also stops a running fling and always finishes the move,
  even from half-way. Emulator: 12 fast-tap cases (0.05/0.15/0.3 s gaps, 2 to 4 taps) all land on the last tab;
  the swipe-reversal, single-swipe and swipe-then-tap checks still pass. Phone: **unverified**.
- **Owner's phone crashing when connected (2026-11-23), not an app bug:** the phone runs near out of memory (about
  186 MB free, 3.9 GB swap used); while connected, the system core stopped answering, the system UI and launcher
  restarted (black screen) and hundreds of DeadSystemException crashes followed. NixUra's own crash there was a
  victim of it (its debug build aborts on that error). Debug logging props set on the phone for DebugView were removed.
  Use the emulator for Firebase debug checks.
- **Floating nav bar** (owner, 2026-11-23): the tab pages run to the bottom edge and scroll behind the droplet bar,
  showing in the gap under it; the bar has the soft black lift. `AppRoot` now pads only the top and sides, and each
  screen applies the bottom inset itself (the bar, the auth gate, every pushed route), so non-tab screens are unchanged.
  `TabScreen` ends with `LocalFloatingBarInset` so the last card scrolls fully above the bar; the undo bar sits above
  it. Emulator: checked with a short screen (card behind and under the bar, last card fully above at the end) and
  Settings (stops above the system bar as before). On the owner's phone: **unverified**.

## UX upgrade D (2026-11-22): lock screen and persistent presence, built

Branch `feature/lock-screen-presence`, merged 2026-11-23 (PR #25, squash) on the owner's go-ahead **without the device checks**, after re-running `:shared:testAndroidHostTest` (812, 0 failures) and `:androidApp:assembleDebug` on the branch (already on top of `master`). Details, differences from the design and the
owner's checks: `docs/ux-upgrade/D-lock-screen.md`, section 7.

- **Built:** a good habit's card glyph as its notification icon, and the NixUra mark instead of the leaf (owner's
  evening decision); lock-screen visibility per type with neutral public versions; "Hide name outside the app" per bad
  habit (Room v10, synced; masks the name, the category's text and icon and the tracked item; withdraws what is showing,
  recents preview off on Android 13+); the opt-in silent ongoing "Today" notification (`nixura_today`, MetricStyle on
  Android 17, no foreground service, no promotion); `keyguard` on all three widgets.
- **Verified:** `:shared:testAndroidHostTest` 812 tests, 0 failures; `:androidApp:assembleDebug`;
  `tools/room_migration_check.py` (v10 OK, the 2 old script errors remain); Android 17 and 16 emulators in English and
  Arabic (reboot included); installed on the owner's Oppo: 9 to 10, row counts and the alarm plan unchanged, no crash.
- **Not verified:** the lock screen itself on any device (only what the app sets, through `dumpsys`); lock-screen
  widgets on a phone that offers them; Today, hide name and the icons' look on the Oppo; sync of the flag between two
  phones; the light theme, TalkBack, Android 7-12; **iOS** (the app-switcher cover was never built).
- **Seen, not changed:** `room_migration_check.py` cannot read the 2 `$REMOVED_BY_IMPORT_SQL` queries.
- **Fixed after phase D (2026-11-23, branch `fix/phase-d-followups`):** Arabic event reminders now say "تبدأ بعد
  ساعتين/يومين/دقيقتين" (`arAfterPreposition` in `CoachEngine.kt`, also used by `ArabicStrings` and by every coach line
  after منذ/بعد/إلى, so a check-in says "صامد منذ يومين"); Arabic reminder titles and bodies that can start with a typed
  name (`reminderHabitTitle` water/prayer/default, `reminderDailyBody`, `reminderWeeklyBody`, `reminderLoggedHabit`)
  start with an RLM; `ReminderActionReceiver` logs only the result type and a number. **Verified:**
  `:shared:testAndroidHostTest` 819 tests, 0 failures (new `ArabicDualAfterPrepositionTest`,
  `ArabicReminderDirectionTest`); `:androidApp:assembleDebug`. **Not verified:** how the notifications look on a phone.
  **Still open:** other Arabic UI strings put a duration after بعد/منذ without the genitive (`passedAgo`,
  `nextWinLine`, `nextShadeIn`, `timelineIn`/`timelineAfter`, `stopExplorerNextIn`, the coach's "بعد نحو" stop-timeline
  lines that use `elapsedText`).

## UX upgrade D (2026-11-22): lock-screen research (no code)

Branch `docs/lock-screen-research`, `docs/ux-upgrade/D-lock-screen.md`. Compares lock-screen visibility, an ongoing
"Today" notification, Live Updates / ProgressStyle (Android 16), MetricStyle (Android 17), lock-screen widgets, QS
tiles and iOS options for NixUra's SDK range (24-37) and the Oppo (Android 15; the Reno 10 5G is not on OPPO's
ColorOS 16 list). **Found:** notifications never set a lock-screen visibility, so on a phone set to show all content
the quit-milestone text shows on the lock screen. **Tested on the Oppo 2026-11-22:** set to hide sensitive content, the
daily check-in showed on the lock screen with its details hidden ("show all" and silent channels not tested). **Recommended, not built:** per-type
lock-screen privacy, an opt-in ongoing "Today" notification, `keyguard` on all three widgets.
**Owner decisions 2026-11-22 (not built):** Today is approved (the one exception to PLAN.md's no-summary rule); event
and coach notifications follow the phone's setting; a per-habit option hides a bad habit's name everywhere outside
the app (needs Room v10; milestone text and widget icon must be neutral too, as both reveal the habit).
Quit-habit notifications follow the phone's setting too (replaces "hidden by default"), and the quit widget may be
placed on the lock screen. Good-habit notifications will show the habit's own icon instead of the leaf (section 4.2).
No decisions are open. About 7-8 days to build, in its own session.

## UX upgrade C (2026-11-21): good-habit reminders and notification buttons

Branch `feature/habit-reminders`, details, scheduling choices, ColorOS notes and the Oppo test steps in
`docs/ux-upgrade/C-reminders.md`.

- **Built:** `domain/reminder` (pure planner for prayer / water / daily / weekly habits with per-habit caps, 30-min gap
  for water, snooze, pause; offline prayer times from a city-level location kept on the phone; button handler that
  logs through the widget's use cases once per press); Room v9 (`MIGRATION_8_9`, reminder columns on `good_habits`,
  synced); buttons "+1 glass" / "Prayed ✓" / "Done ✓" / Snooze handled without opening the app, notification updated
  in place with the native progress bar and removed after 4 s; re-plan after widget and button logs, each delivered
  reminder, app update, time-zone/clock change, plus a 12-hourly WorkManager safety net; the long-press sheet row
  "Reminders", the create-form line for prayer/water, Settings "Pause habit reminders"; EN + AR copy in `Strings`.
- **Owner decision:** prayer times are calculated here from the phone's location (the brief assumed they existed).
- **Verified:** `:androidApp:assembleDebug`; `:shared:testAndroidHostTest` 730 tests, 0 failures (new
  `PrayerTimeCalculatorTest` 6 against published timetables, `HabitReminderPlannerTest` 20, `HabitReminderRulesTest` 7,
  `ReminderActionHandlerTest` 7, `ArabicCoverageTest` extended); `tools/room_migration_check.py` OK for v9 (the 2 old
  `$REMOVED_BY_IMPORT_SQL` script errors remain). Installed on the Oppo over the phase B build (v8 → v9 ran, no crash);
  `dumpsys alarm` shows flexible reminders with a 10-minute window.
- **Merged 2026-11-22 (PR #21, squash) on the owner's go-ahead**, after re-running `:shared:testAndroidHostTest`
  (730 tests, 0 failures) and a clean `:androidApp:assembleDebug` on the branch (already on top of `master`).
- **Not recorded as verified:** the individual device test steps in C-reminders.md (no per-step results were reported). iOS: not implemented (no iOS scheduler yet, location stub). Not built: PLAN.md's "auto-quiet" offer.
- **Water bug fixed 2026-11-22 (branch `fix/water-reminders`):** water reminders within 30 min of a prayer or another
  habit were deleted, and a shared limit of 8 a day deleted the rest. Water now moves instead. Owner decisions the
  same day: no quiet hours, no shared limit, water windows may pass midnight (details in C-reminders.md).
  **Verified:** 12 new or changed tests failed before the fix; `:shared:testAndroidHostTest` 741 tests, 0 failures;
  `:androidApp:assembleDebug` OK; on the Pixel 9 emulator a 2 PM to 2 AM window set in the sheet planned 18, 20, 22, 00
  and 02. Installed on the owner's Oppo 2026-11-22 18:09 (data unchanged, no crash): the next day's plan
  has all six water reminders (11:00, 13:00, 16:00, 17:39, 19:01, 21:00) and the chosen times the old rules deleted
  (17:00, 00:50, 03:50). **Not verified:** those reminders actually firing on the phone, and iOS compilation.
- **Night reminders fixed 2026-11-22 (same branch, owner decision):** a chosen time was a flexible alarm, which deep
  sleep holds and the receiver drops after 45 min. Chosen times are now on time (only water stays flexible) and the
  second daily reminder may pass midnight. **Verified:** 6 new tests failed first; `:shared:testAndroidHostTest`
  747 tests, 0 failures; emulator in forced deep sleep: the old build did not deliver, the fixed one was on time
  (78 s late with exact alarms denied); installed on the Oppo 18:42 (data unchanged, chosen times armed on time).
  **Not verified:** a night reminder firing on the Oppo, iOS compilation.

## UX upgrade B (2026-11-21): notification foundation

Branch `feature/notification-foundation`, details, the phase C API guide and the Oppo test steps in
`docs/ux-upgrade/B-notifications.md`.

- **Built:** one Android notification layer (`notifications/NixNotifications.kt`: channels + groups, icon/colour/
  category per type, grouping with summaries, tap targets); 5 channels (`nixura_reminders` kept and renamed "Events";
  new Good-habit reminders, Quit progress (silent), Coach (silent), App & account (silent)); milestones and the check-in
  moved to the silent channels; taps open the event / quit habit / Coach (owner decisions 2026-11-21);
  `NotificationKind` + `targetId` + `theme` on `PlannedNotification` (old stored plans read by key prefix);
  in-context permission with a reason card and a settings path after two denials (`NotificationAccessPolicy`,
  `rememberNotificationAsk`); Events-channel-off notice in the event form; Settings "Notification types" link;
  re-plan on time-zone / clock change.
- **Verified:** `:androidApp:assembleDebug`; `:shared:testAndroidHostTest` 673 tests, 0 failures; installed on the
  owner's Oppo, `dumpsys notification` shows the 5 channels with the right importance and groups.
- **Timing fix (same day, after the owner's device test):** reminders came late (event "at time" ~2-3 min, check-in
  ~2 min) and one (10 min before) never came. Causes found on the Oppo with `dumpsys alarm`: (1) ColorOS widens even
  `setExactAndAllowWhileIdle` alarms to ~75% of the time left (inexact ones to 1 h); (2) every re-plan (app start,
  any data change) cancelled an alarm whose time had passed but that the OS had not delivered yet. Fix: all reminders
  are armed with `setAlarmClock` when exact alarms are allowed (zero window on ColorOS); the planner keeps items up to
  1 h late and the new pure `NotificationArming` re-arms only an undelivered alarm armed before at that same time
  (`ReminderReceiver` records deliveries). Measured on the Oppo, screen off: check-in 19:38:00.04, event 1-min
  reminder 19:39:00.02, event at time 19:40:00.02. Alarm clocks show the alarm icon / "next alarm", so (owner
  decision) timing is now **hybrid**: alarm clock only within 75 min of a reminder, an ordinary exact alarm before
  that, and one hand-off wake-up that converts the soonest far reminder in time (icon only 15-75 min before a
  reminder). `USE_EXACT_ALARM` was tried and does not stop ColorOS's widening. `:shared:testAndroidHostTest` 689
  tests, 0 failures (new `NotificationArmingTest` 13, 3 planner tests). Hand-off measured on the Oppo (screen off): an event 81 min ahead started as an ordinary exact alarm (ColorOS window 1 h), the wake-up armed for 21:10 fired by 21:13 and turned it into an alarm clock (window 0, the phone's "next alarm"); a check-in 2 min ahead (alarm clock) posted 0.6 s after its time.
- **Owner device test passed (2026-11-21):** look per type, taps, grouping, permission flow, channel-off notice,
  Settings link and timing all confirmed on the Oppo. **Still not verified:** a fresh install on Android 14+ may start with exact alarms denied (then reminders are inexact again; the event form shows a notice);
  iOS (still a no-op scheduler, unchanged).

## Time wheels (2026-11-22)

Branch `feature/time-wheels`. Owner request: scrolling wheels instead of +/- for every time, with every minute
(`NumberWheel`, `WheelMath`). Goal counts keep +/-. Also fixes the old minute stepper that went from 55 to 59.

- **Verified:** `:shared:testAndroidHostTest` 738 tests, 0 failures; `:androidApp:assembleDebug`; used on the Pixel 9
  emulator in English and Arabic (drag, tap, fling then Done, 59 to 00, save) for the check-in, a custom start, an
  event's time and a reminder lead time, plus the two event dialogs on a 360x640 dp screen at 1.6x text.
- **Installed** on the owner's Oppo 2026-11-22 (starts without a crash).
- **Used on the phone by the owner:** a check-in at 18:11 set with the wheels was saved and arrived at 18:11:04.
- **Not verified:** the light theme, TalkBack, iOS.
- **Seen, not changed:** at 1.6x text on a 360 dp screen "Save reminder" breaks inside the word.

## UX upgrade A2 (2026-11-21): launcher App Shortcuts

Branch `feature/app-shortcuts`, details and the Oppo test steps in `docs/ux-upgrade/A2-app-shortcuts.md`.

- **Built:** 4 static App Shortcuts (Don't delete NixUra!, Bugs or issues?, Need help?, Talk to your AI Coach) with
  EN + AR labels and brand icons; three new screens (Keep NixUra with funny light-guilt wording from real data, Report
  a problem, Help FAQ); bug reports by email (everyone) and Firestore `bugReports` (signed-in only, create-only rules);
  iOS quick actions (unverified).
- **Verified:** `:shared:testAndroidHostTest` 657 tests, 0 failures; `:androidApp:assembleDebug`; Firestore rules 11/11
  on the emulator; on the Android 17 emulator all four shortcuts registered and open the right screen with the right
  back stack, dark mode and Arabic RTL checked; installed on the owner's Oppo and all four shortcuts registered there.
- **Owner device test on the Oppo: passed (2026-11-21).** Merged as PR #17.
- **Firestore rules deployed** to `nixura` on 2026-11-21 with the owner's OK (`bugReports` create-only is live).
- **Not verified:** a real signed-in report landing in the Firebase console, iOS (needs a Mac).

## UX upgrade A1 (2026-11-21): widget "+" tap latency

Branch `perf/widget-tap-latency`, details and the before/after table in `docs/ux-upgrade/A1-widget-latency.md`.

- **Measured on the owner's Oppo (adb taps on the real Prayer widget):** warm tap → new number 80–100 ms; cold start
  ≈ 1.1 s (575 ms Android/ColorOS process start, 162 ms `Application.onCreate` with 122 ms Facebook SDK, 100 ms first
  DB open, 150 ms Prayer render). No network in the tap path. Every tap redrew every widget, then the DB observer
  redrew all again 500 ms later. The owner's 2–4 s was not reproduced through adb (lock screen needs the PIN).
- **Built:** ripple on the widget "+"/"−" (drawn by the launcher on touch-down); single-row read for the tap
  (`GoodHabitRepository.dayCountOf`, two new DAO queries, no schema change); a tap redraws only the widgets of that
  habit; the observer redraws only changed kinds and skips unchanged quick-log widgets; `RefreshCoalescer` merges
  redraws (never writes); cached prayer bitmap pieces; Facebook SDK starts with `MainActivity`.
- **After:** warm 70–90 ms, cold ≈ 980 ms (`onCreate` 53 ms), observer pass 35 ms without drawing, counts exact.
- **Verified:** `:androidApp:assembleDebug`, `:shared:testAndroidHostTest` (all pass, new `WidgetTapConcurrencyTest`,
  `RefreshCoalescerTest`), installed on the Oppo, before/after runs there. **Owner finger test on the Oppo: passed (2026-11-21).**
  **Not verified:** a release build (R8 should cut class loading), iOS (no widgets there).
- **Found:** `tools/gen_widget_layouts.py` is out of sync with the committed layouts; do not run it before fixing it.

## Session 4 of 4 (2026-11-17): Arabic and right-to-left

Branch `claude/cranky-goodall-94eb7c` (cut from `claude/nixora-bugs-features-plan-9a1220`). Details, the commits and the Arabic wording to review: `HANDOFF.md`, Session 4.

- **Built:** Settings → Language (System default / English / العربية) applied at once, persisted and synced; Android 13+ per-app language through `LocaleManager` + `locales_config.xml`; RTL layout for Arabic with mirrored back arrows and chevrons; every UI string, error, widget, notification, the starter guide, the offline coach and all 49 habit timelines in Arabic; Arabic counts and dates; Settings → Digits (123 / ١٢٣, display only); IBM Plex Sans Arabic bundled through Compose resources; Arabic launcher/widget labels and notification channel in `values-ar`; pseudo-locales in debug; RTL previews (`presentation/locale/LocalePreviews.kt`).
- **Verified:** `:androidApp:assembleDebug` OK; `:shared:testAndroidHostTest` 623 tests, 0 failures. On the Android 16 emulator: switching languages in place, Home, Quit, Build, Events, Coach (greeting, chips, a reply), the good-habit detail with its Saturday-first calendar, the quit detail timeline, the Add Good Habit form with the water and prayer themes from Arabic quick picks, the Add Quit form, Settings, Profile and the starter guide in RTL, dark and light, Western and Arabic-Indic digits; `cmd locale get-app-locales` = `[ar]`; a language set in the phone's settings is taken back; ar-XB maps to Arabic, en-XA to English; the notification channel name in Arabic.
- **Not verified:** the owner's phone (not connected during the session), Firebase sign-in/sync after switching (no test account), the widgets on a home screen and a fired notification in Arabic (covered by code and tests only), previews rendered in an IDE, iOS (Windows: run `:shared:compileKotlinIosSimulatorArm64`, `:shared:linkDebugFrameworkIosSimulatorArm64`, `:shared:iosSimulatorArm64Test` and the Xcode build on a Mac).

## After the 4 sessions (2026-11-18)

- **All weeks start on Saturday** (owner decision): one rule in `CivilCalendar` (`WEEK_START_ISO_DAY`, `weekColumn`, `weekStartOf`, `inWeekOrder`) used by weekly goals, card week strips (now always this week, Saturday to Friday, for daily and weekly habits alike), month calendars, the date picker, widgets and reminders. Weekly habits' past weeks are now counted Saturday to Friday, so streaks in weeks and weekly percentages can shift by one day's worth for existing data. Tests updated (`SaturdayFirstWeekTest`, `WeeklyGoalCalculatorTest`, `WidgetStateMapperTest`); 621 pass.
- **Landing line:** English "bad Aura" now blows away together; Arabic reads «لنمحُ الهالة السلبية».

## Sessions 2 and 3 of 4 (2026-11-17): Add-form animations, water goal, themed calendar

Ran in parallel (branches `claude/s2-form-animations-e6598c`, `claude/s3-calendar-water-d163b7`), merged into `claude/nixora-bugs-features-plan-9a1220`. Details per session in `HANDOFF.md`.

- **Built:** theme animations behind the Add/Edit Good Habit form (water pour, fill, bubbles, fish, ripple, tilt, drain, haptics; footprints, energy, pages, night sky, prayer rays); the daily water goal card (Liters/Cups, goal, cup size); calendar days, week strip and 7/30-day bars in the theme colour with intensity steps and a legend; Saturday-first, right-to-left calendar in RTL; water progress "1.25 / 2 L" or "5 / 8 cups" with a quick-add button on cards, the Home row and details.
- **Owner changes after testing (2026-11-17):** no light beams in the water scene; footprints walk top to bottom in several pairs with distinct left and right feet; Undo and "Change goal" removed; 7/30-day bars take the theme colour; litres shown to two decimals (1.25 L).
- **Verified:** the merged build, `:shared:testAndroidHostTest` (all pass), installed on the owner's phone: gold and blue bars, no Undo / Change goal, water fill without beams, the footprint trail. **Not verified:** RTL on a device (until Session 4), tilt by hand, "remove animations" on a device, frame timing, iOS (Windows).

## Session 1 of 4 (2026-11-17): bugs, habit themes, Home loading

Branch `claude/nixora-bugs-features-plan-9a1220`. Plan and ownership for all four sessions: [HANDOFF.md](../HANDOFF.md).

- **Bug: starter guide highlighted the wrong card.** Cause: the empty-state "Start with one thing" card was tagged with the same target as the progress rings, so step 2 (about the rings) spotlighted it for every new user. Positions were also never forgotten when an element left the screen. Fix: each step's text and target are written together (`guideSteps`), the start card has its own target and step text, positions are dropped on dispose, and a target outside the window is never highlighted. Unit-tested (`GuideStepsTest`); **not yet checked on a device** (RTL, small/large screens, rotation are reasoned, not run).
- **Bug: mic in the AI coach opened add-habit.** The empty-input button opened the voice note (add habits) sheet. Removed; the coach only has Send. The voice note is still on Home ("Say it, I'll add it"), and the coach still uses the review sheet for items the AI suggests. `RECORD_AUDIO` stays (Home uses it). Also `windowSoftInputMode="adjustResize"` so the keyboard no longer pans the chat under the status bar. **Not yet checked on a device.**
- **HabitTheme foundation + Room v8:** see PROJECT_CONTEXT "Habit themes". `MIGRATION_7_8` is additive; `tools/room_migration_check.py` passes for the new columns and queries (it still reports 2 old problems on `events` queries with a `$REMOVED_BY_IMPORT_SQL` template, a limitation of the script, not new). Firestore rules need no change (good-habit `data` stays under 24 keys).
- **Home loading (Feature 1):** cause of the slow-looking Home: Home had no loading state, so it showed the empty "Start" card until the three lists arrived, then swapped in the real cards; and the good-habit list waited for the habit catalog (built in the background at start, ~100 ms on a desktop JVM, slower on a phone; **not measured on a phone**: none was connected) to guess each card's style from its name. The style is now stored, Home shows skeletons only after 300 ms, then crossfades. The quit and good lists still detect a card's glyph (`HabitTopicDetector`) on first load.
- **Verified:** `:androidApp:assembleDebug` OK, `:shared:testAndroidHostTest` 562 tests OK (2026-11-17). **Not done:** install on the phone (not connected), iOS (Windows).

## Where we are now (2026-11-11, read this first in a new chat)

- **`master`** (`6ed81b1`) holds everything merged so far: Firebase sign-in, UI polish, the email link page (PR #4), weekly good habits (PR #5, Room v6) and the Notion Worker (PR #6).
- **`feat/ai-coach`** is pushed and **not merged yet; no pull request is open**. It holds the real AI coach, voice notes, the animated progress cards and Room v7. The owner opens the PR at `https://github.com/MrAdham22/NixUra_App/compare/master...feat/ai-coach?expand=1` (the `gh` tool is not installed on the owner's PC, and GitHub is not signed in for agents).
- **Live server:** one Cloudflare Worker, `nixura-notion`, at `https://nixura-notion.nixura-notion-worker.workers.dev` (code in `workers/notion`; Notion link + AI coach). Last deployed 2026-11-28 from `master` after PR #31 (version `e7960441`). Deploy with `npx wrangler deploy` in that folder (Wrangler is logged in on the owner's PC). Secrets set: the Notion ones, `GEMINI_API_KEY`, `GROQ_API_KEY`, `OPENROUTER_API_KEY`. Not set: `QWEN_API_KEY`, `OPENAI_API_KEY` (added in PR #31; the owner sets them), `MISTRAL_API_KEY` (Mistral's console kept its "create key" button greyed out; probably needs the free plan chosen or a phone number verified).
- **Owner's phone** runs the `feat/ai-coach` debug build (Room v7). A build from an older branch must not be installed over it: Room cannot downgrade.
- **Tested on the phone by the owner (2026-11-11):** AI chat, a voice note, and after the model change a second chat and voice note that Gemini answered with no fallback.
- **Product record (2026-11-14):** `PRODUCT.md` at the root records users, positioning, principles and brand rules for design work, confirmed by the owner. `DESIGN.md` (with `.impeccable/design.json`) records the current visual system from the theme and components, plus two owner directions not built yet: livelier motion and soft card shadows (shadow values provisional). No code changed.
- **Quit tab fixes from the design critique (2026-11-14):** card text picks its ink by real contrast (rose cards went from about 2.4:1 to 4.5:1 for labels), unit labels 9sp to 11sp, empty stage dots outlined, stage marker shows the next milestone, "Your longest streak yet" replaces the duplicate time, and the stat card shows the next win and total saved. The detail screen hero uses the same ink. `:shared:testAndroidHostTest` passed (484 tests); installed with `:androidApp:installDebug` and **checked on the owner's phone (2026-11-14)**: Quit tab (next win card, both quit cards with the next milestone and "Your longest streak yet", outlined dots, readable labels) and the smoking detail hero. Light theme and the later, lighter card stages (7+ days) were not seen on a device yet; they are covered by `CardInkContrastTest`. Home-screen widgets still use their own text colors (follow-up). **P2 round, same day:** a ⋯ button + long-press sheet on quit cards (I slipped with confirmation, Edit habit, Delete) and a "Craving? Talk it through" button that opens the coach on that habit, on the Quit tab and Home; "Longest streak" now in words. 487 tests pass; installed and checked on the phone: the ⋯ sheet, the slip confirmation (cancelled, no relapse recorded) and the card layout. The owner tried "Craving?" on the phone (2026-11-14) and confirmed it works: it opens the coach on that habit and the coach answers the craving message.
- **Quit tab round 3 (2026-11-14, from the second critique, 32/40):** quit cards (and the detail hero) get a soft lift tinted by the colour the card grows into (`habitCardLift`) and a stronger edge on the darkest stages (`habitCardEdge`); the craving button is a compact "✦ Craving?" beside the longest-streak line; the Quit tab subtitle is one line; TalkBack reads the counter as one phrase ("24 minutes, 47 seconds", not a live region) and the craving button once. 487 tests pass. **Checked on the owner's phone:** dark and light theme, a day-0 card, a 3-day card, a teal custom-colour card and a 20-day card (navy ink on orange; a test habit, deleted afterwards), and the accessibility tree via `uiautomator dump`. TalkBack itself was not switched on (that is a system setting); the tree is what it reads. Small find for later: the name "Test stage card" was recognised as "Did you mean cardio?" / a good habit.
- **Whole-app UI review (2026-11-14):** every screen checked (main screens on the owner's phone, landing and sign-in from code) and written up with severities and an order of work in [UI_POLISH_PLAN.md](UI_POLISH_PLAN.md). Top items: the Privacy Policy/Terms show draft placeholders and an outdated Argon2id claim (P0), and Account offers "Sync now" while sync is paused (P0).
- **UI polish Phase 1 (2026-11-14):** rings never show a lone dot, every week starts on Sunday (month calendar and date picker too; owner decision), Build and Events headers are one line, rose kept for actions (Breaking free score now orange, event labels muted, single language shown as text), one primary button (sign-in screens use `AuthPrimaryButton`, same as `NixButton`), typed names shown capitalized, good-habit, Home today and event cards get the soft lift, far-off events hide seconds and past events are one line. 497 tests pass; installed and checked on the owner's phone (Home, Events, Build header, habit calendar). The sign-in button change was not seen on a device (needs signing out). Phase 0 (legal text, Sync now) is still open.
- **Polish round 2 (2026-11-14):** Account no longer offers "Sync now" while sync is paused: one switch, `domain/sync/CloudSync.AVAILABLE` (false), hides the button and status and shows "Coming soon. For now your habits are saved on this phone." (the account sheet says "Saved on this phone"); flip it to true when Firestore sync ships. Home shows quit habits as compact rows (`QuitHabitRow`: name, next milestone, live counter, Craving?; up to 3) instead of full cards. The good-habit form in its prayer (gold) look now makes selections gold instead of rose. 497 tests pass; checked on the owner's phone.
- **Polish round 3 (2026-11-14), the rest of UI_POLISH_PLAN.md:** Build: the "today" bar counts partial progress, a missing streak says "Start a streak today", quick picks you already track are hidden and a same-name (or second prayer) habit shows a warning. Detail screens: "Add to Home screen" is a quiet button at the bottom. Events: ⋯ button and an "Edit event" option on event cards, "Another time" next to the reminder chips, the reminder hint only once. Coach: header line says only "9 messages left today", "Today's focus" follows the habit the chat names (`domain/coach/ChatFocus`, survives a restart; no DB change). Settings: "Same as phone" theme (`AppSettings.followSystemTheme`, a new per-device preference key, no schema change; widgets still use the saved Dark/Light choice), the Integrations screen is called "Calendars". Recognition: a 3-consonant skeleton no longer matches ("card" was read as "cardio"). Prayer form: soft moon glow, stars only in the side margins, solid stars on the gold button. Landing: the official icon (now a shared compose resource `nixura_icon.png`, also in the top bar), "Create account" opens Create account, a full-width "Continue as guest" with an offline note, and "I already have an account". Widgets use the same card ink as the app. 501 tests pass; installed on the phone. Checked on the owner's phone afterwards: top-bar icon, Build ("Start a streak today"), Events (⋯ on each card), Coach header ("9 messages left today"), Settings (Calendars; Dark / Light / Same as phone, now equal-height tiles). **Not seen on a device yet:** the landing and sign-in screens (need signing out) and the widget ink.
- **Polish round 4 (2026-11-14, from the owner's widget screenshot and notes):** widgets show capitalized names, "Start a streak today" without a flame, "Your longest streak yet" or the longest streak in words, only one extra row on the quit widget (money saved, else longest; showing both cut the second in half), and the event widget takes its category color. Coach: the title is "AI Coach" only when the real AI answers ("Coach" otherwise) and no line under it repeats the name; the welcome card no longer says "It works offline" when the AI is on. Event cards: each category has its own color (`presentation/appearance/EventColors.kt`), the tint warms as the event comes closer (calm 14 days out, full on the day), a category icon badge, and on the last day the glow breathes slowly (still with "remove animations"). Prayer card shine: the band's angle no longer depends on the card's height, and its travel is computed from its real lean, so on the tall Build card it fully leaves before restarting. 504 tests pass (new `EventColorsTest`). Checked on the owner's phone: event cards (Health, Personal, Travel colours; reminder chip moved beside the countdown so the date stays on one line; tinted ⋯), Coach header ("AI Coach / 5 messages left today", focus name capitalized), and the owner confirmed the Build prayer-card shine is now perfect (keep it as is). Also fixed "1 times in total" → "1 time in total". The widget changes are not yet re-checked on the home screen.
- **Widget text fit and default sizes (2026-11-14, from the owner's home-screen screenshots):** the root cause of cut text ("Worko / ut", "0...", "1 / 5 to...", clipped week squares, "Bablo conce...") was text sized in **sp** (grows with the phone's font size) while `WidgetLayoutPlanner` measures in dp. All widget layouts now size text in **dp**, so the planner's estimates hold at any font size. Planner: a more cautious glyph width (0.6 em), a minimum width (96 dp) for the column beside the buttons (it also holds "1 / 5 today"), prayer star widths when the buttons sit below the name, event names that shrink (20 to 15 dp) or take a second line when there is room, a 4x1 event row that gives the name more width and a short date ("15 Nov · 9:00 AM"), quit rows that try one line before two. Event widget text uses ink picked by contrast on its category tint. The quit widget's money line is "EGP 748 saved". Default sizes when added: events 4x1, good habits 3x2, quit habits 2x2 (`res/xml/widget_*_info.xml`; launchers before Android 12 use the matching minWidth/minHeight). New `WidgetTextFitTest`; four `WidgetLayoutPlannerTest` cases updated to the new rules. 509 tests pass. **Not yet seen on the home screen.**
- **"Add to Home screen" in card sheets (2026-11-14, owner request):** the long-press / ⋯ sheet of quit cards (I slipped, Edit habit, Add to Home screen, Delete), good-habit cards (Edit habit, Add to Home screen, Delete; on Build and Home) and event cards (Edit event, Add to Home screen, Delete; on Events and Home) now pins a widget for that item (`rememberAddToHomeAction`, null where there is no `WidgetPinner`, so iOS shows no option). If the launcher cannot pin, a short sheet explains how to add it by hand. 509 tests pass; installed on the owner's phone, **not yet tapped through** (the phone was locked).
- **Widget round 3 (2026-11-14, owner screenshots):** stacked good-habit widgets now count the line under the name in their height (it was missing, so the week squares were cut off at 2x2; the strip is now shown only when it fits whole). With no streak yet, the line beside the buttons shows just the count ("1 / 5 today", it was "Start a ..."). The prayer widget always shows its mosque: when there is no free room under the rows it stands behind them as a faint silhouette (`PrayerCardScene.mosqueBehind`). Event widgets: the category name is back in the category colour and DAYS / HRS / MIN / SEC are back in the theme's muted colour (owner preference). 510 tests pass. **Checked on the owner's home screen:** Pray 3x2 (mosque behind, "1 / 5 today"), Workout and Drink water 2x2 (no clipping).
- **Event widget unit labels (2026-11-14):** DAYS / HRS / MIN / SEC now take the category's colour, matching the category name (owner preference); checked on the owner's home screen.
- **Plain good-habit card redesign (2026-11-14, done):** the flat surface-to-mint fill with navy text is now a diagonal emerald gradient (`EmeraldDeep/Mid/Light`) with a corner glow and soft lift, deepening as the count grows and ending on deep emerald with warm-white text; ink chosen by the weakest gradient stop; light theme keeps the stops close so one ink reads on all of it. Water and prayer unchanged. The widget uses the same colours (flat middle tone). New `GoodFillContrastTest`; 512 tests pass; checked on the owner's phone (Build tab, a finished Workout card).
- **Widget week squares (2026-11-14):** the empty day squares on good-habit widgets were barely visible (10% of the text colour); they are now 24%. The in-app card keeps 10%. Installed on the owner's phone; **not yet looked at on the home screen**.
- **Top-bar logo in the light theme (2026-11-18):** the bare logo looked smudged on the cream bar (the dark cut has see-through gaps where the chain's near-black shading matched its old navy tile, and the black drop shadow showed as a grey halo). The light theme now uses `nixura_logo_light.png`, cut from the owner's white-background artwork (source kept at `docs/assets/nixura-logo-light-source.webp`), with a soft Purple shadow; the dark theme is unchanged (`AppShell.kt`, `TopBar`). Built on `claude/nixora-bugs-features-plan-9a1220` (Room v8). `:androidApp:assembleDebug` built and `:shared:testAndroidHostTest` passed; checked on the owner's phone (light theme, Home top bar).
- **Logo, avatar and "+" (2026-11-14, owner-approved after two on-phone previews):** the top-bar logo is the artwork alone (cut out of its dark square) with a drop shadow; the avatar and every rose "+" use the cards' look (`cardGlow` / `GlowIconButton`: deep-to-light gradient, corner light, tinted edge, soft lift). A glassy version was previewed first and rejected. 512 tests pass; checked on the owner's phone (Quit, Home).
- **Good-habit buttons per card (2026-11-14):** "−" and "+" on good-habit cards (Build, Home, detail) now match their card: on plain cards they follow the fill (rose "+" and a quiet "−" while the card is empty, emerald from 40%, pale-emerald done tick), on water a "+" that starts as the same rose "+" as the other cards and turns gradually blue as the glass fills, and a frosted "−", gold stars on prayer (`GoodHabitButton` takes the card style). 512 tests pass; checked on the owner's phone (Build: water, plain at 0, 2/3 and done, prayer).
- **Owner's next UI wish (2026-11-14, not started):** Arabic as a second language (UI text is all in `presentation/strings/Strings.kt`, so this means an Arabic `Strings` subclass plus right-to-left layout checks; the habit recognizer already understands Arabic names).
- **Firestore cloud sync (2026-11-14, branch `claude/feat-firestore-sync-fd06bf`):** built and **working on the owner's phone**; see "Firestore sync (built)" below. Rules and index settings are deployed to `nixura`. `CloudSync.AVAILABLE` is true again, so Account and the account sheet show "Sync now" and the status.
- **Next steps, in order:**
  1. Owner: open and merge the `feat/ai-coach` pull request.
  2. Owner: untick "Update content", "Insert content", "Insert comments" and pick "No user information" on the Notion connection (NixUra only reads).
  3. Mistral key, when its console allows it: `npx wrangler secret put MISTRAL_API_KEY` in `workers/notion`.
  4. Branded emails: needs a domain the owner buys (Firebase refuses the action URL change, see "Branded email link page").
  5. Firestore sync: merge `claude/feat-firestore-sync-fd06bf`; then a second-phone test and iOS on a Mac.
  6. The owner's to-do list at the end of this file (polish pass, specialised cards, paid plan, on-device model, iOS voice notes).
  7. iOS: nothing of the last weeks is compiled or run on a Mac.
- **Owner's working rules:** explain simply (beginner developer); never put AI names in commits, PRs, code or docs; ask before assuming; after a notable fix add a beginner "interview story" to `D:\Career_development\Claude_app_dev\Interview Talks` (stories 1 to 6 exist); keep replies and tool use short to save tokens.

## Edit voice note items before adding (2026-11-14, branch `claude/sharp-payne-50d044`)

- **Built:** in the "Here's what I understood" sheet (voice notes and chat suggestions) each item has a pencil button. It opens an edit form inside the sheet, built from the add forms' pieces: quit or build chips, the name field, every day / days a week with the stepper, and for events the title, category chips and the date and time picker. "Keep changes" saves the corrected item into the list (and ticks it); the list's "Add" button then saves the corrected values.
- **Rules:** `domain/coach/ai/CoachActionRules` (same as the add forms: a name of at most 80 characters, event title at most 60, 1 to 99 a day, 1 to 7 days a week, a real date, and an event still in the future; an event with no time counts as 9:00). Items that break a rule show "Needs a fix"; tapping "Add" opens the form on the first one instead of adding. This also fixes a hidden gap: the AI could send an event title of 61 to 80 characters, which the event use case then refused.
- **Model change:** `CoachAction.Event` got a `category` (default Event, which is what was saved before). No database change.
- **Verified:** `:shared:testAndroidHostTest` passes (475 tests, new `CoachActionRulesTest` and `ApplyCoachActionsUseCaseTest`) and `:androidApp:assembleDebug` builds.
- **Not verified:** nothing was seen running. The only device attached was an emulator (not the owner's phone) that stopped answering adb, so `installDebug` could not finish. The owner checks on the phone: record a voice note, tap the pencil, change the count, the date and the category, keep, add, and see the corrected habit and event saved. iOS not compiled (no Mac; the code is all in `commonMain`).

## Widgets planned with the upright size (2026-11-29)

- **Bug:** on Pixel-style launchers the prayer widget lost its five prayer arches (and other widgets hid rows: the event date, "Clear for" and money saved on the quit counter, the water progress bar and streak row), although the widget had room. `WidgetRenderer.sizeDp` planned the layout with `OPTION_APPWIDGET_MIN_WIDTH` x `OPTION_APPWIDGET_MIN_HEIGHT`; the min height is the **landscape** height, far shorter in portrait on those launchers, while the painted background already used the portrait max height. The owner's Oppo launcher reports equal min and max sizes, so it looked right there.
- **Fix:** new `domain/widget/WidgetSizing.currentSizeDp` (pure, shared): min width x max height upright, max width x min height sideways, with fallbacks. `sizeDp` and `paintSizePx` both use it, so layout and background always agree.
- **Verified:** `WidgetSizingTest` (5 tests, one reproduces the bug: arches off with the landscape height, on with the upright one); all widget tests pass (`:shared:testAndroidHostTest --tests "com.adhamelgendy.nixura.domain.widget.*"`: 104 tests). `:androidApp:installDebug` on the Pixel 9 emulator: the 3x2 prayer widget shows the named arches and week strip; event, quit and water widgets show their full rows. **Not yet checked on the owner's phone** (Oppo: min = max, so no change expected) and not in landscape (the layout is re-planned only when the launcher sends new options).

## README screenshots refresh (2026-11-20, branch `claude/nixura-readme-update-2f4f49`)

- **Fixed:** the README gallery was broken: a changelog note had been pasted into the table's header row, so captions sat beside the pictures. The gallery is now HTML tables with each caption directly under its image, grouped into sections (day at a glance, progress and countdowns, coach and widgets, adding things, light theme, getting started) plus a new **Arabic (العربية)** section with six right-to-left screens.
- **New screenshots and hero banner** from the current `master` UI: `:androidApp:assembleDebug` built and installed on the Pixel 9 emulator; demo data written into the emulator's database (4 quit habits, 4 good habits with 45 days of history, 4 events). The widgets picture is still the one from 2026-11-14 (not retaken). `prayer.png` was removed (the prayer card shows on the Build screenshot).
- No app code changed.

## README screenshots: milestones and current widgets (2026-11-29)

- `docs/screenshots/widgets.png` retaken with the current widget designs (event countdown, quit counter, prayer, water) and `docs/screenshots/quit-milestones.png` added (recovery milestones of a quit habit, "10 of 13 reached"); `docs/screenshots/event-detail.png` added (the event screen with category, date and reminders). The prayer widget was widened to the water widget's size for the widgets picture. "Progress and countdowns" now has two rows (quit analysis, milestones, prayer analysis; events, event details). Notifications were allowed on the emulator only while capturing the event screen, then revoked. Then: `docs/screenshots/slip-support.png` added (the support sheet right after a slip, "Your first slip"), and the widgets picture retaken with the widget-size fix (PR #35), which shows the prayer arches, the event date, the quit counter's money saved and the water widget's full rows.
- Taken on the Pixel 9 emulator with the installed debug build of 2026-11-28 (master `fa2158b` era) and English demo data written into a **copy** of its Room v10 database. The emulator's own data was backed up first and restored afterwards (database files identical to the backup). No app code changed.
- 2026-12-01: `master` (#36) already carried the same four pictures (same screens, saved differently), so the merge kept `master`'s files; this change now adds only the README rows and the alt text.

## README, screenshots and official app icon (2026-11-14, branch `claude/nixura-repo-enhancement-3a1a93`)

- **App icon:** the owner's artwork (broken purple chain, glowing gold "i") is now the official launcher icon. Android: adaptive icon (`mipmap-*/ic_launcher_foreground.png` at all five densities on `@color/ic_launcher_background` `#110721`), legacy `ic_launcher` / `ic_launcher_round` PNGs for Android 7, and `androidApp/src/main/ic_launcher-playstore.png` (512 px) for the Play listing. The template vectors `drawable-v24/ic_launcher_foreground.xml` and `drawable/ic_launcher_background.xml` were removed. iOS: `app-icon-1024.png` replaced (opaque, iOS rounds it). The in-app leaf brand mark was not changed.
- **README:** new top section for visitors and recruiters (icon, badges, hero banner, what the app does, a screenshot gallery of 18 screens, engineering highlights); the detailed status, features and setup sections below are kept. Screenshots in `docs/screenshots/`, icon and hero in `docs/assets/`.
- **Verified:** `:androidApp:installDebug` built and installed on the Pixel 9 emulator; the new icon shows in the app drawer and on the splash screen. All screenshots were taken from that build with demo data (habits added in the app; past good-habit days and the events were written into the emulator's database to fill the calendars). The quit counter and quick-log widgets were placed with "Add to Home screen" and the events widget from the launcher picker, and all three render. **Not verified:** the icon on a real phone and on iOS (no Mac); the Android 13+ themed (monochrome) icon is not provided, so themed-icon launchers show the full-colour icon.
- **Follow-up (same day): issues noticed while taking screenshots.**
  - **Fixed: stale coach greeting.** A chat's greeting was written once, when the chat was created (often at start-up, before any habits or a name), so the welcome card still said "Hi there. Add a habit you want to leave behind" with three quit habits. Now `EnsureCoachGreetingUseCase` rewrites the greeting every time a chat the user has not written in yet is opened (`CoachRepository.refreshGreeting`, DAO `refreshUnusedGreeting`, which never touches a chat with a user message). Seen on the emulator: "Hi Sam. Add a habit..." became "Hi Sam. You're 3 days clear on Smoking." after adding a habit.
  - **Not an app bug: doubled first letter.** "SSam" in the starter guide's name field did not happen again in two tries (typing right after the tap and after the keyboard was up); it came from the emulator's first keyboard start with `adb shell input text`.
  - **Not a bug: prayer form height.** The gold wash fills the whole screen (mosque at the bottom) once its animation ends; the earlier screenshot was taken mid-animation.
- **In-app brand mark removed (owner decision 2026-11-14):** the leaf tile was first swapped for the new logo, then, at the owner's request, removed altogether. The welcome screen, sign-in and account forms, the top bar and Settings > About now show only the name "NixUra". `BrandMark`, its image resource and the `compose.resources` block in `shared/build.gradle.kts` are gone. The launcher icon is unchanged. The leaf stays as the Profile row icon in the account sheet and as the fallback glyph for unknown build habits. README screenshots retaken.
- **Verified (follow-up):** `:androidApp:assembleDebug` builds; `:shared:testAndroidHostTest` **465 tests, 0 failures**; `tools/room_migration_check.py` validates 83 DAO queries including the new one (its two "SQL ERROR" lines on the events `REMOVED_BY_IMPORT_SQL` queries were already there before this change: the checker cannot substitute that Kotlin constant). Installed on the owner's phone over the existing install (Room v7, data kept). After the brand mark was removed: build passes, 465 tests pass, seen on the emulator (welcome, sign-in, top bar, Settings show the name only) and installed on the owner's phone again (top bar shows "NixUra" alone). iOS not compiled (no Mac).

## Prayer habit card (2026-11-12, branch `claude/islamic-prayer-habit-card-eff051`)

- **Built:** a good habit named like a prayer gets 5 a day automatically, the add form turns gold from the prayer word downward, and the card is a gold Islamic-art card with star buttons, five lighting stars and a burst on every count (see README, "Prayer habit").
- **Verified:** `:shared:testAndroidHostTest` passes (5 new `PrayerHabitDetectorTest` tests included) and `:androidApp:assembleDebug` builds. The debug APK was copied to `D:\Career_development\Claude_app_dev\NixUra-debug.apk`.
- **Not verified:** nothing was seen running. The look and feel of the animations (gold wash, burst, star buttons) and the colour contrast still need the owner's eyes on a phone. iOS: the code is in `commonMain` but was not compiled for iOS (no Mac).
- **Owner feedback round (2026-11-12, after seeing it on the phone):** the shine now loops seamlessly (two bands half a loop apart, each wraps only while outside the card); the gold wash starts at the very top and covers the status and navigation bar areas; richer amber colors; gold "Add habit" button (`NixButtonStyle.Gold`); "Read 10 pages" and "Sleep before midnight" removed from the quick picks; card redesign inspired by the owner's reference picture (mosque silhouette, crescent, golden dawn, mihrab-arch badge, double frame, rays when all five are done). Tests pass and the APK builds. Installed on the owner's phone and checked from screenshots: the gold form covers the whole screen, the gold button, the Build card (mosque in its own space at the bottom, moon at the top centre) and the Home row (big mosque, kept as the owner liked it). The shine loop and the count burst move, so they cannot be judged from a still screenshot; the owner checks them by eye.
- **Second feedback round (2026-11-12):** Home-row mosque a little smaller so it fits the row; the form's gold button is now its own `PrayerGoldButton` (the plain gold `NixButton` style was removed again); the five prayer markers are mihrab arches with a tick instead of stars. Installed on the owner's phone and checked from screenshots (unfinished and all-done card states, Home row, form).
- **Known limits:** English only at the time (Arabic arrived in Session 4, 2026-11-17).

## Prayer widget, category glyphs, 3x1 quit widget name (2026-11-12, branch `claude/prayer-habit-card-widget-1b8b83`, on top of the prayer card branch)

- **Prayer widget:** the good-habit widget of a prayer habit now looks like the in-app prayer card. The card's drawing code in `IslamicArt.kt` was split into plain drawing functions (`PrayerCardScene` + `drawPrayerCard`, `drawPrayerArchBadge`, `drawPrayerStar`, `drawPrayerBead`, `prayerCardColors`) that the card and the widget both call; the widget runs them into bitmaps (`WidgetCardPainter.compose` / `prayerCard`). New layouts `widget_good_prayer` and `widget_good_prayer_narrow` (arch badge, star buttons, row of prayer arches with the five names, week strip, streak row, mosque in the room left at the bottom). Widgets cannot animate: the light band rests where it rests with "remove animations", and there is no burst.
- **Category glyphs:** the random badge icon (picked by habit id) is gone. `domain/recognition/HabitTopic.kt` (`HabitTopicDetector`) maps every quit category of the catalog and every build-habit entry to a kind (smoking, alcohol, hot drink, soft drink, sweets, junk food, phone, gaming, TV, pills, money, gambling, sleep, time, mind, sitting, speech, hands, adult content; water, fitness, movement, learning, prayer, calm, writing, healthy food, morning, self-care, people, music, tidy, eyes), and `presentation/components/TopicIcons.kt` gives each kind its own line icon (25 new path-data icons in `NixIcon`). Unknown names get a shield (quit) or a leaf (build). Cards, the quit detail screen and the widgets use it (widgets draw the icon with the same code into a bitmap).
- **3x1 quit widget name:** the one-row layout broke "smoking" into "smok / ing" beside the counter. `WidgetLayoutPlanner.quitRow` now tries, largest first: badge with the full-size name, a smaller counter, no badge, smaller name sizes, and keeps the first where no word has to break (`titleFitsWhole`). The narrow quit layout shrinks its one-line name the same way.
- **Verified:** `:shared:testAndroidHostTest` passes (new `HabitTopicDetectorTest`, two new planner tests) and `:androidApp:assembleDebug` builds.
- **Installed on the owner's phone (2026-11-12)** and checked from screenshots: the Quit cards show the cigarette (smoking) and burger (junk food) icons, the water card the drop, the prayer card and the Home row are unchanged; data kept.
- **Widgets confirmed by the owner on the phone (2026-11-12):** the prayer widget, the category icons on the widgets and the 3x1 quit widget name look good.
- **Not verified:** iOS not compiled (no Mac).

## One-paragraph summary

NixUra (renamed everywhere on 2026-11-03; app id and code packages `com.adhamelgendy.nixura` since 2026-11-05) is a Kotlin Multiplatform + Compose app to quit bad habits, build good ones and count down to events. The offline tracking core was built and verified earlier (Room, MVVM, Koin; 30 tests and `assembleDebug` passed). On 2026-10 the owner approved a large scope expansion and asked to merge a v0-designed UI ("NixUra UI"): new screens, good habits, events with reminders, profile, settings, onboarding and an offline rule-based coach. That work was written without Gradle access, then built by the owner in Android Studio. **The owner reports (2026-10-23) that everything works properly and has been tested on Android** (after two first-run fixes: stale Room database and screen padding). **iOS has never been built or run**; the owner approved iOS as a full target with no restrictions on AI agents touching iOS code. **Remaining work (owner-stated): (1) fine-tune the UI, (2) add a real AI agent, (3) add curated info on many specific bad habits and recognise a habit from however the user typed it, (4) make the app work on iOS.**

## Owner decisions (approved)

- Scope expanded beyond the original MVP: good habits, events + reminders, profile, settings, coach chat. No accounts, no backend, no cloud sync.
- Dark theme first (navy `#1D1A39` background), light theme available in Settings.
- Palette fixed; plum stays `#862549` (the owner first typed `#662549`, then chose the repo value).
- AI coach = **offline rule-based now, real AI later**; owner wants a free AI option (see `docs/AI_COACH_UPGRADE.md`).
- Languages: English and Arabic (with RTL) since 2026-11-17.
- Android and iOS are both targets (approved 2026-10-23): agents may edit iOS code freely. Android was built first. iOS reminders are currently a no-op placeholder that must be replaced with a real `UNUserNotificationCenter` implementation.
- Users can choose the bad-habit card color; card starts almost darkest shade of it and lightens day by day; default = original brand gradient.

## What was done

**Baseline (before merge, verified 2026-10-20):** Room KMP `habits`/`habit_events`, event-sourced `TrackingStateCalculator`, create/observe/relapse use cases, `HabitsViewModel` with a 1 s tick, `HabitCard` + `StreakColorMapper` + `formatElapsed`, Koin DI, 30 tests passing, `assembleDebug` passing.

**Merge session (2026-10, unverified build):**
- Domain: good habits + daily logs, events + reminder lead times, user profile/settings, coach messages; `DayCalculator`/`CivilCalendar` (own calendar math), `GoodHabitStatsCalculator`, `ScoreCalculator`, `CounterParts`, `CoachEngine` + `HabitKnowledgeBase`, `NotificationPlanner` + `NotificationSyncService`; use cases for all of it.
- Data: Room **v2** + `MIGRATION_1_2` (hand-written SQL that must match Room's generated schema), new entities/DAOs/repositories, `MaintenanceDao.clearAll`.
- Presentation: theme tokens (dark/light), 26 hand-drawn icons, ~15 components, 13 screens, `Navigator`, 6 ViewModels (`HabitsViewModel` extended, others new), `Strings` (English), `ShadeRamp` for custom colors.
- Android: `NixUraApplication`, `MainActivity` (back handling, permission launcher), `AlarmManager` scheduler, `ReminderReceiver`, `BootReceiver`, manifest permissions, dark window theme.
- Removed: old `HabitsScreen` (replaced by `BadHabitsScreen`). Kept: `DesignPreviewScreen`, `HabitCard`, `ProgressStageIndicator`, all tracking logic.
- Docs: README, AGENTS, PROJECT_CONTEXT, this file, `AI_COACH_UPGRADE.md`, PHASE2 addendum, skills updated. Rule added to AGENTS.md and every skill: after any modification, update stale docs automatically.

## Verification state (be honest)

| Check | Result |
|-------|--------|
| 71 pure-logic tests (`domain/time`, `calculator`, `coach`, `notification`, `ShadeRamp`, `StreakProgression`, `formatElapsed`) compiled with `kotlinc` 2.4.20 and run on the JVM outside Gradle | PASS |
| Static check: every `com.example.reclaimapp` import resolves; named arguments of own composables match signatures | PASS |
| Android build + launch, all screens and features, on device/emulator | **PASS per the owner** ("everything tested and working", 2026-10-23); the assistant has no Gradle and did not re-run it |
| Android notifications, Room migration/fresh database, light theme | covered by the owner's Android testing (owner-reported, details not itemised) |
| `:shared:testAndroidHostTest` / `:shared:allTests` as Gradle tasks | not itemised by the owner; the 71 pure-logic tests passed outside Gradle |
| iOS compile/link/run (`:shared:linkDebugFrameworkIosSimulatorArm64`, Xcode run of `iosApp`) | **NOT RUN** (requires macOS + Xcode) |
| iOS notifications | **NOT IMPLEMENTED** (no-op placeholder in `iosMain/di/PlatformModule.ios.kt`) |

**Room audit (2026-10-23):** `python3 tools/room_migration_check.py` rebuilds the v1 schema in SQLite, runs the statements of `MIGRATION_1_2`, and compares every table/column/type/nullability/primary key with the Kotlin entity definitions; it also checks all 25 `@Query` statements execute against the migrated schema, that DAO parameter names match the SQL, that `MaintenanceDao.clearAll` order works with foreign keys ON, and that `INSERT OR REPLACE` upserts the same day once. Result: all OK. Mappers (`encode/decodeReminders`, entity→domain) were compiled against stub Room annotations and checked. This does **not** replace running Room itself: after the first successful build look at the generated `shared/schemas/**/2.json` and compare with the migration SQL. Fixed in the audit: possible duplicate coach greeting (race) and lost settings update (read-modify-write) via mutexes; erase-all now resets navigation.

Dependency removed: `kotlinx-datetime` (its `offsetAt` API was uncertain); the UTC offset now comes from `expect fun systemUtcOffsetMillis` (Android `java.util.TimeZone`, iOS `NSTimeZone`).

Bugs already found by the owner's first build: `Pickers.kt` had a stray broken function (`Function 'padding' must have a body`) — fixed. Expect more of this kind (typos from scripted edits, API signature drift in Material 3 `1.12.0-alpha03`, Room KSP complaints).

**Runtime crash found by the owner's first run (2026-10-23):** `Room cannot verify the data integrity` (expected hash `99e7...`, found `2de0...`) at DB open. Cause: the installed database was created by an earlier dev build that also declared version 2 but with a different schema, so the identity hash differs. Not a code defect; `MIGRATION_1_2` is not involved because the on-disk version is already 2. Fix: uninstall the app / clear its data and reinstall. No code change, destructive fallback intentionally not added (AGENTS rule). Status: resolved by reinstall, **unverified by me** (no Gradle/device here). Lesson: while the schema is still changing before release, uninstall between builds; after release always bump the version + add a migration. Still to do: commit `shared/schemas/**/2.json` once generated.

**Layout bug found on first run (2026-10-23):** content did not fill the screen (large gaps on all sides). Cause: `AppRoot` used `Modifier.safeContentPadding()`, which includes the system *gesture* insets (wide side/bottom margins with gesture navigation). Fix: `windowInsetsPadding(WindowInsets.safeDrawing)` in `AppShell.kt` (status/navigation bars, display cutout, keyboard). Unverified on device by me.

**Runtime crash on launch (2026-10-31): `VerifyError ... StringsKt.<clinit>() failed to verify ... expected 10 argument registers, method signature has 11 or more` (classes7.dex).** Cause: `Strings` was a `data class` with 256 constructor parameters and `val EnglishStrings = Strings()` runs in the file-level static initializer; the Kotlin compiler emits a synthetic default-constructor call with ~265 arguments there, D8 encodes that invoke wrongly and the Android verifier rejects the class when `AppRoot` first touches `LocalStrings`. Fix: `Strings` is now `@Immutable open class Strings { open val x: T = ... }` (same 256 property names, same order, so no call site changes; nothing used `copy()` or destructuring). Future languages subclass it and override only what differs. Rule: never put hundreds of strings in a constructor. Files: `presentation/strings/Strings.kt` only. **Not compiled or run by the assistant (no Gradle/kotlinc here)**: owner to Clean Project, rebuild and launch; structural check done (property names/order identical to the old constructor, brackets balanced).

**Mission 1 (2026-10-27, branch `mission-1-settings-gear-topbar`; first version tested by the owner on Android and reported as looking good; the Material-icon dependency change below is not yet synced or built):** top bar now has only logo/name + profile avatar; Settings moved to a gear icon at the top right of the Profile header (`SubScreen(actions = ...)`); new `NixIcon.Gear`, rendered by `NixIconView` with the official Material `Icons.Filled.Settings` (new dependency `org.jetbrains.compose.material:material-icons-core:1.7.3` in `gradle/libs.versions.toml` + `shared/build.gradle.kts`; the version was chosen from memory and could not be resolved offline, so the first Gradle sync is the check); the full-width "Settings" button at the bottom of Profile was removed (it would duplicate the gear); `NixIcon.Sliders` and its draw branch were removed (no remaining uses). Files: `AppShell.kt`, `ProfileScreen.kt`, `NixIcons.kt`. The Material-icon change is not compiled, synced or run by the assistant (no Gradle/network here). Owner to Gradle-sync, then re-run `./gradlew :androidApp:assembleDebug` and `./gradlew :shared:testAndroidHostTest`, then check on device: top bar, gear at 42 dp, Settings opens, back returns to Profile, light and dark themes.

## What is left (priority order)

Android is done and owner-tested. The owner's remaining work is items 0-4; the rest is backlog.

0. **Move to Firebase + Cloudflare (owner decision 2026-11-05), in order:** (a) Firebase sign-in, done on `feat/firebase-auth`, needs a phone test; (b) Firestore sync, designed (see "Firestore sync design"), not built, sync is paused until then; (c) Notion through a Cloudflare Worker: built, deployed and connected to real Notion on the owner's phone (`feat/notion-worker`, 2026-11-11, see "Notion Worker"); (d) the AI coach Worker (item 2); (e) payments for more than about 20 coach messages a day.
0b. **Owner's UI requests (2026-11-08):** items 1-4 (logo buttons, the stacked sign-in screens bug, Profile, Settings) are done on `feat/ui-polish`, see "UI polish". (5) the emails: the branded link page is built (`feat/auth-action-page`, see "Branded email link page"); left: deploy it and set the action URL, set sender name / subject / reply-to in Templates, and later a custom domain (SPF/DKIM).
1. **Fine-tune the UI** (spacing, typography, animations, small screens, light theme, contrast).
2. **AI coach:** built on `feat/ai-coach` (see "AI coach and voice notes"). Left: try it signed in on a phone (real AI answer, a real recording, the review-then-add flow), and the owner adds the API keys.
3. **Bad-habit knowledge + free-text understanding:** extend `HabitKnowledgeBase` with curated info for many more habits (effects, withdrawal, recovery timeline, triggers, tips) and make habit recognition robust to however the user typed the name (normalisation, synonyms, typos/fuzzy match, multi-word and multi-language input; fall back to a generic profile and, once the AI exists, to the AI). Use it to personalise the card, analysis screen, coach and milestones. Add unit tests for the matcher.
4. **iOS (approved, unrestricted):** (a) on a Mac run `:shared:linkDebugFrameworkIosSimulatorArm64` and build/run `iosApp` in Xcode, fix errors; (b) implement `NotificationScheduler` + `NotificationPermissionGateway` with `UNUserNotificationCenter` in `iosMain` (cap at 64 pending requests); (c) check status-bar style (`SystemBars.ios.kt`), safe areas and keyboard on a real iPhone; (d) run `:shared:iosSimulatorArm64Test`; (d2) iOS widgets (WidgetKit + App Group; none exist yet, Android widgets are Android-only); (e) before TestFlight: signing team, `Info.plist` strings (bundle id and the app icon are done; check the icon on a device).

**Backlog (not blocking):** commit `shared/schemas/**/2.json`; accessibility labels; store readiness (versioning, signing, privacy policy, Play Data-safety form); Arabic/RTL + translated coach content; more tests (use cases, ViewModels with fakes, DAO, UI); edit/delete individual relapses, undo, good-habit reminders, backup/export. (Android widgets: Round 2 - Agent 5; iOS widgets still open.)

## Known simplifications / risks

- `MIGRATION_1_2` SQL is hand-written; if Room reports "Migration didn't properly handle", compare with the generated v2 schema JSON.
- ViewModels are Activity-scoped (shared across screens); the nav stack resets after process death.
- Daily-check-in and milestone alarms are re-planned whenever the app is open; if the app is not opened for 14 days daily check-ins stop.
- DST edge cases in `DayCalculator.startOfDayMillis` use a two-step offset guess.
- Coach replies are keyword rules in English; health text is general information, not medical advice.
- The sandbox that wrote the merge could not run Gradle; Android is owner-tested and working; every iOS path is still unverified.
- Google's "app not registered" answer is recognised by the text `UNREGISTERED_ON_API_CONSOLE` in the exception message (Google gives it no status code of its own). If Google changes that text, the app falls back to "Google access wasn't granted"; the `NixUraGoogleAuth` log line still shows the reason.
- iOS limits to remember: at most 64 pending local notifications; background alarms are not available like Android `AlarmManager`; a free Apple ID install expires after 7 days (TestFlight needs a paid developer account).

## Git

Branch `master`. The merge is **not committed** (many modified/new files). Suggested commits after the build passes: `feat: merge NixUra UI and add good habits, events, coach, settings`, then `docs: update project documentation`.


## Round 2 - Agent 1 (smart recognition)

**Built:** `domain/recognition/*` (normalizer, word matcher, keyword index, good-habit lexicon, polarity classifier, `HabitRecognizer`, `HabitNameHandoff`); `HabitKnowledgeBase` now merges catalogs by id and matches with typo tolerance (`match()` unchanged for callers, new `matchDetailed()`); hints in `BadHabitFormScreen` / `GoodHabitFormScreen` (switch-list banner, "Did you mean" chip, never blocks saving); `AppModules` registers `HabitRecognizer` and `HabitNameHandoff`; Strings section "Agent 1". Stub files `domain/coach/catalog/SubstanceCatalog.kt` and `BehaviorCatalog.kt` (empty) are placeholders for Agents 2/3.

**Files:** see `git show 7e7a315 --stat`. Tests: `commonTest/.../domain/recognition/*`, `domain/coach/HabitKnowledgeBaseTest.kt` (about 360 table cases, merge-by-id with fake catalogs, a 1,000-call timing check).

**Verification:** NOT compiled and NOT run with Gradle or kotlinc (neither was available in this environment). The matching logic was mirrored line by line in Python; all 362 category/polarity table cases passed in that mirror (which proves the algorithm and expectations, not the Kotlin). The Kotlin tests, the Compose changes and the merge step are **unverified**; run `:shared:testAndroidHostTest` and `:androidApp:assembleDebug`.

**Known risks:** compile errors are possible in unverified Kotlin; fuzzy matching can still collide with real words not in `HabitDictionary.commonWords` (add them there); Arabizi support was not built (stretch); the good-habit lexicon (~60 entries) is hand-written and will need growth; `HabitNameValidator` was left unchanged.

## Round 2 - Agent 2 (knowledge catalog A: substances, food and drink)

**Built:** `SubstanceCatalog.categories`, 20 curated habits with dense "what happens after N hours/days" timelines, many EN + Egyptian-Arabic keywords, craving tips and safety notes: cigarettes (`nicotine`), vaping, shisha, chewing tobacco/snus, coffee (`caffeine`), energy drinks, heavy tea, soda/sugary drinks, sugar in tea/coffee, sweets (`sugar`), fast food (`junkfood`), late-night eating, overeating, excess salt, fried food, `alcohol`, cannabis, tramadol/opioid painkillers, sleeping pills/sedatives, stimulants. The legacy ids `nicotine, caffeine, sugar, alcohol, junkfood` are re-declared (enriched) and rely on the merge-by-id rule in `HabitKnowledgeBase` (Agent 1). Data only: no UI, no Room, no dependency changes.

**Safety:** alcohol, painkillers, sleeping pills and stimulants always carry a `safetyNote` (alcohol, painkillers and sleeping pills warn against stopping suddenly). No dosing, tapering, sourcing or usage information anywhere.

**Files** (package `domain/coach/catalog`): `SubstanceCatalog.kt` (replaces Agent 1's empty stub), `SubstanceNicotine.kt`, `SubstanceDrinks.kt`, `SubstanceFood.kt`, `SubstanceDrugs.kt`; test `commonTest/.../domain/coach/catalog/SubstanceCatalogTest.kt` (17 integrity tests). Branch `agent-2-substance-catalog`, commit `9358cfe`; **not merged yet**.

**Verification:** the Kotlin and `SubstanceCatalogTest` were **NOT compiled or run** (no Gradle or kotlinc available): unverified. A Python script that parses the Kotlin source and applies the same rules as the test found no violations (unique slug ids, >= 8 keywords, no duplicate keywords within or across categories, >= 6 ascending milestones, 3-5 tips, safety notes, Arabic keywords, no dosing wording); that checks the data rules only, not compilation. Content: the nicotine early timeline and the cannabis withdrawal timeline were checked against NHS and NIDA-based sources (online, 2026-10-28). **Everything else is written from general knowledge and marked `// UNVERIFIED ... needs review` in the KDoc**; a clinician should review the alcohol, painkiller, sleeping-pill and stimulant text first.

**Known risks:** broad single-word keywords (`tea`, `salt`, `hash`, `meth`, `crack`) depend on word-boundary matching and on how Agent 1's matcher scores weak/generic keywords; the matcher has not been run against this catalog (table cases for the new keywords are not yet in Agent 1's tests); Arabic and Franco-Arabic keywords need native-speaker review; the `stimulants` category also lists ecstasy/MDMA keywords.

## Round 2 - Agent 3 (knowledge catalog B: behavioural, screen, mental and body-reflex habits)

**Built:** `BehaviorCatalog.categories`, 28 curated habits with dense "what happens after N hours/days" timelines (6 to 9 milestones each, first one at 20 min to 4 h), 15 to 28 EN + Egyptian-Arabic (some Franco-Arabic) keywords each, 4 craving tips and, where relevant, a safety note. Enriched legacy ids: `screens` (broad fallback), `nails` (nail biting only), `sleep` ("Staying up late"), `procrastination`, `spending` (impulse and online shopping). New ids: `socialmedia, doomscrolling, shortvideo, gaming, bingewatching, phonechecking, latenightphone, texting, oversleeping, overthinking, negativeselftalk, comparison, sitting, skinpicking, hairpulling, lipbiting, knucklecracking, teethgrinding, gambling, swearing, gossiping, anger, explicitcontent`. Data only: no UI, no Room, no dependency changes.

**Safety:** gambling, spending, explicit content, overthinking, negative self-talk, skin picking, hair pulling, anger, gaming, nails, lip biting, knuckle cracking, teeth grinding, sleep and oversleeping carry a `safetyNote` pointing to a doctor, counsellor, dentist or support service (overthinking, negative self-talk and gambling also mention the local emergency number or crisis line). No diagnosis, no shaming wording, no explicit text.

**Files** (package `domain/coach/catalog`): `BehaviorCatalog.kt` (replaces Agent 1's empty stub), `BehaviorScreens.kt`, `BehaviorSleepMind.kt`, `BehaviorBodyReflex.kt`, `BehaviorSocialMoney.kt`; test `commonTest/.../domain/coach/catalog/BehaviorCatalogTest.kt` (17 integrity tests). Branch `agent-3-behavior-catalog`, commit `b1af628`; **not merged yet**.

**Verification:** the Kotlin and `BehaviorCatalogTest` were **NOT compiled or run** (no Gradle or kotlinc available): unverified. A Python script that parses the Kotlin source and applies the same rules as the test found no violations (unique slug ids, >= 8 keywords, no duplicate keywords within or across the 28 categories, >= 6 ascending milestones, first milestone <= 4 h, >= 3 milestones in 48 h, 3-5 tips, safety notes present where required, Arabic keywords, no generic single-word keywords, safety notes never diagnose); that checks the data rules only, not compilation, and it did not compare against Agent 2's keywords (their source was not available). Content: the hair pulling and skin picking text (when to see a GP, CBT, diary, replacing the action) and the nail growth rate were checked against NHS/NIDirect pages online; **everything else is written from general knowledge and marked `// UNVERIFIED ... needs review` in the KDoc**. A clinician should review anger, gambling, explicit content, overthinking and negative self-talk first.

**Known risks:** `match("betting")` now resolves to `gambling` instead of `spending`, so `CoachEngineTest` line 41 (`assertEquals("spending", kb.match("Betting").id)`) must be updated (owned by Agent 4); keywords were not compared with Agent 2's list and the matcher has not been run against this catalog (a cross-catalog duplicate check script is listed in the merge notes); short or common keywords (`scroll`, `scrolling`, `insta`, `rage`, `gossip`, `trich`, `netflix`, `porn`) depend on word-boundary matching and on Agent 1's weak-keyword scoring; Arabic and Franco-Arabic keywords need native-speaker review; milestone text for behavioural habits is experience-based, not clinical measurement.

## Round 2 - Agent 4 (offline coach upgrade + "what happens if I stop for N hours/days")

**Built:** `DurationParser` (EN/AR/mixed durations: "6h", "half a day", "a day and a half", "2 days 3 hours", ranges (lower bound), Arabic words and digits, unit typos; rejects 0, negatives, > 10 years, seconds; returns the matched span), `StopTimelineExplainer` + `StopTimelineAnswer` (works with any category incl. `generic`; neutral wording; early-phase text before the first milestone; safety note always passed on in full), `CoachEngine` upgrade (new WHAT_HAPPENS intent incl. "how long until cravings stop" and Arabic; typo-tolerant intent matching through the private helper `domain/coach/CoachText.kt`; habit found by name, typo or category word; follow-ups like "and after a week?" via new `CoachSnapshot.recentUserTexts`, filled by `SendCoachMessageUseCase` from the existing repository, no interface change; small talk; reply variants by seed; sensitive habits (`explicitcontent`) shown by label, never by the typed words; crisis reply kept and extended with typo and extra phrases), UI: "What happens if I stop for..." explorer on the quit-habit analysis screen (chips 1h to 1mo, custom input, defaults to the live streak) and a quick-prompt chip on the coach screen that pre-fills the question. Strings in the `Agent 4` section of `Strings.kt`.

**Files:** `domain/coach/{DurationParser,StopTimelineExplainer,CoachText,CoachEngine}.kt`, `domain/usecase/CoachUseCases.kt`, `presentation/screen/{BadHabitDetailScreen,CoachScreen}.kt`, `presentation/strings/Strings.kt`; tests `DurationParserTest` (about 130 cases), `StopTimelineExplainerTest`, extended `CoachEngineTest` (also `Betting` now accepts `spending` or `gambling`). Branch `agent-4-coach-timeline`.

**Verification:** **nothing was compiled or run** (no Gradle, kotlinc or network in this session): all code and tests are **unverified**; expected values were traced by hand only. First thing to run: `./gradlew :shared:testAndroidHostTest`, then `:androidApp:assembleDebug` and open a quit habit.

**Known risks:** `CoachText` duplicates a little of Agent 1's matcher (unify later); engine tests that resolve a habit from words rely on `knowledge.matchDetailed` returning null for filler like "what happens if i stop for"; a bare "m" means minutes, month needs "mo"/"month"; ranges use the lower bound; the explorer text from the explainer is English domain text (not in `Strings`), like the existing coach replies; Arabic phrase lists need native review; follow-ups use only the last 6 user messages.

## Round 2 - Agent 5 (Android home-screen widgets + "Add to Home screen")

Branch `agent-5-widgets` (earlier commits e10193d, 0c3214a; the card redesign and pin feature are newer and not committed in the delivery zip).

**Built:** three resizable Android widgets. *Quit counter*, *Good habit quick log* ("+" / "-" record without opening the app) and *Events* (nearest upcoming or a chosen event, count-up after the date). Per-widget choice via `WidgetConfigActivity` (SharedPreferences, no Room change); taps open the habit / Events through `MainActivity` extras and the existing `Navigator` API. Numbers reuse `TrackingStateCalculator`, `GoodHabitStatsCalculator`, `StreakColorMapper`, `DayCalculator`. Follows the app theme.

**Card redesign (latest):** widgets now mirror `BadHabitCard`, `GoodHabitCard` and `EventCard` (same colors and corner radii, glyph badge, DAYS/HRS/MIN/SEC counter blocks, stage dots, longest streak, progress bar, 7-day strip, streak row, category/date/reminder pill). Drawn with white tintable shapes and vector icons copied from `NixIcons.kt`; layouts are generated by `tools/gen_widget_layouts.py` (11 layouts: bad/good/event x full/row/slim, a narrow good variant, and a message card). `WidgetLayoutPlanner` (pure, tested) chooses the variant from the widget size and which optional rows fit: titles are never hidden, nothing overlaps, counter numerals are sized in dp so they always fit the width. The Chronometer prints MM:SS in the first hour and H:MM:SS after, so the unit-label row follows it, and the refresh alarm also fires at that switch.

**Widget polish round (written, type-checked by hand, NOT compiled or run on a device):** quit card is centered, no category line, no stage dots/text, no chevron; habit names are bigger (quit 20/18/17 sp, good 20/18/17 sp, event 20/18/17 sp); the H:MM:SS clock has `letterSpacing=0.1` (planner `CLOCK_EM` 4.4 -> 5.2) and the event card puts the day counter closer to the clock (gap 6 dp instead of 12); the event date has no year (`formatDateTime(..., includeYear = false)`, app screens unchanged). Good card: `WidgetLayoutPlanner.estimateTitleLines` estimates the name wrapping so the badge is dropped first, then the buttons move under the name (`controlsBelow`, layout `widget_good_full_narrow`, also used for short narrow widgets), and the name gets 1-3 lines; the row layout (4x2-like) got a streak row (`showStreakRow`) that wins over the progress bar when height is scarce. Layouts regenerated with `tools/gen_widget_layouts.py` (it also deletes the old unused `widget_counter_*`, `widget_good_compact/wide` and `widget_dot`). The `widget_preview_*.png` images still show the old look.

**Widget fix round 2 (written, NOT compiled; layouts checked as well-formed XML):** (1) The earlier good-habit change (compact layouts, 88 dp minimum height) is undone: `widget_good_*` layouts, `widget_good_info.xml` and the good-habit renderer are back to the original. (2) Good-habit priority is now week strip (52) > day-streak row (28) > progress bar (18) in `goodFull` and in the stacked `goodSlim`. (3) Quit and good widgets use `TIGHT_PADDING = 8` instead of 16 (events keep 16), so a 2x2 quit widget keeps its "Clear for" line. (4) HRS/MIN/SEC centering: the ghost ":" text was narrower than the real in-context colon (about 11 px vs 27 px on a test phone), so HRS and MIN sat too far right. `WidgetRenderer.clockCellWidthsPx` now measures the cumulative advances of "H:MM:SS" with a Paint like the Chronometer's (bold, tnum, 0.1 em) and sets the empty ghosts' widths as padding. (5) Earlier in this round: events widget has no reminder count; the Chronometer always prints H:MM:SS (format `0:%s` in the first hour); quit labels are 6.5 sp; `nextChangeAtEpochMillis` also fires at the 10-hour mark. Tests updated: `WidgetLayoutPlannerTest`, `WidgetStateMapperTest`.

**"Add to Home screen":** button (`AddToHomeScreenButton`) on the quit-habit analysis screen, the good-habit analysis screen and the event edit screen. Uses the `WidgetPinner` port (`domain/widget`), implemented on Android by `AndroidWidgetPinner` with `AppWidgetManager.requestPinAppWidget`; the chosen habit/event is stored as a 3-minute "pending pin" and applied by `WidgetConfigActivity` (chooser skipped) or `WidgetPinReceiver`. The launcher owns the placement UI (page/position, resize and move afterwards); an app cannot place a widget silently. If the launcher does not support pinning the screen shows how to add it manually. No binding on iOS: the button is hidden.

**Technology decision:** classic `AppWidgetProvider` + `RemoteViews`, not Glance (no Maven access when written; could not be checked against AGP 9.1.1, compileSdk 37, Kotlin 2.4.20, Compose 1.12.1). Dependencies: `androidApp/build.gradle.kts` has `implementation(libs.compose.ui)` and `implementation(libs.kotlinx.coroutines.core)` (existing catalog entries); `libs.versions.toml` unchanged. Widget text is in the `widget*` members of `presentation/strings/Strings.kt` (the former `WidgetStrings` class was merged into it).

**Refresh strategy:** system `Chronometer` for the clock (no wake-ups); one inexact `AlarmManager.setAndAllowWhileIdle` alarm for the earliest of: counter day rollover, MM:SS/H:MM:SS switch, event passing, local midnight; a "+"/"-" tap redraws only the widgets of that habit (merged while one is drawing); 500 ms-debounced redraw of only the changed widget kinds on data change while the process lives (unchanged quick-log widgets skipped); re-render on boot, app update, time/date/time-zone change. Doze can delay the alarm by minutes.

**Files:** `domain/widget/*` (models, state mapper, nearest-event selector, refresh planner, layout planner, `WidgetPinner`), `domain/usecase/WidgetUseCases.kt`, `presentation/components/AddToHomeScreenButton.kt`, one added line in each of `BadHabitDetailScreen`, `GoodHabitDetailScreen`, `EventFormScreen`, `androidApp/.../widgets/*`, `res/layout/widget_*`, `res/drawable/{widget_*,ic_w_*}`, `res/drawable-nodpi/widget_preview_*`, `res/xml/widget_*_info.xml`, manifest, `MainActivity`, `NixUraApplication`, `PlatformModule.android.kt` (widget use cases), tests in `commonTest/.../domain/widget/` and `.../usecase/WidgetUseCasesTest.kt`, `tools/gen_widget_layouts.py`.

**Verification:** *Owner confirmed on a device (earlier version):* widget numbers and live clock, "+"/"-", choosing a habit or event. *Run by me:* 90 pure-logic tests compiled with plain `kotlinc` 2.2.20 (project uses 2.4.20) and run with a custom reflective runner, outside Gradle/JUnit: **90 passed** (removing the quick-log lock makes the double-tap test fail, checked). Widget Kotlin type-checks against `android.jar` API 34 with stubs for Koin, Compose Color, `ContextCompat`, the generated `R` (ids taken from the real resource files), `Navigator`, `StreakColorMapper`, `NixIcon`, formatting helpers; all XML is well-formed. **NOT run:** `:androidApp:assembleDebug` and `:shared:testAndroidHostTest` for the redesign, AAPT resource linking, the Compose button file (`AddToHomeScreenButton.kt`) and the three screen edits (not compiled), and everything on a device: card look and size behaviour, "Add to Home screen" with real launchers. **iOS widgets: not implemented.**

**Known risks:** the card look is built from tinted shapes via `setColorFilter` / `setImageAlpha` (standard RemoteViews methods, but not seen on a device); launcher behaviour for pinned widgets varies (some skip the config screen, handled by `WidgetPinReceiver`; some cannot pin); Chronometer behaviour in RemoteViews varies by launcher; `DATE_CHANGED` / `TIME_SET` may not reach manifest receivers on Android 8+ (also registered dynamically while the app runs); "+" is read-modify-write under a process-wide lock, so a simultaneous in-app write could in theory be lost; unit-label alignment under the Chronometer is approximate (three equal columns under H:MM:SS); the stage "dot" for the current stage is not larger than the others (RemoteViews cannot resize views before API 31).

**Manual QA:** see the widget checklist in README "Testing". Also: press "Add to Home screen" on each of the three screens and confirm the launcher dialog, the widget shows the right habit/event without a chooser, and it can be moved/resized; try an old or unsupported launcher and confirm the manual-instructions message.

## Wave 1 - Agent 1 (swipe navigation, droplet nav bar, reminder edit/remove)

**Built:** `HorizontalPager` over Home/Quit/Build/Events synced with `Navigator` (settled page only), `DropletNavBar` (draw-phase liquid indicator, haptics, reduced-motion fallback), reminder list with edit / remove + Undo / validation / permission notices in the event edit screen, `EventReminderEditor` + pure `ReminderRules`, `ReminderCapabilities` (notifications + exact alarms), exact alarms for event reminders when allowed. No Room change.

**Verification:** **nothing was compiled or run** (no Gradle, kotlinc, device or network). New unit tests in `commonTest` (`ReminderRulesTest`, `EventReminderEditorTest`, `ReminderPlanningTest`, `MainTabsTest`, `DropletMathTest`) are unverified. All iOS additions are unverified. Details, manual QA and owner decisions (Play exact-alarm policy): `docs/agents/agent-1-handoff.md`.

**Known risks:** pager + Crossfade transition and droplet look need a device; reminder edits in edit mode are saved immediately while other fields need "Save changes".

## Wave 1 - Agent 2 (accounts: backend, login, email OTP, password security)

**Built:** `/backend` (Fastify + PostgreSQL: register/verify/login/refresh/logout/reset/change/delete, Argon2id, hashed OTPs, rotating refresh tokens with reuse detection, rate limits, audit log), client auth (domain/data/presentation `auth`, Ktor, Keystore/Keychain token storage, first-launch gate with "Continue without an account", Settings > Account), `SECURITY.md`, `docs/legal/*`, in-app Privacy/Terms generated by `tools/gen_legal_text.py`. No Room change. Details: [agents/agent-2-handoff.md](agents/agent-2-handoff.md).

**Verification:** **Backend and Kotlin were not compiled or tested** (no network/Gradle/Docker here). Only the dependency-free backend modules (password policy, breach-check request shape, email templates) were executed and passed. Tests are written for the rest (backend 43, client 4 classes) but unrun.

**Known risks:** Ktor/serialization versions vs Kotlin 2.4.20; Compose autofill `ContentType` API; iOS Keychain casts; per-process rate limiter; legal texts are drafts.

## First real build of Wave 1 (2026-11-02, run on Windows)

**Ran:** backend `tsc` and `npm test`; `:shared:testAndroidHostTest`; `:androidApp:assembleDebug`.

**Results:** backend typecheck passes and **43/43 tests pass** (PGlite, no real Postgres or email provider). `:androidApp:assembleDebug` **passes**. `:shared:testAndroidHostTest`: **345/345 pass** after the test updates below. Not run: the app on a device, the backend against real Postgres, anything on iOS.

**Fixed:**
- `shared` did not compile: the comment text `docs/legal/*.md` in `AccountScreens.kt` opened a nested Kotlin comment.
- Backend could not start on any fresh database: `001_accounts.sql` created `schema_migrations`, which `migrate.ts` had already created.
- `ARGON2_TIME_COST=1` was accepted by config but rejected by argon2; the minimum is now 2.
- Emails with surrounding spaces got a 422 because validation ran before trimming.
- `trustProxy` type error in `app.ts`; behaviour is unchanged.
- An uncommitted copy of `androidApp/build.gradle.kts` had replaced the root `build.gradle.kts` in the owner's checkout, which caused "plugin is already on the classpath with an unknown version". Restored from git; not a repo change.

**Out-of-date tests updated to match the code (owner decision):** "Sugary drinks" gives `softdrinks`, "Energy drink" gives `energydrinks`, "Drinking" alone gives `generic` because it is too vague (so it gets no alcohol safety note unless the name says alcohol, beer, etc.), the next smoking milestone after 30 min is 1 h, and event widget padding is 8 dp.

**Removed:** `STRINGS_PASTE_THIS.txt` (leftover paste instructions).

**Owner phone test (2026-11-02):** the owner reports all Wave 1 features and the older features work on Android. Register, email code and login were not part of that test, because no server was running.

**Backend on real PostgreSQL 18 (2026-11-02, local):** migration applied; `/health`, register, login refused before verification, verify, login, wrong password refused, `/v1/me`, token refresh and refresh-replay rejection all behaved correctly over HTTP. The owner then tested sign-in from the app on a phone against this server and reports it works (2026-11-02). `npm run dev` and `npm run migrate` now read `backend/.env`.

**Decision (owner, 2026-11-02):** keep this Fastify + PostgreSQL backend rather than moving to Firebase or Supabase. Hosting is chosen later; development uses local PostgreSQL. Firebase may still be used for analytics and crash reports (Agent 6).

**Small UI changes (2026-11-02):** the password show/hide text is now an eye icon, and the Settings account row shows the signed-in email. Build and tests pass; not yet seen on a device.

**Landing and sign-in redesign (2026-11-02, branch `agent-3/cloud-sync`):** new `LandingScreen` replaces the Welcome screen, with the ash effect (`AshField`, `AshWord`), `AuraBackdrop` and a redesigned `AuthScaffold`. Sign-out and account deletion land on it. Guest mode stays, with a warning that data is not in the cloud and can be lost. Erase all data now deletes habits, events and chats, and keeps profile and settings. 352 tests pass, `installDebug` passed, `room_migration_check.py` passed; the look and the animation are **not yet confirmed on a device**, and the ash code on iOS is unverified.

The owner confirmed the landing and sign-in look on the phone (2026-11-03).

## Wave 2 - Agent 3 (cloud sync)

**Built:** push and pull endpoints, Room v3 (`MIGRATION_2_3`), `SyncEngine`, background sync on Android, sync status in Settings > Account, sign-out that uploads then clears the phone, Erase all data that also reaches the account. Details: [agents/agent-3-handoff.md](agents/agent-3-handoff.md).

**Verification:** backend 55/55, shared 369 tests, build and install pass, migration check passes, and the v2 to v3 migration ran on the owner's phone with real data (all rows kept). **Not yet tested on a device:** actual syncing, two devices, sign-out clearing, erase across devices. `RoomSyncLocalStore` has no automated test. Background sync not run. iOS not compiled.

**Owner test (2026-11-03):** the owner reports sign-in, sync and the rest of the Agent 3 test list work on their phone. A second real device and background sync are still not confirmed.

**Next:** the user-review work below. Real AI (Agent 4) moved to the very last item (owner decision, 2026-11-03).

**Windows note:** if `npm` prints nothing and exits 0, a 0-byte `C:\Windows\system32\npm` is shadowing it; call `C:\Program Files\nodejs\npm.cmd`.

**USB phone link:** `tools/phone_link.ps1` re-runs `adb reverse` whenever a phone connects, using `PORT` from `backend/.env`. Tested by removing the link while the phone stayed plugged in (restored within 6 s) and after a real reconnect of the phone. It must be running, and it does not start by itself after a laptop restart.

## User-review round (2026-11-03)

From a real user's review plus owner notes. No AI features.

**Built:**
- **Sign-in and guest flow:** "Continue as guest" on Landing, sign-in and create-account. The bug where a guest saw the previous session came from a session ending without a clean sign-out, which leaves that account's data on the phone. The guest path now detects it and offers Sign in or Start empty (`SessionManager.hasLeftoverAccountData`, `StartFreshAsGuestUseCase`).
- **Less friction:** the avatar opens an account sheet with one-tap sign-out, or sign-in for guests. Guests also get a banner on the dashboard.
- **Explanations:** Breaking free, Discipline and Momentum open a sheet with the rule and each habit's share (`ScoreCalculator.quitLines`, `disciplineLines`). Streaks and stat tiles respond to taps and explain themselves.
- **Visuals:** gradient habit cards (`StreakColorMapper.cardGradient`; still derived, thresholds unchanged, text color stays readable), green fill on good habits and calendar squares, completion bounce, iOS-style push and modal transitions, touch response everywhere, larger type scale, new dashboard.
- **Custom habits:** a "+ Write my own" pill on the good-habit form.
- **Coach:** one-line first message with highlighted numbers and a welcome card. Separate chats with a history (Room v4, `MIGRATION_3_4`), on the phone only (owner decision).
- **Starter guide:** replaces the old first-launch onboarding, once per device, replay from Settings. Existing users see it once.
- **Investor document:** [FEATURES.md](FEATURES.md).
- **Removed as dead after this work:** `OnboardingScreen`, `MomentumBars`, `weekBars`, `dayCompletion`, and their strings.

**Verification (2026-11-03):**
- Passed: all `:shared:testAndroidHostTest` tests, including new score-line and card-gradient tests; `:androidApp:assembleDebug`; and `tools/room_migration_check.py`.
- On the owner's phone, v3 to v4 kept every row (11 habits, 11 habit events, 5 good habits, 13 logs, 3 events), with no crash.
- Seen working on screen: Landing with "Continue as guest", the guest warning, the starter guide's first three steps on the phone, and the dashboard rings.
- Fixed because of what that testing showed: a cut-off dialog button, dark status-bar icons on the dark theme (now forced at start and re-applied once the window is attached), the guide's dimming not covering the system bars, and the guide asking for a name it already had.
- After reconnecting, the USB phone link came back by itself.
- Second phone pass (2026-11-03): the whole starter guide (8 steps, no name prompt when the name is known), the account sheet, all three score sheets, stat-tile info sheets, gradient quit cards and detail hero, green good-habit fill, push transitions, coach welcome, a coach reply and chat history all work.
- Fixed from that pass:
  - The habit detail's big counter cut off the seconds at 10+ days. `CounterBlocks` now shrinks the digits to fit.
  - Secondary text on green good-habit cards was plum, so it read pink; it is now dimmed ink.
  - Greetings used the full name and wrapped. The dashboard and the coach now use the first name.
  - The guide's bottom-bar spotlight showed a strip of card; `DropletNavBar` now measures the visible pill.
  - Tests and build pass after these fixes, and they were seen fixed on the phone.
- **Not yet seen on a screen:** the light theme, the "+ Write my own" pill, the new-chat button and chat delete.

**Known gaps:** (widgets now match the cards, see Round 3.) The second-device first-sync progress display from Agent 3 is still open.


## Round 3, tasks 1-5 (2026-11-03)

Owner brief: remove the Profile gear, legal links in one row, water fill, widget parity, long-press delete with undo, money saved, Notion/Google Calendar.

**Built:**
- **Profile:** the gear icon is gone; Settings is reached from the avatar's account sheet. This reverses Mission 1's gear, at the owner's request.
- **Account:** Privacy Policy · Terms of Use sit in one centered row (`FlowRow`); at large font sizes the second link wraps instead of clipping.
- **Water fill:** `GoodHabitFillStyleDetector` (`domain/recognition`) recognises water habits with the same matcher as the forms, so typos, synonyms and Arabic work. `GoodHabitStatsCalculator.fillLevel` gives the level (count / target, capped). The reusable `Modifier.liquidFill` (`components/LiquidFill.kt`) rises with a spring and a short splash, keeps a gentle wave while partly full, sweeps a light glint on reaching full and drains on minus or the daily reset. Animation is read only at draw time; with "remove animations" on, the level jumps. It is used on the Build card, the dashboard row and the detail card. Colors: `NixColors.water` / `waterDeep`.
- **Widgets:** the quit widget paints the same diagonal gradient and corner glow as the in-app card. The good-habit widget uses `goodFillColors`, shared with the app, so text, buttons, week squares and streak follow the fill. Water habits get a still picture of the water level, redrawn on every count change (`WidgetCardPainter`). Widgets cannot animate, so the level changes in steps. Widget ↔ app updates already went through Room plus `ObserveWidgetDataChangesUseCase`.
- **Long-press delete:** good habit, quit habit and event cards (lists and dashboard) open a sheet → confirmation naming the item → "“X” deleted · Undo" for 5 s (`PendingDeletions`, an app-wide singleton). The real delete runs only after the undo window (`DeleteItemUseCase`): a habit is marked deleted together with all its history rows (relapses / logged days), an event together with its reminders. Sync carries the delete to the account; reminders and widgets follow the data. If the app is killed inside the window, nothing is deleted.

**Verification:** `:shared:testAndroidHostTest` passes (new `GoodHabitFillStyleTest`, `PendingDeletionsTest`); `:androidApp:assembleDebug` passes, with no new warnings in touched files. On the Pixel 9 emulator, seen working: water rising at 4/10 and full at 10/10; Build card and detail card; long-press → sheet → confirm → Undo bar; undo inside the window keeps the habit; the water widget at 5/8 and at 8/8 after tapping + on the widget.

**Owner decision applied (2026-11-03):** the trash buttons on both habit detail screens and an event's Delete button now use the same delete flow as long-press (a confirmation naming the item, a real delete, 5 s Undo). The archive action is no longer used from the UI. Removed as now unused: `ArchiveHabitUseCase`, `ArchiveGoodHabitUseCase`, `DeleteEventUseCase`, their view-model functions and the old remove/delete strings. The repository `archive` methods stay, because sync and existing archived rows use them. Seen on the emulator: trash → "Delete “Smoking”?" → back to Home with "deleted · Undo" (Undo on this path was tapped after the window on the slow emulator; it is the same code that passed on the lists). Still open: the good-habit form's label reads "What do you want to stop?" (a quit-habit text). The widget picker preview images are static and still show the old flat style.

## Round 3, task 7: money-saved tracker (2026-11-03)

- **Domain:** `domain/money` holds `HabitCost`, `CostUnit`, `CountableHabits`, `MoneySavedCalculator` and `Currencies`. `CountableHabits` decides which quit habits can be counted and priced, using the habit matcher: cigarettes, vaping, pouches, shisha, soft and energy drinks, coffee, tea, alcohol, fast food. Procrastination and social media get no tracker. Savings follow the streak exactly: a relapse starts them again. The default currency is the phone's locale currency when it is in the list (16 currencies), otherwise EGP.
- **Data:** Room **v5** (`MIGRATION_4_5`, additive) adds the `cost_*` columns on `habits`. The same migration adds `source`, `external_id`, `external_updated_at` and `all_day` on `events` (for task 6), plus a unique (`source`, `external_id`) index. The cost and the event source fields travel in the sync payloads; they are optional, so older app versions ignore them.
- **UI:** an optional "Money saved" section on the quit-habit form (create and edit). Cigarettes can be counted per cigarette or per pack, with the pack size. The card shows a compact "EGP 700.02 saved · 140 cigarettes not smoked" line. The detail screen shows the live total, units avoided, daily cost, a bar per clean streak (from the second streak on) and an Edit button. The large quit widget shows the saved line in whole units; it is redrawn when the next whole unit is reached, at most every 15 minutes.
- **Verified:** `MoneySavedCalculatorTest`, `CostInputTest`, all `:shared:testAndroidHostTest`, `assembleDebug`, and `tools/room_migration_check.py` (ALL OK, v4→v5 defaults, import dedupe index). The emulator upgraded a real v4 database to v5. On the emulator: form → card shows EGP 700.02 after 7 days at EGP 100/day; the detail section is correct.
- **Fixed while testing:** the pack size was pre-filled with 1 instead of 20, because the habit was not recognised yet. The good-habit list now computes its rows off the main thread, and the habit catalog is warmed on a background thread at start (`warmUpInBackground`).
- **Not seen yet:** the money line on the quit widget; the per-streak chart (needs a relapse); the light theme.
- **Found, not changed (owner decision):** `tools/gen_widget_layouts.py` deletes resources it does not generate (`widget_counter_*`, `widget_good_compact/wide`, `widget_bg_round`, ...). I restored them after running it. Those 4 layouts look unused.

## Round 3, task 6: Google Calendar and Notion import (2026-11-03)

Agent 5's integration work, built from scratch (nothing existed in code before). Design and owner steps: README, "Linking calendars".

- **Domain** (`domain/integration`): models, `ImportPlanner`, `SyncIntegrationsUseCase` (needs a signed-in session, one run at a time, automatic runs at most every 15 min), `DisconnectIntegrationUseCase`, and the ports `GoogleAuthorizer`, `GoogleCalendarCatalog`, `NotionLink`, `CalendarSource`, `ImportedEventStore` and `IntegrationStateStore`.
  - The planner: one row per (`source`, `external_id`); an edit updates the row; a cancellation deletes it; a full read removes events missing at the source (inside the window only); a user's delete is respected unless the event is edited at the source afterwards; the window runs from yesterday to a year ahead.
- **Data** (`data/integration`):
  - Google Calendar v3 client (read-only): singleEvents, so recurring events are expanded; per-calendar sync tokens; a full re-sync on 410; all-day events become local midnight.
  - Notion client: goes through the backend; incremental by `last_edited_time`, plus a full read every 3 days.
  - Room store (imported text cleaned; reminders and category kept when an import updates the row) and a preference-backed link state (no tokens). `MaintenanceDao.clearAll` removes the link settings on sign-out.
- **Android:** `AndroidGoogleAuthorizer` (play-services-auth **21.3.0**, new dependency, Authorization API, scope `calendar.readonly`, no client id in the code). `MainActivity` hosts Google's consent screen and is now `singleTask`, with the `nixura://integrations` link. `SyncWorker` imports before the cloud sync, and the app imports on resume.
- **iOS:** Google is reported as not available (needs an iOS OAuth client and Google's iOS sign-in); Notion works through the server. **Unverified** (iOS is not built here).
- **UI:** Settings → Integrations (status, last synced, clear errors, calendar picker, Notion database and property picker with a date-property guess, sync now, disconnect with confirmation). Events show a Google or Notion badge. Imported events show "Imported from ..." with their title and date locked.
- **Backend:**
  - `migrations/003_integrations.sql` (`integration_links`, `oauth_states`); `src/integrations/notionService.ts` (OAuth with a single-use state bound to the user, query mapping, time zones via Intl, 429 retry, 401 → link dropped); `tokenCipher.ts` (AES-256-GCM).
  - Routes `/v1/integrations*`. New env vars are in `.env.example`. Migration applied to the local dev database.
- **Verified:** app `ImportPlannerTest` (7) and `SyncIntegrationsUseCaseTest` (8: import, source deletes, guests, revoked access, the interval, disconnect, date parsing, text cleaning, property guess); all `:shared:testAndroidHostTest`; `assembleDebug`; backend `npm run typecheck` and `npm test` (61 pass, 6 new: OAuth round trip, encryption at rest, single-use state, per-user isolation, revoked access, Notion date and time-zone mapping, cipher tampering).
- **Not verified (needs the owner):** a real Google sign-in and calendar fetch (needs the Google Cloud project and an Android OAuth client); a real Notion OAuth (needs the Notion public integration and an https redirect); the Integrations screen on a device (the emulator ran out of memory during the session, see below); background import in WorkManager.
- **Emulator note:** the Pixel 9 emulator runs with `hw.gpu.mode=software` and was swapping (3.5 of 4 GB used), so cold starts took 15-40 s and caused ANR dialogs while taps were queued. A main-thread sampling showed normal startup code, not a hang in the app. An A/B against the pre-round build gave the same frame skips. I did not change the AVD settings.

**Round 3 commits:** `cbd9e4d` (tasks 1-5), `1594791` (task 7), `647b7b1` + `fb8ff51` (task 6). Pushed to `origin/agent-3/cloud-sync` on 2026-11-03 (first push of this branch; no force).

**Phone check (2026-11-03, after round 3):** the owner's Android Studio checkout was still on `agent-2/accounts` (Room v3) while the phone held a v4 database from an earlier install, so the old build crashed with "A migration from 4 to 3 was required" (Room never downgrades). Not a code defect. Fix: fast-forwarded the owner's checkout to `agent-3/cloud-sync` (`ad107cf`) and installed it. On the phone the v4→v5 migration kept all data (user_version 5; 12 habits, 12 habit events, 5 good habits, 14 logs, 3 events) and the app starts. **Lesson:** after an agent installs a newer build, always build from the same branch in Android Studio.

## Google Calendar "access wasn't granted" (2026-11-04)

Owner report: Settings → Integrations → Google Calendar → Connect, pick an account, the picker closes and the app says "Google access wasn't granted."

- **Root cause (observed on the owner's phone, OPPO CPH2531, Android 15, Play services 26.42.31):** Google's server refuses the token because no Android OAuth client matches the app. Logcat, both taps:
  - `W Auth : [GetTokenResponseHandler] Server returned error: This android application is not registered to use OAuth2.0, please confirm the package name and SHA-1 certificate fingerprint match ...`
  - `W Auth.Api.Credentials: [AuthorizationChimeraActivity] Activity finished with error ... [status=UNREGISTERED_ON_API_CONSOLE]`
  - The first `authorize()` call succeeds and the consent screen opens, so the app never saw DEVELOPER_ERROR. The screen then closes with result code 0 and the old code turned that into Denied, discarding the reason. Test users and the scope were never reached.
- **Not code, the owner must do it:** create (or fix) the Android OAuth client in Google Cloud Console, README "What you need to do: Google Calendar", step 4. Package `com.example.reclaimapp` (now `com.adhamelgendy.nixura`, see "App id rename"), debug SHA-1 `9B:AA:D3:58:3F:F2:3A:E5:42:09:62:76:73:71:34:C8:FC:88:C3:F3` (checked with `apksigner` on the built APK and on the APK installed on the phone; same key as `~/.android/debug.keystore`).
- **Code changes:**
  - `AndroidGoogleAuthorizer` logs every failure as `Log.w` under the tag `NixUraGoogleAuth`: the step, Google's status code and name, the message and the consent screen's result code. Never the token or the account.
  - On a result other than RESULT_OK the authorizer still reads the result intent, because Google puts the failure status there.
  - New `GoogleAuthResult.Cancelled` (screen closed without data, or status CANCELED) with the notice `GOOGLE_CANCELLED` and the string `googleCancelled` ("Google Calendar wasn't connected. Tap Connect to try again."). Background syncs treat it like Denied.
  - `UNREGISTERED_ON_API_CONSOLE` (Google sends it as status 8, INTERNAL_ERROR, with the name only in the message) now maps to NotAvailable, so the app says "Google Calendar isn't set up in this build yet" instead of "wasn't granted".
  - `MainActivity` passes the whole `ActivityResult` (code and data) to the authorizer.
- **Verified:** `:shared:testAndroidHostTest` (408 tests, 0 failures) and `:androidApp:assembleDebug`. On the phone with the logging build: `W NixUraGoogleAuth: consent (result code 0) failed: status=8 (INTERNAL_ERROR) message=8: [8] Unknown error [status=UNREGISTERED_ON_API_CONSOLE].`
- **Then (same day):** the owner created the Google Cloud project and the Android client; Connect worked on the phone.

**Follow-up on the phone, same day: what to import, reconnect, categories**

- **Reconnect showed "Connected" with nothing to pick.** After Disconnect (which revokes the token), Google's services kept handing out the revoked cached token, the calendar list got 401 and the picker stayed empty without a message. Fix: `GoogleAuthorizer.forget(token)` (Android: `GoogleAuthUtil.clearToken`), called after revoke and on any 401; the list is asked for once more; if it still fails the link is not saved and the app says it could not sync.
- **A later reconnect spun and stopped:** Google's own services timed out (`getToken() -> NETWORK_ERROR`, "Waited 30 seconds", twice); the app showed "You're offline". Network, not app code.
- **Owner request: four entries instead of a calendar list** (`GoogleFeed`): Events (primary calendar, `eventTypes` default + fromGmail), Birthdays (primary, `eventTypes=birthday`), Tasks (new: Google Tasks API, scope `tasks.readonly`, tasks with a due date as all-day events, done or deleted tasks removed, read in full each sync; if the Tasks API is off the rest still imports) and Holidays for the user's country (`en.<cc>#holiday@group.v.calendar.google.com`, the country from the new `DeviceRegion` port: Android mobile network, then SIM, then region setting; iOS region setting; fallback: the holiday calendar the account follows; off by default). Other calendars are no longer listed.
- **Bug: an entry turned off never came back.** The importer's own removals (entry off, Disconnect) were stored like user deletes, which are remembered. Fix: such rows carry `REMOVED_BY_IMPORT` (-1) in `external_updated_at` and come back when listed again; Disconnect marks every row from the source this way (a new link starts fresh). No schema change.
- **Bug: the last entry turned off stayed.** With nothing picked the sync stopped as "not configured" and removed nothing. Now an empty selection is a full, empty read.
- **New items only arrived on "Sync now".** The app now imports every 2 minutes while it is open (`FOREGROUND_SYNC_EVERY_MILLIS`); background stays at 15 minutes. Google Tasks has no push.
- **Categories:** new `EventCategory.EVENT`, `BIRTHDAY`, `TASK`, `HOLIDAY` (added after `OTHER`, so stored values keep their meaning); imports set them per feed; a category the user picked is kept (the import only fills in rows still on Other). The event form lists Other last (`EventCategory.pickerOrder`). The chips got a hint: "Highlighted items are imported. Tap one to turn it on or off."
- **Notion "You're offline":** setup, not code. Debug builds use `nixuraDebugApiBaseUrl=http://localhost:8081` (owner's `~/.gradle/gradle.properties`); no backend runs there, `backend/.env` does not exist, and a USB phone also needs `adb reverse tcp:8081 tcp:8081`.
- **Verified:** `:shared:testAndroidHostTest` (417 tests, 0 failures; new `GoogleImportTest`, a planner test for rows the importer removed) and `:androidApp:assembleDebug`. On the owner's phone (owner-confirmed): the four entries import; turning entries off and on, and Disconnect + Connect, bring items back; turning all off removes everything; new tasks arrive without "Sync now"; Event, Birthday and Task categories.
- **Not verified:** the Holiday category and Other-last order (built and unit-tested; the phone was unplugged before install); the cancel message; iOS (`IosDeviceRegion` and the `GoogleAuthorizer.forget` stub are not compiled here; on a Mac run `:shared:compileKotlinIosSimulatorArm64`); background import in WorkManager.
- **Emulator note:** the Pixel_10_Pro AVD (Android 37, Play Store image) opened its window off screen, lost its adb link after a quick boot, and froze once on a cold boot with the host GPU. A cold boot with `-gpu swiftshader_indirect` worked; the test then moved to the owner's phone.

## Recovery timeline redesign (2026-11-04)

Owner request: make "How your body & mind recover" on the quit-habit detail screen a real timeline that is good to look at.

- **What changed** (`BadHabitDetailScreen.kt`, private `RecoveryTimeline`, `TimelineStep`, `TimelineNode`, `EarlierStepsToggle`; 9 strings in `Strings`): summary row ("9 of 13 reached" + overall bar); a vertical rail drawn with `drawBehind` (green for reached, filling green→accent toward the next step as time passes, grey ahead); 28 dp nodes (ticked green, pulsing accent ring for the next step, grey for later); each step has an "AFTER 3 DAYS" eyebrow and "Reached" or "in 5 days"; the next step sits in a tinted "Up next" panel with its own progress bar; only the last 2 reached steps show, the rest fold behind a "+N" node. The pulse is still when the phone reduces motion (`rememberReducedMotion`). No shared component changed.
- **Verified:** `:shared:testAndroidHostTest` (417 tests, 0 failures) and `:androidApp:assembleDebug`; on the emulator (Pixel_10_Pro, Android 37) with a smoking habit at 8 days: the rail, nodes, Up next panel and the fold open/close. An independent check of the change against its checklist passed all 8 lines; its 4 findings (reduced motion, `key()` per step, "+N" through `Strings`, no card when a habit has no milestones) are fixed.
- **Not verified:** light theme, the owner's phone, iOS (not compiled here).

## App id rename (2026-11-05)

Owner decision: before registering the app with Firebase, replace the placeholder id `com.example.reclaimapp` with **`com.adhamelgendy.nixura`** everywhere, code packages included.

- **What changed:** Android `applicationId` and `namespace` (`androidApp/build.gradle.kts`), the shared library namespace `com.adhamelgendy.nixura.shared`, every Kotlin package (all source sets moved from `com/example/reclaimapp/` to `com/adhamelgendy/nixura/` with `git mv`), the widget `android:configure` class names, ProGuard keep rules, `tools/gen_legal_text.py`, `tools/room_migration_check.py`, and the iOS `PRODUCT_BUNDLE_IDENTIFIER` (`com.adhamelgendy.nixura`; the template's `$(TEAM_ID)` suffix is gone so the id is fixed). No behaviour changed. The Room database name and schema are unchanged.
- **Verified:** clean `:androidApp:assembleDebug` and `:shared:testAndroidHostTest` (417 tests, 0 failures).
- **Not verified:** iOS (not compiled here). On a Mac run `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:iosSimulatorArm64Test`, then build `iosApp/iosApp.xcodeproj` in Xcode.
- **Owner must do:** phones see a new app, so uninstall the old `com.example.reclaimapp` build (its local data does not carry over). In Google Cloud Console create a new Android OAuth client for package `com.adhamelgendy.nixura` with the same debug SHA-1, or Google Calendar connect fails with `UNREGISTERED_ON_API_CONSOLE`; the old client can then be deleted. Register the Firebase Android app with the new package.

## Firebase accounts (2026-11-08, branch `feat/firebase-auth`)

Owner decision (2026-11-05): accounts move from the Node backend to Firebase Authentication (project `nixura`, Spark plan); sync moves to Firestore next; Notion and the AI coach move to Cloudflare Workers.

- **What changed:** `data/auth` calls Firebase Authentication's REST API from shared code (`FirebaseAuthApi`, `FirebaseSession` for the 1-hour ID token with single-flight refresh, `FirebaseAuthRepository`). Email + password: sign-up mails a **verification link**, and the account is only signed in once it was tapped (the "Check your email" screen checks every 4 s and on "I've confirmed it"); "Forgot password?" mails a **reset link** to Firebase's page. Google sign-in (Credential Manager) and Facebook Login on Android through the new `SocialSignIn` port; iOS offers email + password only. Removed: 6-digit codes, the Reset-password screen, Settings > Account > Devices and "sign out everywhere" (Firebase has no device list; changing the password still ends other sessions). Accounts without a password hide Change password and delete without one. Settings > Privacy has "Share anonymous usage stats" (Firebase Analytics, off by default via the manifest, per device, not synced). Facebook's auto events and advertising id are off; its SDK only starts when a client token is set. `google-services.json` is in `.gitignore`.
- **Cloud sync is paused** (`PausedSyncRemote` reports offline): the old server cannot check Firebase sign-ins. Changes stay queued; signing out warns that they were not uploaded. The Notion link still calls the old server and will fail until it moves to a Worker.
- **Verified:** `:androidApp:assembleDebug` and `:shared:testAndroidHostTest` (428 tests, 0 failures; 21 new for the Firebase flows, token refresh and error mapping). On the emulator (Pixel_10_Pro): the app starts, Login and Create account show "Continue with Google" under an "or" divider, and a reset request for a made-up address reached the Firebase project and showed "Check your email". An independent check of the screens found double error messages, both sign-in paths running at once, a carried-over social error, stale "code" wording, dead OTP UI and a divider read aloud as "or"; all fixed.
- **On the owner's phone (2026-11-08):** Google sign-in and Facebook sign-in **work** (owner-confirmed). First tries failed: Firebase answered `MISSING_REQUEST_URI` because the request JSON skipped default-valued fields (`requestUri`, `returnSecureToken`; this also affected email sign-up and sign-in); fixed with `FirebaseRequestJson` and a test. Facebook needed the `email` permission added to the Meta use case. Creating an account for an email that already had one (here: the Google account) used to pretend it worked and then showed "Your session ended"; it now says the email already has an account (`AuthErrorKind.EmailInUse`), since Firebase's sign-up reveals that anyway. Sign-in failures log Firebase's error code under the `NixUraSignIn` tag (never tokens or emails).
- **Also on the phone:** creating an account with a new email, tapping the verification link and being signed in by the "Check your email" screen works (owner test, no sign-in errors in the log).
- **Not verified:** password reset end to end, Analytics events arriving, iOS (not compiled here: run `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:iosSimulatorArm64Test` on a Mac, add `GoogleService-Info.plist`).
- **Owner must do:** add `nixuraFacebookClientToken=...` to `~/.gradle/gradle.properties` (Meta > App settings > Advanced > Client token); add Facebook testers under App roles while the Meta app is unpublished; register a release SHA-1 (Firebase) and key hash (Meta) before publishing.
- **Known gaps:** NixButton drops its label while loading and NixSwitch has no toggle role for screen readers (older, app-wide). `DeviceInfoProvider` and `HttpSyncRemote` are unused until the Firestore step replaces them.

## Firestore sync (built 2026-11-14, branch `claude/feat-firestore-sync-fd06bf`)

Built to the design below, with these changes found while building:

- **Code:** `data/sync/FirestoreSyncRemote.kt` (REST from shared code, no Firebase SDK; Firebase ID token through `AuthorizedApi` with its own transport to `firestore.googleapis.com`), `FirestoreSyncMapping.kt` (records to documents and back, pull query, cursor), `FirestoreFormat.kt` (JSON to Firestore values, RFC 3339 times). `di/AuthModule.kt` binds `SyncRemote` to it; `FirebaseConfig.projectId` comes from `google-services.json` (Android, `project_id`) or `GoogleService-Info.plist` (iOS, `PROJECT_ID`). `HttpSyncRemote` (old Node server) was removed; `PausedSyncRemote` stays as the one-line rollback (with `CloudSync.AVAILABLE = false`).
- **Writes use `commit`, not `batchWrite`:** Firestore refuses `batchWrite` for user tokens ("Batch writes require admin authentication", seen on the emulator). A commit is all or nothing, so when the rules refuse it the app splits it in halves until it finds the refused items and saves the rest (normally one request). One write per document per commit; two changed days of one month go in two rounds.
- **Good-habit months:** each write changes one day and names it in `lastDay`, so the rules can compare that day's `updatedAt` with the stored one (rules cannot loop over a map).
- **Deletes:** the document keeps `type`, `id`, `updatedAt`, `deleted` and an empty `data`. `RoomSyncLocalStore` now applies a delete marker without reading content (finds the row by `sync_id`, marks it deleted if the marker wins).
- **Refused edit with the cursor already past it (fixed in `SyncEngine`):** a phone that pulled the newer version and was then edited with a clock running behind used to keep its own version (the old engine only re-pulled from the cursor). `SyncRemote.fetch` now reads the refused items directly (`batchGet`) and applies them.
- **Clocks:** the server's clock is learned from each pull's `readTime`; device times ahead of it are lowered before writing, and the rules allow at most 15 minutes ahead.
- **Pull cursor:** server time + document name; after the last page it never goes past the server's read time minus 10 s, so a write landing during the query is read again next time (applying twice changes nothing). An idle sync is 1 read once that window has passed.
- **Account deletion:** deletes the user's sync documents first (`deleteEverything`), then the Notion link, then the account. If offline or partial, leftovers stay (sweep later from the Worker).
- **Files:** `firestore.rules`, `firestore.indexes.json` (`data`, `days`, `id`, `updatedAt`, `deleted`, `habitId`, `month`, `lastDay` not indexed), `firebase.json` (firestore section; emulator port 8085 because 8080 is taken on the owner's PC), `tools/firestore-rules-test/rules.test.mjs`.
- **Deploy (done 2026-11-14 with the owner's OK):** `firebase deploy --only firestore:rules,firestore:indexes --project nixura`.
- **Verified:** `:shared:testAndroidHostTest` (520 tests, 0 failures; new `FirestoreSyncMappingTest`, and `FirestoreSyncRemoteTest` running `SyncEngine` on two phones against an in-memory Firestore with the rules' checks: everything comes back on another phone with `weeklyTarget`, other users unreachable, older edits lose, one stale item does not block the rest, refused edits fetched past the cursor, two days of a month kept, deletes keep no content, quota (429) counts as offline, guests make no calls, idle sync reads nothing, account deletion, fast clocks lowered); the rules on the Firestore emulator with the app's REST requests (8 of 8: `firebase emulators:exec --only firestore --project demo-nixura "node --test tools/firestore-rules-test/rules.test.mjs"`, needs Java 21); `:androidApp:assembleDebug`. **On the owner's phone (2026-11-14):** "Sync now" says synced, then sign-out and sign-in brought back quit habits, good habits (weekly goal included), logs and events.
- **Not verified:** a second phone or a reinstall; background sync (WorkManager) against Firestore; the account-deletion clean-up on the real project; quota behaviour on the real project; iOS (not compiled here). On a Mac: `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:iosSimulatorArm64Test :shared:linkDebugFrameworkIosSimulatorArm64`, add `GoogleService-Info.plist` (it carries `PROJECT_ID`), then build `iosApp/iosApp.xcodeproj` and tap Sync now.
- **Known risks:** a write the rules refuse for a reason other than age (a bug, a field over the limits) is treated like a stale write and dropped from the queue; the phone keeps its copy but the cloud lacks it. Rules cap fields by count, not by bytes (Firestore's own limit is 1 MiB a document). Another session installing its own build on the phone replaces this one (seen once during the test).

## Firestore sync design (agreed 2026-11-08)

Owner answers: servers (the AI coach Worker, a future dashboard) will read the data, so it is stored as readable fields; 500 to 1,000 daily users, stay on Spark as long as possible without lowering quality.

- **Layout:** `users/{uid}/sync/{type~id}` with `type`, `updatedAt` (device edit time, decides the winner), `serverTime` (set by Firestore, the pull cursor with the document name as tie-break), `deleted`, and `data` (the item's fields). One query per pull, so an idle sync costs 1 read.
- **Good-habit days are grouped by month** (`goodlog~{habitId}~yyyy-MM`, one field per day with its own timestamp): 12 documents a year per habit instead of 365. This keeps storage near 0.2 MB per user per year (one document per day would fill Spark's 1 GiB in under a year at 1,000 users).
- **Security rules:** a user reaches only `users/{uid}`; an older `updatedAt` cannot overwrite a newer one; timestamps far in the future are refused; `serverTime` must equal the request time; items are capped at 8 KB.
- **Writes** use non-atomic `batchWrite`, so a refused stale item does not block the rest (the same as the old server's per-item "applied").
- **Indexes:** `data` is exempt from indexing; only `type` and `serverTime` are indexed.
- **Deletes** keep a small marker with the content removed. Deleting an account deletes its documents first, then the account; leftovers can be swept later by the Worker.
- **Quota exhausted:** Firestore refuses until midnight Pacific; the app treats it as offline and keeps every change.
- **Budget at 1,000 daily users:** about 30k reads and 15k writes a day (limits 50k / 20k).
- **Rollback:** the remote sits behind `SyncRemote`; switching back to `PausedSyncRemote` is one line, and rules keep a version history in the console.

## UI polish (2026-11-10, branch `feat/ui-polish`)

Owner requests after the Firebase sign-in test.

- **Stacked sign-in screens (bug):** the "Create account" / "Sign in" links pushed a new screen each time, so Back walked through every copy. `Navigator.switchTo` returns to the screen if it is already open and only pushes otherwise (2 tests in `NavigatorTest`).
- **Google and Facebook logo buttons:** two buttons side by side with the providers' own marks (`auth/SocialLogos.kt`, drawn from their published outlines and colours), shaped like the secondary button; the label is kept for screen readers.
- **Profile:** centered identity card, the two scores as tiles side by side, a "Totals" label over the four stat tiles, full-width empty-event card.
- **Settings:** five sections instead of eight (Account, Appearance, Notifications, Privacy and data, About); every row has an accent icon, a title and a muted hint.
- **Verified:** `:androidApp:assembleDebug` and `:shared:testAndroidHostTest` (431 tests, 0 failures); on the emulator (Pixel_10_Pro, dark theme, guest): the Login screen's logo buttons, Settings top to bottom, Profile with no data. An independent check of the screens passed tokens, the logo button, the Settings rows, Profile and `switchTo`; its 5 findings are fixed (the leftover-data dialog's "Sign in" still pushed; the disabled logo button did not dim like the secondary button; a score title could truncate; the Language and Replay rows had no hint; the Account row repeated its section label).
- **Not verified:** the owner's phone, light theme, Profile with real data and a long name, iOS (not compiled here).
- **Second pass (2026-11-10, owner feedback on the phone):** the account sheet comes back when you press Back from Profile or Settings opened from it (`Navigator.pushFromAccountSheet` / `takeAccountSheetReturn`, 2 tests); the sheet no longer has an Account row (it is in Settings); the Account screen is rebuilt in the Settings row style with sections (Cloud sync, Sign-in and security, Legal, Danger zone); buttons never cut their label (`NixButton` and `AuthGradientButton` wrap and grow; `ConfirmDialog` stacks its buttons when the labels are long, which fixes "Sign out anyway"). Verified: build, 433 tests, and on the emulator as a guest (sheet return, the guest Account screen). Not verified: the signed-in Account screen and the stacked dialog on a phone, light theme, iOS.
- **Still open from the same list:** the look of the verification and reset emails (Firebase > Authentication > Templates: sender name, subject, reply-to; later a custom domain and an action page on Firebase Hosting).

## Branded email link page (2026-11-10, branch `feat/auth-action-page`)

Owner request: the email links should open a NixUra page, not Firebase's grey one. Firebase locks the message text of these emails (anti-spam), so only the sender name, subject, reply-to and the link target can change.

- **What changed:** Firebase Hosting config (`firebase.json`, `.firebaserc`, project `nixura`) and `hosting/public/`: `auth/action.html` + `assets/auth-action.js` handle `verifyEmail`, `verifyAndChangeEmail`, `recoverEmail` and `resetPassword` with the Identity Toolkit REST API (password rules mirror `AuthValidation.kt`); a small home page, a 404 page, a favicon, and `assets/nixura.css` with the app's dark palette. No storage, no analytics, the one-time code is removed from the address bar, `continueUrl` is ignored, strict CSP and `Referrer-Policy: no-referrer`.
- **Verified:** served locally with `firebase serve`; every screen checked in a browser with faked Firebase answers (confirmed, expired link, no connection, password form: empty, too short, saving, saved; phone width; 404). The project's API key accepts calls from a web page (Firebase answered `INVALID_OOB_CODE` for a made-up code, not a key error).
- **Deployed (2026-11-11):** live at `https://nixura.web.app/auth/action`; the live page returns its CSP, `no-store` and `no-referrer` headers, and its request reaches the Identity Toolkit (not blocked by the CSP).
- **Blocked (2026-11-11):** the console cannot save the action URL. The request `PATCH identitytoolkit .../v2/projects/nixura/config` with `callbackUri` is refused with `400 EMAIL_TEMPLATE_UPDATE_NOT_ALLOWED`; the same error refuses a new subject. Only the sender name saves (now "NixUra" on the verification and reset emails; the subjects already read "... for NixUra" through the public-facing name). No Firebase documentation for this error was found; community answers point to anti-spam limits on template editing. So the emails still link to Firebase's own page and the hosted page is unused until one of: (a) custom SMTP (Templates > SMTP settings) or a custom domain, then retry; (b) send these emails from our own server (Admin SDK `generateEmailVerificationLink` / `generatePasswordResetLink` in the planned Cloudflare Worker, through an email service), which points the link at our page and frees the text; (c) ask Firebase support with the error code.
- **Not verified:** a real email link end to end.

**History cleanup (2026-11-03, owner request):** commits from `14810ff` onward were rewritten to remove assistant co-author lines and to carry the owner as author (Adham ELgendy). Code is byte-for-byte unchanged (same tree); commit IDs changed and the IDs above were updated. Force-pushed with lease to `master` and `agent-3/cloud-sync`. A local backup of the old history is kept as branch `backup/before-rewrite-2026-11-03`.

## Weekly good habits (2026-11-11, branch `feat/weekly-good-habits`)

Owner request: a good habit that is done a few days a week (e.g. medicine 3 times a week) must not lower the Discipline score on the days it is not due. Owner answers: any days (just a count), week = Sunday to Saturday, a day counts once, never punish early.

- **What changed:** `good_habits.weekly_target` (Room v6, `MIGRATION_5_6`, null = daily), `GoodHabit.weeklyTarget`, sync payload field (optional, old records stay daily). Rules in `domain/calculator/WeeklyGoalCalculator.kt` (14 tests): goal met = 100% (more never goes above); the current week is left out of the score while still reachable, counts done/goal once it cannot be reached; finished weeks count done/goal; the creation week's goal is ceil(goal x days left / 7). `ScoreCalculator` averages only habits that count (a lone new weekly habit gives no score; Profile then says weekly habits count once the goal is met). Stats: streaks and completed weeks in weeks, "this week" and "last 4 weeks" completion. UI: form "How often" (Every day / Days a week, stepper 1-7), card and Home row fill with the week's progress and show "N / M days this week", the strip shows Sunday to Saturday, a done day shows a tick and cannot go above 1 (also the widget and past-day edits). Coach and the daily check-in skip a weekly habit that is done today or whose week is met. Also fixed: the good-habit form's name field asked "What do you want to stop?" (now "What do you want to build?").
- **Verified:** `:shared:testAndroidHostTest` (447 tests, 0 failures) and `:androidApp:assembleDebug`; `tools/room_migration_check.py` (the two "SQL ERROR" lines about `$REMOVED_BY_IMPORT_SQL` are a checker limitation and also appear on master); on the emulator (Pixel_10_Pro) installed over an existing v5 install: the app opened (migration ran), a weekly habit was created on a Wednesday ("0 / 2 days this week"), two taps counted once with a tick, the detail screen showed weeks, days done, this week / last 4 weeks. An independent check of the screens found 7 points; fixed: the widget total said "times", the score tip wording, "Days per week" vs "Days a week", today shown as "Missed" in the day editor (now "Not done yet") and a dead "+" on a done weekly day. Left as they were: the Home row tick rule differs from the card for daily habits with a target above 1 (older), the month calendar starts on Monday while the weekly week starts on Sunday, the form heading style.
- **Not verified:** the home-screen widget with a weekly habit, switching an existing habit between daily and weekly on a device, light theme, iOS (not compiled here: `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:iosSimulatorArm64Test` on a Mac). The Firestore sync design must carry `weeklyTarget` in the good-habit document.

## Notion Worker (2026-11-11, branch `feat/notion-worker`)

Started on step (c) before (b), with the owner's go-ahead: the Notion Worker doesn't depend on Firestore.

- **What:** `workers/notion/`, a Cloudflare Worker (TypeScript, D1, Rate Limiting binding) with the same routes and answers as the Notion part of `backend/`. The app already sent Firebase ID tokens through `AuthorizedApi`, so only its address changed. The Worker checks each token with Google's public keys (`jose`).
- **Live:**
  - Address: `https://nixura-notion.nixura-notion-worker.workers.dev`, on the owner's Cloudflare account. The workers.dev subdomain `nixura-notion-worker` was picked by Wrangler on the first deploy and can be renamed in the dashboard; the app's address would then change too.
  - D1 database `nixura-notion` with migration `0001_notion.sql` applied.
  - Secret `INTEGRATION_TOKEN_KEY` set: 32 random bytes generated straight into Cloudflare, never printed.
  - Secrets `NOTION_CLIENT_ID` and `NOTION_CLIENT_SECRET` set on 2026-11-11 from the owner's Notion OAuth connection, with Redirect URI `https://nixura-notion.nixura-notion-worker.workers.dev/v1/integrations/notion/callback` (README, "What you need to do: Notion").
- **App:**
  - `NIXURA_API_BASE_URL` now defaults to the Worker in debug and release builds. The separate debug override `nixuraDebugApiBaseUrl` is removed: the owner's `~/.gradle/gradle.properties` line `nixuraDebugApiBaseUrl=http://localhost:8081` now does nothing and can be deleted.
  - iOS `Info.plist` and the iOS fallback also point at the Worker.
  - `FirebaseAuthRepository.deleteAccount` removes the Notion link once the password is confirmed and before Firebase deletes the account. The Worker can't learn about deleted Firebase accounts, unlike the old backend's `ON DELETE CASCADE`.
- **Verified:**
  - `npm test` in `workers/notion`: 10 tests, 0 failures. They are ported from the backend's Notion tests, plus Firebase token checks, input checks, limits and reading the backend's cipher format.
  - `npm run typecheck` is clean.
  - `:shared:testAndroidHostTest`: 434 tests, 0 failures, with a new test that deletion erases server data only after the password is checked.
  - `:androidApp:assembleDebug` OK; the generated `BuildConfig` has the Worker address.
  - Live checks with `curl`: `/health` answers `{"ok":true}`; signed-in routes without a valid token answer `401`; unknown routes answer `404`; the callback answers `503 integration_unavailable` until the Notion keys are set; `Cache-Control: no-store` and `nosniff` are present.
- **Verified on the owner's phone (2026-11-11):** the owner created the Notion OAuth connection "NixUra" and set `NOTION_CLIENT_ID` and `NOTION_CLIENT_SECRET`. A build of `feat/weekly-good-habits` pointed at the Worker was installed, and the owner connected Notion from Settings and reported it working. The live D1 database then held one `notion_links` row for the owner's workspace, which also proves a real Firebase ID token passes the Worker's check.
- **Not verified:**
  - Importing events after picking a database was reported by the owner, not checked row by row.
  - Disconnect, and the Notion cleanup on account deletion, against the live Worker.
  - iOS.
- **To do in Notion (owner):** the connection still had Update content, Insert content, Insert comments and "user information including email" ticked on 2026-11-11. NixUra only needs Read content and No user information.
- **Risks:**
  - The rate limits are counted per Cloudflare location, not globally.
  - A user deleted directly in the Firebase console keeps a Notion row until someone removes it by hand.
  - `backend/` still contains the old Notion code: remove it once the Worker is confirmed with real Notion.

## AI coach and voice notes (2026-11-11, branch `feat/ai-coach`)

Owner decisions this round: start the AI now (before Firestore sync); a chain of free AI services, not Workers AI alone; 10 messages and 2 voice notes per user per day for now, lower later with a paid plan; signed-in users only; voice notes show what was understood before adding; the coach sees habits and the next 30 days of events.

- **Worker** (`workers/notion/src/ai`, deployed to `https://nixura-notion.nixura-notion-worker.workers.dev`):
  - Routes `POST /v1/coach/chat`, `POST /v1/coach/voice`, `GET /v1/coach/quota`, all behind the Firebase sign-in check and a 12-a-minute limit per user.
  - Chain `AI_CHAIN` = gemini, groq, cloudflare, mistral, openrouter. A service without its key is skipped; a failure moves to the next; only the service name and status are logged.
  - Voice: Gemini hears the clip directly; otherwise Groq or Cloudflare Whisper turns it into text and any chat model picks out the items.
  - Daily limits in D1 `ai_usage` (migration `0002`), reserved in one statement and refunded when no AI answered.
  - Every model answer is cleaned: unknown action types dropped, names cut, dates and times checked, at most 8 items.
  - Keys set on 2026-11-11: `GEMINI_API_KEY`, `GROQ_API_KEY`, `OPENROUTER_API_KEY`. Not set: `MISTRAL_API_KEY`.
- **App:**
  - Real AI in the coach chat with offline fallback and a notice; consent sheet; "AI coach" switch in Settings.
  - Animated progress cards in the chat (also from the offline coach).
  - Voice notes: mic card on Home and mic button in the coach; review list; adds quit habits (counter starts now), good habits (daily or N days a week) and events (09:00 when no time was said, no reminders).
  - Room v7: `coach_messages.visuals` (additive `MIGRATION_6_7`).
  - HTTP timeout raised from 25 to 45 seconds (a voice note can take the chain that long).
  - Privacy text in the app names the AI services.
- **Verified:**
  - `npm test` in `workers/notion`: 17 tests, 0 failures; `npm run typecheck` clean.
  - `:shared:testAndroidHostTest`: 454 tests, 0 failures (new: the AI client's requests, answers and error cases; the offline card picker). `:androidApp:assembleDebug` OK.
  - `tools/room_migration_check.py`: only its two known `REMOVED_BY_IMPORT` complaints.
  - Emulator (Pixel_10_Pro), installed over a v6 app: the app opens (v6 → v7 ran); the Home mic card; the voice sheet's "needs an account" view; the coach's mic button and guest subtitle; an animated good-habit card under an offline reply.
  - Live Worker: deployed, `ai_usage` exists, the coach routes answer 401 without a sign-in.
- **Verified on the owner's phone (2026-11-11, owner-reported "both worked"):** AI chat and a voice note, signed in, with the Gemini, Groq and OpenRouter keys set (Mistral's console would not create a key; skipped). The Worker's log and `ai_usage` showed 4 chats and 1 voice note answered.
- **Found in that log and changed:** Gemini (`gemini-flash-latest`) failed every time (call errors and 503 "overloaded"), so the default is now `gemini-flash-lite-latest`; Groq answered 400 on some calls in JSON mode, so JSON mode is off for Groq (answers are parsed leniently anyway); the per-call chat timeout went from 9 to 11 seconds, and timeouts are now logged as 408. Re-tested by the owner right after: one chat and one voice note, both answered by Gemini with no fallback in the log.
- **Not verified:**
  - The daily limit being reached, and OpenRouter and Mistral as answering services (the chain never got that far).
  - The model names in `wrangler.jsonc` (`gemini-flash-latest`, `openai/gpt-oss-120b`, `mistral-small-latest`, `openrouter/free`, the two `@cf/...` models) against each provider: a wrong one just makes that service fail over to the next.
  - Arabic voice notes. iOS (shared code not compiled here; the recorder is a placeholder).
- **Risks:**
  - Free quotas are per app, not per user: with many users the chain ends at the offline coach more often.
  - Gemini's free tier terms (data use, no personal information, not for EU/UK/Switzerland users): fine for testing, to be settled before a public launch.
  - The consent is stored on the device only; the Worker cannot check it.

## To-do list (owner, 2026-11-11)

Not started; kept here so they are not lost.

1. **Polish pass over the whole app:** more motion, smoother transitions, small "hooks" that make coming back feel good (in a healthy way).
2. **Specialised habit cards**, like the water card with its water motion: one for prayers, one for smoking, and more ideas of that kind.
3. **Paid plan** for more AI messages and voice notes; then lower the free limits (for example 5 messages and 1 or 2 voice notes).
4. **An AI model that runs on the phone** (free, private, offline); needs a large download and a recent phone.
5. **Voice notes on iOS** (`AVAudioRecorder` + `NSMicrophoneUsageDescription`).
