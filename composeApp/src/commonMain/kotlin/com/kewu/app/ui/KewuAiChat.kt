package com.kewu.app.ui

import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import com.kewu.app.CourseRepo
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import com.kewu.app.AssignmentRepo
import com.kewu.app.BackHandler
import com.kewu.app.AiAgent
import com.kewu.app.AiClient
import com.kewu.app.ChatHistory
import com.kewu.app.AssistantHub
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kewu.app.HapticKind
import com.kewu.app.KewuApi
import com.kewu.app.KewuBlue
import com.kewu.app.KewuGreen
import com.kewu.app.haptic
import com.kewu.app.shareText
import com.kewu.app.ui.liquidglass.KewuGlassCard
import com.kewu.app.ui.liquidglass.rememberGlassBackdrop
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.suqi8.coui.kmp.basic.Chip
import io.github.suqi8.coui.kmp.basic.ChipDefaults
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.Surface
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.blur.LayerBackdrop
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Add
import io.github.suqi8.coui.kmp.icon.extended.Close
import io.github.suqi8.coui.kmp.icon.extended.File
import io.github.suqi8.coui.kmp.icon.extended.Mic
import io.github.suqi8.coui.kmp.icon.extended.Ok
import io.github.suqi8.coui.kmp.icon.extended.Photos
import io.github.suqi8.coui.kmp.icon.extended.Scan
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.Dp

/*
 * 课悟统一 AI 对话界面（2026-11-02，用户要求「写一个和 AI 对话的界面，任何要和 AI 对话的地方都调用它，
 * 不要每个界面单独重写」）。
 *
 * 从助教页（TaPage）抽出：液态玻璃 AI 气泡 / 品牌色用户气泡、入场凝结动画、长按 QQ 式菜单（复制 / 引用 / 分享）、
 * 引用预览条、液态玻璃输入栏（发送钮 / 键盘间距）、B 站视频推荐卡。
 *   - [KewuAiChatScreen]：整页对话（顶栏 + 消息列 + 快捷提问 + 输入栏），课堂纪要「问小悟」、作业「问小悟」等直接调用；
 *   - [ChatMessageItem] / [ChatInputDock] / [ChatBubbleMenu]：助教页这类自带人格区、附件面板的页面拼装用。
 *
 * ★ 键盘：主界面内容区已统一 imePadding（MainScreen），这里**不再**加 imePadding；输入栏底部留白
 *   无键盘时给悬浮导航栏让位（[ChatDockRestingBottom]），键盘弹起时统一收成 [ChatImeGap]——
 *   全 App 每个对话输入框离输入法的距离都一样。
 */

/** 键盘弹起时输入栏与输入法之间的统一间距。 */
internal val ChatImeGap = 8.dp

/** 无键盘时输入栏底部留白：给底部悬浮导航托盘让位（托盘约 90dp 高）。 */
internal val ChatDockRestingBottom = 110.dp

private fun two(n: Int) = if (n < 10) "0$n" else "$n"
private fun fmtClock(totalSec: Int) = "${two(totalSec / 60)}:${two(totalSec % 60)}"
private fun nowMs(): Long = kotlin.time.Clock.System.now().toEpochMilliseconds()

// ───────────────────────── B 站推荐：只在学生问不懂的知识点时出现 ─────────────────────────

/**
 * 给大模型的 B 站推荐规则（2026-11-02 用户要求：只有学生问不懂的知识点时才推 B 站视频，其它时候不要每条都带）。
 * 由模型判断是否「在问知识点」，需要时在回答末尾单独一行输出标记，App 解析后去掉标记、渲染视频卡。
 */
internal const val BILI_TAG_RULE =
    "【你会找 B 站学习视频】课悟 App 给你接了 B 站视频搜索：你在回答最后单独起一行写 [[BILI:关键词]]，App 就会自动去 B 站搜索，" +
        "并把搜到的视频卡片紧跟在你这条回答下面发给学生（学生点开就在 App 里播放）。所以你可以找视频，绝对不要说「我不能搜索视频 / 无法提供链接」。" +
        "以下两种情况要写这一行：① 学生让你找、推荐某个知识点的视频；② 学生在问自己没弄懂的知识点、概念、公式或解题方法。" +
        "写了这一行时，正文里自然地说一句「我给你找了几个讲这个的 B 站视频，就在下面」，不要编造视频标题、UP 主或链接。" +
        "关键词是 2～12 个字、适合在 B 站搜索教学视频的知识点名称（例如 [[BILI:矩阵的秩]]）。" +
        "闲聊、问候、问作业截止时间 / 成绩 / 课表、让你做规划或操作软件等其它情况，一律不要写这一行。"

private val BILI_TAG = Regex("""\[\[\s*BILI\s*[:：]\s*([^\]\n]{1,30}?)\s*]]""")

/** 拆出回答里的 B 站推荐标记：返回（去掉标记的正文, 关键词或 null）。 */
internal fun splitBiliTag(reply: String): Pair<String, String?> {
    val kw = BILI_TAG.find(reply)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotBlank() }
    return reply.replace(BILI_TAG, "").trimEnd() to kw
}

/** 气泡显示用：去掉完整标记，以及流式输出时尾部还没写完的 `[[` 半截。 */
internal fun aiVisibleText(text: String): String {
    var t = text.replace(BILI_TAG, "")
    val i = t.lastIndexOf("[[")
    if (i >= 0 && !t.substring(i).contains("]]")) t = t.substring(0, i)
    return t.trimEnd()
}

/**
 * 聊天列表顶部日期分隔标签（2026-11-04 修复）：旧版写死「今天」，下拉加载了前几天的对话后标签仍是「今天」。
 * 传入可见窗口最早一天的 00:00（visibleCutoff，dayStart 值）：今天→「今天」，昨天→「昨天」，
 * 同年→「M月d日」，跨年→「yyyy年M月d日」。学生端 / 教师端对话页共用。
 */
