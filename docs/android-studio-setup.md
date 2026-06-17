# Android Studio Setup

This file lists every SDK, dependency, config value, and key-related placeholder you need to understand before opening the Android app in Android Studio.

## Project root to open

Open this folder as the Android Studio project:

`f:\Offline Algorand\android`

Do not open the repo root if your goal is only to run the Android app, because the Gradle project lives inside the `android/` directory.

## What works right now

The current app can be imported and launched without Algorand secrets. It automatically falls back to demo mode when the live Gradle properties are missing or incomplete.

That means:

- Android Studio sync should succeed once the Android SDK pieces below are installed.
- The app can launch without an Algod token or blockchain private key.
- Live settlement and live offline claim sending activate only when the required Gradle properties are present.

## Required software

Install these on your machine before import:

- Android Studio: `Ladybug` or newer is recommended.
- JDK: `17`
- Android SDK Platform: `35`
- Android SDK Build-Tools: latest `35.x`
- Android SDK Platform-Tools: latest
- Android SDK Command-line Tools: latest
- Gradle: use the version downloaded automatically by Android Studio from the project files
- Python: `3.12+` if you also want to run the contract-side Python files and tests

## Android SDK settings

The app is currently configured with:

- `compileSdk = 35`
- `targetSdk = 35`
- `minSdk = 28`
- `JavaVersion = 17`
- `Kotlin JVM target = 17`

These values come from [build.gradle.kts](f:/Offline Algorand/android/app/build.gradle.kts).

## local.properties

Android Studio usually generates `local.properties` automatically. If it does not, create:

`f:\Offline Algorand\android\local.properties`

Example on Windows:

```properties
sdk.dir=C:\\Users\\YOUR_USERNAME\\AppData\\Local\\Android\\Sdk
```

This file is intentionally ignored by git.

## Gradle plugins

The project currently uses these plugin versions from [build.gradle.kts](f:/Offline Algorand/android/build.gradle.kts):

- Android Gradle Plugin: `8.5.2`
- Kotlin Android plugin: `2.0.21`
- Kotlin Compose plugin: `2.0.21`

## App dependencies

These are already declared in [build.gradle.kts](f:/Offline Algorand/android/app/build.gradle.kts). Android Studio will download them during Gradle sync.

- `androidx.core:core-ktx:1.15.0`
- `androidx.activity:activity-compose:1.9.3`
- `androidx.lifecycle:lifecycle-runtime-ktx:2.8.7`
- `androidx.lifecycle:lifecycle-runtime-compose:2.8.7`
- `androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7`
- `androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7`
- `androidx.compose:compose-bom:2024.09.02`
- `androidx.compose.ui:ui`
- `androidx.compose.ui:ui-tooling-preview`
- `androidx.compose.material3:material3`
- `androidx.compose.material:material-icons-extended`
- `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0`
- `com.algorand:algosdk:2.10.1`
- `org.bouncycastle:bcprov-jdk15to18:1.78`
- debug only: `androidx.compose.ui:ui-tooling`

## Fonts and assets already bundled

The Space Grotesk font is already inside the repo:

- [space_grotesk_variable.ttf](f:/Offline Algorand/android/app/src/main/res/font/space_grotesk_variable.ttf)

Its license copy is here:

- [SPACE_GROTESK_OFL.txt](f:/Offline Algorand/docs/SPACE_GROTESK_OFL.txt)

## Android permissions already declared

The manifest already includes:

- `INTERNET`
- `ACCESS_NETWORK_STATE`
- `BLUETOOTH`
- `BLUETOOTH_ADMIN`
- `ACCESS_FINE_LOCATION`
- `BLUETOOTH_CONNECT`
- `BLUETOOTH_SCAN`
- `BLUETOOTH_ADVERTISE`

See [AndroidManifest.xml](f:/Offline Algorand/android/app/src/main/AndroidManifest.xml).

Important:

- The app now requests Bluetooth runtime permissions on launch.
- BLE testing should be done on a real Android device.
- The emulator is fine for UI checks, but not for realistic BLE payment flow testing.

## First import steps

1. Open Android Studio.
2. Choose `Open`.
3. Select `f:\Offline Algorand\android`.
4. Let Gradle sync finish.
5. If Android Studio asks to install SDK `35` or Build-Tools, install them.
6. Confirm Gradle JDK is set to `17`.
7. Run the `app` configuration on an emulator or device.

## Why the app can run without secrets today

The app loads config from `BuildConfig` and uses demo mode when live settings are incomplete. The decision happens in [MainActivity.kt](f:/Offline Algorand/android/app/src/main/java/com/cryptoupi/MainActivity.kt).

