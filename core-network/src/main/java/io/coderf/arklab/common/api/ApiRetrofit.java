package io.coderf.arklab.common.api;

import android.content.Context;
import android.os.Build;
import android.text.TextUtils;

import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import io.coderf.arklab.common.base.BaseConverterFactory;
import io.coderf.arklab.common.impl.ApiServiceWrapper;
import io.coderf.arklab.common.inter.ErrorService;
import io.coderf.arklab.common.inter.RequestHeaderProvider;
import io.coderf.arklab.common.inter.RetryService;
import io.coderf.arklab.core.network.RequestProcessor;
import io.coderf.arklab.core.network.TokenRefresher;
import io.coderf.arklab.core.network.upload.MultipartUploader;
import io.coderf.arklab.core.network.upload.OssUploader;
import io.coderf.arklab.core.network.upload.Uploader;
import io.coderf.arklab.core.network.upload.UploaderFactory;
import io.coderf.arklab.common.utils.log.LogUtil;
import okhttp3.Headers;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import retrofit2.Converter;
import retrofit2.Retrofit;
import retrofit2.adapter.rxjava3.RxJava3CallAdapterFactory;

/**
 * Retrofit+okhttp初始化。
 *
 * <p>验签、TraceId、公共参数等请优先 {@link Builder#addRequestProcessor}；
 * {@link Builder#addInterceptor} 仅作 OkHttp 底层逃生口。框架不内置签名算法。</p>
 *
 * <p>请求头 / 改写扩展点：</p>
 * <ul>
 *   <li>构建期静态头：{@link Builder#setHeader} / {@link Builder#addHeader}</li>
 *   <li>业务半静态头：{@link Builder#setHeaderProvider}（{@link RequestHeaderProvider}）</li>
 *   <li>鉴权动态头：{@link Builder#setErrorService} → {@link ErrorService#defaultRequestHeader}</li>
 *   <li>TraceId / 公共参数 / 验签：{@link Builder#addRequestProcessor}</li>
 *   <li>证书固定 / Cookie / Cache 等客户端选项：{@link Builder#configureClient}</li>
 * </ul>
 *
 * @update 2026/4/21 10:18
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @updated 2026/12/18
 */
public class ApiRetrofit {
    public static final String TAG = ApiRetrofit.class.getSimpleName();
    private static volatile ApiRetrofit apiRetrofit;
    private static final Annotation[] EMPTY_ANNOTATIONS = new Annotation[0];

    private final Builder builder;
    /** 本实例绑定的 Uploader；首次 {@link #getUploader()} 时按 Builder 配置创建。 */
    private volatile Uploader uploader;

    private ApiRetrofit(Builder builder) {
        this.builder = builder;
    }

    public Builder getBuilder() {
        return builder;
    }

    /**
     * 本客户端绑定的上传执行器。
     * <p>优先 {@link Builder#setUploader(Uploader)} 实例，其次 {@link Builder#setUploader(UploaderFactory)}，
     * 都未设置时默认 {@link MultipartUploader}。</p>
     */
    public Uploader getUploader() {
        Uploader local = uploader;
        if (local != null) {
            return local;
        }
        synchronized (this) {
            if (uploader == null) {
                uploader = createBoundUploader();
            }
            return uploader;
        }
    }

    private Uploader createBoundUploader() {
        Uploader instance = builder.getUploader();
        if (instance != null) {
            return instance;
        }
        UploaderFactory factory = builder.getUploaderFactory();
        if (factory != null) {
            Uploader created = factory.create(this);
            if (created == null) {
                throw new IllegalStateException("UploaderFactory 返回 null");
            }
            return created;
        }
        return new MultipartUploader(this);
    }

    /** OSS 直传默认凭证（Builder#setOssOptions）。 */
    public OssUploader.OssOptions getOssOptions() {
        return builder.getOssOptions();
    }

