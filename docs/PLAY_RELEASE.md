# Publishing NixUra on Google Play

Step-by-step, in order. Written 2026-12-01. Google changes Play Console screens and rules often, so if a step looks
different, the Play Console help page for that step is the source of truth.

Facts this guide depends on (from the repo, 2026-12-01): `applicationId` `com.adhamelgendy.nixura` (never change it
after publishing), `versionCode = 2`, `versionName = "1.1"` (raised 2026-12-06 so the APK shared with friends installs
over the 1.0 copy), `targetSdk 37`. The release build has **R8 on** and
signs with the upload key named in `%USERPROFILE%\.gradle\gradle.properties`; without those settings it falls back to
the debug key, which is fine for testing on a phone but refused by Play.

## Where things stand (2026-12-01)

| Step | State |
|---|---|
| Release build: R8, resource shrinking, upload-key signing config | Done, release APK tested on the owner's phone (starts, data, sign-in, AI coach reply, Settings) |
| Upload key | Done 2026-12-01: `%USERPROFILE%\nixura-upload.jks` (SHA-1 `CF:E3:2F:4B:CD:9C:27:37:BE:41:C2:22:86:50:ED:DA:4D:79:C2:19`); signed bundle checked with `keytool -printcert` |
| In-app Privacy Policy / Terms | Done (owner notes no longer shown to users) |
| Public Privacy Policy, Terms, Delete-account pages | Live since 2026-12-01: https://nixura.web.app/privacy, /terms, /delete-account |
| Data safety answers | Ready: `docs/legal/PLAY_DATA_SAFETY.md` |
| Store listing text, English + Arabic | Ready: `docs/store/LISTING.md` (limits checked by `tools/check_listing.py`) |
| Feature graphic and phone screenshots | Ready: `docs/store/feature-graphic.png`, `docs/store/screenshots/en` (8), `docs/store/screenshots/ar` (6), from the latest screenshots |
| App icon 512×512 | Ready: `androidApp/src/main/ic_launcher-playstore.png` |
| Play Console account | **You** (Part B) |
| Firebase fingerprints of the upload key and debug key | Done 2026-12-08 (SHA-1 + SHA-256 of each) |
| Firebase fingerprints of the Play signing key | **After the first upload** (A5). Without it, Google sign-in fails for Play installs |
| Google sign-in screen in production | Done 2026-12-09 (anyone with a Google account can sign in) |
| Google verification of the Calendar and Tasks scopes | **Before the public release**: justification + YouTube demo in Google Cloud > Google Auth Platform > Data Access. Until then Calendar import shows an "unverified app" warning |

---

**Note:** release builds are now signed with the upload key, so a release APK cannot be installed over a debug build
on the same phone (different signatures): uninstall first, or keep testing with debug builds.

## Part A: in the code and on your PC

### A1. Create the upload key (once, keep it forever)

In your own terminal, from the repo folder:

```powershell
powershell -ExecutionPolicy Bypass -File tools\setup_upload_key.ps1
```

It asks for a password (twice), creates `%USERPROFILE%\nixura-upload.jks`, adds the four `nixuraUpload*` lines to
`%USERPROFILE%\.gradle\gradle.properties` (outside the repo) and prints the key's SHA-1 and SHA-256.

- **Back up** the `.jks` file and the password (password manager + a second copy). **Never commit them.**
- With Play App Signing (the default), Google holds the real signing key; yours is only the *upload* key. If you lose
  it, Play support can reset it, but it takes days.

### A2. Build the bundle

Play wants an **Android App Bundle (.aab)**, not an APK:

```powershell
.\gradlew.bat :androidApp:bundleRelease
```

Output: `androidApp\build\outputs\bundle\release\androidApp-release.aab`. Check it is signed with your upload key, not
the debug key (it must not say "CN=Android Debug"):

```powershell
keytool -printcert -jarfile androidApp\build\outputs\bundle\release\androidApp-release.aab
```

Every later upload needs a **higher `versionCode`** (2, 3, ...) in `androidApp/build.gradle.kts`. `versionName` is what
users see ("1.0.1").

### A3. R8 (done) and a baseline profile (tried, left out)

- `isMinifyEnabled = true` and `isShrinkResources = true` in `release` (release APK 12.5 MB vs 31.3 MB debug). Keep
  rules in `androidApp/proguard-rules.pro`. Resources read by name (`getIdentifier`, as in `AndroidFirebaseConfig`)
  must be listed in `androidApp/src/main/res/raw/keep.xml`, or resource shrinking removes them (it removed
  `default_web_client_id` and hid the Google sign-in button until 2026-12-03).
- R8 can break code that uses reflection (Room, kotlinx.serialization, Firebase, Facebook SDK): after a change in
  those areas, test the release build on the phone (`.\gradlew.bat :androidApp:assembleRelease`, then
  `adb install -r androidApp\build\outputs\apk\release\androidApp-release.apk`).
