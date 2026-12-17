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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.PersianFormatters
import com.example.core.toPersianDigits
import com.example.data.model.AccountEntity
import com.example.data.model.AccountIconKey
import com.example.data.model.AccountType
import com.example.data.model.AccountWithBalance
import com.example.data.model.CurrencyUnit
import com.example.ui.TarazUiState
import com.example.ui.components.toImageVector
import com.example.ui.theme.LocalTarazColors
import java.util.UUID
import kotlin.math.abs

@Composable
fun AccountsScreen(
  state: TarazUiState,
  onSaveAccount: (AccountEntity) -> Unit,
  onDeleteAccount: (String) -> Unit,
  onQuickTransfer: (fromAccountId: String?, toAccountId: String?) -> Unit,
) {
  val tarazColors = LocalTarazColors.current
  val unit = state.settings.currencyUnit
  val persianDigits = state.settings.usePersianDigits

  var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
  var showAccountEditor by remember { mutableStateOf(false) }

  val bankCards = remember(state.accountsWithBalance) {
    state.accountsWithBalance.filter { it.account.type == AccountType.BANK_CARD }
  }
  val cashAndWallets = remember(state.accountsWithBalance) {
    state.accountsWithBalance.filter {
      it.account.type == AccountType.CASH || it.account.type == AccountType.DIGITAL_WALLET
    }
  }
  val loansAndDebts = remember(state.accountsWithBalance) {
    state.accountsWithBalance.filter {
      it.account.type == AccountType.LOAN_BORROWED || it.account.type == AccountType.LOAN_LENT
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Net Worth Hero Card
    item {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
              Brush.linearGradient(listOf(tarazColors.heroStart, tarazColors.heroEnd)),
            )
            .padding(20.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "خالص دارایی (Net Worth)",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.78f),
              )
              Spacer(Modifier.height(4.dp))
              Text(
                text = PersianFormatters.formatMoney(state.netWorth, unit, persianDigits),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = Color.White.copy(alpha = 0.1f),
              modifier = Modifier.weight(1f),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = "مجموع دارایی‌ها",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.75f),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = PersianFormatters.formatMoney(state.totalAssets, unit, persianDigits),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFF6EE7B7),
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = Color.White.copy(alpha = 0.1f),
              modifier = Modifier.weight(1f),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = "بدهی‌ها و وام‌ها",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.75f),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                  text = PersianFormatters.formatMoney(state.totalLiabilities, unit, persianDigits),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFFFDA4AF),
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = {
                editingAccount = null
                showAccountEditor = true
              },
              modifier = Modifier.weight(1f).testTag("add_account_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("حساب جدید")
            }

            OutlinedButton(
              onClick = { onQuickTransfer(null, null) },
              modifier = Modifier.weight(1f).testTag("quick_transfer_button"),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(
                Icons.Rounded.SwapHoriz,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text("انتقال وجه", color = Color.White)
            }
          }
        }
      }
    }

    if (bankCards.isNotEmpty()) {
      item {
        SectionHeader("کارت‌های بانکی", bankCards.sumOf { it.currentBalance }, unit, persianDigits)
      }
      items(bankCards, key = { it.account.id }) { item ->
        AccountCardItem(
          item = item,
          unit = unit,
          persianDigits = persianDigits,
          onEdit = {
            editingAccount = item.account
            showAccountEditor = true
          },
          onTransferAction = { onQuickTransfer(item.account.id, null) },
        )
      }
    }

    if (cashAndWallets.isNotEmpty()) {
      item {
        SectionHeader("نقد و کیف پول دیجیتال", cashAndWallets.sumOf { it.currentBalance }, unit, persianDigits)
      }
      items(cashAndWallets, key = { it.account.id }) { item ->
        AccountCardItem(
          item = item,
          unit = unit,
          persianDigits = persianDigits,
          onEdit = {
            editingAccount = item.account
            showAccountEditor = true
          },
          onTransferAction = { onQuickTransfer(item.account.id, null) },
        )
      }
    }

    if (loansAndDebts.isNotEmpty()) {
      item {
        SectionHeader("وام‌ها، اقساط و طلب‌ها", loansAndDebts.sumOf { it.currentBalance }, unit, persianDigits)
      }
      items(loansAndDebts, key = { it.account.id }) { item ->
        AccountCardItem(
          item = item,
          unit = unit,
          persianDigits = persianDigits,
          onEdit = {
            editingAccount = item.account
            showAccountEditor = true
          },
          onTransferAction = {
            if (item.account.type == AccountType.LOAN_BORROWED) {
              // Pay installment -> transfer INTO loan account
              onQuickTransfer(null, item.account.id)
            } else {
              // Receive repayment -> transfer FROM lent account
              onQuickTransfer(item.account.id, null)
            }
          },
        )
      }
    }
  }

  if (showAccountEditor) {
    AccountEditorSheet(
      existing = editingAccount,
      currencyUnit = unit,
      persianDigits = persianDigits,
      canDelete = state.accounts.size > 1,
      onDismiss = { showAccountEditor = false },
      onSave = { acc ->
        onSaveAccount(acc)
        showAccountEditor = false
      },
      onDelete = { id ->
        onDeleteAccount(id)
        showAccountEditor = false
      },
    )
  }
}

