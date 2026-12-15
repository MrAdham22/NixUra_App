---
name: NixUra
description: A dark, warm habit app where progress turns night into dawn.
colors:
  navy: "#1D1A39"
  purple: "#451952"
  plum: "#862549"
  rose: "#AE445A"
  orange: "#F39F5A"
  blush: "#E8BCB9"
  surface: "#262248"
  surface-raised: "#312C5A"
  frost: "rgba(38, 34, 72, 0.5)"
  frost-edge: "rgba(255, 255, 255, 0.24)"
  border: "rgba(255, 255, 255, 0.12)"
  text-primary: "#F6EFEE"
  text-secondary: "#D6CCD6"
  text-muted: "#9B94B0"
  on-accent: "#FFF7F5"
  positive: "#4CC38A"
  danger: "#FF6B6B"
  slip: "#862549"
  water: "#5BB6EC"
  water-deep: "#2B64B0"
  light-background: "#FBF8F6"
  light-surface: "#FFFFFF"
  light-surface-raised: "#F4EEEC"
  light-text-secondary: "#4A4560"
  light-text-muted: "#827E88"
  light-accent-warm: "#D9772B"
  light-positive: "#2F9E6B"
  light-danger: "#B3261E"
  light-slip: "#AE445A"
  prayer-gold-light: "#FBE9B0"
  prayer-gold: "#E3B24C"
  prayer-gold-deep: "#B07D1E"
  prayer-bronze: "#5A3D0C"
  prayer-night: "#1B1530"
  prayer-night-plum: "#2E1D40"
  prayer-cream: "#F8E7B6"
typography:
  display:
    fontFamily: "System default (Roboto on Android, SF Pro on iOS)"
    fontSize: "34sp"
    fontWeight: 700
    lineHeight: "40sp"
    letterSpacing: "-0.8sp"
  title:
    fontFamily: "System default"
    fontSize: "28sp"
    fontWeight: 700
    lineHeight: "34sp"
    letterSpacing: "-0.5sp"
  heading:
    fontFamily: "System default"
    fontSize: "17sp"
    fontWeight: 600
    lineHeight: "22sp"
    letterSpacing: "-0.2sp"
  body:
    fontFamily: "System default"
    fontSize: "15sp"
    fontWeight: 400
    lineHeight: "21sp"
    letterSpacing: "-0.1sp"
  body-strong:
    fontFamily: "System default"
    fontSize: "15sp"
    fontWeight: 600
    lineHeight: "21sp"
    letterSpacing: "-0.1sp"
  small:
    fontFamily: "System default"
    fontSize: "13sp"
    fontWeight: 400
    lineHeight: "18sp"
  small-strong:
    fontFamily: "System default"
    fontSize: "13sp"
    fontWeight: 600
    lineHeight: "18sp"
  smaller:
    fontFamily: "System default"
    fontSize: "11sp"
    fontWeight: 400
    lineHeight: "14sp"
  eyebrow:
    fontFamily: "System default"
    fontSize: "11sp"
    fontWeight: 600
    lineHeight: "14sp"
    letterSpacing: "1sp"
  button:
    fontFamily: "System default"
    fontSize: "15sp"
    fontWeight: 600
    lineHeight: "20sp"
  counter:
    fontFamily: "System default"
    fontSize: "variable (size x 1.1 line height)"
    fontWeight: 700
    letterSpacing: "-0.5sp"
    fontFeature: "tnum"
rounded:
  xs: "8dp"
  sm: "12dp"
  field: "14dp"
  button: "16dp"
  md: "16dp"
  nav-item: "18dp"
  lg: "20dp"
  card: "22dp"
  nav: "24dp"
  sheet: "28dp"
  pill: "50%"
spacing:
  hairline: "3dp"
  xs: "6dp"
  sm: "8dp"
  md: "12dp"
  field: "14dp"
  lg: "18dp"
  gutter: "20dp"
  sheet: "22dp"
  xl: "24dp"
components:
  button-primary:
    backgroundColor: "{colors.rose}"
    textColor: "{colors.on-accent}"
    typography: "{typography.button}"
    rounded: "{rounded.button}"
    padding: "8dp 20dp"
    height: "50dp"
  button-secondary:
    backgroundColor: "{colors.surface-raised}"
    textColor: "{colors.text-primary}"
    typography: "{typography.button}"
    rounded: "{rounded.button}"
    padding: "8dp 20dp"
    height: "50dp"
  button-ghost:
    textColor: "{colors.text-secondary}"
    typography: "{typography.button}"
    rounded: "{rounded.button}"
    padding: "8dp 20dp"
    height: "50dp"
  button-danger:
    textColor: "{colors.danger}"
    typography: "{typography.button}"
    rounded: "{rounded.button}"
    padding: "8dp 20dp"
    height: "50dp"
  icon-button:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.text-primary}"
    rounded: "{rounded.pill}"
    size: "42dp"
  chip:
    backgroundColor: "{colors.surface-raised}"
    textColor: "{colors.text-secondary}"
    typography: "{typography.small-strong}"
    rounded: "{rounded.pill}"
    padding: "9dp 14dp"
  chip-selected:
    backgroundColor: "{colors.rose}"
    textColor: "{colors.on-accent}"
    typography: "{typography.small-strong}"
    rounded: "{rounded.pill}"
    padding: "9dp 14dp"
  card:
    backgroundColor: "{colors.surface}"
    rounded: "{rounded.card}"
    padding: "18dp"
  text-field:
    backgroundColor: "{colors.surface-raised}"
    textColor: "{colors.text-primary}"
    typography: "{typography.body}"
    rounded: "{rounded.field}"
    padding: "14dp 16dp"
  nav-bar:
    backgroundColor: "{colors.surface}"
    rounded: "{rounded.nav}"
    padding: "6dp"
  sheet:
    backgroundColor: "{colors.surface}"
    rounded: "{rounded.sheet}"
    padding: "22dp"
