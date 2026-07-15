package com.business.integration.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户视图对象
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@Schema(description = "用户视图对象")
public class UserVO {

  /**
   * 用户ID
   */
  @Schema(description = "用户ID")
  private String id;

  /**
   * 用户名
   */
  @Schema(description = "用户名")
  private String username;

  /**
   * 用户类型
   */
  @Schema(description = "用户类型")
  private String userType;

  /**
   * 真实姓名
   */
  @Schema(description = "真实姓名")
  private String realName;

  /**
   * 邮箱
   */
  @Schema(description = "邮箱")
  private String email;

  /**
   * 手机号
   */
  @Schema(description = "手机号")
  private String phone;

  /**
   * 头像
   */
  @Schema(description = "头像")
  private String avatar;

  /**
   * 状态
   */
  @Schema(description = "状态")
  private String status;

  /**
   * 部门ID
   */
  @Schema(description = "部门ID")
  private String deptId;

  /**
   * 职位
   */
  @Schema(description = "职位")
  private String position;

  /**
   * 工号
   */
  @Schema(description = "工号")
  private String employeeNo;

  /**
   * 性别
   */
  @Schema(description = "性别")
  private String gender;

  /**
   * 生日
   */
  @Schema(description = "生日")
  @JsonFormat(pattern = "yyyy-MM-dd")
  private LocalDate birthday;

  /**
   * 年级（学生专属）
   */
  @Schema(description = "年级")
  private String grade;

  /**
   * 教材版本（学生专属）
   */
  @Schema(description = "教材版本")
  private String textbook;

  /**
   * 学期（学生专属，如：上册、下册）
   */
  @Schema(description = "学期（上册/下册）")
  private String semester;

  /**
   * 最后登录时间
   */
  @Schema(description = "最后登录时间")
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime lastLoginTime;

  /**
   * 最后登录IP
   */
  @Schema(description = "最后登录IP")
  private String lastLoginIp;

  /**
   * 登录次数
   */
  @Schema(description = "登录次数")
  private Integer loginCount;

  /**
   * 角色ID列表
   */
  @Schema(description = "角色ID列表")
  private java.util.List<String> roleIds;

  /**
   * 角色标识列表（前端使用）
   */
  @Schema(description = "角色标识列表")
  private java.util.List<String> roles;

  /**
   * 备注
   */
  @Schema(description = "备注")
  private String remark;

  /**
   * 创建时间
   */
  @Schema(description = "创建时间")
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime createdTime;

  /**
   * 更新时间
   */
  @Schema(description = "更新时间")
  @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
  private LocalDateTime updatedTime;
}
