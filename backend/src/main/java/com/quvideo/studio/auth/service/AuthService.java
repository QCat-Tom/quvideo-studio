package com.quvideo.studio.auth.service;

import com.quvideo.studio.auth.CurrentUser;
import com.quvideo.studio.auth.entity.UserEntity;
import com.quvideo.studio.auth.mapper.UserMapper;
import com.quvideo.studio.auth.mapper.UserSessionMapper;
import com.quvideo.studio.common.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthService {

    public static final String SESSION_COOKIE_NAME = "STUDIO_SESSION";

    public static final Duration SESSION_TTL = Duration.ofHours(24);

    private final UserMapper userMapper;
    private final UserSessionMapper userSessionMapper;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(UserMapper userMapper, UserSessionMapper userSessionMapper) {
        this.userMapper = userMapper;
        this.userSessionMapper = userSessionMapper;
    }

    public CurrentUser verifyCredentials(String username, String password) {
        UserEntity user = userMapper.selectByUsername(username);
        // 用户不存在与密码错误返回同一错误，避免账号探测
        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BusinessException("INVALID_CREDENTIALS", HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        return toCurrentUser(user);
    }

    public String createSession(Long userId) {
        String token = UUID.randomUUID().toString();
        userSessionMapper.insert(token, userId, LocalDateTime.now().plus(SESSION_TTL));
        return token;
    }

    public CurrentUser findUserBySessionToken(String token) {
        UserEntity user = userSessionMapper.selectValidSessionUser(token);
        return user == null ? null : toCurrentUser(user);
    }

    public void deleteSession(String token) {
        userSessionMapper.deleteByToken(token);
    }

    private CurrentUser toCurrentUser(UserEntity user) {
        return new CurrentUser(user.getId(), user.getUsername(), user.getDisplayName());
    }
}