internal fun chatDayLabel(dayStartMs: Long): String {
    val todayStart = com.kewu.app.ChatHistory.dayStart(kotlin.time.Clock.System.now().toEpochMilliseconds())
    return when (dayStartMs) {
        todayStart -> "今天"
        todayStart - 86_400_000L -> "昨天"
        else -> {
            val d = com.kewu.app.todayCn(dayStartMs) // yyyy-MM-dd
            val (y, m, dd) = d.split("-")
            val thisYear = com.kewu.app.todayCn().substring(0, 4)
            val md = "${m.toInt()}月${dd.toInt()}日"
            if (y == thisYear) md else "${y}年$md"
        }
    }
}

// ── P8 微信风格时间条 ──

/** 两条消息之间是否需要时间条（P8，weui 规则）：间隔超过 5 分钟或跨天。ts<=0（无时间戳的旧消息）不显示。 */
internal fun chatNeedTimeLabel(prevTs: Long, ts: Long): Boolean {
    if (ts <= 0L) return false
    if (prevTs <= 0L) return true
    if (com.kewu.app.ChatHistory.dayStart(prevTs) != com.kewu.app.ChatHistory.dayStart(ts)) return true
    return ts - prevTs >= 5 * 60_000L
}

/** 时间条文案：当天「HH:mm」；跨天「昨天 HH:mm / M月d日 HH:mm」（东八区，commonMain 手算）。 */
internal fun chatTimeLabel(ts: Long): String {
    val datePart = chatDayLabel(com.kewu.app.ChatHistory.dayStart(ts))
    val mins = ((ts + 8 * 3_600_000L) / 60_000L) % (24 * 60)
    fun two(v: Long) = if (v < 10) "0$v" else "$v"
    val clock = "${two(mins / 60)}:${two(mins % 60)}"
    return if (datePart == "今天") clock else "$datePart $clock"
}

internal data class AiChatMsg(
    val text: String,
    val isUser: Boolean,
    val isVoice: Boolean = false,
    val voiceSecs: Int = 0,
    val formula: String? = null,
    /** 稳定 id：列表动画 key 与聊天记录持久化用（2026-10-24）。 */
    val id: Long = 0L,
    /** 发送时刻 epoch 毫秒；恢复的历史带原值。 */
    val ts: Long = 0L,
    /**
     * 被引用的原文（第三轮 12.8）：QQ 式引用 —— 发送时随消息带上，
     * 气泡顶部渲染一块灰色引用小条；null 表示这条消息没有引用。
     */
    val quote: String? = null,
    /** B 站相关视频推荐（2026-11-02）：仅 AI 回答气泡可能携带，渲染在气泡下方的推荐卡。 */
    val biliKeyword: String? = null,
    /** 图片消息（2026-11-03）：本地路径（上传中）或 OBS 链接；[text] 为配的文字。 */
    val image: String? = null,
    /** 语音消息：本地路径（识别中）或 OBS 链接；[text] 为识别出的文字。 */
    val voice: String? = null,
    /** 图片 / 语音的发送状态。 */
    val mediaState: ChatMediaState = ChatMediaState.DONE,
    val mediaError: String? = null,
) {
    /** 复制/引用/分享用的纯文本（语音给识别文字，图片给配文）。 */
    val displayText: String
        get() = when {
            isVoice -> text.trim().ifEmpty { "语音消息 · ${fmtClock(voiceSecs)}" }
            image != null -> text.trim().ifEmpty { "[图片]" }
            isUser -> aiVisibleText(text)
            else -> stripMarkdown(aiVisibleText(text))
        }
}

// ───────────────────────── 通用按压 Q 弹 ─────────────────────────

/** weui 微信聊天规范色（2026-11-04 U3，用户明确要求「用微信的 weui 气泡」）。 */
internal val WeuiUserGreen: Color = Color(0xFF95EC69)
internal val WeuiAiWhite: Color = Color(0xFFFFFFFF)
internal val WeuiText: Color = Color(0xFF191919)
internal val WeuiChatBg: Color = Color(0xFFEDEDED)
internal val WeuiBubbleBorder: Color = Color(0x14000000)

/** 用户气泡纯色 #95EC69（保留 Brush 形状是给教师端 TeacherAssistantPage 直接复用，避免它再改一遍）。 */
internal val ChatUserGreenBrush: Brush
    @Composable get() = Brush.horizontalGradient(listOf(WeuiUserGreen, WeuiUserGreen))

/**
 * weui 气泡小尖角：靠头像一侧顶部 ~12dp 处的三角形，颜色与气泡一致。
 * 微信不是「圆角+无尾」的气泡，缺了这个尖角就不是 weui 语言（P8 旧版一直没做）。
 */
@Composable
internal fun WeuiBubbleTail(isUser: Boolean, modifier: Modifier = Modifier) {
    val color = if (isUser) WeuiUserGreen else WeuiAiWhite
    Canvas(modifier.size(width = 7.dp, height = 14.dp)) {
        val w = size.width
        val h = 12.dp.toPx()
        val p = Path().apply {
            if (isUser) {
                moveTo(0f, 0f); lineTo(w, h / 2f); lineTo(0f, h); close()
            } else {
                moveTo(w, 0f); lineTo(0f, h / 2f); lineTo(w, h); close()
            }
        }
        drawPath(p, color)
    }
}

/** P8→U3 weui AI 头像：40dp 圆角 4dp 方头像（微信头像是圆角方形，不是圆形），与省略占位宽度严格一致。 */
@Composable
internal fun ChatAiAvatar(modifier: Modifier = Modifier) {
    Box(
        modifier.size(40.dp).clip(RoundedCornerShape(4.dp)).background(KewuGreen),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    0.6f to Color.Transparent,
                    1f to Color.White.copy(alpha = 0.25f),
                    center = center,
                    radius = size.minDimension / 2f,
                ),
                radius = size.minDimension / 2f,
            )
        }
        PersonGlyph(Modifier.size(18.dp), Color.White)
    }
}