    /**
     * 用本实例 {@link Converter.Factory} 将响应体转为 {@code type}（与 Retrofit API 同策略）。
     *
     * @throws IOException 转换失败
     * @throws IllegalStateException 无 Converter / 结果为 null
     */
    @SuppressWarnings("unchecked")
    public <T> T convertResponseBody(ResponseBody body, Type type) throws IOException {
        Converter.Factory factory = builder.getConverterFactory();
        Retrofit retrofit = builder.getRetrofit();
        if (factory == null || retrofit == null) {
            throw new IllegalStateException("ApiRetrofit Converter/Retrofit 尚未构建");
        }
        Converter<ResponseBody, T> converter =
                (Converter<ResponseBody, T>) factory.responseBodyConverter(
                        type, EMPTY_ANNOTATIONS, retrofit);
        if (converter == null) {
            throw new IllegalStateException("No response converter for " + type);
        }
        T data = converter.convert(body);
        if (data == null) {
            throw new IllegalStateException("Converter returned null for " + type);
        }
        return data;
    }

    /** 调试日志默认 peek 响应体上限（1MB） */
    public static final long DEFAULT_LOG_BODY_MAX_BYTES = 1024L * 1024L;

    public static void printLog(final Request request, final Response response) {
        printLog(request, response, DEFAULT_LOG_BODY_MAX_BYTES);
    }

    public static void printLog(final Request request, final Response response, long logBodyMaxBytes) {
        long peekBytes = logBodyMaxBytes > 0 ? logBodyMaxBytes : DEFAULT_LOG_BODY_MAX_BYTES;
        String traceId = Integer.toHexString(System.identityHashCode(request));
        StringBuilder logBuilder = new StringBuilder();
        logBuilder.append("--------------------Request Start--------------------").append("\n");
        logBuilder.append("Trace Id：").append(traceId).append("\n");
        logBuilder.append("Request Method：").append(request.method()).append("\n");
        logBuilder.append("Request Url：").append(request.url()).append("\n");

        // 格式化请求头
        Headers requestHeaders = request.headers();
        logBuilder.append("Request Headers：").append("\n");
        if (requestHeaders.size() > 0) {
            IntStream.range(0, requestHeaders.size()).forEach(i ->
                    logBuilder.append("  ")
                            .append(requestHeaders.name(i))
                            .append(": ")
                            .append(requestHeaders.value(i))
                            .append("\n"));
        } else {
            logBuilder.append("  {}").append("\n");
        }

        // 请求体 (Request Body) & 文件上传过滤
        RequestBody requestBody = request.body();
        if (requestBody != null) {
            String contentType = request.header("Content-Type");
            // 判断是否为文件上传或多部分表单
            if (requestBody instanceof okhttp3.MultipartBody ||
                    (contentType != null && contentType.contains("multipart/form-data"))) {
                logBuilder.append("Request Body：").append("[File/Multipart Data - Skip Printing]").append("\n");
            } else {
                try {
                    String body = bodyToString(requestBody);
                    if (!TextUtils.isEmpty(body)) {
                        logBuilder.append("Request Body：").append(body).append("\n");
                    } else {
                        logBuilder.append("Request Body：").append("Empty").append("\n");
                    }
                } catch (IOException e) {
                    logBuilder.append("Request Body Parse Error：").append(e.getMessage()).append("\n");
                }
            }
        } else {
            logBuilder.append("Request Body：").append("null").append("\n");
        }

        // 格式化响应头
        Headers responseHeaders = response.headers();
        logBuilder.append("Response Headers：").append("\n");
        if (responseHeaders.size() > 0) {
            IntStream.range(0, responseHeaders.size()).forEach(i ->
                    logBuilder.append("  ")
                            .append(responseHeaders.name(i))
                            .append(": ")
                            .append(responseHeaders.value(i))
                            .append("\n"));
        } else {
            logBuilder.append("  {}").append("\n");
        }

        try {
            ResponseBody responseBody = response.peekBody(peekBytes);
            String responseText = responseBody.string();
            logBuilder.append("Response Body：").append(responseText).append("\n");
            if (Config.getInstance().isResponseBodyLogConverterJson()) {
                ResponseBody responseJsonBody = response.peekBody(peekBytes);
                String jsonResponse = responseJsonBody.string();
                LogUtil.json(TAG, jsonResponse);
            }
        } catch (Exception e) {
            logBuilder.append("Response parse error：").append(e.getMessage()).append("\n");
        }
        logBuilder.append("--------------------Request End--------------------");
        LogUtil.logger(TAG, logBuilder.toString());
    }

    /** 调试日志用：读取可复读的 RequestBody 文本；one-shot / duplex 返回空串。 */
    public static String bodyToString(final RequestBody request) throws IOException {
        if (request == null || request.isDuplex() || request.isOneShot()) {
            return "";
        }
        Buffer buffer = new Buffer();
        request.writeTo(buffer);
        return buffer.readString(StandardCharsets.UTF_8);
    }

