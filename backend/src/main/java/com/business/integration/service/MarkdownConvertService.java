package com.business.integration.service;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.business.integration.entity.SysConfig;
import com.business.integration.mapper.ConfigMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Markdown 转换服务（MineRu API v4 异步版本）
 *
 * 流程：
 * 1. 文件上传到本地服务器 (/uploads/mineru-temp/)
 * 2. 获得文件的公网可访问 URL
 * 3. 创建 MineRu 解析任务（异步）
 * 4. 轮询查询任务状态
 * 5. 任务完成后下载结果 ZIP
 * 6. 解析 ZIP 中的 markdown.md 和图片
 *
 * @author 业务集成团队
 * @since 2025-10-31
 */
@Slf4j
@Service
public class MarkdownConvertService {

    private static final long DEFAULT_TIMEOUT_MS = 120 * 1000;  // 120 秒超时
    private static final int MAX_POLL_ATTEMPTS = 240;            // 最多轮询 240 次（20分钟，适合大文件）
    private static final long POLL_INTERVAL_MS = 5000;           // 轮询间隔 5 秒

    @Value("${file.upload.base-path:uploads}")
    private String uploadBasePath;

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    @Value("${mineru.callback.url:}")
    private String callbackUrl;

    @Value("${mineru.public-url:}")
    private String publicServerUrlDefault;

    @Autowired
    private ConfigMapper configMapper;

    // 任务追踪
    private final Map<String, MineRuTask> taskMap = new ConcurrentHashMap<>();

