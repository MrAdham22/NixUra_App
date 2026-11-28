package com.adhamelgendy.nixura.domain.relapse

import com.adhamelgendy.nixura.domain.coach.durationText
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** How the user says they feel right after a slip (the chips on the support sheet). */
enum class SlipFeeling { SAD, ANGRY, ASHAMED, TIRED, HOPELESS, OKAY }

/** What kind of slip this is, from the numbers; it decides the tone when no feeling is picked. */
enum class SlipSituation {
    /** The very first relapse on this habit. */
    FIRST,

    /** It ended a streak of a week or more. */
    AFTER_LONG_STREAK,

    /** The third slip (or more) in seven days: comfort turns gently towards the pattern. */
    FREQUENT,
    USUAL,
}

/** The numbers about the slip, read just before it was recorded. */
data class SlipFacts(
    /** The streak this slip ended. */
    val endedStreak: Duration,
    /** The best streak on this habit, this one included. */
    val best: Duration,
    /** Relapses recorded before this one. */
    val earlierRelapses: Int,
    /** Relapses in the last seven days, this one included. */
    val lastSevenDays: Int,
) {
    val situation: SlipSituation get() = when {
        earlierRelapses == 0 -> SlipSituation.FIRST
        lastSevenDays >= 3 -> SlipSituation.FREQUENT
        endedStreak >= 7.days -> SlipSituation.AFTER_LONG_STREAK
        else -> SlipSituation.USUAL
    }
}

/** One message of comfort. [id] is stable across languages, so the no-repeat rule works in both. */
data class ComfortLine(val id: String, val title: String, val body: String)

/**
 * Words for the moment right after a slip: the support sheet and the next morning's private note. Pure and
 * deterministic for a given seed. Nothing here ever shames, counts failures or says "relapse" outside the app.
 *
 * No-repeat rule: a line shown recently (the [pick] history, newest first) is not shown again while an unseen line
 * fits; when every fitting line was seen, the one seen longest ago comes back first.
 */
object SlipComfort {

    /** The line for this slip: the feeling's lines when one is picked, else the situation's, else the general ones. */
    fun pick(facts: SlipFacts, feeling: SlipFeeling?, recent: List<String>, arabic: Boolean, random: Random): ComfortLine {
        val fitting = when {
            feeling != null -> FEELING.getValue(feeling)
            facts.situation != SlipSituation.USUAL -> SITUATION.getValue(facts.situation) + GENERAL
            else -> GENERAL
        }
        return choose(fitting, recent, random).localized(arabic)
    }

    /** One short sentence built from the user's own numbers. */
    fun personalLine(facts: SlipFacts, arabic: Boolean): String {
        val ended = durationText(facts.endedStreak, arabic)
        val best = durationText(facts.best, arabic)
        return when {
            facts.endedStreak < 1.hours -> if (arabic) {
                "هذه الدقيقة بداية جديدة. يمكنك أن تبدأ من جديد الآن."
            } else {
                "This minute is a fresh start. You can begin again right now."
            }
            facts.endedStreak >= facts.best -> if (arabic) {
                "بقيت بعيدًا $ended، وهي أطول مدة لك حتى الآن. تبقى محفوظة في سجلّك."
            } else {
                "You stayed clear for $ended, your best yet. That stays in your history."
            }
            else -> if (arabic) {
                "بقيت بعيدًا $ended، وأطول مدة لك $best. كلاهما لك ولا يمحوه تعثّر."
            } else {
                "You stayed clear for $ended, and your best is $best. Both are yours, and one slip doesn't erase them."
            }
        }
    }

    /** The private note the day after a slip: no name, no habit, nothing about what happened. */
    fun morningNote(seed: Long, recent: List<String> = emptyList(), arabic: Boolean): ComfortLine =
        choose(MORNING, recent, Random(seed)).localized(arabic)

    /** Every line, for tests: ids must be unique and every line must have both languages. */
    internal val all: List<Entry> get() = GENERAL + SITUATION.values.flatten() + FEELING.values.flatten() + MORNING

