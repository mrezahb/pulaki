package com.example.data

import com.example.core.JalaliCalendar
import com.example.data.model.AccountEntity
import com.example.data.model.AccountIconKey
import com.example.data.model.AccountType
import com.example.data.model.BudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryIconKey
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType

data class FinanceDataBundle(
  val accounts: List<AccountEntity>,
  val categories: List<CategoryEntity>,
  val transactions: List<TransactionEntity>,
  val budgets: List<BudgetEntity>,
  val recurringRules: List<RecurringRuleEntity>,
)

object SampleDataSeeder {

  fun defaultCategories(): List<CategoryEntity> =
    listOf(
      // Expenses
      CategoryEntity("cat_food", "خوراک و رستوران", TransactionType.EXPENSE, CategoryIconKey.RESTAURANT, 0xFFF97316, 1),
      CategoryEntity("cat_transport", "حمل‌ونقل", TransactionType.EXPENSE, CategoryIconKey.CAR, 0xFF38BDF8, 2),
      CategoryEntity("cat_shopping", "خرید و پوشاک", TransactionType.EXPENSE, CategoryIconKey.SHOPPING, 0xFFEC4899, 3),
      CategoryEntity("cat_bills", "قبوض و اینترنت", TransactionType.EXPENSE, CategoryIconKey.RECEIPT, 0xFF8B5CF6, 4),
      CategoryEntity("cat_home", "مسکن و اجاره", TransactionType.EXPENSE, CategoryIconKey.HOME, 0xFFEF4444, 5),
      CategoryEntity("cat_cafe", "کافه و تفریح", TransactionType.EXPENSE, CategoryIconKey.COFFEE, 0xFFF59E0B, 6),
      CategoryEntity("cat_health", "سلامت و درمان", TransactionType.EXPENSE, CategoryIconKey.HEART, 0xFF14B8A6, 7),
      CategoryEntity("cat_other_exp", "سایر هزینه‌ها", TransactionType.EXPENSE, CategoryIconKey.OTHER, 0xFF64748B, 8),
      // Income
      CategoryEntity("cat_salary", "حقوق و دستمزد", TransactionType.INCOME, CategoryIconKey.SALARY, 0xFF10B981, 10),
      CategoryEntity("cat_freelance", "پروژه و فریلنس", TransactionType.INCOME, CategoryIconKey.FREELANCE, 0xFF06B6D4, 11),
      CategoryEntity("cat_profit", "سود و بازگشت وجه", TransactionType.INCOME, CategoryIconKey.PROFIT, 0xFF22C55E, 12),
      CategoryEntity("cat_gift_in", "هدیه و متفرقه", TransactionType.INCOME, CategoryIconKey.GIFT, 0xFFA855F7, 13),
    )

  fun defaultMinimalAccount(): List<AccountEntity> =
    listOf(
      AccountEntity(
        id = "acc_cash_default",
        name = "کیف پول نقد",
        type = AccountType.CASH,
        initialBalance = 0L,
        colorHex = 0xFF10B981,
        iconKey = AccountIconKey.CASH,
        sortOrder = 0,
      ),
    )

