package com.business.integration.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import com.business.integration.dto.ImportConfirmBatchUpdateMetaRequest;
import com.business.integration.entity.Question;
import com.business.integration.entity.QuestionImportRecord;
import com.business.integration.entity.QuestionImportTemp;
import com.business.integration.entity.QuestionKnowledgePointType;
import com.business.integration.mapper.QuestionImportMapper;
import com.business.integration.mapper.QuestionImportTempMapper;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.mapper.QuestionKnowledgePointTypeMapper;
import com.business.integration.service.ai.AiTrainingFeedbackService;
import com.business.integration.vo.ChapterVO;
import com.business.integration.vo.ImportConfirmVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 导入确认服务
 * 
 * @author AI
 * @since 2025-11-06
 */
@Service
@Slf4j
public class ImportConfirmService {
    
    @Autowired
    private QuestionImportTempMapper tempMapper;
    
    @Autowired
    private QuestionImportMapper recordMapper;
    
    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private QuestionKnowledgePointTypeMapper questionKnowledgePointTypeMapper;

    @Autowired
    private ChapterService chapterService;

    @Autowired
    private AiTrainingFeedbackService aiTrainingFeedbackService;

    /**
     * 获取导入确认数据
     * 
     * @param recordId 导入记录ID
     * @return 确认数据
     */
    public ImportConfirmVO getImportConfirmData(Long recordId) {
        log.info("获取导入确认数据: recordId={}", recordId);
        
        // 查询导入记录
        QuestionImportRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new RuntimeException("导入记录不存在");
        }
        
        // 查询临时题目列表
        List<QuestionImportTemp> tempList = tempMapper.selectByImportRecordId(recordId);
        
        // 组装 VO
        ImportConfirmVO vo = new ImportConfirmVO();
        
        // 导入记录信息
        ImportConfirmVO.ImportRecordInfo recordInfo = new ImportConfirmVO.ImportRecordInfo();
        BeanUtils.copyProperties(record, recordInfo);
        
        // 如果 originalFileUrl 为空，使用 filePath 生成访问 URL
        if (recordInfo.getOriginalFileUrl() == null && record.getFilePath() != null) {
            // 将文件路径转换为可访问的 URL
            String filePath = record.getFilePath();
            log.info("原始文件路径: {}", filePath);
            
            // 规范化路径分隔符（将 Windows 的 \ 转换为 /）
            filePath = filePath.replace('\\', '/');
            
            // 查找 business-integration-uploads 之后的路径
            String relativePath = null;
            if (filePath.contains("business-integration-uploads/")) {
                relativePath = filePath.substring(filePath.indexOf("business-integration-uploads/") + "business-integration-uploads/".length());
            } else if (filePath.contains("business-integration-uploads")) {
                relativePath = filePath.substring(filePath.indexOf("business-integration-uploads") + "business-integration-uploads".length());
                // 移除开头的斜杠
                if (relativePath.startsWith("/")) {
                    relativePath = relativePath.substring(1);
                }
            } else if (filePath.contains("question-uploads")) {
                // 兼容旧的路径格式
                relativePath = filePath.substring(filePath.indexOf("question-uploads"));
            } else if (filePath.contains("mineru-temp")) {
                // 兼容 mineru-temp 目录
                relativePath = filePath.substring(filePath.indexOf("mineru-temp"));
            } else {
                // 无法识别，使用文件名
                relativePath = filePath.substring(filePath.lastIndexOf('/') + 1);
            }
            
            recordInfo.setOriginalFileUrl("/uploads/" + relativePath);
            log.info("生成的文件 URL: /uploads/{}", relativePath);
        } else if (recordInfo.getOriginalFileUrl() != null) {
            log.info("使用已有的文件 URL: {}", recordInfo.getOriginalFileUrl());
        } else {
            log.warn("⚠️ 文件路径为空，无法生成原始文件 URL");
        }
        
        vo.setImportRecord(recordInfo);
        
        // 临时题目列表
        List<ImportConfirmVO.TempQuestionVO> questionVOList = tempList.stream()
                .map(this::convertToVO)
                .collect(Collectors.toList());
        vo.setQuestions(questionVOList);
        
