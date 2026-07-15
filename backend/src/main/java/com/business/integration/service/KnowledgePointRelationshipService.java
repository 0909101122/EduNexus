package com.business.integration.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.business.integration.dto.*;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.utils.GradeComparator;
import com.business.integration.mapper.KnowledgePointMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.Objects;

/**
 * 知识点依赖关系分析服务
 * 
 * @author Business Integration Team
 * @since 2025-01-20
 */
@Service
@Slf4j
public class KnowledgePointRelationshipService {
    
    @Autowired
    private Neo4jKnowledgePointRepository kpRepository;
    
    @Autowired
    private AiService aiService;
    
    @Autowired
    private GradeComparator gradeComparator;

    @Autowired
    private KnowledgePointMapper knowledgePointMapper;

    private final Map<String, AnalyzeJobStatus> analyzeJobs = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ExecutorService analyzeExecutor = java.util.concurrent.Executors.newFixedThreadPool(2);
    
    /**
     * 分析知识点依赖关系
     */
    public AnalyzeRelationshipsResponse analyzeRelationships(
            String subject, String grade, String semester, String editionId,
            boolean includeRelated, int relatedGradeCount) {
        return doAnalyze(subject, grade, semester, editionId, includeRelated, relatedGradeCount);
    }

    /**
     * 异步发起分析，返回 jobId
     */
    public String analyzeRelationshipsAsync(
            String subject, String grade, String semester, String editionId,
            boolean includeRelated, int relatedGradeCount) {
        String jobId = UUID.randomUUID().toString();
        AnalyzeJobStatus job = new AnalyzeJobStatus();
        job.setJobId(jobId);
        job.setStatus("PENDING");
        analyzeJobs.put(jobId, job);

        analyzeExecutor.submit(() -> {
            job.setStatus("RUNNING");
            try {
                AnalyzeRelationshipsResponse resp = doAnalyze(subject, grade, semester, editionId, includeRelated, relatedGradeCount);
                resp.setJobId(jobId);
                job.setResult(resp);
                job.setStatus("SUCCESS");
            } catch (Exception e) {
                job.setStatus("FAILED");
                job.setMessage(e.getMessage());
                log.error("异步分析失败, jobId={}", jobId, e);
            }
        });

        return jobId;
    }

    public AnalyzeJobStatus getAnalyzeJobStatus(String jobId) {
        return analyzeJobs.get(jobId);
    }

