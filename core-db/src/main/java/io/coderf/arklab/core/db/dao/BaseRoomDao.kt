package io.coderf.arklab.core.db.dao

import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteQuery
import io.coderf.arklab.common.bean.BaseDaoBean
import io.coderf.arklab.core.db.RoomLog
/**
 * Room DAO 通用基类：封装 CRUD、动态条件查询、同步查询与协程 suspend 查询。
 *
 * ## 快速接入
 * ```kotlin
 * abstract class YourDao : YourDaoRawQueryBridge() {
 *     override fun getTableName() = "YourEntity"  // 与 @Entity(tableName) 一致
 * }
 * ```
 * ```java
 * public abstract class PersonDao extends PersonDaoRawQueryBridge {
 *     @Override public String getTableName() { return "Person"; }
 * }
 * ```
 * ## RawQuery 观察实体（二选一）
 * 1. **推荐**：[@RoomObservedEntity][io.coderf.arklab.core.db.annotation.RoomObservedEntity] +
 *    `extends XxxDaoRawQueryBridge`（KSP 自动生成 observedEntities 正确的方法）；
 * 2. **兼容老项目**：`extends BaseRoomDao<T>()` 并手动 override 底部 `do*` 方法
 *    （含 [doCount]、[doExecute]）。
 * ## 上层配合
 * - **协程**：继承 [io.coderf.arklab.core.db.RoomDataRepository]（Room 原生 suspend，无 blocking 桥接）；
 *
 * ## 主键策略
 * 推荐业务侧使用客户端 UUID / 业务主键（如 [io.coderf.arklab.common.bean.AttachmentBean.mobileId]），
 * 插入前赋值即可，无需依赖 `@Insert` 返回 rowId。
 *
 * @Dao
 * @RoomObservedEntity(YourEntity::class)  // 推荐：KSP 生成 XxxDaoRawQueryBridge
 * @Dao
 * @RoomObservedEntity(Person.class)
 * @param T 表实体类型
 * @see RoomSqlHelper
 * @see io.coderf.arklab.core.db.annotation.RoomObservedEntity
 * @see io.coderf.arklab.core.db.RoomDataRepository
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/10/28
 */
abstract class BaseRoomDao<T : Any> {

    /**
     * 当前 DAO 操作的表名。
     * 必须与 `@Entity(tableName = "...")` 一致；未指定 tableName 时一般为类名。
     * 仅允许字母、数字、下划线（与 [RoomSqlHelper.requireIdentifier] 一致）。
     */
    abstract fun getTableName(): String

    // ==================== Room 标准同步 / suspend CRUD ====================

    /** 插入单条；冲突策略 ABORT */
    /** 批量插入 */
    /** 批量插入（同步，返回 Room 生成实现） */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    @Transaction
    abstract fun insertOnly(list: List<T>)

    /**
     * 插入或替换单条（冲突时 REPLACE）。
     * 与 [insert] 并存，默认插入仍为 ABORT。
     */
    /** 批量插入或替换（冲突时 REPLACE） */
    /** 批量插入或替换（同步） */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    @Transaction
    abstract fun upsertOnly(list: List<T>)

    /** 按主键删除单条 */
    /** 按主键删除单条（同步，影响行数） */
    @Delete
    @Transaction
    abstract fun deleteOnly(obj: T): Int?

    /** 按主键批量删除（同步） */
    @Delete
    @Transaction
    abstract fun deleteOnly(list: List<T>): Int?

    /** 按主键更新单条 */
    /** 按主键批量更新 */
    /** 批量更新（同步，影响行数） */
    @Update
    @Transaction
    abstract fun updateOnly(obj: List<T>): Int?

    // ==================== Room 标准 CRUD（协程 suspend，Room 原生调度） ====================

    /** 插入单条（suspend）；冲突策略 ABORT */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    @Transaction
    abstract suspend fun insertSuspend(obj: T)

    /** 批量插入（suspend） */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    @Transaction
    abstract suspend fun insertSuspend(list: List<T>)

