package com.example.foodorderdeliveryapp

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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

@Composable
fun AdminFoodScreen() {
    val db = FirebaseFirestore.getInstance()
    val context = LocalContext.current
    val foodList = remember { mutableStateListOf<Fooditem>() }
    var showDialog by remember { mutableStateOf(false) }

    // State của Form nhập liệu
    var editingId by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var image by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    // Tự động tải dữ liệu thực tế từ Firestore
    LaunchedEffect(Unit) {
        db.collection("foods").addSnapshotListener { value, error ->
            if (error != null) {
                Toast.makeText(context, "Lỗi tải dữ liệu: ${error.message}", Toast.LENGTH_SHORT).show()
                return@addSnapshotListener
            }
            if (value != null) {
                foodList.clear()
                for (doc in value.documents) {
                    foodList.add(Fooditem(
                        id = doc.id,
                        name = doc.getString("name") ?: "",
                        price = doc.get("price")?.toString() ?: "0",
                        image = doc.getString("image") ?: "",
                        subDescription = doc.getString("subDescription") ?: "",
                        rating = doc.getDouble("rating") ?: 5.0,
                        isFavorite = false,
                        quantity = 1
                    ))
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "QUẢN LÝ THỰC ĐƠN",
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = FoodRed
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Nút thêm món mới
        Button(
            onClick = {
                editingId = null; name = ""; price = ""; image = ""; desc = ""; showDialog = true
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = FoodRed),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text(" THÊM MÓN MỚI", fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(foodList) { food ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(15.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = food.image,
                            contentDescription = null,
                            modifier = Modifier
                                .size(70.dp)
                                .clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )

                        Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(food.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("${food.price}đ", color = FoodRed, fontWeight = FontWeight.SemiBold)
                        }

                        // Nhóm nút chức năng
                        Row {
                            IconButton(onClick = {
                                editingId = food.id
                                name = food.name
                                price = food.price
                                image = food.image
                                desc = food.subDescription
                                showDialog = true
                            }) {
                                Icon(Icons.Default.Edit, contentDescription = "Sửa", tint = Color(0xFF2196F3))
                            }

                            IconButton(onClick = {
                                db.collection("foods").document(food.id).delete()
                                    .addOnSuccessListener {
                                        Toast.makeText(context, "Đã xóa món ăn", Toast.LENGTH_SHORT).show()
                                    }
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = Color.Red.copy(0.7f))
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog thêm/sửa món ăn
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Text(
                    text = if (editingId == null) "Thêm món mới" else "Sửa thông tin món",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Tên món ăn") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Giá tiền (đ)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = image, onValueChange = { image = it }, label = { Text("URL hình ảnh") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Mô tả món ăn") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isBlank() || price.isBlank()) {
                            Toast.makeText(context, "Vui lòng nhập đủ tên và giá!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        val data = mapOf(
                            "name" to name,
                            "price" to price,
                            "image" to image,
                            "subDescription" to desc,
                            "rating" to 5.0 // Món mới mặc định 5 sao
                        )

                        if (editingId == null) {
                            db.collection("foods").add(data)
                                .addOnSuccessListener {
                                    showDialog = false
                                    Toast.makeText(context, "Thêm thành công!", Toast.LENGTH_SHORT).show()
                                }
                        } else {
                            db.collection("foods").document(editingId!!).update(data)
                                .addOnSuccessListener {
                                    showDialog = false
                                    Toast.makeText(context, "Cập nhật thành công!", Toast.LENGTH_SHORT).show()
                                }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodRed)
                ) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Hủy") }
            }
        )
    }
}