package com.business.integration.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * 本地图片存储服务
 *
 * 负责将 MineRu 返回的图片文件保存到本地并管理路径
 * 特性：
 *  - 自动创建目录结构
 *  - 直接保存图片文件（MineRu 返回的是 JPG/PNG 格式，无需解码）
 *  - 文件名清理和防冲突
 *  - 详细的日志和错误处理
 *  - 图片访问 URL 生成
 *
 * @author 业务集成团队
 * @since 2025-10-31
 */
@Slf4j
@Service
public class LocalImageStorageService {

    // ⚠️ 图片大小限制 - 与 application.yml 中的 file.upload.max-file-size 保持一致
    private static final long MAX_IMAGE_SIZE = 200 * 1024 * 1024;  // 200MB
    private static final String[] VALID_EXTENSIONS = {".png", ".jpg", ".jpeg", ".gif", ".webp"};

    @Value("${file.upload.base-path:uploads}")
    private String uploadBasePath;

    /**
     * 保存题目图片到本地
     *
     * @param images 待保存的图片列表
     * @param questionId 题目 ID
     * @return 存储结果（包含图片路径）
     */
    public ImageStorageResult saveQuestionImages(
            List<MarkdownConvertService.Image> images,
            String questionId) throws IOException {

        ImageStorageResult result = new ImageStorageResult();
        List<ImagePath> imagePaths = new ArrayList<>();

        if (images == null || images.isEmpty()) {
            result.setSuccess(true);
            result.setMessage("没有图片需要保存");
            result.setImages(imagePaths);
            return result;
        }

        try {
            // 创建题目图片目录
            String questionDir = uploadBasePath + File.separator + "questions" +
                               File.separator + questionId + File.separator + "images";
            
            log.info("📁 创建题目图片目录: {}", questionDir);
            Files.createDirectories(Paths.get(questionDir));

            int successCount = 0;
            int failureCount = 0;

            for (MarkdownConvertService.Image img : images) {
                try {
                    if (StrUtil.isBlank(img.getContent())) {
                        log.warn("⚠️  图片内容为空: {}", img.getFilename());
                        failureCount++;
                        continue;
                    }

                    // ✅ MineRu 已经返回 JPG/PNG 格式的图片
                    // 直接转换为字节数组并保存（无需 Base64 解码）
                    byte[] imageBytes = img.getContent().getBytes();

                    // 验证图片大小
                    if (imageBytes.length > MAX_IMAGE_SIZE) {
                        log.warn("⚠️  图片过大 ({}KB > 200MB): {}", 
                            imageBytes.length / 1024, img.getFilename());
                        failureCount++;
                        continue;
                    }

                    // 生成文件名
                    String fileName = sanitizeFileName(img.getFilename());
                    String filePath = questionDir + File.separator + fileName;

                    // 保存文件
                    Files.write(Paths.get(filePath), imageBytes);

                    // 记录相对路径
                    String relativePath = "questions" + File.separator + questionId +
                                        File.separator + "images" + File.separator + fileName;

                    ImagePath imagePath = new ImagePath();
                    imagePath.setId(UUID.randomUUID().toString());
                    imagePath.setFilename(fileName);
                    imagePath.setPath(relativePath);
                    imagePath.setSize(imageBytes.length);

                    imagePaths.add(imagePath);

                    log.info("✅ 题目图片已保存: {} → {} ({}KB)", 
                        img.getFilename(), relativePath, imageBytes.length / 1024);
                    successCount++;

                } catch (IllegalArgumentException e) {
                    log.error("❌ Base64 解码失败: {} - {}", img.getFilename(), e.getMessage());
                    failureCount++;
                } catch (Exception e) {
                    log.error("❌ 题目图片保存失败: {} - {}", img.getFilename(), e.getMessage(), e);
                    failureCount++;
                }
            }

            result.setSuccess(true);
            result.setMessage(String.format("成功: %d, 失败: %d", successCount, failureCount));
            result.setImages(imagePaths);

            log.info("✅ 题目图片保存完成: 成功 {}/{}", successCount, images.size());
            return result;

        } catch (IOException e) {
            result.setSuccess(false);
            result.setMessage("目录创建失败: " + e.getMessage());
            log.error("❌ 题目图片目录创建失败", e);
            throw e;
        }
    }

