package com.helios.zephyrus.ble

import java.util.UUID

object BleUuids {
    val SERVICE: UUID          = UUID.fromString("0000ff00-0000-1000-8000-00805f9b34fb")
    val TAIL_LIGHT_MODE: UUID  = UUID.fromString("0000ff01-0000-1000-8000-00805f9b34fb")
    val LEFT_INDICATOR: UUID   = UUID.fromString("0000ff02-0000-1000-8000-00805f9b34fb")
    val RIGHT_INDICATOR: UUID  = UUID.fromString("0000ff03-0000-1000-8000-00805f9b34fb")
    val HAZARD: UUID           = UUID.fromString("0000ff04-0000-1000-8000-00805f9b34fb")

    /** Standard Client Characteristic Configuration Descriptor */
    val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
}
