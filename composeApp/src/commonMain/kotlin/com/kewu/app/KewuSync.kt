package com.kewu.app

/**
 * 跨平台同步注解（2026-12-10）。
 *
 * Kotlin 的 `kotlin.jvm.Synchronized` 只在 JVM 可用，iOS/Native 编译会报 Unresolved。
 * 这里用 expect/actual 提供跨平台别名：JVM 映射到真正的方法级 synchronized，
 * Native 上为空注解（iOS UI 单线程，这些计数器实际无并发竞争）。
 */
expect annotation class KewuSynchronized()
