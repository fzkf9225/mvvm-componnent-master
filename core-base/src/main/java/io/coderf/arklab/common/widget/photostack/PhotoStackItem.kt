package io.coderf.arklab.common.widget.photostack

/**
 * 堆叠气泡单条媒体数据（一期仅图片 path / Uri 字符串）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 14:10
 */
data class PhotoStackItem @JvmOverloads constructor(
    /**
     * 展示地址。
     *
     * 支持本地绝对路径、`content://` / `file://` Uri 字符串，或 `http(s)` 网络地址。
     */
    val path: String,
    /**
     * 可选原图宽（像素）。
     *
     * 展开竖排时用于按比例计算高度，减少加载后跳动；未知时传 `0`，控件回退为固定卡片尺寸。
     */
    val width: Int = 0,
    /**
     * 可选原图高（像素）。
     *
     * 与 [width] 成对使用；任一为 `0` 时按默认卡片宽高展示。
     */
    val height: Int = 0,
)
