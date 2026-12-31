package io.coderf.arklab.core.utils

import java.text.ParseException
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * 日期工具类，提供日期格式化、解析、计算及区间范围等常用操作。
 *
 * 内部基于 [java.time] 实现（minSdk 26+），对外仍保持 [Date] API 兼容。
 *
 * 约定：
 * - 无特殊说明时，`month` 均为 1–12（非 Calendar 的 0–11）。
 * - 时区默认使用 [ZoneId.systemDefault]，关键方法提供 [ZoneId] 重载。
 * - 格式化：`date == null` 返回空串；严格解析失败抛异常；宽松解析用 `*OrNull`/`*OrDefault`。
 *
 * Kotlin 化说明：
 * - 以 `object` + `@JvmStatic` 保持 Java 静态调用契约（`DateUtil.xxx(...)`）。
 * - 对外参数/返回值可空性与 Java 版一致，不使用 `!!` 作为公共约定入口。
 * - 失败语义（空串 / 0 / null / 抛异常）与历史行为对齐。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/17
 */
object DateUtil {

    private val SYSTEM_ZONE: ZoneId = ZoneId.systemDefault()

    /** yyyyMMddHHmmss字符串 */
    const val DATE_TIME_FORMAT: String = "yyyyMMddHHmmss"

    /** yyyyMMddHHmm字符串 */
    const val DATE_TIME_NO_MS_FORMAT: String = "yyyyMMddHHmm"

    /** yyyy-MM-dd HH:mm:ss字符串 */
    const val DEFAULT_DATE_TIME_FORMAT: String = "yyyy-MM-dd HH:mm:ss"

    /** yyyy-MM-dd字符串 */
    const val DEFAULT_FORMAT_DATE: String = "yyyy-MM-dd"

    /** HH:mm:ss字符串 */
    const val DEFAULT_FORMAT_TIME: String = "HH:mm:ss"

    /** HH:mm字符串 */
    const val DEFAULT_HOUR_FORMAT_TIME: String = "HH:mm"

    /** java.time 格式化器（线程安全，推荐直接使用） */
    @JvmField
    val DEFAULT_DATE_TIME_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern(DEFAULT_DATE_TIME_FORMAT, Locale.getDefault())

    @JvmField
    val DEFAULT_DATE_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern(DEFAULT_FORMAT_DATE, Locale.getDefault())

    @JvmField
    val DEFAULT_TIME_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern(DEFAULT_FORMAT_TIME, Locale.getDefault())

    @JvmField
    val DEFAULT_HOUR_TIME_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern(DEFAULT_HOUR_FORMAT_TIME, Locale.getDefault())

    // ========================= 年月日提取 =========================

    /** 获取日期中的「日」（1-31）。date 为 null 时返回 0。 */
    @JvmStatic
    fun getDay(date: Date?): Int {
        if (date == null) return 0
        return toLocalDate(date)?.dayOfMonth ?: 0
    }

    /** 返回日期的月份，1-12，即 yyyy-MM-dd 中的 MM。date 为 null 时返回 0。 */
    @JvmStatic
    fun getMonth(date: Date?): Int {
        if (date == null) return 0
        return toLocalDate(date)?.monthValue ?: 0
    }

    /** 返回日期的年，即 yyyy-MM-dd 中的 yyyy。date 为 null 时返回 0。 */
    @JvmStatic
    fun getYear(date: Date?): Int {
        if (date == null) return 0
        return toLocalDate(date)?.year ?: 0
    }

    /** 获取指定年月的天数。month 为 1-12。 */
    @JvmStatic
    fun getDaysOfMonth(year: Int, month: Int): Int =
        YearMonth.of(year, month).lengthOfMonth()

    // ========================= 月差 / 日差 =========================

    /**
     * 计算两个 yyyy-MM-dd 日期字符串相差的月数（含月末对齐逻辑）。
     *
     * 若起始日大于结束日，且结束日不是当月最后一天，则月数减 1；
     * 若结束日是当月最后一天，则视为整月，不减 1。
     */
    @JvmStatic
    fun calDiffMonth(startDate: String?, endDate: String?): Int {
        return try {
            val start = LocalDate.parse(startDate, DEFAULT_DATE_FORMATTER)
            val end = LocalDate.parse(endDate, DEFAULT_DATE_FORMATTER)
            val startYear = start.year
            val startMonth = start.monthValue
            val startDay = start.dayOfMonth
            val endYear = end.year
            val endMonth = end.monthValue
            val endDay = end.dayOfMonth
            if (startDay > endDay) {
                if (endDay == end.lengthOfMonth()) {
                    (endYear - startYear) * 12 + endMonth - startMonth
                } else {
                    (endYear - startYear) * 12 + endMonth - startMonth - 1
                }
            } else {
                (endYear - startYear) * 12 + endMonth - startMonth
            }
        } catch (e: DateTimeParseException) {
            0
        }
    }

    /** 获取两个日期之间的间隔天数（忽略时分秒，按自然日计算）。任一为 null 时返回 0。 */
    @JvmStatic
    fun getGapCount(startDate: Date?, endDate: Date?): Int {
        if (startDate == null || endDate == null) return 0
        val from = toLocalDate(startDate) ?: return 0
        val to = toLocalDate(endDate) ?: return 0
        return ChronoUnit.DAYS.between(from, to).toInt()
    }

