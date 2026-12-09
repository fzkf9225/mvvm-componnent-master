package io.coderf.arklab.media.sheet

/**
 * 半屏相册要查询的媒体范围。对外公开，供 [MediaHelper] / 宿主配置入口使用。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 15:50
 * @updated 2026/12/8 8:45
 */
enum class AlbumFilter {
    /** 只查图片 */
    IMAGE,

    /** 只查视频 */
    VIDEO,

    /** 图片和视频一起查 */
    BOTH,
}
