import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val releaseVersionName: String = providers
    .gradleProperty("ruviiaVersionName")
    .orNull
    ?.trim()
    ?.takeIf { it.isNotEmpty() }
    ?: "0.1.1"

val releaseVersionCode: Int = providers
    .gradleProperty("ruviiaVersionCode")
    .orNull
    ?.trim()
    ?.takeIf { it.isNotEmpty() }
    ?.let { raw ->
        val parsed = raw.toIntOrNull()
            ?: error("ruviiaVersionCode harus bilangan bulat positif.")
        require(parsed > 0) { "ruviiaVersionCode harus lebih besar dari 0." }
        parsed
    }
    ?: 1

val allowUnsignedRelease: Boolean = providers
    .gradleProperty("ruviiaAllowUnsignedRelease")
    .orNull
    ?.trim()
    ?.equals("true", ignoreCase = true) == true

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropertiesFile.isFile) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

fun readSigningSetting(envName: String, propName: String): String? =
    System.getenv(envName)?.trim()?.takeIf { it.isNotEmpty() }
        ?: keystoreProps.getProperty(propName)?.trim()?.takeIf { it.isNotEmpty() }

val releaseStorePath = readSigningSetting("ANDROID_KEYSTORE_PATH", "storeFile")
val releaseStorePassword = readSigningSetting("ANDROID_KEYSTORE_PASSWORD", "storePassword")
val releaseKeyAlias = readSigningSetting("ANDROID_KEY_ALIAS", "keyAlias")
val releaseKeyPassword = readSigningSetting("ANDROID_KEY_PASSWORD", "keyPassword")

val hasCompleteSigning: Boolean = listOf(
    releaseStorePath,
    releaseStorePassword,
    releaseKeyAlias,
    releaseKeyPassword,
).all { !it.isNullOrEmpty() }

val resolvedStoreFile: File? = releaseStorePath?.let { rawPath ->
    val candidate = File(rawPath)
    if (candidate.isAbsolute) candidate else rootProject.file(rawPath)
}

android {
    namespace = "com.eryzee.ruviia"
    compileSdk = 37
    compileSdkMinor = 1
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.eryzee.ruviia"
        minSdk = 26
        targetSdk = 37
        versionCode = releaseVersionCode
        versionName = releaseVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    if (hasCompleteSigning && resolvedStoreFile != null) {
        signingConfigs {
            create("release") {
                storeFile = resolvedStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            // A7: debug terpasang berdampingan dengan APK rilis, jadi memasang debug tidak
            // menimpa (atau memaksa uninstall) aplikasi rilis beserta datanya.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        getByName("release") {
            isMinifyEnabled = false
            if (hasCompleteSigning && resolvedStoreFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        compose = true
        // #26: versionName APK yang berjalan ditampilkan di layar Atur.
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

gradle.taskGraph.whenReady {
    val releaseTasks = setOf("assembleRelease", "bundleRelease", "packageRelease")
    val runningReleaseTask = allTasks.any { task ->
        task.project.path == project.path && task.name in releaseTasks
    }
    if (runningReleaseTask) {
        if (!hasCompleteSigning && !allowUnsignedRelease) {
            error(
                "Build release membutuhkan kredensial signing lengkap " +
                    "(ANDROID_KEYSTORE_PATH/ANDROID_KEYSTORE_PASSWORD/ANDROID_KEY_ALIAS/ANDROID_KEY_PASSWORD " +
                    "atau keystore.properties lokal). Untuk cek kompilasi lokal tanpa signing, " +
                    "tambahkan -PruviiaAllowUnsignedRelease=true."
            )
        }
        if (hasCompleteSigning && (resolvedStoreFile == null || !resolvedStoreFile.isFile)) {
            error("File keystore release tidak ditemukan atau bukan file reguler.")
        }
    }
}

dependencies {
    implementation(project(":core"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
