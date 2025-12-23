package com.example.appcode.Model

import com.google.gson.annotations.SerializedName

data class Vehicle(
    @SerializedName("vehicleID")
    val vehicleID: Int,
    @SerializedName("vehicleName")
    val vehicleName: String,
    @SerializedName("brandID")
    val brandID: Int,
    @SerializedName("brandName")
    val brandName: String,
    @SerializedName("typeID")
    val typeID: Int,
    @SerializedName("typeName")
    val typeName: String,
    @SerializedName("branchID")
    val branchID: Int,
    @SerializedName("branchName")
    val branchName: String,
    @SerializedName("pricePerDay")
    val pricePerDay: Double,
    @SerializedName("seats")
    val seats: Int?,
    @SerializedName("description")
    val description: String?,
    @SerializedName("vehicleImage")
    val vehicleImage: String?,
    @SerializedName("status")
    val status: String?,
    @SerializedName("isActive")
    val isActive: Boolean?
)

data class Brand(
    @SerializedName("brandID")
    val brandID: Int,
    @SerializedName("brandName")
    val brandName: String
)

data class VehicleType(
    @SerializedName("typeID")
    val typeID: Int,
    @SerializedName("typeName")
    val typeName: String
)
