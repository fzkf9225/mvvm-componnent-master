package io.coderf.arklab.common.impl;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import io.coderf.arklab.common.api.ApiRetrofit;
import io.coderf.arklab.core.network.upload.MultipartUploader;
import io.coderf.arklab.core.network.upload.OssUploader;
import io.coderf.arklab.core.network.upload.Uploader;
import io.coderf.arklab.core.network.upload.UploaderKeys;

/**
 * 装饰 Retrofit ApiService：承接 getRetrofit / Uploader 工厂，其余转发原生代理。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2025/7/29 14:15
 * @updated 2026/12/17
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
            case "multipartUploader" -> {
                return createMultipartUploader();
            }
            case "ossUploader" -> {
                return createOssUploader();
            }
            case "uploader" -> {
                String key = args != null && args.length > 0 ? String.valueOf(args[0]) : null;
                return resolveUploader(key);
            }
        }
        return method.invoke(retrofitProxy, args);
    }

    private Uploader createMultipartUploader() {
        return new MultipartUploader(apiRetrofit);
    }

    private Uploader createOssUploader() {
        return new OssUploader(apiRetrofit);
    }

    private Uploader resolveUploader(String key) {
        if (key == null || key.isEmpty() || UploaderKeys.MULTIPART.equals(key)) {
            return createMultipartUploader();
        }
        if (UploaderKeys.OSS.equals(key)) {
            return createOssUploader();
        }
        Uploader registered = apiRetrofit.getUploader(key);
        if (registered == null) {
            throw new IllegalStateException(
                    "No Uploader for key=" + key + "；请 ApiRetrofit.registerUploader 或使用 multipart/oss"
            );
        }
        return registered;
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
