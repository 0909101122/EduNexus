package com.business.integration.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.business.integration.dto.QuestionDTO;
import com.business.integration.dto.QuestionImportPreviewDTO;
import com.business.integration.dto.QuestionBatchSaveRequest;
import com.business.integration.entity.*;
import com.business.integration.mapper.AiModelMapper;
import com.business.integration.mapper.AiProviderMapper;
import com.business.integration.mapper.ConfigMapper;
import com.business.integration.mapper.QuestionImportMapper;
import com.business.integration.mapper.QuestionImportTempMapper;
import com.business.integration.mapper.QuestionMapper;
import com.business.integration.neo4j.entity.KnowledgePointQuestionType;
import com.business.integration.neo4j.entity.Neo4jKnowledgePoint;
import com.business.integration.neo4j.repository.Neo4jKnowledgePointRepository;
import com.business.integration.neo4j.repository.KnowledgePointQuestionTypeRepository;
import com.business.integration.vo.QuestionImportVO;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.web.multipart.MultipartFile;

import org.apache.poi.xwpf.usermodel.*;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import com.business.integration.common.util.SecurityUtils;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 题库录入服务
 */
@Service
@Slf4j
public class QuestionImportService {

    @Autowired
    private QuestionImportMapper importMapper;

    @Autowired
    private QuestionBankService questionBankService;

    @Autowired
    private AiProviderMapper aiProviderMapper;

    @Autowired
    private AiModelMapper aiModelMapper;

    @Autowired
    private ConfigMapper configMapper;

    @Autowired
    private AiService aiService;

    @Autowired
    private Neo4jKnowledgePointRepository neo4jKpRepository;

    @Autowired
    private KnowledgePointQuestionTypeRepository knowledgePointQuestionTypeRepository;

    @Autowired
    private Neo4jQuestionSyncService neo4jQuestionSyncService;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private QuestionImportTempMapper tempMapper;

    @Autowired
    private MarkdownConvertService markdownConvertService;

    @Autowired
    private LocalImageStorageService imageStorageService;

    @Autowired
    private ApplicationContext applicationContext;

    @Value("${file.upload.path:}")
    private String uploadPath;

