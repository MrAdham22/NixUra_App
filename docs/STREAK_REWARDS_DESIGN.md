# Streak rewards: research and directions

Status: **design phase** (2026-12-03). No app code has been written.

**Owner decision (2026-12-04): the blend (section 4).** Next design steps the owner asked for:
1. A mock of a night-sky app background instead of solid navy, to judge noise and depth: `docs/design/night-sky-background-mock.html` (sky strength Solid/Quiet/Balanced/Rich, solid or frosted cards, parallax on scroll and tilt). Waiting for the owner's verdict before the next steps.
   **Owner verdict (2026-12-04):** Balanced on Home, Quiet on text screens, keep the occasional meteors. Being built in its own session (branch `night-sky-background`).
2. More token design options and names: `docs/design/streak-tokens-options.html`. Five families, each with nine tiers (1 day to 1 year), English and Arabic names, and a comeback token: **Dawn Coins** (Rise coin), **Moon Phases** (Hilal to Badr at 30 days, which is one lunar cycle, then Halo, Equinox, Solstice, Full Orbit; comeback: New Moon), **Lights** (Spark, Ember, Candle, Lantern, Torch, Lighthouse, Morning Star, Daybreak, Sun; comeback: Rekindled), **Gem Cuts** (Onyx to Diamond, more facets each tier; comeback: Mended Stone, kintsugi-inspired), **Star Rosettes** (Islamic geometric stars with 4 to 24 points, named after Arabic star names Suhā to Sirius; comeback: Rising Star). Designer pick: Moon Phases for quit habits, Star Rosettes as good-habit seals; runner-up Lights.
   **Owner feedback (2026-12-04):** liked Dawn Coins and Moon Phases, asked for more ideas. Round two: `docs/design/streak-tokens-round2.html`, four new families plus the two favourites for comparison: **Hours of Dawn** (landscape coins, each a named Arabic hour from ʿAtamah to Nahār, the sun higher on every coin; comeback: Another Dawn), **Moon Dinar** (the moon cut through a minted coin; follows the real moon: hilal at 1 day, badr at 14 days, a whole cycle at 30, then moons counted on the rim up to the twelve of al-ḥawl; comeback: Eclipse), **Growth Rings** (one coin per habit that grows a ring per milestone; comeback: Knot), **Astrolabe** (one instrument assembled part by part over a year, Arabic part names; comeback: Al-Jadī, the North Star). Also listed: a coin back side, edge lettering, a minting moment, tilt shine (shown on the page), a coin case, lunar mansions for Your Sky. Correction: round one put the full moon at 30 days, but the badr is the moon of the 14th night. Designer pick: Moon Dinar for quit habits; runner-up Hours of Dawn; Astrolabe as a later one-year project.
   **Owner feedback (2026-12-04):** liked Hours of Dawn, Moon Dinar and Growth Rings, asked for another round. Round three: `docs/design/streak-tokens-round3.html`, three new families plus those three for comparison: **Night Journey** (the moon grows over the dunes for two weeks, sets at 30 days as dawn breaks, then the sun climbs; a footprint trail grows on every coin; built on the proverb عند الصباح يحمد القوم السُّرى; comeback: Suhayl), **Date Palm** (a palm grows on a dawn coin and its dates ripen through ṭalʿ, khalāl, busr, ruṭab, tamr; comeback: Fasīla), **Sand Bottle** (one bottle per habit, a wavy layer of coloured sand per milestone; comeback: Bright Seam). Designer pick: a two-part system, Night Journey as the milestone coins plus a lifetime object per habit (Growth Rings or Sand Bottle).
   **Owner decision (2026-12-04): Night Journey + Sand Bottle + Moon Dinar.** How they live in the app: section 7. Prototype of the Journey screen, the earned moment and the constellations: `docs/design/journey-and-constellations-prototype.html`.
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

## 7. In-app plan (2026-12-04, proposal waiting for the owner's answers)

### Who earns what
| Family | For | Earned at | Comeback token |
|---|---|---|---|
| **Night Journey** coins | quit habits | 1, 3, 7, 14, 30, 60, 90 days, 6 months, 1 year of the current streak, each once per habit | **Suhayl**, after 3 clean days back from a slip (at most once every 30 days) |
| **Moon Dinar** coins | good habits | the same days of the habit's streak (weeks for weekly habits) | **Eclipse**, after 3 completed days back from a broken streak (at most once every 30 days) |
| **Sand Bottle** | every habit, one bottle each | a new layer whenever that habit earns a coin | **Bright Seam**, added with the comeback token |
| **Constellations** (Your Sky) | quit habits | one star per clean day; a finished figure every 5 to 16 stars | **Phoenix**, lit by the first comeback |

