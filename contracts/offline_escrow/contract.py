from algopy import ARC4Contract, Account, Bytes, Global, Txn, UInt64, arc4, gtxn, itxn, op

CLAIM_DOMAIN = Bytes(b"ZCUPI001")
PAYEE_ADDRESS_LENGTH = UInt64(32)
SIGNATURE_LENGTH = UInt64(64)


class OfflineEscrow(ARC4Contract):
    """Collateralized escrow for settling offline-signed Algorand claims."""

    def __init__(self) -> None:
        self.owner = Account()
        self.current_nonce = UInt64(0)

    @arc4.abimethod(create="require")
    def create(self) -> None:
        self.owner = Txn.sender
        self.current_nonce = UInt64(0)

    @arc4.abimethod
    def fund_escrow(self, payment: gtxn.PaymentTransaction) -> None:
        assert payment.sender == self.owner, "Only the escrow owner can fund the contract"
        assert payment.receiver == Global.current_application_address, "Payment must target the app address"
        assert payment.amount > UInt64(0), "Escrow funding must be positive"

    @arc4.abimethod
    def settle_claim(
        self,
        payee_address: Bytes,
        amount: UInt64,
        nonce: UInt64,
        signature: Bytes,
    ) -> None:
        assert payee_address.length == PAYEE_ADDRESS_LENGTH, "Payee address must be 32 bytes"
        assert signature.length == SIGNATURE_LENGTH, "Signature must be 64 bytes"
        assert amount > UInt64(0), "Claim amount must be positive"
        assert nonce > self.current_nonce, "Nonce must advance"

        claim = op.concat(CLAIM_DOMAIN, Global.genesis_hash)
        claim = op.concat(claim, op.itob(Global.current_application_id.id))
        claim = op.concat(claim, payee_address)
        claim = op.concat(claim, op.itob(amount))
        claim = op.concat(claim, op.itob(nonce))

        assert op.ed25519verify_bare(claim, signature, self.owner.bytes), "Invalid offline claim signature"

        available_balance = (
            op.balance(Global.current_application_address)
            - op.min_balance(Global.current_application_address)
        )

        # Ensure the payee can cover the settlement fee if they are triggering it
        # or handle it via Global.min_txn_fee
        assert available_balance >= amount + Global.min_txn_fee, "Escrow balance exhausted (including fee)"

        self.current_nonce = nonce

        itxn.Payment(
            receiver=Account.from_bytes(payee_address),
            amount=amount,
            fee=Global.min_txn_fee,
        ).submit()

    @arc4.abimethod
    def reclaim_funds(self) -> None:
        assert Txn.sender == self.owner, "Only the owner can reclaim funds"

        available_balance = (
            op.balance(Global.current_application_address)
            - op.min_balance(Global.current_application_address)
        )
        assert available_balance > UInt64(0), "No reclaimable funds"

        itxn.Payment(
            receiver=self.owner,
            amount=available_balance,
            fee=0,
        ).submit()