    /**
     * 保存选项图片到本地
     *
     * @param optionImagesBase64 选项图片 Map (选项索引 → base64)
     * @param questionId 题目 ID
     * @return 存储结果
     */
    public OptionImageStorageResult saveOptionImages(
            Map<Integer, String> optionImagesBase64,
            String questionId) throws IOException {

        OptionImageStorageResult result = new OptionImageStorageResult();
        List<OptionImagePath> optionImagePaths = new ArrayList<>();

        if (optionImagesBase64 == null || optionImagesBase64.isEmpty()) {
            result.setSuccess(true);
            result.setMessage("没有选项图片需要保存");
            result.setImages(optionImagePaths);
            return result;
        }

        try {
            // 创建选项图片目录
            String optionDir = uploadBasePath + File.separator + "questions" +
                             File.separator + questionId + File.separator + "options_images";
            
            log.info("📁 创建选项图片目录: {}", optionDir);
            Files.createDirectories(Paths.get(optionDir));

            int successCount = 0;
            int failureCount = 0;

            for (Map.Entry<Integer, String> entry : optionImagesBase64.entrySet()) {
                try {
                    Integer optionIndex = entry.getKey();
                    String base64 = entry.getValue();

                    if (StrUtil.isBlank(base64)) {
                        log.warn("⚠️  选项 {} 图片内容为空", optionIndex);
                        failureCount++;
                        continue;
                    }

                    // ✅ 直接保存图片文件（MineRu 已返回 JPG/PNG 格式）
                    byte[] imageBytes = base64.getBytes();

                    // 验证图片大小
                    if (imageBytes.length > MAX_IMAGE_SIZE) {
                        log.warn("⚠️  选项图片过大 ({}KB > 200MB): 选项 {}", 
                            imageBytes.length / 1024, optionIndex);
                        failureCount++;
                        continue;
                    }

                    // 生成文件名
                    String fileName = "option_" + optionIndex + ".png";
                    String filePath = optionDir + File.separator + fileName;

                    // 保存文件
                    Files.write(Paths.get(filePath), imageBytes);

                    // 记录相对路径
                    String relativePath = "questions" + File.separator + questionId +
                                        File.separator + "options_images" + File.separator + fileName;

                    OptionImagePath optImgPath = new OptionImagePath();
                    optImgPath.setIndex(optionIndex);
                    optImgPath.setFilename(fileName);
                    optImgPath.setPath(relativePath);
                    optImgPath.setSize(imageBytes.length);

                    optionImagePaths.add(optImgPath);

                    log.info("✅ 选项图片已保存: 选项 {} → {} ({}KB)", 
                        optionIndex, relativePath, imageBytes.length / 1024);
                    successCount++;

                } catch (IllegalArgumentException e) {
                    log.error("❌ Base64 解码失败: 选项 {} - {}", entry.getKey(), e.getMessage());
                    failureCount++;
                } catch (Exception e) {
                    log.error("❌ 选项图片保存失败: 选项 {} - {}", entry.getKey(), e.getMessage(), e);
                    failureCount++;
                }
            }

            result.setSuccess(true);
            result.setMessage(String.format("成功: %d, 失败: %d", successCount, failureCount));
            result.setImages(optionImagePaths);

            log.info("✅ 选项图片保存完成: 成功 {}/{}", successCount, optionImagesBase64.size());
            return result;

        } catch (IOException e) {
            result.setSuccess(false);
            result.setMessage("目录创建失败: " + e.getMessage());
            log.error("❌ 选项图片目录创建失败", e);
            throw e;
        }
    }

    /**
     * 获取图片访问 URL
     *
     * @param relativePath 相对路径
     * @return 可访问的 URL
     */
    public String getImageUrl(String relativePath) {
        if (StrUtil.isBlank(relativePath)) {
            return null;
        }
        return "/uploads/" + relativePath.replace(File.separator, "/");
    }

    /**
     * 删除题目的所有图片（包括题目图片和选项图片）
     *
     * @param questionId 题目 ID
     */
    public void deleteQuestionImages(String questionId) {
        try {
            String questionDir = uploadBasePath + File.separator + "questions" +
                               File.separator + questionId;

            if (Files.exists(Paths.get(questionDir))) {
                Files.walk(Paths.get(questionDir))
                    .sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.delete(path);
                        } catch (IOException e) {
                            log.warn("⚠️  删除文件失败: {} - {}", path, e.getMessage());
                        }
                    });
                log.info("✅ 题目文件已清理: {}", questionId);
            }
        } catch (IOException e) {
            log.error("❌ 删除题目文件失败: {}", questionId, e);
        }
    }

    /**
     * 清理文件名（去除非法字符）
     *
     * @param filename 原始文件名
     * @return 清理后的文件名
     */
    private String sanitizeFileName(String filename) {
        if (StrUtil.isBlank(filename)) {
            return "image_" + UUID.randomUUID().toString().substring(0, 8) + ".png";
        }

        // 获取文件名和扩展名
        String name = Paths.get(filename).getFileName().toString();
        
        // 移除非法字符
        name = name.replaceAll("[^a-zA-Z0-9._-]", "_");
        
        // 确保有扩展名
        if (!name.contains(".")) {
            name = name + ".png";
        }

        return name;
    }

    /**
     * 获取目录中的总文件大小
     *
     * @param questionId 题目 ID
     * @return 文件大小（字节）
     */
    public long getQuestionImagesSize(String questionId) {
        try {
            String questionDir = uploadBasePath + File.separator + "questions" +
                               File.separator + questionId;

            if (!Files.exists(Paths.get(questionDir))) {
                return 0;
            }

            return Files.walk(Paths.get(questionDir))
                .filter(Files::isRegularFile)
                .mapToLong(path -> {
                    try {
                        return Files.size(path);
                    } catch (IOException e) {
                        log.warn("无法获取文件大小: {}", path);
                        return 0;
                    }
                })
                .sum();
        } catch (IOException e) {
            log.error("❌ 计算目录大小失败", e);
            return 0;
        }
    }

    @Data
    public static class ImagePath {
        private String id;
        private String filename;
        private String path;
        private long size;  // 字节
    }

    @Data
    public static class OptionImagePath {
        private Integer index;
        private String filename;
        private String path;
        private long size;  // 字节
    }

    @Data
    public static class ImageStorageResult {
        private boolean success;
        private String message;
        private List<ImagePath> images;
    }

    @Data
    public static class OptionImageStorageResult {
        private boolean success;
        private String message;
        private List<OptionImagePath> images;
    }
}