    public Retrofit getRetrofit() {
        return getBuilder().retrofit;
    }

    /**
     * 与 Retrofit 共用的 OkHttpClient（含 ErrorService / HeaderProvider / 业务拦截器）。
     * 上传栈应基于本客户端 {@code newBuilder()} 派生超时，勿另起裸客户端。
     */
    public OkHttpClient getOkHttpClient() {
        OkHttpClient c = getBuilder().getClient();
        if (c == null) {
            throw new IllegalStateException("ApiRetrofit OkHttpClient 尚未构建");
        }
        return c;
    }

    /**
     * Builder 上的 baseUrl（通常带或不带尾斜杠，由调用方规范化）。
     */
    public String getBaseUrl() {
        return getBuilder().getBaseUrl();
    }

    /**
     * 建造者模式，创建网络请求对象
     */
    public static class Builder {
        /**
         * 基础url
         */
        private String baseUrl;
        /**
         * 系统标识，在非单例的情况下使用，用来区分不同的请求头
         */
        private String system;
        /**
         * 接口协议版本，只是我们自己的版本不是http，为了方便做兼容
         */
        private String protocolVersion;
        /**
         * 是否上传app的基本信息作为请求头，默认为true
         */
        private boolean appInfo = true;
        /**
         * 是否上传手机的基本信息作为请求头，默认为false
         */
        private boolean mobileInfo = false;
        /**
         * 是否写入已废弃的 o-appMac / o-mediaDrmId（隐私与可用性差）；默认 false。
         * 老后端若仍依赖，请显式 {@link #setLegacyDeviceHeaders(boolean)}。
         */
        private boolean legacyDeviceHeaders = false;
        /**
         * 返回参数是否跳过默认的解析，默认为false，也就是默认解析最外层的code,msg，data结构，让各自接口自动只获取到data
         */
        private boolean jumpAutoParse = false;
        /**
         * 请求头
         */
        private final Map<String, String> headerMap = new HashMap<>();
        /**
         * mContext对象
         */
        private final Context mContext;
        /**
         * retrofit对象
         */
        private Retrofit retrofit = null;
        /**
         * okhttp对象
         */
        private OkHttpClient client = null;
        /**
         * 请求和返回转换器
         */
        private Converter.Factory converterFactory = null;
        /**
         * 应用层请求改写（内置头之后、{@link #interceptorList} 之前）
         */
        private final List<RequestProcessor> requestProcessorList = new ArrayList<>();
        /**
         * 应用层拦截器（{@link OkHttpClient.Builder#addInterceptor}）
         */
        private final List<Interceptor> interceptorList = new ArrayList<>();
        /**
         * 网络层拦截器（{@link OkHttpClient.Builder#addNetworkInterceptor}）
         */
        private final List<Interceptor> networkInterceptorList = new ArrayList<>();
        /**
         * 内置链装配完成后的 OkHttp 客户端配置（证书固定、Cookie、Cache 等）
         */
        private Consumer<OkHttpClient.Builder> clientConfigurator;
        /**
         * debug 下 printLog peek 响应体上限（字节），默认 1MB
         */
        private long logBodyMaxBytes = DEFAULT_LOG_BODY_MAX_BYTES;
        /**
         * 连接超时（秒）：建立 TCP/TLS 的最长等待。网络不可达时应尽快失败。
         */
        private long connectTimeout = 10;
        /**
         * 读超时（秒）：两次读数据之间的空闲上限，覆盖服务端处理与响应下发。
         */
        private long readTimeout = 30;
        /**
         * 写超时（秒）：两次写数据之间的空闲上限，普通 JSON 请求够用；大文件上传请单独加大。
         */
        private long writeTimeout = 15;
        /**
         * 请求头、等等错误路由跳转等服务配置
         */
        private ErrorService errorService = null;
        /**
         * 业务静态 / 半静态请求头提供者（渠道、灰度等；与 ErrorService 鉴权头分工）
         */
        private RequestHeaderProvider headerProvider = null;
        /**
         * 请求接口重试服务（Rx 栈）
         */
        private RetryService retryService = null;
        /**
         * 网络栈鉴权刷新（按本 Builder / ApiService 实例生效，非进程全局）
         */
        private TokenRefresher tokenRefresher = null;
        /**
         * 请求成功版本号，如果自定义converterFactory情况下不生效
         */
        private String successCode;
        /**
         * 是否单例模式
         * 默认 false：避免多 baseUrl / 刷新器静默共用首个客户端。需要单例请显式 setSingleInstance(true)。
         */
        private boolean singleInstance = false;
        /**
         * OSS 直传默认凭证（可选）
         */
        private OssUploader.OssOptions ossOptions = null;
        /**
         * 已构造的 Uploader（不依赖本 ApiRetrofit 时可直接注入）
         */
        private Uploader uploader = null;
        /**
         * 构建完成后创建 Uploader（内置 MultipartUploader / OssUploader 需要本客户端）
         */
        private UploaderFactory uploaderFactory = null;

