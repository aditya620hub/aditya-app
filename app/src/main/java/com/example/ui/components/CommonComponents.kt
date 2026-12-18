package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.CompanyInfo
import com.example.data.OrderStatus
import com.example.data.ProductItem
import com.example.data.RuskOrder
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.GoldenContainer
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusBlueBg
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenBg
import com.example.ui.theme.TandoorBrownTertiary
import com.example.ui.theme.WarmOutline
import com.example.util.FormatUtils
import com.example.util.ImageUtils
import com.example.util.InvoicePdfGenerator
import java.util.Locale

@Composable
fun ProductPhotoImage(
    product: ProductItem,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val customBitmap = remember(product.customPhotoBase64) {
        ImageUtils.decodeBase64ToImageBitmap(product.customPhotoBase64)
    }
    if (customBitmap != null) {
        Image(
            bitmap = customBitmap,
            contentDescription = product.name,
            modifier = modifier,
            contentScale = contentScale
        )
    } else {
        val drawableRes = if (product.packType == "BIG") {
            R.drawable.product_big_pack
        } else {
            R.drawable.product_small_pack
        }
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = product.name,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

@Composable
fun OrderStatusPill(status: OrderStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        OrderStatus.PENDING -> StatusAmberBg to StatusAmber
        OrderStatus.PACKED -> StatusBlueBg to StatusBlue
        OrderStatus.DISPATCHED -> StatusGreenBg to StatusGreen
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50.dp)
    ) {
        Text(
            text = status.labelHinglish,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun SummaryKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CompanyDetailsCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, WarmOutline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(GoldenContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = CompanyInfo.NAME,
                        tint = CrimsonPrimary
                    )
                }
                Column {
                    Text(
                        text = CompanyInfo.NAME,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonPrimary
                    )
                    Text(
                        text = CompanyInfo.TAGLINE,
                        style = MaterialTheme.typography.bodySmall,
                        color = TandoorBrownTertiary
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = "Pata: ${CompanyInfo.ADDRESS}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "Mobile: ${CompanyInfo.PHONE_ALL}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "FSSAI: ${CompanyInfo.FSSAI_NO}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "GSTIN: ${CompanyInfo.GSTIN}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalance,
                        contentDescription = "Bank Details",
                        tint = TandoorBrownTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "${CompanyInfo.BANK_NAME} (${CompanyInfo.BANK_BRANCH})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "A/C: ${CompanyInfo.ACCOUNT_NO}  •  IFSC: ${CompanyInfo.IFSC_CODE}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InvoicePreviewDialog(
    order: RuskOrder,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (order.gstEnabled) "TAX INVOICE" else "BILL OF SUPPLY",
                        style = MaterialTheme.typography.titleLarge,
                        color = CrimsonPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Band Karein")
                    }
                }

                // Official Company Header Block
                Surface(
                    color = CrimsonPrimary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = CompanyInfo.NAME,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = CompanyInfo.TAGLINE,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFEF3C7),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = CompanyInfo.ADDRESS,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Mob: ${CompanyInfo.PHONE_ALL} | FSSAI: ${CompanyInfo.FSSAI_NO} | GSTIN: ${CompanyInfo.GSTIN}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Customer & Bill Metadata
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Bill No.: ${order.billNumber}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            Text("Date: ${FormatUtils.formatShortDate(order.createdAt?.toDate())}", style = MaterialTheme.typography.labelMedium)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text("Party: ${order.customerName}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                        Text("Address: ${order.customerAddress.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                        Text("Mob.: ${order.customerMobile} | GSTIN/PAN/Aadhar: ${order.customerGstin.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                        if (order.vehicleNumber.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp), tint = StatusGreen)
                                Text("Vehicle No.: ${order.vehicleNumber}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = StatusGreen)
                            }
                        }
                    }
                }

                // Line Items Table
                Surface(
                    border = BorderStroke(1.dp, WarmOutline),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(GoldenContainer)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text("S.N.", Modifier.weight(0.6f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text("Particulars", Modifier.weight(2.4f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text("HSN", Modifier.weight(0.9f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text("Qty.", Modifier.weight(1.1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Text("Rate", Modifier.weight(0.9f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                            Text("Amount", Modifier.weight(1.2f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                        }
                        order.items.forEachIndexed { idx, item ->
                            val unitTxt = if (item.unit == "PETI") "Peti" else "Pkt"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${idx + 1}", Modifier.weight(0.6f), style = MaterialTheme.typography.bodySmall)
                                Text(item.productName, Modifier.weight(2.4f), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                Text(item.hsnCode, Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall)
                                Text("${item.quantity} $unitTxt", Modifier.weight(1.1f), style = MaterialTheme.typography.bodySmall)
                                Text(String.format(Locale.US, "%.0f", item.rate), Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
                                Text(FormatUtils.formatRupees(item.amount), Modifier.weight(1.2f), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }

                // Totals & Words
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Value Before Tax", style = MaterialTheme.typography.bodySmall)
                            Text(FormatUtils.formatRupees(order.subtotal), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        if (order.gstEnabled) {
                            val half = order.gstRatePercent / 2.0
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("CGST ($half%)", style = MaterialTheme.typography.bodySmall)
                                Text(FormatUtils.formatRupees(order.cgstAmount), style = MaterialTheme.typography.bodySmall)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("SGST ($half%)", style = MaterialTheme.typography.bodySmall)
                                Text(FormatUtils.formatRupees(order.sgstAmount), style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("CGST / SGST", style = MaterialTheme.typography.bodySmall)
                                Text("0 (Bill of Supply)", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        HorizontalDivider(color = WarmOutline)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Grand Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = CrimsonPrimary)
                            Text(FormatUtils.formatRupees(order.grandTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = CrimsonPrimary)
                        }
                        Text(
                            text = "Rs. (In Words): ${FormatUtils.numberToIndianWords(order.grandTotal)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Bank & Jurisdiction Footer
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Bank: ${CompanyInfo.BANK_NAME} | A/C: ${CompanyInfo.ACCOUNT_NO} | IFSC: ${CompanyInfo.IFSC_CODE} | Branch: ${CompanyInfo.BANK_BRANCH}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text("• ${CompanyInfo.RETURN_POLICY}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("• ${CompanyInfo.JURISDICTION}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "For: ${CompanyInfo.NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.End)
                    )
                }

                // Action Buttons: PDF View, Print, Share
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { InvoicePdfGenerator.shareOrViewPdf(context, order) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("invoice_pdf_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF Dekhein")
                    }
                    OutlinedButton(
                        onClick = { InvoicePdfGenerator.printPdf(context, order) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("invoice_print_button")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Print")
                    }
                    IconButton(
                        onClick = { InvoicePdfGenerator.sharePdf(context, order) },
                        modifier = Modifier.testTag("invoice_share_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Bill Share Karein", tint = TandoorBrownTertiary)
                    }
                }
            }
        }
    }
}
