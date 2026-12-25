package io.coderf.arklab.core.db

/**
 * core-db 模块说明。
 *
 * ## 两套并行栈（互不桥接）
 * - **协程**：本包 [RoomDataRepository] / [BaseRoomRepository] + Dao 的 Room 原生 `*Suspend`
 *
 * 当前模块只提供协程实现。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/10/28
 */
object CoreDb {
    const val MODULE = "core-db"
}
