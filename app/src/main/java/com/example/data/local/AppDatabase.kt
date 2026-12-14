package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ConversionHistoryEntity
import com.example.data.model.CurrencyCatalog
import com.example.data.model.CurrencyRateEntity
import com.example.data.model.SavedCurrencyPairEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CurrencyRateEntity::class,
        SavedCurrencyPairEntity::class,
        ConversionHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun currencyDao(): CurrencyDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hermescx_database.db"
                )
                    .addCallback(DatabaseCallback())
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    CoroutineScope(Dispatchers.IO).launch {
                        populateInitialData(database.currencyDao())
                    }
                }
            }

            private suspend fun populateInitialData(dao: CurrencyDao) {
                // Populate offline baseline rates with 0L so initial seed does not count as a live API refresh
                val initialRates = CurrencyCatalog.defaultUsdRates.map { (code, rate) ->
                    CurrencyRateEntity(
                        currencyCode = code,
                        rateToUsd = rate,
                        lastUpdatedMillis = 0L
                    )
                }
                dao.insertRates(initialRates)
            }
        }
    }
}
