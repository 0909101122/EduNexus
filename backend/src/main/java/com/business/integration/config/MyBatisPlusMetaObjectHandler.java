package com.business.integration.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.business.integration.common.util.SecurityUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 字段自动填充处理器
 *
 * @author 业务集成团队
 * @since 2025-10-15
 */
@Component
@Slf4j
public class MyBatisPlusMetaObjectHandler implements MetaObjectHandler {

  /**
   * 插入时自动填充
   */
  @Override
  public void insertFill(MetaObject metaObject) {
    log.debug("插入时自动填充字段");

    // 填充创建时间
    this.strictInsertFill(metaObject, "createdTime", LocalDateTime.class, LocalDateTime.now());

    // 填充更新时间
    this.strictInsertFill(metaObject, "updatedTime", LocalDateTime.class, LocalDateTime.now());

    // 填充创建人
    String userId = SecurityUtils.getCurrentUserId();
    if (userId != null) {
      this.strictInsertFill(metaObject, "createdBy", String.class, userId);
      this.strictInsertFill(metaObject, "updatedBy", String.class, userId);
    }
  }

  /**
   * 更新时自动填充
   */
  @Override
  public void updateFill(MetaObject metaObject) {
    log.debug("更新时自动填充字段");

    // 填充更新时间
    this.strictUpdateFill(metaObject, "updatedTime", LocalDateTime.class, LocalDateTime.now());

    // 填充更新人
    String userId = SecurityUtils.getCurrentUserId();
    if (userId != null) {
      this.strictUpdateFill(metaObject, "updatedBy", String.class, userId);
    }
  }
}
