package com.business.integration.service;

import cn.hutool.core.util.IdUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.business.integration.entity.KnowledgePoint;
import com.business.integration.entity.KnowledgePointImportRecord;
import com.business.integration.entity.KnowledgePointImportTemp;
import com.business.integration.mapper.KnowledgePointImportRecordMapper;
import com.business.integration.mapper.KnowledgePointImportTempMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 知识点导入服务（带确认流程）
 * 
 * 功能：
 * 1. 上传文件 → MineRu转换 → AI解析 → 保存到临时表
 * 2. 用户确认后，再保存到 PostgreSQL 和 Neo4j
 * 
 * @author Business Integration Team
 * @since 2025-11-07
 */
@Service
@Slf4j
public class KnowledgePointImportWithConfirmService {

    @Autowired
    private KnowledgePointImportRecordMapper recordMapper;

    @Autowired
    private KnowledgePointImportTempMapper tempMapper;

    @Autowired
    private com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository neo4jKnowledgePointRepository;

    @Autowired
    private MarkdownConvertService markdownConvertService;

    @Autowired
    private AiService aiService;

    @Value("${file.upload.base-path:${user.home}/business-integration-uploads}")
    private String uploadBasePath;

    /**
     * 创建导入记录
     * 
     * @param file 上传的文件
     * @param subject 学科
     * @param grade 年级
     * @param semester 学期
     * @param edition 教材版本
     * @param importMode 导入模式（TEXTBOOK/SUMMARY）
     * @param aiProviderId AI提供商ID
     * @param aiModelId AI模型ID
     * @return 导入记录ID
     */
    @Transactional
    public Long createImportRecord(MultipartFile file, String subject, String grade,
                                  String semester, String edition, String importMode,
                                  String aiProviderId, String aiModelId) {
        try {
            // 1. 保存文件
            String savedFilePath = saveUploadedFile(file);
            
            // 2. 创建导入记录
            KnowledgePointImportRecord record = new KnowledgePointImportRecord();
            record.setFileName(file.getOriginalFilename());
            record.setFilePath(savedFilePath);
            record.setFileSize(file.getSize());
            record.setFileType(getFileExtension(file.getOriginalFilename()));
            record.setGrade(grade);
            record.setSubjectType(subject);
            record.setEdition(edition);
            record.setSemester(semester);
            record.setImportMode(importMode);
            record.setStatus("PENDING");
            record.setProgress(0);
            record.setAiProviderId(aiProviderId);
            record.setAiModelId(aiModelId);
            record.setTotalKnowledgePoints(0);
            record.setConfirmedPoints(0);
            record.setDeletedPoints(0);
            record.setTotalRelations(0);
            record.setCreatedTime(LocalDateTime.now());
            record.setUpdatedTime(LocalDateTime.now());
            
            recordMapper.insert(record);
            
            log.info("创建导入记录成功: recordId={}, file={}", record.getId(), file.getOriginalFilename());
            
            return record.getId();
            
        } catch (Exception e) {
            log.error("创建导入记录失败", e);
            throw new RuntimeException("创建导入记录失败: " + e.getMessage());
        }
    }

    /**
     * 开始异步解析（后台任务）
     * 
     * @param recordId 导入记录ID
     */
    @Transactional
    public void startAsyncAnalysis(Long recordId) {
        // 使用线程池异步执行，避免阻塞前端
        new Thread(() -> {
            try {
                startAnalysis(recordId);
            } catch (Exception e) {
                log.error("异步解析失败: recordId={}", recordId, e);
                markAsFailed(recordId, e.getMessage());
            }
        }).start();
    }

    /**
     * 开始解析（同步方法）
     * 
     * @param recordId 导入记录ID
     */
    @Transactional
    public void startAnalysis(Long recordId) {
        KnowledgePointImportRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new RuntimeException("导入记录不存在: " + recordId);
        }