    private fun choose(fitting: List<Entry>, recent: List<String>, random: Random): Entry {
        val unseen = fitting.filter { it.id !in recent }
        if (unseen.isNotEmpty()) return unseen[random.nextInt(unseen.size)]
        // All seen: the one seen longest ago (furthest back in the newest-first history).
        return fitting.maxBy { recent.indexOf(it.id) }
    }

    internal class Entry(val id: String, val en: Pair<String, String>, val ar: Pair<String, String>) {
        fun localized(arabic: Boolean): ComfortLine = (if (arabic) ar else en).let { ComfortLine(id, it.first, it.second) }
    }

    private fun line(id: String, enTitle: String, enBody: String, arTitle: String, arBody: String) =
        Entry(id, enTitle to enBody, arTitle to arBody)

    private val GENERAL = listOf(
        line(
            "g1", "That took honesty", "Telling the truth about a slip is what people who get better do. You're still on the path.",
            "هذا يحتاج إلى صدق", "الصدق مع نفسك بعد التعثّر هو ما يفعله من يتعافون فعلًا. ما زلت على الطريق.",
        ),
        line(
            "g2", "One moment isn't the whole story", "A slip is one moment. The days you stayed clear are still part of you.",
            "لحظة واحدة ليست القصة كلها", "التعثّر لحظة واحدة، والأيام التي بقيت فيها بعيدًا ما زالت جزءًا منك.",
        ),
        line(
            "g3", "Be as kind to yourself as to a friend", "If a friend told you this, you'd be gentle with them. You deserve the same.",
            "كن لطيفًا مع نفسك كما مع صديق", "لو أخبرك صديق بهذا لكنت رفيقًا به. وأنت تستحق الرفق نفسه.",
        ),
        line(
            "g4", "Progress isn't a straight line", "Almost everyone who changes a habit slips along the way. What matters is the next step.",
            "التقدّم ليس خطًا مستقيمًا", "كل من غيّر عادة تقريبًا تعثّر في الطريق. المهم هو خطوتك التالية.",
        ),
        line(
            "g5", "You didn't lose what you learned", "Your body and mind remember the clear days. Starting again is easier than starting the first time.",
            "لم تخسر ما تعلّمته", "جسمك وعقلك يتذكّران الأيام الصافية. البدء من جديد أسهل من البداية الأولى.",
        ),
        line(
            "g6", "This is information, not failure", "A slip shows you a trigger you can plan for. That's useful, not shameful.",
            "هذه معلومة وليست فشلًا", "التعثّر يكشف لك محفّزًا يمكنك الاستعداد له. هذا مفيد وليس عيبًا.",
        ),
        line(
            "g7", "Breathe. You're okay", "Take a slow breath. Nothing is ruined, and you can choose your next hour.",
            "تنفّس. أنت بخير", "خذ نفسًا بطيئًا. لم يفسد شيء، ويمكنك أن تختار ساعتك القادمة.",
        ),
        line(
            "g8", "Still here, still trying", "You opened the app and told the truth. That's what trying looks like.",
            "ما زلت هنا وما زلت تحاول", "فتحت التطبيق وقلت الحقيقة. هكذا تبدو المحاولة.",
        ),
        line(
            "g9", "The next choice is yours", "You don't have to fix everything today. Just make the next small choice a kind one.",
            "الاختيار التالي لك", "لست مضطرًا لإصلاح كل شيء اليوم. فقط اجعل اختيارك الصغير التالي لطيفًا بك.",
        ),
        line(
            "g10", "Falling is part of learning", "Nobody learns to walk without falling. Getting up again is the skill.",
            "السقوط جزء من التعلّم", "لا أحد يتعلّم المشي دون أن يسقط. النهوض من جديد هو المهارة.",
        ),
    )

