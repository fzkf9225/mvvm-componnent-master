package io.coderf.arklab.core.network.impl;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import io.coderf.arklab.core.network.api.ApiRetrofit;

/**
 * 装饰 Retrofit ApiService：承接 getRetrofit，以及 FileApiService.uploader，其余转发原生代理。
 *
 * @author fz
 * @version 1.2
 * @since 1.0
 * @created 2025/7/29 14:15
 * @updated 2026/12/18
 */
public class ApiServiceWrapper<T> implements InvocationHandler {
    private final T retrofitProxy;
    private final ApiRetrofit apiRetrofit;

    private ApiServiceWrapper(T retrofitProxy, ApiRetrofit apiRetrofit) {
        this.retrofitProxy = retrofitProxy;
        this.apiRetrofit = apiRetrofit;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        String name = method.getName();
        switch (name) {
            case "getRetrofit" -> {
                return apiRetrofit;
            }
            case "setRetrofit" ->
                    throw new UnsupportedOperationException("Cannot set Retrofit on a wrapped service");
            case "uploader" -> {
                return apiRetrofit.getUploader();
            }
        }
        return method.invoke(retrofitProxy, args);
    }

    @SuppressWarnings("unchecked")
    public static <T> T wrap(T retrofitProxy, ApiRetrofit apiRetrofit, Class<T> serviceClass) {
        return (T) Proxy.newProxyInstance(
                serviceClass.getClassLoader(),
                new Class<?>[]{serviceClass},
                new ApiServiceWrapper<>(retrofitProxy, apiRetrofit)
        );
    }
}
