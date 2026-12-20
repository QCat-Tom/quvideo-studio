package com.quvideo.studio.auth.dto;

import com.quvideo.studio.auth.CurrentUser;

public class UserResponse {

    private final Long userId;
    private final String username;
    private final String displayName;

    public UserResponse(Long userId, String username, String displayName) {
        this.userId = userId;
        this.username = username;
        this.displayName = displayName;
    }

    public static UserResponse from(CurrentUser user) {
        return new UserResponse(user.id(), user.username(), user.displayName());
    }

    public Long getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }
}
