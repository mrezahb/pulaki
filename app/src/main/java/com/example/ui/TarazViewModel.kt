package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.data.FinanceRepository
import com.example.data.local.TarazDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.AccountWithBalance
import com.example.data.model.BudgetEntity
import com.example.data.model.BudgetStatus
import com.example.data.model.CategoryEntity
import com.example.data.model.CurrencyUnit
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.ThemePreference
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.preferences.SettingsRepository
import com.example.data.preferences.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class AnalyticsPeriod(val labelFa: String) {
  THIS_MONTH("این ماه"),
  LAST_MONTH("ماه قبل"),
  THREE_MONTHS("۳ ماه اخیر"),
  THIS_YEAR("امسال"),
  ALL("همه"),
}

enum class TransactionFilterType(val labelFa: String) {
  ALL("همه"),
  EXPENSE("هزینه‌ها"),
  INCOME("درآمدها"),
  TRANSFER("انتقال‌ها"),
}

data class DailySummary(
  val day: Int,
  val income: Long,
  val expense: Long,
  val transfer: Long,
)

data class CategoryBreakdownItem(
  val category: CategoryEntity,
  val amount: Long,
  val ratio: Float,
  val transactionCount: Int,
)

data class CashFlowPoint(
  val label: String,
  val income: Long,
  val expense: Long,
)

data class TarazUiState(
  val isReady: Boolean = false,
  val settings: UserSettings = UserSettings(),
  val selectedYear: Int = JalaliCalendar.today().year,
  val selectedMonth: Int = JalaliCalendar.today().month,
  val selectedDayFilter: JalaliDate? = null,
  val searchQuery: String = "",
  val txFilterType: TransactionFilterType = TransactionFilterType.ALL,
  val accountFilterId: String? = null,
  val analyticsPeriod: AnalyticsPeriod = AnalyticsPeriod.THIS_MONTH,
  val accounts: List<AccountEntity> = emptyList(),
  val accountsWithBalance: List<AccountWithBalance> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
  val allTransactions: List<TransactionEntity> = emptyList(),
  val monthTransactions: List<TransactionEntity> = emptyList(),
  val filteredMonthTransactions: List<TransactionEntity> = emptyList(),
  val dailyMap: Map<Int, DailySummary> = emptyMap(),
  val monthIncome: Long = 0L,
  val monthExpense: Long = 0L,
  val monthNetCashFlow: Long = 0L,
  val totalAssets: Long = 0L,
  val totalLiabilities: Long = 0L,
  val netWorth: Long = 0L,
  val budgetStatuses: List<BudgetStatus> = emptyList(),
  val recurringRules: List<RecurringRuleEntity> = emptyList(),
  val dueRecurringRules: List<RecurringRuleEntity> = emptyList(),
  val expenseBreakdown: List<CategoryBreakdownItem> = emptyList(),
  val incomeBreakdown: List<CategoryBreakdownItem> = emptyList(),
  val analyticsIncome: Long = 0L,
  val analyticsExpense: Long = 0L,
  val cashFlowSeries: List<CashFlowPoint> = emptyList(),
  val statusMessage: String? = null,
)

private data class FilterSelection(
  val selectedYear: Int,
  val selectedMonth: Int,
  val selectedDayFilter: JalaliDate?,
  val searchQuery: String,
  val txFilterType: TransactionFilterType,
  val accountFilterId: String?,
  val analyticsPeriod: AnalyticsPeriod,
)

class TarazViewModel(application: Application) : AndroidViewModel(application) {

  private val db = TarazDatabase.getInstance(application)
  private val repository = FinanceRepository(db.financeDao())
  private val settingsRepo = SettingsRepository(application)

  private val today = JalaliCalendar.today()
  private val filtersFlow =
    MutableStateFlow(
      FilterSelection(
        selectedYear = today.year,
        selectedMonth = today.month,
        selectedDayFilter = null,
        searchQuery = "",
        txFilterType = TransactionFilterType.ALL,
        accountFilterId = null,
        analyticsPeriod = AnalyticsPeriod.THIS_MONTH,
      ),
    )

  private val statusMessageFlow = MutableStateFlow<String?>(null)

