package com.example.foodorderdeliveryapp

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import com.example.foodorderdeliveryapp.ui.theme.FoodRed

@Composable
fun RegisterScreen(onRegisterSuccess: () -> Unit, onNavigateToLogin: () -> Unit) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var name by remember { mutableStateOf("") }
    var dob by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "Tạo tài khoản", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        Text(text = "Hãy tham gia cùng FoodGo ngay hôm nay", fontSize = 14.sp, color = Color.Gray)

        Spacer(modifier = Modifier.height(32.dp))

        CustomRegisterTextField(value = name, onValueChange = { name = it }, label = "Họ và tên")
        Spacer(modifier = Modifier.height(16.dp))

        CustomRegisterTextField(value = dob, onValueChange = { dob = it }, label = "Ngày sinh (dd/mm/yyyy)")
        Spacer(modifier = Modifier.height(16.dp))

        CustomRegisterTextField(
            value = email,
            onValueChange = { email = it; errorMessage = null },
            label = "Email",
            isError = errorMessage != null
        )
        Spacer(modifier = Modifier.height(16.dp))

        CustomRegisterTextField(value = phone, onValueChange = { phone = it }, label = "Số điện thoại")
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Mật khẩu") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )

        if (errorMessage != null) {
            Text(text = errorMessage!!, color = Color.Red, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                if (name.isNotEmpty() && email.isNotEmpty() && password.isNotEmpty() && phone.isNotEmpty()) {
                    isLoading = true
                    val db = FirebaseFirestore.getInstance()

                    // Kiểm tra email trùng và sử dụng email làm Document ID để thống nhất
                    db.collection("users").document(email).get()
                        .addOnSuccessListener { document ->
                            if (document.exists()) {
                                isLoading = false
                                errorMessage = "Email đã được sử dụng"
                            } else {
                                // Lưu dữ liệu bao gồm cả địa chỉ mặc định để tránh lỗi ở màn hình Account
                                val dataToSave = hashMapOf(
                                    "name" to name,
                                    "dob" to dob,
                                    "email" to email,
                                    "phone" to phone,
                                    "address" to "Chưa cập nhật",
                                    "password" to password,
                                    "role" to "customer"
                                )

                                db.collection("users").document(email)
                                    .set(dataToSave)
                                    .addOnSuccessListener {
                                        isLoading = false
                                        Toast.makeText(context, "Đăng ký thành công!", Toast.LENGTH_SHORT).show()
                                        onRegisterSuccess()
                                    }
                                    .addOnFailureListener {
                                        isLoading = false
                                        errorMessage = "Lỗi kết nối Firebase"
                                    }
                            }
                        }
                } else {
                    errorMessage = "Vui lòng nhập đầy đủ các trường"
                }
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = FoodRed),
            shape = RoundedCornerShape(12.dp),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            } else {
                Text(text = "ĐĂNG KÝ", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row {
            Text(text = "Đã có tài khoản? ", color = Color.Gray)
            Text(
                text = "Đăng nhập",
                color = FoodRed,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onNavigateToLogin() }
            )
        }
    }
}

@Composable
fun CustomRegisterTextField(value: String, onValueChange: (String) -> Unit, label: String, isError: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        singleLine = true,
        isError = isError
    )
}