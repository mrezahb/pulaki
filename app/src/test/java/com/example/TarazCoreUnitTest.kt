package com.example

import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.core.PersianSmsParser
import com.example.data.BackupExportManager
import com.example.data.FinanceRepository
import com.example.data.SampleDataSeeder
import com.example.data.model.CurrencyUnit
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TarazCoreUnitTest {

  @Test
  fun jalaliConversion_isBidirectionalAndAccurate() {
    val j = JalaliCalendar.gregorianToJalali(2026, 12, 16)
    assertEquals(JalaliDate(1405, 9, 25), j)

    val back = JalaliCalendar.jalaliToGregorian(1405, 9, 25)
    assertEquals(Triple(2026, 12, 16), back)

    // Nowruz 1404 -> 2025-03-21
    assertEquals(JalaliDate(1404, 1, 1), JalaliCalendar.gregorianToJalali(2025, 3, 21))
    // 1403 was a Jalali leap year (30 days in Esfand), 1404 is not (29 days)
    assertEquals(30, JalaliCalendar.daysInMonth(1403, 12))
    assertEquals(29, JalaliCalendar.daysInMonth(1404, 12))
  }

  @Test
  fun smsParser_extractsMellatWithdrawalAndAvoidsBalance() {
    val bundle = SampleDataSeeder.createSampleBundle()
    val sms =
      """
      بانک ملت
      برداشت: 4,850,000 ریال
      کارت: 6104****4821
      خرید سوپرمارکت
      مانده: 13,650,000 ریال
      """.trimIndent()

    val draft = PersianSmsParser.parse(sms, bundle.accounts, bundle.categories, CurrencyUnit.RIAL)
    assertNotNull(draft)
    assertEquals(TransactionType.EXPENSE, draft!!.detectedType)
    assertEquals(485_000L, draft.amountToman)
    assertEquals("acc_mellat", draft.matchedAccount?.id)
    assertEquals(1_365_000L, draft.remainingBalanceToman)
    assertEquals("cat_food", draft.matchedCategory?.id)
  }

  @Test
  fun smsParser_extractsPersianDigitTomanDeposit() {
    val bundle = SampleDataSeeder.createSampleBundle()
    val sms = "بلوبانک | واریز مبلغ ۲٬۵۰۰٬۰۰۰ تومان به حساب *۹۱۰۴ بابت پروژه"
    val draft = PersianSmsParser.parse(sms, bundle.accounts, bundle.categories, CurrencyUnit.RIAL)
    assertNotNull(draft)
    assertEquals(TransactionType.INCOME, draft!!.detectedType)
    assertEquals(2_500_000L, draft.amountToman)
    assertEquals("acc_blu", draft.matchedAccount?.id)
  }

  @Test
  fun doubleEntryBalances_transfersDoNotInflateIncomeOrExpense() {
    val bundle = SampleDataSeeder.createSampleBundle()
    val accounts = listOf(bundle.accounts[0], bundle.accounts[1]) // acc_mellat=18.5M, acc_blu=9.2M
    val txs =
      listOf(
        TransactionEntity("t1", TransactionType.TRANSFER, 2_000_000L, "acc_mellat", "acc_blu", null, 1000L),
        TransactionEntity("t2", TransactionType.EXPENSE, 500_000L, "acc_blu", null, "cat_food", 1000L),
      )
    val balances = FinanceRepository.computeAccountBalances(accounts, txs, 0L to 2000L)
    val mellat = balances.first { it.account.id == "acc_mellat" }
    val blu = balances.first { it.account.id == "acc_blu" }

    assertEquals(16_500_000L, mellat.currentBalance)
    assertEquals(10_700_000L, blu.currentBalance)
    // Total net across both accounts decreased only by the 500k expense
    assertEquals(18_500_000L + 9_200_000L - 500_000L, mellat.currentBalance + blu.currentBalance)
  }

  @Test
  fun backupJsonRoundTripAndCsvBom_succeed() {
    val bundle = SampleDataSeeder.createSampleBundle()
    val json =
      BackupExportManager.toBackupJson(
        bundle.accounts,
        bundle.categories,
        bundle.transactions,
        bundle.budgets,
        bundle.recurringRules,
      )
    val restored = BackupExportManager.fromBackupJson(json)
    assertEquals(bundle.accounts.size, restored.accounts.size)
    assertEquals(bundle.transactions.size, restored.transactions.size)
    assertEquals(bundle.budgets.size, restored.budgets.size)
    assertEquals(bundle.recurringRules.size, restored.recurringRules.size)

    val csv = BackupExportManager.toTransactionsCsv(bundle.transactions, bundle.accounts, bundle.categories)
    assertTrue(csv.startsWith("\uFEFF"))
    assertTrue(csv.contains("تاریخ شمسی"))
  }
}