    /** 求两个日期相差天数，格式 yyyy-MM-dd。解析失败返回 0。 */
    @JvmStatic
    fun getIntervalDays(strat: String?, end: String?): Long {
        return try {
            val startDate = LocalDate.parse(strat, DEFAULT_DATE_FORMATTER)
            val endDate = LocalDate.parse(end, DEFAULT_DATE_FORMATTER)
            ChronoUnit.DAYS.between(startDate, endDate)
        } catch (e: DateTimeParseException) {
            0L
        }
    }

    /**
     * 计算两个日期字符串相差多少月（绝对值）。
     * 支持 `yyyy-MM` 与 `yyyy-MM-dd` 两种格式。解析失败返回 -1。
     */
    @JvmStatic
    fun getMonthSpace(stDate: String?, endDate: String?): Int {
        return try {
            val bef = toYearMonthStart(stDate)
            val aft = toYearMonthStart(endDate)
            val result = aft.monthValue - bef.monthValue
            val month = (aft.year - bef.year) * 12
            kotlin.math.abs(month + result)
        } catch (e: Exception) {
            -1
        }
    }

    /** 将 yyyy-MM 或 yyyy-MM-dd 解析为当月 1 号。 */
    private fun toYearMonthStart(dateStr: String?): LocalDate {
        if (dateStr.isNullOrEmpty()) {
            throw DateTimeParseException("empty date", dateStr ?: "", 0)
        }
        return if (dateStr.length >= 10) {
            LocalDate.parse(dateStr.substring(0, 10), DEFAULT_DATE_FORMATTER).withDayOfMonth(1)
        } else {
            YearMonth.parse(dateStr, DateTimeFormatter.ofPattern("yyyy-MM", Locale.getDefault())).atDay(1)
        }
    }

    // ========================= 格式化：Date / long → String =========================

    /** 将 long 毫秒时间转成 yyyy-MM-dd HH:mm:ss 字符串。0 返回空串（兼容旧行为）。 */
    @JvmStatic
    fun getDateTimeFromMillis(timeInMillis: Long): String {
        if (timeInMillis == 0L) return ""
        return getDateTimeFormat(Date(timeInMillis))
    }

    /** 将 long 毫秒时间转成 yyyy-MM-dd 字符串。 */
    @JvmStatic
    fun getDateFromMillis(timeInMillis: Long): String =
        getDateFormat(Date(timeInMillis))

    /** 将 date 转成 yyyy-MM-dd HH:mm:ss 字符串。null 返回空串。 */
    @JvmStatic
    fun getDateTimeFormat(date: Date?): String =
        if (date == null) "" else DEFAULT_DATE_TIME_FORMATTER.format(toLocalDateTime(date))

    /** 将年月日的 int 转成 yyyy-MM-dd 的字符串。month 为 1-12。 */
    @JvmStatic
    fun getDateFormat(year: Int, month: Int, day: Int): String =
        getDateFormat(getDate(year, month, day))

    /** 将 date 转成 yyyy-MM-dd 字符串。null 返回空串。 */
    @JvmStatic
    fun getDateFormat(date: Date?): String =
        if (date == null) "" else DEFAULT_DATE_FORMATTER.format(toLocalDate(date))

    /** 获得 HH:mm:ss 的时间。null 返回空串。 */
    @JvmStatic
    fun getTimeFormat(date: Date?): String =
        if (date == null) "" else DEFAULT_TIME_FORMATTER.format(toLocalDateTime(date))

    /** 获得 HH:mm 的时间。null 返回空串。 */
    @JvmStatic
    fun getTimeHourFormat(date: Date?): String =
        if (date == null) "" else DEFAULT_HOUR_TIME_FORMATTER.format(toLocalDateTime(date))

    /** 格式化日期显示格式。sdate 按 yyyy-MM-dd 解析；失败返回原串。 */
    @JvmStatic
    fun dateFormat(sdate: String?, format: String?): String {
        if (sdate.isNullOrEmpty()) return ""
        return try {
            val date = LocalDate.parse(sdate, DEFAULT_DATE_FORMATTER)
            date.format(DateTimeFormatter.ofPattern(format, Locale.getDefault()))
        } catch (e: DateTimeParseException) {
            sdate
        }
    }

    /**
     * 将日期字符串从 [fromPattern] 转为 [toPattern]。
     *
     * 空串返回空串；解析失败返回原串，便于界面直接展示。
     * 等价于先 [parseOrNull] 再 [dateToString]，但只需一次调用。
     *
     * @param dateStr 源日期字符串
     * @param fromPattern 源格式，空则使用 [DEFAULT_DATE_TIME_FORMAT]
     * @param toPattern 目标格式，空则使用 [DEFAULT_FORMAT_DATE]
     * @return 转换后的字符串
     */
    @JvmStatic
    @JvmOverloads
    fun convertDateFormat(
        dateStr: String?,
        fromPattern: String? = DEFAULT_DATE_TIME_FORMAT,
        toPattern: String? = DEFAULT_FORMAT_DATE,
    ): String {
        if (dateStr.isNullOrEmpty()) return ""
        val from = if (fromPattern.isNullOrEmpty()) DEFAULT_DATE_TIME_FORMAT else fromPattern
        val to = if (toPattern.isNullOrEmpty()) DEFAULT_FORMAT_DATE else toPattern
        return try {
            dateToString(parseToDate(dateStr, from), to)
        } catch (_: DateTimeParseException) {
            dateStr
        }
    }

