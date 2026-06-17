# Offline Claim Protocol

## Claim layout

The payer signs a fixed-length claim:

| Field | Bytes |
| --- | ---: |
| domain (`ZCUPI001`) | 8 |
| genesis hash | 32 |
| app id | 8 |
| payee address bytes | 32 |
| amount | 8 |
| nonce | 8 |

Total claim size: `96` bytes.

The BLE packet is:

| Field | Bytes |
| --- | ---: |
| raw claim | 96 |
| Ed25519 signature | 64 |

Total packet size: `160` bytes.

## Why `ed25519verify_bare`

The claim is a raw Ed25519 signature over a byte string that the mobile app builds itself. Algorand's `ed25519verify` opcode verifies a message with the TEAL program hash domain prefix baked in, so it is the wrong primitive for this protocol. The escrow uses `ed25519verify_bare`, which matches a plain Ed25519 signature.

## Why bind `genesis_hash` and `app_id`

The same owner key could otherwise replay a claim:

- against the wrong Algorand network
- against a second escrow app owned by the same account

By signing `domain || genesis_hash || app_id || payee || amount || nonce`, the claim only settles on the intended network and app.

## BLE framing

Most Android BLE links will not safely carry a `160` byte packet in one write, especially before MTU negotiation completes. The transport layer therefore:

1. prefixes the packet with a 4-byte total-length header
2. fragments the framed message into MTU-sized chunks
3. serializes writes so Android's GATT stack cannot reorder or silently drop them
4. reassembles on the payee side until the full packet is available

The receiver can locally verify the signature before queueing the claim for on-chain settlement.

## Settlement flow

1. Owner deploys the escrow app and funds it while online.
2. Offline payer signs a claim for `payee`, `amount`, and `nonce`.
3. Payee receives the BLE packet, decodes it, and verifies it locally.
4. Once back online, the payee calls `settle_claim(payee_address, amount, nonce, signature)`.
5. The app reconstructs the signed message and releases funds with an inner payment if the nonce is newer.

## Known economic limitation

This scaffold keeps the simple single-nonce escrow model from the original architecture. That means a malicious payer can still issue competing claims to different merchants while offline, and the first claim with the highest valid nonce that settles on-chain can invalidate older pending claims. The escrow removes repudiation risk but does not remove all asynchronous fraud risk.

## Fee note

The settlement transaction must pay enough outer fee to cover the app call plus its inner payment. The Android settlement builder therefore uses a flat fee of at least `2 * minFee`.
