package dev.ali.stash

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import dev.ali.stash.notify.Notifier
import dev.ali.stash.ui.ask.AskScreen
import dev.ali.stash.ui.ask.AskViewModel
import dev.ali.stash.ui.debug.WalletLogScreen
import dev.ali.stash.ui.home.HomeScreen
import dev.ali.stash.ui.home.HomeViewModel
import dev.ali.stash.ui.jar.JarScreen
import dev.ali.stash.ui.jar.JarViewModel
import dev.ali.stash.ui.payday.PaydaySheet
import dev.ali.stash.ui.payday.PaydayViewModel
import dev.ali.stash.ui.review.ReviewScreen
import dev.ali.stash.ui.review.ReviewViewModel
import dev.ali.stash.ui.settings.SettingsScreen
import dev.ali.stash.ui.settings.SettingsViewModel
import dev.ali.stash.ui.setup.SetupScreen
import dev.ali.stash.ui.setup.SetupViewModel
import dev.ali.stash.ui.components.monochromeIfNothing
import dev.ali.stash.ui.theme.StashColors

@Composable
fun MainNavigation(openTarget: String? = null, onOpenHandled: () -> Unit = {}) {
    val container = LocalContext.current.container
    val settings by container.repository.settings.collectAsStateWithLifecycle(initialValue = null)
    val loaded = settings ?: return
    val backStack = rememberNavBackStack(if (loaded.setupDone) Home else Setup)

    LaunchedEffect(loaded.setupDone) {
        if (loaded.setupDone && backStack.lastOrNull() == Setup) {
            backStack.clear()
            backStack.add(Home)
        }
    }

    var paydayOpen by remember { mutableStateOf(false) }
    var askPrefill by remember { mutableStateOf<String?>(null) }
    var openAdd by remember { mutableStateOf(false) }
    var paydayNonce by remember { mutableIntStateOf(0) }
    LaunchedEffect(openTarget, loaded.setupDone) {
        if (openTarget == null || !loaded.setupDone) return@LaunchedEffect
        when (openTarget) {
            Notifier.OPEN_PAYDAY -> { paydayNonce++; paydayOpen = true }
            Notifier.OPEN_REVIEW -> backStack.add(Review)
            Notifier.OPEN_ADD -> { backStack.clear(); backStack.add(Home); openAdd = true }
            Notifier.OPEN_HOME -> { backStack.clear(); backStack.add(Home) }
        }
        onOpenHandled()
    }

    val current = backStack.lastOrNull()
    Scaffold(
        containerColor = StashColors.background,
        bottomBar = { if (current in tabKeys) StashBottomBar(current) { key -> backStack.clear(); backStack.add(key) } },
    ) { padding ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.padding(bottom = padding.calculateBottomPadding()),
            entryProvider = entryProvider {
                entry<Setup> { SetupScreen(viewModel { SetupViewModel(container.repository) }) }
                entry<Home> {
                    HomeScreen(
                        vm = viewModel { HomeViewModel(container.repository) },
                        repo = container.repository,
                        suggest = container.categorizer::categorize,
                        onReview = { backStack.add(Review) },
                        onPayday = { paydayNonce++; paydayOpen = true },
                        onFixLimits = { askPrefill = "fit my limits to my money"; backStack.clear(); backStack.add(Ask) },
                        startAdd = openAdd,
                        onStartAddHandled = { openAdd = false },
                    )
                }
                entry<Jar> { JarScreen(viewModel { JarViewModel(container.repository) }) }
                entry<Ask> { AskScreen(viewModel { AskViewModel(container.repository, container.categorizer, container.assistant) }, askPrefill) { askPrefill = null } }
                entry<Settings> {
                    SettingsScreen(
                        vm = viewModel { SettingsViewModel(container.repository) },
                        modelReady = container.assistant.isReady,
                        onWalletLog = { backStack.add(WalletLog) },
                    )
                }
                entry<Review> { ReviewScreen(viewModel { ReviewViewModel(container.repository) }, container.repository) }
                entry<WalletLog> { WalletLogScreen() }
            },
        )
    }
    if (paydayOpen) {
        PaydaySheet(viewModel(key = "payday-$paydayNonce") { PaydayViewModel(container.repository) }) { paydayOpen = false }
    }
}

@Composable
private fun StashBottomBar(current: NavKey?, onSelect: (NavKey) -> Unit) {
    NavigationBar(containerColor = StashColors.background) {
        listOf(Triple(Home, "Home", "🏠"), Triple(Jar, "Jar", "💻"), Triple(Ask, "Ask", "💬"), Triple(Settings, "Settings", "⚙️")).forEach { (key, label, emoji) ->
            NavigationBarItem(
                selected = current == key,
                onClick = { onSelect(key) },
                icon = { Text(emoji, style = MaterialTheme.typography.titleMedium, modifier = Modifier.monochromeIfNothing()) },
                label = { Text(if (StashColors.isNothing) label.uppercase() else label, style = MaterialTheme.typography.labelMedium, fontWeight = if (current == key) FontWeight.Medium else FontWeight.Normal) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = StashColors.ink,
                    selectedTextColor = StashColors.ink,
                    indicatorColor = if (StashColors.isNothing) StashColors.track else StashColors.family("sunflower").container,
                    unselectedIconColor = StashColors.muted,
                    unselectedTextColor = StashColors.muted,
                ),
            )
        }
    }
}

@Composable
private fun Placeholder(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(title) }
}
