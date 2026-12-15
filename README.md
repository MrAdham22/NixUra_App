<div align="center">

<img src="docs/assets/nixura-icon.png" alt="NixUra app icon" width="128" height="128" />

# NixUra

**Quit what drains you. Build what lifts you. Count down to what matters.**

An offline-first habit app for **Android and iOS**, written once in **Kotlin Multiplatform** and **Compose Multiplatform**.

![Kotlin](https://img.shields.io/badge/Kotlin-2.4.20-7F52FF?logo=kotlin&logoColor=white)
![Compose Multiplatform](https://img.shields.io/badge/Compose_Multiplatform-1.12.1-4285F4?logo=jetpackcompose&logoColor=white)
![Platforms](https://img.shields.io/badge/platforms-Android%20%7C%20iOS-AE445A)
![Room](https://img.shields.io/badge/Room_KMP-v10_schema-F39F5A)
![Firebase](https://img.shields.io/badge/Firebase-Auth-FFCA28?logo=firebase&logoColor=black)
![Cloudflare Workers](https://img.shields.io/badge/Cloudflare-Workers-F38020?logo=cloudflare&logoColor=white)
![Tests](https://img.shields.io/badge/unit_tests-800%2B-4CC38A)

<img src="docs/assets/hero.png" alt="NixUra screens: home dashboard, habits to quit, habits to build, AI coach" width="100%" />

</div>

## What is NixUra?

NixUra helps people **break bad habits**, **build good ones** and **look forward to important moments**.

- **Quit counters** run live to the second since the last slip. Each card starts in a deep shade and lightens as the streak grows (0, 1, 3, 7, 14 and 30 days), with a body-and-mind recovery timeline and an optional money-saved tracker.
- **Good habits** have a daily target (for example 8 glasses of water) or run N days a week, with a month calendar, streaks and completion rates. Water habits fill with rising water, and prayer habits turn into a gold card with the five daily prayers.
- **Good-habit reminders** (Android) at the right moment: about 10 minutes after each prayer time (worked out on the phone from your city), every 2 hours when you are behind on water, and for any other habit every 5 hours (or the interval you pick, 1 to 12 h, timed from the last time you logged it) inside your own hours (also past midnight), on by default for every new habit; the sheet warns when your hours fit fewer reminders than the day's goal. Or switch a habit to **At set times** (e.g. 9 AM, 1 PM, 5 PM, 9 PM): exact times you add, change or remove, which do not move when you log (water too; not prayer). Say it in a voice note ("medicine, remind me 4 times a day", "remind me at 3, 6 and 8", "after meals") and the habit gets those times. Two reminders that fall together come 2 minutes apart. Log it straight from the notification ("+1 glass", "Prayed ✓", "Done ✓") without opening the app; each habit has its own daily limit, at any hour you pick, skipped once the habit is done. Each one shows its habit's own icon.
- **Events** count down live, with as many reminders as you like. They can also be imported from Google Calendar or Notion.
- **The coach** works fully offline with rules, and knows what happens to your body after you quit. Signed-in users can opt in to a real AI coach and voice notes, served through a Cloudflare Worker that tries several AI services in turn (only free ones are switched on).
- **On the lock screen (Android, your choice):** an opt-in silent "Today" notification with your progress and what's next, the widgets where the phone offers lock-screen widgets, and "Hide name outside the app" for any bad habit.
- **Home-screen widgets** on Android: a quit counter, a good-habit quick log and an event countdown, drawn like the in-app cards.
- **Private by default:** guests make no network calls. Accounts (Firebase) are optional.

## Screenshots

Taken on the Android app (Pixel 10 Pro emulator) on 2026-12-13 with demo data, version 1.3. The welcome, sign-in and widgets pictures are from November.

### Your day at a glance

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/home.png" width="240" alt="Home dashboard" /><br /><sub><b>Home dashboard</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/quit.png" width="240" alt="Habits to quit" /><br /><sub><b>Habits to quit</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/build.png" width="240" alt="Habits to build" /><br /><sub><b>Habits to build</b></sub></td>
  </tr>
</table>

### Progress and countdowns

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/quit-detail.png" width="240" alt="Quit habit analysis" /><br /><sub><b>Quit habit analysis</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/quit-milestones.png" width="240" alt="Recovery milestones" /><br /><sub><b>Recovery milestones</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/prayer-detail.png" width="240" alt="Prayer habit analysis" /><br /><sub><b>Prayer habit analysis</b></sub></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/events.png" width="240" alt="Event countdowns" /><br /><sub><b>Event countdowns</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/event-detail.png" width="240" alt="Event details and reminders" /><br /><sub><b>Event details and reminders</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/slip-support.png" width="240" alt="Support right after a slip" /><br /><sub><b>Support right after a slip</b></sub></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/water-detail.png" width="240" alt="Water habit analysis" /><br /><sub><b>Water habit analysis</b></sub></td>
  </tr>
</table>

### Rewards

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/reward-moment.png" width="240" alt="A reward earned" /><br /><sub><b>A reward earned</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/rewards.png" width="240" alt="Your rewards" /><br /><sub><b>Your rewards</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/reward-coins.png" width="240" alt="Night Journey coins" /><br /><sub><b>Night Journey coins</b></sub></td>
  </tr>
</table>

### Coach, voice and widgets

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/coach.png" width="240" alt="AI coach" /><br /><sub><b>AI coach</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/coach-chat.png" width="240" alt="A real AI reply with progress cards" /><br /><sub><b>A real AI reply with progress cards</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/widgets.png" width="240" alt="Android home-screen widgets: event countdown, quit counter with money saved, prayer with its five prayers, water" /><br /><sub><b>Android home-screen widgets</b></sub></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/voice-listening.png" width="240" alt="Voice note: your voice draws the hills while you talk" /><br /><sub><b>Say it: your voice draws the hills</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/voice-understanding.png" width="240" alt="Voice note: the sun rises while the AI understands" /><br /><sub><b>The sun rises while it understands</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/voice-review.png" width="240" alt="Voice note: here's what I understood, check or fix each item, then add" /><br /><sub><b>Check it, fix it, add it</b></sub></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/profile.png" width="240" alt="Profile and 30-day scores" /><br /><sub><b>Profile and 30-day scores</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/guide.png" width="240" alt="How NixUra works (in-app guide)" /><br /><sub><b>How NixUra works (in-app guide)</b></sub></td>
  </tr>
</table>

### Adding things

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/add-quit.png" width="240" alt="New quit habit (name recognised)" /><br /><sub><b>New quit habit (name recognised)</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/add-good.png" width="240" alt="New good habit (days a week)" /><br /><sub><b>New good habit (days a week)</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/add-event.png" width="240" alt="New event with reminders" /><br /><sub><b>New event with reminders</b></sub></td>
  </tr>
</table>

### Light theme

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/home-light.png" width="240" alt="Home" /><br /><sub><b>Home</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/quit-light.png" width="240" alt="Habits to quit" /><br /><sub><b>Habits to quit</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/build-light.png" width="240" alt="Habits to build" /><br /><sub><b>Habits to build</b></sub></td>
  </tr>
</table>

### Getting started

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/welcome.png" width="240" alt="Welcome" /><br /><sub><b>Welcome</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/sign-in.png" width="240" alt="Sign in" /><br /><sub><b>Sign in</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/settings.png" width="240" alt="Settings: theme, language, digits" /><br /><sub><b>Settings: theme, language, digits</b></sub></td>
  </tr>
</table>

### Arabic (العربية)

Arabic is a full second language: every screen turns right-to-left, with Arabic text, plurals, dates and optional Arabic digits. Switch it in Settings > Language.

<table>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/home-ar.png" width="240" alt="الرئيسية · Home" /><br /><sub><b>الرئيسية · Home</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/quit-ar.png" width="240" alt="عادات تقلع عنها · Quit" /><br /><sub><b>عادات تقلع عنها · Quit</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/build-ar.png" width="240" alt="عادات تبنيها · Build" /><br /><sub><b>عادات تبنيها · Build</b></sub></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="docs/screenshots/events-ar.png" width="240" alt="مناسبات مهمة · Events" /><br /><sub><b>مناسبات مهمة · Events</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/coach-ar.png" width="240" alt="المدرّب · Coach" /><br /><sub><b>المدرّب · Coach</b></sub></td>
    <td align="center" width="33%"><img src="docs/screenshots/settings-ar.png" width="240" alt="الإعدادات · Settings" /><br /><sub><b>الإعدادات · Settings</b></sub></td>
  </tr>
</table>

## Engineering highlights

| | |
|---|---|
| **One codebase, two platforms** | Domain, data, ViewModels and the entire Compose UI live in one `:shared` Kotlin Multiplatform module. Platform code (notifications, widgets, sign-in SDKs) sits behind `expect`/`actual` and Koin platform modules. |
| **Clean Architecture + MVVM** | A pure Kotlin `domain` (models, calculators, coach engine, notification planner, repository interfaces), a `data` layer (Room, mappers, repositories) and `presentation` (Compose screens, ViewModels, a small hand-written `Navigator`). |
| **Offline first** | Room KMP database at schema version 14 with a migration for every step from v1, checked against real SQLite by `tools/room_migration_check.py`. |
| **Accounts without an SDK lock-in** | Firebase Authentication through its REST API from shared Kotlin (email links, Google, Facebook), with tokens in encrypted storage and a single-flight token refresh. |
| **Serverless backend** | A TypeScript Cloudflare Worker with D1: Notion OAuth with AES-256-GCM encrypted tokens, plus an AI route that falls back through Gemini, Groq, Workers AI, Mistral and OpenRouter, with daily per-user limits. It never sends a name, email or account id to an AI. |
| **Live, battery-friendly widgets** | Classic RemoteViews widgets whose clocks are system `Chronometer`s, re-rendered by one inexact alarm at the next moment the text must change. A pure, unit-tested planner picks the layout from the widget size. |
| **Tested logic** | More than 800 unit tests in `shared/src/commonTest` (day math, streaks, scores, coach replies, habit recognition, notification and widget planning), plus the Worker's own test suite. |

## Project status

| Area | State |
|------|-------|
| Offline quit tracking (Room, MVVM, Koin) | Built and **verified earlier** (30 tests, `assembleDebug` passed on the author's machine before the UI merge) |
| NixUra UI merge + all features below | **Built, run and tested on Android — working properly (owner-confirmed).** First-run bugs fixed: stale Room database crash, screen padding from gesture insets. The Android app is considered feature-complete for the current scope. |
| Pure-logic unit tests (day math, coach, planner, scores, shade ramp, counters) | 71 tests compiled with plain `kotlinc` 2.4.20 and **passed** outside Gradle. They also live in `shared/src/commonTest`. |
| Room v7 schema + migrations | Audited with `tools/room_migration_check.py` (real SQLite: migrations vs entities, backfill, all queries, erase order, import dedupe index) — **OK**. v2 to v3 and v3 to v4 ran on the owner's phone with real data. v4 to v5 (money tracker, imported events) ran on the emulator with real data. v5 to v6 (weekly good habits) and v6 to v7 (coach progress cards) ran on the emulator over an existing install. v7 to v8 (habit theme, water goal; 2026-11-17) passes the check script and unit tests. v8 to v9 (good-habit reminder columns, 2026-11-21) passes the check script and ran on the owner's Oppo over the phase B install. v9 to v10 (hide name outside the app, 2026-11-22) passes the check script and ran on the emulator and the owner's Oppo with every row kept. |
| Accounts (Firebase) | **Works on a phone (owner-confirmed 2026-11-08).** Firebase Authentication: email + password with a verification **link** and a password-reset **link**, Google sign-in and Facebook sign-in on Android. Tested on the owner's phone: creating an account with a new email, tapping the verification link and being signed in, Google sign-in and Facebook sign-in. An email that already has an account gets a clear "already has an account" message. iOS: email + password only, **unverified** (needs `GoogleService-Info.plist` and a Mac). |
| Cloud sync | Signed-in users' quit habits, relapses, good habits (weekly goals included), good-habit days and events back up to **Firestore** (`users/{uid}`, readable fields) and come back on another phone or after signing in again. Newest edit wins; deletes keep only a small marker; coach chats stay on the phone. Security rules in `firestore.rules` (test: `tools/firestore-rules-test`). Works on Android (owner's phone); iOS not compiled yet. |
| User-review redesign (dashboard, sign-in flow, gradients, explanations, chat history, starter guide) | Built and tested on the owner's phone (2026-11-03). |
| Round 3: water fill, card-style widgets, long-press delete with undo, money-saved tracker | Built, tests pass, **seen working on the emulator** (details in DEVELOPMENT_STATUS). Not yet run on the owner's phone. |
| Google Calendar and Notion import | Google works on the owner's Android phone (2026-11-04): Events, Birthdays, Tasks and Holidays for the user's country, each with its own category. Notion connects through a Cloudflare Worker (`workers/notion`); the owner linked a real Notion workspace from the phone on 2026-11-11 (see [Linking calendars](#linking-calendars-google-calendar-and-notion)). Google Calendar on iOS is not built yet. |
| AI coach | **Real AI coach built (2026-11-11), with voice notes and animated progress cards.** Signed-in users always get AI replies (no switch; agreed in the terms at sign-up and sign-in) through NixUra's Worker, which tries several AI services in order (only the free ones are switched on: Gemini, Groq, Cloudflare Workers AI and OpenRouter; Qwen and OpenAI are wired in but off, owner decision 2026-11-28) and falls back to the offline coach; 10 messages and 2 voice notes a day. AI chat and voice notes worked on the owner's phone (2026-11-11), answered by Gemini, with Groq and Cloudflare as working fallbacks. See [AI coach and voice notes](#ai-coach-and-voice-notes). |
| Android home-screen widgets (quit counter, good-habit quick log, events) | **Logic confirmed on a device by the owner** (numbers, live clock, "+"/"-", choosing a habit/event). The **card-style redesign** (widgets mirror the in-app cards, size-aware layouts) and the **"Add to Home screen" buttons** were **seen working on the Pixel 9 emulator on 2026-11-14** (quit counter and quick log placed with "Add to Home screen", events widget from the launcher's picker; see the Home-screen widgets screenshot) but **not yet run on a phone**. 90 pure-logic tests (planner, state mapping, quick-log use cases) compiled with plain `kotlinc` outside Gradle and **passed**. iOS widgets are **not implemented** (planned; need macOS, WidgetKit and an App Group). |
| Lock screen (UX D, 2026-11-22) | **Built and merged (PR #25).** Per-type visibility, hide name, Today, habit icons and the NixUra mark: tested with unit tests and on Android 16 and 17 emulators, installed on the owner's phone. **The lock screen itself and lock-screen widgets have not been seen on a device** (`docs/ux-upgrade/D-lock-screen.md`, section 7). |
| App icon | **Official NixUra icon** (the broken chain with the glowing "i", owner's artwork, 2026-11-14): Android adaptive icon (`mipmap-*/ic_launcher_foreground.png` on `@color/ic_launcher_background`), legacy square and round icons for Android 7, a 512 px Play Store icon (`androidApp/src/main/ic_launcher-playstore.png`) and the iOS 1024 px `AppIcon`. Seen in the emulator's app drawer and splash screen and installed on the owner's phone; iOS not built yet. Inside the app there is no logo tile any more: welcome, sign-in, the top bar and Settings show only the name "NixUra". |
| iOS | **Approved target, not yet built or run.** Shared UI/logic is written for it (Compose host in `iosApp`, `iosMain` actuals). Reminders (events and good habits) are a no-op placeholder until a `UNUserNotificationCenter` implementation is added; prayer-time location is not wired on iOS yet. The app-switcher cover for hidden habit names is written but unverified. "Today" is Android only (iOS has no ongoing notification). Needs macOS + Xcode to verify. |

> **Naming:** the app is **NixUra** everywhere: launcher label, Gradle project, iOS app name, docs. The app id is `com.adhamelgendy.nixura` (Android `applicationId`, Kotlin packages, iOS bundle id). It replaced the placeholder `com.example.reclaimapp` on 2026-11-05; an install of the old id is a different app to the phone, so uninstall it. The id must never change after publishing to a store.

If you are an AI assistant or new developer: read [AGENTS.md](AGENTS.md), then [docs/DEVELOPMENT_STATUS.md](docs/DEVELOPMENT_STATUS.md) (what happened, what is unverified, what is left).

## Features

The four main tabs (Home, Quit, Build, Events) are swipeable pages; the bottom bar has a water-droplet selection indicator that follows the swipe. The AI Coach opens full-screen from the bar. See [docs/agents/agent-1-handoff.md](docs/agents/agent-1-handoff.md).

All screens use the NixUra palette, dark theme by default: a layered night sky behind the app (one navy colour with far stars and a faint milky band, nearer stars, a few twinkling ones and an occasional meteor) that moves a little with scroll and tilt, with frosted cards, nav bar and chat input over it; Settings > Appearance > "Night sky background" switches it off for plain navy `#1D1A39`; "Glass nav bar" (on by default) makes the bottom bar frosted glass, blurring the page under it, with the sky on or off; off, the bar is solid. There is a light theme switch in Settings. Screens slide and rise on navigation, tappable things dip under the finger, and everything falls back to plain fades with "remove animations". For a product overview aimed at investors, see [docs/FEATURES.md](docs/FEATURES.md).

| Screen | What it does |
|--------|--------------|
| First-run guide | Teaches by doing, not by a tour (`presentation/guide`, plan in `docs/ONBOARDING_GUIDE_PLAN.md`). **Intro:** once per device (after sign-in or as a guest), four skippable pages (quitting with the card that lightens from night to day; good habits and events; the coach with a sample quit card and its Craving? button, guest vs signed in, privacy; a rewards teaser: the first Night Journey coin and the first Dawn Badge, plus a locked "?" for the rest), then "What do you want to change first?": Quit / Build / Count down / **Just say it** (the voice note: say what you want to quit, build or count down to and the AI adds it after you check the list; guests are asked to sign in), plus the optional name. Opens the real form or the voice sheet. **First-visit tips:** one spotlight bubble at a time, at most two per screen, the first time its element is on screen (Home scores and the voice mic, a quit card, the recovery timeline, a good-habit card, the calendar, an event, the coach's mode line with guest/AI text, the Profile scores); "Got it" or a tap on the highlight stores it. **Form tips:** a one-time hint at the top of the add quit / good habit / event forms. **Getting started card** on Home: start a quit counter, log a good habit, count down to an event, open a timeline, say it (voice), talk to the coach, put a counter on the home screen (Android); ticks come from the data or from doing it, Hide any time. Progress is per device in `preferences` (`guide.*` keys, no migration). Replay the intro, the screen tips and the card from Help. |
| Habit themes | Every good habit stores a theme detected from its name when saved (water, prayer, walk, workout, reading, sleep, or default; English, Arabic and typos through the existing recognizer). `domain/theme/HabitTheme` + `HabitThemeDetector`; colours, icon and animation kind in `presentation/appearance/HabitThemeVisuals`. Water habits also store a daily goal in ml (`WaterGoal`, shown in litres or cups). |
| Add Good Habit animations | While a name is typed (400 ms debounce, `GoodHabitsViewModel.previewTheme`), the matching theme plays behind the form: water pours from the top, fills the whole page with two layered waves, then bubbles rise and a fish swims by (tap = ripple, slight tilt from the accelerometer, drains when the name changes, haptics on pour and full); walking footprints, a workout character (a man walks in, does dumbbell curls and a double-biceps flex, then walks off, standing in the empty space under the form; a Lottie file played with Compottie, mirrored in RTL), fluttering pages, a night sky, and soft gold rays for prayer. One reusable `HabitThemeBackdrop` in `presentation/components/themeanim` (one scene file per theme). Still frames with "remove animations"; directional scenes mirror in RTL. Logging a workout (+ on a workout-themed card, Build tab or Home) plays a short scene over the card, a different workout each log, in turn: barbell squats, dumbbell curls with a flex, the bench press (side view), dumbbell curls without the flex, and jump rope with a trip and a double-under (`WorkoutLogScene`, `WorkoutCardScene`; undo stops it; skipped with "remove animations"). He gets a little bigger for each week of the habit's streak, four sizes in all, worked out from the streak and never stored (`WorkoutGrowth`). |
| Daily water goal | For a daily water habit the form shows a goal card under the name: Liters/Cups, goal 250 ml to 6 L (default 2 L / 8 cups), cup size 100 to 1000 ml (default 250 ml). Stored in ml; switching units never changes it. Cards, the Home row and details show "1.25 / 2 L" or "5 / 8 cups" with a "+1 cup" / "+250 ml" button (`presentation/goodhabits/water`). |
| Home loading | While the lists are read, Home shows skeleton cards shaped like the real ones (only if it takes over 300 ms, then a crossfade). `components/Shimmer.kt` (`Modifier.shimmer()`, sweeps right to left in RTL, still with "remove animations"). |
| Landing | Shown when signed out. NixUra brand, "Let's Nix the bad Aura" where "bad Aura" blows away as ash and returns on a loop (Arabic: «لنمحُ الهالة السلبية», with «الهالة السلبية» blowing away) (stays still with "remove animations"), Get Started opens sign-in. "Continue as guest" warns that data stays on the phone only and the app runs completely offline. If a session ended and the last account's data is still on the phone, it offers Sign in or Start empty, so a guest never sees that account's data. Always dark. |
| Sign-in and account forms | Animated brand backdrop, form on a glass card, icons in the fields, eye icon for password visibility. Sign-in and create-account offer Google and Facebook as their logo buttons side by side under an "or" divider (Facebook only when configured), plus "Continue as guest" when signed out. A new account gets a verification link by email; the "Check your email" screen moves on by itself once it is tapped. "Forgot password?" mails a link to Firebase's page for choosing a new password. Switching between Sign in and Create account never stacks copies of the screens. Always dark. |
| Account sheet | Tap your picture at the top of any tab: name, email and sync status, Profile, Settings, and one-tap Sign out, or Sign in and Create account for guests. Going Back from Profile or Settings returns to the sheet. Account is reached from Settings. |
| Home | Dashboard: greeting (a long name wraps to a second line beside the mic); a sign-in banner for guests; a "This week" card with two progress rings and Momentum in the middle (captioned "Breaking free and Discipline together"), each part tappable to see how it was calculated; one-tap good-habit rows that fill with green; quit cards; next event; a short coach thought. Between midnight and 5 am ("Up late") the quit cards move to the top. Each section has a "See all" link. With no data yet, one "Start with one thing" card replaces the empty sections. |
| Quit (bad habits) | Long-press any card (quit, good, event) to delete it: a sheet, a confirmation that names it, then "deleted · Undo" for 5 s; the delete removes its history and syncs. Cards with live days/hours/minutes/seconds. Each card is a gradient running from where the streak has been toward the shade it is growing into, and lightens over 0/1/3/7/14/30 days. Pick your own card color (starts ~30% brightness of it, ends in a light tint) or use the default brand colors. Card text is light or dark by whichever has the higher contrast on the card color. Under the name: the **next milestone** with the time left (1, 3, 7, 14, 30, 60, 90, 180, 365 days, then every year; no stage dots); "Your longest streak yet" while the current streak is the record. Each quit card (Quit tab and Home) has a **⋯ button** and long-press with the same sheet: **I slipped** (asks first in a calm, non-alarming dialog, records the relapse, then opens the **support sheet**: a comfort message that fits the moment, your own numbers, "How are you feeling?" chips, and *Talk it through* (opens the coach on that habit with what you feel), *Breathe 1 min* (guided 4-in, 6-out breathing) or *I'm okay*; the next check-in becomes a private "new day" note), **Edit habit**, Delete; and a compact **"Craving?"** button that opens the coach already on that habit and sends "I'm having a craving for ... right now". "Longest streak" uses words ("5 days") like the detail screen. A card at the top shows the **clear time of all quit habits added up**, the habit clear the longest, and the total saved in the cards' exact format (when all money trackers use one currency; otherwise the number of habits). On the Quit tab, **long-press a card and drag it** to change the order (saved, kept after a restart); the ⋯ button opens the options there. A skeleton shows while the list loads. |
| Quit habit analysis | Money saved this streak (live), units not consumed, daily cost and a bar per clean streak; big counter, progress to next shade ("in 7 days" rounds up), one record card (best streak · slips · since, tap each for what it means), coach note, **"What happens if I stop for..." explorer** (chips + custom time, unverified), body & mind recovery timeline (folded to the next step, "See the full timeline" opens it: a vertical rail: reached steps ticked in green, the next step highlighted with a pulsing ring, live countdown and progress, later steps in grey; older reached steps fold behind a "+N" node; the pulse stays still when the phone reduces motion), **relapse calendar** (a month calendar like the good habits': days with a slip marked in a warm plum, "N slips this month", tap a marked day for the exact time of each slip that day; days before tracking began look inactive), a pencil to edit and a ⋯ sheet like the card's long-press (I slipped, Edit habit, Hide name outside the app, Add to Home screen, Delete with confirmation and Undo), the "a slip is not a failure" note only once a slip is recorded (under the calendar), and a bar pinned at the bottom: **Craving? Talk it through** (opens the coach about this habit) and **I slipped** |
| Add/Edit quit habit | Name (typo-tolerant, EN + AR recognition picks the knowledge category; "Did you mean ...?" chip; offers to move a clearly good habit to Build; "You're already tracking X · Open X" when the name or a confidently recognised category matches a quit habit, never blocking), a quiet coach card (category, first milestone, safety note, "More about this"), backdated start right under the name ("When was the last time?", repeated on the button), color picker + shade preview. Back with a typed name asks "Discard this habit?". Edit shows "Counting since <date, time>" (read only). For habits that are bought and counted (cigarettes, vaping, shisha, soft and energy drinks, coffee, tea, alcohol, fast food) an optional **money-saved tracker**: what exactly, per cigarette or per pack (with pack size), units per day, price, currency (16 offered; default = the phone's currency, else EGP). |
| Build (good habits) | Daily target counters (+/-), or **weekly habits** ("N days a week", 1-7, any days, Saturday to Friday, a day counts once; e.g. medicine 3 days a week): the card fills with the week's progress, shows this week's days and a streak in weeks. Water habits (recognised from the name, typos and Arabic included) fill with **rising water**, a gentle wave, and a light sweep when full; other cards fill with more green on every tap and is solid green with a small bounce once the target is reached. A strip of this week (Saturday to Friday, days still to come dimmed) on every card, tappable streak. Tab header "Replace the old / Habits to build". **Long-press a card on the Build tab and drag it to reorder** (the order is saved and synced, Home's "Building" list follows it; TalkBack gets Move up / Move down; the card's options are on the detail screen's ⋯, and Home rows still open them on long-press). Add form: quick picks (Drink water, Morning walk, Workout, Meditate, Pray) that fold away once a name is typed, "Give it a name first" under the disabled Add button, and "How often": Every day or Days a week ("How many days"); for a water habit the water goal takes the Daily target row's place and the page's chips, switches and steppers turn deep water blue (prayer turns gold). Same name as a habit you have: a frosted strip with "Open <habit>" and "Add a second card" (never blocks). Back with unsaved changes asks "Discard your changes?". Weekly reminders (`domain/calculator/WeeklySchedule`): every day until it is done, then rest days spread from that day ("Rest day · next one Wednesday"); a missed due day brings back daily reminders; a week that can no longer be finished is still reminded every day with encouraging words; with "Pick the days myself", reminders come on the picked days plus one heads-up the day after a picked day goes undone. |
| Good habit analysis | Same fill on today's card, a reminder line under it ("Reminders: On · every 2 h", tap to change), four stat tiles (streak, best, times done, days completed as "x of y days so far"; weeks for weekly habits) and a card with the 7-day share ("Since you started" for a habit under a week old) and the 30-day share, which says "Shows in N days" until the habit is 30 days old (weekly: 4 weeks), header with pencil and ⋯ (the card's long-press sheet, Delete included), month calendar coloured by the habit's theme (water blue, prayer gold, others green) in steps from "less" to "more" with a legend, weeks starting on Saturday (water says "Less water / More water"), tap any past day to correct it. Every figure explains itself when tapped. |
| Events | The list leads with the next event as a live countdown card (with "By then: N days clear of <quit habit>" when a quit streak is running); later events are compact "18 days to go" rows grouped This week / This month / Later, and past events fold into one "Past events (n)" row. Dates in the current year drop the year. The empty state also offers "Import from a calendar". Imported Google Calendar and Notion events show a small source badge; their title and date are edited at the source, their category and reminders here. The event form shows a live preview of the card; name, date, category and reminders are all saved together with Save (Back with unsaved changes asks first); Add to Home screen and Delete are in the header ⋯ menu. Multiple reminders per event: list with edit, remove + Undo, quick presets and custom lead times, validation, and a notice when notifications or exact alarms are blocked |
| AI Coach | **Full-screen** (top bar and bottom nav hidden; compact header with back arrow, mode line, chat history and new chat; system back returns to Home). A new chat opens with a short welcome card (one line with the key numbers highlighted, your stats, four big starting points); until you write in a chat its greeting is rewritten each time it opens, so it always matches your current habits and name. Offline chats kept as a history on this phone (not synced; open, continue or delete them), "today's focus" strip you tap to pick which quit habit to talk about (the coach then uses that habit's data), quick prompts (incl. "What happens if I stop for...", answered from the habit's timeline for any duration, EN/AR, typo-tolerant; unverified), craving/relapse/progress/body/plan replies, crisis safety reply |
| Prayer habit | A good habit whose name means prayer ("pray", "Salah", "namaz", Arabic صلاة, typos allowed; `PrayerHabitDetector`) sets itself to **5 a day**, the add form turns amber gold from the very top of the screen to the very bottom (system bars included), with a star pattern, a crescent and a mosque in a golden dawn, and a polished-gold "Add habit" button (halo, gloss, engraved edge, a star at each end, a looping light sweep; `PrayerGoldButton`); the card is a gold Islamic-art card: night sky with an eight-pointed-star pattern, a crescent, a mosque silhouette in a golden dawn that grows with every prayer, a mihrab-arch badge, a double gold frame with corner stars, a light that loops across endlessly, five mihrab arches (Fajr, Dhuhr, Asr, Maghrib, Isha) that turn gold with a tick, star-shaped buttons, and a burst of golden stars on every counted prayer; solid gold when all five are done. Honours "remove animations". Code in `presentation/components/IslamicArt.kt` and `PrayerGoldWash.kt`. The home-screen widget of a prayer habit is drawn with the same code (still picture: no shine loop or burst). |
| Hide name outside the app | A switch per bad habit (add/edit form, long-press sheet). Notifications, widgets and the recents preview (Android 13+) drop the name, the category's text and icon and the tracked item. Days, streak, money and colour stay. Inside the app nothing changes. Synced. Limits: it still shows that something is being quit, Android's notification history keeps older ones, and the name still syncs and reaches the AI coach if allowed. |
| Today on the lock screen (Android) | Opt-in, silent, ongoing: a progress ring per good habit in its card colour (collapsed: small rings with the habit's glyph, or its first letter when the app does not recognise it, and the next reminder's time; expanded: up to two rows of four rings with the count inside and the name under, a ninth habit and beyond as one "+N" ring), then the next reminder, the nearest event's timing and optionally the longest quit streak (never an event's or quit habit's name), "+1 glass" or "<prayer> prayed ✓", and "Hide today". A good habit's long-press sheet has "Show in Today notification" to leave just that habit out (on this phone); the whole notification is turned on or off in Settings. Not pinned: it can be swiped away and then returns tomorrow. |
| Category glyphs | Every habit card and widget shows an icon for its kind, worked out from the name (cigarette for smoking, burger for junk food, phone for social media, drop for water, dumbbell for workout, book for reading, mihrab arch for prayer...); a shield (quit) or a leaf (build) when the name is not recognised. `domain/recognition/HabitTopic.kt`, icons in `presentation/components/TopicIcons.kt`. |
| Home-screen widgets (Android) | Three resizable widgets drawn like the in-app cards: **Quit counter** (same gradient and corner glow as the card, money saved in whole units on the large size, everything centered, glyph badge, habit name, days + live clock with DAYS/HRS/MIN/SEC labels (6.5 sp, same size as on the events widget; the hours field is always shown, "0" in the first hour of a day; the label cells are measured from the real clock text so HRS/MIN/SEC are centered under their digits), longest streak; no category line and no stage row), **Good habit quick log** (fills like the card: green, or a still picture of the water level for water habits, redrawn on every change; today's count, "-" and "+" buttons that record without opening the app, progress bar, this week's strip (Saturday to Friday), streak row; the week strip has priority over the day streak row, which has priority over the progress bar; the quit and good widgets use only 8 dp of inner padding so more rows fit), **Events** (category, title, date without the year, countdown / count-up; **no reminder count**, reminders stay in the app). Tap opens the habit or Events. Choose the habit/event when placing the widget, or press **"Add to Home screen"** in a quit or good habit card's long-press / ⋯ sheet, or on an event's edit screen (the button at the bottom of the habit detail screens was removed on 2026-12-12, owner request): the launcher then shows its own placement UI, where you pick the page/position and can resize or move the widget afterwards. Layout adapts to size (stacked, one row, two compact lines); quit and event titles are never hidden and their optional rows only appear when they fit; on the one-row quit widget (3x1) the name is made smaller (after dropping the badge) rather than broken in the middle of a word. A prayer habit's widget is the gold prayer card (arch badge, star buttons, prayer arches with names, mosque). Follows the app's dark/light setting. |
| Profile | Opened from the account sheet. A compact header (picture, name with a pencil to edit, "Since <month year>", age and gender, email); the edit form has name, age and gender (Male / Female, optional; age and gender stay on this phone). "Last 30 days": the "Breaking free" and "Discipline" scores, each with a trend line and the change over 30 days (tap to see how each was calculated, habit by habit). A Rewards row with the count earned and the days to the next reward, and four Totals tiles (clear days, best streak, check-ins, days with NixUra). Settings is in the account sheet. |
| Account | Settings > Account, built like Settings (icon, title and hint on every row): who is signed in; **Cloud sync** status with Sync now; **Sign-in and security** (change password, only for accounts that have one; sign out); **Legal** (Privacy Policy, Terms of Use); **Danger zone** (delete account; Google/Facebook accounts confirm without a password). Signing out uploads pending changes, then clears the phone. Guests see Create account / Sign in and stay completely offline. Buttons never cut their label: a long one wraps, and a dialog with long labels stacks its two buttons. |
| Choosing times | Scrolling wheels for every time in the app: hour and every minute (both wrap around) with AM/PM, a habit's custom start (days and hours) and how long before an event to remind. Goal counts keep +/-. |
| Arabic and right-to-left | The whole app in Arabic (friendly Modern Standard Arabic): every screen, dialog, error, notification, widget, the starter guide, the offline coach's replies and every habit's recovery timeline, tips and safety notes. Settings → Language: **English / العربية / System default**, applied at once without a restart; on Android 13+ it is also the app's language in the phone's settings (`LocaleManager`, `res/xml/locales_config.xml`). Arabic turns the layout right-to-left (pager, bottom bar, calendars with Saturday first, mirrored back arrows and chevrons), uses IBM Plex Sans Arabic (OFL, bundled through Compose resources) with taller lines, Arabic counts (يوم / يومان / 3 أيام / 11 يومًا) and dates (الثلاثاء، 20 أكتوبر 2026 · 8:30 م). Settings → Digits: 123 or ١٢٣ (display only). `presentation/locale`, `domain/locale`, `ArabicStrings`, `domain/coach/catalog/ar` |
| Launcher shortcuts (Android; iOS quick actions unverified) | Long-press the NixUra icon: **🥺 Don't delete NixUra!** (funny, light-guilt screen with your real longest streak, water goal and backup state; buttons Fine, I'll stay / Tell me what's wrong / Uninstall anyway, all the same size), **🐛 Bugs or issues?** (describe the problem, optional category; opens a prefilled email to adhamelgendydev@gmail.com with app version, phone model and system version; signed-in users also save a copy to Firestore `bugReports`, create-only), **💡 Need help?** (opens "How NixUra works"), **🧠 Talk to your AI Coach**. Static shortcuts in `res/xml/shortcuts.xml`, EN + AR labels; screens in `presentation/support`. Details: [docs/ux-upgrade/A2-app-shortcuts.md](docs/ux-upgrade/A2-app-shortcuts.md). |
| How NixUra works (Help) | Eleven offline topics, every part of the app in short sections (quitting, building, events and reminders, Home and scores, say it, the coach, rewards (a teaser: how coins and badges are earned, one example of each, the rest left to find; opens the rewards screen), notifications and lock screen, widgets and shortcuts, account/sync/privacy, language and look), each with "Show me in the app" (opens the screen and plays its tips again) or a link to Settings/Account; search over topics and the 10 quick answers (EN and AR, Arabic letter variants folded); replay the intro, show the screen tips again, show the Getting started card; "Report a problem". Reached from the account sheet (tap the profile picture), Settings › About and the launcher shortcut. `presentation/support/HelpScreens.kt`, text in `Strings.helpTopics`. |
| Settings | Reached from the account sheet. Five sections, every row with an icon, a title and a short hint: **Account** (account row showing the signed-in email, Calendars: link Google Calendar or Notion), **Appearance** (Dark/Light, language: System default, English or العربية, Digits 123 / ١٢٣, and "Night sky background" and "Glass nav bar", both on by default, per device), **Notifications** (switch + daily check-in time + "Notification types", a link to Android's per-type settings), **Privacy and data** (erase all data; since 2026-12-03 there is no AI coach switch and "Share anonymous usage stats" moved to one quiet line under Settings > Account > Privacy Policy: Firebase Analytics, on by default since 2026-11-23, can be turned off, per device; logs which screens are opened and a fixed list of main actions, never names, ids, notes, chats or habit categories), **About** (How NixUra works, **Rate NixUra** (opens the Play Store page; hidden on iOS until the App Store id exists), version). |
| Streak rewards | Rewards for every habit, worked out from its history (never stored, so they follow sync): **Night Journey** coins for quit habits and **Dawn Badges** for good habits at 1, 3, 7, 14, 30, 60, 90 days, 6 months and 1 year (weeks for weekly habits); a comeback token (Suhayl / Rise) after 3 days back from a slip, at most once every 30 days; **Further Than Ever** when a streak after a slip passes the old best (at least 3 days). A new reward pops up on the corner of Home's progress card; a tap opens the rewards screen, where each new one plays once, full screen ("Keep it"), with Play again from its sheet. Also reachable from Profile. Every reward shows the habit it was earned for (its name, colour and icon). `domain/reward`, `presentation/journey` |
| Store rating card | After a good moment (a good habit's goal reached), Google Play's own rating card (In-App Review) may appear over the app, 1.5 s after the goal animation. Only after 7 days of use and 5 goals, never within 3 days of a slip, at most 3 times, 120 days apart, never again after "Rate NixUra" in Settings; Play also limits it. No "Do you like the app?" question first (store rule). iOS uses StoreKit (unverified). `domain/review`, `androidApp/.../review/AndroidAppReview.kt` |

Notifications: event reminders, streak milestones, a daily check-in and good-habit reminders with buttons (prayer, water, any habit every few hours until done; see `docs/ux-upgrade/C-reminders.md`). **Android:** implemented with `AlarmManager`, restored after reboot and re-planned after a time-zone or clock change. Six channels (Events, Good-habit reminders, Quit progress, Coach, App & account, Today on lock screen; only the first two make sound), each type with its own colour, each good habit with its card's icon (otherwise the NixUra mark). On a locked phone good habits and Today show in full; events, coach and milestones follow the phone's setting with a neutral version. Each is bundled per type, and a tap opens the event / habit / Coach. Permission is asked in context (adding a reminder, turning reminders on) with a short reason first, never at launch; when Android will not ask again the app links to system settings. One notification layer: `notifications/NixNotifications.kt` (see `docs/ux-upgrade/B-notifications.md`). **iOS:** not implemented yet (planned with `UNUserNotificationCenter`).

## Roadmap (what remains)

Publishing on Google Play: step-by-step guide and status in [docs/PLAY_RELEASE.md](docs/PLAY_RELEASE.md); store listing text and graphics in `docs/store/`.


Everything above is working on Android. The owner's remaining work, in no fixed order:

1. **Fine-tune the UI.** Polish spacing, typography, animations, small-screen and light-theme details across all screens.
2. **AI coach: try it signed in on a phone, add the API keys** (see [AI coach and voice notes](#ai-coach-and-voice-notes)). Later: a paid plan for more than the free daily uses, voice notes on iOS, and an AI model that runs on the phone itself.
3. **Richer knowledge about specific bad habits, understood from free text.** Add curated info (effects, withdrawal, recovery timeline, tips, triggers) for many more habits, and recognise a habit however the user typed it (synonyms, typos, different phrasing, multi-word names, other languages) so each habit feels personalised: the habit card, analysis screen, coach replies and milestones adapt to it. Today the coach matches the name by simple keyword category (`HabitKnowledgeBase`); this item generalises that. *Round 2:* a catalog of 20 substance, food and drink habits with dense hour/day timelines is written (`domain/coach/catalog/SubstanceCatalog`, unmerged and unverified, see `docs/DEVELOPMENT_STATUS.md`), and a catalog of 28 behavioural, screen, mental and body-reflex habits (`domain/coach/catalog/BehaviorCatalog`, unmerged and unverified, same file).
4. **Make the app work on iOS.** Build and run `iosApp` on a Mac, fix first-run errors, implement iOS notifications, verify layout/status bar on a real iPhone, then TestFlight.

Smaller backlog (not blocking): an owner review of the Arabic wording (list in HANDOFF.md), Arabic legal texts, accessibility labels, store readiness (privacy policy, store listing; the app id and the launcher icon are done), more tests, backup/export. Widgets: Android done (see Status), **iOS widgets planned** (WidgetKit + App Group, needs macOS). Details: [docs/DEVELOPMENT_STATUS.md](docs/DEVELOPMENT_STATUS.md).

## Visual identity

| Color | Hex |
|-------|-----|
| Deep navy | `#1D1A39` |
| Deep purple | `#451952` |
| Muted plum | `#862549` |
| Rose | `#AE445A` |
| Warm orange | `#F39F5A` |
| Blush pink | `#E8BCB9` |

Semantic tokens (dark/light) are in `presentation/theme/NixColors.kt`. UI was adapted from a v0 design ("NixUra UI", a Next.js mock-up) into Compose; icons are drawn in code (`components/NixIcons.kt`); the settings gear is the official Material "Settings" icon from `material-icons-core`. Icon libraries are allowed.

## Technology stack

| Technology | Version |
|------------|---------|
| Kotlin | 2.4.20 |
| Compose Multiplatform | 1.12.1 |
| Android Gradle Plugin | 9.1.1 |
| Material 3 (Compose) | 1.12.0-alpha03 |
| Room KMP / KSP | 2.7.2 / 2.3.12 |
| Koin | 4.0.1 |
| Compottie (Lottie player for Compose Multiplatform; the workout theme character and card scene) | 2.3.3 |
| Firebase BoM (Analytics only; accounts use the Firebase Auth REST API from shared code) / google-services plugin | 35.1.0 / 4.5.0 |
| Credential Manager / Google ID (Google sign-in) | 1.6.0 / 1.2.1 |
| Facebook Login | 19.0.1 |
| Material icons core (`org.jetbrains.compose.material:material-icons-core`, used for the settings gear) | 1.7.3 |
| minSdk / compileSdk | 24 / 37 |
| Notion Worker (`workers/notion`): Wrangler / jose / TypeScript, on Cloudflare Workers + D1 | 4.150.0 / 5.9.6 / 5.6.3 |

## Architecture

Single `:shared` module, Clean Architecture + MVVM:

- **`domain`** (pure Kotlin): `model`, `calculator` (streaks, scores, counters, good-habit stats), `time` (calendar math), `coach` (offline coach + knowledge base; `coach/catalog` holds curated per-habit data, e.g. `SubstanceCatalog` for substances, food and drink and `BehaviorCatalog` for behavioural, screen, mental and body-reflex habits), `recognition` (typo-proof habit matching + good/bad classification), `notification` (planner, scheduler interfaces), `reminder` (good-habit reminder planner, offline prayer times, notification-button handler), `widget` (widget states, nearest-event selection, refresh planning, size-to-layout planning, the `WidgetPinner` port; plain Kotlin shared with the Android widgets), `repository` interfaces, `usecase`.
- **`data`**: Room entities/DAOs/migration (`data/local`), mappers, repository implementations. `data/auth`: accounts on Firebase Authentication through its REST API (`FirebaseAuthApi`, `FirebaseAuthRepository`, `FirebaseSession` for the 1-hour ID token and its single-flight refresh), shared by Android and iOS; tokens stay in `SecureStore`.
- **`presentation`**: `screen`, `components`, `theme`, `strings` (all UI text; a plain `open class`, not a giant data class, see Troubleshooting), `navigation` (tiny `Navigator`, no nav library), ViewModels per feature.
- **`di`**: Koin `appModule()`; platform modules provide the database, `NotificationScheduler` and `NotificationPermissionGateway`. The Android platform module also registers the widget use cases (`LoadWidgetStateUseCase`, `Increment/DecrementGoodHabitTodayUseCase`, `ObserveWidgetDataChangesUseCase`); the Android `WidgetPinner` is loaded by `NixUraApplication`, and the UI hides "Add to Home screen" when no `WidgetPinner` is bound (iOS).
- **`:androidApp`**: `NixUraApplication` (starts Koin), `MainActivity`, `notifications/` (alarm scheduler, receivers, permission bridge, reminder buttons `ReminderActionReceiver`, the daily `ReminderRefreshWorker`, `AndroidDeviceLocation` for prayer times). Widgets: `widgets/` (three `AppWidgetProvider`s, `WidgetRenderer`, `WidgetUpdater`, quick-log / system / pin receivers, `WidgetConfigActivity`, `AndroidWidgetPinner`); `MainActivity` also handles widget deep links; `NixUraApplication` starts the widget updater and registers the Android `WidgetPinner` binding. Layouts `res/layout/widget_*.xml` are generated by `tools/gen_widget_layouts.py`.
- **iOS**: `shared/src/iosMain` (`MainViewController`, database builder, `platformModule()`, UTC offset, system bars) and `iosApp/` (SwiftUI `ContentView` hosting the Compose view controller; framework name `Shared`).

Database: Room **version 14** (`MIGRATION_1_2` … `MIGRATION_13_14` in `data/local/Migrations.kt`; v14 adds the nullable `reminder_times` on `good_habits` (set reminder times, "540,780"; null = every interval, synced); v13 adds `sort_order` on `habits` and `good_habits` (the order cards are dragged into; filled with the old created-at order, synced); v12 adds `reminder_interval` on `good_habits` (null = the default: 2 h water, 5 h others); v11 adds `weekly_days` on `good_habits`; v10 adds `habits.hide_name_outside`; v9 adds `reminder_enabled`, `reminder_time`, `reminder_window_start`, `reminder_window_end`, `reminder_paused_until` on `good_habits` (null = not chosen, the defaults apply); v8 adds `theme`, `water_goal_ml`, `water_serving_ml`, `water_unit` on `good_habits` (null for old rows; the theme is detected once on first read); v5 adds the `cost_*` columns on `habits` and `source`, `external_id`, `external_updated_at`, `all_day` on `events`; v6 adds `weekly_target` on `good_habits`, null = daily; v7 adds `visuals` on `coach_messages`). Tables: `habits`, `habit_events`, `good_habits`, `good_habit_logs`, `events`, `coach_conversations`, `coach_messages`, `preferences`.

The coach is behind `CoachResponder` (`RuleBasedCoachResponder` today). A real AI is a second implementation; see the upgrade guide.

## Project structure

```
NixUra/
├── AGENTS.md                      # entry instructions for AI agents
├── androidApp/                    # Android app: Application, MainActivity, notifications, manifest
├── docs/
│   ├── screenshots/               # app screenshots used in this README
│   ├── assets/                    # README icon and hero banner
│   ├── PROJECT_CONTEXT.md         # product + architecture reference
│   ├── DEVELOPMENT_STATUS.md      # what happened, what is verified, what is left
│   ├── agents/agent-1-handoff.md  # swipe tabs, droplet nav bar, reminder edit/remove (unverified, see file)
│   ├── agents/agent-2-handoff.md  # accounts: backend, email OTP login, token security, privacy docs
│   ├── agents/agent-3-handoff.md  # cloud sync: rules, verification state, known limitations
│   ├── PHASE2_ARCHITECTURE.md     # original architecture (see addendum at the end)
│   └── AI_COACH_UPGRADE.md        # how to make the coach a real AI (free options)
├── firebase.json, .firebaserc     # Firebase Hosting config (project nixura)
├── hosting/public/                # nixura.web.app: email-link page (auth/action), home, 404, /privacy, /terms, /delete-account
├── iosApp/                        # iOS app: Xcode project + SwiftUI host that embeds the shared Compose UI
├── workers/notion/                # Cloudflare Worker: Notion link and the AI coach (free AI chain, daily limits); see its README
├── tools/room_migration_check.py  # validates the migrations + DAO SQL against the entities (python3, no deps)
├── tools/phone_link.ps1           # Windows dev helper: keeps USB phones linked to the local backend (adb reverse)
├── shared/src/{commonMain,androidMain,iosMain,commonTest}/kotlin/com/adhamelgendy/nixura/
└── .cursor/skills/                # workflow skills (onboarding, feature dev, verification, handoff)
```

## Build and run

```bash
# Windows
gradlew.bat :androidApp:assembleDebug
# macOS / Linux
./gradlew :androidApp:assembleDebug
```

Prerequisites (Android): JDK 11+, Android Studio or Android SDK.

### iOS (macOS only)

Prerequisites: a Mac, Xcode, and the Kotlin Multiplatform tooling (Android Studio with the KMP plugin or IntelliJ is optional; Gradle works from the terminal).

```bash
# compile and link the shared framework for the simulator
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
# unit tests on the iOS simulator
./gradlew :shared:iosSimulatorArm64Test
```

Then open `iosApp/iosApp.xcodeproj` in Xcode, pick a simulator or a connected iPhone, set your signing team under Signing & Capabilities, and press Run. Xcode's build phase calls Gradle to build the `Shared` framework. Sharing with testers: TestFlight needs a paid Apple Developer account; a free Apple ID can install on your own connected device but the app expires after 7 days. iOS has **not been built yet**, so expect some first-run fixes.

### Troubleshooting: "Room cannot verify the data integrity"

`IllegalStateException: Room cannot verify the data integrity ... Expected identity hash: X, found: Y` means the
database file already on the device/emulator was created by an earlier build whose v2 schema differed from the
current one (the schema changed while the version stayed 2 during development). It is not a compile error.
Fix: uninstall the app (or Settings > Apps > NixUra > Storage > Clear data, or `adb uninstall com.adhamelgendy.nixura`)
and run again. Destructive fallback is deliberately **not** enabled, so release data is never wiped silently.
Once the app ships, any schema change must bump the version and add a migration.

### Troubleshooting: `VerifyError ... StringsKt.<clinit> ... expected N argument registers`

The app crashes at launch with `Verifier rejected class ...presentation.strings.StringsKt`. Cause: `Strings` must stay a plain `open class` with `open val` members in its body. As a `data class` with one constructor parameter per string (256+), `Strings()` compiles to a ~265-argument constructor call that D8 mis-encodes. Fix: keep new strings as `open val` members of `Strings` (never as constructor parameters); Build > Clean Project, then run. Languages are subclasses that override only what differs.

### Troubleshooting: content does not fill the screen

If screens show large gaps on all sides, the root layout is reserving system *gesture* insets. `AppRoot` (`presentation/screen/AppShell.kt`) must use `windowInsetsPadding(WindowInsets.safeDrawing)`, not `safeContentPadding()`.

### Troubleshooting: Google Calendar Connect fails

Read the reason with `adb logcat -s NixUraGoogleAuth Auth Auth.Api.Credentials` while you tap Connect. The app logs Google's status code there, never the token or the account.

- `UNREGISTERED_ON_API_CONSOLE` or "This android application is not registered to use OAuth2.0": no Android OAuth client matches the package name and SHA-1 of the key that signed this build (the app says "isn't set up in this build yet"). Fix step 4 of [What you need to do: Google Calendar](#what-you-need-to-do-google-calendar). Check the SHA-1 of the installed build with `apksigner verify --print-certs app.apk`.
- "Google Calendar wasn't connected": the consent screen was closed without choosing.
- "You're offline" after a long spinner: Google's own services on the phone timed out (`getToken() -> NETWORK_ERROR`, 30 s). Try again on a stable connection.
- "Google access wasn't granted": Google refused. The usual causes are an account that is not a test user while the app is in Testing, or `calendar.readonly` missing under Data access; the log line has the exact status.

## Accounts (Firebase)

Accounts live in the Firebase project **`nixura`** (Spark plan). The app talks to Firebase Authentication through its REST API from shared Kotlin, so Android and iOS share one implementation; the Firebase SDK is only used on Android for the anonymous usage stats (on by default since 2026-11-23, can be turned off in Settings > Account, under Privacy Policy). Tokens are kept in the encrypted `SecureStore` and never logged.

### What you need to do: Firebase accounts

1. **Firebase config file (not in git):** download `google-services.json` from Firebase → Project settings → Your apps → *NixUra Android* and put it in `androidApp/`. The build fails without it. For iOS, register an iOS app with bundle id `com.adhamelgendy.nixura` and add its `GoogleService-Info.plist` to the `iosApp` target.
2. **Sign-in methods** (Firebase → Authentication → Sign-in method): Email/Password, Google, Facebook (App ID + App Secret from the Meta app; the secret stays in Firebase only).
3. **SHA-1:** the debug key's SHA-1 (`9B:AA:…:C3:F3`) is registered on the Firebase Android app. A release key needs its own SHA-1 there (and a new Facebook key hash) before publishing.
4. **Facebook client token:** Meta → App settings → Advanced → *Client token*. Put it in `~/.gradle/gradle.properties` (outside the repo) as `nixuraFacebookClientToken=...`. Without it the Facebook button is hidden and the Facebook SDK is not started. The App ID defaults to NixUra's (`nixuraFacebookAppId` overrides it).
5. **Testers:** while the Meta app is unpublished, only people under App roles → Roles can use Facebook sign-in.

### Troubleshooting: sign-in

Read `adb logcat -s NixUraSignIn` while you tap a button (Google / Facebook errors; tokens and emails are never logged). "This way of signing in isn't available on this phone yet" means the method is switched off in the Firebase console, `google-services.json` is missing its web client (download it again after enabling Google), or on iOS that Google / Facebook are not built yet.

### Email link page (Firebase Hosting)

The links in the verification and password-reset emails open a NixUra-styled page instead of Firebase's plain one: `hosting/public/auth/action.html` with `hosting/public/assets/auth-action.js`. It confirms the email, undoes an email change, or shows a form for the new password (same rules as the app: `AuthValidation.kt`), all through the Identity Toolkit REST API. It stores nothing, removes the one-time code from the address bar, ignores `continueUrl` (no redirects) and is served with a strict Content-Security-Policy (`firebase.json`).

```bash
# preview on your computer (http://localhost:5055)
firebase serve --only hosting --port 5055
# publish to https://nixura.web.app
firebase deploy --only hosting
```

Then in Firebase → Authentication → Templates → **Customize action URL**, enter `https://nixura.web.app/auth/action` (one setting for all templates). To undo, clear that field: the emails go back to Firebase's page.

## AI coach and voice notes

Signed-in users always get a real AI coach, and can add habits and events by voice. Guests keep the offline coach, and the coach welcome shows them a "Get the AI coach" card that opens sign-in.

- **Server:** the AI routes live in the same Cloudflare Worker as Notion (`workers/notion`, `src/ai/`). The app sends the message, the habits with their numbers and the events of the next 30 days. It never sends a name, an email or an account id.
- **AI chain:** the Worker tries Gemini → Groq → Qwen → Cloudflare Workers AI → Mistral → OpenRouter → OpenAI, and moves on when one fails, has no key or is out of free quota. **Only the free services have keys** (owner decision 2026-11-28), so Qwen, OpenAI and Mistral are skipped. If none answers, the app's offline coach replies. The order is the `AI_CHAIN` setting in `workers/notion/wrangler.jsonc`; a service without a key is skipped. Since 2026-12-15 chat and voice notes have their own orders (`AI_CHAT_CHAIN`: Workers AI → Gemma → Groq → OpenRouter → Gemini; `AI_VOICE_CHAIN`: Gemini → Groq → Workers AI → Gemma), so voice notes no longer use up the free Gemini quota chat relies on. Gemma runs on the Gemini key with its own free quota and its thinking off (`thinkingLevel: MINIMAL`); Workers AI uses Gemma 4 with its hidden reasoning off (`CF_THINKING=off`).
- **Limits:** 10 AI messages and 2 voice notes per user per day (`AI_CHAT_PER_DAY`, `AI_VOICE_PER_DAY`), counted in the D1 table `ai_usage`. A use only counts when an AI really answered.
- **Voice notes:** the sheet is a "Dawn horizon" (2026-12-13): your voice draws the hills, the sky warms as you talk, and the sun rises while the AI works. Opened from the round gradient mic next to the greeting on Home (read out as "Say it, I'll add it"; it replaced the full-width voice card on 2026-12-12). The coach chat has no mic (it opened the add-habit flow instead of dictating into the chat); items the AI suggests in chat use the same review sheet. Up to 60 seconds. The app shows what the AI understood, and adds only what the user confirms. Each item has a pencil button that opens a small edit form (quit or build, the name, every day or days a week and the target, the event title, date and time, and category), so a misheard "15 cups" can become "5 cups" before it is added. The edit form uses the same rules as the add forms (a name, a target of 1 to 99, 1 to 7 days a week, an event in the future); an item that breaks them is marked "needs a fix" and is not added until it is fixed. Reminders can be said too (2026-12-12): "remind me every 3 hours during the day", "at 8am and 8pm", "4 times a day", or for an event "remind me an hour before"; they are set to the closest choice the reminders sheet has (every 1-12 h between a start and an end time) and shown on the item's card before it is added. Needs the Worker deployed after this change. Android only for now.
- **Replies written in live (2026-12-15):** a new coach reply appears word by word, as if typed now (at most 1.6 s, 40 ms a word); tap the bubble to show it all. Progress cards come in after the words. Reopened chats show at once, and so does everything when the phone is set to reduce motion. Guests' offline replies do it too.
- **Progress cards:** when the user asks how they are doing, the reply comes with an animated card (streak ring, 7-day bars or an overview). The AI only picks which card; the numbers are the app's own. The offline coach shows them too.
- **Consent:** part of the terms accepted when the account is made or the user signs in (owner decision 2026-12-03). The sign-up and sign-in screens say what is sent to the AI under the Terms / Privacy links. There is no AI switch; users who do not want it use the app without an account. Users who had switched the AI off before now get it (the terms and privacy policy say so).

### What you need to do: AI keys

Cloudflare Workers AI needs no key and already works. Each key below adds one more free service; any of them can be skipped. In `workers/notion`, run the command and paste the key when it asks (it goes straight to Cloudflare, never into git or the app).

| Service | Where to get the key | Command |
|---|---|---|
| Google Gemini | [aistudio.google.com/apikey](https://aistudio.google.com/apikey) → Create API key | `npx wrangler secret put GEMINI_API_KEY` |
| Groq | [console.groq.com/keys](https://console.groq.com/keys) → Create API Key | `npx wrangler secret put GROQ_API_KEY` |
| Mistral | [console.mistral.ai](https://console.mistral.ai) → API Keys → Create new key (free plan) | `npx wrangler secret put MISTRAL_API_KEY` |
| OpenRouter | [openrouter.ai/keys](https://openrouter.ai/keys) → Create key | `npx wrangler secret put OPENROUTER_API_KEY` |
| Qwen (Alibaba Model Studio, **paid**, off: owner decision 2026-11-28) | [Model Studio console](https://modelstudio.console.alibabacloud.com) → API keys (Singapore region). **Not free:** Alibaba removed the new-user free quota from almost every chat model, `qwen-plus` included (about $0.40 in / $1.20 out per million tokens); turn on "Free quota only" in the console if you ever add a key. A key from another region needs that region's address in `QWEN_BASE_URL`. Model: `QWEN_MODEL` (`qwen-plus`) | `npx wrangler secret put QWEN_API_KEY` |
| OpenAI (paid, off: owner decision 2026-11-28; a ChatGPT subscription does not include API use) | [platform.openai.com/api-keys](https://platform.openai.com/api-keys); billing needed, no free tier. Model: `OPENAI_MODEL` (`gpt-6-luna`, about $0.10 in / $0.50 out per million tokens) | `npx wrangler secret put OPENAI_API_KEY` |

A key works a few seconds after the command; no redeploy and no app update. Model names are settings in `wrangler.jsonc` (`GEMINI_MODEL` and so on); change one and run `npx wrangler deploy` if a provider retires a model.

**Before a public launch:** Google's free Gemini tier may use what is sent to improve its products, says not to send personal information, and is not allowed for users in the EU, UK or Switzerland. Move Gemini to the paid tier or take it out of `AI_CHAIN` first.

## Linking calendars (Google Calendar and Notion)

Settings → Integrations links a calendar. For Google you pick what to import: **Events** (your main calendar), **Birthdays**, **Tasks** (Google Tasks with a due date; done or deleted tasks are removed) and **Holidays in your country** (Google's public holiday calendar for the country of the phone's mobile network, else the SIM, else the region setting; off by default). Highlighted chips are imported; tap one to turn it on or off. Each gets its own category (Event, Birthday, Task, Holiday); a category you change yourself is kept. Imported events go into Events with a source badge, count down like any event, show on the events widget, and sync to your other devices. NixUra only **reads** them: edit or delete them at the source, and the next sync follows (also cancelled, deleted and recurring events; recurring events arrive as single occurrences; whole-day events are kept as whole days; time zones are converted). If you delete an imported event in NixUra, it stays deleted unless it is edited at the source again. What NixUra removes itself (an entry turned off, Disconnect) comes back when you turn it on again or reconnect. Disconnect removes everything that was imported.

Linking needs an account: guests make no network calls. Sync runs when you tap "Sync now", every 2 minutes while the app is open, and in the background (WorkManager with the cloud sync, at most every 15 minutes, only on a network). Google Tasks has no push, so this is polling.

How the pieces work:

- **Google Calendar and Tasks:** authorized on the phone with Google's Authorization API, read-only scopes `calendar.readonly` and `tasks.readonly` only. The access token is asked for at each sync and never stored; Disconnect revokes it and clears Google's cached copy on the phone. Events and Birthdays read the primary calendar with `eventTypes` (`default` + `fromGmail`, or `birthday`); calendar feeds are incremental with Google sync tokens (an expired token, HTTP 410, starts that feed over); tasks are read in full each time. If the Tasks API is off or not allowed, tasks are skipped and the rest still imports. Code: `androidApp/.../integrations/AndroidGoogleAuthorizer.kt`, `shared/.../data/integration/GoogleCalendarSource.kt`.
- **Notion:** a public integration with OAuth through NixUra's server, a Cloudflare Worker that checks the user's Firebase sign-in on every call. The client secret and your Notion token stay on the server, the token encrypted with AES-256-GCM (D1 table `notion_links`). The app only receives event data. Pick one database, its title property and its date property (suggested automatically). Incremental with `last_edited_time`, plus a full read every 3 days that catches deleted pages; 429 answers are retried after Notion's `Retry-After`. Code: `workers/notion/src/`, `shared/.../data/integration/NotionSource.kt`. Deleting an account removes its Notion link first.
- **Duplicates** are impossible by design: one row per (`source`, `external_id`), enforced by a unique index; the rules are in `domain/integration/ImportPlanner.kt` (unit-tested).

### What you need to do: Google Calendar

1. Open [Google Cloud Console](https://console.cloud.google.com/) and create a project (for example "NixUra").
2. **APIs & Services → Library**: enable **Google Calendar API** and **Google Tasks API**.
3. **Google Auth Platform → Branding / Audience / Data access** (the OAuth consent screen):
   - User type: **External**. Fill in the app name, support email and developer email.
   - Data access → **Add scope** → `https://www.googleapis.com/auth/calendar.readonly` and `https://www.googleapis.com/auth/tasks.readonly` (and nothing else). A link made before the Tasks scope existed asks again: Disconnect, then Connect.
   - Audience: while the app is in **Testing**, add your own Google account (and testers) as **test users**.
4. **Clients → Create client → Android**:
   - Package name: `com.adhamelgendy.nixura`
   - SHA-1 of your debug key: `keytool -list -v -keystore "%USERPROFILE%\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android` (macOS/Linux: `~/.android/debug.keystore`).
   - Later add a second Android client with the SHA-1 of your **release** key, or of the **Play App Signing** key from Play Console → Setup → App integrity.
   - Android clients have **no secret**, and nothing goes into the app's code: Google recognises the app by its package name and signature. Until this client exists the app says "Google Calendar isn't set up in this build yet" (Google's log says `UNREGISTERED_ON_API_CONSOLE`; see [Troubleshooting: Google Calendar Connect fails](#troubleshooting-google-calendar-connect-fails)).
5. Before a public release: `calendar.readonly` (and `tasks.readonly`) are **sensitive scopes**, so Google must verify the app (privacy policy URL, home page on a verified domain, a short video of the consent flow). Until then only test users can link, and Google may ask them to agree again after about a week.

### What you need to do: Notion

Done on 2026-11-11; kept here in case it has to be redone. Notion now calls integrations "connections".

1. Open [Notion → Developer connections](https://www.notion.so/profile/integrations) → **New connection** → name NixUra, authentication method **OAuth**, installable in any workspace.
2. On the connection's page, add the **Redirect URI**: `https://nixura-notion.nixura-notion-worker.workers.dev/v1/integrations/notion/callback`.
3. Capabilities: **Read content** only, and **No user information**.
4. Give the Worker the two values. In `workers/notion`, run each command and paste the value when it asks (it goes straight to Cloudflare, never into git or the app):
   ```
   npx wrangler secret put NOTION_CLIENT_ID
   npx wrangler secret put NOTION_CLIENT_SECRET
   ```
5. In the app: Settings → Calendars → Notion → Connect. In Notion's page, share the database that holds your events, then come back to the app and pick it.

Notion has no "revoke" call for public integrations: Disconnect deletes the token on the server, and you can also remove NixUra under Notion → Settings → Connections.

**Not built yet:** Google Calendar on iOS (needs an iOS OAuth client and Google's iOS sign-in; the iOS app says it is not available). Notion works on both platforms, because the server does it.


## Testing

```bash
gradlew.bat :shared:testAndroidHostTest
gradlew.bat :shared:allTests
```

The Notion Worker has its own tests: `cd workers/notion && npm install && npm test && npm run typecheck`.

Run these first after pulling the merged UI. After changing any Room entity, DAO or migration also run `python3 tools/room_migration_check.py` (edit it if you add tables). iOS simulator tests only run on macOS (they are skipped on Windows/Linux).
Widget logic tests live in `shared/src/commonTest/.../domain/widget/` and `.../usecase/WidgetUseCasesTest.kt` (90 cases). Widgets themselves need a device: add each widget (from the launcher and from "Add to Home screen"), compare with the in-app card, tap "+"/"-" (also with the app killed), resize from 1 to 4 rows and 2 to 5 columns (check the title never disappears and nothing overlaps), rotate, reboot, change time zone, cross midnight, delete the habit/event, switch theme, tap each widget to check the deep link.

### Widgets (Android)

The running clock is a system-driven `Chronometer` (whole days are text, hours:minutes:seconds ticks with no wake-ups). One inexact alarm (no exact-alarm permission) is armed for the earliest moment the printed text must change: a counter's whole-day rollover, the Chronometer switching between MM:SS and H:MM:SS (first hour of each day), an event passing, or local midnight. A "+"/"-" tap redraws only the widgets showing that habit (the touched one first; redraws asked during a redraw are merged, writes never are), and the buttons show a launcher-drawn ripple on touch-down. Data changes while the app runs redraw, after a 500 ms debounce, only the widget kinds whose data changed, skipping quick-log widgets that would look the same; boot, app update and time/date/time-zone changes re-render and re-arm the alarm. Trade-off: Doze can delay the alarm by minutes. `WidgetLayoutPlanner` (pure, tested) picks the layout family from the widget size and adds optional rows only while they fit. Widget text lives in `presentation/strings/Strings.kt` (the `widget*` members, English defaults; picker labels in `androidApp/res/values/strings.xml`). Classic RemoteViews, no Glance dependency (not verifiable against AGP 9.1.1 / Compose 1.12.1 when written). The Chronometer is given the format `0:%s` inside the first hour of a day so it always prints H:MM:SS (the HRS label never disappears); the re-render alarm also fires when the hours field gets its second digit (10 h) so the HRS label stays centered under it. After changing the widget look, edit and re-run `python3 tools/gen_widget_layouts.py`.

Manual QA checklist: intro and first step (each choice, Skip, Just say it as guest and signed in); screen tips on each screen; Getting started ticks; Help search and Show me; add quit habit with/without color and backdated start; watch counter and shade; relapse; add good habit and tick days; past-day edit; add event with reminders and check the notification; coach chat; theme switch; erase data; upgrade from a v1 database.

## Development workflow

- Android and iOS are both supported targets; AI agents and developers may change iOS code freely (see "iOS is a first-class target" in [AGENTS.md](AGENTS.md)). Anything not compiled on the machine used must be marked unverified.

- Read [AGENTS.md](AGENTS.md) and [docs/DEVELOPMENT_STATUS.md](docs/DEVELOPMENT_STATUS.md) when starting work.
- Conventional Commits; verify builds/tests before committing; never claim a build passed unless it ran.
- Skills in `.cursor/skills/` (e.g. `nixura-project-onboarding`) can be invoked in new chats.
- **Docs are kept current automatically:** after any change, agents (and developers) update this README and `docs/` as needed — see "Documentation auto-update rule" in [AGENTS.md](AGENTS.md).

## License

Not yet selected — no license file is included.
