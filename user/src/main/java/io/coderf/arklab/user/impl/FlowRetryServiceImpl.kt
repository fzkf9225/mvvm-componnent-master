package io.coderf.arklab.user.impl

import io.coderf.arklab.core.network.api.ApiRetrofit
import io.coderf.arklab.common.api.ConstantsHelper
import io.coderf.arklab.common.base.BaseException
import io.coderf.arklab.common.utils.log.LogUtil
import io.coderf.arklab.core.network.TokenRefresher
import io.coderf.arklab.user.api.UserAccountHelper
import io.coderf.arklab.user.api.UserApiService
import kotlinx.coroutines.CompletableDeferred
import retrofit2.HttpException
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Token 刷新实现：[TokenRefresher]。
 *
 * Single-Flight：[CompletableDeferred] 多路 await，等价 RxJava `share()`，
 * 避免并发 401 时重复消费 refresh_token。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @updated 2026/12/15
 */
@Singleton
class FlowRetryServiceImpl @Inject constructor(
    private val userApiService: UserApiService
) : TokenRefresher {
    /** 最大重试次数 */
    private val maxRetries = ConstantsHelper.RETRY_WHEN_MAX_COUNT
    /** 当前重试次数 */
    private val retryCount = AtomicInteger(0)
    /** 刷新Token锁 */
    private val refreshFlightLock = Any()

    @Volatile
    private var refreshFlight: CompletableDeferred<Unit>? = null

    override suspend fun shouldRefresh(throwable: Throwable): Boolean {
        return when {
            isAuthFailure(throwable) -> {
                val count = retryCount.incrementAndGet()
                LogUtil.logger(ApiRetrofit.TAG, "第 $count 次鉴权重试：$throwable")
                if (count <= maxRetries) {
                    true
                } else {
                    resetRetryState()
                    false
                }
            }
            else -> {
                // 非鉴权失败：不刷 token。不再打「不满足鉴权重试条件」——易被误认为解析失败或要跳登录。
                false
            }
        }
    }

    override fun isAuthFailure(throwable: Throwable): Boolean {
        return when (throwable) {
            is BaseException -> UserAccountHelper.isLoginPast(throwable.errorCode)
            is HttpException -> throwable.code() == 401
            else -> {
                val cause = throwable.cause
                cause != null && cause !== throwable && isAuthFailure(cause)
            }
        }
    }

    override suspend fun refresh() {
        val existing: CompletableDeferred<Unit>?
        val created: CompletableDeferred<Unit>?
        synchronized(refreshFlightLock) {
            val inFlight = refreshFlight
            if (inFlight != null) {
                existing = inFlight
                created = null
            } else {
                val flight = CompletableDeferred<Unit>()
                refreshFlight = flight
                existing = null
                created = flight
            }
        }

        if (existing != null) {
            LogUtil.logger(ApiRetrofit.TAG, "refresh single-flight: reuse in-flight refresh")
            existing.await()
            return
        }

        val flight = checkNotNull(created) { "refresh flight must exist after single-flight create" }
        try {
            LogUtil.logger(ApiRetrofit.TAG, "refresh single-flight: start new refresh")
            doRefreshToken()
            flight.complete(Unit)
        } catch (e: Exception) {
            flight.completeExceptionally(e)
            throw e
        } finally {
            synchronized(refreshFlightLock) {
                if (refreshFlight === flight) {
                    refreshFlight = null
                }
            }
        }
    }

    private suspend fun doRefreshToken() {
        LogUtil.logger(
            ApiRetrofit.TAG,
            "Refreshing token... Attempt ${retryCount.get()}/$maxRetries"
        )
        UserAccountHelper.saveLoginPast(false)

        val tokenBean = userApiService.refreshTokenSuspend(UserAccountHelper.getRefreshToken())
        val access = tokenBean.access_token
        val refresh = tokenBean.refresh_token
        require(!access.isNullOrBlank()) { "refresh access_token missing" }
        require(!refresh.isNullOrBlank()) { "refresh refresh_token missing" }
        UserAccountHelper.setToken(access)
        UserAccountHelper.setRefreshToken(refresh)

        val userInfo = userApiService.getUserInfoSuspend()
        require(userInfo.id.isNotBlank()) { "refresh userInfo.id missing" }
        UserAccountHelper.saveLoginState(userInfo, true)
        resetRetryState()
        LogUtil.logger(ApiRetrofit.TAG, "Token refreshed successfully")
    }

    private fun resetRetryState() {
        retryCount.set(0)
    }
}
