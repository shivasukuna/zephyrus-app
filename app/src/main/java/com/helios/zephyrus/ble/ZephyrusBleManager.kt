package com.helios.zephyrus.ble

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ConnectionState { DISCONNECTED, CONNECTING, CONNECTED }

data class BleLogEntry(val timestamp: String, val message: String)

@SuppressLint("MissingPermission")
class ZephyrusBleManager(private val context: Context) {

    companion object {
        private const val TAG = "ZephyrusBLE"
        private const val SCAN_TIMEOUT_MS = 10_000L
    }

    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private val scanner: BluetoothLeScanner? get() = bluetoothAdapter?.bluetoothLeScanner
    private val handler = Handler(Looper.getMainLooper())

    private var gatt: BluetoothGatt? = null

    // ── Exposed state ────────────────────────────────────────────
    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<BluetoothDevice>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _connectedDeviceName = MutableStateFlow<String?>(null)
    val connectedDeviceName: StateFlow<String?> = _connectedDeviceName.asStateFlow()

    private val _connectedDeviceAddress = MutableStateFlow<String?>(null)
    val connectedDeviceAddress: StateFlow<String?> = _connectedDeviceAddress.asStateFlow()

    private val _tailLightMode = MutableStateFlow(0)
    val tailLightMode: StateFlow<Int> = _tailLightMode.asStateFlow()

    private val _leftIndicator = MutableStateFlow(false)
    val leftIndicator: StateFlow<Boolean> = _leftIndicator.asStateFlow()

    private val _rightIndicator = MutableStateFlow(false)
    val rightIndicator: StateFlow<Boolean> = _rightIndicator.asStateFlow()

    private val _hazard = MutableStateFlow(false)
    val hazard: StateFlow<Boolean> = _hazard.asStateFlow()

    // ── Event log ────────────────────────────────────────────────
    private val _logEntries = MutableStateFlow<List<BleLogEntry>>(emptyList())
    val logEntries: StateFlow<List<BleLogEntry>> = _logEntries.asStateFlow()

    private val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private fun log(message: String) {
        Log.d(TAG, message)
        val entry = BleLogEntry(dateFormat.format(Date()), message)
        _logEntries.value = (_logEntries.value + entry).takeLast(50)
    }

