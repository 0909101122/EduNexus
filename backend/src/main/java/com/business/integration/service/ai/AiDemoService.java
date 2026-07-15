package com.business.integration.service.ai;

import cn.hutool.core.util.StrUtil;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.ai.AiDemoRequestDTO;
import com.business.integration.vo.ai.AiDemoVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Java 业务系统中的 AI Demo 编排服务。
 */
@Service
@RequiredArgsConstructor
public class AiDemoService {

    private final AiServiceClient aiServiceClient;

    public AiDemoVO run(AiDemoRequestDTO request) {
        if (!aiServiceClient.isEnabled()) {
            throw new BusinessException(503, "Python AI Service 未启用，请配置 AI_SERVICE_ENABLED=true");
        }
        if (StrUtil.isBlank(request.getMarkdown()) && (request.getMineruJson() == null || request.getMineruJson().isEmpty())) {
            throw new BusinessException(400, "题目 Markdown 和 MinerU JSON 不能同时为空");
        }

        AiServiceClient.AiDemoRequest aiRequest = new AiServiceClient.AiDemoRequest();
        aiRequest.setTenant_id(request.getTenantId());
        aiRequest.setStudent_id(request.getStudentId());
        aiRequest.setSubject(request.getSubject());
        aiRequest.setGrade(request.getGrade());
        aiRequest.setExam_type(request.getExamType());
        aiRequest.setMarkdown(request.getMarkdown());
        aiRequest.setMineru_json(request.getMineruJson());
        aiRequest.setKnowledge_candidates(request.getKnowledgeCandidates());
        aiRequest.setRecommendation_candidates(request.getRecommendationCandidates());
        aiRequest.setStudent_profile(request.getStudentProfile());

        try {
            return convertToVO(aiServiceClient.runDemo(aiRequest));
        } catch (AiServiceUnavailableException e) {
            throw new BusinessException(503, e.getMessage());
        }
    }

    public boolean isHealthy() {
        return aiServiceClient.healthCheck();
    }

    public boolean isEnabled() {
        return aiServiceClient.isEnabled();
    }

    private AiDemoVO convertToVO(AiServiceClient.AiDemoResponse response) {
        AiDemoVO vo = new AiDemoVO();
        vo.setSuccess(response.isSuccess());
        vo.setMessage(response.getMessage());
        vo.setProcessingMode(response.getProcessing_mode());
        vo.setQuestionStructure(response.getQuestion_structure());
        vo.setKnowledgeLinks(response.getKnowledge_links());
        vo.setRecommendation(response.getRecommendation());
        vo.setTeacherReport(response.getTeacher_report());
        vo.setParentReport(response.getParent_report());
        vo.setPersistencePayload(response.getPersistence_payload());
        vo.setManualReviewRequired(response.getManual_review_required());
        return vo;
    }
}
