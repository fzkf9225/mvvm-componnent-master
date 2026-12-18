package io.coderf.arklab.core.utils

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.util.regex.Pattern
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/**
 * 数字工具类，提供金额大写、小数格式化、科学计数法转换等常用能力。
 *
 * 金额/高精度场景优先使用 [BigDecimal]，避免 `double` 精度问题。
 * 舍入默认 [RoundingMode.HALF_UP]。
 *
 * Kotlin 化：`object` + `@JvmStatic` 保持 Java 静态调用契约。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/17
 */
object NumberUtil {

    private const val DEFAULT_DECIMAL_PLACES = 2
    private val DEFAULT_ROUNDING = RoundingMode.HALF_UP
    private val INTEGER_PATTERN = Pattern.compile("^-?(([1-9]\\d*)|0)$")

    /** 金额大写单位串（从分到最高位，与数值从低到高对齐）。 */
    private const val UNIT = "万千佰拾亿千佰拾万千佰拾元角分"
    private const val DIGIT = "零壹贰叁肆伍陆柒捌玖"
    private const val MAX_MONEY_VALUE = 9999999999999.99

    private val NUMERIC_PATTERN = Pattern.compile(
        "^[-+]?((\\d+(\\.\\d*)?)|(\\.\\d+))([eE][-+]?\\d+)?$"
    )

    private val STR_NUMBER = arrayOf("零", "壹", "贰", "叁", "肆", "伍", "陆", "柒", "捌", "玖")
    private val STR_MODIFY = arrayOf(
        "", "拾", "佰", "仟", "万", "拾", "佰", "仟", "亿", "拾", "佰", "仟",
        "兆", "拾", "佰", "仟"
    )
    private val MAX_INTEGER_DIGITS = STR_MODIFY.size

    // ==================== 金额 / 数字中文大写 ====================

    /** 将金额转为中文大写（含元角分）。支持负数（前缀「负」）。 */
    @JvmStatic
    fun moneyToChinese(v: Double): String {
        if (v.isNaN() || v.isInfinite() || abs(v) > MAX_MONEY_VALUE) {
            return "参数非法!"
        }
        val negative = v < 0
        val l = round(abs(v) * 100).toLong()
        if (l == 0L) return "零元整"
        val strValue = l.toString()
        var j = UNIT.length - strValue.length
        if (j < 0) return "参数非法!"
        val rs = StringBuilder()
        var isZero = false
        var i = 0
        while (i < strValue.length) {
            val ch = strValue[i]
            if (ch == '0') {
                isZero = true
                if (UNIT[j] == '亿' || UNIT[j] == '万' || UNIT[j] == '元') {
                    rs.append(UNIT[j])
                    isZero = false
                }
            } else {
                if (isZero) {
                    rs.append("零")
                    isZero = false
                }
                rs.append(DIGIT[ch - '0']).append(UNIT[j])
            }
            i++
            j++
        }
        val result = rs.toString().replace("亿万", "亿")
        return if (negative) "负$result" else result
    }

    @JvmStatic
    fun numberToChinese(tempNumber: Double): String? {
        if (tempNumber.isNaN()) return "非数字"
        if (tempNumber.isInfinite()) return if (tempNumber > 0) "无穷大" else "负无穷大"
        return numberToChinese(BigDecimal.valueOf(tempNumber))
    }

    @JvmStatic
    fun numberToChinese(tempNumber: BigDecimal?): String? {
        if (tempNumber == null) return null
        val plain = tempNumber.toPlainString()
        if ("NaN".equals(plain, ignoreCase = true)) return "非数字"
        return getSign(plain) + getInteger(plain) + getDot(plain) + getFraction(plain)
    }

