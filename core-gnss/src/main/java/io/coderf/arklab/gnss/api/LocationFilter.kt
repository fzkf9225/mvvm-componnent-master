package io.coderf.arklab.gnss.api

import android.location.Location
import io.coderf.arklab.gnss.service.Session

/**
 * 自定义点位过滤器：内置过滤链全部通过后按添加顺序执行，任一返回 false 即丢弃。
 * 实现内异常会被捕获并按「放行」处理。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 11:12
 */
fun interface LocationFilter {
    /**
     * @param location 待判定点（WGS84）
     * @param session 当前会话
     * @param config 当前配置
     * @return true 放行，false 丢弃
     */
    fun accept(location: Location, session: Session, config: GpsSettingConfig): Boolean

    /** 过滤器名称，用于日志。 */
    fun getName(): String = javaClass.simpleName
}
