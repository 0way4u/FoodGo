package com.example.foodorderdeliveryapp

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodorderdeliveryapp.ui.theme.FoodRed
import com.google.firebase.firestore.FirebaseFirestore
import coil.compose.AsyncImage

@Composable
fun AdminCategoriesScreen() {
    val db = FirebaseFirestore.getInstance()
    val context = LocalContext.current

    val categories = remember { mutableStateListOf<Map<String, Any>>() }
    var expandedCategoryName by remember { mutableStateOf<String?>(null) }
    val foodItems = remember { mutableStateListOf<Map<String, Any>>() }
    val allProducts = remember { mutableStateListOf<Map<String, Any>>() }

    var showCategoryDialog by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<Map<String, Any>?>(null) }
    var categoryNameInput by remember { mutableStateOf("") }

    var showFoodSelectionDialog by remember { mutableStateOf(false) }
    // Danh sách lưu trữ ID của các món ăn được admin tích chọn tạm thời trong Dialog
    val selectedFoodIds = remember { mutableStateListOf<String>() }

    // 1. Lắng nghe Realtime danh mục từ Firebase
    LaunchedEffect(Unit) {
        db.collection("categories").addSnapshotListener { querySnapshot, _ ->
            if (querySnapshot != null) {
                categories.clear()
                for (doc in querySnapshot.documents) {
                    categories.add(mapOf("id" to doc.id, "name" to (doc.getString("name") ?: "")))
                }
            }
        }
    }

    // 2. Lắng nghe Realtime các món thuộc danh mục đang mở rộng
    LaunchedEffect(expandedCategoryName) {
        if (expandedCategoryName != null) {
            db.collection("foods").whereEqualTo("category", expandedCategoryName)
                .addSnapshotListener { querySnapshot, _ ->
                    if (querySnapshot != null) {
                        foodItems.clear()
                        for (doc in querySnapshot.documents) {
                            val data = doc.data?.toMutableMap() ?: mutableMapOf()
                            data["id"] = doc.id
                            foodItems.add(data)
                        }
                    }
                }
        } else {
            foodItems.clear()
        }
    }

    // 3. Tải toàn bộ món ăn từ Manage Products phục vụ Dialog gán loại
    LaunchedEffect(showFoodSelectionDialog) {
        if (showFoodSelectionDialog) {
            db.collection("foods").get().addOnSuccessListener { querySnapshot ->
                allProducts.clear()
                selectedFoodIds.clear() // Reset danh sách chọn mỗi lần mở dialog
                for (doc in querySnapshot.documents) {
                    val data = doc.data?.toMutableMap() ?: mutableMapOf()
                    val foodId = doc.id
                    data["id"] = foodId
                    allProducts.add(data)

                    // Nếu món ăn này vốn dĩ đã thuộc category này rồi thì tự động tích chọn sẵn luôn
                    val currentCat = data["category"] as? String ?: ""
                    if (currentCat == expandedCategoryName) {
                        selectedFoodIds.add(foodId)
                    }
                }
            }
        }
    }

    // --- DIALOG: THÊM / SỬA TÊN DANH MỤC ---
    if (showCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text(if (selectedCategory == null) "Thêm danh mục mới" else "Sửa tên danh mục", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = categoryNameInput,
                    onValueChange = { categoryNameInput = it },
                    label = { Text("Tên danh mục") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FoodRed),
                    onClick = {
                        if (categoryNameInput.isNotBlank()) {
                            val newName = categoryNameInput.trim()
                            if (selectedCategory == null) {
                                db.collection("categories").add(mapOf("name" to newName))
                                Toast.makeText(context, "Đã thêm loại sản phẩm!", Toast.LENGTH_SHORT).show()
                            } else {
                                val oldName = selectedCategory!!["name"] as String
                                val catId = selectedCategory!!["id"] as String
                                db.collection("categories").document(catId).update("name", newName)

                                db.collection("foods").whereEqualTo("category", oldName).get()
                                    .addOnSuccessListener { snapshots ->
                                        for (doc in snapshots.documents) {
                                            db.collection("foods").document(doc.id).update("category", newName)
                                        }
                                    }
                                Toast.makeText(context, "Đã sửa và đồng bộ danh mục!", Toast.LENGTH_SHORT).show()
                            }
                            showCategoryDialog = false
                        }
                    }
                ) { Text("Xác nhận") }
            },
            dismissButton = { TextButton(onClick = { showCategoryDialog = false }) { Text("Hủy", color = Color.Gray) } }
        )
    }

    // --- DIALOG: CHỌN NHIỀU MÓN ĂN VÀ ẤN XÁC NHẬN (LÀM THEO YÊU CẦU) ---
    if (showFoodSelectionDialog && expandedCategoryName != null) {
        AlertDialog(
            onDismissRequest = { showFoodSelectionDialog = false },
            title = { Text("Chọn món ăn thêm vào [ $expandedCategoryName ]", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                    if (allProducts.isEmpty()) {
                        Text("Không có món ăn nào dữ liệu.", color = Color.Gray, fontSize = 14.sp)
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(allProducts) { food ->
                                val foodId = food["id"] as String
                                val currentCat = food["category"] as? String ?: ""
                                val imageUrl = food["image"] as? String ?: ""

                                // Kiểm tra xem ID món ăn này có nằm trong danh sách đang được tick chọn hay không
                                val isSelected = selectedFoodIds.contains(foodId)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isSelected) Color(0xFFE8F5E9) else Color(0xFFF5F5F5),
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            // Click vào dòng: Nếu đã chọn thì bỏ chọn, chưa chọn thì thêm vào danh sách chọn tạm thời
                                            if (isSelected) {
                                                selectedFoodIds.remove(foodId)
                                            } else {
                                                selectedFoodIds.add(foodId)
                                            }
                                        }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Giao diện ảnh sản phẩm
                                    AsyncImage(
                                        model = imageUrl,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                        contentScale = ContentScale.Fit
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = food["name"] as? String ?: "", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text(
                                            text = if (currentCat.isBlank()) "Chưa phân loại" else "Đang thuộc loại: $currentCat",
                                            color = if (currentCat == expandedCategoryName) Color(0xFF2E7D32) else Color.Gray,
                                            fontSize = 12.sp
                                        )
                                    }

                                    // Thay đổi Icon hiển thị trực quan dựa trên danh sách chọn nhiều món
                                    if (isSelected) {
                                        Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF2E7D32))
                                    } else {
                                        Icon(Icons.Default.AddCircle, null, tint = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                // Nút Xác Nhận: Lưu toàn bộ các món đã chọn lên Firebase cùng một lúc
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                    onClick = {
                        val batch = db.batch()

                        // 1. Đối với tất cả sản phẩm đang hiển thị
                        allProducts.forEach { food ->
                            val foodId = food["id"] as String
                            val docRef = db.collection("foods").document(foodId)
                            val wasInThisCat = (food["category"] as? String ?: "") == expandedCategoryName
                            val isInNewSelection = selectedFoodIds.contains(foodId)

                            if (isInNewSelection && !wasInThisCat) {
                                // Nếu được tích chọn và trước đó chưa thuộc nhóm này -> cập nhật thành nhóm mới
                                batch.update(docRef, "category", expandedCategoryName)
                            } else if (!isInNewSelection && wasInThisCat) {
                                // Nếu bị admin bỏ tích chọn và trước đó đang thuộc nhóm này -> gỡ loại ra (để trống)
                                batch.update(docRef, "category", "")
                            }
                        }

                        // Thực thi Batch commit đồng loạt lên Firestore
                        batch.commit().addOnSuccessListener {
                            Toast.makeText(context, "Đã cập nhật danh sách món ăn thành công!", Toast.LENGTH_SHORT).show()
                            showFoodSelectionDialog = false
                        }.addOnFailureListener {
                            Toast.makeText(context, "Lỗi cập nhật dữ liệu!", Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text("Xác nhận thêm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFoodSelectionDialog = false }) {
                    Text("Hủy bỏ", color = Color.Gray)
                }
            }
        )
    }

    // --- GIAO DIỆN MÀN HÌNH CHÍNH QUẢN LÝ ---
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F9FA))
            .padding(16.dp)
    ) {
        Button(
            onClick = {
                selectedCategory = null
                categoryNameInput = ""
                showCategoryDialog = true
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Thêm loại danh mục mới", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(categories, key = { it["id"] as String }) { cat ->
                val catId = cat["id"] as String
                val catName = cat["name"] as String
                val isExpanded = expandedCategoryName == catName

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedCategoryName = if (isExpanded) null else catName }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.FolderOpen else Icons.Default.Folder,
                                contentDescription = null,
                                tint = FoodRed
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = catName,
                                modifier = Modifier.weight(1f),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF222222)
                            )

                            IconButton(onClick = {
                                selectedCategory = cat
                                categoryNameInput = catName
                                showCategoryDialog = true
                            }) { Icon(Icons.Default.Edit, null, tint = Color.Gray, modifier = Modifier.size(20.dp)) }

                            IconButton(onClick = {
                                db.collection("categories").document(catId).delete().addOnSuccessListener {
                                    Toast.makeText(context, "Đã xóa danh mục!", Toast.LENGTH_SHORT).show()
                                    db.collection("foods").whereEqualTo("category", catName).get()
                                        .addOnSuccessListener { snapshots ->
                                            for (document in snapshots.documents) {
                                                db.collection("foods").document(document.id).update("category", "")
                                            }
                                        }
                                }
                            }) { Icon(Icons.Default.Delete, null, tint = Color.LightGray, modifier = Modifier.size(20.dp)) }
                        }

                        // Danh sách các món ăn xổ xuống khi nhấn vào danh mục
                        AnimatedVisibility(visible = isExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFFAFAFA))
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Sản phẩm thuộc loại này:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Gray)

                                    TextButton(onClick = { showFoodSelectionDialog = true }) {
                                        Icon(Icons.Default.AddCircle, null, tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Chọn món ", color = Color(0xFF2E7D32), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (foodItems.isEmpty()) {
                                    Text("Chưa có món ăn nào.", color = Color.LightGray, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
                                } else {
                                    foodItems.forEach { food ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = food["image"] as? String ?: "",
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(45.dp)
                                                    .clip(RoundedCornerShape(8.dp)),
                                                contentScale = ContentScale.Fit
                                            )

                                            Spacer(modifier = Modifier.width(12.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(food["name"] as? String ?: "", fontWeight = FontWeight.Medium, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${food["price"]}đ", color = FoodRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            }

                                            IconButton(onClick = {
                                                db.collection("foods").document(food["id"] as String)
                                                    .update("category", "")
                                                    .addOnSuccessListener {
                                                        Toast.makeText(context, "Đã gỡ món khỏi danh mục!", Toast.LENGTH_SHORT).show()
                                                    }
                                            }) { Icon(Icons.Default.Close, null, tint = Color.Gray, modifier = Modifier.size(18.dp)) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}