    /** 插入或替换单条（suspend，冲突 REPLACE） */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    @Transaction
    abstract suspend fun upsertSuspend(obj: T)

    /** 批量插入或替换（suspend） */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    @Transaction
    abstract suspend fun upsertSuspend(list: List<T>)

    /** 按主键删除单条（suspend） */
    @Delete
    @Transaction
    abstract suspend fun deleteSuspend(obj: T)

    /** 按主键更新单条（suspend） */
    @Update
    @Transaction
    abstract suspend fun updateSuspend(obj: T)

    /** 按主键批量更新（suspend） */
    @Update
    @Transaction
    abstract suspend fun updateSuspend(obj: List<T>)

    // ==================== 动态删除（返回影响行数，推荐） ====================

    /**
     * 删除全表，返回影响行数（同步）。
     */
    fun deleteAllRows(): Int {
        val query = RoomSqlHelper.delete(getTableName())
        logSql(query)
        return doExecute(query)
    }

    /**
     * 按单列等值删除，返回影响行数（同步）。
     */
    fun deleteByParamsRows(column: String, value: Any): Int {
        RoomSqlHelper.requireIdentifier(column)
        val query = RoomSqlHelper.delete(getTableName(), " WHERE $column = ?", arrayOf(value))
        logSql(query)
        return doExecute(query)
    }

    /**
     * 按多列等值 / IN 条件 AND 删除，返回影响行数（同步）。
     * value 为 Collection 时生成 `IN (...)`。
     */
    fun deleteByParamsRows(params: Map<String, Any>?): Int {
        val safeParams = params ?: emptyMap()
        val (where, args) = RoomSqlHelper.buildWhereClause(safeParams)
        val query = RoomSqlHelper.delete(getTableName(), where, args)
        logSql(query)
        return doExecute(query)
    }

    /** 删除全表（suspend），返回影响行数 */
    suspend fun deleteAllRowsSuspend(): Int {
        val query = RoomSqlHelper.delete(getTableName())
        logSql(query)
        return doExecuteSuspend(query)
    }

    /** 按单列等值删除（suspend），返回影响行数 */
    suspend fun deleteByParamsRowsSuspend(column: String, value: Any): Int {
        RoomSqlHelper.requireIdentifier(column)
        val query = RoomSqlHelper.delete(getTableName(), " WHERE $column = ?", arrayOf(value))
        logSql(query)
        return doExecuteSuspend(query)
    }

    /** 按多条件删除（suspend），返回影响行数 */
    suspend fun deleteByParamsRowsSuspend(params: Map<String, Any>?): Int {
        val safeParams = params ?: emptyMap()
        val (where, args) = RoomSqlHelper.buildWhereClause(safeParams)
        val query = RoomSqlHelper.delete(getTableName(), where, args)
        logSql(query)
        return doExecuteSuspend(query)
    }

    // ==================== count / exists ====================

    /** 全表行数（同步） */
    fun countAll(): Long {
        val query = RoomSqlHelper.count(getTableName())
        logSql(query)
        return doCount(query)
    }

    /**
     * 按条件统计行数（同步）。
     * value 为 Collection 时支持 `IN`。
     */
    fun count(params: Map<String, Any>?): Long {
        val safeParams = params ?: emptyMap()
        val (where, args) = RoomSqlHelper.buildWhereClause(safeParams)
        val query = RoomSqlHelper.count(getTableName(), where, args)
        logSql(query)
        return doCount(query)
    }

    /** 全表是否有数据 */
    fun existsAny(): Boolean = countAll() > 0

    /** 按条件是否存在记录 */
    fun exists(params: Map<String, Any>): Boolean = count(params) > 0

    /** 按主键列是否存在 */
    fun existsById(primaryKey: String, id: Any): Boolean {
        RoomSqlHelper.requireIdentifier(primaryKey)
        return exists(mapOf(primaryKey to id))
    }

    /** 全表行数（suspend） */
    suspend fun countAllSuspend(): Long {
        val query = RoomSqlHelper.count(getTableName())
        logSql(query)
        return doCountSuspend(query)
    }

