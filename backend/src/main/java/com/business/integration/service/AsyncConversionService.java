package com.business.integration.service;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 异步转换服务
 *
 * 处理大文件转换，避免阻塞主线程
 * 特性：
 *  - @Async 异步处理
 *  - 进度追踪（0-100%）
 *  - 任务队列管理
 *  - 转换结果缓存
 *
 * @author 业务集成团队
 * @since 2025-10-31
 */
@Slf4j
@Service
public class AsyncConversionService {

    @Autowired
    private MarkdownConvertService markdownConvertService;

    @Autowired
    private LocalImageStorageService imageStorageService;

    @Autowired
    private ConversionCacheService conversionCacheService;

    // 记录异步任务的进度
    private final Map<String, ConversionProgress> progressMap = new ConcurrentHashMap<>();

    // 记录异步任务的结果
    private final Map<String, ConversionTaskResult> resultMap = new ConcurrentHashMap<>();

    /**
     * 异步执行文件转换
     *
     * @param taskId 任务 ID
     * @param file 待转换的文件
     * @param questionId 题目 ID
     */
    @Async("taskExecutor")
    public void convertFileAsync(String taskId, MultipartFile file, String questionId) {
        log.info("🚀 开始异步转换任务: {}", taskId);

        ConversionProgress progress = new ConversionProgress();
        progress.setTaskId(taskId);
        progress.setStatus("RUNNING");
        progress.setProgressPercentage(0);
        progressMap.put(taskId, progress);

        ConversionTaskResult result = new ConversionTaskResult();
        result.setTaskId(taskId);

        try {
            // 步骤 1: 验证文件 (10%)
            updateProgress(taskId, "验证文件...", 10);

            // 步骤 2: 计算哈希 (20%)
            updateProgress(taskId, "计算文件哈希...", 20);
            String hash = conversionCacheService.generateFileHash(file.getBytes());

            // 步骤 3: 查询缓存 (30%)
            updateProgress(taskId, "查询缓存...", 30);
            ConversionCacheService.CachedConversionResult cached = 
                conversionCacheService.getCachedResult(hash);

            String markdown;
            List<MarkdownConvertService.Image> images = new ArrayList<>();

            if (cached != null) {
                log.info("✅ 缓存命中: {}", taskId);
                markdown = cached.getMarkdown();
                updateProgress(taskId, "缓存命中，跳过转换", 50);
            } else {
                // 步骤 4: 调用 API 转换 (40-60%)
                updateProgress(taskId, "调用 MineRu API...", 40);
                MarkdownConvertService.ConvertResult convertResult =
                    markdownConvertService.convertToMarkdown(file);

                if (!convertResult.isSuccess()) {
                    throw new RuntimeException("转换失败: " + convertResult.getMessage());
                }

                markdown = convertResult.getMarkdown();
                images = convertResult.getImages();

                // 保存到缓存
                conversionCacheService.putCachedResult(hash, markdown, images.size());
                updateProgress(taskId, "转换完成，保存缓存", 60);
            }

            // 步骤 5: 保存图片到本地 (70-80%)
            updateProgress(taskId, "保存图片到本地...", 70);

            LocalImageStorageService.ImageStorageResult imageResult = null;
            if (!images.isEmpty()) {
                imageResult = imageStorageService.saveQuestionImages(images, questionId);
            }
            updateProgress(taskId, "图片保存完成", 80);

            // 步骤 6: 更新数据库 (90%)
            updateProgress(taskId, "更新数据库...", 90);
            // 这里可以添加数据库更新逻辑
            // questionService.updateWithMarkdown(questionId, markdown, imagePaths);

            // 步骤 7: 完成 (100%)
            updateProgress(taskId, "转换完成!", 100);

            result.setSuccess(true);
            result.setMarkdown(markdown);
            result.setImages(imageResult != null ? imageResult.getImages() : new ArrayList<>());
            result.setStatus("COMPLETED");
            result.setMessage("✅ 转换成功");

            log.info("✅ 异步转换任务完成: {}", taskId);

        } catch (Exception e) {
            log.error("❌ 异步转换任务失败: {}", taskId, e);
            updateProgress(taskId, "转换失败: " + e.getMessage(), 0);

            result.setSuccess(false);
            result.setStatus("FAILED");
            result.setMessage("❌ 转换失败: " + e.getMessage());
            result.setError(e.getMessage());
        } finally {
            resultMap.put(taskId, result);

            // 10 分钟后清理进度记录
            new java.util.Timer().schedule(
                new java.util.TimerTask() {
                    @Override
                    public void run() {
                        progressMap.remove(taskId);
                        resultMap.remove(taskId);
                        log.debug("清理任务记录: {}", taskId);
                    }
                },
                10 * 60 * 1000  // 10 分钟
            );
        }
    }

    /**
     * 更新转换进度
     */
    private void updateProgress(String taskId, String message, int percentage) {
        ConversionProgress progress = progressMap.get(taskId);
        if (progress != null) {
            progress.setMessage(message);
            progress.setProgressPercentage(percentage);
            progress.setLastUpdateTime(System.currentTimeMillis());
            log.info("📊 任务进度 [{}]: {} - {}%", taskId, message, percentage);
        }
    }

    /**
     * 获取任务进度
     */
    public ConversionProgress getProgress(String taskId) {
        ConversionProgress progress = progressMap.get(taskId);
        if (progress == null) {
            // 检查是否已完成
            ConversionTaskResult result = resultMap.get(taskId);
            if (result != null) {
                progress = new ConversionProgress();
                progress.setTaskId(taskId);
                progress.setStatus(result.getStatus());
                progress.setProgressPercentage(result.isSuccess() ? 100 : 0);
                progress.setMessage(result.getMessage());
            }
        }
        return progress;
    }

    /**
     * 获取任务结果
     */
    public ConversionTaskResult getResult(String taskId) {
        return resultMap.get(taskId);
    }

    /**
     * 获取所有正在运行的任务
     */
    public List<ConversionProgress> getAllRunningTasks() {
        return new ArrayList<>(progressMap.values());
    }

    /**
     * 转换进度信息
     */
    @Data
    public static class ConversionProgress {
        private String taskId;
        private String status;           // RUNNING, COMPLETED, FAILED
        private int progressPercentage;  // 0-100
        private String message;
        private long startTime = System.currentTimeMillis();
        private long lastUpdateTime = System.currentTimeMillis();

        public long getElapsedTime() {
            return System.currentTimeMillis() - startTime;
        }

        public long getElapsedSeconds() {
            return getElapsedTime() / 1000;
        }
    }

    /**
     * 转换任务结果
     */
    @Data
    public static class ConversionTaskResult {
        private String taskId;
        private boolean success;
        private String status;  // RUNNING, COMPLETED, FAILED
        private String message;
        private String error;
        private String markdown;
        private List<LocalImageStorageService.ImagePath> images = new ArrayList<>();
    }
}
