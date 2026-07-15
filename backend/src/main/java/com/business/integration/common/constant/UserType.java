package com.business.integration.common.constant;

/**
 * 用户类型常量
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
public class UserType {

  /**
   * 管理员用户
   */
  public static final String ADMIN = "ADMIN";

  /**
   * 业务用户（业务人员使用 business-mobile）
   */
  public static final String BUSINESS = "BUSINESS";

  /**
   * 个人用户（终端用户使用 consumer-mobile）
   */
  public static final String CONSUMER = "CONSUMER";

  /**
   * 企业用户（企业客户使用 enterprise-web/mobile）
   */
  public static final String ENTERPRISE = "ENTERPRISE";

  /**
   * 学生用户（学生端平板/移动端）
   */
  public static final String STUDENT = "STUDENT";

  /**
   * 家长用户（家长端移动端）
   */
  public static final String PARENT = "PARENT";

  private UserType() {
    // 工具类，禁止实例化
  }
}
