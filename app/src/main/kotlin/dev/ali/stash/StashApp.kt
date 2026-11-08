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
import kotlinx.coroutines.launch

class StashApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.appScope.launch { container.repository.seedDefaultsIfEmpty() }
        container.notifier.createChannels()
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