    /**
     * 上传文件并创建导入记录
     */
    @Transactional
    public QuestionImportVO uploadFile(MultipartFile file,
                                       String grade,
                                       String subjectType,
                                       String semester,
                                       String edition,
                                       String remark,
                                       String sourceQuestionType,
                                       String targetQuestionType,
                                       Boolean hasAnswer,
                                       Boolean hasAnalysis,
                                       Boolean needAiQuestionType,
                                       Boolean needAiKnowledgePoint,
                                       Boolean forceConvertBlankToChoice) {
        try {
            // 保存文件
            String fileName = file.getOriginalFilename();
            String fileType = getFileExtension(fileName);
            Long fileSize = file.getSize();

            // 生成唯一文件名
            String uniqueFileName = generateUniqueFileName(fileName);
            
            // 确定上传目录（如果未配置，使用系统临时目录）
            String uploadDirectory = uploadPath;
            if (uploadDirectory == null || uploadDirectory.trim().isEmpty()) {
                uploadDirectory = System.getProperty("java.io.tmpdir") + File.separator + "question-uploads";
            }
            
            // 转换为绝对路径
            File uploadDirFile = new File(uploadDirectory);
            if (!uploadDirFile.isAbsolute()) {
                uploadDirFile = uploadDirFile.getAbsoluteFile();
            }
            
            // 创建目录
            if (!uploadDirFile.exists()) {
                boolean created = uploadDirFile.mkdirs();
                if (created) {
                    log.info("创建上传目录: {}", uploadDirFile.getAbsolutePath());
                } else {
                    throw new IOException("无法创建上传目录: " + uploadDirFile.getAbsolutePath());
                }
            }

            // 保存文件
            File destFile = new File(uploadDirFile, uniqueFileName);
            file.transferTo(destFile);
            log.info("文件上传成功: {}", destFile.getAbsolutePath());

            // 创建导入记录
            QuestionImportRecord record = new QuestionImportRecord();
            record.setFileName(fileName);
            record.setFilePath(destFile.getAbsolutePath());
            record.setFileSize(fileSize);
            record.setFileType(fileType);
            record.setGrade(grade);
            record.setSubjectType(subjectType);
            record.setSemester(semester);  // ⭐ 学期（用于 AI 上下文，题目最终属性在确认界面配置）
            record.setEdition(edition);
            record.setSourceQuestionType(sourceQuestionType);
            record.setTargetQuestionType(targetQuestionType);
            record.setHasAnswer(Boolean.TRUE.equals(hasAnswer));
            record.setHasAnalysis(Boolean.TRUE.equals(hasAnalysis));
            record.setNeedAiQuestionType(Boolean.TRUE.equals(needAiQuestionType));
            record.setNeedAiKnowledgePoint(Boolean.TRUE.equals(needAiKnowledgePoint));
            record.setForceConvertBlankToChoice(Boolean.TRUE.equals(forceConvertBlankToChoice));
            // 记录当前操作人（上传者）
            record.setCreatedBy(SecurityUtils.getCurrentUserId());
            record.setStatus("PENDING");
            record.setProgress(0);
            record.setTotalQuestions(0);
            record.setSuccessQuestions(0);
            record.setFailedQuestions(0);
            record.setRemark(remark);

            importMapper.insert(record);

            return convertToVO(record);
        } catch (IOException e) {
            log.error("文件上传失败", e);
            throw new RuntimeException("文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 开始分析文件
     */
    @Transactional(rollbackFor = Exception.class)
    public void startAnalysis(Long recordId) {
        QuestionImportRecord record = importMapper.selectById(recordId);
        if (record == null) {
            throw new RuntimeException("导入记录不存在");
        }

        try {
            // 更新状态为处理中，并获取 AI 配置信息
            record.setStatus("PROCESSING");
            record.setProgress(10);
            record.setUpdatedTime(LocalDateTime.now());
            
            // 获取当前使用的 AI 配置（从 ai-privacy 中读取）
            String[] aiConfig = getAiConfigInfo();
            if (aiConfig != null && aiConfig.length >= 2) {
                 record.setAiProviderId(aiConfig[0]);
                record.setAiModelId(aiConfig[1]);
                log.info("使用 AI 配置: providerId={}, modelId={}", aiConfig[0], aiConfig[1]);
            }
            
            importMapper.updateById(record);

            // 读取文件内容
            System.out.println("========== 准备读取文件: " + record.getFilePath() + " ==========");
            log.error("========== 准备读取文件（ERROR级别）: {} ==========", record.getFilePath());
            
            String fileContent = readFileContent(record.getFilePath(), record.getFileType());
            
            System.out.println("========== 文件读取完成，长度: " + fileContent.length() + " ==========");
            log.error("========== 文件读取完成（ERROR级别），长度: {} ==========", fileContent.length());
            log.info("📄 Markdown 内容预览（前1000字符）: {}", fileContent.substring(0, Math.min(1000, fileContent.length())));
            
            // ⭐ 检查是否包含图片引用
            if (fileContent.contains("![](")) {
                log.info("✅ Markdown 包含图片引用");
            } else {
                log.warn("⚠️ Markdown 不包含图片引用（可能是纯文本或格式不标准）");
            }

            // 更新进度
            record.setProgress(30);
            importMapper.updateById(record);

            // ⭐ 验证必填参数：必须有学科信息才能进行AI分析
            if (record.getSubjectType() == null || record.getSubjectType().trim().isEmpty()) {
                throw new RuntimeException("学科信息缺失，无法进行AI分析。请重新上传并指定学科。");
            }

            // ⭐ 统一使用增强版 AI 分析（从Neo4j获取知识点）
            log.info("使用增强版 AI 分析（从Neo4j获取知识点列表）");
            
            // ⭐ 构建验证映射表（questionTypeId -> Set<knowledgePointId>），用于验证 AI 返回的数据
            Map<String, Set<String>> validQuestionTypeMap = new HashMap<>();
            boolean needAiQuestionType = Boolean.TRUE.equals(record.getNeedAiQuestionType());
            boolean needAiKnowledgePoint = Boolean.TRUE.equals(record.getNeedAiKnowledgePoint());
            Map<String, KnowledgePointInfo> knowledgePointInfoMap = new HashMap<>();
            if (needAiQuestionType || needAiKnowledgePoint) {
                List<KnowledgePointInfo> knowledgePoints = getKnowledgePointsByGradeAndSubject(
                    record.getGrade(),
                    record.getSubjectType(),
                    record.getSemester(),
                    record.getEdition(),
                    true
                );
                for (KnowledgePointInfo kp : knowledgePoints) {
                    knowledgePointInfoMap.put(kp.getId(), kp);
                    if (kp.getQuestionTypes() != null) {
                        for (KnowledgePointInfo.QuestionTypeInfo typeInfo : kp.getQuestionTypes()) {
                            validQuestionTypeMap.computeIfAbsent(typeInfo.getId(), k -> new HashSet<>()).add(kp.getId());
                        }
                    }
                }
                log.info("✅ 构建验证映射表完成，题型数量: {}, 用于严格验证 AI 返回的题型和知识点组合", validQuestionTypeMap.size());
            }
            
            String analysisResult = analyzeQuestionsEnhanced(fileContent, record);
            
            record.setAnalysisResult(analysisResult);
            record.setProgress(60);
            importMapper.updateById(record);

            // ⭐ 保存 MineRu 提取的图片到本地
            List<String> savedImageUrls = saveMineRuImages();
            log.info("✅ 图片保存完成，共 {} 张", savedImageUrls.size());

            // 解析并保存题目（传递图片路径和验证映射表）
            int[] counts = parseAndSaveQuestions(analysisResult, record, savedImageUrls, validQuestionTypeMap, knowledgePointInfoMap);
            record.setTotalQuestions(counts[0]);
            record.setSuccessQuestions(counts[1]);
            record.setFailedQuestions(counts[2]);
            record.setProgress(100);
            
            // ⭐ 根据解析结果判断状态
            if (counts[0] == 0) {
                // 没有解析到任何题目，标记为失败
                record.setStatus("FAILED");
                record.setErrorMessage("AI 返回的内容无法解析或没有题目");
                log.warn("⚠️ 题库录入失败: 未解析到任何题目, recordId={}", recordId);
            } else if (counts[1] == 0) {
                // 解析到题目但全部保存失败
                record.setStatus("FAILED");
                record.setErrorMessage("所有题目保存失败");
                log.warn("⚠️ 题库录入失败: 所有题目保存失败, recordId={}", recordId);
            } else if (counts[2] > 0) {
                // 部分成功部分失败 - 改为 PARSED，等待确认
                record.setStatus("PARSED");
                log.info("⚠️ 题库录入部分成功，等待确认: total={}, success={}, failed={}, recordId={}",
                        counts[0], counts[1], counts[2], recordId);
            } else {
                // 全部成功 - 改为 PARSED，等待确认
                record.setStatus("PARSED");
                log.info("✅ 题库录入完全成功: total={}, success={}, recordId={}",
                        counts[0], counts[1], recordId);
            }
            
            record.setUpdatedTime(LocalDateTime.now());
            importMapper.updateById(record);

            log.info("题库录入完成: recordId={}, status={}, total={}, success={}, failed={}",
                    recordId, record.getStatus(), counts[0], counts[1], counts[2]);

        } catch (Exception e) {
            log.error("Import analysis failed: recordId=" + recordId, e);
            e.printStackTrace();
            System.err.println("============ Error Info ============");
            System.err.println("Error Type: " + e.getClass().getName());
            System.err.println("Error Message: " + e.getMessage());
            System.err.println("====================================");
            
            String errorMsg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            if (errorMsg.length() > 500) {
                errorMsg = errorMsg.substring(0, 500);
            }
            
            // Update failure status
            updateImportFailure(recordId, errorMsg);
        }
    }

    /**
     * Update import failure status
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateImportFailure(Long recordId, String errorMessage) {
        QuestionImportRecord record = importMapper.selectById(recordId);
        if (record != null) {
            record.setStatus("FAILED");
            record.setErrorMessage(truncateErrorMessage(errorMessage));
            record.setProgress(0);
            record.setUpdatedTime(LocalDateTime.now());
            importMapper.updateById(record);
            log.info("Marked as FAILED: recordId={}", recordId);
        }
    }

    /**
     * Truncate error message (keep first 500 characters)
     */
    private String truncateErrorMessage(String message) {
        if (message == null) {
            return null;
        }
        if (message.length() > 500) {
            return message.substring(0, 500) + "...";
        }
        return message;
    }

    /**
     * 更新导入记录的状态和进度
     * 用于立即反映状态变化到前端
     */
    public void updateRecordStatus(QuestionImportRecord record) {
        try {
            importMapper.updateById(record);
            log.info("已更新导入记录状态: recordId={}, status={}, progress={}", 
                    record.getId(), record.getStatus(), record.getProgress());
        } catch (Exception e) {
            log.error("更新导入记录状态时出错: recordId=" + record.getId(), e);
        }
    }

    /**
     * 保存 MineRu 解析结果到类变量（用于后续保存图片）
     */
    private MarkdownConvertService.ConvertResult currentConvertResult;
    
    /**
     * CDN URL 到本地 URL 的映射（用于替换 AI 返回的图片引用）
     */
    private Map<String, String> cdnToLocalUrlMapping = new HashMap<>();
    
    /**
     * 从题目内容中提取 Markdown 图片引用的完整 URL
     * @param questionContent 题目内容（可能包含 ![](/uploads/questions/images/20251104/hash1.jpg) 这样的引用）
     * @return 图片 URL 列表
     */
    private List<String> extractImageFilenames(String questionContent) {
        List<String> imageUrls = new ArrayList<>();
        
        if (questionContent == null || questionContent.trim().isEmpty()) {
            return imageUrls;
        }
        
        // ⭐ 正则匹配：![](任意 URL) - 提取完整的 URL
        // 支持本地 URL（/uploads/...）和 CDN URL（https://...）
        Pattern pattern = Pattern.compile("!\\[\\]\\(([^)]+)\\)");
        Matcher matcher = pattern.matcher(questionContent);
        
        while (matcher.find()) {
            String url = matcher.group(1);  // 提取完整 URL
            imageUrls.add(url);
            log.debug("✅ 从题目中提取到图片 URL: {}", url);
        }
        
        if (!imageUrls.isEmpty()) {
            log.info("📸 题目包含 {} 张图片引用", imageUrls.size());
        }
        
        return imageUrls;
    }
    
    /**
     * 根据图片 URL，从完整列表中筛选存在的图片
     * @param imageUrls 题目中引用的图片 URL 列表
     * @param allImageUrls 所有图片的 URL 列表（saveMineRuImages 返回的）
     * @return 筛选后的图片 URL 列表（只返回实际存在的）
     */
    private List<String> filterImageUrls(List<String> imageUrls, List<String> allImageUrls) {
        if (imageUrls == null || imageUrls.isEmpty() || allImageUrls == null || allImageUrls.isEmpty()) {
            return new ArrayList<>();
        }
        
        List<String> filtered = new ArrayList<>();
        
        for (String url : imageUrls) {
            // ⭐ 直接检查 URL 是否在保存的列表中
            if (allImageUrls.contains(url)) {
                filtered.add(url);
                log.debug("✅ 匹配图片 URL: {}", url);
            } else {
                log.warn("⚠️ 图片 URL 不在已保存列表中: {}", url);
            }
        }
        
        if (!filtered.isEmpty()) {
            log.info("🎯 从 {} 张图片中筛选出 {} 张匹配的图片", allImageUrls.size(), filtered.size());
        }
        
        return filtered;
    }
    
    /**
     * 保存题目图片路径到数据库
     * @param questionId 题目 ID
     * @param imageUrls 图片 URL 列表
     */
    private void saveQuestionImages(String questionId, List<String> imageUrls) {
        try {
            // 构建图片路径 JSON
            JSONObject imagesData = new JSONObject();
            JSONArray imagesArray = new JSONArray();
            
            for (int i = 0; i < imageUrls.size(); i++) {
                JSONObject imgObj = new JSONObject();
                imgObj.set("id", "img_" + (i + 1));
                imgObj.set("filename", "image_" + (i + 1) + ".png");
                imgObj.set("path", imageUrls.get(i));
                imagesArray.add(imgObj);
            }
            
            imagesData.set("images", imagesArray);
            String questionImagesPath = imagesData.toString();
            
            // 更新数据库
            Question question = questionMapper.selectById(questionId);
            if (question != null) {
                question.setQuestionImagesPath(questionImagesPath);
                questionMapper.updateById(question);
                log.info("✅ 题目 {} 的图片路径已保存到数据库: {}", questionId, questionImagesPath);
            } else {
                log.warn("⚠️ 题目 {} 不存在，无法保存图片路径", questionId);
            }
        } catch (Exception e) {
            log.error("❌ 保存题目 {} 的图片路径失败", questionId, e);
        }
    }
    
    /**
     * 保存 MineRu 提取的图片到本地，并返回访问 URL 列表
     * 同时建立 CDN URL 到本地 URL 的映射关系
     */
    private List<String> saveMineRuImages() {
        if (currentConvertResult == null || currentConvertResult.getImages() == null) {
            return new ArrayList<>();
        }
        
        List<String> imageUrls = new ArrayList<>();
        List<MarkdownConvertService.Image> images = currentConvertResult.getImages();
        String originalMarkdown = currentConvertResult.getMarkdown();
        
        if (images.isEmpty()) {
            log.info("没有图片需要保存");
            return imageUrls;
        }
        
        // 清空映射表（每次导入重新建立）
        cdnToLocalUrlMapping.clear();
        
        try {
            // 创建图片保存目录：uploads/questions/images/YYYYMMDD/
            String dateDir = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            
            // 确定上传目录（如果未配置，使用系统临时目录）
            String baseUploadPath = uploadPath;
            if (baseUploadPath == null || baseUploadPath.trim().isEmpty()) {
                baseUploadPath = System.getProperty("user.home") + File.separator + "business-integration-uploads";
            }
            
            String imagesDir = baseUploadPath + File.separator + "questions" + File.separator + "images" + File.separator + dateDir;
            File dir = new File(imagesDir);
            if (!dir.exists()) {
                dir.mkdirs();
                log.info("✅ 创建图片目录: {}", imagesDir);
            }
            
            // 保存每张图片（保持原文件名，不改名）
            for (MarkdownConvertService.Image image : images) {
                try {
                    // ⭐ 保持原文件名（哈希值）
                    String originalFilename = image.getFilename();
                    String filePath = imagesDir + File.separator + originalFilename;
                    
                    // 将图片内容写入文件
                    byte[] imageBytes = image.getContent().getBytes(StandardCharsets.ISO_8859_1);
                    Files.write(Paths.get(filePath), imageBytes);
                    
                    // 生成本地访问 URL
                    String localUrl = "/uploads/questions/images/" + dateDir + "/" + originalFilename;
                    imageUrls.add(localUrl);
                    
                    // ⭐ 建立映射关系：CDN URL → 本地 URL
                    // 从原始 Markdown 中查找包含该文件名的 CDN URL
                    String cdnUrl = extractCdnUrl(originalMarkdown, originalFilename);
                    if (cdnUrl != null) {
                        cdnToLocalUrlMapping.put(cdnUrl, localUrl);
                        log.info("📍 CDN映射: {} → {}", 
                            cdnUrl.substring(Math.max(0, cdnUrl.length() - 30)), localUrl);
                    } else {
                        log.warn("⚠️  未找到 CDN URL，文件名: {}", originalFilename);
                    }
                    
                    // 同时建立相对路径映射（兼容性）
                    String relativePath1 = "images/" + originalFilename;
                    cdnToLocalUrlMapping.put(relativePath1, localUrl);
                    log.debug("📍 相对路径映射: {} → {}", relativePath1, localUrl);
                    
                    log.info("✅ 保存图片: {} ({}KB) → {}", originalFilename, imageBytes.length / 1024, localUrl);
                } catch (Exception e) {
                    log.error("❌ 保存图片失败: {}", image.getFilename(), e);
                }
            }
            
            log.info("✅ 共保存 {} 张图片，建立 {} 个映射关系", imageUrls.size(), cdnToLocalUrlMapping.size());
            
        } catch (Exception e) {
            log.error("❌ 保存图片失败", e);
        }
        
        return imageUrls;
    }
    
    /**
     * 从 Markdown 中提取包含指定文件名的 CDN URL
     * @param markdown 原始 Markdown 内容
     * @param filename 文件名（如 hash1.jpg）
     * @return CDN URL（如 https://cdn-mineru.../hash1.jpg）
     */
    private String extractCdnUrl(String markdown, String filename) {
        if (markdown == null || filename == null) {
            return null;
        }
        
        // ⭐ 尝试多种格式匹配
        
        // 1. 标准格式：![](https://...文件名)
        String pattern1 = "!\\[\\]\\((https://[^)]*/" + Pattern.quote(filename) + ")\\)";
        Pattern regex1 = Pattern.compile(pattern1);
        Matcher matcher1 = regex1.matcher(markdown);
        if (matcher1.find()) {
            String url = matcher1.group(1);
            log.debug("✅ 提取 CDN URL (格式1): {}", url);
            return url;
        }
        
        // 2. 带 alt 文本：![alt](https://...文件名)
        String pattern2 = "!\\[[^\\]]*\\]\\((https://[^)]*/" + Pattern.quote(filename) + ")\\)";
        Pattern regex2 = Pattern.compile(pattern2);
        Matcher matcher2 = regex2.matcher(markdown);
        if (matcher2.find()) {
            String url = matcher2.group(1);
            log.debug("✅ 提取 CDN URL (格式2): {}", url);
            return url;
        }
        
        // 3. 简化匹配：直接查找包含文件名的 URL（不限制 Markdown 格式）
        String pattern3 = "(https://[^\\s\"'<>()]*/" + Pattern.quote(filename) + ")";
        Pattern regex3 = Pattern.compile(pattern3);
        Matcher matcher3 = regex3.matcher(markdown);
        if (matcher3.find()) {
            String url = matcher3.group(1);
            log.debug("✅ 提取 CDN URL (格式3): {}", url);
            return url;
        }
        
        log.warn("⚠️ 未能从 Markdown 中提取 CDN URL: filename={}", filename);
        log.debug("Markdown 内容（前500字符）: {}", markdown.substring(0, Math.min(500, markdown.length())));
        
        return null;
    }
    
    /**
     * 替换题目内容中的相对路径为本地 URL
     * @param content 题目内容（可能包含相对路径，如 images/hash.jpg）
     * @return 替换后的内容（本地 URL）
     */
    private String replaceCdnUrlsWithLocal(String content) {
        if (content == null || content.trim().isEmpty()) {
            return content;
        }
        
        String result = content;
        int replacedCount = 0;
        
        // 遍历所有相对路径映射，进行替换
        for (Map.Entry<String, String> entry : cdnToLocalUrlMapping.entrySet()) {
            String relativePath = entry.getKey();
            String localUrl = entry.getValue();
            
            // 替换 ![](images/hash.jpg) → ![](/uploads/.../hash.jpg)
            String pattern = "!\\[\\]\\(" + Pattern.quote(relativePath) + "\\)";
            String replacement = "![](" + localUrl + ")";
            
            if (result.contains(relativePath)) {
                result = result.replaceAll(pattern, Matcher.quoteReplacement(replacement));
                replacedCount++;
                log.debug("🔄 替换: {} → {}", relativePath, localUrl);
            }
        }
        
        if (replacedCount > 0) {
            log.info("🔄 替换了 {} 个相对路径为本地 URL", replacedCount);
        }
        
        return result;
    }
    
    /**
     * 读取文件内容
     */
    
    private String readFileContent(String filePath, String fileType) throws IOException {
        File file = new File(filePath);
        if (!file.exists()) {
            throw new RuntimeException("文件不存在: " + filePath);
        }

        log.info("开始读取文件: path={}, type={}, size={} bytes", filePath, fileType, file.length());

        // ✅ 强制所有文件都通过 MineRu API 解析
        // MineRu 会自动处理所有格式：
        //   - PDF、Word、Excel、PPT
        //   - JPG、PNG、GIF、WEBP 等图片
        // MineRu 返回：
        //   - Markdown 格式的内容
        //   - 图片与文字一一对应
        //   - 无需其他处理
        
        log.info("📄 调用 MineRu API 解析文件（强制）: {}", fileType.toUpperCase());
        MarkdownConvertService.ConvertResult convertResult = 
            markdownConvertService.convertFileToMarkdown(file);
        
        if (!convertResult.isSuccess()) {
            // ❌ MineRu 解析失败 - 直接抛异常，不降级
            String errorMsg = "MineRu API 解析失败: " + convertResult.getMessage() +
                            "\n请确保：\n" +
                            "  1. MineRu API 配置正确（API Key、Service URL）\n" +
                            "  2. 网络连接正常\n" +
                            "  3. 文件格式支持（PDF、Word、Excel、PPT、图片等）";
            log.error("❌ {}", errorMsg);
            throw new RuntimeException(errorMsg);
        }
        
        // ✅ MineRu 成功解析 - 保存结果供后续使用
        this.currentConvertResult = convertResult;
        String markdown = convertResult.getMarkdown();
        int imageCount = convertResult.getImages().size();
        
        log.info("✅ MineRu 解析成功: {} 字符，包含 {} 张图片", 
            markdown.length(), imageCount);
        
        // ⭐ 不修改 Markdown，保持 CDN URL 原样
        // AI 会看到原始的图片引用，后端再统一替换 URL
        log.info("📄 Markdown 将保持原始格式发送给 AI（包含 CDN URL）");
        
        return markdown;
    }

    /**
     * 提取 Word (.docx) 文档内容（增强版）
     * 支持：段落、表格、文本框、公式（转文本）
     */
    private String extractWordContent(File file) throws IOException {
        StringBuilder content = new StringBuilder();
        
        try (FileInputStream fis = new FileInputStream(file);
             XWPFDocument document = new XWPFDocument(fis)) {
            
            log.info("📄 开始提取 Word 文档内容");
            log.debug("- 段落数: {}", document.getParagraphs().size());
            log.debug("- 表格数: {}", document.getTables().size());
            
            // 1. 提取所有段落的文本（包括公式）
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                String paragraphText = extractParagraphWithFormulas(paragraph);
                if (paragraphText != null && !paragraphText.trim().isEmpty()) {
                    content.append(paragraphText).append("\n");
                }
            }
            
            // 2. 提取所有表格内容
            for (XWPFTable table : document.getTables()) {
                content.append("\n[表格]\n");
                for (XWPFTableRow row : table.getRows()) {
                    StringBuilder rowContent = new StringBuilder();
                    for (XWPFTableCell cell : row.getTableCells()) {
                        String cellText = cell.getText().trim();
                        if (!cellText.isEmpty()) {
                            rowContent.append(cellText).append(" | ");
                        }
                    }
                    if (rowContent.length() > 0) {
                        content.append(rowContent.toString()).append("\n");
                    }
                }
                content.append("[/表格]\n\n");
            }
            
            log.info("✅ Word 内容提取完成，总字符数: {}", content.length());
            log.debug("内容预览（前300字符）: {}", 
                    content.length() > 300 ? content.substring(0, 300) + "..." : content.toString());
            
        } catch (Exception e) {
            log.error("❌ 提取 Word 文档内容失败: {}", e.getMessage(), e);
            throw new IOException("提取 Word 文档内容失败: " + e.getMessage());
        }
        
        return content.toString();
    }
    
    /**
     * 提取段落文本（包括公式和图片的标记）
     */
    private String extractParagraphWithFormulas(XWPFParagraph paragraph) {
        StringBuilder text = new StringBuilder();
        
        for (XWPFRun run : paragraph.getRuns()) {
            // 获取普通文本
            String runText = run.getText(0);
            if (runText != null && !runText.trim().isEmpty()) {
                text.append(runText);
            }
            
            // 检查图片（嵌入式图片）
            if (run.getEmbeddedPictures() != null && !run.getEmbeddedPictures().isEmpty()) {
                text.append(" [图片] ");
                log.debug("检测到嵌入图片");
            }
        }
        
        // 简单检测：如果段落包含数学符号，可能有公式
        String paragraphText = paragraph.getText();
        if (containsMathSymbols(paragraphText)) {
            log.debug("段落可能包含数学公式: {}", paragraphText.substring(0, Math.min(50, paragraphText.length())));
        }
        
        return text.toString();
    }
    
    /**
     * 检测文本是否包含常见数学符号
     */
    private boolean containsMathSymbols(String text) {
        if (text == null) return false;
        // 检测常见数学符号：分数线、根号、平方、积分等
        return text.contains("√") || text.contains("∫") || text.contains("∑") || 
               text.contains("÷") || text.contains("×") || text.contains("≤") ||
               text.contains("≥") || text.contains("≠") || text.contains("≈") ||
               text.contains("²") || text.contains("³") || text.matches(".*[⁰¹²³⁴⁵⁶⁷⁸⁹].*");
    }

    /**
     * 🔄 阶段1：将 Markdown 解析为结构化 JSON
     * 目的：明确题目和图片的对应关系
     */
    private String parseMarkdownToStructuredJson(String markdown, boolean forceConvertBlankToChoice) {
        log.info("=== 🔄 阶段1：开始解析 Markdown 为结构化 JSON ===");
        log.info("📄 Markdown 长度: {} 字符", markdown.length());
        log.debug("📄 Markdown 内容（前500字符）: {}", markdown.substring(0, Math.min(500, markdown.length())));
        
        String basePrompt = """
            你是一个 Markdown 试卷解析专家。请将以下试卷 Markdown 内容转换为结构化 JSON 格式。
            
            ⚠️ 【核心任务】
            1. 识别题目类型（单选题、判断题、计算题、填空题、解答题等）
            2. 提取题目编号、题目文字（例如“计算：(1)... (2)...”中的每一个小问）
            3. 识别题目图片和选项图片（如果有图片）
            4. **保留所有图片的原始 URL（绝对不要修改或省略）**
            
            ⚠️ 【重要说明：计算题/填空题也必须当成题目】
            - 本试卷中可能大量存在“计算：”“求：”“解：”等形式的**纯计算题/填空题/解答题**，它们通常只有题干和答案解析，没有 A/B/C/D 选项；
            - 即使没有选择题选项、没有 A/B/C/D 标签、也没有图片，这些小问依然必须被识别为题目，放入结果中；
            - 请按照题目前的序号（如“(1) … (2) … (3) …”或“1. … 2. …”）拆分每一道题；
            - 对于这类只有题干、没有选项的题目：
              - 仍然放入 `single_choice_questions` 数组中；
              - `question_description` 为题干文字（不带答案、不带解析）；
              - `question_image` 为 null（如果没有图片）；
              - `options` 字段请返回一个**空数组 []**，后续阶段会根据题干和答案生成选择题选项。
            
            ⚠️ 【图片识别规则 - 完整版】
            
            **核心原则**：先判断是否有选项标签（A. B. C. D.），再决定图片归属
            
            **情况1：有选项标签 + 题目有图**
            ```
            题目文字
            ![](图1)
            A.
            ![](图2)
            B.
            ![](图3)
            ```
            → question_image = 图1
            → options = [{"label":"A","image":"图2"}, {"label":"B","image":"图3"}]
            
            **情况2：有选项标签 + 题目无图**
            ```
            题目文字
            A.
            ![](图1)
            B.
            ![](图2)
            C.
            ![](图3)
            ```
            → question_image = null
            → options = [{"label":"A","image":"图1"}, {"label":"B","image":"图2"}, {"label":"C","image":"图3"}]
            
            **情况3：无选项标签 + 连续图片**
            ```
            题目文字
            ![](图1)
            ![](图2)
            ![](图3)
            ![](图4)
            ![](图5)
            ```
            → question_image = 图1
            → options = [{"label":"A","image":"图2"}, {"label":"B","image":"图3"}, {"label":"C","image":"图4"}, {"label":"D","image":"图5"}]
            
            **判断逻辑**：
            1. 先查找题目后是否有 "A." "B." "C." "D." 标签
            2. 如果有标签：
               - 题目后、第一个标签前的图片 = 题目图（如果没有则 question_image = null）
               - 每个标签后的图片 = 对应选项图
            3. 如果无标签：
               - 第1张图 = 题目图
               - 后续图片按顺序 = 选项 A/B/C/D
            
            **保留完整 URL**：`![](https://cdn-mineru.openxlab.org.cn/.../xxx.jpg)` → 输出完整 URL
            
            ⚠️ 【输出格式】JSON（不要有其他说明文字）
            ```json
            {
              "single_choice_questions": [
                {
                  "question_number": 1,
                  "question_description": "题目文字（不包含图片）",
                  "question_image": "题目图片完整URL或null",
                  "options": [
                    {"label": "A", "text": "选项文字或空字符串", "image": "选项图片完整URL或null"},
                    {"label": "B", "text": "选项文字或空字符串", "image": "选项图片完整URL或null"}
                  ]
                }
              ],
              "true_false_questions": [
                {
                  "question_number": 6,
                  "question_description": "题目文字（不包含图片）",
                  "question_image": "题目图片完整URL或null"
                }
              ]
            }
            ```
            
            ⚠️ 【完整示例】
            
            **示例1 - 无标签，5张连续图片**：
            ```markdown
            1. 如图是由5个相同的小正方体木块搭成的,从上面看到的图形是(   )
            ![](https://cdn-mineru.../9cd2d19d...jpg)
            ![](https://cdn-mineru.../4e9af7db...jpg)
            ![](https://cdn-mineru.../5396dfae...jpg)
            ![](https://cdn-mineru.../bf168b0d...jpg)
            ![](https://cdn-mineru.../5a499333...jpg)
            ```
            输出：
            ```json
            {
              "question_number": 1,
              "question_description": "如图是由5个相同的小正方体木块搭成的,从上面看到的图形是(   )",
              "question_image": "https://cdn-mineru.../9cd2d19d...jpg",
              "options": [
                {"label": "A", "text": "", "image": "https://cdn-mineru.../4e9af7db...jpg"},
                {"label": "B", "text": "", "image": "https://cdn-mineru.../5396dfae...jpg"},
                {"label": "C", "text": "", "image": "https://cdn-mineru.../bf168b0d...jpg"},
                {"label": "D", "text": "", "image": "https://cdn-mineru.../5a499333...jpg"}
              ]
            }
            ```
            
            **示例2 - 有标签，题目有图**：
            ```markdown
            2. 下图中的物体是由两个长方体拼成的,从前面看到的图形是(   )。
            ![](https://cdn-mineru.../18321c91...jpg)
            A.
            ![](https://cdn-mineru.../fc814682...jpg)
            B.
            ![](https://cdn-mineru.../14ddbea5...jpg)
            ```
            输出：
            ```json
            {
              "question_number": 2,
              "question_description": "下图中的物体是由两个长方体拼成的,从前面看到的图形是(   )。",
              "question_image": "https://cdn-mineru.../18321c91...jpg",
              "options": [
                {"label": "A", "text": "", "image": "https://cdn-mineru.../fc814682...jpg"},
                {"label": "B", "text": "", "image": "https://cdn-mineru.../14ddbea5...jpg"}
              ]
            }
            ```
            
            **示例3 - 有标签，题目无图**：
            ```markdown
            3. 一个物体从正面和左面看，看到的都是...，这个物体的图形是（）。
            A.
            ![](https://cdn-mineru.../1565d872...jpg)
            B.
            ![](https://cdn-mineru.../62a193a1...jpg)
            C.
            ![](https://cdn-mineru.../36b076bd...jpg)
            ```
            输出：
            ```json
            {
              "question_number": 3,
              "question_description": "一个物体从正面和左面看，看到的都是...，这个物体的图形是（）。",
              "question_image": null,
              "options": [
                {"label": "A", "text": "", "image": "https://cdn-mineru.../1565d872...jpg"},
                {"label": "B", "text": "", "image": "https://cdn-mineru.../62a193a1...jpg"},
                {"label": "C", "text": "", "image": "https://cdn-mineru.../36b076bd...jpg"}
              ]
            }
            ```
            
            【Markdown 内容】
            %s
            """;
        StringBuilder promptBuilder = new StringBuilder(basePrompt.formatted(markdown));

        String extraInstruction;
        if (forceConvertBlankToChoice) {
            extraInstruction = """
            
            ⚠️ 【填空题转换要求】
            - 如果检测到题干属于填空题、完形填空或没有选项的简答题，请立即为该题生成 4 个选项（A-D），并将其归类到 single_choice_questions。
            - 生成的 4 个选项中必须包含唯一正确答案，其余 3 个为干扰项，且与题干语义相关。
            - 在 JSON 中，`options` 数组必须包含 4 个元素，`question_image` 可为 null。
            - 请在 `question_description` 中保留原题干文字，标识空格位置（如“____”）。
            """;
        } else {
            extraInstruction = """
            
            ⚠️ 【填空/解答题处理】
            - 如果题干原本为填空题或解答题，可保留原题型，`options` 数组允许为空。
            """;
        }

        int insertIndex = promptBuilder.indexOf("【Markdown 内容】");
        if (insertIndex >= 0) {
            promptBuilder.insert(insertIndex, extraInstruction + System.lineSeparator());
        } else {
            promptBuilder.append(extraInstruction);
        }

        String prompt = promptBuilder.toString();
        
        log.info("📤 发送 Markdown 解析请求给 AI");
        log.debug("📤 Prompt 长度: {} 字符", prompt.length());
        
        try {
            String structuredJson = aiService.chat(prompt);
            
            log.info("✅ AI 返回结构化 JSON，长度: {} 字符", structuredJson.length());
            log.debug("✅ 结构化 JSON 内容（前1000字符）: {}", structuredJson.substring(0, Math.min(1000, structuredJson.length())));
            
            // 🔧 清理 AI 返回的内容（去除 markdown 代码块标记）
            String cleanedJson = structuredJson.trim();
            
            // 去除开头的 ```json 或 ```
            if (cleanedJson.startsWith("```json")) {
                cleanedJson = cleanedJson.substring(7);
            } else if (cleanedJson.startsWith("```")) {
                cleanedJson = cleanedJson.substring(3);
            }
            
            // 去除结尾的 ```
            if (cleanedJson.endsWith("```")) {
                cleanedJson = cleanedJson.substring(0, cleanedJson.length() - 3);
            }
            
            cleanedJson = cleanedJson.trim();
            
            log.debug("🧹 清理后的 JSON（前500字符）: {}", cleanedJson.substring(0, Math.min(500, cleanedJson.length())));
            
            // 验证 JSON 格式
            try {
                JSONObject json = JSONUtil.parseObj(cleanedJson);
                int singleChoiceCount = json.getJSONArray("single_choice_questions").size();
                int trueFalseCount = json.getJSONArray("true_false_questions").size();
                
                log.info("📊 解析结果: {} 道单选题, {} 道判断题", singleChoiceCount, trueFalseCount);
                
                // 🔍 调试：打印完整的结构化 JSON
                log.warn("========================================");
                log.warn("🔍 【阶段1】完整结构化 JSON:");
                log.warn(cleanedJson);
                log.warn("========================================");
                
                return cleanedJson;
            } catch (Exception e) {
                log.error("❌ 结构化 JSON 格式验证失败", e);
                log.error("❌ 原始内容（前500字符）: {}", structuredJson.substring(0, Math.min(500, structuredJson.length())));
                throw new RuntimeException("AI 返回的结构化 JSON 格式不正确: " + e.getMessage());
            }
            
        } catch (Exception e) {
            log.error("❌ Markdown 解析失败", e);
            throw new RuntimeException("Markdown 结构化解析失败: " + e.getMessage());
        }
    }
    
    /**
     * 🔄 阶段2：将结构化 JSON 转换为题库 JSON
     * 目的：添加知识点匹配、难度评估等元数据
     */
    private String convertStructuredJsonToQuestionBank(String structuredJson,
                                                      QuestionImportRecord record,
                                                      List<KnowledgePointInfo> knowledgePoints,
                                                      boolean needAiQuestionType,
                                                      boolean needAiKnowledgePoint) {
        log.info("=== Stage2: convert structured JSON to question bank JSON ===");
        log.info("Input structured JSON length: {} chars", structuredJson.length());
        log.info("Knowledge point entries: {}", knowledgePoints.size());

        String grade = record.getGrade();
        String subjectType = record.getSubjectType();
        String semester = record.getSemester();
        String sourceQuestionType = record.getSourceQuestionType();
        String targetQuestionType = record.getTargetQuestionType();
        boolean hasAnswer = Boolean.TRUE.equals(record.getHasAnswer());
        boolean hasAnalysis = Boolean.TRUE.equals(record.getHasAnalysis());
        // 兼容旧逻辑：若目标题型未配置但开启了“填空转选择”，则视为 SINGLE_CHOICE，仅用于提示词，不回写数据库
        String effectiveTargetQuestionType = Optional.ofNullable(targetQuestionType)
                .filter(StrUtil::isNotBlank)
                .orElseGet(() -> Boolean.TRUE.equals(record.getForceConvertBlankToChoice()) ? "SINGLE_CHOICE" : "KEEP_ORIGINAL");
        if (!needAiQuestionType && !needAiKnowledgePoint) {
            log.info("AI question-type/knowledge-point recommendation disabled, using basic prompt");
        }

        JSONArray kpArray = new JSONArray();
        for (KnowledgePointInfo kp : knowledgePoints) {
            JSONObject kpJson = new JSONObject();
            kpJson.set("id", kp.getId());
            kpJson.set("name", kp.getName());
            kpJson.set("description", kp.getDescription());
            kpJson.set("importance", kp.getImportance());
            kpJson.set("inherentDifficulty", kp.getInherentDifficulty());
            kpJson.set("unit", kp.getUnit());
            kpJson.set("chapter", kp.getChapter());
            kpJson.set("editionId", kp.getEditionId());
            kpArray.add(kpJson);
        }

        JSONArray questionTypeArray = new JSONArray();
        if (needAiQuestionType || needAiKnowledgePoint) {
            for (KnowledgePointInfo kp : knowledgePoints) {
                if (kp.getQuestionTypes() == null) {
                    continue;
                }
                for (KnowledgePointInfo.QuestionTypeInfo typeInfo : kp.getQuestionTypes()) {
                    JSONObject qtJson = new JSONObject();
                    qtJson.set("questionTypeId", typeInfo.getId());
                    qtJson.set("questionTypeName", typeInfo.getName());
                    qtJson.set("knowledgePointId", kp.getId());
                    qtJson.set("knowledgePointName", kp.getName());
                    qtJson.set("unit", kp.getUnit());
                    qtJson.set("chapter", kp.getChapter());
                    qtJson.set("editionId", kp.getEditionId());
                    questionTypeArray.add(qtJson);
                }
            }
        }

        StringBuilder promptBuilder = new StringBuilder();
        promptBuilder.append("你是一位专业的数学出题专家。请将以下结构化题目数据转换为题库标准格式，并补全题型、难度与预计答题时间。\n\n");
        promptBuilder.append("【年级】").append(Optional.ofNullable(grade).orElse("-")).append('\n');
        promptBuilder.append("【学科】").append(Optional.ofNullable(subjectType).orElse("-")).append('\n');
        promptBuilder.append("【学期】").append(Optional.ofNullable(semester).orElse("-")).append('\n');
        promptBuilder.append("【教材版本】").append(Optional.ofNullable(record.getEdition()).orElse("未指定")).append('\n');
        promptBuilder.append("【包含答案】").append(hasAnswer ? "是" : "否").append('\n');
        promptBuilder.append("【包含解析】").append(hasAnalysis ? "是" : "否").append('\n');
        if (StrUtil.isNotBlank(sourceQuestionType) || StrUtil.isNotBlank(effectiveTargetQuestionType)) {
            promptBuilder.append("【题型转换配置】\n");
            promptBuilder.append("- 原始题型（sourceQuestionType）：")
                    .append(Optional.ofNullable(sourceQuestionType).filter(StrUtil::isNotBlank).orElse("UNKNOWN")).append('\n');
            promptBuilder.append("- 目标题型（targetQuestionType）：")
                    .append(Optional.ofNullable(effectiveTargetQuestionType).orElse("KEEP_ORIGINAL")).append('\n');
        }

        if (needAiQuestionType || needAiKnowledgePoint) {
            promptBuilder.append("【题型-知识点映射（来自教材目录）】\n");
            promptBuilder.append(questionTypeArray.isEmpty() ? "[]" : JSONUtil.toJsonPrettyStr(questionTypeArray)).append("\n");
        }
        if (needAiKnowledgePoint) {
            promptBuilder.append("【知识点列表】\n");
            promptBuilder.append(kpArray.isEmpty() ? "[]" : JSONUtil.toJsonPrettyStr(kpArray)).append("\n");
        }

        if (hasAnswer || hasAnalysis) {
            promptBuilder.append("\n⚠️ 【答案/解析优先 - 严格遵守】\n");
            if (hasAnswer && hasAnalysis) {
                promptBuilder.append("1. 输入已提供答案和解析，所有转换必须以原答案/解析为唯一准绳，禁止改写结论；\n");
            } else if (hasAnswer) {
                promptBuilder.append("1. 输入仅提供答案（无解析），转换必须以该答案为准，禁止改写结论；\n");
            } else { // hasAnalysis only
                promptBuilder.append("1. 输入仅提供解析（无显式答案），必须从解析推导唯一正确答案，禁止改写结论；\n");
            }
            promptBuilder.append("2. 任何格式转换（填空/解答 → 单选/多选/判断）都要基于原答案/解析生成正确选项，正确选项必须与结论一致；\n")
                    .append("3. 若解析包含多步推导或多个空，请按步骤/空位拆分，映射到正确选项或 answerAnalysis 中，保证推理链条完整；\n");
        } else {
            promptBuilder.append("\n⚠️ 【缺少答案/解析 - 自行推导】\n")
                    .append("1. 输入未提供答案或解析，需根据题意自行计算/推导唯一合理答案，再给出解析；\n")
                    .append("2. 若需格式转换（填空/解答 → 选择/判断），请先推导正确答案，再生成 3 个合理且与题意匹配的干扰项；\n");
        }

        promptBuilder.append("\n⚠️ 【转换规则 - 核心】\n")
                .append("1. question_image → 合并到 questionContent，格式：题目文字\n\n![](URL)\n")
                .append("2. options[].image → 拼接到选项文字末尾，格式：\"A. 文字 ![](URL)\"\n")
                .append("3. 若 options[].text 为空，则输出纯图片选项：\"A. ![](URL)\"\n")
                .append("4. difficultyLevel 范围 1-5；estimatedDurationSeconds 单位为秒，建议区间 30-300\n")
                .append("5. 所有图片 URL 必须完整保留，不得修改\n")
                .append("6. 若输入中包含标准答案/解析，**必须以该答案为准进行转换**；任何格式转换（如填空/解答转单选、多选、判断）都要基于原答案和解析生成正确选项，并确保正确选项与原答案一致；\n")
                .append("7. 对于填空/解答转选择题：优先使用解析中的正确数值/表达式作为唯一正确选项，其他选项需基于解析逻辑设置合理迷惑项，禁止偏离原答案。\n");

        // 数学公式输出规范，避免 KaTeX 解析报错
        promptBuilder.append("\n⚠️ 【数学公式/解析输出规范 - 严格遵守】\n")
                .append("1. 所有公式必须使用成对的 `$...$` 包裹，禁止只写一个 `$` 或在同一对 `$` 内夹杂整段中文；\n")
                .append("2. 角度/分写法统一用 `$ 30^{\\circ}30'$` 这种形式，分符号用英文单引号 `'`，不要用奇怪的下划线或合成字符；\n")
                .append("3. 多个公式请分开写：例如 `$30^{\\circ}30'$ 与 `$70^{\\circ}20'$`，不要把中文句子整体放进同一对 `$` 里；\n")
                .append("4. 禁止输出从 Word/粘贴带来的下划线/组合符（如 `\\u0332`），保持纯净的 Markdown；\n")
                .append("5. **强制空格规则**：`$` 后必须先写 1 个空格再写数学内容，示例：`$ 5m$`、`$ x^2 + 1$`；以下写法一律禁止：`$5m$`、`$x^2$`、`$面积=`；\n")
                .append("6. **自动自检并修正**：生成最终文本前，请遍历所有 `$...$` 内联公式；若发现 `$` 后紧跟字符（如 `$x=2$`、`$8-6$`），必须自动插入空格修正为 `$ x=2$`、`$ 8-6$` 后再输出；\n")
                .append("7. 输出前自检 `$` 的数量必须为偶数，确保 KaTeX 可正常渲染。\n");

        // 根据题型转换配置补充额外规则（尤其是计算题/填空题 → 选择题的场景）
        if (!"KEEP_ORIGINAL".equalsIgnoreCase(effectiveTargetQuestionType)) {
            promptBuilder.append("\n⚠️ 【题型转换规则 - 基于 source/targetQuestionType】\n");
            if ("SINGLE_CHOICE".equalsIgnoreCase(effectiveTargetQuestionType)) {
                promptBuilder.append("1. 对于计算题、解答题、填空题等非选择题，请统一改写为 **四选一单选题**：\n")
                        .append("   - 使用原题的正确结果或标准答案作为唯一正确选项；\n")
                        .append("   - 生成 3 个具有迷惑性的错误选项，数值/表达式要合理接近但不等于正确答案；\n")
                        .append("   - options 必须形如 \"A. 选项内容\"，correctAnswer 必须是 \"A/B/C/D\" 之一；\n")
                        .append("   - 题目中的推导过程、计算步骤可放入 answerAnalysis 中，方便学生理解。\n");
            } else if ("MULTIPLE_CHOICE".equalsIgnoreCase(effectiveTargetQuestionType)) {
                promptBuilder.append("1. 请将适合的题目改写为 **多选题**：\n")
                        .append("   - 至少有 2 个正确选项，correctAnswer 为如 [\"A\",\"C\"] 的数组；\n")
                        .append("   - 其他规则与单选题相同，保持题意不变。\n");
            } else if ("TRUE_FALSE".equalsIgnoreCase(effectiveTargetQuestionType)) {
                promptBuilder.append("1. 请根据题意改写为 **判断题**：\n")
                        .append("   - options 可省略，仅在 correctAnswer 中标记 \"T\"/\"F\" 或 \"对\"/\"错\"；\n")
                        .append("   - 若原题为计算题，请先判断结论真假，再给出判断题表述。\n");
            }
            promptBuilder.append("2. 如果某些题不适合转换为目标题型，可以保留原始结构，但必须在 answerAnalysis 中说明原因。\n");
        }

        if (needAiQuestionType) {
            promptBuilder.append("\n⚠️ 【题型匹配要求 - 核心 - 严格限制】\n")
                    .append("1. **严格限制**：questionTypeId 和 questionTypeName 必须且只能从上面的【题型-知识点映射】表中选择，绝对不允许返回映射表中不存在的题型ID或名称\n")
                    .append("2. **题型匹配**：仔细分析题目内容，从映射表中选择最匹配的题型，要细致匹配题目的实际题型\n")
                    .append("3. **知识点匹配**：如果找不到完全匹配的题型，请从映射表中选择最接近的类型，并在 answerAnalysis 中说明原因\n")
                    .append("4. **禁止自创**：严禁自己创造题型ID或名称，所有题型必须来自映射表\n");
            if (needAiKnowledgePoint) {
                promptBuilder.append("3. **知识点-题型组合**：knowledgePoints 数组中至少返回一个对象，每个对象必须包含以下字段：\n")
                        .append("   - id: 知识点ID（必须从映射表中选择，与 questionTypeId 对应）\n")
                        .append("   - name: 知识点名称（必须与映射表中的 knowledgePointName 一致）\n")
                        .append("   - unit: 单元名称（必须与映射表中的 unit 一致）\n")
                        .append("   - chapter: 章节名称（必须与映射表中的 chapter 一致）\n")
                        .append("   - isPrimary: 是否为主要知识点（true/false，至少一个为 true）\n")
                        .append("4. **教材版本匹配**：返回的 unit/chapter 必须与上面指定的【教材版本】一致\n")
                        .append("5. **细致匹配**：请仔细分析题目内容，选择最匹配的题型和知识点组合，确保 unit/chapter 信息准确\n");
            } else {
                promptBuilder.append("- knowledgePoints 字段请留空数组 []\n");
            }
        } else {
            promptBuilder.append("\n⚠️ 【题型判定要求】\n")
                    .append("- 仅需在 questionType 字段中填写\"单选题/判断题/填空题/解答题/应用题\"等通用名称\n")
                    .append("- questionTypeId 置为 null，knowledgePoints 返回空数组 []\n");
        }

        if (needAiQuestionType && needAiKnowledgePoint) {
            promptBuilder.append("\n⚠️ 【输出格式】JSON 数组（不要有其他说明文字）\n```json\n[\n  {\n    \"questionContent\": \"题目文字\n\n![](question_image_url)\",\n    \"questionType\": \"选择题或判断题\",\n    \"questionTypeId\": \"题型ID（必须从映射表中选择）\",\n    \"questionTypeName\": \"题型显示名称（必须与映射表一致）\",\n    \"options\": [\n      \"A. ![](option_a_image_url)\",\n      \"B. ![](option_b_image_url)\"\n    ],\n    \"correctAnswer\": \"B\",\n    \"answerAnalysis\": \"详细的答案解析\",\n    \"knowledgePoints\": [\n      {\n        \"id\": \"知识点ID（必须与映射表中的 knowledgePointId 一致）\",\n        \"name\": \"知识点名称（必须与映射表中的 knowledgePointName 一致）\",\n        \"unit\": \"单元名称（必须与映射表中的 unit 一致）\",\n        \"chapter\": \"章节名称（必须与映射表中的 chapter 一致）\",\n        \"isPrimary\": true\n      }\n    ],\n    \"difficultyLevel\": 3,\n    \"difficultyReason\": \"难度评估理由\",\n    \"estimatedDurationSeconds\": 90\n  }\n]\n```\n");
        } else {
            promptBuilder.append("\n⚠️ 【输出格式】JSON 数组（不要有其他说明文字）\n```json\n[\n  {\n    \"questionContent\": \"题目文字\n\n![](question_image_url)\",\n    \"questionType\": \"选择题或判断题\",\n    \"questionTypeId\": \"题型ID或null\",\n    \"questionTypeName\": \"题型显示名称\",\n    \"options\": [\n      \"A. ![](option_a_image_url)\",\n      \"B. ![](option_b_image_url)\"\n    ],\n    \"correctAnswer\": \"B\",\n    \"answerAnalysis\": \"详细的答案解析\",\n    \"knowledgePoints\": [],\n    \"difficultyLevel\": 3,\n    \"difficultyReason\": \"难度评估理由\",\n    \"estimatedDurationSeconds\": 90\n  }\n]\n```\n");
        }

        promptBuilder.append("\n【结构化 JSON 数据】\n").append(structuredJson);
        String prompt = promptBuilder.toString();

        log.info("Sending question-bank conversion prompt to AI");
        log.debug("Prompt length: {} chars", prompt.length());

        try {
            String questionBankJson = aiService.chat(prompt);

            log.info("✅ AI 返回题库 JSON，长度: {} 字符", questionBankJson.length());
            log.debug("✅ 题库 JSON 内容（前1000字符）: {}", questionBankJson.substring(0, Math.min(1000, questionBankJson.length())));

            try {
                String jsonContent = questionBankJson;
                if (jsonContent.contains("```json")) {
                    jsonContent = jsonContent.substring(jsonContent.indexOf("```json") + 7);
                    jsonContent = jsonContent.substring(0, jsonContent.indexOf("```"));
                }
                jsonContent = jsonContent.trim();

                JSONArray jsonArray = JSONUtil.parseArray(jsonContent);
                log.info("Conversion result: {} questions", jsonArray.size());

                log.warn("==== Stage2 full question bank JSON ====");
                log.warn(jsonContent);
                log.warn("========================================");

                return jsonContent;
            } catch (Exception e) {
                log.error("❌ 题库 JSON 格式验证失败", e);
                throw new RuntimeException("AI 返回的题库 JSON 格式不正确: " + e.getMessage());
            }

        } catch (Exception e) {
            log.error("❌ 题库 JSON 转换失败", e);
            throw new RuntimeException("结构化 JSON 转题库 JSON 失败: " + e.getMessage());
        }
    }


    
    /**
     * 调用 AI 分析题目（增强版：支持知识点匹配和难度评估）
     * ⭐ 统一使用此方法，从Neo4j获取知识点列表传递给AI
     */
    private String analyzeQuestionsEnhanced(String content, QuestionImportRecord record) {
        log.info("=== 📊 开始AI分析（两阶段处理）===");
        
        boolean needAiQuestionType = Boolean.TRUE.equals(record.getNeedAiQuestionType());
        boolean needAiKnowledgePoint = Boolean.TRUE.equals(record.getNeedAiKnowledgePoint());
        boolean forceConvertBlankToChoice = Boolean.TRUE.equals(record.getForceConvertBlankToChoice());

        // 1. 可选：从 Neo4j 获取题型/知识点列表
        List<KnowledgePointInfo> knowledgePoints = Collections.emptyList();
        if (needAiQuestionType || needAiKnowledgePoint) {
            knowledgePoints = getKnowledgePointsByGradeAndSubject(
                record.getGrade(),
                record.getSubjectType(),
                record.getSemester(),
                record.getEdition(),
                true
            );
            log.info("📚 根据年级/学科/学期/教材获取 {} 个知识点，用于 AI 推荐题型/知识点", knowledgePoints.size());
        } else {
            log.info("🔇 未启用 AI 题型/知识点推荐，跳过知识点列表查询");
        }
        
        // ⭐ 阶段1：Markdown → 结构化 JSON
        String structuredJson = parseMarkdownToStructuredJson(content, forceConvertBlankToChoice);

        // ⭐ 安全校验：如果阶段1一个题目都没识别出来，直接报错，避免阶段2“凭空造题”
        try {
            JSONObject stage1Obj = JSONUtil.parseObj(structuredJson);
            JSONArray scArr = stage1Obj.getJSONArray("single_choice_questions");
            JSONArray tfArr = stage1Obj.getJSONArray("true_false_questions");
            int scSize = scArr == null ? 0 : scArr.size();
            int tfSize = tfArr == null ? 0 : tfArr.size();
            log.info("📊 阶段1结构化结果统计: single_choice_questions={}, true_false_questions={}", scSize, tfSize);
            if (scSize == 0 && tfSize == 0) {
                log.warn("⚠️ 阶段1未识别出任何题目，终止阶段2转换，避免 AI 凭空生成示例题");
                throw new RuntimeException("AI 未能从试卷中识别出任何题目，请检查试卷版式或内容是否清晰（可尝试调整扫描质量或改用手动录题）。");
            }
        } catch (Exception e) {
            // 解析失败时不额外处理，由后续流程统一捕获
            log.error("阶段1结果校验时发生异常，将按原逻辑继续处理: {}", e.getMessage());
        }

        // ⭐ 阶段2：结构化 JSON → 题库 JSON
        String questionBankJson = convertStructuredJsonToQuestionBank(
            structuredJson,
            record,
            knowledgePoints,
            needAiQuestionType,
            needAiKnowledgePoint
        );
        
        log.info("=== ✅ AI分析完成（两阶段）===");
        
        return questionBankJson;
    }
    
    /**
     * 调用 AI 分析题目（旧版，保留用于非 Markdown 场景）
     * ⭐ 统一使用此方法，从Neo4j获取知识点列表传递给AI
     */
    private String analyzeQuestionsEnhancedLegacy(String content, QuestionImportRecord record) {
        // 1. 从Neo4j获取该年级+学科+学期的知识点列表
        List<KnowledgePointInfo> knowledgePoints = getKnowledgePointsByGradeAndSubject(
            record.getGrade(),
            record.getSubjectType(),
            record.getSemester(),
            record.getEdition(),
            true
        );
        log.info("📚 从Neo4j获取到 {} 个知识点用于AI匹配", knowledgePoints.size());
        
        // 2. 检测是否为图片内容
        String imageBase64 = null;
        String textContent = content;
        if (content.startsWith("IMAGE_BASE64:")) {
            imageBase64 = content.substring("IMAGE_BASE64:".length());
            textContent = "[图片试卷，请AI识别]";
            log.info("检测到图片内容，Base64 长度: {} 字符", imageBase64.length());
        }
        
        // 3. 构建增强版 AI 提示词
        String prompt = buildEnhancedAnalysisPrompt(textContent, record.getGrade(), record.getSubjectType(), knowledgePoints);
        
        log.info("=== 开始调用 AI 分析题目（增强版）===");
        log.info("年级: {}, 学科: {}, 学期: {}, 知识点数量: {}, 是否包含图片: {}", 
                record.getGrade(), record.getSubjectType(), record.getSemester(), knowledgePoints.size(), imageBase64 != null);
        log.debug("Prompt 长度: {} 字符", prompt.length());
        log.debug("Prompt 预览（前500字符）: {}", prompt.length() > 500 ? prompt.substring(0, 500) + "..." : prompt);

        // 4. 调用 AI 服务（仅使用 Markdown + 本地图片 URL）
        String aiResponse = aiService.chat(prompt);
        
        log.info("=== AI 分析完成 ===");
        log.info("AI 响应长度: {} 字符", aiResponse.length());
        log.debug("AI 响应预览（前1000字符）: {}", aiResponse.length() > 1000 ? aiResponse.substring(0, 1000) + "..." : aiResponse);

        return aiResponse;
    }

    /**
     * 尝试修复 AI 返回的 JSON 格式错误
     * 注意：这只能修复简单的格式问题，复杂问题建议切换到更稳定的 AI 模型
     */
    private String attemptJsonFix(String jsonContent) {
        try {
            log.debug("尝试检测并修复 JSON 格式错误...");
            
            // 统计括号和方括号的数量
            int curlyBraceOpen = 0;
            int curlyBraceClose = 0;
            int squareBracketOpen = 0;
            int squareBracketClose = 0;
            
            boolean inString = false;
            char prevChar = ' ';
            
            for (int i = 0; i < jsonContent.length(); i++) {
                char c = jsonContent.charAt(i);
                
                // 检查是否在字符串内部（忽略转义的引号）
                if (c == '"' && prevChar != '\\') {
                    inString = !inString;
                }
                
                if (!inString) {
                    if (c == '{') curlyBraceOpen++;
                    else if (c == '}') curlyBraceClose++;
                    else if (c == '[') squareBracketOpen++;
                    else if (c == ']') squareBracketClose++;
                }
                
                prevChar = c;
            }
            
            log.debug("JSON 括号统计: {}个'{'，{}个'}'，{}个'['，{}个']'", 
                curlyBraceOpen, curlyBraceClose, squareBracketOpen, squareBracketClose);
            
            // 修复缺失的闭合括号
            StringBuilder fixed = new StringBuilder(jsonContent);
            
            // 修复缺失的 ]
            int missingSquare = squareBracketOpen - squareBracketClose;
            if (missingSquare > 0) {
                log.warn("⚠️ 检测到缺少 {} 个闭合方括号 ']'，尝试修复", missingSquare);
                for (int i = 0; i < missingSquare; i++) {
                    fixed.append(']');
                }
            }
            
            // 修复缺失的 }
            int missingCurly = curlyBraceOpen - curlyBraceClose;
            if (missingCurly > 0) {
                log.warn("⚠️ 检测到缺少 {} 个闭合大括号 '}'，尝试修复", missingCurly);
                for (int i = 0; i < missingCurly; i++) {
                    fixed.append('}');
                }
            }
            
            if (missingSquare > 0 || missingCurly > 0) {
                log.info("✅ JSON 格式修复完成");
                return fixed.toString();
            }
            
            return jsonContent;
            
        } catch (Exception e) {
            log.error("JSON 修复失败: {}", e.getMessage());
            return jsonContent;  // 修复失败，返回原始内容
        }
    }

    /**
      * 解析 AI 返回的结果并保存题目（不抛出异常，返回统计结果）
     * @param savedImageUrls MineRu 提取的图片 URL 列表
     * @param validQuestionTypeMap 有效的题型-知识点映射表（questionTypeId -> Set<knowledgePointId>），用于验证 AI 返回的数据
     * @param knowledgePointInfoMap 知识点详情映射表（knowledgePointId -> KnowledgePointInfo），用于补充名称等信息
     */
    private int[] parseAndSaveQuestions(String analysisResult,
                                        QuestionImportRecord record,
                                        List<String> savedImageUrls,
                                        Map<String, Set<String>> validQuestionTypeMap,
                                        Map<String, KnowledgePointInfo> knowledgePointInfoMap) {
        int total = 0;
        int success = 0;
        int failed = 0;

        log.info("=== 开始解析 AI 响应并保存题目，年级: {} ===", record.getGrade());
        log.debug("原始 AI 响应: {}", analysisResult);

        try {
            // 提取 JSON 内容（去除代码块标记）
            String jsonContent = analysisResult;
            if (jsonContent.contains("```json")) {
                log.info("检测到 JSON 代码块标记，提取内容");
                jsonContent = jsonContent.substring(jsonContent.indexOf("```json") + 7);
                jsonContent = jsonContent.substring(0, jsonContent.indexOf("```"));
            }
            jsonContent = jsonContent.trim();

            log.info("提取后的 JSON 内容长度: {} 字符", jsonContent.length());
            log.debug("JSON 内容预览（前500字符）: {}", jsonContent.length() > 500 ? jsonContent.substring(0, 500) + "..." : jsonContent);

            // ⭐ 尝试简单修复 JSON 格式错误（例如缺少闭合括号）
            jsonContent = attemptJsonFix(jsonContent);

            // ⭐ 检测 AI 是否返回了错误提示（试卷内容为空的情况）
            if (jsonContent.startsWith("{") && jsonContent.contains("\"error\"")) {
                try {
                    JSONObject errorObj = JSONUtil.parseObj(jsonContent);
                    if (errorObj.containsKey("error")) {
                        String errorMsg = errorObj.getStr("message", "AI 检测到试卷内容无效");
                        int contentLength = errorObj.getInt("contentLength", 0);
                        
                        log.error("❌ AI 返回错误提示: {}, 内容长度: {}", errorMsg, contentLength);
                        throw new RuntimeException(errorMsg + " (内容长度: " + contentLength + " 字符)");
                    }
                } catch (Exception e) {
                    // 如果不是标准错误格式，继续尝试解析为数组
                    log.warn("⚠️ JSON 以对象格式开头但不是标准错误格式，尝试解析为数组");
                }
            }

            // 解析 JSON
            JSONArray jsonArray = JSONUtil.parseArray(jsonContent);
            total = jsonArray.size();
            
            log.info("成功解析 JSON，共 {} 道题目", total);

            for (int i = 0; i < jsonArray.size(); i++) {
                try {
                    JSONObject questionJson = jsonArray.getJSONObject(i);

                    log.debug("处理第 {} 道题目: {}", i + 1, questionJson.getStr("questionContent", "无内容"));

                    // 构建 QuestionDTO
                    QuestionDTO dto = new QuestionDTO();
                    dto.setSubjectType(record.getSubjectType());  // ⭐ 使用用户上传时指定的学科
                    
                    // ⭐ 题型信息（通用名称 + 题型ID，用于后续知识点-题型关联）
                    dto.setQuestionType(questionJson.getStr("questionType"));
                    dto.setQuestionTypeId(questionJson.getStr("questionTypeId"));

                    // ⭐ 提取主要知识点名称（从 knowledgePoints 数组），并构建知识点-题型组合
                    JSONArray knowledgePointsArray = questionJson.getJSONArray("knowledgePoints");
                    List<QuestionDTO.KnowledgePointTypePair> kpTypePairs = new ArrayList<>();
                    String mainUnit = null;
                    String mainChapter = null;
                    if (knowledgePointsArray != null && !knowledgePointsArray.isEmpty()) {
                        // 查找主要知识点（isPrimary=true）或取第一个，用于 dto.knowledgePoint 显示
                        String mainKnowledgePoint = null;
                        for (int j = 0; j < knowledgePointsArray.size(); j++) {
                            JSONObject kp = knowledgePointsArray.getJSONObject(j);
                            if (Boolean.TRUE.equals(kp.getBool("isPrimary"))) {
                                mainKnowledgePoint = kp.getStr("name");
                                mainUnit = kp.getStr("unit");
                                mainChapter = kp.getStr("chapter");
                                break;
                            }
                        }
                        if (mainKnowledgePoint == null && knowledgePointsArray.size() > 0) {
                            JSONObject firstKp = knowledgePointsArray.getJSONObject(0);
                            mainKnowledgePoint = firstKp.getStr("name");
                            mainUnit = firstKp.getStr("unit");
                            mainChapter = firstKp.getStr("chapter");
                        }
                        // 构建知识点-题型组合列表（AI 推荐）
                        String questionTypeName = questionJson.getStr("questionTypeName");
                        String questionTypeId = dto.getQuestionTypeId();
                        
                        // ⭐ 验证题型和知识点组合是否在映射表中（严格验证）
                        if (StrUtil.isNotBlank(questionTypeId) && validQuestionTypeMap != null && !validQuestionTypeMap.isEmpty()) {
                            Set<String> validKnowledgePointIds = validQuestionTypeMap.get(questionTypeId);
                            if (validKnowledgePointIds == null || validKnowledgePointIds.isEmpty()) {
                                log.warn("⚠️ AI 返回的题型ID不在映射表中: questionTypeId={}, 题目序号={}", questionTypeId, i + 1);
                                // 清空题型ID，让用户手动选择
                                dto.setQuestionTypeId(null);
                                questionTypeId = null;
                            }
                        }
                        
                        for (int j = 0; j < knowledgePointsArray.size(); j++) {
                            JSONObject kp = knowledgePointsArray.getJSONObject(j);
                            String kpId = kp.getStr("id");
                            String kpName = kp.getStr("name");
                            if (StrUtil.isBlank(kpName) && knowledgePointInfoMap != null) {
                                KnowledgePointInfo info = knowledgePointInfoMap.get(kpId);
                                if (info != null) {
                                    kpName = info.getName();
                                }
                            }
                            if (StrUtil.isBlank(kpId) || StrUtil.isBlank(questionTypeId)) {
                                continue;
                            }
                            
                            // ⭐ 验证知识点-题型组合是否在映射表中（严格验证）
                            if (validQuestionTypeMap != null && !validQuestionTypeMap.isEmpty()) {
                                Set<String> validKnowledgePointIds = validQuestionTypeMap.get(questionTypeId);
                                if (validKnowledgePointIds == null || !validKnowledgePointIds.contains(kpId)) {
                                    log.warn("⚠️ AI 返回的知识点-题型组合不在映射表中: questionTypeId={}, knowledgePointId={}, 题目序号={}", 
                                            questionTypeId, kpId, i + 1);
                                    // 跳过这个组合，不保存
                                    continue;
                                }
                            }
                            
                            QuestionDTO.KnowledgePointTypePair pair = new QuestionDTO.KnowledgePointTypePair();
                            pair.setKnowledgePointId(kpId);
                            pair.setQuestionTypeId(questionTypeId);
                            // 保存知识点名称和题型名称（用于前端显示）
                            if (StrUtil.isNotBlank(kpName)) {
                                pair.setKnowledgePointName(kpName);
                            }
                            if (StrUtil.isNotBlank(questionTypeName)) {
                                pair.setQuestionTypeName(questionTypeName);
                            }
                            kpTypePairs.add(pair);
                        }
                        
                        // ⭐ 设置知识点名称：优先使用验证通过后的第一个组合的知识点名称，如果没有则使用主要知识点名称
                        if (!kpTypePairs.isEmpty()) {
                            String inferredName = kpTypePairs.get(0).getKnowledgePointName();
                            if (StrUtil.isBlank(inferredName) && knowledgePointInfoMap != null) {
                                KnowledgePointInfo info = knowledgePointInfoMap.get(kpTypePairs.get(0).getKnowledgePointId());
                                if (info != null) {
                                    inferredName = info.getName();
                                }
                            }
                            dto.setKnowledgePoint(StrUtil.isNotBlank(inferredName) ? inferredName : "未分类");
                        } else if (StrUtil.isNotBlank(mainKnowledgePoint)) {
                            dto.setKnowledgePoint(mainKnowledgePoint);
                        } else {
                            dto.setKnowledgePoint("未分类");
                        }
                    } else {
                        dto.setKnowledgePoint("未分类");
                    }
                    dto.setKnowledgePointTypes(kpTypePairs);
                    
                    // ⭐ 年级：直接使用用户指定的年级（不使用AI分析的）
                    dto.setGrade(record.getGrade());
                    
                    // ⭐ 学期：使用用户上传时指定的学期
                    dto.setSemester(record.getSemester());
                    
                    // ⭐ 教材版本：使用用户上传时指定的版本
                    dto.setEdition(record.getEdition());
                    
                    // ⭐ 单元和章节：从 AI 返回的主要知识点中提取（如果 AI 返回了的话）
                    if (StrUtil.isNotBlank(mainUnit)) {
                        dto.setUnit(mainUnit);
                    }
                    if (StrUtil.isNotBlank(mainChapter)) {
                        dto.setChapter(mainChapter);
                    }
                    
                    dto.setDifficultyLevel(questionJson.getInt("difficultyLevel"));
                    
                    // ⭐ 替换题目内容中的 CDN URL 为本地 URL
                    String originalContent = questionJson.getStr("questionContent");
                    String localizedContent = replaceCdnUrlsWithLocal(originalContent);
                    dto.setQuestionContent(localizedContent);
                    
                    dto.setCorrectAnswer(questionJson.getStr("correctAnswer"));
                    
                    // ⭐ 替换答案解析中的 CDN URL
                    String originalAnalysis = questionJson.getStr("answerAnalysis");
                    String localizedAnalysis = replaceCdnUrlsWithLocal(originalAnalysis);
                    dto.setAnswerAnalysis(localizedAnalysis);
                    Integer aiEstimatedDuration = questionJson.getInt("estimatedDurationSeconds");
                    if (aiEstimatedDuration != null && aiEstimatedDuration > 0) {
                        dto.setEstimatedDuration(aiEstimatedDuration);
                    }
                    
                    dto.setIsAiGenerated(false);  // 是从试卷提取的
                    dto.setIsTemplate(true);       // 标记为示例题

                    // 处理选项（同样需要替换 CDN URL）
                    JSONArray options = questionJson.getJSONArray("options");
                    if (options != null && !options.isEmpty()) {
                        log.warn("🔍 准备替换选项中的图片 URL（题目 {}）", i + 1);
                        log.warn("🗺️ 当前映射表大小: {}", cdnToLocalUrlMapping.size());
                        if (!cdnToLocalUrlMapping.isEmpty()) {
                            log.warn("🗺️ 映射表内容（前3条）:");
                            cdnToLocalUrlMapping.entrySet().stream().limit(3).forEach(entry ->
                                log.warn("   {} → {}", entry.getKey(), entry.getValue())
                            );
                        }
                        
                        List<String> optionList = new ArrayList<>();
                        for (int j = 0; j < options.size(); j++) {
                            String originalOption = options.getStr(j);
                            log.warn("📄 原始选项 {}: {}", (char)('A' + j), originalOption);
                            String localizedOption = replaceCdnUrlsWithLocal(originalOption);
                            log.warn("🔄 替换后选项 {}: {}", (char)('A' + j), localizedOption);
                            optionList.add(localizedOption);
                        }
                        dto.setOptions(optionList);
                    }

                    // ✅ 导入前检查重复题目
                    // 使用题目内容 + 知识点 + 难度级别 检查是否已存在
                    boolean isDuplicate = checkQuestionDuplicate(
                        dto.getQuestionContent(),
                        dto.getKnowledgePoint(),
                        dto.getDifficultyLevel()
                    );
                    
                    if (isDuplicate) {
                        log.warn("⚠️ 第 {} 道题目重复，跳过保存: {}", i + 1, dto.getQuestionContent().substring(0, Math.min(30, dto.getQuestionContent().length())));
                        failed++;
                        continue;
                    }

                    // ⭐ 保存到临时表（不直接保存到正式题库）
                    try {
                        QuestionImportTemp temp = convertDtoToTemp(dto, record.getId(), i + 1);
                        
                        // ⭐ 如果有图片，从题目内容中提取实际使用的图片
                        if (savedImageUrls != null && !savedImageUrls.isEmpty()) {
                            // 1. 从题目内容中提取 Markdown 图片引用（如 ![](images/image_1.png)）
                            List<String> usedFilenames = extractImageFilenames(dto.getQuestionContent());
                            
                            if (!usedFilenames.isEmpty()) {
                                // 2. 根据文件名筛选出对应的图片 URL
                                List<String> usedImageUrls = filterImageUrls(usedFilenames, savedImageUrls);
                                
                                if (!usedImageUrls.isEmpty()) {
                                    // 3. 保存图片路径到临时题目
                                    temp.setQuestionImagesPath(JSONUtil.toJsonStr(usedImageUrls));
                                    log.info("✅ 第 {} 道题目包含 {} 张图片（从 {} 张中筛选）", 
                                        i + 1, usedImageUrls.size(), savedImageUrls.size());
                                } else {
                                    log.warn("⚠️ 第 {} 道题目引用了图片，但未能匹配到 URL: {}", i + 1, usedFilenames);
                                }
                            } else {
                                log.debug("第 {} 道题目不包含图片引用", i + 1);
                            }
                        }
                        
                        tempMapper.insert(temp);
                        success++;
                        log.info("✅ 第 {} 道题目保存成功: {}", i + 1, dto.getQuestionContent());
                    } catch (Exception saveEx) {
                        log.error("❌ 保存第 {} 道题目失败: {}", i + 1, saveEx.getMessage());
                        failed++;
                        // 不抛出异常，继续处理下一道题
                    }

                } catch (Exception e) {
                    log.error("❌ 处理第 {} 道题目失败: {}", i + 1, e.getMessage(), e);
                    failed++;
                    // 不抛出异常，继续处理下一道题
                }
            }

        } catch (Exception e) {
            log.error("❌ 解析 AI 结果失败: {}", e.getMessage(), e);
            log.error("失败时的 AI 响应内容: {}", analysisResult);
            // 即使解析失败，也返回统计结果，而不是抛出异常
            return new int[]{0, 0, 0};
        }

        log.info("=== 题目保存完成: 总数={}, 成功={}, 失败={} ===", total, success, failed);
        return new int[]{total, success, failed};
    }

    /**
     * 获取导入记录列表
     */
    public Map<String, Object> getImportList(int page, int pageSize, String status) {
        Page<QuestionImportRecord> queryPage = new Page<>(page, pageSize);
        LambdaQueryWrapper<QuestionImportRecord> wrapper = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(status)) {
            wrapper.eq(QuestionImportRecord::getStatus, status);
        }
        wrapper.orderByDesc(QuestionImportRecord::getCreatedTime);

        Page<QuestionImportRecord> resultPage = importMapper.selectPage(queryPage, wrapper);

        List<QuestionImportVO> voList = new ArrayList<>();
        for (QuestionImportRecord record : resultPage.getRecords()) {
            voList.add(convertToVO(record));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("list", voList);
        result.put("total", resultPage.getTotal());
        return result;
    }

    /**
     * 获取导入记录详情
     */
    public QuestionImportVO getImportDetail(Long id) {
        QuestionImportRecord record = importMapper.selectById(id);
        if (record == null) {
            throw new RuntimeException("导入记录不存在");
        }
        return convertToVO(record);
    }

    /**
     * 获取导入记录（内部使用）
     */
    public QuestionImportRecord getImportRecordById(Long id) {
        QuestionImportRecord record = importMapper.selectById(id);
        if (record == null) {
            return null;
        }
        return record;
    }

    /**
     * 删除导入记录
     */
    @Transactional
    public void deleteImport(Long id) {
        QuestionImportRecord record = importMapper.selectById(id);
        if (record == null) {
            throw new RuntimeException("导入记录不存在");
        }

        log.info("开始删除导入记录及其关联数据: id={}, fileName={}, status={}", id, record.getFileName(), record.getStatus());

        // 1. 删除临时题目并收集图片路径
        List<QuestionImportTemp> tempList = tempMapper.selectByImportRecordId(id);
        Set<String> imagePaths = new HashSet<>();
        if (tempList != null && !tempList.isEmpty()) {
            for (QuestionImportTemp temp : tempList) {
                collectImagePathsFromJson(temp.getQuestionImagesPath(), imagePaths);
                collectImagePathsFromJson(temp.getOptionsImagesPath(), imagePaths);
            }
            tempMapper.deleteByImportRecordId(id);
            log.info("已删除导入记录 {} 对应的临时题目 {} 条", id, tempList.size());
        }

        // 2. 逻辑删除导入记录本身（MyBatis-Plus 逻辑删除）
        int result = importMapper.deleteById(id);
        if (result == 0) {
            throw new RuntimeException("删除失败");
        }
        log.info("成功删除导入记录: id={}, fileName={}", id, record.getFileName());

        // 3. 删除原始上传文件
        try {
            if (StrUtil.isNotBlank(record.getFilePath())) {
                File file = new File(record.getFilePath());
                if (file.exists() && file.isFile()) {
                    boolean deleted = file.delete();
                    log.info("删除物理文件{}: {}", deleted ? "成功" : "失败", record.getFilePath());
                } else {
                    log.warn("物理文件不存在或不是文件: {}", record.getFilePath());
                }
            }
        } catch (Exception e) {
            log.warn("删除物理文件失败: " + record.getFilePath(), e);
        }

        // 4. 删除题目/选项图片文件（题目确认界面保存的本地图片）
        deleteImageFilesSafely(imagePaths);
    }

    /**
     * 从 JSON 数组字符串中解析图片路径并加入集合
     */
    private void collectImagePathsFromJson(String json, Set<String> imagePaths) {
        if (StrUtil.isBlank(json) || imagePaths == null) {
            return;
        }
        try {
            List<String> list = JSONUtil.toList(json, String.class);
            imagePaths.addAll(list);
        } catch (Exception e) {
            log.warn("解析图片路径 JSON 失败: {}", e.getMessage());
        }
    }

    /**
     * 根据相对路径删除图片文件
     * 路径通常以 /uploads/ 开头或为类似 questions/images/20251203/xxx.png 的相对路径
     */
    private void deleteImageFilesSafely(Set<String> imagePaths) {
        if (imagePaths == null || imagePaths.isEmpty()) {
            return;
        }
        // 确定上传根目录
        String baseUploadPath = uploadPath;
        if (StrUtil.isBlank(baseUploadPath)) {
            baseUploadPath = System.getProperty("user.home") + File.separator + "business-integration-uploads";
        }

        for (String path : imagePaths) {
            if (StrUtil.isBlank(path)) {
                continue;
            }
            try {
                String relativePath = path;
                // 去掉前缀 /uploads/，只保留相对目录
                if (relativePath.startsWith("/uploads/")) {
                    relativePath = relativePath.substring("/uploads/".length());
                } else if (relativePath.startsWith("uploads/")) {
                    relativePath = relativePath.substring("uploads/".length());
                }
                File file = new File(baseUploadPath, relativePath);
                if (file.exists() && file.isFile()) {
                    boolean deleted = file.delete();
                    log.info("删除图片文件{}: {}", deleted ? "成功" : "失败", file.getAbsolutePath());
                } else {
                    log.warn("图片文件不存在或不是文件: {}", file.getAbsolutePath());
                }
            } catch (Exception e) {
                log.warn("删除图片文件异常: {} - {}", path, e.getMessage());
            }
        }
    }

    /**
     * 批量删除导入记录
     */
    public void deleteImportBatch(List<Long> recordIds) {
        if (CollUtil.isEmpty(recordIds)) {
            throw new RuntimeException("请选择要删除的导入记录");
        }

        QuestionImportService proxy = applicationContext.getBean(QuestionImportService.class);
        List<Long> failed = new ArrayList<>();
        int successCount = 0;

        for (Long id : recordIds) {
            if (id == null) {
                continue;
            }
            try {
                proxy.deleteImport(id);
                successCount++;
            } catch (Exception e) {
                failed.add(id);
                log.error("批量删除导入记录失败: id={}", id, e);
            }
        }

        if (successCount == 0) {
            throw new RuntimeException("未找到可删除的导入记录");
        }

        if (!failed.isEmpty()) {
            throw new RuntimeException("部分导入记录删除失败: " + failed);
        }
    }

    /**
     * 转换为 VO
     */
    private QuestionImportVO convertToVO(QuestionImportRecord record) {
        QuestionImportVO vo = BeanUtil.copyProperties(record, QuestionImportVO.class);

        // 获取 AI 提供商和模型名称
        if (record.getAiProviderId() != null) {
            SysAiProvider provider = aiProviderMapper.selectById(record.getAiProviderId());
            if (provider != null) {
                vo.setAiProviderName(provider.getProviderName());
            }
        }
        if (record.getAiModelId() != null) {
            SysAiModel model = aiModelMapper.selectById(record.getAiModelId());
            if (model != null) {
                vo.setAiModelName(model.getModelName());
            }
        }

        return vo;
    }

    /**
     * 生成唯一文件名
     */
    private String generateUniqueFileName(String originalFileName) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String extension = getFileExtension(originalFileName);
        String nameWithoutExt = originalFileName.substring(0, originalFileName.lastIndexOf('.'));
        return nameWithoutExt + "_" + timestamp + "." + extension;
    }

    /**
     * 获取文件扩展名
     */
    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
    }
    
