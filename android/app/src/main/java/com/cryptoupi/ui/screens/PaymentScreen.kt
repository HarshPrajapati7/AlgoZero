package com.cryptoupi.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cryptoupi.viewmodel.PaymentUiState
import com.cryptoupi.viewmodel.TransactionItem
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    state: PaymentUiState,
    onPayeeAddressChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onTargetDeviceAddressChange: (String) -> Unit,
    onStartReceiver: () -> Unit,
    onScanForReceivers: () -> Unit,
    onSendPayment: () -> Unit,
    onSyncPendingClaims: () -> Unit,
    onStopBle: () -> Unit,
    onRefreshOnChain: () -> Unit,
) {
    var showSendSheet by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            BottomNav(selectedTab, onSelectTab = { selectedTab = it })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> HomeDashboard(state, onSend = { showSendSheet = true }, onRefresh = onRefreshOnChain)
                1 -> NetworkTab(state, onScan = onScanForReceivers, onReceive = onStartReceiver, onStop = onStopBle, onSelectDevice = onTargetDeviceAddressChange)
                2 -> HistoryTab(state)
                3 -> ProfileTab(state, onSync = onSyncPendingClaims)
            }
        }

        if (showSendSheet) {
            ModalBottomSheet(
                onDismissRequest = { showSendSheet = false },
                containerColor = Color.White,
                dragHandle = { BottomSheetDefaults.DragHandle() }
            ) {
                SendSheet(
                    state = state,
                    onPayeeAddressChange = onPayeeAddressChange,
                    onAmountChange = onAmountChange,
                    onTargetDeviceAddressChange = onTargetDeviceAddressChange,
                    onSendPayment = {
                        onSendPayment()
                        showSendSheet = false
                    },
                )
            }
        }
    }
}

