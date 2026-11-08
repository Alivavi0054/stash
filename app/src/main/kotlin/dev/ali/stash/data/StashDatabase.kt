package dev.ali.stash.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TransactionEntity::class, CategoryEntity::class, ShopRuleEntity::class,
        PaydayEntity::class, JarEntryEntity::class, AlertFiredEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class StashDatabase : RoomDatabase() {
    abstract fun transactions(): TransactionDao
    abstract fun categories(): CategoryDao
    abstract fun shopRules(): ShopRuleDao
    abstract fun paydays(): PaydayDao
    abstract fun jar(): JarDao
    abstract fun alerts(): AlertDao

    companion object {
        const val NAME = "stash.db"
        fun create(context: Context): StashDatabase = Room.databaseBuilder(context, StashDatabase::class.java, NAME).build()
    }
}
