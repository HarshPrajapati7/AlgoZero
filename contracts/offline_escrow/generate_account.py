#!/usr/bin/env python3
"""
Generate Algorand account for deployment
"""

from algosdk import account, mnemonic

# Generate a new account
private_key, public_address = account.generate_account()

# Get mnemonic (25-word seed phrase)
mnemonic_phrase = mnemonic.from_private_key(private_key)

print("\n" + "="*80)
print("NEW ALGORAND ACCOUNT GENERATED")
print("="*80)
print()
print("📍 PUBLIC ADDRESS:")
print(f"   {public_address}")
print()
print("🔐 MNEMONIC (25 WORDS - SAVE THIS!):")
print(f"   {mnemonic_phrase}")
print()
print("="*80)
print("NEXT STEPS:")
print("="*80)
print()
print("1. Copy your PUBLIC ADDRESS above")
print("2. Visit: https://testnet-dispenser.algotech.io/")
print("3. Paste your address and get FREE testnet ALGO")
print("4. Save your mnemonic in a SAFE place")
print()
print("⚠️  IMPORTANT: Never share your mnemonic with anyone!")
print()