@Composable
private fun HomeDashboard(
    state: PaymentUiState,
    onSend: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Hello, node",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "AlgoZero",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Icon(
                imageVector = ImageVector.vectorResource(id = com.cryptoupi.R.drawable.ic_algorand_mark),
                contentDescription = "Algorand",
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Balance Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Column(
                modifier = Modifier.padding(28.dp)
            ) {
                Text(
                    text = "Available Balance",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = state.lockedBalance,
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = " ALGO",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onSend,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(id = com.cryptoupi.R.drawable.ic_algorand_mark),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSecondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send ALGO", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Quick Stats Bento
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            StatCard(
                modifier = Modifier.weight(1f),
                title = "Pending",
                value = state.pendingCount.toString(),
                icon = Icons.Default.Timer,
                containerColor = MaterialTheme.colorScheme.tertiary
            )
            StatCard(
                modifier = Modifier.weight(1f),
                title = "Network",
                value = if (state.networkStatusLabel.contains("online", true)) "Online" else "Offline",
                icon = if (state.networkStatusLabel.contains("online", true)) Icons.Default.Wifi else Icons.Default.WifiOff,
                containerColor = Color(0xFFE8EAF6) // Light Indigo
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Recent Activity", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        if (state.transactionHistory.isEmpty()) {
            EmptyState("No recent transactions")
        } else {
            state.transactionHistory.take(5).forEach { item ->
                HistoryItem(item)
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun NetworkTab(
    state: PaymentUiState,
    onScan: () -> Unit,
    onReceive: () -> Unit,
    onStop: () -> Unit,
    onSelectDevice: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Text("Offline Network", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Connect with nearby AlgoZero nodes via BLE", style = MaterialTheme.typography.bodyLarge)
        
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Status: ${state.status}",
            style = MaterialTheme.typography.bodyMedium,
            color = if (state.status.contains("Error", true)) Color.Red else MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(24.dp))

        // My ID Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("YOUR NODE ID", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    state.myDeviceName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Share this ID with the sender",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onReceive,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary)
            ) {
                Text("Allow Receive", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onScan,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Find Nodes", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        Text("Nearby Nodes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        if (state.discoveredReceivers.isEmpty()) {
            EmptyState("Scanning for nearby devices...")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.discoveredReceivers) { device ->
                    DeviceRow(
                        name = device.displayName,
                        isSelected = state.targetDeviceAddressInput == device.address
                    ) {
                        onSelectDevice(device.address)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryTab(state: PaymentUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Text("Transaction History", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        if (state.transactionHistory.isEmpty()) {
            EmptyState("Your transaction history is empty")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.transactionHistory) { item ->
                    HistoryItem(item)
                }
            }
        }
    }
}

@Composable
private fun ProfileTab(state: PaymentUiState, onSync: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Text("Account Details", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(32.dp))

        InfoSection("Settlement Address", state.settlementAddress.ifBlank { "Not configured" })
        InfoSection("Wallet Status", state.status)
        InfoSection("Protocol Mode", state.settlementModeLabel)
        InfoSection("Next Secure Nonce", state.nextNonce.toString())

        Spacer(modifier = Modifier.height(40.dp))

        if (state.pendingCount > 0) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Sync Required", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("You have ${state.pendingCount} offline claims waiting for on-chain settlement.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onSync,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Settle On-Chain Now")
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoSection(title: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Text(text = title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
        HorizontalDivider(modifier = Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.surfaceVariant)
    }
}

@Composable
private fun StatCard(modifier: Modifier, title: String, value: String, icon: ImageVector, containerColor: Color) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.labelLarge)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HistoryItem(item: TransactionItem) {
    val formatter = remember { SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (item.isSent) Color(0xFFFFEBEE) else Color(0xFFE8F5E9)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.isSent) Icons.Default.ArrowForward else Icons.Default.ArrowBack,
                    contentDescription = null,
                    tint = if (item.isSent) Color(0xFFD32F2F) else Color(0xFF388E3C),
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (item.isSent) "Sent ALGO" else "Received ALGO",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatter.format(Date(item.timestamp)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = (if (item.isSent) "-" else "+") + item.amount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (item.isSent) Color(0xFFD32F2F) else Color(0xFF388E3C)
            )
        }
    }
}

@Composable
private fun DeviceRow(name: String, isSelected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Devices, contentDescription = null)
            Spacer(modifier = Modifier.width(16.dp))
            Text(name, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.weight(1f))
            if (isSelected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun EmptyState(text: String) {
    Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun BottomNav(selectedTab: Int, onSelectTab: (Int) -> Unit) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp
    ) {
        NavigationBarItem(
            icon = { Icon(if (selectedTab == 0) Icons.Default.Home else Icons.Outlined.Home, null) },
            selected = selectedTab == 0,
            onClick = { onSelectTab(0) },
            colors = NavigationBarItemDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.secondary,
                selectedIconColor = MaterialTheme.colorScheme.onSecondary
            )
        )
        NavigationBarItem(
            icon = { Icon(if (selectedTab == 1) Icons.Default.Radar else Icons.Outlined.Radar, null) },
            selected = selectedTab == 1,
            onClick = { onSelectTab(1) },
            colors = NavigationBarItemDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.secondary,
                selectedIconColor = MaterialTheme.colorScheme.onSecondary
            )
        )
        NavigationBarItem(
            icon = { Icon(if (selectedTab == 2) Icons.Default.History else Icons.Outlined.History, null) },
            selected = selectedTab == 2,
            onClick = { onSelectTab(2) },
            colors = NavigationBarItemDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.secondary,
                selectedIconColor = MaterialTheme.colorScheme.onSecondary
            )
        )
        NavigationBarItem(
            icon = { Icon(if (selectedTab == 3) Icons.Default.Settings else Icons.Outlined.Settings, null) },
            selected = selectedTab == 3,
            onClick = { onSelectTab(3) },
            colors = NavigationBarItemDefaults.colors(
                indicatorColor = MaterialTheme.colorScheme.secondary,
                selectedIconColor = MaterialTheme.colorScheme.onSecondary
            )
        )
    }
}

@Composable
private fun SendSheet(
    state: PaymentUiState,
    onPayeeAddressChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onTargetDeviceAddressChange: (String) -> Unit,
    onSendPayment: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .padding(bottom = 16.dp)
            .windowInsetsPadding(WindowInsets.ime)
    ) {
        Text("Send Payment", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = state.payeeAddressInput,
            onValueChange = onPayeeAddressChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Recipient Address") },
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = state.amountInput,
            onValueChange = onAmountChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Amount (ALGO)") },
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = state.targetDeviceAddressInput,
            onValueChange = onTargetDeviceAddressChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Target Receiver BLE ID") },
            shape = RoundedCornerShape(16.dp)
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onSendPayment,
            enabled = state.senderModeReady && state.bluetoothPermissionGranted,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) {
            Text("Confirm & Send", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}
