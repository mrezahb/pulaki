package com.example.data

import com.example.core.JalaliCalendar
import com.example.data.model.AccountEntity
import com.example.data.model.AccountIconKey
import com.example.data.model.AccountType
import com.example.data.model.BudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryIconKey
import com.example.data.model.RecurringFrequency
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import org.json.JSONArray
import org.json.JSONObject

object BackupExportManager {

  fun toBackupJson(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    transactions: List<TransactionEntity>,
    budgets: List<BudgetEntity>,
    recurringRules: List<RecurringRuleEntity>,
  ): String {
    val root = JSONObject()
    root.put("app", "Taraz")
    root.put("version", 1)
    root.put("exportedAtMillis", System.currentTimeMillis())

    root.put(
      "accounts",
      JSONArray().apply {
        accounts.forEach { a ->
          put(
            JSONObject().apply {
              put("id", a.id)
              put("name", a.name)
              put("type", a.type.name)
              put("initialBalance", a.initialBalance)
              put("targetAmount", a.targetAmount)
              put("cardLastFour", a.cardLastFour)
              put("colorHex", a.colorHex)
              put("iconKey", a.iconKey.name)
              put("sortOrder", a.sortOrder)
              put("includeInNetWorth", a.includeInNetWorth)
            },
          )
        }
      },
    )

    root.put(
      "categories",
      JSONArray().apply {
        categories.forEach { c ->
          put(
            JSONObject().apply {
              put("id", c.id)
              put("name", c.name)
              put("type", c.type.name)
              put("iconKey", c.iconKey.name)
              put("colorHex", c.colorHex)
              put("sortOrder", c.sortOrder)
            },
          )
        }
      },
    )

    root.put(
      "transactions",
      JSONArray().apply {
        transactions.forEach { t ->
          put(
            JSONObject().apply {
              put("id", t.id)
              put("type", t.type.name)
              put("amount", t.amount)
              put("accountId", t.accountId)
              put("toAccountId", t.toAccountId ?: JSONObject.NULL)
              put("categoryId", t.categoryId ?: JSONObject.NULL)
              put("timestampMillis", t.timestampMillis)
              put("note", t.note)
              put("tags", t.tags)
              put("recurringRuleId", t.recurringRuleId ?: JSONObject.NULL)
            },
          )
        }
      },
    )

    root.put(
      "budgets",
      JSONArray().apply {
        budgets.forEach { b ->
          put(
            JSONObject().apply {
              put("id", b.id)
              put("categoryId", b.categoryId)
              put("monthlyLimit", b.monthlyLimit)
            },
          )
        }
      },
    )

    root.put(
      "recurringRules",
      JSONArray().apply {
        recurringRules.forEach { r ->
          put(
            JSONObject().apply {
              put("id", r.id)
              put("title", r.title)
              put("type", r.type.name)
              put("amount", r.amount)
              put("accountId", r.accountId)
              put("toAccountId", r.toAccountId ?: JSONObject.NULL)
              put("categoryId", r.categoryId ?: JSONObject.NULL)
              put("frequency", r.frequency.name)
              put("nextDueMillis", r.nextDueMillis)
              put("autoApply", r.autoApply)
              put("isActive", r.isActive)
              put("note", r.note)
            },
          )
        }
      },
    )

    return root.toString(2)
  }

