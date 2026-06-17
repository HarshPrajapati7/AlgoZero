package com.cryptoupi.settlement

import com.algorand.algosdk.v2.client.common.AlgodClient
import com.cryptoupi.config.AppConfig
import java.net.URI

object AlgodClientFactory {
    fun create(config: AppConfig): AlgodClient? {
        if (config.algodUrl.isBlank()) return null
        val endpoint = parseEndpoint(config.algodUrl) ?: return null
        return AlgodClient(
            endpoint.host,
            endpoint.port,
            config.algodToken,
            config.algodTokenHeader.ifBlank { "X-Algo-API-Token" },
        )
    }

    private fun parseEndpoint(rawUrl: String): Endpoint? {
        val preparedUrl = if ("://" in rawUrl) rawUrl else "https://$rawUrl"
        val uri = runCatching { URI(preparedUrl) }.getOrNull() ?: return null
        val scheme = uri.scheme ?: "https"
        val hostName = uri.host ?: return null
        val port = when {
            uri.port != -1 -> uri.port
            scheme.equals("https", ignoreCase = true) -> 443
            else -> 80
        }
        return Endpoint(host = "$scheme://$hostName", port = port)
    }

    private data class Endpoint(
        val host: String,
        val port: Int,
    )
}
