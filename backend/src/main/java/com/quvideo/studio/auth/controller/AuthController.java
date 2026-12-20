package com.quvideo.studio.auth.controller;

import com.quvideo.studio.auth.CurrentUser;
import com.quvideo.studio.auth.UserContext;
import com.quvideo.studio.auth.dto.LoginRequest;
import com.quvideo.studio.auth.dto.UserResponse;
import com.quvideo.studio.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@Valid @RequestBody LoginRequest request) {
        CurrentUser user = authService.verifyCredentials(request.getUsername(), request.getPassword());
        String token = authService.createSession(user.id());
        ResponseCookie cookie = buildSessionCookie(token, AuthService.SESSION_TTL);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(UserResponse.from(user));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = AuthService.SESSION_COOKIE_NAME, required = false) String token) {
        if (token != null && !token.isBlank()) {
            authService.deleteSession(token);
        }
        ResponseCookie clearedCookie = buildSessionCookie("", Duration.ZERO);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearedCookie.toString())
                .build();
    }

    @GetMapping("/me")
    public UserResponse me() {
        return UserResponse.from(UserContext.require());
    }

    private ResponseCookie buildSessionCookie(String value, Duration maxAge) {
        return ResponseCookie.from(AuthService.SESSION_COOKIE_NAME, value)
                .httpOnly(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(maxAge)
                .build();
    }
}
