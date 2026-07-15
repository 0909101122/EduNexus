package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.util.SecurityUtils;
import com.business.integration.dto.TeacherClassDTO;
import com.business.integration.entity.SysUser;
import com.business.integration.entity.TeacherClass;
import com.business.integration.mapper.TeacherClassMapper;
import com.business.integration.mapper.UserMapper;
import com.business.integration.vo.TeacherClassVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 教师班级Service
 *
 * @author 业务集成团队
 * @since 2025-11-17
 */
@Service
@Slf4j
public class TeacherClassService {

  @Autowired
  private TeacherClassMapper teacherClassMapper;

  @Autowired
  private UserMapper userMapper;

  /**
   * 分页查询当前教师的班级列表
   */
  public IPage<TeacherClassVO> getMyClassList(Page<TeacherClass> page, String keyword) {
    String currentUserId = SecurityUtils.getCurrentUserId();

    LambdaQueryWrapper<TeacherClass> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(TeacherClass::getCreatorId, currentUserId)
        .and(keyword != null && !keyword.isEmpty(), w -> w
            .like(TeacherClass::getClassName, keyword)
            .or()
            .like(TeacherClass::getHeadTeacherName, keyword)
        )
        .orderByDesc(TeacherClass::getCreatedTime);

    IPage<TeacherClass> resultPage = teacherClassMapper.selectPage(page, wrapper);

    return resultPage.convert(this::convertToVO);
  }

  /**
   * 获取班级详情
   */
  public TeacherClassVO getClassById(String id) {
    TeacherClass teacherClass = teacherClassMapper.selectById(id);
    if (teacherClass == null) {
      throw new RuntimeException("班级不存在");
    }
    return convertToVO(teacherClass);
  }

  /**
   * 创建班级
   */
  @Transactional(rollbackFor = Exception.class)
  public TeacherClassVO createClass(TeacherClassDTO dto) {
    String currentUserId = SecurityUtils.getCurrentUserId();

    TeacherClass teacherClass = new TeacherClass();
    BeanUtils.copyProperties(dto, teacherClass);

    // 自动拼接班级名称
    teacherClass.setClassName(dto.getGrade() + dto.getClassNumber());
    teacherClass.setCreatorId(currentUserId);
    teacherClass.setStudentCount(0);
    teacherClass.setTeacherCount(0);
    teacherClass.setStatus("ACTIVE");

    teacherClassMapper.insert(teacherClass);

    log.info("教师 {} 创建了班级: {}", currentUserId, teacherClass.getClassName());

    return convertToVO(teacherClass);
  }

  /**
   * 更新班级
   */
  @Transactional(rollbackFor = Exception.class)
  public TeacherClassVO updateClass(TeacherClassDTO dto) {
    if (dto.getId() == null) {
      throw new RuntimeException("班级ID不能为空");
    }

    TeacherClass existingClass = teacherClassMapper.selectById(dto.getId());
    if (existingClass == null) {
      throw new RuntimeException("班级不存在");
    }

    // 验证权限：只能修改自己创建的班级
    String currentUserId = SecurityUtils.getCurrentUserId();
    if (!existingClass.getCreatorId().equals(currentUserId)) {
      throw new RuntimeException("无权限修改此班级");
    }

    BeanUtils.copyProperties(dto, existingClass, "id", "creatorId", "studentCount", "teacherCount", "status");

    // 更新班级名称
    existingClass.setClassName(dto.getGrade() + dto.getClassNumber());

    teacherClassMapper.updateById(existingClass);

    log.info("教师 {} 更新了班级: {}", currentUserId, existingClass.getClassName());

    return convertToVO(existingClass);
  }

  /**
   * 删除班级
   */
  @Transactional(rollbackFor = Exception.class)
  public void deleteClass(String id) {
    TeacherClass existingClass = teacherClassMapper.selectById(id);
    if (existingClass == null) {
      throw new RuntimeException("班级不存在");
    }

    // 验证权限：只能删除自己创建的班级
    String currentUserId = SecurityUtils.getCurrentUserId();
    if (!existingClass.getCreatorId().equals(currentUserId)) {
      throw new RuntimeException("无权限删除此班级");
    }

    // 使用MyBatis-Plus的逻辑删除
    teacherClassMapper.deleteById(id);

    log.info("教师 {} 删除了班级: {}", currentUserId, existingClass.getClassName());
  }

  /**
   * 转换为VO
   */
  /**
   * 获取班级的教师列表
   */
  public List<String> getTeacherIdsByClassId(String classId) {
    // 这里返回空列表,因为teacher_class表目前没有存储教师关联
    // 如果需要添加教师关联功能,需要创建新的关联表
    return new java.util.ArrayList<>();
  }

  private TeacherClassVO convertToVO(TeacherClass teacherClass) {
    TeacherClassVO vo = new TeacherClassVO();
    BeanUtils.copyProperties(teacherClass, vo);

    // 获取创建人姓名
    if (teacherClass.getCreatorId() != null) {
      SysUser creator = userMapper.selectById(teacherClass.getCreatorId());
      if (creator != null) {
        vo.setCreatorName(creator.getRealName());
      }
    }

    return vo;
  }
}
