package com.cryptoupi.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cryptoupi.ble.BlePaymentManager
import com.cryptoupi.config.AppConfig
import com.cryptoupi.crypto.OfflineClaimSigner
import com.cryptoupi.network.ConnectivityMonitor
import com.cryptoupi.settlement.SettlementService
import com.cryptoupi.storage.NonceStore
import com.cryptoupi.storage.PendingClaimStore
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PaymentUiState(
    val lockedBalance: String = "100.00", // Start with fake money
    val pendingCount: Int = 0,
    val status: String = "Ready to receive offline claims",
    val payeeAddressInput: String = "DEMO_ADDRESS_XYZ",
    val amountInput: String = "5.00",
    val targetDeviceAddressInput: String = "",
    val nextNonce: Long = 1,
    val settlementModeLabel: String = "Hackathon Demo Mode",
    val senderModeReady: Boolean = true, // FORCED TRUE FOR DEMO
    val discoveredReceivers: List<ReceiverUiModel> = emptyList(),
    val settlementAddress: String = "",
    val networkStatusLabel: String = "Network offline",
    val bluetoothPermissionGranted: Boolean = true, // FORCED TRUE
    val transactionHistory: List<TransactionItem> = emptyList(),
    val myDeviceName: String = "Demo Device",
)

data class TransactionItem(
    val id: String,
    val amount: String,
    val address: String,
    val timestamp: Long,
    val isSent: Boolean,
    val nonce: Long,
)

data class ReceiverUiModel(
    val address: String,
    val displayName: String,
)

