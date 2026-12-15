# NixUra — Project Context

Canonical product and architecture reference. **Authoritative detail:** [PHASE2_ARCHITECTURE.md](PHASE2_ARCHITECTURE.md). **Current state:** [DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md).

## 1. Product

**NixUra** (user-facing) — help users quit or reduce unwanted habits by tracking time since last occurrence, visualizing progress, and (later) AI coaching. Name evokes removing negative patterns and reclaiming control.

**Name:** NixUra everywhere (Gradle project `NixUra`, launcher label, iOS app name). **App id:** `com.adhamelgendy.nixura` for the Android applicationId, the Kotlin packages and the iOS bundle id (owner decision 2026-11-05, replacing `com.example.reclaimapp`). It must not change after publishing. Modules stay `:androidApp` / `:shared`.

## 2. Problem & experience

Users need persistent, honest progress (not a fragile timer), relapse support without shame erasure, and a premium, warm UI. MVP focuses on reliable offline quit tracking with a distinctive visual identity.

## 3. MVP scope

**In:** multi-habit model (UI may emphasize one habit), onboarding (later), dashboard timer, relapse logging, history edit/delete, archive habit, NixUra design system, streak-based habit-card colors.

**Deferred:** AI coach, backend, accounts, cloud sync, reduction goals UX, event tags, notifications/milestones infrastructure, `CoachRepository` stubs.

## 4. Confirmed product decisions

- Android and iOS are both target platforms. Android was built first and runs; iOS is approved work (bring-up + notifications), not yet built or run.
- Offline-first; no accounts in tracking MVP.
- Event history = source of truth.
- Relapse resets **active** period only; history + longest streak remain.
- Tracking start: now or backdated last occurrence (`TRACKING_START` vs `RELAPSE`).
- Continuous elapsed active streak.
- Transactional habit + initial START creation.
- Palette applies **app-wide**; habit-card background additionally follows active streak.

## 5. Palette & design principles

| Token | Hex |
|-------|-----|
| Navy | `#1D1A39` |
| Purple | `#451952` |
| Plum | `#862549` |
| Rose | `#AE445A` |
| Orange | `#F39F5A` |
| Blush | `#E8BCB9` |

**App icon (owner decision 2026-11-14):** the official icon is the owner's artwork of a purple chain broken by a glowing gold "i" on a dark purple square. Android uses it as an adaptive icon (artwork in `mipmap-*/ic_launcher_foreground.png`, backdrop `@color/ic_launcher_background` `#110721`), plus legacy square/round PNGs and a 512 px Play Store icon (`androidApp/src/main/ic_launcher-playstore.png`); iOS uses `AppIcon.appiconset/app-icon-1024.png`. Inside the app there is no logo tile: the welcome screen, sign-in, the top bar and Settings > About show only the name "NixUra" (owner decision 2026-11-14). README screenshots live in `docs/screenshots/`, the README icon and hero banner in `docs/assets/`.

Premium, warm, hierarchical; not minimal-empty; not cluttered. Semantic tokens for surfaces, actions, text, states. Error color exception documented in theme (not from palette).

## 6. Habit-card streak colors

