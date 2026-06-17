package com.cryptoupi.settlement

import com.algorand.algosdk.abi.Method
import com.algorand.algosdk.builder.transaction.MethodCallTransactionBuilder
import com.algorand.algosdk.crypto.Address
import com.algorand.algosdk.transaction.AtomicTransactionComposer
import com.algorand.algosdk.transaction.SignedTransaction
import com.algorand.algosdk.transaction.Transaction
import com.algorand.algosdk.transaction.TxnSigner
import com.algorand.algosdk.v2.client.common.AlgodClient
import com.algorand.algosdk.v2.client.model.TransactionParametersResponse
import com.cryptoupi.protocol.SignedOfflineClaim
import java.math.BigInteger
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface OfflineTransactionSigner : TxnSigner {
    fun sign(transaction: Transaction): SignedTransaction

    override fun signTxnGroup(
        txns: Array<Transaction>,
        indexesToSign: IntArray,
    ): Array<SignedTransaction> {
        return indexesToSign.map { index -> sign(txns[index]) }.toTypedArray()
    }
}

interface SettlementService {
    suspend fun settleClaims(
        appId: Long,
        callerAddress: String,
        claims: List<SignedOfflineClaim>,
    ): SettlementResult

    suspend fun fetchOnChainNonce(appId: Long): Long?

    suspend fun fetchEscrowBalance(appId: Long): Long?
}

class DemoSettlementService : SettlementService {
    override suspend fun settleClaims(
        appId: Long,
        callerAddress: String,
        claims: List<SignedOfflineClaim>,
    ): SettlementResult {
        return SettlementResult(
            submittedTxIds = claims.map { claim -> "demo-${claim.claim.nonce}" },
            settledNonces = claims.map { claim -> claim.claim.nonce },
        )
    }

    override suspend fun fetchOnChainNonce(appId: Long): Long? = null

    override suspend fun fetchEscrowBalance(appId: Long): Long? = null
}

class AlgodSettlementService(
    private val algodClient: AlgodClient,
    private val transactionSigner: OfflineTransactionSigner,
) : SettlementService {
    override suspend fun settleClaims(
        appId: Long,
        callerAddress: String,
        claims: List<SignedOfflineClaim>,
    ): SettlementResult = withContext(Dispatchers.IO) {
        require(appId > 0L) { "Escrow app id must be positive" }

        if (claims.isEmpty()) {
            return@withContext SettlementResult(submittedTxIds = emptyList())
        }

        val caller = Address(callerAddress)
        val suggestedParams = algodClient.TransactionParams().execute().body()
        val submittedTxIds = mutableListOf<String>()
        val settledNonces = mutableListOf<Long>()
        val failedNonces = mutableListOf<Long>()

        claims.sortedBy { claim -> claim.claim.nonce }.forEach { signedClaim ->
            runCatching {
                submitClaim(
                    appId = appId,
                    caller = caller,
                    suggestedParams = suggestedParams,
                    signedClaim = signedClaim,
                )
            }.onSuccess { executeResult ->
                submittedTxIds += executeResult.txIDs.orEmpty()
                settledNonces += signedClaim.claim.nonce
            }.onFailure {
                failedNonces += signedClaim.claim.nonce
            }
        }

        SettlementResult(
            submittedTxIds = submittedTxIds,
            settledNonces = settledNonces,
            failedNonces = failedNonces,
        )
    }

    override suspend fun fetchOnChainNonce(appId: Long): Long? = withContext(Dispatchers.IO) {
        require(appId > 0L) { "Escrow app id must be positive" }

        val application = algodClient.GetApplicationByID(appId).execute().body()
        val globalState = application.params?.globalState.orEmpty()

        globalState.firstNotNullOfOrNull { entry ->
            val decodedKey = decodeStateKey(entry.key) ?: return@firstNotNullOfOrNull null
            if (decodedKey != currentNonceKey) {
                return@firstNotNullOfOrNull null
            }
            entry.value?.uint?.toLong()
        }
    }

    override suspend fun fetchEscrowBalance(appId: Long): Long? = withContext(Dispatchers.IO) {
        require(appId > 0L) { "Escrow app id must be positive" }

        val appAddress = Address.forApplication(appId)
        val account = algodClient.AccountInformation(appAddress).execute().body()
        val amount = account.amount ?: 0L
        val minBalance = account.minBalance ?: 0L
        maxOf(0L, amount - minBalance)
    }

    private fun submitClaim(
        appId: Long,
        caller: Address,
        suggestedParams: TransactionParametersResponse,
        signedClaim: SignedOfflineClaim,
    ): AtomicTransactionComposer.ExecuteResult {
        require(signedClaim.claim.appId == appId) {
            "Claim app id ${signedClaim.claim.appId} does not match configured app $appId"
        }

        val composer = AtomicTransactionComposer()
        val methodCall = MethodCallTransactionBuilder.Builder()
            .applicationId(appId)
            .method(settleClaimMethod)
            .methodArguments(
                listOf(
                    signedClaim.claim.payeeAddress.getBytes(),
                    BigInteger.valueOf(signedClaim.claim.amount),
                    BigInteger.valueOf(signedClaim.claim.nonce),
                    signedClaim.signature,
                ),
            )
            .sender(caller)
            .suggestedParams(suggestedParams)
            .flatFee(requiredFee(suggestedParams))
            .signer(transactionSigner)
            .build()

        composer.addMethodCall(methodCall)
        return composer.execute(algodClient, confirmationWaitRounds)
    }

    private fun decodeStateKey(encoded: String?): String? {
        if (encoded.isNullOrBlank()) return null
        return runCatching {
            String(Base64.getDecoder().decode(encoded), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun requiredFee(params: TransactionParametersResponse): Long {
        val baseFee = maxOf(params.minFee ?: 1_000L, params.fee ?: 1_000L)
        // pooledMinFees is 2L: 1 for the app call, 1 for the internal itxn payment
        return baseFee * pooledMinFees
    }

    companion object {
        private const val settleClaimSignature = "settle_claim(byte[],uint64,uint64,byte[])void"
        private val settleClaimMethod = Method(settleClaimSignature)
        private const val currentNonceKey = "current_nonce"
        private const val pooledMinFees = 2L
        private const val confirmationWaitRounds = 4
    }
}
