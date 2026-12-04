# Streak rewards: research and directions

Status: **design phase** (2026-12-03). No app code has been written.

**Owner decision (2026-12-04): the blend (section 4).** Next design steps the owner asked for:
1. A mock of a night-sky app background instead of solid navy, to judge noise and depth: `docs/design/night-sky-background-mock.html` (sky strength Solid/Quiet/Balanced/Rich, solid or frosted cards, parallax on scroll and tilt). Waiting for the owner's verdict before the next steps.
   **Owner verdict (2026-12-04):** Balanced on Home, Quiet on text screens, keep the occasional meteors. Being built in its own session (branch `night-sky-background`).
2. More token design options and names: `docs/design/streak-tokens-options.html`. Five families, each with nine tiers (1 day to 1 year), English and Arabic names, and a comeback token: **Dawn Coins** (Rise coin), **Moon Phases** (Hilal to Badr at 30 days, which is one lunar cycle, then Halo, Equinox, Solstice, Full Orbit; comeback: New Moon), **Lights** (Spark, Ember, Candle, Lantern, Torch, Lighthouse, Morning Star, Daybreak, Sun; comeback: Rekindled), **Gem Cuts** (Onyx to Diamond, more facets each tier; comeback: Mended Stone, kintsugi-inspired), **Star Rosettes** (Islamic geometric stars with 4 to 24 points, named after Arabic star names Suhā to Sirius; comeback: Rising Star). Designer pick: Moon Phases for quit habits, Star Rosettes as good-habit seals; runner-up Lights.
   **Owner feedback (2026-12-04):** liked Dawn Coins and Moon Phases, asked for more ideas. Round two: `docs/design/streak-tokens-round2.html`, four new families plus the two favourites for comparison: **Hours of Dawn** (landscape coins, each a named Arabic hour from ʿAtamah to Nahār, the sun higher on every coin; comeback: Another Dawn), **Moon Dinar** (the moon cut through a minted coin; follows the real moon: hilal at 1 day, badr at 14 days, a whole cycle at 30, then moons counted on the rim up to the twelve of al-ḥawl; comeback: Eclipse), **Growth Rings** (one coin per habit that grows a ring per milestone; comeback: Knot), **Astrolabe** (one instrument assembled part by part over a year, Arabic part names; comeback: Al-Jadī, the North Star). Also listed: a coin back side, edge lettering, a minting moment, tilt shine (shown on the page), a coin case, lunar mansions for Your Sky. Correction: round one put the full moon at 30 days, but the badr is the moon of the 14th night. Designer pick: Moon Dinar for quit habits; runner-up Hours of Dawn; Astrolabe as a later one-year project.
   **Owner feedback (2026-12-04):** liked Hours of Dawn, Moon Dinar and Growth Rings, asked for another round. Round three: `docs/design/streak-tokens-round3.html`, three new families plus those three for comparison: **Night Journey** (the moon grows over the dunes for two weeks, sets at 30 days as dawn breaks, then the sun climbs; a footprint trail grows on every coin; built on the proverb عند الصباح يحمد القوم السُّرى; comeback: Suhayl), **Date Palm** (a palm grows on a dawn coin and its dates ripen through ṭalʿ, khalāl, busr, ruṭab, tamr; comeback: Fasīla), **Sand Bottle** (one bottle per habit, a wavy layer of coloured sand per milestone; comeback: Bright Seam). Designer pick: a two-part system, Night Journey as the milestone coins plus a lifetime object per habit (Growth Rings or Sand Bottle). Waiting for the owner's pick.
3. Replace the made-up constellation shapes (key, bird) with real constellations whose stories mean resilience, hope, freedom, strength, wisdom, change and healing. A finished constellation shows its full shape, an illustrated figure over the stars, and a short text on what it represents and how it connects to the user's journey.
Interactive prototype: `docs/design/streak-rewards-prototype.html` (open it in a browser; it was also shared with the owner as a private page). Each direction has four phone screens: Home, the collection, the milestone moment (with Replay) and after a slip. A switch shows the phones in Arabic.

## 1. Where NixUra starts from

