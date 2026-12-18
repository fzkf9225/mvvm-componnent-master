package io.coderf.arklab.core.utils

import java.util.regex.Pattern

/**
 * 正则工具类。
 *
 * 与 annotation 模块内 `io.coderf.arklab.annotation.utils.RegexUtils` 内容大致同源；
 * 表单/实体校验场景多用 annotation 包，业务通用校验使用本类。
 *
 * Kotlin 化：`object` + `@JvmStatic` / `const val` 保持 Java 静态调用与常量访问契约。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/17
 */
object RegexUtils {

    /** 中文姓名或英文姓名（可含空格） */
    const val nameRegex: String = "^([\\u4e00-\\u9fa5]+|([a-zA-Z]+\\s?)+)$"

    /** Email正则表达式 */
    const val EMAIL: String = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,63}$"

    /** 电话号码正则表达式 */
    const val PHONE: String =
        "(^(\\d{2,4}[-_－—]?)?\\d{3,8}([-_－—]?\\d{3,8})?([-_－—]?\\d{1,7})?$)|(^1[3-9]\\d{9}$)"

    /** 中国大陆 11 位手机号（1 开头，第二位 3-9） */
    const val MOBILE: String = "^1[3-9]\\d{9}$"

    /** Integer正则表达式 */
    const val INTEGER: String = "^-?(([1-9]\\d*)|0)$"

    /** 正整数正则表达式 >=0 */
    const val INTEGER_POSITIVE: String = "^([1-9]\\d*|0)$"

    /** 负整数正则表达式 <=0 */
    const val INTEGER_NEGATIVE: String = "^(-[1-9]\\d*|0)$"

    /** Double正则表达式 */
    const val DOUBLE: String = "^[-+]?[0-9]+(\\.[0-9]+)?$"

    /** 两位有效数字 */
    const val DOUBLE_00: String = "^\\d+\\.\\d{2}$"

    /** 正Double正则表达式 >=0 */
    const val DOUBLE_POSITIVE: String = "^[+]?[0-9]+(\\.[0-9]+)?$"

    /** 负Double正则表达式 <= 0 */
    const val DOUBLE_NEGATIVE: String = "^-[0-9]+(\\.[0-9]+)?$"

    /** 年龄正则表达式 匹配0-120岁 */
    const val AGE: String = "^(?:0|[1-9][0-9]?|1[01][0-9]|120)$"

    /** 邮编正则表达式 国内6位邮编 */
    const val CODE: String = "[0-9]\\d{5}(?!\\d)"

    /** 匹配由数字、26个英文字母或者下划线组成的字符串 */
    const val STR_ENG_NUM_: String = "^\\w+$"

    /** 匹配由数字和26个英文字母组成的字符串 */
    const val STR_ENG_NUM: String = "^[A-Za-z0-9]+$"

    /** 匹配由26个英文字母组成的字符串 */
    const val STR_ENG: String = "^[A-Za-z]+$"

    /** 过滤特殊字符串正则 */
    const val STR_SPECIAL: String =
        "[`~!@#$%^&*()+=|{}':;',\\[\\].<>/?~！@#￥%……&*（）——+|{}【】‘；：”“'。，、？]"

    /**
     * 日期正则 支持：YYYY-MM-DD / YYYY/MM/DD / YYYY_MM_DD / YYYYMMDD / YYYY.MM.DD
     */
    const val DATE_ALL: String =
        "((^((1[8-9]\\d{2})|([2-9]\\d{3}))([-\\/\\._]?)(10|12|0?[13578])([-\\/\\._]?)(3[01]|[12][0-9]|0?[1-9])$)" +
                "|(^((1[8-9]\\d{2})|([2-9]\\d{3}))([-\\/\\._]?)(11|0?[469])([-\\/\\._]?)(30|[12][0-9]|0?[1-9])$)" +
                "|(^((1[8-9]\\d{2})|([2-9]\\d{3}))([-\\/\\._]?)(0?2)([-\\/\\._]?)(2[0-8]|1[0-9]|0?[1-9])$)|(^([2468][048]00)([-\\/\\._]?)(0?2)([-\\/\\._]?)(29)$)|(^([3579][26]00)" +
                "([-\\/\\._]?)(0?2)([-\\/\\._]?)(29)$)" +
                "|(^([1][89][0][48])([-\\/\\._]?)(0?2)([-\\/\\._]?)(29)$)|(^([2-9][0-9][0][48])([-\\/\\._]?)" +
                "(0?2)([-\\/\\._]?)(29)$)" +
                "|(^([1][89][2468][048])([-\\/\\._]?)(0?2)([-\\/\\._]?)(29)$)|(^([2-9][0-9][2468][048])([-\\/\\._]?)(0?2)" +
                "([-\\/\\._]?)(29)$)|(^([1][89][13579][26])([-\\/\\._]?)(0?2)([-\\/\\._]?)(29)$)|" +
                "(^([2-9][0-9][13579][26])([-\\/\\._]?)(0?2)([-\\/\\._]?)(29)$))"

    /** 日期正则 支持：YYYY-MM-DD */
    const val DATE_FORMAT1: String =
        "(([0-9]{3}[1-9]|[0-9]{2}[1-9][0-9]{1}|[0-9]{1}[1-9][0-9]{2}|[1-9][0-9]{3})-(((0[13578]|1[02])-(0[1-9]|[12][0-9]|3[01]))|((0[469]|11)-(0[1-9]|[12][0-9]|30))|(02-(0[1-9]|[1][0-9]|2[0-8]))))|((([0-9]{2})(0[48]|[2468][048]|[13579][26])|((0[48]|[2468][048]|[3579][26])00))-02-29)"

    /**
     * 日期格式正则 (YYYY-MM-DD)
     * 注意：不验证月份实际天数（如2月30日也会匹配）
     */
    const val DATE: String = "^\\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])$"

    /**
     * 时间格式正则 (HH:mm 或 HH:mm:ss)
     * 24小时制，秒数可选，小时支持一位数
     */
    const val TIME: String = "^([01]?[0-9]|2[0-3]):[0-5][0-9](:[0-5][0-9])?$"

    /**
     * 日期时间格式正则 (YYYY-MM-DD HH:mm:ss)
     * 24 小时制，秒数必填；小时支持一位或两位
     */
    const val DATE_TIME: String =
        "^\\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01]) ([01]?[0-9]|2[0-3]):[0-5][0-9]:[0-5][0-9]$"

    /** URL 正则表达式（http / https / ftp） */
    const val URL: String = "^(https?|ftp):\\/\\/[^\\s/?#]+(?:\\/[^\\s]*)?$"

    /** 18 位二代身份证（格式校验，不含校验位算法） */
    const val IDCARD: String =
        "^[1-9]\\d{5}(18|19|20)\\d{2}((0[1-9])|(1[0-2]))(([0-2][1-9])|10|20|30|31)\\d{3}[0-9Xx]$"

    /** 15 位一代身份证（格式校验） */
    const val IDCARD_15: String =
        "^[1-9]\\d{7}((0[1-9])|(1[0-2]))(([0-2][1-9])|10|20|30|31)\\d{3}$"

    /** 机构代码 */
    const val JIGOU_CODE: String = "^[A-Z0-9]{8}-[A-Z0-9]$"

    /** 匹配数字组成的字符串 */
    const val STR_NUM: String = "^[0-9]+$"

    private val ID_CARD_WEIGHT = intArrayOf(7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2)
    private val ID_CARD_CHECK_CODE = charArrayOf('1', '0', 'X', '9', '8', '7', '6', '5', '4', '3', '2')

    /** 判断字段是否为空 符合返回ture */
    @JvmStatic
    @Synchronized
    fun strIsNull(str: String?): Boolean =
        str == null || str.trim().isEmpty()

    /** 判断字段是非空 符合返回ture */
    @JvmStatic
    fun strNotNull(str: String?): Boolean = !strIsNull(str)

    /** 字符串null转空 */
    @JvmStatic
    fun nullToStr(str: String?): String = if (strIsNull(str)) "" else str!!

    /** 字符串null赋值默认值 */
    @JvmStatic
    fun nullToStr(str: String?, defaultStr: String?): String? =
        if (strIsNull(str)) defaultStr else str

    @JvmStatic
    fun isEmail(str: String?): Boolean = Regular(str, EMAIL)

    @JvmStatic
    fun isPhone(str: String?): Boolean = Regular(str, PHONE)

    @JvmStatic
    fun isMobile(str: String?): Boolean = Regular(str, MOBILE)

    @JvmStatic
    fun isUrl(str: String?): Boolean = Regular(str, URL)

    /** 判断字段是否为数字 正负整数 正负浮点数 */
    @JvmStatic
    fun isNumber(str: String?): Boolean = Regular(str, DOUBLE)

    @JvmStatic
    fun isInteger(str: String?): Boolean = Regular(str, INTEGER)

    @JvmStatic
    fun isIntegerPositive(str: String?): Boolean = Regular(str, INTEGER_POSITIVE)

    @JvmStatic
    fun isIntegerNegative(str: String?): Boolean = Regular(str, INTEGER_NEGATIVE)

    @JvmStatic
    fun isDouble(str: String?): Boolean = Regular(str, DOUBLE)

    @JvmStatic
    fun isDoubleTwoDecimals(str: String?): Boolean = Regular(str, DOUBLE_00)

    @JvmStatic
    fun isDoublePositive(str: String?): Boolean = Regular(str, DOUBLE_POSITIVE)

    @JvmStatic
    fun isDoubleNegative(str: String?): Boolean = Regular(str, DOUBLE_NEGATIVE)

    @JvmStatic
    fun isDateAll(str: String?): Boolean = Regular(str, DATE_ALL)

    @JvmStatic
    fun isDate(str: String?): Boolean = Regular(str, DATE)

    @JvmStatic
    fun isTime(str: String?): Boolean = Regular(str, TIME)

    @JvmStatic
    fun isDateTime(str: String?): Boolean = Regular(str, DATE_TIME)

    @JvmStatic
    fun isDate1(str: String?): Boolean = Regular(str, DATE_FORMAT1)

    @JvmStatic
    fun isAge(str: String?): Boolean = Regular(str, AGE)

    /**
     * 判断字段是否超长
     * 字串为空返回fasle, 超过长度{leng}返回ture 反之返回false
     */
    @JvmStatic
    fun isLengthOut(str: String?, length: Int): Boolean =
        !strIsNull(str) && str!!.trim().length > length

    /**
     * 判断字段是否为身份证。
     * - 18 位：格式校验 + ISO 7064 / GB 11643 校验位算法
     * - 15 位：仅格式校验（一代证无校验位）
     */
    @JvmStatic
    fun isIdCard(str: String?): Boolean {
        if (strIsNull(str)) return false
        val trimmed = str!!.trim()
        return when (trimmed.length) {
            18 -> Regular(trimmed, IDCARD) && isIdCardChecksumValid(trimmed)
            15 -> Regular(trimmed, IDCARD_15)
            else -> false
        }
    }

    private fun isIdCardChecksumValid(id18: String): Boolean {
        var sum = 0
        for (i in 0 until 17) {
            val c = id18[i]
            if (c !in '0'..'9') return false
            sum += (c - '0') * ID_CARD_WEIGHT[i]
        }
        val expected = ID_CARD_CHECK_CODE[sum % 11]
        val actual = id18[17].uppercaseChar()
        return expected == actual
    }

    @JvmStatic
    fun isCode(str: String?): Boolean = Regular(str, CODE)

    @JvmStatic
    fun isEnglish(str: String?): Boolean = Regular(str, STR_ENG)

    @JvmStatic
    fun isEnglishNum(str: String?): Boolean = Regular(str, STR_ENG_NUM)

    @JvmStatic
    fun isEnglishNum_(str: String?): Boolean = Regular(str, STR_ENG_NUM_)

    /** 过滤特殊字符串 返回过滤后的字符串 */
    @JvmStatic
    fun filterStr(str: String?): String {
        if (str == null) return ""
        val p = Pattern.compile(STR_SPECIAL)
        val m = p.matcher(str)
        return m.replaceAll("").trim()
    }

    @JvmStatic
    fun isJiGouCode(str: String?): Boolean = Regular(str, JIGOU_CODE)

    @JvmStatic
    fun isStringNumber(str: String?): Boolean = Regular(str, STR_NUM)

    @JvmStatic
    fun regular(str: String?, regex: String?): Boolean = Regular(str, regex)

    /** 匹配是否符合正则表达式 pattern 匹配返回true */
    private fun Regular(str: String?, pattern: String?): Boolean {
        if (str == null || str.trim().isEmpty()) return false
        if (pattern == null) return false
        val p = Pattern.compile(pattern)
        val m = p.matcher(str)
        return m.matches()
    }

    @JvmStatic
    fun isMatcher(regex: String?, string: String?): Boolean {
        if (regex == null || string == null) return false
        val matcher = Pattern.compile(regex).matcher(string)
        return matcher.find()
    }

    @JvmStatic
    fun getFilterStr(regex: String?, filterStr: String?): String {
        if (regex == null || filterStr == null) return ""
        val matcher = Pattern.compile(regex).matcher(filterStr)
        var str = ""
        if (matcher.find() && matcher.groupCount() >= 1) {
            str = matcher.group(1) ?: ""
        }
        return str
    }
}
