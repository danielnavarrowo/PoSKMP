package com.dnavarro.poskmp.util

import kotlin.math.abs

/**
 * Shared monetary input caps and PostgreSQL/Supabase numeric bounds used across UI,
 * domain use cases, repositories, and sync validation to prevent barcode bursts and overflow.
 */
object MonetaryBounds {
    /** Maximum user-enterable monetary amount (7 integer digits, 2 decimal places). */
    const val MAX_MONETARY_AMOUNT = 9_999_999.99

    /** Matches empty text or a valid decimal amount up to 7 integer digits and 2 decimal digits. */
    val MONETARY_INPUT_REGEX = Regex("^\\d{0,7}(\\.\\d{0,2})?$")

    /**
     * Maximum absolute values matching PostgreSQL NUMERIC(precision, scale) columns in
     * `supabase_schema.sql`.
     */
    const val SUPABASE_NUMERIC_12_2_MAX = 9_999_999_999.99
    const val SUPABASE_NUMERIC_10_3_MAX = 9_999_999.999
    const val SUPABASE_NUMERIC_10_2_MAX = 99_999_999.99
    const val SUPABASE_NUMERIC_10_4_MAX = 999_999.9999

    /** Minimum absolute overpayment over total before asking for confirmation. */
    const val SUSPICIOUS_OVERPAYMENT_ABSOLUTE_DELTA = 10_000.0

    /** Minimum multiple of total before asking for confirmation alongside the absolute delta. */
    const val SUSPICIOUS_OVERPAYMENT_MULTIPLE = 10.0

    fun isValidMonetaryInput(text: String): Boolean {
        return text.isEmpty() || MONETARY_INPUT_REGEX.matches(text)
    }

    fun isWithinMonetaryCap(value: Double, allowNegative: Boolean = false): Boolean {
        if (!value.isFinite()) return false
        if (!allowNegative && value < 0.0) return false
        return abs(value) <= MAX_MONETARY_AMOUNT
    }

    fun isWithinNumeric12_2(value: Double): Boolean {
        return value.isFinite() && abs(value) <= SUPABASE_NUMERIC_12_2_MAX
    }

    fun isWithinNumeric10_3(value: Double): Boolean {
        return value.isFinite() && abs(value) <= SUPABASE_NUMERIC_10_3_MAX
    }

    fun isWithinNumeric10_2(value: Double): Boolean {
        return value.isFinite() && abs(value) <= SUPABASE_NUMERIC_10_2_MAX
    }

    fun isWithinNumeric10_4(value: Double): Boolean {
        return value.isFinite() && abs(value) <= SUPABASE_NUMERIC_10_4_MAX
    }

    /**
     * Returns true when [pagoCon] is unusually high relative to [total] (both exceeding
     * `total * 10` and `total + 10_000`). Normal bills (e.g. $500 or $1,000 for a small sale)
     * remain unaffected.
     */
    fun isSuspiciouslyHighPayment(pagoCon: Double, total: Double): Boolean {
        if (!pagoCon.isFinite() || !total.isFinite() || pagoCon <= 0.0 || total < 0.0) return false
        val threshold = maxOf(
            total * SUSPICIOUS_OVERPAYMENT_MULTIPLE,
            total + SUSPICIOUS_OVERPAYMENT_ABSOLUTE_DELTA
        )
        return pagoCon > threshold
    }

    /**
     * Validates a monetary amount against non-finite values, negativity (unless allowed),
     * and the provided [maxAbsValue]. Returns a Spanish error message or `null` if valid.
     */
    fun validateMonetaryValue(
        value: Double,
        fieldLabel: String,
        allowNegative: Boolean = false,
        maxAbsValue: Double = MAX_MONETARY_AMOUNT
    ): String? {
        if (!value.isFinite()) {
            return "$fieldLabel no es un número válido."
        }
        if (!allowNegative && value < 0.0) {
            return "$fieldLabel no puede ser negativo."
        }
        if (abs(value) > maxAbsValue) {
            return "$fieldLabel excede el límite máximo permitido ($${maxAbsValue.toString().formatPrice()})."
        }
        return null
    }
}
