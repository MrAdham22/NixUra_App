# Publishing NixUra on Google Play

Step-by-step, in order. Written 2026-12-01. Google changes Play Console screens and rules often, so if a step looks
different, the Play Console help page for that step is the source of truth.

Facts this guide depends on (from the repo, 2026-12-01): `applicationId` `com.adhamelgendy.nixura` (never change it
after publishing), `versionCode = 1`, `versionName = "1.0"`, `targetSdk 37`, release build has **no signing config**
and, since 2026-12-01, **R8 on** with a signing config that reads the upload key from `~/.gradle/gradle.properties`
(falls back to the debug key when those properties are missing, so a release build can be tested on a phone; Play
refuses a debug-signed bundle).

---

## Part A: before you upload anything (in the code)

### A1. Create the upload key (once, keep it forever)

```powershell
keytool -genkeypair -v -keystore "$HOME\nixura-upload.jks" -alias nixura-upload -keyalg RSA -keysize 2048 -validity 10000
```

- Keep the `.jks` file and both passwords somewhere safe (password manager + a backup copy). **Never commit it.**
- With Play App Signing (the default), Google holds the real signing key; yours is only the *upload* key. If you lose
  it, Play support can reset it, but it takes days.

### A2. Sign release builds with it

Put the secrets in `%USERPROFILE%\.gradle\gradle.properties` (outside the repo):

```
nixuraUploadStore=C:/Users/<you>/nixura-upload.jks
nixuraUploadStorePassword=...
nixuraUploadKeyAlias=nixura-upload
nixuraUploadKeyPassword=...
```

`androidApp/build.gradle.kts` reads them (`signingConfigs.upload`). Check that the bundle is signed with it:
`keytool -printcert -jarfile androidAppuild\outputsundle
eleasendroidApp-release.aab` must show your
upload key, not "Android Debug".

### A3. Turn on R8 and add a baseline profile

- Done: `isMinifyEnabled = true` and `isShrinkResources = true` in `release` (release APK 12.5 MB vs 31.3 MB debug).
  Keep rules in `androidApp/proguard-rules.pro`.
- R8 can break code that uses reflection (Room, kotlinx.serialization, Firebase, Facebook SDK): after a change in
  those areas, **test the release build on the phone** (`assembleRelease`, then `adb install -r`).
- A baseline profile makes the first launch noticeably faster (module `:baselineprofile` + the Baseline Profile
  Gradle plugin).

### A4. Build the bundle

Play wants an **Android App Bundle (.aab)**, not an APK:

```powershell
.\gradlew.bat :androidApp:bundleRelease
```

Output: `androidApp/build/outputs/bundle/release/androidApp-release.aab`.

Every later upload needs a **higher `versionCode`** (2, 3, ...). `versionName` is what users see ("1.0.1").

### A5. Things only you can set up

- **Facebook client token** in `~/.gradle/gradle.properties` (`nixuraFacebookClientToken=...`), or the Facebook button
  stays hidden in the release build.
- **Firebase / Google sign-in fingerprints.** After the first upload, Play Console → *Test and release → App integrity
  → App signing* shows the **app signing key** SHA-1 and SHA-256. Add both (and the upload key's) in Firebase console
  → Project settings → the Android app → *Add fingerprint*, then download the new `google-services.json`. **Without
  this, Google sign-in fails for everyone who installs from Play**, even though it worked on your debug build.
- **Facebook key hash** of the Play signing key in the Meta developer console (same reason).
- **Restrict the Firebase API key** to the Android app (package + SHA-1) in Google Cloud console → Credentials.

---

## Part B: Play Console account

1. Sign up at play.google.com/console with a Google account. Choose **Personal** or **Organization**.
   - Personal: one-time fee (US$25), ID verification, and the testing rule below.
   - Organization needs a D-U-N-S number but skips the 12-tester rule.
2. Verify your identity and a contact phone/email. A **public developer email** is shown on the store page.
3. If you will ever charge money (the paid AI plan), set up a **payments profile** too.

### The rule that adds two weeks (new personal accounts)

Personal accounts created after 13 November 2023 must run a **closed test with at least 12 testers who stay opted in
for 14 days in a row** before they can apply for production. Plan for it: line up 12+ real testers (friends, family,
an Egyptian dev community), and ask them to actually open the app over those days. Google can reject the production
request if testers barely used it.

---

## Part C: create the app and fill the forms

Play Console → *Create app*: name **NixUra**, default language, App, Free.

Then the **Dashboard → "Set up your app"** checklist. Everything here must be done before any release:

| Form | What to give | Ready in the repo? |
|---|---|---|
| Privacy policy | A **public URL** | Text ready in `docs/legal/PRIVACY_POLICY.md`; still needs a public page |
| App access | Explain that sign-in is optional; guests use everything except sync and AI coach. If reviewers need an account, give a test login | — |
| Ads | "No ads" | — |
| Content rating | IARC questionnaire (no violence; mentions alcohol/drugs/smoking as habits to quit) | — |
| Target audience | 18+ is simplest (addiction topics; avoids the Families policy) | — |
| Data safety | Copy the answers from `docs/legal/PLAY_DATA_SAFETY.md` | Yes |
| Account deletion | A **public URL** where users can ask to delete their account and data | Text ready in `docs/legal/ACCOUNT_DELETION.md`; needs a public page |
| Health apps declaration | NixUra is a wellness/habit app, not a medical device; say so | — |
| Government / financial / news | No | — |

**Store listing** (Grow → Store presence → Main store listing):

- App name (30 chars), short description (80), full description (4000). English and Arabic listings.
- App icon 512×512 PNG: `androidApp/src/main/ic_launcher-playstore.png`.
- Feature graphic 1024×500.
- Phone screenshots: 2 to 8 (the ones in `docs/screenshots` are a start; Play wants real device screenshots, 16:9
  or 9:16).
- Category: **Health & Fitness** (or Lifestyle). Contact email.

---

## Part D: releases, in this order

1. **Internal testing** (up to 100 testers, no review wait). Upload the `.aab`, add your own email, install from the
   opt-in link. This is the **first place the rating card can be seen** (it never shows in a build from Android Studio).
   Also check Google sign-in here (Part A5).
2. **Closed testing** with your 12+ testers, **14 days** (new personal accounts).
3. **Apply for production** (Dashboard → *Apply for production*): a short questionnaire about the test.
4. **Production**: start with a **staged rollout** (for example 20%), watch *Android vitals* for crashes and ANRs,
   then go to 100%.

Review of each release usually takes from a few hours to a few days; the first one can take longer.

---

## Part E: after launch

- Every update: raise `versionCode`, `bundleRelease`, upload to a track, promote to production.
- Reply to reviews in Play Console (Ratings and reviews).
- The **Rate NixUra** row in Settings and the in-app rating card work only once the app is live on Play.
- iOS later: create the app in App Store Connect, then put its numeric Apple ID in `APP_STORE_ID` in
  `shared/src/iosMain/.../data/review/IosAppReview.kt` so "Rate NixUra" appears on iPhone.