    /**
     * 获取当前 AI 配置信息（从 ai-privacy 读取）
     * @return [providerId, modelId] 或 null
     */
    private String[] getAiConfigInfo() {
        try {
            // 从 AI 隐私配置中读取模型 ID
            com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.business.integration.entity.SysConfig> wrapper = 
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
            wrapper.eq(com.business.integration.entity.SysConfig::getConfigGroup, "ai-privacy")
                    .eq(com.business.integration.entity.SysConfig::getConfigKey, "ai-privacy.low.defaultModel");
            
            com.business.integration.entity.SysConfig modelConfig = 
                configMapper.selectOne(wrapper);
            
            if (modelConfig == null || modelConfig.getConfigValue() == null) {
                log.warn("未找到 AI 隐私配置中的默认模型");
                return null;
            }
            
            String modelId = modelConfig.getConfigValue();
            
            // 查询模型信息
            com.business.integration.entity.SysAiModel model = aiModelMapper.selectById(modelId);
            if (model == null) {
                log.warn("未找到模型: {}", modelId);
                return null;
            }
            
            // 返回 [providerId, modelId]
            return new String[]{
                model.getProviderId().toString(),
                model.getId().toString()
            };
        } catch (Exception e) {
            log.error("获取 AI 配置信息失败", e);
            return null;
        }
    }

