package io.coderf.arklab.gnss.track

import android.location.Location

/**
 * 轨迹文件记录器
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/29 11:13
 */
interface IFileLogger {
    /**
     * 写入一个已接受点。
     *
     * @param loc 对外坐标点
     */
    fun write(loc: Location)

    /**
     * 在当前位置写入标注。
     *
     * @param description 标注文案
     * @param loc 标注对应点
     */
    fun annotate(description: String, loc: Location)

    /** 关闭文件并释放资源。 */
    fun close()

    /** 当前轨迹文件名；未开始记录时为 null。 */
    fun getFileName(): String?
}
