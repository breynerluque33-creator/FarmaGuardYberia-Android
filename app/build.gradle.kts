import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val propiedadesFirmaYberia = Properties().apply {
    val archivo = rootProject.file("firma/firma.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

android {
    namespace = "pe.farmaguard.yberia"
    compileSdk = 37

    defaultConfig {
        applicationId = "pe.farmaguard.yberia"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        create("yberia") {
            if (propiedadesFirmaYberia.isNotEmpty()) {
                storeFile = rootProject.file(propiedadesFirmaYberia.getProperty("archivo"))
                storePassword = propiedadesFirmaYberia.getProperty("clave")
                keyAlias = propiedadesFirmaYberia.getProperty("alias")
                keyPassword = propiedadesFirmaYberia.getProperty("clave")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (propiedadesFirmaYberia.isNotEmpty()) {
                signingConfig = signingConfigs.getByName("yberia")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.08.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.xerial:sqlite-jdbc:3.46.1.3")
}
