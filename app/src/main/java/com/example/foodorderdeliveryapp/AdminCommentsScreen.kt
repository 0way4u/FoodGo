package com.example.foodorderdeliveryapp

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Reply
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

data class AdminReviewStructure(
    val commentId: String = "",
    val userName: String = "",
    val content: String = "",
    val adminReply: String = ""
)

@Composable
fun AdminCommentsScreen() {
    val db = FirebaseFirestore.getInstance()
    val foodList = remember { mutableStateListOf<Fooditem>() }
    var selectedFood by remember { mutableStateOf<Fooditem?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        db.collection("foods").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                foodList.clear()
                for (doc in snapshot.documents) {
                    foodList.add(
                        Fooditem(
                            id = doc.id,
                            name = doc.getString("name") ?: "",
                            price = doc.get("price")?.toString() ?: "",
                            image = doc.getString("image") ?: "",
                            subDescription = doc.getString("subDescription") ?: "",
                            rating = doc.getDouble("rating") ?: 5.0,
                            reviewCount = doc.getLong("reviewCount")?.toInt() ?: 0
                        )
                    )
                }
            }
            isLoading = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (selectedFood == null) {
            Text("Chọn món ăn quản lý bình luận:", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
            Spacer(modifier = Modifier.height(10.dp))
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = FoodRed)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(foodList) { food ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
                            shape = RoundedCornerShape(16.dp),
                            onClick = { selectedFood = food }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = food.image,
                                    contentDescription = food.name,
                                    modifier = Modifier.size(60.dp).clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(food.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                    Text("Xem và phản hồi bình luận", fontSize = 13.sp, color = FoodRed)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selectedFood = null }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                }
                Text(selectedFood!!.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = FoodRed)
            }
            Spacer(modifier = Modifier.height(10.dp))
            AdminFoodCommentsList(foodId = selectedFood!!.id, db = db)
        }
    }
}

@Composable
fun AdminFoodCommentsList(foodId: String, db: FirebaseFirestore) {
    val comments = remember { mutableStateListOf<AdminReviewStructure>() }
    var isListLoading by remember { mutableStateOf(true) }
    val context = LocalContext.current

    LaunchedEffect(foodId) {
        db.collection("foods").document(foodId).collection("reviews")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    comments.clear()
                    for (doc in snapshot.documents) {
                        comments.add(
                            AdminReviewStructure(
                                commentId = doc.id,
                                userName = doc.getString("userName") ?: "Người dùng",
                                content = doc.getString("comment") ?: "",
                                adminReply = doc.getString("adminReply") ?: ""
                            )
                        )
                    }
                }
                isListLoading = false
            }
    }

    if (isListLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = FoodRed)
        }
    } else if (comments.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Chưa có bình luận nào.", color = Color.Gray)
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            items(comments) { comment ->
                var replyText by remember { mutableStateOf(comment.adminReply) }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(comment.userName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = FoodRed)
                        Text(comment.content, fontSize = 14.sp, modifier = Modifier.padding(vertical = 4.dp))

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color.LightGray)
                        Text("Phản hồi của Admin:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Gray)

                        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = replyText,
                                onValueChange = { replyText = it },
                                placeholder = { Text("Nhập nội dung trả lời...") },
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodRed),
                                shape = RoundedCornerShape(10.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    if (replyText.isNotBlank()) {
                                        db.collection("foods").document(foodId).collection("reviews").document(comment.commentId)
                                            .update("adminReply", replyText)
                                            .addOnSuccessListener {
                                                Toast.makeText(context, "Đã phản hồi bình luận!", Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                },
                                colors = IconButtonDefaults.iconButtonColors(containerColor = FoodRed)
                            ) {
                                Icon(Icons.Default.Reply, null, tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}