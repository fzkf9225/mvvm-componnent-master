package io.coderf.arklab.base.module

import android.app.Application
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.coderf.arklab.base.api.AppPropertiesConfig
import io.coderf.arklab.core.network.api.ApiRetrofit
import io.coderf.arklab.common.bean.Code.ResponseCode
import io.coderf.arklab.common.inter.ErrorService
import io.coderf.arklab.core.network.TokenRefresher
import io.coderf.arklab.core.network.api.FileApiService
import io.coderf.arklab.core.network.processor.ProgressRequestProcessor
import io.coderf.arklab.core.network.upload.MultipartUploader

/**
 * 系统Api服务依赖注入模块
 *
 * 文件服 Uploader 在此指定：默认 [MultipartUploader]；对象存储改为 `::OssUploader`，
 * 自定义实现则 `setUploader { MyUploader(it) }` 或注入已构造实例。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2024/9/26 14:53
 * @updated 2026/12/18
 */
@Module //必须配置的注解，表示这个对象是Module的配置规则
@InstallIn(SingletonComponent::class) //表示这个module中的配置是用来注入到Activity中的
class FileApiServiceModule {

    @Provides
    fun provideFileApiService(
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
            .setJumpAutoParse(true)
            .addRequestProcessor(ProgressRequestProcessor())
            .setUploader(::MultipartUploader)
            .builder()
            .getApiService(FileApiService::class.java)
    }

}