/**
 * 按压回弹：按下 1→0.88，低阻尼弹簧带回冲 —— 全组件统一的「液态玻璃 Q 弹」。
 * ⚠️ 只能用于**非采样者**节点；玻璃件请把本修饰符加在玻璃**内部**内容上。
 */
@Composable
internal fun Modifier.pressBounce(onClick: () -> Unit): Modifier {
    val pressed = remember { mutableStateOf(false) }
    // ★ 稳定手势：onClick 内联 lambda 每次重组身份都变，用 pointerInput(Unit) + rememberUpdatedState
    //   避免快速点击时手势监听被反复 dispose/recreate 导致掉帧、手势被吞（第三轮 12.5 修复①）。
    val onClickState = rememberUpdatedState(onClick)
    val scaleV by animateFloatAsState(
        targetValue = if (pressed.value) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.32f, stiffness = 480f, visibilityThreshold = 0.0005f),
        label = "pressBounce",
    )
    return this
        .scale(scaleV)
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    pressed.value = true
                    haptic(HapticKind.Tick)
                    tryAwaitRelease()
                    pressed.value = false
                },
                onTap = { onClickState.value() },
            )
        }
}

/**
 * 气泡按压 + 长按：按下 Q 弹缩放（0.90，低阻尼弹簧），长按触发 QQ 式操作菜单。
 * 单一 detectTapGestures 同时承载 onTap/onLongPress，避免 pressBounce 与 combinedClickable 抢手势。
 */
@Composable
internal fun Modifier.bubblePress(onLongPress: () -> Unit, onDoubleTap: (() -> Unit)? = null): Modifier {
    val pressed = remember { mutableStateOf(false) }
    // ★ 稳定手势：onLongPress 内联 lambda 每次重组身份都变，用 pointerInput(Unit) + rememberUpdatedState
    //   避免快速交互时手势监听被反复重建（第三轮 12.5 修复①）。
    // ★ 2026-11-04 U2：双击 = SelectTextHelper demo 的 SelectTextDialog 全屏查看。
    val onLongPressState = rememberUpdatedState(onLongPress)
    val onDoubleTapState = rememberUpdatedState(onDoubleTap)
    val scaleV by animateFloatAsState(
        targetValue = if (pressed.value) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.32f, stiffness = 480f, visibilityThreshold = 0.0005f),
        label = "bubblePress",
    )
    return this
        .scale(scaleV)
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    pressed.value = true
                    haptic(HapticKind.Tick)
                    tryAwaitRelease()
                    pressed.value = false
                },
                onLongPress = { onLongPressState.value() },
                onDoubleTap = { onDoubleTapState.value?.invoke() },
            )
        }
}

/**
 * 浅色底玻璃描边：外面看得到的「框」。
 * 外圈极淡暗轮廓 + 内圈白高光（SrcOver；Screen 在浅色 M3 底会被洗白 —— 导航托盘同款结论）。
 */
@Composable
internal fun DockStroke(shape: RoundedCornerShape) {
    val cs = COUITheme.colorScheme
    Canvas(
        Modifier
            .fillMaxSize()
            .border(1.dp, cs.dividerLine, shape),
    ) {
        val w = size.width
        val h = size.height
        val edge = h * 0.018f
        drawRoundRect(
            Color.Black.copy(alpha = 0.05f),
            topLeft = Offset(edge / 2f, edge / 2f),
            size = Size(w - edge, h - edge),
            cornerRadius = CornerRadius(h / 2f),
            style = Stroke(width = edge),
        )
        val rimW = h * 0.035f
        drawRoundRect(
            Color.White.copy(alpha = 0.30f),
            topLeft = Offset(rimW, rimW),
            size = Size(w - rimW * 2f, h - rimW * 2f),
            cornerRadius = CornerRadius(h / 2f - rimW),
            style = Stroke(width = rimW),
        )
    }
}

/**
 * AI 气泡（2026-11-04 U3 按 weui 重做）：纯白 `#FFFFFF` + 6dp 圆角 + 左侧小尖角、
 * 正文 `#191919`，无昵称行、无毛玻璃、无渐变。长按进文字选择，媒体消息长按弹原菜单。
 * 入场保留凝结动效（只做 placement 位移，采样者安全约束仍遵守）。
 */
