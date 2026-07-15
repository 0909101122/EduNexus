package com.business.integration.service;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.business.integration.common.exception.BusinessException;
import com.business.integration.dto.AiGenerateRequest;
import com.business.integration.dto.AiGenerateResult;
import com.business.integration.dto.QuestionDTO;
import com.business.integration.entity.Question;
import com.business.integration.entity.QuestionKnowledgePointType;
import com.business.integration.entity.Chapter;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.QuestionKnowledgePointTypeMapper;
import com.business.integration.mapper.ChapterKnowledgePointMapper;
import com.business.integration.entity.KnowledgePoint;
import com.business.integration.mapper.KnowledgePointMapper;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.entity.KnowledgePointQuestionType;
import com.business.integration.neo4j.entity.Neo4jQuestion;
import com.business.integration.neo4j.repository.Neo4jQuestionRepository;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.vo.QuestionVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 题库管理服务
 */
@Service
@Slf4j
public class QuestionBankService {

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private QuestionKnowledgePointTypeMapper questionKnowledgePointTypeMapper;

    @Autowired
    private ChapterKnowledgePointMapper chapterKnowledgePointMapper;

    @Autowired
    private Neo4jQuestionRepository neo4jQuestionRepository;

    @Autowired
    private Neo4jKnowledgePointRepository kpRepository;

    @Autowired(required = false)  // 兼容旧逻辑（AI 导入时可能用到 PG 知识点查找）
    private KnowledgePointMapper knowledgePointMapper;
    
    @Value("${file.upload.base-path:${user.home}/business-integration-uploads}")
    private String uploadBasePath;

    @Autowired
    private AiService aiService;
    
    @Autowired(required = false)  // 可选依赖，避免循环依赖
    private AnswerDurationService durationService;
    
    @Autowired(required = false)  // 🆕 Neo4j 同步服务
    private Neo4jQuestionSyncService neo4jSyncService;

    @Autowired
    private AnswerNormalizationService answerNormalizationService;

    /**
     * 🆕 启动时检查 Neo4j 同步服务是否可用
     */
    public void checkNeo4jSync() {
        if (neo4jSyncService == null) {
            log.warn("⚠️⚠️⚠️ Neo4j 同步服务未注入，题目将不会自动同步到 Neo4j！");
        } else {
            log.info("✅ Neo4j 同步服务已就绪，题目将自动同步到 Neo4j");
        }
    }

    /**
     * 分页查询题目列表
     */
    public List<QuestionVO> getQuestionList(
            String grade,
            String subjectType,
            String knowledgePoint,
            Integer difficultyLevel,
            String questionType,
            Boolean isTemplate,
            String source,
            String keyword,
            String createdStartTime,
            String createdEndTime,
            Integer pageNum,
            Integer pageSize
    ) {
        // 构建查询条件
        Map<String, Object> params = new HashMap<>();
        params.put("grade", grade);
        params.put("subjectType", subjectType);
        params.put("knowledgePoint", knowledgePoint);
        params.put("difficultyLevel", difficultyLevel);
        params.put("questionType", questionType);
        params.put("isTemplate", isTemplate);
        params.put("source", source);
        params.put("keyword", keyword);
        params.put("createdStartTime", createdStartTime);
        params.put("createdEndTime", createdEndTime);
        params.put("offset", (pageNum - 1) * pageSize);
        params.put("limit", pageSize);

        List<Question> questions = questionMapper.selectByParams(params);

        return questions.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
    }

    /**
     * 获取题目总数
     */
    public long getQuestionCount(
            String grade,
            String subjectType,
            String knowledgePoint,
            Integer difficultyLevel,
            String questionType,
            Boolean isTemplate,
            String source,
            String keyword,
            String createdStartTime,
            String createdEndTime
    ) {
        // 构建查询条件（不包含分页参数）
        Map<String, Object> params = new HashMap<>();
        params.put("grade", grade);
        params.put("subjectType", subjectType);
        params.put("knowledgePoint", knowledgePoint);
        params.put("difficultyLevel", difficultyLevel);
        params.put("questionType", questionType);
        params.put("isTemplate", isTemplate);
        params.put("source", source);
        params.put("keyword", keyword);
        params.put("createdStartTime", createdStartTime);
        params.put("createdEndTime", createdEndTime);

        return questionMapper.countByParams(params);
    }

    /**
     * 使用 LambdaQueryWrapper 查询题目数量
     * 支持灵活的查询条件组合
     */
    public long getQuestionCount(LambdaQueryWrapper<Question> queryWrapper) {
        return questionMapper.selectCount(queryWrapper);
    }

    /**
     * 获取题目详情
     */
    public QuestionVO getQuestionById(String id) {
        Question question = questionMapper.selectById(id);
        if (question == null) {
            throw new BusinessException("题目不存在");
        }
        return convertToVO(question);
    }

