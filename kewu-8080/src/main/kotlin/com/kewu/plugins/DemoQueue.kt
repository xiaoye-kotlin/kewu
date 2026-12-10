package com.kewu.plugins

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 演示导演指令队列（2026-12-10）。
 *
 * 录制端：POST /api/demo/set  { "id":"run-001", "device":"ios", "steps":[ ... ] }
 * App 端：GET  /api/demo/next?device=ios  → 未执行的 run（含 id/steps），或 { "id":"" }
 *         GET  /api/demo/ack?id=xxx&device=ios  → 标记完成
 *
 * 每个 device 一个 current run；新 set 覆盖旧的。进程内存储，重启即空（演示期够用）。
 */
object DemoQueue {
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Any()

    /** device → 当前 run 的原始 JSON 对象 + 是否已 ack。 */
    private data class Entry(val body: String, val id: String, var acked: Boolean)
    private val queues = mutableMapOf<String, Entry>()

    /** 最近一次 set 的结果（给调试页看）。 */
    @Volatile var lastRaw: String = ""

    fun set(body: String): Boolean = synchronized(lock) {
        lastRaw = body
        val root = try { json.parseToJsonElement(body) as? JsonObject } catch (_: Exception) { null }
            ?: return false
        val id = root["id"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: return false
        // steps 必须存在且为数组
        if (root["steps"] !is kotlinx.serialization.json.JsonArray) return false
        val device = (root["device"] as? kotlinx.serialization.json.JsonPrimitive)?.content
            ?.lowercase() ?: "all"
        // all = 同时投递给三端；否则只给指定设备。desktop 走同一套 commonMain 指令引擎。
        val targets = if (device == "all") listOf("ios", "android", "desktop") else listOf(device)
        targets.forEach { queues[it] = Entry(body, id, false) }
        true
    }

    /** 返回 App 可执行的 run JSON；无待执行返回 {"id":""}。 */
    fun next(device: String): String = synchronized(lock) {
        val e = queues[device] ?: queues["all"]
        if (e == null || e.acked) return "{\"id\":\"\"}"
        e.body
    }

    fun ack(id: String, device: String) {
        synchronized(lock) {
            queues[device]?.let { if (it.id == id) it.acked = true }
            queues["all"]?.let { if (it.id == id) it.acked = true }
        }
    }

    fun clear() = synchronized(lock) { queues.clear() }

    fun status(): String = synchronized(lock) {
        queues.entries.joinToString("\n") { (d, e) -> "device=$d id=${e.id} acked=${e.acked}" }
    }
}
