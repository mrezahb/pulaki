package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.core.PersianFormatters
import com.example.core.toPersianDigits
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CurrencyUnit
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.DailySummary
import com.example.ui.TarazUiState
import com.example.ui.TransactionFilterType
import com.example.ui.components.toImageVector
import com.example.ui.theme.LocalTarazColors

@Composable
fun TransactionsScreen(
  state: TarazUiState,
  onShiftMonth: (Int) -> Unit,
  onJumpToday: () -> Unit,
  onToggleDayFilter: (JalaliDate?) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onFilterTypeChange: (TransactionFilterType) -> Unit,
  onApplyAllDue: () -> Unit,
  onEditTransaction: (TransactionEntity) -> Unit,
) {
  val tarazColors = LocalTarazColors.current
  val unit = state.settings.currencyUnit
  val persianDigits = state.settings.usePersianDigits

  var isCalendarMode by remember { mutableStateOf(false) }
  var showSearchBar by remember { mutableStateOf(false) }

  val accMap = remember(state.accounts) { state.accounts.associateBy { it.id } }
  val catMap = remember(state.categories) { state.categories.associateBy { it.id } }

  val groupedTransactions =
    remember(state.filteredMonthTransactions) {
      state.filteredMonthTransactions
        .sortedByDescending { it.timestampMillis }
        .groupBy { JalaliCalendar.toJalali(it.timestampMillis) }
        .toList()
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Top Month Switcher & View Mode Controls
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { onShiftMonth(-1) },
            modifier = Modifier.testTag("prev_month_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "ماه قبل",
            )
          }
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier =
              Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable { onJumpToday() },
          ) {
            val yearText =
              if (persianDigits) state.selectedYear.toString().toPersianDigits()
              else state.selectedYear.toString()
            Text(
              text = "${JalaliCalendar.monthName(state.selectedMonth)} $yearText",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
          }
          IconButton(
            onClick = { onShiftMonth(1) },
            modifier = Modifier.testTag("next_month_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
              contentDescription = "ماه بعد",
            )
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { showSearchBar = !showSearchBar },
            modifier = Modifier.testTag("toggle_search_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = "جستجو",
              tint =
                if (showSearchBar || state.searchQuery.isNotBlank()) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = { isCalendarMode = !isCalendarMode },
            modifier = Modifier.testTag("toggle_calendar_button"),
          ) {
            Icon(
              imageVector = if (isCalendarMode) Icons.Rounded.ViewList else Icons.Rounded.CalendarMonth,
              contentDescription = if (isCalendarMode) "نمای لیست" else "نمای تقویم",
              tint = if (isCalendarMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    // Monthly Summary Strip (Income / Expense / Net Cash Flow)
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier =
          Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 12.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          SummaryMetricColumn(
            label = "درآمد ماه",
            amount = state.monthIncome,
            color = tarazColors.income,
            unit = unit,
            persianDigits = persianDigits,
            modifier = Modifier.weight(1f),
          )
          Box(
            modifier =
              Modifier
                .width(1.dp)
                .height(36.dp)
                .align(Alignment.CenterVertically)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
          )
          SummaryMetricColumn(
            label = "هزینه ماه",
            amount = state.monthExpense,
            color = tarazColors.expense,
            unit = unit,
            persianDigits = persianDigits,
            modifier = Modifier.weight(1f),
          )
          Box(
            modifier =
              Modifier
                .width(1.dp)
                .height(36.dp)
                .align(Alignment.CenterVertically)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
          )
          SummaryMetricColumn(
            label = "تراز خالص",
            amount = state.monthNetCashFlow,
            color = if (state.monthNetCashFlow >= 0) tarazColors.income else tarazColors.expense,
            unit = unit,
            persianDigits = persianDigits,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // Due Recurring Alert Banner
    if (state.dueRecurringRules.isNotEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = tarazColors.warningContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = tarazColors.warning,
              )
              val countStr =
                if (persianDigits) state.dueRecurringRules.size.toString().toPersianDigits()
                else state.dueRecurringRules.size.toString()
              Text(
                text = "$countStr تراکنش دوره‌ای در انتظار ثبت",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
              )
            }
            Button(
              onClick = onApplyAllDue,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("apply_due_recurring_button"),
            ) {
              Text("ثبت همه", style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }

    // Search & Filters
    item {
      AnimatedVisibility(visible = showSearchBar) {
        OutlinedTextField(
          value = state.searchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = { Text("جستجو در توضیحات، دسته‌بندی، برچسب یا حساب...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          trailingIcon = {
            if (state.searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(Icons.Rounded.Close, contentDescription = "پاک کردن جستجو")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
      }

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TransactionFilterType.entries.forEach { ft ->
          FilterChip(
            selected = state.txFilterType == ft,
            onClick = { onFilterTypeChange(ft) },
            label = { Text(ft.labelFa) },
          )
        }
        state.selectedDayFilter?.let { day ->
          FilterChip(
            selected = true,
            onClick = { onToggleDayFilter(null) },
            label = { Text("روز ${day.formatLong(persianDigits)}") },
            trailingIcon = {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "حذف فیلتر روز",
                modifier = Modifier.size(16.dp),
              )
            },
          )
        }
      }
    }

    // Interactive Jalali Calendar View
    if (isCalendarMode) {
      item {
        JalaliMonthCalendarCard(
          year = state.selectedYear,
          month = state.selectedMonth,
          selectedDay = state.selectedDayFilter,
          dailyMap = state.dailyMap,
          unit = unit,
          persianDigits = persianDigits,
          onSelectDay = onToggleDayFilter,
        )
      }
    }

    // Grouped Transaction List or Empty State
    if (groupedTransactions.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
          modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ReceiptLong,
              contentDescription = null,
              modifier = Modifier.size(44.dp),
              tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
            Text(
              text = "تراکنشی در این بازه ثبت نشده است",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "با دکمه + پایین صفحه می‌توانید هزینه، درآمد یا پیامک بانکی را سریع ثبت کنید.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    } else {
      groupedTransactions.forEach { (date, dayTxs) ->
        val dayIncome = dayTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val dayExpense = dayTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

        item(key = "header_${date.year}_${date.month}_${date.day}") {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val epoch = remember(date) { JalaliCalendar.toEpochMillis(date) }
            Text(
              text = JalaliCalendar.relativeDayLabel(epoch, persianDigits),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              if (dayIncome > 0L) {
                Text(
                  text = "+${PersianFormatters.formatCompactMoney(dayIncome, unit, persianDigits)}",
                  style = MaterialTheme.typography.labelMedium,
                  color = tarazColors.income,
                )
              }
              if (dayExpense > 0L) {
                Text(
                  text = "−${PersianFormatters.formatCompactMoney(dayExpense, unit, persianDigits)}",
                  style = MaterialTheme.typography.labelMedium,
                  color = tarazColors.expense,
                )
              }
            }
          }
        }

        items(dayTxs, key = { it.id }) { tx ->
          TransactionRowCard(
            tx = tx,
            account = accMap[tx.accountId],
            toAccount = tx.toAccountId?.let { accMap[it] },
            category = tx.categoryId?.let { catMap[it] },
            unit = unit,
            persianDigits = persianDigits,
            onClick = { onEditTransaction(tx) },
          )
        }
      }
    }
  }
}

@Composable
private fun SummaryMetricColumn(
  label: String,
  amount: Long,
  color: Color,
  unit: CurrencyUnit,
  persianDigits: Boolean,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = PersianFormatters.formatMoney(amount, unit, persianDigits, showUnit = false),
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = color,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = unit.labelFa,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun JalaliMonthCalendarCard(
  year: Int,
  month: Int,
  selectedDay: JalaliDate?,
  dailyMap: Map<Int, DailySummary>,
  unit: CurrencyUnit,
  persianDigits: Boolean,
  onSelectDay: (JalaliDate?) -> Unit,
) {
  val tarazColors = LocalTarazColors.current
  val today = remember { JalaliCalendar.today() }
  val daysInMonth = remember(year, month) { JalaliCalendar.daysInMonth(year, month) }
  val firstWeekday = remember(year, month) { JalaliCalendar.dayOfWeekIndex(JalaliDate(year, month, 1)) }

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    modifier =
      Modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(20.dp)),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(modifier = Modifier.fillMaxWidth()) {
        JalaliCalendar.weekdayShortNames.forEach { wd ->
          Text(
            text = wd,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      val totalCells = firstWeekday + daysInMonth
      val rows = (totalCells + 6) / 7
      for (r in 0 until rows) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          for (c in 0 until 7) {
            val dayNum = r * 7 + c - firstWeekday + 1
            if (dayNum in 1..daysInMonth) {
              val cellDate = JalaliDate(year, month, dayNum)
              val summary = dailyMap[dayNum]
              val isSelected = selectedDay == cellDate
              val isToday = today == cellDate

              Box(
                modifier =
                  Modifier
                    .weight(1f)
                    .aspectRatio(0.9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                      when {
                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                      },
                    )
                    .then(
                      if (isToday || isSelected) {
                        Modifier.border(
                          1.5.dp,
                          MaterialTheme.colorScheme.primary,
                          RoundedCornerShape(10.dp),
                        )
                      } else {
                        Modifier
                      },
                    )
                    .clickable { onSelectDay(cellDate) }
                    .padding(3.dp),
              ) {
                Column(
                  modifier = Modifier.fillMaxSize(),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.SpaceBetween,
                ) {
                  val dayStr = if (persianDigits) dayNum.toString().toPersianDigits() else dayNum.toString()
                  Text(
                    text = dayStr,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                    color =
                      if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                      else MaterialTheme.colorScheme.onSurface,
                  )
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (summary != null && summary.income > 0L) {
                      Text(
                        text = PersianFormatters.formatCompactMoney(summary.income, unit, persianDigits),
                        style = MaterialTheme.typography.labelSmall,
                        color = tarazColors.income,
                        maxLines = 1,
                      )
                    }
                    if (summary != null && summary.expense > 0L) {
                      Text(
                        text = PersianFormatters.formatCompactMoney(summary.expense, unit, persianDigits),
                        style = MaterialTheme.typography.labelSmall,
                        color = tarazColors.expense,
                        maxLines = 1,
                      )
                    }
                  }
                }
              }
            } else {
              Spacer(modifier = Modifier.weight(1f).aspectRatio(0.9f))
            }
          }
        }
      }
    }
  }
}

@Composable
fun TransactionRowCard(
  tx: TransactionEntity,
  account: AccountEntity?,
  toAccount: AccountEntity?,
  category: CategoryEntity?,
  unit: CurrencyUnit,
  persianDigits: Boolean,
  onClick: () -> Unit,
) {
  val tarazColors = LocalTarazColors.current
  val accentColor =
    when (tx.type) {
      TransactionType.EXPENSE -> category?.let { Color(it.colorHex) } ?: tarazColors.expense
      TransactionType.INCOME -> category?.let { Color(it.colorHex) } ?: tarazColors.income
      TransactionType.TRANSFER -> tarazColors.transfer
    }

  val amountColor =
    when (tx.type) {
      TransactionType.EXPENSE -> tarazColors.expense
      TransactionType.INCOME -> tarazColors.income
      TransactionType.TRANSFER -> tarazColors.transfer
    }

  val icon =
    when (tx.type) {
      TransactionType.TRANSFER -> Icons.Rounded.SwapHoriz
      else -> category?.iconKey?.toImageVector() ?: Icons.Rounded.ReceiptLong
    }

  val titleText =
    when (tx.type) {
      TransactionType.TRANSFER -> "${account?.name ?: "مبدا"} ← ${toAccount?.name ?: "مقصد"}"
      else -> category?.name ?: tx.type.labelFa
    }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier =
      Modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(22.dp),
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = titleText,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val sub =
          buildString {
            if (tx.note.isNotBlank()) append(tx.note)
            if (tx.type != TransactionType.TRANSFER && account != null) {
              if (isNotEmpty()) append(" • ")
              append(account.name)
            }
          }
        if (sub.isNotBlank()) {
          Text(
            text = sub,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (tx.tags.isNotBlank()) {
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            tx.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(3).forEach { tag ->
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
              ) {
                Text(
                  text = "#$tag",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }
        }
      }

      val prefix =
        when (tx.type) {
          TransactionType.INCOME -> "+"
          TransactionType.EXPENSE -> "−"
          TransactionType.TRANSFER -> ""
        }
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = "$prefix${PersianFormatters.formatMoney(tx.amount, unit, persianDigits, showUnit = false)}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = amountColor,
        )
        Text(
          text = unit.labelFa,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