  init {
    viewModelScope.launch {
      val settings = settingsRepo.settingsFlow.first()
      if (!settings.sampleInitialized) {
        repository.seedSampleData()
        settingsRepo.markSampleInitialized(true)
      } else {
        repository.ensureDefaultCategoriesIfEmpty()
      }
      val autoApplied = repository.processAutoRecurringRules()
      if (autoApplied > 0) {
        statusMessageFlow.value = "$autoApplied تراکنش دوره‌ای خودکار ثبت شد"
      }
    }
  }

  private val dataBundleFlow =
    combine(
      repository.accountsFlow,
      repository.categoriesFlow,
      repository.transactionsFlow,
      repository.budgetsFlow,
      repository.recurringRulesFlow,
    ) { accounts, categories, transactions, budgets, recurring ->
      DataTuple(accounts, categories, transactions, budgets, recurring)
    }

  val uiState: StateFlow<TarazUiState> =
    combine(
      dataBundleFlow,
      settingsRepo.settingsFlow,
      filtersFlow,
      statusMessageFlow,
    ) { data, settings, filter, message ->
      buildUiState(data, settings, filter, message)
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = TarazUiState(),
    )

  private fun buildUiState(
    data: DataTuple,
    settings: UserSettings,
    filter: FilterSelection,
    message: String?,
  ): TarazUiState {
    val monthRange = JalaliCalendar.monthRangeMillis(filter.selectedYear, filter.selectedMonth)
    val accountsWithBalance =
      FinanceRepository.computeAccountBalances(
        accounts = data.accounts,
        transactions = data.transactions,
        monthRange = monthRange,
      )

    val totalAssets =
      accountsWithBalance
        .filter { it.account.includeInNetWorth && it.currentBalance > 0 }
        .sumOf { it.currentBalance }
    val totalLiabilities =
      accountsWithBalance
        .filter { it.account.includeInNetWorth && it.currentBalance < 0 }
        .sumOf { -it.currentBalance }
    val netWorth = totalAssets - totalLiabilities

    val monthTxs = data.transactions.filter { it.timestampMillis in monthRange.first..monthRange.second }
    val monthIncome = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val monthExpense = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

    // Daily summaries for calendar view
    val dailyMap = mutableMapOf<Int, DailySummary>()
    for (tx in monthTxs) {
      val jDate = JalaliCalendar.toJalali(tx.timestampMillis)
      val cur = dailyMap[jDate.day] ?: DailySummary(jDate.day, 0L, 0L, 0L)
      dailyMap[jDate.day] =
        when (tx.type) {
          TransactionType.INCOME -> cur.copy(income = cur.income + tx.amount)
          TransactionType.EXPENSE -> cur.copy(expense = cur.expense + tx.amount)
          TransactionType.TRANSFER -> cur.copy(transfer = cur.transfer + tx.amount)
        }
    }

    val catMap = data.categories.associateBy { it.id }
    val accMap = data.accounts.associateBy { it.id }

    val filteredTxs =
      monthTxs.filter { tx ->
        val dayMatch =
          filter.selectedDayFilter == null ||
            JalaliCalendar.toJalali(tx.timestampMillis) == filter.selectedDayFilter
        val typeMatch =
          when (filter.txFilterType) {
            TransactionFilterType.ALL -> true
            TransactionFilterType.EXPENSE -> tx.type == TransactionType.EXPENSE
            TransactionFilterType.INCOME -> tx.type == TransactionType.INCOME
            TransactionFilterType.TRANSFER -> tx.type == TransactionType.TRANSFER
          }
        val accMatch =
          filter.accountFilterId == null ||
            tx.accountId == filter.accountFilterId ||
            tx.toAccountId == filter.accountFilterId
        val query = filter.searchQuery.trim()
        val queryMatch =
          query.isEmpty() ||
            tx.note.contains(query, ignoreCase = true) ||
            tx.tags.contains(query, ignoreCase = true) ||
            (tx.categoryId?.let { catMap[it]?.name?.contains(query, ignoreCase = true) } == true) ||
            (accMap[tx.accountId]?.name?.contains(query, ignoreCase = true) == true)

        dayMatch && typeMatch && accMatch && queryMatch
      }

    // Current month budget statuses (always evaluated on currently viewed month)
    val budgetStatuses =
      FinanceRepository.computeBudgetStatuses(
        budgets = data.budgets,
        categories = data.categories,
        transactions = data.transactions,
        monthRange = monthRange,
      )

    val nowMillis = System.currentTimeMillis()
    val dueRules = data.recurring.filter { it.isActive && it.nextDueMillis <= nowMillis }

    // Analytics computations
    val analyticsTxs = filterAnalyticsTransactions(data.transactions, filter.analyticsPeriod)
    val analyticsIncome = analyticsTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val analyticsExpense = analyticsTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val expenseBreakdown = computeBreakdown(analyticsTxs, data.categories, TransactionType.EXPENSE)
    val incomeBreakdown = computeBreakdown(analyticsTxs, data.categories, TransactionType.INCOME)
    val cashFlowSeries = computeCashFlowSeries(data.transactions, filter.analyticsPeriod, settings.usePersianDigits)

    return TarazUiState(
      isReady = true,
      settings = settings,
      selectedYear = filter.selectedYear,
      selectedMonth = filter.selectedMonth,
      selectedDayFilter = filter.selectedDayFilter,
      searchQuery = filter.searchQuery,
      txFilterType = filter.txFilterType,
      accountFilterId = filter.accountFilterId,
      analyticsPeriod = filter.analyticsPeriod,
      accounts = data.accounts,
      accountsWithBalance = accountsWithBalance,
      categories = data.categories,
      allTransactions = data.transactions,
      monthTransactions = monthTxs,
      filteredMonthTransactions = filteredTxs,
      dailyMap = dailyMap,
      monthIncome = monthIncome,
      monthExpense = monthExpense,
      monthNetCashFlow = monthIncome - monthExpense,
      totalAssets = totalAssets,
      totalLiabilities = totalLiabilities,
      netWorth = netWorth,
      budgetStatuses = budgetStatuses,
      recurringRules = data.recurring,
      dueRecurringRules = dueRules,
      expenseBreakdown = expenseBreakdown,
      incomeBreakdown = incomeBreakdown,
      analyticsIncome = analyticsIncome,
      analyticsExpense = analyticsExpense,
      cashFlowSeries = cashFlowSeries,
      statusMessage = message,
    )
  }

