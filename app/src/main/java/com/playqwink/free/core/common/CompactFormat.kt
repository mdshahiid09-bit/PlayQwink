package com.playqwink.free.core.common

import java.text.DecimalFormat
import java.util.Locale

object CompactFormat {
    private val oneDecimal = DecimalFormat("0.#")
    private val twoDecimals = DecimalFormat("0.00")

    fun coins(value: Long): String {
        val abs = kotlin.math.abs(value)
        val sign = if (value < 0) "-" else ""
        return when {
            abs >= 1_000_000_000L -> "$sign${oneDecimal.format(abs / 1_000_000_000.0)}B"
            abs >= 1_000_000L -> "$sign${oneDecimal.format(abs / 1_000_000.0)}M"
            abs >= 1_000L -> "$sign${oneDecimal.format(abs / 1_000.0)}K"
            else -> value.toString()
        }
    }

    fun coinsExact(value: Long): String = String.format(Locale.US, "%,d", value)

    fun inr(coins: Long, coinsPerInr: Double): String {
        val safeRate = if (coinsPerInr <= 0.0) 100.0 else coinsPerInr
        val amount = coins.toDouble() / safeRate
        return "₹${twoDecimals.format(amount)}"
    }

    fun inrAmount(amount: Double): String = "₹${twoDecimals.format(amount)}"

    fun maskUpi(upi: String): String {
        val parts = upi.split("@")
        if (parts.size != 2) return upi
        val local = parts[0]
        val masked = if (local.length <= 3) "***" else "${local.take(2)}***${local.takeLast(1)}"
        return "$masked@${parts[1]}"
    }

    fun maskAccount(account: String): String {
        if (account.length <= 4) return "****"
        return "****${account.takeLast(4)}"
    }
}