  fun fromBackupJson(rawJson: String): FinanceDataBundle {
    val root = JSONObject(rawJson)

    val accountsArr = root.getJSONArray("accounts")
    val accounts =
      (0 until accountsArr.length()).map { idx ->
        val o = accountsArr.getJSONObject(idx)
        AccountEntity(
          id = o.getString("id"),
          name = o.getString("name"),
          type = AccountType.valueOf(o.getString("type")),
          initialBalance = o.getLong("initialBalance"),
          targetAmount = o.optLong("targetAmount", 0L),
          cardLastFour = o.optString("cardLastFour", ""),
          colorHex = o.optLong("colorHex", 0xFF10B981),
          iconKey =
            runCatching { AccountIconKey.valueOf(o.optString("iconKey", "CREDIT_CARD")) }
              .getOrDefault(AccountIconKey.CREDIT_CARD),
          sortOrder = o.optInt("sortOrder", idx),
          includeInNetWorth = o.optBoolean("includeInNetWorth", true),
        )
      }

    val catArr = root.getJSONArray("categories")
    val categories =
      (0 until catArr.length()).map { idx ->
        val o = catArr.getJSONObject(idx)
        CategoryEntity(
          id = o.getString("id"),
          name = o.getString("name"),
          type = TransactionType.valueOf(o.getString("type")),
          iconKey =
            runCatching { CategoryIconKey.valueOf(o.optString("iconKey", "OTHER")) }
              .getOrDefault(CategoryIconKey.OTHER),
          colorHex = o.optLong("colorHex", 0xFF64748B),
          sortOrder = o.optInt("sortOrder", idx),
        )
      }

    val txArr = root.getJSONArray("transactions")
    val transactions =
      (0 until txArr.length()).map { idx ->
        val o = txArr.getJSONObject(idx)
        TransactionEntity(
          id = o.getString("id"),
          type = TransactionType.valueOf(o.getString("type")),
          amount = o.getLong("amount"),
          accountId = o.getString("accountId"),
          toAccountId = o.optNullableString("toAccountId"),
          categoryId = o.optNullableString("categoryId"),
          timestampMillis = o.getLong("timestampMillis"),
          note = o.optString("note", ""),
          tags = o.optString("tags", ""),
          recurringRuleId = o.optNullableString("recurringRuleId"),
        )
      }

    val budArr = root.optJSONArray("budgets") ?: JSONArray()
    val budgets =
      (0 until budArr.length()).map { idx ->
        val o = budArr.getJSONObject(idx)
        BudgetEntity(
          id = o.getString("id"),
          categoryId = o.getString("categoryId"),
          monthlyLimit = o.getLong("monthlyLimit"),
        )
      }

    val recArr = root.optJSONArray("recurringRules") ?: JSONArray()
    val recurringRules =
      (0 until recArr.length()).map { idx ->
        val o = recArr.getJSONObject(idx)
        RecurringRuleEntity(
          id = o.getString("id"),
          title = o.getString("title"),
          type = TransactionType.valueOf(o.getString("type")),
          amount = o.getLong("amount"),
          accountId = o.getString("accountId"),
          toAccountId = o.optNullableString("toAccountId"),
          categoryId = o.optNullableString("categoryId"),
          frequency = RecurringFrequency.valueOf(o.getString("frequency")),
          nextDueMillis = o.getLong("nextDueMillis"),
          autoApply = o.optBoolean("autoApply", false),
          isActive = o.optBoolean("isActive", true),
          note = o.optString("note", ""),
        )
      }

    return FinanceDataBundle(
      accounts = accounts,
      categories = categories,
      transactions = transactions,
      budgets = budgets,
      recurringRules = recurringRules,
    )
  }

  fun toTransactionsCsv(
    transactions: List<TransactionEntity>,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
  ): String {
    val accMap = accounts.associateBy { it.id }
    val catMap = categories.associateBy { it.id }
    val sb = StringBuilder()
    // UTF-8 BOM so Microsoft Excel & Google Sheets open Persian text properly
    sb.append('\uFEFF')
    sb.appendLine("تاریخ شمسی,نوع تراکنش,مبلغ (تومان),حساب مبدا,حساب مقصد,دسته‌بندی,توضیحات,برچسب‌ها")
    for (tx in transactions) {
      val jDate = JalaliCalendar.toJalali(tx.timestampMillis).formatNumeric(persianDigits = false)
      val typeLabel = tx.type.labelFa
      val fromName = accMap[tx.accountId]?.name ?: ""
      val toName = tx.toAccountId?.let { accMap[it]?.name } ?: ""
      val catName = tx.categoryId?.let { catMap[it]?.name } ?: if (tx.type == TransactionType.TRANSFER) "انتقال بین حساب‌ها" else ""
      sb.appendLine(
        listOf(
          jDate,
          typeLabel,
          tx.amount.toString(),
          fromName,
          toName,
          catName,
          tx.note,
          tx.tags,
        ).joinToString(",") { csvEscape(it) },
      )
    }
    return sb.toString()
  }

  private fun csvEscape(value: String): String {
    val clean = value.replace("\"", "\"\"").replace("\n", " ").replace("\r", "")
    return "\"$clean\""
  }

  private fun JSONObject.optNullableString(key: String): String? {
    if (!has(key) || isNull(key)) return null
    val v = optString(key, "")
    return v.ifBlank { null }
  }
}
