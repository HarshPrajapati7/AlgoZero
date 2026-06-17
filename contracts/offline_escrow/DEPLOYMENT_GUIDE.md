# Smart Contract Deployment Guide

## Summary: What You're Deploying

You're deploying the **OfflineEscrow** smart contract to the Algorand blockchain. After successful deployment, you'll receive:

- **App ID** (e.g., `123456789`) - Fill this in your Android app as `CRYPTOUPI_ESCROW_APP_ID`
- **Transaction Hash** - The deployment transaction receipt

---

## Prerequisites

### 1. **Algorand Account with TestNet ALGO** (FREE)

You need an account with testnet ALGO to pay deployment fees (~0.25 ALGO).

**Option A: Create new account**
```powershell
# Skip for now - we'll get free testnet ALGO first
```

**Option B: Get free testnet ALGO**
- Visit: https://testnet-dispenser.algotech.io/
- Enter your Algorand address
- Request testnet ALGO (you'll get 10 ALGO for free)

**Get your address:**
```powershell
# If you already have an Algorand mnemonic (24-25 words):
# Just note down the public address
# Example format: AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAY5HVY
```

### 2. **Install Required Tools** (One-time setup)

Run these commands in PowerShell:

```powershell
# Step 1: Install Puya (contract compiler)
pip install puya

# Step 2: Install AlgoKit (deployment tool)
pip install algokit

# Step 3: Verify installation
puya --version
algokit --version
```

---

## Deployment Steps (Updated)

### Step 1: Compile the Contract

```powershell
cd "f:\Offline Algorand\contracts\offline_escrow"
puya compile contract.py -O3
```

**Expected output:**
```
✓ Compiled to /artifact folder
✓ Generated TEAL code
```

### Step 2: Deploy Using AlgoKit

```powershell
cd "f:\Offline Algorand"
algokit project deploy testnet
```

**When prompted, provide:**
- Your Algorand **mnemonic** (25-word seed phrase)
- For which account to deploy

**Expected output:**
```
✓ Application ID: 123456789
✓ Transaction ID: ABCD1234...WXYZ
✓ Contract Account: [ADDRESS]
```

---

## If `algokit project deploy` doesn't work

AlgoKit requires specific project structure. Here's the manual method:

### Manual Deployment (Using Algorand SDK)

```powershell
cd "f:\Offline Algorand\contracts\offline_escrow"
python deploy_manual.py testnet --mnemonic "your 24-25 word mnemonic here"
```

---

## After Deployment: Update Your Android App

Once you get your **App ID**, update these files:

**File:** `android/local.properties` or `~/.gradle/gradle.properties`

```properties
CRYPTOUPI_ESCROW_APP_ID=123456789
CRYPTOUPI_ALGOD_URL=https://testnet-api.algonode.cloud
CRYPTOUPI_ALGOD_TOKEN=
CRYPTOUPI_GENESIS_HASH_B64=SGO1GKSN2MLNGSQYSRXSIH46IHEOCMXVDFCJZSMGVWV6EDTUTJQ
CRYPTOUPI_SETTLEMENT_MNEMONIC=your settlement account 25-word mnemonic
CRYPTOUPI_PAYER_MNEMONIC=your payer account 25-word mnemonic
CRYPTOUPI_STARTING_NONCE=1
```

---

## Getting Needed Mnemonics

You need 2 separate accounts (both with testnet ALGO):

### Account 1: Settlement Account
- Submits settlement transactions to the blockchain
- Needs ~1 ALGO for fees
- Get mnemonic: `algokit generate account`

### Account 2: Payer Account
- Signs offline IOUs
- Will be locked in the escrow
- Get mnemonic: `algokit generate account`

**Important:** Keep both mnemonics safe and don't share them!

---

## Troubleshooting

| Issue | Solution |
|-------|----------|
| `puya: command not found` | Run: `pip install puya` |
| `algokit: command not found` | Run: `pip install algokit` |
| "Invalid mnemonic" | Mnemonics are typically 24-25 words, space-separated |
| "Insufficient funds" | Get more testnet ALGO from dispenser |
| "Application deploy failed" | Contract has syntax errors - check contract.py |

---

## Next: Run Your First Transaction

After deployment, test your app:
1. Load mnemonic into Android app
2. Use "DISCOVER RECEIVERS" to find other device on BLE
3. Send offline IOU
4. Settlement should occur when device comes back online

---

## Reference: What Each Value Means

- **App ID**: Unique identifier for your deployed contract on Algorand
- **Transaction Hash**: Proof of deployment on the blockchain
- **Genesis Hash**: Network identifier (TestNet vs MainNet)
- **Nonce**: Prevents double-spending of the same IOU
