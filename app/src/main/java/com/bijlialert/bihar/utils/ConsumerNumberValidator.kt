package com.bijlialert.bihar.utils

object ConsumerNumberValidator {
    /**
     * SBPDCL CA / Consumer Numbers are numeric strings (typically 8 to 16 digits).
     */
    fun isValid(input: String): Boolean {
        val trimmed = input.trim()
        return trimmed.length in 8..16 && trimmed.all { it.isDigit() }
    }

    fun mask(consumerNumber: String): String {
        val trimmed = consumerNumber.trim()
        if (trimmed.length <= 4) return trimmed
        return "X".repeat(trimmed.length - 4) + trimmed.takeLast(4)
    }
}
