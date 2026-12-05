# Onboarding guide plan

Written 2026-12-03. **Status: option A approved by the owner on 2026-12-03 and built** (see `docs/DEVELOPMENT_STATUS.md`, "First-run guide (2026-12-03)"). One addition to the plan: a "Just say it" first step and checklist row that opens the existing voice sheet, so the AI adds the habits and events the user says (signed-in users; guests are offered sign-in). Help search matches the app's language plus each topic's keywords.
Mockups (private page, opens on a phone): https://claude.ai/artifact/GpGCS9etQxV3CCPzr5iX3n

The owner's ask: the guide shown on first launch does not really explain how to use NixUra. A new user should understand every part of the app from the start, without a 15-screen wall.

## 1. Audit

### What runs today

| Piece | Where | What it does |
|---|---|---|
| Starter guide | `presentation/guide/StarterGuide.kt`, started from `AppShell.kt` when `settings.guideCompleted` is false | An 8-stop spotlight tour over the real tabs: Welcome (+ optional name), progress rings or "Start here", Quit +, Build +, Events +, the nav bar, the avatar, "You're ready" (Add my first habit / Look around first). Targets are tagged with `Modifier.guideTarget(GuideTarget)`. |
| Replay | Settings > About, `SettingsViewModel.onReplayGuide()` | Sets `guideCompleted = false`, so the whole tour plays again. |
| Help | `presentation/support/SupportScreens.kt` (`Route.Help`), reached only from the launcher shortcut "Need help?" | 10 FAQ answers (`Strings.helpFaq`) and "Report a problem". Not linked from Settings or any screen. |
| Inline hints | Scattered | "Start with one thing" empty card on Home, tappable score explanations, the Today lock-screen offer, notification permission asked in context. |
| Persistence | `PreferenceEntity` key/value (`KEY_GUIDE_DONE`) in `OtherRepositoriesImpl` | One flag per device. |
| Tests | `commonTest/.../guide/GuideStepsTest.kt` | Step order and the Start-here vs rings choice. |

### What it covers

Where the + buttons are, that there are tabs and a coach, that the avatar holds the account. One sentence each about the quit card lightening, "Craving?", filling a good habit, and event reminders.

### What it misses

The tour shows **where** things are, not **how they work**. Missing or only hinted at:

- **Quit habits:** what the counter measures and backdating ("last time was…"); the six colour stages and their days; milestones (1, 3, 7, 14, 30, 60, 90, 180, 365 days); what "I slipped" does (counter restarts, record kept, support sheet with Talk it through / Breathe); the ⋯ button and long press; the analysis screen (recovery timeline, "What happens if I stop for…", money saved); the money tracker; choosing a card colour; "Hide name outside the app".
- **Good habits:** daily target vs "N days a week"; − to undo; correcting a past day in the calendar; the week strip and streaks in weeks; water goal (litres/cups); prayer as 5 a day; themes detected from the name.
- **Events:** several reminders per event, presets and custom times; count-up after the date; Google Calendar and Notion imports.
- **Home and scores:** what "Breaking free", "Discipline" and "Momentum" mean, and that every ring and tile explains itself when tapped.
- **Coach:** offline coach for guests vs real AI for signed-in users (10 messages and 2 voice notes a day); what is never sent; chat history; the focus strip; voice notes. (The Settings "AI coach" switch is being removed in another session, so the guide must not mention a switch.)
- **Notifications:** what NixUra sends (event reminders, good-habit reminders, milestones, daily check-in), the check-in time, battery-saver advice for OPPO/Xiaomi-type phones, the Today lock-screen card (being redesigned in another session).
- **Widgets and shortcuts:** the three Android widgets, "Add to Home screen", launcher shortcuts.
- **Account, sync, privacy:** guest data stays on the phone and is lost with the app; signing in backs it up; anonymous usage stats and where to turn them off (moving to a quiet opt-out under Privacy in another session); erase data and delete account.
- **Language and look:** Arabic, digits, light theme.
- **Rewards:** being designed in another session; nothing yet.

Other problems: before the first habit most tour stops point at empty lists; the name field sits on the welcome card before the user knows what the app is; Help exists but is hidden behind a launcher shortcut; there is no way to re-learn one part without replaying everything.

## 2. Options

### A. Learn by doing (recommended)

Five layers, each teaching at the moment it matters:

