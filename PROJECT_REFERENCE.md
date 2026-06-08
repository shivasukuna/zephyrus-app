# Zephyrus Project Reference Manual

This document serves as a comprehensive reference for the Zephyrus Motorcycle Lighting System. It contains hardware wiring diagrams, ESP32 pin mappings, KTM 390 specific electrical considerations, BLE GATT protocol specifications, and application design principles for future development and reference by agent or human developers.

---

## 1. System Architecture

The Zephyrus system consists of three main components:
1. **Custom ESP32 Hardware Module**: Intercepts stock ECU signals, connects via BLE, and drives addressable LED strips.
2. **Zephyrus Android Controller App**: A custom Jetpack Compose application designed to configure presets, lighting modes, indicators, DRL, and underglow.
3. **Zephyrus Emulator App**: An Android application that simulates the ESP32 GATT server for rapid app development and testing.

```mermaid
graph TD
    subgraph KTM 390 Motorcycle
        ECU[KTM 390 ECU] -->|12V Signals| InterModule[Zephyrus ESP32 Module]
        Battery[12V Battery] -->|Power| InterModule
        InterModule -->|5V Data| TailLED[Tail Light LED Strip]
        InterModule -->|5V Data| IndL[Left Indicator LED Strip]
        InterModule -->|5V Data| IndR[Right Indicator LED Strip]
        InterModule -->|5V Data| DRL[DRL LED Strip]
        InterModule -->|5V Data| Underglow[Underglow LED Strip]
    end

    subgraph Mobile Devices
        App[Zephyrus Android Client] <-->|BLE GATT| InterModule
        Emulator[Zephyrus Emulator App] <-->|Simulated GATT| App
    end
```

---

## 2. Hardware & Electrical Specifications

The hardware sits as an **inline intercept module** (similar to Race Dynamics FlashX) between the main motorcycle ECU harness and the physical light clusters. It intercepts the stock signal lines transparently, enabling both manual/stock overrides and custom animations.

### Stock vs. Modified Intercept Layout
```
Stock:   Main ECU Harness <────────────────────────────────────────> Stock Lights
Modified: Main ECU Harness <─[12V to 3.3V Dividers]─> ESP32 <─[Level Shifters]─> Addressable LEDs
```

### Proposed ESP32 GPIO Pin Map
All physical light clusters use **addressable LEDs (WS2812B / SK6812)**, meaning they are controlled via single 5V digital signal lines instead of traditional power MOSFET switches.

| Signal Name | ESP32 GPIO | Signal Direction | Electrical Type | Description / Notes |
| :--- | :--- | :--- | :--- | :--- |
| **Tail Light In** | `GPIO 34` | Input | 12V (Scaled to 3.3V) | Reads stock tail light line (running light state) |
| **Brake Light In** | `GPIO 35` | Input | 12V (Scaled to 3.3V) | Reads stock brake switch voltage (high on brake) |
| **Left Ind. In** | `GPIO 32` | Input | 12V (Scaled to 3.3V) | Reads stock left turn signal trigger voltage |
| **Right Ind. In** | `GPIO 33` | Input | 12V (Scaled to 3.3V) | Reads stock right turn signal trigger voltage |
| **Tail LED Out** | `GPIO 25` | Output | 3.3V (Shifted to 5V) | Data line for rear tail / brake addressable LED strip |
| **Left Ind. Out** | `GPIO 26` | Output | 3.3V (Shifted to 5V) | Data line for left turn signal addressable LED strip |
| **Right Ind. Out**| `GPIO 27` | Output | 3.3V (Shifted to 5V) | Data line for right turn signal addressable LED strip |
| **DRL LED Out** | `GPIO 14` | Output | 3.3V (Shifted to 5V) | Data line for custom Daytime Running Lights LED strip |
| **Underglow Out** | `GPIO 13` | Output | 3.3V (Shifted to 5V) | Data line for under-motorcycle ambient lighting |

### Electrical Interfacing & Signal Conditioning
1. **Input Attenuation (12V to 3.3V)**:
   - Motorcycle signal wires carry active 12V–14.4V. ESP32 pins are strictly 3.3V-tolerant.
   - Use a simple **voltage divider** circuit for each input channel:
     - $R_1 = 10\text{ k}\Omega$, $R_2 = 3.3\text{ k}\Omega$
     - $V_{\text{out}} = V_{\text{in}} \times \frac{R_2}{R_1 + R_2} \approx 12\text{V} \times 0.248 = 2.97\text{V}$ (Safe High logic level)
   - Alternatively, optocouplers (e.g., PC817) can be used for complete electrical isolation.