@Composable
private fun SectionHeader(
  title: String,
  subtotal: Long,
  unit: CurrencyUnit,
  persianDigits: Boolean,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp, end = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = PersianFormatters.formatMoney(subtotal, unit, persianDigits),
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun AccountCardItem(
  item: AccountWithBalance,
  unit: CurrencyUnit,
  persianDigits: Boolean,
  onEdit: () -> Unit,
  onTransferAction: () -> Unit,
) {
  val tarazColors = LocalTarazColors.current
  val acc = item.account
  val accent = Color(acc.colorHex)
  val isDebt = acc.type == AccountType.LOAN_BORROWED

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier =
      Modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onEdit),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(46.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(accent.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = acc.iconKey.toImageVector(),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(24.dp),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = acc.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val meta =
            buildString {
              append(acc.type.labelFa)
              if (acc.cardLastFour.isNotBlank()) {
                val suf = if (persianDigits) acc.cardLastFour.toPersianDigits() else acc.cardLastFour
                append(" • ****$suf")
              }
            }
          Text(
            text = meta,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Column(horizontalAlignment = Alignment.End) {
          val displayBal = if (isDebt) abs(item.currentBalance) else item.currentBalance
          val balColor =
            when {
              isDebt && item.currentBalance < 0 -> tarazColors.expense
              item.currentBalance >= 0 -> tarazColors.income
              else -> tarazColors.expense
            }
          Text(
            text = PersianFormatters.formatMoney(displayBal, unit, persianDigits, showUnit = false),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = balColor,
          )
          Text(
            text = if (isDebt) "بدهی • ${unit.labelFa}" else unit.labelFa,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Loan repayment progress if targetAmount > 0
      if (acc.targetAmount > 0L && (acc.type == AccountType.LOAN_BORROWED || acc.type == AccountType.LOAN_LENT)) {
        val remaining = abs(item.currentBalance).coerceAtMost(acc.targetAmount)
        val repaid = (acc.targetAmount - remaining).coerceAtLeast(0L)
        val progress = (repaid.toFloat() / acc.targetAmount.toFloat()).coerceIn(0f, 1f)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
            color = accent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            val pctStr =
              if (persianDigits) "${(progress * 100).toInt()}٪".toPersianDigits()
              else "${(progress * 100).toInt()}%"
            Text(
              text = "تسویه‌شده: $pctStr (${PersianFormatters.formatMoney(repaid, unit, persianDigits)})",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = "کل: ${PersianFormatters.formatCompactMoney(acc.targetAmount, unit, persianDigits)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            "ورودی ماه: ${PersianFormatters.formatCompactMoney(item.monthlyInflow, unit, persianDigits)}  •  خروجی ماه: ${PersianFormatters.formatCompactMoney(item.monthlyOutflow, unit, persianDigits)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row {
          TextButton(onClick = onTransferAction) {
            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (isDebt) "ثبت قسط" else "انتقال")
          }
          IconButton(onClick = onEdit) {
            Icon(
              Icons.Rounded.Edit,
              contentDescription = "ویرایش حساب",
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountEditorSheet(
  existing: AccountEntity?,
  currencyUnit: CurrencyUnit,
  persianDigits: Boolean,
  canDelete: Boolean,
  onDismiss: () -> Unit,
  onSave: (AccountEntity) -> Unit,
  onDelete: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var selectedType by remember { mutableStateOf(existing?.type ?: AccountType.BANK_CARD) }
  var initialBalanceInput by remember {
    mutableStateOf(
      existing?.let { PersianFormatters.toInputString(abs(it.initialBalance), currencyUnit) } ?: "0",
    )
  }
  var targetInput by remember {
    mutableStateOf(
      existing?.takeIf { it.targetAmount > 0L }?.let { PersianFormatters.toInputString(it.targetAmount, currencyUnit) } ?: "",
    )
  }
  var cardLastFour by remember { mutableStateOf(existing?.cardLastFour ?: "") }
  var selectedColor by remember { mutableLongStateOf(existing?.colorHex ?: 0xFF10B981) }
  var selectedIcon by remember { mutableStateOf(existing?.iconKey ?: AccountIconKey.CREDIT_CARD) }
  var includeInNetWorth by remember { mutableStateOf(existing?.includeInNetWorth ?: true) }
  var confirmDelete by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val palette =
    listOf(0xFF10B981, 0xFF0EA5E9, 0xFFE11D48, 0xFF8B5CF6, 0xFFF59E0B, 0xFF14B8A6, 0xFFEC4899)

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
          text = if (existing == null) "افزودن حساب جدید" else "ویرایش حساب",
          style = MaterialTheme.typography.titleLarge,
        )
        if (existing != null && canDelete) {
          IconButton(onClick = { confirmDelete = true }) {
            Icon(
              Icons.Rounded.DeleteOutline,
              contentDescription = "حذف حساب",
              tint = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      OutlinedTextField(
        value = name,
        onValueChange = {
          name = it
          errorMsg = null
        },
        label = { Text("نام حساب (مثلاً کارت ملت یا پول نقد)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("account_name_input"),
      )

      Text("نوع حساب", style = MaterialTheme.typography.labelLarge)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AccountType.entries.forEach { t ->
          FilterChip(
            selected = selectedType == t,
            onClick = {
              selectedType = t
              selectedIcon =
                when (t) {
                  AccountType.BANK_CARD -> AccountIconKey.CREDIT_CARD
                  AccountType.CASH -> AccountIconKey.CASH
                  AccountType.DIGITAL_WALLET -> AccountIconKey.WALLET
                  AccountType.LOAN_BORROWED -> AccountIconKey.LOAN
                  AccountType.LOAN_LENT -> AccountIconKey.HANDSHAKE
                }
            },
            label = { Text(t.labelFa) },
          )
        }
      }

      OutlinedTextField(
        value = initialBalanceInput,
        onValueChange = { initialBalanceInput = it.filter { ch -> ch.isDigit() } },
        label = {
          Text(
            if (selectedType == AccountType.LOAN_BORROWED) "مبلغ اولیه بدهی/وام (${currencyUnit.labelFa})"
            else "موجودی اولیه (${currencyUnit.labelFa})",
          )
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        supportingText = {
          val v = PersianFormatters.parseAmountInput(initialBalanceInput, currencyUnit) ?: 0L
          Text(PersianFormatters.formatMoney(v, currencyUnit, persianDigits))
        },
        modifier = Modifier.fillMaxWidth(),
      )

      if (selectedType == AccountType.LOAN_BORROWED || selectedType == AccountType.LOAN_LENT) {
        OutlinedTextField(
          value = targetInput,
          onValueChange = { targetInput = it.filter { ch -> ch.isDigit() } },
          label = { Text("اصل مبلغ کل وام/طلب برای نوار پیشرفت (${currencyUnit.labelFa})") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      if (selectedType == AccountType.BANK_CARD || selectedType == AccountType.DIGITAL_WALLET) {
        OutlinedTextField(
          value = cardLastFour,
          onValueChange = { raw ->
            cardLastFour = raw.filter { it.isDigit() }.take(4)
          },
          label = { Text("۴ رقم آخر کارت/حساب (برای تطبیق پیامک بانکی)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Text("رنگ و آیکون", style = MaterialTheme.typography.labelLarge)
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        palette.forEach { hex ->
          val active = selectedColor == hex
          Box(
            modifier =
              Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(hex))
                .then(
                  if (active) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                  else Modifier,
                )
                .clickable { selectedColor = hex },
          )
        }
      }

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AccountIconKey.entries.forEach { ik ->
          FilterChip(
            selected = selectedIcon == ik,
            onClick = { selectedIcon = ik },
            label = {
              Icon(ik.toImageVector(), contentDescription = ik.name, modifier = Modifier.size(18.dp))
            },
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("محاسبه در خالص دارایی (Net Worth)", style = MaterialTheme.typography.bodyMedium)
        Switch(checked = includeInNetWorth, onCheckedChange = { includeInNetWorth = it })
      }

      errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error) }

      Button(
        onClick = {
          if (name.isBlank()) {
            errorMsg = "نام حساب نمی‌تواند خالی باشد"
            return@Button
          }
          val mag = PersianFormatters.parseAmountInput(initialBalanceInput, currencyUnit) ?: 0L
          val signedInitial = if (selectedType == AccountType.LOAN_BORROWED) -mag else mag
          val target = PersianFormatters.parseAmountInput(targetInput, currencyUnit) ?: 0L
          onSave(
            AccountEntity(
              id = existing?.id ?: UUID.randomUUID().toString(),
              name = name.trim(),
              type = selectedType,
              initialBalance = signedInitial,
              targetAmount = target,
              cardLastFour = cardLastFour,
              colorHex = selectedColor,
              iconKey = selectedIcon,
              sortOrder = existing?.sortOrder ?: 99,
              includeInNetWorth = includeInNetWorth,
            ),
          )
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_account_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Text(if (existing == null) "ایجاد حساب" else "ذخیره حساب")
      }
    }
  }

  if (confirmDelete && existing != null) {
    AlertDialog(
      onDismissRequest = { confirmDelete = false },
      title = { Text("حذف حساب") },
      text = { Text("با حذف «${existing.name}»، تمام تراکنش‌های مرتبط با این حساب نیز حذف می‌شوند. آیا مطمئن هستید؟") },
      confirmButton = {
        TextButton(onClick = { onDelete(existing.id) }) {
          Text("حذف", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmDelete = false }) { Text("انصراف") }
      },
    )
  }
}
