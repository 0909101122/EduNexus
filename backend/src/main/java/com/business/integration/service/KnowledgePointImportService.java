package com.business.integration.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.ImportedKnowledgePoint;
import com.business.integration.dto.KnowledgePointImportDTO;
import com.business.integration.dto.KnowledgePointImportResult;
import com.business.integration.entity.KnowledgePoint;
import com.business.integration.entity.Question;
import com.business.integration.mapper.KnowledgePointMapper;
import com.business.integration.mapper.QuestionMapper;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 知识点导入服务
 *
 * @author AI
 * @since 2025-10-22
 */
@Service
@Slf4j
public class KnowledgePointImportService {

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private KnowledgePointMapper knowledgePointMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * 获取启用的AI Provider配置
     */
    private Map<String, Object> getEnabledAiProvider() {
        // 从系统配置（AI隐私设置）中获取默认模型 ID
        String modelIdConfig = "SELECT config_value FROM business.sys_config WHERE config_key = 'ai-privacy.medium.defaultModel' AND status = 'ACTIVE'";
        String modelId = null;
        try {
            modelId = jdbcTemplate.queryForObject(modelIdConfig, String.class);
        } catch (Exception e) {
            log.warn("从系统配置读取默认 Model ID 失败，尝试备选方案");
        }

        if (modelId == null || modelId.isEmpty()) {
            throw new BusinessException("未配置默认AI模型，请在系统设置中配置 ai-privacy.medium.defaultModel");
        }

        // 根据 Model ID 查询模型和 Provider 信息
        String sql = "SELECT p.id as provider_id, p.provider_key, p.provider_name, p.endpoint, p.api_key " +
                     "FROM business.sys_ai_model m " +
                     "JOIN business.sys_ai_provider p ON m.provider_id = p.id " +
                     "WHERE m.id = ? AND m.deleted = false AND p.deleted = false";
        
        try {
            Map<String, Object> result = jdbcTemplate.queryForMap(sql, modelId);
            log.info("从系统配置获取 AI Provider: {}", result.get("provider_name"));
            return result;
        } catch (Exception e) {
            log.error("查询AI Provider配置失败，Model ID: {}", modelId, e);
            throw new BusinessException("未配置可用的AI服务，请在系统设置中配置");
        }
    }

    /**
     * 获取默认AI模型（从系统配置中获取）
     */
    private String getDefaultAiModel() {
        // 从系统配置中获取默认模型 ID
        String modelIdConfig = "SELECT config_value FROM business.sys_config WHERE config_key = 'ai-privacy.medium.defaultModel' AND status = 'ACTIVE'";
        String modelId = null;
        try {
            modelId = jdbcTemplate.queryForObject(modelIdConfig, String.class);
        } catch (Exception e) {
            log.warn("从系统配置读取默认 Model ID 失败");
            throw new BusinessException("未配置默认AI模型，请在系统设置中配置 ai-privacy.medium.defaultModel");
        }

        // 根据 Model ID 查询模型 Key
        String sql = "SELECT model_key FROM business.sys_ai_model WHERE id = ? AND deleted = false";
        try {
            String modelKey = jdbcTemplate.queryForObject(sql, String.class, modelId);
            log.info("选中模型: {}", modelKey);
            return modelKey;
        } catch (Exception e) {
            log.warn("查询AI Model配置失败，Model ID: {}", modelId, e);
            throw new BusinessException("未找到可用的AI模型配置，请在系统设置中检查模型配置");
        }
    }

    /**
     * 从题库导入知识点
     */
    @Transactional(rollbackFor = Exception.class)
    public KnowledgePointImportResult importFromQuestionBank(KnowledgePointImportDTO dto) {
        log.info("========== 开始从题库导入知识点 ==========");
        log.info("导入参数: {}", dto);

        // 1. 查询题目
        List<Question> questions = queryQuestions(dto);
        log.info("查询到 {} 道题目", questions.size());

        if (questions.isEmpty()) {
            throw new BusinessException("没有找到符合条件的题目，无法导入知识点");
        }

        // 2. 调用 AI 分析提取知识点
        log.info("========== 调用 AI 分析题目 ==========");
        String aiAnalysisResult = callAIToExtractKnowledgePoints(questions);
        log.info("AI 分析完成，结果长度: {}", aiAnalysisResult.length());

        // 3. 解析 AI 返回的 JSON
        List<ImportedKnowledgePoint> extractedPoints = parseAIResult(aiAnalysisResult);
        log.info("成功解析出 {} 个一级知识点", extractedPoints.size());

        // 4. 保存到数据库（去重处理）
        log.info("========== 开始保存知识点到数据库 ==========");
        KnowledgePointImportResult result = saveKnowledgePoints(extractedPoints, questions.size());

        log.info("========== 导入完成 ==========");
        log.info("结果: {}", result.getMessage());
        return result;
    }

