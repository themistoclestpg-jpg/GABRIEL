import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Chave de assinatura fica fora do repositório (veja o README).
val ks = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.fundovivo.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.fundovivo.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 5
        versionName = "1.3"
        // celulares usam só ARM; -Pemu inclui o emulador de teste
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") + if (project.hasProperty("emu")) listOf("x86", "x86_64") else emptyList() }
    }
    packaging { jniLibs.useLegacyPackaging = true }
    signingConfigs {
        if (ks.containsKey("storeFile")) create("release") {
            storeFile = rootProject.file(ks.getProperty("storeFile"))
            storePassword = ks.getProperty("storePassword")
            keyAlias = ks.getProperty("keyAlias")
            keyPassword = ks.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }
    androidResources { noCompress += listOf("webp") }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.20.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
