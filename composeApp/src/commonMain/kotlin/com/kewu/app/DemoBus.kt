package com.kewu.app

import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.random.Random

/**
 * 课悟 · 通用演示导演引擎（2026-12-10）。
 *
 * 目的：给 App（iOS/Android 共用 commonMain）加一个「指令驱动」通道——
 * 外部（录制端）通过服务器下发一串指令，App 自己切页面、注入伪造数据、模拟人类操作，
 * 录制端只需录屏，不必手戳手机 / 反复切账号。
 *
 * 指令协议（JSON，手写解析，项目未开 serialization 插件）：
 *   { "id": "run-001",
 *     "steps": [
 *       {"op":"login","role":"teacher","user":"1","pwd":"123456"},
 *       {"op":"wait","ms":600},
 *       {"op":"tab","name":"tasks"},
 *       {"op":"seed","name":"class40"},
 *       {"op":"open","target":"work_detail"},
 *       {"op":"action","name":"review_autofill"},
 *       {"op":"type","target":"chat","text":"谁没签到","cps":9},
 *       {"op":"action","name":"chat_send"}
 *     ] }
 *
 * op 一览：
 *   login  登录（role=teacher/student, user, pwd）
 *   logout 退出到登录页
 *   wait   延时 ms（模拟人类停顿）
 *   tab    切底部 tab（name=home/assistant/tasks/mine；按当前 role 自动映射）
 *   my     打开「我的」子页（name 见各端编号）
 *   open   打开下钻子页（target 由各页面订阅，如 work_detail / grading / recording_detail）
 *   seed   注入伪造数据（name=数据集名，见 DemoData）
 *   action 触发页面语义动作（name=动作名，页面订阅执行，如 review_autofill / chat_send）
 *   type   逐字打字（target=chat, text, cps=每秒字数）
 *   back   返回上一级
 *   toast  屏幕中央显示一段提示文字（用于标注讲解）
 *
 * 指令来源：App 启动后轮询服务器 GET {baseUrl}/api/demo/next?device=ios|android，
 * 拿到非空 run 就执行，结束 GET /api/demo/ack?id=xxx 确认，避免重复执行。
 * 设备通过 kv「kewu_demo_device」区分（ios/android）；未设置时默认 android。
 */
object DemoBus {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val json = Json { ignoreUnknownKeys = true }

    /** 当前是否处于演示模式（收到过任意指令）。页面可据此显示"演示中"标记。 */
    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    /** 当前运行的指令 id（用于页面显示 / 调试）。 */
    private val _runId = MutableStateFlow("")
    val runId: StateFlow<String> = _runId.asStateFlow()

    /** 屏幕中央提示（toast 指令）。 */
    private val _banner = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val banner: SharedFlow<String> = _banner.asSharedFlow()

    /** 页面语义动作：页面 collect 后按 name 匹配执行。 */
    data class Act(val name: String, val value: String, val args: Map<String, String>)
    private val _actions = MutableSharedFlow<Act>(extraBufferCapacity = 16)
    val actions: SharedFlow<Act> = _actions.asSharedFlow()

    /** 逐字打字请求：聊天输入框 collect 后逐字填入。 */
    data class TypeReq(val target: String, val text: String, val cps: Int)
    private val _typing = MutableSharedFlow<TypeReq>(extraBufferCapacity = 8)
    val typing: SharedFlow<TypeReq> = _typing.asSharedFlow()

    /** 登录指令：App.kt collect 后切换 loggedIn/role。 */
    data class LoginReq(val login: Boolean, val role: String)
    private val _loginReq = MutableSharedFlow<LoginReq>(extraBufferCapacity = 4)
    val loginReq: SharedFlow<LoginReq> = _loginReq.asSharedFlow()

    /** 打开下钻子页：各主界面 collect 后按下发 id 导航。 */
    private val _openReq = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val openReq: SharedFlow<String> = _openReq.asSharedFlow()

    /** 返回上一级。 */
    private val _backReq = MutableSharedFlow<Unit>(extraBufferCapacity = 8)
    val backReq: SharedFlow<Unit> = _backReq.asSharedFlow()

    private var polling = false
    private var lastRunId = ""

    /** 当前设备标识：ios / android（编译期按源集区分，见各 platform 文件的 expect）。 */
    val device: String get() = demoDevice()

    /** App 启动时调用，常驻轮询服务器指令。 */
    fun start() {
        if (polling) return
        polling = true
        scope.launch {
            delay(1_500) // 让首页先渲染
            while (true) {
                try {
                    pollOnce()
                } catch (_: Exception) {
                    // 网络不通时静默，不影响正常使用
                }
                delay(900)
            }
        }
    }

    private suspend fun pollOnce() {
        val client = platformHttpClient().config {
            install(HttpTimeout) {
                requestTimeoutMillis = 5_000
                connectTimeoutMillis = 3_000
                socketTimeoutMillis = 5_000
            }
        }
        try {
            val url = "${ServerConfig.baseUrl}/api/demo/next?device=$device"
            val text = client.get(url).bodyAsText()
            if (text.isBlank() || text == "null") return
            val root = json.parseToJsonElement(text).jsonObject
            val id = root["id"]?.jsonPrimitive?.content.orEmpty()
            if (id.isBlank() || id == lastRunId) return
            val steps = root["steps"]?.jsonArray ?: return
            _active.value = true
            _runId.value = id
            execute(id, steps)
        } finally {
            try { client.close() } catch (_: Exception) {}
        }
    }

