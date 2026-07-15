package com.business.integration.common.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Component
public class JwtUtil {

  @Value("${jwt.secret:}")
  private String secret;

  @Value("${jwt.expiration:604800}")
  private Long expiration;

  /**
   * 生成 JWT Token
   *
   * @param userId   用户ID
   * @param username 用户名
   * @param userType 用户类型
   * @return JWT Token
   */
  public String generateToken(String userId, String username, String userType) {
    Map<String, Object> claims = new HashMap<>();
    claims.put("userId", userId);
    claims.put("username", username);
    claims.put("userType", userType);
    return createToken(claims, username);
  }

  /**
   * 创建 Token
   *
   * @param claims  自定义声明
   * @param subject 主题（用户名）
   * @return JWT Token
   */
  private String createToken(Map<String, Object> claims, String subject) {
    Date now = new Date();
    Date expirationDate = new Date(now.getTime() + expiration * 1000);

    SecretKey key = getSigningKey();

    return Jwts.builder()
        .claims(claims)
        .subject(subject)
        .issuedAt(now)
        .expiration(expirationDate)
        .signWith(key)
        .compact();
  }

  /**
   * 从 Token 中获取用户名
   *
   * @param token JWT Token
   * @return 用户名
   */
  public String getUsernameFromToken(String token) {
    return getClaimsFromToken(token).getSubject();
  }

  /**
   * 从 Token 中获取用户ID
   *
   * @param token JWT Token
   * @return 用户ID
   */
  public String getUserIdFromToken(String token) {
    return getClaimsFromToken(token).get("userId", String.class);
  }

  /**
   * 从 Token 中获取用户类型
   *
   * @param token JWT Token
   * @return 用户类型
   */
  public String getUserTypeFromToken(String token) {
    return getClaimsFromToken(token).get("userType", String.class);
  }

  /**
   * 验证 Token 是否有效
   *
   * @param token    JWT Token
   * @param username 用户名
   * @return 是否有效
   */
  public Boolean validateToken(String token, String username) {
    try {
      final String tokenUsername = getUsernameFromToken(token);
      return (tokenUsername.equals(username) && !isTokenExpired(token));
    } catch (Exception e) {
      return false;
    }
  }

  /**
   * 判断 Token 是否过期
   *
   * @param token JWT Token
   * @return 是否过期
   */
  private Boolean isTokenExpired(String token) {
    final Date expiration = getExpirationDateFromToken(token);
    return expiration.before(new Date());
  }

  /**
   * 从 Token 中获取过期时间
   *
   * @param token JWT Token
   * @return 过期时间
   */
  private Date getExpirationDateFromToken(String token) {
    return getClaimsFromToken(token).getExpiration();
  }

  /**
   * 从 Token 中获取所有声明
   *
   * @param token JWT Token
   * @return Claims
   */
  private Claims getClaimsFromToken(String token) {
    SecretKey key = getSigningKey();
    return Jwts.parser()
        .verifyWith(key)
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }

  /**
   * 获取 Token 过期时间（秒）
   *
   * @return 过期时间（秒）
   */
  public Long getExpiration() {
    return expiration;
  }

  private SecretKey getSigningKey() {
    if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 64) {
      throw new IllegalStateException("JWT_SECRET 未配置或长度不足 64 字节");
    }
    return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
  }
}