    /**
     * 新增题目
     */
    @Transactional(rollbackFor = Exception.class)
    public String addQuestion(QuestionDTO dto) {
        Question question = new Question();
        BeanUtils.copyProperties(dto, question);

        // 选项转 JSON
        if (dto.getOptions() != null && !dto.getOptions().isEmpty()) {
            question.setOptions(JSONUtil.toJsonStr(dto.getOptions()));
        }

        question.setIsAiGenerated(false);
        question.setIsTemplate(dto.getIsTemplate() != null && dto.getIsTemplate());
        
        // ⭐ 设置创建时间和更新时间
        LocalDateTime now = LocalDateTime.now();
        question.setCreatedTime(now);
        question.setUpdatedTime(now);
        String questionSource = dto.getSource() != null ? dto.getSource() : "人工录入";
        question.setSource(questionSource);
        question.setIsActive(true);
        question.setUseCount(0);

        boolean isManualEntry = "人工录入".equals(questionSource);

        // ⭐ AI 预估答题时长：仅在题库录入/AI 生成等自动流程中启用
        if (!isManualEntry) {
            try {
                if (durationService != null) {
                    Integer estimatedDuration = durationService.estimateQuestionDuration(question);
                    question.setEstimatedDuration(estimatedDuration);
                    question.setActualDuration(estimatedDuration); // 初始值=预估值
                    question.setDurationSampleCount(0);
                    question.setDurationSum(0L);
                    log.debug("✅ AI 预估题目用时: {}秒", estimatedDuration);
                }
            } catch (Exception e) {
                log.warn("⚠️ AI 预估时长失败，跳过: {}", e.getMessage());
                // 失败也不影响题目保存
            }
        } else if (dto.getEstimatedDuration() != null) {
            // 人工录题：沿用人工填写的时间
            question.setActualDuration(dto.getEstimatedDuration());
        }

        // MyBatis-Plus will auto-generate UUID for ID

        questionMapper.insert(question);
        log.info("✅ 题目已保存到 PostgreSQL: id={}", question.getId());

        // ⭐ 保存知识点-题型关联关系（支持多个知识点，不同教材版本）
        if (dto.getKnowledgePointTypes() != null && !dto.getKnowledgePointTypes().isEmpty()) {
            for (QuestionDTO.KnowledgePointTypePair pair : dto.getKnowledgePointTypes()) {
                QuestionKnowledgePointType relation = new QuestionKnowledgePointType();
                relation.setQuestionId(question.getId());
                relation.setKnowledgePointId(pair.getKnowledgePointId());
                relation.setQuestionTypeId(pair.getQuestionTypeId());
                relation.setCreatedTime(LocalDateTime.now());
                questionKnowledgePointTypeMapper.insert(relation);
            }
            log.info("✅ 已保存 {} 个知识点-题型关联: questionId={}", dto.getKnowledgePointTypes().size(), question.getId());
        } else if (dto.getQuestionTypeId() != null && !dto.getQuestionTypeId().isBlank()) {
            // ⚠️ 兼容旧逻辑：如果只提供了单个 questionTypeId，需要根据知识点名称查找知识点ID
            // 这里暂时记录警告，建议前端使用新的 knowledgePointTypes 字段
            log.warn("⚠️ 使用了已废弃的 questionTypeId 字段，建议使用 knowledgePointTypes: questionId={}", question.getId());
        }

        // 🆕 自动同步到 Neo4j（严格模式：同步或建边失败将直接抛出业务异常）
        if (neo4jSyncService != null) {
            neo4jSyncService.syncQuestionToNeo4j(question.getId());
            log.info("✅ 题目已同步到 Neo4j: id={}", question.getId());

            // ⭐ 建立题型关系（新迁移方案）
            if (dto.getKnowledgePointTypes() != null && !dto.getKnowledgePointTypes().isEmpty()) {
                for (QuestionDTO.KnowledgePointTypePair pair : dto.getKnowledgePointTypes()) {
                    neo4jSyncService.linkQuestionToType(question.getId(), pair.getQuestionTypeId());
                }
            } else if (dto.getQuestionTypeId() != null && !dto.getQuestionTypeId().isBlank()) {
                // 兼容旧逻辑：仅有 questionTypeId 时，尝试建立单一题型关系
                log.warn("⚠️ 使用了已废弃的 questionTypeId 字段建立题型关系，建议使用 knowledgePointTypes: questionId={}", question.getId());
                neo4jSyncService.linkQuestionToType(question.getId(), dto.getQuestionTypeId());
            } else {
                log.warn("⚠️ 新增题目未配置知识点题型关系: questionId={}", question.getId());
            }
        } else {
            log.warn("⚠️ Neo4j 同步服务未启用，题目未同步到图数据库: id={}", question.getId());
        }
        
        // ⭐ 返回题目 ID（重要！）
        return question.getId();
    }