  private fun filterAnalyticsTransactions(
    transactions: List<TransactionEntity>,
    period: AnalyticsPeriod,
  ): List<TransactionEntity> {
    val cur = JalaliCalendar.today()
    return when (period) {
      AnalyticsPeriod.THIS_MONTH -> {
        val r = JalaliCalendar.monthRangeMillis(cur.year, cur.month)
        transactions.filter { it.timestampMillis in r.first..r.second }
      }
      AnalyticsPeriod.LAST_MONTH -> {
        val prev = JalaliCalendar.addMonths(cur.year, cur.month, -1)
        val r = JalaliCalendar.monthRangeMillis(prev.first, prev.second)
        transactions.filter { it.timestampMillis in r.first..r.second }
      }
      AnalyticsPeriod.THREE_MONTHS -> {
        val startMonth = JalaliCalendar.addMonths(cur.year, cur.month, -2)
        val startMillis = JalaliCalendar.monthRangeMillis(startMonth.first, startMonth.second).first
        val endMillis = JalaliCalendar.monthRangeMillis(cur.year, cur.month).second
        transactions.filter { it.timestampMillis in startMillis..endMillis }
      }
      AnalyticsPeriod.THIS_YEAR -> {
        val startMillis = JalaliCalendar.monthRangeMillis(cur.year, 1).first
        val endMillis = JalaliCalendar.monthRangeMillis(cur.year, 12).second
        transactions.filter { it.timestampMillis in startMillis..endMillis }
      }
      AnalyticsPeriod.ALL -> transactions
    }
  }

  private fun computeBreakdown(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    type: TransactionType,
  ): List<CategoryBreakdownItem> {
    val catMap = categories.associateBy { it.id }
    val matching = transactions.filter { it.type == type && it.categoryId != null }
    val total = matching.sumOf { it.amount }.coerceAtLeast(1L)
    return matching
      .groupBy { it.categoryId!! }
      .mapNotNull { (catId, list) ->
        val cat = catMap[catId] ?: return@mapNotNull null
        val sum = list.sumOf { it.amount }
        CategoryBreakdownItem(
          category = cat,
          amount = sum,
          ratio = sum.toFloat() / total.toFloat(),
          transactionCount = list.size,
        )
      }
      .sortedByDescending { it.amount }
  }

