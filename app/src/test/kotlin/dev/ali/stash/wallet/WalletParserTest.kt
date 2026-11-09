package dev.ali.stash.wallet

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * SYNTHETIC samples: the owner has no card in Google Wallet yet, so these are plausible shapes, not captured text.
 * Replace with real lines from wallet_log.txt after the first real tap and adjust the parser if needed.
 */
class WalletParserTest {
    private val wallet = WALLET_PACKAGES.first()
    private fun pay(cents: Long, merchant: String) = WalletResult.Payment(cents, merchant)

    @Test fun merchantInTitleAmountInText() {
        assertEquals(pay(520, "Bolt"), WalletParser.parse(wallet, "Bolt", "$5.20 with Visa •••• 1234", null))
    }

    @Test fun amountAndMerchantInTitle() {
        assertEquals(pay(1299, "Foodland"), WalletParser.parse(wallet, "$12.99 at Foodland", "Visa •••• 1234", null))
    }

    @Test fun sentenceStyle() {
        assertEquals(pay(899, "Target"), WalletParser.parse(wallet, "Google Wallet", "You paid $8.99 at Target", null))
        assertEquals(pay(450, "Starbucks"), WalletParser.parse("com.google.android.gms", "Google Pay", "Paid $4.50 to Starbucks", null))
    }

    @Test fun bigTextWins() {
        assertEquals(pay(1500, "McDonald's"), WalletParser.parse(wallet, "McDonald's", "$15", "$15.00 with Mastercard •••• 9876"))
    }

    @Test fun amountFormats() { // Review Focus 1
        assertEquals(pay(123450, "Apple"), WalletParser.parse(wallet, "Apple", "$1,234.50 with Visa", null))
        assertEquals(pay(500, "Bus"), WalletParser.parse(wallet, "Bus", "$5", null))
        assertEquals(pay(99, "Store"), WalletParser.parse(wallet, "Store", "$0.99", null))
    }

    @Test fun nonPaymentsAreNeverPayments() { // Review Focus 2
        listOf("Payment declined", "Refund", "Card added", "Your card is ready to use", "Your data isn't backed up").forEach {
            assertEquals(it, WalletResult.Ignored, WalletParser.parse(wallet, "Wallet", it, null))
        }
        assertEquals(WalletResult.Ignored, WalletParser.parse(wallet, "Bolt", "Payment declined · $5.20", null))
        assertEquals(WalletResult.Ignored, WalletParser.parse(wallet, "Refund from Target", "$8.99 refunded", null))
    }

    @Test fun amountWithoutMerchantIsUnreadable() {
        assertEquals(WalletResult.Unreadable, WalletParser.parse(wallet, "Google Wallet", "$5.20", null))
    }

    @Test fun otherPackagesIgnored() {
        assertEquals(WalletResult.Ignored, WalletParser.parse("com.whatsapp", "Bolt", "$5.20", null))
        assertEquals(WalletResult.Ignored, WalletParser.parse(DEBUG_PACKAGE, "Bolt", "$5.20", null))
    }

    @Test fun debugSourceOnlyWhenAllowed() {
        assertEquals(pay(520, "Bolt"), WalletParser.parse(DEBUG_PACKAGE, "Bolt", "$5.20", null, allowDebugSource = true))
    }
}
