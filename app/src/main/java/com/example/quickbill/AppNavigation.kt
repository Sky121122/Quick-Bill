package com.example.quickbill

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf

object Screen{
    const val Splash = "splash"
    const val BusinessForm = "business_form"
    const val Home = "home_screen"
    const val Invoice = "invoice_screen"
}


@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val navController  = rememberNavController()
    val context = LocalContext.current

    val sharedScannedProducts = remember { mutableStateListOf<ScannedProduct>() }
    val dataManager = remember { DataManager(context) }
    val isProfileSaved by dataManager.isProfileSaved.collectAsState(initial = false)


    NavHost(navController = navController,
        startDestination = Screen.Splash
    ){
        composable(Screen.Splash){
            LaunchedEffect(key1 = true){
                delay(3000.milliseconds)


                val targetScreen = if (isProfileSaved) Screen.Home else Screen.BusinessForm

                navController.navigate(targetScreen){
                    popUpTo(Screen.Splash){inclusive = true}
                }
            }
            SplashScreen()
        }

        composable(Screen.BusinessForm){BusinessFormScreen(navController = navController)}
        composable (Screen.Home){HomeScreen(navController = navController,
            scannedProducts = sharedScannedProducts
            )}
        composable("invoice_screen") {
            InvoiceScreen(
                scannedProducts = sharedScannedProducts, // Cart list jayegi
                onPrintClicked = {
                    Toast.makeText(context, "Printing Invoice...", Toast.LENGTH_SHORT).show()
                },
                onBackClicked = {
                    // 🎯 Yeh line miss ho gayi thi, isse back navigation chalega
                    navController.popBackStack()
                }
            )
        }
    }
}

// main function end