Nothing is ever taken away: coins, layers and stars stay after a slip. Only the counter and the card colour restart.

### One place: the Journey screen
Rewards live in **one** screen, not scattered across cards:
- **Sky (top half):** the habit's constellations. Finished ones stay small with their figure; the one being drawn sits in the middle with its lit and missing stars ("Northern Crown, 5 of 7, finishes in 2 days"). Uses the night-sky background, with the occasional meteor.
- **Dunes (bottom half):** quit habits show a footprint trail from the bottom of the screen to the horizon. Earned Night Journey coins stand along it as waymarks; only the next one is shown ahead, as an outline with "in 2 days". Good habits show their Moon Dinar coins along the moon's arc instead of a trail.
- **The camp:** the habit's Sand Bottle stands in the sand at the bottom.
- **Habit chips** at the top switch between habits; each habit has its own journey.
- **Tap anything** to open it in a sheet: a coin (big, tilt shine, tap to flip to the date on the back, its quote, Replay, Share), the bottle (layers with dates), a constellation (figure, story, what it means for you).

### Where rewards do *not* go
- No token pinned on the quit card and no token row on Home. The card keeps only its existing "Next: …" line (now naming the coin: "Next: Badr in 2 days") and a soft edge glow on the day before a milestone.
- No sky band on Home.
- Profile gets a single "Journey" card showing tonight's sky; it opens the Journey screen. A tap on the "Next: …" line of a quit card opens the same screen on that habit.
- Widgets: later and optional (a Journey widget showing the latest coin).

### The earned moment
- Shown **once**, full screen, the next time the app is opened after a coin is earned (skippable, with a reduced-motion version).
- The coin plays its own animation, then its quote appears line by line, then **Keep it** (the coin flies to its waymark) and **Share** (a private share card).
- The bottle layer pours as the second part of the same moment; a finished constellation is a third part when it falls on the same day (days 7, 14 and 30). Never more than three parts.
- Notification: "A new coin is waiting for you", never the habit name unless the user chose to show it (`OutsideAppPrivacy`, with a test).

### Animations, one per token
- **Night Journey:** the coin rises out of the dunes and turns once. Hilal: a thin moon draws itself. Ghurar: the moon brightens in three pulses. Half Moon: the light sweeps across half the disc. Badr: a full-moon glow pulses and the stars turn slowly. Dawn: the moon sinks as a line of light runs along the horizon. Sunrise: the sun breaks the horizon with rays. Morning: the dune shadows shorten. High Sun: the sun climbs to the top. Full Day: the coin flips to show the whole trail as a map. Every coin adds footprints that walk in.
- **Moon Dinar:** the coin drops and is struck (squash and settle), then light shines through the cut moon. Month and later: the new rim moon is struck with a small flash.
- **Sand Bottle:** a thin stream of sand falls from the neck and the new layer settles with a soft wave.
- **Comebacks:** Suhayl rises low on the horizon; the eclipse shadow slides away; the bright seam glows along the layer.

### Quotes (original lines, plus one Arabic proverb)
Arabic lines avoid imperatives and gendered verb endings so they read right for everyone without diacritics.