        try {
            log.info("========== 开始解析知识点: recordId={} ==========", recordId);
            
            // 更新状态为处理中
            record.setStatus("PROCESSING");
            record.setProgress(10);
            record.setUpdatedTime(LocalDateTime.now());
            recordMapper.updateById(record);

            // 步骤1: MineRu 转换文件为 Markdown（30%）
            log.info("步骤1: MineRu 转换文件...");
            String markdown = convertFileToMarkdown(record);
            record.setMarkdownContent(markdown);
            record.setProgress(40);
            recordMapper.updateById(record);

            // 步骤2: AI 提取知识点（50%）
            log.info("步骤2: AI 提取知识点...");
            String extractResponse = callAiToExtractKnowledgePoints(record, markdown);
            record.setProgress(50);
            recordMapper.updateById(record);

            // 步骤3: 保存知识点到临时表（60%）
            log.info("步骤3: 保存知识点到临时表...");
            List<KnowledgePointImportTemp> tempKps = saveKnowledgePointsToTempTable(record, extractResponse);
            record.setTotalKnowledgePoints(tempKps.size());
            record.setProgress(60);
            recordMapper.updateById(record);

            // 步骤4: AI 分析依赖关系（80%）
            log.info("步骤4: AI 分析依赖关系...");
            String dependencyResponse = callAiToAnalyzeDependencies(record, tempKps);
            record.setAiResponse(extractResponse + "\n\n=== 依赖关系 ===\n" + dependencyResponse);
            record.setProgress(80);
            recordMapper.updateById(record);

            // 步骤5: 更新临时表的依赖关系（100%）
            log.info("步骤5: 更新依赖关系...");
            int relationCount = updateDependenciesToTempTable(tempKps, dependencyResponse);
            record.setTotalRelations(relationCount);
            record.setProgress(100);
            record.setStatus("PARSED");  // 解析成功，等待用户确认
            record.setUpdatedTime(LocalDateTime.now());
            recordMapper.updateById(record);

            log.info("========== 解析完成: recordId={}, knowledgePoints={}, relations={} ==========", 
                    recordId, tempKps.size(), relationCount);

        } catch (Exception e) {
            log.error("解析失败: recordId={}", recordId, e);
            markAsFailed(recordId, e.getMessage());
            throw new RuntimeException("解析失败: " + e.getMessage());
        }
    }

    /**
     * MineRu 转换文件为 Markdown
     */
    private String convertFileToMarkdown(KnowledgePointImportRecord record) {
        try {
            File file = new File(record.getFilePath());
            MarkdownConvertService.ConvertResult result = markdownConvertService.convertFileToMarkdown(file);
            
            if (result == null || result.getMarkdown() == null || result.getMarkdown().trim().isEmpty()) {
                throw new RuntimeException("MineRu 转换失败：返回内容为空");
            }
            
            String markdown = result.getMarkdown();
            log.info("MineRu 转换成功: {} 字符", markdown.length());
            return markdown;
            
        } catch (Exception e) {
            log.error("MineRu 转换失败", e);
            throw new RuntimeException("文件转换失败: " + e.getMessage());
        }
    }

    /**
     * 第一次 AI 调用：提取知识点（不含依赖关系）
     */
    private String callAiToExtractKnowledgePoints(KnowledgePointImportRecord record, String markdown) {
        try {
            String prompt = buildExtractPrompt(record, markdown);
            String response = aiService.chat(prompt);
            
            if (response == null || response.trim().isEmpty()) {
                throw new RuntimeException("AI 返回内容为空");
            }
            
            log.info("AI 提取知识点成功: {} 字符", response.length());
            return response;
            
        } catch (Exception e) {
            log.error("AI 提取知识点失败", e);
            throw new RuntimeException("AI 提取知识点失败: " + e.getMessage());
        }
    }

    /**
     * 第二次 AI 调用：分析依赖关系
     */
    private String callAiToAnalyzeDependencies(KnowledgePointImportRecord record, 
                                               List<KnowledgePointImportTemp> tempKps) {
        try {
            // 查询已有知识点
            List<KnowledgePoint> existingKps = getExistingKnowledgePoints(record);
            
            // 构建依赖分析 Prompt
            String prompt = buildDependencyPrompt(tempKps, existingKps, record);
            String response = aiService.chat(prompt);
            
            if (response == null || response.trim().isEmpty()) {
                throw new RuntimeException("AI 返回内容为空");
            }
            
            log.info("AI 分析依赖关系成功: {} 字符", response.length());
            return response;
            
        } catch (Exception e) {
            log.error("AI 分析依赖关系失败", e);
            throw new RuntimeException("AI 分析依赖关系失败: " + e.getMessage());
        }
    }

    /**
     * 构建提取知识点的 Prompt（第一次调用，不含依赖关系）
     */
    private String buildExtractPrompt(KnowledgePointImportRecord record, String markdown) {
        if ("TEXTBOOK".equals(record.getImportMode())) {
            return buildTextbookExtractPrompt(record, markdown);
        } else if ("SUMMARY".equals(record.getImportMode())) {
            return buildSummaryExtractPrompt(record, markdown);
        } else {
            throw new RuntimeException("不支持的导入模式: " + record.getImportMode());
        }
    }

    /**
     * 教材解析模式 Prompt（第一次：只提取知识点）
     */
    private String buildTextbookExtractPrompt(KnowledgePointImportRecord record, String markdown) {
        return String.format("""
            你是一位资深的教育专家，擅长分析教材并提取知识点。
            
            【任务】
            从教材 Markdown 内容中提取所有知识点，注意：
            1. 知识点是扁平的，没有父子层级
            2. 每个知识点是独立的概念或技能
            3. 专注于提取完整的知识点列表
            
            【教材信息】
            - 学科：%s
            - 年级：%s
            - 学期：%s
            - 版本：%s
            
            【Markdown 内容】（前5000字）
            %s
            
            【输出要求】
            只输出JSON，不要有其他说明文字。
            
            【输出格式】
            ```json
            {
              "教材信息": {
                "学科": "%s",
                "年级": "%s",
                "学期": "%s"
              },
              "知识点列表": [
                {
                  "name": "多位数乘法",
                  "description": "掌握多位数乘法的竖式计算方法",
                  "keywords": "乘法, 竖式计算, 进位",
                  "importance": 5,
                  "inherentDifficulty": 3
                }
              ]
            }
            ```
            
            注意：
            - name 使用中文（简洁明了的知识点名称）
            - description 简短描述知识点内容
            - keywords 用中文逗号分隔
            - importance 和 inherentDifficulty 范围 1-5
            """,
            record.getSubjectType(),
            record.getGrade(),
            record.getSemester(),
            record.getEdition(),
            markdown.length() > 5000 ? markdown.substring(0, 5000) : markdown,
            record.getSubjectType(),
            record.getGrade(),
            record.getSemester()
        );
    }
    
    /**
     * 构建依赖关系分析 Prompt（第二次调用）
     */
    private String buildDependencyPrompt(List<KnowledgePointImportTemp> tempKps, 
                                        List<KnowledgePoint> existingKps,
                                        KnowledgePointImportRecord record) {
        log.info("📝 构建依赖分析 Prompt...");
        log.info("   新知识点数: {}", tempKps.size());
        log.info("   已有知识点数: {}", existingKps.size());
        
        // 构建新知识点JSON
        JSONArray newKpArray = new JSONArray();
        for (KnowledgePointImportTemp temp : tempKps) {
            JSONObject obj = new JSONObject();
            obj.set("name", temp.getName());
            obj.set("description", temp.getDescription());
            obj.set("keywords", temp.getKeywords());
            obj.set("importance", temp.getImportance());
            newKpArray.add(obj);
        }
        
        // 构建已有知识点JSON
        JSONArray existingKpArray = new JSONArray();
        for (KnowledgePoint kp : existingKps) {
            JSONObject obj = new JSONObject();
            obj.set("name", kp.getName());
            obj.set("description", kp.getDescription());
            existingKpArray.add(obj);
        }
        
        log.info("📤 新知识点 JSON 长度: {} 字符", newKpArray.toString().length());
        log.info("📤 已有知识点 JSON 长度: {} 字符", existingKpArray.toString().length());
        
        if (existingKps.isEmpty()) {
            log.warn("⚠️ 已有知识点为空，AI 将只分析新知识点之间的依赖关系");
        }
        
        return String.format("""
            【任务】
            分析知识点之间的依赖关系。你需要分析新导入的知识点与数据库中已有知识点的依赖关系。
            
            【新导入的知识点】
            %s
            
            【数据库中已有的知识点】
            %s
            
            【分析要求】
            1. 分析新知识点之间的依赖关系
            2. 分析新知识点与已有知识点的依赖关系（重要！）
            3. 如果新知识点依赖已有知识点，必须建立依赖关系
            4. 如果已有知识点应该依赖新知识点，也要建立依赖关系
            
            【输出格式】
            ```json
            {
              "依赖关系": [
                {
                  "源知识点名称": "多位数乘法",
                  "依赖知识点名称": "两位数乘法",
                  "依赖强度": "MUST",
                  "依赖原因": "多位数乘法是两位数乘法的扩展和深化",
                  "建议掌握度": 75
                }
              ]
            }
            ```
            
            注意：
            - 源知识点名称和依赖知识点名称必须与知识点列表中的 name 完全一致
            - 依赖原因用中文简短说明
            
            依赖强度：
            - MUST: 必须掌握（强依赖）
            - SHOULD: 建议掌握（中等依赖）
            - OPTIONAL: 可选掌握（弱依赖）
            """,
            newKpArray.toStringPretty(),
            existingKpArray.isEmpty() ? "暂无已有知识点" : existingKpArray.toStringPretty()
        );
    }

    /**
     * 查询已有知识点（从 Neo4j 图数据库）
     */
    private List<KnowledgePoint> getExistingKnowledgePoints(KnowledgePointImportRecord record) {
        try {
            log.info("🔍 开始从 Neo4j 图数据库查询已有知识点...");
            log.info("   学科: {}, 年级: {}", record.getSubjectType(), record.getGrade());
            
            // 从 Neo4j 查询所有知识点
            List<com.business.integration.neo4j.entity.Neo4jKnowledgePoint> allNeo4jKps = 
                neo4jKnowledgePointRepository.findAll();
            log.info("   Neo4j 总知识点数: {}", allNeo4jKps.size());
            
            if (allNeo4jKps.isEmpty()) {
                log.warn("⚠️ Neo4j 中没有任何知识点，这是第一次导入");
                return new ArrayList<>();
            }
            
            // 筛选：同学科
            List<com.business.integration.neo4j.entity.Neo4jKnowledgePoint> sameSubjectKps = allNeo4jKps.stream()
                .filter(kp -> kp.getSubject() != null 
                           && kp.getSubject().equals(record.getSubjectType()))
                .toList();
            log.info("   同学科知识点数: {}", sameSubjectKps.size());
            
            if (sameSubjectKps.isEmpty()) {
                log.warn("⚠️ 没有找到同学科的知识点");
                return new ArrayList<>();
            }
            
            // 获取当前年级和前两个年级的知识点
            List<String> targetGrades = getPreviousGrades(record.getGrade(), 2);
            log.info("   目标年级范围: {}", targetGrades);
            
            // 筛选：年级范围（不限制数量）
            List<com.business.integration.neo4j.entity.Neo4jKnowledgePoint> filteredNeo4jKps = sameSubjectKps.stream()
                .filter(kp -> kp.getGrade() != null
                           && targetGrades.contains(kp.getGrade()))
                .toList();
            
            log.info("✅ 从 Neo4j 找到 {} 个相关知识点（不限制数量）", filteredNeo4jKps.size());
            
            // 转换为 KnowledgePoint 格式（用于 AI Prompt）
            List<KnowledgePoint> result = filteredNeo4jKps.stream()
                .map(neo4jKp -> {
                    KnowledgePoint kp = new KnowledgePoint();
                    kp.setId(neo4jKp.getId());
                    kp.setName(neo4jKp.getName());
                    kp.setDescription(neo4jKp.getDescription());
                    kp.setSubjectType(neo4jKp.getSubject());
                    kp.setGradeRange(neo4jKp.getGrade());  // Neo4j 的 grade 对应 gradeRange
                    return kp;
                })
                .toList();
            
            if (!result.isEmpty()) {
                log.info("   示例知识点:");
                result.stream().limit(3).forEach(kp -> 
                    log.info("     - {} (年级: {})", kp.getName(), kp.getGradeRange())
                );
            }
            
            return result;
                
        } catch (Exception e) {
            log.error("❌ 从 Neo4j 查询已有知识点失败", e);
            return new ArrayList<>();
        }
    }

    /**
     * 获取前N个年级
     */
    private List<String> getPreviousGrades(String currentGrade, int count) {
        List<String> allGrades = List.of(
            "一年级", "二年级", "三年级", "四年级", "五年级", "六年级",
            "七年级", "八年级", "九年级",
            "高一", "高二", "高三"
        );
        
        int currentIndex = allGrades.indexOf(currentGrade);
        if (currentIndex == -1) {
            return List.of(currentGrade);
        }
        
        List<String> result = new ArrayList<>();
        result.add(currentGrade);  // 包含当前年级
        
        for (int i = 1; i <= count && currentIndex - i >= 0; i++) {
            result.add(allGrades.get(currentIndex - i));
        }
        
        return result;
    }

    /**
     * 知识点总结模式 Prompt（第一次：只提取知识点）
     */
    private String buildSummaryExtractPrompt(KnowledgePointImportRecord record, String markdown) {
        return String.format("""
            你是一位资深的教育专家，擅长整理和归纳知识点。
            
            【任务】
            从知识点总结中提取并标准化所有知识点。
            
            【学科信息】
            - 学科：%s
            - 年级：%s
            - 学期：%s
            
            【总结内容】（前5000字）
            %s
            
            【输出要求】
            只输出JSON，不要有其他说明文字。
            
            【输出格式】
            ```json
            {
              "教材信息": {
                "学科": "%s",
                "年级": "%s",
                "学期": "%s"
              },
              "知识点列表": [
                {
                  "name": "知识点名称",
                  "description": "详细描述",
                  "keywords": "关键词1, 关键词2",
                  "importance": 3,
                  "inherentDifficulty": 3
                }
              ]
            }
            ```
            
            【注意事项】
            1. 重点总结知识点之间的逻辑关系
            2. 使用扁平结构，无层级概念
            3. 提取完整的知识点列表
            """,
            record.getSubjectType(),
            record.getGrade(),
            record.getSemester(),
            markdown.length() > 5000 ? markdown.substring(0, 5000) : markdown,
            record.getSubjectType(),
            record.getGrade(),
            record.getSemester()
        );
    }

    /**
     * 保存知识点到临时表（第一次保存，不含依赖）
     */
    private List<KnowledgePointImportTemp> saveKnowledgePointsToTempTable(
            KnowledgePointImportRecord record, String aiResponse) {
        try {
            // 解析AI响应
            JSONObject parsed = parseAiResponse(aiResponse);
            JSONArray knowledgePoints = parsed.getJSONArray("知识点列表");

            if (knowledgePoints == null || knowledgePoints.isEmpty()) {
                throw new RuntimeException("AI 未返回知识点数据");
            }

            List<KnowledgePointImportTemp> result = new ArrayList<>();
            for (int i = 0; i < knowledgePoints.size(); i++) {
                JSONObject kp = knowledgePoints.getJSONObject(i);
                
                KnowledgePointImportTemp temp = new KnowledgePointImportTemp();
                temp.setId(IdUtil.simpleUUID());
                temp.setImportRecordId(record.getId());
                temp.setName(kp.getStr("name"));
                temp.setDescription(kp.getStr("description"));
                temp.setKeywords(kp.getStr("keywords"));
                temp.setPrerequisites("[]");  // 初始为空，后续更新
                temp.setSubject(record.getSubjectType());
                temp.setGrade(record.getGrade());
                temp.setSemester(record.getSemester());
                temp.setEditionId(record.getEdition());
                temp.setImportance(kp.getInt("importance", 3));
                temp.setInherentDifficulty(kp.getInt("inherentDifficulty", 3));
                temp.setStatus("PENDING");
                temp.setSortOrder(i);
                temp.setCreatedTime(LocalDateTime.now());
                temp.setUpdatedTime(LocalDateTime.now());

                tempMapper.insert(temp);
                result.add(temp);
            }

            log.info("保存知识点到临时表成功: {} 个", result.size());
            return result;

        } catch (Exception e) {
            log.error("保存知识点失败", e);
            throw new RuntimeException("保存知识点失败: " + e.getMessage());
        }
    }

    /**
     * 更新临时表的依赖关系（第二次更新）
     */
    private int updateDependenciesToTempTable(List<KnowledgePointImportTemp> tempKps, String dependencyResponse) {
        try {
            // 解析依赖关系
            JSONObject parsed = parseAiResponse(dependencyResponse);
            JSONArray dependencies = parsed.getJSONArray("依赖关系");

            if (dependencies == null || dependencies.isEmpty()) {
                log.warn("AI 未返回依赖关系数据");
                return 0;
            }

            // 按源知识点分组依赖关系
            Map<String, List<JSONObject>> depsMap = new HashMap<>();
            for (int i = 0; i < dependencies.size(); i++) {
                JSONObject dep = dependencies.getJSONObject(i);
                String sourceName = dep.getStr("源知识点名称");
                
                depsMap.computeIfAbsent(sourceName, k -> new ArrayList<>()).add(dep);
            }

            // 创建知识点名称到ID的映射（包括新知识点和已有知识点）
            Map<String, String> nameToIdMap = new HashMap<>();
            
            // 1. 添加新知识点的映射
            for (KnowledgePointImportTemp temp : tempKps) {
                nameToIdMap.put(temp.getName(), temp.getId());
            }
            
            // 2. 添加已有知识点的映射（从 Neo4j 查询）
            try {
                List<com.business.integration.neo4j.entity.Neo4jKnowledgePoint> existingKps = 
                    neo4jKnowledgePointRepository.findAll();
                for (com.business.integration.neo4j.entity.Neo4jKnowledgePoint kp : existingKps) {
                    nameToIdMap.put(kp.getName(), kp.getId());
                }
                log.info("🔍 构建名称到ID映射: 新知识点={}, 已有知识点={}, 总计={}",
                        tempKps.size(), existingKps.size(), nameToIdMap.size());
            } catch (Exception e) {
                log.error("❌ 查询已有知识点失败", e);
            }

            // 更新每个知识点的依赖
            int totalCount = 0;
            int missingTargetCount = 0;
            
            for (KnowledgePointImportTemp temp : tempKps) {
                List<JSONObject> kpDeps = depsMap.get(temp.getName());
                if (kpDeps == null || kpDeps.isEmpty()) {
                    continue;
                }

                // 构建 prerequisites JSON
                JSONArray prereqArray = new JSONArray();
                for (JSONObject dep : kpDeps) {
                    String targetName = dep.getStr("依赖知识点名称");
                    String targetId = nameToIdMap.get(targetName);
                    
                    if (targetId == null) {
                        log.warn("⚠️ 未找到依赖知识点的ID: {} (源: {})", targetName, temp.getName());
                        missingTargetCount++;
                        continue;  // 跳过找不到ID的依赖
                    }
                    
                    JSONObject prereq = new JSONObject();
                    prereq.set("targetId", targetId);  // ⭐ 添加 targetId
                    prereq.set("targetName", targetName);
                    prereq.set("strength", dep.getStr("依赖强度"));
                    prereq.set("suggestedMastery", dep.getInt("建议掌握度", 80));
                    prereq.set("reason", dep.getStr("依赖原因"));
                    prereqArray.add(prereq);
                }

                // 更新数据库
                if (!prereqArray.isEmpty()) {
                    temp.setPrerequisites(prereqArray.toString());
                    temp.setUpdatedTime(LocalDateTime.now());
                    tempMapper.updateById(temp);
                    totalCount += prereqArray.size();
                }
            }

            log.info("✅ 更新依赖关系成功: {} 条", totalCount);
            if (missingTargetCount > 0) {
                log.warn("⚠️ 有 {} 个依赖关系因找不到目标知识点ID而被跳过", missingTargetCount);
            }
            
            return totalCount;

        } catch (Exception e) {
            log.error("更新依赖关系失败", e);
            throw new RuntimeException("更新依赖关系失败: " + e.getMessage());
        }
    }

    /**
     * 解析AI返回的JSON（去除代码块标记）
     */
    private JSONObject parseAiResponse(String aiResponse) {
        String jsonContent = aiResponse.trim();
        
        // 去除代码块标记
        if (jsonContent.contains("```json")) {
            int startIndex = jsonContent.indexOf("```json") + 7;
            jsonContent = jsonContent.substring(startIndex);
            
            int endIndex = jsonContent.indexOf("```");
            if (endIndex > 0) {
                jsonContent = jsonContent.substring(0, endIndex);
            } else {
                log.warn("AI 响应的 JSON 代码块没有结束标记，尝试直接解析");
            }
        } else if (jsonContent.contains("```")) {
            int startIndex = jsonContent.indexOf("```") + 3;
            jsonContent = jsonContent.substring(startIndex);
            
            int endIndex = jsonContent.lastIndexOf("```");
            if (endIndex > 0) {
                jsonContent = jsonContent.substring(0, endIndex);
            } else {
                log.warn("AI 响应的代码块没有结束标记，尝试直接解析");
            }
        }
        
        jsonContent = jsonContent.trim();
        
        // 尝试解析
        try {
            return JSONUtil.parseObj(jsonContent);
        } catch (Exception e) {
            log.error("JSON 解析失败，内容长度: {} 字符", jsonContent.length());
            log.error("JSON 内容预览（前500字符）: {}", 
                jsonContent.length() > 500 ? jsonContent.substring(0, 500) + "..." : jsonContent);
            throw new RuntimeException("AI 响应的 JSON 格式错误: " + e.getMessage());
        }
    }

    /**
     * 标记为失败
     */
    private void markAsFailed(Long recordId, String errorMessage) {
        KnowledgePointImportRecord record = recordMapper.selectById(recordId);
        if (record != null) {
            record.setStatus("FAILED");
            record.setErrorMessage(errorMessage);
            record.setUpdatedTime(LocalDateTime.now());
            recordMapper.updateById(record);
        }
    }

    /**
     * 保存上传的文件
     */
    private String saveUploadedFile(MultipartFile file) throws Exception {
        // 创建日期目录
        String dateDir = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        Path dirPath = Paths.get(uploadBasePath, "knowledge-point-imports", dateDir);
        Files.createDirectories(dirPath);

        // 生成唯一文件名
        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);
        String newFilename = IdUtil.simpleUUID() + "_" + 
                            LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + 
                            "." + extension;

        // 保存文件
        Path filePath = dirPath.resolve(newFilename);
        Files.write(filePath, file.getBytes());

        log.info("文件保存成功: {}", filePath.toString());
        return filePath.toString();
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
    }

    /**
     * 获取导入记录列表
     */
    public List<KnowledgePointImportRecord> getImportRecords(String subjectType) {
        LambdaQueryWrapper<KnowledgePointImportRecord> wrapper = new LambdaQueryWrapper<>();
        if (subjectType != null && !subjectType.isEmpty()) {
            wrapper.eq(KnowledgePointImportRecord::getSubjectType, subjectType);
        }
        wrapper.orderByDesc(KnowledgePointImportRecord::getCreatedTime);
        wrapper.last("LIMIT 50");  // 最多返回50条
        return recordMapper.selectList(wrapper);
    }

    /**
     * 删除导入记录
     * 
     * @param recordId 导入记录ID
     */
    @Transactional
    public void deleteImportRecord(Long recordId) {
        log.info("开始删除导入记录: recordId={}", recordId);
        
        // 1. 删除临时表中的知识点
        LambdaQueryWrapper<KnowledgePointImportTemp> tempWrapper = new LambdaQueryWrapper<>();
        tempWrapper.eq(KnowledgePointImportTemp::getImportRecordId, recordId);
        int deletedTempCount = tempMapper.delete(tempWrapper);
        log.info("删除临时知识点: recordId={}, count={}", recordId, deletedTempCount);
        
        // 2. 删除导入记录
        int deletedRecord = recordMapper.deleteById(recordId);
        log.info("删除导入记录: recordId={}, deleted={}", recordId, deletedRecord);
        
        // 注意：这里不删除已保存到正式表的知识点，如果需要删除，请手动在知识点管理页面删除
        log.info("✅ 导入记录删除完成: recordId={}", recordId);
    }
}