That is enough for app launch, BLE UI testing, and receiver-mode testing, but not enough for real Algorand settlement.

## Values you must provide for real Algorand settlement

Before switching from demo mode to real network settlement and live sender mode, you need all of these:

- `escrowAppId`: the deployed Algorand app ID of your escrow contract
- `settlementMnemonic`: the mnemonic for the account that submits the settlement transaction
- `payerMnemonic`: the mnemonic for the offline payer account that signs raw claims
- `ownerPublicKey`: the 32-byte Ed25519 public key of the payer if you want local verification on a receiver-only device
- `algodServerUrl`: your Algod endpoint URL
- `algodToken`: your Algod API token
- `algodTokenHeader`: optional custom header name for providers that do not use the default token header
- `genesisHash`: the exact 32-byte genesis hash for the target Algorand network
- `defaultPayeeAddress`: optional convenience value for the sender form
- `startingNonce`: the next offline nonce to use if there is no locally cached value yet

## Recommended place to keep keys and endpoints

Do not hardcode real secrets directly in source files.

Recommended options:

- local-only `gradle.properties`
- local-only `local.properties`
- encrypted keystore-backed storage for device keys
- `BuildConfig` fields populated from local Gradle properties

## Suggested local secret keys

If you want a simple local setup, add values like these to your user-level Gradle properties file:

Windows path:

`C:\Users\YOUR_USERNAME\.gradle\gradle.properties`

Example:

```properties
CRYPTOUPI_LIVE_MODE_ENABLED=true
CRYPTOUPI_ALGOD_URL=https://testnet-api.algonode.cloud
CRYPTOUPI_ALGOD_TOKEN=
CRYPTOUPI_ALGOD_TOKEN_HEADER=X-Algo-API-Token
CRYPTOUPI_ESCROW_APP_ID=123456789
CRYPTOUPI_SETTLEMENT_MNEMONIC=your 25 word settlement mnemonic here
CRYPTOUPI_PAYER_MNEMONIC=your 25 word payer mnemonic here
CRYPTOUPI_OWNER_PUBLIC_KEY_HEX=YOUR_32_BYTE_PUBLIC_KEY_HEX
CRYPTOUPI_GENESIS_HASH_B64=SGO1GKSN...PUT_REAL_BASE64_HERE...
CRYPTOUPI_DEFAULT_PAYEE_ADDRESS=YOUR_DEFAULT_RECEIVER_ADDRESS
CRYPTOUPI_DEFAULT_PAYMENT_ALGO=0.001
CRYPTOUPI_STARTING_NONCE=1
```

Notes:

- Some providers such as AlgoNode may not require a token.
- If you use PureStake or another provider, fill in the required API token/header flow.
- If the device is sender-only, `CRYPTOUPI_OWNER_PUBLIC_KEY_HEX` is optional because it can be derived from `CRYPTOUPI_PAYER_MNEMONIC`.
- If the device is receiver-only, you can omit `CRYPTOUPI_PAYER_MNEMONIC` and keep `CRYPTOUPI_OWNER_PUBLIC_KEY_HEX` so incoming claims can still be verified locally.

## What is already wired now

These pieces are now present in the codebase:

- live `BuildConfig` loading from Gradle properties
- live `AlgodClient` creation
- account-based settlement signer
- raw Ed25519 offline claim signer for the payer
- BLE advertiser and GATT server for receiver mode
- BLE scanner and GATT client write path for sender mode
- sender form inputs for payee address, amount, receiver BLE address, and nonce tracking

## Minimum live wiring checklist

1. Add the live Gradle properties listed above.
2. Sync the project in Android Studio so `BuildConfig` is regenerated.
3. Run one device in receiver mode with `ENABLE RECEIVER`.
4. Run another device in sender mode with a real payer mnemonic and genesis hash configured.
5. Use `DISCOVER RECEIVERS`, choose a BLE address, and send a claim.
6. Bring the receiver online and use `SYNC WHEN BACK ONLINE`.

## Optional Python side

If you also want to run the smart-contract-side tests, from the repo root install Python and run:

```powershell
python -m unittest contracts/offline_escrow/tests/test_protocol.py
```

## Current limitations to keep in mind

This setup file reduces import friction, but it does not magically make the prototype production-complete. The following still need engineering work:

- real key custody
- contract deployment and nonce/balance reconciliation against live chain state
- better runtime permission UX and Bluetooth state handling
- richer merchant discovery UX than manual BLE address entry
- real escrow balance fetching for the dashboard
- deployment of the actual escrow contract to TestNet or MainNet
