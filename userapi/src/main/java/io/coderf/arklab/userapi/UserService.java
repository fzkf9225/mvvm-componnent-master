package io.coderf.arklab.userapi;

import androidx.annotation.Nullable;

/**
 * UserService 接口。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2021/6/30 9:23
 */
public interface UserService {
    /**
     * 是否登陆
     * @return true：已登陆
     */
    boolean isLogin();

    /**
     * 是否登陆超时
     * @param code 错误码；null 视为未超时
     * @return true：登陆超时
     */
    boolean isLoginPast(@Nullable String code);

    /**
     * 是否没有接口访问权限
     * @param code 错误码；null 视为有权限
     * @return true：没有接口访问权限
     */
    boolean isNoPermission(@Nullable String code);

    /**
     * 获取 token
     * @return token 值，未登录可为 null
     */
    @Nullable
    String getToken();

    /**
     * 保存登陆状态
     * @param isSuccess 是否成功
     */
    void saveLoginPast(boolean isSuccess);

    /**
     * 获取用户名
     * @return 账号，未保存可为 null
     */
    @Nullable
    String getAccount();

    /**
     * 获取密码
     * @return 密码，未保存可为 null
     */
    @Nullable
    String getPassword();

    /**
     * 保存 token；传 null 表示清空本地 token（由实现决定）
     * @param token token 值
     */
    void setToken(@Nullable String token);

    /**
     * 获取当前用户 id
     * @return 用户 id，未登录或脏状态可为 null
     */
    @Nullable
    String getUserId();
}
