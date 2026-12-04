plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.sadakatakip"
    compileSdk = 34
    defaultConfig { applicationId = "com.sadakatakip"; minSdk = 26; targetSdk = 34; versionCode = 4; versionName = "0.4" }
    buildTypes {
        // Boyut optimizasyonu: kullanılmayan kod ve kaynaklar APK'dan atılır.
        // Sorun çıkarsa (nadiren) isMinifyEnabled/isShrinkResources değerlerini false yap.
        getByName("debug") {
            isMinifyEnabled = true; isShrinkResources = true
            proguardFiles("proguard-rules.pro")
        }
        getByName("release") {
            isMinifyEnabled = true; isShrinkResources = true
            proguardFiles("proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")   // kişisel kullanım: debug anahtarıyla imzalı
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