    /**
     * 检查题目是否重复
     * @param questionContent 题目内容
     * @param knowledgePoint 知识点
     * @param difficultyLevel 难度级别
     * @return true 表示重复，false 表示不重复
     */
    private boolean checkQuestionDuplicate(String questionContent, String knowledgePoint, Integer difficultyLevel) {
        if (questionContent == null || knowledgePoint == null || difficultyLevel == null) {
            return false; // 如果关键信息为空，则不认为是重复
        }

        // 使用题目内容 + 知识点 + 难度级别 作为唯一标识
        LambdaQueryWrapper<Question> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(Question::getQuestionContent, questionContent)
                    .eq(Question::getKnowledgePoint, knowledgePoint)
                    .eq(Question::getDifficultyLevel, difficultyLevel);

        return questionBankService.getQuestionCount(queryWrapper) > 0;
    }

    // ==================== 新增：题库录入升级功能 ====================

    /**
     * 构建增强版 AI 分析提示词（支持多知识点、难度评估）
     */
    private String buildEnhancedAnalysisPrompt(String content, String grade, String subjectType,
                                                 List<KnowledgePointInfo> knowledgePoints) {
        // 构建知识点列表JSON
        JSONArray kpArray = new JSONArray();
        for (KnowledgePointInfo kp : knowledgePoints) {
            JSONObject kpObj = new JSONObject();
            kpObj.set("id", kp.getId());
            kpObj.set("name", kp.getName());
            kpObj.set("description", kp.getDescription());
            kpObj.set("importance", kp.getImportance());
            kpObj.set("inherentDifficulty", kp.getInherentDifficulty());
            kpArray.add(kpObj);
        }
        
        // ⭐ 数学科目：使用转换提示词（转换为选择题/判断题）
        if ("数学".equals(subjectType)) {
            return buildMathConversionPrompt(grade, subjectType, kpArray.toStringPretty(), content);
        }
        
        // ⭐ 其他科目：使用原有的通用提示词
        return buildDefaultAnalysisPrompt(grade, subjectType, kpArray.toStringPretty(), content);
    }
    
