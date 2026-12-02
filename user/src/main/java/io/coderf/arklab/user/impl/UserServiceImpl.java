package io.coderf.arklab.user.impl;

import javax.inject.Inject;

import io.coderf.arklab.user.api.UserAccountHelper;
import io.coderf.arklab.userapi.UserService;
import io.coderf.arklab.userapi.bean.UserInfo;


/**
 * UserServiceImpl 类。
 *
 * @author fz
 * @version 1.0
 * @since 1.0
 * @created 2021/6/30 9:24
 */
public class UserServiceImpl implements UserService {
    @Inject
    public UserServiceImpl() {
    }

    @Override
    public boolean isLogin() {
        return UserAccountHelper.isLogin();
    }

    @Override
    public boolean isLoginPast(String code) {
        if (code == null) {
            return false;
        }
        return UserAccountHelper.isLoginPast(code);
    }

    @Override
    public boolean isNoPermission(String code) {
        if (code == null) {
            return false;
        }
        return UserAccountHelper.isNoPermission(code);
    }

    @Override
    public String getToken() {
        return UserAccountHelper.getToken();
    }

    @Override
    public void saveLoginPast(boolean isSuccess) {
        UserAccountHelper.saveLoginPast(isSuccess);
    }

    @Override
    public String getAccount() {
        return UserAccountHelper.getAccount();
    }

    @Override
    public String getPassword() {
        return UserAccountHelper.getPassword();
    }

    @Override
    public void setToken(String token) {
        UserAccountHelper.setToken(token);
    }

    @Override
    public String getUserId() {
        if (!UserAccountHelper.isLogin()) {
            return null;
        }
        // isLogin 后仍可能竞态/脏数据导致 getUser() 为空。
        UserInfo user = UserAccountHelper.getUser();
        return user != null ? user.getId() : null;
    }


}