---

# Design System: NixUra

## Overview

**Creative North Star: "Night Into Dawn"**

NixUra starts in the dark and lets progress bring the light. The app lives on a deep navy night (`navy`). Every quit-habit card begins in the same darkness and warms through purple, plum and rose to orange and blush as the streak grows, so a month of holding out literally looks like sunrise. Light is earned, never decoration: the brighter something is, the more it means.

The interface is playful and lively on top of that calm night (owner direction, 2026-11-14). Things respond to the finger: they dip and spring back, liquid rises in a good-habit card with a splash, the nav bar's droplet stretches between tabs, a reached target bounces with a firm tap, and a counted prayer sends a burst of gold stars. Motion celebrates the user's own actions and progress. It always honours "remove animations". Looping (ambient) animations use `rememberLoop`: they pause off screen (a card that owns one is wrapped in `OnScreenGate`, so it also holds still when scrolled out of view) and in the background, resume where they stopped, and step at most 30 times a second on one shared clock, with the sky's twinkle on the same frames; touch feedback keeps the screen's full rate.

Density is comfortable, not sparse: one column, generous 20dp gutters, cards that carry real numbers (a live counter ticking every second, a calendar, a 7-day row) rather than empty space. One NixUra look runs on Android and iPhone alike. Only native details change (safe areas, back gestures, status bar).

**Key Characteristics:**
- Dark navy night as the default world. Light theme is the alternative, not the reference.
- Brightness is earned: streak cards move from dark to light (0/1/3/7/14/30 days).
- Rose (`rose`) is the single action colour. Orange is warmth, blush is softness.
- Playful, physical motion on touch and on achievements, with a reduced-motion path for every effect.
- Soft, rounded forms everywhere (16 to 28dp corners, pills for chips and switches).
- Everything is drawn in code (liquid, droplet, stars, mosque). No image files for UI art.

## Colors

A six-colour night-to-dawn ramp on navy, with rose doing the work and a few documented exceptions (green, red, water blue, prayer gold) for meaning the ramp can't carry.

### Primary
- **Dawn Rose** (`rose`): the action colour in dark theme. Primary buttons, selected chips, switch tracks, progress bars, the active nav icon, eyebrow labels and the text cursor. In light theme the same role moves to **Deep Plum** (`plum`) for contrast.

### Secondary
- **Sunrise Orange** (`orange`): warmth and progress toward the light. The second stop of the mic and avatar-ring gradient, warm accents (`accentWarm`), and the "Breaking free" score and its ring (Home, Profile, score sheets), which used to be rose. Light theme uses the deeper **Burnt Orange** (`light-accent-warm`).
- **First-Light Blush** (`blush`): the softest, lightest point of the ramp. The last streak stop, soft accents and text on Material containers.

### Tertiary
- **Midnight Purple** (`purple`) and **Deep Plum** (`plum`): the middle of the streak ramp, and Material container colours in dark theme.

### Neutral
- **Night Navy** (`navy`): the dark-theme base under the night sky (and the whole background when the sky is off), and primary text in light theme.
- **Night Sky** (dark theme, 2026-12-04; `components/sky/NightSky.kt`): the app-wide background: one flat Night Navy with three star layers (owner, 2026-12-04: no nebula, dawn glow, hills or pink halos) and a navy veil (85% to 0 over the top 120dp) so the status bar and titles read. See Elevation & Depth.
- **Frost** (`frost`, Dusk Surface at 50% over the frosted sky; edged by `frostRim`, a 0.8dp hairline of white 24% at the top fading to 4% at the bottom, `frost-edge` is its top; no sheen over the face, it read as a glow on small tiles): plain cards, good-habit and event cards (their painting at 62%; not the prayer card), the nav bar and the Coach input over the sky.
- **Dusk Surface** (`surface`): cards, icon buttons, the nav bar, sheets (solid wherever there is no sky: light theme, the setting off, sheets and dialogs).
- **Raised Dusk** (`surface-raised`): fields, secondary buttons, unselected chips, progress tracks.
- **Starlight Hairline** (`border`, white at 12%): the 1dp border on almost every surface.
- **Moon White** (`text-primary`), **Haze** (`text-secondary`), **Fog** (`text-muted`): the three text levels on navy.
- Light theme: **Morning Paper** (`light-background`), white surfaces (`light-surface`), **Warm Linen** (`light-surface-raised`), with navy text and a navy hairline at 12%.

