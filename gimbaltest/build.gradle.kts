plugins { id("com.android.application"); kotlin("android") }

android {
    namespace = "com.milo.robot"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.balmukund.milo"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.1.0-gimbal-test"
    }
    buildTypes { getByName("debug") { isMinifyEnabled = false } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(project(":core"))
    implementation("androidx.activity:activity-ktx:1.9.3")
}
