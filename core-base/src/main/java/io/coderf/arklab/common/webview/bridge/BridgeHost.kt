package io.coderf.arklab.common.webview.bridge

import android.content.Context

/**
 * Bridge 插件可调用的宿主能力契约。
 * <p>默认由 [io.coderf.arklab.common.activity.WebViewActivity] 实现。
 * 业务子类可覆盖登录、扫码等行为；勿在此接口塞业务路由。</p>
 *
 * <h3>接入提示</h3>
 * <ul>
 *   <li>登录：走 ErrorService + AuthManager，勿写死 LoginActivity</li>
 *   <li>用户/环境 JSON：走 [io.coderf.arklab.common.webview.bridge.spi.WebViewHostInfoProvider]</li>
 * </ul>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/11 14:45
 */
interface BridgeHost {

    /**
     * 宿主 Context（一般用 Activity，勿返回 Application 除非确认无 UI）。
     */
    fun getBridgeContext(): Context

    /**
     * 在 WebView 上执行 JS（可带或不带 {@code javascript:} 前缀）。
     *
     * @param script 完整脚本
     */
    fun evaluateJavascript(script: String)

    /**
     * 启动扫码；结果经 [BridgePluginHub.completeSuccess] / [BridgePluginHub.completeError] 回传。
     *
     * @param callbackId 与 H5 {@code execute} 传入的 callbackId 一致，不可为空
     */
    fun startQrScan(callbackId: String)

    /**
     * 请求单次定位；结果经 PluginHub complete 回传。
     *
     * @param callbackId 与 H5 callbackId 一致，不可为空
     */
    fun requestSingleLocation(callbackId: String)

    /**
     * 开始持续定位；每次点位经 PluginHub [BridgePluginHub.completeSuccess] 且 keepCallback=true 回传。
     *
     * @param callbackId   与 H5 watch 的 callbackId 一致
     * @param minTimeMs    最小间隔，&lt;=0 用默认
     * @param minDistanceM 最小位移，&lt;0 用默认
     */
    fun requestLocationWatch(callbackId: String, minTimeMs: Long, minDistanceM: Float)

    /**
     * 停止持续定位并结束对应 callback（keepCallback=false）。
     *
     * @param callbackId 可空：空则结束当前活动的 watch
     */
    fun clearLocationWatch(callbackId: String?)

    /** 关闭当前 WebView 页（通常 finish Activity）。 */
    fun closeWebView()

    /**
     * 展示 Toast；message 为空时应忽略。
     */
    fun showBridgeToast(message: String?)

    /**
     * 更新原生标题栏标题；无 Toolbar 时可忽略。
     */
    fun setWebTitle(title: String?)

    /**
     * 按 H5 参数更新 Toolbar（标题样式 / 显隐返回 / 颜色 hex / 沉浸相关等）。
     * <p>不支持改返回图标 drawable 资源；颜色传 {@code #RRGGBB} / {@code #AARRGGBB}。</p>
     *
     * @param options 见 UI.setToolbar 约定
     */
    fun applyWebToolbar(options: org.json.JSONObject)

    /**
     * H5 请求登录。
     *
     * @param callbackId 非空时登录结束须经 PluginHub 回传；空则仅跳转登录（User.goLogin）
     * @param reason     可选原因，如 {@code token_expired}，可放入 Intent Bundle
     */
    fun onAuthRequired(callbackId: String?, reason: String?)

    /** 当前是否已登录。 */
    fun isBridgeLoggedIn(): Boolean

    /** 当前 access token；未登录返回 null。 */
    fun getBridgeToken(): String?

    /** 当前 refresh token；未登录返回 null。 */
    fun getBridgeRefreshToken(): String?

    /** 复制文本到剪贴板；空文本应忽略或报错由插件处理。 */
    fun copyTextToClipboard(text: String?)

    /** 系统浏览器打开 http(s) 外链。 */
    fun openExternalUrl(url: String?)

    /**
     * 短震动。
     *
     * @param durationMs 时长毫秒，宿主可钳制上限
     */
    fun vibrateDevice(durationMs: Long)

    /** 打开本应用系统设置页。 */
    fun openAppSettings()

    /**
     * 系统分享文本。
     *
     * @param text  正文
     * @param title 可选标题 / chooser 标题
     */
    fun shareText(text: String?, title: String?)
}
