package com.enfiles.data.security

import androidx.compose.ui.graphics.Color

enum class PasswordStrengthLevel(val label: String, val score: Int) {
    EMPTY("No password", 0),
    VERY_WEAK("Very weak", 1),
    WEAK("Weak", 2),
    FAIR("Fair", 3),
    STRONG("Strong", 4),
    EXCELLENT("Excellent", 5);

    val color: Color
        get() = when (this) {
            EMPTY -> Color(0xFF9E9E9E)
            VERY_WEAK -> Color(0xFFE53935)
            WEAK -> Color(0xFFFB8C00)
            FAIR -> Color(0xFFFFB300)
            STRONG -> Color(0xFF43A047)
            EXCELLENT -> Color(0xFF00897B)
        }
}

data class PasswordStrengthResult(
    val level: PasswordStrengthLevel,
    val progress: Float, // 0f .. 1f
    val suggestions: List<String>
)

data class VaultHealth(
    val totalCount: Int,
    val weakCount: Int,
    val reusedCount: Int,
    val strongCount: Int,
    val healthScorePercentage: Int
)

object PasswordStrength {

    fun evaluate(password: String): PasswordStrengthResult {
        if (password.isEmpty()) {
            return PasswordStrengthResult(
                level = PasswordStrengthLevel.EMPTY,
                progress = 0f,
                suggestions = listOf("Enter a password")
            )
        }

        var score = 0
        val suggestions = mutableListOf<String>()

        // Length checks
        when {
            password.length < 8 -> {
                suggestions.add("Make it at least 8 characters")
            }
            password.length in 8..11 -> {
                score += 1
                suggestions.add("Aim for 12+ characters for better security")
            }
            password.length in 12..15 -> {
                score += 2
            }
            else -> {
                score += 3
            }
        }

        // Character diversity
        val hasLower = password.any { it.isLowerCase() }
        val hasUpper = password.any { it.isUpperCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }

        var varieties = 0
        if (hasLower) varieties++ else suggestions.add("Add lowercase letters")
        if (hasUpper) varieties++ else suggestions.add("Add uppercase letters")
        if (hasDigit) varieties++ else suggestions.add("Add numbers")
        if (hasSymbol) varieties++ else suggestions.add("Add symbols (!@#$)")

        if (varieties >= 3) score += 1
        if (varieties == 4) score += 1

        val level = when {
            score <= 1 -> PasswordStrengthLevel.VERY_WEAK
            score == 2 -> PasswordStrengthLevel.WEAK
            score == 3 -> PasswordStrengthLevel.FAIR
            score == 4 -> PasswordStrengthLevel.STRONG
            else -> PasswordStrengthLevel.EXCELLENT
        }

        val progress = (level.score / 5f).coerceIn(0.1f, 1f)

        return PasswordStrengthResult(
            level = level,
            progress = progress,
            suggestions = suggestions
        )
    }

    fun analyzeVault(credentials: List<com.enfiles.data.model.Credential>): VaultHealth {
        if (credentials.isEmpty()) {
            return VaultHealth(0, 0, 0, 0, 100)
        }

        val validPasswords = credentials.map { it.password }.filter { it.isNotEmpty() }
        var weakCount = 0
        var strongCount = 0

        validPasswords.forEach { pwd ->
            val result = evaluate(pwd)
            if (result.level == PasswordStrengthLevel.VERY_WEAK || result.level == PasswordStrengthLevel.WEAK) {
                weakCount++
            } else if (result.level == PasswordStrengthLevel.STRONG || result.level == PasswordStrengthLevel.EXCELLENT) {
                strongCount++
            }
        }

        // Count reused passwords
        val passwordCounts = validPasswords.groupingBy { it }.eachCount()
        val reusedCount = passwordCounts.filter { it.value > 1 }.values.sum()

        val score = if (credentials.isNotEmpty()) {
            val deduction = (weakCount * 25 + reusedCount * 20).coerceAtMost(100)
            (100 - deduction).coerceIn(0, 100)
        } else 100

        return VaultHealth(
            totalCount = credentials.size,
            weakCount = weakCount,
            reusedCount = reusedCount,
            strongCount = strongCount,
            healthScorePercentage = score
        )
    }
}
