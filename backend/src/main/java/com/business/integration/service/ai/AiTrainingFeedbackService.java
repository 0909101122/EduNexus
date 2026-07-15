package com.business.integration.service.ai;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.business.integration.entity.Question;
import com.business.integration.entity.QuestionImportRecord;
import com.business.integration.entity.QuestionImportTemp;
import com.business.integration.entity.StudentAnswerRecord;
import com.business.integration.vo.ImportConfirmVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Java 业务动作到 Python AI Service 训练反馈的转换服务。
 *
 * 所有方法都必须“失败不影响主流程”：AI Service 未启用、未启动或返回失败时只记录日志。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiTrainingFeedbackService {

    private final AiServiceClient aiServiceClient;

    @Async
    public void collectQuestionImportFeedback(QuestionImportRecord record, QuestionImportTemp temp, Question question) {
        if (!aiServiceClient.isEnabled() || record == null || temp == null || question == null) {
            return;
        }

        try {
            AiServiceClient.QuestionStructureFeedbackRequest request =
                    new AiServiceClient.QuestionStructureFeedbackRequest();
            request.setImport_record_id(String.valueOf(record.getId()));
            request.setQuestion_id(question.getId());
            request.setSource_markdown(temp.getQuestionContent());
            request.setCorrected_output(buildQuestionOutput(question, temp));
            request.setAccepted(true);
            request.setQuality_score(1.0);

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("source", "java_import_confirm");
            metadata.put("record_id", record.getId());
            metadata.put("temp_question_id", temp.getId());
            metadata.put("sort_order", temp.getSortOrder());
            metadata.put("file_name", record.getFileName());
            metadata.put("grade", firstNonBlank(question.getGrade(), record.getGrade()));
            metadata.put("subject", firstNonBlank(question.getSubjectType(), record.getSubjectType()));
            metadata.put("edition", firstNonBlank(question.getEdition(), record.getEdition()));
            metadata.put("semester", firstNonBlank(question.getSemester(), record.getSemester()));
            request.setMetadata(metadata);

            AiServiceClient.FeedbackCollectResponse response =
                    aiServiceClient.collectQuestionStructureFeedback(request);
            log.debug("题目结构化反馈已发送: questionId={}, sampleId={}, success={}",
                    question.getId(), response.getSample_id(), response.isSuccess());
        } catch (Exception e) {
            log.warn("发送题目结构化反馈失败: recordId={}, questionId={}, error={}",
                    record.getId(), question.getId(), e.getMessage());
        }
    }

    @Async
    public void collectKnowledgeLinkFeedback(QuestionImportRecord record, QuestionImportTemp temp, Question question) {
        if (!aiServiceClient.isEnabled() || record == null || temp == null || question == null) {
            return;
        }
        if (StrUtil.isBlank(temp.getKnowledgePointTypes()) && StrUtil.isBlank(temp.getKnowledgePoint())) {
            return;
        }

        try {
            AiServiceClient.KnowledgeLinkFeedbackRequest request =
                    new AiServiceClient.KnowledgeLinkFeedbackRequest();
            request.setQuestion_id(question.getId());
            request.setQuestion_content(question.getQuestionContent());
            request.setSubject(firstNonBlank(question.getSubjectType(), record.getSubjectType()));
            request.setGrade(firstNonBlank(question.getGrade(), record.getGrade()));
            request.setExam_type("education_practice");
            request.setCorrected_knowledge_points(buildKnowledgePoints(temp));
            request.setAccepted(true);
            request.setQuality_score(1.0);

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("source", "java_import_confirm");
            metadata.put("record_id", record.getId());
            metadata.put("temp_question_id", temp.getId());
            metadata.put("sort_order", temp.getSortOrder());
            request.setMetadata(metadata);

            AiServiceClient.FeedbackCollectResponse response =
                    aiServiceClient.collectKnowledgeLinkFeedback(request);
            log.debug("知识点链接反馈已发送: questionId={}, sampleId={}, success={}",
                    question.getId(), response.getSample_id(), response.isSuccess());
        } catch (Exception e) {
            log.warn("发送知识点链接反馈失败: recordId={}, questionId={}, error={}",
                    record.getId(), question.getId(), e.getMessage());
        }
    }

    @Async
    public void collectRecommendationFeedback(StudentAnswerRecord record, Question question) {
        if (!aiServiceClient.isEnabled() || record == null || question == null) {
            return;
        }

        try {
            AiServiceClient.RecommendationFeedbackRequest request =
                    new AiServiceClient.RecommendationFeedbackRequest();
            request.setStudent_id(record.getStudentId());
            request.setSession_id(record.getQuizId());
            request.setSubject(firstNonBlank(question.getSubjectType(), record.getSubjectCode()));
            request.setGrade(question.getGrade());
            request.setSelected_question_id(record.getQuestionId());
            request.setAnswered_question_id(record.getQuestionId());
            request.setIs_correct(Boolean.TRUE.equals(record.getIsCorrect()));
            request.setAnswer_duration_seconds(
                    record.getAnswerDuration() != null ? record.getAnswerDuration() : record.getTimeTaken());
            request.setShown_question_ids(List.of(record.getQuestionId()));
            request.setRanked_question_ids(List.of(record.getQuestionId()));

            Map<String, Object> context = new HashMap<>();
            context.put("quiz_id", record.getQuizId());
            context.put("practice_mode", record.getPracticeMode());
            context.put("knowledge_point", firstNonBlank(record.getKnowledgePoint(), question.getKnowledgePoint()));
            context.put("knowledge_point_id", record.getKnowledgePointId());
            context.put("question_type", firstNonBlank(record.getQuestionType(), question.getQuestionType()));
            context.put("question_type_id", record.getQuestionTypeId());
            context.put("strategy_tag", record.getStrategyTag());
            context.put("behavior_type", record.getBehaviorType());
            context.put("is_timeout", record.getIsTimeout());
            context.put("is_invalid", record.getIsInvalid());
            request.setContext(context);

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("source", "java_student_answer");
            metadata.put("answer_record_id", record.getId());
            metadata.put("question_difficulty", question.getDifficultyLevel());
            metadata.put("standard_duration", record.getStandardDuration());
            request.setMetadata(metadata);

            AiServiceClient.FeedbackCollectResponse response =
                    aiServiceClient.collectRecommendationFeedback(request);
            log.debug("推荐/作答反馈已发送: answerRecordId={}, sampleId={}, success={}",
                    record.getId(), response.getSample_id(), response.isSuccess());
        } catch (Exception e) {
            log.warn("发送推荐/作答反馈失败: answerRecordId={}, questionId={}, error={}",
                    record.getId(), record.getQuestionId(), e.getMessage());
        }
    }

    private Map<String, Object> buildQuestionOutput(Question question, QuestionImportTemp temp) {
        Map<String, Object> output = new HashMap<>();
        output.put("question_content", question.getQuestionContent());
        output.put("question_type", question.getQuestionType());
        output.put("options", parseJsonArray(question.getOptions()));
        output.put("correct_answer", question.getCorrectAnswer());
        output.put("answer_analysis", question.getAnswerAnalysis());
        output.put("difficulty_level", question.getDifficultyLevel());
        output.put("estimated_duration_seconds", question.getEstimatedDuration());
        output.put("knowledge_points", buildKnowledgePoints(temp));
        Map<String, Object> raw = new HashMap<>();
        raw.put("grade", question.getGrade());
        raw.put("subject", question.getSubjectType());
        raw.put("edition", question.getEdition());
        raw.put("semester", question.getSemester());
        raw.put("unit", question.getUnit());
        raw.put("chapter", question.getChapter());
        output.put("raw", raw);
        return output;
    }

    private List<Map<String, Object>> buildKnowledgePoints(QuestionImportTemp temp) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (temp == null) {
            return result;
        }

        if (StrUtil.isNotBlank(temp.getKnowledgePointTypes())) {
            try {
                List<ImportConfirmVO.KnowledgePointTypePair> pairs = JSONUtil.toList(
                        temp.getKnowledgePointTypes(),
                        ImportConfirmVO.KnowledgePointTypePair.class);
                if (pairs != null) {
                    for (ImportConfirmVO.KnowledgePointTypePair pair : pairs) {
                        if (pair == null || StrUtil.isBlank(pair.getKnowledgePointId())) {
                            continue;
                        }
                        Map<String, Object> item = new HashMap<>();
                        item.put("knowledge_point_id", pair.getKnowledgePointId());
                        item.put("name", pair.getKnowledgePointName());
                        item.put("question_type_id", pair.getQuestionTypeId());
                        item.put("question_type_name", pair.getQuestionTypeName());
                        item.put("score", 1.0);
                        item.put("is_primary", result.isEmpty());
                        item.put("reason", "teacher_confirmed_import_mapping");
                        result.add(item);
                    }
                }
            } catch (Exception e) {
                log.debug("解析知识点题型组合失败: tempQuestionId={}", temp.getId(), e);
            }
        }

        if (result.isEmpty() && StrUtil.isNotBlank(temp.getKnowledgePoint())) {
            Map<String, Object> item = new HashMap<>();
            item.put("knowledge_point_id", temp.getKnowledgePoint());
            item.put("name", temp.getKnowledgePoint());
            item.put("score", 1.0);
            item.put("is_primary", true);
            item.put("reason", "teacher_confirmed_import_text");
            result.add(item);
        }
        return result;
    }

    private Object parseJsonArray(String value) {
        if (StrUtil.isBlank(value)) {
            return new ArrayList<>();
        }
        try {
            return JSONUtil.parseArray(value);
        } catch (Exception e) {
            return value;
        }
    }

    private String firstNonBlank(String first, String second) {
        return StrUtil.isNotBlank(first) ? first : second;
    }
}
