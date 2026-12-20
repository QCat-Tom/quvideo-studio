package com.quvideo.studio.auth;

import com.quvideo.studio.common.BusinessException;
import org.springframework.http.HttpStatus;

/**
 * 请求级用户上下文；由鉴权拦截器写入，请求结束后清理。
 */
public final class UserContext {

    private static final ThreadLocal<CurrentUser> CURRENT_USER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(CurrentUser user) {
        CURRENT_USER.set(user);
    }

    public static CurrentUser get() {
        return CURRENT_USER.get();
    }

    public static CurrentUser require() {
        CurrentUser user = CURRENT_USER.get();
        if (user == null) {
            throw new BusinessException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED, "未登录或会话已过期");
        }
        return user;
    }

    public static void clear() {
        CURRENT_USER.remove();
    }
}
