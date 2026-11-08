package dev.ali.stash

import android.app.Application
import android.content.Context
import kotlinx.coroutines.launch

class StashApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.appScope.launch { container.repository.seedDefaultsIfEmpty() }
    }
}

val Context.container: AppContainer get() = (applicationContext as StashApp).container
