package com.kewu.app

import io.ktor.client.HttpClient
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.Foundation.create
import io.ktor.client.engine.darwin.Darwin
import platform.UIKit.UIDevice
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle

class IOSPlatform {
    val platform: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
}

fun getPlatform(): String = IOSPlatform().platform

actual fun platformHttpClient(): HttpClient = HttpClient(Darwin)

/**
 * ★ V10：iOS 方向锁需要 Info.plist supportedInterfaceOrientations + UIViewController 子类配合，
 * Compose Multiplatform 里直接 `UIDevice.setValue(forKey:"orientation")` 属于私有用法、风险高，
 * 暂为 no-op；通话页 UI 本身按竖屏约束布局。待 iOS target 联调时补。
 */
actual fun platformLockPortrait(on: Boolean) = Unit

/** ★ V12：iOS 音频路由（AVAudioSession）待 iOS target 联调时补，当前仅 UI 状态切换。 */
actual fun platformSetSpeakerphone(on: Boolean) = Unit

// 稳定设备标识：identifierForVendor（同一开发者的 App 共用，卸载全部后才会变），录音雷达 / 多端择优用
actual fun platformDeviceId(): String =
    "ios-" + (UIDevice.currentDevice.identifierForVendor?.UUIDString ?: "unknown")

actual fun haptic(kind: HapticKind) {
    val style = when (kind) {
        HapticKind.Tick, HapticKind.Light -> UIImpactFeedbackStyle.UIImpactFeedbackStyleLight
        HapticKind.Medium -> UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium
    }
    UIImpactFeedbackGenerator(style = style).impactOccurred()
}

private const val KV_NAME = "kewu_prefs"

actual fun kvGet(key: String): String? {
    val defaults = platform.Foundation.NSUserDefaults(suiteName = KV_NAME)
    val v = defaults?.stringForKey(key)
    return if (v.isNullOrEmpty()) null else v
}

actual fun kvSet(key: String, value: String?) {
    val defaults = platform.Foundation.NSUserDefaults(suiteName = KV_NAME)
    if (value == null) defaults?.removeObjectForKey(key) else defaults?.setObject(value, forKey = key)
}

actual fun requestCameraPermission(activity: Any, onResult: (Boolean) -> Unit) = onResult(false)

// iOS 通知权限走 UNUserNotificationCenter 申请（未实机接入，先按已授予占位）；设置页跳系统设置需 UIApplication，留待 iOS 完善
actual fun isNotificationPermissionGranted(): Boolean = true
actual fun requestNotificationPermission(activity: Any, onResult: (Boolean) -> Unit) = onResult(false)
actual fun isAudioPermissionGranted(): Boolean =
    platform.AVFAudio.AVAudioSession.sharedInstance().recordPermission == platform.AVFAudio.AVAudioSessionRecordPermissionGranted
actual fun isCameraPermissionGranted(): Boolean = true
actual fun openAppSettings() = Unit
actual fun shareText(text: String) = Unit
// B 站搜索走网页（B 站 universal link 会在 Safari 自动提示「在 App 中打开」）
actual fun openBilibiliSearch(keyword: String) = openUrl("https://search.bilibili.com/all?keyword=" + percentEncodeUrl(keyword))

/** 不依赖 ktor-http 的 UTF-8 百分号编码（iosMain 只依赖 ktor-client-core）。 */
private fun percentEncodeUrl(value: String): String {
    val hex = "0123456789ABCDEF"
    return buildString {
        for (byte in value.encodeToByteArray()) {
            val v = byte.toInt() and 0xff
            val unreserved = v in 'A'.code..'Z'.code || v in 'a'.code..'z'.code ||
                v in '0'.code..'9'.code || v == '-'.code || v == '_'.code ||
                v == '.'.code || v == '~'.code
            if (unreserved) append(v.toChar())
            else { append('%'); append(hex[v ushr 4]); append(hex[v and 0x0f]) }
        }
    }
}
actual fun openBilibiliVideo(bvid: String) = openUrl("https://www.bilibili.com/video/$bvid")
// iOS 人机指南：App 不应自行退出，双击返回的第二下不做任何事（提示照常消失由调用方收起）
actual fun platformExitApp() = Unit

// ── 文件系统（2026-10-26 首次出 iOS 真机包时接入 NSFileManager / NSData）──

/** iOS 没有 Context / Activity：返回占位对象（录音器 / 权限请求只需要非空）。 */
actual fun platformAppContext(): Any = Unit

// iOS 无 Activity：按 common 契约返回 null（Desktop 同样为 null），避免调用方把 Unit 误判为有效 Activity
actual fun platformActivity(): Any? = null

actual fun platformCacheDir(): String = platform.Foundation.NSTemporaryDirectory().removeSuffix("/")

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
actual fun platformReadFile(path: String): ByteArray? {
    val data = platform.Foundation.NSData.create(contentsOfFile = path) ?: return null
    val len = data.length.toInt()
    if (len == 0) return ByteArray(0)
    val bytes = data.bytes ?: return null
    return bytes.reinterpret<ByteVar>().readBytes(len)
}

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
actual fun platformFileSize(path: String): Long {
    val attrs = platform.Foundation.NSFileManager.defaultManager.attributesOfItemAtPath(path, error = null) ?: return -1L
    return (attrs[platform.Foundation.NSFileSize] as? platform.Foundation.NSNumber)?.longLongValue ?: -1L
}

actual fun platformFileChannel(path: String): io.ktor.utils.io.ByteReadChannel =
    io.ktor.utils.io.ByteReadChannel(platformReadFile(path) ?: ByteArray(0))

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
actual fun platformReadFileRange(path: String, offset: Long, len: Int): ByteArray? {
    // 只用本文件已验证可编译的 NSData.create(contentsOfFile=)：不同 Xcode SDK 下
    // NSFileHandle 的工厂方法名变化频繁，避免再踩 API 命名坑。
    val data = platform.Foundation.NSData.create(contentsOfFile = path) ?: return null
    val total = data.length.toLong()
    val start = offset.coerceAtLeast(0).coerceAtMost(total)
    val end = (start + len.toLong()).coerceAtMost(total)
    if (end <= start) return ByteArray(0)
    val bytes = data.bytes ?: return null
    val all = bytes.reinterpret<ByteVar>().readBytes(total.toInt())
    return all.copyOfRange(start.toInt(), end.toInt())
}

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
actual fun platformWriteFile(path: String, bytes: ByteArray): Boolean {
    return try {
        val data = bytes.usePinned { pinned ->
            platform.Foundation.NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
        }
        // NSData.writeToFile / writeToURL 在 Xcode 26 SDK 的 Kotlin 绑定里均不可用，
        // 用 NSFileManager.createFileAtPath 写盘（标准 API，跨 SDK 稳定）。
        platform.Foundation.NSFileManager.defaultManager.createFileAtPath(path, data, null)
    } catch (_: Exception) {
        false
    }
}

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
actual fun platformDeleteFile(path: String) {
    platform.Foundation.NSFileManager.defaultManager.removeItemAtPath(path, error = null)
}

actual fun demoDevice(): String = "ios"

actual annotation class KewuSynchronized()
