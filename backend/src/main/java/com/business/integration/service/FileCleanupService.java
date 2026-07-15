package com.business.integration.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * 文件清理服务
 *
 * 负责清理孤立文件、垃圾文件和过期文件
 * 特性：
 *  - 定时自动清理孤立文件（每天凌晨 2 点）
 *  - 清理超过 30 天的临时文件
 *  - 手动清理指定题目的文件
 *  - 详细的日志记录
 *
 * @author 业务集成团队
 * @since 2025-10-31
 */
@Slf4j
@Service
public class FileCleanupService {

    private static final long ONE_MB = 1024 * 1024;
    private static final long FILE_EXPIRY_DAYS = 30;
    private static final String[] TEMP_EXTENSIONS = {".tmp", ".temp", ".bak", ".swp"};

    @Value("${file.upload.base-path:uploads}")
    private String uploadBasePath;

    @Autowired(required = false)
    private LocalImageStorageService imageStorageService;

    // 记录最近清理的文件，避免重复删除
    private final Map<String, Long> recentlyDeletedFiles = new ConcurrentHashMap<>();

    /**
     * 每天凌晨 2 点执行自动清理任务
     * cron 表达式: "0 0 2 * * ?" 表示每天 2:00:00
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void autoCleanup() {
        log.info("🧹 开始执行自动清理任务");
        
        try {
            // 1. 清理过期文件
            cleanupExpiredFiles();
            
            // 2. 清理孤立文件
            cleanupOrphanedFiles();
            
            // 3. 清理临时文件
            cleanupTempFiles();
            
            // 4. 清理记录（防止内存泄漏）
            cleanupDeletedFilesCache();
            
            log.info("✅ 自动清理任务完成");
        } catch (Exception e) {
            log.error("❌ 自动清理任务失败", e);
        }
    }

    /**
     * 清理过期文件（30 天以上未访问）
     */
    private void cleanupExpiredFiles() {
        try {
            log.info("📅 清理过期文件 (超过 {} 天)...", FILE_EXPIRY_DAYS);
            
            File uploadDir = new File(uploadBasePath);
            if (!uploadDir.exists()) {
                log.info("上传目录不存在");
                return;
            }

            long cutoffTime = System.currentTimeMillis() - (FILE_EXPIRY_DAYS * 24 * 60 * 60 * 1000);
            long[] deletedCount = {0};
            long[] deletedSize = {0};

            Files.walk(Paths.get(uploadBasePath))
                .filter(Files::isRegularFile)
                .filter(path -> {
                    try {
                        long lastModified = Files.getLastModifiedTime(path).toMillis();
                        return lastModified < cutoffTime;
                    } catch (IOException e) {
                        return false;
                    }
                })
                .forEach(path -> {
                    try {
                        long fileSize = Files.size(path);
                        Files.delete(path);
                        deletedCount[0]++;
                        deletedSize[0] += fileSize;
                        recordDeletedFile(path.toString());
                        log.debug("删除过期文件: {}", path);
                    } catch (IOException e) {
                        log.warn("无法删除过期文件: {} - {}", path, e.getMessage());
                    }
                });

            log.info("✅ 已清理 {} 个过期文件，释放 {}MB", 
                deletedCount[0], deletedSize[0] / ONE_MB);

        } catch (IOException e) {
            log.error("❌ 清理过期文件失败", e);
        }
    }

    /**
     * 清理孤立文件（没有关联的题目）
     */
    private void cleanupOrphanedFiles() {
        try {
            log.info("🔍 清理孤立文件...");
            
            File questionsDir = new File(uploadBasePath + File.separator + "questions");
            if (!questionsDir.exists()) {
                log.info("题目目录不存在");
                return;
            }

            long[] deletedCount = {0};
            long[] deletedSize = {0};

            // 遍历所有题目目录
            File[] questionDirs = questionsDir.listFiles(File::isDirectory);
            if (questionDirs != null) {
                for (File questionDir : questionDirs) {
                    String questionId = questionDir.getName();
                    
                    // 这里可以添加查询数据库的逻辑
                    // 检查这个题目 ID 是否存在于数据库中
                    // 如果不存在，删除整个目录
                    
                    // 简单示例：检查目录大小
                    long dirSize = getDirectorySize(questionDir);
                    if (dirSize == 0) {
                        // 空目录，删除
                        try {
                            deleteDirectory(questionDir);
                            deletedCount[0]++;
                            log.debug("删除空目录: {}", questionDir);
                        } catch (IOException e) {
                            log.warn("无法删除空目录: {}", questionDir);
                        }
                    }
                }
            }

            log.info("✅ 已清理 {} 个孤立目录", deletedCount[0]);

        } catch (Exception e) {
            log.error("❌ 清理孤立文件失败", e);
        }
    }

