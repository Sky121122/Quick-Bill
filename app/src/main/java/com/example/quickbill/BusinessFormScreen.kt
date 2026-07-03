package com.example.quickbill

import android.R
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.example.quickbill.ui.theme.QuickBillBackground
import com.example.quickbill.ui.theme.QuickBillPrimary
import com.example.quickbill.ui.theme.QuickBillSurface
import com.example.quickbill.ui.theme.TextSecondary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch


@Composable
fun BusinessFormScreen(navController: NavController,modifier: Modifier = Modifier) {

    val context = LocalContext.current
    val dataManager = remember { DataManager(context) }
    val coroutineScope = rememberCoroutineScope()


    var shopName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var gst by remember { mutableStateOf("") }
    var qrImageUri by remember { mutableStateOf<Uri?>(null) }


    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            try {

                val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(it, takeFlags)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            qrImageUri = it
        }
    }


    var errorMessage by remember { mutableStateOf<String?>(null) }

        Column(
            modifier.fillMaxSize().statusBarsPadding().background(QuickBillPrimary),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Business Form",
                fontSize = 32.sp,
                fontWeight = FontWeight(400),
                color = Color.White
            )

            Spacer(Modifier.height(12.dp))

                Column(
                    Modifier.fillMaxSize().background(QuickBillBackground).padding(20.dp)
                ) {
                    Text(
                        text = "Your Business Name",
                        fontSize = 18.sp
                    )
                    Spacer(Modifier.height(6.dp))
                        QuickInputForm(
                            value = shopName,
                            onValueChange = {shopName = it},
                            label = "Enter Business Name",
                            placeholder = "e.g Kirana King"
                        )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Mobile Number",
                        fontSize = 18.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    QuickInputForm(
                        value = mobile,
                        onValueChange = {mobile = it},
                        label = "Enter Mobile Number",
                        placeholder = "e.g 80970011998",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Your Address",
                        fontSize = 18.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    QuickInputForm(
                        value = address,
                        onValueChange = {address = it},
                        label = "Enter Your Address",
                        placeholder = "e.g New Gali, Delhi. 1234"
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Your Gst Number",
                        fontSize = 18.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    QuickInputForm(
                        value = gst,
                        onValueChange = {gst = it},
                        label = "Enter Gst Number",
                        placeholder = "e.g ABC0976XYZ"
                    )

                    Spacer(Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(2.dp, QuickBillPrimary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .clickable {
                                // Gallery se sirf images pick karne ke liye type filter lagaya hai
                                imagePickerLauncher.launch("image/*")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (qrImageUri != null) {
                            // Agar image select ho gayi hai, toh uska preview dikhao
                            Image(
                                painter = rememberAsyncImagePainter(model = qrImageUri),
                                contentDescription = "Selected QR Code",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit // QR code scale kharab na ho
                            )
                        } else {
                            // Agar koi image select nahi hai, toh upload ka placeholder dikhao
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.AddAPhoto,
                                    contentDescription = "Upload Icon",
                                    tint = QuickBillPrimary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Tap to upload payment QR (PhonePe/GPay)",
                                    fontSize = 14.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(40.dp))

                    Button(onClick = {
                        // 🛑 Validation Logic (GST ko chhod kar sab required hai)
                        when {
                            shopName.trim().isEmpty() -> {
                                errorMessage = "Please enter your Shop Name"
                            }
                            mobile.trim().isEmpty() -> {
                                errorMessage = "Please enter your Mobile Number"
                            }
                            mobile.trim().length < 10 -> {
                                errorMessage = "Please enter a valid 10-digit Mobile Number"
                            }
                            address.trim().isEmpty() -> {
                                errorMessage = "Please enter your Business Address"
                            }
                            qrImageUri == null -> {
                                errorMessage = "Please upload your Payment QR Code"
                            }
                            else -> {
                                errorMessage = null
                                // 🎉 SUCCESS: Yahan aapka aage ka data saving logic aayega
                                coroutineScope.launch {
                                    dataManager.saveProfile(
                                        shopName = shopName.trim(),
                                        mobile = mobile.trim(),
                                        address = address.trim(),
                                        gst = gst.trim(), // Agar khali hoga toh empty string save ho jayegi
                                        qrUri = qrImageUri!! // Real Image copy ho jayegi internal storage me
                                    )

                                    // Save hone ke baad seedhe Home Screen par redirect karein
                                    navController.navigate(Screen.Home) {
                                        // Isse Form Screen backstack se hat jayegi (taki back karne par form dubara na khule)
                                        popUpTo(Screen.BusinessForm) { inclusive = true }
                                    }
                                }
                            }
                        }
                    },
                            modifier.fillMaxWidth().height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = QuickBillPrimary)
                        ) {
                        Text(
                            text = "Save & Continue",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }




                    // ⚠️ Error Dialog (Jab koi field khali hogi tab pop-up dikhega)
                    errorMessage?.let { error ->
                        AlertDialog(
                            onDismissRequest = { errorMessage = null },
                            title = { Text(text = "Required Field Missing", fontSize = 18.sp ,fontWeight = FontWeight.Bold) },
                            text = { Text(text = error) },
                            confirmButton = {
                                TextButton(onClick = { errorMessage = null }) {
                                    Text("OK", color = Color(0xFFC2410C))
                                }
                            }
                        )
                    }













                } // end of the second column -- form column --

        } // end of the main column
    } // end of the main function


@Composable
fun QuickInputForm(
    value: String,
    onValueChange: (String) -> Unit,
    label : String,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions(keyboardType = KeyboardType .Text)
){
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {Text(text = label)},
        placeholder = {Text(text = placeholder)},
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        keyboardOptions = keyboardOptions
    )
}


@Preview(showBackground = true, showSystemUi = true)
@Composable
fun BusinessScreenPreview(){
    BusinessFormScreen(navController = rememberNavController())
}