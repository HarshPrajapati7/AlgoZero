package com.cryptoupi

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.cryptoupi.ble.BlePaymentManager
import com.cryptoupi.config.AppConfig
import com.cryptoupi.config.AppConfigLoader
import com.cryptoupi.crypto.AccountOfflineClaimSigner
import com.cryptoupi.network.ConnectivityMonitor
import com.cryptoupi.settlement.AccountTransactionSigner
import com.cryptoupi.settlement.AlgodClientFactory
import com.cryptoupi.settlement.AlgodSettlementService
import com.cryptoupi.settlement.DemoSettlementService
import com.cryptoupi.settlement.SettlementService
import com.cryptoupi.storage.NonceStore
import com.cryptoupi.storage.PendingClaimStore
import com.cryptoupi.ui.CryptoUpiApp
import com.cryptoupi.ui.theme.CryptoUpiTheme
import com.cryptoupi.viewmodel.PaymentViewModel
import com.cryptoupi.viewmodel.PaymentViewModelFactory

class MainActivity : ComponentActivity() {
    private val bleManager by lazy { BlePaymentManager(applicationContext) }
    private val nonceStore by lazy { NonceStore(applicationContext) }
    private val pendingClaimStore by lazy { PendingClaimStore(applicationContext) }
    private val connectivityMonitor by lazy { ConnectivityMonitor(applicationContext) }

    private lateinit var viewModel: PaymentViewModel

    private val bluetoothPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            if (::viewModel.isInitialized) {
                viewModel.updateBluetoothPermission(permissions.values.all { it })
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appConfig = AppConfigLoader.load()
        val settlementService = createSettlementService(appConfig)
        val offlineClaimSigner = appConfig.payerAccount?.let(::AccountOfflineClaimSigner)

        val factory = PaymentViewModelFactory(
            bleManager = bleManager,
            settlementService = settlementService,
            appConfig = appConfig,
            offlineClaimSigner = offlineClaimSigner,
            nonceStore = nonceStore,
            pendingClaimStore = pendingClaimStore,
            connectivityMonitor = connectivityMonitor,
        )
        viewModel = ViewModelProvider(this, factory)[PaymentViewModel::class.java]

        val initiallyGranted = requiredBluetoothPermissions().all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
        viewModel.updateBluetoothPermission(initiallyGranted)
        if (!initiallyGranted) requestBluetoothPermissionsIfNeeded()

        setContent {
            CryptoUpiTheme {
                CryptoUpiApp(viewModel = viewModel)
            }
        }
    }

    private fun createSettlementService(appConfig: AppConfig): SettlementService {
        if (!appConfig.liveSettlementConfigured) return DemoSettlementService()
        val algodClient = AlgodClientFactory.create(appConfig) ?: return DemoSettlementService()
        val settlementAccount = appConfig.settlementAccount ?: return DemoSettlementService()
        return AlgodSettlementService(
            algodClient = algodClient,
            transactionSigner = AccountTransactionSigner(settlementAccount),
        )
    }

    private fun requestBluetoothPermissionsIfNeeded() {
        val missingPermissions = requiredBluetoothPermissions().filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missingPermissions.isNotEmpty()) {
            bluetoothPermissionLauncher.launch(missingPermissions.toTypedArray())
        }
    }

    private fun requiredBluetoothPermissions(): List<String> {
        val list = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            list.add(Manifest.permission.BLUETOOTH_SCAN)
            list.add(Manifest.permission.BLUETOOTH_CONNECT)
            list.add(Manifest.permission.BLUETOOTH_ADVERTISE)
        }
        list.add(Manifest.permission.ACCESS_FINE_LOCATION)
        list.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        return list
    }
}
