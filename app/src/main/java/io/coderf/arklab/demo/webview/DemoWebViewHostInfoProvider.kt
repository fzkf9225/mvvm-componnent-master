package io.coderf.arklab.demo.webview

import io.coderf.arklab.common.api.Config
import io.coderf.arklab.common.webview.bridge.spi.WebViewHostInfoProvider
import io.coderf.arklab.user.api.UserAccountHelper
import org.json.JSONObject

/**
 * Demo 宿主侧 [WebViewHostInfoProvider] 实现示例。
 * <p>从 [UserAccountHelper] 组装<strong>安全</strong>字段给 H5（{@code User.getInfo} / {@code Env.getInfo}）。
 * 业务项目可照此实现并 {@code Config.setWebViewHostInfoProvider(...)}。</p>
 * <p>不含 password；token 请用 {@code User.getToken}。</p>
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2026/12/11 14:45
 */
class DemoWebViewHostInfoProvider : WebViewHostInfoProvider {

    /**
     * 用户画像 JSON；未登录仅 {@code loggedIn:false}。
     */
    override fun getUserInfoJson(): String {
        val json = JSONObject()
        val loggedIn = UserAccountHelper.isLogin()
        json.put("loggedIn", loggedIn)
        if (!loggedIn) {
            return json.toString()
        }
        val user = UserAccountHelper.getUser()
        if (user == null) {
            json.put("hasProfile", false)
            return json.toString()
        }
        json.put("hasProfile", true)
        json.putIfPresent("id", user.id)
        json.putIfPresent("userName", user.userName)
        json.putIfPresent("realName", user.realName)
        json.putIfPresent("phone", user.phone)
        json.putIfPresent("email", user.email)
        json.putIfPresent("userIcon", user.userIcon)
        json.putIfPresent("workOrgId", user.workOrgId)
        json.putIfPresent("workOrgName", user.workOrgName)
        json.putIfPresent("position", user.position)
        json.putIfPresent("sex", user.sex)
        json.putIfPresent("status", user.status)
        user.identity?.let { json.put("identity", it) }
        return json.toString()
    }

    /** refreshToken，供 {@code User.getRefreshToken}。 */
    override fun getRefreshToken(): String? = UserAccountHelper.getRefreshToken()

    /**
     * 业务环境：baseUrl / folderName / env。
     */
    override fun getEnvInfoJson(): String {
        return JSONObject().apply {
            putIfPresent("baseUrl", UserAccountHelper.getBaseUrl())
            putIfPresent("folderName", Config.getInstance().folderName)
            put("env", "demo")
        }.toString()
    }

    private fun JSONObject.putIfPresent(key: String, value: String?) {
        if (value != null) {
            put(key, value)
        }
    }
}
