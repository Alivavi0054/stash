package dev.ali.stash.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE timestampMillis >= :from AND timestampMillis < :until ORDER BY timestampMillis DESC")
    fun between(from: Long, until: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE needsReview = 1 ORDER BY timestampMillis DESC")
    fun needsReview(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE source = 'WALLET' AND timestampMillis >= :since")
    suspend fun walletSince(since: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun byId(id: Long): TransactionEntity?

    @Insert suspend fun insert(t: TransactionEntity): Long
    @Update suspend fun update(t: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE transactions SET categoryId = :to WHERE categoryId = :from")
    suspend fun moveCategory(from: Long, to: Long)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder, id")
    fun all(): Flow<List<CategoryEntity>>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert suspend fun insert(c: CategoryEntity): Long
    @Update suspend fun update(c: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface ShopRuleDao {
    @Query("SELECT categoryId FROM shop_rules WHERE merchantNormalized = :merchant")
    suspend fun categoryFor(merchant: String): Long?

    @Upsert suspend fun upsert(rule: ShopRuleEntity)

    @Query("UPDATE shop_rules SET categoryId = :to WHERE categoryId = :from")
    suspend fun moveCategory(from: Long, to: Long)
}

@Dao
interface PaydayDao {
    @Query("SELECT * FROM paydays WHERE periodStart = :periodStart")
    fun forPeriod(periodStart: String): Flow<PaydayEntity?>

    @Upsert suspend fun upsert(p: PaydayEntity)
}

@Dao
interface JarDao {
    @Query("SELECT * FROM jar_entries ORDER BY dateMillis DESC")
    fun all(): Flow<List<JarEntryEntity>>

    @Insert suspend fun insert(e: JarEntryEntity): Long
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM alerts_fired WHERE periodStart = :periodStart")
    suspend fun forPeriod(periodStart: String): List<AlertFiredEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(alerts: List<AlertFiredEntity>)
}
