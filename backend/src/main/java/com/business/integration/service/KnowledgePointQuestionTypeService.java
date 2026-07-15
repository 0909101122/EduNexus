package com.business.integration.service;

import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.KnowledgePointQuestionTypeDTO;
import com.business.integration.mapper.QuestionKnowledgePointTypeMapper;
import com.business.integration.neo4j.entity.KnowledgePointQuestionType;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.repository.KnowledgePointQuestionTypeRepository;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.neo4j.repository.Neo4jQuestionRepository;
import com.business.integration.vo.KnowledgePointQuestionTypeVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 知识点题型服务
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class KnowledgePointQuestionTypeService {

    private final KnowledgePointQuestionTypeRepository questionTypeRepository;
    private final Neo4jKnowledgePointRepository knowledgePointRepository;
    private final Neo4jQuestionRepository neo4jQuestionRepository;
    private final QuestionKnowledgePointTypeMapper questionKnowledgePointTypeMapper;

    public List<KnowledgePointQuestionTypeVO> listByKnowledgePoint(String knowledgePointId) {
        return questionTypeRepository.findByKnowledgePoint(knowledgePointId).stream()
            .map(entity -> {
                KnowledgePointQuestionTypeVO vo = convertToVO(entity);
                // ⭐ 2.1.7 修正：题目数统计改为基于 PostgreSQL（question_knowledge_point_type + question）
                // 这样导入确认入库的题目能立即体现在题目数上，不依赖 Neo4j 同步
                try {
                    int count = questionKnowledgePointTypeMapper.countByQuestionTypeId(entity.getId());
                    vo.setQuestionCount(count);
                } catch (Exception e) {
                    log.warn("统计题型题目数量失败(PostgreSQL): questionTypeId={}, error={}", entity.getId(), e.getMessage());
                    vo.setQuestionCount(0);
                }
                return vo;
            })
            .collect(Collectors.toList());
    }

    public String create(KnowledgePointQuestionTypeDTO dto) {
        Neo4jKnowledgePoint knowledgePoint = knowledgePointRepository.findById(dto.getKnowledgePointId())
            .orElseThrow(() -> new BusinessException("知识点不存在"));

        KnowledgePointQuestionType questionType = new KnowledgePointQuestionType();
        questionType.setId(UUID.randomUUID().toString());
        applyDto(dto, questionType);
        questionType.setKnowledgePoint(knowledgePoint);
        questionType.setTypeCode(generateTypeCode(dto.getKnowledgePointId()));

        questionTypeRepository.save(questionType);
        log.info("创建知识点题型成功: kpId={}, qtId={}", dto.getKnowledgePointId(), questionType.getId());
        return questionType.getId();
    }

    public void update(String id, KnowledgePointQuestionTypeDTO dto) {
        KnowledgePointQuestionType existing = questionTypeRepository.findById(id)
            .orElseThrow(() -> new BusinessException("题型不存在"));

        Neo4jKnowledgePoint knowledgePoint = knowledgePointRepository.findById(dto.getKnowledgePointId())
            .orElseThrow(() -> new BusinessException("知识点不存在"));

        applyDto(dto, existing);
        existing.setKnowledgePoint(knowledgePoint);

        questionTypeRepository.save(existing);
        log.info("更新知识点题型成功: qtId={}", id);
    }

    public void delete(String id) {
        if (!questionTypeRepository.existsById(id)) {
            throw new BusinessException("题型不存在");
        }
        questionTypeRepository.deleteById(id);
        log.info("删除知识点题型: {}", id);
    }

    private void applyDto(KnowledgePointQuestionTypeDTO dto, KnowledgePointQuestionType entity) {
        entity.setDisplayName(dto.getDisplayName());
        entity.setDescription(dto.getDescription());
        entity.setEvaluationStars(dto.getEvaluationStars());
        entity.setSortOrder(dto.getSortOrder());
        entity.setEnabled(dto.getEnabled());
    }

    private KnowledgePointQuestionTypeVO convertToVO(KnowledgePointQuestionType entity) {
        KnowledgePointQuestionTypeVO vo = new KnowledgePointQuestionTypeVO();
        vo.setId(entity.getId());
        vo.setTypeCode(entity.getTypeCode());
        vo.setDisplayName(entity.getDisplayName());
        vo.setDescription(entity.getDescription());
        vo.setEvaluationStars(entity.getEvaluationStars());
        vo.setQuestionCount(entity.getQuestionCount());
        vo.setSortOrder(entity.getSortOrder());
        vo.setEnabled(entity.getEnabled());
        if (entity.getKnowledgePoint() != null) {
            vo.setKnowledgePointId(entity.getKnowledgePoint().getId());
            vo.setKnowledgePointName(entity.getKnowledgePoint().getName());
        }
        return vo;
    }

    private String generateTypeCode(String knowledgePointId) {
        List<KnowledgePointQuestionType> existing = questionTypeRepository.findByKnowledgePoint(knowledgePointId);
        int nextIndex = existing != null ? existing.size() + 1 : 1;
        return String.format("%02d", nextIndex);
    }
}


