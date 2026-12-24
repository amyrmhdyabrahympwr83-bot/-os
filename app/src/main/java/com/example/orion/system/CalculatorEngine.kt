package com.example.orion.system

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object CalculatorEngine {

    fun evaluate(rawExpression: String, useDegrees: Boolean = true): Result<Double> {
        val expr = rawExpression
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", Math.PI.toString())
            .replace("√(", "sqrt(")
            .replace(" ", "")
            .trim()
        if (expr.isEmpty()) return Result.failure(IllegalArgumentException("Empty expression"))
        return try {
            val parser = Parser(expr, useDegrees)
            val result = parser.parse()
            if (result.isNaN() || result.isInfinite()) {
                Result.failure(ArithmeticException("Math error"))
            } else {
                Result.success(result)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun formatResult(value: Double): String {
        if (value == -0.0) return "0"
        val rounded = if (abs(value - value.toLong()) < 1e-10 && abs(value) < 1e15) {
            value.toLong().toString()
        } else {
            "%.10f".format(value).trimEnd('0').trimEnd('.')
        }
        return rounded.ifEmpty { "0" }
    }

    private class Parser(private val input: String, private val useDegrees: Boolean) {
        private var pos = -1
        private var ch = -1

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < input.length) throw IllegalArgumentException("Unexpected '${ch.toChar()}'")
            return x
        }

        private fun nextChar() {
            ch = if (++pos < input.length) input[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Division by zero")
                        x / d
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = input.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                val func = input.substring(startPos, pos).lowercase()
                if (func == "e") {
                    x = Math.E
                } else {
                    x = parseFactor()
                    val toRad = if (useDegrees) Math.PI / 180.0 else 1.0
                    val fromRad = if (useDegrees) 180.0 / Math.PI else 1.0
                    x = when (func) {
                        "sqrt" -> {
                            if (x < 0.0) throw ArithmeticException("Invalid sqrt")
                            sqrt(x)
                        }
                        "sin" -> sin(x * toRad)
                        "cos" -> cos(x * toRad)
                        "tan" -> tan(x * toRad)
                        "asin" -> asin(x) * fromRad
                        "acos" -> acos(x) * fromRad
                        "atan" -> atan(x) * fromRad
                        "log" -> log10(x)
                        "ln" -> ln(x)
                        "abs" -> abs(x)
                        else -> throw IllegalArgumentException("Unknown function '$func'")
                    }
                }
            } else {
                throw IllegalArgumentException("Unexpected syntax")
            }

            while (eat('!'.code)) {
                x = factorial(x)
            }
            if (eat('%'.code)) {
                x /= 100.0
            }
            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }
            return x
        }

        private fun factorial(n: Double): Double {
            if (n < 0 || n > 170 || n != Math.floor(n)) throw ArithmeticException("Invalid factorial")
            var acc = 1.0
            for (i in 2..n.toInt()) acc *= i
            return acc
        }
    }
}
