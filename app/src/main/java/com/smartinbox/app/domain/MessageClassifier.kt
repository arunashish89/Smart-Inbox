package com.smartinbox.app.domain

import com.smartinbox.app.data.model.MessageCategory
import java.util.regex.Pattern

/**
 * Rule-based message classifier heavily tuned for Indian SMS patterns
 * (banks, UPI, wallets, OTPs, promotions, spam).
 * Transparent and easy to extend.
 */
object MessageClassifier {

    // Expanded list of common Indian bank / NBFC / wallet sender IDs
    private val bankAndWalletSenders = listOf(
        // Major banks
        "hdfcbk", "hdfc", "icicib", "icici", "sbibank", "sbiinb", "sbi", "axisbk", "axis",
        "kotakb", "kotak", "yesbank", "yesbk", "indus", "indusind", "pnb", "pnbsms",
        "bobtxn", "bankofbaroda", "canarabank", "canara", "unionbank", "ubi", "idfcfirst",
        "idfc", "federal", "rblbank", "rbl", "scbank", "standardchartered", "hsbc",
        "citi", "deutsche", "dbsbank", "dbs", "aubank", "ausmall", "bandhan",
        "csbbank", "dhanbank", "equitas", "esaf", "fincare", "jkb", "karnataka",
        "karur", "mahabank", "punjabandsind", "southindian", "tmbank", "uco",
        "ujjivan", "yesbank",
        // Payment apps / wallets
        "paytm", "phonepe", "gpay", "googlepay", "amazonpay", "bhim", "upi",
        "mobikwik", "freecharge", "airtelmoney", "jio", "whatsapp", "cred",
        "slice", "uni", "lazypay", "simpl", "bajajfinserv", "bajaj",
        // Cards / other
        "amex", "diners", "rupay"
    )

