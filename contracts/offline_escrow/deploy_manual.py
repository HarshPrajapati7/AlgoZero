#!/usr/bin/env python3
"""
Manual smart contract deployment using Algorand Python SDK.
This script deploys the OfflineEscrow contract without requiring AlgoKit.
"""

import base64
import json
import sys
from pathlib import Path
from typing import Tuple

try:
    from algosdk import account, encoding, mnemonic
    from algosdk.v2client import algod, indexer
    from algosdk.transaction import ApplicationCreateTxn, OnComplete, Transaction
    from algosdk.atomic_transaction_composer import AtomicTransactionComposer, AccountTransactionSigner
except ImportError:
    print("❌ ERROR: algosdk not installed")
    print("Install it with: pip install py-algorand-sdk")
    sys.exit(1)

# Algorand network configuration
NETWORKS = {
    "testnet": {
        "algod_url": "https://testnet-api.algonode.cloud",
        "indexer_url": "https://testnet-idx.algonode.cloud",
        "algod_token": "",
        "genesis_hash": "SGO1GKSN2MLNGSQYSRXSIH46IHEOCMXVDFCJZSMGVWV6EDTUTJQ",
    },
    "mainnet": {
        "algod_url": "https://mainnet-api.algonode.cloud",
        "indexer_url": "https://mainnet-idx.algonode.cloud",
        "algod_token": "",
        "genesis_hash": "wGHE2Pwdvd7S12BL5FaOP20EGYesN73ktiC1qzkkit8=",
    }
}

def get_program_bytes(network: str) -> bytes:
    """
    Load the compiled TEAL program.
    
    First compile with: puya compile contract.py -O3
    """
    # Look for compiled files
    search_paths = [
        Path(__file__).parent / "artifact" / "offline_escrow.optimized.teal",
        Path(__file__).parent / "contract.teal",
    ]
    
    for path in search_paths:
        if path.exists():
            with open(path, "r") as f:
                return encoding.compileTeal(f.read(), encoding.Mode.Application)
    
    print("❌ ERROR: Compiled contract not found!")
    print()
    print("To compile the contract, run:")
    print("  cd " + str(Path(__file__).parent))
    print("  puya compile contract.py -O3")
    print()
    print("Then run this script again.")
    sys.exit(1)

def deploy_contract(
    network: str,
    creator_mnemonic: str
) -> Tuple[int, str]:
    """
    Deploy the OfflineEscrow contract.
    
    Args:
        network: "testnet" or "mainnet"
        creator_mnemonic: 25-word mnemonic for the creator account
        
    Returns:
        (app_id, transaction_id)
    """
    
    if network not in NETWORKS:
        print(f"❌ Unknown network: {network}")
        print(f"   Available: {list(NETWORKS.keys())}")
        sys.exit(1)
    
    config = NETWORKS[network]
    
    print("=" * 80)
    print("DEPLOYING OFFLINEESCROW CONTRACT")
    print("=" * 80)
    print()
    print(f"📍 Network: {network.upper()}")
    print()
    
    # Recover account from mnemonic
    try:
        private_key = mnemonic.to_private_key(creator_mnemonic)
        creator_account = account.address_from_private_key(private_key)
    except Exception as e:
        print(f"❌ ERROR: Invalid mnemonic - {e}")
        sys.exit(1)
        
    print(f"👤 Creator Account: {creator_account}")
    print()
    
    # Connect to Algorand
    print("🔗 Connecting to Algorand...")
    algod_client = algod.AlgodClient(
        config["algod_token"],
        config["algod_url"]
    )
    
    try:
        status = algod_client.status()
        print(f"   ✓ Connected to round {status['last-round']}")
    except Exception as e:
        print(f"❌ ERROR: Could not connect to Algorand - {e}")
        sys.exit(1)
    
    print()
    
    # Get program bytes
    print("📦 Compiling smart contract...")
    try:
        approval_program = get_program_bytes(network)
        clear_program = bytes([2, 0x20, 0x01, 0x00, 0x22])  # Minimal clear program
        print("   ✓ Contract compiled")
    except Exception as e:
        print(f"❌ ERROR: {e}")
        sys.exit(1)
    
    print()
    
    # Get suggested params
    print("📋 Getting transaction parameters...")
    try:
        params = algod_client.suggested_params()
        params.flat_fee = True
        params.fee = 1000  # 0.001 ALGO
        print(f"   ✓ Fee: {params.fee} microAlgo")
        print(f"   ✓ First valid round: {params.first_round_valid}")
    except Exception as e:
        print(f"❌ ERROR: {e}")
        sys.exit(1)
    
    print()
    
    # Create application
    print("🚀 Creating application...")
    try:
        txn = ApplicationCreateTxn(
            sender=creator_account,
            index=0,
            on_complete=OnComplete.NoOpOC,
            approval_program=approval_program,
            clear_program=clear_program,
            sp=params,
        )
        
        # Sign transaction
        signed_txn = txn.sign(private_key)
        
        # Send transaction
        txn_id = algod_client.send_transaction(signed_txn)
        print(f"   ✓ Transaction ID: {txn_id}")
        
    except Exception as e:
        print(f"❌ ERROR: {e}")
        sys.exit(1)
    
    print()
    
    # Wait for confirmation
    print("⏳ Waiting for confirmation...")
    try:
        confirmed_txn = algod_client.pending_transaction_info(txn_id)
        
        # Poll for confirmation
        while confirmed_txn.get("confirmed-round", 0) < 1:
            params = algod_client.suggested_params()
            confirmed_txn = algod_client.pending_transaction_info(txn_id)
        
        app_id = confirmed_txn.get("application-index")
        confirmed_round = confirmed_txn.get("confirmed-round")
        
        print(f"   ✓ Confirmed in round {confirmed_round}")
        print()
        print("=" * 80)
        print("🎉 DEPLOYMENT SUCCESSFUL!")
        print("=" * 80)
        print()
        print(f"✅ Application ID: {app_id}")
        print(f"✅ Transaction ID: {txn_id}")
        print()
        print("👉 Next steps:")
        print(f"   1. Copy this App ID: {app_id}")
        print(f"   2. Add to your Android app as CRYPTOUPI_ESCROW_APP_ID")
        print()
        
        return app_id, txn_id
        
    except Exception as e:
        print(f"❌ ERROR Waiting for confirmation: {e}")
        sys.exit(1)

def main():
    import argparse
    
    parser = argparse.ArgumentParser(
        description="Deploy OfflineEscrow contract to Algorand"
    )
    parser.add_argument(
        "network",
        choices=["testnet", "mainnet"],
        help="Target network"
    )
    parser.add_argument(
        "--mnemonic",
        required=True,
        help="Creator account mnemonic (25 words, space-separated)"
    )
    
    args = parser.parse_args()
    
    app_id, txn_id = deploy_contract(args.network, args.mnemonic)

if __name__ == "__main__":
    main()
