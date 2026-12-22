package com.example.calc

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Thrown for any expression that cannot be evaluated. The UI turns it into "Ошибка". */
class CalculatorException(message: String = "Ошибка") : Exception(message)

/**
 * Expression evaluator written from scratch as a recursive descent parser.
 * Pure Kotlin, no Android dependencies, so it is fully unit-testable.
 *
 * Grammar:
 *   expression    := additive
 *   additive      := multiplicative (('+' | '-') multiplicative)*
 *   multiplicative:= unary (('×' | '÷') unary)*
 *   unary         := ('-' | '+') unary | power
 *   power         := postfix ('^' unary)?            // right associative
 *   postfix       := primary '%'*
 *   primary       := number | 'π' | '(' expression ')' | function primary
 *   function      := 'sin' | 'cos' | 'tan' | 'sqrt'
 *
 * Trig functions work in degrees, like a pocket calculator.
 */
object Calculator {

    fun evaluate(raw: String): Double {
        val parser = Parser(Lexer(raw).tokenize())
        val value = parser.parseExpression()
        parser.expectEnd()
        if (value.isNaN() || value.isInfinite()) throw CalculatorException()
        return value
    }

    /** Same as [evaluate], but returns null instead of throwing. */
    fun evaluateOrNull(raw: String): Double? = try {
        evaluate(raw)
    } catch (_: CalculatorException) {
        null
    }

    /** Human friendly number: 3.5 -> "3.5", 4.0 -> "4", 0.1+0.2 -> "0.3". */
    fun format(value: Double): String {
        if (value.isNaN() || value.isInfinite()) throw CalculatorException()
        val rounded = BigDecimal(value.toString()).round(MathContext(12)).toDouble()
        if (rounded == 0.0) return "0"
        if (rounded == rounded.toLong().toDouble()) return rounded.toLong().toString()
        return BigDecimal(rounded.toString()).stripTrailingZeros().toPlainString()
    }

    private enum class TokenType {
        NUMBER, PLUS, MINUS, TIMES, DIVIDE, PERCENT, POWER,
        LPAREN, RPAREN, PI, SIN, COS, TAN, SQRT, END,
    }

    private data class Token(val type: TokenType, val number: Double = 0.0)

    private class Lexer(private val input: String) {
        private var pos = 0

        fun tokenize(): List<Token> {
            val tokens = mutableListOf<Token>()
            while (pos < input.length) {
                val c = input[pos]
                when {
                    c.isWhitespace() -> pos++
                    c.isDigit() || c == '.' -> tokens += Token(TokenType.NUMBER, readNumber())
                    c == 'π' -> { tokens += Token(TokenType.PI); pos++ }
                    c == '√' -> { tokens += Token(TokenType.SQRT); pos++ }
                    c == '+' -> { tokens += Token(TokenType.PLUS); pos++ }
                    c == '-' || c == '−' -> { tokens += Token(TokenType.MINUS); pos++ }
                    c == '*' || c == '×' -> { tokens += Token(TokenType.TIMES); pos++ }
                    c == '/' || c == '÷' -> { tokens += Token(TokenType.DIVIDE); pos++ }
                    c == '%' -> { tokens += Token(TokenType.PERCENT); pos++ }
                    c == '^' -> { tokens += Token(TokenType.POWER); pos++ }
                    c == '(' -> { tokens += Token(TokenType.LPAREN); pos++ }
                    c == ')' -> { tokens += Token(TokenType.RPAREN); pos++ }
                    else -> readWord(tokens)
                }
            }
            tokens += Token(TokenType.END)
            return tokens
        }

        private fun readNumber(): Double {
            val start = pos
            var dots = 0
            while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) {
                if (input[pos] == '.') dots++
                pos++
            }
            val text = input.substring(start, pos)
            if (dots > 1 || text == ".") throw CalculatorException()
            return text.toDoubleOrNull() ?: throw CalculatorException()
        }

        private fun readWord(tokens: MutableList<Token>) {
            val start = pos
            while (pos < input.length && input[pos].isLetter()) pos++
            val word = input.substring(start, pos).lowercase()
            if (word.isEmpty()) throw CalculatorException()
            val type = when (word) {
                "sin" -> TokenType.SIN
                "cos" -> TokenType.COS
                "tan" -> TokenType.TAN
                "sqrt" -> TokenType.SQRT
                "pi" -> TokenType.PI
                else -> throw CalculatorException()
            }
            tokens += Token(type)
        }
    }

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0

        private fun peek(): Token = tokens[pos]

        private fun next(): Token = tokens[pos++]

        private fun match(type: TokenType): Boolean {
            if (peek().type == type) {
                pos++
                return true
            }
            return false
        }

        fun parseExpression(): Double = parseAdditive()

        fun expectEnd() {
            if (peek().type != TokenType.END) throw CalculatorException()
        }

        private fun parseAdditive(): Double {
            var value = parseMultiplicative()
            while (true) {
                value = when (peek().type) {
                    TokenType.PLUS -> { next(); value + parseMultiplicative() }
                    TokenType.MINUS -> { next(); value - parseMultiplicative() }
                    else -> return value
                }
            }
        }

        private fun parseMultiplicative(): Double {
            var value = parseUnary()
            while (true) {
                value = when (peek().type) {
                    TokenType.TIMES -> { next(); value * parseUnary() }
                    TokenType.DIVIDE -> {
                        next()
                        val divisor = parseUnary()
                        if (divisor == 0.0) throw CalculatorException()
                        value / divisor
                    }
                    else -> return value
                }
            }
        }

        private fun parseUnary(): Double = when (peek().type) {
            TokenType.MINUS -> { next(); -parseUnary() }
            TokenType.PLUS -> { next(); parseUnary() }
            else -> parsePower()
        }

        private fun parsePower(): Double {
            val base = parsePostfix()
            if (!match(TokenType.POWER)) return base
            val exponent = parseUnary()
            val result = Math.pow(base, exponent)
            if (result.isNaN() || result.isInfinite()) throw CalculatorException()
            return result
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (match(TokenType.PERCENT)) value /= 100.0
            return value
        }

        private fun parsePrimary(): Double {
            val token = next()
            return when (token.type) {
                TokenType.NUMBER -> token.number
                TokenType.PI -> PI
                TokenType.LPAREN -> {
                    val value = parseExpression()
                    if (!match(TokenType.RPAREN)) throw CalculatorException()
                    value
                }
                TokenType.SIN -> sin(Math.toRadians(parsePrimary()))
                TokenType.COS -> cos(Math.toRadians(parsePrimary()))
                TokenType.TAN -> tan(Math.toRadians(parsePrimary()))
                TokenType.SQRT -> {
                    val argument = parsePrimary()
                    if (argument < 0) throw CalculatorException()
                    sqrt(argument)
                }
                else -> throw CalculatorException()
            }
        }
    }
}
