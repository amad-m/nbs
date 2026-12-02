plugins { id("com.android.application") }

android {
    namespace = "com.dafter.carweb"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dafter.carweb"
        minSdk = 21
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    buildTypes { release { isMinifyEnabled = false } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
