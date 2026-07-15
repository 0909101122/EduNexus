package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.entity.Subject;
import com.business.integration.entity.Teacher;
import com.business.integration.entity.TeacherSubject;
import com.business.integration.mapper.SubjectMapper;
import com.business.integration.mapper.TeacherMapper;
import com.business.integration.mapper.TeacherSubjectMapper;
import com.business.integration.vo.SubjectVO;
import com.business.integration.vo.TeacherVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 教师服务类
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Service
@Slf4j
public class TeacherService {

  @Autowired
  private TeacherMapper teacherMapper;

  @Autowired
  private TeacherSubjectMapper teacherSubjectMapper;

  @Autowired
  private SubjectMapper subjectMapper;

  /**
   * 根据学校ID获取教师列表（包含科目信息）
   */
  public List<TeacherVO> getTeachersBySchoolId(String schoolId) {
    LambdaQueryWrapper<Teacher> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(Teacher::getSchoolId, schoolId)
        .eq(Teacher::getStatus, "active");
    List<Teacher> teachers = teacherMapper.selectList(wrapper);

    return teachers.stream().map(teacher -> {
      TeacherVO vo = convertToVO(teacher);
      // 查询教师的科目信息
      List<SubjectVO> subjects = getTeacherSubjects(teacher.getId());
      vo.setSubjects(subjects);
      vo.setSubjectIds(subjects.stream().map(SubjectVO::getId).collect(Collectors.toList()));
      vo.setSubjectNames(subjects.stream().map(SubjectVO::getName).collect(Collectors.toList()));
      return vo;
    }).collect(Collectors.toList());
  }

  /**
   * 获取教师的科目列表
   */
  private List<SubjectVO> getTeacherSubjects(String teacherId) {
    LambdaQueryWrapper<TeacherSubject> wrapper = new LambdaQueryWrapper<>();
    wrapper.eq(TeacherSubject::getTeacherId, teacherId);
    List<TeacherSubject> teacherSubjects = teacherSubjectMapper.selectList(wrapper);

    List<SubjectVO> subjectVOs = new ArrayList<>();
    for (TeacherSubject ts : teacherSubjects) {
      Subject subject = subjectMapper.selectById(ts.getSubjectId());

      if (subject != null) {
        SubjectVO vo = new SubjectVO();
        BeanUtils.copyProperties(subject, vo);
        subjectVOs.add(vo);
      }
    }
    return subjectVOs;
  }

  /**
   * 根据ID获取教师
   */
  public TeacherVO getTeacherById(String id) {
    Teacher teacher = teacherMapper.selectById(id);
    if (teacher == null) {
      return null;
    }
    TeacherVO vo = convertToVO(teacher);
    List<SubjectVO> subjects = getTeacherSubjects(id);
    vo.setSubjects(subjects);
    return vo;
  }

  /**
   * 转换为VO
   */
  private TeacherVO convertToVO(Teacher teacher) {
    TeacherVO vo = new TeacherVO();
    BeanUtils.copyProperties(teacher, vo);
    return vo;
  }
}
