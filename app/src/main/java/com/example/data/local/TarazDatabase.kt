package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.model.AccountEntity
import com.example.data.model.BudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.RecurringRuleEntity
import com.example.data.model.TransactionEntity

@Database(
  entities = [
    AccountEntity::class,
    CategoryEntity::class,
    TransactionEntity::class,
    BudgetEntity::class,
    RecurringRuleEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
@TypeConverters(FinanceTypeConverters::class)
abstract class TarazDatabase : RoomDatabase() {
  abstract fun financeDao(): FinanceDao

  companion object {
    @Volatile private var INSTANCE: TarazDatabase? = null

    fun getInstance(context: Context): TarazDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                TarazDatabase::class.java,
                "taraz_finance.db",
              )
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
