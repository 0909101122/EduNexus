package com.business.integration.common.aspect;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.business.integration.common.annotation.OperLog;
import com.business.integration.common.utils.IpUtil;
import com.business.integration.entity.SysOperLog;
import com.business.integration.service.OperLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * 操作日志切面
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Aspect
@Component
@Slf4j
public class OperLogAspect {

  @Autowired
  private OperLogService operLogService;

  /**
   * 环绕通知，记录操作日志
   */
  @Around("@annotation(com.business.integration.common.annotation.OperLog)")
  public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
    long startTime = System.currentTimeMillis();
    SysOperLog operLog = new SysOperLog();
    operLog.setOperTime(LocalDateTime.now());
    operLog.setOperStatus("SUCCESS");

    // 获取请求信息
    ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
    HttpServletRequest request = attributes != null ? attributes.getRequest() : null;

    if (request != null) {
      operLog.setRequestMethod(request.getMethod());
      operLog.setRequestUrl(request.getRequestURI());
      operLog.setOperIp(IpUtil.getIpAddress(request));
      operLog.setOperLocation(IpUtil.getLocationByIp(operLog.getOperIp()));
    }

    // 获取注解信息
    MethodSignature signature = (MethodSignature) joinPoint.getSignature();
    Method method = signature.getMethod();
    OperLog operLogAnnotation = method.getAnnotation(OperLog.class);

    if (operLogAnnotation != null) {
      operLog.setOperModule(operLogAnnotation.module());
      operLog.setOperType(operLogAnnotation.type().name());
      operLog.setOperDesc(operLogAnnotation.desc());

      // 保存请求参数
      if (operLogAnnotation.saveRequestParam()) {
        Object[] args = joinPoint.getArgs();
        try {
          String params = JSONUtil.toJsonStr(Arrays.asList(args));
          // 限制参数长度
          if (params.length() > 2000) {
            params = params.substring(0, 2000) + "...";
          }
          operLog.setRequestParam(params);
        } catch (Exception e) {
          log.warn("保存请求参数失败", e);
          operLog.setRequestParam("参数序列化失败");
        }
      }
    }

    // 获取操作人信息（从 Token 或 Session 中获取）
    // TODO: 实际项目中从认证信息中获取当前用户
    try {
      // 这里简化处理，实际应该从 SecurityContext 或 JWT 中获取
      operLog.setOperUserId("system");
      operLog.setOperUserName("系统管理员");
    } catch (Exception e) {
      log.warn("获取操作人信息失败", e);
    }

    Object result = null;
    try {
      // 执行目标方法
      result = joinPoint.proceed();

      // 保存响应结果
      if (operLogAnnotation != null && operLogAnnotation.saveResponseResult()) {
        try {
          String response = JSONUtil.toJsonStr(result);
          // 限制响应长度
          if (response.length() > 2000) {
            response = response.substring(0, 2000) + "...";
          }
          operLog.setResponseResult(response);
        } catch (Exception e) {
          log.warn("保存响应结果失败", e);
          operLog.setResponseResult("结果序列化失败");
        }
      }
    } catch (Exception e) {
      // 操作失败
      operLog.setOperStatus("FAIL");
      operLog.setErrorMsg(getExceptionMessage(e));
      throw e;
    } finally {
      // 计算执行时长
      long endTime = System.currentTimeMillis();
      operLog.setExecutionTime(endTime - startTime);

      // 异步保存日志
      operLogService.saveOperLog(operLog);
    }

    return result;
  }

  /**
   * 获取异常信息
   */
  private String getExceptionMessage(Exception e) {
    String message = e.getMessage();
    if (StrUtil.isBlank(message)) {
      message = e.getClass().getSimpleName();
    }
    // 限制错误信息长度
    if (message.length() > 500) {
      message = message.substring(0, 500) + "...";
    }
    return message;
  }
}
