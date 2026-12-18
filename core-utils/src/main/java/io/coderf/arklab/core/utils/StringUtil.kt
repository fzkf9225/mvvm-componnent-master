package io.coderf.arklab.core.utils

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.PrintStream
import java.math.BigDecimal
import java.util.UUID
import java.util.regex.Pattern

/**
 * 字符串工具类，提供空值处理、类型转换、逗号表达式操作、脱敏等常用能力。
 *
 * Kotlin 化：`object` + `@JvmStatic` 保持 Java 静态调用契约。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/17
 */
object StringUtil {

    /** 过滤 null，将 null 或字符串 "null" 转为空字符串。 */
    @JvmStatic
    fun filterNull(o: Any?): String =
        if (o == null || "null" == o.toString()) "" else o.toString().trim()

    /** 拼接多个字符串并过滤 null。 */
    @JvmStatic
    fun filterNull(vararg args: String?): String {
        if (args == null) return ""
        val sb = StringBuilder()
        for (s in args) {
            if (s != null) sb.append(s)
        }
        return sb.toString()
    }

    /** 若字符串为空则返回默认值。 */
    @JvmStatic
    fun defaultIfEmpty(value: String?, defaultValue: String?): String? {
        val filtered = filterNull(value)
        return filtered.ifEmpty { defaultValue }
    }

    /** 判断对象是否为空（null、空串、仅空白字符均视为空）。 */
    @JvmStatic
    fun isEmpty(o: Any?): Boolean {
        if (o == null) return true
        return filterNull(o.toString()).isEmpty()
    }

    @JvmStatic
    fun isNotEmpty(o: Any?): Boolean = !isEmpty(o)

    /** 忽略大小写比较两个字符串，null 与空串视为相等。 */
    @JvmStatic
    fun equalsIgnoreCase(a: String?, b: String?): Boolean {
        if (a == null && b == null) return true
        if (a == null || b == null) return false
        return a.equals(b, ignoreCase = true)
    }

    /** 判断对象是否可转化为数字。 */
    @JvmStatic
    fun isNum(o: Any?): Boolean {
        if (o == null) return false
        return try {
            BigDecimal(o.toString())
            true
        } catch (ignored: Exception) {
            false
        }
    }

    @JvmStatic
    fun isLong(o: Any?): Boolean {
        if (o == null) return false
        return try {
            o.toString().toLong()
            true
        } catch (ignored: Exception) {
            false
        }
    }

    @JvmStatic
    fun toLong(o: Any?): Long =
        if (isLong(o)) o.toString().toLong() else 0L

    @JvmStatic
    fun toInt(o: Any?): Int =
        if (isNum(o)) o.toString().toInt() else 0

    @JvmStatic
    fun holdMaxLength(o: Any?): String? = holdMaxLength(o, 50)

    @JvmStatic
    fun holdMaxLength(o: Any?, maxLength: Int): String? {
        val len = if (maxLength <= 0) 50 else maxLength
        if (o == null) return ""
        return subStringByByte(o, len)
    }

    @JvmStatic
    fun truncate(text: String?, maxLen: Int): String {
        if (text == null || maxLen <= 0) return ""
        if (text.length <= maxLen) return text
        if (maxLen <= 3) return text.substring(0, maxLen)
        return text.substring(0, maxLen - 3) + "..."
    }

    private fun subStringByByte(o: Any?, len: Int): String? {
        if (o == null) return null
        val str = o.toString()
        val bytes = str.toByteArray()
        if (bytes.size <= len) return str
        if (len <= 0) return ""
        var result = String(bytes, 0, len)
        val length = result.length
        if (length > 0 && str[length - 1] != result[length - 1]) {
            if (length < 2) return ""
            result = result.substring(0, length - 1)
        }
        return result
    }

    @JvmStatic
    fun commaAdd(commaExpress: String?, newElement: String?): String =
        commaRect(filterNull(commaExpress) + "," + filterNull(newElement))

