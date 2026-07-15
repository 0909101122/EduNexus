package com.business.integration.service;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.util.concurrent.TimeUnit;

/**
 * 转换缓存服务
 *
 * 缓存已转换的文件，避免重复调用 MineRu API
 * 特性：
 *  - 文件 MD5 指纹作为缓存 key
 *  - 24 小时过期
 *  - 自动内存管理
 *  - 转换统计
 *
 * @author 业务集成团队
 * @since 2025-10-31
 */
@Slf4j
@Service
public class ConversionCacheService {

    private final Cache<String, CachedConversionResult> conversionCache;
    private long cacheHits = 0;
    private long cacheMisses = 0;

    public ConversionCacheService() {
        // 创建缓存：
        // - 最大 1000 个条目
        // - 24 小时自动过期
        // - 访问后重新计时
        this.conversionCache = CacheBuilder.newBuilder()
            .maximumSize(1000)
            .expireAfterAccess(24, TimeUnit.HOURS)
            .recordStats()
            .build();
        
        log.info("✅ 转换缓存服务初始化完成");
    }

    /**
     * 生成文件的 MD5 指纹
     *
     * @param fileBytes 文件字节
     * @return MD5 哈希值
     */
    public String generateFileHash(byte[] fileBytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] messageDigest = md.digest(fileBytes);
            
            StringBuilder sb = new StringBuilder();
            for (byte b : messageDigest) {
                sb.append(String.format("%02x", b));
            }
            
            return sb.toString();
        } catch (Exception e) {
            log.error("❌ 生成文件哈希失败", e);
            return null;
        }
    }

    /**
     * 从缓存获取已转换的结果
     *
     * @param fileHash 文件哈希值
     * @return 缓存的转换结果，如果不存在则返回 null
     */
    public CachedConversionResult getCachedResult(String fileHash) {
        if (fileHash == null) {
            return null;
        }

        CachedConversionResult result = conversionCache.getIfPresent(fileHash);
        if (result != null) {
            cacheHits++;
            log.info("✅ 缓存命中: {}，累计命中 {}次", fileHash, cacheHits);
            return result;
        }

        cacheMisses++;
        log.debug("❌ 缓存未命中: {}，累计失误 {}次", fileHash, cacheMisses);
        return null;
    }

    /**
     * 将转换结果存入缓存
     *
     * @param fileHash 文件哈希值
     * @param markdown Markdown 内容
     * @param imageCount 图片数量
     */
    public void putCachedResult(String fileHash, String markdown, int imageCount) {
        if (fileHash == null) {
            return;
        }

        CachedConversionResult result = new CachedConversionResult();
        result.setFileHash(fileHash);
        result.setMarkdown(markdown);
        result.setImageCount(imageCount);
        result.setCacheTime(System.currentTimeMillis());

        conversionCache.put(fileHash, result);
        log.info("💾 转换结果已缓存: {} ({}KB, {}张图片)", 
            fileHash, markdown.length() / 1024, imageCount);
    }

    /**
     * 清空所有缓存
     */
    public void clearCache() {
        conversionCache.invalidateAll();
        cacheHits = 0;
        cacheMisses = 0;
        log.info("✅ 转换缓存已清空");
    }

    /**
     * 获取缓存统计信息
     *
     * @return 统计信息
     */
    public CacheStatistics getStatistics() {
        CacheStatistics stats = new CacheStatistics();
        stats.setHitCount(cacheHits);
        stats.setMissCount(cacheMisses);
        stats.setCacheSize(conversionCache.size());
        stats.setHitRate(cacheHits / (double) (cacheHits + cacheMisses) * 100);
        return stats;
    }

    /**
     * 缓存的转换结果
     */
    @Data
    public static class CachedConversionResult {
        private String fileHash;
        private String markdown;
        private int imageCount;
        private long cacheTime;
    }

    /**
     * 缓存统计信息
     */
    @Data
    public static class CacheStatistics {
        private long hitCount;
        private long missCount;
        private long cacheSize;
        private double hitRate;

        @Override
        public String toString() {
            return String.format(
                "缓存统计 - 命中: %d, 失误: %d, 大小: %d, 命中率: %.2f%%",
                hitCount, missCount, cacheSize, hitRate
            );
        }
    }
}
