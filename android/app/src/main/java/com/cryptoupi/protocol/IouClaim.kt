package com.cryptoupi.protocol

import com.algorand.algosdk.crypto.Address
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class OfflineClaim(
    val appId: Long,
    val genesisHash: ByteArray,
    val payeeAddress: Address,
    val amount: Long,
    val nonce: Long,
    val rawClaim: ByteArray,
)

data class SignedOfflineClaim(
    val claim: OfflineClaim,
    val signature: ByteArray,
)

object OfflineClaimCodec {
    val domain: ByteArray = "ZCUPI001".encodeToByteArray()
    const val genesisHashLength = 32
    const val appIdLength = 8
    const val addressLength = 32
    const val uint64Length = 8
    const val signatureLength = 64
    const val claimLength = 8 + genesisHashLength + appIdLength + addressLength + uint64Length + uint64Length
    const val packetLength = claimLength + signatureLength

    fun buildClaim(
        genesisHash: ByteArray,
        appId: Long,
        payeeAddress: Address,
        amount: Long,
        nonce: Long,
    ): ByteArray {
        require(genesisHash.size == genesisHashLength) { "Genesis hash must be 32 bytes" }
        require(appId >= 0) { "App id must be non-negative" }
        require(amount > 0) { "Amount must be positive" }
        require(nonce > 0) { "Nonce must be positive" }

        return ByteBuffer.allocate(claimLength)
            .order(ByteOrder.BIG_ENDIAN)
            .put(domain)
            .put(genesisHash)
            .putLong(appId)
            .put(payeeAddress.getBytes())
            .putLong(amount)
            .putLong(nonce)
            .array()
    }

    fun encodePacket(claim: ByteArray, signature: ByteArray): ByteArray {
        require(claim.size == claimLength) { "Claim must be $claimLength bytes" }
        require(signature.size == signatureLength) { "Signature must be $signatureLength bytes" }
        return ByteBuffer.allocate(packetLength)
            .put(claim)
            .put(signature)
            .array()
    }

    fun parsePacket(packet: ByteArray): SignedOfflineClaim {
        require(packet.size == packetLength) { "Packet must be $packetLength bytes" }
        val claimBytes = packet.copyOfRange(0, claimLength)
        val signature = packet.copyOfRange(claimLength, packetLength)
        return SignedOfflineClaim(claim = parseClaim(claimBytes), signature = signature)
    }

    fun parseClaim(claimBytes: ByteArray): OfflineClaim {
        require(claimBytes.size == claimLength) { "Claim must be $claimLength bytes" }
        require(claimBytes.copyOfRange(0, domain.size).contentEquals(domain)) { "Unexpected claim domain" }

        val buffer = ByteBuffer.wrap(claimBytes).order(ByteOrder.BIG_ENDIAN)
        val domainBuffer = ByteArray(domain.size)
        val genesisHash = ByteArray(genesisHashLength)
        val payeeBytes = ByteArray(addressLength)

        buffer.get(domainBuffer)
        buffer.get(genesisHash)
        val appId = buffer.long
        buffer.get(payeeBytes)
        val amount = buffer.long
        val nonce = buffer.long

        return OfflineClaim(
            appId = appId,
            genesisHash = genesisHash,
            payeeAddress = Address(payeeBytes),
            amount = amount,
            nonce = nonce,
            rawClaim = claimBytes,
        )
    }
}