    private val SITUATION = mapOf(
        SlipSituation.FIRST to listOf(
            line(
                "f1", "Your first slip", "It can sting, but it's very common. It doesn't undo the start you made.",
                "أول تعثّر لك", "قد يؤلم، لكنه شائع جدًا. ولا يلغي البداية التي صنعتها.",
            ),
            line(
                "f2", "Now you know this moment", "The first slip teaches you where the hard moments are. Next time you'll see it coming.",
                "الآن تعرف هذه اللحظة", "أول تعثّر يعلّمك أين تكون اللحظات الصعبة. في المرة القادمة ستراها قادمة.",
            ),
        ),
        SlipSituation.AFTER_LONG_STREAK to listOf(
            line(
                "l1", "That streak was real", "You went a long time without it. That strength didn't disappear tonight.",
                "تلك المدة كانت حقيقية", "بقيت وقتًا طويلًا بعيدًا عنها. وتلك القوة لم تختفِ الآن.",
            ),
            line(
                "l2", "You've proven you can", "You've already done the hardest part once. You know the way back.",
                "أثبتّ أنك تستطيع", "فعلت الجزء الأصعب من قبل، وتعرف طريق العودة.",
            ),
        ),
        SlipSituation.FREQUENT to listOf(
            line(
                "r1", "Let's look at this together", "A few slips close together usually point to one trigger. Talking it through can find it.",
                "لننظر إلى هذا معًا", "التعثّرات المتقاربة غالبًا تشير إلى محفّز واحد. الحديث عنه قد يكشفه.",
            ),
            line(
                "r2", "Hard weeks happen", "This week is heavy, and that's okay to admit. Let's make the next day a little easier.",
                "الأسابيع الصعبة تحدث", "هذا الأسبوع ثقيل، ولا بأس أن تعترف بذلك. لنجعل اليوم التالي أسهل قليلًا.",
            ),
            line(
                "r3", "Change the plan, not yourself", "When slips repeat, the plan needs a tweak. You're not the problem.",
                "غيّر الخطة لا نفسك", "حين يتكرّر التعثّر فالخطة تحتاج تعديلًا. أنت لست المشكلة.",
            ),
        ),
    )

