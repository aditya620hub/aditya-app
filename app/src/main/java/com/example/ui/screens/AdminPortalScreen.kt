package com.example.ui.screens

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOut
import com.example.data.CompanyInfo
import com.example.data.RuskOrder
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.InvoicePreviewDialog
import com.example.ui.theme.CrimsonPrimary
import com.example.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortalScreen(
    userProfile: UserProfile,
    viewModel: AdminViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val productsState by viewModel.products.collectAsStateWithLifecycle()
    val customersState by viewModel.customers.collectAsStateWithLifecycle()
    val ordersState by viewModel.orders.collectAsStateWithLifecycle()
    val paymentsState by viewModel.payments.collectAsStateWithLifecycle()
    val rawMaterialsState by viewModel.rawMaterials.collectAsStateWithLifecycle()
    val rawLogs by viewModel.rawMaterialLogs.collectAsStateWithLifecycle()
    val workersState by viewModel.workers.collectAsStateWithLifecycle()
    val workerEntries by viewModel.workerEntries.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val newlyCreatedCustomer by viewModel.newlyCreatedCustomer.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedInvoiceOrder by remember { mutableStateOf<RuskOrder?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        if (actionMessage != null) {
            snackbarHostState.showSnackbar(actionMessage!!)
            viewModel.clearMessage()
        }
    }

    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val rawMaterials = (rawMaterialsState as? UiState.Success)?.data.orEmpty()
    val workers = (workersState as? UiState.Success)?.data.orEmpty()
    val stats = remember(orders, customers) { viewModel.computeStats(orders, customers) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = CompanyInfo.NAME,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Malik Panel • ${userProfile.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFEF3C7)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CrimsonPrimary,
                        titleContentColor = Color.White,
                        actionIconContentColor = Color.White
                    ),
                    actions = {
                        IconButton(
                            onClick = { signOut(credentialManager, scope) },
                            modifier = Modifier.testTag("admin_logout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout Karein")
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Default.Dashboard, contentDescription = "Hisab") },
                            label = { Text("Hisab") },
                            modifier = Modifier.testTag("admin_tab_dashboard")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.Groups, contentDescription = "Dukandar") },
                            label = { Text("Dukandar") },
                            modifier = Modifier.testTag("admin_tab_customers")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.Inventory2, contentDescription = "Stock/Rate") },
                            label = { Text("Stock") },
                            modifier = Modifier.testTag("admin_tab_stock")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Default.Engineering, contentDescription = "Mazdoor") },
                            label = { Text("Mazdoor") },
                            modifier = Modifier.testTag("admin_tab_workers")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Bill/Factory") },
                            label = { Text("Bills") },
                            modifier = Modifier.testTag("admin_tab_bills")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        NavigationRailItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.Default.Dashboard, contentDescription = "Hisab") },
                            label = { Text("Hisab") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.Groups, contentDescription = "Dukandar") },
                            label = { Text("Dukandar") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.Inventory2, contentDescription = "Stock/Rate") },
                            label = { Text("Stock") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            icon = { Icon(Icons.Default.Engineering, contentDescription = "Mazdoor") },
                            label = { Text("Mazdoor") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Bills") },
                            label = { Text("Bills") }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> AdminDashboardAndOrdersTab(
                        stats = stats,
                        orders = orders,
                        isBusy = isBusy,
                        onUpdateOrder = { ord, st, veh, gstOn, gstPct ->
                            viewModel.updateOrderStatus(ord, st, veh, gstOn, gstPct)
                        },
                        onOpenBill = { selectedInvoiceOrder = it }
                    )
                    1 -> AdminCustomersTab(
                        customers = customers,
                        orders = orders,
                        payments = payments,
                        newlyCreatedCustomer = newlyCreatedCustomer,
                        isBusy = isBusy,
                        onCreateCustomer = { name, mob, addr, gst ->
                            viewModel.createCustomer(name, mob, addr, gst)
                        },
                        onDismissNewCustomerDialog = { viewModel.dismissNewCustomerDialog() },
                        onRecordPayment = { cust, amt, mode, note ->
                            viewModel.recordPayment(cust, amt, mode, note)
                        },
                        onOpenBill = { selectedInvoiceOrder = it }
                    )
                    2 -> AdminStockAndRatesTab(
                        products = products,
                        rawMaterials = rawMaterials,
                        rawMaterialLogs = rawLogs,
                        isBusy = isBusy,
                        onUpdateProduct = { id, pkt, peti, perPeti, stock, photo, updatePhoto ->
                            viewModel.updateProduct(id, pkt, peti, perPeti, stock, photo, updatePhoto)
                        },
                        onRecordMaterialMovement = { mat, type, qty, note ->
                            viewModel.recordRawMaterialMovement(mat, type, qty, note)
                        },
                        onAddRawMaterial = { name, unit, stock, thresh ->
                            viewModel.addRawMaterial(name, unit, stock, thresh)
                        }
                    )
                    3 -> AdminWorkersTab(
                        workers = workers,
                        workerEntries = workerEntries,
                        isBusy = isBusy,
                        onAddWorker = { name, role, mob, wType, rate ->
                            viewModel.addWorker(name, role, mob, wType, rate)
                        },
                        onRecordWorkerEntry = { w, type, amt, note ->
                            viewModel.recordWorkerEntry(w, type, amt, note)
                        }
                    )
                    4 -> AdminBillingAndProfileTab(
                        customers = customers,
                        products = products,
                        orders = orders,
                        isBusy = isBusy,
                        onCreateBill = { cust, items, gstOn, gstPct, notes ->
                            viewModel.createAdminOrder(cust, items, gstOn, gstPct, notes)
                        },
                        onOpenBill = { selectedInvoiceOrder = it }
                    )
                }
            }
        }
    }

    if (selectedInvoiceOrder != null) {
        InvoicePreviewDialog(
            order = selectedInvoiceOrder!!,
            onDismiss = { selectedInvoiceOrder = null }
        )
    }
}