        public Builder setSuccessCode(String successCode) {
            this.successCode = successCode;
            return this;
        }

        /**
         * 注入已构造的 Uploader。内置实现请用 {@link #setUploader(UploaderFactory)}，
         * 例如 {@code MultipartUploader::new} / {@code OssUploader::new}。
         */
        public Builder setUploader(Uploader uploader) {
            this.uploader = uploader;
            this.uploaderFactory = null;
            return this;
        }

        /**
         * 指定本客户端 Uploader 工厂；ApiRetrofit 构建完成后调用。
         * Kotlin 可写 {@code setUploader(::MultipartUploader)} / {@code setUploader(::OssUploader)}。
         */
        public Builder setUploader(UploaderFactory uploaderFactory) {
            this.uploaderFactory = uploaderFactory;
            this.uploader = null;
            return this;
        }

        public Uploader getUploader() {
            return uploader;
        }

        public UploaderFactory getUploaderFactory() {
            return uploaderFactory;
        }

        /** 设置本客户端 OSS 直传默认凭证。 */
        public Builder setOssOptions(OssUploader.OssOptions ossOptions) {
            this.ossOptions = ossOptions;
            return this;
        }

        public OssUploader.OssOptions getOssOptions() {
            return ossOptions;
        }

        public Builder setErrorService(ErrorService errorService) {
            this.errorService = errorService;
            return this;
        }

        /**
         * 设置业务请求头提供者。每次请求会调用 {@link RequestHeaderProvider#provideHeaders}，
         * 适合渠道、灰度、地区等可运行时更新、又与鉴权无关的头。
         * <p>token / 登录态请仍走 {@link #setErrorService}。</p>
         */
        public Builder setHeaderProvider(RequestHeaderProvider headerProvider) {
            this.headerProvider = headerProvider;
            return this;
        }

        public Builder(Context mContext) {
            this.mContext = mContext;
        }

        public Builder setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder setSingleInstance(boolean singleInstance) {
            this.singleInstance = singleInstance;
            return this;
        }

        public Builder setRetryService(RetryService retryService) {
            this.retryService = retryService;
            return this;
        }

        /**
         * 为当前 ApiRetrofit 实例设置鉴权刷新。未设置则 request 不走鉴权重试。
         */
        public Builder setTokenRefresher(TokenRefresher tokenRefresher) {
            this.tokenRefresher = tokenRefresher;
            return this;
        }

        public Builder setSystem(String system) {
            this.system = system;
            return this;
        }

        public Builder setAppInfo(boolean appInfo) {
            this.appInfo = appInfo;
            return this;
        }

        public Builder setMobileInfo(boolean mobileInfo) {
            this.mobileInfo = mobileInfo;
            return this;
        }

        /**
         * 是否写入 {@code o-appMac} / {@code o-mediaDrmId}（默认 false）。
         * 仅当后端仍依赖这些已废弃字段时开启。
         */
        public Builder setLegacyDeviceHeaders(boolean legacyDeviceHeaders) {
            this.legacyDeviceHeaders = legacyDeviceHeaders;
            return this;
        }

        /**
         * 是否跳过默认信封拆包。默认 {@code false}：解析外层 {@code code/msg/data}，接口拿到 {@code data}。
         * {@code true} 时按接口声明类型解析整段 JSON，仍会拦截业务失败信封。
         *
         * @param jumpAutoParse 是否跳过自动拆包
         * @return this
         */
        public Builder setJumpAutoParse(boolean jumpAutoParse) {
            this.jumpAutoParse = jumpAutoParse;
            return this;
        }

