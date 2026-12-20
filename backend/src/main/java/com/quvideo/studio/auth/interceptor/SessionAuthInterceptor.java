package com.quvideo.studio.auth.interceptor;

import com.quvideo.studio.auth.CurrentUser;
import com.quvideo.studio.auth.UserContext;
import com.quvideo.studio.auth.service.AuthService;
import com.quvideo.studio.common.BusinessException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class SessionAuthInterceptor implements HandlerInterceptor {

    private final AuthService authService;

    public SessionAuthInterceptor(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 预检请求不携带业务凭据，交给 CORS 处理器
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        String token = readSessionToken(request);
        if (token == null || token.isBlank()) {
            throw unauthorized();
        }
        CurrentUser user = authService.findUserBySessionToken(token);
        if (user == null) {
            throw unauthorized();
        }
        UserContext.set(user);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }

    private String readSessionToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (AuthService.SESSION_COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private BusinessException unauthorized() {
        return new BusinessException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED, "未登录或会话已过期");
    }
}