**Night Journey (quit habits)**
| Coin | English | Arabic |
|---|---|---|
| Hilal, 1 day | You crossed your first night. The moon is only a thread tonight, but it is there, and so are you. | عبرت ليلتك الأولى. القمر الليلة خيط رفيع، لكنه هنا، وأنت هنا أيضًا. |
| Ghurar, 3 days | Three nights, and the light is growing. The hardest nights are the first ones, and they are behind you. | ثلاث ليالٍ والنور يزداد. أصعب الليالي أولها، وقد صارت خلفك. |
| Half Moon, 7 days | A whole week. Half the moon is lit now; half the dark is already behind you. | أسبوع كامل. نصف القمر مضيء الآن، ونصف العتمة صار وراءك. |
| Badr, 14 days | The badr, the brightest night of the month. Two weeks ago this felt impossible; tonight it lights the whole desert. | البدر، أكثر ليالي الشهر نورًا. قبل أسبوعين بدا هذا مستحيلًا، والليلة يضيء الصحراء كلها. |
| Dawn, 30 days | "In the morning, the travellers are glad they travelled by night." A whole month: this is your morning. | عند الصباح يحمد القومُ السُّرى. شهر كامل، وهذا صباحك. |
| Sunrise, 60 days | The sun is up. What was a fight every hour is now just a step on your road. | أشرقت الشمس. ما كان معركةَ كل ساعة صار اليوم خطوةً عادية في طريقك. |
| Morning, 90 days | Ninety days. The shadows are short now; the desert you feared is the road home. | تسعون يومًا. الظلال قصيرة الآن، والصحراء التي خشيتها صارت طريق العودة. |
| High Sun, 6 months | Half a year under an open sky. The trail behind you is longer than you ever imagined. | نصف عام تحت سماء مفتوحة. الطريق خلفك أطول مما تخيلته يومًا. |
| Full Day, 1 year | A full year. You walked from the darkest night into full day, one step at a time. | عام كامل. مشيت من أحلك ليلة إلى وضح النهار، خطوة بعد خطوة. |
| Suhayl (comeback) | When Suhayl rose, desert travellers knew the worst heat was over. You are back on the road, and every step you took before still counts. | حين يطلع سهيل يعرف المسافرون أن أشد الحر انتهى. عدت إلى الطريق، وكل خطوة مشيتها من قبل ما زالت محسوبة. |

**Moon Dinar (good habits)**
| Coin | English | Arabic |
|---|---|---|
| Hilal, 1 day | Every month begins with a thread of light. So does every habit. | كل شهر يبدأ بخيط من نور، وكذلك كل عادة. |
| Ghurar, 3 days | Three days in a row: a small, bright blaze. Small things done every day become part of you. | ثلاثة أيام متتالية: غُرّة صغيرة مضيئة. الأشياء الصغيرة التي تتكرر كل يوم تصير جزءًا منك. |
| First Quarter, 7 days | A week. Half a moon, made of seven ordinary days. | أسبوع. نصف قمر صنعته سبعة أيام عادية. |
| Badr, 14 days | Two weeks, and your moon is full. Quiet effort shines brightest. | أسبوعان، وقمرك اكتمل. الجهد الهادئ هو الأكثر نورًا. |
| Month, 30 days | A whole cycle of the moon. Thirty nights, thirty small promises kept. | دورة كاملة للقمر. ثلاثون ليلة، وثلاثون وعدًا صغيرًا وفّيت به. |
| Two Moons, 60 days | Two moons on the rim. This is no longer an attempt; it is a habit. | قمران على الحافة. لم يعد هذا محاولة، صار عادة. |
| Three Moons, 90 days | A whole season of showing up. The moon never rushes, and it never stops. | موسم كامل من الحضور. القمر لا يستعجل، ولا يتوقف. |
| Six Moons, 6 months | Six moons. Half a year of small steps that added up to a different life. | ستة أقمار. نصف عام من خطوات صغيرة صنعت حياة مختلفة. |
| Al-Ḥawl, 1 year | Al-ḥawl: twelve moons, a full year. You kept your light through every phase. | الحَول: اثنا عشر قمرًا، عام كامل. حافظت على نورك في كل أطواره. |
| Eclipse (comeback) | Even the full moon is sometimes covered by a shadow. An eclipse always passes, and the moon is whole again. | حتى البدر يغطيه الظل أحيانًا. الخسوف يمضي دائمًا، ويعود القمر كاملًا. |

