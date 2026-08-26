package com.innflow.controller;

import com.innflow.common.ApiException;
import com.innflow.common.AuthUser;
import com.innflow.config.AuthInterceptor;
import jakarta.servlet.http.HttpServletRequest;

public final class CurrentUserUtil {

    private CurrentUserUtil() {
    }

    public static AuthUser current(HttpServletRequest request) {
        AuthUser user = (AuthUser) request.getAttribute(AuthInterceptor.CURRENT_USER_ATTR);
        if (user == null) {
            throw ApiException.forbidden("无法获取当前登录用户");
        }
        return user;
    }

    public static AuthUser requireManager(HttpServletRequest request) {
        AuthUser user = current(request);
        if (!user.isManager()) {
            throw ApiException.forbidden("该操作仅店长可执行");
        }
        return user;
    }
}
