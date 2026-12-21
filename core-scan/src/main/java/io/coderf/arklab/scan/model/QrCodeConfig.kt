package io.coderf.arklab.scan.model

import io.coderf.arklab.scan.action.OnQrCodeActionListener

/**
 * 识码开箱配置：预览长按、扫码页、业务自行分发均可复用。
 *
 * 默认开启识码。无码 / 失败静默。
 * 单码不画框；多码可画框点选（无包围盒时回落列表）。
 * http(s) 默认走内置 [io.coderf.arklab.webview.WebViewActivity]，可改系统浏览器。
 * 黑名单、白名单各自有开关，默认关闭。判定顺序：黑名单命中则阻止打开；
 * 白名单开启且未命中则先确认，命中则直接打开；两个开关都关闭时只看 [confirmBeforeOpen]。
 *
 * @author fz
 * @version 1.4
 * @since 1.0
 * @created 2026/12/4 8:54
 * @updated 2026/12/4 14:14
 */
data class QrCodeConfig @JvmOverloads constructor(
    /** 是否启用识码 */
    val enabled: Boolean = true,
    /**
     * 是否走内置默认处理（http(s)、纯文本展示）。
     * false 时必须自行处理 [OnQrCodeActionListener]，否则点击无效果。
     */
    val defaultActionEnabled: Boolean = true,
    /** 打开链接前是否弹出 ConfirmDialog 二次确认 */
    val confirmBeforeOpen: Boolean = false,
    /**
     * http(s) 打开方式。
     * 默认 [HttpOpenMode.INTERNAL_WEBVIEW]（[io.coderf.arklab.webview.WebViewActivity]）；
     * [HttpOpenMode.SYSTEM_BROWSER] 为系统浏览器。
     */
    val httpOpenMode: HttpOpenMode = HttpOpenMode.INTERNAL_WEBVIEW,
    /** 「识别图中二维码」菜单文案；null 用字符串资源 */
    val menuText: String? = null,
    /**
     * 多码点选方式。
     * [MultiCodePickMode.MARKER]：有包围盒时画框点选；否则回落列表。
     * [MultiCodePickMode.LIST]：始终底部列表选择。
     */
    val multiCodePickMode: MultiCodePickMode = MultiCodePickMode.MARKER,
    /**
     * 是否启用黑名单。关闭时忽略 [denyHosts]。
     * 开启后，主机命中则弹出风险说明并阻止打开，优先于白名单和 [confirmBeforeOpen]。
     */
    val denyListEnabled: Boolean = false,
    /**
     * 黑名单主机。只比较主机，忽略大小写和端口。
     * `example.com` 同时命中 `risk.example.com`，不命中 `notexample.com`。
     * IP 只做完整相等。名单为空时没有任何主机命中。
     */
    val denyHosts: Set<String> = emptySet(),
    /**
     * 是否启用白名单。关闭时忽略 [allowHosts]。
     * 开启后：命中直接打开；未命中先弹出确认框。黑名单命中时不再看本开关。
     */
    val allowListEnabled: Boolean = false,
    /**
     * 白名单主机，匹配规则与 [denyHosts] 相同。
     * 开关开启且名单为空时，所有 http(s) 都视为未命中。
     */
    val allowHosts: Set<String> = emptySet(),
) {
    enum class MultiCodePickMode {
        MARKER,
        LIST,
    }

    /** http(s) 链接打开目标 */
    enum class HttpOpenMode {
        /** 内置 [io.coderf.arklab.webview.WebViewActivity] */
        INTERNAL_WEBVIEW,
        /** 系统浏览器 ACTION_VIEW */
        SYSTEM_BROWSER,
    }

    companion object {
        @Volatile
        private var globalConfig: QrCodeConfig = defaultsInternal()

        @JvmStatic
        fun defaults(): QrCodeConfig = QrCodeConfig()

        /** 设置全局识码配置；null 时恢复 [defaults]。 */
        @JvmStatic
        fun setGlobal(config: QrCodeConfig?) {
            globalConfig = config ?: defaults()
        }

        /** 全局识码配置，默认开启。 */
        @JvmStatic
        fun getGlobal(): QrCodeConfig = globalConfig

        private fun defaultsInternal(): QrCodeConfig = QrCodeConfig()

        @JvmStatic
        fun disabled(): QrCodeConfig = QrCodeConfig(enabled = false)

        /**
         * 按给定开关和主机名单生成配置，其余项保持默认。
         *
         * @param denyListEnabled  是否启用黑名单
         * @param denyHosts        风险主机
         * @param allowListEnabled 是否启用白名单
         * @param allowHosts       可信主机
         */
        @JvmStatic
        fun ofHostLists(
            denyListEnabled: Boolean,
            denyHosts: Collection<String>,
            allowListEnabled: Boolean,
            allowHosts: Collection<String>,
        ): QrCodeConfig = QrCodeConfig(
            denyListEnabled = denyListEnabled,
            denyHosts = denyHosts.toSet(),
            allowListEnabled = allowListEnabled,
            allowHosts = allowHosts.toSet(),
        )
    }
}