    /**
     * 将日期字符串从 [fromPattern] 转为 [toPattern]；失败或空串返回 null。
     *
     * @param dateStr 源日期字符串
     * @param fromPattern 源格式，空则使用 [DEFAULT_DATE_TIME_FORMAT]
     * @param toPattern 目标格式，空则使用 [DEFAULT_FORMAT_DATE]
     * @return 转换后的字符串；失败为 null
     */
    @JvmStatic
    @JvmOverloads
    fun convertDateFormatOrNull(
        dateStr: String?,
        fromPattern: String? = DEFAULT_DATE_TIME_FORMAT,
        toPattern: String? = DEFAULT_FORMAT_DATE,
    ): String? {
        if (dateStr.isNullOrEmpty()) return null
        val from = if (fromPattern.isNullOrEmpty()) DEFAULT_DATE_TIME_FORMAT else fromPattern
        val to = if (toPattern.isNullOrEmpty()) DEFAULT_FORMAT_DATE else toPattern
        return try {
            dateToString(parseToDate(dateStr, from), to)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    /** 格式化日期显示格式。null 返回空串。 */
    @JvmStatic
    fun dateFormat(date: Date?, format: String?): String {
        if (date == null) return ""
        if (format.isNullOrEmpty()) return getDateTimeFormat(date)
        return toLocalDateTime(date)?.format(DateTimeFormatter.ofPattern(format, Locale.getDefault())) ?: ""
    }

    /** 将 date 转成字符串；format 为空时使用默认 yyyy-MM-dd HH:mm:ss。 */
    @JvmStatic
    fun dateSimpleFormat(date: Date?, format: SimpleDateFormat?): String {
        if (date == null) return ""
        if (format == null) return DEFAULT_DATE_TIME_FORMATTER.format(toLocalDateTime(date))
        return format.format(date)
    }

    /** 将 Date 按指定格式转为字符串。null 返回空串。 */
    @JvmStatic
    fun dateToString(data: Date?, formatType: String?): String {
        if (data == null) return ""
        if (formatType.isNullOrEmpty()) return getDateTimeFormat(data)
        return toLocalDateTime(data)?.format(DateTimeFormatter.ofPattern(formatType, Locale.getDefault())) ?: ""
    }

    /** 将 long 毫秒时间戳按指定格式转为字符串。 */
    @JvmStatic
    @Throws(ParseException::class)
    fun longToString(currentTime: Long, formatType: String?): String {
        val date = longToDate(currentTime, formatType)
        return dateToString(date, formatType)
    }

    /** 将 long 毫秒时间戳按指定格式转为字符串（系统默认时区）。不抛受检异常。 */
    @JvmStatic
    fun format(millis: Long, pattern: String?): String =
        format(millis, pattern, SYSTEM_ZONE)

    /** 将 long 毫秒时间戳按指定格式、指定时区转为字符串。 */
    @JvmStatic
    fun format(millis: Long, pattern: String?, zoneId: ZoneId?): String {
        val p = if (pattern.isNullOrEmpty()) DEFAULT_DATE_TIME_FORMAT else pattern
        val zone = zoneId ?: SYSTEM_ZONE
        val ldt = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), zone)
        return ldt.format(DateTimeFormatter.ofPattern(p, Locale.getDefault()))
    }

    /** 将 Date 按指定格式、指定时区转为字符串。null 返回空串。 */
    @JvmStatic
    fun format(date: Date?, pattern: String?, zoneId: ZoneId?): String {
        if (date == null) return ""
        return format(date.time, pattern, zoneId)
    }

    // ========================= 解析：String → Date =========================

    /** 将 yyyy-MM-dd HH:mm:ss 格式的字符串转成 Date。失败抛 DateTimeParseException。 */
    @JvmStatic
    fun getDateByDateTimeFormat(strDate: String?): Date =
        getDateByFormat(strDate, DEFAULT_DATE_TIME_FORMAT)

    /** 将 yyyy-MM-dd 格式的字符串转成 Date。失败抛 DateTimeParseException。 */
    @JvmStatic
    fun getDateByDateFormat(strDate: String?): Date =
        getDateByFormat(strDate, DEFAULT_FORMAT_DATE)

    /** 将指定格式的时间字符串转成 Date 对象。失败抛 DateTimeParseException。 */
    @JvmStatic
    fun getDateByFormat(strDate: String?, format: String?): Date =
        parseToDate(strDate, format)

    /** 将字符串按指定格式解析为 Date。失败抛 ParseException。 */
    @JvmStatic
    @Throws(ParseException::class)
    fun stringToDate(strTime: String?, formatType: String?): Date {
        return try {
            parseToDate(strTime, formatType)
        } catch (e: DateTimeParseException) {
            throw ParseException(e.message, if (e.errorIndex >= 0) e.errorIndex else 0)
        }
    }

