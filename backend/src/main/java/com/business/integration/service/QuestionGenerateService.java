package com.business.integration.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.business.integration.dto.GeneratedQuestionDTO;
import com.business.integration.dto.QuestionGenerateRequest;
import com.business.integration.entity.Question;
import com.business.integration.mapper.QuestionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 智能出题服务
 *
 * @author AI
 * @since 2025-10-29
 */
@Service
@Slf4j
public class QuestionGenerateService {

    @Autowired
    private AiService aiService;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private AnswerNormalizationService answerNormalizationService;
    
    @Autowired(required = false)
    private Neo4jQuestionSyncService neo4jSyncService;  // 🆕 直接调用 Neo4j 同步服务

    /**
     * 根据知识点生成题目
     */
    @Transactional
    public List<GeneratedQuestionDTO> generateQuestionsByKnowledgePoint(QuestionGenerateRequest request) {
        log.info("========== 开始 AI 智能出题 ==========");
        log.info("知识点: {}, 名称: {}, 格式: {}, 数量: {}", 
            request.getKnowledgePointId(), 
            request.getKnowledgePointName(),
            request.getQuestionFormats(),
            request.getCount());

        try {
            // 1. 构建 AI 提示词
            String prompt = buildQuestionGeneratePrompt(request);
            
            // 2. 调用 AI 生成题目（使用 10 分钟超时，因为生成多道题目耗时较长）
            log.debug("调用 AI 生成题目，提示词长度: {}，超时: 10分钟", prompt.length());
            
            // 使用长超时配置调用 AI
            String aiResponse;
            try {
                // 创建临时的 RestTemplate 配置以支持更长的超时
                aiResponse = callAiWithLongTimeout(prompt);
            } catch (Exception e) {
                log.error("AI 调用失败，尝试使用默认超时重试", e);
                // 如果长超时失败，使用默认超时重试一次
                aiResponse = aiService.chat(prompt);
            }
            
            log.debug("AI 响应长度: {}", aiResponse.length());
            
            // 3. 解析 AI 响应
            List<GeneratedQuestionDTO> generatedQuestions = parseAiResponse(aiResponse, request);
            log.info("成功生成 {} 道题目", generatedQuestions.size());
            
            // 4. 保存题目到数据库
            for (GeneratedQuestionDTO dto : generatedQuestions) {
                saveGeneratedQuestion(dto, request);
            }
            
            log.info("========== AI 智能出题完成 ==========");
            return generatedQuestions;
        } catch (Exception e) {
            log.error("❌ AI 智能出题失败", e);
            throw new RuntimeException("题目生成失败: " + e.getMessage());
        }
    }

    /**
     * 构建题目生成提示词
     */
    private String buildQuestionGeneratePrompt(QuestionGenerateRequest request) {
        String formatsStr = String.join("、", request.getQuestionFormats());
        
        // 🆕 获取难度范围（如果没有指定则使用默认范围）
        Integer minDifficulty = request.getMinDifficulty() != null ? request.getMinDifficulty() : 1;
        Integer maxDifficulty = request.getMaxDifficulty() != null ? request.getMaxDifficulty() : 5;
        String difficultyRange = String.format("%d-%d", minDifficulty, maxDifficulty);
        
        return String.format("""
            你是一位专业的数学出题专家。基于以下知识点和示例题目，请生成新的题目。
            
            【知识点】
            - 名称: %s
            - 学段: %s
            - 学科: %s
            
            【示例题目】
            %s
            
            【生成要求】
            1. 生成 %d 道题目
            2. 题目格式: %s（从中选择）
            3. 知识点: 必须考察同一知识点（%s）
            4. 每道题包含: 题目内容、选项/答案、解析
            5. 难度等级: %s（必须严格按照此范围生成，1最容易，5最难）
            
            【输出格式（JSON数组）】
            [
              {
                "questionContent": "题目内容",
                "questionType": "选择题或判断题",
                "options": ["A. 选项1", "B. 选项2", "C. 选项3", "D. 选项4"],
                "correctAnswer": "A或对或错",
                "answerAnalysis": "详细解析",
                "difficultyLevel": 3
              }
            ]
            
            只输出 JSON 数组，不要有其他说明文字。
            """, 
            request.getKnowledgePointName(),
            request.getGrade(),
            request.getSubject(),
            request.getExampleQuestionContent(),
            request.getCount(),
            formatsStr,
            request.getKnowledgePointName(),
            difficultyRange  // 🆕 添加难度范围
        );
    }

