package com.example.data

import com.example.core.JalaliCalendar
import com.example.data.local.FinanceDao
import com.example.data.model.AccountEntity
import com.example.data.model.AccountWithBalance
import com.example.data.model.BudgetEntity
import com.example.data.model.BudgetStatus
import com.example.data.model.CategoryEntity
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class FinanceRepository(private val dao: FinanceDao) {

  val accountsFlow: Flow<List<AccountEntity>> = dao.observeAccounts()
  val categoriesFlow: Flow<List<CategoryEntity>> = dao.observeCategories()
  val transactionsFlow: Flow<List<TransactionEntity>> = dao.observeTransactions()
  val budgetsFlow: Flow<List<BudgetEntity>> = dao.observeBudgets()
  val recurringRulesFlow: Flow<List<RecurringRuleEntity>> = dao.observeRecurringRules()

  suspend fun ensureDefaultCategoriesIfEmpty() {
    if (dao.getCategoriesOnce().isEmpty()) {
      dao.insertCategories(SampleDataSeeder.defaultCategories())
    }
  }

  suspend fun seedSampleData() {
    val bundle = SampleDataSeeder.createSampleBundle()
    dao.replaceAllData(
      accounts = bundle.accounts,
      categories = bundle.categories,
      transactions = bundle.transactions,
      budgets = bundle.budgets,
      recurringRules = bundle.recurringRules,
    )
  }

  suspend fun clearAllKeepDefaultStructure() {
    dao.replaceAllData(
      accounts = SampleDataSeeder.defaultMinimalAccount(),
      categories = SampleDataSeeder.defaultCategories(),
      transactions = emptyList(),
      budgets = emptyList(),
      recurringRules = emptyList(),
    )
  }

  suspend fun upsertAccount(account: AccountEntity) = dao.upsertAccount(account)

  suspend fun deleteAccount(accountId: String) {
    dao.deleteTransactionsForAccount(accountId)
    dao.deleteAccountById(accountId)
  }

  suspend fun upsertCategory(category: CategoryEntity) = dao.upsertCategory(category)

  suspend fun upsertTransaction(tx: TransactionEntity) = dao.upsertTransaction(tx)

  suspend fun deleteTransaction(id: String) = dao.deleteTransactionById(id)

  suspend fun upsertBudget(budget: BudgetEntity) = dao.upsertBudget(budget)

  suspend fun deleteBudget(id: String) = dao.deleteBudgetById(id)

  suspend fun upsertRecurringRule(rule: RecurringRuleEntity) = dao.upsertRecurringRule(rule)

  suspend fun deleteRecurringRule(id: String) = dao.deleteRecurringRuleById(id)

  suspend fun applyRecurringRule(rule: RecurringRuleEntity, atMillis: Long = System.currentTimeMillis()) {
    val tx =
      TransactionEntity(
        id = UUID.randomUUID().toString(),
        type = rule.type,
        amount = rule.amount,
        accountId = rule.accountId,
        toAccountId = rule.toAccountId,
        categoryId = rule.categoryId,
        timestampMillis = atMillis,
        note = rule.note.ifBlank { rule.title },
        tags = "دوره‌ای",
        recurringRuleId = rule.id,
      )
    dao.upsertTransaction(tx)

    val nextDue = computeNextDueMillis(rule.nextDueMillis, rule.frequency)
    dao.upsertRecurringRule(rule.copy(nextDueMillis = nextDue))
  }

  suspend fun processAutoRecurringRules(nowMillis: Long = System.currentTimeMillis()): Int {
    val rules = dao.getRecurringRulesOnce()
    var count = 0
    for (rule in rules) {
      if (!rule.isActive || !rule.autoApply) continue
      var currentRule = rule
      var safety = 0
      while (currentRule.nextDueMillis <= nowMillis && safety < 12) {
        val tx =
          TransactionEntity(
            id = UUID.randomUUID().toString(),
            type = currentRule.type,
            amount = currentRule.amount,
            accountId = currentRule.accountId,
            toAccountId = currentRule.toAccountId,
            categoryId = currentRule.categoryId,
            timestampMillis = currentRule.nextDueMillis,
            note = currentRule.note.ifBlank { currentRule.title },
            tags = "دوره‌ای,خودکار",
            recurringRuleId = currentRule.id,
          )
        dao.upsertTransaction(tx)
        val nextDue = computeNextDueMillis(currentRule.nextDueMillis, currentRule.frequency)
        currentRule = currentRule.copy(nextDueMillis = nextDue)
        dao.upsertRecurringRule(currentRule)
        count++
        safety++
      }
    }
    return count
  }

  suspend fun exportBackupJson(): String {
    return BackupExportManager.toBackupJson(
      accounts = dao.getAccountsOnce(),
      categories = dao.getCategoriesOnce(),
      transactions = dao.getTransactionsOnce(),
      budgets = dao.getBudgetsOnce(),
      recurringRules = dao.getRecurringRulesOnce(),
    )
  }

  suspend fun restoreBackupJson(json: String): Result<Int> {
    return runCatching {
      val bundle = BackupExportManager.fromBackupJson(json)
      dao.replaceAllData(
        accounts = bundle.accounts,
        categories = bundle.categories,
        transactions = bundle.transactions,
        budgets = bundle.budgets,
        recurringRules = bundle.recurringRules,
      )
      bundle.transactions.size
    }
  }

  suspend fun exportTransactionsCsv(): String {
    return BackupExportManager.toTransactionsCsv(
      transactions = dao.getTransactionsOnce(),
      accounts = dao.getAccountsOnce(),
      categories = dao.getCategoriesOnce(),
    )
  }

  companion object {
    fun computeNextDueMillis(currentDueMillis: Long, frequency: RecurringFrequency): Long {
      val jDate = JalaliCalendar.toJalali(currentDueMillis)
      val nextJDate =
        when (frequency) {
          RecurringFrequency.DAILY -> JalaliCalendar.addDays(jDate, 1)
          RecurringFrequency.WEEKLY -> JalaliCalendar.addDays(jDate, 7)
          RecurringFrequency.MONTHLY -> JalaliCalendar.addMonths(jDate, 1)
        }
      return JalaliCalendar.toEpochMillis(nextJDate, hour = 10, minute = 0)
    }

    /**
     * Pure double-entry account balance computation:
     * - INCOME adds to accountId
     * - EXPENSE subtracts from accountId
     * - TRANSFER subtracts from accountId and adds to toAccountId (zero impact on global income/expense)
     */
    fun computeAccountBalances(
      accounts: List<AccountEntity>,
      transactions: List<TransactionEntity>,
      monthRange: Pair<Long, Long>,
    ): List<AccountWithBalance> {
      return accounts.map { acc ->
        var balance = acc.initialBalance
        var monthlyIn = 0L
        var monthlyOut = 0L
        for (tx in transactions) {
          val inMonth = tx.timestampMillis in monthRange.first..monthRange.second
          when (tx.type) {
            TransactionType.INCOME -> {
              if (tx.accountId == acc.id) {
                balance += tx.amount
                if (inMonth) monthlyIn += tx.amount
              }
            }
            TransactionType.EXPENSE -> {
              if (tx.accountId == acc.id) {
                balance -= tx.amount
                if (inMonth) monthlyOut += tx.amount
              }
            }
            TransactionType.TRANSFER -> {
              if (tx.accountId == acc.id) {
                balance -= tx.amount
                if (inMonth) monthlyOut += tx.amount
              }
              if (tx.toAccountId == acc.id) {
                balance += tx.amount
                if (inMonth) monthlyIn += tx.amount
              }
            }
          }
        }
        AccountWithBalance(
          account = acc,
          currentBalance = balance,
          monthlyInflow = monthlyIn,
          monthlyOutflow = monthlyOut,
        )
      }
    }

    fun computeBudgetStatuses(
      budgets: List<BudgetEntity>,
      categories: List<CategoryEntity>,
      transactions: List<TransactionEntity>,
      monthRange: Pair<Long, Long>,
    ): List<BudgetStatus> {
      val catMap = categories.associateBy { it.id }
      val spentByCategory = mutableMapOf<String, Long>()
      for (tx in transactions) {
        if (tx.type == TransactionType.EXPENSE &&
          tx.timestampMillis in monthRange.first..monthRange.second &&
          tx.categoryId != null
        ) {
          spentByCategory[tx.categoryId] = (spentByCategory[tx.categoryId] ?: 0L) + tx.amount
        }
      }
      return budgets.mapNotNull { b ->
        val cat = catMap[b.categoryId] ?: return@mapNotNull null
        BudgetStatus(
          budget = b,
          category = cat,
          spent = spentByCategory[b.categoryId] ?: 0L,
        )
      }.sortedByDescending { it.ratio }
    }
  }
}
