package com.cryptoupi.settlement

data class SettlementResult(
    val submittedTxIds: List<String>,
    val settledNonces: List<Long> = emptyList(),
    val failedNonces: List<Long> = emptyList(),
)
