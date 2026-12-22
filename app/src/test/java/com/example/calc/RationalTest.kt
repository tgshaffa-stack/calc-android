package com.example.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RationalTest {

    @Test
    fun `adds fractions exactly`() {
        assertEquals("7/12", (Rational.parse("1", "3") + Rational.parse("1", "4")).toFractionString())
        assertEquals("1", (Rational.parse("1", "2") + Rational.parse("2", "4")).toFractionString())
    }

    @Test
    fun `normalises sign and gcd`() {
        assertEquals("1/2", Rational.parse("2", "4").toFractionString())
        assertEquals("-1/2", Rational.parse("1", "-2").toFractionString())
        assertEquals("3", Rational.parse("6", "2").toFractionString())
    }

    @Test
    fun `multiplies and divides`() {
        assertEquals("3/8", (Rational.parse("3", "4") * Rational.parse("1", "2")).toFractionString())
        assertEquals("3/2", (Rational.parse("3", "4") / Rational.parse("1", "2")).toFractionString())
    }

    @Test
    fun `empty fields mean zero and one`() {
        assertEquals("0", Rational.parse("", "").toFractionString())
        assertEquals("1", Rational.parse("1", "").toFractionString())
        assertEquals("1/2", Rational.parse("1", "2").toFractionString())
    }

    @Test
    fun `zero denominator throws`() {
        assertThrows(CalculatorException::class.java) { Rational.parse("1", "0") }
        assertThrows(CalculatorException::class.java) { Rational.parse("1", "1") / Rational.parse("0", "5") }
    }
}
