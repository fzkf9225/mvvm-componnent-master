package io.coderf.arklab.user.api;

import androidx.annotation.Nullable;

import io.coderf.arklab.common.api.MMKVHelper;
import io.coderf.arklab.common.bean.Code.ResponseCode;
import io.coderf.arklab.userapi.bean.UserInfo;

/**
 * 用户登录等相关信息。
 * <p>
 * Token / 账号密码 / UserInfo 走 {@link MMKVHelper} 加密库；登录态开关、协议、baseUrl 仍用明文库。
 * 旧明文敏感数据在 {@link #migrateSecureStorageOnce()} 一次性迁入，读路径不再兜底。
 * </p>
 *
 * @author fz
 * @version 1.1
 * @since 1.0
 * @created 2017/5/23
 * @updated 2026/12/10 14:10
 */
public class UserAccountHelper {
    public static final String TOKEN_DATA = "TOKEN_DATA";
    static final String TOKEN_DATA_STRING_REFRESH = "TOKEN_DATA_STRING_REFRESH";

    private static final String USER_STATE = "USER_STATE";
    private static final String USER_INFO = "USER_INFO";
    private static final String USER_ACCOUNT = "USER_ACCOUNT";
    private static final String USER_PASSWORD = "USER_PASSWORD";
    private static final String BASE_URL = "base_url";
    private static final String AGREE_AGREEMENT = "agreeAgreement";

    /**
     * 在 {@code Config.init}（已 {@link MMKVHelper#initSecureStorage}）之后调用一次：
     * 把历史明文敏感 key 迁入加密库并打迁移标记。幂等。
     */
    public static synchronized void migrateSecureStorageOnce() {
        MMKVHelper helper = MMKVHelper.getInstance();
        if (helper.isSecureMigrated()) {
            return;
        }
        helper.migrateSensitiveStringsOnce(
                TOKEN_DATA,
                TOKEN_DATA_STRING_REFRESH,
                USER_ACCOUNT,
                USER_PASSWORD);
        helper.migrateSensitiveParcelableOnce(USER_INFO, UserInfo.class);
        helper.markSecureMigrated();
    }

    /**
     * 是否已登录。
     * <p>
     * 以 access token + 用户信息 + 登录开关为准。
     * refresh_token 由服务端可选下发（见 LoginRepository），缺失时不应判未登录；
     * 旧明文 {@code getString(key)} 缺省为 {@code ""}，曾把「无 refresh」误判为已登录条件满足，
     * 迁到 Secure 后缺省为 {@code null} 才暴露该问题。
     * </p>
     */
    public static boolean isLogin() {
        String token = getToken();
        if (token == null || token.isEmpty()) {
            return false;
        }
        if (getUser() == null) {
            return false;
        }
        return getLoginState();
    }

    public static void saveLoginState(UserInfo userInfo, boolean isSuccess) {
        if (isSuccess) {
            if (userInfo == null || userInfo.getId() == null || userInfo.getId().isEmpty()) {
                throw new IllegalArgumentException(
                        "saveLoginState(success) requires UserInfo with non-blank id");
            }
        }
        if (userInfo == null) {
            MMKVHelper.getInstance().removeSecureValueForKey(USER_INFO);
        } else {
            MMKVHelper.getInstance().putSecure(USER_INFO, userInfo);
        }
        MMKVHelper.getInstance().put(USER_STATE, isSuccess);
    }

    public static boolean isAgree() {
        return MMKVHelper.getInstance().getBoolean(AGREE_AGREEMENT, false);
    }

    public static void setAgreement(boolean isAgree) {
        MMKVHelper.getInstance().put(AGREE_AGREEMENT, isAgree);
    }

    private static boolean getLoginState() {
        return MMKVHelper.getInstance().getBoolean(USER_STATE, false);
    }

    public static void saveLoginPast(boolean isSuccess) {
        MMKVHelper.getInstance().put(USER_STATE, isSuccess);
    }

    @Nullable
    public static UserInfo getUser() {
        try {
            return MMKVHelper.getInstance().getSecureParcelable(USER_INFO, UserInfo.class);
        } catch (RuntimeException e) {
            MMKVHelper.getInstance().removeSecureValueForKey(USER_INFO);
            return null;
        }
    }

    public static void exit() {
        MMKVHelper.getInstance().removeSecureValueForKey(USER_INFO);
        MMKVHelper.getInstance().put(USER_STATE, false);
        clearToken();
    }

    public static void saveUserMessage(String account, String password) {
        MMKVHelper.getInstance().putSecure(USER_ACCOUNT, account);
        MMKVHelper.getInstance().putSecure(USER_PASSWORD, password);
    }

    public static void saveAccount(String account) {
        MMKVHelper.getInstance().putSecure(USER_ACCOUNT, account);
    }

    public static void savePassword(String password) {
        MMKVHelper.getInstance().putSecure(USER_PASSWORD, password);
    }

    @Nullable
    public static String getAccount() {
        return MMKVHelper.getInstance().getSecureString(USER_ACCOUNT, null);
    }

    @Nullable
    public static String getPassword() {
        return MMKVHelper.getInstance().getSecureString(USER_PASSWORD, null);
    }

    public static void setToken(String token) {
        MMKVHelper.getInstance().putSecure(TOKEN_DATA, token);
    }

    public static void clearToken() {
        MMKVHelper.getInstance().removeSecureValuesForKeys(
                new String[]{TOKEN_DATA_STRING_REFRESH, TOKEN_DATA});
    }

    @Nullable
    public static String getToken() {
        return MMKVHelper.getInstance().getSecureString(TOKEN_DATA, null);
    }

    public static void setRefreshToken(String token) {
        MMKVHelper.getInstance().putSecure(TOKEN_DATA_STRING_REFRESH, token);
    }

    @Nullable
    public static String getRefreshToken() {
        return MMKVHelper.getInstance().getSecureString(TOKEN_DATA_STRING_REFRESH, null);
    }

    public static boolean isLoginPast(String code) {
        return ResponseCode.LOGIN_PAST.equals(code)
                || ResponseCode.TOKEN_ERROR.equals(code)
                || ResponseCode.FAILURE.equals(code);
    }

    public static boolean isNoPermission(String code) {
        return ResponseCode.NO_PERMISSION.equals(code);
    }

    public static void saveBaseUrl(String baseUrl) {
        MMKVHelper.getInstance().put(BASE_URL, baseUrl);
    }

    @Nullable
    public static String getBaseUrl() {
        return MMKVHelper.getInstance().getString(BASE_URL, null);
    }
}
