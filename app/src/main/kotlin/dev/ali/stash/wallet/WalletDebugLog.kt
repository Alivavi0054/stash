package dev.ali.stash.wallet

import android.content.Context
import java.io.File

/** Milestone-0 recorder: one tab-separated line per Wallet notification, kept in app-private storage. */
object WalletDebugLog {
    const val FILE_NAME = "wallet_log.txt"

    fun format(pkg: String, title: String?, text: String?, bigText: String?, postedAt: Long): String =
        listOf(postedAt.toString(), pkg, title.orEmpty(), text.orEmpty(), bigText.orEmpty()).joinToString("\t") { escape(it) }

    fun append(context: Context, line: String) {
        file(context).appendText(line + "\n")
    }

    fun read(context: Context): String = file(context).takeIf { it.exists() }?.readText().orEmpty()

    private fun file(context: Context) = File(context.filesDir, FILE_NAME)

    private fun escape(s: String) = s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n")
}
