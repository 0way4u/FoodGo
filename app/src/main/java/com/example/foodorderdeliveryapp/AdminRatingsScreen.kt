package com.example.foodorderdeliveryapp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.foodorderdeliveryapp.ui.theme.FoodRed
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AdminRatingsScreen() {
    val db = FirebaseFirestore.getInstance()
    val foodList = remember { mutableStateListOf<Fooditem>() }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        db.collection("foods").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                foodList.clear()
                for (doc in snapshot.documents) {
                    val food = Fooditem(
                        id = doc.id,
                        name = doc.getString("name") ?: "",
                        price = doc.get("price")?.toString() ?: "",
                        image = doc.getString("image") ?: "",
                        subDescription = doc.getString("subDescription") ?: "",
                        rating = doc.getDouble("rating") ?: 5.0,
                        reviewCount = doc.getLong("reviewCount")?.toInt() ?: 0
                    )
                    foodList.add(food)
                }
            }
            isLoading = false
        }
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = FoodRed)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(foodList) { food ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = food.image,
                            contentDescription = food.name,
                            modifier = Modifier.size(70.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(food.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, null, tint = Color(0xFFFFB300), modifier = Modifier.size(18.dp))
                                // Sử dụng luôn hàm format bạn vừa viết trong Model
                                Text(" ${food.getFormattedRating()} ", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Text("(${food.reviewCount} lượt đánh giá)", color = Color.Gray, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}