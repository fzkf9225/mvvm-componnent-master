package io.coderf.arklab.core.utils

import android.text.TextUtils
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat

/**
 * MathUtil 类。
 *
 * Kotlin 化：`object` + `@JvmStatic` 保持 Java 静态调用契约。
 * 原 Java 类非 final，业务侧若有继承需自行评估（工具类一般不继承）。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/17
 */
object MathUtil {
    /** 默认精度10, 应该是2,4, 特别是做金额计算，到分和到毫 */
    const val DEFAULT_SCALE: Int = 10
    const val DEFAULT_DIV_SCALE: Int = 2

    /** 默认的格式化字符样式 “#.00”  还可以是像“#.0000” */
    const val DEFAULT_FORMAT_STR: String = "#.00"

    @JvmStatic
    fun average(vararg numbers: String?): BigDecimal = average(2, *numbers)

    @JvmStatic
    fun average(scale: Int, vararg numbers: String?): BigDecimal {
        return try {
            if (numbers == null || numbers.isEmpty()) {
                return BigDecimal("0.00")
            }
            var sum = BigDecimal.ZERO
            for (str in numbers) {
                sum = sum.add(if (TextUtils.isEmpty(str)) BigDecimal.ZERO else BigDecimal(str))
            }
            val count = BigDecimal(numbers.size)
            sum.divide(count, scale, RoundingMode.HALF_UP)
        } catch (e: Exception) {
            e.printStackTrace()
            BigDecimal.ZERO
        }
    }

    @JvmStatic
    fun add(v1: Double, v2: Double): BigDecimal {
        val b1 = BigDecimal(v1.toString())
        val b2 = BigDecimal(v2.toString())
        return b1.add(b2)
    }

    @JvmStatic
    fun add(v1: String?, v2: String?): BigDecimal {
        val b1 = if (TextUtils.isEmpty(v1)) BigDecimal.ZERO else BigDecimal(v1)
        val b2 = if (TextUtils.isEmpty(v2)) BigDecimal.ZERO else BigDecimal(v2)
        return b1.add(b2)
    }

    @JvmStatic
    fun add(vararg numbers: String?): BigDecimal {
        if (numbers == null || numbers.isEmpty()) return BigDecimal.ZERO
        var zero = BigDecimal.ZERO
        for (num in numbers) {
            val b2 = if (TextUtils.isEmpty(num)) BigDecimal.ZERO else BigDecimal(num)
            zero = zero.add(b2)
        }
        return zero
    }

    @JvmStatic
    fun add(vararg numbers: Double): BigDecimal {
        if (numbers == null || numbers.isEmpty()) return BigDecimal.ZERO
        var zero = BigDecimal.ZERO
        for (num in numbers) {
            zero = zero.add(BigDecimal(num))
        }
        return zero
    }

    @JvmStatic
    fun sub(v1: String?, v2: String?): BigDecimal {
        val b1 = if (TextUtils.isEmpty(v1)) BigDecimal.ZERO else BigDecimal(v1)
        val b2 = if (TextUtils.isEmpty(v2)) BigDecimal.ZERO else BigDecimal(v2)
        return b1.subtract(b2)
    }

    @JvmStatic
    fun sub(v1: Double, v2: Double): BigDecimal {
        val b1 = BigDecimal(v1.toString())
        val b2 = BigDecimal(v2.toString())
        return b1.subtract(b2)
    }

    @JvmStatic
    fun sub(vararg numbers: String?): BigDecimal {
        if (numbers == null || numbers.isEmpty()) return BigDecimal.ZERO
        var result = if (TextUtils.isEmpty(numbers[0])) BigDecimal.ZERO else BigDecimal(numbers[0])
        for (i in 1 until numbers.size) {
            val sub = if (TextUtils.isEmpty(numbers[i])) BigDecimal.ZERO else BigDecimal(numbers[i])
            result = result.subtract(sub)
        }
        return result
    }

    @JvmStatic
    fun sub(vararg numbers: Double): BigDecimal {
        if (numbers == null || numbers.isEmpty()) return BigDecimal.ZERO
        var result = BigDecimal.valueOf(numbers[0])
        for (i in 1 until numbers.size) {
            result = result.subtract(BigDecimal.valueOf(numbers[i]))
        }
        return result
    }

    @JvmStatic
    fun mul(v1: Double, v2: Double): BigDecimal {
        val b1 = BigDecimal(v1.toString())
        val b2 = BigDecimal(v2.toString())
        return b1.multiply(b2)
    }

    @JvmStatic
    fun mul(v1: String?, v2: String?): BigDecimal {
        val b1 = BigDecimal(v1)
        val b2 = BigDecimal(v2)
        return b1.multiply(b2)
    }

    @JvmStatic
    fun mul(vararg numbers: String?): BigDecimal {
        return try {
            if (numbers == null || numbers.isEmpty()) {
                return BigDecimal("0.00")
            }
            var sum = BigDecimal.ONE
            for (str in numbers) {
                sum = sum.multiply(if (TextUtils.isEmpty(str)) BigDecimal.ZERO else BigDecimal(str))
            }
            sum
        } catch (e: Exception) {
            e.printStackTrace()
            BigDecimal.ZERO
        }
    }

    @JvmStatic
    fun mul(vararg numbers: Double): BigDecimal {
        return try {
            if (numbers == null || numbers.isEmpty()) {
                return BigDecimal("0.00")
            }
            var sum = BigDecimal.ONE
            for (str in numbers) {
                sum = sum.multiply(BigDecimal(str))
            }
            sum
        } catch (e: Exception) {
            e.printStackTrace()
            BigDecimal.ZERO
        }
    }

