package com.business.integration.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * 兼容旧版前端未加 /api 前缀的 auth 路径，统一转发到 /api/auth/**
 */
@RestController
@Slf4j
public class AuthForwardController {

  @RequestMapping("/auth/**")
  public void forwardAuth(HttpServletRequest request, HttpServletResponse response) throws IOException {
    try {
      String uri = request.getRequestURI(); // e.g. /auth/login
      String target = "/api" + uri; // /api/auth/login
      log.info("Forwarding auth request {} -> {}", uri, target);
      RequestDispatcher dispatcher = request.getRequestDispatcher(target);
      dispatcher.forward(request, response);
    } catch (Exception e) {
      log.error("Failed to forward auth request", e);
      response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Forward failed");
    }
  }
}