    private val otpPatterns = listOf(
        Pattern.compile("\\b(otp|one[\\s-]?time[\\s-]?(password|pwd|code)|verification[\\s-]?code|security[\\s-]?code|auth(entication)?[\\s-]?code)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b\\d{4,8}\\b.*(otp|code|password|pwd|pin)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("(otp|code|password|pwd|pin).*\\b\\d{4,8}\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("do not share.*(otp|code|password)", Pattern.CASE_INSENSITIVE),
        Pattern.compile("valid for \\d+ min", Pattern.CASE_INSENSITIVE)
    )

    private val strongTransactionKeywords = listOf(
        "debited", "credited", "withdrawn", "deposited", "transferred",
        "payment of", "paid to", "received from", "spent on", "purchase of",
        "txn", "transaction", "imps", "neft", "rtgs", "upi ref", "upi-",
        "a/c", "ac ", "account xx", "card ending", "card xx",
        "avl bal", "available balance", "total bal", "ledger balance",
        "rs.", "inr ", "₹", "inr.", "rs "
    )

    private val promotionKeywords = listOf(
        "offer", "discount", "sale", "cashback", "coupon", "deal", "voucher",
        "free", "win ", "lucky draw", "congrat", "subscribe", "unsubscribe",
        "limited time", "hurry", "flat ", "% off", "buy now", "shop now",
        "exclusive", "promo", "reward points", "redeem", "mega sale",
        "festive", "diwali", "holi", "new year offer", "flash sale"
    )

    private val spamKeywords = listOf(
        "lottery", "prize money", "claim now", "urgent action required",
        "account will be blocked", "account suspended", "verify immediately",
        "click here to", "bit.ly", "tinyurl", "congratulations you have won",
        "inheritance", "nigerian", "kyc pending urgently", "your account is at risk",
        "update kyc immediately or", "legal action", "income tax refund claim"
    )

    // Amount extraction pattern (common Indian formats)
    private val amountPattern = Pattern.compile(
        "(?:rs\\.?|inr|₹)\\s*([\\d,]+(?:\\.\\d{1,2})?)|([\\d,]+(?:\\.\\d{1,2})?)\\s*(?:rs\\.?|inr|₹)",
        Pattern.CASE_INSENSITIVE
    )

    fun classify(address: String, body: String): MessageCategory {
        val lowerAddress = address.lowercase()
            .replace("+91", "")
            .replace("-", "")
            .replace(" ", "")
            .trim()
        val lowerBody = body.lowercase()

        // 1. OTP – highest priority
        if (isOtp(lowerBody)) {
            return MessageCategory.OTP
        }

        // 2. Clear spam signals
        if (containsAny(lowerBody, spamKeywords)) {
            return MessageCategory.SPAM
        }

        // 3. Strong transaction signals
        val isBankSender = isBankOrWalletSender(lowerAddress)
        val hasStrongTxnKeyword = containsAny(lowerBody, strongTransactionKeywords)
        val hasAmount = amountPattern.matcher(body).find()

        if (isBankSender || (hasStrongTxnKeyword && hasAmount) || 
            (hasStrongTxnKeyword && (lowerBody.contains("upi") || lowerBody.contains("imps") || lowerBody.contains("neft")))) {
            
            // Some bank messages are pure promotions
            if (containsAny(lowerBody, promotionKeywords) &&
                !containsAny(lowerBody, listOf("debited", "credited", "txn", "transaction", "paid", "received"))) {
                return MessageCategory.PROMOTION
            }
            return MessageCategory.TRANSACTION
        }

        // 4. Promotions
        if (containsAny(lowerBody, promotionKeywords)) {
            return MessageCategory.PROMOTION
        }

        // 5. Personal if it looks like a normal phone number conversation
        if (isPhoneNumber(lowerAddress)) {
            return MessageCategory.PERSONAL
        }

        return MessageCategory.UNKNOWN
    }

    private fun isOtp(body: String): Boolean {
        return otpPatterns.any { it.matcher(body).find() }
    }

    private fun isBankOrWalletSender(address: String): Boolean {
        return bankAndWalletSenders.any { address.contains(it) }
    }

    private fun containsAny(text: String, keywords: List<String>): Boolean {
        return keywords.any { text.contains(it) }
    }

    private fun isPhoneNumber(address: String): Boolean {
        val digits = address.filter { it.isDigit() }
        return digits.length in 8..15
    }

    /**
     * Extract structured transaction info when possible.
     */
    data class TransactionInfo(
        val amount: Double?,
        val isCredit: Boolean?,
        val merchantOrParty: String?,
        val balance: Double?,
        val rawHints: List<String>
    )

    fun extractTransactionInfo(body: String): TransactionInfo {
        val lower = body.lowercase()
        val hints = mutableListOf<String>()

        // Amount
        var amount: Double? = null
        val amountMatcher = amountPattern.matcher(body)
        if (amountMatcher.find()) {
            val raw = (amountMatcher.group(1) ?: amountMatcher.group(2) ?: "")
                .replace(",", "")
            amount = raw.toDoubleOrNull()
            if (amount != null) hints.add("Amount: ₹${"%.2f".format(amount)}")
        }

        // Credit or Debit
        val isCredit = when {
            lower.contains("credited") || lower.contains("received") || lower.contains("deposited") -> true
            lower.contains("debited") || lower.contains("spent") || lower.contains("paid") || lower.contains("withdrawn") -> false
            else -> null
        }

        // Try to pick a merchant / party name (very basic)
        var party: String? = null
        val toPattern = Pattern.compile("(?:to|from|at)\\s+([A-Za-z0-9 &]{3,30})", Pattern.CASE_INSENSITIVE)
        val toMatcher = toPattern.matcher(body)
        if (toMatcher.find()) {
            party = toMatcher.group(1)?.trim()
        }

        // Available balance
        var balance: Double? = null
        val balPattern = Pattern.compile(
            "(?:avl|available|total|ledger)?\\s*bal(?:ance)?[\\s:]*?(?:rs\\.?|inr|₹)?\\s*([\\d,]+(?:\\.\\d{1,2})?)",
            Pattern.CASE_INSENSITIVE
        )
        val balMatcher = balPattern.matcher(body)
        if (balMatcher.find()) {
            balance = balMatcher.group(1)?.replace(",", "")?.toDoubleOrNull()
            if (balance != null) hints.add("Balance: ₹${"%.2f".format(balance)}")
        }

        if (lower.contains("upi")) hints.add("UPI")
        if (lower.contains("imps")) hints.add("IMPS")
        if (lower.contains("neft")) hints.add("NEFT")

        return TransactionInfo(amount, isCredit, party, balance, hints)
    }
}
