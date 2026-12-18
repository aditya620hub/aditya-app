package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CustomerAccount
import com.example.data.OrderStatus
import com.example.data.PaymentRecord
import com.example.data.RuskOrder
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.SummaryKpiCard
import com.example.ui.theme.CrimsonPrimary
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
import com.example.viewmodel.AdminDashboardStats

@Composable
fun AdminDashboardAndOrdersTab(
    stats: AdminDashboardStats,
    orders: List<RuskOrder>,
    isBusy: Boolean,
    onUpdateOrder: (order: RuskOrder, newStatus: OrderStatus, vehicleNo: String, gstEnabled: Boolean, gstRate: Double) -> Unit,
    onOpenBill: (RuskOrder) -> Unit
) {
    var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var editingOrder by remember { mutableStateOf<RuskOrder?>(null) }

    val filteredOrders = remember(orders, statusFilter) {
        if (statusFilter == null) orders else orders.filter { it.statusEnum == statusFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 5 Summary KPI Cards required by prompt
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryKpiCard(
                    title = "Kul Aaye Orders",
                    value = "${stats.totalOrders}",
                    icon = Icons.Default.ShoppingBag,
                    accentColor = TandoorBrownTertiary,
                    containerColor = GoldenContainer,
                    modifier = Modifier.weight(1f)
                )
                SummaryKpiCard(
                    title = "Bhejne Baki Orders",
                    value = "${stats.pendingShipments}",
                    icon = Icons.Default.Schedule,
                    accentColor = StatusAmber,
                    containerColor = StatusAmberBg,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryKpiCard(
                    title = "Bheje Gaye Orders",
                    value = "${stats.completedShipments}",
                    icon = Icons.Default.CheckCircle,
                    accentColor = StatusGreen,
                    containerColor = StatusGreenBg,
                    modifier = Modifier.weight(1f)
                )
                SummaryKpiCard(
                    title = "Kul Aaya Paisa",
                    value = FormatUtils.formatRupees(stats.totalCollected),
                    icon = Icons.Default.Payments,
                    accentColor = StatusGreen,
                    containerColor = StatusGreenBg,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            SummaryKpiCard(
                title = "Market Mein Baki Paisa",
                value = FormatUtils.formatRupees(stats.totalMarketDue),
                icon = Icons.Default.AccountBalanceWallet,
                accentColor = StatusRed,
                containerColor = StatusRedBg,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Aaye Hue Orders",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("Sabhi (${orders.size})") }
                    )
                    OrderStatus.entries.forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st.labelHinglish) }
                        )
                    }
                }
            }
        }

        if (filteredOrders.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Is category mein abhi koi order nahi hai.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filteredOrders, key = { it.id }) { order ->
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = order.customerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Bill: ${order.billNumber}  •  ${FormatUtils.formatDate(order.createdAt?.toDate())}",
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
                            Row(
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

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = FormatUtils.formatRupees(order.grandTotal),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CrimsonPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onOpenBill(order) }) {
                                    Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Bill")
                                }
                                Button(
                                    onClick = { editingOrder = order },
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                                    modifier = Modifier.testTag("admin_update_order_${order.id}")
                                ) {
                                    Text("Status / Gaadi")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingOrder != null) {
        val ord = editingOrder!!
        var selectedStatus by remember(ord.id) { mutableStateOf(ord.statusEnum) }
        var vehicleNo by remember(ord.id) { mutableStateOf(ord.vehicleNumber) }
        var gstEnabled by remember(ord.id) { mutableStateOf(ord.gstEnabled) }
        var gstRate by remember(ord.id) { mutableDoubleStateOf(if (ord.gstRatePercent > 0) ord.gstRatePercent else 5.0) }

        AlertDialog(
            onDismissRequest = { editingOrder = null },
            title = { Text("Order Update Karein (${ord.billNumber})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Order Status Chunein:", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OrderStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                label = { Text(st.labelHinglish) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = vehicleNo,
                        onValueChange = { vehicleNo = it },
                        label = { Text("Gaadi Number (jaise BR-28G-4512)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CGST / SGST Lagayein", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = gstEnabled, onCheckedChange = { gstEnabled = it })
                    }
                    if (gstEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5.0, 12.0, 18.0).forEach { r ->
                                FilterChip(
                                    selected = gstRate == r,
                                    onClick = { gstRate = r },
                                    label = { Text("${r.toInt()}% GST") }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateOrder(ord, selectedStatus, vehicleNo, gstEnabled, if (gstEnabled) gstRate else 0.0)
                        editingOrder = null
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) {
                    Text("Save Karein")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingOrder = null }) {
                    Text("Radd Karein")
                }
            }
        )
    }
}

@Composable
fun AdminCustomersTab(
    customers: List<CustomerAccount>,
    orders: List<RuskOrder>,
    payments: List<PaymentRecord>,
    newlyCreatedCustomer: CustomerAccount?,
    isBusy: Boolean,
    onCreateCustomer: (shopName: String, mobile: String, address: String, gstin: String) -> Unit,
    onDismissNewCustomerDialog: () -> Unit,
    onRecordPayment: (customer: CustomerAccount, amount: Double, mode: String, note: String) -> Unit,
    onOpenBill: (RuskOrder) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedCustomer by remember { mutableStateOf<CustomerAccount?>(null) }

    val filtered = remember(customers, search) {
        if (search.isBlank()) customers
        else customers.filter {
            it.shopName.contains(search, ignoreCase = true) ||
                it.customerCode.contains(search, ignoreCase = true) ||
                it.mobile.contains(search, ignoreCase = true)
        }
    }

    // Keep selectedCustomer refreshed from live stream
    val activeDetailCustomer = remember(selectedCustomer, customers) {
        selectedCustomer?.let { sel -> customers.firstOrNull { it.id == sel.id } ?: sel }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Dukandar naam / ID khojein...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("admin_add_customer_button")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Naya")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Koi Dukandar nahi mila. Upar 'Naya' button se pehla Dukandar jodein.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { cust ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, WarmOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedCustomer = cust }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cust.shopName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "ID: ${cust.customerCode}  •  PIN: ${cust.linkPin}  •  Mob: ${cust.mobile}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = if (cust.linkedUid.isNotBlank()) StatusGreenBg else StatusAmberBg,
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = if (cust.linkedUid.isNotBlank()) "App Linked" else "Link Baki",
                                        color = if (cust.linkedUid.isNotBlank()) StatusGreen else StatusAmber,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Maal: ${cust.totalPacketsSupplied} Pkt", style = MaterialTheme.typography.bodySmall)
                                Text("Jama: ${FormatUtils.formatRupees(cust.totalPaidAmount)}", style = MaterialTheme.typography.bodySmall, color = StatusGreen, fontWeight = FontWeight.SemiBold)
                                Text("Baki: ${FormatUtils.formatRupees(cust.dueAmount)}", style = MaterialTheme.typography.bodySmall, color = StatusRed, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Customer Dialog
    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var mobile by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var gstin by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Naya Dukandar Jodein") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Dukan / Party ka Naam *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { mobile = it },
                        label = { Text("Mobile Number *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Address / Pata") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = gstin,
                        onValueChange = { gstin = it },
                        label = { Text("GSTIN / PAN / Aadhar") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateCustomer(name, mobile, address, gstin)
                        showAddDialog = false
                    },
                    enabled = !isBusy && name.isNotBlank() && mobile.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) {
                    Text("Account Banayein")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Radd Karein") }
            }
        )
    }

    // Newly Created Customer Login Credentials Dialog
    if (newlyCreatedCustomer != null) {
        AlertDialog(
            onDismissRequest = onDismissNewCustomerDialog,
            title = { Text("Dukandar Login ID Taiyar Hai!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${newlyCreatedCustomer.shopName} ko app mein login karne ke liye yeh details dein:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        color = GoldenContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Customer ID: ${newlyCreatedCustomer.customerCode}", fontWeight = FontWeight.Bold)
                            Text("Mobile No.: ${newlyCreatedCustomer.mobile}", fontWeight = FontWeight.Bold)
                            Text("4-Digit PIN: ${newlyCreatedCustomer.linkPin}", fontWeight = FontWeight.Bold, color = CrimsonPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onDismissNewCustomerDialog,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) {
                    Text("Theek Hai")
                }
            }
        )
    }

    // Customer Khata Detail + Payment Entry Dialog
    if (activeDetailCustomer != null) {
        val cust = activeDetailCustomer
        val custOrders = orders.filter { it.customerId == cust.id }
        val custPayments = payments.filter { it.customerId == cust.id }
        var showPayModal by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { selectedCustomer = null },
            title = { Text("${cust.shopName} — Khata") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ID: ${cust.customerCode}  •  PIN: ${cust.linkPin}", style = MaterialTheme.typography.labelMedium)
                    Text("Mob: ${cust.mobile}  •  ${cust.address}", style = MaterialTheme.typography.bodySmall)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Kul Maal Bheja:")
                                Text("${cust.totalPacketsSupplied} Packet", fontWeight = FontWeight.Bold)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Kul Bill:")
                                Text(FormatUtils.formatRupees(cust.totalBilledAmount), fontWeight = FontWeight.Bold)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Jama Payment:")
                                Text(FormatUtils.formatRupees(cust.totalPaidAmount), fontWeight = FontWeight.Bold, color = StatusGreen)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Baki Payment:")
                                Text(FormatUtils.formatRupees(cust.dueAmount), fontWeight = FontWeight.Bold, color = StatusRed)
                            }
                        }
                    }

                    Button(
                        onClick = { showPayModal = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Jama Payment Record Karein")
                    }

                    Text("Haal ke Orders (${custOrders.size}) & Payments (${custPayments.size}):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    custOrders.take(3).forEach { ord ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenBill(ord) }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${ord.billNumber} (${ord.statusEnum.labelHinglish})", style = MaterialTheme.typography.bodySmall)
                            Text(FormatUtils.formatRupees(ord.grandTotal), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedCustomer = null }) { Text("Band Karein") }
            }
        )

        if (showPayModal) {
            var amountText by remember { mutableStateOf("") }
            var mode by remember { mutableStateOf("CASH") }
            var note by remember { mutableStateOf("") }

            AlertDialog(
                onDismissRequest = { showPayModal = false },
                title = { Text("Jama Payment Daalein") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Party: ${cust.shopName}", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it },
                            label = { Text("Jama Amount (Rs.) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("CASH", "UPI", "BANK").forEach { m ->
                                FilterChip(
                                    selected = mode == m,
                                    onClick = { mode = m },
                                    label = { Text(m) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Note / Receipt No. (Optional)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    Button(
                        onClick = {
                            onRecordPayment(cust, amt, mode, note)
                            showPayModal = false
                        },
                        enabled = !isBusy && amt > 0.0,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
                    ) {
                        Text("Jama Karein")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPayModal = false }) { Text("Radd Karein") }
                }
            )
        }
    }
}
