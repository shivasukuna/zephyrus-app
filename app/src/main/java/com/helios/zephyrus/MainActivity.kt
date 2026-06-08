@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.helios.zephyrus

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.helios.zephyrus.ble.BleLogEntry
import com.helios.zephyrus.ble.ConnectionState
import com.helios.zephyrus.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZephyrusTheme {
                MainScreen()
            }
        }
    }
}

sealed class NavItem(val title: String) {
    object Home : NavItem("connectivity")
    object Preset : NavItem("Preset")
    object Animation : NavItem("Tail Lights")
    object Settings : NavItem("Indicators")
    object Drl : NavItem("DRL")
    object Underglow : NavItem("Underglow")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: ZephyrusViewModel = viewModel()) {

    var selected by remember { mutableStateOf<NavItem>(NavItem.Home) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // ── Runtime permission handling ──────────────────────────────
    val blePermissions = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            add(Manifest.permission.ACCESS_FINE_LOCATION)
        }.toTypedArray()
    }

    var permissionsGranted by remember {
        mutableStateOf(
            blePermissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        permissionsGranted = results.values.all { it }
        // Try auto-connect after permissions are granted
        if (permissionsGranted) {
            vm.tryAutoConnect()
        }
    }

    // Request permissions on first launch
    LaunchedEffect(Unit) {
        if (!permissionsGranted) {
            permissionLauncher.launch(blePermissions)
        } else {
            // Permissions already granted — try auto-connect
            vm.tryAutoConnect()
        }
    }

    // ── Start/stop foreground service based on connection ─────────
    val connectionState by vm.connectionState.collectAsState()
    LaunchedEffect(connectionState) {
        val intent = Intent(context, BleConnectionService::class.java)
        when (connectionState) {
            ConnectionState.CONNECTED -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
            ConnectionState.DISCONNECTED -> {
                try { context.stopService(intent) } catch (_: Exception) {}
            }
            else -> { /* CONNECTING — do nothing */ }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(300.dp),
                drawerContainerColor = DarkBg, drawerContentColor = TextPrimary
            ) {

                Text(
                    "Zephyrus Configuration",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(16.dp)
                )

                Spacer(Modifier.height(12.dp))

                NavigationDrawerItem(
                    label = {
                        Text(
                            "connectivity".uppercase(),
                            letterSpacing = 1.sp
                        )
                    },
                    selected = selected == NavItem.Home,
                    onClick = {
                        scope.launch {
                            launch { drawerState.close() }
                            delay(150)
                            selected = NavItem.Home
                        }
                    },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_control),
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    shape = RoundedCornerShape(8.dp),

                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = SurfaceVariant,
                        unselectedContainerColor = Color.Transparent,
                        selectedTextColor = TextPrimary,
                        unselectedTextColor = TextPrimary,
                        selectedIconColor = TextPrimary,
                        unselectedIconColor = TextPrimary
                    ),

                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                NavigationDrawerItem(
                    label = { Text("Preset".uppercase(), letterSpacing = 1.sp) },
                    selected = selected == NavItem.Preset,
                    onClick = {
                        scope.launch {
                            launch { drawerState.close() }
                            delay(150)
                            selected = NavItem.Preset
                        }
                    },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_control), // TODO: replace with custom Preset icon
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                NavigationDrawerItem(
                    label = { Text("Tail Lights".uppercase()) },
                    selected = selected == NavItem.Animation,
                    onClick = {
                        scope.launch {
                            launch { drawerState.close() }
                            delay(150)
                            selected = NavItem.Animation
                        }
                    },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_tail),
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                NavigationDrawerItem(
                    label = { Text("Indicators".uppercase()) },
                    selected = selected == NavItem.Settings,
                    onClick = {
                        scope.launch {
                            launch { drawerState.close() }
                            delay(150)
                            selected = NavItem.Settings
                        }
                    },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_indi1),
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                NavigationDrawerItem(
                    label = { Text("DRL".uppercase()) },
                    selected = selected == NavItem.Drl,
                    onClick = {
                        scope.launch {
                            launch { drawerState.close() }
                            delay(150)
                            selected = NavItem.Drl
                        }
                    },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_control), // TODO: replace with custom DRL icon
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )

                NavigationDrawerItem(
                    label = { Text("Underglow".uppercase()) },
                    selected = selected == NavItem.Underglow,
                    onClick = {
                        scope.launch {
                            launch { drawerState.close() }
                            delay(150)
                            selected = NavItem.Underglow
                        }
                    },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_control), // TODO: replace with custom Underglow icon
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                )
            }
        }
    ) {

        Scaffold(
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = DarkBg,
                        titleContentColor = TextPrimary,
                        navigationIconContentColor = TextPrimary
                    ),
                    title = {
                        Text(
                            selected.title,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            scope.launch { drawerState.open() }
                        }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menu")
                        }
                    }
                )
            }
        ) { padding ->

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (selected) {
                    NavItem.Home -> HomeScreen(vm, permissionsGranted) {
                        permissionLauncher.launch(blePermissions)
                    }
                    NavItem.Preset -> PresetScreen(vm)
                    NavItem.Animation -> AnimationScreen(vm)
                    NavItem.Settings -> SettingsScreen(vm)
                    NavItem.Drl -> DrlScreen(vm)
                    NavItem.Underglow -> UnderglowScreen(vm)
                }
            }
        }
    }
}


