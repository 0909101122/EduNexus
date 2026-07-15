package com.business.integration.enums;

/**
 * 班级状态枚举
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
public enum ClassStatus {

  /**
   * 正常（活跃）- 班级正在使用中
   */
  ACTIVE("ACTIVE", "正常"),

  /**
   * 已归档 - 学期结束或班级不再使用
   */
  ARCHIVED("ARCHIVED", "已归档"),

  /**
   * 已停用 - 临时停用，可能会恢复
   */
  INACTIVE("INACTIVE", "已停用");

  private final String code;
  private final String description;

  ClassStatus(String code, String description) {
    this.code = code;
    this.description = description;
  }

  public String getCode() {
    return code;
  }

  public String getDescription() {
    return description;
  }

  /**
   * 根据代码获取枚举
   */
  public static ClassStatus fromCode(String code) {
    for (ClassStatus status : values()) {
      if (status.code.equals(code)) {
        return status;
      }
    }
    return ACTIVE; // 默认返回正常状态
  }
}