    private fun getInteger(tempString: String): String {
        var dotPos = tempString.indexOf('.')
        if (dotPos == -1) dotPos = tempString.length
        var signPos = tempString.indexOf('-')
        if (signPos < 0) signPos = tempString.indexOf('+')
        var integerPart = tempString.substring(max(signPos + 1, 0), dotPos)
        integerPart = integerPart.replaceFirst(Regex("^0+(?!$)"), "")
        if (integerPart.isEmpty()) integerPart = "0"
        if (integerPart.length > MAX_INTEGER_DIGITS) return "数字过大"
        val reversed = StringBuilder(integerPart).reverse().toString()
        val sbResult = StringBuilder()
        for (i in reversed.indices) {
            val c = reversed[i]
            if (c < '0' || c > '9') continue
            sbResult.append(STR_MODIFY[i])
            sbResult.append(STR_NUMBER[c - '0'])
        }
        sbResult.reverse()
        replace(sbResult, "零拾", "零")
        replace(sbResult, "零佰", "零")
        replace(sbResult, "零仟", "零")
        replace(sbResult, "零万", "万")
        replace(sbResult, "零亿", "亿")
        replace(sbResult, "零兆", "兆")
        replace(sbResult, "零零", "零")
        replace(sbResult, "零零零", "零")
        replace(sbResult, "零零零零万", "")
        replace(sbResult, "零零零零", "")
        replace(sbResult, "壹拾亿", "拾亿")
        replace(sbResult, "壹拾万", "拾万")
        if (sbResult.isNotEmpty() && sbResult[sbResult.length - 1] == '零') {
            sbResult.deleteCharAt(sbResult.length - 1)
        }
        if (integerPart.length == 2) {
            replace(sbResult, "壹拾", "拾")
        }
        return sbResult.toString()
    }

    private fun getFraction(tempString: String): String {
        val dotPos = tempString.indexOf('.')
        if (dotPos == -1) return ""
        var fraction = tempString.substring(dotPos + 1)
        val maxFractionLength = 15
        if (fraction.length > maxFractionLength) {
            fraction = fraction.substring(0, maxFractionLength)
        }
        val sbResult = StringBuilder()
        for (c in fraction) {
            if (c in '0'..'9') sbResult.append(STR_NUMBER[c - '0'])
        }
        return sbResult.toString()
    }

    private fun getDot(tempString: String): String =
        if (tempString.contains(".")) "点" else ""

    private fun getSign(tempString: String): String =
        if (tempString.startsWith("-")) "负" else ""

    private fun replace(value: StringBuilder?, source: String?, dest: String?) {
        if (value == null || source == null || dest == null) return
        var pos: Int
        while (value.indexOf(source).also { pos = it } != -1) {
            value.replace(pos, pos + source.length, dest)
        }
    }

    // ==================== 格式化 ====================

    @JvmStatic
    fun decimalFormat(data: String?): String? = decimalFormat(data, DEFAULT_DECIMAL_PLACES)

    @JvmStatic
    fun decimalFormat(data: String?, decimalPlaces: Int): String? {
        if (data == null) return null
        val trimmed = data.trim()
        if (trimmed.isEmpty() || !isNumeric(trimmed)) return data
        return try {
            formatBigDecimal(BigDecimal(trimmed), decimalPlaces, DEFAULT_ROUNDING)
        } catch (e: Exception) {
            data
        }
    }

    @JvmStatic
    fun decimalFormat(number: Number?): String = decimalFormat(number, DEFAULT_DECIMAL_PLACES)

    @JvmStatic
    fun decimalFormat(number: Number?, decimalPlaces: Int): String {
        if (number == null) return "0"
        return try {
            formatBigDecimal(toBigDecimal(number), decimalPlaces, DEFAULT_ROUNDING)
        } catch (e: Exception) {
            number.toString()
        }
    }

    @JvmStatic
    fun decimalFormat(number: Number?, decimalPlaces: Int, roundingMode: RoundingMode?): String {
        if (number == null) return "0"
        return try {
            formatBigDecimal(
                toBigDecimal(number),
                decimalPlaces,
                roundingMode ?: DEFAULT_ROUNDING
            )
        } catch (e: Exception) {
            number.toString()
        }
    }

