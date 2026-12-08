package com.example.util

sealed interface PackageValidationResult {
    data class Valid(val normalizedPackage: String) : PackageValidationResult
    data object Empty : PackageValidationResult
    data object InvalidFormat : PackageValidationResult
}

object PackageValidator {
    private val PACKAGE_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$")

    fun validate(rawInput: String): PackageValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return PackageValidationResult.Empty
        }
        return if (PACKAGE_REGEX.matches(trimmed)) {
            PackageValidationResult.Valid(trimmed)
        } else {
            PackageValidationResult.InvalidFormat
        }
    }

    fun formatShortLabel(packageName: String, maxChars: Int = 22): String {
        val trimmed = packageName.trim()
        if (trimmed.length <= maxChars) return trimmed
        val lastDot = trimmed.lastIndexOf('.')
        if (lastDot in 1 until trimmed.length - 1) {
            val tail = trimmed.substring(lastDot + 1)
            if (tail.length + 4 <= maxChars) {
                return "….$tail"
            }
        }
        return trimmed.take(maxChars - 1) + "…"
    }
}