@Composable
internal fun ChatAiBubble(
    msg: AiChatMsg,
    backdrop: LayerBackdrop,
    /** 被长按选中：持续上报气泡矩形（窗口坐标）供菜单贴脸定位；滚动时也跟着上报 */
    reportBounds: Boolean,
    onBounds: (Rect) -> Unit,
    onLongPress: () -> Unit,
    /** 文字选择模式（U2）：本消息被选中时正文渲染为可选中纯文本 + 拖柄 */
    selectFor: ChatTextSelectState? = null,
) {
    // ★ X3（2026-11-05）：气泡圆角 6→12dp（靠头像侧尖角处留 4dp），整体更圆润
    val shape = RoundedCornerShape(topStart = 4.dp, topEnd = 12.dp, bottomEnd = 12.dp, bottomStart = 12.dp)
    val p = rememberEnterProgress(0, baseDelayMs = 60L)
    val selecting = selectFor?.msgKey == msg.id
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        WeuiBubbleTail(isUser = false, modifier = Modifier.padding(top = 13.dp))
        Box(
            Modifier
                .widthIn(max = 280.dp)
                .riseEnter(p, 26f)
                .border(1.dp, WeuiBubbleBorder, shape)
                .clip(shape)
                .background(WeuiAiWhite)
                .onGloballyPositioned { if (reportBounds) onBounds(it.boundsInWindow()) },
        ) {
            Column(
                Modifier
                    .bubblePress(
                        onLongPress,
                        onDoubleTap = { ChatTextSelectEventBus.openViewer(stripMarkdown(aiVisibleText(msg.text))) },
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                if (selecting && selectFor != null) {
                    // 选择模式渲染纯文本：宽度与常态完全一致（见 ChatTextSelect 的 wrapContentSize 修复）
                    SelectableChatText(
                        text = stripMarkdown(aiVisibleText(msg.text)),
                        state = selectFor,
                        color = WeuiText,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        selectedBg = Color(0xFF3D7BEF).copy(alpha = 0.26f),
                    )
                } else {
                    MarkdownText(aiVisibleText(msg.text), color = WeuiText, fontSize = 15.sp, lineHeight = 22.sp)
                }
                msg.formula?.let { f ->
                    Spacer(Modifier.height(7.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFF2F2F2),
                        border = BorderStroke(1.dp, WeuiBubbleBorder),
                    ) {
                        Text(
                            f, color = WeuiText, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

/** weui 用户侧头像：复用「我的」页同款 [GradientAvatar]（圆 + 品牌渐变环 + 姓名首字）。★ X4（2026-11-05） */
@Composable
internal fun ChatUserAvatar(modifier: Modifier = Modifier) {
    val name = remember { KewuApi.displayName("同学") }
    val initial = name.trim().firstOrNull()?.toString() ?: "我"
    GradientAvatar(initial, 40.dp)
}

/** 用户气泡（2026-11-04 U3 按 weui 重做）：纯 `#95EC69` + 黑字 + 右侧小尖角 + 40dp 用户头像。 */
@Composable
internal fun ChatUserBubble(
    msg: AiChatMsg,
    /** 被长按选中：持续上报气泡矩形（窗口坐标）供菜单贴脸定位；滚动时也跟着上报 */
    reportBounds: Boolean,
    onBounds: (Rect) -> Unit,
    onLongPress: () -> Unit,
    /** 文字选择模式（U2） */
    selectFor: ChatTextSelectState? = null,
) {
    if (msg.isVoice) {
        Row(
            Modifier.fillMaxWidth().onGloballyPositioned { if (reportBounds) onBounds(it.boundsInWindow()) },
            verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.End,
        ) {
            ChatVoiceBubble(msg, onLongPress)
            WeuiBubbleTail(isUser = true, modifier = Modifier.padding(top = 13.dp))
            Spacer(Modifier.width(8.dp))
            ChatUserAvatar()
        }
        return
    }
    if (msg.image != null) {
        Column(
            Modifier.fillMaxWidth().onGloballyPositioned { if (reportBounds) onBounds(it.boundsInWindow()) },
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                ChatImageBubble(msg, onLongPress)
                WeuiBubbleTail(isUser = true, modifier = Modifier.padding(top = 13.dp))
                Spacer(Modifier.width(8.dp))
                ChatUserAvatar()
            }
            if (msg.text.isNotBlank() || msg.quote != null) {
                ChatUserBubble(msg.copy(image = null), reportBounds = false, onBounds = {}, onLongPress = onLongPress)
            }
        }
        return
    }
    // ★ X3（2026-11-05）：气泡圆角 6→12dp（靠头像侧尖角处留 4dp），整体更圆润
    val shape = RoundedCornerShape(topStart = 12.dp, topEnd = 4.dp, bottomEnd = 12.dp, bottomStart = 12.dp)
    val p = rememberEnterProgress(0, baseDelayMs = 60L)
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.End,
    ) {
        Box(
            Modifier
                .widthIn(max = 280.dp)
                .riseEnter(p, 26f)
                .clip(shape)
                .background(WeuiUserGreen)
                .onGloballyPositioned { if (reportBounds) onBounds(it.boundsInWindow()) },
        ) {
            Column(
                Modifier
                    .bubblePress(
                        onLongPress,
                        onDoubleTap = { if (msg.text.isNotBlank()) ChatTextSelectEventBus.openViewer(msg.text) },
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                // 微信引用条：灰底 + 左侧竖条 + 小字（不再用白字半透明）
                msg.quote?.let { quoted ->
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x1A000000))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Box(
                            Modifier
                                .width(2.5.dp)
                                .heightIn(min = 20.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFF9A9A9A)),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            quoted,
                            color = Color(0xFF5B5B5B),
                            fontSize = 11.5.sp, lineHeight = 16.sp,
                            maxLines = 3, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 220.dp),
                        )
                    }
                    Spacer(Modifier.height(7.dp))
                }
                if (msg.text.isNotEmpty()) {
                    if (selectFor?.msgKey == msg.id) {
                        SelectableChatText(
                            text = msg.text,
                            state = selectFor,
                            color = WeuiText,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            selectedBg = Color(0xFFFFFFFF).copy(alpha = 0.45f),
                        )
                    } else {
                        Text(msg.text, color = WeuiText, fontSize = 15.sp, lineHeight = 22.sp)
                    }
                }
            }
        }
        WeuiBubbleTail(isUser = true, modifier = Modifier.padding(top = 13.dp))
        Spacer(Modifier.width(8.dp))
        ChatUserAvatar()
    }
}

/**
 * QQ 式引用预览条（第三轮 12.8）：输入框**上方**单独显示「引用了什么」，
 * 灰色填充质地 + 小字 + 左侧品牌色竖条，右侧 × 一键取消引用。
 * （旧版是把原文包「」塞进输入框，效果差且污染输入内容。）
 */
@Composable
internal fun QuotePreviewBar(text: String, onCancel: () -> Unit) {
    val cs = COUITheme.colorScheme
    // coui Surface 承载底色 + 描边；× 换 coui IconButton + Close 图标
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(1.dp, cs.dividerLine),
    ) {
        Row(
            Modifier.padding(start = 11.dp, top = 7.dp, bottom = 7.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .width(3.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(KewuGreen),
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text("引用", color = cs.onSurfaceSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
                Text(
                    text, color = cs.onSurfaceSecondary,
                    fontSize = 11.5.sp, lineHeight = 15.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            // × 取消（带轻震动）
            IconButton(
                onClick = { haptic(HapticKind.Tick); onCancel() },
                minWidth = 32.dp,
                minHeight = 32.dp,
                cornerRadius = 16.dp,
            ) {
                Icon(COUIIcons.Close, contentDescription = "取消引用", tint = cs.onSurfaceSecondary, modifier = Modifier.size(14.dp))
            }
        }
    }
}

/** 输入框内圆形玻璃小钮（照片/文件、语音共用；外圈 Q 弹 + 描边）。 */
@Composable
internal fun ChatRoundIconBtn(
    backdrop: LayerBackdrop,
    onClick: () -> Unit,
    glyph: @Composable () -> Unit,
) {
    val cs = COUITheme.colorScheme
    // ★ 第三轮 12.5：按压缩放只加在**内部图标**（非采样者），玻璃件保持静止
    // —— 否则外层 scale 裹住玻璃采样者，快速点击触发反复重采样卡顿（且踩 coui 硬约束）。
    // 手势用 pointerInput(Unit)+rememberUpdatedState，稳定不重建。
    val pressed = remember { mutableStateOf(false) }
    val iconScale by animateFloatAsState(
        targetValue = if (pressed.value) 0.82f else 1f,
        animationSpec = spring(dampingRatio = 0.32f, stiffness = 480f, visibilityThreshold = 0.0005f),
        label = "roundBtnIcon",
    )
    val onClickState = rememberUpdatedState(onClick)
    Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().border(1.dp, cs.dividerLine, CircleShape)) {
            KewuGlassCard(
                backdrop = backdrop,
                shape = CircleShape,
                blurRadius = 12.dp,
                tintAlpha = 0.24f,
                modifier = Modifier.fillMaxSize(),
            ) {
                // 玻璃件保持静止，仅内部图标随按压 Q 弹
                Box(Modifier.fillMaxSize().scale(iconScale), contentAlignment = Alignment.Center) { glyph() }
            }
        }
        // 稳定的手势监听层（盖在最上，吞掉点击不干扰内部静态玻璃）
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            pressed.value = true
                            haptic(HapticKind.Tick)
                            tryAwaitRelease()
                            pressed.value = false
                        },
                        onTap = { onClickState.value() },
                    )
                },
        )
    }
}

