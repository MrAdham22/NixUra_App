package com.adhamelgendy.nixura.presentation.components

import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.adhamelgendy.nixura.domain.calculator.CounterParts
import com.adhamelgendy.nixura.domain.calculator.CounterUnit
import com.adhamelgendy.nixura.domain.locale.AppLocales
import com.adhamelgendy.nixura.domain.model.DigitStyle
import com.adhamelgendy.nixura.presentation.locale.AppLocale
import com.adhamelgendy.nixura.presentation.locale.letterSpacing
import com.adhamelgendy.nixura.presentation.locale.style
import com.adhamelgendy.nixura.presentation.theme.NixType
import kotlin.test.Test
import kotlin.test.assertEquals

class CounterTextTest {
    private val parts = CounterParts(days = 12, hours = 23, minutes = 5, seconds = 7)

    @Test
    fun valuesKeepEveryDigitInBothDigitStyles() {
        val texts = parts.visibleUnits.map { counterValueText(it, parts.valueOf(it)) }
        assertEquals(listOf("12", "23", "05", "07"), texts)
        val arabic = AppLocale(AppLocales.ENGLISH, DigitStyle.ARABIC_INDIC)
        assertEquals(listOf("١٢", "٢٣", "٠٥", "٠٧"), texts.map(arabic::digits))
    }

    @Test
    fun widthSampleUsesTheWidestDigitOfTheDrawnDigits() {
        assertEquals("88888888", counterWidthSample(parts, parts.visibleUnits, '8'))
        val arabic = AppLocale(AppLocales.ENGLISH, DigitStyle.ARABIC_INDIC)
        // The sample is measured as drawn: Arabic-Indic digits, never the Latin "88" the counter used to measure.
        assertEquals("٠٠٠٠٠٠٠٠", arabic.digits(counterWidthSample(parts, parts.visibleUnits, '0')))
        // Minutes and seconds are always two digits wide, even when the value is a single digit.
        val short = CounterParts(days = 0, hours = 0, minutes = 4, seconds = 9)
        assertEquals("٨٨٨٨", arabic.digits(counterWidthSample(short, listOf(CounterUnit.MINUTES, CounterUnit.SECONDS), '8')))
    }

    @Test
    fun arabicIndicDigitsDropLetterSpacingInEveryLanguage() {
        // Negative tracking drew two Arabic-Indic digits on top of each other in the English UI ("٢٣" showed as "٢").
        val counter = NixType.counter(30)
        for (language in listOf(AppLocales.ENGLISH, AppLocales.ARABIC)) {
            val locale = AppLocale(language, DigitStyle.ARABIC_INDIC)
            val shown = locale.digits("23")
            assertEquals(0.sp, locale.style(counter, shown).letterSpacing)
            assertEquals(TextUnit.Unspecified, locale.letterSpacing((-0.5).sp, shown))
        }
        // Latin digits in the English UI keep the design's tracking.
        val western = AppLocale(AppLocales.ENGLISH, DigitStyle.WESTERN)
        assertEquals(counter.letterSpacing, western.style(counter, western.digits("23")).letterSpacing)
        assertEquals((-0.5).sp, western.letterSpacing((-0.5).sp, "23"))
    }
}
