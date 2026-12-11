package io.coderf.arklab.common.webview

import android.content.Intent
import android.os.Bundle
import io.coderf.arklab.common.enums.WebViewUrlTypeEnum
import io.coderf.arklab.common.webview.bridge.WebViewJsBridge
import io.coderf.arklab.common.webview.error.WebViewErrorPages
import io.coderf.arklab.common.webview.menu.OnWebViewShareAction
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * WebView 页启动配置：集中管理 Intent 参数与默认值。
 *
 * <p>配合 [WebViewHelper] 一键启动；Activity 侧用 [fromBundle] / [fromIntent] 读取。</p>
 *
 * @author fz
 * @version 1.3
 * @since 1.0
 * @created 2026/12/4 15:20
 * @updated 2026/12/11 11:10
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

    /**
     * 是否显示右上角「更多」入口，默认 true。
     * <p>设为 false 可关闭整块底部菜单入口；单项开关见 [menuRefreshEnabled] 等。</p>
     */
    var hasMenu: Boolean = true
        private set

    /** 底部菜单：刷新，默认 true */
    var menuRefreshEnabled: Boolean = true
        private set

    /** 底部菜单：浏览器中打开，默认 true */
    var menuOpenBrowserEnabled: Boolean = true
        private set

    /** 底部菜单：复制链接，默认 true */
    var menuCopyLinkEnabled: Boolean = true
        private set

    /** 底部菜单：分享入口是否显示，默认 true */
    var menuShareEnabled: Boolean = true
        private set

    /**
     * 底部菜单「分享」自定义回调；非 null 时**替换**默认系统分享。
     * <p>无法写入 Bundle，经 [WebViewHelper] / [toBundle] 启动时会暂存令牌再在
     * [fromBundle] 中取回；子类 Activity 也可直接 [setMenuShareAction] 后持有配置对象。</p>
     */
    var menuShareAction: OnWebViewShareAction? = null
        private set

    /** 默认关闭；仅受信页再 setEnableJsBridge(true) */
    var enableJsBridge: Boolean = false
        private set

    /**
     * [android.webkit.WebView.addJavascriptInterface] 注入名（H5 全局对象名）。
     * <p>默认 [WebViewJsBridge.DEFAULT_BRIDGE_NAME]（{@code ArkWebView}）。
     * 业务可改为自有名称（如 {@code MyAppBridge}）；空串/空白回退默认值。
     * 关闭 Bridge 请用 [enableJsBridge]=false，不必清名称。</p>
     */
    var jsBridgeName: String = WebViewJsBridge.DEFAULT_BRIDGE_NAME
        private set

    /**
     * 是否在**网络层**失败时跳转错误静态页，默认 true。
     * <p>覆盖：DNS / 连不上 / 超时 / IO 等 [android.webkit.WebViewClient.onReceivedError]，
     * 以及 Release 下 SSL 失败。不含 HTTP 状态码（见 [enableHttpErrorPages]）。</p>
     */
    var enableErrorPages: Boolean = true
        private set

    /**
     * 是否启用主文档 HTTP ≥400 的静态错误页逻辑，默认 **false**。
     * <p>开启后仍受 [WebViewErrorPages.shouldReplaceHttpError] 约束：默认<strong>不会</strong>
     * 盖掉带 `text/html` 正文的响应（风控页 / 软 404 / 带说明的 5xx）。
     * 仅明确非 HTML（如 JSON）或 MIME 可判定为不可渲染时才替换。
     * 若连 HTML 也要统一换成框架页，再开 [httpErrorReplaceHtml]。</p>
     */
    var enableHttpErrorPages: Boolean = false
        private set

    /**
     * 在 [enableHttpErrorPages] 为 true 时，是否连 HTML 正文一并替换为框架错误页，默认 false。
     * <p>false：有 `text/html` 则交给 WebView；true：凡 HTTP ≥400 均换框架页（含站点自有错误 HTML）。</p>
     */
    var httpErrorReplaceHtml: Boolean = false
        private set

    /**
     * 网络类错误页自定义地址（DNS / 连不上 / 超时 / IO 等）。
     * <p>null 或空串 → 使用内置 [WebViewErrorPages.NETWORK]。格式见 [ERROR_PAGE_PATH_DOC]。</p>
     */
    var errorPageNetwork: String? = null
        private set

    /**
     * HTTP 404 / 410 错误页自定义地址（仅当 [enableHttpErrorPages] 为 true 时生效）。
     * <p>null 或空串 → 使用内置 [WebViewErrorPages.NOT_FOUND]。格式见 [ERROR_PAGE_PATH_DOC]。</p>
     */
    var errorPageNotFound: String? = null
        private set

    /**
     * HTTP 5xx 服务端错误页自定义地址（仅当 [enableHttpErrorPages] 为 true 时生效）。
     * <p>null 或空串 → 使用内置 [WebViewErrorPages.SERVER]。格式见 [ERROR_PAGE_PATH_DOC]。</p>
     */
    var errorPageServer: String? = null
        private set

    /**
     * 其它失败错误页自定义地址（网络层其它码、Release SSL；
     * 以及 [enableHttpErrorPages] 开启时的非 404/410 的 4xx）。
     * <p>null 或空串 → 使用内置 [WebViewErrorPages.GENERIC]。格式见 [ERROR_PAGE_PATH_DOC]。</p>
     */
    var errorPageGeneric: String? = null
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

    fun setMenuRefreshEnabled(enabled: Boolean): WebViewConfig {
        this.menuRefreshEnabled = enabled
        return this
    }

    fun setMenuOpenBrowserEnabled(enabled: Boolean): WebViewConfig {
        this.menuOpenBrowserEnabled = enabled
        return this
    }

    fun setMenuCopyLinkEnabled(enabled: Boolean): WebViewConfig {
        this.menuCopyLinkEnabled = enabled
        return this
    }

    fun setMenuShareEnabled(enabled: Boolean): WebViewConfig {
        this.menuShareEnabled = enabled
        return this
    }

    /**
     * 自定义分享；传 null 恢复系统分享。
     *
     * @param action 业务分享（友盟等）；设置后点击「分享」只走此回调
     */
    fun setMenuShareAction(action: OnWebViewShareAction?): WebViewConfig {
        this.menuShareAction = action
        return this
    }

    /**
     * 一次性配置内置底部菜单开关；全部传 false 等价于关闭内置菜单项
     *（仍可用 [setHasMenu] 隐藏右上角入口）。
     */
    @JvmOverloads
    fun setMenuActionsEnabled(
        refresh: Boolean,
        openBrowser: Boolean,
        copyLink: Boolean,
        share: Boolean = menuShareEnabled,
    ): WebViewConfig {
        this.menuRefreshEnabled = refresh
        this.menuOpenBrowserEnabled = openBrowser
        this.menuCopyLinkEnabled = copyLink
        this.menuShareEnabled = share
        return this
    }

    /** 关闭全部内置底部菜单项（不含自定义项）。 */
    fun disableAllMenuActions(): WebViewConfig {
        return setMenuActionsEnabled(
            refresh = false,
            openBrowser = false,
            copyLink = false,
            share = false,
        )
    }

    fun setEnableJsBridge(enableJsBridge: Boolean): WebViewConfig {
        this.enableJsBridge = enableJsBridge
        return this
    }

    /**
     * 设置 Bridge 注入名（H5 侧全局对象）。
     *
     * @param name 非空有效名；null/空白则使用 [WebViewJsBridge.DEFAULT_BRIDGE_NAME]
     */
    fun setJsBridgeName(name: String?): WebViewConfig {
        this.jsBridgeName = name?.trim()?.takeIf { it.isNotEmpty() }
            ?: WebViewJsBridge.DEFAULT_BRIDGE_NAME
        return this
    }

    /**
     * 解析最终注入名（保证非空）。
     */
    fun resolveJsBridgeName(): String {
        return jsBridgeName.trim().ifEmpty { WebViewJsBridge.DEFAULT_BRIDGE_NAME }
    }

    fun setEnableErrorPages(enableErrorPages: Boolean): WebViewConfig {
        this.enableErrorPages = enableErrorPages
        return this
    }

    /**
     * 是否启用 HTTP ≥400 静态错误页逻辑，默认 false。
     * <p>真正是否换页见 [WebViewErrorPages.shouldReplaceHttpError] / [httpErrorReplaceHtml]。</p>
     *
     * @see enableHttpErrorPages
     */
    fun setEnableHttpErrorPages(enableHttpErrorPages: Boolean): WebViewConfig {
        this.enableHttpErrorPages = enableHttpErrorPages
        return this
    }

    /**
     * 是否替换带 HTML 正文的 HTTP 错误响应，默认 false。
     *
     * @see httpErrorReplaceHtml
     */
    fun setHttpErrorReplaceHtml(httpErrorReplaceHtml: Boolean): WebViewConfig {
        this.httpErrorReplaceHtml = httpErrorReplaceHtml
        return this
    }

    /**
     * 自定义网络类错误页。
     *
     * @param path 见 [ERROR_PAGE_PATH_DOC]；传 null/空串恢复内置页
     */
    fun setErrorPageNetwork(path: String?): WebViewConfig {
        this.errorPageNetwork = path?.takeIf { it.isNotBlank() }
        return this
    }

    /**
     * 自定义 404 / 410 错误页。
     *
     * @param path 见 [ERROR_PAGE_PATH_DOC]；传 null/空串恢复内置页
     */
    fun setErrorPageNotFound(path: String?): WebViewConfig {
        this.errorPageNotFound = path?.takeIf { it.isNotBlank() }
        return this
    }

    /**
     * 自定义 5xx 错误页。
     *
     * @param path 见 [ERROR_PAGE_PATH_DOC]；传 null/空串恢复内置页
     */
    fun setErrorPageServer(path: String?): WebViewConfig {
        this.errorPageServer = path?.takeIf { it.isNotBlank() }
        return this
    }

    /**
     * 自定义通用错误页（其它失败 / SSL 等）。
     *
     * @param path 见 [ERROR_PAGE_PATH_DOC]；传 null/空串恢复内置页
     */
    fun setErrorPageGeneric(path: String?): WebViewConfig {
        this.errorPageGeneric = path?.takeIf { it.isNotBlank() }
        return this
    }

    /**
     * 一次性覆盖四类错误页；某项传 null/空串表示该类仍用内置默认。
     *
     * @param network  网络类，格式见 [ERROR_PAGE_PATH_DOC]
     * @param notFound 404/410，格式见 [ERROR_PAGE_PATH_DOC]
     * @param server   5xx，格式见 [ERROR_PAGE_PATH_DOC]
     * @param generic  其它失败，格式见 [ERROR_PAGE_PATH_DOC]
     */
    fun setErrorPages(
        network: String?,
        notFound: String?,
        server: String?,
        generic: String?,
    ): WebViewConfig {
        return setErrorPageNetwork(network)
            .setErrorPageNotFound(notFound)
            .setErrorPageServer(server)
            .setErrorPageGeneric(generic)
    }

    /** 解析网络类错误最终引用（自定义优先，否则内置）。 */
    fun resolveErrorPageNetwork(): String {
        return errorPageNetwork ?: WebViewErrorPages.NETWORK
    }

    /** 解析 404/410 错误最终引用。 */
    fun resolveErrorPageNotFound(): String {
        return errorPageNotFound ?: WebViewErrorPages.NOT_FOUND
    }

    /** 解析 5xx 错误最终引用。 */
    fun resolveErrorPageServer(): String {
        return errorPageServer ?: WebViewErrorPages.SERVER
    }

    /** 解析通用错误最终引用。 */
    fun resolveErrorPageGeneric(): String {
        return errorPageGeneric ?: WebViewErrorPages.GENERIC
    }

    /**
     * 按 [android.webkit.WebViewClient] 错误码解析应加载的错误页引用。
     */
    fun resolveErrorPageForWebViewError(errorCode: Int): String {
        return when (WebViewErrorPages.forWebViewError(errorCode)) {
            WebViewErrorPages.NETWORK -> resolveErrorPageNetwork()
            else -> resolveErrorPageGeneric()
        }
    }

    /**
     * 按 HTTP 状态码解析应加载的错误页引用。
     */
    fun resolveErrorPageForHttpStatus(statusCode: Int): String {
        return when (WebViewErrorPages.forHttpStatus(statusCode)) {
            WebViewErrorPages.NOT_FOUND -> resolveErrorPageNotFound()
            WebViewErrorPages.SERVER -> resolveErrorPageServer()
            else -> resolveErrorPageGeneric()
        }
    }

    fun copy(): WebViewConfig {
        return defaults()
            .setLoadUrl(loadUrl)
            .setTitle(title)
            .setUrlType(urlType)
            .setDomain(domain)
            .setHasToolbar(hasToolbar)
            .setHasMenu(hasMenu)
            .setMenuActionsEnabled(
                menuRefreshEnabled,
                menuOpenBrowserEnabled,
                menuCopyLinkEnabled,
                menuShareEnabled,
            )
            .setMenuShareAction(menuShareAction)
            .setEnableJsBridge(enableJsBridge)
            .setJsBridgeName(jsBridgeName)
            .setEnableErrorPages(enableErrorPages)
            .setEnableHttpErrorPages(enableHttpErrorPages)
            .setHttpErrorReplaceHtml(httpErrorReplaceHtml)
            .setErrorPages(errorPageNetwork, errorPageNotFound, errorPageServer, errorPageGeneric)
    }

    fun toBundle(): Bundle {
        return Bundle().apply {
            putString(EXTRA_LOAD_URL, loadUrl)
            putString(EXTRA_TITLE, title)
            putInt(EXTRA_URL_TYPE, urlType)
            putString(EXTRA_DOMAIN, domain)
            putBoolean(EXTRA_TOOLBAR, hasToolbar)
            putBoolean(EXTRA_HAS_MENU, hasMenu)
            putBoolean(EXTRA_MENU_REFRESH, menuRefreshEnabled)
            putBoolean(EXTRA_MENU_OPEN_BROWSER, menuOpenBrowserEnabled)
            putBoolean(EXTRA_MENU_COPY_LINK, menuCopyLinkEnabled)
            putBoolean(EXTRA_MENU_SHARE, menuShareEnabled)
            val shareAction = menuShareAction
            if (shareAction != null) {
                putString(EXTRA_MENU_SHARE_ACTION_TOKEN, stashShareAction(shareAction))
            }
            putBoolean(EXTRA_ENABLE_JS_BRIDGE, enableJsBridge)
            putString(EXTRA_JS_BRIDGE_NAME, jsBridgeName)
            putBoolean(EXTRA_ENABLE_ERROR_PAGES, enableErrorPages)
            putBoolean(EXTRA_ENABLE_HTTP_ERROR_PAGES, enableHttpErrorPages)
            putBoolean(EXTRA_HTTP_ERROR_REPLACE_HTML, httpErrorReplaceHtml)
            putString(EXTRA_ERROR_PAGE_NETWORK, errorPageNetwork)
            putString(EXTRA_ERROR_PAGE_NOT_FOUND, errorPageNotFound)
            putString(EXTRA_ERROR_PAGE_SERVER, errorPageServer)
            putString(EXTRA_ERROR_PAGE_GENERIC, errorPageGeneric)
        }
    }

    fun writeToIntent(intent: Intent) {
        intent.putExtras(toBundle())
    }

    companion object {
        /**
         * 错误页自定义地址支持的格式（与 [io.coderf.arklab.common.helper.WebViewLocalUrlResolver] /
         * [WebViewUrlTypeEnum.AUTO] 一致）：
         *
         * 1. **assets 相对路径**（推荐）：`error/offline.html`、`webview/404.html`
         *    → 映射为 `https://{domain}/assets/{path}`，文件放在宿主或依赖模块的 `assets/` 下。
         * 2. **http / https 网络页**：`https://cdn.example.com/error/offline.html`
         * 3. **本地约定协议**：`local://相对filesDir`、`external://…`、`download://…`
         * 4. **旧 assets 写法**：`file:///android_asset/xxx.html`
         *
         * 页内「重新加载」请继续使用同域 `/__arklab_webview_retry__` 或 `arklab://webview/retry`，
         * 以便原生拦截后回到业务原地址。
         */
        const val ERROR_PAGE_PATH_DOC: String =
            "assets相对路径 | http(s):// | local:// | external:// | download:// | file:///android_asset/"

        const val EXTRA_TITLE: String = "titleText"
        const val EXTRA_URL_TYPE: String = "urlType"
        const val EXTRA_LOAD_URL: String = "loadUrl"
        const val EXTRA_TOOLBAR: String = "toolbar"
        const val EXTRA_HAS_MENU: String = "hasMenu"
        const val EXTRA_MENU_REFRESH: String = "menuRefresh"
        const val EXTRA_MENU_OPEN_BROWSER: String = "menuOpenBrowser"
        const val EXTRA_MENU_COPY_LINK: String = "menuCopyLink"
        const val EXTRA_MENU_SHARE: String = "menuShare"

        /** Intent 暂存自定义分享回调的令牌（进程内有效） */
        const val EXTRA_MENU_SHARE_ACTION_TOKEN: String = "menuShareActionToken"
        const val EXTRA_DOMAIN: String = "domain"

        private val pendingShareActions =
            ConcurrentHashMap<String, OnWebViewShareAction>()

        private fun stashShareAction(action: OnWebViewShareAction): String {
            val token = UUID.randomUUID().toString()
            pendingShareActions[token] = action
            return token
        }

        private fun takeShareAction(token: String?): OnWebViewShareAction? {
            if (token.isNullOrEmpty()) {
                return null
            }
            return pendingShareActions.remove(token)
        }

        const val EXTRA_ENABLE_JS_BRIDGE: String = "enableJsBridge"

        /** Intent / Bundle：Bridge 注入名 */
        const val EXTRA_JS_BRIDGE_NAME: String = "jsBridgeName"
        const val EXTRA_ENABLE_ERROR_PAGES: String = "enableErrorPages"
        const val EXTRA_ENABLE_HTTP_ERROR_PAGES: String = "enableHttpErrorPages"
        const val EXTRA_HTTP_ERROR_REPLACE_HTML: String = "httpErrorReplaceHtml"
        const val EXTRA_ERROR_PAGE_NETWORK: String = "errorPageNetwork"
        const val EXTRA_ERROR_PAGE_NOT_FOUND: String = "errorPageNotFound"
        const val EXTRA_ERROR_PAGE_SERVER: String = "errorPageServer"
        const val EXTRA_ERROR_PAGE_GENERIC: String = "errorPageGeneric"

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
                .setMenuActionsEnabled(
                    bundle.getBoolean(EXTRA_MENU_REFRESH, true),
                    bundle.getBoolean(EXTRA_MENU_OPEN_BROWSER, true),
                    bundle.getBoolean(EXTRA_MENU_COPY_LINK, true),
                    bundle.getBoolean(EXTRA_MENU_SHARE, true),
                )
                .setMenuShareAction(
                    takeShareAction(bundle.getString(EXTRA_MENU_SHARE_ACTION_TOKEN)),
                )
                .setEnableJsBridge(bundle.getBoolean(EXTRA_ENABLE_JS_BRIDGE, false))
                .setJsBridgeName(
                    bundle.getString(EXTRA_JS_BRIDGE_NAME) ?: WebViewJsBridge.DEFAULT_BRIDGE_NAME,
                )
                .setEnableErrorPages(bundle.getBoolean(EXTRA_ENABLE_ERROR_PAGES, true))
                .setEnableHttpErrorPages(bundle.getBoolean(EXTRA_ENABLE_HTTP_ERROR_PAGES, false))
                .setHttpErrorReplaceHtml(bundle.getBoolean(EXTRA_HTTP_ERROR_REPLACE_HTML, false))
                .setErrorPages(
                    bundle.getString(EXTRA_ERROR_PAGE_NETWORK),
                    bundle.getString(EXTRA_ERROR_PAGE_NOT_FOUND),
                    bundle.getString(EXTRA_ERROR_PAGE_SERVER),
                    bundle.getString(EXTRA_ERROR_PAGE_GENERIC),
                )
        }

        @JvmStatic
        fun fromIntent(intent: Intent?): WebViewConfig {
            return fromBundle(intent?.extras)
        }
    }
}
