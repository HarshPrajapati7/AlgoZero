package com.cryptoupi.ble

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Random

class BleFramingTest {

    @Test
    fun testSmallPacketSingleFrame() {
        val packet = byteArrayOf(1, 2, 3, 4, 5)
        val mtu = 23
        val frames = BleFrames.chunk(packet, mtu)

        // MTU 23 - 3 (ATT overhead) = 20 bytes budget.
        // Packet 5 bytes + 4 bytes length prefix = 9 bytes.
        // Should fit in one frame.
        assertEquals(1, frames.size)
        
        val accumulator = PacketAccumulator()
        val result = accumulator.append(frames[0])
        
        assertNotNull(result)
        assertArrayEquals(packet, result)
    }

    @Test
    fun testLargePacketMultipleFrames() {
        val packet = ByteArray(100) { it.toByte() }
        val mtu = 23 // 20 bytes budget per frame
        // 104 bytes total (4 length + 100 data)
        // 104 / 20 = 5.2 -> 6 frames
        val frames = BleFrames.chunk(packet, mtu)

        assertEquals(6, frames.size)

        val accumulator = PacketAccumulator()
        for (i in 0 until frames.size - 1) {
            assertNull("Frame $i should not complete the packet", accumulator.append(frames[i]))
        }
        
        val result = accumulator.append(frames.last())
        assertNotNull(result)
        assertArrayEquals(packet, result)
    }

    @Test
    fun testMinimumMtu() {
        val packet = ByteArray(10) { 0xA.toByte() }
        val mtu = 23
        val frames = BleFrames.chunk(packet, mtu)
        
        val accumulator = PacketAccumulator()
        var result: ByteArray? = null
        for (frame in frames) {
            result = accumulator.append(frame)
        }
        
        assertNotNull(result)
        assertArrayEquals(packet, result)
    }

    @Test
    fun testRandomPacketSizesAndMtus() {
        val random = Random(42)
        repeat(50) {
            val packetSize = random.nextInt(1024) + 1
            val packet = ByteArray(packetSize)
            random.nextBytes(packet)
            
            val mtu = random.nextInt(247 - 23 + 1) + 23
            
            val frames = BleFrames.chunk(packet, mtu)
            val accumulator = PacketAccumulator()
            
            var result: ByteArray? = null
            for (frame in frames) {
                result = accumulator.append(frame)
            }
            
            assertNotNull("Failed for size $packetSize and MTU $mtu", result)
            assertArrayEquals(packet, result)
        }
    }

    @Test
    fun testPartialAppends() {
        val packet = ByteArray(50) { it.toByte() }
        val frames = BleFrames.chunk(packet, 23)
        val accumulator = PacketAccumulator()

        // Feed bytes one by one to simulate worst-case fragmentation
        var result: ByteArray? = null
        val allBytes = frames.flatMap { it.toList() }.toByteArray()
        
        for (i in allBytes.indices) {
            result = accumulator.append(byteArrayOf(allBytes[i]))
            if (i < allBytes.size - 1) {
                assertNull(result)
            }
        }
        
        assertNotNull(result)
        assertArrayEquals(packet, result)
    }
}
