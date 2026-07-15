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
 * 学生绑定码实体
 *
 * <p>由学生端生成，家长端通过绑定码或二维码完成绑定。</p>
 */
@Data
@TableName("student_bind_code")
@Schema(description = "学生绑定码")
public class StudentBindCode implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_UUID)
    @Schema(description = "主键ID")
    private String id;

    @Schema(description = "学生用户ID（sys_user.id）", required = true)
    private String studentId;

    @Schema(description = "绑定码（6位数字或字母数字组合）", required = true)
    private String bindCode;

    @Schema(description = "二维码内容（JSON字符串，包含绑定码等信息）")
    private String qrCodeContent;

    @Schema(description = "过期时间")
    private LocalDateTime expireTime;

    @Schema(description = "是否已使用")
    private Boolean isUsed;

    @Schema(description = "使用时间")
    private LocalDateTime usedTime;

    @Schema(description = "创建时间")
    private LocalDateTime createdTime;
}