        public Builder setProtocolVersion(String protocolVersion) {
            this.protocolVersion = protocolVersion;
            return this;
        }

        /**
         * 竞态不变的才能放在这里，比如token等等一些可能会变或者刷新的不能这样设置请使用 [ setHeaderProvider ]
         * @param headerMap 静态不可变请求头
         * @return 静态不变的请求头配置
         */
        public Builder setHeader(Map<String, String> headerMap) {
            if (headerMap == null || headerMap.isEmpty()) {
                return this;
            }
            this.headerMap.putAll(headerMap);
            return this;
        }

        /**
         * 完全接管 OkHttpClient。传入后<strong>不会</strong>再装配内置头、
         * {@link #addRequestProcessor}、{@link #addInterceptor}、超时与 {@link #configureClient}。
         * 仅在需要替换整条客户端时使用；证书固定 / Cookie / Cache 请优先 {@link #configureClient}。
         */
        public Builder setClient(OkHttpClient okHttpClient) {
            this.client = okHttpClient;
            return this;
        }

        /**
         * 在内置拦截器、超时与网络层拦截器装配完成之后，配置 {@link OkHttpClient.Builder}。
         * 适合 {@code certificatePinner}、{@code cookieJar}、{@code cache}、自定义 DNS / 代理等，
         * 且不会拆掉内置头与 {@link RequestProcessor} 链。多次调用时以后一次为准。
         * {@link #setClient} 完全接管时本回调不生效。
         *
         * @param configurator 对即将 {@code build()} 的 Builder 做补充配置；{@code null} 表示清除
         */
        public Builder configureClient(Consumer<OkHttpClient.Builder> configurator) {
            this.clientConfigurator = configurator;
            return this;
        }

        /**
         * 统一设置连接 / 读 / 写超时（秒）。三者语义不同时请改用
         * {@link #setConnectTimeout} / {@link #setReadTimeout} / {@link #setWriteTimeout}。
         */
        public Builder setTimeOut(long timeOut) {
            this.connectTimeout = timeOut;
            this.readTimeout = timeOut;
            this.writeTimeout = timeOut;
            return this;
        }

        /** @param connectTimeout 连接超时（秒） */
        public Builder setConnectTimeout(long connectTimeout) {
            this.connectTimeout = connectTimeout;
            return this;
        }

        /** @param readTimeout 读超时（秒） */
        public Builder setReadTimeout(long readTimeout) {
            this.readTimeout = readTimeout;
            return this;
        }

        /** @param writeTimeout 写超时（秒） */
        public Builder setWriteTimeout(long writeTimeout) {
            this.writeTimeout = writeTimeout;
            return this;
        }

        public Builder setRetrofit(Retrofit retrofit) {
            this.retrofit = retrofit;
            return this;
        }

        public Builder setConverterFactory(Converter.Factory converterFactory) {
            this.converterFactory = converterFactory;
            return this;
        }

        /**
         * 添加请求改写钩子（可多次；按添加顺序执行）。
         * <p>插入位置：内置头合并之后、{@link #addInterceptor} 列表之前。
         */
        public Builder addRequestProcessor(RequestProcessor processor) {
            if (processor != null) {
                requestProcessorList.add(processor);
            }
            return this;
        }

        public Builder addInterceptor(Interceptor interceptor) {
            if (interceptor != null) {
                interceptorList.add(interceptor);
            }
            return this;
        }

        /**
         * 添加网络层拦截器（在连接建立之后、拿到原始字节流时执行），适合日志、证书诊断等。
         * 不影响已有 {@link #addInterceptor} 的应用层顺序。
         */
        public Builder addNetworkInterceptor(Interceptor interceptor) {
            if (interceptor != null) {
                networkInterceptorList.add(interceptor);
            }
            return this;
        }

        /**
         * debug 日志 peek 响应体上限（字节）。&lt;=0 时回退默认 1MB。
         */
        public Builder setLogBodyMaxBytes(long logBodyMaxBytes) {
            this.logBodyMaxBytes = logBodyMaxBytes;
            return this;
        }

        public Builder addHeader(String key, String value) {
            headerMap.put(key, value);
            return this;
        }

