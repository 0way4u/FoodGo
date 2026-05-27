package com.example.foodorderdeliveryapp

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foodorderdeliveryapp.ui.theme.FoodRed
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun AccountScreen(user: UserProfile?, onLogout: () -> Unit) {
    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val context = LocalContext.current

    // Quản lý trạng thái chỉnh sửa
    var isEditing by remember { mutableStateOf(false) }

    // Khởi tạo các state cho TextField dựa trên dữ liệu người dùng hiện tại
    var editedName by remember(user) { mutableStateOf(user?.name ?: "") }
    var editedPhone by remember(user) { mutableStateOf(user?.phone ?: "") }
    var editedAddress by remember(user) { mutableStateOf(user?.address ?: "") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Hồ sơ cá nhân",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Icon đại diện
        Icon(
            imageVector = Icons.Default.AccountCircle,
            contentDescription = null,
            modifier = Modifier.size(100.dp),
            tint = FoodRed
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Trường nhập Họ tên
        OutlinedTextField(
            value = editedName,
            onValueChange = { editedName = it },
            label = { Text("Họ tên") },
            enabled = isEditing,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Trường hiển thị Email (Không cho phép sửa vì là ID tài khoản)
        OutlinedTextField(
            value = user?.email ?: "",
            onValueChange = {},
            label = { Text("Email") },
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                disabledBorderColor = Color.LightGray,
                disabledTextColor = Color.Gray
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Trường nhập Số điện thoại
        OutlinedTextField(
            value = editedPhone,
            onValueChange = { editedPhone = it },
            label = { Text("Số điện thoại") },
            enabled = isEditing,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Trường nhập Địa chỉ
        OutlinedTextField(
            value = editedAddress,
            onValueChange = { editedAddress = it },
            label = { Text("Địa chỉ giao hàng") },
            enabled = isEditing,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Nút Chỉnh sửa / Lưu
        Button(
            onClick = {
                if (isEditing) {
                    // Logic lưu dữ liệu lên Firestore
                    val updateData = mapOf(
                        "name" to editedName,
                        "phone" to editedPhone,
                        "address" to editedAddress
                    )

                    user?.email?.let { email ->
                        db.collection("users").document(email)
                            .update(updateData)
                            .addOnSuccessListener {
                                isEditing = false
                                Toast.makeText(context, "Cập nhật thành công!", Toast.LENGTH_SHORT).show()
                            }
                            .addOnFailureListener {
                                Toast.makeText(context, "Lỗi cập nhật dữ liệu", Toast.LENGTH_SHORT).show()
                            }
                    }
                } else {
                    isEditing = true
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(55.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isEditing) FoodRed else Color.Gray
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = if (isEditing) "LƯU THÔNG TIN" else "CHỈNH SỬA HỒ SƠ",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Nút Đăng xuất
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    auth.signOut()
                    onLogout()
                }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                contentDescription = null,
                tint = FoodRed,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Đăng xuất tài khoản",
                fontSize = 16.sp,
                color = FoodRed,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}