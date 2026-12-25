package io.coderf.arklab.core.network.impl

import io.coderf.arklab.common.base.BaseException
import io.coderf.arklab.common.bean.Code.ResponseCode
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/**
 * [DefaultExceptionConverter]：超时、HTTP 401 与业务 errorBody 解析。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/18 16:21
 */
class DefaultExceptionConverterTest {

    private val converter = DefaultExceptionConverter()

    @Test
    fun timeoutCancellation_mapsToTimeoutCode() {
        val timeout = timeoutException()
        val converted = converter.convert(timeout)
        assertEquals(BaseException.ErrorType.CONNECT_TIMEOUT.code, converted.errorCode)
    }

    @Test
    fun http401WithoutBody_mapsToTokenErrorCode() {
        val converted = converter.convert(httpException(401, ""))
        assertEquals(ResponseCode.TOKEN_ERROR, converted.errorCode)
        assertEquals(BaseException.ErrorType.TOKEN_ERROR.msg, converted.errorMsg)
    }

    @Test
    fun httpErrorBody_prefersBusinessMessageAndCode() {
        val converted = converter.convert(
            httpException(500, """{"code":"1501","msg":"库存不足"}""")
        )
        assertEquals("1501", converted.errorCode)
        assertEquals("库存不足", converted.errorMsg)
    }

    @Test
    fun http500WithoutBody_staysNetworkError() {
        val converted = converter.convert(httpException(500, ""))
        assertEquals(BaseException.ErrorType.BAD_NETWORK.code, converted.errorCode)
    }

    @Test
    fun convertHttpFailure_parsesUploadBusinessBody() {
        val converted = converter.convertHttpFailure(
            500,
            """{"code":"1301","msg":"文件上传失败"}"""
        )
        assertEquals("1301", converted.errorCode)
        assertEquals("文件上传失败", converted.errorMsg)
    }

    @Test
    fun convertHttpFailure_401WithoutBody_mapsToTokenErrorCode() {
        val converted = converter.convertHttpFailure(401, "")
        assertEquals(ResponseCode.TOKEN_ERROR, converted.errorCode)
    }

    @Test
    fun convertHttpFailure_plainBody_keepsHttpCode() {
        val converted = converter.convertHttpFailure(503, "upstream unavailable")
        assertEquals("503", converted.errorCode)
        assertEquals("upstream unavailable", converted.errorMsg)
    }

    private fun httpException(code: Int, body: String): HttpException {
        val errorBody = body.toResponseBody("application/json; charset=UTF-8".toMediaType())
        return HttpException(Response.error<Any>(code, errorBody))
    }

    private fun timeoutException(): TimeoutCancellationException {
        try {
            runBlocking {
                withTimeout(1L) { delay(50L) }
            }
        } catch (e: TimeoutCancellationException) {
            return e
        }
        throw AssertionError("expected TimeoutCancellationException")
    }
}