    @JvmStatic
    fun commaDel(commaExpress: String?, delElement: String?): String {
        if (commaExpress == null || delElement == null || commaExpress.trim() == delElement.trim()) {
            return ""
        }
        val deleteList = delElement.split(",")
        var result = commaExpress
        for (delStr in deleteList) {
            result = commaDelOne(result, delStr)
        }
        return result
    }

    @JvmStatic
    fun commaDelOne(commaExpress: String?, delElement: String?): String {
        if (commaExpress == null || delElement == null || commaExpress.trim() == delElement.trim()) {
            return ""
        }
        val strList = commaExpress.split(",")
        val result = StringBuilder()
        for (str in strList) {
            if (str.trim() != delElement.trim() && str.trim().isNotEmpty()) {
                result.append(str.trim()).append(",")
            }
        }
        return if (result.isEmpty()) "" else result.substring(0, result.length - 1)
    }

    @JvmStatic
    fun comma_delone(commaExpress: String?, delElement: String?): String =
        commaDelOne(commaExpress, delElement)

    @JvmStatic
    fun commaContains(commaExpress: String?, element: String?): Boolean {
        val expr = filterNull(commaExpress)
        val el = filterNull(element)
        if (expr.isEmpty() || el.isEmpty()) return false
        for (str in expr.split(",")) {
            if (str.trim() == el.trim()) return true
        }
        return false
    }

    @JvmStatic
    fun comma_contains(commaExpress: String?, element: String?): Boolean =
        commaContains(commaExpress, element)

    @JvmStatic
    fun commaIntersect(commaExpressA: String?, commaExpressB: String?): String {
        val a = filterNull(commaExpressA)
        val b = filterNull(commaExpressB)
        val result = StringBuilder()
        val strListA = a.split(",")
        val strListB = b.split(",")
        for (itemA in strListA) {
            for (itemB in strListB) {
                if (itemA.trim() == itemB.trim()) {
                    result.append(itemA.trim()).append(",")
                }
            }
        }
        return commaRect(result.toString())
    }

    @JvmStatic
    fun comma_intersect(commaExpressA: String?, commaExpressB: String?): String =
        commaIntersect(commaExpressA, commaExpressB)

    @JvmStatic
    fun commaRect(commaExpress: String?): String {
        val expr = filterNull(commaExpress)
        val result = StringBuilder()
        for (str in expr.split(",")) {
            val trimmed = str.trim()
            if (trimmed.isNotEmpty()
                && "null" != trimmed
                && !(",$result,").contains(",$trimmed,")
            ) {
                result.append(trimmed).append(",")
            }
        }
        return if (result.isEmpty()) "" else result.substring(0, result.length - 1)
    }

    @JvmStatic
    fun commaReverse(commaExpress: String?): String {
        val expr = filterNull(commaExpress)
        val ids = expr.split(",")
        val str = StringBuilder()
        for (i in ids.indices.reversed()) {
            str.append(ids[i]).append(",")
        }
        return commaRect(str.toString())
    }

    @JvmStatic
    fun commaFirst(commaExpress: String?): String? {
        val expr = filterNull(commaExpress)
        val ids = expr.split(",")
        if (ids.isNotEmpty() && ids[0].trim().isNotEmpty()) return ids[0].trim()
        return null
    }

    @JvmStatic
    fun commaLast(commaExpress: String?): String? {
        val expr = filterNull(commaExpress)
        val ids = expr.split(",")
        if (ids.isNotEmpty() && ids[ids.size - 1].trim().isNotEmpty()) {
            return ids[ids.size - 1].trim()
        }
        return null
    }

    @JvmStatic
    fun commaInsert(commaExpress: String?, newElement: String?, index: Int): String {
        val expr = commaExpress ?: ""
        val element = newElement ?: ""
        var idx = index
        val length = expr.length
        if (idx > length) idx = length
        else if (idx < 0) idx = 0
        return expr.substring(0, idx) + element + expr.substring(idx)
    }

    @JvmStatic
    fun replace(strData: String?, regex: String?, replacement: String?): String =
        if (strData.isNullOrEmpty()) "" else strData.replace(regex!!.toRegex(), replacement ?: "")