### Meaning colours (exceptions to the six-colour set)
- **Done Green** (`positive`, `light-positive`): good-habit progress and done days. Its soft form is the same green at 16 to 18%.
- **Emerald** (`EmeraldDeep` `#0F5A42`, `EmeraldMid` `#1B7F5B`, `EmeraldLight` `#248A61`, in `GoodFillColors.kt`): the plain good-habit card. It is a diagonal gradient with a corner glow, like the quit cards (lit from within), deepening from the surface as today's count grows and ending on deep emerald with warm-white text. Text takes the ink that reads best on the whole gradient (`GoodFillContrastTest`). Done Green stays for small marks (progress bars, the "Today" bar, unfinished day squares). Water and prayer cards keep their own looks.
- **Alert Red** (`danger`, `light-danger`): errors and destructive buttons only.
- **Slip Plum** (`slip` = plum in dark, `light-slip` = rose in light; `NixColors.slip`): days with a recorded relapse on the quit-habit calendar and the clock badges in its day sheet. A warm tone from the ramp, never alarm red, so a slip reads as part of the path, not a failure. It is always the ramp colour next to the action colour, so it never looks like a button.
- **Water Blue** (`water` to `water-deep`): the liquid inside water habits.
- **Prayer Gold** (`prayer-*`): only the prayer habit's card, buttons and gold wash: a night sky, golden dawn and cream text.

### Named Rules
**The Earned Light Rule.** On a habit card, brightness is earned by streak time. Never start a new card light, and never brighten a card for decoration. The colour is worked out from the active streak (`StreakColorMapper` or the user's `ShadeRamp`), never stored.

**The One Action Colour Rule.** Rose (plum in light theme) is the only colour for "do this". Orange, blush, green and gold never mark a primary action.

**The Not Colour Alone Rule.** Every colour that carries meaning (streak stage, done day, error) also has text or a marker next to it.

## Typography

**Display Font:** the system font (Roboto on Android, SF Pro on iOS) in English. **Arabic:** IBM Plex Sans Arabic (Regular, SemiBold, Bold; SIL Open Font License, `composeResources/font`), used for the whole UI in Arabic and for any Arabic text in English (a habit name). Arabic text, and any text drawn with Arabic-Indic digits (also in the English UI), gets no letter spacing (tracking breaks joined letters and stacks Arabic digits on top of each other) and a line height of at least 1.5× the size so marks above and below are never clipped; digits-only text (counters) keeps its line height.
**Counter numbers:** the same font, bold, with tabular figures (`tnum`) so a ticking counter never jumps.

**Character:** plain, friendly system type, tightened with negative letter spacing at large sizes so headings feel compact and confident. The personality comes from colour and motion, not from the typeface.

### Hierarchy
- **Display** (700, 34sp, 40sp line): the biggest moments, such as a hero number or a welcome line.
- **Title** (700, 28sp, 34sp line): screen titles under the eyebrow in `ScreenHeader`.
- **Heading** (600, 17sp, 22sp line): card and section titles.
- **Body / Body Strong** (400 or 600, 15sp, 21sp line): running text, field text, list rows.
- **Small / Small Strong** (400 or 600, 13sp, 18sp line): helper text, field labels, chip labels.
- **Smaller** (400, 11sp, 14sp line): fine print, nav labels.
- **Eyebrow** (600, 11sp, 1sp tracking, UPPERCASE): the label above a screen title (in rose) and section labels (in muted text).
- **Button** (600, 15sp, 20sp line): all button labels.
- **Counter** (700, size set per use, 1.1 line height, tabular): the live day/hour/minute/second blocks. Digits shrink to fit, so seconds are never cut off.

### Named Rules
**The Steady Digits Rule.** Any number that changes while the user watches uses the counter style with tabular figures.

**The Eyebrow Rule.** A screen title always sits under an uppercase eyebrow. The eyebrow is rose on a screen header and muted on a section.

## Layout

One column on a phone. Tab screens use a 20dp side gutter (`gutter`) and 8dp top padding, and stack their blocks 18dp apart (`lg`), with 16dp of extra space at the end. Sub-screens use the same 20dp gutter with a 10dp header row, a back button, and 24dp at the end. Cards pad 18dp inside (habit cards 20dp, with 12dp between their rows). Sheets pad 22dp. Buttons are at least 50dp tall and grow when a label wraps, so labels are never cut off. Icon buttons are 42dp, nav items at least 56dp.

Screens respect the safe area on both phones (`WindowInsets.safeDrawing`; the top and sides for the whole app, the bottom per screen, so tab pages can pass under the floating nav bar). The coach is full-screen with its own compact header: no top bar, no bottom nav. Tab screens show the logo and "NixUra" on the left of the top bar and the profile avatar on the right, with the floating droplet nav bar at the bottom.

## Elevation & Depth

**Today (in the code):** depth comes from colour layers, not shadows. Navy background, then Dusk Surface cards, then Raised Dusk fields and panels, each edged with a 1dp hairline. Habit cards add their own light: a diagonal gradient plus a soft glow in the top corner, so they never read as flat blocks. The only real shadow is Material's on the bottom sheet.

**Direction (owner, 2026-11-14): add soft shadows.** Cards should lift a little off the night with gentle, low-contrast shadows. On navy a black shadow barely shows, so a lifted card should pair a soft dark shadow with its hairline and, on streak cards, a faint glow tinted by the card's own colour. **First shipped (quit cards and the quit detail hero, 2026-11-14):** `habitCardLift` = a 12dp shadow with a black ambient shadow and a spot shadow tinted by the colour the card is growing into (the gradient's end), so even a day-0 navy card gets a faint purple lift; checked on a phone in dark and light theme. The card edge (`habitCardEdge`) is white at 24% on the darkest stages (luminance under 0.05), white at 14% on other light-ink cards and black at 10% on dark-ink cards. Since Phase 1 of the polish plan the same lift (`softLift`, `NixCard(lift = ...)`) is on good-habit cards and Home's today rows (glow = the card's fill colour) and event cards (neutral black). Other cards stay flat.

