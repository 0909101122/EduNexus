package com.business.integration.filter;

import com.business.integration.common.utils.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;

/**
 * JWT 认证过滤器
 * 从请求头中提取 JWT token 并验证
 *
 * @author 业务集成团队
 * @since 2025-10-22
 */
@Slf4j
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            // 从 Authorization 头中获取 token
            String token = extractToken(request);

            // 如果存在 token 且有效，则设置认证信息
            if (StringUtils.hasText(token)) {
                try {
                    // 获取用户名和用户ID
                    String username = jwtUtil.getUsernameFromToken(token);
                    String userId = jwtUtil.getUserIdFromToken(token);

                    // 验证 token（需要 username 参数）
                    if (jwtUtil.validateToken(token, username)) {
                        // 创建认证对象,将userId作为principal
                        Authentication authentication = new UsernamePasswordAuthenticationToken(
                                userId, null, new ArrayList<>()
                        );

                        // 设置到 Security Context
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                        log.debug("✅ JWT token validated for user: {} (ID: {})", username, userId);
                    } else {
                        log.warn("❌ JWT token validation failed for user: {}", username);
                    }
                } catch (Exception e) {
                    log.warn("❌ Failed to parse JWT token: {}", e.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("JWT authentication filter error: {}", e.getMessage());
        }

        filterChain.doFilter(request, response);
    }

    /**
     * 从请求头中提取 JWT token
     * 支持格式: "Bearer <token>" 或直接 "<token>"
     */
    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");

        if (StringUtils.hasText(bearerToken)) {
            if (bearerToken.startsWith("Bearer ")) {
                return bearerToken.substring(7);
            }
            return bearerToken;
        }

        return null;
    }
}
