package com.example.core

import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CurrencyUnit
import com.example.data.model.TransactionType

data class ParsedSmsDraft(
  val rawText: String,
  val detectedType: TransactionType,
  val amountToman: Long?,
  val originalAmountRaw: Long?,
  val detectedUnit: CurrencyUnit,
  val matchedAccount: AccountEntity?,
  val matchedToAccount: AccountEntity?,
  val matchedCategory: CategoryEntity?,
  val cardSuffixFound: String?,
  val bankNameFound: String?,
  val remainingBalanceToman: Long?,
  val suggestedNote: String,
  val confidenceLabel: String,
)

object PersianSmsParser {

  private val bankKeywords =
    listOf(
      "ملت" to listOf("ملت", "mellat", "بهپرداخت"),
      "ملی" to listOf("ملی", "melli", "بام"),
      "سامان" to listOf("سامان", "saman"),
      "بلوبانک" to listOf("بلو", "بلوبانک", "blu"),
      "پاسارگاد" to listOf("پاسارگاد", "pasargad"),
      "صادرات" to listOf("صادرات", "saderat"),
      "تجارت" to listOf("تجارت", "tejarat"),
      "سپه" to listOf("سپه", "sepah"),
      "کشاورزی" to listOf("کشاورزی", "keshavarzi"),
      "شهر" to listOf("بانک شهر", "شهرنت"),
      "مسکن" to listOf("مسکن", "maskan"),
      "رسالت" to listOf("رسالت"),
      "رفاه" to listOf("رفاه"),
      "آینده" to listOf("آینده"),
      "پارسیان" to listOf("پارسیان"),
      "مهر" to listOf("مهر ایران", "قرض الحسنه مهر"),
      "دیجی‌پی" to listOf("دیجی پی", "دیجی‌پی", "digipay"),
    )

  private val expenseKeywords =
    listOf(
      "برداشت",
      "خرید",
      "کسر",
      "پرداخت",
      "قبض",
      "انتقال از",
      "خروج",
      "شارژ",
      "کارت به کارت",
      "پایا از",
      "بدهکار",
    )

  private val incomeKeywords =
    listOf(
      "واریز",
      "افزایش",
      "دریافت",
      "حقوق",
      "سود",
      "عودت",
      "برگشت",
      "بستانکار",
      "یارانه",
    )

  private val transferKeywords = listOf("انتقال وجه", "انتقال به", "کارت به کارت", "جابه جایی", "جابجایی")

  private val categoryHints: List<Pair<String, List<String>>> =
    listOf(
      "حمل‌ونقل" to listOf("اسنپ", "تپسی", "بنزین", "سوخت", "مترو", "تاکسی", "اتوبوس", "عوارض"),
      "خوراک و رستوران" to
        listOf("سوپرمارکت", "رستوران", "کافه", "نانوایی", "غذا", "اسنپ فود", "هایپر", "پروتئین"),
      "خرید و پوشاک" to listOf("دیجی کالا", "دیجی‌کالا", "فروشگاه", "پوشاک", "فروش", "خرید اینترنتی"),
      "قبوض و اینترنت" to
        listOf("قبض", "برق", "آب", "گاز", "تلفن", "همراه اول", "ایرانسل", "رایتل", "اینترنت", "شارژ"),
      "سلامت و درمان" to listOf("داروخانه", "پزشک", "درمانگاه", "بیمارستان", "دندان", "آزمایشگاه"),
      "مسکن و اجاره" to listOf("اجاره", "شارژ ساختمان", "مسکن", "تعمیر"),
      "حقوق و دستمزد" to listOf("حقوق", "دستمزد", "مزایا", "پاداش"),
      "پروژه و فریلنس" to listOf("پروژه", "تسویه", "کارمزد", "فریلنس"),
      "سود و بازگشت وجه" to listOf("سود", "عودت", "برگشت", "کش بک", "کش‌بک"),
    )