    /**
     * 📐 数学科目专用：转换为选择题或判断题的提示词
     */
    private String buildMathConversionPrompt(String grade, String subjectType, String knowledgePointsJson, String content) {
        return String.format("""
            你是一位专业的数学出题专家。请分析以下试卷内容，并将所有题目转换为标准的选择题或判断题格式。
            
            【年级】%s
            【学科】%s（转换模式：所有题目转换为选择题或判断题）
            【该年级学科的知识点列表】
            %s
            
            ⚠️ 【内容验证 - 必须首先检查】
            请先检查下面的"试卷内容"部分：
            1. **如果试卷内容为空或少于50个字符**：
               - 不要生成任何题目
               - 不要尝试创建示例题目
               - 只返回以下错误提示的 JSON：
               ```json
               {
                 "error": "试卷内容为空或过短",
                 "message": "未检测到有效的试卷内容，请检查文件上传是否成功，或文件格式是否正确。",
                 "contentLength": 实际字符数
               }
               ```
            
            2. **如果试卷内容有效（超过50个字符）**：
               - 继续按照下面的要求提取和转换题目
            
            ⚠️ 【图片引用处理规则 - 非常重要】
            
            1. **题目内容中的图片**：
               - Markdown 格式的图片引用（如 ![](images/xxx.jpg) 或 ![](https://cdn.../xxx.jpg)）**必须原样保留**
               - 不要删除 ![](...)，不要替换为 () 或 [图片] 等占位符
               - 保持图片引用在题目中的原始位置
            
            2. **选项中的图片**：
               - ⭐ 如果原题的选项是图片，**必须保留图片引用**，格式为："A. ![](images/xxx.jpg)"
               - ❌ 不要将图片转换为文字描述（如"第一幅图"、"第二幅图"）
               - ✅ 正确格式："A. ![](images/hash1.jpg)"
               - ❌ 错误格式："A. 第一幅图"
            
            3. **正确示例**：
               
               **示例1 - 题目有图片，选项也是图片**：
               ```json
               {
                 "questionContent": "如图是由5个相同的小正方体木块搭成的，从上面看到的图形是（）\\n\\n![](images/hash1.jpg)",
                 "questionType": "选择题",
                 "options": [
                   "A. ![](images/hash2.jpg)",
                   "B. ![](images/hash3.jpg)",
                   "C. ![](images/hash4.jpg)",
                   "D. ![](images/hash5.jpg)"
                 ],
                 "correctAnswer": "B"
               }
               ```
               
               **示例2 - 题目有图片，选项是文字**：
               ```json
               {
                 "questionContent": "如图：从正面看和侧面看到的形状相同。\\n\\n![](images/hash1.jpg)",
                 "questionType": "判断题",
                 "options": [],
                 "correctAnswer": "对"
               }
               ```
               
               **示例3 - 选项混合（文字+图片）**：
               ```json
               {
                 "questionContent": "下列哪个图形是正方形？",
                 "questionType": "选择题",
                 "options": [
                   "A. ![](images/hash1.jpg)",
                   "B. ![](images/hash2.jpg)",
                   "C. 以上都不是",
                   "D. 以上都是"
                 ],
                 "correctAnswer": "A"
               }
               ```
            
            【转换要求】
            
            ### 单选题格式（适合计算题、概念题、应用题）
            - 必须提供题目和4个选项（A、B、C、D）
            - 一个选项为正确答案，其他三个是合理干扰项
            - 选项之间难度相近，避免过于明显
            - 必须根据原题的正确答案生成相应选项
            
            ### 判断题格式（适合概念理解、推理题、真假判断）
            - 提供一个清晰的判断陈述句
            - 学生只需判断对（✓）或错（✗）
            
            【重要说明】
            1. **必须转换**：无论原题是什么格式（计算、填空、应用等），都必须转换为选择题或判断题
            2. **选择策略**：
               - 计算题 → 转为单选题（提供4个数值选项）
               - 填空题 → 转为单选题或判断题
               - 应用题 → 转为单选题（答案作为选项）
               - 已有选项的选择题 → 保持为选择题或改善选项
               - 判断题 → 保持为判断题或转为更清晰的格式
            3. **答案解析**：必须根据原题的正确答案生成详细的解析
            4. **如果提供了图片**：请直接从图片中识别所有题目并进行转换
            5. 文本中的 [数学公式] 表示此处有数学公式，请根据上下文推断公式内容
            6. 文本中的 [图片] 表示此处有图表或图形，请在题目中说明
            
            【输出格式】
            ```json
            [
              {
                "questionContent": "转换后的题目内容",
                "questionType": "选择题或判断题",
                "options": ["A. 选项1", "B. 选项2", "C. 选项3", "D. 选项4"],
                "correctAnswer": "正确答案（A/B/C/D 或 对/错）",
                "answerAnalysis": "详细的答案解析，包括解题思路和关键知识点",
                "knowledgePoints": [
                  {
                    "id": "知识点ID（从上面列表中选择，必须精确匹配）",
                    "name": "知识点名称",
                    "isPrimary": true,
                    "weight": 0.8,
                    "description": "该知识点在本题中的考察方式"
                  }
                ],
                "difficultyLevel": 2,
                "difficultyReason": "难度评估理由"
              }
            ]
            ```
            
            【提取要求】
            1. 从文本或图片中识别出所有题目，不要遗漏任何一道题
            2. 转换所有题目为选择题或判断题格式
            3. 知识点匹配：从上面提供的知识点列表中选择，id 必须精确匹配
            4. 难度评估：difficultyLevel 1-5（1最简单，5最难）
            5. 只输出 JSON（错误提示或题目数组），不要有其他说明文字
            
            试卷内容：
            %s
            """, grade, subjectType, knowledgePointsJson, content);
    }
    
