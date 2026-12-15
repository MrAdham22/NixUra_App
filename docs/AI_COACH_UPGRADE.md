# Upgrading the AI Coach from offline rules to a real AI

> **Built on 2026-11-11.** The real AI coach now exists: the app calls NixUra's Cloudflare Worker (`workers/notion/src/ai`),
> which tries the AI services in order (Gemini, Groq, Qwen, Cloudflare Workers AI, Mistral, OpenRouter, OpenAI; only the free ones have keys, owner decision 2026-11-28; since 2026-12-15 chat and voice notes each have their own order, `AI_CHAT_CHAIN` and `AI_VOICE_CHAIN`, and chat starts on Cloudflare Workers AI (Gemma 4, thinking off), then Gemma on the Gemini key, which has its own free quota) and the app falls
> back to the offline coach. Setup, keys and limits: README, "AI coach and voice notes". How it is wired:
> `docs/PROJECT_CONTEXT.md`, "AI coach and voice notes". The text below is the original guide, kept for background.
>
> **The user corrects the AI (2026-11-14).** Whatever the AI understood from a voice note or suggested in the chat is only a
> proposal. In the review sheet every item has an edit form (kind, name, target or days a week, event title, date/time,
> category), checked with the add form rules in `domain/coach/ai/CoachActionRules`. The corrected values are what
> `ApplyCoachActionsUseCase` saves, and an item that breaks a rule (for example an event in the past) is never added
> until the user fixes it. No change on the Worker: the AI still sends the same action list.
>
> **Water amounts (2026-12-13, owner request, Worker deployed 2026-12-13).** "I want to drink more water" used to come
> back as 1 cup a day. The voice prompt now counts water in 250 ml cups: no amount said = 12 cups (3 litres), litres said
> = 4 cups a litre, ml said = ml / 250 rounded, cups or glasses said = that number. The app already turns N cups into
> an N x 250 ml water goal, so nothing changed in the app. Tested in `workers/notion/test/ai.test.ts`.
>
> **Spoken reminders (2026-12-12, Worker deployed 2026-12-12).** "Kidney medicine 5 times a day, remind me every 3
> hours during the day" used to keep the default reminders. The action list now has optional reminder parts, filled only
> when the user asks to be reminded (English or Arabic): a good habit's `remind` = `{everyHours, from, until, at,
> timesADay}` and an event's `remindBefore` = minutes before it. The prompt maps "during the day" to 09:00-21:00 (the
> app's default window), "in the morning" to 06:00-12:00, "afternoon" 12:00-18:00, "evening" 17:00-23:00. The Worker
> (`cleanActions`) keeps only real values (1-12 h, "HH:MM" read whole, at most 12 times and 3 event reminders); the app
> maps them onto the closest setting it has (`domain/reminder/SpokenReminderMapper`: an interval of 1-12 h in a window of
> at least 2 h; "at 8am and 8pm" = 08:00 to 20:00 every 12 h; "4 times a day" = the window split so 4 fit). The review
> card shows the result with a bell line ("Reminders every 3 h, 9:00 AM to 9:00 PM", "Reminder: 1 hour before"). Nothing
> said = no change. Older apps ignore the new fields.
>
> **Set reminder times (2026-12-12, Worker deployed 2026-12-12, version `0ceb30d3`).** Owner rules: a bare hour 1-11 with no
> AM/PM is **PM** ("at 3, 6 and 8" = 15:00, 18:00, 20:00) unless morning / AM / "الصبح" is said; meals follow an
> Egyptian day (breakfast 09:00, lunch 15:00, dinner 21:00; after = +30 min, before = -30 min; morning 09:00, noon
> 12:00, before bed 23:00; "morning and night" = 09:00 and 21:00); a plain "remind me" for a habit done N > 1 times a day
> = N reminders; quit habits get no reminders (the reply says milestone notes come by themselves); event "the morning
> of" = from 08:00 that day. The app now stores times as **set times** (Room v14) instead of a window + interval, and
> "N times a day" as N set times spread over the window ("4 times a day" = 9 AM, 1 PM, 5 PM, 9 PM). The review card
> says "4 reminders · 9:00 AM, 1:00 PM, 5:00 PM, 9:00 PM".

Status today: the coach is **offline and rule-based** (`domain/coach/CoachEngine.kt` +
`HabitKnowledgeBase.kt`). It is free, private and works without internet. It is bound in
`di/AppModules.kt` as `CoachResponder -> RuleBasedCoachResponder`. A real AI only needs a second
implementation of that one interface — no screen, view model or database change.

## Which AI, and is there a free option?

| Option | Cost | Notes |
|---|---|---|
| **Google Gemini API** (key from Google AI Studio) | Free tier available | Easiest start. Free-tier rate limits are small and change often; Google's free tier terms may allow your prompts to be used to improve their products. Check the current limits/terms before launch. |
| **Gemini through Firebase AI Logic** | Free Spark tier available, paid beyond it | Best fit for a published mobile app: no API key inside the app, and App Check can restrict calls to your genuine app. |
| Other providers with free tiers (Groq, OpenRouter free models, …) | Free tiers vary | Fine for prototypes; limits and model availability change. |

Recommendation: start with **Gemini**, reached **through Firebase AI Logic or a tiny proxy server**,
never with a key compiled into the app.

Verify the current free-tier numbers yourself:
- API keys / limits: https://aistudio.google.com/apikey and https://ai.google.dev/gemini-api/docs/rate-limits
- Firebase AI Logic: https://firebase.google.com/docs/ai-logic

## Getting a Gemini API key (for a proxy or for testing)

1. Sign in at https://aistudio.google.com/apikey with a Google account.
2. Click **Create API key** (create or pick a Google Cloud project when asked).
3. Copy the key. Treat it like a password — do not commit it to git.

## Why not put the key in the app?

Anything inside an APK/IPA can be extracted. Someone could copy your key and burn your quota or
bill. So the key must live on a server (or be managed by Firebase with App Check).

## Recommended architecture

**Owner decision (2026-11-05):** the proxy is a **Cloudflare Worker** using **Workers AI** (free tier to start). The app sends the user's Firebase ID token; the Worker verifies it, refuses guests, and counts about **20 messages per user per day** (D1, not KV: KV's free write limit is too low). More messages need a paid plan bought through Google Play Billing / StoreKit and checked by the Worker. The Worker may read the user's Firestore data with a read-only service account. It is built after Firestore sync and the Notion Worker. The diagram below is the general shape.

```
App (AiCoachResponder) --HTTPS--> your proxy (holds the key, rate-limits) --> Gemini API
                                   └─ or Firebase AI Logic + App Check (no proxy needed)
