import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) {
        file.reader(Charsets.UTF_8).use { load(it) }
    }
}

fun buildConfigString(value: String): String {
    val escaped = value.replace("\\", "\\\\").replace("\"", "\\\"")
    return "\"$escaped\""
}

val weatherCity = localProps.getProperty("weather.city")
    ?.trim()
    .takeUnless { it.isNullOrEmpty() }
    ?: "İstanbul"
val weatherLat = localProps.getProperty("weather.lat")
    ?.trim()
    ?.takeIf { it.toDoubleOrNull() != null }
    ?: "41.01"
val weatherLon = localProps.getProperty("weather.lon")
    ?.trim()
    ?.takeIf { it.toDoubleOrNull() != null }
    ?: "28.97"

android {
    namespace = "app.vitrin.tv"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.vitrin.tv"
        minSdk = 28
        targetSdk = 35
        versionCode = 4
        versionName = "1.2.0"

        buildConfigField("String", "WEATHER_CITY", buildConfigString(weatherCity))
        buildConfigField("String", "WEATHER_LAT", buildConfigString(weatherLat))
        buildConfigField("String", "WEATHER_LON", buildConfigString(weatherLon))

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.tv.material)
    implementation(libs.androidx.palette.ktx)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.kotlinx.coroutines.android)
}