    /**
     * 📝 其他科目通用提示词（保持原有逻辑）
     */
    private String buildDefaultAnalysisPrompt(String grade, String subjectType, String knowledgePointsJson, String content) {
        return String.format("""
            你是一个专业的题目提取助手。请分析以下试卷内容，提取出所有题目，并按照以下 JSON 格式输出：
            
            【年级】%s
            【学科】%s
            【该年级学科的知识点列表】
            %s
            
            ⚠️ 【内容验证 - 必须首先检查】
            请先检查下面的"试卷内容"部分：
            1. **如果试卷内容为空或少于50个字符**：
               - 不要生成任何题目
               - 不要尝试创建示例题目
               - 只返回以下错误提示的 JSON：
               ```json
               {
                 "error": "试卷内容为空或过短",
                 "message": "未检测到有效的试卷内容，请检查文件上传是否成功，或文件格式是否正确。",
                 "contentLength": 实际字符数
               }
               ```
            
            2. **如果试卷内容有效（超过50个字符）**：
               - 继续按照下面的要求提取题目
            
            ⚠️ 【图片引用处理规则 - 非常重要】
            1. 如果试卷内容中包含 Markdown 图片引用（如 ![](images/image_1.png) 或 ![](image_1.png)）：
               - **必须在 questionContent 中保留原始图片引用格式**
               - 不要删除 ![](...)，不要替换为 () 或 [图片] 等占位符
               - 保持图片引用在题目中的原始位置
            
            2. 正确示例：
               ```json
               {
                 "questionContent": "如图：从正面看和侧面看到的形状相同。\\n\\n![](images/image_1.png)",
                 "questionType": "判断题"
               }
               ```
            
            3. 错误示例（不要这样做）：
               ```json
               {
                 "questionContent": "如图：从正面看和侧面看到的形状相同。()",
                 "questionType": "判断题"
               }
               ```
            
            【输出格式】
            ```json
            [
              {
                "questionContent": "题目内容",
                "questionType": "题型（选择题、填空题、解答题、判断题、简答题、计算题、应用题）",
                "options": ["A. 选项1", "B. 选项2", "C. 选项3", "D. 选项4"],
                "correctAnswer": "正确答案",
                "answerAnalysis": "答案解析",
                "knowledgePoints": [
                  {
                    "id": "知识点ID（从上面列表中选择，必须精确匹配）",
                    "name": "知识点名称",
                    "isPrimary": true,
                    "weight": 0.8,
                    "description": "该知识点在本题中的考察方式"
                  }
                ],
                "difficultyLevel": 3,
                "difficultyReason": "难度评估理由"
              }
            ]
            ```
            
            【重要说明】
            1. **如果提供了图片**：请直接从图片中识别所有题目，包括题号、题目内容、选项、答案等
            2. 文本中的 [数学公式] 表示此处有数学公式，请根据上下文推断公式内容
            3. 文本中的 [图片] 表示此处有图表或图形，请在题目中说明
            4. [表格] 标记表示表格内容，表格内容会以 "内容1 | 内容2" 形式呈现
            5. 如果题目内容不完整（如缺少公式或图片），请在 questionContent 中标注"需要参考原卷"
            
            【提取要求】
            1. **从图片或文本中识别出所有题目，不要遗漏任何一道题**
            2. **知识点匹配**：
               - 从上面提供的知识点列表中选择，id 必须精确匹配
               - 一道题可以对应多个知识点（综合题）
               - 标记主要知识点（isPrimary: true）和次要知识点（isPrimary: false）
               - 设置权重（0-1之间，主要知识点权重更高）
               - 如果找不到完全匹配的知识点，选择最接近的，或者不填写 knowledgePoints 字段
            3. **难度评估**：
               - difficultyLevel: 1-5（1最简单，5最难）
               - 考虑：知识点数量、计算复杂度、思维深度、应用场景
               - 提供 difficultyReason 说明难度评估的理由
            4. **题型识别**：
               - 准确识别题型：选择题、填空题、解答题、判断题、简答题、计算题、应用题
            5. 如果是选择题，提取选项；如果不是选择题，options 字段为空数组
            6. 提供详细的答案解析，包括解题思路、关键知识点
            7. 只输出 JSON（错误提示或题目数组），不要有其他说明文字
            
            试卷内容：
            %s
            """, grade, subjectType, knowledgePointsJson, content);
    }