/** 输入框内小钮的 coui 图标（原自绘 Plus / Mic 已换 coui-icons）。 */
@Composable
internal fun ChatGlyphIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, tint = COUITheme.colorScheme.onSurfaceSecondary, modifier = Modifier.size(20.dp))
}

/**
 * 发送钮：绿芯液态玻璃圆钮（KewuGreen 径向渐变芯 —— 白图标在浅色底上才看得见）
 * + 导航泡泡同款 spectralBrush 彩虹双带 + 描边。
 * ★ 2026-10-19 定稿：按压反馈 = **内部箭头放大一圈再回缩** + **外层彩虹镶边明显外扩**。
 *   不再做整钮横向拉宽（用户明确不要）：外壳保持不动，动的是"里面的箭头"和"外面那层彩虹"。
 *   低阻尼 spring + 显式小阈值 → 松手回缩带过冲，Q 弹。玻璃件只在交互时变换（非首次组合），
 *   规避 coui 首帧 SIGSEGV。
 */
@Composable
internal fun ChatSendBtn(
    backdrop: LayerBackdrop,
    /** 可发送（有输入内容或有待发引用）；不可发送时罩一层白纱示意置灰。 */
    enabled: Boolean,
    onSend: () -> Unit,
) {
    val pressed = remember { mutableStateOf(false) }
    // ① 内部箭头：按下放大一圈（×1.34），松手回缩 —— 低阻尼 spring 带回弹过冲
    val iconScale by animateFloatAsState(
        targetValue = if (pressed.value) 1.34f else 1f,
        animationSpec = spring(dampingRatio = 0.30f, stiffness = 380f, visibilityThreshold = 0.0005f),
        label = "sendIconScale",
    )
    // ② 外层彩虹镶边：按下明显外扩 + 加粗（主要按压反馈在这里，比箭头变化更抢眼）
    val rimGrow by animateFloatAsState(
        targetValue = if (pressed.value) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.34f, stiffness = 320f, visibilityThreshold = 0.0005f),
        label = "sendRimGrow",
    )
    val rainbow = if (pressed.value) 0.85f else 0.55f

    // 外壳不再整体缩放 —— 只动内部箭头与彩虹镶边
    Box(Modifier.size(46.dp)) {
        Box(Modifier.fillMaxSize().border(1.dp, KewuGreen.copy(alpha = 0.55f), CircleShape)) {
            KewuGlassCard(
                backdrop = backdrop,
                shape = CircleShape,
                blurRadius = 14.dp,
                tintAlpha = if (pressed.value) 0.10f else 0.14f,
                magnify = 1.28f, // 导航泡泡同款"内容透过来还被放大"的透镜感
                modifier = Modifier.fillMaxSize(),
            ) {
                // 绿芯 + 棱边 + 彩虹双带（复刻导航泡泡 Canvas 画法；彩虹 SrcOver 不用 Screen——浅色底会洗白）
                Canvas(Modifier.fillMaxSize()) {
                    val h = size.height
                    val r = h / 2f
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to Color(0xFF2BFF9E).copy(alpha = if (pressed.value) 1f else 0.92f),
                            0.72f to KewuGreen.copy(alpha = if (pressed.value) 0.85f else 0.70f),
                            1.0f to KewuGreen.copy(alpha = 0.18f),
                            center = center,
                            radius = r,
                        ),
                        radius = r,
                    )
                    // 外圈：极淡暗轮廓（浅色 M3 背景上给玻璃一个边界）
                    val edge = h * 0.012f
                    drawCircle(Color.Black.copy(alpha = 0.06f), radius = r - edge / 2f, style = Stroke(width = edge))
                    // 内圈：白高光（棱边反光；浅色底用 SrcOver 低透明度）
                    val rimW = h * 0.040f
                    drawCircle(Color.White.copy(alpha = 0.35f), radius = r - rimW, style = Stroke(width = rimW))
                    // 彩虹主带：贴白高光内侧、细而亮。★ 按下时 inset 变小 → 半径外扩，同时加粗
                    val mainInset = h * (0.058f - 0.032f * rimGrow)
                    drawCircle(
                        brush = spectralBrush(alpha = 0.55f * rainbow),
                        radius = r - mainInset,
                        style = Stroke(width = h * (0.026f + 0.012f * rimGrow)),
                    )
                    // 彩虹次带：稍靠内、宽而柔。同样随 rimGrow 外扩加粗
                    val softInset = h * (0.095f - 0.040f * rimGrow)
                    drawCircle(
                        brush = spectralBrush(alpha = 0.26f * rainbow),
                        radius = r - softInset,
                        style = Stroke(width = h * (0.030f + 0.014f * rimGrow)),
                    )
                }
            }
        }
        // 手势层 + 内部箭头（★ 箭头随按压放大一圈再回缩；外壳不缩放）
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            pressed.value = true
                            haptic(HapticKind.Tick)
                            tryAwaitRelease()
                            pressed.value = false
                        },
                        onTap = { onSend() },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(19.dp).scale(iconScale)) {
                val s = size.minDimension
                val plane = Path().apply {
                    moveTo(s * 0.08f, s * 0.50f)
                    lineTo(s * 0.92f, s * 0.10f)
                    lineTo(s * 0.58f, s * 0.90f)
                    lineTo(s * 0.44f, s * 0.60f)
                    close()
                }
                drawPath(plane, Color.White)
            }
        }
        // 不可发送时罩一层白纱示意置灰（真正的空串拦截在 doSend 里）
        if (!enabled) {
            Box(Modifier.matchParentSize().clip(CircleShape).background(Color.White.copy(alpha = 0.25f)))
        }
    }
}

