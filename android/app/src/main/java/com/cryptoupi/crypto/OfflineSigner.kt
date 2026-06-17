package com.cryptoupi.crypto

import com.algorand.algosdk.account.Account
import com.cryptoupi.protocol.OfflineClaimCodec
import com.cryptoupi.protocol.SignedOfflineClaim
import java.security.Signature
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer

interface OfflineClaimSigner {
    val publicKey: ByteArray

    fun signClaim(claim: ByteArray): ByteArray
}

class KeystoreOfflineClaimSigner : OfflineClaimSigner {
    private val keyPair = KeyManager.getOrCreateMasterKeyPair()
    override val publicKey: ByteArray = KeyManager.getMasterPublicKey()

    override fun signClaim(claim: ByteArray): ByteArray {
        return try {
            OfflineSigner.signClaim(claim = claim, privateKey = keyPair.private)
        } catch (e: Exception) {
            // Log or handle error, for now we re-throw with context
            throw RuntimeException("Keystore signing failed: ${e.message}", e)
        }
    }
}

class AccountOfflineClaimSigner(
    account: Account,
) : OfflineClaimSigner {
    private val privateKey = Ed25519PrivateKeyParameters(account.toSeed(), 0)

    override val publicKey: ByteArray = account.getClearTextPublicKey()

    override fun signClaim(claim: ByteArray): ByteArray {
        return OfflineSigner.signClaim(claim = claim, privateKey = privateKey)
    }
}

class MnemonicOfflineClaimSigner(
    mnemonic: String,
) : OfflineClaimSigner by AccountOfflineClaimSigner(Account(mnemonic))

object OfflineSigner {
    fun signClaim(claim: ByteArray, privateKey: java.security.PrivateKey): ByteArray {
        return HardwareSigner.sign(claim, privateKey)
    }

    fun signClaim(claim: ByteArray, privateKey: Ed25519PrivateKeyParameters): ByteArray {
        return HardwareSigner.sign(claim, privateKey)
    }

    fun encodePacket(claim: ByteArray, signature: ByteArray): ByteArray {
        return OfflineClaimCodec.encodePacket(claim = claim, signature = signature)
    }

    fun verifySignedClaim(signedClaim: SignedOfflineClaim, ownerPublicKey: ByteArray): Boolean {
        require(ownerPublicKey.size == 32) { "Owner public key must be 32 bytes" }

        val verifier = Ed25519Signer()
        verifier.init(false, Ed25519PublicKeyParameters(ownerPublicKey, 0))
        verifier.update(signedClaim.claim.rawClaim, 0, signedClaim.claim.rawClaim.size)
        return verifier.verifySignature(signedClaim.signature)
    }
}
