package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.TypeConverter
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
import kotlinx.coroutines.flow.Flow

class FinanceTypeConverters {
  @TypeConverter fun fromAccountType(v: AccountType): String = v.name
  @TypeConverter fun toAccountType(v: String): AccountType = AccountType.valueOf(v)

  @TypeConverter fun fromTransactionType(v: TransactionType): String = v.name
  @TypeConverter fun toTransactionType(v: String): TransactionType = TransactionType.valueOf(v)

  @TypeConverter fun fromRecurringFrequency(v: RecurringFrequency): String = v.name
  @TypeConverter fun toRecurringFrequency(v: String): RecurringFrequency = RecurringFrequency.valueOf(v)

  @TypeConverter fun fromAccountIconKey(v: AccountIconKey): String = v.name
  @TypeConverter fun toAccountIconKey(v: String): AccountIconKey = AccountIconKey.valueOf(v)

  @TypeConverter fun fromCategoryIconKey(v: CategoryIconKey): String = v.name
  @TypeConverter fun toCategoryIconKey(v: String): CategoryIconKey = CategoryIconKey.valueOf(v)
}

@Dao
interface FinanceDao {
  // Accounts
  @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, name ASC")
  fun observeAccounts(): Flow<List<AccountEntity>>

  @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, name ASC")
  suspend fun getAccountsOnce(): List<AccountEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAccount(account: AccountEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAccounts(accounts: List<AccountEntity>)

  @Query("DELETE FROM accounts WHERE id = :id")
  suspend fun deleteAccountById(id: String)

  // Categories
  @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
  fun observeCategories(): Flow<List<CategoryEntity>>

  @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
  suspend fun getCategoriesOnce(): List<CategoryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCategory(category: CategoryEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCategories(categories: List<CategoryEntity>)

  // Transactions
  @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC")
  fun observeTransactions(): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions ORDER BY timestampMillis DESC")
  suspend fun getTransactionsOnce(): List<TransactionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTransaction(tx: TransactionEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTransactions(txs: List<TransactionEntity>)

  @Query("DELETE FROM transactions WHERE id = :id")
  suspend fun deleteTransactionById(id: String)

  @Query("DELETE FROM transactions WHERE accountId = :accountId OR toAccountId = :accountId")
  suspend fun deleteTransactionsForAccount(accountId: String)

  // Budgets
  @Query("SELECT * FROM budgets")
  fun observeBudgets(): Flow<List<BudgetEntity>>

  @Query("SELECT * FROM budgets")
  suspend fun getBudgetsOnce(): List<BudgetEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertBudget(budget: BudgetEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBudgets(budgets: List<BudgetEntity>)

  @Query("DELETE FROM budgets WHERE id = :id")
  suspend fun deleteBudgetById(id: String)

  // Recurring rules
  @Query("SELECT * FROM recurring_rules ORDER BY nextDueMillis ASC")
  fun observeRecurringRules(): Flow<List<RecurringRuleEntity>>

  @Query("SELECT * FROM recurring_rules ORDER BY nextDueMillis ASC")
  suspend fun getRecurringRulesOnce(): List<RecurringRuleEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecurringRule(rule: RecurringRuleEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecurringRules(rules: List<RecurringRuleEntity>)

  @Query("DELETE FROM recurring_rules WHERE id = :id")
  suspend fun deleteRecurringRuleById(id: String)

  @Query("DELETE FROM transactions")
  suspend fun clearTransactions()

  @Query("DELETE FROM budgets")
  suspend fun clearBudgets()

  @Query("DELETE FROM recurring_rules")
  suspend fun clearRecurringRules()

  @Query("DELETE FROM accounts")
  suspend fun clearAccounts()

  @Query("DELETE FROM categories")
  suspend fun clearCategories()

  @Transaction
  suspend fun replaceAllData(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    recurringRules: List<RecurringRuleEntity>,
  ) {
    clearTransactions()
    clearBudgets()
    clearRecurringRules()
    clearAccounts()
    clearCategories()
    insertCategories(categories)
    insertAccounts(accounts)
    insertTransactions(transactions)
    insertBudgets(budgets)
    insertRecurringRules(recurringRules)
  }
}
