#!/usr/bin/env python3
"""
Quick Start: Steps to deploy OfflineEscrow and get your App ID
"""

print("""
╔══════════════════════════════════════════════════════════════════════════════╗
║                    OFFLINE ESCROW DEPLOYMENT QUICK START                     ║
╚══════════════════════════════════════════════════════════════════════════════╝

Your question: "What should I fill for Deployed Smart contract App ID?"

ANSWER: You need to DEPLOY the contract first. Here's how:

─────────────────────────────────────────────────────────────────────────────
STEP 1: Install Required Tools (2 min)
─────────────────────────────────────────────────────────────────────────────

Open PowerShell and run:

  pip install puya
  pip install algosdk
  pip install algokit

─────────────────────────────────────────────────────────────────────────────
STEP 2: Get Free TestNet ALGO (2 min)
─────────────────────────────────────────────────────────────────────────────

You need an Algorand account with testnet ALGO (deployment costs ~0.25 ALGO).

  1. Visit: https://testnet-dispenser.algotech.io/
  2. If you don't have an address yet, generate one:
     
     python -c "
from algosdk import account, mnemonic
sk, pk = account.generate_account()
print('Public Address:', pk)
print('Mnemonic (25 words):')
print(mnemonic.from_private_key(sk))
print('Save this mnemonic SAFELY!')
     "
  
  3. Paste that address into the dispenser (click on it to copy)
  4. Get 10 free testnet ALGO

─────────────────────────────────────────────────────────────────────────────
STEP 3: Compile the Contract (1 min)
─────────────────────────────────────────────────────────────────────────────

  cd f:\\Offline Algorand\\contracts\\offline_escrow
  puya compile contract.py -O3

Expected output: ✓ Compiled successfully

─────────────────────────────────────────────────────────────────────────────
STEP 4A: Deploy Using AlgoKit (Recommended - 2 min)
─────────────────────────────────────────────────────────────────────────────

  cd f:\\Offline Algorand
  algokit project deploy testnet

When prompted:
  - Paste your mnemonic (from Step 2)
  - It will ask which account to use

─────────────────────────────────────────────────────────────────────────────
STEP 4B: OR Deploy Manually (If 4A doesn't work)
─────────────────────────────────────────────────────────────────────────────

  cd f:\\Offline Algorand\\contracts\\offline_escrow
  python deploy_manual.py testnet --mnemonic "paste your 25-word mnemonic here"

─────────────────────────────────────────────────────────────────────────────
STEP 5: You'll See This Output
─────────────────────────────────────────────────────────────────────────────

  ✅ APPLICATION ID: 123456789          <-- THIS IS YOUR ANSWER!
  ✅ TRANSACTION ID: ABCD1234...WXYZ    <-- AND THIS

─────────────────────────────────────────────────────────────────────────────
STEP 6: Fill Your Answer
─────────────────────────────────────────────────────────────────────────────

  Deployed Smart contract App ID:     123456789
  Transaction Hash / ID:              ABCD1234...WXYZ

─────────────────────────────────────────────────────────────────────────────
STEP 7: Update Android App (Optional but Recommended)
─────────────────────────────────────────────────────────────────────────────

Edit: android\\local.properties

Add:
  CRYPTOUPI_ESCROW_APP_ID=123456789
  CRYPTOUPI_ALGOD_URL=https://testnet-api.algonode.cloud
  CRYPTOUPI_ALGOD_TOKEN=
  CRYPTOUPI_GENESIS_HASH_B64=SGO1GKSN2MLNGSQYSRXSIH46IHEOCMXVDFCJZSMGVWV6EDTUTJQ

─────────────────────────────────────────────────────────────────────────────
Questions? 
─────────────────────────────────────────────────────────────────────────────

1. I don't have an Algorand account yet?
   → Run the Python code in STEP 2 to generate one

2. The deployment failed?
   → Check: Did you run "puya compile" in STEP 3?
   → Did you get testnet ALGO in STEP 2?

3. I don't understand mnemonics?
   → It's just a 25-word passphrase that controls your account
   → Keep it private!

4. What's TestNet vs MainNet?
   → TestNet: Free sandbox for testing (use this!)
   → MainNet: Real money (use later when ready)

═══════════════════════════════════════════════════════════════════════════════

Ready? Now do STEP 1!
""")
