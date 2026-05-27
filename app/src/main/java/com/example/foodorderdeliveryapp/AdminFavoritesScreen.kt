package com.example.foodorderdeliveryapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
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

// Khai báo data class nội bộ phục vụ cho việc đếm tổng số tim của món ăn
data class FavoriteCountItem(
    val id: String,
    val name: String,
    val image: String,
    val totalLikes: Int
)

@Composable
fun AdminFavoritesScreen() {
    val db = FirebaseFirestore.getInstance()
    val favoriteCounts = remember { mutableStateListOf<FavoriteCountItem>() }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        db.collection("favorites").addSnapshotListener { snapshot, _ ->
            if (snapshot != null) {
                favoriteCounts.clear()

                // Group các tài liệu theo món ăn (foodId) để thực hiện tính tổng lượt tym
                val rawDocs = snapshot.documents
                val groupedByFood = rawDocs.groupBy { it.getString("foodId") ?: "" }

                for ((foodId, docs) in groupedByFood) {
                    if (foodId.isNotEmpty() && docs.isNotEmpty()) {
                        val firstDoc = docs.first()
                        val name = firstDoc.getString("name") ?: "Món ăn"
                        val image = firstDoc.getString("image") ?: ""
                        val totalLikes = docs.size // Điểm này tính tổng số khách hàng đã thích món này

                        favoriteCounts.add(FavoriteCountItem(foodId, name, image, totalLikes))
                    }
                }
                // Sắp xếp món ăn có lượt thích nhiều nhất lên trên cùng
                favoriteCounts.sortByDescending { it.totalLikes }
            }
            isLoading = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.White).padding(16.dp)) {
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = FoodRed)
            }
        } else if (favoriteCounts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Chưa có khách hàng nào thả tim món ăn!", color = Color.Gray)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(favoriteCounts) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = item.image,
                                contentDescription = item.name,
                                modifier = Modifier.size(70.dp).clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Favorite, null, tint = FoodRed, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = " Tổng yêu thích: ",
                                        fontSize = 15.sp,
                                        color = Color.Gray
                                    )
                                    Text(
                                        text = "${item.totalLikes} lượt tim",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = FoodRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}