// ═══════════════════════════════════════════════════════════════════
//  HOME SCREEN — Connectivity + Log
// ═══════════════════════════════════════════════════════════════════

@SuppressLint("MissingPermission")
@Composable
fun HomeScreen(
    vm: ZephyrusViewModel,
    permissionsGranted: Boolean,
    onRequestPermissions: () -> Unit = {}
) {

    val connectionState by vm.connectionState.collectAsState()
    val isScanning by vm.isScanning.collectAsState()
    val devices by vm.discoveredDevices.collectAsState()
    val deviceName by vm.connectedDeviceName.collectAsState()
    val logEntries by vm.logEntries.collectAsState()

    val isConnected = connectionState == ConnectionState.CONNECTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ── Connection card ──────────────────────────────────────
        ConnectionCard(isConnected, deviceName)

        // ── Action buttons ───────────────────────────────────────
        when {
            isConnected -> {
                Button(
                    onClick = { vm.disconnect() },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFc70000),
                        contentColor = Color.White
                    )
                ) {
                    Text("DISCONNECT", letterSpacing = 1.sp)
                }
            }
            connectionState == ConnectionState.CONNECTING -> {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LoadingIndicator(
                            modifier = Modifier.size(24.dp),
                            color = TextPrimary
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("CONNECTING...", letterSpacing = 1.sp)
                    }
                }
            }
            else -> {
                Button(
                    onClick = {
                        if (permissionsGranted) {
                            if (isScanning) vm.stopScan() else vm.startScan()
                        } else {
                            onRequestPermissions()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isScanning) SurfaceVariant else Primary,
                        contentColor = if (isScanning) TextPrimary else OnPrimary
                    )
                ) {
                    if (isScanning) {
                        LoadingIndicator(
                            modifier = Modifier.size(20.dp),
                            color = TextPrimary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("SCANNING...", letterSpacing = 1.sp)
                    } else {
                        Text("SCAN", letterSpacing = 1.sp)
                    }
                }
            }
        }

        // ── Discovered devices list ──────────────────────────────
        if (devices.isNotEmpty() && !isConnected) {
            Text(
                "DEVICES FOUND",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                letterSpacing = 1.sp
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                items(devices) { device ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.connect(device) }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    device.name ?: "Unknown",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    device.address,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary.copy(alpha = 0.5f)
                                )
                            }
                            Text(
                                "CONNECT",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF4CAF50),
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }
        }

        // ── Event Log ────────────────────────────────────────────
        if (logEntries.isNotEmpty()) {
            Text(
                "EVENT LOG",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary.copy(alpha = 0.5f),
                letterSpacing = 1.sp
            )

            BleLogPanel(logEntries, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun BleLogPanel(logEntries: List<BleLogEntry>, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()

    // Snap-scroll to bottom on new entries (no animation = no lag)
    LaunchedEffect(logEntries.size) {
        if (logEntries.isNotEmpty()) {
            listState.scrollToItem(logEntries.size - 1)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(
                count = logEntries.size,
                key = { it }
            ) { index ->
                val entry = logEntries[index]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = entry.timestamp,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary.copy(alpha = 0.4f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                    Text(
                        text = entry.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ConnectionCard(isConnected: Boolean, deviceName: String? = null) {

    val statusText = if (isConnected) "CONNECTED" else "DISCONNECTED"
    val dotColor = if (isConnected)
        Color(0xFF4CAF50) // green
    else
        Color(0xFFc70000) // red

    Card(
        colors = CardDefaults.cardColors(
            containerColor = Surface
        ),
        modifier = Modifier.fillMaxWidth().height(90.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            // Status dot
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(dotColor, shape = RoundedCornerShape(50))
            )

            Column {
                Text(
                    statusText,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Start,
                    letterSpacing = 1.sp
                )
                Text(
                    if (isConnected && deviceName != null) deviceName else "Zephyrus module",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}


// ═══════════════════════════════════════════════════════════════════
//  ANIMATION SCREEN — Tail Lights
// ═══════════════════════════════════════════════════════════════════

@Composable
fun AnimationScreen(vm: ZephyrusViewModel) {

    val connectionState by vm.connectionState.collectAsState()
    val currentMode by vm.tailLightMode.collectAsState()
    val isConnected = connectionState == ConnectionState.CONNECTED

    val modes = listOf(
        0 to "OFF",
        1 to "STATIC",
        2 to "BREATHING",
        3 to "SWEEP",
        4 to "PULSE"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!isConnected) {
            NotConnectedBanner()
        } else {
            Text(
                "TAIL LIGHT MODE",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                letterSpacing = 1.sp
            )

            modes.forEach { (mode, name) ->
                val isActive = currentMode == mode
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) SurfaceVariant else Surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .then(
                            if (isActive) Modifier.border(
                                1.dp,
                                Color(0xFF4CAF50),
                                RoundedCornerShape(12.dp)
                            ) else Modifier
                        )
                        .clickable { vm.setTailLightMode(mode) }
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            name,
                            style = MaterialTheme.typography.bodyLarge,
                            letterSpacing = 1.sp,
                            color = if (isActive) Color(0xFF4CAF50) else TextPrimary
                        )
                        if (isActive) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(
                                        Color(0xFF4CAF50),
                                        shape = RoundedCornerShape(50)
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}


// ═══════════════════════════════════════════════════════════════════
//  SETTINGS SCREEN — Indicators
// ═══════════════════════════════════════════════════════════════════

@Composable
fun SettingsScreen(vm: ZephyrusViewModel) {

    val connectionState by vm.connectionState.collectAsState()
    val leftOn by vm.leftIndicator.collectAsState()
    val rightOn by vm.rightIndicator.collectAsState()
    val hazardOn by vm.hazard.collectAsState()
    val isConnected = connectionState == ConnectionState.CONNECTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!isConnected) {
            NotConnectedBanner()
        } else {
            Text(
                "INDICATORS",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                letterSpacing = 1.sp
            )

            IndicatorRow(
                label = "LEFT INDICATOR",
                checked = leftOn,
                onCheckedChange = { vm.setLeftIndicator(it) },
                accentColor = Color(0xFF4CAF50)
            )

            IndicatorRow(
                label = "RIGHT INDICATOR",
                checked = rightOn,
                onCheckedChange = { vm.setRightIndicator(it) },
                accentColor = Color(0xFF4CAF50)
            )

            IndicatorRow(
                label = "HAZARD",
                checked = hazardOn,
                onCheckedChange = { vm.setHazard(it) },
                accentColor = Color(0xFFFF9800) // orange/amber
            )
        }
    }
}

@Composable
private fun IndicatorRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accentColor: Color
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                letterSpacing = 1.sp,
                color = TextPrimary
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = accentColor,
                    checkedTrackColor = accentColor.copy(alpha = 0.3f),
                    uncheckedThumbColor = TextPrimary.copy(alpha = 0.5f),
                    uncheckedTrackColor = Outline,
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
    }
}


// ═══════════════════════════════════════════════════════════════════
//  PRESET SCREEN
// ═══════════════════════════════════════════════════════════════════

@Composable
fun PresetScreen(vm: ZephyrusViewModel) {

    val connectionState by vm.connectionState.collectAsState()
    val isConnected = connectionState == ConnectionState.CONNECTED

    // Local preset state (will move to ViewModel later)
    var selectedPreset by remember { mutableStateOf("ride") } // "cinematic" or "ride"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!isConnected) {
            NotConnectedBanner()
        } else {
            Text(
                "SELECT MODE",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                letterSpacing = 1.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ── CINEMATIC ────────────────────────────────────
                val isCinematic = selectedPreset == "cinematic"
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCinematic) SurfaceVariant else Surface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .then(
                            if (isCinematic) Modifier.border(
                                1.dp,
                                Color(0xFF4CAF50),
                                RoundedCornerShape(12.dp)
                            ) else Modifier
                        )
                        .clickable { selectedPreset = "cinematic" }
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "CINEMATIC",
                                style = MaterialTheme.typography.bodyLarge,
                                letterSpacing = 1.sp,
                                color = if (isCinematic) Color(0xFF4CAF50) else TextPrimary
                            )
                            Text(
                                "Freestyle effects",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary.copy(alpha = 0.4f)
                            )
                        }
                    }
                }

                // ── RIDE ─────────────────────────────────────────
                val isRide = selectedPreset == "ride"
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isRide) SurfaceVariant else Surface
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .then(
                            if (isRide) Modifier.border(
                                1.dp,
                                Color(0xFF4CAF50),
                                RoundedCornerShape(12.dp)
                            ) else Modifier
                        )
                        .clickable { selectedPreset = "ride" }
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "RIDE",
                                style = MaterialTheme.typography.bodyLarge,
                                letterSpacing = 1.sp,
                                color = if (isRide) Color(0xFF4CAF50) else TextPrimary
                            )
                            Text(
                                "Saved settings",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }

            // Active mode indicator
            Card(
                colors = CardDefaults.cardColors(containerColor = Surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(20.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "ACTIVE PRESET",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary.copy(alpha = 0.5f),
                            letterSpacing = 1.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            selectedPreset.uppercase(),
                            style = MaterialTheme.typography.headlineSmall,
                            letterSpacing = 1.sp,
                            color = Color(0xFF4CAF50)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(Color(0xFF4CAF50), shape = RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}


// ═══════════════════════════════════════════════════════════════════
//  Shared Components
// ═══════════════════════════════════════════════════════════════════

@Composable
fun NotConnectedBanner() {
    Card(
        colors = CardDefaults.cardColors(containerColor = Surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            "Connect to a device first",
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary.copy(alpha = 0.5f),
            modifier = Modifier.padding(20.dp),
            textAlign = TextAlign.Center
        )
    }
}


// ═══════════════════════════════════════════════════════════════════
//  DRL SCREEN
// ═══════════════════════════════════════════════════════════════════

@Composable
fun DrlScreen(vm: ZephyrusViewModel) {

    val connectionState by vm.connectionState.collectAsState()
    val isConnected = connectionState == ConnectionState.CONNECTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!isConnected) {
            NotConnectedBanner()
        } else {
            Text(
                "DRL CONTROL",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                letterSpacing = 1.sp
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = Surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "DAYTIME RUNNING LIGHTS",
                        style = MaterialTheme.typography.bodyLarge,
                        letterSpacing = 1.sp,
                        color = TextPrimary
                    )
                    Text(
                        "Configure DRL brightness, color and patterns",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}


// ═══════════════════════════════════════════════════════════════════
//  UNDERGLOW SCREEN
// ═══════════════════════════════════════════════════════════════════

@Composable
fun UnderglowScreen(vm: ZephyrusViewModel) {

    val connectionState by vm.connectionState.collectAsState()
    val isConnected = connectionState == ConnectionState.CONNECTED

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!isConnected) {
            NotConnectedBanner()
        } else {
            Text(
                "UNDERGLOW CONTROL",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                letterSpacing = 1.sp
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = Surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "UNDERGLOW LIGHTS",
                        style = MaterialTheme.typography.bodyLarge,
                        letterSpacing = 1.sp,
                        color = TextPrimary
                    )
                    Text(
                        "Configure underglow color, effects and intensity",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}