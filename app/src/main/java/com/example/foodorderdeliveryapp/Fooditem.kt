package com.example.foodorderdeliveryapp

data class Fooditem(
    val id: String = "",
    val name: String = "",
    val price: String = "",
    val subDescription: String = "",
    val rating: Double = 5.0,
    val reviewCount: Int = 0,
    val image: String = "",
    val isFavorite: Boolean = false,
    var quantity: Int = 1,
    val category: String = "" // Thêm trường này để đồng bộ bộ lọc Realtime với Admin Categories
) {
    // Hàm bổ trợ định dạng hiển thị số sao đánh giá (VD: 5.0, 4.5)
    fun getFormattedRating(): String {
        return "%.1f".format(rating)
    }
}