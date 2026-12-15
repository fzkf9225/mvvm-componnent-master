package io.coderf.arklab.base.module

import android.app.Application
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.coderf.arklab.base.api.AppPropertiesConfig
import io.coderf.arklab.base.api.FileApiService
import io.coderf.arklab.common.api.ApiRetrofit
import io.coderf.arklab.common.bean.Code.ResponseCode
import io.coderf.arklab.common.inter.ErrorService
import io.coderf.arklab.core.network.TokenRefresher

/**
 * 系统Api服务依赖注入模块
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2024/9/26 14:53
 */
@Module //必须配置的注解，表示这个对象是Module的配置规则
@InstallIn(SingletonComponent::class) //表示这个module中的配置是用来注入到Activity中的
class FileApiServiceModule {

    @Provides
    fun provideMinioApiService(
        application: Application,
        appPropertiesConfig: AppPropertiesConfig,
        errorService: ErrorService,
        tokenRefresher: TokenRefresher
    ): FileApiService {
        return ApiRetrofit.Builder(application)
            .setSingleInstance(false)
            .setBaseUrl(appPropertiesConfig.baseUrl)
            .setProtocolVersion(appPropertiesConfig.protocolVersion)
            .setErrorService(errorService)
            .setTokenRefresher(tokenRefresher)
            .setSuccessCode(ResponseCode.SUCCESS)
            .builder()
            .getApiService(FileApiService::class.java)
    }

}

