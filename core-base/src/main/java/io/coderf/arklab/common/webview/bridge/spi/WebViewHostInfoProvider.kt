package io.coderf.arklab.common.webview.bridge.spi

/**
 * WebView Bridge 宿主信息 SPI：向 H5 提供安全的用户画像与业务环境 JSON。
 *
 * <p>由 app / 业务模块实现，并在 Application 中通过
 * [io.coderf.arklab.common.api.Config.setWebViewHostInfoProvider] 注册，
 * 供内置 {@code User} / {@code Env} 插件读取。core-base 不依赖 userapi。</p>
 *
 * <p><b>安全约定：</b>禁止返回 password、完整银行卡等敏感字段；
 * token 请让 H5 走 {@code User.getToken}，勿重复塞进用户 JSON（除非业务明确需要）。</p>
 *
 * <h3>建议用户字段（可裁剪）</h3>
 * {@code loggedIn} / {@code id} / {@code userName} / {@code realName} / {@code phone} /
 * {@code email} / {@code userIcon} / {@code workOrgName} / {@code identity} / {@code status}
 *
 * <h3>建议环境字段</h3>
 * {@code baseUrl} / {@code folderName} / {@code env} / {@code channel}
 *
 * @author fz
 * @version 2.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
interface WebViewHostInfoProvider {

    /**
     * 供 {@code User.getInfo} 使用的用户信息 JSON 对象字符串。
     * <p>未登录建议返回 {@code {"loggedIn":false}}；勿返回 null（可用 {@code "{}"}）。</p>
     */
    fun getUserInfoJson(): String

    /**
     * 可选 refreshToken；默认 null，框架回退 [io.coderf.arklab.common.inter.ErrorService.getRefreshToken]。
     */
    fun getRefreshToken(): String? = null

    /**
     * 业务环境 JSON（{@code baseUrl} / {@code channel} / {@code env} 等），供 {@code Env.getInfo}。
     * <p>默认 {@code "{}"}。</p>
     */
    fun getEnvInfoJson(): String = "{}"
}
