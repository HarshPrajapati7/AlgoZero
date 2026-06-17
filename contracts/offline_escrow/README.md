# Offline Escrow Contract

`contract.py` contains the Algorand Python escrow contract.

`protocol.py` is a pure-Python mirror of the off-chain claim format so mobile, backend, and tests can agree on the exact byte layout.

## Contract responsibilities

- record the escrow owner at create time
- accept grouped deposits into the app account
- verify a newer offline claim with `ed25519verify_bare`
- pay the payee through an inner payment
- allow the owner to reclaim leftover collateral

## Development notes

- The contract is written for the modern Algorand Python toolchain (`algorand-python` / Puya).
- The pure-Python tests do not compile the contract; they verify the claim encoding rules that the contract depends on.