2. **Output Logic Level Shifting (3.3V to 5V)**:
   - Addressable LEDs (WS2812B/SK6812) require 5V logic inputs. Driving them directly with 3.3V from the ESP32 can lead to flickering or signal drop-out.
   - A high-speed level shifter like the **SN74HCT125** or **74AHCT125** must shift the 3.3V output from GPIO 25, 26, 27, 14, and 13 up to 5V. Do *not* use slow bi-directional I2C level shifters (like the BSS138-based boards) as they distort the high-frequency 800kHz WS2812B control signal.

3. **Power Delivery**:
   - Power is sourced from the 12V motorcycle battery.
   - Stepped down to 5V using an **LM2596** or **MP1584** high-efficiency buck converter.
   - A **1000 µF capacitor** (6.3V or higher) should be placed directly across the 5V and GND terminals feeding the LED strips to absorb initial current surges.
   - A **330$\Omega$ to 470$\Omega$ resistor** must be placed in-line on each data signal between the level shifter outputs and the LED strip input pins to prevent signal reflections and protect the first LED.

### KTM 390 Specific Considerations
- **ECU Automatic Indicator Cut-off**:
  - The KTM 390 automatically turns off indicator flashing based on speed/distance calculations from the ECU.
  - Since the ESP32 intercepts the signal lines post-ECU, this auto-cancel behavior is preserved transparently. The ESP32 simply reads the state of the line; when the ECU cuts power, the ESP32 detects the signal line going low and deactivates indicator mode.
- **Bulb-out Detection & Hyper-flashing**:
  - The KTM 390 ECU measures current draw on indicator circuits. If the current draw is too low, the ECU assumes a bulb is blown, producing a dashboard warning and inducing hyper-flashing.
  - Because the ESP32's high-impedance voltage dividers draw negligible current (~1mA), the ECU will trigger a bulb-out fault.
  - **Remedy**: Place **10$\Omega$ to 25$\Omega$ load resistors** (rated for 25W or higher, metal-housed) in parallel across the left and right indicator input lines to ground, simulating the current draw of stock bulbs.

---

## 3. BLE GATT Protocol Specification

The Bluetooth Low Energy (BLE) interface allows the Android client app to send configuration data and manual control commands to the ESP32.

* **Primary Service UUID**: `0000ff00-0000-1000-8000-00805f9b34fb`

### GATT Characteristics

| UUID | Intended Purpose | Properties | Expected Payload Structure |
| :--- | :--- | :--- | :--- |
| `0000ff01-0000-1000-8000-00805f9b34fb` | **Tail Light Mode** | Read, Write | Single byte mode identifier (e.g., `0x00` = Solid, `0x01` = Breathe, `0x02` = Pulse, etc.) |
| `0000ff02-0000-1000-8000-00805f9b34fb` | **Left Indicator** | Write, Notify | Single byte boolean (`0x00` = Off, `0x01` = Sequential/On) |
| `0000ff03-0000-1000-8000-00805f9b34fb` | **Right Indicator** | Write, Notify | Single byte boolean (`0x00` = Off, `0x01` = Sequential/On) |
| `0000ff04-0000-1000-8000-00805f9b34fb` | **Hazard Light** | Write, Notify | Single byte boolean (`0x00` = Off, `0x01` = Hazard Animation Active) |

### Advertising Constraint
BLE advertising packets have a strict **31-byte limit**. The service UUID (16 bytes) and the device local name "Zephyrus Emulator" exceed 31 bytes when combined with standard header flags.
* **Implementation Details**: The service UUID is advertised in the primary advertising packet, while the complete local device name is set inside the **Scan Response** packet. The Android Client App is configured to scan for the service UUID or inspect scan response records to identify the peripheral correctly.

---

## 4. Preset Control Schemes

The system operates in one of two fundamental preset configurations:

1. **Ride Mode (Street Legal / Responsive)**:
   - This mode prioritizes motorcycle safety signals.
   - Any active lighting animations (e.g. ambient tail light patterns) are immediately overridden when the ESP32 detects the brake input (`GPIO 35`) or turn indicator inputs (`GPIO 32/33`) going high.
   - Indicators instantly play a sequential orange animation on the respective indicator strips.
   - Brakes instantly illuminate the entire tail light strip at full brightness in solid red.
   - DRL behaves as a clean white running light.

