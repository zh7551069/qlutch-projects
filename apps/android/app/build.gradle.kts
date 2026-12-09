plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val e1Api = providers.gradleProperty("qlutch.e1.api").orNull == "true"
val apiBaseUrl = if (e1Api) "https://qlutch.strict-rabbit.com" else "http://47.93.180.37"

androidComponents {
    // AGP 9 registers Compose Preview tasks for every variant. Release unit tests
    // are off unless this is set, and the Kotlin script sees enableUnitTest as a
    // read-only Boolean, so the Java setter is called directly.
    beforeVariants { builder ->
        builder.javaClass
            .getMethod("setEnableUnitTest", Boolean::class.javaPrimitiveType)
            .invoke(builder, true)
    }
}

android {
    namespace = "dev.qlutch.app"
    compileSdk = libs.versions.compileSdk.get().toInt()
    compileSdkMinor = libs.versions.compileSdkMinor.get().toInt()

    defaultConfig {
        applicationId = "dev.qlutch.app"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        // Visible name is SemVer X.Y.Z with no suffix. versionCode is
        // max(major * 10000 + minor * 100 + patch, highest code already shipped + 1).
        // 0.1.0 is 100. Preview packages on device already used codes through 11.
        versionCode = 129
        versionName = "0.1.29"
        buildConfigField("boolean", "QLUTCH_E1_API", e1Api.toString())
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        noCompress += "mp4"
        noCompress += "gif"
        noCompress += "webm"
        noCompress += "webp"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.camera.camera2)
    implementation(libs.camera.core)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    testImplementation(libs.junit)
}
