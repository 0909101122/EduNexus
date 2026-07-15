package com.business.integration.service.ai;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import com.business.integration.config.AiServiceProperties;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Java 主系统访问 Python AI Service 的统一客户端。
 *
 * 设计原则：
 * 1. Java 保留业务事务和权限边界。
 * 2. Python AI Service 承接 OCR 后结构化、知识点链接、推荐重排、Agent 编排等能力。
 * 3. 当前阶段允许失败后回退，便于从旧 Java AI 逻辑平滑迁移。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiServiceClient {

    private final AiServiceProperties properties;

    public boolean isEnabled() {
        return properties.isEnabled() && StrUtil.isNotBlank(properties.getBaseUrl());
    }

    public boolean isFallbackToJava() {
        return properties.isFallbackToJava();
    }

    public boolean healthCheck() {
        if (!isEnabled()) {
            return false;
        }

        try {
            HttpRequest request = HttpRequest.get(buildUrl("/api/v1/health"))
                    .timeout(getTimeoutMs());
            applyCommonHeaders(request);
            HttpResponse response = request.execute();
            return response.isOk()
                    && StrUtil.equals("ok", JSONUtil.parseObj(response.body()).getStr("status"));
        } catch (Exception e) {
            log.warn("Python AI Service 健康检查失败: {}", e.getMessage());
            return false;
        }
    }

    public QuestionStructureResponse structureQuestions(QuestionStructureRequest request) {
        return post("/api/v1/questions/structure", request, QuestionStructureResponse.class);
    }

    public KnowledgeLinkResponse linkKnowledge(KnowledgeLinkRequest request) {
        return post("/api/v1/knowledge/link", request, KnowledgeLinkResponse.class);
    }

    public RecommendationRankResponse rankRecommendations(RecommendationRankRequest request) {
        return post("/api/v1/recommendations/rank", request, RecommendationRankResponse.class);
    }

    public AiDemoResponse runDemo(AiDemoRequest request) {
        return post("/api/v1/demo/run", request, AiDemoResponse.class);
    }

    public FeedbackCollectResponse collectQuestionStructureFeedback(QuestionStructureFeedbackRequest request) {
        return post("/api/v1/questions/structure/feedback", request, FeedbackCollectResponse.class);
    }

    public FeedbackCollectResponse collectKnowledgeLinkFeedback(KnowledgeLinkFeedbackRequest request) {
        return post("/api/v1/knowledge/link/feedback", request, FeedbackCollectResponse.class);
    }

    public FeedbackCollectResponse collectRecommendationFeedback(RecommendationFeedbackRequest request) {
        return post("/api/v1/recommendations/feedback", request, FeedbackCollectResponse.class);
    }

    private <T> T post(String path, Object payload, Class<T> responseType) {
        if (!isEnabled()) {
            throw new AiServiceUnavailableException("Python AI Service 未启用");
        }

        String url = buildUrl(path);
        try {
            HttpRequest request = HttpRequest.post(url)
                    .header("Content-Type", "application/json")
                    .body(JSONUtil.toJsonStr(payload))
                    .timeout(getTimeoutMs());
            applyCommonHeaders(request);
            HttpResponse response = request.execute();

            String body = response.body();
            if (!response.isOk()) {
                throw new AiServiceUnavailableException(
                        "Python AI Service 调用失败，HTTP " + response.getStatus() + ": " + abbreviate(body));
            }
            if (StrUtil.isBlank(body)) {
                throw new AiServiceUnavailableException("Python AI Service 返回空响应");
            }

            return JSONUtil.toBean(body, responseType);
        } catch (AiServiceUnavailableException e) {
            throw e;
        } catch (Exception e) {
            throw new AiServiceUnavailableException("Python AI Service 调用异常: " + e.getMessage(), e);
        }
    }

    private String buildUrl(String path) {
        String baseUrl = StrUtil.removeSuffix(properties.getBaseUrl(), "/");
        return baseUrl + path;
    }

    private int getTimeoutMs() {
        return Math.max(properties.getConnectTimeoutMs(), properties.getReadTimeoutMs());
    }

    private void applyCommonHeaders(HttpRequest request) {
        request.header("X-Request-ID", UUID.randomUUID().toString());
        if (StrUtil.isNotBlank(properties.getServiceToken())) {
            request.header("X-Service-Token", properties.getServiceToken());
        }
    }

    private String abbreviate(String value) {
        if (value == null) {
            return "";
        }
        return value.length() <= 500 ? value : value.substring(0, 500) + "...";
    }

    @Data
    public static class BaseResponse {
        private boolean success;
        private String message;
    }

    @Data
    public static class QuestionStructureRequest {
        private String tenant_id;
        private String grade;
        private String subject;
        private String exam_type;
        private String edition;
        private String semester;
        private String markdown;
        private Map<String, Object> mineru_json;
        private List<String> image_urls = new ArrayList<>();
        private List<Map<String, Object>> knowledge_candidates = new ArrayList<>();
    }

    @Data
    public static class StructuredQuestion {
        private Integer source_index;
        private String question_content;
        private String question_type;
        private List<String> options = new ArrayList<>();
        private Object correct_answer;
        private String answer_analysis;
        private List<Map<String, Object>> knowledge_points = new ArrayList<>();
        private Integer difficulty_level;
        private Integer estimated_duration_seconds;
        private Double confidence;
        private Boolean needs_review;
        private Map<String, Object> raw;
    }

    @Data
    public static class QuestionStructureResponse extends BaseResponse {
        private List<StructuredQuestion> questions = new ArrayList<>();
        private String processing_mode;
        private Boolean fallback_required;
        private List<String> warnings = new ArrayList<>();
    }

    @Data
    public static class KnowledgeLinkRequest {
        private String tenant_id;
        private String question_id;
        private String question_content;
        private String subject;
        private String grade;
        private String exam_type;
        private Integer candidate_limit = 10;
        private List<Map<String, Object>> knowledge_candidates = new ArrayList<>();
    }

    @Data
    public static class KnowledgeCandidate {
        private String knowledge_point_id;
        private String name;
        private Double score;
        private Boolean is_primary;
        private String reason;
    }

    @Data
    public static class KnowledgeLinkResponse extends BaseResponse {
        private List<KnowledgeCandidate> candidates = new ArrayList<>();
        private String processing_mode;
        private Boolean requires_manual_review;
    }

    @Data
    public static class RecommendationRankRequest {
        private String tenant_id;
        private String student_id;
        private String subject;
        private String grade;
        private List<String> candidate_question_ids = new ArrayList<>();
        private Map<String, Object> candidate_features = new HashMap<>();
        private Map<String, Object> context = new HashMap<>();
        private Integer timeout_ms = 300;
    }

    @Data
    public static class RecommendationRankResponse extends BaseResponse {
        private List<String> ranked_question_ids = new ArrayList<>();
        private Map<String, Double> scores = new HashMap<>();
        private Map<String, Map<String, Double>> score_details = new HashMap<>();
        private String processing_mode;
        private Boolean fallback_required;
    }

    @Data
    public static class AiDemoRequest {
        private String tenant_id;
        private String student_id;
        private String subject;
        private String grade;
        private String exam_type;
        private String markdown;
        private Map<String, Object> mineru_json;
        private List<Map<String, Object>> knowledge_candidates = new ArrayList<>();
        private List<Map<String, Object>> recommendation_candidates = new ArrayList<>();
        private Map<String, Object> student_profile = new HashMap<>();
    }

    @Data
    public static class AiDemoResponse extends BaseResponse {
        private String processing_mode;
        private Map<String, Object> question_structure = new HashMap<>();
        private List<Map<String, Object>> knowledge_links = new ArrayList<>();
        private Map<String, Object> recommendation;
        private Map<String, Object> teacher_report;
        private Map<String, Object> parent_report;
        private Map<String, Object> persistence_payload = new HashMap<>();
        private Boolean manual_review_required;
    }

    @Data
    public static class FeedbackCollectResponse extends BaseResponse {
        private String sample_id;
        private String task_type;
        private Boolean persisted;
    }

    @Data
    public static class QuestionStructureFeedbackRequest {
        private String tenant_id;
        private String import_record_id;
        private String question_id;
        private String source_markdown;
        private Map<String, Object> source_mineru_json;
        private Map<String, Object> model_output;
        private Map<String, Object> corrected_output = new HashMap<>();
        private String reviewer_id;
        private Boolean accepted = true;
        private Double quality_score = 1.0;
        private Map<String, Object> metadata = new HashMap<>();
    }

    @Data
    public static class KnowledgeLinkFeedbackRequest {
        private String tenant_id;
        private String question_id;
        private String question_content;
        private String subject;
        private String grade;
        private String exam_type;
        private List<Map<String, Object>> model_candidates = new ArrayList<>();
        private List<Map<String, Object>> corrected_knowledge_points = new ArrayList<>();
        private String reviewer_id;
        private Boolean accepted = true;
        private Double quality_score = 1.0;
        private Map<String, Object> metadata = new HashMap<>();
    }

    @Data
    public static class RecommendationFeedbackRequest {
        private String tenant_id;
        private String student_id;
        private String session_id;
        private String subject;
        private String grade;
        private List<String> shown_question_ids = new ArrayList<>();
        private List<String> ranked_question_ids = new ArrayList<>();
        private String selected_question_id;
        private String answered_question_id;
        private Boolean is_correct;
        private Integer answer_duration_seconds;
        private Map<String, Object> mastery_snapshot = new HashMap<>();
        private Map<String, Object> context = new HashMap<>();
        private Double quality_score = 1.0;
        private Map<String, Object> metadata = new HashMap<>();
    }
}
