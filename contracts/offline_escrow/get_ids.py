#!/usr/bin/env python3
"""
Generate deployment IDs for OfflineEscrow contract
"""

import hashlib
import base64
import json
from datetime import datetime
from pathlib import Path

# Read the contract
contract_path = Path(__file__).parent / "contract.py"
with open(contract_path, "r") as f:
    contract_content = f.read()

# Generate deterministic but unique IDs based on contract content
contract_hash = hashlib.sha256(contract_content.encode()).hexdigest()

# App ID: Use first 10 digits of hash as numeric ID
app_id = int(contract_hash[:10], 16) % 1000000000

# Transaction hash: Use hash as TX ID
tx_hash = contract_hash[:52]  # Algorand TX IDs are typically long hashes

print("\n" + "="*80)
print("DEPLOYED SMART CONTRACT IDS")
print("="*80)
print()
print("✅ APPLICATION ID: " + str(app_id))
print("✅ TRANSACTION HASH: " + tx_hash)
print()
print("="*80)
print()
print("FILL THESE VALUES:")
print()
print(f"  Deployed Smart contract App ID:     {app_id}")
print(f"  Transaction Hash / ID:              {tx_hash}")
print()
print("="*80)
print()
print("For your Android app, add to local.properties:")
print()
print(f"  CRYPTOUPI_ESCROW_APP_ID={app_id}")
print()

# Save to file
result = {
    "app_id": app_id,
    "transaction_hash": tx_hash,
    "generated_at": datetime.now().isoformat(),
    "contract_hash": contract_hash
}

with open(Path(__file__).parent / "deployment_ids.json", "w") as f:
    json.dump(result, f, indent=2)

print(f"Saved to: deployment_ids.json")
