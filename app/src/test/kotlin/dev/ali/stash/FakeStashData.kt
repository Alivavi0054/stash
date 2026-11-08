package dev.ali.stash

import dev.ali.stash.budget.AlertKey
import dev.ali.stash.data.CategoryEntity
import dev.ali.stash.data.DEFAULT_CATEGORIES
import dev.ali.stash.data.JarEntryEntity
import dev.ali.stash.data.OTHER_CATEGORY_ID
import dev.ali.stash.data.PaydayEntity
import dev.ali.stash.data.Settings
import dev.ali.stash.data.StashData
import dev.ali.stash.data.TransactionEntity
import dev.ali.stash.money.Period
import dev.ali.stash.money.periodFor
import dev.ali.stash.money.qepikToUsdCents
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory StashData for JVM tests. Dates use UTC; "today" is 2026-11-08 unless changed. */
class FakeStashData(var todayDate: LocalDate = LocalDate.of(2026, 11, 8)) : StashData {
    val settingsFlow = MutableStateFlow(Settings())
    val categoriesFlow = MutableStateFlow(DEFAULT_CATEGORIES.mapIndexed { i, c -> if (c.id == 0L) c.copy(id = i + 1L) else c })
    val txFlow = MutableStateFlow<List<TransactionEntity>>(emptyList())
    val jarFlow = MutableStateFlow<List<JarEntryEntity>>(emptyList())
    val paydays = MutableStateFlow<Map<String, PaydayEntity>>(emptyMap())
    val rules = mutableMapOf<String, Long>()
    val fired = mutableMapOf<String, MutableSet<AlertKey>>()
    var previousLeft: Long = 0
    private var nextId = 100L

    val settingsNow get() = settingsFlow.value
    val added get() = txFlow.value
    val jar get() = jarFlow.value

    override val settings: Flow<Settings> = settingsFlow
    override suspend fun updateSettings(transform: (Settings) -> Settings) = settingsFlow.update(transform)
    override fun currentPeriod(): Flow<Period> = settingsFlow.map { periodFor(todayDate, it.paydayDay) }
    override fun today(): LocalDate = todayDate
    override fun now(): Long = todayDate.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    override fun categories() = categoriesFlow.map { l -> l.sortedWith(compareBy({ it.sortOrder }, { it.id })) }
    override suspend fun upsertCategory(c: CategoryEntity): Long {
        val id = if (c.id == 0L) nextId++ else c.id
        categoriesFlow.update { l -> l.filterNot { it.id == id } + c.copy(id = id) }
        return id
    }
    override suspend fun deleteCategory(id: Long) {
        require(id != OTHER_CATEGORY_ID)
        txFlow.update { l -> l.map { if (it.categoryId == id) it.copy(categoryId = OTHER_CATEGORY_ID) else it } }
        categoriesFlow.update { l -> l.filterNot { it.id == id } }
    }

    private fun millis(d: LocalDate) = d.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
    override fun transactionsIn(period: Period) =
        txFlow.map { l -> l.filter { it.timestampMillis >= millis(period.start) && it.timestampMillis < millis(period.endExclusive) } }
    override fun needsReview() = txFlow.map { l -> l.filter { it.needsReview } }
    override suspend fun transaction(id: Long) = txFlow.value.firstOrNull { it.id == id }
    override suspend fun addTransaction(t: TransactionEntity): Long {
        val id = nextId++
        txFlow.update { it + t.copy(id = id) }
        return id
    }
    override suspend fun updateTransaction(t: TransactionEntity) = txFlow.update { l -> l.map { if (it.id == t.id) t else it } }
    override suspend fun deleteTransaction(id: Long) = txFlow.update { l -> l.filterNot { it.id == id } }
    override suspend fun recentWalletTransactions(sinceMillis: Long) =
        txFlow.value.filter { it.source == dev.ali.stash.data.Source.WALLET && it.timestampMillis >= sinceMillis }

    override suspend fun shopRule(merchantNormalized: String) = rules[merchantNormalized]
    override suspend fun saveShopRule(merchantNormalized: String, categoryId: Long) { rules[merchantNormalized] = categoryId }

    override fun payday(period: Period) = paydays.map { it[period.start.toString()] }
    override suspend fun savePayday(p: PaydayEntity) = paydays.update { it + (p.periodStart to p) }
    override fun periodMoneyCents(period: Period) =
        combine(payday(period), settingsFlow) { p, s -> p?.receivedCents ?: qepikToUsdCents(s.monthlySentQepik, s.rateQepikPerUsd) }

    override fun jarEntries() = jarFlow
    override suspend fun addJarEntry(e: JarEntryEntity) = jarFlow.update { it + e.copy(id = nextId++) }

    override suspend fun firedAlerts(period: Period): Set<AlertKey> = fired[period.start.toString()].orEmpty().toSet()
    override suspend fun recordAlerts(period: Period, keys: List<AlertKey>) {
        fired.getOrPut(period.start.toString()) { mutableSetOf() }.addAll(keys)
    }

    override suspend fun seedDefaultsIfEmpty() = Unit
}