    /**
     * 编辑题目
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateQuestion(String id, QuestionDTO dto) {
        Question existing = questionMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("题目不存在");
        }

        Question question = new Question();
        BeanUtils.copyProperties(dto, question);
        question.setId(id);

        // 选项转 JSON
        if (dto.getOptions() != null && !dto.getOptions().isEmpty()) {
            question.setOptions(JSONUtil.toJsonStr(dto.getOptions()));
        }

        // updatedTime 由 MyBatis-Plus 自动填充

        questionMapper.updateById(question);
        log.info("✅ 题目已更新到 PostgreSQL: id={}", id);

        // ⭐ 更新知识点-题型关联关系（先删除旧的，再插入新的）
        questionKnowledgePointTypeMapper.deleteByQuestionId(id);
        if (dto.getKnowledgePointTypes() != null && !dto.getKnowledgePointTypes().isEmpty()) {
            for (QuestionDTO.KnowledgePointTypePair pair : dto.getKnowledgePointTypes()) {
                QuestionKnowledgePointType relation = new QuestionKnowledgePointType();
                relation.setQuestionId(id);
                relation.setKnowledgePointId(pair.getKnowledgePointId());
                relation.setQuestionTypeId(pair.getQuestionTypeId());
                relation.setCreatedTime(LocalDateTime.now());
                questionKnowledgePointTypeMapper.insert(relation);
            }
            log.info("✅ 已更新 {} 个知识点-题型关联: questionId={}", dto.getKnowledgePointTypes().size(), id);
        }

        // 🆕 自动同步到 Neo4j（严格模式）
        if (neo4jSyncService != null) {
            neo4jSyncService.syncQuestionToNeo4j(id);
            log.info("✅ 题目已同步到 Neo4j: id={}", id);

            // ⭐ 更新题型关系（新迁移方案）
            if (dto.getKnowledgePointTypes() != null && !dto.getKnowledgePointTypes().isEmpty()) {
                for (QuestionDTO.KnowledgePointTypePair pair : dto.getKnowledgePointTypes()) {
                    neo4jSyncService.linkQuestionToType(id, pair.getQuestionTypeId());
                }
            } else if (dto.getQuestionTypeId() != null && !dto.getQuestionTypeId().isBlank()) {
                log.warn("⚠️ 使用了已废弃的 questionTypeId 字段建立题型关系，建议使用 knowledgePointTypes: questionId={}", id);
                neo4jSyncService.linkQuestionToType(id, dto.getQuestionTypeId());
            } else {
                log.warn("⚠️ 更新题目时未提供题型ID，题型关系未更新: questionId={}", id);
            }
        } else {
            log.warn("⚠️ Neo4j 同步服务未启用，题目未同步到图数据库: id={}", id);
        }
    }

    /**
     * 删除题目
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteQuestion(String id) {
        Question question = questionMapper.selectById(id);
        if (question == null) {
            throw new BusinessException("题目不存在");
        }

        questionMapper.deleteById(id);
        log.info("✅ 题目已从 PostgreSQL 删除: id={}", id);

        // 🆕 自动从 Neo4j 删除
        try {
            if (neo4jSyncService != null) {
                neo4jSyncService.deleteQuestionFromNeo4j(id);
                log.info("✅ 题目已从 Neo4j 删除: id={}", id);
            }
        } catch (Exception e) {
            log.error("❌ 从 Neo4j 删除失败: id={}, error={}", id, e.getMessage());
            // 不抛出异常
        }
    }

    /**
     * 批量删除
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteQuestions(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BusinessException("删除列表不能为空");
        }

        // 从 PostgreSQL 删除
        for (String id : ids) {
            questionMapper.deleteById(id);
        }
        log.info("✅ 批量删除题目成功（PostgreSQL）: count={}", ids.size());

        // 🆕 从 Neo4j 删除
        int neo4jDeletedCount = 0;
        for (String id : ids) {
            try {
                if (neo4jSyncService != null) {
                    neo4jSyncService.deleteQuestionFromNeo4j(id);
                    neo4jDeletedCount++;
                }
            } catch (Exception e) {
                log.error("❌ 从 Neo4j 删除题目失败: id={}, error={}", id, e.getMessage());
                // 不抛出异常，继续删除其他题目
            }
        }
        log.info("✅ 批量删除题目成功（Neo4j）: count={}/{}", neo4jDeletedCount, ids.size());
        
        // 检查题目表是否为空，如果为空则重置ID序列
        long remainingCount = questionMapper.selectCount(
            new LambdaQueryWrapper<Question>()        );
        
        if (remainingCount == 0) {
            log.info("题目表已清空，重置ID序列为1");
            // resetQuestionIdSequence(); // Removed as UUID doesn't require sequence reset
        }
    }

    /**
     * 题目去重（基于内容、学科、知识点、年级）
     */
    @Transactional(rollbackFor = Exception.class)
    public int deduplicateQuestions() {
        log.info("========== 开始题目去重 ==========");
        
        try {
            // 查找所有题目（只选择必要的字段，避免加载 options 等复杂字段）
            log.info("步骤1: 查询所有未删除的题目");
            List<Question> allQuestions = questionMapper.selectList(
                new LambdaQueryWrapper<Question>()
                    .select(Question::getId, 
                            Question::getQuestionContent, 
                            Question::getSubjectType,
                            Question::getKnowledgePoint,
                            Question::getGrade,
                            Question::getCreatedTime)
                    .orderByAsc(Question::getCreatedTime)
            );
            
            log.info("步骤2: 查询到 {} 道题目", allQuestions.size());

            // 按 "标准化后的题目内容 + 学科 + 知识点 + 年级" 分组
            Map<String, List<Question>> duplicateGroups = new HashMap<>();
            
            log.info("步骤3: 开始分组检测重复（使用智能标准化匹配）");
            for (Question question : allQuestions) {
                // 标准化题目内容（去除格式差异）
                String normalizedContent = normalizeQuestionContent(question.getQuestionContent());
                
                String key = String.format("%s|%s|%s|%s", 
                    normalizedContent,  // 使用标准化后的内容
                    question.getSubjectType(),
                    question.getKnowledgePoint(),
                    question.getGrade() != null ? question.getGrade() : "NULL"
                );
                
                duplicateGroups.computeIfAbsent(key, k -> new ArrayList<>()).add(question);
            }

            log.info("步骤4: 分组完成，共 {} 个分组", duplicateGroups.size());
            
            // 统计重复组
            int duplicateGroupCount = 0;
            for (List<Question> group : duplicateGroups.values()) {
                if (group.size() > 1) {
                    duplicateGroupCount++;
                }
            }
            log.info("步骤5: 发现 {} 个重复组", duplicateGroupCount);

            // 删除重复的题目（保留最早创建的）
            int deletedCount = 0;
            for (Map.Entry<String, List<Question>> entry : duplicateGroups.entrySet()) {
                List<Question> group = entry.getValue();
                if (group.size() > 1) {
                    Question kept = group.get(0);
                    log.info("发现重复组（共{}道题）：", group.size());
                    log.info("  【保留】ID={}, 内容: {}", 
                            kept.getId(),
                            kept.getQuestionContent().substring(0, Math.min(50, kept.getQuestionContent().length())));
                    
                    // 保留第一个（最早创建的），删除其他的
                    for (int i = 1; i < group.size(); i++) {
                        Question toDelete = group.get(i);
                        log.info("  【删除】ID={}, 内容: {}", 
                                toDelete.getId(),
                                toDelete.getQuestionContent().substring(0, Math.min(50, toDelete.getQuestionContent().length())));
                        
                        // 显示差异（如果有）
                        if (!kept.getQuestionContent().equals(toDelete.getQuestionContent())) {
                            log.info("    差异: 格式不同但内容相同（已智能识别）");
                        }
                        
                        questionMapper.deleteById(toDelete.getId());
                        deletedCount++;
                    }
                    log.info("");  // 空行，方便阅读
                }
            }

            log.info("========== 题目去重完成！共删除 {} 道重复题目 ==========", deletedCount);
            return deletedCount;
            
        } catch (Exception e) {
            log.error("========== 题目去重失败 ==========", e);
            throw e;
        }
    }

