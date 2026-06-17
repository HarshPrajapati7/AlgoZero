from __future__ import annotations

from dataclasses import dataclass

CLAIM_DOMAIN = b"ZCUPI001"
GENESIS_HASH_LENGTH = 32
APP_ID_LENGTH = 8
ADDRESS_LENGTH = 32
UINT64_LENGTH = 8
SIGNATURE_LENGTH = 64
CLAIM_LENGTH = (
    len(CLAIM_DOMAIN)
    + GENESIS_HASH_LENGTH
    + APP_ID_LENGTH
    + ADDRESS_LENGTH
    + UINT64_LENGTH
    + UINT64_LENGTH
)
PACKET_LENGTH = CLAIM_LENGTH + SIGNATURE_LENGTH


@dataclass(frozen=True)
class OfflineClaim:
    app_id: int
    genesis_hash: bytes
    payee_address: bytes
    amount: int
    nonce: int
    raw_claim: bytes


@dataclass(frozen=True)
class SignedOfflineClaim:
    claim: OfflineClaim
    signature: bytes


def _encode_uint64(value: int) -> bytes:
    if value < 0 or value >= 1 << 64:
        raise ValueError("value must fit in uint64")
    return value.to_bytes(UINT64_LENGTH, byteorder="big", signed=False)


def _decode_uint64(raw: bytes) -> int:
    if len(raw) != UINT64_LENGTH:
        raise ValueError("encoded uint64 must be 8 bytes")
    return int.from_bytes(raw, byteorder="big", signed=False)


def build_claim(
    *,
    genesis_hash: bytes,
    app_id: int,
    payee_address: bytes,
    amount: int,
    nonce: int,
) -> bytes:
    if len(genesis_hash) != GENESIS_HASH_LENGTH:
        raise ValueError("genesis_hash must be 32 bytes")
    if len(payee_address) != ADDRESS_LENGTH:
        raise ValueError("payee_address must be 32 bytes")
    return b"".join(
        (
            CLAIM_DOMAIN,
            genesis_hash,
            _encode_uint64(app_id),
            payee_address,
            _encode_uint64(amount),
            _encode_uint64(nonce),
        )
    )


def parse_claim(raw_claim: bytes) -> OfflineClaim:
    if len(raw_claim) != CLAIM_LENGTH:
        raise ValueError(f"claim must be exactly {CLAIM_LENGTH} bytes")
    if raw_claim[: len(CLAIM_DOMAIN)] != CLAIM_DOMAIN:
        raise ValueError("unexpected claim domain")

    cursor = len(CLAIM_DOMAIN)
    genesis_hash = raw_claim[cursor : cursor + GENESIS_HASH_LENGTH]
    cursor += GENESIS_HASH_LENGTH
    app_id = _decode_uint64(raw_claim[cursor : cursor + APP_ID_LENGTH])
    cursor += APP_ID_LENGTH
    payee_address = raw_claim[cursor : cursor + ADDRESS_LENGTH]
    cursor += ADDRESS_LENGTH
    amount = _decode_uint64(raw_claim[cursor : cursor + UINT64_LENGTH])
    cursor += UINT64_LENGTH
    nonce = _decode_uint64(raw_claim[cursor : cursor + UINT64_LENGTH])

    return OfflineClaim(
        app_id=app_id,
        genesis_hash=genesis_hash,
        payee_address=payee_address,
        amount=amount,
        nonce=nonce,
        raw_claim=raw_claim,
    )


def encode_packet(raw_claim: bytes, signature: bytes) -> bytes:
    if len(raw_claim) != CLAIM_LENGTH:
        raise ValueError(f"claim must be exactly {CLAIM_LENGTH} bytes")
    if len(signature) != SIGNATURE_LENGTH:
        raise ValueError(f"signature must be exactly {SIGNATURE_LENGTH} bytes")
    return raw_claim + signature


def parse_packet(packet: bytes) -> SignedOfflineClaim:
    if len(packet) != PACKET_LENGTH:
        raise ValueError(f"packet must be exactly {PACKET_LENGTH} bytes")
    raw_claim = packet[:CLAIM_LENGTH]
    signature = packet[CLAIM_LENGTH:]
    return SignedOfflineClaim(claim=parse_claim(raw_claim), signature=signature)

