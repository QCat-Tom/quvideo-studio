package com.quvideo.studio.auth;

/**
 * 当前登录用户在请求线程内的快照。
 */
public record CurrentUser(Long id, String username, String displayName) {
}