    @JvmStatic
    fun div(v1: String?, v2: String?): BigDecimal {
        if (NumberUtil.isNullOrZero(v2)) return BigDecimal.ZERO
        val b1 = if (TextUtils.isEmpty(v1)) BigDecimal.ZERO else BigDecimal(v1)
        val b2 = if (TextUtils.isEmpty(v2)) BigDecimal.ONE else BigDecimal(v2)
        return b1.divide(b2, DEFAULT_DIV_SCALE, RoundingMode.HALF_UP)
    }

    @JvmStatic
    fun div(v1: String?, v2: String?, scale: Int): BigDecimal {
        if (NumberUtil.isNullOrZero(v2)) return BigDecimal.ZERO
        var s = scale
        if (s < 0) s = DEFAULT_DIV_SCALE
        val b1 = if (TextUtils.isEmpty(v1)) BigDecimal.ZERO else BigDecimal(v1)
        val b2 = if (TextUtils.isEmpty(v2)) BigDecimal.ONE else BigDecimal(v2)
        return b1.divide(b2, s, RoundingMode.HALF_UP)
    }

    @JvmStatic
    fun div(v1: Double, v2: Double): BigDecimal {
        if (v2 == 0.0) return BigDecimal.ZERO
        val b1 = BigDecimal(v1.toString())
        val b2 = BigDecimal(v2.toString())
        return b1.divide(b2, DEFAULT_DIV_SCALE, RoundingMode.HALF_UP)
    }

    @JvmStatic
    fun div(v1: Double, v2: Double, scale: Int): BigDecimal {
        if (v2 == 0.0) return BigDecimal.ZERO
        var s = scale
        if (s < 0) s = DEFAULT_DIV_SCALE
        val b1 = BigDecimal(v1.toString())
        val b2 = BigDecimal(v2.toString())
        return b1.divide(b2, s, RoundingMode.HALF_UP)
    }

    @JvmStatic
    fun div(vararg numbers: String?): BigDecimal = div(2, *numbers)

    @JvmStatic
    fun div(scale: Int, vararg numbers: String?): BigDecimal {
        if (numbers == null || numbers.isEmpty()) return BigDecimal.ZERO
        if (TextUtils.isEmpty(numbers[0]) || NumberUtil.isNullOrZero(numbers[0])) {
            return BigDecimal.ZERO
        }
        var result = if (TextUtils.isEmpty(numbers[0])) BigDecimal.ZERO else BigDecimal(numbers[0])
        for (i in 1 until numbers.size) {
            if (TextUtils.isEmpty(numbers[i]) || NumberUtil.isNullOrZero(numbers[i])) {
                throw IllegalArgumentException("除数不能为0")
            }
            val arg = BigDecimal(numbers[i])
            result = result.divide(arg, scale, RoundingMode.HALF_UP)
        }
        return result
    }

    @JvmStatic
    fun div(vararg numbers: Double): BigDecimal = div(2, *numbers)

    @JvmStatic
    fun div(scale: Int, vararg numbers: Double): BigDecimal {
        if (numbers == null || numbers.isEmpty()) return BigDecimal.ZERO
        if (numbers[0] == 0.0) return BigDecimal.ZERO
        var result = BigDecimal.valueOf(numbers[0])
        for (i in 1 until numbers.size) {
            // 与历史 Java 一致：循环内仍检查 numbers[0]
            if (numbers[0] == 0.0) {
                throw IllegalArgumentException("除数不能为0")
            }
            val arg = BigDecimal(numbers[i])
            result = result.divide(arg, scale, RoundingMode.HALF_UP)
        }
        return result
    }

    @JvmStatic
    fun round(v1: String?, scale: Int): BigDecimal {
        if (TextUtils.isEmpty(v1)) return BigDecimal.ZERO
        var s = scale
        if (s < 0) s = DEFAULT_DIV_SCALE
        val b1 = BigDecimal(v1)
        val b2 = BigDecimal("1")
        return b1.divide(b2, s, RoundingMode.HALF_UP)
    }

    @JvmStatic
    fun round(v1: Double, scale: Int): BigDecimal {
        var s = scale
        if (s < 0) s = DEFAULT_DIV_SCALE
        val b1 = BigDecimal(v1.toString())
        val b2 = BigDecimal("1")
        return b1.divide(b2, s, RoundingMode.HALF_UP)
    }

    @JvmStatic
    fun compareTo(v1: Double, v2: Double): Int {
        val b1 = BigDecimal(v1.toString())
        val b2 = BigDecimal(v2.toString())
        return b1.compareTo(b2)
    }

    @JvmStatic
    fun valuesEquals(v1: Double, v2: Double): Boolean {
        val b1 = BigDecimal(v1.toString())
        val b2 = BigDecimal(v2.toString())
        return b1.compareTo(b2) == 0
    }

    @JvmStatic
    fun valuesGreater(v1: Double, v2: Double): Boolean {
        val b1 = BigDecimal(v1.toString())
        val b2 = BigDecimal(v2.toString())
        return b1 > b2
    }

    @JvmStatic
    fun valuesLess(v1: Double, v2: Double): Boolean {
        val b1 = BigDecimal(v1.toString())
        val b2 = BigDecimal(v2.toString())
        return b1 < b2
    }

    @JvmStatic
    fun format(`object`: Any?): String =
        DecimalFormat(DEFAULT_FORMAT_STR).format(`object`)

    @JvmStatic
    fun format(`object`: Any?, formatStr: String?): String =
        DecimalFormat(formatStr).format(`object`)
}
