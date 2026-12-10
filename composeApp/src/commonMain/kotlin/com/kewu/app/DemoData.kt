package com.kewu.app
import kotlin.concurrent.Volatile

import kotlin.random.Random

/**
 * 演示数据覆盖层（2026-12-10）。
 *
 * 演示模式下，KewuApi 的关键 GET 方法在开头检查 [DemoOverride]，若对应字段非空就直接返回伪造数据，
 * 页面完全无感知——看到的是**真实 App 界面**，只是数据来自这里。这样做到「以假乱真」：
 * 一个班 40+ 人、重点展示其中一个，但列表里其它同学真实存在、有分数有用时。
 *
 * 数据在 [apply] 里按数据集名构造；指令 `{"op":"seed","name":"class40"}` 触发。
 */
object DemoOverride {
    @Volatile var enabled = false

    var courses: List<CourseInfo>? = null
    var teacherOverview: TeacherOverview? = null
    var assignments: List<AssignmentInfo>? = null
    val assignmentsById = mutableMapOf<String, AssignmentInfo>()
    val submissionsByAssignment = mutableMapOf<String, List<SubmissionInfo>>()
    var teacherConsole: TeacherConsole? = null
    var attendanceStats: AttendanceStats? = null
    var attendanceRecords: List<AttendanceRecord>? = null
    var attendanceRealtime: AttendanceRealtime? = null
    var classRecordings: List<ClassRecordingInfo>? = null
    var sessionRecordings: List<SessionRecordingInfo>? = null
    var recordingDevices: List<RecordingDevice>? = null
    var classContacts: List<StudentContact>? = null
    var classStudents: List<ClassStudent>? = null

    fun clear() {
        enabled = false
        courses = null
        teacherOverview = null
        assignments = null
        assignmentsById.clear()
        submissionsByAssignment.clear()
        teacherConsole = null
        attendanceStats = null
        attendanceRecords = null
        attendanceRealtime = null
        classRecordings = null
        sessionRecordings = null
        recordingDevices = null
        classContacts = null
        classStudents = null
    }
}

object DemoData {

    // 演示用姓名池（40+ 人，真实中文姓名，避免"学生1"这种假感）
    private val NAMES = listOf(
        "刘汝超", "陈家豪", "张子祺", "应文麒", "李欣怡", "王思远", "赵一鸣", "孙悦",
        "周子涵", "吴佳怡", "郑浩宇", "黄雨桐", "徐嘉宁", "何俊杰", "郭欣妍", "马天宇",
        "罗诗涵", "梁志强", "宋依依", "谢明轩", "唐可欣", "韩子墨", "冯乐瑶", "邓宇轩",
        "曹阳", "彭思琪", "曾俊熙", "肖雅静", "田浩", "董欣悦", "袁智能", "潘玮柏",
        "于晓彤", "蒋昱辰", "蔡文姬", "余子谦", "杜若溪", "叶清扬", "程一诺", "苏婉清",
        "魏子轩", "吕思睿", "丁嘉言", "任芷晴", "沈奕辰", "姚雨萱", "卢俊豪", "姜欣玥",
    )

    private fun studentNo(i: Int): String {
        val n = (i + 1).toString().padStart(3, '0')
        return "2026055$n"
    }

    /** 指令 seed 入口。 */
    fun apply(name: String) {
        DemoOverride.enabled = true
        when (name.lowercase()) {
            "class40", "class", "班" -> seedClass(48)
            "grading", "批阅" -> seedGrading()
            "attendance", "签到" -> seedAttendance()
            "recording", "录音" -> seedRecording()
            "recording_live", "转写中" -> seedRecordingTranscribing()
            "recording_radar", "雷达" -> seedRecordingRadar()
            "clear", "清空" -> DemoOverride.clear()
            else -> seedClass(48) // 默认造一个大班级
        }
    }

