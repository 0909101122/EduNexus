package com.business.integration.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * 兼容性转发控制器：把常见未加 /api 前缀的前端请求转发到 /api 前缀下的对应接口
 * 目前用于兼容老前端直接请求 /question-import/... 等路径
 */
@RestController
@Slf4j
public class ForwardController {

  @RequestMapping({"/question-import/**", "/question-import"})
  public void forwardQuestionImport(HttpServletRequest request, HttpServletResponse response) throws IOException {
    forwardToApi(request, response);
  }

  @RequestMapping({"/question-bank/**", "/question-bank"})
  public void forwardQuestionBank(HttpServletRequest request, HttpServletResponse response) throws IOException {
    forwardToApi(request, response);
  }

  @RequestMapping({"/question/**", "/question"})
  public void forwardQuestion(HttpServletRequest request, HttpServletResponse response) throws IOException {
    forwardToApi(request, response);
  }

  @RequestMapping({"/ai/**", "/ai"})
  public void forwardAi(HttpServletRequest request, HttpServletResponse response) throws IOException {
    forwardToApi(request, response);
  }

  @RequestMapping({"/system/**", "/system"})
  public void forwardSystem(HttpServletRequest request, HttpServletResponse response) throws IOException {
    forwardToApi(request, response);
  }

  @RequestMapping({"/classes/**", "/classes"})
  public void forwardClasses(HttpServletRequest request, HttpServletResponse response) throws IOException {
    forwardToApi(request, response);
  }

  @RequestMapping({"/chapter/**", "/chapter"})
  public void forwardChapter(HttpServletRequest request, HttpServletResponse response) throws IOException {
    forwardToApi(request, response);
  }

  @RequestMapping({"/knowledge-point/**", "/knowledge-point"})
  public void forwardKnowledgePoint(HttpServletRequest request, HttpServletResponse response) throws IOException {
    forwardToApi(request, response);
  }

  @RequestMapping({"/neo4j/**", "/neo4j"})
  public void forwardNeo4j(HttpServletRequest request, HttpServletResponse response) throws IOException {
    forwardToApi(request, response);
  }

  @RequestMapping({"/file/**", "/file"})
  public void forwardFile(HttpServletRequest request, HttpServletResponse response) throws IOException {
    forwardToApi(request, response);
  }

  // 通用转发实现
  private void forwardToApi(HttpServletRequest request, HttpServletResponse response) throws IOException {
    try {
      String uri = request.getRequestURI(); // e.g. /question-import/list
      String target = "/api" + uri; // /api/question-import/list
      log.info("Forwarding request {} -> {}", uri, target);
      RequestDispatcher dispatcher = request.getRequestDispatcher(target);
      dispatcher.forward(request, response);
    } catch (Exception e) {
      log.error("Failed to forward request", e);
      response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Forward failed");
    }
  }
}


