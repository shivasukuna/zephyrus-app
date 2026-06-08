package com.helios.zephyrus

import android.app.Application
import android.bluetooth.BluetoothDevice
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.helios.zephyrus.ble.BleLogEntry
import com.helios.zephyrus.ble.ConnectionState
import com.helios.zephyrus.ble.ZephyrusBleManager
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ZephyrusViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val PREFS_NAME = "zephyrus_prefs"
        private const val KEY_LAST_DEVICE_ADDRESS = "last_device_address"
    }

    private val bleManager = ZephyrusBleManager(application.applicationContext)
    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ── Exposed state ────────────────────────────────────────────
    val isScanning: StateFlow<Boolean> = bleManager.isScanning
    val discoveredDevices: StateFlow<List<BluetoothDevice>> = bleManager.discoveredDevices
    val connectionState: StateFlow<ConnectionState> = bleManager.connectionState
    val connectedDeviceName: StateFlow<String?> = bleManager.connectedDeviceName

    val tailLightMode: StateFlow<Int> = bleManager.tailLightMode
    val leftIndicator: StateFlow<Boolean> = bleManager.leftIndicator
    val rightIndicator: StateFlow<Boolean> = bleManager.rightIndicator
    val hazard: StateFlow<Boolean> = bleManager.hazard

    val logEntries: StateFlow<List<BleLogEntry>> = bleManager.logEntries

    init {
        // Watch connection state to save device address on connect
        viewModelScope.launch {
            bleManager.connectedDeviceAddress.collect { address ->
                if (address != null) {
                    prefs.edit().putString(KEY_LAST_DEVICE_ADDRESS, address).apply()
                }
            }
        }
    }

    // ── Auto-connect ─────────────────────────────────────────────
    /** Try to reconnect to the last known device. Call after permissions are granted. */
    fun tryAutoConnect() {
        if (connectionState.value != ConnectionState.DISCONNECTED) return
        val savedAddress = prefs.getString(KEY_LAST_DEVICE_ADDRESS, null) ?: return
        bleManager.connectToAddress(savedAddress)
    }

    // ── Actions ──────────────────────────────────────────────────
    fun startScan() = bleManager.startScan()
    fun stopScan() = bleManager.stopScan()

    fun connect(device: BluetoothDevice) = bleManager.connect(device)
    fun disconnect() {
        bleManager.disconnect()
        // Clear saved address so we don't auto-connect after manual disconnect
        prefs.edit().remove(KEY_LAST_DEVICE_ADDRESS).apply()
    }

    fun setTailLightMode(mode: Int) = bleManager.writeTailLightMode(mode)
    fun setLeftIndicator(on: Boolean) = bleManager.writeLeftIndicator(on)
    fun setRightIndicator(on: Boolean) = bleManager.writeRightIndicator(on)
    fun setHazard(on: Boolean) = bleManager.writeHazard(on)

    override fun onCleared() {
        super.onCleared()
        bleManager.destroy()
    }
}
