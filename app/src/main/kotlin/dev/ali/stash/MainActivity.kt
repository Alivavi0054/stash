package dev.ali.stash

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import dev.ali.stash.notify.Notifier
import dev.ali.stash.ui.theme.StashTheme

class MainActivity : ComponentActivity() {
    /** Screen a notification asked to open ("payday", "review"); consumed by MainNavigation. */
    private val openTarget = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openTarget.value = intent?.getStringExtra(Notifier.EXTRA_OPEN)
        enableEdgeToEdge()
        setContent {
            StashTheme {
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
