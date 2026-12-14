import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val e1Api = providers.gradleProperty("qlutch.e1.api").orNull == "true"
val environmentsFile = rootProject.layout.projectDirectory.file("../../config/environments.json")

androidComponents {
    // AGP 9 registers Compose Preview tasks for every variant. Release unit tests
    // are off unless this is set, and the Kotlin script sees enableUnitTest as a
    // read-only Boolean, so the Java setter is called directly.
    beforeVariants { builder ->
        builder.javaClass
            .getMethod("setEnableUnitTest", Boolean::class.javaPrimitiveType)
            .invoke(builder, true)
    }
    onVariants { variant ->
        val copyEnvironments = tasks.register<CopyQlutchEnvironments>(
            "copyQlutchEnvironments${variant.name.replaceFirstChar { it.uppercase() }}",
        ) {
            source.set(environmentsFile)
            outputDirectory.set(layout.buildDirectory.dir("generated/environments/${variant.name}/assets"))
        }
        variant.sources.assets?.addGeneratedSourceDirectory(copyEnvironments, CopyQlutchEnvironments::outputDirectory)
    }
}

android {
    namespace = "cn.com.qlutch.app"
    compileSdk = libs.versions.compileSdk.get().toInt()
    compileSdkMinor = libs.versions.compileSdkMinor.get().toInt()

    defaultConfig {
        applicationId = "cn.com.qlutch.app"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        // Visible name is SemVer X.Y.Z with no suffix. versionCode is
        // max(major * 10000 + minor * 100 + patch, highest code already shipped + 1).
        // 0.1.0 is 100. Preview packages on device already used codes through 11.
        versionCode = 129
        versionName = "0.1.29"
        buildConfigField("boolean", "QLUTCH_E1_API", e1Api.toString())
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

abstract class CopyQlutchEnvironments : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val source: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun copy() {
        val file = source.asFile.get()
        if (!file.isFile) error("Missing config/environments.json")
        val parsed = try {
            JsonSlurper().parse(file)
        } catch (failure: Exception) {
            error("config/environments.json failed to parse: ${failure.message}")
        }
        if (parsed !is Map<*, *>) error("config/environments.json must be an object")
        if (parsed["defaultEnvironment"] != "test") error("config/environments.json defaultEnvironment must be test")
        val environments = parsed["environments"] as? Map<*, *>
            ?: error("config/environments.json missing environments")
        for (key in listOf("test", "prod")) {
            val entry = environments[key] as? Map<*, *>
                ?: error("config/environments.json missing $key")
            val url = entry["apiBaseUrl"] as? String ?: error("config/environments.json missing $key apiBaseUrl")
            val label = entry["label"] as? String
            if (label.isNullOrEmpty()) error("config/environments.json missing $key label")
            val host = url.removePrefix("https://")
            val ip = host.isNotEmpty() && host.all { it.isDigit() || it == '.' }
            if (!url.startsWith("https://") || host.isEmpty() || host.contains('/') || host.contains(':') || ip) {
                error("config/environments.json $key apiBaseUrl must be an https domain without a path")
            }
        }
        val reserved = (environments["prod"] as Map<*, *>)["reserved"]
        if (reserved !is Map<*, *>) error("config/environments.json prod.reserved must be an object")
        val outDir = outputDirectory.get().asFile
        outDir.mkdirs()
        file.copyTo(outDir.resolve("environments.json"), overwrite = true)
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
    implementation(libs.zxing.core)
    testImplementation(libs.junit)
}
