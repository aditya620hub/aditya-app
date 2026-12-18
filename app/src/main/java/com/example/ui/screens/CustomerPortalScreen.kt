package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOut
import com.example.data.CompanyInfo
import com.example.data.CustomerAccount
import com.example.data.OrderLineItem
import com.example.data.OrderStatus
import com.example.data.PaymentRecord
import com.example.data.ProductItem
import com.example.data.RuskOrder
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.CompanyDetailsCard
import com.example.ui.components.InvoicePreviewDialog
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.ProductPhotoImage
import com.example.ui.components.SummaryKpiCard
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.GoldenAmberSecondary
import com.example.ui.theme.GoldenContainer
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusRedBg
import com.example.ui.theme.TandoorBrownTertiary
import com.example.ui.theme.WarmOutline
import com.example.util.FormatUtils
import com.example.viewmodel.CustomerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerPortalScreen(
    userProfile: UserProfile,
    viewModel: CustomerViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val productsState by viewModel.products.collectAsStateWithLifecycle()
    val profileState by viewModel.myProfile.collectAsStateWithLifecycle()
    val ordersState by viewModel.myOrders.collectAsStateWithLifecycle()
    val paymentsState by viewModel.myPayments.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedInvoiceOrder by remember { mutableStateOf<RuskOrder?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        if (actionMessage != null) {
            snackbarHostState.showSnackbar(actionMessage!!)
            viewModel.clearMessage()
        }
    }

    val customer = (profileState as? UiState.Success)?.data ?: CustomerAccount(
        id = userProfile.customerId,
        customerCode = userProfile.customerCode,
        shopName = userProfile.shopName,
        mobile = userProfile.mobile,
        linkedUid = userProfile.uid
    )
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()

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
                                text = customer.shopName.ifBlank { userProfile.shopName },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${CompanyInfo.NAME} • ID: ${customer.customerCode}",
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
                            modifier = Modifier.testTag("customer_logout_button")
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
                            icon = { Icon(Icons.Default.Dashboard, contentDescription = "Mera Khata") },
                            label = { Text("Mera Khata") },
                            modifier = Modifier.testTag("cust_tab_dashboard")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.AddShoppingCart, contentDescription = "Naya Order") },
                            label = { Text("Naya Order") },
                            modifier = Modifier.testTag("cust_tab_order")
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.History, contentDescription = "Purana Hisab") },
                            label = { Text("Hisab & Bill") },
                            modifier = Modifier.testTag("cust_tab_history")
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
                            icon = { Icon(Icons.Default.Dashboard, contentDescription = "Mera Khata") },
                            label = { Text("Mera Khata") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Default.AddShoppingCart, contentDescription = "Naya Order") },
                            label = { Text("Naya Order") }
                        )
                        NavigationRailItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Default.History, contentDescription = "Purana Hisab") },
                            label = { Text("Hisab & Bill") }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> CustomerDashboardTab(
                        customer = customer,
                        orders = orders,
                        onGoToOrder = { selectedTab = 1 },
                        onOpenBill = { selectedInvoiceOrder = it }
                    )
                    1 -> CustomerPlaceOrderTab(
                        customer = customer,
                        products = products,
                        isLoadingProducts = productsState is UiState.Loading,
                        isBusy = isBusy,
                        onSubmitOrder = { items, notes ->
                            viewModel.placeOrder(customer, items, notes) {
                                selectedTab = 2
                            }
                        }
                    )
                    2 -> CustomerHistoryTab(
                        orders = orders,
                        payments = payments,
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

@Composable
private fun CustomerDashboardTab(
    customer: CustomerAccount,
    orders: List<RuskOrder>,
    onGoToOrder: () -> Unit,
    onOpenBill: (RuskOrder) -> Unit
) {
    val pendingOrders = orders.filter { it.statusEnum != OrderStatus.DISPATCHED }
    val pendingPackets = pendingOrders.sumOf { it.totalPackets }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryKpiCard(
                    title = "Mera Kul Stock",
                    value = "${customer.totalPacketsSupplied} Pkt",
                    icon = Icons.Default.Inventory2,
                    accentColor = TandoorBrownTertiary,
                    containerColor = GoldenContainer,
                    modifier = Modifier.weight(1f)
                )
                SummaryKpiCard(
                    title = "Pending Order",
                    value = "${pendingOrders.size} ($pendingPackets Pkt)",
                    icon = Icons.Default.Schedule,
                    accentColor = StatusAmber,
                    containerColor = StatusAmberBg,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryKpiCard(
                    title = "Jama Payment",
                    value = FormatUtils.formatRupees(customer.totalPaidAmount),
                    icon = Icons.Default.Payments,
                    accentColor = StatusGreen,
                    containerColor = StatusGreenBg,
                    modifier = Modifier.weight(1f)
                )
                SummaryKpiCard(
                    title = "Baki Payment",
                    value = FormatUtils.formatRupees(customer.dueAmount),
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = StatusRed,
                    containerColor = StatusRedBg,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Button(
                onClick = onGoToOrder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("cust_quick_new_order_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.AddShoppingCart, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Naya Order Lagayein", style = MaterialTheme.typography.labelLarge)
            }
        }

        item {
            Text(
                text = "Aane Wale / Pending Orders",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (pendingOrders.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Abhi koi pending order nahi hai. Naya order lagane ke liye upar button dabayein.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(pendingOrders, key = { it.id }) { order ->
                CustomerOrderCard(order = order, onOpenBill = { onOpenBill(order) })
            }
        }

        item {
            CompanyDetailsCard()
        }
    }
}

@Composable
private fun CustomerPlaceOrderTab(
    customer: CustomerAccount,
    products: List<ProductItem>,
    isLoadingProducts: Boolean,
    isBusy: Boolean,
    onSubmitOrder: (List<OrderLineItem>, String) -> Unit
) {
    val qtyMap = remember { mutableStateMapOf<String, Int>() }
    val unitMap = remember { mutableStateMapOf<String, String>() }
    var notes by remember { mutableStateOf("") }

    val lineItems = products.mapNotNull { product ->
        val qty = qtyMap[product.id] ?: 0
        if (qty <= 0) null
        else {
            val unit = unitMap[product.id] ?: "PETI"
            val rate = if (unit == "PETI") product.petiRate else product.packetRate
            val packets = if (unit == "PETI") qty * product.packetsPerPeti else qty
            OrderLineItem(
                productId = product.id,
                productName = product.name,
                packType = product.packType,
                hsnCode = product.hsnCode,
                unit = unit,
                quantity = qty,
                packetsPerPeti = product.packetsPerPeti,
                totalPackets = packets,
                rate = rate,
                amount = rate * qty
            )
        }
    }
    val grandTotal = lineItems.sumOf { it.amount }
    val totalPackets = lineItems.sumOf { it.totalPackets }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Naya Order Lagayein",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonPrimary
                    )
                    Text(
                        text = "Live Factory Rate par Packet ya Peti chunein (${customer.shopName})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isLoadingProducts) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                items(products, key = { it.id }) { product ->
                    val currentUnit = unitMap[product.id] ?: "PETI"
                    val currentQty = qtyMap[product.id] ?: 0
                    val activeRate = if (currentUnit == "PETI") product.petiRate else product.packetRate

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, WarmOutline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProductPhotoImage(
                                    product = product,
                                    modifier = Modifier
                                        .size(86.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = product.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Packet Rate: ${FormatUtils.formatRupees(product.packetRate)}  |  Peti Rate: ${FormatUtils.formatRupees(product.petiRate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TandoorBrownTertiary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "1 Peti = ${product.packetsPerPeti} Packet  •  HSN: ${product.hsnCode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = currentUnit == "PETI",
                                        onClick = { unitMap[product.id] = "PETI" },
                                        label = { Text("Peti") }
                                    )
                                    FilterChip(
                                        selected = currentUnit == "PACKET",
                                        onClick = { unitMap[product.id] = "PACKET" },
                                        label = { Text("Packet") }
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (currentQty > 0) qtyMap[product.id] = currentQty - 1
                                        },
                                        modifier = Modifier.testTag("minus_${product.id}")
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Kam Karein")
                                    }
                                    Surface(
                                        color = GoldenContainer,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "$currentQty",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { qtyMap[product.id] = currentQty + 1 },
                                        modifier = Modifier.testTag("plus_${product.id}")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Badhayein", tint = CrimsonPrimary)
                                    }
                                }
                            }

                            if (currentQty > 0) {
                                val lineAmt = activeRate * currentQty
                                val linePkts = if (currentUnit == "PETI") currentQty * product.packetsPerPeti else currentQty
                                Text(
                                    text = "Total: $currentQty ${if (currentUnit == "PETI") "Peti" else "Packet"} ($linePkts Pkt) = ${FormatUtils.formatRupees(lineAmt)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StatusGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Delivery Note (Optional, jaise Subah bhejna hai)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
            }
        }

        AnimatedVisibility(visible = lineItems.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, WarmOutline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Kul Bill: ${FormatUtils.formatRupees(grandTotal)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CrimsonPrimary
                        )
                        Text(
                            text = "Kul $totalPackets Packets",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            onSubmitOrder(lineItems, notes)
                            qtyMap.clear()
                            notes = ""
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("submit_customer_order_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("Order Bhejein")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerHistoryTab(
    orders: List<RuskOrder>,
    payments: List<PaymentRecord>,
    onOpenBill: (RuskOrder) -> Unit
) {
    var showPayments by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = !showPayments,
                onClick = { showPayments = false },
                label = { Text("Mere Orders (${orders.size})") }
            )
            FilterChip(
                selected = showPayments,
                onClick = { showPayments = true },
                label = { Text("Jama Payments (${payments.size})") }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!showPayments) {
                if (orders.isEmpty()) {
                    item {
                        Text(
                            text = "Abhi tak koi order nahi lagaya gaya hai.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        CustomerOrderCard(order = order, onOpenBill = { onOpenBill(order) })
                    }
                }
            } else {
                if (payments.isEmpty()) {
                    item {
                        Text(
                            text = "Abhi tak koi jama payment record nahi hai.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    items(payments, key = { it.id }) { pay ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Jama (${pay.mode})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = FormatUtils.formatDate(pay.createdAt?.toDate()),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (pay.note.isNotBlank()) {
                                        Text(pay.note, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Text(
                                    text = "+ ${FormatUtils.formatRupees(pay.amount)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerOrderCard(
    order: RuskOrder,
    onOpenBill: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, WarmOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Bill: ${order.billNumber}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = FormatUtils.formatDate(order.createdAt?.toDate()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OrderStatusPill(order.statusEnum)
            }

            order.items.forEach { item ->
                val unitTxt = if (item.unit == "PETI") "Peti" else "Packet"
                Text(
                    text = "• ${item.productName}: ${item.quantity} $unitTxt (${FormatUtils.formatRupees(item.amount)})",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (order.vehicleNumber.isNotBlank()) {
                Surface(
                    color = StatusGreenBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.LocalShipping, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Gaadi No.: ${order.vehicleNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            color = StatusGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total: ${FormatUtils.formatRupees(order.grandTotal)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonPrimary
                )
                OutlinedButton(
                    onClick = onOpenBill,
                    modifier = Modifier.testTag("cust_view_bill_${order.id}")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Bill / PDF")
                }
            }
        }
    }
}