- Quit cards already reward time: they warm from navy to blush at 0/1/3/7/14/30 days (`StreakColorProgressionConfig`, `StreakColorMapper`, `ShadeRamp`), with stage dots and "Next: …" from `MilestoneCalculator` (1, 3, 7, 14, 30, 60, 90, 180, 365, then every year).
- A slip resets only the current streak. History and the longest streak stay. The app already has warm support after a slip (feelings, "Talk it through", breathing).
- Good habits have daily targets or N days a week, streaks (in weeks for weekly habits), a calendar and the liquid fill.
- Milestone notifications exist (`NotificationPlanner`, `QUIT_MILESTONE`). Nothing is collected or kept as a reward today.
- Rules that shape any reward: the Earned Light rule (light is earned, never decoration), prayer gold only on the prayer habit, rose as the only action colour, `OutsideAppPrivacy` for anything that leaves the app, Arabic as a full second language, everything drawn in code, works offline.

## 2. Research summary

**What works**
- **Duolingo**: the streak is the centre of its daily loop. Its own A/B tests: the Streak Wager lifted Day-7 retention by 14%; the Weekend Amulet showed that people who binge drop out more than people who pace themselves. Learners who reach a 7-day streak are reported to be 3.6 times more likely to finish a course. Streak freezes and repairs keep people from quitting after one missed day.
- **Apple Fitness awards**: medals with distinct materials and shapes, rare "limited edition" ones, and a dark case where unearned ones wait. The shape and finish of the object carry the feeling.
- **Recovery chips** (AA/NA tradition, I Am Sober, QuitNow): tokens at 24 hours, 30, 60, 90 days, 6 months, 1 year. Instantly understood by people in recovery and respected.
- **Finch**: a companion that grows from self-care, with no punishment for missing days. Very kind, very sticky, but cute art does not fit NixUra's premium tone.
- **Forest**: a tree grows while you stay focused. Strong visual, but the tree dies if you give in.
- **Spotify Wrapped / monthly recaps**: a look back that people share.

**What backfires**
- **Losing everything at once.** Research on relapse describes the *abstinence violation effect*: after a slip, "I've ruined it" thinking makes a full relapse more likely. A reset counter that wipes rewards can be a trigger. Habitica's health loss and Forest's dying tree are examples of punishment that some people love and many abandon.
- **Freezes on a quit habit.** A freeze makes sense for "did I practise today", not for "did I stay clean". It would make the counter lie. Quit habits get no freezes.
- **Rewards you can farm.** If a slip followed by one day gives a new "1 day" reward, slipping becomes worthwhile. Rewards must be earned once per milestone per habit.
- **Endless near-identical badges.** Fifty badges lose value; a few well-made objects keep it.
- **Made-up social proof** ("only 3% reach this"). We have no user numbers, so rarity comes from depth, not percentages.

**Loss aversion versus kindness**
- Loss aversion works (people protect a streak), but in a quit app the loss must be the *current light*, never the person's record.
- The kind version: what you earned stays forever; what restarts is only the counter and the card colour. A slip earns nothing, but *coming back* does (Rise tokens, a welcome-back moment).

**Good habits versus quit habits**
- Good habits: a missed day is normal life. Rest days (earned freezes) and a next-day repair are fair and keep motivation.
- Quit habits: time clean is the truth. No freezes, but rewards that survive a slip and a reason to start again.

## 3. The four directions

All four share three rules: rewards are never taken away, each milestone reward is earned once per habit, and quit habits never get freezes.

### A. Dawn Tokens
A minted token at every milestone, kept on a shelf in Profile, like a recovery chip in the colours of the card ramp.
- **Earned:** 1, 3, 7, 14, 30, 60, 90, 180, 365 days, then every year. Nine materials follow the ramp: Night, Amethyst, Garnet, Rose, Ember, Dawn, Pearl, Opal, Sunrise (never prayer gold). Rarity is depth, not luck.
- **Shows:** a token pinned on the quit card, a row on Home with the next token outlined, the shelf (earned glow, next outlined, later ones as dark slots), the latest token on the quit widget, the milestone notification.
- **Moment:** the token drops, spins three times and lands; rays and sparks; tap to turn it over (date, and "My quit" unless the name is shown).
- **After a slip:** all tokens stay. Rise tokens at 1, 3 and 7 days after a slip reward coming back.
- **Good habits:** hex seals for perfect weeks and 4/12/52 weeks in a row.
- **Premium later:** engraving, animated finishes, a display case.
- **Data:** one earned-token table (habit, tier, date), Room migration, synced.
- **Effort:** medium. **Pros:** understood at once, finite and collectible, small to build. **Cons:** familiar pattern; long gaps after 90 days.

