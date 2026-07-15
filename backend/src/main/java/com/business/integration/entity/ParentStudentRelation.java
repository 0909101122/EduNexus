package com.business.integration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 家长-学生关联关系实体
 *
 * <p>一个学生最多绑定两个家长（父亲+母亲），一个家长最多绑定四个学生。</p>
 */
@Data
@TableName("parent_student_relation")
@Schema(description = "家长-学生关联关系")
public class ParentStudentRelation implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    @Schema(description = "主键ID")
    private String id;

    @Schema(description = "家长用户ID（sys_user.id）", required = true)
    private String parentId;

    @Schema(description = "学生用户ID（sys_user.id）", required = true)
    private String studentId;

    @Schema(description = "关系类型：FATHER-父亲，MOTHER-母亲", required = true)
    private String relationType;

    @Schema(description = "绑定时间")
    private LocalDateTime bindTime;

    @Schema(description = "创建时间")
    private LocalDateTime createdTime;

    @Schema(description = "更新时间")
    private LocalDateTime updatedTime;

    @Schema(description = "逻辑删除标记")
    private Boolean deleted;
}