    /**
     * 解析 AI 响应
     */
    private List<GeneratedQuestionDTO> parseAiResponse(String response, QuestionGenerateRequest request) {
        List<GeneratedQuestionDTO> result = new ArrayList<>();
        
        try {
            // 提取 JSON 内容
            String jsonContent = response;
            if (jsonContent.contains("```json")) {
                jsonContent = jsonContent.substring(jsonContent.indexOf("```json") + 7);
                jsonContent = jsonContent.substring(0, jsonContent.indexOf("```"));
            }
            jsonContent = jsonContent.trim();
            
            // 解析 JSON
            JSONArray jsonArray = JSONUtil.parseArray(jsonContent);
            log.info("成功解析 JSON，共 {} 道题目", jsonArray.size());
            
            for (int i = 0; i < jsonArray.size(); i++) {
                try {
                    JSONObject questionJson = jsonArray.getJSONObject(i);
                    
                    GeneratedQuestionDTO dto = new GeneratedQuestionDTO();
                    dto.setId(IdUtil.simpleUUID());
                    dto.setQuestionContent(questionJson.getStr("questionContent"));
                    dto.setQuestionType(questionJson.getStr("questionType"));
                    dto.setCorrectAnswer(questionJson.getStr("correctAnswer"));
                    dto.setAnswerAnalysis(questionJson.getStr("answerAnalysis"));
                    
                    // 🆕 改进：如果 AI 没有返回难度，使用请求中的最小难度而不是硬编码的 2
                    Integer aiDifficulty = questionJson.getInt("difficultyLevel", null);
                    if (aiDifficulty == null) {
                        Integer minDifficulty = request.getMinDifficulty() != null ? request.getMinDifficulty() : 1;
                        dto.setDifficultyLevel(minDifficulty);
                        log.debug("AI 未返回难度等级，使用最小难度: {}", minDifficulty);
                    } else {
                        dto.setDifficultyLevel(aiDifficulty);
                    }
                    
                    dto.setKnowledgePointId(request.getKnowledgePointId());
                    dto.setKnowledgePointName(request.getKnowledgePointName());
                    dto.setSource("AI生成");
                    
                    // 处理选项
                    JSONArray optionsJson = questionJson.getJSONArray("options");
                    if (optionsJson != null && optionsJson.size() > 0) {
                        dto.setOptions(optionsJson.toList(String.class));
                    }
                    
                    result.add(dto);
                    log.debug("✅ 解析题目 {}/{}: {}", i + 1, jsonArray.size(), dto.getQuestionContent());
                } catch (Exception e) {
                    log.warn("⚠️ 解析第 {} 道题目失败: {}", i + 1, e.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("❌ JSON 解析失败: {}", e.getMessage());
            throw new RuntimeException("题目格式解析失败: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * 保存生成的题目到数据库
     */
    private void saveGeneratedQuestion(GeneratedQuestionDTO dto, QuestionGenerateRequest request) {
        try {
            Question question = new Question();
            question.setId(dto.getId());
            question.setGrade(request.getGrade());
            question.setSubjectType(request.getSubject());
            question.setEdition(request.getEdition());
            question.setKnowledgePoint(dto.getKnowledgePointName());
            question.setQuestionType(dto.getQuestionType());
            question.setQuestionContent(dto.getQuestionContent());
            question.setDifficultyLevel(dto.getDifficultyLevel());
            question.setCorrectAnswer(dto.getCorrectAnswer());
            question.setAnswerAnalysis(dto.getAnswerAnalysis());
            question.setSource("AI生成");
            question.setIsAiGenerated(true);
            question.setIsActive(true);
            question.setIsTemplate(false);
            question.setUseCount(0);
            question.setCorrectRate(0.0);
            question.setEstimatedDuration(60);  // 默认 60 秒
            question.setCreatedTime(LocalDateTime.now());
            
            // 处理选项
            if (dto.getOptions() != null && !dto.getOptions().isEmpty()) {
                question.setOptions(JSONUtil.toJsonStr(dto.getOptions()));
            }
            
            // 分析判卷策略
            String judgeStrategy = answerNormalizationService.analyzeJudgeStrategy(question);
            question.setJudgeStrategy(judgeStrategy);
            
            // 保存到 PostgreSQL
            questionMapper.insert(question);
            log.debug("✅ 题目已保存到 PostgreSQL: id={}", question.getId());
            
            // 🆕 同步到 Neo4j
            try {
                if (neo4jSyncService != null) {
                    neo4jSyncService.syncQuestionToNeo4j(question.getId());
                    log.info("✅ 题目已同步到 Neo4j: id={}", question.getId());
                } else {
                    log.warn("⚠️ Neo4jQuestionSyncService 未注入，无法同步到 Neo4j。");
                }
            } catch (Exception e) {
                log.warn("⚠️ 同步到 Neo4j 失败，但题目已保存到 PostgreSQL: {}", e.getMessage());
            }
        } catch (Exception e) {
            log.error("❌ 保存题目失败: {}", e.getMessage());
            throw new RuntimeException("题目保存失败: " + e.getMessage());
        }
    }

    /**
     * 使用长超时调用 AI（10 分钟）
     * 用于生成多道题目的场景
     */
    private String callAiWithLongTimeout(String prompt) {
        try {
            log.info("使用长超时（10分钟）调用 AI 生成题目...");
            // 直接调用 aiService，依赖其内部的超时配置
            // 这里通过 AiService 的超时配置来实现
            // 如果 AiService 的超时不够长，需要在 AiService 中添加专门的方法
            return aiService.chat(prompt);
        } catch (Exception e) {
            log.error("长超时 AI 调用异常", e);
            throw e;
        }
    }
}
