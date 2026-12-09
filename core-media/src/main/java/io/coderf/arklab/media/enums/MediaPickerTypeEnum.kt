package io.coderf.arklab.media.enums

/**
 * 媒体选择器类型
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2025/8/5 11:39
 * @updated 2026/12/7
 */
enum class MediaPickerTypeEnum(
    @JvmField val describe: String,
    @JvmField val value: Int,
) {
    /** 默认的选择器 */
    DEFAULT("default", 0),

    /** 新版 Pick 选择器 */
    PICK("pick", 1),

    /**
     * 自研半屏相册。
     * 仅在调用方显式指定时生效，[MediaBuilder] 默认仍是 [PICK]。
     */
    SHEET("sheet", 2);

    companion object {
        @JvmStatic
        fun getValue(describe: String?): Int {
            if (describe == null) {
                return DEFAULT.value
            }
            for (item in entries) {
                if (item.describe.equals(describe, ignoreCase = true)) {
                    return item.value
                }
            }
            return DEFAULT.value
        }

        @JvmStatic
        fun getDescribe(value: Int): String {
            for (item in entries) {
                if (item.value == value) {
                    return item.describe
                }
            }
            return DEFAULT.describe
        }

        /**
         * 与 FormUI `chooseType` 枚举值互转；未知值回落 [PICK]（与 Form / MediaBuilder 默认一致）。
         */
        @JvmStatic
        fun fromValue(value: Int): MediaPickerTypeEnum {
            for (item in entries) {
                if (item.value == value) {
                    return item
                }
            }
            return PICK
        }
    }
}
