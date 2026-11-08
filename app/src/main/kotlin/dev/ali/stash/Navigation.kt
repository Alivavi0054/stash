package dev.ali.stash

import dev.ali.stash.ui.debug.WalletLogScreen
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay

@Composable
fun MainNavigation() {
    val backStack = rememberNavBackStack(WalletLog)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<WalletLog> { WalletLogScreen() }
        },
    )
}
