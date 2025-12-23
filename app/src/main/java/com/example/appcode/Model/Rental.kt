package com.example.appcode.Model

data class Rental(
    val id: Int,
    val vehicleName: String,
    val rentalDate: String,
    val returnDate: String,
    val status: String,
    val totalPrice: Double
)


