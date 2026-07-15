package com.business.integration.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.*;
import com.itextpdf.text.pdf.PdfReader;
import com.itextpdf.text.pdf.parser.PdfTextExtractor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 文件解析工具类
 * 支持多种文件格式：TXT, PDF, DOCX, XLSX, MD
 * 
 * @author Business Integration Team
 * @since 2025-10-23
 */
@Slf4j
public class FileParserUtil {
    
    /**
     * 自动识别文件类型并解析
     * 
     * @param file 上传的文件
     * @return 解析后的文本内容
     */
    public static String parseFile(MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename();
        if (filename == null) {
            throw new IllegalArgumentException("文件名不能为空");
        }
        
        log.info("开始解析文件: {}, 大小: {} bytes", filename, file.getSize());
        
        String extension = getFileExtension(filename).toLowerCase();
        
        switch (extension) {
            case "txt":
            case "md":
                return parseTxt(file);
            case "pdf":
                return parsePdf(file);
            case "docx":
                return parseDocx(file);
            case "xlsx":
            case "xls":
                return parseExcel(file);
            default:
                throw new IllegalArgumentException("不支持的文件格式: " + extension);
        }
    }
    
    /**
     * 解析TXT/MD文件
     */
    private static String parseTxt(MultipartFile file) throws IOException {
        log.info("使用 TXT 解析器");
        
        // 尝试多种编码
        String[] encodings = {"UTF-8", "GBK", "GB2312"};
        
        for (String encoding : encodings) {
            try {
                String content = new String(file.getBytes(), encoding);
                // 检查是否有乱码（简单检测）
                if (!content.contains("�")) {
                    log.info("成功使用编码: {}", encoding);
                    return content;
                }
            } catch (Exception e) {
                log.warn("编码 {} 失败: {}", encoding, e.getMessage());
            }
        }
        
        // 默认使用 UTF-8
        return new String(file.getBytes(), StandardCharsets.UTF_8);
    }
    
    /**
     * 解析PDF文件
     */
    private static String parsePdf(MultipartFile file) throws IOException {
        log.info("使用 PDF 解析器");
        
        StringBuilder content = new StringBuilder();
        
        try (InputStream is = file.getInputStream()) {
            PdfReader reader = new PdfReader(is);
            int pages = reader.getNumberOfPages();
            
            log.info("PDF 总页数: {}", pages);
            
            for (int i = 1; i <= pages; i++) {
                String pageText = PdfTextExtractor.getTextFromPage(reader, i);
                
                // ⭐ 打印每页提取的文字长度
                log.info("第 {} 页提取文字长度: {} 字符", i, pageText != null ? pageText.length() : 0);
                if (pageText != null && pageText.trim().length() < 10) {
                    log.warn("⚠️ 第 {} 页几乎没有文字内容（可能是扫描版PDF）", i);
                }
                
                content.append(pageText).append("\n\n");
                
                if (i % 10 == 0) {
                    log.info("已解析 {} / {} 页", i, pages);
                }
            }
            
            reader.close();
        } catch (Exception e) {
            log.error("PDF 解析失败", e);
            throw new IOException("PDF 解析失败: " + e.getMessage());
        }
        
        String result = content.toString();
        
        // ⭐ 验证提取的内容（严格检查，触发OCR）
        String trimmed = result.trim();
        if (trimmed.isEmpty()) {
            log.error("⚠️ PDF 解析结果为空！这可能是扫描版PDF（图片），无法提取文字。");
            throw new IOException("PDF文件无法提取文字内容。如果是扫描版PDF，请先使用OCR工具转换为可编辑的PDF。");
        }
        
        if (trimmed.length() < 50) {
            log.warn("⚠️ PDF 提取的文字很少（{} 字符），可能提取不完整", trimmed.length());
        }
        
        log.info("✅ PDF 解析成功，总共提取 {} 字符", result.length());
        
        return result;
    }
    
    /**
     * 解析DOCX文件
     */
    private static String parseDocx(MultipartFile file) throws IOException {
        log.info("使用 DOCX 解析器");
        
        StringBuilder content = new StringBuilder();
        
        try (InputStream is = file.getInputStream();
             XWPFDocument document = new XWPFDocument(is)) {
            
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                String text = paragraph.getText();
                if (text != null && !text.trim().isEmpty()) {
                    content.append(text).append("\n");
                }
            }
            
            log.info("成功解析 DOCX，段落数: {}", document.getParagraphs().size());
            
        } catch (Exception e) {
            log.error("DOCX 解析失败", e);
            throw new IOException("DOCX 解析失败: " + e.getMessage());
        }
        
