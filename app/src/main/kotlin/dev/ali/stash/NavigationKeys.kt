package dev.ali.stash

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object Setup : NavKey
@Serializable data object Home : NavKey
@Serializable data object Jar : NavKey
@Serializable data object Ask : NavKey
@Serializable data object Settings : NavKey
@Serializable data object Review : NavKey
@Serializable data object WalletLog : NavKey

val tabKeys: List<NavKey> = listOf(Home, Jar, Ask, Settings)