  fun parse(
    rawSms: String,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    preferredDefaultUnit: CurrencyUnit = CurrencyUnit.RIAL,
  ): ParsedSmsDraft? {
    val trimmed = rawSms.trim()
    if (trimmed.isEmpty()) return null

    // Normalize Persian/Arabic digits and Arabic Yeh/Kaf for matching
    val normalized =
      trimmed
        .toEnglishDigits()
        .replace('ي', 'ی')
        .replace('ك', 'ک')
        .replace('\u200C', ' ')

    val lines = normalized.lines().map { it.trim() }.filter { it.isNotEmpty() }

    // 1. Detect currency unit mentioned in the SMS
    val hasRial =
      Regex("""(ریال|ريال|IRR)""", RegexOption.IGNORE_CASE).containsMatchIn(normalized)
    val hasToman =
      Regex("""(تومان|تومن|TMN)""", RegexOption.IGNORE_CASE).containsMatchIn(normalized)
    val detectedUnit =
      when {
        hasToman && !hasRial -> CurrencyUnit.TOMAN
        hasRial -> CurrencyUnit.RIAL
        else -> preferredDefaultUnit
      }

    // 2. Detect transaction type
    val hasExpenseWord = expenseKeywords.any { normalized.contains(it) }
    val hasIncomeWord = incomeKeywords.any { normalized.contains(it) }
    val hasMinusSign = Regex("""\d[\d,٬.]*\s*-|-\s*\d[\d,٬.]*""").containsMatchIn(normalized)
    val hasPlusSign = Regex("""\d[\d,٬.]*\s*\+|\+\s*\d[\d,٬.]*""").containsMatchIn(normalized)

    var detectedType =
      when {
        hasIncomeWord && !hasExpenseWord -> TransactionType.INCOME
        hasExpenseWord && !hasIncomeWord -> TransactionType.EXPENSE
        hasPlusSign && !hasMinusSign -> TransactionType.INCOME
        hasMinusSign && !hasPlusSign -> TransactionType.EXPENSE
        // Common Iranian bank SMS has "برداشت" first or "واریز" first
        normalized.indexOf("واریز").let { v ->
          val b = normalized.indexOf("برداشت")
          v >= 0 && (b < 0 || v < b)
        } -> TransactionType.INCOME
        else -> TransactionType.EXPENSE
      }

    // 3. Extract primary amount (avoiding account/card/balance lines)
    val amountRaw = extractAmount(lines, normalized)
    val amountToman =
      amountRaw?.let { raw ->
        if (detectedUnit == CurrencyUnit.RIAL) (raw / 10L).coerceAtLeast(1L) else raw
      }

    // 4. Extract remaining balance if present
    val remainingBalanceRaw = extractBalance(lines, normalized)
    val remainingBalanceToman =
      remainingBalanceRaw?.let { raw ->
        if (detectedUnit == CurrencyUnit.RIAL) raw / 10L else raw
      }

    // 5. Match bank name and last 4 digits of card/account
    val bankName = bankKeywords.firstOrNull { (_, keys) -> keys.any { normalized.contains(it, true) } }?.first
    val cardSuffixes = extractAccountSuffixes(normalized)

    var matchedAccount: AccountEntity? = null
    for (suffix in cardSuffixes) {
      val candidate = accounts.firstOrNull { it.cardLastFour.isNotBlank() && it.cardLastFour == suffix }
      if (candidate != null) {
        matchedAccount = candidate
        break
      }
    }
    if (matchedAccount == null && bankName != null) {
      matchedAccount =
        accounts.firstOrNull { it.name.contains(bankName, ignoreCase = true) }
    }

    // Check if transfer between two known accounts
    var matchedToAccount: AccountEntity? = null
    if (transferKeywords.any { normalized.contains(it) } && cardSuffixes.size >= 2) {
      val distinctAccounts =
        cardSuffixes.mapNotNull { suf ->
          accounts.firstOrNull { it.cardLastFour == suf }
        }.distinctBy { it.id }
      if (distinctAccounts.size >= 2) {
        detectedType = TransactionType.TRANSFER
        matchedAccount = distinctAccounts[0]
        matchedToAccount = distinctAccounts[1]
      }
    }

    // 6. Match category from keywords
    val matchedCategory =
      if (detectedType != TransactionType.TRANSFER) {
        val hintedName =
          categoryHints.firstOrNull { (_, words) ->
            words.any { normalized.contains(it, ignoreCase = true) }
          }?.first
        val typedCategories = categories.filter { it.type == detectedType }
        hintedName?.let { name ->
          typedCategories.firstOrNull { it.name.contains(name) || name.contains(it.name) }
        } ?: typedCategories.firstOrNull()
      } else {
        null
      }

    // 7. Build clean suggested note
    val actionWord =
      when (detectedType) {
        TransactionType.EXPENSE -> if (normalized.contains("خرید")) "خرید" else "برداشت"
        TransactionType.INCOME -> if (normalized.contains("حقوق")) "واریز حقوق" else "واریز"
        TransactionType.TRANSFER -> "انتقال وجه"
      }
    val suggestedNote =
      buildString {
        append(actionWord)
        if (bankName != null) append(" • بانک $bankName")
        val hintCat =
          categoryHints.firstOrNull { (_, words) -> words.any { normalized.contains(it, ignoreCase = true) } }
        if (hintCat != null) {
          val matchedWord = hintCat.second.firstOrNull { normalized.contains(it, ignoreCase = true) }
          if (matchedWord != null) append(" ($matchedWord)")
        }
      }

    val confidence =
      when {
        amountToman != null && matchedAccount != null -> "تشخیص دقیق مبلغ، نوع و حساب"
        amountToman != null -> "مبلغ و نوع تراکنش تشخیص داده شد"
        else -> "مبلغ یافت نشد — لطفاً دستی وارد کنید"
      }

    return ParsedSmsDraft(
      rawText = rawSms,
      detectedType = detectedType,
      amountToman = amountToman,
      originalAmountRaw = amountRaw,
      detectedUnit = detectedUnit,
      matchedAccount = matchedAccount,
      matchedToAccount = matchedToAccount,
      matchedCategory = matchedCategory,
      cardSuffixFound = cardSuffixes.firstOrNull(),
      bankNameFound = bankName,
      remainingBalanceToman = remainingBalanceToman,
      suggestedNote = suggestedNote,
      confidenceLabel = confidence,
    )
  }

