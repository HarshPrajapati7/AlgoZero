package com.cryptoupi.protocol

import com.algorand.algosdk.crypto.Address
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class IouClaimTest {
    @Test
    fun testClaimRoundTrip() {
        val genesisHash = ByteArray(32) { it.toByte() }
        val payee = Address(ByteArray(32) { (it + 32).toByte() })
        val appId = 42L
        val amount = 1_250_000L
        val nonce = 7L

        val raw = OfflineClaimCodec.buildClaim(
            genesisHash = genesisHash,
            appId = appId,
            payeeAddress = payee,
            amount = amount,
            nonce = nonce
        )

        val parsed = OfflineClaimCodec.parseClaim(raw)

        assertEquals(OfflineClaimCodec.claimLength, raw.size)
        assertArrayEquals(genesisHash, parsed.genesisHash)
        assertEquals(appId, parsed.appId)
        assertEquals(payee, parsed.payeeAddress)
        assertEquals(amount, parsed.amount)
        assertEquals(nonce, parsed.nonce)
    }

    @Test
    fun testPacketRoundTrip() {
        val raw = OfflineClaimCodec.buildClaim(
            genesisHash = ByteArray(32) { 1 },
            appId = 999,
            payeeAddress = Address(ByteArray(32) { 2 }),
            amount = 123,
            nonce = 2
        )
        val signature = ByteArray(64) { 0xAA.toByte() }

        val packet = OfflineClaimCodec.encodePacket(raw, signature)
        val parsed = OfflineClaimCodec.parsePacket(packet)

        assertEquals(OfflineClaimCodec.packetLength, packet.size)
        assertArrayEquals(raw, parsed.claim.rawClaim)
        assertArrayEquals(signature, parsed.signature)
    }
}