    /**
     * 查询题目
     */
    private List<Question> queryQuestions(KnowledgePointImportDTO dto) {
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();

        if (dto.getGrade() != null && !dto.getGrade().isEmpty()) {
            wrapper.eq(Question::getGrade, dto.getGrade());
        }

        if (dto.getSubjectType() != null && !dto.getSubjectType().isEmpty()) {
            wrapper.eq(Question::getSubjectType, dto.getSubjectType());
        }

        // 限制数量
        if (dto.getMaxQuestions() != null && dto.getMaxQuestions() > 0) {
            wrapper.last("LIMIT " + dto.getMaxQuestions());
        }

        return questionMapper.selectList(wrapper);
    }

    /**
     * 调用 AI 分析题目并提取知识点
     */
    private String callAIToExtractKnowledgePoints(List<Question> questions) {
        // 构建题目列表文本
        StringBuilder questionsText = new StringBuilder();
        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            questionsText.append(String.format(
                    "\n%d. 【%s】题目：%s\n   原知识点：%s\n   年级：%s | 学科：%s",
                    i + 1,
                    q.getId(),
                    q.getQuestionContent(),
                    q.getKnowledgePoint() != null ? q.getKnowledgePoint() : "未标注",
                    q.getGrade() != null ? q.getGrade() : "未知",
                    q.getSubjectType() != null ? q.getSubjectType() : "未知"
            ));
        }

        // 构建 AI 提示词
        String prompt = String.format("""
                你是一位资深的小学数学教育专家，擅长分析题目并提取知识点。
                
                请仔细分析以下 %d 道题目，提取出两级知识点结构：
                - **一级知识点**：知识大类（如"除法"、"面积"、"周长"、"时间"）
                - **二级知识点**：具体知识点（如"口算除法"、"面积的认识"、"长方形周长"）
                
                题目列表：
                %s
                
                要求：
                1. 仔细阅读每道题目的内容和原知识点标注
                2. 提取所有题目涉及的知识点，归纳为两级结构
                3. 同类知识点合并去重（如"除法"、"除法运算"应合并为"除法"）
                4. 为每个知识点生成唯一编码（格式：kp-拼音缩写，如"除法"→"kp-chufa"，"口算除法"→"kp-chufa-kousuan"）
                5. 分析每个知识点适用的年级范围（如"三年级,四年级"）
                6. 为每个二级知识点记录关联的题目ID（用【】标注的ID）
                7. 返回 **纯 JSON 格式**，不要添加任何说明文字
                
                JSON 格式示例：
                {
                  "knowledgePoints": [
                    {
                      "level": 1,
                      "code": "kp-chufa",
                      "name": "除法",
                      "subjectType": "数学",
                      "gradeRange": "三年级,四年级",
                      "description": "除法的基本概念和计算方法",
                      "children": [
                        {
                          "level": 2,
                          "code": "kp-chufa-kousuan",
                          "name": "口算除法",
                          "subjectType": "数学",
                          "gradeRange": "三年级",
                          "description": "简单除法的口算技巧",
                          "questionIds": ["uuid1", "uuid2"]
                        },
                        {
                          "level": 2,
                          "code": "kp-chufa-bisuan",
                          "name": "笔算除法",
                          "subjectType": "数学",
                          "gradeRange": "三年级,四年级",
                          "description": "多位数除法的笔算方法",
                          "questionIds": ["uuid3"]
                        }
                      ]
                    },
                    {
                      "level": 1,
                      "code": "kp-mianji",
                      "name": "面积",
                      "subjectType": "数学",
                      "gradeRange": "三年级",
                      "description": "面积的概念和计算",
                      "children": [
                        {
                          "level": 2,
                          "code": "kp-mianji-renshi",
                          "name": "面积的认识",
                          "subjectType": "数学",
                          "gradeRange": "三年级",
                          "description": "理解面积的概念",
                          "questionIds": ["uuid4"]
                        }
                      ]
                    }
                  ]
                }
                
                请直接返回 JSON，不要添加任何其他说明。
                """,
                questions.size(),
                questionsText.toString()
        );