### Night sky (owner-approved 2026-12-04)
The dark theme sits on a layered night sky instead of flat navy (mock: `docs/design/night-sky-background-mock.html` on the streak-rewards design branch). The **Earned Light** rule still leads: the sky is dim and the quit cards stay the brightest thing on screen; they are never see-through.

- **Layers:** far (flat navy, a faint milky band of dust, dim stars; a cached bitmap at about 1.25 px per dp), middle (brighter stars, a quarter warm) and near (a few twinkling stars with a soft white glow). One colour (owner, 2026-12-04): the mock's plum and rose nebula, the dawn glow and hills at the bottom and the pink halos around stars were removed.
- **Strength:** **Balanced** on Home and the other tab pages (170 / 40 / 8 stars, milky band 0.8). **Quiet** on text-heavy screens (Coach chat, Settings, forms, details) and while a sheet is open (70 / 16 / 3 stars, milky band 0.35). The two cross-fade over 600ms.
- **Depth:** layers move with scroll (far 0.04, middle 0.11, near 0.22 of the scroll) and tilt (3 / 7 / 14 dp at full tilt, accelerometer at a low rate, paused in the background). Screens slide over a still copy of the sky.
- **Meteors:** a shooting star every 9 to 20 seconds at random, at a random place fully on screen, on every screen with the sky (owner, 2026-12-04).
- **Still:** with "remove animations" the sky does not move or twinkle and shows no meteors; battery saver also stops meteors, twinkles and tilt.
- **Switch:** Settings > Appearance > "Night sky background", on by default, per device. The light theme has no sky.

### Named Rules
**The Lit From Within Rule.** Habit cards get their depth from their own light (gradient and corner glow) first. A shadow only supports it; it never replaces it.

**The Same Depth Rule.** Things at the same level share the same shadow. Don't give one card in a list more lift than its neighbours unless it is being touched or dragged.

## Shapes

Soft and rounded throughout. Corners grow with the size of the surface: fields 14dp, buttons and medium surfaces 16dp, nav items 18dp, cards 22dp, the nav bar 24dp, sheets 28dp on their top corners. Chips, switches, progress bars and icon buttons are full pills or circles. Almost every surface has a 1dp hairline border.

Signature shapes are drawn in code: the stretching droplet of the nav bar, the sine-topped liquid of water and good-habit cards, and on the prayer card an eight-pointed star tiling, a mosque silhouette, a crescent and a mihrab arch badge.

## Components

### Buttons
One primary style everywhere, including the sign-in screens (`AuthPrimaryButton` matches `NixButton` Primary; the old rose-to-orange gradient button with navy text is gone).
Playful and physical: they dip under the finger and spring back, with no ripple.
- **Shape:** gently rounded (16dp), at least 50dp tall, 20dp side padding, optional 18dp icon 8dp before the label.
- **Primary:** rose with near-white text. **Secondary:** Raised Dusk with a hairline. **Ghost:** transparent with Haze text. **Danger:** red at 14% with a red hairline at 35% and red text.
- **Press:** scales to 0.97 and dims to 82% on a spring (damping 0.65, medium stiffness), then springs back. Disabled: background at 45%, label at 50%. Loading: an 18dp spinner replaces the label.

### Icon buttons
- Circles of 42dp on Dusk Surface with a hairline. The icon is half the button's size. Press scales to 0.9, and some give a light haptic tap.

### Chips
- **Style:** pills, 14dp by 9dp padding, Small Strong label, an optional 10dp colour dot.
- **State:** unselected is Raised Dusk with a hairline and Haze text. Selected is rose with near-white text and no border. The colour fades in 150ms. Press scales to 0.94.

### Cards / Containers
- **Corner Style:** 22dp.
- **Background:** Dusk Surface, or a custom painting (streak gradient, liquid fill, prayer scene) inside the same shape. Over the night sky, plain cards and the good-habit and event cards are **frosted** (`NixCard(frosted)`): the sky as frosted glass sees it (a soft nebula a touch richer, the milky band as haze, each star a small soft light with a brighter heart, the dawn glow), copied from small pre-frosted pictures so it looks the same on every Android version and on iOS and costs one image draw per card, then Frost; stars slide by under the glass as the page scrolls; the `frostRim` replaces the normal hairline and the lift shadow is dropped (it would show through). Where a habit theme animation plays behind the page (the Add/Edit good habit form), the glass also shows that animation under a light live blur (6dp, `CardLensBlur`; the nav bar uses 18dp), so footprints, pages or water pass behind the cards instead of vanishing under them (`LocalFrostBehind`, Android 12+ and iOS; older Android keeps the frosted sky only). Quit cards and the prayer card stay opaque (their art is a scene of its own). A card can also carry a short moment drawn on top of it (`NixCard(scene = ...)`, taps pass through): so far only the workout card, where the workout man plays one of five short workouts (in turn) over the card, a little bigger for each streak week (four sizes), text included, each time a workout is logged (owner, 2026-12-13: above the text, not behind it).
- **Shadow Strategy:** see Elevation & Depth.
- **Border:** 1dp hairline.
- **Internal Padding:** 18dp (habit cards 20dp). A tappable card scales to 0.98 on press, and a long press opens its options with a firm haptic.

