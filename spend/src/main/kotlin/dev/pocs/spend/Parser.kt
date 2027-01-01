package dev.pocs.spend

import java.math.BigDecimal

data class Spend(val currency: String, val value: BigDecimal, val description: String)

/** Generic rules, to be tightened once real HSBC, RAKBANK and Wio texts are available. */
object Parser {
    private const val CODES = "AED|Dhs?\\.?|USD|EUR|GBP|INR|SAR|QAR|OMR|KWD|BHD"
    private const val NUMBER = "\\d{1,3}(?:,\\d{3})+(?:\\.\\d{1,3})?|\\d+(?:\\.\\d{1,3})?"
    private val amount = Regex("(?i)(?<![a-z])(?:($CODES)\\s*($NUMBER)|($NUMBER)\\s*($CODES)(?![a-z]))")
    private val secret = Regex("(?i)\\b(otp|one[- ]time|verification code|passcode)\\b")
    private val notSpend = Regex(
        "(?i)\\b(declined|unsuccessful|failed|rejected|refund(ed)?|revers(ed|al)|credited|received|salary|deposit(ed)?|due)\\b"
    )
    private val spendWord = Regex(
        "(?i)\\b(spent|purchase[d]?|paid|payment|debited|charged|transaction|used|withdrawn|withdrawal|sent)\\b"
    )
    private val balanceLead = Regex("(?i)(balance|bal\\.?|limit)\\s*(is|of|:)?\\s*$")
    private val merchant = Regex(
        "(?i)\\b(?:at|to)\\s+(?!your\\b)(.+?)(?=\\s+(?:on|using|with|from|via)\\b|\\.(?:\\s|$)|[,;\\n]|$)"
    )

    private val labelledMerchant = Regex("(?im)^\\s*at\\s*:\\s*(.+)$")
    private val fromMerchant = Regex("(?i)\\bfrom\\s+(?!your\\b)(.+?)\\s+on\\s+\\d")

    /** True for one-time codes, which must never be stored. */
    fun isSecret(text: String) = secret.containsMatchIn(text)

    fun parse(text: String): Spend? {
        if (isSecret(text) || notSpend.containsMatchIn(text) || !spendWord.containsMatchIn(text)) return null
        val match = amount.findAll(text).firstOrNull {
            !balanceLead.containsMatchIn(text.substring(0, it.range.first))
        } ?: return null
        val (codeBefore, numberAfter, numberBefore, codeAfter) = match.destructured
        val code = codeBefore.ifEmpty { codeAfter }.uppercase().trimEnd('.')
        val value = BigDecimal(numberAfter.ifEmpty { numberBefore }.replace(",", ""))
        val description = (labelledMerchant.find(text)
            ?: fromMerchant.find(text, match.range.last + 1)
            ?: merchant.find(text, match.range.last + 1))?.groupValues?.get(1)?.trim()
            ?: text.replace('\n', ' ').take(80)
        return Spend(if (code.startsWith("DH")) "AED" else code, value, description)
    }

    private val accountNumber = Regex("(?i)((?:ending|card|a/c|account|x{2,}|\\*{2,})\\s*(?:no\\.?\\s*|with\\s+)?:?\\s*)\\d{3,}")
    private val longNumber = Regex("\\d{8,}")

    /** Hides card and account numbers before text leaves the app. */
    fun mask(text: String) = text.replace(accountNumber, "$1####").replace(longNumber, "####")

    private val banks = listOf("HSBC" to "hsbc", "RAKBANK" to "rakbank", "Wio" to "\\bwio\\b")

    fun bankIn(text: String): String? =
        banks.firstOrNull { Regex("(?i)${it.second}").containsMatchIn(text) }?.first
}
