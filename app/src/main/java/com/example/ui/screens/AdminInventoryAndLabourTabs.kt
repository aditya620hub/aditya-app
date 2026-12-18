package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CustomerAccount
import com.example.data.OrderLineItem
import com.example.data.ProductItem
import com.example.data.RawMaterialItem
import com.example.data.RawMaterialLog
import com.example.data.RuskOrder
import com.example.data.WorkerEntry
import com.example.data.WorkerProfile
import com.example.ui.components.CompanyDetailsCard
import com.example.ui.components.ProductPhotoImage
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
import com.example.util.ImageUtils

@Composable
fun AdminStockAndRatesTab(
    products: List<ProductItem>,
    rawMaterials: List<RawMaterialItem>,
    rawMaterialLogs: List<RawMaterialLog>,
    isBusy: Boolean,
    onUpdateProduct: (productId: String, packetRate: Double, petiRate: Double, perPeti: Int, readyStock: Int, photoB64: String?, updatePhoto: Boolean) -> Unit,
    onRecordMaterialMovement: (material: RawMaterialItem, entryType: String, qty: Double, note: String) -> Unit,
    onAddRawMaterial: (name: String, unit: String, initialStock: Double, minThreshold: Double) -> Unit
) {
    val context = LocalContext.current
    var editingProduct by remember { mutableStateOf<ProductItem?>(null) }
    var photoTargetProduct by remember { mutableStateOf<ProductItem?>(null) }
    var movementDialog by remember { mutableStateOf<Pair<RawMaterialItem, String>?>(null) }
    var showAddMaterialDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            val target = photoTargetProduct
            if (uri != null && target != null) {
                val base64 = ImageUtils.encodeUriToCompressedBase64(context, uri)
                if (base64 != null) {
                    onUpdateProduct(
                        target.id,
                        target.packetRate,
                        target.petiRate,
                        target.packetsPerPeti,
                        target.readyStockPackets,
                        base64,
                        true
                    )
                }
            }
            photoTargetProduct = null
        }
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Live Rate, Photo aur Taiyar Stock",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = CrimsonPrimary
            )
        }

        items(products, key = { it.id }) { prod ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, WarmOutline),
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
                            product = prod,
                            modifier = Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(prod.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Packet Rate: ${FormatUtils.formatRupees(prod.packetRate)}  |  Peti Rate: ${FormatUtils.formatRupees(prod.petiRate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TandoorBrownTertiary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Taiyar Stock: ${prod.readyStockPackets} Packet (${prod.packetsPerPeti} Pkt/Peti)",
                                style = MaterialTheme.typography.labelMedium,
                                color = StatusGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoTargetProduct = prod
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_change_photo_${prod.id}")
                        ) {
                            Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Photo Badlein")
                        }
                        Button(
                            onClick = { editingProduct = prod },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_edit_rate_${prod.id}")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Rate / Stock")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kachcha Maal (Raw Material)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = CrimsonPrimary
                )
                OutlinedButton(onClick = { showAddMaterialDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Naya Maal")
                }
            }
        }

        items(rawMaterials, key = { it.id }) { mat ->
            val isLow = mat.currentStock <= mat.minThreshold
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (isLow) StatusRed else MaterialTheme.colorScheme.outlineVariant),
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
                            Text(mat.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Bacha Stock: ${mat.currentStock} ${mat.unit}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isLow) StatusRed else StatusGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (isLow) {
                            Surface(color = StatusRedBg, shape = RoundedCornerShape(50.dp)) {
                                Row(
                                    Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = StatusRed, modifier = Modifier.size(14.dp))
                                    Text("Kam Stock", style = MaterialTheme.typography.labelSmall, color = StatusRed, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { movementDialog = mat to "IN" },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Stock Aaya")
                        }
                        OutlinedButton(
                            onClick = { movementDialog = mat to "OUT" },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Kharch Hua")
                        }
                    }
                }
            }
        }

        if (rawMaterialLogs.isNotEmpty()) {
            item {
                Text(
                    text = "Haal ka Stock Log",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(rawMaterialLogs.take(10), key = { it.id }) { log ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${log.materialName} (${if (log.entryType == "IN") "Aaya" else "Kharch"})",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "${if (log.entryType == "IN") "+" else "-"}${log.quantity} ${log.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (log.entryType == "IN") StatusGreen else StatusRed
                    )
                }
            }
        }
    }

    if (editingProduct != null) {
        val prod = editingProduct!!
        var pktRate by remember(prod.id) { mutableStateOf(prod.packetRate.toString()) }
        var petiRate by remember(prod.id) { mutableStateOf(prod.petiRate.toString()) }
        var perPeti by remember(prod.id) { mutableStateOf(prod.packetsPerPeti.toString()) }
        var readyStock by remember(prod.id) { mutableStateOf(prod.readyStockPackets.toString()) }

        AlertDialog(
            onDismissRequest = { editingProduct = null },
            title = { Text("${prod.name} Update Karein") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pktRate,
                        onValueChange = { pktRate = it },
                        label = { Text("1 Packet Rate (Rs.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = petiRate,
                        onValueChange = { petiRate = it },
                        label = { Text("1 Peti Rate (Rs.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = perPeti,
                        onValueChange = { perPeti = it },
                        label = { Text("1 Peti mein kitne Packet?") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = readyStock,
                        onValueChange = { readyStock = it },
                        label = { Text("Taiyar Stock (Total Packets)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProduct(
                            prod.id,
                            pktRate.toDoubleOrNull() ?: prod.packetRate,
                            petiRate.toDoubleOrNull() ?: prod.petiRate,
                            perPeti.toIntOrNull() ?: prod.packetsPerPeti,
                            readyStock.toIntOrNull() ?: prod.readyStockPackets,
                            null,
                            false
                        )
                        editingProduct = null
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) {
                    Text("Save Karein")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingProduct = null }) { Text("Radd Karein") }
            }
        )
    }

    if (movementDialog != null) {
        val (mat, entryType) = movementDialog!!
        var qtyText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        val title = if (entryType == "IN") "${mat.name} — Stock Aaya (+)" else "${mat.name} — Stock Kharch Hua (-)"

        AlertDialog(
            onDismissRequest = { movementDialog = null },
            title = { Text(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Matra (${mat.unit}) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Wajah / Bill Note (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val q = qtyText.toDoubleOrNull() ?: 0.0
                Button(
                    onClick = {
                        onRecordMaterialMovement(mat, entryType, q, note)
                        movementDialog = null
                    },
                    enabled = !isBusy && q > 0.0,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) {
                    Text("Update Karein")
                }
            },
            dismissButton = {
                TextButton(onClick = { movementDialog = null }) { Text("Radd Karein") }
            }
        )
    }

    if (showAddMaterialDialog) {
        var name by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("kg") }
        var initialStock by remember { mutableStateOf("0") }
        var minThresh by remember { mutableStateOf("20") }

        AlertDialog(
            onDismissRequest = { showAddMaterialDialog = false },
            title = { Text("Naya Kachcha Maal Jodein") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Maal ka Naam *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (kg / litre / roll)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = initialStock, onValueChange = { initialStock = it }, label = { Text("Abhi ka Stock") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = minThresh, onValueChange = { minThresh = it }, label = { Text("Alert Limit") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddRawMaterial(name, unit, initialStock.toDoubleOrNull() ?: 0.0, minThresh.toDoubleOrNull() ?: 20.0)
                        showAddMaterialDialog = false
                    },
                    enabled = !isBusy && name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) { Text("Jodein") }
            },
            dismissButton = { TextButton(onClick = { showAddMaterialDialog = false }) { Text("Radd Karein") } }
        )
    }
}

@Composable
fun AdminWorkersTab(
    workers: List<WorkerProfile>,
    workerEntries: List<WorkerEntry>,
    isBusy: Boolean,
    onAddWorker: (name: String, role: String, mobile: String, wageType: String, wageRate: Double) -> Unit,
    onRecordWorkerEntry: (worker: WorkerProfile, entryType: String, customAmount: Double, note: String) -> Unit
) {
    var showAddWorker by remember { mutableStateOf(false) }
    var paymentWorker by remember { mutableStateOf<WorkerProfile?>(null) }

    val totalDue = workers.sumOf { it.balanceDue }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = GoldenContainer),
                border = BorderStroke(1.dp, WarmOutline),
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
                        Text("Mazdoor Khata (${workers.size} Staff)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Kul Baki Majdoori: ${FormatUtils.formatRupees(totalDue)}", style = MaterialTheme.typography.bodyMedium, color = CrimsonPrimary, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { showAddWorker = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                        modifier = Modifier.testTag("admin_add_worker_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Naya")
                    }
                }
            }
        }

        if (workers.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Abhi koi Mazdoor add nahi hai. Upar 'Naya' button dabakar factory staff jodein.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(workers, key = { it.id }) { worker ->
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
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Engineering, contentDescription = null, tint = TandoorBrownTertiary)
                                Column {
                                    Text(worker.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${worker.role}  •  ${if (worker.wageType == "MONTHLY") "Mahina" else "Rozana"}: ${FormatUtils.formatRupees(worker.wageRate)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "Baki: ${FormatUtils.formatRupees(worker.balanceDue)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = StatusRed
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Kamai: ${FormatUtils.formatRupees(worker.totalEarned)}", style = MaterialTheme.typography.bodySmall, color = StatusGreen)
                            Text("Diya Gaya: ${FormatUtils.formatRupees(worker.totalPaid)}", style = MaterialTheme.typography.bodySmall)
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = { onRecordWorkerEntry(worker, "ATTENDANCE_FULL", 0.0, "Aaj Hazir") },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = StatusGreen)
                            ) { Text("Hazir") }

                            OutlinedButton(
                                onClick = { onRecordWorkerEntry(worker, "ATTENDANCE_HALF", 0.0, "Aadha Din") },
                                enabled = !isBusy
                            ) { Text("Aadha Din") }

                            OutlinedButton(
                                onClick = { onRecordWorkerEntry(worker, "ABSENT", 0.0, "Chhutti") },
                                enabled = !isBusy
                            ) { Text("Chhutti") }

                            Button(
                                onClick = { paymentWorker = worker },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Paisa Diya")
                            }
                        }
                    }
                }
            }
        }

        if (workerEntries.isNotEmpty()) {
            item {
                Text("Haal ki Haziri aur Advance Entries", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(workerEntries.take(12), key = { it.id }) { entry ->
                val label = when (entry.entryType) {
                    "ATTENDANCE_FULL" -> "Hazir (+${FormatUtils.formatRupees(entry.amountEarned)})"
                    "ATTENDANCE_HALF" -> "Aadha Din (+${FormatUtils.formatRupees(entry.amountEarned)})"
                    "ABSENT" -> "Chhutti"
                    else -> "Paisa Diya (-${FormatUtils.formatRupees(entry.amountPaid)})"
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${entry.workerName} • ${entry.dateLabel}", style = MaterialTheme.typography.bodySmall)
                    Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showAddWorker) {
        var name by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("") }
        var mobile by remember { mutableStateOf("") }
        var wageType by remember { mutableStateOf("DAILY") }
        var wageRate by remember { mutableStateOf("500") }

        AlertDialog(
            onDismissRequest = { showAddWorker = false },
            title = { Text("Naya Mazdoor Jodein") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Mazdoor ka Naam *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Kaam / Role (jaise Bhatti, Packing) *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("Mobile No.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = wageType == "DAILY", onClick = { wageType = "DAILY" }, label = { Text("Daily Majdoori") })
                        FilterChip(selected = wageType == "MONTHLY", onClick = { wageType = "MONTHLY" }, label = { Text("Monthly Tankhwa") })
                    }
                    OutlinedTextField(value = wageRate, onValueChange = { wageRate = it }, label = { Text("Rate (Rs.) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddWorker(name, role, mobile, wageType, wageRate.toDoubleOrNull() ?: 0.0)
                        showAddWorker = false
                    },
                    enabled = !isBusy && name.isNotBlank() && role.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) { Text("Jodein") }
            },
            dismissButton = { TextButton(onClick = { showAddWorker = false }) { Text("Radd Karein") } }
        )
    }

    if (paymentWorker != null) {
        val w = paymentWorker!!
        var amtText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { paymentWorker = null },
            title = { Text("${w.name} — Advance / Paisa Diya") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Baki Payment: ${FormatUtils.formatRupees(w.balanceDue)}", fontWeight = FontWeight.Bold, color = StatusRed)
                    OutlinedTextField(value = amtText, onValueChange = { amtText = it }, label = { Text("Diya Gaya Paisa (Rs.) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (Optional)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                val amt = amtText.toDoubleOrNull() ?: 0.0
                Button(
                    onClick = {
                        onRecordWorkerEntry(w, "PAYMENT", amt, note)
                        paymentWorker = null
                    },
                    enabled = !isBusy && amt > 0.0,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                ) { Text("Save Karein") }
            },
            dismissButton = { TextButton(onClick = { paymentWorker = null }) { Text("Radd Karein") } }
        )
    }
}

@Composable
fun AdminBillingAndProfileTab(
    customers: List<CustomerAccount>,
    products: List<ProductItem>,
    orders: List<RuskOrder>,
    isBusy: Boolean,
    onCreateBill: (CustomerAccount, List<OrderLineItem>, Boolean, Double, String) -> Unit,
    onOpenBill: (RuskOrder) -> Unit
) {
    var selectedCust by remember { mutableStateOf<CustomerAccount?>(null) }
    val qtyMap = remember { mutableStateMapOf<String, Int>() }
    val unitMap = remember { mutableStateMapOf<String, String>() }
    var gstEnabled by remember { mutableStateOf(false) } // Default: Bill of Supply (0% tax)
    var gstRate by remember { mutableDoubleStateOf(5.0) }
    var notes by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, WarmOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Naya Bill of Supply / Tax Invoice Banayein",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonPrimary
                    )
                    Text("1. Dukandar / Party Chunein:", style = MaterialTheme.typography.labelMedium)
                    if (customers.isEmpty()) {
                        Text("Pehle 'Dukandar' tab mein party add karein.", style = MaterialTheme.typography.bodySmall, color = StatusAmber)
                    } else {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            customers.forEach { c ->
                                FilterChip(
                                    selected = selectedCust?.id == c.id,
                                    onClick = { selectedCust = c },
                                    label = { Text(c.shopName) }
                                )
                            }
                        }
                    }

                    Text("2. Rusk Quantity Daalein:", style = MaterialTheme.typography.labelMedium)
                    products.forEach { p ->
                        val unit = unitMap[p.id] ?: "PETI"
                        val qty = qtyMap[p.id] ?: 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(selected = unit == "PETI", onClick = { unitMap[p.id] = "PETI" }, label = { Text("Peti (${FormatUtils.formatRupees(p.petiRate)})") })
                                    FilterChip(selected = unit == "PACKET", onClick = { unitMap[p.id] = "PACKET" }, label = { Text("Pkt (${FormatUtils.formatRupees(p.packetRate)})") })
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { if (qty > 0) qtyMap[p.id] = qty - 1 }) { Text("-") }
                                Text("$qty", fontWeight = FontWeight.Bold)
                                TextButton(onClick = { qtyMap[p.id] = qty + 1 }) { Text("+") }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("CGST / SGST Lagayein (Optional)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = gstEnabled, onCheckedChange = { gstEnabled = it })
                    }
                    if (gstEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5.0, 12.0, 18.0).forEach { r ->
                                FilterChip(selected = gstRate == r, onClick = { gstRate = r }, label = { Text("${r.toInt()}% GST") })
                            }
                        }
                    }

                    val items = products.mapNotNull { p ->
                        val q = qtyMap[p.id] ?: 0
                        if (q <= 0) null
                        else {
                            val u = unitMap[p.id] ?: "PETI"
                            val rate = if (u == "PETI") p.petiRate else p.packetRate
                            val pkts = if (u == "PETI") q * p.packetsPerPeti else q
                            OrderLineItem(p.id, p.name, p.packType, p.hsnCode, u, q, p.packetsPerPeti, pkts, rate, rate * q)
                        }
                    }

                    Button(
                        onClick = {
                            val cust = selectedCust ?: return@Button
                            onCreateBill(cust, items, gstEnabled, if (gstEnabled) gstRate else 0.0, notes)
                            qtyMap.clear()
                            notes = ""
                        },
                        enabled = !isBusy && selectedCust != null && items.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_generate_bill_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Bill Save Karein")
                    }
                }
            }
        }

        if (orders.isNotEmpty()) {
            item {
                Text("Haal ke Bills (Tap karke PDF Dekhein)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(orders.take(5), key = { it.id }) { ord ->
                OutlinedButton(
                    onClick = { onOpenBill(ord) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${ord.billNumber} • ${ord.customerName}")
                        Text(FormatUtils.formatRupees(ord.grandTotal), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            CompanyDetailsCard()
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, WarmOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.factory_team),
                        contentDescription = "SHREE DURGA FOOD PRODUCT Factory Team",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                        contentScale = ContentScale.Crop
                    )
                    Text(
                        text = "SHREE DURGA FOOD PRODUCT • Gopalganj Factory",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
