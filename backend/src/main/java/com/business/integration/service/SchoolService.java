package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.entity.School;
import com.business.integration.mapper.SchoolMapper;
import com.business.integration.vo.SchoolVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 学校服务类
 *
 * @author 业务集成团队
 * @since 2025-01-20
 */
@Service
@Slf4j
public class SchoolService {

  @Autowired
  private SchoolMapper schoolMapper;

  /**
   * 获取所有学校列表
   */
  public List<SchoolVO> getAllSchools() {
    List<School> schools = schoolMapper.selectList(new LambdaQueryWrapper<>());
    return schools.stream().map(this::convertToVO).collect(Collectors.toList());
  }

  /**
   * 根据ID获取学校
   */
  public SchoolVO getSchoolById(String id) {
    School school = schoolMapper.selectById(id);
    return school != null ? convertToVO(school) : null;
  }

  /**
   * 转换为VO
   */
  private SchoolVO convertToVO(School school) {
    SchoolVO vo = new SchoolVO();
    BeanUtils.copyProperties(school, vo);
    return vo;
  }
}
