package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.common.util.SecurityUtils;
import com.business.integration.dto.AddTeacherToClassDTO;
import com.business.integration.entity.Class;
import com.business.integration.entity.Subject;
import com.business.integration.entity.SysUser;
import com.business.integration.entity.Teacher;
import com.business.integration.entity.TeacherClassRelation;
import com.business.integration.enums.ClassStatus;
import com.business.integration.mapper.ClassMapper;
import com.business.integration.mapper.SubjectMapper;
import com.business.integration.mapper.TeacherClassRelationMapper;
import com.business.integration.mapper.TeacherMapper;
import com.business.integration.mapper.UserMapper;
import com.business.integration.vo.ClassTeacherVO;
import com.business.integration.vo.ClassVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 班级服务类
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Service
@Slf4j
public class ClassService {

  @Autowired
  private ClassMapper classMapper;

  @Autowired
  private TeacherClassRelationMapper teacherClassRelationMapper;

  @Autowired
  private TeacherMapper teacherMapper;

  @Autowired
  private SubjectMapper subjectMapper;

  @Autowired
  private UserMapper userMapper;

  /**
   * 分页查询当前教师的班级列表
   */
  public IPage<ClassVO> getMyClassList(Page<Class> page, String keyword) {
    String currentUserId = SecurityUtils.getCurrentUserId();

    LambdaQueryWrapper<Class> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(Class::getCreatedBy, currentUserId)
        .and(keyword != null && !keyword.isEmpty(), w -> w
            .like(Class::getName, keyword)
            .or()
            .like(Class::getGrade, keyword)
        )
        .orderByDesc(Class::getCreatedTime);

    IPage<Class> classPage = classMapper.selectPage(page, wrapper);

    // 转换为VO并添加统计信息
    return classPage.convert(this::convertToVO);
  }

  /**
   * 获取班级详情
   */
  public ClassVO getClassById(String id) {
    Class clazz = classMapper.selectById(id);
    if (clazz == null) {
      throw new RuntimeException("班级不存在");
    }
    return convertToVO(clazz);
  }

  /**
   * 创建班级
   */
  @Transactional(rollbackFor = Exception.class)
  public Class createClass(Class clazz) {
    String currentUserId = SecurityUtils.getCurrentUserId();

    // 获取当前教师的学校ID
    LambdaQueryWrapper<Teacher> teacherWrapper = new LambdaQueryWrapper<>();
    teacherWrapper.eq(Teacher::getUserId, currentUserId);
    Teacher teacher = teacherMapper.selectOne(teacherWrapper);

    if (teacher == null) {
      throw new RuntimeException("未找到教师信息,无法创建班级");
    }

    // 自动设置学校ID为教师所属学校
    clazz.setSchoolId(teacher.getSchoolId());
    clazz.setId(null); // ID将由数据库生成
    clazz.setCreatedBy(currentUserId);
    clazz.setStatus("ACTIVE");

    // 使用自定义插入方法,不包含ID字段
    classMapper.insertWithoutId(clazz);

    // 查询刚插入的记录来获取数据库生成的ID
    LambdaQueryWrapper<Class> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(Class::getCreatedBy, currentUserId)
        .eq(Class::getName, clazz.getName())
        .orderByDesc(Class::getCreatedTime)
        .last("LIMIT 1");
    Class insertedClass = classMapper.selectOne(wrapper);

    log.info("教师 {} 在学校 {} 创建了班级: {}", currentUserId, teacher.getSchoolId(), insertedClass.getName());

    return insertedClass;
  }

  /**
   * 更新班级
   */
  @Transactional(rollbackFor = Exception.class)
  public Class updateClass(Class clazz) {
    if (clazz.getId() == null) {
      throw new RuntimeException("班级ID不能为空");
    }

    LambdaQueryWrapper<Class> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(Class::getId, clazz.getId());
    Class existingClass = classMapper.selectOne(wrapper);
    if (existingClass == null) {
      throw new RuntimeException("班级不存在");
    }

    // 验证权限:只能修改自己创建的班级
    String currentUserId = SecurityUtils.getCurrentUserId();
    if (!existingClass.getCreatedBy().equals(currentUserId)) {
      throw new RuntimeException("无权限修改此班级");
    }

    // 更新字段
    existingClass.setName(clazz.getName());
    existingClass.setGrade(clazz.getGrade());
    existingClass.setAcademicYear(clazz.getAcademicYear());
    existingClass.setUpdatedBy(currentUserId);

    classMapper.updateById(existingClass);

    log.info("教师 {} 更新了班级: {}", currentUserId, existingClass.getName());

    return existingClass;
  }

  /**
   * 删除班级
   */
  @Transactional(rollbackFor = Exception.class)
  public void deleteClass(String id) {
    Class existingClass = classMapper.selectById(id);
    if (existingClass == null) {
      throw new RuntimeException("班级不存在");
    }

    // 验证权限:只能删除自己创建的班级
    String currentUserId = SecurityUtils.getCurrentUserId();
    if (!existingClass.getCreatedBy().equals(currentUserId)) {
      throw new RuntimeException("无权限删除此班级");
    }

    // 删除班级
    classMapper.deleteById(id);

    log.info("教师 {} 删除了班级: {}", currentUserId, existingClass.getName());
  }