    /** 按条件统计行数（suspend） */
    suspend fun countSuspend(params: Map<String, Any>): Long {
        val (where, args) = RoomSqlHelper.buildWhereClause(params)
        val query = RoomSqlHelper.count(getTableName(), where, args)
        logSql(query)
        return doCountSuspend(query)
    }

    /** 按条件是否存在（suspend） */
    suspend fun existsSuspend(params: Map<String, Any>): Boolean = countSuspend(params) > 0

    /**
     * 按列 IN 查询列表（同步）。
     *
     * @param column 列名
     * @param values 值集合；空集合返回空列表
     */
    fun findByIn(column: String, values: Collection<*>): List<T> {
        if (values.isEmpty()) return emptyList()
        RoomSqlHelper.requireIdentifier(column)
        val (where, args) = RoomSqlHelper.buildWhereClause(mapOf(column to (values as Any)))
        val query = RoomSqlHelper.query(getTableName(), where, args)
        logSql(query)
        return doQueryList(query)
    }

    // ==================== 动态查询（协程 suspend） ====================

    /** 查询全表（suspend） */
    suspend fun findAllSuspend(): List<T> {
        val query = RoomSqlHelper.query(getTableName())
        logSql(query)
        return doQueryListSuspend(query)
    }

    /** 按列 `id` 查询单条（suspend，Long 主键） */
    suspend fun findInfoByIdSuspend(id: Long): T {
        val query = RoomSqlHelper.selectByColumn(getTableName(), "id", id)
        logSql(query)
        return doFindSuspend(query)
    }

    /** 按列 `id` 查询单条（suspend，String 主键） */
    suspend fun findInfoByIdSuspend(id: String): T {
        val query = RoomSqlHelper.selectByColumn(getTableName(), "id", id)
        logSql(query)
        return doFindSuspend(query)
    }

    /** 按指定主键列查询单条（suspend） */
    suspend fun findInfoByIdSuspend(primaryKey: String, id: Long): T {
        RoomSqlHelper.requireIdentifier(primaryKey)
        val query = RoomSqlHelper.selectByColumn(getTableName(), primaryKey, id)
        logSql(query)
        return doFindSuspend(query)
    }

    /** 按指定主键列查询单条（suspend，String 值） */
    suspend fun findInfoByIdSuspend(primaryKey: String, id: String): T {
        RoomSqlHelper.requireIdentifier(primaryKey)
        val query = RoomSqlHelper.selectByColumn(getTableName(), primaryKey, id)
        logSql(query)
        return doFindSuspend(query)
    }

    /** 按列 IN 查询列表（suspend） */
    suspend fun findByInSuspend(column: String, values: Collection<*>): List<T> {
        if (values.isEmpty()) return emptyList()
        RoomSqlHelper.requireIdentifier(column)
        val (where, args) = RoomSqlHelper.buildWhereClause(mapOf(column to (values as Any)))
        val query = RoomSqlHelper.query(getTableName(), where, args)
        logSql(query)
        return doQueryListSuspend(query)
    }

    /** 同步分页降序（suspend） */
    suspend fun findPageListSuspend(
        params: Map<String, Any>,
        keywordsKey: Set<String>?,
        keywords: String?,
        orderBy: String?,
        limit: Int = 10,
        offset: Int = 0
    ): List<T> = doQueryListSuspend(
        buildPagedSelectQuery(params, keywordsKey, keywords, orderBy, descending = true, limit, offset)
            .also { logSql(it) }
    )

    /** 同步分页降序，无关键字（suspend） */
    suspend fun findPageListSuspend(
        params: Map<String, Any>,
        orderBy: String?,
        limit: Int = 10,
        offset: Int = 0
    ): List<T> = findPageListSuspend(params, null, null, orderBy, limit, offset)

    /** 同步分页升序（suspend） */
    suspend fun findPageListAscSuspend(
        params: Map<String, Any>,
        orderBy: String?,
        limit: Int = 10,
        offset: Int = 0
    ): List<T> = doQueryListSuspend(
        buildPagedSelectQuery(params, null, null, orderBy, descending = false, limit, offset)
            .also { logSql(it) }
    )

