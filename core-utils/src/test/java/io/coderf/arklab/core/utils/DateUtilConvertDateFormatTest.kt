package io.coderf.arklab.core.utils

import io.coderf.arklab.core.utils.ext.convertDateFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * [DateUtil.convertDateFormat] 与字符串扩展的格式互转用例。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/31 16:25
 */
class DateUtilConvertDateFormatTest {

    @Test
    fun convertDateFormat_fromDateTimeToDate() {
        assertEquals(
            "2026-12-31",
            DateUtil.convertDateFormat(
                "2026-12-31 16:25:00",
                DateUtil.DEFAULT_DATE_TIME_FORMAT,
                DateUtil.DEFAULT_FORMAT_DATE,
            ),
        )
    }

    @Test
    fun convertDateFormat_fromDateTimeToHourMinute() {
        assertEquals(
            "16:25",
            DateUtil.convertDateFormat(
                "2026-12-31 16:25:00",
                DateUtil.DEFAULT_DATE_TIME_FORMAT,
                DateUtil.DEFAULT_HOUR_FORMAT_TIME,
            ),
        )
    }

    @Test
    fun convertDateFormat_blankReturnsEmpty() {
        assertEquals("", DateUtil.convertDateFormat(null))
        assertEquals("", DateUtil.convertDateFormat(""))
    }

    @Test
    fun convertDateFormat_parseFailReturnsOriginal() {
        assertEquals("not-a-date", DateUtil.convertDateFormat("not-a-date"))
    }

    @Test
    fun convertDateFormatOrNull_parseFailReturnsNull() {
        assertNull(DateUtil.convertDateFormatOrNull("not-a-date"))
        assertNull(DateUtil.convertDateFormatOrNull(null))
    }

    @Test
    fun stringConvertDateFormat_delegatesToDateUtil() {
        assertEquals(
            "12-31",
            "2026-12-31 16:25:00".convertDateFormat(
                DateUtil.DEFAULT_DATE_TIME_FORMAT,
                "MM-dd",
            ),
        )
    }
}