    /** 安全解析日期字符串，失败或空串时返回 null。 */
    @JvmStatic
    fun parseOrNull(strDate: String?, format: String?): Date? {
        if (strDate.isNullOrEmpty() || format.isNullOrEmpty()) return null
        return try {
            parseToDate(strDate, format)
        } catch (e: DateTimeParseException) {
            null
        }
    }

    /** 安全解析日期字符串，失败或空串时返回 defaultValue。 */
    @JvmStatic
    fun parseOrDefault(strDate: String?, format: String?, defaultValue: Date?): Date? {
        return parseOrNull(strDate, format) ?: defaultValue
    }

    // ========================= long ↔ Date ↔ String =========================

    /**
     * 将 long 毫秒时间戳转为 Date。
     * 若 formatType 仅含日期或到分钟等，会按该精度截断后再转 Date（与历史「去毫秒差异」意图一致）。
     */
    @JvmStatic
    @Throws(ParseException::class)
    fun longToDate(currentTime: Long, formatType: String?): Date {
        return try {
            val zone = SYSTEM_ZONE
            val ldt = LocalDateTime.ofInstant(Instant.ofEpochMilli(currentTime), zone)
            if (!formatType.isNullOrEmpty()) {
                val formatter = DateTimeFormatter.ofPattern(formatType, Locale.getDefault())
                val formatted = formatter.format(ldt)
                parseToDate(formatted, formatType)
            } else {
                Date.from(Instant.ofEpochMilli(currentTime))
            }
        } catch (e: DateTimeParseException) {
            throw ParseException(e.message, if (e.errorIndex >= 0) e.errorIndex else 0)
        }
    }

    /** 将毫秒时间戳直接转为 Date（不截断）。 */
    @JvmStatic
    fun fromMillis(millis: Long): Date = Date(millis)

    /** 将秒级时间戳转为 Date。 */
    @JvmStatic
    fun fromSeconds(seconds: Long): Date = Date(seconds * 1000L)

    /** 将字符串按指定格式解析为 long 毫秒时间戳。失败抛 ParseException；解析结果为 null 时返回 0。 */
    @JvmStatic
    @Throws(ParseException::class)
    fun stringToLong(strTime: String?, formatType: String?): Long {
        val date = stringToDate(strTime, formatType)
        return dateToLong(date)
    }

    /** 将 Date 转为 long 毫秒时间戳。null 返回 0。 */
    @JvmStatic
    fun dateToLong(date: Date?): Long = date?.time ?: 0L

    /** 将 Date 转为秒级时间戳。null 返回 0。 */
    @JvmStatic
    fun toSeconds(date: Date?): Long = if (date == null) 0L else date.time / 1000L

    /** 将毫秒时间戳转为秒。 */
    @JvmStatic
    fun toSeconds(millis: Long): Long = millis / 1000L

    // ========================= 构造 Date =========================

    /** 将年月日的 int 转成 date；month 为 1-12。 */
    @JvmStatic
    fun getDate(year: Int, month: Int, day: Int): Date =
        toDate(LocalDate.of(year, month, day))!!

    /**
     * 根据指定年月日时分秒返回 Date；month 为 1-12（与三参数重载一致）。
     * 注意：旧实现曾使用 Calendar 风格 0-11，现已统一为 1-12。
     */
    @JvmStatic
    fun getDate(year: Int, month: Int, date: Int, hourOfDay: Int, minute: Int, second: Int): Date =
        toDate(LocalDateTime.of(year, month, date, hourOfDay, minute, second))!!

    /** 获得年月日数据，sDate 为 yyyy-MM-dd 格式。 */
    @JvmStatic
    fun getYearMonthAndDayFrom(sDate: String?): IntArray =
        getYearMonthAndDayFromDate(getDateByDateFormat(sDate))

    /**
     * 获得年月日数据；arr[1] 为 Calendar 风格月份（0-11），以兼容旧调用方。
     */
    @JvmStatic
    fun getYearMonthAndDayFromDate(date: Date?): IntArray {
        if (date == null) return intArrayOf(0, 0, 0)
        val localDate = toLocalDate(date) ?: return intArrayOf(0, 0, 0)
        return intArrayOf(localDate.year, localDate.monthValue - 1, localDate.dayOfMonth)
    }

    // ========================= 当前时间 / 相对日期 =========================

    /** 获得当前年份。 */
    @JvmStatic
    fun getCurrentYear(): Int = LocalDate.now().year

    /** 获得当前月份（1-12）。 */
    @JvmStatic
    fun getCurrentMonth(): Int = LocalDate.now().monthValue

    /** 获得当月几号。 */
    @JvmStatic
    fun getDayOfMonth(): Int = LocalDate.now().dayOfMonth

    /** 获得今天的日期（yyyy-MM-dd）。 */
    @JvmStatic
    fun getToday(): String = LocalDate.now().format(DEFAULT_DATE_FORMATTER)

    /** 获得昨天的日期（yyyy-MM-dd）。 */
    @JvmStatic
    fun getYesterday(): String =
        LocalDate.now().minusDays(1).format(DEFAULT_DATE_FORMATTER)

    /** 获得前天的日期（yyyy-MM-dd）。 */
    @JvmStatic
    fun getBeforeYesterday(): String =
        LocalDate.now().minusDays(2).format(DEFAULT_DATE_FORMATTER)

