package com.business.integration.service;

import cn.hutool.core.util.StrUtil;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

/**
 * 文件验证服务
 *
 * 验证上传的文件是否符合要求
 * 特性：
 *  - 文件类型检查（扩展名 + 魔数）
 *  - 文件大小验证
 *  - 文件损坏检测
 *  - 详细的错误信息
 *
 * @author 业务集成团队
 * @since 2025-10-31
 */
@Slf4j
@Service
public class FileValidationService {

    // 支持的文件类型
    private static final Set<String> ALLOWED_EXTENSIONS = new HashSet<>(
        Arrays.asList(".pdf", ".docx", ".doc", ".ppt", ".pptx", ".xlsx", ".xls")
    );

    // 文件魔数标识
    private static final Map<String, byte[]> FILE_SIGNATURES = new HashMap<>();
    static {
        FILE_SIGNATURES.put("PDF", new byte[]{(byte) 0x25, (byte) 0x50, (byte) 0x44, (byte) 0x46});  // %PDF
        FILE_SIGNATURES.put("DOCX", new byte[]{(byte) 0x50, (byte) 0x4B, (byte) 0x03, (byte) 0x04});  // PK..
        FILE_SIGNATURES.put("XLSX", new byte[]{(byte) 0x50, (byte) 0x4B, (byte) 0x03, (byte) 0x04});  // PK..
        FILE_SIGNATURES.put("PPTX", new byte[]{(byte) 0x50, (byte) 0x4B, (byte) 0x03, (byte) 0x04});  // PK..
    }

    @Value("${file.upload.max-file-size:104857600}")
    private long maxFileSize;

    /**
     * 完整的文件验证
     *
     * @param file 上传的文件
     * @return 验证结果
     */
    public FileValidationResult validate(MultipartFile file) {
        FileValidationResult result = new FileValidationResult();

        // 1. null 检查
        if (file == null || file.isEmpty()) {
            result.setValid(false);
            result.addError("文件不能为空");
            return result;
        }

        // 2. 文件名检查
        String filename = file.getOriginalFilename();
        if (StrUtil.isBlank(filename)) {
            result.setValid(false);
            result.addError("文件名不能为空");
            return result;
        }

        // 3. 大小检查
        if (!validateFileSize(file, result)) {
            return result;
        }

        // 4. 扩展名检查
        if (!validateExtension(filename, result)) {
            return result;
        }

        // 5. 文件签名检查
        if (!validateFileSignature(file, result)) {
            return result;
        }

        result.setValid(true);
        result.setMessage("✅ 文件验证成功");
        log.info("✅ 文件验证成功: {} ({}KB)", filename, file.getSize() / 1024);

        return result;
    }

    /**
     * 验证文件大小
     */
    private boolean validateFileSize(MultipartFile file, FileValidationResult result) {
        long fileSize = file.getSize();

        if (fileSize == 0) {
            result.setValid(false);
            result.addError("文件大小为 0");
            return false;
        }

        if (fileSize > maxFileSize) {
            result.setValid(false);
            result.addError(String.format(
                "文件过大 (%dMB > %dMB)，题库录入最大支持 %dMB",
                fileSize / (1024 * 1024),
                maxFileSize / (1024 * 1024),
                maxFileSize / (1024 * 1024)
            ));
            return false;
        }

        return true;
    }

    /**
     * 验证文件扩展名
     */
    private boolean validateExtension(String filename, FileValidationResult result) {
        String extension = getExtension(filename).toLowerCase();

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            result.setValid(false);
            result.addError(String.format(
                "不支持的文件类型: %s，仅支持: %s",
                extension,
                String.join(", ", ALLOWED_EXTENSIONS)
            ));
            return false;
        }

        return true;
    }

    /**
     * 验证文件签名（魔数）
     */
    private boolean validateFileSignature(MultipartFile file, FileValidationResult result) {
        try {
            byte[] fileBytes = file.getBytes();

            if (fileBytes.length < 4) {
                result.setValid(false);
                result.addError("文件过小，可能已损坏");
                return false;
            }

            // 检查 PDF 签名
            if (isPDFFile(file.getOriginalFilename())) {
                if (!matchesSignature(fileBytes, FILE_SIGNATURES.get("PDF"))) {
                    result.setValid(false);
                    result.addError("PDF 文件签名不匹配，文件可能已损坏");
                    return false;
                }
            }

            // 检查 DOCX/XLSX/PPTX 签名（都是 ZIP 格式）
            if (isOfficeFile(file.getOriginalFilename())) {
                if (!matchesSignature(fileBytes, FILE_SIGNATURES.get("DOCX"))) {
                    result.setValid(false);
                    result.addError("Office 文件签名不匹配，文件可能已损坏");
                    return false;
                }
            }

            return true;

        } catch (IOException e) {
            result.setValid(false);
            result.addError("无法读取文件: " + e.getMessage());
            log.error("❌ 文件读取失败", e);
            return false;
        }
    }

    /**
     * 获取文件扩展名
     */
    private String getExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        if (lastDot == -1 || lastDot == filename.length() - 1) {
            return "";
        }
        return filename.substring(lastDot);
    }

    /**
     * 检查是否是 PDF 文件
     */
    private boolean isPDFFile(String filename) {
        return filename != null && filename.toLowerCase().endsWith(".pdf");
    }

    /**
     * 检查是否是 Office 文件
     */
    private boolean isOfficeFile(String filename) {
        if (filename == null) return false;
        String lower = filename.toLowerCase();
        return lower.endsWith(".docx") || lower.endsWith(".xlsx") || 
               lower.endsWith(".pptx") || lower.endsWith(".doc") ||
               lower.endsWith(".xls");
    }

    /**
     * 匹配文件签名
     */
    private boolean matchesSignature(byte[] fileBytes, byte[] signature) {
        if (fileBytes.length < signature.length) {
            return false;
        }

        for (int i = 0; i < signature.length; i++) {
            if (fileBytes[i] != signature[i]) {
                return false;
            }
        }

        return true;
    }

    /**
     * 获取支持的文件类型列表
     */
    public Set<String> getSupportedExtensions() {
        return new HashSet<>(ALLOWED_EXTENSIONS);
    }

    /**
     * 获取最大文件大小（MB）
     */
    public long getMaxFileSizeMB() {
        return maxFileSize / (1024 * 1024);
    }

    /**
     * 文件验证结果
     */
    @Data
    public static class FileValidationResult {
        private boolean valid = false;
        private String message = "";
        private List<String> errors = new ArrayList<>();

        public void addError(String error) {
            this.errors.add(error);
            this.message = String.join("; ", this.errors);
        }

        @Override
        public String toString() {
            if (valid) {
                return "✅ 验证通过";
            }
            return "❌ 验证失败: " + message;
        }
    }
}
