package com.business.integration.common.utils;

import cn.hutool.core.util.StrUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

/**
 * IP工具类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Slf4j
public class IpUtil {

  private static final String UNKNOWN = "unknown";
  private static final String LOCALHOST_IPV4 = "127.0.0.1";
  private static final String LOCALHOST_IPV6 = "0:0:0:0:0:0:0:1";

  /**
   * 获取客户端IP地址
   *
   * @param request 请求对象
   * @return IP地址
   */
  public static String getIpAddress(HttpServletRequest request) {
    if (request == null) {
      return UNKNOWN;
    }

    String ip = request.getHeader("X-Forwarded-For");
    if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
      ip = request.getHeader("Proxy-Client-IP");
    }
    if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
      ip = request.getHeader("WL-Proxy-Client-IP");
    }
    if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
      ip = request.getHeader("HTTP_X_FORWARDED_FOR");
    }
    if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
      ip = request.getHeader("HTTP_X_FORWARDED");
    }
    if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
      ip = request.getHeader("HTTP_X_CLUSTER_CLIENT_IP");
    }
    if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
      ip = request.getHeader("HTTP_CLIENT_IP");
    }
    if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
      ip = request.getHeader("HTTP_FORWARDED_FOR");
    }
    if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
      ip = request.getHeader("HTTP_FORWARDED");
    }
    if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
      ip = request.getHeader("HTTP_VIA");
    }
    if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
      ip = request.getHeader("REMOTE_ADDR");
    }
    if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
      ip = request.getRemoteAddr();
    }

    // 对于通过多个代理的情况，第一个IP为客户端真实IP
    if (StrUtil.isNotBlank(ip) && ip.contains(",")) {
      ip = ip.split(",")[0].trim();
    }

    // 将IPv6本地地址转换为IPv4
    if (LOCALHOST_IPV6.equals(ip)) {
      ip = LOCALHOST_IPV4;
    }

    return ip;
  }

  /**
   * 根据IP获取地理位置（简化版）
   * 实际项目中可以接入IP地址库（如高德、百度等）
   *
   * @param ip IP地址
   * @return 地理位置
   */
  public static String getLocationByIp(String ip) {
    if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
      return "未知";
    }

    // 本地地址
    if (LOCALHOST_IPV4.equals(ip) || "localhost".equals(ip)) {
      return "本地";
    }

    // 内网地址
    if (isInternalIp(ip)) {
      return "内网IP";
    }

    // TODO: 实际项目中接入IP地址库
    return "未知地区";
  }

  /**
   * 判断是否为内网IP
   *
   * @param ip IP地址
   * @return 是否为内网IP
   */
  private static boolean isInternalIp(String ip) {
    if (StrUtil.isBlank(ip)) {
      return false;
    }

    String[] parts = ip.split("\\.");
    if (parts.length != 4) {
      return false;
    }

    try {
      int first = Integer.parseInt(parts[0]);
      int second = Integer.parseInt(parts[1]);

      // 10.0.0.0 ~ 10.255.255.255
      if (first == 10) {
        return true;
      }

      // 172.16.0.0 ~ 172.31.255.255
      if (first == 172 && second >= 16 && second <= 31) {
        return true;
      }

      // 192.168.0.0 ~ 192.168.255.255
      if (first == 192 && second == 168) {
        return true;
      }

      return false;
    } catch (Exception e) {
      return false;
    }
  }
}