    // ==================== 查询构建（子类可复用） ====================

    /**
     * 构建带 ASC/DESC 的分页 SELECT。
     * @param descending true 为 DESC
     */
    protected fun buildPagedSelectQuery(
        params: Map<String, Any>,
        keywordsKey: Set<String>?,
        keywords: String?,
        orderBy: String?,
        descending: Boolean,
        limit: Int,
        offset: Int
    ): SupportSQLiteQuery {
        val (where, whereArgs) = RoomSqlHelper.buildWhereClause(params)
        val (kwClause, kwArgs) = RoomSqlHelper.buildKeywordClause(keywordsKey, keywords)
        val fullWhere = RoomSqlHelper.appendKeywordToWhere(where, kwClause)
        val order = RoomSqlHelper.buildOrderClause(orderBy, descending)
        val allArgs = arrayOf(*whereArgs, *kwArgs)
        return RoomSqlHelper.query(getTableName(), fullWhere, allArgs, order, limit, offset)
    }

    /** 构建分页 SELECT，ORDER BY 不附加 ASC/DESC */
    protected fun buildPagedSelectQueryPlainOrder(
        params: Map<String, Any>,
        keywordsKey: Set<String>?,
        keywords: String?,
        orderBy: String?,
        limit: Int,
        offset: Int
    ): SupportSQLiteQuery {
        val (where, whereArgs) = RoomSqlHelper.buildWhereClause(params)
        val (kwClause, kwArgs) = RoomSqlHelper.buildKeywordClause(keywordsKey, keywords)
        val fullWhere = RoomSqlHelper.appendKeywordToWhere(where, kwClause)
        val order = RoomSqlHelper.buildOrderClausePlain(orderBy)
        val allArgs = arrayOf(*whereArgs, *kwArgs)
        return RoomSqlHelper.query(getTableName(), fullWhere, allArgs, order, limit, offset)
    }

    private fun logSql(query: SupportSQLiteQuery) {
        RoomLog.printSql(getTableName(), query)
    }

    // ==================== RawQuery 执行入口（子类或 KSP Bridge 实现） ====================

    /** 执行 RawQuery，同步返回列表 */
    @RawQuery(observedEntities = [BaseDaoBean::class])
    protected abstract fun doQueryList(query: SupportSQLiteQuery): List<T>

    /**
     * 执行 `SELECT COUNT(*)` 类 RawQuery，返回行数。
     * KSP Bridge 或子类需 override 并绑定正确 observedEntities。
     */
    @RawQuery(observedEntities = [BaseDaoBean::class])
    protected abstract fun doCount(query: SupportSQLiteQuery): Long

    /**
     * 执行 DELETE / 写操作类 RawQuery，返回影响行数。
     * KSP Bridge 或子类需 override 并绑定正确 observedEntities。
     */
    @RawQuery(observedEntities = [BaseDaoBean::class])
    protected abstract fun doExecute(query: SupportSQLiteQuery): Int

    /** 执行 RawQuery，返回单条（suspend） */
    @RawQuery(observedEntities = [BaseDaoBean::class])
    protected abstract suspend fun doFindSuspend(query: SupportSQLiteQuery): T

    /** 执行 RawQuery，返回列表（suspend） */
    @RawQuery(observedEntities = [BaseDaoBean::class])
    protected abstract suspend fun doQueryListSuspend(query: SupportSQLiteQuery): List<T>

    /** 执行 COUNT RawQuery（suspend） */
    @RawQuery(observedEntities = [BaseDaoBean::class])
    protected abstract suspend fun doCountSuspend(query: SupportSQLiteQuery): Long

    /** 执行写操作 RawQuery，返回影响行数（suspend） */
    @RawQuery(observedEntities = [BaseDaoBean::class])
    protected abstract suspend fun doExecuteSuspend(query: SupportSQLiteQuery): Int
}