    private suspend fun execute(id: String, steps: JsonArray) {
        try {
            for (el in steps) {
                val o = el as? JsonObject ?: continue
                val op = o["op"]?.jsonPrimitive?.content ?: continue
                val args = o.entries.mapNotNull { (k, v) ->
                    if (k == "op") null else (v as? kotlinx.serialization.json.JsonPrimitive)?.content?.let { k to it }
                }.toMap()
                runStep(op, args)
            }
        } finally {
            lastRunId = id
            _active.value = false
            ack(id)
        }
    }

    private suspend fun runStep(op: String, a: Map<String, String>) {
        when (op) {
            "login" -> {
                val role = a["role"]?.takeIf { it == "teacher" } ?: "student"
                val user = a["user"].orEmpty()
                val pwd = a["pwd"].orEmpty()
                // 先写 kv，保证登录页自动带入；再通知 App 切换 loggedIn/role
                kvSet("kewu_role", role)
                if (user.isNotBlank()) kvSet("kewu_account", user)
                if (pwd.isNotBlank()) kvSet("kewu_pwd", pwd)
                kvSet("kewu_logged", "1")
                // 演示录制：标记通知权限"已问过"，避免登录后弹"是否允许发送通知"挡住画面
                kvSet("kewu_notif_asked", "1")
                _loginReq.tryEmit(LoginReq(true, role))
                humanPause(700)
            }
            "logout" -> {
                kvSet("kewu_logged", "")
                _loginReq.tryEmit(LoginReq(false, "student"))
                humanPause(500)
            }
            "wait" -> delay((a["ms"]?.toLongOrNull() ?: 500L).coerceIn(0L, 30_000L))
            "tab" -> {
                val name = a["name"].orEmpty()
                val teacher = currentRole() == ROLE_TEACHER
                val idx = tabIndexByName(name, teacher)
                if (idx >= 0) {
                    if (teacher) AiNav.goTeacherTab(idx) else AiNav.goStudentTab(idx)
                }
                humanPause(650)
            }
            "my" -> {
                val screen = a["name"]?.toIntOrNull() ?: 0
                val teacher = currentRole() == ROLE_TEACHER
                if (teacher) AiNav.openTeacherMy(screen) else AiNav.openStudentMy(screen)
                humanPause(650)
            }
            "open" -> {
                _openReq.tryEmit(a["target"].orEmpty())
                humanPause(700)
            }
            "seed" -> {
                val dataset = a["name"].orEmpty()
                // 清掉上一次演示残留的教师上课会话 kv，保证 reload() 走「课堂状态 ON → OPEN 签到」
                // 的演示注入路径，而不是拿旧 id 去请求真实后端。
                kvSet("teacher_active_session", "")
                DemoData.apply(dataset)
                // 关键：伪造数据必须同步灌进各仓库缓存，否则学生端 TaskPage/CourseRepo 读到的是
                // 旧缓存（refresh 有 maxAge 短路 + CourseRepo 已加载短路），新作业 / 新班级出不来。
                syncRepos()
                humanPause(500)
            }
            "action" -> {
                _actions.tryEmit(Act(a["name"].orEmpty(), a["value"].orEmpty(), a))
                humanPause(400)
            }
            "type" -> {
                val req = TypeReq(
                    a["target"].orEmpty(),
                    a["text"].orEmpty(),
                    (a["cps"]?.toIntOrNull() ?: 10).coerceIn(1, 60),
                )
                _typing.tryEmit(req)
                val dur = (req.text.length * 1000L / req.cps).coerceIn(200L, 20_000L)
                delay(dur + 400)
            }
            "back" -> {
                _backReq.tryEmit(Unit)
                humanPause(600)
            }
            "toast", "banner" -> {
                _banner.tryEmit(a["text"].orEmpty())
                humanPause(300)
            }
        }
    }

    /**
     * 把 [DemoOverride] 的伪造数据同步进各进程级仓库缓存。
     * 学生端首页 / 任务页读的是 CourseRepo / AssignmentRepo 的 StateFlow，
     * 这两个缓存都有「已加载就短路」逻辑，seed 后必须主动灌入，否则界面看不到假数据。
     */
    internal fun syncRepos() {
        DemoOverride.courses?.let { CourseRepo.seed(it) }
        DemoOverride.assignments?.let { list ->
            // mine 一律置 null = 学生"新作业待完成"。不能拿 submissionsByAssignment 里别人的提交当我的：
            // 那是重点学生的示例提交（多为 REVIEWED），会被误判成"已完成"，M2-04 新作业场景就穿帮了。
            AssignmentRepo.seed(list.map { a -> AssignmentRepo.Item(a, null) })
        }
    }

    /** 人类操作节奏：每段动作后带一点随机停顿，避免机械感。 */
    private suspend fun humanPause(base: Long) {
        delay(base + Random.nextLong(0, 220))
    }

    private fun tabIndexByName(name: String, teacher: Boolean): Int = when (name.lowercase()) {
        "home", "console" -> 0
        "assistant", "ai" -> 1
        "tasks", "assignments", "work" -> 2
        "mine", "me" -> 3
        else -> -1
    }

    private suspend fun ack(id: String) {
        try {
            val client = platformHttpClient().config {
                install(HttpTimeout) {
                    requestTimeoutMillis = 5_000
                    connectTimeoutMillis = 3_000
                }
            }
            try {
                client.get("${ServerConfig.baseUrl}/api/demo/ack?id=$id&device=$device")
            } finally {
                try { client.close() } catch (_: Exception) {}
            }
        } catch (_: Exception) {}
    }
}

/** 设备标识：按源集提供（iosMain=ios，androidMain/desktopMain=android/desktop）。 */
expect fun demoDevice(): String
