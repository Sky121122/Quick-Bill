package com.example.quickbill

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
// 🎯 CameraX ke Preview ko Alias diya taaki Compose Preview se crash na ho
import androidx.camera.core.Preview as CameraPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

data class ScannedProduct(
    val barcode: String,
    val name: String,
    val price: Double,
    val quantity: Int = 1
)


@Composable
fun HomeScreen(navController: NavHostController,
               scannedProducts: androidx.compose.runtime.snapshots.SnapshotStateList<ScannedProduct>
               ) {
    var currentScreen by remember { mutableStateOf("scanner") }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
   // val scannedProducts = remember { mutableStateListOf<ScannedProduct>() }
    val coroutineScope = rememberCoroutineScope()

    // Database instance
    val db = remember { AppDatabase.getDatabase(context) }
    val productDao = db.productDao()

    // Dialog State naye product ke liye
    var showAddDialog by remember { mutableStateOf(false) }
    var currentScannedBarcode by remember { mutableStateOf("") }
    var newProductName by remember { mutableStateOf("") }
    var newProductPrice by remember { mutableStateOf("") }

    // Price edit karne ke liye naye states
    var showEditPriceDialog by remember { mutableStateOf(false) }
    var productToEdit by remember { mutableStateOf<ScannedProduct?>(null) }
    var editablePriceText by remember { mutableStateOf("") }

    // 🔑 Camera Permission State
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted -> hasCameraPermission = isGranted }

    // Permission check & request
    LaunchedEffect(key1 = true) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFFF8FAFC))) {

        // ==========================================
        // 📸 SECTION 1: BARCODE SCANNER (Top 40%)
        // ==========================================
        Box(
            modifier = Modifier.fillMaxWidth().weight(0.4f).background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()

                            val preview = CameraPreview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }

                            val imageAnalysis = ImageAnalysis.Builder()
                                .setTargetResolution(Size(1280, 720))
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            imageAnalysis.setAnalyzer(
                                Executors.newSingleThreadExecutor(),
                                BarcodeAnalyzer { barcodeValue ->
                                    coroutineScope.launch {
                                        // 🔍 Room Database me check karein
                                        val dbProduct = withContext(Dispatchers.IO) {
                                            productDao.getProductByBarcode(barcodeValue)
                                        }

                                        if (dbProduct != null) {
                                            // 🎉 Case 1: Product database me mil gaya!
                                            val alreadyExists = scannedProducts.find { it.barcode == dbProduct.barcode }
                                            if (alreadyExists != null) {
                                                val idx = scannedProducts.indexOf(alreadyExists)
                                                scannedProducts[idx] = alreadyExists.copy(quantity = alreadyExists.quantity + 1)
                                            } else {
                                                scannedProducts.add(
                                                    ScannedProduct(
                                                        barcode = dbProduct.barcode,
                                                        name = dbProduct.name,
                                                        price = dbProduct.price,
                                                        quantity = 1 // 🎯 YEH LINE JARORI HAI! Naya item pehli baar scan hua hai
                                                    )
                                                )
                                            }

                                            // Yahan tak product milne ka kaam khatam!
                                        } else {
                                            // 🚨 Case 2: Product nahi mila! (Yeh ab strictly 'else' block ke andar hai)
                                            currentScannedBarcode = barcodeValue
                                            newProductName = ""
                                            newProductPrice = ""
                                            showAddDialog = true
                                        }
                                    }
                                }
                            )


                            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                            try {
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview, imageAnalysis)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }, ContextCompat.getMainExecutor(ctx))

                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(text = "Camera Permission Required", color = Color.White, fontSize = 16.sp)
            }
        }
        // ==========================================
        // 🛒 SECTION 2: SCANNED ITEMS LIST (Bottom 60%)
        // ==========================================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.6f)
                .padding(16.dp)
        ) {
            Text(
                text = "Scanned Items (${scannedProducts.size})",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Green,
                modifier = Modifier.padding(bottom = 8.dp).background(color = Color.Black)
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(scannedProducts) { product ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {

                        // 🎯 Is Text par click karte hi price change karne ka option khulega
                        TextButton(
                            onClick = {
                                productToEdit = product
                                editablePriceText = product.price.toString()
                                showEditPriceDialog = true
                            },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.height(24.dp)
                        ) {
                            Text(text = "₹${product.price} (Edit) | Code: ${product.barcode}", fontSize = 13.sp, color = Color(0xFFC2410C),
                                modifier = Modifier.padding(horizontal = 5.dp)

                            )
                        }


                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = product.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color(0xFF1E293B))
                                Text(text = "₹${product.price} | Code: ${product.barcode}", fontSize = 13.sp, color = Color.Gray)
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.background(Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                            ) {
                                IconButton(
                                    onClick = {
                                        val index = scannedProducts.indexOf(product)
                                        if (product.quantity > 1) {
                                            scannedProducts[index] = product.copy(quantity = product.quantity - 1)
                                        }
                                    }
                                ) {
                                    Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC2410C))
                                }

                                Text(
                                    text = product.quantity.toString(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )

                                IconButton(
                                    onClick = {
                                        val index = scannedProducts.indexOf(product)
                                        scannedProducts[index] = product.copy(quantity = product.quantity + 1)
                                    }
                                ) {
                                    Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC2410C))
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            IconButton(
                                onClick = { scannedProducts.remove(product) }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Item",
                                    tint = Color.Red
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val totalAmount = scannedProducts.sumOf { it.price * it.quantity }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total Amount:", fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Text("₹$totalAmount", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC2410C))
            }

            Button(
                onClick = {
                    if (scannedProducts.isNotEmpty()) {
                        // Action for bill generation goes here
                        navController.navigate(Screen.Invoice)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC2410C)),
                shape = RoundedCornerShape(12.dp),
                enabled = scannedProducts.isNotEmpty()
            ) {
                Text(text = "OK (Proceed to Bill)", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    } // main column end

    // ==========================================
    // ➕ NEW PRODUCT POPUP DIALOG
    // ==========================================
    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(text = "New Product Detected", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Barcode: $currentScannedBarcode", color = Color.Gray, fontSize = 14.sp)

                    OutlinedTextField(
                        value = newProductName,
                        onValueChange = { newProductName = it },
                        label = { Text("Product Name") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newProductPrice,
                        onValueChange = { newProductPrice = it },
                        label = { Text("Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC2410C)),
                    enabled = newProductName.isNotBlank() && newProductPrice.isNotBlank(),
                    onClick = {
                        val priceValue = newProductPrice.toDoubleOrNull() ?: 0.0
                        val newEntity = ProductEntity(currentScannedBarcode, newProductName, priceValue)

                        coroutineScope.launch {
                            // 1. Room Database me save karo permanent
                            withContext(Dispatchers.IO) {
                                productDao.insertProduct(newEntity)
                            }
                            // 2. Current bill list me immediate add karo
                            scannedProducts.add(
                                ScannedProduct(
                                    barcode = newEntity.barcode,
                                    name = newEntity.name,
                                    price = newEntity.price,
                                    quantity = 1 // Sahi state maintain karne ke liye
                                )
                            )
                        }
                    }
                ) {
                    Text("Save & Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }

    // ==========================================
// ✏️ UPDATE PRODUCT PRICE DIALOG
// ==========================================
    if (showEditPriceDialog && productToEdit != null) {
        AlertDialog(
            onDismissRequest = { showEditPriceDialog = false },
            title = { Text(text = "Update Price", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Product: ${productToEdit!!.name}", fontWeight = FontWeight.Medium)
                    Text(text = "Barcode: ${productToEdit!!.barcode}", color = Color.Gray, fontSize = 14.sp)

                    OutlinedTextField(
                        value = editablePriceText,
                        onValueChange = { editablePriceText = it },
                        label = { Text("New Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC2410C)),
                    enabled = editablePriceText.isNotBlank(),
                    onClick = {
                        val newPrice = editablePriceText.toDoubleOrNull() ?: productToEdit!!.price
                        val currentProduct = productToEdit!!

                        coroutineScope.launch {
                            // 1. Database me price update karo (Room automatic replace kar dega kyunki primary key barcode same hai)
                            withContext(Dispatchers.IO) {
                                productDao.insertProduct(
                                    ProductEntity(
                                        barcode = currentProduct.barcode,
                                        name = currentProduct.name,
                                        price = newPrice
                                    )
                                )
                            }

                            // 2. Current bill list me price update karo
                            val idx = scannedProducts.indexOfFirst { it.barcode == currentProduct.barcode }
                            if (idx != -1) {
                                scannedProducts[idx] = currentProduct.copy(price = newPrice)
                            }

                            showEditPriceDialog = false
                        }
                    }
                ) {
                    Text("Update permanent")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditPriceDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }


}
// main function end