  /**
   * 添加教师到班级
   */
  @Transactional(rollbackFor = Exception.class)
  public void addTeachersToClass(AddTeacherToClassDTO dto) {
    String classId = dto.getClassId();

    // 验证班级是否存在
    Class clazz = classMapper.selectById(classId);
    if (clazz == null) {
      throw new RuntimeException("班级不存在");
    }

    // 添加教师到班级
    for (AddTeacherToClassDTO.TeacherClassInfo teacherInfo : dto.getTeachers()) {
      // 检查是否已存在
      LambdaQueryWrapper<TeacherClassRelation> wrapper = new LambdaQueryWrapper<>();
      wrapper.eq(TeacherClassRelation::getTeacherId, teacherInfo.getTeacherId())
          .eq(TeacherClassRelation::getClassId, classId)
          .eq(TeacherClassRelation::getSubjectId, teacherInfo.getSubjectId());

      TeacherClassRelation existing = teacherClassRelationMapper.selectOne(wrapper);
      if (existing != null) {
        log.warn("教师已经在该班级中，跳过：{}", teacherInfo.getTeacherId());
        continue;
      }

      // 创建新关联
      TeacherClassRelation relation = new TeacherClassRelation();
      relation.setTeacherId(teacherInfo.getTeacherId());
      relation.setClassId(classId);
      relation.setSubjectId(teacherInfo.getSubjectId());
      relation.setGrade(teacherInfo.getGrade());
      relation.setRole(teacherInfo.getRole());
      teacherClassRelationMapper.insert(relation);

      // 如果是班主任，更新班级的班主任字段
      if ("head_teacher".equals(teacherInfo.getRole())) {
        clazz.setHeadTeacherId(teacherInfo.getTeacherId());
        classMapper.updateById(clazz);
      }
    }
  }

  /**
   * 根据班级ID获取教师列表
   */
  public List<TeacherClassRelation> getTeachersByClassId(String classId) {
    LambdaQueryWrapper<TeacherClassRelation> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(TeacherClassRelation::getClassId, classId);
    return teacherClassRelationMapper.selectList(wrapper);
  }

  /**
   * 根据班级ID获取教师详细信息列表（包含教师和科目信息）
   */
  public List<ClassTeacherVO> getClassTeachersWithDetails(String classId) {
    // 查询班级教师关联
    LambdaQueryWrapper<TeacherClassRelation> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(TeacherClassRelation::getClassId, classId);
    List<TeacherClassRelation> relations = teacherClassRelationMapper.selectList(wrapper);

    List<ClassTeacherVO> result = new ArrayList<>();
    for (TeacherClassRelation relation : relations) {
      ClassTeacherVO vo = new ClassTeacherVO();
      vo.setRelationId(relation.getId());
      vo.setTeacherId(relation.getTeacherId());
      vo.setSubjectId(relation.getSubjectId());
      vo.setGrade(relation.getGrade());
      vo.setRole(relation.getRole());

      // 查询教师信息
      Teacher teacher = teacherMapper.selectById(relation.getTeacherId());

      if (teacher != null) {
        vo.setTeacherName(teacher.getName());
        vo.setPhone(teacher.getPhone());

        // 通过 userId 查询用户名
        if (teacher.getUserId() != null) {
          SysUser user = userMapper.selectById(teacher.getUserId());
          if (user != null) {
            vo.setUsername(user.getUsername());
          }
        }
      }

      // 查询科目信息
      Subject subject = subjectMapper.selectById(relation.getSubjectId());

      if (subject != null) {
        vo.setSubjectName(subject.getName());
      }

      result.add(vo);
    }
    return result;
  }

  /**
   * 转换为VO
   */
  private ClassVO convertToVO(Class clazz) {
    ClassVO vo = new ClassVO();
    BeanUtils.copyProperties(clazz, vo);

    // 设置前端需要的字段名
    vo.setClassName(clazz.getName());
    vo.setSchoolYear(clazz.getAcademicYear());
    vo.setDescription(clazz.getRemark());

    // 格式化创建日期为年月日格式
    if (clazz.getCreatedTime() != null) {
      vo.setCreatedDate(clazz.getCreatedTime().toLocalDate().toString());
    }

    // 设置状态描述
    if (clazz.getStatus() != null) {
      ClassStatus status = ClassStatus.fromCode(clazz.getStatus());
      vo.setStatusDesc(status.getDescription());
    }

    // 查询班主任姓名
    if (clazz.getHeadTeacherId() != null) {
      Teacher headTeacher = teacherMapper.selectById(clazz.getHeadTeacherId());
      if (headTeacher != null) {
        vo.setHeadTeacherName(headTeacher.getName());
      }
    }

    // 统计教师和学生人数
    LambdaQueryWrapper<TeacherClassRelation> teacherWrapper = new LambdaQueryWrapper<>();
    teacherWrapper.eq(TeacherClassRelation::getClassId, clazz.getId());
    Long teacherCount = teacherClassRelationMapper.selectCount(teacherWrapper);
    vo.setTeacherCount(teacherCount != null ? teacherCount.intValue() : 0);

    // TODO: 统计学生人数（目前设为0）
    vo.setStudentCount(0);

    return vo;
  }
}