    @JvmStatic
    fun formatInteger(numString: String?): String? {
        if (numString == null) return null
        val trimmed = numString.trim()
        if (trimmed.isEmpty() || !isNumeric(trimmed)) return numString
        return try {
            BigDecimal(trimmed).setScale(0, DEFAULT_ROUNDING).toPlainString()
        } catch (e: Exception) {
            numString
        }
    }

    @JvmStatic
    fun decimalFormatInteger(data: String?): String? =
        decimalFormatInteger(data, DEFAULT_DECIMAL_PLACES)

    @JvmStatic
    fun decimalFormatInteger(data: String?, decimalPlaces: Int): String? {
        if (data == null) return null
        return try {
            if (INTEGER_PATTERN.matcher(data).matches() || isEndsWithZeroDecimal(data)) {
                formatInteger(data)
            } else {
                decimalFormat(data, decimalPlaces)
            }
        } catch (e: Exception) {
            data
        }
    }

    private fun isEndsWithZeroDecimal(data: String?): Boolean {
        if (data == null || !data.contains(".")) return false
        val frac = data.substring(data.indexOf('.') + 1)
        return frac.isNotEmpty() && frac.matches(Regex("0+"))
    }

    @JvmStatic
    fun formatMonthOrDay(month: Int): String =
        try {
            DecimalFormat("00").format(month)
        } catch (e: Exception) {
            month.toString()
        }

    @JvmStatic
    fun formatWithThousands(number: Number?): String =
        formatWithThousands(number, DEFAULT_DECIMAL_PLACES)

    @JvmStatic
    fun formatWithThousands(number: Number?, decimalPlaces: Int): String {
        if (number == null) return "0"
        return try {
            val bd = toBigDecimal(number)
            if (decimalPlaces <= 0) {
                DecimalFormat("#,##0").format(bd.setScale(0, DEFAULT_ROUNDING))
            } else {
                val pattern = StringBuilder("#,##0.")
                repeat(decimalPlaces) { pattern.append('0') }
                DecimalFormat(pattern.toString()).format(bd.setScale(decimalPlaces, DEFAULT_ROUNDING))
            }
        } catch (e: Exception) {
            number.toString()
        }
    }

    @JvmStatic
    fun formatWithThousands(data: String?, decimalPlaces: Int): String? {
        if (data == null) return null
        if (!isNumeric(data.trim())) return data
        return try {
            formatWithThousands(BigDecimal(data.trim()), decimalPlaces)
        } catch (e: Exception) {
            data
        }
    }

    @JvmStatic
    fun scientificToInteger(scientificNumber: String?): String? {
        if (scientificNumber == null) return null
        return try {
            BigDecimal(scientificNumber.trim()).setScale(0, RoundingMode.DOWN).toPlainString()
        } catch (e: NumberFormatException) {
            scientificNumber
        }
    }

    @JvmStatic
    fun scientificToLongDecimalNumber(longNumber: String?): String? =
        scientificToDecimalNumber(longNumber, DEFAULT_DECIMAL_PLACES)

    @JvmStatic
    fun scientificToDecimalNumber(longNumber: String?, decimalPlaces: Int): String? {
        if (longNumber == null) return null
        val trimmed = longNumber.trim()
        if (!isNumeric(trimmed)) return longNumber
        return try {
            decimalFormat(BigDecimal(trimmed).toPlainString(), decimalPlaces)
        } catch (e: Exception) {
            longNumber
        }
    }

    // ==================== 判断 / 解析 ====================

    @JvmStatic
    fun isNumeric(str: String?): Boolean {
        if (str == null || str.isEmpty()) return false
        return NUMERIC_PATTERN.matcher(str.trim()).matches()
    }

