package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.math.BigInteger
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/**
 * Resolves the active number-formatting [Locale] from the phone's configuration and
 * system format locale (including Android Regional Preferences).
 */
@Composable
fun rememberDeviceFormatLocale(): Locale {
    val configuration = LocalConfiguration.current
    val configLocale = if (!configuration.locales.isEmpty) configuration.locales[0] else null
    val systemFormatLocale = Locale.getDefault(Locale.Category.FORMAT)
    val systemDisplayLocale = Locale.getDefault(Locale.Category.DISPLAY)
    return remember(configuration, configLocale, systemFormatLocale, systemDisplayLocale) {
        resolveFormatLocale(configLocale, systemFormatLocale, systemDisplayLocale)
    }
}

internal fun resolveFormatLocale(
    configLocale: Locale?,
    systemFormatLocale: Locale = Locale.getDefault(Locale.Category.FORMAT),
    systemDisplayLocale: Locale = Locale.getDefault(Locale.Category.DISPLAY)
): Locale {
    if (configLocale == null) return systemFormatLocale
    val sameBase = configLocale.language == systemFormatLocale.language &&
        configLocale.country == systemFormatLocale.country
    return when {
        sameBase -> {
            if (configLocale.extensionKeys.size > systemFormatLocale.extensionKeys.size) {
                configLocale
            } else {
                systemFormatLocale
            }
        }
        systemFormatLocale != systemDisplayLocale -> systemFormatLocale
        configLocale != Locale.US && systemFormatLocale == Locale.US -> configLocale
        systemFormatLocale != Locale.US && configLocale == Locale.US -> systemFormatLocale
        else -> configLocale
    }
}

/**
 * Formats a raw canonical keypad input string (e.g. "1234567", "1234.50", "1234.", "-5000.05")
 * with the phone locale's appropriate thousand (grouping) separator and decimal separator,
 * while preserving trailing decimal points and trailing fractional zeros during active typing.
 */
fun formatInputAmountForLocale(
    rawInput: String,
    locale: Locale = Locale.getDefault(Locale.Category.FORMAT)
): String {
    val cleaned = rawInput.trim()
    val symbols = DecimalFormatSymbols.getInstance(locale)
    val integerFormatter = NumberFormat.getIntegerInstance(locale).apply {
        isGroupingUsed = true
    }

    if (cleaned.isEmpty()) {
        return integerFormatter.format(0L)
    }

    val isNegative = cleaned.startsWith("-")
    val unsigned = if (isNegative) cleaned.removePrefix("-") else cleaned
    val parts = unsigned.split('.', limit = 2)

    val rawIntDigits = parts[0].filter { it.isDigit() }.ifEmpty { "0" }
    val intValue = rawIntDigits.toBigIntegerOrNull() ?: BigInteger.ZERO
    val formattedInt = integerFormatter.format(intValue)
    val signPrefix = if (isNegative) symbols.minusSign.toString() else ""

    return if (parts.size == 1) {
        "$signPrefix$formattedInt"
    } else {
        val rawFractionDigits = parts[1].filter { it.isDigit() }
        val localizedFraction = localizeAsciiDigits(rawFractionDigits, symbols.zeroDigit)
        "$signPrefix$formattedInt${symbols.decimalSeparator}$localizedFraction"
    }
}

/**
 * Formats a calculated numeric value with the phone locale's thousand and decimal separators.
 */
fun formatCalculatedAmountForLocale(
    value: Double,
    minDecimals: Int,
    maxDecimals: Int,
    locale: Locale = Locale.getDefault(Locale.Category.FORMAT)
): String {
    if (!value.isFinite()) {
        return formatInputAmountForLocale("0", locale)
    }
    val normalized = if (abs(value) < 1e-12) 0.0 else value
    return createLocaleNumberFormatter(
        minDecimals = minDecimals,
        maxDecimals = maxDecimals,
        locale = locale
    ).format(normalized)
}

/**
 * Creates a reusable [NumberFormat] configured for the given [locale] with grouping enabled.
 */
fun createLocaleNumberFormatter(
    minDecimals: Int,
    maxDecimals: Int,
    locale: Locale = Locale.getDefault(Locale.Category.FORMAT)
): NumberFormat {
    return NumberFormat.getNumberInstance(locale).apply {
        isGroupingUsed = true
        minimumFractionDigits = minDecimals
        maximumFractionDigits = maxDecimals
    }
}

/**
 * Strips locale grouping separators and normalizes localized decimal/minus symbols into a clean
 * numeric string suitable for copying to the clipboard across all locales.
 */
fun normalizeFormattedAmountForClipboard(
    displayAmount: String,
    locale: Locale = Locale.getDefault(Locale.Category.FORMAT)
): String {
    val symbols = DecimalFormatSymbols.getInstance(locale)
    val groupingSep = symbols.groupingSeparator
    val decimalSep = symbols.decimalSeparator
    val minusChar = symbols.minusSign
    val zeroDigit = symbols.zeroDigit

    val sb = StringBuilder(displayAmount.length)
    for (ch in displayAmount.trim()) {
        when {
            ch == decimalSep -> sb.append('.')
            ch == groupingSep -> Unit
            ch == ' ' || ch == '\u00A0' || ch == '\u202F' || ch == '\'' || ch == '\u2019' || ch == '_' -> Unit
            ch == minusChar || ch == '-' -> if (sb.isEmpty()) sb.append('-')
            ch in '0'..'9' -> sb.append(ch)
            zeroDigit != '0' && ch.code in zeroDigit.code..(zeroDigit.code + 9) -> {
                sb.append(('0'.code + (ch.code - zeroDigit.code)).toChar())
            }
            ch == ',' && decimalSep != ',' -> Unit
        }
    }
    return sb.toString().ifEmpty { displayAmount.trim() }
}

private fun localizeAsciiDigits(digits: String, zeroDigit: Char): String {
    if (zeroDigit == '0' || digits.isEmpty()) return digits
    val offset = zeroDigit.code - '0'.code
    return buildString(digits.length) {
        for (ch in digits) {
            if (ch in '0'..'9') {
                append((ch.code + offset).toChar())
            } else {
                append(ch)
            }
        }
    }
}
