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
 * The parser builds a small syntax tree, which lets the app both evaluate the
 * expression and print a school-style step-by-step solution.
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

    private const val MAX_STEPS = 30

    fun evaluate(raw: String): Double {
        val value = eval(parse(raw))
        if (value.isNaN() || value.isInfinite()) throw CalculatorException()
        return value
    }

    /** Same as [evaluate], but returns null instead of throwing. */
    fun evaluateOrNull(raw: String): Double? = try {
        evaluate(raw)
    } catch (_: CalculatorException) {
        null
    }

    /** Appends the closing parentheses the user forgot: "sqrt(49" becomes "sqrt(49)". */
    fun balanceParentheses(raw: String): String {
        var depth = 0
        for (c in raw) {
            when (c) {
                '(' -> depth++
                ')' -> if (depth > 0) depth--
            }
        }
        return if (depth > 0) raw + ")".repeat(depth) else raw
    }

    /**
     * School-style solution, one reduction per line:
     * "2 + 3 × 4" -> ["2 + 3 × 4", "= 2 + 12", "= 14"].
     */
    fun solution(raw: String): List<String> {
        var node = parse(raw)
        val lines = mutableListOf(render(node))
        var guard = 0
        while (node !is Node.Num && guard++ < MAX_STEPS) {
            val (reduced, changed) = reduce(node)
            if (!changed) break
            node = reduced
            lines += "= " + render(node)
        }
        return lines
    }

    /** Human friendly number: 3.5 -> "3.5", 4.0 -> "4", 0.1+0.2 -> "0.3". */
    fun format(value: Double): String {
        if (value.isNaN() || value.isInfinite()) throw CalculatorException()
        val rounded = BigDecimal(value.toString()).round(MathContext(12)).toDouble()
        if (rounded == 0.0) return "0"
        if (rounded == rounded.toLong().toDouble()) return rounded.toLong().toString()
        return BigDecimal(rounded.toString()).stripTrailingZeros().toPlainString()
    }

    // ---------------------------------------------------------------- syntax tree

    private sealed interface Node {
        data class Num(val value: Double) : Node
        data object Pi : Node
        data class Unary(val op: Char, val operand: Node) : Node
        data class Binary(val op: Char, val left: Node, val right: Node) : Node
        data class Function(val name: String, val arg: Node) : Node
        data class Percent(val value: Node) : Node
    }

    private fun parse(raw: String): Node {
        val parser = Parser(Lexer(balanceParentheses(raw)).tokenize())
        val node = parser.parseExpression()
        parser.expectEnd()
        return node
    }

    private fun eval(node: Node): Double = when (node) {
        is Node.Num -> node.value
        Node.Pi -> PI
        is Node.Unary -> -eval(node.operand)
        is Node.Percent -> eval(node.value) / 100.0
        is Node.Function -> {
            val arg = eval(node.arg)
            when (node.name) {
                "sin" -> sin(Math.toRadians(arg))
                "cos" -> cos(Math.toRadians(arg))
                "tan" -> tan(Math.toRadians(arg))
                "sqrt" -> if (arg < 0) throw CalculatorException() else sqrt(arg)
                else -> throw CalculatorException()
            }
        }
        is Node.Binary -> {
            val left = eval(node.left)
            val right = eval(node.right)
            when (node.op) {
                '+' -> left + right
                '-' -> left - right
                '×' -> left * right
                '÷' -> if (right == 0.0) throw CalculatorException() else left / right
                '^' -> Math.pow(left, right).also {
                    if (it.isNaN() || it.isInfinite()) throw CalculatorException()
                }
                else -> throw CalculatorException()
            }
        }
    }

    /** Applies exactly one reduction: the leftmost innermost operation. */
    private fun reduce(node: Node): Pair<Node, Boolean> = when (node) {
        is Node.Num -> node to false
        Node.Pi -> Node.Num(PI) to true
        is Node.Unary -> {
            if (node.operand is Node.Num) {
                Node.Num(eval(node)) to true
            } else {
                val (operand, changed) = reduce(node.operand)
                if (changed) Node.Unary(node.op, operand) to true else node to false
            }
        }
        is Node.Percent -> {
            if (node.value is Node.Num) {
                Node.Num(eval(node)) to true
            } else {
                val (value, changed) = reduce(node.value)
                if (changed) Node.Percent(value) to true else node to false
            }
        }
        is Node.Function -> {
            if (node.arg is Node.Num) {
                Node.Num(eval(node)) to true
            } else {
                val (arg, changed) = reduce(node.arg)
                if (changed) Node.Function(node.name, arg) to true else node to false
            }
        }
        is Node.Binary -> {
            if (node.left is Node.Num && node.right is Node.Num) {
                Node.Num(eval(node)) to true
            } else {
                val (left, leftChanged) = reduce(node.left)
                if (leftChanged) {
                    Node.Binary(node.op, left, node.right) to true
                } else {
                    val (right, rightChanged) = reduce(node.right)
                    if (rightChanged) Node.Binary(node.op, node.left, right) to true else node to false
                }
            }
        }
    }

    private fun precedence(node: Node): Int = when (node) {
        is Node.Binary -> when (node.op) {
            '+', '-' -> 1
            '×', '÷' -> 2
            '^' -> 4
            else -> 1
        }
        is Node.Unary -> 3
        else -> 5
    }

    private fun symbol(op: Char): String = when (op) {
        '+' -> "+"
        '-' -> "−"
        '×' -> "×"
        '÷' -> "÷"
        '^' -> "^"
        else -> op.toString()
    }

    private fun render(node: Node): String = when (node) {
        is Node.Num -> format(node.value)
        Node.Pi -> "π"
        is Node.Unary -> {
            val operand = render(node.operand)
            val needsParens = precedence(node.operand) < 3 || node.operand is Node.Unary
            "−" + if (needsParens) "($operand)" else operand
        }
        is Node.Percent -> {
            val value = render(node.value)
            if (precedence(node.value) < 5) "($value)%" else "$value%"
        }
        is Node.Function -> if (node.name == "sqrt") "√(${render(node.arg)})" else "${node.name}(${render(node.arg)})"
        is Node.Binary -> {
            val p = precedence(node)
            val leftText = render(node.left)
            val leftNeeds = precedence(node.left) < p || (node.op == '^' && precedence(node.left) == p)
            val rightText = render(node.right)
            val rp = precedence(node.right)
            val rightNeeds = rp < p || (rp == p && (node.op == '÷' || node.op == '-'))
            val left = if (leftNeeds) "($leftText)" else leftText
            val right = if (rightNeeds) "($rightText)" else rightText
            "$left ${symbol(node.op)} $right"
        }
    }

    // ---------------------------------------------------------------- lexer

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

    // ---------------------------------------------------------------- parser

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

        fun parseExpression(): Node = parseAdditive()

        fun expectEnd() {
            if (peek().type != TokenType.END) throw CalculatorException()
        }

        private fun parseAdditive(): Node {
            var node = parseMultiplicative()
            while (true) {
                node = when (peek().type) {
                    TokenType.PLUS -> { next(); Node.Binary('+', node, parseMultiplicative()) }
                    TokenType.MINUS -> { next(); Node.Binary('-', node, parseMultiplicative()) }
                    else -> return node
                }
            }
        }

        private fun parseMultiplicative(): Node {
            var node = parseUnary()
            while (true) {
                node = when (peek().type) {
                    TokenType.TIMES -> { next(); Node.Binary('×', node, parseUnary()) }
                    TokenType.DIVIDE -> { next(); Node.Binary('÷', node, parseUnary()) }
                    else -> return node
                }
            }
        }

        private fun parseUnary(): Node = when (peek().type) {
            TokenType.MINUS -> { next(); Node.Unary('-', parseUnary()) }
            TokenType.PLUS -> { next(); parseUnary() }
            else -> parsePower()
        }

        private fun parsePower(): Node {
            val base = parsePostfix()
            return if (match(TokenType.POWER)) Node.Binary('^', base, parseUnary()) else base
        }

        private fun parsePostfix(): Node {
            var node = parsePrimary()
            while (match(TokenType.PERCENT)) node = Node.Percent(node)
            return node
        }

        private fun parsePrimary(): Node {
            val token = next()
            return when (token.type) {
                TokenType.NUMBER -> Node.Num(token.number)
                TokenType.PI -> Node.Pi
                TokenType.LPAREN -> {
                    val node = parseExpression()
                    if (!match(TokenType.RPAREN)) throw CalculatorException()
                    node
                }
                TokenType.SIN -> Node.Function("sin", parsePrimary())
                TokenType.COS -> Node.Function("cos", parsePrimary())
                TokenType.TAN -> Node.Function("tan", parsePrimary())
                TokenType.SQRT -> Node.Function("sqrt", parsePrimary())
                else -> throw CalculatorException()
            }
        }
    }
}