// ───────────────────────── 组装件 ─────────────────────────

/** 长按菜单状态：被长按的消息 + 它在窗口里的矩形（菜单贴气泡定位）。 */
internal class ChatMenuState {
    var msg by mutableStateOf<AiChatMsg?>(null)
    var anchor by mutableStateOf<Rect?>(null)
}

@Composable
internal fun rememberChatMenuState(): ChatMenuState = remember { ChatMenuState() }

/**
 * 一条消息：AI 走液态玻璃气泡（下方可带 B 站推荐卡），用户走品牌色气泡；长按弹菜单。
 * 放在 LazyColumn 的 item 里（调用方负责 key / animateItem）。
 * [onBiliLoaded]：本条 AI 回答的 B 站视频卡加载完成时回调（页面用来强制滚到底）。
 * [selectFor]：文字选择模式（P4，SelectTextHelper 风格）——文字消息长按进选择，媒体消息长按仍弹原菜单。
 */
@Composable
internal fun ChatMessageItem(
    msg: AiChatMsg,
    backdrop: LayerBackdrop,
    menu: ChatMenuState,
    onBiliLoaded: (() -> Unit)? = null,
    selectFor: ChatTextSelectState? = null,
    /** P8 weui 规则：上一条也是 AI 消息时省略本条头像（false = 省略）。 */
    showAvatar: Boolean = true,
) {
    // ★ V5（2026-11-04 晚 2）：用户「不用选择文字直接就是整个气泡中的内容」——
    //   长按一律弹整条消息菜单（复制 / 引用 / 分享），不再进入 SelectTextHelper 文字选择模式；
    //   绿色手柄、选区高亮、放大镜、深色网格弹窗都不会再出现。
    //   [selectFor] 参数保留只为兼容旧调用签名（其 msgKey 永远为 null，气泡不会渲染可选中文本）。
    val onLongPress: () -> Unit = {
        menu.msg = msg
        haptic(HapticKind.Medium)
    }
    if (msg.isUser) {
        ChatUserBubble(msg, reportBounds = msg == menu.msg, onBounds = { menu.anchor = it }, onLongPress = onLongPress, selectFor = selectFor)
    } else {
        // P8 微信风格：AI 泡左侧小悟头像（连续 AI 消息省略），头像与气泡顶对齐
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            if (showAvatar) {
                ChatAiAvatar()
                Spacer(Modifier.width(8.dp))
            } else {
                Spacer(Modifier.width(40.dp)) // 头像占位，气泡缩进保持对齐
            }
            Column(Modifier.weight(1f)) {
                ChatAiBubble(msg, backdrop, reportBounds = msg == menu.msg, onBounds = { menu.anchor = it }, onLongPress = onLongPress, selectFor = selectFor)
                // B 站相关视频：只在模型判断「学生在问不懂的知识点」时出现；点卡片在 App 内直接播放
                msg.biliKeyword?.let { kw ->
                    Spacer(Modifier.height(6.dp))
                    BilibiliVideoSuggest(kw, modifier = Modifier.padding(end = 8.dp), onLoaded = onBiliLoaded)
                }
            }
        }
    }
}

/** 流式回答草稿气泡（思考中显示占位，吐字后逐段增长）。[showAvatar] 同 ChatMessageItem 的 weui 省略规则。 */
@Composable
internal fun ChatStreamingBubble(text: String, backdrop: LayerBackdrop, thinkingText: String = "小悟正在思考…", showAvatar: Boolean = true) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        if (showAvatar) {
            ChatAiAvatar()
            Spacer(Modifier.width(8.dp))
        } else {
            Spacer(Modifier.width(40.dp))
        }
        ChatAiBubble(
            AiChatMsg(text.ifEmpty { thinkingText }, isUser = false, id = -1L, ts = nowMs()),
            backdrop, reportBounds = false, onBounds = {}, onLongPress = {},
        )
    }
}

