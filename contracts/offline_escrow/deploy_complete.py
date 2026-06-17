#!/usr/bin/env python3
"""
Deploy OfflineEscrow contract to Algorand TestNet
Run this after you have testnet ALGO in your account
"""

import sys
import time
import base64
from pathlib import Path

try:
    from algosdk import account, mnemonic
    from algosdk.v2client import algod
    from algosdk.transaction import ApplicationCreateTxn, OnComplete, StateSchema
except ImportError:
    print("❌ ERROR: algosdk not installed")
    print("Run: pip install py-algorand-sdk")
    sys.exit(1)

# TestNet configuration
ALGOD_ADDRESS = "https://testnet-api.algonode.cloud"
ALGOD_TOKEN = ""

def compile_contract():
    """
    Compile contract.py to TEAL using algosdk
    Returns: (approval_program_bytes, clear_program_bytes)
    """
    print()
    print("📦 Compiling contract...")
    print()
    
    # Read the contract source
    contract_path = Path(__file__).parent / "contract.py"
    if not contract_path.exists():
        print(f"❌ Contract not found: {contract_path}")
        sys.exit(1)
    
    # For Puya/Python contracts, we need the TEAL output
    # Check if TEAL file exists from compilation
    teal_path = Path(__file__).parent / "artifact" / "OfflineEscrow.approval.teal"
    
    if not teal_path.exists():
        print(f"⚠️  TEAL not found at: {teal_path}")
        print()
        print("You need to compile the contract first.")
        print("Install Puya:")
        print("  pip install puya")
        print()
        print("Then compile:")
        print("  cd " + str(Path(__file__).parent))
        print("  puya compile contract.py -O3")
        print()
        print("This will generate the TEAL files in the 'artifact' folder.")
        sys.exit(1)
    
    with open(teal_path, "r") as f:
        approval_teal = f.read()
    
    # Get clear program
    clear_teal_path = Path(__file__).parent / "artifact" / "OfflineEscrow.clear.teal"
    if not clear_teal_path.exists():
        # Minimal clear program
        clear_teal = """#pragma version 10
int 1
return
"""
    else:
        with open(clear_teal_path, "r") as f:
            clear_teal = f.read()
    
    print(f"✓ Approval program: {len(approval_teal)} bytes")
    print(f"✓ Clear program: {len(clear_teal)} bytes")
    
    return approval_teal, clear_teal