        public ApiRetrofit builder() {
            if (TextUtils.isEmpty(baseUrl)) {
                throw new IllegalStateException("ApiRetrofit 需要 setBaseUrl");
            }
            if (!TextUtils.isEmpty(protocolVersion)) {
                headerMap.put("o-protocolVersion", protocolVersion);
            }

            if (appInfo) {
                //app名称
                headerMap.put("o-appName", AppManager.getAppManager().getAppName(mContext));
                //app版本名称
                headerMap.put("o-appVersionName", AppManager.getAppManager().getVersion(mContext));
                //app版本号
                headerMap.put("o-appVersionCode", AppManager.getAppManager().getVersionCode(mContext) + "");
                //app包名
                headerMap.put("o-appPackage", mContext.getPackageName());
            }

            if (mobileInfo) {
                //app的ip
                headerMap.put("o-appIp", MobileHelper.getIp(mContext));
                //app的唯一标识，可能为null或找不到
                headerMap.put("o-appDeviceId", MobileHelper.getDeviceId(mContext));
                if (legacyDeviceHeaders) {
                    // 已废弃：MAC / MediaDrm 标识，仅兼容老后端
                    headerMap.put("o-appMac", MobileHelper.getMacAddress());
                    headerMap.put("o-mediaDrmId", MobileHelper.getMediaDrmId());
                }
                // 设备的硬件型号（例如："Pixel 6"、"SM-G988B" 等）
                headerMap.put("o-appModel", Build.MODEL);
                // 设备的品牌/制造商（例如："Google"、"samsung"、"HUAWEI" 等）
                headerMap.put("o-appBrand", Build.BRAND);
                // 设备的完整产品名称（通常是内部代号，例如："blueline" 对应 Pixel 3）
                headerMap.put("o-appProduct", Build.PRODUCT);
                //Android版本
                headerMap.put("o-appMobileVersion", Build.VERSION.RELEASE);
            }

            // 构建期快照：拦截器内禁止再 mutate 共享 headerMap
            final Map<String, String> baseHeaders =
                    Map.copyOf(headerMap);
            final ErrorService errorServiceRef = errorService;
            final RequestHeaderProvider headerProviderRef = headerProvider;
            final String systemRef = system;
            final List<RequestProcessor> processorsSnapshot =
                    Collections.unmodifiableList(new ArrayList<>(requestProcessorList));
            final Consumer<OkHttpClient.Builder> clientConfiguratorRef = clientConfigurator;

            if (client == null) {
                final long peekLogBytes = logBodyMaxBytes;
                OkHttpClient.Builder build = new OkHttpClient.Builder()
                        .addInterceptor(chain -> {
                            Request.Builder requestBuilder = chain.request().newBuilder();
                            // 合并顺序（后者覆盖前者同名 key）：
                            // 构建期静态头 → HeaderProvider → ErrorService 鉴权动态头
                            Map<String, String> requestHeaders = new HashMap<>(baseHeaders);
                            if (headerProviderRef != null) {
                                Map<String, String> provided = headerProviderRef.provideHeaders(systemRef);
                                if (provided != null && !provided.isEmpty()) {
                                    requestHeaders.putAll(provided);
                                }
                            }
                            if (errorServiceRef != null) {
                                Map<String, String> dynamic = errorServiceRef.defaultRequestHeader(systemRef);
                                if (dynamic != null && !dynamic.isEmpty()) {
                                    requestHeaders.putAll(dynamic);
                                }
                            }

                            // 仅补充缺省头，保留 Retrofit @Header / @Headers；跳过 null
                            Request original = chain.request();
                            for (Map.Entry<String, String> entry : requestHeaders.entrySet()) {
                                String key = entry.getKey();
                                String value = entry.getValue();
                                if (key == null || value == null) {
                                    continue;
                                }
                                if (original.header(key) != null) {
                                    continue;
                                }
                                boolean needsEncoding = false;
                                for (int i = 0; i < value.length(); i++) {
                                    if (value.charAt(i) > 127) {
                                        needsEncoding = true;
                                        break;
                                    }
                                }
                                if (needsEncoding) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        value = URLEncoder.encode(value, StandardCharsets.UTF_8)
                                                .replace("+", "%20");
                                    } else {
                                        value = URLEncoder.encode(value, "UTF-8")
                                                .replace("+", "%20");
                                    }
                                }
                                requestBuilder.header(key, value);
                            }

                            Request request = requestBuilder.build();
                            Response response = chain.proceed(request);
                            if (Config.enableDebug.get()) {
                                printLog(request, response, peekLogBytes);
                            }
                            return response;
                        });
                // BuiltinHeader → RequestProcessorChain → addInterceptor 列表
                if (!processorsSnapshot.isEmpty()) {
                    build.addInterceptor(chain -> {
                        Request request = chain.request();
                        for (RequestProcessor processor : processorsSnapshot) {
                            request = processor.process(request);
                        }
                        return chain.proceed(request);
                    });
                }
                build.connectTimeout(connectTimeout, TimeUnit.SECONDS)
                        .readTimeout(readTimeout, TimeUnit.SECONDS)
                        .writeTimeout(writeTimeout, TimeUnit.SECONDS);
                if (!interceptorList.isEmpty()) {
                    for (Interceptor interceptor : interceptorList) {
                        build.addInterceptor(interceptor);
                    }
                }
                if (!networkInterceptorList.isEmpty()) {
                    for (Interceptor interceptor : networkInterceptorList) {
                        build.addNetworkInterceptor(interceptor);
                    }
                }
                if (clientConfiguratorRef != null) {
                    clientConfiguratorRef.accept(build);
                }
                client = build.build();
            }
            if (converterFactory == null) {
                converterFactory = BaseConverterFactory.create(successCode,jumpAutoParse);
            }
            if (retrofit == null) {
                retrofit = new Retrofit.Builder()
                        .baseUrl(baseUrl)
                        .addConverterFactory(converterFactory)
                        .addCallAdapterFactory(RxJava3CallAdapterFactory.create())
                        .client(this.client).build();
            }
            if (singleInstance) {
                if (apiRetrofit == null) {
                    synchronized (ApiRetrofit.class) {
                        if (apiRetrofit == null) {
                            apiRetrofit = new ApiRetrofit(this);
                        }
                    }
                }
                return apiRetrofit;
            } else {
                return new ApiRetrofit(this);
            }
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public String getSystem() {
            return system;
        }

