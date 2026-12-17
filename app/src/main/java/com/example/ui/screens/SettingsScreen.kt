package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.JalaliCalendar
import com.example.core.toPersianDigits
import com.example.data.model.CurrencyUnit
import com.example.data.model.ThemePreference
import com.example.ui.TarazUiState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
  state: TarazUiState,
  onSetTheme: (ThemePreference) -> Unit,
  onSetCurrency: (CurrencyUnit) -> Unit,
  onSetPersianDigits: (Boolean) -> Unit,
  onBuildBackupJson: suspend () -> String,
  onRestoreJson: (String) -> Unit,
  onBuildCsv: suspend () -> String,
  onResetSampleData: () -> Unit,
  onClearAllData: () -> Unit,
  onPostMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var confirmClearDialog by remember { mutableStateOf(false) }

  val jsonExportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        scope.launch {
          runCatching {
            val content = onBuildBackupJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(content.toByteArray(Charsets.UTF_8))
            }
          }.onSuccess {
            onPostMessage("فایل پشتیبان JSON با موفقیت ذخیره شد")
          }.onFailure {
            onPostMessage("خطا در ذخیره فایل پشتیبان")
          }
        }
      }
    }

  val jsonImportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
              it.readText()
            } ?: ""
          }.onSuccess { text ->
            if (text.isNotBlank()) onRestoreJson(text)
          }.onFailure {
            onPostMessage("خطا در باز کردن فایل پشتیبان")
          }
        }
      }
    }

  val csvExportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri != null) {
        scope.launch {
          runCatching {
            val csv = onBuildCsv()
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(csv.toByteArray(Charsets.UTF_8))
            }
          }.onSuccess {
            onPostMessage("خروجی اکسل (CSV) با موفقیت ذخیره شد")
          }.onFailure {
            onPostMessage("خطا در ایجاد فایل CSV")
          }
        }
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = "تنظیمات و پشتیبان‌گیری",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
    }

    // Appearance & Formatting
    item {
      SettingsCard(title = "نمایش و زبان اعداد") {
        Text("پوسته برنامه", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          ThemePreference.entries.forEachIndexed { idx, tp ->
            SegmentedButton(
              selected = state.settings.themePreference == tp,
              onClick = { onSetTheme(tp) },
              shape = SegmentedButtonDefaults.itemShape(idx, ThemePreference.entries.size),
            ) { Text(tp.labelFa) }
          }
        }

        Text("واحد پول پیش‌فرض", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          CurrencyUnit.entries.forEachIndexed { idx, cu ->
            SegmentedButton(
              selected = state.settings.currencyUnit == cu,
              onClick = { onSetCurrency(cu) },
              shape = SegmentedButtonDefaults.itemShape(idx, CurrencyUnit.entries.size),
            ) { Text(cu.labelFa) }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("نمایش اعداد با ارقام فارسی (۱۲۳)", style = MaterialTheme.typography.bodyMedium)
            Text(
              "در صورت خاموش بودن، ارقام انگلیسی نمایش داده می‌شوند",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = state.settings.usePersianDigits,
            onCheckedChange = onSetPersianDigits,
          )
        }
      }
    }

    // Backup & Export
    item {
      SettingsCard(title = "پشتیبان‌گیری و خروجی اطلاعات") {
        val todaySlug =
          JalaliCalendar.today().formatNumeric(persianDigits = false).replace('/', '-')

        Button(
          onClick = { jsonExportLauncher.launch("taraz-backup-$todaySlug.json") },
          modifier = Modifier.fillMaxWidth().testTag("export_json_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("دریافت فایل پشتیبان کامل (JSON)")
        }

        OutlinedButton(
          onClick = { jsonImportLauncher.launch(arrayOf("application/json", "*/*")) },
          modifier = Modifier.fillMaxWidth().testTag("import_json_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("بازیابی اطلاعات از فایل JSON")
        }

        OutlinedButton(
          onClick = { csvExportLauncher.launch("taraz-transactions-$todaySlug.csv") },
          modifier = Modifier.fillMaxWidth().testTag("export_csv_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("خروجی اکسل / CSV تراکنش‌ها")
        }
      }
    }

    // Sample Data & Reset
    item {
      SettingsCard(title = "داده‌های نمونه و بازنشانی") {
        val txCount = state.allTransactions.size
        val accCount = state.accounts.size
        val statsText =
          if (state.settings.usePersianDigits) {
            "در حال حاضر ${accCount.toString().toPersianDigits()} حساب و ${txCount.toString().toPersianDigits()} تراکنش در حافظه دستگاه ذخیره شده است."
          } else {
            "در حال حاضر $accCount حساب و $txCount تراکنش در حافظه دستگاه ذخیره شده است."
          }
        Text(
          text = statsText,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedButton(
          onClick = onResetSampleData,
          modifier = Modifier.fillMaxWidth().testTag("load_sample_data_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("بارگذاری مجدد داده‌های نمونه فارسی")
        }

        Button(
          onClick = { confirmClearDialog = true },
          modifier = Modifier.fillMaxWidth().testTag("clear_all_data_button"),
          shape = RoundedCornerShape(14.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.errorContainer,
              contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
        ) {
          Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("پاک‌سازی کامل و شروع از صفر")
        }
      }
    }

    // Local Storage Note
    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            Icons.Rounded.Download,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "تمام اطلاعات مالی شما به‌صورت کاملاً آفلاین و امن روی حافظه دستگاه ذخیره می‌شود و بدون دسترسی به پیامک یا اینترنت کار می‌کند.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }

  if (confirmClearDialog) {
    AlertDialog(
      onDismissRequest = { confirmClearDialog = false },
      title = { Text("پاک‌سازی داده‌ها") },
      text = {
        Text("تمام تراکنش‌ها، بودجه‌ها و حساب‌های فعلی حذف شده و فقط یک کیف پول نقد خالی باقی می‌ماند. آیا ادامه می‌دهید؟")
      },
      confirmButton = {
        TextButton(
          onClick = {
            onClearAllData()
            confirmClearDialog = false
          },
        ) {
          Text("پاک‌سازی کامل", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmClearDialog = false }) { Text("انصراف") }
      },
    )
  }
}

@Composable
private fun SettingsCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    modifier =
      Modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(20.dp)),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      content()
    }
  }
}
