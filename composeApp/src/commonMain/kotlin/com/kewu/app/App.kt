package com.kewu.app

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import com.kewu.app.ui.toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kewu.app.ui.KewuTheme
import com.kewu.app.ui.LoginScreen
import com.kewu.app.ui.MainScreen
import com.kewu.app.ui.TeacherMainScreen

// 课悟品牌色，后续界面可复用
val KewuBlue = Color(0xFF1450C8)
val KewuDeepBlue = Color(0xFF0B1E4B)
val KewuSky = Color(0xFF2F7BF0)
// 课堂主页「绿色勾勾」主题色（参考 KernelSU 主页：已验证/已完成态用绿）
// 用户要求更「亮眼」：旧 0xFF2BD17A 偏暗沉，换更鲜亮通透的荧光绿
val KewuGreen = Color(0xFF19E68C)

// ───────────────────────── 角色（单应用多角色架构，2026-10-19 教师端） ─────────────────────────
//
// 后端暂无角色字段：登录页由用户自选「我是学生 / 我是老师」，选择持久化到 kv（kewu_role），
// 登录成功后这里按角色分流到两套 UI：学生端 MainScreen（4 tab）/ 教师端 TeacherMainScreen（3 tab）。
// 底层网络、数据模型、玻璃组件完全共用；退出登录后回到登录页可重新选角色。

const val ROLE_STUDENT = "student"
const val ROLE_TEACHER = "teacher"

fun currentRole(): String = kvGet("kewu_role") ?: ROLE_STUDENT

