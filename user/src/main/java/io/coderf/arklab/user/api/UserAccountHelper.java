package io.coderf.arklab.user.api;

import io.coderf.arklab.common.api.MMKVHelper;
import io.coderf.arklab.common.bean.Code.ResponseCode;
import io.coderf.arklab.userapi.bean.UserInfo;

/**
 * 用户登录等相关信息
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2017/5/23
 */

public class UserAccountHelper {
    public static final String TOKEN_DATA = "TOKEN_DATA";
    static final String TOKEN_DATA_STRING_REFRESH = "TOKEN_DATA_STRING_REFRESH";

    /**
     * 用户登录是否成功
     */
    private static final String USER_STATE = "USER_STATE";
    /**
     * 用户信息
     */
    private static final String USER_INFO = "USER_INFO";

    /**
     * 登录账号
     */
    private static final String USER_ACCOUNT = "USER_ACCOUNT";
    /**
     * 登录密码
     */
    private static final String USER_PASSWORD = "USER_PASSWORD";
    /**
     * baseUrl地址
     */
    private static final String BASE_URL = "base_url";
    /**
     * 是否同意协议
     */
    private static final String AGREE_AGREEMENT = "agreeAgreement";

    /**
     * 判断是否登录
     *
     * @return 登录状态
     */
    public static boolean isLogin() {
        if (getToken() == null) {
            return false;
        }
        if (getRefreshToken() == null) {
            return false;
        }
        if (getUser() == null) {
            return false;
        }
        return getLoginState();
    }

    /**
     * 登录保存用户信息
     *
     * @param userInfo  用户相关信息
     * @param isSuccess 是否登录成功
     */
    public static void saveLoginState(UserInfo userInfo, boolean isSuccess) {
        // 成功态必须有用户；允许失败态写入 null 用户（清会话）。
        if (isSuccess) {
            if (userInfo == null || userInfo.getId() == null || userInfo.getId().isEmpty()) {
                throw new IllegalArgumentException(
                        "saveLoginState(success) requires UserInfo with non-blank id");
            }
        }
        MMKVHelper.getInstance().put(USER_INFO, userInfo);
        MMKVHelper.getInstance().put(USER_STATE, isSuccess);
    }
    /**
     * 获取是否同意协议
     */
    public static boolean isAgree()  {
        return MMKVHelper.getInstance().getBoolean(AGREE_AGREEMENT, false);
    }

    /**
     * 保存是否同意协议
     * @param isAgree token值
     */
    public static void setAgreement(boolean isAgree) {
        MMKVHelper.getInstance().put(AGREE_AGREEMENT, isAgree);
    }
    /**
     * 获取登录状态
     *
     * @return 是否登录成功
     */
    private static boolean getLoginState() {
        return MMKVHelper.getInstance().getBoolean(USER_STATE, false);
    }

    /**
     * 设置用户登录信息为失败，用来下次打开app的时候状态为登录失败
     *
     * @param isSuccess 设置用户登录过期，本地版判断
     */
    public static void saveLoginPast(boolean isSuccess) {
        MMKVHelper.getInstance().put(USER_STATE, isSuccess);
    }

    /**
     * 获取用户信息
     *
     * @return
     */
    @androidx.annotation.Nullable
    public static UserInfo getUser() {
        try {
            return (UserInfo) MMKVHelper.getInstance().getParcelable(USER_INFO, UserInfo.class);
        } catch (RuntimeException e) {
            // 损坏的 MMKV Parcel：清掉脏数据，避免启动后反复崩溃。
            MMKVHelper.getInstance().removeValueForKey(USER_INFO);
            return null;
        }
    }

    /**
     * 退出登录
     */
    public static void exit() {
        MMKVHelper.getInstance().removeValueForKey(USER_INFO);
        MMKVHelper.getInstance().put(USER_STATE, false);
        clearToken();
    }

    /**
     * 保存用户账号和密码
     *
     * @param account  账号
     * @param password 密码
     */
    public static void saveUserMessage(String account, String password) {
        MMKVHelper.getInstance().put(USER_ACCOUNT, account);
        MMKVHelper.getInstance().put(USER_PASSWORD, password);
    }

    /**
     * 保存用户账号和密码
     *
     * @param account 账号
     */
    public static void saveAccount(String account) {
        MMKVHelper.getInstance().put(USER_ACCOUNT, account);
    }

    /**
     * 保存用户账号和密码
     *
     * @param password 密码
     */
    public static void savePassword(String password) {
        MMKVHelper.getInstance().put(USER_PASSWORD, password);
    }

    public static String getAccount() {
        return MMKVHelper.getInstance().getString(USER_ACCOUNT, null);
    }

    public static String getPassword() {
        return MMKVHelper.getInstance().getString(USER_PASSWORD, null);
    }

    /**
     * 本地保存token值
     *
     * @param token token值
     */
    public static void setToken(String token) {
        MMKVHelper.getInstance().put(TOKEN_DATA, token);
    }

    /**
     * 清理 token / refreshToken（登录取消、退出等场景可调用）。
     */
    public static void clearToken() {
        MMKVHelper.getInstance().removeValuesForKeys(new String[]{TOKEN_DATA_STRING_REFRESH, TOKEN_DATA});
    }

    /**
     * 获取token值
     */
    public static String getToken() {
        return MMKVHelper.getInstance().getString(TOKEN_DATA, null);
    }

    /**
     * 本地保存token值
     *
     * @param token token值
     */
    public static void setRefreshToken(String token) {
        MMKVHelper.getInstance().put(TOKEN_DATA_STRING_REFRESH, token);
    }

    /**
     * 获取token值
     */
    public static String getRefreshToken() {
        return MMKVHelper.getInstance().getString(TOKEN_DATA_STRING_REFRESH);
    }

    public static boolean isLoginPast(String code) {
        return ResponseCode.LOGIN_PAST.equals(code)
                || ResponseCode.TOKEN_ERROR.equals(code)
                || ResponseCode.FAILURE.equals(code);
    }

    public static boolean isNoPermission(String code) {
        return ResponseCode.NO_PERMISSION.equals(code);
    }


    /**
     * 保存baseUrl
     *
     * @param baseUrl
     */
    public static void saveBaseUrl(String baseUrl) {
        MMKVHelper.getInstance().put(BASE_URL, baseUrl);
    }

    /**
     * 获取baseUrl请求地址
     */
    public static String getBaseUrl() {
        return MMKVHelper.getInstance().getString(BASE_URL, null);
    }

}
