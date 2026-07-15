package com.business.integration.vo;

import lombok.Data;

/**
 * 教师账号统计信息VO
 */
@Data
public class TeacherAccountStatsVO {
  private String id;
  private String username;
  private String displayName;
  private String userType;
  private Long importTaskCount;
  private Long importedQuestionCount;
}