    /**
     * 转换文件为 Markdown（异步版）
     * 
     * @param file 上传的文件
     * @return 转换结果
     */
    public ConvertResult convertToMarkdown(MultipartFile file) {
        try {
            log.info("📄 开始异步转换文件: {}", file.getOriginalFilename());

            // 1. 上传文件到本地临时目录
            String tempFileUrl = uploadFileToTemp(file);
            log.info("✅ 文件已上传到临时目录: {}", tempFileUrl);
            
            // ⭐ 打印上传后的完整 URL（方便调试）
            log.warn("========================================");
            log.warn("⭐ 【上传成功】PDF 文件地址：");
            log.warn("   URL: {}", tempFileUrl);
            log.warn("   本地路径: {}", uploadBasePath + File.separator + "mineru-temp");
            log.warn("========================================");

            // 2. 创建 MineRu 解析任务
            String taskId = createMineRuTask(tempFileUrl);
            log.info("✅ 已创建 MineRu 任务: {}", taskId);

            // 3. 异步轮询任务结果
            asyncPollTaskResult(taskId, tempFileUrl);

            // 返回临时结果（前端可继续查询任务状态）
            ConvertResult result = new ConvertResult();
            result.setSuccess(true);
            result.setTaskId(taskId);
            result.setMessage("任务已创建，处理中...");
            result.setMarkdown(""); // 异步处理，暂时返回空
            result.setImages(new ArrayList<>());

            return result;

        } catch (Exception e) {
            log.error("❌ 文件转换失败", e);
            ConvertResult result = new ConvertResult();
            result.setSuccess(false);
            result.setMessage("转换失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 获取任务结果
     *
     * @param taskId 任务 ID
     * @return 任务信息
     */
    public MineRuTask getTaskResult(String taskId) {
        return taskMap.get(taskId);
    }

    /**
     * 上传文件到临时目录
     *
     * @param file 上传的文件
     * @return 文件的公网访问 URL
     */
    private String uploadFileToTemp(MultipartFile file) throws IOException {
        String tempDir = uploadBasePath + File.separator + "mineru-temp";
        File dir = new File(tempDir);
        if (!dir.exists()) {
            dir.mkdirs();
            log.info("✅ 已创建临时目录: {}", tempDir);
        }

        // 使用 UUID 作为文件名（保留扩展名），避免特殊字符导致 URL 访问失败
        String extension = FileUtil.extName(file.getOriginalFilename());
        String fileName = StrUtil.isNotBlank(extension)
                ? IdUtil.simpleUUID() + "." + extension
                : IdUtil.simpleUUID();
        String filePath = tempDir + File.separator + fileName;

        // 保存文件
        file.transferTo(new File(filePath));
        log.info("✅ 文件已保存: {}", filePath);

        // 构造公网可访问的 URL
        // 格式: https://your-public-domain.example/uploads/mineru-temp/xxx.pdf
        String publicUrl = buildPublicUrl(fileName);
        log.info("📱 文件公网 URL: {}", publicUrl);

        return publicUrl;
    }

    /**
     * 从数据库配置读取内网穿透公网 URL
     * 优先从数据库读取，如果没有则使用配置文件中的默认值
     */
    private String getPublicServerUrlFromConfig() {
        try {
            // 优先查找数据库配置
            SysConfig config = configMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<SysConfig>()
                    .eq("config_key", "mineru.public-url")
                    .eq("status", "ACTIVE")
            );
            if (config != null && StrUtil.isNotBlank(config.getConfigValue())) {
                return config.getConfigValue();
            }
        } catch (Exception e) {
            log.warn("⚠️  从数据库读取内网穿透公网 URL 失败，使用默认值", e);
        }
        
        // 备用：返回配置文件中的默认值
        return publicServerUrlDefault;
    }

    /**
     * 构造公网可访问的 URL
     * 需要根据实际的服务器地址调整
     */
    private String buildPublicUrl(String fileName) {
        // ✅ 优先从数据库读取，如果没有则使用配置文件中的公网服务器地址
        String publicServerUrl = getPublicServerUrlFromConfig();
        if (StrUtil.isBlank(publicServerUrl)) {
            throw new IllegalStateException("MinerU 公网访问地址未配置，请设置 mineru.public-url 或 MINERU_PUBLIC_URL");
        }
        return publicServerUrl + "/uploads/mineru-temp/" + URLEncoder.encode(fileName, StandardCharsets.UTF_8);
    }

    /**
     * 验证文件 URL 是否可访问
     * 
     * @param fileUrl 文件 URL
     * @return 是否可访问
     */
    private boolean validateFileUrl(String fileUrl) {
        try {
            log.info("🔍 验证文件 URL 可访问性: {}", fileUrl);
            int statusCode = HttpRequest.get(fileUrl)
                    .timeout(10000)  // 10 秒超时
                    .execute()
                    .getStatus();
            
            boolean accessible = statusCode == 200;
            if (accessible) {
                log.info("✅ 文件 URL 可访问: {}", fileUrl);
            } else {
                log.warn("⚠️  文件 URL 返回状态码 {}: {}", statusCode, fileUrl);
            }
            return accessible;
        } catch (Exception e) {
            log.error("❌ 文件 URL 验证失败: {} - {}", fileUrl, e.getMessage());
            return false;
        }
    }

    /**
     * 创建 MineRu 解析任务
     *
     * @param fileUrl 文件的公网 URL
     * @return 任务 ID
     */
    private String createMineRuTask(String fileUrl) {
        String serviceUrl = null;
        try {
            String apiKey = getMineRuApiKeyFromConfig();
            serviceUrl = getMineRuServiceUrlFromConfig();

            if (StrUtil.isBlank(apiKey)) {
                throw new RuntimeException("MineRu API Key 未配置");
            }

            // ⭐ 验证文件 URL 是否可访问（在创建任务前）
            log.warn("========================================");
            log.warn("🔍 验证文件 URL 可访问性");
            log.warn("   文件 URL: {}", fileUrl);
            log.warn("========================================");
            
            boolean urlAccessible = validateFileUrl(fileUrl);
            if (!urlAccessible) {
                String errorMsg = String.format(
                    "文件 URL 无法访问: %s\n" +
                    "可能的原因：\n" +
                    "1. 内网穿透服务未启动或配置错误\n" +
                    "2. 内网穿透地址无法从外网访问\n" +
                    "3. 静态资源映射配置不正确\n" +
                    "4. 防火墙阻止了访问\n\n" +
                    "解决方案：\n" +
                    "1. 检查内网穿透服务是否正常运行（cpolar/nps/frp 等）\n" +
                    "2. 在浏览器中手动访问该 URL 验证是否可访问\n" +
                    "3. 确认 application.yml 中的 mineru.public-url 配置正确\n" +
                    "4. 检查 WebConfig 中的静态资源映射配置",
                    fileUrl
                );
                throw new RuntimeException(errorMsg);
            }

            String taskCreateUrl = serviceUrl + "/api/v4/extract/task";

            // 构建请求体
            JSONObject requestBody = JSONUtil.createObj()
                    .set("url", fileUrl)
                    .set("is_ocr", true)
                    .set("enable_formula", true)
                    .set("enable_table", true)
                    .set("language", "ch")
                    .set("model_version", "vlm")  // ⭐ 使用 VLM 模型（Vision Language Model），识别更准确
                    .set("data_id", IdUtil.simpleUUID());

            log.warn("========================================");
            log.warn("🔗 创建 MineRu 任务");
            log.warn("   API URL: {}", taskCreateUrl);
            log.warn("   文件 URL: {} (已验证可访问)", fileUrl);
            log.warn("   请求参数:");
            log.warn("     - is_ocr: {}", requestBody.get("is_ocr"));
            log.warn("     - enable_formula: {}", requestBody.get("enable_formula"));
            log.warn("     - enable_table: {}", requestBody.get("enable_table"));
            log.warn("     - language: {}", requestBody.get("language"));
            log.warn("     - model_version: {}", requestBody.get("model_version"));
            log.warn("   完整请求体: {}", requestBody.toString());
            log.warn("========================================");

            // 发送请求
            String response = HttpRequest.post(taskCreateUrl)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .timeout((int)DEFAULT_TIMEOUT_MS)
                    .body(requestBody.toString())
                    .execute()
                    .body();

            if (StrUtil.isBlank(response)) {
                throw new RuntimeException("API 返回为空");
            }

            log.debug("📨 API 响应: {}", response);

            // 解析响应
            JSONObject jsonResponse = JSONUtil.parseObj(response);

            // 检查错误
            if (jsonResponse.getInt("code", -1) != 0) {
                String errorMsg = jsonResponse.getStr("msg", "未知错误");
                throw new RuntimeException("MineRu API 错误: " + errorMsg);
            }

            // 提取 task_id
            String taskId = jsonResponse.getByPath("data.task_id", String.class);
            if (StrUtil.isBlank(taskId)) {
                throw new RuntimeException("未能获取 task_id");
            }

            // 记录任务信息
            MineRuTask task = new MineRuTask();
            task.setTaskId(taskId);
            task.setFileUrl(fileUrl);
            task.setStatus("pending");
            task.setCreatedTime(System.currentTimeMillis());
            taskMap.put(taskId, task);

            log.info("✅ MineRu 任务已创建: {} (state: pending)", taskId);

            return taskId;

        } catch (Exception e) {
            log.error("❌ 创建 MineRu 任务失败", e);
            
            // 提供更详细的错误信息
            String errorMessage = "创建任务失败: " + e.getMessage();
            String serviceUrlDisplay = (serviceUrl != null) ? serviceUrl : "api.mineru.net";
            
            if (e.getCause() instanceof java.net.UnknownHostException) {
                errorMessage = "网络连接失败：无法解析域名 " + serviceUrlDisplay + 
                    "\n请检查：" +
                    "\n1. 服务器是否能访问外网" +
                    "\n2. DNS 配置是否正确（尝试：nslookup api.mineru.net）" +
                    "\n3. 防火墙是否阻止了出站连接" +
                    "\n4. 是否需要配置代理服务器";
            } else if (e.getCause() instanceof java.net.ConnectException) {
                errorMessage = "连接被拒绝：无法连接到 " + serviceUrlDisplay + 
                    "\n请检查：" +
                    "\n1. 服务地址是否正确" +
                    "\n2. 网络连接是否正常" +
                    "\n3. 防火墙是否允许访问该地址";
            } else if (e.getCause() instanceof java.net.SocketTimeoutException) {
                errorMessage = "连接超时：访问 " + serviceUrlDisplay + " 超时" +
                    "\n请检查：" +
                    "\n1. 网络连接是否稳定" +
                    "\n2. 是否需要增加超时时间";
            }
            
            throw new RuntimeException(errorMessage, e);
        }
    }

    /**
     * 同步轮询任务结果（阻塞等待，直到任务完成或超时）
     * 
     * @param taskId MineRu 任务 ID
     * @return 转换结果
     */
    public ConvertResult syncPollTaskResult(String taskId) {
        String apiKey = getMineRuApiKeyFromConfig();
        String serviceUrl = getMineRuServiceUrlFromConfig();
        String queryUrl = serviceUrl + "/api/v4/extract/task/" + taskId;

        try {
            log.info("🔄 开始同步轮询任务结果: {}", taskId);
            
            for (int attempt = 0; attempt < MAX_POLL_ATTEMPTS; attempt++) {
                // 等待后再查询
                Thread.sleep(POLL_INTERVAL_MS);

                String response = HttpRequest.get(queryUrl)
                        .header("Authorization", "Bearer " + apiKey)
                        .timeout((int)DEFAULT_TIMEOUT_MS)
                        .execute()
                        .body();

                JSONObject jsonResponse = JSONUtil.parseObj(response);
                String state = jsonResponse.getByPath("data.state", String.class);

                // 📊 进度条风格日志（每10次打印一次）
                if (attempt % 10 == 0 || "done".equals(state) || "failed".equals(state)) {
                    int progress = (int) ((attempt + 1) * 100.0 / MAX_POLL_ATTEMPTS);
                    String progressBar = generateProgressBar(progress);
                    log.info("🔄 [{}] {} | 状态: {} | 进度: {}/{}", 
                        taskId.substring(0, 8), progressBar, state, attempt + 1, MAX_POLL_ATTEMPTS);
                }

                if ("done".equals(state)) {
                    log.info("✅ 任务完成: {}", taskId);
                    // 下载并解析结果（同步）
                    return syncHandleTaskCompleted(taskId, jsonResponse);
                    
                } else if ("failed".equals(state)) {
                    String errorMsg = jsonResponse.getByPath("data.err_msg", String.class);
                    log.error("❌ 任务失败: {} - {}", taskId, errorMsg);
                    
                    ConvertResult result = new ConvertResult();
                    result.setSuccess(false);
                    result.setTaskId(taskId);
                    result.setMessage("MineRu 任务失败: " + errorMsg);
                    return result;
                }
            }

            // 超时
            log.warn("⚠️  任务超时: {} (超过 {} 分钟)", taskId, MAX_POLL_ATTEMPTS * POLL_INTERVAL_MS / 60000);
            
            ConvertResult result = new ConvertResult();
            result.setSuccess(false);
            result.setTaskId(taskId);
            result.setMessage("任务超时");
            return result;

        } catch (Exception e) {
            log.error("❌ 轮询失败: {}", taskId, e);
            
            ConvertResult result = new ConvertResult();
            result.setSuccess(false);
            result.setTaskId(taskId);
            result.setMessage("轮询异常: " + e.getMessage());
            return result;
        }
    }

    /**
     * 同步处理任务完成（返回结果）
     */
    private ConvertResult syncHandleTaskCompleted(String taskId, JSONObject taskResponse) {
        try {
            String zipUrl = taskResponse.getByPath("data.full_zip_url", String.class);
            if (StrUtil.isBlank(zipUrl)) {
                throw new RuntimeException("未获取到结果 ZIP URL");
            }

            log.info("📥 下载 ZIP: {}", zipUrl);

            byte[] zipBytes = HttpRequest.get(zipUrl)
                    .timeout((int)(DEFAULT_TIMEOUT_MS * 2))
                    .execute()
                    .bodyBytes();

            log.info("✅ ZIP 已下载: {} MB", zipBytes.length / 1024.0 / 1024.0);

            return parseResultZip(zipBytes, taskId);

        } catch (Exception e) {
            log.error("❌ 处理失败: {}", taskId, e);
            
            ConvertResult result = new ConvertResult();
            result.setSuccess(false);
            result.setTaskId(taskId);
            result.setMessage("处理失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 异步轮询任务结果
     */
    @Async("taskExecutor")
    private void asyncPollTaskResult(String taskId, String tempFileUrl) {
        try {
            log.info("🔄 开始轮询任务结果: {}", taskId);

            String apiKey = getMineRuApiKeyFromConfig();
            String serviceUrl = getMineRuServiceUrlFromConfig();
            String queryUrl = serviceUrl + "/api/v4/extract/task/" + taskId;

            for (int attempt = 0; attempt < MAX_POLL_ATTEMPTS; attempt++) {
                // 等待后再查询
                Thread.sleep(POLL_INTERVAL_MS);

                String response = HttpRequest.get(queryUrl)
                        .header("Authorization", "Bearer " + apiKey)
                        .timeout((int)DEFAULT_TIMEOUT_MS)
                        .execute()
                        .body();

                JSONObject jsonResponse = JSONUtil.parseObj(response);
                String state = jsonResponse.getByPath("data.state", String.class);

                // 📊 进度条风格日志（每10次打印一次，避免刷屏）
                if (attempt % 10 == 0 || "done".equals(state) || "failed".equals(state)) {
                    int progress = (int) ((attempt + 1) * 100.0 / MAX_POLL_ATTEMPTS);
                    String progressBar = generateProgressBar(progress);
                    log.info("🔄 [{}] {} | 状态: {} | 进度: {}/{}", 
                        taskId.substring(0, 8), progressBar, state, attempt + 1, MAX_POLL_ATTEMPTS);
                }

                // 更新任务状态
                MineRuTask task = taskMap.get(taskId);
                if (task != null) {
                    task.setStatus(state);
                    task.setLastUpdateTime(System.currentTimeMillis());
                }

                if ("done".equals(state)) {
                    log.info("✅ 任务完成: {}", taskId);
                    // 下载并解析结果
                    handleTaskCompleted(taskId, jsonResponse);
                    return;
                } else if ("failed".equals(state)) {
                    String errorMsg = jsonResponse.getByPath("data.err_msg", String.class);
                    log.error("❌ 任务失败: {} - {}", taskId, errorMsg);
                    if (task != null) {
                        task.setError(errorMsg);
                    }
                    return;
                }
                // 其他状态继续轮询
            }

            log.warn("⚠️  任务轮询超时: {} (超过 {} 次尝试)", taskId, MAX_POLL_ATTEMPTS);
            MineRuTask task = taskMap.get(taskId);
            if (task != null) {
                task.setStatus("timeout");
                task.setError("任务处理超时");
            }

        } catch (Exception e) {
            log.error("❌ 轮询任务失败: {}", taskId, e);
            MineRuTask task = taskMap.get(taskId);
            if (task != null) {
                task.setStatus("error");
                task.setError(e.getMessage());
            }
        }
    }

    /**
     * 处理任务完成，下载并解析结果
     */
    private void handleTaskCompleted(String taskId, JSONObject taskResponse) {
        try {
            String zipUrl = taskResponse.getByPath("data.full_zip_url", String.class);
            if (StrUtil.isBlank(zipUrl)) {
                throw new RuntimeException("未获取到结果 ZIP URL");
            }

            log.info("📥 开始下载结果 ZIP: {}", zipUrl);

            // 下载 ZIP
            byte[] zipBytes = HttpRequest.get(zipUrl)
                    .timeout((int)(DEFAULT_TIMEOUT_MS * 2))  // ZIP 可能较大，超时时间加倍
                    .execute()
                    .bodyBytes();

            log.info("✅ ZIP 已下载，大小: {}KB", zipBytes.length / 1024);

            // 解析 ZIP
            ConvertResult result = parseResultZip(zipBytes, taskId);

            // 保存结果到任务记录
            MineRuTask task = taskMap.get(taskId);
            if (task != null) {
                task.setStatus("done");
                task.setMarkdown(result.getMarkdown());
                task.setImages(result.getImages());
                task.setCompletedTime(System.currentTimeMillis());
                log.info("✅ 任务结果已保存: markdown={} KB, images={}",
                    result.getMarkdown().length() / 1024, result.getImages().size());
            }

        } catch (Exception e) {
            log.error("❌ 处理任务完成失败: {}", taskId, e);
            MineRuTask task = taskMap.get(taskId);
            if (task != null) {
                task.setStatus("error");
                task.setError("结果处理失败: " + e.getMessage());
            }
        }
    }

    /**
     * 解析结果 ZIP 包
     */
    private ConvertResult parseResultZip(byte[] zipBytes, String taskId) throws IOException {
        ConvertResult result = new ConvertResult();
        result.setTaskId(taskId);
        
        ByteArrayInputStream bais = new ByteArrayInputStream(zipBytes);
        ZipInputStream zis = new ZipInputStream(bais);

        StringBuilder markdownContent = new StringBuilder();
        List<Image> images = new ArrayList<>();
        
        // ⭐ 收集所有 ZIP 条目信息
        List<String> allEntries = new ArrayList<>();
        int totalFiles = 0;
        long totalSize = 0;

        ZipEntry entry;
        while ((entry = zis.getNextEntry()) != null) {
            String entryName = entry.getName();
            long entrySize = entry.getSize();
            boolean isDir = entry.isDirectory();
            
            totalFiles++;
            if (!isDir) {
                totalSize += entrySize;
            }
            
            // 记录所有条目信息
            String entryInfo = String.format("  [%s] %s (大小: %d 字节)", 
                isDir ? "目录" : "文件", entryName, entrySize);
            allEntries.add(entryInfo);

            // ⭐ 识别所有 Markdown 文件（full.md, markdown.md, output.md 等）
            // 支持任意路径的 .md 文件，例如 "auto/full.md", "markdown.md"
            if (!isDir && entryName.toLowerCase().endsWith(".md")) {
                // 提取 markdown 内容
                byte[] content = readZipEntry(zis);
                String mdContent = new String(content, StandardCharsets.UTF_8);
                
                // ⭐ 如果内容不为空，才追加（避免追加空文件）
                if (mdContent.length() > 0) {
                    markdownContent.append(mdContent);
                    
                    log.warn("========================================");
                    log.warn("✅ 找到 Markdown 文件: {}", entryName);
                    log.warn("   文件大小: {} 字节", content.length);
                    log.warn("   字符数: {}", mdContent.length());
                    log.warn("   内容预览（前500字符）:");
                    String preview = mdContent.length() > 500 
                        ? mdContent.substring(0, 500) + "..." 
                        : mdContent;
                    log.warn("{}", preview);
                    log.warn("========================================");
                } else {
                    log.warn("⚠️  跳过空 Markdown 文件: {}", entryName);
                }

            } else if (!isDir && (entryName.toLowerCase().endsWith(".png") || 
                       entryName.toLowerCase().endsWith(".jpg") || 
                       entryName.toLowerCase().endsWith(".jpeg"))) {
                // 提取图片
                byte[] imageBytes = readZipEntry(zis);
                String imageName = new File(entryName).getName();
                
                Image image = new Image();
                image.setFilename(imageName);
                // 直接存储字节内容
                image.setContent(new String(imageBytes, StandardCharsets.ISO_8859_1));
                images.add(image);
                
                log.debug("✅ 已提取图片: {} ({} KB)", imageName, imageBytes.length / 1024);
            }

            zis.closeEntry();
        }
        zis.close();
        
        // ⭐ 打印完整的 ZIP 包结构
        log.warn("========================================");
        log.warn("📦 ZIP 包完整结构分析");
        log.warn("   任务 ID: {}", taskId);
        log.warn("   总文件数: {}", totalFiles);
        log.warn("   总大小: {} KB ({} MB)", totalSize / 1024, totalSize / 1024 / 1024);
        log.warn("   提取的图片数: {}", images.size());
        log.warn("   Markdown 字符数: {}", markdownContent.length());
        log.warn("----------------------------------------");
        log.warn("📋 所有文件列表:");
        for (String entryInfo : allEntries) {
            log.warn(entryInfo);
        }
        log.warn("========================================");

        result.setSuccess(true);
        result.setMarkdown(markdownContent.toString());
        result.setImages(images);
        result.setMessage("解析成功");

        // 📄 打印 Markdown 内容预览（前500字符）
        String markdown = markdownContent.toString();
        String preview = markdown.length() > 500 
            ? markdown.substring(0, 500) + "..." 
            : markdown;
        log.info("========================================");
        log.info("📄 Markdown 解析成功");
        log.info("   总字符数: {}", markdown.length());
        log.info("   图片数量: {}", images.size());
        log.info("   内容预览:\n{}", preview);
        log.info("========================================");

        return result;
    }

    /**
     * 读取 ZIP 条目内容
     */
    private byte[] readZipEntry(ZipInputStream zis) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int len;
        while ((len = zis.read(buffer)) != -1) {
            baos.write(buffer, 0, len);
        }
        return baos.toByteArray();
    }

    /**
     * 生成进度条字符串
     * @param progress 进度百分比（0-100）
     * @return 进度条字符串，例如 "[████████░░] 80%"
     */
    private String generateProgressBar(int progress) {
        int total = 20;  // 进度条总长度
        int filled = (int) (total * progress / 100.0);
        int empty = total - filled;
        
        StringBuilder bar = new StringBuilder("[");
        for (int i = 0; i < filled; i++) {
            bar.append("█");
        }
        for (int i = 0; i < empty; i++) {
            bar.append("░");
        }
        bar.append("] ").append(progress).append("%");
        return bar.toString();
    }

    /**
     * 从数据库配置读取 MineRu API Key
     */
    private String getMineRuApiKeyFromConfig() {
        try {
            // 优先查找新配置键（与系统设置保持一致）
            SysConfig config = configMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<SysConfig>()
                    .eq("config_key", "pdf-convert.mineru.apiKey")
            );
            if (config != null && StrUtil.isNotBlank(config.getConfigValue())) {
                return config.getConfigValue();
            }
            
            // 兼容旧配置键
            config = configMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<SysConfig>()
                    .eq("config_key", "mineru_api_key")
            );
            if (config != null && StrUtil.isNotBlank(config.getConfigValue())) {
                return config.getConfigValue();
            }
        } catch (Exception e) {
            log.warn("⚠️  从数据库读取 MineRu API Key 失败", e);
        }

        // 备用：从环境变量或配置文件读取
        return System.getenv().getOrDefault("MINERU_API_KEY", "");
    }

    /**
     * 从数据库配置读取 MineRu Service URL
     */
    private String getMineRuServiceUrlFromConfig() {
        try {
            // 优先查找新配置键（与系统设置保持一致）
            SysConfig config = configMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<SysConfig>()
                    .eq("config_key", "pdf-convert.mineru.serviceUrl")
            );
            if (config != null && StrUtil.isNotBlank(config.getConfigValue())) {
                return config.getConfigValue();
            }
            
            // 兼容旧配置键
            config = configMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<SysConfig>()
                    .eq("config_key", "mineru_service_url")
            );
            if (config != null && StrUtil.isNotBlank(config.getConfigValue())) {
                return config.getConfigValue();
            }
        } catch (Exception e) {
            log.warn("⚠️  从数据库读取 MineRu Service URL 失败", e);
        }

        // 备用：返回默认 URL
        return "https://api.mineru.net";
    }

