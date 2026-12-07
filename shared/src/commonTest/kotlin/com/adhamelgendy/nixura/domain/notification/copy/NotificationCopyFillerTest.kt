package com.adhamelgendy.nixura.domain.notification.copy

import com.adhamelgendy.nixura.presentation.strings.ArabicStrings
import com.adhamelgendy.nixura.presentation.strings.EnglishStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotificationCopyFillerTest {

    private val en: NotificationCopy = EnglishStrings
    private val ar: NotificationCopy = ArabicStrings
    private val all = CopyValues(habit = "Reading", count = 2, daysLeft = 3, badge = "First week")
    private val everything = CopyTemplate("{habit} · {count}", "{daysLeft} · {badge}")

    @Test fun fillsEveryPlaceholder() {
        val filled = NotificationCopyFiller.fill(NotificationCopyType.CATCH_UP, everything, all, en)
        assertEquals("Reading · 2 days", filled.title)
        assertEquals("3 days · First week", filled.body)
    }

    @Test fun countIsBadgesForBadgeTypes() {
        val filled = NotificationCopyFiller.fill(NotificationCopyType.BADGES_EARNED, CopyTemplate("{count}", "x"), all, en)
        assertEquals("2 badges", filled.title)
    }

    @Test fun singularPhrases() {
        assertEquals("1 day", en.daysPhrase(1))
        assertEquals("1 badge", en.badgesPhrase(1))
    }

    @Test fun arabicPhrasesUseThePluralForms() {
        assertEquals("يوم واحد", ar.daysPhrase(1))
        assertEquals("يومان", ar.daysPhrase(2))
        assertEquals("3 أيام", ar.daysPhrase(3))
        assertEquals("11 يومًا", ar.daysPhrase(11))
        assertEquals("شارة واحدة", ar.badgesPhrase(1))
        assertEquals("شارتان", ar.badgesPhrase(2))
        assertEquals("3 شارات", ar.badgesPhrase(3))
        assertEquals("11 شارة", ar.badgesPhrase(11))
        assertEquals("100 شارة", ar.badgesPhrase(100))
    }

    @Test fun arabicLinesStartRightToLeft() {
        val filled = NotificationCopyFiller.fill(NotificationCopyType.DUE_REMINDER, ar.copyPool(NotificationCopyType.DUE_REMINDER)[0], all, ar)
        assertTrue(filled.title.startsWith("‏"))
        assertTrue(filled.body.startsWith("‏"))
        assertTrue("Reading" in filled.title)
    }

    @Test fun insertedTextIsNeverReadAsAPlaceholder() {
        val weird = all.copy(habit = "{count} club \$1 \"quoted\" 'x'")
        val filled = NotificationCopyFiller.fill(NotificationCopyType.DUE_REMINDER, everything, weird, en)
        assertEquals("{count} club \$1 \"quoted\" 'x' · 2 days", filled.title)
    }

    @Test fun keepsEmojiAndRightToLeftNames() {
        assertEquals("🏃‍♀️ Run", NotificationCopyFiller.cleanName("🏃‍♀️ Run", "x"))
        assertEquals("قراءة القرآن", NotificationCopyFiller.cleanName("  قراءة   القرآن ", "x"))
    }

    @Test fun dropsLineBreaksControlsAndDirectionOverrides() {
        assertEquals("Read a book", NotificationCopyFiller.cleanName("Read\n a\tbook\u0007", "x"))
        assertEquals("evil", NotificationCopyFiller.cleanName("‮evil‬", "x"))
    }

    @Test fun longNamesAreShortenedWithAnEllipsis() {
        val name = NotificationCopyFiller.cleanName("A".repeat(60), "x")
        assertEquals(NotificationCopyFiller.MAX_NAME_LENGTH, name.length)
        assertTrue(name.endsWith("…"))
        val exact = "B".repeat(NotificationCopyFiller.MAX_NAME_LENGTH)
        assertEquals(exact, NotificationCopyFiller.cleanName(exact, "x"))
    }

    @Test fun shorteningNeverSplitsAnEmoji() {
        val name = NotificationCopyFiller.cleanName("😀".repeat(40), "x")
        assertTrue(name.endsWith("…"))
        val body = name.removeSuffix("…")
        assertEquals(0, body.length % 2, "an emoji was cut in half")
        assertTrue(body.last().isLowSurrogate())
        // A family emoji is joined with ZWJs: the cut never ends on a joiner.
        val joined = NotificationCopyFiller.cleanName("x".repeat(25) + "👨‍👩‍👧", "x")
        assertFalse(joined.removeSuffix("…").endsWith("‍"))
    }

    @Test fun blankNamesFallBackToANeutralWordCapitalisedAtTheStart() {
        val blank = all.copy(habit = "   \n ", badge = "")
        val filled = NotificationCopyFiller.fill(NotificationCopyType.BADGE_EARNED, CopyTemplate("{habit} is calling", "Ding: {badge}"), blank, en)
        assertEquals("Your habit is calling", filled.title)
        assertEquals("Ding: a new badge", filled.body)
        // A typed lower-case name is not re-cased.
        val typed = NotificationCopyFiller.fill(NotificationCopyType.DUE_REMINDER, CopyTemplate("{habit} time", "x"), all.copy(habit = "iPhone detox"), en)
        assertEquals("iPhone detox time", typed.title)
    }

    @Test fun unknownOrMissingPlaceholdersNeverShow() {
        val template = CopyTemplate("Hi {name}!", "{habit}: {count} to go, {daysLeft} left")
        val filled = NotificationCopyFiller.fill(NotificationCopyType.DUE_REMINDER, template, CopyValues(habit = "Walk"), en)
        assertEquals("Hi!", filled.title)
        assertEquals("Walk: to go, left", filled.body)
        assertFalse(filled.title.contains('{') || filled.body.contains('{'))
    }

    @Test fun everyPoolTemplateFillsCleanlyInBothLanguages() {
        for (copy in listOf(en, ar)) for (type in NotificationCopyType.entries) {
            copy.copyPool(type).forEachIndexed { i, template ->
                val filled = NotificationCopyFiller.fill(type, template, all, copy)
                val where = "$type #$i in ${if (copy === ar) "ar" else "en"}"
                for (line in listOf(filled.title, filled.body)) {
                    assertFalse(line.contains('{') || line.contains('}'), "raw placeholder in $where: $line")
                    assertTrue(line.isNotBlank(), "blank line in $where")
                    assertFalse('\n' in line, "two lines in $where")
                    assertTrue(emojiCount(line) <= 1, "more than one emoji in $where: $line")
                }
                assertTrue(template.title.length <= 36, "title too long in $where")
                assertTrue(template.body.length <= 64, "body too long in $where")
            }
        }
    }

    @Test fun poolsAreBigEnoughAndTranslated() {
        for (type in NotificationCopyType.entries) {
            val e = en.copyPool(type)
            val a = ar.copyPool(type)
            assertTrue(e.size >= 12, "$type English has ${e.size}")
            assertEquals(e.size, a.size, "$type: Arabic and English pools differ in size")
            assertEquals(e.size, e.toSet().size, "$type: English duplicates")
            assertEquals(a.size, a.toSet().size, "$type: Arabic duplicates")
            e.indices.forEach { assertTrue(e[it] != a[it], "$type #$it is not translated") }
        }
    }

    @Test fun noGuiltWords() {
        val guilt = listOf("miss", "fail", "don't break", "behind", "should have", "lazy", "again?")
        for (type in NotificationCopyType.entries) for (t in en.copyPool(type)) {
            val text = (t.title + " " + t.body).lowercase()
            guilt.forEach { assertFalse(it in text, "guilt word '$it' in: $text") }
        }
    }

    @Test fun badgePoolsWorkWithoutTheHabitName() {
        // A quit habit's hidden name arrives as null: enough templates must remain.
        for (copy in listOf(en, ar)) {
            for (type in listOf(NotificationCopyType.BADGE_EARNED, NotificationCopyType.BADGES_EARNED)) {
                val supplied = setOf(CopyPlaceholder.BADGE, CopyPlaceholder.COUNT)
                val usable = copy.copyPool(type).count { supplied.containsAll(it.placeholders) }
                assertTrue(usable >= 10, "$type has only $usable templates without {habit}")
            }
        }
    }

    /** Pictographs (surrogate pairs) plus the few BMP symbols the pools use; a ZWJ sequence counts once. */
    private fun emojiCount(line: String): Int {
        var count = 0
        var i = 0
        var joined = false
        while (i < line.length) {
            val c = line[i]
            val isEmoji = c.isHighSurrogate() || c in "✨✅✋☔⏳"
            if (isEmoji && !joined) count++
            joined = c == '‍'
            i += if (c.isHighSurrogate()) 2 else 1
        }
        return count
    }
}
