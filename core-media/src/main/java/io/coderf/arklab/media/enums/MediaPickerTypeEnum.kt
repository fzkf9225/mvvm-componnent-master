package io.coderf.arklab.media.enums

/**
 * 媒体选择器类型
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2025/8/5 11:39
 * @updated 2026/12/1
 */
enum class MediaPickerTypeEnum(
    @JvmField val describe: String,
    @JvmField val value: Int,
) {
    /** 默认的选择器 */
    DEFAULT("default", 0),

    /** 新版 Pick 选择器 */
    PICK("pick", 1);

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
    }
}
