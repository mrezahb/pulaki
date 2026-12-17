package com.example.core

import com.example.data.model.CurrencyUnit
import kotlin.math.abs

private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
private val ARABIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

fun String.toPersianDigits(): String {
  val sb = StringBuilder(length)
  for (ch in this) {
    if (ch in '0'..'9') {
      sb.append(PERSIAN_DIGITS[ch - '0'])
    } else if (ch in '٠'..'٩') {
      sb.append(PERSIAN_DIGITS[ch - '٠'])
    } else {
      sb.append(ch)
    }
  }
  return sb.toString()
}

fun String.toEnglishDigits(): String {
  val sb = StringBuilder(length)
  for (ch in this) {
    val pIdx = PERSIAN_DIGITS.indexOf(ch)
    if (pIdx >= 0) {
      sb.append(('0'.code + pIdx).toChar())
      continue
    }
    val aIdx = ARABIC_DIGITS.indexOf(ch)
    if (aIdx >= 0) {
      sb.append(('0'.code + aIdx).toChar())
      continue
    }
    sb.append(ch)
  }
  return sb.toString()
}

object PersianFormatters {

  fun formatGrouped(number: Long, persianDigits: Boolean = true): String {
    val sign = if (number < 0) "−" else ""
    val absStr = abs(number).toString()
    val sb = StringBuilder()
    var count = 0
    for (i in absStr.length - 1 downTo 0) {
      sb.append(absStr[i])
      count++
      if (count % 3 == 0 && i != 0) {
        sb.append('٬')
      }
    }
    val formatted = sign + sb.reverse().toString()
    return if (persianDigits) formatted.toPersianDigits() else formatted.replace('٬', ',')
  }

  /**
   * Amounts are stored internally in Toman. If the user selects Rial display, multiply by 10.
   */
  fun formatMoney(
    amountToman: Long,
    unit: CurrencyUnit = CurrencyUnit.TOMAN,
    persianDigits: Boolean = true,
    showUnit: Boolean = true,
    showPlusSign: Boolean = false,
  ): String {
    val displayAmount = if (unit == CurrencyUnit.RIAL) amountToman * 10L else amountToman
    val prefix =
      when {
        displayAmount > 0 && showPlusSign -> "+"
        else -> ""
      }
    val numberPart = formatGrouped(displayAmount, persianDigits)
    return if (showUnit) {
      "$prefix$numberPart ${unit.labelFa}"
    } else {
      "$prefix$numberPart"
    }
  }

  fun formatCompactMoney(
    amountToman: Long,
    unit: CurrencyUnit = CurrencyUnit.TOMAN,
    persianDigits: Boolean = true,
  ): String {
    val v = abs(if (unit == CurrencyUnit.RIAL) amountToman * 10L else amountToman)
    val sign = if (amountToman < 0) "−" else ""
    val raw =
      when {
        v >= 1_000_000_000L -> {
          val b = v / 1_000_000_000.0
          String.format(java.util.Locale.US, "%.1f م.د", b).replace(".0", "")
        }
        v >= 1_000_000L -> {
          val m = v / 1_000_000.0
          String.format(java.util.Locale.US, "%.1f م", m).replace(".0", "")
        }
        v >= 1_000L -> {
          val k = v / 1_000L
          "$k ه"
        }
        else -> v.toString()
      }
    val res = sign + raw
    return if (persianDigits) res.toPersianDigits() else res
  }

  fun parseAmountInput(rawInput: String, unit: CurrencyUnit): Long? {
    val cleaned = rawInput.toEnglishDigits().filter { it.isDigit() }
    if (cleaned.isEmpty()) return null
    val parsed = cleaned.toLongOrNull() ?: return null
    return if (unit == CurrencyUnit.RIAL) parsed / 10L else parsed
  }

  fun toInputString(amountToman: Long, unit: CurrencyUnit): String {
    if (amountToman <= 0L) return ""
    val display = if (unit == CurrencyUnit.RIAL) amountToman * 10L else amountToman
    return display.toString()
  }
}