    /** 造 48 人班级 + 通讯录 + 课程 + 教师控制台概览。 */
    private fun seedClass(total: Int) {
        val courseId = "demo-cs-intro"
        val className = "计算机科学与技术5班"
        val courseName = "计算机科学导论"

        val students = NAMES.take(total).mapIndexed { i, n ->
            ClassStudent(studentId = "demo-uid-$i", name = n, studentNo = studentNo(i))
        }
        DemoOverride.classStudents = students
        DemoOverride.classContacts = students.mapIndexed { i, s ->
            StudentContact(
                userId = s.studentId, studentNo = s.studentNo, name = s.name,
                school = "重庆对外经贸学院",
                phone = "13${(100000000L + i * 7919L).toString().takeLast(9)}",
                email = "${studentNo(i)}@stu.cqct.edu.cn",
            )
        }
        DemoOverride.courses = listOf(
            CourseInfo(courseId, courseName, "计算机科学专业核心课", "黎伯刚"),
            CourseInfo("demo-cpp", "高级语言程序设计", "C/C++ 程序设计", "黎伯刚"),
            CourseInfo("demo-pe", "体育I（篮球）", "公共体育课", "陈飞"),
        )
        DemoOverride.teacherOverview = TeacherOverview(
            teacherId = "demo-teacher", teacherName = "黎伯刚",
            classCount = 2, studentCount = total, courseCount = 3,
            classes = listOf(
                ClassRoomInfo("demo-class-1", className, courseId, courseName, "黎伯刚", "2026-2027 第一学期", "ABC123", total, "2026-09-01"),
                ClassRoomInfo("demo-class-2", "软件工程6班", "demo-cpp", "高级语言程序设计", "黎伯刚", "2026-2027 第一学期", "XYZ789", 41, "2026-09-01"),
            ),
        )
        DemoOverride.teacherConsole = TeacherConsole(
            teacherId = "demo-teacher", teacherName = "黎伯刚", date = "2026-12-10",
            todayCourses = listOf(
                TeacherTodayCourse(
                    courseId = courseId, courseName = courseName,
                    classId = "demo-class-1", className = className,
                    studentCount = total, state = "OFF",
                    startedAt = "", todayCheckRate = null,
                ),
            ),
            pendingReview = 1, hasPending = true, todayCheckRate = 0.0,
            todaySessionCount = 1, checkedToday = 0, expectedToday = total,
        )
    }

    /** 造批阅场景：一份作业 + 48 份提交（重点学生排第一，其余真实分布）。 */
    private fun seedGrading() {
        seedClass(48)
        val courseId = "demo-cs-intro"
        val aId = "demo-assignment-1"
        val questions = listOf(
            Question("q1", QuestionType.SINGLE_CHOICE, "下列关于数组的说法，正确的是？", listOf("数组长度可变", "数组下标从0开始", "数组不能存字符"), "数组下标从0开始", 20, "数组基础"),
            Question("q2", QuestionType.FILL_BLANK, "C 语言中字符串以什么字符结尾？", emptyList(), "'\\0'", 30, "字符串结尾符"),
        )
        val a = AssignmentInfo(
            id = aId, courseId = courseId, title = "数组与字符串章节练习",
            description = "考察数组下标、字符串结尾符等基础知识点",
            deadline = "2026-12-12 23:59", totalScore = 100,
            knowledgePoints = listOf("数组基础", "字符串处理"),
            publisher = "黎伯刚", createdAt = "2026-12-08 10:00",
            questions = questions,
        )
        DemoOverride.assignmentsById[aId] = a
        DemoOverride.assignments = listOf(a)

        val rng = Random(20261210)
        val subs = NAMES.take(48).mapIndexed { i, n ->
            val judged = i > 3 // 前 4 份待批阅，其余已批
            val acc = 0.45 + rng.nextDouble() * 0.5
            SubmissionInfo(
                id = "demo-sub-$i", assignmentId = aId,
                studentId = "demo-uid-$i", studentName = n,
                content = "", version = 1,
                submittedAt = "2026-12-10 1${(i % 9) + 0}:${(i * 7 % 60).toString().padStart(2, '0')}",
                status = if (judged) "REVIEWED" else "PENDING",
                score = if (judged) (acc * 100).toInt().toDouble() else null,
                comment = if (judged) "基础扎实，注意数组越界检查。" else null,
                reviewer = if (judged) "黎伯刚" else null,
                reviewedAt = if (judged) "2026-12-10 18:00" else null,
                history = emptyList(),
                ai = AiSuggestion(
                    suggestedScore = 82.0, confidence = 0.91,
                    hitKnowledgePoints = listOf("数组基础"), missedKnowledgePoints = listOf("字符串处理"),
                    reasons = listOf(AiReason("字符串结尾符", "未答出 '\\0'，建议复习", 30.0)),
                    riskLevel = "low", summary = "第2题字符串结尾符未掌握，其余正确。",
                    objectiveScore = 20.0, objectiveFullScore = 20.0,
                ),
                durationSec = 180 + rng.nextInt(600),
                aiHelp = if (i == 0) mapOf("q2" to 2) else emptyMap(),
            )
        }
        DemoOverride.submissionsByAssignment[aId] = subs
    }

