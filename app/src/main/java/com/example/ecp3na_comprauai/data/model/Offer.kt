package com.example.ecp3na_comprauai.data.model

data class Offer(
    val id: String = "",
    val productId: String = "",
    val buyerId: String = "",
    val buyerName: String = "",
    val offerPrice: Double = 0.0,
    val status: String = "pending", // pending, accepted, rejected
    val timestamp: Long = System.currentTimeMillis()
)