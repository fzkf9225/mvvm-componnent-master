package io.coderf.arklab.core.bean

/**
 * Room 本地分页查询参数。
 *
 * 由 ViewModel 持有，创建 [io.coderf.arklab.core.db.RoomPagingSource] /
 * [io.coderf.arklab.common.datasource.RxRoomPagingSource] 时快照传入。
 *
 * ## 通用动态查询能力（仅此范围）
 * - [queryParams]：多列 **AND**；标量 → `col = ?`，[Collection]/数组 → `col IN (...)`，空集合 → `0 = 1`
 * - [keywords] + [keywordsKey]：多列 **OR** 的 `LIKE %kw%`，再与 [queryParams] **AND** 合并
 * - [orderBy]：单列排序名；方向由查询 API（ASC/DESC）决定
 *
 * ## 不在此范围时
 * 范围比较、嵌套 OR、`IS NULL`、联表、子查询等请在业务 Dao 写 `@Query` / `@RawQuery`，
 * 或在 [io.coderf.arklab.core.db.RoomPagingRepository.fetchPage] 中 override，
 * **不要**强行往 [queryParams] 塞无法表达的语义。
 *
 * ## null 约定
 * [queryParams] 的 value 为 null 时视为「不筛选该列」（拼装层会跳过）；
 * 「不筛选」更推荐 **不要 put 该 key**。需要匹配数据库 NULL 请用 Dao `@Query` 写 `IS NULL`。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/16
 */
open class RoomPagingQuery(
    /**
     * 等值 / 精确筛选：列名 → 值，拼入 WHERE（key 须为合法列标识符）。
     * value 为 null 时跳过该条件；空 Collection 生成恒假 `0 = 1`。
     */
    open var queryParams: MutableMap<String, Any?> = mutableMapOf(),
    /** 参与模糊搜索的列名集合；与 [keywords] 一起生成 `col LIKE %kw%`（多列 OR）。null / 空则不加关键字条件。 */
    open var keywordsKey: MutableSet<String>? = null,
    /** 模糊搜索关键字；null / 空时仍可对 [keywordsKey] 列做 `LIKE %%`（通常无实际过滤效果）。 */
    open var keywords: String? = null,
    /** 排序列名；空则由 PagingSource 侧回退默认列（常见为 `id`）。方向由查询 API（ASC/DESC）决定。 */
    open var orderBy: String? = null
) : PagingQuery()