    /** 造签到场景：48 人应到，已签 45，缺勤 3（重点展示缺勤名单）。 */
    private fun seedAttendance() {
        seedClass(48)
        val sid = "demo-session-1"
        val absent = setOf(3, 16, 29) // 张子祺、郭欣妍、潘玮柏
        val records = NAMES.take(48).mapIndexed { i, n ->
            AttendanceRecord(
                id = "demo-att-$i", sessionId = sid,
                studentId = "demo-uid-$i", studentName = n,
                checkedInAt = "2026-12-10 08:${(i % 60).toString().padStart(2, '0')}",
                status = if (i in absent) "ABSENT" else if (i % 11 == 0) "LATE" else "NORMAL",
                method = if (i % 3 == 0) "QR" else "CODE", answer = null,
                secondsAfterStart = (i * 7L) % 600, distanceMeters = null, deviceId = null,
                riskScore = 0, riskReasons = emptyList(),
            )
        }.filter { it.status != "ABSENT" }
        DemoOverride.attendanceRecords = records
        DemoOverride.attendanceStats = AttendanceStats(
            expected = 48, checked = 45, late = 4, absent = 3,
            checkRate = 45.0 / 48, avgSeconds = 132.0,
        )
        DemoOverride.attendanceRealtime = AttendanceRealtime(
            expected = 48, checked = 45, checkRate = 45.0 / 48, elapsedSeconds = 600,
            latest = records.takeLast(8).map {
                AttendanceRealtimeItem(it.studentName, it.secondsAfterStart, it.status)
            },
        )
    }

    /** 造录音场景：48 人专注状态——认真 40、开小差 5、聊天 3，标签逐个浮现。 */
    private fun seedRecording() {
        seedClass(48)
        val sessionId = "demo-cs-intro-20261210"
        DemoOverride.classRecordings = listOf(
            ClassRecordingInfo(
                sessionId = sessionId, courseId = "demo-cs-intro",
                primaryRecordingId = "demo-rec-primary", primaryUrl = "",
                strategy = "teacher_preferred", candidateCount = 48,
                endReason = "BELL", decidedAt = "2026-12-10 09:40:12",
                transcriptStatus = "DONE", durationSec = 5900,
                teacherId = "demo-teacher", teacherName = "黎伯刚",
                transcript = "今天我们讲数组和字符串……", summary = "本节讲解数组下标与字符串结尾符。",
                stage = "完成", progress = 100,
            ),
        )
        val rng = Random(77)
        DemoOverride.sessionRecordings = NAMES.take(48).mapIndexed { i, n ->
            val verdict = when {
                i % 16 == 5 -> "疑似聊天"
                i % 9 == 4 -> "疑似开小差"
                else -> "认真"
            }
            SessionRecordingInfo(
                recordingId = "demo-srec-$i",
                role = if (i == 0) "teacher" else "student",
                username = "demo-uid-$i", name = n, url = "",
                durationSec = (3000 + rng.nextInt(2800)),
                createdAt = "2026-12-10 08:00",
                transcriptStatus = "DONE", focusVerdict = verdict,
                focusEvidence = if (verdict == "认真") "全程专注，无异常片段" else "检测到 ${i % 3 + 1} 段异常活跃",
                focusConfidence = 70 + rng.nextInt(28),
                focusStartSec = if (verdict != "认真") (i * 37 % 3000) else null,
                focusEndSec = if (verdict != "认真") (i * 37 % 3000 + 45) else null,
            )
        }
    }