    /**
     * 从 Neo4j 获取指定年级、学科和学期的知识点列表
     */
    private List<KnowledgePointInfo> getKnowledgePointsByGradeAndSubject(String grade,
                                                                          String subjectType,
                                                                          String semester,
                                                                          String edition,
                                                                          boolean includeQuestionTypes) {
        log.info("从 Neo4j 获取知识点列表: grade={}, subject={}, semester={}, edition={}", grade, subjectType, semester, edition);
        
        try {
            if (StrUtil.isBlank(grade) || StrUtil.isBlank(subjectType)) {
                log.warn("年级或学科为空，跳过知识点查询");
                return Collections.emptyList();
            }

            List<Neo4jKnowledgePoint> kpList = neo4jKpRepository.findByGradeAndSubjectAndSemesterAndEdition(
                grade,
                subjectType,
                StrUtil.isBlank(semester) ? null : semester,
                StrUtil.isBlank(edition) ? null : edition
            );
            log.info("按年级/学科/学期/教材查询，获取到 {} 个知识点", kpList.size());

            return kpList.stream()
                .map(kp -> {
                    KnowledgePointInfo info = new KnowledgePointInfo();
                    info.setId(kp.getId());
                    info.setName(kp.getName());
                    info.setDescription(kp.getDescription());
                    info.setImportance(kp.getImportance());
                    info.setInherentDifficulty(kp.getInherentDifficulty());
                    info.setUnit(kp.getUnit());
                    info.setChapter(kp.getChapter());
                    info.setEditionId(kp.getEditionId());

                    if (includeQuestionTypes) {
                        List<KnowledgePointQuestionType> qtEntities = knowledgePointQuestionTypeRepository.findByKnowledgePoint(kp.getId());
                        if (qtEntities != null && !qtEntities.isEmpty()) {
                            List<KnowledgePointInfo.QuestionTypeInfo> typeInfos = qtEntities.stream()
                                .map(entity -> {
                                    KnowledgePointInfo.QuestionTypeInfo typeInfo = new KnowledgePointInfo.QuestionTypeInfo();
                                    typeInfo.setId(entity.getId());
                                    typeInfo.setName(entity.getDisplayName());
                                    return typeInfo;
                                })
                                .collect(Collectors.toList());
                            info.setQuestionTypes(typeInfos);
                        }
                    }
                    return info;
                })
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("获取知识点列表失败", e);
            return Collections.emptyList();
        }
    }