1. **Intro, 3 pages** (skippable): Quit what drains you (the lightening card), Build what lifts you (good habits + events), Help in the hard moment (coach, guest vs signed-in, privacy).
2. **Choose a first step:** Quit / Build / Count down, plus the optional name. Opens the matching real form. "I'll look around first" goes to Home.
3. **Guided first add:** the real forms show one-line tips (typo-tolerant names, backdating, money tracker; daily vs days a week; reminders) only on the first add of each kind.
4. **Getting started card on Home:** six real actions with a progress bar: start a quit counter (or the first thing chosen), log a good habit once, open a card's timeline, say hi to the coach, turn on reminders, put a counter on the home screen (Android only; on iOS, until iOS widgets exist, this row is "Set a check-in time"). Each row opens the real place and plays its tip. Hide any time; gone when done. Rows for the lock-screen card and rewards are added when those features ship.
5. **First-visit tips:** the first time each screen opens, one spotlight bubble at a time, at most two per screen, using today's spotlight engine. Tips only appear once their target exists (no pointing at empty lists).
6. **"How NixUra works" (Help):** ten topics (Quitting, Building, Events and reminders, Home and scores, Coach, Notifications and lock screen, Widgets and shortcuts, Account/sync/privacy, Language and look, Quick answers = today's FAQ) with search, each topic a short page with a real picture and a "Show me" button that jumps to the screen and plays its tip. Reached from Settings, the account sheet, a small ? in tab headers, and the launcher shortcut. Also "Replay the intro" and "Reset screen tips".

Trade-offs: 4 taps to the first action, explains how things work when the user can see them, nothing empty to point at, everything re-learnable. Largest build of the three.

### B. A longer spotlight tour

Grow today's tour to ~16 stops in chapters. Small build (strings + steps), but it is the wall the owner wants to avoid, still mostly points at empty lists for a new user, and people skip after a few stops.

### C. An illustrated handbook up front

Seven full-screen illustrated pages before the app, then the same Help area. Looks premium and has no live-target risk, but it is passive (people forget what they read before using it), seven pages before the first action, and more art to keep in sync in two languages.

**Recommendation: A.** It is the only one that explains *everything* without front-loading it, and it reuses the spotlight engine and the FAQ we already have.

### Tip list (option A, first visit of each screen)

| Screen | Tip 1 | Tip 2 |
|---|---|---|
| Home | Rings and Momentum: tap any to see how it's worked out | Good-habit rows: one tap logs |
| Quit tab | The card: tap for timeline, Craving?, ⋯/long press (I slipped, edit, delete) | "Next win" card |
| Quit analysis | Recovery timeline | "What happens if I stop for…" |
| Build tab | + and −, the week strip | Days-a-week habits fill by the week |
| Good-habit analysis | Tap a past day to correct it | Stat tiles explain themselves |
| Events | Countdown, count-up after the date | Imported events: edit title at the source |
| Event form | Several reminders, presets | Add to Home screen |
| Coach (guest) | Offline coach, what signing in adds, privacy | Focus strip picks the habit |
| Coach (signed in) | Real AI, daily limits, never sent: name/email | Voice notes |
| Profile | Scores tappable | |
| Settings | Language and digits | Notifications and the check-in time |

## 3. Implementation plan (after approval)

Order of work, each step compiled and tested on the phone before the next:

1. **Tip engine.** Generalise the spotlight in `StarterGuide.kt` into `presentation/guide/Spotlight.kt` (hole, bubble, placement above/below, RTL) and `ScreenTips.kt` (`ScreenTip(id, target, title, body)`, a per-screen list, shown when the target is on screen). Extend `GuideTarget` with the new targets and tag them with the existing `guideTarget` modifier. Seen tips stored as one `PreferenceEntity` key (comma-separated ids; no Room migration). Domain: `domain/guide/TipProgress` (pure: which tip is next for a screen given seen ids and on-screen targets).
2. **Intro + first step.** `presentation/guide/IntroPager.kt` (3 pages, horizontal pager, mirrors in RTL, still frames with "remove animations"), `FirstStepScreen.kt` (choice + name). Replaces `StarterGuide` as the first-run flow in `AppShell.kt`; `guideCompleted` keeps its meaning ("intro done"). The old 8-stop tour is removed.
3. **Form tips.** First-add tips in `BadHabitFormScreen`, `GoodHabitFormScreen`, `EventFormScreen` through a small `FirstTimeTip` component (the `.tip` card in the mockups), keyed like the screen tips.
4. **Getting started card.** `domain/guide/GettingStarted` (pure: which items are done, from existing repositories: any quit habit, any good-habit log, a detail screen opened, a coach message, notifications on, a widget placed via the existing widget use cases on Android) + `presentation/guide/GettingStartedCard.kt` on Home, with Hide.
5. **How NixUra works.** Rework `HelpScreen` into topics + search + topic pages (`presentation/support/HelpTopics.kt`), keep the FAQ as "Quick answers". Entry points: Settings > About (replaces "Replay the starter guide" with "How NixUra works"), account sheet, a ? in tab headers, the launcher shortcut (unchanged route).
6. **Docs:** README Features (Starter guide row, Help row), `docs/PROJECT_CONTEXT.md`, `DESIGN.md` (spotlight, tip card and checklist components), `docs/DEVELOPMENT_STATUS.md`, iOS notes (shared Compose; unverified until run on a Mac).

**Strings:** all new text in `Strings.kt` as `open val` in the body, Arabic overrides in `ArabicStrings.kt` in the same change (`ArabicCoverageTest`); counts through `ArabicPlurals`. Roughly 3 intro pages, 5 choice strings, ~20 tips, ~8 form tips, ~10 checklist strings, 10 topic pages (~5 short paragraphs each). Draft Arabic goes on the owner's Arabic review list.

**Tests (commonTest):** `TipProgressTest` (one tip at a time, max two per screen, never a tip without its target, seen ids persist), `GettingStartedTest` (each item's done rule, hidden state), `HelpSearchTest` (EN and AR keywords), updated `GuideStepsTest` → intro order, `ArabicCoverageTest` passes. Then `:shared:testAndroidHostTest`, `:androidApp:assembleDebug`, install on the phone and walk a fresh install as a guest and as a signed-in user in English and Arabic.

**Fits with other sessions:** no AI coach switch is mentioned (it is being removed); usage stats are explained under Account/sync/privacy as a quiet opt-out; the lock-screen card and rewards get a Help topic section and a checklist row once their sessions land (placeholders only, not designed here).

## 4. Open questions for the owner

1. Approve option A (or pick B or C)?
2. Should the intro come before or after the sign-in landing? (Today the tour runs after sign-in or "Continue as guest"; the plan keeps that.)
3. Keep the ? button in every tab header, or only in Settings and the account sheet?
