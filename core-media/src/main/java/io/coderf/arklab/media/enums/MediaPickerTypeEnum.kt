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
    @JvmField val code: String,
    @JvmField val value: Int,
) {
    /** 默认的选择器，旧版选图	经典选图 / 系统选图 */
    DOCUMENT("document", 0),

    /** 新版 Pick 选择器，当前默认的 Pick 选图模式 */
    PICK("pick", 1),

    /**
     * 自研半屏相册。
     * 仅在调用方显式指定时生效，[MediaBuilder] 默认仍是 [PICK]。微信式半屏相册，强调交互形态
     */
    SHEET("sheet", 2);

    companion object {
        @JvmStatic
        fun getValue(code: String?): Int {
            if (code == null) {
                return PICK.value
            }
            for (item in entries) {
                if (item.code.equals(code, ignoreCase = true)) {
                    return item.value
                }
            }
            return PICK.value
        }

        @JvmStatic
        fun getDescribe(value: Int): String {
            for (item in entries) {
                if (item.value == value) {
                    return item.code
                }
            }
            return PICK.code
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

        /**
         * 与 FormUI `chooseType` 枚举值互转；未知值回落 [PICK]（与 Form / MediaBuilder 默认一致）。
         */
        @JvmStatic
        fun fromCode(code: String?): MediaPickerTypeEnum {
            if(code.isNullOrBlank()) return PICK
            for (item in entries) {
                if (item.code == code) {
                    return item
                }
            }
            return PICK
        }
    }
}
