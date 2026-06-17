package com.cryptoupi.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.ParcelUuid
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

@SuppressLint("MissingPermission")
class BlePaymentManager(context: Context) {
    private val appContext = context.applicationContext
    private val bluetoothManager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private val ioScope = CoroutineScope(Dispatchers.IO)
    private val transmitMutex = Mutex()
    private val receiveLocks = ConcurrentHashMap<String, Mutex>()

    private val packetAccumulators = ConcurrentHashMap<String, PacketAccumulator>()
    private val negotiatedMtuByDevice = ConcurrentHashMap<String, Int>()
    private val discoveredDevices = ConcurrentHashMap<String, BleReceiverCandidate>()

    private var gattServer: BluetoothGattServer? = null
    private var advertiseCallback: AdvertiseCallback? = null
    private var scanCallback: ScanCallback? = null

    private val _receivedPackets = MutableSharedFlow<ByteArray>(extraBufferCapacity = 8)
    val receivedPackets = _receivedPackets.asSharedFlow()

    private val _transportEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val transportEvents = _transportEvents.asSharedFlow()

    private val _discoveredReceivers = MutableStateFlow<List<BleReceiverCandidate>>(emptyList())
    val discoveredReceivers = _discoveredReceivers.asStateFlow()

    companion object {
        val paymentServiceUuid: UUID = UUID.fromString("9a4d7a45-6c2a-4f45-a620-7ca3a267f2ba")
        val iouCharacteristicUuid: UUID = UUID.fromString("f0b4d5ad-6333-4bd9-9116-979d66fdb0bb")
        private const val defaultMtu = 23
        private const val requestedMtu = 247
    }

