package com.cryptoupi.crypto

import android.security.keystore.KeyProperties
import java.security.Signature
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer

/**
 * Unified interface for signing Algorand-compatible Ed25519 claims.
 */
object HardwareSigner {
    
    /**
     * Signs a claim using a Java PrivateKey (typically from Android Keystore).
     */
    fun sign(claim: ByteArray, privateKey: java.security.PrivateKey): ByteArray {
        val signature = Signature.getInstance("Ed25519")
        signature.initSign(privateKey)
        signature.update(claim)
        return signature.sign()
    }

    /**
     * Signs a claim using BouncyCastle parameters (typically from a mnemonic).
     */
    fun sign(claim: ByteArray, privateKey: Ed25519PrivateKeyParameters): ByteArray {
        val signer = Ed25519Signer()
        signer.init(true, privateKey)
        signer.update(claim, 0, claim.size)
        return signer.generateSignature()
    }
}
