package com.helios.zephyrus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.helios.zephyrus.ui.theme.ZephyrusTheme
import kotlinx.coroutines.launch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.helios.zephyrus.ui.theme.DarkBg
import com.helios.zephyrus.ui.theme.TextPrimary
import com.helios.zephyrus.ui.theme.Surface
import androidx.compose.ui.unit.sp
import com.helios.zephyrus.ui.theme.SurfaceVariant
import androidx.compose.foundation.background
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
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
    object Animation : NavItem("Tail Lights")
    object Settings : NavItem("Indicators")
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {

    var selected by remember { mutableStateOf<NavItem>(NavItem.Home) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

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
                        selected = NavItem.Home
                        scope.launch { drawerState.close() }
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
                    label = { Text("Tail Lights".uppercase()) },
                    selected = selected == NavItem.Animation,
                    onClick = {
                        selected = NavItem.Animation
                        scope.launch { drawerState.close() }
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
                        selected = NavItem.Settings
                        scope.launch { drawerState.close() }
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
                    NavItem.Home -> HomeScreen()
                    NavItem.Animation -> AnimationScreen()
                    NavItem.Settings -> SettingsScreen()
                }
            }
        }
    }
}


@Composable
fun HomeScreen() {
    var isConnected by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ConnectionCard(isConnected)

    }
}

@Composable
fun ConnectionCard(isConnected: Boolean) {

    val statusText = if (isConnected) "CONNECTED" else "DISCONNECTED"
    val dotColor = if (isConnected)
        Color(0xFF4CAF50) // green
    else
       Color(0xFFc70000) // gray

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
                .fillMaxHeight(),   // 🔥 important
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically   // 🔥 this fixes it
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
                    "Zephyrus module",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
@Composable
fun AnimationScreen() {
    Column(Modifier.padding(16.dp)) {
        Text("Animation", style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
fun SettingsScreen() {
    Column(Modifier.padding(16.dp)) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
    }
}