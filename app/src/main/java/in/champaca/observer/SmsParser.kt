package in.champaca.observer

object SmsParser {
    private val amountRegex = Regex(
        """(?:rs\.?|inr|\u20B9)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val utrPatterns = listOf(
        Regex("""\bUTR[:\s-]*([0-9A-Z]{8,22})\b""", RegexOption.IGNORE_CASE),
        Regex("""\bRRN[:\s-]*([0-9A-Z]{8,22})\b""", RegexOption.IGNORE_CASE),
        Regex("""\bRef(?:erence)?(?:\s*No\.?)?[:\s-]*([0-9A-Z]{8,22})\b""", RegexOption.IGNORE_CASE),
        Regex("""\b([0-9]{12})\b""")
    )

    private val creditWords = Regex(
        """credited|credit received|received|receipt|deposit(?:ed)?|money added|added to|payment received|successfully received|you got|has been received|is successful""",
        RegexOption.IGNORE_CASE
    )

    private val debitWords = Regex(
        """debited|debit|withdrawn|withdrawal|spent|paid to|sent to|transferred to|purchase|deducted""",
        RegexOption.IGNORE_CASE
    )

    data class Result(
        val amount: Double?,
        val utr: String?,
        val isCredit: Boolean
    )

    fun parse(body: String): Result {
        val amountMatch = amountRegex.find(body)
        val amount = amountMatch?.groupValues?.get(1)
            ?.replace(",", "")
            ?.toDoubleOrNull()

        val utr = utrPatterns.asSequence()
            .mapNotNull { it.find(body)?.groupValues?.get(1) }
            .firstOrNull()

        val creditCount = creditWords.findAll(body).count()
        val debitCount = debitWords.findAll(body).count()
        val isCredit = creditCount > 0 && creditCount >= debitCount

        return Result(amount, utr, isCredit)
    }

    fun looksLikePayment(body: String): Result? {
        val result = parse(body)
        if (result.amount == null || result.amount <= 0.0) return null
        if (!result.isCredit) return null
        return result
    }
}