    /**
     * 支持本地 File 对象的转换方法
     * 
     * @param file 本地文件
     * @return 转换结果
     * @throws IOException 文件 IO 异常
     */
    public ConvertResult convertFileToMarkdown(File file) throws IOException {
        if (file == null || !file.exists()) {
            ConvertResult result = new ConvertResult();
            result.setSuccess(false);
            result.setMessage("文件不存在");
            return result;
        }

        try {
            log.info("📄 开始转换本地文件: {}, 大小: {}KB", 
                file.getName(), file.length() / 1024);

            // 1. 上传文件到本地临时目录
            String tempFileUrl = uploadFileToTempFromFile(file);
            log.info("✅ 文件已上传到临时目录: {}", tempFileUrl);

            // 2. 创建 MineRu 解析任务
            String taskId = createMineRuTask(tempFileUrl);
            log.info("✅ 已创建 MineRu 任务: {}", taskId);

            // 3. ⭐ 同步轮询任务结果（等待完成）
            log.info("🔄 开始轮询任务结果（同步等待）: {}", taskId);
            ConvertResult result = syncPollTaskResult(taskId);
            
            log.info("✅ 文件转换完成: markdown={} 字符, images={} 张", 
                result.getMarkdown() != null ? result.getMarkdown().length() : 0,
                result.getImages() != null ? result.getImages().size() : 0);

            return result;

        } catch (Exception e) {
            log.error("❌ 本地文件转换失败", e);
            ConvertResult result = new ConvertResult();
            result.setSuccess(false);
            result.setMessage("转换失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 从本地 File 上传到临时目录
     */
    private String uploadFileToTempFromFile(File file) throws IOException {
        String tempDir = uploadBasePath + File.separator + "mineru-temp";
        File dir = new File(tempDir);
        if (!dir.exists()) {
            dir.mkdirs();
            log.info("✅ 已创建临时目录: {}", tempDir);
        }

        // 使用 UUID 作为文件名（保留扩展名），避免特殊字符导致 URL 访问失败
        String extension = FileUtil.extName(file.getName());
        String fileName = StrUtil.isNotBlank(extension)
                ? IdUtil.simpleUUID() + "." + extension
                : IdUtil.simpleUUID();
        String filePath = tempDir + File.separator + fileName;

        // 复制文件
        Files.copy(file.toPath(), Paths.get(filePath));
        log.info("✅ 文件已复制: {}", filePath);

        // 构造公网可访问的 URL
        String publicUrl = buildPublicUrl(fileName);
        log.info("📱 文件公网 URL: {}", publicUrl);

        return publicUrl;
    }

    /**
     * 脱敏 API Key 用于日志输出
     */
    private String maskApiKey(String apiKey) {
        if (StrUtil.isBlank(apiKey)) {
            return "***EMPTY***";
        }
        if (apiKey.length() <= 20) {
            return "***";
        }
        return apiKey.substring(0, 20) + "***";
    }

    /**
     * 转换结果
     */
    @Data
    public static class ConvertResult {
        private String taskId;           // 任务 ID（异步情况下）
        private boolean success;
        private String message;
        private String markdown;
        private List<Image> images;
    }

    /**
     * 图片对象
     */
    @Data
    public static class Image {
        private String filename;
        private String content;  // Base64 或直接字节内容
    }

    /**
     * MineRu 任务追踪
     */
    @Data
    public static class MineRuTask {
        private String taskId;
        private String fileUrl;
        private String status;           // pending, running, done, failed, timeout, error
        private String error;
        private String markdown;
        private List<Image> images;
        private long createdTime;
        private long lastUpdateTime;
        private long completedTime;

        public long getElapsedSeconds() {
            long endTime = completedTime > 0 ? completedTime : System.currentTimeMillis();
            return (endTime - createdTime) / 1000;
        }

        public int getProgress() {
            if ("done".equals(status)) {
                return 100;
            } else if ("running".equals(status)) {
                return 50;
            } else if ("pending".equals(status)) {
                return 10;
            } else if ("failed".equals(status) || "timeout".equals(status) || "error".equals(status)) {
                return 0;
            }
            return 0;
        }
    }
}
