package com.dnavarro.poskmp.ui.venta

import kotlin.math.roundToInt

data class ParsedMultiplierInput(
    val multiplier: Double,
    val remainingQuery: String
)

object SearchMultiplierParser {
    private val multiplierRegex = Regex("""^\s*(\d+(?:\.\d+)?|\.\d+)\*(.*)$""")

    fun parseMultiplierPrefix(input: String): ParsedMultiplierInput? {
        val match = multiplierRegex.matchEntire(input) ?: return null
        val numberStr = match.groupValues[1]
        val remainingQuery = match.groupValues[2]
        val value = numberStr.toDoubleOrNull() ?: return null
        if (!value.isFinite() || value <= 0.0) return null
        return ParsedMultiplierInput(
            multiplier = value,
            remainingQuery = remainingQuery
        )
    }

    fun resolveQuantityForProduct(multiplier: Double, isByWeight: Boolean): Double {
        return if (isByWeight) {
            ((multiplier * 1000.0).roundToInt() / 1000.0).coerceAtLeast(0.001)
        } else {
            multiplier.roundToInt().coerceAtLeast(1).toDouble()
        }
    }

    fun formatMultiplierBadge(multiplier: Double): String {
        val rounded = (multiplier * 1000.0).roundToInt() / 1000.0
        return if (rounded % 1.0 == 0.0) {
            "${rounded.toLong()}×"
        } else {
            "$rounded×"
        }
    }
}