  private fun extractAmount(lines: List<String>, fullText: String): Long? {
    // Pass 1: explicit amount labels
    val explicitPatterns =
      listOf(
        Regex("""(?:مبلغ|برداشت|واریز|خرید|پرداخت|انتقال|کسر)\s*[:\-]?\s*([+\-]?\s*[\d,٬.]+)\s*(?:ریال|ريال|تومان|تومن|[+\-])?"""),
        Regex("""([+\-]?\s*[\d,٬.]{3,})\s*(?:ریال|ريال|تومان|تومن)"""),
        Regex("""([\d,٬.]{4,})\s*[+\-](?:\s|$)"""),
      )

    // Filter out lines specifically stating balance ("مانده" / "موجودی") unless no other line exists
    val nonBalanceLines =
      lines.filterNot { line ->
        (line.startsWith("مانده") || line.startsWith("موجودی")) &&
          !line.contains("مبلغ") &&
          !line.contains("برداشت") &&
          !line.contains("واریز")
      }
    val searchTarget = if (nonBalanceLines.isNotEmpty()) nonBalanceLines.joinToString("\n") else fullText

    for (regex in explicitPatterns) {
      val match = regex.find(searchTarget)
      if (match != null) {
        val digits = match.groupValues[1].filter { it.isDigit() }
        val num = digits.toLongOrNull()
        if (num != null && num >= 100L) return num
      }
    }

    // Pass 2: fallback on individual non-balance/non-card/non-ref lines
    for (line in nonBalanceLines) {
      if (line.contains("حساب") || line.contains("کارت") || line.contains("پیگیری") || line.contains("رمز")) {
        continue
      }
      val numMatch = Regex("""([\d,٬]{4,})""").find(line)
      if (numMatch != null) {
        val num = numMatch.groupValues[1].filter { it.isDigit() }.toLongOrNull()
        // Ignore likely date/card numbers like 14050925 or 603799...
        if (num != null && num in 100L..999_999_999_999L && !line.contains("/") && !line.contains("*")) {
          return num
        }
      }
    }
    return null
  }

  private fun extractBalance(lines: List<String>, fullText: String): Long? {
    val balRegex = Regex("""(?:مانده|موجودی)\s*[:\-]?\s*([\d,٬.]+)""")
    for (line in lines) {
      val match = balRegex.find(line)
      if (match != null) {
        return match.groupValues[1].filter { it.isDigit() }.toLongOrNull()
      }
    }
    return balRegex.find(fullText)?.groupValues?.get(1)?.filter { it.isDigit() }?.toLongOrNull()
  }

  private fun extractAccountSuffixes(text: String): List<String> {
    val found = mutableListOf<String>()
    // Masked card e.g. 6037****1234 or *1234 or **1234 or حساب 1234561234
    val maskedRegex = Regex("""(?:\*{2,}|#)\s*(\d{4})""")
    maskedRegex.findAll(text).forEach { m -> found.add(m.groupValues[1]) }

    val cardTailRegex = Regex("""(?:کارت|حساب)\s*(?:شماره)?\s*[:\-]?\s*[\d*.\-]{2,}(\d{4})""")
    cardTailRegex.findAll(text).forEach { m -> found.add(m.groupValues[1]) }

    val prefixMaskedRegex = Regex("""(\d{4})\s*\*{2,}""")
    prefixMaskedRegex.findAll(text).forEach { m -> found.add(m.groupValues[1]) }

    return found.distinct()
  }
}
