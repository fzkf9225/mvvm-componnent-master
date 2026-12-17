package io.coderf.arklab.common.api;


import io.coderf.arklab.core.network.upload.Uploader;
import io.reactivex.rxjava3.core.Observable;
import okhttp3.ResponseBody;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Streaming;
import retrofit2.http.Url;

/**
 * API 基接口：由 {@link ApiRetrofit#getApiService} 经 {@link io.coderf.arklab.common.impl.ApiServiceWrapper}
 * 装饰后提供 {@link #getRetrofit()} 与 Uploader 工厂方法。
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2019/7/30
 * @updated 2026/12/17
 */
public interface BaseApiService {

    /**
     * 获取创建本 API 接口的 {@link ApiRetrofit} 实例。
     * <p>
     * 由 {@code ApiRetrofit.getApiService} 返回的动态代理对象承接本方法，
     * 直接调用 Retrofit 原生代理会抛出异常。
     *
     * @return 绑定本接口的 ApiRetrofit 实例
     */
    ApiRetrofit getRetrofit();

    /**
     * 设置本 API 接口绑定的 {@link ApiRetrofit} 实例。
     *
     * @param retrofit ApiRetrofit 实例
     */
    void setRetrofit(ApiRetrofit retrofit);

    /**
     * 业务服务器 multipart 上传（共用本 ApiRetrofit 的 OkHttp / Converter）。
     */
    Uploader multipartUploader();

    /**
     * OSS / MinIO 直传（不走 OkHttp 鉴权链）。
     */
    Uploader ossUploader();

    /**
     * 按 key 取已在 {@link ApiRetrofit} 上注册的扩展 Uploader。
     *
     * @param key 注册名
     */
    Uploader uploader(String key);

    /**
     * 大文件官方建议用 @Streaming 来进行注解，不然会出现IO异常，小文件可以忽略不注入
     *
     * @param fileUrl 文件路径地址
     * @return 观察者
     */
    @Streaming
    @GET
    Observable<ResponseBody> downloadFile(@Url String fileUrl);

    /**
     * 大文件官方建议用 @Streaming 来进行注解，不然会出现IO异常，小文件可以忽略不注入
     *
     * @param fileUrl 文件路径地址
     * @return 观察者
     */
    @Streaming
    @GET
    Observable<ResponseBody> downloadFile(@Header("Range") String range, @Url String fileUrl);

}
