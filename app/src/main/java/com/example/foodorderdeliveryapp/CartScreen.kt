package com.example.foodorderdeliveryapp

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Edit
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
import coil.compose.AsyncImage
import com.example.foodorderdeliveryapp.ui.theme.FoodRed
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(userEmail: String) {
    val db = FirebaseFirestore.getInstance()
    val context = LocalContext.current

    var showDialog by remember { mutableStateOf(false) }
    var phoneNumber by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    val paymentOptions = listOf("Thanh toán khi giao", "Mã QR (Sắp ra mắt)")
    var selectedPaymentOption by remember { mutableStateOf(paymentOptions[0]) }

    val firestoreCartList = remember { mutableStateListOf<Map<String, Any>>() }
    val paidOrders = remember { mutableStateListOf<Map<String, Any>>() }

    var isHistoryVisible by remember { mutableStateOf(false) }
    var editingOrder by remember { mutableStateOf<Map<String, Any>?>(null) }

    var orderIdToCancel by remember { mutableStateOf<String?>(null) }
    val cancelReasons = listOf("Muốn thay đổi món ăn/đồ uống", "Nhập sai địa chỉ/Số điện thoại", "Thời gian giao hàng quá lâu", "Tôi tìm thấy cửa hàng khác rẻ hơn", "Lý do khác")
    var selectedCancelReason by remember { mutableStateOf(cancelReasons[0]) }
    var customCancelReason by remember { mutableStateOf("") }

    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    LaunchedEffect(userEmail) {
        db.collection("carts").whereEqualTo("userEmail", userEmail)
            .addSnapshotListener { value, _ ->
                if (value != null) {
                    firestoreCartList.clear()
                    for (doc in value.documents) {
                        val data = doc.data?.toMutableMap() ?: mutableMapOf()
                        data["cartDocId"] = doc.id
                        firestoreCartList.add(data)
                    }
                }
            }
    }

    LaunchedEffect(userEmail) {
        db.collection("orders").whereEqualTo("userEmail", userEmail)
            .orderBy("orderDate", Query.Direction.DESCENDING)
            .addSnapshotListener { value, _ ->
                if (value != null) {
                    paidOrders.clear()
                    for (doc in value.documents) {
                        val data = doc.data?.toMutableMap() ?: mutableMapOf()
                        data["id"] = doc.id
                        paidOrders.add(data)
                    }
                }
            }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = Color.White,
            title = { Text("Thông tin nhận hàng", fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Color(0xFF111111)) },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = phoneNumber, onValueChange = { phoneNumber = it },
                        label = { Text("Số điện thoại") }, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp), singleLine = true
                    )
                    OutlinedTextField(
                        value = address, onValueChange = { address = it },
                        label = { Text("Địa chỉ nhận hàng") }, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp), singleLine = true
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text("Phương thức thanh toán", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.Gray)
                    Column(Modifier.selectableGroup()) {
                        paymentOptions.forEach { optionText ->
                            val isQrOption = optionText.contains("QR")
                            Row(
                                Modifier.fillMaxWidth().height(40.dp)
                                    .selectable(
                                        selected = (optionText == selectedPaymentOption),
                                        onClick = { if (!isQrOption) selectedPaymentOption = optionText },
                                        enabled = !isQrOption
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = (optionText == selectedPaymentOption),
                                    onClick = { if (!isQrOption) selectedPaymentOption = optionText },
                                    enabled = !isQrOption,
                                    colors = RadioButtonDefaults.colors(selectedColor = FoodRed)
                                )
                                Text(text = optionText, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp), color = if (isQrOption) Color.Gray else Color(0xFF333333))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (phoneNumber.isNotBlank() && address.isNotBlank()) {
                            val totalAmount = firestoreCartList.sumOf {
                                val price = (it["price"] as? String)?.toDoubleOrNull() ?: 0.0
                                val qty = (it["quantity"] as? Long)?.toInt() ?: 1
                                price * qty
                            }
                            val itemsDetail = firestoreCartList.map {
                                mapOf(
                                    "name" to (it["name"] as? String ?: ""),
                                    "quantity" to ((it["quantity"] as? Long)?.toInt() ?: 1),
                                    "price" to ((it["price"] as? String)?.toDoubleOrNull() ?: 0.0)
                                )
                            }
                            val orderData = mapOf(
                                "userEmail" to userEmail,
                                "items" to firestoreCartList.map { "${it["name"]} (x${it["quantity"]})" },
                                "itemsDetail" to itemsDetail,
                                "itemImages" to firestoreCartList.map { it["image"] as? String ?: "" },
                                "total" to totalAmount,
                                "status" to "đang đợi duyệt",
                                "phone" to phoneNumber,
                                "address" to address,
                                "paymentMethod" to "COD",
                                "orderDate" to Timestamp.now(),
                                "receivedDate" to null
                            )
                            db.collection("orders").add(orderData).addOnSuccessListener {
                                firestoreCartList.forEach { item -> db.collection("carts").document(item["cartDocId"] as String).delete() }
                                phoneNumber = ""
                                address = ""
                                showDialog = false
                                Toast.makeText(context, "Đặt hàng thành công!", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(context, "Vui lòng nhập đầy đủ thông tin!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FoodRed),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("Xác nhận", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Hủy", color = Color.Gray) } }
        )
    }

    if (editingOrder != null) {
        val currentOrder = editingOrder!!
        val orderId = currentOrder["id"] as String
        var editPhone by remember { mutableStateOf(currentOrder["phone"] as? String ?: "") }
        var editAddress by remember { mutableStateOf(currentOrder["address"] as? String ?: "") }
        val rawDetail = currentOrder["itemsDetail"] as? List<*>
        val totalAmount = (currentOrder["total"] as? Number)?.toDouble() ?: 0.0

        val editableItems = remember {
            mutableStateListOf<Map<String, Any>>().apply {
                if (rawDetail != null && rawDetail.isNotEmpty()) {
                    rawDetail.forEach { itemObj ->
                        val m = itemObj as? Map<*, *>
                        if (m != null) {
                            add(mapOf(
                                "name" to (m["name"] as? String ?: "Món ăn"),
                                "quantity" to ((m["quantity"] as? Number)?.toInt() ?: 1),
                                "price" to ((m["price"] as? Number)?.toDouble() ?: 0.0)
                            ))
                        }
                    }
                } else {
                    val fallbackItems = currentOrder["items"] as? List<*> ?: emptyList<Any>()
                    val defaultPricePerItem = totalAmount / if (fallbackItems.isNotEmpty()) fallbackItems.size else 1
                    fallbackItems.forEach { itemObj ->
                        val itemStr = itemObj.toString().replace("[", "").replace("]", "").replace(")", "")
                        if (itemStr.isNotBlank()) {
                            val parts = itemStr.split(" (x")
                            val name = parts.getOrNull(0)?.trim() ?: "Món ăn"
                            val qty = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 1
                            val unitPrice = if (totalAmount > 0) (defaultPricePerItem / qty) else 40000.0
                            add(mapOf("name" to name, "quantity" to qty, "price" to unitPrice))
                        }
                    }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { editingOrder = null },
            shape = RoundedCornerShape(18.dp),
            containerColor = Color.White,
            title = { Text("Chỉnh sửa đơn hàng", fontWeight = FontWeight.Bold, fontSize = 19.sp, color = Color(0xFF111111)) },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editPhone, onValueChange = { editPhone = it },
                        label = { Text("Số điện thoại mới") }, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp), singleLine = true
                    )
                    OutlinedTextField(
                        value = editAddress, onValueChange = { editAddress = it },
                        label = { Text("Địa chỉ nhận hàng mới") }, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp), singleLine = true
                    )

                    Text("Thay đổi số lượng món đặt:", fontWeight = FontWeight.Bold, color = Color.DarkGray, fontSize = 14.sp)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        editableItems.forEachIndexed { index, item ->
                            val name = item["name"] as? String ?: "Món ăn"
                            val currentQty = (item["quantity"] as? Number)?.toInt() ?: 1

                            Row(
                                modifier = Modifier.fillMaxWidth().background(Color(0xFFF5F5F5), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(name, modifier = Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { if (currentQty > 1) editableItems[index] = item.toMutableMap().apply { put("quantity", currentQty - 1) } },
                                        modifier = Modifier.size(28.dp)
                                    ) { Icon(Icons.Default.RemoveCircleOutline, null, tint = FoodRed) }

                                    Text("$currentQty", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 8.dp))

                                    IconButton(
                                        onClick = { editableItems[index] = item.toMutableMap().apply { put("quantity", currentQty + 1) } },
                                        modifier = Modifier.size(28.dp)
                                    ) { Icon(Icons.Default.AddCircleOutline, null, tint = FoodRed) }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FoodRed),
                    shape = RoundedCornerShape(10.dp),
                    onClick = {
                        if (editPhone.isNotBlank() && editAddress.isNotBlank()) {
                            val newTotal = editableItems.sumOf {
                                val p = (it["price"] as? Number)?.toDouble() ?: 0.0
                                val q = (it["quantity"] as? Number)?.toInt() ?: 1
                                p * q
                            }
                            db.collection("orders").document(orderId)
                                .update(mapOf(
                                    "phone" to editPhone,
                                    "address" to editAddress,
                                    "itemsDetail" to editableItems.toList(),
                                    "items" to editableItems.map { "${it["name"]} (x${it["quantity"]})" },
                                    "total" to if (newTotal > 0) newTotal else totalAmount
                                )).addOnSuccessListener {
                                    Toast.makeText(context, "Đã cập nhật đơn hàng thành công!", Toast.LENGTH_SHORT).show()
                                    editingOrder = null
                                }
                        }
                    }
                ) { Text("Lưu thay đổi", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { editingOrder = null }) { Text("Hủy bỏ", color = Color.Gray) } }
        )
    }

    if (orderIdToCancel != null) {
        AlertDialog(
            onDismissRequest = { orderIdToCancel = null },
            shape = RoundedCornerShape(18.dp),
            containerColor = Color.White,
            title = { Text("Lý do hủy đơn hàng?", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF111111)) },
            text = {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Vui lòng chọn lý do để giúp chúng tôi cải thiện dịch vụ tốt hơn:", fontSize = 13.sp, color = Color.Gray)

                    Column(Modifier.selectableGroup()) {
                        cancelReasons.forEach { reason ->
                            Row(
                                modifier = Modifier.fillMaxWidth().height(36.dp)
                                    .selectable(
                                        selected = (reason == selectedCancelReason),
                                        onClick = { selectedCancelReason = reason }
                                    ),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = (reason == selectedCancelReason),
                                    onClick = { selectedCancelReason = reason },
                                    colors = RadioButtonDefaults.colors(selectedColor = FoodRed)
                                )
                                Text(text = reason, fontSize = 14.sp, modifier = Modifier.padding(start = 4.dp), color = Color(0xFF333333))
                            }
                        }
                    }

                    if (selectedCancelReason == "Lý do khác") {
                        OutlinedTextField(
                            value = customCancelReason,
                            onValueChange = { customCancelReason = it },
                            placeholder = { Text("Nhập lý do cụ thể của bạn...", fontSize = 14.sp) },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            maxLines = 3,
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = FoodRed),
                    shape = RoundedCornerShape(10.dp),
                    onClick = {
                        val finalReason = if (selectedCancelReason == "Lý do khác") customCancelReason else selectedCancelReason
                        if (selectedCancelReason == "Lý do khác" && finalReason.isBlank()) {
                            Toast.makeText(context, "Vui lòng nhập lý do cụ thể!", Toast.LENGTH_SHORT).show()
                        } else {
                            db.collection("orders").document(orderIdToCancel!!)
                                .update(mapOf(
                                    "status" to "đơn hàng đã được hủy",
                                    "cancelReason" to finalReason
                                ))
                                .addOnSuccessListener {
                                    Toast.makeText(context, "Đã hủy đơn thành công!", Toast.LENGTH_SHORT).show()
                                    orderIdToCancel = null
                                    customCancelReason = ""
                                }
                                .addOnFailureListener { e ->
                                    Toast.makeText(context, "Lỗi: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                        }
                    }
                ) { Text("Xác nhận hủy", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { orderIdToCancel = null }) { Text("Quay lại", color = Color.Gray) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Color(0xFFF8F9FA)).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 26.dp)
    ) {
        item {
            Text("Giỏ hàng của bạn", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111111))
        }

        if (firestoreCartList.isEmpty()) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                    Text("Giỏ hàng đang trống!", color = Color.Gray, fontSize = 14.sp)
                }
            }
        } else {
            items(firestoreCartList, key = { it["cartDocId"] as String }) { item ->
                val docId = item["cartDocId"] as String
                val currentQty = (item["quantity"] as? Long) ?: 1L
                val priceString = item["price"] as? String ?: "0"

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(model = item["image"] as? String, contentDescription = null, modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(item["name"] as? String ?: "", modifier = Modifier.padding(bottom = 2.dp), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF222222), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${priceString}đ", color = FoodRed, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.background(Color(0xFFF1F3F5), RoundedCornerShape(20.dp)).padding(3.dp)) {
                            IconButton(onClick = {
                                if (currentQty > 1) db.collection("carts").document(docId).update("quantity", currentQty - 1)
                                else db.collection("carts").document(docId).delete()
                            }, modifier = Modifier.size(26.dp).background(Color.White, CircleShape)) {
                                Icon(Icons.Default.Remove, null, modifier = Modifier.size(14.dp), tint = Color.DarkGray)
                            }
                            Text(currentQty.toString(), modifier = Modifier.padding(horizontal = 12.dp), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF222222))
                            IconButton(onClick = { db.collection("carts").document(docId).update("quantity", currentQty + 1) }, modifier = Modifier.size(26.dp).background(FoodRed, CircleShape)) {
                                Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(onClick = { db.collection("carts").document(docId).delete() }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.Delete, null, tint = Color.LightGray, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            item {
                val total = firestoreCartList.sumOf { ((it["price"] as? String)?.toDoubleOrNull() ?: 0.0) * ((it["quantity"] as? Long)?.toInt() ?: 1) }
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Tổng toán: ", color = Color.Gray, fontSize = 15.sp)
                            Text("${total.toInt()}đ", color = FoodRed, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                        }
                        Button(onClick = { showDialog = true }, modifier = Modifier.height(40.dp), colors = ButtonDefaults.buttonColors(containerColor = FoodRed), shape = RoundedCornerShape(10.dp)) {
                            Text("ĐẶT MÓN", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Đơn hàng đang xử lý", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF222222))
        }

        val currentOrders = paidOrders.filter {
            it["status"] as? String != "thành công" && it["status"] as? String != "từ chối" && it["status"] as? String != "đơn hàng đã được hủy"
        }

        if (currentOrders.isEmpty()) {
            item {
                Text("Không có đơn hàng nào.", color = Color.Gray, fontSize = 13.sp, modifier = Modifier.padding(start = 2.dp))
            }
        } else {
            items(currentOrders) { order ->
                val status = order["status"] as? String ?: ""
                val orderId = order["id"] as? String ?: ""
                val orderDate = order["orderDate"] as? Timestamp
                val itemImages = order["itemImages"] as? List<*> ?: emptyList<Any>()

                val statusColor = when (status) {
                    "đang giao" -> Color(0xFF1E88E5)
                    else -> FoodRed
                }

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(status.uppercase(), color = statusColor, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                            val displayTotal = (order["total"] as? Number)?.toDouble() ?: 0.0
                            Text("${displayTotal.toInt()}đ", fontWeight = FontWeight.ExtraBold, color = FoodRed, fontSize = 18.sp)
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color(0xFFF1F3F5))

                        Text("Ngày đặt: ${orderDate?.toDate()?.let { sdf.format(it) } ?: "N/A"}", fontSize = 12.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Địa chỉ: ${order["address"]}", fontSize = 14.sp, color = Color(0xFF495057), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Số ĐT: ${order["phone"]}", fontSize = 14.sp, color = Color(0xFF495057))

                        if (itemImages.isNotEmpty()) {
                            LazyRow(modifier = Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(itemImages) { imageUrl ->
                                    AsyncImage(
                                        model = imageUrl?.toString(),
                                        contentDescription = null,
                                        modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFF8F9FA)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }

                        val itemsList = order["items"] as? List<*>
                        Text("Sản phẩm: ${itemsList?.joinToString(", ") ?: "N/A"}", fontSize = 14.sp, color = Color(0xFF212529), fontWeight = FontWeight.SemiBold)

                        if (status == "đang đợi duyệt") {
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { editingOrder = order },
                                    modifier = Modifier.weight(1f).height(38.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF495057)),
                                    border = BorderStroke(1.dp, Color(0xFFCED4DA)),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Sửa đơn", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = { orderIdToCancel = orderId },
                                    modifier = Modifier.weight(1f).height(38.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD32F2F)),
                                    border = BorderStroke(1.dp, Color(0xFFFFF0F0)),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Icon(Icons.Outlined.Cancel, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Hủy đơn", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (status == "đang giao") {
                            Button(
                                onClick = { if (orderId.isNotEmpty()) db.collection("orders").document(orderId).update("status", "thành công", "receivedDate", Timestamp.now()) },
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(40.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Đã nhận được hàng", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = Color.White),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { isHistoryVisible = !isHistoryVisible }.padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lịch sử mua hàng", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF444444))
                    Icon(imageVector = if (isHistoryVisible) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(20.dp))
                }
            }
        }

        item {
            AnimatedVisibility(visible = isHistoryVisible) {
                val historyOrders = paidOrders.filter {
                    it["status"] as? String == "thành công" || it["status"] as? String == "từ chối" || it["status"] as? String == "đơn hàng đã được hủy"
                }
                if (historyOrders.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        historyOrders.forEach { order ->
                            val status = order["status"] as? String ?: ""
                            val isSuccess = status == "thành công"
                            val reason = order["cancelReason"] as? String ?: ""

                            ElevatedCard(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.elevatedCardColors(containerColor = Color.White)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val histItemsList = order["items"] as? List<*>
                                        Text(histItemsList?.joinToString(", ") ?: "N/A", fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = if (isSuccess) "Hoàn thành" else "Đã hủy đơn",
                                            color = if (isSuccess) Color(0xFF4CAF50) else Color.Gray,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (reason.isNotBlank()) {
                                            Text("Lý do: $reason", fontSize = 11.sp, color = Color.Red, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    val displayHistTotal = (order["total"] as? Number)?.toDouble() ?: 0.0
                                    Text("${displayHistTotal.toInt()}đ", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF495057))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}