package com.cryptoupi.config

import com.algorand.algosdk.account.Account
import com.cryptoupi.BuildConfig
import java.util.Base64
import kotlin.math.max

data class AppConfig(
    val liveModeEnabled: Boolean,
    val algodUrl: String,
    val algodToken: String,
    val algodTokenHeader: String,
    val escrowAppId: Long,
    val settlementAccount: Account?,
    val payerAccount: Account?,
    val ownerPublicKey: ByteArray?,
    val genesisHash: ByteArray?,
    val defaultPayeeAddress: String,
    val defaultPaymentAlgo: String,
    val startingNonce: Long,
    val issues: List<String>,
) {
    val settlementAddress: String?
        get() = settlementAccount?.getAddress()?.toString()

    val liveSettlementConfigured: Boolean
        get() = liveModeEnabled && escrowAppId > 0 && algodUrl.isNotBlank() && settlementAccount != null

    val offlineSendingConfigured: Boolean
        get() = liveModeEnabled && escrowAppId > 0 && genesisHash?.size == 32 && payerAccount != null

    val claimVerificationConfigured: Boolean
        get() = ownerPublicKey?.size == 32

    val defaultNextNonce: Long
        get() = max(1L, startingNonce)
}

object AppConfigLoader {
    fun load(): AppConfig {
        val issues = mutableListOf<String>()

        val settlementAccount = accountFromMnemonic(BuildConfig.SETTLEMENT_MNEMONIC).also {
            if (BuildConfig.SETTLEMENT_MNEMONIC.isNotBlank() && it == null) {
                issues += "Settlement mnemonic is invalid"
            }
        }

        val payerAccount = accountFromMnemonic(BuildConfig.PAYER_MNEMONIC).also {
            if (BuildConfig.PAYER_MNEMONIC.isNotBlank() && it == null) {
                issues += "Payer mnemonic is invalid"
            }
        }

        val explicitOwnerPublicKey = decodeHex(BuildConfig.OWNER_PUBLIC_KEY_HEX).also {
            if (BuildConfig.OWNER_PUBLIC_KEY_HEX.isNotBlank() && it == null) {
                issues += "Owner public key hex is invalid"
            }
        }

        val ownerPublicKey = explicitOwnerPublicKey ?: payerAccount?.getClearTextPublicKey()
        if (ownerPublicKey != null && ownerPublicKey.size != 32) {
            issues += "Owner public key must be 32 bytes"
        }

        val genesisHash = decodeBase64(BuildConfig.GENESIS_HASH_B64).also {
            if (BuildConfig.GENESIS_HASH_B64.isNotBlank() && it == null) {
                issues += "Genesis hash must be valid Base64"
            }
            if (it != null && it.size != 32) {
                issues += "Genesis hash must decode to 32 bytes"
            }
        }

        if (BuildConfig.LIVE_MODE_ENABLED && BuildConfig.ESCROW_APP_ID <= 0L) {
            issues += "Escrow app id must be set for live mode"
        }

        return AppConfig(
            liveModeEnabled = BuildConfig.LIVE_MODE_ENABLED,
            algodUrl = BuildConfig.ALGOD_URL,
            algodToken = BuildConfig.ALGOD_TOKEN,
            algodTokenHeader = BuildConfig.ALGOD_TOKEN_HEADER,
            escrowAppId = BuildConfig.ESCROW_APP_ID,
            settlementAccount = settlementAccount,
            payerAccount = payerAccount,
            ownerPublicKey = ownerPublicKey,
            genesisHash = genesisHash,
            defaultPayeeAddress = BuildConfig.DEFAULT_PAYEE_ADDRESS,
            defaultPaymentAlgo = BuildConfig.DEFAULT_PAYMENT_ALGO,
            startingNonce = BuildConfig.STARTING_NONCE,
            issues = issues.toList(),
        )
    }

    private fun accountFromMnemonic(mnemonic: String): Account? {
        if (mnemonic.isBlank()) return null
        return runCatching { Account(mnemonic) }.getOrNull()
    }

    private fun decodeBase64(value: String): ByteArray? {
        if (value.isBlank()) return null
        return runCatching { Base64.getDecoder().decode(value) }.getOrNull()
    }

    private fun decodeHex(value: String): ByteArray? {
        val normalized = value.trim().removePrefix("0x").removePrefix("0X")
        if (normalized.isBlank() || normalized.length % 2 != 0) return null
        return runCatching {
            ByteArray(normalized.length / 2) { index ->
                normalized.substring(index * 2, index * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}

