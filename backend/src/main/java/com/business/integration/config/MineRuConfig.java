package com.business.integration.config;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * MineRu PDF 转 Markdown 配置
 * 
 * 功能说明：
 * ============================================
 * 此配置类用于管理 MineRu API 的相关参数，支持 PDF、DOCX、PPT 等文档格式转换为 Markdown
 * 
 * API 文档：https://mineru.net/apiManage/docs
 * 
 * 核心功能：
 * 1. PDF 文档转 Markdown
 *    - 支持原生 PDF（有文字层）
 *    - 支持扫描版 PDF（纯图片）- 内置 OCR
 *    - 保留原始排版和结构
 *    - 图片自动提取并转换为 base64
 * 
 * 2. 其他格式支持
 *    - DOCX: Word 文档转 Markdown
 *    - XLSX: Excel 表格转 Markdown table
 *    - PPT: 演示文稿转 Markdown
 * 
 * 3. 返回数据结构
 *    - markdown: 转换后的完整 Markdown 文本
 *    - images: 提取的图片列表（base64 格式）
 *    - tables: 表格结构化数据
 *    - metadata: 文档元数据（页数、字数等）
 * 
 * 应用场景：
 * ============================================
 * 1. 题库导入优化
 *    - 试卷 PDF → Markdown（保留结构）→ AI 识别 → 提取题目
 *    - 优点：识别准确率高，支持复杂排版
 * 
 * 2. 教材处理
 *    - 教材 PDF → Markdown → 知识点提取
 *    - 优点：保留章节结构，便于知识点分层
 * 
 * 3. 扫描文档处理
 *    - 扫描版 PDF → OCR → Markdown
 *    - 优点：自动识别文字，支持手写识别
 * 
 * 配置参数说明：
 * ============================================
 * @author 业务集成团队
 * @since 2025-10-31
 */
@Data
@Slf4j
@Component
@ConfigurationProperties(prefix = "pdf-convert.mineru")
public class MineRuConfig {
    
    /**
     * API Key (JWT Token)
     * 
     * 用途：API 认证
     * 来源：从系统配置表 sys_config 读取
     * 存储位置：sys_config.config_value (其中 config_key = 'pdf-convert.mineru.apiKey')
     * 
     * 安全建议：
     * - ✅ 不要硬编码在代码中
     * - ✅ 从环境变量或配置中心读取
     * - ✅ 定期轮换 API Key
     * - ✅ 在日志中脱敏处理（仅显示前 20 字符）
     * 
     * 示例：
     * eyJ0eXBlIjoiSldUIiwiYWxnIjoiSFM1MTIifQ.eyJqdGkiOiI2NTQwMDA0MSIsInJvbCI6IlJPTEVfUkVHSVNURVIiLCJpc3MiOiJPcGVuWExhYiIsImlhdCI6MTc2MTg3OTAyMSwiY2xpZW50SWQiOiJsa3pkeDU3bnZ5MjJqa3BxOXgydyIsInBob25lIjoiIiwib3BlbklkIjpudWxsLCJ1dWlkIjoiNzgyMWQwYTAtYzNjYy00NmYyLTk4ZDktM2ViMGNhY2U4NzcxIiwiZW1haWwiOiIiLCJleHAiOjE3NjMwODg2MjF9.uKtGTulwW1MEym1PycxfFyI1W56Ci__nTN3hFeapx-PEcxpfqY3Tv0mCjNUEIYUdEDli1PWoOMCLtSVQRxMeUA
     */
    private String apiKey;
    
    /**
     * 服务地址（基础 URL）
     * 
     * 用途：API 调用的基础地址
     * 默认值：https://api.mineru.net
     * 
     * 支持的端点：
     * - /api/v1/ocr/parse_pdf     : PDF 转 Markdown (v1)
     * - /api/v2/parse             : 通用文档转 Markdown (v2)
     * - /api/v1/query_job         : 查询任务状态
     * - /api/v1/get_progress      : 获取处理进度
     * 
     * 示例：
     * https://api.mineru.net
     */
    private String serviceUrl = "https://api.mineru.net";
    
    /**
     * API 调用超时时间（毫秒）
     * 
     * 用途：防止长时间的网络请求导致应用挂起
     * 默认值：120000 (120 秒)
     * 
     * 推荐值：
     * - 小文件（< 10MB）: 60000 (60 秒)
     * - 中等文件（10-50MB）: 120000 (120 秒)
     * - 大文件（> 50MB）: 300000 (300 秒)
     * 
     * 注意：
     * - ⚠️ 不要设置过短，可能导致正常请求超时
     * - ⚠️ 不要设置过长，会影响系统响应性能
     * - ✅ 建议与文件大小限制配合使用
     */
    private Integer timeout = 120000;
    
