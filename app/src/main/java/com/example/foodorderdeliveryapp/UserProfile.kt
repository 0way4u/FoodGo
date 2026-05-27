package com.example.foodorderdeliveryapp


data class UserProfile(
    val name: String = "",
    val dob: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "Chưa cập nhật",
    val role: String = "customer"
)