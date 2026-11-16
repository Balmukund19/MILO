import java.util.Properties
plugins { id("com.android.application"); kotlin("android") }

val localConfig = Properties().apply {
    val config = rootProject.file("local.properties")
    if (config.exists()) config.inputStream().use { load(it) }
}
android {
    namespace = "com.milo.robot"
    compileSdk = 35
    buildToolsVersion = "34.0.0"
    ndkVersion = "26.3.11579264"
    defaultConfig {
        applicationId = "com.balmukund.milo"
        minSdk = 26
        targetSdk = 35
        versionCode = 38
        versionName = "0.4.13-production"
        buildConfigField("String", "OPENAI_API_KEY", "\"${localConfig.getProperty("openai.apiKey", "")}\"")
        buildConfigField("boolean", "VIDEO_DEMO", "false")
        buildConfigField("boolean", "PRODUCTION", "false")
    }
    flavorDimensions += "hardware"
    productFlavors {
        create("simulator") { dimension = "hardware"; applicationIdSuffix = ".simulator" }
        create("robot") {
            buildConfigField("boolean", "PRODUCTION", "true")
            ndk { abiFilters += "arm64-v8a" }
            dimension = "hardware"
            manifestPlaceholders["DJI_API_KEY"] = localConfig.getProperty("dji.appKey", "")
        }
        create("videoDemo") {
            initWith(getByName("robot"))
            applicationIdSuffix = ".videodemo"
            versionCode = 4
            versionName = "1.1.0-video-demo"
            buildConfigField("boolean", "VIDEO_DEMO", "true")
            buildConfigField("boolean", "PRODUCTION", "false")
        }
    }
    packaging {
        jniLibs { useLegacyPackaging = true; keepDebugSymbols += "**/*.so" }
        resources.excludes += "META-INF/rxjava.properties"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    sourceSets.getByName("main") {
        java.exclude("**/LocalLlm.kt", "**/LocalSpeechEngine.kt", "**/ModelStore.kt", "**/AudioInput.kt", "**/PcmPlayer.kt")
    }
    // Asset source-set excludes are not applied by Android's asset merger.
    // This cloud demo must not package the unused multi-gigabyte offline models.
    androidResources {
        ignoreAssetsPattern = "models:vad:model-manifest.json:persona.txt:robot-response.schema.json"
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            val liveVideo = providers.environmentVariable("MILO_VIDEO_LIVE_TESTS").orElse("0").get()
            it.inputs.property("liveVideoChecks", liveVideo)
            it.environment("MILO_VIDEO_LIVE_TESTS", liveVideo)
            val testHome = rootProject.file(".tools/test-home").apply { mkdirs() }
            it.systemProperty("user.home", testHome.absolutePath)
            it.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
        }
    }
    buildFeatures { buildConfig = true }
    buildTypes {
        getByName("release") { isMinifyEnabled = false }
    }
}
dependencies {
    implementation(project(":core"))
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.camera:camera-camera2:1.4.2")
    implementation("androidx.camera:camera-lifecycle:1.4.2")
    implementation("androidx.camera:camera-view:1.4.2")
    implementation("com.google.mlkit:face-detection:16.1.7")
    implementation("com.google.mediapipe:tasks-vision:0.10.35")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
}
android.sourceSets.getByName("robot").java.exclude("**/OsmoActivity.kt")
android.sourceSets.getByName("videoDemo").java.apply {
    srcDir("src/robot/java")
    exclude("**/OsmoActivity.kt")
}