@Composable
fun App() {
    // 2026-11-16：服务器地址云端可配。先用本地缓存立即生效，再后台拉 Gitee 的 server_url。
    // 拉到后所有 KewuApi / AiClient 请求自动指向新地址（BASE_URL 是 getter），无需重装 App。
    LaunchedEffect(Unit) {
        ServerConfig.loadCached()
        ServerConfig.refresh()
    }
    // 根主题 = COUITheme + 对齐的 M3 色板 + 根 coui Scaffold（覆盖层弹窗 / 底部弹层 / Snackbar 宿主），
    // 见 ui/KewuCoui.kt。绿色只作为品牌强调色用在「勾勾」徽章上。
    KewuTheme {
        // 启动首屏 = 登录/注册（液态玻璃 + coui）。mock 登录态：登录成功后进入主界面，
        // 在「我的」页点「退出登录」会回到这里（App 级持有 loggedIn，保证跨 tab 不丢）。
        // ★ 自动登录：首次登录后 kv 写入 kewu_logged="1"，此处据此跳过登录页；
        //   只有「我的→退出登录」会清空该标记（见 onLogout），下次启动才回到登录页。
        var loggedIn by remember { mutableStateOf(kvGet("kewu_logged") == "1") }
        // 角色状态提升到这里：登录成功时从 kv 重读（登录页的角色选择已写入），
        // 决定进学生端还是教师端。
        var role by remember { mutableStateOf(currentRole()) }
        val snackbar = com.kewu.app.ui.LocalKewuSnackbar.current

        // ★ 演示导演引擎（2026-12-10）：常驻轮询服务器指令，收到 login/logout 指令时切换根状态。
        LaunchedEffect(Unit) { DemoBus.start() }
        LaunchedEffect(Unit) {
            DemoBus.loginReq.collect { req ->
                loggedIn = req.login
                if (req.login) role = req.role
                DemoBus.runId // touch
            }
        }
        fun clearSession(keepAccount: Boolean) {
            // 退出登录：清自动登录标记 + 密码（主动退出时连账号一起清）+ token + 各账号相关的内存缓存。
            // 角色 kewu_role 保留：登录页角色选择会以上次角色为默认值，方便同账号快速重登。
            DemoOverride.clear()
            kvSet("kewu_logged", "")
            if (!keepAccount) kvSet("kewu_account", "")
            kvSet("kewu_pwd", "")
            RecordingManager.cancelIfRecording()
            AudioPlayback.stop()
            KewuApi.logout()
            CourseRepo.clear()        // 课程缓存属于上一个账号
            AssignmentRepo.clear()
            com.kewu.app.ui.PublishDraft.clear()
            ChatHistory.clearCache()  // 聊天记录按账号存，换账号要重新读
            loggedIn = false
        }
        val doLogout = { clearSession(keepAccount = false) }
        // 任一接口返回 401（token 过期 / 被后端吊销）→ 提示并回登录页，保留账号便于重登（2026-10-26）
        val expired by KewuApi.sessionExpired.collectAsState()
        LaunchedEffect(expired) {
            if (expired > 0 && loggedIn) {
                clearSession(keepAccount = true)
                snackbar.toast(if (KewuApi.kickedByOtherDevice) "账号已在其他设备登录" else "登录已过期，请重新登录")
            }
        }
        // 通知中心（2026-11-03）：登录后进程级轮询课堂纪要 / 作业批改 / B 站总结，退出登录即停
        LaunchedEffect(loggedIn, role) {
            if (loggedIn) NoticeCenter.start(teacher = role == ROLE_TEACHER) else NoticeCenter.stop()
        }
        // 2026-11-04（任务 #15）：登录后恢复续传上次未传完的录音段（退出软件 / 断网不丢段）
        LaunchedEffect(loggedIn) {
            if (loggedIn) RecordingManager.resumePendingUploads()
        }
        // 系统通知权限（Android 13+）：登录后只主动问一次，之后可在「我的 → 通知设置」里开
        LaunchedEffect(loggedIn) {
            if (loggedIn && !isNotificationPermissionGranted() && kvGet("kewu_notif_asked") != "1") {
                kvSet("kewu_notif_asked", "1")
                platformActivity()?.let { act -> requestNotificationPermission(act) { } }
            }
        }
        // 单设备登录：登录态下每分钟探活一次，被同类设备挤下线时尽快回登录页（2026-11-02）
        LaunchedEffect(loggedIn) {
            while (loggedIn) {
                KewuApi.checkSession()
                kotlinx.coroutines.delay(60_000)
            }
        }
        if (loggedIn) {
            // B 站视频播放层全 App 只挂这一个（2026-11-02：页面各挂一个时同一视频被建两个播放器 → 回音）
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize()) {
                if (role == ROLE_TEACHER) {
                    TeacherMainScreen(onLogout = doLogout)
                } else {
                    MainScreen(onLogout = doLogout)
                }
                // 合集 / 分P 分集列表面板（2026-11-04）：与播放层同款「根部唯一宿主」，页面只管设置 BiliEpisodesHub
                com.kewu.app.ui.BiliEpisodesHost()
                // ★ W4（2026-11-04 晚 3）：播放层必须**最后**渲染，盖在分集面板之上。
                //   旧顺序把 BilibiliPlayerHost 放在 BiliEpisodesHost 前面 → 用户点合集里某一集时，
                //   VideoPlayerHub.current 已设置、ExoPlayer 在下面 prepare/play 正常出声，
                //   但 BilibiliPlayOverlay 被后渲染的全屏选集面板整个盖住 —— 表现就是
                //   「声音是有的，视频没出现，也没进入新界面，还是停留在选集界面」。
                //   退出播放后 current 置空，自动回到下面的选集面板继续选集。
                com.kewu.app.ui.BilibiliPlayerHost()
                // 演示导演：屏幕中央提示（toast 指令），随指令显示一段讲解文字。
                DemoBanner()
            }
        } else {
            LoginScreen(onLogin = {
                role = currentRole()
                loggedIn = true
            })
            DemoBanner()
        }
    }
}

/** 演示导演中央提示：收到 toast/banner 指令时显示一段文字约 2.5 秒后淡出。 */
@androidx.compose.runtime.Composable
private fun DemoBanner() {
    var text by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        DemoBus.banner.collect { msg ->
            text = msg
            kotlinx.coroutines.delay(2_500)
            text = ""
        }
    }
    if (text.isNotBlank()) {
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            androidx.compose.material3.Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                color = androidx.compose.ui.graphics.Color(0xDD0B1E4B),
                shadowElevation = 12.dp,
            ) {
                androidx.compose.material3.Text(
                    text,
                    color = androidx.compose.ui.graphics.Color.White,
                    fontSize = 20.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 18.dp),
                )
            }
        }
    }
}
