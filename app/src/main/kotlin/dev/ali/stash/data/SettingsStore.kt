package dev.ali.stash.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK, NOTHING }

data class Settings(
    val rateQepikPerUsd: Long = 170,
    val paydayDay: Int = 1,
    val monthlySentQepik: Long = 30000,
    val monthlySavedQepik: Long = 20000,
    val goalMinor: Long = 150000,
    val goalCurrency: Currency = Currency.AZN,
    val setupDone: Boolean = false,
    val reminders: Set<String> = emptySet(),
    val lastWalletEventMillis: Long = 0,
    val lastPaydayNotifiedEpochDay: Long = 0,
    val lastRecapEpochDay: Long = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val checkInsOn: Boolean = true,
    /** Daily check-in times, minutes after midnight, sorted. */
    val checkInMinutes: List<Int> = listOf(750, 1200),
)

class SettingsStore(private val store: DataStore<Preferences>) {
    val settings: Flow<Settings> = store.data.map { it.toSettings() }

    suspend fun update(transform: (Settings) -> Settings) {
        store.edit { prefs ->
            val s = transform(prefs.toSettings())
            prefs[RATE] = s.rateQepikPerUsd
            prefs[PAYDAY] = s.paydayDay
            prefs[SENT] = s.monthlySentQepik
            prefs[SAVED] = s.monthlySavedQepik
            prefs[GOAL] = s.goalMinor
            prefs[GOAL_CURRENCY] = s.goalCurrency.name
            prefs[SETUP_DONE] = s.setupDone
            prefs[REMINDERS] = s.reminders
            prefs[LAST_WALLET] = s.lastWalletEventMillis
            prefs[LAST_PAYDAY_NOTIFIED] = s.lastPaydayNotifiedEpochDay
            prefs[LAST_RECAP] = s.lastRecapEpochDay
            prefs[THEME] = s.themeMode.name
            prefs[CHECKINS_ON] = s.checkInsOn
            prefs[CHECKIN_TIMES] = s.checkInMinutes.joinToString(",")
        }
    }

    private fun Preferences.toSettings(): Settings {
        val d = Settings()
        return Settings(
            rateQepikPerUsd = this[RATE] ?: d.rateQepikPerUsd,
            paydayDay = this[PAYDAY] ?: d.paydayDay,
            monthlySentQepik = this[SENT] ?: d.monthlySentQepik,
            monthlySavedQepik = this[SAVED] ?: d.monthlySavedQepik,
            goalMinor = this[GOAL] ?: d.goalMinor,
            goalCurrency = this[GOAL_CURRENCY]?.let { runCatching { Currency.valueOf(it) }.getOrNull() } ?: d.goalCurrency,
            setupDone = this[SETUP_DONE] ?: d.setupDone,
            reminders = this[REMINDERS] ?: d.reminders,
            lastWalletEventMillis = this[LAST_WALLET] ?: d.lastWalletEventMillis,
            lastPaydayNotifiedEpochDay = this[LAST_PAYDAY_NOTIFIED] ?: d.lastPaydayNotifiedEpochDay,
            lastRecapEpochDay = this[LAST_RECAP] ?: d.lastRecapEpochDay,
            themeMode = this[THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: d.themeMode,
            checkInsOn = this[CHECKINS_ON] ?: d.checkInsOn,
            checkInMinutes = this[CHECKIN_TIMES]?.split(",")?.mapNotNull { it.toIntOrNull() }?.takeIf { it.isNotEmpty() } ?: d.checkInMinutes,
        )
    }

    private companion object {
        val RATE = longPreferencesKey("rate_qepik_per_usd")
        val PAYDAY = intPreferencesKey("payday_day")
        val SENT = longPreferencesKey("monthly_sent_qepik")
        val SAVED = longPreferencesKey("monthly_saved_qepik")
        val GOAL = longPreferencesKey("goal_minor")
        val GOAL_CURRENCY = stringPreferencesKey("goal_currency")
        val SETUP_DONE = booleanPreferencesKey("setup_done")
        val REMINDERS = stringSetPreferencesKey("reminders")
        val LAST_WALLET = longPreferencesKey("last_wallet_event_millis")
        val LAST_PAYDAY_NOTIFIED = longPreferencesKey("last_payday_notified_epoch_day")
        val LAST_RECAP = longPreferencesKey("last_recap_epoch_day")
        val THEME = stringPreferencesKey("theme_mode")
        val CHECKINS_ON = booleanPreferencesKey("checkins_on")
        val CHECKIN_TIMES = stringPreferencesKey("checkin_minutes")
    }
}