    /**
     * 标准化题目内容（用于去重比较）
     * - 去除所有空白字符（空格、制表符、换行符等）
     * - 全角标点转半角
     * - 统一小写（数字和字母）
     */
    private String normalizeQuestionContent(String content) {
        if (content == null || content.isEmpty()) {
            return "";
        }
        
        String normalized = content;
        
        // 1. 去除所有空白字符（包括中文空格 \u3000）
        normalized = normalized.replaceAll("[\\s\\u3000]+", "");
        
        // 2. 全角字符转半角（常见标点符号）
        normalized = normalized.replace("（", "(")
                               .replace("）", ")")
                               .replace("【", "[")
                               .replace("】", "]")
                               .replace("《", "<")
                               .replace("》", ">")
                               .replace("，", ",")
                               .replace("。", ".")
                               .replace("；", ";")
                               .replace("：", ":")
                               .replace("？", "?")
                               .replace("！", "!")
                               .replace("、", ",")
                               .replace("\u201C", "\"")  // 左双引号 "
                               .replace("\u201D", "\"")  // 右双引号 "
                               .replace("\u2018", "'")   // 左单引号 '
                               .replace("\u2019", "'");  // 右单引号 '
        
        // 3. 转小写（方便比较英文题目）
        normalized = normalized.toLowerCase();
        
        return normalized;
    }


    /**
     * 上传题目图片
     * @param file 图片文件
     * @return 图片访问 URL
     */
    public String uploadQuestionImage(MultipartFile file) throws IOException {
        // 1. 验证文件
        validateImageFile(file);
        
        // 2. 生成文件名和路径
        String dateDir = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String filename = generateImageFilename(file.getOriginalFilename());
        String relativePath = "questions/images/" + dateDir;
        
        // 3. 创建目录
        String fullDir = uploadBasePath + File.separator + relativePath;
        File dir = new File(fullDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        
        // 4. 保存文件
        String filePath = fullDir + File.separator + filename;
        file.transferTo(new File(filePath));
        
        // 5. 返回访问 URL（与导入题目的格式一致）
        String imageUrl = "/uploads/" + relativePath + "/" + filename;
        
        log.info("✅ 图片上传成功: {} → {}", file.getOriginalFilename(), imageUrl);
        
        return imageUrl;
    }
    
    /**
     * 删除题目图片
     * @param imageUrl 图片 URL（如 /uploads/questions/images/20251105/xxx.jpg）
     */
    public void deleteQuestionImage(String imageUrl) throws IOException {
        if (imageUrl == null || imageUrl.trim().isEmpty()) {
            throw new BusinessException("图片 URL 不能为空");
        }
        
        // 1. 从 URL 中提取文件路径
        // imageUrl 格式: /uploads/questions/images/20251105/xxx.jpg
        String relativePath = imageUrl.replace("/uploads/", "");
        String filePath = uploadBasePath + File.separator + relativePath;
        
        // 2. 删除文件
        Path path = Paths.get(filePath);
        if (Files.exists(path)) {
            Files.delete(path);
            log.info("✅ 图片删除成功: {}", imageUrl);
        } else {
            log.warn("⚠️ 图片文件不存在: {}", filePath);
        }
    }
    
    /**
     * 验证图片文件
     */
    private void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("图片文件不能为空");
        }
        
        // 验证文件大小（10MB）
        long maxSize = 10 * 1024 * 1024;
        if (file.getSize() > maxSize) {
            throw new BusinessException("图片大小不能超过 10MB");
        }
        
        // 验证文件格式
        String filename = file.getOriginalFilename();
        if (filename == null) {
            throw new BusinessException("文件名不能为空");
        }
        