    // ── Scanning ─────────────────────────────────────────────────
    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            // Only show devices with a name (skip anonymous beacons)
            val name = device.name ?: return
            if (name.isBlank()) return
            val current = _discoveredDevices.value.toMutableList()
            if (current.none { it.address == device.address }) {
                current.add(device)
                _discoveredDevices.value = current
                log("Found: $name (${device.address})")
            }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "Scan failed: $errorCode")
            _isScanning.value = false
            log("Scan failed (error $errorCode)")
        }
    }

    private val stopScanRunnable = Runnable { stopScan() }

    fun startScan() {
        if (_isScanning.value) return
        val s = scanner ?: run {
            log("Scanner not available")
            return
        }
        _discoveredDevices.value = emptyList()
        _isScanning.value = true
        log("Scanning started...")

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        s.startScan(null, settings, scanCallback)
        handler.postDelayed(stopScanRunnable, SCAN_TIMEOUT_MS)
    }

    fun stopScan() {
        if (!_isScanning.value) return
        handler.removeCallbacks(stopScanRunnable)
        scanner?.stopScan(scanCallback)
        _isScanning.value = false
        log("Scan stopped")
    }

    // ── Connection ───────────────────────────────────────────────
    fun connect(device: BluetoothDevice) {
        stopScan()
        _connectionState.value = ConnectionState.CONNECTING
        log("Connecting to ${device.name ?: device.address}...")
        gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    /** Connect directly by MAC address (for auto-reconnect) */
    fun connectToAddress(address: String) {
        val adapter = bluetoothAdapter ?: run {
            log("Bluetooth adapter not available")
            return
        }
        if (_connectionState.value != ConnectionState.DISCONNECTED) return
        try {
            val device = adapter.getRemoteDevice(address)
            _connectionState.value = ConnectionState.CONNECTING
            log("Auto-connecting to $address...")
            gatt = device.connectGatt(context, true, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } catch (e: IllegalArgumentException) {
            log("Invalid address: $address")
        }
    }

    fun disconnect() {
        gatt?.let {
            it.disconnect()
            it.close()
        }
        gatt = null
        log("Disconnected")
        resetState()
    }

    private fun resetState() {
        _connectionState.value = ConnectionState.DISCONNECTED
        _connectedDeviceName.value = null
        _connectedDeviceAddress.value = null
        _tailLightMode.value = 0
        _leftIndicator.value = false
        _rightIndicator.value = false
        _hazard.value = false
    }

    // ── GATT callback ────────────────────────────────────────────
    private val gattCallback = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    _connectionState.value = ConnectionState.CONNECTED
                    _connectedDeviceName.value = g.device.name ?: g.device.address
                    _connectedDeviceAddress.value = g.device.address
                    log("Connected to ${g.device.name ?: g.device.address}")
                    g.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    log("Connection lost (status=$status)")
                    g.close()
                    gatt = null
                    resetState()
                }
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                log("Service discovery failed")
                return
            }
            val service = g.getService(BleUuids.SERVICE) ?: run {
                log("Zephyrus service not found on device")
                return
            }
            log("Services discovered")

            // Read initial values
            val chars = listOf(
                BleUuids.TAIL_LIGHT_MODE,
                BleUuids.LEFT_INDICATOR,
                BleUuids.RIGHT_INDICATOR,
                BleUuids.HAZARD
            )
            readQueue.clear()
            notifyQueue.clear()
            for (uuid in chars) {
                service.getCharacteristic(uuid)?.let { readQueue.add(it) }
            }
            for (uuid in chars) {
                service.getCharacteristic(uuid)?.let { notifyQueue.add(it) }
            }
            processNextRead(g)
        }

        override fun onCharacteristicRead(
            g: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                applyCharacteristicValue(characteristic.uuid, value)
            }
            processNextRead(g)
        }

        @Deprecated("Deprecated in API 33+")
        override fun onCharacteristicRead(
            g: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                characteristic.value?.let { applyCharacteristicValue(characteristic.uuid, it) }
            }
            processNextRead(g)
        }

        override fun onCharacteristicChanged(
            g: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            applyCharacteristicValue(characteristic.uuid, value)
        }

        @Deprecated("Deprecated in API 33+")
        override fun onCharacteristicChanged(
            g: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            characteristic.value?.let { applyCharacteristicValue(characteristic.uuid, it) }
        }

        override fun onDescriptorWrite(
            g: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            processNextNotify(g)
        }
    }

    // ── Operation queues ─────────────────────────────────────────
    private val readQueue = mutableListOf<BluetoothGattCharacteristic>()
    private val notifyQueue = mutableListOf<BluetoothGattCharacteristic>()

    private fun processNextRead(g: BluetoothGatt) {
        if (readQueue.isNotEmpty()) {
            val c = readQueue.removeAt(0)
            g.readCharacteristic(c)
        } else {
            processNextNotify(g)
        }
    }

    private fun processNextNotify(g: BluetoothGatt) {
        if (notifyQueue.isEmpty()) {
            log("Ready — notifications subscribed")
            return
        }
        val c = notifyQueue.removeAt(0)
        g.setCharacteristicNotification(c, true)
        val desc = c.getDescriptor(BleUuids.CCCD) ?: run {
            processNextNotify(g)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeDescriptor(desc, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
        } else {
            @Suppress("DEPRECATION")
            desc.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            @Suppress("DEPRECATION")
            g.writeDescriptor(desc)
        }
    }

    // ── Value mapping ────────────────────────────────────────────
    private fun characteristicName(uuid: java.util.UUID): String = when (uuid) {
        BleUuids.TAIL_LIGHT_MODE -> "Tail Light"
        BleUuids.LEFT_INDICATOR -> "Left Indicator"
        BleUuids.RIGHT_INDICATOR -> "Right Indicator"
        BleUuids.HAZARD -> "Hazard"
        else -> uuid.toString().take(8)
    }

    private fun applyCharacteristicValue(uuid: java.util.UUID, value: ByteArray) {
        if (value.isEmpty()) return
        val v = value[0].toInt() and 0xFF
        when (uuid) {
            BleUuids.TAIL_LIGHT_MODE -> _tailLightMode.value = v
            BleUuids.LEFT_INDICATOR  -> _leftIndicator.value = v != 0
            BleUuids.RIGHT_INDICATOR -> _rightIndicator.value = v != 0
            BleUuids.HAZARD          -> _hazard.value = v != 0
        }
    }

    // ── Write helpers ────────────────────────────────────────────
    fun writeTailLightMode(mode: Int) {
        writeCharacteristic(BleUuids.TAIL_LIGHT_MODE, byteArrayOf(mode.toByte()))
        log("→ Tail Light = $mode")
    }

    fun writeLeftIndicator(on: Boolean) {
        writeCharacteristic(BleUuids.LEFT_INDICATOR, byteArrayOf(if (on) 1 else 0))
        log("→ Left Indicator = ${if (on) "ON" else "OFF"}")
    }

    fun writeRightIndicator(on: Boolean) {
        writeCharacteristic(BleUuids.RIGHT_INDICATOR, byteArrayOf(if (on) 1 else 0))
        log("→ Right Indicator = ${if (on) "ON" else "OFF"}")
    }

    fun writeHazard(on: Boolean) {
        writeCharacteristic(BleUuids.HAZARD, byteArrayOf(if (on) 1 else 0))
        log("→ Hazard = ${if (on) "ON" else "OFF"}")
    }

    private fun writeCharacteristic(uuid: java.util.UUID, payload: ByteArray) {
        val g = gatt ?: return
        val service = g.getService(BleUuids.SERVICE) ?: return
        val char = service.getCharacteristic(uuid) ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeCharacteristic(
                char, payload, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            )
        } else {
            @Suppress("DEPRECATION")
            char.value = payload
            char.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            @Suppress("DEPRECATION")
            g.writeCharacteristic(char)
        }
    }

    fun destroy() {
        stopScan()
        disconnect()
    }
}
