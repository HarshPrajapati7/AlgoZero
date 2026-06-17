package com.cryptoupi.storage

import android.content.Context
import com.cryptoupi.protocol.OfflineClaimCodec
import com.cryptoupi.protocol.SignedOfflineClaim
import java.util.Base64

class PendingClaimStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "cryptoupi_pending_claim_store",
        Context.MODE_PRIVATE,
    )

    fun load(appId: Long): List<SignedOfflineClaim> {
        val encodedPackets = preferences.getStringSet(key(appId), emptySet()).orEmpty()
        return encodedPackets.mapNotNull(::decodePacket).sortedBy { claim -> claim.claim.nonce }
    }

    fun save(appId: Long, claims: List<SignedOfflineClaim>) {
        if (claims.isEmpty()) {
            clear(appId)
            return
        }

        val encodedPackets = claims
            .distinctBy { claim -> claim.claim.nonce }
            .sortedBy { claim -> claim.claim.nonce }
            .map(::encodePacket)
            .toSet()

        preferences.edit().putStringSet(key(appId), encodedPackets).apply()
    }

    fun clear(appId: Long) {
        preferences.edit().remove(key(appId)).apply()
    }

    private fun encodePacket(signedClaim: SignedOfflineClaim): String {
        val packet = OfflineClaimCodec.encodePacket(
            claim = signedClaim.claim.rawClaim,
            signature = signedClaim.signature,
        )
        return Base64.getEncoder().encodeToString(packet)
    }

    private fun decodePacket(encodedPacket: String): SignedOfflineClaim? {
        return runCatching {
            val packet = Base64.getDecoder().decode(encodedPacket)
            OfflineClaimCodec.parsePacket(packet)
        }.getOrNull()
    }

    private fun key(appId: Long): String = "pending_claims_$appId"
}
