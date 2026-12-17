package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.PersianFormatters
import com.example.core.toPersianDigits
import com.example.data.model.CurrencyUnit
import com.example.ui.AnalyticsPeriod
import com.example.ui.CashFlowPoint
import com.example.ui.CategoryBreakdownItem
import com.example.ui.TarazUiState
import com.example.ui.components.toImageVector
import com.example.ui.theme.LocalTarazColors
import kotlin.math.max

@Composable
fun AnalyticsScreen(
  state: TarazUiState,
  onSelectPeriod: (AnalyticsPeriod) -> Unit,
) {
  val tarazColors = LocalTarazColors.current
  val unit = state.settings.currencyUnit
  val persianDigits = state.settings.usePersianDigits

  var showExpenseDonut by remember { mutableStateOf(true) }
  var selectedCategoryIdx by remember { mutableIntStateOf(-1) }
  var selectedMonthBarIdx by remember { mutableIntStateOf(state.cashFlowSeries.lastIndex) }

  val breakdown = if (showExpenseDonut) state.expenseBreakdown else state.incomeBreakdown
  val breakdownTotal = if (showExpenseDonut) state.analyticsExpense else state.analyticsIncome
  val netFlow = state.analyticsIncome - state.analyticsExpense
  val savingsRate =
    if (state.analyticsIncome > 0L) {
      (((state.analyticsIncome - state.analyticsExpense).toFloat() / state.analyticsIncome.toFloat()) * 100f)
        .toInt()
        .coerceIn(-999, 100)
    } else 0

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = "تحلیل و گزارش‌های مالی",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
    }

    // Period Chips
    item {
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AnalyticsPeriod.entries.forEach { period ->
          FilterChip(
            selected = state.analyticsPeriod == period,
            onClick = {
              onSelectPeriod(period)
              selectedCategoryIdx = -1
            },
            label = { Text(period.labelFa) },
          )
        }
      }
    }

    // KPI Summary Card (Income vs Expense + Net Cash Flow + Savings Rate)
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier =
          Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(20.dp)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "جریان نقدی خالص (${state.analyticsPeriod.labelFa})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = PersianFormatters.formatMoney(netFlow, unit, persianDigits, showPlusSign = true),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = if (netFlow >= 0) tarazColors.income else tarazColors.expense,
              )
            }

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = if (savingsRate >= 0) tarazColors.incomeContainer else tarazColors.expenseContainer,
            ) {
              val rateStr = if (persianDigits) "$savingsRate٪".toPersianDigits() else "$savingsRate%"
              Text(
                text = "نرخ پس‌انداز: $rateStr",
                style = MaterialTheme.typography.labelLarge,
                color = if (savingsRate >= 0) tarazColors.income else tarazColors.expense,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = tarazColors.incomeContainer,
              modifier = Modifier.weight(1f),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text("کل درآمد", style = MaterialTheme.typography.labelSmall, color = tarazColors.income)
                Text(
                  text = PersianFormatters.formatMoney(state.analyticsIncome, unit, persianDigits),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = tarazColors.income,
                )
              }
            }
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = tarazColors.expenseContainer,
              modifier = Modifier.weight(1f),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text("کل هزینه", style = MaterialTheme.typography.labelSmall, color = tarazColors.expense)
                Text(
                  text = PersianFormatters.formatMoney(state.analyticsExpense, unit, persianDigits),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = tarazColors.expense,
                )
              }
            }
          }
        }
      }
    }

    // Monthly Income vs Expense Grouped Bar Chart
    item {
      CashFlowBarChartCard(
        series = state.cashFlowSeries,
        selectedIdx = selectedMonthBarIdx.coerceIn(0, (state.cashFlowSeries.size - 1).coerceAtLeast(0)),
        onSelectIdx = { selectedMonthBarIdx = it },
        unit = unit,
        persianDigits = persianDigits,
      )
    }

    // Category Breakdown Donut Chart
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier =
          Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(20.dp)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("تفکیک دسته‌بندی‌ها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            SingleChoiceSegmentedButtonRow {
              SegmentedButton(
                selected = showExpenseDonut,
                onClick = {
                  showExpenseDonut = true
                  selectedCategoryIdx = -1
                },
                shape = SegmentedButtonDefaults.itemShape(0, 2),
              ) { Text("هزینه") }
              SegmentedButton(
                selected = !showExpenseDonut,
                onClick = {
                  showExpenseDonut = false
                  selectedCategoryIdx = -1
                },
                shape = SegmentedButtonDefaults.itemShape(1, 2),
              ) { Text("درآمد") }
            }
          }

          if (breakdown.isEmpty()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.PieChart,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
              )
              Text("داده‌ای برای نمایش در این بازه وجود ندارد", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          } else {
            val highlighted = breakdown.getOrNull(selectedCategoryIdx)
            Box(
              modifier = Modifier.fillMaxWidth().height(210.dp),
              contentAlignment = Alignment.Center,
            ) {
              CategoryDonutCanvas(
                items = breakdown,
                selectedIdx = selectedCategoryIdx,
                modifier = Modifier.size(190.dp),
              )
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  text = highlighted?.category?.name ?: if (showExpenseDonut) "جمع هزینه" else "جمع درآمد",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text =
                    PersianFormatters.formatCompactMoney(
                      highlighted?.amount ?: breakdownTotal,
                      unit,
                      persianDigits,
                    ),
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                )
                highlighted?.let {
                  val pct = (it.ratio * 100f).toInt()
                  val pctStr = if (persianDigits) "$pct٪".toPersianDigits() else "$pct%"
                  Text(
                    text = pctStr,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(it.category.colorHex),
                  )
                }
              }
            }
          }
        }
      }
    }

    // Ranked Category Breakdown List
    itemsIndexed(breakdown) { idx, item ->
      val isSelected = selectedCategoryIdx == idx
      val catColor = Color(item.category.colorHex)
      val pct = (item.ratio * 100f).toInt()
      val pctStr = if (persianDigits) "$pct٪".toPersianDigits() else "$pct%"

      Surface(
        shape = RoundedCornerShape(16.dp),
        color =
          if (isSelected) catColor.copy(alpha = 0.14f)
          else MaterialTheme.colorScheme.surface,
        modifier =
          Modifier
            .fillMaxWidth()
            .border(
              1.dp,
              if (isSelected) catColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
              RoundedCornerShape(16.dp),
            )
            .clip(RoundedCornerShape(16.dp))
            .clickable {
              selectedCategoryIdx = if (isSelected) -1 else idx
            },
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier =
                Modifier
                  .size(36.dp)
                  .clip(CircleShape)
                  .background(catColor.copy(alpha = 0.18f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = item.category.iconKey.toImageVector(),
                contentDescription = null,
                tint = catColor,
                modifier = Modifier.size(18.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = item.category.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              val countStr =
                if (persianDigits) item.transactionCount.toString().toPersianDigits()
                else item.transactionCount.toString()
              Text(
                text = "$countStr تراکنش • $pctStr",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = PersianFormatters.formatMoney(item.amount, unit, persianDigits),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
          LinearProgressIndicator(
            progress = { item.ratio.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            color = catColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
          )
        }
      }
    }

    // Account Balance Distribution Overview
    val positiveAccounts = state.accountsWithBalance.filter { it.currentBalance > 0L }
    if (positiveAccounts.isNotEmpty()) {
      item {
        val totalPos = positiveAccounts.sumOf { it.currentBalance }.coerceAtLeast(1L)
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = MaterialTheme.colorScheme.surface,
          modifier =
            Modifier
              .fillMaxWidth()
              .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(20.dp)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("توزیع موجودی حساب‌ها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(
              modifier = Modifier.fillMaxWidth().height(12.dp).clip(CircleShape),
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              positiveAccounts.forEach { awb ->
                val weight = (awb.currentBalance.toFloat() / totalPos.toFloat()).coerceAtLeast(0.03f)
                Box(
                  modifier = Modifier.weight(weight).height(12.dp).background(Color(awb.account.colorHex)),
                )
              }
            }
            positiveAccounts.forEach { awb ->
              val pct = ((awb.currentBalance.toFloat() / totalPos.toFloat()) * 100f).toInt()
              val pctStr = if (persianDigits) "$pct٪".toPersianDigits() else "$pct%"
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(awb.account.colorHex)))
                  Text(awb.account.name, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                  text = "${PersianFormatters.formatCompactMoney(awb.currentBalance, unit, persianDigits)} ($pctStr)",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CashFlowBarChartCard(
  series: List<CashFlowPoint>,
  selectedIdx: Int,
  onSelectIdx: (Int) -> Unit,
  unit: CurrencyUnit,
  persianDigits: Boolean,
) {
  val tarazColors = LocalTarazColors.current
  val maxVal = remember(series) {
    series.maxOfOrNull { max(it.income, it.expense) }?.coerceAtLeast(1L) ?: 1L
  }
  val selectedPoint = series.getOrNull(selectedIdx)

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier =
      Modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(20.dp)),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("روند درآمد و هزینه ماهانه", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          LegendDot("درآمد", tarazColors.income)
          LegendDot("هزینه", tarazColors.expense)
        }
      }

      selectedPoint?.let { pt ->
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(pt.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(
              text = "درآمد: ${PersianFormatters.formatCompactMoney(pt.income, unit, persianDigits)}",
              style = MaterialTheme.typography.labelMedium,
              color = tarazColors.income,
            )
            Text(
              text = "هزینه: ${PersianFormatters.formatCompactMoney(pt.expense, unit, persianDigits)}",
              style = MaterialTheme.typography.labelMedium,
              color = tarazColors.expense,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().height(150.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
      ) {
        series.forEachIndexed { idx, pt ->
          val isSelected = idx == selectedIdx
          val incomeFrac by animateFloatAsState(
            targetValue = (pt.income.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f),
            animationSpec = tween(450),
            label = "inc_$idx",
          )
          val expenseFrac by animateFloatAsState(
            targetValue = (pt.expense.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f),
            animationSpec = tween(450),
            label = "exp_$idx",
          )
          Column(
            modifier =
              Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(
                  if (isSelected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                  else Color.Transparent,
                )
                .clickable { onSelectIdx(idx) }
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
          ) {
            Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
              val barW = (size.width * 0.24f).coerceAtLeast(10f)
              val gap = barW * 0.35f
              val centerX = size.width / 2f
              val hIn = (size.height * incomeFrac).coerceAtLeast(if (pt.income > 0) 6f else 2f)
              val hEx = (size.height * expenseFrac).coerceAtLeast(if (pt.expense > 0) 6f else 2f)

              drawRoundRect(
                color = tarazColors.income,
                topLeft = Offset(centerX - barW - gap / 2f, size.height - hIn),
                size = Size(barW, hIn),
                cornerRadius = CornerRadius(6f, 6f),
              )
              drawRoundRect(
                color = tarazColors.expense,
                topLeft = Offset(centerX + gap / 2f, size.height - hEx),
                size = Size(barW, hEx),
                cornerRadius = CornerRadius(6f, 6f),
              )
            }
            Spacer(Modifier.height(6.dp))
            Text(
              text = pt.label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LegendDot(label: String, color: Color) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
private fun CategoryDonutCanvas(
  items: List<CategoryBreakdownItem>,
  selectedIdx: Int,
  modifier: Modifier = Modifier,
) {
  val surfaceBg = MaterialTheme.colorScheme.surfaceVariant
  Canvas(modifier = modifier) {
    val strokeWidth = 28.dp.toPx()
    val diameter = size.minDimension - strokeWidth
    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
    val arcSize = Size(diameter, diameter)

    drawArc(
      color = surfaceBg,
      startAngle = 0f,
      sweepAngle = 360f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth),
    )

    var startAngle = -90f
    items.forEachIndexed { idx, item ->
      val sweep = (item.ratio * 360f).coerceAtLeast(2f)
      val isSel = selectedIdx == idx
      val alpha = if (selectedIdx == -1 || isSel) 1f else 0.4f
      drawArc(
        color = Color(item.category.colorHex).copy(alpha = alpha),
        startAngle = startAngle,
        sweepAngle = (sweep - 2.5f).coerceAtLeast(1f),
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = if (isSel) strokeWidth + 6.dp.toPx() else strokeWidth, cap = StrokeCap.Butt),
      )
      startAngle += sweep
    }
  }
}
