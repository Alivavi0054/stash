package dev.ali.stash

import android.app.Application
import android.content.Context
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dev.ali.stash.widget.StashWidget
import dev.ali.stash.work.DailyWorker
import java.util.concurrent.TimeUnit
import dev.ali.stash.checkin.CheckInReceiver
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class StashApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.appScope.launch { container.repository.seedDefaultsIfEmpty() }
        container.notifier.createChannels()
        // Re-book the daily check-ins whenever they're switched on/off or their times change.
        container.appScope.launch {
            container.repository.settings.map { it.checkInsOn to it.checkInMinutes }.distinctUntilChanged().collect {
                CheckInReceiver.schedule(this@StashApp, container.repository.settings.first())
            }
        }
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            DailyWorker.NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<DailyWorker>(1, TimeUnit.DAYS).build(),
        )
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                container.appScope.launch { container.assistant.close() }
                container.appScope.launch { runCatching { StashWidget.refresh(this@StashApp) } }
            }
        })
    }
}

val Context.container: AppContainer get() = (applicationContext as StashApp).container
