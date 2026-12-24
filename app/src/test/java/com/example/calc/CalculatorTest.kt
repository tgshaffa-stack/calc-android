package com.example.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CalculatorTest {

    @Test
    fun `multiplication has priority over addition`() {
        assertEquals(14.0, Calculator.evaluate("2+3×4"), 1e-9)
        assertEquals(7.0, Calculator.evaluate("2×3+1"), 1e-9)
    }

    @Test
    fun `parentheses override priority`() {
        assertEquals(20.0, Calculator.evaluate("(2+3)×4"), 1e-9)
        assertEquals(2.0, Calculator.evaluate("((10-4)÷3)"), 1e-9)
    }

    @Test
    fun `unary minus decimals and percent`() {
        assertEquals(-1.5, Calculator.evaluate("−1.5+0"), 1e-9)
        assertEquals(-6.0, Calculator.evaluate("−2×3"), 1e-9)
        assertEquals(0.5, Calculator.evaluate("50%"), 1e-9)
    }

    @Test
    fun `power is right associative`() {
        assertEquals(512.0, Calculator.evaluate("2^3^2"), 1e-9)
        assertEquals(8.0, Calculator.evaluate("2^3"), 1e-9)
    }

    @Test
    fun `functions use degrees and pi`() {
        assertEquals(1.0, Calculator.evaluate("sin(90)"), 1e-9)
        assertEquals(0.0, Calculator.evaluate("cos(90)"), 1e-9)
        assertEquals(3.0, Calculator.evaluate("√9"), 1e-9)
        assertEquals(Math.PI, Calculator.evaluate("π"), 1e-9)
        assertEquals(0.0, Calculator.evaluate("sqrt(0)"), 1e-9)
    }

    @Test
    fun `invalid expressions throw instead of crashing`() {
        assertThrows(CalculatorException::class.java) { Calculator.evaluate("2+") }
        assertThrows(CalculatorException::class.java) { Calculator.evaluate("(2+3") }
        assertThrows(CalculatorException::class.java) { Calculator.evaluate("5÷0") }
        assertThrows(CalculatorException::class.java) { Calculator.evaluate("abc") }
        assertThrows(CalculatorException::class.java) { Calculator.evaluate("sqrt(-4)") }
    }

    @Test
    fun `missing closing parentheses are closed automatically`() {
        assertEquals(7.0, Calculator.evaluate("√49"), 1e-9)
        assertEquals(7.0, Calculator.evaluate("sqrt(49"), 1e-9)
        assertEquals(14.0, Calculator.evaluate("2×(3+4"), 1e-9)
        assertEquals(0.5, Calculator.evaluate("sin(30"), 1e-9)
    }

    @Test
    fun `balancing keeps balanced input untouched`() {
        assertEquals("(2+3)×4", Calculator.balanceParentheses("(2+3)×4"))
        assertEquals("((2)", Calculator.balanceParentheses("((2"))
        assertEquals("2+3", Calculator.balanceParentheses("2+3"))
    }

    @Test
    fun `solution shows school style steps`() {
        assertEquals(listOf("2 + 3 × 4", "= 2 + 12", "= 14"), Calculator.solution("2+3×4"))
        assertEquals(listOf("2 × (3 + 4)", "= 2 × 7", "= 14"), Calculator.solution("2×(3+4)"))
        assertEquals(listOf("sqrt(9)", "= 3"), Calculator.solution("sqrt(9)"))
        assertEquals(listOf("2 ^ 3 ^ 2", "= 2 ^ 9", "= 512"), Calculator.solution("2^3^2"))
    }

    @Test
    fun `format trims floating point noise`() {
        assertEquals("4", Calculator.format(4.0))
        assertEquals("3.5", Calculator.format(3.5))
        assertEquals("0.3", Calculator.format(0.1 + 0.2))
    }
}
