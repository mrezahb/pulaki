package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.JalaliCalendar
import com.example.core.PersianFormatters
import com.example.core.toPersianDigits
import com.example.data.model.AccountEntity
import com.example.data.model.BudgetStatus
import com.example.data.model.CategoryEntity
import com.example.data.model.CurrencyUnit
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionType
import com.example.ui.TarazUiState
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.toImageVector
import com.example.ui.theme.LocalTarazColors
import java.util.UUID

@Composable
fun BudgetsRecurringScreen(
  state: TarazUiState,
  onSaveBudget: (existingId: String?, categoryId: String, monthlyLimitToman: Long) -> Unit,
  onDeleteBudget: (String) -> Unit,
  onSaveRecurring: (RecurringRuleEntity) -> Unit,
  onDeleteRecurring: (String) -> Unit,
  onApplyRecurringNow: (RecurringRuleEntity) -> Unit,
) {
  val tarazColors = LocalTarazColors.current
  val unit = state.settings.currencyUnit
  val persianDigits = state.settings.usePersianDigits

  var subTab by remember { mutableIntStateOf(0) } // 0 = Budgets, 1 = Recurring
  var editingBudget by remember { mutableStateOf<BudgetStatus?>(null) }
  var showBudgetDialog by remember { mutableStateOf(false) }

  var editingRule by remember { mutableStateOf<RecurringRuleEntity?>(null) }
  var showRecurringSheet by remember { mutableStateOf(false) }

  val expenseCategories = remember(state.categories) {
    state.categories.filter { it.type == TransactionType.EXPENSE }
  }
  val accMap = remember(state.accounts) { state.accounts.associateBy { it.id } }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "بودجه و تراکنش‌های دوره‌ای",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
      }
    }

    item {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = subTab == 0,
          onClick = { subTab = 0 },
          shape = SegmentedButtonDefaults.itemShape(0, 2),
        ) { Text("بودجه‌بندی ماهانه") }
        SegmentedButton(
          selected = subTab == 1,
          onClick = { subTab = 1 },
          shape = SegmentedButtonDefaults.itemShape(1, 2),
        ) { Text("تراکنش‌های دوره‌ای") }
      }
    }

    if (subTab == 0) {
      // Overall Monthly Budget Card
      item {
        val totalBudget = state.budgetStatuses.sumOf { it.budget.monthlyLimit }
        val totalSpentInBudgets = state.budgetStatuses.sumOf { it.spent }
        val overallRatio = if (totalBudget > 0L) (totalSpentInBudgets.toFloat() / totalBudget.toFloat()) else 0f
        val barColor =
          when {
            overallRatio > 1f -> tarazColors.expense
            overallRatio >= 0.8f -> tarazColors.warning
            else -> tarazColors.income
          }

        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          modifier =
            Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(20.dp)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "جمع بودجه ${JalaliCalendar.monthName(state.selectedMonth)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Button(
                onClick = {
                  editingBudget = null
                  showBudgetDialog = true
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("add_budget_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("تعیین بودجه")
              }
            }

            LinearProgressIndicator(
              progress = { overallRatio.coerceIn(0f, 1f) },
              modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
              color = barColor,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(
                text = "خرج‌شده: ${PersianFormatters.formatMoney(totalSpentInBudgets, unit, persianDigits)}",
                style = MaterialTheme.typography.bodySmall,
                color = barColor,
              )
              Text(
                text = "سقف کل: ${PersianFormatters.formatMoney(totalBudget, unit, persianDigits)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      if (state.budgetStatuses.isEmpty()) {
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "هنوز بودجه‌ای برای دسته‌بندی‌ها تعیین نشده است.",
              modifier = Modifier.padding(24.dp),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        items(state.budgetStatuses, key = { it.budget.id }) { status ->
          BudgetProgressCard(
            status = status,
            unit = unit,
            persianDigits = persianDigits,
            onClick = {
              editingBudget = status
              showBudgetDialog = true
            },
            onDelete = { onDeleteBudget(status.budget.id) },
          )
        }
      }
    } else {
      // Recurring Transactions Header + List
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "قوانین تکرار خودکار و یادآور",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Button(
            onClick = {
              editingRule = null
              showRecurringSheet = true
            },
            modifier = Modifier.testTag("add_recurring_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("قانون جدید")
          }
        }
      }

      if (state.recurringRules.isEmpty()) {
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "تراکنش دوره‌ای ثبت نشده است. اجاره، اقساط یا اشتراک‌ها را اضافه کنید.",
              modifier = Modifier.padding(24.dp),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        items(state.recurringRules, key = { it.id }) { rule ->
          val nowMillis = System.currentTimeMillis()
          val isDue = rule.isActive && rule.nextDueMillis <= nowMillis
          val amountColor =
            when (rule.type) {
              TransactionType.EXPENSE -> tarazColors.expense
              TransactionType.INCOME -> tarazColors.income
              TransactionType.TRANSFER -> tarazColors.transfer
            }
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier =
              Modifier
                .fillMaxWidth()
                .border(
                  1.dp,
                  if (isDue) tarazColors.warning else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                  RoundedCornerShape(18.dp),
                )
                .clip(RoundedCornerShape(18.dp))
                .clickable {
                  editingRule = rule
                  showRecurringSheet = true
                },
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    modifier =
                      Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(amountColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.Rounded.Autorenew, contentDescription = null, tint = amountColor)
                  }
                  Column {
                    Text(rule.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    val dueStr = JalaliCalendar.toJalali(rule.nextDueMillis).formatLong(persianDigits)
                    Text(
                      text = "${rule.frequency.labelFa} • سررسید بعدی: $dueStr",
                      style = MaterialTheme.typography.bodySmall,
                      color = if (isDue) tarazColors.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                Text(
                  text = PersianFormatters.formatMoney(rule.amount, unit, persianDigits),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = amountColor,
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                val accLabel = accMap[rule.accountId]?.name ?: ""
                val modeBadge = if (rule.autoApply) "ثبت خودکار" else "تایید دستی"
                Text(
                  text = "$accLabel • $modeBadge",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  OutlinedButton(
                    onClick = { onApplyRecurringNow(rule) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                  ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ثبت الان", style = MaterialTheme.typography.labelMedium)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showBudgetDialog) {
    BudgetEditorDialog(
      existing = editingBudget,
      expenseCategories = expenseCategories,
      currencyUnit = unit,
      persianDigits = persianDigits,
      onDismiss = { showBudgetDialog = false },
      onSave = { existingId, catId, limit ->
        onSaveBudget(existingId, catId, limit)
        showBudgetDialog = false
      },
    )
  }

  if (showRecurringSheet) {
    RecurringEditorSheet(
      existing = editingRule,
      accounts = state.accounts,
      categories = state.categories,
      currencyUnit = unit,
      persianDigits = persianDigits,
      onDismiss = { showRecurringSheet = false },
      onSave = { rule ->
        onSaveRecurring(rule)
        showRecurringSheet = false
      },
      onDelete = { id ->
        onDeleteRecurring(id)
        showRecurringSheet = false
      },
    )
  }
}

@Composable
private fun BudgetProgressCard(
  status: BudgetStatus,
  unit: CurrencyUnit,
  persianDigits: Boolean,
  onClick: () -> Unit,
  onDelete: () -> Unit,
) {
  val tarazColors = LocalTarazColors.current
  val ratio = status.ratio
  val isOver = ratio > 1f
  val isWarning = ratio in 0.8f..1f
  val progressColor =
    when {
      isOver -> tarazColors.expense
      isWarning -> tarazColors.warning
      else -> tarazColors.income
    }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier =
      Modifier
        .fillMaxWidth()
        .border(
          1.dp,
          if (isOver) tarazColors.expense.copy(alpha = 0.7f)
          else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
          RoundedCornerShape(18.dp),
        )
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          val catColor = Color(status.category.colorHex)
          Box(
            modifier =
              Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(catColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = status.category.iconKey.toImageVector(),
              contentDescription = null,
              tint = catColor,
              modifier = Modifier.size(20.dp),
            )
          }
          Column {
            Text(status.category.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            val pct = (ratio * 100).toInt()
            val pctStr = if (persianDigits) "$pct٪".toPersianDigits() else "$pct%"
            Text(
              text =
                when {
                  isOver -> "سقف بودجه رد شد! ($pctStr)"
                  isWarning -> "نزدیک به سقف بودجه ($pctStr)"
                  else -> "مصرف‌شده: $pctStr"
                },
              style = MaterialTheme.typography.labelSmall,
              color = progressColor,
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (isOver || isWarning) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = "هشدار بودجه",
              tint = progressColor,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(onClick = onDelete) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "حذف بودجه",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      LinearProgressIndicator(
        progress = { ratio.coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
        color = progressColor,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
      )

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
          text = "خرج: ${PersianFormatters.formatMoney(status.spent, unit, persianDigits)}",
          style = MaterialTheme.typography.bodySmall,
        )
        Text(
          text =
            if (status.remaining >= 0)
              "مانده: ${PersianFormatters.formatMoney(status.remaining, unit, persianDigits)}"
            else
              "مازاد: ${PersianFormatters.formatMoney(-status.remaining, unit, persianDigits)}",
          style = MaterialTheme.typography.bodySmall,
          color = progressColor,
        )
      }
    }
  }
}

@Composable
private fun BudgetEditorDialog(
  existing: BudgetStatus?,
  expenseCategories: List<CategoryEntity>,
  currencyUnit: CurrencyUnit,
  persianDigits: Boolean,
  onDismiss: () -> Unit,
  onSave: (existingId: String?, categoryId: String, monthlyLimitToman: Long) -> Unit,
) {
  var selectedCatId by remember {
    mutableStateOf(existing?.category?.id ?: expenseCategories.firstOrNull()?.id ?: "")
  }
  var limitInput by remember {
    mutableStateOf(
      existing?.let { PersianFormatters.toInputString(it.budget.monthlyLimit, currencyUnit) } ?: "",
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "تعیین سقف بودجه ماهانه" else "ویرایش بودجه") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          expenseCategories.forEach { cat ->
            FilterChip(
              selected = cat.id == selectedCatId,
              onClick = { selectedCatId = cat.id },
              label = { Text(cat.name) },
            )
          }
        }
        OutlinedTextField(
          value = limitInput,
          onValueChange = { limitInput = it.filter { ch -> ch.isDigit() } },
          label = { Text("سقف ماهانه (${currencyUnit.labelFa})") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          supportingText = {
            val v = PersianFormatters.parseAmountInput(limitInput, currencyUnit) ?: 0L
            if (v > 0L) Text(PersianFormatters.formatMoney(v, currencyUnit, persianDigits))
          },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val v = PersianFormatters.parseAmountInput(limitInput, currencyUnit)
          if (v != null && v > 0L && selectedCatId.isNotBlank()) {
            onSave(existing?.budget?.id, selectedCatId, v)
          }
        },
      ) { Text("ذخیره") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("انصراف") }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecurringEditorSheet(
  existing: RecurringRuleEntity?,
  accounts: List<AccountEntity>,
  categories: List<CategoryEntity>,
  currencyUnit: CurrencyUnit,
  persianDigits: Boolean,
  onDismiss: () -> Unit,
  onSave: (RecurringRuleEntity) -> Unit,
  onDelete: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var title by remember { mutableStateOf(existing?.title ?: "") }
  var type by remember { mutableStateOf(existing?.type ?: TransactionType.EXPENSE) }
  var amountInput by remember {
    mutableStateOf(existing?.let { PersianFormatters.toInputString(it.amount, currencyUnit) } ?: "")
  }
  var accountId by remember { mutableStateOf(existing?.accountId ?: accounts.firstOrNull()?.id ?: "") }
  var toAccountId by remember {
    mutableStateOf(
      existing?.toAccountId ?: accounts.firstOrNull { it.id != accountId }?.id ?: accounts.firstOrNull()?.id ?: "",
    )
  }
  var categoryId by remember {
    mutableStateOf(existing?.categoryId ?: categories.firstOrNull { it.type == type }?.id)
  }
  var frequency by remember { mutableStateOf(existing?.frequency ?: RecurringFrequency.MONTHLY) }
  var nextDueDate by remember {
    mutableStateOf(
      existing?.let { JalaliCalendar.toJalali(it.nextDueMillis) } ?: JalaliCalendar.today(),
    )
  }
  var autoApply by remember { mutableStateOf(existing?.autoApply ?: false) }
  var showDatePicker by remember { mutableStateOf(false) }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .navigationBarsPadding()
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (existing == null) "افزودن تراکنش دوره‌ای" else "ویرایش تراکنش دوره‌ای",
          style = MaterialTheme.typography.titleLarge,
        )
        if (existing != null) {
          IconButton(onClick = { onDelete(existing.id) }) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
          }
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("عنوان (مثلاً اجاره خانه یا قسط وام)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TransactionType.entries.forEachIndexed { idx, t ->
          SegmentedButton(
            selected = type == t,
            onClick = { type = t },
            shape = SegmentedButtonDefaults.itemShape(idx, TransactionType.entries.size),
          ) { Text(t.labelFa) }
        }
      }

      OutlinedTextField(
        value = amountInput,
        onValueChange = { amountInput = it.filter { ch -> ch.isDigit() } },
        label = { Text("مبلغ (${currencyUnit.labelFa})") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Text("دوره تکرار", style = MaterialTheme.typography.labelLarge)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RecurringFrequency.entries.forEach { freq ->
          FilterChip(
            selected = frequency == freq,
            onClick = { frequency = freq },
            label = { Text(freq.labelFa) },
          )
        }
      }

      Text("حساب مبدا", style = MaterialTheme.typography.labelLarge)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        accounts.forEach { acc ->
          FilterChip(
            selected = accountId == acc.id,
            onClick = { accountId = acc.id },
            label = { Text(acc.name) },
          )
        }
      }

      if (type == TransactionType.TRANSFER) {
        Text("حساب مقصد", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          accounts.filter { it.id != accountId }.forEach { acc ->
            FilterChip(
              selected = toAccountId == acc.id,
              onClick = { toAccountId = acc.id },
              label = { Text(acc.name) },
            )
          }
        }
      } else {
        Text("دسته‌بندی", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          categories.filter { it.type == type }.forEach { cat ->
            FilterChip(
              selected = categoryId == cat.id,
              onClick = { categoryId = cat.id },
              label = { Text(cat.name) },
            )
          }
        }
      }

      OutlinedButton(
        onClick = { showDatePicker = true },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("سررسید بعدی: ${nextDueDate.formatLong(persianDigits)}")
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("ثبت خودکار در سررسید", style = MaterialTheme.typography.bodyMedium)
          Text(
            "در غیر این صورت در صفحه اصلی برای تایید نمایش داده می‌شود",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(checked = autoApply, onCheckedChange = { autoApply = it })
      }

      Button(
        onClick = {
          val amt = PersianFormatters.parseAmountInput(amountInput, currencyUnit) ?: return@Button
          if (title.isBlank() || amt <= 0L || accountId.isBlank()) return@Button
          onSave(
            RecurringRuleEntity(
              id = existing?.id ?: UUID.randomUUID().toString(),
              title = title.trim(),
              type = type,
              amount = amt,
              accountId = accountId,
              toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
              categoryId = if (type == TransactionType.TRANSFER) null else categoryId,
              frequency = frequency,
              nextDueMillis = JalaliCalendar.toEpochMillis(nextDueDate, hour = 9, minute = 0),
              autoApply = autoApply,
              isActive = true,
              note = title.trim(),
            ),
          )
        },
        modifier = Modifier.fillMaxWidth().height(50.dp),
      ) {
        Text("ذخیره قانون دوره‌ای")
      }
    }
  }

  if (showDatePicker) {
    JalaliDatePickerDialog(
      initialDate = nextDueDate,
      persianDigits = persianDigits,
      onDismiss = { showDatePicker = false },
      onDateSelected = {
        nextDueDate = it
        showDatePicker = false
      },
    )
  }
}