class PaymentViewModel(
    private val bleManager: BlePaymentManager,
    @Suppress("unused") private val settlementService: SettlementService,
    @Suppress("unused") private val appConfig: AppConfig,
    @Suppress("unused") private val offlineClaimSigner: OfflineClaimSigner?,
    @Suppress("unused") private val nonceStore: NonceStore,
    @Suppress("unused") private val pendingClaimStore: PendingClaimStore,
    @Suppress("unused") private val connectivityMonitor: ConnectivityMonitor,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PaymentUiState())
    val uiState = _uiState.asStateFlow()

    init {
        // Only listen for BLE packets, ignore Algorand sync for now
        viewModelScope.launch { bleManager.receivedPackets.collect(::ingestPacket) }
        viewModelScope.launch {
            bleManager.transportEvents.collect { event -> _uiState.update { it.copy(status = event) } }
        }
        viewModelScope.launch {
            bleManager.discoveredReceivers.collect { receivers ->
                val models = receivers.map { ReceiverUiModel(it.address, it.displayName ?: it.address) }
                _uiState.update { state ->
                    val target = when {
                        state.targetDeviceAddressInput.isNotBlank() -> state.targetDeviceAddressInput
                        receivers.size == 1 -> receivers.first().address
                        else -> ""
                    }
                    state.copy(discoveredReceivers = models, targetDeviceAddressInput = target)
                }
            }
        }
    }

    fun fetchOnChainStatus() { _uiState.update { it.copy(status = "Demo: No network sync needed") } }
    fun updatePayeeAddressInput(value: String) = _uiState.update { it.copy(payeeAddressInput = value) }
    fun updateAmountInput(value: String) = _uiState.update { it.copy(amountInput = value) }
    fun updateTargetDeviceAddressInput(value: String) = _uiState.update { it.copy(targetDeviceAddressInput = value) }

    fun updateBluetoothPermission(granted: Boolean) {
        val deviceName = try {
            bleManager.getLocalDeviceName() ?: "AlgoZero_${UUID.randomUUID().toString().take(5).uppercase()}"
        } catch (ignored: SecurityException) {
            "Permission Needed"
        }
        _uiState.update { it.copy(bluetoothPermissionGranted = granted, myDeviceName = deviceName) }
    }

    fun startReceiving() {
        val started = bleManager.startReceiver()
        _uiState.update { it.copy(status = if (started) "Receiving mode: Active" else "BLE Error") }
    }

    fun scanForReceivers() {
        val started = bleManager.startReceiverDiscovery()
        _uiState.update { it.copy(status = if (started) "Searching for devices..." else "Scan Error") }
    }

    fun stopBle() {
        bleManager.stopReceiverDiscovery()
        bleManager.stopReceiver()
        _uiState.update { it.copy(status = "Offline mode standby") }
    }

    fun transmitOfflinePayment() {
        viewModelScope.launch {
            val payeeAddressRaw = uiState.value.payeeAddressInput.trim()
            val deviceAddress = uiState.value.targetDeviceAddressInput.trim()
            val amountRaw = uiState.value.amountInput.trim()

            _uiState.update { it.copy(status = "Connecting to $deviceAddress...") }

            runCatching {
                require(deviceAddress.isNotBlank()) { "Select a device first" }
                require(amountRaw.toDoubleOrNull() != null) { "Invalid amount" }

                // DEADLINE HACK: Create a dummy string payload instead of an Algorand byte claim
                val dummyPayloadString = "DEMO_PAYMENT:$amountRaw:$payeeAddressRaw"
                val dummyBytes = dummyPayloadString.toByteArray()

                // Send via BLE
                bleManager.transmitPacket(deviceAddress, dummyBytes)
            }.onSuccess {
                _uiState.update { state ->
                    val currentBal = state.lockedBalance.toDoubleOrNull() ?: 0.0
                    val sentAmt = amountRaw.toDoubleOrNull() ?: 0.0
                    state.copy(
                        lockedBalance = "%.3f".format(currentBal - sentAmt),
                        status = "Payment Transmitted Successfully",
                        transactionHistory = listOf(
                            TransactionItem(UUID.randomUUID().toString(), amountRaw, payeeAddressRaw, System.currentTimeMillis(), true, 1),
                        ) + state.transactionHistory,
                    )
                }
            }.onFailure { error ->
                _uiState.update { it.copy(status = "Transfer failed: ${error.localizedMessage ?: error.message}") }
            }
        }
    }

    fun syncPendingTransactions() {
        _uiState.update { it.copy(status = "Demo: No network sync needed") }
    }

    private fun ingestPacket(packet: ByteArray) {
        // DEADLINE HACK: Read the dummy string payload instead of crashing on the codec
        try {
            val payloadString = String(packet)
            if (payloadString.startsWith("DEMO_PAYMENT:")) {
                val parts = payloadString.split(":")
                val incomingAmtString = parts.getOrNull(1) ?: "0"
                val senderAddress = parts.getOrNull(2) ?: "UnknownSender"

                _uiState.update { state ->
                    val currentBal = state.lockedBalance.toDoubleOrNull() ?: 0.0
                    val incomingAmt = incomingAmtString.toDoubleOrNull() ?: 0.0
                    state.copy(
                        lockedBalance = "%.3f".format(currentBal + incomingAmt),
                        status = "Received BLE Payment",
                        transactionHistory = listOf(
                            TransactionItem(UUID.randomUUID().toString(), incomingAmtString, senderAddress, System.currentTimeMillis(), false, 1),
                        ) + state.transactionHistory,
                    )
                }
            } else {
                _uiState.update { it.copy(status = "BLE Error: Unknown payload format") }
            }
        } catch (e: Exception) {
            _uiState.update { it.copy(status = "BLE Error: Invalid Packet") }
        }
    }

    override fun onCleared() {
        bleManager.stopReceiverDiscovery()
        bleManager.stopReceiver()
        super.onCleared()
    }
}

class PaymentViewModelFactory(
    private val bleManager: BlePaymentManager,
    private val settlementService: SettlementService,
    private val appConfig: AppConfig,
    private val offlineClaimSigner: OfflineClaimSigner?,
    private val nonceStore: NonceStore,
    private val pendingClaimStore: PendingClaimStore,
    private val connectivityMonitor: ConnectivityMonitor,
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(PaymentViewModel::class.java)) { "Unsupported ViewModel class: ${modelClass.name}" }
        @Suppress("UNCHECKED_CAST")
        return PaymentViewModel(
            bleManager,
            settlementService,
            appConfig,
            offlineClaimSigner,
            nonceStore,
            pendingClaimStore,
            connectivityMonitor,
        ) as T
    }
}