        public String getProtocolVersion() {
            return protocolVersion;
        }

        public Map<String, String> getHeaderMap() {
            return headerMap;
        }

        public Context getmContext() {
            return mContext;
        }

        public Retrofit getRetrofit() {
            return retrofit;
        }

        public OkHttpClient getClient() {
            return client;
        }

        public Converter.Factory getConverterFactory() {
            return converterFactory;
        }

        public List<RequestProcessor> getRequestProcessorList() {
            return requestProcessorList;
        }

        public List<Interceptor> getInterceptorList() {
            return interceptorList;
        }

        public List<Interceptor> getNetworkInterceptorList() {
            return networkInterceptorList;
        }

        /** 构建期登记的 OkHttp 补充配置；未设置时为 null。 */
        public Consumer<OkHttpClient.Builder> getClientConfigurator() {
            return clientConfigurator;
        }

        public long getLogBodyMaxBytes() {
            return logBodyMaxBytes;
        }

        /**
         * @deprecated 已拆分为三个超时，请使用 {@link #getConnectTimeout} /
         * {@link #getReadTimeout} / {@link #getWriteTimeout}。返回值为三者中的最大值。
         */
        @Deprecated
        public long getTimeOut() {
            return Math.max(connectTimeout, Math.max(readTimeout, writeTimeout));
        }

        public long getConnectTimeout() {
            return connectTimeout;
        }

        public long getReadTimeout() {
            return readTimeout;
        }

        public long getWriteTimeout() {
            return writeTimeout;
        }

        public ErrorService getErrorService() {
            return errorService;
        }

        public RequestHeaderProvider getHeaderProvider() {
            return headerProvider;
        }

        public RetryService getRetryService() {
            return retryService;
        }

        public TokenRefresher getTokenRefresher() {
            return tokenRefresher;
        }

        public boolean isAppInfo() {
            return appInfo;
        }

        public boolean isMobileInfo() {
            return mobileInfo;
        }

        public boolean isJumpAutoParse() {
            return jumpAutoParse;
        }

        public String getSuccessCode() {
            return successCode;
        }

        public boolean isSingleInstance() {
            return singleInstance;
        }
    }

    public <T> T getApiService(final Class<T> service) {
        T apiService = getBuilder().retrofit.create(service);
        // 如果接口继承自 BaseApiService，则返回装饰后的对象
        if (BaseApiService.class.isAssignableFrom(service)) {
            return ApiServiceWrapper.wrap(apiService, this, service);
        }
        return apiService;
    }
}