        String extension = filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
        if (!extension.equals("jpg") && !extension.equals("jpeg") && !extension.equals("png")) {
            throw new BusinessException("只支持 JPG 和 PNG 格式的图片");
        }
    }
    
    /**
     * 生成图片文件名（使用 SHA-256 哈希，与导入题目一致）
     */
    private String generateImageFilename(String originalFilename) {
        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        String timestamp = String.valueOf(System.currentTimeMillis());
        String random = UUID.randomUUID().toString().replace("-", "");
        
        // 生成唯一文件名（使用时间戳 + UUID）
        return timestamp + "_" + random + extension;
    }
    
    /**
     * 获取知识点列表
     */
    public List<String> getKnowledgePoints(String subjectType) {
        return questionMapper.selectDistinctKnowledgePoints(subjectType);
    }

    /**
     * 根据知识点 ID 查询题目
     */
    public List<QuestionVO> getQuestionsByKnowledgePointId(String knowledgePointId) {
        // ⭐ 根据知识点ID查询该知识点的题目
        // 直接从Neo4j获取知识点名称（闯关模式使用Neo4j知识点ID）
        try {
            var neo4jKp = kpRepository.findById(knowledgePointId);
            if (neo4jKp.isEmpty()) {
                log.warn("知识点ID '{}' 在Neo4j中不存在", knowledgePointId);
                return new ArrayList<>();
            }

            String knowledgePointName = neo4jKp.get().getName();
            log.info("知识点ID '{}' 对应名称: '{}'", knowledgePointId, knowledgePointName);

            // 然后根据知识点名称查询题目
            LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Question::getKnowledgePoint, knowledgePointName)
                   .eq(Question::getIsActive, true)
                   .orderByDesc(Question::getCreatedTime);

            List<Question> questions = questionMapper.selectList(wrapper);

            log.info("根据知识点ID '{}' (名称: '{}') 查询题目: 找到 {} 道", knowledgePointId, knowledgePointName, questions.size());

            return questions.stream()
                    .map(this::convertToVO)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("查询知识点题目失败: knowledgePointId={}, error={}", knowledgePointId, e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    /**
     * 获取统计信息
     */
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();

        // 总题数
        stats.put("totalCount", questionMapper.countTotal());

        // 按学科统计
        stats.put("bySubject", questionMapper.countBySubject());

        // 按难度统计
        stats.put("byDifficulty", questionMapper.countByDifficulty());

        // 按来源统计
        stats.put("bySource", questionMapper.countBySource());

        // 按年级统计
        stats.put("byGrade", questionMapper.countByGrade());

        // 模板题数量
        stats.put("templateCount", questionMapper.countTemplates());

        return stats;
    }

    /**
     * 按年级和知识点统计（用于统计分析页面）
     */
    public List<Map<String, Object>> getDetailedStatistics(String grade, String subjectType) {
        return questionMapper.countByGradeAndKnowledge(grade, subjectType);
    }

    /**
     * 转换为 VO
     */
    private QuestionVO convertToVO(Question question) {
        QuestionVO vo = new QuestionVO();
        BeanUtils.copyProperties(question, vo);

        // 🆕 显式设置时长字段（确保复制成功）
        vo.setEstimatedDuration(question.getEstimatedDuration());
        vo.setActualDuration(question.getActualDuration());

        // 解析选项 JSON
        if (question.getOptions() != null && !question.getOptions().trim().isEmpty()) {
            try {
                String optionsStr = question.getOptions().trim();
                
                // 处理双重转义的 JSON：外层有引号 "[...]" 
                if (optionsStr.startsWith("\"") && optionsStr.endsWith("\"")) {
                    // 去掉外层引号并解转义
                    optionsStr = optionsStr.substring(1, optionsStr.length() - 1);
                    optionsStr = optionsStr.replace("\\\"", "\"");
                }
                
                // 检查是否以 [ 开头（有效的 JSON 数组）
                if (optionsStr.startsWith("[")) {
                    vo.setOptions(JSONUtil.toList(optionsStr, String.class));
                } else {
                    log.warn("题目 ID={} 的选项不是有效的 JSON 数组: {}", question.getId(), optionsStr);
                    vo.setOptions(new ArrayList<>());
                }
            } catch (Exception e) {
                log.error("解析题目 ID={} 的选项失败: {}", question.getId(), e.getMessage());
                vo.setOptions(new ArrayList<>());
            }
        } else {
            vo.setOptions(new ArrayList<>());
        }

        // ========== Neo4j 拉取知识点/题型信息（权威来源） ==========
        Optional<Neo4jQuestion> neo4jQuestionOpt = Optional.empty();
        try {
            neo4jQuestionOpt = neo4jQuestionRepository.findById(question.getId());
        } catch (Exception e) {
            log.warn("查询 Neo4j 题目失败: id={}, error={}", question.getId(), e.getMessage());
        }

        List<QuestionVO.KnowledgePointInfo> kpInfos = new ArrayList<>();
        List<QuestionVO.QuestionTypeInfo> qtInfos = new ArrayList<>();
        Map<String, String> kpNameMap = new HashMap<>();
        Map<String, String> qtNameMap = new HashMap<>();

        if (neo4jQuestionOpt.isPresent()) {
            Neo4jQuestion neo4jQuestion = neo4jQuestionOpt.get();
            if (neo4jQuestion.getQuestionTypes() != null) {
                for (KnowledgePointQuestionType qt : neo4jQuestion.getQuestionTypes()) {
                    // 题型信息
                    QuestionVO.QuestionTypeInfo qtInfo = new QuestionVO.QuestionTypeInfo();
                    qtInfo.setId(qt.getId());
                    qtInfo.setTypeCode(qt.getTypeCode());
                    qtInfo.setDisplayName(qt.getDisplayName());
                    qtInfo.setEvaluationStars(qt.getEvaluationStars());
                    qtInfo.setQuestionCount(qt.getQuestionCount());
                    if (qt.getKnowledgePoint() != null) {
                        qtInfo.setKnowledgePointId(qt.getKnowledgePoint().getId());
                        qtInfo.setKnowledgePointName(qt.getKnowledgePoint().getName());
                    }
                    qtInfos.add(qtInfo);
                    qtNameMap.put(qt.getId(), qt.getDisplayName());

                    // 知识点信息（通过题型获取归属知识点）
                    Neo4jKnowledgePoint kp = qt.getKnowledgePoint();
                    if (kp != null) {
                        QuestionVO.KnowledgePointInfo kpInfo = new QuestionVO.KnowledgePointInfo();
                        kpInfo.setId(kp.getId());
                        kpInfo.setName(kp.getName());
                        kpInfo.setIsPrimary(true);
                        kpInfo.setWeight(1.0);
                        kpInfo.setDescription(qt.getDescription());
                        kpInfos.add(kpInfo);
                        kpNameMap.put(kp.getId(), kp.getName());
                    }
                }
            }
        }
        vo.setQuestionTypes(qtInfos);
        vo.setKnowledgePoints(kpInfos);

        // ⭐ 填充知识点-题型关联关系（来自 PG 关系表，但名称来自 Neo4j）
        List<QuestionVO.KnowledgePointTypePair> pairs = new ArrayList<>();
        Set<String> kpIdsForChapter = new HashSet<>();
        try {
            List<QuestionKnowledgePointType> relations = questionKnowledgePointTypeMapper.selectByQuestionId(question.getId());
            if (relations != null && !relations.isEmpty()) {
                for (QuestionKnowledgePointType relation : relations) {
                    QuestionVO.KnowledgePointTypePair pair = new QuestionVO.KnowledgePointTypePair();
                    pair.setKnowledgePointId(relation.getKnowledgePointId());
                    pair.setQuestionTypeId(relation.getQuestionTypeId());
                    pair.setKnowledgePointName(kpNameMap.getOrDefault(relation.getKnowledgePointId(), null));
                    pair.setQuestionTypeName(qtNameMap.getOrDefault(relation.getQuestionTypeId(), null));
                    pairs.add(pair);
                    if (relation.getKnowledgePointId() != null) {
                        kpIdsForChapter.add(relation.getKnowledgePointId());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("查询知识点-题型关联失败: questionId={}, error={}", question.getId(), e.getMessage());
        }
        vo.setKnowledgePointTypes(pairs);

        // ⭐ 章节信息：用章节-知识点关联表 + PG 章节表（名称来源 PG）
        if (kpIdsForChapter.isEmpty() && !kpInfos.isEmpty()) {
            // 若关系表无数据，退化为使用图查询到的知识点 ID
            kpInfos.stream().map(QuestionVO.KnowledgePointInfo::getId).forEach(kpIdsForChapter::add);
        }
        if (!kpIdsForChapter.isEmpty()) {
            try {
                String kpId = kpIdsForChapter.iterator().next();
                List<Chapter> chapters = chapterKnowledgePointMapper.selectChaptersByKnowledgePointId(kpId);
                if (chapters != null && !chapters.isEmpty()) {
                    Chapter c = chapters.get(0);
                    vo.setChapter(c.getName());
                    vo.setUnit(c.getChapterName());
                    if (vo.getSemester() == null) {
                        vo.setSemester(c.getSemester());
                    }
                    if (vo.getGrade() == null) {
                        vo.setGrade(c.getGrade());
                    }
                }
            } catch (Exception e) {
                log.warn("查询章节信息失败: kpIds={}, error={}", kpIdsForChapter, e.getMessage());
            }
        }

        return vo;
    }

    /**
     * AI 智能出题
     */
    @Transactional(rollbackFor = Exception.class)
    public AiGenerateResult aiGenerate(AiGenerateRequest request) {
        log.info("========== 开始 AI 智能出题 ==========");
        log.info("参数: grade={}, subject={}, knowledge={}, difficulty={}, count={}", 
                request.getGrade(), request.getSubjectType(), request.getKnowledgePoint(), 
                Arrays.toString(request.getDifficultyRange()), request.getCount());

        AiGenerateResult result = new AiGenerateResult();
        result.setQuestionIds(new ArrayList<>());
        result.setErrors(new ArrayList<>());
        
        try {
            // 1. 获取示例题目
            List<Question> sampleQuestions = new ArrayList<>();
            if (request.getSampleQuestionIds() != null && !request.getSampleQuestionIds().isEmpty()) {
                sampleQuestions = questionMapper.selectBatchIds(request.getSampleQuestionIds());
                log.info("加载了 {} 道示例题目", sampleQuestions.size());
            }
            
            if (sampleQuestions.isEmpty()) {
                throw new BusinessException("请至少选择一道示例题目");
            }
            
            // 2. 构建 AI Prompt
            String prompt = buildAiGeneratePrompt(sampleQuestions, request);
            log.info("Prompt 构建完成，长度: {} 字符", prompt.length());
            log.debug("Prompt 内容:\n{}", prompt);
            
            // 3. 调用 AI 生成
            log.info("调用 AI 服务生成题目...");
            String aiResponse = aiService.chat(prompt);
            result.setAiResponse(aiResponse);
            log.info("AI 响应长度: {} 字符", aiResponse.length());
            log.debug("AI 响应:\n{}", aiResponse);
            
            // 4. 解析 AI 返回的题目
            List<Question> generatedQuestions = parseAiGeneratedQuestions(aiResponse, request);
            log.info("成功解析 {} 道题目", generatedQuestions.size());
            
            // 5. 保存到数据库
            int successCount = 0;
            int failedCount = 0;
            
            for (Question question : generatedQuestions) {
                try {
                    // 设置题目属性
                    question.setGrade(request.getGrade());
                    question.setSubjectType(request.getSubjectType());
                    
                    // 知识点：如果用户指定了，使用用户的；否则使用 AI 识别的
                    if (request.getKnowledgePoint() != null && !request.getKnowledgePoint().isEmpty()) {
                        question.setKnowledgePoint(request.getKnowledgePoint());
                    }
                    // 如果 AI 也没有识别出知识点，使用第一个示例题目的知识点
                    if (question.getKnowledgePoint() == null || question.getKnowledgePoint().isEmpty()) {
                        if (!sampleQuestions.isEmpty()) {
                            question.setKnowledgePoint(sampleQuestions.get(0).getKnowledgePoint());
                        }
                    }
                    
                    question.setSource("AI生成");
                    question.setIsAiGenerated(true);
                    question.setAiPrompt(truncatePrompt(prompt)); // 保存提示词（截断）
                    question.setIsTemplate(false); // AI 生成的不是模板题
                    question.setIsActive(true);
                    question.setUseCount(0);
                    question.setCorrectRate(0.0);
                    
                    questionMapper.insert(question);
                    result.getQuestionIds().add(question.getId());
                    successCount++;
                    
                    log.info("保存题目成功: id={}, content={}", question.getId(), 
                            question.getQuestionContent().substring(0, Math.min(50, question.getQuestionContent().length())));
                    
                } catch (Exception e) {
                    failedCount++;
                    String error = String.format("保存题目失败: %s", e.getMessage());
                    result.getErrors().add(error);
                    log.error(error, e);
                }
            }
            
            result.setSuccessCount(successCount);
            result.setFailedCount(failedCount);
            
            log.info("========== AI 出题完成：成功 {} 道，失败 {} 道 ==========", successCount, failedCount);
            
            return result;
            
        } catch (Exception e) {
            log.error("========== AI 出题失败 ==========", e);
            throw new BusinessException("AI 出题失败: " + e.getMessage());
        }
    }
    
    /**
     * 构建 AI 生成题目的 Prompt
     */
    private String buildAiGeneratePrompt(List<Question> samples, AiGenerateRequest request) {
        StringBuilder prompt = new StringBuilder();
        
        prompt.append("你是一位经验丰富的教师，请根据以下示例题目，生成新的题目。\n\n");
        
        prompt.append("**要求：**\n");
        prompt.append("- 年级：").append(request.getGrade()).append("\n");
        prompt.append("- 学科：").append(request.getSubjectType()).append("\n");
        
        // 知识点：如果用户指定了，严格要求；否则让 AI 自己决定
        if (request.getKnowledgePoint() != null && !request.getKnowledgePoint().isEmpty()) {
            prompt.append("- 知识点：**严格要求为** ").append(request.getKnowledgePoint()).append("\n");
        } else {
            prompt.append("- 知识点：根据示例题目**自动识别**，可以是示例中的知识点或相关知识点\n");
        }
        
        prompt.append("- 难度范围：").append(request.getDifficultyRange()[0])
              .append(" 到 ").append(request.getDifficultyRange()[1])
              .append("（1最简单，5最难）\n");
        prompt.append("- 生成数量：").append(request.getCount()).append(" 道\n");
        
        // 题型要求
        if (request.getQuestionTypes() != null && !request.getQuestionTypes().isEmpty()) {
            prompt.append("- 题型：").append(String.join("、", request.getQuestionTypes()))
                  .append("（请在这些题型中生成，题型可以混合）\n");
        } else {
            prompt.append("- 题型：不限（可以是选择题、填空题或解答题）\n");
        }
        
        prompt.append("\n");
        
        prompt.append("**示例题目：**\n");
        for (int i = 0; i < samples.size(); i++) {
            Question q = samples.get(i);
            prompt.append(i + 1).append(". ").append(q.getQuestionContent()).append("\n");
            
            if (q.getOptions() != null && !q.getOptions().isEmpty()) {
                prompt.append("   选项：").append(q.getOptions()).append("\n");
            }
            
            prompt.append("   答案：").append(q.getCorrectAnswer()).append("\n");
            
            if (q.getAnswerAnalysis() != null && !q.getAnswerAnalysis().isEmpty()) {
                prompt.append("   解析：").append(q.getAnswerAnalysis()).append("\n");
            }
            
            prompt.append("   题型：").append(q.getQuestionType())
                  .append("，难度：").append(q.getDifficultyLevel()).append("\n\n");
        }
        
        prompt.append("**输出要求：**\n");
        prompt.append("1. 严格参考示例题目的风格、难度、题型\n");
        prompt.append("2. 题目内容要新颖，不能与示例题目重复\n");
        prompt.append("3. 确保答案准确，解析详细\n");
        prompt.append("4. 难度要在指定范围内均匀分布\n");
        prompt.append("5. **必须为每道题目标注 knowledgePoint 字段**（如果用户未指定，根据题目内容自动识别）\n");
        prompt.append("6. 只输出 JSON 数组，不要有其他说明文字\n\n");
        
        prompt.append("**输出格式（JSON 数组）：**\n");
        prompt.append("```json\n");
        prompt.append("[\n");
        prompt.append("  {\n");
        prompt.append("    \"questionType\": \"选择题\",\n");
        prompt.append("    \"questionContent\": \"题目内容\",\n");
        prompt.append("    \"options\": [\"A. 选项1\", \"B. 选项2\", \"C. 选项3\", \"D. 选项4\"],\n");
        prompt.append("    \"correctAnswer\": \"A\",\n");
        prompt.append("    \"difficultyLevel\": 3,\n");
        prompt.append("    \"knowledgePoint\": \"知识点名称\",\n");
        prompt.append("    \"answerAnalysis\": \"解析说明\"\n");
        prompt.append("  }\n");
        prompt.append("]\n");
        prompt.append("```\n");
        
        return prompt.toString();
    }
    
    /**
     * 解析 AI 生成的题目
     */
    private List<Question> parseAiGeneratedQuestions(String aiResponse, AiGenerateRequest request) {
        List<Question> questions = new ArrayList<>();
        
        try {
            // 提取 JSON 内容（去除代码块标记）
            String jsonContent = aiResponse.trim();
            if (jsonContent.contains("```json")) {
                log.info("检测到 JSON 代码块标记，提取内容");
                jsonContent = jsonContent.substring(jsonContent.indexOf("```json") + 7);
                jsonContent = jsonContent.substring(0, jsonContent.indexOf("```"));
            } else if (jsonContent.contains("```")) {
                log.info("检测到普通代码块标记，提取内容");
                jsonContent = jsonContent.substring(jsonContent.indexOf("```") + 3);
                jsonContent = jsonContent.substring(0, jsonContent.lastIndexOf("```"));
            }
            jsonContent = jsonContent.trim();
            
            log.info("提取后的 JSON 内容长度: {} 字符", jsonContent.length());
            
            // 解析 JSON 数组
            JSONArray jsonArray = JSONUtil.parseArray(jsonContent);
            log.info("成功解析 JSON，共 {} 道题目", jsonArray.size());
            
            for (int i = 0; i < jsonArray.size(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                
                Question question = new Question();
                question.setQuestionType(obj.getStr("questionType"));
                question.setQuestionContent(obj.getStr("questionContent"));
                question.setCorrectAnswer(obj.getStr("correctAnswer"));
                question.setAnswerAnalysis(obj.getStr("answerAnalysis"));
                question.setDifficultyLevel(obj.getInt("difficultyLevel"));
                
                // AI 识别的知识点
                if (obj.containsKey("knowledgePoint") && obj.get("knowledgePoint") != null) {
                    String knowledgePointName = obj.getStr("knowledgePoint");
                    question.setKnowledgePoint(knowledgePointName);
                    
                    // 尝试从知识点表中查找对应的 ID（已删除层级概念，简化为直接关联）
                    KnowledgePoint kp = findKnowledgePointByName(knowledgePointName, request.getSubjectType());
                    if (kp != null) {
                        // 直接关联知识点 ID（依赖关系由 Neo4j 管理）
                        log.info("成功关联知识点: {} -> {}", knowledgePointName, kp.getId());
                    } else {
                        log.warn("未找到知识点: {}", knowledgePointName);
                    }
                }
                
                // 处理选项
                if (obj.containsKey("options") && obj.get("options") != null) {
                    JSONArray optionsArray = obj.getJSONArray("options");
                    if (optionsArray != null && !optionsArray.isEmpty()) {
                        question.setOptions(optionsArray.toString());
                    }
                }
                
                questions.add(question);
            }
            
            log.info("成功解析 {} 道题目", questions.size());
            
        } catch (Exception e) {
            log.error("解析 AI 生成的题目失败", e);
            throw new BusinessException("解析题目失败: " + e.getMessage());
        }
        
        return questions;
    }
    
    /**
     * 根据名称查找知识点
     */
    private KnowledgePoint findKnowledgePointByName(String name, String subjectType) {
        try {
            LambdaQueryWrapper<KnowledgePoint> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(KnowledgePoint::getName, name);
            if (subjectType != null && !subjectType.isEmpty()) {
                wrapper.eq(KnowledgePoint::getSubjectType, subjectType);
            }
            List<KnowledgePoint> results = knowledgePointMapper.selectList(wrapper);
            
            if (results != null && !results.isEmpty()) {
                return results.get(0);
            }
        } catch (Exception e) {
            log.warn("查询知识点失败: {} - {}", name, e.getMessage());
        }
        return null;
    }
    
    /**
     * 截断提示词（最多保留 1000 字符）
     */
    private String truncatePrompt(String prompt) {
        if (prompt == null) {
            return null;
        }
        if (prompt.length() > 1000) {
            return prompt.substring(0, 1000) + "...";
        }
        return prompt;
    }

    /**
     * 初始化所有填空题的 fillBlankType 和 fillBlankMeta
     * 在应用启动时调用一次（手动调用）
     */
    public void initializeFillBlankMetadata() {
        try {
            log.info("========== 开始初始化填空题元数据 ==========");
            
            // 获取所有填空题
            List<Question> fillBlankQuestions = questionMapper.selectList(
                new QueryWrapper<Question>()
                    .eq("question_type", "填空题")
                    .isNull("fill_blank_type")  // 只处理还没有处理过的
            );
            
            log.info("找到 {} 道未初始化的填空题", fillBlankQuestions.size());
            
            int successCount = 0;
            int failCount = 0;
            
            for (Question question : fillBlankQuestions) {
                try {
                    // 1. 分析填空题类型
                    String fillBlankType = answerNormalizationService.analyzeFillBlankType(
                        question.getCorrectAnswer(),
                        question.getAnswerUnit()
                    );
                    
                    // 2. 生成填空题元数据
                    String fillBlankMeta = answerNormalizationService.generateFillBlankMeta(
                        fillBlankType,
                        question.getQuestionContent(),
                        question.getCorrectAnswer(),
                        question.getAnswerUnit()
                    );
                    
                    // 3. 更新数据库
                    question.setFillBlankType(fillBlankType);
                    question.setFillBlankMeta(fillBlankMeta);
                    questionMapper.updateById(question);
                    
                    successCount++;
                    
                    log.debug("✅ 初始化完成: id={}, type={}", question.getId(), fillBlankType);
                    
                } catch (Exception e) {
                    failCount++;
                    log.warn("❌ 初始化失败: id={}, error={}", question.getId(), e.getMessage());
                }
            }
            
            log.info("========== 填空题元数据初始化完成 ==========");
            log.info("成功: {}, 失败: {}", successCount, failCount);
            
        } catch (Exception e) {
            log.error("初始化填空题元数据异常", e);
        }
    }
}

