package io.coderf.arklab.user.module;

import android.app.Application;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import io.coderf.arklab.base.api.AppPropertiesConfig;
import io.coderf.arklab.base.network.MockSignCalculator;
import io.coderf.arklab.core.network.api.ApiRetrofit;
import io.coderf.arklab.common.inter.ErrorService;
import io.coderf.arklab.common.utils.log.LogUtil;
import io.coderf.arklab.core.network.processor.SignRequestProcessor;
import io.coderf.arklab.core.network.processor.TraceIdRequestProcessor;
import io.coderf.arklab.user.api.UserApiService;

/**
 * 用户 API 绑定。
 * <p>
 * 注意：{@link UserApiService} 客户端<strong>不</strong>挂载 TokenRefresher / RetryService，
 * 避免 refresh-token 请求再触发鉴权刷新形成递归；业务仓库通过所属 ApiService 的
 * Builder 上 {@code setTokenRefresher} 完成无感刷新。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/9/1 22:51
 */
@Module
@InstallIn(SingletonComponent.class)
public class UserModule {

    @Provides
    public UserApiService provideUserApiService(
            Application application,
            AppPropertiesConfig config,
            ErrorService errorService
    ) {
        if (application == null) {
            throw new IllegalArgumentException("UserModule Application must not be null");
        }
        if (config == null) {
            throw new IllegalArgumentException("UserModule AppPropertiesConfig must not be null");
        }
        String baseUrl = config.getBaseUrl();
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("UserModule baseUrl must not be null or blank");
        }
        LogUtil.logger(ApiRetrofit.TAG, "登录baseUrl:" + baseUrl);
        return new ApiRetrofit
                .Builder(application)
                .setSingleInstance(false)
                .setBaseUrl(baseUrl)
                .setProtocolVersion(config.getProtocolVersion())
                .addRequestProcessor(new TraceIdRequestProcessor())
                .addRequestProcessor(new SignRequestProcessor(new MockSignCalculator(config.getAppId())))
                .setErrorService(errorService)
                .setTimeOut(15)
                .builder()
                .getApiService(UserApiService.class);
    }
}