```

Free proxy options: a Cloudflare Worker, a Firebase Cloud Function, or a small Vercel/Render service.
The proxy should: store the key as a secret, accept only `{ messages, snapshot }`, enforce a per-device
daily limit, and return `{ reply }`.

## Steps in this codebase

1. **Add an HTTP client** (e.g. Ktor client: `ktor-client-core`, `ktor-client-okhttp` for Android,
   `ktor-client-darwin` for iOS, `kotlinx-serialization-json`). Add versions in `gradle/libs.versions.toml`.
2. **Create** `data/coach/AiCoachResponder.kt` implementing `CoachResponder`:

```kotlin
class AiCoachResponder(
    private val api: CoachApi,                  // thin Ktor wrapper around your proxy
    private val fallback: CoachResponder,       // RuleBasedCoachResponder
    private val engine: CoachEngine,
) : CoachResponder {

    override suspend fun respond(userText: String, snapshot: CoachSnapshot): String {
        // 1. Safety first — keep crisis handling LOCAL, never depend on the network for it.
        engine.reply(userText, snapshot, seed = 0).takeIf { engine.isCrisis(userText) }?.let { return it }
        // 2. Ask the AI, fall back to the offline coach on any failure.
        return runCatching { api.chat(userText, snapshot.toPromptContext()) }
            .getOrElse { fallback.respond(userText, snapshot) }
    }

    override suspend fun greeting(snapshot: CoachSnapshot) = fallback.greeting(snapshot)
}
```
   (Make `isCrisis` in `CoachEngine` public — it is currently private.)
3. **Write the system prompt** on the proxy: supportive habit coach; never give medical diagnoses or
   dosing; for alcohol/drug withdrawal advise seeing a doctor; for self-harm talk, respond with care and
   point to local emergency services; keep answers under ~120 words; use the snapshot (habit names,
   streak lengths, good-habit progress, next event).
4. **Bind it** in `di/AppModules.kt`:
   `single<CoachResponder> { AiCoachResponder(get(), RuleBasedCoachResponder(get(), get()), get()) }`
5. **Consent** (changed 2026-12-03, owner decision): there is no consent switch. Signed-in users always
   get the AI; the sign-up and sign-in screens say what is sent (`authAiNote` under the Terms / Privacy
   links) and the Terms of Use (item 4) and Privacy Policy cover it. Guests keep the offline coach.
   Keep the privacy policy and the Play Store *Data safety* form in step with what is sent.
6. **Android manifest**: add `<uses-permission android:name="android.permission.INTERNET" />`.
7. **Test**: offline mode (must fall back cleanly), slow network (typing indicator already exists),
   rate-limit errors, and crisis messages.

## Localisation note

The offline knowledge base (`HabitKnowledgeBase`, `CoachEngine`) is English with a few Arabic keywords
for habit matching. A real multilingual AI makes Arabic replies possible without translating that
content by hand.

## Hidden habit names (2026-11-22)

"Hide name outside the app" masks what is displayed outside the app: the coach's daily check-in and milestone
notifications use `CoachEngine`'s no-name wording. The chat is inside the app and keeps names, and a user who allowed
the online coach still sends habit names. An AI that ever writes notification text must be given the masked name
(`OutsideAppPrivacy.nameOutside`). Confirmed by the owner on 2026-11-28 for the richer context below: a hidden habit
is sent to the AI in full (name, milestones, tips), because the user agreed to the AI coach.

## Richer context (2026-11-28)

Replies were generic because the AI only got numbers. `BuildAiContextUseCase` now also sends, per quit habit, where it
is on the catalog timeline (`stage`, `next`, `nextInHours`; recognised habits only, so the general profile never puts
stages on an unknown habit), `slipTime` (morning/afternoon/evening/night, from `AiHabitInsights.slipTime`), `saved`
(formatted money this streak), `safety` (the catalog's note) and up to two `tips` (habit in focus, else the first two
habits, to keep the prompt short). Good habits add `best` and `last7Percent`. The catalog texts are in the content
language (Arabic when the app is in Arabic). On the Worker, `parseContext` (`quitExtras`) cleans and caps each field
and drops anything malformed; `contextBlock` prints them under each habit as `timeline:`, `tips:` and `safety:` lines,
and the system prompt tells the AI to use them in its own words, say timings differ by person and always pass on a
safety line. Every field is optional on both sides, so an old app and the new Worker (or the reverse) still work.

## Coach voice (2026-11-28)

Owner request: no "I'm not a doctor" line in every reply, and a more professional, supportive coach. `chatSystem` in
`workers/notion/src/ai/prompts.ts` now gives the AI the combined knowledge of a clinical psychologist, an addiction and
behaviour-change specialist, a physician and a sleep and nutrition expert, speaking as a warm, calm friend. It listens
first (names the feeling), uses proven methods in plain words (motivational interviewing, CBT reframes, urge surfing,
if-then plans, habit stacking, self-compassion), treats a relapse as information, and fits the length to the moment
(at most 120 words). Health questions get clear, specific answers with no disclaimers. Kept on purpose: it never
diagnoses, prescribes or gives doses; it points to a professional only when it really matters (severe symptoms,
risky withdrawal such as alcohol or sedatives, pregnancy, a long struggle), once; a catalog safety line is given once per
chat, not every message; self-harm or danger always comes first; and if asked it says it is NixUra's AI coach, not a
licensed doctor (so it never claims a qualification it does not have).
