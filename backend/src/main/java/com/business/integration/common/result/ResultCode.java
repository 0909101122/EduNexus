package com.business.integration.common.result;

import lombok.Getter;

/**
 * 返回状态码枚举
 *
 * @author System
 */
@Getter
public enum ResultCode {
    
    /** 成功 */
    SUCCESS(200, "操作成功"),
    
    /** 失败 */
    ERROR(500, "操作失败"),
    
    /** 参数错误 */
    PARAM_ERROR(400, "参数错误"),
    
    /** 未授权 */
    UNAUTHORIZED(401, "未授权，请登录"),
    
    /** 无权限 */
    FORBIDDEN(403, "无权限访问"),
    
    /** 资源不存在 */
    NOT_FOUND(404, "资源不存在"),
    
    /** 请求方法不支持 */
    METHOD_NOT_ALLOWED(405, "请求方法不支持"),
    
    /** 业务异常 */
    BUSINESS_ERROR(600, "业务异常"),
    
    /** 数据库异常 */
    DATABASE_ERROR(700, "数据库异常"),
    
    /** 系统异常 */
    SYSTEM_ERROR(800, "系统异常"),
    
    /** 工作流异常 */
    WORKFLOW_ERROR(900, "工作流异常");
    
    private final Integer code;
    private final String message;
    
    ResultCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}

