package com.cryptoupi.ble

import org.json.JSONObject

data class BleReceiverProfile(
    val appName: String,
    val payeeAddress: String,
    val requestedAmountAlgo: String?,
)

data class BleReceiverCandidate(
    val address: String,
    val name: String?,
    val payeeAddress: String? = null,
    val requestedAmountAlgo: String? = null,
) {
    val displayName: String
        get() = when {
            !name.isNullOrBlank() -> name
            payeeAddress.isNullOrBlank() -> address
            else -> payeeAddress.take(14) + "..."
        }
}

data class BleTransmissionResult(
    val deviceAddress: String,
    val mtu: Int,
    val frameCount: Int,
)

object BleReceiverProfileCodec {
    fun encode(profile: BleReceiverProfile): ByteArray {
        return JSONObject()
            .put("appName", profile.appName)
            .put("payeeAddress", profile.payeeAddress)
            .put("requestedAmountAlgo", profile.requestedAmountAlgo ?: "")
            .toString()
            .encodeToByteArray()
    }

    fun decode(payload: ByteArray): BleReceiverProfile? {
        if (payload.isEmpty()) return null
        return runCatching {
            val json = JSONObject(payload.decodeToString())
            val appName = json.optString("appName").ifBlank { "AlgoZero" }
            val payeeAddress = json.optString("payeeAddress")
            if (payeeAddress.isBlank()) return@runCatching null
            BleReceiverProfile(
                appName = appName,
                payeeAddress = payeeAddress,
                requestedAmountAlgo = json.optString("requestedAmountAlgo").ifBlank { null },
            )
        }.getOrNull()
    }
}
