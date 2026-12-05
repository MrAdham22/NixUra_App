# "Today" notification redesign (plan, waiting for owner approval)

Status: **owner chose option C (rings), 2026-12-03, with two rows of four for more than 4 habits. Built** (see
"What was built" at the end). Mockups: `docs/mockups/today-notification.html`
(also published as a private page for the owner: https://claude.ai/artifact/838T3pw5zgqApdvXoxjRJq).

## The problem (owner, 2026-12-03, Oppo Reno 10 5G, Android 15, ColorOS)

The ongoing "Today" notification reads like "a pile of text upon each other":

- Collapsed: title "Today: 1 of 4 done", body "💧 2 of 4 · 🕌 5 of 5 · Next: Drink water 8:40 PM · Event in 3 days",
  which wraps onto 2-3 lines.
- Expanded: one plain line per habit ("dandruff shampoo: 1 of 3", ...), then "Next: ...", "Event in 3 days", and the
  buttons "+1 glass · 500 ml" and "Hide today".
- Every line has the same weight, names show lowercase as typed, there is no visual progress, and the header shows a
  ticking "35:50".

## Where the code is

| Part | File |
|---|---|
| Content (pure, shared) | `shared/.../domain/notification/TodaySummary.kt`: `TodaySummaryBuilder` builds `TodaySummary` (title, `text`, `lines`, `metrics`, `countdown`, `action`) |
| Words | `TodayCopy`, implemented in `presentation/strings/Strings.kt` (`todayTitle`, `todayWater` "💧 ...", `todayPrayers` "🕌 ...", `todayHabit`, `todayNext`, `todayEvent`, ...) and `ArabicStrings.kt` |
| Android presenter | `androidApp/.../notifications/AndroidTodayNotification.kt` (posts, refresh alarm, buttons) |
| Android builder | `androidApp/.../notifications/NixNotifications.kt` `post()`: `BigTextStyle`, and the countdown |
| Android 17 | `TodayMetricStyle.kt`: platform `MetricStyle` (API 37) with up to 3 values |
| Colours | `NixNotificationStyles` (TODAY = blush `#E8BCB9`; water `#5BB6EC`, prayer gold `#F1B451`) |
| Lock screen | `LockScreenPrivacy`: TODAY is `PUBLIC` (written to be safe: never an event's or quit habit's name) |
| iOS | `NoOpTodayPresenter` (`isSupported = false`); the Settings switch is hidden on iOS |

**The "35:50" in the header** is a system countdown to the next reminder (`countdownTo` →
`setWhen` + `setUsesChronometer(true)` + `setChronometerCountDown(true)` in `NixNotifications.post`). At 8:04 the next
reminder (Drink water, 8:40 PM) was 35 minutes 50 seconds away. It has no label, so it reads like a random timer.

## Fixes shared by every option

1. **Drop the header countdown.** Show the next time as text ("Next 8:40 PM"); no `setUsesChronometer`. The header
   becomes "NixUra · Today" (`setSubText`), with no time ("3 h ago" means nothing on an always-current card).
2. **One collapsed line that never wraps:** title "1 of 4 done", one short second line ("Next: Drink water · 8:40 PM"
   or the next time on the end side). Water/prayer counts move to the expanded view or the bars.
3. **Names start with a capital letter** in Today only (`"dandruff shampoo"` → `"Dandruff shampoo"`), locale-aware
   (`replaceFirstChar { it.titlecase() }`; Arabic has no case, so unchanged). The stored name is never changed.
4. **Unfinished habits first**, done ones last with a check, so the eye lands on what is left.
5. **Privacy unchanged:** good-habit names and prayer names only. Events stay "Event in 3 days", the quit streak stays
   nameless ("Longest streak: N days"). Today never reads a quit habit's or an event's name, so `OutsideAppPrivacy` is
   not needed for it; a test keeps it that way (see below).

## Options

### A · Tidy text (system templates)

Collapsed: title, one "Next" line, and a thin system progress bar (`setProgress(total, done)`). Expanded:
`InboxStyle`, one line per habit ("Drink water ... 2 of 4", "Pray ... Done ✓"), then Next and Event lines.

- Good: identical on every skin, follows dark/light by itself, least code.
- Weak: still mostly text; no colour per habit; the bar shows only "done of total".

### B · Habit bars (recommended)

`NotificationCompat.DecoratedCustomViewStyle` with two `RemoteViews` layouts. Android keeps its own header, icon,
expand arrow and buttons, so the card still looks native on ColorOS/One UI/MIUI; NixUra draws only the middle.

- Collapsed (`setCustomContentView`): "1 of 4 done" + "Next 8:40 PM" on the end side, and a strip with one bar
  segment per habit, filled to its progress, in its theme colour.
- Expanded (`setCustomBigContentView`): a row per habit: glyph (water drop, prayer crescent, dot), name (ellipsized),
  bar, count ("2/4", or ✓ when done). Then a thin divider and two quiet lines with small icons: "Next: Drink water ·
  8:40 PM" and "Event in 3 days" (and the streak line if on). Buttons as today. At most 4 habit rows plus "+N more"
  (fits Android's 256 dp expanded limit).
- Good: progress at a glance, same colours as the habit cards, mirrors for Arabic.
- Weak: a custom layout to test on the phone in both shades; older skins can crop custom views.

### C · Rings

Same frame as B; each habit is a small ring (collapsed: rings with glyphs; expanded: bigger rings, count inside,
name under).

- Good: the most "dashboard" look with 2-4 habits.
- Weak: names under rings cut off fast ("Dandruff sh..."), 5+ habits do not fit, rings in `RemoteViews` need a
  `ProgressBar` with a ring drawable per colour.

### Considered and not used

- **Android 16 `ProgressStyle` / Live Updates:** Google allows Live Updates only for user-started, time-bound tasks
  (rides, deliveries, timers) and lists all-day summaries as not allowed; without promotion `ProgressStyle` is one
  journey bar, not a per-habit view. The owner's phone is Android 15 anyway.
- **Android 17 `MetricStyle`** (already in `TodayMetricStyle.kt`): keeps working on API 37 phones. Open question for
  the owner below.

## Recommendation: B

It fixes every complaint (hierarchy, wrapping, timer, visual progress) while the system keeps the parts that skins
style (header, buttons, shade colours), which is what keeps custom notifications from looking broken on ColorOS.
If B shows cropping on a phone, the same summary data falls back to A with one switch.

## Implementation plan (after approval)

**Shared (`commonMain`)**
1. `TodaySummary.kt`: add `rows: List<TodayRow>` with `TodayRow(label, count, target, theme: HabitTheme?, done)`,
   `nextLine`, `eventLine`, `streakLine` and `moreCount`. Keep `title`/`text`/`lines` as the accessible text and the
   fallback. Sort unfinished first; capitalise names in `TodaySummaryBuilder` (Today only).
2. `TodayCopy` / `Strings` / `ArabicStrings`: shorter collapsed line ("Next 8:40 PM"), "Done ✓", content
   descriptions for the bars ("Drink water, 2 of 4"); Arabic overrides and `ArabicPlurals` counts in the same change.
   Drop the emoji in `todayWater`/`todayPrayers` (the glyphs replace them).
3. Tests in `commonTest`: order, capitalisation, at most 4 rows + more, and a privacy test that no event or quit
   habit name reaches any field.

**Android (`androidApp`)**
4. New `res/layout/notification_today_collapsed.xml`, `notification_today_expanded.xml`,
   `notification_today_row.xml`: `TextAppearance.Compat.Notification.*` for text so the skin's colours apply,
   `ProgressBar` (horizontal) per row, `start/end` only, `layoutDirection="locale"`. Bar colours from
   `values/` and `values-night/` (light: water `#2F86C4`, prayer `#B9790F`, others `#AE445A`; dark: `#5BB6EC`,
   `#F1B451`, `#E8BCB9`).
5. New `TodayRemoteViews.kt` fills the layouts (digits through `Digits.localize`).
6. `NixNotifications.post` / `NixNotificationRequest`: accept custom views and `DecoratedCustomViewStyle`; remove the
   chronometer for TODAY; `setSubText` for the header. `AndroidTodayNotification` passes the rows.
7. Build `:androidApp:assembleDebug`, run `:shared:testAndroidHostTest`, `installDebug` on the phone; check dark and
   light shade, lock screen, Arabic, 1 habit and 6 habits.
8. Docs: `README.md` features, `docs/PROJECT_CONTEXT.md`, `docs/DEVELOPMENT_STATUS.md`, `DESIGN.md` (notification
   section).

**iOS parity**
iOS has no ongoing notification, so `TodayPresenter` stays `NoOpTodayPresenter` and iOS gets no change now. The new
`TodayRow` model is platform-free, so a later iOS "Today" home-screen widget (WidgetKit + App Group, not built) can
draw the same bars. A Live Activity is not a fit: it ends after at most 12 hours and Apple meant it for time-bound
tasks, like Android's Live Updates.

## Open questions for the owner

1. Approve option B (or pick A or C)?
2. On Android 17 phones: keep the native `MetricStyle` there, or use B everywhere for one look? (Suggest: B everywhere.)
3. Keep the countdown anywhere (for example only in the last 15 minutes before a reminder)? (Suggest: no.)

## What was built (2026-12-03)

- **Owner decisions:** option C. A notification cannot scroll sideways (the shade uses that swipe to dismiss, and
  `RemoteViews` has no horizontal scroller), so more than 4 habits fill a second row of 4; a ninth habit and beyond
  become one "+N" ring ("+N" with "more" under it). Paging arrows and an auto-flipping `ViewFlipper` were offered and
  not chosen.
- **Shared:** `TodaySummary` gained `rings` (`TodayRing`: label, count, target, theme, topic, done, description),
  `moreRings`, `moreLabel`, `nextShort` and typed `details` (`TodayDetail`: NEXT, EVENT, STREAK).
  `TodaySummaryBuilder` sorts unfinished first, capitalises names (Today only) and takes the glyph topic from
  `HabitTopicDetector`. New strings `todayRingMore`, `todayNextShort` (English + Arabic). The Android 17 metric fields
  (`TodayMetric`, `TodayClock`, `todayMetric*`) were removed.
- **Android:** `TodayRemoteViews.kt` + `res/layout/notification_today_{collapsed,expanded,ring,ring_small}.xml`,
  `res/drawable/today_ring_{water,prayer,other}.xml` (ring `ProgressBar`, one drawable per colour because
  `RemoteViews` cannot tint a progress bar below Android 12), `res/values{,-night}/colors_today.xml`.
  `NixNotifications.post` uses `DecoratedCustomViewStyle` when a request carries views. The header countdown
  (`setUsesChronometer`) and `TodayMetricStyle.kt` (Android 17 `MetricStyle`) are gone: one look on every version.
- **Follow-up (2026-12-04, owner):** other-habit rings in Done Green like the app; an unrecognised habit's first
  letter in the collapsed ring; the NixUra mark in the app icon's violet (`#A66BEA` dark, `#7E36C9` light).
- **Known limits:** the glyph bitmaps are painted for the current shade, so after switching dark/light they keep the
  old colour until the next refresh (the rings themselves switch at once). How ColorOS and other skins crop the custom
  area must be checked on the phone.