**Sand Bottle (every habit)**
| Layer | English | Arabic |
|---|---|---|
| 1, Night | The first grain of sand. Every bottle starts with a dark layer at the bottom. | أول حبة رمل. كل زجاجة تبدأ بطبقة داكنة في القاع. |
| 2, Amethyst | A second layer settles on the first. Nothing you build is wasted. | طبقة ثانية تستقر فوق الأولى. لا شيء تبنيه يضيع. |
| 3, Garnet | Layer by layer, the dark ones become the base that holds the bright ones. | طبقة فوق طبقة، تصير الداكنة أساسًا يحمل المضيئة. |
| 4, Rose | Two weeks of sand. Each layer is a day you chose, turned into something that lasts. | أسبوعان من الرمل. كل طبقة يومٌ اخترته، صار شيئًا يبقى. |
| 5, Ember | A month. The bottle is starting to show a picture, and it is yours. | شهر. بدأت الزجاجة ترسم صورة، وهي صورتك. |
| 6, Dawn | The colours are warming. You can see the dawn rising inside the glass. | الألوان تدفأ. يمكنك أن ترى الفجر يطلع داخل الزجاج. |
| 7, Pearl | Ninety days of layers. Every grain is a moment you held on. | تسعون يومًا من الطبقات. كل حبة فيها لحظةٌ صمدت فيها. |
| 8, Opal | Half a year. The bottle is almost full, and it looks like no one else's. | نصف عام. الزجاجة شبه ممتلئة، ولا تشبه زجاجة أحد غيرك. |
| 9, Sunrise | Full. From night at the bottom to sunrise at the top: your year, in sand and light. | اكتملت. من الليل في القاع إلى الشروق في القمة: عامك، رملًا ونورًا. |
| Bright Seam (comeback) | A thin line of light marks where you came back. No layer was ever poured out. | خيط رفيع من النور يعلّم موضع عودتك. لم تُسكب أي طبقة. |

### Constellation journey (one star per clean day)
Little Bear (Direction, day 7), Northern Crown / al-Fakkah (Healing, 14), Dove (Hope, 21), Eagle (Rising, 30), Lyre (Calm, 36), Swan (Change, 45), Pleiades / al-Thurayyā (Togetherness, 52), Lion (Courage, 61), Andromeda (Freedom, 69), Perseus (Wisdom, 81), Ophiuchus, the Healer (Health, 90), Hercules (Strength, 105), Pegasus (Lightness, 118), Orion (Endurance, 134), Arrow (Focus, 139); Phoenix (Rebirth) lights after a comeback. Real star positions; stars light in order of brightness. A finished constellation shows its lines, an illustrated figure, its story and a line on what it means for the user. The prototype illustrates five figures; the other eleven need the same treatment.

### Data (when building)
- One Room table for earned rewards (habit id, kind, tier, earned at, seen at), with a migration from v10 and Firestore sync. "Seen at" decides whether the earned moment still has to play.
- Stars and constellations are worked out from the clean-day history, like the card colours; only "seen" dates are stored.
- Strings in `Strings.kt` and `ArabicStrings.kt`; story and quote text through `ContentLanguage` if it lives in the domain.

### Open questions for the owner
1. Is the split right: Night Journey for quit habits, Moon Dinar for good habits, a Sand Bottle for every habit?
2. How do people reach the Journey screen: from a card on Profile plus the "Next: …" line (proposed), or a fifth tab in the bottom bar?
3. One sky per habit (proposed), or one shared sky that all quit habits light together?
4. Do good-habit days light stars too, or is the sky only for quit habits?
5. Comeback tokens: after 3 days back, at most once every 30 days. Right numbers?
6. Share card: keep it for the first build, or later?