2. **Cinematic Mode (Showcase / Freestyle)**:
   - Designed for showcase or stationary display.
   - Custom effects, sweeps, multi-color patterns, and random styles can be active.
   - Traditional ECU inputs (brake, turn indicators) can be configured to either be ignored or trigger modified non-standard showcase animations.

---

## 5. Android Client App Architecture (`zephyrus-app`)

Located at: `c:\Users\Victus\Desktop\zephyrus-app`

### Strict UI Constraints & Styling Rules
- **No Emojis**: Emojis are strictly banned from the code and user interface. Use text or vector icons instead.
- **Typography**: Uses custom `Disket Bold` font for an industrial, technical look.
- **Theme Color Palette**:
  - Background (`DarkBg`): `#101010`
  - Cards & Elements (`Surface`): `#161616`
  - Active/Interactive Surface (`SurfaceVariant`): `#1E1E1E`
  - Text Primary (`TextPrimary`): `#C7C7C7`
  - Boarders / Grid Lines (`Outline`): `#2A2A2A`
  - Primary Accent (`Primary`): Clean, balanced red or white tint.

### Main Jetpack Compose View Hierarchy
The user interface is configured in `MainActivity.kt` using a custom Navigation Drawer.

- **Drawer Parallel Animation Pattern**:
  To prevent Jetpack Compose from canceling drawer closing transitions upon immediate state recomposition, the selected screen is updated only after a short delay:
  ```kotlin
  scope.launch {
      drawerState.close()
      delay(150) // Allow drawer slide close animation to complete parallelly
      selected = item
  }
  ```
- **Loading Animations**:
  Uses the shape-morphing `LoadingIndicator` from `material3:1.5.0-alpha20` instead of the generic `CircularProgressIndicator` during scanning and connection operations. Requires `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`.

### Core Application Files
- [MainActivity.kt](file:///c:/Users/Victus/Desktop/zephyrus-app/app/src/main/java/com/helios/zephyrus/MainActivity.kt): Navigation structure, connection cards, event logs, preset buttons, indicator toggle views, and placeholders for DRL / Underglow.
- [ZephyrusBleManager.kt](file:///c:/Users/Victus/Desktop/zephyrus-app/app/src/main/java/com/helios/zephyrus/ble/ZephyrusBleManager.kt): Manages low-level Android BluetoothGatt client actions, connection states, character writing, logging, and auto-reconnection by MAC address.
- [BleConnectionService.kt](file:///c:/Users/Victus/Desktop/zephyrus-app/app/src/main/java/com/helios/zephyrus/BleConnectionService.kt): Foreground Service that holds the Bluetooth connection active when the app is minimized. Bound and started during successful connections.
- [ZephyrusViewModel.kt](file:///c:/Users/Victus/Desktop/zephyrus-app/app/src/main/java/com/helios/zephyrus/ZephyrusViewModel.kt): Exposes StateFlows for UI status, triggers BLE actions, writes to SharedPreferences for saving the last connected MAC address, and hosts the event log array.

---

## 6. Emulator App Architecture (`zephyrus-emulator`)

Located at: `c:\Users\Victus\Desktop\zephyrus-emulator`

The Emulator app is built using the same aesthetic layout and acts as a BLE GATT Peripheral (GATT Server).

### Key Logic
- Spawns a GATT Server with Service UUID `ff00` and Characteristics `ff01` to `ff04`.
- Monitors writes from the client app.
- Updates an internal status dashboard showing virtual LED states (e.g. Left Turn: Active, Tail Light Mode: Breathe).
- Contains toggle switches to simulate ECU actions (e.g. pulling indicator pins high) which triggers GATT notifications back to the Android client.

---

## 7. Future Tasks Checklist
Future developer agents or human programmers should prioritize the following features:

- [ ] **Custom Icons**: Replace the generic `ic_control` placeholders on the navigation drawer with specific custom vector icons for DRL, Underglow, and Presets.
- [ ] **DRL Screen UI Implementation**: Build interactive brightness sliders, color-wheel selection, and pattern lists on the DRL screen, linking changes to new BLE characteristics if needed.
- [ ] **Underglow Screen UI Implementation**: Implement controls for Underglow strip color, flash speed, and effect lists.
- [ ] **Preset Mode Control Binding**: Connect the Cinematic and Ride buttons on the "Preset" screen to the ViewModel and transmit corresponding state commands to the ESP32.
- [ ] **ESP32 Firmware Development**: Write the C++/Arduino firmware utilizing `ESP32 BLE Arduino` and `FastLED` to translate GATT writes and hardware pins into physical lighting animations.