### B. Your Sky
Every clean day lights a star. Each streak draws a constellation (a key, a bird, a broken chain). Your sky keeps every star you ever lit.
- **Earned:** one star per clean day per quit habit; 30 stars complete a constellation; good-habit days become fireflies on the dunes, a met weekly goal adds a lantern.
- **Shows:** a sky band at the top of Home, a mini constellation on each quit card, a full-screen My Sky, a sky widget.
- **Moment:** at 30 days the lines draw from star to star, the shape glows and a shooting star crosses.
- **After a slip:** nothing goes dark. The unfinished constellation stays lit with its dates; the next one starts after 24 hours. The star total only goes up.
- **Arabic:** a natural fit (many star names come from Arabic); the sky itself does not mirror.
- **Premium later:** horizons, constellation shapes, aurora nights.
- **Data:** stars are worked out from the clean-day history, like card colours; only chosen shapes need storing.
- **Effort:** large. **Pros:** it *is* "Night Into Dawn", nobody else has it, a reward every day, the kindest after a slip. **Cons:** most drawing work, performance care on low-end phones, needs a first-run explanation.

### C. Dawn Box
Milestones open a box: pick one of three face-down cards and unlock real looks.
- **Earned:** a box at each milestone reached for the first time. Choices: card colour ramps, app looks, launcher icons, effects (glowing digits, star trail).
- **Shows:** the cards and widgets wear the chosen ramp; a collection screen with locked items saying when they open.
- **After a slip:** nothing locks again. Boxes only at new personal bests (no farming); one comeback box after 3 days back, at most once a month.
- **Premium later:** the natural paid layer (extra packs); earned items stay free forever.
- **Effort:** medium. **Pros:** you see the reward every day, pick-one-of-three is the strongest hook, prepares the shop. **Cons:** ramps outside the six colours stretch the palette rule, icons need owner art, cosmetics say less about the person.

### D. Milestone Moments
No collection: big moments at the right time.
- **What:** the card edge glows the day before a milestone; a full-screen sunrise at the milestone with the counter rolling over; a share card; a journey path with dates and recovery-timeline facts; a monthly recap.
- **Good habits:** rest days, one earned per 7 days in a row, at most two, used by themselves on a missed day; a missed day can be repaired the next day.
- **After a slip:** a "welcome back" moment after 24 hours.
- **Privacy:** the share card says "My quit" unless the user chooses to show the name, through `OutsideAppPrivacy`, with a test.
- **Effort:** small to medium. **Pros:** smallest build, strongest emotional peak, rest days fix good-habit streaks, sharing brings users. **Cons:** nothing to collect between milestones.

## 4. Recommendation: a blend in three steps

**Your Sky as the daily world, Dawn Tokens as the milestone object, the sunrise moment and share card from Milestone Moments, and rest days for good habits. Dawn Box waits for the paid plan.**

1. **Step 1:** milestone moments, tokens and the shelf, Rise tokens, rest days for good habits, the private share card. Ships the core feeling fast.
2. **Step 2:** Your Sky (Home band, My Sky, constellations, sky widget).
3. **Step 3:** Dawn Box looks as the first paid-plan content; anything earned stays free.

Why: tokens give the trophy, the sky gives a reason to open the app every night, moments give the peak, and nothing is ever taken away after a slip.

## 5. Questions for the owner

1. Which direction, or the blend? Any part you dislike in what you saw?
2. Token materials: are Opal (lilac) and the Dawn Box ramps (teal, ocean, violet) acceptable outside the six brand colours, or must everything stay inside them?
3. Should rewards count per habit (a shelf per habit) or across all quit habits together?
4. Rest days for good habits: two at most, earned one per 7 days in a row. Is that right, or do you want them paid later?
5. Share card: hide the habit name by default ("My quit"), with a switch to show it?
6. Should the paid plan later sell looks (Dawn Box packs), or keep all rewards free and sell other things?
7. Launcher icon variants: would you make the artwork, or skip icons?

## 6. Before building (once a direction is chosen)

- A Room migration for earned tokens / rest days / unlocked items, added to sync, with `tools/room_migration_check.py` re-run.
- Strings in `Strings.kt` with Arabic in `ArabicStrings.kt`, counts through `ArabicPlurals`.
- Every animation gets a reduced-motion version; loops use `rememberLoop`.
- Widgets and notifications that show rewards use `OutsideAppPrivacy`, with tests.
- iOS: same Compose UI; any widget part needs WidgetKit later (unverified until built on a Mac).
