package com.example.foodorderdeliveryapp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
// Import file màu đỏ của bạn
import com.example.foodorderdeliveryapp.ui.theme.FoodRed

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier.fillMaxSize().background(FoodRed),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "FoodGo",
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

        }
    }
}

@Preview(showBackground = true)
@Composable
fun SplashScreenPreview() {
    SplashScreen()
}