    /** 获得几天之前或几天之后的日期。 */
    @JvmStatic
    fun getOtherDay(diff: Int): String =
        LocalDate.now().plusDays(diff.toLong()).format(DEFAULT_DATE_FORMATTER)

    /** 给定 yyyy-MM-dd 字符串，加上一定天数后返回 yyyy-MM-dd。 */
    @JvmStatic
    fun getCalcDateFormat(sDate: String?, amount: Int): String {
        val date = getCalcDate(getDateByDateFormat(sDate), amount)
        return getDateFormat(date)
    }

    /** 给定日期加上一定天数。date 为 null 时以今天为基准。 */
    @JvmStatic
    fun getCalcDate(date: Date?, amount: Int): Date {
        val base = if (date == null) LocalDate.now() else (toLocalDate(date) ?: LocalDate.now())
        return toDate(base.plusDays(amount.toLong()))!!
    }

    /** 计算时分秒偏移后的日期对象。date 为 null 时以当前时刻为基准。 */
    @JvmStatic
    fun getCalcTime(date: Date?, hOffset: Int, mOffset: Int, sOffset: Int): Date {
        val base = if (date == null) LocalDateTime.now() else (toLocalDateTime(date) ?: LocalDateTime.now())
        return toDate(base.plusHours(hOffset.toLong()).plusMinutes(mOffset.toLong()).plusSeconds(sOffset.toLong()))!!
    }

    /**
     * 获取当前毫秒时间戳字符串（完整毫秒值，通常 13 位）。
     * 用于签名等场景，请勿改为秒级，以免破坏既有协议。
     * 若需要秒级字符串，请使用 [getTimestampSeconds]。
     */
    @JvmStatic
    fun getTimestamp(): String = System.currentTimeMillis().toString()

    /** 获取当前秒级时间戳字符串（通常 10 位）。 */
    @JvmStatic
    fun getTimestampSeconds(): String = (System.currentTimeMillis() / 1000L).toString()

    /** 获取当前毫秒时间戳。 */
    @JvmStatic
    fun nowMillis(): Long = System.currentTimeMillis()

    /** 获取当前秒级时间戳。 */
    @JvmStatic
    fun nowSeconds(): Long = System.currentTimeMillis() / 1000L

    /** 获取当前时间戳的格式化字符串（yyyy-MM-dd HH:mm:ss）。 */
    @JvmStatic
    fun getCurrentDateTime(): String = LocalDateTime.now().format(DEFAULT_DATE_TIME_FORMATTER)

    /** 获取年月日时分秒字符串，用于文件名（yyyyMMddHHmmssSSS）。 */
    @JvmStatic
    fun getCurrentTime(): String =
        DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS", Locale.getDefault())
            .format(LocalDateTime.now())

    // ========================= 范围：周 / 月 / 年 / 季 =========================

    /** 获取本周的起始和结束日期（周一至周日，yyyy-MM-dd）。 */
    @JvmStatic
    fun getWeekScope(): Array<String> {
        val today = LocalDate.now()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val sunday = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        return arrayOf(
            monday.format(DEFAULT_DATE_FORMATTER),
            sunday.format(DEFAULT_DATE_FORMATTER)
        )
    }

    /** 获取指定日期所在周的起始和结束日期（周一至周日）。 */
    @JvmStatic
    fun getWeekScope(date: Date?): Array<String> {
        val base = if (date == null) LocalDate.now() else (toLocalDate(date) ?: LocalDate.now())
        val monday = base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val sunday = base.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        return arrayOf(
            monday.format(DEFAULT_DATE_FORMATTER),
            sunday.format(DEFAULT_DATE_FORMATTER)
        )
    }

    /** 获取这个月起始时间和结束时间。 */
    @JvmStatic
    fun getMonthScope(): Array<String> {
        val now = LocalDate.now()
        return arrayOf(
            now.withDayOfMonth(1).format(DEFAULT_DATE_FORMATTER),
            now.withDayOfMonth(now.lengthOfMonth()).format(DEFAULT_DATE_FORMATTER)
        )
    }

    /** 获取上个月起始时间和结束时间。 */
    @JvmStatic
    fun getLastMonthScope(): Array<String> {
        val lastMonth = LocalDate.now().minusMonths(1)
        return arrayOf(
            lastMonth.withDayOfMonth(1).format(DEFAULT_DATE_FORMATTER),
            lastMonth.withDayOfMonth(lastMonth.lengthOfMonth()).format(DEFAULT_DATE_FORMATTER)
        )
    }

    /** 获取今年的起始时间和结束时间。 */
    @JvmStatic
    fun getYearScope(): Array<String> {
        val year = getCurrentYear()
        return arrayOf("$year-01-01", "$year-12-31")
    }

    /** 获取当前季度的起始和结束日期（yyyy-MM-dd）。 */
    @JvmStatic
    fun getQuarterScope(): Array<String> {
        val now = LocalDate.now()
        val month = now.monthValue
        val startMonth = ((month - 1) / 3) * 3 + 1
        val start = LocalDate.of(now.year, startMonth, 1)
        val end = start.plusMonths(3).minusDays(1)
        return arrayOf(
            start.format(DEFAULT_DATE_FORMATTER),
            end.format(DEFAULT_DATE_FORMATTER)
        )
    }

