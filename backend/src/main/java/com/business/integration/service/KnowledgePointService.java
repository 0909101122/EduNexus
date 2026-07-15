package com.business.integration.service;

import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.KnowledgePointDTO;
import com.business.integration.entity.KnowledgePoint;
import com.business.integration.mapper.KnowledgePointMapper;
import com.business.integration.mapper.QuestionKnowledgePointTypeMapper;
import com.business.integration.vo.KnowledgePointVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 知识点服务
 *
 * @author AI
 * @since 2025-10-20
 */
@Service
@Slf4j
public class KnowledgePointService {

    @Autowired
    private KnowledgePointMapper knowledgePointMapper;

    @Autowired
    private QuestionKnowledgePointTypeMapper questionKnowledgePointTypeMapper;

    /**
     * 查询知识点列表
     */
    public List<KnowledgePointVO> getList(String grade, String subjectType, String keyword) {
        Map<String, Object> params = new HashMap<>();
        params.put("grade", grade);
        params.put("subjectType", subjectType);
        params.put("keyword", keyword);

        List<KnowledgePoint> list = knowledgePointMapper.selectByParams(params);
        return list.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    /**
     * 获取知识点详情
     */
    public KnowledgePointVO getById(String id) {
        KnowledgePoint entity = knowledgePointMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException("知识点不存在");
        }
        return convertToVO(entity);
    }

    /**
     * 新增知识点
     */
    @Transactional(rollbackFor = Exception.class)
    public String add(KnowledgePointDTO dto) {
        KnowledgePoint entity = new KnowledgePoint();
        BeanUtils.copyProperties(dto, entity);
        entity.setIsEnabled(true);

        knowledgePointMapper.insert(entity);
        log.info("新增知识点成功: id={}", entity.getId());
        return entity.getId();
    }

    /**
     * 更新知识点
     */
    @Transactional(rollbackFor = Exception.class)
    public void update(String id, KnowledgePointDTO dto) {
        KnowledgePoint existing = knowledgePointMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("知识点不存在");
        }

        KnowledgePoint entity = new KnowledgePoint();
        BeanUtils.copyProperties(dto, entity);
        entity.setId(id);

        knowledgePointMapper.updateById(entity);
        log.info("更新知识点成功: id={}", id);
    }

    /**
     * 删除知识点
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(String id) {
        KnowledgePoint existing = knowledgePointMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("知识点不存在");
        }

        knowledgePointMapper.deleteById(id);
        log.info("删除知识点成功: id={}", id);
    }

    /**
     * 批量删除
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchDelete(List<String> ids) {
        for (String id : ids) {
            knowledgePointMapper.deleteById(id);
        }
        log.info("批量删除知识点成功: count={}", ids.size());
    }

    /**
     * 获取所有年级
     */
    public List<String> getGrades() {
        return knowledgePointMapper.selectDistinctGrades();
    }

    /**
     * 按年级和学科统计
     */
    public List<Map<String, Object>> countByGradeAndSubject(String grade, String subjectType) {
        return knowledgePointMapper.countByGradeAndSubject(grade, subjectType);
    }

    /**
     * 统计所有关联题目的总数（基于 PostgreSQL，排除未启用的题目）
     * 
     * @return 题目总数（去重）
     */
    public int countTotalQuestions() {
        try {
            return questionKnowledgePointTypeMapper.countTotalQuestions();
        } catch (Exception e) {
            log.warn("统计关联题目总数失败: {}", e.getMessage());
            return 0;
        }
    }

    /**
     * 转换为 VO
     */
    private KnowledgePointVO convertToVO(KnowledgePoint entity) {
        KnowledgePointVO vo = new KnowledgePointVO();
        BeanUtils.copyProperties(entity, vo);

        // 注意：已删除层级概念（parentId），现在使用纯依赖关系设计
        // 如需查询依赖关系  ，请使用 Neo4j 知识图谱服务

        return vo;
    }
}

