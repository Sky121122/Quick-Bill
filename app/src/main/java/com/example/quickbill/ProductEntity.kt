package com.example.quickbill

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "products_inventory")
data class ProductEntity(
    @PrimaryKey val barcode: String,
    val name: String,
    val price: Double
)