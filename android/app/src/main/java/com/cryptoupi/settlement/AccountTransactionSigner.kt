package com.cryptoupi.settlement

import com.algorand.algosdk.account.Account
import com.algorand.algosdk.transaction.SignedTransaction
import com.algorand.algosdk.transaction.Transaction

class AccountTransactionSigner(
    private val account: Account,
) : OfflineTransactionSigner {
    override fun sign(transaction: Transaction): SignedTransaction {
        return account.signTransaction(transaction)
    }
}

