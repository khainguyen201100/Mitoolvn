plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Số bản build tăng dần trên GitHub → dùng làm số phiên bản để app biết có bản mới
val buildNumber = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "vn.mitool"
    compileSdk = 35

    defaultConfig {
        applicationId = "vn.mitool"
        minSdk = 30          // Gỡ lỗi không dây có từ Android 11
        targetSdk = 34
        versionCode = buildNumber
        versionName = "1.$buildNumber"
    }

    // Khóa ký cố định: mọi bản build đều cùng chữ ký nên cập nhật đè được
    signingConfigs {
        create("mitool") {
            storeFile = file("mitool.jks")
            storePassword = "mitoolvn"
            keyAlias = "mitool"
            keyPassword = "mitoolvn"
        }
    }

    buildTypes {
        debug { signingConfig = signingConfigs.getByName("mitool") }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("mitool")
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