  fun createSampleBundle(): FinanceDataBundle {
    val accounts =
      listOf(
        AccountEntity(
          id = "acc_mellat",
          name = "کارت بانک ملت",
          type = AccountType.BANK_CARD,
          initialBalance = 18_500_000L,
          cardLastFour = "4821",
          colorHex = 0xFFE11D48,
          iconKey = AccountIconKey.CREDIT_CARD,
          sortOrder = 1,
        ),
        AccountEntity(
          id = "acc_blu",
          name = "بلوبانک (روزمره)",
          type = AccountType.BANK_CARD,
          initialBalance = 9_200_000L,
          cardLastFour = "9104",
          colorHex = 0xFF0EA5E9,
          iconKey = AccountIconKey.BANK,
          sortOrder = 2,
        ),
        AccountEntity(
          id = "acc_cash",
          name = "پول نقد",
          type = AccountType.CASH,
          initialBalance = 1_450_000L,
          colorHex = 0xFF10B981,
          iconKey = AccountIconKey.CASH,
          sortOrder = 3,
        ),
        AccountEntity(
          id = "acc_wallet",
          name = "کیف پول دیجی‌پی",
          type = AccountType.DIGITAL_WALLET,
          initialBalance = 2_800_000L,
          cardLastFour = "3319",
          colorHex = 0xFF8B5CF6,
          iconKey = AccountIconKey.WALLET,
          sortOrder = 4,
        ),
        AccountEntity(
          id = "acc_loan_home",
          name = "وام قرض‌الحسنه رسالت",
          type = AccountType.LOAN_BORROWED,
          initialBalance = -28_000_000L,
          targetAmount = 40_000_000L,
          colorHex = 0xFFF59E0B,
          iconKey = AccountIconKey.LOAN,
          sortOrder = 5,
        ),
        AccountEntity(
          id = "acc_lent_ali",
          name = "طلب از علی رضایی",
          type = AccountType.LOAN_LENT,
          initialBalance = 4_500_000L,
          targetAmount = 4_500_000L,
          colorHex = 0xFF14B8A6,
          iconKey = AccountIconKey.HANDSHAKE,
          sortOrder = 6,
        ),
      )

    val today = JalaliCalendar.today()
    fun dayMillis(monthOffset: Int, dayInMonth: Int, hour: Int = 13): Long {
      val shifted = JalaliCalendar.addMonths(today.year, today.month, monthOffset)
      val maxD = JalaliCalendar.daysInMonth(shifted.first, shifted.second)
      val clampedDay = dayInMonth.coerceIn(1, maxD)
      return JalaliCalendar.toEpochMillis(
        com.example.core.JalaliDate(shifted.first, shifted.second, clampedDay),
        hour = hour,
        minute = 30,
      )
    }

    fun recentMillis(daysAgo: Int, hour: Int = 14): Long {
      val d = JalaliCalendar.addDays(today, -daysAgo)
      return JalaliCalendar.toEpochMillis(d, hour = hour, minute = 15)
    }

    val txs =
      listOf(
        // Current month recent transactions
        TransactionEntity("tx_1", TransactionType.EXPENSE, 485_000L, "acc_blu", null, "cat_food", recentMillis(0, 13), "خرید سوپرمارکت محله", "ضروری"),
        TransactionEntity("tx_2", TransactionType.EXPENSE, 145_000L, "acc_blu", null, "cat_transport", recentMillis(0, 9), "اسنپ تا محل کار", "کار"),
        TransactionEntity("tx_3", TransactionType.EXPENSE, 320_000L, "acc_cash", null, "cat_cafe", recentMillis(1, 19), "قهوه و کیک با دوستان", "تفریح"),
        TransactionEntity("tx_4", TransactionType.TRANSFER, 5_000_000L, "acc_mellat", "acc_blu", null, recentMillis(2, 11), "شارژ کارت روزمره بلوبانک", "انتقال"),
        TransactionEntity("tx_5", TransactionType.EXPENSE, 1_850_000L, "acc_wallet", null, "cat_shopping", recentMillis(3, 16), "خرید هدفون و لوازم جانبی", "دیجیتال"),
        TransactionEntity("tx_6", TransactionType.INCOME, 6_500_000L, "acc_mellat", null, "cat_freelance", recentMillis(4, 15), "تسویه پروژه طراحی رابط کاربری", "کار,پروژه"),
        TransactionEntity("tx_7", TransactionType.EXPENSE, 640_000L, "acc_blu", null, "cat_health", recentMillis(5, 18), "خرید دارو و ویتامین", "سلامت"),
        TransactionEntity("tx_8", TransactionType.EXPENSE, 410_000L, "acc_blu", null, "cat_bills", recentMillis(6, 10), "بسته اینترنت و قبض موبایل", "ضروری"),
        TransactionEntity("tx_9", TransactionType.TRANSFER, 2_500_000L, "acc_mellat", "acc_loan_home", null, dayMillis(0, 3, 10), "پرداخت قسط ماهانه وام رسالت", "اقساط"),
        TransactionEntity("tx_10", TransactionType.EXPENSE, 9_500_000L, "acc_mellat", null, "cat_home", dayMillis(0, 2, 11), "اجاره ماهانه منزل", "ضروری,مسکن"),
        TransactionEntity("tx_11", TransactionType.INCOME, 29_500_000L, "acc_mellat", null, "cat_salary", dayMillis(0, 1, 9), "واریز حقوق ماه جاری", "حقوق"),
        TransactionEntity("tx_12", TransactionType.EXPENSE, 1_120_000L, "acc_blu", null, "cat_food", dayMillis(0, 4, 20), "شام خانوادگی رستوران", "خانواده"),
        TransactionEntity("tx_13", TransactionType.EXPENSE, 980_000L, "acc_blu", null, "cat_food", dayMillis(0, 7, 17), "خرید میوه و پروتئین", "ضروری"),
        TransactionEntity("tx_14", TransactionType.EXPENSE, 490_000L, "acc_blu", null, "cat_transport", dayMillis(0, 8, 12), "شارژ کارت سوخت و اسنپ", "تردد"),

        // Last month (-1)
        TransactionEntity("tx_m1_1", TransactionType.INCOME, 28_000_000L, "acc_mellat", null, "cat_salary", dayMillis(-1, 1, 9), "حقوق ماه گذشته", "حقوق"),
        TransactionEntity("tx_m1_2", TransactionType.INCOME, 4_200_000L, "acc_mellat", null, "cat_freelance", dayMillis(-1, 14, 16), "پروژه مشاوره فنی", "پروژه"),
        TransactionEntity("tx_m1_3", TransactionType.EXPENSE, 9_500_000L, "acc_mellat", null, "cat_home", dayMillis(-1, 2, 11), "اجاره منزل", "مسکن"),
        TransactionEntity("tx_m1_4", TransactionType.EXPENSE, 4_100_000L, "acc_blu", null, "cat_food", dayMillis(-1, 12, 18), "خریدهای سوپرمارکت ماه قبل", "ضروری"),
        TransactionEntity("tx_m1_5", TransactionType.EXPENSE, 2_750_000L, "acc_blu", null, "cat_shopping", dayMillis(-1, 18, 17), "خرید لباس پاییزی", "پوشاک"),
        TransactionEntity("tx_m1_6", TransactionType.EXPENSE, 1_150_000L, "acc_blu", null, "cat_transport", dayMillis(-1, 20, 14), "تردد و حمل‌ونقل", "تردد"),
        TransactionEntity("tx_m1_7", TransactionType.TRANSFER, 2_500_000L, "acc_mellat", "acc_loan_home", null, dayMillis(-1, 3, 10), "قسط وام رسالت", "اقساط"),

        // Two months ago (-2)
        TransactionEntity("tx_m2_1", TransactionType.INCOME, 27_500_000L, "acc_mellat", null, "cat_salary", dayMillis(-2, 1, 9), "حقوق دو ماه پیش", "حقوق"),
        TransactionEntity("tx_m2_2", TransactionType.INCOME, 1_800_000L, "acc_blu", null, "cat_profit", dayMillis(-2, 22, 11), "سود سپرده بانکی", "سود"),
        TransactionEntity("tx_m2_3", TransactionType.EXPENSE, 9_500_000L, "acc_mellat", null, "cat_home", dayMillis(-2, 2, 11), "اجاره منزل", "مسکن"),
        TransactionEntity("tx_m2_4", TransactionType.EXPENSE, 3_800_000L, "acc_blu", null, "cat_food", dayMillis(-2, 15, 19), "خوراک و مایحتاج", "ضروری"),
        TransactionEntity("tx_m2_5", TransactionType.EXPENSE, 1_950_000L, "acc_wallet", null, "cat_cafe", dayMillis(-2, 25, 20), "سفر کوتاه آخر هفته", "تفریح"),
      )

    val budgets =
      listOf(
        BudgetEntity("bud_food", "cat_food", 3_200_000L), // ~2.58M spent -> ~80% amber warning!
        BudgetEntity("bud_transport", "cat_transport", 1_000_000L),
        BudgetEntity("bud_shopping", "cat_shopping", 1_500_000L), // 1.85M spent -> >100% alert!
        BudgetEntity("bud_home", "cat_home", 10_000_000L),
        BudgetEntity("bud_cafe", "cat_cafe", 800_000L),
      )

    val dueToday = JalaliCalendar.toEpochMillis(today, hour = 9, minute = 0)
    val nextWeek = JalaliCalendar.toEpochMillis(JalaliCalendar.addDays(today, 5), hour = 9, minute = 0)
    val nextMonth = JalaliCalendar.toEpochMillis(JalaliCalendar.addMonths(today, 1), hour = 9, minute = 0)

    val recurring =
      listOf(
        RecurringRuleEntity(
          id = "rec_internet",
          title = "اشتراک اینترنت فیبر نوری",
          type = TransactionType.EXPENSE,
          amount = 480_000L,
          accountId = "acc_blu",
          categoryId = "cat_bills",
          frequency = RecurringFrequency.MONTHLY,
          nextDueMillis = dueToday,
          autoApply = false,
          isActive = true,
          note = "تمدید ماهانه اینترنت منزل",
        ),
        RecurringRuleEntity(
          id = "rec_loan",
          title = "قسط ماهانه وام رسالت",
          type = TransactionType.TRANSFER,
          amount = 2_500_000L,
          accountId = "acc_mellat",
          toAccountId = "acc_loan_home",
          frequency = RecurringFrequency.MONTHLY,
          nextDueMillis = nextWeek,
          autoApply = true,
          isActive = true,
          note = "انتقال خودکار قسط وام",
        ),
        RecurringRuleEntity(
          id = "rec_rent",
          title = "اجاره ماهانه منزل",
          type = TransactionType.EXPENSE,
          amount = 9_500_000L,
          accountId = "acc_mellat",
          categoryId = "cat_home",
          frequency = RecurringFrequency.MONTHLY,
          nextDueMillis = nextMonth,
          autoApply = false,
          isActive = true,
          note = "پرداخت اجاره اول هر ماه",
        ),
        RecurringRuleEntity(
          id = "rec_salary",
          title = "دریافت حقوق ماهانه",
          type = TransactionType.INCOME,
          amount = 29_500_000L,
          accountId = "acc_mellat",
          categoryId = "cat_salary",
          frequency = RecurringFrequency.MONTHLY,
          nextDueMillis = nextMonth,
          autoApply = false,
          isActive = true,
          note = "حقوق ثابت ماهانه",
        ),
      )

    return FinanceDataBundle(
      accounts = accounts,
      categories = defaultCategories(),
      transactions = txs,
      budgets = budgets,
      recurringRules = recurring,
    )
  }
}