### Inputs / Fields
- **Style:** Raised Dusk, a hairline, 14dp corners, 16dp by 14dp padding, Body text. The label sits above in Small Strong Haze, 6dp up. The placeholder is in Fog. The Coach chat input is frosted over the night sky (`NixTextField(frosted = true)`).
- **Focus:** a rose cursor. There is no focus ring yet.
- **Switch:** a 48 by 28dp pill track, rose when on, with a 24dp thumb that slides in 160ms.

### Number wheels (every time choice)
- **Use:** every time choice (clock times, a custom start's days and hours, how long before an event). Goal counts keep the stepper.
- **Shape:** 72dp wide, 40dp rows (both grow with the text size). 5 rows alone in a dialog, 3 under a calendar or inside a form.
- **Chosen:** the middle row, in a Raised Dusk band with a hairline and 14dp corners, Heading in primary text. The others are Body in Fog.
- **Behaviour:** drag or tap. It snaps, follows the finger with a light haptic tick, and never scrolls the screen behind it. Hours and minutes wrap around. Hour:minute stays left-to-right in Arabic. A tap jumps without animation when animations are removed.
- **Dialogs with a wheel scroll**, so the buttons stay reachable on small screens and with large text.

### Navigation
- **Droplet nav bar:** a floating pill (24dp corners, Dusk Surface, hairline, 6dp padding, the soft black `softLift` shadow; while the "Glass nav bar" setting is on (on by default, dark theme) it is frosted instead, with no shadow, and the glass shows the page scrolling under it under an 18dp live blur, over the night sky or plain navy, Android 12+ and iOS; older Android shows the frosted sky only, or the solid bar without the sky; with the setting off the bar is solid, over the night sky too) with 12dp outside margin. It floats over the tab pages: they run to the bottom edge of the screen, scroll behind the bar and show in the gap under it; `TabScreen` ends with `LocalFloatingBarInset` of space so the last card can scroll fully above it (owner, 2026-11-23). Items are at least 56dp tall with a 22dp icon over a small label. Muted by default, rose when selected. A liquid droplet follows the finger while the pages are dragged, stretches toward the new tab and settles with a small overshoot. With reduced motion it simply jumps.
- **Top bar:** logo and "NixUra" on the left, avatar on the right. The avatar is a raised navy disc with a thin rose-to-orange ring and an orange initial (2026-12-12; it was a solid gradient).
- **Sheets:** bottom sheets with 28dp top corners and 22dp padding.
- **Section label + See all:** `SectionLabel` (uppercase Eyebrow, muted) takes an optional trailing slot; links to a full list go there as `SeeAllLink` (`components/Primitives.kt`): SmallStrong in textSecondary with a 14dp chevron (mirrors in RTL), 48dp minimum touch height, 12dp side padding, nudged 12dp toward the end so the chevron lines up with the cards' edge. Not rose: rose text on navy is about 3:1 and fails contrast (2026-12-12, Home first).

### Quit-habit card (signature)
The heart of the app. A card painted with a diagonal gradient and a corner glow, coloured by the active streak (brand ramp or the user's chosen shade, starting at about 30% brightness and ending light). Under the name sits the next milestone and the time left ("Next: 1 week · 3d 20h"), as on Home's quit row; the category name is not repeated there and there are no stage dots (owner decision 2026-12-12: the card colour is the stage, the milestone line is its text). It holds a live counter in day/hour/minute/second blocks ticking every second (unit labels at the 11sp eyebrow size). While the current run is the record it says "Your longest streak yet" (flame icon) instead of repeating the time. Top right is a ⋯ button (40dp circle, ink at 10%) that opens the card's options; at the bottom right, beside the longest-streak line, a compact pill "✦ Craving?" (ink at 14% with a 22% hairline, sparkle icon as on the Coach tab, at least 44dp tall; read aloud as "Craving? Talk it through"). The counter is read aloud as one phrase ("3 days, 4 hours, ...") and is not a live region. Text is warm near-white (#FFF7F5) or navy, whichever has more contrast on the card colour; muted text is that ink at 86% or 80%. Corners are 26dp.

### Good-habit liquid card (signature)
The card fills with liquid as today's target is reached: green for plain habits, rising water blue for water habits. Each change rises or drains with a short splash, a gentle wave moves while it is partly full, and reaching full plays a light sweep and a small bounce with a firm haptic. With reduced motion the level just jumps. A 7-day row and calendar squares fill up to solid as days are done.

### Prayer card (signature)
A night-sky card with an eight-pointed star tiling, a golden dawn, a mosque and a crescent, edged with a double gold frame. A diagonal band of light slides across it. Each counted prayer sends a burst of gold stars, and the card turns solid gold when every prayer of the day is done. Star-shaped buttons: gold and slowly turning for "+", a quiet outline for "-".

### Guide (intro, tips, Getting started)

- **Intro pages:** navy ground with a soft accent glow at the top, one picture made of real components (quit cards in the real streak colours, sample good-habit and event cards, a coach bubble), Title + Body under it, page dots (the current one a short orange bar), one full-width primary button. Skip is a ghost button at the top end corner.
- **First-step options:** surface rows (radius 18) with a tinted icon tile, title + hint, and a round check at the end; the chosen row is surface-raised with a 1.5 dp orange edge.
- **Spotlight tip:** the screen dims to `#100E24` at 88%, the target shows through a rounded hole (radius 22) with a 2 dp warm ring; the tip is a surface-raised card (Heading, Body, one primary "Got it") above or below the target, wherever there is more room. One tip at a time, at most two per screen. Only its button closes it; taps and scrolls elsewhere are swallowed.
- **Rewards teaser** (`RewardsTeaser`, intro page 4 and the Rewards help topic): the real art of the first Night Journey coin and the first Dawn Badge (76 dp) with name and "1 day", and one locked reward as the rewards screen's mystery tile (`MysteryReward`: dark disc with a "?", no art). Never more than these two examples.
- **Form tip:** a surface-raised strip (radius 16) with a 3 dp warm edge on the start side and an Info icon; Small text. Shown once.
- **Getting started card:** surface-raised card, Heading + "n of m", a thin progress bar, rows with a round tick (green when done, muted label), a chevron on open rows, and an accent "Hide" link at the end.

## Event cards

Each category has its own colour (`eventCategoryColor`): Personal rose, Travel water blue, Work indigo `#7C74E8`, Health green, Celebration orange, Birthday pink `#E77FA8`, Holiday teal `#2AA198`, Task slate `#8B93B8`, Event berry `#C25B8C`, Other lavender. The card is a diagonal tint of it over the surface, stronger as the event comes closer (14 days out → on the day; lighter in light theme so navy text keeps 4.5:1), with a corner glow, a category icon badge and a category-coloured label. On the last day the glow breathes slowly. Past events stay plain. Prayer gold is never an event colour.

**Events list (2026-12-12, owner-approved critique fixes):** only the next event gets the full card, under "Next up"; it may add one muted line with a sparkle, "By then: 11 days clear of Smoking" (the active quit habit whose clean streak will be longest at the event time, `StreakAtTimeCalculator`; in the app only, never in widgets, notifications or shares). Later events are compact rows (`EventCompactRow`, ~72dp, 18dp corners) in the same themed look as the full card, only smaller (owner, 2026-12-12): the category gradient, edge and glow from `eventCardLook`, a 34dp badge in the category accent, a one-line title, the date (no year in the current year, on cards too) with a small bell and count, and "18 days" in the counter style (16sp, tabular) over a muted "to go" on the end side. They sit under muted section labels This week (next 6 days) · This month · Later (`EventTimelineBuilder`). Past events fold into one "Past events (n)" row with a chevron; opened, they show quiet rows ending in "2 days ago". The bell chip reads "2 reminders" aloud. The empty state has a ghost "Import from a calendar" under "Add event".

**Event form:** a live, non-tappable `EventCard` preview at the top (muted "Your event" until named), then Name, Date & time, Category (chips with a dot in the category colour), Reminders. One save model in New and Edit: reminders are a draft until Save, new ones in Edit carry an orange "NOT SAVED YET" eyebrow, and the primary button is pinned in the `SubScreen` bottom bar (greyed out until something changed; a tap on it while the name is empty shows "Give it a name to save." in orange). Back with changes asks "Discard your changes?" with Keep editing (primary) and Discard (secondary, never red). Add to Home screen and Delete live in the header ⋯ sheet, never at the bottom of the form, where the nav bar's Home tab sits on tab screens.

## Voice note sheet ("Dawn horizon", 2026-12-13)

The voice sheet is a night scene that fills the whole sheet, 520dp plus the navigation bar (`presentation/voice/DawnHorizon.kt`; the sheet is `NixSheet(edgeToEdge = true)`, so the scene draws its own handle on the sky and runs behind the navigation bar, while the other voice steps add the usual handle and padding themselves). While the user talks, their voice draws a line of hills along the horizon (63% down): the louder the voice, the higher the hills rise in the middle, settling at the edges, with a rose-orange-rose rim and a soft light along it. The sky warms from the horizon up (orange, rose, purple) with the voice, and the stars fade as it warms (70 stars scattered at random with a fixed seed, a few brighter ones with a faint glow, each twinkling at its own pace). The timer sits in the dark ground under the hills with "Tap anywhere to finish"; the whole scene stops the recording. Understanding: the hills calm, the sky settles at a warm dawn, and the sun (flat Sunrise Orange, no rim) starts fully hidden behind the hills and comes up out of them slowly (2.6 s, slow-out ease), its soft orange glow growing with it (smoothstep, so it never pops in). Review ("Here's what I understood" / "Tap one to change it", no transcript): the scene glides shorter (400dp, 650 ms), the sun finishes rising and then draws its tick like a pen stroke (one even line over both arms, 950 ms, after the sun settles, with a light haptic), and the items slide up as cards in the ground in the result cards' style ("Event: Meeting", the date or count in a small line under it, nothing extra for a quit habit), each with a pencil (a 32dp frosted circle, opens the fix form) and a round check on the end (orange with a navy tick when kept; an empty ring and the card at 50% when left out). Tapping a card also opens the fix form, and Back from the fix form returns to the list (`NixSheet(onBack = …)`, `SheetBackHandler`); a card that needs a fix gets an orange edge and "Needs a fix". Then the Add button. The review cards fade out as the result cards come in. Done: the same scene and the same 400dp height as the review (one `DawnHorizon` call for every step, so it is never rebuilt and the sheet never jumps; only the cards under the hills change), at full dawn; the sun keeps climbing (1.5 s) with its tick (drawn now if the review was skipped), with a firm haptic; the added items slide up one after another as cards in the dark ground ("Quit: Smoking", 180 ms apart), then the Done and Record another buttons. It is always a night scene, in both themes. Reduced motion: no waves or twinkle (the hills still follow the voice), the sun and the tick appear without moving.

## Brand marks

- **Logo:** the official broken-chain artwork without its dark square (`composeResources/drawable/nixura_logo.png`, cut out of the launcher foreground), lifted off the top bar with a soft drop shadow (38dp, the logo tinted black at 60%, offset 1/3dp, blurred 3dp) in the dark theme. The light theme uses its own cut-out, `nixura_logo_light.png` (from the owner's white-background artwork, kept at `docs/assets/nixura-logo-light-source.webp`), because the dark cut has see-through gaps in the chain that show on cream; its shadow is Purple `#451952` at 28% instead of black. The landing screen keeps the full icon (`nixura_icon.png`, 88dp).
- **One gradient control per screen (2026-12-12, owner request):** the solid gradient circle is the Home voice mic (`VoiceMicButton`, 54dp, sunrise orange-to-gold with a soft halo and a navy icon, so it never reads as one of the rose log "+" buttons). The header "+" in Quit, Build, Events and chat history (`GlowIconButton`) is now a flat rose tint (22%) with a rose edge (55%) and a light icon, and the avatar is a raised navy disc inside a thin gradient ring. `Modifier.cardGlow` stays for the water quick-add and the Islamic-art tiles. The good-habit "+" on cards still follows its card (next item).
- **Build tab and good-habit form (2026-12-12, owner-approved critique):** long-press on a Build card lifts it (scale 1.03, 16dp shadow, haptic) and drags it to a new place; cards look the same. On the form, a water habit's selections (chips, switches, the cursor, the water steppers' filled buttons) are deep water blue (`waterDeep`, `#2B64B0` dark / `#2E78C4` light), as a prayer habit's are gold. "You already track X" sits on a frosted strip (surface at 78% with the frost rim, 18dp corners) so it reads over the water and gold backdrops, with an underlined "Open X" link in the page ink and a secondary "Add a second card" button. The water pour starts wide at the top of the screen (11dp → 5dp), falls with gravity easing and lands with a larger splash.
- **Good-habit "−" and "+" match their card (owner request 2026-11-14, `GoodHabitButton`):** on plain cards the buttons follow the card's fill: while the card is empty (night-coloured) the "+" is the rose action in the cards' recipe and the "−" a quiet tint of the card's ink; as the card fills with emerald (by 40%) both turn emerald; the done tick is pale emerald (never plain white). On water the "+" starts exactly like the other cards' rose "+" (same `cardGlow` recipe) and its colours blend gradually into a blue drop as the glass fills (fully blue by 40%); the "−" stays frosted white. Prayer keeps its gold stars.
- Prayer look: selections are gold (`PrayerPalette.Gold` with night text) instead of rose; decorative stars stay in the side margins; the moon has a soft glow, never a button-shaped circle.

## Notifications (Android)

- **Small icon:** one colour, white on transparent, 24dp with 2-unit round lines (Android tints it). A good habit shows its card's glyph (`HabitTopic.icon()`, drawn by the same code). Water and prayer keep the drop and the arch with a star. A quit habit always shows the broken chain, never its category.
- **NixUra mark (`ic_notification`, owner's choice 2026-11-22):** the logo's broken N with the spark "i", simplified for one colour. Used for Today, app messages, a bundle of several habits and a habit that is not recognised. No notification shows the leaf (cards keep it).
- **Accent:** event wine, quit rose, coach amber, water blue, prayer gold, other good habits with a glyph blush. The **NixUra mark** (Today, app messages, a bundle, an unrecognised habit) takes the app icon's violet (owner decision 2026-12-04): `#A66BEA` on the dark shade (the chain's lit edge), `#7E36C9` on the light one (its mid tone), `res/values*/colors_notification.xml`.
- **Today:** one silent row. Never an event's or a quit habit's name, never promoted. Its middle is ours (`DecoratedCustomViewStyle`, the phone keeps the header and buttons): a progress ring per good habit in its card colour (water `#5BB6EC` / `#2E78C4`, prayer `#F1B451` / `#B5761A`, every other habit Done Green `#4CC38A` / `#2F9E6B` as in the app (owner decision 2026-12-04), dark / light shade, `res/values*/colors_today.xml`), unfinished habits first, names with a capital first letter. Collapsed: small rings with the glyph (an unrecognised habit shows its first letter, bold, in the ring colour) and "Next 8:40 PM" on the end side. Expanded: at most two rows of four (a notification cannot scroll sideways; owner decision 2026-12-03), then quiet lines with small icons for next, event and streak. No ticking countdown in the header.

## Calendars and time

- Every week starts on **Saturday** and ends on Friday, in every language: the card week strips (always this week, days still to come dimmed), the month calendar, the date picker, weekly goals, widgets and reminders (owner decision 2026-11-18, replacing Sunday-first from 2026-11-14; one rule: `CivilCalendar.WEEK_START_ISO_DAY`, `weekColumn`, `weekStartOf`, `inWeekOrder`). In right-to-left layouts the grid runs right to left.
- **Good-habit detail (2026-12-12):** today's card, then a quiet reminder row (bell, Small secondary text, chevron, 48dp tap height), then the four stat tiles and the 7/30-day card (shares wait until the habit is old enough; muted "Shows in N days" in their place), then the calendar. Same header as the quit detail: pencil + `⋯` opening the card's sheet.
- **Quit tab and quit form (2026-12-12):** the Quit tab's summary card shows "Clear time, all habits" (all active streaks added, `counter(28)`), "Longest: <habit> · <n days>", and Saved in exactly the cards' money format (`Currencies.format`, never rounded differently), with a muted chevron at the end that says it opens an info sheet. Long-press a quit card on the Quit tab to drag it (`ReorderableColumn`: the card lifts and follows the finger, neighbours glide aside, the page scrolls near its top and bottom edges, and the card springs into place on release); its ⋯ still opens the options (Home keeps long-press = options). While the list loads a skeleton shaped like the summary and two cards shows after the usual delay. The add form's "Your coach understood" card is **neutral** (Dusk Surface, hairline): a muted eyebrow with a small sparkle icon, the category, the first milestone, the safety note in orange, and the longer "why it matters" behind "More about this". Rose stays for actions only, so the hide-name eye icon is muted too. A gentle orange banner ("You're already tracking X" + "Open X") never blocks saving. The start-time chips sit right under the name, and the button repeats a backdated choice ("Start tracking · Counter starts yesterday"). Colour circles are read out as "Card color: Rose" with a selected state.
- **Quit detail, built for the hard moment (2026-12-12):** `SubScreen` takes an optional `bottomBar`, pinned under the scroll with a hairline above it. On the quit detail it holds a Primary "Craving? Talk it through" (sparkle icon, takes the width) and a Secondary "I slipped". The header has the pencil and a `⋯` (`NixIcon.More`) that opens the quit card's options sheet; no red delete icon in the header. The four stat tiles became one centred record line inside a quiet `NixCard` (value in BodyStrong over a Small muted label, tap for its InfoSheet). The "a slip is not a failure" note shows only under the relapse calendar, once there is a slip. The recovery timeline opens folded on the Up next step with a warm "See the full timeline" toggle ("Show less" to fold). Times until something use `Strings.untilWords` (a day or more rounds up to whole days).
- **Relapse calendar (quit-habit detail, 2026-12-12):** the same month layout (`MonthGrid`, the header and grid `MonthCalendar` uses) and `DaySquare`s. Days with a slip are solid `slip`; clear days stay the quiet raised square; days before tracking began and days to come are inactive (outlined, no fill); today has the usual today border. The header shows "N slips this month"; the previous arrow stops at the month tracking began. Tapping a marked day opens a `NixSheet` with the date and the time of every slip that day, earliest first.
- **Theme colours on good-habit calendars (2026-11-17):** done days, the week strip and the 7/30-day bars use `HabitThemes.visualFor(theme).accent`: water `#5BB6EC` (dark) / `#2E78C4` (light), prayer warm gold `#F1B451` (dark) / `#B5761A` (light), every other theme Done Green. Partial days are discrete steps toward that colour, with a less → more legend.
- Progress rings draw at least a short arc (14°) for any value above zero, so a small value never looks like a lone dot; the track alone shows zero.
- Event countdowns more than a day away show days, hours and minutes (no seconds); past events show one quiet line ("2 days ago").
- Names the user typed are shown with a capital first letter (`forDisplay`, people's names `personForDisplay`); what is saved stays as typed.

## Do's and Don'ts

### Do:
- **Do** use the six brand colours and the semantic tokens in `NixColors.kt`. Add a new colour only as a documented meaning colour.
- **Do** keep rose (plum in light theme) as the one action colour.
- **Do** make every tappable thing respond with the `pressable` dip-and-spring, not a ripple.
- **Do** celebrate the user's own progress with motion (fills, bounces, bursts, the droplet) and give each effect a reduced-motion version.
- **Do** use tabular counter digits for anything that ticks.
- **Do** put text or a marker next to every colour that carries meaning.
- **Do** keep corners soft (14 to 28dp) and edge surfaces with the 1dp hairline.
- **Do** draw UI art in code so it looks the same on Android, iOS and the widgets.

### Don't:
- **Don't** start a habit card bright, or brighten one for decoration. Light is earned by streak time.
- **Don't** use orange, blush, green or gold for a primary action.
- **Don't** use prayer gold anywhere outside the prayer habit.
- **Don't** use red for anything except errors and destructive actions.
- **Don't** add motion that plays on its own without a reason. Motion answers a touch or marks progress (the prayer card's sliding light is the one ambient effect).
- **Don't** let one look split by platform: no Material-only or Apple-only styling beyond safe areas, back gestures and the status bar.
- **Don't** hard-code text in screens. It goes through `Strings.kt`.

## Right-to-left (Arabic)

Layouts use start/end, so they mirror on their own. Arrows that mean a direction (back, chevron, month arrows) are mirrored; checkmarks, play, plus/minus, logos and the habit glyphs are not. The pager, bottom bar and droplet follow the direction; calendars start on Saturday and run right to left. A plus sign before a number keeps its place with a left-to-right mark ("+300 مل"). Numbers can be drawn as Arabic-Indic digits (Settings → Digits), with ٫ as the decimal mark and ٪ for percent.

**Narrow phones (2026-12-12):** design for 360dp width (common Android phones, the owner's test phone), not only 412dp. Values that must stay whole (money, totals) use `FitText`, which shrinks to fit on one line; labels may wrap or ellipsize. Rows of equal cards share one height (`IntrinsicSize.Min`).
