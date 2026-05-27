package com.example.foodorderdeliveryapp

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import com.example.foodorderdeliveryapp.ui.theme.FoodRed
import coil.compose.AsyncImage

@Composable
fun HomeScreen(
    userEmail: String,
    onFoodClick: (Fooditem) -> Unit,
    onLogout: () -> Unit
) {
    val db = FirebaseFirestore.getInstance()
    val context = LocalContext.current

    val foodList = remember { mutableStateListOf<Fooditem>() }
    val firestoreFavoriteList = remember { mutableStateListOf<Fooditem>() }

    // Đống bộ Realtime danh mục từ Firebase đổ vào thanh Tab cuộn ngang
    val categoriesList = remember { mutableStateListOf<String>() }

    var currentTab by remember { mutableStateOf("home") }
    var userData by remember { mutableStateOf<UserProfile?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf("Tất cả") } // State quản lý danh mục được chọn

    // Lắng nghe dữ liệu danh sách món ăn và thông tin User
    LaunchedEffect(userEmail) {
        db.collection("foods").addSnapshotListener { value, _ ->
            if (value != null) {
                foodList.clear()
                for (doc in value.documents) {
                    val item = Fooditem(
                        id = doc.id,
                        name = doc.getString("name") ?: "Sản phẩm mới",
                        price = doc.get("price")?.toString() ?: "0",
                        subDescription = doc.getString("subDescription") ?: "",
                        rating = doc.getDouble("rating") ?: 5.0,
                        image = doc.getString("image") ?: "",
                        isFavorite = false,
                        quantity = 1,
                        category = doc.getString("category") ?: "" // Lấy thêm thuộc tính loại để phục vụ bộ lọc
                    )
                    foodList.add(item)
                }
            }
        }

        db.collection("users").document(userEmail).addSnapshotListener { doc, _ ->
            if (doc != null && doc.exists()) {
                userData = doc.toObject(UserProfile::class.java)
            }
        }
    }

    // LẮNG NGHE DANH MỤC (CATEGORIES) REALTIME TỪ FIREBASE
    LaunchedEffect(Unit) {
        db.collection("categories").addSnapshotListener { value, _ ->
            if (value != null) {
                categoriesList.clear()
                categoriesList.add("Tất cả") // Luôn ưu tiên Tab hiển thị tất cả sản phẩm
                for (doc in value.documents) {
                    val name = doc.getString("name") ?: ""
                    if (name.isNotBlank()) {
                        categoriesList.add(name)
                    }
                }
            }
        }
    }

    // LẮNG NGHE DANH SÁCH YÊU THÍCH REALTIME TỪ FIRESTORE
    LaunchedEffect(userEmail) {
        db.collection("favorites")
            .whereEqualTo("userEmail", userEmail)
            .addSnapshotListener { value, _ ->
                if (value != null) {
                    firestoreFavoriteList.clear()
                    for (doc in value.documents) {
                        val item = Fooditem(
                            id = doc.getString("foodId") ?: "",
                            name = doc.getString("name") ?: "",
                            price = doc.getString("price") ?: "0",
                            image = doc.getString("image") ?: "",
                            rating = doc.getDouble("rating") ?: 5.0,
                            subDescription = "",
                            isFavorite = true,
                            quantity = 1
                        )
                        firestoreFavoriteList.add(item)
                    }
                }
            }
    }

    Scaffold(
        containerColor = Color.White,
        bottomBar = {
            CustomBottomNavigation(selectedTab = currentTab, onTabSelected = { currentTab = it })
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                "home" -> HomeMainContent(
                    userData = userData,
                    foodList = foodList,
                    categoriesList = categoriesList,
                    selectedCat = selectedCat,
                    onCategorySelect = { selectedCat = it },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    onFoodClick = onFoodClick,
                    favoriteList = firestoreFavoriteList,
                    onFavoriteToggle = { food ->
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
                    },
                    onAddToCart = { food ->
                        val cartItemId = "${userEmail}_${food.id}"
                        db.collection("carts").document(cartItemId).get()
                            .addOnSuccessListener { document ->
                                if (document.exists()) {
                                    val oldQty = document.getLong("quantity") ?: 1L
                                    db.collection("carts").document(cartItemId).update("quantity", oldQty + 1)
                                } else {
                                    val cartData = mapOf(
                                        "userEmail" to userEmail,
                                        "foodId" to food.id,
                                        "name" to food.name,
                                        "price" to food.price,
                                        "image" to food.image,
                                        "quantity" to 1L
                                    )
                                    db.collection("carts").document(cartItemId).set(cartData)
                                }
                                Toast.makeText(context, "Đã thêm vào giỏ hàng!", Toast.LENGTH_SHORT).show()
                            }
                    }
                )

                "favorite" -> FavoriteScreenContent(
                    userEmail = userEmail,
                    favoriteList = firestoreFavoriteList,
                    onFoodClick = onFoodClick
                )

                "cart" -> CartScreen(userEmail = userEmail)

                "account" -> AccountScreen(user = userData, onLogout = onLogout)
            }
        }
    }
}