    private val FEELING = mapOf(
        SlipFeeling.SAD to listOf(
            line(
                "s1", "It's okay to feel sad", "Sadness means this matters to you. Let it be here for a moment, then be gentle with yourself.",
                "لا بأس أن تحزن", "الحزن يعني أن الأمر يهمّك. اسمح له بالبقاء قليلًا، ثم كن لطيفًا مع نفسك.",
            ),
            line(
                "s2", "You're not alone in this", "Many people feel exactly this after a slip. It passes, and you'll feel steadier.",
                "لست وحدك في هذا", "كثيرون يشعرون بهذا تمامًا بعد التعثّر. سيمرّ، وستشعر بثبات أكبر.",
            ),
            line(
                "s3", "Small comfort counts", "A glass of water, fresh air, a message to someone you like. Small things help more than you think.",
                "الراحة الصغيرة مهمّة", "كوب ماء، هواء نقي، رسالة لشخص تحبّه. الأشياء الصغيرة تساعد أكثر مما تظن.",
            ),
        ),
        SlipFeeling.ANGRY to listOf(
            line(
                "a1", "That anger shows you care", "Being angry means you want this change. Let's turn that energy into a plan.",
                "هذا الغضب يدل على اهتمامك", "غضبك يعني أنك تريد هذا التغيير. لنحوّل هذه الطاقة إلى خطة.",
            ),
            line(
                "a2", "Let the heat pass first", "Anger fades within minutes if you let it. Move, stretch or breathe, then decide what's next.",
                "دع الحرارة تهدأ أولًا", "الغضب يهدأ خلال دقائق إن تركته. تحرّك أو تمدّد أو تنفّس، ثم قرّر ما بعده.",
            ),
            line(
                "a3", "Be firm with the habit, soft with you", "The habit is the opponent, not you. You're on your own side.",
                "كن حازمًا مع العادة ولطيفًا معك", "العادة هي الخصم وليس أنت. أنت في صفّ نفسك.",
            ),
        ),
        SlipFeeling.ASHAMED to listOf(
            line(
                "sh1", "You have nothing to hide here", "Shame says you're bad. The truth is you slipped, and you're facing it. That's brave.",
                "لا شيء تخفيه هنا", "الخجل يقول إنك سيّئ. والحقيقة أنك تعثّرت وتواجه ذلك. وهذه شجاعة.",
            ),
            line(
                "sh2", "A slip is something you did, not who you are", "One action doesn't define you. The person who keeps trying does.",
                "التعثّر فعل وليس هويّتك", "فعل واحد لا يعرّفك. من يستمر في المحاولة هو أنت.",
            ),
            line(
                "sh3", "Shame makes it harder, kindness makes it easier", "Research is clear: people who forgive a slip get back on track faster.",
                "الخجل يصعّب الأمر واللطف يسهّله", "الأبحاث واضحة: من يسامح نفسه على التعثّر يعود إلى المسار أسرع.",
            ),
        ),
        SlipFeeling.TIRED to listOf(
            line(
                "t1", "Rest is part of the plan", "Tiredness makes cravings louder. A good night's sleep is a real step forward.",
                "الراحة جزء من الخطة", "التعب يجعل الرغبة أقوى. نوم جيد الليلة خطوة حقيقية للأمام.",
            ),
            line(
                "t2", "You don't have to be strong all the time", "Running on empty is hard. Let today be a softer day.",
                "لست مضطرًا لأن تكون قويًا دائمًا", "المواصلة بلا طاقة صعبة. اجعل اليوم يومًا ألطف.",
            ),
            line(
                "t3", "Go easy tonight", "Eat something, drink water, rest early. Tomorrow you'll face this with more energy.",
                "خفّف عن نفسك الليلة", "كُل شيئًا واشرب ماء ونم مبكرًا. غدًا ستواجه هذا بطاقة أكبر.",
            ),
        ),
        SlipFeeling.HOPELESS to listOf(
            line(
                "h1", "This feeling will pass", "Right now it may feel like it'll never change, but feelings shift. If it ever feels like too much, please reach out now to someone you trust or your local emergency number.",
                "هذا الشعور سيمرّ", "قد تشعر الآن أن شيئًا لن يتغيّر، لكن المشاعر تتبدّل. وإن شعرت يومًا أن الأمر فوق طاقتك، فتواصل الآن مع شخص تثق به أو مع رقم الطوارئ في بلدك.",
            ),
            line(
                "h2", "You matter more than any streak", "Please don't carry this alone. Talk to someone you trust today, and if you feel unsafe, call your local emergency number.",
                "أنت أهم من أي مدة", "لا تحمل هذا وحدك. تحدّث اليوم مع شخص تثق به، وإن شعرت أنك لست بأمان فاتصل برقم الطوارئ في بلدك.",
            ),
        ),
        SlipFeeling.OKAY to listOf(
            line(
                "o1", "Good. Keep that calm", "Feeling okay after a slip is a strong sign. Let's keep this moment small.",
                "جيد. حافظ على هذا الهدوء", "أن تشعر بأنك بخير بعد التعثّر علامة قوية. لنُبقِ هذه اللحظة صغيرة.",
            ),
            line(
                "o2", "Steady is strong", "No drama, just honesty and a fresh start. That's exactly how it's done.",
                "الثبات قوة", "لا دراما، فقط صدق وبداية جديدة. هكذا يكون الأمر تمامًا.",
            ),
        ),
    )

    private val MORNING = listOf(
        line("m1", "A new day", "A fresh page is open. Your progress is still here.", "يوم جديد", "صفحة جديدة مفتوحة، وتقدّمك ما زال هنا."),
        line("m2", "Good morning", "Today is yours. One kind choice at a time.", "صباح الخير", "اليوم لك. خطوة لطيفة في كل مرة."),
        line("m3", "Starting fresh", "Yesterday is done. You can begin today exactly as you are.", "بداية جديدة", "الأمس انتهى، ويمكنك أن تبدأ اليوم كما أنت."),
        line("m4", "Thinking of you", "However yesterday went, you're worth the effort today.", "نفكّر بك", "مهما كان الأمس، أنت تستحق المحاولة اليوم."),
        line("m5", "A gentle start", "Breathe, drink some water, and take today one hour at a time.", "بداية هادئة", "تنفّس واشرب بعض الماء، وخذ يومك ساعة بساعة."),
    )
}