- **Compile it after an `adb install`**, or it runs uncompiled and feels laggy until Android compiles it overnight
  (measured 2026-12-01 on the owner's phone: 46% janky frames before, 3.4% after):
  `adb shell cmd package compile -m speed -f com.adhamelgendy.nixura`. Installs from Google Play do not need this.
- **Baseline profile: tried on 2026-12-06 and left out on purpose.** Hand-written wildcard rules
  (`androidApp/src/main/baseline-prof.txt`) for the app and its start-path libraries were measured on a clean emulator
  with the release build: the first frame came about 20-55 ms sooner and Home with its data no sooner, while the app
  used 4 MB (start-path rules only) to 6.5 MB (all the app's code) more memory the whole time it runs. Not worth it for
  an app meant to stay light, so the release APK keeps only the Compose libraries' own profiles (already included).
- A profile generated on a device (module `:baselineprofile` + the Baseline Profile Gradle plugin) lists only what
  start-up really runs and might pay off; measure memory too before keeping one. Run it only on a throwaway emulator:
  it reinstalls the app, so never on the owner's phone or the signed-in emulator.

### A4. Publish the legal pages

```powershell
firebase deploy --only hosting --project nixura
```

Then check https://nixura.web.app/privacy, https://nixura.web.app/terms and https://nixura.web.app/delete-account.
After any change to `docs/legal/*.md`: `python tools\gen_legal_text.py` (in-app copy) and
`python tools\gen_legal_pages.py` (web pages), then deploy again.

### A5. After the first upload: fingerprints (Google and Facebook sign-in)

- Play Console → *Test and release → App integrity → App signing* shows the **app signing key** SHA-1 and SHA-256.
  Add both, and the upload key's (printed by A1), in Firebase console → Project settings → the Android app →
  *Add fingerprint*. Download the new `google-services.json` into `androidApp/`, build a new bundle. **Without this,
  Google sign-in fails for everyone who installs from Play**, even though it works on your debug build.
- Facebook: add the Play signing key's key hash in the Meta developer console (App settings → Android → Key hashes).
  Play Console shows the SHA-1; convert it:
  `python -c "import base64,binascii;print(base64.b64encode(binascii.unhexlify('AA:BB:...'.replace(':',''))).decode())"`.
- Optional hardening: restrict the Firebase API key to the Android app (package + SHA-1) in Google Cloud console →
  Credentials.

The Facebook client token is already in `gradle.properties` on this PC, so the Facebook button is in release builds.

---

## Part B: Play Console account (the step only you can do)

1. Sign up at play.google.com/console with a Google account. Choose **Personal** or **Organization**.
   - Personal: one-time fee (US$25), ID verification, and the testing rule below.
   - Organization needs a D-U-N-S number but skips the 12-tester rule.
2. Verify your identity and a contact phone/email. A **public developer email** is shown on the store page (use
   adhamelgendydev@gmail.com, the one in the policies).
3. If you will ever charge money (the paid AI plan), set up a **payments profile** too.

### The rule that adds two weeks (new personal accounts)

Personal accounts created after 13 November 2023 must run a **closed test with at least 12 testers who stay opted in
for 14 days in a row** before they can apply for production. Line up 12+ real testers (friends, family, a developer
community) and ask them to actually open the app over those days: Google can turn down the production request if
testers barely used it.

---

## Part C: create the app and fill the forms

Play Console → *Create app*: name **NixUra**, default language English (United States), App, Free.

Then **Dashboard → "Set up your app"**. Everything here must be done before any release:

| Form | What to give |
|---|---|
| Privacy policy | https://nixura.web.app/privacy |
| App access | "All functionality is available without special access": sign-in is optional; guests use everything except sync and the AI coach. (If asked, the AI coach needs a free account made in the app.) |
| Ads | No ads |
| Content rating | IARC questionnaire: no violence, no gambling with money, no user-to-user chat; the app *mentions* alcohol, tobacco, drugs and porn only as habits to quit |
| Target audience | 18 and over (addiction topics; keeps the app out of the Families policy) |
| Data safety | Copy the answers from `docs/legal/PLAY_DATA_SAFETY.md`; account deletion URL https://nixura.web.app/delete-account |
| Health apps declaration | Wellness / habit tracking; not a medical device, no medical advice |
| Government, financial, news | No |

**Store listing** (Grow users → Store presence → Main store listing): copy `docs/store/LISTING.md`, upload the icon,
`docs/store/feature-graphic.png` and the screenshots in `docs/store/screenshots/en`. Add an Arabic translation with the
Arabic texts and `docs/store/screenshots/ar`. Category **Health & Fitness**, email adhamelgendydev@gmail.com, website
https://nixura.web.app.

---

## Part D: releases, in this order

1. **Internal testing** (up to 100 testers, no review wait). Upload the `.aab`, add your own email, install from the
   opt-in link. Do A5 now. This is also the **first place the rating card can be seen** (it never shows in a build
   from Android Studio).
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
- Change "Coming soon to app stores" on https://nixura.web.app to the Play link.
- iOS later: create the app in App Store Connect, then put its numeric Apple ID in `APP_STORE_ID` in
  `shared/src/iosMain/.../data/review/IosAppReview.kt` so "Rate NixUra" appears on iPhone.