    private val gattServerCallback = object : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                packetAccumulators.remove(device.address)
                negotiatedMtuByDevice.remove(device.address)
            }
        }

        override fun onMtuChanged(device: BluetoothDevice, mtu: Int) {
            negotiatedMtuByDevice[device.address] = mtu
        }

        override fun onCharacteristicWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            characteristic: BluetoothGattCharacteristic,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray,
        ) {
            if (characteristic.uuid != iouCharacteristicUuid) {
                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
                }
                return
            }

            if (preparedWrite) {
                if (responseNeeded) {
                    gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_REQUEST_NOT_SUPPORTED, offset, null)
                }
                return
            }

            ioScope.launch {
                val lock = receiveLocks.getOrPut(device.address) { Mutex() }
                lock.withLock {
                    val accumulator = packetAccumulators.getOrPut(device.address) { PacketAccumulator() }
                    val packet = accumulator.append(value)

                    if (responseNeeded) {
                        gattServer?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, null)
                    }

                    if (packet != null) {
                        _receivedPackets.tryEmit(packet)
                    }
                }
            }
        }
    }

    fun startReceiver(): Boolean {
        val serverReady = startServer()
        val advertisingReady = startAdvertising()
        return serverReady && advertisingReady
    }

    fun stopReceiver() {
        stopAdvertising()
        stopServer()
    }

    fun startServer(): Boolean {
        if (gattServer != null) return true

        return try {
            val service = BluetoothGattService(paymentServiceUuid, BluetoothGattService.SERVICE_TYPE_PRIMARY)
            val characteristic = BluetoothGattCharacteristic(
                iouCharacteristicUuid,
                BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE,
                BluetoothGattCharacteristic.PERMISSION_WRITE,
            )
            service.addCharacteristic(characteristic)

            gattServer = bluetoothManager.openGattServer(appContext, gattServerCallback) ?: return false
            gattServer?.addService(service)
            _transportEvents.tryEmit("BLE receiver server started")
            true
        } catch (e: SecurityException) {
            _transportEvents.tryEmit("Permission denied: ${e.message}")
            false
        }
    }

    fun stopServer() {
        gattServer?.close()
        gattServer = null
        packetAccumulators.clear()
        negotiatedMtuByDevice.clear()
        _transportEvents.tryEmit("BLE receiver server stopped")
    }

    fun startReceiverDiscovery(): Boolean {
        if (scanCallback != null) return true

        val scanner = bluetoothAdapter?.bluetoothLeScanner ?: run {
            _transportEvents.tryEmit("BLE Error: Bluetooth is OFF")
            return false
        }
        
        discoveredDevices.clear()
        _discoveredReceivers.value = emptyList()

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val device = result.device ?: return
                val record = result.scanRecord
                
                // Manually check for our Service UUID if hardware filter is unreliable
                val hasService = record?.serviceUuids?.contains(ParcelUuid(paymentServiceUuid)) == true
                
                if (hasService) {
                    val name = device.name ?: record?.deviceName ?: "AlgoZero Node"
                    discoveredDevices[device.address] = BleReceiverCandidate(
                        address = device.address,
                        name = name,
                    )
                    _discoveredReceivers.value = discoveredDevices.values.toList()
                }
            }

            override fun onScanFailed(errorCode: Int) {
                _transportEvents.tryEmit("BLE scan failed: $errorCode")
            }
        }

        // We scan without filters and filter manually in the callback for maximum reliability
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setCallbackType(ScanSettings.CALLBACK_TYPE_ALL_MATCHES)
            .build()

        scanner.startScan(null, settings, callback)
        scanCallback = callback
        _transportEvents.tryEmit("Searching for AlgoZero devices...")
        return true
    }

    fun stopReceiverDiscovery() {
        val scanner = bluetoothAdapter?.bluetoothLeScanner ?: return
        val callback = scanCallback ?: return
        scanner.stopScan(callback)
        scanCallback = null
        _transportEvents.tryEmit("Stopped BLE scan")
    }

    suspend fun transmitPacket(deviceAddress: String, packet: ByteArray): BleTransmissionResult =
        withContext(Dispatchers.IO) {
            val adapter = bluetoothAdapter ?: throw IllegalStateException("Bluetooth is unavailable on this device")
            val device = runCatching { adapter.getRemoteDevice(deviceAddress) }.getOrElse {
                throw IllegalArgumentException("Unknown BLE device address: $deviceAddress")
            }

            transmitMutex.withLock {
                val connectionDeferred = CompletableDeferred<BluetoothGatt>()
                val characteristicDeferred = CompletableDeferred<BluetoothGattCharacteristic>()
                val mtuDeferred = CompletableDeferred<Int>()
                var writeDeferred = CompletableDeferred<Unit>()

                val callback = object : BluetoothGattCallback() {
                    override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                        when {
                            status != BluetoothGatt.GATT_SUCCESS -> {
                                val error = IOException("BLE connection failed with status $status")
                                if (!connectionDeferred.isCompleted) connectionDeferred.completeExceptionally(error)
                                if (!characteristicDeferred.isCompleted) characteristicDeferred.completeExceptionally(error)
                                if (!mtuDeferred.isCompleted) mtuDeferred.complete(defaultMtu)
                                if (!writeDeferred.isCompleted) writeDeferred.completeExceptionally(error)
                            }

                            newState == BluetoothProfile.STATE_CONNECTED -> {
                                if (!connectionDeferred.isCompleted) {
                                    connectionDeferred.complete(gatt)
                                }
                                if (!gatt.discoverServices() && !characteristicDeferred.isCompleted) {
                                    characteristicDeferred.completeExceptionally(
                                        IOException("discoverServices returned false"),
                                    )
                                }
                            }

                            newState == BluetoothProfile.STATE_DISCONNECTED -> {
                                val error = IOException("BLE device disconnected")
                                if (!connectionDeferred.isCompleted) connectionDeferred.completeExceptionally(error)
                                if (!characteristicDeferred.isCompleted) characteristicDeferred.completeExceptionally(error)
                                if (!mtuDeferred.isCompleted) mtuDeferred.complete(defaultMtu)
                                if (!writeDeferred.isCompleted) writeDeferred.completeExceptionally(error)
                            }
                        }
                    }

                    override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                        if (status != BluetoothGatt.GATT_SUCCESS) {
                            if (!characteristicDeferred.isCompleted) {
                                characteristicDeferred.completeExceptionally(
                                    IOException("Service discovery failed with status $status"),
                                )
                            }
                            return
                        }

                        val characteristic = gatt
                            .getService(paymentServiceUuid)
                            ?.getCharacteristic(iouCharacteristicUuid)

                        if (characteristic == null) {
                            if (!characteristicDeferred.isCompleted) {
                                characteristicDeferred.completeExceptionally(
                                    IOException("Payment characteristic not found on receiver"),
                                )
                            }
                            return
                        }

                        if (!characteristicDeferred.isCompleted) {
                            characteristicDeferred.complete(characteristic)
                        }
                    }

                    override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
                        if (!mtuDeferred.isCompleted) {
                            mtuDeferred.complete(if (status == BluetoothGatt.GATT_SUCCESS) mtu else defaultMtu)
                        }
                    }

                    override fun onCharacteristicWrite(
                        gatt: BluetoothGatt,
                        characteristic: BluetoothGattCharacteristic,
                        status: Int,
                    ) {
                        if (characteristic.uuid != iouCharacteristicUuid) return
                        if (status == BluetoothGatt.GATT_SUCCESS) {
                            if (!writeDeferred.isCompleted) {
                                writeDeferred.complete(Unit)
                            }
                        } else if (!writeDeferred.isCompleted) {
                            writeDeferred.completeExceptionally(
                                IOException("BLE write failed with status $status"),
                            )
                        }
                    }
                }

                val gatt = device.connectGatt(appContext, false, callback, BluetoothDevice.TRANSPORT_LE)
                    ?: throw IOException("Failed to open GATT client")

                try {
                    val connectedGatt = withTimeout(15_000) { connectionDeferred.await() }
                    val characteristic = withTimeout(15_000) { characteristicDeferred.await() }

                    val mtu = if (connectedGatt.requestMtu(requestedMtu)) {
                        withTimeoutOrNull(5_000) { mtuDeferred.await() } ?: defaultMtu
                    } else {
                        defaultMtu
                    }

                    val frames = BleFrames.chunk(packet = packet, negotiatedMtu = mtu)
                    frames.forEachIndexed { index, frame ->
                        writeDeferred = CompletableDeferred()
                        characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                        characteristic.value = frame

                        @Suppress("DEPRECATION")
                        val writeAccepted = connectedGatt.writeCharacteristic(characteristic)
                        if (!writeAccepted) {
                            throw IOException("BLE write enqueue failed for frame ${index + 1}/${frames.size}")
                        }

                        withTimeout(10_000) { writeDeferred.await() }
                    }

                    _transportEvents.tryEmit("Transmitted ${frames.size} BLE frame(s) to $deviceAddress")
                    BleTransmissionResult(
                        deviceAddress = deviceAddress,
                        mtu = mtu,
                        frameCount = frames.size,
                    )
                } finally {
                    runCatching { gatt.disconnect() }
                    runCatching { gatt.close() }
                }
            }
        }

    fun recommendedFrames(packet: ByteArray, deviceAddress: String? = null): List<ByteArray> {
        val mtu = deviceAddress?.let { negotiatedMtuByDevice[it] } ?: defaultMtu
        return BleFrames.chunk(packet = packet, negotiatedMtu = mtu)
    }

    fun startAdvertising(): Boolean {
        if (advertiseCallback != null) return true

        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _transportEvents.tryEmit("BLE Error: Bluetooth is OFF")
            return false
        }

        val advertiser = adapter.bluetoothLeAdvertiser ?: run {
            _transportEvents.tryEmit("BLE Error: Device doesn't support BLE advertising")
            return false
        }
        
        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(true)
            .build()
            
        // Keep the primary packet small (UUID only)
        val data = AdvertiseData.Builder()
            .addServiceUuid(ParcelUuid(paymentServiceUuid))
            .build()

        // Put the name in the scan response to avoid "Data too large" errors
        val scanResponse = AdvertiseData.Builder()
            .setIncludeDeviceName(true)
            .build()

        val callback = object : AdvertiseCallback() {
            override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
                _transportEvents.tryEmit("BLE advertising active")
            }

            override fun onStartFailure(errorCode: Int) {
                val msg = when(errorCode) {
                    ADVERTISE_FAILED_DATA_TOO_LARGE -> "Data too large"
                    ADVERTISE_FAILED_TOO_MANY_ADVERTISERS -> "Too many advertisers"
                    ADVERTISE_FAILED_ALREADY_STARTED -> "Already started"
                    ADVERTISE_FAILED_INTERNAL_ERROR -> "Internal error"
                    ADVERTISE_FAILED_FEATURE_UNSUPPORTED -> "BLE Advertise unsupported"
                    else -> "Error $errorCode"
                }
                _transportEvents.tryEmit("BLE advertising failed: $msg")
                advertiseCallback = null
            }
        }

        try {
            advertiser.startAdvertising(settings, data, scanResponse, callback)
            advertiseCallback = callback
            return true
        } catch (e: Exception) {
            _transportEvents.tryEmit("BLE Error: ${e.message}")
            return false
        }
    }

    private fun stopAdvertising() {
        val advertiser = bluetoothAdapter?.bluetoothLeAdvertiser ?: return
        val callback = advertiseCallback ?: return
        advertiser.stopAdvertising(callback)
        advertiseCallback = null
        _transportEvents.tryEmit("BLE advertising stopped")
    }

    @SuppressLint("MissingPermission")
    fun getLocalDeviceName(): String? = bluetoothAdapter?.name
}