    // ========================= 起止时刻 =========================

    /** 当天 00:00:00.000（系统默认时区）。 */
    @JvmStatic
    fun startOfDay(date: Date?): Date? {
        if (date == null) return null
        return toDate(toLocalDate(date))
    }

    /** 当天 23:59:59.999（系统默认时区）。 */
    @JvmStatic
    fun endOfDay(date: Date?): Date? {
        if (date == null) return null
        val ld = toLocalDate(date) ?: return null
        val end = ld.atTime(23, 59, 59, 999_000_000)
        return toDate(end)
    }

    /** 当月第一天 00:00:00。 */
    @JvmStatic
    fun startOfMonth(date: Date?): Date? {
        if (date == null) return null
        val ld = toLocalDate(date) ?: return null
        return toDate(ld.withDayOfMonth(1))
    }

    /** 当月最后一天 23:59:59.999。 */
    @JvmStatic
    fun endOfMonth(date: Date?): Date? {
        if (date == null) return null
        val ld = toLocalDate(date) ?: return null
        val end = ld.withDayOfMonth(ld.lengthOfMonth()).atTime(23, 59, 59, 999_000_000)
        return toDate(end)
    }

    /** 按精度截断（如 DAYS / HOURS / MINUTES / SECONDS）。null 返回 null。 */
    @JvmStatic
    fun truncateTo(date: Date?, unit: ChronoUnit?): Date? {
        if (date == null || unit == null) return date
        val ldt = toLocalDateTime(date)?.truncatedTo(unit) ?: return null
        return toDate(ldt)
    }

    // ========================= 同一天 / 相对判断 =========================

    /** 判断两个日期是否为同一天（忽略时分秒）。 */
    @JvmStatic
    fun isSameDay(date1: Date?, date2: Date?): Boolean {
        if (date1 == null || date2 == null) return false
        return toLocalDate(date1) == toLocalDate(date2)
    }

    /** 判断指定日期是否为今天。 */
    @JvmStatic
    fun isToday(date: Date?): Boolean = isSameDay(date, Date())

    /** 判断指定日期是否为昨天。 */
    @JvmStatic
    fun isYesterday(date: Date?): Boolean {
        if (date == null) return false
        return toLocalDate(date) == LocalDate.now().minusDays(1)
    }

    /** 判断指定日期是否为明天。 */
    @JvmStatic
    fun isTomorrow(date: Date?): Boolean {
        if (date == null) return false
        return toLocalDate(date) == LocalDate.now().plusDays(1)
    }

    /** 判断两个日期是否为同一月（忽略日与时分秒）。 */
    @JvmStatic
    fun isSameMonth(date1: Date?, date2: Date?): Boolean {
        if (date1 == null || date2 == null) return false
        val a = toLocalDate(date1) ?: return false
        val b = toLocalDate(date2) ?: return false
        return a.year == b.year && a.monthValue == b.monthValue
    }

    /** 判断两个日期是否为同一年。 */
    @JvmStatic
    fun isSameYear(date1: Date?, date2: Date?): Boolean {
        if (date1 == null || date2 == null) return false
        val y1 = toLocalDate(date1)?.year ?: return false
        val y2 = toLocalDate(date2)?.year ?: return false
        return y1 == y2
    }

    /** date1 是否严格在 date2 之前（按时间戳比较）。任一 null 返回 false。 */
    @JvmStatic
    fun isBefore(date1: Date?, date2: Date?): Boolean {
        return !(date1 == null || date2 == null) && date1.time < date2.time
    }

    /** date1 是否严格在 date2 之后。任一 null 返回 false。 */
    @JvmStatic
    fun isAfter(date1: Date?, date2: Date?): Boolean {
        return !(date1 == null || date2 == null) && date1.time > date2.time
    }

    /** 判断 target 是否在 [start, end] 闭区间内（按时间戳）。任一 null 返回 false。 */
    @JvmStatic
    fun isBetween(target: Date?, start: Date?, end: Date?): Boolean {
        if (target == null || start == null || end == null) return false
        val t = target.time
        return t >= start.time && t <= end.time
    }

    // ========================= 友好时间 / 年龄 =========================

    /** 相对当前时间的友好描述，例如：刚刚、3分钟前、昨天 14:30、2024-01-01。 */
    @JvmStatic
    fun getFriendlyTime(date: Date?): String {
        if (date == null) return ""
        val now = System.currentTimeMillis()
        val diff = now - date.time
        if (diff < 0) return getDateTimeFormat(date)
        val seconds = TimeUnit.MILLISECONDS.toSeconds(diff)
        if (seconds < 60) return "刚刚"
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        if (minutes < 60) return minutes.toString() + "分钟前"
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        if (hours < 24 && isToday(date)) return hours.toString() + "小时前"
        if (isYesterday(date)) return "昨天 " + getTimeHourFormat(date)
        if (isSameYear(date, Date())) return dateFormat(date, "MM-dd HH:mm")
        return getDateFormat(date)
    }

    /** 按周岁计算年龄。birthday 为 null 返回 0。 */
    @JvmStatic
    fun getAge(birthday: Date?): Int {
        if (birthday == null) return 0
        return getAge(toLocalDate(birthday))
    }