        // 调用 AI API
        try {
            // 从数据库获取AI配置
            Map<String, Object> aiProvider = getEnabledAiProvider();
            String providerName = (String) aiProvider.get("provider_name");
            String endpoint = (String) aiProvider.get("endpoint");
            String apiKey = (String) aiProvider.get("api_key");
            String model = getDefaultAiModel();

            // 检查 API Key 配置
            if (apiKey == null || apiKey.isEmpty()) {
                throw new BusinessException("AI Provider 未配置 API Key，请在系统设置中配置");
            }

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);

            List<Map<String, String>> messages = new ArrayList<>();
            Map<String, String> message = new HashMap<>();
            message.put("role", "user");
            message.put("content", prompt);
            messages.add(message);
            requestBody.put("messages", messages);

            log.info("调用 AI API: Provider={}, Model={}, Endpoint={}", providerName, model, endpoint);

            HttpResponse response = HttpRequest.post(endpoint + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(JSONUtil.toJsonStr(requestBody))
                    .timeout(120000) // 2分钟超时
                    .execute();

            if (!response.isOk()) {
                log.error("AI 调用失败: HTTP {}, Body: {}", response.getStatus(), response.body());
                throw new BusinessException("AI 调用失败: " + response.body());
            }

            Map<String, Object> responseData = JSONUtil.parseObj(response.body());
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> choices = (List<Map<String, Object>>) responseData.get("choices");
            Map<String, Object> firstChoice = choices.get(0);
            @SuppressWarnings("unchecked")
            Map<String, String> aiMessage = (Map<String, String>) firstChoice.get("message");

            String content = aiMessage.get("content");
            log.info("AI 返回内容（前200字符）: {}", content.substring(0, Math.min(200, content.length())));

            return content;

        } catch (Exception e) {
            log.error("调用 AI 失败", e);
            throw new BusinessException("AI 分析失败: " + e.getMessage());
        }
    }

    /**
     * 解析 AI 返回的 JSON
     */
    private List<ImportedKnowledgePoint> parseAIResult(String aiResult) {
        try {
            // 清理可能的 Markdown 代码块标记
            String cleanedResult = aiResult.trim();
            if (cleanedResult.startsWith("```json")) {
                cleanedResult = cleanedResult.substring(7);
            }
            if (cleanedResult.startsWith("```")) {
                cleanedResult = cleanedResult.substring(3);
            }
            if (cleanedResult.endsWith("```")) {
                cleanedResult = cleanedResult.substring(0, cleanedResult.length() - 3);
            }
            cleanedResult = cleanedResult.trim();

            Map<String, Object> result = JSONUtil.parseObj(cleanedResult);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> knowledgePointsData = (List<Map<String, Object>>) result.get("knowledgePoints");

            List<ImportedKnowledgePoint> knowledgePoints = new ArrayList<>();
            for (Map<String, Object> kpData : knowledgePointsData) {
                ImportedKnowledgePoint kp = JSONUtil.toBean(JSONUtil.toJsonStr(kpData), ImportedKnowledgePoint.class);
                knowledgePoints.add(kp);
            }

            return knowledgePoints;

        } catch (Exception e) {
            log.error("解析 AI 结果失败: {}", aiResult, e);
            throw new BusinessException("解析 AI 结果失败: " + e.getMessage());
        }
    }

    /**
     * 保存知识点到数据库
     */
    private KnowledgePointImportResult saveKnowledgePoints(List<ImportedKnowledgePoint> extractedPoints, int totalQuestions) {
        int newCategories = 0;
        int newLeafs = 0;
        int existingCount = 0;
        int totalCategories = 0;
        int totalLeafs = 0;

        for (ImportedKnowledgePoint category : extractedPoints) {
            totalCategories++;

            // 检查一级知识点是否已存在
            KnowledgePoint existingCategory = findByCodeAndSubject(category.getCode(), category.getSubjectType());

            String categoryId;
            if (existingCategory == null) {
                // 新增一级知识点
                categoryId = saveKnowledgePoint(category, null);
                category.setId(categoryId);
                category.setIsExisting(false);
                newCategories++;
                log.info("新增一级知识点: {} ({})", category.getName(), category.getCode());
            } else {
                categoryId = existingCategory.getId();
                category.setId(categoryId);
                category.setIsExisting(true);
                existingCount++;
                log.info("一级知识点已存在: {} ({})", category.getName(), category.getCode());
            }

            // 处理二级知识点
            if (category.getChildren() != null) {
                for (ImportedKnowledgePoint leaf : category.getChildren()) {
                    totalLeafs++;

                    KnowledgePoint existingLeaf = findByCodeAndSubject(leaf.getCode(), leaf.getSubjectType());

                    String leafId;
                    if (existingLeaf == null) {
                        leafId = saveKnowledgePoint(leaf, categoryId);
                        leaf.setId(leafId);
                        leaf.setIsExisting(false);
                        newLeafs++;
                        log.info("  新增二级知识点: {} ({})", leaf.getName(), leaf.getCode());

                        // 更新题目关联
                        if (leaf.getQuestionIds() != null && !leaf.getQuestionIds().isEmpty()) {
                            updateQuestionKnowledgePoint(leaf.getQuestionIds(), categoryId, leafId);
                            log.info("    关联 {} 道题目", leaf.getQuestionIds().size());
                        }
                    } else {
                        leafId = existingLeaf.getId();
                        leaf.setId(leafId);
                        leaf.setIsExisting(true);
                        existingCount++;
                        log.info("  二级知识点已存在: {} ({})", leaf.getName(), leaf.getCode());
                    }
                }
            }
        }

        // 构建结果
        KnowledgePointImportResult result = new KnowledgePointImportResult();
        result.setTotalQuestions(totalQuestions);
        result.setExtractedCategories(totalCategories);
        result.setExtractedLeafs(totalLeafs);
        result.setNewCategories(newCategories);
        result.setNewLeafs(newLeafs);
        result.setExistingCount(existingCount);
        result.setKnowledgePoints(extractedPoints);
        result.setMessage(String.format(
                "成功分析 %d 道题目，提取 %d 个一级知识点、%d 个二级知识点。其中新增 %d 个一级知识点、%d 个二级知识点，%d 个知识点已存在。",
                totalQuestions, totalCategories, totalLeafs, newCategories, newLeafs, existingCount
        ));

        return result;
    }

    /**
     * 查找已存在的知识点
     */
    private KnowledgePoint findByCodeAndSubject(String code, String subjectType) {
        LambdaQueryWrapper<KnowledgePoint> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KnowledgePoint::getCode, code);
        wrapper.eq(KnowledgePoint::getSubjectType, subjectType);
        return knowledgePointMapper.selectOne(wrapper);
    }

    /**
     * 保存知识点（已删除层级概念，改用依赖关系）
     */
    private String saveKnowledgePoint(ImportedKnowledgePoint imported, String parentId) {
        KnowledgePoint kp = new KnowledgePoint();
        // 已删除 level 和 parentId 字段
        kp.setCode(imported.getCode());
        kp.setName(imported.getName());
        kp.setSubjectType(imported.getSubjectType());
        kp.setGradeRange(imported.getGradeRange());
        kp.setDescription(imported.getDescription());
        kp.setSortOrder(0);
        kp.setIsEnabled(true);

        knowledgePointMapper.insert(kp);
        return kp.getId();
    }

    /**
     * 更新题目关联
     */
    private void updateQuestionKnowledgePoint(List<String> questionIds, String categoryId, String leafId) {
        for (String questionId : questionIds) {
            try {
                Question question = questionMapper.selectById(questionId);
                if (question != null) {
                    question.setKnowledgePointCategoryId(categoryId);
                    question.setKnowledgePointLeafId(leafId);
                    questionMapper.updateById(question);
                }
            } catch (Exception e) {
                log.warn("更新题目 {} 关联失败: {}", questionId, e.getMessage());
            }
        }
    }
}

