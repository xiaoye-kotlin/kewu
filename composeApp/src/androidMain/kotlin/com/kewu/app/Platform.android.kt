package com.kewu.app

import io.ktor.util.cio.readChannel

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp

// 注意：appContext 由同包 Haptics.android.kt 声明（internal lateinit），此处直接复用，避免重复声明冲突。

/** 当前 Activity 实例（MainActivity），供录音权限请求等需要 Activity 的运行时调用。 */
internal var appActivity: MainActivity? = null

actual fun platformAppContext(): Any = appContext
actual fun platformActivity(): Any? = appActivity

/** ★ V12：微信电话「免提 / 听筒」切换（MODE_IN_COMMUNICATION 下切扬声器）。 */
actual fun platformSetSpeakerphone(on: Boolean) {
    runCatching {
        val am = appContext.getSystemService(android.content.Context.AUDIO_SERVICE) as? android.media.AudioManager
        am?.let {
            it.mode = android.media.AudioManager.MODE_IN_COMMUNICATION
            it.isSpeakerphoneOn = on
        }
    }
}

/** ★ V10：通话页锁竖屏；退出恢复 UNSPECIFIED（视频播放器仍可临时切横屏）。 */
actual fun platformLockPortrait(on: Boolean) {
    appActivity?.requestedOrientation = if (on) {
        android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    } else {
        android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
}
actual fun platformCacheDir(): String = appContext.cacheDir.absolutePath
actual fun platformReadFile(path: String): ByteArray? = try {
    java.io.File(path).readBytes()
} catch (_: Exception) {
    null
}

actual fun platformHttpClient(): HttpClient = HttpClient(OkHttp) {
    // 明文 HTTP（服务器地址见 ServerConfig，非 https）——Android 9+ 需 usesCleartextTraffic，
    // 已在 AndroidManifest 开启；这里不额外配置引擎信任。
    engine {
        // 适当超时，避免弱网卡死；read 放宽到 120s 兼容大模型推理耗时（AiClient），
        // 业务接口响应快不受影响（超时只是上限）
        config {
            connectTimeout(15_000, java.util.concurrent.TimeUnit.MILLISECONDS)
            readTimeout(120_000, java.util.concurrent.TimeUnit.MILLISECONDS)
            writeTimeout(30_000, java.util.concurrent.TimeUnit.MILLISECONDS)
        }
    }
}

actual fun platformDeviceId(): String {
    // 取 Android ID 作为稳定设备标识（录音上传 deviceId 用）
    return try {
        val cr = appContext.contentResolver
        android.provider.Settings.Secure.getString(cr, android.provider.Settings.Secure.ANDROID_ID)
            ?: "android-unknown"
    } catch (_: Exception) {
        "android-unknown"
    }
}

private const val KV_NAME = "kewu_prefs"

actual fun kvGet(key: String): String? {
    val prefs = appContext.getSharedPreferences(KV_NAME, Context.MODE_PRIVATE)
    return prefs.getString(key, null)
}

actual fun kvSet(key: String, value: String?) {
    val prefs = appContext.getSharedPreferences(KV_NAME, Context.MODE_PRIVATE)
    prefs.edit { if (value == null) remove(key) else putString(key, value) }
}

// ── 权限状态查询 / 申请 / 系统设置（通知设置页用） ──

private fun hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

actual fun isNotificationPermissionGranted(): Boolean = hasPermission(android.Manifest.permission.POST_NOTIFICATIONS)

actual fun requestNotificationPermission(activity: Any, onResult: (Boolean) -> Unit) {
    if (activity is MainActivity) {
        activity.requestNotificationPermission { granted ->
            onResult(granted)
        }
    } else {
        onResult(false)
    }
}

actual fun isAudioPermissionGranted(): Boolean = hasPermission(android.Manifest.permission.RECORD_AUDIO)

actual fun isCameraPermissionGranted(): Boolean = hasPermission(android.Manifest.permission.CAMERA)

actual fun openAppSettings() {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", appContext.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    appContext.startActivity(intent)
}

actual fun shareText(text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    appContext.startActivity(Intent.createChooser(intent, "分享到").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

actual fun openBilibiliSearch(keyword: String) {
    // 优先调起哔哩哔哩 App 的搜索页（bilibili://search）；没装 App（ActivityNotFoundException）回退浏览器网页搜索
    val encoded = java.net.URLEncoder.encode(keyword, "UTF-8")
    try {
        appContext.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("bilibili://search?keyword=$encoded"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: android.content.ActivityNotFoundException) {
        openUrl("https://search.bilibili.com/all?keyword=$encoded")
    }
}

actual fun openBilibiliVideo(bvid: String) {
    // 优先调起哔哩哔哩 App 直接播放该视频；没装 App 回退浏览器视频页
    try {
        appContext.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("bilibili://video/$bvid"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (_: android.content.ActivityNotFoundException) {
        openUrl("https://www.bilibili.com/video/$bvid")
    }
}

actual fun platformExitApp() {
    // 一级界面双击返回键的第二下：finish 当前 Activity（回到桌面 = 退出）。
    // 兜底：appActivity 为 null（理论上不会）时不崩。
    appActivity?.finish()
}

actual fun platformFileSize(path: String): Long = try {
    java.io.File(path).let { if (it.exists()) it.length() else -1L }
} catch (_: Exception) {
    -1L
}

actual fun platformFileChannel(path: String): io.ktor.utils.io.ByteReadChannel =
    java.io.File(path).readChannel()

actual fun platformReadFileRange(path: String, offset: Long, len: Int): ByteArray? = try {
    java.io.RandomAccessFile(path, "r").use { raf ->
        val size = raf.length()
        if (offset >= size) return null
        raf.seek(offset)
        val toRead = minOf(len.toLong(), size - offset).toInt()
        val buf = ByteArray(toRead)
        var read = 0
        while (read < toRead) {
            val n = raf.read(buf, read, toRead - read)
            if (n < 0) break
            read += n
        }
        if (read == toRead) buf else buf.copyOf(read)
    }
} catch (_: Exception) {
    null
}

actual fun platformWriteFile(path: String, bytes: ByteArray): Boolean = try {
    java.io.File(path).let { it.parentFile?.mkdirs(); it.writeBytes(bytes) }
    true
} catch (_: Exception) {
    false
}

actual fun platformDeleteFile(path: String) {
    runCatching { java.io.File(path).delete() }
}

actual fun demoDevice(): String = "android"

actual typealias KewuSynchronized = kotlin.jvm.Synchronized
