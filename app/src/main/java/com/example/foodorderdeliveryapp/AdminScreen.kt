package com.example.foodorderdeliveryapp

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodorderdeliveryapp.ui.theme.FoodRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(onLogout: () -> Unit) {
    val context = LocalContext.current
    var currentScreen by remember { mutableStateOf("DASHBOARD") }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.White,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (currentScreen) {
                            "ORDERS" -> "Quản lý đơn hàng"
                            "FOOD_LIST" -> "Quản lý thực đơn"
                            "CATEGORIES" -> "Quản lý danh mục"
                            "RATINGS" -> "Thống kê đánh giá"
                            "FAVORITES" -> "Thống kê yêu thích"
                            "COMMENTS" -> "Quản lý bình luận"
                            else -> "FoodGo - ADMIN"
                        },
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    if (currentScreen != "DASHBOARD") {
                        IconButton(onClick = { currentScreen = "DASHBOARD" }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Quay lại"
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        onLogout()
                        Toast.makeText(context, "Đã đăng xuất", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Logout",
                            tint = FoodRed
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color.Black
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            when (currentScreen) {
                "ORDERS" -> AdminOrderScreen()
                "FOOD_LIST" -> AdminFoodScreen()
                "RATINGS" -> AdminRatingsScreen()
                "FAVORITES" -> AdminFavoritesScreen()
                "COMMENTS" -> AdminCommentsScreen()
                "CATEGORIES" -> AdminCategoriesScreen() // Điều hướng sang màn hình mới tách riêng
                else -> AdminDashboardContent(
                    onManageOrdersClick = { currentScreen = "ORDERS" },
                    onManageProductsClick = { currentScreen = "FOOD_LIST" },
                    onManageCategoriesClick = { currentScreen = "CATEGORIES" },
                    onViewRatingsClick = { currentScreen = "RATINGS" },
                    onViewFavoritesClick = { currentScreen = "FAVORITES" },
                    onManageCommentsClick = { currentScreen = "COMMENTS" }
                )
            }
        }
    }
}

@Composable
fun AdminDashboardContent(
    onManageOrdersClick: () -> Unit,
    onManageProductsClick: () -> Unit,
    onManageCategoriesClick: () -> Unit,
    onViewRatingsClick: () -> Unit,
    onViewFavoritesClick: () -> Unit,
    onManageCommentsClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // Các nút menu điều hướng chức năng Admin chính (đã xóa User)
        AdminMenuButton(text = "Manage Orders", icon = Icons.Default.ShoppingCart, onClick = onManageOrdersClick)
        AdminMenuButton(text = "Manage Comments", icon = Icons.Default.Comment, onClick = onManageCommentsClick)
        AdminMenuButton(text = "Manage Categories", icon = Icons.Default.List, onClick = onManageCategoriesClick)
        AdminMenuButton(text = "Manage Products", icon = Icons.Default.Fastfood, onClick = onManageProductsClick)
        AdminMenuButton(text = "View Ratings", icon = Icons.Default.Star, onClick = onViewRatingsClick)
        AdminMenuButton(text = "View Favorites", icon = Icons.Default.Favorite, onClick = onViewFavoritesClick)

        Spacer(modifier = Modifier.height(30.dp))
    }
}

@Composable
fun AdminMenuButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .height(62.dp)
            .shadow(2.dp, RoundedCornerShape(18.dp)),
        colors = ButtonDefaults.buttonColors(containerColor = FoodRed, contentColor = Color.White),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = text, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = text, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}