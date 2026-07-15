package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.entity.Subject;
import com.business.integration.mapper.SubjectMapper;
import com.business.integration.vo.SubjectVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 科目服务类
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Service
@Slf4j
public class SubjectService {

  @Autowired
  private SubjectMapper subjectMapper;

  /**
   * 获取所有科目列表
   */
  public List<SubjectVO> getAllSubjects() {
    LambdaQueryWrapper<Subject> wrapper = new LambdaQueryWrapper<>();
    wrapper.orderByAsc(Subject::getSortOrder);
    List<Subject> subjects = subjectMapper.selectList(wrapper);
    return subjects.stream().map(this::convertToVO).collect(Collectors.toList());
  }

  /**
   * 根据ID获取科目
   */
  public SubjectVO getSubjectById(String id) {
    Subject subject = subjectMapper.selectById(id);
    return subject != null ? convertToVO(subject) : null;
  }

  /**
   * 转换为VO
   */
  private SubjectVO convertToVO(Subject subject) {
    SubjectVO vo = new SubjectVO();
    BeanUtils.copyProperties(subject, vo);
    return vo;
  }
}
