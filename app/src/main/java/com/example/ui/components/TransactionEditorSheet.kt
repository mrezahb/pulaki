package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.JalaliCalendar
import com.example.core.ParsedSmsDraft
import com.example.core.PersianFormatters
import com.example.core.PersianSmsParser
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CurrencyUnit
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.theme.LocalTarazColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
  existingTransaction: TransactionEntity?,
  initialType: TransactionType = TransactionType.EXPENSE,
  initialAccountId: String? = null,
  initialToAccountId: String? = null,
  accounts: List<AccountEntity>,
  categories: List<CategoryEntity>,
  currencyUnit: CurrencyUnit,
  persianDigits: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    existingId: String?,
    type: TransactionType,
    amountToman: Long,
    accountId: String,
    toAccountId: String?,
    categoryId: String?,
    timestampMillis: Long,
    note: String,
    tags: String,
  ) -> Unit,
  onDelete: ((String) -> Unit)? = null,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val tarazColors = LocalTarazColors.current
  val clipboardManager = LocalClipboardManager.current

  var selectedType by remember {
    mutableStateOf(existingTransaction?.type ?: initialType)
  }
  var amountInput by remember {
    mutableStateOf(
      existingTransaction?.let { PersianFormatters.toInputString(it.amount, currencyUnit) } ?: "",
    )
  }
  var selectedAccountId by remember {
    mutableStateOf(
      existingTransaction?.accountId
        ?: initialAccountId
        ?: accounts.firstOrNull()?.id
        ?: "",
    )
  }
  var selectedToAccountId by remember {
    mutableStateOf(
      existingTransaction?.toAccountId
        ?: initialToAccountId
        ?: accounts.firstOrNull { it.id != selectedAccountId }?.id
        ?: accounts.firstOrNull()?.id
        ?: "",
    )
  }
  var selectedCategoryId by remember {
    mutableStateOf(
      existingTransaction?.categoryId
        ?: categories.firstOrNull { it.type == selectedType }?.id,
    )
  }
  var selectedDate by remember {
    mutableStateOf(
      existingTransaction?.let { JalaliCalendar.toJalali(it.timestampMillis) } ?: JalaliCalendar.today(),
    )
  }
  var note by remember { mutableStateOf(existingTransaction?.note ?: "") }
  var tagsInput by remember { mutableStateOf(existingTransaction?.tags ?: "") }

  // SMS Parser State
  var showSmsParser by remember { mutableStateOf(existingTransaction == null) }
  var smsText by remember { mutableStateOf("") }
  var parsedDraft by remember { mutableStateOf<ParsedSmsDraft?>(null) }
  var smsInputUnit by remember { mutableStateOf(CurrencyUnit.RIAL) }

  var showDatePicker by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val filteredCategories = remember(categories, selectedType) {
    categories.filter { it.type == selectedType }
  }
  if (selectedType != TransactionType.TRANSFER &&
    filteredCategories.none { it.id == selectedCategoryId }
  ) {
    selectedCategoryId = filteredCategories.firstOrNull()?.id
  }

  fun runSmsParse(input: String, unitOverride: CurrencyUnit = smsInputUnit) {
    val draft =
      PersianSmsParser.parse(
        rawSms = input,
        accounts = accounts,
        categories = categories,
        preferredDefaultUnit = unitOverride,
      )
    parsedDraft = draft
    if (draft != null) {
      selectedType = draft.detectedType
      draft.amountToman?.let { toman ->
        amountInput = PersianFormatters.toInputString(toman, currencyUnit)
      }
      draft.matchedAccount?.let { acc -> selectedAccountId = acc.id }
      draft.matchedToAccount?.let { toAcc -> selectedToAccountId = toAcc.id }
      draft.matchedCategory?.let { cat -> selectedCategoryId = cat.id }
      if (note.isBlank()) note = draft.suggestedNote
      errorMsg = null
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .navigationBarsPadding()
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (existingTransaction == null) "ثبت تراکنش جدید" else "ویرایش تراکنش",
          style = MaterialTheme.typography.titleLarge,
        )
        if (existingTransaction != null && onDelete != null) {
          IconButton(
            onClick = { onDelete(existingTransaction.id) },
            modifier = Modifier.testTag("delete_tx_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "حذف تراکنش",
              tint = tarazColors.expense,
            )
          }
        }
      }

      // Smart Persian Bank SMS Parser Card
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier =
          Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
      ) {
        Column(modifier = Modifier.padding(12.dp)) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clickable { showSmsParser = !showSmsParser }
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Sms,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = "تجزیه سریع پیامک بانکی",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
            }
            Icon(
              imageVector = if (showSmsParser) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
              contentDescription = if (showSmsParser) "بستن" else "باز کردن",
            )
          }

          AnimatedVisibility(visible = showSmsParser) {
            Column(
              modifier = Modifier.padding(top = 8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = smsText,
                onValueChange = { smsText = it },
                label = { Text("متن پیامک بانک را اینجا جای‌گذاری کنید") },
                placeholder = {
                  Text("مثال: بانک ملت | برداشت مبلغ 4,850,000 ریال از کارت *4821")
                },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("sms_input_field"),
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                OutlinedButton(
                  onClick = {
                    val clip = clipboardManager.getText()?.text
                    if (!clip.isNullOrBlank()) {
                      smsText = clip
                      runSmsParse(clip)
                    }
                  },
                  modifier = Modifier.testTag("sms_paste_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("چسباندن")
                }

                Button(
                  onClick = { runSmsParse(smsText) },
                  enabled = smsText.isNotBlank(),
                  modifier = Modifier.weight(1f).testTag("sms_parse_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("استخراج خودکار پیش‌نویس")
                }
              }

              // Quick sample SMS chips for testing
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                TextButton(
                  onClick = {
                    val sample =
                      "بانک ملت\nبرداشت: 4,850,000 ریال\nکارت: 6104****4821\nخرید سوپرمارکت\nمانده: 13,650,000 ریال"
                    smsText = sample
                    runSmsParse(sample)
                  },
                ) {
                  Text("نمونه پیامک برداشت ملت", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(
                  onClick = {
                    val sample =
                      "بلوبانک\nواریز مبلغ 65,000,000 ریال به حساب *9104\nبابت واریز پروژه\nموجودی: 74,200,000 ریال"
                    smsText = sample
                    runSmsParse(sample)
                  },
                ) {
                  Text("نمونه پیامک واریز بلو", style = MaterialTheme.typography.labelMedium)
                }
              }

              // Draft preview confirmation banner
              parsedDraft?.let { draft ->
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = tarazColors.incomeContainer,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = tarazColors.income,
                        modifier = Modifier.size(18.dp),
                      )
                      Text(
                        text = "پیش‌نویس آماده شد — پیش از ذخیره بررسی کنید",
                        style = MaterialTheme.typography.labelLarge,
                        color = tarazColors.income,
                      )
                    }
                    Text(
                      text =
                        buildString {
                          append("نوع: ${draft.detectedType.labelFa}")
                          draft.amountToman?.let {
                            append(" • مبلغ: ${PersianFormatters.formatMoney(it, currencyUnit, persianDigits)}")
                          }
                          draft.matchedAccount?.let { append(" • حساب: ${it.name}") }
                          draft.remainingBalanceToman?.let {
                            append("\nمانده اعلامی پیامک: ${PersianFormatters.formatMoney(it, currencyUnit, persianDigits)}")
                          }
                        },
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Transaction Type Selector
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TransactionType.entries.forEachIndexed { idx, t ->
          SegmentedButton(
            selected = selectedType == t,
            onClick = { selectedType = t },
            shape = SegmentedButtonDefaults.itemShape(index = idx, count = TransactionType.entries.size),
            colors =
              SegmentedButtonDefaults.colors(
                activeContainerColor =
                  when (t) {
                    TransactionType.EXPENSE -> tarazColors.expenseContainer
                    TransactionType.INCOME -> tarazColors.incomeContainer
                    TransactionType.TRANSFER -> tarazColors.transferContainer
                  },
                activeContentColor =
                  when (t) {
                    TransactionType.EXPENSE -> tarazColors.expense
                    TransactionType.INCOME -> tarazColors.income
                    TransactionType.TRANSFER -> tarazColors.transfer
                  },
              ),
          ) {
            Text(t.labelFa, fontWeight = FontWeight.SemiBold)
          }
        }
      }

      // Amount Field + Formatted Preview + Quick Add Chips
      OutlinedTextField(
        value = amountInput,
        onValueChange = { raw ->
          amountInput = raw.filter { it.isDigit() }
          errorMsg = null
        },
        label = { Text("مبلغ (${currencyUnit.labelFa})") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        supportingText = {
          val parsed = PersianFormatters.parseAmountInput(amountInput, currencyUnit)
          if (parsed != null && parsed > 0L) {
            Text(
              text = PersianFormatters.formatMoney(parsed, currencyUnit, persianDigits),
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
          }
        },
        modifier = Modifier.fillMaxWidth().testTag("tx_amount_input"),
      )

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val increments = listOf(50_000L to "+۵۰ ه", 100_000L to "+۱۰۰ ه", 500_000L to "+۵۰۰ ه", 1_000_000L to "+۱ م")
        increments.forEach { (incToman, label) ->
          FilterChip(
            selected = false,
            onClick = {
              val cur = PersianFormatters.parseAmountInput(amountInput, currencyUnit) ?: 0L
              amountInput = PersianFormatters.toInputString(cur + incToman, currencyUnit)
            },
            label = { Text(label) },
          )
        }
      }

      // Account Selection (Source)
      Text(
        text = if (selectedType == TransactionType.TRANSFER) "حساب مبدا" else "حساب",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        accounts.forEach { acc ->
          val selected = acc.id == selectedAccountId
          FilterChip(
            selected = selected,
            onClick = {
              selectedAccountId = acc.id
              if (selectedToAccountId == acc.id) {
                selectedToAccountId = accounts.firstOrNull { it.id != acc.id }?.id ?: ""
              }
            },
            label = { Text(acc.name) },
            leadingIcon = {
              Icon(
                imageVector = acc.iconKey.toImageVector(),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = Color(acc.colorHex),
              )
            },
          )
        }
      }

      // Destination Account (Only for TRANSFER)
      if (selectedType == TransactionType.TRANSFER) {
        Text(
          text = "حساب مقصد",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          accounts.filter { it.id != selectedAccountId }.forEach { acc ->
            val selected = acc.id == selectedToAccountId
            FilterChip(
              selected = selected,
              onClick = { selectedToAccountId = acc.id },
              label = { Text(acc.name) },
              leadingIcon = {
                Icon(
                  imageVector = acc.iconKey.toImageVector(),
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                  tint = Color(acc.colorHex),
                )
              },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = tarazColors.transferContainer,
                  selectedLabelColor = tarazColors.transfer,
                ),
            )
          }
        }
      } else {
        // Category Grid
        Text(
          text = "دسته‌بندی",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          filteredCategories.forEach { cat ->
            val selected = cat.id == selectedCategoryId
            val tint = Color(cat.colorHex)
            Surface(
              shape = RoundedCornerShape(14.dp),
              color =
                if (selected) tint.copy(alpha = 0.22f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              modifier =
                Modifier
                  .border(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) tint else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                  )
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { selectedCategoryId = cat.id },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(26.dp)
                      .clip(CircleShape)
                      .background(tint.copy(alpha = 0.18f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = cat.iconKey.toImageVector(),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(15.dp),
                  )
                }
                Text(
                  text = cat.name,
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      // Jalali Date Row
      OutlinedButton(
        onClick = { showDatePicker = true },
        modifier = Modifier.fillMaxWidth().testTag("tx_date_picker_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(imageVector = Icons.Rounded.CalendarMonth, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("تاریخ: ${selectedDate.formatFullWithWeekday(persianDigits)}")
      }

      // Note & Tags
      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        label = { Text("توضیحات / یادداشت") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("tx_note_input"),
      )

      OutlinedTextField(
        value = tagsInput,
        onValueChange = { tagsInput = it },
        label = { Text("برچسب‌ها (با ویرگول جدا کنید)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        listOf("ضروری", "کار", "خانواده", "اقساط", "تفریح", "سفر").forEach { tag ->
          val currentTags = tagsInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
          val active = currentTags.contains(tag)
          FilterChip(
            selected = active,
            onClick = {
              val next =
                if (active) currentTags - tag
                else currentTags + tag
              tagsInput = next.joinToString(",")
            },
            label = { Text("#$tag") },
          )
        }
      }

      errorMsg?.let { msg ->
        Text(
          text = msg,
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodyMedium,
        )
      }

      Button(
        onClick = {
          val parsedAmount = PersianFormatters.parseAmountInput(amountInput, currencyUnit)
          when {
            parsedAmount == null || parsedAmount <= 0L ->
              errorMsg = "لطفاً مبلغ معتبر بزرگ‌تر از صفر وارد کنید"
            selectedAccountId.isBlank() ->
              errorMsg = "لطفاً حساب مبدا را انتخاب کنید"
            selectedType == TransactionType.TRANSFER &&
              (selectedToAccountId.isBlank() || selectedToAccountId == selectedAccountId) ->
              errorMsg = "حساب مقصد باید با حساب مبدا متفاوت باشد"
            else -> {
              val ts =
                if (existingTransaction != null &&
                  JalaliCalendar.toJalali(existingTransaction.timestampMillis) == selectedDate
                ) {
                  existingTransaction.timestampMillis
                } else {
                  JalaliCalendar.toEpochMillis(selectedDate, hour = 12, minute = 0)
                }
              onSave(
                existingTransaction?.id,
                selectedType,
                parsedAmount,
                selectedAccountId,
                selectedToAccountId,
                selectedCategoryId,
                ts,
                note,
                tagsInput,
              )
            }
          }
        },
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_tx_button"),
        shape = RoundedCornerShape(16.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor =
              when (selectedType) {
                TransactionType.EXPENSE -> tarazColors.expense
                TransactionType.INCOME -> tarazColors.income
                TransactionType.TRANSFER -> tarazColors.transfer
              },
          ),
      ) {
        Text(
          text = if (existingTransaction == null) "ثبت تراکنش" else "ذخیره تغییرات",
          style = MaterialTheme.typography.titleMedium,
          color = Color.White,
        )
      }
    }
  }

  if (showDatePicker) {
    JalaliDatePickerDialog(
      initialDate = selectedDate,
      persianDigits = persianDigits,
      onDismiss = { showDatePicker = false },
      onDateSelected = {
        selectedDate = it
        showDatePicker = false
      },
    )
  }
}
