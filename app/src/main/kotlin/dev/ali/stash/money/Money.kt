package dev.ali.stash.money

import java.util.Locale
import kotlin.math.abs

/** Money is always Long minor units: USD cents and AZN qəpik. Rate is qəpik per USD (170 = 1.70 ₼). */
fun usdToQepik(cents: Long, rate: Long): Long = (cents * rate + 50) / 100

fun qepikToUsdCents(qepik: Long, rate: Long): Long = (qepik * 100 + rate / 2) / rate

fun formatUsd(cents: Long): String = (if (cents < 0) "-" else "") + "$" + plain(abs(cents))

fun formatAzn(qepik: Long): String = (if (qepik < 0) "-" else "") + plain(abs(qepik)) + " ₼"

private fun plain(minor: Long): String {
    val whole = String.format(Locale.US, "%,d", minor / 100)
    val frac = minor % 100
    return if (frac == 0L) whole else whole + "." + frac.toString().padStart(2, '0')
}

data class AmountInput(val amountCents: Long, val note: String)

private val amountRegex = Regex("""(-)?\$?(\d{1,3}(?:,\d{3})+|\d+)(?:\.(\d+))?""")

/** Parses "12 lunch", "lunch $12.50", "1,234.50 tv". Null when there is no positive amount with at most 2 decimals. */
fun parseAmountInput(text: String): AmountInput? {
    val m = amountRegex.find(text) ?: return null
    if (m.groupValues[1].isNotEmpty()) return null
    val decimals = m.groupValues[3]
    if (decimals.length > 2) return null
    val cents = m.groupValues[2].replace(",", "").toLong() * 100 + decimals.padEnd(2, '0').toLong()
    if (cents <= 0) return null
    val note = text.removeRange(m.range).trim().replace(Regex("\\s+"), " ")
    return AmountInput(cents, note)
}

private val plainRegex = Regex("""(\d{1,3}(?:,\d{3})+|\d+)(?:\.(\d{1,2}))?""")

/** A form field holding only a non-negative amount ("88", "12.5", "1,500"). Returns minor units, or null. */
fun parsePlainAmount(text: String): Long? {
    val m = plainRegex.matchEntire(text.trim()) ?: return null
    return m.groupValues[1].replace(",", "").toLong() * 100 + m.groupValues[2].padEnd(2, '0').toLong()
}

/** Field text for an amount: "88", "12.50". Inverse of parsePlainAmount. */
fun formatPlain(minor: Long): String = if (minor % 100 == 0L) (minor / 100).toString() else "%d.%02d".format(minor / 100, minor % 100)
