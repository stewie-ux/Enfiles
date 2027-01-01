package com.enfiles.data.security

import java.security.SecureRandom

/** Options for one generated password. */
data class GeneratorOptions(
    val length: Int = 12,
    val uppercase: Boolean = true,
    val lowercase: Boolean = true,
    val digits: Boolean = true,
    val symbols: Boolean = true,
    val includeAmbiguous: Boolean = false
)

/** Builds random passwords with a cryptographically secure random source. */
object PasswordGenerator {

    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 16

    private const val UPPER_CLEAR = "ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val UPPER_ALL = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val LOWER_CLEAR = "abcdefghijkmnopqrstuvwxyz"
    private const val LOWER_ALL = "abcdefghijklmnopqrstuvwxyz"
    private const val DIGITS_CLEAR = "23456789"
    private const val DIGITS_ALL = "0123456789"
    private const val SYMBOLS = "!@#$%^&*()-_=+?"

    private val random = SecureRandom()

    fun generate(options: GeneratorOptions): String {
        val upper = if (options.includeAmbiguous) UPPER_ALL else UPPER_CLEAR
        val lower = if (options.includeAmbiguous) LOWER_ALL else LOWER_CLEAR
        val digits = if (options.includeAmbiguous) DIGITS_ALL else DIGITS_CLEAR

        val pools = buildList {
            if (options.uppercase) add(upper)
            if (options.lowercase) add(lower)
            if (options.digits) add(digits)
            if (options.symbols) add(SYMBOLS)
        }
        // If everything is switched off, fall back to lowercase letters.
        val activePools = pools.ifEmpty { listOf(lower) }

        val length = options.length.coerceIn(MIN_LENGTH, MAX_LENGTH)
        val allChars = activePools.joinToString("")

        // One guaranteed character from each selected group, the rest from all groups.
        val chars = MutableList(length) { allChars[random.nextInt(allChars.length)] }
        activePools.forEachIndexed { index, pool ->
            if (index < length) {
                chars[index] = pool[random.nextInt(pool.length)]
            }
        }

        // Shuffle so the guaranteed characters aren't always at the start.
        for (i in chars.indices.reversed()) {
            val j = random.nextInt(i + 1)
            val temp = chars[i]
            chars[i] = chars[j]
            chars[j] = temp
        }
        return chars.joinToString("")
    }
}
