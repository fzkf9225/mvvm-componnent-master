package io.coderf.arklab.core.network

import io.coderf.arklab.common.api.ApiRetrofit
import io.coderf.arklab.common.api.BaseApiService
import io.coderf.arklab.common.base.BaseException
import io.coderf.arklab.core.bean.RequestResult
import io.coderf.arklab.core.bean.RetryPolicy
import io.coderf.arklab.core.request.AppError
import io.reactivex.rxjava3.core.Observable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger

/**
 * [BaseNetworkRepository]：写操作不退避、鉴权重试封顶、协程超时映射。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/18 16:21
 */
class BaseNetworkRepositoryTest {

    @Test
    fun writeRequest_doesNotRetryTransientFailure() = runBlocking {
        val attempts = AtomicInteger(0)
        val repo = BaseNetworkRepository(StubApiService())
        val results = repo.request(allowTransientRetry = false) {
            attempts.incrementAndGet()
            throw SocketTimeoutException("timeout")
        }.toList()

        assertEquals(1, attempts.get())
        assertEquals(1, results.size)
        assertTrue(results[0] is RequestResult.Error)
        assertTrue((results[0] as RequestResult.Error).error is AppError.Timeout)
    }

    @Test
    fun authFailure_refreshesOnceThenStops() = runBlocking {
        val attempts = AtomicInteger(0)
        val refresher = FakeTokenRefresher()
        val repo = BaseNetworkRepository(StubApiService(), refresher)
        val results = repo.request {
            attempts.incrementAndGet()
            throw BaseException("token expired", "401")
        }.toList()

        assertEquals(1, refresher.refreshCount.get())
        assertEquals(2, attempts.get())
        assertTrue(results.single() is RequestResult.Error)
        val error = (results.single() as RequestResult.Error).error
        assertTrue(error is AppError.Business)
        assertEquals("401", (error as AppError.Business).code)
    }

    @Test
    fun timeoutMs_mapsToTimeoutError() = runBlocking {
        val repo = BaseNetworkRepository(StubApiService())
        val results = repo.request(
            retryPolicy = RetryPolicy.None,
            timeoutMs = 20L
        ) {
            delay(200L)
            "ok"
        }.toList()

        assertTrue(results.single() is RequestResult.Error)
        assertTrue((results.single() as RequestResult.Error).error is AppError.Timeout)
    }

    @Test
    fun transientFailure_retriesWhenAllowed() = runBlocking {
        val attempts = AtomicInteger(0)
        val repo = BaseNetworkRepository(StubApiService())
        val results = repo.request(
            retryPolicy = RetryPolicy(maxRetries = 1, initialDelayMs = 0, maxDelayMs = 0),
            allowTransientRetry = true
        ) {
            if (attempts.incrementAndGet() == 1) {
                throw SocketTimeoutException("timeout")
            }
            "ok"
        }.toList()

        assertEquals(2, attempts.get())
        assertEquals("ok", (results.single() as RequestResult.Success).data)
    }

    /**
     * 单测用不访问网络的 [BaseApiService]；[getRetrofit] 返回 null，鉴权仅走构造传入的刷新器。
     */
    private class StubApiService : BaseApiService {
        override fun getRetrofit(): ApiRetrofit? = null

        override fun setRetrofit(retrofit: ApiRetrofit?) = Unit

        override fun downloadFile(fileUrl: String): Observable<ResponseBody> = Observable.never()

        override fun downloadFile(range: String, fileUrl: String): Observable<ResponseBody> =
            Observable.never()
    }

    /**
     * 始终把业务码 401 视为可刷新；刷新只计数，不打真实接口。
     */
    private class FakeTokenRefresher : TokenRefresher {
        val refreshCount = AtomicInteger(0)

        override suspend fun shouldRefresh(throwable: Throwable): Boolean = isAuthFailure(throwable)

        override suspend fun refresh() {
            refreshCount.incrementAndGet()
        }

        override fun isAuthFailure(throwable: Throwable): Boolean {
            return throwable is BaseException && throwable.errorCode == "401"
        }
    }
}
