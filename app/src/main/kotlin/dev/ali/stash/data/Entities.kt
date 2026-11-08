package dev.ali.stash.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

const val OTHER_CATEGORY_ID = 1L

enum class Source { WALLET, MANUAL }

enum class Currency { USD, AZN }

@Entity(tableName = "transactions", indices = [Index("timestampMillis"), Index("notificationKey")])
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountCents: Long,
    val merchant: String,
    val note: String = "",
    val categoryId: Long,
    val source: Source,
    val timestampMillis: Long,
    val notificationKey: String? = null,
    val needsReview: Boolean = false,
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emoji: String,
    val colorKey: String,
    val limitCents: Long,
    val sortOrder: Int,
)

@Entity(tableName = "shop_rules")
data class ShopRuleEntity(
    @PrimaryKey val merchantNormalized: String,
    val categoryId: Long,
)

@Entity(tableName = "paydays")
data class PaydayEntity(
    @PrimaryKey val periodStart: String,
    val receivedCents: Long,
    val expectedCents: Long,
)

@Entity(tableName = "jar_entries")
data class JarEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountMinor: Long,
    val currency: Currency,
    val dateMillis: Long,
    val note: String = "",
)

@Entity(tableName = "alerts_fired", primaryKeys = ["periodStart", "categoryId", "threshold"])
data class AlertFiredEntity(
    val periodStart: String,
    val categoryId: Long,
    val threshold: Int,
)
