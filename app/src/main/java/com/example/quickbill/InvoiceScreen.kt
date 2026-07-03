package com.example.quickbill

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.util.Base64
import java.io.File

// Mode Identifier Enum
enum class PrintMode { A4_PDF, POS_THERMAL }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceScreen(
    scannedProducts: List<ScannedProduct>,
    onPrintClicked: () -> Unit,
    onBackClicked: () -> Unit
) {
    val context = LocalContext.current
    val dataManager = remember { DataManager(context) }

    // Business Data States
    val businessName by dataManager.shopName.collectAsState(initial = "Invogen Shop")
    val mobileNumber by dataManager.mobile.collectAsState(initial = "+91 9876543210")
    val address by dataManager.address.collectAsState(initial = "Main Market, Patna")
    val gstNumber by dataManager.gst.collectAsState(initial = "10AAAAA0000A1Z5")
    val qrPath by dataManager.qrPath.collectAsState(initial = "")

    // Printing Pipeline States
    var printingHtml by remember { mutableStateOf<String?>(null) }
    var currentPrintMode by remember { mutableStateOf(PrintMode.A4_PDF) }

    val discountOptions = listOf(0, 2, 5, 8, 10, 12, 20, 22, 28)
    var selectedDiscountPercent by remember { mutableStateOf(0) }

    // Mathematical Calculations
    val subtotal = scannedProducts.sumOf { it.price * it.quantity }
    val discountAmount = (subtotal * selectedDiscountPercent) / 100.0
    val grandTotal = subtotal - discountAmount

    // Invoice ID Generation
    val generatedInvoiceId = remember(businessName) {
        val shopPrefix = if (businessName.length >= 3) businessName.substring(0, 3).uppercase() else businessName.uppercase()
        val dateString = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        val randomNumber = Random.nextInt(1000, 9999)
        "$shopPrefix$dateString$randomNumber"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Invoice Preview", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {

                // Discount Selector
                Text(
                    text = "Apply Instant Discount:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.DarkGray,
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    items(discountOptions) { percent ->
                        val isSelected = selectedDiscountPercent == percent
                        Box(
                            modifier = Modifier
                                .background(
                                    color = if (isSelected) Color(0xFFC2410C) else Color(0xFFE2E8F0),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .clickable { selectedDiscountPercent = percent }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$percent%",
                                color = if (isSelected) Color.White else Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // Bill Sheet UI (Always matches professional color scheme on screen)
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(Color(0xFFFAFAFA), shape = RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFFE5E5E5), shape = RoundedCornerShape(8.dp))
                        .padding(16.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = businessName, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC2410C))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = address, fontSize = 12.sp, color = Color.Gray, textAlign = TextAlign.Center)
                            Text(text = "Mob: $mobileNumber | GSTIN: $gstNumber", fontSize = 12.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = "Invoice ID: $generatedInvoiceId", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(color = Color.LightGray, thickness = 1.dp)
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(text = "Item", modifier = Modifier.weight(2f), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(text = "Qty", modifier = Modifier.weight(0.5f), fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center)
                            Text(text = "Price", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.End)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    items(scannedProducts) { product ->
                        val itemTotalPrice = product.price * product.quantity
                        InvoiceItemRow(
                            name = product.name,
                            qty = product.quantity.toString(),
                            price = "₹$itemTotalPrice"
                        )
                    }

                    item {
                        HorizontalDivider(color = Color.LightGray, thickness = 1.dp, modifier = Modifier.padding(vertical = 8.dp))
                        InvoiceSummaryRow(label = "Subtotal", value = "₹$subtotal")

                        if (selectedDiscountPercent > 0) {
                            InvoiceSummaryRow(
                                label = "Discount ($selectedDiscountPercent%)",
                                value = "- ₹${String.format("%.2f", discountAmount)}"
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Total Amount", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(
                                text = "₹${String.format("%.2f", grandTotal)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color(0xFFC2410C)
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(140.dp)
                                    .background(Color.White, shape = RoundedCornerShape(8.dp))
                                    .border(1.dp, Color.LightGray, shape = RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                val qrFile = remember(qrPath) { if (qrPath.isNotEmpty()) File(qrPath) else null }
                                if (qrFile != null && qrFile.exists()) {
                                    val bitmap = remember(qrPath) { BitmapFactory.decodeFile(qrFile.absolutePath) }
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = "Merchant QR Code",
                                            modifier = Modifier.fillMaxSize().padding(8.dp)
                                        )
                                    }
                                } else {
                                    Text(text = "[ Scan QR to Pay ]", fontSize = 12.sp, color = Color.Gray)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = "Thank you for shopping with us!", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // =========================================================
                // 🛠️ DUAL BUTTON ACTION PANEL
                // =========================================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Button 1: Generate Standard A4 PDF
                    Button(
                        onClick = {
                            currentPrintMode = PrintMode.A4_PDF
                            val qrBase64Data = if (qrPath.isNotEmpty() && File(qrPath).exists()) getBase64FromLocalFile(qrPath) else null

                            printingHtml = generateInvoiceHtml(
                                businessName = businessName, address = address, mobileNumber = mobileNumber, gstNumber = gstNumber,
                                invoiceId = generatedInvoiceId, scannedProducts = scannedProducts, subtotal = subtotal,
                                discountPercent = selectedDiscountPercent, discountAmount = discountAmount, grandTotal = grandTotal,
                                qrBase64 = qrBase64Data, mode = PrintMode.A4_PDF
                            )
                        },
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF475569)), // Slate Slate Gray
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = "📄 A4 PDF", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    // Button 2: Print Thermal POS Slip
                    Button(
                        onClick = {
                            currentPrintMode = PrintMode.POS_THERMAL
                            val qrBase64Data = if (qrPath.isNotEmpty() && File(qrPath).exists()) getBase64FromLocalFile(qrPath) else null

                            printingHtml = generateInvoiceHtml(
                                businessName = businessName, address = address, mobileNumber = mobileNumber, gstNumber = gstNumber,
                                invoiceId = generatedInvoiceId, scannedProducts = scannedProducts, subtotal = subtotal,
                                discountPercent = selectedDiscountPercent, discountAmount = discountAmount, grandTotal = grandTotal,
                                qrBase64 = qrBase64Data, mode = PrintMode.POS_THERMAL
                            )
                        },
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC2410C)), // Invogen Brand Orange
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = "🖨️ POS Print", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }

        // Invisible WebView Sandbox
        printingHtml?.let { htmlContent ->
            Box(modifier = Modifier.size(1.dp).align(Alignment.BottomEnd)) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.allowFileAccess = true
                            settings.loadsImagesAutomatically = true

                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    view?.postDelayed({
                                        try {
                                            val printManager = ctx.getSystemService(android.content.Context.PRINT_SERVICE) as PrintManager
                                            val printAdapter = createPrintDocumentAdapter("Invoice_$generatedInvoiceId")

                                            // Dynamic Attributes injection based on user click choice
                                            val printAttributes = if (currentPrintMode == PrintMode.POS_THERMAL) {
                                                val customThermalMediaSize = PrintAttributes.MediaSize(
                                                    "PRINTER_IN_LABEL_3INCH", "Thermal Roll 3 Inch", 76000, 120000
                                                )
                                                PrintAttributes.Builder()
                                                    .setMediaSize(customThermalMediaSize)
                                                    .setResolution(PrintAttributes.Resolution("id", "ThermalRes", 203, 203))
                                                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                                                    .build()
                                            } else {
                                                PrintAttributes.Builder()
                                                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                                                    .build()
                                            }

                                            printManager.print("QuickBill_Job", printAdapter, printAttributes)
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        } finally {
                                            printingHtml = null
                                        }
                                    }, 300)
                                }
                            }
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL("file:///android_asset/", htmlContent, "text/html", "UTF-8", null)
                    }
                )
            }
        }
    }
}

