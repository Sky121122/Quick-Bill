package com.example.quickbill

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.io.FileOutputStream

// DataStore Preferences initialization
val Context.dataStore by preferencesDataStore(name = "user_profile")

class DataManager(private val context: Context) {

    companion object {
        val IS_PROFILE_SAVED = booleanPreferencesKey("is_profile_saved")
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val MOBILE = stringPreferencesKey("mobile")
        val ADDRESS = stringPreferencesKey("address")
        val GST = stringPreferencesKey("gst")
        val QR_PATH = stringPreferencesKey("qr_path")
    }

    // 📄 1. QR Code Image ko internally save karne ke liye helper function
    private fun saveImageToInternalStorage(uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val file = File(context.filesDir, "qr_code.png")
            val outputStream = FileOutputStream(file)

            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // 💾 2. Saara dynamic data save karne ke liye function
    suspend fun saveProfile(shopName: String, mobile: String, address: String, gst: String, qrUri: Uri) {
        val internalImagePath = saveImageToInternalStorage(qrUri) ?: ""

        context.dataStore.edit { preferences ->
            preferences[SHOP_NAME] = shopName
            preferences[MOBILE] = mobile
            preferences[ADDRESS] = address
            preferences[GST] = gst
            preferences[QR_PATH] = internalImagePath
            preferences[IS_PROFILE_SAVED] = true
        }
    }

    // 🔄 3. DATA LOAD FLOWS (Inki madad se AppNavigation me live data dikhega)

    // Check karega ki profile save hai ya nahi
    val isProfileSaved: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[IS_PROFILE_SAVED] == true
    }

    // Shop Name load karega
    val shopName: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[SHOP_NAME] ?: "Invogen Shop"
    }

    // Mobile Number load karega
    val mobile: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[MOBILE] ?: "+91 9876543210"
    }

    // Address load karega
    val address: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[ADDRESS] ?: "Main Market, Patna"
    }

    // GSTIN Number load karega
    val gst: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[GST] ?: "10AAAAA0000A1Z5"
    }

    // Saved QR Code ka path load karega
    val qrPath: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[QR_PATH] ?: ""
    }
}