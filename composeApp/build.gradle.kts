import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// Release 签名（2026-10-19 配置）：口令读根目录 local.properties（已被 .gitignore，永不入库）；
// keystore 文件放 composeApp/xiaoye.jks（同不入库，见 .gitignore）。缺配置时 assembleRelease 直接报错，
// 避免静默产出未签名却名为 release 的包。复现步骤见《项目交接文档.md》十八节。
val keystoreProperties = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) FileInputStream(f).use { load(it) }
}
val hasReleaseSigning = keystoreProperties.getProperty("RELEASE_STORE_FILE") != null

kotlin {
    androidTarget {
        compilations.all {
            compileTaskProvider.configure {
                compilerOptions {
                    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
                }
            }
        }
    }

    jvm("desktop")

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "KewuApp"
            isStatic = true
        }
    }

    sourceSets {
        val desktopMain by getting

        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.coui.blur)
            implementation(libs.coui.ui)
            implementation(libs.coui.preference)
            implementation(libs.coui.icons)
            // coui 弹窗内部用 navigationevent 的 NavigationBackHandler，根组合必须提供
            // LocalNavigationEventDispatcherOwner（见 KewuTheme），否则弹窗展示即崩
            implementation(libs.androidx.navigationevent.compose)
            // 录音测试页调后端上传接口用：客户端核心放 common，引擎按平台放各自 sourceSet
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)
        }

        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.ktor.client.okhttp)
            // 扫码签到：CameraX 相机预览 + ML Kit 条码识别（仅 Android；Desktop/iOS 的 QrScannerView 是占位 actual）
            implementation(libs.androidx.camera.core)
            implementation(libs.androidx.camera.camera2)
            implementation(libs.androidx.camera.lifecycle)
            implementation(libs.androidx.camera.view)
            implementation(libs.mlkit.barcode.scanning)
            // B 站视频应用内播放（2026-11-02）：后端返回 DASH 分离流直链（video/audio .m4s），
            // ExoPlayer MergingMediaSource 合并播放；iOS/Desktop 是占位 actual（跳浏览器）。
            // GitHub 开源 Kotlin 播放器（NextPlayer/JustPlayer 等）底层同样是 media3，直接用它最稳。
            implementation(libs.media3.exoplayer)
            implementation(libs.media3.ui)
        }

        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.ktor.client.okhttp)
            // ★ G2（2026-11-05）：桌面端视频播放 = JavaFX Media（MediaPlayer/MediaView 经 SwingPanel 嵌入 Compose）。
            // 走 B 站 html5 progressive mp4（音视频合一，JavaFX 可播；DASH 分离流它合不了）。
            // classifier 按当前 OS 选原生库（win / mac / linux），避免换平台构建时 JFX 原生库缺失。
            val javafxPlatform = when {
                System.getProperty("os.name").startsWith("Windows", ignoreCase = true) -> "win"
                System.getProperty("os.name").startsWith("Mac", ignoreCase = true) -> "mac"
                else -> "linux"
            }
            listOf("base", "graphics", "media", "swing").forEach {
                implementation("org.openjfx:javafx-$it:21.0.4:$javafxPlatform")
            }
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }
}

android {
    namespace = "com.kewu.app"
    compileSdk = 37
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.kewu.app"
        minSdk = 33
        targetSdk = 34
        versionCode = 10
        versionName = "1.0.8"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("RELEASE_STORE_FILE"))
                storePassword = keystoreProperties.getProperty("RELEASE_STORE_PASSWORD")
                keyAlias = keystoreProperties.getProperty("RELEASE_KEY_ALIAS")
                keyPassword = keystoreProperties.getProperty("RELEASE_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// 缺签名配置时 assembleRelease/packageRelease 直接失败并提示补齐，避免静默产出未签名包。
// 2026-10-27：CI（GitHub Actions 出 iOS IPA）不做这项检查——Xcode Release 构建会连带触发名字以 packageRelease 开头的任务，
// CI 上没有 Android 签名文件，旧版会在编完 18 分钟后报「缺少 Release 签名配置」失败
tasks.matching {
    System.getenv("CI") == null && (it.name.startsWith("assembleRelease") || it.name.startsWith("packageRelease"))
}.configureEach {
    doFirst {
        if (!hasReleaseSigning) throw GradleException(
            "缺少 Release 签名配置：请在根目录 local.properties 补 RELEASE_STORE_FILE / " +
                "RELEASE_STORE_PASSWORD / RELEASE_KEY_ALIAS / RELEASE_KEY_PASSWORD 四行" +
                "（keystore 放 composeApp/xiaoye.jks，口令与复现步骤见《项目交接文档.md》十八节）"
        )
    }
}

compose.desktop {
    application {
        mainClass = "com.kewu.app.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "kewu"
            packageVersion = "1.0.0"
        }
    }
}