- Derived from **active streak duration** via `StreakColorMapper` (presentation).
- Six-stop progression dark → light; provisional thresholds 1d, 3d, 7d, 14d, 30d (configurable).
- Deterministic; survives recompute after edits; resets visually on relapse.
- Text + stage indicator — not color alone. The stage marker shows the next milestone and the time left (`domain/calculator/MilestoneCalculator`: 1/3/7/14/30/60/90/180/365 days, then yearly).
- On-card text (2026-11-14): `prefersLightContentOnCard()` picks light (`CardInkLight` #FFF7F5) or dark (navy) ink by WCAG contrast, not a brightness cut-off; `cardInk()` gives primary + muted (86% / 80%). Tested in `CardInkContrastTest` (primary ≥ 3.9:1, about the best two inks can do on a mid-tone card; muted ≥ 3:1).
- Quit-card actions (2026-11-14), shared by Home and the Quit tab in `screen/QuitCardActions.kt`: the long-press sheet (`DeleteFlow.open` now takes extra `SheetAction`s) offers I slipped / Edit habit / Delete, also reachable from a visible ⋯ button (`NixIcon.More`); "Craving?" calls `CoachViewModel.onCraving(habitId, text)` (picks the habit, sends the message) and selects the Coach tab. The coach view model is one instance per activity, so the Coach tab shows that chat.
- Quit tab stat card (2026-12-12): "Clear time, all habits" + "Longest: <habit>" + Saved (or "Quitting N"), from `presentation/habits/QuitListSummary` (money summed in minor units so it matches the cards). The quit card's subtitle is the next milestone; the stage dots are gone. Quit tab cards reorder by long-press + drag (`ReorderableColumn` → `HabitsViewModel.onReorder`); `BadHabitCard(onMore)` keeps ⋯ on the options. The quit form flags a habit already tracked (`duplicateQuitHabit`) and asks before Back drops a typed name: `Navigator.setBackGuard` / `clearBackGuard` + `userBack()` (shared with the Build form; system back and the header arrow; `back()` after a save skips it).

## 7. Technical architecture

KMP + Compose Multiplatform + Koin + Room KMP (Phase 4, after compatibility gate). **Clean Architecture** in `:shared`, with **MVVM** in the presentation layer:

- **View:** Compose screens/components render state and forward user events.
- **ViewModel:** Exposes observable UI state, invokes domain use cases (no Room/DAO access).
- **Model (domain):** Use cases, entities, and rules — not Android-specific types in shared domain code.

Not every screen must have a ViewModel immediately (e.g. static previews); production flows should use ViewModels as features land.

## 8. Package responsibilities

See [PHASE2_ARCHITECTURE.md](PHASE2_ARCHITECTURE.md).

## 9. Domain (planned / partial)

**Models:** `Habit`, `HabitEvent`, `TrackingState`, enums `GoalType`, `HabitEventType`.

**Repositories (interfaces):** `HabitRepository`, `HabitEventRepository`, `TrackingRepository`, `UserPreferencesRepository`.

**Use cases:** `CreateHabitAndStartTracking`, `RecordRelapse`, `UpdateHabitEvent`, `DeleteHabitEvent`, `ArchiveHabit`, observe dashboard state.

**Services:** `TrackingStateCalculator`, `HabitEventValidator`, `MilestoneEvaluator` (thresholds TBD).

## 10. Streak & validation

Distinct: current elapsed, completed period lengths, longest streak, milestone eligibility. Validator: one START per active habit lifecycle rules, no future-dated events beyond tolerance.

## 11. Persistence (planned)

Room v1: `habits`, `habit_events`. Schema export; explicit migrations; no destructive fallback in release.

## 12. Live timer

ViewModel combines event-driven Flow + periodic tick; domain/calculator uses `Clock` and persisted anchors.

**Display format** (Phase 3 preview via `formatElapsed` in presentation): under 1 hour `MM:SS`; from 1 hour until 1 day `HH:MM:SS`; from 1 day `Dd HH:MM:SS` (leading zeros on time fields).

## 13. AI (future)

Backend proxy; domain use case + data client when specified — not in tracking MVP.

## 14. Testing & compatibility

Unit tests for calculator and color progression; Room tests after Phase 4 gate. Room/KSP/Kotlin/AGP verification required before persistence.

## 15. Open / provisional

- Color stage thresholds (review in Phase 3).
- Onboarding fields, coaching styles, milestone schedule.
- `unarchiveHabit` in MVP?
- License for README.
- DB file naming at Room implementation.

---

## Update — October 2026 (supersedes the MVP scope above where they conflict)

The owner approved expanding the app. Current scope:

- **Quit habits** (original core) with user-chosen card colors (`ShadeRamp`), analysis screen, recovery timeline from an offline knowledge base (drawn as a vertical timeline: `RecoveryTimeline` in `BadHabitDetailScreen.kt`), backdated start, edit/archive.
- **Good habits:** daily target counters (`good_habits`, `good_habit_logs` keyed by local day index), streaks, 7/30-day completion, calendar with green done squares, past-day edits. **Weekly habits** (`weekly_target` 1..7, owner decision 2026-11-11): "N days a week", any days, Saturday to Friday (all NixUra weeks start on Saturday, `CivilCalendar.WEEK_START_ISO_DAY`, owner decision 2026-11-18), a day counts once. Rules live in `domain/calculator/WeeklyGoalCalculator.kt`: a week that reaches its goal is 100%; the current week is left out of the Discipline score while the goal can still be reached, and counts done/goal once it cannot; finished weeks count done/goal; the creation week's goal shrinks to the days left (ceil(goal x days / 7)). Streaks are in weeks. Due days and reminders come from `domain/calculator/WeeklySchedule.kt` (owner rules 2026-12-08): every day is due until the habit is done; after a day it is done the days still needed are spread over the days after it (rest days in between; doing it on a due day never moves the plan); a missed due day makes every day due again until it is done; when the goal can no longer be met every day left is still due (`isLost`, `KEEP_GOING` words, no numbers); picked days ("Pick the days myself", `weekly_days`) are due plus one heads-up the day after a picked day goes undone (`PICKED_DAY_HEADS_UP`). A weekly habit counts in "Today: x of y done" only on a due day or when done today.
- **Choosing a time:** always `presentation/components/NumberWheel` (through `TimeOfDayPicker` for clock times: every minute, wraps around). `Stepper` is only for goal counts.
- **Events:** countdown/count-up, categories, multiple reminder lead times (`events.reminders` = comma-separated millis), Android local notifications. **List and form (2026-12-12):** `domain/event/EventTimelineBuilder` splits events into the next one (full `EventCard`), later ones grouped This week / This month / Later (compact `EventCompactRow`) and past ones (folded). `domain/calculator/StreakAtTimeCalculator` gives the next card its "By then: N days clear of …" line (app only). The event form keeps everything, reminders included, in an `EventFormDraft` saved by one Save; `Navigator.guardBack` / the `BackGuard` composable let a screen intercept Back (arrow and Android system back) to ask "Discard your changes?", and `Navigator.backPastGuard()` leaves after Save, Discard or Delete. No Room change.
- **Coach:** offline, rule-based (`CoachEngine`, `HabitKnowledgeBase`) behind `CoachResponder`; separate chats in `coach_conversations` and `coach_messages`, kept on the phone and not synced (owner decision); crisis messages answered locally with a support message; alcohol/gambling carry safety notes. No network. A new reply (AI or offline) is written in word by word (2026-12-15): `CoachViewModel.revealAfterId` marks which replies just arrived, `CoachScreen.rememberWordReveal` draws the words not yet written see-through so the bubble keeps its size; a tap shows it whole, progress cards follow the text, reduced motion shows it at once, chats opened from history never animate.
- **Profile & settings:** name/email/age/gender stored locally in `preferences` (key/value; `profile.gender` = MALE/FEMALE, no migration; age and gender are not synced); Profile trends come from `domain/calculator/ProfileTrends` (scores re-computed at 11 points over the last 30 days); settings: dark/light/same as phone, language (English / العربية / System default, synced) digits (123 / ١٢٣, per device) and the night sky background (on by default, per device, `settings.night_sky`), notifications, daily check-in time, erase all data; a first-run guide that teaches by doing (`presentation/guide`): a 4-page intro (quit, build, coach, a rewards teaser) and a first-step choice (Quit, Build, Count down or "Just say it" through the voice note), first-visit spotlight tips per screen, one-time form tips and a "Getting started" checklist on Home; progress per device in `preferences` (`guide.*` keys, `domain/guide/GuideRepository`). "How NixUra works" (`presentation/support/HelpScreens.kt`, route `Help` / `HelpTopic`) explains every part of the app and replays the intro and tips; reached from the account sheet, Settings and the launcher shortcut.
- **Scores (derived, not stored):** "Breaking free" = average progress of active quit habits toward 30 days; "Discipline" = weighted good-habit completion over 7 days; Momentum = average of available scores.

Still **out of scope:** ads. Accounts and cloud sync now exist (see "Accounts and cloud sync" below); online AI and analytics are planned.

Persistence: Room **v14** (v14 `good_habits.reminder_times` for set reminder times, v7 coach visuals, v8 habit theme and water goal, v9 good-habit reminder columns, v10 hide name, v11 weekly days, v12 reminder interval, v13 `sort_order` on `habits` and `good_habits` for drag-to-reorder, saved through `HabitOrderRepository`) — tables `habits` (+`color_argb`, + `hide_name_outside`, + the money tracker's `cost_*` columns), `habit_events`, `good_habits` (+`weekly_target`), `good_habit_logs` (unique `good_habit_id`+`day_index`), `events` (+`source`, `external_id`, `external_updated_at`, `all_day`; unique `source`+`external_id`), `coach_conversations`, `coach_messages` (+`conversation_id`), `preferences`. The first five also have `sync_id`, `updated_at`, `deleted_at` and `dirty`. `MIGRATION_1_2` … `MIGRATION_5_6` are hand-written. No destructive fallback.

## Accounts and cloud sync

Accounts are optional and live on **Firebase Authentication** (project `nixura`, Spark plan; owner decision 2026-11-05, replacing the Node backend's accounts). Ways in: email + password with a verification link (the account is only signed in after the link is tapped) and a reset link (both open the NixUra page `hosting/public/auth/action.html` on `nixura.web.app` once the console's action URL points there), Google and Facebook (Android; iOS email only for now). The app calls Firebase's REST API from shared code; tokens stay in `SecureStore`. Signed out, the app shows `LandingScreen` ("Let's Nix the bad Aura"); Get Started opens sign-in. "Continue without an account" warns first, and guests make no network calls, except anonymous usage stats (Firebase Analytics, on by default since 2026-11-23, can be turned off with one quiet switch in Settings > Account under Privacy Policy (since 2026-12-03), Android only; `screen_view` with a fixed screen name from `presentation/navigation/ScreenNames.kt`, logged in `AppRoot`, plus the fixed `UsageAction` events logged from the ViewModels; never names, ids, notes, chats, habit categories or themes). **Cloud sync runs on Firestore** (`data/sync/FirestoreSyncRemote`, REST from shared code with the Firebase ID token): `users/{uid}/sync/{type~id}` per item and `goodlog~{habitId}~{yyyy-MM}` per good habit and month, protected by `firestore.rules` (own data only, older edits never overwrite newer ones); coach chats are not synced. Details in `docs/DEVELOPMENT_STATUS.md` ("Firestore sync (built)"). Signed in, `SyncEngine` keeps Room and Firestore in step: newest edit per item wins, deletes are soft, and local `Long` ids stay while `sync_id` identifies a row across devices. Sign-out uploads, then clears the phone. Erase all data removes habits, events and chats, also from the account when signed in, and keeps profile and settings. See `docs/agents/agent-2-handoff.md` and `docs/agents/agent-3-handoff.md`.

Time: local "day index" = days since 1970-01-01 in the device time zone (`DayCalculator`, offset from the platform: `java.util.TimeZone` on Android, `NSTimeZone` on iOS).

Good-habit reminder rules (2026-11-22, updated 2026-12-10): no quiet hours and no limit shared between habits. Reminders are **on by default for every habit**. Every habit but prayer has a window (default 09:00-21:00, may pass midnight) and an interval (1-12 h; default 2 h water, 5 h others; `good_habits.reminder_interval`, Room v12). Daily and weekly (on due days) habits are reminded from the window's start, then one interval after the last log (`good_habit_logs.updated_at`), until done for the day, at most 12 a day; water keeps its behind-pace rule and moves to stay 30 min from the others. After all planners, `NotificationStagger` puts any two notifications closer than 2 min apart, 2 min apart. Prayer and daily/weekly are `ON_TIME`; only water is `FLEXIBLE`. The sheet's hint line warns (in orange) when a daily habit's window fits fewer reminders than its daily goal (`HabitReminderRules.tooFewFit`). **Set times (2026-12-12, Room v14):** `HabitReminderSettings.timesMinutes` (`good_habits.reminder_times`, "540,780", synced as `reminderTimes`); not empty = the habit is reminded at exactly those times until today's goal is met, whatever was logged (`HabitReminderRules.setTimesOf`, at most 12; any habit but prayer; a water habit with set times follows them instead of its pacing). The sheet has "Every few hours | At set times" chips; switching on seeds the daily goal spread over the window (`spreadTimes`: 4 in 09:00-21:00 = 9, 13, 17, 21).

Notifications: `NotificationPlanner` (pure) builds event reminders + next two streak milestones per habit + 14 daily check-ins; `NotificationSyncService` re-plans while the app is open; Android `AndroidNotificationScheduler` arms `AlarmManager` (hybrid when exact alarms are allowed: alarm clock within 75 min of a reminder, ordinary exact alarm plus one hand-off wake-up before that, because ColorOS widens plain exact alarms; `NotificationArming` keeps late-but-undelivered alarms across re-plans) and `BootReceiver` restores after reboot (re-plans after a time-zone/clock change). Since UX phase B every `PlannedNotification` has a `NotificationKind` (EVENT, GOOD_HABIT, QUIT_MILESTONE, COACH, APP) plus `targetId`/`theme`; the shared `NotificationChannels` catalog maps kind → channel (5 channels, `nixura_reminders` kept for events) and group key, and `NotificationAccessPolicy` decides ask / allowed / open settings. Android posts everything through one layer, `notifications/NixNotifications.kt` (look per kind in `NixNotificationStyle.kt`, taps via `NotificationDeepLink`); the shared UI asks for permission with `rememberNotificationAsk()`. Details: `docs/ux-upgrade/B-notifications.md`. **Good-habit reminders (UX phase C, 2026-11-21):** `domain/reminder/HabitReminderPlanner` (pure) plans today and tomorrow per habit: prayer 10 min after each unmarked prayer (offline `PrayerTimeCalculator`, Egyptian method, from a city-level location kept on the phone), water every 2 h in a window while behind pace, other habits every interval until done (on by default, see the rules above), snooze and pause. Settings live on `good_habits` (Room v9, synced); location, snoozes, the phone-wide pause and pressed-button records in `preferences` (`ReminderDeviceRepository`, never synced). Buttons ("+1 glass", "Prayed", "Done", Snooze) run in `ReminderActionReceiver` through `ReminderActionHandler`, which uses the widget's quick-log use cases once per press. Water nudges (`NotificationTiming.FLEXIBLE`) are never alarm clocks but fire while the phone sleeps (exact when allowed, else inexact allow-while-idle); a late one shows unless a newer nudge for it is already due or it is over 3 h late (`domain/notification/LateNudgePolicy`). Other habits use the hybrid exact timing. Controls: the long-press sheet row "Reminders" (`presentation/goodhabits/reminders`), the create form for every new habit, Settings "Pause habit reminders". Details: `docs/ux-upgrade/C-reminders.md`. iOS: currently a no-op placeholder; the plan is a `UNUserNotificationCenter`-based `NotificationScheduler`/`NotificationPermissionGateway` in `iosMain` (calendar/time-interval triggers; iOS allows at most 64 pending local notifications, so the planner output must be capped there).

Navigation chrome: the top bar (tab screens only) shows the logo + "NixUra" on the left and the profile avatar on the right. Settings is no longer in the top bar: it is opened by a gear icon (`NixIcon.Gear`, rendered with the official Material `Icons.Filled.Settings`) in the top-right `actions` slot of the Profile screen header (`SubScreen`), and back from Settings returns to Profile. `NixIcon.Sliders` was removed.

Coach is full-screen: `Route.Coach` is still a `Route.Tab`, but `MainContent()` in `AppShell.kt` hides both `TopBar` and `BottomNav` for it (`showChrome = isTab && route != Route.Coach`). `CoachScreen` has its own compact header (back -> `navigator.back()` -> Home, title, mode line, clear chat). The mode line is the isolated `CoachModeLine()` composable (currently the static offline text) so the AI mode label can replace it. The "today's focus" strip at the top opens a list of active quit habits; the pick is kept in `CoachViewModel`, sent with each message (`SendCoachMessageUseCase(focusHabitId)` -> `CoachSnapshot.focusHabitId`) and `CoachEngine` answers about that habit (an explicitly mentioned habit still wins).

Lock screen (UX D, `docs/ux-upgrade/D-lock-screen.md`): `LockScreenPrivacy` gives each kind its visibility, and the planner writes the neutral public title. `OutsideAppPrivacy` takes a hidden quit habit's name, category and tracked item out in `NotificationPlanner` and `WidgetStateMapper`, so stored plans, alarms and renderers never get them; `HiddenNameWithdrawal` removes what is already showing. `NotificationGlyph` picks the small icon (the card's topic glyph, carried on `PlannedNotification.topic`). The opt-in Today notification is built by the pure `TodaySummaryBuilder` inside `NotificationSyncService` and drawn through the `TodayPresenter` port (Android `AndroidTodayNotification`, which draws a ring per good habit with `TodayRemoteViews` inside `DecoratedCustomViewStyle`, at most two rows of four plus a "+N" ring; iOS unsupported, so not offered). Its settings, "hidden for the day" and the habits left out from their sheet ("Show in Today notification", `ReminderDeviceState.todayExcluded`, keys `device.today.excluded.<id>`) are per device.

Display format for counters: days → hours → minutes → seconds blocks from the largest non-zero unit (`CounterParts`); the older `formatElapsed` string format is still used in a few places.

Concurrency notes: `EnsureCoachGreetingUseCase` and `UpdateSettingsUseCase` use a `Mutex` (the first prevents a duplicate greeting when the view model and screen both trigger it; the second serializes settings read-modify-write). Persistence changes are checked with `tools/room_migration_check.py`.


## Smart habit recognition (Round 2 - Agent 1)

`domain/recognition` turns free text into a `HabitRecognition` (normalized text, `HabitPolarity` BAD/GOOD/UNKNOWN + confidence, matched `HabitCategory?` + confidence, optional spelling correction). Pipeline: `HabitTextNormalizer` (lowercase, accent folding, Arabic normalization, repeated-letter collapse, intent-wrapper and filler stripping) -> `HabitMatcher` (word-boundary token matching: exact, inflection stem, Damerau-Levenshtein with length-based tolerance, dropped-vowel skeleton, weak generic keywords scored down, neutral phrases such as "sweet potato" masked) -> `PolarityClassifier` (catalog match = BAD, bundled EN/AR good-habit lexicon = GOOD, conflicting evidence = UNKNOWN). `HabitKnowledgeBase.match()` delegates to it; `categories` = built-in + `SubstanceCatalog` + `BehaviorCatalog` merged by id (later overrides earlier). The quit and build forms show non-blocking hints; the name is carried between forms by `HabitNameHandoff` (Koin singleton). No Room changes.

## Knowledge catalog A: substances, food and drink (Round 2 - Agent 2)

`domain/coach/catalog/SubstanceCatalog` (`object SubstanceCatalog { val categories: List<HabitCategory> }`, built from helper files `Substance*.kt`) holds 20 habits as pure data using the existing `HabitCategory` / `BodyMilestone` classes. `HabitKnowledgeBase.categories` merges it by id, so a category sharing an id with a built-in one (`nicotine, caffeine, sugar, alcohol, junkfood`) overrides it. New ids: `vaping, shisha, smokeless, energydrinks, tea, softdrinks, sugarindrinks, latenighteating, overeating, salt, friedfood, cannabis, painkillers, sleepingpills, stimulants`. Risky substances carry `safetyNote`s; no dosing or sourcing content. Content is mostly unverified general knowledge (flagged `UNVERIFIED` in KDoc). Branch `agent-2-substance-catalog`, not merged yet.

## Knowledge catalog B: behavioural, screen, mental and body-reflex habits (Round 2 - Agent 3)

`domain/coach/catalog/BehaviorCatalog` (`object BehaviorCatalog { val categories: List<HabitCategory> }`, built from the internal helper objects in `BehaviorScreens.kt`, `BehaviorSleepMind.kt`, `BehaviorBodyReflex.kt`, `BehaviorSocialMoney.kt`) holds 28 habits as pure data using the existing `HabitCategory` / `BodyMilestone` classes. `HabitKnowledgeBase.categories` merges it by id after `SubstanceCatalog`. It re-declares (enriches) the legacy ids `screens` (kept as the broad fallback), `nails` (now nail biting only), `sleep` (label "Staying up late"), `procrastination` and `spending` (now impulse and online shopping). New ids: `socialmedia, doomscrolling, shortvideo, gaming, bingewatching, phonechecking, latenightphone, texting, oversleeping, overthinking, negativeselftalk, comparison, sitting, skinpicking, hairpulling, lipbiting, knucklecracking, teethgrinding, gambling, swearing, gossiping, anger, explicitcontent`. Gambling was split out of the legacy `spending`, so `match("betting")` now returns `gambling`. Timelines start at 20 min to 4 h and are dense in the first 48 h; they are typical ranges, not measurements. Habits where help may be advisable carry a `safetyNote` that points to a doctor, counsellor, dentist or support service and never diagnoses. `explicitcontent` is neutral and clinical (its keywords contain the terms people type; no explicit wording in the text). Branch `agent-3-behavior-catalog`, not merged yet.

## Offline coach upgrade and stop-timeline feature (Round 2 - Agent 4)

`domain/coach/DurationParser` reads durations from free text; `StopTimelineExplainer.explain(habitName, elapsed)` turns any habit's milestones into a `StopTimelineAnswer` (headline, what is happening, already happened, next + time to next, craving tips, safety note, `isGenericProfile`). `CoachEngine` exposes it as `explainStop` and answers the WHAT_HAPPENS intent in chat (habit from the message, else the picked habit, else the only active habit, else it asks which; no duration: next two milestones). Follow-ups use `CoachSnapshot.recentUserTexts`. Intent matching is typo-tolerant via `CoachText`. UI: explorer card on the quit-habit analysis screen and a quick-prompt chip in the coach. Unverified (not compiled), see `DEVELOPMENT_STATUS.md`. Branch `agent-4-coach-timeline`.

## Android home-screen widgets (Round 2 - Agent 5)

`domain/widget/` holds plain-Kotlin widget states (`QuitWidgetState`, `GoodWidgetState` with the 7-day strip and streak, `EventWidgetState`), `NearestEventSelector` (next upcoming event, else most recent past, else none), `WidgetStateMapper` (reuses the in-app calculators), `WidgetRefreshPlanner` (next re-render = earliest of local midnight and the states' change instants) and `WidgetLayoutPlanner` (size -> layout family and which optional rows fit; counter numerals sized so they always fit), `WidgetSizing` (the widget's current size from the launcher's min/max sizes: min width x max height upright, max width x min height sideways; layout and painted background both use it) and `RefreshCoalescer` (merges widget redraws asked while one runs; a tap's write is never merged). The tap reads one row through `GoodHabitRepository.dayCountOf`. All widget text is in the `widget*` members of `presentation/strings/Strings.kt`. `WidgetPinner` is the port behind the "Add to Home screen" button (Android implementation `AndroidWidgetPinner`; no iOS binding, the button hides). `domain/usecase/WidgetUseCases.kt` has `Increment/DecrementGoodHabitTodayUseCase` (local day, clamped 0..`MAX_DAILY_COUNT`, process-wide mutex), `LoadWidgetStateUseCase` and `ObserveWidgetDataChangesUseCase` (emits the changed `WidgetKind`s), registered in the Android `platformModule`. `androidApp/.../widgets/` has the providers, `WidgetRenderer` (RemoteViews styled like `BadHabitCard` / `GoodHabitCard` / `EventCard`), `WidgetUpdater`, receivers (quick log, system, pin), `WidgetConfigActivity` and `WidgetDeepLink`. Per-widget bindings (`appWidgetId -> habit/event id`) and the short-lived pending pin live in SharedPreferences `nixura_widgets`; no Room change, no new permissions. iOS widgets are not implemented (need macOS, WidgetKit, App Group).

## Round 3 (2026-11-03): water fill, widget parity, delete with undo, money saved, calendar imports

- **Habit themes (2026-11-17):** `domain/theme/HabitTheme` (WATER, PRAYER, WALK, WORKOUT, READING, SLEEP, DEFAULT) is detected once on save by `HabitThemeDetector` (maps the existing recognizer's lexicon ids; prayer through `PrayerHabitDetector`; a bare "sleep"/"نوم" through the recognizer's normalizer) and stored in `good_habits.theme` (Room v8). Rows from before v8 are detected once on first read by `GoodHabitRepositoryImpl` (no dirty flag, no sync). `GoodHabitFillStyle` now follows from the theme (`theme.fillStyle`); `GoodHabitFillStyleDetector` was removed. `domain/theme/WaterGoal` stores a water habit's goal in ml with a cup size and display unit; a day's log still counts cups, and the daily target is the cups the goal needs. Look per theme: `presentation/appearance/HabitThemeVisuals.kt` (`HabitThemes.visualFor`).
- **Theme animations (Session 2, 2026-11-17):** `presentation/components/themeanim` (`HabitThemeBackdrop`, one scene per `HabitThemeAnimationKind`, pure math in `ThemeAnimMath`; the workout scene `WorkoutScene` plays the Lottie file `composeResources/files/workout_human.json` with Compottie 2.3.3, made in Cavalry from `tools/cavalry/human.js`; he stands in the empty space under the form: `ThemeFreeSpaceMarker` after the form's last control marks where it ends, `HabitThemeBackdrop` passes it to scenes as `ThemeSceneParams.freeSpace`; placement math in `WorkoutFigureLayout`; the workout card's "logged" scene `WorkoutLogScene` plays one of five `workout_card_*.json` scenes (from `tools/cavalry/card_*.js`; turn order and per-scene timing in `WorkoutCardScene`, chosen from the habit's all-time total; he gets bigger with the streak through `WorkoutGrowth`, which widens named layers while drawing) through `NixCard`'s `scene` slot, walk math in `WorkoutCardSceneLayout`), behind `GoodHabitFormScreen`, where the frosted cards show the scenes through their glass under a light live blur (`frostSource` + `LocalFrostBehind`, 2026-12-14); platform ports `ThemeHaptics` and `DeviceTilt` (Android + iOS, iOS unverified). Water goal form: `presentation/goodhabits/form` (`WaterGoalForm` pure state, `WaterGoalSection`; `WaterGoalFields` is the same rows without a card, used inside the form's "How often" card since 2026-12-12). The form asks before discarding changes through `Navigator`'s back guard (`setBackGuard`/`userBack`, the system Back on Android goes through `userBack`). The Build tab list is a `ReorderableColumn` (long-press drags, order in `good_habits.sort_order`).
- **Themed calendar and water display (Session 3, 2026-11-17):** `MonthCalendar` / `WeekStrip` take `progressOf` + the theme accent; `DayIntensity` steps; every week starts on Saturday (`CivilCalendar.weekColumn` / `weekStartOf`, all languages); card strips always show this week; water progress text and quick add in `presentation/goodhabits/water` (`WaterProgress`, `WaterAddButton`).
- **Night sky background (2026-12-04):** `presentation/components/sky`. `NightSkyHost` (in `AppShell`, around the whole window) draws the dark theme's sky and provides `LocalNightSky` (null in the light theme or with the setting off). Far layer = a cached bitmap per strength (drawn once off the main thread, ~1.25 px per dp); middle and near stars = recorded layers that are only moved by `graphicsLayer`; only the near twinkles (12 steps a second) and a meteor (every 9 to 20 s, at a random spot fully on screen) repaint. Strength per route: `Route.skyStrength()` in `navigation/RouteSky.kt` (Balanced on the tab pages, Quiet elsewhere, and Quiet while a `NixSheet` is open). Scroll depth comes from a nested-scroll listener on the host (any list, lazy or not); tilt from `rememberDeviceTilt2D` (Android accelerometer, iOS Core Motion; paused in the background); battery saver from `rememberPowerSaveMode`. Frosted surfaces (`FrostedBackdrop`: `NixCard`, `DropletNavBar`, `NixTextField(frosted)`) copy their piece of small pre-frosted sky pictures (built once with the far bitmaps; no live blur, one image draw per card) and stay solid in sheets and dialogs (another window). The nav bar also shows the pages under it: the pager is marked `frostSource` (its drawing recorded into a `GraphicsLayer`) and the bar replays that recording under an 18dp live blur (Android 12+ and iOS, `backdropBlurSupported`). `AppSettings.glassNavBar` ("Glass nav bar", on by default, `settings.glass_nav_bar`, per device) decides alone whether the bar is glass, with the sky on or off (off: solid, over the sky too): `NightSkyHost` provides `LocalGlassNavBar`, and without the sky the bar blurs the page over the plain background. The sky is one navy colour (2026-12-04): no nebula, dawn glow, hills or pink halos. Screens that slide in or out carry `SkyCopy` so they never show through each other. Pure math in `SkyMath.kt` (`NightSkyMathTest`).
- **Water fill:** `domain/recognition/GoodHabitFillStyle` (WATER or PLAIN, from the stored theme) and `GoodHabitStatsCalculator.fillLevel`. `presentation/components/LiquidFill.kt` is a reusable liquid modifier for any measurable habit; `presentation/appearance/GoodFillColors.kt` gives the card colors to both the app and the widget.
- **Prayer habit (2026-11-12):** `GoodHabitFillStyle.PRAYER`, picked first by the theme detector through `domain/recognition/PrayerHabitDetector` (word-by-word, so the form knows where the word is). No schema change. UI: `components/IslamicArt.kt` (star path and tiling, card paint `rememberPrayerArt`, `PrayerStarButton`, `GoodHabitButton`, `PrayerBeads` as mihrab arches), `components/PrayerGoldButton.kt` (the form's gold button), `components/PrayerGoldWash.kt` (the form's gold wash and the glowing prayer word), gold tokens in `theme/PrayerPalette.kt`. The card's art is plain drawing functions (`PrayerCardScene`, `drawPrayerCard`, `drawPrayerArchBadge`, `drawPrayerStar`, `drawPrayerBead`) so the Android widget paints the same picture into bitmaps (layouts `widget_good_prayer*`).
- **Category glyphs (2026-11-12):** `domain/recognition/HabitTopic` + `HabitTopicDetector` (from the catalog category / build-lexicon id; prayer first) picks the badge icon of every card and widget; icons in `presentation/components/TopicIcons.kt`. Derived from the name, never stored.
- **Widgets:** `androidApp/.../widgets/WidgetCardPainter.kt` paints the quit gradient and the water level as bitmaps, because RemoteViews cannot draw gradients or animate. The quit widget shows the money saved.
- **Delete with undo:** `domain/usecase/DeleteItemUseCase` (a habit and its history, or an event, marked deleted so sync carries it). `presentation/deletion/PendingDeletions` (an app-wide undo window: lists hide the item at once, the delete happens after 5 s) and `DeleteFlow` (sheet, confirmation, Undo bar).
- **Money saved:** `domain/money` holds `HabitCost`, `CountableHabits` (which quit habits can be counted and priced), `MoneySavedCalculator` (follows the streak) and `Currencies`. Stored in `habits.cost_*` and synced in the habit payload.
- **Calendar imports:** `domain/integration` holds the models, `ImportPlanner` (dedupe, edits, cancellations, deletions, user deletes), `SyncIntegrationsUseCase` and `DisconnectIntegrationUseCase`, and the ports `GoogleAuthorizer`, `GoogleCalendarCatalog` and `NotionLink`. `data/integration` holds the Google Calendar v3 + Google Tasks v1 client (`GoogleCalendarSource`, feeds Events / Birthdays / Tasks / Holidays as `GoogleFeed`, the country from the `DeviceRegion` port), the Notion backend client and the stores. Imports get a category per feed (`EventCategory.EVENT`, `BIRTHDAY`, `TASK`, `HOLIDAY`; Notion stays `OTHER`); pickers show Other last (`EventCategory.pickerOrder`). Rows the importer removes itself carry `REMOVED_BY_IMPORT` in `external_updated_at` so they can come back; the user's own deletes are remembered. Server: the Cloudflare Worker `workers/notion/` (Notion OAuth and queries, Firebase ID-token check, AES-256-GCM token storage in D1, rate limits); the app reaches it through `AuthorizedApi` at `NIXURA_API_BASE_URL` (iOS: `NixUraApiBaseUrl`). Deleting an account removes its Notion link first. The old copy in `backend/src/integrations/` is no longer used by the app. Imported events need an account; link settings are per device and cleared on sign-out. Setup steps: README, "Linking calendars".

## AI coach and voice notes (2026-11-11)

- **Who gets it:** `ObserveAiModeUseCase` gives `AiMode` (Guest, On) from the session alone: signed in means On. The consent is part of the terms accepted at sign-up and sign-in (`AuthTermsNote` in `presentation/auth/AuthScreens.kt`; owner decision 2026-12-03); there is no AI switch and no stored consent (the old `settings.ai_coach` row is deleted on the next settings save). Guests see a "Get the AI coach" card on the coach welcome that opens sign-in.
- **Chat:** `SendCoachMessageUseCase` asks `AiCoachGateway` (`data/coach/AiCoachClient`, through `AuthorizedApi`) when the mode is On, and uses the offline `CoachResponder` otherwise or when the AI cannot answer (`CoachNotice` says why).
- **What the AI sees:** `BuildAiContextUseCase`: quit habits (streak, best, relapses), good habits (today, target, streak, week), events of the next 30 days, the local date and time. No name, email or id. **Richer context (2026-11-28):** for a recognised quit habit also the last milestone reached and the next one with the hours until it, and the catalog's safety note; for every quit habit the part of the day most slips happen in (`domain/coach/ai/AiHabitInsights`, only with 2+ slips and a clear majority) and the money saved this streak; up to two craving tips for the habit in focus (or the first two habits). Good habits add their best streak and the share of the last 7 days done. Hidden names are sent too (owner decision 2026-11-28). The Worker treats every new field as optional, so older apps keep working.
- **Progress cards:** a coach message can carry `visuals` keys ("quit:<id>", "good:<id>", "overview"; Room v7 column `coach_messages.visuals`). `BuildCoachVisualsUseCase` reads the numbers fresh; `presentation/coach/CoachVisualCards.kt` draws them animated. The AI picks the keys; `OfflineVisualPicker` does it for the offline coach.
- **Voice notes:** started only from the round mic button in the Home greeting row (`VoiceMicButton`, replaced the full-width voice card 2026-12-12; the coach's mic was removed 2026-11-17). `VoiceRecorder` port (Android: `androidApp/.../voice/AndroidVoiceRecorder`, AAC, at most 60 s, never kept; iOS: not built, the mic is hidden). `VoiceNoteViewModel` runs record → understand → review → add; `VoiceNoteHost` in `AppShell` shows the sheet. `ApplyCoachActionsUseCase` creates the confirmed items with the normal use cases. Every item can be edited before it is added (2026-11-14): the pencil on a review card opens `VoiceItemEditor` (same `NixTextField`, chips, `Stepper` and `DateTimePickerDialog` as the add forms) inside the sheet; `domain/coach/ai/CoachActionRules` holds the add form rules (name, 1 to 99 a day, 1 to 7 days a week, event title up to 60, a real date in the future) and the edit helpers. Items that break a rule are marked and, on "Add", the form opens on the first one. `CoachAction.Event` now carries a `category` (default Event). The chat can suggest the same kind of items; they go through the same review sheet. Spoken reminder requests (2026-12-12): `CoachAction.Build.reminder` (a `HabitReminderSettings` made by `domain/reminder/SpokenReminderMapper` from the Worker's `remind` part) and `CoachAction.Event.remindBeforeMinutes`; `ApplyCoachActionsUseCase` stores them (`CreateGoodHabitUseCase(reminder = …)`, event leads still ahead of now) and the review card shows them. No reminder said = today's defaults. Since v14: times said = set times, "N times a day" = N set times spread over the window; a once-a-day goal with several set times grows to their count (`AiCoachClient`); event reminders that are all already past become one at the event time (`CoachActionRules.leadsStillAhead`).
- **Server:** `workers/notion/src/ai`: the provider chain, prompts, answer cleaning and the daily limits (D1 `ai_usage`). Setup and keys: README, "AI coach and voice notes".

## Support after a slip (2026-11-28)

- **Flow:** "I slipped" (Quit tab, Home, habit detail) asks in a calm `ConfirmDialog` (no danger style), then
  `SlipSupportViewModel.onSlipConfirmed` runs `RecordSlipUseCase` (reads the streak it ends, then records the relapse)
  and `SlipSupportHost` (placed once in `AppShell.MainContent`, like `VoiceNoteHost`) shows the sheet
  (`presentation/relapse/SlipSupportSheet.kt`): comfort line, personal line from the numbers, feeling chips
  (`SlipFeeling`: sad, angry, ashamed, tired, hopeless, okay), then *Talk it through* (`CoachViewModel.onTalkAbout`,
  opens the coach on that habit with `Strings.slipTalkMessage`), *Breathe 1 min* (6 breaths, 4 s in, 6 s out; the
  circle snaps instead of animating when motion is reduced) or *I'm okay*.
- **Words:** `domain/relapse/SlipComfort` (EN + AR in one place, stable ids): general lines, lines for the situation
  (`SlipFacts.situation`: first slip, after a 7+ day streak, 3+ slips in 7 days) and for each feeling; "hopeless"
  always points to someone they trust or the local emergency number. No line repeats while an unseen one fits
  (`ComfortHistoryRepository`, last 24 ids in the local `preferences` table key `comfort.shown`, never synced).
- **Next morning:** `NotificationPlanner` turns the first daily check-in 5 to 30 hours after the latest slip into
  `SlipComfort.morningNote` (no name, no habit, nothing about the slip, `namedHabitId = null`), so it is still one
  notification that day.

## Launcher shortcuts and support screens (UX A2, 2026-11-21)

Four static Android App Shortcuts (`androidApp/src/main/res/xml/shortcuts.xml`, ids `keep_nixura`, `report_bug`, `help`,
`ai_coach`) carry an extra `nixura.shortcut`; `shortcuts/ShortcutDeepLink.kt` hands it to the shared
`presentation/navigation/AppShortcut`, which opens `Route.KeepNixUra`, `Route.ReportBug` or `Route.Help` over Home, or
selects the Coach tab. iOS quick actions (Info.plist + `iOSApp.swift` + `IosShortcuts.kt`) use the same ids (unverified).
Logic in `domain/support` (bug-report rules, email draft, `SendBugReportUseCase`: signed-in → Firestore `bugReports`
create-only + email, guest → email only; `KeepNixUraSummary` from existing use cases, nothing stored). Platform ports
`SupportEnvironmentProvider` (app version, OS, model) and `SupportActions` (mail app, system app page) are bound in
both platform modules. No Room change. Details: `docs/ux-upgrade/A2-app-shortcuts.md`.

## Arabic and RTL (Session 4, 2026-11-17)

- **Text:** all UI text stays in `presentation/strings/Strings.kt` (English); `ArabicStrings` overrides every member (a JVM test, `ArabicCoverageTest`, fails when one is left in English). Counts use `domain/locale/ArabicPlurals` (six CLDR forms). Domain errors arrive in English and are turned into the UI language by `Strings.errorText` (shown by `ErrorBanner`). Legal drafts stay English (with a note, laid out left to right).
- **Language choice:** `AppSettings.languageCode` = `"system"` (default for new installs), `"en"` or `"ar"`; `domain/locale/AppLocales.resolve(choice, phoneTag)` gives the language shown. `AppShell` provides `LocalStrings`, `LocalLayoutDirection` (RTL for Arabic) and `LocalAppLocale` (language, digits, Arabic font) at the root, so a switch applies at once. `AppLocaleGateway` tells the OS (Android 13+: `LocaleManager`; iOS: no-op, iOS Settings → NixUra → Language works through "system" and `CFBundleLocalizations`) and takes back a language chosen in the phone's settings.
- **Domain text:** `domain/locale/ContentLanguage` (Koin single) holds the resolved language for the offline coach (`CoachEngine`, `StopTimelineExplainer`), notifications (`NotificationPlanner` resolves it from the saved settings, so background re-planning is right too) and the habit catalog (`HabitKnowledgeBase.match/localize` swap in `catalog/ar` text by id; ids, keywords, times and matching are shared).
- **Drawing:** every text goes through `presentation/components/Text` (same API as Material's): digits as chosen (`Digits.localize`; emails, links and digits glued to Latin letters stay as typed) and, for Arabic, IBM Plex Sans Arabic, no letter spacing and at least 1.5× line height (`locale/LocaleTypography.kt`). Directional icons (`NixIcon.Back`, `Chevron`) mirror in RTL. Dates and times are put together by `Strings.dateText / clockText / dateTimeText / monthYear`.
- **Widgets:** follow the resolved language, its direction (`setLayoutDirection` on the root) and the digit setting; the system Chronometer keeps the device's digits.


## Streak rewards (2026-12-05)
Design and owner decisions: `docs/STREAK_REWARDS_DESIGN.md`. Built in `domain/reward` (pure, tested in `RewardRulesTest`) and `presentation/journey`.
- **Derived, not stored.** `HabitHistories` turns a quit habit's events or a good habit's day logs into one shape (`HabitHistory`: streak runs, current streak); `RewardRules` works out coins, comebacks and Further Than Ever from it. A new kind of habit needs only a new adapter. No Room change (still v10) and no new sync: rewards follow the history that already syncs.
- **Stored:** only which rewards already had their earned moment (`SeenRewardsRepository`, preferences key `rewards.seen`, this phone only). On the first run after the update everything already earned counts as seen.
- **Art:** `RewardArt` shows `composeResources/drawable/reward_night_*` (quit, Night Journey) and `reward_dawn_*` (good, Dawn Badges, Sun seal; `dawn_week_*` for weekly habits), exported unchanged from `docs/design/dawn-coins-v2.html`. To change a badge, change the sample and export again.
- **Entry:** a pop-up on the corner of Home's progress card when something new is earned (`ProgressCardWithRewards`), and a Rewards row on Profile; `Route.Journey(focusKey)` is a pushed screen, not a tab.
- **Which habit:** `HabitJourney` carries the good habit's `theme` and the quit habit's `colorArgb` and recognised `topic` (cached by name in `ObserveJourneysUseCase`); `EarnedFor.kt` turns them into the habit's mark (`HabitThemes.visualFor` for good habits) and the "Earned for" pill shown on the pop-up, the reveal, the sheet and the rewards screen.

## Store rating card (2026-12-01)

- **What:** Google Play's In-App Review card (Android) or StoreKit's review request (iOS), shown by the store over the
  app. No custom "Do you like NixUra?" dialog first: Google Play's policy forbids asking for an opinion before the card,
  and the store decides by itself whether the card appears.
- **When:** right after a good moment (a good habit reaches its goal for the day, counted once per habit per day),
  1.5 s later so the goal animation plays. `ReviewPromptPolicy` (pure, tested): at least 7 days since the first counted
  goal, at least 5 goals, no slip on any active quit habit in the last 3 days, at most 3 asks, 120 days apart, none after
  the user tapped "Rate NixUra" in Settings.
- **Where:** `domain/review` (port `AppReviewGateway`, policy, `NoteGoalReachedUseCase`, `OpenStoreListingUseCase`),
  `data/repository/ReviewPromptRepositoryImpl` (`review.*` keys in the local `preferences` table, never synced),
  `androidApp/.../review/AndroidAppReview.kt` (`com.google.android.play:review-ktx`, activity set by MainActivity),
  `iosMain/.../data/review/IosAppReview.kt`. Settings → About → "Rate NixUra" opens the store page.
- **Privacy:** nothing is sent by the app; the counters stay on the phone.

## Start-up order and picture memory (2026-12-06)

- `presentation/startup/FirstContentSignal` (Koin single) turns on once the first real screen shows: Home with its
  lists read, the sign-in gate, the intro, or another opened screen. Work that the first screen does not need waits
  for it: the notification sync (`AppRoot`), the Facebook SDK start, the widget resync and the "Today" refresh
  (`MainActivity`), which then calls `reportFullyDrawn()`. A sign-in screen that needs the Facebook button earlier
  starts the SDK itself (`AndroidSocialSignIn`).
- Heavy work stays off the main thread: `NotificationSyncService` runs on `Dispatchers.Default`, `HabitsViewModel`
  builds its cards there, and `HabitMatcher` keeps recent results by text.
- Reward pictures are decoded only as large as they are drawn and the last 24 are kept (`presentation/journey/
  RewardArtBitmaps`); Compose's own `painterResource` kept every 1024 px picture at full size for the app's life.
- No hand-written baseline profile: measured, it cost 4-6.5 MB of memory for no real speed (see
  `docs/PLAY_RELEASE.md` A3).

## Relapse calendar (2026-12-12)

The quit-habit detail screen shows slips on a month calendar instead of a plain list of dates (owner request). Since the 2026-12-12 critique it keeps Craving? and I slipped in a pinned bottom bar (`SubScreen(bottomBar = …)`), shows the record as one line, folds the timeline to the next step and moves Delete into the ⋯ sheet shared with the quit card (`rememberQuitCardActions`). Habits have no archive action in code yet, although the product notes mention one.
`domain/relapse/RelapseDays` groups the stored relapse timestamps (`HabitEvent` of type `RELAPSE`, no schema change) into
local days with each slip's minute of the day (`RelapseDaysTest`). `presentation/screen/RelapseCalendarSection` draws them
with `MonthGrid` (new shared month header + grid in `presentation/components`) and the good habits' `DaySquare`: slip days in
`NixColors.slip` (plum dark / rose light), days before tracking began inactive, today marked; month arrows from the
tracking-start month to now; a tapped marked day opens a sheet with every slip's time (`formatClockMinutes`) under the
date (`formatDate`). Strings `slipsThisMonth`, `slipsOnDay`, `slipLegend`, `slipDayHint` (English + Arabic).

The "Add to Home screen" button at the bottom of the quit and good habit detail screens was removed the same day (owner
request): the card's long-press / ⋯ sheet already offers it. The event edit screen keeps its button.
