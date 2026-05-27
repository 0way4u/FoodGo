package com.example.foodorderdeliveryapp

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Star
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
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDetailScreen(
    food: Fooditem,
    userEmail: String,
    userName: String,
    onBack: () -> Unit,
    onAddToCart: (Fooditem, Int) -> Unit
) {
    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()

    var quantity by remember { mutableIntStateOf(1) }
    var userRating by remember { mutableIntStateOf(5) }
    var userComment by remember { mutableStateOf("") }
    var isFavorite by remember { mutableStateOf(false) }
    val reviewsList = remember { mutableStateListOf<Map<String, Any>>() }

    LaunchedEffect(food.id, userEmail) {
        val favItemId = "${userEmail}_${food.id}"
        db.collection("favorites").document(favItemId)
            .addSnapshotListener { document, _ ->
                isFavorite = document != null && document.exists()
            }
    }

    LaunchedEffect(food.id) {
        db.collection("foods").document(food.id).collection("reviews")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { value, _ ->
                if (value != null) {
                    reviewsList.clear()
                    for (doc in value.documents) {
                        reviewsList.add(doc.data ?: emptyMap())
                    }
                }
            }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.White,
        topBar = {
            TopAppBar(
                title = { Text("Chi tiết món ăn", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(28.dp))
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val favItemId = "${userEmail}_${food.id}"
                        val favDocRef = db.collection("favorites").document(favItemId)

                        favDocRef.get().addOnSuccessListener { document ->
                            if (document.exists()) {
                                favDocRef.delete().addOnSuccessListener {
                                    Toast.makeText(context, "Đã xóa khỏi yêu thích!", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                val favData = mapOf(
                                    "userEmail" to userEmail,
                                    "foodId" to food.id,
                                    "name" to food.name,
                                    "price" to food.price,
                                    "image" to food.image,
                                    "rating" to food.rating
                                )
                                favDocRef.set(favData).addOnSuccessListener {
                                    Toast.makeText(context, "Đã thêm vào yêu thích!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) FoodRed else Color.Black,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            PriceAndOrderRow(
                price = food.price,
                onOrderClick = {
                    onAddToCart(food, quantity)
                    Toast.makeText(context, "Đã lưu $quantity suất ${food.name} vào giỏ hàng!", Toast.LENGTH_SHORT).show()
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            AsyncImage(
                model = food.image,
                contentDescription = food.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(text = food.name, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 12.dp)) {
                Icon(Icons.Default.Star, null, tint = Color(0xFFFFB300), modifier = Modifier.size(22.dp))
                Text(
                    text = " ${"%.1f".format(food.rating)} ",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Text(text = "• ${reviewsList.size} đánh giá", color = Color.Gray, fontSize = 15.sp)
            }

            Text(text = food.subDescription, color = Color.Gray, fontSize = 16.sp, lineHeight = 22.sp)
            Spacer(modifier = Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(Color(0xFFF5F5F5), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text("Chọn số lượng:", fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 16.dp))
                IconButton(onClick = { if (quantity > 1) quantity-- }) {
                    Text("-", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
                Text(quantity.toString(), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 12.dp))
                IconButton(onClick = { quantity++ }) {
                    Text("+", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = FoodRed)
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 24.dp), color = Color(0xFFEEEEEE))

            Text("Đánh giá của khách hàng", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Row(modifier = Modifier.padding(vertical = 8.dp)) {
                for (i in 1..5) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = if (i <= userRating) Color(0xFFFFB300) else Color.LightGray,
                        modifier = Modifier
                            .size(38.dp)
                            .clickable { userRating = i }
                            .padding(2.dp)
                    )
                }
            }

            OutlinedTextField(
                value = userComment,
                onValueChange = { userComment = it },
                placeholder = { Text("Món này có hợp khẩu vị bạn không?") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = FoodRed)
            )

            Button(
                onClick = {
                    if (userComment.isNotBlank()) {
                        submitReviewWithRating(db, food.id, userEmail, userName, userRating, userComment) {
                            userComment = ""
                            Toast.makeText(context, "Đã đăng đánh giá thành công!", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .align(Alignment.End),
                colors = ButtonDefaults.buttonColors(containerColor = FoodRed),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Gửi đánh giá", fontWeight = FontWeight.Bold)
            }

            Text("Bình luận từ khách hàng", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 16.dp))

            if (reviewsList.isEmpty()) {
                Text("Chưa có ai bình luận ", color = Color.Gray, modifier = Modifier.padding(vertical = 20.dp))
            } else {
                reviewsList.forEach { review ->
                    ReviewItem(review)
                }
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun ReviewItem(review: Map<String, Any>) {
    // SỬA: Ép kiểu an toàn (Số sao có thể là Long hoặc Double trong Firestore)
    val ratingValue = review["rating"]
    val rating = (ratingValue as? Number)?.toInt() ?: 5

    val comment = review["comment"] as? String ?: ""
    // SỬA: Lấy đúng trường "userName" đã truyền vào từ hàm submitReviewWithRating
    val name = review["userName"] as? String ?: "Người dùng"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F9F9)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, fontWeight = FontWeight.Bold, color = FoodRed, fontSize = 15.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Row {
                    repeat(5) { index ->
                        Icon(
                            Icons.Default.Star,
                            null,
                            tint = if (index < rating) Color(0xFFFFB300) else Color.LightGray,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            Text(text = comment, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp), color = Color.DarkGray)
        }
    }
}

@Composable
fun PriceAndOrderRow(price: String, onOrderClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shadowElevation = 15.dp,
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding()
        ) {
            Button(
                onClick = onOrderClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D2D2D)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text("Thêm vào giỏ • ${price}đ", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

fun submitReviewWithRating(db: FirebaseFirestore, foodId: String, email: String, userName: String, rating: Int, comment: String, onSuccess: () -> Unit) {
    val foodRef = db.collection("foods").document(foodId)
    // Dữ liệu sẽ lưu userName thay vì email ở trường "userName"
    val reviewData = mapOf(
        "userEmail" to email,
        "userName" to userName,
        "rating" to rating,
        "comment" to comment,
        "timestamp" to Timestamp.now()
    )

    db.runTransaction { transaction ->
        val snapshot = transaction.get(foodRef)
        val currentRating = snapshot.getDouble("rating") ?: 0.0
        val currentReviewCount = snapshot.getLong("reviewCount") ?: 0L

        val newCount = currentReviewCount + 1
        val newRating = ((currentRating * currentReviewCount) + rating) / newCount

        val newReviewRef = foodRef.collection("reviews").document()
        transaction.set(newReviewRef, reviewData)

        transaction.update(foodRef, mapOf("rating" to newRating, "reviewCount" to newCount))
    }.addOnSuccessListener {
        onSuccess()
    }
}