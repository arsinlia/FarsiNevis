plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
val stableStorePath = System.getenv("ANDROID_KEYSTORE_PATH")
val stableStorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
val stableKeyAlias = System.getenv("ANDROID_KEY_ALIAS")
val stableKeyPassword = System.getenv("ANDROID_KEY_PASSWORD")
android {
 namespace = "com.farsinevis.app"
 compileSdk = 35
 compileOptions {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
 }
 kotlinOptions { jvmTarget = "17" }
 signingConfigs {
  create("stableRelease") {
   if (!stableStorePath.isNullOrBlank()) {
    storeFile = file(stableStorePath)
    storePassword = stableStorePassword
    keyAlias = stableKeyAlias
    keyPassword = stableKeyPassword
    storeType = "PKCS12"
   }
  }
 }
 defaultConfig {
  applicationId = "com.farsinevis.app"
  minSdk = 26
  targetSdk = 35
  versionCode = 2
  versionName = "0.2.0"
  ndk { abiFilters += listOf("arm64-v8a") }
  externalNativeBuild { cmake { cppFlags += "-std=c++17" } }
 }
 buildTypes {
  getByName("debug") {
   if (!stableStorePath.isNullOrBlank()) signingConfig = signingConfigs.getByName("stableRelease")
  }
 }
 externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }
}