/** 长按菜单（复制 / 引用 / 分享）。放在页面根 Box 的最后，[rootOrigin] 是该根 Box 的窗口原点。 */
@Composable
internal fun ChatBubbleMenu(menu: ChatMenuState, rootOrigin: Offset, onQuote: (String) -> Unit) {
    val active = menu.msg ?: return
    val snackbar = LocalKewuSnackbar.current
    val clipboard = LocalClipboardManager.current
    val relRect = menu.anchor?.let { r ->
        Rect(r.left - rootOrigin.x, r.top - rootOrigin.y, r.right - rootOrigin.x, r.bottom - rootOrigin.y)
    }
    LiquidGlassActionMenu(
        visible = true,
        anchor = if (active.isUser) GlassMenuAnchor.TopEnd else GlassMenuAnchor.TopStart,
        anchorRect = relRect,
        actions = listOf(
            GlassMenuAction("复制", MenuGlyphKind.Copy) {
                clipboard.setText(AnnotatedString(active.displayText))
                snackbar.toast("已复制")
            },
            GlassMenuAction("引用", MenuGlyphKind.Quote) { onQuote(active.displayText) },
            GlassMenuAction("分享", MenuGlyphKind.Share) { shareText(active.displayText) },
        ),
        onDismiss = { menu.msg = null },
    )
}

/**
 * 液态玻璃输入栏（助教页同款）：引用预览条 + 玻璃胶囊（可选左右小钮）+ 绿芯发送钮。
 * 入场凝结动画（上浮 + blur / tint 插值）；底部留白：无键盘 [restingBottom]，键盘弹起 [ChatImeGap]。
 */
@Composable
internal fun ChatInputDock(
    backdrop: LayerBackdrop,
    input: String,
    onInput: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "问点什么…",
    sendEnabled: Boolean = true,
    quote: String? = null,
    onCancelQuote: () -> Unit = {},
    restingBottom: Dp = ChatDockRestingBottom,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** 待发图片（本地路径）：显示在输入栏上方，可单独发送。 */
    stagedImage: String? = null,
    onRemoveImage: () -> Unit = {},
    // ── U4：mtjsoft/InputView 1:1 复刻（15 个 attrs 见 InputViewConfig，4 个回调见下） ──
    config: InputViewConfig = InputViewConfig(),
    /** setFuncationData(FunctionEntity) */
    functionItems: List<InputViewFunctionItem> = defaultInputViewFunctions(),
    /** setFuncationClickListener.onItemClick(view, position) */
    onFunctionClick: (Int) -> Unit = {},
    /** setVoiceOverListener：onStart / onOver(按住说话) 与 noPermission */
    onVoiceStart: () -> Unit = {},
    onVoiceStop: (cancelled: Boolean) -> Unit = {},
    onVoiceNoPermission: (String) -> Unit = {},
    /** 内置 / 按住说话面板开关；false = 只换微信视觉，面板仍由页面自己管 */
    useBuiltinPanels: Boolean = true,
    /** V3：+ / 录音面板（含进退场动画）渲染在输入框下方 */
    panelBelow: (@Composable () -> Unit)? = null,
) {
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    var enter by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(120); enter = true }
    val dockY by animateDpAsState(if (enter) 0.dp else 84.dp, spring(dampingRatio = 0.52f, stiffness = 330f), label = "dockY")
    // ★ 临界阻尼不过冲：欠阻尼从 110 收到 8 会冲成负数 → Padding must be non-negative 闪退（2026-10-26 小米）
    val bottomPad by animateDpAsState(
        if (imeVisible) ChatImeGap else restingBottom,
        spring(dampingRatio = 1f, stiffness = 420f),
        label = "dockBottomPad",
    )
    val canSend = sendEnabled && (input.isNotBlank() || quote != null || stagedImage != null)
    var voiceMode by remember { mutableStateOf(false) }

    ChatInputView(
        input = input,
        onInput = onInput,
        // V2：发送钮常驻，空输入也让各页面 send() 自己判断（不再由这里挡住导致「点了没反应」）
        onSend = { if (sendEnabled) onSend() },
        config = config,
        modifier = modifier.offset(y = dockY), // placement 位移（采样者安全）
        placeholder = placeholder,
        sendEnabled = sendEnabled,
        hasContent = canSend,
        voiceMode = voiceMode,
        onVoiceModeChange = { voiceMode = it },
        functionItems = functionItems,
        onFunctionClick = onFunctionClick,
        onVoiceStart = onVoiceStart,
        onVoiceStop = onVoiceStop,
        onVoiceNoPermission = onVoiceNoPermission,
        useBuiltinPanels = useBuiltinPanels,
        leading = leading,
        trailing = trailing,
        above = {
            AnimatedVisibility(
                visible = quote != null,
                // 2026-11-19 动画专项：与旁边图片条统一 Q 弹手感（原来纯 tween 手感割裂）。
                enter = fadeIn(KewuSpring.swift<Float>()) + slideInVertically(KewuSpring.pop<androidx.compose.ui.unit.IntOffset>()) { -it / 2 },
                exit = fadeOut(tween(110)) + slideOutVertically(KewuSpring.swift<androidx.compose.ui.unit.IntOffset>()) { -it / 2 },
            ) {
                // 退场动画期间 quote 已置空，仍显示最后一条引用
                var last by remember { mutableStateOf("") }
                if (quote != null) last = quote
                Box(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 6.dp)) { QuotePreviewBar(text = last) { onCancelQuote() } }
            }
            AnimatedVisibility(
                visible = stagedImage != null,
                enter = fadeIn(tween(160)) + expandVertically(spring(dampingRatio = 0.8f, stiffness = 420f)) +
                    androidx.compose.animation.scaleIn(spring(dampingRatio = 0.6f, stiffness = 420f), initialScale = 0.9f),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(160)),
            ) {
                var last by remember { mutableStateOf("") }
                if (stagedImage != null) last = stagedImage
                Box(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 6.dp)) { ChatStagedImageBar(last, onRemoveImage) }
            }
        },
        below = panelBelow,
        bottomPad = bottomPad.coerceAtLeast(0.dp),
    )
}