    /**
     * M2-01：下课铃 → 录音结束 → 状态变「转写中」。
     * 造一节课，transcriptStatus=TRANSCRIBING，stage 显示「转写中 2/5」+ 进度条，
     * 录制端 seed 后打开录音管理页即可拍到「转写中」状态。
     */
    private fun seedRecordingTranscribing() {
        seedClass(48)
        val sessionId = "demo-cs-intro-20261210"
        DemoOverride.classRecordings = listOf(
            ClassRecordingInfo(
                sessionId = sessionId, courseId = "demo-cs-intro",
                primaryRecordingId = "demo-rec-primary", primaryUrl = "",
                strategy = "teacher_preferred", candidateCount = 48, endReason = "BELL",
                decidedAt = "2026-12-10 09:40:12",
                transcriptStatus = "TRANSCRIBING", stage = "转写中 2/5", progress = 40,
                durationSec = 5900, teacherId = "demo-teacher", teacherName = "黎伯刚",
                transcript = "", summary = "",
            ),
        )
        // 专注标签尚未生成，详情页显示「未分析」占位（M2-01 只要转写中状态）
        DemoOverride.sessionRecordings = NAMES.take(48).mapIndexed { i, n ->
            SessionRecordingInfo(
                recordingId = "demo-srec-$i", role = if (i == 0) "teacher" else "student",
                username = "demo-uid-$i", name = n, url = "", durationSec = 3200,
                createdAt = "2026-12-10 08:00", transcriptStatus = "TRANSCRIBING",
                focusVerdict = null, focusEvidence = null, focusConfidence = null,
            )
        }
    }

    /**
     * M2-05：录音光点雷达 + 学生专注标签逐个浮现。
     * 造 47 台同堂正在录音的设备（学生 45 + 老师 1 + 屏幕 1），雷达按 deviceId 哈希分散成光点；
     * 同时造好专注结论，供 SessionDetail 的专注标签 riseEnter 逐个浮现。
     */
    private fun seedRecordingRadar() {
        seedClass(48)
        val grades = listOf("认真", "疑似开小差", "疑似聊天")
        val devices = NAMES.take(47).mapIndexed { i, n ->
            val role = if (i == 0) "teacher" else "student"
            val type = if (i == 46) "screen" else "mic"
            RecordingDevice(
                deviceId = "demo-dev-$i", type = type, status = "recording",
                qualityScore = 80 + (i * 7 % 20), name = n, role = role,
                elapsedSec = 120 + (i * 13 % 600),
            )
        }
        DemoOverride.recordingDevices = devices
        val rng = Random(20261210)
        DemoOverride.sessionRecordings = NAMES.take(48).mapIndexed { i, n ->
            val verdict = when {
                i % 16 == 5 -> grades[2]
                i % 9 == 4 -> grades[1]
                else -> grades[0]
            }
            SessionRecordingInfo(
                recordingId = "demo-srec-$i", role = if (i == 0) "teacher" else "student",
                username = "demo-uid-$i", name = n, url = "", durationSec = 3000 + rng.nextInt(2800),
                createdAt = "2026-12-10 08:00", transcriptStatus = "DONE", focusVerdict = verdict,
                focusEvidence = if (verdict == "认真") "全程专注，无异常片段" else "检测到 ${i % 3 + 1} 段异常活跃",
                focusConfidence = 70 + rng.nextInt(28),
                focusStartSec = if (verdict != "认真") (i * 37 % 3000) else null,
                focusEndSec = if (verdict != "认真") (i * 37 % 3000 + 45) else null,
            )
        }
        DemoOverride.classRecordings = listOf(
            ClassRecordingInfo(
                sessionId = "demo-cs-intro-20261210", courseId = "demo-cs-intro",
                primaryRecordingId = "demo-rec-primary", primaryUrl = "",
                strategy = "teacher_preferred", candidateCount = 47, endReason = "BELL",
                decidedAt = "2026-12-10 09:40:12",
                transcriptStatus = "DONE", stage = "完成", progress = 100,
                durationSec = 5900, teacherId = "demo-teacher", teacherName = "黎伯刚",
                transcript = "今天我们讲数组和字符串……", summary = "本节讲解数组下标与字符串结尾符。",
            ),
        )
    }
}
