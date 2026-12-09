package io.coderf.arklab.common.widget.photostack

/**
 * 展开 / 收起按钮相对卡片堆的位置。
 *
 * 与 XML `app:photoStackToggleGravity` 枚举值一一对应。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/7 14:40
 *
 * @property value 写入 attrs / 持久化时的整型编码
 */
enum class PhotoStackToggleGravity(val value: Int) {
    /**
     * 卡片左侧（微信默认）。
     *
     * 收起态相对堆叠卡片垂直居中；展开态相对**第一张图**垂直居中，避免滚到列中部才能点「收起」。
     */
    START(0),
    /**
     * 卡片右侧。
     *
     * 收起态相对堆叠卡片垂直居中；展开态相对**第一张图**垂直居中。
     */
    END(1),
    /** 卡片上方 */
    TOP(2),
    /** 卡片下方 */
    BOTTOM(3);

    companion object {
        /**
         * 将 XML / 持久化中的整型还原为枚举；未知值回退为 [START]。
         *
         * @param value [PhotoStackToggleGravity.value]
         */
        @JvmStatic
        fun fromValue(value: Int): PhotoStackToggleGravity {
            return entries.firstOrNull { it.value == value } ?: START
        }
    }
}