@Composable
fun HomeMainContent(
    userData: UserProfile?,
    foodList: List<Fooditem>,
    categoriesList: List<String>,
    selectedCat: String,
    onCategorySelect: (String) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onFoodClick: (Fooditem) -> Unit,
    onFavoriteToggle: (Fooditem) -> Unit,
    favoriteList: List<Fooditem>,
    onAddToCart: (Fooditem) -> Unit
) {
    // KẾT HỢP BỘ LỌC SONG SONG: DANH MỤC TỪ ADMIN VÀ THANH TÌM KIẾM
    val filteredList = foodList.filter { food ->
        val matchesCategory = (selectedCat == "Tất cả") || (food.category == selectedCat)
        val matchesSearch = food.name.contains(searchQuery, ignoreCase = true)
        matchesCategory && matchesSearch
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        HeaderSection(userName = userData?.name ?: "Bạn")

        SearchBarSection(query = searchQuery, onQueryChange = onSearchQueryChange)

        // Đổ danh sách Categories lấy động từ Realtime Firebase xuống Component
        CategorySection(
            categories = categoriesList,
            selectedCategory = selectedCat,
            onCategorySelected = onCategorySelect
        )

        if (filteredList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Không tìm thấy món ăn nào thuộc nhóm này", color = Color.Gray)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize().padding(top = 10.dp)
            ) {
                items(filteredList, key = { it.id }) { food ->
                    val isFav = favoriteList.any { it.id == food.id }
                    FoodCard(
                        food = food,
                        onClick = { onFoodClick(food) },
                        isFavorite = isFav,
                        onFavoriteToggle = { onFavoriteToggle(food) },
                        onAddToCart = { onAddToCart(food) }
                    )
                }
            }
        }
    }
}

@Composable
fun SearchBarSection(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Tìm kiếm món ăn...", color = Color.Gray) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        shape = RoundedCornerShape(25.dp),
        leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Gray) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Clear, null)
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.LightGray,
            unfocusedBorderColor = Color(0xFFF5F5F5),
            focusedContainerColor = Color(0xFFF5F5F5),
            unfocusedContainerColor = Color(0xFFF5F5F5)
        ),
        singleLine = true
    )
}

@Composable
fun FoodCard(
    food: Fooditem,
    onClick: () -> Unit,
    isFavorite: Boolean,
    onFavoriteToggle: () -> Unit,
    onAddToCart: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .shadow(4.dp, RoundedCornerShape(25.dp)),
        shape = RoundedCornerShape(25.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = onAddToCart, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.AddCircle, null, tint = FoodRed)
                }
                IconButton(onClick = onFavoriteToggle, modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavorite) FoodRed else Color.Black
                    )
                }
            }
            AsyncImage(
                model = food.image,
                contentDescription = null,
                modifier = Modifier.size(100.dp).align(Alignment.CenterHorizontally),
                contentScale = ContentScale.Fit
            )
            Text(food.name, fontWeight = FontWeight.Bold, maxLines = 1, fontSize = 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "${food.price}đ", color = FoodRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, null, tint = Color(0xFFFFB300), modifier = Modifier.size(14.dp))
                    Text(text = "%.1f".format(food.rating), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun HeaderSection(userName: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text("FoodGo", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = FoodRed)
            Text("Chào $userName, hôm nay ăn gì?", fontSize = 14.sp, color = Color.Gray)
        }
        Box(modifier = Modifier.size(45.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF5F5F5)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Person, null, tint = Color.Gray)
        }
    }
}

@Composable
fun CategorySection(
    categories: List<String>,
    selectedCategory: String,
    onCategorySelected: (String) -> Unit
) {
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 10.dp)) {
        categories.forEach { cat ->
            Button(
                onClick = { onCategorySelected(cat) },
                modifier = Modifier.padding(end = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedCategory == cat) FoodRed else Color(0xFFF5F5F5)
                )
            ) {
                Text(cat, color = if (selectedCategory == cat) Color.White else Color.Black)
            }
        }
    }
}

@Composable
fun FavoriteScreenContent(
    userEmail: String,
    favoriteList: List<Fooditem>,
    onFoodClick: (Fooditem) -> Unit
) {
    val db = FirebaseFirestore.getInstance()

    Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
        Text("Món ăn yêu thích", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        if (favoriteList.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Danh sách trống", color = Color.Gray)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(favoriteList) { food ->
                    FoodCard(
                        food = food,
                        onClick = { onFoodClick(food) },
                        isFavorite = true,
                        onFavoriteToggle = {
                            val favItemId = "${userEmail}_${food.id}"
                            db.collection("favorites").document(favItemId).delete()
                        },
                        onAddToCart = {}
                    )
                }
            }
        }
    }
}

@Composable
fun CustomBottomNavigation(selectedTab: String, onTabSelected: (String) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(70.dp),
        color = FoodRed,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onTabSelected("home") }) {
                Icon(Icons.Default.Home, null, tint = if(selectedTab=="home") Color.White else Color.White.copy(0.6f))
            }
            IconButton(onClick = { onTabSelected("account") }) {
                Icon(Icons.Default.Person, null, tint = if(selectedTab=="account") Color.White else Color.White.copy(0.6f))
            }
            IconButton(onClick = { onTabSelected("cart") }) {
                Icon(Icons.Default.ShoppingCart, null, tint = if(selectedTab=="cart") Color.White else Color.White.copy(0.6f))
            }
            IconButton(onClick = { onTabSelected("favorite") }) {
                Icon(Icons.Default.Favorite, null, tint = if(selectedTab=="favorite") Color.White else Color.White.copy(0.6f))
            }
        }
    }
}