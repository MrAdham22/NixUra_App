# NixUra: Google Play store listing

Copy these into Play Console → Grow users → Store presence → Main store listing (English), then add a translation
(Arabic, ar) with the Arabic texts. Limits are Play's: app name 30, short description 80, full description 4000
characters. `tools/check_listing.py` counts them. No claims we cannot back up: no user numbers, reviews or medical
promises (PRODUCT.md, "Evidence on hand").

Graphics in this folder: `feature-graphic.png` (1024×500), `screenshots/en/*.png` and `screenshots/ar/*.png`
(1080×1920, 9:16), built by `tools/make_store_graphics.py` from the latest app screenshots. App icon: `androidApp/src/main/ic_launcher-playstore.png` (512×512).

Category: **Health & Fitness**. Tags: habit tracker, quit smoking, sobriety. Contact email: adhamelgendydev@gmail.com.
Website: https://nixura.web.app. Privacy policy: https://nixura.web.app/privacy.

---

## English

### App name
NixUra: Quit & Build Habits

### Short description
Quit bad habits, build good ones. Live streaks, no shame, works offline.

### Full description
NixUra helps you quit what is holding you back and build what moves you forward.

QUIT BAD HABITS
Smoking, vaping, alcohol, porn, gambling, sugar, endless scrolling: add what you want to quit and a live counter starts. Every second clean counts, right on the card.
• Cards that lighten as you go: the colour moves from dark to light as your streak grows.
• Slipped? Only the current streak resets. Your history and your longest streak stay. No shame, just a fresh start.
• Gentle support after a slip: a calm word, your own numbers, and a one-minute breathing exercise.
• Recovery timeline: see what changes in your body and mind after 1 day, 1 week, 1 month.
• Money saved: see what you no longer spend.

BUILD GOOD HABITS
Water, workouts, reading, prayer and more. Daily goals or "3 days a week", with streaks, a calendar and gentle reminders. Tap + and it is logged.

COUNT DOWN TO WHAT MATTERS
Exams, trips, birthdays, anniversaries. Countdowns with reminders, and import from Google Calendar or Notion.

A COACH FOR HARD MOMENTS
Having a craving? Open the coach. The built-in coach works offline. Sign in and turn it on to get the AI coach and voice notes.

PRIVATE BY DESIGN
• Works fully offline, no account needed.
• An optional account keeps your data in step on all your devices.
• Hide a habit's name outside the app (notifications, widgets).
• Anonymous usage stats only, never your habits, notes or chats, and you can turn them off.

MADE FOR EVERY DAY
• Home-screen widgets for your counter, quick logging and events.
• Dark and light themes.
• Full Arabic support, right-to-left, with Arabic or Western digits.

NixUra offers support, not medical advice. If you are struggling with addiction, please also reach out to a doctor or a local support line.

---

## العربية (Arabic)

### اسم التطبيق
NixUra: اترك عادة وابنِ أخرى

### وصف قصير
اترك العادات السيئة وابنِ عادات جيدة. عدّاد حيّ، بلا لوم، ويعمل دون إنترنت.

### وصف كامل
يساعدك NixUra على ترك ما يعيقك وبناء ما يدفعك إلى الأمام.

اترك العادات السيئة
التدخين، الفيب، الكحول، الإباحية، القمار، السكر، التصفح بلا نهاية: أضف ما تريد تركه فيبدأ عدّاد حيّ. كل ثانية صمود تُحسب، على البطاقة أمامك.
• بطاقات يفتح لونها مع تقدّمك: يتحوّل اللون من الداكن إلى الفاتح كلما طال صمودك.
• انتكست؟ تُصفَّر السلسلة الحالية فقط. يبقى سجلك وأطول سلسلة لك. بلا لوم، مجرد بداية جديدة.
• دعم هادئ بعد الانتكاسة: كلمة لطيفة، وأرقامك أنت، وتمرين تنفّس لدقيقة.
• مراحل التعافي: اعرف ما يتغيّر في جسمك وذهنك بعد يوم وأسبوع وشهر.
• المال الذي وفّرته: اعرف ما لم تعد تنفقه.

ابنِ عادات جيدة
شرب الماء، الرياضة، القراءة، الصلاة وغيرها. هدف يومي أو «3 أيام في الأسبوع»، مع سلاسل وتقويم وتذكيرات لطيفة. اضغط + وتُسجَّل.

عُدّ الأيام لما يهمّك
امتحانات، رحلات، أعياد ميلاد، مناسبات. عدّ تنازلي مع تذكيرات، واستيراد من تقويم Google أو Notion.

مدرّب للّحظات الصعبة
تشعر برغبة قوية؟ افتح المدرّب. المدرّب المدمج يعمل دون إنترنت. سجّل الدخول وفعّله لتحصل على المدرّب الذكي والملاحظات الصوتية.

خصوصيتك أولًا
• يعمل كاملًا دون إنترنت ودون حساب.
• حساب اختياري يُبقي بياناتك متطابقة على كل أجهزتك.
• أخفِ اسم العادة خارج التطبيق (الإشعارات والأدوات).
• إحصاءات استخدام مجهولة فقط، لا عاداتك ولا ملاحظاتك ولا محادثاتك، ويمكنك إيقافها.

لكل يوم
• أدوات للشاشة الرئيسية للعدّاد والتسجيل السريع والمناسبات.
• مظهر داكن وفاتح.
• عربية كاملة من اليمين إلى اليسار، بأرقام عربية أو غربية.

يقدّم NixUra الدعم لا النصيحة الطبية. إن كنت تعاني من إدمان، فتواصل أيضًا مع طبيب أو خط دعم محلي.

---

## Release notes (first release, "What's new")

English: First release of NixUra. Quit bad habits with live streaks, build good ones, count down to events, and get help from the coach in hard moments.

Arabic: الإصدار الأول من NixUra. اترك العادات السيئة بعدّاد حيّ، وابنِ عادات جيدة، وعُدّ الأيام لمناسباتك، واحصل على دعم المدرّب في اللحظات الصعبة.