    /**
     * 清理临时文件
     */
    private void cleanupTempFiles() {
        try {
            log.info("🗑️  清理临时文件...");
            
            long[] deletedCount = {0};
            long[] deletedSize = {0};

            Files.walk(Paths.get(uploadBasePath))
                .filter(Files::isRegularFile)
                .filter(path -> {
                    String name = path.getFileName().toString().toLowerCase();
                    for (String ext : TEMP_EXTENSIONS) {
                        if (name.endsWith(ext)) {
                            return true;
                        }
                    }
                    return false;
                })
                .forEach(path -> {
                    try {
                        long fileSize = Files.size(path);
                        Files.delete(path);
                        deletedCount[0]++;
                        deletedSize[0] += fileSize;
                        recordDeletedFile(path.toString());
                        log.debug("删除临时文件: {}", path);
                    } catch (IOException e) {
                        log.warn("无法删除临时文件: {}", path);
                    }
                });

            log.info("✅ 已清理 {} 个临时文件，释放 {}MB", 
                deletedCount[0], deletedSize[0] / ONE_MB);

        } catch (IOException e) {
            log.error("❌ 清理临时文件失败", e);
        }
    }

    /**
     * 手动删除题目的所有文件
     *
     * @param questionId 题目 ID
     * @return 删除的文件数量
     */
    public int deleteQuestionFiles(String questionId) {
        try {
            log.info("🗑️  手动删除题目文件: {}", questionId);
            
            String questionDir = uploadBasePath + File.separator + "questions" +
                               File.separator + questionId;
            
            int count = deleteDirectory(new File(questionDir));
            log.info("✅ 已删除题目文件: {} ({}个文件)", questionId, count);
            
            return count;
        } catch (IOException e) {
            log.error("❌ 删除题目文件失败: {}", questionId, e);
            return 0;
        }
    }

    /**
     * 获取上传目录的总大小
     *
     * @return 大小（字节）
     */
    public long getTotalUploadSize() {
        try {
            File uploadDir = new File(uploadBasePath);
            if (!uploadDir.exists()) {
                return 0;
            }
            
            return Files.walk(Paths.get(uploadBasePath))
                .filter(Files::isRegularFile)
                .mapToLong(path -> {
                    try {
                        return Files.size(path);
                    } catch (IOException e) {
                        return 0;
                    }
                })
                .sum();
        } catch (IOException e) {
            log.error("❌ 计算上传目录大小失败", e);
            return 0;
        }
    }

    /**
     * 获取上传目录的统计信息
     *
     * @return 统计信息
     */
    public StorageStatistics getStorageStatistics() {
        try {
            File uploadDir = new File(uploadBasePath);
            if (!uploadDir.exists()) {
                return new StorageStatistics(0, 0, 0);
            }

            long totalSize = 0;
            long fileCount = 0;
            long dirCount = 0;

            try (Stream<Path> paths = Files.walk(Paths.get(uploadBasePath))) {
                Iterator<Path> iterator = paths.iterator();
                while (iterator.hasNext()) {
                    Path path = iterator.next();
                    if (Files.isRegularFile(path)) {
                        fileCount++;
                        totalSize += Files.size(path);
                    } else if (Files.isDirectory(path)) {
                        dirCount++;
                    }
                }
            }

            return new StorageStatistics(fileCount, dirCount, totalSize);
        } catch (IOException e) {
            log.error("❌ 获取存储统计失败", e);
            return new StorageStatistics(0, 0, 0);
        }
    }

    /**
     * 获取目录大小
     */
    private long getDirectorySize(File directory) {
        try {
            return Files.walk(Paths.get(directory.getAbsolutePath()))
                .filter(Files::isRegularFile)
                .mapToLong(path -> {
                    try {
                        return Files.size(path);
                    } catch (IOException e) {
                        return 0;
                    }
                })
                .sum();
        } catch (IOException e) {
            return 0;
        }
    }

    /**
     * 删除目录及其所有内容
     */
    private int deleteDirectory(File directory) throws IOException {
        int count = 0;
        if (directory.exists()) {
            Files.walk(Paths.get(directory.getAbsolutePath()))
                .sorted(Comparator.reverseOrder())
                .forEach(path -> {
                    try {
                        Files.delete(path);
                        recordDeletedFile(path.toString());
                    } catch (IOException e) {
                        log.warn("⚠️  无法删除: {}", path);
                    }
                });
            count++;
        }
        return count;
    }

    /**
     * 清理已删除文件的记录（防止内存泄漏）
     */
    private void cleanupDeletedFilesCache() {
        // 只保留最近 24 小时的记录
        long cutoff = System.currentTimeMillis() - (24 * 60 * 60 * 1000);
        recentlyDeletedFiles.entrySet().removeIf(entry -> entry.getValue() < cutoff);
        
        log.debug("✅ 已清理 {} 个过期记录", 
            recentlyDeletedFiles.size());
    }

    /**
     * 记录已删除的文件
     */
    private void recordDeletedFile(String filePath) {
        recentlyDeletedFiles.put(filePath, System.currentTimeMillis());
    }

    /**
     * 检查文件是否最近被删除
     */
    public boolean wasRecentlyDeleted(String filePath) {
        return recentlyDeletedFiles.containsKey(filePath);
    }

    /**
     * 存储统计信息
     */
    public static class StorageStatistics {
        public long fileCount;
        public long directoryCount;
        public long totalSize;

        public StorageStatistics(long fileCount, long directoryCount, long totalSize) {
            this.fileCount = fileCount;
            this.directoryCount = directoryCount;
            this.totalSize = totalSize;
        }

        public String getSizeInMB() {
            return String.format("%.2f", totalSize / (double) ONE_MB);
        }

        @Override
        public String toString() {
            return String.format("文件: %d, 目录: %d, 总大小: %sMB",
                fileCount, directoryCount, getSizeInMB());
        }
    }
}
