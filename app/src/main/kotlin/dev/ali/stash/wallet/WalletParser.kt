package dev.ali.stash.wallet

/** Google Wallet took over payment notifications from Play services; listen to both. */
val WALLET_PACKAGES = listOf("com.google.android.apps.walletnfcrel", "com.google.android.gms")

/** `adb shell cmd notification post` posts as this package; accepted only in debug builds to simulate payments. */
const val DEBUG_PACKAGE = "com.android.shell"

sealed interface WalletResult {
    data class Payment(val amountCents: Long, val merchant: String) : WalletResult
    data object Ignored : WalletResult
    data object Unreadable : WalletResult
}

/**
 * Reads a payment notification. Handles several plausible shapes ("Bolt" / "$5.20 with Visa", "$12.99 at Foodland",
 * "You paid $8.99 at Target") because the exact Wallet wording isn't confirmed yet.
 */
object WalletParser {
    private val money = Regex("""\$\s?((?:\d{1,3}(?:,\d{3})+|\d+)(?:\.\d{1,2})?)""")
    private val negative = Regex("""\b(declin\w*|refund\w*|fail\w*|revers\w*|cancel\w*)\b""", RegexOption.IGNORE_CASE)
    private val atTo = Regex("""\b(?:at|to)\s+(.+)$""", RegexOption.IGNORE_CASE)
    private val cardTail = Regex("""\s+(?:with|using|on)\s+(?:visa|mastercard|amex|american express|discover|debit|credit|card).*$""", RegexOption.IGNORE_CASE)
    private val generic = setOf("google wallet", "google pay", "wallet", "payment", "purchase", "transaction", "new transaction")

    fun parse(pkg: String, title: String?, text: String?, bigText: String?, allowDebugSource: Boolean = false): WalletResult {
        if (pkg !in WALLET_PACKAGES && !(allowDebugSource && pkg == DEBUG_PACKAGE)) return WalletResult.Ignored
        val t = title.orEmpty().trim()
        val body = bigText?.takeIf { it.isNotBlank() }?.trim() ?: text.orEmpty().trim()
        if (negative.containsMatchIn("$t\n$body")) return WalletResult.Ignored
        val m = money.find(t) ?: money.find(body) ?: return WalletResult.Ignored
        val cents = m.groupValues[1].replace(",", "").let { v ->
            val (whole, frac) = (v.split('.') + "").let { it[0] to it[1] }
            whole.toLong() * 100 + frac.padEnd(2, '0').take(2).toLong()
        }
        if (cents <= 0) return WalletResult.Ignored
        val merchant = merchantNextToMoney(t) ?: merchantNextToMoney(body)
            ?: t.takeIf { it.isNotEmpty() && !money.containsMatchIn(it) && it.lowercase() !in generic }
        return merchant?.let { clean(it) }?.takeIf { it.isNotEmpty() }?.let { WalletResult.Payment(cents, it) } ?: WalletResult.Unreadable
    }

    private fun merchantNextToMoney(s: String): String? =
        if (money.containsMatchIn(s)) atTo.find(s)?.groupValues?.get(1) else null

    private fun clean(s: String) = s.replace(cardTail, "").trim().trimEnd('.', '!', ',', '·', '-').trim()
}

private val storeNumber = Regex("""\s+#?\d{2,}$|\s*#\d+$""")

/** Key for shop rules: lowercase, single spaces, no trailing store number ("STARBUCKS #1234" → "starbucks"). */
fun normalizeMerchant(raw: String): String =
    raw.trim().lowercase().replace(Regex("\\s+"), " ").replace(storeNumber, "").trim()
