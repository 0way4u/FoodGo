package com.example.foodorderdeliveryapp

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.foodorderdeliveryapp.ui.theme.FoodRed
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

@Composable
fun AdminOrderScreen() {
    val db = FirebaseFirestore.getInstance()
    val context = LocalContext.current
    // Danh sách đơn hàng
    val orders = remember { mutableStateListOf<Map<String, Any>>() }

    // Lắng nghe các đơn hàng (Realtime)
    LaunchedEffect(Unit) {
        db.collection("orders")
            .orderBy("orderDate", Query.Direction.DESCENDING)
            .addSnapshotListener { v, e ->
                if (e != null) {
                    Toast.makeText(context, "Lỗi kết nối: ${e.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }
                if (v != null) {
                    orders.clear()
                    orders.addAll(v.documents.map { it.data?.plus("id" to it.id) ?: emptyMap() })
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "QUẢN LÝ ĐƠN HÀNG",
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = FoodRed,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (orders.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Không có đơn hàng nào cần xử lý", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(orders) { order ->
                    AdminOrderCard(order, db, context)
                }
            }
        }
    }
}

@Composable
fun AdminOrderCard(order: Map<String, Any>, db: FirebaseFirestore, context: android.content.Context) {
    val orderId = order["id"].toString()
    val status = order["status"] as? String ?: ""
    // Lấy danh sách ảnh từ Firebase
    val itemImages = order["itemImages"] as? List<String> ?: emptyList()

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Mã: #${orderId.takeLast(6).uppercase()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.Gray
                )
                Text(
                    text = status.uppercase(),
                    color = when (status) {
                        "đang đợi duyệt" -> FoodRed
                        "đang giao" -> Color(0xFF2196F3)
                        "thành công" -> Color(0xFF4CAF50)
                        else -> Color.Black
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Khách hàng: ${order["userEmail"] ?: "Ẩn danh"}",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyLarge
            )
            Text("Địa chỉ: ${order["address"] ?: "Tại quán"}", fontSize = 14.sp)

            // --- PHẦN HIỂN THỊ DANH SÁCH ẢNH SẢN PHẨM ---
            if (itemImages.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(itemImages) { imageUrl ->
                        AsyncImage(
                            model = imageUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFF5F5F5)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            Text("Sản phẩm: ${order["items"]}", fontSize = 13.sp, color = Color.DarkGray)

            Text(
                text = "Tổng tiền: ${order["total"]}đ",
                color = FoodRed,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(vertical = 6.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                when (status) {
                    "đang đợi duyệt" -> {
                        TextButton(onClick = {
                            db.collection("orders").document(orderId).update("status", "từ chối")
                        }) {
                            Text("Từ chối", color = Color.Red)
                        }

                        Button(
                            onClick = { db.collection("orders").document(orderId).update("status", "đang chuẩn bị") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Duyệt đơn")
                        }
                    }
                    "đang chuẩn bị" -> {
                        Button(
                            onClick = { db.collection("orders").document(orderId).update("status", "đang giao") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Giao hàng")
                        }
                    }
                    "đang giao" -> {
                        Text("Đang chờ khách nhận...", color = Color.Gray, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    "thành công" -> {
                        Text("Đã giao thành công ✅", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}