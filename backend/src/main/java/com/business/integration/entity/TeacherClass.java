package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 教师班级实体类
 *
 * @author 业务集成团队
 * @since 2025-11-17
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("teacher_class")
@Schema(description = "教师班级实体")
public class TeacherClass extends BaseEntity {

  /**
   * 主键（UUID）
   */
  @TableId(value = "id", type = IdType.ASSIGN_UUID)
  @Schema(description = "班级ID（UUID）")
  private String id;

  /**
   * 班级名称（自动拼接：X年级X班）
   */
  @Schema(description = "班级名称", required = true)
  private String className;

  /**
   * 年级（一年级~九年级）
   */
  @Schema(description = "年级", required = true)
  private String grade;

  /**
   * 班级编号（1班、2班等）
   */
  @Schema(description = "班级编号", required = true)
  private String classNumber;

  /**
   * 班主任姓名
   */
  @Schema(description = "班主任姓名")
  private String headTeacherName;

  /**
   * 学年（如：2024-2025）
   */
  @Schema(description = "学年")
  private String schoolYear;

  /**
   * 班级描述
   */
  @Schema(description = "班级描述")
  private String description;

  /**
   * 创建人ID（教师）
   */
  @Schema(description = "创建人ID", required = true)
  private String creatorId;

  /**
   * 学生人数
   */
  @Schema(description = "学生人数")
  private Integer studentCount;

  /**
   * 老师人数
   */
  @Schema(description = "老师人数")
  private Integer teacherCount;

  /**
   * 状态（ACTIVE-正常）
   */
  @Schema(description = "状态")
  private String status;

  /**
   * 逻辑删除标识（0-未删除，1-已删除）
   */
  @TableLogic
  @Schema(description = "逻辑删除")
  private Boolean deleted;
}