    /** 按周岁计算年龄。 */
    @JvmStatic
    fun getAge(birthday: LocalDate?): Int {
        if (birthday == null) return 0
        return ChronoUnit.YEARS.between(birthday, LocalDate.now()).toInt()
    }

    // ========================= ISO 处理 =========================

    /**
     * 将 ISO 8601 格式转为 yyyy-MM-dd。
     * 支持 LocalDateTime、带偏移、带 Z、纯日期。失败返回原串；空返回空串。
     */
    @JvmStatic
    fun dealDateFormat(oldDate: String?): String {
        if (oldDate.isNullOrEmpty()) return ""
        val parsed = parseIsoOrNull(oldDate) ?: return oldDate
        return getDateFormat(parsed)
    }

    /**
     * 将 ISO 8601 格式转为 yyyy-MM-dd HH:mm:ss。
     * 支持 LocalDateTime、带偏移、带 Z、纯日期。失败返回原串；空返回空串。
     */
    @JvmStatic
    fun dealDateTimeFormat(oldDate: String?): String {
        if (oldDate.isNullOrEmpty()) return ""
        val parsed = parseIsoOrNull(oldDate) ?: return oldDate
        return getDateTimeFormat(parsed)
    }

    /**
     * 解析常见 ISO-8601 字符串为 Date（系统默认时区解释无偏移时间）。
     * 支持：`2024-01-01T12:00:00`、`2024-01-01T12:00:00Z`、
     * `2024-01-01T12:00:00+08:00`、`2024-01-01`。失败返回 null。
     */
    @JvmStatic
    fun parseIsoOrNull(iso: String?): Date? {
        if (iso.isNullOrEmpty()) return null
        val text = iso.trim()
        return try {
            if (text.endsWith("Z") || text.contains("+") || text.lastIndexOf('-') > 10) {
                try {
                    Date.from(OffsetDateTime.parse(text).toInstant())
                } catch (ignored: DateTimeParseException) {
                    Date.from(Instant.parse(text))
                }
            } else if (text.length <= 10) {
                toDate(LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE))
            } else {
                toDate(LocalDateTime.parse(text, DateTimeFormatter.ISO_LOCAL_DATE_TIME))
            }
        } catch (e: DateTimeParseException) {
            null
        }
    }

    /** 将 Date 转为 ISO_LOCAL_DATE_TIME 字符串（无偏移）。null 返回空串。 */
    @JvmStatic
    fun toIsoLocalDateTime(date: Date?): String {
        if (date == null) return ""
        return toLocalDateTime(date)?.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) ?: ""
    }

    /** 将 Date 转为带系统默认时区偏移的 ISO 字符串。null 返回空串。 */
    @JvmStatic
    fun toIso(date: Date?): String {
        if (date == null) return ""
        return ZonedDateTime.ofInstant(date.toInstant(), SYSTEM_ZONE)
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
    }

    // ========================= 时长格式化 =========================

    /** 将毫秒数格式化为 "XX时XX分XX秒" 格式。 */
    @JvmStatic
    fun formatDuration(milliseconds: Long): String {
        if (milliseconds <= 0) return "0秒"
        val totalSeconds = milliseconds / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        val sb = StringBuilder()
        if (hours > 0) sb.append(hours).append("时")
        if (minutes > 0 || hours > 0) sb.append(minutes).append("分")
        sb.append(seconds).append("秒")
        return sb.toString()
    }

    /** 将毫秒数格式化为 "XX时XX分" 格式（省略秒）。 */
    @JvmStatic
    fun formatDurationWithoutSeconds(milliseconds: Long): String {
        if (milliseconds <= 0) return "0分"
        val totalSeconds = milliseconds / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val sb = StringBuilder()
        if (hours > 0) sb.append(hours).append("时")
        sb.append(minutes).append("分")
        return sb.toString()
    }

    /** 将毫秒数格式化为 "HH:mm:ss" 格式。 */
    @JvmStatic
    fun formatDurationAsTime(milliseconds: Long): String {
        if (milliseconds <= 0) return "00:00:00"
        val totalSeconds = milliseconds / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
    }

    /** 将毫秒数格式化为智能格式（自动选择显示精度）。 */
    @JvmStatic
    fun formatDurationSmart(milliseconds: Long): String {
        if (milliseconds <= 0) return "0秒"
        val totalSeconds = milliseconds / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return when {
            hours > 0 -> String.format(Locale.getDefault(), "%d时%d分", hours, minutes)
            minutes > 0 -> String.format(Locale.getDefault(), "%d分%d秒", minutes, seconds)
            else -> String.format(Locale.getDefault(), "%d秒", seconds)
        }
    }

    /** 将毫秒数格式化为带「天」的时长，例如 "1天2时3分"。 */
    @JvmStatic
    fun formatDurationWithDays(milliseconds: Long): String {
        if (milliseconds <= 0) return "0秒"
        val totalSeconds = milliseconds / 1000
        val days = totalSeconds / 86400
        val hours = (totalSeconds % 86400) / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        val sb = StringBuilder()
        if (days > 0) sb.append(days).append("天")
        if (hours > 0 || days > 0) sb.append(hours).append("时")
        if (minutes > 0 || hours > 0 || days > 0) sb.append(minutes).append("分")
        if (days == 0L && hours == 0L) sb.append(seconds).append("秒")
        return sb.toString()
    }

    // ========================= java.time 转换（含 null 安全） =========================

    /** 将 Date 转为 [LocalDateTime]（系统默认时区）。null 返回 null。 */
    @JvmStatic
    fun toLocalDateTime(date: Date?): LocalDateTime? {
        if (date == null) return null
        return date.toInstant().atZone(SYSTEM_ZONE).toLocalDateTime()
    }

    /** 将 Date 转为 [LocalDateTime]（指定时区）。null 返回 null。 */
    @JvmStatic
    fun toLocalDateTime(date: Date?, zoneId: ZoneId?): LocalDateTime? {
        if (date == null) return null
        val zone = zoneId ?: SYSTEM_ZONE
        return date.toInstant().atZone(zone).toLocalDateTime()
    }

    /** 将 Date 转为 [LocalDate]（系统默认时区）。null 返回 null。 */
    @JvmStatic
    fun toLocalDate(date: Date?): LocalDate? {
        if (date == null) return null
        return date.toInstant().atZone(SYSTEM_ZONE).toLocalDate()
    }

    /** 将 Date 转为 [LocalDate]（指定时区）。null 返回 null。 */
    @JvmStatic
    fun toLocalDate(date: Date?, zoneId: ZoneId?): LocalDate? {
        if (date == null) return null
        val zone = zoneId ?: SYSTEM_ZONE
        return date.toInstant().atZone(zone).toLocalDate()
    }

    /** 将 [LocalDateTime] 转为 Date（系统默认时区）。null 返回 null。 */
    @JvmStatic
    fun toDate(localDateTime: LocalDateTime?): Date? {
        if (localDateTime == null) return null
        return Date.from(localDateTime.atZone(SYSTEM_ZONE).toInstant())
    }

    /** 将 [LocalDateTime] 转为 Date（指定时区）。null 返回 null。 */
    @JvmStatic
    fun toDate(localDateTime: LocalDateTime?, zoneId: ZoneId?): Date? {
        if (localDateTime == null) return null
        val zone = zoneId ?: SYSTEM_ZONE
        return Date.from(localDateTime.atZone(zone).toInstant())
    }

    /** 将 [LocalDate] 转为 Date（当天 00:00:00，系统默认时区）。null 返回 null。 */
    @JvmStatic
    fun toDate(localDate: LocalDate?): Date? {
        if (localDate == null) return null
        return Date.from(localDate.atStartOfDay(SYSTEM_ZONE).toInstant())
    }

    /** 将 [LocalDate] 转为 Date（当天 00:00:00，指定时区）。null 返回 null。 */
    @JvmStatic
    fun toDate(localDate: LocalDate?, zoneId: ZoneId?): Date? {
        if (localDate == null) return null
        val zone = zoneId ?: SYSTEM_ZONE
        return Date.from(localDate.atStartOfDay(zone).toInstant())
    }

    // ========================= 内部解析 =========================

    /**
     * 按 pattern 解析字符串为 Date。
     * 优先按 LocalDateTime 解析；失败则按 LocalDate（当天 00:00:00）。
     */
    private fun parseToDate(strDate: String?, format: String?): Date {
        if (strDate.isNullOrEmpty()) {
            throw DateTimeParseException("empty date string", strDate ?: "", 0)
        }
        if (format.isNullOrEmpty()) {
            throw DateTimeParseException("empty format", strDate, 0)
        }
        val formatter = DateTimeFormatter.ofPattern(format, Locale.getDefault())
        val hasTime = format.indexOf('H') >= 0
                || format.indexOf('h') >= 0
                || format.indexOf('m') >= 0
                || format.indexOf('s') >= 0
                || format.indexOf('S') >= 0
                || format.indexOf('a') >= 0
                || format.indexOf('K') >= 0
                || format.indexOf('k') >= 0
        return if (hasTime) {
            try {
                toDate(LocalDateTime.parse(strDate, formatter))
                    ?: throw DateTimeParseException("parse failed", strDate, 0)
            } catch (ex: DateTimeParseException) {
                toDate(
                    LocalDate.parse(
                        strDate,
                        DateTimeFormatter.ofPattern(stripTimePattern(format), Locale.getDefault())
                    )
                ) ?: throw DateTimeParseException("parse failed", strDate, 0)
            }
        } else {
            try {
                toDate(LocalDate.parse(strDate, formatter))
                    ?: throw DateTimeParseException("parse failed", strDate, 0)
            } catch (ex: DateTimeParseException) {
                toDate(LocalDateTime.parse(strDate, formatter))
                    ?: throw DateTimeParseException("parse failed", strDate, 0)
            }
        }
    }

    /** 粗略去掉 pattern 中的时间部分，用于回退解析纯日期。 */
    private fun stripTimePattern(format: String): String {
        val cleaned = format
            .replace(Regex("[HhKksSaS]+"), "")
            .replace(Regex("[:：.\\s]+$"), "")
            .replace(Regex("[:：]\\s*$"), "")
            .trim()
        return if (cleaned.isEmpty()) DEFAULT_FORMAT_DATE else cleaned
    }
}
