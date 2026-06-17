package com.cryptoupi.ble

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import kotlin.math.max

object BleFrames {
    private const val lengthPrefixBytes = 4
    private const val attWriteOverheadBytes = 3

    fun chunk(packet: ByteArray, negotiatedMtu: Int): List<ByteArray> {
        val payloadBudget = max(negotiatedMtu - attWriteOverheadBytes, lengthPrefixBytes + 1)
        val framed = ByteBuffer.allocate(lengthPrefixBytes + packet.size)
            .putInt(packet.size)
            .put(packet)
            .array()

        return framed.asList()
            .chunked(payloadBudget)
            .map { chunk -> ByteArray(chunk.size) { index -> chunk[index] } }
    }
}

class PacketAccumulator {
    private val buffer = ByteArrayOutputStream()
    private var expectedLength: Int? = null

    fun append(chunk: ByteArray): ByteArray? {
        buffer.write(chunk)
        val current = buffer.toByteArray()

        if (expectedLength == null && current.size >= 4) {
            expectedLength = ByteBuffer.wrap(current, 0, 4).int
        }

        val packetLength = expectedLength ?: return null
        val framedLength = packetLength + 4
        
        if (current.size < framedLength) {
            return null
        }

        val packet = current.copyOfRange(4, framedLength)
        
        // Handle potential extra bytes if chunks were concatenated
        val remaining = if (current.size > framedLength) current.copyOfRange(framedLength, current.size) else null
        reset()
        if (remaining != null) {
            buffer.write(remaining)
        }

        return packet
    }

    fun reset() {
        buffer.reset()
        expectedLength = null
    }
}