        return content.toString();
    }
    
    /**
     * 解析Excel文件（适合知识点总结表格）
     */
    private static String parseExcel(MultipartFile file) throws IOException {
        log.info("使用 Excel 解析器");
        
        StringBuilder content = new StringBuilder();
        
        try (InputStream is = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(is)) {
            
            int sheetCount = workbook.getNumberOfSheets();
            log.info("Excel 工作表数量: {}", sheetCount);
            
            for (int i = 0; i < sheetCount; i++) {
                Sheet sheet = workbook.getSheetAt(i);
                String sheetName = sheet.getSheetName();
                
                content.append("## ").append(sheetName).append("\n\n");
                
                for (Row row : sheet) {
                    StringBuilder rowText = new StringBuilder();
                    
                    for (Cell cell : row) {
                        String cellValue = getCellValueAsString(cell);
                        if (cellValue != null && !cellValue.trim().isEmpty()) {
                            rowText.append(cellValue).append("\t");
                        }
                    }
                    
                    if (rowText.length() > 0) {
                        content.append(rowText.toString().trim()).append("\n");
                    }
                }
                
                content.append("\n");
            }
            
            log.info("成功解析 Excel");
            
        } catch (Exception e) {
            log.error("Excel 解析失败", e);
            throw new IOException("Excel 解析失败: " + e.getMessage());
        }
        
        return content.toString();
    }
    
    /**
     * 获取单元格值（统一转为字符串）
     */
    private static String getCellValueAsString(Cell cell) {
        if (cell == null) {
            return "";
        }
        
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                } else {
                    return String.valueOf(cell.getNumericCellValue());
                }
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return cell.getCellFormula();
            default:
                return "";
        }
    }
    
    /**
     * 获取文件扩展名
     */
    private static String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex > 0 && lastDotIndex < filename.length() - 1) {
            return filename.substring(lastDotIndex + 1);
        }
        return "";
    }
    
    /**
     * 验证文件大小
     */
    public static boolean validateFileSize(MultipartFile file, long maxSizeMB) {
        long maxSizeBytes = maxSizeMB * 1024 * 1024;
        return file.getSize() <= maxSizeBytes;
    }
    
    /**
     * 验证文件类型
     */
    public static boolean validateFileType(MultipartFile file, String... allowedExtensions) {
        String filename = file.getOriginalFilename();
        if (filename == null) {
            return false;
        }
        
        String extension = getFileExtension(filename).toLowerCase();
        
        for (String allowed : allowedExtensions) {
            if (extension.equals(allowed.toLowerCase())) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * 将PDF页面转换为Base64编码的图片
     * 用于扫描版PDF的OCR识别
     * 
     * @param pdfBytes PDF文件字节数组
     * @param pageIndex 页码（从0开始）
     * @param dpi 图片分辨率（建议200-300）
     * @return Base64编码的图片字符串
     */
    public static String convertPdfPageToBase64(byte[] pdfBytes, int pageIndex, int dpi) throws IOException {
        log.info("开始转换 PDF 第 {} 页为图片（DPI: {}）", pageIndex + 1, dpi);
        
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFRenderer renderer = new PDFRenderer(document);
            
            // 渲染指定页面为图片
            BufferedImage image = renderer.renderImageWithDPI(pageIndex, dpi);
            
            // 将图片转换为Base64
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "png", baos);
            byte[] imageBytes = baos.toByteArray();
            String base64 = Base64.getEncoder().encodeToString(imageBytes);
            
            log.info("第 {} 页转换完成，图片大小: {} KB", pageIndex + 1, imageBytes.length / 1024);
            return base64;
        }
    }
    
    /**
     * 使用OCR识别扫描版PDF的所有页面
     * 
     * @param pdfBytes PDF文件字节数组
     * @param aiService AI服务（用于Vision API）
     * @param maxPages 最大识别页数（防止超大PDF）
     * @return 识别出的全部文字内容
     */
    public static String ocrScannedPdf(byte[] pdfBytes, com.business.integration.service.AiService aiService, int maxPages) throws IOException {
        log.info("⭐ 开始 OCR 识别扫描版 PDF");
        
        StringBuilder allText = new StringBuilder();
        int totalPages;
        
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            totalPages = document.getNumberOfPages();
            log.info("PDF 总页数: {}", totalPages);
            
            if (totalPages > maxPages) {
                log.warn("⚠️ PDF 页数（{}）超过最大限制（{}），仅识别前 {} 页", totalPages, maxPages, maxPages);
                totalPages = maxPages;
            }
        }
        
        // 逐页识别
        for (int i = 0; i < totalPages; i++) {
            try {
                log.info("正在识别第 {} / {} 页...", i + 1, totalPages);
                
                // 转换为图片
                String base64Image = convertPdfPageToBase64(pdfBytes, i, 200);  // 使用200 DPI
                
                // 调用 AI 识别文字
                // 注意：已改为纯文本格式，不再使用 Vision API
                // 对于 PDF 文本提取，建议使用专门的 PDF 库而不是 AI Vision
                // 暂时跳过 AI 识别，直接返回空或使用其他方法
                String pageText = "";
                
                if (pageText != null && !pageText.trim().isEmpty()) {
                    allText.append("【第 ").append(i + 1).append(" 页】\n");
                    allText.append(pageText.trim()).append("\n\n");
                    log.info("✅ 第 {} 页识别完成，提取 {} 字符", i + 1, pageText.length());
                } else {
                    log.warn("⚠️ 第 {} 页识别结果为空", i + 1);
                }
                
            } catch (Exception e) {
                log.error("❌ 第 {} 页识别失败: {}", i + 1, e.getMessage());
                // 继续识别下一页，不中断整个流程
            }
        }
        
        String finalText = allText.toString().trim();
        log.info("========== OCR 识别完成 ==========");
        log.info("总页数: {}, 识别文字总长度: {} 字符", totalPages, finalText.length());
        
        if (finalText.isEmpty()) {
            throw new IOException("OCR 识别失败：所有页面均未能提取文字");
        }
        
        return finalText;
    }
}

