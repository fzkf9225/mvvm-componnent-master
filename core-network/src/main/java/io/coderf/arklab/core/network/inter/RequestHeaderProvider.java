package io.coderf.arklab.core.network.inter;

import java.util.Map;

/**
 * 请求头提供者：用于业务侧静态 / 半静态请求头（渠道、灰度、地区等）。
 * <p>
 * 与 {@link ErrorService#defaultRequestHeader(String)} 分工：
 * <ul>
 *   <li>{@link ErrorService}：鉴权、登录态、token 等与错误路由相关的动态头</li>
 *   <li>{@code RequestHeaderProvider}：与鉴权无关、但需要进入请求的业务头</li>
 * </ul>
 * 在 {@link io.coderf.arklab.core.network.api.ApiRetrofit.Builder#setHeaderProvider} 挂载后，
 * 每次请求由拦截器调用 {@link #provideHeaders(String)}，实现内部可自行缓存或运行时更新。
 * <p>
 * 合并优先级（从低到高，后者覆盖前者同名 key）：
 * 构建期 {@code setHeader}/{@code addHeader} → {@code RequestHeaderProvider} →
 * {@code ErrorService.defaultRequestHeader}；请求上已有的 {@code @Header}/{@code @Headers} 不会被覆盖。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 */
public interface RequestHeaderProvider {

    /**
     * 提供请求头。每次请求都会调用，实现方可内部缓存。
     * 返回的 Map 仅被读取，框架会拷贝后合并；可为 null 或 empty。
     *
     * @param system 系统标识（与 {@link io.coderf.arklab.core.network.api.ApiRetrofit.Builder#setSystem} 一致，可能为 null）
     * @return 请求头键值，不要返回会在框架侧被继续 mutate 的共享可变 Map（建议每次返回新 Map 或不可变副本）
     */
    Map<String, String> provideHeaders(String system);
}
