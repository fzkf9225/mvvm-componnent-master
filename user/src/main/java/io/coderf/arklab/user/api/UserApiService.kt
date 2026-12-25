package io.coderf.arklab.user.api

import io.coderf.arklab.core.network.api.BaseApiService
import io.coderf.arklab.userapi.bean.UserInfo
import io.coderf.arklab.user.bean.GraphicVerificationCodeBean
import io.coderf.arklab.user.bean.RequestLoginBean
import io.coderf.arklab.user.bean.TokenBean
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

/**
 * UserApiService 接口。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2023/4/25 13:08
 */
interface UserApiService : BaseApiService {
    /**
     * 获取token
     */
    /**
     * 获取token
     */
    @POST("user/loginApp")
    suspend fun getTokenSuspend(@Body requestLoginBean: RequestLoginBean): TokenBean

    @GET("code/getCode")
    suspend fun getImageCodeSuspend(@Query("num") randomNumber: String): GraphicVerificationCodeBean

    /**
     * 获取token
     */
    /**
     * 获取token
     */
    @POST("auth/refresh-token")
    @FormUrlEncoded
    suspend fun refreshTokenSuspend(
        @Field("refreshToken") refreshToken: String?
    ): TokenBean

    /**
     * 获取token
     */
    @GET("user/getLoginUserInfo")
    suspend fun getUserInfoSuspend(): UserInfo

    @GET("user/logoutApp")
    suspend fun logoutSuspend(): Any?
}