  private fun computeCashFlowSeries(
    transactions: List<TransactionEntity>,
    period: AnalyticsPeriod,
    persianDigits: Boolean,
  ): List<CashFlowPoint> {
    val cur = JalaliCalendar.today()
    val monthCount =
      when (period) {
        AnalyticsPeriod.THIS_MONTH, AnalyticsPeriod.LAST_MONTH, AnalyticsPeriod.THREE_MONTHS -> 4
        AnalyticsPeriod.THIS_YEAR, AnalyticsPeriod.ALL -> 6
      }
    return (monthCount - 1 downTo 0).map { offset ->
      val (y, m) = JalaliCalendar.addMonths(cur.year, cur.month, -offset)
      val r = JalaliCalendar.monthRangeMillis(y, m)
      val slice = transactions.filter { it.timestampMillis in r.first..r.second }
      CashFlowPoint(
        label = JalaliCalendar.monthName(m),
        income = slice.filter { it.type == TransactionType.INCOME }.sumOf { it.amount },
        expense = slice.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount },
      )
    }
  }

  // Navigation & Filter Controls
  fun shiftMonth(delta: Int) {
    val cur = filtersFlow.value
    val (ny, nm) = JalaliCalendar.addMonths(cur.selectedYear, cur.selectedMonth, delta)
    filtersFlow.value = cur.copy(selectedYear = ny, selectedMonth = nm, selectedDayFilter = null)
  }

  fun jumpToCurrentMonth() {
    val t = JalaliCalendar.today()
    filtersFlow.value =
      filtersFlow.value.copy(selectedYear = t.year, selectedMonth = t.month, selectedDayFilter = null)
  }

  fun toggleDayFilter(day: JalaliDate?) {
    val cur = filtersFlow.value
    val next = if (cur.selectedDayFilter == day) null else day
    filtersFlow.value = cur.copy(selectedDayFilter = next)
  }

  fun updateSearchQuery(query: String) {
    filtersFlow.value = filtersFlow.value.copy(searchQuery = query)
  }

  fun updateTxFilterType(type: TransactionFilterType) {
    filtersFlow.value = filtersFlow.value.copy(txFilterType = type)
  }

  fun updateAccountFilter(accountId: String?) {
    filtersFlow.value = filtersFlow.value.copy(accountFilterId = accountId)
  }

  fun updateAnalyticsPeriod(period: AnalyticsPeriod) {
    filtersFlow.value = filtersFlow.value.copy(analyticsPeriod = period)
  }

  fun clearStatusMessage() {
    statusMessageFlow.value = null
  }

  // CRUD Actions
  fun saveTransaction(
    existingId: String?,
    type: TransactionType,
    amountToman: Long,
    accountId: String,
    toAccountId: String?,
    categoryId: String?,
    timestampMillis: Long,
    note: String,
    tags: String,
  ) {
    viewModelScope.launch {
      val tx =
        TransactionEntity(
          id = existingId ?: UUID.randomUUID().toString(),
          type = type,
          amount = amountToman,
          accountId = accountId,
          toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
          categoryId = if (type == TransactionType.TRANSFER) null else categoryId,
          timestampMillis = timestampMillis,
          note = note.trim(),
          tags = tags.trim(),
        )
      repository.upsertTransaction(tx)
      val jDate = JalaliCalendar.toJalali(timestampMillis)
      filtersFlow.value = filtersFlow.value.copy(selectedYear = jDate.year, selectedMonth = jDate.month)
      statusMessageFlow.value = if (existingId == null) "تراکنش با موفقیت ثبت شد" else "تراکنش ویرایش شد"
    }
  }

  fun deleteTransaction(id: String) {
    viewModelScope.launch {
      repository.deleteTransaction(id)
      statusMessageFlow.value = "تراکنش حذف شد"
    }
  }

  fun saveAccount(account: AccountEntity) {
    viewModelScope.launch {
      repository.upsertAccount(account)
      statusMessageFlow.value = "حساب «${account.name}» ذخیره شد"
    }
  }

  fun deleteAccount(accountId: String) {
    viewModelScope.launch {
      repository.deleteAccount(accountId)
      if (filtersFlow.value.accountFilterId == accountId) {
        filtersFlow.value = filtersFlow.value.copy(accountFilterId = null)
      }
      statusMessageFlow.value = "حساب و تراکنش‌های مرتبط حذف شدند"
    }
  }

  fun saveBudget(existingId: String?, categoryId: String, monthlyLimitToman: Long) {
    viewModelScope.launch {
      val existingForCat =
        uiState.value.budgetStatuses.firstOrNull { it.budget.categoryId == categoryId }?.budget?.id
      val budget =
        BudgetEntity(
          id = existingId ?: existingForCat ?: UUID.randomUUID().toString(),
          categoryId = categoryId,
          monthlyLimit = monthlyLimitToman,
        )
      repository.upsertBudget(budget)
      statusMessageFlow.value = "سقف بودجه ذخیره شد"
    }
  }

  fun deleteBudget(id: String) {
    viewModelScope.launch {
      repository.deleteBudget(id)
      statusMessageFlow.value = "بودجه حذف شد"
    }
  }

  fun saveRecurringRule(rule: RecurringRuleEntity) {
    viewModelScope.launch {
      repository.upsertRecurringRule(rule)
      statusMessageFlow.value = "تراکنش دوره‌ای ذخیره شد"
    }
  }

  fun deleteRecurringRule(id: String) {
    viewModelScope.launch {
      repository.deleteRecurringRule(id)
      statusMessageFlow.value = "قانون دوره‌ای حذف شد"
    }
  }

  fun applyRecurringNow(rule: RecurringRuleEntity) {
    viewModelScope.launch {
      repository.applyRecurringRule(rule)
      statusMessageFlow.value = "«${rule.title}» ثبت شد و سررسید بعدی به‌روزرسانی گردید"
    }
  }

  fun applyAllDueRecurring() {
    viewModelScope.launch {
      val due = uiState.value.dueRecurringRules
      due.forEach { repository.applyRecurringRule(it) }
      if (due.isNotEmpty()) {
        statusMessageFlow.value = "${due.size} تراکنش سررسید شده ثبت شد"
      }
    }
  }

  // Settings & Data Management
  fun setThemePreference(theme: ThemePreference) {
    viewModelScope.launch { settingsRepo.setTheme(theme) }
  }

  fun setCurrencyUnit(unit: CurrencyUnit) {
    viewModelScope.launch { settingsRepo.setCurrencyUnit(unit) }
  }

  fun setUsePersianDigits(enabled: Boolean) {
    viewModelScope.launch { settingsRepo.setUsePersianDigits(enabled) }
  }

  fun resetSampleData() {
    viewModelScope.launch {
      repository.seedSampleData()
      settingsRepo.markSampleInitialized(true)
      jumpToCurrentMonth()
      statusMessageFlow.value = "داده‌های نمونه فارسی بازیابی شدند"
    }
  }

  fun clearAllData() {
    viewModelScope.launch {
      repository.clearAllKeepDefaultStructure()
      settingsRepo.markSampleInitialized(true)
      jumpToCurrentMonth()
      statusMessageFlow.value = "تمام تراکنش‌ها و حساب‌های نمونه پاک‌سازی شدند"
    }
  }

  suspend fun buildBackupJson(): String = repository.exportBackupJson()

  suspend fun buildCsvContent(): String = repository.exportTransactionsCsv()

  fun restoreFromJson(json: String) {
    viewModelScope.launch {
      repository.restoreBackupJson(json).fold(
        onSuccess = { count ->
          settingsRepo.markSampleInitialized(true)
          statusMessageFlow.value = "پشتیبان با موفقیت بازیابی شد ($count تراکنش)"
        },
        onFailure = {
          statusMessageFlow.value = "خطا در خواندن فایل پشتیبان JSON"
        },
      )
    }
  }

  fun postMessage(msg: String) {
    statusMessageFlow.value = msg
  }

  private data class DataTuple(
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val recurring: List<RecurringRuleEntity>,
  )
}
