package com.business.integration.common.util;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Security工具类
 * 用于获取当前登录用户信息
 *
 * @author 业务集成团队
 * @since 2025-11-17
 */
public class SecurityUtils {

    /**
     * 获取当前登录用户的用户ID
     * JWT过滤器将userId存储在Authentication的principal中
     *
     * @return 用户ID,如果未登录返回null
     */
    public static String getCurrentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        return principal != null ? principal.toString() : null;
    }

    /**
     * 判断当前用户是否已登录
     *
     * @return 是否已登录
     */
    public static boolean isAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated();
    }
}