    /**
     * 解析 AI 返回结果为预览列表（不直接保存）
     */
        public List<QuestionImportPreviewDTO> parseToPreviewList(String analysisResult, String grade, String subject, String edition, String semester) {
        List<QuestionImportPreviewDTO> previewList = new ArrayList<>();
        
        log.info("=== 开始解析 AI 响应为预览列表: grade={}, subject={}, edition={}, semester={} ===", 
                grade, subject, edition, semester);
        
        try {
            // 提取 JSON 内容（去除代码块标记）
            String jsonContent = analysisResult;
            if (jsonContent.contains("```json")) {
                log.info("检测到 JSON 代码块标记，提取内容");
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
                    
                    QuestionImportPreviewDTO dto = new QuestionImportPreviewDTO();
                    dto.setQuestionContent(questionJson.getStr("questionContent"));
                    dto.setQuestionType(questionJson.getStr("questionType"));
                    dto.setCorrectAnswer(questionJson.getStr("correctAnswer"));
                    dto.setAnswerAnalysis(questionJson.getStr("answerAnalysis"));
                    dto.setDifficultyLevel(questionJson.getInt("difficultyLevel"));
                    dto.setDifficultyReason(questionJson.getStr("difficultyReason"));
                    dto.setGrade(grade);
                    dto.setSubject(subject);
                    dto.setEdition(edition);    // ⭐ 教材版本
                    dto.setSemester(semester);  // ⭐ 学期
                    dto.setSource("AI解析");
                    dto.setIsAiGenerated(true);
                    
                    // 处理选项
                    JSONArray options = questionJson.getJSONArray("options");
                    if (options != null && !options.isEmpty()) {
                        List<String> optionList = new ArrayList<>();
                        for (int j = 0; j < options.size(); j++) {
                            optionList.add(options.getStr(j));
                        }
                        dto.setOptions(optionList);
                    }
                    
                    // 处理知识点列表
                    JSONArray kpArray = questionJson.getJSONArray("knowledgePoints");
                    if (kpArray != null && !kpArray.isEmpty()) {
                        List<QuestionImportPreviewDTO.KnowledgePointInfo> kpList = new ArrayList<>();
                        for (int j = 0; j < kpArray.size(); j++) {
                            JSONObject kpJson = kpArray.getJSONObject(j);
                            QuestionImportPreviewDTO.KnowledgePointInfo kpInfo = new QuestionImportPreviewDTO.KnowledgePointInfo();
                            kpInfo.setId(kpJson.getStr("id"));
                            kpInfo.setName(kpJson.getStr("name"));
                            kpInfo.setIsPrimary(kpJson.getBool("isPrimary", true));
                            kpInfo.setWeight(kpJson.getDouble("weight", 1.0));
                            kpInfo.setDescription(kpJson.getStr("description"));
                            kpList.add(kpInfo);
                        }
                        dto.setKnowledgePoints(kpList);
                    } else {
                        // 如果没有知识点，标记为未分类
                        dto.setErrorMessage("AI 未能匹配知识点");
                    }
                    
                    previewList.add(dto);
                    log.info("✅ 第 {} 道题目解析成功", i + 1);
                    
                } catch (Exception e) {
                    log.error("❌ 解析第 {} 道题目失败: {}", i + 1, e.getMessage(), e);
                    // 创建失败记录
                    QuestionImportPreviewDTO errorDto = new QuestionImportPreviewDTO();
                    errorDto.setErrorMessage("解析失败: " + e.getMessage());
                    previewList.add(errorDto);
                }
            }
            
        } catch (Exception e) {
            log.error("❌ 解析 AI 结果失败: {}", e.getMessage(), e);
            throw new RuntimeException("解析 AI 结果失败: " + e.getMessage());
        }
        
        log.info("=== 解析完成: 共 {} 道题目 ===", previewList.size());
        return previewList;
    }

    /**
     * 批量保存题目（预览确认后）
     */
    @Transactional
    public Map<String, Object> batchSaveQuestions(QuestionBatchSaveRequest request) {
        log.info("=== 开始批量保存题目: recordId={}, count={} ===", 
                request.getImportRecordId(), request.getQuestionsToSave().size());
        
        int successCount = 0;
        int failedCount = 0;
        List<String> errorMessages = new ArrayList<>();
        
        // 如果关联了导入记录，读取上传者信息用于写入题目 createdBy 字段
        QuestionImportRecord importRecord = null;
        String uploadBy = null;
        if (request.getImportRecordId() != null) {
            importRecord = importMapper.selectById(request.getImportRecordId());
            if (importRecord != null) {
                uploadBy = importRecord.getCreatedBy();
            }
        }
        
        for (QuestionImportPreviewDTO dto : request.getQuestionsToSave()) {
            try {
                // 1. 保存到 PostgreSQL
                Question pgQuestion = new Question();
                pgQuestion.setQuestionContent(dto.getQuestionContent());
                pgQuestion.setQuestionType(dto.getQuestionType());
                pgQuestion.setCorrectAnswer(dto.getCorrectAnswer());
                pgQuestion.setAnswerAnalysis(dto.getAnswerAnalysis());
                pgQuestion.setDifficultyLevel(dto.getDifficultyLevel());
                pgQuestion.setGrade(dto.getGrade());
                pgQuestion.setSubjectType(dto.getSubject());
                pgQuestion.setEdition(dto.getEdition());        // ⭐ 教材版本
                pgQuestion.setIsAiGenerated(dto.getIsAiGenerated());
                pgQuestion.setIsActive(true);
                // 标注录入者（优先使用导入记录中的上传者，若无则尝试使用当前登录用户）
                if (uploadBy != null && !uploadBy.isBlank()) {
                    pgQuestion.setCreatedBy(uploadBy);
                } else {
                    String currentUser = SecurityUtils.getCurrentUserId();
                    if (currentUser != null) {
                        pgQuestion.setCreatedBy(currentUser);
                    }
                }
                
                // 处理选项
                if (dto.getOptions() != null && !dto.getOptions().isEmpty()) {
                    pgQuestion.setOptions(JSONUtil.toJsonStr(dto.getOptions()));
                }
                
                // 提取主要知识点名称（用于旧表的单一知识点字段）
                if (dto.getKnowledgePoints() != null && !dto.getKnowledgePoints().isEmpty()) {
                    String primaryKpName = dto.getKnowledgePoints().stream()
                        .filter(kp -> kp.getIsPrimary() != null && kp.getIsPrimary())
                        .map(QuestionImportPreviewDTO.KnowledgePointInfo::getName)
                        .findFirst()
                        .orElse(dto.getKnowledgePoints().get(0).getName());
                    pgQuestion.setKnowledgePoint(primaryKpName);
                }
                
                questionMapper.insert(pgQuestion);
                String questionId = pgQuestion.getId();
                log.info("✅ 题目保存到 PostgreSQL 成功: id={}", questionId);
                
                // 2. 保存到 Neo4j
                createQuestionInNeo4j(questionId, dto);
                
                successCount++;
                
            } catch (Exception e) {
                log.error("❌ 保存题目失败: {}", e.getMessage(), e);
                failedCount++;
                errorMessages.add(e.getMessage());
            }
        }
        
        // 3. 更新导入记录
        if (request.getImportRecordId() != null) {
            QuestionImportRecord record = importMapper.selectById(request.getImportRecordId());
            if (record != null) {
                record.setExtractedCount(request.getQuestionsToSave().size());
                record.setSuccessQuestions(successCount);
                record.setFailedQuestions(failedCount);
                record.setStatus(failedCount == 0 ? "SUCCESS" : "PARTIAL_SUCCESS");
                record.setProgress(100);
                record.setUpdatedTime(LocalDateTime.now());
                importMapper.updateById(record);
            }
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("successCount", successCount);
        result.put("failedCount", failedCount);
        result.put("errorMessages", errorMessages);
        
        log.info("=== 批量保存完成: 成功={}, 失败={} ===", successCount, failedCount);
        return result;
    }

    /**
     * 在 Neo4j 中创建题目节点和关系
     */
    /**
     * 创建题目到 Neo4j（使用统一同步服务）
     * ⭐ 新迁移方案：同步题目后建立题型关系
     */
    private void createQuestionInNeo4j(String questionId, QuestionImportPreviewDTO dto) {
        try {
            // 1. 同步题目基本信息到 Neo4j
            if (neo4jQuestionSyncService != null) {
                neo4jQuestionSyncService.syncQuestionToNeo4j(questionId);
                log.info("✅ 题目已通过同步服务保存到 Neo4j: id={}", questionId);
                
                // 2. 建立题型关系（新迁移方案）
                if (dto.getQuestionTypeId() != null && !dto.getQuestionTypeId().isBlank()) {
                    // 如果提供了题型ID，直接建立关系
                    neo4jQuestionSyncService.linkQuestionToType(questionId, dto.getQuestionTypeId());
                } else if (dto.getKnowledgePoints() != null && !dto.getKnowledgePoints().isEmpty()) {
                    // 如果没有提供题型ID，但提供了知识点，尝试自动选择第一个题型（降级方案）
                    String primaryKpId = dto.getKnowledgePoints().stream()
                        .filter(kp -> kp.getIsPrimary() != null && kp.getIsPrimary())
                        .map(QuestionImportPreviewDTO.KnowledgePointInfo::getId)
                        .filter(id -> id != null && !id.isBlank())
                        .findFirst()
                        .orElse(dto.getKnowledgePoints().get(0).getId());
                    
                    if (primaryKpId != null && !primaryKpId.isBlank()) {
                        neo4jQuestionSyncService.linkQuestionToTypeByKnowledgePoint(questionId, primaryKpId);
                    } else {
                        log.warn("⚠️ 题目没有有效的知识点ID，无法建立题型关系: questionId={}", questionId);
                    }
                } else {
                    log.warn("⚠️ 题目没有提供题型ID或知识点ID，无法建立题型关系: questionId={}", questionId);
                }
            }
        } catch (Exception e) {
            log.error("❌ 保存题目到 Neo4j 失败: questionId={}", questionId, e);
            // 不抛出异常，允许 PostgreSQL 保存成功即可
        }
    }

    /**
     * 知识点信息（内部类）
     */
    @Data
    private static class KnowledgePointInfo {
        private String id;
        private String name;
        private String description;
        private Integer importance;
        private Integer inherentDifficulty;
        private String unit;
        private String chapter;
        private String editionId;
        private List<QuestionTypeInfo> questionTypes;

        @Data
        private static class QuestionTypeInfo {
            private String id;
            private String name;
        }
    }

    /**
     * 将文件转换为 Markdown（使用 MineRu API）
     * 
     * @param file 待转换的文件
     * @return Markdown 文本
     */
    public String convertFileToMarkdown(MultipartFile file) throws IOException {
        log.info("开始将文件转换为 Markdown: {}", file.getOriginalFilename());
        
        MarkdownConvertService.ConvertResult result = markdownConvertService.convertToMarkdown(file);
        
        if (result.isSuccess()) {
            log.info("✅ Markdown 转换成功: {} 字符, {} 张图片", 
                result.getMarkdown().length(), result.getImages().size());
            return result.getMarkdown();
        } else {
            throw new RuntimeException("Markdown 转换失败: " + result.getMessage());
        }
    }
    
    /**
     * 改进的导入流程：支持本地图片存储
     * 
     * @param file 上传的文件
     * @param grade 年级
     * @param subjectType 学科
     */
    @Transactional
    public String importQuestionsWithLocalImages(MultipartFile file, String grade, String subjectType) throws IOException {
        String recordId = UUID.randomUUID().toString();
        
        log.info("========== 开始导入题目: recordId={} ==========", recordId);
        
        // 1. Markdown 转换
        log.info("第 1 步: 转换 PDF 为 Markdown...");
        MarkdownConvertService.ConvertResult convertResult = 
            markdownConvertService.convertToMarkdown(file);
        
        if (!convertResult.isSuccess()) {
            throw new RuntimeException("Markdown 转换失败");
        }
        
        String markdown = convertResult.getMarkdown();
        List<MarkdownConvertService.Image> extractedImages = convertResult.getImages();
        
        log.info("✅ 转换成功: {} 字符, {} 张图片", markdown.length(), extractedImages.size());
        
        // 2. 保存题目图片到本地
        log.info("第 2 步: 保存题目图片到本地...");
        String imagePathsJson = "{}";
        
        if (!extractedImages.isEmpty()) {
            LocalImageStorageService.ImageStorageResult imageResult = 
                imageStorageService.saveQuestionImages(extractedImages, recordId);
            
            // 构建 JSON 格式的图片路径
            JSONObject pathsObj = new JSONObject();
            JSONArray imageArray = JSONUtil.parseArray(imageResult.getImages());
            pathsObj.set("images", imageArray);
            imagePathsJson = pathsObj.toString();
            
            // 更新 Markdown 中的图片引用
            for (LocalImageStorageService.ImagePath imgPath : imageResult.getImages()) {
                String imageUrl = imageStorageService.getImageUrl(imgPath.getPath());
                markdown = markdown.replace(imgPath.getFilename(), imageUrl);
            }
        }
        
        log.info("✅ 图片已保存和引用已更新");
        
        log.info("========== 导入流程完成: recordId={} ==========", recordId);
        
        return recordId;
    }

    /**
     * 将 QuestionDTO 转换为 QuestionImportTemp
     * 
     * @param dto 题目DTO
     * @param importRecordId 导入记录ID
     * @param sortOrder 排序
     * @return 临时题目实体
     */
    private QuestionImportTemp convertDtoToTemp(QuestionDTO dto, Long importRecordId, int sortOrder) {
        QuestionImportTemp temp = new QuestionImportTemp();
        temp.setId(UUID.randomUUID().toString().replace("-", ""));
        temp.setImportRecordId(importRecordId);
        temp.setQuestionContent(dto.getQuestionContent());
        
        // 将选项列表转为 JSON 字符串
        if (dto.getOptions() != null) {
            temp.setOptions(JSONUtil.toJsonStr(dto.getOptions()));
        }
        
        temp.setCorrectAnswer(dto.getCorrectAnswer());
        temp.setAnswerAnalysis(dto.getAnswerAnalysis());
        // 图片路径会在调用方设置，这里留空
        temp.setQuestionImagesPath(null);
        temp.setOptionsImagesPath(null);
        temp.setGrade(dto.getGrade());
        temp.setSubjectType(dto.getSubjectType());
         temp.setSemester(dto.getSemester());
        temp.setEdition(dto.getEdition());
        temp.setUnit(dto.getUnit());
        temp.setChapter(dto.getChapter());
        temp.setKnowledgePoint(dto.getKnowledgePoint());
        temp.setDifficultyLevel(dto.getDifficultyLevel());
        temp.setStatus("PENDING");  // 初始状态为待确认
        temp.setSortOrder(sortOrder);
        temp.setCreatedTime(LocalDateTime.now());
        temp.setUpdatedTime(LocalDateTime.now());
        if (dto.getKnowledgePointTypes() != null && !dto.getKnowledgePointTypes().isEmpty()) {
            temp.setKnowledgePointTypes(JSONUtil.toJsonStr(dto.getKnowledgePointTypes()));
        }
        
        return temp;
    }
}



