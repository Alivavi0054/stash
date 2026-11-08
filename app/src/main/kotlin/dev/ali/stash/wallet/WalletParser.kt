package dev.ali.stash.wallet

private val storeNumber = Regex("""\s+#?\d{2,}$|\s*#\d+$""")

/** Key for shop rules: lowercase, single spaces, no trailing store number ("STARBUCKS #1234" → "starbucks"). */
fun normalizeMerchant(raw: String): String =
    raw.trim().lowercase().replace(Regex("\\s+"), " ").replace(storeNumber, "").trim()
