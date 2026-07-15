package com.business.integration.common.annotation;

import java.lang.annotation.*;

/**
 * 操作日志注解
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperLog {

  /**
   * 操作模块
   */
  String module() default "";

  /**
   * 操作类型
   */
  OperType type() default OperType.OTHER;

  /**
   * 操作描述
   */
  String desc() default "";

  /**
   * 是否保存请求参数
   */
  boolean saveRequestParam() default true;

  /**
   * 是否保存响应结果
   */
  boolean saveResponseResult() default false;

  /**
   * 操作类型枚举
   */
  enum OperType {
    /**
     * 新增
     */
    CREATE,

    /**
     * 修改
     */
    UPDATE,

    /**
     * 删除
     */
    DELETE,

    /**
     * 查询
     */
    QUERY,

    /**
     * 导出
     */
    EXPORT,

    /**
     * 导入
     */
    IMPORT,

    /**
     * 授权
     */
    GRANT,

    /**
     * 其他
     */
    OTHER
  }
}
