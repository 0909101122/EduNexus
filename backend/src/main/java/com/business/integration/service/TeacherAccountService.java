package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.entity.Question;
import com.business.integration.entity.QuestionImportRecord;
import com.business.integration.entity.SysUser;
import com.business.integration.entity.TeacherAccount;
import com.business.integration.mapper.QuestionImportMapper;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.UserMapper;
import com.business.integration.mapper.TeacherAccountMapper;
import com.business.integration.vo.TeacherAccountStatsVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Teacher account service
 */
@Service
@Slf4j
public class TeacherAccountService {

  @Autowired
  private TeacherAccountMapper teacherAccountMapper;

  @Autowired
  private QuestionImportMapper questionImportMapper;

  @Autowired
  private QuestionMapper questionMapper;

  @Autowired
  private UserMapper userMapper;

  public Page<TeacherAccount> page(int current, int size, String username) {
    Page<TeacherAccount> page = new Page<>(current, size);
    LambdaQueryWrapper<TeacherAccount> wrapper = new LambdaQueryWrapper<>();
    if (username != null && !username.isEmpty()) {
      wrapper.like(TeacherAccount::getUsername, username);
    }
    wrapper.orderByDesc(TeacherAccount::getCreatedTime);
    return teacherAccountMapper.selectPage(page, wrapper);
  }

  public TeacherAccount create(TeacherAccount account) {
    if (account.getEnabled() == null) {
      account.setEnabled(1);
    }
    if (account.getUserType() == null || account.getUserType().trim().isEmpty()) {
      account.setUserType("USER");
    }
    account.setCreatedTime(LocalDateTime.now());
    teacherAccountMapper.insert(account);
    return account;
  }

  public TeacherAccount update(String id, TeacherAccount dto) {
    TeacherAccount exist = teacherAccountMapper.selectById(id);
    if (exist == null) {
      return null;
    }
    exist.setDisplayName(dto.getDisplayName());
    exist.setEnabled(dto.getEnabled());
    // 支持更新用户类型
    if (dto.getUserType() != null) {
      exist.setUserType(dto.getUserType());
    }
    exist.setUpdatedTime(LocalDateTime.now());
    teacherAccountMapper.updateById(exist);
    return exist;
  }

  public boolean delete(String id) {
    int rows = teacherAccountMapper.deleteById(id);
    return rows > 0;
  }

  public TeacherAccount getById(String id) {
    return teacherAccountMapper.selectById(id);
  }

  public boolean resetPassword(String id, String newPassword) {
    TeacherAccount exist = teacherAccountMapper.selectById(id);
    if (exist == null) return false;
    exist.setPassword(newPassword);
    exist.setUpdatedTime(LocalDateTime.now());
    teacherAccountMapper.updateById(exist);
    return true;
  }

  public boolean toggleEnabled(String id, int enabled) {
    TeacherAccount exist = teacherAccountMapper.selectById(id);
    if (exist == null) return false;
    exist.setEnabled(enabled);
    exist.setUpdatedTime(LocalDateTime.now());
    teacherAccountMapper.updateById(exist);
    return true;
  }

  /**
   * 获取教师账号统计信息
   * @return 统计列表
   */
  public List<TeacherAccountStatsVO> getStats() {
    // 获取所有教师账号
    List<TeacherAccount> accounts = teacherAccountMapper.selectList(null);

    return accounts.stream().map(account -> {
      TeacherAccountStatsVO stats = new TeacherAccountStatsVO();
      stats.setId(account.getId());
      stats.setUsername(account.getUsername());
      stats.setDisplayName(account.getDisplayName());
      stats.setUserType(account.getUserType());

      // 通过用户名找到对应的用户ID（在sys_user表中）
      // 注意：teacher_account.username 对应 sys_user.username
      SysUser sysUser = userMapper.selectOne(
        new LambdaQueryWrapper<SysUser>()
          .eq(SysUser::getUsername, account.getUsername())
      );

      if (sysUser != null) {
        String userId = sysUser.getId();

        // 统计导入任务数（通过用户ID查询）
        Long importTaskCount = questionImportMapper.selectCount(
          new LambdaQueryWrapper<QuestionImportRecord>()
            .eq(QuestionImportRecord::getCreatedBy, userId)
        );
        stats.setImportTaskCount(importTaskCount);

        // 统计入库题目数（通过用户ID查询）
        Long importedQuestionCount = questionMapper.selectCount(
          new LambdaQueryWrapper<Question>()
            .eq(Question::getCreatedBy, userId)
        );
        stats.setImportedQuestionCount(importedQuestionCount);
      } else {
        // 如果找不到对应的sys_user记录，统计数设为0
        stats.setImportTaskCount(0L);
        stats.setImportedQuestionCount(0L);
      }

      return stats;
    }).collect(Collectors.toList());
  }
}