    /**
     * 最大重试次数
     * 
     * 用途：当 API 调用失败时，自动重试的次数
     * 默认值：3
     * 
     * 重试策略：
     * - 状态码 5xx：重试
     * - 状态码 429（限流）：重试（带指数退避）
     * - 状态码 4xx（客户端错误）：不重试
     * - 网络超时：重试
     * - 连接拒绝：重试
     */
    private Integer maxRetries = 3;
    
    /**
     * 最大文件大小（字节）
     * 
     * 用途：限制上传的文件大小，防止过大的文件导致内存溢出
     * 默认值：104857600 (100 MB)
     * 
     * 推荐值：
     * - 开发环境：50MB (52428800)
     * - 测试环境：100MB (104857600)
     * - 生产环境：200MB (209715200)
     * 
     * 注意：
     * - 需要与 Spring 的 multipart.max-file-size 配置对应
     * - MineRu 服务端也有文件大小限制，需要与之协调
     */
    private Long maxFileSize = 104857600L;  // 100 MB
    
    /**
     * 是否启用异步处理
     * 
     * 用途：决定是否使用异步任务处理大型文档
     * 默认值：false（同步处理）
     * 
     * 异步处理流程：
     * 1. 提交转换任务
     * 2. 获取任务 ID
     * 3. 定期轮询查询任务状态
     * 4. 任务完成后获取结果
     * 5. 触发后续处理（AI 识别等）
     * 
     * 优点：
     * - ✅ 支持更大的文件（无超时限制）
     * - ✅ 提高系统响应性能
     * - ✅ 可以处理多个并发请求
     * 
     * 缺点：
     * - ❌ 实现复杂度增加
     * - ❌ 需要额外的轮询逻辑
     * 
     * 建议：
     * - 文件 < 50MB：使用同步处理
     * - 文件 >= 50MB：使用异步处理
     */
    private Boolean enableAsync = false;
    
    /**
     * 是否保留原始图片
     * 
     * 用途：控制转换后的 Markdown 中是否包含嵌入的图片（base64）
     * 默认值：true
     * 
     * 选项：
     * - true：图片转为 base64 嵌入 Markdown（文件较大，但自包含）
     * - false：仅返回图片引用或 URL（文件较小，但需要单独存储）
     * 
     * 场景选择：
     * - AI 识别题目：✅ true（AI 需要看到图片）
     * - 知识点提取：❌ false（通常不需要原始图片）
     * - 教材处理：✅ true（保留原始排版）
     */
    private Boolean preserveImages = true;
    
    /**
     * 图片输出格式
     * 
     * 用途：控制提取出来的图片格式
     * 默认值：base64（内嵌到 Markdown）
     * 
     * 选项：
     * - "base64"：图片转为 base64 编码（自包含）
     * - "url"：返回 URL 引用（需要图片服务）
     * - "file"：返回文件路径（需要本地存储）
     * 
     * 场景选择：
     * - 与 AI 交互：✅ base64（AI Vision API 支持）
     * - OSS 存储：⚠️ url（需要先上传到 OSS）
     * - 本地缓存：❌ file（不推荐）
     */
    private String imageFormat = "base64";
    
    /**
     * 是否启用调试模式
     * 
     * 用途：输出详细的日志信息，用于问题诊断
     * 默认值：false（生产环境应关闭）
     * 
     * 启用后输出：
     * - ✅ 完整的请求/响应日志
     * - ✅ 转换后的 Markdown 内容
     * - ✅ 图片提取详情
     * - ✅ 耗时统计
     * 
     * 警告：
     * - ⚠️ 包含敏感信息（API Key 脱敏处理）
     * - ⚠️ 日志量较大
     * - ⚠️ 可能影响性能
     */
    private Boolean debugMode = false;
    
    /**
     * 获取格式化的配置信息（用于日志输出）
     */
    public String getConfigSummary() {
        return String.format(
            "MineRu 配置: [服务地址=%s, 超时=%dms, 最大文件=%dMB, 异步=%s, 调试=%s]",
            serviceUrl,
            timeout,
            maxFileSize / (1024 * 1024),
            enableAsync,
            debugMode
        );
    }
    
    /**
     * 获取脱敏后的 API Key（仅显示前 20 字符）
     */
    public String getMaskedApiKey() {
        if (apiKey == null || apiKey.length() < 20) {
            return apiKey;
        }
        return apiKey.substring(0, 20) + "...";
    }
}