    @JvmStatic
    fun isNullOrZero(number: String?): Boolean {
        if (number == null || number.trim().isEmpty()) return true
        val trimmed = number.trim()
        if ("0" == trimmed || trimmed.matches(Regex("^[-+]?0+(\\.0*)?$"))) return true
        if (!isNumeric(trimmed)) return false
        return try {
            BigDecimal(trimmed).compareTo(BigDecimal.ZERO) == 0
        } catch (e: Exception) {
            false
        }
    }

    @JvmStatic
    fun isNullOrZero(number: Number?): Boolean {
        if (number == null) return true
        return try {
            toBigDecimal(number).compareTo(BigDecimal.ZERO) == 0
        } catch (e: Exception) {
            false
        }
    }

    @JvmStatic
    fun isPositive(number: Number?): Boolean {
        if (number == null) return false
        return try {
            toBigDecimal(number).compareTo(BigDecimal.ZERO) > 0
        } catch (e: Exception) {
            false
        }
    }

    @JvmStatic
    fun isNegative(number: Number?): Boolean {
        if (number == null) return false
        return try {
            toBigDecimal(number).compareTo(BigDecimal.ZERO) < 0
        } catch (e: Exception) {
            false
        }
    }

    @JvmStatic
    fun parseDouble(value: String?, defaultValue: Double): Double {
        if (value == null || value.trim().isEmpty()) return defaultValue
        return try {
            value.trim().toDouble()
        } catch (e: NumberFormatException) {
            defaultValue
        }
    }

    @JvmStatic
    fun parseInt(value: String?, defaultValue: Int): Int {
        if (value == null || value.trim().isEmpty()) return defaultValue
        return try {
            value.trim().toInt()
        } catch (e: NumberFormatException) {
            defaultValue
        }
    }

    @JvmStatic
    fun parseLong(value: String?, defaultValue: Long): Long {
        if (value == null || value.trim().isEmpty()) return defaultValue
        return try {
            value.trim().toLong()
        } catch (e: NumberFormatException) {
            defaultValue
        }
    }

    @JvmStatic
    fun parseBigDecimal(value: String?, defaultValue: BigDecimal?): BigDecimal {
        val fallback = defaultValue ?: BigDecimal.ZERO
        if (value == null || value.trim().isEmpty()) return fallback
        return try {
            BigDecimal(value.trim())
        } catch (e: NumberFormatException) {
            fallback
        }
    }

    @JvmStatic
    fun parseBigDecimal(value: String?): BigDecimal =
        parseBigDecimal(value, BigDecimal.ZERO)

    @JvmStatic
    fun clamp(value: Int, min: Int, max: Int): Int = max(min, min(max, value))

    @JvmStatic
    fun clamp(value: Double, min: Double, max: Double): Double = max(min, min(max, value))

    @JvmStatic
    fun clamp(value: Long, min: Long, max: Long): Long = max(min, min(max, value))

    @JvmStatic
    fun toPercent(part: Double, total: Double): String {
        if (total == 0.0) return "0%"
        return decimalFormat(part * 100.0 / total) + "%"
    }

    @JvmStatic
    fun toPercent(part: Double, total: Double, decimalPlaces: Int): String {
        if (total == 0.0) return "0%"
        return decimalFormat(part * 100.0 / total, decimalPlaces) + "%"
    }

    private fun toBigDecimal(number: Number): BigDecimal {
        if (number is BigDecimal) return number
        if (number is Int || number is Long || number is Short || number is Byte) {
            return BigDecimal.valueOf(number.toLong())
        }
        return BigDecimal(number.toString())
    }

    private fun formatBigDecimal(bd: BigDecimal, decimalPlaces: Int, mode: RoundingMode): String {
        return if (decimalPlaces <= 0) {
            bd.setScale(0, mode).toPlainString()
        } else {
            bd.setScale(decimalPlaces, mode).toPlainString()
        }
    }
}
