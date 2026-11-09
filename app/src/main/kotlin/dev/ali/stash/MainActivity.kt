package dev.ali.stash

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ali.stash.data.ThemeMode
import dev.ali.stash.notify.Notifier
import dev.ali.stash.ui.theme.StashTheme
import dev.ali.stash.ui.theme.paletteFor
import dev.ali.stash.ui.theme.useDarkTheme

class MainActivity : ComponentActivity() {
    /** Screen a notification asked to open ("payday", "review"); consumed by MainNavigation. */
    private val openTarget = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openTarget.value = intent?.getStringExtra(Notifier.EXTRA_OPEN)
        setContent {
            val settings by container.repository.settings.collectAsStateWithLifecycle(initialValue = null)
            val mode = settings?.themeMode ?: ThemeMode.SYSTEM
            val dark = useDarkTheme(mode, isSystemInDarkTheme())
            val palette = paletteFor(mode, isSystemInDarkTheme())
            LaunchedEffect(dark) {
                // Status and navigation bar icons must contrast with the app's own background, not the phone's mode.
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            StashTheme(palette) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MainNavigation(openTarget.value) { openTarget.value = null }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openTarget.value = intent.getStringExtra(Notifier.EXTRA_OPEN)
    }
}
