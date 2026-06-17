package com.cryptoupi.ble

import com.algorand.algosdk.crypto.Address
import com.cryptoupi.protocol.OfflineClaimCodec
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class BleProtocolSimulationTest {

    @Test
    fun testFullClaimExchangeSimulation() {
        // 1. Prepare a real SignedOfflineClaim
        val genesisHash = ByteArray(32) { 0x01.toByte() }
        val payee = Address("7ZUECA7H7LXLOMBTBNCZ6S66E6V7VDU3W3V2E77V2X2XS6YWH7V2L75V3E")
        val appId = 123456L
        val amount = 5_000_000L // 5 ALGO
        val nonce = 42L

        val rawClaim = OfflineClaimCodec.buildClaim(
            genesisHash = genesisHash,
            appId = appId,
            payeeAddress = payee,
            amount = amount,
            nonce = nonce
        )
        val dummySignature = ByteArray(64) { it.toByte() }
        val originalPacket = OfflineClaimCodec.encodePacket(rawClaim, dummySignature)

        // 2. Simulate BLE fragmentation (Sender)
        val mtu = 23 // Standard minimum MTU
        val frames = BleFrames.chunk(originalPacket, mtu)
        
        // Packet length (120) + prefix (4) = 124 bytes
        // Budget per frame = 23 - 3 = 20 bytes
        // 124 / 20 = 6.2 -> 7 frames
        assertEquals(7, frames.size)

        // 3. Simulate BLE accumulation (Receiver)
        val accumulator = PacketAccumulator()
        var reconstructedPacket: ByteArray? = null
        
        for (frame in frames) {
            reconstructedPacket = accumulator.append(frame)
        }

        // 4. Verify Reconstruction
        assertNotNull("Reconstructed packet should not be null", reconstructedPacket)
        assertArrayEquals("Reconstructed packet must match original", originalPacket, reconstructedPacket)

        // 5. Parse and Verify Protocol Logic
        val decoded = OfflineClaimCodec.parsePacket(reconstructedPacket!!)
        assertEquals(appId, decoded.claim.appId)
        assertEquals(amount, decoded.claim.amount)
        assertEquals(payee, decoded.claim.payeeAddress)
        assertArrayEquals(dummySignature, decoded.signature)
    }
}
