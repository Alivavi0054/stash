package dev.ali.stash

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import dev.ali.stash.ai.Categorizer
import dev.ali.stash.ai.LiteRtAssistant
import dev.ali.stash.data.SettingsStore
import dev.ali.stash.notify.Notifier
import dev.ali.stash.wallet.WalletIngest
import dev.ali.stash.data.StashData
import dev.ali.stash.data.StashDatabase
import dev.ali.stash.data.StashRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val repository: StashData = StashRepository(StashDatabase.create(context), SettingsStore(context.settingsDataStore))
    val assistant = LiteRtAssistant(context.applicationContext)
    val categorizer = Categorizer(repository, assistant)
    val notifier = Notifier(context.applicationContext)
    val walletIngest = WalletIngest(repository, categorizer::categorize, notifier, allowDebugSource = BuildConfig.DEBUG)
}
