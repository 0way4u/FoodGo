package com.example.foodorderdeliveryapp

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import com.example.foodorderdeliveryapp.ui.theme.FoodRed

@Composable
fun LoginScreen(
    // ĐÃ SỬA: Thêm (String) để trả email về cho MainActivity
    onLoginSuccess: (String) -> Unit,
    onNavigateToRegister: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("FoodGo", fontSize = 48.sp, fontWeight = FontWeight.Black, color = FoodRed)
        Text("Chào mừng bạn quay lại!", fontSize = 16.sp, color = Color.Gray)

        Spacer(modifier = Modifier.height(40.dp))

        // Email Field
        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                if (errorMessage != null) errorMessage = null
            },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            isError = errorMessage != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Password Field
        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                if (errorMessage != null) errorMessage = null
            },
            label = { Text("Mật khẩu") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            isError = errorMessage != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                color = Color.Red,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                errorMessage = null
                val finalEmail = email.trim()
                val finalPassword = password.trim()

                if (finalEmail.isEmpty() || finalPassword.isEmpty()) {
                    errorMessage = "Vui lòng nhập đầy đủ thông tin"
                    return@Button
                }

                isLoading = true
                val db = FirebaseFirestore.getInstance()

                db.collection("users")
                    .whereEqualTo("email", finalEmail)
                    .whereEqualTo("password", finalPassword)
                    .get()
                    .addOnCompleteListener { task ->
                        isLoading = false

                        if (task.isSuccessful) {
                            val result = task.result
                            if (result != null && !result.isEmpty) {
                                // ĐÃ SỬA: Truyền finalEmail vào callback để MainActivity nhận được
                                onLoginSuccess(finalEmail)
                            } else {
                                errorMessage = "Sai tài khoản hoặc mật khẩu"
                            }
                        } else {
                            // SỬA LỖI "Parameter is never used": Thay 'e' bằng '_'
                            errorMessage = "Lỗi kết nối: ${task.exception?.message}"
                        }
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
                Text("ĐĂNG NHẬP", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row {
            Text("Chưa có tài khoản? ", color = Color.Gray)
            Text(
                "Đăng ký ngay",
                color = FoodRed,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onNavigateToRegister() }
            )
        }
    }
}