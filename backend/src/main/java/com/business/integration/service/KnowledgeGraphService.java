package com.business.integration.service;

import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.util.FileParserUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 知识图谱服务
 * 负责AI解析教材并导入Neo4j
 * 
 * @author Business Integration Team
 * @since 2025-10-23
 */
@Service
@Slf4j
public class KnowledgeGraphService {
    
    @Autowired
    private Neo4jKnowledgePointRepository kpRepository;
    
    
    @Autowired
    private AiService aiService;
    
    /**
     * ⭐ 新接口：上传文件并AI解析导入知识图谱（支持多种格式和模式）
     * 
     * @param file 上传的文件
     * @param subject 学科
     * @param grade 年级
     * @param semester 学期
     * @param editionId 教材版本ID
     * @param importMode 导入模式（TEXTBOOK/SUMMARY/QUESTIONS）
     * @return 导入结果
     */
    @Transactional
    public ImportResult parseAndImportFile(MultipartFile file, String subject, 
                                          String grade, String semester, String editionId,
                                          String importMode) {
        try {
            // 1. 验证文件
            if (!FileParserUtil.validateFileSize(file, 50)) {  // 最大50MB
                throw new IllegalArgumentException("文件大小不能超过 50MB");
            }
            
            if (!FileParserUtil.validateFileType(file, "txt", "pdf", "docx", "xlsx", "md")) {
                throw new IllegalArgumentException("只支持 TXT, PDF, DOCX, XLSX, MD 格式");
            }
            
            log.info("文件验证通过: {}, 大小: {} KB", file.getOriginalFilename(), file.getSize() / 1024);
            
            // 2. 解析文件内容
            // ✅ OCR 功能已启用：检测到扫描版PDF时自动使用Vision API识别
            String content = null;
            boolean isPdf = file.getOriginalFilename().toLowerCase().endsWith(".pdf");
            
            try {
                content = FileParserUtil.parseFile(file);
                log.info("文件解析完成，内容长度: {} 字符", content.length());
            } catch (IOException e) {
                // 如果是PDF且解析失败（可能是扫描版），尝试OCR
                if (isPdf && e.getMessage().contains("无法提取文字")) {
                    log.warn("⚠️ 检测到扫描版PDF，尝试使用 OCR 识别...");
                    try {
                        byte[] pdfBytes = file.getBytes();
                        content = FileParserUtil.ocrScannedPdf(pdfBytes, aiService, 20);  // 最多识别20页
                        log.info("✅ OCR 识别成功，提取 {} 字符", content.length());
                    } catch (Exception ocrError) {
                        log.error("❌ OCR 识别也失败", ocrError);
                        throw new IOException("PDF文件无法解析且OCR识别失败: " + ocrError.getMessage());
                    }
                } else {
                    throw e;
                }
            }
            
            // 3. 调用AI解析（根据不同模式使用不同的提示词）
            return parseAndImportTextbook(content, subject, grade, semester, editionId, importMode);
            
        } catch (Exception e) {
            log.error("文件解析失败", e);
            ImportResult result = new ImportResult();
            result.setSuccess(false);
            result.setMessage("文件解析失败: " + e.getMessage());
            return result;
        }
    }
    
