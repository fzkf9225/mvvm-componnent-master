package io.coderf.arklab.demo.module;

import android.app.Application;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import io.coderf.arklab.base.api.AppPropertiesConfig;
import io.coderf.arklab.base.network.MockSignCalculator;
import io.coderf.arklab.common.api.ApiRetrofit;
import io.coderf.arklab.common.inter.ErrorService;
import io.coderf.arklab.common.inter.RetryService;
import io.coderf.arklab.core.network.processor.SignRequestProcessor;
import io.coderf.arklab.core.network.TokenRefresher;
import io.coderf.arklab.core.network.processor.TraceIdRequestProcessor;
import io.coderf.arklab.demo.api.ApiServiceHelper;

/**
 * 网络 API 绑定；baseUrl 等来自注入的 {@link AppPropertiesConfig}。
 * <p>
 * 文件服 FileApiService 由 base 的 FileApiServiceModule 提供，
 * Uploader 在该 Module 的 ApiRetrofit.Builder.setUploader 指定，勿再单独 Provide UploadClient。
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
}