        log.info("成功获取导入确认数据: 题目数={}", questionVOList.size());
        return vo;
    }
    
    /**
     * 更新单个临时题目
     * 
     * @param recordId 导入记录ID
     * @param questionId 题目ID
     * @param vo 更新数据
     */
    public void updateTempQuestion(Long recordId, String questionId, ImportConfirmVO.TempQuestionVO vo) {
        log.info("更新临时题目: recordId={}, questionId={}", recordId, questionId);
        
        QuestionImportTemp temp = tempMapper.selectById(questionId);
        if (temp == null || !temp.getImportRecordId().equals(recordId)) {
            throw new RuntimeException("题目不存在或不属于该导入记录");
        }
        
        // 更新字段
        temp.setQuestionContent(vo.getQuestionContent());
        temp.setOptions(vo.getOptions() != null ? JSONUtil.toJsonStr(vo.getOptions()) : null);
        temp.setCorrectAnswer(vo.getCorrectAnswer());
        temp.setAnswerAnalysis(vo.getAnswerAnalysis());
        temp.setQuestionImagesPath(vo.getQuestionImagesPath() != null ? JSONUtil.toJsonStr(vo.getQuestionImagesPath()) : null);
        temp.setOptionsImagesPath(vo.getOptionsImagesPath() != null ? JSONUtil.toJsonStr(vo.getOptionsImagesPath()) : null);
        temp.setGrade(vo.getGrade());
        temp.setSubjectType(vo.getSubjectType());
        temp.setSemester(vo.getSemester());
        temp.setEdition(vo.getEdition());
        temp.setUnit(vo.getUnit());
        temp.setChapter(vo.getChapter());
        temp.setKnowledgePoint(vo.getKnowledgePoint());
        temp.setDifficultyLevel(vo.getDifficultyLevel());
        temp.setStatus(vo.getStatus());
        if (vo.getKnowledgePointTypes() != null && !vo.getKnowledgePointTypes().isEmpty()) {
            temp.setKnowledgePointTypes(JSONUtil.toJsonStr(vo.getKnowledgePointTypes()));
        } else {
            temp.setKnowledgePointTypes(null);
        }

        autoFillChapterInfo(temp);

        temp.setUpdatedTime(LocalDateTime.now());
        
        tempMapper.updateById(temp);
        log.info("临时题目更新成功");
    }
    
    /**
     * 批量确认并保存到正式题库
     * 
     * @param recordId 导入记录ID
     * @return 保存结果
     */
    @Transactional(rollbackFor = Exception.class)
    public ImportConfirmResult confirmAndSave(Long recordId) {
        log.info("开始批量确认并保存: recordId={}", recordId);
        
        // 查询所有临时题目
        List<QuestionImportTemp> tempList = tempMapper.selectByImportRecordId(recordId);

        // 查询导入记录以获取 AI 分析结果（其中包含 estimatedDurationSeconds）
        QuestionImportRecord record = recordMapper.selectById(recordId);
        Map<Integer, Integer> durationBySortOrder = extractEstimatedDurationMap(
                record != null ? record.getAnalysisResult() : null);
        
        int savedCount = 0;
        int deletedCount = 0;
        
        for (QuestionImportTemp temp : tempList) {
            if ("CONFIRMED".equals(temp.getStatus())) {
                // 根据题目在本次导入中的排序序号，取出对应的 AI 预估用时（秒）
                Integer estimatedDuration = durationBySortOrder.getOrDefault(
                        temp.getSortOrder() != null ? temp.getSortOrder() : 0, null);

                // 保存到正式题库
                Question question = convertToQuestion(temp, estimatedDuration);
                questionMapper.insert(question);
                saveKnowledgePointRelations(question, temp);
                aiTrainingFeedbackService.collectQuestionImportFeedback(record, temp, question);
                aiTrainingFeedbackService.collectKnowledgeLinkFeedback(record, temp, question);
                savedCount++;
            } else if ("DELETED".equals(temp.getStatus())) {
                deletedCount++;
            }
        }
        
        // 更新导入记录状态（防御性空指针检查）
        if (record != null) {
            record.setStatus("CONFIRMED");
            record.setSuccessQuestions(savedCount);  // 使用 successQuestions 存储确认的题目数
            record.setFailedQuestions(deletedCount);  // 使用 failedQuestions 存储删除的题目数
            record.setUpdatedTime(LocalDateTime.now());
            recordMapper.updateById(record);
        } else {
            log.warn("导入记录为空，无法更新状态: recordId={}", recordId);
        }
        
        log.info("批量确认完成: 保存{}道, 删除{}道", savedCount, deletedCount);
        
        ImportConfirmResult result = new ImportConfirmResult();
        result.setSavedCount(savedCount);
        result.setDeletedCount(deletedCount);
        result.setUpdatedRecordId(recordId);
        return result;
    }

    /**
     * 批量更新题型和知识点元数据
     *
     * @param request 批量更新请求
     */
    @Transactional(rollbackFor = Exception.class)
    public void batchUpdateMeta(ImportConfirmBatchUpdateMetaRequest request) {
        if (request == null || request.getRecordId() == null) {
            throw new IllegalArgumentException("recordId 不能为空");
        }
        Long recordId = request.getRecordId();
        log.info("批量更新题型/知识点元数据: recordId={}, tempQuestionIds={}",
                recordId,
                request.getTempQuestionIds() != null ? request.getTempQuestionIds().size() : 0);

        // 校验导入记录是否存在
        QuestionImportRecord record = recordMapper.selectById(recordId);
        if (record == null) {
            throw new RuntimeException("导入记录不存在");
        }

        // 构造知识点-题型组合 JSON（即使知识点为空，也允许仅批量设置题型）
        String knowledgePointTypesJson = null;
        if (request.getKnowledgePointIds() != null && !request.getKnowledgePointIds().isEmpty()
                && StrUtil.isNotBlank(request.getQuestionTypeId())) {
            List<ImportConfirmVO.KnowledgePointTypePair> pairs = new ArrayList<>();
            for (int i = 0; i < request.getKnowledgePointIds().size(); i++) {
                String kpId = request.getKnowledgePointIds().get(i);
                if (StrUtil.isBlank(kpId)) {
                    continue;
                }
                ImportConfirmVO.KnowledgePointTypePair pair = new ImportConfirmVO.KnowledgePointTypePair();
                pair.setKnowledgePointId(kpId);
                pair.setQuestionTypeId(request.getQuestionTypeId());
                if (request.getKnowledgePointNames() != null && i < request.getKnowledgePointNames().size()) {
                    pair.setKnowledgePointName(request.getKnowledgePointNames().get(i));
                }
                pair.setQuestionTypeName(request.getQuestionTypeName());
                pairs.add(pair);
            }
            if (!pairs.isEmpty()) {
                knowledgePointTypesJson = JSONUtil.toJsonStr(pairs);
            }
        }

        int affected;
        if (request.getTempQuestionIds() == null || request.getTempQuestionIds().isEmpty()) {
            // 对当前导入记录下的全部题目生效
            affected = tempMapper.batchUpdateMetaByRecordId(
                    recordId,
                    knowledgePointTypesJson
            );
        } else {
            // 仅对指定题目 ID 生效
            affected = tempMapper.batchUpdateMetaByIds(
                    recordId,
                    request.getTempQuestionIds(),
                    knowledgePointTypesJson
            );
        }

        log.info("批量更新题型/知识点元数据完成: recordId={}, affected={}", recordId, affected);
    }

    /**
     * 保存题目与知识点-题型的关联
     */
    private void saveKnowledgePointRelations(Question question, QuestionImportTemp temp) {
        if (temp == null || StrUtil.isBlank(temp.getKnowledgePointTypes())) {
            return;
        }

        try {
            List<ImportConfirmVO.KnowledgePointTypePair> pairs = JSONUtil.toList(
                    temp.getKnowledgePointTypes(),
                    ImportConfirmVO.KnowledgePointTypePair.class);
            if (pairs == null || pairs.isEmpty()) {
                return;
            }
            for (ImportConfirmVO.KnowledgePointTypePair pair : pairs) {
                if (pair == null || StrUtil.isBlank(pair.getKnowledgePointId()) || StrUtil.isBlank(pair.getQuestionTypeId())) {
                    continue;
                }
                QuestionKnowledgePointType relation = new QuestionKnowledgePointType();
                relation.setQuestionId(question.getId());
                relation.setKnowledgePointId(pair.getKnowledgePointId());
                relation.setQuestionTypeId(pair.getQuestionTypeId());
                questionKnowledgePointTypeMapper.insert(relation);
            }
        } catch (Exception e) {
            log.warn("保存题目与知识点-题型关联失败: questionId={}, error={}", question.getId(), e.getMessage());
        }
    }
    
    /**
     * 转换为 VO
     */
    private ImportConfirmVO.TempQuestionVO convertToVO(QuestionImportTemp temp) {
        ImportConfirmVO.TempQuestionVO vo = new ImportConfirmVO.TempQuestionVO();
        BeanUtils.copyProperties(temp, vo);
        
        // 解析 JSON 字符串为数组
        if (temp.getOptions() != null) {
            vo.setOptions(JSONUtil.toList(temp.getOptions(), String.class));
        }
        if (temp.getQuestionImagesPath() != null) {
            vo.setQuestionImagesPath(JSONUtil.toList(temp.getQuestionImagesPath(), String.class));
        }
        if (temp.getOptionsImagesPath() != null) {
            vo.setOptionsImagesPath(JSONUtil.toList(temp.getOptionsImagesPath(), String.class));
        }
        if (StrUtil.isNotBlank(temp.getKnowledgePointTypes())) {
            vo.setKnowledgePointTypes(JSONUtil.toList(
                    temp.getKnowledgePointTypes(),
                    ImportConfirmVO.KnowledgePointTypePair.class));
        } else {
            vo.setKnowledgePointTypes(new ArrayList<>());
        }
        
        return vo;
    }
    
    /**
     * 转换为正式题目
     */
    private Question convertToQuestion(QuestionImportTemp temp, Integer estimatedDurationSeconds) {
        Question question = new Question();
        question.setId(UUID.randomUUID().toString().replace("-", ""));
        question.setQuestionContent(temp.getQuestionContent());
        // TODO: 后续可在确认界面增加题型字段，这里暂时保持默认单选题
        question.setQuestionType("SINGLE_CHOICE");
        question.setOptions(temp.getOptions());
        question.setCorrectAnswer(temp.getCorrectAnswer());
        question.setAnswerAnalysis(temp.getAnswerAnalysis());
        question.setQuestionImagesPath(temp.getQuestionImagesPath());
        question.setOptionsImagesPath(temp.getOptionsImagesPath());
        question.setGrade(temp.getGrade());
        question.setSubjectType(temp.getSubjectType());
        question.setSemester(temp.getSemester());
        question.setEdition(temp.getEdition());
        question.setUnit(temp.getUnit());
        question.setChapter(temp.getChapter());
        question.setKnowledgePoint(temp.getKnowledgePoint());
        question.setDifficultyLevel(temp.getDifficultyLevel());
        question.setSource("导入");

        // ⭐ 使用解析阶段 AI 返回的 estimatedDurationSeconds 作为预估用时
        if (estimatedDurationSeconds != null && estimatedDurationSeconds > 0) {
            question.setEstimatedDuration(estimatedDurationSeconds);
            question.setActualDuration(estimatedDurationSeconds);
            log.info("导入题目 {} 使用解析阶段 AI 预估用时: {} 秒", question.getId(), estimatedDurationSeconds);
        } else {
            log.info("导入题目 {} 未从解析结果中获取到预估用时，将保持空值", question.getId());
        }

        question.setCreatedTime(LocalDateTime.now());
        question.setUpdatedTime(LocalDateTime.now());
        return question;
    }

    /**
     * 从导入记录的 analysisResult 中提取每道题的 estimatedDurationSeconds
     * key 为题目在本次导入中的排序序号（sortOrder），value 为预估用时（秒）
     */
    private Map<Integer, Integer> extractEstimatedDurationMap(String analysisResult) {
        Map<Integer, Integer> map = new HashMap<>();
        if (StrUtil.isBlank(analysisResult)) {
            log.warn("导入记录 analysisResult 为空，无法提取 estimatedDurationSeconds");
            return map;
        }
        try {
            String jsonContent = analysisResult.trim();
            if (jsonContent.contains("```json")) {
                // 去掉 Markdown 代码块标记
                int start = jsonContent.indexOf("```json") + 7;
                int end = jsonContent.indexOf("```", start);
                if (end > start) {
                    jsonContent = jsonContent.substring(start, end).trim();
                }
            }
            JSONArray array = JSONUtil.parseArray(jsonContent);
            for (int i = 0; i < array.size(); i++) {
                JSONObject obj = array.getJSONObject(i);
                Integer est = obj.getInt("estimatedDurationSeconds");
                if (est != null && est > 0) {
                    // sortOrder 从 1 开始计数
                    map.put(i + 1, est);
                }
            }
            log.info("从 analysisResult 中提取到 {} 条 estimatedDurationSeconds 映射", map.size());
        } catch (Exception e) {
            log.warn("从 analysisResult 提取 estimatedDurationSeconds 失败: {}", e.getMessage());
        }
        return map;
    }

    /**
     * 根据知识点自动匹配章节、教材版本等信息
     */
    private void autoFillChapterInfo(QuestionImportTemp temp) {
        if (StrUtil.isBlank(temp.getKnowledgePointTypes())) {
            return;
        }
        try {
            List<ImportConfirmVO.KnowledgePointTypePair> pairs = JSONUtil.toList(
                    temp.getKnowledgePointTypes(),
                    ImportConfirmVO.KnowledgePointTypePair.class);
            if (pairs == null || pairs.isEmpty()) {
                return;
            }
            ChapterVO matchedChapter = null;
            for (ImportConfirmVO.KnowledgePointTypePair pair : pairs) {
                if (StrUtil.isBlank(pair.getKnowledgePointId())) {
                    continue;
                }
                List<ChapterVO> chapters = chapterService.getChaptersByKnowledgePoint(pair.getKnowledgePointId());
                if (chapters == null || chapters.isEmpty()) {
                    continue;
                }
                matchedChapter = selectBestChapter(chapters, temp.getGrade(), temp.getSubjectType(), temp.getSemester());
                if (matchedChapter != null) {
                    break;
                }
            }
            if (matchedChapter != null) {
                if (StrUtil.isBlank(temp.getGrade()) && StrUtil.isNotBlank(matchedChapter.getGrade())) {
                    temp.setGrade(matchedChapter.getGrade());
                }
                if (StrUtil.isBlank(temp.getSubjectType()) && StrUtil.isNotBlank(matchedChapter.getSubjectType())) {
                    temp.setSubjectType(matchedChapter.getSubjectType());
                }
                if (StrUtil.isBlank(temp.getSemester()) && StrUtil.isNotBlank(matchedChapter.getSemester())) {
                    temp.setSemester(matchedChapter.getSemester());
                }
                temp.setEdition(StrUtil.isNotBlank(matchedChapter.getEdition()) ? matchedChapter.getEdition() : temp.getEdition());
                temp.setUnit(matchedChapter.getChapterName());
                temp.setChapter(matchedChapter.getName());
            }
        } catch (Exception e) {
            log.warn("自动匹配章节信息失败: {}", e.getMessage());
        }
    }

    private ChapterVO selectBestChapter(List<ChapterVO> chapters, String grade, String subjectType, String semester) {
        for (ChapterVO chapter : chapters) {
            if (StrUtil.equals(chapter.getGrade(), grade)
                && StrUtil.equals(chapter.getSubjectType(), subjectType)
                && (StrUtil.isBlank(semester) || StrUtil.equals(chapter.getSemester(), semester))) {
                return chapter;
            }
        }
        for (ChapterVO chapter : chapters) {
            if (StrUtil.equals(chapter.getGrade(), grade)
                && StrUtil.equals(chapter.getSubjectType(), subjectType)) {
                return chapter;
            }
        }
        return chapters.isEmpty() ? null : chapters.get(0);
    }
    
    /**
     * 确认结果
     */
    @lombok.Data
    public static class ImportConfirmResult {
        private Integer savedCount;
        private Integer deletedCount;
        private Long updatedRecordId;
    }
}

