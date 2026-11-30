package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

fun copyAmountToClipboard(context: Context, label: String, displayAmount: String) {
    val cleanAmount = displayAmount.replace(",", "").trim()
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, cleanAmount))
    Toast.makeText(context, "Copied: $cleanAmount", Toast.LENGTH_SHORT).show()
}

fun readClipboardText(context: Context): String? {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0)?.coerceToText(context)?.toString()
}

/**
 * Extracts a clean numeric string from clipboard text (handles currency symbols,
 * unit suffixes, thousands separators, and comma decimal separators).
 */
fun parseClipboardAmount(raw: String, allowNegative: Boolean = false, maxLength: Int = 12): String? {
    val sanitizedSpaces = raw
        .replace('\u00A0', ' ')
        .replace('\u202F', ' ')
        .replace("_", "")
        .trim()

    val regex = if (allowNegative) {
        Regex("-?\\d[\\d.,]*")
    } else {
        Regex("\\d[\\d.,]*")
    }
    val match = regex.find(sanitizedSpaces)?.value ?: return null

    val isNegative = allowNegative && match.startsWith("-")
    val unsigned = if (isNegative) match.removePrefix("-") else match

    val hasDot = unsigned.contains('.')
    val hasComma = unsigned.contains(',')

    var normalized = when {
        hasDot && hasComma -> {
            if (unsigned.lastIndexOf(',') > unsigned.lastIndexOf('.')) {
                // European format: 1.234,56 -> 1234.56
                unsigned.replace(".", "").replace(',', '.')
            } else {
                // US format: 1,234.56 -> 1234.56
                unsigned.replace(",", "")
            }
        }
        hasComma -> {
            val commaCount = unsigned.count { it == ',' }
            val digitsAfterComma = unsigned.substringAfterLast(',').length
            if (commaCount == 1 && digitsAfterComma in 1..2) {
                unsigned.replace(',', '.')
            } else {
                unsigned.replace(",", "")
            }
        }
        else -> unsigned
    }

    // Keep only the first decimal point if multiple dots existed
    val firstDot = normalized.indexOf('.')
    if (firstDot != -1) {
        val intPart = normalized.substring(0, firstDot)
        val fracPart = normalized.substring(firstDot + 1).replace(".", "")
        normalized = if (fracPart.isEmpty()) intPart else "$intPart.$fracPart"
    }

    // Normalize leading zeros in integer part
    normalized = if (normalized.contains('.')) {
        val parts = normalized.split('.', limit = 2)
        val intPart = parts[0].trimStart('0').ifEmpty { "0" }
        val fracPart = parts[1]
        if (fracPart.isEmpty()) intPart else "$intPart.$fracPart"
    } else {
        normalized.trimStart('0').ifEmpty { "0" }
    }

    val signed = if (isNegative && normalized != "0") "-$normalized" else normalized

    // Fit within maxLength by trimming fractional digits first if necessary
    val fitted = if (signed.length <= maxLength) {
        signed
    } else if (signed.contains('.')) {
        val dotIndex = signed.indexOf('.')
        if (dotIndex >= maxLength) {
            return null
        }
        signed.substring(0, maxLength).trimEnd('.')
    } else {
        return null
    }

    val numericValue = fitted.toDoubleOrNull() ?: return null
    if (!numericValue.isFinite()) return null
    if (!allowNegative && numericValue < 0.0) return null

    return fitted
}

@Composable
fun AmountContextMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    amountToCopy: String,
    clipboardLabel: String,
    allowNegative: Boolean = false,
    tagPrefix: String,
    onPasteAmount: (String) -> Unit
) {
    val context = LocalContext.current

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("${tagPrefix}_amount_menu")
    ) {
        DropdownMenuItem(
            text = { Text("Copy") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            },
            onClick = {
                onDismiss()
                copyAmountToClipboard(context, clipboardLabel, amountToCopy)
            },
            modifier = Modifier.testTag("${tagPrefix}_menu_copy")
        )
        DropdownMenuItem(
            text = { Text("Paste") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.ContentPaste,
                    contentDescription = "Paste amount",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            },
            onClick = {
                onDismiss()
                val raw = readClipboardText(context)
                if (raw.isNullOrBlank()) {
                    Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                    return@DropdownMenuItem
                }
                val parsed = parseClipboardAmount(raw, allowNegative = allowNegative)
                if (parsed == null) {
                    Toast.makeText(context, "No valid number found in clipboard", Toast.LENGTH_SHORT).show()
                } else {
                    onPasteAmount(parsed)
                    Toast.makeText(context, "Pasted: $parsed", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.testTag("${tagPrefix}_menu_paste")
        )
    }
}
