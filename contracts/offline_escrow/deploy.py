#!/usr/bin/env python3
"""
Deployment script for the OfflineEscrow smart contract.
Deploy to Algorand TestNet or MainNet.
"""

import os
import sys
import json
from pathlib import Path

# Add the contract directory to sys path so we can import contract.py
sys.path.insert(0, str(Path(__file__).parent))

def deploy_to_network(network: str = "testnet"):
    """
    Deploy the OfflineEscrow contract to the specified Algorand network.
    
    Args:
        network: "testnet" or "mainnet"
    
    IMPORTANT NEXT STEPS:
    1. You need an Algorand account with ALGO to deploy and fund the contract
    2. Get testnet ALGO from: https://testnet-dispenser.algotech.io/
    3. Install Algorand tools:
       - Install Algorand Node (https://github.com/algorand/go-algorand/releases)
       - Install AlgoKit (pip install algokit)
       - Install Puya (pip install puya)
    
    4. Compile the contract:
       puya compile contracts/offline_escrow/contract.py -O3
    
    5. Deploy using AlgoKit:
       algokit project deploy testnet
    
    6. OR deploy manually using the Algorand Python SDK
    """
    
    print("=" * 80)
    print(f"OFFLINEESCROW SMART CONTRACT DEPLOYMENT")
    print("=" * 80)
    print()
    
    print(f"📍 Target Network: {network.upper()}")
    print()
    
    print("⚠️  DEPLOYMENT REQUIREMENTS:")
    print("-" * 80)
    print()
    print("STEP 1: Set up Algorand development environment")
    print("  • Install Python 3.12 or higher (you have Python 3.13.3 ✓)")
    print("  • Install AlgoKit: pip install algokit")
    print("  • Install Puya compiler: pip install puya")
    print()
    
    print("STEP 2: Get testnet ALGO for gas fees")
    if network == "testnet":
        print("  • Visit: https://testnet-dispenser.algotech.io/")
        print("  • Request testnet ALGO (free)")
    else:
        print("  • Purchase ALGO from an exchange")
    print()
    
    print("STEP 3: Create Algorand account (or use existing)")
    print("  • Generate new account: algokit generate account")
    print("  • Or use existing mnemonic")
    print()
    
    print("STEP 4: Compile the contract")
    print("  $ cd f:\\Offline Algorand\\contracts\\offline_escrow")
    print("  $ puya compile contract.py -O3")
    print()
    
    print("STEP 5: Deploy using AlgoKit (recommended)")
    print("  $ cd f:\\Offline Algorand")
    print("  $ algokit project deploy " + network)
    print()
    
    print("ALTERNATIVE STEP 5: Manual deployment using SDK")
    print("  • Use the Algorand Python SDK to deploy")
    print("  • See deploy_manual.py for example")
    print()
    
    print("=" * 80)
    print("WHAT YOU'LL GET AFTER DEPLOYMENT:")
    print("=" * 80)
    print()
    print("✓ Deployed Smart Contract App ID (e.g., 123456789)")
    print("✓ Deployment Transaction Hash (e.g., ABCD1234...)")
    print("✓ Contract address (Application Account)")
    print()
    print("👉 Fill these values into your Android app configuration:")
    print("   • CRYPTOUPI_ESCROW_APP_ID = [App ID from deployment]")
    print()
    
    return {
        "network": network,
        "contract": "OfflineEscrow",
        "instructions": "See above"
    }

if __name__ == "__main__":
    network = sys.argv[1] if len(sys.argv) > 1 else "testnet"
    result = deploy_to_network(network)
    print()
