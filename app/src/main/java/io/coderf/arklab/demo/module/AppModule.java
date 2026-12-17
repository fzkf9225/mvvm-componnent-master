package io.coderf.arklab.demo.module;

import android.app.Application;

import javax.inject.Singleton;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import io.coderf.arklab.base.api.AppPropertiesConfig;
import io.coderf.arklab.base.network.MockSignCalculator;
import io.coderf.arklab.common.api.ApiRetrofit;
import io.coderf.arklab.common.inter.ErrorService;
import io.coderf.arklab.common.inter.RetryService;
import io.coderf.arklab.core.network.processor.ProgressRequestProcessor;
import io.coderf.arklab.core.network.processor.SignRequestProcessor;
import io.coderf.arklab.core.network.TokenRefresher;
import io.coderf.arklab.core.network.processor.TraceIdRequestProcessor;
import io.coderf.arklab.demo.api.ApiServiceHelper;
import io.coderf.arklab.ui.api.FileApiService;

/**
 * 网络 API 绑定；baseUrl 等来自注入的 {@link AppPropertiesConfig}。
 * <p>
 * 上传：只注入一次 {@link FileApiService}，经 ApiServiceWrapper 取 Uploader，
 * 勿再单独 Provide UploadClient。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @created 2024/9/26 14:53
 */
@Module
@InstallIn(SingletonComponent.class)
public class AppModule {

    @Provides
    public ApiServiceHelper provideApiServiceHelper(
            Application application,
            AppPropertiesConfig config,
            ErrorService errorService,
            RetryService retryService,
            TokenRefresher tokenRefresher
    ) {
        return new ApiRetrofit
                .Builder(application)
                .setSingleInstance(false)
                .setBaseUrl(config.getBaseUrl())
                .setProtocolVersion(config.getProtocolVersion())
                .addRequestProcessor(new TraceIdRequestProcessor())
                .addRequestProcessor(new SignRequestProcessor(new MockSignCalculator(config.getAppId())))
                .setRetryService(retryService)
                .setTokenRefresher(tokenRefresher)
                .setErrorService(errorService)
                .builder()
                .getApiService(ApiServiceHelper.class);
    }

    /**
     * 文件服 ApiService（Minio 等）；上传经 {@code multipartUploader()}，与业务请求共用本客户端。
     */
    @Provides
    @Singleton
    public FileApiService provideFileApiService(
            Application application,
            AppPropertiesConfig config,
            RetryService retryService,
            TokenRefresher tokenRefresher,
            ErrorService errorService
    ) {
        String fileBaseUrl = config.getFileBaseUrl();
        String baseUrl = (fileBaseUrl == null || fileBaseUrl.isEmpty())
                ? config.getBaseUrl()
                : fileBaseUrl;
        return new ApiRetrofit
                .Builder(application)
                .setSingleInstance(false)
                .setBaseUrl(baseUrl)
                .setJumpAutoParse(true)
                .setProtocolVersion(config.getProtocolVersion())
                .addRequestProcessor(new TraceIdRequestProcessor())
                .addRequestProcessor(new ProgressRequestProcessor())
                .addRequestProcessor(new SignRequestProcessor(new MockSignCalculator(config.getAppId())))
                .setTimeOut(30)
                .setRetryService(retryService)
                .setErrorService(errorService)
                .setTokenRefresher(tokenRefresher)
                .builder()
                .getApiService(FileApiService.class);
    }
}
