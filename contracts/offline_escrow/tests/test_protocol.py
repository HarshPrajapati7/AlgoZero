import os
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from protocol import (  # noqa: E402
    CLAIM_DOMAIN,
    CLAIM_LENGTH,
    PACKET_LENGTH,
    SIGNATURE_LENGTH,
    build_claim,
    encode_packet,
    parse_claim,
    parse_packet,
)


class ProtocolTests(unittest.TestCase):
    def test_build_claim_round_trip(self) -> None:
        genesis_hash = bytes(range(32))
        payee = bytes(range(32, 64))

        raw = build_claim(
            genesis_hash=genesis_hash,
            app_id=42,
            payee_address=payee,
            amount=1_250_000,
            nonce=7,
        )

        claim = parse_claim(raw)

        self.assertEqual(len(raw), CLAIM_LENGTH)
        self.assertEqual(raw[: len(CLAIM_DOMAIN)], CLAIM_DOMAIN)
        self.assertEqual(claim.genesis_hash, genesis_hash)
        self.assertEqual(claim.app_id, 42)
        self.assertEqual(claim.payee_address, payee)
        self.assertEqual(claim.amount, 1_250_000)
        self.assertEqual(claim.nonce, 7)

    def test_packet_round_trip(self) -> None:
        raw = build_claim(
            genesis_hash=os.urandom(32),
            app_id=999,
            payee_address=os.urandom(32),
            amount=123,
            nonce=2,
        )
        signature = b"\xAA" * SIGNATURE_LENGTH

        packet = encode_packet(raw, signature)
        parsed = parse_packet(packet)

        self.assertEqual(len(packet), PACKET_LENGTH)
        self.assertEqual(parsed.claim.raw_claim, raw)
        self.assertEqual(parsed.signature, signature)

    def test_invalid_lengths_raise(self) -> None:
        with self.assertRaises(ValueError):
            build_claim(
                genesis_hash=b"\x00" * 31,
                app_id=1,
                payee_address=b"\x11" * 32,
                amount=1,
                nonce=1,
            )

        with self.assertRaises(ValueError):
            parse_packet(b"\x00" * (PACKET_LENGTH - 1))


if __name__ == "__main__":
    unittest.main()