@Composable
fun InvoiceSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.Gray, fontSize = 14.sp)
        Text(text = value, fontWeight = FontWeight.Medium, fontSize = 14.sp)
    }
}

@Composable
fun InvoiceItemRow(name: String, qty: String, price: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(text = name, modifier = Modifier.weight(2f), fontSize = 14.sp)
        Text(text = qty, modifier = Modifier.weight(0.5f), fontSize = 14.sp, textAlign = TextAlign.Center)
        Text(text = price, modifier = Modifier.weight(1f), fontSize = 14.sp, textAlign = TextAlign.End)
    }
}

fun getBase64FromLocalFile(filePath: String): String? {
    return try {
        val file = File(filePath)
        if (file.exists()) Base64.encodeToString(file.readBytes(), Base64.NO_WRAP) else null
    } catch (e: Exception) { null }
}

// 🛠️ Unified Generator with Layout Switch Architecture
fun generateInvoiceHtml(
    businessName: String, address: String, mobileNumber: String, gstNumber: String,
    invoiceId: String, scannedProducts: List<ScannedProduct>, subtotal: Double,
    discountPercent: Int, discountAmount: Double, grandTotal: Double, qrBase64: String?,
    mode: PrintMode
): String {
    val itemsHtml = scannedProducts.joinToString("") {
        "<tr><td>${it.name}</td><td class=\"center\">${it.quantity}</td><td class=\"right\">₹${it.price * it.quantity}</td></tr>"
    }
    val discountRow = if (discountPercent > 0) "<div class=\"summary-row\"><span>Discount ($discountPercent%)</span><span>- ₹${String.format("%.2f", discountAmount)}</span></div>" else ""
    val qrHtml = if (!qrBase64.isNullOrEmpty()) "<img src=\"data:image/png;base64,$qrBase64\" />" else "<div>[ Scan to Pay ]</div>"

    // Conditional Styling selection injected cleanly based on chosen mode
    val styleConfiguration = if (mode == PrintMode.POS_THERMAL) {
        """
        @page { margin: 0px; }
        body { 
            font-family: 'Courier New', Courier, monospace, sans-serif; 
            max-width: 280px; margin: 0 auto; padding: 8px; color: #000000; font-size: 12px; line-height: 1.3;
        }
        .brand { font-size: 16px; font-weight: bold; text-transform: uppercase; }
        .info { font-size: 11px; }
        th { border-bottom: 1px dashed #000; text-align: left; padding: 4px 2px; }
        td { padding: 4px 2px; border-bottom: 1px dashed #f1f5f9; }
        .dashed-line { border-top: 1px dashed #000; margin: 6px 0; }
        .total-row { display: flex; justify-content: space-between; font-weight: bold; font-size: 14px; border-top: 1px dashed #000; padding-top: 4px; margin-top: 4px; }
        .qr-box { width: 90px; height: 90px; margin: 10px auto; text-align: center; }
        """
    } else {
        """
        body { font-family: sans-serif; padding: 20px; color: #1e293b; font-size: 14px; }
        .brand { font-size: 24px; font-weight: bold; color: #c2410c; }
        .info { font-size: 13px; color: #64748b; }
        th { border-bottom: 2px solid #e2e8f0; text-align: left; padding: 8px 5px; }
        td { padding: 8px 5px; border-bottom: 1px solid #f1f5f9; }
        .dashed-line { border-top: 1px solid #e2e8f0; margin: 12px 0; }
        .total-row { display: flex; justify-content: space-between; font-weight: bold; font-size: 16px; color: #c2410c; border-top: 1px solid #e2e8f0; padding-top: 8px; }
        .qr-box { width: 110px; height: 110px; margin: 15px auto; border: 1px solid #cbd5e1; padding: 4px; text-align: center; }
        """
    }

    return """
    <!DOCTYPE html><html><head><meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <style>
        $styleConfiguration
        .header { text-align: center; margin-bottom: 10px; }
        table { width: 100%; border-collapse: collapse; margin-top: 10px; }
        .right { text-align: right; } .center { text-align: center; }
        .summary { margin-top: 10px; padding-top: 5px; }
        .summary-row { display: flex; justify-content: space-between; padding: 2px 0; }
        .qr-box img { width: 100%; height: 100%; object-fit: contain; }
    </style>
    </head><body>
        <div class="header">
            <div class="brand">$businessName</div>
            <div class="info">$address</div>
            <div class="info">Mob: $mobileNumber | GSTIN: $gstNumber</div>
            <div class="dashed-line"></div>
            <div style="font-weight:bold;">Invoice ID: $invoiceId</div>
        </div>
        <table><thead><tr><th>Item</th><th class="center">Qty</th><th class="right">Price</th></tr></thead><tbody>$itemsHtml</tbody></table>
        <div class="dashed-line"></div>
        <div class="summary"><div class="summary-row"><span>Subtotal</span><span>₹$subtotal</span></div>$discountRow<div class="total-row"><span>Total Amount</span><span>₹${String.format("%.2f", grandTotal)}</span></div></div>
        <div class="dashed-line"></div>
        <div class="qr-box">$qrHtml</div>
        <div style="text-align:center; font-size:11px; margin-top:15px;">Thank you for shopping with us!</div>
                <div style="text-align:center; font-size:11px; margin-top:15px;">Generated via Quick Bill app.</div>

    </body></html>
    """.trimIndent()
}