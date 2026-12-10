package io.coderf.arklab.common.webview

import android.content.Intent
import android.os.Bundle
import io.coderf.arklab.common.enums.WebViewUrlTypeEnum

/**
 * WebView 页启动配置：集中管理 Intent 参数与默认值。
 *
 * <p>配合 [WebViewHelper] 一键启动；Activity 侧用 [fromBundle] / [fromIntent] 读取。</p>
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2026/12/4 15:20
 */
class WebViewConfig private constructor() {

    /** 加载地址（网络 URL / assets 相对路径 / 本地路径） */
    var loadUrl: String? = null
        private set

    /** 标题栏文案；null 时可交由页面 document.title 或业务侧后续设置 */
    var title: String? = null
        private set

    /** 地址类型，见 [WebViewUrlTypeEnum.type]，默认 AUTO */
    var urlType: Int = WebViewUrlTypeEnum.AUTO.type
        private set

    /** 本地 / assets 虚拟域名（WebViewAssetLoader） */
    var domain: String? = null
        private set

    /** 是否显示 MaterialToolbar，默认 true */
    var hasToolbar: Boolean = true
        private set

    /** 是否显示右上角菜单，默认 true */
    var hasMenu: Boolean = true
        private set

    /** 是否注入 [WebViewJsBridge]，默认 true */
    /** 默认关闭；仅受信页再 setEnableJsBridge(true) */
    var enableJsBridge: Boolean = false
        private set

    fun setLoadUrl(loadUrl: String?): WebViewConfig {
        this.loadUrl = loadUrl
        return this
    }

    fun setTitle(title: String?): WebViewConfig {
        this.title = title
        return this
    }

    fun setUrlType(urlType: Int): WebViewConfig {
        this.urlType = urlType
        return this
    }

    fun setUrlType(type: WebViewUrlTypeEnum): WebViewConfig {
        this.urlType = type.type
        return this
    }

    fun setDomain(domain: String?): WebViewConfig {
        this.domain = domain
        return this
    }

    fun setHasToolbar(hasToolbar: Boolean): WebViewConfig {
        this.hasToolbar = hasToolbar
        return this
    }

    fun setHasMenu(hasMenu: Boolean): WebViewConfig {
        this.hasMenu = hasMenu
        return this
    }

    fun setEnableJsBridge(enableJsBridge: Boolean): WebViewConfig {
        this.enableJsBridge = enableJsBridge
        return this
    }

    fun copy(): WebViewConfig {
        return defaults()
            .setLoadUrl(loadUrl)
            .setTitle(title)
            .setUrlType(urlType)
            .setDomain(domain)
            .setHasToolbar(hasToolbar)
            .setHasMenu(hasMenu)
            .setEnableJsBridge(enableJsBridge)
    }

    fun toBundle(): Bundle {
        return Bundle().apply {
            putString(EXTRA_LOAD_URL, loadUrl)
            putString(EXTRA_TITLE, title)
            putInt(EXTRA_URL_TYPE, urlType)
            putString(EXTRA_DOMAIN, domain)
            putBoolean(EXTRA_TOOLBAR, hasToolbar)
            putBoolean(EXTRA_HAS_MENU, hasMenu)
            putBoolean(EXTRA_ENABLE_JS_BRIDGE, enableJsBridge)
        }
    }

    fun writeToIntent(intent: Intent) {
        intent.putExtras(toBundle())
    }

    companion object {
        const val EXTRA_TITLE: String = "titleText"
        const val EXTRA_URL_TYPE: String = "urlType"
        const val EXTRA_LOAD_URL: String = "loadUrl"
        const val EXTRA_TOOLBAR: String = "toolbar"
        const val EXTRA_HAS_MENU: String = "hasMenu"
        const val EXTRA_DOMAIN: String = "domain"
        const val EXTRA_ENABLE_JS_BRIDGE: String = "enableJsBridge"

        /**
         * 以加载地址创建配置（其余项为默认值）。
         * [loadUrl] 允许先传空串再 [setLoadUrl]，但启动前应保证非空。
         */
        @JvmStatic
        fun create(loadUrl: String): WebViewConfig {
            return WebViewConfig().setLoadUrl(loadUrl)
        }

        @JvmStatic
        fun defaults(): WebViewConfig = WebViewConfig()

        @JvmStatic
        fun fromBundle(bundle: Bundle?): WebViewConfig {
            if (bundle == null) {
                return defaults()
            }
            return defaults()
                .setLoadUrl(bundle.getString(EXTRA_LOAD_URL))
                .setTitle(bundle.getString(EXTRA_TITLE))
                .setUrlType(bundle.getInt(EXTRA_URL_TYPE, WebViewUrlTypeEnum.AUTO.type))
                .setDomain(bundle.getString(EXTRA_DOMAIN))
                .setHasToolbar(bundle.getBoolean(EXTRA_TOOLBAR, true))
                .setHasMenu(bundle.getBoolean(EXTRA_HAS_MENU, true))
                .setEnableJsBridge(bundle.getBoolean(EXTRA_ENABLE_JS_BRIDGE, false))
        }

        @JvmStatic
        fun fromIntent(intent: Intent?): WebViewConfig {
            return fromBundle(intent?.extras)
        }
    }
}