/**
 * 整页 AI 对话（统一外观）：页面底色采样层 + 顶栏 + 消息列（贴底跟随）+ 快捷提问 + 液态玻璃输入栏 +
 * 长按菜单 + 应用内视频播放层。调用方只管消息与发送逻辑。
 *
 * @param messages 已完成的消息（含欢迎语）
 * @param streamText 正在流式生成的回答；null = 当前没有在回答
 * @param onSend 发送（正文, 引用原文或 null）；调用方负责把用户消息加进 [messages] 并发起请求
 * @param header 消息列顶部的说明卡等（可空）
 * @param chips 输入栏上方的快捷提问（可空）
 */
@Composable
internal fun KewuAiChatScreen(
    title: String,
    onBack: () -> Unit,
    messages: List<AiChatMsg>,
    streamText: String?,
    onSend: (text: String, quote: String?) -> Unit,
    placeholder: String = "问点什么…",
    thinkingText: String = "小悟正在思考…",
    restingBottom: Dp = ChatDockRestingBottom,
    header: (@Composable () -> Unit)? = null,
    chips: (@Composable RowScope.() -> Unit)? = null,
    /** ★ B1（2026-11-05）：请求已发出但还没吐字的「忙碌」态——页面用它在不显示思考气泡的前提下禁发，防连发。 */
    pending: Boolean = false,
) {
    val cs = COUITheme.colorScheme
    val backdrop = rememberGlassBackdrop()
    val listState = rememberLazyListState()
    val menu = rememberChatMenuState()
    // U2：统一对话页也装 SelectTextHelper 复刻的文字选择（长按自由选 / 双击全屏查看）
    val textSelect = remember { ChatTextSelectState() }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var input by remember { mutableStateOf("") }
    var quote by remember { mutableStateOf<String?>(null) }
    val busy = streamText != null || pending

    BackHandler { onBack() }
    ChatAutoScroll(listState, Triple(messages.lastOrNull()?.id ?: 0L, messages.size, streamText?.length?.div(40) ?: -1))

    fun send() {
        val t = input.trim()
        if ((t.isEmpty() && quote == null) || busy) return
        haptic(HapticKind.Light)
        val q = quote
        input = ""
        quote = null
        onSend(t, q)
    }

    // ── 演示导演（2026-12-10）：学生端助教页逐字打字 + 自动发送（M2-03） ──
    LaunchedEffect(Unit) {
        com.kewu.app.DemoBus.typing.collect { req ->
            if (req.target == "chat" || req.target.isBlank() || req.target == "assistant" || req.target == "student") {
                input = ""
                val stepMs = (1000L / req.cps).coerceIn(16L, 1000L)
                for (ch in req.text) { input += ch; delay(stepMs) }
            }
        }
    }
    LaunchedEffect(Unit) {
        com.kewu.app.DemoBus.actions.collect { act ->
            when (act.name) {
                "chat_send", "send" -> send()
                "chat_clear" -> { input = ""; quote = null }
            }
        }
    }

    Box(Modifier.fillMaxSize().onGloballyPositioned { rootOrigin = it.positionInWindow() }) {
        Box(Modifier.matchParentSize().layerBackdrop(backdrop).background(cs.surface))
        Column(Modifier.fillMaxSize()) {
            HubTopBar(title, onBack)
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (header != null) item(key = "chat-header") { header() }
                messages.distinctBy { it.id }.forEach { m ->
                    item(key = m.id, contentType = m.isUser) {
                        // 气泡是玻璃采样者：只做位移动画，不做淡入淡出（祖先禁 alpha）
                        Box(Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)) {
                            ChatMessageItem(m, backdrop, menu, selectFor = textSelect)
                        }
                    }
                }
                if (streamText != null) {
                    item(key = "ai-streaming") {
                        Box(Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)) {
                            ChatStreamingBubble(streamText, backdrop, thinkingText)
                        }
                    }
                }
            }
            if (chips != null) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = chips,
                )
            }
            ChatInputDock(
                backdrop = backdrop,
                input = input,
                onInput = { input = it },
                onSend = { send() },
                placeholder = placeholder,
                sendEnabled = !busy,
                quote = quote,
                onCancelQuote = { quote = null },
                restingBottom = restingBottom,
                // 统一对话页没有相册/拍照/语音链路：只启用 InputView 视觉 + 8 列表情面板
                useBuiltinPanels = false,
            )
            Spacer(Modifier.height(6.dp))
        }
        ChatBubbleMenu(menu, rootOrigin) { quote = it }
        // U2：深色网格选择弹窗 + 双击全屏查看层，挂根盒最后一层
        val clipboardSel = LocalClipboardManager.current
        ChatSelectToolbar(
            state = textSelect,
            rootOrigin = rootOrigin,
            onCopy = { t -> clipboardSel.setText(AnnotatedString(t)) },
            onShare = { t -> shareText(t) },
            onQuote = { t -> quote = t },
        )
    }
}

/** 新消息 id（进程内单调递增，供 LazyColumn key 用）。 */
internal fun newChatId(): Long = com.kewu.app.ChatHistory.nextId()

/**
 * 页内全屏层的统一进出场（2026-11-02 用户：切页面 / 点控件都要有足够的动画过渡）：
 * 从右侧滑入、向右滑出（与下钻页同方向）。层里有液态玻璃采样者，所以只做位移不做淡入淡出。
 * [value] 非空即显示；退场动画期间仍用最后一个值渲染。
 */
@Composable
internal fun <T : Any> SlideOverlay(value: T?, content: @Composable (T) -> Unit) {
    var last by remember { mutableStateOf(value) }
    if (value != null) last = value
    AnimatedVisibility(
        visible = value != null,
        enter = slideInHorizontally(KewuSpring.pop<androidx.compose.ui.unit.IntOffset>()) { it },
        exit = slideOutHorizontally(KewuSpring.glide<androidx.compose.ui.unit.IntOffset>()) { it },
    ) {
        last?.let { content(it) }
    }
}
