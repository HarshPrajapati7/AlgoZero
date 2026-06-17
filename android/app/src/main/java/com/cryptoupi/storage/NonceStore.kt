package com.cryptoupi.storage

import android.content.Context
import kotlin.math.max

class NonceStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("cryptoupi_nonce_store", Context.MODE_PRIVATE)

    fun nextNonce(appId: Long, defaultStart: Long): Long {
        val fallback = max(1L, defaultStart)
        return max(preferences.getLong(key(appId), fallback), fallback)
    }

    fun markSent(appId: Long, usedNonce: Long) {
        val next = max(1L, usedNonce + 1L)
        preferences.edit().putLong(key(appId), next).apply()
    }

    fun syncAtLeast(appId: Long, candidateNextNonce: Long) {
        val current = nextNonce(appId, 1L)
        if (candidateNextNonce > current) {
            preferences.edit().putLong(key(appId), candidateNextNonce).apply()
        }
    }

    private fun key(appId: Long): String = "next_nonce_$appId"
}
