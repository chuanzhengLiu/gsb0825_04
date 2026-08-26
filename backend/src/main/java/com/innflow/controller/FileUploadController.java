package com.innflow.controller;

import com.innflow.common.BusinessException;
import com.innflow.common.Result;
import com.innflow.config.UploadProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/upload")
@RequiredArgsConstructor
public class FileUploadController {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif", "image/heic"
    );

    private final UploadProperties uploadProperties;

    @PostMapping("/photo")
    public Result<Map<String, String>> uploadPhoto(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的图片");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase())) {
            throw new BusinessException("仅支持 JPG/PNG/WEBP/GIF 格式图片");
        }
        if (file.getSize() > 10L * 1024 * 1024) {
            throw new BusinessException("图片大小不能超过 10MB");
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "photo.jpg";
        String ext = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
        if (ext.length() > 5) {
            ext = "jpg";
        }
        String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;

        try {
            Path baseDir = Paths.get(uploadProperties.getDir()).toAbsolutePath().normalize();
            Path targetDir = baseDir.resolve(dateDir);
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(fileName);
            file.transferTo(targetFile.toFile());

            String url = "/api" + uploadProperties.getUrlPrefix() + "/" + dateDir + "/" + fileName;
            Map<String, String> result = new HashMap<>();
            result.put("url", url);
            result.put("name", originalName);
            log.info("照片上传成功: {} -> {}", originalName, url);
            return Result.success(result);
        } catch (IOException e) {
            log.error("照片上传失败", e);
            throw new BusinessException("照片上传失败: " + e.getMessage());
        }
    }
}
