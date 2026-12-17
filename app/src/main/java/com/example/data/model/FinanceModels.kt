package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AccountType(val labelFa: String, val isLiability: Boolean) {
  BANK_CARD("کارت بانکی", false),
  CASH("پول نقد", false),
  DIGITAL_WALLET("کیف پول دیجیتال", false),
  LOAN_BORROWED("وام و بدهی", true),
  LOAN_LENT("طلب و قرض‌الحسنه", false),
}

enum class TransactionType(val labelFa: String) {
  EXPENSE("هزینه"),
  INCOME("درآمد"),
  TRANSFER("انتقال"),
}

enum class RecurringFrequency(val labelFa: String) {
  DAILY("روزانه"),
  WEEKLY("هفتگی"),
  MONTHLY("ماهانه"),
}

enum class ThemePreference(val labelFa: String) {
  DARK("تاریک"),
  LIGHT("روشن"),
  SYSTEM("سیستم"),
}

enum class CurrencyUnit(val labelFa: String) {
  TOMAN("تومان"),
  RIAL("ریال"),
}

enum class AccountIconKey {
  CREDIT_CARD,
  WALLET,
  CASH,
  BANK,
  SAVINGS,
  LOAN,
  HANDSHAKE,
}

enum class CategoryIconKey {
  RESTAURANT,
  CAR,
  SHOPPING,
  RECEIPT,
  HOME,
  HEART,
  COFFEE,
  PHONE,
  GIFT,
  SALARY,
  FREELANCE,
  PROFIT,
  REFUND,
  LOAN,
  ENTERTAINMENT,
  OTHER,
}

@Entity(tableName = "accounts")
data class AccountEntity(
  @PrimaryKey val id: String,
  val name: String,
  val type: AccountType,
  /** Initial balance in Toman. Negative represents owed debt for LOAN_BORROWED. */
  val initialBalance: Long,
  /** Optional target/original amount (e.g., total loan principal) for progress tracking. */
  val targetAmount: Long = 0L,
  val cardLastFour: String = "",
  val colorHex: Long,
  val iconKey: AccountIconKey = AccountIconKey.CREDIT_CARD,
  val sortOrder: Int = 0,
  val includeInNetWorth: Boolean = true,
)

@Entity(tableName = "categories")
data class CategoryEntity(
  @PrimaryKey val id: String,
  val name: String,
  val type: TransactionType, // EXPENSE or INCOME
  val iconKey: CategoryIconKey,
  val colorHex: Long,
  val sortOrder: Int = 0,
)

@Entity(tableName = "transactions")
data class TransactionEntity(
  @PrimaryKey val id: String,
  val type: TransactionType,
  val amount: Long, // Always positive, stored in Toman
  val accountId: String,
  val toAccountId: String? = null,
  val categoryId: String? = null,
  val timestampMillis: Long,
  val note: String = "",
  val tags: String = "", // Comma-separated tags
  val recurringRuleId: String? = null,
)

@Entity(tableName = "budgets")
data class BudgetEntity(
  @PrimaryKey val id: String,
  val categoryId: String,
  val monthlyLimit: Long, // Stored in Toman
)

@Entity(tableName = "recurring_rules")
data class RecurringRuleEntity(
  @PrimaryKey val id: String,
  val title: String,
  val type: TransactionType,
  val amount: Long, // Stored in Toman
  val accountId: String,
  val toAccountId: String? = null,
  val categoryId: String? = null,
  val frequency: RecurringFrequency,
  val nextDueMillis: Long,
  val autoApply: Boolean = false,
  val isActive: Boolean = true,
  val note: String = "",
)

data class AccountWithBalance(
  val account: AccountEntity,
  val currentBalance: Long,
  val monthlyInflow: Long,
  val monthlyOutflow: Long,
)

data class BudgetStatus(
  val budget: BudgetEntity,
  val category: CategoryEntity,
  val spent: Long,
) {
  val ratio: Float
    get() = if (budget.monthlyLimit <= 0L) 0f else (spent.toFloat() / budget.monthlyLimit.toFloat())

  val remaining: Long
    get() = budget.monthlyLimit - spent
}
