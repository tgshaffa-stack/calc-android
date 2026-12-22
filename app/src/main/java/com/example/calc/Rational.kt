package com.example.calc

import java.math.BigInteger

/**
 * Exact fraction with a normalised numerator and denominator.
 * Used by the fraction editor: 1/3 + 1/4 is exactly 7/12, not 0.583333.
 */
data class Rational private constructor(
    val numerator: BigInteger,
    val denominator: BigInteger,
) {
    operator fun plus(other: Rational): Rational =
        of(numerator * other.denominator + other.numerator * denominator, denominator * other.denominator)

    operator fun minus(other: Rational): Rational =
        of(numerator * other.denominator - other.numerator * denominator, denominator * other.denominator)

    operator fun times(other: Rational): Rational =
        of(numerator * other.numerator, denominator * other.denominator)

    operator fun div(other: Rational): Rational {
        if (other.numerator.signum() == 0) throw CalculatorException()
        return of(numerator * other.denominator, denominator * other.numerator)
    }

    fun toFractionString(): String =
        if (denominator == BigInteger.ONE) numerator.toString() else "$numerator/$denominator"

    fun toDecimalString(): String = runCatching {
        Calculator.format(numerator.toDouble() / denominator.toDouble())
    }.getOrDefault("…")

    override fun toString(): String = toFractionString()

    companion object {
        fun of(numerator: BigInteger, denominator: BigInteger): Rational {
            if (denominator.signum() == 0) throw CalculatorException()
            var n = numerator
            var d = denominator
            if (d.signum() < 0) {
                n = n.negate()
                d = d.negate()
            }
            val g = n.gcd(d).let { if (it.signum() == 0) BigInteger.ONE else it }
            return Rational(n / g, d / g)
        }

        /** Parses two text fields; an empty field means 0 for numerator and 1 for denominator. */
        fun parse(numerator: String, denominator: String): Rational {
            val n = numerator.trim().ifEmpty { "0" }.toBigIntegerOrNull() ?: throw CalculatorException()
            val d = denominator.trim().ifEmpty { "1" }.toBigIntegerOrNull() ?: throw CalculatorException()
            return of(n, d)
        }
    }
}
