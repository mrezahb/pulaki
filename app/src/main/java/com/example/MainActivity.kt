package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.TarazViewModel
import com.example.ui.components.TransactionEditorSheet
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BudgetsRecurringScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.TarazTheme

enum class TarazTab(
  val labelFa: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  TRANSACTIONS("تراکنش‌ها", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "tab_transactions"),
  ACCOUNTS("حساب‌ها", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "tab_accounts"),
  ANALYTICS("گزارش‌ها", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "tab_analytics"),
  BUDGETS("بودجه", Icons.Rounded.PieChart, Icons.Outlined.PieChart, "tab_budgets"),
  SETTINGS("تنظیمات", Icons.Rounded.Settings, Icons.Outlined.Settings, "tab_settings"),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      TarazApp()
    }
  }
}

@Composable
fun TarazApp(viewModel: TarazViewModel = viewModel()) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  var currentTab by rememberSaveable { mutableStateOf(TarazTab.TRANSACTIONS) }

  var showTxEditor by remember { mutableStateOf(false) }
  var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
  var editorInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
  var editorInitialFromId by remember { mutableStateOf<String?>(null) }
  var editorInitialToId by remember { mutableStateOf<String?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(state.statusMessage) {
    val msg = state.statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }

  BackHandler(enabled = currentTab != TarazTab.TRANSACTIONS) {
    currentTab = TarazTab.TRANSACTIONS
  }

  TarazTheme(themePreference = state.settings.themePreference) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 600.dp

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          if (!useRail) {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
              TarazTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationBarItem(
                  selected = selected,
                  onClick = { currentTab = tab },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.labelFa,
                    )
                  },
                  label = {
                    Text(
                      text = tab.labelFa,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  },
                  modifier = Modifier.testTag(tab.testTag),
                )
              }
            }
          }
        },
        floatingActionButton = {
          if (currentTab != TarazTab.SETTINGS) {
            FloatingActionButton(
              onClick = {
                editingTx = null
                editorInitialType = TransactionType.EXPENSE
                editorInitialFromId = null
                editorInitialToId = null
                showTxEditor = true
              },
              shape = RoundedCornerShape(18.dp),
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.testTag("add_transaction_fab"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "ثبت تراکنش جدید",
              )
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
          if (useRail) {
            NavigationRail(
              modifier = Modifier.fillMaxHeight(),
              containerColor = MaterialTheme.colorScheme.surface,
            ) {
              TarazTab.entries.forEach { tab ->
                val selected = currentTab == tab
                NavigationRailItem(
                  selected = selected,
                  onClick = { currentTab = tab },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.labelFa,
                    )
                  },
                  label = { Text(tab.labelFa) },
                  modifier = Modifier.testTag(tab.testTag),
                )
              }
            }
          }

          Box(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            contentAlignment = Alignment.TopCenter,
          ) {
            Box(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
              when (currentTab) {
                TarazTab.TRANSACTIONS ->
                  TransactionsScreen(
                    state = state,
                    onShiftMonth = viewModel::shiftMonth,
                    onJumpToday = viewModel::jumpToCurrentMonth,
                    onToggleDayFilter = viewModel::toggleDayFilter,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onFilterTypeChange = viewModel::updateTxFilterType,
                    onApplyAllDue = viewModel::applyAllDueRecurring,
                    onEditTransaction = { tx ->
                      editingTx = tx
                      showTxEditor = true
                    },
                  )

                TarazTab.ACCOUNTS ->
                  AccountsScreen(
                    state = state,
                    onSaveAccount = viewModel::saveAccount,
                    onDeleteAccount = viewModel::deleteAccount,
                    onQuickTransfer = { fromId, toId ->
                      editingTx = null
                      editorInitialType = TransactionType.TRANSFER
                      editorInitialFromId = fromId
                      editorInitialToId = toId
                      showTxEditor = true
                    },
                  )

                TarazTab.ANALYTICS ->
                  AnalyticsScreen(
                    state = state,
                    onSelectPeriod = viewModel::updateAnalyticsPeriod,
                  )

                TarazTab.BUDGETS ->
                  BudgetsRecurringScreen(
                    state = state,
                    onSaveBudget = viewModel::saveBudget,
                    onDeleteBudget = viewModel::deleteBudget,
                    onSaveRecurring = viewModel::saveRecurringRule,
                    onDeleteRecurring = viewModel::deleteRecurringRule,
                    onApplyRecurringNow = viewModel::applyRecurringNow,
                  )

                TarazTab.SETTINGS ->
                  SettingsScreen(
                    state = state,
                    onSetTheme = viewModel::setThemePreference,
                    onSetCurrency = viewModel::setCurrencyUnit,
                    onSetPersianDigits = viewModel::setUsePersianDigits,
                    onBuildBackupJson = viewModel::buildBackupJson,
                    onRestoreJson = viewModel::restoreFromJson,
                    onBuildCsv = viewModel::buildCsvContent,
                    onResetSampleData = viewModel::resetSampleData,
                    onClearAllData = viewModel::clearAllData,
                    onPostMessage = viewModel::postMessage,
                  )
              }
            }
          }
        }
      }

      if (showTxEditor) {
        TransactionEditorSheet(
          existingTransaction = editingTx,
          initialType = editorInitialType,
          initialAccountId = editorInitialFromId,
          initialToAccountId = editorInitialToId,
          accounts = state.accounts,
          categories = state.categories,
          currencyUnit = state.settings.currencyUnit,
          persianDigits = state.settings.usePersianDigits,
          onDismiss = { showTxEditor = false },
          onSave = { existingId, type, amountToman, accountId, toAccountId, categoryId, tsMillis, note, tags ->
            viewModel.saveTransaction(
              existingId = existingId,
              type = type,
              amountToman = amountToman,
              accountId = accountId,
              toAccountId = toAccountId,
              categoryId = categoryId,
              timestampMillis = tsMillis,
              note = note,
              tags = tags,
            )
            showTxEditor = false
          },
          onDelete = { id ->
            viewModel.deleteTransaction(id)
            showTxEditor = false
          },
        )
      }
    }
  }
}
