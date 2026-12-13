plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "vn.mitool"
    compileSdk = 35

    defaultConfig {
        applicationId = "vn.mitool"
        minSdk = 30          // Gỡ lỗi không dây có từ Android 11
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Ký bằng khóa debug cho dễ cài thử. Khi phát hành thật hãy tạo khóa riêng.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint { abortOnError = false; checkReleaseBuilds = false }
    packaging {
        resources { excludes += setOf("META-INF/versions/9/OSGI-INF/MANIFEST.MF") }
    }
}

dependencies {
    // Thư viện kết nối ADB (ghép nối + chạy lệnh) — mã nguồn mở
    implementation("io.github.muntashirakon:libadb-android:3.0.0")
    // Cần cho bước ghép nối bằng mã (TLS)
    implementation("org.conscrypt:conscrypt-android:2.5.2")
    // Tạo chứng chỉ cho app
    implementation("com.github.MuntashirAkon:sun-security-android:1.1")
}
