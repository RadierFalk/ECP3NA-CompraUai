package com.example.ecp3na_comprauai.data.model

data class Product(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val imageBase64: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val status: String = "available",
    val timestamp: Long = System.currentTimeMillis()
)