    @JvmStatic
    fun string2HTML(strData: String?): String {
        if (strData.isNullOrEmpty()) return ""
        var data = replace(strData, "&", "&amp;")
        data = replace(data, "<", "&lt;")
        data = replace(data, ">", "&gt;")
        data = replace(data, "\"", "&quot;")
        return data
    }

    @JvmStatic
    fun getExceptionInfo(e: Exception?): String {
        if (e == null) return ""
        val bas = ByteArrayOutputStream()
        try {
            e.printStackTrace(PrintStream(bas))
            return bas.toString()
        } finally {
            try {
                bas.close()
            } catch (ignored: IOException) {
            }
        }
    }

    @JvmStatic
    fun regex(str: String?): String {
        if (str == null) return ""
        val pattern = Pattern.compile("[0-9\\-:/ ]")
        val builder = StringBuilder()
        for (c in str.toCharArray()) {
            if (pattern.matcher(c.toString()).matches()) {
                builder.append(c)
            }
        }
        return builder.toString()
    }

    @JvmStatic
    fun changeDirection(strDir: String?): String? {
        if (strDir != null && " " != strDir && strDir.contains("/")) {
            return strDir.replace("/", "\\")
        }
        return strDir
    }

    @JvmStatic
    fun trim(s: String?): String? {
        if (s == null) return null
        var start = 0
        var end = s.length
        val chars = s.toCharArray()
        while (start < end && chars[start] <= ' ') start++
        while (start < end && chars[end - 1] <= ' ') end--
        return if (start > 0 || end < s.length) s.substring(start, end) else s
    }

    @JvmStatic
    fun getBrackets(str: String?): String? {
        if (str == null) return null
        val start = str.indexOf("{")
        val end = str.indexOf("}")
        if (start >= 0 && end >= 0 && end > start) {
            return str.substring(start + 1, end)
        }
        return str
    }

    @JvmStatic
    fun commaToVert(str: String?): String? {
        if (str.isNullOrEmpty() || !str.contains(",")) {
            return str
        }
        return str.replace(",", "|")
    }

    @JvmStatic
    fun extractBlank(name: String?): String? {
        if (name.isNullOrEmpty()) {
            return null
        }
        return name.replace(Regex(" +"), "")
    }

    @JvmStatic
    fun convertStr(str: String?): String =
        if (str != null && "null" != str) str.trim() else ""

    @JvmStatic
    fun desensitizePhoneNumber(phoneNumber: String?): String {
        if (phoneNumber.isNullOrEmpty()) return ""
        return if (phoneNumber.length >= 11) {
            phoneNumber.substring(0, 3) + "****" + phoneNumber.substring(7)
        } else {
            phoneNumber
        }
    }

    @JvmStatic
    fun desensitizeName(name: String?): String {
        if (name.isNullOrEmpty()) return ""
        val nameList = name.split(" ")
        val result = StringBuilder()
        for (i in nameList.indices) {
            if (i > 0) result.append(" ")
            if (nameList[i].isNotEmpty()) {
                result.append(nameList[i][0]).append("****")
            } else {
                result.append(nameList[i])
            }
        }
        return result.toString()
    }

    @JvmStatic
    fun getFirstName(userName: String?): String? {
        if (userName.isNullOrEmpty()) return null
        val stringWithoutNumbers = userName.replace(Regex("\\d"), "")
        if (stringWithoutNumbers.isEmpty()) return null
        if (stringWithoutNumbers.length == 1) return stringWithoutNumbers
        if (stringWithoutNumbers.length == 2) return stringWithoutNumbers.substring(1)
        return stringWithoutNumbers.substring(stringWithoutNumbers.length - 2)
    }

    @JvmStatic
    fun getUUID(): String = UUID.randomUUID().toString().replace("-", "")

    @JvmStatic
    fun capitalize(text: String?): String {
        if (isEmpty(text)) return filterNull(text)
        if (text!!.length == 1) return text.uppercase()
        return text[0].uppercaseChar() + text.substring(1)
    }

    @JvmStatic
    fun startsWithIgnoreCase(text: String?, prefix: String?): Boolean {
        if (text == null || prefix == null) return false
        return text.regionMatches(0, prefix, 0, prefix.length, ignoreCase = true)
    }
}