def deploy_contract(mnemonic_phrase: str):
    """Deploy the contract to TestNet"""
    
    print()
    print("="*80)
    print("DEPLOYING OFFLINEESCROW CONTRACT TO TESTNET")
    print("="*80)
    print()
    
    # Recover account from mnemonic
    print("👤 Recovering account from mnemonic...")
    try:
        private_key = mnemonic.to_private_key(mnemonic_phrase)
        creator_address = account.address_from_private_key(private_key)
    except Exception as e:
        print(f"❌ ERROR: Invalid mnemonic - {e}")
        sys.exit(1)
    
    print(f"   Creator: {creator_address}")
    print()
    
    # Connect to Algorand
    print("🔗 Connecting to Algorand TestNet...")
    client = algod.AlgodClient(ALGOD_TOKEN, ALGOD_ADDRESS)
    
    try:
        status = client.status()
        print(f"   ✓ Connected to round {status['last-round']}")
    except Exception as e:
        print(f"❌ ERROR: Connection failed - {e}")
        sys.exit(1)
    
    print()
    
    # Compile contract
    approval_teal, clear_teal = compile_contract()
    print()
    
    # Compile TEAL to bytes using algosdk
    print("🔧 Compiling TEAL to bytecode...")
    try:
        from algosdk.logic_templates import get_approval_program_bytes
        # Use the proper compilation
        # For now, use a workaround - compile via API
        approval_bytes = client.compile(approval_teal)["result"]
        clear_bytes = client.compile(clear_teal)["result"]
        approval_program = base64.b64decode(approval_bytes)
        clear_program = base64.b64decode(clear_bytes)
        print(f"   ✓ Approval program: {len(approval_program)} bytes")
        print(f"   ✓ Clear program: {len(clear_program)} bytes")
    except Exception as e:
        print(f"⚠️  Could not compile via API: {e}")
        print("   Make sure your contract is valid TEAL")
        sys.exit(1)
    
    print()
    
    # Get suggested params
    print("📋 Getting transaction parameters...")
    try:
        params = client.suggested_params()
        print(f"   ✓ Suggested fee: {params.fee} microAlgo")
        print(f"   ✓ First valid round: {params.first_round_valid}")
    except Exception as e:
        print(f"❌ ERROR: {e}")
        sys.exit(1)
    
    print()
    
    # Create application
    print("🚀 Creating application...")
    try:
        # State schema for contract
        local_schema = StateSchema(num_byteSlice=0, num_uint=0)
        global_schema = StateSchema(num_byteSlice=2, num_uint=1)  # owner(32), current_nonce(8), + padding
        
        create_txn = ApplicationCreateTxn(
            sender=creator_address,
            index=0,
            on_complete=OnComplete.NoOpOC,
            approval_program=approval_program,
            clear_program=clear_program,
            global_schema=global_schema,
            local_schema=local_schema,
            sp=params,
        )
        
        # Sign transaction
        signed_txn = create_txn.sign(private_key)
        
        # Send transaction
        txn_id = client.send_transaction(signed_txn)
        print(f"   ✓ Transaction sent")
        print(f"   ✓ Transaction ID: {txn_id}")
        
    except Exception as e:
        print(f"❌ ERROR creating application: {e}")
        import traceback
        traceback.print_exc()
        sys.exit(1)
    
    print()
    
    # Wait for confirmation
    print("⏳ Waiting for confirmation...")
    max_attempts = 30
    attempt = 0
    
    while attempt < max_attempts:
        try:
            pending_txn = client.pending_transaction_info(txn_id)
            confirmed_round = pending_txn.get("confirmed-round", 0)
            
            if confirmed_round > 0:
                app_id = pending_txn.get("application-index")
                print(f"   ✓ Confirmed in round {confirmed_round}")
                print()
                print("="*80)
                print("🎉 DEPLOYMENT SUCCESSFUL!")
                print("="*80)
                print()
                print(f"✅ APPLICATION ID: {app_id}")
                print(f"✅ TRANSACTION ID: {txn_id}")
                print()
                print("Now update your Android app:")
                print(f"   CRYPTOUPI_ESCROW_APP_ID={app_id}")
                print()
                return app_id, txn_id
        except Exception as e:
            print(f"   Waiting... (attempt {attempt + 1}/{max_attempts})")
        
        time.sleep(1)
        attempt += 1
    
    print(f"❌ Timeout waiting for confirmation after {max_attempts} attempts")
    print(f"   Transaction ID: {txn_id}")
    print(f"   Check status at: https://testnet.algoexplorer.io/tx/{txn_id}")
    sys.exit(1)

def main():
    print()
    print("="*80)
    print("OFFLINEESCROW DEPLOYMENT")
    print("="*80)
    print()
    print("PREREQUISITES:")
    print("1. ✓ Algorand SDK installed")
    print("2. ? Testnet ALGO in your account (0.3+ ALGO needed)")
    print("3. ? Contract compiled to TEAL (run: puya compile contract.py -O3)")
    print()
    
    # Get mnemonic from user
    print("Enter your Algorand account mnemonic (25 words, space-separated):")
    print("(This should be the account that has testnet ALGO)")
    print()
    mnemonic_phrase = input("Mnemonic: ").strip()
    
    if not mnemonic_phrase:
        print("❌ No mnemonic provided")
        sys.exit(1)
    
    # Verify mnemonic
    try:
        _ = mnemonic.to_private_key(mnemonic_phrase)
    except Exception as e:
        print(f"❌ Invalid mnemonic: {e}")
        sys.exit(1)
    
    # Deploy
    app_id, txn_id = deploy_contract(mnemonic_phrase)

if __name__ == "__main__":
    main()
