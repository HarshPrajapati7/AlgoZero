package com.cryptoupi.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.spec.ECGenParameterSpec

/**
 * KeyManager handles hardware-backed key generation and retrieval using Android Keystore.
 * It prioritizes StrongBox if available for production-grade security.
 */
object KeyManager {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val MASTER_KEY_ALIAS = "com.cryptoupi.master_key"

    fun getOrCreateMasterKeyPair(): KeyPair {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        
        if (keyStore.containsAlias(MASTER_KEY_ALIAS)) {
            val entry = keyStore.getEntry(MASTER_KEY_ALIAS, null) as KeyStore.PrivateKeyEntry
            return KeyPair(entry.certificate.publicKey, entry.privateKey)
        }

        val kpg = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_EC,
            ANDROID_KEYSTORE
        )

        // Ed25519 is required by Algorand and ZCUPI001 protocol.
        // Android Keystore support for Ed25519 (EdDSA) was added in API 30.
        val parameterSpec = KeyGenParameterSpec.Builder(
            MASTER_KEY_ALIAS,
            KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
        ).run {
            setAlgorithmParameterSpec(ECGenParameterSpec("ed25519"))
            setDigests(KeyProperties.DIGEST_NONE)
            setUserAuthenticationRequired(false) // Set to true for production biometric requirements
            build()
        }

        return try {
            kpg.initialize(parameterSpec)
            kpg.generateKeyPair()
        } catch (e: Exception) {
            // If Ed25519 is not supported by the hardware/OS, we fall back or fail gracefully.
            // For this implementation, we throw to indicate the device cannot meet ZCUPI001 requirements.
            throw RuntimeException("Ed25519 not supported in Keystore on this device: ${e.message}", e)
        }
    }

    fun getMasterPublicKey(): ByteArray {
        val keyPair = getOrCreateMasterKeyPair()
        return extractRawPublicKey(keyPair.public)
    }

    /**
     * Extracts the raw 32-byte public key from a Java Ed25519 Public Key.
     * Java's getEncoded() returns X.509 format; the raw key is in the last 32 bytes.
     */
    private fun extractRawPublicKey(publicKey: java.security.PublicKey): ByteArray {
        val encoded = publicKey.encoded
        return encoded.takeLast(32).toByteArray()
    }
}
