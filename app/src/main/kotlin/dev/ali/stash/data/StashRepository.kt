package dev.ali.stash.data

import androidx.room.withTransaction
import dev.ali.stash.budget.AlertKey
import dev.ali.stash.money.Period
import dev.ali.stash.money.periodFor
import dev.ali.stash.money.qepikToUsdCents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** The only data entry point for UI, services and workers. JVM tests use an in-memory fake. */
interface StashData {
    val settings: Flow<Settings>
    suspend fun updateSettings(transform: (Settings) -> Settings)
    fun currentPeriod(): Flow<Period>
    fun today(): LocalDate
    fun now(): Long

    fun categories(): Flow<List<CategoryEntity>>
    suspend fun upsertCategory(c: CategoryEntity): Long
    suspend fun deleteCategory(id: Long)

    fun transactionsIn(period: Period): Flow<List<TransactionEntity>>
    fun needsReview(): Flow<List<TransactionEntity>>
    suspend fun transaction(id: Long): TransactionEntity?
    suspend fun addTransaction(t: TransactionEntity): Long
    suspend fun updateTransaction(t: TransactionEntity)
    suspend fun deleteTransaction(id: Long)
    suspend fun recentWalletTransactions(sinceMillis: Long): List<TransactionEntity>

    suspend fun shopRule(merchantNormalized: String): Long?
    suspend fun saveShopRule(merchantNormalized: String, categoryId: Long)

    fun payday(period: Period): Flow<PaydayEntity?>
    suspend fun savePayday(p: PaydayEntity)
    fun periodMoneyCents(period: Period): Flow<Long>

    fun jarEntries(): Flow<List<JarEntryEntity>>
    suspend fun addJarEntry(e: JarEntryEntity)

    suspend fun firedAlerts(period: Period): Set<AlertKey>
    suspend fun recordAlerts(period: Period, keys: List<AlertKey>)

    suspend fun seedDefaultsIfEmpty()
}

val DEFAULT_CATEGORIES = listOf(
    CategoryEntity(id = OTHER_CATEGORY_ID, name = "Other", emoji = "🛍", colorKey = "sky", limitCents = 3500, sortOrder = 3),
    CategoryEntity(name = "Food", emoji = "🍔", colorKey = "tomato", limitCents = 8800, sortOrder = 0),
    CategoryEntity(name = "Games", emoji = "🎮", colorKey = "sunflower", limitCents = 2900, sortOrder = 1),
    CategoryEntity(name = "Transport", emoji = "🚕", colorKey = "mint", limitCents = 2400, sortOrder = 2),
)

@OptIn(ExperimentalCoroutinesApi::class)
class StashRepository(
    private val db: StashDatabase,
    private val settingsStore: SettingsStore,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: ZoneId = ZoneId.systemDefault(),
) : StashData {
    override val settings: Flow<Settings> = settingsStore.settings

    override suspend fun updateSettings(transform: (Settings) -> Settings) = settingsStore.update(transform)

    override fun today(): LocalDate = Instant.ofEpochMilli(clock()).atZone(zone).toLocalDate()

    override fun now(): Long = clock()

    override fun currentPeriod(): Flow<Period> =
        settings.map { periodFor(today(), it.paydayDay) }.distinctUntilChanged()

    override fun categories() = db.categories().all()

    override suspend fun upsertCategory(c: CategoryEntity): Long =
        if (c.id == 0L) db.categories().insert(c) else c.id.also { db.categories().update(c) }

    override suspend fun deleteCategory(id: Long) {
        require(id != OTHER_CATEGORY_ID) { "Other cannot be deleted" }
        db.withTransaction {
            db.transactions().moveCategory(id, OTHER_CATEGORY_ID)
            db.shopRules().moveCategory(id, OTHER_CATEGORY_ID)
            db.categories().delete(id)
        }
    }

    override fun transactionsIn(period: Period) =
        db.transactions().between(startMillis(period.start), startMillis(period.endExclusive))

    override fun needsReview() = db.transactions().needsReview()
    override suspend fun transaction(id: Long) = db.transactions().byId(id)
    override suspend fun addTransaction(t: TransactionEntity) = db.transactions().insert(t)
    override suspend fun updateTransaction(t: TransactionEntity) = db.transactions().update(t)
    override suspend fun deleteTransaction(id: Long) = db.transactions().delete(id)
    override suspend fun recentWalletTransactions(sinceMillis: Long) = db.transactions().walletSince(sinceMillis)

    override suspend fun shopRule(merchantNormalized: String) = db.shopRules().categoryFor(merchantNormalized)
    override suspend fun saveShopRule(merchantNormalized: String, categoryId: Long) =
        db.shopRules().upsert(ShopRuleEntity(merchantNormalized, categoryId))

    override fun payday(period: Period) = db.paydays().forPeriod(period.start.toString())
    override suspend fun savePayday(p: PaydayEntity) = db.paydays().upsert(p)

    override fun periodMoneyCents(period: Period): Flow<Long> =
        combine(payday(period), settings) { p, s -> p?.receivedCents ?: qepikToUsdCents(s.monthlySentQepik, s.rateQepikPerUsd) }

    override fun jarEntries() = db.jar().all()
    override suspend fun addJarEntry(e: JarEntryEntity) {
        db.jar().insert(e)
    }

    override suspend fun firedAlerts(period: Period): Set<AlertKey> =
        db.alerts().forPeriod(period.start.toString()).map { AlertKey(it.categoryId, it.threshold) }.toSet()

    override suspend fun recordAlerts(period: Period, keys: List<AlertKey>) =
        db.alerts().insertAll(keys.map { AlertFiredEntity(period.start.toString(), it.categoryId, it.threshold) })

    override suspend fun seedDefaultsIfEmpty() {
        db.withTransaction {
            if (db.categories().count() == 0) DEFAULT_CATEGORIES.forEach { db.categories().insert(it) }
        }
    }

    private fun startMillis(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()
}