    /**
     * 实际分析逻辑
     */
    private AnalyzeRelationshipsResponse doAnalyze(
            String subject, String grade, String semester, String editionId,
            boolean includeRelated, int relatedGradeCount) {
        
        log.info("========== 开始分析知识点依赖关系 ==========");
        log.info("学科: {}, 年级: {}, 学期: {}, 版本: {}", subject, grade, semester, editionId);
        log.info("包含相关知识点: {}, 前{}个年级", includeRelated, relatedGradeCount);
        
        AnalyzeRelationshipsResponse response = new AnalyzeRelationshipsResponse();
        
        try {
            // 1. 查询选中的知识点（Neo4j），并从PG补全章节/单元（仅用于格式化，不写回）
            List<Neo4jKnowledgePoint> selectedKps = kpRepository.findByGradeAndSubjectAndSemesterAndEdition(
                grade, subject, semester, editionId
            );
            enrichChapterFromPg(selectedKps, grade, subject, semester, editionId);
            
            if (selectedKps.isEmpty()) {
                throw new RuntimeException("该维度下没有知识点，请先录入知识点");
            }
            
            log.info("查询到 {} 个选中知识点", selectedKps.size());
            response.setSelectedCount(selectedKps.size());
            
            // 2. 查询相关知识点（如果需要）
            List<Neo4jKnowledgePoint> relatedKps = new ArrayList<>();
            if (includeRelated) {
                List<String> targetGrades = getPreviousGrades(grade, relatedGradeCount);
                log.info("查询相关知识点，年级范围: {}", targetGrades);
                
                for (String targetGrade : targetGrades) {
                    List<Neo4jKnowledgePoint> kps = kpRepository.findByGradeAndSubjectAndSemesterAndEdition(
                        targetGrade, subject, null, editionId
                    );
                    relatedKps.addAll(kps);
                }
                
                // 去重（移除已选中的知识点）
                relatedKps = relatedKps.stream()
                    .filter(kp -> !selectedKps.stream().anyMatch(selected -> selected.getId().equals(kp.getId())))
                    .collect(Collectors.toList());
                
                log.info("查询到 {} 个相关知识点", relatedKps.size());
                response.setRelatedCount(relatedKps.size());
            }
            
            // 3. 格式化知识点信息
            String selectedKpsText = formatKnowledgePointsForAI(selectedKps);
            String relatedKpsText = includeRelated ? formatKnowledgePointsForAI(relatedKps) : "暂无相关知识点";
            
            // 4. 构建AI提示词
            String prompt = buildAnalysisPrompt(selectedKpsText, relatedKpsText, subject, grade);
            
            // 5. 调用AI分析
            log.info("调用AI分析依赖关系...");
            String aiResponse = aiService.chat(prompt);
            
            // 6. 解析AI返回结果
            JSONObject parsed = parseAiResponse(aiResponse);
            JSONArray relationships = parsed.getJSONArray("依赖关系");
            
            log.info("AI分析出 {} 条依赖关系", relationships.size());
            
            // 7. 转换为DTO并验证年级顺序
            List<RelationshipDTO> relationshipDTOs = new ArrayList<>();
            int validCount = 0;
            int invalidCount = 0;
            
            for (int i = 0; i < relationships.size(); i++) {
                JSONObject relJson = relationships.getJSONObject(i);
                RelationshipDTO dto = convertToRelationshipDTO(relJson, selectedKps, relatedKps);
                
                if (dto != null) {
                    // 验证年级顺序
                    boolean valid = gradeComparator.isGradeOrderValid(dto.getSourceGrade(), dto.getTargetGrade());
                    dto.setGradeOrderValid(valid);
                    
                    if (!valid) {
                        dto.setGradeOrderWarning(String.format(
                            "源知识点年级（%s）不能依赖更高年级（%s）的知识点",
                            dto.getSourceGrade(), dto.getTargetGrade()
                        ));
                        invalidCount++;
                    } else {
                        validCount++;
                    }
                    
                    relationshipDTOs.add(dto);
                }
            }
            
            // 8. 构建响应
            response.setSelectedKnowledgePoints(selectedKps.stream()
                .map(kp -> {
                    AnalyzeRelationshipsResponse.KnowledgePointInfo info = new AnalyzeRelationshipsResponse.KnowledgePointInfo();
                    info.setId(kp.getId());
                    info.setName(kp.getName());
                    info.setGrade(kp.getGrade());
                    info.setSubject(kp.getSubject());
                    return info;
                })
                .collect(Collectors.toList()));
            
            response.setRelationships(relationshipDTOs);
            response.setRelationshipCount(relationshipDTOs.size());
            response.setValidRelationshipCount(validCount);
            response.setInvalidRelationshipCount(invalidCount);
            response.setAnalysisTime(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            
            log.info("========== 分析完成 ==========");
            log.info("总关系数: {}, 有效: {}, 无效: {}", relationshipDTOs.size(), validCount, invalidCount);
            
            return response;
            
        } catch (Exception e) {
            log.error("分析知识点依赖关系失败", e);
            throw new RuntimeException("分析失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 保存知识点依赖关系
     */
    @Transactional
    public SaveRelationshipsResponse saveRelationships(
            List<RelationshipDTO> relationships, boolean skipInvalidGradeOrder) {
        
        log.info("========== 开始保存知识点依赖关系 ==========");
        log.info("关系数量: {}, 跳过无效关系: {}", relationships.size(), skipInvalidGradeOrder);
        
        SaveRelationshipsResponse response = new SaveRelationshipsResponse();
        List<SaveRelationshipsResponse.SaveDetail> details = new ArrayList<>();
        int savedCount = 0;
        int failedCount = 0;
        int skippedCount = 0;
        
        for (RelationshipDTO rel : relationships) {
            SaveRelationshipsResponse.SaveDetail detail = new SaveRelationshipsResponse.SaveDetail();
            detail.setSourceId(rel.getSourceId());
            detail.setTargetId(rel.getTargetId());
            
            try {
                // 1. 验证知识点是否存在
                Optional<Neo4jKnowledgePoint> sourceOpt = kpRepository.findById(rel.getSourceId());
                Optional<Neo4jKnowledgePoint> targetOpt = kpRepository.findById(rel.getTargetId());
                
                if (sourceOpt.isEmpty()) {
                    detail.setStatus("failed");
                    detail.setMessage("源知识点不存在");
                    failedCount++;
                    details.add(detail);
                    continue;
                }
                
                if (targetOpt.isEmpty()) {
                    detail.setStatus("failed");
                    detail.setMessage("依赖知识点不存在");
                    failedCount++;
                    details.add(detail);
                    continue;
                }
                
                // 2. 再次验证年级顺序
                Neo4jKnowledgePoint source = sourceOpt.get();
                Neo4jKnowledgePoint target = targetOpt.get();
                
                boolean valid = gradeComparator.isGradeOrderValid(source.getGrade(), target.getGrade());
                if (!valid && skipInvalidGradeOrder) {
                    detail.setStatus("skipped");
                    detail.setMessage("年级顺序无效，已跳过");
                    detail.setSkipReason("源知识点年级（" + source.getGrade() + "）不能依赖更高年级（" + target.getGrade() + "）的知识点");
                    skippedCount++;
                    details.add(detail);
                    continue;
                }
                
                // 3. 检查关系是否已存在
                List<Neo4jKnowledgePoint> existingPrerequisites = kpRepository.findPrerequisites(rel.getSourceId());
                boolean exists = existingPrerequisites.stream()
                    .anyMatch(kp -> kp.getId().equals(rel.getTargetId()));
                
                if (exists) {
                    detail.setStatus("skipped");
                    detail.setMessage("依赖关系已存在，已跳过");
                    detail.setSkipReason("关系已存在");
                    skippedCount++;
                    details.add(detail);
                    continue;
                }
                
                // 4. 创建关系
                kpRepository.createPrerequisite(
                    rel.getSourceId(),
                    rel.getTargetId(),
                    rel.getStrength(),
                    rel.getReason(),
                    rel.getSuggestedMastery()
                );
                
                detail.setStatus("success");
                detail.setMessage("依赖关系创建成功");
                savedCount++;
                details.add(detail);
                
                log.info("✅ 创建依赖关系: {} -> {}", source.getName(), target.getName());
                
            } catch (Exception e) {
                log.error("创建依赖关系失败: sourceId={}, targetId={}", rel.getSourceId(), rel.getTargetId(), e);
                detail.setStatus("failed");
                detail.setMessage("创建失败: " + e.getMessage());
                failedCount++;
                details.add(detail);
            }
        }
        
        response.setSavedCount(savedCount);
        response.setFailedCount(failedCount);
        response.setSkippedCount(skippedCount);
        response.setDetails(details);
        
        log.info("========== 保存完成 ==========");
        log.info("成功: {}, 失败: {}, 跳过: {}", savedCount, failedCount, skippedCount);
        
        return response;
    }
    
    /**
     * 格式化知识点标识
     */
    public String formatKnowledgePointIdentifier(Neo4jKnowledgePoint kp) {
        String editionId = StrUtil.isBlank(kp.getEditionId()) ? "未知版本" : kp.getEditionId();
        String grade = StrUtil.isBlank(kp.getGrade()) ? "未知年级" : kp.getGrade();
        String semester = StrUtil.isBlank(kp.getSemester()) ? "" : kp.getSemester();
        // 章节优先取 chapter，其次 unit，最后给出“未分章节”占位，避免大面积出现“未知章节”
        String chapter = StrUtil.firstNonBlank(kp.getChapter(), kp.getUnit(), "未分章节");
        String name = StrUtil.isBlank(kp.getName()) ? "未知知识点" : kp.getName();
        
        if (StrUtil.isBlank(semester)) {
            return String.format("%s-%s-%s-%s", editionId, grade, chapter, name);
        } else {
            return String.format("%s-%s%s-%s-%s", editionId, grade, semester, chapter, name);
        }
    }
    
    /**
     * 解析格式化标识
     */
    public Map<String, String> parseKnowledgePointIdentifier(String identifier) {
        Map<String, String> result = new HashMap<>();
        
        // 格式：{editionId}-{grade}{semester}-{chapter}-{name}
        String[] parts = identifier.split("-", 4);
        
        if (parts.length >= 4) {
            result.put("editionId", parts[0]);
            
            // 解析年级和学期
            String gradeSemester = parts[1];
            if (gradeSemester.contains("上册")) {
                result.put("grade", gradeSemester.replace("上册", ""));
                result.put("semester", "上册");
            } else if (gradeSemester.contains("下册")) {
                result.put("grade", gradeSemester.replace("下册", ""));
                result.put("semester", "下册");
            } else {
                result.put("grade", gradeSemester);
                result.put("semester", "");
            }
            
            // 若是占位“未分章节”则当作空，避免匹配失败
            String chapterPart = parts[2];
            result.put("chapter", "未分章节".equals(chapterPart) ? "" : chapterPart);
            result.put("name", parts[3]);
        }
        
        return result;
    }
    
    /**
     * 根据格式化标识查找知识点
     */
    public Neo4jKnowledgePoint findKnowledgePointByIdentifier(
            String identifier, List<Neo4jKnowledgePoint> kps) {
        
        Map<String, String> parts = parseKnowledgePointIdentifier(identifier);
        
        // 优先全字段精确匹配
        Neo4jKnowledgePoint exact = kps.stream()
            .filter(kp -> {
                boolean editionMatch = StrUtil.isBlank(parts.get("editionId")) || 
                    Objects.equals(kp.getEditionId(), parts.get("editionId"));
                boolean gradeMatch = StrUtil.isBlank(parts.get("grade")) || 
                    Objects.equals(kp.getGrade(), parts.get("grade"));
                boolean semesterMatch = StrUtil.isBlank(parts.get("semester")) || 
                    Objects.equals(kp.getSemester(), parts.get("semester"));
                boolean chapterMatch = StrUtil.isBlank(parts.get("chapter")) || 
                    Objects.equals(kp.getChapter(), parts.get("chapter"));
                boolean nameMatch = StrUtil.isBlank(parts.get("name")) || 
                    Objects.equals(kp.getName(), parts.get("name"));
                
                return editionMatch && gradeMatch && semesterMatch && chapterMatch && nameMatch;
            })
            .findFirst()
            .orElse(null);

        if (exact != null) {
            return exact;
        }

        // 兼容缺失章节字段的匹配（忽略章节再匹配一次）
        return kps.stream()
            .filter(kp -> {
                boolean editionMatch = StrUtil.isBlank(parts.get("editionId")) || 
                    Objects.equals(kp.getEditionId(), parts.get("editionId"));
                boolean gradeMatch = StrUtil.isBlank(parts.get("grade")) || 
                    Objects.equals(kp.getGrade(), parts.get("grade"));
                boolean semesterMatch = StrUtil.isBlank(parts.get("semester")) || 
                    Objects.equals(kp.getSemester(), parts.get("semester"));
                boolean nameMatch = StrUtil.isBlank(parts.get("name")) || 
                    Objects.equals(kp.getName(), parts.get("name"));
                
                return editionMatch && gradeMatch && semesterMatch && nameMatch;
            })
            .findFirst()
            .orElse(null);
    }

    /**
     * 从 PG 补充章节/单元信息（只用于格式化标识，不写回）
     */
    private void enrichChapterFromPg(List<Neo4jKnowledgePoint> kps, String grade, String subject, String semester, String editionId) {
        if (kps.isEmpty()) {
            return;
        }
        try {
            List<String> kpIds = kps.stream().map(Neo4jKnowledgePoint::getId).filter(StrUtil::isNotBlank).toList();
            List<Map<String, Object>> rows = knowledgePointMapper.selectChapterByKnowledgePoints(kpIds);
            if (rows == null || rows.isEmpty()) {
                log.info("PG 补章：查询0条（kpIds={}）", kpIds.size());
                return;
            }

            // 记录命中情况，帮助排查“未分章节”问题
            int sampleSize = Math.min(5, rows.size());
            int matched = 0;

            Map<String, Map<String, Object>> kpMap = rows.stream().collect(Collectors.toMap(
                row -> extractKpId(row),
                row -> row,
                (a, b) -> a
            ));

            List<String> samplePgIds = kpMap.keySet().stream()
                    .filter(StrUtil::isNotBlank)
                    .limit(sampleSize)
                    .toList();

            for (Neo4jKnowledgePoint neo : kps) {
                Map<String, Object> row = kpMap.get(neo.getId());
                if (row == null) {
                    continue;
                }
                matched++;

                String chapterFull = StrUtil.nullToDefault((String) row.get("chapterFull"), "");
                String chapter = StrUtil.nullToDefault((String) row.get("chapter"), "");

                // 若为占位（未分章节/未知章节/空），则用 PG 结果覆盖
                String currentChapter = StrUtil.nullToDefault(neo.getChapter(), "");
                boolean chapterIsPlaceholder = StrUtil.isBlank(currentChapter)
                        || "未分章节".equals(currentChapter)
                        || "未知章节".equals(currentChapter);
                if (chapterIsPlaceholder) {
                    neo.setChapter(StrUtil.isNotBlank(chapterFull) ? chapterFull : chapter);
                }

                // 版本为空或占位时也用 PG 的版本覆盖
                String currentEdition = StrUtil.nullToDefault(neo.getEditionId(), "");
                boolean editionIsPlaceholder = StrUtil.isBlank(currentEdition)
                        || "未知版本".equals(currentEdition);
                if (editionIsPlaceholder) {
                    neo.setEditionId((String) row.get("edition"));
                }
            }

            log.info("PG 补章：PG返回={}，样例ID={}，成功匹配={}/{}", rows.size(), samplePgIds, matched, kps.size());
        } catch (Exception e) {
            log.warn("从PG补充章节信息失败: {}", e.getMessage());
        }
    }

    /**
     * 格式化知识点列表供AI使用
     */
    private String formatKnowledgePointsForAI(List<Neo4jKnowledgePoint> kps) {
        if (kps.isEmpty()) {
            return "暂无知识点";
        }
        
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < kps.size(); i++) {
            Neo4jKnowledgePoint kp = kps.get(i);
            String identifier = formatKnowledgePointIdentifier(kp);
            sb.append(String.format("%d. %s\n", i + 1, identifier));
            if (StrUtil.isNotBlank(kp.getDescription())) {
                sb.append(String.format("   描述：%s\n", kp.getDescription()));
            }
            sb.append(String.format("   重要性：%d\n", kp.getImportance() != null ? kp.getImportance() : 3));
            sb.append(String.format("   固有难度：%d\n", kp.getInherentDifficulty() != null ? kp.getInherentDifficulty() : 3));
            sb.append("\n");
        }
        
        return sb.toString();
    }
    
    /**
     * 构建AI分析提示词
     */
    private String buildAnalysisPrompt(String selectedKpsText, String relatedKpsText, String subject, String grade) {
        return String.format("""
            你是一位资深的教育专家，擅长分析知识点之间的依赖关系。
            
            【任务】
            分析以下知识点之间的前置依赖关系。你需要：
            1. 分析选中知识点之间的依赖关系
            2. 分析选中知识点与相关知识点（同年级、同学科、前几个年级）的依赖关系
            3. 识别哪些知识点是其他知识点的前置基础
            
            【选中的知识点】
            知识点格式：`教材版本-年级学期-章节-知识点名称`
            
            %s
            
            【相关知识点（上下文）】
            格式同上，包含：教材版本-年级学期-章节-知识点名称、描述、年级、学科等
            
            %s
            
            【分析要求】
            1. 只分析有明确依赖关系的知识点对
            2. **年级顺序要求（重要！）**：
               - 前置知识点（依赖知识点）的年级必须 ≤ 后续知识点（源知识点）的年级
               - 例如：如果源知识点是"三年级"的，那么依赖知识点应该是"一年级"、"二年级"或"三年级"的，不能是"四年级"或更高年级
               - 跨年级依赖时，只能依赖低年级或同年级的知识点，不能依赖高年级的知识点
               - 如果出现高年级知识点依赖低年级知识点的情况，请检查是否搞反了依赖方向
            3. 依赖关系必须符合教育逻辑（前置知识点通常是基础，后续知识点是进阶）
            4. 依赖强度判断：
               - MUST（必须）：不掌握前置知识点，无法学习后续知识点
               - SHOULD（建议）：掌握前置知识点有助于学习后续知识点
               - OPTIONAL（可选）：前置知识点对后续知识点有帮助，但不是必须的
            5. 建议掌握度：前置知识点需要达到的掌握程度（0-100）
            
            【年级顺序示例】
            - ✅ 正确：三年级知识点 → 依赖 → 二年级知识点（低年级是基础）
            - ✅ 正确：三年级知识点 → 依赖 → 三年级知识点（同年级知识点之间可能有依赖）
            - ❌ 错误：三年级知识点 → 依赖 → 四年级知识点（高年级不能依赖低年级）
            - ❌ 错误：初一知识点 → 依赖 → 初二知识点（应该是初二依赖初一）
            
            【输出格式】
            只输出JSON，不要有其他说明文字。
            
            ```json
            {
              "依赖关系": [
                {
                  "源知识点标识": "人教版-三年级上册-第一单元-多位数乘法",
                  "源知识点名称": "多位数乘法",
                  "依赖知识点标识": "人教版-二年级下册-第三单元-两位数乘法",
                  "依赖知识点名称": "两位数乘法",
                  "依赖强度": "MUST",
                  "依赖原因": "多位数乘法是两位数乘法的扩展和深化，需要先掌握两位数乘法的竖式计算方法",
                  "建议掌握度": 75
                }
              ]
            }
            ```
            
            注意：
            - **知识点匹配规则**：
              - 源知识点和依赖知识点必须使用完整的格式化标识：`教材版本-年级学期-章节-知识点名称`
              - 例如：`北师大版-初一上册-第一章-从三个方向看物体`
              - 必须与知识点列表中的格式化标识完全一致
            - **必须包含年级信息**：在输出依赖关系时，请同时输出源知识点和依赖知识点的年级，便于验证年级顺序
            - 依赖原因用中文简短说明，说明为什么存在这个依赖关系
            - 依赖强度：MUST（必须）、SHOULD（建议）、OPTIONAL（可选）
            - 建议掌握度：0-100的整数
            """, selectedKpsText, relatedKpsText);
    }
    
    /**
     * 解析AI返回的JSON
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
            }
        } else if (jsonContent.contains("```")) {
            int startIndex = jsonContent.indexOf("```") + 3;
            jsonContent = jsonContent.substring(startIndex);
            
            int endIndex = jsonContent.lastIndexOf("```");
            if (endIndex > 0) {
                jsonContent = jsonContent.substring(0, endIndex);
            }
        }
        
        jsonContent = jsonContent.trim();
        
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
     * 转换为RelationshipDTO
     */
    private RelationshipDTO convertToRelationshipDTO(
            JSONObject relJson, List<Neo4jKnowledgePoint> selectedKps, List<Neo4jKnowledgePoint> relatedKps) {
        
        String sourceIdentifier = relJson.getStr("源知识点标识");
        String targetIdentifier = relJson.getStr("依赖知识点标识");
        
        // 查找知识点
        Neo4jKnowledgePoint source = findKnowledgePointByIdentifier(sourceIdentifier, selectedKps);
        if (source == null) {
            source = findKnowledgePointByIdentifier(sourceIdentifier, relatedKps);
        }
        
        Neo4jKnowledgePoint target = findKnowledgePointByIdentifier(targetIdentifier, selectedKps);
        if (target == null) {
            target = findKnowledgePointByIdentifier(targetIdentifier, relatedKps);
        }
        
        if (source == null || target == null) {
            log.warn("无法找到匹配的知识点: sourceIdentifier={}, targetIdentifier={}", 
                sourceIdentifier, targetIdentifier);
            return null;
        }
        
        RelationshipDTO dto = new RelationshipDTO();
        dto.setSourceId(source.getId());
        dto.setSourceIdentifier(sourceIdentifier);
        dto.setSourceName(relJson.getStr("源知识点名称", source.getName()));
        dto.setSourceGrade(source.getGrade());
        
        dto.setTargetId(target.getId());
        dto.setTargetIdentifier(targetIdentifier);
        dto.setTargetName(relJson.getStr("依赖知识点名称", target.getName()));
        dto.setTargetGrade(target.getGrade());
        
        dto.setStrength(relJson.getStr("依赖强度"));
        dto.setReason(relJson.getStr("依赖原因"));
        dto.setSuggestedMastery(relJson.getInt("建议掌握度", 70));
        
        return dto;
    }
    
    /**
     * 获取前N个年级（包含当前年级）
     */
    private List<String> getPreviousGrades(String currentGrade, int previousCount) {
        List<String> result = new ArrayList<>();
        
        String[] gradeOrder = {
            "一年级", "二年级", "三年级", "四年级", "五年级", "六年级",
            "初一", "初二", "初三", "高一", "高二", "高三"
        };
        
        int currentIndex = -1;
        for (int i = 0; i < gradeOrder.length; i++) {
            if (gradeOrder[i].equals(currentGrade)) {
                currentIndex = i;
                break;
            }
        }
        
        if (currentIndex == -1) {
            result.add(currentGrade);
            return result;
        }
        
        int startIndex = Math.max(0, currentIndex - previousCount + 1);
        for (int i = startIndex; i <= currentIndex; i++) {
            result.add(gradeOrder[i]);
        }
        
        return result;
    }

    /**
     * 兼容不同 key 命名（knowledgePointId / knowledgepointid / knowledge_point_id）
     */
    private String extractKpId(Map<String, Object> row) {
        return StrUtil.firstNonBlank(
                StrUtil.nullToDefault((String) row.get("knowledgePointId"), ""),
                StrUtil.nullToDefault((String) row.get("knowledgepointid"), ""),
                StrUtil.nullToDefault((String) row.get("knowledge_point_id"), "")
        );
    }
}

