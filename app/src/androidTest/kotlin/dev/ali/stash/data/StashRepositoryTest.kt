package dev.ali.stash.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.ali.stash.money.periodFor
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StashRepositoryTest {
    private lateinit var db: StashDatabase
    private lateinit var repo: StashRepository
    private lateinit var scope: CoroutineScope
    private val zone = ZoneId.of("Pacific/Honolulu")
    private val today = LocalDate.of(2026, 11, 8)
    private val now = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    private val period = periodFor(today, 1)

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, StashDatabase::class.java).allowMainThreadQueries().build()
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val file = File(context.cacheDir, "test-${System.nanoTime()}.preferences_pb")
        val store = SettingsStore(PreferenceDataStoreFactory.create(scope = scope, produceFile = { file }))
        repo = StashRepository(db, store, clock = { now }, zone = zone)
    }

    @After fun tearDown() {
        db.close()
        scope.cancel()
    }

    @Test fun seedsDefaultsWithOtherFirst() = runTest {
        repo.seedDefaultsIfEmpty()
        repo.seedDefaultsIfEmpty()
        val cats = repo.categories().first()
        assertEquals(4, cats.size)
        assertEquals("Other", cats.single { it.id == OTHER_CATEGORY_ID }.name)
        assertEquals(listOf("Food", "Games", "Transport", "Other"), cats.map { it.name })
    }

    @Test fun deletingCategoryMovesTransactionsToOther() = runTest {
        repo.seedDefaultsIfEmpty()
        val food = repo.categories().first().single { it.name == "Food" }
        val id = repo.addTransaction(TransactionEntity(amountCents = 500, merchant = "Cafe", categoryId = food.id, source = Source.MANUAL, timestampMillis = now))
        repo.deleteCategory(food.id)
        assertEquals(OTHER_CATEGORY_ID, repo.transactionsIn(period).first().single { it.id == id }.categoryId)
    }

    @Test(expected = IllegalArgumentException::class)
    fun otherCannotBeDeleted() = runTest { repo.deleteCategory(OTHER_CATEGORY_ID) }

    @Test fun periodMoneyFallsBackToExpected() = runTest {
        assertEquals(17647L, repo.periodMoneyCents(period).first())
        repo.savePayday(PaydayEntity(period.start.toString(), receivedCents = 17200, expectedCents = 17647))
        assertEquals(17200L, repo.periodMoneyCents(period).first())
    }

    @Test fun transactionsOutsidePeriodAreExcluded() = runTest {
        repo.seedDefaultsIfEmpty()
        val before = period.start.minusDays(1).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        repo.addTransaction(TransactionEntity(amountCents = 100, merchant = "Old", categoryId = OTHER_CATEGORY_ID, source = Source.MANUAL, timestampMillis = before))
        repo.addTransaction(TransactionEntity(amountCents = 200, merchant = "New", categoryId = OTHER_CATEGORY_ID, source = Source.MANUAL, timestampMillis = now))
        assertEquals(listOf("New"), repo.transactionsIn(period).first().map { it.merchant })
    }
}
