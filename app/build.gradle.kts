plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.gms.google-services")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.foodorderdeliveryapp"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.foodorderdeliveryapp"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlin {
        jvmToolchain(11)
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    // Firebase BOM (Dùng bản mới nhất để ổn định các thư viện con)
    implementation(platform("com.google.firebase:firebase-bom:33.0.0"))

    // Các thư viện Firebase - Bỏ đuôi -ktx để BOM tự quản lý bản chuẩn nhất
    implementation("com.google.firebase:firebase-auth") // Fix lỗi Unresolved FirebaseAuth
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-storage")

    // Android & Compose Libraries
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")

    // Icon mở rộng (Xử lý các icon như FavoriteBorder, Remove, v.v.)
    implementation("androidx.compose.material:material-icons-extended")

    // Thư viện Coil (Hiển thị ảnh từ URL)
    implementation("io.coil-kt:coil-compose:2.6.0")
}