### Owner answers (2026-12-04)
1. The split is confirmed: Night Journey for quit habits, Moon Dinar for good habits, a Sand Bottle for every habit.
2. Journey gets its **own fifth tab**. A **sky band on Home** and the Profile card also lead there.
3. **Each habit has its own sky.** Entering from the Home sky band or the Profile card shows all the skies together, as an overview; the Journey tab opens one habit.
4. Good-habit days light stars too, but **quit habits and good habits get different constellations**, so their progress is never added together. The list needs splitting into a quit set and a good-habit set.
5. Comeback tokens: after 3 days back, at most once every 30 days (owner agreed with the designer's view).
6. Share card: **later**. Remind the owner about it when the rewards are built.
- Replaying old moments: yes. Sound when a coin is earned: yes. Home-screen widget: no.
- **Constellation art is the first priority before any code.** The owner rejected the prototype figures as not good enough (the Phoenix especially). The art must be perfected first; development waits for it.

### Constellation art: options (2026-12-04, waiting for the owner)
Why the prototype figures look poor: each one is about 30 points typed by hand and smoothed by a formula. That method cannot produce illustration quality; it needs an artist's hand, not more tuning.
- **A. An illustrator (recommended).** One artist draws every figure as vector line art in one style. We send a template per constellation (the real star positions already placed, the frame, line weights, the six colours) and a written brief. The result ships as vectors (no image files), drawn in code like the coins.
- **B. Historic star atlases as the style source.** Public domain and beautiful: al-Ṣūfī's *Book of Fixed Stars* (10th century, Arabic, the strongest fit for NixUra) and Hevelius' *Uranographia* (1690, includes the Phoenix). An artist redraws them as clean modern line art; tracing the old engravings automatically gives messy results.
- **C. AI image tools plus cleanup.** Fast, but the style drifts between figures and it is the "AI look" the owner wants to avoid. Not recommended.
- **D. Hand-written vector art by the developer**, feather by feather. Better than the prototype, but not "legendary" quality for figures like the Phoenix.

Proposed split for item 4 (to finalise after the art direction):
- **Quit habits:** Little Bear (Direction), Northern Crown (Healing), Eagle (Rising), Swan (Change), Andromeda (Freedom), Perseus (Wisdom), the Healer (Health), Hercules (Strength), Orion (Endurance); Phoenix (Rebirth) after a comeback.
- **Good habits:** Lyre (Calm), Arrow (Focus), Dove (Hope), Pleiades (Togetherness), Lion (Courage), Pegasus (Lightness), Dolphin (Joy), Boötes, the herdsman (Patience).

### Owner's painted art and the record token (2026-12-04, sample for review)
The owner made a painted picture for every constellation in the list (19 pictures, kept outside the repo in `D:\Career_development\Claude_app_dev\Constellations`). Sample: `docs/design/constellation-art-and-record-token.html` (published at https://claude.ai/artifact/G1HMzwPZ5EHJinThZAgv2P), using Phoenix and Little Bear.
- **How the art works in the app (approved 2026-12-04):** the painting is the bottom layer, as an image. The stars, lines and motion are drawn in code on top, at the star positions in the painting. **The constellation stays a mystery until it is complete (owner rule):** while unfinished, only the lit stars and their lines show; no name, no shadow of the painting, no unlit stars and no star total ("3 stars lit"). Last star: a flash, the full painting fades in, and the name and story card slide up. This replaces options A–D above.
- The owner replaced the Little Bear picture (`Little Bear Constellation Milestone 2.png`) so the stars sit on the bear.
- **Stars follow the painting, not the real sky.** The pictures place stars where they look good. Recommended: follow the paintings, so the art always matches the lit stars.
- **What the final pictures need:** no title or banner text (removed by hand in the sample), square format, about 100 KB each as WebP (about 2 MB for all 19).
- **Open points for the owner:** two pictures are named "Arrow" (one is an arrow, one is an archer, Sagittarius, not in the list); many pictures use Greek temple ruins, while the other rewards are Arabic; if an image tool made them, check its terms allow use in a paid app.

**Further Than Ever / أبعد من أي وقت (owner idea, 2026-12-04).** A coin earned when, after a slip, a streak passes the best streak ever reached on that habit.
- The old best must be at least 3 days. It can be earned again with each new record after another slip; each record is higher than the last, so it cannot be farmed.
- The back shows both numbers ("12 → 13 days") and the date. Quit habits: Night Journey style with a star; good habits: Moon Dinar style with a crescent.
- The Phoenix marks coming back; this coin marks going further than before.
- Quote: "You fell, got up, and went further than you had ever gone. The old record was never your limit." / «السقوط لم يكن النهاية. الطريق امتد هذه المرة أبعد من أي مرة سابقة، والرقم القديم لم يكن الحد.»
- Needs the best streak and the slip count per habit in the reward state (part of the planned Room migration).

### Owner answers, round two (2026-12-04)
- **Pace:** one star per clean day (or completed day for good habits). A figure with 7 stars finishes in 7 days; the day counts printed on the pictures are ignored.
- **Arrow and Archer:** both are kept. The plain arrow is Arrow (Sagitta, Focus); the archer becomes a new constellation, Archer (Sagittarius). That makes 19 constellations.
- **Art cleanup:** the developer removes the title and banner from all 19 pictures; the owner reviews them.
- **Sound:** free licensed sounds (CC0 or similar), shown to the owner before they go in.

## 9. What was built, and what changed from the plan (2026-12-05)
- **Owner's cleaned art (Constellations 2) replaces the developer's cleanup.** 18 pictures at 1200 × 675 WebP (about 2.2 MB). The folder has two dolphins and two little bears; "Cosmic Dolphin at Sunset" and "Cosmic Little Bear Constellation" are used. **Orion has no picture**, so it is left out of the quit sky until one arrives.
- **Stars follow each painting's real constellation only (owner, 2026-12-05):** only the stars joined by the painted lines, never the extra glints, with the painted lines copied as they are (example: `docs/design/phoenix-constellation-example.jpg`, Phoenix = 10 stars). 141 stars in all, 5 (Dolphin, Lyre) to 12 (Hercules).
- **Way in (owner, 2026-12-05):** behind Home's progress card. A small sky button (or a tap on the card's free space) flips it; the back shows coins, constellations, the next coin and the sky being drawn; a tap opens the Journey screen. The Journey is a pushed screen instead of a fifth tab, because the bar already has five items (Home, Quit, Build, Events, Coach). The Home sky band is replaced by the flip card.
- **No Room table:** rewards are worked out from the history (as the card colours are), so there is no v11 migration and no new sync. Only "moment already shown" is kept, on the phone.
- **Skies:** quit = Little Bear, Northern Crown, Eagle, Swan, Andromeda, Perseus, Healer, Hercules (+ Phoenix at the first comeback); good = Lyre, Arrow, Dove, Pleiades, Lion, Pegasus, Dolphin, Boötes, Archer (Aim).
- **Still to do:** sounds, the "new coin" notification (`OutsideAppPrivacy`), the Profile card, per-coin animations beyond the shared rise-and-turn, bottle layer quotes, the share card (later, owner).

## 10. Owner redesign (2026-12-05)
- The owner rejected the first build's look. **Removed:** constellations and the 18 paintings, the Sand Bottle, the flip card.
- **Kept:** Night Journey coins for quit habits (the round-3 design: a window onto the dunes under the moon).
- **New:** Dawn Badges for good habits (replace Moon Dinar), a struck metal **Sun seal** with a lettered rim in English and Arabic; the sun rises on each badge and is fully up, with rays all round, at one year. Comeback = Rise. Further Than Ever keeps the flag-and-trail coin from the earlier sample (owner). Every span is in days: 180 days and 365 days, never months or a year (owner: days are more motivating).
- **Home:** a new reward pops up on the progress card's corner, half outside it, like a notification; a tap opens the rewards screen, which plays it.
- **Exact art:** the app shows pictures exported from the sample, so it looks exactly like what the owner approved (owner, 2026-12-05).

- **Rewards to come stay hidden (owner, 2026-12-05):** never shown faded. A dark "?" tile (`MysteryReward`) with only the aim ("Reach 30 days"); the next one glows; earning it is a reveal from "?" to the reward.
- **Each reward names its habit (owner, 2026-12-06):** the corner pop-up carries the habit's mark (its colour and icon); the reveal and the sheet say "Earned for: <habit>"; the rewards screen shows the mark next to each habit. Any surface outside the app must pass the name through `OutsideAppPrivacy`.

## 8. Build plan (2026-12-04)
Development goes on this branch, brought up to date with `master`, and ends in one pull request. Each phase is built, tested and installed on the phone before the next.
1. **Art pack.** Clean the 19 pictures (no text; 900 × 789 WebP, about 100 KB each) into Compose resources (`shared/src/commonMain/composeResources/drawable`), so iOS gets them too. For each picture, record its stars (x, y as a share of the picture), its lines and the order they light, in a domain catalogue. Split into a quit set and a good-habit set and fix their order.
2. **Reward rules (domain, pure Kotlin, with tests).** From a habit's day history work out: Night Journey or Moon Dinar coins (1, 3, 7, 14, 30, 60, 90 days, 6 months, 1 year); comeback tokens (3 days back, at most once every 30 days); Further Than Ever (new best after a slip, old best at least 3 days); Sand Bottle layers; stars lit and finished constellations (one per day, Phoenix after the first comeback on quit habits).
3. **Storage.** Room v11 with one table of earned rewards (habit id, kind, tier, earned at, seen at) and `MIGRATION_10_11`; Firestore sync for signed-in users; update `tools/room_migration_check.py`.
4. **Journey tab** (fifth tab): habit chips, the habit's sky (finished figures with their art; the figure in progress shows only its lit stars and lines, no name, no shadow, no total), the trail or moon arc with coins, the Sand Bottle, and sheets for each item. Coins and the bottle are drawn in Compose from the prototype shapes.
5. **Earned moment.** Full screen, once, skippable, reduced-motion version, sound, replay from the sheet. Notification text through `OutsideAppPrivacy`, with a test.
6. **Home sky band and Profile card**, both opening an overview of every habit's sky.
7. **Strings in English and Arabic**, docs (README, PROJECT_CONTEXT, DEVELOPMENT_STATUS), full test run, install on the phone. Remind the owner about the share card.
