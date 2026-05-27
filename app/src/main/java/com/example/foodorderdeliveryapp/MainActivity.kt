package com.example.foodorderdeliveryapp

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            // Khởi tạo Firebase khi ứng dụng bắt đầu
            FirebaseApp.initializeApp(this)
        } catch (_: Exception) {}

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FoodAppNavigation()
                }
            }
        }
    }
}

@Composable
fun FoodAppNavigation() {
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val context = LocalContext.current

    // Trạng thái màn hình hiện tại
    var currentScreen by remember { mutableStateOf("login") }

    // Thông tin người dùng
    var userEmail by remember { mutableStateOf("") }
    var userRole by remember { mutableStateOf("customer") }

    // Dữ liệu chọn món để xem chi tiết
    var selectedFood by remember { mutableStateOf<Fooditem?>(null) }

    // Xử lý tên hiển thị (Lấy phần trước dấu @ của email)
    val userName = remember(userEmail) {
        if (userEmail.isNotEmpty()) userEmail.substringBefore("@") else "Lâm Store"
    }

    // Tự động kiểm tra nếu đã đăng nhập từ trước
    LaunchedEffect(Unit) {
        val currentUser = auth.currentUser
        if (currentUser != null && currentUser.email != null) {
            val email = currentUser.email!!
            userEmail = email
            db.collection("users").document(email).get()
                .addOnSuccessListener { doc ->
                    val role = doc.getString("role") ?: "customer"
                    userRole = role
                    currentScreen = if (role == "admin") "admin_panel" else "home"
                }
        }
    }

    when (currentScreen) {
        "login" -> {
            LoginScreen(
                onLoginSuccess = { email ->
                    userEmail = email
                    // Phân quyền ngay khi đăng nhập thành công
                    db.collection("users").document(email).get()
                        .addOnSuccessListener { doc ->
                            val role = doc.getString("role") ?: "customer"
                            userRole = role
                            currentScreen = if (role == "admin") "admin_panel" else "home"
                        }
                        .addOnFailureListener {
                            currentScreen = "home"
                        }
                },
                onNavigateToRegister = { currentScreen = "register" }
            )
        }

        "register" -> {
            RegisterScreen(
                onRegisterSuccess = { currentScreen = "login" },
                onNavigateToLogin = { currentScreen = "login" }
            )
        }

        "admin_panel" -> {
            // Màn hình chính của Admin (Trong file AdminScreen.kt)
            AdminScreen(
                onLogout = {
                    auth.signOut()
                    userEmail = ""
                    currentScreen = "login"
                }
            )
        }

        "home" -> {
            if (selectedFood == null) {
                // Trang chủ khách hàng (Bên trong HomeScreen bạn gọi CartScreen(userEmail) là đủ)
                HomeScreen(
                    userEmail = userEmail,
                    onFoodClick = { food -> selectedFood = food },
                    onLogout = {
                        auth.signOut()
                        userEmail = ""
                        selectedFood = null
                        currentScreen = "login"
                    }
                )
            } else {
                // Chi tiết món ăn và logic thêm vào giỏ hàng vĩnh viễn lên Firestore
                FoodDetailScreen(
                    food = selectedFood!!,
                    userEmail = userEmail,
                    userName = userName,
                    onBack = { selectedFood = null },
                    onAddToCart = { food, qty ->
                        // Tạo ID tài liệu duy nhất kết hợp giữa Email người dùng và ID món ăn
                        val cartItemId = "${userEmail}_${food.id}"

                        // Kiểm tra xem món ăn này đã có trong giỏ hàng Firestore chưa
                        db.collection("carts").document(cartItemId).get()
                            .addOnSuccessListener { document ->
                                if (document.exists()) {
                                    // Nếu đã tồn tại món này, tiến hành cộng dồn số lượng cũ và mới
                                    val oldQty = document.getLong("quantity") ?: 1L
                                    db.collection("carts").document(cartItemId)
                                        .update("quantity", oldQty + qty)
                                } else {
                                    // Nếu chưa có, tạo mới tài liệu giỏ hàng trên Firestore
                                    val cartData = mapOf(
                                        "userEmail" to userEmail,
                                        "foodId" to food.id,
                                        "name" to food.name,
                                        "price" to food.price,
                                        "image" to food.image,
                                        "quantity" to qty.toLong()
                                    )
                                    db.collection("carts").document(cartItemId).set(cartData)
                                }

                                selectedFood = null
                                Toast.makeText(context, "", Toast.LENGTH_SHORT).show()
                            }
                            .addOnFailureListener {
                                Toast.makeText(context, "Lỗi kết nối dữ liệu!", Toast.LENGTH_SHORT).show()
                            }
                    }
                )
            }
        }
    }
}