package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.CompanyInfo
import com.example.data.RuskOrder
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

object InvoicePdfGenerator {

    fun generatePdfFile(context: Context, order: RuskOrder): File {
        val doc = PdfDocument()
        // A4 at 72 dpi = 595 x 842
        val pageWidth = 595
        val pageHeight = 842
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)
        drawInvoice(page.canvas, order, pageWidth, pageHeight)
        doc.finishPage(page)

        val dir = File(context.cacheDir, "invoices").apply { mkdirs() }
        val safeBill = order.billNumber.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val file = File(dir, "Bill_${safeBill}.pdf")
        FileOutputStream(file).use { out ->
            doc.writeTo(out)
        }
        doc.close()
        return file
    }

    fun shareOrViewPdf(context: Context, order: RuskOrder) {
        val file = generatePdfFile(context, order)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(viewIntent, "Bill PDF Dekhein / Share Karein")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun sharePdf(context: Context, order: RuskOrder) {
        val file = generatePdfFile(context, order)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${CompanyInfo.NAME} - Bill ${order.billNumber}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Bill Share Karein")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun printPdf(context: Context, order: RuskOrder) {
        val file = generatePdfFile(context, order)
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("Bill_${order.billNumber}.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        printManager.print("Bill_${order.billNumber}", adapter, null)
    }

    private fun drawInvoice(canvas: Canvas, order: RuskOrder, pageWidth: Int, pageHeight: Int) {
        val left = 28f
        val right = pageWidth - 28f
        val width = right - left

        val borderPaint = Paint().apply {
            color = Color.rgb(93, 46, 15)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        val thinBorderPaint = Paint().apply {
            color = Color.rgb(180, 145, 110)
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val headerBgPaint = Paint().apply {
            color = Color.rgb(183, 28, 28)
            style = Paint.Style.FILL
        }
        val subHeaderBgPaint = Paint().apply {
            color = Color.rgb(254, 243, 199)
            style = Paint.Style.FILL
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val whiteSmallCenter = Paint().apply {
            color = Color.WHITE
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        val boldDark = Paint().apply {
            color = Color.rgb(35, 22, 14)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val normalDark = Paint().apply {
            color = Color.rgb(55, 40, 30)
            textSize = 9.5f
        }
        val rightBoldDark = Paint().apply {
            color = Color.rgb(35, 22, 14)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val rightNormalDark = Paint().apply {
            color = Color.rgb(55, 40, 30)
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }

        // Outer border
        canvas.drawRect(left, 28f, right, pageHeight - 28f, borderPaint)

        // Top doc type strip
        var y = 28f
        canvas.drawRect(left, y, right, y + 22f, subHeaderBgPaint)
        canvas.drawLine(left, y + 22f, right, y + 22f, thinBorderPaint)
        val docTitle = if (order.gstEnabled) "TAX INVOICE" else "BILL OF SUPPLY"
        val docTitlePaint = Paint(boldDark).apply {
            textAlign = Paint.Align.CENTER
            textSize = 11f
            color = Color.rgb(183, 28, 28)
        }
        canvas.drawText(docTitle, left + width / 2f, y + 15f, docTitlePaint)
        canvas.drawText("FSSAI: ${CompanyInfo.FSSAI_NO}", left + 8f, y + 14.5f, normalDark)
        canvas.drawText("GSTIN: ${CompanyInfo.GSTIN}", right - 8f, y + 14.5f, rightNormalDark)
        y += 22f

        // Company Header Banner
        canvas.drawRect(left, y, right, y + 66f, headerBgPaint)
        canvas.drawText(CompanyInfo.NAME, left + width / 2f, y + 23f, titlePaint)
        canvas.drawText(CompanyInfo.TAGLINE, left + width / 2f, y + 37f, whiteSmallCenter)
        canvas.drawText(CompanyInfo.ADDRESS, left + width / 2f, y + 50f, whiteSmallCenter)
        canvas.drawText("Mob: ${CompanyInfo.PHONE_PRIMARY} / 9852823310", left + width / 2f, y + 61f, whiteSmallCenter)
        y += 66f

        // Customer & Bill Metadata Box
        val metaTop = y
        val midX = left + width * 0.60f
        canvas.drawLine(midX, metaTop, midX, metaTop + 76f, thinBorderPaint)
        canvas.drawLine(left, metaTop + 76f, right, metaTop + 76f, borderPaint)

        canvas.drawText("Party / Dukandar Details:", left + 8f, metaTop + 14f, boldDark)
        canvas.drawText("Name: ${order.customerName}", left + 8f, metaTop + 28f, normalDark)
        canvas.drawText("Address: ${order.customerAddress.ifBlank { "-" }}", left + 8f, metaTop + 42f, normalDark)
        canvas.drawText("Mob.: ${order.customerMobile}", left + 8f, metaTop + 56f, normalDark)
        canvas.drawText("GSTIN/PAN/Aadhar: ${order.customerGstin.ifBlank { "-" }}", left + 8f, metaTop + 70f, normalDark)

        canvas.drawText("Bill No.: ${order.billNumber}", midX + 8f, metaTop + 18f, boldDark)
        val dateStr = FormatUtils.formatShortDate(order.createdAt?.toDate())
        canvas.drawText("Date: $dateStr", midX + 8f, metaTop + 34f, normalDark)
        canvas.drawText("Vehicle No.: ${order.vehicleNumber.ifBlank { "-" }}", midX + 8f, metaTop + 50f, normalDark)
        canvas.drawText("Status: ${order.statusEnum.labelHinglish}", midX + 8f, metaTop + 66f, normalDark)
        y += 76f

        // Table Header: S.N. | Particulars | HSN Code | Qty. | Rate | Amount
        val colSn = left
        val colPart = left + 36f
        val colHsn = left + 258f
        val colQty = left + 325f
        val colRate = left + 408f
        val colAmt = left + 470f

        canvas.drawRect(left, y, right, y + 24f, subHeaderBgPaint)
        canvas.drawLine(left, y + 24f, right, y + 24f, borderPaint)

        val tableTop = y
        canvas.drawText("S.N.", colSn + 6f, y + 16f, boldDark)
        canvas.drawText("Particulars", colPart + 6f, y + 16f, boldDark)
        canvas.drawText("HSN Code", colHsn + 6f, y + 16f, boldDark)
        canvas.drawText("Qty.", colQty + 6f, y + 16f, boldDark)
        canvas.drawText("Rate", colRate + 46f, y + 16f, rightBoldDark)
        canvas.drawText("Amount", right - 8f, y + 16f, rightBoldDark)
        y += 24f

        val rowHeight = 24f
        order.items.forEachIndexed { idx, item ->
            val unitLabel = if (item.unit == "PETI") "Peti" else "Pkt"
            canvas.drawText("${idx + 1}", colSn + 12f, y + 16f, normalDark)
            canvas.drawText(item.productName.take(36), colPart + 6f, y + 16f, normalDark)
            canvas.drawText(item.hsnCode, colHsn + 12f, y + 16f, normalDark)
            canvas.drawText("${item.quantity} $unitLabel", colQty + 6f, y + 16f, normalDark)
            canvas.drawText(String.format(Locale.US, "%.2f", item.rate), colRate + 46f, y + 16f, rightNormalDark)
            canvas.drawText(String.format(Locale.US, "%.2f", item.amount), right - 8f, y + 16f, rightNormalDark)
            canvas.drawLine(left, y + rowHeight, right, y + rowHeight, thinBorderPaint)
            y += rowHeight
        }

        val tableBottom = maxOf(y, tableTop + 250f)
        // Draw column vertical lines
        listOf(colPart, colHsn, colQty, colRate, colAmt).forEach { x ->
            canvas.drawLine(x, tableTop, x, tableBottom, thinBorderPaint)
        }
        canvas.drawLine(left, tableBottom, right, tableBottom, borderPaint)
        y = tableBottom

        // Totals & Bank Details Footer
        val summaryTop = y
        val summaryMid = left + width * 0.56f
        canvas.drawLine(summaryMid, summaryTop, summaryMid, summaryTop + 124f, thinBorderPaint)
        canvas.drawLine(left, summaryTop + 124f, right, summaryTop + 124f, borderPaint)

        // Left: Rs in words + Bank Details
        canvas.drawText("Rs. (In Words):", left + 8f, summaryTop + 16f, boldDark)
        val words = FormatUtils.numberToIndianWords(order.grandTotal)
        canvas.drawText(words.take(46), left + 8f, summaryTop + 31f, normalDark)
        if (words.length > 46) {
            canvas.drawText(words.drop(46).take(46), left + 8f, summaryTop + 43f, normalDark)
        }
        canvas.drawText("Bank Details:", left + 8f, summaryTop + 64f, boldDark)
        canvas.drawText("Bank: ${CompanyInfo.BANK_NAME}", left + 8f, summaryTop + 78f, normalDark)
        canvas.drawText("A/C No: ${CompanyInfo.ACCOUNT_NO}", left + 8f, summaryTop + 92f, normalDark)
        canvas.drawText("IFSC: ${CompanyInfo.IFSC_CODE} | Branch: ${CompanyInfo.BANK_BRANCH}", left + 8f, summaryTop + 106f, normalDark)

        // Right: Tax & Totals
        canvas.drawText("Total Value Before Tax:", summaryMid + 8f, summaryTop + 20f, normalDark)
        canvas.drawText(String.format(Locale.US, "Rs. %.2f", order.subtotal), right - 8f, summaryTop + 20f, rightBoldDark)

        if (order.gstEnabled) {
            val halfRate = order.gstRatePercent / 2.0
            canvas.drawText("CGST (${halfRate}%):", summaryMid + 8f, summaryTop + 42f, normalDark)
            canvas.drawText(String.format(Locale.US, "Rs. %.2f", order.cgstAmount), right - 8f, summaryTop + 42f, rightNormalDark)
            canvas.drawText("SGST (${halfRate}%):", summaryMid + 8f, summaryTop + 62f, normalDark)
            canvas.drawText(String.format(Locale.US, "Rs. %.2f", order.sgstAmount), right - 8f, summaryTop + 62f, rightNormalDark)
        } else {
            canvas.drawText("CGST / SGST:", summaryMid + 8f, summaryTop + 42f, normalDark)
            canvas.drawText("0.00 (Bill of Supply)", right - 8f, summaryTop + 42f, rightNormalDark)
        }

        canvas.drawRect(summaryMid, summaryTop + 82f, right, summaryTop + 124f, subHeaderBgPaint)
        val grandLabelPaint = Paint(boldDark).apply {
            textSize = 11.5f
            color = Color.rgb(183, 28, 28)
        }
        val grandValuePaint = Paint(rightBoldDark).apply {
            textSize = 12f
            color = Color.rgb(183, 28, 28)
        }
        canvas.drawText("Grand Total:", summaryMid + 8f, summaryTop + 108f, grandLabelPaint)
        canvas.drawText(String.format(Locale.US, "Rs. %.2f", order.grandTotal), right - 8f, summaryTop + 108f, grandValuePaint)
        y = summaryTop + 124f

        // Bottom Legal Terms & Signature
        val footerTop = y
        val footerHeight = (pageHeight - 28f) - footerTop
        canvas.drawText("Terms & Conditions:", left + 8f, footerTop + 20f, boldDark)
        canvas.drawText("1. ${CompanyInfo.RETURN_POLICY}", left + 8f, footerTop + 36f, normalDark)
        canvas.drawText("2. ${CompanyInfo.JURISDICTION}", left + 8f, footerTop + 52f, normalDark)

        canvas.drawText("For: ${CompanyInfo.NAME}", right - 8f, footerTop + 24f, rightBoldDark)
        canvas.drawText("Authorised Signatory", right - 8f, footerTop + footerHeight - 16f, rightNormalDark)
    }
}