    /**
     * AI解析文本并导入知识图谱（内部方法，支持导入模式）
     */
    @Transactional
    public ImportResult parseAndImportTextbook(String content, String subject, 
                                               String grade, String semester, String editionId,
                                               String importMode) {
        long startTime = System.currentTimeMillis();
        log.info("========== 开始AI解析（模式: {}）==========", importMode);
        log.info("学科: {}, 年级: {}, 学期: {}, 版本: {}", subject, grade, semester, editionId);
        
        ImportResult result = new ImportResult();
        
        try {
            // 步骤1：AI提取知识点（根据模式使用不同的提示词）
            log.info("步骤1: AI提取知识点...");
            String extractPrompt = buildExtractPromptByMode(content, subject, grade, semester, importMode);
            String aiResponse = aiService.chat(extractPrompt);
            
            log.debug("AI响应: {}", aiResponse);
            
            // 步骤2：解析JSON
            log.info("步骤2: 解析AI返回的知识点...");
            JSONObject parsed = parseAiResponse(aiResponse);
            JSONArray knowledgePoints = parsed.getJSONArray("知识点列表");
            
            log.info("解析到 {} 个知识点", knowledgePoints.size());
            
            // 步骤3：导入知识点到Neo4j
            log.info("步骤3: 导入知识点到Neo4j...");
            List<Neo4jKnowledgePoint> importedKps = new ArrayList<>();
            
            for (int i = 0; i < knowledgePoints.size(); i++) {
                JSONObject kpJson = knowledgePoints.getJSONObject(i);
                Neo4jKnowledgePoint kp = createKnowledgePointFromJson(kpJson, subject, grade, semester);
                // ⭐ 设置教材版本ID
                kp.setEditionId(editionId);
                Neo4jKnowledgePoint saved = kpRepository.save(kp);
                importedKps.add(saved);
                result.incrementKnowledgePoints();
                log.info("  ✅ 导入知识点: {} [{}·{}·{}·{}]", 
                    kp.getName(), kp.getSubject(), kp.getGrade(), kp.getSemester(), kp.getEditionId());
            }
            
            // 步骤4：AI分析依赖关系（只在教材模式和总结模式下）
            if ("TEXTBOOK".equals(importMode) || "SUMMARY".equals(importMode)) {
                log.info("步骤4: AI分析知识点依赖关系...");
                
                // ⭐ 查询数据库中同学科、前两个年级+当前年级、同版本的已有知识点
                List<String> targetGrades = getPreviousGrades(grade, 2);
                log.info("查询范围：当前年级 {} 及前两个年级 {}", grade, targetGrades);
                
                List<Neo4jKnowledgePoint> existingKps = kpRepository.findAll().stream()
                    .filter(kp -> subject.equals(kp.getSubject()) 
                               && targetGrades.contains(kp.getGrade())
                               && editionId.equals(kp.getEditionId()))
                    .toList();
                
                log.info("数据库中已有 {} 个相关知识点（{}·{}系列·{}）", 
                    existingKps.size(), subject, String.join(",", targetGrades), editionId);
                
                // ⭐ 将已有知识点 + 新知识点一起传给 AI 分析
                String dependencyPrompt = buildDependencyPrompt(
                    knowledgePoints, existingKps, subject, grade);
                String depResponse = aiService.chat(dependencyPrompt);
                
                JSONObject depParsed = parseAiResponse(depResponse);
                JSONArray dependencies = depParsed.getJSONArray("依赖关系");
                
                log.info("解析到 {} 条依赖关系", dependencies.size());
                
                // 步骤5：创建依赖关系（支持跨批次）
                log.info("步骤5: 创建依赖关系...");
                for (int i = 0; i < dependencies.size(); i++) {
                    JSONObject depJson = dependencies.getJSONObject(i);
                    createDependency(depJson, importedKps, existingKps);
                    result.incrementDependencies();
                }
            }
            
            result.setSuccess(true);
            result.setMessage("成功导入 " + result.getKnowledgePointCount() + " 个知识点和 " + 
                            result.getDependencyCount() + " 条依赖关系");
            
            long totalTime = System.currentTimeMillis() - startTime;
            log.info("========== AI解析完成 ==========");
            log.info(result.getMessage());
            log.info("总耗时: {} 秒", totalTime / 1000.0);
            
        } catch (Exception e) {
            long totalTime = System.currentTimeMillis() - startTime;
            log.error("AI解析失败（耗时: {} 秒）", totalTime / 1000.0, e);
            result.setSuccess(false);
            result.setMessage("导入失败: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * 兼容旧接口：AI解析教材并导入知识图谱
     */
    @Transactional
    public ImportResult parseAndImportTextbook(String textbookContent, String subject, 
                                               String grade, String semester, String editionId) {
        return parseAndImportTextbook(textbookContent, subject, grade, semester, editionId, "TEXTBOOK");
    }
    
    /**
     * 根据导入模式构建AI提示词
     */
    private String buildExtractPromptByMode(String content, String subject, String grade, String semester, String mode) {
        switch (mode) {
            case "SUMMARY":
                return buildSummaryPrompt(content, subject, grade, semester);
            case "QUESTIONS":
                return buildQuestionsPrompt(content, subject, grade, semester);
            case "TEXTBOOK":
            default:
                return buildExtractPrompt(content, subject, grade, semester);
        }
    }
    
    /**
     * 构建教材解析模式的Prompt
     */
    private String buildExtractPrompt(String content, String subject, String grade, String semester) {
        return String.format("""
            你是一位资深的教育专家，擅长分析教材并提取知识点。
            
            【任务】
            从教材中提取所有知识点，注意：
            1. 知识点是扁平的，没有父子层级
            2. 每个知识点是独立的概念或技能
            3. 为每个知识点生成唯一编码
            
            【教材信息】
            - 学科：%s
            - 年级：%s
            - 学期：%s
            
            【教材内容】（前1000字）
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
            """, subject, grade, semester, 
            content.length() > 1000 ? content.substring(0, 1000) : content,
            subject, grade, semester);
    }
    
    /**
     * 构建知识点总结模式的Prompt
     */
    private String buildSummaryPrompt(String content, String subject, String grade, String semester) {
        return String.format("""
            你是一位资深的教育专家，擅长整理和归纳知识点。
            
            【任务】
            从知识点总结中提取并标准化所有知识点。
            
            【学科信息】
            - 学科：%s
            - 年级：%s
            - 学期：%s
            
            【总结内容】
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
                  "name": "认识钟表",
                  "description": "认识整点和半点，学会看钟表",
                  "keywords": "钟表, 时间, 整点, 半点",
                  "importance": 4,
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
            - 如果总结中已有层级结构，提取核心知识点即可
            """, subject, grade, semester, 
            content.length() > 2000 ? content.substring(0, 2000) + "\n..." : content,
            subject, grade, semester);
    }
    
    /**
     * 构建题目提取模式的Prompt
     */
    private String buildQuestionsPrompt(String content, String subject, String grade, String semester) {
        return String.format("""
            你是一位资深的教育专家，擅长从题目中反推知识点。
            
            【任务】
            分析题目，提取其中考察的知识点。
            
            【学科信息】
            - 学科：%s
            - 年级：%s
            - 学期：%s
            
            【题目内容】（前2000字）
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
                  "name": "两位数加减法",
                  "description": "掌握两位数的加减法运算",
                  "keywords": "加法, 减法, 进位, 退位",
                  "importance": 4,
                  "inherentDifficulty": 3
                }
              ]
            }
            ```
            
            注意：
            - name 使用中文（简洁明了的知识点名称）
            - 从题目中归纳知识点（而不是题目本身）
            - 合并相似的知识点
            - keywords 用中文逗号分隔
            - importance 反映题目数量（考得多说明重要）
            """, subject, grade, semester, 
            content.length() > 2000 ? content.substring(0, 2000) : content,
            subject, grade, semester);
    }
    
    /**
     * 构建AI分析依赖关系的Prompt
     */
    private String buildDependencyPrompt(JSONArray newKnowledgePoints, List<Neo4jKnowledgePoint> existingKps, 
                                         String subject, String grade) {
        // 构建已有知识点列表（JSON格式）
        JSONArray existingKpArray = new JSONArray();
        for (Neo4jKnowledgePoint kp : existingKps) {
            JSONObject obj = new JSONObject();
            obj.set("name", kp.getName());
            obj.set("description", kp.getDescription());
            obj.set("importance", kp.getImportance());
            existingKpArray.add(obj);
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
            newKnowledgePoints.toStringPretty(),
            existingKpArray.isEmpty() ? "暂无已有知识点" : existingKpArray.toStringPretty());
    }
    
    /**
     * 解析AI返回的JSON（去除代码块标记）
     */
    private JSONObject parseAiResponse(String aiResponse) {
        String jsonContent = aiResponse.trim();
        
        // ⭐ 去除代码块标记（带防御性检查）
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
        
        // ⭐ 尝试解析，如果失败提供更详细的错误信息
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
     * 从JSON创建知识点实体
     */
    private Neo4jKnowledgePoint createKnowledgePointFromJson(JSONObject json, String subject, 
                                                             String grade, String semester) {
        Neo4jKnowledgePoint kp = new Neo4jKnowledgePoint();
        kp.setId(UUID.randomUUID().toString());
        kp.setName(json.getStr("name"));
        kp.setDescription(json.getStr("description"));
        kp.setKeywords(json.getStr("keywords"));
        
        // ⭐ 保存教材元数据（不再从导入参数提取，这些参数在之前版本已经传入）
        // 注意：需要从上层方法传入 editionId
        kp.setSubject(subject);
        kp.setGrade(grade);
        kp.setSemester(semester);
        // editionId 需要从外部传入，暂时留空或在调用处设置
        
        kp.setImportance(json.getInt("importance", 3));
        kp.setInherentDifficulty(json.getInt("inherentDifficulty", 3));
        return kp;
    }
    
    /**
     * 创建依赖关系（支持跨批次）
     */
    private void createDependency(JSONObject depJson, List<Neo4jKnowledgePoint> newKps, 
                                  List<Neo4jKnowledgePoint> existingKps) {
        String sourceName = depJson.getStr("源知识点名称");
        String targetName = depJson.getStr("依赖知识点名称");
        
        // 先在新知识点中查找
        Neo4jKnowledgePoint source = findByName(newKps, sourceName);
        Neo4jKnowledgePoint target = findByName(newKps, targetName);
        
        // 如果在新知识点中找不到，尝试在已有知识点中查找
        if (source == null) {
            source = findByName(existingKps, sourceName);
        }
        if (target == null) {
            target = findByName(existingKps, targetName);
        }
        
        if (source != null && target != null) {
            kpRepository.createPrerequisite(
                source.getId(),
                target.getId(),
                depJson.getStr("依赖强度"),
                depJson.getStr("依赖原因"),
                depJson.getInt("建议掌握度", 70)
            );
            
            // 判断是否为跨批次依赖
            boolean isNewToNew = findByName(newKps, sourceName) != null 
                              && findByName(newKps, targetName) != null;
            boolean isNewToExisting = findByName(newKps, sourceName) != null 
                                   && findByName(existingKps, targetName) != null;
            boolean isExistingToNew = findByName(existingKps, sourceName) != null 
                                   && findByName(newKps, targetName) != null;
            
            if (isNewToNew) {
                log.info("  ✅ 创建依赖（新→新）: {} → {}", sourceName, targetName);
            } else if (isNewToExisting) {
                log.info("  ✅ 创建依赖（新→已有）: {} → {}", sourceName, targetName);
            } else if (isExistingToNew) {
                log.info("  ✅ 创建依赖（已有→新）: {} → {}", sourceName, targetName);
            } else {
                log.info("  ✅ 创建依赖: {} → {}", sourceName, targetName);
            }
        } else {
            log.warn("  ⚠️  跳过依赖（找不到知识点）: {} → {} (源:{}, 目标:{})", 
                sourceName, targetName, 
                source != null ? "找到" : "未找到", 
                target != null ? "找到" : "未找到");
        }
    }
    
    private Neo4jKnowledgePoint findByName(List<Neo4jKnowledgePoint> kps, String name) {
        return kps.stream()
            .filter(kp -> kp.getName().equals(name))
            .findFirst()
            .orElse(null);
    }
    
    /**
     * 获取前 N 个年级（包含当前年级）
     * 
     * @param currentGrade 当前年级（如 "四年级" 或 "4年级"）
     * @param previousCount 往前查找的年级数量
     * @return 年级列表（如 ["二年级", "三年级", "四年级"]）
     */
    private List<String> getPreviousGrades(String currentGrade, int previousCount) {
        List<String> result = new ArrayList<>();
        
        // 解析当前年级数字
        int currentGradeNum = parseGradeNumber(currentGrade);
        if (currentGradeNum == -1) {
            // 无法解析，只返回当前年级
            result.add(currentGrade);
            return result;
        }
        
        // 判断年级格式（中文还是数字）
        boolean isChinese = currentGrade.contains("一") || currentGrade.contains("二") 
                         || currentGrade.contains("三") || currentGrade.contains("四")
                         || currentGrade.contains("五") || currentGrade.contains("六")
                         || currentGrade.contains("七") || currentGrade.contains("八")
                         || currentGrade.contains("九");
        
        // 生成前 N 个年级 + 当前年级
        int startGrade = Math.max(1, currentGradeNum - previousCount);
        for (int i = startGrade; i <= currentGradeNum; i++) {
            if (isChinese) {
                result.add(numberToChinese(i) + "年级");
            } else {
                result.add(i + "年级");
            }
        }
        
        return result;
    }
    
    /**
     * 解析年级字符串中的数字
     */
    private int parseGradeNumber(String grade) {
        // 中文数字映射
        String[] chineseNumbers = {"一", "二", "三", "四", "五", "六", "七", "八", "九"};
        for (int i = 0; i < chineseNumbers.length; i++) {
            if (grade.contains(chineseNumbers[i])) {
                return i + 1;
            }
        }
        
        // 尝试提取阿拉伯数字
        String numStr = grade.replaceAll("[^0-9]", "");
        if (!numStr.isEmpty()) {
            try {
                return Integer.parseInt(numStr);
            } catch (NumberFormatException e) {
                // 忽略
            }
        }
        
        return -1; // 无法解析
    }
    
    /**
     * 数字转中文
     */
    private String numberToChinese(int num) {
        String[] chineseNumbers = {"", "一", "二", "三", "四", "五", "六", "七", "八", "九"};
        if (num >= 1 && num <= 9) {
            return chineseNumbers[num];
        }
        return String.valueOf(num);
    }
    
    /**
     * 导入结果
     */
    public static class ImportResult {
        private boolean success;
        private String message;
        private int knowledgePointCount = 0;
        private int dependencyCount = 0;
        
        public void incrementKnowledgePoints() {
            this.knowledgePointCount++;
        }
        
        public void incrementDependencies() {
            this.dependencyCount++;
        }
        
        // Getters and Setters
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public int getKnowledgePointCount() { return knowledgePointCount; }
        public int getDependencyCount() { return dependencyCount; }
    }
}

