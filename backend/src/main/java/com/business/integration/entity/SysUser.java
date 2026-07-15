package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户实体类
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
@Schema(description = "用户实体")
public class SysUser extends BaseEntity {

  private static final long serialVersionUID = 1L;

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "用户ID（UUID）")
  private String id;

  /**
   * 用户名（唯一）
   */
  @Schema(description = "用户名", required = true)
  private String username;

  /**
   * 密码（加密）
   */
  @Schema(description = "密码（加密）", required = true)
  private String password;

  /**
   * 用户类型（ADMIN-管理员/BUSINESS-业务用户/CONSUMER-个人用户/ENTERPRISE-企业用户）
   */
  @Schema(description = "用户类型（ADMIN/BUSINESS/CONSUMER/ENTERPRISE）", required = true)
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
   * 头像地址
   */
  @Schema(description = "头像地址")
  private String avatar;

  /**
   * 用户状态（ACTIVE-激活/INACTIVE-停用/LOCKED-锁定）
   */
  @Schema(description = "用户状态（ACTIVE/INACTIVE/LOCKED）")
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
   * 性别（MALE-男/FEMALE-女/UNKNOWN-未知）
   */
  @Schema(description = "性别（MALE/FEMALE/UNKNOWN）")
  private String gender;

  /**
   * 生日
   */
  @Schema(description = "生日")
  @JsonFormat(pattern = "yyyy-MM-dd")
  private LocalDate birthday;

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
   * 年级（学生专属）
   */
  @Schema(description = "年级（学生专属，如：三年级）")
  private String grade;

  /**
   * 教材版本（学生专属）
   */
  @Schema(description = "教材版本（人教版、苏教版、北师大版）")
  private String textbook;

  /**
   * 学期（学生专属）
   */
  @Schema(description = "学期（上册/下册）")
  private String semester;
}
