package com.cryptoupi.protocol

import java.math.BigDecimal
import java.math.RoundingMode

object AlgoAmountCodec {
    private val microAlgoScale = BigDecimal.valueOf(1_000_000L)

    fun parseAlgoToMicroAlgos(value: String): Long {
        val normalized = value.trim()
        require(normalized.isNotEmpty()) { "Amount is required" }

        val algoValue = normalized.toBigDecimal()
        require(algoValue > BigDecimal.ZERO) { "Amount must be positive" }

        val microAlgoValue = algoValue.multiply(microAlgoScale)
        require(microAlgoValue.stripTrailingZeros().scale() <= 0) {
            "Amount supports up to 6 decimal places"
        }

        return microAlgoValue.setScale(0, RoundingMode.UNNECESSARY).longValueExact()
    }

    fun formatMicroAlgos(value: Long): String {
        return BigDecimal.valueOf(value, 6).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    }
}

