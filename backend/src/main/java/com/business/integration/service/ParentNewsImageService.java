package com.business.integration.service;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import com.business.integration.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;

/**
 * 家长端资讯图片上传服务
 *
 * 图片单独存储在 parent-news/images/YYYYMMDD 目录下，
 * 避免与题目图片混在一起。
 */
@Service
@Slf4j
public class ParentNewsImageService {

  @Value("${file.upload.base-path:${user.home}/business-integration-uploads}")
  private String uploadBasePath;

  /**
   * 上传资讯图片，返回可访问的 URL（/uploads/...）
   */
  public String uploadNewsImage(MultipartFile file) throws IOException {
    if (file == null || file.isEmpty()) {
      throw new BusinessException("图片文件不能为空");
    }

    String originalFilename = file.getOriginalFilename();
    if (originalFilename == null || originalFilename.isBlank()) {
      throw new BusinessException("图片文件名不能为空");
    }

    // 仅允许常见图片扩展名
    String extName = FileUtil.extName(originalFilename);
    if (extName == null || extName.isBlank()) {
      throw new BusinessException("不支持的图片格式");
    }
    extName = "." + extName.toLowerCase();
    if (!extName.matches("\\.(png|jpg|jpeg|gif|webp)$")) {
      throw new BusinessException("仅支持 PNG/JPG/JPEG/GIF/WebP 图片");
    }

    String dateDir = LocalDate.now().toString().replace("-", "");
    Path dirPath = Paths.get(uploadBasePath, "parent-news", "images", dateDir);
    Files.createDirectories(dirPath);

    String newFileName = IdUtil.fastUUID().replace("-", "") + extName;
    Path targetPath = dirPath.resolve(newFileName);

    file.transferTo(targetPath.toFile());

    // 生成相对 URL：/uploads/parent-news/images/YYYYMMDD/filename
    String relative = "parent-news/images/" + dateDir + "/" + newFileName;
    String url = "/uploads/" + relative.replace(File.separator, "/");

    log.info("家长端资讯图片已上传: {} -> {}", originalFilename, url);
    return url;
  }
}


