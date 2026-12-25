package io.coderf.arklab.core.network.api;

/** Base contract for Retrofit services created by {@link ApiRetrofit}. */
public interface BaseApiService {
    ApiRetrofit getRetrofit();
    void setRetrofit(ApiRetrofit retrofit);
}
