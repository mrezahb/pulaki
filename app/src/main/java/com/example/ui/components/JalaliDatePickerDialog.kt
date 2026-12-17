package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.core.toPersianDigits

@Composable
fun JalaliDatePickerDialog(
  initialDate: JalaliDate,
  persianDigits: Boolean = true,
  onDismiss: () -> Unit,
  onDateSelected: (JalaliDate) -> Unit,
) {
  val today = remember { JalaliCalendar.today() }
  var displayYear by remember { mutableIntStateOf(initialDate.year) }
  var displayMonth by remember { mutableIntStateOf(initialDate.month) }
  var selectedDate by remember { mutableStateOf(initialDate) }

  val daysInMonth = remember(displayYear, displayMonth) {
    JalaliCalendar.daysInMonth(displayYear, displayMonth)
  }
  val firstDayWeekday = remember(displayYear, displayMonth) {
    JalaliCalendar.dayOfWeekIndex(JalaliDate(displayYear, displayMonth, 1))
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Text(
          text = "انتخاب تاریخ شمسی",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = selectedDate.formatFullWithWeekday(persianDigits),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.primary,
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Month Header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = {
              val (ny, nm) = JalaliCalendar.addMonths(displayYear, displayMonth, -1)
              displayYear = ny
              displayMonth = nm
            },
            modifier = Modifier.testTag("picker_prev_month"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = "ماه قبل",
            )
          }

          Text(
            text =
              "${JalaliCalendar.monthName(displayMonth)} " +
                if (persianDigits) displayYear.toString().toPersianDigits() else displayYear.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )

          IconButton(
            onClick = {
              val (ny, nm) = JalaliCalendar.addMonths(displayYear, displayMonth, 1)
              displayYear = ny
              displayMonth = nm
            },
            modifier = Modifier.testTag("picker_next_month"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
              contentDescription = "ماه بعد",
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Weekday headers
        Row(modifier = Modifier.fillMaxWidth()) {
          JalaliCalendar.weekdayShortNames.forEach { wd ->
            Text(
              text = wd,
              modifier = Modifier.weight(1f),
              textAlign = TextAlign.Center,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Days Grid
        val totalCells = firstDayWeekday + daysInMonth
        val rows = (totalCells + 6) / 7
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          for (row in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              for (col in 0 until 7) {
                val cellIndex = row * 7 + col
                val dayNum = cellIndex - firstDayWeekday + 1
                if (dayNum in 1..daysInMonth) {
                  val cellDate = JalaliDate(displayYear, displayMonth, dayNum)
                  val isSelected = cellDate == selectedDate
                  val isToday = cellDate == today
                  Box(
                    modifier =
                      Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(
                          when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surface
                          },
                        )
                        .then(
                          if (isToday && !isSelected) {
                            Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                          } else {
                            Modifier
                          },
                        )
                        .clickable { selectedDate = cellDate },
                    contentAlignment = Alignment.Center,
                  ) {
                    val label =
                      if (persianDigits) dayNum.toString().toPersianDigits() else dayNum.toString()
                    Text(
                      text = label,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                      color =
                        when {
                          isSelected -> MaterialTheme.colorScheme.onPrimary
                          isToday -> MaterialTheme.colorScheme.primary
                          else -> MaterialTheme.colorScheme.onSurface
                        },
                    )
                  }
                } else {
                  Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          TextButton(
            onClick = {
              displayYear = today.year
              displayMonth = today.month
              selectedDate = today
            },
          ) {
            Text("امروز")
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onDismiss) {
              Text("انصراف")
            }
            Button(
              onClick = { onDateSelected(selectedDate) },
              modifier = Modifier.testTag("confirm_jalali_date"),
            ) {
              Text("تایید")
            }
          }
        }
      }
    }
  }
}
