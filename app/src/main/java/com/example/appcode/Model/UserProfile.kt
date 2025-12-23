package com.example.appcode.Model

data class UserProfile(
    val userID: Int,
    val fullName: String,
    val email: String,
    val phone: String?,
    val address: String?,
    val profileImage: String?,
    val idCardImage: String?,
    val driverLicenseImage: String?
)
