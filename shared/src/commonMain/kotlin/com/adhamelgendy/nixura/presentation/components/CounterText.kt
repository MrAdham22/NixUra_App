package com.adhamelgendy.nixura.presentation.components

import com.adhamelgendy.nixura.domain.calculator.CounterParts
import com.adhamelgendy.nixura.domain.calculator.CounterUnit

/** A counter block's value as text, before the digit setting: days as they are, the other units always two digits. */
internal fun counterValueText(unit: CounterUnit, value: Long): String =
    if (unit == CounterUnit.DAYS) value.toString() else value.toString().padStart(2, '0')

/**
 * The widest the counter's values can get for their current length, written with [widest] (the widest digit in the
 * digits and font the counter is drawn with), so the digits are sized once and stay steady while the seconds tick.
 */
internal fun counterWidthSample(parts: CounterParts, units: List<CounterUnit>, widest: Char): String =
    units.joinToString("") { unit -> widest.toString().repeat(counterValueText(unit, parts.valueOf(unit)).length) }
