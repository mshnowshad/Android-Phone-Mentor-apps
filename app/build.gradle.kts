import java.util.zip.ZipFile

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.phonementor"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.phonementor"
        minSdk = 29
        targetSdk = 37
        versionCode = 3
        versionName = "1.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

// ############   third party module  #################333
    implementation("androidx.compose.material:material-icons-extended")

//    PHASE -2

}

val appVersionName = android.defaultConfig.versionName ?: "1.0.0"
val apkFileName = "PhoneMentor-$appVersionName.apk"
val debugApkFile = layout.buildDirectory.file("outputs/apk/debug/app-debug.apk")
val buildOutputsApkFile = rootProject.layout.projectDirectory.file(".build-outputs/$apkFileName")
val downloadApkFile = rootProject.layout.projectDirectory.file("APK_DOWNLOAD/$apkFileName")
val buildOutputsAppDebugFile = rootProject.layout.projectDirectory.file(".build-outputs/app-debug.apk")
val downloadAppDebugFile = rootProject.layout.projectDirectory.file("APK_DOWNLOAD/app-debug.apk")

abstract class VerifyApkTask : DefaultTask() {
    @get:InputFiles
    abstract val apkFiles: ConfigurableFileCollection

    @TaskAction
    fun verify() {
        apkFiles.files.forEach { apk ->
            require(apk.exists()) { "Missing APK: ${apk.absolutePath}" }
            require(apk.length() > 1_048_576L) {
                "APK is smaller than 1 MB (${apk.length()} bytes): ${apk.absolutePath}"
            }
            ZipFile(apk).use { zip ->
                require(zip.getEntry("AndroidManifest.xml") != null) {
                    "Invalid APK (missing AndroidManifest.xml): ${apk.absolutePath}"
                }
                require(zip.getEntry("resources.arsc") != null) {
                    "Invalid APK (missing resources.arsc): ${apk.absolutePath}"
                }
                require(zip.getEntry("classes.dex") != null) {
                    "Invalid APK (missing classes.dex): ${apk.absolutePath}"
                }
            }
            logger.lifecycle("Verified APK: ${apk.absolutePath} (${apk.length()} bytes)")
        }
    }
}

val copyDebugApkToBuildOutputs by tasks.registering(Copy::class) {
    from(debugApkFile)
    into(rootProject.layout.projectDirectory.dir(".build-outputs"))
    rename(".*", apkFileName)
    mustRunAfter("packageDebug")
}

val copyDebugApkToDownload by tasks.registering(Copy::class) {
    from(debugApkFile)
    into(rootProject.layout.projectDirectory.dir("APK_DOWNLOAD"))
    rename(".*", apkFileName)
    mustRunAfter("packageDebug")
}

val copyAppDebugToBuildOutputs by tasks.registering(Copy::class) {
    from(debugApkFile)
    into(rootProject.layout.projectDirectory.dir(".build-outputs"))
    mustRunAfter("packageDebug")
}

val copyAppDebugToDownload by tasks.registering(Copy::class) {
    from(debugApkFile)
    into(rootProject.layout.projectDirectory.dir("APK_DOWNLOAD"))
    mustRunAfter("packageDebug")
}

val verifyVersionedApks by tasks.registering(VerifyApkTask::class) {
    apkFiles.from(
        buildOutputsApkFile,
        downloadApkFile,
        buildOutputsAppDebugFile,
        downloadAppDebugFile
    )
    dependsOn(
        copyDebugApkToBuildOutputs,
        copyDebugApkToDownload,
        copyAppDebugToBuildOutputs,
        copyAppDebugToDownload
    )
}

tasks.configureEach {
    if (name == "assembleDebug") {
        finalizedBy(
            copyDebugApkToBuildOutputs,
            copyDebugApkToDownload,
            copyAppDebugToBuildOutputs,
            copyAppDebugToDownload,
            verifyVersionedApks
        )
    }
}